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
package org.thunderdog.challegram;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.view.PixelCopy;
import android.view.View;
import android.view.Window;

import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.ViewController;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * TGx101 (user 2026-10-23 «мигание из уведомления — редко, чаще с заблокированного экрана, на видео не поймать, может
 * мало логов»): a black box for the moments that flicker. Only in builds with the diagnostics log (-Ptgx101Diag=true):
 * after a tap on a notification, coming back from the lock screen or another app, «back» and sending a voice message
 * (user 2026-10-30: blinks after those) it copies the first frames of the window —
 * small, ~270 px wide — into the app's own folder Android/data/<package>/files/frames/<time>/ (the last day kept), and logs for each what was on screen (the top screen,
 * whether the navigation was moving, the cover over the window, the lock screen, the window's focus).
 * The pictures stay on the phone (they show the chats); nothing is sent anywhere.
 */
public final class Tgx101FrameTrace {
  private Tgx101FrameTrace () { }

  /** when the copies are taken, ms after the start: dense at first, where a blink lives */
  private static final int[] AT = {0, 16, 33, 50, 75, 100, 150, 200, 300, 400, 550, 750, 1000, 1500};
  private static final int WIDTH = 270;

  private static HandlerThread thread;
  private static long lastStart;

  public static void start (Activity activity, String reason) {
    // frame traces belong to the developer's own diagnostics builds only
    if (!BuildConfig.TGX101_DIAG || BuildConfig.TGX101_TEST || Build.VERSION.SDK_INT < 29 || activity == null) return;
    // (user 2026-12-03 «может, лаги из-за того, что пишутся логи»; perfetto trace 22:10): every copy is a PixelCopy of the
    // whole window on the render thread — up to 17 ms each, 14 of them over the first 1.5 s. After «back», a swipe back or a
    // folder switch they fell right on the animation (the photo flying into its post: 7–9 frames at 60 Hz with gaps instead
    // of 15 at 120 Hz). Those blinks were settled in October; the black box stays for the notification and the return only
    // (2026-12-06, Xiaomi, keyboard up in a chat: 50–70 ms gaps in the first frames, the UI thread waiting 30–59 ms before
    // each frame, against even ~20 ms frames in the reference): the same copies fell on the keyboard, send, edit, voice and
    // jump animations too — only the notification, unlock and return are traced now, nothing that moves under the finger
    if (!reason.equals("notification") && !reason.equals("unlock") && !reason.equals("resume")) return;
    long now = SystemClock.uptimeMillis();
    if (now - lastStart < 1500) return; // one trace at a time (a notification tap also resumes the activity); 3 → 1.5 s, two backs in a row are both caught (user 2026-11-03)
    lastStart = now;
    if (thread == null) {
      thread = new HandlerThread("Tgx101FrameTrace");
      thread.start();
    }
    final Handler io = new Handler(thread.getLooper());
    final String folder = "PlumaGram-frames/" + new SimpleDateFormat("MM-dd_HH-mm-ss", Locale.US).format(new Date()) + "_" + reason;
    Tgx101Diag.mark("frames: tracing «" + reason + "» → Android/data/…/files/frames/" + folder.substring(folder.indexOf('/') + 1));
    final View decor = activity.getWindow().getDecorView();
    for (int i = 0; i < AT.length; i++) {
      final int index = i;
      decor.postDelayed(() -> capture(activity, folder, index, now, io), AT[i]);
    }
  }

  private static void capture (Activity activity, String folder, int index, long start, Handler io) {
    if (activity.isFinishing()) return;
    final long at = SystemClock.uptimeMillis() - start;
    final String state = describe(activity);
    Tgx101Diag.mark("frames: " + index + " +" + at + " ms " + state);
    Window window = activity.getWindow();
    View decor = window.getDecorView();
    if (decor.getWidth() == 0 || decor.getHeight() == 0 || !decor.isAttachedToWindow()) return;
    int width = WIDTH, height = Math.round(WIDTH * decor.getHeight() / (float) decor.getWidth());
    final Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
    try {
      PixelCopy.request(window, bitmap, result -> {
        if (result != PixelCopy.SUCCESS) {
          Tgx101Diag.mark("frames: " + index + " not copied (" + result + "), drawing the views instead");
          bitmap.recycle();
          // the first ~0.4 s after a return the window gives no pixels: the views drawn by hand show what the app holds
          decor.post(() -> drawViews(activity, folder, String.format(Locale.US, "%02d_%04dms_views.frame", index, at), io));
          return;
        }
        io.post(() -> save(activity.getApplicationContext(), folder, String.format(Locale.US, "%02d_%04dms.frame", index, at), bitmap));
      }, io);
    } catch (Throwable t) {
      Tgx101Diag.mark("frames: " + index + " failed — " + t);
      bitmap.recycle();
    }
  }

