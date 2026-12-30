/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Optional;

import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.core.counters.TickCounter;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.emitters.CaptureEmitter;

public abstract class CapturePollObserver extends LoginBaseObserver
{
	private final CaptureEmitter emitter;
	private final TickCounter warmup;
	private final TickCounter repoll;
	private volatile boolean armed;

	protected CapturePollObserver(final CaptureEmitter emitter, final int warmupTickWait,
	        final int repollInterval) {
		this.emitter = emitter;
		this.warmup = new TickCounter(warmupTickWait + 1);
		this.repoll = new TickCounter(repollInterval);
	}

	public final Optional<MessageTypes> currentSnapshot()
	{
		return emitter.snapshotNow();
	}

	protected final void emitSnapshot()
	{
		emitter.emit();
	}

	@Override
	protected final void onLoginScreen()
	{
		armed = false;
		warmup.reset();
		repoll.reset();
		emitter.forget();
	}

	@Override
	protected final void onLoggedIn()
	{
		armed = true;
		warmup.reset();
	}

	@Override
	protected final void emitFreshSnapshot()
	{
		emitter.clearFingerprint();
		armed = true;
		warmup.reset();
	}

	@Subscribe
	public final void onGameTick(final GameTick tick)
	{
		if (!isLoggedIn())
		{
			return;
		}
		if (armed)
		{
			if (!warmup.tickAndReady())
			{
				return;
			}
			armed = false;
			repoll.reset();
			emitSnapshot();
			return;
		}
		if (repoll.tickAndReady())
		{
			repoll.reset();
			emitSnapshot();
		}
	}
}
