/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

final class PanelViewFixture
{
	private PanelViewFixture() {
	}

	static String shown(final Component root) throws Exception
	{
		final List<String> texts = new ArrayList<>();
		SwingUtilities.invokeAndWait(() ->
		{
			for (final Component part : visible(root))
			{
				if (part instanceof JLabel && ((JLabel) part).getText() != null)
				{
					texts.add(((JLabel) part).getText());
				}
			}
		});
		return String.join("\n", texts);
	}

	static void press(final Component root, final String label) throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			for (final Component part : visible(root))
			{
				if (part instanceof JButton && label.equals(((JButton) part).getText()))
				{
					((JButton) part).doClick();
					return;
				}
			}
			throw new AssertionError("no visible button " + label);
		});
	}

	private static List<Component> visible(final Component root)
	{
		final List<Component> parts = new ArrayList<>();
		if (!root.isVisible())
		{
			return parts;
		}
		parts.add(root);
		if (root instanceof Container)
		{
			for (final Component child : ((Container) root).getComponents())
			{
				parts.addAll(visible(child));
			}
		}
		return parts;
	}
}
