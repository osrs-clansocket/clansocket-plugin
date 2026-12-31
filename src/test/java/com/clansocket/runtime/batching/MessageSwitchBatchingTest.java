/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.batching;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.Test;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.state.MeterState;
import com.google.inject.Guice;

import net.runelite.api.Client;
import net.runelite.api.events.GameTick;

public class MessageSwitchBatchingTest
{
	private static final Path SOURCES = Paths.get("src", "main", "java");
	private static final String BUILT = "new MessageTypes(";
	private static final String QUOTE = "\"";
	private static final Set<String> UNSWITCHED = Set.of("clan_roster", "clan_titles_snapshot", "hello", "identity",
	        "login_state");

	private static Set<String> built() throws IOException
	{
		final Set<String> types = new TreeSet<>();
		final List<Path> files;
		try (Stream<Path> walked = Files.walk(SOURCES))
		{
			files = walked.filter(file -> file.toString().endsWith(".java")).collect(Collectors.toList());
		}
		for (final Path file : files)
		{
			final String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
			for (int at = text.indexOf(BUILT); at >= 0; at = text.indexOf(BUILT, at + 1))
			{
				final String type = text.substring(at + BUILT.length()).trim();
				if (type.startsWith(QUOTE))
				{
					types.add(type.substring(1, type.indexOf(QUOTE, 1)));
				}
			}
		}
		return types;
	}

	private static <T> T standsIn(final Class<T> type, final InvocationHandler handler)
	{
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
	}

	private static List<Object> sent(final String type, final Predicate<String> isOn)
	{
		final List<Object> frames = new ArrayList<>();
		final SocketAdapter socket = new SocketAdapter()
		{
			@Override
			public void send(final Object payload)
			{
				frames.add(payload);
			}
		};
		final MessageBatching batching = Guice.createInjector(binder ->
		{
			binder.bind(Client.class).toInstance(standsIn(Client.class,
			        (proxy, method, arguments) -> method.getReturnType() == int.class ? 0 : null));
			binder.bind(SocketConfig.class).toInstance(standsIn(SocketConfig.class,
			        (proxy, method, arguments) -> method.getReturnType() == boolean.class
			                ? isOn.test(method.getName())
			                : null));
			binder.bind(SocketAdapter.class).toProvider(() -> socket);
			binder.bind(MeterState.class).toInstance(new MeterState(null));
		}).getInstance(MessageBatching.class);
		batching.enqueue(new MessageTypes(type, "planted", "value"));
		batching.onGameTick(new GameTick());
		return frames.stream()
		        .flatMap(frame -> ((List<?>) ((MessageTypes) frame).get(SocketConstants.WS_FIELD_EVENTS)).stream())
		        .collect(Collectors.toList());
	}

	@Test
	public void inventoryContainerTakesTheInventorySwitch()
	{
		assertEquals(SwitchRegistry.INVENTORY,
		        MessageBatching.switchOf(new MessageTypes("container", "containerLabel", "INVENTORY")));
	}

	@Test
	public void equipmentAndSeedVaultContainersTakeTheInventorySwitch()
	{
		assertEquals(SwitchRegistry.INVENTORY,
		        MessageBatching.switchOf(new MessageTypes("container_delta", "containerLabel", "EQUIPMENT")));
		assertEquals(SwitchRegistry.INVENTORY,
		        MessageBatching.switchOf(new MessageTypes("container", "containerLabel", "SEED_VAULT")));
	}

	@Test
	public void identityTakesNoSwitch()
	{
		assertNull(MessageBatching.switchOf(new MessageTypes("identity")));
	}

	@Test
	public void bankEventTakesTheBankSwitch()
	{
		assertEquals(SwitchRegistry.BANK, MessageBatching.switchOf(new MessageTypes("bank_close")));
	}

	@Test
	public void eachMessageThePluginBuildsHasASwitchOrIsNamedAsOneWithout() throws IOException
	{
		final Set<String> unswitched = built().stream()
		        .filter(type -> MessageBatching.switchOf(new MessageTypes(type)) == null)
		        .collect(Collectors.toCollection(TreeSet::new));
		assertEquals(new TreeSet<>(UNSWITCHED), unswitched);
	}

	@Test
	public void eachSwitchHoldsBackEachOfItsMessagesAndNoSwitchIsWithoutOne() throws IOException
	{
		final Set<SwitchRegistry> met = new HashSet<>();
		for (final String type : built())
		{
			final SwitchRegistry gate = MessageBatching.switchOf(new MessageTypes(type));
			if (gate == null)
			{
				continue;
			}
			met.add(gate);
			final String key = gate.configKey();
			assertEquals(type, 0, sent(type, name -> !key.equals(name)).size());
			assertEquals(type, 1, sent(type, key::equals).size());
		}
		assertEquals(new HashSet<>(SwitchRegistry.ALL), met);
	}
}