  private static void drawViews (Activity activity, String folder, String name, Handler io) {
    View decor = activity.getWindow().getDecorView();
    if (activity.isFinishing() || decor.getWidth() == 0 || decor.getHeight() == 0) return;
    float scale = WIDTH / (float) decor.getWidth();
    Bitmap bitmap = null;
    try {
      bitmap = Bitmap.createBitmap(WIDTH, Math.round(decor.getHeight() * scale), Bitmap.Config.ARGB_8888);
      android.graphics.Canvas c = new android.graphics.Canvas(bitmap);
      c.scale(scale, scale);
      decor.draw(c);
      final Bitmap done = bitmap;
      io.post(() -> save(activity.getApplicationContext(), folder, name, done));
    } catch (Throwable t) {
      Tgx101Diag.mark("frames: " + name + " not drawn — " + t);
      if (bitmap != null) bitmap.recycle();
    }
  }

  private static String describe (Activity activity) {
    StringBuilder b = new StringBuilder();
    try {
      KeyguardManager km = (KeyguardManager) activity.getSystemService(Context.KEYGUARD_SERVICE);
      b.append(km != null && km.isKeyguardLocked() ? "locked" : "unlocked");
      b.append(activity.hasWindowFocus() ? ", focus" : ", no focus");
      if (activity instanceof BaseActivity) {
        NavigationController navigation = ((BaseActivity) activity).navigation();
        if (navigation != null) {
          ViewController<?> top = navigation.getCurrentStackItem();
          b.append(", top ").append(top != null ? top.getClass().getSimpleName() + "#" + Integer.toHexString(System.identityHashCode(top)) : "none");
          if (navigation.isAnimating()) b.append(", moving");
        }
      }
      Drawable cover = activity.getWindow().getDecorView().getForeground();
      if (cover != null) b.append(", cover alpha ").append(cover.getAlpha());
    } catch (Throwable t) {
      b.append(", ").append(t.getClass().getSimpleName());
    }
    return b.toString();
  }

  /** (user 2026-10-24 «10 мало — может и час пройти, пока скажу про баг»): traces of the last day are kept, at most 300
   * (~350 KB each), the last 8 hours whole (see KEEP_ALL_MS); older folders go when a new one starts */
  /** Builds without frame traces remove a leftover traces folder, once per start, in the background */
  public static void removeLeftovers (Context context) {
    if (BuildConfig.TGX101_DIAG && !BuildConfig.TGX101_TEST) return;
    new Thread(() -> {
      try {
        java.io.File root = context.getExternalFilesDir(null);
        if (root != null) deleteTree(new java.io.File(root, "frames"));
      } catch (Throwable ignored) { }
    }, "tgx101-frames-cleanup").start();
  }

  private static void deleteTree (java.io.File f) {
    if (!f.exists()) return;
    java.io.File[] children = f.listFiles();
    if (children != null) for (java.io.File c : children) deleteTree(c);
    //noinspection ResultOfMethodCallIgnored
    f.delete();
  }

  // (user 2026-11-12 «увеличь кол-во кадров, чтобы хватало на 5-8 часов»): 300 lasted ~3 h of use (up to 117 traces an hour,
  // ~350 KB each) — the last 8 hours are now kept whole, up to 1200 (~420 MB); past 8 h at most 300, past a day none
  private static final int KEEP = 300;
  private static final int KEEP_MAX = 1200;
  private static final long KEEP_ALL_MS = 8L * 60 * 60 * 1000;
  private static final long KEEP_MS = 24L * 60 * 60 * 1000;

  // (user 2026-10-24 «забил мне загрузки — храни отдельно»): the app's own folder Android/data/<package>/files/frames —
  // not in Download, not in the gallery, gone with the app; read with adb pull
  private static java.io.File folder (Context context, String name) {
    java.io.File root = context.getExternalFilesDir("frames");
    if (root == null) return null;
    java.io.File dir = new java.io.File(root, name);
    if (!dir.exists()) {
      dir.mkdirs();
      java.io.File[] all = root.listFiles(java.io.File::isDirectory);
      if (all != null) {
        java.util.Arrays.sort(all, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
        long now = System.currentTimeMillis();
        long old = now - KEEP_MS, recent = now - KEEP_ALL_MS;
        for (int i = 0; i < all.length; i++) {
          long at = all[i].lastModified();
          int left = all.length - i;
          if (at >= old && left <= KEEP_MAX && (left <= KEEP || at >= recent)) break;
          java.io.File[] files = all[i].listFiles();
          if (files != null) for (java.io.File f : files) f.delete();
          all[i].delete();
        }
      }
    }
    return dir;
  }

  private static void save (Context context, String folder, String name, Bitmap bitmap) {
    try {
      java.io.File dir = folder(context, folder.substring(folder.indexOf('/') + 1));
      if (dir == null) return;
      try (OutputStream out = new java.io.FileOutputStream(new java.io.File(dir, name.replace(".frame", ".jpg")))) {
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out);
      }
    } catch (Throwable t) {
      Tgx101Diag.mark("frames: " + name + " not saved — " + t);
    } finally {
      bitmap.recycle();
    }
  }
}
