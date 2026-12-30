/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.presentation.strings.ConsentStrings;
import com.clansocket.presentation.views.ConsentBaseView;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.state.AccountState;

@Singleton
public class AccountView extends ConsentBaseView
{
	@Inject
	public AccountView(final SocketAdapter socket, final AccountState store) {
		super(socket, ConsentStrings.LABEL_TITLE_PLAYER, store);
	}

	@Override
	protected String subtitleFormat()
	{
		return ConsentStrings.FMT_SUBTITLE_PLAYER;
	}

	@Override
	protected String rejectConfirmMessage()
	{
		return ConsentStrings.REJECT_CONFIRM_MESSAGE_PLAYER;
	}

	@Override
	protected String responseFrameType()
	{
		return SocketConstants.WS_TYPE_PLAYER_CONSENT_RESPONSE;
	}
}
