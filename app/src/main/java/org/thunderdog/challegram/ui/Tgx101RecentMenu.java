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

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.ContentPreview;
import org.thunderdog.challegram.data.Tgx101Peek;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.widget.AvatarView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import tgx.td.ChatPosition;

/**
 * TGx101 «Быстрый переход между чатами» (user 2026-12-31, mockup 1А, from Plus): hold «back» in a chat — the chats opened last;
 * a tap (or the same finger lifted over a row) goes straight there, and «back» then leads where it led from here.
 */
final class Tgx101RecentMenu extends Tgx101HoldMenu {
  private static final int KEPT = 16;

  private final List<TdApi.Chat> chats;
  private final List<AvatarView> avatars = new ArrayList<>();

  // What was opened

  private static String key (Tdlib tdlib) {
    return "tgx101_recent_chats_" + tdlib.id();
  }

  private static Set<Long> recent (Tdlib tdlib) {
    Set<Long> ids = new LinkedHashSet<>();
    String value = Settings.instance().pmc().getString(key(tdlib), "");
    if (!TextUtils.isEmpty(value)) {
      for (String part : value.split(",")) {
        try {
          ids.add(Long.parseLong(part));
        } catch (NumberFormatException ignored) { }
      }
    }
    return ids;
  }

  /** A chat was opened: it is the first of the last ones */
  private static boolean isOn () {
    return Settings.instance().tgx101Try(Settings.TGX101_TRY_RECENT);
  }

  static void opened (Tdlib tdlib, long chatId) {
    if (chatId == 0 || !isOn()) return;
    StringBuilder b = new StringBuilder().append(chatId);
    int count = 1;
    for (long id : recent(tdlib)) {
      if (id == chatId) continue;
      if (++count > KEPT) break;
      b.append(',').append(id);
    }
    Settings.instance().pmc().putString(key(tdlib), b.toString());
  }

  /** The last chats without the open one; a new install has none yet — the top of the chat list fills up */
  private static List<TdApi.Chat> list (Tdlib tdlib, long currentChatId, int max) {
    List<TdApi.Chat> chats = new ArrayList<>();
    Set<Long> ids = recent(tdlib);
    final List<Long> top = new ArrayList<>();
    tdlib.chatList(ChatPosition.CHAT_LIST_MAIN).iterate(chat -> {
      if (top.size() < max + KEPT) top.add(chat.id);
    });
    ids.addAll(top);
    for (long id : ids) {
      if (id == currentChatId) continue;
      TdApi.Chat chat = tdlib.chat(id);
      if (chat == null || chat.positions == null || chat.positions.length == 0) continue; // left or deleted since
      chats.add(chat);
      if (chats.size() == max) break;
    }
    return chats;
  }

  static boolean show (MessagesController c, View back) {
    if (!isOn()) return false;
    int rowHeight = Settings.tgx101MenuRow(60f);
    int room = Screen.currentActualHeight() - org.thunderdog.challegram.navigation.HeaderView.getSize(true) - Screen.dp(120f);
    int max = Math.max(3, Math.min(7, room / rowHeight));
    List<TdApi.Chat> chats = list(c.tdlib(), c.getChatId(), max);
    if (chats.isEmpty()) return false;
    org.thunderdog.challegram.Tgx101Diag.mark("recent chats: " + chats.size() + " shown");
    new Tgx101RecentMenu(c, back, chats);
    return true;
  }

  private Tgx101RecentMenu (MessagesController c, View back, List<TdApi.Chat> chats) {
    super(c, back, false, null, true);
    this.chats = chats;
    int[] at = new int[2];
    back.getLocationOnScreen(at);
    FrameLayout.LayoutParams cp = (FrameLayout.LayoutParams) card.getLayoutParams();
    cp.width = Math.min(Math.round(Screen.dp(300f) * Math.max(1f, Settings.tgx101UiScale())), Screen.currentWidth() - Screen.dp(24f));
    cp.gravity = Gravity.TOP | (Lang.rtl() ? Gravity.RIGHT : Gravity.LEFT);
    cp.leftMargin = cp.rightMargin = Screen.dp(10f);
    cp.bottomMargin = 0;
    cp.topMargin = at[1] + back.getHeight() + Screen.dp(4f);
    // (user 2026-12-31 «стрелка должна поворачиваться вниз, и из неё выезжает меню»)
    turned = back;
    turnBy = Lang.rtl() ? 90f : -90f;
    open();
  }

