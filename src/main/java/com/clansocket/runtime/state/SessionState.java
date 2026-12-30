/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import javax.inject.Singleton;

import lombok.Getter;
import lombok.Setter;

@Singleton
public final class SessionState
{
	@Getter
	@Setter
	private volatile String sessionId;

	public void clear()
	{
		sessionId = null;
	}
}
