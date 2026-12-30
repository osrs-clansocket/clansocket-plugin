/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Optional;

import javax.inject.Inject;
import javax.inject.Singleton;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.LoggerFactory;

import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.emitters.CaptureEmitter;

import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;

public class CapturePollObserverTest
{
	private static final int WAIT = 5;
	private static final int INTERVAL = 200;

	private final GameObserverFixture game = new GameObserverFixture();

	@Singleton
	static class Readings extends CaptureEmitter
	{
		private int count;
		private MessageTypes held;
		private boolean broken;

		@Inject
		Readings()
		{
			super("rows", "planted", LoggerFactory.getLogger(Readings.class));
		}

		@Override
		protected Optional<MessageTypes> buildSnapshot()
		{
			count++;
			if (broken)
			{
				throw new IllegalStateException("planted");
			}
			return Optional.ofNullable(held);
		}
	}

	@Singleton
	public static class Polled extends CapturePollObserver
	{
		@Inject
		Polled(final Readings readings)
		{
			super(readings, WAIT, INTERVAL);
		}
	}

	@Before
	public void observes()
	{
		game.observes(Polled.class);
	}

	@After
	public void closes()
	{
		game.close();
	}

	private void turnsTo(final GameState state)
	{
		game.answers("getGameState", arguments -> state);
		final GameStateChanged change = new GameStateChanged();
		change.setGameState(state);
		game.posts(change);
	}

	private void readsAfter(final int ticks, final int expected)
	{
		game.ticks(ticks);
		assertEquals(expected, game.part(Readings.class).count);
	}

	@Test
	public void theFirstReadingFollowsTheWaitAndTheNextOneTheInterval()
	{
		turnsTo(GameState.LOGGED_IN);
		readsAfter(WAIT, 0);
		readsAfter(1, 1);
		readsAfter(INTERVAL - 1, 1);
		readsAfter(1, 2);
		readsAfter(INTERVAL, 3);
	}

	@Test
	public void aLogoutStartsTheWaitAnew()
	{
		turnsTo(GameState.LOGGED_IN);
		readsAfter(WAIT, 0);
		turnsTo(GameState.LOGIN_SCREEN);
		readsAfter(INTERVAL, 0);
		turnsTo(GameState.LOGGED_IN);
		readsAfter(WAIT, 0);
		readsAfter(1, 1);
	}

	private void holdsAfter(final int ticks, final MessageTypes expected)
	{
		game.ticks(ticks);
		assertEquals(Optional.ofNullable(expected), game.part(Polled.class).currentSnapshot());
	}

	@Test
	public void aLogoutForgetsTheLastReading()
	{
		final MessageTypes roster = new MessageTypes("planted", "fingerprint", "a");
		game.part(Readings.class).held = roster;
		turnsTo(GameState.LOGGED_IN);
		holdsAfter(WAIT + 1, roster);
		turnsTo(GameState.LOGIN_SCREEN);
		holdsAfter(0, null);
		turnsTo(GameState.LOGGED_IN);
		holdsAfter(WAIT, null);
	}

	@Test
	public void aReadingWithNothingToReadEndsTheLastOne()
	{
		final MessageTypes roster = new MessageTypes("planted", "fingerprint", "a");
		game.part(Readings.class).held = roster;
		turnsTo(GameState.LOGGED_IN);
		holdsAfter(WAIT + 1, roster);
		game.part(Readings.class).held = null;
		holdsAfter(INTERVAL, null);
	}

	@Test
	public void aReadingThatFailsTellsItsFaultAndTheNextOneFollowsTheInterval()
	{
		game.part(Readings.class).broken = true;
		turnsTo(GameState.LOGGED_IN);
		readsAfter(WAIT, 0);
		Throwable fault = null;
		try
		{
			game.ticks(1);
		} catch (final AssertionError e)
		{
			fault = e.getCause();
		}
		assertTrue(String.valueOf(fault), String.valueOf(fault).contains("planted"));
		game.part(Readings.class).broken = false;
		readsAfter(INTERVAL - 1, 1);
		readsAfter(1, 2);
	}

	@Test
	public void aReconnectReadsAfterTheWaitAndCountsTheIntervalFromThere()
	{
		turnsTo(GameState.LOGGED_IN);
		readsAfter(WAIT + 1, 1);
		readsAfter(INTERVAL - 1, 1);
		game.part(Polled.class).resetForReconnect();
		readsAfter(WAIT, 1);
		readsAfter(1, 2);
		readsAfter(INTERVAL - 1, 2);
		readsAfter(1, 3);
	}
}
