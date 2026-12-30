/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import javax.inject.Singleton;

import net.runelite.api.GameState;

import com.clansocket.runtime.observers.CaptureLatchObserver;
import com.clansocket.core.types.MessageTypes;

@Singleton
public class LoginObserver extends CaptureLatchObserver<GameState>
{
	@Override
	protected void onLoginScreen()
	{
		if (latch.current() == GameState.LOGGED_IN)
		{
			batcher.sendLogout();
		}
		latch.preset(GameState.LOGIN_SCREEN);
	}

	@Override
	protected void onLoggedIn()
	{
		if (latch.update(GameState.LOGGED_IN))
		{
			batcher.enqueue(new MessageTypes("login_state", "state", GameState.LOGGED_IN.name()));
		}
	}

	@Override
	protected void emitFreshSnapshot()
	{
		final GameState state = client.getGameState();
		if (state == null)
		{
			return;
		}
		batcher.enqueue(new MessageTypes("login_state", "state", state.name()));
		latch.preset(state);
	}
}
