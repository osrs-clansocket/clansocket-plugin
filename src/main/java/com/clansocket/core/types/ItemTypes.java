/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.types;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ItemTypes
{
	public final int id;
	public final int qty;
	public final String name;
	public final long price;
	public final int slot;
	public final Integer bankTab;
}
