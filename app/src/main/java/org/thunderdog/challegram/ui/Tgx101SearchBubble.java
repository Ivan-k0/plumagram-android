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
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.MenuMoreWrap;
import org.thunderdog.challegram.navigation.NavigationLayout;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.ProgressComponentView;
import org.thunderdog.challegram.widget.Tgx101Morph;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-31 «экран как будто перестраивается… должно быть все плавно… сделать отдельным пузырем… из этого меню появляется
 * пузыречек, и в нем ты уже пишешь», approved mockup «Б»): the search in a chat is a bubble over the header, where the ⋮ menu was, and
 * the menu turns into it. The header, the pinned row, the messages and the field stay as they were; the keyboard comes with the bubble.
 *
 * It lies over the header, next to the screens, and goes along with its chat when the screens slide.
 */
final class Tgx101SearchBubble extends FrameLayout implements ViewTreeObserver.OnPreDrawListener, View.OnClickListener {
  private static final float GAP = 9f, ROW = 54f, CHIP = 36f, WIDE = 600f;

  private final MessagesController chat;
  private final EditText field;
  private final @Nullable ViewGroup.LayoutParams fieldParams; // the header's own, when it takes the field again
  private final GradientDrawable ground = new GradientDrawable();
  private final RectF shaded = new RectF();
  private final int shade = Tgx101ChoiceDrop.Holder.shade();
  private final float scale = Math.max(1f, Settings.tgx101UiScale());

  private final LinearLayout column, line, chips, second;
  private final HorizontalScrollView chipsScroll;
  private final ImageView sign, older, newer, close;
  private final TextView counter;
  private final ProgressComponentView progress;
  private final FrameLayout state;
  private final Chip date, author, type, only;

  private @Nullable Tgx101Morph morph;
  private boolean closing, gone, wide;

