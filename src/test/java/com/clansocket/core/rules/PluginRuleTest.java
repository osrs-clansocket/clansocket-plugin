/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.rules;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

import javax.imageio.ImageIO;

import org.junit.Test;

import net.runelite.client.plugins.PluginDescriptor;

import com.clansocket.ClanSocketPlugin;
import com.clansocket.core.constants.SocketConstants;

public class PluginRuleTest
{
	private static final Path MANIFEST = Paths.get("runelite-plugin.properties");
	private static final int ICON_WIDTH = 48;
	private static final int ICON_HEIGHT = 72;

	private static Properties manifest() throws IOException
	{
		final Properties held = new Properties();
		try (Reader reader = Files.newBufferedReader(MANIFEST, StandardCharsets.UTF_8))
		{
			held.load(reader);
		}
		return held;
	}

	@Test
	public void theManifestHoldsEachFieldTheHubReads() throws IOException
	{
		final Properties held = manifest();
		for (final String field : new String[] {"displayName", "author", "support", "description", "tags", "plugins"})
		{
			assertFalse(field, held.getProperty(field, "").trim().isEmpty());
		}
		assertEquals("standard", held.getProperty("build"));
	}

	@Test
	public void theManifestNamesThisPluginAsItsCodeDoes() throws IOException
	{
		final Properties held = manifest();
		final PluginDescriptor described = ClanSocketPlugin.class.getAnnotation(PluginDescriptor.class);
		assertEquals(ClanSocketPlugin.class.getName(), held.getProperty("plugins"));
		assertEquals(described.name(), held.getProperty("displayName"));
		assertEquals("the name of its row in the hub", "clansocket", described.internalName());
		assertEquals("the folder of the releases before", "clansocket", described.legacyDataDirectory());
		assertArrayEquals(described.tags(), held.getProperty("tags").split(","));
		assertEquals(SocketConstants.PLUGIN_VERSION, held.getProperty("version"));
	}

	@Test
	public void theIconFitsTheHub() throws IOException
	{
		final BufferedImage icon = ImageIO.read(Paths.get("icon.png").toFile());
		assertTrue("width " + icon.getWidth(), icon.getWidth() <= ICON_WIDTH);
		assertTrue("height " + icon.getHeight(), icon.getHeight() <= ICON_HEIGHT);
	}

	@Test
	public void theRepositoryHoldsItsLicenceAndItsReadme() throws IOException
	{
		assertTrue(Files.readString(Paths.get("LICENSE")).contains("BSD 2-Clause"));
		assertFalse(Files.readString(Paths.get("README.md")).trim().isEmpty());
	}
}
