/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.registries;

import javax.inject.Singleton;

import lombok.Setter;

@Singleton
public final class ConnectionRegistry
{
	@Setter
	private Runnable onOpenListener;
	@Setter
	private Runnable onReidentifyListener;

	public void fireOnOpen()
	{
		run(onOpenListener);
	}

	public void fireOnReidentify()
	{
		run(onReidentifyListener);
	}

	private static void run(final Runnable listener)
	{
		if (listener != null)
		{
			listener.run();
		}
	}
}
