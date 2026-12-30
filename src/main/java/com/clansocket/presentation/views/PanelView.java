/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.LinkBrowser;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.presentation.constants.PanelConstants;
import com.clansocket.presentation.strings.PanelStrings;
import com.clansocket.presentation.widgets.LinkWidget;
import com.clansocket.presentation.views.SwitchView;
import com.clansocket.presentation.views.ConnectionView;
import com.clansocket.presentation.views.PresetView;
import com.clansocket.presentation.views.ConsentPanelView;
import com.clansocket.presentation.views.ConsumerView;
import com.clansocket.runtime.state.ConnectionState;
import com.clansocket.runtime.state.MeterState;

@Singleton
public class PanelView extends PluginPanel
{
	private final ConnectionView header;
	private final SwitchView body;
	private final PresetView presets;
	private final ConsentPanelView consents;
	private JPanel contents;

	@Inject
	public PanelView(final ConnectionView header, final SwitchView body, final PresetView presets,
	        final ConsentPanelView consents) {
		super(false);
		this.header = header;
		this.body = body;
		this.presets = presets;
		this.consents = consents;
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		presets.setAlignmentX(Component.LEFT_ALIGNMENT);
		body.setAlignmentX(Component.LEFT_ALIGNMENT);
		add(buildTop(), BorderLayout.NORTH);
		add(makeScroll(), BorderLayout.CENTER);
		add(buildFooter(), BorderLayout.SOUTH);
	}

	@Inject
	void listsServices(final ConsumerView list)
	{
		list.setAlignmentX(Component.LEFT_ALIGNMENT);
		contents.add(list, contents.getComponentZOrder(body));
	}

	private static JPanel buildFooter()
	{
		final JPanel footer = new JPanel();
		footer.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		footer.setLayout(new BorderLayout());
		footer.setBorder(new CompoundBorder(
		        new MatteBorder(PanelConstants.SEPARATOR_HEIGHT, 0, 0, 0, PanelConstants.COLOR_GOLD_BORDER),
		        new EmptyBorder(PanelConstants.FOOTER_PADDING_Y, PanelConstants.FOOTER_PADDING_X,
		                PanelConstants.FOOTER_PADDING_Y, PanelConstants.FOOTER_PADDING_X)));
		final JPanel links = new JPanel();
		links.setOpaque(false);
		links.setLayout(new BoxLayout(links, BoxLayout.Y_AXIS));
		links.add(new LinkWidget(PanelStrings.FOOTER_WEB_LABEL, null,
		        () -> LinkBrowser.browse(PanelConstants.FOOTER_WEB_URL)));
		links.add(Box.createVerticalStrut(PanelConstants.FOOTER_LINK_GAP));
		links.add(new LinkWidget(PanelStrings.FOOTER_GITHUB_LABEL, null,
		        () -> LinkBrowser.browse(PanelConstants.FOOTER_GITHUB_URL)));
		footer.add(links, BorderLayout.WEST);
		return footer;
	}

	private JPanel buildTop()
	{
		final JPanel top = new JPanel();
		top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
		top.setBackground(ColorScheme.DARK_GRAY_COLOR);
		header.setAlignmentX(Component.LEFT_ALIGNMENT);
		consents.setAlignmentX(Component.LEFT_ALIGNMENT);
		top.add(header);
		top.add(consents);
		return top;
	}

	public void refresh(final ConnectionState connection, final MeterState stats, final SocketConfig config)
	{
		header.refresh(connection);
		body.refresh(stats, config);
		presets.refresh();
	}

	private JScrollPane makeScroll()
	{
		contents = new JPanel()
		{
			@Override
			public Dimension getPreferredSize()
			{
				return new Dimension(PluginPanel.PANEL_WIDTH, super.getPreferredSize().height);
			}
		};
		contents.setLayout(new BoxLayout(contents, BoxLayout.Y_AXIS));
		contents.setBackground(ColorScheme.DARK_GRAY_COLOR);
		contents.add(presets);
		contents.add(body);
		final JScrollPane scroll = new JScrollPane(contents);
		scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.getViewport().setBackground(ColorScheme.DARK_GRAY_COLOR);
		return scroll;
	}
}
