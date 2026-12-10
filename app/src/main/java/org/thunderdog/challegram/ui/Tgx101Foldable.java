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

import android.graphics.Bitmap;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.telegram.Tdlib;

/** TGx101: a window that folds into the bird — a mini app or a site of the built-in browser */
public interface Tgx101Foldable {
  Tdlib tdlib ();
  /** the mini app's bot, 0 for a site */
  long tgx101BotUserId ();
  String tgx101Title ();
  /** a site's address, shown under the finger in the bird */
  @Nullable String tgx101Address ();
  /** a site's icon (null — its first letter) */
  @Nullable Bitmap tgx101Icon ();
  boolean tgx101IsPinned ();
  void tgx101CloseFolded ();
  void tgx101UnfoldIt ();
}
