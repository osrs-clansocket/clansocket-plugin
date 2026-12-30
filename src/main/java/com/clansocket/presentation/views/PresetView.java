/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.awt.Dimension;
import java.util.OptionalInt;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.constants.PresetConstants;
import com.clansocket.runtime.coordinators.PresetCoordinator;
import com.clansocket.presentation.strings.PanelStrings;
import com.clansocket.presentation.widgets.SectionWidget;
import com.clansocket.presentation.builders.PresetBuilder;

@Singleton
public final class PresetView extends JPanel
{
	private final SocketConfig config;
	private final PresetCoordinator presetManager;
	private final ConfigManager configManager;
	private final JLabel[] slotButtons = new JLabel[PresetConstants.MAX_SLOTS];
	private final JButton manualBtn;
	private final JButton clanBtn;
	private final JPanel slotRow;
	private final SectionWidget section;

	@Inject
	public PresetView(final SocketConfig config, final PresetCoordinator presetManager,
	        final ConfigManager configManager, final SpriteManager spriteManager) {
		this.config = config;
		this.presetManager = presetManager;
		this.configManager = configManager;
		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new DynamicGridLayout(0, 1, 0, 0));
		this.section = PresetBuilder.makeSection(spriteManager);
		this.manualBtn = PresetBuilder.button(PanelStrings.PRESETS_BTN_MANUAL, e -> onModeChange(false));
		this.clanBtn = PresetBuilder.button(PanelStrings.PRESETS_BTN_CLAN, e -> onModeChange(true));
		final JButton saveBtn = PresetBuilder.button(PanelStrings.PRESETS_BTN_SAVE, e -> onSave());
		this.slotRow = PresetBuilder.makeSlotRow(saveBtn, this::onSlotClick, slotButtons);
		section.addItem(PresetBuilder.makeRow(manualBtn, clanBtn));
		add(section);
		refresh();
	}

	public void refresh()
	{
		final boolean clanMode = config.mode() == SocketConfig.ConfigMode.CLAN;
		PresetBuilder.applyModeActive(clanMode ? clanBtn : manualBtn);
		PresetBuilder.applyModeInactive(clanMode ? manualBtn : clanBtn);
		final boolean mounted = slotRow.getParent() != null;
		if (clanMode && mounted)
		{
			section.removeItem(slotRow);
		} else if (!clanMode && !mounted)
		{
			section.addItem(slotRow);
		}
		if (!clanMode)
		{
			refreshSlots();
		}
	}

	private void refreshSlots()
	{
		final int active = presetManager.getActiveSlot();
		for (int i = 0; i < slotButtons.length; i++)
		{
			final int slot = i + 1;
			final JLabel btn = slotButtons[i];
			if (!presetManager.slotExists(slot))
			{
				PresetBuilder.applyEmpty(btn);
			} else if (slot == active)
			{
				PresetBuilder.applyActive(btn);
			} else
			{
				PresetBuilder.applySaved(btn);
			}
		}
	}

	@Override
	public Dimension getMaximumSize()
	{
		return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
	}

	private void onModeChange(final boolean toClan)
	{
		configManager.setConfiguration(SocketConstants.CONFIG_GROUP, SocketConstants.CONFIG_KEY_MODE,
		        toClan ? SocketConfig.ConfigMode.CLAN : SocketConfig.ConfigMode.MANUAL);
		refresh();
	}

	private void onSlotClick(final int slot, final boolean delete)
	{
		if (delete)
		{
			if (presetManager.delete(slot))
			{
				refresh();
			}
			return;
		}
		if (presetManager.useSlot(slot))
		{
			refresh();
		}
	}

	private void onSave()
	{
		final OptionalInt saved = presetManager.saveCurrent();
		if (saved.isPresent())
		{
			presetManager.setActiveSlot(saved.getAsInt());
			refresh();
		}
	}
}
