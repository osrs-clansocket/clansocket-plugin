/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.rules;

public final class StringRule
{
	private StringRule() {
	}

	public static boolean isEmpty(final String s)
	{
		return s == null || s.isEmpty();
	}

	public static boolean isNotEmpty(final String s)
	{
		return s != null && !s.isEmpty();
	}

	public static boolean isBlank(final String s)
	{
		return s == null || s.isBlank();
	}
}
