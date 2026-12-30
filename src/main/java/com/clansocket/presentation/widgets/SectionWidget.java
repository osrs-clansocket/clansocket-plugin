/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.widgets;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.image.BufferedImage;

import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;

import com.clansocket.presentation.constants.PanelConstants;
import com.clansocket.presentation.strings.PanelStrings;
import com.clansocket.presentation.factories.PanelFactory;

public final class SectionWidget extends JPanel
{
	private final JLabel iconLabel = new JLabel();
	private final JPanel body;
	private final JLabel chevron = new JLabel(PanelStrings.CHEVRON_EXPANDED);
	private boolean expanded = true;

	public SectionWidget(final String title) {
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		body = new JPanel();
		body.setLayout(new DynamicGridLayout(0, 1, 0, 0));
		body.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(makeHeader(title), BorderLayout.NORTH);
		add(body, BorderLayout.CENTER);
	}

	public void addItem(final Component c)
	{
		body.add(c);
		body.revalidate();
		body.repaint();
	}

	public void removeItem(final Component c)
	{
		body.remove(c);
		body.revalidate();
		body.repaint();
	}

	public void setExpanded(final boolean value)
	{
		if (value == expanded)
		{
			return;
		}
		expanded = value;
		body.setVisible(value);
		chevron.setText(value ? PanelStrings.CHEVRON_EXPANDED : PanelStrings.CHEVRON_COLLAPSED);
		revalidate();
		repaint();
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	public void setIconImage(final BufferedImage img)
	{
		if (img == null)
		{
			return;
		}
		final int w = Math.max(1, img.getWidth() / 2);
		final int h = Math.max(1, img.getHeight() / 2);
		final Image scaled = img.getScaledInstance(w, h, Image.SCALE_SMOOTH);
		SwingUtilities.invokeLater(() ->
		{
			iconLabel.setIcon(new ImageIcon(scaled));
			iconLabel.revalidate();
			iconLabel.repaint();
		});
	}

	private JPanel makeHeader(final String title)
	{
		final JPanel header = new JPanel(new BorderLayout(PanelConstants.SECTION_HEADER_GAP, 0));
		header.setBackground(ColorScheme.DARK_GRAY_COLOR);
		header.setBorder(new EmptyBorder(PanelConstants.SECTION_HEADER_PADDING_Y, PanelConstants.ROW_PADDING_X,
		        PanelConstants.SECTION_HEADER_PADDING_Y, PanelConstants.ROW_PADDING_X));
		header.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		PanelFactory.onMousePressed(header, e -> setExpanded(!expanded));
		header.add(makeLeft(title), BorderLayout.WEST);
		PanelFactory.applySmall(chevron, ColorScheme.MEDIUM_GRAY_COLOR);
		header.add(chevron, BorderLayout.EAST);
		return header;
	}

	private JPanel makeLeft(final String title)
	{
		final JPanel left = new JPanel(new BorderLayout(PanelConstants.SECTION_HEADER_GAP, 0));
		left.setOpaque(false);
		left.add(iconLabel, BorderLayout.WEST);
		left.add(PanelFactory.smallLabel(title, PanelConstants.COLOR_GOLD_TEXT), BorderLayout.CENTER);
		return left;
	}
}
