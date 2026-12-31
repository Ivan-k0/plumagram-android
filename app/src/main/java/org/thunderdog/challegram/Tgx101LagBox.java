/*
 * This file is a part of PlumaGram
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

import android.os.Build;
import android.os.SystemClock;
import android.view.FrameMetrics;

import androidx.annotation.RequiresApi;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Diagnostics builds only: the black box of the lags (user 2026-12-31 «почему ты не видишь, из-за чего был пролаг? значит,
 * нужны логи для этого. и чёрный ящик»). What the app does is remembered all the time in a small ring in memory, nothing is
 * written; once a frame comes late, the half a second around it goes to the journal: every phase of each late frame, what was
 * done just before it (rows filled, pictures given to the screen and their size, updates from the server), which threads
 * were busy, the garbage collector, the processor's speed and whether the phone is hot. Numbers and class names only.
 */
public final class Tgx101LagBox {
  private Tgx101LagBox () { }

  public static final int ROW = 0, PICTURE = 1, UPDATE = 2, SWIPE = 3, SETTLE = 4, STILL = 5;
  private static final int KINDS = 6;

  private static final int SIZE = 512;
  private static final long[] at = new long[SIZE];
  private static final byte[] kind = new byte[SIZE];
  private static final int[] value = new int[SIZE];
  private static int next;

  /** any thread; two writes under a lock nobody holds for long */
  public static void event (int what, int number) {
    if (!BuildConfig.TGX101_DIAG) return;
    final long now = System.nanoTime();
    synchronized (at) {
      at[next] = now;
      kind[next] = (byte) what;
      value[next] = number;
      next = (next + 1) % SIZE;
    }
  }

  /** a picture given to a view for the first time: its texture goes to the graphics chip with the next frame */
  public static void picture (android.graphics.Bitmap bitmap) {
    if (!BuildConfig.TGX101_DIAG || bitmap == null || bitmap.isRecycled()) return;
    event(PICTURE, bitmap.getRowBytes() * bitmap.getHeight() / 1024);
  }

  /** the pages of folders (or any others) begin to move: from here the threads are counted */
  public static void swipe (int state) {
    if (!BuildConfig.TGX101_DIAG) return;
    event(state, 0);
    if (state == SWIPE && Tgx101Diag.writer() != null) Tgx101Diag.writer().post(() -> before = new Sample());
  }

  // Everything below runs on the diagnostics thread

  private static final long AFTER_MS = 450, REST_MS = 1500;
  private static final int MOST_FRAMES = 8;

  private static final class Frame {
    long start, total;
    String phases;
  }

  private static final List<Frame> late = new ArrayList<>();
  private static final long[] lastTotals = new long[8];
  private static int seen, lateCount, seenAtStart;
  private static boolean gathering;
  private static long restUntil;
  private static Sample before;

