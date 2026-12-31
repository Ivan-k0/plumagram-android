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
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;

import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-11-10 «3 точки перепрыгивают через друг дружку»; 2026-12-31, mockup «Б1», «Точка перепрыгнула и потом
 * плавно перекатилась слева направо»): something is on its way — a transcription, a person typing. The bright dot flies
 * from the right over the two pale ones, which only slide one place to the right, and springs as it lands on the left;
 * then its light rolls over the dots from left to right, and the one it stops at flies next. 1.6 s, the same everywhere.
 */
public final class Tgx101HopDots {
  private Tgx101HopDots () { }

  private static final long CYCLE_MS = 1600;
  private static final float STEP = 6f, HEIGHT = 7f, RADIUS = 1.65f, LIT_RADIUS = 1.95f, REST_ALPHA = .36f;
  /** the flight ends, the light starts to roll and arrives (parts of the cycle) */
  private static final float LANDS = .4f, ROLLS = .46f, ARRIVES = .98f;

  /** the room the three dots take */
  public static int width () {
    return Screen.dp(STEP * 2 + LIT_RADIUS * 2);
  }

  /** draws the dots centred on (cx, cy); the caller redraws while they are shown */
  public static void draw (Canvas c, float cx, float cy, int color) {
    final float p = SystemClock.uptimeMillis() % CYCLE_MS / (float) CYCLE_MS;
    final float step = Screen.dpf(STEP), left = cx - step;
    final boolean rolling = p >= ROLLS;
    final float roll = part(p, ROLLS, ARRIVES), light = 2f * (.3f * roll + .7f * smooth(roll));

    final float slide = smooth(part(p, LANDS * .25f, LANDS * .85f));
    for (int i = 0; i < 2; i++) {
      final float lit = rolling ? lit(i + 1, light) : 0f;
      c.drawCircle(left + step * (i + slide), cy, Screen.dpf(RADIUS + (LIT_RADIUS - RADIUS) * lit), paint(lit, color));
    }

    final float flight = part(p, 0f, LANDS), way = .35f * flight + .65f * smooth(flight), height = 4f * way * (1f - way);
    final float spring = bump(part(p, LANDS - .02f, LANDS + .14f)), speed = flight > 0f && flight < 1f ? .2f * Math.abs(1f - 2f * way) : 0f;
    final float lit = rolling ? lit(0, light) : 1f;
    final float radius = Screen.dpf(LIT_RADIUS * (1f + .22f * height) - (LIT_RADIUS - RADIUS) * (1f - lit));
    final float x = left + step * 2f * (1f - way), y = cy + Screen.dpf(.3f * spring - HEIGHT * height);
    final float rx = radius * (1f + .16f * spring - .4f * speed), ry = radius * (1f - .16f * spring + .6f * speed);
    final RectF oval = Paints.getRectF();
    oval.set(x - rx, y - ry, x + rx, y + ry);
    c.drawOval(oval, paint(lit, color));
  }

  private static Paint paint (float lit, int color) {
    return Paints.fillingPaint(ColorUtils.alphaColor(REST_ALPHA + (1f - REST_ALPHA) * lit, color));
  }

  private static float lit (int dot, float light) {
    return smooth(Math.max(0f, 1f - Math.abs(dot - light)));
  }

  private static float smooth (float x) {
    return x * x * x * (x * (x * 6f - 15f) + 10f);
  }

  private static float bump (float x) {
    final float s = (float) Math.sin(Math.PI * x);
    return s * s;
  }

  private static float part (float p, float from, float to) {
    return Math.max(0f, Math.min(1f, (p - from) / (to - from)));
  }
}
