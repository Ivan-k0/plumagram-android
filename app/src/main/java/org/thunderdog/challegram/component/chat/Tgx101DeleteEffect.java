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
package org.thunderdog.challegram.component.chat;

import org.thunderdog.challegram.unsorted.Settings;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.tool.Screen;

import java.util.ArrayList;

/**
 * TGx101: a deleted message leaves the chat by one of two ways (MagiX → Messages and menu → Chat → «Deleting a
 * message», user 2026-12-14): «Дымка» — a soft front wipes it off and a few light puffs drift away to the free side;
 * «Растворение» — it lifts a little, melts into its own blur and fades. Both are drawn UNDER the list from a picture
 * taken when the deletion was asked for: the messages closing in cover what is left of it (as the dust does in the
 * reference). An album that stays, smaller, fades its old look on a layer over the list.
 * (The pixel dust of 2026-10, the «television» of 2026-11 and the sinking of tall messages are gone — «телевизор вообще
 * убери из приложения», 2026-12-14.)
 */
public final class Tgx101DeleteEffect extends View {
  private static final long MAX_SNAPSHOT = 3_000_000L; // the picture itself is seen — sharp

  private static final class Burst {
    Bitmap snapshot;
    final RectF bounds = new RectF();
    long start;
    boolean fade; // an album that stays, smaller: its old look dissolves
    final RectF area = new RectF(); // the piece of the view photographed (an early picture is matched by it)
    float shift; // how far the chat has scrolled since — the dust is tied to the messages, not to the screen
    boolean right; // the bubble stands at the right
    int tone = 0xff808080; // the picture's colour in its middle — a puff taken from a transparent corner gets it
    @Nullable Bitmap soft; // a tiny copy drawn large — the blur it melts into (cheap, every Android)
    int style = Settings.TGX101_DELETE_DISSOLVE; // how it goes (MagiX → Messages and menu → Chat → «Delete animation»)
    // the haze: soft puffs left behind the front, each its own place, colour, size, drift and moment
    float[] px, py, pr, pvx, pvy, prel, plife;
    android.graphics.ColorFilter[] pcolor;
  }

  private final ArrayList<Burst> bursts = new ArrayList<>();
  private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
  private final RectF dst = new RectF();
  private final int[] loc = new int[2], srcLoc = new int[2];

  public Tgx101DeleteEffect (Context context) {
    super(context);
    setWillNotDraw(false);
  }


  /**
   * Takes a snapshot of {@code source} (a message view about to be removed) and turns it to dust where it stands.
   * {@code outline} (the bubble, in the view's coordinates) limits the dust to the message itself.
   */
  private static long lastHapticAt;

  // TGx101 (4PDA 2026-10-18 #262, #272: «вылетает при анимации рассыпания… пока все сообщения не удалятся», «при удалении
  // чата»): clearing a chat removes every visible message at once — a snapshot and thousands of grains for each ran a
  // weak phone out of memory, and a snapshot of a message with pictures in video memory can't be drawn on a software
  // canvas at all. (2026-10-24) a batch shares one snapshot budget; whatever goes wrong here only means no effect, never
  // a crash

  private static Boolean capable;

