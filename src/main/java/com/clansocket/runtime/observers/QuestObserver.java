/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.runtime.observers.CaptureTickObserver;
import com.clansocket.core.state.CompletionState;
import com.clansocket.core.state.TriggerState;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.QuestTypes;
import com.clansocket.core.constants.TickConstants;
import com.clansocket.runtime.readers.LocationReader;

@Singleton
public class QuestObserver extends CaptureTickObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private LocationReader locationContext;

	private final CompletionState<Quest> last = new CompletionState<>();
	private boolean dirty;

	public QuestObserver() {
		super(TickConstants.QUEST_WARMUP_TICKS);
	}

	@Override
	protected TriggerState state()
	{
		return last;
	}

	@Override
	protected boolean configAllows()
	{
		return streams.allows(SwitchRegistry.QUESTS);
	}

	@Subscribe
	public void onVarbitChanged(final VarbitChanged event)
	{
		dirty = true;
	}

	@Override
	protected void onDisallowedTick()
	{
		last.clear();
	}

	@Override
	protected void onArmedTick()
	{
		if (dirty)
		{
			readAll();
		}
	}

	@Override
	protected void buildAndEmit()
	{
		final List<QuestTypes> entries = readAll();
		final String hash = FingerprintHashing.ofMapped(entries, e -> new Object[]{e.id, e.state});
		batcher.enqueue(new MessageTypes("quests", "hash", hash, "quests", Collections.unmodifiableList(entries)));
	}

	private List<QuestTypes> readAll()
	{
		dirty = false;
		int completedBefore = (int) Arrays.stream(Quest.values()).filter(last::isComplete).count();
		final List<QuestTypes> entries = new ArrayList<>();
		for (final Quest q : Quest.values())
		{
			final QuestState current = q.getState(client);
			if (last.completes(q, current == QuestState.FINISHED))
			{
				tellCompletion(q, completedBefore);
				completedBefore++;
			}
			entries.add(new QuestTypes(q.getId(), q.name(), current.name()));
		}
		return entries;
	}

	private void tellCompletion(final Quest q, final int completedBefore)
	{
		batcher.enqueue(new MessageTypes("quest_completed", "id", q.getId(), "name", q.name(), "questsCompletedBefore",
		        completedBefore, "where", locationContext.capture()));
	}
}
