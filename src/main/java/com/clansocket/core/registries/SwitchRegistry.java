/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.registries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import net.runelite.api.gameval.SpriteID;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;

public final class SwitchRegistry
{
	private static final List<SwitchRegistry> DECLARED = new ArrayList<>();

	public static final SwitchRegistry SKILLS_SNAPSHOT = new SwitchRegistry("Skills snapshot",
	        SocketConfig::streamSkillsSnapshot, "streamSkillsSnapshot", SpriteID.SideIcons.STATS, "stats");
	public static final SwitchRegistry XP_GAINS = new SwitchRegistry("XP gains", SocketConfig::streamXpGains,
	        "streamXpGains", SpriteID.OrbXp.ORB, "xp_gained");
	public static final SwitchRegistry LEVEL_UPS = new SwitchRegistry("Level-ups", SocketConfig::streamLevelUps,
	        "streamLevelUps", SpriteID.Staticons2.TOTAL, "level_up");
	public static final SwitchRegistry COMBAT = new SwitchRegistry("Combat", SocketConfig::streamCombat, "streamCombat",
	        SpriteID.SideIcons.COMBAT, "damage_dealt", "damage_taken", "interacting");
	public static final SwitchRegistry DEATH = new SwitchRegistry("Death", SocketConfig::streamDeath, "streamDeath",
	        SpriteID.ICON_SKULL, "death");
	public static final SwitchRegistry SLAYER = new SwitchRegistry("Slayer", SocketConfig::streamSlayer, "streamSlayer",
	        SpriteID.Staticons2.SLAYER, "slayer");
	public static final SwitchRegistry VITALS = new SwitchRegistry("Vitals", SocketConfig::streamVitals, "streamVitals",
	        SpriteID.OrbIcon.HITPOINTS, "vitals");
	public static final SwitchRegistry PRAYER = new SwitchRegistry("Prayer", SocketConfig::streamPrayer, "streamPrayer",
	        SpriteID.OrbIcon.PRAYER, "prayers");
	public static final SwitchRegistry BOOSTS = new SwitchRegistry("Stat boosts", SocketConfig::streamBoosts,
	        "streamBoosts", SpriteID.Staticons2.UNKNOWN_EMPTY_VIAL, "boosts");
	public static final SwitchRegistry STATUS_EFFECTS = new SwitchRegistry("Status effects",
	        SocketConfig::streamStatusEffects, "streamStatusEffects", SpriteID.IconBuffbar32x32._0, "status_effect");
	public static final SwitchRegistry LOCATION = new SwitchRegistry("Location", SocketConfig::streamLocation,
	        "streamLocation", SpriteID.WorldmapIcon.PLANET, "location", "world_hop");
	public static final SwitchRegistry INVENTORY = new SwitchRegistry("Inventory", SocketConfig::streamInventory,
	        "streamInventory", SpriteID.SideIcons.INVENTORY, "container", "container_delta");
	public static final SwitchRegistry BANK = new SwitchRegistry("Bank", SocketConfig::streamBank, "streamBank",
	        SpriteID.Mapfunction.BANK, "bank_open", "bank_close");
	public static final SwitchRegistry RUNE_POUCH = new SwitchRegistry("Rune pouch", SocketConfig::streamRunePouch,
	        "streamRunePouch", SpriteID.IconRune32x32._0, "rune_pouch");
	public static final SwitchRegistry LOOT = new SwitchRegistry("Loot", SocketConfig::streamLoot, "streamLoot",
	        SpriteID.IconTrackerLoot01_30x30._0, "loot");
	public static final SwitchRegistry PET_DROPS = new SwitchRegistry("Pet drops", SocketConfig::streamPetDrops,
	        "streamPetDrops", SpriteID.OptionsIcons.FINGER_POINTING_AT_PET, "pet_drop");
	public static final SwitchRegistry QUESTS = new SwitchRegistry("Quests", SocketConfig::streamQuests, "streamQuests",
	        SpriteID.SideIcons.QUEST, "quests", "quest_completed");
	public static final SwitchRegistry DIARIES = new SwitchRegistry("Diaries", SocketConfig::streamDiaries, "streamDiaries",
	        SpriteID.SideIcons.ACHIEVEMENT_DIARIES, "diaries", "diary_completed");
	public static final SwitchRegistry CLUES = new SwitchRegistry("Clues", SocketConfig::streamClues, "streamClues",
	        SpriteID.OptionsIcons.SCROLL, "clue_completed", "clue_opened");
	public static final SwitchRegistry COLLECTION_LOG = new SwitchRegistry("Collection log",
	        SocketConfig::streamCollectionLog, "streamCollectionLog",
	        SpriteID.SideiconsInterface.CHARACTER_SUMMARY, "collection_log_entry", "collection_log_snapshot");
	public static final SwitchRegistry COMBAT_ACHIEVEMENTS = new SwitchRegistry("Combat achievements",
	        SocketConfig::streamCombatAchievements, "streamCombatAchievements", SpriteID.CaTierSwordsSmall._0,
	        "combat_achievements_catalog", "combat_achievements_snapshot", "combat_achievement_completed");
	public static final SwitchRegistry CLAN_CHAT = new SwitchRegistry("Clan chat", SocketConfig::sendClanChat,
	        "sendClanChat", SpriteID.SideiconsInterface.CLAN, "chat");
	public static final SwitchRegistry MENU_ACTIONS = new SwitchRegistry("Menu actions", SocketConfig::streamMenuActions,
	        "streamMenuActions", SpriteID.OptionsIcons.FINGER_POINTING_AT_MENU, "menu_action");
	public static final SwitchRegistry FARMING = new SwitchRegistry("Farming patches", SocketConfig::streamFarming,
	        "streamFarming", SpriteID.Staticons2.FARMING, "farming_patch");

