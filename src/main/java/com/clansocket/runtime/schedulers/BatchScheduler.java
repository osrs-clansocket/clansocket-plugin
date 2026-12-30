/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.schedulers;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.rules.BatchRule;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.queues.SocketQueue;
import com.clansocket.runtime.state.ConsumerState;
import com.clansocket.runtime.state.LoginState;
import com.clansocket.runtime.writers.BatchWriter;

import lombok.extern.slf4j.Slf4j;
import okhttp3.WebSocket;

@Slf4j
@Singleton
public class BatchScheduler
{
	@Inject
	private SocketQueue queue;
	@Inject
	private ScheduledExecutorService executor;
	@Inject
	private LoginState logins;
	@Inject
	private BatchWriter writer;
	@Inject
	private ConsumerState consumers;
	private WebSocket numbered;
	private WebSocket draining;
	private WebSocket drained;

	public void send(final Object payload, final Supplier<WebSocket> open)
	{
		executor.execute(() ->
		{
			if (BatchRule.listsApprovals(payload))
			{
				listApprovals(open.get());
				return;
			}
			logins.stamp(payload);
			if (!BatchRule.isBatch(payload))
			{
				offer(payload, open.get());
				return;
			}
			if (logins.names(payload))
			{
				drained = null;
				draining = null;
			}
			writer.parts(payload).forEach(part -> offer(part, open.get()));
			logins.endsWith(payload);
		});
	}

	private void listApprovals(final WebSocket open)
	{
		if (open != null)
		{
			send(new MessageTypes(SocketConstants.WS_TYPE_PLAYER_GRANTS, SocketConstants.WS_FIELD_GRANT_IDS,
			        consumers.grantIds(), SocketConstants.FIELD_ACCOUNT, consumers.account()), open);
		}
	}

	private void send(final MessageTypes frame, final WebSocket open)
	{
		writer.write(open, frame);
	}

	public void drainAndArm(final WebSocket target, final Supplier<WebSocket> open)
	{
		executor.execute(() ->
		{
			if (draining == target || drained == target)
			{
				return;
			}
			draining = target;
			drainFrom(target, SocketConstants.DRAIN_BURST_EVENTS, open);
		});
	}

	public void acknowledge(final WebSocket from, final long seq)
	{
		executor.execute(() ->
		{
			if (from == numbered)
			{
				queue.acknowledge(seq);
			}
		});
	}

	public void refused(final WebSocket from, final long seq, final String resend, final Supplier<WebSocket> open)
	{
		executor.execute(() ->
		{
			if (from != numbered)
			{
				return;
			}
			final boolean paused = SocketConstants.RESEND_PAUSE.equals(resend);
			if (!paused && !SocketConstants.RESEND_IDENTITY.equals(resend))
			{
				if (queue.release(seq))
				{
					log.debug("ClanSocket WS batch {} refused for good and released", seq);
				}
				return;
			}
			if (queue.refuse(seq))
			{
				hold(from, paused, open);
			}
		});
	}

	public void reopen()
	{
		executor.execute(() ->
		{
			drained = null;
			queue.reopen();
			numbered = null;
		});
	}

	public void clear()
	{
		queue.clearPending();
		executor.execute(() ->
		{
			drained = null;
			queue.clearBatches();
		});
	}

	private void offer(final Object payload, final WebSocket open)
	{
		if (!logins.covers(payload))
		{
			drained = null;
		}
		if (open == null || drained != open && (draining == open || !BatchRule.identifies(payload)))
		{
			queue.offer(payload);
			return;
		}
		number(open);
		if (BatchRule.identifies(payload) && !consumers.services().isEmpty())
		{
			listApprovals(open);
		}
		writer.write(open, drained == open ? queue.frame(payload) : queue.frameAhead(payload));
	}

	private void hold(final WebSocket target, final boolean paused, final Supplier<WebSocket> open)
	{
		drained = null;
		if (!paused)
		{
			draining = null;
		} else if (draining != target)
		{
			draining = target;
			drainLater(target, open);
		}
	}

	private void drainLater(final WebSocket target, final Supplier<WebSocket> open)
	{
		executor.schedule(() -> drainFrom(target, SocketConstants.DRAIN_EVENTS_PER_SECOND, open),
		        SocketConstants.DRAIN_PAUSE_MS, TimeUnit.MILLISECONDS);
	}

	private void drainFrom(final WebSocket target, final int budget, final Supplier<WebSocket> open)
	{
		if (open.get() != target || draining != target)
		{
			return;
		}
		number(target);
		int left = budget;
		Object head;
		while ((head = next()) != null)
		{
			final int cost = BatchRule.weight(head);
			if (cost > left && left < budget)
			{
				drainLater(target, open);
				return;
			}
			writer.write(target, queue.poll());
			left -= cost;
		}
		draining = null;
		drained = queue.peek() == null ? target : null;
	}

	private Object next()
	{
		Object head = queue.peek();
		while (head != null && (!logins.covers(head) || BatchRule.isTelemetry(head) && consumers.isAlone()))
		{
			if (!logins.covers(head) && logins.isPresent(head))
			{
				return null;
			}
			log.debug("ClanSocket WS released a message of a former login or with no receiver");
			queue.drop();
			head = queue.peek();
		}
		return head;
	}

	private void number(final WebSocket target)
	{
		if (target != numbered)
		{
			numbered = target;
			queue.reopen();
		}
	}
}
