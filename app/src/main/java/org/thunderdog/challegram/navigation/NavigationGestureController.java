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
 * File created on 23/04/2015 at 17:48
 */
package org.thunderdog.challegram.navigation;

import android.content.Context;
import android.graphics.Rect;
import android.os.Build;
import android.view.GestureDetector;
import android.view.MotionEvent;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Size;
import org.thunderdog.challegram.widget.RootFrameLayout;

public class NavigationGestureController implements GestureDetector.OnGestureListener {
  private GestureDetector gestureDetector;
  private NavigationController navigation;
  private @Nullable DrawerController drawer;

  private boolean isScrolling;

  private float startX, startY;
  private boolean tgx101Reverse; // (user 2026-10-17) the swipe «back» made the other way: right to left
  private int lastScrollX, lastScrollY;

  private boolean listenSlidingBack, slidingVertical, slidingBack, slidingDrawer;
  private boolean /*blocked,*/ abortUp;
  //private boolean listenMenuSlide;

  private void clear (boolean releaseInput) {
    startX = 0.0f;
    startY = 0.0f;
    listenSlidingBack = false;
    slidingVertical = false;
    // blocked = false;
    if (slidingBack) {
      org.thunderdog.challegram.Tgx101ScrollWatch.gestureEnd(450); // the landing animation included
    }
    slidingBack = false;
    slidingDrawer = false;
    lastScrollX = -1;
    lastScrollY = -1;
    tgx101Reverse = false;

    if (releaseInput && !navigation.isAnimating()) {
      setInputBlocked(false);
    }
  }

  private boolean inputBlocked;

  private void setInputBlocked (boolean isBlocked) {
    if (this.inputBlocked != isBlocked) {
      this.inputBlocked = isBlocked;
      ((BaseActivity) navigation.getContext()).setIsKeyboardBlocked(isBlocked);
      // UI.getContext(navigation.getContext()).setOrientationLockFlagEnabled(BaseActivity.ORIENTATION_FLAG_TOUCHING_NAVIGATION, isBlocked);
    }
  }

  public NavigationGestureController (Context context, NavigationController navigation, DrawerController drawer) {
    this.gestureDetector = new GestureDetector(context, this);
    this.navigation = navigation;
    this.drawer = drawer;
    clear(false);
  }

  public void onScrollStateChanged (int state) {
    /*boolean isScrolling = state == AbsListView.OnScrollListener.SCROLL_STATE_TOUCH_SCROLL;
    if (this.isScrolling != isScrolling) {
      // this.isScrolling = isScrolling;
    }*/
  }

  public boolean onTouchEvent (MotionEvent event) {
    switch (event.getAction()) {
      case MotionEvent.ACTION_UP: {
        gestureDetector.onTouchEvent(event);
        return onUp(event);
      }
      case MotionEvent.ACTION_MOVE: {
        gestureDetector.onTouchEvent(event);
        return onDrag(event);
      }
      case MotionEvent.ACTION_DOWN: {
        gestureDetector.onTouchEvent(event);
        return true;
      }
      case MotionEvent.ACTION_CANCEL: {
        gestureDetector.onTouchEvent(event);
        return onTouchCancel();
      }
      default: {
        return gestureDetector.onTouchEvent(event);
      }
    }
  }

  private boolean tgx101RejectLogged, tgx101DragLogged;

  private boolean onTouchCancel () {
    if (slidingBack) {
      navigation.closePreview(0f);
    } else if (slidingDrawer && drawer != null) {
      drawer.drop();
    }
    clear(true);
    return false;
  }

  public boolean onDown (MotionEvent event) {
    tgx101RejectLogged = false;
    if (navigation.isDestroyed() || navigation.isAnimating())
      return false;

    startX = event.getX(0);
    startY = event.getY(0);

    if (startY <= 0f) //HeaderView.getSize()
      return false;

    ViewController<?> c = navigation.getCurrentStackItem();

    if (c == null || c.isIntercepted())
      return false;

    listenSlidingBack = ((drawer != null && drawer.isVisible()) || (!isScrolling && canSlideBack(c, startX, startY)));
    tgx101DownInSelect = c.inSelectMode();
    tgx101DragLogged = false;
    if (listenSlidingBack && org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      org.thunderdog.challegram.Tgx101Diag.mark("back swipe: listening at " + Math.round(startX / Screen.dp(1f)) + "," + Math.round(startY / Screen.dp(1f)) + "dp");
    }
    if (!listenSlidingBack && org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      org.thunderdog.challegram.Tgx101Diag.mark("back swipe: not listening at " + Math.round(startX / Screen.dp(1f)) + "," + Math.round(startY / Screen.dp(1f)) + "dp (scrolling " + isScrolling + ") — " + tgx101WhyNot(c, startX, startY));
    }
    slidingVertical = listenSlidingBack && c.usePopupMode();

    return listenSlidingBack;
  }

