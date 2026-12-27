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
 * File created on 25/08/2017
 */
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.MotionEvent;

import org.thunderdog.challegram.component.preview.FlingDetector;
import org.thunderdog.challegram.navigation.Tgx101NavShade;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;

public class BaseRootLayout extends RootFrameLayout implements FlingDetector.Callback {
  private final FlingDetector detector;

  public BaseRootLayout (Context context) {
    super(context);
    detector = new FlingDetector(context, this);
  }

  // TGx101 (user 2026-12-26 «искать подобные вещи скрытые»): with a photo or a video open the whole chat below was drawn
  // under its black — on every frame of turning the pages, and twice a second for the field's cursor with nothing moving.
  // Looked at before each frame, so the screen is back in the very frame in which the viewer moves, pales or goes
  private boolean tgx101Covered;
  private final android.view.ViewTreeObserver.OnPreDrawListener tgx101CoverWatch = () -> {
    boolean covered = false;
    for (int i = getChildCount() - 1; i >= 0 && !covered; i--) {
      android.view.View child = getChildAt(i);
      covered = child instanceof PopupLayout && ((PopupLayout) child).tgx101CoversAll(getWidth(), getHeight());
    }
    if (tgx101Covered != covered) {
      tgx101Covered = covered;
      invalidate();
    }
    return true;
  };

  private static boolean tgx101IsScreen (android.view.View view) {
    return view.getId() == org.thunderdog.challegram.R.id.app_container;
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    getViewTreeObserver().addOnPreDrawListener(tgx101CoverWatch);
  }

  @Override
  protected void onDetachedFromWindow () {
    getViewTreeObserver().removeOnPreDrawListener(tgx101CoverWatch);
    super.onDetachedFromWindow();
  }

  @Override
  protected boolean drawChild (Canvas c, android.view.View child, long drawingTime) {
    if (tgx101Covered && tgx101IsScreen(child)) return false;
    return super.drawChild(c, child, drawingTime);
  }

  @Override
  @androidx.annotation.RequiresApi(26)
  public void onDescendantInvalidated (@androidx.annotation.NonNull android.view.View child, @androidx.annotation.NonNull android.view.View target) {
    if (tgx101Covered && tgx101IsScreen(child)) return; // no frame for what isn't seen; all of it is drawn anew once uncovered
    super.onDescendantInvalidated(child, target);
  }

  // TGx101 (2026-12-23): from Android 15 on the system doesn't take the app's colour for the buttons' bar any more, so the bar
  // itself is always clear and its colour is drawn here, over all screens, the same way on every version
  private int tgx101BarColor;

  public void tgx101SetBarColor (int color) {
    if (this.tgx101BarColor != color) {
      this.tgx101BarColor = color;
      invalidate();
    }
  }

  @Override
  protected void dispatchDraw (Canvas c) {
    super.dispatchDraw(c);
    int height = Color.alpha(tgx101BarColor) == 0 ? 0 : Tgx101NavShade.buttonsHeight(UI.getContext(getContext()));
    if (height > 0) c.drawRect(0, getHeight() - height, getWidth(), getHeight(), Paints.fillingPaint(tgx101BarColor));
  }

  @Override
  public boolean onInterceptTouchEvent (MotionEvent ev) {
    lastTouchX = ev.getX();
    lastTouchY = ev.getY();
    if (mode == MODE_LISTENING) {
      if (ev.getPointerCount() > 1) {
        mode = MODE_NONE;
      } else {
        switch (ev.getAction()) {
          case MotionEvent.ACTION_MOVE: {
            float diffY = touchStartY - lastTouchY;
            float absDiffY = Math.abs(diffY);
            float threshold = Screen.getTouchSlopBig() * 2;
            if ((diffY > 0 == dragDirectionDownUp) && absDiffY >= threshold && Math.abs(lastTouchX - touchStartX) < absDiffY) {
              if (UI.getContext(getContext()).startCameraDrag(pendingCameraOptions, dragDirectionDownUp)) {
                mode = MODE_DRAGGING;
                touchStartX = lastTouchX;
                touchStartY = lastTouchY;
                detector.onTouchEvent(MotionEvent.obtain(ev.getDownTime(), ev.getEventTime(), MotionEvent.ACTION_DOWN, ev.getX(), ev.getY(), ev.getMetaState()));
                return true;
              }
              mode = MODE_NONE;
            }
            break;
          }
          case MotionEvent.ACTION_UP:
          case MotionEvent.ACTION_CANCEL:
            mode = MODE_NONE;
            break;
        }
      }
    }
    return mode == MODE_DRAGGING || super.onInterceptTouchEvent(ev);
  }

  @Override
  public boolean onFling (float velocityX, float velocityY) {
    if (mode == MODE_DRAGGING) {
      if (Math.abs(velocityY) >= Screen.dp(10f)) {
        UI.getContext(getContext()).dropCameraDrag(velocityY < 0, true);
        mode = MODE_NONE;
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (mode != MODE_DRAGGING) {
      return super.onTouchEvent(e);
    }
    detector.onTouchEvent(e);
    if (mode != MODE_DRAGGING) {
      return true;
    }
    switch (e.getAction()) {
      case MotionEvent.ACTION_MOVE: {
        float touchY = e.getY();
        float factor = Math.max(0f, Math.min(1f, (dragDirectionDownUp ? touchStartY - touchY : touchY - touchStartY) / (float) getMeasuredHeight()));
        UI.getContext(getContext()).setCameraDragFactor(dragDirectionDownUp ? factor : 1f - factor);
        break;
      }
      case MotionEvent.ACTION_UP: {
        UI.getContext(getContext()).dropCameraDrag();
        mode = MODE_NONE;
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        UI.getContext(getContext()).dropCameraDrag(false, false);
        mode = MODE_NONE;
        break;
      }
    }
    return true;
  }

  private static final int MODE_NONE = 0;
  private static final int MODE_LISTENING = 1;
  private static final int MODE_DRAGGING = 2;

  private int mode;
  private ViewController.CameraOpenOptions pendingCameraOptions;
  private float lastTouchX, lastTouchY;
  private float touchStartX, touchStartY;
  private boolean dragDirectionDownUp; // true if finger movement is bottom -> top

  public void prepareVerticalDrag (ViewController.CameraOpenOptions options, boolean isOpen) {
    if (mode == MODE_NONE) {
      this.mode = MODE_LISTENING;
      if (isOpen) {
        this.pendingCameraOptions = options;
      }
      this.dragDirectionDownUp = isOpen;
      this.touchStartX = lastTouchX;
      this.touchStartY = lastTouchY;
    }
  }
}
