/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.runelite.api.ChatMessageType;

public final class ChatConstants
{
	public static final String CLAN_CHANNEL = "CLAN";
	public static final String CHAT_KIND_MESSAGE = "MESSAGE";
	public static final String CHAT_KIND_BROADCAST = "BROADCAST";
	public static final String CHAT_SYSTEM_SENDER = "CLAN_NOTIF";
	public static final String BROADCAST_CATEGORY_DEFAULT = "Broadcast";

	public static final List<String> CHAT_SKIP_FRAGMENTS = List.of("To talk in your clan's channel");

	public static final Map<String, String> BROADCAST_CATEGORIES = Map.ofEntries(Map.entry("received a drop:", "Drop"),
	        Map.entry("received special loot", "Drop"), Map.entry("has a funny feeling", "Pet"),
	        Map.entry("has been promoted", "Promote"), Map.entry("has been demoted", "Demote"),
	        Map.entry("has been kicked out", "Kick"), Map.entry("has joined the clan", "Join"),
	        Map.entry("has left the clan", "Leave"), Map.entry("has reached the highest possible", "Level"),
	        Map.entry("skill total", "Level"), Map.entry("completed a quest", "Quest"),
	        Map.entry("completed a combat achievement", "Achievement"), Map.entry("combat task", "Achievement"),
	        Map.entry("received a new collection log item", "Collection"),
	        Map.entry("into the coffer", "CofferDeposit"), Map.entry("from the coffer", "CofferWithdraw"));

	public static final Set<ChatMessageType> CLAN_CHAT_TYPES = EnumSet.of(ChatMessageType.CLAN_CHAT,
	        ChatMessageType.CLAN_MESSAGE, ChatMessageType.CLAN_GIM_FORM_GROUP, ChatMessageType.CLAN_GIM_GROUP_WITH,
	        ChatMessageType.BROADCAST);

	public static final char NBSP = (char) 160;
	public static final char ANGLE_OPEN = '<';
	public static final char ANGLE_CLOSE = '>';
	public static final char META_DELIMITER = '|';
	public static final String IMG_PREFIX = "img";
	public static final String COL_PREFIX = "col";
	public static final String COL_CLOSE = "/col";
	public static final String LT_ENTITY = "lt";
	public static final String GT_ENTITY = "gt";
	public static final String CA_ID_PREFIX = "CA_ID:";

	private ChatConstants() {
	}
}
