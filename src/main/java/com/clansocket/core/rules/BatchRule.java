/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.rules;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;

public final class BatchRule
{
	private BatchRule() {
	}

	public static List<MessageTypes> parts(final MessageTypes batch, final ToIntFunction<MessageTypes> bytes)
	{
		final List<MessageTypes> found = new ArrayList<>();
		split(batch, bytes, found);
		return found;
	}

	public static int bytes(final String json)
	{
		return json.getBytes(StandardCharsets.UTF_8).length;
	}

	public static boolean nearsTheLimit(final String json)
	{
		return bytes(json) > SocketConstants.PAYLOAD_WARN_BYTES;
	}

	public static boolean isBatch(final Object payload)
	{
		return payload instanceof MessageTypes
		        && SocketConstants.WS_TYPE_BATCH.equals(((MessageTypes) payload).type());
	}

	public static boolean identifies(final Object payload)
	{
		return identity(payload).isPresent();
	}

	public static Optional<MessageTypes> identity(final Object payload)
	{
		return typed(payload, SocketConstants.EVENT_IDENTITY).findFirst();
	}

	public static boolean logsOut(final Object payload)
	{
		return typed(payload, SocketConstants.EVENT_LOGIN_STATE)
		        .anyMatch(event -> SocketConstants.STATE_LOGGED_OUT.equals(event.get(SocketConstants.FIELD_STATE)));
	}

	public static boolean isTelemetry(final Object payload)
	{
		return isBatch(payload) && !identifies(payload) && !logsOut(payload);
	}

	public static OptionalLong requestOf(final Object payload)
	{
		if (!(payload instanceof MessageTypes)
		        || !SocketConstants.WS_TYPE_DATA_REQUEST_ITEMS.equals(((MessageTypes) payload).type()))
		{
			return OptionalLong.empty();
		}
		final Object id = ((MessageTypes) payload).get(SocketConstants.WS_FIELD_REQUEST_ID);
		return id instanceof Number ? OptionalLong.of(((Number) id).longValue()) : OptionalLong.empty();
	}

	public static boolean listsApprovals(final Object payload)
	{
		return payload instanceof MessageTypes
		        && SocketConstants.WS_TYPE_PLAYER_GRANTS.equals(((MessageTypes) payload).type());
	}

	public static boolean namesThePlayer(final MessageTypes event)
	{
		return SocketConstants.EVENT_IDENTITY.equals(event.type())
		        || SocketConstants.EVENT_LOGIN_STATE.equals(event.type());
	}

	public static boolean belongsToLogin(final Object payload)
	{
		return payload instanceof MessageTypes
		        && !SocketConstants.WS_TYPE_HELLO.equals(((MessageTypes) payload).type());
	}

	private static Stream<MessageTypes> typed(final Object payload, final String type)
	{
		return isBatch(payload)
		        ? events(payload).stream().filter(MessageTypes.class::isInstance).map(MessageTypes.class::cast)
		                .filter(event -> type.equals(event.type()))
		        : Stream.empty();
	}

	public static List<?> events(final Object payload)
	{
		final Object held = ((MessageTypes) payload).get(SocketConstants.WS_FIELD_EVENTS);
		return held instanceof List ? (List<?>) held : List.of();
	}

	public static int weight(final Object payload)
	{
		return isBatch(payload) ? 1 + events(payload).size() : 1;
	}

	private static void split(final MessageTypes batch, final ToIntFunction<MessageTypes> bytes,
	        final List<MessageTypes> found)
	{
		final List<?> events = (List<?>) batch.get(SocketConstants.WS_FIELD_EVENTS);
		if (events.size() <= SocketConstants.DRAIN_BURST_EVENTS
		        && bytes.applyAsInt(batch) <= SocketConstants.FRAME_MAX_BYTES)
		{
			found.add(batch);
			return;
		}
		if (events.size() < 2)
		{
			return;
		}
		final int middle = events.size() / 2;
		split(holding(batch, events.subList(0, middle)), bytes, found);
		split(holding(batch, events.subList(middle, events.size())), bytes, found);
	}

	private static MessageTypes holding(final MessageTypes batch, final List<?> events)
	{
		final MessageTypes part = (MessageTypes) batch.clone();
		part.put(SocketConstants.WS_FIELD_EVENTS, new ArrayList<>(events));
		return part;
	}
}
