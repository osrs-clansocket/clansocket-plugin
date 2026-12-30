/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

public class EffectObserverTest
{
	private static final WorldPoint CASTLE = new WorldPoint(3200, 3200, 0);
	private static final WorldPoint WINTERTODT = new WorldPoint(1630, 4000, 0);
	private static final int POISONED = 20;

	private final GameObserverFixture game = new GameObserverFixture();
	private WorldPoint place = CASTLE;
	private int warmth;
	private int poison;

	@Before
	public void observes()
	{
		final Player player = GameObserverFixture.standsIn(Player.class,
		        (proxy, method, arguments) -> "getWorldLocation".equals(method.getName()) ? place : null);
		game.answers("getLocalPlayer", arguments -> player);
		game.answers("getWorld", arguments -> 301);
		game.answers("getVarbitValue", arguments -> arguments[0].equals(VarbitID.WINT_WARMTH) ? warmth : 0);
		game.answers("getVarpValue", arguments -> arguments[0].equals(VarPlayerID.POISON) ? poison : 0);
		game.observes(EffectObserver.class);
	}

	@After
	public void ends()
	{
		game.close();
	}

	private void goesTo(final WorldPoint next)
	{
		place = next;
		game.ticks(1);
	}

	private void warms(final int value)
	{
		warmth = value;
		final VarbitChanged change = new VarbitChanged();
		change.setVarbitId(VarbitID.WINT_WARMTH);
		game.posts(change);
	}

	private List<String> told()
	{
		return game.sent("status_effect").stream().map(sent -> sent.get("effect") + " " + sent.get("active"))
		        .collect(Collectors.toList());
	}

	@Test
	public void aWarmthOfZeroIsColdAtTheWintertodtAlone()
	{
		goesTo(CASTLE);
		warms(0);
		assertEquals(List.of(), told());
		warmth = 500;
		goesTo(WINTERTODT);
		assertEquals(List.of(), told());
		warms(0);
		assertEquals(List.of("COLD true"), told());
		warms(300);
		assertEquals(List.of("COLD true", "COLD false"), told());
	}

	@Test
	public void theColdEndsWhereThePlayerLeavesTheWintertodt()
	{
		goesTo(WINTERTODT);
		assertEquals(List.of("COLD true"), told());
		goesTo(CASTLE);
		assertEquals(List.of("COLD true", "COLD false"), told());
	}

	@Test
	public void aPoisonAwayFromTheWintertodtBringsNoCold()
	{
		goesTo(CASTLE);
		poison = POISONED;
		final VarbitChanged change = new VarbitChanged();
		change.setVarpId(VarPlayerID.POISON);
		game.posts(change);
		assertEquals(List.of("POISON true"), told());
	}
}
