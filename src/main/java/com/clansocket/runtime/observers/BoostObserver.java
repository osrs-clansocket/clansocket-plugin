/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Skill;
import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.runtime.observers.CaptureLatchObserver;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.BoostTypes;

@Singleton
public class BoostObserver extends CaptureLatchObserver<Long>
{
	private static final Skill[] SKILLS = Skill.values();

	@Inject
	private SwitchPredicate streams;

	@Override
	protected SwitchRegistry source()
	{
		return SwitchRegistry.BOOSTS;
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (!streams.allows(source()) || !isLoggedIn())
		{
			return;
		}
		long sig = 1L;
		for (final Skill s : SKILLS)
		{
			sig = sig * FingerprintHashing.HASH_PRIME + (client.getBoostedSkillLevel(s) - client.getRealSkillLevel(s));
		}
		if (!latch.update(sig))
		{
			return;
		}
		final List<BoostTypes> entries = new ArrayList<>();
		for (final Skill s : SKILLS)
		{
			final int diff = client.getBoostedSkillLevel(s) - client.getRealSkillLevel(s);
			if (diff != 0)
			{
				entries.add(new BoostTypes(s.name(), diff));
			}
		}
		batcher.enqueue(new MessageTypes("boosts", "hash", FingerprintHashing.of(sig), "boosts", Collections.unmodifiableList(entries)));
	}
}
