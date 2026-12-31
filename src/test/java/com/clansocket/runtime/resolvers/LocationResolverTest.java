/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.resolvers;

import static org.junit.Assert.assertEquals;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import org.junit.Test;

import com.clansocket.core.constants.LocationConstants;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

public class LocationResolverTest
{
	@Test
	public void eachRegionOfTheDeclarationNamesOneArea() throws Exception
	{
		final Map<String, List<List<Integer>>> data;
		try (InputStream stream = LocationResolver.class.getResourceAsStream(LocationConstants.LOCATIONS_RESOURCE))
		{
			data = new Gson().fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8),
			        new TypeToken<Map<String, List<List<Integer>>>>()
			        {
			        }.getType());
		}
		final Map<String, TreeSet<String>> named = new TreeMap<>();
		data.forEach((area, regions) -> regions.forEach(
		        region -> named.computeIfAbsent(region.toString(), key -> new TreeSet<>()).add(area)));
		named.values().removeIf(areas -> areas.size() < 2);
		assertEquals(Map.of(), named);
	}
}
