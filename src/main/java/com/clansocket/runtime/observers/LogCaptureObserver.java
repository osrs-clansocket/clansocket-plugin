/*
 * Copyright (c) 2026, Smoke (Smoked today) <https://github.com/Varietyz>
 * Copyright (c) 2021, andmcadams
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.clansocket.runtime.observers;

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.GameState;
import net.runelite.api.MenuAction;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.RuneScapeProfileChanged;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.LoginBaseObserver;
import com.clansocket.core.collections.IntegerCollection;
import com.clansocket.runtime.resolvers.ItemResolver;

import lombok.extern.slf4j.Slf4j;
import com.clansocket.core.constants.LogConstants;
import com.clansocket.runtime.builders.LogCaptureBuilder;

@Slf4j
@Singleton
public class LogCaptureObserver extends LoginBaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private ItemResolver itemNames;

	private final IntegerCollection accumulator = new IntegerCollection();
	private int lastItemTick = -1;
	private boolean autoScrapeFired;

	@Override
	protected void onLoginScreen()
	{
		reset();
	}

	@Override
	protected void onOtherGameState(final GameState state)
	{
		if (state != GameState.HOPPING)
		{
			reset();
		}
	}

	@Subscribe
	public void onRuneScapeProfileChanged(final RuneScapeProfileChanged event)
	{
		reset();
	}

	@Subscribe
	public void onVarbitChanged(final VarbitChanged event)
	{
		if (event.getVarbitId() == VarbitID.COLLECTION_POH_HOST_BOOK_OPEN && isAdventureLogOpen())
		{
			log.debug("ClanSocket clog: adventure log opened mid-scrape, discarding partial accumulator");
			reset();
		}
	}

	@Subscribe
	public void onScriptPreFired(final ScriptPreFired event)
	{
		if (event.getScriptId() != LogConstants.ITEM_SCRIPT_ID || isAdventureLogOpen()
		        || !streams.allows(SwitchRegistry.COLLECTION_LOG))
		{
			return;
		}
		final Object[] args = event.getScriptEvent() == null ? null : event.getScriptEvent().getArguments();
		if (!holdsItem(args))
		{
			return;
		}
		accumulator.put((Integer) args[LogConstants.ARG_INDEX_ITEM_ID],
		        (Integer) args[LogConstants.ARG_INDEX_QUANTITY]);
		lastItemTick = client.getTickCount();
	}

	@Subscribe
	public void onScriptPostFired(final ScriptPostFired event)
	{
		if (event.getScriptId() != LogConstants.SETUP_SCRIPT_ID)
		{
			return;
		}
		if (isAdventureLogOpen())
		{
			accumulator.clear();
			return;
		}
		if (autoScrapeFired || !streams.allows(SwitchRegistry.COLLECTION_LOG))
		{
			return;
		}
		autoScrapeFired = true;
		client.menuAction(-1, LogConstants.AUTO_SCRAPE_WIDGET_ID, MenuAction.CC_OP, 1, -1, "Search", null);
		client.runScript(LogConstants.AUTO_SCRAPE_RUN_SCRIPT_ID);
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (lastItemTick < 0 || accumulator.isEmpty()
		        || client.getTickCount() - lastItemTick < LogConstants.FLUSH_QUIESCENCE_TICKS)
		{
			return;
		}
		if (!streams.allows(SwitchRegistry.COLLECTION_LOG))
		{
			reset();
			return;
		}
		batcher.enqueue(LogCaptureBuilder.build(accumulator, itemNames));
		log.debug("ClanSocket clog snapshot flushed: {} items", accumulator.size());
		reset();
	}

	private void reset()
	{
		accumulator.clear();
		lastItemTick = -1;
		autoScrapeFired = false;
	}

	private boolean isAdventureLogOpen()
	{
		return client.getVarbitValue(VarbitID.COLLECTION_POH_HOST_BOOK_OPEN) == 1;
	}

	private static boolean holdsItem(final Object[] args)
	{
		return args != null && args.length >= LogConstants.MIN_SCRIPT_ARGS
		        && args[LogConstants.ARG_INDEX_ITEM_ID] instanceof Integer
		        && args[LogConstants.ARG_INDEX_QUANTITY] instanceof Integer
		        && (Integer) args[LogConstants.ARG_INDEX_QUANTITY] > 0;
	}
}
