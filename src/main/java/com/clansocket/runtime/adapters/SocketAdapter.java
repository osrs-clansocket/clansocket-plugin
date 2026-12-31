/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.adapters;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.presentation.emitters.ChatEmitter;
import com.clansocket.runtime.state.ConnectionState;
import com.clansocket.runtime.state.ConsumerState;
import com.clansocket.runtime.registries.ConnectionRegistry;
import com.clansocket.runtime.schedulers.BatchScheduler;
import com.clansocket.runtime.schedulers.ConnectionScheduler;
import com.clansocket.runtime.state.SessionState;
import com.clansocket.runtime.listeners.MessageListener;
import com.clansocket.runtime.listeners.SocketListener;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import okhttp3.WebSocket;
import com.clansocket.core.constants.SocketConstants;

@Slf4j
@Singleton
public class SocketAdapter
{
	@Inject
	private ConnectionAdapter opener;
	@Inject
	private ChatEmitter chatEmitter;
	@Inject
	private SessionState sessions;
	@Inject
	private ConnectionState connection;
	@Inject
	private ConnectionScheduler reconnectScheduler;
	@Inject
	private ConnectionRegistry listeners;
	@Inject
	private BatchScheduler sender;
	@Inject
	private MessageListener messages;
	@Inject
	private ConsumerState consumers;
	@Getter
	private volatile String endpoint;
	private volatile boolean shouldBeConnected;
	private WebSocket ws;

	public synchronized boolean isConnected()
	{
		return ws != null;
	}

	public synchronized boolean isCurrent(final WebSocket candidate)
	{
		return candidate != null && candidate == ws;
	}

	public synchronized void connect(final String target)
	{
		this.endpoint = target;
		consumers.servedBy(target);
		this.shouldBeConnected = true;
		reconnectScheduler.reset();
		connection.markConnecting(target);
		openNow();
	}

	public synchronized void aimAt(final String target)
	{
		endpoint = target;
		consumers.servedBy(target);
		connection.markWaiting(target);
	}

	public synchronized boolean arrive()
	{
		if (!shouldBeConnected && ws != null)
		{
			shouldBeConnected = true;
		} else if (!shouldBeConnected && endpoint != null)
		{
			tryConnect(endpoint);
		}
		return connection.getStatus() == ConnectionState.Status.CONNECTED;
	}

	public synchronized void depart()
	{
		shouldBeConnected = false;
		reconnectScheduler.cancel();
		if (ws == null)
		{
			connection.markWaiting(endpoint);
		}
	}

	private void tryConnect(final String target)
	{
		try
		{
			connect(target);
		} catch (final IllegalArgumentException ex)
		{
			log.warn("ClanSocket WS connect rejected: {} ({})", target, ex.getMessage());
		}
	}

	public synchronized void disconnect()
	{
		shouldBeConnected = false;
		reconnectScheduler.cancel();
		if (ws != null)
		{
			ws.close(SocketConstants.NORMAL_CLOSURE, "disconnect");
			ws = null;
		}
		sender.clear();
		connection.markDisconnected();
	}

	private synchronized WebSocket current()
	{
		return ws;
	}

	public void send(final Object payload)
	{
		sender.send(payload, this::current);
	}

	public void acknowledge(final WebSocket from, final long seq)
	{
		sender.acknowledge(from, seq);
	}

	public void refused(final WebSocket from, final long seq, final String resend)
	{
		sender.refused(from, seq, resend, this::current);
	}

	public void drainAndArm(final WebSocket opened)
	{
		reconnectScheduler.settle();
		sender.drainAndArm(opened, this::current);
	}

	public void handleOpen()
	{
		chatEmitter.connected(endpoint);
		connection.markConnected();
		listeners.fireOnOpen();
	}

	public synchronized void kickReconnect()
	{
		if (!shouldBeConnected || ws != null)
		{
			return;
		}
		reconnectScheduler.cancel();
		reconnectScheduler.reset();
		openNow();
	}

	public synchronized void handleClose(final WebSocket closed, final String reason)
	{
		if (closed != ws)
		{
			return;
		}
		sessions.clear();
		ws = null;
		sender.reopen();
		if (!shouldBeConnected)
		{
			connection.markWaiting(endpoint);
			return;
		}
		chatEmitter.disconnected(reason);
		connection.markReconnectAttempt(reconnectScheduler.schedule(this::openNow));
	}

	private synchronized void openNow()
	{
		if (!shouldBeConnected || endpoint == null || ws != null)
		{
			return;
		}
		ws = opener.open(endpoint, new SocketListener(this, messages));
	}
}
