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
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.BackgroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.chat.Tgx101SelectionBar;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;

import java.util.List;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-27, mockup «Настройка меню над выделенным текстом», variant А): the top of the page — «When writing» /
 * «When reading», the menu itself as it is in the chat, and how the styles are shown. The buttons follow in the list below.
 */
final class Tgx101BarBoard extends LinearLayout {
  interface Listener {
    void onTab (boolean writing);
    void onStylesInList (boolean inList);
  }

  private final Listener listener;
  private final TabRow tabRow;
  private final TextView[] tabs = new TextView[2];
  private float tabAt = -1f, tabFrom; // 0 — the first tab, 1 — the second
  private final LinearLayout stage; // the menu and the text it stands over
  private final TextView stylesTitle;
  private final LinearLayout cards;
  private boolean writing, shownWriting;

  Tgx101BarBoard (Context context, Listener listener) {
    super(context);
    this.listener = listener;
    setOrientation(VERTICAL);
    setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    setPadding(0, Screen.dp(12f), 0, 0);
    tabRow = new TabRow(context);
    tabRow.setOrientation(HORIZONTAL);
    for (int i = 0; i < tabs.length; i++) {
      final boolean write = i == 0;
      TextView t = tabs[i] = new TextView(context);
      t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
      t.setTypeface(Fonts.getRobotoMedium());
      t.setGravity(Gravity.CENTER);
      t.setSingleLine(true);
      t.setEllipsize(TextUtils.TruncateAt.END);
      t.setPadding(Screen.dp(8f), 0, Screen.dp(8f), 0);
      t.setOnClickListener(v -> {
        if (write != writing) listener.onTab(write);
      });
      tabRow.addView(t, new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    }
    LayoutParams tabParams = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(36f));
    tabParams.leftMargin = tabParams.rightMargin = Screen.dp(14f);
    addView(tabRow, tabParams);

    stage = new LinearLayout(context);
    stage.setOrientation(VERTICAL);
    stage.setGravity(Gravity.CENTER_HORIZONTAL);
    stage.setPadding(0, Screen.dp(14f), 0, Screen.dp(14f));
    LayoutParams stageParams = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    stageParams.topMargin = Screen.dp(12f);
    addView(stage, stageParams);

    stylesTitle = new TextView(context);
    stylesTitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
    stylesTitle.setTypeface(Fonts.getRobotoMedium());
    stylesTitle.setPadding(Screen.dp(16f), Screen.dp(14f), Screen.dp(16f), Screen.dp(8f));
    addView(stylesTitle, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    cards = new LinearLayout(context);
    cards.setOrientation(HORIZONTAL);
    LayoutParams cardsParams = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    if (Screen.currentWidth() > Screen.dp(480f)) {
      cardsParams.width = Screen.dp(440f);
      cardsParams.gravity = Gravity.CENTER_HORIZONTAL;
    }
    cards.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
    addView(cards, cardsParams);
  }

  /** @param styles the shown styles, null when reading; @param withMenu false — the menu over the text is Android's own (before 6) */
  void bind (boolean writing, List<String> words, List<String> others, @Nullable List<Integer> styles, boolean inList, boolean withMenu) {
    this.writing = writing;
    int accent = Theme.getColor(ColorId.textNeutral);
    for (int i = 0; i < tabs.length; i++) {
      tabs[i].setText(Lang.getString(i == 0 ? R.string.Tgx101BarTabWrite : R.string.Tgx101BarTabRead));
      tabs[i].setSelected((i == 0) == writing);
    }
    if (tabAt == -1f) tabAt = writing ? 0f : 1f; // later it goes there with the page, see showSlide
    updateTabs();
    HorizontalScrollView before = findScroll(stage);
    int scrolled = before != null && this.shownWriting == writing ? before.getScrollX() : 0;
    this.shownWriting = writing;
    stage.removeAllViews();
    stage.setVisibility(withMenu ? VISIBLE : GONE);
    if (withMenu) {
      stage.setBackgroundColor(ColorUtils.alphaColor(.08f, accent));
      View menu = Tgx101SelectionBar.picture(getContext(), words, others, styles, inList);
      stage.addView(menu, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      stage.addView(sample(), sampleParams());
      HorizontalScrollView scroll = findScroll(menu);
      if (scroll != null && scrolled > 0) scroll.post(() -> scroll.scrollTo(scrolled, 0)); // a switch below doesn't throw it back
    }
    boolean choice = withMenu && writing;
    stylesTitle.setVisibility(choice ? VISIBLE : GONE);
    cards.setVisibility(choice ? VISIBLE : GONE);
    if (choice) {
      stylesTitle.setText(Lang.getString(R.string.Tgx101BarStylesLook));
      stylesTitle.setTextColor(Theme.getColor(ColorId.background_textLight));
      cards.removeAllViews();
      addCard(false, !inList);
      addCard(true, inList);
    }
  }

  // The way from one tab to the other

  private void updateTabs () {
    int accent = Theme.getColor(ColorId.textNeutral);
    for (int i = 0; i < tabs.length; i++) tabs[i].setTextColor(ColorUtils.fromToArgb(Theme.textAccentColor(), accent, i == 0 ? 1f - tabAt : tabAt));
    tabRow.invalidate();
  }

  int tabsBottom () {
    return tabRow.getBottom() + Screen.dp(12f);
  }

  void startSlide () {
    tabFrom = tabAt;
  }

  /** the plate under the tab goes with the page below */
  void showSlide (float progress, float shift) {
    tabAt = tabFrom + ((writing ? 0f : 1f) - tabFrom) * progress;
    updateTabs();
    for (int i = 1; i < getChildCount(); i++) getChildAt(i).setTranslationX(shift);
  }

  private final class TabRow extends LinearLayout {
    private final GradientDrawable track = new GradientDrawable(), plate = new GradientDrawable();

    TabRow (Context context) {
      super(context);
    }

    @Override
    protected void dispatchDraw (Canvas c) {
      int w = getWidth(), h = getHeight(), edge = Screen.dp(3f), half = w / 2;
      track.setColor(Theme.fillingColor());
      track.setCornerRadius(h / 2f);
      track.setBounds(0, 0, w, h);
      track.draw(c);
      int left = Math.round((w - half) * Math.max(0f, tabAt));
      plate.setColor(ColorUtils.alphaColor(.18f, Theme.getColor(ColorId.textNeutral)));
      plate.setCornerRadius(h / 2f - edge);
      plate.setBounds(left + edge, edge, left + half - edge, h - edge);
      plate.draw(c);
      super.dispatchDraw(c);
    }
  }

  // The styles as icons or as a list: the menu changes its height, what is below follows it

  private long stageStartedAt;
  private int stageFrom, stageTo;

  private final Runnable stageTick = new Runnable() {
    @Override
    public void run () {
      long time = android.view.animation.AnimationUtils.currentAnimationTimeMillis();
      if (stageStartedAt == 0) stageStartedAt = time;
      float t = Math.min(1f, (time - stageStartedAt) / 240f), p = 1f - (1f - t) * (1f - t) * (1f - t);
      stage.getLayoutParams().height = t < 1f ? Math.round(stageFrom + (stageTo - stageFrom) * p) : ViewGroup.LayoutParams.WRAP_CONTENT;
      stage.requestLayout();
      View menu = stage.getChildAt(0);
      if (menu != null) {
        menu.setAlpha(p);
        menu.setScaleX(.94f + .06f * p);
        menu.setScaleY(.94f + .06f * p);
      }
      if (t < 1f) androidx.core.view.ViewCompat.postOnAnimation(Tgx101BarBoard.this, this);
    }
  };

  /** right before the menu is drawn in its other look */
  void startStage () {
    stageFrom = stage.getHeight();
  }

  void showStage () {
    if (stageFrom <= 0 || (android.os.Build.VERSION.SDK_INT >= 26 && !android.animation.ValueAnimator.areAnimatorsEnabled())) return;
    removeCallbacks(stageTick);
    stage.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
    stage.measure(MeasureSpec.makeMeasureSpec(getWidth(), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    stageTo = stage.getMeasuredHeight();
    stageStartedAt = 0;
    stageTick.run();
  }

  private TextView sample () {
    TextView text = new TextView(getContext());
    String source = Lang.getString(writing ? R.string.Tgx101BarSampleWrite : R.string.Tgx101BarSampleRead);
    int start = source.indexOf('['), end = source.indexOf(']');
    SpannableStringBuilder b = new SpannableStringBuilder(source.replace("[", "").replace("]", ""));
    if (start != -1 && end > start) b.setSpan(new BackgroundColorSpan(ColorUtils.alphaColor(.3f, Theme.getColor(ColorId.textLink))), start, end - 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    text.setText(b);
    text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    text.setTypeface(Fonts.getRobotoRegular());
    text.setTextColor(Theme.textAccentColor());
    text.setGravity(Gravity.CENTER_VERTICAL);
    text.setPadding(Screen.dp(16f), Screen.dp(9f), Screen.dp(16f), Screen.dp(9f));
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(Theme.fillingColor());
    bg.setCornerRadius(Screen.dp(writing ? 20f : 14f));
    text.setBackgroundDrawable(bg);
    return text;
  }

  private LayoutParams sampleParams () {
    // the field is as wide as the menu over it, a message is as wide as its text
    int width = writing ? Math.min(Screen.currentWidth() - Screen.dp(12f), Screen.dp(480f)) : ViewGroup.LayoutParams.WRAP_CONTENT;
    LayoutParams p = new LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT);
    p.topMargin = Screen.dp(writing ? 6f : 2f);
    return p;
  }

  private void addCard (boolean list, boolean chosen) {
    Context context = getContext();
    int accent = Theme.getColor(ColorId.textNeutral), word = Tgx101SelectionBar.pictureWordColor();
    LinearLayout card = new LinearLayout(context);
    card.setOrientation(VERTICAL);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(Theme.fillingColor());
    bg.setCornerRadius(Screen.dp(12f));
    bg.setStroke(Screen.dp(chosen ? 2f : 1f), chosen ? accent : Theme.separatorColor());
    card.setBackgroundDrawable(bg);

    LinearLayout look = new LinearLayout(context);
    look.setGravity(Gravity.CENTER);
    if (list) {
      look.setOrientation(VERTICAL);
      int[] ids = {R.id.btn_bold, R.id.btn_italic, R.id.btn_monospace};
      for (int id : ids) {
        TextView name = new TextView(context);
        name.setText(Lang.getString(id == R.id.btn_monospace ? R.string.Tgx101FormatMonoShort : Tgx101FormatMenuController.nameOf(id)));
        name.setTypeface(id == R.id.btn_bold ? Fonts.getRobotoBold() : id == R.id.btn_italic ? Fonts.getRobotoItalic() : Fonts.getRobotoMono());
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        name.setTextColor(word);
        name.setSingleLine(true);
        look.addView(name, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      }
    } else {
      look.setOrientation(HORIZONTAL);
      int[] ids = {R.id.btn_bold, R.id.btn_italic, R.id.btn_monospace, R.id.btn_strikethrough};
      for (int id : ids) {
        ImageView icon = new ImageView(context);
        icon.setImageResource(Tgx101FormatMenuController.iconOf(id));
        icon.setColorFilter(word);
        icon.setScaleType(ImageView.ScaleType.CENTER);
        look.addView(icon, new LayoutParams(Screen.dp(30f), Screen.dp(30f)));
      }
    }
    card.addView(look, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(68f)));

    TextView title = new TextView(context);
    title.setText(Lang.getString(list ? R.string.Tgx101BarStylesList : R.string.Tgx101BarStylesIcons));
    title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
    title.setTypeface(chosen ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
    title.setTextColor(chosen ? accent : Theme.textAccentColor());
    title.setGravity(Gravity.CENTER);
    title.setSingleLine(true);
    card.addView(title, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(30f)));

    card.setSelected(chosen);
    Views.setClickable(card);
    card.setOnClickListener(v -> {
      if (!chosen) listener.onStylesInList(list);
    });
    LayoutParams p = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    if (cards.getChildCount() > 0) p.leftMargin = Screen.dp(10f);
    cards.addView(card, p);
  }

  private static @Nullable HorizontalScrollView findScroll (View view) {
    if (view instanceof HorizontalScrollView) return (HorizontalScrollView) view;
    if (view instanceof ViewGroup) {
      for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
        HorizontalScrollView found = findScroll(((ViewGroup) view).getChildAt(i));
        if (found != null) return found;
      }
    }
    return null;
  }

  /** the menu's words were scrolled and are under this point of the screen: a swipe there scrolls them back, it isn't «back» */
  boolean scrollsBackAt (float screenX, float screenY) {
    HorizontalScrollView scroll = findScroll(stage);
    if (scroll == null || scroll.getScrollX() <= 0) return false;
    int[] at = new int[2];
    scroll.getLocationOnScreen(at);
    return screenX >= at[0] && screenX <= at[0] + scroll.getWidth() && screenY >= at[1] && screenY <= at[1] + scroll.getHeight();
  }
}
