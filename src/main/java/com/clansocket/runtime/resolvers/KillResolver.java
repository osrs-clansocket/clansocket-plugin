/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.resolvers;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.client.config.ConfigManager;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.rules.StringRule;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.clansocket.core.constants.LootConstants;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public final class KillResolver
{
	@Inject
	private ConfigManager configManager;

	@Inject
	private Gson gson;

	public Integer bumpAndLookup(final String npcName, final String lootType)
	{
		if (StringRule.isEmpty(npcName))
		{
			return null;
		}
		final Integer broadcast = configManager.getRSProfileConfiguration(LootConstants.KILL_COUNT_GROUP,
		        npcName.toLowerCase(), int.class);
		if (broadcast != null)
		{
			return broadcast;
		}
		return bumpOurCounter(npcName, lootType);
	}

	private Integer bumpOurCounter(final String npcName, final String lootType)
	{
		final Integer counted = counted(npcName, lootType);
		if (counted == null)
		{
			return null;
		}
		final Integer next = counted + 1;
		configManager.setRSProfileConfiguration(SocketConstants.CONFIG_GROUP,
		        LootConstants.OUR_KC_PREFIX + npcName.toLowerCase(), next);
		return next;
	}

	private Integer counted(final String npcName, final String lootType)
	{
		final Integer persisted = configManager.getRSProfileConfiguration(SocketConstants.CONFIG_GROUP,
		        LootConstants.OUR_KC_PREFIX + npcName.toLowerCase(), int.class);
		if (persisted != null)
		{
			return persisted;
		}
		return readFromLootTracker(npcName, lootType);
	}

	private Integer readFromLootTracker(final String npcName, final String lootType)
	{
		if (StringRule.isEmpty(lootType))
		{
			return 0;
		}
		final String profile = configManager.getRSProfileKey();
		if (profile == null)
		{
			return 0;
		}
		final String key = LootConstants.LOOT_DROPS_KEY_PREFIX + lootType + "_" + npcName;
		final String json = configManager.getConfiguration(LootConstants.LOOT_TRACKER_GROUP, profile, key);
		return json == null ? Integer.valueOf(0) : parseKills(gson, json);
	}

	static Integer parseKills(final Gson gson, final String json)
	{
		try
		{
			final JsonObject obj = gson.fromJson(json, JsonObject.class);
			if (obj == null || !obj.has(LootConstants.LOOT_TRACKER_KILLS_FIELD))
			{
				return 0;
			}
			return obj.get(LootConstants.LOOT_TRACKER_KILLS_FIELD).getAsInt();
		} catch (final JsonParseException | IllegalStateException | NumberFormatException
		        | UnsupportedOperationException e)
		{
			log.debug("ClanSocket kill count of the loot tracker not read", e);
			return null;
		}
	}
}
