/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.clansocket.core.constants.ClanConstants;
import com.clansocket.core.constants.IdentityConstants;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.adapters.ConnectionAdapterFixture;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.state.ClanState;
import com.clansocket.runtime.state.ConnectionState;

import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanRank;
import net.runelite.api.clan.ClanSettings;
import net.runelite.api.events.GameStateChanged;

public class IdentityObserverTest
{
	private static final long JOIN_MS = 5_000L;
	private static final long QUIET_MS = 2 * SocketConstants.RECONNECT_INITIAL_MS;
	private static final long STEP_MS = 20L;

	private final GameObserverFixture game = new GameObserverFixture();
	private ConnectionAdapterFixture relay;

	@Before
	public void aimsAtARelay() throws Exception
	{
		relay = new ConnectionAdapterFixture();
		final Player player = GameObserverFixture.standsIn(Player.class,
		        (proxy, method, arguments) -> "getName".equals(method.getName()) ? "a" : null);
		game.answers("getLocalPlayer", arguments -> player);
		game.answers("getAccountHash", arguments -> 1L);
		game.observes(IdentityObserver.class);
		game.part(SocketAdapter.class).aimAt(relay.url());
	}

	@After
	public void ends() throws Exception
	{
		game.part(SocketAdapter.class).disconnect();
		relay.close();
		game.close();
	}

	private void isInAClan()
	{
		isIn("Varietyz");
	}

	private void isIn(final String name)
	{
		holds(name, ClanRank.OWNER);
	}

	private void holds(final String name, final ClanRank rank)
	{
		final ClanMember member = GameObserverFixture.standsIn(ClanMember.class,
		        (proxy, method, arguments) -> "getRank".equals(method.getName()) ? rank : null);
		final Map<String, Object> held = Map.of("getName", name, "findMember", member);
		final ClanSettings clan = GameObserverFixture.standsIn(ClanSettings.class,
		        (proxy, method, arguments) -> held.get(method.getName()));
		game.answers("getClanSettings", arguments -> clan);
	}

	private void tellsAfterTheWait(final String clan)
	{
		final int told = game.sent(SocketConstants.EVENT_IDENTITY).size();
		game.ticks(ClanConstants.CLAN_SETTINGS_TICK_WAIT - 1);
		assertEquals(told, game.sent(SocketConstants.EVENT_IDENTITY).size());
		game.ticks(2 * ClanConstants.CLAN_SETTINGS_TICK_WAIT);
		assertEquals(told + 1, game.sent(SocketConstants.EVENT_IDENTITY).size());
		assertEquals(clan, game.sent(SocketConstants.EVENT_IDENTITY).get(told).get("clanName"));
	}

	private void turnsTo(final GameState state)
	{
		game.answers("getGameState", arguments -> state);
		final GameStateChanged changed = new GameStateChanged();
		changed.setGameState(state);
		game.posts(changed);
	}

	private void identifiesTimes(final int expected) throws InterruptedException
	{
		final long until = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(JOIN_MS);
		while (game.sent(SocketConstants.EVENT_IDENTITY).size() < expected && System.nanoTime() < until)
		{
			game.ticks(1);
			TimeUnit.MILLISECONDS.sleep(STEP_MS);
		}
		assertEquals(expected, game.sent(SocketConstants.EVENT_IDENTITY).size());
	}

	private void joinsAndIdentifies() throws InterruptedException
	{
		isInAClan();
		game.ticks(ClanConstants.CLAN_SETTINGS_TICK_WAIT);
		relay.join(JOIN_MS);
		identifiesTimes(1);
	}

	@Test
	public void aClientAtTheLoginScreenOpensNoConnection() throws Exception
	{
		turnsTo(GameState.LOGIN_SCREEN);
		assertFalse(relay.isJoined(QUIET_MS));
		assertEquals(ConnectionState.Status.WAITING, game.part(ConnectionState.class).getStatus());
		assertEquals(relay.url(), game.part(ConnectionState.class).getEndpoint());
	}

