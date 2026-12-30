/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import java.util.concurrent.atomic.AtomicReference;

import javax.inject.Singleton;

@Singleton
public class ConnectionState
{
	public enum Status
	{
		DISCONNECTED, WAITING, CONNECTING, CONNECTED, RECONNECTING
	}

	private final AtomicReference<Status> status = new AtomicReference<>(Status.DISCONNECTED);
	private volatile String endpoint = "";
	private volatile String clanReason;

	public Status getStatus()
	{
		return status.get();
	}

	public String getEndpoint()
	{
		return endpoint;
	}

	public String getClanReason()
	{
		return clanReason;
	}

	public void setClanReason(final String reason)
	{
		this.clanReason = reason;
	}

	public void markWaiting(final String target)
	{
		aim(target, Status.WAITING);
	}

	public void markConnecting(final String target)
	{
		aim(target, Status.CONNECTING);
	}

	private void aim(final String target, final Status next)
	{
		endpoint = target == null ? "" : target;
		status.set(next);
	}

	public void markConnected()
	{
		status.set(Status.CONNECTED);
	}

	public void markDisconnected()
	{
		status.set(Status.DISCONNECTED);
	}

	public void markReconnectAttempt(final int attempt)
	{
		status.set(attempt == 0 ? Status.RECONNECTING : Status.DISCONNECTED);
	}
}
