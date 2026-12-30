/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.parsers;

import java.util.Locale;
import java.util.Optional;

import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.LocationTypes;
import com.clansocket.core.constants.ClueConstants;

public final class ClueParser
{
	private ClueParser() {
	}

	public static Optional<MessageTypes> parse(final String text, final LocationTypes where)
	{
		if (text == null || !text.startsWith(ClueConstants.CLUE_PREFIX))
		{
			return Optional.empty();
		}
		final String suffix = matchSuffix(text);
		if (suffix == null)
		{
			return Optional.empty();
		}
		final int tierEnd = text.length() - suffix.length();
		final int countStart = ClueConstants.CLUE_PREFIX.length();
		final int countEnd = countEnd(text, countStart, tierEnd);
		final String tier = extractTier(text, countEnd, tierEnd);
		if (countEnd == countStart || tier == null)
		{
			return Optional.empty();
		}
		final int total = count(text, countStart, countEnd);
		return Optional.of(new MessageTypes("clue_completed", "tier", tier.toUpperCase(Locale.ROOT), "total",
		        total, "cluesCompletedBefore", Math.max(0, total - 1), "where", where));
	}

	private static String extractTier(final String text, final int afterDigits, final int tierEnd)
	{
		if (afterDigits >= tierEnd || text.charAt(afterDigits) != ' ')
		{
			return null;
		}
		final String tier = text.substring(afterDigits + 1, tierEnd);
		return ClueConstants.CLUE_TIERS.contains(tier) ? tier : null;
	}

	private static String matchSuffix(final String text)
	{
		if (text.endsWith(ClueConstants.CLUE_SUFFIX_PLURAL))
		{
			return ClueConstants.CLUE_SUFFIX_PLURAL;
		}
		if (text.endsWith(ClueConstants.CLUE_SUFFIX_SINGULAR))
		{
			return ClueConstants.CLUE_SUFFIX_SINGULAR;
		}
		return null;
	}

	private static boolean isDigit(final char c)
	{
		return c >= '0' && c <= '9';
	}

	private static int countEnd(final String text, final int start, final int end)
	{
		int i = start;
		while (i < end && (isDigit(text.charAt(i)) || i > start && text.charAt(i) == ','))
		{
			i++;
		}
		return i;
	}

	private static int count(final String text, final int start, final int end)
	{
		int total = 0;
		for (int i = start; i < end; i++)
		{
			if (isDigit(text.charAt(i)))
			{
				total = total * ClueConstants.DECIMAL_BASE + (text.charAt(i) - '0');
			}
		}
		return total;
	}
}
