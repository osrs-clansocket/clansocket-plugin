/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.state;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.runtime.emitters.StateEmitter;

import lombok.Value;

@Singleton
public class ConsumerState
{
	@Value
	public static class Service
	{
		String grantId;
		String name;
		long expiresAtMs;
	}

	private final StateEmitter changes = new StateEmitter();
	private final StateEmitter accounts = new StateEmitter();
	private final Map<String, List<Service>> changed = new HashMap<>();
	private final ClanState clan;
	private List<Service> held = List.of();
	private String account;

	@Inject
	public ConsumerState(final ClanState clan) {
		this.clan = clan;
	}

	public void belongsTo(final String next)
	{
		synchronized (this)
		{
			if (Objects.equals(account, next))
			{
				return;
			}
			account = next;
			held = List.of();
		}
		accounts.fire();
	}

	public synchronized String account()
	{
		return account;
	}

	public synchronized List<Service> services()
	{
		final long now = System.currentTimeMillis();
		held = held.stream().filter(service -> service.getExpiresAtMs() > now)
		        .collect(Collectors.toUnmodifiableList());
		return held;
	}

	public synchronized void hold(final List<Service> saved)
	{
		held = List.copyOf(saved);
	}

	public void add(final Service service)
	{
		synchronized (this)
		{
			final List<Service> next = without(service.getGrantId());
			next.add(service);
			change(next);
		}
		changes.fire();
	}

	public void end(final String grantId)
	{
		synchronized (this)
		{
			change(without(grantId));
		}
		changes.fire();
	}

	public synchronized Map<String, List<Service>> unsaved()
	{
		final Map<String, List<Service>> taken = new HashMap<>(changed);
		changed.clear();
		return taken;
	}

	public boolean isAlone()
	{
		return clan.told().isWithout() && services().isEmpty();
	}

	public List<String> grantIds()
	{
		return services().stream().map(Service::getGrantId).collect(Collectors.toList());
	}

	public void addListener(final Runnable listener)
	{
		changes.addListener(listener);
	}

	public void addAccountListener(final Runnable listener)
	{
		accounts.addListener(listener);
	}

	private void change(final List<Service> next)
	{
		held = List.copyOf(next);
		changed.put(account, held);
	}

	private List<Service> without(final String grantId)
	{
		final List<Service> kept = new ArrayList<>(services());
		kept.removeIf(service -> service.getGrantId().equals(grantId));
		return kept;
	}
}
