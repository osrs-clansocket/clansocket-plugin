/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.runtime.emitters;

import java.util.List;
import java.util.Optional;

import javax.inject.Inject;

import net.runelite.api.Client;

import org.slf4j.Logger;

import com.clansocket.runtime.batching.MessageBatching;
import com.clansocket.core.types.MessageTypes;

public abstract class CaptureEmitter
{
	@Inject
	protected Client client;
	@Inject
	protected MessageBatching batcher;

	private final String listField;
	private final String emitKind;
	private final Logger logger;
	private volatile String lastFingerprint;
	private volatile MessageTypes lastSnapshot;

	protected CaptureEmitter(final String listField, final String emitKind, final Logger logger) {
		this.listField = listField;
		this.emitKind = emitKind;
		this.logger = logger;
	}

	protected abstract Optional<MessageTypes> buildSnapshot();

	public final void clearFingerprint()
	{
		lastFingerprint = null;
	}

	public final void forget()
	{
		clearFingerprint();
		lastSnapshot = null;
	}

	public final Optional<MessageTypes> snapshotNow()
	{
		return Optional.ofNullable(lastSnapshot);
	}

	public final void emit()
	{
		final MessageTypes snapshot = buildSnapshot().orElse(null);
		lastSnapshot = snapshot;
		if (snapshot == null)
		{
			return;
		}
		final String fp = (String) snapshot.get("fingerprint");
		if (fp.equals(lastFingerprint))
		{
			return;
		}
		batcher.enqueue(snapshot);
		lastFingerprint = fp;
		final Object list = snapshot.get(listField);
		final int size = list instanceof List ? ((List<?>) list).size() : 0;
		logger.debug("ClanSocket {} clan={} count={} fingerprint={}", emitKind, snapshot.get("clanName"), size, fp);
	}
}
