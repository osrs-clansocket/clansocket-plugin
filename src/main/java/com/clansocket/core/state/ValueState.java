/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.state;

import java.util.Objects;

public final class ValueState<T>
{
	private T last;
	private boolean initialized;

	public ValueState() {
	}

	public ValueState(final T initial) {
		this.last = initial;
		this.initialized = true;
	}

	public boolean update(final T next)
	{
		if (initialized && Objects.equals(last, next))
		{
			return false;
		}
		last = next;
		initialized = true;
		return true;
	}

	public void preset(final T value)
	{
		last = value;
		initialized = true;
	}

	public void reset()
	{
		last = null;
		initialized = false;
	}

	public T current()
	{
		return last;
	}
}
