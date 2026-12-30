/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.strings;

public final class ChatStrings
{
	public static final String BRAND_PREFIX = "<col=ffcc33>[ClanSocket]</col> ";
	public static final String LIVE_TAG = "<col=00ff00>LIVE</col>";
	public static final String OFFLINE_TAG = "<col=ff6600>OFFLINE</col>";

	public static final String PLUGIN_ACTIVE = "Plugin active. Connecting to ClanSocket...";
	public static final String PLUGIN_DISABLED = "Plugin disabled. Streaming stopped — no data leaving your client.";
	public static final String CONNECTION = "Connection ";
	public static final String STREAMING_TO_HOST = " — telemetry streaming to ";
	public static final String FULL_STOP = ".";
	public static final String STREAMING_WITHOUT_CLAN =
	        "You are in no clan. Your data goes only to services you approve yourself";
	public static final String SUFFIX_CONNECTED = ". Disable the plugin to disconnect.";
	public static final String SUFFIX_RECONNECTING = ". Attempting to reconnect...";
	public static final String STREAMING_TO_CLAN = "Streaming to ";
	public static final String RANK_PREFIX = " as ";
	public static final String STATUS = " — status: ";
	public static final String REASON_OPEN = " (";
	public static final String REASON_CLOSE = ")";
	public static final String UNKNOWN_HOST = "?";
	public static final String LOOT_TRACKER_OFF =
	        "Loot from chests, raids, clues and pickpocketing is not streamed while RuneLite's Loot Tracker plugin is off.";

	private ChatStrings() {
	}
}
