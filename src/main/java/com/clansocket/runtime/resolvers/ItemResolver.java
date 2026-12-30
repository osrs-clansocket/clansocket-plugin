/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.resolvers;

import java.util.function.IntFunction;
import java.util.function.IntToLongFunction;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.ItemComposition;
import net.runelite.client.game.ItemManager;

import com.clansocket.core.collections.IntegerObjectCollection;

@Singleton
public final class ItemResolver
{
	private final IntFunction<ItemComposition> compositions;
	private final IntToLongFunction priceReader;
	private final IntegerObjectCollection<String> nameCache = new IntegerObjectCollection<>();
	private final IntegerObjectCollection<Long> priceCache = new IntegerObjectCollection<>(16);

	@Inject
	public ItemResolver(final ItemManager itemManager) {
		this(itemManager::getItemComposition, itemManager::getItemPrice);
	}

	ItemResolver(final IntFunction<ItemComposition> compositions, final IntToLongFunction priceReader) {
		this.compositions = compositions;
		this.priceReader = priceReader;
	}

	public String resolve(final int itemId)
	{
		String name = nameCache.get(itemId);
		if (name != null)
		{
			return name;
		}
		name = compositions.apply(itemId).getName();
		if (name != null)
		{
			nameCache.put(itemId, name);
		}
		return name;
	}

	public long resolvePrice(final int itemId)
	{
		final Long cached = priceCache.get(itemId);
		if (cached != null)
		{
			return cached;
		}
		final long fetched = priceReader.applyAsLong(itemId);
		priceCache.put(itemId, fetched);
		return fetched;
	}

	public boolean isPlaceholder(final int itemId)
	{
		return compositions.apply(itemId).getPlaceholderTemplateId() != -1;
	}

	public void clear()
	{
		nameCache.clear();
		priceCache.clear();
	}
}
