/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.types.MessageTypes;

import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

public class SlayerObserverTest
{
	private static final int TASK_ROW = 11;
	private static final int AREA_ROW = 22;

	private final GameObserverFixture game = new GameObserverFixture();
	private final Map<Object, Integer> varps = new HashMap<>(Map.of(VarPlayerID.SLAYER_COUNT, 30,
	        VarPlayerID.SLAYER_COUNT_ORIGINAL, 120, VarPlayerID.SLAYER_TARGET, 5, VarPlayerID.SLAYER_AREA, 3));
	private final Map<Object, Integer> varbits = new HashMap<>(Map.of(VarbitID.SLAYER_MASTER, 8, VarbitID.SLAYER_POINTS,
	        640, VarbitID.SLAYER_TASKS_COMPLETED, 17, VarbitID.SLAYER_WILDERNESS_TASKS_COMPLETED, 2));

	@Before
	public void observes()
	{
		game.answers("getVarpValue", arguments -> varps.getOrDefault(arguments[0], 0));
		game.answers("getVarbitValue", arguments -> varbits.getOrDefault(arguments[0], 0));
		game.answers("getDBRowsByValue",
		        arguments -> List.of(arguments[0].equals(DBTableID.SlayerTask.ID) ? TASK_ROW : AREA_ROW));
		game.answers("getDBTableField", arguments -> new Object[] {
		        arguments[0].equals(TASK_ROW) ? "Planted beasts" : "Planted isle"});
		game.observes(SlayerObserver.class);
	}

	@After
	public void ends()
	{
		game.close();
	}

	private void counts(final int left)
	{
		varps.put(VarPlayerID.SLAYER_COUNT, left);
		final VarbitChanged change = new VarbitChanged();
		change.setVarpId(VarPlayerID.SLAYER_COUNT);
		game.posts(change);
	}

	private List<Object> lefts()
	{
		return game.sent("slayer").stream().map(task -> task.get("count")).collect(Collectors.toList());
	}

	@Test
	public void aTaskLeavesWithItsNumbersAndTheNamesOfItsParts()
	{
		counts(30);
		assertEquals(1, game.sent("slayer").size());
		final MessageTypes task = game.sent("slayer").get(0);
		assertEquals(List.of(30, 120, 5, 3, 8, 640, 17, 2, "Planted beasts", "Planted isle", "Konar"),
		        Stream.of("count", "countOriginal", "target", "area", "master", "points", "tasksCompleted",
		                "wildyTasksCompleted", "targetName", "areaName", "masterName").map(task::get)
		                .collect(Collectors.toList()));
	}

	@Test
	public void aTaskWhoseNumbersAreHalfWrittenWaitsForTheRest()
	{
		counts(130);
		assertEquals(List.of(), lefts());
		varbits.put(VarbitID.SLAYER_MASTER, 0);
		counts(30);
		assertEquals(List.of(), lefts());
		varbits.put(VarbitID.SLAYER_MASTER, 8);
		counts(29);
		counts(29);
		assertEquals(List.of(29), lefts());
	}
}
