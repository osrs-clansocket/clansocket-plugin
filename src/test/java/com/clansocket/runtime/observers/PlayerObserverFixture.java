/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.clansocket.core.constants.AchievementConstants;
import com.clansocket.core.constants.CombatConstants;

import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.StructComposition;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldType;
import net.runelite.api.WorldView;
import net.runelite.api.clan.ClanChannel;
import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanRank;
import net.runelite.api.clan.ClanSettings;
import net.runelite.api.clan.ClanTitle;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.VarClientID;

final class PlayerObserverFixture
{
	static final String CLAN = "Trial Clan";
	static final int FOE = 77;
	static final int FOE_LEVEL = 90;
	private static final int SEA = -1;
	private static final int BOAT = 5;
	private static final int TILE = 128;
	private static final int LEVEL = 50;
	private static final int EXPERIENCE = 101_333;
	private static final int FULL_ENERGY = 10_000;
	private static final int WEIGHT = 12;
	private static final int FIRST_RUNE = 550;
	private static final int STYLES = 90;
	private static final int STYLE = 91;
	private static final int FIRST_TASK = 1001;
	private static final int TASKS = 4;
	private static final int TASK_ROW = 11;
	private static final int AREA_ROW = 22;
	private static final int DONE = 2;
	private static final int[] NOTHING = {};

	final Map<Object, Integer> varps = new HashMap<>();
	final Map<Object, Integer> varbits = new HashMap<>();
	final Map<Object, Item[]> containers = new HashMap<>();
	final Map<Skill, Integer> experience = new EnumMap<>(Skill.class);
	final Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
	final Map<Skill, Integer> boosted = new EnumMap<>(Skill.class);
	final Set<Object> finished = new HashSet<>();
	final Player self;
	WorldPoint place = new WorldPoint(3200, 3200, 0);
	int world = 301;
	int tick;
	boolean isAboard;
	private final int[] script = new int[1];

	PlayerObserverFixture(final String name)
	{
		final WorldView deck = held(WorldView.class, Map.of("getId", BOAT));
		self = GameObserverFixture.standsIn(Player.class, (proxy, method, arguments) ->
		{
			switch (method.getName())
			{
				case "getName" :
					return name;
				case "getWorldLocation" :
					return place;
				case "getWorldView" :
					return isAboard ? deck : null;
				case "getLocalLocation" :
					return new LocalPoint(TILE, TILE, isAboard ? BOAT : SEA);
				default :
					return null;
			}
		});
	}

	static <T> T held(final Class<T> type, final Map<String, Object> answers)
	{
		return GameObserverFixture.standsIn(type, (proxy, method, arguments) -> answers.getOrDefault(method.getName(),
		        method.getReturnType() == int.class ? 0 : method.getReturnType() == boolean.class ? false : null));
	}

	static ItemContainer holding(final Item... items)
	{
		return held(ItemContainer.class, Map.of("getItems", items));
	}

	static NPCComposition foe()
	{
		return held(NPCComposition.class, Map.of("getId", FOE, "getName", "Trial Beast", "getCombatLevel", FOE_LEVEL));
	}

	void standsIn(final GameObserverFixture game, final long account)
	{
		game.answers("getLocalPlayer", arguments -> self);
		game.answers("getAccountHash", arguments -> account);
		game.answers("getWorld", arguments -> world);
		game.answers("getWorldType", arguments -> EnumSet.of(WorldType.MEMBERS));
		game.answers("getTickCount", arguments -> tick);
		game.answers("getEnergy", arguments -> FULL_ENERGY);
		game.answers("getWeight", arguments -> WEIGHT);
		game.answers("getVarpValue", arguments -> varps.getOrDefault(arguments[0], 0));
		game.answers("getVarbitValue", arguments -> varbits.getOrDefault(arguments[0], 0));
		game.answers("getSkillExperience", arguments -> experience.getOrDefault(arguments[0], EXPERIENCE));
		game.answers("getRealSkillLevel", arguments -> level((Skill) arguments[0]));
		game.answers("getBoostedSkillLevel",
		        arguments -> boosted.getOrDefault(arguments[0], level((Skill) arguments[0])));
		game.answers("getItemContainer", arguments -> containers.containsKey(arguments[0])
		        ? holding(containers.get(arguments[0]))
		        : null);
		game.answers("getVarcStrValue", arguments -> VarClientID.NOTIFICATION_TITLE == (int) arguments[0]
		        ? "Collection log"
		        : "New item: Trial shield");
		game.answers("getNpcDefinition", arguments -> foe());
		answersTables(game);
		answersClan(game);
		answersSea(game);
	}

