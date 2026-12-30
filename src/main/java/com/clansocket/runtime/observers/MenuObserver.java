/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.MenuAction;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.BaseObserver;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.formatters.ChatFormatter;
import com.clansocket.runtime.state.MenuState;
import com.clansocket.core.constants.MenuConstants;

@Singleton
public class MenuObserver extends BaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private MenuState menuBuffer;

	@Subscribe
	public void onMenuOptionClicked(final MenuOptionClicked event)
	{
		menuBuffer.record(event);
		if (!streams.allows(SwitchRegistry.MENU_ACTIONS))
		{
			return;
		}
		final MenuAction action = event.getMenuAction();
		if (MenuConstants.TRACKED_ACTIONS.contains(action))
		{
			enqueue(event, action, event.getId(), targetKind(action.name()));
		} else if (event.isItemOp())
		{
			enqueue(event, action, event.getItemId(), MenuConstants.KIND_ITEM);
		} else if (action == MenuAction.CC_OP && event.getParam1() == InterfaceID.Emote.CONTENTS)
		{
			enqueue(event, action, event.getParam0(), MenuConstants.KIND_EMOTE);
		}
	}

	private void enqueue(final MenuOptionClicked event, final MenuAction action, final int id, final String kind)
	{
		batcher.enqueue(new MessageTypes("menu_action", "action", action.name(), "option", event.getMenuOption(), "target",
		        ChatFormatter.sanitize(event.getMenuTarget()), "id", id, "targetKind", kind));
	}

	private static String targetKind(final String actionName)
	{
		return MenuConstants.KIND_BY_PREFIX.entrySet().stream().filter(e -> actionName.startsWith(e.getKey()))
		        .map(Map.Entry::getValue).findFirst().orElse(null);
	}
}
