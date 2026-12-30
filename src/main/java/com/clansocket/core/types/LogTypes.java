/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.types;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class LogTypes
{
	public final int itemId;
	public final int quantity;
	public final String name;
	public final long price;
	public final String category;
}
