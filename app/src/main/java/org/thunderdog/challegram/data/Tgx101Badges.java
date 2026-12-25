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

  public static final int NONE = 0, FEATHER = 1, BIRD = 2, EGG = 3, CHICK = 4, FIREBIRD = 5;
  private static final int[] RANK = {0, 2, 4, 1, 3, 5}; // several at once — one is shown, by what was given: $1, $5, $6, $10, $12

  private static final String LIST_URL = "https://raw.githubusercontent.com/Ivan-k0/plumagram-android/tgx101/supporters.json";
  private static final String PREFS = "tgx101", KEY_LIST = "support_badges", KEY_NEXT_CHECK = "support_badges_next_check", KEY_CHOICE = "support_badge_choice_";
  private static final String[] NAMES = {"", "feather", "bird", "egg", "chick", "firebird"};
  private static final long PERIOD_MS = 6L * 60 * 60 * 1000, RETRY_MS = 30L * 60 * 1000;
  private static final int MAX_SIZE = 1024 * 1024;

  // account id → who has what: a bit for each badge, above them (<< 8) the one the list says to show
  private static volatile Map<Long, Integer> badges;
  private static volatile Map<Long, Integer> choices; // own accounts, on this phone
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
    JSONObject monthly = o.optJSONObject("monthly");
    if (monthly != null) {
      final long now = System.currentTimeMillis();
      for (java.util.Iterator<String> it = monthly.keys(); it.hasNext();) {
        String id = it.next();
        JSONObject months = monthly.optJSONObject(id);
        if (months == null) continue;
        try {
          put(out, Long.parseLong(id), monthlyBadge(months.optInt("paid"), months.isNull("since") ? "" : months.optString("since"), now));
        } catch (NumberFormatException ignored) { }
      }
    }
    // "show": {"account id": "feather"} — which of several badges everyone sees; none — the highest
    JSONObject show = o.optJSONObject("show");
    if (show != null) {
      for (java.util.Iterator<String> it = show.keys(); it.hasNext();) {
        String id = it.next();
        int badge = java.util.Arrays.asList(NAMES).indexOf(show.optString(id));
        try {
          Integer has = badge > NONE ? out.get(Long.parseLong(id)) : null;
          if (has != null && (has & (1 << badge)) != 0) out.put(Long.parseLong(id), (has & 0xff) | (badge << 8));
        } catch (NumberFormatException ignored) { }
      }
    }
    return out;
  }

  /**
   * (user 2026-12-25, mockup «подписка-жар-птица») $1 a month. In the list: "monthly": {"account id": {"paid": 4, "since": "2026-12-25"}} —
   * the months paid before the present run, and the day the run began; no "since" — a pause. The months add up over the pauses.
   */
  static int monthlyBadge (int paid, String since, long now) {
    int over = Math.max(0, paid), months = over; // the months that are over; with the one that goes on
    if (!since.isEmpty()) {
      int passed = monthsSince(since, now);
      if (passed >= 0) {
        over += passed;
        months = over + 1;
      }
    }
    return over >= 12 ? FIREBIRD : months >= 6 ? CHICK : months >= 1 ? EGG : NONE;
  }

  /** @return whole months from that day; −1 — not a date, or it hasn't come */
  private static int monthsSince (String day, long now) {
    String[] p = day.split("-");
    if (p.length != 3) return -1;
    try {
      java.util.Calendar from = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.US);
      from.clear();
      from.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
      // a day ahead: it may be tomorrow already where the list was written
      if (from.getTimeInMillis() > now + 24L * 60 * 60 * 1000) return -1;
      java.util.Calendar to = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.US);
      to.setTimeInMillis(now);
      int months = (to.get(java.util.Calendar.YEAR) - from.get(java.util.Calendar.YEAR)) * 12 + to.get(java.util.Calendar.MONTH) - from.get(java.util.Calendar.MONTH);
      // from the 31st: a month is over on the last day of a shorter one
      int due = Math.min(from.get(java.util.Calendar.DAY_OF_MONTH), to.getActualMaximum(java.util.Calendar.DAY_OF_MONTH));
      if (to.get(java.util.Calendar.DAY_OF_MONTH) < due) months--;
      return Math.max(0, months);
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  private static void put (Map<Long, Integer> out, long id, int badge) {
    if (id <= 0 || badge == NONE) return;
    int has = 1 << badge;
    if (badge == FIREBIRD) has |= 1 << CHICK | 1 << EGG; // the steps passed stay
    else if (badge == CHICK) has |= 1 << EGG;
    Integer was = out.get(id);
    out.put(id, was != null ? was | has : has);
  }

  private static void add (Map<Long, Integer> out, JSONArray ids, int badge) {
    if (ids == null) return;
    for (int i = 0; i < ids.length(); i++) {
      long id = ids.optLong(i);
      put(out, id, badge);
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
      addLocal(map);
      badges = map;
    }
    if (!isShown()) return NONE;
    Integer has = map.get(userId);
    return has != null ? shownOf(userId, has) : NONE;
  }

  private static int shownOf (long userId, int has) {
    int choice = choice(userId);
    if (choice != NONE && (has & (1 << choice)) != 0) return choice;
    if (has >> 8 != 0) return has >> 8;
    int best = NONE;
    for (int badge = FEATHER; badge <= FIREBIRD; badge++) {
      if ((has & (1 << badge)) != 0 && RANK[badge] > RANK[best]) best = badge;
    }
    return best;
  }

  private static int choice (long userId) {
    Map<Long, Integer> map = choices;
    if (map == null) {
      map = new java.util.concurrent.ConcurrentHashMap<>();
      for (Map.Entry<String, ?> e : prefs().getAll().entrySet()) {
        if (e.getKey().startsWith(KEY_CHOICE) && e.getValue() instanceof Integer) map.put(Long.parseLong(e.getKey().substring(KEY_CHOICE.length())), (Integer) e.getValue());
      }
      choices = map;
    }
    Integer badge = map.get(userId);
    return badge != null ? badge : NONE;
  }

  /** (user 2026-12-25 «чтобы я мог их менять уже у себя») own account: which of its badges this phone shows */
  public static void choose (long userId, int badge) {
    if (choice(userId) == badge) return;
    choices.put(userId, badge);
    prefs().edit().putInt(KEY_CHOICE + userId, badge).apply();
    notifyChanged(null, java.util.Collections.singletonMap(userId, badge));
  }

  /** @return all the badges of the account, the highest first */
  public static java.util.List<Integer> all (long userId) {
    of(0); // the list is read
    java.util.List<Integer> out = new java.util.ArrayList<>();
    Integer has = badges.get(userId);
    if (has != null) {
      for (int rank = FIREBIRD; rank > 0; rank--) {
        for (int badge = FEATHER; badge <= FIREBIRD; badge++) {
          if (RANK[badge] == rank && (has & (1 << badge)) != 0) out.add(badge);
        }
      }
    }
    return out;
  }

  /** a trial build only: a list put on this phone by hand, before anything is published */
  private static void addLocal (Map<Long, Integer> out) {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_TRIAL) return;
    try {
      java.io.File file = new java.io.File(org.thunderdog.challegram.unsorted.AppContext.get().getExternalFilesDir(null), "supporters-test.json");
      if (!file.exists() || file.length() > MAX_SIZE) return;
      byte[] data = new byte[(int) file.length()];
      try (java.io.DataInputStream in = new java.io.DataInputStream(new java.io.FileInputStream(file))) {
        in.readFully(data);
      }
      out.putAll(parse(new String(data, "UTF-8")));
    } catch (Throwable t) {
      Tgx101Diag.mark("badges: the test list didn't load (" + t.getClass().getSimpleName() + ")");
    }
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
        addLocal(map);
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
    switch (badge) {
      case BIRD: return R.drawable.tgx101_badge_bird_20;
      case EGG: return R.drawable.tgx101_badge_egg_20;
      case CHICK: return R.drawable.tgx101_badge_chick_20;
      case FIREBIRD: return R.drawable.tgx101_badge_firebird_20;
      default: return R.drawable.tgx101_badge_feather_20;
    }
  }

  /** the subscribers' ones are drawn in their own colours, the others in one that fits the name */
  private static boolean isColored (int badge) {
    return badge == EGG || badge == CHICK || badge == FIREBIRD;
  }

  private static android.graphics.Paint coloredPaint; // UI thread

  public static android.graphics.Paint paint (int badge, int textColor, float alpha) {
    if (!isColored(badge)) return org.thunderdog.challegram.tool.Paints.getPorterDuffPaint(me.vkryl.core.ColorUtils.alphaColor(alpha, color(badge, textColor)));
    if (coloredPaint == null) coloredPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.FILTER_BITMAP_FLAG);
    coloredPaint.setAlpha(Math.round(255f * alpha));
    return coloredPaint;
  }

  public static void setIcon (android.widget.ImageView view, int badge, int textColor) {
    view.setImageResource(icon(badge));
    if (isColored(badge)) view.clearColorFilter(); else view.setColorFilter(color(badge, textColor));
  }

  /** @param textColor of the name beside it: light on a dark or coloured header, dark on a white one */
  private static int color (int badge, int textColor) {
    boolean light = Color.red(textColor) * 299 + Color.green(textColor) * 587 + Color.blue(textColor) * 114 > 128_000;
    return badge == BIRD ? (light ? 0xffffd76a : 0xffa87400) : (light ? 0xffcfeaff : 0xff2573b4);
  }
}
