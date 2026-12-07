package org.thunderdog.challegram.mediaview;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/**
 * TGx101 (user 2026-12-07 «другую подсветку переделать как в AnimeLib-Mobile… лучше всего видно в динамичных сценах»; chosen
 * variant 3 of the mockup): the glow around the video is the video's own edges carried out into the bars. Each row of a side
 * bar continues the colour of the video's outermost columns at that height (each column of a top or bottom bar — its rows):
 * close to the video almost the edge itself, half-way softer along the edge, at the screen's edge one calm colour, the
 * brightness falling to 28 % on the way. Built from a picture of 48 px on its long side, as often as the video changes
 * (every frame while playing): small changes are smoothed over a few frames, large ones pass at once, a cut snaps.
 *
 * Measured on the sample app (vivo, landscape, 320 px bars): next to the video the edge's own colour, mid-bar ~70 %, at the
 * screen's edge ~28 %; a cut settled within 1–2 frames.
 */
final class Tgx101EdgeGlow {
  static final int SAMPLE_LONG = 48;
  private static final int GRID_MAX = 128;
  private static final float FAR_LEVEL = 0.28f;
  // (user 2026-12-08 00:10 «в вертикали было бы не плохо затемнять полосы. слишком ярко»): upright, the bars above and below
  // are as large as the video — the glow there is dimmer, and darker still at the screen's edge
  private static final float UPRIGHT_LEVEL = 0.6f, UPRIGHT_FAR = 0.2f;
  private static final int FALL_STEPS = 64;
  private final float[] fall = new float[FALL_STEPS + 1];
  private float fallFor = -1f, fallFar = -1f;
  private static final float CUT_MEAN_DIFF = 26f;

  private Bitmap sample;
  private int[] samplePixels, rawPixels;
  private int sw, sh; // as on screen
  private int rotation; // how the picture read into sample is still turned from the screen (a raw decoder frame)

  // strips per side: [side][level][channel][i]; side 0 left, 1 right, 2 top, 3 bottom; level 0 near, 1 mid, 2 far
  private float[][][][] strips, history;
  private boolean hasHistory;
  private float[] tmp;

  // built on the glow's own thread into `back`, shown from `glow` (swapped on the main thread): drawing never meets writing
  private volatile Bitmap glow;
  private Bitmap back;
  private int[] glowPixels;
  private int gw, gh;
  private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
  private final RectF dst = new RectF();

  int cuts; // scene cuts seen (diagnostics)

