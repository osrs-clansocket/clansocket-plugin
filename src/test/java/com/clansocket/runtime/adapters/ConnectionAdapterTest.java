/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.adapters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.Test;

import com.google.inject.Guice;

import okhttp3.OkHttpClient;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public class ConnectionAdapterTest
{
	private static ConnectionAdapter adapter()
	{
		return Guice.createInjector(binder -> binder.bind(OkHttpClient.class).toInstance(new OkHttpClient()))
			.getInstance(ConnectionAdapter.class);
	}

	@Test
	public void aTextFrameCrossesTheBoundaryBothWays() throws Exception
	{
		final LinkedBlockingQueue<String> heard = new LinkedBlockingQueue<>();
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture())
		{
			final WebSocket socket = adapter().open(relay.url(), new WebSocketListener()
			{
				@Override
				public void onMessage(final WebSocket webSocket, final String text)
				{
					heard.offer(text);
				}
			});
			socket.send("{\"type\":\"hello\"}");
			assertEquals("{\"type\":\"hello\"}", relay.next(5000));
			relay.send("{\"type\":\"welcome\"}");
			assertEquals("{\"type\":\"welcome\"}", heard.poll(5, TimeUnit.SECONDS));
			socket.close(1000, "done");
		}
	}

	@Test
	public void aDropWithoutACloseFrameReachesThePluginAsAFailure() throws Exception
	{
		final CountDownLatch failed = new CountDownLatch(1);
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture())
		{
			final WebSocket socket = adapter().open(relay.url(), new WebSocketListener()
			{
				@Override
				public void onFailure(final WebSocket webSocket, final Throwable error, final Response response)
				{
					failed.countDown();
				}
			});
			socket.send("{\"type\":\"hello\"}");
			assertEquals("{\"type\":\"hello\"}", relay.next(5000));
			relay.drop();
			assertTrue(failed.await(5, TimeUnit.SECONDS));
		}
	}

	@Test
	public void aFaultWhileOpeningReachesThePluginAsAFailure() throws Exception
	{
		final LinkedBlockingQueue<String> failures = new LinkedBlockingQueue<>();
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture())
		{
			adapter().open(relay.url(), new WebSocketListener()
			{
				@Override
				public void onOpen(final WebSocket webSocket, final Response response)
				{
					throw new IllegalStateException("planted");
				}

				@Override
				public void onFailure(final WebSocket webSocket, final Throwable error, final Response response)
				{
					failures.offer(error.getMessage());
				}
			});
			assertEquals("planted", failures.poll(5, TimeUnit.SECONDS));
		}
	}

	@Test
	public void aCleanCloseReachesThePluginAsAClosingAndNoFailure() throws Exception
	{
		final CountDownLatch closing = new CountDownLatch(1);
		final CountDownLatch failed = new CountDownLatch(1);
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture())
		{
			final WebSocket socket = adapter().open(relay.url(), new WebSocketListener()
			{
				@Override
				public void onClosing(final WebSocket webSocket, final int code, final String reason)
				{
					closing.countDown();
				}

				@Override
				public void onFailure(final WebSocket webSocket, final Throwable error, final Response response)
				{
					failed.countDown();
				}
			});
			socket.send("{\"type\":\"hello\"}");
			assertEquals("{\"type\":\"hello\"}", relay.next(5000));
			relay.closeCleanly();
			assertTrue(closing.await(5, TimeUnit.SECONDS));
			assertFalse(failed.await(1, TimeUnit.SECONDS));
		}
	}
}
