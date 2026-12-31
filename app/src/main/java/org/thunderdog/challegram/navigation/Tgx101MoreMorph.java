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
package org.thunderdog.challegram.navigation;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.thunderdog.challegram.core.Lang;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-29 «нужна анимация перехода из 3 точек в стрелочку назад… чтобы и название, и сама иконка как-то плавно
 * перетекала… единая, без рывков, без каких-то пробелов»): a menu's «More» row that flows into «Back» and back again. One number,
 * 0 (three dots, «More») … 1 (the arrow, «Back»), draws every moment of it, so it can turn round halfway without a jump.
 */
public final class Tgx101MoreMorph {
  private Tgx101MoreMorph () { }

  private static float part (float p, float from, float to) {
    float x = Math.max(0f, Math.min(1f, (p - from) / (to - from)));
    return x * x * (3f - 2f * x);
  }

  /** Three dots draw out into a line, and the arrow's head opens out of its end like wings. It is one line all the way */
  public static final class Icon extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int color, size;
    private int alpha = 255;
    private float progress;

    public Icon (int color, int size) {
      this.color = color;
      this.size = size;
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeCap(Paint.Cap.ROUND);
      paint.setStrokeJoin(Paint.Join.ROUND);
      setBounds(0, 0, size, size);
    }

    void setProgress (float progress) {
      this.progress = progress;
      invalidateSelf();
    }

    private void line (float x1, float y1, float x2, float y2) {
      path.moveTo(x1, y1);
      path.lineTo(Math.abs(x2 - x1) + Math.abs(y2 - y1) < .02f ? x1 + .02f : x2, y2); // a dot is a line of no length
    }

    @Override
    public void draw (@NonNull Canvas c) {
      // on the icons' own 24 × 24 field
      final float line = part(progress, 0f, .62f), head = part(progress, .38f, 1f);
      final float left = 6f - line, right = 18f + 1.5f * line;
      path.rewind();
      line(left, 12f, left + 4f * line, 12f);
      line(12f - 3.5f * line, 12f, 12f + 3.5f * line, 12f);
      line(right - 4.5f * line, 12f, right, 12f);
      if (head > 0f) {
        double angle = Math.PI / 4 * head;
        float length = 9.4f * head, dx = (float) Math.cos(angle) * length, dy = (float) Math.sin(angle) * length;
        path.moveTo(left + dx, 12f - dy);
        path.lineTo(left, 12f);
        path.lineTo(left + dx, 12f + dy);
      }
      paint.setStrokeWidth(4f - 2f * line);
      paint.setColor(ColorUtils.alphaColor(alpha / 255f, color));
      final int save = c.save();
      c.translate(getBounds().left, getBounds().top);
      if (Lang.rtl()) c.scale(-1f, 1f, getBounds().width() / 2f, 0f);
      c.scale(getBounds().width() / 24f, getBounds().height() / 24f);
      c.drawPath(path, paint);
      c.restoreToCount(save);
    }

    @Override
    public int getIntrinsicWidth () {
      return size;
    }

    @Override
    public int getIntrinsicHeight () {
      return size;
    }

    @Override
    public void setAlpha (int alpha) {
      this.alpha = alpha;
      invalidateSelf();
    }

    @Override
    public void setColorFilter (@Nullable ColorFilter colorFilter) { }

