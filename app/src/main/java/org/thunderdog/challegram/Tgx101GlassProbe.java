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
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.view.PixelCopy;
import android.view.View;

import androidx.annotation.RequiresApi;

/**
 * TGx101 (user 2026-12-23 «добавь чёрные ящики, чтобы понять первопричину — костылями не нужно»): a black box for the field's
 * glass. Caught on a vivo at 13:55: the blurred picture ended above the field's bottom with a row of coloured dots and stayed
 * so through every redraw; a new RenderNode of the same size was clean. At 14:25 again (the keyboard opened while a swipe was
 * still running), and 14:30: under a line the chat itself showed sharp. What cuts the blur short isn't known.
 *
 * The developer's own diagnostics builds only. Every draw of the glass is a line in memory. Each opening or closing of the
 * keyboard leaves one line in the journal («glass: ride»), so that a time named by the user is enough. While the chat scrolls
 * (every 0.7 s at most), at the end of a ride and once the field has come to rest, one strip of it, under its icons, is copied and the coloured dots in it are COUNTED — the copy is
 * never saved, only the number goes on. Dots found: the lines before it go to the journal («glass:»), then the parts of the
 * layer are renewed one by one — a redraw, the blur filter, the layer's surface, the node — with a count after each: the one
 * that cleans it is the spoiled one.
 */
public final class Tgx101GlassProbe {
  private Tgx101GlassProbe () { }

  public static final boolean ON = BuildConfig.TGX101_DIAG && !BuildConfig.TGX101_TEST && Build.VERSION.SDK_INT >= 34; // (31.12.2026) up to Android 13 the copy is made right in the main thread: 100–130 ms at every return to a chat, the probe's own

  /** what the next draw of the glass is asked to renew */
  public static final int STEP_NONE = 0, STEP_REDRAW = 1, STEP_FILTER = 2, STEP_SURFACE = 3, STEP_SURFACE_BACK = 4, STEP_NODE = 5;
  private static final int STEP_MOVING = 6;
  private static final String[] NAMES = {"found", "redraw", "new blur filter", "new surface", "", "new node", "moving"};

  private static final int LINES = 90, REST_MS = 450, MIN_DOTS = 14, MIN_BROKEN = 50, MIN_SHARP = 3, MOVING_MS = 700;
  private static final String[] lines = new String[LINES];
  private static int count;
  private static long lastDrawAt, lastCheckAt, lastCleanAt, lastTestAt;
  private static boolean changed;
  private static int step;
  private static boolean riding;
  private static long rideAt, movingLogAt;
  private static int rideFrames, rideSizes, rideLongest, rideHeight, ridePlace;
  private static boolean rideScroll;
  private static int checks, badChecks, worstSharp, failed; // since the last ride's line
  private static boolean testing;
  private static View view;
  private static final Rect area = new Rect(); // the glass in its view
  private static Activity activity;
  private static final Handler ui = new Handler(Looper.getMainLooper());
  private static Handler worker;

  /** a line of the history: a draw, a trim of memory, … (the main thread) */
  public static void note (String line) {
    if (!ON) return;
    long now = SystemClock.uptimeMillis();
    lines[count++ % LINES] = now + " " + line;
    changed = true;
  }

  /** the glass was drawn; {@code line} is null when nothing about it changed since the last draw */
  public static void drawn (View glass, android.graphics.RectF rect, Activity on, String line) {
    if (!ON) return;
    rect.round(area);
    long now = SystemClock.uptimeMillis();
    if (line != null) note((now - lastDrawAt < 1000 ? "+" + (now - lastDrawAt) + " ms " : "after a pause ") + line);
    lastDrawAt = now;
    if (view != glass && !testing) { // another piece of glass: its own test at once
      lastTestAt = movingLogAt = 0;
      changed = true;
    }
    view = glass;
    activity = on;
    if (testing) return;
    if (now - lastCheckAt > MOVING_MS && !riding) {
      lastCheckAt = now;
      ui.post(movingCheck);
    }
    ui.removeCallbacks(check);
    if (changed || now - lastCheckAt > 10000) ui.postDelayed(check, REST_MS);
  }

