/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import javax.inject.Singleton;

import net.runelite.api.Skill;

import com.clansocket.core.state.TriggerState;

@Singleton
public class ExperienceState extends TriggerState
{
	private final int[] lastXp = new int[Skill.values().length];
	private final int[] lastRealLevel = new int[Skill.values().length];

	public int getXp(final Skill skill)
	{
		return lastXp[skill.ordinal()];
	}

	public void setXp(final Skill skill, final int xp)
	{
		lastXp[skill.ordinal()] = xp;
	}

	public int getRealLevel(final Skill skill)
	{
		return lastRealLevel[skill.ordinal()];
	}

	public void setRealLevel(final Skill skill, final int level)
	{
		lastRealLevel[skill.ordinal()] = level;
	}

	@Override
	public void clear()
	{
		for (int i = 0; i < lastXp.length; i++)
		{
			lastXp[i] = 0;
			lastRealLevel[i] = 0;
		}
		disarm();
	}
}
