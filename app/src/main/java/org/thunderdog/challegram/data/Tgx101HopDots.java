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
package org.thunderdog.challegram.data;

import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.animation.Interpolator;

import androidx.core.view.animation.PathInterpolatorCompat;

import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-11-10 «3 точки перепрыгивают через друг дружку»; 2026-12-27, mockup «Точки, 5 вариантов», «3 вариант
 * анимации»): something is on its way — a transcription, a person typing. Three dots in a row change places: the right one
 * flies in a big arc over the other two to the left end, a little larger on top, while those two hop one place to the
 * right. A dot is brighter while it moves. Once in 1.3 s, the same everywhere.
 */
public final class Tgx101HopDots {
  private Tgx101HopDots () { }

  private static final long CYCLE_MS = 1300;
  private static final float STEP = 6f, RADIUS = 1.5f, FLATNESS = .8f, REST_ALPHA = .5f, GROWTH = .35f;
  /** when each dot leaves, is at its brightest, and lands (parts of the cycle), the left one first */
  private static final float[] LEAVES = {.3175f, .2222f, 0f}, BRIGHTEST = {.4952f, .4f, .3333f}, LANDS = {.8254f, .7302f, .9524f};

  private static final Interpolator MOVE = PathInterpolatorCompat.create(.4f, 0f, .2f, 1f);
  private static final Interpolator LIGHTS = PathInterpolatorCompat.create(.65f, .05f, .65f, .9f);
  private static final Interpolator DIMS = PathInterpolatorCompat.create(.25f, .15f, .3f, .95f);

  /** the room the three dots take */
  public static int width () {
    return Screen.dp(STEP * 2 + RADIUS * 2);
  }

  /** draws the dots centred on (cx, cy); the caller redraws while they are shown */
  public static void draw (Canvas c, float cx, float cy, int color) {
    final float step = Screen.dpf(STEP), radius = Screen.dpf(RADIUS);
    final float p = SystemClock.uptimeMillis() % CYCLE_MS / (float) CYCLE_MS;
    for (int i = 0; i < 3; i++) {
      final boolean flies = i == 2;
      final double angle = Math.PI * MOVE.getInterpolation(part(p, LEAVES[i], LANDS[i]));
      final float arc = flies ? step : step / 2f, height = (float) Math.sin(angle);
      final float middle = flies ? cx : cx + (i - .5f) * step;
      final float x = middle + arc * (float) Math.cos(angle) * (flies ? 1f : -1f);
      final float light = p < BRIGHTEST[i] ? LIGHTS.getInterpolation(part(p, LEAVES[i], BRIGHTEST[i])) : 1f - DIMS.getInterpolation(part(p, BRIGHTEST[i], LANDS[i]));
      c.drawCircle(x, cy - arc * height * FLATNESS, radius * (flies ? 1f + GROWTH * height : 1f), Paints.fillingPaint(ColorUtils.alphaColor(REST_ALPHA + (1f - REST_ALPHA) * light, color)));
    }
  }

  private static float part (float p, float from, float to) {
    return Math.max(0f, Math.min(1f, (p - from) / (to - from)));
  }
}