    @Override
    public int getOpacity () {
      return PixelFormat.TRANSLUCENT;
    }
  }

  /** «›» of a row that turns down as its rows come out under it */
  public static final class Turn extends Drawable {
    private final Drawable what;
    private float turn;

    public Turn (Drawable what) {
      this.what = what;
      setBounds(what.getBounds());
    }

    void setTurn (float turn) {
      this.turn = turn;
      invalidateSelf();
    }

    @Override
    public void draw (@NonNull Canvas c) {
      final int save = c.save();
      c.rotate((Lang.rtl() ? -90f : 90f) * turn, what.getBounds().exactCenterX(), what.getBounds().exactCenterY());
      what.draw(c);
      c.restoreToCount(save);
    }

    @Override
    public int getIntrinsicWidth () {
      return what.getIntrinsicWidth();
    }

    @Override
    public int getIntrinsicHeight () {
      return what.getIntrinsicHeight();
    }

    @Override
    public void setAlpha (int alpha) {
      what.setAlpha(alpha);
    }

    @Override
    public void setColorFilter (@Nullable ColorFilter colorFilter) {
      what.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity () {
      return PixelFormat.TRANSLUCENT;
    }
  }

  /** An ordinary row of a menu till {@link #dress} */
  @SuppressLint("AppCompatCustomView")
  public static final class Row extends TextView {
    private String more, back;
    private Icon icon;
    private @Nullable Drawable arrow;
    private float progress;
    private boolean isBack;

    public Row (Context context) {
      super(context);
    }

    /** @param arrow at the row's other end, there while it is «More» */
    void dress (CharSequence back, Icon icon, @Nullable Drawable arrow) {
      this.more = getText().toString();
      this.back = back.toString();
      this.icon = icon;
      this.arrow = arrow;
      if (Lang.rtl()) {
        setCompoundDrawables(arrow, null, icon, null);
      } else {
        setCompoundDrawables(icon, null, arrow, null);
      }
    }

    boolean dressed () {
      return icon != null;
    }

    float progress () {
      return progress;
    }

    /** What it is from now on; the way there is drawn by {@link #setProgress} */
    void setTarget (boolean isBack) {
      this.isBack = isBack;
      setText(isBack ? back : more);
    }

    void setProgress (float progress) {
      this.progress = progress;
      icon.setProgress(progress);
      if (arrow != null) arrow.setAlpha(Math.round(255 * (1f - part(progress, 0f, .5f))));
      invalidate();
    }

    @Override
    protected void onDraw (Canvas c) {
      if (icon == null || progress == (isBack ? 1f : 0f)) { // at rest; the word is already the next one before the first step
        super.onDraw(c);
        return;
      }
      // the icons as they are, the words letter by letter
      final int left = getCompoundPaddingLeft(), right = getWidth() - getCompoundPaddingRight();
      int save = c.save();
      c.clipRect(0, 0, left, getHeight());
      super.onDraw(c);
      c.restoreToCount(save);
      save = c.save();
      c.clipRect(right, 0, getWidth(), getHeight());
      super.onDraw(c);
      c.restoreToCount(save);
      save = c.save();
      c.clipRect(left, 0, right, getHeight());
      final TextPaint paint = getPaint();
      final float base = getBaseline(), way = getTextSize() * .7f;
      final int color = getCurrentTextColor();
      if (Lang.rtl()) { // joined letters can't be taken apart: the whole words
        word(c, more, right - paint.measureText(more), base - way * progress, paint, color, 1f - progress);
        word(c, back, right - paint.measureText(back), base + way * (1f - progress), paint, color, progress);
      } else {
        letters(c, more, left, base, way, paint, color, false);
        letters(c, back, left, base, way, paint, color, true);
      }
      paint.setColor(color);
      c.restoreToCount(save);
    }

    private static void word (Canvas c, String s, float x, float y, TextPaint paint, int color, float alpha) {
      paint.setColor(ColorUtils.alphaColor(alpha, color));
      c.drawText(s, x, y, paint);
    }

    /** The old letters go up and out while the new ones come up into their places, a wave from the icon along the word */
    private void letters (Canvas c, String s, float x, float base, float way, TextPaint paint, int color, boolean coming) {
      final int count = Math.max(more.length(), back.length());
      for (int i = 0; i < s.length(); i++) {
        float start = count > 1 ? .45f * i / (count - 1) : 0f;
        // the old letter is mostly gone when the new one takes its place, so they don't lie over each other
        float f = coming ? part(progress, start + .17f, start + .55f) : part(progress, start, start + .36f);
        float alpha = coming ? f : 1f - f;
        if (alpha > 0f) {
          paint.setColor(ColorUtils.alphaColor(alpha, color));
          c.drawText(s, i, i + 1, x + paint.measureText(s, 0, i), base + (coming ? way * (1f - f) : -way * f), paint);
        }
      }
    }
  }
}
