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
package org.thunderdog.challegram.core;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.tool.UI;

/**
 * Translations of TGx101's own strings.
 *
 * Telegram's cloud language packs don't know the mod's keys, so without this every mod
 * string would stay English. They are files assets/tgx101/strings-<lang>.properties, Russian too:
 * as code (a map filled with 3100 calls) it stood the start of an Android 4 phone for seconds, which
 * checks and runs such a class whole at the first text on the screen. English (res/values/strings.xml) is used for
 * a language without a file and for a key a file doesn't have.
 */
final class Tgx101Strings {
  /**
   * The mod string in the app language, from
   * assets/tgx101/strings-<lang>.properties (key = the string's name in strings.xml).
   * Null when there is no text for this language, and then English is shown.
   */
  static @Nullable String localized (@Nullable TdApi.LanguagePackInfo languagePackInfo, int resId) {
    return languagePackInfo != null ? localized(languagePackInfo, Lang.getResourceEntryName(resId)) : null;
  }

  static @Nullable String localized (@Nullable TdApi.LanguagePackInfo languagePackInfo, String key) {
    if (languagePackInfo == null) {
      return null;
    }
    HashMap<String, String> pack = isRussian(languagePackInfo) ? load("ru") : pack(languagePackInfo.id);
    if (pack == null) pack = pack(languagePackInfo.baseLanguagePackId);
    if (pack == null) pack = pack(languagePackInfo.pluralCode);
    if (pack == null) {
      return null;
    }
    String text = pack.get(key);
    return text != null && !text.isEmpty() ? text : null;
  }

  private static final HashMap<String, HashMap<String, String>> PACKS = new HashMap<>();
  private static final HashMap<String, String> NO_PACK = new HashMap<>();

  /** The translation file for a language code such as "uk", "uk-ua" or "pt_br", loaded once; null if the app has none. */
  private static @Nullable HashMap<String, String> pack (@Nullable String code) {
    if (code == null || code.isEmpty()) {
      return null;
    }
    String lang = code.toLowerCase(Locale.US).replace('_', '-');
    int dash = lang.indexOf('-');
    String base = dash > 0 ? lang.substring(0, dash) : lang;
    HashMap<String, String> p = load(lang);
    if (p == null && dash > 0) p = load(base);
    return p;
  }

  private static @Nullable HashMap<String, String> load (String lang) {
    synchronized (PACKS) {
      HashMap<String, String> p = PACKS.get(lang);
      if (p == null) {
        p = NO_PACK;
        InputStream in = null;
        try {
          in = UI.getResources().getAssets().open("tgx101/strings-" + lang + ".properties");
          p = parse(readText(in));
        } catch (Throwable ignored) {
          // no file for this language: English
        } finally {
          if (in != null) {
            try { in.close(); } catch (Throwable ignored) { }
          }
        }
        PACKS.put(lang, p);
      }
      return p != NO_PACK ? p : null;
    }
  }

  private static String readText (InputStream in) throws IOException {
    byte[] data = new byte[Math.max(in.available(), 16 * 1024)];
    int size = 0, count;
    while ((count = in.read(data, size, data.length - size)) != -1) {
      size += count;
      if (size == data.length) data = Arrays.copyOf(data, size + size / 2);
    }
    return new String(data, 0, size, "UTF-8");
  }

  /** key=text, one in a line; «\n» is a new line, «\» with u and four digits a character by its code, another character after «\» is itself; # starts a comment. The whole file
   *  is one text cut into pieces: java.util.Properties goes through it a character at a time, long on an old phone */
  static HashMap<String, String> parse (String file) {
    HashMap<String, String> pack = new HashMap<>(8192);
    final int length = file.length();
    for (int start = 0; start < length; ) {
      int end = file.indexOf('\n', start);
      if (end == -1) end = length;
      int split = file.indexOf('=', start);
      if (split > start && split < end && file.charAt(start) != '#') {
        String text = file.substring(split + 1, end);
        pack.put(file.substring(start, split), text.indexOf('\\') == -1 ? text : unescape(text));
      }
      start = end + 1;
    }
    return pack;
  }

  private static String unescape (String text) {
    StringBuilder b = new StringBuilder(text.length());
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c == '\\' && i + 1 < text.length()) {
        c = text.charAt(++i);
        if (c == 'n') {
          c = '\n';
        } else if (c == 'u' && i + 4 < text.length()) {
          c = (char) Integer.parseInt(text.substring(i + 1, i + 5), 16);
          i += 4;
        }
      }
      b.append(c);
    }
    return b.toString();
  }

  private static boolean isRussian (@Nullable TdApi.LanguagePackInfo info) {
    return info != null && (startsWithRu(info.id) || startsWithRu(info.baseLanguagePackId) || startsWithRu(info.pluralCode));
  }

  private static boolean startsWithRu (@Nullable String code) {
    return code != null && (code.equals("ru") || code.startsWith("ru-") || code.startsWith("ru_"));
  }
}
