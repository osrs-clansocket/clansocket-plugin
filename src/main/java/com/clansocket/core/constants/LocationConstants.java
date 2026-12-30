/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

public final class LocationConstants
{
	public static final String LOCATIONS_RESOURCE = "/com/clansocket/core/declarations/location.declaration.json";
	public static final int CHUNK_PAIR_SIZE = 2;
	public static final int RX_SHIFT = 8;
	public static final int RY_MASK = 0xFF;
	public static final int PACK_SHIFT = 32;
	public static final long PACK_MASK = 0xFFFFFFFFL;

	private LocationConstants() {
	}
}
