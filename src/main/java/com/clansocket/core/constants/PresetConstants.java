/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

public final class PresetConstants
{
	public static final String CLANSOCKET_DIR_NAME = "clansocket";
	public static final String PRESETS_DIR_NAME = "presets";

	public static final int MAX_SLOTS = 7;

	public static final String FILENAME_PATTERN = "preset-%d.json";

	public static final int SCHEMA_VERSION = 1;

	public static final String PRESETS_ACTIVE_SLOT_KEY = "presetActiveSlot";

	public static final String LOG_SLOTS_FULL = "ClanSocket preset: all slots full — delete one first";
	public static final String LOG_DELETE_EMPTY = "ClanSocket preset: slot already empty";
	public static final String LOG_NO_FOLDER = "ClanSocket preset: no folder to keep presets in";
	public static final String LOG_BAD_JSON = "ClanSocket preset: invalid JSON";
	public static final String LOG_BAD_VERSION = "ClanSocket preset: unsupported schema version";
	public static final String LOG_SKIPPED_DENYLISTED = "ClanSocket preset: skipped denylisted key";
	public static final String LOG_HANDLER_FAILED = "ClanSocket preset: handler failed";
	public static final String LOG_SAVE_BLOCKED_CLAN_MODE = "ClanSocket preset: save blocked while in CLAN mode";

	public static final String EXCLUDED_PREFIX_RSPROFILE = "$";
	public static final String EXCLUDED_PREFIX_SNAP_HASH = "snap_hash.";
	public static final String EXCLUDED_PREFIX_WIKIAV = "wikiav.";

	private PresetConstants() {
	}
}
