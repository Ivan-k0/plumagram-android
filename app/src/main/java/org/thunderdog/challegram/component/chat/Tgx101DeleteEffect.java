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
 * TGx101: a deleted message leaves the chat by one of two ways (MagiX → Messages and menu → Chat → «Delete
 * animation»; «Без анимации» is the third, handled by the chat): «Растворение» — it lifts a little, melts into its own
 * blur and fades, drawn UNDER the list; «Песок» — it crumbles into grains in a wave from the left, its whole part under
 * the list, the falling grains over it. Both from a picture taken when the deletion was asked for: the messages closing
 * in cover what is left of it (as the dust does in the reference). An album that stays, smaller, fades its old look on a
 * layer over the list.
 * (The pixel dust of 2026-10, the «television» of 2026-11, the sinking of tall messages, and the haze and the burn of
 * 2026-12-14 are gone — «оставляем песок, без анимации и растворение, остальное убираем», 2026-12-14 23:25.)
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
    @Nullable Bitmap soft; // a tiny copy drawn large — the blur it melts into (cheap, every Android)
    int style = Settings.TGX101_DELETE_DISSOLVE; // how it goes (MagiX → Messages and menu → Chat → «Delete animation»)
    // the sand: the picture cut into square grains, each falling from its place in a wave from the left
    float[] gx, gy, gr1, gr2;
    int[] gcol; // a grain's colour (Android < 10: grains are plain squares)
    float gsize; // a grain's side, px
    @Nullable Paint gpaint; // the picture as a texture (Android 10+: every grain in one drawVertices)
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
    // while it goes — at once for the dissolve, once the sand has crumbled
    if (lastStyle == Settings.TGX101_DELETE_DISSOLVE) return 0;
    if (lastStyle == Settings.TGX101_DELETE_SAND) return SAND_GONE; // (phone check 21:55: at 60 ms the grains just set off lay over the message come into the place — two texts) the sand pours away first
    return 0;
  }
  private int lastStyle = Settings.TGX101_DELETE_DISSOLVE;

  /** The deleted messages are drawn under the list (the dissolve, the sand's whole part): rows coming in cover them, they mustn't fade in */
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
      float areaAll = 0f;
      for (Burst b : leaving) areaAll += Math.max(1f, b.bounds.width() * b.bounds.height());
      for (Burst b : leaving) {
        float share = Math.max(1f, b.bounds.width() * b.bounds.height()) / areaAll;
        b.style = style;
        if (style == Settings.TGX101_DELETE_SAND) makeSand(b, share);
      }
      int made = batch.size();
      batch.clear();
      setVisibility(VISIBLE);
      if (over != null) over.postInvalidateOnAnimation();
      postInvalidateOnAnimation();
      Tgx101Diag.mark("delete effect: " + made + " message(s) of " + asked + ", " + (style == Settings.TGX101_DELETE_SAND ? "sand" : "dissolve") + ", " + (SystemClock.uptimeMillis() - t0) + " ms");
    } catch (Throwable t) {
      for (Burst b : batch) if (b.snapshot != null && !b.snapshot.isRecycled() && !bursts.contains(b)) b.snapshot.recycle();
      Tgx101Diag.mark("delete effect: failed " + t.getClass().getSimpleName() + " " + t.getMessage());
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

  // ---- «Песок» (user 2026-12-14, mockups «7 анимаций удаления» → «Песок поверх», tried «Сгорание» → «давай песок лучше»):
  // the message turns to sand that pours down over the chat in a wave from the left, as the official app's dust flies
  // over the messages; the chat closes in under it once the wave has gone most of its way. Grains of ~2.5 dp (at most
  // 7000) drawn as one textured drawVertices on Android 10+ (a hardware canvas draws vertices only from there); before it
  // plain squares of the picture's colours, coarser (at most 1200)
  // (phone check 21:58: the grains that set off last hung a few frames over the message come into the place — they were
  // kicked up first): they pour down at once, live shorter and fade faster
  // (user 23:05 «на нескольких фото подряд и большом тексте обрывается резко, нужно плавнее конец, как настоящий песок, но
  // лететь на весь экран он не должен»): the grains live longer and fade on a soft curve, fall slower and shorter
  // (≤ ~150 dp), and the chat waits until the whole picture has crumbled (SAND_GONE) instead of covering its rest
  private static final float SAND_SWEEP = .26f, SAND_JITTER = .05f, SAND_LIFE = .45f, SAND_LIFE_RANGE = .3f;
  static final long SAND_GONE = Math.round((SAND_SWEEP + SAND_JITTER) * 1000) + 20;
  private static final float SAND_END = SAND_SWEEP + SAND_JITTER + SAND_LIFE + SAND_LIFE_RANGE;
  private static final boolean SAND_VERTICES = android.os.Build.VERSION.SDK_INT >= 29;
  private float[] sandVerts, sandTexs;
  private int[] sandColors;
  private short[] sandIndices;
  private final Paint sandRectPaint = new Paint();

  // (user video 2026-12-14 22:38 «сгорание на большом тексте резкое»): 4 long messages split one 7000-cell budget into
  // 7.5 dp blocks. The cells are shared by area now; (user video 22:51, the sand on a screenshot coarse next to the
  // reference's dust) 16000 in all (24000 was too heavy, 23:55), drawn in parts of 8000 (the short indices of one draw)
  private void makeSand (Burst b, float share) {
    float w = b.bounds.width(), h = b.bounds.height(), dp = Screen.density();
    if (w < 1f || h < 1f) return;
    int budget = Math.max(400, Math.min(MAX_CELLS, (int) ((SAND_VERTICES ? MAX_CELLS : 1200) * share)));
    float size = Math.max((SAND_VERTICES ? 2f : 3.5f) * dp, (float) Math.sqrt(w * h / budget));
    int cols, rows;
    while (true) {
      cols = Math.max(1, (int) Math.ceil(w / size));
      rows = Math.max(1, (int) Math.ceil(h / size));
      if (cols * rows <= MAX_CELLS + 400) break;
      size *= 1.05f;
    }
    int n = cols * rows;
    b.gsize = size;
    b.gx = new float[n]; b.gy = new float[n]; b.gr1 = new float[n]; b.gr2 = new float[n];
    Bitmap src = b.snapshot;
    float sx = src.getWidth() / w, sy = src.getHeight() / h;
    if (!SAND_VERTICES) b.gcol = new int[n];
    for (int i = 0; i < n; i++) {
      int cx = i % cols, cy = i / cols;
      b.gx[i] = cx * size;
      b.gy[i] = cy * size;
      b.gr1[i] = rnd(i * 3 + 1);
      b.gr2[i] = rnd(i * 7 + 5);
      if (b.gcol != null) {
        int px = Math.min(src.getWidth() - 1, (int) ((cx + .5f) * size * sx)), py = Math.min(src.getHeight() - 1, (int) ((cy + .5f) * size * sy));
        try { b.gcol[i] = src.getPixel(px, py); } catch (Throwable t) { b.gcol[i] = 0; }
      }
    }
    if (SAND_VERTICES) {
      Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
      p.setShader(new android.graphics.BitmapShader(src, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP));
      b.gpaint = p;
      int verts = n * 4;
      if (sandVerts == null || sandVerts.length < verts * 2) {
        sandVerts = new float[verts * 2];
        sandTexs = new float[verts * 2];
        sandColors = new int[verts];
      }
      if (sandIndices == null) {
        sandIndices = new short[CHUNK * 6];
        for (int i = 0; i < CHUNK; i++) {
          int v = i * 4, o = i * 6;
          sandIndices[o] = (short) v; sandIndices[o + 1] = (short) (v + 1); sandIndices[o + 2] = (short) (v + 2);
          sandIndices[o + 3] = (short) (v + 1); sandIndices[o + 4] = (short) (v + 3); sandIndices[o + 5] = (short) (v + 2);
        }
      }
    }
  }

  private static final int MAX_CELLS = 16000, CHUNK = 8000;

  /** Textured (texs != null) or plain quads, in parts of CHUNK: one draw's indices are shorts */
  private void drawQuads (Canvas c, int count, float[] verts, @Nullable float[] texs, int[] colors, Paint paint) {
    for (int from = 0; from < count; from += CHUNK) {
      int k = Math.min(CHUNK, count - from);
      c.drawVertices(Canvas.VertexMode.TRIANGLES, k * 8, verts, from * 8, texs, from * 8, colors, from * 4, sandIndices, 0, k * 6, paint);
    }
  }

  private static void quad (float[] v, int at, float x0, float y0, float x1, float y1) {
    v[at] = x0; v[at + 1] = y0; v[at + 2] = x1; v[at + 3] = y0;
    v[at + 4] = x0; v[at + 5] = y1; v[at + 6] = x1; v[at + 7] = y1;
  }

  private void drawSand (Canvas c, Burst b, float t) {
    if (b.gx == null) return;
    if (t < 0f) t = 0f;
    float w = b.bounds.width(), dp = Screen.density(), size = b.gsize;
    float sx = b.snapshot.getWidth() / w, sy = b.snapshot.getHeight() / b.bounds.height();
    float left = b.bounds.left, top = b.bounds.top;
    // (user 23:55 «песок вышел тяжёлым?», journal 23:51:40: 3 messages, 41 of 97 frames over 20 ms, the GPU's part):
    // every grain was drawn, the still whole part too — up to 24000 quads a frame. Right of where the wave can have
    // reached (no grain there has set off yet) the picture is drawn whole, in one go; grains only where it crumbles
    float wholeFrom = w;
    if (drawPart != PART_FLYING) {
      float reach = Math.max(0f, t / SAND_SWEEP) * w; // a grain at x sets off at x / w * SWEEP + JITTER * r ≥ x / w * SWEEP
      wholeFrom = Math.min(w, (float) Math.ceil(reach / size) * size);
      if (wholeFrom < w) {
        int save = c.save();
        c.clipRect(left + wholeFrom, top, left + w, top + b.bounds.height());
        bitmapPaint.setAlpha(255);
        c.drawBitmap(b.snapshot, null, b.bounds, bitmapPaint);
        c.restoreToCount(save);
      }
    }
    int live = 0;
    for (int i = 0; i < b.gx.length; i++) {
      if (b.gx[i] >= wholeFrom) continue; // in the whole picture
      float u = t - (b.gx[i] / w * SAND_SWEEP + SAND_JITTER * b.gr2[i]);
      if (drawPart == PART_WHOLE ? u > 0f : drawPart == PART_FLYING && u <= 0f) continue;
      float x = b.gx[i], y = b.gy[i], s = size, a = 1f;
      if (u > 0f) {
        float life = SAND_LIFE + SAND_LIFE_RANGE * b.gr1[i];
        float q = u / life;
        if (q >= 1f) continue;
        a = 1f - q * q * (3f - 2f * q); // soft to the end
        x += (b.gr1[i] - .5f) * 50f * dp * u;
        y += (30f + 40f * b.gr2[i]) * dp * u + 260f * dp * u * u;
        s = size * (1f - .5f * Math.min(1f, u / .1f)); // a grain once off: fine dust, not a block
      }
      if (b.gpaint == null) {
        int col = b.gcol[i];
        int alpha = (int) ((col >>> 24) * a);
        if (alpha <= 0) continue;
        sandRectPaint.setColor((col & 0xffffff) | (alpha << 24));
        c.drawRect(left + x, top + y, left + x + s, top + y + s, sandRectPaint);
        continue;
      }
      int v = live * 8, k = live * 4;
      quad(sandVerts, v, left + x, top + y, left + x + s, top + y + s);
      quad(sandTexs, v, b.gx[i] * sx, b.gy[i] * sy, (b.gx[i] + size) * sx, (b.gy[i] + size) * sy);
      int col = ((int) (255 * a) << 24) | 0xffffff;
      sandColors[k] = sandColors[k + 1] = sandColors[k + 2] = sandColors[k + 3] = col;
      live++;
    }
    if (b.gpaint != null && live > 0) {
      drawQuads(c, live, sandVerts, sandTexs, sandColors, b.gpaint);
    }
  }

  // (phone check 2026-12-14 21:48: what hadn't gone yet lay over the message coming into its place — text on text): the
  // sand's still whole part is drawn under the list, where the message coming in covers it; only what
  // flies (grains, sparks) is drawn over it
  private static final int PART_ALL = 0, PART_WHOLE = 1, PART_FLYING = 2;
  private int drawPart = PART_ALL;

  private static boolean split (Burst b) {
    return !b.fade && (b.style == Settings.TGX101_DELETE_SAND);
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
            drawPart = split(b) ? PART_FLYING : PART_ALL;
            drawOne(c, b, t);
            drawPart = PART_ALL;
            c.restoreToCount(save);
          }
          if (more) postInvalidateOnAnimation();
        }
      };
      over.setWillNotDraw(false);
    }
    return over;
  }

  /** An album's old look goes over the list; the dissolve and the sand under it, the chat covers them */
  private static boolean onTop (Burst b) {
    // (user 2026-12-14: in the official app the dust flies over the messages): the sand falls over them too
    return b.fade || b.style == Settings.TGX101_DELETE_SAND;
  }

  private void drawOne (Canvas c, Burst b, float t) {
    if (b.fade) {
      drawFade(c, b, t);
    } else if (b.style == Settings.TGX101_DELETE_SAND) {
      drawSand(c, b, t);
    } else {
      drawDissolve(c, b, t);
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
      float end = b.fade ? FADE_END : b.style == Settings.TGX101_DELETE_SAND ? SAND_END : DISSOLVE_END;
      if (t >= end) {
        b.snapshot.recycle();
        if (b.soft != null && b.soft != b.snapshot) b.soft.recycle();
        bursts.remove(k);
        continue;
      }
      int save = c.save();
      c.translate(0, b.shift);
      if (over != null && onTop(b)) {
        if (split(b)) { // its whole part here, under the list; the flying one on the layer over it
          drawPart = PART_WHOLE;
          drawOne(c, b, t);
          drawPart = PART_ALL;
        }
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
