/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.Test;

import net.runelite.api.MenuAction;

public class ClueObserverTest
{
	private static final int EASY = 2677;
	private static final int CHALLENGE = 2842;
	private static final int UNKNOWN_TIER = 2843;
	private static final int BOOK = 757;
	private static final int UNNAMED = 758;

	private static void chooses(final GameObserverFixture plugin, final String option, final int item)
	{
		plugin.posts(GameObserverFixture.clicked(MenuAction.CC_OP, option, "", item));
	}

	@Test
	public void aScrollThatIsReadLeavesWithItsTierAndNothingElseDoes()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.names(EASY, "Clue scroll (easy)");
			plugin.names(CHALLENGE, "Challenge scroll (hard)");
			plugin.names(UNKNOWN_TIER, "Clue scroll (planted)");
			plugin.names(BOOK, "Planted book");
			plugin.observes(ClueObserver.class);
			chooses(plugin, "Drop", EASY);
			for (final int item : List.of(EASY, CHALLENGE, UNKNOWN_TIER, BOOK, UNNAMED, 0))
			{
				chooses(plugin, "Read", item);
			}
			assertEquals(List.of("EASY " + EASY, "HARD " + CHALLENGE), plugin.sent("clue_opened").stream()
			        .map(clue -> clue.get("tier") + " " + clue.get("itemId")).collect(Collectors.toList()));
		}
	}
}
