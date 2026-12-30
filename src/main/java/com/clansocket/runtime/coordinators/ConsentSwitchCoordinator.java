/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.coordinators;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.client.config.ConfigManager;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.rules.PresetRule;
import com.clansocket.core.rules.StringRule;
import com.clansocket.runtime.state.ClanState;
import com.clansocket.runtime.writers.PresetWriter;
import com.clansocket.presentation.strings.SocketStrings;

import lombok.extern.slf4j.Slf4j;
import com.clansocket.presentation.views.ConsentView;

@Slf4j
@Singleton
public final class ConsentSwitchCoordinator
{
	@Inject
	private ConfigManager configMgr;
	@Inject
	private ConsentView questions;
	@Inject
	private PresetWriter presetApplier;
	@Inject
	private ClanState clan;
	private final Set<String> writing = ConcurrentHashMap.newKeySet();
	private final Set<String> open = ConcurrentHashMap.newKeySet();

	public boolean isWriting(final String key)
	{
		return writing.contains(key);
	}

	public boolean holds(final String key, final String newValue)
	{
		if (!PresetRule.isAsked(key, newValue))
		{
			return false;
		}
		write(key, Boolean.FALSE.toString());
		ask(key);
		return true;
	}

	public void ask(final String key)
	{
		question(key, () -> write(key, Boolean.TRUE.toString()));
	}

	public void promptClanModeSwitch(final Runnable onAccept)
	{
		final String key = SocketConstants.CONFIG_KEY_MODE;
		write(key, SocketConfig.ConfigMode.MANUAL.name());
		question(key, () ->
		{
			presetApplier.seedClanCanonicalFromCurrent();
			keepModeClan(clan.told().getName());
			write(key, SocketConfig.ConfigMode.CLAN.name());
			onAccept.run();
		});
	}

	public void followClan()
	{
		final ClanState.Standing standing = clan.told();
		final String held = configMgr.getConfiguration(SocketConstants.CONFIG_GROUP, SocketConstants.CONFIG_KEY_MODE_CLAN);
		if (standing.isWithout())
		{
			if (standing.isLasting())
			{
				endClanMode();
			}
			return;
		}
		if (StringRule.isEmpty(held))
		{
			keepModeClan(standing.getName());
		} else if (!held.equals(standing.getName()))
		{
			endClanMode();
		}
	}

	private void endClanMode()
	{
		log.info("ClanSocket clan mode ends with its clan");
		write(SocketConstants.CONFIG_KEY_MODE, SocketConfig.ConfigMode.MANUAL.name());
	}

	private void keepModeClan(final String name)
	{
		write(SocketConstants.CONFIG_KEY_MODE_CLAN, name == null ? "" : name);
	}

	private void question(final String key, final Runnable onAccept)
	{
		if (!open.add(key))
		{
			return;
		}
		final String[] copy = SocketStrings.CONSENT_COPY.get(key);
		questions.confirm(copy[0], copy[1], accepted ->
		{
			open.remove(key);
			if (accepted)
			{
				onAccept.run();
				return;
			}
			log.info("ClanSocket consent declined for {}", key);
		});
	}

	private void write(final String key, final String value)
	{
		writing.add(key);
		try
		{
			configMgr.setConfiguration(SocketConstants.CONFIG_GROUP, key, value);
		} finally
		{
			writing.remove(key);
		}
	}
}
