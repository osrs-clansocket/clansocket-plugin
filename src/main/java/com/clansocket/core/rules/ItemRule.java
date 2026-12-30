/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.rules;

import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

public final class ItemRule
{
	private ItemRule() {
	}

	public static <T> long sumGp(final Iterable<T> items, final ToIntFunction<T> qty, final ToLongFunction<T> price)
	{
		long total = 0L;
		for (final T it : items)
		{
			total += qty.applyAsInt(it) * price.applyAsLong(it);
		}
		return total;
	}
}
