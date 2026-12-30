/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.types;

import net.runelite.api.coords.WorldPoint;

public final class DeathTypes
{
	public static final class Cause
	{
		public final InteractionTypes source;
		public final String category;

		public Cause(final InteractionTypes source, final String category) {
			this.source = source;
			this.category = category;
		}
	}

	public final int deathX;
	public final int deathY;
	public final int deathPlane;
	public final Integer deathRegionId;
	public final Cause cause;
	public final Integer hpBefore;
	public final String player;
	public Integer respawnX;
	public Integer respawnY;
	public Integer respawnPlane;
	public Integer respawnRegionId;

	public DeathTypes(final WorldPoint deathLoc, final Cause cause, final Integer hpBefore, final String player) {
		this.deathX = deathLoc.getX();
		this.deathY = deathLoc.getY();
		this.deathPlane = deathLoc.getPlane();
		this.deathRegionId = deathLoc.getRegionID();
		this.cause = cause;
		this.hpBefore = hpBefore;
		this.player = player;
	}

	public void setRespawn(final WorldPoint p)
	{
		respawnX = p.getX();
		respawnY = p.getY();
		respawnPlane = p.getPlane();
		respawnRegionId = p.getRegionID();
	}

	public boolean matchesRespawn(final WorldPoint p)
	{
		return respawnX != null && respawnX == p.getX() && respawnY == p.getY() && respawnPlane == p.getPlane();
	}
}
