/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.ItemContainer;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.collections.IntegerCollection;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.ItemTypes;
import com.clansocket.core.types.ItemCauseTypes;
import com.clansocket.core.types.ItemDeltaTypes;
import com.clansocket.runtime.state.MenuState;
import com.clansocket.runtime.builders.ItemDeltaBuilder;
import com.clansocket.core.constants.ContainerConstants;
import com.clansocket.runtime.resolvers.ItemResolver;
import com.clansocket.runtime.builders.ItemCaptureBuilder;
import com.clansocket.core.types.ContainerTypes;

@Singleton
public class ContainerObserver extends LoginBaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private ItemResolver itemNames;
	@Inject
	private MenuState menuBuffer;

	private final Map<Integer, ContainerTypes> pending = new HashMap<>();
	private final Map<Integer, IntegerCollection> lastEmitted = new HashMap<>();
	private final Map<Integer, Long> lastEmittedHash = new HashMap<>();
	private boolean didInitialSnapshot;

	@Override
	protected void onLoginScreen()
	{
		lastEmitted.clear();
		lastEmittedHash.clear();
		pending.clear();
		itemNames.clear();
		didInitialSnapshot = false;
	}

	@Override
	protected void emitFreshSnapshot()
	{
		lastEmittedHash.clear();
		didInitialSnapshot = false;
	}

	@Override
	protected SwitchRegistry source()
	{
		return SwitchRegistry.INVENTORY;
	}

	@Subscribe
	public void onItemContainerChanged(final ItemContainerChanged event)
	{
		final String label = enabledLabel(event.getContainerId());
		final ItemContainer ic = label == null ? null : event.getItemContainer();
		if (ic != null)
		{
			pending.put(event.getContainerId(), ItemCaptureBuilder.rawSnapshot(label, ic));
		}
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (!streams.allows(source()))
		{
			lastEmitted.clear();
			lastEmittedHash.clear();
			pending.clear();
			return;
		}
		if (!didInitialSnapshot && isLoggedIn())
		{
			for (final int id : ContainerConstants.INITIAL_SNAPSHOT_IDS)
			{
				queueSnapshotIfPresent(id);
			}
			didInitialSnapshot = true;
		}
		for (final Map.Entry<Integer, ContainerTypes> entry : pending.entrySet())
		{
			flush(entry.getKey(), entry.getValue());
		}
		pending.clear();
	}

	private void queueSnapshotIfPresent(final int rawId)
	{
		final String label = enabledLabel(rawId);
		final ItemContainer ic = label == null ? null : client.getItemContainer(rawId);
		if (ic != null)
		{
			pending.put(rawId, ItemCaptureBuilder.rawSnapshot(label, ic));
		}
	}

	private void flush(final int rawId, final ContainerTypes p)
	{
		final long hash = ItemCaptureBuilder.rawHashLong(p.label, p.ids, p.qtys, p.slots);
		final Long previousHash = lastEmittedHash.get(rawId);
		if (previousHash != null && previousHash.longValue() == hash)
		{
			return;
		}
		final IntegerCollection current = ItemDeltaBuilder.rawIdQtyMap(p.ids, p.qtys);
		final IntegerCollection prev = lastEmitted.get(rawId);
		final List<ItemTypes> items = ItemCaptureBuilder.resolve(p, itemNames);
		batcher.enqueue(
		        new MessageTypes("container", "hash", Long.toHexString(hash), "containerLabel", p.label, "items", items));
		if (prev != null)
		{
			emitDelta(p.label, prev, current);
		}
		lastEmitted.put(rawId, current);
		lastEmittedHash.put(rawId, hash);
	}

	private void emitDelta(final String label, final IntegerCollection prev, final IntegerCollection current)
	{
		final List<ItemDeltaTypes> delta = ItemDeltaBuilder.compute(prev, current, itemNames);
		if (delta.isEmpty())
		{
			return;
		}
		final ItemCauseTypes cause = menuBuffer.recentCause(ContainerConstants.MENU_CAUSE_MS);
		batcher.enqueue(new MessageTypes("container_delta", "containerLabel", label, "changes",
		        Collections.unmodifiableList(delta), "cause", cause));
	}

	private String enabledLabel(final int containerId)
	{
		final String label = ContainerConstants.LABEL_BY_CONTAINER_ID.get(containerId);
		if (label == null)
		{
			return null;
		}
		if (!streams.allows(source()))
		{
			return null;
		}
		return label;
	}
}
