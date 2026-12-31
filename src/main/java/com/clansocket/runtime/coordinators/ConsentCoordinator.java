/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.coordinators;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.state.AccountState;
import com.clansocket.runtime.state.ConsumerState;
import com.clansocket.runtime.state.GrantState;
import com.clansocket.runtime.state.NameState;
import com.clansocket.core.readers.JsonReader;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.clansocket.runtime.state.ClaimState;
import com.clansocket.runtime.state.RequestState;

@Singleton
public final class ConsentCoordinator
{
	@Inject
	private NameState rsn;
	@Inject
	private ClaimState claim;
	@Inject
	private AccountState account;
	@Inject
	private RequestState data;
	@Inject
	private GrantState grant;
	@Inject
	private ConsumerState consumers;

	public boolean tryHandle(final String type, final JsonObject obj)
	{
		return handleRsn(type, obj) || handleClaim(type, obj) || handleAccount(type, obj) || handleData(type, obj);
	}

	private boolean handleAccount(final String type, final JsonObject obj)
	{
		if (SocketConstants.WS_TYPE_PLAYER_CONSENT_REQUEST.equals(type))
		{
			account.submit(new AccountState.Request(getId(obj), getDisplayName(obj), getRsn(obj), getExpiresAt(obj)));
			return true;
		}
		if (SocketConstants.WS_TYPE_PLAYER_CONSENT_CANCELLED.equals(type))
		{
			account.cancel(getId(obj));
			return true;
		}
		if (SocketConstants.WS_TYPE_PLAYER_GRANT.equals(type))
		{
			consumers.add(new ConsumerState.Service(JsonReader.text(obj, SocketConstants.WS_FIELD_GRANT_ID),
			        getDisplayName(obj), getExpiresAt(obj)));
			return true;
		}
		return false;
	}

	private boolean handleRsn(final String type, final JsonObject obj)
	{
		if (SocketConstants.WS_TYPE_RSN_VERIFY_REQUEST.equals(type))
		{
			rsn.submit(new NameState.Request(getId(obj), getDisplayName(obj), getRsn(obj), getExpiresAt(obj)));
			return true;
		}
		if (SocketConstants.WS_TYPE_RSN_VERIFY_CANCELLED.equals(type))
		{
			rsn.cancel(getId(obj));
			return true;
		}
		return false;
	}

	private boolean handleClaim(final String type, final JsonObject obj)
	{
		if (SocketConstants.WS_TYPE_CLAIM_CONSENT_REQUEST.equals(type))
		{
			claim.submit(new ClaimState.Request(getId(obj), getDisplayName(obj), getRsn(obj), getClanName(obj),
			        getExpiresAt(obj)));
			return true;
		}
		if (SocketConstants.WS_TYPE_CLAIM_CONSENT_CANCELLED.equals(type))
		{
			claim.cancel(getId(obj));
			return true;
		}
		return false;
	}

	private boolean handleData(final String type, final JsonObject obj)
	{
		if (SocketConstants.WS_TYPE_DATA_REQUEST.equals(type))
		{
			final List<String> switches = GrantState.switchKeysOf(getSwitches(obj));
			final int seconds = getSeconds(obj);
			if (switches.isEmpty() || seconds < SocketConstants.DATA_SECONDS_MIN
			        || seconds > SocketConstants.DATA_SECONDS_MAX)
			{
				return true;
			}
			data.submit(new RequestState.Request(getId(obj), getDisplayName(obj),
			        JsonReader.optString(obj, SocketConstants.WS_FIELD_REQUESTER), switches,
			        SocketConstants.DATA_MODE_SNAPSHOT.equals(JsonReader.optString(obj, SocketConstants.WS_FIELD_MODE)),
			        seconds, getExpiresAt(obj)));
			return true;
		}
		if (SocketConstants.WS_TYPE_DATA_REQUEST_CANCELLED.equals(type))
		{
			data.cancel(getId(obj));
			grant.end(getId(obj));
			return true;
		}
		return false;
	}

	private static List<String> getSwitches(final JsonObject obj)
	{
		final List<String> out = new ArrayList<>();
		final JsonElement switches = obj.get(SocketConstants.WS_FIELD_SWITCHES);
		if (switches == null || !switches.isJsonArray())
		{
			return out;
		}
		for (final JsonElement e : switches.getAsJsonArray())
		{
			out.add(JsonReader.text(e, SocketConstants.WS_FIELD_SWITCHES));
		}
		return out;
	}

	private static int getSeconds(final JsonObject obj)
	{
		final JsonElement seconds = obj.get(SocketConstants.WS_FIELD_SECONDS);
		if (seconds == null || !seconds.isJsonPrimitive() || !seconds.getAsJsonPrimitive().isNumber())
		{
			return 0;
		}
		return seconds.getAsInt();
	}

	private static long getId(final JsonObject obj)
	{
		return JsonReader.number(obj, SocketConstants.WS_FIELD_REQUEST_ID);
	}

	private static long getExpiresAt(final JsonObject obj)
	{
		return JsonReader.number(obj, SocketConstants.WS_FIELD_EXPIRES_AT);
	}

	private static String getDisplayName(final JsonObject obj)
	{
		return JsonReader.text(obj, SocketConstants.WS_FIELD_REQUESTING_DISPLAY_NAME);
	}

	private static String getRsn(final JsonObject obj)
	{
		return JsonReader.text(obj, SocketConstants.WS_FIELD_REQUESTED_RSN);
	}

	private static String getClanName(final JsonObject obj)
	{
		return JsonReader.text(obj, SocketConstants.WS_FIELD_REQUESTED_CLAN_NAME);
	}
}
