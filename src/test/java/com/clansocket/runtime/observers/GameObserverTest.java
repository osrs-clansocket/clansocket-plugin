/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.observers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.junit.Test;

import com.clansocket.runtime.adapters.ConnectionAdapterFixture;
import com.clansocket.runtime.adapters.SocketAdapter;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

public class GameObserverTest
{
	private static final Gson GSON = new Gson();
	private static final long BEAT_MS = 10L;
	private static final long LAST_MS = 1500L;
	private static final Set<String> CONTRACT = Set.of("bank_close", "bank_open", "boosts", "chat", "clan_roster",
	        "clan_titles_snapshot", "clue_completed", "clue_opened", "collection_log_entry", "collection_log_snapshot",
	        "combat_achievement_completed", "combat_achievements_catalog", "combat_achievements_snapshot", "container",
	        "container_delta", "damage_dealt", "damage_taken", "death", "diaries", "diary_completed", "farming_patch",
	        "identity", "interacting", "level_up", "location", "login_state", "loot", "menu_action", "pet_drop", "prayers",
	        "quest_completed", "quests", "rune_pouch", "slayer", "stats", "status_effect", "vitals", "world_hop",
	        "xp_gained");

	private final Map<String, List<JsonObject>> told = new TreeMap<>();

	private void answers(final ConnectionAdapterFixture relay, final long waitMs) throws Exception
	{
		for (String text = relay.next(waitMs); text != null; text = relay.next(waitMs))
		{
			final JsonObject frame = GSON.fromJson(text, JsonObject.class);
			if (!"batch".equals(frame.get("type").getAsString()))
			{
				continue;
			}
			frame.getAsJsonArray("events").forEach(event -> told
			        .computeIfAbsent(event.getAsJsonObject().get("type").getAsString(), type -> new ArrayList<>())
			        .add(event.getAsJsonObject()));
			relay.send("{\"type\":\"identity_ok\"}");
			relay.send("{\"type\":\"ack\",\"seq\":" + frame.get("seq").getAsLong() + "}");
		}
	}

	private JsonObject last(final String type)
	{
		final List<JsonObject> all = told.get(type);
		return all.get(all.size() - 1);
	}

	@Test
	public void aSessionOfTheGameTellsEveryEventOfTheContract() throws Exception
	{
		try (ConnectionAdapterFixture relay = new ConnectionAdapterFixture())
		{
			final SessionObserverFixture session = new SessionObserverFixture("Trial Player", 4242L,
			        () -> answers(relay, BEAT_MS));
			session.arrives(relay.url());
			session.plays();
			answers(relay, LAST_MS);
			assertEquals(new TreeSet<>(CONTRACT), told.keySet());
			assertEquals("4242", last("identity").get("accountHash").getAsString());
			assertEquals("Owner", last("identity").get("clanRank").getAsString());
			assertEquals(1203, last("clue_completed").get("total").getAsInt());
			assertTrue(told.get("location").stream()
			        .anyMatch(at -> at.get("x").getAsInt() == 3010 && at.get("y").getAsInt() == 3120));
			assertTrue(told.get("loot").get(0).has("where"));
			assertFalse(last("loot").has("where"));
			assertEquals(2964, last("location").get("x").getAsInt());
			assertEquals(List.of("EMOTE", "ITEM"), List.of(told.get("menu_action").get(2).get("targetKind").getAsString(),
			        last("menu_action").get("targetKind").getAsString()));
			assertEquals(2, last("container").getAsJsonArray("items").size());
			session.leaves();
			answers(relay, LAST_MS);
			assertEquals("LOGIN_SCREEN", last("login_state").get("state").getAsString());
			session.part(SocketAdapter.class).disconnect();
			session.game.close();
		}
	}
}
