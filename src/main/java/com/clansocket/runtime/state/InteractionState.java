/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import javax.inject.Singleton;

import com.clansocket.core.constants.CombatConstants;
import com.clansocket.core.types.InteractionTypes;

@Singleton
public final class InteractionState
{
	private static final InteractionTypes UNKNOWN = new InteractionTypes(CombatConstants.INTERACT_KIND_UNKNOWN, null,
	        null);

	private InteractionTypes last = UNKNOWN;
	private int hpCache = -1;

	public void recordNpc(final int id, final String name)
	{
		last = new InteractionTypes(CombatConstants.INTERACT_KIND_NPC, id, name);
	}

	public void recordPlayer()
	{
		last = new InteractionTypes(CombatConstants.INTERACT_KIND_PLAYER, null, null);
	}

	public void updateHp(final int hp)
	{
		if (hp > 0)
		{
			hpCache = hp;
		}
	}

	public InteractionTypes last()
	{
		return last;
	}

	public Integer hpBefore()
	{
		return hpCache > 0 ? hpCache : null;
	}

	public void reset()
	{
		hpCache = -1;
		last = UNKNOWN;
	}
}
