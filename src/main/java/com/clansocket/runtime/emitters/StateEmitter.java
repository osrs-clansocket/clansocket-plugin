/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.emitters;

import java.util.ArrayList;
import java.util.List;

public final class StateEmitter
{
	private final Object lock = new Object();
	private final List<Runnable> listeners = new ArrayList<>();

	public void addListener(final Runnable listener)
	{
		synchronized (lock)
		{
			listeners.add(listener);
		}
	}

	public void fire()
	{
		final List<Runnable> snapshot;
		synchronized (lock)
		{
			snapshot = new ArrayList<>(listeners);
		}
		for (final Runnable l : snapshot)
		{
			l.run();
		}
	}
}
