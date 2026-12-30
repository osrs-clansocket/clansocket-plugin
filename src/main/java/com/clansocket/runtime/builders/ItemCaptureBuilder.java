/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.builders;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.runelite.api.ItemContainer;

import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.core.types.ItemTypes;
import com.clansocket.runtime.resolvers.ItemResolver;
import com.clansocket.core.types.ContainerTypes;

public final class ItemCaptureBuilder
{
	private ItemCaptureBuilder() {
	}

	public static List<ItemTypes> fromContainer(final ItemContainer ic, final ItemResolver itemNames, final int[] tabBoundaries)
	{
		final net.runelite.api.Item[] raw = ic.getItems();
		final List<ItemTypes> items = new ArrayList<>(raw.length);
		for (int slot = 0; slot < raw.length; slot++)
		{
			final net.runelite.api.Item it = raw[slot];
			final int id = it.getId();
			if (id <= 0 || it.getQuantity() <= 0 || itemNames.isPlaceholder(id))
			{
				continue;
			}
			final Integer tab = tabBoundaries == null ? null : Integer.valueOf(tabForSlot(slot, tabBoundaries));
			items.add(new ItemTypes(id, it.getQuantity(), itemNames.resolve(id), itemNames.resolvePrice(id), slot, tab));
		}
		return Collections.unmodifiableList(items);
	}

	public static int tabForSlot(final int slot, final int[] tabBoundaries)
	{
		for (int t = 0; t < tabBoundaries.length; t++)
		{
			if (slot < tabBoundaries[t])
			{
				return t + 1;
			}
		}
		return 0;
	}

	public static ContainerTypes rawSnapshot(final String label, final ItemContainer ic)
	{
		final net.runelite.api.Item[] raw = ic.getItems();
		final int[] ids = new int[raw.length];
		final int[] qtys = new int[raw.length];
		final int[] slots = new int[raw.length];
		int idx = 0;
		for (int slot = 0; slot < raw.length; slot++)
		{
			final net.runelite.api.Item it = raw[slot];
			if (it.getId() <= 0 || it.getQuantity() <= 0)
			{
				continue;
			}
			ids[idx] = it.getId();
			qtys[idx] = it.getQuantity();
			slots[idx] = slot;
			idx++;
		}
		return new ContainerTypes(label, Arrays.copyOf(ids, idx), Arrays.copyOf(qtys, idx), Arrays.copyOf(slots, idx));
	}

	public static List<ItemTypes> resolve(final ContainerTypes p, final ItemResolver itemNames)
	{
		final List<ItemTypes> items = new ArrayList<>(p.ids.length);
		for (int i = 0; i < p.ids.length; i++)
		{
			final int id = p.ids[i];
			items.add(new ItemTypes(id, p.qtys[i], itemNames.resolve(id), itemNames.resolvePrice(id), p.slots[i], null));
		}
		return Collections.unmodifiableList(items);
	}

	public static String hashByIdQty(final List<ItemTypes> items)
	{
		return Long.toHexString(FingerprintHashing.pairsLong(items, i -> i.id, i -> i.qty));
	}

	public static long rawHashLong(final String label, final int[] ids, final int[] qtys, final int[] slots)
	{
		return FingerprintHashing.rollingArrays(label.hashCode(), ids, qtys, slots);
	}
}
