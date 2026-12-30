/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.registries;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.runtime.batching.MessageBatching;
import com.clansocket.runtime.observers.ClanRosterObserver;
import com.clansocket.runtime.observers.ClanTitleObserver;
import com.clansocket.runtime.observers.CombatObserver;
import com.clansocket.runtime.observers.DeathObserver;
import com.clansocket.runtime.observers.SlayerObserver;
import com.clansocket.runtime.observers.PatchObserver;
import com.clansocket.runtime.observers.IdentityObserver;
import com.clansocket.runtime.observers.LoginObserver;
import com.clansocket.runtime.observers.BankObserver;
import com.clansocket.runtime.observers.ContainerObserver;
import com.clansocket.runtime.observers.RunePouchObserver;
import com.clansocket.runtime.observers.LootObserver;
import com.clansocket.runtime.observers.PetObserver;
import com.clansocket.runtime.observers.LocationObserver;
import com.clansocket.runtime.observers.ClueChatObserver;
import com.clansocket.runtime.observers.ClueObserver;
import com.clansocket.runtime.observers.DiaryObserver;
import com.clansocket.runtime.observers.LogCaptureObserver;
import com.clansocket.runtime.observers.LogChatObserver;
import com.clansocket.runtime.observers.AchievementCatalogObserver;
import com.clansocket.runtime.observers.AchievementObserver;
import com.clansocket.runtime.observers.QuestObserver;
import com.clansocket.runtime.observers.SkillCaptureObserver;
import com.clansocket.runtime.observers.ExperienceObserver;
import com.clansocket.runtime.observers.ChatClanObserver;
import com.clansocket.runtime.observers.MenuObserver;
import com.clansocket.runtime.observers.BoostObserver;
import com.clansocket.runtime.observers.PrayerObserver;
import com.clansocket.runtime.observers.EffectObserver;
import com.clansocket.runtime.observers.PlayerObserver;

@Singleton
public class GameRegistry
{
	@Inject
	private IdentityObserver identityTracker;
	@Inject
	private SkillCaptureObserver statsSnapshotTracker;
	@Inject
	private ExperienceObserver xpDeltaTracker;
	@Inject
	private CombatObserver combatTracker;
	@Inject
	private DeathObserver deathHandler;
	@Inject
	private LocationObserver locationTracker;
	@Inject
	private PlayerObserver vitalsTracker;
	@Inject
	private PrayerObserver prayerTracker;
	@Inject
	private EffectObserver statusEffectTracker;
	@Inject
	private ContainerObserver containerTracker;
	@Inject
	private BankObserver bankSessionTracker;
	@Inject
	private MenuObserver menuActionTracker;
	@Inject
	private BoostObserver boostTracker;
	@Inject
	private ChatClanObserver chatTracker;
	@Inject
	private LootObserver lootTracker;
	@Inject
	private PetObserver petDropTracker;
	@Inject
	private SlayerObserver slayerTracker;
	@Inject
	private LoginObserver loginStateTracker;
	@Inject
	private RunePouchObserver runePouchTracker;
	@Inject
	private QuestObserver questTracker;
	@Inject
	private DiaryObserver diaryTracker;
	@Inject
	private ClueChatObserver clueCompletedTracker;
	@Inject
	private ClueObserver clueOpenedTracker;
	@Inject
	private LogChatObserver collectionLogTracker;
	@Inject
	private LogCaptureObserver collectionLogSnapshotTracker;
	@Inject
	private AchievementCatalogObserver combatAchievementCatalogTracker;
	@Inject
	private AchievementObserver combatAchievementProgressTracker;
	@Inject
	private PatchObserver farmingTracker;
	@Inject
	private ClanRosterObserver clanRosterTracker;
	@Inject
	private ClanTitleObserver clanTitlesTracker;
	@Inject
	private MessageBatching eventBatcher;

	public List<Object> getAll()
	{
		return Arrays.asList(identityTracker, statsSnapshotTracker, xpDeltaTracker, combatTracker,
		        deathHandler, locationTracker, vitalsTracker, prayerTracker,
		        statusEffectTracker, containerTracker, bankSessionTracker, menuActionTracker,
		        boostTracker, chatTracker, lootTracker, petDropTracker,
		        slayerTracker, loginStateTracker, runePouchTracker, questTracker,
		        diaryTracker, clueCompletedTracker, clueOpenedTracker, collectionLogTracker,
		        collectionLogSnapshotTracker, combatAchievementCatalogTracker, combatAchievementProgressTracker, farmingTracker,
		        clanRosterTracker, clanTitlesTracker, eventBatcher);
	}

	public void broadcastResetForReconnect()
	{
		broadcast(LoginBaseObserver::resetForReconnect);
	}

	public void broadcastSwitchedOn(final SwitchRegistry gate)
	{
		broadcast(observer -> observer.switchedOn(gate));
	}

	private void broadcast(final Consumer<LoginBaseObserver> call)
	{
		for (final Object t : getAll())
		{
			if (t instanceof LoginBaseObserver)
			{
				call.accept((LoginBaseObserver) t);
			}
		}
	}
}
