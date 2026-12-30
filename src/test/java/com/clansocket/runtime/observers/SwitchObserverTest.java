/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.constants.AchievementConstants;
import com.clansocket.core.constants.TickConstants;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.state.AchievementCatalogState;

import net.runelite.api.EnumComposition;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.StructComposition;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;

public class SwitchObserverTest
{
	private static final int COINS = 995;
	private static final int POISONED = 20;

	private final GameObserverFixture game = new GameObserverFixture();
	private final ItemContainer carried = GameObserverFixture.standsIn(ItemContainer.class,
	        (proxy, method, arguments) -> new Item[] {new Item(COINS, this.coins)});
	private int coins = 1;
	private int poison;

	@Before
	public void observes()
	{
		game.answers("getItemContainer", arguments -> arguments[0].equals(InventoryID.INV) ? carried : null);
		game.answers("getVarpValue", arguments -> arguments[0].equals(VarPlayerID.POISON) ? poison : 0);
		game.answers("getVarbitValue", arguments -> 1);
		for (final String level : new String[] {"getSkillExperience", "getRealSkillLevel", "getBoostedSkillLevel"})
		{
			game.answers(level, arguments -> 1);
		}
		game.observes(ContainerObserver.class, EffectObserver.class, SkillCaptureObserver.class);
	}

	@After
	public void ends()
	{
		game.close();
	}

	private void turnsOn(final SwitchRegistry gate, final Class<? extends LoginBaseObserver> observer)
	{
		game.turns(gate.configKey(), true);
		game.part(observer).switchedOn(gate);
		game.ticks(1);
	}

	private void holds(final int count)
	{
		coins = count;
		game.posts(new ItemContainerChanged(InventoryID.INV, carried));
		game.ticks(1);
	}

	private void poisons(final int value)
	{
		poison = value;
		final VarbitChanged change = new VarbitChanged();
		change.setVarpId(VarPlayerID.POISON);
		game.posts(change);
	}

	private List<Object> poisonStates()
	{
		return game.sent("status_effect").stream().filter(sent -> "POISON".equals(sent.get("effect")))
		        .map(sent -> sent.get("active")).collect(Collectors.toList());
	}

	@Test
	public void anInventorySwitchedOnDuringPlayIsSentAtOnce()
	{
		game.turns(SwitchRegistry.INVENTORY.configKey(), false);
		game.ticks(1);
		assertEquals(0, game.sent("container").size());
		turnsOn(SwitchRegistry.INVENTORY, ContainerObserver.class);
		assertEquals(1, game.sent("container").size());
	}

	@Test
	public void itemsThatMovedWithTheSwitchOffAreNoChange()
	{
		game.ticks(1);
		game.turns(SwitchRegistry.INVENTORY.configKey(), false);
		holds(2);
		turnsOn(SwitchRegistry.INVENTORY, ContainerObserver.class);
		assertEquals(0, game.sent("container_delta").size());
		holds(3);
		assertEquals(1, game.sent("container_delta").size());
	}

	@Test
	public void anEffectThatEndedWithTheSwitchOffIsSentAsEnded()
	{
		poisons(POISONED);
		game.turns(SwitchRegistry.STATUS_EFFECTS.configKey(), false);
		poisons(0);
		turnsOn(SwitchRegistry.STATUS_EFFECTS, EffectObserver.class);
		assertEquals(List.of(true, false), poisonStates());
	}

	@Test
	public void theSkillsAreSentAgainAndForTheirOwnSwitchAlone()
	{
		game.ticks(TickConstants.LOGIN_WARMUP_TICKS);
		game.turns(SwitchRegistry.SKILLS_SNAPSHOT.configKey(), false);
		game.ticks(1);
		turnsOn(SwitchRegistry.QUESTS, SkillCaptureObserver.class);
		assertEquals(1, game.sent("stats").size());
		turnsOn(SwitchRegistry.SKILLS_SNAPSHOT, SkillCaptureObserver.class);
		assertEquals(2, game.sent("stats").size());
	}

