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
package org.thunderdog.challegram.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import androidx.annotation.DrawableRes;

import org.json.JSONArray;
import org.json.JSONObject;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.service.Tgx101Tls;
import org.thunderdog.challegram.tool.UI;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * TGx101 (user 2026-12-24, mockup «Поддержка PlumaGram»): the badges of those who supported the app — a feather or a
 * golden bird by the name in the profile, the chats and the messages. Who has one is a public list of account ids in the repository. The whole list is
 * downloaded, when the chats or a profile are opened and at most every six hours: whose profile it was never leaves the phone.
 */
public final class Tgx101Badges {
  private Tgx101Badges () { }

  public static final int NONE = 0, FEATHER = 1, BIRD = 2;

  private static final String LIST_URL = "https://raw.githubusercontent.com/Ivan-k0/plumagram-android/tgx101/supporters.json";
  private static final String PREFS = "tgx101", KEY_LIST = "support_badges", KEY_NEXT_CHECK = "support_badges_next_check";
  private static final long PERIOD_MS = 6L * 60 * 60 * 1000, RETRY_MS = 30L * 60 * 1000;
  private static final int MAX_SIZE = 1024 * 1024;

  private static volatile Map<Long, Integer> badges;
  private static volatile Boolean shown;
  private static boolean loading; // UI thread

  private static SharedPreferences prefs () {
    return org.thunderdog.challegram.unsorted.AppContext.get().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  private static Map<Long, Integer> parse (String json) throws Exception {
    Map<Long, Integer> out = new HashMap<>();
    JSONObject o = new JSONObject(json);
    add(out, o.optJSONArray("feather"), FEATHER);
    add(out, o.optJSONArray("bird"), BIRD); // in both lists — the bird
    return out;
  }

  private static void add (Map<Long, Integer> out, JSONArray ids, int badge) {
    if (ids == null) return;
    for (int i = 0; i < ids.length(); i++) {
      long id = ids.optLong(i);
      if (id > 0) out.put(id, badge);
    }
  }

  public static boolean isShown () {
    Boolean on = shown;
    if (on == null) shown = on = org.thunderdog.challegram.unsorted.Settings.instance().tgx101ShowBadges();
    return on;
  }

  public static void setShown (boolean on) {
    org.thunderdog.challegram.unsorted.Settings.instance().setTgx101ShowBadges(on);
    of(0); // the list is read
    shown = on;
    notifyChanged(null, badges);
  }

  public static int of (long userId) {
    Map<Long, Integer> map = badges;
    if (map == null) {
      try {
        map = parse(prefs().getString(KEY_LIST, "{}"));
      } catch (Throwable t) {
        map = new HashMap<>();
      }
      badges = map;
    }
    if (!isShown()) return NONE;
    Integer badge = map.get(userId);
    return badge != null ? badge : NONE;
  }

  /** @param onChanged on the UI thread, only when a newer list has come */
  public static void refresh (Runnable onChanged) {
    long now = System.currentTimeMillis();
    long next = prefs().getLong(KEY_NEXT_CHECK, 0);
    if (loading || (now < next && next - now <= PERIOD_MS)) return; // the second part: the clock was set back
    loading = true;
    new Thread(() -> {
      String list = null;
      Map<Long, Integer> map = null;
      try {
        list = download();
        map = parse(list);
      } catch (Throwable t) {
        Tgx101Diag.mark("badges: the list didn't load (" + t.getClass().getSimpleName() + ")");
      }
      final String newList = list;
      final Map<Long, Integer> newMap = map;
      UI.post(() -> {
        loading = false;
        SharedPreferences.Editor e = prefs().edit().putLong(KEY_NEXT_CHECK, System.currentTimeMillis() + (newMap != null ? PERIOD_MS : RETRY_MS));
        if (newMap != null) e.putString(KEY_LIST, newList);
        e.apply();
        if (newMap != null && !newMap.equals(badges)) {
          Map<Long, Integer> old = badges;
          badges = newMap;
          notifyChanged(old, newMap);
          Tgx101Diag.mark("badges: " + newMap.size() + " in the list");
          if (onChanged != null) onChanged.run();
        }
      });
    }, "Tgx101Badges").start();
  }

  private static void notifyChanged (Map<Long, Integer> old, Map<Long, Integer> now) {
    java.util.Set<Long> ids = new java.util.HashSet<>(now.keySet());
    if (old != null) ids.addAll(old.keySet());
    for (org.thunderdog.challegram.telegram.TdlibAccount account : org.thunderdog.challegram.telegram.TdlibManager.instance()) {
      if (!account.hasTdlib(false)) continue;
      for (long id : ids) {
        Integer was = old != null ? old.get(id) : null;
        if (was == null || !was.equals(now.get(id))) account.tdlib().cache().tgx101NotifyUserChanged(id);
      }
    }
  }

  private static String download () throws Exception {
    HttpURLConnection connection = (HttpURLConnection) new URL(LIST_URL).openConnection();
    Tgx101Tls.apply(connection); // Android 4.x: TLS 1.2 on
    connection.setConnectTimeout(15_000);
    connection.setReadTimeout(15_000);
    try {
      int code = connection.getResponseCode();
      if (code == 404) return "{}"; // no list yet
      if (code != 200) throw new IllegalStateException("HTTP " + code);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      byte[] buffer = new byte[8192];
      try (InputStream in = connection.getInputStream()) {
        int n;
        while ((n = in.read(buffer)) != -1) {
          out.write(buffer, 0, n);
          if (out.size() > MAX_SIZE) throw new IllegalStateException("too big");
        }
      }
      return out.toString("UTF-8");
    } finally {
      connection.disconnect();
    }
  }

  public static @DrawableRes int icon (int badge) {
    return badge == BIRD ? R.drawable.tgx101_badge_bird_20 : R.drawable.tgx101_badge_feather_20;
  }

  /** @param textColor of the name beside it: light on a dark or coloured header, dark on a white one */
  public static int color (int badge, int textColor) {
    boolean light = Color.red(textColor) * 299 + Color.green(textColor) * 587 + Color.blue(textColor) * 114 > 128_000;
    return badge == BIRD ? (light ? 0xffffd76a : 0xffa87400) : (light ? 0xffcfeaff : 0xff2573b4);
  }
}
