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
 */
package org.thunderdog.challegram.navigation;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.OptionDelegate;
import org.thunderdog.challegram.widget.PopupLayout;

import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-11-20, two screenshots «сделать короче, как наше всплывающее меню в чатах, и снизу под пальцем»):
 * the options windows opened by a press (a hold on a profile row, a tap on a settings row…) are a small card at the finger,
 * as wide as its items, under the finger (above it when there is no room), growing out of the touch point.
 * <p>
 * Left as they were: questions with «Cancel» and choices with «✓» (the Material 3 windows, {@link Tgx101M3Sheets}),
 * windows with a long explanation, a coloured subtitle row, and windows opened with no finger on the screen.
 */
public final class Tgx101CompactMenu {
  public static final boolean ENABLED = true;

  /** a longer text above the items is an explanation: it keeps the wide card from the bottom */
  private static final int MAX_INFO_LENGTH = 140;
  /** the menu opens at the finger only if the finger touched the screen this recently */
  private static final long TOUCH_FRESH_MS = 900;

  private Tgx101CompactMenu () { }

  // TGx101 (user 2026-12-09, mockup «Короткое меню чата», variant «А»): the next menu keeps the items with these ids
  // under its «More» row — a darker card inside the card that slides open downwards from under «More» and folds back
  private static int nextMoreId;
  private static int[] nextMoreGroup;

  public static void setNextMoreGroup (int moreId, int[] groupIds) {
    nextMoreId = moreId;
    nextMoreGroup = groupIds;
  }

  // TGx101 (user 2026-12-09 «удалить, выбрать и предпросмотр вынеси в отдельные кнопки снизу»): the next menu shows the
  // items with these ids as a row of icon buttons under its rows
  private static int[] nextBottomRow;

  public static void setNextBottomRow (int[] ids) {
    nextBottomRow = ids;
  }

  // The last touch of any window of the app, see BaseActivity.tgx101TrackFinger

  private static float downRawX = -1, downRawY = -1;
  private static long downAt, upAt;
  private static boolean fingerDown;

  // TGx101 (user 2026-12-09 «не забудь, что по удержанию меню работает: зажал и веду палец — могу выбрать ту или иную
  // кнопку»): the finger that opened the card can slide onto a button and lift there to press it
  private static java.lang.ref.WeakReference<SlideTarget> slide;
  private static boolean slideArmed;

  private static final class SlideTarget {
    final PopupLayout popup;
    final java.util.List<View> targets = new java.util.ArrayList<>();
    View pressed;

    final Highlight highlight;

    SlideTarget (PopupLayout popup, Highlight highlight) {
      this.popup = popup;
      this.highlight = highlight;
    }

    View hit (float rawX, float rawY) {
      int[] loc = new int[2];
      for (View v : targets) {
        if (!v.isShown() || v.getAlpha() < .5f || v.getWidth() == 0) continue;
        v.getLocationOnScreen(loc);
        if (rawX >= loc[0] && rawX < loc[0] + v.getWidth() && rawY >= loc[1] && rawY < loc[1] + v.getHeight()) {
          // a row of the «More» fold counts only where the fold shows it
          View p = (View) v.getParent();
          while (p != null && !(p instanceof MoreFold)) p = p.getParent() instanceof View ? (View) p.getParent() : null;
          if (p != null) {
            int[] pl = new int[2];
            p.getLocationOnScreen(pl);
            if (rawY >= pl[1] + p.getHeight()) continue;
          }
          return v;
        }
      }
      return null;
    }

    void press (@Nullable View v) {
      if (pressed == v) return;
      if (pressed != null) pressed.setPressed(false);
      pressed = v;
      if (v instanceof android.widget.ImageView) {
        highlight.hide();
        v.setPressed(true); // a button of the bottom row: its own bubble darkens
      } else if (v != null) {
        highlight.moveTo(v);
      } else {
        highlight.hide();
      }
      if (v != null) org.thunderdog.challegram.tool.Tgx101Haptics.feedback(v, android.view.HapticFeedbackConstants.CLOCK_TICK);
    }
  }

  public static void onTouch (android.view.MotionEvent e) {
    SlideTarget st = slide != null ? slide.get() : null;
    if (st != null && (st.popup.isWindowHidden() || e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN)) {
      st.press(null);
      slide = null;
      st = null;
    }
    if (st != null) {
      switch (e.getActionMasked()) {
        case android.view.MotionEvent.ACTION_MOVE: {
          if (!slideArmed && Math.hypot(e.getRawX() - downRawX, e.getRawY() - downRawY) > Screen.getTouchSlop()) slideArmed = true;
          if (slideArmed) st.press(st.hit(e.getRawX(), e.getRawY()));
          break;
        }
        case android.view.MotionEvent.ACTION_UP: {
          View v = slideArmed ? st.hit(e.getRawX(), e.getRawY()) : null;
          st.press(null);
          slide = null;
          if (v != null) v.performClick();
          break;
        }
        case android.view.MotionEvent.ACTION_CANCEL:
          st.press(null);
          slide = null;
          break;
      }
    }
    switch (e.getActionMasked()) {
      case android.view.MotionEvent.ACTION_DOWN:
        downRawX = e.getRawX();
        downRawY = e.getRawY();
        downAt = SystemClock.uptimeMillis();
        fingerDown = true;
        break;
      case android.view.MotionEvent.ACTION_UP:
      case android.view.MotionEvent.ACTION_CANCEL:
        fingerDown = false;
        upAt = SystemClock.uptimeMillis();
        break;
    }
  }