	private static <T> T planted(final Class<T> composition)
	{
		return GameObserverFixture.standsIn(composition, (proxy, method, arguments) ->
		{
			if (method.getReturnType() == int[].class)
			{
				return new int[] {1};
			}
			return method.getReturnType() == String.class ? "planted" : (Object) COINS;
		});
	}

	@Test
	public void theListOfAchievementsIsSentAgainAndKeptMeanwhile()
	{
		final EnumComposition tier = planted(EnumComposition.class);
		final StructComposition task = planted(StructComposition.class);
		game.answers("getEnum", arguments -> tier);
		game.answers("getStructComposition", arguments -> task);
		game.observes(AchievementCatalogObserver.class);
		game.ticks(AchievementConstants.CA_WARMUP_TICKS);
		assertEquals(1, game.sent("combat_achievements_catalog").size());
		game.turns(SwitchRegistry.COMBAT_ACHIEVEMENTS.configKey(), false);
		game.part(AchievementCatalogObserver.class).switchedOn(SwitchRegistry.COMBAT_ACHIEVEMENTS);
		game.ticks(1);
		assertEquals(1, game.part(AchievementCatalogState.class).catalog().size());
		assertEquals(1, game.sent("combat_achievements_catalog").size());
		turnsOn(SwitchRegistry.COMBAT_ACHIEVEMENTS, AchievementCatalogObserver.class);
		assertEquals(2, game.sent("combat_achievements_catalog").size());
	}

	private void sendsAgain(final SwitchRegistry gate, final Class<? extends LoginBaseObserver> observer,
	        final String type)
	{
		game.observes(observer);
		turnsOn(gate, observer);
		game.ticks(1);
		assertEquals(type, 1, game.sent(type).size());
		game.turns(gate.configKey(), false);
		game.ticks(1);
		turnsOn(gate, observer);
		assertEquals(type, 2, game.sent(type).size());
	}

	@Test
	public void anUnchangedStateIsSentAgainOnceItsSwitchIsTurnedOn()
	{
		final EnumComposition runes = planted(EnumComposition.class);
		game.answers("getEnum", arguments -> runes);
		game.answers("getEnergy", arguments -> 1);
		game.answers("getWeight", arguments -> 1);
		sendsAgain(SwitchRegistry.RUNE_POUCH, RunePouchObserver.class, "rune_pouch");
		sendsAgain(SwitchRegistry.PRAYER, PrayerObserver.class, "prayers");
		sendsAgain(SwitchRegistry.VITALS, PlayerObserver.class, "vitals");
		sendsAgain(SwitchRegistry.BOOSTS, BoostObserver.class, "boosts");
		sendsAgain(SwitchRegistry.SLAYER, SlayerObserver.class, "slayer");
	}

	private void playsOn(final int world)
	{
		game.answers("getWorld", arguments -> world);
		game.ticks(1);
	}

	@Test
	public void aWorldChangedWithLocationOffIsNeverReported()
	{
		final Player local = GameObserverFixture.standsIn(Player.class, (proxy, method, arguments) -> null);
		game.answers("getLocalPlayer", arguments -> local);
		game.observes(LocationObserver.class);
		playsOn(1);
		game.turns(SwitchRegistry.LOCATION.configKey(), false);
		playsOn(2);
		game.turns(SwitchRegistry.LOCATION.configKey(), true);
		playsOn(2);
		assertEquals(0, game.sent("world_hop").size());
		playsOn(3);
		assertEquals(1, game.sent("world_hop").size());
	}

	@Test
	public void aSwitchTurnedOnAtTheLoginScreenSendsNothing()
	{
		game.answers("getGameState", arguments -> GameState.LOGIN_SCREEN);
		turnsOn(SwitchRegistry.SKILLS_SNAPSHOT, SkillCaptureObserver.class);
		assertEquals(0, game.sent("stats").size());
	}
}