  Tgx101SearchBubble (MessagesController chat, EditText field) {
    super(chat.context());
    final Context context = chat.context();
    this.chat = chat;
    this.field = field;
    this.fieldParams = field.getLayoutParams();
    setPadding(shade, shade, shade, shade);
    setClipToPadding(false);
    setWillNotDraw(false);
    setClickable(true);

    line = new LinearLayout(context);
    line.setOrientation(LinearLayout.HORIZONTAL);
    line.setGravity(Gravity.CENTER_VERTICAL);
    line.setPadding(Screen.dp(12f), 0, Screen.dp(4f), 0);

    sign = new ImageView(context);
    sign.setImageResource(R.drawable.baseline_search_24);
    counter = new TextView(context);
    counter.setTypeface(Fonts.getRobotoRegular());
    counter.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f * Math.min(1.2f, scale));
    counter.setSingleLine(true);
    counter.setId(R.id.btn_search_counter);
    progress = new ProgressComponentView(context);
    progress.initCustom(4.5f, 0f, 10f);
    progress.forceFactor(1f);
    state = new FrameLayout(context);
    state.addView(counter, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
    state.addView(progress, new FrameLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f), Gravity.CENTER));
    older = button(R.id.btn_search_next, R.drawable.baseline_keyboard_arrow_up_24, R.string.Tgx101SearchOlder);
    newer = button(R.id.btn_search_prev, R.drawable.baseline_keyboard_arrow_down_24, R.string.Tgx101SearchNewer);
    close = button(R.id.btn_close, R.drawable.baseline_close_24, R.string.Tgx101SearchClose);

    chips = new LinearLayout(context);
    chips.setOrientation(LinearLayout.HORIZONTAL);
    chips.setPadding(Screen.dp(10f), 0, Screen.dp(4f), 0);
    date = new Chip(context, R.id.btn_search_jump, R.drawable.baseline_date_range_24, R.string.Tgx101SearchDate);
    author = new Chip(context, R.id.btn_search_by, R.drawable.baseline_person_24, R.string.Tgx101SearchFrom);
    type = new Chip(context, R.id.btn_search_setTypeFilter, R.drawable.tgx101_filter_24, R.string.Tgx101SearchType);
    only = new Chip(context, R.id.btn_search_onlyResult, R.drawable.baseline_text_search_variant_24, 0);
    only.setContentDescription(Lang.getString(R.string.Tgx101SearchOnly));
    final Chip[] all = {date, author, type};
    for (int i = 0; i < all.length; i++) {
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Math.round(Screen.dp(CHIP) * scale));
      if (Lang.rtl()) lp.leftMargin = Screen.dp(7f); else lp.rightMargin = Screen.dp(7f);
      chips.addView(all[Lang.rtl() ? all.length - 1 - i : i], lp);
    }
    chipsScroll = new HorizontalScrollView(context);
    chipsScroll.setHorizontalScrollBarEnabled(false);
    chipsScroll.setOverScrollMode(OVER_SCROLL_NEVER);
    chipsScroll.setFillViewport(true);
    chipsScroll.setHorizontalFadingEdgeEnabled(true);
    chipsScroll.setFadingEdgeLength(Screen.dp(16f));
    if (Lang.rtl()) chips.setGravity(Gravity.RIGHT);
    chipsScroll.addView(chips, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    // the last one stays in sight however long the chosen names are
    second = new LinearLayout(context);
    second.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Math.round(Screen.dp(CHIP) * scale));
    op.leftMargin = op.rightMargin = Screen.dp(10f);
    if (Lang.rtl()) op.rightMargin = 0; else op.leftMargin = 0;
    second.addView(chipsScroll, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    second.addView(only, Lang.rtl() ? 0 : 1, op);

    column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    addView(column, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    arrange(false);
    colors();
    sync();
  }

  private ImageView button (int id, int icon, int words) {
    ImageView view = new ImageView(getContext());
    view.setId(id);
    view.setImageResource(icon);
    view.setScaleType(ImageView.ScaleType.CENTER);
    view.setContentDescription(Lang.getString(words));
    Views.setClickable(view);
    org.thunderdog.challegram.support.Tgx101PressBubble.set(view);
    view.setOnClickListener(this);
    return view;
  }

  /** lying on its side the screen is wide and low: everything in one row */
  private void arrange (boolean wide) {
    this.wide = wide;
    final boolean focused = field.hasFocus();
    if (!focused || field.getParent() != line) {
      ViewGroup was = (ViewGroup) field.getParent();
      if (was != null) was.removeView(field);
    }
    final boolean rtl = Lang.rtl();
    for (View view : new View[] {sign, state, older, newer, close, second}) {
      if (view.getParent() != null) ((ViewGroup) view.getParent()).removeView(view);
    }
    if (line.getParent() == null) column.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(Screen.dp(ROW) * scale)));
    if (field.getParent() == null) {
      line.addView(field, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
      field.setPadding(Screen.dp(10f), 0, Screen.dp(8f), 0);
    }
    // round the field, which stays where it is with its focus: the ends change places in a right-to-left language
    final LinearLayout.LayoutParams icon = new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f));
    line.addView(sign, rtl ? line.getChildCount() : 0, icon);
    final View[] end = wide ? new View[] {second, state, older, newer, close} : new View[] {state, older, newer, close};
    for (int i = 0; i < end.length; i++) {
      final boolean isButton = end[i] instanceof ImageView;
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(isButton ? Screen.dp(end[i] == close ? 42f : 36f) : ViewGroup.LayoutParams.WRAP_CONTENT, isButton ? Screen.dp(42f) : ViewGroup.LayoutParams.WRAP_CONTENT);
      if (end[i] == second) {
        lp.width = 0;
        lp.weight = 1f;
      }
      if (end[i] == state) lp.leftMargin = lp.rightMargin = Screen.dp(4f);
      line.addView(end[i], rtl ? 0 : line.getChildCount(), lp);
    }
    if (!wide) column.addView(second, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    column.setPadding(0, 0, 0, wide ? 0 : Screen.dp(11f));
  }

  void colors () {
    final int icon = Theme.getColor(ColorId.icon), text = Theme.textAccentColor();
    final int color = color();
    ground.setColor(color);
    ground.setCornerRadius(radius());
    ground.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(androidx.core.graphics.ColorUtils.calculateLuminance(color) < .5));
    for (ImageView view : new ImageView[] {sign, older, newer, close}) view.setColorFilter(icon);
    counter.setTextColor(Theme.textDecentColor());
    field.setTextColor(text);
    field.setHintTextColor(Theme.textDecentColor());
    for (Chip chip : new Chip[] {date, author, type, only}) chip.colors();
    invalidate();
  }

  private static int color () {
    return Theme.tgx101WindowColor(Theme.headerFloatBackgroundColor(), Theme.isDark());
  }

  private static float radius () {
    return Screen.dp(MenuMoreWrap.TGX101_RADIUS);
  }

  /** «Date», «From», «Type»: what was chosen stands in its place, in the accent colour */
  private static final class Chip extends LinearLayout {
    private final ImageView icon;
    private final @Nullable TextView words;
    private final int name;
    private final GradientDrawable ground = new GradientDrawable();
    private boolean on;

    Chip (Context context, int id, int icon, int name) {
      super(context);
      this.name = name;
      setId(id);
      setOrientation(HORIZONTAL);
      setGravity(Gravity.CENTER);
      setPadding(Screen.dp(name != 0 ? 10f : 11f), 0, Screen.dp(name != 0 ? 13f : 11f), 0);
      this.icon = new ImageView(context);
      this.icon.setImageResource(icon);
      addView(this.icon, new LayoutParams(Screen.dp(20f), Screen.dp(20f)));
      if (name != 0) {
        words = new TextView(context);
        words.setTypeface(Fonts.getRobotoRegular());
        words.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f * Math.max(1f, Settings.tgx101UiScale()));
        words.setSingleLine(true);
        words.setEllipsize(TextUtils.TruncateAt.END);
        words.setMaxWidth(Screen.dp(150f));
        words.setText(Lang.getString(name));
        LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (Lang.rtl()) lp.rightMargin = Screen.dp(6f); else lp.leftMargin = Screen.dp(6f);
        addView(words, Lang.rtl() ? 0 : 1, lp);
      } else {
        words = null;
      }
      ground.setCornerRadius(Screen.dp(100f));
      me.vkryl.android.ViewUtils.setBackground(this, ground);
      setClickable(true);
    }

    void set (int icon, @Nullable CharSequence chosen, boolean on) {
      if (icon != 0) this.icon.setImageResource(icon);
      if (words != null) {
        words.setText(chosen != null ? chosen : Lang.getString(name));
        setContentDescription(chosen != null ? Lang.getString(name) + ", " + chosen : Lang.getString(name));
      }
      this.on = on;
      setSelected(on);
      colors();
    }

    void colors () {
      final int accent = Theme.getColor(ColorId.textNeutral);
      ground.setColor(ColorUtils.alphaColor((on ? .17f : .08f) + (isPressed() ? .08f : 0f), on ? accent : Theme.textAccentColor()));
      icon.setColorFilter(on ? accent : Theme.getColor(ColorId.icon));
      if (words != null) words.setTextColor(on ? accent : Theme.textAccentColor());
    }

    @Override
    protected void drawableStateChanged () {
      super.drawableStateChanged();
      if (icon != null) colors();
    }
  }

  /** all that is seen in it, as the chat has it now */
  void sync () {
    if (closing) return;
    final boolean picks = chat.tgx101SearchPicksAuthor(); // names are looked for now, not messages
    final boolean busy = !picks && chat.tgx101SearchBusy();
    final CharSequence words = chat.tgx101SearchCounter();
    counter.setText(words);
    counter.setVisibility(busy ? INVISIBLE : VISIBLE);
    progress.setVisibility(busy ? VISIBLE : GONE);
    state.setVisibility(busy || (!picks && !TextUtils.isEmpty(words)) ? VISIBLE : GONE);
    final boolean next = chat.tgx101SearchCanMove(true), prev = chat.tgx101SearchCanMove(false);
    final boolean arrows = !picks && (next || prev); // one message is found: there is nowhere to go
    older.setVisibility(arrows ? VISIBLE : GONE);
    newer.setVisibility(arrows ? VISIBLE : GONE);
    older.setEnabled(next);
    newer.setEnabled(prev);
    older.setAlpha(next ? 1f : .35f);
    newer.setAlpha(prev ? 1f : .35f);
    final CharSequence from = chat.tgx101SearchAuthor(), what = chat.tgx101SearchType();
    author.setVisibility(chat.tgx101SearchHasAuthors() ? VISIBLE : GONE);
    author.set(0, from, from != null || picks);
    type.set(chat.tgx101SearchTypeIcon(), what, what != null);
    only.setVisibility(!picks && chat.tgx101SearchCanFilter() ? VISIBLE : GONE);
    only.set(0, null, chat.inOnlyFoundMode());
    date.set(0, null, false);
  }

  @Override
  public void onClick (View v) {
    if (closing) return;
    if (v == close) chat.tgx101CloseSearch(); else if (v == older || v == newer) chat.onClick(v); else chat.tgx101SearchPressed(v.getId());
  }

  // Its place

  private int top () {
    return HeaderView.getTopOffset() + Screen.dp(4f) - shade;
  }

  /** how far down it goes from the header's bottom */
  int under () {
    return closing || getHeight() == 0 ? 0 : Math.max(0, getTop() + getHeight() - shade - HeaderView.getSize(true) + Screen.dp(8f));
  }

  void show (ViewGroup root, @Nullable Tgx101Morph morph, boolean animated) {
    for (View view : new View[] {date, author, type, only}) view.setOnClickListener(this);
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT);
    lp.leftMargin = lp.rightMargin = Screen.dp(GAP) - shade;
    lp.topMargin = top();
    arrange(root.getWidth() >= Screen.dp(WIDE));
    root.addView(this, lp);
    // in its place at once: the menu turns into it in this very frame, and the field needs it for the keyboard
    final int width = root.getWidth() - lp.leftMargin - lp.rightMargin;
    if (root.getWidth() > 0) {
      measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
      layout(lp.leftMargin, lp.topMargin, lp.leftMargin + width, lp.topMargin + getMeasuredHeight());
    }
    getViewTreeObserver().addOnPreDrawListener(this);
    if (animated && morph != null) {
      morph.keepCardFocused();
      if (morph.start(root, this, new Rect(shade, shade, shade, shade), false, false, radius(), color(), Tgx101ChoiceDrop.Holder::shade, () -> {
        this.morph = null;
        came = true;
      })) this.morph = morph;
    }
    if (animated && this.morph == null) {
      setPivotX(Lang.rtl() ? shade : width - shade);
      setPivotY(shade);
      setAlpha(0f);
      setScaleX(.94f);
      setScaleY(.94f);
      animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(PopupLayout.tgx101RealDuration(getContext(), PopupLayout.TGX101_MENU_IN_MS)).setInterpolator(PopupLayout.TGX101_IN_CURVE).withEndAction(() -> came = true).start();
    } else if (this.morph == null) {
      came = true;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("search bubble: " + (this.morph != null ? "from the menu" : animated ? "by itself" : "at once") + ", " + getWidth() + "x" + getHeight() + (wide ? ", one row" : ""));
  }

  private boolean came;

  void hide (boolean animated) {
    if (closing) {
      if (!animated) remove(); // opened again before it was gone: the field is needed
      return;
    }
    closing = true;
    if (morph != null) morph.finish();
    animate().cancel();
    if (!animated || getVisibility() != VISIBLE || !isAttachedNow()) {
      remove();
      return;
    }
    setPivotX(Lang.rtl() ? shade : getWidth() - shade);
    setPivotY(shade);
    animate().alpha(0f).scaleX(.94f).scaleY(.94f).setDuration(PopupLayout.tgx101RealDuration(getContext(), PopupLayout.TGX101_MENU_OUT_MS)).setInterpolator(PopupLayout.TGX101_DIM_CURVE).withEndAction(this::remove).start();
  }

  private boolean isAttachedNow () {
    return androidx.core.view.ViewCompat.isAttachedToWindow(this);
  }

  private void remove () {
    if (gone) return;
    gone = true;
    closing = true;
    if (getViewTreeObserver().isAlive()) getViewTreeObserver().removeOnPreDrawListener(this);
    animate().cancel();
    if (getParent() != null) ((ViewGroup) getParent()).removeView(this);
    if (field.getParent() == line) {
      line.removeView(field);
      if (fieldParams != null) field.setLayoutParams(fieldParams);
      field.setPadding(0, 0, 0, 0);
    }
    chat.tgx101SearchBubbleGone(this);
  }

  boolean isClosing () {
    return closing;
  }

  /** it is over all the screens, and its chat is one of them: it goes where the chat goes, and out of sight under another screen */
  @Override
  public boolean onPreDraw () {
    if (closing) return true;
    if (!chat.inSearchMode() || chat.isDestroyed()) { // the chat was left some other way
      setAlpha(0f);
      closing = true;
      post(this::remove);
      return true;
    }
    final FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) getLayoutParams();
    if (lp.topMargin != top()) {
      lp.topMargin = top();
      post(this::requestLayout);
    }
    View screen = chat.getWrapUnchecked();
    while (screen != null && screen.getParent() != getParent() && !(screen.getParent() instanceof NavigationLayout)) screen = screen.getParent() instanceof View ? (View) screen.getParent() : null;
    float x = 0f, seen = 0f;
    if (screen != null && screen.getVisibility() == VISIBLE) {
      x = screen.getTranslationX();
      seen = screen.getAlpha();
      final ViewGroup screens = (ViewGroup) screen.getParent();
      if (screens instanceof NavigationLayout) {
        for (int i = screens.indexOfChild(screen) + 1; i < screens.getChildCount(); i++) {
          final View over = screens.getChildAt(i);
          if (over.getVisibility() != VISIBLE || !(over.getTag() instanceof org.thunderdog.challegram.navigation.ViewController<?>)) continue;
          final float covers = over.getAlpha() * (1f - Math.min(1f, Math.abs(over.getTranslationX()) / Math.max(1, screens.getWidth()))) * (1f - Math.min(1f, Math.abs(over.getTranslationY()) / Math.max(1, screens.getHeight())));
          seen *= 1f - covers;
          x = 0f; // it only fades: under another screen the chat moves by a part of the way
        }
      }
    }
    if (morph != null) {
      if (x == 0f && seen == 1f) return true;
      morph.finish();
    }
    if (getTranslationX() != x) setTranslationX(x);
    if (came && getAlpha() != seen) setAlpha(seen);
    final int visibility = seen > 0f ? VISIBLE : INVISIBLE;
    if (getVisibility() != visibility) setVisibility(visibility);
    return true;
  }

  @Override
  protected void onConfigurationChanged (Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    post(() -> {
      if (gone || getParent() == null) return;
      final boolean wide = ((View) getParent()).getWidth() >= Screen.dp(WIDE);
      if (wide != this.wide) arrange(wide);
    });
  }

  @Override
  protected void onSizeChanged (int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    chat.tgx101PlaceSearchAuthors();
  }

  @Override
  public boolean dispatchTouchEvent (MotionEvent e) {
    if (closing) return false;
    if (e.getAction() == MotionEvent.ACTION_DOWN && (e.getX() < shade || e.getY() < shade || e.getX() > getWidth() - shade || e.getY() > getHeight() - shade)) return false; // its shadow takes no touches
    return super.dispatchTouchEvent(e);
  }

  @Override
  protected void onDraw (Canvas canvas) {
    shaded.set(shade, shade, getWidth() - shade, getHeight() - shade);
    Tgx101ChoiceDrop.Holder.shade(canvas, shaded, radius(), 1f);
    ground.setBounds(shade, shade, getWidth() - shade, getHeight() - shade);
    ground.draw(canvas);
  }
}
