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
import org.json.JSONArray;
import org.json.JSONObject;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * TGx101 «Закладки» (user 2026-12-30, from Plus): places in a chat to come back to. Kept on this phone only; nobody sees
 * them, the chat isn't changed.
 */
public final class Tgx101Marks {
  private Tgx101Marks () { }

  private static final int LIMIT = 100; // in one chat

  public static final class Mark {
    public final long messageId;
    /** the topic it stands in, 0 — none */
    public final int topicId;
    public final int date;
    public final String text;

    Mark (long messageId, int topicId, int date, String text) {
      this.messageId = messageId;
      this.topicId = topicId;
      this.date = date;
      this.text = text;
    }
  }

  private static String key (Tdlib tdlib, long chatId) {
    return "tgx101_marks_" + tdlib.myUserId() + "_" + chatId;
  }

  /** From the oldest message to the newest, as they stand in the chat; {@code topicId} 0 — of the whole chat */
  public static synchronized List<Mark> list (Tdlib tdlib, long chatId, int topicId) {
    List<Mark> result = new ArrayList<>();
    String json = chatId != 0 ? Settings.instance().pmc().getString(key(tdlib, chatId), null) : null;
    if (json == null || json.isEmpty()) return result;
    try {
      JSONArray array = new JSONArray(json);
      for (int i = 0; i < array.length(); i++) {
        JSONObject o = array.getJSONObject(i);
        Mark mark = new Mark(o.getLong("id"), o.optInt("topic"), o.optInt("date"), o.optString("text", ""));
        if (topicId == 0 || mark.topicId == topicId) result.add(mark);
      }
    } catch (Throwable ignored) { }
    Collections.sort(result, (a, b) -> a.messageId < b.messageId ? -1 : a.messageId > b.messageId ? 1 : 0);
    return result;
  }

  private static void save (Tdlib tdlib, long chatId, List<Mark> marks) {
    if (marks.isEmpty()) {
      Settings.instance().pmc().remove(key(tdlib, chatId));
      return;
    }
    try {
      JSONArray array = new JSONArray();
      for (Mark mark : marks) {
        array.put(new JSONObject().put("id", mark.messageId).put("topic", mark.topicId).put("date", mark.date).put("text", mark.text));
      }
      Settings.instance().pmc().putString(key(tdlib, chatId), array.toString());
    } catch (Throwable ignored) { }
  }

  public static boolean has (Tdlib tdlib, @Nullable TdApi.Message[] messages) {
    if (messages == null || messages.length == 0) return false;
    for (Mark mark : list(tdlib, messages[0].chatId, 0)) {
      for (TdApi.Message m : messages) if (m.id == mark.messageId) return true;
    }
    return false;
  }

  /** @return true — there is a bookmark now */
  public static synchronized boolean toggle (Tdlib tdlib, TdApi.Message[] messages, String text) {
    final TdApi.Message first = messages[0];
    if (has(tdlib, messages)) {
      for (TdApi.Message m : messages) remove(tdlib, m.chatId, m.id);
      return false;
    }
    List<Mark> marks = list(tdlib, first.chatId, 0);
    String line = text != null ? text.replace('\n', ' ').trim() : "";
    if (line.length() > 120) line = line.substring(0, line.offsetByCodePoints(0, Math.min(119, line.codePointCount(0, line.length())))) + "…";
    marks.add(new Mark(first.id, first.topicId instanceof TdApi.MessageTopicForum ? ((TdApi.MessageTopicForum) first.topicId).forumTopicId : 0, first.date, line));
    while (marks.size() > LIMIT) marks.remove(0);
    save(tdlib, first.chatId, marks);
    return true;
  }

  public static synchronized void remove (Tdlib tdlib, long chatId, long messageId) {
    List<Mark> marks = list(tdlib, chatId, 0);
    for (int i = marks.size() - 1; i >= 0; i--) if (marks.get(i).messageId == messageId) marks.remove(i);
    save(tdlib, chatId, marks);
  }
}
