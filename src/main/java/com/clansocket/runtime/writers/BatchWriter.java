/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.writers;

import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.rules.BatchRule;
import com.clansocket.core.types.MessageTypes;
import com.google.gson.Gson;

import lombok.extern.slf4j.Slf4j;
import okhttp3.WebSocket;

@Slf4j
@Singleton
public final class BatchWriter
{
	@Inject
	private Gson gson;

	public List<MessageTypes> parts(final Object payload)
	{
		final MessageTypes batch = (MessageTypes) payload;
		final int offered = BatchRule.events(batch).size();
		final List<MessageTypes> parts = BatchRule.parts(batch, this::bytes);
		final int held = parts.stream().mapToInt(part -> BatchRule.events(part).size()).sum();
		if (held < offered)
		{
			log.warn("ClanSocket WS released {} events above the frame limit", offered - held);
		}
		return parts;
	}

	public void write(final WebSocket target, final Object frame)
	{
		final String json = gson.toJson(frame);
		if (json.length() > SocketConstants.PAYLOAD_WARN_BYTES)
		{
			log.warn("ClanSocket WS payload {} bytes approaching server cap; risk of server-side rejection",
			        json.length());
		}
		target.send(json);
	}

	private int bytes(final MessageTypes batch)
	{
		return gson.toJson(batch).getBytes(StandardCharsets.UTF_8).length;
	}
}
