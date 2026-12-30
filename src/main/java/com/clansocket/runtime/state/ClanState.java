/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import javax.inject.Singleton;

import com.clansocket.runtime.emitters.StateEmitter;

import lombok.Value;

@Singleton
public class ClanState
{
	@Value
	public static class Standing
	{
		boolean known;
		String name;
		boolean lasting;

		public boolean isWithout()
		{
			return known && name == null;
		}
	}

	private static final Standing UNKNOWN = new Standing(false, null, false);

	private final StateEmitter changes = new StateEmitter();
	private volatile Standing told = UNKNOWN;

	public boolean tell(final String name, final boolean isLasting)
	{
		final Standing before = told;
		told = new Standing(true, name, isLasting);
		changes.fire();
		return before.isKnown() && name != null && !name.equals(before.getName());
	}

	public void forget()
	{
		told = UNKNOWN;
	}

	public Standing told()
	{
		return told;
	}

	public void addListener(final Runnable listener)
	{
		changes.addListener(listener);
	}
}
