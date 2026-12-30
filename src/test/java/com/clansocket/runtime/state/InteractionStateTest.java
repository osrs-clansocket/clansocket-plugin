/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.clansocket.core.types.InteractionTypes;

public class InteractionStateTest
{
	private final InteractionState state = new InteractionState();

	@Test
	public void noInteractionIsAnUnknownSource()
	{
		assertSource("UNKNOWN", null, null);
		assertNull(state.hpBefore());
	}

	@Test
	public void monsterIsNamedWhole()
	{
		state.recordNpc(3029, "Goblin");
		assertSource("NPC", 3029, "Goblin");
	}

	@Test
	public void playerAfterAMonsterCarriesNoIdAndNoName()
	{
		state.recordNpc(3029, "Goblin");
		state.recordPlayer();
		assertSource("PLAYER", null, null);
	}

	@Test
	public void hitThatEndsThePlayerKeepsTheHitPointsBeforeIt()
	{
		state.updateHp(42);
		state.updateHp(0);
		assertEquals(Integer.valueOf(42), state.hpBefore());
	}

	@Test
	public void resetForgetsTheSourceAndTheHitPoints()
	{
		state.recordNpc(3029, "Goblin");
		state.updateHp(42);
		final InteractionTypes handedOut = state.last();
		state.reset();
		assertSource("UNKNOWN", null, null);
		assertNull(state.hpBefore());
		assertEquals("Goblin", handedOut.name);
	}

	private void assertSource(final String kind, final Integer id, final String name)
	{
		final InteractionTypes source = state.last();
		assertEquals(kind, source.kind);
		assertEquals(id, source.id);
		assertEquals(name, source.name);
	}
}
