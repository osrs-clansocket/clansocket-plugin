/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.resolvers;

import static org.junit.Assert.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

public class ItemResolverTest
{
	private static final int ITEM = 4151;
	private static final long PRICE = 1_500_000L;

	@Test
	public void aPriceThatFailedToReadTellsItsFaultAndIsReadAgain()
	{
		final AtomicInteger readings = new AtomicInteger();
		final ItemResolver items = new ItemResolver(null, itemId ->
		{
			if (readings.incrementAndGet() == 1)
			{
				throw new IllegalStateException("not ready");
			}
			return PRICE;
		});
		String fault = null;
		try
		{
			items.resolvePrice(ITEM);
		} catch (final IllegalStateException e)
		{
			fault = e.getMessage();
		}
		assertEquals("not ready", fault);
		assertEquals(PRICE, items.resolvePrice(ITEM));
		assertEquals(PRICE, items.resolvePrice(ITEM));
		assertEquals(2, readings.get());
	}

	@Test
	public void eachItemKeepsItsOwnPriceUntilAllAreForgotten()
	{
		final AtomicInteger readings = new AtomicInteger();
		final ItemResolver items = new ItemResolver(null, itemId ->
		{
			readings.incrementAndGet();
			return itemId * 10L;
		});
		for (int round = 0; round < 2; round++)
		{
			for (int item = 0; item < 100; item++)
			{
				assertEquals(item * 10L, items.resolvePrice(item));
			}
		}
		assertEquals(100, readings.get());
		items.clear();
		assertEquals(70L, items.resolvePrice(7));
		assertEquals(101, readings.get());
	}

	@Test
	public void aPriceOfNothingThatWasReadIsKept()
	{
		final AtomicInteger readings = new AtomicInteger();
		final ItemResolver items = new ItemResolver(null, itemId ->
		{
			readings.incrementAndGet();
			return 0L;
		});
		assertEquals(0L, items.resolvePrice(ITEM));
		assertEquals(0L, items.resolvePrice(ITEM));
		assertEquals(1, readings.get());
	}
}
