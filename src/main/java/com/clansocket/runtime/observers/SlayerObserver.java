/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.CaptureLatchObserver;
import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.core.collections.IntegerObjectCollection;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.constants.SlayerConstants;

@Singleton
public class SlayerObserver extends CaptureLatchObserver<Long>
{
	@Inject
	private SwitchPredicate streams;

	private final IntegerObjectCollection<String> regularTaskNameCache = new IntegerObjectCollection<>();
	private final IntegerObjectCollection<String> bossTaskNameCache = new IntegerObjectCollection<>();
	private final IntegerObjectCollection<String> areaNameCache = new IntegerObjectCollection<>();

	@Override
	protected SwitchRegistry source()
	{
		return SwitchRegistry.SLAYER;
	}

	@Override
	protected void emitFreshSnapshot()
	{
		super.emitFreshSnapshot();
		emitSnapshot();
	}

	@Subscribe
	public void onVarbitChanged(final VarbitChanged event)
	{
		if (!streams.allows(source()))
		{
			return;
		}
		final boolean matched = SlayerConstants.WATCHED_VARPS.contains(event.getVarpId())
		        || SlayerConstants.WATCHED_VARBITS.contains(event.getVarbitId());
		if (!matched || !isLoggedIn())
		{
			return;
		}
		emitSnapshot();
	}

	private void emitSnapshot()
	{
		final int count = client.getVarpValue(VarPlayerID.SLAYER_COUNT);
		final int target = client.getVarpValue(VarPlayerID.SLAYER_TARGET);
		final int area = client.getVarpValue(VarPlayerID.SLAYER_AREA);
		final int countOriginal = client.getVarpValue(VarPlayerID.SLAYER_COUNT_ORIGINAL);
		final int master = client.getVarbitValue(VarbitID.SLAYER_MASTER);
		final int points = client.getVarbitValue(VarbitID.SLAYER_POINTS);
		final int tasksCompleted = client.getVarbitValue(VarbitID.SLAYER_TASKS_COMPLETED);
		final int bossId = client.getVarbitValue(VarbitID.SLAYER_TARGET_BOSSID);
		final int wildyTasksCompleted = client.getVarbitValue(VarbitID.SLAYER_WILDERNESS_TASKS_COMPLETED);
		final long sig = FingerprintHashing.rollingLong(count, target, area, countOriginal, master, points, tasksCompleted, bossId,
		        wildyTasksCompleted);
		if (count > countOriginal || count > 0 && master == 0 || !latch.update(sig))
		{
			return;
		}
		batcher.enqueue(new MessageTypes("slayer", "hash", Long.toHexString(sig), "count", count, "target", target, "area",
		        area, "countOriginal", countOriginal, "master", master, "points", points, "tasksCompleted",
		        tasksCompleted, "bossId", bossId, "bossName", null, "wildyTasksCompleted", wildyTasksCompleted,
		        "masterName", SlayerConstants.MASTERS.get(master), "targetName",
		        resolveTargetName(target, bossId), "areaName", resolveAreaName(area)));
	}

	private String resolveTargetName(final int taskId, final int bossId)
	{
		if (taskId <= 0)
		{
			return null;
		}
		final boolean isBossTask = taskId == SlayerConstants.TASK_ID_BOSSES;
		final IntegerObjectCollection<String> cache = isBossTask ? bossTaskNameCache : regularTaskNameCache;
		final int cacheKey = isBossTask ? bossId : taskId;
		final String cached = cache.get(cacheKey);
		if (cached != null)
		{
			return cached;
		}
		final Integer taskDbRow = isBossTask ? lookupBossTaskDbRow(bossId) : lookupRegularTaskDbRow(taskId);
		if (taskDbRow == null)
		{
			return null;
		}
		final String name = (String) client.getDBTableField(taskDbRow, DBTableID.SlayerTask.COL_NAME_UPPERCASE, 0)[0];
		if (name != null)
		{
			cache.put(cacheKey, name);
		}
		return name;
	}

	private Integer lookupBossTaskDbRow(final int bossId)
	{
		final List<Integer> rows = client.getDBRowsByValue(DBTableID.SlayerTaskSublist.ID,
		        DBTableID.SlayerTaskSublist.COL_TASK_SUBTABLE_ID, 0, bossId);
		if (rows.isEmpty())
		{
			return null;
		}
		return (Integer) client.getDBTableField(rows.get(0), DBTableID.SlayerTaskSublist.COL_TASK, 0)[0];
	}

	private Integer lookupRegularTaskDbRow(final int taskId)
	{
		final List<Integer> rows = client.getDBRowsByValue(DBTableID.SlayerTask.ID, DBTableID.SlayerTask.COL_ID, 0,
		        taskId);
		return rows.isEmpty() ? null : rows.get(0);
	}

	private String resolveAreaName(final int areaId)
	{
		if (areaId <= 0)
		{
			return null;
		}
		final String cached = areaNameCache.get(areaId);
		if (cached != null)
		{
			return cached;
		}
		final List<Integer> areaRows = client.getDBRowsByValue(DBTableID.SlayerArea.ID,
		        DBTableID.SlayerArea.COL_AREA_ID, 0, areaId);
		if (areaRows.isEmpty())
		{
			return null;
		}
		final String name = (String) client.getDBTableField(areaRows.get(0), DBTableID.SlayerArea.COL_AREA_NAME_IN_HELPER,
		        0)[0];
		if (name != null)
		{
			areaNameCache.put(areaId, name);
		}
		return name;
	}
}
