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
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.voip.Tgx101CallLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * TGx101: call screen background (user 2026-12-23, mockup «Фон-звонка-наше-перо», variant 3). A quiet ground in the shades
 * of the person's name colour — dark, or a muted pastel in the light theme — with thin feathers slowly coming down.
 * The other person's voice sends waves out from the photo: they light the feathers and sway them. While calling the
 * colour is held back and spreads from the photo once the call is answered; on a weak connection it fades.
 * Without the feathers (Look → Call) the ground is still.
 */
public class Tgx101CallBackground extends View {
  public static final int STATE_CALLING = 0, STATE_TALK = 1, STATE_WEAK = 2, STATE_ENDED = 3;
  private static final long FRAME_MS = 33;
  private static final float REVEAL_S = .9f;

  private final Scene scene = new Scene();
  private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final boolean feathers = Settings.instance().getCallPattern() != Settings.CALL_PATTERN_NONE;
  private final boolean still = Settings.instance().needReduceMotion();
  private @Nullable View photoView, quietFrom, quietTo;
  private int bottomQuiet;
  private boolean covered, stateSet;
  private int state = STATE_CALLING;
  private long lastFrame;
  private float reveal = -1f; // 0 … 1 while the colour spreads
  private final Path revealPath = new Path();
  private final Runnable tick = this::invalidate;

  public Tgx101CallBackground (Context context) {
    super(context);
    ringPaint.setStyle(Paint.Style.STROKE);
    ringPaint.setStrokeWidth(Screen.dp(4f));
    scene.time = 20f;
  }

  public void setPhotoView (@Nullable View photoView) {
    this.photoView = photoView;
    invalidate();
  }

  /** between these the text is written: the feathers are fainter there */
  public void setTextViews (View first, View last) {
    quietFrom = first;
    quietTo = last;
  }

  /** the height at the bottom taken by the buttons */
  public void setBottomQuiet (int height) {
    if (bottomQuiet != height) {
      bottomQuiet = height;
      invalidate();
    }
  }

  public void setColors (int nameColor, boolean light) {
    scene.setColors(nameColor, light);
    ringPaint.setColor(light ? 0x59ffffff : 0x10ffffff);
    invalidate();
  }

  /** the other person's video lies over it: nothing to draw */
  public void setCovered (boolean covered) {
    if (this.covered != covered) {
      this.covered = covered;
      if (!covered) {
        lastFrame = 0;
        invalidate();
      }
    }
  }

  private static float saturation (int state) {
    return state == STATE_TALK ? 1f : state == STATE_CALLING ? .45f : .18f;
  }

  public void setState (int state) {
    if (stateSet && this.state == state) return;
    boolean answered = stateSet && this.state == STATE_CALLING && state == STATE_TALK;
    this.state = state;
    if (!stateSet || still) {
      scene.strength = saturation(state);
    } else if (answered && Build.VERSION.SDK_INT >= 18) { // clipping by a path is hardware-drawn from 18
      reveal = 0f;
    }
    stateSet = true;
    invalidate();
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    removeCallbacks(tick);
    lastFrame = 0;
  }

  @Override
  protected void onWindowVisibilityChanged (int visibility) {
    super.onWindowVisibilityChanged(visibility);
    lastFrame = 0;
    if (visibility == View.VISIBLE) invalidate();
  }

