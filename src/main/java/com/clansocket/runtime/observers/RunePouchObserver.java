/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.events.VarbitChanged;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.runtime.observers.CaptureLatchObserver;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.RunePouchTypes;
import com.clansocket.core.constants.RunePouchConstants;
import com.clansocket.runtime.resolvers.ItemResolver;

@Singleton
public class RunePouchObserver extends CaptureLatchObserver<Long>
{
	@Inject
	private ItemResolver itemNames;
	@Inject
	private SwitchPredicate streams;

	@Override
	protected SwitchRegistry source()
	{
		return SwitchRegistry.RUNE_POUCH;
	}

	@Override
	protected void emitFreshSnapshot()
	{
		if (!streams.allows(source()))
		{
			return;
		}
		latch.reset();
		readAndEmit();
	}

	@Subscribe
	public void onVarbitChanged(final VarbitChanged event)
	{
		if (!streams.allows(source()))
		{
			return;
		}
		if (!RunePouchConstants.WATCHED.contains(event.getVarbitId()) || !isLoggedIn())
		{
			return;
		}
		readAndEmit();
	}

	private void readAndEmit()
	{
		final EnumComposition runeEnum = client.getEnum(EnumID.RUNEPOUCH_RUNE);
		if (runeEnum != null)
		{
			emitIfChanged(runeEnum);
		}
	}

	private void emitIfChanged(final EnumComposition runeEnum)
	{
		final int slotCount = RunePouchConstants.TYPE_VARBITS.length;
		final List<RunePouchTypes> slots = new ArrayList<>(slotCount);
		final long sig = collectSlots(runeEnum, slots, slotCount);
		if (!latch.update(sig))
		{
			return;
		}
		batcher.enqueue(
		        new MessageTypes("rune_pouch", "hash", Long.toHexString(sig), "slots", Collections.unmodifiableList(slots)));
	}

	private long collectSlots(final EnumComposition runeEnum, final List<RunePouchTypes> out, final int slotCount)
	{
		long sig = 1L;
		for (int i = 0; i < slotCount; i++)
		{
			sig = sig * FingerprintHashing.HASH_PRIME + client.getVarbitValue(RunePouchConstants.QTY_VARBITS[i]);
			sig = sig * FingerprintHashing.HASH_PRIME + client.getVarbitValue(RunePouchConstants.TYPE_VARBITS[i]);
			final RunePouchTypes slot = resolveSlot(runeEnum, i);
			if (slot != null)
			{
				out.add(slot);
			}
		}
		return sig;
	}

	private RunePouchTypes resolveSlot(final EnumComposition runeEnum, final int index)
	{
		final int qty = client.getVarbitValue(RunePouchConstants.QTY_VARBITS[index]);
		final int runeKey = client.getVarbitValue(RunePouchConstants.TYPE_VARBITS[index]);
		if (qty <= 0 || runeKey <= 0)
		{
			return null;
		}
		final int itemId = runeEnum.getIntValue(runeKey);
		if (itemId <= 0)
		{
			return null;
		}
		return new RunePouchTypes(index, itemId, qty, itemNames.resolve(itemId), itemNames.resolvePrice(itemId));
	}
}
