/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.readers;

import java.util.HashSet;
import java.util.Set;

import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InventoryID;
import com.clansocket.core.constants.PetConstants;

public final class PetContainerReader
{
	private PetContainerReader() {
	}

	public static Set<Integer> snapshot(final Client client)
	{
		final Set<Integer> pets = new HashSet<>();
		final ItemContainer inv = client.getItemContainer(InventoryID.INV);
		if (inv == null)
		{
			return pets;
		}
		for (final Item item : inv.getItems())
		{
			if (item != null && PetConstants.isPet(item.getId()))
			{
				pets.add(item.getId());
			}
		}
		return pets;
	}
}
