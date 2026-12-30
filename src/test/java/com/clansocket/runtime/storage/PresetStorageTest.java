/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.storage;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.OptionalInt;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import net.runelite.client.util.Filepath;

import com.clansocket.core.constants.PresetConstants;
import com.clansocket.core.converters.PresetConverter;
import com.clansocket.core.types.PresetTypes;
import com.google.gson.Gson;
import com.google.gson.JsonPrimitive;

public class PresetStorageTest
{
	@Rule
	public final TemporaryFolder home = new TemporaryFolder();
	private final PresetStorage presets = new PresetStorage(new PresetConverter(new Gson()));

	private static PresetTypes preset(final String value)
	{
		return new PresetTypes(PresetConstants.SCHEMA_VERSION, Map.of("streamStats", new JsonPrimitive(value)));
	}

	private Filepath folder(final String name)
	{
		return Filepath.Unchecked.getRooted(new File(home.getRoot(), name).toPath());
	}

	@Test
	public void aPresetComesBackWholeAndLeavesNoPartBehind() throws IOException
	{
		presets.open(folder("clansocket"));
		presets.write(2, preset("één"));
		presets.write(2, preset("twee ✓"));
		assertEquals(preset("twee ✓"), presets.read(2).orElseThrow());
		final File kept = new File(home.getRoot(), "clansocket/presets");
		assertArrayEquals(new String[] {"preset-2.json"}, kept.list());
		assertEquals(OptionalInt.of(1), presets.findNextEmptySlot());
	}

	@Test
	public void theFilesOfAnEarlierReleaseAreReadAfterTheirFolderMoved() throws IOException
	{
		final Path former = home.newFolder("former", "presets").toPath().resolve("preset-1.json");
		Files.writeString(former, "{\"version\":" + PresetConstants.SCHEMA_VERSION
		        + ",\"values\":{\"streamStats\":\"kept\"}}");
		folder("former").moveTo(folder("moved"));
		presets.open(folder("moved"));
		assertEquals(preset("kept"), presets.read(1).orElseThrow());
	}

	@Test
	public void aDeletedPresetIsGoneAndASecondDeletionSaysSo() throws IOException
	{
		presets.open(folder("clansocket"));
		presets.write(1, preset("one"));
		assertTrue(presets.delete(1));
		assertFalse(presets.existsForSlot(1));
		assertFalse(presets.delete(1));
	}

	@Test
	public void withoutItsFolderNothingIsHeld() throws IOException
	{
		assertFalse(presets.existsForSlot(1));
		assertFalse(presets.read(1).isPresent());
		assertFalse(presets.delete(1));
	}

	@Test(expected = IOException.class)
	public void aSaveWithoutItsFolderIsRefused() throws IOException
	{
		presets.write(1, preset("one"));
	}
}
