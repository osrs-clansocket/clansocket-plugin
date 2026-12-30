/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import javax.inject.Inject;

import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import com.clansocket.runtime.batching.MessageBatching;

public abstract class BaseObserver
{
	@Inject
	protected Client client;
	@Inject
	protected MessageBatching batcher;

	protected final boolean isLoggedIn()
	{
		return client.getGameState() == GameState.LOGGED_IN;
	}

	protected final boolean isLocalPlayer(final Actor actor)
	{
		return actor != null && actor == client.getLocalPlayer();
	}
}
