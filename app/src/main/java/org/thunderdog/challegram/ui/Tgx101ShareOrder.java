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

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

import me.vkryl.leveldb.LevelDB;

/**
 * TGx101: order of the Share sheet. Saved Messages and the chats opened last make the first row; then the people you
 * share and talk with most, then any such chats, then the chat list. The chats the user put somewhere in the rows two to
 * four keep their places among them.
 * "Most" = this app's own count of shares per chat, Telegram's top forward chats and its top people, taken together.
 */
final class Tgx101ShareOrder {
  private Tgx101ShareOrder () { }

  private static final int TOP_LIMIT = 30;
  private static final int COUNTED_LIMIT = 60;

  private static String countKey (Tdlib tdlib, long chatId) {
    return "tgx101_share_" + tdlib.id() + "_" + chatId;
  }

  private static String idsKey (Tdlib tdlib) {
    return "tgx101_share_ids_" + tdlib.id();
  }

  // (user 2026-12-24 «первый ряд закреплён, менять можно второй, третий и четвёртый, пятый нельзя; какую иконку не
  // переставлял — та следует правилам остальных: с кем чаще, тот ближе»): one chat carried froze the five rows whole
  // (24 chats in the old «tgx101_share_pinned_», not read any more: nothing tells the moved ones there from the rest).
  // Now only the chats the user put somewhere are kept, each with its place counted from the second row's start

  static final int MOVABLE_ROWS = 3;

  private static String placesKey (Tdlib tdlib) {
    return "tgx101_share_places_" + tdlib.id();
  }

  /** place (0 — the second row's first) → chat, in the order of the places */
  static TreeMap<Integer, Long> places (Tdlib tdlib) {
    restoreOldPins(tdlib);
    return readPlaces(tdlib);
  }

  // (4PDA, nyan_ame, 2026-12-30: a pinned channel went to the 8th–14th place) the pins made before 2026-12-24 were left
  // behind without a word. The menu pinned two rows at most, ten chats; a longer list is one frozen by a drag, where the
  // pinned ones can't be told from the rest — it stays unread

  private static final int OLD_PINS_LIMIT = 10;

  private static void restoreOldPins (Tdlib tdlib) {
    LevelDB pmc = Settings.instance().pmc();
    String doneKey = "tgx101_share_old_pins_done_" + tdlib.id();
    if (pmc.getInt(doneKey, 0) != 0) return;
    pmc.putInt(doneKey, 1);
    String value = pmc.getString("tgx101_share_pinned_" + tdlib.id(), "");
    if (value == null || value.isEmpty()) return;
    List<Long> old = new ArrayList<>();
    for (String part : value.split(",")) {
      try {
        long id = Long.parseLong(part);
        if (!tdlib.isSelfChat(id) && !old.contains(id)) old.add(id);
      } catch (NumberFormatException ignored) { }
    }
    if (old.isEmpty() || old.size() > OLD_PINS_LIMIT) return;
    TreeMap<Integer, Long> places = readPlaces(tdlib);
    List<Long> age = byAge(tdlib, places);
    int at = 0;
    for (int i = 0; i < old.size(); i++) {
      if (places.containsValue(old.get(i))) continue;
      while (places.containsKey(at)) at++;
      places.put(at, old.get(i));
      age.add(old.get(i));
    }
    savePlaces(tdlib, places);
    saveAge(tdlib, age);
  }

  private static TreeMap<Integer, Long> readPlaces (Tdlib tdlib) {
    TreeMap<Integer, Long> places = new TreeMap<>();
    String value = Settings.instance().pmc().getString(placesKey(tdlib), "");
    if (value != null && !value.isEmpty()) {
      for (String part : value.split(",")) {
        int at = part.indexOf(':');
        if (at <= 0) continue;
        try {
          places.put(Integer.parseInt(part.substring(0, at)), Long.parseLong(part.substring(at + 1)));
        } catch (NumberFormatException ignored) { }
      }
    }
    return places;
  }

  private static void savePlaces (Tdlib tdlib, TreeMap<Integer, Long> places) {
    StringBuilder b = new StringBuilder();
    for (Map.Entry<Integer, Long> e : places.entrySet()) {
      if (b.length() > 0) b.append(',');
      b.append(e.getKey()).append(':').append(e.getValue());
    }
    Settings.instance().pmc().putString(placesKey(tdlib), b.toString());
  }