  private static boolean touchFresh () {
    if (downRawX < 0 || downAt == 0) return false;
    long now = SystemClock.uptimeMillis();
    return fingerDown ? now - downAt < 5000 : now - upAt < TOUCH_FRESH_MS;
  }

  /** The compact card for these options, or null when they keep the wide card */
  public static @Nullable PopupLayout show (ViewController<?> controller, ViewController.Options options, @Nullable OptionDelegate delegate, @Nullable ThemeDelegate forcedTheme) {
    final int moreId = nextMoreId;
    final int[] moreGroup = nextMoreGroup;
    final int[] bottomRow = nextBottomRow;
    nextMoreId = 0;
    nextMoreGroup = null;
    nextBottomRow = null;
    pendingBottomRow = bottomRow;
    PopupLayout result = showImpl(controller, options, delegate, forcedTheme, moreId, moreGroup);
    pendingBottomRow = null;
    if (result == null && moreGroup != null) {
      // the wide card shows everything as one list: «More» and its items stay plain rows there
    }
    return result;
  }

  private static int[] pendingBottomRow;

  private static @Nullable PopupLayout showImpl (ViewController<?> controller, ViewController.Options options, @Nullable OptionDelegate delegate, @Nullable ThemeDelegate forcedTheme, int moreId, @Nullable int[] moreGroup) {
    if (!ENABLED || options.tgx101Wide || options.subtitle != null || options.items == null || options.items.length == 0) return null;
    if (options.info != null && options.info.length() > MAX_INFO_LENGTH) return null;
    int realItems = 0;
    for (ViewController.OptionItem item : options.items) {
      if (item == null) return null;
      if (item != ViewController.OptionItem.SEPARATOR) {
        if (item.name == null) return null;
        realItems++;
      }
    }
    if (realItems == 0) return null;
    if (!touchFresh()) {
      Tgx101Diag.mark("compact menu: no fresh touch — the wide card (" + realItems + " items)");
      return null;
    }
    return build(controller, options, delegate, forcedTheme, downRawX, downRawY, moreId, moreGroup);
  }

  private static int color (@Nullable ThemeDelegate forcedTheme, int colorId) {
    return forcedTheme != null ? forcedTheme.getColor(colorId) : Theme.getColor(colorId);
  }

  private static boolean isDark (@Nullable ThemeDelegate forcedTheme) {
    return forcedTheme != null ? forcedTheme.isDark() : Theme.isDark();
  }

  private static PopupLayout build (ViewController<?> controller, ViewController.Options options, @Nullable OptionDelegate delegate, @Nullable ThemeDelegate forcedTheme, float touchRawX, float touchRawY, int moreId, @Nullable int[] moreGroup) {
    Context context = controller.context();
    final PopupLayout popup = new PopupLayout(context);
    popup.setTag(controller);
    popup.init(true);
    popup.setDismissOtherPopUps(!options.ignoreOtherPopUps);
    popup.setNeedFullScreen(true);
    popup.tgx101AllowWhileBusy = true;
    popup.tgx101SetStrongDim(true); // (user 2026-11-28 «затемнение бери поменьше»): one dim with the other windows, 40 % // as the wide card: it may open while the screen is still settling
    if (delegate != null) popup.setDisableCancelOnTouchDown(delegate.disableCancelOnTouchdown());

    View.OnClickListener onClick = v -> {
      // (user 2026-12-09 recording «окошко „Удалить“… мигает очень резко»): a window opened by the choice steps over
      // this one — the card fades under it and the dim stays, instead of one window blinking out as the other pops in
      PopupLayout.tgx101SetStepSource(popup);
      try {
        if (delegate != null) {
          if (delegate.onOptionItemPressed(v, v.getId())) popup.tgx101HideAsDone();
        } else {
          ViewController<?> c = controller.context().navigation().getCurrentStackItem();
          if (c instanceof OptionDelegate && ((OptionDelegate) c).onOptionItemPressed(v, v.getId())) popup.tgx101HideAsDone();
        }
      } finally {
        PopupLayout.tgx101SetStepSource(null);
      }
    };

    // the card: a tone lighter than the screen on a dark theme, round corners, a thin edge (Vivo draws shadows square)
    final Highlight highlight = new Highlight(isDark(forcedTheme) ? 0x1effffff : 0x14000000);
    final LinearLayout card = new LinearLayout(context) {
      @Override
      protected void dispatchDraw (android.graphics.Canvas c) {
        super.dispatchDraw(c);
        highlight.draw(c); // a light veil over the row, so it shows on the «More» card too
      }
    };
    highlight.host = card;
    card.setOrientation(LinearLayout.VERTICAL);
    card.setClickable(true);
    card.setPadding(0, Screen.dp(6f), 0, Screen.dp(6f));
    int filling = color(forcedTheme, ColorId.filling);
    GradientDrawable background = new GradientDrawable();
    background.setColor(isDark(forcedTheme) ? ColorUtils.fromToArgb(filling, 0xffffffff, .08f) : org.thunderdog.challegram.theme.Theme.tgx101WindowColor(filling, false)); // (variant В)
    float radius = Screen.dp(16f);
    background.setCornerRadius(radius);
    background.setStroke(org.thunderdog.challegram.theme.Theme.tgx101WindowEdgeWidth(), org.thunderdog.challegram.theme.Theme.tgx101WindowEdge(isDark(forcedTheme)));
    card.setBackground(background);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      card.setElevation(Screen.dp(6f));
      card.setOutlineProvider(new android.view.ViewOutlineProvider() {
        @Override
        public void getOutline (View v, android.graphics.Outline outline) {
          outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
        }
      });
      card.setClipToOutline(true);
    }
    card.setMinimumWidth(Screen.dp(184f));

