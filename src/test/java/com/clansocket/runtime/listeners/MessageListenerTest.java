/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.listeners;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import com.clansocket.core.config.SocketConfig;
import com.clansocket.core.constants.SocketConstants;
import com.clansocket.runtime.registries.ConnectionRegistry;
import com.clansocket.runtime.state.ConnectionState;
import com.clansocket.runtime.state.ConsumerState;
import com.clansocket.runtime.state.SessionState;
import com.clansocket.runtime.writers.PresetWriter;
import com.google.inject.Guice;
import com.google.inject.Injector;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;

public class MessageListenerTest
{
	private static final String CLAN_PUSH = "{\"type\":\"clan_config_push\",\"payload\":{\"version\":1,"
	        + "\"values\":{\"mode\":\"planted\"}}}";

	private final List<String> lines = new ArrayList<>();
	private final AtomicInteger asked = new AtomicInteger();
	private SocketConfig.ConfigMode mode = SocketConfig.ConfigMode.MANUAL;
	private final Injector parts = parts();
	private final ConnectionState connection = parts.getInstance(ConnectionState.class);
	private final SessionState sessions = parts.getInstance(SessionState.class);
	private final PresetWriter presets = parts.getInstance(PresetWriter.class);

	@Test
	public void aWelcomeSetsTheSessionAndEndsTheReasonOfTheClan()
	{
		connection.setClanReason("planted");
		arrives("{\"type\":\"welcome\",\"sessionId\":\"s-1\"}");
		assertEquals("s-1", sessions.getSessionId());
		assertNull(connection.getClanReason());
	}

	@Test
	public void aReminderKeepsItsReasonAndWritesOneLine()
	{
		arrives("{\"type\":\"clan_reminder\",\"reason\":\"" + SocketConstants.REASON_NOT_REGISTERED
		        + "\",\"clanName\":\"Varietyz\"}");
		assertEquals(SocketConstants.REASON_NOT_REGISTERED, connection.getClanReason());
		assertEquals(1, lines.size());
		assertTrue(lines.get(0).contains("Varietyz"));
	}

	@Test
	public void aBroadcastWritesItsWords()
	{
		arrives("{\"type\":\"broadcast\",\"message\":\"Raid at 8\"}");
		assertEquals(List.of("Raid at 8"), lines);
	}

	@Test
	public void theSettingsOfAClanApplyInClanModeAlone()
	{
		arrives(CLAN_PUSH);
		assertEquals(Optional.empty(), presets.lastClanValue(SocketConstants.CONFIG_KEY_MODE));
		mode = SocketConfig.ConfigMode.CLAN;
		arrives(CLAN_PUSH);
		assertEquals(Optional.of("planted"), presets.lastClanValue(SocketConstants.CONFIG_KEY_MODE));
	}

	@Test
	public void settingsOfAnUnknownVersionOrShapeApplyNothing()
	{
		mode = SocketConfig.ConfigMode.CLAN;
		for (final String payload : List.of("null", "{}", "{\"version\":2,\"values\":{\"mode\":\"planted\"}}",
		        "{\"version\":1,\"values\":{\"mode\":[\"planted\"]}}"))
		{
			arrives("{\"type\":\"clan_config_push\",\"payload\":" + payload + "}");
			assertEquals(payload, Optional.empty(), presets.lastClanValue(SocketConstants.CONFIG_KEY_MODE));
		}
		arrives(CLAN_PUSH);
		assertEquals(Optional.of("planted"), presets.lastClanValue(SocketConstants.CONFIG_KEY_MODE));
	}

	@Test
	public void aRequestForTheIdentityReachesItsListenerOnce()
	{
		arrives("{\"type\":\"reidentify\"}");
		assertEquals(1, asked.get());
	}

	@Test
	public void anApprovalIsHeldWithItsServiceAndSendsNothingAgainByItself()
	{
		arrives("{\"type\":\"player_grant\",\"grantId\":\"g-1\",\"requestingDisplayName\":\"A Site\",\"expiresAt\":"
		        + Long.MAX_VALUE + "}");
		assertEquals(List.of(new ConsumerState.Service("g-1", "A Site", Long.MAX_VALUE)),
		        parts.getInstance(ConsumerState.class).services());
		assertEquals(0, asked.get());
	}

	@Test
	public void anUnreadableOrUnknownMessageChangesNothing()
	{
		connection.setClanReason("kept");
		for (final String text : List.of("", "no json", "[]", "{}", "{\"type\":null}", "{\"type\":\"planted\"}",
		        "{\"type\":\"welcome\"}", "{\"type\":\"ack\"}", "null", "{\"type\":[]}",
		        "{\"type\":\"welcome\",\"sessionId\":null}", "{\"type\":\"ack\",\"seq\":\"no number\"}",
		        "{\"type\":\"ack\",\"seq\":{}}", "{\"type\":\"broadcast\",\"message\":null}",
		        "{\"type\":\"rsn_verify_request\"}", "{\"type\":\"player_grant\",\"grantId\":\"g-1\"}",
		        "{\"type\":\"claim_consent_request\",\"requestId\":\"no number\"}",
		        "{\"type\":\"data_request\",\"requestId\":1,\"seconds\":60,\"switches\":[{}]}"))
		{
			arrives(text);
		}
		assertEquals("kept", connection.getClanReason());
		assertNull(sessions.getSessionId());
		assertEquals(List.of(), lines);
		assertEquals(0, asked.get());
	}

	@Test(expected = IllegalStateException.class)
	public void aFaultOfTheProgramIsNoUnreadableMessage()
	{
		parts.getInstance(ConnectionRegistry.class).setOnReidentifyListener(() ->
		{
			throw new IllegalStateException("planted");
		});
		arrives("{\"type\":\"reidentify\"}");
	}

	private void arrives(final String text)
	{
		parts.getInstance(MessageListener.class).onMessage(null, null, text);
	}

	private static <T> T standsIn(final Class<T> type, final InvocationHandler handler)
	{
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
	}

	private Injector parts()
	{
		final Client client = standsIn(Client.class, (proxy, method, arguments) ->
		{
			if ("addChatMessage".equals(method.getName()))
			{
				lines.add((String) arguments[2]);
			}
			return "getGameState".equals(method.getName()) ? GameState.LOGGED_IN : null;
		});
		final Injector made = Guice.createInjector(binder ->
		{
			binder.bind(Client.class).toInstance(client);
			binder.bind(ScheduledExecutorService.class)
			        .toInstance(standsIn(ScheduledExecutorService.class, (proxy, method, arguments) -> null));
			binder.bind(PresetWriter.class).toInstance(new PresetWriter(null, new EventBus()));
			binder.bind(SocketConfig.class).toInstance(new SocketConfig()
			{
				@Override
				public ConfigMode mode()
				{
					return mode;
				}
			});
			binder.bind(ClientThread.class).toInstance(new ClientThread()
			{
				@Override
				public void invokeLater(final Runnable work)
				{
					work.run();
				}
			});
		});
		made.getInstance(ConnectionRegistry.class).setOnReidentifyListener(asked::incrementAndGet);
		return made;
	}
}
