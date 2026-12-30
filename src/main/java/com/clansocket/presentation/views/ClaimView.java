/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.util.Optional;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.runtime.observers.ClanRosterObserver;
import com.clansocket.runtime.observers.ClanTitleObserver;
import com.clansocket.runtime.state.ClaimState;
import com.clansocket.presentation.views.ConsentBaseView;
import com.clansocket.presentation.strings.ConsentStrings;

@Singleton
public class ClaimView extends ConsentBaseView
{
	private final ClanRosterObserver rosterTracker;
	private final ClanTitleObserver titlesTracker;

	@Inject
	public ClaimView(final SocketAdapter socket, final ClaimState store,
	        final ClanRosterObserver rosterTracker, final ClanTitleObserver titlesTracker) {
		super(socket, ConsentStrings.LABEL_TITLE_CLAIM, store);
		this.rosterTracker = rosterTracker;
		this.titlesTracker = titlesTracker;
	}

	@Override
	protected String subtitleFormat()
	{
		return ConsentStrings.FMT_SUBTITLE_CLAIM;
	}

	@Override
	protected String rejectConfirmMessage()
	{
		return ConsentStrings.REJECT_CONFIRM_MESSAGE_CLAIM;
	}

	@Override
	protected String responseFrameType()
	{
		return SocketConstants.WS_TYPE_CLAIM_CONSENT_RESPONSE;
	}

	@Override
	protected Optional<MessageTypes> rosterForConfirm()
	{
		return rosterTracker.currentSnapshot();
	}

	@Override
	protected Optional<MessageTypes> titlesForConfirm()
	{
		return titlesTracker.currentSnapshot();
	}
}
