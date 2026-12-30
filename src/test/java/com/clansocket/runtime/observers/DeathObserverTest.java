/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.constants.CombatConstants;
import com.clansocket.core.types.MessageTypes;

import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.InteractingChanged;
import net.runelite.api.ChatMessageType;

public class DeathObserverTest
{
	private static final String FOE = "Planted Foe";
	private static final int FOE_ID = 77;
	private static final int WORLD = 301;
	private static final int HITPOINTS = 10;
	private static final int LONG_AFTER = 50;
	private static final WorldPoint PLACE = new WorldPoint(3200, 3200, 0);

	private final GameObserverFixture game = new GameObserverFixture();
	private final Player first = player("First Self");
	private Player local = first;
	private int tick = 1;

	private static Player player(final String name)
	{
		return GameObserverFixture.standsIn(Player.class, (proxy, method, arguments) ->
		{
			if ("getName".equals(method.getName()))
			{
				return name;
			}
			return "getWorldLocation".equals(method.getName()) ? PLACE : null;
		});
	}

	private static NPC foe()
	{
		return GameObserverFixture.standsIn(NPC.class,
		        (proxy, method, arguments) -> "getName".equals(method.getName()) ? FOE : (Object) FOE_ID);
	}

	@Before
	public void observes()
	{
		game.answers("getLocalPlayer", arguments -> local);
		game.answers("getWorld", arguments -> WORLD);
		game.answers("getBoostedSkillLevel", arguments -> HITPOINTS);
		game.answers("getTickCount", arguments -> tick);
		game.observes(CombatObserver.class, DeathObserver.class, PetObserver.class);
	}

	@After
	public void closes()
	{
		game.close();
	}

	private void logsOutAndInAs(final Player next)
	{
		for (final GameState state : List.of(GameState.LOGIN_SCREEN, GameState.LOGGED_IN))
		{
			local = state == GameState.LOGIN_SCREEN ? null : next;
			final GameStateChanged change = new GameStateChanged();
			change.setGameState(state);
			game.posts(change);
			game.ticks(1);
		}
	}

	private void hearsOfAPet()
	{
		final ChatMessage line = new ChatMessage();
		line.setType(ChatMessageType.GAMEMESSAGE);
		line.setMessage("You have a funny feeling like you're being followed.");
		game.posts(line);
	}

	private MessageTypes onlyOne(final String type)
	{
		final List<MessageTypes> told = game.sent(type);
		assertEquals(type, 1, told.size());
		return told.get(0);
	}

	private void waitsLong()
	{
		tick += LONG_AFTER;
		game.ticks(LONG_AFTER);
	}

	@Test
	public void aDeathAndAPetNameTheirMonsterWhileCombatIsOff()
	{
		game.turns("streamCombat", false);
		game.posts(new InteractingChanged(first, foe()));
		hearsOfAPet();
		waitsLong();
		game.posts(new ActorDeath(first));
		waitsLong();
		assertEquals(FOE, onlyOne("pet_drop").get("sourceName"));
		final MessageTypes death = onlyOne("death");
		assertEquals(FOE, death.get("causeName"));
		assertEquals(FOE_ID, death.get("causeId"));
		assertEquals(CombatConstants.CAUSE_CATEGORY_PVM, death.get("causeCategory"));
		assertTrue(game.sent("interacting").isEmpty());
	}

	@Test
	public void theTargetIsToldOnceCombatIsOnAgain()
	{
		game.turns("streamCombat", false);
		game.posts(new InteractingChanged(first, foe()));
		game.turns("streamCombat", true);
		game.posts(new InteractingChanged(first, foe()));
		assertEquals(FOE, onlyOne("interacting").get("targetName"));
	}

	@Test
	public void theMonsterOfAFormerLoginCausesNoLaterDeath()
	{
		game.posts(new InteractingChanged(first, foe()));
		logsOutAndInAs(first);
		game.posts(new ActorDeath(first));
		waitsLong();
		assertEquals(CombatConstants.INTERACT_KIND_UNKNOWN, onlyOne("death").get("causeKind"));
	}

	@Test
	public void aWaitingDeathIsToldAfterTheSamePlayersNextLogin()
	{
		game.posts(new ActorDeath(first));
		logsOutAndInAs(first);
		waitsLong();
		assertEquals(PLACE.getX(), onlyOne("death").get("x"));
	}

	@Test
	public void aWaitingDeathIsNotToldAsAnotherPlayers()
	{
		game.posts(new ActorDeath(first));
		logsOutAndInAs(player("Second Self"));
		waitsLong();
		logsOutAndInAs(first);
		waitsLong();
		assertTrue(game.sent("death").isEmpty());
	}

	@Test
	public void aPetLineOfAFormerLoginIsNotTold()
	{
		hearsOfAPet();
		logsOutAndInAs(first);
		waitsLong();
		assertTrue(game.sent("pet_drop").isEmpty());
	}
}
