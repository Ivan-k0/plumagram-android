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
package org.thunderdog.challegram.ui;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * TGx101 «Газета» (user 2026-10-27): the posts of the subscribed channels in one feed, oldest at the top, newest coming
 * in at the bottom as in a chat; it opens on the first unread post, a post scrolled past is read in its channel too.
 * Which channels go in (all by default, the archived ones only when switched on), how photos show and whether long
 * posts fold are kept per account.
 */
public final class Tgx101Gazeta {
  private Tgx101Gazeta () { }

  /** posts of one channel taken at most, unread ones; and how many read ones stand above them */
  static final int MAX_UNREAD_PER_CHANNEL = 40, READ_CONTEXT = 3;

  // PHOTOS_PAPER (user 2026-10-29, mockup «Газета»): margins around pictures, one photo beside a longer text — the default
  public static final int PHOTOS_AS_IS = 0, PHOTOS_THUMB = 1, PHOTOS_PAPER = 2;

  private static String key (Tdlib tdlib, String name) {
    return "tgx101_gazeta_" + name + "_" + tdlib.id();
  }

  public static Set<Long> excluded (Tdlib tdlib) {
    long[] ids = Settings.instance().pmc().getLongArray(key(tdlib, "off"));
    Set<Long> out = new HashSet<>();
    if (ids != null) for (long id : ids) out.add(id);
    return out;
  }

  public static void setExcluded (Tdlib tdlib, Set<Long> ids) {
    long[] out = new long[ids.size()];
    int i = 0;
    for (long id : ids) out[i++] = id;
    Settings.instance().pmc().putLongArray(key(tdlib, "off"), out);
    cache.remove(tdlib.id());
  }

  // ---- (user 2026-12-04 «в шапке будут только пузыри, которые я буду выбирать сам и наполнять их сам каналами, которые
  // я читаю, либо все, либо отдельно по папкам»): the feed's own shelves — a name and its channels picked by hand, or a
  // chat folder whose channels it takes as they are now. Kept on the phone, one list per account

  public static final class Shelf {
    public String name;
    /** a chat folder's id; 0 — the channels picked by hand */
    public int folderId;
    public long[] chatIds = new long[0];
    /** its own colour: its bubble, and «Сортировать» on a post of its channel (user 2026-12-04) */
    public int color;
    /**
     * its emoji before the name (user 2026-12-04 «чтобы вместе с именем можно было смайл выставить»): a custom emoji's id,
     * 0 — none; {@link #emoji} — the plain emoji it stands for, the text under it
     */
    public long emojiId;
    public String emoji = "";

    /** the bubble's text: the emoji drawn as itself, then the name */
    public CharSequence title () {
      // (user 2026-12-04 «реакции для папок давай уберём пока что»): the name alone; the emoji kept, not shown, until own icons
      return name;
    }

    public Shelf (String name, int folderId, long[] chatIds) {
      this.name = name;
      this.folderId = folderId;
      this.chatIds = chatIds != null ? chatIds : new long[0];
    }

    public boolean has (long chatId) {
      for (long id : chatIds) if (id == chatId) return true;
      return false;
    }
  }

  public static final int[] SHELF_COLORS = {0xff5fa8ff, 0xff5fd38a, 0xfff2c14e, 0xffff8a5c, 0xffe86b9a, 0xff9b8cff, 0xff4fd1c5, 0xffc9a26b};

  /** a colour for a new shelf: the first one no shelf has yet */
  public static int nextShelfColor (List<Shelf> shelves) {
    for (int c : SHELF_COLORS) {
      boolean used = false;
      for (Shelf s : shelves) if (s.color == c) used = true;
      if (!used) return c;
    }
    return SHELF_COLORS[shelves.size() % SHELF_COLORS.length];
  }

  /** the first shelf picked by hand that has this channel; null — not sorted */
  public static @Nullable Shelf shelfOf (Tdlib tdlib, long chatId) {
    for (Shelf s : shelves(tdlib)) if (s.folderId == 0 && s.has(chatId)) return s;
    return null;
  }

  public static List<Shelf> shelves (Tdlib tdlib) {
    List<Shelf> out = new ArrayList<>();
    String raw = Settings.instance().pmc().getString(key(tdlib, "shelves"), null);
    if (raw == null || raw.isEmpty()) return out;
    for (String line : raw.split("\n")) {
      String[] part = line.split("\t", -1);
      if (part.length < 3 || part[0].isEmpty()) continue;
      int folderId;
      try {
        folderId = Integer.parseInt(part[1]);
      } catch (NumberFormatException e) {
        continue;
      }
      List<Long> ids = new ArrayList<>();
      for (String id : part[2].split(",")) {
        try {
          if (!id.isEmpty()) ids.add(Long.parseLong(id));
        } catch (NumberFormatException ignored) { }
      }
      long[] arr = new long[ids.size()];
      for (int i = 0; i < arr.length; i++) arr[i] = ids.get(i);
      Shelf shelf = new Shelf(part[0], folderId, arr);
      try {
        shelf.color = part.length > 3 ? (int) Long.parseLong(part[3], 16) : 0;
      } catch (NumberFormatException ignored) { }
      if (shelf.color == 0) shelf.color = SHELF_COLORS[out.size() % SHELF_COLORS.length];
      if (part.length > 5) {
        try {
          shelf.emojiId = Long.parseLong(part[4]);
          shelf.emoji = part[5];
        } catch (NumberFormatException ignored) { }
      }
      out.add(shelf);
    }
    return out;
  }

