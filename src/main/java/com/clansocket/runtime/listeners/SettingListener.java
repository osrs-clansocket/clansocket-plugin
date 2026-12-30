/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.listeners;

import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.ScheduledExecutorService;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.RuneScapeProfileChanged;

import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.resolvers.ServerResolver;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.registries.GameRegistry;
import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.writers.PresetWriter;
import com.clansocket.core.rules.PresetRule;
import com.clansocket.runtime.state.ClanState;
import com.clansocket.runtime.state.MeterState;
import com.clansocket.runtime.storage.ConsumerStorage;
import com.clansocket.runtime.coordinators.ConsentSwitchCoordinator;

import lombok.extern.slf4j.Slf4j;

@Singleton
@Slf4j
public class SettingListener
{
	@Inject
	private SocketConfig config;
	@Inject
	private SocketAdapter socket;
	@Inject
	private ConfigManager configManager;
	@Inject
	private MeterState panelStats;
	@Inject
	private ConsentSwitchCoordinator consentRouter;
	@Inject
	private PresetWriter presetApplier;
	@Inject
	private ScheduledExecutorService executor;
	@Inject
	private ClientThread clientThread;
	@Inject
	private GameRegistry trackers;

	@Inject
	void follows(final ClanState clan, final ConsumerStorage consumers)
	{
		consumers.follow();
		clan.addListener(() ->
		{
			if (config.mode() == SocketConfig.ConfigMode.CLAN)
			{
				consentRouter.followClan();
			}
		});
	}

	@Subscribe
	public void onRuneScapeProfileChanged(final RuneScapeProfileChanged event)
	{
		executor.execute(panelStats::loadCounts);
	}

	@Subscribe
	public void onConfigChanged(final ConfigChanged event)
	{
		if (!SocketConstants.CONFIG_GROUP.equals(event.getGroup()))
		{
			return;
		}
		if (presetApplier.isImporting())
		{
			return;
		}
		if (consentRouter.isWriting(event.getKey()))
		{
			sendPresentState(event.getKey());
			return;
		}
		dispatchAfterGate(event.getKey(), event.getNewValue());
	}

	private void dispatchAfterGate(final String key, final String newValue)
	{
		if (SocketConstants.CONFIG_KEY_MODE.equals(key))
		{
			handleModeChange(newValue);
			return;
		}
		if (SocketConstants.CONFIG_KEY_SERVER_WS_URL.equals(key))
		{
			handleWsUrlChange();
			return;
		}
		if (revertedAsClanLocked(key, newValue) || consentRouter.holds(key, newValue))
		{
			return;
		}
		sendPresentState(key);
	}

	private void sendPresentState(final String key)
	{
		SwitchRegistry.byConfigKey(key).filter(gate -> gate.isEnabled(config))
		        .ifPresent(gate -> clientThread.invokeLater(() -> trackers.broadcastSwitchedOn(gate)));
	}

	private boolean revertedAsClanLocked(final String key, final String newValue)
	{
		if (config.mode() != SocketConfig.ConfigMode.CLAN || PresetRule.isDenylisted(key))
		{
			return false;
		}
		final Optional<String> canonical = presetApplier.lastClanValue(key);
		if (canonical.isEmpty() || canonical.get().equals(newValue) || PresetRule.isAsked(key, canonical.get()))
		{
			return false;
		}
		log.info("ClanSocket clan mode: reverting user edit on {}", key);
		configManager.setConfiguration(SocketConstants.CONFIG_GROUP, key, canonical.get());
		return true;
	}

	private void handleModeChange(final String newValue)
	{
		if (SocketConstants.CONFIG_MODE_CLAN.equals(newValue))
		{
			consentRouter.promptClanModeSwitch(this::requestClanConfig);
		}
	}

	private void requestClanConfig()
	{
		socket.send(Collections.singletonMap(SocketConstants.WS_FIELD_TYPE,
		        SocketConstants.WS_TYPE_CLAN_CONFIG_REQUEST));
	}

	@Subscribe
	public void onApplied(final PresetWriter.Applied event)
	{
		if (event.changed(SocketConstants.CONFIG_KEY_SERVER_WS_URL))
		{
			handleWsUrlChange();
		}
		event.getChangedKeys().forEach(this::sendPresentState);
		event.getAskedKeys().forEach(consentRouter::ask);
	}

	private void handleWsUrlChange()
	{
		final String next = ServerResolver.serverWsUrl(config.serverWsUrl());
		log.info("ClanSocket WS endpoint changed → {}, reconnecting", next);
		socket.disconnect();
		socket.aimAt(next);
	}
}
