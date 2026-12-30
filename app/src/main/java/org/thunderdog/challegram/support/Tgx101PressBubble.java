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
package org.thunderdog.challegram.support;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.Interpolator;

import androidx.annotation.NonNull;
import androidx.core.view.animation.PathInterpolatorCompat;

import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.android.ViewUtils;

/**
 * TGx101 (user 2026-12-30 «Нажатия на кнопки в таких окнах можно иначе подсвечивать? Нужна другая анимация»): a pressed row of a
 * menu — a soft round bubble inside the card, the one of the small menus (Tgx101CompactMenu.Highlight, 2026-12-09), not the grey
 * wave cut square at the card's edges. A quick tap shows it too: it comes up in full, then goes.
 */
public final class Tgx101PressBubble extends Drawable {
  private static final long IN_MS = 120, OUT_MS = 200;
  private static final Interpolator CURVE = PathInterpolatorCompat.create(.3f, 0f, .2f, 1f);

  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF rect = new RectF();
  private final int color;
  private ValueAnimator animator;
  private float shown; // 0..1
  private boolean pressed, coming;

  private Tgx101PressBubble (int color) {
    this.color = color;
  }

  public static void set (View row) {
    ViewUtils.setBackground(row, new Tgx101PressBubble(Theme.isDark() ? 0x1effffff : 0x14000000));
  }

  @Override
  public boolean isStateful () {
    return true;
  }

  @Override
  protected boolean onStateChange (@NonNull int[] state) {
    boolean now = false;
    for (int s : state) if (s == android.R.attr.state_pressed || s == android.R.attr.state_focused) now = true;
    if (pressed == now) return false;
    pressed = now;
    if (now) animate(true);
    else if (!coming) animate(false); // still coming up: goes when it is up
    return true;
  }

  private void animate (boolean in) {
    if (animator != null) {
      animator.removeAllListeners();
      animator.cancel();
    }
    coming = in;
    animator = ValueAnimator.ofFloat(shown, in ? 1f : 0f);
    animator.setDuration(in ? IN_MS : OUT_MS);
    animator.setInterpolator(CURVE);
    animator.addUpdateListener(a -> {
      shown = (float) a.getAnimatedValue();
      invalidateSelf();
    });
    animator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (!coming) return;
        coming = false;
        if (!pressed) animate(false);
      }
    });
    animator.start();
  }

  @Override
  public void draw (@NonNull Canvas c) {
    if (shown <= 0f) return;
    Rect b = getBounds();
    rect.set(b.left + Screen.dp(6f), b.top + Screen.dp(1f), b.right - Screen.dp(6f), b.bottom - Screen.dp(1f));
    paint.setColor(color);
    paint.setAlpha(Math.round((color >>> 24) * shown));
    final float radius = Screen.dp(12f);
    c.drawRoundRect(rect, radius, radius, paint);
  }

  @Override public void setAlpha (int alpha) { }
  @Override public void setColorFilter (ColorFilter colorFilter) { }
  @Override public int getOpacity () { return PixelFormat.TRANSLUCENT; }
}
