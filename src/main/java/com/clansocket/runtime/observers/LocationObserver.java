/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.runtime.observers.CaptureLatchObserver;
import com.clansocket.core.state.ValueState;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.resolvers.LocationResolver;
import com.clansocket.runtime.readers.LocationReader;

@Singleton
public class LocationObserver extends CaptureLatchObserver<Long>
{
	@Inject
	private LocationResolver areaResolver;
	@Inject
	private LocationReader locationContext;
	@Inject
	private SwitchPredicate streams;

	private final ValueState<String> lastPlayer = new ValueState<>();
	private int lastWorld = -1;

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (!streams.allows(SwitchRegistry.LOCATION))
		{
			lastWorld = -1;
			return;
		}
		final Player local = client.getLocalPlayer();
		if (local == null)
		{
			return;
		}
		if (local.getName() != null && lastPlayer.update(local.getName()))
		{
			lastWorld = -1;
		}
		detectWorldHop();
		final WorldPoint p = locationContext.resolvePoint(local);
		if (p == null)
		{
			return;
		}
		if (!latch.update(FingerprintHashing.rollingLong(p.getX(), p.getY(), p.getPlane())))
		{
			return;
		}
		final String name = areaResolver.resolve(p.getRegionID());
		batcher.enqueue(new MessageTypes("location", "x", p.getX(), "y", p.getY(), "plane", p.getPlane(), "region",
		        p.getRegionID(), "regionName", name, "area", name));
	}

	private void detectWorldHop()
	{
		final int world = client.getWorld();
		if (world <= 0)
		{
			return;
		}
		if (lastWorld > 0 && world != lastWorld)
		{
			batcher.enqueue(new MessageTypes("world_hop", "fromWorld", lastWorld, "toWorld", world));
		}
		lastWorld = world;
	}
}
