/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import javax.inject.Singleton;

import lombok.Value;
import com.clansocket.runtime.state.ConsentBaseState;
import com.clansocket.core.types.ConsentRequestTypes;

@Singleton
public final class ClaimState extends ConsentBaseState<ClaimState.Request>
{
	@Value
	public static class Request implements ConsentRequestTypes
	{
		long requestId;
		String requestingDisplayName;
		String requestedRsn;
		String requestedClanName;
		long expiresAtMs;
	}
}
