/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

import java.util.Map;
import java.util.Set;

import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

public final class SlayerConstants
{
	public static final int TASK_ID_BOSSES = 98;

	public static final Set<Integer> WATCHED_VARPS = Set.of(VarPlayerID.SLAYER_COUNT, VarPlayerID.SLAYER_TARGET,
	        VarPlayerID.SLAYER_AREA, VarPlayerID.SLAYER_COUNT_ORIGINAL);

	public static final Set<Integer> WATCHED_VARBITS = Set.of(VarbitID.SLAYER_MASTER, VarbitID.SLAYER_POINTS,
	        VarbitID.SLAYER_TASKS_COMPLETED, VarbitID.SLAYER_TARGET_BOSSID, VarbitID.SLAYER_WILDERNESS_TASKS_COMPLETED);

	public static final Map<Integer, String> MASTERS = Map.of(1, "Turael", 2, "Mazchna", 3, "Vannaka", 4, "Chaeldar", 5,
	        "Nieve", 6, "Duradel", 7, "Krystilia", 8, "Konar");

	private SlayerConstants() {
	}
}
