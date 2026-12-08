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

import org.thunderdog.challegram.voip.Tgx101Video;

/**
 * TGx101 (user 2026-12-08 «плавающее окно делаем чтобы было видео собеседника»): the other person's video for the floating
 * call window (Tgx101CallBubble) — it takes the frames from the call screen while it shows and gives them back when it goes.
 */
public final class Tgx101CallFloatVideo {
  private Tgx101CallFloatVideo () { }

  public static boolean isRemoteVideoActive () {
    return Tgx101Video.isCallActive() && Tgx101Video.isRemoteVideoActive();
  }

  /** width / height of the other person's picture, 0 — not known yet */
  public static float remoteAspect () {
    int w = Tgx101Video.remoteSink.frameWidth(), h = Tgx101Video.remoteSink.frameHeight();
    return w > 0 && h > 0 ? w / (float) h : 0f;
  }

  public static @Nullable View create (Context context, float cornerRadius) {
    try {
      Tgx101TextureVideoView view = new Tgx101TextureVideoView(context, Tgx101Video.eglContext(), cornerRadius);
      Tgx101Video.remoteSink.pushTarget(view);
      return view;
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("call float: no video view — " + t);
      return null;
    }
  }

  /** The frames go back to the call screen; the view keeps its last picture until {@link #release}. */
  public static void giveBack (@Nullable View view) {
    if (!(view instanceof Tgx101TextureVideoView)) return;
    Tgx101Video.remoteSink.popTarget((Tgx101TextureVideoView) view);
  }

  public static void release (@Nullable View view) {
    if (!(view instanceof Tgx101TextureVideoView)) return;
    Tgx101Video.remoteSink.popTarget((Tgx101TextureVideoView) view);
    ((Tgx101TextureVideoView) view).release();
  }
}
