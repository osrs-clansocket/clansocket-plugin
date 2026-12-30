/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.presentation.constants.PanelConstants;
import com.clansocket.runtime.state.MeterState;
import com.clansocket.runtime.collections.MeterCollection;
import com.clansocket.core.registries.SwitchRegistry;
import com.clansocket.presentation.widgets.SwitchWidget;
import com.clansocket.presentation.constants.SwitchConstants;

@Singleton
public final class SwitchView extends JPanel
{
	private final ConfigManager configManager;
	private final List<SwitchRegistry> ordered = buildOrder();
	private final SwitchWidget[] cards = new SwitchWidget[SwitchRegistry.ALL.size()];
	private final int[] rateScratch = new int[MeterCollection.WINDOW_SECONDS];

	@Inject
	public SwitchView(final ConfigManager configManager, final SpriteManager spriteManager) {
		this.configManager = configManager;
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new BorderLayout());
		final JPanel grid = new JPanel(new GridLayout(0, 1, 0, PanelConstants.CARD_GRID_GAP));
		grid.setBackground(ColorScheme.DARK_GRAY_COLOR);
		grid.setBorder(new EmptyBorder(PanelConstants.CARD_GRID_PADDING, PanelConstants.CARD_GRID_PADDING,
		        PanelConstants.CARD_GRID_PADDING, PanelConstants.CARD_GRID_PADDING));
		for (final SwitchRegistry gate : ordered)
		{
			final SwitchWidget card = makeCard(gate);
			cards[gate.ordinal()] = card;
			spriteManager.getSpriteAsync(gate.spriteId(), 0, card::setIconImage);
			grid.add(card);
		}
		add(grid, BorderLayout.NORTH);
		alignSparkColumns();
	}

	public void refresh(final MeterState stats, final SocketConfig config)
	{
		final boolean clanMode = config.mode() == SocketConfig.ConfigMode.CLAN;
		for (final SwitchRegistry gate : ordered)
		{
			final SwitchWidget card = cards[gate.ordinal()];
			card.setActive(gate.isEnabled(config));
			card.setLocked(clanMode);
			if (SwitchConstants.COMPACT.contains(gate))
			{
				card.updateInfrequent(stats.count(gate), stats.lastEventAt(gate));
			} else
			{
				stats.fillRateSnapshot(gate, rateScratch);
				card.updateFrequent(stats.count(gate), rateScratch);
			}
		}
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	private void alignSparkColumns()
	{
		final FontMetrics fm = getFontMetrics(FontManager.getRunescapeSmallFont());
		final List<SwitchWidget> spark = new ArrayList<>();
		int width = 0;
		for (final SwitchRegistry gate : ordered)
		{
			if (SwitchConstants.COMPACT.contains(gate))
			{
				continue;
			}
			width = Math.max(width, fm.stringWidth(gate.displayName()));
			spark.add(cards[gate.ordinal()]);
		}
		final int target = width + PanelConstants.CARD_LABEL_PAD;
		for (final SwitchWidget card : spark)
		{
			card.setLabelWidth(target);
		}
	}

	private SwitchWidget makeCard(final SwitchRegistry gate)
	{
		final SwitchWidget.Mode mode = SwitchConstants.COMPACT.contains(gate)
		        ? SwitchWidget.Mode.INFREQUENT
		        : SwitchWidget.Mode.FREQUENT;
		return new SwitchWidget(gate.displayName(), mode, enabled -> configManager
		        .setConfiguration(SocketConstants.CONFIG_GROUP, gate.configKey(), Boolean.toString(enabled)));
	}

	private static List<SwitchRegistry> buildOrder()
	{
		return SwitchRegistry.ALL.stream().filter(g -> !SwitchConstants.HIDDEN.contains(g))
		        .sorted(Comparator.comparing(SwitchConstants.COMPACT::contains)).collect(Collectors.toList());
	}
}
