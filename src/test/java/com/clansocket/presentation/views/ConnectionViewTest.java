/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import javax.swing.SwingUtilities;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.runtime.listeners.MessageListener;
import com.clansocket.runtime.observers.GameObserverFixture;
import com.clansocket.runtime.state.ConnectionState;

import net.runelite.api.GameState;
import net.runelite.api.clan.ClanChannel;

public class ConnectionViewTest
{
	private static final String CLAN = "clan: Varietyz";

	private final GameObserverFixture plugin = new GameObserverFixture();
	private final ConnectionState connection = plugin.part(ConnectionState.class);
	private ConnectionView view;

	@Before
	public void opensThePanelInAClan() throws Exception
	{
		final ClanChannel channel = GameObserverFixture.standsIn(ClanChannel.class,
		        (proxy, method, arguments) -> "getName".equals(method.getName()) ? "Varietyz" : null);
		plugin.answers("getClanChannel", arguments -> channel);
		SwingUtilities.invokeAndWait(() -> view = plugin.part(ConnectionView.class));
	}

	@After
	public void closes()
	{
		plugin.close();
	}

	private String shown() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> view.refresh(connection));
		return PanelViewFixture.shown(view);
	}

	private void answers(final String text)
	{
		plugin.part(MessageListener.class).onMessage(null, null, text);
	}

	private void shows(final String expected) throws Exception
	{
		final String text = shown();
		assertTrue(text, text.contains(expected));
	}

	@Test
	public void theClansLineFollowsEachAnswerOfTheServer() throws Exception
	{
		shows(CLAN);
		assertFalse(shown().contains(CLAN + " ("));
		answers("{\"type\":\"clan_reminder\",\"reason\":\"not_registered\",\"clanName\":\"Varietyz\"}");
		shows(CLAN + " (unclaimed)");
		answers("{\"type\":\"clan_reminder\",\"reason\":\"not_member\",\"clanName\":\"Varietyz\"}");
		shows(CLAN + " (unverified)");
		answers("{\"type\":\"welcome\",\"sessionId\":\"s-1\"}");
		assertFalse(shown().contains(CLAN + " ("));
	}

	@Test
	public void aPlayerWithNoClanAndOneAtTheLoginScreenReadWhy() throws Exception
	{
		plugin.answers("getClanChannel", arguments -> null);
		shows("Not a clan member");
		plugin.answers("getGameState", arguments -> GameState.LOGIN_SCREEN);
		shows("Not logged in");
	}

	@Test
	public void theConnectionsLineFollowsItsState() throws Exception
	{
		shows("Offline");
		connection.markWaiting("wss://planted.example/data");
		shows("Waiting");
		shows("planted.example");
		connection.markConnecting("wss://planted.example/data");
		shows("Reconnect");
		connection.markConnected();
		shows("Online");
		connection.markReconnectAttempt(0);
		shows("Reconnect");
		connection.markReconnectAttempt(1);
		shows("Offline");
	}
}
