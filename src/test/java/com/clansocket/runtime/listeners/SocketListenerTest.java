/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.listeners;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;

import org.junit.Test;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.state.ConnectionState;
import com.clansocket.runtime.state.ConsumerState;
import com.clansocket.runtime.state.SessionState;
import com.clansocket.runtime.writers.PresetWriter;
import com.google.inject.Guice;
import com.google.inject.Injector;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import okhttp3.OkHttpClient;
import okhttp3.WebSocket;

public class SocketListenerTest
{
	private final Injector parts = parts();

	@Test
	public void aSocketThatIsNoLongerCurrentChangesNoState()
	{
		final SocketAdapter socket = parts.getInstance(SocketAdapter.class);
		socket.disconnect();
		final SocketListener former = new SocketListener(socket, parts.getInstance(MessageListener.class));
		final WebSocket stale = standsIn(WebSocket.class, (proxy, method, arguments) ->
		        method.getReturnType() == boolean.class ? Boolean.FALSE : null);
		former.onOpen(stale, null);
		former.onMessage(stale, "{\"type\":\"welcome\",\"sessionId\":\"s-former\"}");
		former.onMessage(stale, "{\"type\":\"player_grant\",\"grantId\":\"g-former\",\"requestingDisplayName\":"
		        + "\"A Site\",\"expiresAt\":" + Long.MAX_VALUE + "}");
		assertNotEquals(ConnectionState.Status.CONNECTED, parts.getInstance(ConnectionState.class).getStatus());
		assertNull(parts.getInstance(SessionState.class).getSessionId());
		assertEquals(List.of(), parts.getInstance(ConsumerState.class).services());
	}

	private static <T> T standsIn(final Class<T> type, final InvocationHandler handler)
	{
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
	}

	private static Injector parts()
	{
		final Client client = standsIn(Client.class, (proxy, method, arguments) ->
		{
			if ("getGameState".equals(method.getName()))
			{
				return GameState.LOGGED_IN;
			}
			return method.getReturnType() == int.class ? 0 : null;
		});
		return Guice.createInjector(binder ->
		{
			binder.bind(Client.class).toInstance(client);
			binder.bind(OkHttpClient.class).toInstance(new OkHttpClient());
			binder.bind(ScheduledExecutorService.class)
			        .toInstance(standsIn(ScheduledExecutorService.class, (proxy, method, arguments) -> null));
			binder.bind(PresetWriter.class).toInstance(new PresetWriter(null, new EventBus()));
			binder.bind(SocketConfig.class).toInstance(new SocketConfig()
			{
			});
			binder.bind(ClientThread.class).toInstance(new ClientThread()
			{
				@Override
				public void invokeLater(final Runnable work)
				{
					work.run();
				}
			});
		});
	}
}
