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

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Layout;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.ui.Tgx101FormatMenuController;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.core.ColorUtils;

/**
 * TGx101: the text selection bar (mockups B3 / bubble 2) — a compact card in the editor window's colours that
 * sits right above the start of the selection and follows the top handle, with a tail pointing at it. Used by
 * the message input (with the formatting row) and by the in-message text selection (actions only).
 * The top row: the leading actions, Cut / Copy / Paste / Select all, then every item the system or other apps added
 * (Translate, Web search, Share…); what doesn't fit is in a column under «⋮» (Tgx101BarList). The system's stay in the action mode's menu, hidden,
 * and are invoked from there, so they work exactly as in the system toolbar.
 */
public final class Tgx101SelectionBar {
  public static final class Action {
    final String key; // TGx101: place in the user's order (Tgx101BarOrder), Tgx101BarApps.keyOf for other apps' items
    final String title;
    final Runnable onClick;

    public Action (String key, String title, Runnable onClick) {
      this.key = key;
      this.title = title;
      this.onClick = onClick;
    }
  }

  private static String keyOf (MenuItem item) {
    int id = item.getItemId();
    if (id == android.R.id.cut) return org.thunderdog.challegram.ui.Tgx101BarOrder.CUT;
    if (id == android.R.id.copy) return org.thunderdog.challegram.ui.Tgx101BarOrder.COPY;
    if (id == android.R.id.paste) return org.thunderdog.challegram.ui.Tgx101BarOrder.PASTE;
    if (id == android.R.id.selectAll) return org.thunderdog.challegram.ui.Tgx101BarOrder.SELECT_ALL;
    return org.thunderdog.challegram.ui.Tgx101BarApps.keyOf(item.getIntent());
  }

  private final View view;
  private final @Nullable TextView textView; // null: anchored to a point (the in-bubble selection), actions only
  private final boolean withFormatting;
  private final List<Action> leadingActions;
  private final boolean followSelection; // in a message: follows the top handle; in the input: static above the field
  private PopupWindow window;
  private Menu menu;
  private FrameLayout content;
  private LinearLayout card;
  private TailView tail;

  public Tgx101SelectionBar (TextView view, boolean withFormatting, @Nullable List<Action> leadingActions) {
    this.view = view;
    this.textView = view;
    this.withFormatting = withFormatting;
    this.leadingActions = leadingActions != null ? leadingActions : new ArrayList<>();
    this.followSelection = !(view instanceof InputView);
  }

  /** A bar over any view, pointing at a spot set with {@link #showAnchored} — only the given actions */
  public Tgx101SelectionBar (View anchorView, List<Action> actions) {
    this.view = anchorView;
    this.textView = null;
    this.withFormatting = false;
    this.leadingActions = actions;
    this.followSelection = true;
  }

  private int anchorX, anchorTop, anchorBottom;

  // (user's video 2026-12-28 «при нажатии выделить все меню должно оставаться на месте»): «Select all» jumped away from under
  // the finger, over the first line. It stays where it is until a handle is dragged, the text or the chat moves or other
  // words are selected
  private static final long HOLD_SETTLES = 400;
  private boolean held;
  private long heldAt;

  public void holdPlace () {
    held = isShowing();
    heldAt = android.os.SystemClock.uptimeMillis();
    if (held) org.thunderdog.challegram.Tgx101Diag.mark("select: bar stays in its place — everything is selected");
  }

  public void releasePlace () {
    held = false;
  }

  /** Anchored mode: shows (or moves) the bar above a spot on the screen — x, line top and the selection's bottom */
  public void showAnchored (int x, int top, int bottom) {
    anchorX = x;
    anchorTop = top;
    anchorBottom = bottom;
    if (content == null) {
      build(new ArrayList<>());
    }
    if (hiddenWhileDragging || hiddenForScroll) {
      content.setAlpha(0f);
      return;
    }
    reposition();
  }

  // TGx101 (user 2026-11-16 «меню над выделением должно исчезать, когда я свайпаю по чату, и появляться, только когда
  // текст в пределах видимости экрана»): the chat moves — the bar fades away; it is back once the chat stands still
  // and the selection is on the screen
  private boolean hiddenForScroll;

  public void hideForScroll () {
    releasePlace();
    if (hiddenForScroll) return;
    hiddenForScroll = true;
    fadeList();
    if (content != null && window != null) {
      org.thunderdog.challegram.Tgx101Diag.mark("select: bar hidden — the chat moves");
      content.animate().cancel();
      content.animate().alpha(0f).setDuration(100).start();
    }
  }

  public void showAfterScroll () {
    if (!hiddenForScroll) return;
    hiddenForScroll = false;
    if (content != null && window != null && !hiddenWhileDragging) {
      org.thunderdog.challegram.Tgx101Diag.mark("select: bar back — the chat stands, the selection on the screen");
      reposition();
      content.animate().cancel();
      pivotAtBottom();
      content.setScaleX(.96f);
      content.setScaleY(.96f);
      content.animate().alpha(1f).scaleX(1f).scaleY(1f).setInterpolator(BACK).setDuration(HANDLE_BACK).start();
    }
  }

  private static boolean isStandard (int id) {
    return id == android.R.id.cut || id == android.R.id.copy || id == android.R.id.paste || id == android.R.id.selectAll;
  }

  private static boolean isFormat (int id) {
    for (int formatId : Tgx101FormatMenuController.IDS) {
      if (formatId == id) return true;
    }
    return id == R.id.btn_codeInline || id == R.id.btn_codeBlock; // the two words of «Code» in the phone's own menu
  }

  /** From onPrepareActionMode: hides the system toolbar's items and shows / refreshes the bar */
  public void update (Menu menu) {
    this.menu = menu;
    List<MenuItem> standard = new ArrayList<>();
    List<MenuItem> others = new ArrayList<>();
    for (int i = 0; i < menu.size(); i++) {
      MenuItem item = menu.getItem(i);
      int id = item.getItemId();
      if (!isFormat(id) && !TextUtils.isEmpty(item.getTitle())) {
        if (isStandard(id)) standard.add(item); else others.add(item);
      }
      item.setVisible(false); // the system toolbar shows nothing
    }
    List<MenuItem> top = new ArrayList<>();
    for (int id : new int[] {android.R.id.cut, android.R.id.copy, android.R.id.paste, android.R.id.selectAll}) {
      for (MenuItem item : standard) if (item.getItemId() == id) top.add(item);
    }
    top.addAll(others);
    // in the user's order; of the other apps' buttons only the chosen ones
    top = org.thunderdog.challegram.ui.Tgx101BarOrder.apply(org.thunderdog.challegram.ui.Tgx101BarOrder.BAR_INPUT, top, Tgx101SelectionBar::keyOf);
    build(top);
    if (hiddenWhileDragging || moving) {
      content.setAlpha(0f); // still dragging — the system re-asks the menu, don't pop the bar back over the magnifier
    }
    reposition();
  }

  // (user 2026-12-28 «проверь анимацию появления меню при выделении, она плавная?»; frames of the recording: the whole bar in one frame,
  // gone in one frame): it comes and goes with the movement it already had around a dragged handle
  private PopupWindow leaving;
  private FrameLayout leavingContent;

