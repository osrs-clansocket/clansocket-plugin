/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.parsers;

import com.clansocket.core.formatters.ChatFormatter;

public final class LogParser
{
	private LogParser() {
	}

	public static String itemName(final String text, final String prefix)
	{
		final String stripped = ChatFormatter.sanitize(text);
		if (!stripped.startsWith(prefix))
		{
			return null;
		}
		return stripped.substring(prefix.length()).trim();
	}
}
