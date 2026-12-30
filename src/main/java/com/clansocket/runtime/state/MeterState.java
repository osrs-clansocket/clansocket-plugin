/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.client.config.ConfigManager;

import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.storage.MeterStorage;
import com.clansocket.runtime.collections.MeterCollection;

@Singleton
public class MeterState
{
	private final ConfigManager configManager;
	private final AtomicLong[] counts;
	private final MeterCollection[] rates;
	private volatile String loadedProfile;

	@Inject
	public MeterState(final ConfigManager configManager) {
		this.configManager = configManager;
		final int n = SwitchRegistry.ALL.size();
		this.counts = new AtomicLong[n];
		this.rates = new MeterCollection[n];
		for (int i = 0; i < n; i++)
		{
			counts[i] = new AtomicLong();
			rates[i] = new MeterCollection();
		}
	}

	public long count(final SwitchRegistry gate)
	{
		return counts[gate.ordinal()].get();
	}

	public void bump(final SwitchRegistry gate)
	{
		final int idx = gate.ordinal();
		counts[idx].incrementAndGet();
		rates[idx].bump();
	}

	public void fillRateSnapshot(final SwitchRegistry gate, final int[] out)
	{
		rates[gate.ordinal()].fillSnapshot(out);
	}

	public long lastEventAt(final SwitchRegistry gate)
	{
		return rates[gate.ordinal()].lastEventAt();
	}

	public void loadCounts()
	{
		final String profile = configManager.getRSProfileKey();
		MeterStorage.load(configManager, counts, rates);
		loadedProfile = profile;
	}

	public void flushCounts()
	{
		if (Objects.equals(loadedProfile, configManager.getRSProfileKey()))
		{
			MeterStorage.flush(configManager, counts, rates);
		}
	}

	public void resetCounts()
	{
		MeterStorage.reset(configManager, counts, rates);
	}
}
