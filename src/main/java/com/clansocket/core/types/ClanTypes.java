/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.types;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ClanTypes
{
	public static final ClanTypes EMPTY = new ClanTypes(null, null, null, null, null);

	public final String name;
	public final String rank;
	public final String joinedAt;
	public final Integer memberCount;
	public final Integer onlineCount;
}
