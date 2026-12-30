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
package org.thunderdog.challegram.service;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.tool.Intents;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;

/**
 * TGx101 (user 2026-10-19 «отчёт о вылете — это хорошо»): crashes on other people's phones can't be found without their
 * text, and the app's own crash file is out of their reach. On the next start after a crash — every build, not only the
 * test one — the app says it closed with an error and offers to send the report (the crash file, or what Android tells
 * about a native crash on 11+), through the share sheet: to the developer in Telegram or anywhere else
 */
public final class Tgx101CrashReport {
  private Tgx101CrashReport () { }

  private static final String PREFS = "tgx101", KEY_SEEN = "crash_report_seen";
  private static final int MAX_TEXT = 30_000;

  private static SharedPreferences prefs (Context context) {
    return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  /** after the main screen is up: if the last run ended with a crash nobody has been asked about yet, ask */
  public static void checkAndOffer (ViewController<?> c) {
    Context context = c.context();
    try {
      long seen = prefs(context).getLong(KEY_SEEN, 0);
      if (seen == 0) { // the first start with this feature: older crashes aren't news
        prefs(context).edit().putLong(KEY_SEEN, System.currentTimeMillis()).apply();
        return;
      }
      String report = null;
      long when = 0;
      // the crash screen's own report (written even when the crash came before the app's crash file could be)
      File own = new File(org.thunderdog.challegram.Tgx101CrashScreen.reportDir(context), org.thunderdog.challegram.Tgx101CrashScreen.LAST_REPORT);
      if (own.exists() && own.lastModified() > seen) {
        report = read(own, false);
        when = own.lastModified();
      }
      File crash = report == null ? newestCrashFile() : null;
      if (crash != null && crash.lastModified() > seen) {
        report = read(crash, true);
        when = crash.lastModified();
      }
      if (report == null && Build.VERSION.SDK_INT >= 30) {
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        List<ApplicationExitInfo> exits = am != null ? am.getHistoricalProcessExitReasons(null, 0, 3) : null;
        if (exits != null) {
          for (ApplicationExitInfo exit : exits) {
            if (exit.getTimestamp() <= seen) break;
            if (exit.getReason() == ApplicationExitInfo.REASON_CRASH_NATIVE || exit.getReason() == ApplicationExitInfo.REASON_CRASH || exit.getReason() == ApplicationExitInfo.REASON_ANR) {
              report = header() + "\nExit: reason " + exit.getReason() + " status " + exit.getStatus() + " at " + exit.getTimestamp()
                + "\n" + exit.getDescription() + trace(exit) + nativePlace(exit) + crashLog(exit);
              when = exit.getTimestamp();
              break;
            }
          }
        }
      }
      if (report == null && Build.VERSION.SDK_INT < 30) { // the system tells nothing at all: only what we wrote ourselves
        File fell = nativeFile(context);
        if (fell.exists() && fell.lastModified() > seen) {
          report = read(fell, true);
          when = fell.lastModified();
        }
      }
      if (report == null) return;
      prefs(context).edit().putLong(KEY_SEEN, Math.max(when, System.currentTimeMillis())).apply();
      // (user 2026-12-15) the crash screen showed it at once: sent from there — nothing to ask; shown and not sent — asked
      // here only if «Open PlumaGram» was its answer (to send through the app's own chat picker)
      long sent = org.thunderdog.challegram.Tgx101CrashScreen.readMark(context, org.thunderdog.challegram.Tgx101CrashScreen.MARK_SENT);
      long shown = org.thunderdog.challegram.Tgx101CrashScreen.readMark(context, org.thunderdog.challegram.Tgx101CrashScreen.MARK_SHOWN);
      long offer = org.thunderdog.challegram.Tgx101CrashScreen.readMark(context, org.thunderdog.challegram.Tgx101CrashScreen.MARK_OFFER_IN_APP);
      org.thunderdog.challegram.Tgx101CrashScreen.writeMark(context, org.thunderdog.challegram.Tgx101CrashScreen.MARK_OFFER_IN_APP, 0);
      long slack = 10_000; // the screen's time is the crash's, the files' a moment later
      if (sent != 0 && when <= sent + slack) return;
      if (shown != 0 && when <= shown + slack && offer == 0) return;
      final String text = report.length() > MAX_TEXT ? report.substring(0, MAX_TEXT) + "\n…" : report;
      c.showOptions(Lang.getString(R.string.Tgx101CrashReportTitle),
        new int[] {R.id.btn_share, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.Tgx101CrashReportSend), Lang.getString(R.string.Tgx101CrashReportSkip)},
        new int[] {ViewController.OptionColor.BLUE, ViewController.OptionColor.NORMAL},
        new int[] {R.drawable.baseline_share_arrow_24, R.drawable.baseline_cancel_24}, (v, id) -> {
          if (id == R.id.btn_share) share(c, text);
          return true;
        });
    } catch (Throwable ignored) {
      // the report must never be a crash of its own
    }
  }

