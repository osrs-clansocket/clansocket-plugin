/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.GameState;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.core.state.CompletionState;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.DiaryTypes;
import com.clansocket.runtime.readers.LocationReader;
import com.clansocket.core.constants.DiaryConstants;
import com.clansocket.core.constants.TickConstants;
import com.clansocket.core.counters.TickCounter;

@Singleton
public class DiaryObserver extends LoginBaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private LocationReader locationContext;

	private final CompletionState<Integer> last = new CompletionState<>();
	private final TickCounter warmup = new TickCounter(TickConstants.LOGIN_WARMUP_TICKS);
	private boolean dirty;

	@Override
	protected void onLoginScreen()
	{
		last.clear();
		warmup.reset();
		dirty = false;
	}

	@Override
	protected void onOtherGameState(final GameState state)
	{
		if (state == GameState.HOPPING)
		{
			onLoginScreen();
		}
	}

	@Override
	protected void emitFreshSnapshot()
	{
		last.disarm();
		warmup.reset();
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (!streams.allows(SwitchRegistry.DIARIES))
		{
			last.clear();
			return;
		}
		if (!isLoggedIn())
		{
			return;
		}
		if (dirty && last.hasReading())
		{
			Arrays.stream(DiaryConstants.ALL).forEach(this::readAndTell);
		}
		dirty = false;
		if (!last.isArmed() && warmup.tickAndReady())
		{
			emitSnapshot();
			last.arm();
		}
	}

	@Subscribe
	public void onVarbitChanged(final VarbitChanged event)
	{
		dirty |= DiaryConstants.BY_VARBIT.containsKey(event.getVarbitId());
	}

	private boolean readAndTell(final DiaryConstants.Entry e)
	{
		final boolean now = client.getVarbitValue(e.varbit) > 0;
		if (last.completes(e.varbit, now))
		{
			batcher.enqueue(new MessageTypes("diary_completed", "region", e.region, "tier", e.tier, "diariesCompletedBefore",
			        countTierCompletedBefore(e), "where", locationContext.capture()));
		}
		return now;
	}

	private int countTierCompletedBefore(final DiaryConstants.Entry justCompleted)
	{
		return (int) Arrays.stream(DiaryConstants.ALL).filter(other -> other.varbit != justCompleted.varbit
		        && other.tier.equals(justCompleted.tier) && last.isComplete(other.varbit)).count();
	}

	private void emitSnapshot()
	{
		final List<DiaryTypes> out = new ArrayList<>(DiaryConstants.ALL.length);
		for (final DiaryConstants.Entry e : DiaryConstants.ALL)
		{
			out.add(new DiaryTypes(e.region, e.tier, readAndTell(e)));
		}
		final String hash = FingerprintHashing.ofMapped(out, e -> new Object[]{e.complete});
		batcher.enqueue(new MessageTypes("diaries", "hash", hash, "diaries", Collections.unmodifiableList(out)));
	}
}
