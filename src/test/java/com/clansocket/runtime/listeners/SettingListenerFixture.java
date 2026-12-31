/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.listeners;

import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.presentation.views.ConsentView;
import com.clansocket.presentation.views.PanelView;
import com.clansocket.runtime.observers.GameObserverFixture;
import com.clansocket.runtime.resolvers.ItemResolver;
import com.clansocket.runtime.resolvers.ItemResolverFixture;
import com.clansocket.runtime.resolvers.KillResolver;
import com.clansocket.runtime.state.MeterState;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.name.Names;

import net.runelite.api.Client;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;

final class SettingListenerFixture
{
	private SettingListenerFixture()
	{
	}

	private static Object setting(final ConfigManager settings, final String name, final Class<?> type)
	{
		final String held = settings.getConfiguration(SocketConstants.CONFIG_GROUP, name);
		if (type == SocketConfig.ConfigMode.class)
		{
			return SocketConfig.ConfigMode.valueOf(
			        settings.getConfiguration(SocketConstants.CONFIG_GROUP, SocketConstants.CONFIG_KEY_MODE));
		}
		if (type == String.class)
		{
			return held;
		}
		return type == boolean.class ? !Boolean.FALSE.toString().equals(held) : null;
	}

	static Injector parts(final EventBus events, final ConfigManager settings, final List<Consumer<Boolean>> questions)
	{
		return Guice.createInjector(binder ->
		{
			binder.bind(Client.class).toInstance(GameObserverFixture.standsIn(Client.class,
			        (proxy, method, arguments) -> null));
			binder.bind(SocketConfig.class).toInstance(GameObserverFixture.standsIn(SocketConfig.class,
			        (proxy, method, arguments) -> setting(settings, method.getName(), method.getReturnType())));
			binder.bind(EventBus.class).toInstance(events);
			binder.bind(ConfigManager.class).toInstance(settings);
			binder.bind(PanelView.class).toProvider(() -> null);
			binder.bind(ConsentView.class).toInstance(new ConsentView()
			{
				@Override
				public void confirm(final String title, final String body, final Consumer<Boolean> callback)
				{
					questions.add(callback);
				}
			});
			binder.bind(OkHttpClient.class).toInstance(new OkHttpClient());
			binder.bind(HttpUrl.class).annotatedWith(Names.named("runelite.api.base"))
			        .toInstance(HttpUrl.get("http://127.0.0.1/"));
			binder.bind(ScheduledExecutorService.class).toInstance(GameObserverFixture.standsIn(
			        ScheduledExecutorService.class, (proxy, method, arguments) -> null));
			binder.bind(MeterState.class).toInstance(new MeterState(null));
			binder.bind(ItemResolver.class).toInstance(ItemResolverFixture.naming(id -> null));
			binder.bind(KillResolver.class).toProvider(() -> new KillResolver());
			binder.bind(ClientThread.class).toInstance(new ClientThread()
			{
				@Override
				public void invokeLater(final Runnable work)
				{
				}
			});
		});
	}
}
