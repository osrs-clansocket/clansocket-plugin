/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.OptionalInt;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.client.util.Filepath;

import lombok.extern.slf4j.Slf4j;
import com.clansocket.core.converters.PresetConverter;
import com.clansocket.core.constants.PresetConstants;
import com.clansocket.core.types.PresetTypes;

@Singleton
@Slf4j
public final class PresetStorage
{
	private final PresetConverter codec;
	private volatile Filepath folder;

	@Inject
	public PresetStorage(final PresetConverter codec) {
		this.codec = codec;
	}

	public void open(final Filepath directory) throws IOException
	{
		final Filepath presets = directory.joinSegment(PresetConstants.PRESETS_DIR_NAME);
		presets.createDirectories();
		folder = presets;
	}

	public boolean existsForSlot(final int slot)
	{
		return folder != null && slot >= 1 && slot <= PresetConstants.MAX_SLOTS && pathFor(slot).exists();
	}

	public Optional<PresetTypes> read(final int slot) throws IOException
	{
		if (!existsForSlot(slot))
		{
			return Optional.empty();
		}
		try (InputStream held = pathFor(slot).openInputStream())
		{
			return Optional.of(codec.decode(new String(held.readAllBytes(), StandardCharsets.UTF_8)));
		}
	}

	public void write(final int slot, final PresetTypes schema) throws IOException
	{
		if (folder == null)
		{
			throw new IOException(PresetConstants.LOG_NO_FOLDER);
		}
		folder.createDirectories();
		final Filepath kept = pathFor(slot);
		final Filepath made = folder.joinSegment(kept.getFileName() + ".part");
		made.write(codec.encode(schema));
		made.moveTo(kept, StandardCopyOption.REPLACE_EXISTING);
	}

	public boolean delete(final int slot)
	{
		if (!existsForSlot(slot))
		{
			return false;
		}
		try
		{
			pathFor(slot).delete();
			return true;
		} catch (final IOException ex)
		{
			log.warn("ClanSocket preset: slot {} stays: {}", slot, ex.getMessage());
			return false;
		}
	}

	public OptionalInt findMatchingSlot(final String targetHash)
	{
		for (int i = 1; i <= PresetConstants.MAX_SLOTS; i++)
		{
			if (!existsForSlot(i))
			{
				continue;
			}
			try
			{
				final Optional<PresetTypes> opt = read(i);
				if (opt.isPresent() && codec.canonicalHash(opt.get()).equals(targetHash))
				{
					return OptionalInt.of(i);
				}
			} catch (final IOException | IllegalArgumentException ex)
			{
				log.debug("ClanSocket preset: skipping corrupted slot {}: {}", i, ex.getMessage());
			}
		}
		return OptionalInt.empty();
	}

	public OptionalInt findNextEmptySlot()
	{
		for (int i = 1; i <= PresetConstants.MAX_SLOTS; i++)
		{
			if (!existsForSlot(i))
			{
				return OptionalInt.of(i);
			}
		}
		return OptionalInt.empty();
	}

	private Filepath pathFor(final int slot)
	{
		return folder.joinSegment(String.format(PresetConstants.FILENAME_PATTERN, slot));
	}
}
