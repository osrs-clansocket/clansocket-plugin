/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.batching.MessageBatching;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.rules.StringRule;

import lombok.extern.slf4j.Slf4j;
import com.clansocket.core.formatters.ChatFormatter;
import com.clansocket.core.constants.ChatConstants;

@Slf4j
@Singleton
public class ChatClanObserver
{
	@Inject
	private Client client;
	@Inject
	private SwitchPredicate streams;
	@Inject
	private MessageBatching batcher;

	@Subscribe
	public void onChatMessage(final ChatMessage event)
	{
		final ChatMessageType type = event.getType();
		if (!ChatConstants.CLAN_CHAT_TYPES.contains(type))
		{
			return;
		}
		if (!streams.allows(SwitchRegistry.CLAN_CHAT))
		{
			return;
		}
		final String text = ChatFormatter.sanitize(event.getMessage());
		if (text.isEmpty())
		{
			log.debug("ClanSocket chat skip: empty after sanitize (raw='{}')", event.getMessage());
			return;
		}
		final String kind = resolveKind(type);
		if (ChatConstants.CHAT_KIND_BROADCAST.equals(kind) && shouldSkipBroadcast(text))
		{
			return;
		}
		final String sender = resolveSender(kind, event.getName(), text);
		batcher.enqueue(new MessageTypes("chat", "channel", ChatConstants.CLAN_CHANNEL, "kind", kind, "world",
		        client.getWorld(), "senderRsn", sender, "text", text, "eventTs", event.getTimestamp()));
	}

	private static String resolveKind(final ChatMessageType type)
	{
		if (type == ChatMessageType.CLAN_CHAT || type == ChatMessageType.CLAN_GIM_FORM_GROUP
		        || type == ChatMessageType.CLAN_GIM_GROUP_WITH)
		{
			return ChatConstants.CHAT_KIND_MESSAGE;
		}
		return ChatConstants.CHAT_KIND_BROADCAST;
	}

	private static String resolveSender(final String kind, final String rawName, final String text)
	{
		if (ChatConstants.CHAT_KIND_BROADCAST.equals(kind))
		{
			return categorizeBroadcast(text);
		}
		final String cleaned = ChatFormatter.sanitize(rawName);
		return cleaned.isEmpty() ? ChatConstants.CHAT_SYSTEM_SENDER : cleaned;
	}

	private static boolean shouldSkipBroadcast(final String text)
	{
		if (StringRule.isEmpty(text))
		{
			return true;
		}
		for (final String fragment : ChatConstants.CHAT_SKIP_FRAGMENTS)
		{
			if (text.contains(fragment))
			{
				return true;
			}
		}
		return false;
	}

	private static String categorizeBroadcast(final String text)
	{
		if (StringRule.isEmpty(text))
		{
			return ChatConstants.BROADCAST_CATEGORY_DEFAULT;
		}
		for (final Map.Entry<String, String> entry : ChatConstants.BROADCAST_CATEGORIES.entrySet())
		{
			if (text.contains(entry.getKey()))
			{
				return entry.getValue();
			}
		}
		return ChatConstants.BROADCAST_CATEGORY_DEFAULT;
	}
}