  /** each draw of the glass: how the keyboard's ride went, one line in the journal once it is over */
  public static void ride (boolean rides, boolean scrolls, int pictureHeight, int place, String picture) {
    if (!ON) return;
    final long now = SystemClock.uptimeMillis();
    if (rides && !riding) {
      riding = true;
      rideAt = now;
      rideFrames = rideSizes = rideLongest = 0;
      rideScroll = false;
      rideHeight = pictureHeight;
      ridePlace = place;
    }
    if (!riding) return;
    rideFrames++;
    rideScroll |= scrolls;
    if (pictureHeight != rideHeight) rideSizes++;
    rideHeight = pictureHeight;
    if (rideFrames > 1) rideLongest = Math.max(rideLongest, (int) (now - lastDrawAt));
    if (rides) return;
    riding = false;
    final String line = "glass: ride " + (now - rideAt) + " ms, field " + ridePlace + " → " + place + (rideScroll ? ", the chat was SCROLLING" : "") + ", " + rideFrames + " draws, longest gap " + rideLongest + " ms, picture " + picture + ", its height changed " + rideSizes + " times";
    ui.post(movingCheck);
    ui.postDelayed(() -> {
      Tgx101Diag.mark(line + "; checks since the last one " + checks + ", broken " + badChecks + ", sharpest " + worstSharp + (failed == 0 ? "" : ", not copied " + failed));
      checks = badChecks = worstSharp = failed = 0;
    }, 1200);
  }

  private static final Runnable movingCheck = () -> { if (!testing) measure(STEP_MOVING); };

  /** what this draw should renew; asked once by the glass itself */
  public static int takeStep () {
    int now = step;
    step = STEP_NONE;
    return now;
  }

  private static final Runnable check = () -> measure(STEP_NONE);

  @RequiresApi(26)
  private static void copy (Activity on, Rect strip, int asked) {
    if (worker == null) {
      HandlerThread thread = new HandlerThread("tgx101-glass");
      thread.start();
      worker = new Handler(thread.getLooper());
    }
    final Bitmap bitmap = Bitmap.createBitmap(strip.width(), strip.height(), Bitmap.Config.ARGB_8888);
    PixelCopy.request(on.getWindow(), strip, bitmap, result -> {
      int[] found = result == PixelCopy.SUCCESS ? dots(bitmap) : null;
      bitmap.recycle(); // never saved: only the count goes on
      ui.post(() -> counted(asked, found, strip));
    }, worker);
  }

  private static void measure (int asked) {
    final View glass = view;
    final Activity on = activity;
    if (glass == null || on == null || !glass.isShown() || !glass.isAttachedToWindow() || !on.hasWindowFocus() || Build.VERSION.SDK_INT < 26) {
      testing = false;
      return;
    }
    int[] at = new int[2];
    glass.getLocationInWindow(at);
    // the field's lower strip under the icons: the last 23 % of its row but the hairline, clear of the round corners
    at[0] += area.left;
    at[1] += area.top;
    float row = org.thunderdog.challegram.tool.Screen.dp(48f);
    int side = org.thunderdog.challegram.tool.Screen.dp(12f), top = at[1] + area.height() - (int) (row * .23f);
    Rect strip = new Rect(at[0] + side, top, at[0] + area.width() - side, top + Math.max(4, (int) (row * .23f) - org.thunderdog.challegram.tool.Screen.dp(1f)));
    if (strip.isEmpty()) {
      testing = false;
      return;
    }
    lastCheckAt = SystemClock.uptimeMillis();
    if (asked != STEP_MOVING) changed = false;
    try {
      copy(on, strip, asked);
    } catch (Throwable t) {
      testing = false;
    }
  }

