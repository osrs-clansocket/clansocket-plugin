/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.constants.TickConstants;
import com.clansocket.core.types.MessageTypes;

import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.StatChanged;

public class ExperienceObserverTest
{
	private static final String SNAPSHOTS = "streamSkillsSnapshot";
	private static final String GAINS = "streamXpGains";
	private static final String LEVELS = "streamLevelUps";

	private final GameObserverFixture game = new GameObserverFixture();
	private int xp = 1000;
	private int level = 10;

	@Before
	public void observes()
	{
		game.answers("getSkillExperience", arguments -> xp);
		game.answers("getRealSkillLevel", arguments -> level);
		game.answers("getBoostedSkillLevel", arguments -> level);
		game.observes(SkillCaptureObserver.class, ExperienceObserver.class);
	}

	@After
	public void ends()
	{
		game.close();
	}

	private void logsIn()
	{
		final GameStateChanged change = new GameStateChanged();
		change.setGameState(GameState.LOGIN_SCREEN);
		game.posts(change);
		game.ticks(TickConstants.LOGIN_WARMUP_TICKS);
	}

	private void gains(final int gained, final int reached)
	{
		xp += gained;
		level = reached;
		game.posts(new StatChanged(Skill.ATTACK, xp, level, level));
		game.ticks(1);
	}

	@Test
	public void aGainAndALevelLeaveWithTheSnapshotOff()
	{
		game.turns(SNAPSHOTS, false);
		logsIn();
		gains(50, 11);
		assertEquals(0, game.sent("stats").size());
		assertEquals(1, game.sent("xp_gained").size());
		assertEquals(50, game.sent("xp_gained").get(0).get("delta"));
		assertEquals(1, game.sent("level_up").size());
		assertEquals(11, game.sent("level_up").get(0).get("level"));
	}

	@Test
	public void aLevelCarriesTheTotalBeforeItWithGainsOnAndOff()
	{
		logsIn();
		gains(50, 11);
		game.turns(GAINS, false);
		gains(30, 11);
		gains(20, 12);
		final List<MessageTypes> levels = game.sent("level_up");
		assertEquals(2, levels.size());
		assertEquals(List.of(10, 11), List.of(levels.get(0).get("levelBefore"), levels.get(1).get("levelBefore")));
		assertEquals(1000L, levels.get(0).get("xpBefore"));
		assertEquals(50, levels.get(0).get("xpGained"));
		assertEquals(1080L, levels.get(1).get("xpBefore"));
		assertEquals(20, levels.get(1).get("xpGained"));
	}

	@Test
	public void whatASkillGainedWhileItsSwitchesWereOffIsNotSentLater()
	{
		game.turns(GAINS, false);
		game.turns(LEVELS, false);
		logsIn();
		gains(500, 12);
		game.turns(GAINS, true);
		game.turns(LEVELS, true);
		gains(7, 12);
		assertEquals(1, game.sent("xp_gained").size());
		assertEquals(7, game.sent("xp_gained").get(0).get("delta"));
		assertEquals(0, game.sent("level_up").size());
	}

	@Test
	public void aSnapshotSwitchedOnAfterTheLoginSendsOne()
	{
		game.turns(SNAPSHOTS, false);
		logsIn();
		game.turns(SNAPSHOTS, true);
		game.ticks(2 * TickConstants.LOGIN_WARMUP_TICKS);
		assertEquals(1, game.sent("stats").size());
	}
}
