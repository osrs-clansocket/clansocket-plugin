/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.builders;

import java.util.ArrayList;
import java.util.List;

import com.clansocket.core.collections.IntegerCollection;
import com.clansocket.core.types.ItemDeltaTypes;
import com.clansocket.runtime.resolvers.ItemResolver;

public final class ItemDeltaBuilder
{
	private ItemDeltaBuilder() {
	}

	public static IntegerCollection rawIdQtyMap(final int[] ids, final int[] qtys)
	{
		final IntegerCollection out = new IntegerCollection();
		for (int i = 0; i < ids.length; i++)
		{
			out.put(ids[i], out.get(ids[i]) + qtys[i]);
		}
		return out;
	}

	public static List<ItemDeltaTypes> compute(final IntegerCollection prev, final IntegerCollection current, final ItemResolver itemNames)
	{
		final List<ItemDeltaTypes> changes = new ArrayList<>();
		for (final int id : current.keys())
		{
			final int diff = current.get(id) - prev.get(id);
			if (diff != 0)
			{
				changes.add(new ItemDeltaTypes(id, diff, itemNames.resolve(id), itemNames.resolvePrice(id)));
			}
		}
		for (final int id : prev.keys())
		{
			if (current.get(id) == 0)
			{
				changes.add(new ItemDeltaTypes(id, -prev.get(id), itemNames.resolve(id), itemNames.resolvePrice(id)));
			}
		}
		return changes;
	}
}
