/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;

public class LoginObserverTest
{
	private final GameObserverFixture game = new GameObserverFixture();

	@Before
	public void observes()
	{
		game.observes(LoginObserver.class);
	}

	@After
	public void ends()
	{
		game.close();
	}

	private void turns(final GameState... states)
	{
		for (final GameState state : states)
		{
			final GameStateChanged change = new GameStateChanged();
			change.setGameState(state);
			game.posts(change);
		}
	}

	@Test
	public void theLoginScreenAtTheStartOfTheClientSendsNothing()
	{
		turns(GameState.LOGIN_SCREEN, GameState.LOGIN_SCREEN);
		assertEquals(0, game.sent("logout").size());
		assertEquals(0, game.sent("login_state").size());
	}

	@Test
	public void eachLoginAndEachLogoutIsSentOnce()
	{
		turns(GameState.LOGIN_SCREEN, GameState.LOGGED_IN, GameState.LOADING, GameState.LOGGED_IN);
		assertEquals(1, game.sent("login_state").size());
		assertEquals("LOGGED_IN", game.sent("login_state").get(0).get("state"));
		turns(GameState.LOGIN_SCREEN, GameState.LOGIN_SCREEN);
		assertEquals(1, game.sent("logout").size());
		turns(GameState.LOGGED_IN);
		assertEquals(2, game.sent("login_state").size());
	}
}
