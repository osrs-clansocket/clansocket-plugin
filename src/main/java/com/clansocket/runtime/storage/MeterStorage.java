/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.storage;

import java.util.concurrent.atomic.AtomicLong;

import net.runelite.client.config.ConfigManager;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.collections.MeterCollection;

public final class MeterStorage
{
	private MeterStorage() {
	}

	public static void load(final ConfigManager mgr, final AtomicLong[] counts, final MeterCollection[] rates)
	{
		for (int i = 0; i < SwitchRegistry.ALL.size(); i++)
		{
			final SwitchRegistry gate = SwitchRegistry.ALL.get(i);
			final Long c = mgr.getRSProfileConfiguration(SocketConstants.CONFIG_GROUP, countConfigKey(gate),
			        long.class);
			counts[i].set(c == null ? 0L : c);
			final Long t = mgr.getRSProfileConfiguration(SocketConstants.CONFIG_GROUP, lastEventAtConfigKey(gate),
			        long.class);
			rates[i].setLastEventAt(t == null ? 0L : t);
		}
	}

	public static void flush(final ConfigManager mgr, final AtomicLong[] counts, final MeterCollection[] rates)
	{
		if (mgr.getRSProfileKey() == null)
		{
			return;
		}
		for (int i = 0; i < SwitchRegistry.ALL.size(); i++)
		{
			final SwitchRegistry gate = SwitchRegistry.ALL.get(i);
			mgr.setRSProfileConfiguration(SocketConstants.CONFIG_GROUP, countConfigKey(gate), counts[i].get());
			mgr.setRSProfileConfiguration(SocketConstants.CONFIG_GROUP, lastEventAtConfigKey(gate),
			        rates[i].lastEventAt());
		}
	}

	public static void reset(final ConfigManager mgr, final AtomicLong[] counts, final MeterCollection[] rates)
	{
		for (int i = 0; i < counts.length; i++)
		{
			counts[i].set(0L);
			rates[i].setLastEventAt(0L);
		}
		if (mgr.getRSProfileKey() == null)
		{
			return;
		}
		for (final SwitchRegistry gate : SwitchRegistry.ALL)
		{
			mgr.unsetRSProfileConfiguration(SocketConstants.CONFIG_GROUP, countConfigKey(gate));
			mgr.unsetRSProfileConfiguration(SocketConstants.CONFIG_GROUP, lastEventAtConfigKey(gate));
		}
	}

	private static String countConfigKey(final SwitchRegistry gate)
	{
		return "count." + normalizeKey(gate.displayName());
	}

	private static String lastEventAtConfigKey(final SwitchRegistry gate)
	{
		return "lastat." + normalizeKey(gate.displayName());
	}

	private static String normalizeKey(final String displayName)
	{
		return displayName.toLowerCase().replace(' ', '_').replace('-', '_');
	}
}
