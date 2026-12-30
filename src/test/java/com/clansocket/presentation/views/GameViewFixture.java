/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import javax.swing.SwingUtilities;

import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.observers.SessionObserverFixture;

final class GameViewFixture
{
	private static final long BEAT_MS = 100L;
	private static final int PATIENCE_TICKS = 900;
	private static final int LAST_TICKS = 20;

	private AccountView question;
	private boolean isApproved;

	void plays(final String url, final long account, final String name) throws Exception
	{
		final SessionObserverFixture session = new SessionObserverFixture(name, account, this::passes);
		SwingUtilities.invokeAndWait(() -> question = session.part(AccountView.class));
		session.arrives(url);
		System.out.println("the player is in the game and waits for a service");
		for (int i = 0; i < PATIENCE_TICKS && !isApproved; i++)
		{
			session.ticks(1);
		}
		session.ticks(LAST_TICKS);
		System.out.println("the player plays, approved: " + isApproved);
		session.plays();
		session.ticks(LAST_TICKS);
		session.leaves();
		session.ticks(LAST_TICKS);
		session.part(SocketAdapter.class).disconnect();
		System.out.println("the player left");
	}

	private void passes() throws Exception
	{
		Thread.sleep(BEAT_MS);
		if (question != null && !PanelViewFixture.shown(question).isEmpty())
		{
			PanelViewFixture.press(question, "CONFIRM");
			isApproved = true;
		}
	}
}