  public static void setShelves (Tdlib tdlib, List<Shelf> shelves) {
    StringBuilder b = new StringBuilder();
    for (Shelf shelf : shelves) {
      if (b.length() > 0) b.append('\n');
      b.append(shelf.name.replace('\n', ' ').replace('\t', ' ')).append('\t').append(shelf.folderId).append('\t');
      for (int i = 0; i < shelf.chatIds.length; i++) {
        if (i > 0) b.append(',');
        b.append(shelf.chatIds[i]);
      }
      b.append('\t').append(Long.toHexString(shelf.color & 0xffffffffL));
      b.append('\t').append(shelf.emojiId).append('\t').append(shelf.emoji.replace('\n', ' ').replace('\t', ' '));
    }
    Settings.instance().pmc().putString(key(tdlib, "shelves"), b.toString());
  }

  /** the shelf shown: its place in the list; -1 — all the feed's channels */
  public static int activeShelf (Tdlib tdlib) {
    int at = Settings.instance().pmc().getInt(key(tdlib, "shelf"), -1);
    return at >= 0 && at < shelves(tdlib).size() ? at : -1;
  }

  public static void setActiveShelf (Tdlib tdlib, int at) {
    Settings.instance().pmc().putInt(key(tdlib, "shelf"), at);
  }

  /** a shelf's channels: picked by hand, or the channels of its folder now; on the UI thread */
  public static void shelfChannels (Tdlib tdlib, Shelf shelf, ChannelsCallback callback) {
    if (shelf.folderId == 0) {
      long[] ids = shelf.chatIds;
      shelfCache.put(tdlib.id(), ids);
      UI.post(() -> callback.onChannels(ids));
      return;
    }
    tdlib.send(new TdApi.GetChats(new TdApi.ChatListFolder(shelf.folderId), 1000), (chats, error) -> {
      List<Long> out = new ArrayList<>();
      if (chats != null) {
        for (long chatId : chats.chatIds) {
          TdApi.Chat chat = tdlib.chat(chatId);
          if (chat != null && TD.isChannel(chat.type)) out.add(chatId);
        }
      }
      long[] ids = new long[out.size()];
      for (int i = 0; i < ids.length; i++) ids[i] = out.get(i);
      shelfCache.put(tdlib.id(), ids);
      UI.post(() -> callback.onChannels(ids));
    });
  }

  /** the shown shelf's channels: their new posts come in live too, even when left out of the whole feed */
  private static final Map<Integer, long[]> shelfCache = new HashMap<>();

  public static void forgetShelf (Tdlib tdlib) {
    shelfCache.remove(tdlib.id());
  }

  public static boolean withArchive (Tdlib tdlib) {
    return Settings.instance().pmc().getBoolean(key(tdlib, "archive"), false);
  }

  public static void setWithArchive (Tdlib tdlib, boolean value) {
    Settings.instance().pmc().putBoolean(key(tdlib, "archive"), value);
    cache.remove(tdlib.id());
  }

  // ---- two profiles of the look: light and dark (user 2026-10-27), switched by ☀/☾ in the feed's header ----

  public static final int PROFILE_LIGHT = 0, PROFILE_DARK = 1;

  public static int profile () {
    if (isProfileAuto()) return sessionOverride != -1 ? sessionOverride : themeProfile();
    int p = Settings.instance().pmc().getInt("tgx101_gazeta_profile", -1);
    return p == -1 ? themeProfile() : p;
  }

  private static int themeProfile () {
    return org.thunderdog.challegram.theme.Theme.isDark() ? PROFILE_DARK : PROFILE_LIGHT;
  }

  // TGx101 (user 2026-11-24): «Авто» lives in «Вид „Газеты“» — the feed's ☀/☾ follows the app's theme. ☀/☾ in the
  // header still switch with one tap; with «Сохранять выбор» that switch lasts only till the feed is left (it comes back
  // on «Авто» next time, as the app's own auto theme does), without it the tap turns «Авто» off
  private static int sessionOverride = -1;

  public static boolean isProfileAuto () {
    return Settings.instance().pmc().getBoolean("tgx101_gazeta_auto", false);
  }

  public static void setProfileAuto (boolean auto) {
    sessionOverride = -1;
    if (!auto) Settings.instance().pmc().putInt("tgx101_gazeta_profile", profile());
    Settings.instance().pmc().putBoolean("tgx101_gazeta_auto", auto);
  }

  public static boolean autoKeep () {
    return Settings.instance().pmc().getBoolean("tgx101_gazeta_auto_keep", true);
  }

  public static void setAutoKeep (boolean keep) {
    Settings.instance().pmc().putBoolean("tgx101_gazeta_auto_keep", keep);
  }

