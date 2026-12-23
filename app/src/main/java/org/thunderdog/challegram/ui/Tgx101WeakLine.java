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
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.unsorted.Settings;

/** TGx101: a thin broken line running under the call timer while the connection is weak (user 2026-12-23) */
final class Tgx101WeakLine extends View {
  private static final float[] DASHES = {16, 5, 3, 6, 24, 5, 5, 9}; // dp, a dash and a gap by turns
  private static final float LOOP = 73f;
  private static final long LOOP_MS = 3000;

  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final boolean still = Settings.instance().needReduceMotion();

  Tgx101WeakLine (Context context) {
    super(context);
    paint.setStrokeCap(Paint.Cap.ROUND);
    paint.setStrokeWidth(Screen.dp(2.5f));
    setVisibility(GONE);
  }

  void setColor (int color) {
    paint.setColor(color);
    invalidate();
  }

  void setShown (boolean shown) {
    setVisibility(shown ? VISIBLE : GONE);
  }

  @Override
  protected void onDraw (Canvas c) {
    float dp = Screen.dp(100f) / 100f, half = paint.getStrokeWidth() / 2f, y = getHeight() / 2f, end = getWidth() - half;
    float x = still ? 0f : -LOOP * dp * (SystemClock.uptimeMillis() % LOOP_MS) / LOOP_MS;
    for (int i = 0; x < end; i = (i + 2) % DASHES.length) {
      float to = x + DASHES[i] * dp, l = Math.max(half, x + half), r = Math.min(end, to - half);
      if (r > l) c.drawLine(l, y, r, y, paint);
      x = to + DASHES[i + 1] * dp;
    }
    if (!still && isShown() && getWindowVisibility() == VISIBLE) postInvalidateDelayed(33);
  }
}
