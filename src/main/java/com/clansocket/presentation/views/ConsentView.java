/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.awt.image.BufferedImage;
import java.util.function.Consumer;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import net.runelite.client.util.ImageUtil;

import com.clansocket.presentation.constants.PanelConstants;

@Singleton
public class ConsentView
{
	@Inject
	private Provider<PanelView> panelProvider;

	public void confirm(final String title, final String body, final Consumer<Boolean> callback)
	{
		SwingUtilities.invokeLater(() ->
		{
			final BufferedImage img = ImageUtil.loadImageResource(PanelConstants.class, PanelConstants.ICON_RESOURCE);
			final ImageIcon icon = img == null ? null : new ImageIcon(img);
			final int choice = JOptionPane.showConfirmDialog(panelProvider.get(), body, title,
			        JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE, icon);
			callback.accept(choice == JOptionPane.YES_OPTION);
		});
	}
}
