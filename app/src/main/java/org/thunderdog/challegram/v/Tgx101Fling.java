/*
 * This file is a part of TGx101, a fork of Telegram X
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.thunderdog.challegram.v;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.tool.Screen;

/**
 * The first frame of a fling: the finger's last event is read right before the next frame, by then the fling has run for
 * ~0 ms, so the moving list stood for a whole frame and then caught up. Journals: Lenovo S820 (Android 4.2, 32 Hz) 66 of 69
 * flings, «129/128 ~0/3 ~0/52 ~0/154»; vivo (120 Hz) 1982 of 2040, «16/17 ~0/0 ~0/72». That frame goes on at the finger's speed.
 */
final class Tgx101Fling {
  private Tgx101Fling () { }

  static void started (@NonNull RecyclerView list, int velocityY) {
    if (velocityY == 0 || list.getOnFlingListener() != null) return; // (a list that snaps goes its own way)
    final int limit = list.getMaxFlingVelocity();
    final float frame = 1f / Math.max(30f, Math.min(165f, Screen.refreshRate()));
    final int step = Math.round(Math.max(-limit, Math.min(limit, velocityY)) * frame);
    final int[] moved = new int[1];
    final RecyclerView.OnScrollListener counter = new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView view, int dx, int dy) {
        moved[0] += dy;
      }
    };
    list.addOnScrollListener(counter);
    list.postOnAnimation(() -> {
      list.removeOnScrollListener(counter);
      if (list.getScrollState() != RecyclerView.SCROLL_STATE_SETTLING) return; // caught by a finger, or at the end already
      final int rest = step - moved[0];
      if (rest != 0 && rest > 0 == step > 0) list.scrollBy(0, rest);
    });
  }
}
