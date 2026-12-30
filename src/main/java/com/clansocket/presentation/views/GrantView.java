/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.awt.Dimension;
import java.util.Optional;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.state.GrantState;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.presentation.formatters.RequestFormatter;
import com.clansocket.presentation.layouts.ConsentLayout;
import com.clansocket.presentation.constants.ConsentConstants;
import com.clansocket.presentation.strings.ConsentStrings;

@Singleton
public class GrantView extends JPanel
{
	private final SocketAdapter socket;
	private final GrantState grant;
	private final ConsentLayout layout;

	@Inject
	public GrantView(final SocketAdapter socket, final GrantState grant) {
		this.socket = socket;
		this.grant = grant;
		this.layout = new ConsentLayout(this, ConsentStrings.LABEL_TITLE_GRANT,
		        ConsentLayout.actionButton(ConsentStrings.LABEL_STOP, ConsentConstants.BTN_REJECT, e -> stop()));
		layout.applyPulse(ConsentConstants.PULSE_GREEN);
		grant.addListener(() -> SwingUtilities.invokeLater(this::refresh));
		new Timer(ConsentConstants.GRANT_REFRESH_MS, e -> refresh()).start();
		SwingUtilities.invokeLater(this::refresh);
	}

	private void refresh()
	{
		final Optional<GrantState.View> view = grant.current(System.currentTimeMillis());
		setVisible(view.isPresent());
		view.ifPresent(v ->
		{
			layout.applySubtitle(RequestFormatter.grantSubtitle(v.getRequester(), v.getSwitchKeys()));
			layout.applyCountdown(v.getEndsAtMs() - SocketConstants.DATA_GRANT_SLACK_MS - System.currentTimeMillis());
		});
		revalidate();
		repaint();
	}

	private void stop()
	{
		final Optional<GrantState.View> view = grant.current(System.currentTimeMillis());
		if (view.isEmpty())
		{
			return;
		}
		final long requestId = view.get().getRequestId();
		socket.send(new MessageTypes(SocketConstants.WS_TYPE_DATA_REQUEST_RESPONSE, SocketConstants.WS_FIELD_REQUEST_ID,
		        requestId, SocketConstants.WS_FIELD_ACTION, SocketConstants.CONSENT_ACTION_STOP));
		grant.end(requestId);
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}
}
