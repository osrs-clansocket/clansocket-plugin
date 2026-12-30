/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.parsers;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.rules.StringRule;

public final class UrlParser
{
	private UrlParser() {
	}

	public static String host(final String url)
	{
		final String afterScheme = stripScheme(url);
		if (StringRule.isEmpty(afterScheme))
		{
			return afterScheme;
		}
		final int slash = afterScheme.indexOf('/');
		return slash < 0 ? afterScheme : afterScheme.substring(0, slash);
	}

	private static String stripScheme(final String url)
	{
		if (StringRule.isEmpty(url))
		{
			return url;
		}
		final int delim = url.indexOf(SocketConstants.SCHEME_DELIM);
		return delim < 0 ? url : url.substring(delim + SocketConstants.SCHEME_DELIM_LEN);
	}
}
