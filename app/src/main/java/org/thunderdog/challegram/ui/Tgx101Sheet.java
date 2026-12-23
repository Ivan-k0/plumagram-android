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

/**
 * TGx101 (user 2026-10-15 «свайпы сворачивания всплывающих окон — рабочие и плавные»): a bottom sheet that follows the
 * finger down and closes past a third of its height or on a quick flick (springs back otherwise); a tap outside closes
 * it; it rises above the keyboard. The content is any view; a scrolling list inside keeps its own scroll until it is
 * at the top.
 */
public final class Tgx101Sheet {
  private Tgx101Sheet () { }

  /** TGx101: the next sheet stands this many pixels higher (over the forward bar: the bar and the field stay in sight) */
  public static int tgx101NextLift;

  /** TGx101 (user 2026-12-19 «только маленький пузырь», mockup): the next sheet has no card of its own — its content
   *  brings its own card (see {@link #card}), so a preview can stand over it on the chat itself */
  public static boolean tgx101NextBare;

  /** the sheet's own look — tone, hairline, rounded corners — for a card inside a bare sheet */
  public static LinearLayout card (Context context) {
    LinearLayout card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(Theme.tgx101WindowColor());
    bg.setStroke(Math.max(1, Screen.dp(.5f)), Theme.tgx101WindowEdge(Theme.isDark()));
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
    final boolean bare = tgx101NextBare;
    tgx101NextBare = false;
    if (bare) {
      sheet.setPadding(0, 0, 0, 0);
    } else {
      sheet.setPadding(0, Screen.dp(10f), 0, Screen.dp(14f));
      GradientDrawable bg = new GradientDrawable();
      // (user 2026-11-29, variant В): a tone of its own, a hairline and a soft shadow — no dim under it any more
      bg.setColor(Theme.tgx101WindowColor());
      bg.setStroke(Math.max(1, Screen.dp(.5f)), Theme.tgx101WindowEdge(Theme.isDark()));
      bg.setCornerRadius(Screen.dp(22f));
      sheet.setBackground(bg);
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) sheet.setElevation(Screen.dp(10f));
    }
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

