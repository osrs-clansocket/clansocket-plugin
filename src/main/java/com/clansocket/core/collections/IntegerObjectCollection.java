/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.collections;

import java.util.ArrayList;
import java.util.List;

import com.clansocket.core.collections.IntegerCollection;

public final class IntegerObjectCollection<V>
{
	private static final int UNSET = -1;

	private final IntegerCollection keyToSlot;
	private final List<V> values;

	public IntegerObjectCollection() {
		this(IntegerCollection.DEFAULT_CAPACITY);
	}

	public IntegerObjectCollection(final int initialCapacity) {
		this.keyToSlot = new IntegerCollection(initialCapacity, UNSET);
		this.values = new ArrayList<>(Math.max(initialCapacity, 1));
	}

	public V get(final int key)
	{
		final int slot = keyToSlot.get(key);
		return slot == UNSET ? null : values.get(slot);
	}

	public void put(final int key, final V value)
	{
		final int slot = keyToSlot.get(key);
		if (slot == UNSET)
		{
			keyToSlot.put(key, values.size());
			values.add(value);
			return;
		}
		values.set(slot, value);
	}

	public void clear()
	{
		keyToSlot.clear();
		values.clear();
	}
}
