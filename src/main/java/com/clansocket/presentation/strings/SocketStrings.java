/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.strings;

import java.util.Map;

import com.clansocket.core.constants.SocketConstants;

public final class SocketStrings
{
	public static final String CONSENT_TITLE_LOCATION = "ClanSocket: enable Location sharing?";
	public static final String CONSENT_BODY_LOCATION = "Enabling Location streams your real-time in-game position (x, y, plane, region, area)\n"
	        + "while you are logged in, to the services your clan approved and the ones you approved.\n\n"
	        + "Each service decides who sees it there.\n"
	        + "You can turn this off any time in the plugin config.\n\n" + "Enable Location sharing?";

	public static final String CONSENT_TITLE_CLAN_MODE = "ClanSocket: hand config to clan managers?";
	public static final String CONSENT_BODY_CLAN_MODE = "Switching to Clan mode lets the services your clan approved push ClanSocket settings "
	        + "to your plugin.\n\n"
	        + "Your slot presets stay saved but become read-only while Clan mode is active. "
	        + "Switch back to Manual any time to take control again. Clan mode ends when you leave this clan.\n\n" + "Hand config to clan managers?";

	public static final Map<String, String> CLAN_REMINDER_MSG_BY_REASON = Map.of(SocketConstants.REASON_NOT_REGISTERED,
	        "Clan '%s' has not approved this service. Its Owner or a Deputy Owner approves it in game when the service asks.",
	        SocketConstants.REASON_NOT_MEMBER,
	        "This service cannot confirm your membership of '%s' yet.");

	public static final Map<String, String[]> CONSENT_COPY = Map.of(SocketConstants.CONFIG_KEY_STREAM_LOCATION,
	        new String[]{CONSENT_TITLE_LOCATION, CONSENT_BODY_LOCATION}, SocketConstants.CONFIG_KEY_MODE,
	        new String[]{CONSENT_TITLE_CLAN_MODE, CONSENT_BODY_CLAN_MODE});

	private SocketStrings() {
	}
}