  // TGx101 (user 2026-11-17 «когда сообщение выделено — свайп назад работает в обычном режиме»): in a chat with messages
  // selected the back swipe goes back as usual (the selection goes with the chat); elsewhere select mode still holds it
  private static boolean tgx101SelectBlocks (ViewController<?> c) {
    return c.inSelectMode() && !(c instanceof org.thunderdog.challegram.ui.MessagesController);
  }

  private boolean tgx101DownInSelect;

  private boolean canSlideBack () {
    int stackSize = navigation.getStackSize();
    ViewController<?> c = navigation.getCurrentStackItem();
    return navigation.swipeNavigationEnabled() && stackSize > 0 && c != null && c.swipeNavigationEnabled() && (!c.forceFadeMode() || c.tgx101SlideBackInFadeMode()) && !tgx101SelectBlocks(c) && !c.inCustomMode() && !(stackSize == 1 && c.inSearchMode());
  }

  /** TGx101 (user 2026-11-09 18:36: the back swipe never started in a channel, every touch «not listening»): which rule said no */
  private String tgx101WhyNot (ViewController<?> c, float x, float y) {
    if (!navigation.swipeNavigationEnabled()) return "navigation swipes off";
    if (navigation.getStackSize() <= 0) return "empty stack";
    if (!c.swipeNavigationEnabled()) return c.getClass().getSimpleName() + " swipes off";
    if (c.forceFadeMode() && !c.tgx101SlideBackInFadeMode()) return "fade mode";
    if (tgx101SelectBlocks(c)) return "select mode";
    if (c.inCustomMode()) return "custom mode";
    if (navigation.getStackSize() == 1 && c.inSearchMode()) return "search on the root";
    if (!c.canSlideBackFrom(navigation, x, y)) {
      String why = c instanceof org.thunderdog.challegram.ui.MessagesController ? ((org.thunderdog.challegram.ui.MessagesController) c).tgx101WhyNoSlideBack(navigation, x, y) : null;
      return "the screen refuses here" + (why != null ? ": " + why : "");
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      RootFrameLayout root = UI.getContext(navigation.getContext()).getRootView();
      Rect g = root.getSystemGesturesInsets();
      if (x < g.left || x > root.getMeasuredWidth() - g.right) return "the system's gesture edge (" + g.left + "/" + g.right + " px)";
    }
    return "drawer / scrolling";
  }

