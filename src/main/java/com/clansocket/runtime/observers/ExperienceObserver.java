/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.EnumMap;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Skill;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.core.constants.TickConstants;
import com.clansocket.core.counters.TickCounter;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.runtime.readers.LocationReader;
import com.clansocket.runtime.state.ExperienceState;

@Singleton
public class ExperienceObserver extends LoginBaseObserver
{
	@Inject
	private ExperienceState state;
	@Inject
	private SwitchPredicate streams;
	@Inject
	private LocationReader locationContext;

	private final Map<Skill, Integer> pending = new EnumMap<>(Skill.class);
	private final TickCounter warmup = new TickCounter(TickConstants.LOGIN_WARMUP_TICKS);

	@Override
	protected void onLoginScreen()
	{
		pending.clear();
		warmup.reset();
		state.clear();
	}

	@Subscribe
	public void onStatChanged(final StatChanged event)
	{
		if (!state.isArmed())
		{
			return;
		}
		final Skill skill = event.getSkill();
		final int xpBefore = state.getXp(skill);
		final int levelBefore = state.getRealLevel(skill);
		state.setXp(skill, event.getXp());
		state.setRealLevel(skill, event.getLevel());
		final int gained = event.getXp() - xpBefore;
		if (gained > 0 && streams.allows(SwitchRegistry.XP_GAINS))
		{
			pending.merge(skill, gained, Integer::sum);
		}
		if (event.getLevel() > levelBefore && levelBefore > 0 && streams.allows(SwitchRegistry.LEVEL_UPS))
		{
			batcher.enqueue(new MessageTypes("level_up", "skill", skill.name(), "level", event.getLevel(),
			        "levelBefore", levelBefore, "xpBefore", (long) xpBefore, "xpGained", gained, "where",
			        locationContext.capture()));
		}
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (!state.isArmed())
		{
			readFirst();
		}
		if (streams.allows(SwitchRegistry.XP_GAINS))
		{
			pending.forEach((skill, gained) -> batcher.enqueue(new MessageTypes("xp_gained", "skill", skill.name(),
			        "xp", client.getSkillExperience(skill), "delta", gained)));
		}
		pending.clear();
	}

	private void readFirst()
	{
		if (!isLoggedIn() || !warmup.tickAndReady())
		{
			return;
		}
		for (final Skill skill : Skill.values())
		{
			state.setXp(skill, client.getSkillExperience(skill));
			state.setRealLevel(skill, client.getRealSkillLevel(skill));
		}
		state.arm();
	}
}