  @Override
  protected void onDraw (Canvas c) {
    if (covered) return;
    final int width = getWidth(), height = getHeight();
    if (width <= 0 || height <= 0) return;
    float cx = width / 2f, cy = height * .35f, radius = 0;
    if (photoView != null && photoView.getWidth() > 0) {
      radius = Math.min(photoView.getWidth(), photoView.getHeight()) / 2f;
      cx = photoView.getLeft() + photoView.getTranslationX() + photoView.getWidth() / 2f;
      cy = photoView.getTop() + photoView.getTranslationY() + photoView.getHeight() / 2f; // the photo moves down under a two-line name
    }
    float unit = Math.min(width / 300f, Screen.dp(1.6f));
    scene.setSize(width / unit, height / unit, cx / unit, cy / unit, radius > 0 ? radius / unit : 60f);
    scene.photo = radius > 0;
    scene.quietTop = quietFrom != null ? (quietFrom.getTop() + quietFrom.getTranslationY()) / unit : 0;
    scene.quietBottom = quietTo != null ? (quietTo.getBottom() + quietTo.getTranslationY()) / unit : 0;
    scene.bottom = (height - bottomQuiet) / unit;

    long now = SystemClock.elapsedRealtime();
    float dt = lastFrame == 0 ? 0f : Math.min(.1f, (now - lastFrame) / 1000f);
    lastFrame = now;
    boolean again = false;
    if (!still) {
      if (feathers) {
        scene.time += dt;
        scene.waves(dt, state == STATE_CALLING, state == STATE_TALK || state == STATE_WEAK ? Tgx101CallLevel.get() : 0f);
        again = state != STATE_ENDED || scene.hasWaves();
      }
      if (reveal >= 0f) {
        reveal += dt / REVEAL_S;
        if (reveal >= 1f) {
          reveal = -1f;
          scene.strength = saturation(state);
        }
        again = true;
      } else {
        float d = saturation(state) - scene.strength;
        if (Math.abs(d) > .01f) {
          scene.strength += d * Math.min(1f, dt * 3f);
          again = true;
        } else {
          scene.strength = saturation(state);
        }
      }
    }

    c.save();
    c.scale(unit, unit);
    scene.draw(c, feathers);
    if (reveal >= 0f) {
      float before = scene.strength, left = 1f - reveal;
      float far = (float) Math.hypot(scene.w, scene.h);
      revealPath.reset();
      revealPath.addCircle(scene.cx, scene.cy, scene.radius + far * (1f - left * left), Path.Direction.CW);
      c.clipPath(revealPath);
      scene.strength = saturation(state);
      scene.draw(c, feathers);
      scene.strength = before;
    }
    c.restore();

    if (radius > 0 && photoView.getAlpha() > 0f) {
      c.drawCircle(cx, cy, radius + ringPaint.getStrokeWidth() / 2f, ringPaint);
    }
    if (again && getWindowVisibility() == View.VISIBLE) {
      removeCallbacks(tick);
      postDelayed(tick, Math.max(1, FRAME_MS - (SystemClock.elapsedRealtime() - now)));
    }
  }

  // Colours

  /** instead of the name's colour: the same calm blue-grey for everyone */
  static final int CALM = 0xff5f6f80;

  /** hue 0 … 360, the others 0 … 100 */
  static int hsl (float h, float s, float l) {
    return ColorUtils.HSLToColor(new float[] {(h % 360f + 360f) % 360f, Math.min(1f, Math.max(0f, s / 100f)), Math.min(1f, Math.max(0f, l / 100f))});
  }

  static float hue (int color) {
    float[] f = new float[3];
    ColorUtils.colorToHSL(color, f);
    return f[0];
  }

  /** the writing on the light ground */
  static int ink (int nameColor) {
    return hsl(hue(nameColor), 28, 15);
  }

  static int inkFaint (int nameColor) {
    return hsl(hue(nameColor), 18, 24);
  }

  static int alpha (int color, float alpha) {
    return ColorUtils.setAlphaComponent(color, Math.round(255 * alpha));
  }

  // Feathers: three kinds, drawn once

  private static final int KINDS = 3;
  private static final float[][] CUTS = {{.17f, .5f}, {.36f, .74f}, {.28f}};
  private static final float[] WIDTHS = {.115f, .1f, .13f};
  private static final float BOX_LEFT = -.6f, BOX_TOP = -.24f, BOX_WIDTH = 1.24f, BOX_HEIGHT = .48f;
  private static final Bitmap[] feather = new Bitmap[KINDS];
  private static int featherSize;

  private static float curve (float x) {
    return .34f * x * x - .05f;
  }

  private static void edge (Path path, int kind, float t, int side, boolean first) {
    float x = -.27f + t * .72f;
    float w = WIDTHS[kind] * (side < 0 ? 1f : .72f) * (float) Math.pow(Math.max(0, Math.sin(Math.PI * Math.pow(t, .72))), .62);
    for (int m = 0; m < CUTS[kind].length; m++) {
      if ((m % 2 == 1 ? 1 : -1) == side || kind == 2) {
        float d = (t - CUTS[kind][m]) / .05f;
        if (d > 0 && d < 1) w *= .25f + .75f * d;
      }
    }
    float px = x + w * 1.15f * (1f - t * .75f), py = curve(x) + side * w;
    if (first) path.moveTo(px, py); else path.lineTo(px, py);
  }

