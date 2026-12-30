/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.resolvers;

import java.net.URI;
import java.net.URISyntaxException;

import com.google.common.net.InetAddresses;

import com.clansocket.core.rules.StringRule;
import com.clansocket.core.constants.SocketConstants;

public final class ServerResolver
{
	private ServerResolver() {
	}

	public static String serverWsUrl(final String raw)
	{
		final String picked = StringRule.isBlank(raw) ? SocketConstants.SERVER_URL : raw.trim();
		final String stripped = picked.endsWith("/") ? picked.substring(0, picked.length() - 1) : picked;
		final int delim = stripped.indexOf(SocketConstants.SCHEME_DELIM);
		if (delim < 0)
		{
			return SocketConstants.SCHEME_WSS + stripped;
		}
		return isOwnMachine(stripped)
		        ? stripped
		        : SocketConstants.SCHEME_WSS + stripped.substring(delim + SocketConstants.SCHEME_DELIM_LEN);
	}

	private static boolean isOwnMachine(final String address)
	{
		try
		{
			final String host = new URI(address).getHost();
			return host != null && (SocketConstants.OWN_MACHINE_NAME.equals(host) || isLoopback(host));
		}
		catch (final URISyntaxException e)
		{
			return false;
		}
	}

	private static boolean isLoopback(final String host)
	{
		return InetAddresses.isUriInetAddress(host) && InetAddresses.forUriString(host).isLoopbackAddress();
	}
}
