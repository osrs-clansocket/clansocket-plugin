/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.Test;

import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;

public class ChatClanObserverTest
{
	private static final int WORLD = 301;
	private static final String HINT = "To talk in your clan's channel, start each line of chat with // or /c.";

	private static void says(final GameObserverFixture plugin, final ChatMessageType type, final String name,
	        final String text)
	{
		final ChatMessage line = new ChatMessage();
		line.setType(type);
		line.setName(name);
		line.setMessage(text);
		plugin.posts(line);
	}

	private static List<String> told(final GameObserverFixture plugin)
	{
		return plugin.sent("chat").stream()
		        .map(chat -> chat.get("kind") + " " + chat.get("senderRsn") + ": " + chat.get("text"))
		        .collect(Collectors.toList());
	}

	@Test
	public void aMemberIsNamedAndABroadcastCarriesItsCategory()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.answers("getWorld", arguments -> WORLD);
			plugin.observes(ChatClanObserver.class);
			says(plugin, ChatMessageType.CLAN_CHAT, "<img=2>Planted Self", "hello");
			says(plugin, ChatMessageType.CLAN_MESSAGE, "", "Planted Self has joined the clan.");
			says(plugin, ChatMessageType.PUBLICCHAT, "Planted Self", "hello");
			assertEquals(List.of("MESSAGE Planted Self: hello", "BROADCAST Join: Planted Self has joined the clan."),
			        told(plugin));
			assertEquals(WORLD, plugin.sent("chat").get(0).get("world"));
		}
	}

	@Test
	public void theHintOfTheGameStaysAndAMembersOwnWordsLeave()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.answers("getWorld", arguments -> WORLD);
			plugin.observes(ChatClanObserver.class);
			says(plugin, ChatMessageType.CLAN_MESSAGE, "", HINT);
			assertEquals(List.of(), told(plugin));
			says(plugin, ChatMessageType.CLAN_CHAT, "Planted Self", HINT);
			assertEquals(List.of("MESSAGE Planted Self: " + HINT), told(plugin));
		}
	}
}
