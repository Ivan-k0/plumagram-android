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
import android.view.View;

import androidx.annotation.Nullable;

/** TGx101: Android 4 builds have no video calls — no floating video either. */
public final class Tgx101CallFloatVideo {
  private Tgx101CallFloatVideo () { }
  public static boolean isRemoteVideoActive () { return false; }
  public static float remoteAspect () { return 0f; }
  public static @Nullable View create (Context context, float cornerRadius) { return null; }
  public static void giveBack (@Nullable View view) { }
  public static void release (@Nullable View view) { }
}
