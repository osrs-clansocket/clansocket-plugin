/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.emitters;

import static org.junit.Assert.assertEquals;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;

import org.junit.Test;

import com.clansocket.core.constants.SocketConstants;
import com.google.inject.Guice;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.callback.ClientThread;

public class ChatEmitterTest
{
	private static final String BRAND = "<col=ffcc33>[ClanSocket]</col> ";

	private final List<String> lines = new ArrayList<>();
	private final ChatEmitter chat = chat();

	@Test
	public void aBroadcastKeepsItsWordsAndLosesItsTags()
	{
		assertEquals("Raid at 8 tonight", broadcast("Raid at 8 tonight"));
		assertEquals("Raid at 8", broadcast("Raid at <col=ff0000>8</col>"));
		assertEquals("hello", broadcast("<img=2>hello"));
	}

	@Test
	public void aBroadcastShowsItsSignsAsText()
	{
		assertEquals("<lt>3", broadcast("<lt>3"));
		assertEquals("a <lt> b", broadcast("a < b"));
		assertEquals("one<br>two", broadcast("one\ntwo"));
	}

	@Test
	public void anEmptyBroadcastWritesNoLine()
	{
		chat.serverBroadcast("");
		chat.serverBroadcast(null);
		assertEquals(Collections.emptyList(), lines);
	}

	@Test
	public void aReminderKeepsThePluginsColoursAndLosesThoseOfTheClanName()
	{
		chat.clanReminder(SocketConstants.REASON_NOT_REGISTERED, "<col=ff0000>Varietyz</col>");
		assertEquals(Collections.singletonList(BRAND + "Clan 'Varietyz' is not registered on ClanSocket."
		        + " Owner or deputy must register at clansocket.com to enable telemetry."), lines);
	}

	@Test
	public void aClosingReasonLosesItsTags()
	{
		chat.disconnected("<img=2>bye");
		assertEquals(Collections.singletonList(
		        BRAND + "Connection <col=ff6600>OFFLINE</col> (bye). Attempting to reconnect..."), lines);
	}

	private String broadcast(final String message)
	{
		lines.clear();
		chat.serverBroadcast(message);
		assertEquals(1, lines.size());
		return lines.get(0);
	}

	private static <T> T standsIn(final Class<T> type, final InvocationHandler handler)
	{
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
	}

	private ChatEmitter chat()
	{
		final Client client = standsIn(Client.class, (proxy, method, arguments) ->
		{
			if ("addChatMessage".equals(method.getName()))
			{
				lines.add((String) arguments[2]);
			}
			return "getGameState".equals(method.getName()) ? GameState.LOGGED_IN : null;
		});
		final ScheduledExecutorService executor = standsIn(ScheduledExecutorService.class,
		        (proxy, method, arguments) ->
		{
			if ("schedule".equals(method.getName()))
			{
				((Runnable) arguments[0]).run();
			}
			return null;
		});
		return Guice.createInjector(binder ->
		{
			binder.bind(Client.class).toInstance(client);
			binder.bind(ScheduledExecutorService.class).toInstance(executor);
			binder.bind(ClientThread.class).toInstance(new ClientThread()
			{
				@Override
				public void invokeLater(final Runnable work)
				{
					work.run();
				}
			});
		}).getInstance(ChatEmitter.class);
	}
}
