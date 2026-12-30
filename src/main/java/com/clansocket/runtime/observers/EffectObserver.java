/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.state.ValueState;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.readers.LocationReader;
import com.clansocket.core.constants.PlayerConstants;

@Singleton
public class EffectObserver extends LoginBaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private LocationReader locationContext;

	private final ValueState<Boolean> poisonLatch = new ValueState<>(false);
	private final ValueState<Boolean> venomLatch = new ValueState<>(false);
	private final ValueState<Boolean> diseaseLatch = new ValueState<>(false);
	private final ValueState<Boolean> coldLatch = new ValueState<>(false);
	private boolean isAtWintertodt;

	@Override
	protected void onLoginScreen()
	{
		isAtWintertodt = false;
		resetLatches();
	}

	@Override
	protected void emitFreshSnapshot()
	{
		resetLatches();
		update();
	}

	@Override
	protected SwitchRegistry source()
	{
		return SwitchRegistry.STATUS_EFFECTS;
	}

	@Override
	protected void emitPresentState()
	{
		poisonLatch.reset();
		venomLatch.reset();
		diseaseLatch.reset();
		coldLatch.reset();
		update();
	}

	private void resetLatches()
	{
		poisonLatch.preset(false);
		venomLatch.preset(false);
		diseaseLatch.preset(false);
		coldLatch.preset(false);
	}

	@Subscribe
	public void onVarbitChanged(final VarbitChanged event)
	{
		if (!streams.allows(source()))
		{
			return;
		}
		if (event.getVarpId() == VarPlayerID.POISON || event.getVarpId() == VarPlayerID.DISEASE
		        || event.getVarbitId() == VarbitID.WINT_WARMTH)
		{
			update();
		}
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		final Player local = client.getLocalPlayer();
		final WorldPoint here = local == null ? null : locationContext.resolvePoint(local);
		if (here == null || isAtWintertodt == (here.getRegionID() == PlayerConstants.WINTERTODT_REGION))
		{
			return;
		}
		isAtWintertodt = !isAtWintertodt;
		if (streams.allows(source()))
		{
			update();
		}
	}

	private void update()
	{
		if (!isLoggedIn())
		{
			return;
		}
		final int poison = client.getVarpValue(VarPlayerID.POISON);
		final int disease = client.getVarpValue(VarPlayerID.DISEASE);
		final int warmth = client.getVarbitValue(VarbitID.WINT_WARMTH);
		final boolean venomed = poison >= PlayerConstants.VENOM_THRESHOLD;
		emitIfChanged(poisonLatch, "POISON", poison > 0 && !venomed);
		emitIfChanged(venomLatch, "VENOM", venomed);
		emitIfChanged(diseaseLatch, "DISEASE", disease > 0);
		emitIfChanged(coldLatch, "COLD", isAtWintertodt && warmth == 0);
	}

	private void emitIfChanged(final ValueState<Boolean> latch, final String effect, final boolean current)
	{
		if (latch.update(current))
		{
			batcher.enqueue(new MessageTypes("status_effect", "effect", effect, "active", current, "where",
			        locationContext.capture()));
		}
	}
}
