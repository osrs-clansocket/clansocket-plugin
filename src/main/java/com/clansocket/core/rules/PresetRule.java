/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.rules;

import com.clansocket.core.constants.PresetConstants;
import com.clansocket.core.constants.SocketConstants;

public final class PresetRule
{
	private PresetRule()
	{
	}

	public static boolean isAsked(final String key, final String value)
	{
		return SocketConstants.CONFIG_KEY_STREAM_LOCATION.equals(key) && Boolean.parseBoolean(value);
	}

	public static boolean isDenylisted(final String key)
	{
		if (key.startsWith(PresetConstants.EXCLUDED_PREFIX_RSPROFILE)
		        || key.startsWith(PresetConstants.EXCLUDED_PREFIX_SNAP_HASH)
		        || key.startsWith(PresetConstants.EXCLUDED_PREFIX_WIKIAV))
		{
			return true;
		}
		return SocketConstants.CONFIG_KEY_MODE.equals(key) || SocketConstants.CONFIG_KEY_MODE_CLAN.equals(key)
		        || SocketConstants.CONFIG_KEY_SERVER_WS_URL.equals(key);
	}
}
