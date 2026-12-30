/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.constants.TickConstants;

import net.runelite.api.GameState;
import net.runelite.api.Quest;
import net.runelite.api.ScriptID;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.VarbitChanged;

public class QuestObserverTest
{
	private static final String QUESTS = "streamQuests";
	private static final int FINISHED = 2;
	private static final int NOT_STARTED = 1;
	private static final Quest PLANTED = Quest.values()[0];

	private final GameObserverFixture game = new GameObserverFixture();
	private final int[] answered = new int[1];
	private final Set<Object> finished = new HashSet<>();

	@Before
	public void observes()
	{
		game.answers("runScript", arguments ->
		{
			final Object[] script = (Object[]) arguments[0];
			assertEquals(ScriptID.QUEST_STATUS_GET, script[0]);
			answered[0] = finished.contains(script[1]) ? FINISHED : NOT_STARTED;
			return null;
		});
		game.answers("getIntStack", arguments -> answered);
		game.observes(QuestObserver.class);
	}

	private void turnsTo(final GameState state)
	{
		final GameStateChanged changed = new GameStateChanged();
		changed.setGameState(state);
		game.posts(changed);
	}

	@After
	public void ends()
	{
		game.close();
	}

	private void plays()
	{
		game.posts(new VarbitChanged());
		game.ticks(TickConstants.QUEST_WARMUP_TICKS);
	}

	@Test
	public void aQuestFinishedWithTheSwitchOnIsSentOnce()
	{
		plays();
		finished.add(PLANTED.getId());
		plays();
		plays();
		assertEquals(1, game.sent("quest_completed").size());
		assertEquals(PLANTED.getId(), game.sent("quest_completed").get(0).get("id"));
	}

	@Test
	public void eachOfTwoQuestsFinishedAtOnceCountsTheOnesBeforeIt()
	{
		finished.add(PLANTED.getId());
		plays();
		finished.add(Quest.values()[1].getId());
		finished.add(Quest.values()[2].getId());
		plays();
		assertEquals(List.of(1, 2), game.sent("quest_completed").stream()
		        .map(quest -> quest.get("questsCompletedBefore")).collect(Collectors.toList()));
	}

	@Test
	public void aQuestFinishedRightAheadOfARepeatedSnapshotIsSentOnce()
	{
		plays();
		finished.add(PLANTED.getId());
		game.part(QuestObserver.class).resetForReconnect();
		assertEquals(2, game.sent("quests").size());
		assertEquals(1, game.sent("quest_completed").size());
		plays();
		assertEquals(1, game.sent("quest_completed").size());
	}

	@Test
	public void aQuestTheNextCharacterHasFinishedIsNoCompletion()
	{
		plays();
		turnsTo(GameState.LOGIN_SCREEN);
		finished.add(PLANTED.getId());
		turnsTo(GameState.LOGGED_IN);
		plays();
		assertEquals(0, game.sent("quest_completed").size());
		assertEquals(2, game.sent("quests").size());
	}

	@Test
	public void aQuestFinishedWithTheSwitchOffArrivesInASnapshotAlone()
	{
		plays();
		game.turns(QUESTS, false);
		finished.add(PLANTED.getId());
		plays();
		game.turns(QUESTS, true);
		plays();
		assertEquals(0, game.sent("quest_completed").size());
		assertEquals(2, game.sent("quests").size());
	}
}
