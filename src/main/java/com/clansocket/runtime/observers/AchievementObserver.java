/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Set;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.RuneScapeProfileChanged;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.state.CompletionState;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.AchievementCatalogTypes;
import com.clansocket.core.constants.AchievementConstants;
import com.clansocket.runtime.state.AchievementCatalogState;
import com.clansocket.runtime.readers.AchievementReader;
import com.clansocket.core.builders.AchievementCaptureBuilder;

@Singleton
public class AchievementObserver extends LoginBaseObserver
{
	@Inject
	private ClientThread clientThread;
	@Inject
	private SwitchPredicate streams;
	@Inject
	private AchievementCatalogState primer;

	private final CompletionState<Integer> last = new CompletionState<>();

	@Override
	protected void onLoginScreen()
	{
		last.clear();
	}

	@Subscribe
	public void onRuneScapeProfileChanged(final RuneScapeProfileChanged event)
	{
		last.clear();
	}

	@Override
	protected void emitFreshSnapshot()
	{
		last.disarm();
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (!streams.allows(SwitchRegistry.COMBAT_ACHIEVEMENTS))
		{
			last.clear();
			return;
		}
		if (!isLoggedIn() || last.isArmed() || !primer.isCatalogLoaded())
		{
			return;
		}
		final Set<Integer> current = AchievementReader.readCompletedTaskIds(client);
		emitNewCompletions(current);
		batcher.enqueue(AchievementCaptureBuilder.build(current, primer.catalog()));
		last.arm();
	}

	@Subscribe
	public void onChatMessage(final ChatMessage event)
	{
		if (streams.allows(SwitchRegistry.COMBAT_ACHIEVEMENTS) && isCompletionMessage(event))
		{
			clientThread.invokeLater(this::detectAndEmitCompletions);
		}
	}

	private void detectAndEmitCompletions()
	{
		if (!last.hasReading() || !primer.isCatalogLoaded())
		{
			return;
		}
		final Set<Integer> current = AchievementReader.readCompletedTaskIds(client);
		if (emitNewCompletions(current))
		{
			batcher.enqueue(AchievementCaptureBuilder.build(current, primer.catalog()));
		}
	}

	private boolean emitNewCompletions(final Set<Integer> current)
	{
		int pointsBefore = primer.catalog().values().stream().filter(entry -> last.isComplete(entry.taskId))
		        .mapToInt(entry -> entry.points).sum();
		boolean any = false;
		for (final AchievementCatalogTypes entry : primer.catalog().values())
		{
			if (last.completes(entry.taskId, current.contains(entry.taskId)))
			{
				batcher.enqueue(new MessageTypes("combat_achievement_completed", "taskId", entry.taskId, "name", entry.name,
				        "tier", entry.tier, "taskType", entry.taskType, "points", entry.points, "bossId", entry.bossId,
				        "bossName", entry.bossName, "pointsBefore", pointsBefore));
				pointsBefore += entry.points;
				any = true;
			}
		}
		return any;
	}

	private static boolean isCompletionMessage(final ChatMessage event)
	{
		final ChatMessageType t = event.getType();
		if (t != ChatMessageType.GAMEMESSAGE && t != ChatMessageType.SPAM)
		{
			return false;
		}
		final String msg = event.getMessage();
		return msg != null && msg.contains(AchievementConstants.CHAT_COMPLETION_PREFIX)
		        && msg.contains(AchievementConstants.CHAT_COMPLETION_TASK_TOKEN);
	}
}
