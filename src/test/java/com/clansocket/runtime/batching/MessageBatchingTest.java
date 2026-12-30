/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.batching;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;

import org.junit.Test;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.adapters.ConnectionAdapterFixture;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.state.ClanState;
import com.clansocket.runtime.state.ConsumerState;
import com.clansocket.runtime.state.GrantState;
import com.clansocket.runtime.state.MeterState;
import com.clansocket.runtime.writers.PresetWriter;
import com.google.inject.Guice;
import com.google.inject.Injector;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import okhttp3.OkHttpClient;

public class MessageBatchingTest
{
	private static final long ARRIVAL_MS = 5000L;
	private static final long SILENCE_MS = 500L;
	private static final long REQUEST = 7L;

	private static Injector plugin(final ScheduledExecutorService executor, final boolean isSwitched)
	{
		final Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(),
		        new Class<?>[] {Client.class},
		        (proxy, method, arguments) -> method.getReturnType() == int.class ? 0 : null);
		return Guice.createInjector(binder ->
		{
			binder.bind(Client.class).toInstance(client);
			binder.bind(OkHttpClient.class).toInstance(new OkHttpClient());
			binder.bind(ScheduledExecutorService.class).toInstance(executor);
			binder.bind(PresetWriter.class).toInstance(new PresetWriter(null, null));
			binder.bind(MeterState.class).toInstance(new MeterState(null));
			binder.bind(SocketConfig.class).toInstance(new SocketConfig()
			{
				@Override
				public boolean streamLocation()
				{
					return isSwitched;
				}

				@Override
				public boolean streamInventory()
				{
					return isSwitched;
				}
			});
		});
	}

	private static List<String> arrive(final int count, final boolean isSwitched, final Consumer<Injector> before,
	        final Consumer<MessageBatching> after) throws Exception
	{
		final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture())
		{
			final Injector plugin = plugin(executor, isSwitched);
			final MessageBatching batching = plugin.getInstance(MessageBatching.class);
			final SocketAdapter socket = plugin.getInstance(SocketAdapter.class);
			socket.connect(relay.url());
			batching.enqueue(new MessageTypes(SocketConstants.EVENT_IDENTITY, "rsn", "a"));
			batching.onGameTick(new GameTick());
			assertNotNull(relay.next(ARRIVAL_MS));
			relay.send("{\"type\":\"identity_ok\"}");
			before.accept(plugin);
			batching.enqueue(new MessageTypes("loot", "source", "Zulrah", "where", "planted place"));
			batching.enqueue(new MessageTypes("death", "x", 3271, "area", "planted area", "causeName", "Goblin"));
			batching.enqueue(new MessageTypes("container", "containerLabel", "SEED_VAULT"));
			batching.enqueue(new MessageTypes("location", "x", 3272));
			after.accept(batching);
			batching.onGameTick(new GameTick());
			final List<String> frames = new ArrayList<>();
			for (int i = 0; i < count; i++)
			{
				final String frame = relay.next(ARRIVAL_MS);
				assertNotNull(frame);
				frames.add(frame);
			}
			assertNull(relay.next(SILENCE_MS));
			socket.disconnect();
			return frames;
		}
		finally
		{
			executor.shutdown();
		}
	}

	private static void holdsNoPlaceAndNoContainer(final String frame)
	{
		assertTrue(frame, frame.contains("Zulrah") && frame.contains("Goblin"));
		for (final String held : new String[] {"where", "planted", "\"x\":", "SEED_VAULT"})
		{
			assertFalse(held, frame.contains(held));
		}
	}

	private static void holds(final String frame, final String... sent)
	{
		for (final String each : sent)
		{
			assertTrue(each, frame.contains(each));
		}
	}

	@Test
	public void theRelayReceivesNoPlaceAndNoContainerWithBothSwitchesOff() throws Exception
	{
		holdsNoPlaceAndNoContainer(arrive(1, false, plugin -> { }, batching -> { }).get(0));
	}

	@Test
	public void theRelayReceivesThePlaceAndTheContainerWithBothSwitchesOn() throws Exception
	{
		holds(arrive(1, true, plugin -> { }, batching -> { }).get(0), "planted place", "planted area", "\"x\":3271",
		        "\"x\":3272", "SEED_VAULT");
	}

	private static void hasNoClan(final Injector plugin)
	{
		plugin.getInstance(ClanState.class).tell(null, false);
	}

	@Test
	public void aPlayerWithNoClanAndNoServiceSendsNoStream() throws Exception
	{
		arrive(0, true, MessageBatchingTest::hasNoClan, batching -> { });
	}

	@Test
	public void aServiceThePlayerApprovedReceivesTheStreamsWithNoClan() throws Exception
	{
		holds(arrive(1, true, plugin ->
		{
			hasNoClan(plugin);
			plugin.getInstance(ConsumerState.class).add(new ConsumerState.Service("g-1", "A Site", Long.MAX_VALUE));
		}, batching -> { }).get(0), "Zulrah", "planted place", "SEED_VAULT");
	}

	private static GrantState confirmed(final Injector plugin)
	{
		final List<String> keys = List.of("streamLocation", "streamInventory", "streamLoot");
		final GrantState grant = plugin.getInstance(GrantState.class);
		grant.start(new GrantState.View(REQUEST, "planted", keys, false, Long.MAX_VALUE));
		return grant;
	}

	@Test
	public void aConfirmedRequestReceivesWhatTheClansStreamDoesNot() throws Exception
	{
		final List<String> frames = arrive(2, false, MessageBatchingTest::confirmed, batching -> { });
		holds(frames.get(0), "\"requestId\":7", "planted place", "\"x\":3272", "SEED_VAULT");
		assertFalse(frames.get(0), frames.get(0).contains("Goblin"));
		holdsNoPlaceAndNoContainer(frames.get(1));
	}

	@Test
	public void aRequestTheMemberEndsReceivesNothingThatWaitedForIt() throws Exception
	{
		final List<GrantState> held = new ArrayList<>();
		final List<String> frames = arrive(1, false, plugin -> held.add(confirmed(plugin)),
		        batching -> held.get(0).end(REQUEST));
		assertFalse(frames.get(0), frames.get(0).contains("requestId"));
		holdsNoPlaceAndNoContainer(frames.get(0));
	}

	@Test
	public void whatWaitedForTheTickIsNotSentAfterALogout() throws Exception
	{
		final GameStateChanged change = new GameStateChanged();
		change.setGameState(GameState.LOGIN_SCREEN);
		arrive(0, true, plugin -> { }, batching -> batching.onGameStateChanged(change));
	}

	@Test
	public void aLogoutLeavesAtOnceAndAlone() throws Exception
	{
		final String frame = arrive(1, true, plugin -> { }, MessageBatching::sendLogout).get(0);
		holds(frame, "\"type\":\"login_state\"", "\"state\":\"LOGIN_SCREEN\"");
		assertFalse(frame, frame.contains("Zulrah"));
	}

	@Test
	public void locationOffDropsThePlaceOfAnotherStreamsEvent()
	{
		final MessageTypes loot = new MessageTypes("loot", "source", "Zulrah", "where", "planted place");
		final MessageTypes sent = MessageBatching.located(loot, false);
		assertFalse(sent.containsKey("where"));
		assertEquals("Zulrah", sent.get("source"));
		assertEquals("loot", sent.type());
	}

	@Test
	public void locationOffDropsTheCoordinatesOfADeathAndKeepsItsCause()
	{
		final MessageTypes death = new MessageTypes("death", "x", 3200, "y", 3200, "regionId", 12850, "area",
		        "Lumbridge", "respawnX", 3222, "respawnArea", "Lumbridge", "causeName", "Goblin", "world", 301);
		final MessageTypes sent = MessageBatching.located(death, false);
		for (final String place : new String[] {"x", "y", "regionId", "area", "respawnX", "respawnArea"})
		{
			assertFalse(place, sent.containsKey(place));
		}
		assertEquals("Goblin", sent.get("causeName"));
		assertEquals(301, sent.get("world"));
	}

	@Test
	public void locationOnKeepsThePlaceAndTheLocationStreamKeepsItsOwnFields()
	{
		final MessageTypes loot = new MessageTypes("loot", "where", "planted place");
		assertEquals("planted place", MessageBatching.located(loot, true).get("where"));
		final MessageTypes location = new MessageTypes("location", "x", 3200, "y", 3200);
		assertEquals(3200, MessageBatching.located(location, false).get("x"));
	}
}
