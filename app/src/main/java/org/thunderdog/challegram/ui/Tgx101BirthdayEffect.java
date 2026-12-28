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

import android.graphics.Canvas;
import android.graphics.PointF;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.loader.gif.GifFile;
import org.thunderdog.challegram.loader.gif.GifReceiver;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;

/**
 * TGx101 (user 2026-12-29 «макеты хорошо»): in the profile on the day — a festive animation bursts from the birthday's row
 * and the years, in big live digits, grow out of it and fly up. The sets and the motion are Telegram's own.
 */
final class Tgx101BirthdayEffect extends View {
  private static final long DURATION = 4200;
  private static final String[] BURSTS = {"\uD83C\uDF89", "\uD83C\uDF86", "\uD83C\uDF88"};
  private static Tgx101BirthdayEffect current;

  private final BaseActivity activity;
  private final GifReceiver burst;
  private final GifFile burstFile;
  private final GifReceiver[] digits;
  private final PointF from;
  private long startedAt;

  private Tgx101BirthdayEffect (BaseActivity activity, Tdlib tdlib, PointF from, TdApi.Sticker burst, TdApi.Sticker[] digits) {
    super(activity);
    this.activity = activity;
    this.from = from;
    this.burst = new GifReceiver(this);
    this.burstFile = file(tdlib, burst, true);
    this.digits = new GifReceiver[digits.length];
    for (int i = 0; i < digits.length; i++) {
      this.digits[i] = new GifReceiver(this);
      this.digits[i].requestFile(file(tdlib, digits[i], false));
    }
  }

  private static GifFile file (Tdlib tdlib, TdApi.Sticker sticker, boolean once) {
    GifFile file = new GifFile(tdlib, sticker);
    file.setScaleType(org.thunderdog.challegram.loader.ImageFile.FIT_CENTER);
    file.setPlayOnce(once);
    file.setUnique(true);
    file.tgx101SetLive();
    return file;
  }

  /** @param fallback when there is nothing to play: no network, no such stickers */
  static void show (ViewController<?> c, int age, me.vkryl.core.lambda.Future<PointF> from, Runnable fallback) {
    Tdlib tdlib = c.tdlib();
    String burst = BURSTS[(int) (SystemClock.uptimeMillis() / 7 % BURSTS.length)];
    tdlib.send(new TdApi.SearchStickerSet("EmojiAnimations", false), (bursts, error) -> {
      TdApi.Sticker burstSticker = find(bursts, burst);
      if (age <= 0 || burstSticker == null) {
        UI.post(() -> start(c, burstSticker, new TdApi.Sticker[0], from, fallback));
        return;
      }
      tdlib.send(new TdApi.SearchStickerSet("FestiveFontEmoji", false), (font, fontError) -> {
        String years = Integer.toString(age);
        TdApi.Sticker[] digits = new TdApi.Sticker[years.length()];
        boolean all = true;
        for (int i = 0; i < digits.length; i++) {
          digits[i] = find(font, years.charAt(i) + "\u20E3");
          all &= digits[i] != null;
        }
        TdApi.Sticker[] shown = all ? digits : new TdApi.Sticker[0];
        UI.post(() -> start(c, burstSticker, shown, from, fallback));
      });
    });
  }

  private static @Nullable TdApi.Sticker find (@Nullable TdApi.StickerSet set, String emoji) {
    if (set != null) for (TdApi.Sticker sticker : set.stickers) {
      if (sticker.emoji != null && sticker.emoji.replace("\uFE0F", "").equals(emoji)) return sticker;
    }
    return null;
  }

  private static void start (ViewController<?> c, @Nullable TdApi.Sticker burst, TdApi.Sticker[] digits, me.vkryl.core.lambda.Future<PointF> from, Runnable fallback) {
    if (c.isDestroyed() || !c.isFocused() || current != null) return;
    if (burst == null) {
      fallback.run();
      return;
    }
    BaseActivity activity = c.context();
    current = new Tgx101BirthdayEffect(activity, c.tdlib(), from.getValue(), burst, digits);
    current.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    activity.addToRoot(current, true);
    Tgx101BirthdayEffect effect = current;
    effect.postDelayed(() -> { // the files didn't come
      if (effect.startedAt == 0) {
        effect.finish();
        if (!c.isDestroyed() && c.isFocused()) fallback.run();
      }
    }, 3000);
  }

  /** the profile is left */
  static void stop () {
    if (current != null) current.finish();
  }

  private void finish () {
    if (current == this) current = null;
    activity.removeFromRoot(this);
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    if (current == this) current = null;
    burst.destroy();
    for (GifReceiver digit : digits) digit.destroy();
  }

  /** the burst plays once and from its loading: it is asked for when the digits are ready, else it was over before them */
  private boolean loaded () {
    for (GifReceiver digit : digits) if (digit.needPlaceholder()) return false;
    if (burst.isEmpty()) burst.requestFile(burstFile);
    return !burst.needPlaceholder();
  }

  @Override
  protected void onDraw (Canvas c) {
    if (startedAt == 0) {
      if (!loaded()) return; // a loaded file asks to draw again
      startedAt = SystemClock.uptimeMillis();
    }
    float t = Math.min(1f, (SystemClock.uptimeMillis() - startedAt) / (float) DURATION);
    int side = Math.min(Math.min(getWidth(), getHeight()), Screen.dp(420f));
    int left = (getWidth() - side) / 2, top = Math.round(Math.max(0, from.y - side / 2f));
    burst.setBounds(left, top, left + side, top + side);
    burst.setAlpha(t > .9f ? (1f - t) / .1f : 1f);
    int save = Views.save(c);
    c.scale(-1f, 1f, getWidth() / 2f, 0f);
    burst.draw(c);
    Views.restore(c, save);

    int size = Screen.dp(110f);
    for (int i = digits.length - 1; i >= 0; i--) {
      // each next digit starts a little later
      float share = 1.8f / digits.length, start = digits.length > 1 && share < 1f ? (1f - share) * i / (digits.length - 1) : 0f;
      float own = Math.max(0f, Math.min(1f, (t - start) / Math.min(1f, share)));
      float grown = Math.min(1f, own / .4f), scale = 1f - (float) Math.pow(1f - grown, 5);
      float x = from.x + size * .88f * i + own * ((getWidth() - size * .88f * (digits.length - 1)) / 2f - from.x);
      float y = from.y - (from.y + size) * t * t;
      int half = Math.round(size / 2f * scale);
      digits[i].setBounds(Math.round(x) - half, Math.round(y) - half, Math.round(x) + half, Math.round(y) + half);
      if (half > 0) digits[i].draw(c);
    }
    if (t >= 1f) post(this::finish); // not in the middle of drawing
    else invalidate();
  }
}
