/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.readers;

import java.util.ArrayList;
import java.util.List;

import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.StructComposition;

import com.clansocket.core.types.AchievementCatalogTypes;
import com.clansocket.core.constants.AchievementConstants;
import com.clansocket.core.rules.StringRule;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class AchievementCatalogReader
{
	private AchievementCatalogReader() {
	}

	public static List<AchievementCatalogTypes> readAll(final Client client)
	{
		final EnumComposition bossEnum = client.getEnum(AchievementConstants.BOSS_NAMES_ENUM_ID);
		final List<AchievementCatalogTypes> entries = new ArrayList<>();
		for (int tierIdx = 0; tierIdx < AchievementConstants.TIER_ENUM_IDS.length; tierIdx++)
		{
			readTier(client, bossEnum, tierIdx, entries);
		}
		return entries;
	}

	private static void readTier(final Client client, final EnumComposition bossEnum, final int tierIdx,
	        final List<AchievementCatalogTypes> out)
	{
		final int enumId = AchievementConstants.TIER_ENUM_IDS[tierIdx];
		final EnumComposition tierEnum = client.getEnum(enumId);
		if (tierEnum == null)
		{
			log.debug("ClanSocket CA: missing tier enum {}", enumId);
			return;
		}
		for (final int structId : tierEnum.getIntVals())
		{
			final AchievementCatalogTypes entry = buildEntry(client, bossEnum, structId, tierIdx);
			if (entry != null)
			{
				out.add(entry);
			}
		}
	}

	private static AchievementCatalogTypes buildEntry(final Client client, final EnumComposition bossEnum,
	        final int structId, final int tierIdx)
	{
		final StructComposition struct = client.getStructComposition(structId);
		if (struct == null)
		{
			log.debug("ClanSocket CA: missing struct {}", structId);
			return null;
		}
		final int taskId = struct.getIntValue(AchievementConstants.STRUCT_PARAM_TASK_ID);
		final String name = struct.getStringValue(AchievementConstants.STRUCT_PARAM_NAME);
		final String desc = struct.getStringValue(AchievementConstants.STRUCT_PARAM_DESC);
		final int typeId = struct.getIntValue(AchievementConstants.STRUCT_PARAM_TYPE_ID);
		final int bossId = struct.getIntValue(AchievementConstants.STRUCT_PARAM_BOSS_ID);
		final String typeName = AchievementConstants.TYPE_NAMES.getOrDefault(typeId,
		        AchievementConstants.UNKNOWN_TYPE);
		final String bossName = resolveBossName(bossEnum, bossId);
		return new AchievementCatalogTypes(taskId, name, desc, AchievementConstants.TIER_NAMES[tierIdx], typeName,
		        AchievementConstants.TIER_POINTS[tierIdx], bossId, bossName);
	}

	private static String resolveBossName(final EnumComposition bossEnum, final int bossId)
	{
		if (bossEnum == null)
		{
			return AchievementConstants.UNKNOWN_BOSS;
		}
		final String name = bossEnum.getStringValue(bossId);
		return StringRule.isEmpty(name) ? AchievementConstants.UNKNOWN_BOSS : name;
	}
}
