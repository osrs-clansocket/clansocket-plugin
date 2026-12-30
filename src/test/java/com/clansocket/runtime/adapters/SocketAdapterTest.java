/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.adapters;

import static com.clansocket.runtime.adapters.SocketAdapterFixture.ARRIVAL_MS;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.IDENTITY;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.LEVEL;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.PAST_PAUSE_MS;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.WITHIN_PAUSE_MS;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.arrives;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.batch;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.confirmed;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.conversing;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.identified;
import static com.clansocket.runtime.adapters.SocketAdapterFixture.refusing;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.TimeUnit;

import org.junit.Test;

import com.clansocket.core.constants.SocketConstants;

public class SocketAdapterTest
{
	private static final int RELAY_REFUSALS = 50;

	@Test
	public void theFirstBurstCountsEachFrameBesideItsEvents() throws Exception
	{
		final int fitting = SocketConstants.DRAIN_BURST_EVENTS / 2;
		conversing((adapter, relay) ->
		{
			adapter.send(batch(IDENTITY));
			arrives(relay, 1, null);
			for (int offered = 0; offered <= fitting; offered++)
			{
				adapter.send(batch(LEVEL));
			}
			relay.send("{\"type\":\"identity_ok\"}");
			for (long origin = 1; origin <= fitting; origin++)
			{
				arrives(relay, origin + 1, origin);
			}
			assertNull(relay.next(WITHIN_PAUSE_MS));
			arrives(relay, fitting + 2, fitting + 1L);
		});
	}

	@Test
	public void aBatchRefusedForItsRateLeavesAgainAfterThePause() throws Exception
	{
		refusing(SocketConstants.RESEND_PAUSE, (adapter, relay) ->
		{
			assertNull(relay.next(WITHIN_PAUSE_MS));
			arrives(relay, 3, 2L);
		});
	}

	@Test
	public void aBatchRefusedForItsIdentityWaitsForTheNextOne() throws Exception
	{
		refusing(SocketConstants.RESEND_IDENTITY, (adapter, relay) ->
		{
			assertNull(relay.next(PAST_PAUSE_MS));
			adapter.send(batch(IDENTITY));
			arrives(relay, 3, null);
			relay.send("{\"type\":\"identity_ok\"}");
			arrives(relay, 4, 2L);
		});
	}

	@Test
	public void aBatchRefusedForGoodIsNotSentAgain() throws Exception
	{
		refusing("never", (adapter, relay) ->
		{
			assertNull(relay.next(PAST_PAUSE_MS));
			adapter.send(batch(LEVEL));
			arrives(relay, 3, 2L);
		});
	}

	@Test
	public void anUnconfirmedBatchLeavesAgainBehindTheIdentityOfTheNextConnection() throws Exception
	{
		conversing((adapter, relay) ->
		{
			final String run = identified(adapter, relay);
			adapter.send(batch(LEVEL));
			assertEquals(run, arrives(relay, 2, 1L));
			relay.drop();
			relay.join(ARRIVAL_MS);
			adapter.send(batch(IDENTITY));
			assertEquals(run, arrives(relay, 1, null));
			assertNull(relay.next(WITHIN_PAUSE_MS));
			relay.send("{\"type\":\"identity_ok\"}");
			assertEquals(run, arrives(relay, 2, 1L));
			assertNull(relay.next(WITHIN_PAUSE_MS));
		});
	}

	@Test
	public void aBatchDroppedTwiceKeepsItsOriginAheadOfOneOfferedBetweenTheConnections() throws Exception
	{
		conversing((adapter, relay) ->
		{
			final String run = identified(adapter, relay);
			adapter.send(batch(LEVEL));
			assertEquals(run, arrives(relay, 2, 1L));
			relay.drop();
			assertEquals(run, identified(adapter, relay));
			assertEquals(run, arrives(relay, 2, 1L));
			relay.drop();
			adapter.send(batch(LEVEL));
			assertEquals(run, identified(adapter, relay));
			assertEquals(run, arrives(relay, 2, 1L));
			assertEquals(run, arrives(relay, 3, 2L));
			assertNull(relay.next(WITHIN_PAUSE_MS));
		});
	}

	@Test
	public void aDropLongerThanTheRelaysRefusalsLosesNoBatchAndSendsNoneBeforeTheIdentity() throws Exception
	{
		conversing((adapter, relay) ->
		{
			final String run = identified(adapter, relay);
			adapter.send(batch(LEVEL));
			assertEquals(run, arrives(relay, 2, 1L));
			relay.drop();
			for (int tick = 0; tick <= RELAY_REFUSALS; tick++)
			{
				adapter.send(batch(LEVEL));
			}
			relay.join(ARRIVAL_MS);
			assertNull(relay.next(WITHIN_PAUSE_MS));
			assertEquals(run, confirmed(IDENTITY, adapter, relay));
			for (long origin = 1; origin <= RELAY_REFUSALS + 2; origin++)
			{
				assertEquals(run, arrives(relay, origin + 1, origin));
			}
			assertNull(relay.next(WITHIN_PAUSE_MS));
		});
	}

	@Test
	public void aConnectionTheRelayEndsIsAnsweredAndFollowedByTheNextOneWithNoBatchLost() throws Exception
	{
		conversing((adapter, relay) ->
		{
			final String run = identified(adapter, relay);
			adapter.send(batch(LEVEL));
			assertEquals(run, arrives(relay, 2, 1L));
			relay.closeCleanly();
			assertEquals(run, identified(adapter, relay));
			assertEquals(run, arrives(relay, 2, 1L));
		});
	}

	@Test
	public void aRelayThatEndsEachConnectionBeforeTheIdentityIsAskedAfterALongerPauseEachTime() throws Exception
	{
		conversing((adapter, relay) ->
		{
			relay.join(ARRIVAL_MS);
			relay.closeCleanly();
			relay.join(ARRIVAL_MS);
			final long ended = System.nanoTime();
			relay.closeCleanly();
			relay.join(ARRIVAL_MS);
			assertTrue(System.nanoTime() - ended >= TimeUnit.MILLISECONDS.toNanos(2 * SocketConstants.RECONNECT_INITIAL_MS));
		});
	}

	@Test
	public void anOpenConnectionIsKeptWhenASecondOneIsAskedFor() throws Exception
	{
		conversing((adapter, relay) ->
		{
			adapter.connect(relay.url());
			final String run = identified(adapter, relay);
			adapter.send(batch(LEVEL));
			assertEquals(run, arrives(relay, 2, 1L));
		});
	}
}