  /**
   * (user 2026-10-19 «у офф телеграм такой же принцип?») as Telegram's own dust, only on phones strong enough for it:
   * a phone the system calls low on memory, or one giving the app under 256 MB, just lets the message go as before
   */
  private static boolean capable (Context context) {
    if (capable == null) {
      boolean ok = true;
      try {
        android.app.ActivityManager am = (android.app.ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        // isLowRamDevice is Android 4.4+: on 4.3 it threw, the catch left «ok» and the dust ran on the weakest phones
        if (am != null) ok = (Build.VERSION.SDK_INT < 19 || !am.isLowRamDevice()) && am.getMemoryClass() >= 256;
      } catch (Throwable ignored) { }
      capable = ok;
      Tgx101Diag.mark("delete effect: " + (ok ? "on" : "off — a weak phone"));
    }
    return capable;
  }

  // TGx101 (user 2026-10-24 «сделай по уму»): messages deleted together turn to dust as one — like Telegram's own
  // effect, which takes the whole group in one pass. Each message is photographed while it's still whole (take(), before
  // the list destroys it), then launch() gives the batch one budget: the grains are the same size on all of its messages
  // and together stay under the particle cap; the photos share a memory cap — past it they're taken coarser. Twenty
  // messages cost what one big photo does, no «at most 6» any more.
  private final ArrayList<Burst> pending = new ArrayList<>();
  private long pendingPixels;
  private int pendingAsked;
  private static final long BATCH_SNAPSHOT = 6_000_000L;
  private static final float COARSE = .35f;

  // (phone check 2026-12-14: a deleted photo dissolved blurred — «delete for everyone» removes the file first, the picture
  // falls back to its blurred preview before the message is reported gone): the messages on screen are photographed when
  // the deletion is asked for, still sharp; take() / takeFade() use that picture when the list then lets them go
  private final java.util.IdentityHashMap<View, Burst> early = new java.util.IdentityHashMap<>();
  private long earlyAt;
  private static final long EARLY_FRESH_MS = 4000;
  private static final long EARLY_SNAPSHOT = 300_000L; // (phone check 2026-12-14: 0.6 Mp of a photo took 23 ms — two frames at 120 Hz)

  private void dropEarly () {
    for (Burst b : early.values()) b.snapshot.recycle();
    early.clear();
  }

  public void takeEarly (View source, @Nullable Path outline, boolean whole) {
    if (!capable(getContext()) || source == null || source.getWidth() <= 0 || source.getHeight() <= 0 || !source.isShown()) return;
    long now = SystemClock.uptimeMillis();
    if (now - earlyAt > EARLY_FRESH_MS) dropEarly();
    earlyAt = now;
    Burst old = early.remove(source);
    if (old != null) old.snapshot.recycle();
    RectF area = areaOf(source, whole ? null : outline);
    if (area == null) return;
    // (user video 2026-12-14 20:31 «растворение с пролагом»: the tap on «Delete» held the main thread 100–160 ms — a big
    // photo drawn at full size): the early picture is taken at most EARLY_SNAPSHOT pixels; it is seen only going away
    double pixels = Math.max(1.0, (double) area.width() * area.height());
    float scale = (float) Math.min(1.0, Math.sqrt(EARLY_SNAPSHOT / pixels));
    long t0 = SystemClock.uptimeMillis();
    Burst b = snapshot(source, area, whole || !outlineFits(source, outline) ? null : outline, Math.max(scale, .25f));
    long spent = SystemClock.uptimeMillis() - t0;
    if (spent > 8) Tgx101Diag.mark("delete effect: early picture " + Math.round(area.width()) + "×" + Math.round(area.height()) + " at " + Math.round(scale * 100) + "% took " + spent + " ms");
    if (b != null) {
      b.area.set(area);
      early.put(source, b);
    }
  }

  private static boolean outlineFits (View source, @Nullable Path outline) {
    if (outline == null) return false;
    RectF r = new RectF();
    outline.computeBounds(r, true);
    return r.width() > 0 && r.height() > 0 && r.intersect(0, 0, source.getWidth(), source.getHeight());
  }

  private static @Nullable RectF areaOf (View source, @Nullable Path outline) {
    RectF area = new RectF(0, 0, source.getWidth(), source.getHeight());
    if (outline != null) {
      RectF r = new RectF();
      outline.computeBounds(r, true);
      if (r.width() > 0 && r.height() > 0 && r.intersect(area)) area.set(r);
    }
    return area;
  }

  /** The picture taken when the deletion was asked for, if it is of the same piece of this view and still fresh */
  private @Nullable Burst earlyFor (View source, RectF area) {
    Burst b = early.remove(source);
    if (b == null) return null;
    if (SystemClock.uptimeMillis() - earlyAt > EARLY_FRESH_MS || Math.abs(b.area.width() - area.width()) > 1f || Math.abs(b.area.height() - area.height()) > 1f) {
      b.snapshot.recycle();
      return null;
    }
    source.getLocationInWindow(srcLoc);
    getLocationInWindow(loc);
    float bl = srcLoc[0] - loc[0] + area.left, bt = srcLoc[1] - loc[1] + area.top;
    b.bounds.set(bl, bt, bl + area.width(), bt + area.height());
    return b;
  }

  /** Photographs a message view about to leave the list ({@code null}: not on screen); {@link #launch()} lets the batch go */
  public void take (@Nullable View source, @Nullable Path outline) {
    take(source, outline, false);
  }

  public void take (@Nullable View source, @Nullable Path outline, boolean right) {
    pendingAsked++;
    if (!capable(getContext()) || source == null || source.getWidth() <= 0 || source.getHeight() <= 0 || !source.isShown()) return;
    try {
      RectF area = new RectF(0, 0, source.getWidth(), source.getHeight());
      if (outline != null) {
        RectF r = new RectF();
        outline.computeBounds(r, true);
        if (r.width() > 0 && r.height() > 0 && r.intersect(area)) area.set(r);
        else outline = null;
      }
      double pixels = Math.max(1.0, (double) area.width() * area.height());
      long left = BATCH_SNAPSHOT - pendingPixels;
      float scale = (float) Math.min(1.0, Math.sqrt(Math.min(MAX_SNAPSHOT, Math.max(0, left)) / pixels));
      scale = Math.max(scale, COARSE);
      Burst b = earlyFor(source, area);
      if (b == null) b = snapshot(source, area, outline, scale);
      if (b != null) {
        b.right = right;
        pending.add(b);
        pendingPixels += (long) (b.snapshot.getWidth()) * b.snapshot.getHeight();
      }
    } catch (Throwable t) {
      Tgx101Diag.mark("delete effect: snapshot failed " + t.getClass().getSimpleName() + " " + t.getMessage());
    }
  }

  /** Photographs an album about to be laid out smaller — {@link #launch()} lets it dissolve over the new layout */
  public void takeFade (@Nullable View source) {
    if (!capable(getContext()) || source == null || source.getWidth() <= 0 || source.getHeight() <= 0 || !source.isShown()) return;
    RectF area = new RectF(0, 0, source.getWidth(), source.getHeight());
    double pixels = Math.max(1.0, (double) area.width() * area.height());
    float scale = (float) Math.min(1.0, Math.sqrt(MAX_SNAPSHOT / pixels));
    Burst b = earlyFor(source, area);
    if (b == null) b = snapshot(source, area, null, Math.max(scale, COARSE));
    if (b != null) {
      b.fade = true;
      pending.add(b);
      pendingAsked++;
    }
  }


  /** When the chat may start closing in after the last batch set off */
  public long tgx101GapDelay () {
    // (user 2026-12-14 «пыль сделана по уму: она улетает, и пока летит, чат сдвигается и прикрывает»): the chat closes in
    // while it goes — at once for the dissolve, a moment after the haze's front sets off
    if (lastStyle == Settings.TGX101_DELETE_DISSOLVE) return 0;
    return 90; // the haze
  }
  private int lastStyle = Settings.TGX101_DELETE_DISSOLVE;

  /** The deleted messages are drawn under the list (the haze, the dissolve): rows coming in cover them, they mustn't fade in */
  public boolean dustUnderList () {
    return true;
  }

  /** The last batch sank (tall) — its gap closes over a longer, softer glide */


  public void launch () {
    dropEarly(); // what the list didn't let go of (the deletion failed, or was of messages off screen)
    int asked = pendingAsked;
    pendingAsked = 0;
    pendingPixels = 0;
    if (asked == 0) return;
    // one tap for the whole batch (user 2026-10-13 «при удалении нескольких сообщений виброотклик должен быть одинарный»)
    long now = SystemClock.uptimeMillis();
    if (now - lastHapticAt > 300) {
      org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.CLICK);
    }
    lastHapticAt = now;
    if (pending.isEmpty()) {
      if (capable(getContext())) Tgx101Diag.mark("delete effect: no snapshot (" + asked + " not on screen)");
      return;
    }
    ArrayList<Burst> batch = new ArrayList<>(pending);
    pending.clear();
    try {
      long t0 = SystemClock.uptimeMillis();
      ArrayList<Burst> leaving = new ArrayList<>();
      for (Burst b : batch) {
        b.start = now;
        if (!b.fade) {
          leaving.add(b);
          try {
            int sw = Math.max(1, b.snapshot.getWidth() / 10), sh = Math.max(1, b.snapshot.getHeight() / 10);
            b.soft = Bitmap.createScaledBitmap(b.snapshot, sw, sh, true);
          } catch (Throwable ignored) {
            b.soft = null;
          }
        }
        bursts.add(b);
      }
      // (user 2026-12-14 «приведём анимацию удаления к единому стилю, лёгкая анимация исчезновения», mockup «Удаление
      // пузырей»: Б «Лёгкое растворение» and В «Дымка»; «телевизор вообще убери из приложения»): one way for every message
      int style = Settings.instance().tgx101DeleteStyle();
      lastStyle = style;
      // (user video 2026-12-14 20:54 «дымка на пустом месте»): 4–5 big messages at once gave ~150 puffs hanging over the
      // freed screen — one deletion has at most 36 of them, shared between its messages
      int budget = Math.max(3, Math.min(24, 36 / Math.max(1, leaving.size())));
      for (Burst b : leaving) {
        b.style = style;
        if (b.soft != null) {
          try { b.tone = b.soft.getPixel(b.soft.getWidth() / 2, b.soft.getHeight() / 2) | 0xff000000; } catch (Throwable ignored) { }
        }
        if (style == Settings.TGX101_DELETE_HAZE) makePuffs(b, budget);
      }
      int made = batch.size();
      batch.clear();
      setVisibility(VISIBLE);
      if (over != null) over.postInvalidateOnAnimation();
      postInvalidateOnAnimation();
      Tgx101Diag.mark("delete effect: " + made + " message(s) of " + asked + ", " + (style == Settings.TGX101_DELETE_HAZE ? "haze" : "dissolve") + ", " + (SystemClock.uptimeMillis() - t0) + " ms");
    } catch (Throwable t) {
      for (Burst b : batch) if (b.snapshot != null && !b.snapshot.isRecycled() && !bursts.contains(b)) b.snapshot.recycle();
      Tgx101Diag.mark("delete effect: failed " + t.getClass().getSimpleName() + " " + t.getMessage());
    }
  }

