/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import java.util.Optional;

import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.rules.BatchRule;
import com.clansocket.core.types.LoginTypes;
import com.clansocket.core.types.MessageTypes;

@Singleton
public final class LoginState
{
	private LoginTypes login = new LoginTypes();
	private LoginTypes named = login;

	public void stamp(final Object payload)
	{
		if (BatchRule.belongsToLogin(payload))
		{
			((MessageTypes) payload).setLogin(login);
		}
	}

	public boolean names(final Object payload)
	{
		final Optional<MessageTypes> identity = BatchRule.identity(payload);
		if (identity.isEmpty())
		{
			return false;
		}
		login.identify(identity.get().get(SocketConstants.FIELD_ACCOUNT));
		final boolean isAnother = named != login;
		named = login;
		return isAnother;
	}

	public void endsWith(final Object payload)
	{
		if (BatchRule.logsOut(payload))
		{
			login = new LoginTypes();
		}
	}

	public boolean covers(final Object payload)
	{
		return !(payload instanceof MessageTypes) || named.covers(((MessageTypes) payload).getLogin());
	}

	public boolean isPresent(final Object payload)
	{
		return payload instanceof MessageTypes && ((MessageTypes) payload).getLogin() == login;
	}
}
