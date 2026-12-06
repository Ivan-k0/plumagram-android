/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 27/02/2017
 */
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.annotation.CheckResult;

import org.thunderdog.challegram.Log;

import me.vkryl.core.MathUtils;

public class ViewPager extends androidx.viewpager.widget.ViewPager {
  public ViewPager (Context context) {
    super(context);
    tgx101FastSettle(context);
  }

  public ViewPager (Context context, AttributeSet attrs) {
    super(context, attrs);
    tgx101FastSettle(context);
  }

  // TGx101 (user 2026-10-08 22:38 «в exteraGram свайп между папками плавнее и быстрее»): frame-by-frame the release took
  // ~550 ms here and ~370 ms there — androidx ViewPager settles slowly (up to 600 ms). The settle now takes 120–260 ms by
  // the distance left, with the same quintic ease-out
  // (user video 2026-12-06 11:41 «свайпы какие-то рывками»): the page followed the finger at ~52 px a frame and on release
  // leapt to ~121 — the quintic starts at 5× its average speed whatever the finger did. Now a released page starts at the
  // finger's own speed: the curve is 1 − (1 − t)^k with k = speed × time ÷ distance (1.5…5), same time as before;
  // a settle not started by a finger (a tab tapped) keeps the quintic
  private float tgx101SettlePower = 5f;
  // (second video 12:04): on every release one frame stood almost still (…60, 68, 60, 16, 68, 76… px) — the settle starts
  // from the finger's UP after that frame's move was drawn, so the frame moved only 6–18 px of ~40. A released settle
  // takes one frame of the way at the finger's speed at once (in the UP frame itself), then eases out as before
  private float tgx101SettleLead; // the part of the way the release frame takes at once, at the finger's speed
  private final android.view.animation.Interpolator tgx101Settle = t ->
    tgx101SettleLead + (1f - tgx101SettleLead) * (1f - (float) Math.pow(1f - t, tgx101SettlePower));
  private android.view.VelocityTracker tgx101Velocity;
  private float tgx101ReleaseSpeed; // px per ms, sideways, at the last finger release
  private long tgx101ReleaseAt;

  private float tgx101RefreshRate () {
    android.view.Display display = android.os.Build.VERSION.SDK_INT >= 17 ? getDisplay() : null;
    float rate = display != null ? display.getRefreshRate() : 60f;
    return rate >= 30f ? rate : 60f;
  }

