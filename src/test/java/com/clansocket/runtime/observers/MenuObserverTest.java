/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.Test;

import com.clansocket.runtime.state.MenuState;

import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;

public class MenuObserverTest
{
	private static final int SWORD = 1277;
	private static final int SPADE = 952;
	private static final int WAVE = 5;
	private static final long RECENT_MS = 60_000L;

	private static void chooses(final GameObserverFixture plugin, final MenuAction action, final String target,
	        final int item)
	{
		plugin.posts(GameObserverFixture.clicked(action, "Use", target, item));
	}

	private static List<String> told(final GameObserverFixture plugin)
	{
		return plugin.sent("menu_action").stream()
		        .map(click -> click.get("targetKind") + " " + click.get("target") + " " + click.get("id"))
		        .collect(Collectors.toList());
	}

	@Test
	public void aClickOnTheWorldOrAnItemLeavesAndOneOnAPlayerStays()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.observes(MenuObserver.class);
			chooses(plugin, MenuAction.GAME_OBJECT_FIRST_OPTION, "<col=ffff>Door</col>", 0);
			chooses(plugin, MenuAction.NPC_SECOND_OPTION, "Banker", 0);
			chooses(plugin, MenuAction.CC_OP, "Sword", SWORD);
			chooses(plugin, MenuAction.PLAYER_FIRST_OPTION, "Planted Foe", 0);
			chooses(plugin, MenuAction.WALK, "", 0);
			assertEquals(List.of("GAME_OBJECT Door " + GameObserverFixture.CLICKED,
			        "NPC Banker " + GameObserverFixture.CLICKED, "ITEM Sword " + SWORD), told(plugin));
		}
	}

	@Test
	public void anEmoteAndADigLeaveWithWhatThePlayerChose()
	{
		final Map<String, Object> emote = Map.of("getType", MenuAction.CC_OP, "getOption", "Wave", "getTarget", "",
		        "getParam0", WAVE, "getParam1", InterfaceID.Emote.CONTENTS, "isItemOp", false);
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.observes(MenuObserver.class);
			plugin.posts(new MenuOptionClicked(GameObserverFixture.standsIn(MenuEntry.class,
			        (proxy, method, arguments) -> emote.getOrDefault(method.getName(),
			                method.getReturnType() == int.class ? 0 : null))));
			plugin.posts(GameObserverFixture.clicked(MenuAction.CC_OP, "Dig", "Spade", SPADE));
			assertEquals(List.of("EMOTE  " + WAVE, "ITEM Spade " + SPADE), told(plugin));
			assertEquals(List.of("Wave", "Dig"), plugin.sent("menu_action").stream().map(click -> click.get("option"))
			        .collect(Collectors.toList()));
		}
	}

	@Test
	public void aClosedSwitchSendsNoClickAndKeepsItAsTheCauseOfAChange()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.observes(MenuObserver.class);
			plugin.turns("streamMenuActions", false);
			chooses(plugin, MenuAction.NPC_FIRST_OPTION, "Banker", 0);
			assertEquals(List.of(), told(plugin));
			assertNotNull(plugin.part(MenuState.class).recentCause(RECENT_MS));
		}
	}
}
