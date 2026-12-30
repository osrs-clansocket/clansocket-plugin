/*
 * Copyright (c) 2026, Smoke (Smoked today) <https://github.com/Varietyz>
 * Copyright (c) 2018, Lotto <https://github.com/devLotto>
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

import net.runelite.api.ScriptID;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.eventbus.Subscribe;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.ChatBaseObserver;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.readers.LocationReader;
import com.clansocket.core.constants.LogConstants;
import com.clansocket.core.parsers.LogParser;

@Singleton
public class LogChatObserver extends ChatBaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private LocationReader locationContext;

	private boolean notificationStarted;

	@Override
	protected void handleGameChat(final String text)
	{
		if (!streams.allows(SwitchRegistry.COLLECTION_LOG))
		{
			return;
		}
		final String itemName = LogParser.itemName(text, LogConstants.CHAT_PREFIX);
		if (itemName == null || itemName.isEmpty()
		        || client.getVarbitValue(VarbitID.OPTION_COLLECTION_NEW_ITEM) != LogConstants.NOTICE_CHAT_ALONE)
		{
			return;
		}
		emit(itemName);
	}

	@Subscribe
	public void onScriptPreFired(final ScriptPreFired event)
	{
		switch (event.getScriptId())
		{
			case ScriptID.NOTIFICATION_START :
				notificationStarted = true;
				break;
			case ScriptID.NOTIFICATION_DELAY :
				if (notificationStarted)
				{
					handleNotification();
					notificationStarted = false;
				}
				break;
			default :
				break;
		}
	}

	private void handleNotification()
	{
		if (!streams.allows(SwitchRegistry.COLLECTION_LOG))
		{
			return;
		}
		final String title = client.getVarcStrValue(VarClientID.NOTIFICATION_TITLE);
		if (title == null || !LogConstants.NOTIFICATION_TITLE.equalsIgnoreCase(title))
		{
			return;
		}
		final String body = client.getVarcStrValue(VarClientID.NOTIFICATION_MAIN);
		if (body == null)
		{
			return;
		}
		final String itemName = LogParser.itemName(body, LogConstants.NOTIFICATION_PREFIX);
		if (itemName == null || itemName.isEmpty())
		{
			return;
		}
		emit(itemName);
	}

	private void emit(final String itemName)
	{
		batcher.enqueue(new MessageTypes("collection_log_entry", "itemName", itemName, "itemId", null, "where",
		        locationContext.capture(), "category", null, "sourceKind", null));
	}
}
