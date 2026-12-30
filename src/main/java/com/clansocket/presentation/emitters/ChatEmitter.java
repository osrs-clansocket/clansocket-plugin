/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.emitters;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.util.Text;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.parsers.UrlParser;
import com.clansocket.core.rules.StringRule;
import com.clansocket.presentation.strings.ChatStrings;
import com.clansocket.presentation.strings.SocketStrings;

@Singleton
public class ChatEmitter
{
	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private ScheduledExecutorService executor;

	private ScheduledFuture<?> pendingOfflineTask;
	private boolean offlineAnnounced;
	private final Map<String, Long> reminderLastShown = new HashMap<>();

	public void pluginEnabled()
	{
		announce(ChatStrings.PLUGIN_ACTIVE);
	}

	public void pluginDisabled()
	{
		synchronized (this)
		{
			cancelPendingOffline();
			offlineAnnounced = false;
		}
		announce(ChatStrings.PLUGIN_DISABLED);
	}

	public synchronized void connected(final String url)
	{
		if (cancelPendingOffline())
		{
			return;
		}
		if (!offlineAnnounced)
		{
			return;
		}
		offlineAnnounced = false;
		announce(ChatStrings.CONNECTION + ChatStrings.LIVE_TAG + ChatStrings.STREAMING_TO_HOST + safeHost(url)
		        + ChatStrings.FULL_STOP);
	}

	public synchronized void disconnected(final String reason)
	{
		if (pendingOfflineTask != null || offlineAnnounced)
		{
			return;
		}
		pendingOfflineTask = executor.schedule(() -> announceOffline(reason), SocketConstants.DISCONNECT_GRACE_MS,
		        TimeUnit.MILLISECONDS);
	}

	public synchronized void clanReminder(final String reason, final String clanName)
	{
		final String fmt = SocketStrings.CLAN_REMINDER_MSG_BY_REASON.get(reason);
		final String key = reason + ":" + clanName;
		final long now = System.currentTimeMillis();
		if (fmt == null || StringRule.isEmpty(clanName)
		        || now - reminderLastShown.getOrDefault(key, 0L) < SocketConstants.CLAN_REMINDER_INTERVAL_MS)
		{
			return;
		}
		reminderLastShown.put(key, now);
		announce(String.format(fmt, received(clanName)));
	}

	public void sessionReminder(final String actualClanName, final String actualClanRank, final boolean connected)
	{
		final String tag = connected ? ChatStrings.LIVE_TAG : ChatStrings.OFFLINE_TAG;
		final String suffix = connected ? ChatStrings.SUFFIX_CONNECTED : ChatStrings.SUFFIX_RECONNECTING;
		final String rankPart = StringRule.isEmpty(actualClanRank) ? "" : ChatStrings.RANK_PREFIX + actualClanRank;
		final String receiver = StringRule.isEmpty(actualClanName)
		        ? ChatStrings.STREAMING_WITHOUT_CLAN
		        : ChatStrings.STREAMING_TO_CLAN + actualClanName + rankPart;
		announce(receiver + ChatStrings.STATUS + tag + suffix);
	}

	public void lootTrackerOff()
	{
		announce(ChatStrings.LOOT_TRACKER_OFF);
	}

	public void serverBroadcast(final String message)
	{
		if (StringRule.isEmpty(message))
		{
			return;
		}
		write(received(message));
	}

	private void write(final String line)
	{
		clientThread.invokeLater(() ->
		{
			if (client.getGameState() != GameState.LOGGED_IN)
			{
				return;
			}
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", line, null);
		});
	}

	private synchronized void announceOffline(final String reason)
	{
		pendingOfflineTask = null;
		offlineAnnounced = true;
		final String suffix = StringRule.isNotEmpty(reason)
		        ? ChatStrings.REASON_OPEN + received(reason) + ChatStrings.REASON_CLOSE
		        : "";
		announce(ChatStrings.CONNECTION + ChatStrings.OFFLINE_TAG + suffix + ChatStrings.SUFFIX_RECONNECTING);
	}

	private synchronized boolean cancelPendingOffline()
	{
		if (pendingOfflineTask == null)
		{
			return false;
		}
		pendingOfflineTask.cancel(false);
		pendingOfflineTask = null;
		return true;
	}

	private void announce(final String text)
	{
		write(ChatStrings.BRAND_PREFIX + text);
	}

	private static String received(final String text)
	{
		return Text.escapeJagex(Text.unescapeJagex(text));
	}

	private static String safeHost(final String url)
	{
		return url == null ? ChatStrings.UNKNOWN_HOST : UrlParser.host(url);
	}
}
