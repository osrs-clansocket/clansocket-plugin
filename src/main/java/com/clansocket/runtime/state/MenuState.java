/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import javax.inject.Singleton;

import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.widgets.Widget;

import com.clansocket.core.constants.MenuConstants;
import com.clansocket.core.types.ItemCauseTypes;

@Singleton
public final class MenuState
{
	private volatile ItemCauseTypes last;
	private volatile long lastAtMs;

	public void record(final MenuOptionClicked event)
	{
		final Widget widget = event.getWidget();
		final boolean onItem = event.getItemId() > 0 || (widget != null && widget.getItemId() > 0);
		this.last = causeOf(new ItemCauseTypes(event.getMenuAction().name(), event.getMenuOption(), event.getMenuTarget(),
		        event.getId()), onItem);
		this.lastAtMs = System.currentTimeMillis();
	}

	public ItemCauseTypes recentCause(final long maxAgeMs)
	{
		final ItemCauseTypes cause = last;
		return cause == null || (System.currentTimeMillis() - lastAtMs) > maxAgeMs ? null : cause;
	}

	static ItemCauseTypes causeOf(final ItemCauseTypes click, final boolean onItem)
	{
		final boolean kept = !click.action.contains(MenuConstants.PLAYER_ACTION)
		        && (onItem || MenuConstants.WORLD_ACTIONS.stream().anyMatch(click.action::contains));
		return kept ? click : new ItemCauseTypes(click.action, click.option, "", click.id);
	}
}