  @Override
  protected void mainPage () {
    TextView title = Tgx101SavedHomeController.text(c.context(), 13f, Theme.textDecentColor(), true);
    Settings.tgx101MenuText(title, 13f);
    title.setText(Lang.getString(R.string.Tgx101RecentChats));
    title.setPadding(Screen.dp(16f), Screen.dp(4f), Screen.dp(16f), Screen.dp(4f));
    title.setGravity(Lang.gravity());
    card.addView(title, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    for (TdApi.Chat chat : chats) {
      row(rowOf(chat), Settings.tgx101MenuRow(60f), () -> dismissThen(() -> go(chat)));
    }
  }

  private void go (TdApi.Chat chat) {
    if (c.isDestroyed()) return;
    org.thunderdog.challegram.Tgx101Diag.mark("recent chats: jump");
    // in this chat's place: «back» leads where it led from here
    c.tdlib().ui().openChat(c, chat, new TdlibUi.ChatOpenParameters().removeDuplicates());
  }

  @Override
  protected void onDismissed () {
    for (AvatarView avatar : avatars) avatar.performDestroy();
    avatars.clear();
  }

  private View rowOf (TdApi.Chat chat) {
    final Context context = c.context();
    final Tdlib tdlib = c.tdlib();
    final boolean rtl = Lang.rtl();

    LinearLayout r = new LinearLayout(context);
    r.setOrientation(LinearLayout.HORIZONTAL);
    r.setGravity(Gravity.CENTER_VERTICAL);
    r.setPadding(Screen.dp(12f), 0, Screen.dp(14f), 0);

    AvatarView avatar = new AvatarView(context);
    avatar.setNeedFull(false);
    if (tdlib.isSelfChat(chat)) avatar.setUser(tdlib, tdlib.myUserId(), true); // «Saved Messages»: the bookmark, not my photo
    else avatar.setChat(tdlib, chat);
    avatars.add(avatar);

    LinearLayout texts = new LinearLayout(context);
    texts.setOrientation(LinearLayout.VERTICAL);
    TextView name = Tgx101SavedHomeController.text(context, 15f, Theme.textAccentColor(), true);
    Settings.tgx101MenuText(name, 15f);
    name.setText(org.thunderdog.challegram.emoji.Emoji.instance().replaceEmoji(tdlib.chatTitle(chat)));
    line(name);
    texts.addView(name, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    String words = preview(tdlib, chat);
    if (!TextUtils.isEmpty(words)) {
      TextView under = Tgx101SavedHomeController.text(context, 13f, Theme.textDecentColor(), false);
      Settings.tgx101MenuText(under, 13f);
      under.setText(org.thunderdog.challegram.emoji.Emoji.instance().replaceEmoji(words));
      line(under);
      texts.addView(under, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    LinearLayout end = new LinearLayout(context);
    end.setOrientation(LinearLayout.VERTICAL);
    end.setGravity(rtl ? Gravity.LEFT : Gravity.RIGHT);
    if (chat.lastMessage != null) {
      TextView time = Tgx101SavedHomeController.text(context, 12f, Theme.textDecentColor(), false);
      Settings.tgx101MenuText(time, 12f);
      time.setText(Lang.timeOrDateShort(chat.lastMessage.date, TimeUnit.SECONDS));
      time.setSingleLine(true);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      p.gravity = rtl ? Gravity.LEFT : Gravity.RIGHT; // (a full-width child is left out of the column's width: the time was cut)
      end.addView(time, p);
    }
    if (chat.unreadCount > 0 || chat.isMarkedAsUnread) {
      final boolean loud = tdlib.chatNotificationsEnabled(chat);
      TextView count = Tgx101SavedHomeController.text(context, 12f, Theme.getColor(loud ? ColorId.badgeText : ColorId.badgeMutedText), true);
      Settings.tgx101MenuText(count, 12f);
      count.setText(chat.unreadCount > 0 ? Strings.buildCounter(chat.unreadCount) : " ");
      count.setSingleLine(true);
      count.setGravity(Gravity.CENTER);
      count.setMinWidth(Screen.dp(20f));
      count.setPadding(Screen.dp(6f), Screen.dp(1f), Screen.dp(6f), Screen.dp(1f));
      GradientDrawable bg = new GradientDrawable();
      bg.setColor(Theme.getColor(loud ? ColorId.badge : ColorId.badgeMuted));
      bg.setCornerRadius(Screen.dp(20f));
      me.vkryl.android.ViewUtils.setBackground(count, bg);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      p.topMargin = Screen.dp(3f);
      p.gravity = rtl ? Gravity.LEFT : Gravity.RIGHT;
      end.addView(count, p);
    }

    LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(Screen.dp(42f), Screen.dp(42f));
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    tp.leftMargin = tp.rightMargin = Screen.dp(12f);
    LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    if (rtl) {
      r.addView(end, ep);
      r.addView(texts, tp);
      r.addView(avatar, ap);
    } else {
      r.addView(avatar, ap);
      r.addView(texts, tp);
      r.addView(end, ep);
    }
    return r;
  }

  private static void line (TextView view) {
    view.setSingleLine(true);
    view.setEllipsize(TextUtils.TruncateAt.END);
    view.setGravity(Lang.gravity());
  }

  /** nothing of a chat that is hidden from eyes or behind a passcode */
  private static String preview (Tdlib tdlib, TdApi.Chat chat) {
    if (chat.lastMessage == null || Tgx101Peek.isOn() || tdlib.hasPasscode(chat)) return null;
    try {
      ContentPreview preview = ContentPreview.getChatListPreview(tdlib, chat.id, chat.lastMessage, true);
      return preview.buildText(true).replace('\n', ' ');
    } catch (Throwable t) {
      return null;
    }
  }
}
