/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import net.runelite.api.ChatMessageType;
import net.runelite.api.ScriptID;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.gameval.VarClientID;

public class LogChatObserverTest
{
	private static final String ITEM = "Planted sword";
	private static final int CHAT = 1;
	private static final int POPUP = 2;
	private static final int BOTH = CHAT | POPUP;

	private static void chats(final GameObserverFixture plugin)
	{
		final ChatMessage line = new ChatMessage();
		line.setType(ChatMessageType.GAMEMESSAGE);
		line.setMessage("New item added to your collection log: <col=ef1020>" + ITEM + "</col>");
		plugin.posts(line);
	}

	private static void popsUp(final GameObserverFixture plugin, final String title)
	{
		plugin.answers("getVarcStrValue",
		        arguments -> VarClientID.NOTIFICATION_TITLE == (int) arguments[0] ? title : "New item: " + ITEM);
		plugin.posts(new ScriptPreFired(ScriptID.NOTIFICATION_START));
		plugin.posts(new ScriptPreFired(ScriptID.NOTIFICATION_DELAY));
		plugin.posts(new ScriptPreFired(ScriptID.NOTIFICATION_DELAY));
	}

	@Test
	public void aNewItemLeavesOnceUnderEachSettingOfTheGame()
	{
		for (final int setting : List.of(CHAT, POPUP, BOTH))
		{
			try (GameObserverFixture plugin = new GameObserverFixture())
			{
				plugin.answers("getVarbitValue", arguments -> setting);
				plugin.observes(LogChatObserver.class);
				if ((setting & CHAT) != 0)
				{
					chats(plugin);
				}
				if ((setting & POPUP) != 0)
				{
					popsUp(plugin, "Collection log");
				}
				assertEquals("setting " + setting, 1, plugin.sent("collection_log_entry").size());
				assertEquals(ITEM, plugin.sent("collection_log_entry").get(0).get("itemName"));
			}
		}
	}

	@Test
	public void anotherNoticeAndAClosedSwitchSendNothing()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.answers("getVarbitValue", arguments -> CHAT);
			plugin.observes(LogChatObserver.class);
			popsUp(plugin, "Combat Task Completed!");
			plugin.turns("streamCollectionLog", false);
			chats(plugin);
			popsUp(plugin, "Collection log");
			assertEquals(List.of(), plugin.sent("collection_log_entry"));
		}
	}
}
