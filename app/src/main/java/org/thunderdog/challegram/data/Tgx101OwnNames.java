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
package org.thunderdog.challegram.data;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.json.JSONObject;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import tgx.td.ChatId;

/**
 * TGx101 «Своё имя» of a chat (user 2026-12-30, from Plus): seen only here, on this phone — in the list, the chat, the
 * search and the notifications. It never goes to Telegram: whatever is sent or copied has the real name.
 */
public final class Tgx101OwnNames {
  private Tgx101OwnNames () { }

  private static final Map<Long, Map<Long, String>> names = new ConcurrentHashMap<>(); // by the account's user

  private static String key (long myUserId) {
    return "tgx101_own_names_" + myUserId;
  }

  private static @Nullable Map<Long, String> of (Tdlib tdlib) {
    final long me = tdlib.myUserId();
    if (me == 0) return null;
    Map<Long, String> map = names.get(me);
    if (map != null) return map;
    map = new ConcurrentHashMap<>();
    String json = Settings.instance().pmc().getString(key(me), null);
    if (json != null && !json.isEmpty()) {
      try {
        JSONObject o = new JSONObject(json);
        Iterator<String> keys = o.keys();
        while (keys.hasNext()) {
          String id = keys.next();
          map.put(Long.parseLong(id), o.getString(id));
        }
      } catch (Throwable ignored) { }
    }
    names.put(me, map);
    return map;
  }

  /** a secret chat has the name of the person */
  private static long idOf (Tdlib tdlib, long chatId) {
    if (!ChatId.isSecret(chatId)) return chatId;
    long userId = tdlib.chatUserId(chatId);
    return userId != 0 ? ChatId.fromUserId(userId) : chatId;
  }

  /** off (MagiX → «Experimental») — the names are kept, the real ones are shown */
  public static boolean isOn () {
    return Settings.instance().tgx101Try(Settings.TGX101_TRY_OWN_NAMES);
  }

  /** turned on or off: the open lists and chats take the other names at once */
  public static void switched () {
    for (org.thunderdog.challegram.telegram.TdlibAccount account : org.thunderdog.challegram.telegram.TdlibManager.instance()) {
      if (!account.hasTdlib(false)) continue;
      final Tdlib tdlib = account.tdlib();
      final Map<Long, String> map = of(tdlib);
      if (map != null) for (long chatId : map.keySet()) tdlib.tgx101OwnNameChanged(chatId);
    }
  }

  public static @Nullable String get (Tdlib tdlib, long chatId) {
    if (!isOn()) return null;
    Map<Long, String> map = of(tdlib);
    return map == null || map.isEmpty() ? null : map.get(idOf(tdlib, chatId));
  }

  /** an empty name — the real one is back */
  public static void set (Tdlib tdlib, long chatId, @Nullable String name) {
    Map<Long, String> map = of(tdlib);
    if (map == null) return;
    final long id = idOf(tdlib, chatId);
    if (name == null || name.trim().isEmpty()) map.remove(id); else map.put(id, name.trim());
    if (map.isEmpty()) {
      Settings.instance().pmc().remove(key(tdlib.myUserId()));
    } else {
      try {
        JSONObject o = new JSONObject();
        for (Map.Entry<Long, String> e : map.entrySet()) o.put(String.valueOf(e.getKey()), e.getValue());
        Settings.instance().pmc().putString(key(tdlib.myUserId()), o.toString());
      } catch (Throwable ignored) { }
    }
    tdlib.tgx101OwnNameChanged(id);
  }

  /** What Telegram found, and before it the chats whose own name has the words */
  public static long[] withFound (Tdlib tdlib, @Nullable String query, long[] chatIds) {
    if (!isOn()) return chatIds;
    Map<Long, String> map = of(tdlib);
    if (map == null || map.isEmpty() || query == null || query.trim().isEmpty()) return chatIds;
    final String check = Lang.lowercase(query.trim());
    java.util.LinkedHashSet<Long> all = new java.util.LinkedHashSet<>();
    for (Map.Entry<Long, String> e : map.entrySet()) {
      if (Strings.anyWordStartsWith(Lang.lowercase(e.getValue()), check, null) && tdlib.chat(e.getKey()) != null) all.add(e.getKey());
    }
    if (all.isEmpty()) return chatIds;
    for (long id : chatIds) all.add(id);
    long[] result = new long[all.size()];
    int i = 0;
    for (long id : all) result[i++] = id;
    return result;
  }
}
