/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import javax.inject.Singleton;

import com.clansocket.core.types.ConsentRequestTypes;
import com.clansocket.runtime.state.ConsentBaseState;

import lombok.Value;

@Singleton
public final class AccountState extends ConsentBaseState<AccountState.Request>
{
	@Value
	public static class Request implements ConsentRequestTypes
	{
		long requestId;
		String requestingDisplayName;
		String requestedRsn;
		long expiresAtMs;
	}
}