  static void clearPlaces (Tdlib tdlib) {
    savePlaces(tdlib, new TreeMap<>());
    saveAge(tdlib, new ArrayList<>());
  }

  // who was pinned earlier: when every place is taken, the oldest gives way

  private static String ageKey (Tdlib tdlib) {
    return "tgx101_share_pin_age_" + tdlib.id();
  }

  /** the placed chats, the one put first at the start */
  private static List<Long> byAge (Tdlib tdlib, TreeMap<Integer, Long> places) {
    List<Long> age = new ArrayList<>();
    String value = Settings.instance().pmc().getString(ageKey(tdlib), "");
    if (value != null && !value.isEmpty()) {
      for (String part : value.split(",")) {
        try {
          long id = Long.parseLong(part);
          if (places.containsValue(id) && !age.contains(id)) age.add(id);
        } catch (NumberFormatException ignored) { }
      }
    }
    for (Long id : places.values()) if (!age.contains(id)) age.add(0, id);
    return age;
  }

  private static void saveAge (Tdlib tdlib, List<Long> age) {
    StringBuilder b = new StringBuilder();
    for (long id : age) {
      if (b.length() > 0) b.append(',');
      b.append(id);
    }
    Settings.instance().pmc().putString(ageKey(tdlib), b.toString());
  }

  /** @return who gives way when these are pinned: the ones pinned earliest, as many as there is no free place for */
  static List<Long> toReplace (Tdlib tdlib, List<Long> chatIds, int limit) {
    TreeMap<Integer, Long> seen = new TreeMap<>(places(tdlib).headMap(limit)); // (a narrower screen shows fewer places)
    int free = limit - seen.size();
    List<Long> age = byAge(tdlib, seen);
    age.removeAll(chatIds);
    int need = Math.max(0, Math.min(age.size(), chatIds.size() - free));
    return new ArrayList<>(age.subList(0, need));
  }

  /**
   * Free places are filled from the second row's start on, right under the first row (user 2026-12-30, after nyan_ame's
   * «the pinned one stands 8th–14th»; 2026-12-24 it was from the last row's end); past them a chat takes the place it replaces.
   */
  static void pin (Tdlib tdlib, List<Long> chatIds, List<Long> replaced, int limit) {
    TreeMap<Integer, Long> places = places(tdlib);
    List<Long> age = byAge(tdlib, places);
    int taken = 0;
    for (long chatId : chatIds) {
      if (places.containsValue(chatId)) continue;
      int at = 0;
      while (at < limit && places.containsKey(at)) at++;
      if (at >= limit) {
        at = -1;
        if (taken >= replaced.size()) break;
        Long gone = replaced.get(taken++);
        for (Map.Entry<Integer, Long> e : places.entrySet()) if (e.getValue().equals(gone)) { at = e.getKey(); break; }
        if (at < 0) break;
        age.remove(gone);
      }
      places.put(at, chatId);
      age.add(chatId);
    }
    savePlaces(tdlib, places);
    saveAge(tdlib, age);
  }

  static void unpin (Tdlib tdlib, long chatId) {
    TreeMap<Integer, Long> places = places(tdlib);
    if (places.values().remove(chatId)) {
      savePlaces(tdlib, places);
      saveAge(tdlib, byAge(tdlib, places));
    }
  }

  static boolean isPinned (Tdlib tdlib, long chatId) {
    return places(tdlib).containsValue(chatId);
  }

  /**
   * The user put the chat at the place. Whoever the user had put there before goes where the chat came from (the two
   * changed places), or back to the common order when that is outside the movable rows.
   * @param from the place it was carried from, -1 — outside the movable rows
   */
  static void putAt (Tdlib tdlib, long chatId, int from, int to) {
    TreeMap<Integer, Long> places = places(tdlib);
    List<Long> age = byAge(tdlib, places);
    places.values().remove(chatId);
    Long before = places.put(to, chatId);
    if (!age.contains(chatId)) age.add(chatId);
    if (before != null && from >= 0 && !places.containsKey(from)) places.put(from, before);
    savePlaces(tdlib, places);
    saveAge(tdlib, age);
  }

  // (user 2026-12-18): the chats the user was in last — «был в чате, ушёл по ссылке, оплатил — поделиться тому же
  // человеку, а его нет, мы мало общаемся». Ids only, newest first

