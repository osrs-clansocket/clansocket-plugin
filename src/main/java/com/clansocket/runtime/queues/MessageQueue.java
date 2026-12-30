/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.queues;

import java.util.Deque;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicInteger;

import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public final class MessageQueue
{
	private final Deque<Object> queue = new ConcurrentLinkedDeque<>();
	private final AtomicInteger size = new AtomicInteger();
	private long dropped;

	public void offer(final Object payload)
	{
		queue.offerLast(payload);
		if (size.incrementAndGet() <= SocketConstants.QUEUE_CAP)
		{
			return;
		}
		if (queue.pollFirst() != null)
		{
			size.decrementAndGet();
			noteDropped();
		}
	}

	public Object peek()
	{
		return queue.peekFirst();
	}

	public Object poll()
	{
		final Object head = queue.pollFirst();
		if (head != null)
		{
			size.decrementAndGet();
		}
		return head;
	}

	public void clear()
	{
		queue.clear();
		size.set(0);
	}

	private void noteDropped()
	{
		dropped++;
		if (dropped % SocketConstants.QUEUE_DROP_LOG_INTERVAL == 0)
		{
			log.warn("ClanSocket WS pending queue at cap ({}), dropped {} events while disconnected",
			        SocketConstants.QUEUE_CAP, dropped);
		}
	}
}
