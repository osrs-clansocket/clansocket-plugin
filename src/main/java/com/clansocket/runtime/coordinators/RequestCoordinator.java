/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.coordinators;

import java.util.concurrent.TimeUnit;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.client.callback.ClientThread;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.observers.BankObserver;
import com.clansocket.runtime.registries.GameRegistry;
import com.clansocket.runtime.state.GrantState;
import com.clansocket.runtime.state.RequestState;

@Singleton
public class RequestCoordinator
{
	private final GrantState grant;
	private final ClientThread clientThread;
	private final GameRegistry trackers;
	private final BankObserver bank;

	@Inject
	public RequestCoordinator(final GrantState grant, final ClientThread clientThread, final GameRegistry trackers,
	        final BankObserver bank) {
		this.grant = grant;
		this.clientThread = clientThread;
		this.trackers = trackers;
		this.bank = bank;
	}

	public void start(final RequestState.Request request)
	{
		final String requester = request.getRequester().isEmpty()
		        ? request.getRequestingDisplayName()
		        : request.getRequester();
		final long endsAtMs = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(request.getSeconds())
		        + SocketConstants.DATA_GRANT_SLACK_MS;
		grant.start(new GrantState.View(request.getRequestId(), requester, request.getSwitchKeys(), request.isSnapshot(),
		        endsAtMs));
		clientThread.invokeLater(() ->
		{
			trackers.broadcastResetForReconnect();
			bank.offerLastSnapshot();
		});
	}
}
