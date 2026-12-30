/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.List;

import org.junit.Test;

import com.clansocket.core.types.ItemTypes;
import com.clansocket.core.types.MessageTypes;

import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.http.api.loottracker.LootRecordType;

public class LootObserverTest
{
	private static final String OPPONENT = "Planted Foe";
	private static final int LEVEL = 126;
	private static final int COINS = 995;

	@Test
	public void theLootOfAPlayerKillLeavesWithoutTheOpponentsName()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.observes(LootObserver.class);
			plugin.posts(new LootReceived(OPPONENT, LEVEL, LootRecordType.PLAYER, List.of(new ItemStack(COINS, 250)), 1,
			        null));
			final List<MessageTypes> loot = plugin.sent("loot");
			assertEquals(1, loot.size());
			assertEquals("PLAYER", loot.get(0).get("sourceType"));
			final List<?> items = (List<?>) loot.get(0).get("items");
			assertEquals(1, items.size());
			assertEquals(COINS, ((ItemTypes) items.get(0)).id);
			assertEquals(250, ((ItemTypes) items.get(0)).qty);
			assertFalse(loot.get(0).toString(), loot.get(0).toString().contains(OPPONENT));
		}
	}
}
