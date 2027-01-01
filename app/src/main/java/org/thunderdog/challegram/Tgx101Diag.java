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
import android.app.ActivityManager;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.ComponentCallbacks2;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.provider.MediaStore;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * TGx101: diagnostics log for the developer's test builds. Only in builds made with -Ptgx101Diag=true,
 * public builds skip everything here. Writes PlumaGram-diagnostics.txt to Download: startup, crashes,
 * previous process exit reason, activity lifecycle, screen on/off/unlock, memory trims, UI stalls
 * (with the main thread stack) and every event other classes report through {@link #mark}.
 * Writing happens on a background thread in batches; the file is rotated at {@link #MAX_SIZE}
 * (previous part kept as PlumaGram-diagnostics-old.txt). No message texts, names or numbers: IDs and types only.
 */
public final class Tgx101Diag {
  private Tgx101Diag () { }

  // the test build (-Ptgx101Test, «PlumaGram Т») installs next to the main app — its own log file
  private static final String FILE_PREFIX = "com.plumagram.app".equals(BuildConfig.APPLICATION_ID) ? "PlumaGram" : "PlumaGram-T";
  private static final String FILE_NAME = FILE_PREFIX + "-diagnostics.txt";
  private static final String OLD_FILE_NAME = FILE_PREFIX + "-diagnostics-old.txt";
  // (user 2026-11-03 «пусть размер логов для меня растёт вплоть до 200 МБ»): the developer's own builds keep two parts of
  // 100 MB; the «Т» builds people install keep 8 MB (their phones' memory, user 2026-10-31)
  // (user 2026-12-14 «увеличивай, мой телефон с диагностической версией можешь не жалеть»): the patches went out for
  // journal lines — two parts of 300 MB on the developer's phone
  // (user 2027-01-01, 181 MB of it in Downloads, «да, правки сделай»): two parts of 50 MB
  private static final long MAX_SIZE = (BuildConfig.TGX101_TEST ? 8L : 50L) * 1024 * 1024;
  private static final long STALL_MS = 100, STALL_STACK_MS = 80;

  private static File file;
  private static Uri uri; // Android 10+: the file in Download, visible to any file manager
  private static ContentResolver resolver;
  private static long size;

  private static final StringBuilder pending = new StringBuilder();
  private static Handler writer;

  public static void start (Context context) {
    if (!BuildConfig.TGX101_DIAG || file != null || uri != null) {
      return;
    }
    if (Build.VERSION.SDK_INT >= 29) {
      resolver = context.getContentResolver();
    }
    if (BuildConfig.TGX101_TEST) {
      dropOldJournals(context);
    }
    if (Build.VERSION.SDK_INT >= 29) {
      uri = pickDownloadsUri(resolver, FILE_NAME);
    }
    if (uri == null) {
      file = pickFile(context);
    }
    size = currentSize();
    HandlerThread thread = new HandlerThread("TGx101Diag");
    thread.start();
    writer = new Handler(thread.getLooper());
    mark("\n===== Launch " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()) + " =====\n" +
      "App: " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")\n" +
      "Device: " + Build.MANUFACTURER + " " + Build.MODEL + " (" + Build.DEVICE + ", " + Build.PRODUCT + ")\n" +
      "Android: " + Build.VERSION.RELEASE + ", API " + Build.VERSION.SDK_INT + "\n" +
      "ABI: " + Arrays.toString(abis()) + "\n" +
      "Fingerprint: " + Build.FINGERPRINT + "\n" +
      "Power: " + power(context));
    logExitReasons(context);
    logGoogleServices(context);
    final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler((thread1, error) -> {
      StringWriter trace = new StringWriter();
      error.printStackTrace(new PrintWriter(trace));
      synchronized (pending) {
        pending.append(time()).append("  CRASH in thread ").append(thread1.getName()).append(":\n").append(trace).append('\n');
      }
      flush(); // synchronously: the process dies right after
      if (previous != null) {
        previous.uncaughtException(thread1, error);
      }
    });
    // A native crash can't be caught here: the log of the previous launch shows it
    writer.post(Tgx101Diag::dumpSystemLog);
  }

  /** How strong the phone is: the journal of a slow old phone starts with it (group 2026-11-03: 2 cores, 1 GB, Android 4.2) */
  private static String power (Context context) {
    StringBuilder b = new StringBuilder();
    try {
      b.append(Runtime.getRuntime().availableProcessors()).append(" cores");
      String freq = cpuMaxFreq();
      if (freq != null) b.append(", up to ").append(freq).append(" MHz");
      ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
      if (am != null) {
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(info);
        b.append(", RAM ").append(info.totalMem / (1024 * 1024)).append(" MB (free ").append(info.availMem / (1024 * 1024)).append(")");
        b.append(", heap limit ").append(am.getMemoryClass()).append("/").append(am.getLargeMemoryClass()).append(" MB");
        if (Build.VERSION.SDK_INT >= 19) b.append(", low RAM ").append(am.isLowRamDevice());
      }
      android.util.DisplayMetrics m = context.getResources().getDisplayMetrics();
      b.append(", screen ").append(m.widthPixels).append("x").append(m.heightPixels).append(" density ").append(m.density);
      b.append(", chip ").append(Build.HARDWARE).append("/").append(Build.BOARD);
      File data = context.getFilesDir();
      if (data != null) b.append(", storage free ").append(data.getUsableSpace() / (1024 * 1024)).append(" of ").append(data.getTotalSpace() / (1024 * 1024)).append(" MB");
      b.append(", animations ×").append(android.provider.Settings.System.getFloat(context.getContentResolver(), "animator_duration_scale", 1f));
    } catch (Throwable t) {
      b.append(" (failed: ").append(t).append(")");
    }
    return b.toString();
  }

  private static String cpuMaxFreq () {
    try (BufferedReader reader = new BufferedReader(new java.io.FileReader("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq"))) {
      String line = reader.readLine();
      return line != null ? String.valueOf(Long.parseLong(line.trim()) / 1000) : null;
    } catch (Throwable t) {
      return null;
    }
  }

  static Handler writer () {
    return writer;
  }

  static String topScreen () {
    return topScreen;
  }

  private static String heap () {
    Runtime r = Runtime.getRuntime();
    long mb = 1024 * 1024;
    return "heap " + (r.totalMemory() - r.freeMemory()) / mb + "/" + r.maxMemory() / mb + " MB, native " + android.os.Debug.getNativeHeapAllocatedSize() / mb + " MB";
  }

  /**
   * «Т» only: frames around each touch. Frame metrics exist from Android 7, so on an old phone JANK writes nothing;
   * this is what shows there how a tap, a scroll or an opening screen went.
   */
  public static void watchTouch (boolean fingerDown, String screen) {
    if (!BuildConfig.TGX101_TEST || !BuildConfig.TGX101_DIAG || writer == null) return;
    new MainFrames((fingerDown ? "finger on " : "after the finger on ") + screen, fingerDown ? 4000 : 2000).start();
  }

  /**
   * «Т» only: garbage collector pauses and skipped frames, which only the system log tells on Android 4 — on a phone of
   * 4PDA these pauses were the main cause of the stutter. Only these tags are read: nothing about chats is in them.
   */
  private static final class PauseLog {
    private static final long PERIOD_MS = 60_000;
    private static String lastTime = "";
    private static boolean enabled;
    private static final Runnable tick = () -> { dump(); if (enabled) writer.postDelayed(PauseLog.tick, PERIOD_MS); };

    static void setEnabled (boolean enable) {
      if (!BuildConfig.TGX101_TEST || writer == null || enabled == enable) return;
      enabled = enable;
      writer.removeCallbacks(tick);
      if (enable) writer.postDelayed(tick, PERIOD_MS);
      else writer.post(PauseLog::dump);
    }

    private static void dump () {
      try {
        Process process = Runtime.getRuntime().exec(new String[] {"logcat", "-d", "-v", "time", "-t", "500", "-s", "dalvikvm:D", "art:I", "Choreographer:I"});
        StringBuilder b = new StringBuilder();
        String newest = lastTime;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
          String line;
          while ((line = reader.readLine()) != null) {
            if (line.length() < 18 || !(line.contains("GC_") || line.contains(" GC ") || line.contains("Grow heap") || line.contains("Skipped "))) continue;
            String at = line.substring(0, 18);
            if (at.compareTo(lastTime) <= 0) continue;
            newest = at;
            b.append("  ").append(line).append('\n');
          }
        }
        lastTime = newest;
        if (b.length() > 0) mark("pauses from the system log, " + heap() + ":\n" + b.toString().replaceAll("\\n$", ""));
      } catch (Throwable t) {
        mark("pauses: system log unavailable " + t);
      }
    }
  }

  /**
   * «Т» only: what the processor was busy with, every 10 s with the app on the screen. A frame that takes long may be ours,
   * TDLib's, another app's, or the phone waiting for its flash. Thread names and shares only.
   */
  private static final class LoadWatch {
    private static final long PERIOD_MS = 10_000;
    private static boolean enabled;
    private static long[] lastPhone;
    private static java.util.Map<String, Long> lastThreads;
    private static final Runnable tick = () -> { sample(); if (enabled) writer.postDelayed(LoadWatch.tick, PERIOD_MS); };

    static void setEnabled (boolean enable) {
      if (!BuildConfig.TGX101_TEST || writer == null || enabled == enable) return;
      enabled = enable;
      writer.removeCallbacks(tick);
      if (enable) writer.post(() -> { lastPhone = null; lastThreads = null; tick.run(); });
    }

    private static String firstLine (File file) {
      try (BufferedReader reader = new BufferedReader(new java.io.FileReader(file), 512)) {
        return reader.readLine();
      } catch (Throwable t) {
        return null; // closed from Android 8, or the thread has just ended
      }
    }

    private static void sample () {
      try {
        long[] phone = null;
        String line = firstLine(new File("/proc/stat")); // cpu user nice system idle iowait irq softirq …
        if (line != null) {
          String[] p = line.trim().split("\\s+");
          phone = new long[3]; // all, idle, waiting for the flash
          for (int i = 1; i < p.length && i <= 8; i++) phone[0] += Long.parseLong(p[i]);
          phone[1] = Long.parseLong(p[4]);
          phone[2] = Long.parseLong(p[5]);
        }
        java.util.Map<String, Long> threads = new java.util.HashMap<>();
        File[] tasks = new File("/proc/self/task").listFiles();
        if (tasks != null) {
          for (File task : tasks) {
            String s = firstLine(new File(task, "stat"));
            if (s == null) continue;
            int open = s.indexOf('('), close = s.lastIndexOf(')');
            if (open < 0 || close < open) continue;
            String[] p = s.substring(close + 2).split(" ");
            long ticks = Long.parseLong(p[11]) + Long.parseLong(p[12]);
            threads.put(s.substring(open + 1, close) + "#" + task.getName(), ticks);
          }
        }
        if (lastThreads != null) {
          java.util.List<java.util.Map.Entry<String, Long>> top = new java.util.ArrayList<>();
          long ours = 0;
          for (java.util.Map.Entry<String, Long> e : threads.entrySet()) {
            Long before = lastThreads.get(e.getKey());
            long spent = e.getValue() - (before != null ? before : 0);
            if (spent <= 0) continue;
            ours += spent;
            top.add(new java.util.AbstractMap.SimpleEntry<>(e.getKey(), spent));
          }
          java.util.Collections.sort(top, (x, y) -> y.getValue().compareTo(x.getValue()));
          StringBuilder b = new StringBuilder("load 10 s:");
          if (phone != null && lastPhone != null && phone[0] > lastPhone[0]) {
            long all = phone[0] - lastPhone[0];
            b.append(" phone busy ").append(100 - 100 * (phone[1] - lastPhone[1] + phone[2] - lastPhone[2]) / all)
              .append("%, waits for the flash ").append(100 * (phone[2] - lastPhone[2]) / all).append("%, ours ").append(100 * ours / all).append("%;");
          }
          b.append(" threads (of one core)");
          for (int i = 0; i < Math.min(6, top.size()); i++) {
            String name = top.get(i).getKey();
            b.append(i == 0 ? " " : ", ").append(name.substring(0, name.lastIndexOf('#'))).append(' ').append(top.get(i).getValue() * 1000 / PERIOD_MS).append('%');
          }
          mark(b.append(", ").append(heap()).toString());
        }
        lastPhone = phone;
        lastThreads = threads;
      } catch (Throwable t) {
        enabled = false;
        mark("load: can't be read " + t);
      }
    }
  }

  private static java.lang.ref.WeakReference<Activity> topActivity = new java.lang.ref.WeakReference<>(null);

  /**
   * Diagnostics builds only (user 2026-12-26: «искать подобные вещи скрытые»): `adb shell am broadcast -a com.plumagram.app.DIAG_LAYERS`
   * writes to the system log every layer that counts as visible: its place, alpha, how long it takes to draw and whether a
   * single dot comes out of it. Late frames alone don't tell a layer drawn for nothing — a strong phone keeps up with it.
   * Class names and numbers only. Senders holding DUMP (the adb shell) only.
   */
  private static final class Layers {
    private static final int SCALE = 8, TIMES = 5;

    /** the screen and the windows over it (menus, cards) */
    private static java.util.List<android.view.View> roots (Activity activity) {
      if (android.os.Build.VERSION.SDK_INT >= 29) return android.view.inspector.WindowInspector.getGlobalWindowViews();
      return java.util.Collections.singletonList(activity.getWindow().getDecorView());
    }

    static void dump (Activity activity, boolean hiddenToo) {
      android.util.Log.i("TgxLayers", "begin");
      for (android.view.View root : roots(activity)) walk(root, 0, 1f, hiddenToo);
      android.util.Log.i("TgxLayers", "end");
    }

    /** `--ei redraws 6`: for that many seconds, which layers ask to be drawn again and how often */
    static void watch (Activity activity, int seconds) {
      java.util.Map<String, Integer> asked = new java.util.HashMap<>();
      int[] frames = {0};
      for (android.view.View root : roots(activity)) {
        android.view.ViewTreeObserver.OnPreDrawListener listener = () -> {
          frames[0]++;
          collect(root, "", asked);
          return true;
        };
        root.getViewTreeObserver().addOnPreDrawListener(listener);
        root.postDelayed(() -> root.getViewTreeObserver().removeOnPreDrawListener(listener), seconds * 1000L);
      }
      org.thunderdog.challegram.tool.UI.post(() -> {
        android.util.Log.i("TgxLayers", "begin");
        for (java.util.Map.Entry<String, Integer> e : asked.entrySet()) android.util.Log.i("TgxLayers", "redraw|" + e.getValue() + "|" + e.getKey());
        android.util.Log.i("TgxLayers", "redraws|" + frames[0] + " in " + seconds + " s");
        android.util.Log.i("TgxLayers", "end");
      }, seconds * 1000L + 100);
    }

    private static void collect (android.view.View view, String path, java.util.Map<String, Integer> asked) {
      if (view.getVisibility() != android.view.View.VISIBLE) return;
      path = path + "/" + view.getClass().getName();
      if (view.isDirty()) {
        Integer n = asked.get(path);
        asked.put(path, n == null ? 1 : n + 1);
      }
      if (view instanceof android.view.ViewGroup) {
        android.view.ViewGroup group = (android.view.ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) collect(group.getChildAt(i), path, asked);
      }
    }

    private static void walk (android.view.View view, int depth, float alpha, boolean hiddenToo) {
      boolean hidden = view.getVisibility() != android.view.View.VISIBLE;
      if (hidden && !hiddenToo) return;
      alpha *= view.getAlpha();
      int w = view.getWidth(), h = view.getHeight();
      int[] at = new int[2];
      view.getLocationInWindow(at);
      long us = 0;
      int dots = -1;
      String failed = "";
      if (w > 0 && h > 0) {
        android.graphics.Bitmap bitmap = null;
        try {
          // small: the time is the view's own code and its calls, not the filling of pixels
          int bw = Math.max(1, w / SCALE), bh = Math.max(1, h / SCALE);
          bitmap = android.graphics.Bitmap.createBitmap(bw, bh, android.graphics.Bitmap.Config.ARGB_8888);
          android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
          canvas.scale(1f / SCALE, 1f / SCALE);
          long[] took = new long[TIMES];
          for (int i = 0; i < TIMES; i++) {
            bitmap.eraseColor(0);
            int saved = canvas.save();
            canvas.translate(-view.getScrollX(), -view.getScrollY());
            long from = System.nanoTime();
            view.draw(canvas);
            took[i] = System.nanoTime() - from;
            canvas.restoreToCount(saved);
          }
          java.util.Arrays.sort(took);
          us = took[TIMES / 2] / 1000;
          int[] pixels = new int[bw * bh];
          bitmap.getPixels(pixels, 0, bw, 0, 0, bw, bh);
          dots = 0;
          for (int pixel : pixels) if ((pixel >>> 24) != 0) dots++;
          dots = (int) Math.ceil(100f * dots / pixels.length);
        } catch (Throwable t) {
          failed = " failed:" + t.getClass().getSimpleName();
        } finally {
          if (bitmap != null) bitmap.recycle();
        }
      }
      android.util.Log.i("TgxLayers", depth + "|" + view.getClass().getName() + "|" + at[0] + "," + at[1] + "," + w + "," + h + "|a=" + alpha +
        "|s=" + view.getScaleX() + "|l=" + view.getLayerType() + "|us=" + us + "|dots=" + dots + failed + (hidden ? " hidden" : ""));
      if (view instanceof android.view.ViewGroup) {
        android.view.ViewGroup group = (android.view.ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) walk(group.getChildAt(i), depth + 1, alpha, hiddenToo);
      }
    }

    static void register (Application app) {
      android.content.BroadcastReceiver receiver = new android.content.BroadcastReceiver() {
        @Override
        public void onReceive (android.content.Context context, android.content.Intent intent) {
          Activity activity = topActivity.get();
          int seconds = intent.getIntExtra("redraws", 0);
          if (intent.hasExtra("hideSlash")) { // the switch is no longer in the menu, but is still on for some
            org.thunderdog.challegram.unsorted.Settings.instance().setTgx101HideInputCommands(intent.getBooleanExtra("hideSlash", false));
            return;
          }
          if (intent.hasExtra("birthdays")) { // "id,id;id;id" — today; tomorrow; yesterday
            String[] days = intent.getStringExtra("birthdays").split(";");
            java.util.List<org.drinkless.tdlib.TdApi.CloseBirthdayUser> users = new java.util.ArrayList<>();
            int[] offsets = {0, 1, -1};
            for (int i = 0; i < Math.min(3, days.length); i++) {
              java.util.Calendar c = java.util.Calendar.getInstance();
              c.add(java.util.Calendar.DAY_OF_YEAR, offsets[i]);
              for (String id : days[i].split(",")) {
                if (id.trim().isEmpty()) continue;
                users.add(new org.drinkless.tdlib.TdApi.CloseBirthdayUser(Long.parseLong(id.trim()), new org.drinkless.tdlib.TdApi.Birthdate(c.get(java.util.Calendar.DAY_OF_MONTH), c.get(java.util.Calendar.MONTH) + 1, 1996)));
              }
            }
            org.thunderdog.challegram.telegram.TdlibManager.instance().current().tgx101TestBirthdays(users.toArray(new org.drinkless.tdlib.TdApi.CloseBirthdayUser[0]));
            return;
          }
          if (activity != null) activity.runOnUiThread(() -> {
            if (seconds > 0) watch(activity, seconds); else dump(activity, intent.getBooleanExtra("hidden", false));
          });
        }
      };
      android.content.IntentFilter filter = new android.content.IntentFilter(app.getPackageName() + ".DIAG_LAYERS");
      if (android.os.Build.VERSION.SDK_INT >= 33) {
        app.registerReceiver(receiver, filter, android.Manifest.permission.DUMP, null, android.content.Context.RECEIVER_EXPORTED);
      } else {
        app.registerReceiver(receiver, filter, android.Manifest.permission.DUMP, null);
      }
    }
  }

  /**
   * Diagnostics builds only: `adb shell am broadcast -a com.plumagram.app.DIAG_TEXT --es text "…"` types the text into
   * the focused input (adb can't type Cyrillic). Only senders holding DUMP (the adb shell) can send it.
   */
  private static void registerTextInput (Application app) {
    android.content.BroadcastReceiver receiver = new android.content.BroadcastReceiver() {
      @Override
      public void onReceive (android.content.Context context, android.content.Intent intent) {
        String text = intent.getStringExtra("text");
        if (text == null) return;
        Activity activity = topActivity.get();
        if (activity == null) return;
        activity.runOnUiThread(() -> {
          android.view.View focus = activity.getCurrentFocus();
          if (focus instanceof android.widget.EditText) {
            android.widget.EditText edit = (android.widget.EditText) focus;
            int start = Math.max(0, edit.getSelectionStart()), end = Math.max(0, edit.getSelectionEnd());
            edit.getText().replace(Math.min(start, end), Math.max(start, end), text);
            mark("diag text input: " + text.length() + " chars");
          }
        });
      }
    };
    android.content.IntentFilter filter = new android.content.IntentFilter(app.getPackageName() + ".DIAG_TEXT");
    if (android.os.Build.VERSION.SDK_INT >= 33) {
      app.registerReceiver(receiver, filter, android.Manifest.permission.DUMP, null, android.content.Context.RECEIVER_EXPORTED);
    } else {
      app.registerReceiver(receiver, filter, android.Manifest.permission.DUMP, null);
    }
  }

  /** Diagnostics builds only: `adb shell am broadcast -a com.plumagram.app.DIAG_STORY --es user durov` opens that chat's
   * active stories in the story viewer (to test the viewer on an account whose strip is empty). DUMP-protected. */
  private static void registerStoryOpener (Application app) {
    android.content.BroadcastReceiver receiver = new android.content.BroadcastReceiver() {
      @Override
      public void onReceive (android.content.Context context, android.content.Intent intent) {
        String user = intent.getStringExtra("user");
        if (user == null) return;
        org.thunderdog.challegram.telegram.Tdlib tdlib = org.thunderdog.challegram.telegram.TdlibManager.instance().current();
        tdlib.send(new org.drinkless.tdlib.TdApi.SearchPublicChat(user), (chat, error) -> {
          if (chat == null) { mark("diag story: no chat " + user); return; }
          tdlib.send(new org.drinkless.tdlib.TdApi.GetChatActiveStories(chat.id), (stories, error2) -> {
            int count = stories != null && stories.stories != null ? stories.stories.length : -1;
            mark("diag story: " + user + " has " + count + " active stories");
            if (count <= 0) return;
            Activity activity = topActivity.get();
            if (activity == null) return;
            activity.runOnUiThread(() -> new org.thunderdog.challegram.ui.Tgx101StoryViewer(activity, tdlib, java.util.Collections.singletonList(stories), 0, intent.getBooleanExtra("first", false)).show());
          });
        });
      }
    };
    android.content.IntentFilter filter = new android.content.IntentFilter(app.getPackageName() + ".DIAG_STORY");
    if (android.os.Build.VERSION.SDK_INT >= 33) {
      app.registerReceiver(receiver, filter, android.Manifest.permission.DUMP, null, android.content.Context.RECEIVER_EXPORTED);
    } else {
      app.registerReceiver(receiver, filter, android.Manifest.permission.DUMP, null);
    }
  }

  /** Lifecycle, screen, memory and UI stall tracking. Called from Application.onCreate. */
  public static void attach (Application app) {
    if (!BuildConfig.TGX101_DIAG || writer == null) {
      return;
    }
    registerTextInput(app);
    Layers.register(app);
    registerStoryOpener(app);
    app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
      private int resumed;
      @Override public void onActivityCreated (Activity a, Bundle state) { mark("activity " + a.getClass().getSimpleName() + " created" + (state != null ? " (restored)" : "")); }
      @Override public void onActivityStarted (Activity a) {
        mark("activity " + a.getClass().getSimpleName() + " started [" + state(a) + "]");
        StartWatch.onStarted(a);
      }
      @Override public void onActivityResumed (Activity a) {
        topActivity = new java.lang.ref.WeakReference<>(a);
        mark("activity " + a.getClass().getSimpleName() + " resumed [" + state(a) + "]");
        if (resumed++ == 0) { StallWatch.setEnabled(true); PauseLog.setEnabled(true); LoadWatch.setEnabled(true); }
        FrameWatch.attach(a);
      }
      @Override public void onActivityPaused (Activity a) {
        mark("activity " + a.getClass().getSimpleName() + " paused [" + state(a) + "]");
        FrameWatch.detach(a);
        if (--resumed <= 0) { resumed = 0; StallWatch.setEnabled(false); PauseLog.setEnabled(false); LoadWatch.setEnabled(false); Tgx101DrawTest.onPaused(); }
      }
      @Override public void onActivityStopped (Activity a) { mark("activity " + a.getClass().getSimpleName() + " stopped [" + state(a) + (a.isChangingConfigurations() ? ", config change" : "") + "]"); }
      @Override public void onActivitySaveInstanceState (Activity a, Bundle outState) { }
      @Override public void onActivityDestroyed (Activity a) { mark("activity " + a.getClass().getSimpleName() + " destroyed"); }
    });
    app.registerComponentCallbacks(new ComponentCallbacks2() {
      @Override public void onTrimMemory (int level) { mark("trim memory level " + level); Tgx101GlassProbe.note("trim memory level " + level); }
      @Override public void onConfigurationChanged (Configuration config) { mark("configuration changed: orientation " + config.orientation + ", night " + (config.uiMode & Configuration.UI_MODE_NIGHT_MASK) + ", fontScale " + config.fontScale); }
      @Override public void onLowMemory () { mark("LOW MEMORY"); }
    });
    IntentFilter filter = new IntentFilter();
    filter.addAction(Intent.ACTION_SCREEN_ON);
    filter.addAction(Intent.ACTION_SCREEN_OFF);
    filter.addAction(Intent.ACTION_USER_PRESENT);
    filter.addAction(Intent.ACTION_POWER_CONNECTED);
    filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
    filter.addAction(Intent.ACTION_HEADSET_PLUG);
    try {
      app.registerReceiver(new BroadcastReceiver() {
        @Override
        public void onReceive (Context context, Intent intent) {
          String action = intent.getAction();
          if (action == null) return;
          String event = action.substring(action.lastIndexOf('.') + 1);
          if (Intent.ACTION_HEADSET_PLUG.equals(action)) {
            event += " state=" + intent.getIntExtra("state", -1);
          }
          mark("system " + event);
          if (Intent.ACTION_SCREEN_OFF.equals(action)) WakeWatch.screen(context, false);
          else if (Intent.ACTION_SCREEN_ON.equals(action)) WakeWatch.screen(context, true);
        }
      }, filter);
    } catch (Throwable t) {
      mark("system receiver failed: " + t);
    }
    RateWatch.attachDisplay(app);
    WakeWatch.attach(app);
    mark("diagnostics attached");
  }

  /** Long tokens and ids (push token, installation id, integrity token) — only their start and length */
  public static String hideTokens (String text) {
    if (text == null) {
      return "null";
    }
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b(?=[A-Za-z_\\-]*[0-9])[A-Za-z0-9_\\-]{20,}").matcher(text);
    StringBuffer b = new StringBuffer();
    while (m.find()) {
      String t = m.group();
      m.appendReplacement(b, java.util.regex.Matcher.quoteReplacement(t.substring(0, 6) + "…(" + t.length() + ")"));
    }
    m.appendTail(b);
    return b.toString();
  }

  // (user 2026-11-03: people with microG get «FCM Registration failed!») — which Google services the phone has
  private static void logGoogleServices (Context context) {
    try {
      android.content.pm.PackageManager pm = context.getPackageManager();
      StringBuilder b = new StringBuilder("services: ");
      for (String name : new String[] {"com.google.android.gms", "com.android.vending", "com.google.android.gsf"}) {
        b.append(name).append('=');
        try {
          android.content.pm.PackageInfo info = pm.getPackageInfo(name, 0);
          b.append(info.versionName);
          android.content.pm.ApplicationInfo app = info.applicationInfo;
          if (app != null) {
            b.append(" «").append(pm.getApplicationLabel(app)).append('»');
            b.append((app.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0 ? " system" : " user");
            if (!app.enabled) {
              b.append(" DISABLED");
            }
          }
        } catch (Throwable t) {
          b.append("none");
        }
        b.append("; ");
      }
      boolean microG = false;
      try {
        android.content.Intent settings = new android.content.Intent();
        settings.setClassName("com.google.android.gms", "org.microg.gms.ui.SettingsActivity");
        microG = pm.resolveActivity(settings, 0) != null;
      } catch (Throwable ignored) { }
      if (!microG) {
        try {
          microG = pm.getPackageInfo("org.microg.gms.droidguard", 0) != null;
        } catch (Throwable ignored) { }
      }
      b.append("microG=").append(microG).append("; ");
      try {
        int code = com.google.android.gms.common.GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context);
        b.append("availability=").append(code).append(" (").append(com.google.android.gms.common.ConnectionResult.SUCCESS == code ? "ok" : String.valueOf(new com.google.android.gms.common.ConnectionResult(code))).append(')');
      } catch (Throwable t) {
        b.append("availability=error ").append(t.getClass().getSimpleName());
      }
      if (Build.VERSION.SDK_INT >= 33) {
        b.append("; notifications permission=").append(context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED);
      }
      b.append("; notifications enabled=").append(androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled());
      mark(b.toString());
    } catch (Throwable t) {
      mark("services: check failed " + t);
    }
  }

  /**
   * Every frame of the main thread for a while, whichever window draws it: JANK only sees the activity's window,
   * while the media viewer and other popups have their own. Logs the frames that came late and, when the main thread
   * stands still, what it is doing. Call on the main thread.
   */
  public static void watchMainFrames (String label, long durationMs) {
    if (!BuildConfig.TGX101_DIAG || writer == null) return;
    if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) { // the journal must not crash the app (2026-12-26)
      mark(label + " NOT on the main thread: " + android.util.Log.getStackTraceString(new Throwable()));
      return;
    }
    new MainFrames(label, durationMs).start();
  }

  private static final class MainFrames implements android.view.Choreographer.FrameCallback {
    // on an old phone everything is slow: only the long stops, and the checks themselves must not load it
    private static final long CHECK_MS = BuildConfig.TGX101_TEST ? 25 : 10;
    private static final long STALL_NS = BuildConfig.TGX101_TEST ? 60_000_000L : 12_000_000L; // (user 2026-11-04: a 16 ms frame at +132 of closing the viewer showed no stack at 24 ms)
    private static final int MAX_FRAMES = 240;
    private static MainFrames current;

    private final String label;
    private final long durationNs;
    private final int[] offsetsMs = new int[MAX_FRAMES];
    private final long[] gapsNs = new long[MAX_FRAMES];
    private int count;
    private long firstFrameNs, lastFrameNs;
    private volatile long lastSeenNs;
    private volatile boolean running;
    private int stacks;

    MainFrames (String label, long durationMs) {
      this.label = label;
      this.durationNs = durationMs * 1_000_000L;
    }

    void start () {
      if (current != null) current.finish();
      current = this;
      running = true;
      lastSeenNs = System.nanoTime();
      android.view.Choreographer.getInstance().postFrameCallback(this);
      writer.postDelayed(this::checkStall, CHECK_MS);
    }

    @Override
    public void doFrame (long frameTimeNanos) {
      if (!running) return;
      lastSeenNs = System.nanoTime();
      if (firstFrameNs == 0) {
        firstFrameNs = frameTimeNanos;
      } else if (count < MAX_FRAMES) {
        offsetsMs[count] = (int) ((frameTimeNanos - firstFrameNs) / 1_000_000L);
        gapsNs[count] = frameTimeNanos - lastFrameNs;
        count++;
      }
      lastFrameNs = frameTimeNanos;
      if (frameTimeNanos - firstFrameNs >= durationNs) {
        finish();
      } else {
        android.view.Choreographer.getInstance().postFrameCallback(this);
      }
    }

    private void finish () {
      if (!running) return;
      running = false;
      if (current == this) current = null;
      if (count == 0) return; // replaced by another watch at once: nothing to tell
      long shortest = Long.MAX_VALUE, worst = 0;
      for (int i = 0; i < count; i++) {
        shortest = Math.min(shortest, gapsNs[i]);
        worst = Math.max(worst, gapsNs[i]);
      }
      StringBuilder b = new StringBuilder(label).append(" frames: ").append(count).append(" in ")
        .append((lastFrameNs - firstFrameNs) / 1_000_000L).append(" ms, worst gap ").append(worst / 1_000_000L).append(" ms");
      int late = 0;
      if (count > 0) {
        for (int i = 0; i < count; i++) {
          if (gapsNs[i] * 2 >= shortest * 3) {
            if (late < 12) b.append(late == 0 ? ", late at" : ",").append(" +").append(offsetsMs[i]).append(" (").append(gapsNs[i] / 1_000_000L).append(" ms)");
            late++;
          }
        }
      }
      if (late == 0) b.append(", none late");
      else if (late > 12) b.append(" and ").append(late - 12).append(" more");
      if (BuildConfig.TGX101_TEST) b.append(", ").append(heap());
      mark(b.toString());
    }

    // Runs on the diagnostics thread
    private void checkStall () {
      // (crash from a tester, «Т» 0.3.352, 2026-11-30 04:01: OutOfMemoryError on this thread taking the main thread's stack —
      // the journal must never be what takes the app down; with the memory nearly gone it stays quiet)
      try {
        checkStallImpl();
      } catch (OutOfMemoryError e) {
        stacks = 5;
      }
    }

    private void checkStallImpl () {
      if (!running) return;
      long standing = System.nanoTime() - lastSeenNs;
      if (standing >= STALL_NS && stacks < 5) {
        stacks++;
        StringBuilder b = new StringBuilder(label).append(": main thread busy ").append(standing / 1_000_000L).append(" ms in");
        int shown = 0;
        for (StackTraceElement e : Looper.getMainLooper().getThread().getStackTrace()) {
          boolean ours = e.getClassName().startsWith("org.thunderdog");
          if (ours || shown < 2) {
            b.append(' ').append(e.getClassName().substring(e.getClassName().lastIndexOf('.') + 1)).append('.').append(e.getMethodName()).append(':').append(e.getLineNumber());
            if (++shown == 10) break;
          }
        }
        mark(b.toString());
        lastSeenNs = System.nanoTime(); // the next stack only if it stands on
      }
      writer.postDelayed(this::checkStall, CHECK_MS);
    }
  }

  /**
   * Every visible layer lying over a band of the screen, bottom to top: class, place, translation, alpha and background.
   * For a leftover nobody can see on the developer's phone (group 2026-11-04: a header's background staying on a OnePlus 10).
   * Only classes, numbers and colours, no text or pixels.
   */
  public static void markLayersOver (android.view.View root, int top, int bottom, String label) {
    if (!BuildConfig.TGX101_DIAG || writer == null || root == null) return;
    StringBuilder b = new StringBuilder(label).append(": layers over y ").append(top).append("..").append(bottom);
    int[] count = {0};
    appendLayers(root, top, bottom, b, 0, count);
    mark(b.toString());
  }

  private static void appendLayers (android.view.View v, int top, int bottom, StringBuilder b, int depth, int[] count) {
    if (v.getVisibility() != android.view.View.VISIBLE || count[0] >= 80) return;
    int[] at = new int[2];
    v.getLocationOnScreen(at);
    boolean over = at[1] < bottom && at[1] + v.getHeight() > top && v.getWidth() > 0;
    if (over || depth < 10) { // the layers above the band too: what is meant to reach up into it may stand there, clipped
      count[0]++;
      b.append("\n  ");
      for (int i = 0; i < depth && i < 12; i++) b.append(' ');
      b.append(v.getClass().getSimpleName()).append(" y ").append(at[1]).append("..").append(at[1] + v.getHeight());
      b.append(" x ").append(at[0]).append(" w ").append(v.getWidth());
      if (v.getPaddingTop() != 0) b.append(" padTop ").append(v.getPaddingTop());
      if (v.getTranslationY() != 0f) b.append(" transY ").append((int) v.getTranslationY());
      if (v.getAlpha() != 1f) b.append(" alpha ").append(v.getAlpha());
      android.graphics.drawable.Drawable background = v.getBackground();
      if (background instanceof android.graphics.drawable.ColorDrawable) {
        b.append(" bg #").append(Integer.toHexString(((android.graphics.drawable.ColorDrawable) background).getColor()));
      } else if (background != null) {
        b.append(" bg ").append(background.getClass().getSimpleName());
      }
      if (Build.VERSION.SDK_INT >= 18 && v.getClipBounds() != null) b.append(" clipBounds ").append(v.getClipBounds());
      if (Build.VERSION.SDK_INT >= 21 && v.getClipToOutline()) b.append(" clipToOutline");
    }
    if (v instanceof android.view.ViewGroup && (over || depth < 10)) {
      android.view.ViewGroup group = (android.view.ViewGroup) v;
      if (Build.VERSION.SDK_INT >= 18 && !group.getClipChildren()) b.append(" noClipChildren");
      if (Build.VERSION.SDK_INT >= 21 && !group.getClipToPadding()) b.append(" noClipToPadding");
      for (int i = 0; i < group.getChildCount(); i++) appendLayers(group.getChildAt(i), top, bottom, b, depth + 1, count);
    }
  }


  public static void mark (String step) {
    if (!BuildConfig.TGX101_DIAG || writer == null) {
      return;
    }
    boolean schedule;
    synchronized (pending) {
      schedule = pending.length() == 0;
      pending.append(time()).append("  ").append(step).append('\n');
    }
    if (schedule) {
      writer.postDelayed(Tgx101Diag::flush, 500);
    }
  }

  /** Current network, for the call log: "wifi", "mobile LTE", "none" */
  @SuppressWarnings("deprecation")
  public static String network () {
    if (!BuildConfig.TGX101_DIAG) {
      return "";
    }
    try {
      android.net.ConnectivityManager cm = (android.net.ConnectivityManager) org.thunderdog.challegram.unsorted.AppContext.get().getSystemService(Context.CONNECTIVITY_SERVICE);
      android.net.NetworkInfo info = cm != null ? cm.getActiveNetworkInfo() : null;
      if (info == null || !info.isConnected()) {
        return "none";
      }
      return info.getTypeName().toLowerCase(Locale.US) + (info.getSubtypeName() != null && !info.getSubtypeName().isEmpty() ? " " + info.getSubtypeName() : "");
    } catch (Throwable t) {
      return "?";
    }
  }

  /** Runs a periodic task on the diagnostics thread (e.g. summaries) */
  public static void postDelayed (Runnable task, long delayMs) {
    if (BuildConfig.TGX101_DIAG && writer != null) {
      writer.postDelayed(task, delayMs);
    }
  }

  private static String time () {
    // (Lenovo S820, Android 4.2, 2026-12-30: 80–190 lines while a chat opens, 4.5 ms each on the main thread, nearly all of
    // it a new SimpleDateFormat): the date is made once a minute, seconds and milliseconds are added by hand
    final long now = System.currentTimeMillis();
    final long minute = now / 60000;
    TimePrefix prefix = timePrefix;
    if (prefix == null || prefix.minute != minute) {
      timePrefix = prefix = new TimePrefix(minute, new SimpleDateFormat("MM-dd HH:mm:", Locale.US).format(new Date(now)));
    }
    final int ms = (int) (now % 60000);
    final int s = ms / 1000, rest = ms % 1000;
    final char[] tail = {(char) ('0' + s / 10), (char) ('0' + s % 10), '.', (char) ('0' + rest / 100), (char) ('0' + rest / 10 % 10), (char) ('0' + rest % 10)};
    return prefix.text.concat(new String(tail));
  }

  private static final class TimePrefix {
    final long minute;
    final String text;

    TimePrefix (long minute, String text) {
      this.minute = minute;
      this.text = text;
    }
  }

  private static volatile TimePrefix timePrefix;

  /**
   * What wakes the app (user 2026-11-08: a 4PDA reader saw the app ping more often than Telegram, also in deep sleep):
   * why the process started, deep sleep (doze) on and off, each push and each hold of the CPU while the screen is off,
   * the traffic between them, and a summary of each screen-off time when the screen comes on. Only the developer's own
   * builds: nothing in «Т». Nothing here runs on a timer — a timer would wake the phone itself.
   */
  public static final class WakeWatch {
    private static boolean on () { return BuildConfig.TGX101_DIAG && !BuildConfig.TGX101_TEST && writer != null; }

    private static long offAt; // elapsedRealtime of the screen going off, 0 = screen on
    private static int pushes, connects, holds, idleTimes, offBattery;
    private static long holdMs, idleMs, idleSince, offRx, offTx, lastRx, lastTx;

    private static long rx () { return android.net.TrafficStats.getUidRxBytes(android.os.Process.myUid()); }
    private static long tx () { return android.net.TrafficStats.getUidTxBytes(android.os.Process.myUid()); }

    /** traffic since the last wake event, «↓1.2 KB ↑0.4 KB» */
    private static String trafficStep () {
      long r = rx(), t = tx();
      String out = lastRx > 0 ? "↓" + kb(r - lastRx) + " ↑" + kb(t - lastTx) : "↓? ↑?";
      lastRx = r; lastTx = t;
      return out;
    }

    private static String kb (long bytes) {
      return bytes < 0 ? "?" : String.format(Locale.US, "%.1f KB", bytes / 1024f);
    }

    private static int battery (Context context) {
      try {
        Intent b = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b == null) return -1;
        int level = b.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1), scale = b.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100);
        return level < 0 || scale <= 0 ? -1 : level * 100 / scale;
      } catch (Throwable t) {
        return -1;
      }
    }

    private static String sleepState (Context context) {
      if (Build.VERSION.SDK_INT < 23) return "";
      try {
        android.os.PowerManager pm = (android.os.PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (pm == null) return "";
        StringBuilder b = new StringBuilder();
        if (pm.isDeviceIdleMode()) b.append(", deep sleep");
        else if (Build.VERSION.SDK_INT >= 33 && pm.isDeviceLightIdleMode()) b.append(", light sleep");
        if (pm.isPowerSaveMode()) b.append(", battery saver");
        if (offAt != 0) b.append(", screen off ").append((android.os.SystemClock.elapsedRealtime() - offAt) / 60000).append(" min");
        return b.toString();
      } catch (Throwable t) {
        return "";
      }
    }

    static void attach (Application app) {
      if (!on()) return;
      String why = "?";
      try {
        android.app.ActivityManager.RunningAppProcessInfo info = new android.app.ActivityManager.RunningAppProcessInfo();
        android.app.ActivityManager.getMyMemoryState(info);
        why = info.importance <= android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND ? "on the screen (" + info.importance + ")" :
          "in the background (" + info.importance + (info.importanceReasonCode != 0 ? ", reason " + info.importanceReasonCode : "") + ")";
      } catch (Throwable ignored) { }
      StringBuilder b = new StringBuilder("wake: the app started ").append(why).append(sleepState(app));
      try {
        android.os.PowerManager pm = (android.os.PowerManager) app.getSystemService(Context.POWER_SERVICE);
        if (Build.VERSION.SDK_INT >= 23 && pm != null) b.append(", battery limits ").append(pm.isIgnoringBatteryOptimizations(app.getPackageName()) ? "off" : "on");
        if (Build.VERSION.SDK_INT >= 28) {
          android.app.usage.UsageStatsManager usm = (android.app.usage.UsageStatsManager) app.getSystemService(Context.USAGE_STATS_SERVICE);
          if (usm != null) b.append(", standby bucket ").append(usm.getAppStandbyBucket());
        }
        // (crash 0.2.873): no Settings here — it is made later in the start, made early it asserts; the keep-alive service tells itself
      } catch (Throwable ignored) { }
      lastRx = rx(); lastTx = tx();
      mark(b.toString());
      if (Build.VERSION.SDK_INT < 23) return;
      IntentFilter filter = new IntentFilter();
      filter.addAction(android.os.PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED);
      filter.addAction("android.os.action.LIGHT_DEVICE_IDLE_MODE_CHANGED");
      filter.addAction(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);
      try {
        app.registerReceiver(new BroadcastReceiver() {
          @Override
          public void onReceive (Context context, Intent intent) {
            android.os.PowerManager pm = (android.os.PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm == null) return;
            String action = intent.getAction();
            if (android.os.PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED.equals(action)) {
              boolean idle = pm.isDeviceIdleMode();
              long now = android.os.SystemClock.elapsedRealtime();
              if (idle) { idleSince = now; idleTimes++; }
              else if (idleSince != 0) { idleMs += now - idleSince; idleSince = 0; }
              mark("wake: deep sleep " + (idle ? "begins" : "ends — a window for the network") + sleepState(context) + ", app traffic " + trafficStep());
            } else if ("android.os.action.LIGHT_DEVICE_IDLE_MODE_CHANGED".equals(action)) {
              if (Build.VERSION.SDK_INT >= 33) mark("wake: light sleep " + (pm.isDeviceLightIdleMode() ? "begins" : "ends") + sleepState(context));
            } else {
              mark("wake: battery saver " + (pm.isPowerSaveMode() ? "on" : "off"));
            }
          }
        }, filter);
      } catch (Throwable t) {
        mark("wake: sleep receiver failed " + t);
      }
    }

    static void screen (Context context, boolean screenOn) {
      if (!on()) return;
      long now = android.os.SystemClock.elapsedRealtime();
      if (!screenOn) {
        offAt = now;
        pushes = connects = holds = idleTimes = 0;
        holdMs = idleMs = 0;
        idleSince = 0;
        offRx = rx(); offTx = tx();
        lastRx = offRx; lastTx = offTx;
        offBattery = battery(context);
        return;
      }
      if (offAt == 0) return;
      long minutes = (now - offAt) / 60000;
      if (idleSince != 0) { idleMs += now - idleSince; idleSince = 0; }
      int batteryNow = battery(context);
      mark("wake: the screen was off " + minutes + " min — pushes " + pushes + ", connections " + connects +
        ", CPU held " + holds + " times for " + (holdMs / 1000) + " s, app traffic ↓" + kb(rx() - offRx) + " ↑" + kb(tx() - offTx) +
        ", deep sleep " + (idleMs / 60000) + " min (" + idleTimes + " times)" +
        (offBattery >= 0 && batteryNow >= 0 ? ", phone battery " + offBattery + "% → " + batteryNow + "%" : ""));
      offAt = 0;
    }

    /** a push from Google arrived */
    public static void push (int priority, int originalPriority) {
      if (!on()) return;
      pushes++;
      Context context = org.thunderdog.challegram.unsorted.AppContext.get();
      mark("wake: push, priority " + priority + (priority != originalPriority ? " (sent as " + originalPriority + ")" : "") + (context != null ? sleepState(context) : "") + ", app traffic since the last " + trafficStep());
    }

    /** TDLib began connecting */
    public static void connecting () {
      if (!on()) return;
      connects++;
      if (offAt != 0) {
        Context context = org.thunderdog.challegram.unsorted.AppContext.get();
        mark("wake: connecting with the screen off" + (context != null ? sleepState(context) : "") + ", app traffic since the last " + trafficStep());
      }
    }

    /** the app held the CPU awake for {@code ms} */
    public static void held (long ms, String who) {
      if (!on()) return;
      holds++;
      holdMs += ms;
      if (offAt != 0) mark("wake: CPU held " + ms + " ms by " + who);
    }

    public static boolean screenOff () {
      return on() && offAt != 0;
    }

    public static void note (String what) {
      if (!on()) return;
      Context context = org.thunderdog.challegram.unsorted.AppContext.get();
      mark("wake: " + what + (context != null ? sleepState(context) : ""));
    }
  }

  // UI stalls: every main thread message longer than STALL_MS, with its stack when it lasts STALL_STACK_MS+

  private static final class StallWatch {
    private static volatile long dispatchStart; // 0 = idle
    private static volatile String stack;
    private static volatile boolean enabled;
    private static volatile Thread sampler;
    private static volatile boolean parked; // the main thread is idle: the sampler sleeps until its next message

    static void setEnabled (boolean enable) {
      if (enabled == enable) return;
      enabled = enable;
      if (Build.VERSION.SDK_INT < 21) {
        if (enable && (sampler == null || !sampler.isAlive())) {
          sampler = new Thread(StallWatch::samplePings, "TGx101Stall");
          sampler.setDaemon(true);
          sampler.start();
        }
        return;
      }
      Looper main = Looper.getMainLooper();
      if (enable) {
        main.setMessageLogging(line -> {
          if (line.startsWith(">")) {
            stack = null;
            dispatchStart = SystemClock.uptimeMillis();
            if (parked) java.util.concurrent.locks.LockSupport.unpark(sampler);
          } else if (dispatchStart != 0) {
            long duration = SystemClock.uptimeMillis() - dispatchStart;
            dispatchStart = 0;
            if (duration >= STALL_MS) {
              String s = stack;
              mark("UI STALL " + duration + " ms: " + line.replace("<<<<< Finished to ", "") + (s != null ? "\n" + s : ""));
            }
          }
        });
        if (sampler == null || !sampler.isAlive()) {
          sampler = new Thread(StallWatch::sample, "TGx101Stall");
          sampler.setDaemon(true);
          sampler.start();
        }
      } else {
        main.setMessageLogging(null);
        dispatchStart = 0;
        java.util.concurrent.locks.LockSupport.unpark(sampler); // it sees enabled = false and ends
      }
    }

    /**
     * Android 4 (2026-12-30): the main thread's message log makes several strings for every message, a quarter of all the
     * main thread did while a chat was scrolled on the 4.2 emulator — the journal itself held the phone. There the thread
     * is asked to answer instead: no answer in time is a stall (up to PING_MS of it may be missed)
     */
    private static final long PING_MS = 60;
    private static volatile long pingAt; // 0 = answered

    private static void samplePings () {
      final Thread mainThread = Looper.getMainLooper().getThread();
      final Handler handler = new Handler(Looper.getMainLooper());
      final Runnable answer = () -> {
        long duration = SystemClock.uptimeMillis() - pingAt;
        String s = stack;
        stack = null;
        pingAt = 0;
        if (duration >= STALL_MS) mark("UI STALL " + duration + " ms: ping" + (s != null ? "\n" + s : ""));
      };
      while (enabled) {
        if (pingAt == 0) {
          pingAt = SystemClock.uptimeMillis();
          handler.postAtFrontOfQueue(answer);
        }
        try {
          Thread.sleep(25);
          long start = pingAt;
          if (start == 0) {
            Thread.sleep(PING_MS);
          } else if (stack == null && SystemClock.uptimeMillis() - start >= STALL_STACK_MS) {
            String s = stackOf(mainThread);
            if (s != null && pingAt == start) stack = s;
          }
        } catch (InterruptedException e) {
          return;
        }
      }
    }

    private static String stackOf (Thread thread) {
      StackTraceElement[] trace;
      try {
        trace = thread.getStackTrace();
      } catch (OutOfMemoryError e) {
        return null; // no memory for the picture of the stack (tester's crash 2026-11-30)
      }
      StringBuilder b = new StringBuilder("    main thread at:");
      for (int i = 0; i < Math.min(trace.length, BuildConfig.TGX101_TEST ? 40 : 18); i++) {
        b.append("\n      ").append(trace[i]);
      }
      return b.toString();
    }

    private static void sample () {
      Thread mainThread = Looper.getMainLooper().getThread();
      while (enabled) {
        if (dispatchStart == 0) {
          parked = true;
          if (dispatchStart == 0 && enabled) java.util.concurrent.locks.LockSupport.park();
          parked = false;
          if (!enabled) return;
        }
        try {
          Thread.sleep(25);
        } catch (InterruptedException e) {
          return;
        }
        long start = dispatchStart;
        if (start != 0 && stack == null && SystemClock.uptimeMillis() - start >= STALL_STACK_MS) {
          String s = stackOf(mainThread);
          if (s != null) stack = s;
        }
      }
    }
  }

  // Dropped frames: one line per second with janky frames, and the phases of the worst one.
  // unknownDelay = the frame waited for the main thread (busy with other work), anim/layout/draw = our own UI code.

  // Blink diagnostics: lock / screen / focus / rotation state at each lifecycle step
  private static volatile String topScreen = "?";

  static void setTopScreen (String name) {
    topScreen = name;
  }

  private static String state (Activity a) {
    StringBuilder b = new StringBuilder();
    try {
      android.app.KeyguardManager keyguard = (android.app.KeyguardManager) a.getSystemService(Context.KEYGUARD_SERVICE);
      android.os.PowerManager power = (android.os.PowerManager) a.getSystemService(Context.POWER_SERVICE);
      b.append(keyguard != null && keyguard.isKeyguardLocked() ? "locked" : "unlocked");
      b.append(power != null && isInteractive(power) ? ", screen on" : ", screen off");
      b.append(a.hasWindowFocus() ? ", focus" : ", no focus");
      android.view.Display display = a.getWindowManager().getDefaultDisplay();
      b.append(", rotation ").append(display.getRotation() * 90);
      b.append(", top ").append(topScreen);
    } catch (Throwable t) {
      b.append("state failed");
    }
    return b.toString();
  }

  /** After each start: window focus changes, the first drawn frame and every frame for 1.5 s */
  private static final class StartWatch {
    private static final java.util.WeakHashMap<Activity, Boolean> focusWatched = new java.util.WeakHashMap<>();
    static volatile long startedAt, burstUntil;

    static void onStarted (Activity a) {
      startedAt = SystemClock.uptimeMillis();
      burstUntil = startedAt + 1500;
      try {
        final android.view.View decor = a.getWindow().getDecorView();
        if (!focusWatched.containsKey(a)) {
          focusWatched.put(a, Boolean.TRUE);
          if (android.os.Build.VERSION.SDK_INT >= 18) decor.getViewTreeObserver().addOnWindowFocusChangeListener(hasFocus ->
            mark("window focus " + (hasFocus ? "gained" : "lost") + " +" + (SystemClock.uptimeMillis() - startedAt) + " ms after start"));
        }
        decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
          @Override
          public boolean onPreDraw () {
            decor.getViewTreeObserver().removeOnPreDrawListener(this);
            mark("first draw +" + (SystemClock.uptimeMillis() - startedAt) + " ms after start, top " + topScreen + ", window " + decor.getWidth() + "x" + decor.getHeight());
            return true;
          }
        });
      } catch (Throwable t) {
        mark("start watch failed: " + t);
      }
    }
  }

  // TGx101 (user 2026-11-08: «пропадает со временем герцовка после просмотров видео или кружков, помогает перезагрузка»):
  // the panel stays at 120 Hz, but the app itself may be drawn at less — the system lowers an app's rate by the votes of its
  // window, its views (Android 15+) and its video surfaces. The rate the app is really drawn at is taken from each frame's
  // deadline; when it changes, the journal tells what could hold it: the players not released, the video views, the window's ask

  // TGx101 (user 2026-11-08: text in a channel «пересобирается» for a moment on opening): a message laid out anew in its first
  // 3 s, or made again for the same message soon after, is told with what asked for it
  private static final long MESSAGE_WATCH_MS = 3000;
  private static final java.util.LinkedHashMap<String, Long> madeMessages = new java.util.LinkedHashMap<String, Long>(64, .75f, false) {
    @Override protected boolean removeEldestEntry (java.util.Map.Entry<String, Long> eldest) { return size() > 400; }
  };

  public static void messageMade (long chatId, long messageId, String kind) {
    if (!BuildConfig.TGX101_DIAG || writer == null || messageId == 0) return;
    long now = SystemClock.uptimeMillis();
    String key = chatId + "/" + messageId;
    Long before;
    synchronized (madeMessages) {
      before = madeMessages.put(key, now);
    }
    if (before != null && now - before < 10_000) {
      mark("message made again: " + key + " " + kind + ", " + (now - before) + " ms after the last one, by " + callers(3));
    }
  }

  public static void messageRebuilt (long chatId, long messageId, String kind, String what, long madeAt, int oldWidth, int newWidth, int oldHeight, int newHeight) {
    if (!BuildConfig.TGX101_DIAG || writer == null) return;
    long age = SystemClock.uptimeMillis() - madeAt;
    if (madeAt == 0 || age > MESSAGE_WATCH_MS) return;
    mark("message rebuilt (" + what + "): " + chatId + "/" + messageId + " " + kind + " +" + age + " ms after made, width " + oldWidth +
      (oldWidth != newWidth ? " → " + newWidth : "") + ", height " + oldHeight + (oldHeight != newHeight ? " → " + newHeight : " same") +
      ", top " + topScreen + ", by " + callers(3));
  }

  /** who asked, short — for a journal line without its own reason */
  public static String caller (int count) {
    return callers(count);
  }

  /** The nearest callers outside the diagnostics and the message's own layout, short */
  private static String callers (int count) {
    StringBuilder b = new StringBuilder();
    int n = 0;
    for (StackTraceElement e : new Throwable().getStackTrace()) {
      String c = e.getClassName();
      if (c.endsWith(".Tgx101Diag")) continue;
      String m = e.getMethodName();
      if (n == 0 && (m.equals("rebuildLayout") || m.equals("rebuildContent") || m.equals("buildLayout") || m.equals("<init>"))) continue;
      if (b.length() > 0) b.append(' ');
      b.append(c.substring(c.lastIndexOf('.') + 1)).append('.').append(m).append(':').append(e.getLineNumber());
      if (++n >= count + 3) break;
    }
    return b.toString();
  }

  private static final java.util.WeakHashMap<Object, String> livePlayers = new java.util.WeakHashMap<>();

  /** A video or music player is built (U.newExoPlayer) */
  public static void playerBuilt (Object player) {
    if (!BuildConfig.TGX101_DIAG || writer == null || player == null) return;
    String who = "?";
    StackTraceElement[] trace = new Throwable().getStackTrace();
    for (StackTraceElement e : trace) {
      String c = e.getClassName();
      if (!c.endsWith(".Tgx101Diag") && !c.endsWith(".U")) {
        who = c.substring(c.lastIndexOf('.') + 1) + "." + e.getMethodName();
        break;
      }
    }
    int live;
    synchronized (livePlayers) {
      livePlayers.put(player, who + " @" + time());
      live = livePlayers.size();
    }
    mark("player built by " + who + ", live " + live);
    // TGx101 (user 2026-12-05 «плеер скачет»): which decoder took the video, dropped frames, and jumps of the position
    if (player instanceof androidx.media3.exoplayer.ExoPlayer) {
      try {
        ((androidx.media3.exoplayer.ExoPlayer) player).addAnalyticsListener(new androidx.media3.exoplayer.analytics.AnalyticsListener() {
          @Override
          public void onVideoDecoderInitialized (EventTime t, String name, long initializedTimestampMs, long initializationDurationMs) {
            mark("player: video decoder " + name + " (" + initializationDurationMs + " ms)");
          }

          @Override
          public void onAudioDecoderInitialized (EventTime t, String name, long initializedTimestampMs, long initializationDurationMs) {
            mark("player: audio decoder " + name);
          }

          @Override
          public void onDroppedVideoFrames (EventTime t, int droppedFrames, long elapsedMs) {
            mark("player: dropped " + droppedFrames + " frames in " + elapsedMs + " ms at " + t.currentPlaybackPositionMs + " ms");
          }

          @Override
          public void onPositionDiscontinuity (EventTime t, androidx.media3.common.Player.PositionInfo oldPosition, androidx.media3.common.Player.PositionInfo newPosition, int reason) {
            mark("player: position " + oldPosition.positionMs + " → " + newPosition.positionMs + " ms, reason " + reason);
          }

          @Override
          public void onRenderedFirstFrame (EventTime t, Object output, long renderTimeMs) {
            mark("player: first frame drawn at " + t.currentPlaybackPositionMs + " ms");
          }

          @Override
          public void onAudioUnderrun (EventTime t, int bufferSize, long bufferSizeMs, long elapsedSinceLastFeedMs) {
            mark("player: sound ran dry, " + elapsedSinceLastFeedMs + " ms since last feed");
          }

          @Override
          public void onVideoFrameProcessingOffset (EventTime t, long totalProcessingOffsetUs, int frameCount) {
            if (frameCount > 0 && totalProcessingOffsetUs / frameCount < -5000) {
              mark("player: frames late by " + (-totalProcessingOffsetUs / frameCount / 1000) + " ms on average (" + frameCount + " frames)");
            }
          }
        });
      } catch (Throwable ignored) { }
    }
  }

  /** A player is released */
  public static void playerReleased (Object player) {
    if (!BuildConfig.TGX101_DIAG || writer == null || player == null) return;
    String who;
    int live;
    synchronized (livePlayers) {
      who = livePlayers.remove(player);
      live = livePlayers.size();
    }
    mark("player released (" + (who != null ? who : "not counted") + "), live " + live);
  }

  /** What may hold the app's refresh rate down, said into the journal. Main thread */
  public static void markRateHolders (String reason) {
    if (!BuildConfig.TGX101_DIAG || writer == null) return;
    StringBuilder b = new StringBuilder("rate holders (").append(reason).append("): drawn at ").append(RateWatch.hz).append(" Hz");
    Activity a = topActivity.get();
    try {
      if (a != null) {
        android.view.Display d = a.getWindowManager().getDefaultDisplay();
        b.append(", display for the app ").append(Math.round(d.getRefreshRate())).append(" Hz");
        if (Build.VERSION.SDK_INT >= 23) b.append(" mode ").append(d.getMode().getModeId());
        android.view.WindowManager.LayoutParams lp = a.getWindow().getAttributes();
        b.append(", window asks mode ").append(Build.VERSION.SDK_INT >= 23 ? lp.preferredDisplayModeId : -1).append(" / ").append(Build.VERSION.SDK_INT >= 21 ? Math.round(lp.preferredRefreshRate) : -1).append(" Hz");
        if (Build.VERSION.SDK_INT >= 35) {
          try { b.append(", balanced power ").append(a.getWindow().isFrameRatePowerSavingsBalanced()); } catch (Throwable ignored) { }
        }
      }
    } catch (Throwable t) {
      b.append(", display ? ").append(t.getClass().getSimpleName());
    }
    synchronized (livePlayers) {
      b.append("\n  players live ").append(livePlayers.size());
      for (java.util.Map.Entry<Object, String> e : livePlayers.entrySet()) {
        b.append("\n    ").append(e.getValue());
        try {
          androidx.media3.common.Player p = (androidx.media3.common.Player) e.getKey();
          androidx.media3.common.VideoSize size = p.getVideoSize();
          b.append(": state ").append(p.getPlaybackState()).append(p.isPlaying() ? " playing" : p.getPlayWhenReady() ? " wants to play" : " paused")
            .append(", video ").append(size.width).append('x').append(size.height)
            .append(", volume ").append(p.getVolume());
        } catch (Throwable t) {
          b.append(": ? ").append(t.getClass().getSimpleName());
        }
      }
    }
    if (a != null) {
      int[] count = {0};
      b.append("\n  video views and frame rate asks:");
      appendRateViews(a.getWindow().getDecorView(), b, 0, count);
      if (count[0] == 0) b.append(" none");
    }
    mark(b.toString());
  }

  private static void appendRateViews (android.view.View v, StringBuilder b, int depth, int[] count) {
    if (count[0] >= 20) return;
    boolean video = v instanceof android.view.TextureView || v instanceof android.view.SurfaceView;
    float asked = Float.NaN;
    if (Build.VERSION.SDK_INT >= 35) {
      try { asked = v.getRequestedFrameRate(); } catch (Throwable ignored) { }
    }
    if (video || !Float.isNaN(asked)) {
      count[0]++;
      b.append("\n    ").append(v.getClass().getSimpleName());
      android.view.ViewParent parent = v.getParent();
      if (parent != null) b.append(" in ").append(parent.getClass().getSimpleName());
      b.append(" ").append(v.getWidth()).append('x').append(v.getHeight())
        .append(v.isShown() ? " shown" : " hidden").append(" alpha ").append(v.getAlpha())
        .append(v.getWindowToken() != null ? "" : " detached");
      if (v instanceof android.view.TextureView) b.append(((android.view.TextureView) v).isAvailable() ? ", surface ready" : ", no surface");
      if (!Float.isNaN(asked)) b.append(", asks ").append(asked);
    }
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) appendRateViews(g.getChildAt(i), b, depth + 1, count);
    }
  }

  private static final class RateWatch {
    static volatile int hz;
    private static int candidate, candidateFrames;
    private static float displayHz;
    private static final Handler main = new Handler(Looper.getMainLooper());

    private static long lastVsync;
    private static final long[] intervals = new long[10];
    private static int intervalCount;

    // Diagnostics thread. The rate is the shortest step between the frames of a run in a row: DEADLINE was tried first, but it
    // is the frame's time budget, not the step (121 frames a second were told «30 Hz», 2026-11-08 16:16)
    static void onFrame (android.view.FrameMetrics m) {
      if (Build.VERSION.SDK_INT < 26) return;
      long vsync = m.getMetric(android.view.FrameMetrics.INTENDED_VSYNC_TIMESTAMP);
      long step = lastVsync != 0 ? vsync - lastVsync : 0;
      lastVsync = vsync;
      if (step <= 0 || step > 50_000_000L) { intervalCount = 0; return; } // a pause: a new run
      intervals[intervalCount % intervals.length] = step;
      intervalCount++;
      if (intervalCount < intervals.length) return;
      long shortest = Long.MAX_VALUE;
      for (long i : intervals) shortest = Math.min(shortest, i);
      float rate = 1_000_000_000f / shortest;
      int bucket = rate >= 100 ? 120 : rate >= 75 ? 90 : rate >= 45 ? 60 : rate >= 25 ? 30 : Math.round(rate);
      if (bucket == hz) {
        candidateFrames = 0;
        return;
      }
      if (bucket != candidate) {
        candidate = bucket;
        candidateFrames = 0;
      }
      // a rate is taken after 5 frames in a row, one odd frame says nothing
      if (++candidateFrames < 5) return;
      int was = hz;
      hz = bucket;
      candidateFrames = 0;
      mark("rate: the app is drawn at " + bucket + " Hz" + (was > 0 ? " (was " + was + ")" : "") + ", top " + topScreen);
      if (was > 0 && bucket < was) {
        main.post(() -> markRateHolders("rate went down"));
      } else if (was > 0 && bucket > was) {
        main.post(() -> markRateHolders("rate came back"));
      }
    }

    static void attachDisplay (Application app) {
      if (Build.VERSION.SDK_INT < 17) return;
      try {
        android.hardware.display.DisplayManager dm = (android.hardware.display.DisplayManager) app.getSystemService(Context.DISPLAY_SERVICE);
        android.view.Display d = dm.getDisplay(android.view.Display.DEFAULT_DISPLAY);
        displayHz = d != null ? d.getRefreshRate() : 0;
        dm.registerDisplayListener(new android.hardware.display.DisplayManager.DisplayListener() {
          @Override public void onDisplayAdded (int id) { }
          @Override public void onDisplayRemoved (int id) { }
          @Override public void onDisplayChanged (int id) {
            if (id != android.view.Display.DEFAULT_DISPLAY) return;
            android.view.Display display = dm.getDisplay(id);
            if (display == null) return;
            float now = display.getRefreshRate();
            if (Math.abs(now - displayHz) > 1f) {
              mark("display: now " + Math.round(now) + " Hz for the app (was " + Math.round(displayHz) + ")" + (Build.VERSION.SDK_INT >= 23 ? ", mode " + display.getMode().getModeId() : "") + ", top " + topScreen);
              displayHz = now;
            }
          }
        }, main);
      } catch (Throwable t) {
        mark("display listener failed: " + t);
      }
    }
  }

  private static final class FrameWatch {
    private static final long JANK_NS = 20_000_000L; // missed at least one 60 Hz frame
    private static final java.util.WeakHashMap<Activity, Object> listeners = new java.util.WeakHashMap<>();
    private static int total, janky;
    private static long windowStart, worst;
    private static String worstPhases;

    static void attach (Activity activity) {
      if (Build.VERSION.SDK_INT < 24 || listeners.containsKey(activity)) return;
      android.view.Window.OnFrameMetricsAvailableListener listener = (window, metrics, dropCount) -> onFrame(metrics);
      try {
        activity.getWindow().addOnFrameMetricsAvailableListener(listener, writer);
        listeners.put(activity, listener);
      } catch (Throwable t) {
        mark("frame watch failed: " + t);
      }
    }

    static void detach (Activity activity) {
      if (Build.VERSION.SDK_INT < 24) return;
      Object listener = listeners.remove(activity);
      if (listener != null) {
        try {
          activity.getWindow().removeOnFrameMetricsAvailableListener((android.view.Window.OnFrameMetricsAvailableListener) listener);
        } catch (Throwable ignored) { }
      }
      writer.post(FrameWatch::report);
    }

    // Runs on the diagnostics thread
    private static void onFrame (android.view.FrameMetrics m) {
      if (Build.VERSION.SDK_INT < 24) return;
      long now = SystemClock.uptimeMillis();
      if (now < StartWatch.burstUntil) {
        // every frame right after a start: when it was drawn and how long it took
        mark("frame +" + (now - StartWatch.startedAt) + " ms: " + (m.getMetric(android.view.FrameMetrics.TOTAL_DURATION) / 1_000_000L) + " ms" +
          (m.getMetric(android.view.FrameMetrics.FIRST_DRAW_FRAME) == 1 ? " (first)" : "") + ", top " + topScreen);
      }
      if (m.getMetric(android.view.FrameMetrics.FIRST_DRAW_FRAME) == 1) return;
      RateWatch.onFrame(m);
      Tgx101LagBox.onFrame(m, RateWatch.hz);
      if (windowStart == 0) windowStart = now;
      if (now - windowStart >= 1000) report();
      if (windowStart == 0) windowStart = now;
      total++;
      long duration = m.getMetric(android.view.FrameMetrics.TOTAL_DURATION);
      if (duration >= JANK_NS) {
        janky++;
        if (duration > worst) {
          worst = duration;
          worstPhases = "wait " + ms(m, android.view.FrameMetrics.UNKNOWN_DELAY_DURATION) +
            " input " + ms(m, android.view.FrameMetrics.INPUT_HANDLING_DURATION) +
            " anim " + ms(m, android.view.FrameMetrics.ANIMATION_DURATION) +
            " layout " + ms(m, android.view.FrameMetrics.LAYOUT_MEASURE_DURATION) +
            " draw " + ms(m, android.view.FrameMetrics.DRAW_DURATION) +
            " sync " + ms(m, android.view.FrameMetrics.SYNC_DURATION) +
            " gpu " + (ms(m, android.view.FrameMetrics.COMMAND_ISSUE_DURATION) + ms(m, android.view.FrameMetrics.SWAP_BUFFERS_DURATION));
        }
      }
    }

    private static long ms (android.view.FrameMetrics m, int id) {
      return Build.VERSION.SDK_INT >= 24 ? m.getMetric(id) / 1_000_000L : 0;
    }

    private static void report () {
      if (janky > 0) {
        mark("JANK " + janky + "/" + total + " frames ≥20 ms" + (RateWatch.hz > 0 ? " at " + RateWatch.hz + " Hz" : "") + ", worst " + (worst / 1_000_000L) + " ms (" + worstPhases + ")");
      }
      total = janky = 0;
      worst = 0;
      worstPhases = null;
      windowStart = 0;
    }
  }

  // Previous process exits: native crashes, ANRs, low-memory kills

  private static void logExitReasons (Context context) {
    if (Build.VERSION.SDK_INT < 30) {
      return;
    }
    try {
      ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
      List<android.app.ApplicationExitInfo> exits = am.getHistoricalProcessExitReasons(null, 0, 3);
      StringBuilder b = new StringBuilder("Previous exits:");
      SimpleDateFormat format = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.US);
      for (android.app.ApplicationExitInfo exit : exits) {
        b.append("\n  ").append(format.format(new Date(exit.getTimestamp())))
          .append(" reason=").append(exit.getReason())
          .append(" status=").append(exit.getStatus())
          .append(" importance=").append(exit.getImportance())
          .append(" pss=").append(exit.getPss() / 1024).append("MB");
        if (exit.getDescription() != null) {
          b.append(" ").append(exit.getDescription());
        }
      }
      b.append("\n  (reasons: 1 exit self, 2 signaled, 3 low memory, 4 crash, 5 native crash, 6 ANR, 10 user requested, 13 other)");
      mark(b.toString());
    } catch (Throwable t) {
      mark("Previous exits unavailable: " + t);
    }
  }

  private static String[] abis () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      return Build.SUPPORTED_ABIS;
    }
    //noinspection deprecation
    return new String[] {Build.CPU_ABI, Build.CPU_ABI2};
  }

  private static Uri pickDownloadsUri (ContentResolver resolver, String name) {
    if (Build.VERSION.SDK_INT < 29) {
      return null;
    }
    try {
      Uri existing = findDownload(resolver, name);
      if (existing != null) {
        return existing;
      }
      ContentValues values = new ContentValues();
      values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
      values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
      values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
      return resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
    } catch (Throwable t) {
      return null;
    }
  }

  private static Uri findDownload (ContentResolver resolver, String name) {
    if (Build.VERSION.SDK_INT < 29) {
      return null;
    }
    Uri collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
    Cursor cursor = resolver.query(collection, new String[] {MediaStore.MediaColumns._ID},
      MediaStore.MediaColumns.DISPLAY_NAME + " = ?", new String[] {name}, null);
    if (cursor != null) {
      try {
        if (cursor.moveToFirst()) {
          return ContentUris.withAppendedId(collection, cursor.getLong(0));
        }
      } finally {
        cursor.close();
      }
    }
    return null;
  }

  /**
   * (user 2026-12-25 «нужно чтобы новая Т версия их удаляла сама»): journals of earlier «Т» builds could hold dictated
   * text — the first launch of this build removes them, once
   */
  private static void dropOldJournals (Context context) {
    try {
      File done = new File(context.getFilesDir(), "tgx101_journal_cleaned");
      if (done.exists()) {
        return;
      }
      File[] dirs = {Environment.getExternalStorageDirectory(), context.getExternalFilesDir(null), context.getFilesDir()};
      boolean left = false;
      for (String name : new String[] {FILE_NAME, OLD_FILE_NAME}) {
        if (resolver != null) {
          Uri old = findDownload(resolver, name);
          if (old != null) {
            resolver.delete(old, null, null);
            left |= findDownload(resolver, name) != null;
          }
        }
        for (File dir : dirs) {
          File old = dir != null ? new File(dir, name) : null;
          if (old != null && old.exists()) {
            left |= !old.delete();
          }
        }
      }
      if (!left) {
        new FileOutputStream(done).close();
      }
    } catch (Throwable ignored) { }
  }

  private static File pickFile (Context context) {
    File root = Environment.getExternalStorageDirectory();
    File candidate = new File(root, FILE_NAME);
    if (canWrite(candidate)) {
      return candidate;
    }
    File dir = context.getExternalFilesDir(null);
    if (dir != null) {
      candidate = new File(dir, FILE_NAME);
      if (canWrite(candidate)) {
        return candidate;
      }
    }
    return new File(context.getFilesDir(), FILE_NAME);
  }

  private static boolean canWrite (File candidate) {
    try {
      new FileOutputStream(candidate, true).close();
      return true;
    } catch (Throwable t) {
      return false;
    }
  }

  private static long currentSize () {
    if (uri != null) {
      ParcelFileDescriptor fd = null;
      try {
        fd = resolver.openFileDescriptor(uri, "r");
        return fd != null ? fd.getStatSize() : 0;
      } catch (Throwable t) {
        return 0;
      } finally {
        if (fd != null) {
          try { fd.close(); } catch (Throwable ignored) { }
        }
      }
    }
    return file != null ? file.length() : 0;
  }

  /** Keeps the current part below MAX_SIZE: current → -old (replacing the previous -old), new empty current */
  private static void rotate () {
    try {
      if (uri != null) {
        Uri old = findDownload(resolver, OLD_FILE_NAME);
        if (old != null) {
          resolver.delete(old, null, null);
        }
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, OLD_FILE_NAME);
        resolver.update(uri, values, null, null);
        Uri fresh = pickDownloadsUri(resolver, FILE_NAME);
        if (fresh != null) {
          uri = fresh;
        }
      } else if (file != null) {
        File old = new File(file.getParentFile(), OLD_FILE_NAME);
        //noinspection ResultOfMethodCallIgnored
        old.delete();
        //noinspection ResultOfMethodCallIgnored
        file.renameTo(old);
      }
    } catch (Throwable ignored) { }
    size = currentSize();
  }

  private static synchronized void flush () {
    String text;
    synchronized (pending) {
      if (pending.length() == 0) return;
      text = pending.toString();
      pending.setLength(0);
    }
    if (size > MAX_SIZE) {
      rotate();
    }
    byte[] bytes = text.getBytes(Charset.forName("UTF-8"));
    // No try-with-resources: AutoCloseable is missing before Android 4.4
    OutputStream out = null;
    try {
      if (uri != null) {
        out = resolver.openOutputStream(uri, "wa");
        if (out == null) return;
        out.write(bytes);
        out.flush();
      } else {
        FileOutputStream fileOut = new FileOutputStream(file, true);
        out = fileOut;
        fileOut.write(bytes);
        fileOut.getFD().sync(); // survive an immediate native crash
      }
      size += bytes.length;
    } catch (Throwable ignored) {
    } finally {
      if (out != null) {
        try { out.close(); } catch (Throwable ignored) { }
      }
    }
  }

  private static void dumpSystemLog () {
    try {
      Process process = Runtime.getRuntime().exec(new String[] {"logcat", "-d", "-v", "time", "-t", "2000"});
      StringBuilder b = new StringBuilder("--- System log (includes the previous launch) ---\n");
      BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
      try {
        String line;
        while ((line = reader.readLine()) != null) {
          // Only crash and native loading lines: the app's own log may contain personal data (contacts)
          if (line.contains("AndroidRuntime") || line.contains("FATAL") || line.contains("libc") || line.contains("DEBUG") ||
            line.contains("linker") || line.contains("dalvikvm") || line.contains("ReLinker") || line.contains("UnsatisfiedLink") ||
            line.contains("Loaded lib") || (line.contains("tgx") && line.contains("Loaded ")) ||
            // TGx101 (video call crash 2026-10-18 17:15: a native «check failed» after a Java exception the log never had):
            // what webrtc / JNI say right before such an abort
            line.contains("Check failed") || line.contains("JNI DETECTED") || line.contains("System.err") ||
            line.contains("/rtc") || line.contains("webrtc") || line.contains("tgcalls") || line.contains("Fatal error in")) {
            b.append(line).append('\n');
          }
        }
      } finally {
        reader.close();
      }
      b.append("--- end of system log ---");
      mark(b.toString());
    } catch (Throwable t) {
      mark("System log unavailable: " + t);
    }
  }

  /** TGx101: PowerManager.isInteractive() exists from Android 4.4W (API 20) — on Android 4.1–4.4 it crashed
   *  (NoSuchMethodError in onPause, user's log 2026-10-06); older systems have isScreenOn() */
  @SuppressWarnings("deprecation")
  public static boolean isInteractive (@androidx.annotation.Nullable android.os.PowerManager pm) {
    if (pm == null) return true;
    return android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT_WATCH ? pm.isInteractive() : pm.isScreenOn();
  }
}
