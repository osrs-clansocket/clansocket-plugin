/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.Test;

public class ConsentBaseStateTest
{
	private static final long AN_HOUR_MS = 3_600_000L;

	private final NameState state = new NameState();

	@Test
	public void answerToAReplacedRequestLeavesTheNewOne()
	{
		state.submit(request(1L, AN_HOUR_MS));
		state.submit(request(2L, AN_HOUR_MS));
		assertFalse(state.cancel(1L));
		assertEquals(2L, state.current().getRequestId());
	}

	@Test
	public void requestIsAnsweredOnce()
	{
		state.submit(request(1L, AN_HOUR_MS));
		assertTrue(state.cancel(1L));
		assertNull(state.current());
		assertFalse(state.cancel(1L));
	}

	@Test
	public void requestPastItsTimeIsNotHeld()
	{
		state.submit(request(1L, -1L));
		assertNull(state.current());
	}

	@Test
	public void timerOfAReplacedRequestLeavesTheNewOne() throws InterruptedException
	{
		state.submit(request(1L, 20L));
		state.submit(request(2L, AN_HOUR_MS));
		Thread.sleep(200L);
		assertEquals(2L, state.current().getRequestId());
	}

	@Test
	public void requestEndsByItsOwnTimer() throws InterruptedException
	{
		final CountDownLatch arrivedAndEnded = new CountDownLatch(2);
		state.addListener(arrivedAndEnded::countDown);
		state.submit(request(1L, 500L));
		assertTrue(arrivedAndEnded.await(10L, TimeUnit.SECONDS));
		assertNull(state.current());
	}

	private static NameState.Request request(final long id, final long msLeft)
	{
		return new NameState.Request(id, "Planted Site", "Planted Name", System.currentTimeMillis() + msLeft);
	}
}
