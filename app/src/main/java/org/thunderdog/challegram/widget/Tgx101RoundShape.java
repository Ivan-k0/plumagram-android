/*
 * This file is a part of PlumaGram (a Telegram X fork)
 * Copyright © 2026-2027 (PlumaGram)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.thunderdog.challegram.widget;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;

import androidx.annotation.Nullable;
import androidx.annotation.UiThread;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Tgx101Compat;
import org.thunderdog.challegram.tool.UI;

import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * TGx101 (user 2027-01-01 «из-за новых вариаций форм кружков сообщения с ними не поддерживаются»): how a round video is shown —
 * a heart, a hexagon, a soft square or a circle, changing as it plays, and the second camera in a small window. A plain
 * circle has none of this (see {@link #of}) and is drawn the old way.
 */
@UiThread
public final class Tgx101RoundShape {
  /** draws the whole frame of the video stretched into the square 0, 0, size, size */
  public interface FramePainter {
    void drawFrame (Canvas c);
  }

  private static final int EVENT_SHAPE = 1, EVENT_MAP = 2, EVENT_LAYOUT = 3, EVENT_PIP_MOVE = 4, EVENT_PIP_CORNER = 5;
  private static final int SHAPES = 4, HEART = 1, HEXAGON = 2, SQUIRCLE = 3;

  private static final long CHANGE_MS = 300, SWAP_MS = 460;
  private static final int DEFAULT_TIMESCALE = 30; // until the file tells its own
  private static final float PIP_RADIUS = .18f, PIP_OFFSET = .44f * .70710678f; // of the side; the corner's distance from the middle on each axis
  private static final float SEAM = 2f; // pixels kept off the other camera's picture, the codec mixes them at the edge

  // the outlines: distances from the middle in units of half the side, clockwise from the right

  private static final int N = 360, TOP = N * 3 / 4;
  private static final float[] COS = new float[N], SIN = new float[N];
  private static float[][] outlines;

