/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.batching;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

import com.clansocket.core.types.MessageTypes;

public class MessageLocationBatchingTest
{
	@Test
	public void locationOffDropsThePlaceOfAnotherStreamsEvent()
	{
		final MessageTypes loot = new MessageTypes("loot", "source", "Zulrah", "where", "planted place");
		final MessageTypes sent = MessageBatching.located(loot, false);
		assertFalse(sent.containsKey("where"));
		assertEquals("Zulrah", sent.get("source"));
		assertEquals("loot", sent.type());
	}

	@Test
	public void locationOffDropsTheCoordinatesOfADeathAndKeepsItsCause()
	{
		final MessageTypes death = new MessageTypes("death", "x", 3200, "y", 3200, "regionId", 12850, "area",
		        "Lumbridge", "respawnX", 3222, "respawnArea", "Lumbridge", "causeName", "Goblin", "world", 301);
		final MessageTypes sent = MessageBatching.located(death, false);
		for (final String place : new String[] {"x", "y", "regionId", "area", "respawnX", "respawnArea"})
		{
			assertFalse(place, sent.containsKey(place));
		}
		assertEquals("Goblin", sent.get("causeName"));
		assertEquals(301, sent.get("world"));
	}

	@Test
	public void locationOnKeepsThePlaceAndTheLocationStreamKeepsItsOwnFields()
	{
		final MessageTypes loot = new MessageTypes("loot", "where", "planted place");
		assertEquals("planted place", MessageBatching.located(loot, true).get("where"));
		final MessageTypes location = new MessageTypes("location", "x", 3200, "y", 3200);
		assertEquals(3200, MessageBatching.located(location, false).get("x"));
	}
}
