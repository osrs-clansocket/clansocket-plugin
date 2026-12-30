/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.resolvers;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.constants.PetConstants;

@Singleton
public final class PetNameResolver
{
	@Inject
	private ItemResolver itemNames;

	public Integer resolve(final String name)
	{
		if (name == null || name.isEmpty())
		{
			return null;
		}
		for (final Integer id : PetConstants.allIds())
		{
			if (name.equalsIgnoreCase(itemNames.resolve(id)))
			{
				return id;
			}
		}
		return null;
	}

	public String resolveName(final int itemId)
	{
		final String name = itemNames.resolve(itemId);
		return name == null ? "?" : name;
	}
}