	int level(final Skill skill)
	{
		return levels.getOrDefault(skill, LEVEL);
	}

	int experience(final Skill skill)
	{
		return experience.getOrDefault(skill, EXPERIENCE);
	}

	private void answersTables(final GameObserverFixture game)
	{
		game.answers("getEnum", arguments -> enumOf((int) arguments[0]));
		game.answers("getStructComposition", arguments -> struct((int) arguments[0]));
		game.answers("getDBRowsByValue",
		        arguments -> List.of(arguments[0].equals(DBTableID.SlayerTask.ID) ? TASK_ROW : AREA_ROW));
		game.answers("getDBTableField",
		        arguments -> new Object[] {arguments[0].equals(TASK_ROW) ? "Trial beasts" : "Trial isle"});
		game.answers("getIntStack", arguments -> script);
		game.answers("runScript", arguments ->
		{
			final Object[] called = (Object[]) arguments[0];
			if (called[0].equals(ScriptID.QUEST_STATUS_GET))
			{
				script[0] = finished.contains(called[1]) ? DONE : 1;
			}
			return null;
		});
	}

	private static EnumComposition enumOf(final int id)
	{
		return GameObserverFixture.standsIn(EnumComposition.class, (proxy, method, arguments) ->
		{
			switch (method.getName())
			{
				case "getIntValue" :
					return id == EnumID.RUNEPOUCH_RUNE ? FIRST_RUNE + (int) arguments[0] : STYLES;
				case "getIntVals" :
					return id == STYLES
					        ? new int[] {STYLE}
					        : id == AchievementConstants.TIER_ENUM_IDS[0]
					                ? new int[] {FIRST_TASK, FIRST_TASK + 1, FIRST_TASK + 2, FIRST_TASK + TASKS - 1}
					                : NOTHING;
				default :
					return "Trial Boss";
			}
		});
	}

	private static StructComposition struct(final int id)
	{
		return GameObserverFixture.standsIn(StructComposition.class, (proxy, method, arguments) ->
		{
			if ("getStringValue".equals(method.getName()))
			{
				return id == STYLE ? CombatConstants.STYLE_NAME_RANGING : "Trial task " + (id - FIRST_TASK);
			}
			return arguments != null && arguments[0].equals(AchievementConstants.STRUCT_PARAM_TASK_ID)
			        ? id - FIRST_TASK
			        : 1;
		});
	}

	private void answersClan(final GameObserverFixture game)
	{
		final ClanMember me = held(ClanMember.class, Map.of("getName", self.getName(), "getRank", ClanRank.OWNER,
		        "getJoinDate", LocalDate.of(2026, 1, 1)));
		final ClanMember other = held(ClanMember.class, Map.of("getName", "Other Member", "getRank", new ClanRank(10)));
		final ClanSettings clan = GameObserverFixture.standsIn(ClanSettings.class, (proxy, method, arguments) ->
		{
			switch (method.getName())
			{
				case "getName" :
					return CLAN;
				case "getMembers" :
					return Arrays.asList(me, other);
				case "findMember" :
					return self.getName().equals(arguments[0]) ? me : null;
				default :
					return ClanRank.OWNER.equals(arguments[0]) ? new ClanTitle(1, "Owner") : null;
			}
		});
		final ClanChannel channel = held(ClanChannel.class, Map.of("getName", CLAN, "getMembers", List.of()));
		game.answers("getClanSettings", arguments -> clan);
		game.answers("getClanChannel", arguments -> channel);
	}

	private static void answersSea(final GameObserverFixture game)
	{
		final WorldEntity boat = held(WorldEntity.class,
		        Map.of("transformToMainWorld", new LocalPoint(10 * TILE, 20 * TILE, SEA)));
		final IndexedObjectSet<?> boats = GameObserverFixture.standsIn(IndexedObjectSet.class,
		        (proxy, method, arguments) -> "byIndex".equals(method.getName()) && arguments[0].equals(BOAT) ? boat : null);
		final Scene scene = held(Scene.class, Map.of("getBaseX", 3000, "getBaseY", 3100));
		final WorldView sea = held(WorldView.class,
		        Map.of("getScene", scene, "worldEntities", boats, "isTopLevel", true, "getId", SEA));
		game.answers("getTopLevelWorldView", arguments -> sea);
	}
}
