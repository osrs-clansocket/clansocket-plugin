/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.formatters;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.rules.StringRule;
import com.clansocket.presentation.constants.ConsentConstants;
import com.clansocket.presentation.strings.ConsentStrings;

public final class RequestFormatter
{
	private RequestFormatter() {
	}

	public static String consent(final String format, final String requester, final String player, final String clan)
	{
		return String.format(format, ConsentConstants.SUBTITLE_WIDTH, escape(requester), escape(player), escape(clan));
	}

	public static String service(final String name, final long expiresAtMs)
	{
		return String.format(ConsentStrings.FMT_SERVICE, ConsentConstants.SERVICE_WIDTH, escape(name),
		        Instant.ofEpochMilli(expiresAtMs).atZone(ZoneId.systemDefault()).toLocalDate());
	}

	public static String subtitle(final String requestingName, final String requester, final List<String> switchKeys,
	        final String scope)
	{
		final String asker = escape(requestingName);
		final String switches = switchList(switchKeys);
		if (StringRule.isEmpty(requester) || requester.equals(requestingName))
		{
			return String.format(ConsentStrings.FMT_SUBTITLE_DATA_DIRECT, ConsentConstants.SUBTITLE_WIDTH, asker,
			        switches, scope);
		}
		return String.format(ConsentStrings.FMT_SUBTITLE_DATA, ConsentConstants.SUBTITLE_WIDTH, escape(requester),
		        asker, switches, scope);
	}

	public static String grantSubtitle(final String requester, final List<String> switchKeys)
	{
		return String.format(ConsentStrings.FMT_SUBTITLE_GRANT, ConsentConstants.SUBTITLE_WIDTH,
		        switchList(switchKeys), escape(requester));
	}

	public static String switchList(final List<String> switchKeys)
	{
		final List<String> labels = new ArrayList<>();
		for (final String key : switchKeys)
		{
			labels.add(SwitchRegistry.byConfigKey(key).map(SwitchRegistry::displayName).orElseGet(() -> escape(key)));
		}
		if (labels.size() <= 1)
		{
			return String.join("", labels);
		}
		final String head = String.join(ConsentStrings.LIST_SEPARATOR, labels.subList(0, labels.size() - 1));
		return head + ConsentStrings.LIST_LAST_SEPARATOR + labels.get(labels.size() - 1);
	}

	public static String scope(final boolean snapshot, final int seconds)
	{
		if (snapshot)
		{
			return ConsentStrings.SCOPE_SNAPSHOT;
		}
		final long minute = TimeUnit.MINUTES.toSeconds(1);
		if (seconds == minute)
		{
			return ConsentStrings.SCOPE_ONE_MINUTE;
		}
		if (seconds % minute == 0)
		{
			return String.format(ConsentStrings.FMT_SCOPE_MINUTES, seconds / minute);
		}
		return String.format(ConsentStrings.FMT_SCOPE_SECONDS, seconds);
	}

	public static String countdown(final long msLeft)
	{
		final long clamped = Math.max(0L, msLeft);
		return String.format(ConsentStrings.FMT_COUNTDOWN, TimeUnit.MILLISECONDS.toMinutes(clamped),
		        TimeUnit.MILLISECONDS.toSeconds(clamped) % TimeUnit.MINUTES.toSeconds(1));
	}

	private static String escape(final String text)
	{
		if (text == null)
		{
			return "";
		}
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}
}
