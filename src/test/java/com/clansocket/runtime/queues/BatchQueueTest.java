/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.queues;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;

public class BatchQueueTest
{
	private static MessageTypes batch(final String name)
	{
		return new MessageTypes(SocketConstants.WS_TYPE_BATCH, "name", name);
	}

	private static String shown(final MessageTypes framed)
	{
		return framed.get("name") + ":" + framed.get(SocketConstants.WS_FIELD_SEQ) + ":"
		        + framed.get(SocketConstants.WS_FIELD_ORIGIN);
	}

	private static List<String> heldOf(final BatchQueue queue)
	{
		final List<String> frames = new ArrayList<>();
		while (queue.peek() != null)
		{
			frames.add(shown(queue.frameHeld()));
		}
		return frames;
	}

	@Test
	public void theRefusedBatchesStayWithinTheCapOfTheQueue()
	{
		final BatchQueue queue = new BatchQueue();
		for (int offered = 0; offered < 2 * SocketConstants.QUEUE_CAP; offered++)
		{
			final MessageTypes framed = queue.frame(batch("b" + offered));
			queue.refuse(((Number) framed.get(SocketConstants.WS_FIELD_SEQ)).longValue());
		}
		int held = 0;
		while (queue.peek() != null)
		{
			queue.dropHeld();
			held++;
		}
		assertTrue("held " + held, held <= SocketConstants.QUEUE_CAP);
	}

	@Test
	public void aBatchTakesTheNextNumberAndOriginAsItLeaves()
	{
		final BatchQueue queue = new BatchQueue();
		final MessageTypes first = queue.frame(batch("a"));
		final MessageTypes second = queue.frame(batch("b"));
		assertEquals("a:1:1", shown(first));
		assertEquals("b:2:2", shown(second));
		assertNotNull(first.get(SocketConstants.WS_FIELD_RUN));
		assertEquals(first.get(SocketConstants.WS_FIELD_RUN), second.get(SocketConstants.WS_FIELD_RUN));
	}

	@Test
	public void aReopenedSocketResendsTheUncoveredBatchesUnderTheirOrigins()
	{
		final BatchQueue queue = new BatchQueue();
		queue.frame(batch("a"));
		queue.frame(batch("b"));
		queue.frame(batch("c"));
		queue.acknowledge(1);
		queue.reopen();
		assertEquals(List.of("b:1:2", "c:2:3"), heldOf(queue));
	}

	@Test
	public void aRefusedBatchOutlivesTheAcknowledgementOfTheNextOne()
	{
		final BatchQueue queue = new BatchQueue();
		queue.frame(batch("a"));
		queue.frame(batch("b"));
		assertTrue(queue.refuse(1));
		queue.acknowledge(2);
		assertEquals(List.of("a:3:3"), heldOf(queue));
	}

	@Test
	public void refusedBatchesKeepTheirOrderOverRepeatedRefusals()
	{
		final BatchQueue queue = new BatchQueue();
		queue.frame(batch("a"));
		queue.frame(batch("b"));
		queue.refuse(1);
		queue.refuse(2);
		assertEquals("a:3:3", shown(queue.frameHeld()));
		queue.refuse(3);
		assertEquals(List.of("a:4:4", "b:5:5"), heldOf(queue));
	}

	@Test
	public void originsRiseOverReturnedRefusedAndNewBatches()
	{
		final BatchQueue queue = new BatchQueue();
		queue.frame(batch("a"));
		queue.frame(batch("b"));
		queue.frame(batch("c"));
		queue.reopen();
		assertEquals("a:1:1", shown(queue.frameHeld()));
		queue.refuse(1);
		assertEquals(List.of("b:2:2", "c:3:3", "a:4:4"), heldOf(queue));
		assertEquals("d:5:5", shown(queue.frame(batch("d"))));
	}

	@Test
	public void aBatchThatPassesHeldOnesCarriesItsRunAndNoOrigin()
	{
		final BatchQueue queue = new BatchQueue();
		final MessageTypes first = queue.frame(batch("a"));
		queue.reopen();
		final MessageTypes ahead = queue.frameAhead(batch("identity"));
		assertEquals("identity:1:null", shown(ahead));
		assertEquals(first.get(SocketConstants.WS_FIELD_RUN), ahead.get(SocketConstants.WS_FIELD_RUN));
		assertEquals(List.of("a:2:1"), heldOf(queue));
	}

	@Test
	public void aDroppedHeadLeavesTheNextHeldBatch()
	{
		final BatchQueue queue = new BatchQueue();
		queue.frame(batch("a"));
		queue.frame(batch("b"));
		queue.refuse(1);
		queue.reopen();
		assertEquals("b", queue.peek().get("name"));
		queue.dropHeld();
		assertEquals("a", queue.peek().get("name"));
		queue.dropHeld();
		assertNull(queue.peek());
	}

	@Test
	public void aReleasedBatchReturnsOnNoSocket()
	{
		final BatchQueue queue = new BatchQueue();
		queue.frame(batch("a"));
		assertTrue(queue.release(1));
		assertFalse(queue.release(1));
		assertFalse(queue.refuse(1));
		queue.reopen();
		assertNull(queue.peek());
	}

	@Test
	public void aBatchPastTheCapDropsTheOldestUncoveredOne()
	{
		final BatchQueue queue = new BatchQueue();
		for (int index = 0; index <= SocketConstants.QUEUE_CAP; index++)
		{
			queue.frame(batch(String.valueOf(index)));
		}
		queue.reopen();
		final List<String> held = heldOf(queue);
		assertEquals(SocketConstants.QUEUE_CAP, held.size());
		assertEquals("1:1:2", held.get(0));
	}

	@Test
	public void clearReleasesEveryBatchAndNumbersFromOne()
	{
		final BatchQueue queue = new BatchQueue();
		queue.frame(batch("a"));
		queue.frame(batch("b"));
		queue.refuse(1);
		queue.clear();
		assertNull(queue.peek());
		assertEquals(1L, queue.frame(batch("c")).get(SocketConstants.WS_FIELD_SEQ));
	}
}
