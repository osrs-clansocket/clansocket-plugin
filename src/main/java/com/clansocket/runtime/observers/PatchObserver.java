/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.events.VarbitChanged;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.LocationTypes;
import com.clansocket.runtime.readers.LocationReader;
import com.clansocket.core.constants.PatchConstants;

@Singleton
public class PatchObserver extends LoginBaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private LocationReader locationContext;

	@Subscribe
	public void onVarbitChanged(final VarbitChanged event)
	{
		if (!streams.allows(SwitchRegistry.FARMING))
		{
			return;
		}
		final int varbitId = event.getVarbitId();
		if (!PatchConstants.WATCHED_VARBITS.contains(varbitId) || !isLoggedIn())
		{
			return;
		}
		final LocationTypes where = locationContext.capture();
		if (where == null)
		{
			return;
		}
		batcher.enqueue(new MessageTypes("farming_patch", "varbitId", varbitId, "value", client.getVarbitValue(varbitId),
		        "where", where));
	}
}
