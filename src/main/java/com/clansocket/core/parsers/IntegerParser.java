/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.parsers;

import java.util.function.Function;
import com.clansocket.core.rules.StringRule;

public final class IntegerParser
{
	private IntegerParser() {
	}

	public static int parseIntOr(final String s, final int fallback)
	{
		return parseOr(s, Integer::parseInt, fallback);
	}

	private static <T> T parseOr(final String s, final Function<String, T> parser, final T fallback)
	{
		if (StringRule.isBlank(s))
		{
			return fallback;
		}
		try
		{
			return parser.apply(s.trim());
		} catch (final NumberFormatException ignored)
		{
			return fallback;
		}
	}
}
