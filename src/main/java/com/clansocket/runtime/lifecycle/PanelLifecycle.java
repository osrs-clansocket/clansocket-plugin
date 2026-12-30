/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.lifecycle;

import java.awt.image.BufferedImage;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;

import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.presentation.views.PanelView;
import com.clansocket.presentation.constants.PanelConstants;
import com.clansocket.presentation.strings.PanelStrings;
import com.clansocket.runtime.state.ConnectionState;
import com.clansocket.runtime.state.MeterState;

@Singleton
public class PanelLifecycle
{
	@Inject
	private ClientToolbar clientToolbar;
	@Inject
	private Provider<PanelView> panelProvider;
	@Inject
	private ConnectionState connection;
	@Inject
	private MeterState panelStats;
	@Inject
	private SocketConfig config;
	@Inject
	private ScheduledExecutorService executor;

	private PanelView panel;
	private NavigationButton navButton;
	private ScheduledFuture<?> refreshTask;
	private ScheduledFuture<?> flushTask;

	public void install()
	{
		panelStats.loadCounts();
		panel = panelProvider.get();
		final BufferedImage icon = ImageUtil.loadImageResource(PanelView.class, PanelConstants.ICON_RESOURCE);
		navButton = NavigationButton.builder().tooltip(PanelStrings.NAV_TOOLTIP).icon(icon)
		        .priority(PanelConstants.NAV_PRIORITY).panel(panel).build();
		clientToolbar.addNavigation(navButton);
		refreshTask = executor.scheduleAtFixedRate(this::refresh, 0, PanelConstants.REFRESH_INTERVAL_MS,
		        TimeUnit.MILLISECONDS);
		flushTask = executor.scheduleAtFixedRate(panelStats::flushCounts, PanelConstants.COUNT_FLUSH_INTERVAL_MS,
		        PanelConstants.COUNT_FLUSH_INTERVAL_MS, TimeUnit.MILLISECONDS);
	}

	public void shutdown()
	{
		if (refreshTask != null)
		{
			refreshTask.cancel(false);
			refreshTask = null;
		}
		if (flushTask != null)
		{
			flushTask.cancel(false);
			flushTask = null;
		}
		panelStats.flushCounts();
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
			navButton = null;
		}
		panel = null;
	}

	private void refresh()
	{
		final PanelView current = panel;
		if (current == null)
		{
			return;
		}
		SwingUtilities.invokeLater(() -> current.refresh(connection, panelStats, config));
	}
}