	public static final List<SwitchRegistry> ALL = List.copyOf(DECLARED);
	private static final Set<String> UNSWITCHED = Set.of(SocketConstants.EVENT_IDENTITY,
	        SocketConstants.EVENT_LOGIN_STATE, SocketConstants.EVENT_CLAN_ROSTER, SocketConstants.EVENT_CLAN_TITLES);
	private static final Map<String, SwitchRegistry> BY_CONFIG_KEY = ALL.stream()
	        .collect(Collectors.toMap(SwitchRegistry::configKey, Function.identity()));
	private static final Map<String, SwitchRegistry> BY_MESSAGE = byMessages();

	private final String displayName;
	private final Function<SocketConfig, Boolean> getter;
	private final String configKey;
	private final int spriteId;
	private final int ordinal;
	private final List<String> messages;

	private SwitchRegistry(final String displayName, final Function<SocketConfig, Boolean> getter,
	        final String configKey, final int spriteId, final String... messages) {
		this.displayName = displayName;
		this.getter = getter;
		this.configKey = configKey;
		this.spriteId = spriteId;
		this.ordinal = DECLARED.size();
		this.messages = List.of(messages);
		DECLARED.add(this);
	}

	private static Map<String, SwitchRegistry> byMessages()
	{
		final Map<String, SwitchRegistry> held = new HashMap<>();
		for (final SwitchRegistry gate : ALL)
		{
			gate.messages.forEach(message -> held.put(message, gate));
		}
		return held;
	}

	public static Optional<SwitchRegistry> byMessage(final String type)
	{
		return Optional.ofNullable(BY_MESSAGE.get(type));
	}

	public static boolean declares(final String type)
	{
		return BY_MESSAGE.containsKey(type) || UNSWITCHED.contains(type);
	}

	public static Optional<SwitchRegistry> byConfigKey(final String key)
	{
		return Optional.ofNullable(BY_CONFIG_KEY.get(key));
	}

	public String displayName()
	{
		return displayName;
	}

	public String configKey()
	{
		return configKey;
	}

	public int spriteId()
	{
		return spriteId;
	}

	public int ordinal()
	{
		return ordinal;
	}

	public boolean isEnabled(final SocketConfig config)
	{
		return Boolean.TRUE.equals(getter.apply(config));
	}
}
