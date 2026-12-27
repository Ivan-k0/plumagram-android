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

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;

/**
 * TGx101 (user 2026-12-11 «корзинка открывается, туда всё пропадает, и сверху крышка закрывается» — for the classic bar,
 * the wave and the dictation card alike): a trash can drawn over the bar where the recording was thrown away. It pops
 * up, opens its lid, waits while what was thrown shrinks into it, shuts the lid with a little bounce and goes.
 */
public final class Tgx101TrashView extends View {
  /** 0…1 of the whole play; the thrown things should go in between {@link #IN_FROM} and {@link #IN_TO} */
  public static final long DURATION = 1900;
  /** a recording thrown away (nothing to throw in but its red dot): as quick as the reference's */
  public static final long DURATION_DOT = 1300;
  public static final float IN_FROM = .16f, IN_TO = .58f;

  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF rect = new RectF();
  private float cx, cy, t = -1f;
  private float thrownDy; // the thrown thing's centre below the can's, kept as the can moves

  /** where the can stands now, in this view's coordinates; false: stay where it is */
  public interface Anchor {
    boolean locate (float[] out);
  }

  private @androidx.annotation.Nullable Anchor anchor;
  private final float[] at = new float[2];
  private @androidx.annotation.Nullable android.graphics.Bitmap thrown;
  private final RectF thrownFrom = new RectF();
  private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
  private android.animation.ValueAnimator anim;
  private @androidx.annotation.Nullable Tgx101SwapIcon swapIcon;
  private @androidx.annotation.Nullable android.graphics.Bitmap bar;
  private final RectF barAt = new RectF();

  /** the recording's bar, as it stood: it fades and shrinks a little in its place as the play starts */
  public void setBar (@androidx.annotation.Nullable android.graphics.Bitmap bar, @androidx.annotation.Nullable RectF at) {
    if (this.bar != null && this.bar != bar) this.bar.recycle();
    this.bar = at != null ? bar : null;
    if (at != null) barAt.set(at);
  }

  private boolean dot; // the red dot of the recording drops in (nothing else was thrown)

  public Tgx101TrashView (Context context) {
    super(context);
    paint.setStyle(Paint.Style.FILL);
    paint.setStrokeCap(Paint.Cap.ROUND);
  }

  /** where it stands: the centre, in this view's coordinates */
  private float startDx, startDy;

  /** where the bar's trash stood against the can's place: the can starts there and settles in */
  public void setStart (float dx, float dy) {
    startDx = dx;
    startDy = dy;
  }

  private float smileyScale = 1f;
  private boolean fromBar;

  /** how large the field's smiley is drawn; {@code fromBar}: the can starts as the bar's own trash, of the plain size */
  public void setSmileyScale (float scale, boolean fromBar) {
    this.smileyScale = scale;
    this.fromBar = fromBar;
  }

