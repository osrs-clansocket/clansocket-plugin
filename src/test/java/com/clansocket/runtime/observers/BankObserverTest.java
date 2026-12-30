/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import com.clansocket.core.types.MessageTypes;

import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;

public class BankObserverTest
{
	private static final Item COINS = new Item(995, 100);
	private static final Item MORE_COINS = new Item(995, 250);
	private static final Item SWORD = new Item(1277, 1);

	private static ItemContainer holding(final Item... items)
	{
		return GameObserverFixture.standsIn(ItemContainer.class,
		        (proxy, method, arguments) -> "getItems".equals(method.getName()) ? items : null);
	}

	private static void opens(final GameObserverFixture plugin)
	{
		final WidgetLoaded loaded = new WidgetLoaded();
		loaded.setGroupId(InterfaceID.BANKMAIN);
		plugin.posts(loaded);
	}

	private static void arrives(final GameObserverFixture plugin, final Item... items)
	{
		plugin.posts(new ItemContainerChanged(InventoryID.BANK, holding(items)));
	}

	private static void closes(final GameObserverFixture plugin, final Item... items)
	{
		plugin.answers("getItemContainer", arguments -> holding(items));
		plugin.posts(new WidgetClosed(InterfaceID.BANKMAIN, 0, true));
	}

	@Test
	public void aVisitLeavesTheBankOnceAtItsStartAndTheDifferenceAtItsEnd()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.observes(BankObserver.class);
			opens(plugin);
			arrives(plugin, COINS, SWORD);
			arrives(plugin, MORE_COINS, SWORD);
			assertEquals(1, plugin.sent("bank_open").size());
			assertEquals(2, ((List<?>) plugin.sent("bank_open").get(0).get("items")).size());
			closes(plugin, MORE_COINS);
			assertEquals(1, plugin.sent("bank_close").size());
			final MessageTypes closed = plugin.sent("bank_close").get(0);
			assertEquals(2, ((List<?>) closed.get("changes")).size());
			assertEquals(149L, closed.get("netValue"));
			assertEquals(250L, closed.get("bankValue"));
			closes(plugin, MORE_COINS);
			assertEquals(1, plugin.sent("bank_close").size());
		}
	}

	@Test
	public void aVisitWhoseItemsNeverArrivedLeavesNothing()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.observes(BankObserver.class);
			arrives(plugin, COINS);
			opens(plugin);
			closes(plugin, COINS);
			assertEquals(List.of(), plugin.sent("bank_open"));
			assertEquals(List.of(), plugin.sent("bank_close"));
		}
	}

	@Test
	public void aSwitchTurnedOffDuringTheVisitKeepsItsEnd()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.observes(BankObserver.class);
			opens(plugin);
			arrives(plugin, COINS);
			plugin.turns("streamBank", false);
			closes(plugin, MORE_COINS);
			assertEquals(1, plugin.sent("bank_open").size());
			assertEquals(List.of(), plugin.sent("bank_close"));
			opens(plugin);
			arrives(plugin, COINS);
			assertEquals(1, plugin.sent("bank_open").size());
		}
	}
}
