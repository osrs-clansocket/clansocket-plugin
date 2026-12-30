/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.state;

import java.util.HashMap;
import java.util.Map;

public final class CompletionState<K> extends TriggerState
{
	private final Map<K, Boolean> last = new HashMap<>();

	public boolean hasReading()
	{
		return !last.isEmpty();
	}

	public boolean isComplete(final K key)
	{
		return last.getOrDefault(key, false);
	}

	public boolean completes(final K key, final boolean isCompleteNow)
	{
		final Boolean before = last.put(key, isCompleteNow);
		return isCompleteNow && Boolean.FALSE.equals(before);
	}

	@Override
	public void clear()
	{
		last.clear();
		disarm();
	}
}