  // ---- В «Дымка»: a front wipes the message off from left to right and leaves a few soft puffs of its own colours that
  // drift up and to the right and melt — the dust's way of going, without thousands of grains

  // (phone check 2026-12-14, video: the puffs, the bubble's own blue, hung ~0.7 s over the neighbour sliding into the place —
  // a smudge over «2»): smaller, lighter than the bubble, fainter, and quickly away up and to the right
  private static final float HAZE_SWEEP = .34f, HAZE_JITTER = .05f, PUFF_LIFE = .42f, PUFF_LIFE_RANGE = .16f; // under the list now: nothing to smudge, so a little longer
  private static final float HAZE_END = HAZE_SWEEP + HAZE_JITTER + PUFF_LIFE + PUFF_LIFE_RANGE;
  private static @Nullable Bitmap puff;
  private final Paint puffPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);

  private static Bitmap puff () {
    if (puff == null || puff.isRecycled()) {
      // (user video 2026-12-14 20:54 «с пикселями»): 64 px grown to ~240 px went blocky — 128 px and a gaussian-like falloff
      int n = 128;
      puff = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
      Canvas c = new Canvas(puff);
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
      p.setShader(new android.graphics.RadialGradient(n / 2f, n / 2f, n / 2f, new int[] {0xffffffff, 0xc0ffffff, 0x60ffffff, 0x1cffffff, 0x00ffffff}, new float[] {0f, .25f, .5f, .75f, 1f}, android.graphics.Shader.TileMode.CLAMP));
      c.drawCircle(n / 2f, n / 2f, n / 2f, p);
    }
    return puff;
  }

  private void makePuffs (Burst b, int budget) {
    float w = b.bounds.width(), h = b.bounds.height(), dp = Screen.density();
    float step = 22f * dp;
    int n = Math.max(3, Math.min(budget, Math.round(w * h / (step * step))));
    b.px = new float[n]; b.py = new float[n]; b.pr = new float[n]; b.pvx = new float[n]; b.pvy = new float[n]; b.prel = new float[n]; b.plife = new float[n];
    b.pcolor = new android.graphics.ColorFilter[n];
    Bitmap src = b.soft != null ? b.soft : b.snapshot;
    // (phone check 2026-12-14: over the list the puffs lay ~0.3 s on the neighbour that took the place — a smudge): the
    // whole haze is under the list, and the puffs go to the free side — left from an outgoing message, right from an
    // incoming one — where nothing covers them; the messages closing in hide the rest
    View parent = this;
    float dir = b.bounds.centerX() > parent.getWidth() / 2f ? -1f : 1f;
    for (int i = 0; i < n; i++) {
      float fx = rnd(i * 5 + 3), fy = rnd(i * 9 + 7);
      // (user video 2026-12-14 20:43): puffs born over the whole width showed in the gaps between the messages that came
      // over it — they are born at the free edge only, in a band of at most 90 dp, and drift out from there
      float band = Math.min(w, 90f * dp);
      b.px[i] = dir < 0 ? b.bounds.left + fx * band : b.bounds.right - fx * band;
      b.py[i] = b.bounds.top + fy * h;
      b.pr[i] = (9f + 6f * rnd(i * 13 + 1)) * dp; // soft clouds, not specks
      b.pvx[i] = dir * (60f + 70f * rnd(i * 17 + 4)) * dp;
      b.pvy[i] = -(90f + 110f * rnd(i * 19 + 6)) * dp;
      b.prel[i] = .12f * fx + HAZE_JITTER * rnd(i * 23 + 8); // with the picture going out, not after it
      b.plife[i] = PUFF_LIFE + PUFF_LIFE_RANGE * rnd(i * 29 + 2);
      int col;
      try {
        col = src.getPixel(Math.min(src.getWidth() - 1, (int) (fx * src.getWidth())), Math.min(src.getHeight() - 1, (int) (fy * src.getHeight())));
      } catch (Throwable t) {
        col = 0xff808080;
      }
      if ((col >>> 24) < 60) col = b.tone; // a corner outside the bubble's rounding
      col = org.thunderdog.challegram.theme.Theme.isDark() ? lighten(col, .6f) : mix(col | 0xff000000, 0xffffffff, .5f); // light haze, never dark specks
      b.pcolor[i] = new android.graphics.PorterDuffColorFilter(col | 0xff000000, android.graphics.PorterDuff.Mode.SRC_IN);
    }
  }

  private final RectF edge = new RectF();
  private final Paint edgePaint = new Paint();
  private float fadeShaderFeather = -1f;

  private void drawHaze (Canvas c, Burst b, float t) {
    if (t < 0f) t = 0f;
    float w = b.bounds.width(), dp = Screen.density();
    float front = b.bounds.left + w * Math.min(1f, t / HAZE_SWEEP);
    // (phone check 2026-12-14: a hard cut with a darker blurred band at it, a vertical stripe running over a photo): the
    // edge is a soft gradient of the picture itself — it thins out to nothing over 28 dp
    float feather = 28f * dp;
    if (front - feather < b.bounds.right) {
      float from = Math.max(b.bounds.left, front - feather);
      edge.set(from, b.bounds.top, b.bounds.right, b.bounds.bottom);
      // (user video 2026-12-14 20:43 «дымка остаётся позади пузырей и бросается в глаза, особенно справа»): the picture
      // under the list showed in the gaps between the messages that came over it — its right part, wiped last, longest.
      // The picture itself goes out in ~0.2 s whatever the front has reached; the puffs go on in the free space
      float gone = Math.max(0f, Math.min(1f, (t - .04f) / .18f));
      int alpha = Math.round(255 * (1f - gone * gone * (3f - 2f * gone)));
      if (alpha <= 0) { drawPuffs(c, b, t); return; }
      int save = c.saveLayerAlpha(edge, alpha, Canvas.ALL_SAVE_FLAG);
      c.drawBitmap(b.snapshot, null, b.bounds, bitmapPaint);
      if (fadeShaderFeather != feather) {
        fadeShaderFeather = feather;
        edgePaint.setShader(new android.graphics.LinearGradient(0, 0, feather, 0, 0x00000000, 0xff000000, android.graphics.Shader.TileMode.CLAMP));
        edgePaint.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN));
      }
      c.translate(front - feather, 0);
      c.drawRect(from - (front - feather), b.bounds.top, b.bounds.right - (front - feather), b.bounds.bottom, edgePaint);
      c.restoreToCount(save);
    }
    drawPuffs(c, b, t);
  }

  private void drawPuffs (Canvas c, Burst b, float t) {
    if (b.px == null) return;
    float dp = Screen.density();
    Bitmap p = puff();
    // (phone check 2026-12-14, a big photo: its puffs went far, under other messages, and flickered in the gaps between
    // them — dark specks all over the chat): the haze stays by its message, a little out to the free side and up
    // (user video 2026-12-14 20:54 «кончики острые квадраты»): that was a clip rectangle cutting the puffs — they thin
    // out by the way they have gone instead, gone at 60 dp
    float reach = 60f * dp;
    for (int i = 0; i < b.px.length; i++) {
      float u = t - b.prel[i];
      if (u <= 0f) continue;
      float a = 1f - u / b.plife[i];
      if (a <= 0f) continue;
      float in = Math.min(1f, u / .06f);
      float r = b.pr[i] * (1f + 1f * (u / b.plife[i]));
      float x = b.px[i] + b.pvx[i] * u, y = b.py[i] + b.pvy[i] * u - 120f * dp * u * u;
      float went = (float) Math.hypot(x - b.px[i], y - b.py[i]) / reach;
      float near = went >= 1f ? 0f : 1f - went * went;
      if (near <= 0f) continue;
      puffPaint.setColorFilter(b.pcolor[i]);
      puffPaint.setAlpha((int) (255 * .45f * in * a * a * near));
      dst.set(x - r, y - r, x + r, y + r);
      c.drawBitmap(p, null, dst, puffPaint);
    }
  }

  // ---- Б «Лёгкое растворение»: it lifts a little, goes out of focus and fades — no grains at all

  private static final float DISSOLVE_END = .23f;

  private void drawDissolve (Canvas c, Burst b, float t) {
    float f = Math.max(0f, Math.min(1f, t / DISSOLVE_END));
    float e = 1f - (1f - f) * (1f - f);
    float alpha = (float) Math.pow(1f - f, 1.3);
    if (alpha <= 0f) return;
    float lift = 10f * Screen.density() * e, scale = 1f - .02f * e;
    float cx = b.bounds.centerX(), cy = b.bounds.centerY() - lift;
    dst.set(cx - b.bounds.width() / 2f * scale, cy - b.bounds.height() / 2f * scale, cx + b.bounds.width() / 2f * scale, cy + b.bounds.height() / 2f * scale);
    float melt = b.soft != null ? Math.min(1f, f * 1.8f) : 0f;
    if (melt < 1f) {
      bitmapPaint.setAlpha((int) (255 * alpha * (1f - melt)));
      c.drawBitmap(b.snapshot, null, dst, bitmapPaint);
    }
    if (melt > 0f) {
      bitmapPaint.setAlpha((int) (255 * alpha * melt));
      c.drawBitmap(b.soft, null, dst, bitmapPaint);
    }
    bitmapPaint.setAlpha(255);
  }

  private @Nullable Burst snapshot (View source, RectF area, @Nullable Path outline, float scale) {
    int w = Math.max(1, Math.round(area.width())), h = Math.max(1, Math.round(area.height()));
    int bw = Math.max(1, Math.round(w * scale)), bh = Math.max(1, Math.round(h * scale));
    Bitmap snapshot;
    try {
      snapshot = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
    } catch (Throwable t) {
      return null;
    }
    Canvas sc = new Canvas(snapshot);
    sc.scale(bw / (float) w, bh / (float) h);
    sc.translate(-area.left, -area.top);
    if (outline != null) sc.clipPath(outline);
    try {
      source.draw(sc);
    } catch (Throwable t) {
      snapshot.recycle(); // e.g. «Software rendering doesn't support hardware bitmaps»
      Tgx101Diag.mark("delete effect: snapshot failed " + t.getClass().getSimpleName());
      return null;
    }
    Burst b = new Burst();
    b.snapshot = snapshot;
    source.getLocationInWindow(srcLoc);
    getLocationInWindow(loc);
    float bl = srcLoc[0] - loc[0] + area.left, bt = srcLoc[1] - loc[1] + area.top;
    b.bounds.set(bl, bt, bl + w, bt + h);
    return b;
  }



  private static int lighten (int c, float f) {
    int r = (c >> 16) & 0xff, g = (c >> 8) & 0xff, bl = c & 0xff;
    r += (int) ((255 - r) * f); g += (int) ((255 - g) * f); bl += (int) ((255 - bl) * f);
    return 0xff000000 | (r << 16) | (g << 8) | bl;
  }

  private static int mix (int a, int b, float f) {
    int ar = (a >> 16) & 0xff, ag = (a >> 8) & 0xff, ab = a & 0xff;
    int br = (b >> 16) & 0xff, bg = (b >> 8) & 0xff, bb = b & 0xff;
    return 0xff000000 | ((int) (ar + (br - ar) * f) << 16) | ((int) (ag + (bg - ag) * f) << 8) | (int) (ab + (bb - ab) * f);
  }

  /** The chat list scrolled by {@code dy} (content moved up by it) — the dust goes with it */
  public void onListScrolled (int dy) {
    if (bursts.isEmpty() || dy == 0) return;
    for (Burst b : bursts) b.shift -= dy;
    invalidate();
  }

  private static float rnd (int i) {
    double x = Math.sin(i * 127.1 + 311.7) * 43758.5453;
    return (float) (x - Math.floor(x));
  }

  @Override
  protected void onDraw (Canvas c) {
    if (bursts.isEmpty()) return;
    try {
      drawAll(c);
    } catch (Throwable t) {
      // no dust rather than a crash: drop what's flying
      Tgx101Diag.mark("delete effect: draw failed " + t.getClass().getSimpleName() + " " + t.getMessage());
      for (Burst b : bursts) {
        if (b.snapshot != null && !b.snapshot.isRecycled()) b.snapshot.recycle();
        if (b.soft != null && !b.soft.isRecycled()) b.soft.recycle();
      }
      bursts.clear();
      setVisibility(INVISIBLE);
    }
  }

  private static final float FADE_END = .15f; // (2026-12-14: .18 linear — two layouts seen at once ~0.2 s)


  /** (phone check 2026-12-14: with the haze under the list the old album, laid over its new look, was hidden by it — the
   *  album snapped to the new layout): the album's old look fades on a layer over the list */
  private @Nullable View over;

  public View overLayer () {
    if (over == null) {
      over = new View(getContext()) {
        @Override
        protected void onDraw (Canvas c) {
          long now = SystemClock.uptimeMillis();
          boolean more = false;
          for (Burst b : bursts) {
            if (!onTop(b) || b.snapshot.isRecycled()) continue;
            float t = (now - b.start) / 1000f;
            more = true;
            int save = c.save();
            c.translate(0, b.shift);
            drawOne(c, b, t);
            c.restoreToCount(save);
          }
          if (more) postInvalidateOnAnimation();
        }
      };
      over.setWillNotDraw(false);
    }
    return over;
  }

  /** An album's old look goes over the list; the haze and the dissolve under it, the chat covers them */
  private static boolean onTop (Burst b) {
    return b.fade;
  }

  private void drawOne (Canvas c, Burst b, float t) {
    if (b.fade) {
      drawFade(c, b, t);
    } else if (b.style == Settings.TGX101_DELETE_DISSOLVE) {
      drawDissolve(c, b, t);
    } else {
      drawHaze(c, b, t);
    }
  }

  private void drawFade (Canvas c, Burst b, float t) {
    float a = Math.max(0f, 1f - t / FADE_END);
    bitmapPaint.setAlpha((int) (255 * a * a)); // most of it gone in the first half: the double picture is barely seen
    c.drawBitmap(b.snapshot, null, b.bounds, bitmapPaint);
    bitmapPaint.setAlpha(255);
  }

  private void drawAll (Canvas c) {
    long now = SystemClock.uptimeMillis();
    for (int k = bursts.size() - 1; k >= 0; k--) {
      Burst b = bursts.get(k);
      float t = (now - b.start) / 1000f;
      float end = b.fade ? FADE_END : b.style == Settings.TGX101_DELETE_DISSOLVE ? DISSOLVE_END : HAZE_END;
      if (t >= end) {
        b.snapshot.recycle();
        if (b.soft != null && b.soft != b.snapshot) b.soft.recycle();
        bursts.remove(k);
        continue;
      }
      int save = c.save();
      c.translate(0, b.shift);
      if (over != null && onTop(b)) {
        // drawn on the layer over the list
      } else {
        drawOne(c, b, t);
      }
      c.restoreToCount(save);
    }
    if (!bursts.isEmpty()) {
      postInvalidateOnAnimation();
    } else {
      setVisibility(INVISIBLE);
    }
  }


}
