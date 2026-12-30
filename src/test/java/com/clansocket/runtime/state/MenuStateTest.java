/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import net.runelite.api.MenuAction;

import com.clansocket.core.types.ItemCauseTypes;

public class MenuStateTest
{
	private static final String PLANTED_NAME = "Planted Name";

	@Test
	public void clickOnAnotherPlayerCarriesNoName()
	{
		for (final MenuAction action : new MenuAction[] {MenuAction.PLAYER_FIRST_OPTION, MenuAction.PLAYER_EIGHTH_OPTION,
		        MenuAction.WIDGET_TARGET_ON_PLAYER})
		{
			for (final boolean onItem : new boolean[] {true, false})
			{
				final ItemCauseTypes cause = causeOf(action, "Trade with", PLANTED_NAME, onItem);
				assertEquals(action.name(), "", cause.target);
				assertEquals("Trade with", cause.option);
				assertEquals(action.name(), cause.action);
			}
		}
	}

	@Test
	public void clickOnANameInAListCarriesNoName()
	{
		for (final MenuAction action : new MenuAction[] {MenuAction.CC_OP, MenuAction.CC_OP_LOW_PRIORITY,
		        MenuAction.RUNELITE})
		{
			final ItemCauseTypes cause = causeOf(action, "Message", PLANTED_NAME, false);
			assertEquals(action.name(), "", cause.target);
			assertEquals("Message", cause.option);
		}
	}

	@Test
	public void clickOnAnItemOrInTheWorldKeepsItsTarget()
	{
		assertEquals("Shark", causeOf(MenuAction.CC_OP, "Eat", "Shark", true).target);
		assertEquals("Banker", causeOf(MenuAction.NPC_FIRST_OPTION, "Bank", "Banker", false).target);
		assertEquals("Oak tree", causeOf(MenuAction.GAME_OBJECT_FIRST_OPTION, "Chop down", "Oak tree", false).target);
		assertEquals("Coins", causeOf(MenuAction.GROUND_ITEM_THIRD_OPTION, "Take", "Coins", false).target);
	}

	@Test
	public void noClickIsNoCause()
	{
		assertNull(new MenuState().recentCause(1200L));
	}

	private static ItemCauseTypes causeOf(final MenuAction action, final String option, final String target,
	        final boolean onItem)
	{
		return MenuState.causeOf(new ItemCauseTypes(action.name(), option, target, 1), onItem);
	}
}
