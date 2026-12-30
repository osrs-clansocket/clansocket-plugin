/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.Test;

import com.clansocket.core.constants.CombatConstants;
import com.clansocket.runtime.adapters.ConnectionAdapterFixture;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import net.runelite.api.Client;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.client.events.ServerNpcLoot;
import net.runelite.client.game.ItemStack;

public class LocationObserverTest
{
	private static final Gson GSON = new Gson();
	private static final long ARRIVAL_MS = 5000L;
	private static final long SILENCE_MS = 300L;
	private static final int WORLD = 301;
	private static final int NEXT_WORLD = 302;
	private static final int HITPOINTS = 10;
	private static final WorldPoint CASTLE = new WorldPoint(3200, 3200, 0);
	private static final int CASTLE_REGION = 12850;
	private static final WorldPoint TOWN = new WorldPoint(2964, 3378, 0);
	private static final Set<String> PLACE = Set.of("where", "x", "y", "plane", "regionId", "regionName", "area",
	        "respawnX", "respawnY", "respawnPlane", "respawnRegionId", "respawnRegionName", "respawnArea");

	private static final class Walk
	{
		private String name = "First Self";
		private int world = WORLD;
		private WorldPoint place = CASTLE;
	}

	private interface Conversation
	{
		void with(GameObserverFixture game, ConnectionAdapterFixture relay, Walk walk) throws Exception;
	}

	private static void playing(final Conversation held) throws Exception
	{
		final Walk walk = new Walk();
		final Player player = GameObserverFixture.standsIn(Player.class, (proxy, method, arguments) ->
		{
			if ("getName".equals(method.getName()))
			{
				return walk.name;
			}
			return "getWorldLocation".equals(method.getName()) ? walk.place : null;
		});
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture();
		        GameObserverFixture game = GameObserverFixture.joining(relay, LocationObserver.class))
		{
			game.answers("getLocalPlayer", arguments -> player);
			game.answers("getWorld", arguments -> walk.world);
			game.answers("getBoostedSkillLevel", arguments -> HITPOINTS);
			game.observes(DeathObserver.class, LootObserver.class);
			held.with(game, relay, walk);
		}
	}

	private static List<JsonObject> batch(final ConnectionAdapterFixture relay) throws InterruptedException
	{
		final String text = relay.next(ARRIVAL_MS);
		assertNotNull(text);
		final List<JsonObject> events = new ArrayList<>();
		GSON.fromJson(text, JsonObject.class).getAsJsonArray("events")
		        .forEach(event -> events.add(event.getAsJsonObject()));
		return events;
	}

	private static Map<String, JsonObject> untilTheDeath(final ConnectionAdapterFixture relay)
	        throws InterruptedException
	{
		final Map<String, JsonObject> told = new TreeMap<>();
		while (!told.containsKey("death"))
		{
			batch(relay).forEach(event -> told.put(event.get("type").getAsString(), event));
		}
		return told;
	}

	private static void diesWithLoot(final GameObserverFixture game, final Walk walk)
	{
		final NPCComposition foe = GameObserverFixture.standsIn(NPCComposition.class,
		        (proxy, method, arguments) -> method.getReturnType() == int.class ? 1 : null);
		game.ticks(1);
		game.posts(new ServerNpcLoot(foe, List.of(new ItemStack(995, 100))));
		game.posts(new ActorDeath(game.part(Client.class).getLocalPlayer()));
		game.ticks(1);
		walk.place = TOWN;
		game.ticks(CombatConstants.RESPAWN_STABLE_TICKS);
	}

	@Test
	public void aDeathAndItsLootLeaveWithoutAPlaceWhileLocationIsOff() throws Exception
	{
		playing((game, relay, walk) ->
		{
			game.turns("streamLocation", false);
			diesWithLoot(game, walk);
			final Map<String, JsonObject> told = untilTheDeath(relay);
			assertEquals(Set.of("death", "loot"), told.keySet());
			for (final JsonObject event : told.values())
			{
				PLACE.forEach(field -> assertFalse(event.toString(), event.has(field)));
			}
			assertEquals(HITPOINTS, told.get("death").get("hpBefore").getAsInt());
			assertEquals(1, told.get("loot").getAsJsonArray("items").size());
			assertNull(relay.next(SILENCE_MS));
		});
	}

	@Test
	public void theSameDeathAndLootCarryTheirPlaceWhileLocationIsOn() throws Exception
	{
		playing((game, relay, walk) ->
		{
			diesWithLoot(game, walk);
			final Map<String, JsonObject> told = untilTheDeath(relay);
			final JsonObject death = told.get("death");
			assertEquals(CASTLE.getX(), death.get("x").getAsInt());
			assertEquals(CASTLE_REGION, death.get("regionId").getAsInt());
			assertEquals(TOWN.getX(), death.get("respawnX").getAsInt());
			assertEquals(CASTLE.getY(), told.get("loot").getAsJsonObject("where").get("y").getAsInt());
			assertEquals(TOWN.getY(), told.get("location").get("y").getAsInt());
		});
	}

	@Test
	public void theWorldOfOneCharacterStartsNoWorldChangeOfAnother() throws Exception
	{
		playing((game, relay, walk) ->
		{
			game.ticks(1);
			assertEquals("location", batch(relay).get(0).get("type").getAsString());
			walk.name = "Second Self";
			walk.world = NEXT_WORLD;
			game.ticks(2);
			assertNull(relay.next(SILENCE_MS));
		});
	}

	@Test
	public void aWorldChangeIsToldOnceAndTheSamePlaceIsNotRepeated() throws Exception
	{
		playing((game, relay, walk) ->
		{
			game.ticks(1);
			assertEquals("location", batch(relay).get(0).get("type").getAsString());
			walk.world = NEXT_WORLD;
			game.ticks(2);
			final List<JsonObject> told = batch(relay);
			assertEquals(1, told.size());
			assertEquals("world_hop", told.get(0).get("type").getAsString());
			assertEquals(WORLD, told.get(0).get("fromWorld").getAsInt());
			assertEquals(NEXT_WORLD, told.get(0).get("toWorld").getAsInt());
			assertNull(relay.next(SILENCE_MS));
		});
	}
}
