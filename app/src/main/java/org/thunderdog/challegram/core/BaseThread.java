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
 * File created on 05/04/2015 at 08:45
 */
package org.thunderdog.challegram.core;

import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.thunderdog.challegram.Log;

import java.util.concurrent.CountDownLatch;

public class BaseThread extends Thread {
  private volatile Handler handler, customHandler;
  private final CountDownLatch syncLatch;
  private volatile boolean tgx101Yields;

  public BaseThread (String name) {
    syncLatch = new CountDownLatch(1);
    setName(name);
    start();
  }

  /**
   * TGx101 (a person's journal 2026-12-27, MediaTek 6589, Android 4.2): the reactions' screen stood for 9 s while the processor
   * was a quarter busy — such a phone keeps one core awake, and the threads that decode stickers and pictures took it from the
   * screen in equal parts. They give way to it there. Not below 9: from 10 on Android moves a thread into the background group,
   * and the screen would wait for a lock held by a thread that hardly runs. From Android 7 the system does this well itself.
   * (2026-12-29) Called from constructors, so it never waits for the thread: with a post() the main thread stood until each of
   * the nine threads of animations had started, one after another, as the first chats were laid out
   */
  public BaseThread tgx101YieldToScreen () {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
      tgx101Yields = true;
      Handler started = handler; // either it is seen here, or run() sees the flag
      if (started != null) {
        started.post(BaseThread::tgx101Yield);
      }
    }
    return this;
  }

  private static void tgx101Yield () {
    try {
      android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND - 1);
    } catch (Throwable ignored) { }
  }

  public Handler getHandler () {
    try {
      syncLatch.await();
    } catch (InterruptedException e) {
      Log.e(e);
    }
    return handler;
  }

  public Handler getCustomHandler () {
    try {
      syncLatch.await();
    } catch (InterruptedException e) {
      Log.e(e);
    }
    return customHandler;
  }

  public void quitLooper (boolean safely) {
    Looper looper = Looper.myLooper();
    if (looper != null) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2 && safely) {
        looper.quitSafely();
      } else {
        looper.quit();
      }
    }
  }

  public void sendMessage (@NonNull Message msg, long delay) {
    try {
      syncLatch.await();
    } catch (InterruptedException e) {
      Log.e(e);
    }
    if (delay <= 0)
      handler.sendMessage(msg);
    else
      handler.sendMessageDelayed(msg, delay);
  }

  public void post (@NonNull Runnable r, long delay) {
    try {
      syncLatch.await();
    } catch (InterruptedException e) {
      Log.e(e);
    }
    if (delay <= 0)
      handler.post(r);
    else
      handler.postDelayed(r, delay);
  }

  public void cancel (@Nullable Runnable r) {
    try {
      syncLatch.await();
    } catch (InterruptedException e) {
      Log.e(e);
    }
    handler.removeCallbacks(r);
  }

  protected Handler createCustomHandler () {
    return null;
  }

  @Override
  public void run () {
    Looper.prepare();
    handler = new Handler(Looper.myLooper(), message -> {
      process(message);
      return true;
    });
    if (tgx101Yields) {
      tgx101Yield();
    }
    customHandler = createCustomHandler();
    syncLatch.countDown();
    Looper.loop();
  }

  /* Should be overridden */
  protected void process (Message msg) { }
}