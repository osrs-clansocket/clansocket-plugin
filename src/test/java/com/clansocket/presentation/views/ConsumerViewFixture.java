/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import javax.swing.SwingUtilities;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.batching.MessageBatching;
import com.clansocket.runtime.observers.GameObserverFixture;
import com.clansocket.runtime.registries.ConnectionRegistry;
import com.clansocket.runtime.state.ClanState;
import com.clansocket.runtime.state.ConsumerState;

public final class ConsumerViewFixture
{
	private static final long SECOND_MS = 1000L;
	private static final String OTHER = "77";
	private static final int GAME_WORDS = 3;

	private final GameObserverFixture plugin = GameObserverFixture.sending();
	private final MessageBatching batching = plugin.part(MessageBatching.class);
	private final ConsumerState consumers = plugin.part(ConsumerState.class);
	private final String account;
	private final String name;
	private String clan;
	private AccountView question;
	private ConsumerView list;

	private ConsumerViewFixture(final String account, final String name) {
		this.account = account;
		this.name = name;
	}

	public static void main(final String... words) throws Exception
	{
		if (words.length == GAME_WORDS)
		{
			new GameViewFixture().plays(words[0], Long.parseLong(words[1]), words[2]);
		} else
		{
			new ConsumerViewFixture(words[1], words[2]).plays(words[0], Integer.parseInt(words[3]),
			        Integer.parseInt(words[4]));
		}
		System.exit(0);
	}

	private void plays(final String url, final int approvedSeconds, final int seconds) throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			question = plugin.part(AccountView.class);
			list = plugin.part(ConsumerView.class);
		});
		plugin.observes(MessageBatching.class);
		plugin.part(ClanState.class).tell(clan, true);
		consumers.belongsTo(account);
		plugin.part(ConnectionRegistry.class).setOnOpenListener(this::tellsItsState);
		plugin.part(ConnectionRegistry.class).setOnReidentifyListener(this::tellsItsState);
		plugin.part(SocketAdapter.class).connect(url);

		int left = 0;
		List<ConsumerState.Service> approved = List.of();
		for (int second = 1; second <= seconds; second++)
		{
			Thread.sleep(SECOND_MS);
			if (!PanelViewFixture.shown(question).isEmpty())
			{
				PanelViewFixture.press(question, "CONFIRM");
				says("confirmed");
				left = approvedSeconds;
			} else if (left > 0 && --left == 0)
			{
				PanelViewFixture.press(list, "STOP");
				says("stopped");
			} else if (left > 0 && left == approvedSeconds * 3 / 4)
			{
				clan = "Trial Clan";
				plugin.part(ClanState.class).tell(clan, true);
				says("joined a clan");
				tellsItsState();
			} else if (left > 0 && left == approvedSeconds / 2)
			{
				approved = consumers.services();
				becomes(OTHER, List.of(new ConsumerState.Service("another", "Another", Long.MAX_VALUE)));
			} else if (left > 0 && left == approvedSeconds / 4)
			{
				becomes(account, approved);
			}
			batching.enqueue(new MessageTypes("xp_gained", "skill", "Attack", "xp", second * 10, "delta", 10));
			plugin.ticks(1);
		}
		plugin.part(SocketAdapter.class).disconnect();
	}

	private void becomes(final String next, final List<ConsumerState.Service> approved)
	{
		consumers.belongsTo(next);
		consumers.hold(approved);
		says("plays account " + next);
		tellsItsState();
	}

	private void tellsItsState()
	{
		says("tells its state");
		batching.enqueue(new MessageTypes(SocketConstants.EVENT_IDENTITY, "rsn", name, SocketConstants.FIELD_ACCOUNT,
		        consumers.account(), "clanName", clan, "clanRank", clan == null ? null : "Recruit", "pluginVersion", SocketConstants.PLUGIN_VERSION));
		batching.enqueue(new MessageTypes("login_state", "state", "LOGGED_IN"));
		batching.enqueue(new MessageTypes("stats", "hash", "trial", "skills",
		        Map.of("Attack", Map.of("level", 1, "xp", 0))));
		plugin.ticks(1);
	}

	private static void says(final String what)
	{
		System.out.println(LocalTime.now().withNano(0) + " the player " + what);
	}
}
