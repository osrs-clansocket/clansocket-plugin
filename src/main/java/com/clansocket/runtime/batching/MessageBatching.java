/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.batching;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.state.MeterState;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.rules.BatchRule;
import com.clansocket.runtime.state.ConsumerState;
import com.clansocket.runtime.state.GrantState;

@Singleton
public class MessageBatching
{
	private static final String PLACE = "where";
	private static final String DEATH = "death";
	private static final Set<String> DEATH_PLACE = Set.of("x", "y", "plane", "regionId", "regionName", "area",
	        "respawnX", "respawnY", "respawnPlane", "respawnRegionId", "respawnRegionName", "respawnArea");

	@Inject
	private SocketAdapter socket;
	@Inject
	private Client client;
	@Inject
	private MeterState panelStats;
	@Inject
	private SocketConfig config;
	@Inject
	private GrantState grant;
	@Inject
	private ConsumerState consumers;

	private final List<MessageTypes> pending = new ArrayList<>();

	public void enqueue(final MessageTypes offered)
	{
		final long now = System.currentTimeMillis();
		final boolean locationOn = SwitchRegistry.LOCATION.isEnabled(config);
		final MessageTypes event = located(offered, locationOn);
		final SwitchRegistry gate = switchOf(event);
		if (gate != null)
		{
			grant.offer(gate, located(offered, locationOn || grant.covers(SwitchRegistry.LOCATION, now)), now);
			if (!gate.isEnabled(config))
			{
				return;
			}
		}
		if (!BatchRule.namesThePlayer(event) && consumers.isAlone())
		{
			return;
		}
		if (gate != null)
		{
			panelStats.bump(gate);
		}
		synchronized (pending)
		{
			pending.add(event);
		}
	}

	static MessageTypes located(final MessageTypes event, final boolean locationOn)
	{
		if (locationOn || switchOf(event) == SwitchRegistry.LOCATION)
		{
			return event;
		}
		final MessageTypes kept = (MessageTypes) event.clone();
		kept.remove(PLACE);
		if (DEATH.equals(event.type()))
		{
			kept.keySet().removeAll(DEATH_PLACE);
		}
		return kept;
	}

	public void offerToGrant(final MessageTypes offered)
	{
		final long now = System.currentTimeMillis();
		final boolean placed = SwitchRegistry.LOCATION.isEnabled(config) || grant.covers(SwitchRegistry.LOCATION, now);
		final MessageTypes event = located(offered, placed);
		final SwitchRegistry gate = switchOf(event);
		if (gate != null)
		{
			grant.offer(gate, event, now);
		}
	}

	static SwitchRegistry switchOf(final MessageTypes event)
	{
		return SwitchRegistry.byMessage(event.type()).orElse(null);
	}

	@Subscribe(priority = -1f)
	public void onGameTick(final GameTick tick)
	{
		flushGrant();
		flush();
	}

	@Subscribe
	public void onGameStateChanged(final GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			drop();
			grant.endAny();
		}
	}

	public void sendLogout()
	{
		drop();
		leave(List.of(new MessageTypes("login_state", "state", GameState.LOGIN_SCREEN.name())));
	}

	private void drop()
	{
		synchronized (pending)
		{
			pending.clear();
		}
	}

	private void leave(final List<MessageTypes> events)
	{
		socket.send(new MessageTypes(SocketConstants.WS_TYPE_BATCH, "tick", client.getTickCount(),
		        SocketConstants.WS_FIELD_EVENTS, events));
	}

	private void flushGrant()
	{
		grant.drain().ifPresent(d -> socket.send(new MessageTypes(SocketConstants.WS_TYPE_DATA_REQUEST_ITEMS,
		        SocketConstants.WS_FIELD_REQUEST_ID, d.getRequestId(), SocketConstants.WS_FIELD_ITEMS,
		        d.getItems())));
	}

	private void flush()
	{
		final List<MessageTypes> toSend;
		synchronized (pending)
		{
			if (pending.isEmpty())
			{
				return;
			}
			toSend = new ArrayList<>(pending);
			pending.clear();
		}
		if (consumers.isAlone())
		{
			toSend.removeIf(event -> !BatchRule.namesThePlayer(event));
		}
		if (!toSend.isEmpty())
		{
			leave(toSend);
		}
	}
}
