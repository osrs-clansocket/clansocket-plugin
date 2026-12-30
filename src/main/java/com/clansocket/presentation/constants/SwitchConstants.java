/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.constants;

import java.util.Set;

import com.clansocket.core.registries.SwitchRegistry;

public final class SwitchConstants
{
	public static final Set<SwitchRegistry> COMPACT = Set.of(SwitchRegistry.SKILLS_SNAPSHOT, SwitchRegistry.LEVEL_UPS,
	        SwitchRegistry.DEATH, SwitchRegistry.BANK, SwitchRegistry.PET_DROPS, SwitchRegistry.QUESTS, SwitchRegistry.DIARIES,
	        SwitchRegistry.CLUES, SwitchRegistry.COLLECTION_LOG, SwitchRegistry.COMBAT_ACHIEVEMENTS, SwitchRegistry.FARMING);

	public static final Set<SwitchRegistry> HIDDEN = Set.of(SwitchRegistry.SKILLS_SNAPSHOT);

	private SwitchConstants() {
	}
}
