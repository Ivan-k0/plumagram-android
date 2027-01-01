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
 * File created on 06/12/2016
 */
package org.thunderdog.challegram.widget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.os.Build;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.PopupWindow;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.config.Device;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.navigation.ActivityResultHandler;
import org.thunderdog.challegram.navigation.BackListener;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.MenuMoreWrap;
import org.thunderdog.challegram.navigation.MenuMoreWrapAbstract;
import org.thunderdog.challegram.navigation.OptionsLayout;
import org.thunderdog.challegram.navigation.RootDrawable;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Size;
import org.thunderdog.challegram.util.SensitiveContentContainer;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.lambda.Destroyable;

public class PopupLayout extends RootFrameLayout implements FactorAnimator.Target, BaseActivity.ActivityListener, Keyboard.OnStateChangeListener, ActivityResultHandler, Destroyable {
  public interface TouchSectionProvider {
    boolean shouldTouchOutside (float x, float y);
  }

  private @Nullable PopupWindow window;
  private @Nullable View windowAnchorView;
  private @Nullable BaseActivity.ActivityListener activityListener;
  private @Nullable TouchSectionProvider touchSectionProvider;
  private @Nullable Keyboard.OnStateChangeListener keyboardListener;

  private boolean overlayStatusBar;

  public interface DismissListener {
    void onPopupDismiss (PopupLayout popup);
    default void onPopupDismissPrepare (PopupLayout popup) { }
  }

  public interface ShowListener {
    void onPopupCompletelyShown (PopupLayout popup);
  }

  private @Nullable DismissListener dismissListener;
  private @Nullable ShowListener showListener;
  private @Nullable BackListener backListener;

