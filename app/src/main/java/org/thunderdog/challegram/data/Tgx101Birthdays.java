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
import android.graphics.Canvas;
import android.graphics.Rect;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.Theme;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * TGx101 (user 2026-11-19, mockup «Дни рождения», А + В; 2026-12-28 «макет наш, поведение как в эталоне»): whose birthday
 * it is. Telegram sends the contacts whose birthday was yesterday, is today or tomorrow; the days are counted here, by the
 * phone's own date, so that they are right after midnight too.
 */
public final class Tgx101Birthdays {
  private Tgx101Birthdays () { }

  public static final String CAKE = "\uD83C\uDF82";
  private static final String PREFS = "tgx101", KEY_HIDDEN = "birthdays_hidden_", KEY_HIDDEN_USERS = "birthdays_hidden_users_", KEY_GIFT = "birthday_gift_", KEY_CARD = "birthday_card_";

  /** «Congratulate» was pressed: the chat that opens now shows its card whether it was shown this year or not */
  public static long greetUserId;

  private static SharedPreferences prefs () {
    return org.thunderdog.challegram.unsorted.AppContext.get().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  // month * 100 + day of yesterday, today, tomorrow; asked for while the chats are drawn, so counted once a minute
  private static final int[] days = new int[3];
  private static int year;
  private static long daysMinute = -1;

  private static synchronized int day (int offset) {
    long minute = System.currentTimeMillis() / 60_000;
    if (daysMinute != minute) {
      Calendar c = Calendar.getInstance();
      year = c.get(Calendar.YEAR);
      c.add(Calendar.DAY_OF_YEAR, -1);
      for (int i = 0; i < 3; i++) {
        days[i] = (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH);
        c.add(Calendar.DAY_OF_YEAR, 1);
      }
      daysMinute = minute;
    }
    return days[offset + 1];
  }

  private static synchronized int year () {
    day(0);
    return year;
  }

  private static boolean isOn (@Nullable TdApi.Birthdate birthdate, int offset) {
    return birthdate != null && birthdate.month * 100 + birthdate.day == day(offset);
  }

  public static boolean isToday (@Nullable TdApi.Birthdate birthdate) {
    return isOn(birthdate, 0);
  }

  /** the years turned today; 0 — the year isn't known */
  public static int age (TdApi.Birthdate birthdate) {
    return birthdate.year > 0 ? Math.max(0, year() - birthdate.year) : 0;
  }

  /** @param offset −1 — yesterday, 0 — today, 1 — tomorrow */
  public static List<TdApi.CloseBirthdayUser> on (Tdlib tdlib, int offset) {
    List<TdApi.CloseBirthdayUser> out = new ArrayList<>();
    TdApi.CloseBirthdayUser[] users = tdlib.closeBirthdayUsers();
    if (users != null) for (TdApi.CloseBirthdayUser user : users) {
      if (isOn(user.birthdate, offset) && !tdlib.isSelfUserId(user.userId)) out.add(user);
    }
    return out;
  }

  public static boolean isToday (Tdlib tdlib, long userId) {
    if (userId == 0) return false;
    TdApi.CloseBirthdayUser[] users = tdlib.closeBirthdayUsers();
    if (users != null) for (TdApi.CloseBirthdayUser user : users) {
      if (user.userId == userId) return isToday(user.birthdate);
    }
    return hiddenToday(tdlib, userId);
  }

  // The bar over the chats: put away with the cross until the next birthday. Telegram may forget the list then — the cakes
  // stay for the day, so today's people are remembered here

  private static String hiddenUsers; // of «hiddenUsersKey»
  private static String hiddenUsersKey;

  private static synchronized boolean hiddenToday (Tdlib tdlib, long userId) {
    String key = KEY_HIDDEN_USERS + tdlib.myUserId();
    if (!key.equals(hiddenUsersKey)) {
      hiddenUsersKey = key;
      hiddenUsers = prefs().getString(key, "");
    }
    return !hiddenUsers.isEmpty() && hiddenUsers.startsWith(today() + ":") && hiddenUsers.contains("," + userId + ",");
  }

  private static int today () {
    return year() * 10000 + day(0);
  }

  /** the people for the bar; nobody — no bar */
  public static List<TdApi.CloseBirthdayUser> forBar (Tdlib tdlib) {
    List<TdApi.CloseBirthdayUser> users = on(tdlib, 0);
    if (!users.isEmpty() && prefs().getInt(KEY_HIDDEN + tdlib.myUserId(), 0) == today()) users.clear();
    return users;
  }

  public static void hideBar (Tdlib tdlib) {
    StringBuilder b = new StringBuilder().append(today()).append(":,");
    for (TdApi.CloseBirthdayUser user : on(tdlib, 0)) b.append(user.userId).append(',');
    synchronized (Tgx101Birthdays.class) {
      hiddenUsersKey = KEY_HIDDEN_USERS + tdlib.myUserId();
      hiddenUsers = b.toString();
    }
    prefs().edit().putInt(KEY_HIDDEN + tdlib.myUserId(), today()).putString(KEY_HIDDEN_USERS + tdlib.myUserId(), hiddenUsers).apply();
    tdlib.send(new TdApi.HideContactCloseBirthdays(), (ok, error) -> { });
  }

  // Once a year for each person: the gift in the message field (until it is opened) and the card over the field

  private static String yearly (String key, Tdlib tdlib, long userId) {
    return key + tdlib.myUserId() + "_" + userId;
  }

  public static boolean needGift (Tdlib tdlib, long userId) {
    return prefs().getInt(yearly(KEY_GIFT, tdlib, userId), 0) != year();
  }

  public static void giftOpened (Tdlib tdlib, long userId) {
    prefs().edit().putInt(yearly(KEY_GIFT, tdlib, userId), year()).apply();
  }

  public static boolean needCard (Tdlib tdlib, long userId) {
    return prefs().getInt(yearly(KEY_CARD, tdlib, userId), 0) != year();
  }

  public static void cardShown (Tdlib tdlib, long userId) {
    prefs().edit().putInt(yearly(KEY_CARD, tdlib, userId), year()).apply();
  }

  /** Premium can be given to this person: some take no gifts at all */
  public static boolean takesPremium (@Nullable TdApi.UserFullInfo info) {
    return info == null || info.giftSettings == null || info.giftSettings.acceptedGiftTypes == null || info.giftSettings.acceptedGiftTypes.premiumSubscription;
  }

  // Look

  public static int softColor () {
    return Theme.isDark() ? 0xff3a1f2b : 0xfffde8f0;
  }

  private static final Rect cakeRect = new Rect();

  public static void drawCake (Canvas c, int left, int top, int size) {
    cakeRect.set(left, top, left + size, top + size);
    Emoji.instance().draw(c, Emoji.instance().getEmojiInfo(CAKE), cakeRect);
  }

  /** diagnostics builds: the people a test put in */
  public static boolean test;
}
