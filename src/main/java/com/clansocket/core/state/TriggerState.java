/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.state;

public abstract class TriggerState
{
	private boolean armed;

	public final boolean isArmed()
	{
		return armed;
	}

	public final void arm()
	{
		armed = true;
	}

	public final void disarm()
	{
		armed = false;
	}

	public abstract void clear();
}