  /** The picture to read the frame into, sized for the video's aspect ratio on screen; {@code rotation} — the frame read
   *  into it is the decoder's, still to be turned by that many degrees (0 for a picture already as on screen) */
  Bitmap sampleFor (float ratio, int rotation) {
    int bw = ratio >= 1f ? SAMPLE_LONG : Math.max(8, Math.round(SAMPLE_LONG * ratio));
    int bh = ratio >= 1f ? Math.max(8, Math.round(SAMPLE_LONG / ratio)) : SAMPLE_LONG;
    rotation = ((rotation % 360) + 360) % 360;
    boolean swap = rotation == 90 || rotation == 270;
    int rw = swap ? bh : bw, rh = swap ? bw : bh;
    this.rotation = rotation;
    if (sample == null || sample.isRecycled() || sample.getWidth() != rw || sample.getHeight() != rh) {
      try {
        sample = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888);
      } catch (Throwable t) {
        sample = null;
        return null;
      }
      sw = bw; sh = bh;
      samplePixels = new int[bw * bh];
      rawPixels = new int[bw * bh];
      int maxLen = Math.max(bw, bh);
      strips = new float[4][3][3][maxLen];
      history = new float[4][3][3][maxLen];
      tmp = new float[maxLen];
      hasHistory = false;
    }
    return sample;
  }

  void reset () {
    hasHistory = false;
  }

  boolean hasGlow () {
    return glow != null && !glow.isRecycled();
  }

  /** The frame just read into {@link #sampleFor}: the strips, then the field for a view of w×h with the video at l,t,r,b */
  boolean build (int w, int h, float l, float t, float r, float b) {
    if (sample == null || sample.isRecycled() || w <= 0 || h <= 0 || r - l < 2 || b - t < 2) return false;
    if (rotation == 0) {
      sample.getPixels(samplePixels, 0, sw, 0, 0, sw, sh);
    } else {
      int rw = sample.getWidth(), rh = sample.getHeight();
      sample.getPixels(rawPixels, 0, rw, 0, 0, rw, rh);
      // turned clockwise by `rotation` onto the screen's sw×sh
      for (int y = 0; y < sh; y++) {
        for (int x = 0; x < sw; x++) {
          int rx, ry;
          if (rotation == 90) { rx = y; ry = rh - 1 - x; }
          else if (rotation == 270) { rx = rw - 1 - y; ry = x; }
          else { rx = rw - 1 - x; ry = rh - 1 - y; }
          samplePixels[y * sw + x] = rawPixels[ry * rw + rx];
        }
      }
    }
    readStrips();
    boolean cut = !hasHistory || isCut();
    if (cut && hasHistory) cuts++;
    for (int side = 0; side < 4; side++) {
      int len = side < 2 ? sh : sw;
      for (int level = 0; level < 3; level++) {
        smoothTime(strips[side][level], history[side][level], len, cut);
      }
    }
    hasHistory = true;
    boolean upright = h > w;
    float level = upright ? UPRIGHT_LEVEL : 1f, far = upright ? UPRIGHT_FAR : FAR_LEVEL;
    if (fallFor != level || fallFar != far) {
      // bright by the video, down to the far level at the screen's edge on a soft cosine (a table: no pow per point)
      for (int i = 0; i <= FALL_STEPS; i++) {
        double d = i / (double) FALL_STEPS;
        fall[i] = level * (far + (1f - far) * (float) Math.pow(0.5 * (1.0 + Math.cos(Math.PI * d)), 0.78));
      }
      fallFor = level; fallFar = far;
    }
    return buildField(w, h, l, t, r, b);
  }

  /** Main thread: the field just built is the one shown now */
  void show () {
    Bitmap b = back;
    back = glow;
    glow = b;
  }

  void draw (Canvas c, int w, int h, int alpha) {
    if (!hasGlow()) return;
    dst.set(0, 0, w, h);
    paint.setAlpha(alpha);
    c.drawBitmap(glow, null, dst, paint);
  }

  // The outermost 3 columns (rows) of each edge, weighted to the edge, then softened along it at three widths

  private static final float[] DEPTH = {0.5f, 0.32f, 0.18f};

  private void readStrips () {
    for (int side = 0; side < 4; side++) {
      boolean vertical = side < 2; // left/right: along the height
      int len = vertical ? sh : sw;
      float[][] near = strips[side][0];
      for (int i = 0; i < len; i++) {
        float rr = 0, gg = 0, bb = 0;
        for (int d = 0; d < 3; d++) {
          int x, y;
          if (vertical) {
            y = i;
            x = side == 0 ? Math.min(d, sw - 1) : Math.max(0, sw - 1 - d);
          } else {
            x = i;
            y = side == 2 ? Math.min(d, sh - 1) : Math.max(0, sh - 1 - d);
          }
          int p = samplePixels[y * sw + x];
          float k = DEPTH[d];
          rr += ((p >> 16) & 0xff) * k;
          gg += ((p >> 8) & 0xff) * k;
          bb += (p & 0xff) * k;
        }
        near[0][i] = rr; near[1][i] = gg; near[2][i] = bb;
      }
      float[][] mid = strips[side][1], far = strips[side][2];
      for (int ch = 0; ch < 3; ch++) {
        System.arraycopy(near[ch], 0, mid[ch], 0, len);
        System.arraycopy(near[ch], 0, far[ch], 0, len);
        box(near[ch], len, Math.max(1, Math.round(len * 0.04f)), 1);
        box(mid[ch], len, Math.max(2, Math.round(len * 0.15f)), 2);
        box(far[ch], len, Math.max(4, Math.round(len * 0.35f)), 2);
      }
    }
  }

  /** A box blur along a strip, {@code passes} times (two come close to a Gaussian); the ends are held, not wrapped */
  private void box (float[] a, int len, int radius, int passes) {
    if (len < 2 || radius < 1) return;
    for (int pass = 0; pass < passes; pass++) {
      float sum = 0;
      int n = radius * 2 + 1;
      for (int k = -radius; k <= radius; k++) sum += a[clamp(k, len)];
      for (int i = 0; i < len; i++) {
        tmp[i] = sum / n;
        sum += a[clamp(i + radius + 1, len)] - a[clamp(i - radius, len)];
      }
      System.arraycopy(tmp, 0, a, 0, len);
    }
  }

  private static int clamp (int i, int len) {
    return i < 0 ? 0 : i >= len ? len - 1 : i;
  }

  /** The whole outline changed a lot at once: a new scene, the glow takes it without easing */
  private boolean isCut () {
    float total = 0;
    int count = 0;
    for (int side = 0; side < 4; side++) {
      int len = side < 2 ? sh : sw;
      float[][] now = strips[side][0], was = history[side][0];
      for (int i = 0; i < len; i++) {
        total += Math.max(Math.abs(now[0][i] - was[0][i]), Math.max(Math.abs(now[1][i] - was[1][i]), Math.abs(now[2][i] - was[2][i])));
        count++;
      }
    }
    return count > 0 && total / count >= CUT_MEAN_DIFF;
  }

  /** Small changes ease in over a few frames (no flicker), large ones go almost at once */
  private static void smoothTime (float[][] now, float[][] was, int len, boolean snap) {
    for (int i = 0; i < len; i++) {
      if (snap) {
        for (int ch = 0; ch < 3; ch++) was[ch][i] = now[ch][i];
        continue;
      }
      float diff = Math.max(Math.abs(now[0][i] - was[0][i]), Math.max(Math.abs(now[1][i] - was[1][i]), Math.abs(now[2][i] - was[2][i])));
      float k;
      if (diff >= 52f) {
        k = 0.96f;
      } else {
        float x = Math.max(0f, Math.min(1f, (diff - 8f) / 44f));
        k = 0.34f + 0.62f * x * x * (3f - 2f * x);
      }
      for (int ch = 0; ch < 3; ch++) {
        float v = was[ch][i] + (now[ch][i] - was[ch][i]) * k;
        was[ch][i] = v;
        now[ch][i] = v;
      }
    }
  }

  // The field: a small picture of the whole view at the sample's density, each point taking the colour of its edge

  private final float[] rgb = new float[3], rgb2 = new float[3];

  private boolean buildField (int w, int h, float l, float t, float r, float b) {
    float k = sw / (r - l); // grid points per view pixel
    int nw = Math.max(2, Math.min(GRID_MAX, (int) Math.ceil(w * k)));
    int nh = Math.max(2, Math.min(GRID_MAX, (int) Math.ceil(h * (sh / (b - t)))));
    if (back == null || back.isRecycled() || back.getWidth() != nw || back.getHeight() != nh) {
      try {
        back = Bitmap.createBitmap(nw, nh, Bitmap.Config.ARGB_8888);
      } catch (Throwable e) {
        back = null;
        return false;
      }
    }
    if (glowPixels == null || gw != nw || gh != nh) {
      gw = nw; gh = nh;
      glowPixels = new int[nw * nh];
    }
    float barL = l, barR = w - r, barT = t, barB = h - b;
    for (int gy = 0; gy < gh; gy++) {
      float py = (gy + 0.5f) * h / gh;
      for (int gx = 0; gx < gw; gx++) {
        float px = (gx + 0.5f) * w / gw;
        float dx = px < l ? (l - px) / Math.max(1f, barL) : px > r ? (px - r) / Math.max(1f, barR) : -1f;
        float dy = py < t ? (t - py) / Math.max(1f, barT) : py > b ? (py - b) / Math.max(1f, barB) : -1f;
        if (dx >= 0f && dy >= 0f) {
          // a corner (the video is smaller than the screen both ways): both edges, the farther one weighs more
          sideColour(px < l ? 0 : 1, (py - t) / (b - t), dx, rgb);
          sideColour(py < t ? 2 : 3, (px - l) / (r - l), dy, rgb2);
          float wx = dx / (dx + dy + 1e-4f);
          for (int ch = 0; ch < 3; ch++) rgb[ch] = rgb[ch] * wx + rgb2[ch] * (1f - wx);
        } else if (dx >= 0f) {
          sideColour(px < l ? 0 : 1, (py - t) / (b - t), dx, rgb);
        } else if (dy >= 0f) {
          sideColour(py < t ? 2 : 3, (px - l) / (r - l), dy, rgb);
        } else {
          // under the video: its nearest edge's own colour, so the scaled picture has no dark seam at the edge
          float toL = px - l, toR = r - px, toT = py - t, toB = b - py;
          float m = Math.min(Math.min(toL, toR), Math.min(toT, toB));
          if (m == toL) sideColour(0, (py - t) / (b - t), 0f, rgb);
          else if (m == toR) sideColour(1, (py - t) / (b - t), 0f, rgb);
          else if (m == toT) sideColour(2, (px - l) / (r - l), 0f, rgb);
          else sideColour(3, (px - l) / (r - l), 0f, rgb);
        }
        glowPixels[gy * gw + gx] = 0xff000000 | (c255(rgb[0]) << 16) | (c255(rgb[1]) << 8) | c255(rgb[2]);
      }
    }
    softenField();
    back.setPixels(glowPixels, 0, gw, 0, 0, gw, gh);
    return true;
  }

  private int[] soft;

  /** (Xiaomi 2026-12-08: a GPU blur of the whole screen on every video frame took 30–38 ms a frame — 6 frames a second.) The
   *  field is softened here instead, on its ~1.6k points, twice each way; the GPU only stretches it with filtering */
  private void softenField () {
    if (soft == null || soft.length != glowPixels.length) soft = new int[glowPixels.length];
    for (int pass = 0; pass < 2; pass++) {
      boxPass(glowPixels, soft, gw, gh, 1, 0);
      boxPass(soft, glowPixels, gw, gh, 0, 1);
    }
  }

  private static void boxPass (int[] src, int[] dst, int w, int h, int sx, int sy) {
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        int r = 0, g = 0, b = 0;
        for (int k = -1; k <= 1; k++) {
          int xx = Math.max(0, Math.min(w - 1, x + k * sx)), yy = Math.max(0, Math.min(h - 1, y + k * sy));
          int p = src[yy * w + xx];
          r += (p >> 16) & 0xff; g += (p >> 8) & 0xff; b += p & 0xff;
        }
        dst[y * w + x] = 0xff000000 | ((r / 3) << 16) | ((g / 3) << 8) | (b / 3);
      }
    }
  }

  /** The colour of a point {@code dist} (0 at the video, 1 at the screen's edge) out from {@code side}, at {@code along} on it */
  private void sideColour (int side, float along, float dist, float[] out) {
    int len = side < 2 ? sh : sw;
    float pos = Math.max(0f, Math.min(1f, along)) * (len - 1);
    int i0 = (int) pos, i1 = Math.min(len - 1, i0 + 1);
    float f = pos - i0;
    float d = Math.min(1f, dist);
    float[][] a, z;
    float mix;
    if (d < 0.5f) {
      a = history[side][0]; z = history[side][1]; mix = d / 0.5f;
    } else {
      a = history[side][1]; z = history[side][2]; mix = (d - 0.5f) / 0.5f;
    }
    float fd = d * FALL_STEPS;
    int fi = Math.min(FALL_STEPS - 1, (int) fd);
    float fall = this.fall[fi] + (this.fall[fi + 1] - this.fall[fi]) * (fd - fi);
    for (int ch = 0; ch < 3; ch++) {
      float va = a[ch][i0] + (a[ch][i1] - a[ch][i0]) * f;
      float vz = z[ch][i0] + (z[ch][i1] - z[ch][i0]) * f;
      out[ch] = (va + (vz - va) * mix) * fall;
    }
  }

  private static int c255 (float v) {
    int i = (int) (v + 0.5f);
    return i < 0 ? 0 : i > 255 ? 255 : i;
  }
}
