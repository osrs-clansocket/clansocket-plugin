/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.resolvers;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.clan.ClanChannel;
import net.runelite.api.clan.ClanID;
import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanRank;
import net.runelite.api.clan.ClanSettings;
import net.runelite.api.clan.ClanTitle;

import com.clansocket.core.rules.StringRule;
import com.clansocket.core.types.ClanTypes;

@Singleton
public final class ClanResolver
{
	private final Client client;

	@Inject
	public ClanResolver(final Client client) {
		this.client = client;
	}

	public ClanTypes resolve(final String rsn)
	{
		final ClanSettings clan = client.getClanSettings(ClanID.CLAN);
		if (clan == null)
		{
			return ClanTypes.EMPTY;
		}
		final ClanMember me = clan.findMember(rsn);
		final String rank = resolveRank(clan, me);
		final String joinedAt = me != null && me.getJoinDate() != null ? me.getJoinDate().toString() : null;
		final Integer memberCount = clan.getMembers() != null ? clan.getMembers().size() : null;
		final ClanChannel channel = client.getClanChannel(ClanID.CLAN);
		final Integer onlineCount = channel != null && channel.getMembers() != null
		        ? channel.getMembers().size()
		        : null;
		return new ClanTypes(clan.getName(), rank, joinedAt, memberCount, onlineCount);
	}

	public String currentClanName()
	{
		final ClanChannel channel = client.getClanChannel();
		if (channel != null && channel.getName() != null)
		{
			return channel.getName();
		}
		final ClanSettings settings = client.getClanSettings(ClanID.CLAN);
		return settings == null ? null : settings.getName();
	}

	public static String rankTitle(final ClanSettings clan, final ClanRank rank)
	{
		if (rank == null)
		{
			return null;
		}
		final ClanTitle title = clan.titleForRank(rank);
		return title != null && StringRule.isNotEmpty(title.getName()) ? title.getName() : "rank-" + rank.getRank();
	}

	private static String resolveRank(final ClanSettings clan, final ClanMember me)
	{
		return me == null ? null : rankTitle(clan, me.getRank());
	}
}
