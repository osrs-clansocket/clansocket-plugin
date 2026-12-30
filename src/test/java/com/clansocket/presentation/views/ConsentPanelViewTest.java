/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.swing.SwingUtilities;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.runtime.adapters.ConnectionAdapterFixture;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.coordinators.RequestCoordinator;
import com.clansocket.runtime.listeners.MessageListener;
import com.clansocket.runtime.observers.GameObserverFixture;
import com.clansocket.runtime.state.GrantState;
import com.clansocket.runtime.state.NameState;
import com.clansocket.runtime.state.RequestState;

import net.runelite.client.callback.ClientThread;

public class ConsentPanelViewTest
{
	private static final long ARRIVAL_MS = 5000L;
	private static final long LEFT_MS = 60_000L;
	private static final long SHORT_MS = 200L;
	private static final String NAME = "rsn_verify";
	private static final String CLAIM = "claim_consent";
	private static final String PLAYER = "player_consent";
	private static final String DATA = "data";

	private final GameObserverFixture plugin = new GameObserverFixture();
	private ConsentPanelView panel;

	@Before
	public void opensThePanel() throws Exception
	{
		final RequestCoordinator coordinator = new RequestCoordinator(plugin.part(GrantState.class), new ClientThread()
		{
			@Override
			public void invokeLater(final Runnable unread)
			{
			}
		}, null, null);
		SwingUtilities.invokeAndWait(() ->
		{
			panel = new ConsentPanelView(plugin.part(NameView.class), plugin.part(ClaimView.class),
			        new RequestView(plugin.part(SocketAdapter.class), plugin.part(RequestState.class), coordinator),
			        plugin.part(GrantView.class));
			panel.asksThePlayer(plugin.part(AccountView.class));
		});
	}

	@After
	public void closes()
	{
		plugin.close();
	}

	private static String request(final String kind, final long id, final String asker, final long leftMs)
	{
		return "{\"type\":\"" + kind + "_request\",\"requestId\":" + id + ",\"requestingDisplayName\":\"" + asker
		        + "\",\"requestedRsn\":\"planted name\",\"requestedClanName\":\"planted clan\","
		        + "\"switches\":[\"streamLoot\"],\"seconds\":60,\"expiresAt\":"
		        + (System.currentTimeMillis() + leftMs) + "}";
	}

	private static String cancelled(final String kind, final long id)
	{
		final String type = DATA.equals(kind) ? "data_request_cancelled" : kind + "_cancelled";
		return "{\"type\":\"" + type + "\",\"requestId\":" + id + "}";
	}

	private void answers(final String text)
	{
		plugin.part(MessageListener.class).onMessage(null, null, text);
	}

	private void shows(final String... expected) throws Exception
	{
		final String text = PanelViewFixture.shown(panel);
		for (final String each : expected)
		{
			assertTrue(text, text.contains(each));
		}
	}

	private void showsNoBanner() throws Exception
	{
		assertEquals("", PanelViewFixture.shown(panel));
	}

	@Test
	public void eachKindOfRequestShowsUntilTheServerCancelsThatOne() throws Exception
	{
		showsNoBanner();
		final String[][] kinds = {
		        {NAME, "rsn verify request", "planted name"},
		        {CLAIM, "clan claim request", "planted clan"}, {PLAYER, "your own data", "planted name"},
		        {DATA, "data request", "Loot"},
		};
		for (final String[] kind : kinds)
		{
			answers(request(kind[0], 7L, "first asker", LEFT_MS));
			shows(kind[1], kind[2], "first asker");
			answers(cancelled(kind[0], 8L));
			shows(kind[1]);
			answers(cancelled(kind[0], 7L));
			showsNoBanner();
		}
	}

	@Test
	public void aNewerRequestTakesTheBannerOfTheOneBefore() throws Exception
	{
		answers(request(NAME, 7L, "first asker", LEFT_MS));
		answers(request(NAME, 8L, "second asker", LEFT_MS));
		shows("second asker");
		assertFalse(PanelViewFixture.shown(panel).contains("first asker"));
	}

	@Test
	public void aRequestLeavesThePanelAtItsTime() throws Exception
	{
		answers(request(NAME, 7L, "late asker", -LEFT_MS));
		showsNoBanner();
		final CountDownLatch ended = new CountDownLatch(2);
		plugin.part(NameState.class).addListener(ended::countDown);
		answers(request(NAME, 8L, "brief asker", SHORT_MS));
		assertTrue(ended.await(ARRIVAL_MS, TimeUnit.MILLISECONDS));
		showsNoBanner();
	}

	@Test
	public void aConfirmedRequestTurnsIntoTheSharingBannerAndItsStopReachesTheRelay() throws Exception
	{
		final SocketAdapter socket = plugin.part(SocketAdapter.class);
		final CountDownLatch asked = new CountDownLatch(1);
		plugin.part(RequestState.class).addListener(asked::countDown);
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture())
		{
			socket.connect(relay.url());
			relay.join(ARRIVAL_MS);
			relay.send("{\"type\":\"identity_ok\"}");
			relay.send(request(DATA, 9L, "planted service", LEFT_MS));
			assertTrue(asked.await(ARRIVAL_MS, TimeUnit.MILLISECONDS));
			shows("data request", "planted service");
			PanelViewFixture.press(panel, "CONFIRM");
			reaches(relay, "\"action\":\"confirm\"");
			shows("sharing data", "planted service");
			assertFalse(PanelViewFixture.shown(panel).contains("data request"));
			PanelViewFixture.press(panel, "STOP");
			reaches(relay, "\"action\":\"stop\"");
			showsNoBanner();
			socket.disconnect();
		}
	}

	private static void reaches(final ConnectionAdapterFixture relay, final String action) throws Exception
	{
		final String frame = relay.next(ARRIVAL_MS);
		assertNotNull(frame);
		for (final String sent : new String[] {"\"type\":\"data_request_response\"", "\"requestId\":9", action})
		{
			assertTrue(frame, frame.contains(sent));
		}
	}
}
