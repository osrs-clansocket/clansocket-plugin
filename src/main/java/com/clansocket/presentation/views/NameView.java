/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.state.NameState;
import com.clansocket.presentation.views.ConsentBaseView;
import com.clansocket.presentation.strings.ConsentStrings;

@Singleton
public class NameView extends ConsentBaseView
{
	@Inject
	public NameView(final SocketAdapter socket, final NameState store) {
		super(socket, ConsentStrings.LABEL_TITLE_RSN, store);
	}

	@Override
	protected String subtitleFormat()
	{
		return ConsentStrings.FMT_SUBTITLE_RSN;
	}

	@Override
	protected String rejectConfirmMessage()
	{
		return ConsentStrings.REJECT_CONFIRM_MESSAGE_RSN;
	}

	@Override
	protected String responseFrameType()
	{
		return SocketConstants.WS_TYPE_RSN_VERIFY_RESPONSE;
	}
}
