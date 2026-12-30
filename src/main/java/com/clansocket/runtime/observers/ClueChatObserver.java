/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.runtime.predicates.SwitchPredicate;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.runtime.observers.ChatBaseObserver;
import com.clansocket.runtime.readers.LocationReader;
import com.clansocket.core.parsers.ClueParser;

@Singleton
public class ClueChatObserver extends ChatBaseObserver
{
	@Inject
	private SwitchPredicate streams;
	@Inject
	private LocationReader locationContext;

	@Override
	protected void handleGameChat(final String text)
	{
		if (!streams.allows(SwitchRegistry.CLUES))
		{
			return;
		}
		ClueParser.parse(text, locationContext.capture()).ifPresent(batcher::enqueue);
	}
}
