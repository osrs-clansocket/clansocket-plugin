/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.adapters;

import java.util.concurrent.TimeUnit;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

@Singleton
public final class ConnectionAdapter
{
	@Inject
	private OkHttpClient http;
	private volatile OkHttpClient wsHttp;

	public WebSocket open(final String endpoint, final WebSocketListener callback)
	{
		OkHttpClient client = wsHttp;
		if (client == null)
		{
			client = http.newBuilder().pingInterval(SocketConstants.WS_PING_INTERVAL_SECONDS, TimeUnit.SECONDS)
			        .build();
			wsHttp = client;
		}
		return client.newWebSocket(new Request.Builder().url(endpoint).build(), callback);
	}
}
