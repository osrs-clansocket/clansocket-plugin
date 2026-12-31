/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.adapters.ConnectionAdapterFixture;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.observers.GameObserverFixture;
import com.clansocket.runtime.state.ConsumerState;

public class ConsumerViewTest
{
	private static final long ARRIVAL_MS = 5000L;

	private final GameObserverFixture plugin = new GameObserverFixture();
	private final ConsumerState consumers = plugin.part(ConsumerState.class);
	private ConsumerView panel;

	@Before
	public void opensThePanel() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> panel = plugin.part(ConsumerView.class));
	}

	@After
	public void closes()
	{
		plugin.close();
	}

	private static ConsumerState.Service service(final String id, final String name)
	{
		return new ConsumerState.Service(id, name, System.currentTimeMillis() + ARRIVAL_MS * ARRIVAL_MS);
	}

	@Test
	public void eachApprovedServiceIsShownAsPlainText() throws Exception
	{
		assertEquals("", PanelViewFixture.shown(panel));
		consumers.add(service("g-1", "<i>A Site</i>"));
		consumers.add(service("g-2", "A Tracker"));
		final String text = PanelViewFixture.shown(panel);
		assertTrue(text, text.contains("&lt;i&gt;A Site"));
		assertTrue(text, text.contains("A Tracker"));
	}

	@Test
	public void theRelayIsToldTheListAheadOfTheIdentityAndTheStopAtOnce() throws Exception
	{
		final SocketAdapter socket = plugin.part(SocketAdapter.class);
		consumers.belongsTo("1");
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture())
		{
			socket.aimAt(relay.url());
			consumers.add(service("g-1", "A Site"));
			socket.connect(relay.url());
			relay.join(ARRIVAL_MS);
			socket.send(new MessageTypes(SocketConstants.WS_TYPE_BATCH, "tick", 0, "events",
			        List.of(new MessageTypes(SocketConstants.EVENT_IDENTITY, SocketConstants.FIELD_ACCOUNT, "1"))));
			assertEquals("{\"type\":\"player_grants\",\"grantIds\":[\"g-1\"],\"accountHash\":\"1\"}", relay.next(ARRIVAL_MS));
			final String named = relay.next(ARRIVAL_MS);
			assertTrue(named, named.contains(SocketConstants.EVENT_IDENTITY));
			PanelViewFixture.press(panel, "STOP");
			assertEquals("{\"type\":\"player_grants\",\"grantIds\":[],\"accountHash\":\"1\"}", relay.next(ARRIVAL_MS));
			assertEquals("", PanelViewFixture.shown(panel));
			socket.disconnect();
		}
	}
}
