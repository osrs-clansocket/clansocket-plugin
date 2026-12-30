/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Set;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.ChatBaseObserver;
import com.clansocket.core.types.InteractionTypes;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.state.InteractionState;
import com.clansocket.runtime.readers.LocationReader;
import com.clansocket.core.constants.LogConstants;
import com.clansocket.core.parsers.LogParser;
import com.clansocket.core.constants.PetConstants;
import com.clansocket.runtime.readers.PetContainerReader;
import com.clansocket.runtime.resolvers.PetNameResolver;
import com.clansocket.core.rules.PetTriggerRule;

@Singleton
public class PetObserver extends ChatBaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private LocationReader locationContext;
	@Inject
	private PetNameResolver petNameResolver;
	@Inject
	private InteractionState interactionState;

	private String pendingTrigger;
	private String pendingMessage;
	private Set<Integer> preTriggerPets;
	private int pendingTriggerTick;

	@Override
	protected void handleGameChat(final String text)
	{
		if (!streams.allows(SwitchRegistry.PET_DROPS))
		{
			return;
		}
		if (pendingTrigger != null && (tryConsumeUntradeableDrop(text) || tryConsumeCollectionLogPet(text)))
		{
			return;
		}
		final String trigger = PetTriggerRule.classify(text);
		if (trigger == null)
		{
			return;
		}
		pendingTrigger = trigger;
		pendingMessage = text;
		pendingTriggerTick = client.getTickCount();
		preTriggerPets = PetContainerReader.snapshot(client);
	}

	private boolean tryConsumeUntradeableDrop(final String text)
	{
		final int idx = text.indexOf(PetConstants.UNTRADEABLE_DROP_PREFIX);
		if (idx < 0)
		{
			return false;
		}
		final String name = text.substring(idx + PetConstants.UNTRADEABLE_DROP_PREFIX.length()).trim();
		if (name.isEmpty())
		{
			return false;
		}
		flush(name, petNameResolver.resolve(name));
		return true;
	}

	private boolean tryConsumeCollectionLogPet(final String text)
	{
		final String name = LogParser.itemName(text, LogConstants.CHAT_PREFIX);
		if (name == null)
		{
			return false;
		}
		final Integer id = petNameResolver.resolve(name);
		if (id == null)
		{
			return false;
		}
		flush(name, id);
		return true;
	}

	@Subscribe
	public void onItemContainerChanged(final ItemContainerChanged event)
	{
		if (pendingTrigger == null || event.getContainerId() != InventoryID.INV)
		{
			return;
		}
		final ItemContainer container = event.getItemContainer();
		if (container != null)
		{
			findNewPet(container);
		}
	}

	private void findNewPet(final ItemContainer container)
	{
		for (final Item item : container.getItems())
		{
			if (item == null)
			{
				continue;
			}
			final int id = item.getId();
			if (!PetConstants.isPet(id) || preTriggerPets != null && preTriggerPets.contains(id))
			{
				continue;
			}
			flush(petNameResolver.resolveName(id), id);
			return;
		}
	}

	@Subscribe
	public void onGameTick(final GameTick event)
	{
		if (pendingTrigger != null
		        && client.getTickCount() - pendingTriggerTick > PetConstants.PET_PENDING_TIMEOUT_TICKS)
		{
			flush(null, null);
		}
	}

	@Subscribe
	public void onGameStateChanged(final GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			forget();
		}
	}

	private void forget()
	{
		pendingTrigger = pendingMessage = null;
		preTriggerPets = null;
	}

	private void flush(final String petName, final Integer petItemId)
	{
		final InteractionTypes source = interactionState.last();
		batcher.enqueue(new MessageTypes("pet_drop", "trigger", pendingTrigger, "message", pendingMessage, "petName",
		        petName, "petItemId", petItemId, "where", locationContext.capture(), "sourceKind", source.kind,
		        "sourceId", source.id, "sourceName", source.name));
		forget();
	}
}