    // a header, small and grey: the window's title, or a short text that went above the items
    CharSequence headerText = !TextUtils.isEmpty(options.title) ? options.title : !TextUtils.isEmpty(options.info) ? options.info : null;
    if (headerText != null) {
      TextView header = new TextView(context);
      header.setText(headerText);
      Settings.tgx101MenuText(header, 13f);
      header.setTextColor(color(forcedTheme, ColorId.textLight));
      header.setMaxLines(3);
      header.setEllipsize(TextUtils.TruncateAt.END);
      header.setGravity(Lang.gravity());
      header.setPadding(Screen.dp(16f), Screen.dp(6f), Screen.dp(16f), Screen.dp(6f));
      header.setMaxWidth(Math.min(Screen.currentWidth() - Screen.dp(48f), Math.round(Screen.dp(260f) * Math.max(1f, Settings.tgx101UiScale()))));
      card.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      card.addView(divider(context, forcedTheme));
    }

    LinearLayout list = new LinearLayout(context);
    list.setOrientation(LinearLayout.VERTICAL);
    // «More»: its group goes into a fold right under the «More» row (see setNextMoreGroup)
    final MoreFold fold = moreGroup != null && moreGroup.length > 0 ? new MoreFold(context) : null;
    if (fold != null) card.setTag(R.id.btn_tgx101ChatMoreBack, fold);
    LinearLayout groupCard = null;
    if (fold != null) {
      int cardColor = isDark(forcedTheme) ? ColorUtils.fromToArgb(filling, 0xffffffff, .08f) : org.thunderdog.challegram.theme.Theme.tgx101WindowColor(filling, false);
      groupCard = fold.addGroup(cardColor, isDark(forcedTheme));
    }
    TextView moreRow = null;
    final int[] bottomRow = pendingBottomRow;
    pendingBottomRow = null;
    java.util.List<ViewController.OptionItem> bottomItems = new java.util.ArrayList<>();
    java.util.List<Object> bottomTags = new java.util.ArrayList<>();
    int index = 0;
    for (ViewController.OptionItem item : options.items) {
      if (item == ViewController.OptionItem.SEPARATOR) {
        list.addView(divider(context, forcedTheme));
        index++;
        continue;
      }
      boolean inBottom = false;
      if (bottomRow != null) for (int id : bottomRow) if (id == item.id) { inBottom = true; break; }
      if (inBottom) {
        bottomItems.add(item);
        bottomTags.add(delegate != null ? delegate.getTagForItem(index) : null);
        index++;
        continue;
      }
      TextView row = row(context, item, forcedTheme);
      if (delegate != null) row.setTag(delegate.getTagForItem(index));
      // (user 2026-12-09 «с острыми углами… предлагай современный вариант», mockup variant «В»): no square ripple — one
      // round bubble slides to the row under the finger
      row.setBackground(null);
      row.setOnTouchListener((tv, ev) -> {
        switch (ev.getActionMasked()) {
          case android.view.MotionEvent.ACTION_DOWN: highlight.moveTo(tv); break;
          case android.view.MotionEvent.ACTION_UP:
          case android.view.MotionEvent.ACTION_CANCEL: highlight.hide(); break;
        }
        return false;
      });
      boolean inGroup = false;
      if (moreGroup != null) for (int id : moreGroup) if (id == item.id) { inGroup = true; break; }
      if (fold != null && item.id == moreId) {
        moreRow = row;
        // (user 2026-12-09 «кнопку ещё не нужно красить в синий»): a plain row with a grey chevron
        row.setBackground(null); // (user 2026-12-09 «не нужно подкрашивать кнопку во время нажатия»): only the fold moves
        final TextView moreRowFinal = row;
        row.setOnClickListener(v -> fold.toggle(moreRowFinal, forcedTheme));
        MoreFold.dress(row, false, color(forcedTheme, ColorId.icon), forcedTheme);
        list.addView(row);
        list.addView(fold, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        index++;
        continue;
      }
      row.setOnClickListener(onClick);
      if (delegate != null) row.setOnLongClickListener(lv -> {
        if (!delegate.onOptionItemLongPressed(lv, lv.getId())) return false;
        popup.tgx101HideAsDone();
        return true;
      });
      if (inGroup && groupCard != null) {
        row.setAlpha(0f); // folded: the rows come in one by one when «More» opens
        groupCard.addView(row);
      } else {
        list.addView(row);
      }
      index++;
    }
    if (fold != null && moreRow == null) {
      // no «More» row among the items: the group stays open as plain rows
      fold.expandNow();
      if (groupCard != null) for (int i = 0; i < groupCard.getChildCount(); i++) groupCard.getChildAt(i).setAlpha(1f);
      list.addView(fold, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    ScrollView scroll = new ScrollView(context);
    scroll.setVerticalScrollBarEnabled(false);
    scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    scroll.addView(list, new ScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    card.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    if (!bottomItems.isEmpty()) {
      card.addView(divider(context, forcedTheme));
      LinearLayout bar = new LinearLayout(context);
      bar.setOrientation(LinearLayout.HORIZONTAL);
      bar.setPadding(Screen.dp(8f), Screen.dp(4f), Screen.dp(8f), Screen.dp(2f));
      for (int i = 0; i < bottomItems.size(); i++) {
        android.widget.ImageView cell = bottomCell(context, bottomItems.get(i), forcedTheme);
        cell.setTag(bottomTags.get(i));
        cell.setOnClickListener(onClick);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, Math.round(Screen.dp(42f) * Math.max(1f, Settings.tgx101UiScale() * .85f)), 1f);
        cp.leftMargin = cp.rightMargin = Screen.dp(3f);
        bar.addView(cell, cp);
      }
      card.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    if (fingerDown) {
      SlideTarget st = new SlideTarget(popup, highlight);
      collectTargets(card, st.targets);
      slide = new java.lang.ref.WeakReference<>(st);
      slideArmed = false;
    }

    final int edge = Screen.dp(12f), gap = Screen.dp(8f);
    final FrameLayoutFix root = new FrameLayoutFix(context) {
      @Override
      protected void onLayout (boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        place(this, card, touchRawX, touchRawY, edge, gap);
      }
    };
    root.setOnClickListener(v -> popup.hideWindow(true)); // a tap beside the card
    root.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    FrameLayoutFix.LayoutParams cardParams = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT);
    android.graphics.Rect insets = controller.context().getRootView().getSystemInsetsWithoutIme();
    cardParams.topMargin = Math.max(Screen.getStatusBarHeight(), insets != null ? insets.top : 0) + edge;
    cardParams.bottomMargin = (insets != null ? insets.bottom : 0) + edge;
    cardParams.leftMargin = (insets != null ? insets.left : 0) + edge;
    cardParams.rightMargin = (insets != null ? insets.right : 0) + edge;
    root.addView(card, cardParams);

    popup.showAnimatedPopupView(root, new PopupLayout.AnimatedPopupProvider() {
      private android.animation.ValueAnimator animator;
      private float factor;

      private void apply (float f) {
        factor = f;
        card.setAlpha(Math.min(1f, f * 1.8f));
        float scale = .6f + .4f * f;
        card.setScaleX(scale);
        card.setScaleY(scale);
        popup.setRevealFactor(f);
      }

      private void run (float to, long duration, android.animation.TimeInterpolator interpolator, Runnable end) {
        if (animator != null) animator.cancel();
        animator = android.animation.ValueAnimator.ofFloat(factor, to);
        animator.setDuration(duration);
        animator.setInterpolator(interpolator);
        animator.addUpdateListener(a -> apply((float) a.getAnimatedValue()));
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
          @Override
          public void onAnimationEnd (android.animation.Animator animation) {
            end.run();
          }
        });
        animator.start();
      }

      @Override
      public void prepareShowAnimation () {
        apply(0f);
      }

      @Override
      public void launchShowAnimation (PopupLayout p) {
        run(1f, 240, org.thunderdog.challegram.widget.PopupLayout.TGX101_IN_CURVE, p::onCustomShowComplete);
      }

      @Override
      public boolean launchHideAnimation (PopupLayout p, me.vkryl.android.animator.FactorAnimator originalAnimator) {
        run(0f, 200, org.thunderdog.challegram.widget.PopupLayout.TGX101_OUT_CURVE, p::onCustomHideAnimationComplete);
        return true;
      }
    });
    Tgx101Diag.mark("compact menu: " + options.items.length + " items at " + (int) touchRawX + "," + (int) touchRawY + (headerText != null ? " with a header" : ""));
    return popup;
  }