  private static final int OPENED_LIMIT = 30; // most of them stand in the rows below and are passed over
  static final int OPENED_SHOWN = 3;

  private static String openedKey (Tdlib tdlib) {
    return "tgx101_share_opened_" + tdlib.id();
  }

  static void recordOpened (Tdlib tdlib, long chatId) {
    if (tdlib.isSelfChat(chatId)) return; // Saved Messages has its own place
    List<Long> ids = openedIds(tdlib);
    if (!ids.isEmpty() && ids.get(0) == chatId) return;
    ids.remove(chatId);
    ids.add(0, chatId);
    while (ids.size() > OPENED_LIMIT) ids.remove(ids.size() - 1);
    StringBuilder b = new StringBuilder();
    for (long id : ids) {
      if (b.length() > 0) b.append(',');
      b.append(id);
    }
    Settings.instance().pmc().putString(openedKey(tdlib), b.toString());
  }

  static List<Long> openedIds (Tdlib tdlib) {
    List<Long> ids = new ArrayList<>();
    String value = Settings.instance().pmc().getString(openedKey(tdlib), "");
    if (value != null && !value.isEmpty()) {
      for (String part : value.split(",")) {
        try {
          ids.add(Long.parseLong(part));
        } catch (NumberFormatException ignored) { }
      }
    }
    return ids;
  }

  // (user 2026-12-21 «верхние 3 иконки не должны танцевать»): the three were laid out newest first on every opening, so
  // one more chat visited moved all of them. Now each keeps its place; a new one takes the place of the one that left

  private static String slotsKey (Tdlib tdlib) {
    return "tgx101_share_recent_slots_" + tdlib.id();
  }

  /** the chats to show (newest first) in the places they had the last time */
  static List<Long> stableSlots (Tdlib tdlib, List<Long> wanted) {
    List<Long> old = new ArrayList<>();
    String value = Settings.instance().pmc().getString(slotsKey(tdlib), "");
    if (value != null && !value.isEmpty()) {
      for (String part : value.split(",")) {
        try {
          old.add(Long.parseLong(part));
        } catch (NumberFormatException ignored) { }
      }
    }
    Long[] places = new Long[wanted.size()];
    List<Long> fresh = new ArrayList<>(wanted);
    for (int i = 0; i < old.size() && i < places.length; i++) {
      if (fresh.remove(old.get(i))) places[i] = old.get(i);
    }
    int next = 0;
    for (int i = 0; i < places.length; i++) {
      if (places[i] == null) places[i] = fresh.get(next++);
    }
    List<Long> result = new ArrayList<>(places.length);
    StringBuilder b = new StringBuilder();
    for (Long id : places) {
      result.add(id);
      if (b.length() > 0) b.append(',');
      b.append(id);
    }
    Settings.instance().pmc().putString(slotsKey(tdlib), b.toString());
    return result;
  }

  /** Counts a share sent through the Share sheet. */
  static void recordShare (Tdlib tdlib, long chatId) {
    recordOpened(tdlib, chatId); // (nyan_ame, 2026-12-30) the chat shared to is one of the last ones too, opened or not
    LevelDB pmc = Settings.instance().pmc();
    pmc.putInt(countKey(tdlib, chatId), pmc.getInt(countKey(tdlib, chatId), 0) + 1);
    List<Long> ids = countedIds(tdlib);
    ids.remove(chatId);
    ids.add(0, chatId);
    while (ids.size() > COUNTED_LIMIT) {
      ids.remove(ids.size() - 1);
    }
    StringBuilder b = new StringBuilder();
    for (long id : ids) {
      if (b.length() > 0) b.append(',');
      b.append(id);
    }
    pmc.putString(idsKey(tdlib), b.toString());
  }

  private static List<Long> countedIds (Tdlib tdlib) {
    List<Long> ids = new ArrayList<>();
    String value = Settings.instance().pmc().getString(idsKey(tdlib), "");
    if (value != null && !value.isEmpty()) {
      for (String part : value.split(",")) {
        try {
          ids.add(Long.parseLong(part));
        } catch (NumberFormatException ignored) { }
      }
    }
    return ids;
  }

