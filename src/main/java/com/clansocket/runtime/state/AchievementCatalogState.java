/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Singleton;

import com.clansocket.core.counters.TickCounter;
import com.clansocket.core.types.AchievementCatalogTypes;

import lombok.extern.slf4j.Slf4j;
import com.clansocket.core.constants.AchievementConstants;

@Slf4j
@Singleton
public final class AchievementCatalogState
{
	private final Map<Integer, AchievementCatalogTypes> catalogById = new HashMap<>();
	private final TickCounter warmup = new TickCounter(AchievementConstants.CA_WARMUP_TICKS);
	private boolean catalogLoaded;
	private boolean abandoned;
	private int retries;

	public void reset()
	{
		catalogById.clear();
		catalogLoaded = false;
		abandoned = false;
		warmup.reset();
		retries = 0;
	}

	public void readAgain()
	{
		if (catalogLoaded)
		{
			catalogLoaded = false;
			warmup.skipToReady();
		}
	}

	public Map<Integer, AchievementCatalogTypes> catalog()
	{
		return catalogById;
	}

	public boolean isCatalogLoaded()
	{
		return catalogLoaded;
	}

	public boolean tickShouldPrime()
	{
		return !abandoned && warmup.tickAndReady();
	}

	public void markLoaded(final List<AchievementCatalogTypes> entries)
	{
		catalogById.clear();
		for (final AchievementCatalogTypes e : entries)
		{
			catalogById.put(e.taskId, e);
		}
		catalogLoaded = true;
	}

	public void recordLoadFailure()
	{
		retries++;
		if (retries >= AchievementConstants.CA_MAX_PRIME_RETRIES)
		{
			log.warn("ClanSocket CA: catalog never loaded after {} retries, abandoning", retries);
			abandoned = true;
		} else
		{
			warmup.skipToReady();
		}
	}
}