  /** Under the finger (above it when there is no room); on the finger's side of the screen; growing out of the touch point */
  private static void place (ViewGroup root, View card, float touchRawX, float touchRawY, int edge, int gap) {
    int w = card.getWidth(), h = card.getHeight();
    if (w == 0 || h == 0) return;
    FrameLayoutFix.LayoutParams params = (FrameLayoutFix.LayoutParams) card.getLayoutParams();
    int[] loc = new int[2];
    root.getLocationOnScreen(loc);
    float x = touchRawX - loc[0], y = touchRawY - loc[1];
    int minLeft = params.leftMargin, maxLeft = root.getWidth() - params.rightMargin - w;
    int minTop = params.topMargin, maxTop = root.getHeight() - params.bottomMargin - h;
    // TGx101 (user 2026-12-09 «открывал бы не возле пальца, а ближе к центру, чуть правее, если правша, и чуть левее,
    // если левша… если чат сильно вверху… под пальцем не основные пункты»): the card stands near the middle of the
    // screen, a little towards the hand chosen for the menus; up and down it goes halfway from the finger to the middle,
    // so a chat held high up still gets the whole card in reach. It still grows out of the finger (the pivot)
    boolean leftHand = Settings.instance().isTgx101MessageMenuLeftHand();
    float centerX = root.getWidth() / 2f + (leftHand ? -1 : 1) * Screen.dp(28f);
    int left = Math.round(centerX - w / 2f);
    left = Math.max(minLeft, Math.min(Math.max(minLeft, maxLeft), left));
    // the top is chosen once: «More» opening later grows the card downwards, the top stays (moves up only if the
    // bottom would leave the screen)
    Object placedTop = card.getTag(R.id.btn_tgx101ChatMore);
    int top;
    if (placedTop instanceof Integer) {
      top = (Integer) placedTop;
    } else {
      float centerY = (y + root.getHeight() / 2f) / 2f;
      top = Math.round(centerY - h / 2f);
      // (user 2026-12-09 «окошко всё равно подпрыгивает… подними его немножечко выше, если не помещается»): room is kept
      // below for «More» opened, so opening it never pushes the card up (and closing never drops it back)
      Object f = card.getTag(R.id.btn_tgx101ChatMoreBack);
      if (f instanceof MoreFold) {
        int extra = ((MoreFold) f).fullHeight - ((MoreFold) f).getHeight();
        if (extra > 0) top = Math.min(top, Math.max(minTop, maxTop - extra));
      }
    }
    top = Math.max(minTop, Math.min(Math.max(minTop, maxTop), top));
    if (!(placedTop instanceof Integer)) card.setTag(R.id.btn_tgx101ChatMore, top);
    card.layout(left, top, left + w, top + h);
    card.setPivotX(Math.max(0, Math.min(w, x - left)));
    card.setPivotY(Math.max(0, Math.min(h, y - top)));
  }

