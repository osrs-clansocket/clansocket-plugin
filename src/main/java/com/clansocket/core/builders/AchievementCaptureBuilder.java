/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.builders;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.AchievementCatalogTypes;
import com.clansocket.core.types.AchievementTypes;
import com.clansocket.core.constants.AchievementConstants;

public final class AchievementCaptureBuilder
{
	private AchievementCaptureBuilder() {
	}

	public static MessageTypes build(final Set<Integer> completed, final Map<Integer, AchievementCatalogTypes> catalogById)
	{
		final Map<String, Integer> tierCounts = countByTier(completed, catalogById);
		final List<Integer> sorted = new ArrayList<>(completed);
		Collections.sort(sorted);
		final List<AchievementTypes> tasks = new ArrayList<>(sorted.size());
		for (final Integer taskId : sorted)
		{
			final AchievementCatalogTypes entry = catalogById.get(taskId);
			tasks.add(new AchievementTypes(taskId, entry == null ? null : entry.name));
		}
		return new MessageTypes("combat_achievements_snapshot", "hash", FingerprintHashing.of(tierCounts, sorted), "tierCounts",
		        Collections.unmodifiableMap(tierCounts), "totalCompleted", completed.size(), "completedTasks",
		        Collections.unmodifiableList(tasks));
	}

	private static Map<String, Integer> countByTier(final Set<Integer> completed,
	        final Map<Integer, AchievementCatalogTypes> catalogById)
	{
		final Map<String, Integer> tierCounts = new LinkedHashMap<>();
		for (final String tier : AchievementConstants.TIER_NAMES)
		{
			tierCounts.put(tier, 0);
		}
		for (final Integer taskId : completed)
		{
			final AchievementCatalogTypes entry = catalogById.get(taskId);
			if (entry != null)
			{
				tierCounts.merge(entry.tier, 1, Integer::sum);
			}
		}
		return tierCounts;
	}
}
