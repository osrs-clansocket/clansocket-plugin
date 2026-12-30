/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.adapters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

final class SocketAdapterFixture
{
	static final MessageTypes IDENTITY = new MessageTypes(SocketConstants.EVENT_IDENTITY, "rsn", "a");
	static final MessageTypes LEVEL = new MessageTypes("level", "skill", "ATTACK");
	static final long ARRIVAL_MS = 5000L;
	static final long WITHIN_PAUSE_MS = SocketConstants.DRAIN_PAUSE_MS / 2;
	static final long PAST_PAUSE_MS = SocketConstants.DRAIN_PAUSE_MS * 3 / 2;
	private static final Gson GSON = new Gson();

	private SocketAdapterFixture()
	{
	}

	interface Conversation
	{
		void with(SocketAdapter adapter, ConnectionAdapterFixture relay) throws Exception;
	}

	static String arrives(final ConnectionAdapterFixture relay, final long seq, final Long origin)
	        throws InterruptedException
	{
		final String text = relay.next(ARRIVAL_MS);
		assertNotNull(text);
		final JsonObject frame = GSON.fromJson(text, JsonObject.class);
		assertEquals(seq, frame.get(SocketConstants.WS_FIELD_SEQ).getAsLong());
		assertTrue(frame.has(SocketConstants.WS_FIELD_RUN));
		assertEquals(origin, frame.has(SocketConstants.WS_FIELD_ORIGIN)
		        ? Long.valueOf(frame.get(SocketConstants.WS_FIELD_ORIGIN).getAsLong()) : null);
		return frame.get(SocketConstants.WS_FIELD_RUN).getAsString();
	}

	static void conversing(final Conversation held) throws Exception
	{
		final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture())
		{
			final SocketAdapter adapter = ConnectionAdapterFixture.adapter(executor);
			adapter.connect(relay.url());
			held.with(adapter, relay);
			adapter.disconnect();
		}
		finally
		{
			executor.shutdown();
		}
	}

	static void refusing(final String resend, final Conversation then) throws Exception
	{
		conversing((adapter, relay) ->
		{
			adapter.send(batch(IDENTITY));
			arrives(relay, 1, null);
			relay.send("{\"type\":\"identity_ok\"}");
			adapter.send(batch(LEVEL));
			arrives(relay, 2, 1L);
			relay.send("{\"type\":\"refused\",\"seq\":2,\"reason\":\"planted\",\"resend\":\"" + resend + "\"}");
			then.with(adapter, relay);
		});
	}

	static String identifiedAs(final MessageTypes identity, final SocketAdapter adapter,
	        final ConnectionAdapterFixture relay) throws Exception
	{
		relay.join(ARRIVAL_MS);
		return confirmed(identity, adapter, relay);
	}

	static String identified(final SocketAdapter adapter, final ConnectionAdapterFixture relay) throws Exception
	{
		return identifiedAs(IDENTITY, adapter, relay);
	}

	static String confirmed(final MessageTypes identity, final SocketAdapter adapter,
	        final ConnectionAdapterFixture relay) throws Exception
	{
		adapter.send(batch(identity));
		final String run = arrives(relay, 1, null);
		relay.send("{\"type\":\"ack\",\"seq\":1}");
		relay.send("{\"type\":\"identity_ok\"}");
		return run;
	}

	static MessageTypes batch(final MessageTypes... events)
	{
		return new MessageTypes(SocketConstants.WS_TYPE_BATCH, "tick", 1, SocketConstants.WS_FIELD_EVENTS,
		        List.of(events));
	}
}
