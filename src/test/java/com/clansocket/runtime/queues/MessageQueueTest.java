/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.queues;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.clansocket.core.constants.SocketConstants;

public class MessageQueueTest
{
	@Test
	public void aMessagePastTheCapDropsTheOldestAndKeepsTheCap()
	{
		final MessageQueue queue = new MessageQueue();
		for (int index = 0; index <= SocketConstants.QUEUE_CAP; index++)
		{
			queue.offer(String.valueOf(index));
		}
		assertEquals("1", queue.poll());
		int held = 1;
		while (queue.poll() != null)
		{
			held++;
		}
		assertEquals(SocketConstants.QUEUE_CAP, held);
	}

	@Test
	public void clearReleasesEveryHeldMessage()
	{
		final MessageQueue queue = new MessageQueue();
		queue.offer("a");
		queue.offer("b");
		queue.clear();
		assertNull(queue.poll());
		queue.offer("c");
		assertEquals("c", queue.poll());
	}

	@Test
	public void peekShowsTheOldestAndKeepsIt()
	{
		final MessageQueue queue = new MessageQueue();
		assertNull(queue.peek());
		queue.offer("a");
		queue.offer("b");
		assertEquals("a", queue.peek());
		assertEquals("a", queue.poll());
		assertEquals("b", queue.poll());
	}
}
