/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.emitters;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.clan.ClanID;
import net.runelite.api.clan.ClanRank;
import net.runelite.api.clan.ClanSettings;
import net.runelite.api.clan.ClanTitle;

import com.clansocket.core.hashing.FingerprintHashing;
import com.clansocket.runtime.emitters.CaptureEmitter;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.ClanTitleTypes;

import lombok.extern.slf4j.Slf4j;
import com.clansocket.core.constants.ClanConstants;

@Slf4j
@Singleton
public final class ClanTitleEmitter extends CaptureEmitter
{
	@Inject
	public ClanTitleEmitter() {
		super("titles", "titles", log);
	}

	@Override
	protected Optional<MessageTypes> buildSnapshot()
	{
		final ClanSettings clan = client.getClanSettings(ClanID.CLAN);
		if (clan == null)
		{
			return Optional.empty();
		}
		final List<ClanTitleTypes> titles = collectTitles(clan);
		if (titles.isEmpty())
		{
			return Optional.empty();
		}
		final String fingerprint = FingerprintHashing
		        .of(titles.stream().map(t -> t.rank + "|" + t.titleId + "|" + t.title).toArray());
		return Optional.of(new MessageTypes("clan_titles_snapshot", "clanName", clan.getName(), "fingerprint", fingerprint,
		        "titles", titles));
	}

	private static List<ClanTitleTypes> collectTitles(final ClanSettings clan)
	{
		final List<ClanTitleTypes> out = new ArrayList<>();
		final Set<Integer> seenIds = new HashSet<>();
		for (int r = ClanConstants.RANK_MIN; r <= ClanConstants.RANK_MAX; r++)
		{
			final ClanTitle title = clan.titleForRank(new ClanRank(r));
			if (title == null)
			{
				continue;
			}
			if (seenIds.add(title.getId()))
			{
				out.add(new ClanTitleTypes(r, title.getId(), title.getName()));
			}
		}
		return Collections.unmodifiableList(out);
	}
}