  private boolean canSlideBack (ViewController<?> c, float x, float y) {
    int stackSize = navigation.getStackSize();
    if (navigation.swipeNavigationEnabled() && stackSize > 0 && c != null){
      if (c.swipeNavigationEnabled() && (!c.forceFadeMode() || c.tgx101SlideBackInFadeMode()) && !tgx101SelectBlocks(c) && !c.inCustomMode() && !(stackSize == 1 && c.inSearchMode()) && c.canSlideBackFrom(navigation, x, y)) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          RootFrameLayout rootFrameLayout = UI.getContext(navigation.getContext()).getRootView();
          Rect gestureInsets = rootFrameLayout.getSystemGesturesInsets();
          if (x < gestureInsets.left || x > rootFrameLayout.getMeasuredWidth() - gestureInsets.right) {
            return false;
          }
        }
        return true;
      }
    }
    return false;
  }

  public void onCancel () {
    abortUp = false;
    if (slidingBack) {
      navigation.forceClosePreview();
      navigation.setIsAnimating(false);
    } else if (slidingDrawer && drawer != null) {
      drawer.forceDrop();
    }
    clear(true);
  }

  public boolean onUp (MotionEvent event) {
    if (abortUp) {
      clear(true);
      return abortUp = false;
    }

    if (listenSlidingBack && drawer != null && drawer.isVisible()) {
      boolean ok;
      if (Lang.rtl()) {
        ok = event.getX() < navigation.getValue().getMeasuredWidth() - drawer.getWidth() + drawer.getShadowWidth();
      } else {
        ok = event.getX() >= drawer.getWidth();
      }
      if (ok) {
        drawer.close(0f, null);
      }
    } else if (slidingBack) {
      boolean close;

      if (slidingVertical) {
        ViewController<?> current = navigation.getCurrentStackItem();
        close = lastScrollY < (float) navigation.getValue().getMeasuredHeight() * (current != null ? current.tgx101PopupDropFactor() : Size.NAVIGATION_DROP_FACTOR);
      } else {
        close = (tgx101Reverse ? -lastScrollX : lastScrollX) < (float) navigation.getValue().getMeasuredWidth() * Size.NAVIGATION_DROP_FACTOR;
      }

      if (close) {
        navigation.closePreview(0f);
      } else {
        navigation.applyPreview(0f);
      }
    } else if (drawer != null && slidingDrawer) {
      drawer.drop();
    }

    clear(true);

    return false;
  }

  public boolean onFling (MotionEvent event, MotionEvent event2, float velocityX, float velocityY) {
    float velocity = slidingVertical ? velocityY : velocityX;
    float abs = Math.abs(velocity);

    // TGx101: popup screens (the call screen) closed on the lightest downward flick; ask for a firmer one
    ViewController<?> tgx101Current = navigation.getCurrentStackItem();
    boolean firmEnough = !slidingVertical || tgx101Current == null || (abs > Screen.dp(tgx101Current.tgx101PopupCloseFlingDp()) && lastScrollY >= Screen.dp(tgx101Current.tgx101PopupCloseDistanceDp()));

    if (abs > Screen.dp(250, 1f) && firmEnough) {
      abortUp = true;

      if (slidingBack) {
        boolean rtlSwipe = Lang.rtl() || tgx101Reverse;
        if ((velocity < 0 && (!rtlSwipe || slidingVertical)) || (velocity >= 0 && rtlSwipe && !slidingVertical)) {
          navigation.closePreview(abs);
        } else {
          navigation.applyPreview(abs);
        }
      } else if (slidingDrawer && drawer != null) {
        if ((velocityX < 0 && !Lang.rtl()) || (velocityX >= 0 && Lang.rtl())) {
          drawer.close(abs, null);
        } else {
          drawer.open(abs);
        }
      }

      clear(false);
    } else {
      abortUp = false;
    }

    return abortUp;
  }

  public boolean onScroll (MotionEvent event, MotionEvent event2, float velocityX, float velocityY) {
    return slidingBack || slidingDrawer;
  }

  public boolean onDrag (MotionEvent event) {
    lastScrollX = (int) Math.floor(event.getX(0) - startX);
    lastScrollY = slidingVertical ? (int) Math.floor(Math.max(0f, event.getY(0) - startY)) : 0;

    if (slidingBack) {
      navigation.translatePreview(slidingVertical ? lastScrollY : lastScrollX);
      return slidingBack;
    } else if (slidingDrawer && drawer != null) {
      if (drawer.isVisible()) {
        lastScrollX = (int) (event.getX(0) - startX);
      }
      drawer.translate(lastScrollX);
      return false;
    }

    if (listenSlidingBack) {
      float diffX = event.getX(0) - startX;
      float diffY = event.getY(0) - startY;
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && !tgx101DragLogged && (Math.abs(diffX) >= Screen.dp(4f) || Math.abs(diffY) >= Screen.dp(4f))) {
        tgx101DragLogged = true;
        org.thunderdog.challegram.Tgx101Diag.mark("back swipe: first move " + Math.round(diffX / Screen.dp(1f)) + "," + Math.round(diffY / Screen.dp(1f)) + "dp");
      }

      if (drawer != null && drawer.isVisible() && (Math.abs(diffX) >= Screen.getTouchSlop() /*|| Math.abs(diffY) > Size.TOUCH_SLOP_Y*/)) {
        startX += diffX;

        if (!canSlideBack()) {
          listenSlidingBack = false;
          return false;
        } listenSlidingBack = false;

        if (!drawer.prepare()) {
          listenSlidingBack = false;
          return false;
        }

        slidingDrawer = true;
      } else {
        boolean approve;

        if (slidingVertical) {
          ViewController<?> popup = navigation.getCurrentStackItem();
          float start = popup != null ? Screen.dp(popup.tgx101PopupStartDp()) : 0f;
          approve = diffY >= Math.max(Screen.getTouchSlopBig(), start) && Math.abs(diffX) <= Math.max(Screen.getTouchSlopY(), start * .6f);
        } else if (Lang.rtl()) {
          approve = diffX <= -Screen.getTouchSlopBig() && Math.abs(diffY) <= Screen.getTouchSlopY();
        } else {
          approve = diffX >= Screen.getTouchSlopBig() && Math.abs(diffY) <= Screen.getTouchSlopY();
          if (!approve && diffX >= Screen.getTouchSlopBig() && Math.abs(diffY) <= diffX * .7f) {
            // TGx101 (4PDA 2026-10-31, black box: «почти не перелистнуть назад с веток» — swipes of 127,33 / 59,-50 dp were
            // dropped for going 15 dp off the line): on screens that ask for it, a swipe to the right at an angle counts
            ViewController<?> current = navigation.getCurrentStackItem();
            approve = current != null && current.tgx101LenientBackSwipe();
          }
          if (approve && navigation.getCurrentStackItem() != null && !navigation.getCurrentStackItem().tgx101SlideBackForward()) {
            approve = false; // (user 2026-10-17) this screen is left only right to left
          }
          if (!approve && diffX <= -Screen.getTouchSlopBig() && Math.abs(diffY) <= Screen.getTouchSlopY()) {
            // TGx101 (user 2026-10-17): a screen that is left both ways — the screen below comes in from the right
            ViewController<?> current = navigation.getCurrentStackItem();
            if (current != null && current.tgx101SlideBackBothWays() && current.tgx101CanSlideBackReverseFrom(navigation, startX, startY)) {
              approve = true;
              tgx101Reverse = true;
            }
          }
        }

        if (!approve) {
          if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && !tgx101RejectLogged && Math.abs(diffX) >= Screen.getTouchSlopBig()) {
            tgx101RejectLogged = true;
            org.thunderdog.challegram.Tgx101Diag.mark("back swipe: not taken, moved " + Math.round(diffX / Screen.dp(1f)) + "," + Math.round(diffY / Screen.dp(1f)) + "dp (slop " + Math.round(Screen.getTouchSlopBig() / Screen.dp(1f)) + " / y " + Math.round(Screen.getTouchSlopY() / Screen.dp(1f)) + ")");
          }
          return false;
        }

        if (!canSlideBack()) {
          listenSlidingBack = false;
          return false;
        }
        ViewController<?> tgx101Top = navigation.getCurrentStackItem();
        if (tgx101Top != null && tgx101Top.inSelectMode()) {
          if (!tgx101DownInSelect) {
            // (user 2026-11-17 «во время выделения долгим удержанием свайпы влево-вправо не должны снимать выделение»):
            // this finger's long press has just started selecting — its move is no back swipe
            org.thunderdog.challegram.Tgx101Diag.mark("back swipe: not taken — the long press under this finger just started selecting");
            listenSlidingBack = false;
            return false;
          }
          org.thunderdog.challegram.Tgx101Diag.mark("back swipe: from select mode — the selection closes, the chat goes back");
          navigation.getHeaderView().closeSelectMode(true, false);
        }

        startX += diffX;
        startY += diffY;

        listenSlidingBack = false;
        slidingBack = navigation.getStackSize() > 1;

        setInputBlocked(true);

        if (slidingBack) {
          org.thunderdog.challegram.Tgx101ScrollWatch.gestureStart("back swipe"); // diagnostics builds: the frames from the screen's first move to its landing
          org.thunderdog.challegram.Tgx101FrameTrace.start(UI.getContext(navigation.getContext()), "back-swipe"); // (user 2026-11-03) the black box for the app's own swipe too
          if (!(tgx101Reverse ? navigation.tgx101OpenPreviewReverse(event.getY()) : navigation.openPreview(event.getY()))) {
            slidingBack = false;
            listenSlidingBack = false;
            return false;
          }
        } else {
          ViewController<?> top = navigation.getCurrentStackItem();
          if (drawer == null || (top != null && !top.tgx101DrawerBySwipe()) || !drawer.prepare()) {
            listenSlidingBack = false;
            return false;
          }
          slidingDrawer = true;
        }

        onDrag(event);

        return true;
      }
    }

    return false;
  }

  public boolean isDispatching () {
    return slidingBack || slidingDrawer;
  }

  public boolean onSingleTapUp (MotionEvent event) {
    return false;
  }

  public void onShowPress (MotionEvent event) { }
  public void onLongPress (MotionEvent event) { }

}
