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
 * File created on 18/08/2023
 */
package org.thunderdog.challegram.widget.emoji.section;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

import org.thunderdog.challegram.tool.Screen;

public class EmojiSectionView extends View {
  private int forceWidth = -1;

  public EmojiSectionView (Context context) {
    super(context);
  }

  private EmojiSection section;

  public void setSection (EmojiSection section) {
    if (this.section != null) {
      this.section.setCurrentView(null);
    }
    boolean wasHidden = tgx101Hidden(this.section);
    this.section = section;
    if (section != null) {
      section.setCurrentView(this);
    }
    if (wasHidden != tgx101Hidden(section)) {
      requestLayout();
    }
  }

  /**
   * TGx101 (user 2026-12-04 «огонёк, который позволяет добавлять новые паки эмодзи, нужно убрать отсюда… доступно в
   * настройках»): the trending emoji packs button takes no room in the panel's strip — the packs are in Settings ›
   * Stickers and Emoji › Emoji Packs › Trending. Kept in the list (the strip's positions count it), only not shown
   */
  private static boolean tgx101Hidden (@androidx.annotation.Nullable EmojiSection section) {
    return section != null && section.index == EmojiSection.SECTION_EMOJI_TRENDING;
  }

  public EmojiSection getSection () {
    return section;
  }

  public void setForceWidth (int width) {
    forceWidth = width;
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    int itemWidth = tgx101Hidden(section) ? 0 : forceWidth > 0 ? forceWidth : Screen.dp(33); // TGx101 (user 2026-12-04 «расстояние меньше между наборами… как в эталоне, скруглённо»): 33 dp a cell, as the reference, not 44
    setMeasuredDimension(MeasureSpec.makeMeasureSpec(itemWidth, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(heightMeasureSpec), MeasureSpec.EXACTLY));
  }

  @Override
  protected void onDraw (Canvas c) {
    if (section != null && !tgx101Hidden(section)) {
      section.draw(c, getMeasuredWidth() / 2, getMeasuredHeight() / 2);
    }
  }
}
