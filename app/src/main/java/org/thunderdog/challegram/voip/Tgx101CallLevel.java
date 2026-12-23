/*
 * This file is a part of TGx101, a modification of Telegram X
 * Copyright © 2026 1vank0 (https://github.com/Ivan-k0/plumagram-android)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.thunderdog.challegram.voip;

import android.os.SystemClock;

/**
 * TGx101: how loud the other person speaks right now, for the waves on the call screen. A number only, nothing is kept.
 * Written by the call's own thread, read by the screen
 */
public final class Tgx101CallLevel {
  private Tgx101CallLevel () { }

  private static volatile float level;
  private static volatile long at;

  /** the peak of the last tenth of a second, ordinary speech gives .35 … .85 (a call on 2026-12-23), silence 0 … .03 */
  public static void set (float peak) {
    level = peak;
    at = SystemClock.elapsedRealtime();
  }

  /** 0 … 1; silence once nothing came for half a second */
  public static float get () {
    if (SystemClock.elapsedRealtime() - at > 500) return 0f;
    return Math.max(0f, Math.min(1f, (level - .04f) / .55f));
  }
}