  @Override
  public boolean dispatchTouchEvent (MotionEvent ev) {
    int action = ev.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      if (tgx101Velocity == null) tgx101Velocity = android.view.VelocityTracker.obtain();
      else tgx101Velocity.clear();
    }
    if (tgx101Velocity != null) {
      tgx101Velocity.addMovement(ev);
      if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
        tgx101Velocity.computeCurrentVelocity(1);
        tgx101ReleaseSpeed = Math.abs(tgx101Velocity.getXVelocity());
        tgx101ReleaseAt = android.os.SystemClock.uptimeMillis();
      }
    }
    return super.dispatchTouchEvent(ev);
  }

  private static java.lang.reflect.Method tgx101CompleteScroll;

  /** TGx101 (user 2026-11-28 18:47, journal 2026-11-29 08:43): a page still settling takes any new touch as its own drag;
   *  a swipe meant for the side menu puts it in its place at once (androidx keeps completeScroll private) */
  public void tgx101FinishSettling () {
    try {
      if (tgx101CompleteScroll == null) {
        tgx101CompleteScroll = androidx.viewpager.widget.ViewPager.class.getDeclaredMethod("completeScroll", boolean.class);
        tgx101CompleteScroll.setAccessible(true);
      }
      tgx101CompleteScroll.invoke(this, true);
    } catch (Throwable t) {
      setCurrentItem(getCurrentItem(), false);
    }
  }

  private void tgx101FastSettle (Context context) {
    try {
      java.lang.reflect.Field field = androidx.viewpager.widget.ViewPager.class.getDeclaredField("mScroller");
      field.setAccessible(true);
      field.set(this, new android.widget.Scroller(context, tgx101Settle) {
        @Override
        public void startScroll (int startX, int startY, int dx, int dy, int duration) {
          int width = Math.max(1, getWidth());
          // (recorded 2026-10-22 at 120 Hz, the same swipe released at half the width): exteraGram settles in ~230 ms
          // (the rest halving every ~70 ms), here in ~110 ms — a hard stop the user feels («даже лёгкие свайпы по чатам
          // мягче»). The same quintic over ~400 ms for half the width matches it; a quick fling keeps its shorter time
          // (recorded 2026-11-27 at 76 Hz, folder swipes back and forth «у эталона переключения быстрее»): after release the
          // reference settles ~0.9 of the width in a ~400 ms quintic (starts ~100 px/frame, halves every ~65 ms); here the
          // same distance took ~540 ms (starts ~66). So the long settles are capped at the half-width 400 ms
          int fast = Math.round(220 + 360 * Math.min(.5f, Math.abs(dx) / (float) width));
          int time = Math.min(duration, fast);
          boolean released = android.os.SystemClock.uptimeMillis() - tgx101ReleaseAt < 60 && tgx101ReleaseSpeed > 0f && dx != 0;
          // (user video 2026-12-06 12:49, the reference and us side by side, «сам свайп медленный»): after release the
          // reference throws the page — ~1150 px in ~130 ms of visible motion, starting at 160–215 px a frame (4× the
          // finger) and falling ~13% a frame, a quintic of ~240 ms. Ours eased out from the finger's speed in 400 ms
          tgx101SettleLead = 0f;
          tgx101SettlePower = 5f;
          if (released) {
            time = Math.min(duration, Math.round(140 + 120 * Math.min(1f, Math.abs(dx) / (float) width)));
            org.thunderdog.challegram.Tgx101Diag.mark("pager: settle " + dx + " px in " + time + " ms (finger " + Math.round(tgx101ReleaseSpeed * 8.33f) + " px/frame)");
          }
          super.startScroll(startX, startY, dx, dy, time);
        }
      });
    } catch (Throwable t) {
      Log.w(t);
    }
  }

  private boolean oneShot;
  private java.lang.reflect.Field mFirstLayoutField;

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    if (oneShot) {
      try {
        if (mFirstLayoutField == null) {
          mFirstLayoutField = androidx.viewpager.widget.ViewPager.class.getDeclaredField("mFirstLayout");
          mFirstLayoutField.setAccessible(true);
        }
        mFirstLayoutField.set(this, false);
      } catch (Throwable t) {
        Log.w(t);
      }
    } else {
      oneShot = true;
    }
  }

  // TGx101 (user 2026-10-11): no page flips from a pinch — once a second finger is down the gesture never pages (an
  // already started drag snaps back). «Strict» pagers (the profile's Media / Files / … tabs, where flips by mistake were
  // frequent) also need a clearly sideways move: two touch slops and twice the vertical distance; a gesture that went
  // vertical first stays a scroll.
  private boolean tgx101MultiTouch, tgx101Vertical, tgx101Strict;
  private float tgx101DownX, tgx101DownY;

  public void setStrictPaging (boolean strict) {
    this.tgx101Strict = strict;
  }

  @Override
  public boolean onInterceptTouchEvent (MotionEvent ev) {
    switch (ev.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        tgx101MultiTouch = tgx101Vertical = false;
        tgx101DownX = ev.getX();
        tgx101DownY = ev.getY();
        break;
      case MotionEvent.ACTION_POINTER_DOWN:
        tgx101MultiTouch = true;
        break;
      case MotionEvent.ACTION_MOVE:
        if (tgx101Strict && !tgx101MultiTouch) {
          float dx = Math.abs(ev.getX() - tgx101DownX), dy = Math.abs(ev.getY() - tgx101DownY);
          int slop = android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop();
          if (tgx101Vertical) {
            return false;
          }
          if (dy > slop && dy * 2f > dx) {
            tgx101Vertical = true;
            return false;
          }
          if (dx < slop * 2 || dx < dy * 2f) {
            return false;
          }
        }
        break;
    }
    if (tgx101MultiTouch) {
      return false;
    }
    try {
      return pagingEnabled && super.onInterceptTouchEvent(ev);
    } catch (Throwable ignored) {
      return false;
    }
  }

  private boolean pagingEnabled = true;

  public void setPagingEnabled (boolean isEnabled) {
    this.pagingEnabled = isEnabled;
  }

  public boolean isPagingEnabled () {
    return pagingEnabled;
  }

  @Override
  public boolean onTouchEvent (MotionEvent ev) {
    int action = ev.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      tgx101MultiTouch = false;
    } else if (action == MotionEvent.ACTION_POINTER_DOWN && !tgx101MultiTouch) {
      tgx101MultiTouch = true;
      // a second finger during a page drag: the page goes back where it was
      MotionEvent cancel = MotionEvent.obtain(ev);
      cancel.setAction(MotionEvent.ACTION_CANCEL);
      try {
        super.onTouchEvent(cancel);
      } catch (Throwable ignored) { }
      cancel.recycle();
      return true;
    }
    if (tgx101MultiTouch) {
      return true; // the rest of this gesture is swallowed
    }
    if (!pagingEnabled) return false;
    boolean handled = super.onTouchEvent(ev);
    if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
      // (third video 12:21): the frame the finger left in still drew no move — androidx starts the settle and asks for the
      // next frame only, so the page stood a frame (…48, 36, 20, 56, 56…). Its first step is taken in this very frame
      computeScroll();
    }
    return handled;
  }

  @CheckResult
  public static float clampPositionOffset (float positionOffset) {
    if (Float.isNaN(positionOffset)) return 0f;
    return MathUtils.clamp(positionOffset);
  }
}
