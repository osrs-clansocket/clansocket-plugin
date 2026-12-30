/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.builders;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.core.collections.IntegerCollection;
import com.clansocket.core.types.LogTypes;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.resolvers.ItemResolver;

public final class LogCaptureBuilder
{
	private LogCaptureBuilder() {
	}

	public static MessageTypes build(final IntegerCollection accumulator, final ItemResolver itemNames)
	{
		final List<LogTypes> items = sortedItems(accumulator, itemNames);
		return new MessageTypes("collection_log_snapshot", "hash",
		        Long.toHexString(FingerprintHashing.pairsLong(items, i -> i.itemId, i -> i.quantity)), "itemCount", items.size(),
		        "items", Collections.unmodifiableList(items));
	}

	private static List<LogTypes> sortedItems(final IntegerCollection accumulator, final ItemResolver itemNames)
	{
		final int[] ids = accumulator.keys();
		Arrays.sort(ids);
		final List<LogTypes> items = new ArrayList<>(ids.length);
		for (final int id : ids)
		{
			items.add(new LogTypes(id, accumulator.get(id), itemNames.resolve(id), itemNames.resolvePrice(id),
			        null));
		}
		return items;
	}
}
