/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.awt.Component;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.BoxLayout;
import javax.swing.JPanel;

import net.runelite.client.ui.ColorScheme;

import com.clansocket.presentation.views.AccountView;
import com.clansocket.presentation.views.ClaimView;
import com.clansocket.presentation.views.GrantView;
import com.clansocket.presentation.views.NameView;
import com.clansocket.presentation.views.RequestView;

@Singleton
public final class ConsentPanelView extends JPanel
{
	@Inject
	public ConsentPanelView(final NameView name, final ClaimView claim, final RequestView request,
	        final GrantView grant) {
		super();
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		for (final JPanel banner : List.of(name, claim, request, grant))
		{
			banner.setAlignmentX(Component.LEFT_ALIGNMENT);
			add(banner);
		}
	}

	@Inject
	void asksThePlayer(final AccountView account)
	{
		account.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(account);
	}
}
