/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.listeners;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.rules.StringRule;
import com.clansocket.runtime.adapters.SocketAdapter;

import lombok.extern.slf4j.Slf4j;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

@Slf4j
public final class SocketListener extends WebSocketListener
{
	private final SocketAdapter socket;
	private final MessageListener messages;

	public SocketListener(final SocketAdapter socket, final MessageListener messages) {
		this.socket = socket;
		this.messages = messages;
	}

	@Override
	public void onOpen(final WebSocket webSocket, final Response response)
	{
		if (!socket.isCurrent(webSocket))
		{
			log.debug("ClanSocket WS opened a socket that is no longer current");
			return;
		}
		log.info("ClanSocket WS connected to {}", socket.getEndpoint());
		socket.handleOpen();
	}

	@Override
	public void onMessage(final WebSocket webSocket, final String text)
	{
		if (!socket.isCurrent(webSocket))
		{
			log.debug("ClanSocket WS dropped a message from a socket that is no longer current");
			return;
		}
		messages.onMessage(socket, webSocket, text);
	}

	@Override
	public void onClosing(final WebSocket webSocket, final int code, final String reason)
	{
		webSocket.close(SocketConstants.NORMAL_CLOSURE, null);
	}

	@Override
	public void onClosed(final WebSocket webSocket, final int code, final String reason)
	{
		log.info("ClanSocket WS closed ({}) {}", code, reason);
		socket.handleClose(webSocket, StringRule.isNotEmpty(reason) ? reason : "code " + code);
	}

	@Override
	public void onFailure(final WebSocket webSocket, final Throwable t, final Response response)
	{
		if (t instanceof RuntimeException)
		{
			log.error("ClanSocket WS message handling failed", t);
		} else
		{
			log.warn("ClanSocket WS failure: {}", t.getMessage());
		}
		socket.handleClose(webSocket, t.getMessage());
	}
}
