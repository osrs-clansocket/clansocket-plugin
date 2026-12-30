/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Collections;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.RuneScapeProfileChanged;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.AchievementCatalogTypes;
import com.clansocket.runtime.state.AchievementCatalogState;

import lombok.extern.slf4j.Slf4j;
import com.clansocket.runtime.readers.AchievementCatalogReader;

@Slf4j
@Singleton
public class AchievementCatalogObserver extends LoginBaseObserver
{
	@Inject
	private AchievementCatalogState primer;
	@Inject
	private SwitchPredicate streams;

	@Override
	protected void onLoginScreen()
	{
		primer.reset();
	}

	@Override
	protected SwitchRegistry source()
	{
		return SwitchRegistry.COMBAT_ACHIEVEMENTS;
	}

	@Override
	protected void emitPresentState()
	{
		primer.readAgain();
	}

	@Subscribe
	public void onRuneScapeProfileChanged(final RuneScapeProfileChanged event)
	{
		primer.reset();
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (!isLoggedIn() || !streams.allows(source()) || primer.isCatalogLoaded())
		{
			return;
		}
		if (!primer.tickShouldPrime())
		{
			return;
		}
		final List<AchievementCatalogTypes> entries = AchievementCatalogReader.readAll(client);
		if (entries.isEmpty())
		{
			log.debug("ClanSocket CA: catalog empty, retrying");
			primer.recordLoadFailure();
			return;
		}
		primer.markLoaded(entries);
		batcher.enqueue(new MessageTypes("combat_achievements_catalog", "hash", catalogHash(entries), "tasks",
		        Collections.unmodifiableList(entries)));
	}

	private static String catalogHash(final List<AchievementCatalogTypes> entries)
	{
		return FingerprintHashing.ofMapped(entries, e -> new Object[]{e.taskId, e.tier, e.name, e.points, e.bossId});
	}
}
