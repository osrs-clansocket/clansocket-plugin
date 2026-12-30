/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.util.Text;
import com.clansocket.runtime.observers.BaseObserver;

public abstract class ChatBaseObserver extends BaseObserver
{
	@Subscribe
	public final void onChatMessage(final ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
		{
			return;
		}
		final String raw = event.getMessage();
		if (raw == null)
		{
			return;
		}
		handleGameChat(Text.removeTags(raw));
	}

	protected abstract void handleGameChat(final String text);
}
