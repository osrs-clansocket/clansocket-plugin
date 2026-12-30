/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.readers;

import static org.junit.Assert.assertEquals;

import java.util.Map;

import org.junit.Test;

import com.clansocket.core.types.LocationTypes;
import com.clansocket.runtime.observers.GameObserverFixture;

import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;

public class LocationReaderTest
{
	private static final int SEA = -1;
	private static final int BOAT = 5;
	private static final int TILE = 128;
	private static final int BASE_X = 3000;
	private static final int BASE_Y = 3100;
	private static final int BESIDE_X = 10;
	private static final int BESIDE_Y = 20;
	private static final WorldPoint DECK = new WorldPoint(6400, 6400, 0);
	private static final WorldPoint AT_SEA = new WorldPoint(3010, 3120, 0);

	private static <T> T answering(final Class<T> type, final Map<String, Object> held)
	{
		return GameObserverFixture.standsIn(type, (proxy, method, arguments) -> held.getOrDefault(method.getName(),
		        method.getReturnType() == int.class ? 0 : method.getReturnType() == boolean.class ? false : null));
	}

	private static WorldPoint read(final int standsOn, final int known)
	{
		final WorldEntity boat = answering(WorldEntity.class, Map.of("transformToMainWorld",
		        new LocalPoint(BESIDE_X * TILE, BESIDE_Y * TILE, SEA)));
		final IndexedObjectSet<?> boats = GameObserverFixture.standsIn(IndexedObjectSet.class,
		        (proxy, method, arguments) -> "byIndex".equals(method.getName()) && arguments[0].equals(known)
		                ? boat
		                : null);
		final Scene scene = answering(Scene.class, Map.of("getBaseX", BASE_X, "getBaseY", BASE_Y));
		final WorldView sea = answering(WorldView.class,
		        Map.of("getScene", scene, "worldEntities", boats, "isTopLevel", true, "getId", SEA));
		final WorldView deck = answering(WorldView.class, Map.of("getId", BOAT));
		final Player player = answering(Player.class, Map.of("getWorldView", standsOn == BOAT ? deck : sea,
		        "getLocalLocation", new LocalPoint(TILE, TILE, standsOn), "getWorldLocation", DECK));
		try (GameObserverFixture game = new GameObserverFixture())
		{
			game.answers("getTopLevelWorldView", arguments -> sea);
			game.answers("getLocalPlayer", arguments -> player);
			game.answers("getWorld", arguments -> 1);
			final LocationTypes place = game.part(LocationReader.class).capture();
			return new WorldPoint(place.x, place.y, place.plane);
		}
	}

	@Test
	public void aPlayerOnABoatIsWhereTheBoatIsAtSea()
	{
		assertEquals(AT_SEA, read(BOAT, BOAT));
	}

	@Test
	public void aPlayerOnLandOrOnAnUnknownBoatKeepsTheOwnPlace()
	{
		assertEquals(DECK, read(SEA, BOAT));
		assertEquals(DECK, read(BOAT, BOAT + 1));
	}
}