  /**
   * TGx101 (user 2026-12-04 «в списке приложений я не вижу PlumaGram»): the system sheet opened from inside the app
   * leaves PlumaGram out (2026-11-20, picking it restarted the app over itself), and a report sent as text came cut into
   * 4096-letter messages, forwarded later in pieces. The report goes as one .txt file through the app's own chat picker;
   * the system sheet stays the way out if that fails
   */
  private static void share (ViewController<?> c, String text) {
    try {
      File dir = new File(c.context().getCacheDir(), "crash_reports");
      if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("no dir");
      File file = new File(dir, "PlumaGram-" + BuildConfig.VERSION_NAME + "-crash-" + new java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm", java.util.Locale.US).format(new java.util.Date()) + ".txt");
      try (java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
        out.write(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
      }
      org.thunderdog.challegram.ui.ShareController share = new org.thunderdog.challegram.ui.ShareController(c.context(), c.tdlib());
      share.setArguments(new org.thunderdog.challegram.ui.ShareController.Args(file, "text/plain"));
      share.show();
    } catch (Throwable t) {
      Intents.shareText(text);
    }
  }

  private static String header () {
    return "PlumaGram " + BuildConfig.VERSION_NAME + " (" + BuildConfig.COMMIT + ")"
      + "\nDevice: " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")";
  }

  private static @Nullable File newestCrashFile () {
    File dir = Log.getLogDir();
    File[] files = dir != null ? dir.listFiles((d, name) -> name.startsWith("crash.") && name.endsWith(".log")) : null;
    File newest = null;
    if (files != null) {
      for (File f : files) if (newest == null || f.lastModified() > newest.lastModified()) newest = f;
    }
    return newest;
  }

  private static String read (File f, boolean withHeader) throws Exception {
    try (InputStream in = new FileInputStream(f)) {
      return (withHeader ? header() + "\n\n" : "") + readAll(in);
    }
  }

  private static File nativeFile (Context context) {
    return new File(org.thunderdog.challegram.Tgx101CrashScreen.reportDir(context), "native-place.txt");
  }

  /**
   * TGx101 (2026-12-30, the same Redmi Note 8 Pro again, and {@link #crashLog} came empty): the app itself writes down where
   * its native code falls — jni/tgx101_crash.cpp. The addresses are offsets in the library's file (in the apk's, where the
   * library is loaded from it)
   */
  public static void recordNativeCrashes (Context context) {
    try {
      org.thunderdog.challegram.N.tgx101RecordCrashes(nativeFile(context).getAbsolutePath());
    } catch (Throwable t) {
      Log.i("Can't record native crashes", t);
    }
  }

  /** what the app wrote as this very run was falling, or empty */
  public static String nativePlace (ApplicationExitInfo exit) {
    if (Build.VERSION.SDK_INT < 30 || exit.getReason() != ApplicationExitInfo.REASON_CRASH_NATIVE) return "";
    try {
      File file = nativeFile(org.thunderdog.challegram.unsorted.AppContext.get());
      String text = file.exists() ? read(file, false) : "";
      return text.startsWith("pid: " + exit.getPid() + ",") ? "\n\n" + text : "";
    } catch (Throwable ignored) {
      return "";
    }
  }

  /**
   * TGx101 (2026-12-26, a Redmi Note 8 Pro, Android 11: «reason 5 status 6» and nothing else): before Android 12 the system
   * gives no trace of a native crash. Its stack still lies in the system's crash log, where an app may read its own lines
   * @return that stack, without the registers; empty on Android 12+, where the trace has it
   */
  public static String crashLog (ApplicationExitInfo exit) {
    if (Build.VERSION.SDK_INT != 30 || exit.getReason() != ApplicationExitInfo.REASON_CRASH_NATIVE) return "";
    Process process = null;
    try {
      process = new ProcessBuilder("logcat", "-d", "-b", "crash", "-v", "threadtime", "-t", "400").redirectErrorStream(true).start();
      StringBuilder b = new StringBuilder();
      String pid = "pid: " + exit.getPid() + ",";
      boolean ours = false;
      int kept = 0;
      try (java.io.BufferedReader in = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
        String line;
        while ((line = in.readLine()) != null) {
          int at = line.indexOf(" DEBUG");
          int from = at != -1 ? line.indexOf(": ", at) : -1;
          if (from == -1) continue;
          String text = line.substring(from + 2);
          if (text.startsWith("*** ***")) { // the next crash
            ours = false;
          } else if (text.startsWith("pid: ")) {
            ours = text.startsWith(pid);
            if (ours) { // the newest of the same number
              b.setLength(0);
              kept = 0;
            }
          }
          String t = text.trim();
          if (ours && kept < 80 && (t.startsWith("pid: ") || t.startsWith("signal ") || t.startsWith("Abort message") || t.startsWith("Cause") || t.startsWith("#"))) {
            b.append(t).append('\n');
            kept++;
          }
        }
      }
      return b.length() > 0 ? "\n\n" + b : "";
    } catch (Throwable ignored) {
      return "";
    } finally {
      if (process != null) process.destroy();
    }
  }

  private static String trace (ApplicationExitInfo exit) {
    if (Build.VERSION.SDK_INT < 30) return "";
    try (InputStream in = exit.getTraceInputStream()) {
      if (in == null) return "";
      java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      byte[] buf = new byte[16 * 1024];
      int n;
      while ((n = in.read(buf)) != -1 && out.size() < 1024 * 1024) out.write(buf, 0, n);
      byte[] raw = out.toByteArray();
      // TGx101 (4PDA nyan_ame 2026-10-24, «Exit: reason 5 status 11» and nothing else): a native crash's trace is a binary
      // tombstone on Android 12+ — no whole line of it is readable, so all of it was dropped. Like `strings`: the readable
      // runs inside it, keeping the ones that tell where it fell (libraries, functions, the signal, the abort message)
      StringBuilder b = new StringBuilder("\n\n");
      StringBuilder run = new StringBuilder();
      String last = null;
      int kept = 0;
      for (int i = 0; i <= raw.length && kept < 80; i++) {
        int ch = i < raw.length ? raw[i] & 0xff : 0;
        if (ch >= 0x20 && ch < 0x7f) {
          run.append((char) ch);
          continue;
        }
        if (run.length() >= 6) {
          String r = run.toString().trim();
          boolean useful = r.contains(".so") || r.contains(".apk") || r.contains(".oat") || r.contains(".odex") || r.contains("Abort") || r.contains("abort")
            || r.startsWith("SIG") || r.contains("Cause") || r.contains("Thread") || r.contains("Java_") || r.contains("tgx101") || r.contains("challegram") || r.contains("::");
          if (useful && !r.equals(last)) {
            b.append(r).append('\n');
            last = r;
            kept++;
          }
        }
        run.setLength(0);
      }
      return kept > 0 ? b.toString() : "";
    } catch (Throwable ignored) {
      return "";
    }
  }

  private static String readAll (InputStream in) throws Exception {
    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
    byte[] buf = new byte[16 * 1024];
    int n;
    while ((n = in.read(buf)) != -1 && out.size() < MAX_TEXT * 2) out.write(buf, 0, n);
    return out.toString("UTF-8");
  }
}
