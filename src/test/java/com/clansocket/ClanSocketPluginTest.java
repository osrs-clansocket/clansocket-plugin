/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public final class ClanSocketPluginTest
{
	private ClanSocketPluginTest() {
	}

	public static void main(final String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(ClanSocketPlugin.class);
		RuneLite.main(args);
	}
}
