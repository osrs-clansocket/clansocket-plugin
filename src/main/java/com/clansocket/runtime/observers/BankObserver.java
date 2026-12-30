/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Collections;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.ItemContainer;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.collections.IntegerCollection;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.ItemTypes;
import com.clansocket.core.types.ItemDeltaTypes;
import com.clansocket.runtime.readers.LocationReader;
import com.clansocket.core.rules.ItemRule;
import com.clansocket.runtime.builders.ItemDeltaBuilder;
import com.clansocket.core.constants.ContainerConstants;
import com.clansocket.runtime.resolvers.ItemResolver;
import com.clansocket.runtime.builders.ItemCaptureBuilder;

@Singleton
public class BankObserver extends LoginBaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private ItemResolver itemNames;
	@Inject
	private LocationReader locationContext;

	private boolean bankOpen;
	private boolean openEventEmitted;
	private long openedAtMs;
	private IntegerCollection openQtyMap;
	private MessageTypes lastSnapshot;

	@Override
	protected void onLoginScreen()
	{
		resetSession();
		lastSnapshot = null;
	}

	public void offerLastSnapshot()
	{
		if (lastSnapshot != null)
		{
			batcher.offerToGrant(lastSnapshot);
		}
	}

	@Subscribe
	public void onWidgetLoaded(final WidgetLoaded event)
	{
		if (event.getGroupId() != InterfaceID.BANKMAIN || !streams.allows(SwitchRegistry.BANK))
		{
			return;
		}
		bankOpen = true;
		openEventEmitted = false;
		openedAtMs = System.currentTimeMillis();
	}

	@Subscribe
	public void onWidgetClosed(final WidgetClosed event)
	{
		if (event.getGroupId() != InterfaceID.BANKMAIN || !bankOpen)
		{
			return;
		}
		if (streams.allows(SwitchRegistry.BANK) && openEventEmitted)
		{
			emitCloseFromCurrentState();
		}
		resetSession();
	}

	@Subscribe
	public void onItemContainerChanged(final ItemContainerChanged event)
	{
		if (event.getContainerId() != InventoryID.BANK || !bankOpen || !streams.allows(SwitchRegistry.BANK) || openEventEmitted)
		{
			return;
		}
		final ItemContainer ic = event.getItemContainer();
		if (ic == null)
		{
			return;
		}
		final List<ItemTypes> snap = ItemCaptureBuilder.fromContainer(ic, itemNames, bankTabBoundaries());
		openQtyMap = toQtyMap(snap);
		lastSnapshot = new MessageTypes("bank_open", "hash", ItemCaptureBuilder.hashByIdQty(snap), "items", snap);
		batcher.enqueue(lastSnapshot);
		openEventEmitted = true;
	}

	private void emitCloseFromCurrentState()
	{
		final ItemContainer ic = client.getItemContainer(InventoryID.BANK);
		if (ic == null)
		{
			return;
		}
		final List<ItemTypes> snap = ItemCaptureBuilder.fromContainer(ic, itemNames, bankTabBoundaries());
		final List<ItemDeltaTypes> changes = openQtyMap == null
		        ? Collections.emptyList()
		        : ItemDeltaBuilder.compute(openQtyMap, toQtyMap(snap), itemNames);
		final long netValue = ItemRule.sumGp(changes, c -> c.qty, c -> c.price);
		final long bankValue = ItemRule.sumGp(snap, it -> it.qty, it -> it.price);
		lastSnapshot = new MessageTypes("bank_close", "hash", ItemCaptureBuilder.hashByIdQty(snap), "items", snap, "changes",
		        changes, "durationMs", System.currentTimeMillis() - openedAtMs, "netValue", netValue, "bankValue",
		        bankValue, "where", locationContext.capture());
		batcher.enqueue(lastSnapshot);
	}

	private int[] bankTabBoundaries()
	{
		final int[] boundaries = new int[ContainerConstants.BANK_TAB_COUNT];
		int cum = 0;
		for (int t = 0; t < boundaries.length; t++)
		{
			cum += client.getVarbitValue(VarbitID.BANK_TAB_1 + t);
			boundaries[t] = cum;
		}
		return boundaries;
	}

	private static IntegerCollection toQtyMap(final List<ItemTypes> items)
	{
		final IntegerCollection map = new IntegerCollection(items.size(), 0);
		for (final ItemTypes it : items)
		{
			map.put(it.id, map.get(it.id) + it.qty);
		}
		return map;
	}

	private void resetSession()
	{
		bankOpen = false;
		openEventEmitted = false;
		openedAtMs = 0;
		openQtyMap = null;
	}
}
