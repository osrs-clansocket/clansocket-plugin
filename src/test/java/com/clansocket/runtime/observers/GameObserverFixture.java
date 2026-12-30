/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.ClanTypes;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.adapters.ConnectionAdapterFixture;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.batching.MessageBatching;
import com.clansocket.runtime.emitters.IdentityEmitter;
import com.clansocket.runtime.resolvers.ItemResolver;
import com.clansocket.runtime.resolvers.ItemResolverFixture;
import com.clansocket.runtime.resolvers.KillResolver;
import com.clansocket.runtime.state.MeterState;
import com.clansocket.runtime.writers.PresetWriter;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Module;
import com.google.inject.util.Modules;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Player;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import okhttp3.OkHttpClient;

public final class GameObserverFixture implements AutoCloseable
{
	public static final int CLICKED = 71;
	private static final long JOIN_MS = 10_000L;

	private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
	private final Map<String, Function<Object[], Object>> answers = new HashMap<>();
	private final Set<String> off = new HashSet<>();
	private final Map<Integer, String> items = new HashMap<>();
	private final List<MessageTypes> sent = new ArrayList<>();
	private final EventBus events = new EventBus(failure ->
	{
		throw new AssertionError(failure);
	});
	private final Injector plugin;

	public GameObserverFixture()
	{
		this(false, bus -> binder -> { });
	}

	private GameObserverFixture(final boolean isJoined, final Function<EventBus, Module> services)
	{
		answers("getGameState", arguments -> GameState.LOGGED_IN);
		answers("getTickCount", arguments -> 1);
		answers("getVarbitValue", arguments -> 0);
		answers("getVarpValue", arguments -> 0);
		plugin = Guice.createInjector(Modules.override(plugin(isJoined)).with(services.apply(events)));
	}

	public static GameObserverFixture sending()
	{
		return whole(bus -> binder -> { });
	}

	static GameObserverFixture whole(final Function<EventBus, Module> services)
	{
		return new GameObserverFixture(true, services);
	}

	public static GameObserverFixture joining(final ConnectionAdapterFixture relay, final Class<?> observer)
	        throws IOException, InterruptedException
	{
		final GameObserverFixture joined = sending();
		joined.observes(MessageBatching.class, observer);
		joined.part(SocketAdapter.class).connect(relay.url());
		joined.identifies(relay);
		return joined;
	}

	public void identifies(final ConnectionAdapterFixture relay) throws IOException, InterruptedException
	{
		relay.join(JOIN_MS);
		part(SocketAdapter.class).send(new MessageTypes(SocketConstants.WS_TYPE_BATCH, "tick", 1,
		        SocketConstants.WS_FIELD_EVENTS, List.of(new MessageTypes(SocketConstants.EVENT_IDENTITY, "rsn", "a"))));
		if (relay.next(JOIN_MS) == null)
		{
			throw new AssertionError("no identity within " + JOIN_MS + " ms");
		}
		relay.send("{\"type\":\"identity_ok\"}");
		relay.send("{\"type\":\"ack\",\"seq\":1}");
	}

	public void answers(final String method, final Function<Object[], Object> answer)
	{
		answers.put(method, answer);
	}

	public void names(final int itemId, final String name)
	{
		items.put(itemId, name);
	}

	public <T> T part(final Class<T> type)
	{
		return plugin.getInstance(type);
	}

	public void observes(final Class<?>... observers)
	{
		for (final Class<?> observer : observers)
		{
			registers(plugin.getInstance(observer));
		}
	}

	void registers(final Object observer)
	{
		events.register(observer);
	}

	public void turns(final String stream, final boolean isOn)
	{
		if (isOn)
		{
			off.remove(stream);
		} else
		{
			off.add(stream);
		}
	}

	public void posts(final Object event)
	{
		events.post(event);
	}

	public void ticks(final int count)
	{
		for (int i = 0; i < count; i++)
		{
			events.post(new GameTick());
		}
	}

	public List<MessageTypes> sent(final String type)
	{
		return sent.stream().filter(message -> type.equals(message.type())).collect(Collectors.toList());
	}

	@Override
	public void close()
	{
		executor.shutdown();
	}

	public static <T> T standsIn(final Class<T> type, final InvocationHandler handler)
	{
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
	}

	public static MenuOptionClicked clicked(final MenuAction action, final String option, final String target,
	        final int itemId)
	{
		final Map<String, Object> held = Map.of("getType", action, "getOption", option, "getTarget", target, "getItemId",
		        itemId, "isItemOp", itemId > 0, "getIdentifier", CLICKED);
		return new MenuOptionClicked(standsIn(MenuEntry.class, (proxy, method, arguments) -> held
		        .getOrDefault(method.getName(), method.getReturnType() == int.class ? 0 : null)));
	}

	private Module plugin(final boolean isJoined)
	{
		final Client client = standsIn(Client.class, (proxy, method, arguments) -> answers
		        .getOrDefault(method.getName(), unanswered -> null).apply(arguments));
		final SocketConfig config = standsIn(SocketConfig.class, (proxy, method, arguments) -> method
		        .getReturnType() == boolean.class ? !off.contains(method.getName()) : null);
		final MessageBatching batching = new MessageBatching()
		{
			@Override
			public void enqueue(final MessageTypes offered)
			{
				sent.add(offered);
			}

			@Override
			public void sendLogout()
			{
				sent.add(new MessageTypes("logout"));
			}
		};
		return binder ->
		{
			binder.bind(Client.class).toInstance(client);
			binder.bind(SocketConfig.class).toInstance(config);
			if (!isJoined)
			{
				binder.bind(MessageBatching.class).toInstance(batching);
			}
			binder.bind(OkHttpClient.class).toInstance(new OkHttpClient());
			binder.bind(ScheduledExecutorService.class).toInstance(executor);
			binder.bind(PresetWriter.class).toInstance(new PresetWriter(null, null));
			binder.bind(MeterState.class).toInstance(new MeterState(null));
			binder.bind(ItemResolver.class).toInstance(ItemResolverFixture.naming(items::get));
			binder.bind(KillResolver.class).toProvider(() -> new KillResolver());
			binder.bind(IdentityEmitter.class).toProvider(() -> new IdentityEmitter()
			{
				@Override
				public boolean emit(final Player local, final String since, final boolean isTold, final ClanTypes clan)
				{
					return sent.add(new MessageTypes(SocketConstants.EVENT_IDENTITY, "clanName", clan.name));
				}
			});
			binder.bind(ClientThread.class).toInstance(new ClientThread()
			{
				@Override
				public void invokeLater(final Runnable work)
				{
					work.run();
				}
			});
		};
	}
}
