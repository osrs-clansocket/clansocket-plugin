/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.views;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.image.BufferedImage;
import java.util.Objects;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.ImageUtil;

import com.clansocket.core.constants.SocketConstants;
import com.clansocket.core.parsers.UrlParser;
import com.clansocket.presentation.constants.PanelConstants;
import com.clansocket.presentation.strings.PanelStrings;
import com.clansocket.runtime.state.ConnectionState;
import com.clansocket.runtime.state.MeterState;
import com.clansocket.presentation.factories.PanelFactory;
import com.clansocket.presentation.widgets.ConnectionWidget;
import com.clansocket.presentation.widgets.LinkWidget;
import com.clansocket.runtime.resolvers.ClanResolver;
import com.clansocket.core.rules.StringRule;

@Singleton
public final class ConnectionView extends JPanel
{
	private final ConnectionWidget dot = new ConnectionWidget(PanelConstants.HEADER_DOT_DIAMETER);
	private final JLabel subtitle = new JLabel(PanelStrings.SUBTITLE_DISCONNECTED);
	private final JLabel clanStatus = new JLabel(PanelStrings.CLAN_STATUS_NONE);
	private final JLabel connStatus = new JLabel(PanelStrings.CONN_STATUS_OFFLINE);
	private final MeterState panelStats;
	private final ClanResolver clanResolver;
	private final Client client;
	private ConnectionState.Status lastState;
	private String lastSubtitleText = PanelStrings.SUBTITLE_DISCONNECTED;
	private String lastClanKey;

	@Inject
	public ConnectionView(final MeterState panelStats, final ClanResolver clanResolver, final Client client) {
		this.panelStats = panelStats;
		this.clanResolver = clanResolver;
		this.client = client;
		setBackground(ColorScheme.DARKER_GRAY_COLOR);
		setLayout(new BorderLayout(PanelConstants.ICON_GAP, 0));
		setBorder(new CompoundBorder(
		        new MatteBorder(0, 0, PanelConstants.SEPARATOR_HEIGHT, 0, PanelConstants.COLOR_GOLD_BORDER),
		        new EmptyBorder(PanelConstants.HEADER_PADDING_Y, PanelConstants.HEADER_PADDING_X,
		                PanelConstants.HEADER_PADDING_Y, PanelConstants.HEADER_PADDING_X)));

		final BufferedImage icon = ImageUtil.loadImageResource(PanelConstants.class, PanelConstants.ICON_RESOURCE);
		final JLabel iconLabel = new JLabel(new ImageIcon(icon));
		iconLabel.setBorder(BorderFactory.createEmptyBorder());

		add(iconLabel, BorderLayout.WEST);
		add(buildTitleBlock(), BorderLayout.CENTER);
		add(buildEastBlock(dot, connStatus, this::confirmReset), BorderLayout.EAST);
	}

	public void refresh(final ConnectionState connection)
	{
		final ConnectionState.Status state = connection.getStatus();
		if (state != lastState)
		{
			lastState = state;
			applyConnectionState(dot, connStatus, state);
		}
		final String text = formatSubtitle(connection);
		if (!text.equals(lastSubtitleText))
		{
			lastSubtitleText = text;
			subtitle.setText(text);
		}
		refreshClanStatus(connection);
	}

