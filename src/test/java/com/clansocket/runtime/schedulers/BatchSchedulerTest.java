/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.schedulers;

import static org.junit.Assert.assertEquals;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;

import org.junit.Test;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.observers.GameObserverFixture;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.inject.Guice;

import okhttp3.WebSocket;

public class BatchSchedulerTest
{
	private static final Gson GSON = new Gson();

	private final Deque<Runnable> waiting = new ArrayDeque<>();
	private final BatchScheduler scheduler = Guice.createInjector(binder -> binder.bind(ScheduledExecutorService.class)
	        .toInstance(GameObserverFixture.standsIn(ScheduledExecutorService.class, (proxy, method, arguments) ->
	        {
		        waiting.add((Runnable) arguments[0]);
		        return null;
	        }))).getInstance(BatchScheduler.class);
	private WebSocket open;
	private boolean endsAtItsNextSend;
	private boolean refusesItsNextSend;

	private void settles()
	{
		while (!waiting.isEmpty())
		{
			waiting.poll().run();
		}
	}

	private WebSocket opens(final List<String> arrived)
	{
		open = GameObserverFixture.standsIn(WebSocket.class, (proxy, method, arguments) ->
		{
			if ("equals".equals(method.getName()))
			{
				return proxy == arguments[0];
			}
			final JsonObject frame = GSON.fromJson((String) arguments[0], JsonObject.class);
			arrived.add(frame.get("name").getAsString() + ":" + frame.get(SocketConstants.WS_FIELD_SEQ) + ":"
			        + frame.get(SocketConstants.WS_FIELD_ORIGIN));
			if (endsAtItsNextSend || refusesItsNextSend)
			{
				final boolean refused = refusesItsNextSend;
				endsAtItsNextSend = false;
				refusesItsNextSend = false;
				open = null;
				scheduler.reopen();
				return !refused;
			}
			return true;
		});
		return open;
	}

	private void sends(final String name, final String type)
	{
		scheduler.send(new MessageTypes(SocketConstants.WS_TYPE_BATCH, "name", name, SocketConstants.WS_FIELD_EVENTS,
		        List.of(new MessageTypes(type))), () -> open);
		settles();
	}

	private void confirms(final WebSocket socket)
	{
		scheduler.acknowledge(socket, 1);
		scheduler.drainAndArm(socket, () -> open);
		settles();
	}

	@Test
	public void aConnectionThatEndsWithItsLastWaitingBatchLeavesTheNextOneToBeginAnew()
	{
		final List<String> former = new ArrayList<>();
		final WebSocket first = opens(former);
		sends("identity", SocketConstants.EVENT_IDENTITY);
		sends("level", "level");
		endsAtItsNextSend = true;
		confirms(first);
		assertEquals(List.of("identity:1:null", "level:2:1"), former);

		final List<String> next = new ArrayList<>();
		final WebSocket second = opens(next);
		sends("identity", SocketConstants.EVENT_IDENTITY);
		sends("later", "level");
		assertEquals(List.of("identity:1:null"), next);
		confirms(second);
		assertEquals(List.of("identity:1:null", "level:2:1", "later:3:2"), next);
	}

	@Test
	public void whatIsOfferedAfterTheWaitingBatchesLeavesAtOnceOnTheSameConnection()
	{
		final List<String> arrived = new ArrayList<>();
		final WebSocket only = opens(arrived);
		sends("identity", SocketConstants.EVENT_IDENTITY);
		confirms(only);
		sends("level", "level");
		assertEquals(List.of("identity:1:null", "level:2:1"), arrived);
	}

	@Test
	public void aControlMessageTheClosingSocketRefusesLeavesOnTheNextConnection()
	{
		final List<String> former = new ArrayList<>();
		final WebSocket first = opens(former);
		sends("identity", SocketConstants.EVENT_IDENTITY);
		confirms(first);
		refusesItsNextSend = true;
		scheduler.send(new MessageTypes("consent_response", "name", "answer"), () -> open);
		settles();

		final List<String> next = new ArrayList<>();
		final WebSocket second = opens(next);
		sends("identity", SocketConstants.EVENT_IDENTITY);
		confirms(second);
		assertEquals(List.of("identity:1:null", "answer:null:null"), next);
	}
}
