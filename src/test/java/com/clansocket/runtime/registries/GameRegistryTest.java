/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.registries;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.inject.Inject;

import org.junit.Test;

import com.clansocket.ClanSocketPlugin;
import com.clansocket.runtime.batching.MessageBatching;
import com.clansocket.runtime.listeners.SettingListener;
import com.clansocket.runtime.observers.IdentityObserver;

import net.runelite.client.eventbus.Subscribe;

public class GameRegistryTest
{
	private static final String COMPILED = ".class";
	private static final int LEAST_LISTENERS = 20;

	private static boolean listens(final Class<?> type)
	{
		for (Class<?> each = type; each != null; each = each.getSuperclass())
		{
			for (final Method method : each.getDeclaredMethods())
			{
				if (method.isAnnotationPresent(Subscribe.class))
				{
					return true;
				}
			}
		}
		return false;
	}

	private static Set<Class<?>> listeners() throws Exception
	{
		final Path root = Paths.get(GameRegistry.class.getProtectionDomain().getCodeSource().getLocation().toURI());
		final List<String> compiled;
		try (Stream<Path> files = Files.walk(root))
		{
			compiled = files.map(file -> root.relativize(file).toString()).filter(file -> file.endsWith(COMPILED))
			        .collect(Collectors.toList());
		}
		final Set<Class<?>> found = new HashSet<>();
		for (final String file : compiled)
		{
			final String name = file.substring(0, file.length() - COMPILED.length()).replace(File.separatorChar, '.');
			final Class<?> type = Class.forName(name, false, GameRegistry.class.getClassLoader());
			if (!Modifier.isAbstract(type.getModifiers()) && listens(type))
			{
				found.add(type);
			}
		}
		return found;
	}

	private static Object made(final Class<?> type) throws Exception
	{
		final Constructor<?> constructor = type.getConstructors()[0];
		return constructor.newInstance(new Object[constructor.getParameterCount()]);
	}

	private static List<Class<?>> registered() throws Exception
	{
		final GameRegistry registry = new GameRegistry();
		for (final Field part : GameRegistry.class.getDeclaredFields())
		{
			if (part.isAnnotationPresent(Inject.class))
			{
				part.setAccessible(true);
				part.set(registry, made(part.getType()));
			}
		}
		return registry.getAll().stream().map(Object::getClass).collect(Collectors.toList());
	}

	@Test
	public void eachListenerOfGameEventsStandsInTheRegistryOnce() throws Exception
	{
		final Set<Class<?>> expected = listeners();
		assertTrue(expected.size() > LEAST_LISTENERS);
		expected.removeAll(Arrays.asList(ClanSocketPlugin.class, SettingListener.class));
		final List<Class<?>> held = registered();
		assertEquals(expected, new HashSet<>(held));
		assertEquals(expected.size(), held.size());
	}

	@Test
	public void theIdentityStandsFirstAndTheBatchingLast() throws Exception
	{
		final List<Class<?>> held = registered();
		assertEquals(IdentityObserver.class, held.get(0));
		assertEquals(MessageBatching.class, held.get(held.size() - 1));
	}
}
