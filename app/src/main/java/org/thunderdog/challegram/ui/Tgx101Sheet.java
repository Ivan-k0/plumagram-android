/*
 * This file is a part of PlumaGram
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

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.Tgx101Morph;

/**
 * TGx101 (user 2026-10-15 «свайпы сворачивания всплывающих окон — рабочие и плавные»): a bottom sheet that follows the
 * finger down and closes past a third of its height or on a quick flick (springs back otherwise); a tap outside closes
 * it; it rises above the keyboard. The content is any view; a scrolling list inside keeps its own scroll until it is
 * at the top.
 */
public final class Tgx101Sheet {
  /**
   * Something that goes along with a view's own animation, frame by frame. ViewPropertyAnimator's listener is Android 4.4+
   * (lint, 2026-12-24: on 4.1–4.3 letting a sheet go closed the app); below, a timer of the same length does it.
   */
  static android.view.ViewPropertyAnimator tgx101OnFrame (android.view.ViewPropertyAnimator animator, @androidx.annotation.Nullable Runnable frame) {
    if (android.os.Build.VERSION.SDK_INT >= 19) {
      animator.setUpdateListener(frame != null ? a -> frame.run() : null);
    } else if (frame != null) {
      android.animation.ValueAnimator timer = android.animation.ValueAnimator.ofFloat(0f, 1f);
      timer.setDuration(animator.getDuration() + 32); // the last frame after the view has come to its place
      timer.addUpdateListener(a -> frame.run());
      timer.start();
    }
    return animator;
  }

  private Tgx101Sheet () { }

  /** TGx101: the next sheet is there to be typed in — its keyboard comes together with it, and it goes straight to its place over
   *  the keyboard (user 2027-01-01 «сначала одна часть, потом подъезжает другая. Так быть не должно»: it rose to the bottom of the
   *  screen, and 280 ms later the keyboard pushed it up again). Opened from a menu at the finger, it is the menu that turns into it */
  public static boolean tgx101NextTyped;
  private static int withOwnKeyboard;

  /** the keyboard on the screen came for a sheet: the screen under it stays as it is (its field rode up under the sheet) */
  public static boolean tgx101KeyboardIsSheets () {
    return withOwnKeyboard > 0;
  }

  private static @Nullable PopupLayout turning; // the menu whose choice opens a sheet right now // a menu is turning into the sheet being shown, see Handle.turnInto

