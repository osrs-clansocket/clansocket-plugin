/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.state;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CompletionStateTest
{
	private static final String KEY = "quest";

	private final CompletionState<String> state = new CompletionState<>();

	@Test
	public void aFirstReadingIsNoCompletionAndALaterChangeIsOne()
	{
		assertFalse(state.hasReading());
		assertFalse(state.completes("finished before", true));
		assertFalse(state.completes(KEY, false));
		assertTrue(state.hasReading());
		assertTrue(state.completes(KEY, true));
		assertFalse(state.completes(KEY, true));
		assertTrue(state.isComplete(KEY));
		assertFalse(state.isComplete("never read"));
	}

	@Test
	public void aStateDueAgainKeepsTheReadingAndAClearedOneForgetsIt()
	{
		state.arm();
		state.completes(KEY, false);
		state.disarm();
		assertTrue(state.completes(KEY, true));
		state.completes(KEY, false);
		state.arm();
		state.clear();
		assertFalse(state.isArmed());
		assertFalse(state.hasReading());
		assertFalse(state.completes(KEY, true));
	}
}
