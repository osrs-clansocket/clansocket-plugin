/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.strings;

public final class ConsentStrings
{
	public static final String LABEL_CONFIRM = "CONFIRM";
	public static final String LABEL_REJECT = "REJECT";
	public static final String REJECT_CONFIRM_TITLE = "ClanSocket";

	public static final String LABEL_TITLE_RSN = "rsn verify request";
	public static final String REJECT_CONFIRM_MESSAGE_RSN = "Reject this rsn verification? The requester will need to submit a new verify request on clansocket.com.";
	public static final String FMT_SUBTITLE_RSN = "<html><body style='width:%1$dpx'>%2$s wants to verify rsn '<b>%3$s</b>' on clansocket.com</body></html>";

	public static final String LABEL_TITLE_CLAIM = "clan claim request";
	public static final String REJECT_CONFIRM_MESSAGE_CLAIM = "Reject this clan claim? The service gets no access to the clan.";
	public static final String FMT_SUBTITLE_CLAIM = "<html><body style='width:%1$dpx'>%2$s wants to claim clan '<b>%4$s</b>' as rsn '<b>%3$s</b>' on clansocket.com. It then receives the clan's live events for 180 days. The plugin cannot end that earlier.</body></html>";

	public static final String LABEL_TITLE_PLAYER = "your own data";
	public static final String REJECT_CONFIRM_MESSAGE_PLAYER = "Reject this request? The service gets none of your data.";
	public static final String FMT_SUBTITLE_PLAYER = "<html><body style='width:%1$dpx'><b>%2$s</b> asks for your own live data as '<b>%3$s</b>'. It then receives each stream you leave on, for 180 days. Clan chat and your clan's member list stay out. You can stop it here at any time.</body></html>";
	public static final String LABEL_TITLE_SERVICES = "services that receive your own data";
	public static final String FMT_SERVICE = "<html><body style='width:%1$dpx'><b>%2$s</b> until %3$s</body></html>";

	public static final String LABEL_TITLE_DATA ="data request";
	public static final String REJECT_CONFIRM_MESSAGE_DATA = "Reject this data request? Nothing is shared.";
	public static final String FMT_SUBTITLE_DATA = "<html><body style='width:%1$dpx'><b>%2$s</b> asks through %3$s to read your %4$s. This covers %5$s.</body></html>";
	public static final String FMT_SUBTITLE_DATA_DIRECT = "<html><body style='width:%1$dpx'><b>%2$s</b> asks to read your %3$s. This covers %4$s.</body></html>";
	public static final String LABEL_TITLE_GRANT = "sharing data";
	public static final String FMT_SUBTITLE_GRANT = "<html><body style='width:%1$dpx'>Sharing your %2$s with <b>%3$s</b>.</body></html>";
	public static final String LABEL_STOP = "STOP";
	public static final String SCOPE_SNAPSHOT = "one snapshot";
	public static final String SCOPE_ONE_MINUTE = "1 minute";
	public static final String FMT_SCOPE_MINUTES = "%d minutes";
	public static final String FMT_SCOPE_SECONDS = "%d seconds";
	public static final String LIST_SEPARATOR = ", ";
	public static final String LIST_LAST_SEPARATOR = " and ";

	public static final String FMT_COUNTDOWN = "%dm %ds left";

	private ConsentStrings() {
	}
}
