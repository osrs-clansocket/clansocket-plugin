/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.storage;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ScheduledExecutorService;

import com.clansocket.runtime.emitters.IdentityEmitter;
import com.clansocket.runtime.observers.GameObserverFixture;
import com.clansocket.runtime.resolvers.KillResolver;
import com.google.inject.Module;

import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.game.WorldService;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class SettingStorageFixture
{
	private static final String WORLDS = "{\"worlds\":[{\"id\":301,\"types\":[\"MEMBERS\"],\"address\":\"planted\","
	        + "\"activity\":\"Trial activity\",\"location\":0,\"players\":1}]}";
	private static final int OK = 200;

	private SettingStorageFixture()
	{
	}

	public static ConfigManager storing(final EventBus events) throws Exception
	{
		final ConfigManager made = made(ConfigManager.class, Map.of(EventBus.class, events,
		        ScheduledExecutorService.class, executor()));
		for (final String name : new String[] {"configProfile", "rsProfileConfigProfile"})
		{
			final Field values = ConfigManager.class.getDeclaredField(name);
			final Constructor<?> data = values.getType().getDeclaredConstructor(File.class);
			data.setAccessible(true);
			values.setAccessible(true);
			values.set(made, data.newInstance(new File("planted.absent.properties")));
		}
		return made;
	}

	public static Module serving(final EventBus events, final Queue<Runnable> work)
	{
		return binder ->
		{
			try
			{
				binder.bind(ConfigManager.class).toInstance(storing(events));
				binder.bind(WorldService.class).toInstance(made(WorldService.class, Map.of(EventBus.class, events,
				        ScheduledExecutorService.class, executor(), OkHttpClient.class, answering(), HttpUrl.class,
				        HttpUrl.get("http://127.0.0.1/"))));
				binder.bind(IdentityEmitter.class).toConstructor(IdentityEmitter.class.getConstructor());
				binder.bind(KillResolver.class).toConstructor(KillResolver.class.getConstructor());
			} catch (final Exception e)
			{
				binder.addError(e);
			}
			binder.bind(EventBus.class).toInstance(events);
			binder.bind(ClientThread.class).toInstance(new ClientThread()
			{
				@Override
				public void invokeLater(final Runnable next)
				{
					work.add(next);
				}
			});
		};
	}

	private static <T> T made(final Class<T> type, final Map<Class<?>, Object> parts) throws Exception
	{
		final Constructor<?> maker = type.getDeclaredConstructors()[0];
		maker.setAccessible(true);
		final Object[] given = new Object[maker.getParameterCount()];
		for (int i = 0; i < given.length; i++)
		{
			given[i] = parts.get(maker.getParameterTypes()[i]);
		}
		return type.cast(maker.newInstance(given));
	}

	private static OkHttpClient answering()
	{
		return new OkHttpClient.Builder().addInterceptor(chain -> new Response.Builder().request(chain.request())
		        .protocol(Protocol.HTTP_1_1).code(OK).message("planted")
		        .body(ResponseBody.create(MediaType.parse("application/json"), WORLDS)).build()).build();
	}

	private static ScheduledExecutorService executor()
	{
		return GameObserverFixture.standsIn(ScheduledExecutorService.class, (proxy, method, arguments) ->
		{
			if ("execute".equals(method.getName()))
			{
				((Runnable) arguments[0]).run();
			}
			return null;
		});
	}
}
