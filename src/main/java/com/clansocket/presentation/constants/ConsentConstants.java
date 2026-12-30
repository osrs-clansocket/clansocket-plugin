/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.presentation.constants;

import java.awt.Color;

public final class ConsentConstants
{
	public static final int BORDER_WIDTH = 1;
	public static final int PULSE_INTERVAL_MS = 50;
	public static final float PULSE_STEP = 0.02f;
	public static final int GAP = 2;
	public static final int SUBTITLE_WIDTH = 180;
	public static final int SERVICE_WIDTH = 120;
	public static final Color PULSE_GREEN = new Color(70, 200, 110);
	public static final Color PULSE_GRAY = new Color(80, 80, 80);
	public static final Color BTN_REJECT = new Color(180, 70, 70);
	public static final int GRANT_REFRESH_MS = 1000;

	private ConsentConstants() {
	}
}