  private static View divider (Context context, @Nullable ThemeDelegate forcedTheme) {
    View divider = new View(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        // takes the card's width, never sets it (a plain view would stretch the card to the whole screen)
        setMeasuredDimension(MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(widthMeasureSpec) : 0, MeasureSpec.getSize(heightMeasureSpec));
      }
    };
    divider.setBackgroundColor(color(forcedTheme, ColorId.separator));
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Screen.dp(.5f)));
    params.topMargin = params.bottomMargin = Screen.dp(4f);
    divider.setLayoutParams(params);
    return divider;
  }

  private static void collectTargets (View v, java.util.List<View> out) {
    if (v.getId() != View.NO_ID && v.isClickable() && v.hasOnClickListeners()) {
      out.add(v);
      return;
    }
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) collectTargets(g.getChildAt(i), out);
    }
  }

  /** A button of the row under the menu: only the icon (user 2026-12-09 «без слов, просто иконки»), the name is read out
   *  by TalkBack */
  private static android.widget.ImageView bottomCell (Context context, ViewController.OptionItem item, @Nullable ThemeDelegate forcedTheme) {
    android.widget.ImageView cell = new android.widget.ImageView(context);
    cell.setId(item.id);
    cell.setContentDescription(item.name);
    cell.setScaleType(android.widget.ImageView.ScaleType.CENTER);
    int textColorId = OptionsLayout.getOptionColorId(item.textColor);
    if (item.icon != 0) {
      Drawable icon = Drawables.get(context.getResources(), org.thunderdog.challegram.ui.Tgx101MessageMenu.outlined(item.icon));
      if (icon != null) {
        icon = icon.mutate();
        icon.setColorFilter(Paints.getColorFilter(color(forcedTheme, item.textColor == ViewController.OptionColor.NORMAL ? ColorId.icon : textColorId)));
        int size = Math.round(Screen.dp(24f) * Settings.tgx101UiScale());
        icon.setBounds(0, 0, size, size);
        cell.setImageDrawable(new android.graphics.drawable.InsetDrawable(icon, 0) {
          @Override public int getIntrinsicWidth () { return size; }
          @Override public int getIntrinsicHeight () { return size; }
        });
      }
    }
    // (user 2026-12-09, mockup «Кнопки внизу», variant «А»): each button is its own round bubble; «Delete» pale red
    boolean dark = isDark(forcedTheme);
    boolean red = item.textColor == ViewController.OptionColor.RED;
    int base = red ? ColorUtils.alphaColor(dark ? .18f : .10f, color(forcedTheme, ColorId.textNegative)) : (dark ? 0x14ffffff : 0x0c000000);
    int pressedColor = red ? ColorUtils.alphaColor(dark ? .30f : .20f, color(forcedTheme, ColorId.textNegative)) : (dark ? 0x28ffffff : 0x1a000000);
    android.graphics.drawable.StateListDrawable bg = new android.graphics.drawable.StateListDrawable();
    GradientDrawable on = new GradientDrawable();
    on.setColor(pressedColor);
    on.setCornerRadius(Screen.dp(12f));
    GradientDrawable off = new GradientDrawable();
    off.setColor(base);
    off.setCornerRadius(Screen.dp(12f));
    bg.addState(new int[] {android.R.attr.state_pressed}, on);
    bg.addState(new int[0], off);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) bg.setExitFadeDuration(180);
    cell.setBackground(bg);
    Views.setClickable(cell);
    return cell;
  }

  private static TextView row (Context context, ViewController.OptionItem item, @Nullable ThemeDelegate forcedTheme) {
    TextView row = new Tgx101MoreMorph.Row(context); // «More» flows into «Back», the rest are plain rows
    row.setId(item.id);
    row.setText(item.name);
    row.setTypeface(Fonts.getRobotoRegular());
    row.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    row.setSingleLine(true);
    row.setEllipsize(TextUtils.TruncateAt.END);
    row.setMaxWidth(Screen.currentWidth() - Screen.dp(48f));
    row.setGravity(Gravity.CENTER_VERTICAL | (Lang.rtl() ? Gravity.RIGHT : Gravity.LEFT));
    row.setPadding(Screen.dp(16f), 0, Screen.dp(24f), 0);
    row.setCompoundDrawablePadding(Screen.dp(16f));
    int textColorId = OptionsLayout.getOptionColorId(item.textColor);
    row.setTextColor(color(forcedTheme, textColorId));
    Settings.tgx101StyleRow(row, 16f);
    if (item.icon != 0) {
      Drawable icon = Drawables.get(context.getResources(), org.thunderdog.challegram.ui.Tgx101MessageMenu.outlined(item.icon));
      if (icon != null) {
        icon = icon.mutate();
        int iconColorId;
        if (item.iconColor == ViewController.OptionColor.NORMAL) {
          iconColorId = item.textColor == ViewController.OptionColor.NORMAL ? ColorId.icon : textColorId; // a red item has a red icon
        } else if (item.iconColor == ViewController.OptionColor.INACTIVE) {
          iconColorId = ColorId.controlInactive;
        } else {
          iconColorId = OptionsLayout.getOptionColorId(item.iconColor);
        }
        icon.setColorFilter(Paints.getColorFilter(color(forcedTheme, iconColorId)));
        int size = Math.round(Screen.dp(22f) * Settings.tgx101UiScale());
        icon.setBounds(0, 0, size, size);
        if (Lang.rtl()) {
          row.setCompoundDrawables(null, null, icon, null);
        } else {
          row.setCompoundDrawables(icon, null, null, null);
        }
      }
    }
    row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(Screen.dp(48f) * Math.max(1f, Settings.tgx101UiScale() * .85f))));
    Views.setClickable(row);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(row);
    return row;
  }

  /** The «More» group's fold: as tall as its card times the open factor, measured at full height all the time (so the
   *  outer card has its final width from the start); opens
   *  downwards from under «More». The message's menu has {@link MoreCover} instead */
  public static final class MoreFold extends android.widget.FrameLayout {
    private float factor;
    int fullHeight;
    private android.animation.ValueAnimator animator;

    MoreFold (Context context) {
      super(context);
      setClipChildren(true);
      setClipToPadding(true);
      setPadding(Screen.dp(8f), 0, Screen.dp(8f), 0);
    }

    /** a card inside the card: a tone darker than it on a light theme, a tone lighter on a dark one */
    LinearLayout addGroup (int cardColor, boolean dark) {
      LinearLayout group = group(getContext(), cardColor, dark);
      addView(group, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      return group;
    }

    static LinearLayout group (Context context, int cardColor, boolean dark) {
      LinearLayout group = new LinearLayout(context);
      group.setOrientation(LinearLayout.VERTICAL);
      group.setPadding(0, Screen.dp(2f), 0, Screen.dp(2f));
      GradientDrawable inner = new GradientDrawable();
      inner.setColor(dark ? ColorUtils.fromToArgb(cardColor, 0xffffffff, .06f) : ColorUtils.fromToArgb(cardColor, 0xff000000, .05f));
      inner.setCornerRadius(Screen.dp(12f));
      group.setBackground(inner);
      return group;
    }

    void expandNow () {
      factor = 1f;
      opening = true;
      requestLayout();
    }

    // (user 2026-12-09, after the recording 13:42 «анимация нажатия на кнопку ещё… не такие резкие», mockup variant «Б
    // · Лесенка»): the fold opens softly and its rows come down one after another from the top, a little apart; closing
    // takes them back from the bottom up. The phone runs animations at 0.5× on purpose, the times are set for that
    // (user 2026-12-09 after the recording 14:1x «сначала немножко раскрывается, потом плавно… сворачивается — сужается
    // резко»): a soft start both ways (no first-frame jump); closing first takes the rows away from the bottom up and
    // only then folds the height, slowly. The phone runs animations at 0.5× on purpose, the times are set for that
    private static final long OPEN_MS = 720, CLOSE_MS = 640, ROW_MS = 420, ROW_STEP_MS = 60, CLOSE_ROWS_MS = 300, MORPH_MS = 680;
    private boolean opening;

    public void toggle (TextView moreRow, @Nullable ThemeDelegate forcedTheme) {
      boolean open = !opening;
      opening = open;
      final float from = factor;
      if (animator != null) animator.cancel();
      View child = getChildCount() > 0 ? getChildAt(0) : null;
      final ViewGroup rows = child instanceof ViewGroup ? (ViewGroup) child : null;
      final int n = rows != null ? rows.getChildCount() : 0;
      if (child != null) {
        child.setAlpha(1f);
        child.setTranslationY(0f);
      }
      final float[] rowFrom = new float[n];
      for (int i = 0; i < n; i++) rowFrom[i] = rows.getChildAt(i).getAlpha();
      // closing: the rows go first (bottom up, quick), the height follows a little later
      final long rowStep = open ? ROW_STEP_MS : Math.max(1, CLOSE_ROWS_MS / Math.max(1, n));
      final long rowMs = open ? ROW_MS : CLOSE_ROWS_MS;
      final long heightDelay = open ? 0 : CLOSE_ROWS_MS / 2;
      final long heightMs = Math.max(1, Math.round((open ? OPEN_MS : CLOSE_MS) * (open ? 1f - from : from)));
      final long rowsTotal = n > 0 ? (n - 1) * rowStep + rowMs : 0;
      final Tgx101MoreMorph.Row morph = moreRow instanceof Tgx101MoreMorph.Row && ((Tgx101MoreMorph.Row) moreRow).dressed() ? (Tgx101MoreMorph.Row) moreRow : null;
      final float morphFrom = morph != null ? morph.progress() : 0f;
      final long morphMs = Math.max(1, Math.round(MORPH_MS * (open ? 1f - morphFrom : morphFrom)));
      if (morph != null) morph.setTarget(open);
      final long total = Math.max(Math.max(heightDelay + heightMs, rowsTotal), morph != null ? morphMs : 0);
      final android.animation.TimeInterpolator heightEase = androidx.core.view.animation.PathInterpolatorCompat.create(.4f, 0f, .2f, 1f);
      final android.animation.TimeInterpolator rowEase = androidx.core.view.animation.PathInterpolatorCompat.create(.3f, 0f, .2f, 1f);
      animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
      animator.setDuration(total);
      animator.setInterpolator(new android.view.animation.LinearInterpolator());
      animator.addUpdateListener(a -> {
        float ms = a.getAnimatedFraction() * total;
        float h = heightEase.getInterpolation(Math.max(0f, Math.min(1f, (ms - heightDelay) / heightMs)));
        factor = from + ((open ? 1f : 0f) - from) * h;
        if (morph != null) morph.setProgress(morphFrom + ((open ? 1f : 0f) - morphFrom) * Math.min(1f, ms / morphMs)); // its parts are eased by themselves
        for (int i = 0; i < n; i++) {
          int order = open ? i : n - 1 - i; // out of «More» when opening, back to it when closing
          float local = Math.max(0f, Math.min(1f, (ms - order * rowStep) / rowMs));
          float e = rowEase.getInterpolation(local);
          float v = rowFrom[i] + ((open ? 1f : 0f) - rowFrom[i]) * e;
          View row = rows.getChildAt(i);
          row.setAlpha(v);
          row.setTranslationY(-Screen.dp(8f) * (1f - v));
        }
        requestLayout();
      });
      animator.start();
      org.thunderdog.challegram.tool.Tgx101Haptics.feedback(moreRow, android.view.HapticFeedbackConstants.VIRTUAL_KEY);
    }

    /** Makes a row its «More»: three dots that flow into «Back»'s arrow as the fold opens, and a grey arrow where it opens to */
    public static void dress (TextView view, boolean upwards, int iconColor, @Nullable ThemeDelegate forcedTheme) {
      if (!(view instanceof Tgx101MoreMorph.Row)) return;
      Tgx101MoreMorph.Row row = (Tgx101MoreMorph.Row) view;
      Drawable chevron = Drawables.get(row.getResources(), upwards ? R.drawable.baseline_keyboard_arrow_up_24 : R.drawable.baseline_keyboard_arrow_down_24);
      if (chevron != null) {
        chevron = chevron.mutate();
        chevron.setColorFilter(Paints.getColorFilter(color(forcedTheme, ColorId.icon)));
        int size = Math.round(Screen.dp(20f) * Settings.tgx101UiScale());
        chevron.setBounds(0, 0, size, size);
      }
      Drawable old = row.getCompoundDrawables()[Lang.rtl() ? 2 : 0];
      int size = old != null && !old.getBounds().isEmpty() ? old.getBounds().width() : Math.round(Screen.dp(21f) * Math.max(1f, Settings.tgx101UiScale()));
      row.dress(Lang.getString(R.string.Tgx101MenuBack), new Tgx101MoreMorph.Icon(iconColor, size), chevron);
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
      int full = getMeasuredHeight();
      fullHeight = full;
      setMeasuredDimension(getMeasuredWidth(), Math.round(full * factor));
    }

    @Override
    protected void onLayout (boolean changed, int l, int t, int r, int b) {
      View child = getChildCount() > 0 ? getChildAt(0) : null;
      if (child != null) {
        int left = getPaddingLeft();
        child.layout(left, 0, left + child.getMeasuredWidth(), child.getMeasuredHeight());
      }
    }
  }

  /**
   * (user 2026-12-30 «надо подменять менюшки, чтобы окошко заезжало поверх… на изначальные кнопки, потому что простыня это
   * никуда не годится»): the actions under «More» slide out from behind it over the menu's own rows and take their place, so
   * the menu is never longer than one of the two. «More» stays where it is, as «Back».
   */
  public static final class MoreCover extends android.widget.FrameLayout {
    private static final long OPEN_MS = 560, CLOSE_MS = 460; // the phone runs animations at 0.5× on purpose
    private final LinearLayout own;
    private final android.widget.FrameLayout window;
    private final LinearLayout group;
    private float factor;
    private boolean opening;
    private android.animation.ValueAnimator animator;

    /** takes the first {@code count} rows of the list */
    public MoreCover (LinearLayout list, int count, int cardColor, boolean dark) {
      this(list, count, cardColor, dark, 16f);
    }

    public MoreCover (LinearLayout list, int count, int cardColor, boolean dark, float cornerDp) {
      super(list.getContext());
      setClipChildren(true);
      setClipToPadding(true);
      own = new LinearLayout(getContext());
      own.setOrientation(LinearLayout.VERTICAL);
      for (int k = 0; k < count; k++) {
        View row = list.getChildAt(0);
        list.removeViewAt(0);
        own.addView(row);
      }
      addView(own, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
      window = new android.widget.FrameLayout(getContext());
      // nothing of the rows under it is seen through; the card's own rim stays open around it
      android.graphics.drawable.GradientDrawable ground = new android.graphics.drawable.GradientDrawable();
      ground.setColor(cardColor);
      float corner = Screen.dp(cornerDp);
      ground.setCornerRadii(new float[] {corner, corner, corner, corner, 0f, 0f, 0f, 0f});
      int edge = org.thunderdog.challegram.theme.Theme.tgx101WindowEdgeWidth();
      window.setBackground(new android.graphics.drawable.InsetDrawable(ground, edge, edge, edge, 0));
      window.setPadding(Screen.dp(8f), Screen.dp(8f), Screen.dp(8f), 0);
      window.setClickable(true);
      window.setVisibility(INVISIBLE);
      group = MoreFold.group(getContext(), cardColor, dark);
      window.addView(group, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
      addView(window, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
      list.addView(this, 0, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    public LinearLayout group () {
      return group;
    }

    /** a band after one of the covered rows */
    void band (int row, int height, int color) {
      View over = own.getChildAt(row);
      ((LinearLayout.LayoutParams) over.getLayoutParams()).bottomMargin = 0;
      View band = new View(getContext());
      band.setBackgroundColor(color);
      own.addView(band, row + 1, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
    }

    public boolean isMoving () {
      return animator != null && animator.isRunning();
    }

    public void toggle (TextView moreRow) {
      final boolean open = opening = !opening;
      final float from = factor, to = open ? 1f : 0f;
      if (animator != null) animator.cancel();
      final Tgx101MoreMorph.Row morph = moreRow instanceof Tgx101MoreMorph.Row && ((Tgx101MoreMorph.Row) moreRow).dressed() ? (Tgx101MoreMorph.Row) moreRow : null;
      final float morphFrom = morph != null ? morph.progress() : 0f;
      if (morph != null) morph.setTarget(open);
      own.setVisibility(VISIBLE);
      window.setVisibility(VISIBLE);
      final android.animation.TimeInterpolator ease = androidx.core.view.animation.PathInterpolatorCompat.create(.3f, 0f, .1f, 1f);
      animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
      animator.setDuration(Math.max(1, Math.round((open ? OPEN_MS : CLOSE_MS) * Math.abs(to - from))));
      animator.setInterpolator(new android.view.animation.LinearInterpolator());
      animator.addUpdateListener(a -> {
        final float done = a.getAnimatedFraction();
        factor = from + (to - from) * ease.getInterpolation(done);
        if (morph != null) morph.setProgress(morphFrom + (to - morphFrom) * done); // its parts are eased by themselves
        if (done == 1f) { // what is covered is neither read aloud nor picked by a sliding finger
          own.setVisibility(open ? INVISIBLE : VISIBLE);
          window.setVisibility(open ? VISIBLE : INVISIBLE);
        }
        requestLayout();
      });
      animator.start();
      org.thunderdog.challegram.tool.Tgx101Haptics.feedback(moreRow, android.view.HapticFeedbackConstants.VIRTUAL_KEY);
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
      setMeasuredDimension(getMeasuredWidth(), Math.round(own.getMeasuredHeight() + (window.getMeasuredHeight() - own.getMeasuredHeight()) * factor));
    }

    @Override
    protected void onLayout (boolean changed, int l, int t, int r, int b) {
      final int height = b - t; // the edge at «More» stays by it: the rows stand still, the window comes over them
      own.layout(0, height - own.getMeasuredHeight(), own.getMeasuredWidth(), height);
      final int top = height - Math.round(window.getMeasuredHeight() * factor);
      window.layout(0, top, window.getMeasuredWidth(), top + window.getMeasuredHeight());
    }
  }

  /** The round bubble under the finger: slides from row to row, fades in and out */
  private static final class Highlight {
    View host;
    private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF rect = new android.graphics.RectF(), from = new android.graphics.RectF(), to = new android.graphics.RectF();
    private float alpha, alphaFrom, alphaTo;
    private android.animation.ValueAnimator animator;
    private final int color;

    Highlight (int color) {
      this.color = color;
    }

    void moveTo (View row) {
      if (host == null || !(host instanceof ViewGroup)) return;
      android.graphics.Rect r = new android.graphics.Rect(0, 0, row.getWidth(), row.getHeight());
      try {
        ((ViewGroup) host).offsetDescendantRectToMyCoords(row, r);
      } catch (IllegalArgumentException ignored) {
        return;
      }
      r.offset(0, Math.round(row.getTranslationY()));
      to.set(r.left + Screen.dp(6f), r.top + Screen.dp(1f), r.right - Screen.dp(6f), r.bottom - Screen.dp(1f));
      // (user 2026-12-09 «давай другую анимацию… первая из списка», mockup variant «А»): no sliding — the bubble
      // shows on the row under the finger, the next row lights up in its own place
      boolean moving = alpha > .01f && !to.equals(rect);
      rect.set(to);
      if (moving) alpha = .35f;
      animate(1f, moving ? 120 : 160);
    }

    void hide () {
      to.set(rect);
      animate(0f, 200);
    }

    private void animate (float targetAlpha, long ms) {
      if (animator != null) animator.cancel();
      from.set(rect);
      alphaFrom = alpha;
      alphaTo = targetAlpha;
      animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
      animator.setDuration(ms);
      animator.setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.3f, 0f, .2f, 1f));
      animator.addUpdateListener(a -> {
        float f = (float) a.getAnimatedValue();
        rect.set(from.left + (to.left - from.left) * f, from.top + (to.top - from.top) * f, from.right + (to.right - from.right) * f, from.bottom + (to.bottom - from.bottom) * f);
        alpha = alphaFrom + (alphaTo - alphaFrom) * f;
        if (host != null) host.invalidate();
      });
      animator.start();
    }

    void draw (android.graphics.Canvas c) {
      if (alpha <= 0f || rect.isEmpty()) return;
      paint.setColor(ColorUtils.alphaColor(alpha * android.graphics.Color.alpha(color) / 255f, color | 0xff000000));
      float rr = Screen.dp(12f);
      c.drawRoundRect(rect, rr, rr, paint);
    }
  }
}
