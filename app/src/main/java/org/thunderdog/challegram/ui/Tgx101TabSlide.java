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

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.AnimationUtils;
import android.view.animation.Interpolator;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.animation.PathInterpolatorCompat;
import androidx.recyclerview.widget.RecyclerView;

/**
 * TGx101 (user 2026-12-27 «переключение „когда пишу“ и „когда читаю“ должно быть плавным и красивым»): the page under the tabs
 * goes aside as a whole and the other one comes from the other side, while the tabs stay. What was on the screen moves as a
 * picture, so the list may be filled anew at once and nothing in it jumps.
 */
final class Tgx101TabSlide extends RecyclerView.ItemDecoration implements ViewTreeObserver.OnPreDrawListener, RecyclerView.OnChildAttachStateChangeListener {
  interface Target {
    /** where what doesn't move ends, from the list's top */
    int fixedBottom ();
    /** @param progress of the way to the new tab; @param shift of the new page, in px */
    void onSlide (float progress, float shift);
    boolean isFixed (View child);
  }

  private static final long DURATION = 300;
  private static final Interpolator CURVE = PathInterpolatorCompat.create(.25f, .1f, .2f, 1f);

  private final RecyclerView list;
  private final Target target;
  private final Paint paint = new Paint();
  private RecyclerView.ItemAnimator itemAnimator;
  private Bitmap picture;
  private long startedAt;
  private float shift;
  private int direction;
  private boolean running;

  Tgx101TabSlide (RecyclerView list, Target target) {
    this.list = list;
    this.target = target;
  }

  /** @param toRight the new page is to the right of the shown one; @param fill puts the new page into the list */
  void run (boolean toRight, Runnable fill) {
    int top = Math.max(0, target.fixedBottom()), width = list.getWidth(), height = list.getHeight() - top;
    boolean still = Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled();
    Bitmap before = null;
    if (!still && width > 0 && height > 0) {
      try {
        list.stopScroll();
        if (list.getItemAnimator() != null) list.getItemAnimator().endAnimations();
        before = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(before);
        c.translate(0, -top);
        list.draw(c); // with the page that is still on its way, when the other tab is tapped meanwhile
      } catch (Throwable ignored) {
        before = null; // no memory for it: the new page is there at once
      }
    }
    stop();
    if (before == null) {
      fill.run();
      target.onSlide(1f, 0f);
      return;
    }
    picture = before;
    direction = toRight ? 1 : -1;
    startedAt = 0;
    running = true;
    itemAnimator = list.getItemAnimator();
    list.setItemAnimator(null);
    fill.run();
    list.addItemDecoration(this);
    list.addOnChildAttachStateChangeListener(this);
    list.getViewTreeObserver().addOnPreDrawListener(this);
    list.invalidate();
  }

  void stop () {
    if (!running) return;
    running = false;
    if (list.getViewTreeObserver().isAlive()) list.getViewTreeObserver().removeOnPreDrawListener(this);
    list.removeOnChildAttachStateChangeListener(this);
    for (int i = 0; i < list.getChildCount(); i++) list.getChildAt(i).setTranslationX(0f);
    list.setItemAnimator(itemAnimator);
    itemAnimator = null;
    picture = null;
    list.removeItemDecoration(this);
  }

  @Override
  public boolean onPreDraw () {
    if (!running) return true;
    long time = AnimationUtils.currentAnimationTimeMillis();
    if (startedAt == 0) startedAt = time; // from the first frame with the new page laid out
    float t = Math.min(1f, (time - startedAt) / (float) DURATION), progress = CURVE.getInterpolation(t);
    shift = Math.round(direction * list.getWidth() * (1f - progress));
    for (int i = 0; i < list.getChildCount(); i++) {
      View child = list.getChildAt(i);
      if (!target.isFixed(child)) child.setTranslationX(shift);
    }
    target.onSlide(progress, shift);
    if (t < 1f) {
      ViewCompat.postInvalidateOnAnimation(list);
    } else {
      list.post(this::stop);
    }
    return true;
  }

  @Override
  public void onDrawOver (@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
    if (picture == null) return;
    int top = parent.getHeight() - picture.getHeight();
    c.save();
    c.clipRect(0, top, parent.getWidth(), parent.getHeight());
    c.drawBitmap(picture, shift - direction * parent.getWidth(), top, paint);
    c.restore();
  }

  @Override
  public void onChildViewAttachedToWindow (@NonNull View view) { }

  @Override
  public void onChildViewDetachedFromWindow (@NonNull View view) {
    view.setTranslationX(0f); // it may be used on another page
  }
}
