/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.strings;

import com.clansocket.core.constants.SocketConstants;

public final class PanelStrings
{
	public static final String NAV_TOOLTIP = "ClanSocket";
	public static final String TITLE_TEXT = "ClanSocket";
	public static final String SUBTITLE_DISCONNECTED = "disconnected";
	public static final String FOOTER_WEB_LABEL = "clansocket.com";
	public static final String FOOTER_GITHUB_LABEL = "github.com/osrs-clansocket/clansocket-plugin";
	public static final String VERSION_LABEL = "v" + SocketConstants.PLUGIN_VERSION;
	public static final String RESET_LABEL = "reset";
	public static final String RESET_TOOLTIP = "reset stream counters for this account";
	public static final String RESET_CONFIRM_TITLE = "ClanSocket";
	public static final String RESET_CONFIRM_MESSAGE = "reset stream counters for this account?";
	public static final String CLAN_STATUS_FMT = "clan: %s";
	public static final String CLAN_STATUS_UNCLAIMED_FMT = "clan: %s (unclaimed)";
	public static final String CLAN_STATUS_UNVERIFIED_FMT = "clan: %s (unverified)";
	public static final String CLAN_STATUS_NONE = "Not a clan member";
	public static final String CLAN_STATUS_NOT_LOGGED_IN = "Not logged in";
	public static final String CONN_STATUS_ONLINE = "Online";
	public static final String CONN_STATUS_OFFLINE = "Offline";
	public static final String CONN_STATUS_RECONNECT = "Reconnect";
	public static final String CONN_STATUS_WAITING = "Waiting";

	public static final String PRESETS_BTN_SAVE = "Save";
	public static final String PRESETS_BTN_MANUAL = "Manual";
	public static final String PRESETS_BTN_CLAN = "Clan";

	public static final String SENT_FORMAT = "Sent: %d";
	public static final String AGO_NEVER = "never";
	public static final String LAST_FORMAT = "Last: %s";
	public static final String STATUS_GLYPH_DISABLED = "✗";

	public static final String CHEVRON_EXPANDED = "▾";
	public static final String CHEVRON_COLLAPSED = "▸";

	private PanelStrings() {
	}
}
