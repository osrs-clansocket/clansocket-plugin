/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.formatters;

import java.awt.Color;
import java.util.concurrent.TimeUnit;

import net.runelite.client.ui.ColorScheme;
import com.clansocket.presentation.constants.PanelConstants;
import com.clansocket.presentation.strings.PanelStrings;

public final class SwitchFormatter
{
	private SwitchFormatter() {
	}

	public static String formatAgo(final long lastEventAtMs)
	{
		if (lastEventAtMs <= PanelConstants.NEVER_EVENT_AT_MS)
		{
			return PanelStrings.AGO_NEVER;
		}
		final long agoMs = System.currentTimeMillis() - lastEventAtMs;
		final long seconds = TimeUnit.MILLISECONDS.toSeconds(agoMs);
		if (seconds < TimeUnit.MINUTES.toSeconds(1))
		{
			return seconds + "s ago";
		}
		final long minutes = TimeUnit.SECONDS.toMinutes(seconds);
		if (minutes < TimeUnit.HOURS.toMinutes(1))
		{
			return minutes + "m ago";
		}
		final long hours = TimeUnit.MINUTES.toHours(minutes);
		if (hours < TimeUnit.DAYS.toHours(1))
		{
			return hours + "h ago";
		}
		return TimeUnit.HOURS.toDays(hours) + "d ago";
	}

	public static Color dotColor(final long lastEventAtMs)
	{
		if (lastEventAtMs <= PanelConstants.NEVER_EVENT_AT_MS)
		{
			return ColorScheme.MEDIUM_GRAY_COLOR;
		}
		final long agoMs = System.currentTimeMillis() - lastEventAtMs;
		return agoMs <= PanelConstants.RECENT_THRESHOLD_MS
		        ? ColorScheme.PROGRESS_COMPLETE_COLOR
		        : ColorScheme.MEDIUM_GRAY_COLOR;
	}
}
