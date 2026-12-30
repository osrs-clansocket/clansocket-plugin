/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.types;

public final class LoginTypes
{
	private Object account;

	public void identify(final Object stated)
	{
		account = stated;
	}

	public boolean covers(final LoginTypes made)
	{
		return made == null || equals(made) || account != null && account.equals(made.account);
	}
}
