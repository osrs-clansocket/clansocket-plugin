/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Skill;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.runtime.observers.CaptureLatchObserver;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.constants.PlayerConstants;

@Singleton
public class PlayerObserver extends CaptureLatchObserver<Long>
{
	@Inject
	private SwitchPredicate streams;

	@Override
	protected SwitchRegistry source()
	{
		return SwitchRegistry.VITALS;
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (!streams.allows(source()) || !isLoggedIn())
		{
			return;
		}
		final int energy = client.getEnergy() / PlayerConstants.ENERGY_DIVISOR;
		final int weight = client.getWeight();
		final int spec = client.getVarpValue(VarPlayerID.SA_ENERGY) / PlayerConstants.SPEC_DIVISOR;
		final int hitpoints = client.getBoostedSkillLevel(Skill.HITPOINTS);
		final int prayer = client.getBoostedSkillLevel(Skill.PRAYER);
		final int maxHitpoints = client.getRealSkillLevel(Skill.HITPOINTS);
		final int maxPrayer = client.getRealSkillLevel(Skill.PRAYER);
		if (!latch.update(FingerprintHashing.rollingLong(energy, weight, spec, hitpoints, prayer, maxHitpoints, maxPrayer)))
		{
			return;
		}
		batcher.enqueue(new MessageTypes("vitals", "energy", energy, "weight", weight, "spec", spec, "hitpoints", hitpoints,
		        "prayer", prayer, "maxHitpoints", maxHitpoints, "maxPrayer", maxPrayer));
	}
}
