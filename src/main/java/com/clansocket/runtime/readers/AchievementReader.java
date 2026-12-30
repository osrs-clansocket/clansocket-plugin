/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.readers;

import java.util.HashSet;
import java.util.Set;

import net.runelite.api.Client;

import com.clansocket.core.constants.AchievementConstants;

public final class AchievementReader
{
	private AchievementReader() {
	}

	public static Set<Integer> readCompletedTaskIds(final Client client)
	{
		final Set<Integer> completed = new HashSet<>();
		for (int varpIdx = 0; varpIdx < AchievementConstants.COMPLETION_VARP_IDS.length; varpIdx++)
		{
			final int varp = client.getVarpValue(AchievementConstants.COMPLETION_VARP_IDS[varpIdx]);
			if (varp == 0)
			{
				continue;
			}
			final int base = varpIdx * AchievementConstants.BITS_PER_VARP;
			for (int bit = 0; bit < AchievementConstants.BITS_PER_VARP; bit++)
			{
				if ((varp & (1 << bit)) != 0)
				{
					completed.add(base + bit);
				}
			}
		}
		return completed;
	}
}
