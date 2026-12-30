/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.widgets;

import javax.swing.JLabel;

import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

import com.clansocket.presentation.constants.PanelConstants;
import com.clansocket.presentation.factories.PanelFactory;

public final class LinkWidget extends JLabel
{
	public LinkWidget(final String text, final String tooltip, final Runnable onClick) {
		super(text);
		setFont(FontManager.getRunescapeSmallFont());
		setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		setToolTipText(tooltip);
		PanelFactory.onHoverColorSwap(this, PanelConstants.COLOR_GOLD_TEXT, ColorScheme.LIGHT_GRAY_COLOR, onClick);
	}
}
