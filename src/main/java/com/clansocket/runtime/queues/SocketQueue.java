/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.queues;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.rules.BatchRule;
import com.clansocket.core.types.MessageTypes;

@Singleton
public final class SocketQueue
{
	@Inject
	private MessageQueue pending;
	@Inject
	private BatchQueue batches;

	public void offer(final Object payload)
	{
		pending.offer(payload);
	}

	public Object peek()
	{
		final Object held = batches.peek();
		return held == null ? pending.peek() : held;
	}

	public Object poll()
	{
		return batches.peek() == null ? frame(pending.poll()) : batches.frameHeld();
	}

	public void drop()
	{
		if (batches.peek() == null)
		{
			pending.poll();
		} else
		{
			batches.dropHeld();
		}
	}

	public Object frame(final Object payload)
	{
		return BatchRule.isBatch(payload) ? batches.frame((MessageTypes) payload) : payload;
	}

	public Object frameAhead(final Object payload)
	{
		return batches.frameAhead((MessageTypes) payload);
	}

	public void acknowledge(final long upTo)
	{
		batches.acknowledge(upTo);
	}

	public boolean refuse(final long number)
	{
		return batches.refuse(number);
	}

	public boolean release(final long number)
	{
		return batches.release(number);
	}

	public void reopen()
	{
		batches.reopen();
	}

	public void clearPending()
	{
		pending.clear();
	}

	public void clearBatches()
	{
		batches.clear();
	}
}
