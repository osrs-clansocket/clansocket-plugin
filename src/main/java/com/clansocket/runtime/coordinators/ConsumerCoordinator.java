/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.coordinators;

import java.util.OptionalLong;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.rules.BatchRule;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.state.ConsumerState;
import com.clansocket.runtime.state.GrantState;
import com.clansocket.runtime.state.LoginState;

@Singleton
public class ConsumerCoordinator
{
	@Inject
	private LoginState logins;
	@Inject
	private ConsumerState consumers;
	@Inject
	private GrantState grant;

	public void stamp(final Object payload)
	{
		logins.stamp(payload);
	}

	public boolean names(final Object payload)
	{
		return logins.names(payload);
	}

	public void endsWith(final Object payload)
	{
		logins.endsWith(payload);
	}

	public boolean covers(final Object payload)
	{
		return logins.covers(payload);
	}

	public boolean waits(final Object payload)
	{
		return !ended(payload) && !logins.covers(payload) && logins.isPresent(payload);
	}

	public boolean hasNone(final Object payload)
	{
		return ended(payload) || !logins.covers(payload) || BatchRule.isTelemetry(payload) && consumers.isAlone();
	}

	public boolean lacksOne(final MessageTypes event)
	{
		return !BatchRule.namesThePlayer(event) && consumers.isAlone();
	}

	public boolean isApproved()
	{
		return !consumers.services().isEmpty();
	}

	public MessageTypes approvals()
	{
		return new MessageTypes(SocketConstants.WS_TYPE_PLAYER_GRANTS, SocketConstants.WS_FIELD_GRANT_IDS,
		        consumers.grantIds(), SocketConstants.FIELD_ACCOUNT, consumers.account());
	}

	private boolean ended(final Object payload)
	{
		final OptionalLong request = BatchRule.requestOf(payload);
		return request.isPresent() && !grant.holds(request.getAsLong());
	}
}
