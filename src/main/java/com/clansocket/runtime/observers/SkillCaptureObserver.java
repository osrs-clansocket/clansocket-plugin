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

import net.runelite.api.Skill;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.CaptureTickObserver;
import com.clansocket.core.state.TriggerState;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.SkillTypes;
import com.clansocket.core.constants.TickConstants;
import com.clansocket.core.hashing.FingerprintHashing;

@Singleton
public class SkillCaptureObserver extends CaptureTickObserver
{
	private static final Skill[] SKILLS = Skill.values();

	@Inject
	private SwitchPredicate streams;

	private final TriggerState sent = new TriggerState()
	{
		@Override
		public void clear()
		{
			disarm();
		}
	};

	public SkillCaptureObserver() {
		super(TickConstants.LOGIN_WARMUP_TICKS);
	}

	@Override
	protected TriggerState state()
	{
		return sent;
	}

	@Override
	protected SwitchRegistry source()
	{
		return SwitchRegistry.SKILLS_SNAPSHOT;
	}

	@Override
	protected boolean configAllows()
	{
		return streams.allows(source());
	}

	@Override
	protected void buildAndEmit()
	{
		final int[] experience = Arrays.stream(SKILLS).mapToInt(client::getSkillExperience).toArray();
		final int[] levels = Arrays.stream(SKILLS).mapToInt(client::getRealSkillLevel).toArray();
		final List<SkillTypes> entries = new ArrayList<>(SKILLS.length);
		for (final Skill skill : SKILLS)
		{
			entries.add(new SkillTypes(skill.name(), client.getRealSkillLevel(skill),
			        client.getBoostedSkillLevel(skill), client.getSkillExperience(skill)));
		}
		batcher.enqueue(new MessageTypes("stats", "hash", FingerprintHashing.of(experience, levels), "skills",
		        Collections.unmodifiableList(entries)));
	}
}