  private static float[][] outlines () {
    if (outlines == null) {
      for (int i = 0; i < N; i++) {
        double a = 2 * Math.PI * i / N;
        COS[i] = (float) Math.cos(a);
        SIN[i] = (float) Math.sin(a);
      }
      float[][] out = new float[SHAPES][N];
      Arrays.fill(out[0], 1f);
      // the classic heart curve, filled out towards a circle and with its notch and tip rounded off
      final int steps = 6000;
      double[] xs = new double[steps], ys = new double[steps];
      for (int k = 0; k < steps; k++) {
        double t = 2 * Math.PI * k / steps, s = Math.sin(t);
        xs[k] = 16 * s * s * s;
        ys[k] = .8333 - (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)); // 2.33: to its centre of mass
      }
      double[] heart = rays(xs, ys);
      for (int i = 0; i < N; i++) heart[i] = .48 + .52 * heart[i];
      fit(blur(heart, .12), .96, out[HEART]);
      // a hexagon standing on its corner, the corners are arcs
      double[] hexagon = new double[N];
      final double corner = .3, apothem = Math.sqrt(3) / 2;
      for (int i = 0; i < N; i++) {
        double a = 2 * Math.PI * i / N + Math.PI / 2; // from a corner
        double rel = Math.abs(a - Math.PI / 3 * Math.round(a / (Math.PI / 3))); // from the nearest corner, 0…30°
        double edge = apothem / Math.cos(Math.PI / 6 - rel);
        // the corner's arc has its middle on the line to the corner; it meets the edges square
        double mid = 1 - corner / Math.cos(Math.PI / 6);
        double touch = Math.atan2(corner * .5, mid + corner * apothem);
        if (rel < touch) {
          double side = mid * Math.sin(rel);
          edge = mid * Math.cos(rel) + Math.sqrt(corner * corner - side * side);
        }
        hexagon[i] = edge;
      }
      fit(blur(hexagon, .04), 1, out[HEXAGON]);
      double[] squircle = new double[N];
      for (int i = 0; i < N; i++) {
        squircle[i] = Math.pow(Math.pow(Math.abs(COS[i]), 3.5) + Math.pow(Math.abs(SIN[i]), 3.5), -1 / 3.5);
      }
      fit(squircle, 1, out[SQUIRCLE]);
      outlines = out;
    }
    return outlines;
  }

  private static double[] rays (double[] xs, double[] ys) {
    double[] out = new double[N];
    double max = 0;
    for (int k = 0; k < xs.length; k++) {
      double a = Math.atan2(ys[k], xs[k]), r = Math.hypot(xs[k], ys[k]);
      int i = (int) Math.round(a / (2 * Math.PI) * N);
      i = (i % N + N) % N;
      out[i] = Math.max(out[i], r);
      max = Math.max(max, r);
    }
    for (int i = 0; i < N; i++) {
      if (out[i] == 0) { // no point fell on this ray (the curve is quick there): between its neighbours
        int a = i, b = i;
        do a = (a + N - 1) % N; while (out[a] == 0);
        do b = (b + 1) % N; while (out[b] == 0);
        out[i] = (out[a] + out[b]) / 2;
      }
    }
    for (int i = 0; i < N; i++) out[i] /= max;
    return out;
  }

  private static double[] blur (double[] v, double sigma) {
    double step = 2 * Math.PI / N;
    int reach = (int) Math.ceil(sigma / step * 3);
    double[] out = new double[N];
    for (int i = 0; i < N; i++) {
      double sum = 0, total = 0;
      for (int k = -reach; k <= reach; k++) {
        double x = k * step, w = Math.exp(-x * x / (2 * sigma * sigma));
        sum += v[((i + k) % N + N) % N] * w;
        total += w;
      }
      out[i] = sum / total;
    }
    return out;
  }

  private static void fit (double[] v, double size, float[] out) {
    double max = 0;
    for (double r : v) max = Math.max(max, r);
    for (int i = 0; i < N; i++) out[i] = (float) (v[i] / max * size);
  }

  // a value that changes over the video

  private static final class Track {
    private final float[] first;
    private final ArrayList<long[]> times = new ArrayList<>(); // start, duration
    private final ArrayList<float[][]> values = new ArrayList<>(); // from, to

    Track (float... first) {
      this.first = first;
    }

    void add (long time, long duration, float... to) {
      float[] from = at(time, new float[first.length]);
      times.add(new long[] {time, duration});
      values.add(new float[][] {from, to});
    }

    float[] last () {
      return values.isEmpty() ? first : values.get(values.size() - 1)[1];
    }

    private int index (long time) {
      int lo = 0, hi = times.size() - 1, k = -1;
      while (lo <= hi) {
        int mid = (lo + hi) >>> 1;
        if (times.get(mid)[0] <= time) { k = mid; lo = mid + 1; } else hi = mid - 1;
      }
      return k;
    }

    float[] at (long time, float[] out) {
      int k = index(time);
      if (k == -1) {
        System.arraycopy(first, 0, out, 0, first.length);
        return out;
      }
      long[] t = times.get(k);
      float[][] v = values.get(k);
      float f = t[1] <= 0 ? 1f : smooth((time - t[0]) / (float) t[1]);
      for (int i = 0; i < first.length; i++) out[i] = v[0][i] + (v[1][i] - v[0][i]) * f;
      return out;
    }

    /** where it goes now: 1 up, -1 down */
    int direction (long time) {
      int k = index(time);
      return k == -1 || values.get(k)[1][0] >= values.get(k)[0][0] ? 1 : -1;
    }

    /** 0 — changing right now, else how long until the next change, Long.MAX_VALUE — never again */
    long untilChange (long time) {
      int k = index(time);
      if (k >= 0 && time < times.get(k)[0] + times.get(k)[1]) return 0;
      return k + 1 < times.size() ? times.get(k + 1)[0] - time : Long.MAX_VALUE;
    }
  }

  private static float smooth (float t) {
    if (t <= 0f) return 0f;
    if (t >= 1f) return 1f;
    return t * t * (3f - 2f * t);
  }

  private final long[] events;
  private final int frameWidth, frameHeight;
  private final boolean thumbnailIsFrame;
  private Track shape, primary, secondary, hasSecondary, swapped, pip, pipPlace;
  private boolean two;

  private Tgx101RoundShape (TdApi.VideoNote note) {
    this.events = note.displayEvents;
    this.frameWidth = note.frameWidth > 0 ? note.frameWidth : Math.max(1, note.length);
    this.frameHeight = note.frameHeight > 0 ? note.frameHeight : Math.max(1, note.length);
    boolean packed = false;
    if (frameWidth != frameHeight && note.thumbnail != null && note.thumbnail.width > 0) {
      float have = note.thumbnail.height / (float) note.thumbnail.width, frame = frameHeight / (float) frameWidth;
      packed = Math.abs(have - frame) < Math.abs(have - 1f);
    }
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      org.thunderdog.challegram.Tgx101Diag.mark("round shape: frame " + frameWidth + "x" + frameHeight + ", length " + note.length + ", thumb " + (note.thumbnail != null ? note.thumbnail.width + "x" + note.thumbnail.height : "none") + ", events " + Arrays.toString(events));
    }
    build(DEFAULT_TIMESCALE);
    // a square frame with the picture in a part of it: the server makes the thumbnail of the whole of it
    this.thumbnailIsFrame = packed || (frameWidth == frameHeight && (two || !primary.times.isEmpty()));
  }

  /** what the message shows at its start, as shares of the thumbnail: left, top, right, bottom; null — all of it */
  public static @Nullable float[] thumbnailPart (@Nullable TdApi.VideoNote note) {
    Tgx101RoundShape shape = create(note);
    return shape != null && shape.thumbnailIsFrame ? shape.part() : null;
  }

  /** the same, of the video's frame */
  public static @Nullable float[] framePart (@Nullable TdApi.VideoNote note) {
    Tgx101RoundShape shape = create(note);
    return shape != null && (shape.needsCrop() || !shape.primary.times.isEmpty()) ? shape.part() : null;
  }

  private float[] part () {
    float[] rect = (swapped.at(0, one)[0] > .5f && hasSecondary.at(0, one)[0] > 0f ? secondary : primary).at(0, new float[4]);
    float side = Math.min(rect[2], rect[3]), x = rect[0] + (rect[2] - side) / 2f, y = rect[1] + (rect[3] - side) / 2f;
    return new float[] {x / frameWidth, y / frameHeight, (x + side) / frameWidth, (y + side) / frameHeight};
  }

  /** null — a plain circle */
  public static @Nullable Tgx101RoundShape of (@Nullable TdApi.VideoNote note) {
    Tgx101RoundShape shape = create(note);
    if (shape != null) shape.readTimescale(note.video);
    return shape;
  }

  private static @Nullable Tgx101RoundShape create (@Nullable TdApi.VideoNote note) {
    if (note == null || note.displayEvents == null || note.displayEvents.length == 0) return null;
    boolean special = note.frameWidth != note.frameHeight;
    long[] e = note.displayEvents;
    for (int i = 0; i + 4 <= e.length && !special; i += 4 + Math.max(0, (int) e[i + 3])) {
      special = e[i + 2] != EVENT_SHAPE || (i + 4 < e.length && e[i + 4] != 0);
    }
    if (!special) return null;
    return new Tgx101RoundShape(note);
  }

  private boolean timescaleAsked;

  /** the changes are timed in ticks of the video's own clock, only the file knows how long a tick is */
  public void readTimescale (@Nullable TdApi.File file) {
    if (timescaleAsked || !TD.isFileLoaded(file)) return;
    timescaleAsked = true;
    final String path = file.local.path;
    Background.instance().post(() -> {
      int timescale = videoTimescale(path);
      if (timescale > 0) {
        UI.post(() -> build(timescale));
      }
    });
  }

  private static int videoTimescale (String path) {
    try (RandomAccessFile f = new RandomAccessFile(path, "r")) {
      long[] moov = box(f, 0, f.length(), "moov");
      if (moov == null) return 0;
      long at = moov[0];
      long[] trak;
      while ((trak = box(f, at, moov[1], "trak")) != null) {
        at = trak[1];
        long[] mdia = box(f, trak[0], trak[1], "mdia");
        long[] hdlr = mdia != null ? box(f, mdia[0], mdia[1], "hdlr") : null;
        long[] mdhd = mdia != null ? box(f, mdia[0], mdia[1], "mdhd") : null;
        if (hdlr == null || mdhd == null) continue;
        f.seek(hdlr[0] + 8);
        if (f.readInt() != 0x76696465) continue; // «vide»
        f.seek(mdhd[0]);
        int version = f.readUnsignedByte();
        f.seek(mdhd[0] + 4 + (version == 1 ? 16 : 8));
        return f.readInt();
      }
    } catch (Throwable ignored) { }
    return 0;
  }

  /** the contents of the first such box: from, till */
  private static @Nullable long[] box (RandomAccessFile f, long from, long till, String name) throws java.io.IOException {
    byte[] type = new byte[4];
    while (from + 8 <= till) {
      f.seek(from);
      long size = f.readInt() & 0xffffffffL;
      f.readFully(type);
      int head = 8;
      if (size == 1) { size = f.readLong(); head = 16; }
      if (size == 0) size = till - from;
      if (size < head || size > till - from) return null;
      if (name.equals(new String(type, "US-ASCII"))) return new long[] {from + head, from + size};
      from += size;
    }
    return null;
  }

  private void build (int timescale) {
    shape = new Track(1, 0, 0, 0);
    float side = Math.min(frameWidth, frameHeight), x = (frameWidth - side) / 2f, y = (frameHeight - side) / 2f;
    primary = new Track(x, y, side, side);
    secondary = new Track(0, 0, 0, 0);
    hasSecondary = new Track(0);
    swapped = new Track(0);
    pip = new Track(0);
    pipPlace = new Track(.5f + PIP_OFFSET, .5f - PIP_OFFSET);
    two = false;

    ArrayList<Integer> order = new ArrayList<>();
    for (int i = 0; i + 4 <= events.length; ) {
      int n = (int) events[i + 3];
      if (n < 0 || i + 4 + n > events.length) break;
      order.add(i);
      i += 4 + n;
    }
    java.util.Collections.sort(order, (a, b) -> events[a] < events[b] ? -1 : events[a] > events[b] ? 1 : 0); // keeps the order of equal ones
    for (int i : order) {
      long time = Math.max(0, Math.min(events[i], Long.MAX_VALUE / 1000)) * 1000 / timescale;
      long duration = events[i + 1] != 0 ? 0 : CHANGE_MS;
      int n = (int) events[i + 3], v = i + 4;
      switch ((int) events[i + 2]) {
        case EVENT_SHAPE: {
          if (n < 1 || events[v] < 0 || events[v] >= SHAPES) break;
          float[] weights = new float[SHAPES];
          weights[(int) events[v]] = 1f;
          shape.add(time, duration, weights);
          break;
        }
        case EVENT_MAP: {
          float[] rect = n >= 4 ? rect(v) : null;
          if (rect == null) break;
          primary.add(time, duration, rect);
          float[] other = n >= 8 ? rect(v + 4) : null;
          if (other != null) {
            secondary.add(time, hasSecondary.last()[0] > 0 ? duration : 0, other);
            two = true;
          }
          hasSecondary.add(time, duration, other != null ? 1 : 0);
          break;
        }
        case EVENT_LAYOUT: {
          if (n < 2) break;
          swapped.add(time, duration > 0 ? SWAP_MS : 0, events[v] != 0 ? 1 : 0);
          pip.add(time, duration, events[v + 1] != 0 ? 1 : 0);
          break;
        }
        case EVENT_PIP_MOVE: {
          if (n < 2) break;
          // in pixels of the picture that fills the message
          float[] big = (swapped.last()[0] > .5f && hasSecondary.last()[0] > 0 ? secondary : primary).last();
          float bigSide = Math.min(big[2], big[3]);
          if (bigSide > 0) pipPlace.add(time, duration, events[v] / 10f / bigSide, events[v + 1] / 10f / bigSide);
          break;
        }
        case EVENT_PIP_CORNER: {
          if (n < 2) break;
          pipPlace.add(time, duration, events[v] != 0 ? .5f - PIP_OFFSET : .5f + PIP_OFFSET, events[v + 1] != 0 ? .5f + PIP_OFFSET : .5f - PIP_OFFSET);
          break;
        }
      }
    }
    tracks = new Track[] {shape, primary, secondary, hasSecondary, swapped, pip, pipPlace};
    varies = untilChange(0) != Long.MAX_VALUE;
    weightsTime = -1;
  }

  /** a camera's place in the frame, in its pixels, inside the frame */
  private @Nullable float[] rect (int v) {
    float l = Math.max(0, events[v] / 10f), t = Math.max(0, events[v + 1] / 10f);
    float r = Math.min(frameWidth, (events[v] + events[v + 2]) / 10f), b = Math.min(frameHeight, (events[v + 1] + events[v + 3]) / 10f);
    return r > l && b > t ? new float[] {l, t, r - l, b - t} : null;
  }

  private Track[] tracks;
  private boolean varies;

  /** it isn't the same from the start to the end */
  public boolean varies () {
    return varies;
  }

  /** the frame holds pictures of two cameras, as it is it can't be shown */
  public boolean needsCrop () {
    return two || frameWidth != frameHeight;
  }

  public boolean thumbnailIsFrame () {
    return thumbnailIsFrame;
  }

  /** the height of the whole frame if its width is 1 */
  public float frameAspect () {
    return frameHeight / (float) frameWidth;
  }

  /** 0 — changing right now, else how long until it does, Long.MAX_VALUE — not any more */
  public long untilChange (long time) {
    long min = Long.MAX_VALUE;
    for (Track t : tracks) min = Math.min(min, t.untilChange(time));
    return min;
  }

  public boolean differs (long a, long b) {
    if (a == b || !varies) return false;
    for (Track t : tracks) {
      if (t.index(a) != t.index(b) || t.untilChange(a) == 0 || t.untilChange(b) == 0) return true;
    }
    return false;
  }

  // drawing

  private final float[] weights = new float[SHAPES], windowWeights = new float[SHAPES];
  private long weightsTime = -1;
  private final float[] first = new float[4], second = new float[4], one = new float[1], place = new float[2];
  private final Path path = new Path();
  private static Paint clearPaint, rimPaint;

  private float[] weights (long time) {
    if (weightsTime != time) {
      shape.at(time, weights);
      weightsTime = time;
    }
    return weights;
  }

  private static float radius (float[] weights, int i) {
    float r = 0;
    for (int s = 0; s < SHAPES; s++) {
      if (weights[s] != 0f) r += weights[s] * outlines()[s][i];
    }
    return r;
  }

  private static void addOutline (Path out, float[] weights, float cx, float cy, float size) {
    outlines();
    for (int i = 0; i < N; i++) {
      float r = radius(weights, i) * size / 2f;
      float x = cx + COS[i] * r, y = cy + SIN[i] * r;
      if (i == 0) out.moveTo(x, y); else out.lineTo(x, y);
    }
    out.close();
  }

  /** the whole message's outline in the square of this size */
  public Path outline (long time, float x, float y, float size) {
    path.rewind();
    path.setFillType(Path.FillType.WINDING);
    addOutline(path, weights(time), x + size / 2f, y + size / 2f, size);
    return path;
  }

  private void clearAround (Canvas c, float[] weights, float cx, float cy, float size, float left, float top, float right, float bottom) {
    if (clearPaint == null) {
      clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
      clearPaint.setColor(0xff000000);
      clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
    }
    path.rewind();
    path.setFillType(Path.FillType.EVEN_ODD);
    path.addRect(left - 2, top - 2, right + 2, bottom + 2, Path.Direction.CW);
    addOutline(path, weights, cx, cy, size);
    c.drawPath(path, clearPaint);
  }

  /** everything outside of the outline goes; the canvas must be a layer of its own */
  public void cut (Canvas c, long time, float x, float y, float size) {
    clearAround(c, weights(time), x + size / 2f, y + size / 2f, size, x, y, x + size, y + size);
  }

  /** the picture(s) of this moment in the square 0, 0, size, size — not cut to the outline yet */
  public void drawPictures (Canvas c, long time, float size, FramePainter painter) {
    if (!needsCrop() && primary.times.isEmpty()) {
      painter.drawFrame(c);
      return;
    }
    primary.at(time, first);
    final float has = hasSecondary.at(time, one)[0];
    if (has <= 0f) {
      drawPicture(c, first, size / 2f, size / 2f, size, size, painter);
      return;
    }
    secondary.at(time, second);
    final float shown = pip.at(time, one)[0];
    float swap = swapped.at(time, one)[0];
    boolean back = swapped.direction(time) < 0;
    // the one behind stays whole until the other one, growing out of the window, covers it
    float[] big = back ? second : first, small = back ? first : second;
    float grown = back ? 1f - swap : swap;
    pipPlace.at(time, place);
    final float r = PIP_RADIUS * shown * has;
    // it never leaves the circle
    float dx = place[0] - .5f, dy = place[1] - .5f, away = (float) Math.hypot(dx, dy), most = .44f;
    if (away > most) { dx *= most / away; dy *= most / away; }
    final float px = (.5f + dx) * size, py = (.5f + dy) * size;

    if (grown >= 1f) {
      float[] t = big; big = small; small = t;
      grown = 0f;
    }
    drawPicture(c, big, size / 2f, size / 2f, size, size, painter);
    final float[] main = weights(time);
    for (int i = 0; i < SHAPES; i++) windowWeights[i] = main[i] * grown;
    windowWeights[0] += 1f - grown;
    drawWindow(c, small, px + (size / 2f - px) * grown, py + (size / 2f - py) * grown, r * 2f * size + (size - r * 2f * size) * grown, 1f - grown, size, painter);
    if (grown > .5f) { // the former big one comes back in the window
      float k = smooth((grown - .5f) * 2f);
      Arrays.fill(windowWeights, 0f);
      windowWeights[0] = 1f;
      drawWindow(c, big, px, py, r * 2f * size * k, 1f, size, painter);
    }
  }

  private void drawWindow (Canvas c, float[] rect, float cx, float cy, float windowSize, float rim, float size, FramePainter painter) {
    if (windowSize < 2f) return;
    float l = cx - windowSize / 2f, t = cy - windowSize / 2f;
    int save = Tgx101Compat.saveLayerAlpha(c, l - 1, t - 1, l + windowSize + 1, t + windowSize + 1, 255);
    drawPicture(c, rect, cx, cy, windowSize, size, painter);
    clearAround(c, windowWeights, cx, cy, windowSize, l, t, l + windowSize, t + windowSize);
    c.restoreToCount(save);
    if (rim > 0f) {
      if (rimPaint == null) {
        rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rimPaint.setStyle(Paint.Style.STROKE);
      }
      rimPaint.setStrokeWidth(Screen.dp(1f));
      rimPaint.setColor(((int) (90 * rim) << 24) | 0xffffff);
      c.drawCircle(cx, cy, Math.max(0, windowSize / 2f - Screen.dp(.5f)), rimPaint);
    }
  }

  /** the middle square of this part of the frame */
  private void drawPicture (Canvas c, float[] rect, float cx, float cy, float pictureSize, float size, FramePainter painter) {
    float side = Math.min(rect[2], rect[3]);
    float x = rect[0] + (rect[2] - side) / 2f, y = rect[1] + (rect[3] - side) / 2f;
    if (side < Math.max(frameWidth, frameHeight) && side > SEAM * 8) {
      x += SEAM; y += SEAM; side -= SEAM * 2;
    }
    float left = cx - pictureSize / 2f, top = cy - pictureSize / 2f, k = pictureSize / side;
    int save = c.save();
    c.clipRect(left, top, left + pictureSize, top + pictureSize);
    c.translate(left - x * k, top - y * k);
    c.scale(k * frameWidth / size, k * frameHeight / size);
    painter.drawFrame(c);
    c.restoreToCount(save);
  }

  /** the whole thing, cut out, on a canvas of someone else */
  public void draw (Canvas c, long time, float x, float y, float size, FramePainter painter) {
    int save = Tgx101Compat.saveLayerAlpha(c, x - 1, y - 1, x + size + 1, y + size + 1, 255);
    c.translate(x, y);
    drawPictures(c, time, size, painter);
    cut(c, time, 0, 0, size);
    c.restoreToCount(save);
  }

  // the progress along the edge: starts at the top, a place on it is an angle, as on the circle's ring

  private float ringRadius (float[] weights, int i, float size, float inset) {
    float r = radius(weights, i) * size / 2f;
    // the gap is measured across the edge, not along the ray
    float slope = (radius(weights, (i + 2) % N) - radius(weights, (i + N - 2) % N)) * size / 2f / (float) (8 * Math.PI / N) / Math.max(1f, r);
    return Math.max(0f, r - inset * (float) Math.sqrt(1f + slope * slope));
  }

  public void ring (Path out, long time, float size, float inset, float progress) {
    out.rewind();
    float[] w = weights(time);
    float steps = Math.max(0f, Math.min(1f, progress)) * N;
    int whole = (int) steps;
    for (int k = 0; k <= whole; k++) {
      int i = (TOP + k) % N;
      float r = ringRadius(w, i, size, inset), x = size / 2f + COS[i] * r, y = size / 2f + SIN[i] * r;
      if (k == 0) out.moveTo(x, y); else out.lineTo(x, y);
    }
    if (steps > whole) {
      ringPoint(ringEnd, time, size, inset, progress);
      out.lineTo(ringEnd[0], ringEnd[1]);
    }
  }

  private final float[] ringEnd = new float[2];

  public void ringPoint (float[] out, long time, float size, float inset, float progress) {
    float[] w = weights(time);
    float steps = Math.max(0f, Math.min(1f, progress)) * N;
    int whole = (int) steps, a = (TOP + whole) % N, b = (a + 1) % N;
    float f = steps - whole, ra = ringRadius(w, a, size, inset), rb = ringRadius(w, b, size, inset);
    out[0] = size / 2f + COS[a] * ra + (COS[b] * rb - COS[a] * ra) * f;
    out[1] = size / 2f + SIN[a] * ra + (SIN[b] * rb - SIN[a] * ra) * f;
  }
}
