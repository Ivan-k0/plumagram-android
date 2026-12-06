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

import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.tool.UI;

import java.io.File;
import java.util.Map;

/**
 * TGx101 (user 2026-12-06 «можем сохранять позицию в файлах? если я был далеко — вышел — потом открыл файл и место
 * сохранилось»): where a text file or a PDF was left, kept on the phone only, by the file's path and size — a file
 * replaced by another one at the same path starts from the top. The last 300 files are kept.
 */
final class Tgx101FilePlace {
  private Tgx101FilePlace () { }

  private static final int KEEP = 300;

  private static SharedPreferences prefs () {
    return UI.getContext().getSharedPreferences("tgx101_file_place", 0);
  }

  @Nullable
  private static String key (@Nullable String path) {
    if (path == null || path.isEmpty()) return null;
    File file = new File(path);
    return path + "|" + file.length();
  }

  /** the place: two numbers (a text: the character at the top and 0; a PDF: the page and the part of it above the top) */
  static void save (@Nullable String path, float a, float b) {
    String key = key(path);
    if (key == null) return;
    try {
      SharedPreferences p = prefs();
      SharedPreferences.Editor editor = p.edit();
      if (a <= 0 && b <= 0) {
        editor.remove(key); // at the very top: nothing to keep
      } else {
        editor.putString(key, System.currentTimeMillis() + "|" + a + "|" + b);
        Map<String, ?> all = p.getAll();
        if (all.size() >= KEEP) { // the oldest one goes
          String oldest = null;
          long oldestTime = Long.MAX_VALUE;
          for (Map.Entry<String, ?> e : all.entrySet()) {
            if (e.getKey().equals(key) || e.getKey().startsWith("~")) continue;
            long time = parseTime(e.getValue());
            if (time < oldestTime) {
              oldestTime = time;
              oldest = e.getKey();
            }
          }
          if (oldest != null) editor.remove(oldest);
        }
      }
      editor.apply();
    } catch (Throwable ignored) { }
  }

  /** PDF pages dark (user 2026-12-06 «нужен тёмный режим для пдф»): the last choice, before any — as the app's theme */
  static boolean pdfDark () {
    try {
      SharedPreferences p = prefs();
      return p.contains("~pdf_dark") ? p.getBoolean("~pdf_dark", false) : org.thunderdog.challegram.theme.Theme.isDark();
    } catch (Throwable t) {
      return false;
    }
  }

  static void setPdfDark (boolean dark) {
    prefs().edit().putBoolean("~pdf_dark", dark).apply();
  }

  @Nullable
  static float[] load (@Nullable String path) {
    String key = key(path);
    if (key == null) return null;
    try {
      String value = prefs().getString(key, null);
      if (value == null) return null;
      String[] parts = value.split("\\|");
      if (parts.length < 3) return null;
      return new float[] {Float.parseFloat(parts[1]), Float.parseFloat(parts[2])};
    } catch (Throwable t) {
      return null;
    }
  }

  private static long parseTime (Object value) {
    try {
      String s = (String) value;
      return Long.parseLong(s.substring(0, s.indexOf('|')));
    } catch (Throwable t) {
      return 0;
    }
  }
}
