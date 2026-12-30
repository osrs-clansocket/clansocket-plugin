/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.runtime.observers.CapturePollObserver;
import com.clansocket.core.constants.ClanConstants;
import com.clansocket.runtime.emitters.ClanTitleEmitter;

@Singleton
public class ClanTitleObserver extends CapturePollObserver
{
	@Inject
	public ClanTitleObserver(final ClanTitleEmitter emitter) {
		super(emitter, ClanConstants.CLAN_SETTINGS_TICK_WAIT, ClanConstants.TITLES_REPOLL_TICKS);
	}
}
