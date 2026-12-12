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
package org.thunderdog.challegram.player;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.thunderdog.challegram.tool.Screen;

/**
 * TGx101 (user 2026-12-11 «корзина меняется со смайликом местами… как у нас стрелочка с гамбургером, крутится и меняется
 * значок… смайлик угловатый — корзину такую же угловатую, и будет бесшовный переход»): the field's smiley and the voice
 * preview's trash in one drawing — the same rounded-square line (the smiley's 26 dp, 1.8 of 24), turning half a circle as
 * one becomes the other.
 */
public final class Tgx101SwapIcon extends Drawable {
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path path = new Path();
  private final RectF rect = new RectF();
  private int color = 0xff000000;
  private int alpha = 255;
  /** 0: the trash, 1: the smiley */
  private float morph;

  public Tgx101SwapIcon () {
    paint.setStrokeCap(Paint.Cap.ROUND);
    paint.setStrokeJoin(Paint.Join.ROUND);
  }

  public void setMorph (float morph) {
    morph = Math.max(0f, Math.min(1f, morph));
    if (this.morph != morph) {
      this.morph = morph;
      invalidateSelf();
    }
  }

  public float getMorph () {
    return morph;
  }

  public void setColor (int color) {
    if (this.color != color) {
      this.color = color;
      invalidateSelf();
    }
  }

  @Override
  public int getIntrinsicWidth () {
    return Screen.dp(26f);
  }

  @Override
  public int getIntrinsicHeight () {
    return Screen.dp(26f);
  }

  private static float smooth (float x, float a, float b) {
    float t = Math.max(0f, Math.min(1f, (x - a) / (b - a)));
    return t * t * (3f - 2f * t);
  }

  @Override
  public void draw (@NonNull Canvas c) {
    float cx = getBounds().exactCenterX(), cy = getBounds().exactCenterY();
    float u = Screen.dp(26f) / 24f; // one unit of the 24-grid the smiley is drawn in
    // turning: half a circle in all, the change in its middle (where the drawing stands edgeways, smallest)
    float turn = smooth(morph, 0f, 1f);
    float swap = smooth(morph, .35f, .65f);
    float squeeze = 1f - .22f * (float) Math.sin(Math.PI * turn);
    c.save();
    c.translate(cx, cy);
    c.rotate(-180f * turn);
    c.scale(squeeze * u, squeeze * u);
    c.translate(-12f, -12f);
    paint.setStrokeWidth(1.8f);
    if (swap < 1f) drawTrash(c, (1f - swap));
    if (swap > 0f) {
      c.save();
      c.rotate(180f, 12f, 12f); // the smiley stands upright when the turn is over
      drawSmiley(c, swap);
      c.restore();
    }
    c.restore();
  }

  private void setPaint (float a, Paint.Style style) {
    paint.setStyle(style);
    int base = (int) (Color_alpha(color) * (alpha / 255f) * a);
    paint.setColor((color & 0x00ffffff) | (Math.max(0, Math.min(255, base)) << 24));
  }

  private static int Color_alpha (int color) {
    return color >>> 24;
  }

  private void drawSmiley (Canvas c, float a) {
    setPaint(a, Paint.Style.STROKE);
    rect.set(3.2f, 3.2f, 20.8f, 20.8f);
    c.drawRoundRect(rect, 6.5f, 6.5f, paint);
    path.rewind();
    rect.set(7.6f, 8.21f, 16.4f, 17.01f); // the smile: the lower arc of a 4.4 circle around (12, 12.61), as in the icon
    path.arcTo(rect, 25f, 130f, true);
    c.drawPath(path, paint);
    setPaint(a, Paint.Style.FILL);
    c.drawCircle(9f, 10f, 1.25f, paint);
    c.drawCircle(15f, 10f, 1.25f, paint);
  }

  // (user 2026-12-11 «корзина: вариант А»): a straight can with the smiley's round bottom corners, the lid as wide as the smiley
  private void drawTrash (Canvas c, float a) {
    setPaint(a, Paint.Style.STROKE);
    c.drawLine(3.2f, 6.6f, 20.8f, 6.6f, paint);
    path.rewind();
    path.moveTo(9.5f, 6.6f);
    path.lineTo(9.5f, 5.2f);
    path.quadTo(9.5f, 3.2f, 11.5f, 3.2f);
    path.lineTo(12.5f, 3.2f);
    path.quadTo(14.5f, 3.2f, 14.5f, 5.2f);
    path.lineTo(14.5f, 6.6f);
    c.drawPath(path, paint);
    path.rewind();
    path.moveTo(5f, 6.6f);
    path.lineTo(5f, 15.3f);
    rect.set(5f, 9.8f, 16f, 20.8f);
    path.arcTo(rect, 180f, -90f, false);
    path.lineTo(13.5f, 20.8f);
    rect.set(8f, 9.8f, 19f, 20.8f);
    path.arcTo(rect, 90f, -90f, false);
    path.lineTo(19f, 6.6f);
    c.drawPath(path, paint);
    c.drawLine(10.2f, 10.6f, 10.2f, 16.4f, paint);
    c.drawLine(13.8f, 10.6f, 13.8f, 16.4f, paint);
  }

  @Override
  public void setAlpha (int alpha) {
    this.alpha = alpha;
    invalidateSelf();
  }

  @Override
  public void setColorFilter (@Nullable ColorFilter colorFilter) {
    paint.setColorFilter(colorFilter);
    invalidateSelf();
  }

  @Override
  public int getOpacity () {
    return PixelFormat.TRANSLUCENT;
  }
}
