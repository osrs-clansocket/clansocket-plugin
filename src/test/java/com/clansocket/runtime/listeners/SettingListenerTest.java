/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.listeners;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;

import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.PresetConstants;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.PresetTypes;
import com.clansocket.presentation.views.ConsentView;
import com.clansocket.presentation.views.PanelView;
import com.clansocket.runtime.observers.GameObserverFixture;
import com.clansocket.runtime.resolvers.ItemResolver;
import com.clansocket.runtime.resolvers.ItemResolverFixture;
import com.clansocket.runtime.resolvers.KillResolver;
import com.clansocket.runtime.state.ClanState;
import com.clansocket.runtime.state.MeterState;
import com.clansocket.runtime.storage.SettingStorageFixture;
import com.clansocket.runtime.writers.PresetWriter;
import com.google.gson.JsonPrimitive;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.name.Names;

import net.runelite.api.Client;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;

public class SettingListenerTest
{
	private static final String LOCATION = SocketConstants.CONFIG_KEY_STREAM_LOCATION;
	private static final String EFFECTS = "streamStatusEffects";
	private static final String MODE = SocketConstants.CONFIG_KEY_MODE;
	private static final String CLAN = SocketConfig.ConfigMode.CLAN.name();
	private static final String MANUAL = SocketConfig.ConfigMode.MANUAL.name();
	private static final String ON = "true";
	private static final String OFF = "false";

	private final List<Consumer<Boolean>> questions = new ArrayList<>();
	private final EventBus events = new EventBus(failure ->
	{
		throw new AssertionError(failure);
	});
	private ConfigManager settings;
	private Injector parts;

	@Before
	public void starts() throws Exception
	{
		settings = SettingStorageFixture.storing(events);
		parts = parts();
		sets(LOCATION, OFF);
		sets(EFFECTS, ON);
		sets(MODE, MANUAL);
		events.register(parts.getInstance(SettingListener.class));
	}

	@Test
	public void locationStaysOffWhileItsQuestionIsOpenAndTurnsOnAfterAYes()
	{
		sets(LOCATION, ON);
		assertEquals(OFF, reads(LOCATION));
		sets(LOCATION, ON);
		assertEquals(OFF, reads(LOCATION));
		assertEquals(1, questions.size());
		answers(true);
		assertEquals(ON, reads(LOCATION));
		assertEquals(0, questions.size());
	}

	@Test
	public void aNoLeavesLocationOffAndTheNextTryAsksAgain()
	{
		sets(LOCATION, ON);
		answers(false);
		assertEquals(OFF, reads(LOCATION));
		sets(LOCATION, ON);
		assertEquals(1, questions.size());
	}

	@Test
	public void clanModeStartsAfterAYesAlone()
	{
		sets(MODE, CLAN);
		assertEquals(MANUAL, reads(MODE));
		answers(false);
		assertEquals(MANUAL, reads(MODE));
		joins();
		assertEquals(CLAN, reads(MODE));
	}

	@Test
	public void aPushedLocationAsksTheMemberOnceForEachChangeOfTheClan()
	{
		joins();
		pushes(ON, PresetWriter.Source.CLAN);
		assertEquals(OFF, reads(LOCATION));
		answers(false);
		pushes(ON, PresetWriter.Source.CLAN);
		assertEquals(OFF, reads(LOCATION));
		assertEquals(0, questions.size());
		pushes(OFF, PresetWriter.Source.CLAN);
		pushes(ON, PresetWriter.Source.CLAN);
		answers(true);
		assertEquals(ON, reads(LOCATION));
	}

	@Test
	public void theLockOfClanModeRestoresAnEditAndNeverTurnsLocationOn()
	{
		sets(LOCATION, ON);
		answers(true);
		joins();
		sets(EFFECTS, OFF);
		assertEquals(ON, reads(EFFECTS));
		sets(LOCATION, OFF);
		assertEquals(OFF, reads(LOCATION));
		assertEquals(0, questions.size());
	}

	@Test
	public void aPresetThePlayerAppliesAsksNothing()
	{
		pushes(ON, PresetWriter.Source.LOCAL);
		assertEquals(ON, reads(LOCATION));
		assertEquals(0, questions.size());
	}

	private void isIn(final String clan, final boolean isLasting)
	{
		parts.getInstance(ClanState.class).tell(clan, isLasting);
	}

	@Test
	public void clanModeEndsWithItsClanAndKeepsTheValues()
	{
		isIn("Varietyz", false);
		joins();
		sets(EFFECTS, OFF);
		isIn(null, false);
		assertEquals(CLAN, reads(MODE));
		assertEquals(ON, reads(EFFECTS));
		isIn("Another", false);
		assertEquals(MANUAL, reads(MODE));
		assertEquals(ON, reads(EFFECTS));
		sets(EFFECTS, OFF);
		assertEquals(OFF, reads(EFFECTS));
		joins();
		isIn(null, true);
		assertEquals(MANUAL, reads(MODE));
	}

	@Test
	public void clanModeOfAnEarlierVersionTakesThePresentClan()
	{
		joins();
		isIn("Varietyz", false);
		assertEquals(CLAN, reads(MODE));
		isIn("Another", false);
		assertEquals(MANUAL, reads(MODE));
	}

	private void joins()
	{
		sets(MODE, CLAN);
		answers(true);
	}

	private void answers(final boolean isYes)
	{
		questions.remove(0).accept(isYes);
	}

	private void pushes(final String location, final PresetWriter.Source source)
	{
		parts.getInstance(PresetWriter.class).apply(new PresetTypes(PresetConstants.SCHEMA_VERSION,
		        Map.of(LOCATION, new JsonPrimitive(Boolean.parseBoolean(location)))), source);
	}

	private void sets(final String key, final String value)
	{
		settings.setConfiguration(SocketConstants.CONFIG_GROUP, key, value);
	}

	private String reads(final String key)
	{
		return settings.getConfiguration(SocketConstants.CONFIG_GROUP, key);
	}

	private Object setting(final String name, final Class<?> type)
	{
		if (type == SocketConfig.ConfigMode.class)
		{
			return SocketConfig.ConfigMode.valueOf(reads(MODE));
		}
		return type == boolean.class ? !OFF.equals(reads(name)) : null;
	}

	private Injector parts()
	{
		return Guice.createInjector(binder ->
		{
			binder.bind(Client.class).toInstance(GameObserverFixture.standsIn(Client.class,
			        (proxy, method, arguments) -> null));
			binder.bind(SocketConfig.class).toInstance(GameObserverFixture.standsIn(SocketConfig.class,
			        (proxy, method, arguments) -> setting(method.getName(), method.getReturnType())));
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