  /** {dots in the worst row, that row, rows with dots}: a point whose colour stands out from both of its sides */
  private static int[] dots (Bitmap b) {
    final int w = b.getWidth(), h = b.getHeight(), gap = Math.max(4, org.thunderdog.challegram.tool.Screen.dp(3f));
    final int[] px = new int[w];
    int worst = 0, worstRow = 0, rows = 0;
    for (int y = 0; y < h; y++) {
      b.getPixels(px, 0, w, 0, y, w, 1);
      int n = 0;
      for (int x = gap; x < w - gap; x++) {
        int c = tint(px[x]);
        if (Math.abs(c - tint(px[x - gap])) > 6 && Math.abs(c - tint(px[x + gap])) > 6) n++;
      }
      if (n >= MIN_DOTS) rows++;
      if (n > worst) {
        worst = n;
        worstRow = y;
      }
    }
    // (vivo 2026-12-23 14:25, a swipe up the chat, then the keyboard): no dots — from one row down the glass was a stripe of an
    // older picture, sharp-edged. A blur never changes that fast downwards: 91 % of the columns jumped there, 4 % on clean ones
    int broken = 0, brokenRow = 0;
    if (h > gap) {
      int[] all = new int[w * h];
      b.getPixels(all, 0, w, 0, 0, w, h);
      for (int y = 0; y + gap < h; y++) {
        int n = 0;
        for (int x = 0; x < w; x++) {
          int p = all[y * w + x], q = all[(y + gap) * w + x];
          if (Math.abs((p & 0xff) - (q & 0xff)) > 6 || Math.abs((p >> 8 & 0xff) - (q >> 8 & 0xff)) > 6 || Math.abs((p >> 16 & 0xff) - (q >> 16 & 0xff)) > 6) n++;
        }
        if (n > broken) {
          broken = n;
          brokenRow = y + gap / 2;
        }
      }
    }
    // the blur has no fine detail: sharp letters in the strip are the chat itself seen through (14:30, while scrolling)
    int sharp = 0;
    for (int y = gap; y < h; y++) {
      b.getPixels(px, 0, w, 0, y, w, 1);
      for (int x = 1; x < w; x++) {
        int p = px[x - 1], q = px[x];
        if (Math.abs((p & 0xff) - (q & 0xff)) > 6 || Math.abs((p >> 8 & 0xff) - (q >> 8 & 0xff)) > 6 || Math.abs((p >> 16 & 0xff) - (q >> 16 & 0xff)) > 6) sharp++;
      }
    }
    sharp /= Math.max(1, h - gap);
    int brokenPart = broken * 100 / w;
    if (rows * 2 > h) worst = 0; // a soft bright spot under the glass, not dots: those lie in a few rows (emulator 14:41)
    return new int[] {worst, brokenPart >= MIN_BROKEN ? brokenRow : worstRow, rows, brokenPart, sharp};
  }

  private static int tint (int c) {
    return (c & 0xff) - ((c >> 16) & 0xff);
  }

  private static void counted (int asked, int[] found, Rect strip) {
    if (found == null) {
      failed++;
      if (asked != STEP_MOVING) testing = false;
      return;
    }
    final long now = SystemClock.uptimeMillis();
    final boolean bad = found[0] >= MIN_DOTS || found[3] >= MIN_BROKEN || found[4] >= MIN_SHARP;
    checks++;
    if (bad) badChecks++;
    worstSharp = Math.max(worstSharp, found[4]);
    if (asked == STEP_MOVING && testing) return;
    if (!testing) {
      if (!bad) {
        lastCleanAt = now;
        return;
      }
      final boolean moving = asked == STEP_MOVING; // the parts are tried only at rest: a moving chat may hide the break by itself
      if (moving ? movingLogAt != 0 && now - movingLogAt < 10000 : lastTestAt != 0 && now - lastTestAt < 60000) return;
      if (moving) {
        movingLogAt = now;
      } else {
        lastTestAt = now;
        testing = true;
      }
      StringBuilder b = new StringBuilder(moving ? "glass: BROKEN while moving — dots " : "glass: BROKEN — dots ").append(found[0]).append(" in row ").append(strip.top + found[1]).append(", rows ").append(found[2]).append(", broken across ").append(found[3]).append(" %, sharp ").append(found[4])
        .append(", strip ").append(strip.toShortString()).append(", clean ").append(lastCleanAt == 0 ? "never seen" : now - lastCleanAt + " ms ago").append(", now ").append(now).append("; before it:");
      for (int i = Math.max(0, count - LINES); i < count; i++) b.append("\n  glass: ").append(lines[i % LINES]);
      Tgx101Diag.mark(b.toString());
      if (!moving) next(STEP_REDRAW);
      return;
    }
    Tgx101Diag.mark("glass: after «" + NAMES[asked] + "» — " + (bad ? "still " + found[0] + " dots, broken across " + found[3] + " %, sharp " + found[4] + ", row " + (strip.top + found[1]) : "CLEAN: this was the spoiled part"));
    if (!bad || asked == STEP_NODE) {
      testing = false;
      return;
    }
    next(asked == STEP_REDRAW ? STEP_FILTER : asked == STEP_FILTER ? STEP_SURFACE : STEP_NODE);
  }

  private static void next (int what) {
    final View glass = view;
    if (glass == null) {
      testing = false;
      return;
    }
    step = what;
    glass.invalidate();
    if (what == STEP_SURFACE) { // the taller layer for a frame, then the same size again
      ui.postDelayed(() -> {
        step = STEP_SURFACE_BACK;
        glass.invalidate();
      }, 120);
    }
    ui.postDelayed(() -> measure(what), 350);
  }
}
