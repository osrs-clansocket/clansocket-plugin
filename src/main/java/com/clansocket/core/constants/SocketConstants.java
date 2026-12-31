/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

public final class SocketConstants
{
	public static final String PLUGIN_VERSION = "1.2.0";
	public static final int PROTOCOL_VERSION = 1;

	public static final String CONFIG_GROUP = "clansocket";
	public static final String CONFIG_KEY_SERVER_WS_URL = "serverWsUrl";
	public static final String CONFIG_KEY_STREAM_LOCATION = "streamLocation";
	public static final String CONFIG_KEY_MODE = "mode";
	public static final String CONFIG_KEY_MODE_CLAN = "modeClan";
	public static final String CONFIG_MODE_CLAN = "CLAN";

	public static final String SERVER_URL = "wss://ws.clansocket.com/data";

	public static final String WS_FIELD_TYPE = "type";
	public static final String WS_FIELD_PAYLOAD = "payload";
	public static final String WS_TYPE_WELCOME = "welcome";
	public static final String WS_TYPE_CLAN_REMINDER = "clan_reminder";
	public static final String WS_TYPE_REIDENTIFY = "reidentify";
	public static final String WS_TYPE_IDENTITY_OK = "identity_ok";
	public static final String WS_TYPE_RSN_VERIFY_REQUEST = "rsn_verify_request";
	public static final String WS_TYPE_RSN_VERIFY_CANCELLED = "rsn_verify_cancelled";
	public static final String WS_TYPE_RSN_VERIFY_RESPONSE = "rsn_verify_response";
	public static final String WS_TYPE_CLAIM_CONSENT_REQUEST = "claim_consent_request";
	public static final String WS_TYPE_CLAIM_CONSENT_CANCELLED = "claim_consent_cancelled";
	public static final String WS_TYPE_CLAIM_CONSENT_RESPONSE = "claim_consent_response";
	public static final String WS_TYPE_PLAYER_CONSENT_REQUEST = "player_consent_request";
	public static final String WS_TYPE_PLAYER_CONSENT_CANCELLED = "player_consent_cancelled";
	public static final String WS_TYPE_PLAYER_CONSENT_RESPONSE = "player_consent_response";
	public static final String WS_TYPE_PLAYER_GRANT = "player_grant";
	public static final String WS_TYPE_PLAYER_GRANTS = "player_grants";
	public static final String WS_TYPE_BROADCAST = "broadcast";
	public static final String WS_TYPE_CLAN_CONFIG_PUSH = "clan_config_push";
	public static final String WS_TYPE_CLAN_CONFIG_REQUEST = "clan_config_request";
	public static final String WS_TYPE_DATA_REQUEST = "data_request";
	public static final String WS_TYPE_DATA_REQUEST_CANCELLED = "data_request_cancelled";
	public static final String WS_TYPE_DATA_REQUEST_RESPONSE = "data_request_response";
	public static final String WS_TYPE_DATA_REQUEST_ITEMS = "data_request_items";
	public static final String WS_FIELD_SESSION_ID = "sessionId";
	public static final String WS_FIELD_CLAN_NAME = "clanName";
	public static final String WS_FIELD_REASON = "reason";
	public static final String WS_FIELD_REQUEST_ID = "requestId";
	public static final String WS_FIELD_REQUESTING_DISPLAY_NAME = "requestingDisplayName";
	public static final String WS_FIELD_REQUESTED_RSN = "requestedRsn";
	public static final String WS_FIELD_REQUESTED_CLAN_NAME = "requestedClanName";
	public static final String WS_FIELD_EXPIRES_AT = "expiresAt";
	public static final String WS_FIELD_MESSAGE = "message";
	public static final String WS_FIELD_REQUESTER = "requester";
	public static final String WS_FIELD_SWITCHES = "switches";
	public static final String WS_FIELD_MODE = "mode";
	public static final String WS_FIELD_SECONDS = "seconds";
	public static final String WS_FIELD_ITEMS = "items";
	public static final String WS_FIELD_SWITCH = "switch";
	public static final String WS_FIELD_EVENT = "event";
	public static final String WS_FIELD_ACTION = "action";
	public static final String WS_FIELD_GRANT_ID = "grantId";
	public static final String WS_FIELD_GRANT_IDS = "grantIds";

	public static final String CONSENT_ACTION_CONFIRM = "confirm";
	public static final String CONSENT_ACTION_REJECT = "reject";
	public static final String CONSENT_ACTION_STOP = "stop";

	public static final String DATA_MODE_SNAPSHOT = "snapshot";
	public static final long DATA_GRANT_SLACK_MS = 5_000L;
	public static final int DATA_SECONDS_MIN = 1;
	public static final int DATA_SECONDS_MAX = 300;

	public static final String REASON_NOT_REGISTERED = "not_registered";
	public static final String REASON_NOT_MEMBER = "not_member";

	public static final long CLAN_REMINDER_INTERVAL_MS = 24L * 60L * 60L * 1000L;

	public static final long RECONNECT_INITIAL_MS = 1000L;
	public static final long RECONNECT_MAX_MS = 15_000L;
	public static final long WS_PING_INTERVAL_SECONDS = 15L;
	public static final int QUEUE_CAP = 2000;
	public static final int QUEUE_DROP_LOG_INTERVAL = 50;
	public static final int DRAIN_BURST_EVENTS = 400;
	public static final int DRAIN_EVENTS_PER_SECOND = 150;
	public static final long DRAIN_PAUSE_MS = 1000L;
	public static final String WS_TYPE_BATCH = "batch";
	public static final String WS_TYPE_HELLO = "hello";
	public static final String EVENT_IDENTITY = "identity";
	public static final String EVENT_LOGIN_STATE = "login_state";
	public static final String EVENT_CLAN_ROSTER = "clan_roster";
	public static final String EVENT_CLAN_TITLES = "clan_titles_snapshot";
	public static final String EVENT_CONTAINER = "container";
	public static final String FIELD_CONTAINER_LABEL = "containerLabel";
	public static final String EVENT_COMBAT_ACHIEVEMENTS_PREFIX = "combat_achievements_";
	public static final String FIELD_ACCOUNT = "accountHash";
	public static final String FIELD_STATE = "state";
	public static final String STATE_LOGGED_OUT = "LOGIN_SCREEN";
	public static final String WS_FIELD_SEQ = "seq";
	public static final String WS_FIELD_EVENTS = "events";
	public static final String WS_TYPE_ACK = "ack";
	public static final String WS_TYPE_REFUSED = "refused";
	public static final String WS_FIELD_RESEND = "resend";
	public static final String RESEND_PAUSE = "pause";
	public static final String RESEND_IDENTITY = "identity";
	public static final String WS_FIELD_RUN = "run";
	public static final String WS_FIELD_ORIGIN = "origin";
	public static final int PAYLOAD_WARN_BYTES = 800_000;
	public static final int FRAME_MAX_BYTES = 1_000_000;
	public static final int NORMAL_CLOSURE = 1000;

	public static final int SCHEME_DELIM_LEN = 3;
	public static final String SCHEME_DELIM = "://";
	public static final String SCHEME_WSS = "wss://";
	public static final String OWN_MACHINE_NAME = "localhost";

	public static final long DISCONNECT_GRACE_MS = 10_000L;

	private SocketConstants() {
	}
}
