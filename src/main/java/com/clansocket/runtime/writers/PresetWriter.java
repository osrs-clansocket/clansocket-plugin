/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.writers;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;

import com.clansocket.core.constants.SocketConstants;
import com.google.gson.JsonElement;

import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import com.clansocket.core.rules.PresetRule;
import com.clansocket.runtime.readers.PresetReader;
import com.clansocket.core.constants.PresetConstants;
import com.clansocket.core.types.PresetTypes;

@Singleton
@Slf4j
public final class PresetWriter
{
	public enum Source
	{
		LOCAL, CLAN
	}

	@Value
	public static class Applied
	{
		Set<String> changedKeys;
		Set<String> askedKeys;

		public boolean changed(final String key)
		{
			return changedKeys.contains(key);
		}
	}

	private final ConfigManager configManager;
	private final EventBus eventBus;
	private final AtomicBoolean importing = new AtomicBoolean(false);
	private volatile Map<String, JsonElement> lastAppliedClanValues = Map.of();

	@Inject
	public PresetWriter(final ConfigManager configManager, final EventBus eventBus) {
		this.configManager = configManager;
		this.eventBus = eventBus;
	}

	public boolean isImporting()
	{
		return importing.get();
	}

	public Optional<String> lastClanValue(final String key)
	{
		final JsonElement el = lastAppliedClanValues.get(key);
		return el == null ? Optional.empty() : Optional.of(el.getAsString());
	}

	public void seedClanCanonicalFromCurrent()
	{
		this.lastAppliedClanValues = new HashMap<>(PresetReader.snapshot(configManager).getValues());
	}

	public void apply(final PresetTypes schema, final Source source)
	{
		final Set<String> changed = new HashSet<>();
		final Set<String> asked = new HashSet<>();
		importing.set(true);
		try
		{
			for (final Map.Entry<String, JsonElement> e : schema.getValues().entrySet())
			{
				final String value = e.getValue().getAsString();
				if (source == Source.CLAN && turnsOn(e.getKey(), value))
				{
					if (!lastClanValue(e.getKey()).equals(Optional.of(value)))
					{
						asked.add(e.getKey());
					}
					continue;
				}
				applyOne(e.getKey(), value, changed);
			}
		} finally
		{
			importing.set(false);
		}
		if (source == Source.CLAN)
		{
			this.lastAppliedClanValues = new HashMap<>(schema.getValues());
		}
		eventBus.post(new Applied(changed, asked));
	}

	private boolean turnsOn(final String key, final String newValue)
	{
		return PresetRule.isAsked(key, newValue)
		        && !newValue.equals(configManager.getConfiguration(SocketConstants.CONFIG_GROUP, key));
	}

	private void applyOne(final String key, final String newValue, final Set<String> changed)
	{
		if (PresetRule.isDenylisted(key))
		{
			log.debug("{} {}", PresetConstants.LOG_SKIPPED_DENYLISTED, key);
			return;
		}
		final String old = configManager.getConfiguration(SocketConstants.CONFIG_GROUP, key);
		if (newValue.equals(old))
		{
			return;
		}
		configManager.setConfiguration(SocketConstants.CONFIG_GROUP, key, newValue);
		changed.add(key);
	}
}
