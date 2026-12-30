/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.formatters;

import com.clansocket.core.rules.StringRule;
import com.clansocket.core.constants.ChatConstants;

public final class ChatFormatter
{
	private ChatFormatter() {
	}

	public static String sanitize(final String input)
	{
		if (StringRule.isEmpty(input))
		{
			return "";
		}
		final String stripped = stripMetaPrefix(input);
		final StringBuilder out = new StringBuilder(stripped.length());
		walk(stripped, out);
		return out.toString().trim();
	}

	private static String stripMetaPrefix(final String input)
	{
		if (!input.startsWith(ChatConstants.CA_ID_PREFIX))
		{
			return input;
		}
		final int pipe = input.indexOf(ChatConstants.META_DELIMITER);
		return pipe < 0 ? input : input.substring(pipe + 1);
	}

	private static void walk(final String input, final StringBuilder out)
	{
		final int len = input.length();
		int i = 0;
		while (i < len)
		{
			final char c = input.charAt(i);
			if (c == ChatConstants.NBSP)
			{
				out.append(' ');
				i++;
			} else if (c == ChatConstants.ANGLE_OPEN)
			{
				i = handleAngle(input, i, out);
			} else
			{
				out.append(c);
				i++;
			}
		}
	}

	private static int handleAngle(final String input, final int openIdx, final StringBuilder out)
	{
		final int close = input.indexOf(ChatConstants.ANGLE_CLOSE, openIdx + 1);
		if (close < 0)
		{
			out.append(ChatConstants.ANGLE_OPEN);
			return openIdx + 1;
		}
		final String inner = input.substring(openIdx + 1, close);
		if (ChatConstants.LT_ENTITY.equals(inner))
		{
			out.append(ChatConstants.ANGLE_OPEN);
			return close + 1;
		}
		if (ChatConstants.GT_ENTITY.equals(inner))
		{
			out.append(ChatConstants.ANGLE_CLOSE);
			return close + 1;
		}
		if (isStrippableTag(inner))
		{
			return close + 1;
		}
		out.append(ChatConstants.ANGLE_OPEN);
		return openIdx + 1;
	}

	private static boolean isStrippableTag(final String inner)
	{
		return inner.startsWith(ChatConstants.IMG_PREFIX) || inner.startsWith(ChatConstants.COL_PREFIX)
		        || ChatConstants.COL_CLOSE.equals(inner);
	}
}