	@Test
	public void aPlayerWithNoClanIsIdentifiedAndTheClanIsToldAfterJoiningOne() throws Exception
	{
		game.ticks(ClanConstants.CLAN_SETTINGS_TICK_WAIT);
		relay.join(JOIN_MS);
		identifiesTimes(1);
		assertNull(game.sent(SocketConstants.EVENT_IDENTITY).get(0).get("clanName"));
		assertTrue(game.part(ClanState.class).told().isWithout());
		assertFalse(game.part(ClanState.class).told().isLasting());
		isInAClan();
		tellsAfterTheWait("Varietyz");
	}

	@Test
	public void aPlayerWhoseAccountIsUnknownOpensNone() throws Exception
	{
		isInAClan();
		game.answers("getAccountHash", arguments -> IdentityConstants.NO_ACCOUNT);
		game.ticks(2 * ClanConstants.CLAN_SETTINGS_TICK_WAIT);
		assertFalse(relay.isJoined(QUIET_MS));
	}

	@Test
	public void aConnectionThatEndsAfterALogoutWaitsForTheNextLogin() throws Exception
	{
		joinsAndIdentifies();
		turnsTo(GameState.LOGIN_SCREEN);
		relay.closeCleanly();
		assertFalse(relay.isJoined(QUIET_MS));
		assertEquals(ConnectionState.Status.WAITING, game.part(ConnectionState.class).getStatus());
		turnsTo(GameState.LOGGED_IN);
		game.ticks(ClanConstants.CLAN_SETTINGS_TICK_WAIT);
		relay.join(JOIN_MS);
		identifiesTimes(2);
	}

	@Test
	public void aRetryThatWaitsAtALogoutIsDropped() throws Exception
	{
		joinsAndIdentifies();
		relay.closeCleanly();
		final long until = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(JOIN_MS);
		while (game.part(SocketAdapter.class).isConnected() && System.nanoTime() < until)
		{
			TimeUnit.MILLISECONDS.sleep(STEP_MS);
		}
		turnsTo(GameState.LOGIN_SCREEN);
		assertFalse(relay.isJoined(QUIET_MS));
		assertEquals(ConnectionState.Status.WAITING, game.part(ConnectionState.class).getStatus());
	}

	@Test
	public void anOpenConnectionServesTheNextLoginAndIsOpenedAgainAfterADrop() throws Exception
	{
		joinsAndIdentifies();
		turnsTo(GameState.LOGIN_SCREEN);
		turnsTo(GameState.LOGGED_IN);
		identifiesTimes(2);
		assertFalse(relay.isJoined(QUIET_MS));
		relay.closeCleanly();
		assertTrue(relay.isJoined(JOIN_MS));
	}

	@Test
	public void aChangeOfTheClanDuringPlayIsToldOnceWithinTheWait() throws Exception
	{
		joinsAndIdentifies();
		isIn("Another");
		tellsAfterTheWait("Another");
		game.answers("getClanSettings", arguments -> null);
		tellsAfterTheWait(null);
		assertTrue(game.part(ClanState.class).told().isLasting());
		isInAClan();
		tellsAfterTheWait("Varietyz");
	}

	@Test
	public void aLostRankIsToldOnceWithinTheWait() throws Exception
	{
		joinsAndIdentifies();
		holds("Varietyz", ClanRank.GUEST);
		tellsAfterTheWait("Varietyz");
	}

	@Test
	public void aConnectionOfAPlayerWhoLeftTheClanIsOpenedAgain() throws Exception
	{
		joinsAndIdentifies();
		game.answers("getClanSettings", arguments -> null);
		tellsAfterTheWait(null);
		relay.closeCleanly();
		assertTrue(relay.isJoined(JOIN_MS));
	}

	@Test
	public void aRelayNamedDuringPlayIsJoinedAtTheNextTick() throws Exception
	{
		joinsAndIdentifies();
		game.part(SocketAdapter.class).disconnect();
		game.part(SocketAdapter.class).aimAt(relay.url());
		game.ticks(1);
		assertTrue(relay.isJoined(JOIN_MS));
	}
}