  public PopupLayout (Context context) {
    super(context);
    setKeyboardListener(this);
    setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    backgroundView = new BackgroundView(context);
    backgroundView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    addView(backgroundView);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      // Also while no view of a window of its own has the focus, which keys go to
      addOnUnhandledKeyEventListener((view, event) ->
        UI.getContext(getContext()).silenceRingingByVolumeKey(event)
      );
    }
  }

  public void setOverlayStatusBar (boolean overlayStatusBar) {
    this.overlayStatusBar = overlayStatusBar;
  }

  public boolean shouldOverlayStatusBar () {
    return overlayStatusBar;
  }

  public void setBackListener (@Nullable BackListener backListener) {
    this.backListener = backListener;
  }

  public void setDismissListener (@Nullable DismissListener dismissListener) {
    this.dismissListener = dismissListener;
  }

  private @Nullable Runnable tgx101OnGone;

  /** TGx101: besides the listener the popup's owner sets — called once the popup is gone */
  public void tgx101SetOnGone (@Nullable Runnable onGone) {
    this.tgx101OnGone = onGone;
  }

  public void setShowListener (@Nullable ShowListener showListener) {
    this.showListener = showListener;
  }

  public void setKeyboardChangeListener (@Nullable Keyboard.OnStateChangeListener keyboardListener) {
    this.keyboardListener = keyboardListener;
  }

  private boolean isKeyboardVisible;

  @Override
  public void onKeyboardStateChanged (boolean isVisible) {
    if (this.isKeyboardVisible != isVisible) {
      this.isKeyboardVisible = isVisible;
      if (keyboardListener != null) {
        keyboardListener.onKeyboardStateChanged(isVisible);
      } else if (boundController != null) {
        boundController.onKeyboardStateChanged(isVisible);
      }
    }
  }

  @Override
  public void closeAdditionalKeyboards () {
    if (keyboardListener != null) {
      keyboardListener.closeAdditionalKeyboards();
    } else if (boundController != null && boundController instanceof Keyboard.OnStateChangeListener) {
      ((Keyboard.OnStateChangeListener) boundController).closeAdditionalKeyboards();
    }
  }

  public void setActivityListener (@Nullable BaseActivity.ActivityListener activityListener) {
    this.activityListener = activityListener;
  }

  @Override
  public void onActivityPause () {
    if (activityListener != null) {
      activityListener.onActivityPause();
    }
  }

  @Override
  public void onActivityResult (int requestCode, int resultCode, Intent data) {
    if (boundController instanceof ActivityResultHandler) {
      ((ActivityResultHandler) boundController).onActivityResult(requestCode, resultCode, data);
    } else if (boundView instanceof ActivityResultHandler) {
      ((ActivityResultHandler) boundView).onActivityResult(requestCode, resultCode, data);
    }
  }

  @Override
  public void onActivityResume () {
    if (activityListener != null) {
      activityListener.onActivityResume();
    }
  }

  @Override
  public void onActivityDestroy () {
    if (activityListener != null) {
      activityListener.onActivityDestroy();
    }
    PopupLayout under = tgx101DimUnder;
    tgx101DimUnder = null;
    if (under != null) under.tgx101TakeDimAway(); // no fade in a closing activity; a menu not closed yet goes by itself
    dismissWindow();
  }

  @Override
  public void onActivityPermissionResult (int code, boolean granted) {
    if (activityListener != null) {
      activityListener.onActivityPermissionResult(code, granted);
    }
  }

  public void setTouchProvider (@Nullable TouchSectionProvider touchProvider) {
    this.touchSectionProvider = touchProvider;
  }

  /** TGx101: when it went into the activity's list of windows (BaseActivity.hasAnimatingWindow) */
  public long tgx101AddedAt;
  /** windows shown so far (a menu tells whether its choice opened another one) */
  public static int tgx101ShownCount;

  private boolean needRootInsets;

  // TGx101 (user 2026-11-09, compared with exteraGram): a photo opened with the keyboard up — its own window above the
  // keyboard, like Telegram's viewer (FLAG_ALT_FOCUSABLE_IM on a focusable window puts it over the input method), so the
  // keyboard goes away under it and the chat doesn't move while the photo flies out
  private boolean tgx101OverKeyboard;

  public void tgx101SetOverKeyboard () {
    this.tgx101OverKeyboard = true;
  }

  // (user 2026-12-22, vivo: «медиа открывается с дикими пролагами», keyboard up only: 103 frames a second and 7 late ones
  // against 118 and 1 without it): in its own window the viewer shares one drawing thread with the chat's window, and the
  // chat under the grown photo was drawn again and again beside it. Once the photo has left its place the chat is not drawn
  // until the opening ends — what it wants to show then comes in one frame
  private static final long TGX101_UNDER_FREE_MS = 120, TGX101_UNDER_MAX_MS = 900;
  private View tgx101Under;
  private android.view.ViewTreeObserver.OnPreDrawListener tgx101UnderHold;

  private void tgx101HoldUnder (BaseActivity context) {
    tgx101ReleaseUnder();
    final View decor = context.getWindow().getDecorView();
    final long start = android.os.SystemClock.uptimeMillis();
    final int[] held = new int[1];
    tgx101Under = decor;
    tgx101UnderHold = () -> {
      long passed = android.os.SystemClock.uptimeMillis() - start;
      if (passed > TGX101_UNDER_MAX_MS || isHidden || isDismissed || isTemporarilyHidden) {
        UI.post(this::tgx101ReleaseUnder); // not from inside the list of listeners
        return true;
      }
      if (passed < TGX101_UNDER_FREE_MS) return true;
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && held[0]++ == 0) {
        org.thunderdog.challegram.Tgx101Diag.mark("popup: chat under it held at +" + passed + " ms, wanted by " + org.thunderdog.challegram.Tgx101RedrawWatch.dirtyNow(decor));
      }
      return false;
    };
    decor.getViewTreeObserver().addOnPreDrawListener(tgx101UnderHold);
  }

  private void tgx101ReleaseUnder () {
    if (tgx101UnderHold == null) return;
    tgx101Under.getViewTreeObserver().removeOnPreDrawListener(tgx101UnderHold);
    tgx101Under.postInvalidateOnAnimation();
    tgx101Under = null;
    tgx101UnderHold = null;
  }

  private Object tgx101BackCallback; // android.window.OnBackInvokedCallback, Android 13+

  /** (user 2026-12-24 «если можешь исправить — исправляй»; frames: the window was gone in 0.1 s, the keyboard came 0.2 s after
   *  it, an empty band under the field meanwhile): the keyboard this window took away rises while it goes down, not after */
  public boolean tgx101KeyboardBackAtOnce;

  private boolean tgx101CoversNavigation;

  /** A menu's own window over the keyboard: down to the very edge — it stopped above the system's navigation bar, a strip of
   *  the keyboard stayed light under the dim */
  public void tgx101CoverNavigation () {
    this.tgx101CoversNavigation = true;
  }

  private float tgx101EdgeShade;
  private EdgeHolder tgx101Edges;

  /** the viewer's black under the system's navigation bar: as opaque as the viewer's own */
  public void tgx101SetEdgeShade (float shade) {
    tgx101EdgeShade = shade;
    if (tgx101Edges != null) tgx101Edges.setShade(shade);
  }

  /** The window reaches under the navigation bar, what is in it stays where it was — above the bar; the rest is only
   *  painted (a photo over the keyboard: a strip of the keyboard was seen below it) */
  @android.annotation.TargetApi(Build.VERSION_CODES.R)
  private static class EdgeHolder extends android.widget.FrameLayout {
    private float shade;

    EdgeHolder (Context context, float shade) {
      super(context);
      this.shade = shade;
      setWillNotDraw(false);
    }

    void setShade (float shade) {
      if (this.shade != shade) {
        this.shade = shade;
        invalidate();
      }
    }

    @Override
    public android.view.WindowInsets dispatchApplyWindowInsets (android.view.WindowInsets insets) {
      android.graphics.Insets nav = insets.getInsets(android.view.WindowInsets.Type.navigationBars());
      if (getPaddingLeft() != nav.left || getPaddingRight() != nav.right || getPaddingBottom() != nav.bottom) {
        setPadding(nav.left, 0, nav.right, nav.bottom);
      }
      super.dispatchApplyWindowInsets(insets.inset(nav.left, 0, nav.right, nav.bottom));
      return insets;
    }

    @Override
    protected void onDraw (Canvas c) {
      int alpha = Math.round(255f * Math.max(0f, Math.min(1f, shade)));
      if (alpha == 0) return;
      android.graphics.Paint paint = org.thunderdog.challegram.tool.Paints.fillingPaint(alpha << 24);
      int right = getWidth() - getPaddingRight(), bottom = getHeight() - getPaddingBottom();
      if (bottom < getHeight()) c.drawRect(0, bottom, getWidth(), getHeight(), paint);
      if (getPaddingLeft() > 0) c.drawRect(0, 0, getPaddingLeft(), bottom, paint);
      if (right < getWidth()) c.drawRect(right, 0, getWidth(), bottom, paint);
    }
  }

  public boolean tgx101IsOverKeyboard () {
    return tgx101OverKeyboard;
  }

  /** (emulator 2026-12-24: a photo opened over the keyboard, «Share» — the picker came up under the photo): what opens
   *  next lives in the activity's window, below the viewer's own one. By then the keyboard is away, a window over it is no
   *  longer needed: the viewer goes on in the activity, as one opened without the keyboard */
  public void tgx101MoveIntoActivity () {
    if (!tgx101OverKeyboard || needRootInsets || window == null || isHidden || isDismissed) return;
    org.thunderdog.challegram.Tgx101Diag.mark("popup: from its window over the keyboard into the activity, another one opens over it");
    tgx101ReleaseUnder();
    final boolean shown = !isTemporarilyHidden;
    final PopupWindow old = window;
    window = null;
    tgx101BackCallback = null; // it goes with its window
    tgx101OverKeyboard = false;
    needRootInsets = true;
    if (shown) {
      // its own window stands with its last picture until the activity has drawn the viewer: closed at once, the chat
      // showed through for a frame
      final View oldRoot = getRootView();
      oldRoot.getViewTreeObserver().addOnPreDrawListener(() -> false);
      if (getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) getParent()).removeView(this);
      UI.getContext(getContext()).addToRoot(this, shouldOverlayStatusBar());
      UI.post(() -> {
        try {
          old.dismiss();
        } catch (Throwable ignored) { }
      }, 70);
    }
  }

  /** TGx101: a menu, not a window with something of its own in it: over the keyboard, or with the dim of a menu */
  public boolean tgx101IsMenu () {
    return !needRootInsets || tgx101Background != null || boundView instanceof MenuMoreWrapAbstract || getContentChild() instanceof MenuMoreWrapAbstract;
  }

  /** TGx101: a menu at a button, the phone turned — the button is elsewhere and the keyboard was taken away: it closes */
  public boolean tgx101CloseOnTurn;

  /** with the menu it was opened from: that one doesn't come back */
  public void tgx101HideOnTurn () {
    tgx101StepDone = true;
    hideWindow(false);
  }

  private boolean tgx101Movable;

  /** TGx101: a window of its own over the keyboard that may go on in the activity, see {@link #tgx101MoveIntoActivityForInput} */
  public void tgx101MayMoveIntoActivity () {
    this.tgx101Movable = true;
  }

  /** it stands over the keyboard now, not in the activity */
  public boolean tgx101IsMovableOverKeyboard () {
    return tgx101Movable && !needRootInsets;
  }

  /** (user 2026-12-25, the languages over the keyboard): its field is to be typed in — a window that takes no focus can't
   *  have it, and a new focused one would take the keyboard away. In the activity's window the keyboard only changes fields */
  public void tgx101MoveIntoActivityForInput () {
    if (!tgx101Movable || needRootInsets || window == null || isHidden || isDismissed) return;
    final PopupWindow old = window;
    window = null;
    needRootInsets = true;
    if (isTemporarilyHidden) return;
    final View oldRoot = getRootView();
    oldRoot.getViewTreeObserver().addOnPreDrawListener(() -> false); // stands with its last picture until the activity has drawn it
    if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
    UI.getContext(getContext()).addToRoot(this, shouldOverlayStatusBar());
    UI.post(() -> {
      try {
        old.dismiss();
      } catch (Throwable ignored) { }
    }, 70);
  }

  private static final long TGX101_KEYBOARD_AWAY_MS = 280;

  @Override
  public boolean dispatchKeyEvent (android.view.KeyEvent event) {
    // its own focused window gets «back» itself: handed to the activity, so the viewer closes with its animation
    if (tgx101OverKeyboard && event.getKeyCode() == android.view.KeyEvent.KEYCODE_BACK) {
      if (event.getAction() == android.view.KeyEvent.ACTION_UP && !event.isCanceled()) {
        UI.getContext(getContext()).onBackPressed();
      }
      return true;
    }
    // TGX 1838: a window of its own with the soft input takes the keys from the activity
    return UI.getContext(getContext()).silenceRingingByVolumeKey(event) || super.dispatchKeyEvent(event);
  }

  public void setNeedRootInsets () {
    this.needRootInsets = true;
  }

  private boolean needFullScreen;

  public void setNeedFullScreen (boolean needFullScreen) {
    this.needFullScreen = needFullScreen;
  }

  private boolean hideKeyboard;

  public void setHideKeyboard () {
    this.hideKeyboard = true;
  }

  public boolean canHideKeyboard () {
    return needRootInsets || (softInputMode != 0 && isKeyboardVisible);
  }

  public boolean hideSoftwareKeyboard () {
    if (boundController != null) {
      if (boundController.getKeyboardState() || (boundController instanceof MediaViewController && ((MediaViewController) boundController).isEmojiVisible())) {
        boundController.hideSoftwareKeyboard();
        return true;
      }
    }
    return false;
  }

  private ViewController<?> boundController;

  /** nothing of the window below is seen past it: now only the media viewer at rest */
  final boolean tgx101CoversAll (int width, int height) {
    return boundController instanceof MediaViewController && getVisibility() == VISIBLE && getAlpha() == 1f
      && getLeft() == 0 && getTop() == 0 && getWidth() == width && getHeight() == height
      && getTranslationX() == 0f && getTranslationY() == 0f && ((MediaViewController) boundController).tgx101CoversAll();
  }

  public boolean performOnBackPressed (boolean byHeaderBackPress, boolean commit) {
    return (backListener != null && backListener.onBackPressed(byHeaderBackPress, commit)) || (boundController != null && boundController.performOnBackPressed(byHeaderBackPress && boundController instanceof org.thunderdog.challegram.ui.ShareController /* TGx101: its ✕ asks over the keyboard */, commit)) || (boundView != null && boundView instanceof BackListener && ((BackListener) boundView).onBackPressed(byHeaderBackPress, commit));
  }

  public void setBoundController (ViewController<?> boundController) {
    this.boundController = boundController;
  }

  public ViewController<?> getBoundController () {
    return boundController;
  }

  private boolean isTemporarilyHidden;

  private void removeWindow () {
    if (needRootInsets) {
      if (getParent() instanceof RootFrameLayout && ((RootFrameLayout) getParent()).tgx101IsLayingOut()) {
        // the root goes through its children right now and would meet a hole in place of one: out of sight at once, out of it after
        setVisibility(INVISIBLE);
        UI.post(() -> {
          if (isDismissed || isTemporarilyHidden) UI.getContext(getContext()).removeFromRoot(this);
        });
        return;
      }
      UI.getContext(getContext()).removeFromRoot(this);
    } else if (window != null) {
      try {
        window.dismiss();
      } catch (Throwable ignored) { }
    }
  }

  public void hideTemporarily () {
    if (!isTemporarilyHidden) {
      isTemporarilyHidden = true;
      if (tgx101DimUnder != null) { // it comes back with a dim of its own
        PopupLayout under = tgx101DimUnder;
        tgx101CloseMenuUnder();
        tgx101DimUnder = null;
        under.tgx101TakeDimAway();
        tgx101SetKeepsDim();
        setHideBackground(false);
      }
      removeWindow();
    }
  }

  public void restoreIfHidden () {
    if (isTemporarilyHidden) {
      isTemporarilyHidden = false;
      if (needRootInsets) {
        setVisibility(VISIBLE);
        if (getParent() == null) UI.getContext(getContext()).addToRoot(this, shouldOverlayStatusBar());
      } else if (windowAnchorView != null) {
        showSystemWindow(windowAnchorView);
      }
    }
  }

  public boolean dismissOtherPopUps = true;

  public void setDismissOtherPopUps (boolean dismissOtherPopUps) {
    this.dismissOtherPopUps = dismissOtherPopUps;
  }

  public boolean needDismissOtherPopUps () {
    return dismissOtherPopUps;
  }

  private static boolean patchPopupWindow (View container, boolean needFullScreen, boolean disallowScreenshots) {
    WindowManager.LayoutParams p = (WindowManager.LayoutParams) container.getLayoutParams();
    int newFlags = p.flags;
    newFlags = BitwiseUtils.setFlag(newFlags, WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, needFullScreen);
    newFlags = BitwiseUtils.setFlag(newFlags, WindowManager.LayoutParams.FLAG_SECURE, disallowScreenshots);
    if (p.flags != newFlags) {
      p.flags = newFlags;
      return true;
    }
    return false;
  }

  private boolean needSecureWindow () {
    if (shouldDisallowScreenshots()) {
      return true;
    }
    BaseActivity context = UI.getContext(getContext());
    int activityFlags = context != null ? context.getWindow().getAttributes().flags : 0;
    return BitwiseUtils.hasFlag(activityFlags, WindowManager.LayoutParams.FLAG_SECURE);
  }

  public void checkWindowFlags () {
    if (isHidden || isDismissed || windowAnchorView == null || isTemporarilyHidden)
      return;
    if (window != null) {
      View rootView = window.getContentView().getRootView();
      ViewGroup.LayoutParams layoutParams = rootView.getLayoutParams();
      boolean disallowScreenShots = needSecureWindow();
      if (!(layoutParams instanceof WindowManager.LayoutParams) || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT && !rootView.isAttachedToWindow())) {
        // TODO: analyze in what situations container parameters become `android.widget.FrameLayout$LayoutParams`
        // after that, uncomment code below, if it's caused by root view, not by window detachment
        /*int windowFlags =
          (needFullScreen ? WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS : 0) |
          (disallowScreenShots ? WindowManager.LayoutParams.FLAG_SECURE : 0);
        if (windowFlags != 0) {
          final BaseActivity context = UI.getContext(getContext());
          WindowManager.LayoutParams newParams = new WindowManager.LayoutParams();
          newParams.flags = windowFlags;
          // WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);?
          context.getWindowManager().updateViewLayout(rootView, newParams);
        }*/
        return;
      }
      if (patchPopupWindow(rootView, needFullScreen, disallowScreenShots)) {
        final BaseActivity context = UI.getContext(getContext());
        // WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);?
        context.getWindowManager().updateViewLayout(rootView, rootView.getLayoutParams());
      }
    }
  }

  private void showSystemWindow (View anchorView) {
    final BaseActivity context = UI.getContext(getContext());
    View content = this;
    if (tgx101OverKeyboard) {
      // a frame of its own around it: a window that closes takes its content out of whatever parent it has by then, the
      // viewer moved into the activity would go with it (tgx101MoveIntoActivity)
      if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
      android.widget.FrameLayout holder = tgx101CoversNavigation && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? (tgx101Edges = new EdgeHolder(context, tgx101EdgeShade)) : new android.widget.FrameLayout(context);
      holder.addView(this, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      content = holder;
    }
    if (tgx101Movable && !tgx101OverKeyboard) { // the same frame around it, for the same reason
      if (getParent() instanceof ViewGroup) ((ViewGroup) getParent()).removeView(this);
      android.widget.FrameLayout holder = new android.widget.FrameLayout(context);
      holder.addView(this, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      content = holder;
    }
    window = new PopupWindow(content, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    // TGx101 (emulator Android 16, 2026-12-27): a touch outside the app's window (the other app of a split screen) makes the system
    // close it by itself. Left in the activity's list, it took every «back» meant for the keyboard until the app was restarted
    final PopupWindow made = window;
    made.setOnDismissListener(() -> UI.post(() -> {
      if (window != made || made.isShowing() || isTemporarilyHidden || isDismissed) return;
      org.thunderdog.challegram.Tgx101Diag.mark("popup: closed by the system");
      tgx101CloseGuard = null; // nothing to hold: it is off the screen
      if (isHidden) dismissWindow(); else hideWindow(false);
    }));
    if (tgx101OverKeyboard) {
      window.setFocusable(true);
      window.setOutsideTouchable(false);
      window.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
      window.setClippingEnabled(false);
    } else if (softInputMode != 0) {
      window.setSoftInputMode(softInputMode);
      window.setFocusable(true);
      window.setOutsideTouchable(false);
    } else {
      window.setFocusable(false);
      window.setOutsideTouchable(true);
    }
    UI.post(() -> {
      windowAnchorView = anchorView;
      if (isHidden || isDismissed || isTemporarilyHidden) {
        return;
      }
      int state = context.getActivityState();
      if (state == UI.State.RESUMED) {
        try {
          window.showAtLocation(anchorView, Gravity.NO_GRAVITY, 0, 0);
          window.setBackgroundDrawable(new RootDrawable(UI.getContext(getContext())));
          View rootView = window.getContentView().getRootView();
          boolean updated = patchPopupWindow(rootView, needFullScreen, needSecureWindow());
          if (tgx101OverKeyboard) {
            WindowManager.LayoutParams lp = (WindowManager.LayoutParams) rootView.getLayoutParams();
            lp.flags |= WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
            lp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
            updated = true;
            org.thunderdog.challegram.Tgx101Diag.mark("popup: over the keyboard in its own window");
            tgx101HoldUnder(context);
            // its own window gets «back» itself and the system dismissed it at once (19:49:12, 19:49:55: no flight back,
            // the photo's place left empty) — the viewer closes the usual way instead
            if (Build.VERSION.SDK_INT >= 33) {
              try {
                android.window.OnBackInvokedDispatcher d = rootView.findOnBackInvokedDispatcher();
                if (d != null) {
                  android.window.OnBackInvokedCallback cb = () -> UI.getContext(getContext()).onBackPressed();
                  tgx101BackCallback = cb;
                  d.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY, cb);
                }
              } catch (Throwable t) {
                org.thunderdog.challegram.Tgx101Diag.mark("popup: back callback failed " + t);
              }
            }
          }
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = (WindowManager.LayoutParams) rootView.getLayoutParams();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            updated = true;
          }
          if (tgx101CoversNavigation && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ((WindowManager.LayoutParams) rootView.getLayoutParams()).setFitInsetsTypes(0);
            updated = true;
          }
          if (updated) {
            // WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);?
            context.getWindowManager().updateViewLayout(rootView, rootView.getLayoutParams());
          }
          return;
        } catch (Throwable t) {
          Log.e("Cannot show window", t);
        }
        return;
      }
      context.addSimpleStateListener(new BaseActivity.SimpleStateListener() {
        @Override
        public void onActivityStateChanged (BaseActivity activity, int newState, int prevState) {
          if (isHidden || isDismissed) {
            context.removeSimpleStateListener(this);
            return;
          }
          if (newState == UI.State.RESUMED) {
            context.removeSimpleStateListener(this);
            if (!isTemporarilyHidden) {
              showSystemWindow(anchorView);
            }
          }
        }
      });
    });
  }

  public void showBoundWindow (View anchorView) {
    if (needRootInsets) {
      final BaseActivity context = UI.getContext(getContext());
      if (context.tgx101HasOverKeyboard(this) && context.isKeyboardVisible()) {
        // the keyboard still stands under the viewer: it goes while the viewer covers it, only then the viewer moves
        ViewController<?> c = context.navigation().getCurrentStackItem();
        if (c != null) c.hideSoftwareKeyboard();
        UI.post(() -> {
          if (!isHidden && !isDismissed) tgx101ShowBoundWindow(anchorView);
        }, TGX101_KEYBOARD_AWAY_MS);
        return;
      }
    }
    tgx101ShowBoundWindow(anchorView);
  }

  private void tgx101ShowBoundWindow (View anchorView) {
    if (hideKeyboard || Device.HIDE_POPUP_KEYBOARD) {
      ViewController<?> c = UI.getContext(getContext()).navigation().getCurrentStackItem();
      if (c != null) {
        c.hideSoftwareKeyboard();
      }
    }
    // context.hideContextualPopups();
    if (needRootInsets) {
      UI.getContext(getContext()).tgx101SettleOverKeyboard(this);
      UI.getContext(getContext()).addToRoot(this, shouldOverlayStatusBar());
    } else {
      showSystemWindow(anchorView);
    }

    runOnceViewBecomesReady(this, () -> {
      if (isHidden) return;
      if (org.thunderdog.challegram.U.getAnimationScale(getContext()) > 0f) {
        launchRevealAnimation();
        return;
      }
      // (crash from the group, 2027-01-01, «Share» in the message menu): with the system's animations off the window is in at
      // once — here, inside the layout of the activity's root — and the menu it came from was taken out of the root under its loop
      UI.post(() -> {
        if (!isHidden && !isDismissed) launchRevealAnimation();
      });
    });
  }

  private int softInputMode;

  public void setSoftInputMode (int method) {
    this.softInputMode = method;
  }


  public boolean isBoundWindowShowing () {
    return needRootInsets ? getParent() != null : window != null && window.isShowing();
  }

  private boolean isDismissed;

  public void onCustomHideAnimationComplete () {
    tgx101ReleaseUnder();
    dismissWindow();
  }

  private void dismissWindow () {
    if (!isDismissed) {
      isDismissed = true;
      ((BaseActivity) getContext()).removeWindowFromList(this);
      if (tgx101StandsAsDim) tgx101LetInputGo(); else removeWindow();
      tgx101CloseMenuUnder();
      tgx101DropDimUnder();
      if (tgx101Morph != null) {
        tgx101Morph.cardGone();
        tgx101Morph = null;
      }

      if (dismissListener != null) {
        dismissListener.onPopupDismiss(this);
      }
      if (tgx101OnGone != null) {
        Runnable onGone = tgx101OnGone;
        tgx101OnGone = null;
        onGone.run();
      }

      if (tgx101StandsAsDim) isDestroyed = true; else performDestroy(); // tgx101TakeDimAway
    }
  }

  private boolean isDestroyed;

  public boolean isDestroyed () {
    return isDestroyed;
  }

  @Override
  public void performDestroy () {
    isDestroyed = true;
    for (int i = getChildCount() - 1; i >= 0; i--) {
      View view = getChildAt(i);
      if (view instanceof Destroyable) {
        ((Destroyable) view).performDestroy();
      } else if (view instanceof ViewGroup) {
        Views.destroy((ViewGroup) view);
      }
      removeViewAt(i);
    }
    if (boundController != null) {
      boundController.destroy();
    }
  }

  @Override
  public View getChildAt (int index) {
    return super.getChildAt(index);
  }

  private boolean disableCancelOnTouchDown;

  public void setDisableCancelOnTouchDown (boolean disable) {
    this.disableCancelOnTouchDown = disable;
  }

  public interface TouchDownInterceptor {
    boolean onBackgroundTouchDown (PopupLayout popupLayout, MotionEvent e);
  }

  private TouchDownInterceptor touchDownInterceptor;

  public void setTouchDownInterceptor (TouchDownInterceptor touchDownInterceptor) {
    this.touchDownInterceptor = touchDownInterceptor;
  }

  /** TGx101: a new touch came down on this window (the long-press preview: its own finger is on the screen under it) */
  public @Nullable Runnable tgx101OnNewTouch;

  @Override
  public boolean dispatchTouchEvent (MotionEvent e) {
    if (tgx101StandsAsDim) return false;
    if (tgx101OnNewTouch != null && e.getActionMasked() == MotionEvent.ACTION_DOWN) {
      tgx101OnNewTouch.run();
      return true;
    }
    BaseActivity tgx101Activity = UI.getContext(getContext());
    if (tgx101Activity != null) tgx101Activity.tgx101TrackFinger(e); // a preview may be opened from a popup window too
    return super.dispatchTouchEvent(e);
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (e.getAction() == MotionEvent.ACTION_DOWN) {
      if (factor == 1f && !disableCancelOnTouchDown) {
        if (touchDownInterceptor == null || !touchDownInterceptor.onBackgroundTouchDown(this, e))
          hideWindow(true);
      } else {
        return !(touchSectionProvider == null || touchSectionProvider.shouldTouchOutside(e.getX(), e.getY()));
      }
    }
    return true;
  }

  public void showNonAnimatedView (View view) {
    if (view == null || view.getParent() != null) {
      throw new IllegalArgumentException();
    }

    animationType = ANIMATION_TYPE_NONE;
    addView(view);
    if (getContext() instanceof BaseActivity) {
      ((BaseActivity) getContext()).showPopupWindow(this);
    }
  }

  private View boundView;

  public void addThemeListeners (@Nullable ViewController<?> themeProvider) {
    if (themeProvider != null) {
      themeProvider.addThemeInvalidateListener(this);
    }
  }

  private boolean needRevealStartDelay;

  /** comes in at its own pace in real time, whatever the system's animation scale */
  public boolean tgx101RealTimeIn;
  /** the screen's first frame is held for this sheet: no rise, it stands open in that frame */
  public boolean tgx101StandsAtOnce;
  /** drawn unseen meanwhile, the sheet rises only once this is let go (see tgx101WarmUpThenRise) */
  public boolean tgx101RiseHeld;

  public void showSimplePopupView (View view, int height) {
    if (view == null || view.getParent() != null) {
      throw new IllegalArgumentException();
    }

    if (view instanceof OptionsLayout && UI.getContext(getContext()).hasMoreWindow()) {
      needRevealStartDelay = true;
    }

    animationType = ANIMATION_TYPE_SIMPLE;
    // TGx101: a sheet opened from the message menu takes over the menu's dim / blur (see tgx101HandOff)
    PopupLayout from = tgx101HandoffFrom != null ? tgx101HandoffFrom.get() : null;
    boolean blurOn = org.thunderdog.challegram.unsorted.Settings.instance().tgx101MenuBlur();
    if (tgx101StandOnDim(from)) {
      // the menu's own dim stays where it is
    } else if (from != null && !tgx101HandoffClaimed && !from.isDismissed) {
      tgx101HandoffClaimed = true;
      tgx101From = from;
      tgx101SetKeepsDim(); // (user 2026-12-03 20:45 video «экран не должен тухнуть в окнах подтверждения, если перед этим экран был затемнён»)
      if (backgroundView != null && from.tgx101Background instanceof org.thunderdog.challegram.ui.Tgx101MessageMenu.BlurDrawable) {
        backgroundView.tgx101Blur = ((org.thunderdog.challegram.ui.Tgx101MessageMenu.BlurDrawable) from.tgx101Background).copy(); // the very same picture
      }
      tgx101SystemBlur = false; // it is inside the activity: only a window of its own can blur by the system
    } else if (blurOn && !needRootInsets && tgx101SystemBlurAvailable(getContext())) {
      tgx101SystemBlur = true; // a window of its own: the system blurs everything behind it, the keyboard too
    } else
    // TGx101 (variant 3): with MagiX «Blur» on, a sheet blurs the screen behind it like the message menu does
    if (blurOn && getContext() instanceof android.app.Activity && backgroundView != null) {
      android.graphics.Bitmap blur = org.thunderdog.challegram.ui.Tgx101MessageMenu.blurredScreen((android.app.Activity) getContext(), 0x26000000);
      backgroundView.tgx101Blur = blur != null ? new org.thunderdog.challegram.ui.Tgx101MessageMenu.BlurDrawable(blur, org.thunderdog.challegram.ui.Tgx101MessageMenu.imeHeight((android.app.Activity) getContext()), 0x26000000) : null;
    }
    view.setTranslationY(currentHeight = height);
    addView(boundView = view);
    ((BaseActivity) getContext()).showPopupWindow(this);
    tgx101TakeStepSource();
  }

  /** TGx101 (user 2026-11-23 «экран мигает, когда переходишь дальше — закрепить сообщение»): a window opened from the
   *  message menu in its own way (the centred cards) takes over the menu's dim too — it melts into its own (see
   *  tgx101UpdateHandoff) instead of the menu fading out while the window dims the screen again from zero */
  private void tgx101ClaimHandoff () {
    PopupLayout from = tgx101HandoffFrom != null ? tgx101HandoffFrom.get() : null;
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && (from == null || tgx101HandoffClaimed || from.isDismissed)) {
      org.thunderdog.challegram.Tgx101Diag.mark("popup: no menu dim to take over — menu " + (from == null ? "none" : from.isDismissed ? "dismissed" : "there") + ", claimed " + tgx101HandoffClaimed);
    }
    if (tgx101StandOnDim(from)) return;
    if (from != null && !tgx101HandoffClaimed && !from.isDismissed) {
      tgx101HandoffClaimed = true;
      tgx101From = from;
      // (user 2026-12-03 20:45 video «экран не должен тухнуть в окнах подтверждения, если перед этим экран был затемнён»):
      // the card («Delete 1 message?», pin…) had no dim of its own — the menu's melted into nothing as it came; a window that
      // takes the menu's dim over keeps it (the same 40 % / 27 %) till it goes
      tgx101SetKeepsDim();
      if (backgroundView != null && from.tgx101Background instanceof org.thunderdog.challegram.ui.Tgx101MessageMenu.BlurDrawable) {
        backgroundView.tgx101Blur = ((org.thunderdog.challegram.ui.Tgx101MessageMenu.BlurDrawable) from.tgx101Background).copy();
      }
      tgx101SystemBlur = false;
      org.thunderdog.challegram.Tgx101Diag.mark("popup: took the menu's dim over (" + getClass().getSimpleName() + ")");
    }
  }

  // (user 2026-12-28 «экран на мгновение гаснет… мы это уже делаем раз 20-й»; frames: 37 → 31 → 37 as «Delete?» comes and again
  // as the menu goes): the menu and the window it opens are two windows of the system. The dim used to be poured from one to the
  // other by shares, and the two are not shown in the same frame — for a frame the screen was darker or lighter, whatever the
  // shares. Now nothing is poured: the menu's dim stands still under the new window, which has none, and goes with it
  private @Nullable PopupLayout tgx101DimUnder;
  private float tgx101HideFrom = 1f; // how far this window had come in when it began to go
  private boolean tgx101StandsAsDim;

  private boolean tgx101StandOnDim (@Nullable PopupLayout from) {
    // only for a window of its own («Delete?», «Pin»), it is always over the menu. One inside the activity («Share») may be below
    // it — the dim would lie on the window itself — and there both are drawn in one frame, so the shares are exact (tgx101UpdateHandoff)
    if (from == null || tgx101HandoffClaimed || from.isDismissed || needRootInsets || (!from.needRootInsets && from.window == null)) return false;
    tgx101HandoffClaimed = true;
    tgx101HandoffFrom = null;
    tgx101DimUnder = from;
    setHideBackground(true);
    tgx101SystemBlur = false;
    org.thunderdog.challegram.Tgx101Diag.mark("popup: stands on the menu's dim (" + getClass().getSimpleName() + ")");
    return true;
  }

  /** The new window is in: the menu is closed for everyone (its listeners, «back», the keyboard), only its dim is still seen */
  private void tgx101CloseMenuUnder () {
    PopupLayout under = tgx101DimUnder;
    if (under == null || under.isDismissed) return;
    under.tgx101StandsAsDim = true;
    under.hideWindow(false);
    if (!under.isDismissed) under.tgx101StandsAsDim = false; // something keeps it open: it closes by itself later
  }

  /** its dim follows this window on the way out; coming in it doesn't move */
  private void tgx101MoveDimUnder () {
    if (tgx101DimUnder == null || !tgx101DimUnder.tgx101StandsAsDim) return;
    float share = isHidden ? Math.min(1f, factor / Math.max(.01f, tgx101HideFrom)) : 1f;
    tgx101DimUnder.tgx101SetDimFactor(Math.max(0f, share * tgx101DimScale));
  }

  private void tgx101DropDimUnder () {
    PopupLayout under = tgx101DimUnder;
    tgx101DimUnder = null;
    if (under == null || !under.tgx101StandsAsDim) return;
    int left = under.tgx101Background != null ? Math.round(255 * under.tgx101DimLevel) : 0; // (a plain colour's getAlpha() is times its own)
    if (left <= 8) {
      under.tgx101TakeDimAway();
      return;
    }
    // this window went without moving the dim (an animation of its own, or none)
    android.animation.ValueAnimator fade = android.animation.ValueAnimator.ofFloat(left / 255f, 0f);
    fade.setDuration(150);
    fade.addUpdateListener(a -> under.tgx101SetDimFactor((float) a.getAnimatedValue()));
    fade.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        under.tgx101TakeDimAway();
      }
    });
    fade.start();
  }

  private void tgx101TakeDimAway () {
    if (!tgx101StandsAsDim) return;
    tgx101StandsAsDim = false;
    removeWindow();
    performDestroy();
  }

  /** only a dim now: no «back», no touches; over the keyboard still (without ALT_FOCUSABLE_IM, or it would sink under it) */
  private void tgx101LetInputGo () {
    if (window == null || !window.isShowing()) return;
    try {
      View rootView = window.getContentView().getRootView();
      WindowManager.LayoutParams lp = (WindowManager.LayoutParams) rootView.getLayoutParams();
      lp.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
      lp.flags &= ~WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM;
      UI.getContext(getContext()).getWindowManager().updateViewLayout(rootView, lp);
    } catch (Throwable t) {
      Log.e("TGx101 dim under a window", t);
    }
  }

  /** The centred cards: blurred / dimmed behind as the sheets and the message menu are (MagiX «Blur») */
  public void tgx101UseSheetBlur () {
    if (tgx101DimUnder != null) return;
    boolean blurOn = org.thunderdog.challegram.unsorted.Settings.instance().tgx101MenuBlur();
    if (!blurOn) return;
    if (!needRootInsets && tgx101SystemBlurAvailable(getContext())) {
      tgx101SystemBlur = true;
    } else if (getContext() instanceof android.app.Activity && backgroundView != null) {
      android.graphics.Bitmap blur = org.thunderdog.challegram.ui.Tgx101MessageMenu.blurredScreen((android.app.Activity) getContext(), 0x26000000);
      backgroundView.tgx101Blur = blur != null ? new org.thunderdog.challegram.ui.Tgx101MessageMenu.BlurDrawable(blur, org.thunderdog.challegram.ui.Tgx101MessageMenu.imeHeight((android.app.Activity) getContext()), 0x26000000) : null;
    }
  }

  public View getBoundView () {
    return boundView;
  }

  // TGx101 (user 2026-10-12 21:10 «что с размытием что без такого быть не должно. Переход должен быть бесшовный»; video
  // 2026-10-13 12:15 «ты не убрал мигание»): a menu action that opens a sheet («Delete?», «Share») closed the menu with
  // its dim at once and the sheet dimmed the screen again from zero. Now the menu window stays (its card hidden) until the
  // sheet comes: its dim / blur melts into the sheet's, then it goes. With no sheet it fades out by itself
  private static @Nullable java.lang.ref.WeakReference<PopupLayout> tgx101HandoffFrom;
  private static boolean tgx101HandoffClaimed;
  private @Nullable PopupLayout tgx101From;
  /** What dims the screen behind this popup (the message menu sets it), for the sheet that takes over */
  public @Nullable android.graphics.drawable.Drawable tgx101Background;

  public static void tgx101HandOff (PopupLayout menu) {
    tgx101HandoffFrom = new java.lang.ref.WeakReference<>(menu);
    tgx101HandoffClaimed = false;
    menu.tgx101HandingOff = true;
  }

  /** The menu only waits under the next sheet to hand its dim over — it must not block that sheet (user 2026-10-13 12:27
   *  «плавающего меню удалить нет вовсе»: the sheet was dropped as «the activity is busy with an animating window») */
  public boolean tgx101HandingOff;
  /** TGx101: may open while the activity is busy (the voice recording's scissors editor over the recording panel) */
  public boolean tgx101AllowWhileBusy;

  /** After the menu action ran: no sheet took over — the menu's dim fades out and the menu goes */
  /** (user video 2026-11-24: after «Reply» the dim hung half a second over the keyboard coming up) an action that opens no
   *  window lets the dim go at once, with the card */
  public static void tgx101ReleaseDimAtOnce () {
    PopupLayout waiting = tgx101HandoffFrom != null ? tgx101HandoffFrom.get() : null;
    if (waiting == null || tgx101HandoffClaimed) return;
    tgx101ReleaseDimNow();
  }

  public static void tgx101ReleaseDim () {
    // (user 2026-11-23 «экран мигает, когда переходишь дальше — закрепить сообщение», recording: the menu's dim went
    // 42 → 36, then the pin window dimmed 36 → 25 — it opens after Telegram answers, a moment after the action ran) the
    // menu waits a quarter of a second for a window that comes a little late before it lets its dim go
    PopupLayout waiting = tgx101HandoffFrom != null ? tgx101HandoffFrom.get() : null;
    if (waiting == null || tgx101HandoffClaimed) {
      return;
    }
    UI.post(PopupLayout::tgx101ReleaseDimNow, 400); // 0.4 s: room for a slower phone or network; the window then still takes the dim over
  }

  private static void tgx101ReleaseDimNow () {
    PopupLayout menu = tgx101HandoffFrom != null ? tgx101HandoffFrom.get() : null;
    if (menu == null || tgx101HandoffClaimed) {
      return;
    }
    tgx101HandoffFrom = null;
    android.animation.ValueAnimator fade = android.animation.ValueAnimator.ofFloat(1f, 0f);
    fade.setDuration(TGX101_MENU_OUT_MS);
    // even, with the card (user 2026-12-08 «незаметно всегда»): the decelerating curve took most of the dim in the first frame
    fade.setInterpolator(TGX101_DIM_CURVE);
    fade.addUpdateListener(a -> menu.tgx101SetDimFactor((float) a.getAnimatedValue()));
    fade.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        menu.hideWindow(false);
      }
    });
    fade.start();
  }

  /** 0…1: how much of the menu's dim / blur is still there */
  private float tgx101DimLevel = 1f;

  public void tgx101SetDimFactor (float factor) {
    tgx101DimLevel = factor;
    if (tgx101Background != null) {
      tgx101Background.setAlpha(Math.round(255 * factor));
    }
    tgx101SetBlurFactor(factor);
  }

  /** Only for the windows inside the activity («Share»…): a window of its own stands on the menu's dim, see tgx101StandOnDim */
  private float tgx101LateShare = 1f;

  private void tgx101UpdateHandoff (float factor) {
    if (tgx101From == null) {
      return;
    }
    if (factor >= 1f) {
      PopupLayout from = tgx101From;
      tgx101From = null;
      if (tgx101HandoffFrom != null && tgx101HandoffFrom.get() == from) tgx101HandoffFrom = null;
      from.hideWindow(false);
    } else if (backgroundView != null && (backgroundView.tgx101Blur == null || !tgx101KeepsDim())) {
      // the menu's dim melts into the sheet's — the darkness only goes down, never through zero.
      // (recording 2026-11-23: 25 → 34 → 25 — two half-faded dims over each other darken less than one full one) the
      // menu's share is set so that both together always make one full dim: m = (1 − f) / (1 − f·a)
      float a = tgx101KeepsDim() ? android.graphics.Color.alpha(tgx101Dim()) / 255f : 0f; // no dim of its own: the menu's simply fades
      float m = (1f - factor) / Math.max(.001f, 1f - factor * a);
      if (from().window != null) { // two windows are not shown in one frame: its dim goes a frame after this one's has come (a flash, 96 → 111 → 96)
        final float now = m;
        m = tgx101LateShare;
        tgx101LateShare = now;
      }
      if (from().tgx101Background != null) from().tgx101Background.setAlpha(Math.round(255 * Math.max(0f, Math.min(1f, m))));
      from().tgx101SetBlurFactor(1f - factor);
    } // the same blurred picture: the sheet fades it in over the menu's, the menu goes once it is fully covered
  }

  /** not inside the activity: over the keyboard */
  public boolean tgx101HasOwnWindow () {
    return window != null;
  }

  /** The menu that turns into this window ({@link Tgx101Morph}) gives it its dim, both always one full dim together; call before it is shown */
  public void tgx101TakeDimOver (PopupLayout menu) {
    if (menu.isDismissed || menu.isHidden) return;
    tgx101From = menu;
    tgx101SetKeepsDim();
    menu.tgx101LetInputGo(); // in a window over the keyboard: once the keyboard is this window's, the menu sank under it in a frame
    if (backgroundView != null && menu.tgx101Background instanceof org.thunderdog.challegram.ui.Tgx101MessageMenu.BlurDrawable) {
      backgroundView.tgx101Blur = ((org.thunderdog.challegram.ui.Tgx101MessageMenu.BlurDrawable) menu.tgx101Background).copy();
    }
  }

  private PopupLayout from () {
    return tgx101From;
  }

  // System blur behind a window of its own (Android 12+): the only way to blur the keyboard as well — a picture of the
  // window can't have it (user 2026-10-13 «клавиатура должна быть заблюрена как и чат»)
  private boolean tgx101SystemBlur;
  private int tgx101LastBlurRadius = -1;

  public static boolean tgx101SystemBlurAvailable (Context context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false;
    WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
    return wm != null && wm.isCrossWindowBlurEnabled();
  }

  public void tgx101SetSystemBlur (boolean systemBlur) {
    this.tgx101SystemBlur = systemBlur;
  }

  public boolean tgx101HasSystemBlur () {
    return tgx101SystemBlur;
  }

  /** 0…1: the system blur behind this window follows its dim */
  public void tgx101SetBlurFactor (float factor) {
    if (!tgx101SystemBlur || !tgx101KeepsDim() || Build.VERSION.SDK_INT < Build.VERSION_CODES.S || window == null || !window.isShowing()) {
      return;
    }
    // a few steps, not every frame: each change relayouts the window (user 2026-10-13 «стало подлагивать»)
    float f = Math.max(0f, Math.min(1f, factor));
    int radius = Math.round(Screen.dp(18f) * (f >= 1f ? 1f : (float) Math.ceil(f * 3f) / 3f));
    if (radius == tgx101LastBlurRadius) {
      return;
    }
    tgx101LastBlurRadius = radius;
    try {
      View rootView = window.getContentView().getRootView();
      WindowManager.LayoutParams lp = (WindowManager.LayoutParams) rootView.getLayoutParams();
      if (radius > 0) {
        lp.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
      } else {
        lp.flags &= ~WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
      }
      lp.setBlurBehindRadius(radius);
      UI.getContext(getContext()).getWindowManager().updateViewLayout(rootView, lp);
    } catch (Throwable t) {
      Log.e("TGx101 blur behind", t);
    }
  }

  public void showMoreView (MenuMoreWrapAbstract menuWrap) {
    if (menuWrap == null) {
      throw new IllegalArgumentException();
    }

    if (menuWrap.getParent() != null) {
      ((ViewGroup) menuWrap.getParent()).removeView(menuWrap);
    }

    final boolean anchorCenter = menuWrap.getAnchorMode() == MenuMoreWrap.ANCHOR_MODE_CENTER;
    final boolean anchorRight = menuWrap.getAnchorMode() == MenuMoreWrap.ANCHOR_MODE_RIGHT;
    final int padding = Screen.dp(8f);
    final int itemsWidth = menuWrap.getItemsWidth();
    int cx = anchorRight != Lang.rtl() ? itemsWidth - padding : Screen.dp(17f);
    int cy = menuWrap.shouldPivotBottom() ? menuWrap.getItemsHeight() - padding : padding;

    if (Config.REVEAL_ANIMATION_AVAILABLE && anchorRight) {
      animationType = ANIMATION_TYPE_MORE_REVEAL;
      menuWrap.setAlpha(0f);
      menuWrap.setScaleX(1f);
      menuWrap.setScaleY(1f);
    } else {
      animationType = ANIMATION_TYPE_MORE_SCALE;
      menuWrap.setAlpha(0f);
      menuWrap.setScaleX(MenuMoreWrap.START_SCALE);
      menuWrap.setScaleY(MenuMoreWrap.START_SCALE);
    }

    menuWrap.setPivotX(cx);
    menuWrap.setPivotY(cy);

    tgx101StrongDim = true; // (group 2026-11-05 17:52 «окна сливаются, нужно затемнение»): a ⋮ menu stands apart from the screen as the sheets do

    addView(boundView = menuWrap);
    ((BaseActivity) getContext()).showPopupWindow(this);
  }

  /** a card has taken this menu's place ({@link Tgx101Morph}) and stands over it */
  void tgx101GoneIntoMorph () {
    dismissWindow();
  }

  /** this card's way back into the menu it was chosen in */
  @Nullable Tgx101Morph tgx101Morph;

  /** the card turned back into this menu: it is open again, as if nothing was chosen */
  void tgx101BackFromMorph () {
    isHidden = false;
    hideAnimationLaunched = false;
    tgx101FadeOutOnHide = false;
    tgx101StepDone = false;
    setAlpha(1f);
  }

  private boolean tgx101FadeOutOnHide;

  /** The menu goes by a soft fade rather than its circular reveal (its choice opened another window) */
  public void tgx101SetFadeOutOnHide () {
    tgx101FadeOutOnHide = true;
  }

  private void hideMoreWrap () {
    MenuMoreWrapAbstract menuWrap = (MenuMoreWrapAbstract) getContentChild();

    if (menuWrap == null) {
      return;
    }
    if (Tgx101Morph.holds(this, this::hideMoreWrap)) return; // its choice is being done: a card may take its place

    final AnimatorListenerAdapter listener = new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        dismissWindow();
      }
    };

    backgroundView.animate().alpha(0f).setDuration(tgx101RealDuration(getContext(), MenuMoreWrap.REVEAL_DURATION)).setInterpolator(TGX101_OUT_CURVE).start();

    Animator menuAnimator = null;

    // TGx101 (user 2026-12-03 22:28 recording «в отложенное меню тоже было мигание»): «Schedule» in the send button's
    // menu opens the time menu while this one goes on a circular reveal — its plate went at once and the item texts stood
    // over the chat for a few frames. A menu whose choice opened another window just fades out under it
    if (tgx101FadeOutOnHide) {
      menuWrap.animate().cancel();
      menuWrap.animate().alpha(0f).setDuration(150).setInterpolator(TGX101_OUT_CURVE).setListener(listener).start();
      return;
    }

    if (Config.REVEAL_ANIMATION_AVAILABLE && menuWrap.getAnchorMode() == MenuMoreWrap.ANCHOR_MODE_RIGHT) {
      try {
        menuAnimator = android.view.ViewAnimationUtils.createCircularReveal(menuWrap, (int) menuWrap.getPivotX(), (int) menuWrap.getPivotY(), menuWrap.getRevealRadius(), 0);
        menuAnimator.setInterpolator(MenuMoreWrap.REVEAL_INTERPOLATOR);
        menuAnimator.setDuration(tgx101RealDuration(getContext(), MenuMoreWrap.REVEAL_DURATION)); // at 0.5× animations it was 0.13 s, a jerk
      } catch (Throwable t) {
        Log.w("Cannot create circular reveal", t);
        menuAnimator = null;
      }
    }

    if (menuAnimator != null) {
      menuAnimator.addListener(listener);
      menuAnimator.start();
    } else {
      menuWrap.scaleOut(listener);
    }
  }

  public interface AnimatedPopupProvider {
    void prepareShowAnimation ();
    void launchShowAnimation (PopupLayout popup);
    boolean launchHideAnimation (PopupLayout popup, FactorAnimator originalAnimator);
  }

  private AnimatedPopupProvider customAnimatorProvider;

  public void setAnimationProvider (AnimatedPopupProvider provider) {
    this.customAnimatorProvider = provider;
  }

  public void showAnimatedPopupView (View view, AnimatedPopupProvider provider) {
    this.animationType = ANIMATION_TYPE_CUSTOM;
    this.customAnimatorProvider = provider;
    tgx101ClaimHandoff();
    provider.prepareShowAnimation();
    addView(boundView = view);
    ((BaseActivity) getContext()).showPopupWindow(this);
    tgx101TakeStepSource();
  }

  public boolean shouldDisallowScreenshots () {
    ViewController<?> c = boundController;
    if (c != null && c.shouldDisallowScreenshots()) {
      return true;
    }
    if (boundView instanceof SensitiveContentContainer) {
      return ((SensitiveContentContainer) boundView).shouldDisallowScreenshots();
    }
    return false;
  }

  private boolean isHidden;

  // TGx101 (user 2026-11-27 «каждый шаг — запланировать, выбрать время, повторять — окно сзади меняет затемнение; нужно
  // одно, и не мигало ни на каком шаге»; «вернуться на шаг назад, просто нажав где-то рядом»): windows opened one from
  // another as steps keep one dim — the first window's. The next step comes without a dim of its own; the window under
  // only hides its card. A tap beside the step (or Back) closes the step and the card under comes back; the step done,
  // both go together
  private @Nullable PopupLayout tgx101StepPrev;
  private boolean tgx101StepDone;

  private boolean tgx101StepHolding;

  /** The next step did not open after all: this window goes as usual */
  public void tgx101CancelStepHold () {
    tgx101StepHolding = false;
    hideWindow(true);
  }

  /** The next step is opening over this window: its card goes, its dim stays */
  public void tgx101HideForNextStep () {
    if (isHidden) return;
    tgx101StepHolding = true;
    View content = getContentChild();
    if (content != null) {
      content.animate().cancel();
      content.animate().alpha(0f).setDuration(150).setInterpolator(TGX101_OUT_CURVE).start();
    }
  }

  /** The next step grows out of this window's card: it hides the card and brings it back itself, in its own frames */
  public void tgx101HoldForGrowingStep () {
    if (isHidden) return;
    tgx101StepHolding = true;
    tgx101StepByHand = true;
  }

  private boolean tgx101StepByHand;

  private void tgx101ShowAgainAfterStep (boolean animated) {
    tgx101StepHolding = false;
    if (isHidden) return;
    boolean byHand = tgx101StepByHand;
    tgx101StepByHand = false;
    if (byHand && animated) return;
    View content = getContentChild();
    if (content != null) {
      content.animate().cancel();
      content.animate().alpha(1f).setDuration(200).setInterpolator(TGX101_IN_CURVE).start();
    }
  }

  /** This window is a step over prev (call right after it is shown): no dim / blur of its own */
  public void tgx101StepOver (@Nullable PopupLayout prev) {
    if (prev == null || prev.isHidden) return;
    tgx101StepPrev = prev;
    setHideBackground(true);
    tgx101SystemBlur = false;
    if (backgroundView != null) backgroundView.tgx101Blur = null;
  }

  /** The step is done (not cancelled): the window under goes as this one goes */
  public void tgx101MarkStepDone () {
    tgx101StepDone = true;
  }

  /** A choice was made in this window: it goes, and the windows under it (it was a step) with it — unless the choice
   *  opened the next step over it (then it waits under that one) */
  public void tgx101HideAsDone () {
    if (tgx101StepHolding || isHidden) return;
    tgx101StepDone = true;
    hideWindow(true);
  }

  // (user 2026-11-28, recording: the send button's menu dimmed 40 %, «Schedule» over it 55 %) a window whose choice may
  // open another one names itself the step source for that moment; the window that opens then is a step over it
  private static @Nullable java.lang.ref.WeakReference<PopupLayout> tgx101StepSource;

  public static void tgx101SetStepSource (@Nullable PopupLayout source) {
    tgx101StepSource = source != null ? new java.lang.ref.WeakReference<>(source) : null;
  }

  /** what this menu's choice opens takes its place ({@link Tgx101Morph}): it doesn't stand over it and pours no dim */
  static void tgx101ForgetSource (PopupLayout menu) {
    if (tgx101StepSource != null && tgx101StepSource.get() == menu) tgx101StepSource = null;
    if (tgx101HandoffFrom != null && tgx101HandoffFrom.get() == menu) tgx101HandoffFrom = null;
  }

  private void tgx101TakeStepSource () {
    PopupLayout source = tgx101StepSource != null ? tgx101StepSource.get() : null;
    tgx101StepSource = null;
    if (source == null || source == this || source.isHidden) return;
    source.tgx101HideForNextStep();
    tgx101StepOver(source);
  }

  public boolean isWindowHidden () {
    return isHidden;
  }

  /** TGx101 (user 2026-12-17 «страховка от случайного смахивания»): asked before the window goes; true — it stays for now,
   *  {@code proceed} closes it later */
  public interface Tgx101CloseGuard {
    boolean holdClose (Runnable proceed);
  }

  public @Nullable Tgx101CloseGuard tgx101CloseGuard;

  public void hideWindow (boolean animated) {
    tgx101ReleaseUnder();
    if (isHidden || tgx101StepHolding) { // (a step is up over it: the menu's own «hide after the choice» waits for the step)
      return;
    }
    if (tgx101CloseGuard != null) {
      Tgx101CloseGuard guard = tgx101CloseGuard;
      if (guard.holdClose(() -> {
        tgx101CloseGuard = null;
        hideWindow(animated);
      })) return;
    }

    isHidden = true;
    tgx101HideFrom = factor;
    tgx101CloseMenuUnder(); // closed before it finished coming in: the menu goes with it
    // TGx101: every frame while it goes (diagnostics builds; JANK doesn't see a popup's own window)
    org.thunderdog.challegram.Tgx101Diag.watchMainFrames("popup close", 500);
    if (tgx101StepPrev != null) { // a step: done — the window under goes too (its dim with it); cancelled — it comes back
      PopupLayout prev = tgx101StepPrev;
      tgx101StepPrev = null;
      prev.tgx101StepHolding = false;
      if (tgx101StepDone || prev.isDismissed) {
        prev.tgx101StepDone = true; // the whole chain goes: the window under a step done doesn't come back either
        prev.hideWindow(animated);
      } else {
        prev.tgx101ShowAgainAfterStep(animated);
      }
    }
    if (tgx101From != null) { // closed before it finished coming in: the menu goes with it
      PopupLayout from = tgx101From;
      tgx101From = null;
      from.hideWindow(false);
    }

    if (animated) {
      if (tgx101KeyboardBackAtOnce && getContext() instanceof BaseActivity) ((BaseActivity) getContext()).tgx101GiveKeyboardBackUnder(this);
      launchHideAnimation();
    } else {
      if (dismissListener != null) {
        dismissListener.onPopupDismissPrepare(this);
      }
      dismissWindow();
    }
  }

  // Animation

  @Override
  protected View getMeasureTarget () {
    return boundController != null ? boundController.getValue() : this;
  }

  private static final int ANIMATION_TYPE_NONE = -1;
  private static final int ANIMATION_TYPE_SIMPLE = 0;
  private static final int ANIMATION_TYPE_CUSTOM = 1;
  private static final int ANIMATION_TYPE_MORE_SCALE = 2;
  private static final int ANIMATION_TYPE_MORE_REVEAL = 3;

  private int animationType;
  private boolean revealAnimationLaunched, hideAnimationLaunched;
  private int currentHeight;

  private boolean hasCompletelyShown;

  // (user 2026-12-31 «из другого приложения… окна сменяются очень резко»; emulator frames: the rise's clock ran while the app
  // still drew its first frames and the sheet's avatars went to the GPU — of its 400 ms 3–6 frames were seen, a jump). The
  // sheet is first drawn in its place, unseen, and rises once the frames go evenly and the launch picture is gone
  private boolean tgx101WarmingUp;
  private static final long TGX101_WARM_MAX_MS = 200, TGX101_SPLASH_MAX_MS = 1000;

  private void tgx101WarmUpThenRise () {
    final View view = getContentChild();
    if (view == null) {
      animateRevealFactor(1f);
      return;
    }
    tgx101WarmingUp = true;
    view.setAlpha(.008f); // drawn, but not seen
    view.setTranslationY(0f);
    final long start = android.os.SystemClock.uptimeMillis();
    android.view.Choreographer.getInstance().postFrameCallback(new android.view.Choreographer.FrameCallback() {
      private long last;
      private int even;
      private long free; // since when nothing holds it

      @Override
      public void doFrame (long frameTimeNanos) {
        if (!tgx101WarmingUp) return;
        long now = android.os.SystemClock.uptimeMillis();
        even = last != 0 && now - last < 28 ? even + 1 : 0;
        last = now;
        boolean splash = getContext() instanceof BaseActivity && ((BaseActivity) getContext()).tgx101SplashUp();
        boolean held = (tgx101RiseHeld || splash) && now - start < TGX101_SPLASH_MAX_MS;
        if (held) free = 0; else if (free == 0) free = now;
        if (held || (even < 3 && now - free < TGX101_WARM_MAX_MS)) {
          invalidate();
          android.view.Choreographer.getInstance().postFrameCallback(this);
          return;
        }
        org.thunderdog.challegram.Tgx101Diag.mark("popup: rises after " + (now - start) + " ms, " + (now - free) + " ms free, even frames " + even);
        tgx101EndWarmUp();
        animateRevealFactor(1f);
      }
    });
  }

  private void tgx101EndWarmUp () {
    if (!tgx101WarmingUp) return;
    tgx101WarmingUp = false;
    View view = getContentChild();
    if (view != null) {
      view.setTranslationY(currentHeight * (1f - factor));
      view.setAlpha(1f);
    }
  }

  private static final android.view.animation.Interpolator TGX101_OUTSIDE_IN_CURVE = androidx.core.view.animation.PathInterpolatorCompat.create(.2f, 0f, 0f, 1f);

  private void launchRevealAnimation () {
    if (!revealAnimationLaunched) {
      revealAnimationLaunched = true;
      switch (animationType) {
        case ANIMATION_TYPE_SIMPLE: {
          if (tgx101StandsAtOnce) {
            setRevealFactor(1f);
            onCustomShowComplete();
            // two frames' time for the rows and the pictures already on the phone
            postDelayed(() -> UI.getContext(getContext()).tgx101ReleaseForShare("the share window stands"), 32);
          } else if (tgx101RealTimeIn) tgx101WarmUpThenRise(); else animateRevealFactor(1f);
          break;
        }
        case ANIMATION_TYPE_CUSTOM: {
          customAnimatorProvider.launchShowAnimation(this);
          break;
        }
        case ANIMATION_TYPE_MORE_SCALE:
        case ANIMATION_TYPE_MORE_REVEAL: {
          // the dim starts at alpha 0 and only sheets' animation ever raised it: a ⋮ menu had none at all
          backgroundView.animate().alpha(1f).setDuration(tgx101RealDuration(getContext(), MenuMoreWrap.REVEAL_DURATION)).setInterpolator(TGX101_IN_CURVE).start();
          Animator.AnimatorListener listener = new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd (Animator animation) {
              factor = 1f;
              onCustomShowComplete();
            }
          };

          MenuMoreWrapAbstract menuWrap = (MenuMoreWrapAbstract) getContentChild();

          if (menuWrap == null) {
            return;
          }

          if (animationType == ANIMATION_TYPE_MORE_SCALE) {
            if (menuWrap.getAnchorMode() == MenuMoreWrap.ANCHOR_MODE_CENTER) {
              final int itemsWidth = menuWrap.getItemsWidth();
              menuWrap.setPivotX(itemsWidth / 2f);
            }
            menuWrap.scaleIn(listener);
            return;
          }

          final boolean anchorRight = menuWrap.getAnchorMode() == MenuMoreWrap.ANCHOR_MODE_RIGHT;
          final int padding = Screen.dp(8f);
          final int itemsWidth = menuWrap.getItemsWidth();
          int cx = anchorRight != Lang.rtl() ? itemsWidth - padding : Screen.dp(17f);
          int cy = menuWrap.shouldPivotBottom() ? menuWrap.getItemsHeight() - padding : padding;

          if (animationType == ANIMATION_TYPE_MORE_REVEAL && Config.REVEAL_ANIMATION_AVAILABLE) {
            try {
              int newCx = Lang.rtl() ? (int) ((float) Screen.dp(49f) * .5f) : itemsWidth - (int) ((float) Screen.dp(49f) * .5f);
              int newCy = Size.getHeaderPortraitSize() / 2;
              if (menuWrap.shouldPivotBottom()) {
                newCy = menuWrap.getItemsHeight() - newCy;
              }
              Animator animator = android.view.ViewAnimationUtils.createCircularReveal(menuWrap, newCx, newCy, 0, menuWrap.getRevealRadius());
              animator.addListener(listener);
              animator.setInterpolator(MenuMoreWrap.REVEAL_INTERPOLATOR);
              animator.setDuration(tgx101RealDuration(getContext(), MenuMoreWrap.REVEAL_DURATION));
              animationType = ANIMATION_TYPE_MORE_REVEAL;
              cx = newCx;
              cy = newCy;

              menuWrap.setPivotX(cx);
              menuWrap.setPivotY(cy);

              animator.start();
              menuWrap.setAlpha(1f);
              return;
            } catch (Throwable t) {
              Log.w("Cannot create circular reveal", t);
            }
          }

          menuWrap.setAlpha(0f);
          menuWrap.setScaleX(MenuMoreWrap.START_SCALE);
          menuWrap.setScaleY(MenuMoreWrap.START_SCALE);

          menuWrap.setPivotX(cx);
          menuWrap.setPivotY(cy);

          animationType = ANIMATION_TYPE_MORE_SCALE;
          menuWrap.scaleIn(listener);


          break;
        }
      }
    }
  }

  public interface PopupHeightProvider {
    int getCurrentPopupHeight ();
  }

  private @Nullable PopupHeightProvider popupHeightProvider;

  public void setPopupHeightProvider (@Nullable PopupHeightProvider popupHeightProvider) {
    this.popupHeightProvider = popupHeightProvider;
  }

  private void launchHideAnimation () {
    if (!hideAnimationLaunched) {
      hideAnimationLaunched = true;

      if (boundController != null) {
        boundController.onPrepareToDismissPopup();
      }
      if (dismissListener != null) {
        dismissListener.onPopupDismissPrepare(this);
      }

      switch (animationType) {
        case ANIMATION_TYPE_SIMPLE: {
          if (tgx101WarmingUp) { // closed before it rose: nothing to slide away
            tgx101EndWarmUp();
            dismissWindow();
            break;
          }
          if (customAnimatorProvider != null) {
            animationType = ANIMATION_TYPE_CUSTOM;
            if (customAnimatorProvider.launchHideAnimation(this, animator)) {
              break;
            }
            animationType = ANIMATION_TYPE_SIMPLE;
          }
          if (popupHeightProvider != null) {
            currentHeight = popupHeightProvider.getCurrentPopupHeight();
          } else {
            View view = getContentChild();
            currentHeight = view != null ? view.getMeasuredHeight() : 0;
          }
          animateRevealFactor(0f);
          break;
        }
        case ANIMATION_TYPE_CUSTOM: {
          if (!customAnimatorProvider.launchHideAnimation(this, animator)) {
            if (popupHeightProvider != null) {
              currentHeight = popupHeightProvider.getCurrentPopupHeight();
            } else {
              View view = getContentChild();
              currentHeight = view != null ? view.getMeasuredHeight() : 0;
            }
            animationType = ANIMATION_TYPE_SIMPLE;
            animateRevealFactor(0f);
          }
          break;
        }
        case ANIMATION_TYPE_MORE_REVEAL:
        case ANIMATION_TYPE_MORE_SCALE: {
          hideMoreWrap();
          break;
        }
        case ANIMATION_TYPE_NONE: { // TGx101: views shown without animation used to never close
          dismissWindow();
          break;
        }
      }
    }
  }

  // TGx101 (user 2026-11-21 «во всех всплывающих меню затемнение должно быть таким же плавным, как и появление»): the
  // windows and their dim came in on a sharp decelerate — most of it in the first 50 ms, a flash — and went on an
  // accelerate that kept the screen dark and dropped it at the end in a frame. One soft curve each way for all of them
  public static final android.view.animation.Interpolator TGX101_IN_CURVE = androidx.core.view.animation.PathInterpolatorCompat.create(.2f, 0f, 0f, 1f);
  public static final android.view.animation.Interpolator TGX101_OUT_CURVE = androidx.core.view.animation.PathInterpolatorCompat.create(.4f, 0f, .2f, 1f);

  private static final long TGX101_OUT_MS = 220;

  /** (user 2026-12-31 «почему в одном месте так, в другом по-другому»): one clock and one curve of the dim for every menu that
   *  dims the screen — the messages', the held buttons', the small cards. At the speed the phone is set to */
  public static final long TGX101_MENU_IN_MS = 320, TGX101_MENU_OUT_MS = 220;
  /** slow at both ends: neither a flash nor a drop */
  public static final android.view.animation.Interpolator TGX101_DIM_CURVE = t -> t * t * (3f - 2f * t);

  /** (user 2026-12-24 «и даже крестиком… надо сделать всё плавно»): at 0.5× animations a window from below and its dim left in
   *  0.1 s, a jerk — it takes its 220 ms at any scale below 1. The duration to give an animation for that */
  public static long tgx101OutDuration (Context context) {
    return tgx101RealDuration(context, TGX101_OUT_MS);
  }

  /** the duration to give an animation so that it takes this long at 0.5× animations too */
  public static long tgx101RealDuration (Context context, long ms) {
    float scale = 1f;
    try { scale = android.provider.Settings.Global.getFloat(context.getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f); } catch (Throwable ignored) { }
    return scale > 0f && scale < 1f ? Math.round(ms / scale) : ms;
  }

  private static final int REVEAL_ANIMATOR = 0;
  private FactorAnimator animator;

  public void animateRevealFactor (float toFactor) {
    if (animator == null) {
      animator = new FactorAnimator(REVEAL_ANIMATOR, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, factor);
    }
    // TGx101 (user's video 2026-10-12 20:19 «сама анимация появления окна»): a sheet comes in softly — longer, easing
    // out — and leaves quicker, speeding up, instead of the same short 180 ms both ways
    if (animationType == ANIMATION_TYPE_SIMPLE) {
      boolean in = toFactor > factor;
      // exactly the official app's BottomSheet: in — 400 ms «ease out quint», out — 180 ms «ease out»
      animator.setInterpolator(in ? androidx.core.view.animation.PathInterpolatorCompat.create(.23f, 1f, .32f, 1f) : TGX101_OUT_CURVE);
      long duration = in ? 400l : tgx101OutDuration(getContext());
      if (in && tgx101RealTimeIn) {
        // (user 2026-12-19 «окно поделиться из внешнего приложения появляется не плавно»): at 0.5× animations its 400 ms
        // went in ~5 frames — this one keeps its time whatever the scale
        float scale = 1f;
        try { scale = android.provider.Settings.Global.getFloat(getContext().getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f); } catch (Throwable ignored) { }
        if (scale > 0f && scale < 1f) duration = Math.round(duration / scale);
        animator.setInterpolator(TGX101_OUTSIDE_IN_CURVE); // sets off softly: after another app the official quick start read as a jump
      }
      animator.setDuration(duration);
    }
    if (toFactor == 1f && needRevealStartDelay) {
      animator.setStartDelay(MenuMoreWrap.REVEAL_DURATION);
    } else {
      animator.setStartDelay(0);
    }
    animator.animateTo(toFactor);
  }

  public View getContentChild () {
    int count = getChildCount();
    for (int i = 0; i < count; i++) {
      View view = getChildAt(i);
      if (!(view instanceof BackgroundView)) {
        return view;
      }
    }
    return null;
  }

  private BackgroundView backgroundView;


  private boolean tgx101StrongDim;

  /** TGx101 (user 2026-11-29 «давай убирать затемнение при открытии окон… оставил бы только когда открывается всплывающее
   *  меню в чатах» → «только меню», «для всех»): only the message menu (and the hold menu, its twin) dims / blurs the screen
   *  behind it; the sheets, the ⋮ menus, the cards and the dialogs leave it as it is */
  private boolean tgx101KeepsDim () {
    return tgx101Background != null || tgx101ForceDim;
  }

  // (user 2026-12-01 11:53, 2026-12-02 «окно поделиться — с таким же затемнением, как после открытия всплывающего меню»): a window
  // that dims the screen as the message menu does, and keeps it under the next steps (send menu, schedule) till it goes
  private boolean tgx101ForceDim;

  public void tgx101SetKeepsDim () {
    tgx101ForceDim = true;
    tgx101StrongDim = true; // the same 40 % / 27 % as the menu
    if (backgroundView != null) backgroundView.invalidate();
  }

  /** TGx101 (user 2026-11-01 «чуть больше затемнения, как с другими всплывающими окнами»): the Material 3 windows dim the
   *  screen as the sheets do (55 % on a dark theme, 35 % on a light one), not the light dim of a menu */
  public void tgx101SetStrongDim (boolean strong) {
    this.tgx101StrongDim = strong;
  }

  /** TGx101 (user 2026-11-23 «зачем на одинаковых окнах разное затемнение?»): one dim for every window — the message
   *  menu, the sheets, the ⋮ menus and the cards in the middle — 55 % black on a dark theme, 35 % on a light one; going
   *  from one to the next, the screen keeps the same darkness */
  // (user 2026-11-27 «во время подъёма… задний экран чата должен светлеть в такт со свайпом»): a share of the dim, 1 — all
  private float tgx101DimScale = 1f;

  public void tgx101SetDimScale (float scale) {
    if (tgx101DimScale == scale) return;
    tgx101DimScale = scale;
    if (backgroundView != null) backgroundView.setAlpha(factor * scale);
    tgx101MoveDimUnder();
  }

  /** (user 2026-12-24 «затемнение вместе с движением»): the window is under a finger — 1 at its place, 0 off the screen. The
   *  dim and the blur keep this share; let go to close, they go on from it, not from the full dim */
  public void tgx101SetPullShare (float share) {
    share = Math.max(0f, Math.min(1f, share));
    tgx101SetDimScale(share);
    tgx101SetBlurFactor(factor * share);
  }

  /** (user 2026-11-27): the dim over the screen under the popup right now, as drawn */
  public int tgx101CurrentDim () {
    final int color = animationType == ANIMATION_TYPE_SIMPLE || tgx101StrongDim ? tgx101Dim() : ColorUtils.color((int) (255f * (Theme.getPopupOverlayAlpha())), 0);
    return ColorUtils.alphaColor(backgroundView != null ? backgroundView.getAlpha() : 0f, color);
  }

  public static int tgx101Dim () {
    // (user 2026-11-23, next to the reference: «затемнение не такое сильное, как у нас») 40 % dark, 27 % light (was 55 / 35)
    // (user 2026-12-16 «чего у нас так сильно экран темнеет… у них более симпатично», video: the screen 50 % darker under
    // our menu, 30–38 % under exteraGram's → «как в exteraGram»): 30 % dark, 20 % light, the same for every window after it
    return ColorUtils.color(Theme.isDark() ? 77 : 51, 0);
  }

  /** the dim beside the window, up to the screen's edges */
  void tgx101DrawSideDim (Canvas c, int left, int right, int width, int height) {
    if (backgroundView == null || backgroundView.getVisibility() != View.VISIBLE || !tgx101KeepsDim()) return;
    float alpha = backgroundView.getAlpha() * getAlpha();
    if (alpha <= 0f) return;
    int color = animationType == ANIMATION_TYPE_SIMPLE || tgx101StrongDim ? tgx101Dim() : ColorUtils.color((int) (255f * (Theme.getPopupOverlayAlpha())), 0);
    android.graphics.Paint paint = Paints.fillingPaint(ColorUtils.alphaColor(alpha, color));
    if (left > 0) c.drawRect(0, 0, left, height, paint);
    if (right < width) c.drawRect(right, 0, width, height, paint);
  }

  private class BackgroundView extends View {
    @Nullable org.thunderdog.challegram.ui.Tgx101MessageMenu.BlurDrawable tgx101Blur;

    public BackgroundView (Context context) {
      super(context);
      setAlpha(0f);
    }

    @Override
    public void setAlpha (float alpha) {
      super.setAlpha(alpha);
      if (PopupLayout.this.getLeft() > 0 && PopupLayout.this.getParent() instanceof View) ((View) PopupLayout.this.getParent()).invalidate(); // tgx101DrawSideDim
    }

    @Override
    public void draw (Canvas c) {
      super.draw(c);
      if (useStatusBar && tgx101KeepsDim()) {
        final int color = ColorUtils.color(animationType == ANIMATION_TYPE_SIMPLE ? 0 : (int) (255f * .3f), 0);
        c.drawRect(0, 0, getMeasuredWidth(), HeaderView.getTopOffset(), Paints.fillingPaint(color));
      }
    }

    @Override
    protected void onDraw (Canvas c) {
      if (!tgx101KeepsDim()) return; // (user 2026-11-29 «затемнение только когда открывается меню в чатах», «для всех»)
      if (tgx101Blur != null && (animationType == ANIMATION_TYPE_SIMPLE || tgx101StrongDim)) {
        tgx101Blur.setBounds(0, 0, getMeasuredWidth(), getMeasuredHeight());
        tgx101Blur.draw(c);
        return; // the dim is already in the picture
      }
      // TGx101: sheets dim like the official app's — 20 % black in any theme; other popups keep the theme's dim
      // (approved mockup «Окна выбора» А, user 2026-10-31 «всё сливается»): 20 % was not seen on a dark theme — 55 % there,
      // 35 % on a light one, so the sheet stands apart from the screen
      final int color = animationType == ANIMATION_TYPE_SIMPLE || tgx101StrongDim ? tgx101Dim() : ColorUtils.color((int) (255f * (Theme.getPopupOverlayAlpha())), 0);
      int offset = HeaderView.getTopOffset();
      if (useStatusBar && offset != 0) {
        c.drawRect(0, offset, getMeasuredWidth(), getMeasuredHeight(), Paints.fillingPaint(color));
      } else {
        c.drawColor(color);
      }
    }
  }

  private float factor;

  public void setRevealFactor (float factor) {
    if (this.factor != factor) {
      this.factor = factor;
      switch (animationType) {
        case ANIMATION_TYPE_SIMPLE: {
          View view = getContentChild();
          if (view != null) {
            view.setTranslationY(currentHeight * (1f - factor));
            // TGx101: the sheet shows itself at once and grows the last few percent, anchored to its bottom
            // (the official sheet only slides — no fade or growth)
          }
          break;
        }
      }
      backgroundView.setAlpha(factor * tgx101DimScale);
      if (animationType == ANIMATION_TYPE_SIMPLE || (animationType == ANIMATION_TYPE_CUSTOM && tgx101SystemBlur)) {
        tgx101SetBlurFactor(factor * tgx101DimScale);
      }
      tgx101UpdateHandoff(factor);
      tgx101MoveDimUnder();
    }
  }

  public void setHideBackground (boolean hide) {
    backgroundView.setVisibility(hide ? View.INVISIBLE : View.VISIBLE);
  }

  public boolean hadCompletelyShown () {
    return hasCompletelyShown;
  }

  public void onCustomShowComplete () {
    tgx101ReleaseUnder();
    hasCompletelyShown = true;
    if (!isHidden) tgx101CloseMenuUnder();
    UI.getContext(getContext()).notifyBackPressAvailabilityChanged(); // TGx101: «back» is ours while it is shown
    if (showListener != null) {
      showListener.onPopupCompletelyShown(this);
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case REVEAL_ANIMATOR: {
        setRevealFactor(factor);
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case REVEAL_ANIMATOR: {
        if (finalFactor == 0f) {
          dismissWindow();
        } else if (finalFactor == 1f) {
          onCustomShowComplete();
        }
        UI.getContext(getContext()).notifyBackPressAvailabilityChanged();
        break;
      }
    }
  }

  private boolean useStatusBar;

  public void addStatusBar () {
    useStatusBar = true;
  }

  private @Nullable TooltipOverlayView tooltipOverlayView;

  public TooltipOverlayView tooltipManager () {
    if (tooltipOverlayView == null) {
      tooltipOverlayView = new TooltipOverlayView(getContext());
      tooltipOverlayView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      tooltipOverlayView.setAvailabilityListener((overlayView, hasChildren) -> {
        if (hasChildren) {
          if (tooltipOverlayView.getParent() != null)
            return;
          addView(tooltipOverlayView);
        } else {
          removeView(tooltipOverlayView);
        }
      });
    }
    return tooltipOverlayView;
  }

  public final TooltipOverlayView.TooltipInfo showErrorTooltip (ViewController<?> context, View view, CharSequence text) {
    return showTooltip(context, view, R.drawable.baseline_error_24, text);
  }

  public final TooltipOverlayView.TooltipInfo showWarningTooltip (ViewController<?> context, View view, CharSequence text) {
    return showTooltip(context, view, R.drawable.baseline_warning_24, text);
  }

  public final TooltipOverlayView.TooltipInfo showInfoTooltip (ViewController<?> context, View view, CharSequence text) {
    return showTooltip(context, view, R.drawable.baseline_info_24, text);
  }

  public final TooltipOverlayView.TooltipInfo showTooltip (ViewController<?> context, View view, @DrawableRes int icon, CharSequence text) {
    return tooltipManager()
      .builder(view)
      .show(context, null, icon, text);
  }

  public static PopupLayout parentOf (View view) {
    ViewParent parent = view.getParent();
    while (parent != null && !(parent instanceof PopupLayout)) {
      parent = parent.getParent();
    }
    return (PopupLayout) parent;
  }

  // Drawing



  // We're going deeper: popups inside popups


}
