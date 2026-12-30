/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.parsers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

import com.clansocket.core.types.MessageTypes;

public class ClueParserTest
{
	private static void reads(final String line, final String tier, final int total, final int before)
	{
		final MessageTypes event = ClueParser.parse(line, null).orElseThrow(() -> new AssertionError(line));
		assertEquals(line, "clue_completed", event.type());
		assertEquals(line, tier, event.get("tier"));
		assertEquals(line, total, event.get("total"));
		assertEquals(line, before, event.get("cluesCompletedBefore"));
	}

	private static void ignores(final String line)
	{
		assertFalse(line, ClueParser.parse(line, null).isPresent());
	}

	@Test
	public void aCompletionLineGivesItsTierAndItsCount()
	{
		reads("You have completed 1 master Treasure Trail.", "MASTER", 1, 0);
		reads("You have completed 212 hard Treasure Trails.", "HARD", 212, 211);
	}

	@Test
	public void aCountWithACommaIsReadWhole()
	{
		reads("You have completed 1,204 beginner Treasure Trails.", "BEGINNER", 1204, 1203);
		reads("You have completed 1204 beginner Treasure Trails.", "BEGINNER", 1204, 1203);
	}

	@Test
	public void aLineThatNamesNoCompletionGivesNothing()
	{
		ignores(null);
		ignores("");
		ignores("You have completed your daily task.");
		ignores("You have completed hard Treasure Trails.");
		ignores("You have completed , hard Treasure Trails.");
		ignores("You have completed 12 golden Treasure Trails.");
		ignores("You have completed 12hard Treasure Trails.");
		ignores("You have completed 12 Treasure Trails.");
	}
}
