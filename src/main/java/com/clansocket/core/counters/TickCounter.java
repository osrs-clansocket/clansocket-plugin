/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.counters;

public final class TickCounter
{
	private final int threshold;
	private int ticks;

	public TickCounter(final int threshold) {
		this.threshold = threshold;
	}

	public boolean tickAndReady()
	{
		ticks++;
		return ticks >= threshold;
	}

	public void reset()
	{
		ticks = 0;
	}

	public void skipToReady()
	{
		ticks = threshold - 1;
	}
}
