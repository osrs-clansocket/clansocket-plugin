/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.List;

import org.junit.Test;

import com.clansocket.core.constants.CombatConstants;
import com.clansocket.core.types.MessageTypes;

import net.runelite.api.Actor;
import net.runelite.api.EnumComposition;
import net.runelite.api.Hitsplat;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.StructComposition;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.InteractingChanged;

public class CombatObserverTest
{
	private static final String OPPONENT = "Planted Foe";
	private static final int FOE_ID = 77;
	private static final int DAMAGE = 7;
	private static final int STYLES = 90;

	private static Player player(final String name)
	{
		return GameObserverFixture.standsIn(Player.class,
		        (proxy, method, arguments) -> "getName".equals(method.getName()) ? name : null);
	}

	private static HitsplatApplied hit(final Actor actor)
	{
		final HitsplatApplied event = new HitsplatApplied();
		event.setActor(actor);
		event.setHitsplat(GameObserverFixture.standsIn(Hitsplat.class,
		        (proxy, method, arguments) -> method.getReturnType() == boolean.class ? (Object) true : DAMAGE));
		return event;
	}

	private static void namesNoOpponent(final GameObserverFixture plugin, final String type, final String kind)
	{
		final List<MessageTypes> messages = plugin.sent(type);
		assertEquals(type, 1, messages.size());
		final MessageTypes message = messages.get(0);
		assertEquals(type, "PLAYER", message.get(kind));
		assertFalse(message.toString(), message.toString().contains(OPPONENT));
	}

	@Test
	public void aFightWithAnotherPlayerLeavesWithoutThatPlayersName()
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			final Player local = player("Planted Self");
			final Player opponent = player(OPPONENT);
			plugin.answers("getLocalPlayer", arguments -> local);
			plugin.observes(CombatObserver.class);
			plugin.posts(new InteractingChanged(local, opponent));
			plugin.posts(hit(opponent));
			plugin.posts(hit(local));
			namesNoOpponent(plugin, "interacting", "targetKind");
			namesNoOpponent(plugin, "damage_dealt", "targetKind");
			namesNoOpponent(plugin, "damage_taken", "sourceKind");
			assertEquals(DAMAGE, plugin.sent("damage_dealt").get(0).get("amount"));
			assertEquals(DAMAGE, plugin.sent("damage_taken").get(0).get("amount"));
		}
	}

	private static NPC npc(final int level)
	{
		return GameObserverFixture.standsIn(NPC.class, (proxy, method, arguments) ->
		{
			if ("getName".equals(method.getName()))
			{
				return OPPONENT;
			}
			return "getCombatLevel".equals(method.getName()) ? (Object) level : FOE_ID;
		});
	}

	private static Object sourceAfter(final Actor turnedTo, final Actor struck)
	{
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			final Player local = player("Planted Self");
			plugin.answers("getLocalPlayer", arguments -> local);
			plugin.observes(CombatObserver.class);
			plugin.posts(new InteractingChanged(local, turnedTo));
			if (struck != null)
			{
				plugin.turns("streamCombat", false);
				plugin.posts(hit(struck));
				plugin.turns("streamCombat", true);
			}
			plugin.posts(hit(local));
			assertEquals(1, plugin.sent("interacting").size());
			return plugin.sent("damage_taken").get(0).get("sourceKind");
		}
	}

	@Test
	public void turningToACharacterThatCannotFightOrToAPlayerNamesNoOpponent()
	{
		assertEquals("NPC", sourceAfter(npc(1), null));
		assertEquals("UNKNOWN", sourceAfter(npc(0), null));
		assertEquals("UNKNOWN", sourceAfter(player(OPPONENT), null));
	}

	@Test
	public void theOneThePlayerStruckLastIsTheOpponentWithCombatOffAsWell()
	{
		assertEquals("NPC", sourceAfter(player(OPPONENT), npc(0)));
		assertEquals("PLAYER", sourceAfter(npc(1), player(OPPONENT)));
	}

	@Test
	public void theFirstHitAfterTheStartNamesTheStyleThatIsSet()
	{
		final EnumComposition weapons = GameObserverFixture.standsIn(EnumComposition.class,
		        (proxy, method, arguments) -> STYLES);
		final EnumComposition styles = GameObserverFixture.standsIn(EnumComposition.class,
		        (proxy, method, arguments) -> new int[] {STYLES + 1, STYLES + 2});
		final StructComposition ranging = GameObserverFixture.standsIn(StructComposition.class,
		        (proxy, method, arguments) -> CombatConstants.STYLE_NAME_RANGING);
		try (GameObserverFixture plugin = new GameObserverFixture())
		{
			plugin.answers("getEnum", arguments -> STYLES == (int) arguments[0] ? styles : weapons);
			plugin.answers("getVarpValue", arguments -> 1);
			plugin.answers("getStructComposition", arguments -> STYLES + 2 == (int) arguments[0] ? ranging : null);
			plugin.observes(CombatObserver.class);
			plugin.posts(hit(player(OPPONENT)));
			assertEquals(CombatConstants.STYLE_RANGED, plugin.sent("damage_dealt").get(0).get("attackStyle"));
			plugin.answers("getVarpValue", arguments -> 0);
			plugin.posts(hit(player(OPPONENT)));
			assertEquals(CombatConstants.STYLE_UNKNOWN, plugin.sent("damage_dealt").get(1).get("attackStyle"));
		}
	}
}
