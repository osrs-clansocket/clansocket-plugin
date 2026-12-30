/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.types;

import java.util.LinkedHashMap;

import lombok.Getter;
import lombok.Setter;

public final class MessageTypes extends LinkedHashMap<String, Object>
{
	@Getter
	@Setter
	private transient LoginTypes login;

	public MessageTypes(final String type, final Object... keyValuePairs) {
		super.put("type", type);
		for (int i = 0; i + 1 < keyValuePairs.length; i += 2)
		{
			super.put((String) keyValuePairs[i], keyValuePairs[i + 1]);
		}
	}

	public String type()
	{
		return (String) get("type");
	}
}
