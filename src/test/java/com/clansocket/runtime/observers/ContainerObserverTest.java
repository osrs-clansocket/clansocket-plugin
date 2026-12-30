/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.clansocket.runtime.adapters.ConnectionAdapterFixture;
import com.clansocket.runtime.state.GrantState;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InventoryID;

public class ContainerObserverTest
{
	private static final Gson GSON = new Gson();
	private static final long ARRIVAL_MS = 5000L;
	private static final long SILENCE_MS = 300L;
	private static final Item NONE = new Item(-1, 0);
	private static final Item COINS = new Item(995, 100);
	private static final Item MORE_COINS = new Item(995, 250);
	private static final Item SWORD = new Item(1277, 1);

	private interface Conversation
	{
		void with(GameObserverFixture game, ConnectionAdapterFixture relay) throws Exception;
	}

	private static void playing(final Conversation held) throws Exception
	{
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture();
		        GameObserverFixture game = GameObserverFixture.joining(relay, ContainerObserver.class))
		{
			held.with(game, relay);
		}
	}

	private static ItemContainer holding(final Item... items)
	{
		return GameObserverFixture.standsIn(ItemContainer.class,
		        (proxy, method, arguments) -> "getItems".equals(method.getName()) ? items : null);
	}

	private static void holds(final GameObserverFixture game, final int container, final Item... items)
	{
		game.posts(new ItemContainerChanged(container, holding(items)));
		game.ticks(1);
	}

	private static JsonObject frame(final ConnectionAdapterFixture relay) throws InterruptedException
	{
		final String text = relay.next(ARRIVAL_MS);
		assertNotNull(text);
		return GSON.fromJson(text, JsonObject.class);
	}

	private static String told(final JsonObject event)
	{
		final List<String> held = new ArrayList<>();
		final boolean isWhole = event.has("items");
		for (final JsonElement row : event.getAsJsonArray(isWhole ? "items" : "changes"))
		{
			final JsonObject item = row.getAsJsonObject();
			final String id = item.get("id").getAsString();
			held.add(isWhole ? id : id + ":" + item.get("qty").getAsInt());
		}
		return event.get("type").getAsString() + " " + event.get("containerLabel").getAsString() + " " + held;
	}

	private static List<String> batch(final ConnectionAdapterFixture relay) throws InterruptedException
	{
		final JsonObject frame = frame(relay);
		assertEquals("batch", frame.get("type").getAsString());
		final List<String> events = new ArrayList<>();
		frame.getAsJsonArray("events").forEach(event -> events.add(told(event.getAsJsonObject())));
		return events;
	}

	private static void turnsTo(final GameObserverFixture game, final GameState state)
	{
		final GameStateChanged changed = new GameStateChanged();
		changed.setGameState(state);
		game.posts(changed);
	}

	@Test
	public void aContainerLeavesWholeAndAChangeOfItsItemsIsToldBesideIt() throws Exception
	{
		playing((game, relay) ->
		{
			holds(game, InventoryID.INV, COINS, SWORD);
			assertEquals(List.of("container INVENTORY [995, 1277]"), batch(relay));
			holds(game, InventoryID.INV, MORE_COINS, SWORD);
			assertEquals(List.of("container INVENTORY [995, 1277]", "container_delta INVENTORY [995:150]"),
			        batch(relay));
			holds(game, InventoryID.INV, SWORD, MORE_COINS);
			assertEquals(List.of("container INVENTORY [1277, 995]"), batch(relay));
			holds(game, InventoryID.INV, SWORD, MORE_COINS);
			assertNull(relay.next(SILENCE_MS));
		});
	}

	@Test
	public void anItemThatLeavesIsToldAsALoss() throws Exception
	{
		playing((game, relay) ->
		{
			holds(game, InventoryID.INV, MORE_COINS);
			assertEquals(List.of("container INVENTORY [995]"), batch(relay));
			holds(game, InventoryID.INV, COINS);
			assertEquals(List.of("container INVENTORY [995]", "container_delta INVENTORY [995:-150]"), batch(relay));
			holds(game, InventoryID.INV, SWORD);
			assertEquals(List.of("container INVENTORY [1277]", "container_delta INVENTORY [1277:1, 995:-100]"),
			        batch(relay));
		});
	}

	@Test
	public void aLogoutDropsWhatWaitedAndTheNextLoginStartsWhole() throws Exception
	{
		playing((game, relay) ->
		{
			holds(game, InventoryID.INV, COINS);
			assertEquals(List.of("container INVENTORY [995]"), batch(relay));
			game.posts(new ItemContainerChanged(InventoryID.INV, holding(MORE_COINS)));
			turnsTo(game, GameState.LOGIN_SCREEN);
			game.ticks(1);
			assertNull(relay.next(SILENCE_MS));
			turnsTo(game, GameState.LOGGED_IN);
			holds(game, InventoryID.INV, MORE_COINS);
			assertEquals(List.of("container INVENTORY [995]"), batch(relay));
		});
	}

	@Test
	public void aLostConnectionBringsTheUnconfirmedBatchAgainAndThenTheWholeState() throws Exception
	{
		playing((game, relay) ->
		{
			holds(game, InventoryID.WORN, SWORD);
			assertEquals(List.of("container EQUIPMENT [1277]"), batch(relay));
			relay.drop();
			game.identifies(relay);
			assertEquals(List.of("container EQUIPMENT [1277]"), batch(relay));
			game.answers("getItemContainer",
			        arguments -> arguments[0].equals(InventoryID.WORN) ? holding(SWORD, NONE) : null);
			game.part(ContainerObserver.class).resetForReconnect();
			game.ticks(1);
			assertEquals(List.of("container EQUIPMENT [1277]"), batch(relay));
		});
	}

	@Test
	public void aChangeRightAheadOfARepeatedStateIsToldBesideIt() throws Exception
	{
		playing((game, relay) ->
		{
			holds(game, InventoryID.INV, COINS);
			assertEquals(List.of("container INVENTORY [995]"), batch(relay));
			game.answers("getItemContainer",
			        arguments -> arguments[0].equals(InventoryID.INV) ? holding(MORE_COINS) : null);
			game.part(ContainerObserver.class).resetForReconnect();
			game.ticks(1);
			assertEquals(List.of("container INVENTORY [995]", "container_delta INVENTORY [995:150]"), batch(relay));
		});
	}

	@Test
	public void aRequestReceivesAStreamThatIsOffAndTheClanDoesNot() throws Exception
	{
		playing((game, relay) ->
		{
			game.turns("streamInventory", false);
			holds(game, InventoryID.INV, COINS);
			assertNull(relay.next(SILENCE_MS));
			game.part(GrantState.class).start(new GrantState.View(7L, "asker", List.of("streamInventory"), false,
			        System.currentTimeMillis() + ARRIVAL_MS * 2));
			game.posts(new ItemContainerChanged(InventoryID.WORN, holding(SWORD)));
			holds(game, InventoryID.INV, COINS);
			final JsonObject answer = frame(relay);
			assertEquals("data_request_items", answer.get("type").getAsString());
			assertEquals(7L, answer.get("requestId").getAsLong());
			final List<String> given = new ArrayList<>();
			answer.getAsJsonArray("items")
			        .forEach(item -> given.add(told(item.getAsJsonObject().getAsJsonObject("event"))));
			given.sort(null);
			assertEquals(List.of("container EQUIPMENT [1277]", "container INVENTORY [995]"), given);
			assertNull(relay.next(SILENCE_MS));
		});
	}
}
