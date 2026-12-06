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
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;

/**
 * TGx101 (user 2026-12-07, mockup «А. Скрепка со значком»): the paper clip of an input field with a small smiley in its
 * corner — a tap opens the attachments, a hold the emoji (Settings → «Смайлы — удержанием скрепки»). The smiley sits in
 * a ring cut out of the clip, so it reads on any field; the view's tint goes to the clip only, the smiley keeps the accent.
 */
public final class Tgx101ClipEmojiDrawable extends Drawable {
  private final Drawable clip, smile;
  private final Paint clear = new Paint(Paint.ANTI_ALIAS_FLAG);

  public Tgx101ClipEmojiDrawable (Context context) {
    clip = ContextCompat.getDrawable(context, R.drawable.deproko_baseline_attach_26).mutate();
    smile = ContextCompat.getDrawable(context, R.drawable.deproko_baseline_insert_emoticon_26).mutate();
    clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
  }

  /** the clip of a field as the setting wants it: with the smiley when a hold opens the emoji, plain otherwise */
  public static void apply (android.widget.ImageView view) {
    if (view == null) return;
    boolean combined = org.thunderdog.challegram.unsorted.Settings.instance().tgx101EmojiOnAttachHold();
    Object tag = view.getTag(R.id.btn_tgx101EmojiOnAttachHold);
    if (tag instanceof Boolean && (Boolean) tag == combined) return;
    view.setTag(R.id.btn_tgx101EmojiOnAttachHold, combined);
    if (combined) {
      view.setImageDrawable(new Tgx101ClipEmojiDrawable(view.getContext()));
    } else {
      view.setImageResource(R.drawable.deproko_baseline_attach_26);
    }
  }

  @Override
  public int getIntrinsicWidth () {
    return clip.getIntrinsicWidth();
  }

  @Override
  public int getIntrinsicHeight () {
    return clip.getIntrinsicHeight();
  }

  @Override
  public void draw (@NonNull Canvas c) {
    android.graphics.Rect b = getBounds();
    int w = b.width(), h = b.height();
    int saved = c.saveLayer(b.left, b.top, b.right, b.bottom, null);
    clip.setBounds(b);
    clip.draw(c);
    int badge = Screen.dp(13f);
    float cx = b.right - badge / 2f + Screen.dp(1f), cy = b.bottom - badge / 2f;
    c.drawCircle(cx, cy, badge / 2f + Screen.dp(1.5f), clear); // the ring around the smiley
    c.restoreToCount(saved);
    smile.setColorFilter(new PorterDuffColorFilter(Theme.getColor(ColorId.iconActive), PorterDuff.Mode.SRC_IN));
    smile.setBounds((int) (cx - badge / 2f), (int) (cy - badge / 2f), (int) (cx + badge / 2f), (int) (cy + badge / 2f));
    smile.draw(c);
  }

  @Override
  public void setAlpha (int alpha) {
    clip.setAlpha(alpha);
    smile.setAlpha(alpha);
  }

  @Override
  public void setColorFilter (@Nullable ColorFilter colorFilter) {
    clip.setColorFilter(colorFilter); // the field's icon colour; the smiley stays the accent
    invalidateSelf();
  }

  @Override
  public int getOpacity () {
    return PixelFormat.TRANSLUCENT;
  }
}
