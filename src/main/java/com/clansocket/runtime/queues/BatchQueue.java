/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.queues;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.UUID;

import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;

import lombok.RequiredArgsConstructor;

@Singleton
public final class BatchQueue
{
	@RequiredArgsConstructor
	private static final class Held
	{
		private final long ticket;
		private final MessageTypes batch;
	}

	private final String run = UUID.randomUUID().toString();
	private final NavigableMap<Long, Held> sent = new TreeMap<>();
	private final Deque<Held> returned = new ArrayDeque<>();
	private final NavigableMap<Long, Held> refused = new TreeMap<>();
	private long tickets;
	private long origin;
	private long seq;

	public MessageTypes frame(final MessageTypes batch)
	{
		return number(marked(new Held(++tickets, batch)));
	}

	public MessageTypes frameAhead(final MessageTypes batch)
	{
		final MessageTypes named = (MessageTypes) batch.clone();
		named.put(SocketConstants.WS_FIELD_RUN, run);
		return number(new Held(++tickets, named));
	}

	public MessageTypes peek()
	{
		if (!returned.isEmpty())
		{
			return returned.peekFirst().batch;
		}
		return refused.isEmpty() ? null : refused.firstEntry().getValue().batch;
	}

	public MessageTypes frameHeld()
	{
		if (!returned.isEmpty())
		{
			return number(returned.pollFirst());
		}
		return number(marked(refused.pollFirstEntry().getValue()));
	}

	public void dropHeld()
	{
		if (returned.pollFirst() == null)
		{
			refused.pollFirstEntry();
		}
	}

	public void acknowledge(final long upTo)
	{
		sent.headMap(upTo, true).clear();
	}

	public boolean refuse(final long number)
	{
		final Held held = sent.remove(number);
		if (held == null)
		{
			return false;
		}
		final MessageTypes batch = (MessageTypes) held.batch.clone();
		batch.remove(SocketConstants.WS_FIELD_RUN);
		batch.remove(SocketConstants.WS_FIELD_ORIGIN);
		refused.put(held.ticket, new Held(held.ticket, batch));
		trim();
		return true;
	}

	private void trim()
	{
		while (returned.size() + refused.size() > SocketConstants.QUEUE_CAP)
		{
			final boolean refusedOlder = !refused.isEmpty()
			        && (returned.isEmpty() || refused.firstKey() < returned.peekFirst().ticket);
			if (refusedOlder)
			{
				refused.pollFirstEntry();
			} else
			{
				returned.pollFirst();
			}
		}
	}

	public boolean release(final long number)
	{
		return sent.remove(number) != null;
	}

	public void reopen()
	{
		sent.descendingMap().values().forEach(returned::addFirst);
		sent.clear();
		seq = 0L;
		trim();
	}

	public void clear()
	{
		sent.clear();
		returned.clear();
		refused.clear();
		seq = 0L;
	}

	private Held marked(final Held held)
	{
		final MessageTypes batch = (MessageTypes) held.batch.clone();
		batch.put(SocketConstants.WS_FIELD_RUN, run);
		batch.put(SocketConstants.WS_FIELD_ORIGIN, ++origin);
		return new Held(held.ticket, batch);
	}

	private MessageTypes number(final Held held)
	{
		sent.put(++seq, held);
		if (sent.size() > SocketConstants.QUEUE_CAP)
		{
			sent.pollFirstEntry();
		}
		final MessageTypes framed = (MessageTypes) held.batch.clone();
		framed.put(SocketConstants.WS_FIELD_SEQ, seq);
		return framed;
	}
}
