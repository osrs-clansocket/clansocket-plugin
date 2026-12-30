/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.rules;

import com.clansocket.core.constants.PetConstants;

public final class PetTriggerRule
{
	private PetTriggerRule() {
	}

	public static String classify(final String text)
	{
		if (text.contains(PetConstants.PET_BAGGED))
		{
			return PetConstants.TRIGGER_BAGGED;
		}
		if (text.contains(PetConstants.PET_FOLLOWING))
		{
			return PetConstants.TRIGGER_FOLLOWING;
		}
		if (text.contains(PetConstants.PET_SNEAKING))
		{
			return PetConstants.TRIGGER_SNEAKING;
		}
		return null;
	}
}
