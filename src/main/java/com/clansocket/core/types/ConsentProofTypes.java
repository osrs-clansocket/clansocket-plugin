/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.types;

import com.clansocket.core.types.MessageTypes;

public final class ConsentProofTypes
{
	public final MessageTypes roster;
	public final MessageTypes titles;

	public ConsentProofTypes(final MessageTypes roster, final MessageTypes titles) {
		this.roster = roster;
		this.titles = titles;
	}
}
