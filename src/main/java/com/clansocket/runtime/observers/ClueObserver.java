/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Locale;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.events.MenuOptionClicked;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.BaseObserver;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.resolvers.ItemResolver;
import com.clansocket.runtime.readers.LocationReader;
import com.clansocket.core.constants.ClueConstants;

@Singleton
public class ClueObserver extends BaseObserver
{
	private static final String[] CLUE_PREFIXES = {ClueConstants.CLUE_ITEM_PREFIX_CLUE,
	        ClueConstants.CLUE_ITEM_PREFIX_CHALLENGE, ClueConstants.CLUE_ITEM_PREFIX_TREASURE};

	@Inject
	private ItemResolver itemNames;
	@Inject
	private SwitchPredicate streams;
	@Inject
	private LocationReader locationContext;

	@Subscribe
	public void onMenuOptionClicked(final MenuOptionClicked event)
	{
		if (!streams.allows(SwitchRegistry.CLUES) || !ClueConstants.CLUE_MENU_READ.equals(event.getMenuOption()))
		{
			return;
		}
		final int itemId = event.getItemId();
		if (itemId <= 0)
		{
			return;
		}
		final String name = itemNames.resolve(itemId);
		if (name == null)
		{
			return;
		}
		final String tier = extractTier(name);
		if (tier == null)
		{
			return;
		}
		batcher.enqueue(new MessageTypes("clue_opened", "tier", tier.toUpperCase(Locale.ROOT), "itemId", itemId, "itemName",
		        name, "where", locationContext.capture()));
	}

	private static String extractTier(final String name)
	{
		for (final String prefix : CLUE_PREFIXES)
		{
			if (!name.startsWith(prefix))
			{
				continue;
			}
			final int end = name.indexOf(')', prefix.length());
			if (end < 0)
			{
				continue;
			}
			final String tier = name.substring(prefix.length(), end);
			if (ClueConstants.CLUE_TIERS.contains(tier))
			{
				return tier;
			}
		}
		return null;
	}
}
