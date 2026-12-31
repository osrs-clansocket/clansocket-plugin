/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.rules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.Test;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;

public class BatchRuleTest
{
	private static final int TICK = 7;

	private static MessageTypes batch(final Integer... sizes)
	{
		return new MessageTypes(SocketConstants.WS_TYPE_BATCH, "tick", TICK, SocketConstants.WS_FIELD_EVENTS,
		        Arrays.asList(sizes));
	}

	private static List<Integer> sizes(final MessageTypes batch)
	{
		return ((List<?>) batch.get(SocketConstants.WS_FIELD_EVENTS)).stream().map(Integer.class::cast)
		        .collect(Collectors.toList());
	}

	private static int bytes(final MessageTypes batch)
	{
		return sizes(batch).stream().mapToInt(Integer::intValue).sum();
	}

	private static List<Integer> sent(final List<MessageTypes> parts)
	{
		final List<Integer> events = new ArrayList<>();
		parts.forEach(part -> events.addAll(sizes(part)));
		return events;
	}

	@Test
	public void aBatchWithinTheLimitsLeavesAsItIs()
	{
		final MessageTypes whole = batch(1, SocketConstants.FRAME_MAX_BYTES - 1);
		final List<MessageTypes> parts = BatchRule.parts(whole, BatchRuleTest::bytes);
		assertEquals(1, parts.size());
		assertSame(whole, parts.get(0));
	}

	@Test
	public void aBatchAboveTheFrameLimitLeavesInPartsThatHoldEachEventOnceInOrder()
	{
		final Integer[] events = {400_000, 300_000, 200_000, 100_000, 500_000};
		final List<MessageTypes> parts = BatchRule.parts(batch(events), BatchRuleTest::bytes);
		assertEquals(Arrays.asList(events), sent(parts));
		assertTrue(parts.stream().allMatch(part -> bytes(part) <= SocketConstants.FRAME_MAX_BYTES));
		assertTrue(parts.stream().allMatch(part -> part.get("tick").equals(TICK)));
	}

	@Test
	public void aBatchOfMoreEventsThanOneSendAllowsLeavesInParts()
	{
		final Integer[] events = IntStream.rangeClosed(0, SocketConstants.DRAIN_BURST_EVENTS).boxed()
		        .toArray(Integer[]::new);
		final List<MessageTypes> parts = BatchRule.parts(batch(events), BatchRuleTest::bytes);
		assertEquals(2, parts.size());
		assertEquals(Arrays.asList(events), sent(parts));
	}

	@Test
	public void anEventAboveTheLimitLeavesAloneAndTakesNoOtherWithIt()
	{
		final int over = SocketConstants.FRAME_MAX_BYTES + 1;
		final List<MessageTypes> parts = BatchRule.parts(batch(1, over, 2), BatchRuleTest::bytes);
		assertEquals(List.of(1, 2), sent(parts));
	}

	@Test
	public void theWarningCountsTheBytesTheRelayCountsAndNoCharacters()
	{
		final int bytesEach = 3;
		final int characters = SocketConstants.PAYLOAD_WARN_BYTES / bytesEach + 1;
		assertTrue(BatchRule.nearsTheLimit("\u20ac".repeat(characters)));
		assertFalse(BatchRule.nearsTheLimit("a".repeat(characters)));
		assertFalse(BatchRule.nearsTheLimit("a".repeat(SocketConstants.PAYLOAD_WARN_BYTES)));
	}

	@Test
	public void aBatchHoldingAnIdentityPassesTheHeldQueue()
	{
		final MessageTypes identity = new MessageTypes(SocketConstants.EVENT_IDENTITY, "rsn", "a");
		final MessageTypes level = new MessageTypes("level", "skill", "ATTACK");
		final MessageTypes held = batch();
		held.put(SocketConstants.WS_FIELD_EVENTS, List.of(level, identity));
		assertTrue(BatchRule.identifies(held));
		held.put(SocketConstants.WS_FIELD_EVENTS, List.of(level));
		assertFalse(BatchRule.identifies(held));
	}

	@Test
	public void onlyABatchIsNumberedOrIdentifies()
	{
		final MessageTypes response = new MessageTypes(SocketConstants.WS_TYPE_DATA_REQUEST_ITEMS, "items", 1);
		assertFalse(BatchRule.isBatch(response));
		assertFalse(BatchRule.identifies(response));
		assertFalse(BatchRule.isBatch("text"));
		assertTrue(BatchRule.isBatch(batch()));
	}

	@Test
	public void aBatchWeighsItsFrameAndItsEventsAndAnythingElseOne()
	{
		assertEquals(4, BatchRule.weight(batch(1, 1, 1)));
		assertEquals(1, BatchRule.weight(batch()));
		assertEquals(1, BatchRule.weight("text"));
	}
}