    final FrameLayout wrap = new FrameLayout(context);
    FrameLayout.LayoutParams sheetParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    sheetParams.leftMargin = sheetParams.rightMargin = sheetParams.bottomMargin = Screen.dp(8f);
    // (user 2026-12-16, the forward settings «как в макете»): a sheet may stand over a part of the screen it belongs to
    final int lift = tgx101NextLift;
    tgx101NextLift = 0;
    sheetParams.bottomMargin += lift;
    wrap.addView(sheet, sheetParams);
    final int topRoom = org.thunderdog.challegram.navigation.HeaderView.getTopOffset() + Screen.dp(8f); // never under the status bar
    // TGx101 (a user's screenshot 2026-11-10, three-button navigation: the bottom button of «Sync contacts» lay under the
    // buttons): the sheet sits in the activity's own window, drawn to the very bottom of the screen — it stands above the
    // system's navigation bar, whatever its kind and height, from the first frame
    wrap.setPadding(0, topRoom, 0, tgx101NavigationInset(c));
    wrap.setClickable(true);
    // (user 2026-11-05 «закрывалось тоже нормально»): the keyboard goes down together with the sheet, not after it is gone
    // TGx101 (user's video 2026-12-16 «закрывается рывком», frame by frame: the sheet was gone in ~50 ms and the blur under
    // it at once): the sheet goes down by itself, on the window's own out-curve, by exactly its way off the screen, while
    // the popup only fades what lies under it (its own move is 0 then). Back, a tap outside and a swipe all come here
    final boolean[] closing = {false};
    final Runnable close = () -> {
      if (popup.isWindowHidden() || closing[0]) return;
      closing[0] = true;
      View field = findInput(body);
      if (field != null && field.hasFocus()) org.thunderdog.challegram.tool.Keyboard.hide(field);
      if (lift > 0) {
        // (user's video 2026-12-19 «анимация ухода меню — плохо»: a sheet over the forward bar flew ~1000 px down over the
        // bar and the field in 220 ms): it sinks a little toward the bar it came from and fades
        // (emulator frames: on one curve the fade was over in ~65 ms) — the move eases out, the fade keeps it in sight
        // most of the way and takes it at the end
        sheet.setPivotX(sheet.getWidth() / 2f);
        sheet.setPivotY(sheet.getHeight());
        // (2026-12-19: the phone and the emulator run animations at 0.5× — the 220 ms went in ~60 ms) 260 ms in real time at
        // any animation scale; the dim lightens with it and the window goes after, not before
        final float fromY = sheet.getTranslationY();
        float animScale = 1f;
        try { animScale = android.provider.Settings.Global.getFloat(context.getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f); } catch (Throwable ignored) { }
        android.animation.ValueAnimator out = android.animation.ValueAnimator.ofFloat(0f, 1f);
        out.setDuration(animScale > 0f && animScale < 1f ? Math.round(260 / animScale) : 260);
        out.setInterpolator(new android.view.animation.LinearInterpolator());
        out.addUpdateListener(a -> {
          float f = (float) a.getAnimatedValue();
          float move = org.thunderdog.challegram.widget.PopupLayout.TGX101_OUT_CURVE.getInterpolation(f);
          sheet.setTranslationY(fromY + Screen.dp(28f) * move);
          sheet.setScaleX(1f - .04f * move);
          sheet.setScaleY(1f - .04f * move);
          sheet.setAlpha(1f - f * f);
          popup.tgx101SetDimScale(1f - move);
        });
        out.addListener(new android.animation.AnimatorListenerAdapter() {
          @Override
          public void onAnimationEnd (android.animation.Animator animation) {
            popup.hideWindow(false);
          }
        });
        out.start();
        return;
      } else {
        float way = wrap.getHeight() - sheet.getTop() - sheet.getTranslationY();
        sheet.animate().translationY(Math.max(way, sheet.getHeight() + Screen.dp(8f))).setDuration(220).setInterpolator(org.thunderdog.challegram.widget.PopupLayout.TGX101_OUT_CURVE).start();
      }
      popup.hideWindow(true);
    };
    sheet.closer = close;
    popup.setBackListener((fromTop, commit) -> {
      if (commit) close.run();
      return true;
    });
    wrap.setOnClickListener(v -> close.run()); // a tap outside only closes the sheet
    if (bare) body.setOnClickListener(v -> close.run()); // a bare sheet's empty room beside its cards is outside too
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
    final boolean hasInput = findInput(body) != null;
    final android.view.Window activityWindow = c.context().getWindow();
    final int previousSoftInput = activityWindow != null ? activityWindow.getAttributes().softInputMode : 0;
    if (hasInput && activityWindow != null) {
      activityWindow.setSoftInputMode((previousSoftInput & ~android.view.WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST) | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
    }
    final boolean[] imeFollowed = {false};
    final android.view.ViewTreeObserver.OnGlobalLayoutListener ime = () -> {
      if (wrap.getHeight() == 0 || imeFollowed[0]) return;
      int bottom = 0;
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        android.view.WindowInsets insets = wrap.getRootWindowInsets();
        if (insets != null) {
          // the keyboard or, without it, the system's navigation bar (gestures or three buttons)
          wrap.getLocationOnScreen(location);
          int coverTop = wrap.getRootView().getHeight() - insets.getInsets(android.view.WindowInsets.Type.ime() | android.view.WindowInsets.Type.navigationBars()).bottom;
          bottom = Math.max(0, location[1] + wrap.getHeight() - coverTop);
        }
      } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M && wrap.getRootWindowInsets() != null && !(wrap.findFocus() instanceof android.widget.EditText)) {
        wrap.getLocationOnScreen(location);
        int coverTop = wrap.getRootView().getHeight() - wrap.getRootWindowInsets().getSystemWindowInsetBottom();
        bottom = Math.max(0, location[1] + wrap.getHeight() - coverTop);
      } else if (wrap.findFocus() instanceof android.widget.EditText) {
        wrap.getWindowVisibleDisplayFrame(frame);
        wrap.getLocationOnScreen(location);
        bottom = Math.max(0, location[1] + wrap.getHeight() - frame.bottom);
      }
      // (user video 2026-10-16 09:01: the sheet jumped up and slid back while the keyboard came) — no jump: it rides up
      if (wrap.getPaddingBottom() != bottom && (imeTarget[0] != bottom)) {
        imeTarget[0] = bottom;
        if (imeAnimator[0] != null) imeAnimator[0].cancel();
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofInt(wrap.getPaddingBottom(), bottom);
        a.setDuration(200);
        a.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
        a.addUpdateListener(v -> wrap.setPadding(0, topRoom, 0, (int) v.getAnimatedValue()));
        imeAnimator[0] = a;
        a.start();
      }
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
            imeTarget[0] = bottom;
            if (wrap.getPaddingBottom() != bottom) wrap.setPadding(0, wrap.getPaddingTop(), 0, bottom);
          }
          return insets;
        }

        @Override
        public void onEnd (@androidx.annotation.NonNull android.view.WindowInsetsAnimation animation) {
          if ((animation.getTypeMask() & android.view.WindowInsets.Type.ime()) != 0) imeRiding[0] = false;
        }
      });
    }
    // TGx101 (user video 2026-11-12 13:18, the voice editor: «не плавная анимация выезда»): the listener measured the sheet's
    // place on screen while it was still sliding up — still low, it took itself for covered by the screen's bottom, rose
    // above its place in one frame and then slid back down for 250 ms. A sheet without a text field has its navigation
    // bar room from the first frame and needs no keyboard: it only slides
    if (hasInput) wrap.getViewTreeObserver().addOnGlobalLayoutListener(ime);
    wrap.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      @Override
      public void onViewAttachedToWindow (View v) { }

      @Override
      public void onViewDetachedFromWindow (View v) {
        v.getViewTreeObserver().removeGlobalOnLayoutListener(ime);
        v.removeOnAttachStateChangeListener(this);
      }
    });

    popup.setDismissListener(p -> {
      if (hasInput) {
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
    popup.setPopupHeightProvider(() -> closing[0] ? 0 : sheet.getHeight() + Screen.dp(8f) + lift + wrap.getPaddingBottom());
    popup.showSimplePopupView(wrap, sheet.getMeasuredHeight() + Screen.dp(8f) + lift + Screen.getNavigationBarHeight());
    Handle handle = new Handle(popup, body);
    handle.closer = close;
    return handle;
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
  public static final class DragSheet extends LinearLayout {
    PopupLayout popup;
    @Nullable Runnable closer;
    /** a sheet outside a popup (a window of its own): what a swipe away does */
    public @Nullable Runnable swipedAway;
    private final int touchSlop;
    private float downX, downY;
    private boolean dragging;
    private VelocityTracker velocity;

    public DragSheet (Context context) {
      super(context);
      touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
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
      if (velocity == null) velocity = VelocityTracker.obtain();
      velocity.addMovement(e);
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          downY = e.getRawY() - getTranslationY();
          return true;
        case MotionEvent.ACTION_MOVE: {
          float dy = e.getRawY() - downY;
          setTranslationY(dy > 0 ? dy : dy * .15f); // upward only a little give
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
            animate().translationY(0f).setDuration(180).setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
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
    v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 17f);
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
    row.setMinimumHeight(Screen.dp(52f));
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
    label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16f);
    label.setSingleLine(true);
    label.setEllipsize(android.text.TextUtils.TruncateAt.END);
    row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    if (value != null) {
      android.widget.TextView v = new android.widget.TextView(context);
      v.setText(value);
      v.setTextColor(Theme.textDecentColor());
      v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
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
