/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.emitters.StateEmitter;

import lombok.Value;

@Singleton
public class GrantState
{
	@Value
	public static class View
	{
		long requestId;
		String requester;
		List<String> switchKeys;
		boolean snapshot;
		long endsAtMs;
	}

	@Value
	public static class Drained
	{
		long requestId;
		List<Map<String, Object>> items;
	}

	private static final String PART = ":";
	private final Object lock = new Object();
	private final StateEmitter changes = new StateEmitter();
	private final Set<String> delivered = new HashSet<>();
	private final List<Map<String, Object>> items = new ArrayList<>();
	private View current;
	private long itemsRequestId;

	public void start(final View grant)
	{
		synchronized (lock)
		{
			current = grant;
			delivered.clear();
			items.clear();
		}
		fire();
	}

	public boolean covers(final SwitchRegistry gate, final long nowMs)
	{
		synchronized (lock)
		{
			return coversLocked(gate, nowMs);
		}
	}

	public boolean offer(final SwitchRegistry gate, final Object event, final long nowMs)
	{
		synchronized (lock)
		{
			final String part = partOf(gate, event);
			if (!coversLocked(gate, nowMs) || current.isSnapshot() && delivered.contains(part))
			{
				return false;
			}
			final Map<String, Object> item = new LinkedHashMap<>();
			item.put(SocketConstants.WS_FIELD_SWITCH, gate.configKey());
			item.put(SocketConstants.WS_FIELD_EVENT, event);
			items.add(item);
			itemsRequestId = current.getRequestId();
			delivered.add(part);
			return true;
		}
	}

	public Optional<Drained> drain()
	{
		synchronized (lock)
		{
			if (items.isEmpty())
			{
				return Optional.empty();
			}
			final Drained out = new Drained(itemsRequestId, new ArrayList<>(items));
			items.clear();
			return Optional.of(out);
		}
	}

	public Optional<View> current(final long nowMs)
	{
		synchronized (lock)
		{
			expireLocked(nowMs);
			return Optional.ofNullable(current);
		}
	}

	public boolean holds(final long requestId)
	{
		synchronized (lock)
		{
			return current != null && current.getRequestId() == requestId;
		}
	}

	public void end(final long requestId)
	{
		synchronized (lock)
		{
			if (current == null || current.getRequestId() != requestId)
			{
				return;
			}
			current = null;
			items.clear();
		}
		fire();
	}

	public void endAny()
	{
		synchronized (lock)
		{
			if (current == null)
			{
				return;
			}
			current = null;
			items.clear();
		}
		fire();
	}

	public void addListener(final Runnable listener)
	{
		changes.addListener(listener);
	}

	private boolean coversLocked(final SwitchRegistry gate, final long nowMs)
	{
		expireLocked(nowMs);
		if (current == null || !current.getSwitchKeys().contains(gate.configKey()))
		{
			return false;
		}
		return !current.isSnapshot() || !delivered.contains(gate.configKey());
	}

	static String partOf(final SwitchRegistry gate, final Object event)
	{
		if (!(event instanceof MessageTypes))
		{
			return gate.configKey();
		}
		final MessageTypes typed = (MessageTypes) event;
		if (SocketConstants.EVENT_CONTAINER.equals(typed.type()))
		{
			return gate.configKey() + PART + typed.get(SocketConstants.FIELD_CONTAINER_LABEL);
		}
		if (typed.type() != null && typed.type().startsWith(SocketConstants.EVENT_COMBAT_ACHIEVEMENTS_PREFIX))
		{
			return gate.configKey() + PART + typed.type();
		}
		return gate.configKey();
	}

	private void expireLocked(final long nowMs)
	{
		if (current != null && nowMs > current.getEndsAtMs())
		{
			current = null;
		}
	}

	private void fire()
	{
		changes.fire();
	}

	public static List<String> switchKeysOf(final Collection<String> requested)
	{
		return requested.stream().distinct().filter(key -> SwitchRegistry.byConfigKey(key).isPresent())
		        .collect(Collectors.toList());
	}
}
