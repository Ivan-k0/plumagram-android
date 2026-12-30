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

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Application;
import android.app.ApplicationExitInfo;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.provider.MediaStore;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * TGx101 (user 2026-12-15 «отчёт о краше был виден сразу… приложение вылетает, а отчёт прислать нельзя»): the report was
 * offered only on the next start, once the main screen was up — a crash at start never got there. Now the crash itself
 * opens this screen, in a process of its own (the app's process is dying, and its startup may be what fails): the report,
 * a button to send it as a file, one to copy it, one to open the app again. A native crash can't be caught: if the app
 * comes to the screen again, the next activity shown opens this with what Android told about it (11+).
 * Nothing of the rest of the app is used here — no TDLib, no settings, no Lang: they may be what crashes.
 */
public class Tgx101CrashScreen extends Activity {
  private static final String PROCESS_SUFFIX = ":crash";
  private static final String PREFS = "tgx101", KEY_SEEN = "crash_report_seen";
  // the two processes don't share settings (each keeps its own copy, and writes it whole): marks are files
  public static final String MARK_SHOWN = "shown", MARK_SENT = "sent", MARK_OFFER_IN_APP = "offer-in-app";
  private static final String EXTRA_REPORT_FILE = "report_file", EXTRA_WHEN = "when";
  public static final String LAST_REPORT = "last-crash.txt";

  // ---------------------------------------------------------------------------------------------------------------
  // In the app's own process

  private static Context appContext;
  private static int startedActivities, createdActivities;
  private static boolean nativeChecked;

  /** from BaseApplication.attachBaseContext, before the journal's handler: the innermost handler, in place of Android's */
  public static void install (Context context) {
    appContext = context;
    final Thread.UncaughtExceptionHandler system = Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
      boolean shown = false;
      try {
        shown = onCrash(thread, error);
      } catch (Throwable ignored) {
        // the crash screen must never hide the crash
      }
      if (shown) {
        Process.killProcess(Process.myPid());
        System.exit(10);
      } else if (system != null) {
        system.uncaughtException(thread, error);
      }
    });
  }

  /** from BaseApplication.onCreate: whether an activity is on screen (a crash in the background opens nothing) */
  public static void track (Application application) {
    application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
      @Override public void onActivityCreated (Activity activity, Bundle state) { createdActivities++; }
      @Override public void onActivityStarted (Activity activity) { startedActivities++; }
      @Override public void onActivityResumed (Activity activity) {
        if (!nativeChecked) {
          nativeChecked = true;
          try {
            checkNativeCrash(activity);
          } catch (Throwable ignored) { }
        }
      }
      @Override public void onActivityPaused (Activity activity) { }
      @Override public void onActivityStopped (Activity activity) { startedActivities = Math.max(0, startedActivities - 1); }
      @Override public void onActivitySaveInstanceState (Activity activity, Bundle state) { }
      @Override public void onActivityDestroyed (Activity activity) { createdActivities = Math.max(0, createdActivities - 1); }
    });
  }

  public static boolean isCrashProcess (Context context) {
    String name = null;
    if (Build.VERSION.SDK_INT >= 28) {
      name = Application.getProcessName();
    } else {
      try (InputStream in = new FileInputStream("/proc/self/cmdline")) {
        byte[] buf = new byte[256];
        int n = in.read(buf);
        int end = 0;
        while (end < n && buf[end] != 0) end++;
        name = new String(buf, 0, end, Charset.forName("UTF-8"));
      } catch (Throwable ignored) { }
    }
    return name != null && name.endsWith(PROCESS_SUFFIX);
  }

  private static SharedPreferences prefs (Context context) {
    return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  private static String header () {
    return "PlumaGram " + BuildConfig.VERSION_NAME + " (" + BuildConfig.COMMIT + ")"
      + "\nDevice: " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")";
  }

  public static File reportDir (Context context) {
    File dir = new File(context.getFilesDir(), "crash_reports");
    //noinspection ResultOfMethodCallIgnored
    dir.mkdirs();
    return dir;
  }

  private static boolean onCrash (Thread thread, Throwable error) throws Exception {
    Context context = appContext;
    if (context == null) return false;
    StringWriter trace = new StringWriter();
    error.printStackTrace(new PrintWriter(trace));
    long now = System.currentTimeMillis();
    String report = header()
      + "\nCrashed: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date(now))
      + "\nThread: " + thread.getName()
      + "\n\n" + trace;
    File file = new File(reportDir(context), LAST_REPORT);
    try (OutputStream out = new FileOutputStream(file)) {
      out.write(report.getBytes(Charset.forName("UTF-8")));
    }
    // (user 2026-12-15, Huawei Y Max, Android 8: «окна по-прежнему нет, запускается на секунду и вылетает») a crash while
    // the first screen is still being made comes before it is started: an activity being created counts too
    if (startedActivities <= 0 && createdActivities <= 0) return false; // in the background: the next start offers it
    Intent intent = new Intent(context, Tgx101CrashScreen.class)
      .putExtra(EXTRA_REPORT_FILE, file.getAbsolutePath())
      .putExtra(EXTRA_WHEN, now)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
    context.startActivity(intent);
    return true;
  }

  /** Android 11+: the last run died in native code, or hung, and nobody was shown it — show it now */
  private static void checkNativeCrash (Activity activity) {
    if (Build.VERSION.SDK_INT < 30) return;
    SharedPreferences prefs = prefs(activity);
    long seen = prefs.getLong(KEY_SEEN, 0);
    if (seen == 0) return; // the in-app offer sets it on its first start: older crashes aren't news
    long since = Math.max(seen, readMark(activity, MARK_SHOWN));
    ActivityManager am = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
    List<ApplicationExitInfo> exits = am != null ? am.getHistoricalProcessExitReasons(null, 0, 3) : null;
    if (exits == null) return;
    for (ApplicationExitInfo exit : exits) {
      if (exit.getTimestamp() <= since) break;
      if (exit.getProcessName() != null && exit.getProcessName().endsWith(PROCESS_SUFFIX)) continue;
      if (exit.getReason() == ApplicationExitInfo.REASON_CRASH_NATIVE || exit.getReason() == ApplicationExitInfo.REASON_ANR) {
        File local = new File(reportDir(activity), LAST_REPORT);
        if (exit.getReason() == ApplicationExitInfo.REASON_CRASH_NATIVE || local.lastModified() < exit.getTimestamp() - 5000) {
          String report = header()
            + "\nCrashed: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date(exit.getTimestamp()))
            + "\nExit: reason " + exit.getReason() + " status " + exit.getStatus()
            + "\n" + exit.getDescription()
            + nativeTrace(exit)
            + org.thunderdog.challegram.service.Tgx101CrashReport.nativePlace(exit)
            + org.thunderdog.challegram.service.Tgx101CrashReport.crashLog(exit);
          File file = new File(reportDir(activity), "last-native.txt");
          try (OutputStream out = new FileOutputStream(file)) {
            out.write(report.getBytes(Charset.forName("UTF-8")));
          } catch (Throwable t) {
            return;
          }
          activity.startActivity(new Intent(activity, Tgx101CrashScreen.class)
            .putExtra(EXTRA_REPORT_FILE, file.getAbsolutePath())
            .putExtra(EXTRA_WHEN, exit.getTimestamp())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
        return;
      }
    }
  }

  /** the readable runs of a native crash's trace (on 12+ a binary tombstone), like `strings` */
  private static String nativeTrace (ApplicationExitInfo exit) {
    if (Build.VERSION.SDK_INT < 30) return "";
    try (InputStream in = exit.getTraceInputStream()) {
      if (in == null) return "";
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[16 * 1024];
      int n;
      while ((n = in.read(buf)) != -1 && out.size() < 1024 * 1024) out.write(buf, 0, n);
      byte[] raw = out.toByteArray();
      StringBuilder b = new StringBuilder("\n\n");
      StringBuilder run = new StringBuilder();
      int kept = 0;
      for (int i = 0; i <= raw.length && kept < 200; i++) {
        int ch = i < raw.length ? raw[i] & 0xff : 0;
        if (ch >= 0x20 && ch < 0x7f) {
          run.append((char) ch);
          continue;
        }
        if (run.length() >= 6) {
          b.append(run.toString().trim()).append('\n');
          kept++;
        }
        run.setLength(0);
      }
      return kept > 0 ? b.toString() : "";
    } catch (Throwable ignored) {
      return "";
    }
  }

  // ---------------------------------------------------------------------------------------------------------------
  // The screen, in the «:crash» process

  private String report = "";
  private long when;
  private boolean ru;
  private boolean dark;

  @Override
  protected void onCreate (Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    String lang = Locale.getDefault().getLanguage();
    ru = "ru".equals(lang) || "uk".equals(lang) || "be".equals(lang) || "kk".equals(lang);
    dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    when = getIntent().getLongExtra(EXTRA_WHEN, System.currentTimeMillis());
    String path = getIntent().getStringExtra(EXTRA_REPORT_FILE);
    try {
      if (path != null) report = readAll(new FileInputStream(path), 2 * 1024 * 1024);
    } catch (Throwable t) {
      report = header() + "\n\n(the report could not be read: " + t + ")";
    }
    writeMark(this, MARK_SHOWN, Math.max(when, readMark(this, MARK_SHOWN)));
    setContentView(buildView());
  }

  private int dp (float value) {
    return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
  }

  private View buildView () {
    final int bg = dark ? 0xff17181c : 0xfff1f2f5;
    final int card = dark ? 0xff23252b : 0xffffffff;
    final int text = dark ? 0xffeceef2 : 0xff16181d;
    final int hint = dark ? 0xff9aa0aa : 0xff6b7280;
    final int accent = 0xff3d8af7;
    if (Build.VERSION.SDK_INT >= 21) {
      getWindow().setStatusBarColor(bg);
      getWindow().setNavigationBarColor(bg);
      if (Build.VERSION.SDK_INT >= 23 && !dark) {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
      }
    }

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(bg);
    root.setFitsSystemWindows(true);
    root.setPadding(dp(20), dp(24), dp(20), dp(16));

    TextView title = new TextView(this);
    title.setText(ru ? "PlumaGram закрылся с ошибкой" : "PlumaGram closed with an error");
    title.setTextColor(text);
    title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
    title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    root.addView(title);

    TextView sub = new TextView(this);
    sub.setText(ru
      ? "Отправьте отчёт разработчику — это поможет исправить ошибку. Сообщений и контактов в отчёте нет."
      : "Send the report to the developer — it helps to fix the error. There are no messages or contacts in it.");
    sub.setTextColor(hint);
    sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
    sub.setPadding(0, dp(8), 0, dp(16));
    root.addView(sub);

    ScrollView scroll = new ScrollView(this);
    GradientDrawable cardBg = new GradientDrawable();
    cardBg.setColor(card);
    cardBg.setCornerRadius(dp(14));
    scroll.setBackgroundDrawable(cardBg);
    TextView body = new TextView(this);
    body.setText(report.length() > 60_000 ? report.substring(0, 60_000) + "\n…" : report);
    body.setTextColor(text);
    body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
    body.setTypeface(Typeface.MONOSPACE);
    body.setTextIsSelectable(true);
    body.setPadding(dp(12), dp(12), dp(12), dp(12));
    scroll.addView(body);
    root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

    root.addView(button(ru ? "Отправить отчёт" : "Send the report", accent, Color.WHITE, v -> send()), buttonParams(dp(16)));
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);
    LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, dp(48), 1f);
    row.addView(button(ru ? "Скопировать" : "Copy", card, accent, v -> copy()), half);
    LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, dp(48), 1f);
    half2.leftMargin = dp(10);
    row.addView(button(ru ? "Открыть PlumaGram" : "Open PlumaGram", card, accent, v -> reopen()), half2);
    root.addView(row, buttonParams(dp(10)));
    return root;
  }

  private LinearLayout.LayoutParams buttonParams (int top) {
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
    params.topMargin = top;
    return params;
  }

  private TextView button (String label, int color, int textColor, View.OnClickListener listener) {
    TextView b = new TextView(this);
    b.setText(label);
    b.setGravity(Gravity.CENTER);
    b.setTextColor(textColor);
    b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
    b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    b.setSingleLine(true);
    GradientDrawable shape = new GradientDrawable();
    shape.setColor(color);
    shape.setCornerRadius(dp(12));
    b.setBackgroundDrawable(shape);
    b.setOnClickListener(listener);
    return b;
  }

  private void markSeen () {
    writeMark(this, MARK_SENT, Math.max(when, readMark(this, MARK_SENT)));
  }

  public static long readMark (Context context, String name) {
    try {
      return Long.parseLong(readAll(new FileInputStream(new File(reportDir(context), name)), 64).trim());
    } catch (Throwable t) {
      return 0;
    }
  }

  public static void writeMark (Context context, String name, long value) {
    try (OutputStream out = new FileOutputStream(new File(reportDir(context), name))) {
      out.write(String.valueOf(value).getBytes(Charset.forName("UTF-8")));
    } catch (Throwable ignored) { }
  }

  /** the report as one .txt file in Download (a file Telegram takes whole, not cut into 4096-letter messages) */
  private void send () {
    String full = report;
    if (BuildConfig.TGX101_DIAG) {
      String journal = journalTail(200 * 1024);
      if (journal != null) full = report + "\n\n----- journal, the last lines -----\n" + journal;
    }
    String name = "PlumaGram-" + BuildConfig.VERSION_NAME + "-crash-" + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date(when)) + ".txt";
    Uri uri = null;
    try {
      uri = saveToDownloads(name, full);
    } catch (Throwable ignored) { }
    Intent share = new Intent(Intent.ACTION_SEND);
    if (uri != null) {
      share.setType("text/plain");
      share.putExtra(Intent.EXTRA_STREAM, uri);
      share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      if (Build.VERSION.SDK_INT >= 16) share.setClipData(ClipData.newRawUri(name, uri));
    } else {
      share.setType("text/plain");
      share.putExtra(Intent.EXTRA_TEXT, report.length() > 30_000 ? report.substring(0, 30_000) : report);
    }
    share.putExtra(Intent.EXTRA_SUBJECT, name);
    try {
      startActivity(Intent.createChooser(share, ru ? "Отправить отчёт" : "Send the report"));
      markSeen();
      if (uri != null) toast(ru ? "Отчёт сохранён в «Загрузки»: " + name : "The report is saved to Downloads: " + name);
    } catch (Throwable t) {
      toast(String.valueOf(t));
    }
  }

  private Uri saveToDownloads (String name, String content) throws Exception {
    byte[] bytes = content.getBytes(Charset.forName("UTF-8"));
    if (Build.VERSION.SDK_INT >= 29) {
      // a file of Android's media store: shared by Android itself, whatever state the app's own process is in
      ContentResolver resolver = getContentResolver();
      ContentValues values = new ContentValues();
      values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
      values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
      values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
      Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
      if (uri == null) return null;
      try (OutputStream out = resolver.openOutputStream(uri)) {
        if (out == null) return null;
        out.write(bytes);
      }
      return uri;
    }
    File dir = new File(getFilesDir(), "logs");
    //noinspection ResultOfMethodCallIgnored
    dir.mkdirs();
    File file = new File(dir, name);
    try (OutputStream out = new FileOutputStream(file)) {
      out.write(bytes);
    }
    return androidx.core.content.FileProvider.getUriForFile(this, BuildConfig.APPLICATION_ID + ".provider", file);
  }

  /** the end of the journal (test builds), found where Tgx101Diag writes it */
  private String journalTail (int maxBytes) {
    String name = ("com.plumagram.app".equals(BuildConfig.APPLICATION_ID) ? "PlumaGram" : "PlumaGram-T") + "-diagnostics.txt";
    try {
      if (Build.VERSION.SDK_INT >= 29) {
        ContentResolver resolver = getContentResolver();
        try (Cursor c = resolver.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, new String[] {MediaStore.MediaColumns._ID},
          MediaStore.MediaColumns.DISPLAY_NAME + "=?", new String[] {name}, null)) {
          if (c != null && c.moveToFirst()) {
            Uri uri = android.content.ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, c.getLong(0));
            try (ParcelFileDescriptor pfd = resolver.openFileDescriptor(uri, "r")) {
              if (pfd != null) return tail(new FileInputStream(pfd.getFileDescriptor()), maxBytes);
            }
          }
        }
      }
      File[] candidates = {
        new File(Environment.getExternalStorageDirectory(), name),
        getExternalFilesDir(null) != null ? new File(getExternalFilesDir(null), name) : null,
        new File(getFilesDir(), name)
      };
      for (File f : candidates) {
        if (f != null && f.canRead() && f.length() > 0) return tail(new FileInputStream(f), maxBytes);
      }
    } catch (Throwable ignored) { }
    return null;
  }

  private static String tail (FileInputStream in, int maxBytes) throws Exception {
    try {
      long size = in.getChannel().size();
      if (size > maxBytes) in.getChannel().position(size - maxBytes);
      String s = readAll(in, maxBytes);
      int nl = size > maxBytes ? s.indexOf('\n') : -1;
      return nl >= 0 ? s.substring(nl + 1) : s;
    } finally {
      in.close();
    }
  }

  private void copy () {
    try {
      ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
      clipboard.setPrimaryClip(ClipData.newPlainText("PlumaGram crash", report.length() > 100_000 ? report.substring(0, 100_000) : report));
      toast(ru ? "Отчёт скопирован" : "The report is copied");
    } catch (Throwable t) {
      toast(String.valueOf(t));
    }
  }

  /** the app again; the report not sent here is offered there once the chats are up (through its own chat picker) */
  private void reopen () {
    writeMark(this, MARK_OFFER_IN_APP, when);
    Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
    if (launch != null) {
      launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
      startActivity(launch);
    }
    finish();
  }

  private void toast (String text) {
    Toast.makeText(this, text, Toast.LENGTH_LONG).show();
  }

  private static String readAll (InputStream in, int max) throws Exception {
    try {
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[16 * 1024];
      int n;
      while ((n = in.read(buf)) != -1 && out.size() < max) out.write(buf, 0, n);
      return out.toString("UTF-8");
    } finally {
      in.close();
    }
  }
}
