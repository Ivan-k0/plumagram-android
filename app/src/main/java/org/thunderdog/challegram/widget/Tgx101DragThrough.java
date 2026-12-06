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

  @Override
  public boolean onTouch (View v, MotionEvent e) {
    if (e.getPointerCount() > 1 && !passing) return false;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        passing = false;
        downRawX = e.getRawX();
        downRawY = e.getRawY();
        downTime = e.getDownTime();
        return false; // the button takes the press as usual
      }
      case MotionEvent.ACTION_MOVE: {
        if (!passing) {
          float dx = e.getRawX() - downRawX, dy = e.getRawY() - downRawY;
          if (dx * dx + dy * dy <= slop * slop || !target.isShown()) return false;
          passing = true;
          MotionEvent cancel = MotionEvent.obtain(e);
          cancel.setAction(MotionEvent.ACTION_CANCEL);
          v.onTouchEvent(cancel); // the press and its ripple end, no click
          cancel.recycle();
          v.cancelLongPress();
          forward(MotionEvent.ACTION_DOWN, downTime, downRawX, downRawY, e);
        }
        forward(MotionEvent.ACTION_MOVE, e.getEventTime(), e.getRawX(), e.getRawY(), e);
        return true;
      }
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL: {
        if (!passing) return false;
        passing = false;
        forward(e.getActionMasked(), e.getEventTime(), e.getRawX(), e.getRawY(), e);
        return true;
      }
    }
    return passing;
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
