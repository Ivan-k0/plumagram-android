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
 * TGx101: how loud the other person speaks right now, and oneself, for the light on the call screen. A number only, nothing is kept.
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

  // One's own voice: the microphone's peak, measured beside the call's own recording (tgvoip.cpp)

  private static volatile boolean micOff;
  private static float loudestMic;
  private static long micLoggedAt;

  public static void setMicOff (boolean off) {
    micOff = off;
  }

  /** 0 … 1; silence with the microphone off. The loudspeaker is heard by the microphone too: while the other person
   *  speaks a fainter sound of one's own is taken for that echo. Called by the screen for its every frame */
  public static float own () {
    float peak = TgCallsController.tgx101MicPeak();
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && testVoice()) {
      double t = SystemClock.elapsedRealtime() / 1000d;
      return t % 11d < 5d ? (float) Math.max(0d, Math.min(1d, .62d + .24d * Math.sin(t * 6.1d) + .2d * Math.sin(t * 9.7d + 1d))) : 0f;
    }
    loudestMic = Math.max(loudestMic, peak);
    long now = SystemClock.elapsedRealtime();
    if (now - micLoggedAt >= 3000) {
      org.thunderdog.challegram.Tgx101Diag.mark("[call] own voice level max " + String.format(java.util.Locale.US, "%.3f", loudestMic) + (micOff ? ", mic off" : ""));
      loudestMic = 0f;
      micLoggedAt = now;
    }
    if (micOff) return 0f;
    float own = Math.max(0f, Math.min(1f, (peak - .03f) / .4f)), other = get();
    return other > .1f ? Math.max(0f, own - other) : own;
  }

  // diagnostics builds only: «adb shell setprop debug.tgx101.callvoice 1» before the call plays one's own voice on the screen, five
  // seconds of every eleven — the emulator's microphone is silent
  private static int test = -1;

  private static boolean testVoice () {
    if (test == -1) {
      test = 0;
      try {
        if ("1".equals(Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, "debug.tgx101.callvoice"))) test = 1;
      } catch (Throwable ignored) { }
    }
    return test == 1;
  }
}
