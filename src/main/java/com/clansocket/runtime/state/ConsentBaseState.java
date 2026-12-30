/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import javax.swing.Timer;
import com.clansocket.core.types.ConsentRequestTypes;
import com.clansocket.runtime.emitters.StateEmitter;

public abstract class ConsentBaseState<T extends ConsentRequestTypes>
{
	private final Object lock = new Object();
	private final StateEmitter changes = new StateEmitter();
	private volatile T current;
	private Timer expiryTimer;

	public final T current()
	{
		synchronized (lock)
		{
			return current;
		}
	}

	public final void submit(final T req)
	{
		final long msLeft = req.getExpiresAtMs() - System.currentTimeMillis();
		synchronized (lock)
		{
			stopExpiry();
			current = msLeft > 0 ? req : null;
			if (current != null)
			{
				startExpiry(req.getRequestId(), msLeft);
			}
		}
		fire();
	}

	public final boolean cancel(final long requestId)
	{
		synchronized (lock)
		{
			if (current == null || current.getRequestId() != requestId)
			{
				return false;
			}
			current = null;
			stopExpiry();
		}
		fire();
		return true;
	}

	public final void addListener(final Runnable listener)
	{
		changes.addListener(listener);
	}

	private void startExpiry(final long requestId, final long msLeft)
	{
		expiryTimer = new Timer((int) Math.min(msLeft, (long) Integer.MAX_VALUE), e -> cancel(requestId));
		expiryTimer.setRepeats(false);
		expiryTimer.start();
	}

	private void stopExpiry()
	{
		if (expiryTimer != null)
		{
			expiryTimer.stop();
			expiryTimer = null;
		}
	}

	private void fire()
	{
		changes.fire();
	}
}
