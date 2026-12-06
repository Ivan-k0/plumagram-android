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
 * File created on 19/08/2023
 */
package org.thunderdog.challegram.widget.emoji.section;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.thunderdog.challegram.data.TGStickerSetInfo;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.gif.GifReceiver;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.PorterDuffColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.lambda.Destroyable;

public class StickerSectionView extends View implements Destroyable, FactorAnimator.Target {
  private static final int WIDTH = 33; // TGx101 (user 2026-12-04 «расстояние меньше между наборами… как в эталоне, скруглённо»): 33 dp a cell, as the reference, not 44
  private static final int PADDING = 10;

  private final ImageReceiver receiver;
  private final GifReceiver gifReceiver;

  private float selectionFactor;

  public StickerSectionView (Context context) {
    super(context);
    receiver = new ImageReceiver(this, 0);
    gifReceiver = new GifReceiver(this);
    org.thunderdog.challegram.loader.gif.Tgx101FrameGate.attach(gifReceiver, this); // TGx101: the panel's stickers share one beat
  }

  public void attach () {
    receiver.attach();
    gifReceiver.attach();
  }

  public void detach () {
    receiver.detach();
    gifReceiver.detach();
  }

  @Override
  public void performDestroy () {
    receiver.destroy();
    gifReceiver.destroy();
  }

  private TGStickerSetInfo info;
  private Path contour;

  public void setStickerSet (@NonNull TGStickerSetInfo info) {
    this.info = info;
    this.contour = info.getPreviewContour(Math.min(receiver.getWidth(), receiver.getHeight()));
    receiver.requestFile(info.getPreviewImage());
    gifReceiver.requestFile(info.getPreviewAnimation());
  }

  private FactorAnimator animator;

  public void setSelectionFactor (float factor, boolean animated) {
    if (animated && this.selectionFactor != factor) {
      if (animator == null) {
        animator = new FactorAnimator(0, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180L, selectionFactor);
      }
      animator.animateTo(factor);
    } else {
      if (animator != null) {
        animator.forceFactor(factor);
      }
      setSelectionFactor(factor);
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    if (id == 0) {
      setSelectionFactor(factor);
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {

  }

  private void setSelectionFactor (float factor) {
    if (this.selectionFactor != factor) {
      this.selectionFactor = factor;
      invalidate();
    }
  }

  public @Nullable TGStickerSetInfo getStickerSet () {
    return info;
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    setMeasuredDimension(MeasureSpec.makeMeasureSpec(Screen.dp(WIDTH), MeasureSpec.EXACTLY), getDefaultSize(getSuggestedMinimumHeight(), heightMeasureSpec));
    setBounds();
  }

  private void setBounds () {
    int width = receiver.getWidth(), height = receiver.getHeight();
    // TGx101: a 24 dp picture in the middle of the narrower cell, its corners rounded (a set's photo had sharp ones)
    int side = Math.min(Screen.dp(24f), Math.max(0, getMeasuredHeight() - Screen.dp(PADDING) * 2));
    int left = (getMeasuredWidth() - side) / 2, top = (getMeasuredHeight() - side) / 2;
    receiver.setBounds(left, top, left + side, top + side);
    gifReceiver.setBounds(left, top, left + side, top + side);
    receiver.setRadius(Screen.dp(6f));
    gifReceiver.setRadius(Screen.dp(6f));
    if (info != null && (width != receiver.getWidth() || height != receiver.getHeight())) {
      this.contour = info.getPreviewContour(Math.min(receiver.getWidth(), receiver.getHeight()));
    }
  }

  @Override
  protected void onDraw (Canvas c) {
    int cx = getMeasuredWidth() / 2;
    int cy = getMeasuredHeight() / 2;

    final boolean saved = selectionFactor != 0f;
    if (saved) {
      // TGx101 (user 2026-12-04 «подложка … бледно-голубая, непонятно, какой пак выбран»): the chosen set stands on the
      // theme's active icon colour at a fifth (a quarter in a dark theme), not the chat's faint selection tint
      final float strength = Theme.isDark() ? .26f : .2f;
      int color = ColorUtils.alphaColor(strength * selectionFactor, Theme.getColor(ColorId.iconActive));
      int radius = Screen.dp(15f) - (int) ((float) Screen.dp(3f) * (1f - selectionFactor)); // TGx101: fits the 33 dp cell

      c.drawCircle(cx, cy, radius, Paints.fillingPaint(color));
      c.save();
      float scale = .85f + .15f * (1f - selectionFactor);
      c.scale(scale, scale, cx, cy);
    }

    if (info.needThemedColorFilter()) {
      if (selectionFactor == 0f || selectionFactor == 1f) {
        @PorterDuffColorId int colorId = selectionFactor == 0f ? ColorId.icon : ColorId.iconActive;
        receiver.setThemedPorterDuffColorId(colorId);
        gifReceiver.setThemedPorterDuffColorId(colorId);
      } else {
        int color = ColorUtils.fromToArgb(Theme.getColor(ColorId.icon), Theme.getColor(ColorId.iconActive), selectionFactor);
        receiver.setPorterDuffColorFilter(color);
        gifReceiver.setPorterDuffColorFilter(color);
      }
    } else {
      receiver.disablePorterDuffColorFilter();
      gifReceiver.disablePorterDuffColorFilter();
    }
    DrawAlgorithms.drawSticker(c, info, gifReceiver, receiver, contour);

    if (saved) {
      c.restore();
    }
  }
}
