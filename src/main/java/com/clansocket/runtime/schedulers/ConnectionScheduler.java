/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.schedulers;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;

@Singleton
public class ConnectionScheduler
{
	@Inject
	private ScheduledExecutorService executor;
	private long delayMs = SocketConstants.RECONNECT_INITIAL_MS;
	private int attempts;
	private ScheduledFuture<?> task;

	public synchronized void reset()
	{
		delayMs = SocketConstants.RECONNECT_INITIAL_MS;
	}

	public synchronized void cancel()
	{
		if (task != null)
		{
			task.cancel(false);
			task = null;
		}
	}

	public synchronized void settle()
	{
		reset();
		attempts = 0;
	}

	public synchronized int schedule(final Runnable reopen)
	{
		task = executor.schedule(reopen, delayMs, TimeUnit.MILLISECONDS);
		delayMs = Math.min(delayMs * 2, SocketConstants.RECONNECT_MAX_MS);
		return attempts++;
	}
}
