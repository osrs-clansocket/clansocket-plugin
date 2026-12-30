/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import com.clansocket.core.types.LocationTypes;
import com.clansocket.core.types.MessageTypes;

import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarbitID;

public class PatchObserverTest
{
	private static final int WORLD = 301;
	private static final int GROWTH = 5;
	private static final WorldPoint CASTLE = new WorldPoint(3200, 3200, 0);
	private static final Integer CASTLE_REGION = 12850;

	private static void changes(final GameObserverFixture plugin, final int varbit)
	{
		final VarbitChanged change = new VarbitChanged();
		change.setVarbitId(varbit);
		plugin.posts(change);
	}

	@Test
	public void aWatchedPatchLeavesWithItsValueAndThePlaceItWasSeenFrom()
	{
		final Player player = GameObserverFixture.standsIn(Player.class,
		        (proxy, method, arguments) -> "getWorldLocation".equals(method.getName()) ? CASTLE : null);
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.answers("getWorld", arguments -> WORLD);
			plugin.answers("getVarbitValue", arguments -> GROWTH);
			plugin.observes(PatchObserver.class);
			changes(plugin, VarbitID.FARMING_TRANSMIT_A);
			assertEquals("no place", List.of(), plugin.sent("farming_patch"));
			plugin.answers("getLocalPlayer", arguments -> player);
			changes(plugin, VarbitID.BANK_TAB_1);
			plugin.answers("getGameState", arguments -> GameState.HOPPING);
			changes(plugin, VarbitID.FARMING_TRANSMIT_A);
			assertEquals("unwatched or between two worlds", List.of(), plugin.sent("farming_patch"));
			plugin.answers("getGameState", arguments -> GameState.LOGGED_IN);
			changes(plugin, VarbitID.FARMING_TRANSMIT_A);
			assertEquals(1, plugin.sent("farming_patch").size());
			final MessageTypes patch = plugin.sent("farming_patch").get(0);
			assertEquals(GROWTH, patch.get("value"));
			assertEquals(CASTLE_REGION, ((LocationTypes) patch.get("where")).regionId);
		}
	}
}
