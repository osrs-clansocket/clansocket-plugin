/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.converters;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.TreeMap;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.constants.PresetConstants;
import com.clansocket.core.rules.PresetRule;
import com.clansocket.core.types.PresetTypes;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonSyntaxException;

@Singleton
public final class PresetConverter
{
	private final Gson gson;

	@Inject
	public PresetConverter(final Gson gson) {
		this.gson = gson;
	}

	public String encode(final PresetTypes schema)
	{
		return gson.toJson(schema);
	}

	public PresetTypes decode(final String json)
	{
		final PresetTypes schema;
		try
		{
			schema = gson.fromJson(json, PresetTypes.class);
		} catch (final JsonSyntaxException ex)
		{
			throw new IllegalArgumentException(PresetConstants.LOG_BAD_JSON, ex);
		}
		validateDecoded(schema);
		return schema;
	}

	private static void validateDecoded(final PresetTypes schema)
	{
		if (schema == null || schema.getValues() == null)
		{
			throw new IllegalArgumentException(PresetConstants.LOG_BAD_JSON);
		}
		if (schema.getVersion() != PresetConstants.SCHEMA_VERSION)
		{
			throw new IllegalArgumentException(PresetConstants.LOG_BAD_VERSION);
		}
		for (final Map.Entry<String, JsonElement> e : schema.getValues().entrySet())
		{
			if (!e.getValue().isJsonPrimitive())
			{
				throw new IllegalArgumentException(PresetConstants.LOG_BAD_JSON);
			}
		}
	}

	public String canonicalHash(final PresetTypes schema)
	{
		final Map<String, JsonElement> sorted = new TreeMap<>(schema.getValues());
		sorted.keySet().removeIf(PresetRule::isDenylisted);
		return sha256Hex(gson.toJson(sorted));
	}

	private static String sha256Hex(final String s)
	{
		try
		{
			final MessageDigest md = MessageDigest.getInstance("SHA-256");
			final byte[] bytes = md.digest(s.getBytes(StandardCharsets.UTF_8));
			final StringBuilder sb = new StringBuilder(bytes.length * 2);
			for (final byte b : bytes)
			{
				sb.append(String.format("%02x", b));
			}
			return sb.toString();
		} catch (final NoSuchAlgorithmException ex)
		{
			throw new IllegalStateException(ex);
		}
	}
}
