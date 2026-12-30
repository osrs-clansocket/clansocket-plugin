/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.storage;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.state.ClanState;
import com.clansocket.runtime.state.ConsumerState;
import com.google.common.util.concurrent.Uninterruptibles;
import com.google.gson.Gson;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.ConfigChanged;

public class ConsumerStorageTest
{
	private static final String NORMAL = "rsprofile.planted1";
	private static final String SEASONAL = "rsprofile.planted2";
	private static final String OTHER = "rsprofile.planted3";
	private static final ConsumerState.Service SITE = new ConsumerState.Service("g-1", "A Site", Long.MAX_VALUE);
	private static final ConsumerState.Service TRACKER = new ConsumerState.Service("g-2", "A Tracker", Long.MAX_VALUE);

	private static final long OVERLAP_MS = 250;

	private EventBus events;
	private ConfigManager settings;

	@Before
	public void holdsTwoAccounts() throws Exception
	{
		events = new EventBus();
		settings = SettingStorageFixture.storing(events);
		profile(NORMAL, "7", "STANDARD");
		profile(OTHER, "8", "STANDARD");
	}

	private void profile(final String key, final String account, final String type)
	{
		settings.setConfiguration("rsprofile", key, "accountHash", account);
		settings.setConfiguration("rsprofile", key, "type", type);
		settings.setConfiguration("rsprofile", key, "displayName", "a");
	}

	private ConsumerState startedAs(final String account)
	{
		final ConsumerState consumers = new ConsumerState(new ClanState());
		new ConsumerStorage(settings, new Gson(), consumers).follow();
		consumers.belongsTo(account);
		return consumers;
	}

	@Test
	public void anApprovalOutlivesARestartAndStaysWithItsAccount()
	{
		final ConsumerState consumers = startedAs("7");
		consumers.add(SITE);
		consumers.add(TRACKER);
		assertEquals(List.of(SITE, TRACKER), startedAs("7").services());
		assertEquals(List.of(), startedAs("8").services());
		consumers.belongsTo("8");
		assertEquals(List.of(), consumers.services());
		consumers.belongsTo("7");
		consumers.end("g-1");
		assertEquals(List.of(TRACKER), startedAs("7").services());
	}

	@Test
	public void anEndDuringTheSaveOfAnApprovalIsWhatStaysSaved() throws InterruptedException
	{
		profile(SEASONAL, "7", "DEADMAN");
		final ConsumerState consumers = startedAs("7");
		final Thread ending = new Thread(() -> consumers.end("g-1"));
		events.register(ConfigChanged.class, saved -> {
			if (ending.getState() == Thread.State.NEW)
			{
				ending.start();
				Uninterruptibles.joinUninterruptibly(ending, OVERLAP_MS, TimeUnit.MILLISECONDS);
			}
		}, 0);
		consumers.add(SITE);
		ending.join();
		for (final String key : new String[] {NORMAL, SEASONAL})
		{
			assertEquals(key, "[]", settings.getConfiguration(SocketConstants.CONFIG_GROUP, key, "services"));
		}
	}

	@Test
	public void aChangeOfCharacterAheadOfTheSaveLeavesEachAccountItsOwnList()
	{
		startedAs("8").add(TRACKER);
		final ConsumerState consumers = new ConsumerState(new ClanState());
		consumers.addListener(() -> consumers.belongsTo("8"));
		new ConsumerStorage(settings, new Gson(), consumers).follow();
		consumers.belongsTo("7");
		consumers.add(SITE);
		assertEquals(List.of(TRACKER), consumers.services());
		assertEquals(List.of(SITE), startedAs("7").services());
		assertEquals(List.of(TRACKER), startedAs("8").services());
	}

	@Test
	public void aSeasonalWorldKeepsTheApprovalsOfTheAccount()
	{
		startedAs("7").add(SITE);
		profile(SEASONAL, "7", "DEADMAN");
		final ConsumerState seasonal = startedAs("7");
		assertEquals(List.of(SITE), seasonal.services());
		seasonal.end("g-1");
		assertEquals(List.of(), startedAs("7").services());
	}

	@Test
	public void anUnreadableListCountsAsEmptyAndAnEndedApprovalIsLeftOut()
	{
		for (final String saved : new String[] {"no json", "{}", "[null]", "[{\"name\":\"A Site\"}]", "",
		        "[{\"grantId\":\"g-1\",\"name\":\"A Site\",\"expiresAtMs\":1}]"})
		{
			settings.setConfiguration(SocketConstants.CONFIG_GROUP, NORMAL, "services", saved);
			assertEquals(saved, List.of(), startedAs("7").services());
		}
	}
}
