/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.types;

public interface ConsentRequestTypes
{
	long getRequestId();

	long getExpiresAtMs();

	String getRequestingDisplayName();

	default String getRequestedRsn()
	{
		return "";
	}

	default String getRequestedClanName()
	{
		return "";
	}
}
