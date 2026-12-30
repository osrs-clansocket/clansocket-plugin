/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Map;

import com.clansocket.core.constants.AchievementConstants;
import com.clansocket.core.constants.CombatConstants;
import com.clansocket.core.constants.DiaryConstants;
import com.clansocket.core.constants.LogConstants;
import com.clansocket.core.constants.PetConstants;
import com.clansocket.core.constants.RunePouchConstants;
import com.clansocket.core.constants.SocketConstants;

import net.runelite.api.ChatMessageType;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.Item;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.Prayer;
import net.runelite.api.Quest;
import net.runelite.api.ScriptEvent;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.events.WorldChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

public final class SessionObserverFixture extends LoginObserverFixture
{
	private static final int CLUE = 2677;
	private static final int WAVE = 5;
	private static final Item COINS = new Item(995, 100);
	private static final Item MORE_COINS = new Item(995, 250);
	private static final Item SPADE = new Item(952, 1);

	public SessionObserverFixture(final String name, final long account, final Beat beat)
	{
		super(name, account, beat);
		game.names(CLUE, "Clue scroll (easy)");
		for (final int pet : PetConstants.allIds())
		{
			game.names(pet, "Trial pet " + pet);
		}
	}

	public void plays() throws Exception
	{
		trains();
		fights();
		carries();
		banks();
		collects();
		completes();
		talksAndClicks();
		travels();
		dies();
		hidesItsPlaceAndItems();
	}

	private void trains() throws Exception
	{
		final int before = player.level(Skill.ATTACK);
		for (final int level : new int[] {before, before + 1})
		{
			player.experience.put(Skill.ATTACK, player.experience(Skill.ATTACK) + 100);
			player.levels.put(Skill.ATTACK, level);
			game.posts(new StatChanged(Skill.ATTACK, player.experience(Skill.ATTACK), level, level));
			ticks(1);
		}
	}

	private void fights() throws Exception
	{
		final NPC foe = PlayerObserverFixture.held(NPC.class, Map.of("getId", PlayerObserverFixture.FOE, "getName",
		        "Trial Beast", "getCombatLevel", PlayerObserverFixture.FOE_LEVEL));
		final Hitsplat splat = PlayerObserverFixture.held(Hitsplat.class, Map.of("getAmount", 7, "isMine", true));
		game.posts(new InteractingChanged(player.self, foe));
		final HitsplatApplied dealt = new HitsplatApplied();
		dealt.setActor(foe);
		dealt.setHitsplat(splat);
		game.posts(dealt);
		final HitsplatApplied taken = new HitsplatApplied();
		taken.setActor(player.self);
		taken.setHitsplat(splat);
		game.posts(taken);
		player.boosted.put(Skill.HITPOINTS, 40);
		changes(player.varbits, Prayer.PROTECT_FROM_MELEE.getVarbit(), 1);
		changes(player.varps, VarPlayerID.POISON, 5);
		player.varps.put(VarPlayerID.SLAYER_COUNT_ORIGINAL, 120);
		player.varps.put(VarPlayerID.SLAYER_TARGET, 5);
		player.varps.put(VarPlayerID.SLAYER_AREA, 3);
		player.varbits.put(VarbitID.SLAYER_MASTER, 8);
		changes(player.varps, VarPlayerID.SLAYER_COUNT, 30);
		loots();
	}

	private void carries() throws Exception
	{
		holds(COINS, SPADE);
		game.posts(GameObserverFixture.clicked(MenuAction.CC_OP, "Take", "Coins", COINS.getId()));
		holds(MORE_COINS, SPADE);
		player.varbits.put(RunePouchConstants.TYPE_VARBITS[0], 4);
		changes(player.varbits, RunePouchConstants.QTY_VARBITS[0], 1000);
	}

	private void banks() throws Exception
	{
		final WidgetLoaded opened = new WidgetLoaded();
		opened.setGroupId(InterfaceID.BANKMAIN);
		game.posts(opened);
		game.posts(new ItemContainerChanged(InventoryID.BANK, PlayerObserverFixture.holding(COINS)));
		ticks(1);
		player.containers.put(InventoryID.BANK, new Item[] {MORE_COINS});
		game.posts(new WidgetClosed(InterfaceID.BANKMAIN, 0, true));
		ticks(1);
	}

	private void collects() throws Exception
	{
		player.varbits.put(VarbitID.OPTION_COLLECTION_NEW_ITEM, LogConstants.NOTICE_CHAT_ALONE);
		says(ChatMessageType.GAMEMESSAGE, "", LogConstants.CHAT_PREFIX + "Trial sword");
		says(ChatMessageType.GAMEMESSAGE, "", PetConstants.PET_FOLLOWING);
		says(ChatMessageType.GAMEMESSAGE, "", PetConstants.UNTRADEABLE_DROP_PREFIX + "Trial pet "
		        + PetConstants.allIds().iterator().next());
		game.posts(GameObserverFixture.clicked(MenuAction.CC_OP, "Read", "Clue scroll (easy)", CLUE));
		says(ChatMessageType.GAMEMESSAGE, "", "You have completed 1,203 easy Treasure Trails.");
		final ScriptPreFired row = new ScriptPreFired(LogConstants.ITEM_SCRIPT_ID);
		row.setScriptEvent(PlayerObserverFixture.held(ScriptEvent.class,
		        Map.of("getArguments", new Object[] {LogConstants.ITEM_SCRIPT_ID, COINS.getId(), 1})));
		game.posts(row);
		ticks(LogConstants.FLUSH_QUIESCENCE_TICKS + 1);
	}

	private void completes() throws Exception
	{
		changes(player.varbits, DiaryConstants.ALL[0].varbit, 1);
		player.finished.add(Quest.values()[0].getId());
		changes(player.varbits, VarbitID.FARMING_TRANSMIT_A, 3);
		player.varps.put(AchievementConstants.COMPLETION_VARP_IDS[0], 1 << 1);
		says(ChatMessageType.GAMEMESSAGE, "", AchievementConstants.CHAT_COMPLETION_PREFIX + " an easy "
		        + AchievementConstants.CHAT_COMPLETION_TASK_TOKEN);
	}

	private void talksAndClicks() throws Exception
	{
		says(ChatMessageType.CLAN_CHAT, "Other Member", "hello");
		final Map<String, Object> emote = Map.of("getType", MenuAction.CC_OP, "getOption", "Wave", "getTarget", "",
		        "getParam0", WAVE, "getParam1", InterfaceID.Emote.CONTENTS);
		game.posts(new MenuOptionClicked(PlayerObserverFixture.held(MenuEntry.class, emote)));
		game.posts(GameObserverFixture.clicked(MenuAction.CC_OP, "Dig", "Spade", SPADE.getId()));
		ticks(1);
	}

	private void travels() throws Exception
	{
		player.isAboard = true;
		ticks(1);
		player.isAboard = false;
		turnsTo(GameState.HOPPING);
		player.world++;
		game.posts(new WorldChanged());
		turnsTo(GameState.LOGGED_IN);
		ticks(SETTLED_TICKS);
	}

	private void dies() throws Exception
	{
		game.posts(new ActorDeath(player.self));
		ticks(1);
		player.place = new WorldPoint(2964, 3378, 0);
		ticks(CombatConstants.RESPAWN_STABLE_TICKS + 1);
	}

	private void hidesItsPlaceAndItems() throws Exception
	{
		game.turns(SocketConstants.CONFIG_KEY_STREAM_LOCATION, false);
		game.turns("streamInventory", false);
		player.place = new WorldPoint(3300, 3300, 0);
		loots();
		holds(SPADE);
	}
}
