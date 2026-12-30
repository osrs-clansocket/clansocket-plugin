/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.collections;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

public final class MeterCollection
{
	public static final int WINDOW_SECONDS = 60;
	private static final long UNINITIALIZED_SECOND = -1L;

	private final Object lock = new Object();
	private final int[] buckets = new int[WINDOW_SECONDS];
	private long lastSecond = UNINITIALIZED_SECOND;
	private long lastEventAtMs;

	public void bump()
	{
		synchronized (lock)
		{
			final long now = nowSeconds();
			advance(now);
			buckets[(int) (now % WINDOW_SECONDS)]++;
			lastEventAtMs = System.currentTimeMillis();
		}
	}

	public long lastEventAt()
	{
		synchronized (lock)
		{
			return lastEventAtMs;
		}
	}

	public void setLastEventAt(final long ms)
	{
		synchronized (lock)
		{
			lastEventAtMs = ms;
		}
	}

	public void fillSnapshot(final int[] out)
	{
		synchronized (lock)
		{
			final long now = nowSeconds();
			advance(now);
			final int oldest = (int) ((now + 1) % WINDOW_SECONDS);
			for (int i = 0; i < WINDOW_SECONDS; i++)
			{
				out[i] = buckets[(oldest + i) % WINDOW_SECONDS];
			}
		}
	}

	private void advance(final long now)
	{
		if (lastSecond == UNINITIALIZED_SECOND)
		{
			lastSecond = now;
			return;
		}
		if (now <= lastSecond)
		{
			return;
		}
		if (now - lastSecond >= WINDOW_SECONDS)
		{
			Arrays.fill(buckets, 0);
		} else
		{
			for (long s = lastSecond + 1L; s <= now; s++)
			{
				buckets[(int) (s % WINDOW_SECONDS)] = 0;
			}
		}
		lastSecond = now;
	}

	private static long nowSeconds()
	{
		return TimeUnit.MILLISECONDS.toSeconds(System.currentTimeMillis());
	}
}
