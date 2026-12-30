/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import net.runelite.client.ui.ColorScheme;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.types.MessageTypes;
import com.clansocket.presentation.constants.ConsentConstants;
import com.clansocket.presentation.constants.PanelConstants;
import com.clansocket.presentation.factories.PanelFactory;
import com.clansocket.presentation.formatters.RequestFormatter;
import com.clansocket.presentation.layouts.ConsentLayout;
import com.clansocket.presentation.strings.ConsentStrings;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.clansocket.runtime.state.ConsumerState;

@Singleton
public final class ConsumerView extends JPanel
{
	private final SocketAdapter socket;
	private final ConsumerState consumers;
	private List<ConsumerState.Service> shown = List.of();

	@Inject
	public ConsumerView(final SocketAdapter socket, final ConsumerState consumers) {
		this.socket = socket;
		this.consumers = consumers;
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBackground(ColorScheme.DARKER_GRAY_COLOR);
		setBorder(new EmptyBorder(PanelConstants.ROW_PADDING_Y, PanelConstants.ROW_PADDING_X,
		        PanelConstants.ROW_PADDING_Y, PanelConstants.ROW_PADDING_X));
		setVisible(false);
		consumers.addListener(() -> SwingUtilities.invokeLater(this::refresh));
		new Timer(ConsentConstants.GRANT_REFRESH_MS, e -> refresh()).start();
		SwingUtilities.invokeLater(this::refresh);
	}

	private void refresh()
	{
		final List<ConsumerState.Service> present = consumers.services();
		if (present.equals(shown))
		{
			return;
		}
		shown = present;
		removeAll();
		addRow(PanelFactory.smallLabel(ConsentStrings.LABEL_TITLE_SERVICES, PanelConstants.COLOR_GOLD_TEXT));
		present.forEach(service -> addRow(rowOf(service)));
		setVisible(!present.isEmpty());
		revalidate();
		repaint();
	}

	private JPanel rowOf(final ConsumerState.Service service)
	{
		return PanelFactory.transparentRow(ConsentConstants.GAP,
		        PanelFactory.smallLabel(RequestFormatter.service(service.getName(), service.getExpiresAtMs()),
		                ColorScheme.LIGHT_GRAY_COLOR),
		        ConsentLayout.actionButton(ConsentStrings.LABEL_STOP, ConsentConstants.BTN_REJECT,
		                e -> stop(service.getGrantId())),
		        BorderLayout.EAST);
	}

	private void addRow(final JComponent row)
	{
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(row);
	}

	private void stop(final String grantId)
	{
		consumers.end(grantId);
		socket.send(new MessageTypes(SocketConstants.WS_TYPE_PLAYER_GRANTS, SocketConstants.WS_FIELD_GRANT_IDS,
		        consumers.grantIds(), SocketConstants.FIELD_ACCOUNT, consumers.account()));
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}
}
