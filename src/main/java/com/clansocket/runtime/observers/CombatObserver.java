/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Actor;
import net.runelite.api.Hitsplat;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.InteractingChanged;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.BaseObserver;
import com.clansocket.core.state.ValueState;
import com.clansocket.core.types.InteractionTypes;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.resolvers.AttackResolver;
import com.clansocket.core.constants.CombatConstants;
import com.clansocket.runtime.state.InteractionState;

@Singleton
public class CombatObserver extends BaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private InteractionState interactionState;
	@Inject
	private AttackResolver attackStyles;

	private final ValueState<String> interactLatch = new ValueState<>();

	@Subscribe
	public void onInteractingChanged(final InteractingChanged event)
	{
		if (!isLocalPlayer(event.getSource()))
		{
			return;
		}
		final Actor target = event.getTarget();
		if (target == null)
		{
			interactLatch.reset();
			return;
		}
		if (target instanceof NPC)
		{
			recordInteractNpc((NPC) target);
		} else if (target instanceof Player)
		{
			emitInteracting(CombatConstants.INTERACT_KIND_PLAYER, CombatConstants.INTERACT_DEDUP_PLAYER, null, null);
		}
	}

	private void recordInteractNpc(final NPC npc)
	{
		if (npc.getCombatLevel() > 0)
		{
			interactionState.recordNpc(npc.getId(), npc.getName());
		}
		emitInteracting(CombatConstants.INTERACT_KIND_NPC, npc.getId(), npc.getId(), npc.getName());
	}

	private void recordStruck(final Actor struck)
	{
		if (struck instanceof NPC)
		{
			final NPC npc = (NPC) struck;
			interactionState.recordNpc(npc.getId(), npc.getName());
		} else if (struck instanceof Player)
		{
			interactionState.recordPlayer();
		}
	}

	private void emitInteracting(final String kind, final int dedupId, final Integer payloadId, final String name)
	{
		if (!streams.allows(SwitchRegistry.COMBAT) || !interactLatch.update(kind + ":" + dedupId))
		{
			return;
		}
		batcher.enqueue(new MessageTypes("interacting", "targetKind", kind, "targetId", payloadId, "targetName", name));
	}

	@Subscribe
	public void onHitsplatApplied(final HitsplatApplied event)
	{
		final Hitsplat splat = event.getHitsplat();
		final Actor actor = event.getActor();
		if (splat == null || actor == null)
		{
			return;
		}
		final boolean isTaken = isLocalPlayer(actor);
		if (!isTaken && splat.isMine())
		{
			recordStruck(actor);
		}
		if (!streams.allows(SwitchRegistry.COMBAT))
		{
			return;
		}
		if (isTaken)
		{
			final InteractionTypes source = interactionState.last();
			batcher.enqueue(new MessageTypes("damage_taken", "amount", splat.getAmount(), "hitsplatType",
			        splat.getHitsplatType(), "hitsplatName", null, "sourceKind", source.kind, "sourceId", source.id,
			        "sourceName", source.name));
			return;
		}
		if (splat.isMine())
		{
			emitDamageDealt(actor, splat);
		}
	}

	private void emitDamageDealt(final Actor actor, final Hitsplat splat)
	{
		final String style = attackStyles.resolve();
		if (actor instanceof NPC)
		{
			final NPC npc = (NPC) actor;
			batcher.enqueue(new MessageTypes("damage_dealt", "amount", splat.getAmount(), "hitsplatType",
			        splat.getHitsplatType(), "hitsplatName", null, "targetKind", CombatConstants.INTERACT_KIND_NPC,
			        "targetId", npc.getId(), "targetName", npc.getName(), "attackStyle", style));
		} else if (actor instanceof Player)
		{
			batcher.enqueue(new MessageTypes("damage_dealt", "amount", splat.getAmount(), "hitsplatType",
			        splat.getHitsplatType(), "hitsplatName", null, "targetKind", CombatConstants.INTERACT_KIND_PLAYER,
			        "targetId", null, "targetName", null, "attackStyle", style));
		}
	}
}
