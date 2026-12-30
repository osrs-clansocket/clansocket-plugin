/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

import net.runelite.api.gameval.InterfaceID;

public final class LogConstants
{
	public static final String NOTIFICATION_TITLE = "Collection log";
	public static final String NOTIFICATION_PREFIX = "New item:";
	public static final String CHAT_PREFIX = "New item added to your collection log: ";

	public static final int NOTICE_CHAT_ALONE = 1;
	public static final int ITEM_SCRIPT_ID = 4100;
	public static final int SETUP_SCRIPT_ID = 7797;
	public static final int AUTO_SCRAPE_WIDGET_ID = InterfaceID.Collection.SEARCH_TOGGLE;
	public static final int AUTO_SCRAPE_RUN_SCRIPT_ID = 2240;
	public static final int FLUSH_QUIESCENCE_TICKS = 3;
	public static final int MIN_SCRIPT_ARGS = 3;
	public static final int ARG_INDEX_ITEM_ID = 1;
	public static final int ARG_INDEX_QUANTITY = 2;

	private LogConstants() {
	}
}
