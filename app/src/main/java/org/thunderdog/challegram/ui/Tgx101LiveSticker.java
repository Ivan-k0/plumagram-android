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
import android.view.View;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.gif.GifFile;
import org.thunderdog.challegram.loader.gif.GifReceiver;
import org.thunderdog.challegram.telegram.Tdlib;

/**
 * TGx101 (user 2026-12-29 «нужно более современный вид и анимацию подарка»): one of Telegram's own animated stickers, plays a
 * few times and stands still — nothing is redrawn after that. An emoji stands in its place until it has loaded. Holds the
 * files only while it is on the window, so there is nothing to destroy.
 */
final class Tgx101LiveSticker extends View implements org.thunderdog.challegram.telegram.TGLegacyManager.EmojiLoadListener {
  private final ImageReceiver image;
  private final GifReceiver gif;
  private final android.graphics.Rect rect = new android.graphics.Rect();
  private @Nullable String emoji;
  private @Nullable TGStickerObj sticker;
  private Tdlib tdlib;
  private int plays = 1;

  Tgx101LiveSticker (Context context) {
    super(context);
    image = new ImageReceiver(this, 0);
    gif = new GifReceiver(this);
    image.detach();
    gif.detach();
  }

  /** @param emoji the animated one is asked from Telegram; the still one is drawn meanwhile */
  Tgx101LiveSticker setEmoji (Tdlib tdlib, String emoji, int plays) {
    this.emoji = emoji;
    tdlib.send(new TdApi.GetAnimatedEmoji(emoji), (animated, error) -> {
      if (animated == null || animated.sticker == null) return;
      org.thunderdog.challegram.tool.UI.post(() -> {
        if (emoji.equals(this.emoji)) set(tdlib, animated.sticker, plays);
      });
    });
    return this;
  }

  Tgx101LiveSticker setSticker (Tdlib tdlib, @Nullable TdApi.Sticker sticker, int plays) {
    emoji = null;
    set(tdlib, sticker, plays);
    return this;
  }

  private void set (Tdlib tdlib, @Nullable TdApi.Sticker value, int plays) {
    this.tdlib = tdlib;
    this.plays = plays;
    sticker = value != null ? new TGStickerObj(tdlib, value, null, value.fullType) : null;
    image.requestFile(sticker != null ? sticker.getImage() : null);
    play();
    invalidate();
  }

  /** from the first frame */
  void play () {
    GifFile file = null;
    if (sticker != null && sticker.isAnimated()) {
      file = new GifFile(tdlib, sticker.getSticker()); // a new one each time: a file played to its end doesn't start again
      file.setScaleType(org.thunderdog.challegram.loader.ImageFile.FIT_CENTER);
      file.setRepeatCount(plays);
    }
    gif.requestFile(null); // the same sticker again would be taken for the one already there
    gif.requestFile(file);
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    image.attach();
    gif.attach();
    org.thunderdog.challegram.telegram.TGLegacyManager.instance().addEmojiListener(this);
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) { // the still emoji has been read from its file
    postInvalidate();
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    org.thunderdog.challegram.telegram.TGLegacyManager.instance().removeEmojiListener(this);
    image.detach();
    gif.detach();
  }

  @Override
  protected void onSizeChanged (int w, int h, int oldW, int oldH) {
    int size = Math.min(w - getPaddingLeft() - getPaddingRight(), h - getPaddingTop() - getPaddingBottom());
    int left = getPaddingLeft() + (w - getPaddingLeft() - getPaddingRight() - size) / 2;
    int top = getPaddingTop() + (h - getPaddingTop() - getPaddingBottom() - size) / 2;
    rect.set(left, top, left + size, top + size);
    image.setBounds(rect.left, rect.top, rect.right, rect.bottom);
    gif.setBounds(rect.left, rect.top, rect.right, rect.bottom);
  }

  @Override
  protected void onDraw (Canvas c) {
    if (sticker != null && !gif.needPlaceholder()) {
      gif.draw(c);
    } else if (sticker != null && !image.needPlaceholder()) {
      image.draw(c);
    } else if (emoji != null) {
      int save = c.save();
      c.scale(.84f, .84f, rect.centerX(), rect.centerY()); // the animated ones keep margins inside
      Emoji.instance().draw(c, Emoji.instance().getEmojiInfo(emoji), rect);
      c.restoreToCount(save);
    }
  }
}
