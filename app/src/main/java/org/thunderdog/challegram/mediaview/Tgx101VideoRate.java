/*
 * This file is a part of PlumaGram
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
package org.thunderdog.challegram.mediaview;

import android.os.Handler;
import android.os.Looper;
import android.view.Display;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.unsorted.Settings;

/**
 * TGx101 (user 2026-12-28 «2 и 3 можем делать»): while a video plays over the whole screen and nobody touches it, the
 * screen needs no more frames than the video has. The window then asks for a lower rate that the video's own divides
 * evenly; a touch or anything else that moves the viewer brings the full rate back at once.
 *
 * Only rates the display itself calls seamless are taken (Android 12+): any other switch may blink black.
 */
final class Tgx101VideoRate {
  private static final long CALM_MS = 2500;
  /** how far from a whole number of screen frames per video frame may be: 29.97 at 60 is 2.002, 24 at 60 is 2.5 */
  private static final float TOLERANCE = .06f;

  interface Source {
    /** frames a second as shown now, the speed counted in; 0 when no video plays over the whole screen or it isn't known, NaN while it still loads */
    float shownFrameRate ();
  }

  private final BaseActivity context;
  private final Source source;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final Runnable calm = this::onCalm;
  private boolean low, closed;

  Tgx101VideoRate (BaseActivity context, Source source) {
    this.context = context;
    this.source = source;
  }

  /** a touch, a pause, the next video, the small window: the full rate now, and another look when all is calm */
  void stir () {
    if (closed || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return;
    raise();
    handler.removeCallbacks(calm);
    handler.postDelayed(calm, CALM_MS);
  }

  /** the viewer leaves or the app is not in front */
  void stop () {
    handler.removeCallbacks(calm);
    raise();
  }

  void close () {
    stop();
    closed = true;
  }

  private void raise () {
    if (!low) return;
    low = false;
    context.tgx101AskHighRefreshRate();
  }

  private void onCalm () {
    if (closed || low || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S || Settings.instance().tgx101KeepHighRate()) return;
    final float fps = source.shownFrameRate();
    if (Float.isNaN(fps)) { // it was still loading (2026-12-29: a slow start was never looked at again)
      handler.postDelayed(calm, CALM_MS);
      return;
    }
    if (fps <= 0f) return;
    final Display display = context.getWindowManager().getDefaultDisplay();
    final Display.Mode mode = pick(display, fps);
    Tgx101Diag.mark("display: video at " + fps + " frames a second, " + (mode != null ? Math.round(mode.getRefreshRate()) + " Hz is enough" : "no lower rate fits"));
    if (mode == null) return;
    low = true;
    context.tgx101AskRefreshRate(mode);
  }

  @androidx.annotation.RequiresApi(android.os.Build.VERSION_CODES.S)
  private static Display.Mode pick (Display display, float fps) {
    final Display.Mode current = display.getMode();
    Display.Mode best = null;
    for (float rate : current.getAlternativeRefreshRates()) {
      if (rate > current.getRefreshRate() - 1f || !fits(rate, fps)) continue;
      if (best != null && rate >= best.getRefreshRate()) continue;
      for (Display.Mode mode : display.getSupportedModes()) {
        if (mode.getPhysicalWidth() == current.getPhysicalWidth() && mode.getPhysicalHeight() == current.getPhysicalHeight() && Math.abs(mode.getRefreshRate() - rate) < .1f) {
          best = mode;
          break;
        }
      }
    }
    return best;
  }

  /** below 48 Hz the controls and the messages that come would crawl */
  static boolean fits (float rate, float fps) {
    if (rate < 47.5f) return false;
    final float perFrame = rate / fps;
    final int whole = Math.round(perFrame);
    return whole >= 1 && Math.abs(perFrame - whole) <= TOLERANCE;
  }
}