  /** ☀/☾ picked by hand — in the header or at the top of «Вид „Газеты“» */
  public static void switchProfile (int profile) {
    if (isProfileAuto()) {
      if (autoKeep()) {
        sessionOverride = profile == themeProfile() ? -1 : profile;
        return;
      }
      Settings.instance().pmc().putBoolean("tgx101_gazeta_auto", false);
    }
    sessionOverride = -1;
    Settings.instance().pmc().putInt("tgx101_gazeta_profile", profile);
  }

  /** the feed is opened anew: a switch made by hand under «Авто» + «Сохранять выбор» is forgotten */
  public static void resetSessionProfile () {
    sessionOverride = -1;
  }

  private static String pkey (String name) {
    return "tgx101_gazeta_" + name + "_p" + profile();
  }

  public static int photos () {
    return Settings.instance().pmc().getInt(pkey("photos"), PHOTOS_PAPER);
  }

  public static void setPhotos (int value) {
    Settings.instance().pmc().putInt(pkey("photos"), value);
  }

  public static final int FOLD_LINES = 9, FOLD_NONE = 0;

  /** (user 2026-10-28) long posts: 9 lines and «Show in full» under them, or in full; «Short» is the sign top right */
  public static int fold () {
    return Settings.instance().pmc().getInt(pkey("fold"), FOLD_LINES) == FOLD_NONE ? FOLD_NONE : FOLD_LINES;
  }

  public static void setFold (int value) {
    Settings.instance().pmc().putInt(pkey("fold"), value);
  }

  /** the app's own message text size (user 2026-10-28: «оставляем как выставлено в приложении») */
  public static float fontSize () {
    float own = Settings.instance().pmc().getFloat(pkey("fs"), 0f);
    return own > 0f ? own : Settings.instance().getChatFontSize();
  }

  /** 0 — the app's own size */
  public static float ownFontSize () {
    return Settings.instance().pmc().getFloat(pkey("fs"), 0f);
  }

  public static void setFontSize (float sp) {
    Settings.instance().pmc().putFloat(pkey("fs"), sp);
  }

  /** (user 2026-10-29 «слегка увеличивать расстояние между постами от разных каналов»): the gap between channels, dp */
  public static int channelGap () {
    return Settings.instance().pmc().getInt(pkey("gap"), 6);
  }

  public static void setChannelGap (int dp) {
    Settings.instance().pmc().putInt(pkey("gap"), dp);
  }

  /** (user 2026-12-04 «расстояния между постами нужно больше. или дать настраивать»): the gap between posts of one channel in a row, dp */
  public static int postGap () {
    return Settings.instance().pmc().getInt(pkey("pgap"), 14);
  }

  public static void setPostGap (int dp) {
    Settings.instance().pmc().putInt(pkey("pgap"), dp);
  }

  /** line spacing, tenths: 14 — the usual */
  public static int lineSpacing () {
    return Settings.instance().pmc().getInt(pkey("lh"), 14);
  }

  public static void setLineSpacing (int tenths) {
    Settings.instance().pmc().putInt(pkey("lh"), tenths);
  }

  public static final int FONT_REGULAR = 0, FONT_SERIF = 1, FONT_NARROW = 2;

  public static int font () {
    return Settings.instance().pmc().getInt(pkey("ff"), FONT_REGULAR);
  }

  public static void setFont (int font) {
    Settings.instance().pmc().putInt(pkey("ff"), font);
  }

