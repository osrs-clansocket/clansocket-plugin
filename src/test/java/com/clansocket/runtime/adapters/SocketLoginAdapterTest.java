/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.adapters;

import static com.clansocket.runtime.adapters.SocketAdapterFixture.ARRIVAL_MS;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.LEVEL;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.PAST_PAUSE_MS;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.WITHIN_PAUSE_MS;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.arrives;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.batch;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.conversing;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.identifiedAs;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.refusing;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;

public class SocketLoginAdapterTest
{
	private static final MessageTypes OTHER_LEVEL = new MessageTypes("level", "skill", "MAGIC");
	private static final MessageTypes FIRST = new MessageTypes(SocketConstants.EVENT_IDENTITY, "accountHash", "1");
	private static final MessageTypes SECOND = new MessageTypes(SocketConstants.EVENT_IDENTITY, "accountHash", "2");
	private static final MessageTypes LOGOUT = new MessageTypes("login_state", "state", "LOGIN_SCREEN");

	private interface Arrival
	{
		void of(ConnectionAdapterFixture relay) throws Exception;
	}

	@Test
	public void anotherCharactersMessagesWaitForItsOwnIdentityOnAnOpenConnection() throws Exception
	{
		conversing((adapter, relay) ->
		{
			identifiedAs(FIRST, adapter, relay);
			adapter.send(batch(LEVEL));
			arrives(relay, 2, 1L);
			adapter.send(batch(LOGOUT));
			arrives(relay, 3, 2L);
			adapter.send(batch(OTHER_LEVEL));
			relay.send("{\"type\":\"identity_ok\"}");
			assertNull(relay.next(WITHIN_PAUSE_MS));
			adapter.send(batch(SECOND));
			arrives(relay, 4, null);
			assertNull(relay.next(WITHIN_PAUSE_MS));
			relay.send("{\"type\":\"identity_ok\"}");
			arrives(relay, 5, 3L);
		});
	}

	@Test
	public void whatWaitedAtALogoutLeavesAndTheNextLoginStaysHeld() throws Exception
	{
		refusing(SocketConstants.RESEND_PAUSE, (adapter, relay) ->
		{
			assertNull(relay.next(WITHIN_PAUSE_MS));
			adapter.send(batch(LOGOUT));
			adapter.send(batch(OTHER_LEVEL));
			arrives(relay, 3, 2L);
			arrives(relay, 4, 3L);
			assertNull(relay.next(PAST_PAUSE_MS));
		});
	}

	@Test
	public void whatWaitedOfOneCharacterNeverLeavesUnderAnothersIdentity() throws Exception
	{
		changesCharacterWhileDropped(SECOND, relay ->
		{
			final String text = relay.next(ARRIVAL_MS);
			assertNotNull(text);
			assertTrue(text, text.contains("MAGIC"));
			assertNull(relay.next(WITHIN_PAUSE_MS));
		});
	}

	@Test
	public void whatWaitedOfTheSameAccountLeavesAfterItsNextLogin() throws Exception
	{
		changesCharacterWhileDropped(FIRST, relay ->
		{
			for (long origin = 1; origin <= 4; origin++)
			{
				arrives(relay, origin + 1, origin);
			}
			assertNull(relay.next(WITHIN_PAUSE_MS));
		});
	}

	private static void changesCharacterWhileDropped(final MessageTypes next, final Arrival then) throws Exception
	{
		conversing((adapter, relay) ->
		{
			identifiedAs(FIRST, adapter, relay);
			adapter.send(batch(LEVEL));
			arrives(relay, 2, 1L);
			relay.drop();
			adapter.send(batch(LEVEL));
			adapter.send(batch(LOGOUT));
			adapter.send(batch(OTHER_LEVEL));
			identifiedAs(next, adapter, relay);
			then.of(relay);
		});
	}
}
