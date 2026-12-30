/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import net.runelite.api.MenuAction;

public final class MenuConstants
{
	public static final Set<MenuAction> TRACKED_ACTIONS = EnumSet.of(MenuAction.GAME_OBJECT_FIRST_OPTION,
	        MenuAction.GAME_OBJECT_SECOND_OPTION, MenuAction.GAME_OBJECT_THIRD_OPTION,
	        MenuAction.GAME_OBJECT_FOURTH_OPTION, MenuAction.GAME_OBJECT_FIFTH_OPTION, MenuAction.NPC_FIRST_OPTION,
	        MenuAction.NPC_SECOND_OPTION, MenuAction.NPC_THIRD_OPTION, MenuAction.NPC_FOURTH_OPTION,
	        MenuAction.NPC_FIFTH_OPTION);

	public static final Map<String, String> KIND_BY_PREFIX = Map.of("NPC_", "NPC", "GAME_OBJECT_", "GAME_OBJECT");
	public static final String KIND_ITEM = "ITEM";
	public static final String KIND_EMOTE = "EMOTE";

	public static final String PLAYER_ACTION = "PLAYER";
	public static final Set<String> WORLD_ACTIONS = Set.of("NPC", "GAME_OBJECT", "GROUND_ITEM");

	private MenuConstants() {
	}
}
