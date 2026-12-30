/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.registries.ConnectionRegistry;
import com.clansocket.runtime.registries.GameRegistry;
import com.clansocket.runtime.storage.SettingStorageFixture;

import net.runelite.api.ChatMessageType;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.events.ServerNpcLoot;
import net.runelite.client.game.ItemStack;

public class LoginObserverFixture
{
	public interface Beat
	{
		void passes() throws Exception;
	}

	static final int SETTLED_TICKS = 40;

	final PlayerObserverFixture player;
	final GameObserverFixture game;
	private final Queue<Runnable> work = new ConcurrentLinkedQueue<>();
	private final Beat beat;

	LoginObserverFixture(final String name, final long account, final Beat beat)
	{
		this.beat = beat;
		player = new PlayerObserverFixture(name);
		game = GameObserverFixture.whole(events -> SettingStorageFixture.serving(events, work));
		player.standsIn(game, account);
	}

	public final <T> T part(final Class<T> type)
	{
		return game.part(type);
	}

	public final void arrives(final String url) throws Exception
	{
		final GameRegistry trackers = part(GameRegistry.class);
		final ConnectionRegistry listeners = part(ConnectionRegistry.class);
		trackers.getAll().forEach(game::registers);
		listeners.setOnOpenListener(() ->
		{
			part(SocketAdapter.class).send(new MessageTypes("hello", "protocolVersion", SocketConstants.PROTOCOL_VERSION,
			        "token", null));
			work.add(trackers::broadcastResetForReconnect);
		});
		listeners.setOnReidentifyListener(() -> work.add(trackers::broadcastResetForReconnect));
		part(SocketAdapter.class).aimAt(url);
		turnsTo(GameState.LOGIN_SCREEN);
		turnsTo(GameState.LOGGED_IN);
		ticks(2 * SETTLED_TICKS);
	}

	public final void leaves() throws Exception
	{
		turnsTo(GameState.LOGIN_SCREEN);
		ticks(2);
	}

	public final void ticks(final int count) throws Exception
	{
		for (int i = 0; i < count; i++)
		{
			player.tick++;
			for (Runnable next = work.poll(); next != null; next = work.poll())
			{
				next.run();
			}
			game.ticks(1);
			beat.passes();
		}
	}

	final void turnsTo(final GameState state)
	{
		game.answers("getGameState", arguments -> state);
		final GameStateChanged changed = new GameStateChanged();
		changed.setGameState(state);
		game.posts(changed);
	}

	final void changes(final Map<Object, Integer> values, final int id, final int value) throws Exception
	{
		values.put(id, value);
		final VarbitChanged change = new VarbitChanged();
		change.setVarbitId(values == player.varbits ? id : -1);
		change.setVarpId(values == player.varps ? id : -1);
		change.setValue(value);
		game.posts(change);
		ticks(1);
	}

	final void says(final ChatMessageType type, final String name, final String text) throws Exception
	{
		final ChatMessage line = new ChatMessage();
		line.setType(type);
		line.setName(name);
		line.setMessage(text);
		game.posts(line);
		ticks(1);
	}

	final void holds(final Item... items) throws Exception
	{
		player.containers.put(InventoryID.INV, items);
		game.posts(new ItemContainerChanged(InventoryID.INV, PlayerObserverFixture.holding(items)));
		ticks(1);
	}

	final void loots() throws Exception
	{
		game.posts(new ServerNpcLoot(PlayerObserverFixture.foe(), List.of(new ItemStack(995, 100))));
		ticks(1);
	}
}
