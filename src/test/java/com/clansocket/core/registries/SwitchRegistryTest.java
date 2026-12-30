/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.registries;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.Test;

import net.runelite.client.config.ConfigItem;

import com.clansocket.core.config.SocketConfig;

public class SwitchRegistryTest
{
	private static final List<Method> SETTINGS = Arrays.stream(SocketConfig.class.getDeclaredMethods())
	        .filter(method -> method.getReturnType() == boolean.class && method.isAnnotationPresent(ConfigItem.class))
	        .collect(Collectors.toList());

	private static ConfigItem itemOf(final Method setting)
	{
		return setting.getAnnotation(ConfigItem.class);
	}

	private static SocketConfig withOnly(final Method setting)
	{
		return (SocketConfig) Proxy.newProxyInstance(SocketConfig.class.getClassLoader(),
		        new Class<?>[]{SocketConfig.class}, (proxy, method, arguments) -> method.equals(setting));
	}

	@Test
	public void eachSwitchBearsTheKeyAndTheNameOfItsSetting()
	{
		final Map<String, String> declared = SETTINGS.stream()
		        .collect(Collectors.toMap(setting -> itemOf(setting).keyName(), setting -> itemOf(setting).name()));
		final Map<String, String> held = SwitchRegistry.ALL.stream()
		        .collect(Collectors.toMap(SwitchRegistry::configKey, SwitchRegistry::displayName));
		assertFalse(declared.isEmpty());
		assertEquals(declared, held);
	}

	@Test
	public void aSettingTurnedOnAloneTurnsOnItsSwitchAlone()
	{
		for (final Method setting : SETTINGS)
		{
			final SocketConfig config = withOnly(setting);
			final List<String> enabled = SwitchRegistry.ALL.stream().filter(gate -> gate.isEnabled(config))
			        .map(SwitchRegistry::configKey).collect(Collectors.toList());
			assertEquals(List.of(itemOf(setting).keyName()), enabled);
		}
	}
}