  private void endLeaving () {
    PopupWindow window = leaving;
    FrameLayout content = leavingContent;
    leaving = null;
    leavingContent = null;
    if (window == null) return;
    content.animate().cancel();
    try { window.dismiss(); } catch (Throwable ignored) { }
    content.setAlpha(1f);
    content.setScaleX(1f);
    content.setScaleY(1f);
    content.setTranslationY(0f);
  }

  /** the selection is over with the chat staying: the bar fades away; {@link #dismiss()} takes it at once */
  public void dismissSmoothly () {
    final PopupWindow window = this.window;
    final FrameLayout content = this.content;
    if (window == null || content == null || content.getAlpha() == 0f || content.getVisibility() != View.VISIBLE || content.getHeight() == 0) {
      dismiss();
      return;
    }
    this.window = null; // the rest is put away as always, the window itself goes after the movement
    endLeaving();
    dismiss();
    leaving = window;
    leavingContent = content;
    window.setTouchable(false);
    try { window.update(); } catch (Throwable ignored) { }
    content.animate().cancel();
    content.setPivotX(content.getWidth() / 2f);
    content.setPivotY(barUnder ? 0 : content.getHeight());
    content.animate().alpha(0f).scaleX(.96f).scaleY(.96f).translationY(Screen.dp(barUnder ? -4f : 4f)).setInterpolator(AWAY).setDuration(HANDLE_FADE).withEndAction(() -> {
      if (leavingContent == content) endLeaving();
    }).start();
  }