  private static Bitmap feather (int kind) {
    int size = Screen.dp(64f);
    if (featherSize != size) {
      featherSize = size;
      for (int i = 0; i < KINDS; i++) feather[i] = null;
    }
    if (feather[kind] != null) return feather[kind];
    Bitmap b = Bitmap.createBitmap((int) Math.ceil(size * BOX_WIDTH), (int) Math.ceil(size * BOX_HEIGHT), Bitmap.Config.ALPHA_8);
    Canvas c = new Canvas(b);
    c.scale(size, size);
    c.translate(-BOX_LEFT, -BOX_TOP);
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setColor(0x8cffffff);
    Path path = new Path();
    final int steps = 60;
    for (int n = 0; n <= steps; n++) edge(path, kind, n / (float) steps, -1, n == 0);
    for (int n = steps; n >= 0; n--) edge(path, kind, n / (float) steps, 1, false);
    path.close();
    c.drawPath(path, p);
    path.reset();
    for (int n = 0; n <= 20; n++) {
      float x = -.55f + n / 20f * .94f;
      if (n == 0) path.moveTo(x, curve(x)); else path.lineTo(x, curve(x));
    }
    p.setColor(0xffffffff);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeWidth(1.2f / 40f);
    c.drawPath(path, p);
    return feather[kind] = org.thunderdog.challegram.U.tgx101Seal(b);
  }

  /** The picture itself, in units of 1/300 of the screen's width; «Look» draws it too */
  static final class Scene {
    float w, h, cx, cy, radius, quietTop, quietBottom, bottom, strength = 1f, time;
    private float hue, sat;
    private boolean light;
    boolean photo = true;
    private final Paint ground = new Paint(), glow = new Paint(), ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private float groundKey = -1f;

    /** 0 before a, 1 past b, eased between */
    private static float smooth (float a, float b, float v) {
      float t = Math.max(0f, Math.min(1f, (v - a) / (b - a)));
      return t * t * (3f - 2f * t);
    }

    private static final class Dot {
      float x, y, size, angle, f;
      int kind;
    }

    private static final class Wave {
      float age, life, length, strength;
      float r, s; // now
    }

    private final List<Dot> dots = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private float sinceWave = 10f, loudest;

    Scene () {
      ground.setDither(true);
      glow.setDither(true);
    }

    void setColors (int nameColor, boolean light) {
      float[] f = new float[3];
      ColorUtils.colorToHSL(nameColor, f);
      hue = f[0];
      sat = Math.min(72f, f[1] * 100f);
      this.light = light;
      groundKey = -1f;
    }

    void setSize (float w, float h, float cx, float cy, float radius) {
      if (this.w != w || this.h != h) {
        this.w = w;
        this.h = h;
        scatter();
        groundKey = -1f;
      }
      if (this.cx != cx || this.cy != cy) {
        this.cx = cx;
        this.cy = cy;
        groundKey = -1f;
      }
      this.radius = radius;
    }

    /** no rows: every next one is as far as it can be from the rest */
    private void scatter () {
      dots.clear();
      Random random = new Random(11);
      float high = h + 80f;
      int count = Math.min(170, Math.round(76 * w * h / (300f * 650f)));
      for (int n = 0; n < count; n++) {
        Dot best = new Dot();
        float far = -1f;
        for (int m = 0; m < 24; m++) {
          float x = random.nextFloat() * (w + 30f) - 15f, y = random.nextFloat() * high, near = Float.MAX_VALUE;
          for (Dot o : dots) {
            float dy = Math.abs(o.y - y);
            dy = Math.min(dy, high - dy);
            near = Math.min(near, (o.x - x) * (o.x - x) + dy * dy);
          }
          if (near > far) {
            far = near;
            best.x = x;
            best.y = y;
          }
        }
        best.size = 30f + random.nextFloat() * 16f;
        best.angle = random.nextFloat() * 360f;
        best.kind = random.nextInt(KINDS);
        best.f = random.nextFloat();
        dots.add(best);
      }
    }

    boolean hasWaves () {
      return !waves.isEmpty();
    }

    void addWave (float age, float life, float length, float strength) {
      Wave q = new Wave();
      q.age = age;
      q.life = life;
      q.length = length;
      q.strength = strength;
      waves.add(q);
      place(q);
    }

