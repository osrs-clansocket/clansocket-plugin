/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import java.util.List;

import javax.inject.Singleton;

import lombok.Value;
import com.clansocket.runtime.state.ConsentBaseState;
import com.clansocket.core.types.ConsentRequestTypes;

@Singleton
public final class RequestState extends ConsentBaseState<RequestState.Request>
{
	@Value
	public static class Request implements ConsentRequestTypes
	{
		long requestId;
		String requestingDisplayName;
		String requester;
		List<String> switchKeys;
		boolean snapshot;
		int seconds;
		long expiresAtMs;
	}
}
