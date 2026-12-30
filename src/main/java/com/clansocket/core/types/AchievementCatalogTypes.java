/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.types;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class AchievementCatalogTypes
{
	public final int taskId;
	public final String name;
	public final String description;
	public final String tier;
	public final String taskType;
	public final int points;
	public final int bossId;
	public final String bossName;
}
