/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.ConsentRequestTypes;
import com.clansocket.presentation.strings.ConsentStrings;
import com.clansocket.presentation.formatters.RequestFormatter;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.coordinators.RequestCoordinator;
import com.clansocket.runtime.state.RequestState;

@Singleton
public class RequestView extends ConsentBaseView
{
	private final RequestCoordinator coordinator;

	@Inject
	public RequestView(final SocketAdapter socket, final RequestState store, final RequestCoordinator coordinator) {
		super(socket, ConsentStrings.LABEL_TITLE_DATA, store);
		this.coordinator = coordinator;
	}

	@Override
	protected String subtitleFormat()
	{
		return ConsentStrings.FMT_SUBTITLE_DATA;
	}

	@Override
	protected String rejectConfirmMessage()
	{
		return ConsentStrings.REJECT_CONFIRM_MESSAGE_DATA;
	}

	@Override
	protected String responseFrameType()
	{
		return SocketConstants.WS_TYPE_DATA_REQUEST_RESPONSE;
	}

	@Override
	protected String subtitleFor(final ConsentRequestTypes view)
	{
		final RequestState.Request request = (RequestState.Request) view;
		return RequestFormatter.subtitle(request.getRequestingDisplayName(), request.getRequester(),
		        request.getSwitchKeys(), RequestFormatter.scope(request.isSnapshot(), request.getSeconds()));
	}

	@Override
	protected void onConfirmed(final ConsentRequestTypes view)
	{
		coordinator.start((RequestState.Request) view);
	}
}
