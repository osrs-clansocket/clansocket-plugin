/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.storage;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneScapeProfile;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.state.ConsumerState;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public final class ConsumerStorage
{
	private static final String KEY = "services";

	private final ConfigManager settings;
	private final Gson gson;
	private final ConsumerState consumers;

	@Inject
	public ConsumerStorage(final ConfigManager settings, final Gson gson, final ConsumerState consumers) {
		this.settings = settings;
		this.gson = gson;
		this.consumers = consumers;
	}

	public void follow()
	{
		consumers.addAccountListener(this::load);
		consumers.addListener(this::save);
	}

	private synchronized void load()
	{
		save();
		profilesOf(consumers.account()).stream()
		        .map(profile -> settings.getConfiguration(SocketConstants.CONFIG_GROUP, profile, KEY))
		        .filter(Objects::nonNull).findFirst().ifPresent(saved -> consumers.hold(read(saved)));
	}

	private synchronized void save()
	{
		consumers.unsaved().forEach(this::write);
	}

	private void write(final String account, final List<ConsumerState.Service> services)
	{
		final List<String> profiles = profilesOf(account);
		final String list = gson.toJson(services);
		if (profiles.isEmpty())
		{
			settings.setRSProfileConfiguration(SocketConstants.CONFIG_GROUP, KEY, list);
		}
		profiles.forEach(profile -> settings.setConfiguration(SocketConstants.CONFIG_GROUP, profile, KEY, list));
	}

	private List<String> profilesOf(final String account)
	{
		return settings.getRSProfiles().stream()
		        .filter(profile -> Long.toUnsignedString(profile.getAccountHash()).equals(account))
		        .map(RuneScapeProfile::getKey).collect(Collectors.toList());
	}

	private List<ConsumerState.Service> read(final String saved)
	{
		try
		{
			final ConsumerState.Service[] found = gson.fromJson(saved, ConsumerState.Service[].class);
			return found == null
			        ? List.of()
			        : Arrays.stream(found)
			                .filter(service -> service != null && service.getGrantId() != null && service.getName() != null)
			                .collect(Collectors.toList());
		} catch (final JsonParseException e)
		{
			log.warn("ClanSocket services: the saved list is unreadable and counts as empty: {}", e.getMessage());
			return List.of();
		}
	}
}