  public void play (float cx, float cy, @androidx.annotation.Nullable android.graphics.Bitmap thrown, @androidx.annotation.Nullable RectF from, @androidx.annotation.Nullable Anchor anchor, boolean dot) {
    this.cx = cx;
    this.cy = cy;
    this.anchor = anchor;
    if (this.thrown != null && this.thrown != thrown) this.thrown.recycle();
    this.thrown = thrown;
    if (from != null) {
      thrownFrom.set(from);
      thrownDy = from.centerY() - cy;
    }
    this.dot = dot && thrown == null;
    if (anim != null) anim.cancel();
    anim = android.animation.ValueAnimator.ofFloat(0f, 1f);
    anim.setDuration(dot ? DURATION_DOT : DURATION);
    anim.setInterpolator(new android.view.animation.LinearInterpolator());
    anim.addUpdateListener(a -> {
      t = (float) a.getAnimatedValue();
      invalidate();
    });
    anim.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        t = -1f;
        if (bar != null) {
          bar.recycle();
          bar = null;
        }
        if (Tgx101TrashView.this.thrown != null) {
          Tgx101TrashView.this.thrown.recycle();
          Tgx101TrashView.this.thrown = null;
        }
        invalidate();
      }
    });
    anim.start();
  }

  /** a new recording begins: nothing of the last one stays over it */
  public void stop () {
    if (anim != null) anim.cancel();
  }

  public boolean isPlaying () {
    return t >= 0f || (anim != null && anim.isRunning());
  }

  /** for the journal: where the can stood last */
  public String lastPlace () {
    return cx + "," + cy;
  }

  private static float range (float t, float from, float to) {
    return Math.max(0f, Math.min(1f, (t - from) / (to - from)));
  }

  private static float easeOut (float x) {
    return 1f - (1f - x) * (1f - x);
  }

  private static float back (float x) { // overshoot
    float c = 2.2f;
    return 1f + (c + 1f) * (float) Math.pow(x - 1f, 3) + c * (float) Math.pow(x - 1f, 2);
  }

  @Override
  protected void onDraw (Canvas c) {
    if (t < 0f) return;
    // (user 2026-12-11 «удаление с открытой клавиатурой — корзинка висит в воздухе»): the bar goes down with the keyboard,
    // the can goes with it, and so does what is being thrown in
    if (anchor != null && anchor.locate(at)) {
      cx = at[0];
      cy = at[1];
      thrownFrom.offsetTo(thrownFrom.left, cy + thrownDy - thrownFrom.height() / 2f);
    }
    // (user 2026-12-11 «корзина: вариант А… почему корзина не крутится назад в смайл?»): the can is the bar's own trash
    // (drawn in lines, as the smiley) — already there, no pop; at the end it turns back into the field's smiley
    float swap = range(t, .8f, 1f);
    float settle = 1f - easeOut(range(t, 0f, .2f));
    final float x0 = cx + startDx * settle, y0 = cy + startDy * settle;
    // lid: opens, stays open while things go in, shuts with a bounce
    // (user 2026-12-11 «корзинка улетает сильно высоко… не должна улетать за пределы поля»): the lid only lifts a little
    // (user 2026-12-11 «она подпрыгивает и крышка вылазит за поле… сделать вообще без крышки»): the can stands still, shut
    float open = 0f * (dot ? easeOut(range(t, .02f, .12f)) * (1f - back(range(t, .4f, .54f))) : easeOut(range(t, .04f, .16f)) * (1f - back(range(t, .6f, .74f))));
    float appear = dot ? easeOut(range(t, 0f, .12f)) : 1f; // the can comes in around the dot
    float hit = dot ? range(t, .5f, .62f) : range(t, .7f, .8f);
    float squash = 0f * hit; // no hop
    final float size = 1f + (smileyScale - 1f) * (fromBar ? 1f - settle : 1f);
    float g = Screen.dp(26f) / 24f * size; // the smiley's grid
    int color = Theme.iconColor();

    // the bar: ~250 ms of fading, 4% smaller, where it stood
    if (bar != null && !bar.isRecycled()) {
      long total = dot ? DURATION_DOT : DURATION;
      float f = range(t, 0f, 250f / total);
      if (f < 1f) {
        float e = easeOut(f);
        float sc = 1f - .04f * e;
        c.save();
        c.scale(sc, sc, barAt.centerX(), barAt.centerY());
        bitmapPaint.setAlpha((int) (255 * (1f - e)));
        c.drawBitmap(bar, null, barAt, bitmapPaint);
        c.restore();
      }
    }

    // what was thrown: shrinks and flies down into the open can, behind its front
    if (thrown != null && !thrown.isRecycled()) {
      float k = range(t, IN_FROM, IN_TO);
      if (k < 1f) {
        // (user 2026-12-11 «должно аккуратненько, где на месте, туда и уходит», the reference: the wave runs left along its
        // own line into the can) — both ends close in on the can, the height goes only at the very end
        float e = k * k;
        float u = Screen.dp(1f);
        float l = thrownFrom.left + (x0 - 2 * u - thrownFrom.left) * e, r = thrownFrom.right + (x0 + 2 * u - thrownFrom.right) * e;
        float h = thrownFrom.height() * (1f - .8f * range(k, .55f, 1f));
        float y = thrownFrom.centerY() + (y0 - thrownFrom.centerY()) * e;
        rect.set(Math.min(l, r), y - h / 2, Math.max(l, r), y + h / 2);
        // (user 2026-12-11 17:48 «испаряться во время полёта»): it fades on the way, not just at the mouth
        float melt = range(k, .1f, .85f);
        bitmapPaint.setAlpha((int) (255 * (1f - melt * melt * (3f - 2f * melt))));
        c.drawBitmap(thrown, null, rect, bitmapPaint);
      }
    }

    // the recording's red dot: it stood here blinking, it drops into the can
    if (dot) {
      float k = range(t, .06f, .42f);
      if (k < 1f) {
        float r = (Screen.dp(5f) - 1) * (1f - .6f * k * k);
        float y = y0 - Screen.dp(3f) * (float) Math.sin(Math.min(1f, k / .35f) * Math.PI / 2) * (1f - k) + Screen.dp(5f) * k * k;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(me.vkryl.core.ColorUtils.alphaColor(1f - range(k, .7f, 1f), 0xffff3b36));
        c.drawCircle(x0, y, r, paint);
      }
    }

    if (swap > 0f) {
      if (swapIcon == null) swapIcon = new Tgx101SwapIcon();
      swapIcon.setColorFilter(new android.graphics.PorterDuffColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN));
      swapIcon.setMorph(swap);
      int half = Screen.dp(13f);
      swapIcon.setBounds(-half, -half, half, half);
      c.save();
      c.translate(x0, y0);
      c.scale(size, size);
      swapIcon.draw(c);
      c.restore();
      return;
    }

    c.save();
    c.translate(x0, y0);
    // (user 2026-12-11 «корзина прыгнула за поле ввода»): the squash's pivot was taken in pixels before the grid's scale —
    // the can stood ~7 dp above the smiley's place. Now it stands on its centre, squashed on its own bottom
    c.scale(appear * g, appear * g);
    c.translate(-12f, -12f);
    c.scale(1f + squash, 1f - squash, 12f, 20.8f);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(1.8f);
    paint.setStrokeJoin(Paint.Join.ROUND);
    paint.setColor(me.vkryl.core.ColorUtils.alphaColor(appear, color));
    android.graphics.Path p = new android.graphics.Path();
    p.moveTo(5f, 6.6f);
    p.lineTo(5f, 15.3f);
    rect.set(5f, 9.8f, 16f, 20.8f);
    p.arcTo(rect, 180f, -90f, false);
    p.lineTo(13.5f, 20.8f);
    rect.set(8f, 9.8f, 19f, 20.8f);
    p.arcTo(rect, 90f, -90f, false);
    p.lineTo(19f, 6.6f);
    c.drawPath(p, paint);
    c.drawLine(10.2f, 10.6f, 10.2f, 16.4f, paint);
    c.drawLine(13.8f, 10.6f, 13.8f, 16.4f, paint);
    // the lid with its handle: lifts and swings open on its left end, shuts again
    c.save();
    c.translate(0, -1.2f * open);
    c.rotate(-20f * open, 3.2f, 6.6f);
    c.drawLine(3.2f, 6.6f, 20.8f, 6.6f, paint);
    p.rewind();
    p.moveTo(9.5f, 6.6f);
    p.lineTo(9.5f, 5.2f);
    p.quadTo(9.5f, 3.2f, 11.5f, 3.2f);
    p.lineTo(12.5f, 3.2f);
    p.quadTo(14.5f, 3.2f, 14.5f, 5.2f);
    p.lineTo(14.5f, 6.6f);
    c.drawPath(p, paint);
    c.restore();
    paint.setStyle(Paint.Style.FILL);
    c.restore();
  }
}
