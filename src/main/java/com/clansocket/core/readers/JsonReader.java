/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.readers;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

public final class JsonReader
{
	public static String optString(final JsonObject obj, final String key)
	{
		return obj.has(key) ? text(obj, key) : "";
	}

	public static String text(final JsonObject obj, final String key)
	{
		return text(obj.get(key), key);
	}

	public static String text(final JsonElement value, final String key)
	{
		if (value == null || !value.isJsonPrimitive())
		{
			throw new JsonParseException("field " + key + " holds no plain value");
		}
		return value.getAsString();
	}

	public static long number(final JsonObject obj, final String key)
	{
		final String held = text(obj, key);
		try
		{
			return obj.get(key).getAsLong();
		} catch (final NumberFormatException e)
		{
			throw new JsonParseException("field " + key + " holds no whole number: " + held, e);
		}
	}

	private JsonReader() {
	}
}
