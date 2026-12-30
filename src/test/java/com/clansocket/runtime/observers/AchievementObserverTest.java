/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.constants.AchievementConstants;
import com.clansocket.core.types.AchievementCatalogTypes;
import com.clansocket.runtime.state.AchievementCatalogState;

import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;

public class AchievementObserverTest
{
	private static final String ACHIEVEMENTS = "streamCombatAchievements";

	private final GameObserverFixture game = new GameObserverFixture();
	private int completed = 1;

	@Before
	public void observes()
	{
		game.answers("getVarpValue",
		        arguments -> arguments[0].equals(AchievementConstants.COMPLETION_VARP_IDS[0]) ? completed : 0);
		game.part(AchievementCatalogState.class).markLoaded(IntStream.range(0, 4)
		        .mapToObj(id -> new AchievementCatalogTypes(id, "task " + id, "", "EASY", "KILL_COUNT", id + 1, 0,
		                "planted"))
		        .collect(Collectors.toList()));
		game.observes(AchievementObserver.class);
	}

	@After
	public void ends()
	{
		game.close();
	}

	private void completes(final int task)
	{
		completed |= 1 << task;
		final ChatMessage message = new ChatMessage();
		message.setType(ChatMessageType.GAMEMESSAGE);
		message.setMessage(AchievementConstants.CHAT_COMPLETION_PREFIX + " an easy "
		        + AchievementConstants.CHAT_COMPLETION_TASK_TOKEN);
		game.posts(message);
	}

	private List<Object> tasks()
	{
		return game.sent("combat_achievement_completed").stream().map(message -> message.get("taskId"))
		        .collect(Collectors.toList());
	}

	@Test
	public void aTaskCompletedWithTheSwitchOffIsNotSentWithTheNextOne()
	{
		game.ticks(1);
		game.turns(ACHIEVEMENTS, false);
		completes(1);
		game.ticks(1);
		game.turns(ACHIEVEMENTS, true);
		game.ticks(1);
		completes(2);
		assertEquals(List.of(2), tasks());
	}

	@Test
	public void aTaskCompletedRightAheadOfARepeatedSnapshotIsSentOnce()
	{
		game.ticks(1);
		completed |= 1 << 1;
		game.part(AchievementObserver.class).resetForReconnect();
		game.ticks(1);
		assertEquals(List.of(1), tasks());
		completes(2);
		assertEquals(List.of(1, 2), tasks());
	}

	@Test
	public void eachOfTwoTasksCompletedAtOnceCarriesThePointsBeforeIt()
	{
		game.ticks(1);
		completed |= 1 << 1;
		completes(2);
		assertEquals(List.of(1, 2), tasks());
		assertEquals(List.of(1, 3), game.sent("combat_achievement_completed").stream()
		        .map(message -> message.get("pointsBefore")).collect(Collectors.toList()));
	}

	@Test
	public void aCompletionAheadOfTheFirstReadingSendsNoEarlierTask()
	{
		completes(1);
		assertEquals(List.of(), tasks());
		game.ticks(1);
		completes(2);
		assertEquals(List.of(2), tasks());
	}
}
