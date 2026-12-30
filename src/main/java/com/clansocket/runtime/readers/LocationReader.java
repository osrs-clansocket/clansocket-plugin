/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.readers;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;

import com.clansocket.core.types.LocationTypes;
import com.clansocket.runtime.resolvers.LocationResolver;

@Singleton
public final class LocationReader
{
	@Inject
	private Client client;
	@Inject
	private LocationResolver areaResolver;

	public LocationTypes capture()
	{
		final Player local = client.getLocalPlayer();
		if (local == null)
		{
			return null;
		}
		final WorldPoint p = resolvePoint(local);
		if (p == null)
		{
			return null;
		}
		final int regionId = p.getRegionID();
		final String name = areaResolver.resolve(regionId);
		return new LocationTypes(client.getWorld(), p.getX(), p.getY(), p.getPlane(), regionId, name, name);
	}

	public WorldPoint resolvePoint(final Player local)
	{
		final WorldView wv = client.getTopLevelWorldView();
		final LocalPoint aboard = wv == null ? null : vesselPoint(wv, local);
		if (aboard != null)
		{
			return WorldPoint.fromLocalInstance(wv.getScene(), aboard, wv.getPlane());
		}
		if (wv != null && wv.isInstance())
		{
			final LocalPoint lp = local.getLocalLocation();
			if (lp != null)
			{
				return WorldPoint.fromLocalInstance(client, lp);
			}
		}
		return local.getWorldLocation();
	}

	private static LocalPoint vesselPoint(final WorldView top, final Player local)
	{
		final WorldView own = local.getWorldView();
		final LocalPoint lp = local.getLocalLocation();
		if (own == null || own.isTopLevel() || lp == null)
		{
			return null;
		}
		final WorldEntity vessel = top.worldEntities().byIndex(own.getId());
		return vessel == null ? null : vessel.transformToMainWorld(lp);
	}
}
