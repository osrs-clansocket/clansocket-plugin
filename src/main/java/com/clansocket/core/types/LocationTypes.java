/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.types;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class LocationTypes
{
	public final Integer world;
	public final Integer x;
	public final Integer y;
	public final Integer plane;
	public final Integer regionId;
	public final String regionName;
	public final String area;
}