  public static android.graphics.Typeface typeface (boolean medium) {
    switch (font()) {
      case FONT_SERIF: return android.graphics.Typeface.create(android.graphics.Typeface.SERIF, medium ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
      case FONT_NARROW: return android.graphics.Typeface.create("sans-serif-condensed", medium ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
      default: return medium ? org.thunderdog.challegram.tool.Fonts.getRobotoMedium() : org.thunderdog.challegram.tool.Fonts.getRobotoRegular();
    }
  }

  /** autoscroll speed, 1..10 (user 2026-10-28) */
  public static int autoSpeed () {
    return Math.max(1, Math.min(10, Settings.instance().pmc().getInt("tgx101_gazeta_auto_speed", 3)));
  }

  public static void setAutoSpeed (int speed) {
    Settings.instance().pmc().putInt("tgx101_gazeta_auto_speed", speed);
  }

  /** dp a second for each speed */
  public static final int[] AUTO_DP_PER_SECOND = {8, 14, 20, 30, 42, 56, 75, 100, 130, 170};

  /** {page, card, text, secondary text, link} — reading colours, as in e-readers */
  public static final int[][] LIGHT_PALETTES = {
    {0xffeef1f4, 0xffffffff, 0xff1b1f23, 0xff7b8794, 0xff2a7bd1}, // white
    {0xffe9dfc9, 0xfff6eedc, 0xff3b2f20, 0xff8a7a62, 0xff9a5b1e}, // sepia
    {0xfff1ece0, 0xfffffbf0, 0xff2b2925, 0xff8c867a, 0xff3a72b0}, // cream
    {0xffd9dcdf, 0xffeceef0, 0xff202326, 0xff6f767d, 0xff2f6fae}  // grey
  };
  public static final int[][] DARK_PALETTES = {
    {0xff0e1621, 0xff17212b, 0xffe9eef2, 0xff7d8b99, 0xff6ab3f3}, // dark
    {0xff1a1611, 0xff26201a, 0xffe6d9c3, 0xff9c8c74, 0xffd9a46a}, // night sepia
    {0xff000000, 0xff0d0d0d, 0xffdedede, 0xff7a7a7a, 0xff6ab3f3}, // black
    {0xff1c1d1f, 0xff2a2b2e, 0xffe4e4e6, 0xff8b8d91, 0xff8ab4f8}  // graphite
  };
  public static final int[] LIGHT_PALETTE_NAMES = {R.string.Tgx101GazetaColorWhite, R.string.Tgx101GazetaColorSepia, R.string.Tgx101GazetaColorCream, R.string.Tgx101GazetaColorGrey};
  public static final int[] DARK_PALETTE_NAMES = {R.string.Tgx101GazetaColorDark, R.string.Tgx101GazetaColorNightSepia, R.string.Tgx101GazetaColorBlack, R.string.Tgx101GazetaColorGraphite};

  public static int paletteIndex () {
    return Math.max(0, Math.min(3, Settings.instance().pmc().getInt(pkey("palette"), 0)));
  }

  public static void setPaletteIndex (int index) {
    Settings.instance().pmc().putInt(pkey("palette"), index);
  }

  public static int[] palette () {
    return (profile() == PROFILE_DARK ? DARK_PALETTES : LIGHT_PALETTES)[paletteIndex()];
  }

  /** brightness and saturation of the posts' pictures, percent */
  public static int brightness () {
    return Settings.instance().pmc().getInt(pkey("bright"), 100);
  }

  public static int saturation () {
    return Settings.instance().pmc().getInt(pkey("sat"), 100);
  }

  public static void setPicture (int brightness, int saturation) {
    Settings.instance().pmc().edit().putInt(pkey("bright"), brightness).putInt(pkey("sat"), saturation).putBoolean(pkey("sepia"), false).apply();
  }

  public static boolean sepia () {
    return Settings.instance().pmc().getBoolean(pkey("sepia"), false);
  }

  public static void setPicture (int brightness, int saturation, boolean sepia) {
    Settings.instance().pmc().edit().putInt(pkey("bright"), brightness).putInt(pkey("sat"), saturation).putBoolean(pkey("sepia"), sepia).apply();
  }

  /** quick sets: as is, soft for the night, black and white, juicy */
  public static final int[][] PICTURE_PRESETS = {{100, 100}, {80, 75}, {100, 0}, {105, 140}};
  public static final int[] PICTURE_PRESET_NAMES = {R.string.Tgx101GazetaPicAsIs, R.string.Tgx101GazetaPicNight, R.string.Tgx101GazetaPicBw, R.string.Tgx101GazetaPicJuicy};

  @Nullable
  public static android.graphics.ColorMatrixColorFilter pictureFilter () {
    int b = brightness(), s = saturation();
    boolean sepia = sepia();
    if (b == 100 && s == 100 && !sepia) return null;
    android.graphics.ColorMatrix m = new android.graphics.ColorMatrix();
    m.setSaturation(s / 100f);
    if (sepia) {
      android.graphics.ColorMatrix tone = new android.graphics.ColorMatrix(new float[] {
        .393f, .769f, .189f, 0, 0,
        .349f, .686f, .168f, 0, 0,
        .272f, .534f, .131f, 0, 0,
        0, 0, 0, 1, 0
      });
      m.postConcat(tone);
    }
    float k = b / 100f;
    android.graphics.ColorMatrix scale = new android.graphics.ColorMatrix();
    scale.setScale(k, k, k, 1f);
    m.postConcat(scale);
    return new android.graphics.ColorMatrixColorFilter(m);
  }

  /** (user 2026-10-28 «сброс всех настроек вида — по умолчанию, как в приложении»): both looks and the autoscroll speed
   *  back to their defaults; the own saved looks stay */
  public static void resetLook () {
    me.vkryl.leveldb.LevelDB.Editor editor = Settings.instance().pmc().edit();
    for (int p = 0; p < 2; p++) {
      for (String k : new String[] {"photos", "fold", "fs", "lh", "ff", "palette", "bright", "sat", "sepia"}) {
        editor.remove("tgx101_gazeta_" + k + "_p" + p);
      }
    }
    editor.remove("tgx101_gazeta_auto_speed");
    editor.apply();
  }

  /** everything a card's look depends on — the feed redraws its cards only when it changes */
  public static String lookSignature () {
    return profile() + "|" + paletteIndex() + "|" + fontSize() + "|" + lineSpacing() + "|" + font() + "|" + photos() + "|" + fold() + "|"
      + brightness() + "|" + saturation() + "|" + sepia() + "|" + reactions() + "|" + stars() + "|" + comments();
  }

  // ---- own profiles (user 2026-10-28 «свой профиль для ночи и дня: настроил и сохранил») ----

  private static final String[] LOOK_INT_KEYS = {"photos", "fold", "lh", "ff", "palette", "bright", "sat"};

  public static java.util.List<String> savedLooks () {
    String names = Settings.instance().pmc().getString("tgx101_gazeta_looks", null);
    java.util.List<String> out = new ArrayList<>();
    if (names != null && !names.isEmpty()) java.util.Collections.addAll(out, names.split("\n"));
    return out;
  }

  private static void setSavedLooks (java.util.List<String> names) {
    Settings.instance().pmc().putString("tgx101_gazeta_looks", android.text.TextUtils.join("\n", names));
  }

  private static String lookKey (String name) {
    return "tgx101_gazeta_look_" + Integer.toHexString(name.hashCode());
  }

  /** the look now on (☀ or ☾) kept under a name; the same name is overwritten */
  public static void saveLook (String name) {
    name = name.replace('\n', ' ').trim();
    if (name.isEmpty()) return;
    StringBuilder b = new StringBuilder();
    for (String k : LOOK_INT_KEYS) b.append(k).append('=').append(Settings.instance().pmc().getInt(pkey(k), Integer.MIN_VALUE)).append(';');
    b.append("fs=").append(Settings.instance().pmc().getFloat(pkey("fs"), 0f)).append(';');
    b.append("sepia=").append(sepia() ? 1 : 0);
    Settings.instance().pmc().putString(lookKey(name), b.toString());
    java.util.List<String> names = savedLooks();
    if (!names.contains(name)) names.add(name);
    setSavedLooks(names);
  }

  /** puts a saved look on the profile now on (☀ or ☾) */
  public static void applyLook (String name) {
    String data = Settings.instance().pmc().getString(lookKey(name), null);
    if (data == null) return;
    me.vkryl.leveldb.LevelDB.Editor editor = Settings.instance().pmc().edit();
    for (String pair : data.split(";")) {
      int eq = pair.indexOf('=');
      if (eq <= 0) continue;
      String k = pair.substring(0, eq), v = pair.substring(eq + 1);
      try {
        if ("fs".equals(k)) editor.putFloat(pkey("fs"), Float.parseFloat(v));
        else if ("sepia".equals(k)) editor.putBoolean(pkey("sepia"), "1".equals(v));
        else {
          int value = Integer.parseInt(v);
          if (value == Integer.MIN_VALUE) editor.remove(pkey(k)); else editor.putInt(pkey(k), value);
        }
      } catch (NumberFormatException ignored) { }
    }
    editor.apply();
  }

  public static void deleteLook (String name) {
    Settings.instance().pmc().remove(lookKey(name));
    java.util.List<String> names = savedLooks();
    names.remove(name);
    setSavedLooks(names);
  }

  // ---- for both profiles ----

  public static boolean reactions () {
    return Settings.instance().pmc().getBoolean("tgx101_gazeta_reactions", true);
  }

  public static void setReactions (boolean value) {
    Settings.instance().pmc().putBoolean("tgx101_gazeta_reactions", value);
  }

  public static boolean stars () {
    return Settings.instance().pmc().getBoolean("tgx101_gazeta_stars", true);
  }

  public static void setStars (boolean value) {
    Settings.instance().pmc().putBoolean("tgx101_gazeta_stars", value);
  }

  /** «Leave a comment» / «N comments» under the posts (user 2026-10-28: switched off in the settings) */
  public static boolean comments () {
    return Settings.instance().pmc().getBoolean("tgx101_gazeta_comments", true);
  }

  public static void setComments (boolean value) {
    Settings.instance().pmc().putBoolean("tgx101_gazeta_comments", value);
  }

  /** the bird over the feed (off unless switched on) */
  public static boolean bird () {
    return Settings.instance().pmc().getBoolean("tgx101_gazeta_bird", false);
  }

  public static void setBird (boolean value) {
    Settings.instance().pmc().putBoolean("tgx101_gazeta_bird", value);
  }

  // TGx101 (user 2026-11-20 «в настройках газеты "не гасить экран": экран не тухнет, пока находишься в газете»)
  public static boolean keepScreenOn () {
    return Settings.instance().pmc().getBoolean("tgx101_gazeta_keep_screen", false);
  }

  public static void setKeepScreenOn (boolean value) {
    Settings.instance().pmc().putBoolean("tgx101_gazeta_keep_screen", value);
  }

  // the channels last found, per account: the side menu counts their unread posts without asking TDLib again
  private static final Map<Integer, long[]> cache = new HashMap<>();

  /** unread posts in the channels of the feed (0 until the channels were looked up once) */
  public static int unreadCount (@Nullable Tdlib tdlib) {
    if (tdlib == null) return 0;
    long[] ids = cache.get(tdlib.id());
    if (ids == null) {
      loadChannels(tdlib, result -> { });
      return 0;
    }
    int count = 0;
    for (long id : ids) {
      TdApi.Chat chat = tdlib.chat(id);
      if (chat != null) count += chat.unreadCount;
    }
    return count;
  }

  public interface ChannelsCallback {
    void onChannels (long[] chatIds);
  }

  /** all subscribed channels (main list, and the archive when asked), in the chat list's order; on the UI thread */
  public static void allChannels (Tdlib tdlib, boolean archive, ChannelsCallback callback) {
    List<Long> out = new ArrayList<>();
    AtomicInteger pending = new AtomicInteger(archive ? 2 : 1);
    Runnable done = () -> {
      if (pending.decrementAndGet() == 0) {
        long[] ids = new long[out.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = out.get(i);
        UI.post(() -> callback.onChannels(ids));
      }
    };
    TdApi.ChatList[] lists = archive ? new TdApi.ChatList[] {new TdApi.ChatListMain(), new TdApi.ChatListArchive()} : new TdApi.ChatList[] {new TdApi.ChatListMain()};
    for (TdApi.ChatList list : lists) {
      tdlib.send(new TdApi.GetChats(list, 1000), (chats, error) -> {
        if (chats != null) {
          synchronized (out) {
            for (long chatId : chats.chatIds) {
              TdApi.Chat chat = tdlib.chat(chatId);
              if (chat != null && TD.isChannel(chat.type) && !out.contains(chatId)) out.add(chatId);
            }
          }
        }
        done.run();
      });
    }
  }

  /** the channels of the feed: all but the switched-off ones */
  public static void loadChannels (Tdlib tdlib, ChannelsCallback callback) {
    Set<Long> off = excluded(tdlib);
    allChannels(tdlib, withArchive(tdlib), all -> {
      List<Long> on = new ArrayList<>();
      for (long id : all) if (!off.contains(id)) on.add(id);
      long[] ids = new long[on.size()];
      for (int i = 0; i < ids.length; i++) ids[i] = on.get(i);
      cache.put(tdlib.id(), ids);
      callback.onChannels(ids);
    });
  }

  /** One card of the feed: a post, or an album as one */
  public static final class Post {
    public final long chatId;
    public final List<TdApi.Message> messages = new ArrayList<>();
    public boolean unread;
    public boolean expanded;
    public boolean spoilersShown; // (2026-10-28) hidden text revealed by a tap
    // the AI summary («✨ Short»)
    public @Nullable TdApi.FormattedText summary;
    public boolean summaryShown, summaryLoading;
    // (user 2026-10-29 «в газете кнопка вверху — перевод всей ленты»): the post's text in the reading language
    public @Nullable TdApi.FormattedText translated;
    public @Nullable String translatedTo;
    public boolean translating;

    Post (long chatId) {
      this.chatId = chatId;
    }

    public TdApi.Message main () {
      // the album's caption usually sits on one of its messages
      for (TdApi.Message m : messages) {
        TdApi.FormattedText text = tgx.td.Td.textOrCaption(m.content);
        if (text != null && !tgx.td.Td.isEmpty(text)) return m;
      }
      return messages.get(0);
    }

    public TdApi.Message first () {
      return messages.get(0);
    }

    public long[] ids () {
      long[] ids = new long[messages.size()];
      for (int i = 0; i < ids.length; i++) ids[i] = messages.get(i).id;
      return ids;
    }
  }

  public interface FeedCallback {
    void onFeed (List<Post> posts, int firstUnread, boolean complete);
  }

  static Post newPost (TdApi.Message message) {
    Post post = new Post(message.chatId);
    post.messages.add(message);
    post.unread = true;
    return post;
  }

  private static boolean isPost (TdApi.Message m) {
    if (m == null || m.content == null) return false;
    switch (m.content.getConstructor()) {
      case TdApi.MessageText.CONSTRUCTOR:
      case TdApi.MessagePhoto.CONSTRUCTOR:
      case TdApi.MessageVideo.CONSTRUCTOR:
      case TdApi.MessageAnimation.CONSTRUCTOR:
      case TdApi.MessageDocument.CONSTRUCTOR:
      case TdApi.MessageAudio.CONSTRUCTOR:
      case TdApi.MessageVoiceNote.CONSTRUCTOR:
      case TdApi.MessageVideoNote.CONSTRUCTOR:
      case TdApi.MessagePoll.CONSTRUCTOR:
      case TdApi.MessageSticker.CONSTRUCTOR:
      case TdApi.MessageLocation.CONSTRUCTOR:
      case TdApi.MessageVenue.CONSTRUCTOR:
      case TdApi.MessageContact.CONSTRUCTOR:
      case TdApi.MessagePaidMedia.CONSTRUCTOR:
        return true;
    }
    return false;
  }

  /** channels with more unread posts than the feed takes: never read to their end from the feed */
  public static final java.util.Set<Long> truncated = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

  /** the unread posts of every channel (with a few read ones above), merged by time; on the UI thread */
  public static void loadFeed (Tdlib tdlib, long[] chatIds, FeedCallback callback) {
    if (chatIds.length == 0) {
      UI.post(() -> callback.onFeed(new ArrayList<>(), -1, true));
      return;
    }
    List<TdApi.Message> all = new ArrayList<>();
    Map<Long, Long> lastRead = new HashMap<>();
    // (user 2026-11-05, journal of a OnePlus: 41 s for 70 channels, the slowest one held all the rest back): what this phone
    // keeps comes first and the feed shows it at once; what the network brings joins it in portions
    final AtomicInteger pending = new AtomicInteger(chatIds.length);
    final AtomicInteger localPending = new AtomicInteger(chatIds.length);
    final java.util.concurrent.atomic.AtomicBoolean portionPlanned = new java.util.concurrent.atomic.AtomicBoolean();
    final me.vkryl.core.lambda.RunnableBool show = complete -> {
      List<Post> posts = build(tdlib, all, lastRead);
      int firstUnread = -1;
      for (int i = 0; i < posts.size(); i++) {
        if (posts.get(i).unread) {
          firstUnread = i;
          break;
        }
      }
      final int at = firstUnread;
      UI.post(() -> callback.onFeed(posts, at, complete));
    };
    final Runnable portion = () -> {
      if (portionPlanned.compareAndSet(false, true)) {
        UI.post(() -> {
          portionPlanned.set(false);
          if (pending.get() > 0) show.runWithBool(false);
        }, 800);
      }
    };
    Runnable done = () -> {
      if (pending.decrementAndGet() != 0) {
        portion.run();
        return;
      }
      show.runWithBool(true);
    };
    final Runnable localDone = () -> {
      if (localPending.decrementAndGet() == 0 && pending.get() > 0) show.runWithBool(false);
    };
    for (long chatId : chatIds) {
      TdApi.Chat chat = tdlib.chat(chatId);
      if (chat == null) {
        localDone.run();
        done.run();
        continue;
      }
      int unread = Math.min(chat.unreadCount, MAX_UNREAD_PER_CHANNEL);
      if (chat.unreadCount > MAX_UNREAD_PER_CHANNEL) truncated.add(chatId); else truncated.remove(chatId);
      long read = chat.lastReadInboxMessageId;
      synchronized (all) {
        lastRead.put(chatId, read);
      }
      TdApi.GetChatHistory request = unread > 0 && read != 0
        ? new TdApi.GetChatHistory(chatId, read, -unread, unread + READ_CONTEXT, false)
        : new TdApi.GetChatHistory(chatId, 0, 0, READ_CONTEXT + Math.max(0, unread), false);
      final MessagesCallback keep = messages -> {
        synchronized (all) {
          for (TdApi.Message m : messages) {
            if (isPost(m) && org.thunderdog.challegram.data.Tgx101MessageFilters.match(tdlib, m, chat) == null && hiddenTopic(tdlib, m) == null) all.add(m);
          }
        }
      };
      tdlib.send(new TdApi.GetChatHistory(request.chatId, request.fromMessageId, request.offset, request.limit, true), (messages, error) -> {
        keep.onMessages(messages != null ? messages.messages : new TdApi.Message[0]);
        localDone.run();
      });
      fetch(tdlib, request, 2, messages -> {
        keep.onMessages(messages);
        done.run();
      });
    }
  }

  private interface MessagesCallback {
    void onMessages (TdApi.Message[] messages);
  }

  // TDLib gives at first only what it has at hand (often one message): asked again, it brings the rest
  private static void fetch (Tdlib tdlib, TdApi.GetChatHistory request, int attempts, MessagesCallback callback) {
    tdlib.send(request, (messages, error) -> {
      TdApi.Message[] got = messages != null ? messages.messages : new TdApi.Message[0];
      if (attempts > 1 && got.length <= 1 && request.limit > 1) {
        fetch(tdlib, request, attempts - 1, more -> callback.onMessages(more.length >= got.length ? more : got));
        return;
      }
      callback.onMessages(got);
    });
  }

  private static List<Post> build (Tdlib tdlib, List<TdApi.Message> all, Map<Long, Long> lastRead) {
    List<TdApi.Message> sorted;
    synchronized (all) {
      sorted = new ArrayList<>(all);
    }
    Collections.sort(sorted, (a, b) -> a.date != b.date ? Integer.compare(a.date, b.date) : Long.compare(a.id, b.id));
    List<Post> posts = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    Post last = null;
    for (TdApi.Message m : sorted) {
      if (!seen.add(m.chatId + ":" + m.id)) continue;
      if (last != null && m.mediaAlbumId != 0 && last.chatId == m.chatId && last.first().mediaAlbumId == m.mediaAlbumId) {
        last.messages.add(m);
      } else {
        last = new Post(m.chatId);
        last.messages.add(m);
        posts.add(last);
      }
      Long read = lastRead.get(m.chatId);
      if (read != null && m.id > read) last.unread = true;
    }
    return posts;
  }

  // ---- «Hide similar by meaning» (user's п.9, the AI variant): the post's topic is taken from Telegram's AI summary of
  // it (one request, when asked), as its key words; a post sharing enough of them is left out of the feed. The words
  // are cut to their stems, so «выборы», «выборах», «выборов» are one

  private static final java.util.Set<String> STOP = new java.util.HashSet<>(java.util.Arrays.asList(
    "котор", "этого", "этому", "также", "через", "после", "более", "может", "можно", "будет", "будут", "сегод", "время",
    "который", "своих", "своей", "своим", "очень", "нужно", "всего", "всех", "между", "потом", "тогда", "когда", "чтобы",
    "about", "which", "their", "there", "would", "could", "other", "these", "those", "after", "where", "while", "being"));

  /** a text's stems: words of 5+ letters, cut to 5, without the everyday ones */
  public static java.util.Set<String> stems (@Nullable String text) {
    java.util.Set<String> out = new java.util.LinkedHashSet<>();
    if (text == null) return out;
    for (String word : text.toLowerCase(java.util.Locale.ROOT).split("[^\\p{L}]+")) {
      if (word.length() < 5) continue;
      String stem = word.substring(0, 5);
      if (STOP.contains(stem) || STOP.contains(word)) continue;
      out.add(stem);
    }
    return out;
  }

  public static final class Topic {
    public final String title;
    public final java.util.List<String> stems;

    Topic (String title, java.util.List<String> stems) {
      this.title = title;
      this.stems = stems;
    }
  }

  private static String topicsKey (Tdlib tdlib) {
    return "tgx101_gazeta_topics_" + tdlib.id();
  }

  public static java.util.List<Topic> topics (Tdlib tdlib) {
    java.util.List<Topic> out = new ArrayList<>();
    String raw = Settings.instance().pmc().getString(topicsKey(tdlib), null);
    if (raw == null || raw.isEmpty()) return out;
    for (String line : raw.split("\n")) {
      int bar = line.indexOf('|');
      if (bar <= 0) continue;
      out.add(new Topic(line.substring(0, bar), java.util.Arrays.asList(line.substring(bar + 1).split(","))));
    }
    return out;
  }

  private static void setTopics (Tdlib tdlib, java.util.List<Topic> topics) {
    StringBuilder b = new StringBuilder();
    for (Topic t : topics) {
      if (b.length() > 0) b.append('\n');
      b.append(t.title.replace('|', ' ').replace('\n', ' ')).append('|').append(android.text.TextUtils.join(",", t.stems));
    }
    Settings.instance().pmc().putString(topicsKey(tdlib), b.toString());
  }

  public static void addTopic (Tdlib tdlib, String title, java.util.List<String> stems) {
    java.util.List<Topic> all = topics(tdlib);
    all.add(new Topic(title, stems));
    setTopics(tdlib, all);
  }

  public static void removeTopic (Tdlib tdlib, int index) {
    java.util.List<Topic> all = topics(tdlib);
    if (index >= 0 && index < all.size()) all.remove(index);
    setTopics(tdlib, all);
  }

  /** the topic a post falls under, or null */
  @Nullable
  public static Topic hiddenTopic (Tdlib tdlib, TdApi.Message m) {
    java.util.List<Topic> all = topics(tdlib);
    if (all.isEmpty()) return null;
    TdApi.FormattedText text = tgx.td.Td.textOrCaption(m.content);
    if (text == null || tgx.td.Td.isEmpty(text)) return null;
    java.util.Set<String> mine = stems(text.text);
    for (Topic t : all) {
      int hits = 0;
      for (String stem : t.stems) if (mine.contains(stem)) hits++;
      if (hits >= Math.max(2, (int) Math.ceil(t.stems.size() * .35f))) return t;
    }
    return null;
  }

  // ---- new posts while the feed is open (task «новые посты без перезахода») ----

  public interface NewPostListener {
    void onNewPost (TdApi.Message message);
  }

  private static final java.util.Set<NewPostListener> newPostListeners = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());
  private static final Map<NewPostListener, Tdlib> listenerAccounts = new java.util.concurrent.ConcurrentHashMap<>();

  public static void addNewPostListener (Tdlib tdlib, NewPostListener listener) {
    listenerAccounts.put(listener, tdlib);
    newPostListeners.add(listener);
  }

  public static void removeNewPostListener (NewPostListener listener) {
    newPostListeners.remove(listener);
    listenerAccounts.remove(listener);
  }

  /** from TDLib's thread: a post of a channel in the feed goes to the open feed, on the UI thread */
  public static void onNewMessage (Tdlib tdlib, TdApi.Message message) {
    if (newPostListeners.isEmpty() || message == null || message.isOutgoing || !isPost(message)) return;
    long[] ids = cache.get(tdlib.id());
    long[] shelf = shelfCache.get(tdlib.id());
    if (ids == null && shelf == null) return;
    boolean ours = false;
    if (ids != null) for (long id : ids) if (id == message.chatId) ours = true;
    if (shelf != null) for (long id : shelf) if (id == message.chatId) ours = true;
    if (!ours) return;
    for (NewPostListener listener : newPostListeners) {
      if (listenerAccounts.get(listener) == tdlib) UI.post(() -> listener.onNewPost(message));
    }
  }

  /** opens the feed over whatever is on top */
  public static void open (BaseActivity context, Tdlib tdlib) {
    NavigationController navigation = context.navigation();
    ViewController<?> current = navigation != null ? navigation.getCurrentStackItem() : null;
    if (current != null) {
      if (current instanceof Tgx101GazetaController) return;
      current.navigateTo(new Tgx101GazetaController(context, tdlib));
    }
  }
}
