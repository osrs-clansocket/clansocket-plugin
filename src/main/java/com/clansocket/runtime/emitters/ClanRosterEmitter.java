/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.emitters;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.clan.ClanID;
import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanSettings;

import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.runtime.emitters.CaptureEmitter;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.ClanRosterTypes;
import com.clansocket.runtime.resolvers.ClanResolver;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public final class ClanRosterEmitter extends CaptureEmitter
{
	@Inject
	public ClanRosterEmitter() {
		super("members", "roster", log);
	}

	@Override
	protected Optional<MessageTypes> buildSnapshot()
	{
		final ClanSettings clan = client.getClanSettings(ClanID.CLAN);
		if (clan == null || clan.getMembers() == null)
		{
			return Optional.empty();
		}
		final List<ClanRosterTypes> members = buildMembers(clan);
		final String fingerprint = FingerprintHashing
		        .of(members.stream().map(m -> m.name + "|" + m.rank + "|" + m.joinedAt).toArray());
		return Optional.of(
		        new MessageTypes("clan_roster", "clanName", clan.getName(), "fingerprint", fingerprint, "members", members));
	}

	private static List<ClanRosterTypes> buildMembers(final ClanSettings clan)
	{
		final List<ClanMember> raw = clan.getMembers();
		final List<ClanRosterTypes> out = new ArrayList<>(raw.size());
		for (final ClanMember member : raw)
		{
			out.add(new ClanRosterTypes(member.getName(), ClanResolver.rankTitle(clan, member.getRank()),
			        joinIso(member)));
		}
		return Collections.unmodifiableList(out);
	}

	private static String joinIso(final ClanMember member)
	{
		final LocalDate join = member.getJoinDate();
		return join != null ? join.toString() : null;
	}
}
