/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.emitters;

import java.util.List;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.WorldService;
import net.runelite.http.api.worlds.World;
import net.runelite.http.api.worlds.WorldResult;

import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.batching.MessageBatching;
import com.clansocket.presentation.emitters.ChatEmitter;
import com.clansocket.core.types.MessageTypes;

import lombok.extern.slf4j.Slf4j;
import com.clansocket.core.types.ClanTypes;
import com.clansocket.core.constants.IdentityConstants;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.predicates.SwitchPredicate;

@Slf4j
@Singleton
public class IdentityEmitter
{
	@Inject
	private Client client;
	@Inject
	private MessageBatching batcher;
	@Inject
	private SocketAdapter socket;
	@Inject
	private ChatEmitter chatEmitter;
	@Inject
	private WorldService worldService;
	@Inject
	private ConfigManager configManager;
	@Inject
	private SwitchPredicate streams;

	public boolean emit(final Player local, final String sessionStartIso, final boolean sessionReminderSent,
	        final ClanTypes clan)
	{
		final long accountHashLong = client.getAccountHash();
		if (accountHashLong == IdentityConstants.NO_ACCOUNT)
		{
			return sessionReminderSent;
		}
		final MessageTypes payload = buildIdentity(local, sessionStartIso, accountHashLong, clan);
		batcher.enqueue(payload);
		if (!sessionReminderSent)
		{
			chatEmitter.sessionReminder((String) payload.get("clanName"), (String) payload.get("clanRank"),
			        socket.isConnected());
			if (streams.allows(SwitchRegistry.LOOT) && !lootTrackerOn())
			{
				chatEmitter.lootTrackerOff();
			}
			return true;
		}
		return sessionReminderSent;
	}

	private boolean lootTrackerOn()
	{
		return !Boolean.FALSE.toString().equals(
		        configManager.getConfiguration(IdentityConstants.RUNELITE_GROUP, IdentityConstants.LOOT_TRACKER_KEY));
	}

	private MessageTypes buildIdentity(final Player local, final String sessionStartIso, final long accountHashLong,
	        final ClanTypes clan)
	{
		final String rsn = local.getName();
		final int world = client.getWorld();
		final List<String> worldTypeNames = client.getWorldType().stream().map(WorldType::name)
		        .collect(Collectors.toUnmodifiableList());
		final MessageTypes payload = new MessageTypes("identity", "rsn", rsn, "accountHash",
		        Long.toUnsignedString(accountHashLong), "accountType", resolveAccountType(), "world", world,
		        "worldTypes", worldTypeNames, "activity", resolveActivity(world), "clanName", clan.name, "clanRank",
		        clan.rank, "clanJoinedAt", clan.joinedAt, "clanMemberCount", clan.memberCount, "clanOnlineCount",
		        clan.onlineCount, "sessionStart", sessionStartIso, "pluginVersion", SocketConstants.PLUGIN_VERSION,
		        "schemaVersion", SocketConstants.PROTOCOL_VERSION);
		log.debug("ClanSocket identity rsn={} acct={} world={} clan={}/{} joined={} members={}/{} types={}", rsn,
		        payload.get("accountHash"), world, clan.name, clan.rank, clan.joinedAt, clan.memberCount,
		        clan.onlineCount, worldTypeNames);
		return payload;
	}

	private String resolveAccountType()
	{
		final int idx = client.getVarbitValue(VarbitID.IRONMAN);
		if (idx >= 0 && idx < IdentityConstants.ACCOUNT_TYPE_NAMES.length)
		{
			return IdentityConstants.ACCOUNT_TYPE_NAMES[idx];
		}
		return "UNKNOWN_" + idx;
	}

	private String resolveActivity(final int currentWorld)
	{
		final WorldResult result = worldService.getWorlds();
		if (result == null)
		{
			return null;
		}
		final World w = result.findWorld(currentWorld);
		return w != null ? w.getActivity() : null;
	}
}