  /** the sheet's own look — tone, hairline, rounded corners — for a card of a menu at the finger */
  public static LinearLayout card (Context context) {
    LinearLayout card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(Theme.tgx101WindowColor());
    bg.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(Theme.isDark()));
    bg.setCornerRadius(Screen.dp(16f));
    card.setBackground(bg);
    card.setPadding(0, Screen.dp(2f), 0, Screen.dp(2f));
    card.setClickable(true); // a tap between its rows stays in it
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
      card.setElevation(Screen.dp(10f));
      card.setClipToOutline(true);
    }
    return card;
  }

  public static final class Handle {
    public final PopupLayout popup;
    public final LinearLayout body;

    private Runnable closer;
    private boolean turns;

    /** (user 2027-01-01): what was chosen here opens a card — {@code card} of this menu turns into it, the rest melts.
     *  {@code open} shows a sheet to be typed in, see {@link #tgx101NextTyped}; with no such turn the menu goes by itself */
    public void turnInto (ViewGroup card, View row, Runnable open) {
      if (turns) Tgx101Morph.offerHeld(popup, card, Screen.dp(16f), Theme.tgx101WindowColor(), Tgx101Morph.titleOf(row), new Tgx101Morph.Stay() {
        @Override
        public void hide () {
          // over the keyboard the lower half of it has nothing to turn into — what comes is under the keyboard there
          if (popup.tgx101HasOwnWindow()) card.animate().alpha(0f).setDuration(PopupLayout.tgx101RealDuration(card.getContext(), 120)).start();
          else card.setAlpha(0f);
          for (int i = 0; i < body.getChildCount(); i++) {
            View v = body.getChildAt(i);
            if (v != card) v.animate().alpha(0f).setDuration(PopupLayout.tgx101RealDuration(v.getContext(), 120)).start();
          }
        }

        @Override
        public void coming () { }

        @Override
        public void back () { }

        @Override
        public void gone () {
          popup.hideWindow(false);
        }
      });
      turning = popup;
      open.run();
      turning = null;
      if (!Tgx101Morph.settle()) dismiss();
    }

    Handle (PopupLayout popup, LinearLayout body) {
      this.popup = popup;
      this.body = body;
    }

    public void dismiss () {
      if (popup.isWindowHidden()) return;
      if (closer != null) {
        closer.run();
      } else {
        popup.hideWindow(true);
      }
    }
  }

  /** the height of the system's navigation bar over the bottom of the activity's window (0 when it doesn't overlap) */
  static int tgx101NavigationInset (ViewController<?> c) {
    android.view.Window window = c.context().getWindow();
    View decor = window != null ? window.getDecorView() : null;
    if (decor == null || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) return 0;
    android.view.WindowInsets insets = decor.getRootWindowInsets();
    if (insets == null) return 0;
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
      return insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom;
    }
    return insets.getStableInsetBottom();
  }

  /** the keyboard or the navigation bar, whichever covers more of the window's bottom */
  static int tgx101KeyboardCover (ViewController<?> c) {
    final int bar = tgx101NavigationInset(c);
    android.view.Window window = c.context().getWindow();
    View decor = window != null ? window.getDecorView() : null;
    if (decor == null) return bar;
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
      android.view.WindowInsets insets = decor.getRootWindowInsets();
      return insets != null ? Math.max(bar, insets.getInsets(android.view.WindowInsets.Type.ime()).bottom) : bar;
    }
    android.graphics.Rect frame = new android.graphics.Rect();
    decor.getWindowVisibleDisplayFrame(frame);
    return Math.max(bar, decor.getHeight() - frame.bottom);
  }

  /** Where a view stands on the screen once whatever slides has come (2026-12-31, Android 8.1, frame by frame: a sheet with a
   *  field measured itself on its way up, rose above its place and crept back before the keyboard came) */
  private static void tgx101RestingLocation (View view, int[] location) {
    view.getLocationOnScreen(location);
    float moved = 0f;
    for (Object v = view; v instanceof View; v = ((View) v).getParent()) moved += ((View) v).getTranslationY();
    location[1] -= Math.round(moved);
  }

  private static boolean tgx101OverChatKeyboard (ViewController<?> c) {
    return c.context().tgx101InputToRestore() != null
      || (c.context().isKeyboardVisible() && c.context().getCurrentFocus() instanceof org.thunderdog.challegram.component.chat.InputView);
  }

  /** A sheet with a drag handle; {@code fill} adds content to its column before it is shown */
  public static Handle show (ViewController<?> c, @Nullable Runnable onDismiss, me.vkryl.core.lambda.RunnableData<LinearLayout> fill) {
    return show(c, onDismiss, fill, false);
  }

  /** {@code overBusy}: may open while the activity is busy, e.g. over the voice recording panel */
  public static Handle show (ViewController<?> c, @Nullable Runnable onDismiss, me.vkryl.core.lambda.RunnableData<LinearLayout> fill, boolean overBusy) {
    return show(c, onDismiss, fill, overBusy, null);
  }

  /** {@code footer}: rows under the scrolling part that always stay in sight (a «Done» button) — (user 2026-11-28 23:06
   *  «кнопка „Готово“ должна быть видна»: in a long sheet it scrolled out under the bottom) */
  public static Handle show (ViewController<?> c, @Nullable Runnable onDismiss, me.vkryl.core.lambda.RunnableData<LinearLayout> fill, boolean overBusy, @Nullable me.vkryl.core.lambda.RunnableData<LinearLayout> footer) {
    Context context = c.context();
    final PopupLayout popup = new PopupLayout(context);
    // above the status bar like the photo viewer: under it the sheet opened behind the viewer, unseen, and taps went
    // to the viewer (journal 2026-11-15 00:50: the timer tapped four times, four sheets, none seen)
    popup.setOverlayStatusBar(true);
    popup.tgx101AllowWhileBusy = overBusy;
    popup.init(true);
    popup.setNeedRootInsets();

    final DragSheet sheet = new DragSheet(context);
    sheet.setOrientation(LinearLayout.VERTICAL);
    final boolean typed = tgx101NextTyped;
    tgx101NextTyped = false;
    sheet.setPadding(0, Screen.dp(10f), 0, Screen.dp(14f));
    GradientDrawable bg = new GradientDrawable();
    // (user 2026-11-29, variant В): a tone of its own, a hairline and a soft shadow — no dim under it any more
    bg.setColor(Theme.tgx101WindowColor());
    bg.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(Theme.isDark()));
    bg.setCornerRadius(Screen.dp(22f));
    sheet.setBackground(bg);
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) sheet.setElevation(Screen.dp(10f));
    sheet.setClickable(true); // taps on the sheet stay in it

    // (user 2026-11-01 «убрать ручки везде»): no grip on top

    // the content scrolls when it is taller than ~¾ of the screen (many folders / tags)
    final LinearLayout footerView;
    if (footer != null) {
      footerView = new LinearLayout(context);
      footerView.setOrientation(LinearLayout.VERTICAL);
      footer.runWithData(footerView);
      footerView.measure(View.MeasureSpec.makeMeasureSpec(Screen.currentWidth() - Screen.dp(16f), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    } else {
      footerView = null;
    }
    final int fullBody = Math.round(Screen.currentHeight() * .72f) - (footerView != null ? footerView.getMeasuredHeight() : 0);
    android.widget.ScrollView scroll = new android.widget.ScrollView(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        // (user 2026-11-05, screenshot of the queue search «окно уехало вверх»): over the keyboard only what is left of the screen
        int room = MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED ? fullBody : Math.min(fullBody, MeasureSpec.getSize(heightMeasureSpec) - (footerView != null ? footerView.getMeasuredHeight() : 0));
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST));
      }
    };
    scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    scroll.setVerticalScrollBarEnabled(false);
    LinearLayout body = new LinearLayout(context);
    body.setOrientation(LinearLayout.VERTICAL);
    scroll.addView(body, new android.widget.ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    sheet.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    fill.runWithData(body);
    if (footerView != null) {
      sheet.addView(footerView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    final boolean[] closing = {false};
    final boolean knowsKeyboard = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R;
    // a menu that turns into this sheet; below Android 11 the keyboard's place isn't known beforehand, there it comes by itself
    final Tgx101Morph[] morph = {typed && turning != null && knowsKeyboard ? Tgx101Morph.take() : null};
    final FrameLayout wrap = !typed ? new FrameLayout(context) : new FrameLayout(context) {
      @Override
      public void setTranslationY (float translationY) {
        super.setTranslationY(morph[0] != null ? 0f : translationY); // the menu turns into the sheet: nothing rises from below
      }

      @Override
      protected void onLayout (boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        for (int i = 0; i < getChildCount(); i++) {
          View child = getChildAt(i);
          if (child == sheet) continue;
          // what flies between the menu and the sheet covers all of the window, the keyboard's room too
          child.measure(MeasureSpec.makeMeasureSpec(getWidth(), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(getHeight(), MeasureSpec.EXACTLY));
          child.layout(0, 0, getWidth(), getHeight());
        }
      }
    };
    FrameLayout.LayoutParams sheetParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    sheetParams.leftMargin = sheetParams.rightMargin = sheetParams.bottomMargin = Screen.dp(8f);
    wrap.addView(sheet, sheetParams);
    final int topRoom = org.thunderdog.challegram.navigation.HeaderView.getTopOffset() + Screen.dp(8f); // never under the status bar
    // TGx101 (a user's screenshot 2026-11-10, three-button navigation: the bottom button of «Sync contacts» lay under the
    // buttons): the sheet sits in the activity's own window, drawn to the very bottom of the screen — it stands above the
    // system's navigation bar, whatever its kind and height, from the first frame
    // (test 2026-12-25, «Папка и метки» in Saved Messages with the keyboard open: only its title was seen): a sheet without a
    // field opened over the chat's keyboard stands above it, as one with a field does
    final boolean aboveChatKeyboard = findInput(body) == null && tgx101OverChatKeyboard(c);
    // where the keyboard's top will be: the sheet to be typed in is there from the first frame, the keyboard rises under it
    final int[] awaited = {typed && knowsKeyboard && Tgx101MessageMenu.imeHeight(c.context()) == 0 ? org.thunderdog.challegram.tool.Keyboard.getSize() + tgx101NavigationInset(c) : 0}; // it is remembered without the system's bar under it
    final boolean ownKeyboard = awaited[0] > 0;
    wrap.setPadding(0, topRoom, 0, awaited[0] > 0 ? awaited[0] : typed || aboveChatKeyboard ? tgx101KeyboardCover(c) : tgx101NavigationInset(c));
    wrap.setClipToPadding(false); // going down, the sheet was cut above the system's bar: a strip of the chat showed under it
    wrap.setClickable(true);
    // (user 2026-11-05 «закрывалось тоже нормально»): the keyboard goes down together with the sheet, not after it is gone
    // TGx101 (user's video 2026-12-16 «закрывается рывком», frame by frame: the sheet was gone in ~50 ms and the blur under
    // it at once): the sheet goes down by itself, on the window's own out-curve, by exactly its way off the screen, while
    // the popup only fades what lies under it (its own move is 0 then). Back, a tap outside and a swipe all come here
    final boolean hasInput = findInput(body) != null;
    final boolean[] keepKeyboard = {false};
    final Runnable close = () -> {
      if (popup.isWindowHidden() || closing[0]) return;
      closing[0] = true;
      awaited[0] = 0;
      if (morph[0] != null) {
        morph[0].finish(); // closed on its way: from here on it is the sheet itself
        morph[0] = null;
      }
      View field = findInput(body);
      // (user 2026-12-25 «клавиатура почему-то спускается. Зачем?»): it was up in the chat before the sheet — it stays, from
      // the sheet's field straight back to the chat's
      final View chatInput = c.context().tgx101InputToRestore();
      if (chatInput != null && hasInput) {
        keepKeyboard[0] = true;
        org.thunderdog.challegram.tool.Keyboard.show(chatInput);
      } else if (field != null && field.hasFocus()) {
        org.thunderdog.challegram.tool.Keyboard.hide(field);
      }
      float way = wrap.getHeight() - sheet.getTop() - sheet.getTranslationY();
      // (user 2026-12-25 «окно с языком уходит плохо», frame by frame: gone in 4–5 frames): with the keyboard staying, the
      // way ends behind its upper edge — down to the screen's bottom, half of it was never seen and the rest was a rush
      final float ownWay = sheet.getHeight() + Screen.dp(8f);
      tgx101OnFrame(sheet.animate().translationY(keepKeyboard[0] || (aboveChatKeyboard && c.context().isKeyboardVisible()) ? ownWay : Math.max(way, ownWay)).setDuration(PopupLayout.tgx101OutDuration(context)).setInterpolator(org.thunderdog.challegram.widget.PopupLayout.TGX101_OUT_CURVE), null).start();
      popup.hideWindow(true);
    };
    sheet.closer = close;
    popup.setBackListener((fromTop, commit) -> {
      if (commit) close.run();
      return true;
    });
    wrap.setOnClickListener(v -> close.run()); // a tap outside only closes the sheet
    sheet.popup = popup;

    // above the keyboard (the sheet sits in the activity's own window)
    final android.graphics.Rect frame = new android.graphics.Rect();
    final int[] location = new int[2];
    // (test 2026-10-15: the visible-frame guess lifted a sheet with no field ~250 px off the bottom) — Android 11+ asks
    // the system for the keyboard itself; older ones only lift a sheet that has a focused text field
    final int[] imeTarget = {wrap.getPaddingBottom()};
    final android.animation.ValueAnimator[] imeAnimator = new android.animation.ValueAnimator[1];
    // a sheet with a text field: the screen under it doesn't pan up for the keyboard (that and the sheet's own rise made
    // a double jump); the sheet rises by itself. Put back when it closes, and its keyboard goes with it
    final android.view.Window activityWindow = c.context().getWindow();
    final int previousSoftInput = activityWindow != null ? activityWindow.getAttributes().softInputMode : 0;
    // Below Android 11 «adjust nothing» also hides where the keyboard is (test 2026-12-25, Android 8.1, a sheet over the chat's
    // keyboard; 2026-12-31, Android 4.2: any sheet with a field stayed under the keyboard, its buttons too): the mode stays there
    if (hasInput && knowsKeyboard && activityWindow != null) {
      activityWindow.setSoftInputMode((previousSoftInput & ~android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST) | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
    }
    final boolean[] imeFollowed = {false}, morphDone = {false};
    final android.view.ViewTreeObserver.OnGlobalLayoutListener ime = () -> {
      if (wrap.getHeight() == 0 || imeFollowed[0] || awaited[0] > 0) return;
      int bottom = 0;
      // (test 2026-12-25, Android 8.1: the languages' lower half lay under the chat's keyboard, which stays)
      final boolean overKeyboard = wrap.findFocus() instanceof android.widget.EditText || (c.context().isKeyboardVisible() && c.context().tgx101InputToRestore() != null);
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        android.view.WindowInsets insets = wrap.getRootWindowInsets();
        if (insets != null) {
          // the keyboard or, without it, the system's navigation bar (gestures or three buttons)
          wrap.getLocationOnScreen(location);
          int coverTop = wrap.getRootView().getHeight() - insets.getInsets(android.view.WindowInsets.Type.ime() | android.view.WindowInsets.Type.navigationBars()).bottom;
          bottom = Math.max(0, location[1] + wrap.getHeight() - coverTop);
        }
      } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M && wrap.getRootWindowInsets() != null && !overKeyboard) {
        tgx101RestingLocation(wrap, location);
        int coverTop = wrap.getRootView().getHeight() - wrap.getRootWindowInsets().getSystemWindowInsetBottom();
        bottom = Math.max(0, location[1] + wrap.getHeight() - coverTop);
      } else if (overKeyboard) {
        wrap.getWindowVisibleDisplayFrame(frame);
        tgx101RestingLocation(wrap, location);
        bottom = Math.max(0, location[1] + wrap.getHeight() - frame.bottom);
      }
      // (user video 2026-10-16 09:01: the sheet jumped up and slid back while the keyboard came) — no jump: it rides up
      if (wrap.getPaddingBottom() != bottom && (imeTarget[0] != bottom)) {
        imeTarget[0] = bottom;
        if (popup.tgx101RiseHeld) { // not seen yet: it will rise over the keyboard, already in its place
          wrap.setPadding(0, topRoom, 0, bottom);
          return;
        }
        if (imeAnimator[0] != null) imeAnimator[0].cancel();
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofInt(wrap.getPaddingBottom(), bottom);
        a.setDuration(200);
        a.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
        a.addUpdateListener(v -> wrap.setPadding(0, topRoom, 0, (int) v.getAnimatedValue()));
        imeAnimator[0] = a;
        a.start();
      }
    };
    // the keyboard has come (or never will): if its height isn't the one expected, the sheet glides the difference
    final Runnable settle = () -> {
      if (awaited[0] == 0 || closing[0]) return;
      if (morph[0] != null) {
        morphDone[0] = true; // once the menu has become the sheet
        return;
      }
      awaited[0] = 0;
      ime.onGlobalLayout();
    };
    // (user 2026-11-05, video of the music search «анимации…»): the sheet rose, stopped, and rose again as the keyboard came. On Android 11+
    // it now rides with the keyboard frame by frame; the layout listener above is left for older systems
    final boolean[] imeRiding = imeFollowed;
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && hasInput) {
      wrap.setWindowInsetsAnimationCallback(new android.view.WindowInsetsAnimation.Callback(android.view.WindowInsetsAnimation.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
        @Override
        public void onPrepare (@androidx.annotation.NonNull android.view.WindowInsetsAnimation animation) {
          if ((animation.getTypeMask() & android.view.WindowInsets.Type.ime()) != 0) {
            imeRiding[0] = true;
            if (imeAnimator[0] != null) imeAnimator[0].cancel();
          }
        }

        @androidx.annotation.NonNull
        @Override
        public android.view.WindowInsets onProgress (@androidx.annotation.NonNull android.view.WindowInsets insets, @androidx.annotation.NonNull java.util.List<android.view.WindowInsetsAnimation> running) {
          if (imeRiding[0] && wrap.getHeight() > 0) {
            wrap.getLocationOnScreen(location);
            int imeTop = wrap.getRootView().getHeight() - insets.getInsets(android.view.WindowInsets.Type.ime() | android.view.WindowInsets.Type.navigationBars()).bottom;
            int bottom = Math.max(0, location[1] + wrap.getHeight() - imeTop);
            bottom = Math.max(bottom, awaited[0]); // it already stands where the keyboard is going
            imeTarget[0] = bottom;
            if (wrap.getPaddingBottom() != bottom) wrap.setPadding(0, wrap.getPaddingTop(), 0, bottom);
          }
          return insets;
        }

        @Override
        public void onEnd (@androidx.annotation.NonNull android.view.WindowInsetsAnimation animation) {
          if ((animation.getTypeMask() & android.view.WindowInsets.Type.ime()) != 0) {
            imeRiding[0] = false;
            if (awaited[0] > 0 && Tgx101MessageMenu.imeHeight(c.context()) > 0) settle.run();
          }
        }
      });
    }
    // TGx101 (user video 2026-11-12 13:18, the voice editor: «не плавная анимация выезда»): the listener measured the sheet's
    // place on screen while it was still sliding up — still low, it took itself for covered by the screen's bottom, rose
    // above its place in one frame and then slid back down for 250 ms. A sheet without a text field has its navigation
    // bar room from the first frame and needs no keyboard: it only slides
    // the keyboard put away while the sheet is open: it comes down after it
    final android.view.ViewTreeObserver.OnGlobalLayoutListener follow = () -> {
      if (closing[0]) return;
      int bottom = tgx101KeyboardCover(c);
      if (imeTarget[0] == bottom) return;
      imeTarget[0] = bottom;
      if (imeAnimator[0] != null) imeAnimator[0].cancel();
      android.animation.ValueAnimator a = android.animation.ValueAnimator.ofInt(wrap.getPaddingBottom(), bottom);
      a.setDuration(200);
      a.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
      a.addUpdateListener(v -> wrap.setPadding(0, topRoom, 0, (int) v.getAnimatedValue()));
      imeAnimator[0] = a;
      a.start();
    };
    wrap.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      @Override
      public void onViewAttachedToWindow (View v) { // again, when it was hidden for a while (the passcode, a share from outside)
        if (hasInput) v.getViewTreeObserver().addOnGlobalLayoutListener(ime);
        if (aboveChatKeyboard) v.getViewTreeObserver().addOnGlobalLayoutListener(follow);
        if (ownKeyboard) withOwnKeyboard++;
      }

      @Override
      public void onViewDetachedFromWindow (View v) {
        v.getViewTreeObserver().removeGlobalOnLayoutListener(ime);
        v.getViewTreeObserver().removeGlobalOnLayoutListener(follow);
        if (ownKeyboard) withOwnKeyboard--;
      }
    });

    popup.setDismissListener(p -> {
      if (hasInput && keepKeyboard[0]) {
        if (activityWindow != null) activityWindow.setSoftInputMode(previousSoftInput);
      } else if (hasInput) {
        View field = findInput(body);
        if (field != null) org.thunderdog.challegram.tool.Keyboard.hide(field);
        // (user 2026-10-22 12:41 «закрываю действие — клавиатура остаётся»): swiped away, the field is already off its
        // window and has no token — hidden by the activity's own window then
        if (c.context().getWindow() != null) org.thunderdog.challegram.tool.Keyboard.hide(c.context().getWindow().getDecorView());
        if (activityWindow != null) activityWindow.setSoftInputMode(previousSoftInput);
        // (video 09:07) the focus went on to the screen's own field and its keyboard stayed — the screen keeps none
        View root = c.getValue();
        View focused = root != null ? root.findFocus() : null;
        if (focused instanceof android.widget.EditText) {
          focused.clearFocus();
          org.thunderdog.challegram.tool.Keyboard.hide(focused);
        }
      }
      if (onDismiss != null) onDismiss.run();
    });
    sheet.measure(View.MeasureSpec.makeMeasureSpec(Screen.currentWidth() - Screen.dp(16f), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(Screen.currentHeight(), View.MeasureSpec.AT_MOST));
    // TGx101 (user's video 2026-12-16, the forward settings «закрывается за один кадр»): going down, the popup moved the
    // whole full-screen wrap by its own height (~3000 px in 220 ms) — the sheet was off the screen in 1–2 frames. It goes
    // by the sheet's own height now, as it came in
    popup.setPopupHeightProvider(() -> closing[0] ? 0 : sheet.getHeight() + Screen.dp(8f) + wrap.getPaddingBottom());
    if (typed) {
      final android.widget.EditText input = findInput(body);
      if (!knowsKeyboard) popup.tgx101RealTimeIn = popup.tgx101RiseHeld = true; // it rises once the keyboard is in its place
      wrap.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
        @Override
        public boolean onPreDraw () {
          if (wrap.getHeight() == 0 || sheet.getHeight() == 0) return true;
          wrap.getViewTreeObserver().removeOnPreDrawListener(this);
          org.thunderdog.challegram.tool.Keyboard.show(input);
          if (morph[0] != null) {
            morph[0].keepCardFocused();
            final boolean started = morph[0].start(wrap, sheet, new android.graphics.Rect(), false, false, Screen.dp(22f), Theme.tgx101WindowColor(), null, () -> {
              morph[0] = null;
              if (morphDone[0]) settle.run();
            });
            if (!started) morph[0] = null;
          }
          return true;
        }
      });
      if (knowsKeyboard) {
        // no keyboard on the screen: a real one is connected. Without one it is only late (a busy phone): given up too early, the
        // sheet went down and up again
        final android.content.res.Configuration keys = context.getResources().getConfiguration();
        final boolean realKeyboard = keys.keyboard != android.content.res.Configuration.KEYBOARD_NOKEYS && keys.hardKeyboardHidden == android.content.res.Configuration.HARDKEYBOARDHIDDEN_NO;
        wrap.postDelayed(settle, realKeyboard ? 900 : 3000);
      } else {
        final long since = android.os.SystemClock.uptimeMillis();
        final Runnable[] look = new Runnable[1];
        look[0] = () -> {
          if (!c.context().isKeyboardVisible() && android.os.SystemClock.uptimeMillis() - since < 500) wrap.postDelayed(look[0], 30);
          else wrap.postDelayed(() -> popup.tgx101RiseHeld = false, 60); // laid out over it
        };
        wrap.postDelayed(look[0], 30);
      }
    }
    if (morph[0] != null) popup.tgx101TakeDimOver(turning);
    popup.showSimplePopupView(wrap, sheet.getMeasuredHeight() + Screen.dp(8f) + (typed ? wrap.getPaddingBottom() : Screen.getNavigationBarHeight()));
    Handle handle = new Handle(popup, body);
    handle.closer = close;
    return handle;
  }

  /** (user 2026-12-24 «почему оно не появляется поверх клавиатуры так же, как обычное всплывающее меню?»): the same content as
   *  a bare sheet, shown as the message menu is — next to the finger, over the keyboard, which stays under it. Over the
   *  forward bar there was too little room above the keyboard and the lower rows were cut off.
   *  @param touchY where the finger was, on the screen: it grows out of there
   *  @param bottomY where its bottom stands, on the screen (lower only when it has no room above) */
  public static Handle showAtFinger (ViewController<?> c, float touchY, float bottomY, boolean overKeyboard, @Nullable Runnable onDismiss, me.vkryl.core.lambda.RunnableData<LinearLayout> fill) {
    final Context context = c.context();
    final PopupLayout popup = new PopupLayout(context);
    popup.init(true);
    if (overKeyboard) popup.tgx101CoverNavigation();
    else popup.setNeedRootInsets(); // the emoji panel is a part of the activity's window: no window of its own needed
    popup.setOverlayStatusBar(true);

    final boolean systemBlur = overKeyboard && org.thunderdog.challegram.unsorted.Settings.instance().tgx101MenuBlur() && PopupLayout.tgx101SystemBlurAvailable(context);
    popup.tgx101SetSystemBlur(systemBlur);
    final android.graphics.drawable.Drawable background = systemBlur ? new android.graphics.drawable.ColorDrawable(0x33000000) : Tgx101MessageMenu.blurredBackground(c);
    background.setAlpha(0);
    popup.tgx101Background = background;

    final FrameLayout root = new FrameLayout(context);
    root.setBackground(background);
    root.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    final int minTop = Screen.getStatusBarHeight() + Screen.dp(24f);
    final int bottomMargin = Screen.dp(24f) + tgx101NavigationInset(c);
    final LinearLayout body = new LinearLayout(context);
    body.setOrientation(LinearLayout.VERTICAL);
    final int shadow = Screen.dp(12f); // the cards' shadows aren't cut by the scroll's edges
    final android.widget.ScrollView scroll = new android.widget.ScrollView(context);
    scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    scroll.setVerticalScrollBarEnabled(false);
    scroll.setClipToPadding(false);
    scroll.setPadding(Screen.dp(8f), shadow, Screen.dp(8f), shadow);
    scroll.addView(body, new android.widget.ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    fill.runWithData(body);
    FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    params.topMargin = minTop - shadow;
    params.bottomMargin = bottomMargin - shadow;
    root.addView(scroll, params);

    final boolean[] closing = {false};
    final android.animation.ValueAnimator fadeIn = android.animation.ValueAnimator.ofInt(0, 255);
    final Runnable close = () -> {
      if (popup.isWindowHidden() || closing[0]) return;
      closing[0] = true;
      fadeIn.cancel();
      final int from = (Integer) fadeIn.getAnimatedValue(); // a plain colour tells its alpha times its own: the dim leapt from 255 to 102 in a frame
      // goes as the message menu does: the dim and the menu together, on one curve
      final android.view.animation.Interpolator curve = PopupLayout.TGX101_DIM_CURVE;
      android.animation.ValueAnimator out = android.animation.ValueAnimator.ofInt(from, 0);
      out.setDuration(PopupLayout.TGX101_MENU_OUT_MS);
      out.setInterpolator(curve);
      out.addUpdateListener(a -> {
        background.setAlpha((int) a.getAnimatedValue());
        popup.tgx101SetBlurFactor((int) a.getAnimatedValue() / 255f);
      });
      out.addListener(new android.animation.AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd (android.animation.Animator animation) {
          popup.hideWindow(false);
        }
      });
      scroll.animate().cancel();
      scroll.animate().alpha(0f).scaleX(.94f).scaleY(.94f).setDuration(PopupLayout.TGX101_MENU_OUT_MS).setInterpolator(curve).start();
      out.start();
    };
    popup.setBackListener((fromTop, commit) -> {
      if (commit) close.run();
      return true;
    });
    root.setOnClickListener(v -> close.run());
    body.setOnClickListener(v -> close.run()); // the free room beside the cards
    tgx101GuardGaps(body);

    fadeIn.setDuration(Tgx101MessageMenu.ENTER_MS);
    fadeIn.setInterpolator(PopupLayout.TGX101_DIM_CURVE);
    fadeIn.addUpdateListener(a -> {
      background.setAlpha((int) a.getAnimatedValue());
      popup.tgx101SetBlurFactor((int) a.getAnimatedValue() / 255f);
    });
    fadeIn.start();
    scroll.setAlpha(0f);
    scroll.setScaleX(.8f);
    scroll.setScaleY(.8f);
    scroll.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
      @Override
      public void onLayoutChange (View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
        v.removeOnLayoutChangeListener(this);
        int[] at = new int[2];
        root.getLocationOnScreen(at);
        int want = Math.round(bottomY) - at[1] - (v.getHeight() - shadow);
        int top = Math.max(minTop - shadow, Math.min(v.getTop(), want));
        v.setTranslationY(top - v.getTop());
        v.setPivotX(org.thunderdog.challegram.unsorted.Settings.instance().isTgx101MessageMenuLeftHand() ? Screen.dp(12f) : v.getWidth() - Screen.dp(12f));
        v.setPivotY(Math.max(0f, Math.min(v.getHeight(), touchY - at[1] - top)));
        v.post(() -> {
          if (!closing[0]) v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(Tgx101MessageMenu.ENTER_MS).setInterpolator(Tgx101MessageMenu.ENTER).withEndAction(() -> {
            // (journal 2027-01-01 «still opening after 10815 ms — closed»): never told it had come, it was thrown out as stuck by
            // the first tap on its rows, the dim at once
            if (!closing[0] && !popup.isWindowHidden()) popup.onCustomShowComplete();
          }).start();
        });
      }
    });
    popup.setDismissListener(p -> {
      if (onDismiss != null) onDismiss.run();
    });
    popup.showNonAnimatedView(root);
    Handle handle = new Handle(popup, body);
    handle.closer = close;
    handle.turns = true;
    return handle;
  }

  /** (user 2026-12-24 «эта щель не должна быть кликабельна — случайно попадёшь, чтобы нельзя было сбить меню»): the room
   *  between the pieces of a menu is a part of it — a tap there does nothing. Beside them it closes the menu, as before */
  static void tgx101GuardGaps (LinearLayout column) {
    final boolean[] inGap = {false};
    column.setOnTouchListener((v, e) -> {
      if (e.getActionMasked() == MotionEvent.ACTION_DOWN) inGap[0] = tgx101InGap(column, e.getX(), e.getY());
      return inGap[0];
    });
  }

  private static boolean tgx101InGap (LinearLayout column, float x, float y) {
    View above = null;
    for (int i = 0; i < column.getChildCount(); i++) {
      View child = column.getChildAt(i);
      if (child.getVisibility() != View.VISIBLE || child.getHeight() == 0) continue;
      if (above != null && y >= above.getBottom() && y <= child.getTop()) {
        // by the narrower of the two (a bubble's line takes the whole width), and a little past its corners
        return x >= Math.max(above.getLeft(), child.getLeft()) - Screen.dp(20f) && x <= Math.min(above.getRight(), child.getRight()) + Screen.dp(20f);
      }
      above = child;
    }
    return false;
  }

  private static @Nullable android.widget.EditText findInput (View v) {
    if (v instanceof android.widget.EditText) return (android.widget.EditText) v;
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        android.widget.EditText e = findInput(g.getChildAt(i));
        if (e != null) return e;
      }
    }
    return null;
  }

  /** The column that follows the finger */
  /** How much of a sheet at the bottom of its room is still on the screen: 1 at its place, 0 gone */
  public static float tgx101Share (View sheet) {
    View room = (View) sheet.getParent();
    float way = room != null ? room.getHeight() - sheet.getTop() : 0f;
    return way > 0f ? Math.max(0f, Math.min(1f, 1f - Math.max(0f, sheet.getTranslationY()) / way)) : 1f;
  }

  /** A card at the bottom of {@code wrap} that a swipe down closes. (user 2026-12-24 «затемнение вместе с движением»): the dim
   *  goes with the finger; closing, the card goes its own height — with none told, the popup moved the wrap by the whole
   *  screen: the card was gone in a frame or two while the dim stayed on. The card takes the finger from its rows too
   *  (night run 2026-12-24: only the title and the gaps could be pulled, a list of choices did not move at all) */
  static void tgx101SwipeCloses (PopupLayout popup, FrameLayout wrap, DragSheet card, @Nullable Runnable onSwipe) {
    card.popup = popup;
    card.upGive = 0f;
    if (onSwipe != null) card.closer = () -> {
      if (popup.isWindowHidden()) return;
      onSwipe.run();
      popup.hideWindow(true);
    };
    popup.setPopupHeightProvider(() -> Math.max(0, Math.round(wrap.getHeight() - card.getTop() - card.getTranslationY())));
  }

  public static final class DragSheet extends LinearLayout {
    public PopupLayout popup;
    /** how much it gives upward; 0 for one that stands on the bottom edge: a gap would open under it */
    public float upGive = .15f;
    @Nullable Runnable closer;
    /** a sheet outside a popup (a window of its own): what a swipe away does */
    public @Nullable Runnable swipedAway;
    /** a sheet outside a popup: its own dim under it, goes with the finger */
    public @Nullable View dim;
    private final int touchSlop;
    private float downX, downY;
    private boolean dragging;
    /** a card in its place, not a sheet: a swipe doesn't move it */
    public boolean still;
    private VelocityTracker velocity;

    public DragSheet (Context context) {
      super(context);
      touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    private void pulled () {
      float share = tgx101Share(this);
      if (popup != null) popup.tgx101SetPullShare(share);
      else if (dim != null) dim.setAlpha(share);
    }

    private boolean childScrolledDown (View v, float x, float y) {
      if (!(v instanceof ViewGroup)) return false;
      ViewGroup g = (ViewGroup) v;
      for (int i = g.getChildCount() - 1; i >= 0; i--) {
        View child = g.getChildAt(i);
        if (x >= child.getLeft() && x < child.getRight() && y >= child.getTop() && y < child.getBottom()) {
          if (child.canScrollVertically(-1)) return true;
          return childScrolledDown(child, x - child.getLeft(), y - child.getTop());
        }
      }
      return false;
    }

    @Override
    public boolean onInterceptTouchEvent (MotionEvent e) {
      if (still) return false;
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          downX = e.getRawX();
          downY = e.getRawY();
          dragging = false;
          animate().cancel();
          break;
        case MotionEvent.ACTION_MOVE: {
          float dy = e.getRawY() - downY, dx = e.getRawX() - downX;
          if (dy > touchSlop && dy > Math.abs(dx) && !childScrolledDown(this, e.getX(), e.getY())) {
            dragging = true;
            downY = e.getRawY() - getTranslationY();
            return true;
          }
          break;
        }
      }
      return false;
    }

    @Override
    public boolean onTouchEvent (MotionEvent e) {
      if (still) return super.onTouchEvent(e);
      if (velocity == null) velocity = VelocityTracker.obtain();
      velocity.addMovement(e);
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          downY = e.getRawY() - getTranslationY();
          return true;
        case MotionEvent.ACTION_MOVE: {
          float dy = e.getRawY() - downY;
          setTranslationY(dy > 0 ? dy : dy * upGive); // upward only a little give
          pulled();
          return true;
        }
        case MotionEvent.ACTION_UP:
        case MotionEvent.ACTION_CANCEL: {
          velocity.computeCurrentVelocity(1000);
          float vy = velocity.getYVelocity();
          velocity.recycle();
          velocity = null;
          dragging = false;
          if (getTranslationY() > getHeight() / 3f || vy > Screen.dp(900f)) {
            if (closer != null) closer.run(); else if (popup != null) popup.hideWindow(true);
            else if (swipedAway != null) swipedAway.run();
          } else {
            tgx101OnFrame(animate().translationY(0f).setDuration(180).setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)), this::pulled).start();
          }
          return true;
        }
      }
      return super.onTouchEvent(e);
    }
  }

  // Small builders for sheet rows

  public static android.widget.TextView title (Context context, CharSequence text) {
    android.widget.TextView v = new android.widget.TextView(context);
    v.setText(text);
    v.setTextColor(Theme.textAccentColor());
    org.thunderdog.challegram.unsorted.Settings.tgx101MenuText(v, 17f);
    v.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    v.setPadding(Screen.dp(20f), Screen.dp(4f), Screen.dp(20f), Screen.dp(8f));
    return v;
  }

  /** (user 2026-12-22 «непонятно, кнопка или просто текст»): a row that opens something, on a plate of its own and with an arrow */
  public static View button (Context context, CharSequence text, @Nullable CharSequence value, View.OnClickListener click) {
    LinearLayout row = (LinearLayout) row(context, 0, 0, text, value, false, click);
    row.setPadding(Screen.dp(16f), 0, Screen.dp(10f), 0);
    android.widget.ImageView arrow = new android.widget.ImageView(context);
    arrow.setImageResource(org.thunderdog.challegram.R.drawable.round_keyboard_arrow_right_24);
    arrow.setColorFilter(Theme.getColor(org.thunderdog.challegram.theme.ColorId.icon));
    LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f));
    ap.leftMargin = Screen.dp(6f);
    row.addView(arrow, ap);
    android.widget.FrameLayout plate = new android.widget.FrameLayout(context);
    plate.setPadding(Screen.dp(20f), Screen.dp(8f), Screen.dp(20f), Screen.dp(8f));
    android.widget.FrameLayout fill = new android.widget.FrameLayout(context);
    GradientDrawable d = new GradientDrawable();
    d.setColor(me.vkryl.core.ColorUtils.alphaColor(.1f, Theme.textAccentColor()));
    d.setCornerRadius(Screen.dp(14f));
    fill.setBackground(d);
    fill.addView(row, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    plate.addView(fill, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return plate;
  }

  /** A full-width row: optional colour square or icon, text, optional value on the right */
  public static View row (Context context, int iconRes, int swatch, CharSequence text, @Nullable CharSequence value, boolean selected, View.OnClickListener click) {
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(20f), 0, Screen.dp(20f), 0);
    row.setMinimumHeight(org.thunderdog.challegram.unsorted.Settings.tgx101MenuRow(52f));
    org.thunderdog.challegram.tool.Views.setClickable(row);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(row);
    row.setOnClickListener(click);
    if (swatch != 0) {
      View sq = new View(context);
      GradientDrawable d = new GradientDrawable();
      d.setColor(swatch);
      d.setCornerRadius(Screen.dp(9f));
      sq.setBackground(d);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f));
      p.rightMargin = Screen.dp(14f);
      row.addView(sq, p);
    } else if (iconRes != 0) {
      android.widget.ImageView icon = new android.widget.ImageView(context);
      icon.setImageResource(org.thunderdog.challegram.ui.Tgx101MessageMenu.outlined(iconRes));
      icon.setColorFilter(Theme.getColor(org.thunderdog.challegram.theme.ColorId.icon));
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f));
      p.rightMargin = Screen.dp(18f);
      row.addView(icon, p);
    }
    android.widget.TextView label = new org.thunderdog.challegram.widget.EmojiTextView(context); // reactions in the app's emoji
    label.setText(text);
    label.setTextColor(Theme.textAccentColor());
    label.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular()); // the app's font, not the system's
    label.setSingleLine(true);
    label.setEllipsize(android.text.TextUtils.TruncateAt.END);
    org.thunderdog.challegram.unsorted.Settings.tgx101StyleRow(label, 16f); // with the font, as the menus (user 2026-12-24)
    row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    if (value != null) {
      android.widget.TextView v = new android.widget.TextView(context);
      v.setText(value);
      v.setTextColor(Theme.textDecentColor());
      v.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
      org.thunderdog.challegram.unsorted.Settings.tgx101MenuText(v, 14f);
      row.addView(v);
    }
    if (selected) {
      android.widget.ImageView check = new android.widget.ImageView(context);
      check.setImageResource(org.thunderdog.challegram.R.drawable.baseline_check_24);
      check.setColorFilter(Theme.getColor(org.thunderdog.challegram.theme.ColorId.textLink));
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Screen.dp(22f), Screen.dp(22f));
      p.leftMargin = Screen.dp(10f);
      row.addView(check, p);
    }
    return row;
  }
}