  /** Chats in priority order; loaded chats only. Calls back on the UI thread. */
  static void load (Tdlib tdlib, int privateSlots, RunnableList callback) {
    long[][] top = new long[2][];
    AtomicInteger remaining = new AtomicInteger(2);
    Runnable done = () -> {
      if (remaining.decrementAndGet() == 0) {
        List<Long> order = build(tdlib, privateSlots, top[0], top[1]);
        ensureChats(tdlib, order, () -> UI.post(() -> callback.run(order)));
      }
    };
    tdlib.send(new TdApi.GetTopChats(new TdApi.TopChatCategoryForwardChats(), TOP_LIMIT), (chats, error) -> {
      top[0] = chats != null ? chats.chatIds : new long[0];
      done.run();
    });
    tdlib.send(new TdApi.GetTopChats(new TdApi.TopChatCategoryUsers(), TOP_LIMIT), (chats, error) -> {
      top[1] = chats != null ? chats.chatIds : new long[0];
      done.run();
    });
  }

  interface RunnableList {
    void run (List<Long> chatIds);
  }

  /** what a chat's place in one of the lists is worth: the first ones much, the far ones little */
  private static void addRank (Map<Long, Double> score, List<Long> ids) {
    for (int i = 0; i < ids.size(); i++) {
      Double was = score.get(ids.get(i));
      score.put(ids.get(i), (was != null ? was : 0.0) + 1.0 / (i + 3));
    }
  }

  private static List<Long> asList (long[] ids) {
    List<Long> list = new ArrayList<>(ids.length);
    for (long id : ids) list.add(id);
    return list;
  }

  private static List<Long> build (Tdlib tdlib, int privateSlots, long[] forwardTop, long[] usersTop) {
    LevelDB pmc = Settings.instance().pmc();
    List<long[]> counted = new ArrayList<>();
    for (long id : countedIds(tdlib)) {
      counted.add(new long[] {id, pmc.getInt(countKey(tdlib, id), 0)});
    }
    Collections.sort(counted, (a, b) -> Long.compare(b[1], a[1]));
    List<Long> shared = new ArrayList<>();
    for (long[] item : counted) shared.add(item[0]);
    List<Long> talked = new ArrayList<>();
    for (long id : usersTop) {
      // (user 2026-12-17 «премиум бот остался спереди — первые строки заняты своими людьми»): Telegram's «chatted with
      // most» counts bots too; the rows of people don't take them
      if (!tdlib.isBotChat(id)) talked.add(id);
    }
    // (user 2026-12-24 «с кем чаще общаешься или делишься, тот и ближе»): shares and talking count together — one share
    // long ago stood before the person talked to every day
    Map<Long, Double> score = new LinkedHashMap<>();
    addRank(score, shared);
    addRank(score, asList(forwardTop));
    addRank(score, talked);
    List<Long> ranked = new ArrayList<>(score.keySet());
    Collections.sort(ranked, (a, b) -> Double.compare(score.get(b), score.get(a)));

    long selfChatId = tdlib.selfChatId();
    Set<Long> result = new LinkedHashSet<>();
    // the rows of people, the closest first
    for (long id : ranked) {
      if (result.size() >= privateSlots) break;
      if (id != selfChatId && tdlib.isUserChat(id) && !tdlib.isBotChat(id)) result.add(id);
    }
    // then any chats, the closest first
    for (long id : ranked) {
      if (id != selfChatId) result.add(id);
    }
    // those with a place of their own are needed loaded; the grid puts them there (see ShareController.processChats)
    for (long id : places(tdlib).values()) {
      if (id != selfChatId) result.add(id);
    }
    return new ArrayList<>(result);
  }

  private static void ensureChats (Tdlib tdlib, List<Long> chatIds, Runnable after) {
    List<Long> missing = new ArrayList<>();
    for (long id : chatIds) {
      if (tdlib.chat(id) == null) missing.add(id);
    }
    if (missing.isEmpty()) {
      after.run();
      return;
    }
    AtomicInteger remaining = new AtomicInteger(missing.size());
    for (long id : missing) {
      tdlib.send(new TdApi.GetChat(id), (chat, error) -> {
        if (remaining.decrementAndGet() == 0) after.run();
      });
    }
  }

  static @Nullable TdApi.Chat chat (Tdlib tdlib, long chatId) {
    return tdlib.chat(chatId);
  }
}
