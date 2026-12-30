/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.readers;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.runelite.client.config.ConfigManager;

import com.clansocket.core.constants.PresetConstants;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.rules.PresetRule;
import com.clansocket.core.types.PresetTypes;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class PresetReader
{
	private PresetReader()
	{
	}

	public static PresetTypes snapshot(final ConfigManager configManager)
	{
		final Map<String, JsonElement> values = new LinkedHashMap<>();
		final String prefix = SocketConstants.CONFIG_GROUP + ".";
		final List<String> keys = configManager.getConfigurationKeys(prefix);
		for (final String fullKey : keys)
		{
			final String key = fullKey.startsWith(prefix) ? fullKey.substring(prefix.length()) : fullKey;
			if (PresetRule.isDenylisted(key))
			{
				continue;
			}
			final String val = configManager.getConfiguration(SocketConstants.CONFIG_GROUP, key);
			if (val == null)
			{
				continue;
			}
			values.put(key, toJsonValue(val));
		}
		return new PresetTypes(PresetConstants.SCHEMA_VERSION, values);
	}

	private static JsonElement toJsonValue(final String s)
	{
		if ("true".equalsIgnoreCase(s) || "false".equalsIgnoreCase(s))
		{
			return new JsonPrimitive(Boolean.parseBoolean(s));
		}
		try
		{
			return new JsonPrimitive(Long.parseLong(s));
		} catch (final NumberFormatException ignored)
		{
		}
		try
		{
			return new JsonPrimitive(Double.parseDouble(s));
		} catch (final NumberFormatException ignored)
		{
		}
		return new JsonPrimitive(s);
	}
}
