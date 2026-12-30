/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.state.TriggerState;
import com.clansocket.core.counters.TickCounter;

public abstract class CaptureTickObserver extends LoginBaseObserver
{
	protected final TickCounter warmup;

	protected CaptureTickObserver(final int warmupTickThreshold) {
		this.warmup = new TickCounter(warmupTickThreshold);
	}

	protected abstract TriggerState state();

	protected abstract boolean configAllows();

	protected abstract void buildAndEmit();

	protected void onDisallowedTick()
	{
	}

	protected void onArmedTick()
	{
	}

	@Override
	protected final void onLoginScreen()
	{
		warmup.reset();
		state().clear();
	}

	@Override
	protected final void emitFreshSnapshot()
	{
		if (!configAllows() || !isLoggedIn())
		{
			return;
		}
		state().disarm();
		warmup.skipToReady();
		buildAndEmit();
		state().arm();
	}

	@Subscribe
	public final void onGameTick(final GameTick tick)
	{
		if (!configAllows())
		{
			onDisallowedTick();
			return;
		}
		if (!isLoggedIn())
		{
			return;
		}
		if (state().isArmed())
		{
			onArmedTick();
		} else if (warmup.tickAndReady())
		{
			buildAndEmit();
			state().arm();
		}
	}
}
