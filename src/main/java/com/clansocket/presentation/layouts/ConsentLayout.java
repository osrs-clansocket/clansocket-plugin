/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.layouts;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import net.runelite.client.ui.ColorScheme;

import com.clansocket.presentation.constants.PanelConstants;
import com.clansocket.presentation.factories.PanelFactory;
import com.clansocket.presentation.formatters.RequestFormatter;
import com.clansocket.presentation.constants.ConsentConstants;
import com.clansocket.presentation.strings.ConsentStrings;

public final class ConsentLayout
{
	private final JPanel host;
	private final JLabel countdown = PanelFactory.smallLabel("", SwingConstants.RIGHT, ColorScheme.MEDIUM_GRAY_COLOR);
	private final JLabel subtitle = PanelFactory.smallLabel("", ColorScheme.LIGHT_GRAY_COLOR);

	public ConsentLayout(final JPanel host, final String titleText, final ActionListener onConfirm,
	        final ActionListener onReject) {
		this(host, titleText, buildButtons(onConfirm, onReject));
	}

	public ConsentLayout(final JPanel host, final String titleText, final JComponent actions) {
		this.host = host;
		host.setLayout(new BorderLayout(0, ConsentConstants.GAP));
		host.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		host.setBorder(buildBorder(ConsentConstants.PULSE_GRAY));
		host.setAlignmentX(Component.LEFT_ALIGNMENT);
		final JLabel title = PanelFactory.smallLabel(titleText, PanelConstants.COLOR_GOLD_TEXT);
		host.add(PanelFactory.transparentRow(ConsentConstants.GAP, title, countdown, BorderLayout.EAST),
		        BorderLayout.NORTH);
		host.add(subtitle, BorderLayout.CENTER);
		host.add(actions, BorderLayout.SOUTH);
	}

	public static JButton actionButton(final String label, final Color fill, final ActionListener onClick)
	{
		final JButton button = new JButton(label);
		PanelFactory.applySmall(button, null);
		PanelFactory.applyColors(button, fill, Color.WHITE);
		button.setFocusPainted(false);
		button.addActionListener(onClick);
		return button;
	}

	public void applySubtitle(final String text)
	{
		subtitle.setText(text);
	}

	public void applyCountdown(final long msLeft)
	{
		countdown.setText(RequestFormatter.countdown(msLeft));
	}

	public void applyPulse(final Color color)
	{
		host.setBorder(buildBorder(color));
	}

	private static JPanel buildButtons(final ActionListener onConfirm, final ActionListener onReject)
	{
		final JPanel row = new JPanel(new GridLayout(1, 2, ConsentConstants.GAP, 0));
		row.setOpaque(false);
		row.add(actionButton(ConsentStrings.LABEL_CONFIRM, ConsentConstants.PULSE_GREEN, onConfirm));
		row.add(actionButton(ConsentStrings.LABEL_REJECT, ConsentConstants.BTN_REJECT, onReject));
		return row;
	}

	private static CompoundBorder buildBorder(final Color stroke)
	{
		return new CompoundBorder(new LineBorder(stroke, ConsentConstants.BORDER_WIDTH),
		        new EmptyBorder(PanelConstants.ROW_PADDING_Y, PanelConstants.ROW_PADDING_X,
		                PanelConstants.ROW_PADDING_Y, PanelConstants.ROW_PADDING_X));
	}
}
