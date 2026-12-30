/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

import java.util.Map;

import net.runelite.api.gameval.InventoryID;

public final class ContainerConstants
{
	public static final long MENU_CAUSE_MS = 1200L;

	public static final int BANK_TAB_COUNT = 9;

	public static final String LABEL_EQUIPMENT = "EQUIPMENT";
	public static final String LABEL_INVENTORY = "INVENTORY";
	public static final String LABEL_SEED_VAULT = "SEED_VAULT";

	public static final Map<Integer, String> LABEL_BY_CONTAINER_ID = Map.of(InventoryID.WORN, LABEL_EQUIPMENT, InventoryID.INV,
	        LABEL_INVENTORY, InventoryID.SEED_VAULT, LABEL_SEED_VAULT);

	public static final int[] INITIAL_SNAPSHOT_IDS = {InventoryID.WORN, InventoryID.INV, InventoryID.SEED_VAULT};

	private ContainerConstants() {
	}
}
