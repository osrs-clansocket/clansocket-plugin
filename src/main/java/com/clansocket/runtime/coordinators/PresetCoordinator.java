/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.coordinators;

import java.io.IOException;
import java.util.OptionalInt;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.client.config.ConfigManager;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.parsers.IntegerParser;

import lombok.extern.slf4j.Slf4j;
import com.clansocket.runtime.writers.PresetWriter;
import com.clansocket.core.converters.PresetConverter;
import com.clansocket.runtime.readers.PresetReader;
import com.clansocket.core.constants.PresetConstants;
import com.clansocket.core.types.PresetTypes;
import com.clansocket.runtime.storage.PresetStorage;

@Singleton
@Slf4j
public final class PresetCoordinator
{
	@Inject
	private SocketConfig config;
	@Inject
	private ConfigManager configManager;
	@Inject
	private PresetStorage store;
	@Inject
	private PresetWriter applier;
	@Inject
	private PresetConverter codec;

	public boolean useSlot(final int slot)
	{
		if (slotExists(slot))
		{
			try
			{
				applySlot(slot);
			} catch (final IOException | IllegalArgumentException ex)
			{
				log.warn("ClanSocket preset: load slot {} failed: {}", slot, ex.getMessage());
				return false;
			}
		} else if (!saveToSlot(slot))
		{
			return false;
		}
		setActiveSlot(slot);
		return true;
	}

	public void applySlot(final int slot) throws IOException
	{
		store.read(slot).ifPresent(s -> applier.apply(s, PresetWriter.Source.LOCAL));
	}

	public OptionalInt saveCurrent()
	{
		if (config.mode() == SocketConfig.ConfigMode.CLAN)
		{
			log.info(PresetConstants.LOG_SAVE_BLOCKED_CLAN_MODE);
			return OptionalInt.empty();
		}
		final int active = getActiveSlot();
		if (active >= 1 && active <= PresetConstants.MAX_SLOTS)
		{
			return saveToSlot(active) ? OptionalInt.of(active) : OptionalInt.empty();
		}
		return persistAsNewPreset(PresetReader.snapshot(configManager));
	}

	public boolean saveToSlot(final int slot)
	{
		if (config.mode() == SocketConfig.ConfigMode.CLAN)
		{
			log.info(PresetConstants.LOG_SAVE_BLOCKED_CLAN_MODE);
			return false;
		}
		try
		{
			store.write(slot, PresetReader.snapshot(configManager));
			return true;
		} catch (final IOException ex)
		{
			log.warn(PresetConstants.LOG_HANDLER_FAILED, ex);
			return false;
		}
	}

	public boolean delete(final int slot)
	{
		if (!store.existsForSlot(slot))
		{
			log.info(PresetConstants.LOG_DELETE_EMPTY);
			return false;
		}
		return store.delete(slot);
	}

	public boolean slotExists(final int slot)
	{
		return store.existsForSlot(slot);
	}

	public int getActiveSlot()
	{
		return IntegerParser.parseIntOr(configManager.getConfiguration(SocketConstants.CONFIG_GROUP,
		        PresetConstants.PRESETS_ACTIVE_SLOT_KEY), -1);
	}

	public void setActiveSlot(final int slot)
	{
		configManager.setConfiguration(SocketConstants.CONFIG_GROUP,
		        PresetConstants.PRESETS_ACTIVE_SLOT_KEY, Integer.toString(slot));
	}

	private OptionalInt persistAsNewPreset(final PresetTypes schema)
	{
		try
		{
			final OptionalInt match = store.findMatchingSlot(codec.canonicalHash(schema));
			if (match.isPresent())
			{
				return match;
			}
			final OptionalInt next = store.findNextEmptySlot();
			if (next.isEmpty())
			{
				log.info(PresetConstants.LOG_SLOTS_FULL);
				return OptionalInt.empty();
			}
			store.write(next.getAsInt(), schema);
			return next;
		} catch (final IOException ex)
		{
			log.warn(PresetConstants.LOG_HANDLER_FAILED, ex);
			return OptionalInt.empty();
		}
	}
}
