/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.widgets;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;

import net.runelite.client.ui.ColorScheme;

import com.clansocket.presentation.constants.PanelConstants;
import com.clansocket.presentation.strings.PanelStrings;
import com.clansocket.presentation.formatters.SwitchFormatter;
import com.clansocket.presentation.factories.PanelFactory;
import com.clansocket.presentation.widgets.MeterWidget;

public final class SwitchWidget extends JPanel
{
	public enum Mode
	{
		FREQUENT, INFREQUENT
	}

	private final JLabel iconLabel = new JLabel();
	private final JLabel nameLabel;
	private final JLabel rateLabel = new JLabel("", SwingConstants.RIGHT);
	private final JLabel lastLabel = new JLabel(String.format(PanelStrings.LAST_FORMAT, PanelStrings.AGO_NEVER));
	private final MeterWidget sparkline = new MeterWidget();
	private boolean active;
	private boolean locked;

	public SwitchWidget(final String name, final Mode mode, final Consumer<Boolean> onToggle) {
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		PanelFactory.onMousePressed(this, e ->
		{
			if (locked)
			{
				return;
			}
			active = !active;
			applyVisual();
			onToggle.accept(active);
		});
		setLayout(new BorderLayout(PanelConstants.ROW_COUNT_GAP, 0));
		nameLabel = PanelFactory.smallLabel(name, ColorScheme.LIGHT_GRAY_COLOR);
		add(PanelFactory.transparentRow(PanelConstants.ICON_GAP, iconLabel, nameLabel, BorderLayout.CENTER),
		        BorderLayout.WEST);
		add(makeMiddle(mode), BorderLayout.CENTER);
		applyVisual();
		setSentTooltip(0);
	}

	public final void setActive(final boolean value)
	{
		if (value == active)
		{
			return;
		}
		active = value;
		applyVisual();
	}

	public final void setLocked(final boolean value)
	{
		if (value == locked)
		{
			return;
		}
		locked = value;
		setCursor(Cursor.getPredefinedCursor(value ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
	}

	private JPanel makeMiddle(final Mode mode)
	{
		final JPanel mid = new JPanel(new BorderLayout(PanelConstants.ROW_COUNT_GAP, 0));
		mid.setOpaque(false);
		if (mode == Mode.FREQUENT)
		{
			PanelFactory.applySmall(rateLabel, null);
			mid.add(sparkline, BorderLayout.CENTER);
			mid.add(rateLabel, BorderLayout.EAST);
		} else
		{
			PanelFactory.applySmall(lastLabel, ColorScheme.MEDIUM_GRAY_COLOR);
			mid.add(lastLabel, BorderLayout.EAST);
		}
		return mid;
	}

	public void setIconImage(final BufferedImage img)
	{
		if (img == null)
		{
			return;
		}
		final Image scaled = img.getScaledInstance(PanelConstants.CARD_ICON_SIZE, PanelConstants.CARD_ICON_SIZE,
		        Image.SCALE_SMOOTH);
		SwingUtilities.invokeLater(() -> iconLabel.setIcon(new ImageIcon(scaled)));
	}

	public void updateFrequent(final long sentTotal, final int[] samples)
	{
		if (!active)
		{
			return;
		}
		setSentTooltip(sentTotal);
		sparkline.setSamples(samples);
	}

	public void updateInfrequent(final long sentTotal, final long lastEventAtMs)
	{
		if (!active)
		{
			return;
		}
		setSentTooltip(sentTotal);
		lastLabel.setText(String.format(PanelStrings.LAST_FORMAT, SwitchFormatter.formatAgo(lastEventAtMs)));
		lastLabel.setForeground(SwitchFormatter.dotColor(lastEventAtMs));
	}

	private void applyVisual()
	{
		final Color borderColor = active ? PanelConstants.COLOR_GOLD_TOGGLE : ColorScheme.DARKER_GRAY_HOVER_COLOR;
		setBackground(active ? ColorScheme.DARKER_GRAY_COLOR : ColorScheme.DARK_GRAY_COLOR);
		setBorder(new CompoundBorder(BorderFactory.createLineBorder(borderColor, 1),
		        new EmptyBorder(PanelConstants.CARD_PADDING_Y, PanelConstants.CARD_PADDING_X,
		                PanelConstants.CARD_PADDING_Y, PanelConstants.CARD_PADDING_X)));
		renderState(active);
	}

	private void renderState(final boolean enabled)
	{
		nameLabel.setForeground(enabled ? PanelConstants.COLOR_GOLD_TEXT : ColorScheme.MEDIUM_GRAY_COLOR);
		if (enabled)
		{
			renderEnabled();
			return;
		}
		rateLabel.setText(PanelStrings.STATUS_GLYPH_DISABLED);
		rateLabel.setForeground(ColorScheme.PROGRESS_ERROR_COLOR);
		lastLabel.setText(PanelStrings.STATUS_GLYPH_DISABLED);
		lastLabel.setForeground(ColorScheme.PROGRESS_ERROR_COLOR);
		sparkline.setSamples(new int[0]);
	}

	private void renderEnabled()
	{
		rateLabel.setText("");
		lastLabel.setText(String.format(PanelStrings.LAST_FORMAT, PanelStrings.AGO_NEVER));
		lastLabel.setForeground(ColorScheme.MEDIUM_GRAY_COLOR);
	}

	private void setSentTooltip(final long sentTotal)
	{
		setToolTipText(String.format(PanelStrings.SENT_FORMAT, sentTotal));
	}

	public void setLabelWidth(final int width)
	{
		final Dimension pref = nameLabel.getPreferredSize();
		nameLabel.setPreferredSize(new Dimension(width, pref.height));
	}

	@Override
	public Dimension getPreferredSize()
	{
		return new Dimension(super.getPreferredSize().width, PanelConstants.TELEMETRY_CARD_HEIGHT);
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, PanelConstants.TELEMETRY_CARD_HEIGHT);
	}
}