	private void refreshClanStatus(final ConnectionState connection)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			if (!"loggedOut".equals(lastClanKey))
			{
				lastClanKey = "loggedOut";
				clanStatus.setText(PanelStrings.CLAN_STATUS_NOT_LOGGED_IN);
				clanStatus.setForeground(PanelConstants.COLOR_AUTH_NOT_SET);
			}
			return;
		}
		final String name = clanResolver.currentClanName();
		final String normalized = StringRule.isEmpty(name) ? null : name;
		final String reason = connection.getClanReason();
		final String key = "in/" + normalized + "/" + reason;
		if (Objects.equals(key, lastClanKey))
		{
			return;
		}
		lastClanKey = key;
		applyClanStatus(clanStatus, normalized, reason);
	}

	private static void applyConnectionState(final ConnectionWidget dot, final JLabel connStatus,
	        final ConnectionState.Status state)
	{
		dot.setColor(PanelFactory.colorFor(state));
		if (state == ConnectionState.Status.CONNECTED)
		{
			connStatus.setText(PanelStrings.CONN_STATUS_ONLINE);
			connStatus.setForeground(PanelConstants.COLOR_AUTH_VALID);
			return;
		}
		if (state == ConnectionState.Status.CONNECTING || state == ConnectionState.Status.RECONNECTING)
		{
			connStatus.setText(PanelStrings.CONN_STATUS_RECONNECT);
			connStatus.setForeground(PanelConstants.COLOR_STATE_WARN);
			return;
		}
		connStatus.setText(state == ConnectionState.Status.WAITING ? PanelStrings.CONN_STATUS_WAITING
		        : PanelStrings.CONN_STATUS_OFFLINE);
		connStatus.setForeground(PanelConstants.COLOR_AUTH_NOT_SET);
	}

	private static void applyClanStatus(final JLabel label, final String clanName, final String reason)
	{
		if (clanName == null)
		{
			label.setText(PanelStrings.CLAN_STATUS_NONE);
			label.setForeground(PanelConstants.COLOR_AUTH_NOT_SET);
			return;
		}
		if (SocketConstants.REASON_NOT_REGISTERED.equals(reason))
		{
			label.setText(String.format(PanelStrings.CLAN_STATUS_UNCLAIMED_FMT, clanName));
			label.setForeground(PanelConstants.COLOR_STATE_WARN);
			return;
		}
		if (SocketConstants.REASON_NOT_MEMBER.equals(reason))
		{
			label.setText(String.format(PanelStrings.CLAN_STATUS_UNVERIFIED_FMT, clanName));
			label.setForeground(PanelConstants.COLOR_STATE_WARN);
			return;
		}
		label.setText(String.format(PanelStrings.CLAN_STATUS_FMT, clanName));
		label.setForeground(PanelConstants.COLOR_AUTH_VALID);
	}

	private static JPanel buildEastBlock(final ConnectionWidget dot, final JLabel connStatus,
	        final Runnable resetAction)
	{
		PanelFactory.applySmall(connStatus, PanelConstants.COLOR_AUTH_NOT_SET);
		final JPanel top = new JPanel();
		top.setOpaque(false);
		top.setLayout(new BoxLayout(top, BoxLayout.X_AXIS));
		top.add(dot);
		top.add(Box.createHorizontalStrut(PanelConstants.RESET_BUTTON_RIGHT_GAP));
		top.add(connStatus);
		final JPanel bottom = new JPanel();
		bottom.setOpaque(false);
		bottom.setLayout(new BoxLayout(bottom, BoxLayout.X_AXIS));
		bottom.add(Box.createHorizontalGlue());
		bottom.add(new LinkWidget(PanelStrings.RESET_LABEL, PanelStrings.RESET_TOOLTIP, resetAction));
		final JPanel block = new JPanel();
		block.setOpaque(false);
		block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
		block.add(top);
		block.add(Box.createVerticalGlue());
		block.add(bottom);
		return block;
	}

	private static String formatSubtitle(final ConnectionState connection)
	{
		final String url = connection.getEndpoint();
		return StringRule.isEmpty(url) ? PanelStrings.SUBTITLE_DISCONNECTED : UrlParser.host(url);
	}

	private JPanel buildTitleBlock()
	{
		final JPanel block = new JPanel();
		block.setOpaque(false);
		block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));

		final JLabel title = new JLabel(PanelStrings.TITLE_TEXT);
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(PanelConstants.COLOR_GOLD_TEXT);
		final JLabel version = PanelFactory.smallLabel(PanelStrings.VERSION_LABEL, ColorScheme.MEDIUM_GRAY_COLOR);

		PanelFactory.applySmall(subtitle, ColorScheme.MEDIUM_GRAY_COLOR);
		PanelFactory.applySmall(clanStatus, PanelConstants.COLOR_AUTH_NOT_SET);

		final JPanel titleRow = PanelFactory.transparentRow(PanelConstants.SECTION_HEADER_GAP, title, version,
		        BorderLayout.CENTER);
		titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
		subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
		clanStatus.setAlignmentX(Component.LEFT_ALIGNMENT);
		block.add(titleRow);
		block.add(subtitle);
		block.add(clanStatus);
		return block;
	}

	private void confirmReset()
	{
		final int answer = JOptionPane.showConfirmDialog(this, PanelStrings.RESET_CONFIRM_MESSAGE,
		        PanelStrings.RESET_CONFIRM_TITLE, JOptionPane.YES_NO_OPTION);
		if (answer == JOptionPane.YES_OPTION)
		{
			panelStats.resetCounts();
		}
	}
}
