/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.predicates;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.state.GrantState;

@Singleton
public class SwitchPredicate
{
	@Inject
	private SocketConfig config;
	@Inject
	private GrantState grant;

	public boolean allows(final SwitchRegistry gate)
	{
		return gate.isEnabled(config) || grant.covers(gate, System.currentTimeMillis());
	}
}
