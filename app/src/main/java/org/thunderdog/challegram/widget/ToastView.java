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
 * File created on 14/11/2016
 */
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;

import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

public class ToastView extends NoScrollTextView {
  public ToastView (Context context) {
    super(context);

    setTypeface(Fonts.getRobotoRegular());
    setTextColor(0xffffffff);
    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    setPadding(Screen.dp(10f), Screen.dp(10f), Screen.dp(10f), Screen.dp(10f));
    setGravity(Gravity.CENTER);

    setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  private boolean tgx101Plate;

  /** TGx101: a dark rounded plate with an icon before the text */
  public void tgx101SetPlate (int icon) {
    tgx101Plate = true;
    final float scale = Math.min(1.5f, Math.max(1f, org.thunderdog.challegram.unsorted.Settings.tgx101UiScale())); // with the menus
    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f * scale);
    setMaxWidth(Screen.currentWidth() - Screen.dp(32f));
    setPadding(Screen.dp(14f), Screen.dp(12f), Screen.dp(18f), Screen.dp(12f));
    android.graphics.drawable.Drawable d = getResources().getDrawable(icon).mutate();
    d.setColorFilter(0xff8fd0ff, android.graphics.PorterDuff.Mode.SRC_IN);
    d.setBounds(0, 0, Math.round(Screen.dp(20f) * scale), Math.round(Screen.dp(20f) * scale));
    setCompoundDrawables(d, null, null, null);
    setCompoundDrawablePadding(Screen.dp(10f));
  }

  @Override
  protected void onDraw (Canvas c) {
    RectF rectF = Paints.getRectF();
    int width = getMeasuredWidth();
    int height = getMeasuredHeight();
    int radius = Screen.dp(tgx101Plate ? 14f : 10f);
    rectF.set(0, 0, width, height);
    c.drawRoundRect(rectF, radius, radius, Paints.fillingPaint(tgx101Plate ? (org.thunderdog.challegram.theme.Theme.isDark() ? 0xff34495a : 0xff22313d) : 0xa0000000));
    // (user 2026-12-30 «всплывающие менюшки вверху тоже надо с таким ободочком… на тёмном фоне не видно»)
    float edge = org.thunderdog.challegram.theme.Theme.tgx101WindowEdgeWidth() / 2f;
    rectF.inset(edge, edge);
    c.drawRoundRect(rectF, radius - edge, radius - edge, Paints.strokeSmallPaint(org.thunderdog.challegram.theme.Theme.tgx101WindowEdge(org.thunderdog.challegram.theme.Theme.isDark())));

    super.onDraw(c);
  }
}
