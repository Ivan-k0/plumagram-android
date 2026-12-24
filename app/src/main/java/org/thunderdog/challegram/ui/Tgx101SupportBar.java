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
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.Tgx101Badges;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;

/** TGx101 (user 2026-12-24, mockup «Поддержка PlumaGram»): a tap on a supporter's badge — whose it is, and «More» */
final class Tgx101SupportBar extends LinearLayout {
  private static final long SHOW_MS = 4500;
  private final Runnable hide = this::hide;
  private boolean hiding;

  private Tgx101SupportBar (ViewController<?> c, String name, int badge) {
    super(c.context());
    Context context = c.context();
    setOrientation(HORIZONTAL);
    setGravity(Gravity.CENTER_VERTICAL);
    setPadding(Screen.dp(14f), 0, Screen.dp(4f), 0);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(org.thunderdog.challegram.theme.Theme.isDark() ? 0xff34495a : 0xff22313d);
    bg.setCornerRadius(Screen.dp(14f));
    setBackground(bg);
    ImageView icon = new ImageView(context);
    icon.setImageResource(Tgx101Badges.icon(badge));
    icon.setColorFilter(Tgx101Badges.color(badge, 0xffffffff));
    TextView text = new TextView(context);
    text.setText(Lang.getString(R.string.Tgx101SupportBy, name));
    text.setTextColor(0xffffffff);
    text.setTypeface(Fonts.getRobotoRegular());
    text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    text.setMaxLines(2);
    text.setEllipsize(android.text.TextUtils.TruncateAt.END);
    text.setPadding(Screen.dp(10f), Screen.dp(12f), Screen.dp(4f), Screen.dp(12f));
    TextView more = new TextView(context);
    more.setText(Lang.getString(R.string.Tgx101SupportMore));
    more.setTextColor(0xff8fd0ff);
    more.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    more.setTypeface(Fonts.getRobotoMedium());
    more.setSingleLine(true);
    more.setGravity(Gravity.CENTER);
    more.setPadding(Screen.dp(10f), 0, Screen.dp(10f), 0);
    more.setMinHeight(Screen.dp(48f));
    more.setOnClickListener(v -> {
      hide();
      c.navigateTo(new Tgx101SupportController(c.context(), c.tdlib()));
    });
    Views.setClickable(more);
    addView(icon, new LayoutParams(Screen.dp(24f), Screen.dp(24f)));
    addView(text, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    addView(more, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    setOnClickListener(v -> hide());
  }

  /** a second tap on the badge puts the bar away */
  static void toggle (FrameLayout parent, ViewController<?> c, String name, int badge, int bottomInset) {
    for (int i = parent.getChildCount() - 1; i >= 0; i--) {
      if (parent.getChildAt(i) instanceof Tgx101SupportBar && !((Tgx101SupportBar) parent.getChildAt(i)).hiding) {
        ((Tgx101SupportBar) parent.getChildAt(i)).hide();
        return;
      }
    }
    Tgx101SupportBar bar = new Tgx101SupportBar(c, name, badge);
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    lp.setMargins(Screen.dp(12f), 0, Screen.dp(12f), Screen.dp(14f) + bottomInset);
    bar.setAlpha(0f);
    bar.setTranslationY(Screen.dp(12f));
    parent.addView(bar, lp);
    bar.animate().alpha(1f).translationY(0f).setDuration(160);
    bar.postDelayed(bar.hide, SHOW_MS);
  }

  private void hide () {
    if (hiding) return;
    hiding = true;
    removeCallbacks(hide);
    animate().alpha(0f).translationY(Screen.dp(12f)).setDuration(140).withEndAction(() -> {
      ViewGroup parent = (ViewGroup) getParent();
      if (parent != null) parent.removeView(this);
    });
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    removeCallbacks(hide);
    if (!hiding) { // the profile was left: it isn't there on coming back
      hiding = true;
      post(() -> {
        ViewGroup parent = (ViewGroup) getParent();
        if (parent != null) parent.removeView(this);
      });
    }
  }
}