    private void place (Wave q) {
      float a = q.age / q.life;
      q.r = radius + q.length * (1f - (float) Math.pow(1f - a, 1.6));
      q.s = q.strength * (float) Math.sin(Math.PI * Math.min(1f, a * 1.02f + .06f)) * (1f - a * .4f);
    }

    void waves (float dt, boolean calling, float level) {
      for (int i = waves.size() - 1; i >= 0; i--) {
        Wave q = waves.get(i);
        q.age += dt;
        if (q.age >= q.life) waves.remove(i); else place(q);
      }
      sinceWave += dt;
      loudest = Math.max(loudest, level);
      if (calling) {
        if (sinceWave >= 1.9f) {
          sinceWave = 0f;
          addWave(0f, 3.4f, 190f, .6f);
        }
      } else if (sinceWave >= .62f) {
        if (loudest > .06f) {
          sinceWave = 0f;
          addWave(0f, 2.7f, 230f, .35f + .65f * loudest);
        }
        loudest = 0f;
      }
    }

    void draw (Canvas c, boolean feathers) {
      final float s = sat * strength;
      if (groundKey != strength) {
        groundKey = strength;
        int top, end, mid;
        if (light) {
          top = hsl(hue, s * .42f + 8, 86);
          end = hsl(hue + 12, s * .36f + 8, 78);
          mid = alpha(hsl(hue, s * .55f, 77), .8f);
        } else {
          top = hsl(hue, s * .5f + 6, 11);
          end = hsl(hue + 12, s * .5f + 6, 6);
          mid = alpha(hsl(hue, s * .85f, 30), .8f);
        }
        ground.setShader(new LinearGradient(0, 0, 0, h, top, end, Shader.TileMode.CLAMP));
        glow.setShader(new RadialGradient(cx, cy, 360f, mid, alpha(mid, 0f), Shader.TileMode.CLAMP));
      }
      c.drawRect(0, 0, w, h, ground);
      c.drawRect(0, 0, w, h, glow);
      if (!feathers) return;
      final float high = h + 80f, base = light ? .3f : .32f, more = light ? .67f : .89f;
      final int size = Screen.dp(64f);
      for (int n = 0; n < dots.size(); n++) {
        Dot p = dots.get(n);
        float y = (p.y + time * 4f) % high - 40f, dx = p.x - cx, dy = y - cy;
        float distance = Math.max(1f, (float) Math.hypot(dx, dy));
        if (photo && distance < radius - 32f) continue; // behind the photo
        float lit = 0f, push = 0f;
        for (int i = 0; i < waves.size(); i++) {
          Wave q = waves.get(i);
          float d = (distance - q.r) / 24f;
          if (d > 3f || d < -3f) continue;
          float e = (float) Math.exp(-d * d) * q.s;
          lit += e;
          push += e * 8f;
        }
        lit = Math.min(1f, lit);
        // (user 2026-12-23 «перья пропадают резко снизу»): fainter near the buttons and the writing, by degrees
        float show = 1f - .75f * smooth(bottom - 100f, bottom + 10f, y);
        float corner = (1f - smooth(quietTop - 20f, quietTop + 15f, y)) * Math.max(1f - smooth(40f, 90f, p.x), smooth(w - 90f, w - 40f, p.x));
        show = Math.min(show, 1f - .75f * corner);
        if (quietBottom > quietTop) {
          float over = smooth(quietTop - 35f, quietTop, y) * (1f - smooth(quietBottom, quietBottom + 35f, y));
          float side = smooth(20f, 60f, p.x) * (1f - smooth(w - 60f, w - 20f, p.x));
          show = Math.min(show, 1f - .7f * over * side);
        }
        float a = Math.min(1f, (base + more * lit) * show);
        float sway = (float) Math.sin(time * (.45f + p.f * .4f) + n * 2f);
        ink.setColor(alpha(hsl(hue, s * (light ? 1f : .9f), light ? 42f - 6f * lit : 62f + 14f * lit), a));
        c.save();
        c.translate(p.x + dx / distance * push + sway * 5f, y + dy / distance * push);
        c.rotate(p.angle + (float) Math.toDegrees(sway * .16f + lit * .5f * (n % 2 == 1 ? 1 : -1)));
        float k = p.size / size;
        c.scale(k, p.f > .5f ? -k : k);
        c.drawBitmap(feather(p.kind), BOX_LEFT * size, BOX_TOP * size, ink);
        c.restore();
      }
    }
  }
}
