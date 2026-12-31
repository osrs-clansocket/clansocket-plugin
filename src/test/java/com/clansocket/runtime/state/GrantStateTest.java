/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.state.GrantState;

public class GrantStateTest
{
	private static final long NOW = 1_000_000L;

	private static GrantState granted(final boolean snapshot)
	{
		final GrantState grant = new GrantState();
		grant.start(new GrantState.View(7L, "Clan owner", Arrays.asList("streamBank", "streamXpGains"), snapshot,
		        NOW + 60_000L));
		return grant;
	}

	@Test
	public void snapshotKeepsFirstItemPerSwitch()
	{
		final GrantState grant = granted(true);
		assertTrue(grant.offer(SwitchRegistry.BANK, new MessageTypes("bank_open"), NOW));
		assertFalse(grant.offer(SwitchRegistry.BANK, new MessageTypes("bank_close"), NOW));
		assertFalse(grant.covers(SwitchRegistry.BANK, NOW));
		assertTrue(grant.covers(SwitchRegistry.XP_GAINS, NOW));
	}

	@Test
	public void aSnapshotOfTheInventorySwitchKeepsEachOfItsContainers()
	{
		final GrantState grant = new GrantState();
		grant.start(new GrantState.View(7L, "Clan owner", Arrays.asList("streamInventory"), true, NOW + 60_000L));
		for (final String container : new String[] {"INVENTORY", "EQUIPMENT", "SEED_VAULT"})
		{
			assertTrue(container, grant.offer(SwitchRegistry.INVENTORY,
			        new MessageTypes("container", "containerLabel", container), NOW));
		}
	}

	@Test
	public void windowKeepsEveryItem()
	{
		final GrantState grant = granted(false);
		grant.offer(SwitchRegistry.XP_GAINS, new MessageTypes("xp_gained"), NOW);
		grant.offer(SwitchRegistry.XP_GAINS, new MessageTypes("xp_gained"), NOW);
		final GrantState.Drained drained = grant.drain().orElseThrow();
		assertEquals(7L, drained.getRequestId());
		assertEquals(2, drained.getItems().size());
		assertEquals("streamXpGains", drained.getItems().get(0).get("switch"));
	}

	@Test
	public void unlistedSwitchIsNotCovered()
	{
		assertFalse(granted(false).offer(SwitchRegistry.LOCATION, new MessageTypes("location"), NOW));
	}

	@Test
	public void grantEndsAtItsDeadline()
	{
		final GrantState grant = granted(false);
		assertFalse(grant.covers(SwitchRegistry.BANK, NOW + 60_001L));
		assertFalse(grant.current(NOW + 60_001L).isPresent());
	}

	@Test
	public void endDropsUnsentItems()
	{
		final GrantState grant = granted(false);
		grant.offer(SwitchRegistry.BANK, new MessageTypes("bank_open"), NOW);
		grant.end(7L);
		assertFalse(grant.drain().isPresent());
		assertFalse(grant.covers(SwitchRegistry.BANK, NOW));
	}

	@Test
	public void endOfAnotherRequestKeepsTheGrant()
	{
		final GrantState grant = granted(false);
		grant.end(8L);
		assertTrue(grant.covers(SwitchRegistry.BANK, NOW));
	}

	@Test
	public void switchKeysDropUnknownAndRepeated()
	{
		final List<String> keys = GrantState.switchKeysOf(Arrays.asList("streamBank", "streamEverything", "streamBank"));
		assertEquals(Arrays.asList("streamBank"), keys);
	}
}