  /** the new window's first frame: from there, not from its creation, which takes a few frames itself */
  private void enter () {
    if (hiddenWhileDragging || hiddenForScroll || moving) return;
    final FrameLayout content = this.content;
    content.animate().cancel();
    content.setAlpha(0f);
    content.setScaleX(.96f);
    content.setScaleY(.96f);
    content.setTranslationY(0f);
    content.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        if (content.getViewTreeObserver().isAlive()) content.getViewTreeObserver().removeOnPreDrawListener(this);
        if (Tgx101SelectionBar.this.content != content || window == null || hiddenWhileDragging || hiddenForScroll || moving) return true;
        content.setPivotX(content.getWidth() / 2f);
        content.setPivotY(barUnder ? 0 : content.getHeight());
        content.animate().alpha(1f).scaleX(1f).scaleY(1f).setInterpolator(BACK).setDuration(HANDLE_BACK).withEndAction(null).start();
        return true;
      }
    });
  }

  public void dismiss () {
    endLeaving();
    releasePlace();
    view.removeCallbacks(showAfterDrag);
    hiddenWhileDragging = false;
    hiddenForScroll = false;
    handleDragging = false;
    if (list != null) list.dismissNow();
    list = null;
    watchField(false);
    view.removeCallbacks(fieldStands);
    away = moving = false;
    if (window != null) {
      try { window.dismiss(); } catch (Throwable ignored) { }
      window = null;
      if (content != null) {
        content.animate().cancel();
        content.setAlpha(1f);
        content.setScaleX(1f);
        content.setScaleY(1f);
        content.setTranslationY(0f);
      }
    }
    menu = null;
  }

  public boolean isShowing () {
    return window != null && window.isShowing();
  }

  private boolean hiddenWhileDragging;
  private final Runnable showAfterDrag = () -> {
    hiddenWhileDragging = false;
    org.thunderdog.challegram.Tgx101Diag.mark("select: bar shown again");
    if (content != null && window != null && !hiddenForScroll) {
      reposition();
      content.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(120).start(); // its coming may have been cut short
    }
  };

  /**
   * The selection is changing (a handle is being dragged): hide the bar so it doesn't cover the system magnifier,
   * show it again a moment after the selection settles.
   */
  public void onSelectionChanging () {
    onSelectionChanging(false);
  }

  /** @param untilLifted the finger's lifting is known ({@link #showNow()}): no coming back over the text while it rests */
  public void onSelectionChanging (boolean untilLifted) {
    if (content == null || window == null || !followSelection) return;
    releasePlace();
    if (!hiddenWhileDragging) {
      hiddenWhileDragging = true;
      fadeList();
      org.thunderdog.challegram.Tgx101Diag.mark("select: bar hidden while the selection changes");
      content.animate().cancel();
      content.setAlpha(0f);
    }
    view.removeCallbacks(showAfterDrag);
    if (!untilLifted) view.postDelayed(showAfterDrag, 900);
  }

  // TGx101 (user 2026-10-13 20:30, «лупу не видно, когда включается редактор»): in the message input the bar sits right
  // where the system magnifier shows. As the reference's toolbar (user 2026-12-29 «редактор не исчезает сразу и налазит на
  // лупу»; ours waited 0.25 s): Android's hide() takes it away at once, whatever moves and whatever is selected, in 0.1 s,
  // and it is back once the finger is lifted
  private static final long HANDLE_AWAY = 100, HANDLE_FADE = 160;
  private boolean handleDragging;
  // user 2026-10-13 23:45 «сделай современно плавной»: Material 3 motion — away: a slight shrink towards the field
  // with the emphasized-accelerate curve; back: it grows from 96 % and settles with the emphasized-decelerate curve
  private static final long HANDLE_BACK = 280;
  private static final android.view.animation.Interpolator AWAY = androidx.core.view.animation.PathInterpolatorCompat.create(.3f, 0f, .8f, .15f);
  private static final android.view.animation.Interpolator BACK = androidx.core.view.animation.PathInterpolatorCompat.create(.05f, .7f, .1f, 1f);

  private void pivotAtBottom () {
    content.setPivotX(content.getWidth() / 2f);
    content.setPivotY(content.getHeight());
  }

  /** A finger started (or keeps) moving over the text or its handles */
  public void onHandleDragging () {
    if (handleDragging || content == null || window == null) return;
    releasePlace();
    handleDragging = true;
    view.removeCallbacks(showAfterDrag);
    hiddenWhileDragging = true;
    fadeList();
    org.thunderdog.challegram.Tgx101Diag.mark("select: bar fades for the handle (magnifier)");
    content.animate().cancel();
    pivotAtBottom();
    content.animate().alpha(0f).scaleX(.96f).scaleY(.96f).translationY(Screen.dp(4f)).setInterpolator(AWAY).setDuration(HANDLE_AWAY).start();
  }

  /** The handle was let go */
  public void onHandleReleased () {
    if (!handleDragging) return;
    handleDragging = false;
    if (hiddenWhileDragging) {
      hiddenWhileDragging = false;
      org.thunderdog.challegram.Tgx101Diag.mark("select: bar back after the handle");
      if (content != null && window != null && !hiddenForScroll) {
        reposition();
        content.animate().cancel();
        pivotAtBottom();
        content.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setInterpolator(BACK).setDuration(HANDLE_BACK).start();
      }
    }
  }

  /** The drag is over (the in-bubble handles know it): the bar comes back right away */
  public void showNow () {
    if (!hiddenWhileDragging) return;
    view.removeCallbacks(showAfterDrag);
    showAfterDrag.run();
  }

  // Colours: the editor window's panel and its white buttons

  // (user 2026-11-24, mockup «Выделение текста», variant В): a white card as the message menu's, the words in the theme's
  // colour, thin lines between them, a thin line of the theme's colour round it instead of a shadow (the shadow of a
  // square window came out as a grey box past the rounded corners)
  // (user 2026-11-24 «для людей с плохим зрением „Копировать, Вырезать, Вставить“ плохо видно — увеличить вдвое»): the bar
  // grows with the text: the message field's size (18 dp → as before, 27 dp → twice) or the menus' text size, the larger
  private static float tgx101Scale () {
    int input = org.thunderdog.challegram.unsorted.Settings.instance().tgx101InputTextSize();
    float byInput = 1f + Math.max(0, input - 18) / 9f;
    return Math.max(1f, Math.min(2f, Math.max(byInput, org.thunderdog.challegram.unsorted.Settings.tgx101UiScale())));
  }

  // (user 2026-11-24 screenshot: the formatting icons ran into each other) — the icons share the row's width: they grow
  // only while ten of them still keep a gap, then stay at that
  private static float tgx101IconScale () {
    float cell = (Screen.currentWidth() - Screen.dp(32f)) / 10f;
    float fit = cell / Screen.dp(24f + 12f);
    return Math.max(1f, Math.min(tgx101Scale(), fit));
  }

  private static int row (boolean large) {
    return large ? Math.round(Screen.dp(34f) * tgx101Scale()) : row();
  }

  private static int row () {
    return Math.round(Screen.dp(30f) * tgx101Scale());
  }

  private static int panelColor () {
    return Theme.fillingColor();
  }

  /** (user 2026-12-27 «синий цвет – плохо. Нужен контрастный тёмный, но не полностью чёрный»): the text's colour, a step softer */
  private static int wordColor () {
    return ColorUtils.fromToArgb(panelColor(), Theme.textAccentColor(), .87f) | 0xff000000;
  }

  private static Drawable card (int color) {
    GradientDrawable drawable = rounded(color, 16f);
    drawable.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(Theme.isDark())); // as on the menus and windows
    return drawable;
  }

  private static View wordDivider (Context context) {
    View divider = new View(context);
    // (user 2026-12-29 «разделение между ними чёрное, ничего не видно»): the lists' line is nearly black on a dark bar —
    // a pale shade of the words' own colour is seen on any theme
    divider.setBackgroundColor(ColorUtils.alphaColor(Theme.isDark() ? .3f : .22f, wordColor()));
    return divider;
  }

  // (user 2026-12-27 «посмотри, как выглядит подробное меню на эталоне. Нужно так же. Компактно, с красивой анимацией»): the
  // words that fit stand in the bar, the rest are under «⋮» with the styles, when these are shown as a list.
  // (user 2026-12-27 «верни как было, три точки только для „других" кнопок», «барабан верни»): otherwise our own words are all in
  // the row and scroll sideways, «⋮» has the other apps' buttons only
  private static final class Word {
    final String title;
    final Runnable onClick;
    final boolean other; // Android's or another app's button

    Word (String title, boolean other, Runnable onClick) {
      this.title = title;
      this.other = other;
      this.onClick = onClick;
    }
  }

  private List<MenuItem> shownItems = new ArrayList<>();
  private final List<Word> wordsUnderMore = new ArrayList<>();
  private int cardWidth, builtForScreen;
  private boolean inSight = true;
  private boolean barUnder; // the selected text, for want of room over it
  private @Nullable Tgx101BarList list;

  private void fadeList () {
    if (list != null) list.fadeAway();
    list = null;
  }

  private boolean stylesInList () {
    return withFormatting && textView instanceof InputView && org.thunderdog.challegram.unsorted.Settings.instance().tgx101FormatList() && anyStyle();
  }

  private static boolean anyStyle () {
    for (int id : Tgx101FormatMenuController.getOrder()) if (id > 0) return true;
    return false;
  }

  private void openList () {
    if (list != null || window == null || content == null || hiddenWhileDragging || hiddenForScroll || moving) return;
    Context context = view.getContext();
    LinearLayout rows = new LinearLayout(context);
    rows.setOrientation(LinearLayout.VERTICAL);
    for (Word word : wordsUnderMore) {
      rows.addView(listRow(context, word.title, v -> {
        closeList();
        word.onClick.run();
      }), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, listRowHeight()));
    }
    if (stylesInList()) addStyles(context, rows, (InputView) view);
    openList(rows);
  }

  private void openList (LinearLayout rows) {
    Context context = view.getContext();
    rows.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    float scale = listScale();
    int width = Math.max(Math.round(Screen.dp(150f) * scale), Math.min(rows.getMeasuredWidth(), Math.min(Math.round(Screen.dp(240f) * scale), Screen.currentWidth() - Screen.dp(24f))));
    TextView back = listRow(context, Lang.getString(R.string.Tgx101Back), v -> closeList());
    Drawable arrow = context.getResources().getDrawable(R.drawable.baseline_arrow_back_24).mutate();
    arrow.setColorFilter(wordColor(), android.graphics.PorterDuff.Mode.SRC_IN);
    int side = Math.round(Screen.dp(20f) * scale);
    arrow.setBounds(0, 0, side, side);
    back.setCompoundDrawables(arrow, null, null, null);
    back.setCompoundDrawablePadding(Screen.dp(10f));
    int top = lastY + ((FrameLayout.LayoutParams) card.getLayoutParams()).topMargin;
    Rect at = new Rect(lastX, top, lastX + lastWidth, top + card.getHeight());
    Tgx101BarList opened = new Tgx101BarList(view, content, card, at, card(panelColor()), rows, width, listRowHeight(), wordDivider(context), back, moreWidth(), barUnder, () -> list = null);
    if (opened.open(view)) list = opened;
    org.thunderdog.challegram.Tgx101Diag.mark("select: list opened, " + rows.getChildCount() + " rows");
  }

  private void closeList () {
    if (list != null) list.close();
  }

  /**
   * (4PDA 2026-12-29 «самого подвида код нет»; user «вариант А»): there is no room for one more icon, so a tap on the code
   * button asks which code it is — in the words' own list. Holding it offered the same, and nobody found that
   */
  private void openCodeKinds (InputView input) {
    if (list != null || window == null || content == null || hiddenWhileDragging || hiddenForScroll || moving) return;
    Context context = view.getContext();
    LinearLayout rows = new LinearLayout(context);
    rows.setOrientation(LinearLayout.VERTICAL);
    final int[] ids = {R.id.btn_codeInline, R.id.btn_codeBlock, R.id.btn_codeHighlighted};
    final int[] names = {R.string.Tgx101FormatMonoShort, R.string.Tgx101CodeBlock, R.string.Tgx101CodeBlockLanguage};
    for (int i = 0; i < ids.length; i++) {
      final int id = ids[i];
      TextView word = listRow(context, Lang.getString(names[i]), v -> {
        closeList();
        onFormat(input, id, v);
      });
      if (input.tgx101HasStyle(id)) word.setBackground(pressable(ColorUtils.alphaColor(.16f, Theme.textAccentColor()), 9f));
      rows.addView(word, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, listRowHeight()));
    }
    openList(rows);
  }

  // (user's video 2026-12-27: «Translate» → the phone's question over the chat → «Cancel»; «любое такое меню будет вести себя
  // после так же»): another window comes over the chat, the keyboard goes, the field moves down — and the bar, a window of its
  // own, hung where the field had been. Whatever the reason, while the field moves or the chat is under another window the
  // bar is away; it is back over the field once that stands still
  private boolean away, moving, watching;
  private int fieldX, fieldY;

  private final android.view.ViewTreeObserver.OnPreDrawListener fieldWatcher = new android.view.ViewTreeObserver.OnPreDrawListener() {
    private final int[] at = new int[2];

    @Override
    public boolean onPreDraw () {
      view.getLocationOnScreen(at);
      if (at[0] != fieldX || at[1] != fieldY) {
        fieldX = at[0];
        fieldY = at[1];
        waitForField(120);
      }
      return true;
    }
  };

  private final Runnable fieldStands = () -> {
    if (away) return;
    moving = false;
    if (content == null || window == null) return;
    reposition();
    if (hiddenWhileDragging || hiddenForScroll) return;
    content.animate().cancel();
    pivotAtBottom();
    content.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setInterpolator(BACK).setDuration(HANDLE_BACK).start();
  };

  private void waitForField (long delay) {
    releasePlace();
    if (!moving) {
      moving = true;
      fadeList();
      if (content != null && window != null) {
        content.animate().cancel();
        content.animate().alpha(0f).setDuration(80).start();
      }
    }
    view.removeCallbacks(fieldStands);
    if (!away) view.postDelayed(fieldStands, delay);
  }

  /** the text went up or down inside the field, and the selected words with it */
  public void onTextScrolled () {
    if (held && android.os.SystemClock.uptimeMillis() - heldAt < HOLD_SETTLES) return; // «Select all» itself brought the text's end into sight
    if (window != null && !followSelection) waitForField(150);
  }

  private void watchField (boolean watch) {
    if (followSelection || watching == watch) return;
    watching = watch;
    if (watch) {
      int[] at = new int[2];
      view.getLocationOnScreen(at);
      fieldX = at[0];
      fieldY = at[1];
      view.getViewTreeObserver().addOnPreDrawListener(fieldWatcher);
    } else if (view.getViewTreeObserver().isAlive()) {
      view.getViewTreeObserver().removeOnPreDrawListener(fieldWatcher);
    }
  }

  /** another window is over the chat, or it has just gone (the keyboard may be on its way back) */
  public void setAway (boolean away) {
    if (this.away == away || followSelection) return;
    this.away = away;
    org.thunderdog.challegram.Tgx101Diag.mark("select: bar " + (away ? "away — another window over the chat" : "back from another window"));
    waitForField(500); // back: the keyboard and the selection settle within 0.35 s, the bar comes once, after them
  }

  private void onFormat (InputView input, int id, View v) {
    if (id == R.id.btn_link) {
      if (list != null) list.dismissNow(); // the link's field takes the bar's place
      list = null;
      content.setAlpha(1f);
      onLink(input);
      return;
    }
    input.tgx101SaveUndo();
    input.tgx101RunBarAction(() -> {
      if (id == R.id.btn_plain) {
        input.setSpan(id);
      } else {
        input.tgx101ToggleSpan(id);
      }
    });
    tgx101RefreshActive();
    v.post(this::tgx101RefreshActive); // after the field's own rebuild of quotes and code blocks
  }

  private static float listScale () {
    return Math.min(1.4f, tgx101Scale());
  }

  private static int listRowHeight () {
    return Math.round(Screen.dp(38f) * listScale());
  }

  private static int moreWidth () {
    return Math.round(Screen.dp(36f) * tgx101Scale());
  }

  private static TextView listRow (Context context, CharSequence title, View.OnClickListener onClick) {
    TextView word = new TextView(context);
    word.setText(title);
    word.setTypeface(Fonts.getRobotoRegular());
    word.setTextColor(wordColor());
    word.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f * listScale());
    word.setSingleLine(true);
    word.setEllipsize(TextUtils.TruncateAt.END);
    word.setGravity(Gravity.CENTER_VERTICAL);
    word.setPadding(Screen.dp(12f), 0, Screen.dp(16f), 0);
    word.setBackgroundDrawable(pressable(0, 9f));
    word.setOnClickListener(onClick);
    return word;
  }

  private void addStyles (Context context, LinearLayout rows, InputView input) {
    formatIcons.clear();
    for (int entry : Tgx101FormatMenuController.getOrder()) {
      if (entry <= 0) continue;
      if (entry == R.id.btn_monospace) { // (user 2026-12-29 «вариант Б оставим для выпадающего»): two words, each does its own at once
        addStyle(context, rows, input, R.id.btn_codeInline, Lang.getString(R.string.Tgx101FormatMonoShort));
        addStyle(context, rows, input, R.id.btn_codeBlock, Lang.getString(R.string.TextFormatCode));
        continue;
      }
      final int id = entry;
      android.text.SpannableString name = new android.text.SpannableString(Lang.getString(Tgx101FormatMenuController.nameOf(id)));
      Object look = id == R.id.btn_strikethrough ? new android.text.style.StrikethroughSpan() : id == R.id.btn_underline ? new android.text.style.UnderlineSpan() : null;
      if (look != null) name.setSpan(look, 0, name.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      addStyle(context, rows, input, id, name);
    }
    tgx101RefreshActive();
  }

  private void addStyle (Context context, LinearLayout rows, InputView input, int id, CharSequence name) {
    TextView word = listRow(context, name, v -> onFormat(input, id, v));
    word.setTypeface(id == R.id.btn_bold ? Fonts.getRobotoBold() : id == R.id.btn_italic ? Fonts.getRobotoItalic() : id == R.id.btn_codeInline || id == R.id.btn_codeBlock ? Fonts.getRobotoMono() : Fonts.getRobotoRegular());
    if (id != R.id.btn_plain) formatIcons.add(new Object[] {id, word});
    rows.addView(word, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, listRowHeight()));
  }

  /**
   * The row of words: when they don't fit they first stand closer, and then the last ones go under «⋮»
   * @param styles «⋮» is there in any case, the styles are under it; false — see wordsDrum; @param stretch the words share the whole width
   * @param under gets the words that are under «⋮»
   */
  private static LinearLayout wordsRow (Context context, List<Word> words, int room, boolean styles, boolean stretch, boolean large, List<Word> under, @Nullable View.OnClickListener onMore) {
    under.clear();
    if (!styles) return wordsDrum(context, words, room, stretch, large, under, onMore);
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    int count = words.size(), line = dividerParams().width, total = 0;
    int[] widths = new int[count];
    List<TextView> chips = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      Word word = words.get(i);
      TextView chip = chip(context, word.title, word.onClick != null ? v -> word.onClick.run() : null);
      if (large) chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f * tgx101Scale());
      chip.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
      chips.add(chip);
      widths[i] = chip.getMeasuredWidth() + (i > 0 ? line : 0);
      total += widths[i];
    }
    boolean more = styles;
    int withMore = room - moreWidth() - line, shown = count, closer = 0;
    int over = total - (more ? withMore : room);
    if (over > 0) {
      closer = (over + count * 2 - 1) / (count * 2);
      if (closer > chips.get(0).getPaddingLeft() - Screen.dp(6f)) {
        closer = 0;
        more = true;
        int used = 0;
        for (shown = 0; shown < count && used + widths[shown] <= withMore; shown++) used += widths[shown];
        if (shown == 0) {
          shown = 1;
          chips.get(0).setMaxWidth(withMore);
          chips.get(0).setEllipsize(TextUtils.TruncateAt.END);
        }
      }
    }
    int height = row(large);
    for (int i = 0; i < shown; i++) {
      if (i > 0) row.addView(wordDivider(context), dividerParams());
      TextView chip = chips.get(i);
      if (closer > 0) chip.setPadding(chip.getPaddingLeft() - closer, 0, chip.getPaddingRight() - closer, 0);
      row.addView(chip, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, height, stretch ? 1f : 0f));
    }
    for (int i = shown; i < count; i++) under.add(words.get(i));
    if (more) addMore(context, row, height, onMore);
    return row;
  }

  /** our own words, sharing the width when they fit, scrolling sideways when they don't; the other apps' ones are under «⋮» */
  private static LinearLayout wordsDrum (Context context, List<Word> words, int room, boolean stretch, boolean large, List<Word> under, @Nullable View.OnClickListener onMore) {
    List<Word> own = new ArrayList<>();
    for (Word word : words) (word.other ? under : own).add(word);
    if (own.isEmpty()) { // the user left only the other apps' buttons
      own.addAll(under);
      under.clear();
    }
    int height = row(large), line = dividerParams().width, count = own.size();
    if (!under.isEmpty()) room -= moreWidth() + line;
    LinearLayout drum = new LinearLayout(context);
    drum.setOrientation(LinearLayout.HORIZONTAL);
    for (Word word : own) {
      TextView chip = chip(context, word.title, word.onClick != null ? v -> word.onClick.run() : null);
      if (large) chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f * tgx101Scale());
      if (drum.getChildCount() > 0) drum.addView(wordDivider(context), dividerParams());
      drum.addView(chip, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, height));
    }
    int over = widthOf(drum) - room, closer = 0;
    if (over > 0) closer = Math.min(drum.getChildAt(0).getPaddingLeft() - Screen.dp(5f), (over + count * 2 - 1) / (count * 2));
    boolean fits = over - closer * count * 2 <= 0;
    for (int i = 0; i < drum.getChildCount(); i++) {
      View chip = drum.getChildAt(i);
      if (!(chip instanceof TextView)) continue;
      if (closer > 0) chip.setPadding(chip.getPaddingLeft() - closer, 0, chip.getPaddingRight() - closer, 0);
      if (fits && stretch) ((LinearLayout.LayoutParams) chip.getLayoutParams()).weight = 1f;
    }
    HorizontalScrollView scroll = new HorizontalScrollView(context);
    scroll.setFillViewport(true);
    scroll.setHorizontalScrollBarEnabled(false);
    scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    scroll.setFadingEdgeLength(Screen.dp(22f));
    scroll.setHorizontalFadingEdgeEnabled(true);
    scroll.addView(drum);
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.addView(scroll, new LinearLayout.LayoutParams(stretch ? room : Math.min(room, widthOf(drum)), height));
    if (!under.isEmpty()) addMore(context, row, height, onMore);
    return row;
  }

  private static void addMore (Context context, LinearLayout row, int height, @Nullable View.OnClickListener onMore) {
    if (row.getChildCount() > 0) row.addView(wordDivider(context), dividerParams());
    ImageView dots = new ImageView(context);
    dots.setImageResource(R.drawable.baseline_more_vert_24);
    dots.setColorFilter(wordColor());
    dots.setScaleType(ImageView.ScaleType.CENTER);
    dots.setScaleX(tgx101IconScale() * .85f);
    dots.setScaleY(tgx101IconScale() * .85f);
    dots.setContentDescription(Lang.getString(R.string.MoreMessageOptions));
    if (onMore != null) {
      dots.setBackgroundDrawable(pressable(0, 9f));
      dots.setOnClickListener(onMore);
    }
    row.addView(dots, new LinearLayout.LayoutParams(moreWidth(), height));
  }

  private static int widthOf (View row) {
    row.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    return row.getMeasuredWidth();
  }

  private static int barWidth (boolean compact) {
    int screen = Screen.currentWidth();
    return compact ? Math.min(Math.round(Screen.dp(300f) * tgx101Scale()), screen - Screen.dp(24f)) : Math.min(screen - Screen.dp(12f), Screen.dp(480f));
  }

  private void build (List<MenuItem> systemItems) {
    Context context = view.getContext();
    shownItems = systemItems;
    builtForScreen = Screen.currentWidth();
    final boolean inList = stylesInList();
    // one row of words is as wide as they are; two rows (the styles as icons) take the field's width
    final boolean compact = followSelection || inList || !(withFormatting && textView instanceof InputView && anyStyle());
    int panel = panelColor();
    card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    int pad = Screen.dp(5f);
    card.setPadding(pad, pad, pad, pad);
    card.setBackgroundDrawable(card(panel));

    // TGx101: in a message the actions follow the user's order (MagiX → Features → Menu over selected text)
    List<Action> actions = view instanceof InputView ? leadingActions :
      org.thunderdog.challegram.ui.Tgx101BarOrder.apply(org.thunderdog.challegram.ui.Tgx101BarOrder.BAR_MESSAGE, leadingActions, a -> a.key);
    List<Word> words = new ArrayList<>();
    for (Action action : actions) words.add(new Word(action.title, org.thunderdog.challegram.ui.Tgx101BarApps.isApp(action.key), action.onClick));
    for (MenuItem item : systemItems) {
      // in the app's language, not the phone's
      CharSequence title = isStandard(item.getItemId()) ? Lang.getString(org.thunderdog.challegram.ui.Tgx101BarOrder.nameOf(keyOf(item))) : org.thunderdog.challegram.ui.Tgx101BarApps.label(keyOf(item), item.getTitle(), null);
      words.add(new Word(title != null ? title.toString() : "", !isStandard(item.getItemId()), () -> invoke(item)));
    }
    cardWidth = barWidth(compact);
    if (!words.isEmpty() || inList) {
      LinearLayout row = wordsRow(context, words, cardWidth - pad * 2, inList, !compact, compact, wordsUnderMore, v -> openList());
      if (compact) cardWidth = Math.min(cardWidth, widthOf(row) + pad * 2);
      card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, row(compact)));
    } else {
      wordsUnderMore.clear();
    }

    if (!inList && withFormatting && textView instanceof InputView && anyStyle()) {
      InputView input = (InputView) view;
      LinearLayout icons = new LinearLayout(context);
      icons.setOrientation(LinearLayout.HORIZONTAL);
      formatIcons.clear();
      for (int entry : Tgx101FormatMenuController.getOrder()) {
        // (user 2026-12-15 «обычный, да, пусть будет»): «Clear formatting» is back, at the end of the row by default
        if (entry <= 0) continue;
        final int id = entry;
        ImageView icon = formatIcon(context, id);
        icon.setBackground(pressable(0, 9f));
        icon.setOnClickListener(id == R.id.btn_monospace ? v -> openCodeKinds(input) : v -> onFormat(input, id, v));
        if (id != R.id.btn_plain) formatIcons.add(new Object[] {id, icon});
        icons.addView(icon, new LinearLayout.LayoutParams(0, row(), 1f));
      }
      // (user 2026-12-13 «стрелку возврата действия справа убери, остальные кнопки чуть шире»): no «Undo» at the end of
      // the row any more — the formatting buttons share its place (equal weights), each a little wider
      LinearLayout.LayoutParams iconsParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, row());
      iconsParams.topMargin = Screen.dp(3f);
      card.addView(icons, iconsParams);
      tgx101RefreshActive();
    }
    show(context, panel);
  }

  private void show (Context context, int panel) {
    // TGx101: a showing PopupWindow ignores setContentView — the bar refreshes inside the content it is showing, otherwise
    // the new items (and the fade for the magnifier) went to a view nobody saw
    if (content == null || window == null) {
      content = new FrameLayout(context);
      content.setClipChildren(false);
      content.setClipToPadding(false);
    } else {
      content.removeAllViews();
    }
    FrameLayout.LayoutParams cardParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    content.addView(card, cardParams);
    tail = new TailView(context, panel);
    content.addView(tail, new FrameLayout.LayoutParams(Screen.dp(16f), Screen.dp(8f)));
    content.setVisibility(card.getChildCount() == 0 ? View.INVISIBLE : View.VISIBLE); // the only button left is «Paste», with nothing to paste
  }

  private static ImageView formatIcon (Context context, int id) {
    ImageView icon = new ImageView(context);
    icon.setImageResource(Tgx101FormatMenuController.iconOf(id));
    icon.setColorFilter(wordColor());
    icon.setScaleType(ImageView.ScaleType.CENTER);
    icon.setContentDescription(Lang.getString(Tgx101FormatMenuController.nameOf(id)));
    icon.setScaleX(tgx101IconScale());
    icon.setScaleY(tgx101IconScale());
    return icon;
  }

  /**
   * The same bar as a picture, for its settings page (user 2026-12-27 «там ничего не понятно», mockup А): the size and the
   * look are the real ones, nothing in it can be pressed
   * @param others the other apps' buttons; @param styles the shown styles; null — the bar over a message, with a tail
   */
  public static View picture (Context context, List<String> words, List<String> others, @Nullable List<Integer> styles, boolean stylesInList) {
    final boolean overMessage = styles == null, anyStyles = styles != null && !styles.isEmpty(), inList = stylesInList && anyStyles;
    final boolean compact = overMessage || inList || !anyStyles;
    LinearLayout card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    int pad = Screen.dp(5f), width = barWidth(compact);
    card.setPadding(pad, pad, pad, pad);
    card.setBackgroundDrawable(card(panelColor()));
    if (!words.isEmpty() || !others.isEmpty() || inList) {
      List<Word> list = new ArrayList<>();
      for (String title : words) list.add(new Word(title, false, null));
      for (String title : others) list.add(new Word(title, true, null));
      LinearLayout row = wordsRow(context, list, width - pad * 2, inList, !compact, compact, new ArrayList<>(), null);
      still(row);
      if (compact) width = Math.min(width, widthOf(row) + pad * 2);
      card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, row(compact)));
    }
    if (!stylesInList && anyStyles) {
      LinearLayout icons = new LinearLayout(context);
      icons.setOrientation(LinearLayout.HORIZONTAL);
      for (int id : styles) icons.addView(formatIcon(context, id), new LinearLayout.LayoutParams(0, row(), 1f));
      LinearLayout.LayoutParams iconsParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, row());
      if (card.getChildCount() > 0) iconsParams.topMargin = Screen.dp(3f);
      card.addView(icons, iconsParams);
    }
    LinearLayout whole = new LinearLayout(context);
    whole.setOrientation(LinearLayout.VERTICAL);
    whole.setGravity(Gravity.CENTER_HORIZONTAL);
    whole.addView(card, new LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT));
    if (overMessage) {
      LinearLayout.LayoutParams tailParams = new LinearLayout.LayoutParams(Screen.dp(16f), Screen.dp(8f));
      tailParams.topMargin = -Screen.dp(1f);
      whole.addView(new TailView(context, panelColor()), tailParams);
    }
    return whole;
  }

  private static void still (ViewGroup row) {
    for (int i = 0; i < row.getChildCount(); i++) {
      View child = row.getChildAt(i);
      if (child instanceof ViewGroup) {
        still((ViewGroup) child);
      } else if (child instanceof TextView) {
        child.setClickable(false);
        child.setBackgroundDrawable(null);
      }
    }
  }

  public static int pictureWordColor () {
    return wordColor();
  }

  private final List<Object[]> formatIcons = new ArrayList<>();

  /**
   * TGx101 (user 2026-12-15 «эта кнопочка должна быть подсвечена»): the button of every style found in the selection
   * stands on a light accent plate; a tap on it takes the style off the selected words
   */
  public void tgx101RefreshActive () {
    if (!(textView instanceof InputView) || formatIcons.isEmpty()) return;
    InputView input = (InputView) textView;
    for (Object[] entry : formatIcons) {
      int id = (Integer) entry[0];
      View icon = (View) entry[1];
      boolean active = input.tgx101HasStyle(id);
      Object was = icon.getTag(R.id.btn_tgx101FormatToggle);
      if (was instanceof Boolean && (Boolean) was == active) continue;
      icon.setTag(R.id.btn_tgx101FormatToggle, active);
      icon.setBackground(pressable(active ? ColorUtils.alphaColor(.16f, Theme.textAccentColor()) : 0, 9f));
    }
  }

  private static TextView chip (Context context, String title, View.OnClickListener onClick) {
    TextView button = new TextView(context);
    button.setText(title);
    button.setSingleLine(true);
    button.setGravity(Gravity.CENTER);
    button.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f * tgx101Scale());
    button.setTypeface(Fonts.getRobotoRegular());
    button.setTextColor(wordColor());
    button.setPadding(Math.round(Screen.dp(11f) * tgx101Scale()), 0, Math.round(Screen.dp(11f) * tgx101Scale()), 0);
    button.setBackground(pressable(0, 9f));
    button.setOnClickListener(onClick);
    return button;
  }

  private static LinearLayout.LayoutParams dividerParams () {
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(Math.max(1, Screen.dp(1f)), Screen.dp(16f));
    params.gravity = Gravity.CENTER_VERTICAL;
    return params;
  }

  private void invoke (MenuItem item) {
    Menu menu = this.menu;
    TextView view = this.textView;
    if (view == null) return;
    int id = item.getItemId();
    if (id == android.R.id.selectAll && view instanceof android.widget.EditText && view.length() > 0) {
      // (user 2026-10-27 23:56 «после „Выделить всё“ редактор не должен гаснуть»): the system command restarts the
      // selection mode and the bar went with it — the selection is widened here, the bar stays
      holdPlace();
      ((android.widget.EditText) view).setSelection(0, view.length());
      view.post(this::reposition);
      return;
    }
    if (isStandard(id)) {
      if (view instanceof InputView && (id == android.R.id.cut || id == android.R.id.paste)) {
        ((InputView) view).tgx101SaveUndo();
      }
      view.onTextContextMenuItem(id);
      return;
    }
    Intent intent = item.getIntent();
    if (intent != null && Intent.ACTION_PROCESS_TEXT.equals(intent.getAction())) {
      int start = view.getSelectionStart(), end = view.getSelectionEnd();
      if (start >= 0 && end != start) {
        Intent copy = new Intent(intent);
        copy.putExtra(Intent.EXTRA_PROCESS_TEXT, view.getText().subSequence(Math.min(start, end), Math.max(start, end)).toString());
        copy.putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true); // the answer isn't taken back: no «Replace» button that does nothing
        try { view.getContext().startActivity(copy); } catch (Throwable ignored) { }
      }
      return;
    }
    if (menu != null && id != 0) {
      menu.performIdentifierAction(id, 0);
    } else if (intent != null) {
      try { view.getContext().startActivity(intent); } catch (Throwable ignored) { }
    }
  }

  // Position: right above the start of the selection, following the top handle

  public void reposition () {
    if (content == null) return;
    if (builtForScreen != Screen.currentWidth()) { // turned: other words fit
      releasePlace();
      if (list != null) list.dismissNow();
      list = null;
      build(shownItems);
    }
    if (hiddenWhileDragging && !followSelection && window != null) return; // it goes where it stood; its new place is asked for once the handle is let go
    if (textView == null) {
      if (held && window != null) return;
      positionFollowing(anchorX, anchorTop, anchorBottom);
      return;
    }
    TextView view = textView;
    Layout layout = view.getLayout();
    int start = Math.min(view.getSelectionStart(), view.getSelectionEnd());
    int end = Math.max(view.getSelectionStart(), view.getSelectionEnd());
    if (layout == null || start < 0) return;
    if (held && (window == null || start != 0 || end != view.length())) releasePlace();
    int[] location = new int[2];
    view.getLocationOnScreen(location);
    int originX = location[0] + view.getTotalPaddingLeft() - view.getScrollX();
    int originY = location[1] + view.getTotalPaddingTop() - view.getScrollY();
    int startLine = layout.getLineForOffset(start);
    int anchorX = originX + (int) layout.getPrimaryHorizontal(start);
    int anchorTop = originY + layout.getLineTop(startLine);
    int endLine = layout.getLineForOffset(end);
    int anchorBottom = originY + layout.getLineBottom(endLine);

    int screenWidth = Screen.currentWidth();
    if (!followSelection) {
      // the message input (user 2026-12-27 «по тексту — над полем ввода, непорядок», as the reference): over the selected words
      // themselves, no tail; under them when there is no room above
      int width = cardWidth;
      int[] inputLocation = new int[2];
      view.getLocationOnScreen(inputLocation);
      int left = (screenWidth - width) / 2;
      if (width < barWidth(false)) {
        int middle = endLine == startLine ? (anchorX + originX + (int) layout.getPrimaryHorizontal(end)) / 2 : screenWidth / 2;
        left = Math.max(Screen.dp(12f), Math.min(screenWidth - width - Screen.dp(12f), middle - width / 2));
      }
      int fieldTop = inputLocation[1], fieldBottom = fieldTop + view.getHeight();
      inSight = anchorBottom > fieldTop && anchorTop < fieldBottom; // scrolled out of the field: the bar waits
      anchorTop = Math.max(anchorTop, fieldTop);
      anchorBottom = Math.min(anchorBottom, fieldBottom);
      tail.setVisibility(View.GONE);
      ((FrameLayout.LayoutParams) card.getLayoutParams()).topMargin = 0;
      content.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
      // room under the card for its shadow and rounded bottom corners (a window of exactly the card's height cuts them off)
      int shadow = Screen.dp(8f);
      int height = card.getMeasuredHeight() + shadow;
      int x = left;
      int y = anchorTop - height + shadow - Screen.dp(8f);
      if (held) {
        x = Math.max(0, Math.min(screenWidth - width, lastX + (lastWidth - width) / 2));
        y = lastY;
      } else {
        barUnder = y < Screen.getStatusBarHeight();
        if (barUnder) y = anchorBottom + Screen.dp(26f); // below the handles
      }
      content.setVisibility(inSight && card.getChildCount() > 0 ? View.VISIBLE : View.INVISIBLE);
      showAt(x, y, width, height);
      if (window != null && window.isTouchable() != inSight) {
        window.setTouchable(inSight);
        window.update();
      }
      return;
    }
    positionFollowing(anchorX, anchorTop, anchorBottom);
  }

  private void positionFollowing (int anchorX, int anchorTop, int anchorBottom) {
    int screenWidth = Screen.currentWidth();
    int width = cardWidth;
    content.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    int cardHeight = card.getMeasuredHeight();
    int tailHeight = Screen.dp(8f);
    int height = cardHeight + tailHeight;

    int x = Math.max(Screen.dp(12f), Math.min(screenWidth - width - Screen.dp(12f), anchorX - width / 2));
    int y = anchorTop - height - Screen.dp(2f);
    boolean below = y < Screen.getStatusBarHeight() + Screen.dp(4f);
    if (below) {
      y = anchorBottom + Screen.dp(26f); // under the bottom handle
      // (user 2026-11-24 video «куда делось меню»: a long selection reaching under the field put the bar over the
      // keyboard, half hidden) — never below what the chat shows: then it stays at the top of the screen
      android.graphics.Rect visible = new android.graphics.Rect();
      view.getWindowVisibleDisplayFrame(visible);
      int limit = visible.bottom - Screen.dp(64f) * Math.round(Math.max(1f, tgx101Scale()));
      if (y + height > limit) {
        y = Screen.getStatusBarHeight() + Screen.dp(4f);
        below = false; // no tail: it points at nothing on screen
        tail.setVisibility(View.INVISIBLE);
      } else {
        tail.setVisibility(View.VISIBLE);
      }
    } else {
      tail.setVisibility(View.VISIBLE);
    }
    barUnder = below;
    // the tail points at the start of the selection
    FrameLayout.LayoutParams cardParams = (FrameLayout.LayoutParams) card.getLayoutParams();
    cardParams.topMargin = below ? tailHeight : 0;
    FrameLayout.LayoutParams tailParams = (FrameLayout.LayoutParams) tail.getLayoutParams();
    tailParams.leftMargin = Math.max(Screen.dp(12f), Math.min(width - Screen.dp(28f), anchorX - x - Screen.dp(8f)));
    tailParams.topMargin = below ? 0 : cardHeight - Screen.dp(1f);
    tail.setPointingUp(below);

    showAt(x, y, width, height);
  }

  // The link: typed right here, in a field in place of the bar — the keyboard stays up (no dialog window)

  private void onLink (InputView input) {
    int start = input.getSelectionStart(), end = input.getSelectionEnd();
    if (start < 0 || end <= start) return;
    android.text.style.URLSpan[] links = input.getText().getSpans(start, end, android.text.style.URLSpan.class);
    if (links != null && links.length > 0) {
      // second press: the link is taken off
      input.tgx101SaveUndo();
      input.tgx101RunBarAction(() -> input.removeSpan(new org.drinkless.tdlib.TdApi.TextEntityTypeTextUrl(links[0].getURL())));
      return;
    }
    Context context = view.getContext();
    org.thunderdog.challegram.BaseActivity activity = org.thunderdog.challegram.tool.UI.getContext(context);
    if (activity == null) return;
    final int barWidth = barWidth(false), barX = (Screen.currentWidth() - barWidth) / 2, barY = lastY; // an address needs the width
    final org.thunderdog.challegram.widget.PopupLayout popup = new org.thunderdog.challegram.widget.PopupLayout(activity);
    popup.setNeedRootInsets();
    FrameLayout wrap = new FrameLayout(activity);
    wrap.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    wrap.setOnClickListener(v -> popup.hideWindow(false)); // a tap aside: no link

    LinearLayout field = new LinearLayout(activity);
    field.setOrientation(LinearLayout.HORIZONTAL);
    field.setGravity(Gravity.CENTER_VERTICAL);
    int pad = Screen.dp(5f);
    field.setPadding(pad, pad, pad, pad);
    field.setBackground(card(panelColor()));
    field.setClickable(true);
    android.widget.EditText url = new org.thunderdog.challegram.widget.Tgx101Field(activity);
    url.setSingleLine(true);
    url.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
    url.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    url.setHint(Lang.getString(R.string.URL));
    url.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
    url.setTextColor(Theme.textAccentColor());
    url.setHintTextColor(Theme.textDecentColor());
    url.setBackground(rounded(Theme.fillingColor(), 9f));
    url.setPadding(Screen.dp(10f), 0, Screen.dp(10f), 0);
    field.addView(url, new LinearLayout.LayoutParams(0, Screen.dp(34f), 1f));
    final boolean[] applied = {false};
    Runnable apply = () -> {
      String link = url.getText().toString().trim();
      if (link.isEmpty()) {
        popup.hideWindow(false);
        return;
      }
      if (!org.thunderdog.challegram.tool.Strings.isValidLink(link)) {
        url.setError(Lang.getString(R.string.URL));
        return;
      }
      applied[0] = true;
      input.tgx101LinkOpen = false;
      input.requestFocus();
      input.setSelection(start, end);
      input.tgx101SaveUndo();
      input.tgx101RunBarAction(() -> input.setSpanLink(link));
      popup.hideWindow(false);
    };
    TextView done = chip(activity, Lang.getString(R.string.CreateLinkDone), v -> apply.run());
    LinearLayout.LayoutParams doneParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(34f));
    doneParams.leftMargin = Screen.dp(4f);
    field.addView(done, doneParams);
    TextView cancel = chip(activity, "✕", v -> popup.hideWindow(false));
    field.addView(cancel, doneParams);
    url.setOnEditorActionListener((v, actionId, event) -> {
      apply.run();
      return true;
    });

    FrameLayout.LayoutParams fieldParams = new FrameLayout.LayoutParams(barWidth > 0 ? barWidth : ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    wrap.addView(field, fieldParams);
    // where the bar was (screen coordinates → this layer's)
    wrap.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
      @Override
      public void onLayoutChange (View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
        int[] location = new int[2];
        wrap.getLocationOnScreen(location);
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) field.getLayoutParams();
        int left = barX - location[0], top = barY - location[1];
        if (params.leftMargin != left || params.topMargin != top) {
          params.leftMargin = left;
          params.topMargin = top;
          field.setLayoutParams(params);
        }
      }
    });

    input.tgx101LinkOpen = true;
    if (window != null) {
      try { window.dismiss(); } catch (Throwable ignored) { }
      window = null;
    }
    popup.setDismissListener(p -> {
      input.tgx101LinkOpen = false;
      if (!applied[0]) {
        input.requestFocus(); // the keyboard goes straight back to the message
        input.tgx101SelectWithHandles(start, end);
      }
      if (input.hasSelection()) {
        reposition(); // the bar comes back to its place
      }
    });
    popup.showNonAnimatedView(wrap);
    url.requestFocus();
  }

  private int lastX, lastY, lastWidth;

  private void showAt (int x, int y, int width, int height) {
    lastX = x;
    lastY = y;
    lastWidth = width;
    // (Azrael 2026-12-16, «при разделении экрана при выделении текста не появляется меню»): x and y are of the screen, the
    // popup's are of our window — in the bottom half of a split screen the bar went that far below, off the window
    if (view != null) {
      int[] origin = new int[2];
      view.getRootView().getLocationOnScreen(origin);
      x -= origin[0];
      y -= origin[1];
    }
    if (window != null) {
      window.setContentView(content);
      window.update(x, y, width, height);
      content.requestLayout();
      return;
    }
    if (leavingContent == content) endLeaving(); // the same card again: its old window lets it go
    window = new PopupWindow(content, width, height, false);
    window.setTouchable(true);
    window.setOutsideTouchable(false);
    window.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
    window.setClippingEnabled(false);
    // no window of the system's own under the card: its square shadow showed past the rounded corners
    window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    if (android.os.Build.VERSION.SDK_INT >= 21) window.setElevation(0f);
    try {
      window.showAtLocation(view, Gravity.TOP | Gravity.LEFT, x, y);
      enter();
      watchField(true);
    } catch (Throwable t) {
      window = null;
    }
  }

  private static final class TailView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private boolean up;

    TailView (Context context, int color) {
      super(context);
      paint.setColor(color);
    }

    void setPointingUp (boolean up) {
      if (this.up != up) {
        this.up = up;
        invalidate();
      }
    }

    @Override
    protected void onDraw (Canvas c) {
      float w = getWidth(), h = getHeight();
      path.reset();
      if (up) {
        path.moveTo(0, h); path.lineTo(w / 2f, 0); path.lineTo(w, h);
      } else {
        path.moveTo(0, 0); path.lineTo(w / 2f, h); path.lineTo(w, 0);
      }
      path.close();
      c.drawPath(path, paint);
    }
  }

  private static GradientDrawable rounded (int color, float radiusDp) {
    GradientDrawable drawable = new GradientDrawable();
    drawable.setColor(color);
    drawable.setCornerRadius(Screen.dp(radiusDp));
    return drawable;
  }

  private static Drawable pressable (int color, float radiusDp) {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.LOLLIPOP) {
      return rounded(color, radiusDp); // Android 4: no ripple
    }
    return new RippleDrawable(ColorStateList.valueOf(ColorUtils.alphaColor(.18f, Theme.textAccentColor())), rounded(color, radiusDp), rounded(0xffffffff, radiusDp));
  }
}
