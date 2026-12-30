/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

import java.util.Set;

public final class ClueConstants
{
	public static final String CLUE_PREFIX = "You have completed ";
	public static final String CLUE_SUFFIX_PLURAL = " Treasure Trails.";
	public static final String CLUE_SUFFIX_SINGULAR = " Treasure Trail.";
	public static final int DECIMAL_BASE = 10;

	public static final String CLUE_ITEM_PREFIX_CLUE = "Clue scroll (";
	public static final String CLUE_ITEM_PREFIX_CHALLENGE = "Challenge scroll (";
	public static final String CLUE_ITEM_PREFIX_TREASURE = "Treasure scroll (";
	public static final String CLUE_MENU_READ = "Read";

	public static final Set<String> CLUE_TIERS = Set.of("beginner", "easy", "medium", "hard", "elite", "master");

	private ClueConstants() {
	}
}
