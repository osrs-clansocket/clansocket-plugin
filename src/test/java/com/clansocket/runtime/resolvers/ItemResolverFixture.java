/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.resolvers;

import java.util.function.IntFunction;

import com.clansocket.runtime.observers.GameObserverFixture;

import net.runelite.api.ItemComposition;

public final class ItemResolverFixture
{
	private ItemResolverFixture() {
	}

	public static ItemResolver naming(final IntFunction<String> names)
	{
		return new ItemResolver(itemId -> GameObserverFixture.standsIn(ItemComposition.class, (proxy, method,
		        arguments) -> "getName".equals(method.getName()) ? names.apply(itemId) : -1), itemId -> 1L);
	}
}
