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
 * File created on 13/09/2022, 23:53.
 */

package org.thunderdog.challegram.receiver;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.CallSuper;

import org.thunderdog.challegram.loader.ComplexReceiverUpdateListener;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.loader.ReceiverUpdateListener;
import org.thunderdog.challegram.tool.Screen;

import java.util.HashSet;
import java.util.Set;

public class RefreshRateLimiter implements ComplexReceiverUpdateListener, ReceiverUpdateListener {
  private final View target;
  private final Handler handler;
  private final float maxFrameRate;

  private final Set<RefreshRateLimiter> otherRefreshRateLimiters = new HashSet<>();

  public RefreshRateLimiter (View target, float maxRefreshRate) {
    this.target = target;
    this.maxFrameRate = maxRefreshRate != 0f ? maxRefreshRate : 60.0f;
    this.handler = new Handler(Looper.getMainLooper(), msg -> {
      onPerformInvalidate();
      return true;
    });
  }

  public void attachOtherRefreshLimiter (RefreshRateLimiter limiter) {
    otherRefreshRateLimiters.add(limiter);
    limiter.otherRefreshRateLimiters.add(this);
  }

  private void forceInvalidate () {
    target.invalidate();
    onInvalidatePerformed();
    if (!otherRefreshRateLimiters.isEmpty()) {
      for (RefreshRateLimiter otherLimiter : otherRefreshRateLimiters) {
        otherLimiter.onInvalidatePerformed();
      }
    }
  }

  public ReceiverUpdateListener passThroughUpdateListener () {
    return receiver ->
      forceInvalidate();
  }

  public ComplexReceiverUpdateListener passThroughComplexUpdateListener () {
    return (key, receiver) ->
      forceInvalidate();
  }

  private boolean isScheduled;

  @CallSuper
  protected void onPerformInvalidate () {
    isScheduled = false;
    target.invalidate();
    lastInvalidateTime = SystemClock.uptimeMillis();
    if (!otherRefreshRateLimiters.isEmpty()) {
      for (RefreshRateLimiter otherLimiter : otherRefreshRateLimiters) {
        otherLimiter.onInvalidatePerformed();
      }
    }
  }

  private long minRefreshDelay () {
    return (long) (1000.0f / Math.min(Screen.refreshRate(), maxFrameRate));
  }

  private long lastInvalidateTime;

  private static final int WHAT = 0;

  public void onInvalidatePerformed () {
    // Call when invalidate() was called on `target`
    if (isScheduled) {
      isScheduled = false;
      handler.removeMessages(WHAT);
      lastInvalidateTime = SystemClock.uptimeMillis();
    }
  }

  public void invalidate () {
    if (isScheduled) {
      // Do nothing, invalidate() will happen soon.
      return;
    }
    long now = SystemClock.uptimeMillis();
    long minDelay = minRefreshDelay();
    // TGx101 (measure 2026-12-05: with the sticker panel open the chat's animated messages still redrew ~60 times a second
    // — each message's own 30-a-second limiter on its own phase, between the panel's frames): the redraw waits for the
    // next beat on the clock, the same beat the panel's stickers use, so all of them land in one frame
    isScheduled = true;
    handler.sendEmptyMessageAtTime(WHAT, org.thunderdog.challegram.loader.gif.Tgx101FrameGate.nextBeat(now, minDelay));
  }

  @Override
  public void onRequestInvalidate (Receiver receiver, long key) {
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) tgx101Note(receiver, key);
    invalidate();
  }

  @Override
  public void onRequestInvalidate (Receiver receiver) {
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) tgx101Note(receiver, -1);
    invalidate();
  }

  // TGx101 (vivo and emulator 2026-12-20, a message drawn again 30 times a second at rest): what asks for it, once in 5 s
  private long tgx101NotedAt;

  private void tgx101Note (Receiver receiver, long key) {
    long now = SystemClock.uptimeMillis();
    if (now - tgx101NotedAt < 5000) return;
    tgx101NotedAt = now;
    String what = receiver != null ? receiver.getClass().getSimpleName() : "null";
    if (receiver instanceof org.thunderdog.challegram.loader.gif.GifReceiver) {
      org.thunderdog.challegram.loader.gif.GifFile f = ((org.thunderdog.challegram.loader.gif.GifReceiver) receiver).getCurrentFile();
      what += f != null ? " gif type " + f.getGifType() + " file " + f.getFileId() + " still " + f.isStill() + " key " + f.toString() : " no file";
    }
    String host = target.getClass().getSimpleName();
    if (target instanceof org.thunderdog.challegram.component.chat.MessageView) {
      org.thunderdog.challegram.data.TGMessage m = ((org.thunderdog.challegram.component.chat.MessageView) target).getMessage();
      if (m != null) host += " " + m.getId();
    }
    org.thunderdog.challegram.Tgx101Diag.mark("redraw asked: " + host + " by " + what + ", key " + key);
  }
}
