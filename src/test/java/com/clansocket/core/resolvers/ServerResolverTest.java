/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.resolvers;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ServerResolverTest
{
	private static void resolves(final String typed, final String expected)
	{
		assertEquals(typed, expected, ServerResolver.serverWsUrl(typed));
	}

	@Test
	public void aBlankAddressTakesTheDefaultAndABareHostTheEncryptedScheme()
	{
		resolves(null, "wss://ws.clansocket.com/data");
		resolves("  ", "wss://ws.clansocket.com/data");
		resolves(" relay.example/data/ ", "wss://relay.example/data");
	}

	@Test
	public void anAddressOfAnotherMachineIsEncryptedWhateverSchemeWasTyped()
	{
		resolves("ws://relay.example/data", "wss://relay.example/data");
		resolves("WS://relay.example:8080/data", "wss://relay.example:8080/data");
		resolves("http://relay.example/data", "wss://relay.example/data");
		resolves("wss://relay.example/data", "wss://relay.example/data");
	}

	@Test
	public void anAddressOfThePlayersOwnMachineStaysAsTyped()
	{
		resolves("ws://127.0.0.1:18787/data", "ws://127.0.0.1:18787/data");
		resolves("ws://localhost:18787/data", "ws://localhost:18787/data");
		resolves("ws://[::1]:18787/data", "ws://[::1]:18787/data");
		resolves("ws://127.0.0.2:18787/data", "ws://127.0.0.2:18787/data");
		resolves("ws://[0:0:0:0:0:0:0:1]:18787/data", "ws://[0:0:0:0:0:0:0:1]:18787/data");
	}

	@Test
	public void aHostThatOnlyLooksLikeTheOwnMachineIsEncrypted()
	{
		resolves("ws://127.0.0.1.relay.example/data", "wss://127.0.0.1.relay.example/data");
		resolves("ws://localhost@relay.example/data", "wss://localhost@relay.example/data");
		resolves("ws://localhost\\@relay.example/data", "wss://localhost\\@relay.example/data");
		resolves("ws://192.168.0.2/data", "wss://192.168.0.2/data");
		resolves("ws://128.0.0.1/data", "wss://128.0.0.1/data");
		resolves("ws://0.0.0.0/data", "wss://0.0.0.0/data");
		resolves("ws://[2001:db8::1]/data", "wss://[2001:db8::1]/data");
	}
}
