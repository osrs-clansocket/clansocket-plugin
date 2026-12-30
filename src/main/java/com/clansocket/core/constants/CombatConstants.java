/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

public final class CombatConstants
{
	public static final int INTERACT_DEDUP_PLAYER = -2;
	public static final int RESPAWN_STABLE_TICKS = 3;
	public static final int RESPAWN_TIMEOUT_TICKS = 30;
	public static final String INTERACT_KIND_NPC = "NPC";
	public static final String INTERACT_KIND_PLAYER = "PLAYER";
	public static final String INTERACT_KIND_UNKNOWN = "UNKNOWN";
	public static final String CAUSE_CATEGORY_PVP = "pvp";
	public static final String CAUSE_CATEGORY_PVM = "pvm";
	public static final String CAUSE_CATEGORY_INSTANCE = "instance";
	public static final String CAUSE_CATEGORY_ENVIRONMENT = "environment";

	public static final String STYLE_MELEE = "MELEE";
	public static final String STYLE_RANGED = "RANGED";
	public static final String STYLE_MAGIC = "MAGIC";
	public static final String STYLE_UNKNOWN = "UNKNOWN";
	public static final String STYLE_NAME_CASTING = "Casting";
	public static final String STYLE_NAME_DEFENSIVE_CASTING = "Defensive Casting";
	public static final String STYLE_NAME_RANGING = "Ranging";
	public static final String STYLE_NAME_LONGRANGE = "Longrange";
	public static final int STYLE_CAST_SLOT = 4;
	public static final int STYLE_NO_RESULT = -1;

	private CombatConstants() {
	}
}
