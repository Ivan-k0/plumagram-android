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
package org.thunderdog.challegram.widget;

import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/**
 * TGx101 (user video 2026-12-06 14:15 «во время поиска и свайпа палец попадает на стрелки и свайп прекращается»): a round
 * button floating over the chat (search ∧ ∨, down arrow, @, reactions) took a scroll that started on it and the list
 * stopped. Now, once the finger moves past the touch slop, the button lets go of its press and the gesture goes on in the
 * list under it — from where the finger first touched, so the list moves with it and a fling keeps its speed.
 */
public final class Tgx101DragThrough implements View.OnTouchListener {
  private final View target;
  private final int slop;
  private float downRawX, downRawY;
  private long downTime;
  private boolean passing;
  /** the press reached the button (its highlight is on) */
  private boolean pressed;
  private MotionEvent heldDown;
  private View heldView;
  // (user 2026-12-06 21:41, screenshot «эти стрелки при свайпе не должны быть активны, сейчас подсвечиваются»): the button
  // lit up the moment the finger landed, before it was clear the finger would swipe. Like a list in Android, the press
  // reaches the button only after the tap timeout (~100 ms) without a move — a swipe never lights it
  private final Runnable pressLater = () -> deliverDown();

  private Tgx101DragThrough (View button, View target) {
    this.target = target;
    this.slop = ViewConfiguration.get(button.getContext()).getScaledTouchSlop();
  }

  @SuppressLint("ClickableViewAccessibility")
  public static void install (View button, View target) {
    if (button != null && target != null) {
      button.setOnTouchListener(new Tgx101DragThrough(button, target));
    }
  }

  private void deliverDown () {
    if (heldDown == null || heldView == null) return;
    heldView.removeCallbacks(pressLater);
    pressed = true;
    heldView.onTouchEvent(heldDown);
    heldDown.recycle();
    heldDown = null;
  }

  private void dropHeld () {
    if (heldView != null) heldView.removeCallbacks(pressLater);
    if (heldDown != null) {
      heldDown.recycle();
      heldDown = null;
    }
  }

  @Override
  public boolean onTouch (View v, MotionEvent e) {
    if (e.getPointerCount() > 1 && !passing) {
      if (!pressed) deliverDown();
      return false;
    }
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        // a hidden or disabled button lets the touch through to what is under it, as CircleButton itself does
        if (!v.isEnabled() || v.getAlpha() == 0f || !v.isShown() || (v.getParent() instanceof View && ((View) v.getParent()).getAlpha() == 0f)) {
          passing = false;
          pressed = false;
          dropHeld();
          return false;
        }
        passing = false;
        pressed = false;
        dropHeld();
        downRawX = e.getRawX();
        downRawY = e.getRawY();
        downTime = e.getDownTime();
        heldView = v;
        heldDown = MotionEvent.obtain(e);
        v.postDelayed(pressLater, ViewConfiguration.getTapTimeout());
        return true; // the button gets the press a moment later, if the finger stays
      }
      case MotionEvent.ACTION_MOVE: {
        if (!passing) {
          float dx = e.getRawX() - downRawX, dy = e.getRawY() - downRawY;
          if (dx * dx + dy * dy <= slop * slop || !target.isShown()) {
            if (pressed) v.onTouchEvent(e);
            return true;
          }
          passing = true;
          dropHeld();
          if (pressed) {
            pressed = false;
            MotionEvent cancel = MotionEvent.obtain(e);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            v.onTouchEvent(cancel); // the press and its ripple end, no click
            cancel.recycle();
            v.cancelLongPress();
          }
          forward(MotionEvent.ACTION_DOWN, downTime, downRawX, downRawY, e);
        }
        forward(MotionEvent.ACTION_MOVE, e.getEventTime(), e.getRawX(), e.getRawY(), e);
        return true;
      }
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL: {
        if (passing) {
          passing = false;
          forward(e.getActionMasked(), e.getEventTime(), e.getRawX(), e.getRawY(), e);
          return true;
        }
        if (!pressed) {
          if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            dropHeld();
            return true;
          }
          deliverDown(); // a quick tap: the press and the click come now
        }
        pressed = false;
        v.onTouchEvent(e);
        return true;
      }
    }
    if (pressed) v.onTouchEvent(e);
    return true;
  }

  private final int[] location = new int[2];

  private void forward (int action, long time, float rawX, float rawY, MotionEvent source) {
    target.getLocationOnScreen(location);
    MotionEvent event = MotionEvent.obtain(downTime, time, action, rawX - location[0], rawY - location[1], source.getMetaState());
    event.setSource(source.getSource());
    target.dispatchTouchEvent(event);
    event.recycle();
  }
}
