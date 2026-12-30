/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.state.ValueState;

public abstract class CaptureLatchObserver<T> extends LoginBaseObserver
{
	protected final ValueState<T> latch = new ValueState<>();

	@Override
	protected void onLoginScreen()
	{
		latch.reset();
	}

	@Override
	protected void emitFreshSnapshot()
	{
		latch.reset();
	}
}
