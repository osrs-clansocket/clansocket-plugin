/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.time.Instant;
import java.util.Objects;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.WorldChanged;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.counters.TickCounter;
import com.clansocket.core.types.ClanTypes;
import com.clansocket.runtime.resolvers.ClanResolver;
import com.clansocket.core.constants.ClanConstants;
import com.clansocket.core.constants.IdentityConstants;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.emitters.IdentityEmitter;
import com.clansocket.runtime.registries.ConnectionRegistry;
import com.clansocket.runtime.state.ClanState;
import com.clansocket.runtime.state.ConsumerState;

@Singleton
public class IdentityObserver extends LoginBaseObserver
{
	private enum Phase
	{
		AWAITING_LOGIN, WARMUP, ACTIVE
	}

	@Inject
	private IdentityEmitter emitter;
	@Inject
	private SocketAdapter socket;
	@Inject
	private ClanResolver clanResolver;
	@Inject
	private ClanState told;
	@Inject
	private ConsumerState consumers;
	@Inject
	private ConnectionRegistry listeners;

	private final TickCounter warmup = new TickCounter(ClanConstants.CLAN_SETTINGS_TICK_WAIT);
	private final TickCounter reassert = new TickCounter(IdentityConstants.IDENTITY_REASSERT_TICKS);
	private final TickCounter moved = new TickCounter(ClanConstants.CLAN_SETTINGS_TICK_WAIT);

	private volatile Phase phase = Phase.WARMUP;
	private volatile boolean sessionReminderSent;
	private volatile boolean hasMovedInPlay;
	private volatile String sessionStartIso;
	private volatile String sentStanding;

	@Override
	protected void onLoginScreen()
	{
		phase = Phase.AWAITING_LOGIN;
		warmup.reset();
		reassert.reset();
		sessionReminderSent = false;
		hasMovedInPlay = false;
		sessionStartIso = null;
		told.forget();
		consumers.belongsTo(null);
		socket.depart();
	}

	@Override
	protected void onLoggedIn()
	{
		sessionStart();
		if (phase != Phase.AWAITING_LOGIN)
		{
			return;
		}
		phase = Phase.WARMUP;
		warmup.reset();
	}

	private String sessionStart()
	{
		if (sessionStartIso == null)
		{
			sessionStartIso = Instant.now().toString();
		}
		return sessionStartIso;
	}

	@Override
	protected void onOtherGameState(final GameState state)
	{
		if ((state == GameState.HOPPING || state == GameState.CONNECTION_LOST)
		        && (phase == Phase.ACTIVE || phase == Phase.WARMUP))
		{
			phase = Phase.WARMUP;
			warmup.reset();
		}
	}

	@Override
	public void resetForReconnect()
	{
		phase = Phase.WARMUP;
		warmup.skipToReady();
		reassert.reset();
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (phase == Phase.WARMUP)
		{
			attemptInitialEmit();
		} else if (phase == Phase.ACTIVE && isLoggedIn())
		{
			socket.arrive();
			maybeReassert();
		}
	}

	private void attemptInitialEmit()
	{
		final Player local = client.getLocalPlayer();
		if (local == null || local.getName() == null || client.getAccountHash() == IdentityConstants.NO_ACCOUNT)
		{
			return;
		}
		if (!warmup.tickAndReady() || !socket.arrive())
		{
			return;
		}
		phase = Phase.ACTIVE;
		consumers.belongsTo(Long.toUnsignedString(client.getAccountHash()));
		emit(local, clanResolver.resolve(local.getName()), hasMovedInPlay);
	}

	private void maybeReassert()
	{
		final Player local = client.getLocalPlayer();
		if (local == null || local.getName() == null)
		{
			return;
		}
		final boolean isDue = reassert.tickAndReady();
		final ClanTypes clan = clanResolver.resolve(local.getName());
		if (!Objects.equals(standing(clan), sentStanding))
		{
			if (moved.tickAndReady())
			{
				phase = Phase.WARMUP;
				warmup.skipToReady();
				hasMovedInPlay = true;
			}
			return;
		}
		moved.reset();
		if (isDue)
		{
			emit(local, clan, true);
		}
	}

	private void emit(final Player local, final ClanTypes clan, final boolean isLasting)
	{
		moved.reset();
		reassert.reset();
		hasMovedInPlay = false;
		sentStanding = standing(clan);
		final boolean isNewClan = told.tell(clan.name, isLasting);
		sessionReminderSent = emitter.emit(local, sessionStart(), sessionReminderSent, clan);
		if (isNewClan)
		{
			listeners.fireOnReidentify();
		}
	}

	private static String standing(final ClanTypes clan)
	{
		return clan.name == null ? null : clan.rank + " of " + clan.name;
	}

	@Subscribe
	public void onWorldChanged(final WorldChanged event)
	{
		phase = Phase.WARMUP;
		warmup.reset();
		reassert.reset();
		hasMovedInPlay = false;
	}
}
