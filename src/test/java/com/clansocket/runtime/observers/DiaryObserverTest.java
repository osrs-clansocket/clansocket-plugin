/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.HashSet;
import java.util.Set;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.constants.DiaryConstants;
import com.clansocket.core.constants.TickConstants;
import com.clansocket.core.types.MessageTypes;

import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.VarbitChanged;

public class DiaryObserverTest
{
	private static final String DIARIES = "streamDiaries";
	private static final int ARDOUGNE_EASY = DiaryConstants.ALL[0].varbit;
	private static final int FALADOR_EASY = DiaryConstants.ALL[4].varbit;

	private final GameObserverFixture game = new GameObserverFixture();
	private final Set<Object> complete = new HashSet<>();

	@Before
	public void observes()
	{
		game.answers("getVarbitValue", arguments -> complete.contains(arguments[0]) ? 1 : 0);
		game.observes(DiaryObserver.class);
	}

	@After
	public void ends()
	{
		game.close();
	}

	private void completes(final int varbit)
	{
		complete.add(varbit);
		changes(varbit);
	}

	private void stands(final GameState state)
	{
		game.answers("getGameState", arguments -> state);
		final GameStateChanged change = new GameStateChanged();
		change.setGameState(state);
		game.posts(change);
	}

	private void changes(final int varbit)
	{
		final VarbitChanged change = new VarbitChanged();
		change.setVarbitId(varbit);
		game.posts(change);
	}

	@Test
	public void aDiaryCompletedAheadOfARepeatedSnapshotIsSentOnce()
	{
		game.ticks(TickConstants.LOGIN_WARMUP_TICKS);
		game.part(DiaryObserver.class).resetForReconnect();
		completes(ARDOUGNE_EASY);
		game.ticks(1);
		assertEquals(1, game.sent("diary_completed").size());
		game.ticks(TickConstants.LOGIN_WARMUP_TICKS);
		assertEquals(2, game.sent("diaries").size());
		assertEquals(1, game.sent("diary_completed").size());
	}

	@Test
	public void aDiaryCompletedWithTheSwitchOffIsCountedAndNotSent()
	{
		game.ticks(TickConstants.LOGIN_WARMUP_TICKS);
		game.turns(DIARIES, false);
		completes(ARDOUGNE_EASY);
		game.ticks(1);
		game.turns(DIARIES, true);
		game.ticks(1);
		completes(FALADOR_EASY);
		game.ticks(1);
		assertEquals(2, game.sent("diaries").size());
		assertEquals(1, game.sent("diary_completed").size());
		final MessageTypes sent = game.sent("diary_completed").get(0);
		assertEquals("FALADOR", sent.get("region"));
		assertEquals(1, sent.get("diariesCompletedBefore"));
	}

	@Test
	public void aCompletedDiaryClearedAndFilledWithinATickIsNoCompletion()
	{
		complete.add(ARDOUGNE_EASY);
		game.ticks(TickConstants.LOGIN_WARMUP_TICKS);
		complete.clear();
		changes(ARDOUGNE_EASY);
		completes(ARDOUGNE_EASY);
		game.ticks(1);
		assertEquals(0, game.sent("diary_completed").size());
	}

	@Test
	public void aWorldHopReportsNoFinishedDiaryAgainAndANewOneOnce()
	{
		complete.add(ARDOUGNE_EASY);
		game.ticks(TickConstants.LOGIN_WARMUP_TICKS);
		stands(GameState.HOPPING);
		complete.clear();
		changes(ARDOUGNE_EASY);
		stands(GameState.LOGGED_IN);
		game.ticks(1);
		completes(ARDOUGNE_EASY);
		game.ticks(TickConstants.LOGIN_WARMUP_TICKS);
		assertEquals(0, game.sent("diary_completed").size());
		assertEquals(2, game.sent("diaries").size());
		completes(FALADOR_EASY);
		game.ticks(1);
		assertEquals(1, game.sent("diary_completed").size());
	}
}
