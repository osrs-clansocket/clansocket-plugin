/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.events.ClanMemberJoined;
import net.runelite.api.events.ClanMemberLeft;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.observers.CapturePollObserver;
import com.clansocket.core.constants.ClanConstants;
import com.clansocket.runtime.emitters.ClanRosterEmitter;

@Singleton
public class ClanRosterObserver extends CapturePollObserver
{
	@Inject
	public ClanRosterObserver(final ClanRosterEmitter emitter) {
		super(emitter, ClanConstants.CLAN_SETTINGS_TICK_WAIT, ClanConstants.ROSTER_REPOLL_TICKS);
	}

	@Subscribe
	public void onClanMemberJoined(final ClanMemberJoined event)
	{
		if (isLoggedIn())
		{
			emitSnapshot();
		}
	}

	@Subscribe
	public void onClanMemberLeft(final ClanMemberLeft event)
	{
		if (isLoggedIn())
		{
			emitSnapshot();
		}
	}
}
