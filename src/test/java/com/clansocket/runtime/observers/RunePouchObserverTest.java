/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.Test;

import com.clansocket.core.constants.RunePouchConstants;
import com.clansocket.core.types.RunePouchTypes;

import net.runelite.api.EnumComposition;
import net.runelite.api.events.VarbitChanged;

public class RunePouchObserverTest
{
	private static final int FIRST_RUNE = 550;

	private final Map<Object, Integer> varbits = new HashMap<>();

	private void holds(final int slot, final int kind, final int count)
	{
		varbits.put(RunePouchConstants.TYPE_VARBITS[slot], kind);
		varbits.put(RunePouchConstants.QTY_VARBITS[slot], count);
	}

	private static void changes(final GameObserverFixture game)
	{
		final VarbitChanged change = new VarbitChanged();
		change.setVarbitId(RunePouchConstants.QTY_VARBITS[0]);
		game.posts(change);
	}

	private static List<String> told(final GameObserverFixture game, final int at)
	{
		return ((List<?>) game.sent("rune_pouch").get(at).get("slots")).stream().map(RunePouchTypes.class::cast)
		        .map(rune -> rune.slot + " " + rune.itemId + " " + rune.qty).collect(Collectors.toList());
	}

	@Test
	public void eachFilledSlotLeavesWithItsPlaceItsRuneAndItsCount()
	{
		final EnumComposition runes = GameObserverFixture.standsIn(EnumComposition.class,
		        (proxy, method, arguments) -> FIRST_RUNE + (int) arguments[0]);
		try (GameObserverFixture game = new GameObserverFixture())
		{
			game.answers("getEnum", arguments -> runes);
			game.answers("getVarbitValue", arguments -> varbits.getOrDefault(arguments[0], 0));
			game.observes(RunePouchObserver.class);
			holds(0, 4, 1000);
			holds(1, 0, 50);
			holds(2, 9, 0);
			holds(3, 7, 12);
			changes(game);
			changes(game);
			assertEquals(1, game.sent("rune_pouch").size());
			assertEquals(List.of("0 554 1000", "3 557 12"), told(game, 0));
			holds(0, 4, 999);
			changes(game);
			assertEquals(List.of("0 554 999", "3 557 12"), told(game, 1));
		}
	}
}
