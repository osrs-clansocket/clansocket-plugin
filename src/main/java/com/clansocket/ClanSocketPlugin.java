/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket;

import java.io.IOException;

import javax.inject.Inject;

import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

import com.clansocket.presentation.emitters.ChatEmitter;
import com.clansocket.runtime.listeners.SettingListener;
import com.clansocket.runtime.lifecycle.PanelLifecycle;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.registries.ConnectionRegistry;
import com.google.inject.Provides;

import lombok.extern.slf4j.Slf4j;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.core.constants.PresetConstants;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.resolvers.ServerResolver;
import com.clansocket.runtime.registries.GameRegistry;
import com.clansocket.runtime.storage.PresetStorage;

@Slf4j
@PluginDescriptor(name = "ClanSocket", description = "Streams your realtime gameplay to services you or your clan approve. No clan needed.", tags = {
        "clan", "telemetry", "tracker", "dashboard", "websocket",
        "chat"}, internalName = PresetConstants.CLANSOCKET_DIR_NAME, legacyDataDirectory = PresetConstants.CLANSOCKET_DIR_NAME)
public class ClanSocketPlugin extends Plugin
{
	@Inject
	private SocketConfig config;
	@Inject
	private SocketAdapter socket;
	@Inject
	private GameRegistry trackers;
	@Inject
	private ChatEmitter chatEmitter;
	@Inject
	private EventBus eventBus;
	@Inject
	private ClientThread clientThread;
	@Inject
	private PanelLifecycle panelLifecycle;
	@Inject
	private SettingListener configEventBridge;
	@Inject
	private ConnectionRegistry listeners;
	@Inject
	private PresetStorage presets;

	@Override
	protected void startUp()
	{
		log.info("ClanSocket started");
		trackers.getAll().forEach(eventBus::register);
		eventBus.register(configEventBridge);
		listeners.setOnOpenListener(() ->
		{
			socket.send(new MessageTypes("hello", "protocolVersion", SocketConstants.PROTOCOL_VERSION, "token", null));
			clientThread.invokeLater(trackers::broadcastResetForReconnect);
		});
		listeners.setOnReidentifyListener(() -> clientThread.invokeLater(trackers::broadcastResetForReconnect));
		openPresets();
		panelLifecycle.install();
		chatEmitter.pluginEnabled();
		final String url = ServerResolver.serverWsUrl(config.serverWsUrl());
		log.info("ClanSocket WS connects to '{}' once a player is in the game", url);
		socket.aimAt(url);
	}

	private void openPresets()
	{
		try
		{
			presets.open(getPluginDirectory());
		} catch (final IOException ex)
		{
			log.warn(PresetConstants.LOG_NO_FOLDER, ex);
		}
	}

	@Override
	protected void shutDown()
	{
		chatEmitter.pluginDisabled();
		trackers.getAll().forEach(eventBus::unregister);
		eventBus.unregister(configEventBridge);
		socket.disconnect();
		listeners.setOnOpenListener(null);
		panelLifecycle.shutdown();
		log.info("ClanSocket stopped");
	}

	@Subscribe
	public void onGameStateChanged(final GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			socket.kickReconnect();
		}
	}

	@Provides
	SocketConfig provideConfig(final ConfigManager mgr)
	{
		return mgr.getConfig(SocketConfig.class);
	}
}