  @RequiresApi(24)
  static void onFrame (FrameMetrics m, int hz) {
    final long total = m.getMetric(FrameMetrics.TOTAL_DURATION);
    lastTotals[seen++ % lastTotals.length] = total;
    final long deadline = Build.VERSION.SDK_INT >= 31 ? m.getMetric(FrameMetrics.DEADLINE) : 0;
    // two steps of the screen and over the time it was given
    final boolean isLate = total >= Math.max(14_000_000L, hz > 0 ? 2_000_000_000L / hz : 20_000_000L) && total > deadline;
    if (!isLate) return;
    if (!gathering) {
      if (SystemClock.uptimeMillis() < restUntil) return;
      gathering = true;
      late.clear();
      lateCount = 0;
      seenAtStart = seen;
      if (before == null || SystemClock.uptimeMillis() - before.when > 2500) before = new Sample();
      Tgx101Diag.writer().postDelayed(() -> write(hz), AFTER_MS);
    }
    lateCount++;
    if (late.size() == MOST_FRAMES) return;
    Frame f = new Frame();
    f.total = total;
    f.start = Build.VERSION.SDK_INT >= 26 ? m.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP) : System.nanoTime() - total;
    StringBuilder b = new StringBuilder();
    phase(b, "wait", m, FrameMetrics.UNKNOWN_DELAY_DURATION);
    phase(b, "input", m, FrameMetrics.INPUT_HANDLING_DURATION);
    phase(b, "anim", m, FrameMetrics.ANIMATION_DURATION);
    phase(b, "layout", m, FrameMetrics.LAYOUT_MEASURE_DURATION);
    phase(b, "draw", m, FrameMetrics.DRAW_DURATION);
    phase(b, "sync", m, FrameMetrics.SYNC_DURATION);
    phase(b, "commands", m, FrameMetrics.COMMAND_ISSUE_DURATION);
    phase(b, "swap", m, FrameMetrics.SWAP_BUFFERS_DURATION);
    if (Build.VERSION.SDK_INT >= 31) {
      phase(b, "chip", m, FrameMetrics.GPU_DURATION);
      b.append(", given ").append(tenths(deadline));
    }
    f.phases = b.toString();
    late.add(f);
  }

  private static String tenths (long ns) {
    return ns / 1_000_000L + "." + ns / 100_000L % 10;
  }

  @RequiresApi(24)
  private static void phase (StringBuilder b, String name, FrameMetrics m, int id) {
    final long ns = m.getMetric(id);
    if (ns < 300_000L) return; // nothing to tell
    b.append(' ').append(name).append(' ').append(tenths(ns));
  }

  private static void write (int hz) {
    gathering = false;
    restUntil = SystemClock.uptimeMillis() + REST_MS;
    if (late.isEmpty()) return;
    try {
      final Sample after = new Sample();
      final long zero = late.get(0).start;
      StringBuilder b = new StringBuilder("LAG ").append(lateCount).append(" late of ").append(seen - seenAtStart + 1).append(" frames");
      if (hz > 0) b.append(" at ").append(hz).append(" Hz");
      b.append(", on ").append(Tgx101Diag.topScreen()).append(motion(zero));
      long previous = zero - 120_000_000L;
      for (Frame f : late) {
        b.append("\n    +").append((f.start - zero) / 1_000_000L).append(" ms: ").append(tenths(f.total)).append(" ms =").append(f.phases);
        between(b, Math.max(previous, f.start - 120_000_000L), f.start + f.total);
        previous = f.start + f.total;
      }
      b.append("\n    ").append(after.since(before));
      Tgx101Diag.mark(b.toString());
      before = after;
    } catch (Throwable t) { // the box must never be what takes the app down
      Tgx101Diag.mark("LAG can't be told: " + t.getClass().getSimpleName());
    }
  }

  /** what the pages were doing when it happened */
  private static String motion (long time) {
    long newest = 0;
    int what = -1;
    synchronized (at) {
      for (int i = 0; i < SIZE; i++) {
        if (kind[i] >= SWIPE && at[i] > newest && at[i] <= time + 20_000_000L) {
          newest = at[i];
          what = kind[i];
        }
      }
    }
    if (what == -1 || time - newest > 3_000_000_000L) return "";
    return (what == SWIPE ? ", the finger pulls the pages, " : what == SETTLE ? ", the pages slide, " : ", the pages stopped ") + (time - newest) / 1_000_000L + " ms" + (what == STILL ? " ago" : " in");
  }

  private static void between (StringBuilder b, long from, long to) {
    final int[] count = new int[KINDS], sum = new int[KINDS], most = new int[KINDS];
    synchronized (at) {
      for (int i = 0; i < SIZE; i++) {
        if (at[i] == 0 || at[i] < from || at[i] > to) continue;
        count[kind[i]]++;
        sum[kind[i]] += value[i];
        most[kind[i]] = Math.max(most[kind[i]], value[i]);
      }
    }
    if (count[ROW] + count[PICTURE] + count[UPDATE] == 0) return;
    b.append("; before it:");
    if (count[ROW] > 0) b.append(" rows ").append(count[ROW]);
    if (count[PICTURE] > 0) b.append(" pictures ").append(count[PICTURE]).append(" (").append(sum[PICTURE]).append(" KB, largest ").append(most[PICTURE]).append(')');
    if (count[UPDATE] > 0) b.append(" updates ").append(count[UPDATE]);
  }

  /** what the threads have spent by now, and the state of the phone */
  private static final class Sample {
    final long when = SystemClock.uptimeMillis();
    final Map<String, Long> threads = new HashMap<>();
    final long collections = stat("art.gc.gc-count"), blocking = stat("art.gc.blocking-gc-count"), blockingMs = stat("art.gc.blocking-gc-time");

    Sample () {
      File[] tasks = new File("/proc/self/task").listFiles();
      if (tasks == null) return;
      for (File task : tasks) {
        String s = line(new File(task, "stat"));
        if (s == null) continue;
        int open = s.indexOf('('), close = s.lastIndexOf(')');
        if (open < 0 || close < open) continue;
        String[] p = s.substring(close + 2).split(" ", 14);
        if (p.length < 13) continue;
        threads.put(s.substring(open + 1, close) + "#" + task.getName(), Long.parseLong(p[11]) + Long.parseLong(p[12]));
      }
    }

    String since (Sample start) {
      final long ms = Math.max(1, when - start.when);
      List<Map.Entry<String, Long>> top = new ArrayList<>();
      for (Map.Entry<String, Long> e : threads.entrySet()) {
        Long was = start.threads.get(e.getKey());
        long spent = e.getValue() - (was != null ? was : 0);
        if (spent > 0) top.add(new java.util.AbstractMap.SimpleEntry<>(e.getKey(), spent));
      }
      Collections.sort(top, (x, y) -> y.getValue().compareTo(x.getValue()));
      StringBuilder b = new StringBuilder("threads in ").append(ms).append(" ms:");
      for (int i = 0; i < Math.min(7, top.size()); i++) {
        String name = top.get(i).getKey();
        b.append(i == 0 ? " " : ", ").append(name.substring(0, name.lastIndexOf('#'))).append(' ').append(top.get(i).getValue() * 1000 / ms).append('%');
      }
      if (collections >= 0) {
        b.append("; collector ").append(collections - start.collections);
        if (blocking > start.blocking) b.append(", stopped us ").append(blockingMs - start.blockingMs).append(" ms");
      }
      b.append(speeds());
      if (Build.VERSION.SDK_INT >= 29) {
        android.os.PowerManager power = (android.os.PowerManager) org.thunderdog.challegram.unsorted.AppContext.get().getSystemService(android.content.Context.POWER_SERVICE);
        if (power != null) {
          b.append("; heat ").append(power.getCurrentThermalStatus());
          if (power.isPowerSaveMode()) b.append(", saves power");
        }
      }
      return b.toString();
    }
  }

  private static long stat (String name) {
    if (Build.VERSION.SDK_INT < 23) return -1;
    try {
      return Long.parseLong(android.os.Debug.getRuntimeStat(name));
    } catch (Throwable t) {
      return -1;
    }
  }

  private static String line (File file) {
    try (BufferedReader reader = new BufferedReader(new FileReader(file), 512)) {
      return reader.readLine();
    } catch (Throwable t) {
      return null; // closed to us, or the thread has just ended
    }
  }

  /** each group of cores: its speed now of the highest it has, MHz */
  private static String speeds () {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < 16; i++) {
      File policy = new File("/sys/devices/system/cpu/cpufreq/policy" + i);
      String now = line(new File(policy, "scaling_cur_freq"));
      if (now == null) continue;
      String max = line(new File(policy, "cpuinfo_max_freq"));
      try {
        b.append(b.length() == 0 ? "; cores MHz " : ", ").append(Long.parseLong(now.trim()) / 1000);
        if (max != null) b.append('/').append(Long.parseLong(max.trim()) / 1000);
      } catch (NumberFormatException ignored) { }
    }
    return b.toString();
  }
}
