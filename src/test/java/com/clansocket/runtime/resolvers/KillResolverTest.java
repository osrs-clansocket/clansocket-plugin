/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.resolvers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.google.gson.Gson;

public class KillResolverTest
{
	private static Integer kills(final String json)
	{
		return KillResolver.parseKills(new Gson(), json);
	}

	@Test
	public void aCountOfTheLootTrackerIsTaken()
	{
		assertEquals(Integer.valueOf(418), kills("{\"type\":\"NPC\",\"name\":\"Zulrah\",\"kills\":418,\"drops\":[]}"));
	}

	@Test
	public void aRecordWithNoCountStartsAtZero()
	{
		assertEquals(Integer.valueOf(0), kills("{\"type\":\"NPC\",\"name\":\"Zulrah\"}"));
		assertEquals(Integer.valueOf(0), kills(""));
	}

	@Test
	public void aRecordThatCannotBeReadGivesNoCount()
	{
		assertNull(kills("{\"kills\":"));
		assertNull(kills("[1,2]"));
		assertNull(kills("{\"kills\":\"many\"}"));
	}

	@Test
	public void aCountOfAnotherShapeGivesNoCount()
	{
		assertNull(kills("{\"kills\":{\"total\":3}}"));
		assertNull(kills("{\"kills\":[3,4]}"));
		assertNull(kills("{\"kills\":null}"));
		assertNull(kills("418"));
	}
}
