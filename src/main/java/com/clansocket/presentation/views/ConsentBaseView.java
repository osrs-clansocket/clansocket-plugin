/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.awt.Color;
import java.awt.Dimension;
import java.util.Optional;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.core.types.ConsentProofTypes;
import com.clansocket.runtime.state.ConsentBaseState;
import com.clansocket.core.types.ConsentRequestTypes;
import com.clansocket.presentation.layouts.ConsentLayout;
import com.clansocket.presentation.constants.ConsentConstants;
import com.clansocket.presentation.formatters.RequestFormatter;
import com.clansocket.presentation.strings.ConsentStrings;

abstract class ConsentBaseView extends JPanel
{
	private final SocketAdapter socket;
	private final ConsentBaseState<?> source;
	private final ConsentLayout layout;
	private ConsentRequestTypes shown;
	private float pulsePhase;

	protected ConsentBaseView(final SocketAdapter socket, final String titleText,
	        final ConsentBaseState<?> source) {
		this.socket = socket;
		this.source = source;
		this.layout = new ConsentLayout(this, titleText,
		        e -> respond(SocketConstants.CONSENT_ACTION_CONFIRM, false),
		        e -> respond(SocketConstants.CONSENT_ACTION_REJECT, true));
		source.addListener(() -> SwingUtilities.invokeLater(this::refresh));
		new Timer(ConsentConstants.PULSE_INTERVAL_MS, e -> tick()).start();
		SwingUtilities.invokeLater(this::refresh);
	}

	protected abstract String subtitleFormat();
	protected abstract String rejectConfirmMessage();
	protected abstract String responseFrameType();

	protected Optional<MessageTypes> rosterForConfirm()
	{
		return Optional.empty();
	}

	protected Optional<MessageTypes> titlesForConfirm()
	{
		return Optional.empty();
	}

	protected String subtitleFor(final ConsentRequestTypes view)
	{
		return RequestFormatter.consent(subtitleFormat(), view.getRequestingDisplayName(), view.getRequestedRsn(),
		        view.getRequestedClanName());
	}

	protected void onConfirmed(final ConsentRequestTypes view)
	{
	}

	private void refresh()
	{
		final ConsentRequestTypes view = source.current();
		shown = view;
		setVisible(view != null);
		if (view != null)
		{
			layout.applySubtitle(subtitleFor(view));
			layout.applyCountdown(view.getExpiresAtMs() - System.currentTimeMillis());
		}
		revalidate();
		repaint();
	}

	private void respond(final String action, final boolean needConfirm)
	{
		final ConsentRequestTypes view = shown;
		if (needConfirm && JOptionPane.showConfirmDialog(this, rejectConfirmMessage(),
		        ConsentStrings.REJECT_CONFIRM_TITLE, JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
		{
			return;
		}
		if (view == null || !source.cancel(view.getRequestId()))
		{
			return;
		}
		final boolean confirmed = SocketConstants.CONSENT_ACTION_CONFIRM.equals(action);
		final ConsentProofTypes proof = confirmed
		        ? new ConsentProofTypes(rosterForConfirm().orElse(null), titlesForConfirm().orElse(null))
		        : null;
		socket.send(new MessageTypes(responseFrameType(), "requestId", view.getRequestId(), "action", action, "clanProof",
		        proof));
		if (confirmed)
		{
			onConfirmed(view);
		}
	}

	private void tick()
	{
		if (!isVisible())
		{
			return;
		}
		pulsePhase = (pulsePhase + ConsentConstants.PULSE_STEP) % 1f;
		layout.applyPulse(pulseColor(pulsePhase));
		final ConsentRequestTypes view = source.current();
		if (view != null)
		{
			layout.applyCountdown(view.getExpiresAtMs() - System.currentTimeMillis());
		}
	}

	private static Color pulseColor(final float phase)
	{
		final Color green = ConsentConstants.PULSE_GREEN;
		final Color gray = ConsentConstants.PULSE_GRAY;
		final double t = 0.5 + 0.5 * Math.sin(phase * 2.0 * Math.PI);
		final int r = (int) (green.getRed() * t + gray.getRed() * (1.0 - t));
		final int g = (int) (green.getGreen() * t + gray.getGreen() * (1.0 - t));
		final int b = (int) (green.getBlue() * t + gray.getBlue() * (1.0 - t));
		return new Color(r, g, b);
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}
}
