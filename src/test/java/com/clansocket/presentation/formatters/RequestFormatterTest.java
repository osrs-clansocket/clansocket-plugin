/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.formatters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;
import com.clansocket.presentation.formatters.RequestFormatter;

public class RequestFormatterTest
{
	@Test
	public void scopeNamesSnapshotMinutesOrSeconds()
	{
		assertEquals("one snapshot", RequestFormatter.scope(true, 300));
		assertEquals("1 minute", RequestFormatter.scope(false, 60));
		assertEquals("5 minutes", RequestFormatter.scope(false, 300));
		assertEquals("90 seconds", RequestFormatter.scope(false, 90));
	}

	@Test
	public void switchListJoinsLabels()
	{
		assertEquals("Bank", RequestFormatter.switchList(Collections.singletonList("streamBank")));
		assertEquals("Skills snapshot, Bank and Loot",
		        RequestFormatter.switchList(Arrays.asList("streamSkillsSnapshot", "streamBank", "streamLoot")));
	}

	@Test
	public void subtitleNamesRequesterAndSite()
	{
		final String text = RequestFormatter.subtitle("OSRS Clans", "Clan owner <Zezima>",
		        Collections.singletonList("streamBank"), RequestFormatter.scope(true, 60));
		assertTrue(text.contains("<b>Clan owner &lt;Zezima&gt;</b> asks through OSRS Clans to read your Bank."));
		assertTrue(text.contains("This covers one snapshot."));
	}

	@Test
	public void subtitleWithoutRequesterNamesTheSite()
	{
		final String text = RequestFormatter.subtitle("OSRS Clans", "", Collections.singletonList("streamBank"),
		        RequestFormatter.scope(false, 300));
		assertTrue(text.contains("<b>OSRS Clans</b> asks to read your Bank. This covers 5 minutes."));
	}

	@Test
	public void aConsentShowsTheMarkupOfItsNamesAsText()
	{
		final String format = "%2$s|<b>%3$s</b>|%4$s";
		assertEquals("OSRS Clans|<b>Zezima</b>|Varietyz",
		        RequestFormatter.consent(format, "OSRS Clans", "Zezima", "Varietyz"));
		assertEquals("&lt;img src=x&gt;|<b>&lt;/b&gt;Bane</b>|A &amp; B",
		        RequestFormatter.consent(format, "<img src=x>", "</b>Bane", "A & B"));
		assertEquals("|<b></b>|", RequestFormatter.consent(format, null, null, null));
	}

	@Test
	public void anUnknownSwitchShowsItsMarkupAsText()
	{
		assertEquals("Bank and &lt;img src=x&gt;",
		        RequestFormatter.switchList(Arrays.asList("streamBank", "<img src=x>")));
	}
}
