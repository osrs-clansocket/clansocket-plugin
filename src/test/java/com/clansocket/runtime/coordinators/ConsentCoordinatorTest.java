/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.coordinators;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.clansocket.runtime.coordinators.ConsentCoordinator;
import com.clansocket.runtime.state.RequestState;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.inject.Guice;
import com.google.inject.Injector;

public class ConsentCoordinatorTest
{
	private static RequestState dispatched(final String secondsAndSwitches)
	{
		final Injector plugin = Guice.createInjector();
		final RequestState store = plugin.getInstance(RequestState.class);
		final ConsentCoordinator dispatch = plugin.getInstance(ConsentCoordinator.class);
		final JsonObject frame = new Gson().fromJson("{\"type\":\"data_request\",\"requestId\":3,"
		        + "\"requestingDisplayName\":\"OSRS Clans\",\"requester\":\"Clan owner\",\"mode\":\"window\","
		        + "\"expiresAt\":" + (System.currentTimeMillis() + 60_000L) + "," + secondsAndSwitches + "}",
		        JsonObject.class);
		dispatch.tryHandle("data_request", frame);
		return store;
	}

	@Test
	public void requestInRangeIsPrompted()
	{
		assertNotNull(dispatched("\"seconds\":300,\"switches\":[\"streamBank\"]").current());
	}

	@Test
	public void requestOutsideTheContractIsDropped()
	{
		assertNull(dispatched("\"seconds\":301,\"switches\":[\"streamBank\"]").current());
		assertNull(dispatched("\"seconds\":0,\"switches\":[\"streamBank\"]").current());
		assertNull(dispatched("\"switches\":[\"streamBank\"]").current());
		assertNull(dispatched("\"seconds\":60,\"switches\":[\"streamEverything\"]").current());
	}
}
