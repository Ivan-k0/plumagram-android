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
package org.thunderdog.challegram.component.chat;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;

import androidx.core.view.ViewCompat;
import androidx.core.view.animation.PathInterpolatorCompat;

import org.thunderdog.challegram.tool.Screen;

/**
 * TGx101 (user 2026-12-27 «компактно, с красивой анимацией»): the rest of the selection bar's buttons, in a column. The bar
 * itself grows into it from the corner of «⋮» and goes back into it. The list is a window of its own, over the bar: the bar's
 * window keeps its place and size, so nothing jumps while the card changes its shape; the bar is only unseen meanwhile.
 */
final class Tgx101BarList {
  private static final long DURATION = 255;
  private static final Interpolator CURVE = PathInterpolatorCompat.create(.4f, 0f, .4f, 1f);
  private static final float ROWS_IN_SIGHT = 5.5f; // the half of a row says there is more

  private final View bar; // what the bar's window shows
  private final Rect from, to = new Rect(), whole = new Rect(), now = new Rect();
  private final Drawable card;
  private final Bitmap barPicture;
  private final Root root;
  private final ScrollView scroll;
  private final View back;
  private final int arrowWay;
  private final Runnable onClosed;
  private PopupWindow window;
  private float progress;

  /** @param from the bar's card on the screen; @param barCard the card itself; @param rows the column, with its width; @param under the bar is below the selected text */
  Tgx101BarList (View anchor, View bar, ViewGroup barCard, Rect from, Drawable card, LinearLayout rows, int rowsWidth, int rowHeight, View divider, View back, int moreWidth, boolean under, Runnable onClosed) {
    Context context = anchor.getContext();
    this.bar = bar;
    this.from = from;
    this.card = card;
    this.back = back;
    this.onClosed = onClosed;
    int pad = Screen.dp(5f), gap = Screen.dp(3f), line = Math.max(1, Screen.dp(1f) / 2);
    rows.measure(View.MeasureSpec.makeMeasureSpec(rowsWidth, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    int rest = pad * 2 + gap * 2 + line + rowHeight;
    int all = rows.getMeasuredHeight(), wanted = rest + (all <= rowHeight * 6.2f ? all : Math.round(rowHeight * ROWS_IN_SIGHT));

    // away from the selected text: up from the bar over it, down from the bar under it (over the keyboard as well, as the bar
    // itself); the other way only when there is no room
    Rect visible = new Rect();
    anchor.getWindowVisibleDisplayFrame(visible);
    int roomUp = from.bottom - Math.max(visible.top, Screen.getStatusBarHeight()) - Screen.dp(4f), bottom = visible.bottom;
    if (under) {
      int[] origin = new int[2];
      anchor.getRootView().getLocationOnScreen(origin);
      bottom = Math.max(bottom, origin[1] + anchor.getRootView().getHeight());
    }
    int roomDown = bottom - Screen.dp(4f) - from.top;
    boolean down = under ? roomDown >= Math.min(wanted, rest + rowHeight * 3) || roomDown > roomUp : roomUp < wanted && roomDown > roomUp;
    int height = Math.min(wanted, Math.max(down ? roomDown : roomUp, rest + rowHeight * 2));
    int width = rowsWidth + pad * 2, left = Math.max(Screen.dp(6f), from.right - width);
    to.set(left, down ? from.top : from.bottom - height, left + width, down ? from.top + height : from.bottom);
    whole.set(from);
    whole.union(to);

    root = new Root(context);
    scroll = new ScrollView(context);
    scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    scroll.setVerticalScrollBarEnabled(false);
    scroll.setVerticalFadingEdgeEnabled(true);
    scroll.setFadingEdgeLength(Screen.dp(14f));
    scroll.addView(rows, new FrameLayout.LayoutParams(rowsWidth, ViewGroup.LayoutParams.WRAP_CONTENT));
    int x = to.left - whole.left + pad, y = to.top - whole.top + pad, listHeight = height - rest;
    add(scroll, x, down ? y + rowHeight + gap * 2 + line : y, rowsWidth, listHeight);
    add(divider, x, down ? y + rowHeight + gap : y + listHeight + gap, rowsWidth, line);
    add(back, x, down ? y : y + listHeight + gap * 2 + line, rowsWidth, rowHeight);
    arrowWay = Math.max(0, from.right - pad - moreWidth - (to.left + pad)); // «←» comes from where «⋮» was

    Bitmap picture = null;
    try {
      picture = Bitmap.createBitmap(Math.max(1, from.width()), Math.max(1, from.height()), Bitmap.Config.ARGB_8888);
      Canvas c = new Canvas(picture);
      for (int i = 0; i < barCard.getChildCount(); i++) {
        View child = barCard.getChildAt(i);
        c.save();
        c.translate(child.getLeft(), child.getTop());
        child.draw(c);
        c.restore();
      }
    } catch (Throwable ignored) { } // no memory for it: the card grows without the words fading
    barPicture = picture;
  }

  private void add (View view, int x, int y, int width, int height) {
    FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(width, height, Gravity.TOP | Gravity.LEFT);
    params.leftMargin = x;
    params.topMargin = y;
    root.addView(view, params);
  }

  boolean open (View anchor) {
    apply(0f);
    window = new PopupWindow(root, whole.width(), whole.height(), false);
    window.setTouchable(true);
    window.setOutsideTouchable(false);
    window.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
    window.setClippingEnabled(false);
    window.setAnimationStyle(0);
    window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    if (Build.VERSION.SDK_INT >= 21) window.setElevation(0f);
    int[] origin = new int[2];
    anchor.getRootView().getLocationOnScreen(origin);
    try {
      window.showAtLocation(anchor, Gravity.TOP | Gravity.LEFT, whole.left - origin[0], whole.top - origin[1]);
    } catch (Throwable t) {
      window = null;
      return false;
    }
    run(1f);
    return true;
  }

  void close () {
    if (target != 0f) run(0f);
  }

  /** the bar goes away with the list open: they fade as one, the bar stays unseen */
  void fadeAway () {
    root.removeCallbacks(tick);
    root.removeCallbacks(dismiss);
    target = 0f;
    bar.setAlpha(0f);
    root.animate().alpha(0f).setDuration(100).start();
    root.postDelayed(dismiss, 200);
  }

  void dismissNow () {
    root.removeCallbacks(tick);
    root.removeCallbacks(dismiss);
    target = 0f;
    dismiss.run();
  }

  private final Runnable dismiss = () -> {
    if (window == null) return;
    try { window.dismiss(); } catch (Throwable ignored) { }
    window = null;
  };

  // by the clock, not by an animator: it lasts the same with the phone's animations sped up, as the system's own menu does

  private float start, target;
  private long startedAt;
  private int frames;

  private void run (float to) {
    root.removeCallbacks(tick);
    root.removeCallbacks(dismiss);
    start = progress;
    target = to;
    startedAt = 0;
    frames = 0;
    ViewCompat.postOnAnimation(root, tick);
  }

  private final Runnable tick = new Runnable() {
    @Override
    public void run () {
      if (window == null) return;
      long time = AnimationUtils.currentAnimationTimeMillis();
      // the first two frames are the bar as it was: the window has to be on the screen before the bar under it goes
      if (target == 1f && start == 0f && frames < 2) {
        if (root.getWidth() > 0) frames++;
        root.invalidate();
        ViewCompat.postOnAnimation(root, this);
        return;
      }
      if (startedAt == 0) startedAt = time;
      if (target == 1f) {
        bar.animate().cancel();
        bar.setAlpha(0f);
      }
      float duration = DURATION * Math.abs(target - start);
      boolean still = Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled();
      float t = still || duration <= 0f ? 1f : Math.min(1f, (time - startedAt) / duration);
      apply(start + (target - start) * CURVE.getInterpolation(t));
      if (t < 1f) {
        ViewCompat.postOnAnimation(root, this);
      } else if (target == 0f) {
        bar.setAlpha(1f);
        root.postDelayed(dismiss, 50); // the bar is drawn under the same picture first
        onClosed.run();
      }
    }
  };

  private static float part (float value, float from, float to) {
    return Math.max(0f, Math.min(1f, (value - from) / (to - from)));
  }

  private void apply (float p) {
    progress = p;
    now.set(mix(from.left, to.left, p), mix(from.top, to.top, p), mix(from.right, to.right, p), mix(from.bottom, to.bottom, p));
    now.offset(-whole.left, -whole.top);
    boolean closing = target == 0f && start > 0f;
    scroll.setAlpha(closing ? part(p, .55f, 1f) : part(p, 0f, .12f));
    back.setAlpha(part(p, .1f, .5f));
    back.setTranslationX(arrowWay * (1f - p));
    root.invalidate();
  }

  private static int mix (int a, int b, float p) {
    return Math.round(a + (b - a) * p);
  }

  private final class Root extends FrameLayout {
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);

    Root (Context context) {
      super(context);
    }

    @Override
    protected void dispatchDraw (Canvas c) {
      card.setBounds(now);
      card.draw(c);
      int edge = Math.max(1, Screen.dp(1f));
      c.save();
      c.clipRect(now.left + edge, now.top + edge, now.right - edge, now.bottom - edge);
      float words = 1f - part(progress, 0f, .3f);
      if (barPicture != null && words > 0f) {
        paint.setAlpha(Math.round(255 * words));
        c.drawBitmap(barPicture, from.left - whole.left, from.top - whole.top, paint);
      }
      if (progress > 0f) super.dispatchDraw(c);
      c.restore();
    }

    @Override
    public boolean dispatchTouchEvent (MotionEvent e) {
      if (target == 0f || progress < 1f) return true; // on its way
      if (e.getActionMasked() == MotionEvent.ACTION_DOWN && !now.contains((int) e.getX(), (int) e.getY())) {
        close();
        return true;
      }
      return super.dispatchTouchEvent(e);
    }
  }
}
