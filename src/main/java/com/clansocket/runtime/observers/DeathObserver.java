/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.Objects;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.readers.LocationReader;
import com.clansocket.runtime.resolvers.LocationResolver;
import com.clansocket.core.constants.CombatConstants;
import com.clansocket.runtime.state.InteractionState;
import com.clansocket.core.types.DeathTypes;
import com.clansocket.core.types.InteractionTypes;

@Singleton
public class DeathObserver extends LoginBaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private InteractionState interactionState;
	@Inject
	private LocationResolver areaResolver;
	@Inject
	private LocationReader locationContext;

	private DeathTypes pendingDeath;
	private int respawnStableTicks;
	private int ticksSinceDeath;

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		final Player local = client.getLocalPlayer();
		if (local == null)
		{
			return;
		}
		interactionState.updateHp(client.getBoostedSkillLevel(Skill.HITPOINTS));
		if (pendingDeath != null && isDeathOf(local.getName()))
		{
			advanceRespawnTracking(locationContext.resolvePoint(local));
		}
	}

	@Override
	protected void onLoginScreen()
	{
		interactionState.reset();
	}

	private boolean isDeathOf(final String name)
	{
		if (Objects.equals(pendingDeath.player, name))
		{
			return true;
		}
		if (name != null)
		{
			pendingDeath = null;
		}
		return false;
	}

	private void advanceRespawnTracking(final WorldPoint here)
	{
		if (here == null)
		{
			return;
		}
		ticksSinceDeath++;
		if (pendingDeath.matchesRespawn(here))
		{
			respawnStableTicks++;
		} else
		{
			pendingDeath.setRespawn(here);
			respawnStableTicks = 1;
		}
		if (respawnStableTicks >= CombatConstants.RESPAWN_STABLE_TICKS
		        || ticksSinceDeath >= CombatConstants.RESPAWN_TIMEOUT_TICKS)
		{
			flushPendingDeath();
		}
	}

	private void flushPendingDeath()
	{
		final String deathName = pendingDeath.deathRegionId != null
		        ? areaResolver.resolve(pendingDeath.deathRegionId)
		        : null;
		final String respawnName = pendingDeath.respawnRegionId != null
		        ? areaResolver.resolve(pendingDeath.respawnRegionId)
		        : null;
		batcher.enqueue(buildDeathPayload(deathName, respawnName));
		pendingDeath = null;
		respawnStableTicks = 0;
		ticksSinceDeath = 0;
	}

	private MessageTypes buildDeathPayload(final String deathName, final String respawnName)
	{
		final InteractionTypes cause = pendingDeath.cause.source;
		return new MessageTypes("death", "x", pendingDeath.deathX, "y", pendingDeath.deathY, "plane",
		        pendingDeath.deathPlane, "regionId", pendingDeath.deathRegionId, "regionName", deathName, "area",
		        deathName, "causeKind", cause.kind, "causeId", cause.id, "causeName", cause.name,
		        "causeCategory", pendingDeath.cause.category, "hpBefore", pendingDeath.hpBefore,
		        "respawnX", pendingDeath.respawnX, "respawnY", pendingDeath.respawnY, "respawnPlane",
		        pendingDeath.respawnPlane, "respawnRegionId", pendingDeath.respawnRegionId, "world", client.getWorld(),
		        "causeCombatLevel", resolveCauseCombatLevel(), "respawnRegionName", respawnName, "respawnArea",
		        respawnName);
	}

	private Integer resolveCauseCombatLevel()
	{
		final InteractionTypes cause = pendingDeath.cause.source;
		if (!CombatConstants.INTERACT_KIND_NPC.equals(cause.kind) || cause.id == null)
		{
			return null;
		}
		final net.runelite.api.NPCComposition comp = client.getNpcDefinition(cause.id);
		return comp != null ? comp.getCombatLevel() : null;
	}

	@Subscribe
	public void onActorDeath(final ActorDeath event)
	{
		if (!streams.allows(SwitchRegistry.DEATH) || !isLocalPlayer(event.getActor()))
		{
			return;
		}
		final WorldPoint p = locationContext.resolvePoint(client.getLocalPlayer());
		if (p == null)
		{
			return;
		}
		final InteractionTypes cause = interactionState.last();
		pendingDeath = new DeathTypes(p, new DeathTypes.Cause(cause, classifyCauseCategory(cause.kind)),
		        interactionState.hpBefore(), client.getLocalPlayer().getName());
		respawnStableTicks = 0;
		ticksSinceDeath = 0;
		interactionState.reset();
	}

	private String classifyCauseCategory(final String kind)
	{
		if (CombatConstants.INTERACT_KIND_PLAYER.equals(kind))
		{
			return CombatConstants.CAUSE_CATEGORY_PVP;
		}
		if (CombatConstants.INTERACT_KIND_NPC.equals(kind))
		{
			return CombatConstants.CAUSE_CATEGORY_PVM;
		}
		final WorldView wv = client.getTopLevelWorldView();
		if (wv != null && wv.isInstance())
		{
			return CombatConstants.CAUSE_CATEGORY_INSTANCE;
		}
		return CombatConstants.CAUSE_CATEGORY_ENVIRONMENT;
	}
}
