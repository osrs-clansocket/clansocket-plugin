/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.constants.TickConstants;
import com.clansocket.core.types.BoostTypes;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.PrayerTypes;
import com.clansocket.core.types.SkillTypes;

import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarPlayerID;

public class PlayerObserverTest
{
	private static final int USUAL = 45;
	private static final int TOTAL = 273_742;
	private static final Map<Object, Integer> REAL = Map.of(Skill.HITPOINTS, 50, Skill.ATTACK, 60);
	private static final Map<Object, Integer> BOOSTED = Map.of(Skill.HITPOINTS, 40, Skill.PRAYER, 30, Skill.ATTACK, 63);

	private final GameObserverFixture game = new GameObserverFixture();

	@Before
	public void plants()
	{
		game.answers("getRealSkillLevel", arguments -> REAL.getOrDefault(arguments[0], USUAL));
		game.answers("getBoostedSkillLevel", arguments -> BOOSTED.getOrDefault(arguments[0], USUAL));
		game.answers("getSkillExperience", arguments -> arguments[0] == Skill.ATTACK ? TOTAL : 0);
		game.answers("getEnergy", arguments -> 7550);
		game.answers("getWeight", arguments -> 12);
		game.answers("getVarpValue", arguments -> arguments[0].equals(VarPlayerID.SA_ENERGY) ? 505 : 0);
	}

	@After
	public void ends()
	{
		game.close();
	}

	private List<?> only(final String type, final String field)
	{
		final List<MessageTypes> sent = game.sent(type);
		assertEquals(type, 1, sent.size());
		return (List<?>) sent.get(0).get(field);
	}

	private void prays(final int value)
	{
		final VarbitChanged change = new VarbitChanged();
		change.setVarbitId(Prayer.PIETY.getVarbit());
		change.setValue(value);
		game.posts(change);
		game.ticks(1);
	}

	@Test
	public void theVitalsLeaveInWholePercentBesideTheirLevels()
	{
		game.observes(PlayerObserver.class);
		game.ticks(2);
		assertEquals(1, game.sent("vitals").size());
		final MessageTypes vitals = game.sent("vitals").get(0);
		assertEquals(List.of(75, 12, 50, 40, 50, 30, USUAL),
		        List.of(vitals.get("energy"), vitals.get("weight"), vitals.get("spec"), vitals.get("hitpoints"),
		                vitals.get("maxHitpoints"), vitals.get("prayer"), vitals.get("maxPrayer")));
	}

	@Test
	public void aBoostIsTheDistanceFromTheRealLevelInItsDirection()
	{
		game.observes(BoostObserver.class);
		game.ticks(1);
		final Map<String, Integer> told = only("boosts", "boosts").stream().map(BoostTypes.class::cast)
		        .collect(Collectors.toMap(boost -> boost.skill, boost -> boost.diff));
		assertEquals(Map.of("HITPOINTS", -10, "PRAYER", -15, "ATTACK", 3), told);
	}

	@Test
	public void theSkillTableHoldsEachSkillWithItsThreeNumbers()
	{
		game.observes(SkillCaptureObserver.class);
		game.ticks(TickConstants.LOGIN_WARMUP_TICKS);
		final List<SkillTypes> skills = only("stats", "skills").stream().map(SkillTypes.class::cast)
		        .collect(Collectors.toList());
		assertEquals(Skill.values().length, skills.size());
		final SkillTypes attack = skills.get(Skill.ATTACK.ordinal());
		assertEquals("ATTACK", attack.name);
		assertEquals(List.of(60, 63, TOTAL), List.of(attack.level, attack.boosted, attack.xp));
	}

	@Test
	public void aPrayerIsNamedWhileItIsActive()
	{
		game.observes(PrayerObserver.class);
		prays(1);
		final PrayerTypes active = (PrayerTypes) only("prayers", "active").get(0);
		assertEquals("PIETY", active.name);
		assertEquals(Prayer.PIETY.ordinal(), active.id);
		prays(0);
		assertEquals(List.of(), game.sent("prayers").get(1).get("active"));
	}
}
