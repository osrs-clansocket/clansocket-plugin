/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.listeners;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.converters.PresetConverter;
import com.clansocket.core.readers.JsonReader;
import com.clansocket.core.types.PresetTypes;
import com.clansocket.presentation.emitters.ChatEmitter;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.coordinators.ConsentCoordinator;
import com.clansocket.runtime.registries.ConnectionRegistry;
import com.clansocket.runtime.state.ConnectionState;
import com.clansocket.runtime.state.ConsumerState;
import com.clansocket.runtime.state.SessionState;
import com.clansocket.runtime.writers.PresetWriter;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import lombok.extern.slf4j.Slf4j;
import okhttp3.WebSocket;

@Slf4j
@Singleton
public class MessageListener
{
	@Inject
	private ChatEmitter chatEmitter;
	@Inject
	private SessionState sessions;
	@Inject
	private ConnectionState connection;
	@Inject
	private ConsentCoordinator consentDispatch;
	@Inject
	private ConnectionRegistry listeners;
	@Inject
	private PresetWriter presetApplier;
	@Inject
	private PresetConverter presets;
	@Inject
	private SocketConfig config;
	@Inject
	private ConsumerState consumers;
	@Inject
	private Gson gson;

	public void onMessage(final SocketAdapter socket, final WebSocket webSocket, final String text)
	{
		log.debug("ClanSocket WS message: {}", text);
		try
		{
			final JsonObject obj = gson.fromJson(text, JsonObject.class);
			if (obj == null || !obj.has(SocketConstants.WS_FIELD_TYPE))
			{
				return;
			}
			final String type = JsonReader.text(obj, SocketConstants.WS_FIELD_TYPE);
			if (!consentDispatch.tryHandle(type, obj) && !tryAnswer(socket, webSocket, type, obj)
			        && !tryControl(socket, webSocket, type))
			{
				dispatch(type, obj);
			}
		} catch (final JsonParseException e)
		{
			log.warn("ClanSocket WS message parse failed: {}", e.getMessage());
		}
	}

	private void dispatch(final String type, final JsonObject obj)
	{
		if (SocketConstants.WS_TYPE_WELCOME.equals(type) && obj.has(SocketConstants.WS_FIELD_SESSION_ID))
		{
			handleWelcome(obj);
		} else if (SocketConstants.WS_TYPE_CLAN_REMINDER.equals(type))
		{
			handleClanReminder(obj);
		} else if (SocketConstants.WS_TYPE_BROADCAST.equals(type))
		{
			chatEmitter.serverBroadcast(JsonReader.optString(obj, SocketConstants.WS_FIELD_MESSAGE));
		} else if (SocketConstants.WS_TYPE_CLAN_CONFIG_PUSH.equals(type))
		{
			handleClanConfig(obj);
		} else if (SocketConstants.WS_TYPE_PLAYER_GRANT.equals(type))
		{
			handlePlayerGrant(obj);
		}
	}

	private void handlePlayerGrant(final JsonObject obj)
	{
		consumers.add(new ConsumerState.Service(JsonReader.text(obj, SocketConstants.WS_FIELD_GRANT_ID),
		        JsonReader.text(obj, SocketConstants.WS_FIELD_REQUESTING_DISPLAY_NAME),
		        JsonReader.number(obj, SocketConstants.WS_FIELD_EXPIRES_AT)));
	}

	private static boolean tryAnswer(final SocketAdapter socket, final WebSocket webSocket, final String type,
	        final JsonObject obj)
	{
		final boolean confirmed = SocketConstants.WS_TYPE_ACK.equals(type);
		if (!confirmed && !SocketConstants.WS_TYPE_REFUSED.equals(type) || !obj.has(SocketConstants.WS_FIELD_SEQ))
		{
			return false;
		}
		final long seq = JsonReader.number(obj, SocketConstants.WS_FIELD_SEQ);
		if (confirmed)
		{
			socket.acknowledge(webSocket, seq);
		} else
		{
			socket.refused(webSocket, seq, JsonReader.optString(obj, SocketConstants.WS_FIELD_RESEND));
		}
		return true;
	}

	private boolean tryControl(final SocketAdapter socket, final WebSocket webSocket, final String type)
	{
		if (SocketConstants.WS_TYPE_IDENTITY_OK.equals(type))
		{
			connection.setClanReason(null);
			socket.drainAndArm(webSocket);
			return true;
		}
		if (SocketConstants.WS_TYPE_REIDENTIFY.equals(type))
		{
			listeners.fireOnReidentify();
			return true;
		}
		return false;
	}

	private void handleClanConfig(final JsonObject obj)
	{
		if (config.mode() == SocketConfig.ConfigMode.CLAN)
		{
			presetApplier.apply(preset(String.valueOf(obj.get(SocketConstants.WS_FIELD_PAYLOAD))),
			        PresetWriter.Source.CLAN);
		}
	}

	private PresetTypes preset(final String payload)
	{
		try
		{
			return presets.decode(payload);
		} catch (final IllegalArgumentException e)
		{
			throw new JsonParseException(e.getMessage(), e);
		}
	}

	private void handleWelcome(final JsonObject obj)
	{
		sessions.setSessionId(JsonReader.text(obj, SocketConstants.WS_FIELD_SESSION_ID));
		connection.setClanReason(null);
	}

	private void handleClanReminder(final JsonObject obj)
	{
		final String reason = JsonReader.optString(obj, SocketConstants.WS_FIELD_REASON);
		connection.setClanReason(reason);
		chatEmitter.clanReminder(reason, JsonReader.optString(obj, SocketConstants.WS_FIELD_CLAN_NAME));
	}
}
