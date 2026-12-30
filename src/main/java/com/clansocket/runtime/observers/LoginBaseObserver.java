/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.BaseObserver;

public abstract class LoginBaseObserver extends BaseObserver
{
	@Subscribe
	public final void onGameStateChanged(final GameStateChanged event)
	{
		final GameState state = event.getGameState();
		if (state == GameState.LOGIN_SCREEN)
		{
			onLoginScreen();
		} else if (state == GameState.LOGGED_IN)
		{
			onLoggedIn();
		} else
		{
			onOtherGameState(state);
		}
	}

	protected void onLoginScreen()
	{
	}

	protected void onLoggedIn()
	{
	}

	protected void onOtherGameState(final GameState state)
	{
	}

	public void resetForReconnect()
	{
		if (isLoggedIn())
		{
			emitFreshSnapshot();
		}
	}

	protected void emitFreshSnapshot()
	{
	}

	protected SwitchRegistry source()
	{
		return null;
	}

	public final void switchedOn(final SwitchRegistry gate)
	{
		if (gate.equals(source()) && isLoggedIn())
		{
			emitPresentState();
		}
	}

	protected void emitPresentState()
	{
		emitFreshSnapshot();
	}
}
