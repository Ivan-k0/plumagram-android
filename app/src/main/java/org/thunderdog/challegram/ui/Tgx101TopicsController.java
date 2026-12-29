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

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.chat.ChatHeaderView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.ContentPreview;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibDelegate;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.core.StringUtils;

/**
 * TGx101: forum groups (groups with topics) open as a list of topics, like in the official apps.
 * A topic opens as a regular chat limited to that topic. Admins and members with the right can
 * create topics; admins can rename, pin, close, hide General and delete them.
 */
public class Tgx101TopicsController extends RecyclerViewController<Tgx101TopicsController.Args> implements org.thunderdog.challegram.navigation.MoreDelegate, ChatHeaderView.Callback {
  public static class Args {
    public final TdApi.Chat chat;
    public final @Nullable TdApi.ChatList chatList;

    public Args (TdApi.Chat chat, @Nullable TdApi.ChatList chatList) {
      this.chat = chat;
      this.chatList = chatList;
    }
  }

  // The colours Telegram offers for topic icons
  private static final int[] ICON_COLORS = {0x6FB9F0, 0xFFD67E, 0xCB86DB, 0x8EEE98, 0xFF93B2, 0xFB6F5F};
  private static final int PAGE_SIZE = 100;

  // Entry points

  /** Whether opening this chat should show its topics instead of one mixed feed. */
  public static boolean shouldOpenTopics (Tdlib tdlib, TdApi.Chat chat) {
    return chat != null && chat.viewAsTopics && tdlib.isForum(chat.id);
  }

  public static void open (TdlibDelegate context, TdApi.Chat chat, @Nullable TdApi.ChatList chatList) {
    Tgx101TopicsController c = new Tgx101TopicsController(context.context(), context.tdlib());
    c.setArguments(new Args(chat, chatList));
    context.context().navigation().navigateTo(c);
  }

  /** "Show topics" from a forum opened as one feed: remembers the choice and opens the list. */
  public static void showTopics (ViewController<?> context, TdApi.Chat chat) {
    context.tdlib().send(new TdApi.ToggleChatViewAsTopics(chat.id, true), (ok, error) -> { });
    open(context, chat, null);
  }

  /**
   * (approved mockup «Группы с темами», Б — user 2026-10-22): «Topics | Feed» swaps the two screens in place — the one being
   * left is taken out of the stack once the other has come, so back leads to the chat list from either
   */
  public static void dropWhenReplaced (ViewController<?> from) {
    dropWhenReplaced(from, 0);
  }

  /** {@code byChatId} — only when it is this chat's screen that came over it, 0 — any */
  private static void dropWhenReplaced (ViewController<?> from, long byChatId) {
    final long until = android.os.SystemClock.uptimeMillis() + 4000;
    // (user 2026-10-22 «порой нужно нажать назад 3–4 раза, чтобы выйти из супергруппы»): taken now — a screen covered by the
    // next one is detached from the navigation (navigationController() is null then), and the check gave up: every
    // «Topics → Feed» left the topics under the feed
    final org.thunderdog.challegram.navigation.NavigationController nav = from.navigationController() != null ? from.navigationController() : from.context().navigation();
    if (nav == null) return;
    Runnable check = new Runnable() {
      @Override
      public void run () {
        if (from.isDestroyed()) return;
        org.thunderdog.challegram.navigation.NavigationStack stack = nav.getStack();
        int index = stack.indexOf(from);
        if (index == -1) return;
        if (!nav.isAnimating() && index < stack.size() - 1) {
          ViewController<?> over = stack.get(index + 1);
          if (byChatId != 0 && !(over instanceof MessagesController && over.getChatId() == byChatId)) return;
          org.thunderdog.challegram.Tgx101Diag.mark("topics: " + from.getClass().getSimpleName() + " taken out of the stack, replaced");
          stack.destroy(index);
          return;
        }
        if (android.os.SystemClock.uptimeMillis() < until) UI.post(this, 50);
      }
    };
    UI.post(check, 50);
  }

  /** The group's topics screen right under {@code feed} in the stack, or null */
  private static @Nullable Tgx101TopicsController topicsUnder (ViewController<?> feed, long chatId) {
    org.thunderdog.challegram.navigation.NavigationController nav = feed.navigationController() != null ? feed.navigationController() : feed.context().navigation();
    if (nav == null) return null;
    org.thunderdog.challegram.navigation.NavigationStack stack = nav.getStack();
    int index = stack.indexOf(feed);
    ViewController<?> below = index > 0 ? stack.get(index - 1) : null;
    return below instanceof Tgx101TopicsController && ((Tgx101TopicsController) below).getChatId() == chatId ? (Tgx101TopicsController) below : null;
  }

  /** A group's feed always has its topics under it, so back from the feed leads to the topics, and from them to the chats */
  public static void ensureTopicsUnder (ViewController<?> feed, TdApi.Chat chat) {
    if (topicsUnder(feed, chat.id) != null) return;
    org.thunderdog.challegram.navigation.NavigationController nav = feed.navigationController() != null ? feed.navigationController() : feed.context().navigation();
    if (nav == null || nav.getStack().getCurrent() != feed) return;
    Tgx101TopicsController c = new Tgx101TopicsController(feed.context(), feed.tdlib());
    c.setArguments(new Args(chat, null));
    nav.getStack().insertBack(c);
    org.thunderdog.challegram.Tgx101Diag.mark("topics: put under the group's feed");
  }

  /** From a forum's one feed to its topics: back to the topics under it */
  public static void switchToTopics (ViewController<?> feed, TdApi.Chat chat) {
    feed.tdlib().send(new TdApi.ToggleChatViewAsTopics(chat.id, true), (ok, error) -> { });
    if (topicsUnder(feed, chat.id) != null) {
      feed.navigateBack();
      return;
    }
    Tgx101TopicsController c = new Tgx101TopicsController(feed.context(), feed.tdlib());
    c.setArguments(new Args(chat, null));
    c.forceFastAnimationOnce();
    feed.context().navigation().navigateTo(c);
    dropWhenReplaced(feed);
  }

  // Topics as tabs over the chat (approved mockup «Вкладки тем», Б — user 2026-12-27; MagiX → Functions, off by default).
  // This screen stands under the open topic anyway and knows every topic, its count and what was read: the tabs show its list

  private @Nullable Runnable tabsListener;
  private final List<Integer> tabsOrder = new ArrayList<>(); // as it was when the first topic opened: tabs don't run from under the finger
  private int tabsScroll = -1;

  /** the topics' screen of this group in the stack, the one the tabs are taken from */
  public static @Nullable Tgx101TopicsController tabsSource (ViewController<?> chat, long chatId) {
    org.thunderdog.challegram.navigation.NavigationController nav = chat.navigationController() != null ? chat.navigationController() : chat.context().navigation();
    if (nav == null) return null;
    org.thunderdog.challegram.navigation.NavigationStack stack = nav.getStack();
    for (int i = stack.size() - 1; i >= 0; i--) {
      ViewController<?> c = stack.get(i);
      if (c == null || c.isDestroyed() || c.tdlib() != chat.tdlib() || c.getChatId() != chatId) continue;
      if (c instanceof Tgx101TopicsController) return (Tgx101TopicsController) c;
      Tgx101TopicsController held = c instanceof MessagesController ? ((MessagesController) c).tgx101HeldTopics() : null;
      if (held != null) return held;
    }
    return null;
  }

  /** opened past the topics' screen (a notification, a link): one is made for the tabs alone, it never enters the stack */
  public static Tgx101TopicsController ensureTabsSource (ViewController<?> chat, TdApi.Chat of) {
    Tgx101TopicsController c = tabsSource(chat, of.id);
    if (c == null) {
      c = new Tgx101TopicsController(chat.context(), chat.tdlib());
      c.setArguments(new Args(of, null));
      c.offStack = true;
    }
    c.getValue(); // made ahead: it loads its list
    return c;
  }

  // (Zari, user 2026-12-29 «да, только для режима вкладок»): with the topics as tabs back from the chat leads to the chats,
  // the list of topics isn't shown on the way. The list leaves the stack once a chat with tabs has come over it, and lives
  // on as long as such a chat of the group does: it is destroyed with the last of them
  private final java.util.Set<MessagesController> tabsHolders = new java.util.HashSet<>();
  private boolean offStack; // the chats with tabs own it, not the navigation

  public void hold (MessagesController chat) {
    tabsHolders.add(chat);
  }

  public void release (MessagesController chat) {
    if (tabsHolders.remove(chat) && tabsHolders.isEmpty() && offStack && !isDestroyed()) destroy();
  }

  /** the open chat with tabs has come: the list under it is no longer a step on the way back */
  public void leaveStackUnder (MessagesController chat) {
    if (offStack) return;
    final org.thunderdog.challegram.navigation.NavigationController nav = context().navigation();
    if (nav == null) return;
    final long until = android.os.SystemClock.uptimeMillis() + 4000;
    new Runnable() {
      @Override
      public void run () {
        if (offStack || isDestroyed() || !tabsHolders.contains(chat)) return;
        org.thunderdog.challegram.navigation.NavigationStack stack = nav.getStack();
        int index = stack.indexOf(Tgx101TopicsController.this);
        if (index == -1 || stack.getCurrent() != chat || nav.isAnimating()) {
          if (index != -1 && android.os.SystemClock.uptimeMillis() < until) UI.post(this, 50);
          return;
        }
        if (stack.remove(index) == null) return;
        offStack = true;
        org.thunderdog.challegram.Tgx101Diag.mark("topics: the list left the stack, back leads past it");
      }
    }.run();
  }

  public void setTabsListener (@Nullable Runnable listener) {
    tabsListener = listener;
  }

  public void removeTabsListener (Runnable listener) {
    if (tabsListener == listener) tabsListener = null; // the next chat may have taken the place already
  }

  public int tabsScroll () {
    return tabsScroll;
  }

  public void setTabsScroll (int scroll) {
    tabsScroll = scroll;
  }

  public List<org.thunderdog.challegram.component.chat.Tgx101TopicTabs.Tab> tabs (int openTopicId) {
    return tabs(tdlib, getArgumentsStrict().chat.id, topics, tabsOrder, openTopicId);
  }

  /** what is known before the topics' screen is there */
  public static List<org.thunderdog.challegram.component.chat.Tgx101TopicTabs.Tab> cachedTabs (Tdlib tdlib, long chatId, int openTopicId) {
    List<TdApi.ForumTopic> known = cachedTopics.get(cacheKey(tdlib, chatId));
    return tabs(tdlib, chatId, known != null ? known : new ArrayList<>(), new ArrayList<>(), openTopicId);
  }

  private static List<org.thunderdog.challegram.component.chat.Tgx101TopicTabs.Tab> tabs (Tdlib tdlib, long chatId, List<TdApi.ForumTopic> topics, List<Integer> order, int openTopicId) {
    // the ones known keep their places, a new one comes first after the pinned
    android.util.SparseArray<TdApi.ForumTopic> byId = new android.util.SparseArray<>();
    int pinned = 0;
    for (TdApi.ForumTopic topic : topics) {
      byId.put(topic.info.forumTopicId, topic);
      if (topic.isPinned) pinned++;
    }
    if (order.isEmpty()) {
      for (TdApi.ForumTopic topic : topics) order.add(topic.info.forumTopicId);
    } else if (!topics.isEmpty()) {
      for (int i = order.size() - 1; i >= 0; i--) if (byId.get(order.get(i)) == null) order.remove(i);
      boolean firstPage = order.size() == PAGE_SIZE && topics.size() > PAGE_SIZE; // the rest of a big group came: to the end
      for (int i = topics.size() - 1; i >= 0; i--) {
        int id = topics.get(i).info.forumTopicId;
        if (!order.contains(id)) order.add(firstPage ? PAGE_SIZE : Math.min(pinned, order.size()), id);
      }
    }
    List<org.thunderdog.challegram.component.chat.Tgx101TopicTabs.Tab> tabs = new ArrayList<>(order.size() + 1);
    boolean openShown = openTopicId == org.thunderdog.challegram.component.chat.Tgx101TopicTabs.ALL;
    for (int id : order) {
      TdApi.ForumTopic topic = byId.get(id);
      if (topic == null || (topic.info.isHidden && id != openTopicId)) continue;
      if (id == openTopicId) openShown = true;
      tabs.add(new org.thunderdog.challegram.component.chat.Tgx101TopicTabs.Tab(id, topic.info.name, topic.unreadCount, tdlib.topicMuteFor(chatId, topic.notificationSettings) > 0));
    }
    if (!openShown) { // not loaded yet: at least the open one
      String name = topicName(tdlib, chatId, new TdApi.MessageTopicForum(openTopicId), null);
      if (name != null) tabs.add(0, new org.thunderdog.challegram.component.chat.Tgx101TopicTabs.Tab(openTopicId, name, 0, false));
    }
    return tabs;
  }

  /** a tab was tapped over {@code from}: the topic opens in its place */
  public boolean openTab (ViewController<?> from, int topicId) {
    org.thunderdog.challegram.navigation.NavigationController nav = context().navigation();
    if (nav == null || nav.isAnimating() || context().isNavigationBusy() || nav.getCurrentStackItem() != from) return false;
    TdApi.ForumTopic topic = tgx101Topic(topicId);
    if (topicId != org.thunderdog.challegram.component.chat.Tgx101TopicTabs.ALL && topic == null) return false;
    org.thunderdog.challegram.Tgx101Diag.mark("topics: tab " + topicId);
    int left = tgx101WatchedTopicId;
    if (topic != null) {
      tgx101KeepOwnRead(topic);
      openTopic(topic, true);
    } else {
      tgx101WatchTopic(0);
      openFeed(true);
    }
    // the count of the topic just left: what was read there reaches the server in a moment, as on the way back from it
    tgx101RefreshTopic(left);
    UI.removePendingRunnable(tgx101Reload);
    UI.post(tgx101Reload, 1500);
    dropWhenReplaced(from, getArgumentsStrict().chat.id);
    return true;
  }

  private void rowsChanged () {
    if (adapter != null) adapter.notifyDataSetChanged();
    if (tabsListener != null) tabsListener.run();
  }

  // The last topics seen per group: the topics screen opens with them at once (0.2.242: «Feed → Topics» waited ~0.4 s)
  private static final java.util.Map<String, List<TdApi.ForumTopic>> cachedTopics = new java.util.concurrent.ConcurrentHashMap<>();

  private static String cacheKey (Tdlib tdlib, long chatId) {
    return tdlib.id() + ":" + chatId;
  }

  /** The first page of a group's topics, fetched while its feed is open — «Topics» then opens with them in place */
  public static void prefetch (Tdlib tdlib, long chatId) {
    String key = cacheKey(tdlib, chatId);
    if (cachedTopics.containsKey(key)) return;
    tdlib.send(new TdApi.GetForumTopics(chatId, "", 0, false, false, 0, 0, 0, PAGE_SIZE), (page, error) -> {
      if (page == null) return;
      List<TdApi.ForumTopic> list = new ArrayList<>();
      for (TdApi.ForumTopic topic : page.topics) list.add(topic);
      cachedTopics.put(key, list);
    });
  }

  // The chat list's line of a group's latest topics (as in the official app): «⁉️ НЕПОЛАДКИ   # ПОЛЕМИКА   💰 КУПЛЮ», the last
  // message's topic first; by account and group, rebuilt when the group's last message changes
  private static final java.util.Map<String, Object[]> recentLines = new java.util.concurrent.ConcurrentHashMap<>(); // {lastMessageId, line, the leading topic, when it was asked for}
  private static final long RECENT_LINE_MS = 5 * 60_000L; // a topic renamed or removed shows by then
  private static final java.util.Set<String> recentLoading = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

  public static @Nullable String recentTopicsLine (Tdlib tdlib, TdApi.Chat chat, @Nullable Runnable onLoaded) {
    if (chat == null || chat.lastMessage == null) return null;
    final String key = cacheKey(tdlib, chat.id);
    final long lastId = chat.lastMessage.id;
    Object[] entry = recentLines.get(key);
    if (entry != null && (Long) entry[0] == lastId) return (String) entry[1];
    final TdApi.MessageTopic lastTopic = chat.lastMessage.topicId;
    final int lastTopicId = lastTopic instanceof TdApi.MessageTopicForum ? ((TdApi.MessageTopicForum) lastTopic).forumTopicId : 0;
    // one more message in the topic that leads already: the line is the same, the server isn't asked (a busy group asked it
    // on every message). A renamed topic comes as a message of its own
    if (entry != null && lastTopicId != 0 && lastId > (Long) entry[0] && lastTopicId == (Integer) entry[2] && android.os.SystemClock.elapsedRealtime() - (Long) entry[3] < RECENT_LINE_MS &&
        chat.lastMessage.content != null && chat.lastMessage.content.getConstructor() != TdApi.MessageForumTopicEdited.CONSTRUCTOR) {
      recentLines.put(key, new Object[] {lastId, entry[1], entry[2], entry[3]});
      return (String) entry[1];
    }
    if (recentLoading.add(key)) {
      tdlib.send(new TdApi.GetForumTopics(chat.id, "", 0, false, false, 0, 0, 0, 4), (page, error) -> UI.post(() -> { // the emoji cache is the UI thread's
        recentLoading.remove(key);
        if (page == null || page.topics.length == 0) return;
        List<TdApi.ForumTopic> list = new ArrayList<>();
        for (TdApi.ForumTopic topic : page.topics) list.add(topic);
        // the last message's topic leads
        if (lastTopic instanceof TdApi.MessageTopicForum) {
          int id = ((TdApi.MessageTopicForum) lastTopic).forumTopicId;
          for (int i = 0; i < list.size(); i++) {
            if (list.get(i).info.forumTopicId == id) {
              list.add(0, list.remove(i));
              break;
            }
          }
        }
        Runnable build = () -> {
          StringBuilder b = new StringBuilder();
          for (int i = 0; i < Math.min(3, list.size()); i++) {
            TdApi.ForumTopicInfo info = list.get(i).info;
            if (b.length() > 0) b.append("   ");
            String emoji = info.icon != null && info.icon.customEmojiId != 0 ? iconEmoji.get(info.icon.customEmojiId) : null;
            b.append(emoji != null ? emoji : "#").append(' ').append(info.name);
          }
          recentLines.put(key, new Object[] {lastId, b.toString(), lastTopicId, android.os.SystemClock.elapsedRealtime()});
          if (onLoaded != null) UI.post(onLoaded);
        };
        // their emoji first, so the line is built once
        List<Long> missing = new ArrayList<>();
        for (TdApi.ForumTopic topic : list) {
          long id = topic.info.icon != null ? topic.info.icon.customEmojiId : 0;
          if (id != 0 && iconEmoji.get(id) == null) missing.add(id);
        }
        if (missing.isEmpty()) {
          build.run();
          return;
        }
        long[] ids = new long[missing.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = missing.get(i);
        tdlib.send(new TdApi.GetCustomEmojiStickers(ids), (stickers, error2) -> {
          if (stickers != null) {
            UI.post(() -> {
              for (TdApi.Sticker sticker : stickers.stickers) {
                if (sticker.fullType instanceof TdApi.StickerFullTypeCustomEmoji && !StringUtils.isEmpty(sticker.emoji)) {
                  iconEmoji.put(((TdApi.StickerFullTypeCustomEmoji) sticker.fullType).customEmojiId, sticker.emoji);
                }
              }
              build.run();
            });
          } else {
            build.run();
          }
        });
      }));
    }
    return entry != null ? (String) entry[1] : null; // the old line until the new one comes
  }

  // Topic names for the chat list and the feed (mockup «Группы с темами»: «who · topic» under a forum's name), by account
  private static final java.util.Map<String, String> topicNames = new java.util.concurrent.ConcurrentHashMap<>();
  private static final java.util.Set<String> topicNamesLoading = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

  public static void noteTopicName (Tdlib tdlib, TdApi.ForumTopicInfo info) {
    if (!StringUtils.isEmpty(info.name)) topicNames.put(tdlib.id() + ":" + info.chatId + ":" + info.forumTopicId, info.name);
  }

  /** The topic's name, or null while it loads — {@code onLoaded} runs on the UI thread once it's known */
  public static @Nullable String topicName (Tdlib tdlib, long chatId, @Nullable TdApi.MessageTopic topicId, @Nullable Runnable onLoaded) {
    if (!(topicId instanceof TdApi.MessageTopicForum)) return null;
    int id = ((TdApi.MessageTopicForum) topicId).forumTopicId;
    String key = tdlib.id() + ":" + chatId + ":" + id;
    String name = topicNames.get(key);
    if (name != null) return name;
    if (topicNamesLoading.add(key)) {
      tdlib.send(new TdApi.GetForumTopic(chatId, id), (topic, error) -> {
        topicNamesLoading.remove(key);
        if (topic == null || StringUtils.isEmpty(topic.info.name)) return;
        topicNames.put(key, topic.info.name);
        if (onLoaded != null) UI.post(onLoaded);
      });
    }
    return null;
  }

  /** In a chat opened for one topic, the header shows the topic name with the group name below. */
  public static void bindTopicHeader (ViewController<?> context, ChatHeaderView header, TdApi.Chat chat, @Nullable TdApi.MessageTopic topicId) {
    if (!(topicId instanceof TdApi.MessageTopicForum) || header == null) return;
    int forumTopicId = ((TdApi.MessageTopicForum) topicId).forumTopicId;
    String known = topicName(context.tdlib(), chat.id, topicId, null);
    TdApi.ForumTopic state = context instanceof MessagesController ? ((MessagesController) context).tgx101TopicState(chat.id) : null;
    if (state != null) showTopicHeader(context, header, chat, state); // from the list: name, icon and mute at once
    else if (known != null) header.setText(known, context.tdlib().chatTitle(chat)); // at once, not the group's name first
    context.tdlib().send(new TdApi.GetForumTopic(chat.id, forumTopicId), (topic, error) -> {
      if (topic == null) return;
      context.runOnUiThreadOptional(() -> {
        // (user video 2026-10-29 20:42: a private chat showed «Xiaomi Club» in its header after that group's topics were
        // visited): the chat screen is reused for the next chat — a topic's name that came late was written over the
        // header of a chat that was no topic at all. It goes only on the topic it was asked for
        if (!stillShowsTopic(context, chat.id, forumTopicId)) return;
        noteTopicName(context.tdlib(), topic.info);
        showTopicHeader(context, header, chat, topic);
        long emojiId = topic.info.icon != null ? topic.info.icon.customEmojiId : 0;
        if (emojiId != 0 && iconEmoji.get(emojiId) == null) {
          context.tdlib().send(new TdApi.GetCustomEmojiStickers(new long[] {emojiId}), (stickers, error2) -> context.runOnUiThreadOptional(() -> {
            if (stickers == null || stickers.stickers.length == 0 || StringUtils.isEmpty(stickers.stickers[0].emoji)) return;
            iconEmoji.put(emojiId, stickers.stickers[0].emoji);
            if (stillShowsTopic(context, chat.id, forumTopicId)) showTopicHeader(context, header, chat, topic);
          }));
        }
      });
    });
  }

  private static final int[] TOPIC_COLORS = {0xFB6F5F, 0xFFD67E, 0xCB86DB, 0x8EEE98, 0x8EEE98, 0x6FB9F0, 0xFF93B2}; // by the built-in accent colours' ids

  /** the topic's name, its own icon as in the list (the group's photo stood there for every topic) and its own mute */
  public static void showTopicHeader (ViewController<?> context, ChatHeaderView header, TdApi.Chat chat, TdApi.ForumTopic topic) {
    TdApi.ForumTopicInfo info = topic.info;
    header.setText(info.name, context.tdlib().chatTitle(chat));
    header.setShowMute(context.tdlib().topicMuteFor(chat.id, topic.notificationSettings) > 0);
    int accent = org.thunderdog.challegram.telegram.TdlibAccentColor.InternalId.INACTIVE;
    if (!info.isGeneral && info.icon != null) {
      for (int i = 0; i < TOPIC_COLORS.length; i++) {
        if (TOPIC_COLORS[i] == (info.icon.color & 0xffffff)) {
          accent = i;
          break;
        }
      }
    }
    String emoji = info.icon != null && info.icon.customEmojiId != 0 ? iconEmoji.get(info.icon.customEmojiId) : null;
    header.getAvatarReceiver().requestPlaceholder(context.tdlib(), new org.thunderdog.challegram.data.AvatarPlaceholder.Metadata(
      new org.thunderdog.challegram.telegram.TdlibAccentColor(accent),
      new org.thunderdog.challegram.util.text.Letters(emoji != null ? emoji : info.isGeneral ? "#" : firstLetter(info.name))
    ), org.thunderdog.challegram.loader.AvatarReceiver.Options.FULL_SIZE | org.thunderdog.challegram.loader.AvatarReceiver.Options.FORCE_FORUM);
  }

  private static boolean stillShowsTopic (ViewController<?> context, long chatId, int forumTopicId) {
    if (context.isDestroyed() || context.getChatId() != chatId) return false;
    if (context instanceof MessagesController) {
      TdApi.MessageTopic now = ((MessagesController) context).getMessageTopicId();
      return now instanceof TdApi.MessageTopicForum && ((TdApi.MessageTopicForum) now).forumTopicId == forumTopicId;
    }
    return true;
  }

  public Tgx101TopicsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101Topics;
  }

  @Override
  public long getChatId () {
    return getArgumentsStrict().chat.id;
  }

  @Override
  public CharSequence getName () {
    return tdlib.chatTitle(getArgumentsStrict().chat);
  }

  private final List<TdApi.ForumTopic> topics = new ArrayList<>();
  private final List<Object> rows = new ArrayList<>();
  private static final Object ROW_SWITCH = new Object(), ROW_EMPTY = new Object();
  private TopicsAdapter adapter;
  private boolean loaded, needReload, tgx101Listening;
  private int loadGeneration;
  private ChatHeaderView headerCell;
  private @Nullable String searchQuery;
  // a topic's own emoji (its custom emoji icon's base emoji), by custom emoji id
  private static final android.util.LongSparseArray<String> iconEmoji = new android.util.LongSparseArray<>(); // shared: no letters flashing on the next visit

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    // the header as in the group's chat: its photo, name and members
    headerCell = new ChatHeaderView(context, tdlib, this);
    headerCell.setCallback(this);
    headerCell.setInnerMargins(Screen.dp(56f), Screen.dp(97f)); // room for «Feed» and ⋮ (the name ran under the search, 0.2.242)
    headerCell.setChat(tdlib, getArgumentsStrict().chat, null);
    // topics fetched ahead (from the feed's switch or an earlier visit): the list is there at once, refreshed behind it
    List<TdApi.ForumTopic> cached = cachedTopics.get(cacheKey(tdlib, getArgumentsStrict().chat.id));
    if (cached != null && !cached.isEmpty()) {
      topics.addAll(cached);
      loaded = true;
    }
    adapter = new TopicsAdapter();
    recyclerView.setAdapter(adapter);
    tgx101Listening = true;
    tdlib.listeners().subscribeToMessageUpdates(getArgumentsStrict().chat.id, tgx101Messages);
    tdlib.listeners().subscribeToChatUpdates(getArgumentsStrict().chat.id, tgx101Topics);
    tdlib.listeners().subscribeToSettingsUpdates(getArgumentsStrict().chat.id, tgx101Mute);
    tdlib.cache().subscribeToSupergroupUpdates(tgx.td.ChatId.toSupergroupId(getArgumentsStrict().chat.id), tgx101Members);
    // (user 2026-10-22 «свайп между темами и лентой — как в списке чатов, во время прокрутки, без ложных срабатываний»):
    // a clearly sideways swipe to the left brings the feed in from the right, following the finger, the switch's thumb
    // with it; past a third or flung it opens, else it slides back. Back from the feed is the usual swipe to the right
    recyclerView.addOnItemTouchListener(new RecyclerView.OnItemTouchListener() {
      private float downX, downY;
      private boolean tracking, active;
      private @Nullable android.view.VelocityTracker velocity;
      private final int slop = android.view.ViewConfiguration.get(context).getScaledTouchSlop();

      private float progress (RecyclerView rv, float x) {
        return Math.max(0f, downX - x - slop) / Math.max(1, rv.getWidth());
      }

      @Override
      public boolean onInterceptTouchEvent (@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
        if (velocity != null) velocity.addMovement(e);
        switch (e.getActionMasked()) {
          case android.view.MotionEvent.ACTION_DOWN:
            downX = e.getX();
            downY = e.getY();
            active = false;
            // not from the right edge: that is the system's back
            // (black box 2026-10-29 21:08 «системный жест назад не выходит из тем»): the system's back from the right edge
            // is a swipe to the left too — it pulled the feed in; the edge strip is the system's
            tracking = !inSearchMode() && downX < rv.getWidth() - Screen.dp(40f);
            if (velocity != null) velocity.recycle();
            velocity = android.view.VelocityTracker.obtain();
            velocity.addMovement(e);
            return false;
          case android.view.MotionEvent.ACTION_MOVE: {
            if (!tracking) return false;
            float dx = e.getX() - downX, dy = e.getY() - downY;
            if (dx > slop || Math.abs(dy) > Math.max(slop * 1.5f, -dx)) {
              tracking = false; // right is back, vertical scrolls the topics
              return false;
            }
            // (black box 2026-10-29 20:39 «свайп не работает»: 15 swipes to the left, 3 taken — they went 54–126 dp left and
            // 13–32 dp down, the list took them for a scroll before «twice as sideways» held): a swipe more sideways than
            // down is the feed's
            if (-dx > slop && -dx > Math.abs(dy) * 1.2f) {
              tracking = false;
              if (!startFeedDrag()) return false;
              active = true;
              tgx101FeedDrag(progress(rv, e.getX()));
              return true; // the list under the finger lets go
            }
            return false;
          }
          case android.view.MotionEvent.ACTION_UP:
          case android.view.MotionEvent.ACTION_CANCEL:
            tracking = false;
            return false;
        }
        return false;
      }

      @Override
      public void onTouchEvent (@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
        if (!active) return;
        if (velocity != null) velocity.addMovement(e);
        switch (e.getActionMasked()) {
          case android.view.MotionEvent.ACTION_MOVE:
            tgx101FeedDrag(progress(rv, e.getX()));
            break;
          case android.view.MotionEvent.ACTION_UP:
          case android.view.MotionEvent.ACTION_CANCEL: {
            active = false;
            float vx = 0f;
            if (velocity != null) {
              velocity.computeCurrentVelocity(1000);
              vx = velocity.getXVelocity();
            }
            float p = progress(rv, e.getX());
            // (same log: a quick swipe of 107 dp went back) — a fifth of the width or a light flick opens it
            boolean fling = Math.abs(vx) > Screen.dp(350f);
            boolean open = e.getActionMasked() == android.view.MotionEvent.ACTION_UP && (fling ? vx < 0 : p > .2f);
            endFeedDrag(open, Math.abs(vx));
            break;
          }
        }
      }

      @Override
      public void onRequestDisallowInterceptTouchEvent (boolean disallowIntercept) { }
    });
    buildRows();
    load();
  }

  private @Nullable org.thunderdog.challegram.component.chat.Tgx101TopicsSwitch topicsSwitch;

  @Override
  public boolean tgx101LenientBackSwipe () {
    return true; // back to the chats at an angle too (4PDA 2026-10-31)
  }

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  @Override
  public void onChatHeaderClick () {
    tdlib.ui().openChatProfile(this, getArgumentsStrict().chat, null, null);
  }

  // Header: search and ⋮

  @Override
  protected int getMenuId () {
    return R.id.menu_tgx101Topics; // its own: with «menu_search» the next screen's header («Add members») kept these buttons instead of the search
  }

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  @Override
  protected int getSearchHint () {
    return R.string.Tgx101TopicsSearchHint;
  }

  @Override
  public void fillMenuItems (int id, org.thunderdog.challegram.navigation.HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_tgx101Topics) {
      // (user 2026-11-08 «иконку поиска — на иконку Лента»): the search goes into ⋮
      org.thunderdog.challegram.navigation.HeaderButton feedButton = header.addButton(menu, R.id.menu_btn_tgx101Feed, R.drawable.baseline_format_list_bulleted_type_24, getHeaderIconColorId(), this, Screen.dp(48f));
      feedButton.setTag(Lang.getString(R.string.Tgx101FeedButton));
      feedButton.tgx101SetSwipeHint(1); // the feed lies to the right — a swipe left brings it
      header.addMoreButton(menu, this);
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, this);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_tgx101Feed) {
      openAllMessages();
    } else if (id == R.id.menu_btn_search) {
      if (headerView != null) headerView.openSearchMode();
    } else if (id == R.id.menu_btn_clear) {
      clearSearchInput();
    } else if (id == R.id.menu_btn_more) {
      List<Integer> ids = new ArrayList<>();
      List<String> titles = new ArrayList<>();
      List<Integer> icons = new ArrayList<>();
      if (canCreateTopics()) {
        ids.add(R.id.btn_tgx101TopicNew); titles.add(Lang.getString(R.string.Tgx101TopicNew)); icons.add(R.drawable.baseline_add_24);
      }
      ids.add(R.id.btn_mute); titles.add(Lang.getString(R.string.Notifications)); icons.add(tdlib.chatNotificationsEnabled(getArgumentsStrict().chat.id) ? R.drawable.baseline_notifications_24 : R.drawable.baseline_notifications_off_24);
      ids.add(R.id.btn_tgx101TopicsSearch); titles.add(Lang.getString(R.string.Search)); icons.add(R.drawable.baseline_search_24);
      ids.add(R.id.btn_tgx101TopicsInfo); titles.add(Lang.getString(R.string.GroupInfo)); icons.add(R.drawable.baseline_info_24);
      ids.add(R.id.btn_reportChat); titles.add(Lang.getString(R.string.Report)); icons.add(R.drawable.baseline_report_24);
      ids.add(R.id.btn_tgx101TopicsLeave); titles.add(Lang.getString(R.string.LeaveMegaMenu)); icons.add(R.drawable.baseline_logout_24);
      showMore(toArray(ids), titles.toArray(new String[0]), toArray(icons));
    }
  }

  @Override
  public void onMoreItemPressed (int id) {
    TdApi.Chat chat = getArgumentsStrict().chat;
    if (id == R.id.btn_tgx101TopicsSearch) {
      if (headerView != null) headerView.openSearchMode();
      return;
    }
    if (id == R.id.btn_mute) {
      tdlib.ui().showMuteOptions(this, chat.id, true, () -> {
        rowsChanged();
      });
    } else if (id == R.id.btn_tgx101TopicNew) {
      createTopic();
    } else if (id == R.id.btn_tgx101TopicsInfo) {
      onChatHeaderClick();
    } else if (id == R.id.btn_reportChat) {
      TdlibUi.reportChats(this, new long[] {chat.id}, null, null);
    } else if (id == R.id.btn_tgx101TopicsLeave) {
      tdlib.ui().showDeleteChatConfirm(this, chat.id);
    }
  }

  @Override
  protected void onSearchInputChanged (String query) {
    super.onSearchInputChanged(query);
    String q = query != null ? query.trim() : "";
    searchQuery = q.isEmpty() ? null : q;
    buildRows();
  }

  @Override
  protected void onLeaveSearchMode () {
    searchQuery = null;
    buildRows();
  }

  // The screen comes in with its topics already in place, not empty
  @Override
  public boolean needAsynchronousAnimation () {
    return !loaded;
  }

  @Override
  public long getAsynchronousAnimationTimeout (boolean fastAnimation) {
    return 400L;
  }

  private void tgx101ShowWhenReady () {
    if (getScheduledAnimation() == null) return;
    View view = getRecyclerView();
    if (view != null) {
      view.post(this::executeScheduledAnimation); // after the rows' layout
    } else {
      executeScheduledAnimation();
    }
  }

  @Override
  public void onFocus () {
    super.onFocus();
    if (needReload) { // back from a topic: fresh counters and last messages
      needReload = false;
      boolean changed = false;
      for (TdApi.ForumTopic topic : topics) changed |= tgx101KeepOwnRead(topic); // at once, before a tap can open one
      if (changed) rowsChanged();
      tgx101RefreshTopic(tgx101WatchedTopicId);
      load();
      // (4PDA 23.10, Android 4.3: «прочитал новые в теме — счётчик на теме не пропадает, пока не переключишься на ленту»):
      // the read reaches the server a moment after the return — the list is asked again then, and once more when the
      // topic just left reports its new read mark
      UI.post(tgx101Reload, 1500);
    }
    tgx101MaybePeek();
  }

  private final Runnable tgx101Reload = () -> {
    if (!isDestroyed()) load();
  };

  // (black box 2026-10-29 21:34 «сообщения в темах не прочитываются»): TDLib had the topic read (0 unread) right after
  // the return, yet the list asked again from the server came back with the old mark — «4 unread», and the topic opened
  // at the old place again. The topic just left is taken from TDLib itself, and a server answer older than it doesn't
  // overwrite its read mark until the server catches up
  private final android.util.SparseArray<TdApi.ForumTopic> tgx101FreshTopics = new android.util.SparseArray<>();

  private void tgx101RefreshTopic (int forumTopicId) {
    if (forumTopicId == 0) return;
    tdlib.send(new TdApi.GetForumTopic(getArgumentsStrict().chat.id, forumTopicId), (topic, error) -> runOnUiThreadOptional(() -> {
      if (topic == null) return;
      TdApi.ForumTopic known = tgx101FreshTopics.get(forumTopicId);
      if (known != null && known.lastReadInboxMessageId > topic.lastReadInboxMessageId) return;
      tgx101FreshTopics.put(forumTopicId, topic);
      tgx101KeepOwnRead(topic);
      boolean changed = false;
      for (TdApi.ForumTopic shown : topics) {
        if (shown.info.forumTopicId == forumTopicId) changed = tgx101KeepFreshRead(shown);
      }
      if (changed) rowsChanged();
    }));
  }

  // (black box 2026-10-29 21:39 «не работает»): after the arrow took a topic to its end, the reads up to the last message
  // were answered «ok», yet TDLib showed the old mark («17 unread») for 15–20 s more — the topic opened at the old place
  // again. How far each topic was read here is remembered; read up to its last message, it has nothing unread
  private static final java.util.Map<String, Long> readUpTo = new java.util.concurrent.ConcurrentHashMap<>();

  /**
   * (4PDA 2026-10-31, «в ветках всё прочитано, а на главной счётчик 5»): a forum's own unread count lives apart from its
   * topics' — read topic by topic, the chat list kept its number. Once every topic has nothing unread, the chat itself is
   * marked read up to its last message; while any topic still has unread messages, the chat is left alone
   */
  private static final java.util.Map<String, Long> syncedAt = new java.util.concurrent.ConcurrentHashMap<>();

  public static void syncChatRead (Tdlib tdlib, long chatId) {
    TdApi.Chat chat = tdlib.chat(chatId);
    if (chat == null || chat.unreadCount == 0 || chat.lastMessage == null) return;
    // at most once in 2 s per forum, with one more check at the end of a burst (it ran 650 times in 2 minutes)
    String key = tdlib.id() + ":" + chatId;
    long at = android.os.SystemClock.uptimeMillis();
    synchronized (syncedAt) { // reads of several topics report from TDLib's threads at the same moment
      Long last = syncedAt.get(key);
      if (last != null && at - last < 2000) {
        if (last <= at) { // not booked yet: the one check after the burst
          long next = last + 2000;
          syncedAt.put(key, next + 1);
          UI.post(() -> {
            syncedAt.remove(key);
            syncChatRead(tdlib, chatId);
          }, next - at + 10);
        }
        return;
      }
      syncedAt.put(key, at);
    }
    tdlib.send(new TdApi.GetForumTopics(chatId, "", 0, false, false, 0, 0, 0, 100), (topics, error) -> {
      if (topics == null) return;
      int unread = 0;
      for (TdApi.ForumTopic topic : topics.topics) unread += topic.unreadCount;
      if (unread > 0 || topics.totalCount > topics.topics.length) {
        org.thunderdog.challegram.Tgx101Diag.mark("topics: chat " + chatId + " keeps its count " + chat.unreadCount + " — " + unread + " unread in its topics" + (topics.totalCount > topics.topics.length ? ", not all topics seen" : ""));
        return;
      }
      TdApi.Chat now = tdlib.chat(chatId);
      if (now == null || now.lastMessage == null || now.unreadCount == 0) return;
      org.thunderdog.challegram.Tgx101Diag.mark("topics: chat " + chatId + " — every topic read, the chat's own count " + now.unreadCount + " is cleared");
      tdlib.send(new TdApi.ViewMessages(chatId, new long[] {now.lastMessage.id}, new TdApi.MessageSourceChatHistory(), true), tdlib.typedOkHandler());
    });
  }

  /** A forum topic's messages up to {@code messageId} were viewed in this app */
  public static void noteRead (Tdlib tdlib, long chatId, int forumTopicId, long messageId) {
    String key = tdlib.id() + ":" + chatId + ":" + forumTopicId;
    Long known = readUpTo.get(key);
    if (known == null || known < messageId) readUpTo.put(key, messageId);
    tdlib.notifications().tgx101TopicRead(chatId, forumTopicId, messageId);
  }

  /** Puts the newer read mark known from TDLib or from this app's reads on a topic; true when it changed */
  private boolean tgx101KeepFreshRead (TdApi.ForumTopic topic) {
    boolean changed = tgx101KeepOwnRead(topic);
    changed = tgx101KeepTdlibRead(topic) || changed;
    return tgx101OwnIsRead(topic) || changed;
  }

  /** one's own message at the end: nothing is unread there (a message shared into a topic stood as unread for its sender) */
  private boolean tgx101OwnIsRead (TdApi.ForumTopic topic) {
    TdApi.Message last = topic.lastMessage;
    if (topic.unreadCount == 0 || last == null || !(last.isOutgoing || tdlib.isSelfSender(last))) return false;
    topic.unreadCount = 0; // a mention stays: it's read by looking at it, not by writing below it
    topic.lastReadInboxMessageId = Math.max(topic.lastReadInboxMessageId, last.id);
    return true;
  }

  private boolean tgx101KeepOwnRead (TdApi.ForumTopic topic) {
    String key = tdlib.id() + ":" + getArgumentsStrict().chat.id + ":" + topic.info.forumTopicId;
    Long mine = readUpTo.get(key);
    if (mine == null) return false;
    if (topic.lastReadInboxMessageId >= mine) {
      readUpTo.remove(key); // TDLib caught up
      return false;
    }
    boolean toEnd = topic.lastMessage != null && mine >= topic.lastMessage.id;
    org.thunderdog.challegram.Tgx101Diag.mark("topics: topic " + topic.info.forumTopicId + " read here up to " + (mine >> 20) + (toEnd ? " — its end, nothing unread" : "") + " (TDLib: " + (topic.lastReadInboxMessageId >> 20) + ", " + topic.unreadCount + " unread)");
    topic.lastReadInboxMessageId = mine;
    if (toEnd) {
      topic.unreadCount = 0;
      topic.unreadMentionCount = 0;
      topic.unreadReactionCount = 0;
    }
    return true;
  }

  private boolean tgx101KeepTdlibRead (TdApi.ForumTopic topic) {
    TdApi.ForumTopic fresh = tgx101FreshTopics.get(topic.info.forumTopicId);
    if (fresh == null) return false;
    if (topic.lastReadInboxMessageId >= fresh.lastReadInboxMessageId) {
      if (topic != fresh) tgx101FreshTopics.remove(topic.info.forumTopicId); // the server caught up
      return false;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("topics: topic " + topic.info.forumTopicId + " keeps its read mark (" + topic.unreadCount + " → " + fresh.unreadCount + " unread)");
    topic.lastReadInboxMessageId = fresh.lastReadInboxMessageId;
    topic.unreadCount = fresh.unreadCount;
    topic.unreadMentionCount = fresh.unreadMentionCount;
    topic.unreadReactionCount = fresh.unreadReactionCount;
    return true;
  }

  private int tgx101WatchedTopicId;
  private final org.thunderdog.challegram.telegram.ForumTopicInfoListener tgx101TopicWatch = new org.thunderdog.challegram.telegram.ForumTopicInfoListener() {
    @Override
    public void onForumTopicUpdated (long chatId, long messageThreadId, boolean isPinned, long lastReadInboxMessageId, long lastReadOutboxMessageId, TdApi.ChatNotificationSettings notificationSettings) {
      runOnUiThreadOptional(() -> {
        tgx101RefreshTopic(tgx101WatchedTopicId);
        // (black box 2026-10-31 23:04: a big forum sends thousands of topic updates, the whole list was asked again
        // 5–10 times a second) — updates in a row make one reload
        UI.removePendingRunnable(tgx101Reload);
        UI.post(tgx101Reload, 600);
      });
    }
  };

  @Override
  public void onThemeColorsChanged (boolean areTemp, org.thunderdog.challegram.theme.ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (!areTemp) rowsChanged(); // a row takes its colours when it is filled
  }

  @Override
  public void destroy () {
    super.destroy();
    UI.removePendingRunnable(tgx101Reload);
    tgx101WatchTopic(0);
    if (tgx101Listening) {
      long chatId = getArgumentsStrict().chat.id;
      tdlib.listeners().unsubscribeFromMessageUpdates(chatId, tgx101Messages);
      tdlib.listeners().unsubscribeFromChatUpdates(chatId, tgx101Topics);
      tdlib.listeners().unsubscribeFromSettingsUpdates(chatId, tgx101Mute);
      tdlib.cache().unsubscribeFromSupergroupUpdates(tgx.td.ChatId.toSupergroupId(chatId), tgx101Members);
    }
  }

  private void tgx101WatchTopic (int forumTopicId) {
    long chatId = getArgumentsStrict().chat.id;
    if (tgx101WatchedTopicId != 0) tdlib.listeners().unsubscribeFromForumTopicUpdates(chatId, tgx101WatchedTopicId, tgx101TopicWatch);
    tgx101WatchedTopicId = forumTopicId;
    if (forumTopicId != 0) tdlib.listeners().subscribeToForumTopicUpdates(chatId, forumTopicId, tgx101TopicWatch);
  }

  @Override
  public void onBlur () {
    super.onBlur();
    needReload = true;
  }

  // Rights

  private @Nullable TdApi.ChatMemberStatus status () {
    return tdlib.chatStatus(getArgumentsStrict().chat.id);
  }

  // (2026-12-24, found on the emulator): the open list stood still while people wrote — a row, its time and its count
  // changed only after coming back to it. A new message is put into its row right here, nothing is asked from the server
  private final org.thunderdog.challegram.telegram.MessageListener tgx101Messages = new org.thunderdog.challegram.telegram.MessageListener() {
    @Override
    public void onNewMessage (TdApi.Message message) {
      runOnUiThreadOptional(() -> tgx101OnMessage(message));
      switch (message.content.getConstructor()) {
        // someone came or went: asks for the group's data anew, as an open chat does — with no request the number stayed old
        case TdApi.MessageChatAddMembers.CONSTRUCTOR:
        case TdApi.MessageChatJoinByLink.CONSTRUCTOR:
        case TdApi.MessageChatJoinByRequest.CONSTRUCTOR:
        case TdApi.MessageChatDeleteMember.CONSTRUCTOR:
          runOnUiThread(() -> {
            if (!isDestroyed() && headerCell != null) headerCell.updateUserStatus(getArgumentsStrict().chat);
          }, 500);
          break;
      }
    }

    @Override
    public void onMessageSendSucceeded (TdApi.Message message, long oldMessageId) {
      runOnUiThreadOptional(() -> tgx101OnMessage(message));
    }

    @Override
    public void onMessageContentChanged (long chatId, long messageId, TdApi.MessageContent newContent) {
      runOnUiThreadOptional(() -> {
        for (TdApi.ForumTopic topic : topics) {
          if (topic.lastMessage != null && topic.lastMessage.id == messageId) {
            topic.lastMessage.content = newContent;
            rowsChanged();
          }
        }
      });
    }

    @Override
    public void onMessageUnreadReactionsChanged (long chatId, long messageId, @Nullable TdApi.UnreadReaction[] unreadReactions, int unreadReactionCount) {
      tgx101RefreshMarks(chatId, messageId);
    }

    @Override
    public void onMessageMentionRead (long chatId, long messageId) {
      tgx101RefreshMarks(chatId, messageId);
    }

    @Override
    public void onMessagesDeleted (long chatId, long[] messageIds) {
      runOnUiThreadOptional(() -> {
        for (TdApi.ForumTopic topic : topics) {
          if (topic.lastMessage != null && me.vkryl.core.ArrayUtils.contains(messageIds, topic.lastMessage.id)) {
            tgx101ReloadSoon(); // what stands before it is known to the server only
            return;
          }
        }
      });
    }
  };

  // the number of members in the header: it stayed as it was when the list opened
  private final org.thunderdog.challegram.telegram.TdlibCache.SupergroupDataChangeListener tgx101Members = new org.thunderdog.challegram.telegram.TdlibCache.SupergroupDataChangeListener() {
    @Override
    public void onSupergroupFullUpdated (long supergroupId, TdApi.SupergroupFullInfo newSupergroupFull) {
      runOnUiThreadOptional(() -> headerCell.updateUserStatus(getArgumentsStrict().chat));
    }
  };

  // the group's sound turned on or off in the chat over the list: the mark by the name in the header stayed as it was
  private final org.thunderdog.challegram.telegram.NotificationSettingsListener tgx101Mute = new org.thunderdog.challegram.telegram.NotificationSettingsListener() {
    @Override
    public void onNotificationSettingsChanged (long chatId, TdApi.ChatNotificationSettings settings) {
      runOnUiThreadOptional(() -> {
        if (headerCell != null) headerCell.setShowMute(tdlib.chatNeedsMuteIcon(getArgumentsStrict().chat));
      });
    }
  };

  private final org.thunderdog.challegram.telegram.ChatListener tgx101Topics = new org.thunderdog.challegram.telegram.ChatListener() {
    @Override
    public void onForumTopicUpdated (long chatId, long messageThreadId, boolean isPinned, long lastReadInboxMessageId, long lastReadOutboxMessageId, TdApi.ChatNotificationSettings notificationSettings) {
      runOnUiThreadOptional(() -> {
        TdApi.ForumTopic topic = tgx101Topic((int) messageThreadId);
        if (topic == null) return;
        topic.notificationSettings = notificationSettings;
        if (topic.isPinned != isPinned) tgx101ReloadSoon(); // the order is the server's
        if (lastReadInboxMessageId > topic.lastReadInboxMessageId) tgx101RefreshTopic((int) messageThreadId); // read here or on another device
        rowsChanged();
      });
    }

    @Override
    public void onForumTopicInfoChanged (TdApi.ForumTopicInfo info) {
      runOnUiThreadOptional(() -> {
        TdApi.ForumTopic topic = tgx101Topic(info.forumTopicId);
        if (topic == null) {
          tgx101ReloadSoon(); // a new one
          return;
        }
        topic.info = info;
        topicNames.put(tdlib.id() + ":" + info.chatId + ":" + info.forumTopicId, info.name);
        buildRows();
      });
    }
  };

  /** a reaction came or a mention was read: the update names the message only, the counts are its topic's */
  private void tgx101RefreshMarks (long chatId, long messageId) {
    tdlib.send(new TdApi.GetMessage(chatId, messageId), (message, error) -> {
      if (message == null || !(message.topicId instanceof TdApi.MessageTopicForum)) return;
      tdlib.send(new TdApi.GetForumTopic(chatId, ((TdApi.MessageTopicForum) message.topicId).forumTopicId), (fresh, topicError) -> runOnUiThreadOptional(() -> {
        TdApi.ForumTopic topic = fresh != null ? tgx101Topic(fresh.info.forumTopicId) : null;
        if (topic == null || (topic.unreadReactionCount == fresh.unreadReactionCount && topic.unreadMentionCount == fresh.unreadMentionCount)) return;
        topic.unreadReactionCount = fresh.unreadReactionCount;
        topic.unreadMentionCount = fresh.unreadMentionCount;
        rowsChanged();
      }));
    });
  }

  private @Nullable TdApi.ForumTopic tgx101Topic (int forumTopicId) {
    for (TdApi.ForumTopic topic : topics) if (topic.info.forumTopicId == forumTopicId) return topic;
    return null;
  }

  private boolean tgx101ReloadBooked;

  /** one reload for whatever comes within a second: a busy group must not ask the server for each message */
  private void tgx101ReloadSoon () {
    if (tgx101ReloadBooked) return;
    tgx101ReloadBooked = true;
    UI.post(() -> {
      tgx101ReloadBooked = false;
      if (!isDestroyed()) load();
    }, 1000);
  }

  private void tgx101OnMessage (TdApi.Message message) {
    if (!loaded || message.schedulingState != null || !(message.topicId instanceof TdApi.MessageTopicForum)) return;
    TdApi.ForumTopic topic = tgx101Topic(((TdApi.MessageTopicForum) message.topicId).forumTopicId);
    if (topic == null) {
      tgx101ReloadSoon();
      return;
    }
    if (topic.lastMessage != null && topic.lastMessage.id >= message.id) return;
    topic.lastMessage = message;
    if (!message.isOutgoing && !tdlib.isSelfSender(message) && message.id > topic.lastReadInboxMessageId) { // («topic closed» of one's own isn't outgoing)
      topic.unreadCount++;
      if (message.containsUnreadMention) topic.unreadMentionCount++;
    }
    tgx101OwnIsRead(topic);
    if (!topic.isPinned) { // up, right under the pinned ones
      topics.remove(topic);
      int at = 0;
      while (at < topics.size() && topics.get(at).isPinned) at++;
      topics.add(at, topic);
    }
    buildRows();
  }

  public static boolean canManageTopics (Tdlib tdlib, long chatId) {
    TdApi.ChatMemberStatus status = tdlib.chatStatus(chatId);
    return status != null && (status.getConstructor() == TdApi.ChatMemberStatusCreator.CONSTRUCTOR ||
      (status.getConstructor() == TdApi.ChatMemberStatusAdministrator.CONSTRUCTOR && ((TdApi.ChatMemberStatusAdministrator) status).rights.canManageTopics));
  }

  private boolean canManageTopics () {
    TdApi.ChatMemberStatus status = status();
    if (status == null) return false;
    switch (status.getConstructor()) {
      case TdApi.ChatMemberStatusCreator.CONSTRUCTOR:
        return true;
      case TdApi.ChatMemberStatusAdministrator.CONSTRUCTOR:
        return ((TdApi.ChatMemberStatusAdministrator) status).rights.canManageTopics;
    }
    return false;
  }

  private boolean canCreateTopics () {
    if (canManageTopics()) return true;
    TdApi.ChatMemberStatus status = status();
    if (status == null) return false;
    switch (status.getConstructor()) {
      case TdApi.ChatMemberStatusMember.CONSTRUCTOR: {
        TdApi.Chat chat = tdlib.chat(getArgumentsStrict().chat.id);
        return chat != null && chat.permissions.canCreateTopics;
      }
      case TdApi.ChatMemberStatusRestricted.CONSTRUCTOR:
        return ((TdApi.ChatMemberStatusRestricted) status).permissions.canCreateTopics;
    }
    return false;
  }

  // Loading

  private void load () {
    syncChatRead(tdlib, getArgumentsStrict().chat.id); // everything read already, yet the chat list shows a count — cleared
    final int generation = ++loadGeneration;
    final List<TdApi.ForumTopic> result = new ArrayList<>();
    loadPage(generation, result, 0, 0, 0);
  }

  private void loadPage (int generation, List<TdApi.ForumTopic> result, int offsetDate, long offsetMessageId, int offsetTopicId) {
    long chatId = getArgumentsStrict().chat.id;
    tdlib.send(new TdApi.GetForumTopics(chatId, "", 0, false, false, offsetDate, offsetMessageId, offsetTopicId, PAGE_SIZE), (page, error) -> runOnUiThreadOptional(() -> {
      if (generation != loadGeneration) return;
      if (page == null) {
        if (!loaded) UI.showToast(TD.toErrorString(error), Toast.LENGTH_SHORT);
        return;
      }
      for (TdApi.ForumTopic topic : page.topics) {
        result.add(topic);
        topicNames.put(tdlib.id() + ":" + chatId + ":" + topic.info.forumTopicId, topic.info.name); // the topic's header knows it at once
      }
      boolean more = page.topics.length > 0 && result.size() < page.totalCount && (page.nextOffsetDate != 0 || page.nextOffsetMessageId != 0 || page.nextOffsetForumTopicId != 0);
      for (TdApi.ForumTopic topic : result) tgx101KeepFreshRead(topic);
      if (!loaded || !more) {
        // (user 2026-10-22 «как впервые открываются темы — чтобы не было пустого экрана в первые секунды»): the first page
        // is shown at once, and the screen slides in only once it's there (BaseActivity waits up to 400 ms); the rest
        // of the pages come in behind it
        topics.clear();
        topics.addAll(result);
        loaded = true;
        cachedTopics.put(cacheKey(tdlib, getArgumentsStrict().chat.id), new ArrayList<>(result));
        buildRows();
        tgx101ShowWhenReady();
      }
      if (more) {
        loadPage(generation, result, page.nextOffsetDate, page.nextOffsetMessageId, page.nextOffsetForumTopicId);
      }
    }));
  }

  private void buildRows () {
    rows.clear();
    if (searchQuery == null) {
      // (user 2026-11-08 «убираем полоску в темах»): no «Темы | Лента» strip — «Feed» is in the header, the feed by a swipe left
      rows.addAll(topics);
    } else {
      String q = searchQuery.toLowerCase();
      for (TdApi.ForumTopic topic : topics) {
        if (topic.info.name != null && topic.info.name.toLowerCase().contains(q)) rows.add(topic);
      }
    }
    if (loaded && rows.isEmpty()) rows.add(ROW_EMPTY); // (it stood under a group's only topic since the strip above left)
    rowsChanged();
    loadIconEmoji();
  }

  private static void fillTopicIcon (TextView icon, TdApi.ForumTopicInfo info) {
    // (mockup «Группы с темами»): the topic's own emoji on a soft square of its colour; without one — its letter
    int color = 0xff000000 | (info.isGeneral ? 0x8E9CA8 : info.icon.color);
    String emoji = info.icon != null && info.icon.customEmojiId != 0 ? iconEmoji.get(info.icon.customEmojiId) : null;
    GradientDrawable square = new GradientDrawable();
    square.setCornerRadius(Screen.dp(12f));
    if (emoji != null) {
      square.setColor(me.vkryl.core.ColorUtils.alphaColor(.16f, color));
      icon.setText(emoji);
      icon.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22f);
      icon.setTextColor(0xff000000);
    } else {
      square.setColor(color);
      icon.setText(info.isGeneral ? "#" : firstLetter(info.name));
      icon.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f);
      icon.setTextColor(0xffffffff);
    }
    icon.setBackground(square);
  }

  /**
   * (tester 2026-12-24 «поделиться нельзя в конкретную тему»): what is shared with a group with topics goes into one of
   * them — chosen here, as in the official app. Closed ones only for those who may write there
   */
  public static void pickTopic (ViewController<?> c, long chatId, me.vkryl.core.lambda.RunnableData<TdApi.ForumTopicInfo> onPicked) {
    final Tdlib tdlib = c.tdlib();
    tdlib.send(new TdApi.GetForumTopics(chatId, "", 0, false, false, 0, 0, 0, PAGE_SIZE), (page, error) -> c.runOnUiThreadOptional(() -> {
      if (page == null) {
        UI.showToast(TD.toErrorString(error), Toast.LENGTH_SHORT);
        return;
      }
      final Tgx101Sheet.Handle[] h = new Tgx101Sheet.Handle[1];
      final List<TextView> icons = new ArrayList<>();
      final List<TdApi.ForumTopicInfo> infos = new ArrayList<>();
      h[0] = Tgx101Sheet.show(c, null, body -> {
        body.addView(Tgx101Sheet.title(c.context(), Lang.getString(R.string.Tgx101TopicPick)));
        LinearLayout list = new LinearLayout(c.context());
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addPickPage(c, chatId, list, page, new java.util.HashSet<>(), icons, infos, info -> {
          h[0].dismiss();
          onPicked.runWithData(info);
        });
      });
    }));
  }

  private static void addPickPage (ViewController<?> c, long chatId, LinearLayout list, TdApi.ForumTopics page, java.util.Set<Integer> seen, List<TextView> icons, List<TdApi.ForumTopicInfo> infos, me.vkryl.core.lambda.RunnableData<TdApi.ForumTopicInfo> onPicked) {
    final Tdlib tdlib = c.tdlib();
    final boolean manage = canManageTopics(tdlib, chatId);
    final List<Long> missing = new ArrayList<>();
    boolean added = false;
    for (TdApi.ForumTopic topic : page.topics) {
      final TdApi.ForumTopicInfo info = topic.info;
      if (!seen.add(info.forumTopicId)) continue; // a pinned topic comes again with the next page
      added = true;
      if (info.isHidden || (info.isClosed && !manage && !info.isOutgoing)) continue;
      View row = Tgx101Sheet.row(c.context(), 0, 0, info.name, null, false, v -> onPicked.runWithData(info));
      TextView icon = new TextView(c.context());
      icon.setGravity(Gravity.CENTER);
      icon.setTypeface(Typeface.DEFAULT_BOLD);
      fillTopicIcon(icon, info);
      LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Screen.dp(38f), Screen.dp(38f));
      ip.rightMargin = Screen.dp(14f);
      ((LinearLayout) row).addView(icon, 0, ip);
      list.addView(row);
      icons.add(icon);
      infos.add(info);
      topicNames.put(tdlib.id() + ":" + chatId + ":" + info.forumTopicId, info.name);
      long id = info.icon != null ? info.icon.customEmojiId : 0;
      if (id != 0 && iconEmoji.get(id) == null) missing.add(id);
    }
    if (!missing.isEmpty()) {
      long[] ids = new long[missing.size()];
      for (int i = 0; i < ids.length; i++) ids[i] = missing.get(i);
      tdlib.send(new TdApi.GetCustomEmojiStickers(ids), (stickers, error) -> c.runOnUiThreadOptional(() -> {
        if (stickers == null) return;
        for (TdApi.Sticker sticker : stickers.stickers) {
          if (sticker.fullType instanceof TdApi.StickerFullTypeCustomEmoji && !StringUtils.isEmpty(sticker.emoji)) {
            iconEmoji.put(((TdApi.StickerFullTypeCustomEmoji) sticker.fullType).customEmojiId, sticker.emoji);
          }
        }
        for (int i = 0; i < icons.size(); i++) fillTopicIcon(icons.get(i), infos.get(i));
      }));
    }
    // a big group: the rest comes in behind the first hundred
    if (added && (page.nextOffsetDate != 0 || page.nextOffsetMessageId != 0 || page.nextOffsetForumTopicId != 0)) {
      tdlib.send(new TdApi.GetForumTopics(chatId, "", 0, false, false, page.nextOffsetDate, page.nextOffsetMessageId, page.nextOffsetForumTopicId, PAGE_SIZE), (next, error) -> {
        if (next != null) c.runOnUiThreadOptional(() -> {
          if (androidx.core.view.ViewCompat.isAttachedToWindow(list)) addPickPage(c, chatId, list, next, seen, icons, infos, onPicked);
        });
      });
    }
  }

  /** The custom emoji of the topics' icons → their base emoji, shown as the icon */
  private void loadIconEmoji () {
    List<Long> missing = new ArrayList<>();
    for (TdApi.ForumTopic topic : topics) {
      long id = topic.info.icon != null ? topic.info.icon.customEmojiId : 0;
      if (id != 0 && iconEmoji.get(id) == null && !missing.contains(id)) missing.add(id);
    }
    if (missing.isEmpty()) return;
    long[] ids = new long[missing.size()];
    for (int i = 0; i < ids.length; i++) ids[i] = missing.get(i);
    tdlib.send(new TdApi.GetCustomEmojiStickers(ids), (stickers, error) -> runOnUiThreadOptional(() -> {
      if (stickers == null) return;
      for (TdApi.Sticker sticker : stickers.stickers) {
        if (sticker.fullType instanceof TdApi.StickerFullTypeCustomEmoji && !StringUtils.isEmpty(sticker.emoji)) {
          iconEmoji.put(((TdApi.StickerFullTypeCustomEmoji) sticker.fullType).customEmojiId, sticker.emoji);
        }
      }
      rowsChanged();
    }));
  }

  // Actions

  // (user video 2026-11-02 22:44, black box 22:57): the topic's draft as the list knows it — the topic opens with it in
  // the field at once instead of a second later (in between the group's own draft stood there)
  private static final java.util.Map<String, TdApi.DraftMessage> openingDrafts = new java.util.concurrent.ConcurrentHashMap<>();

  /** the draft the topics list knew for this topic as it opened it, taken once */
  @Nullable
  public static TdApi.DraftMessage takeOpeningDraft (long chatId, long forumTopicId) {
    return openingDrafts.remove(chatId + ":" + forumTopicId);
  }

  // the topic as the list knows it, for the chat screen about to open: its read mark and unread count are there at once
  private static final java.util.Map<String, TdApi.ForumTopic> openingTopics = new java.util.concurrent.ConcurrentHashMap<>();

  @Nullable
  public static TdApi.ForumTopic takeOpeningTopic (long chatId, int forumTopicId) {
    return openingTopics.remove(chatId + ":" + forumTopicId);
  }

  private static TdApi.ForumTopic copyOf (TdApi.ForumTopic t) {
    return new TdApi.ForumTopic(t.info, t.lastMessage, t.order, t.isPinned, t.unreadCount, t.lastReadInboxMessageId, t.lastReadOutboxMessageId, t.unreadMentionCount, t.unreadReactionCount, t.unreadPollVoteCount, t.notificationSettings, t.draftMessage);
  }

  private void openTopic (TdApi.ForumTopic topic) {
    openTopic(topic, false);
  }

  private void openTopic (TdApi.ForumTopic topic, boolean inPlace) {
    if (!inPlace) freshTabs();
    tgx101WatchTopic(topic.info.forumTopicId);
    String draftKey = getArgumentsStrict().chat.id + ":" + topic.info.forumTopicId;
    openingTopics.put(draftKey, copyOf(topic));
    if (topic.draftMessage != null) openingDrafts.put(draftKey, topic.draftMessage); else openingDrafts.remove(draftKey);
    TdlibUi.ChatOpenParameters params = new TdlibUi.ChatOpenParameters().keepStack();
    params.messageTopicId = new TdApi.MessageTopicForum(topic.info.forumTopicId);
    params.tgx101Fade = inPlace;
    params.chatList = getArgumentsStrict().chatList;
    // (black box 2026-10-29 21:08 «из тем кидает в самый низ вместо непрочитанного»): a forum counts its unread messages
    // per topic, the group's own count was 0 — the topic opened at its end. It opens after its own last read message
    if (topic.unreadCount > 0 && topic.lastReadInboxMessageId != 0) {
      params.highlightMessage(org.thunderdog.challegram.component.chat.MessagesManager.HIGHLIGHT_MODE_UNREAD, new tgx.td.MessageId(getArgumentsStrict().chat.id, topic.lastReadInboxMessageId));
      org.thunderdog.challegram.Tgx101Diag.mark("topics: topic " + topic.info.forumTopicId + " opens at its first unread (" + topic.unreadCount + " unread)");
    }
    tdlib.ui().openChat(this, getArgumentsStrict().chat, params);
  }

  private void openAllMessages () {
    TdApi.Chat chat = getArgumentsStrict().chat;
    tdlib.send(new TdApi.ToggleChatViewAsTopics(chat.id, false), (ok, error) -> { });
    openFeed(false);
  }

  /** opened from the list: the tabs stand in its order */
  private void freshTabs () {
    tabsOrder.clear();
    tabsScroll = -1;
  }

  private void openFeed (boolean inPlace) {
    if (!inPlace) freshTabs();
    TdApi.Chat chat = getArgumentsStrict().chat;
    TdlibUi.ChatOpenParameters params = new TdlibUi.ChatOpenParameters().keepStack();
    params.tgx101Fade = inPlace;
    params.chatList = getArgumentsStrict().chatList;
    params.tgx101IgnoreTopics = true;
    tdlib.ui().openChat(this, chat, params);
    // (user 2026-10-22 «из ленты свайп должен вести в темы всегда, а с тем — уже в список чатов»): the topics stay under the feed
  }

  // The feed pulled in by a swipe
  private boolean startFeedDrag () {
    org.thunderdog.challegram.navigation.NavigationController nav = navigationController();
    if (nav == null || nav.isAnimating() || nav.getCurrentStackItem() != this) return false;
    TdApi.Chat chat = getArgumentsStrict().chat;
    MessagesController feed = new MessagesController(context(), tdlib);
    feed.setArguments(new MessagesController.Arguments(tdlib, getArgumentsStrict().chatList, chat, null, null, null));
    boolean started = nav.tgx101StartDragForward(feed, false);
    if (!started) feed.destroy();
    org.thunderdog.challegram.Tgx101Diag.mark("topics: feed " + (started ? "follows the finger" : "can't start"));
    return started;
  }

  private void tgx101FeedDrag (float progress) {
    org.thunderdog.challegram.navigation.NavigationController nav = context().navigation();
    if (nav != null) nav.tgx101DragForward(progress);
    if (topicsSwitch != null) topicsSwitch.setDragProgress(progress);
  }

  private void endFeedDrag (boolean open, float velocity) {
    org.thunderdog.challegram.navigation.NavigationController nav = context().navigation();
    if (nav != null) nav.tgx101EndDragForward(open, velocity);
    if (topicsSwitch != null) topicsSwitch.setFeed(open, true);
    if (open) tdlib.send(new TdApi.ToggleChatViewAsTopics(getArgumentsStrict().chat.id, false), (ok, error) -> { });
    org.thunderdog.challegram.Tgx101Diag.mark("topics: feed " + (open ? "opened by the swipe" : "went back"));
  }

  @Override
  public void onPrepareToShow () {
    super.onPrepareToShow();
    if (topicsSwitch != null) topicsSwitch.setFeed(false, false); // back here: the thumb on «Topics»
  }

  // (user 2026-11-08 «пару раз нужна подсказка, что можно свайпать, а не только тыкать — аккуратно выезжающий экран справа на
  // пару мм»): the first two times the topics show, the feed peeks in from the right by a few millimetres and goes back
  private boolean tgx101PeekDone;

  private void tgx101MaybePeek () {
    if (tgx101PeekDone || inSearchMode()) return;
    tgx101PeekDone = true;
    int shown = org.thunderdog.challegram.unsorted.Settings.instance().tgx101TopicsPeekCount();
    if (shown >= 2) return;
    UI.post(() -> {
      if (isDestroyed() || !isFocused() || inSearchMode() || !startFeedDrag()) return;
      org.thunderdog.challegram.unsorted.Settings.instance().setTgx101TopicsPeekCount(shown + 1);
      org.thunderdog.challegram.Tgx101Diag.mark("topics: the feed peeks in (" + (shown + 1) + " of 2)");
      final float peek = Screen.dp(14f) / (float) Math.max(1, Screen.currentWidth());
      android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f, 0f);
      va.setDuration(900);
      va.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
      va.addUpdateListener(a -> tgx101FeedDrag(peek * (float) a.getAnimatedValue()));
      va.addListener(new android.animation.AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd (android.animation.Animator animation) {
          org.thunderdog.challegram.navigation.NavigationController nav = context().navigation();
          if (nav != null) nav.tgx101EndDragForward(false, 0f);
        }
      });
      va.start();
    }, 700);
  }

  private void createTopic () {
    editTopic(null);
  }

  // The default icons Telegram offers for topics (custom emoji) → their emoji, shared
  private static final List<Long> defaultIconIds = new ArrayList<>();

  /**
   * (user 2026-10-22 «как в официальном»): a topic is created or edited in one sheet — its name, and as in the official app
   * its colour (only when it's created: Telegram fixes it then) and an emoji icon from Telegram's set for topics
   */
  private void editTopic (@Nullable TdApi.ForumTopic topic) {
    final boolean creating = topic == null;
    final int[] color = {creating ? ICON_COLORS[topics.size() % ICON_COLORS.length] : topic.info.icon.color};
    final long[] emojiId = {creating ? 0 : topic.info.icon.customEmojiId};
    final android.widget.EditText[] field = new android.widget.EditText[1];
    final TextView[] preview = new TextView[1];
    final Runnable[] refreshPreview = new Runnable[1];
    final List<View> colorDots = new ArrayList<>();
    final List<Integer> dotColors = new ArrayList<>();
    final List<TextView> iconCells = new ArrayList<>();
    final List<Long> cellIds = new ArrayList<>();
    // what is chosen shows: the colour with a ring, the icon on a soft square
    final Runnable markChoice = () -> {
      for (int k = 0; k < colorDots.size(); k++) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(0xff000000 | dotColors.get(k));
        if (dotColors.get(k) == color[0]) d.setStroke(Screen.dp(3f), Theme.getColor(ColorId.textNeutral));
        colorDots.get(k).setBackground(d);
      }
      for (int k = 0; k < iconCells.size(); k++) {
        if (cellIds.get(k) == emojiId[0]) {
          GradientDrawable d = new GradientDrawable();
          d.setCornerRadius(Screen.dp(10f));
          d.setColor(me.vkryl.core.ColorUtils.alphaColor(.14f, Theme.getColor(ColorId.textNeutral)));
          iconCells.get(k).setBackground(d);
        } else {
          iconCells.get(k).setBackground(null);
        }
      }
    };
    final Tgx101Sheet.Handle[] h = new Tgx101Sheet.Handle[1];
    final Runnable[] submitNow = new Runnable[1];
    h[0] = Tgx101Sheet.show(this, null, body -> {
      Context ctx = context();
      body.addView(Tgx101Sheet.title(ctx, Lang.getString(creating ? R.string.Tgx101TopicNew : R.string.Tgx101TopicEdit)));
      // the icon as it will be, beside the name
      LinearLayout nameRow = new LinearLayout(ctx);
      nameRow.setOrientation(LinearLayout.HORIZONTAL);
      nameRow.setGravity(Gravity.CENTER_VERTICAL);
      TextView icon = new TextView(ctx);
      icon.setGravity(Gravity.CENTER);
      icon.setTypeface(Typeface.DEFAULT_BOLD);
      preview[0] = icon;
      LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Screen.dp(44f), Screen.dp(44f));
      ip.leftMargin = Screen.dp(16f);
      ip.rightMargin = Screen.dp(10f);
      nameRow.addView(icon, ip);
      android.widget.EditText e = new org.thunderdog.challegram.widget.Tgx101Field(ctx);
      field[0] = e;
      e.setSingleLine(true);
      e.setHint(Lang.getString(R.string.Tgx101TopicNameHint));
      if (!creating) {
        e.setText(topic.info.name);
        e.setSelection(e.getText().length());
      }
      Tgx101SavedHomeController.styleField(e, true);
      LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, Screen.dp(48f), 1f);
      ep.rightMargin = Screen.dp(16f);
      nameRow.addView(e, ep);
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      rp.bottomMargin = Screen.dp(10f);
      body.addView(nameRow, rp);
      refreshPreview[0] = () -> {
        String emoji = emojiId[0] != 0 ? iconEmoji.get(emojiId[0]) : null;
        GradientDrawable square = new GradientDrawable();
        square.setCornerRadius(Screen.dp(12f));
        if (emoji != null) {
          square.setColor(me.vkryl.core.ColorUtils.alphaColor(.16f, 0xff000000 | color[0]));
          icon.setText(emoji);
          icon.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22f);
          icon.setTextColor(0xff000000);
        } else {
          square.setColor(0xff000000 | color[0]);
          String name = field[0] != null ? field[0].getText().toString().trim() : "";
          icon.setText(name.isEmpty() ? "#" : firstLetter(name));
          icon.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f);
          icon.setTextColor(0xffffffff);
        }
        icon.setBackground(square);
      };
      e.addTextChangedListener(new android.text.TextWatcher() {
        @Override public void beforeTextChanged (CharSequence s, int start, int count, int after) { }
        @Override public void onTextChanged (CharSequence s, int start, int before, int count) { }
        @Override public void afterTextChanged (android.text.Editable s) { refreshPreview[0].run(); }
      });
      // colours — only when creating
      if (creating) {
        LinearLayout colors = new LinearLayout(ctx);
        colors.setOrientation(LinearLayout.HORIZONTAL);
        colors.setGravity(Gravity.CENTER);
        for (int c : ICON_COLORS) {
          View dot = new View(ctx);
          GradientDrawable d = new GradientDrawable();
          d.setShape(GradientDrawable.OVAL);
          d.setColor(0xff000000 | c);
          dot.setBackground(d);
          LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f));
          dp.leftMargin = dp.rightMargin = Screen.dp(7f);
          dot.setOnClickListener(v -> {
            color[0] = c;
            refreshPreview[0].run();
            markChoice.run();
          });
          colorDots.add(dot);
          dotColors.add(c);
          colors.addView(dot, dp);
        }
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(44f));
        cp.bottomMargin = Screen.dp(6f);
        body.addView(colors, cp);
      }
      // Telegram's icons for topics, 7 a row; the first cell — no icon (the colour and the letter)
      LinearLayout grid = new LinearLayout(ctx);
      grid.setOrientation(LinearLayout.VERTICAL);
      LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      gp.leftMargin = gp.rightMargin = Screen.dp(12f);
      gp.bottomMargin = Screen.dp(8f);
      body.addView(grid, gp);
      Runnable fillGrid = () -> {
        grid.removeAllViews();
        iconCells.clear();
        cellIds.clear();
        List<Long> ids = new ArrayList<>();
        ids.add(0L);
        ids.addAll(defaultIconIds);
        LinearLayout row = null;
        for (int k = 0; k < ids.size() && k < 7 * 6; k++) {
          if (k % 7 == 0) {
            row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            grid.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(44f)));
          }
          final long id = ids.get(k);
          TextView cell = new TextView(ctx);
          cell.setGravity(Gravity.CENTER);
          cell.setTextSize(TypedValue.COMPLEX_UNIT_DIP, id == 0 ? 15f : 22f);
          cell.setText(id == 0 ? "Aa" : StringUtils.isEmpty(iconEmoji.get(id)) ? "·" : iconEmoji.get(id));
          cell.setTextColor(Theme.textDecentColor());
          cell.setOnClickListener(v -> {
            emojiId[0] = id;
            refreshPreview[0].run();
            markChoice.run();
          });
          iconCells.add(cell);
          cellIds.add(id);
          LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
          cellParams.leftMargin = cellParams.rightMargin = Screen.dp(2f);
          row.addView(cell, cellParams);
        }
        markChoice.run();
      };
      fillGrid.run();
      if (defaultIconIds.isEmpty()) {
        tdlib.send(new TdApi.GetForumTopicDefaultIcons(), (stickers, error) -> runOnUiThreadOptional(() -> {
          if (stickers == null) return;
          defaultIconIds.clear();
          for (TdApi.Sticker sticker : stickers.stickers) {
            if (sticker.fullType instanceof TdApi.StickerFullTypeCustomEmoji) {
              long id = ((TdApi.StickerFullTypeCustomEmoji) sticker.fullType).customEmojiId;
              defaultIconIds.add(id);
              if (!StringUtils.isEmpty(sticker.emoji)) iconEmoji.put(id, sticker.emoji);
            }
          }
          fillGrid.run();
        }));
      }
      Runnable submit = () -> {
        String name = field[0].getText().toString().trim();
        if (name.isEmpty()) return;
        org.thunderdog.challegram.tool.Keyboard.hide(field[0]);
        h[0].dismiss();
        long chatId = getArgumentsStrict().chat.id;
        if (creating) {
          tdlib.send(new TdApi.CreateForumTopic(chatId, name, false, new TdApi.ForumTopicIcon(color[0], emojiId[0])), (info, error) -> runOnUiThreadOptional(() -> {
            if (info == null) {
              UI.showToast(TD.toErrorString(error), Toast.LENGTH_SHORT);
              return;
            }
            load();
            TdlibUi.ChatOpenParameters params = new TdlibUi.ChatOpenParameters().keepStack();
            params.messageTopicId = new TdApi.MessageTopicForum(info.forumTopicId);
            tdlib.ui().openChat(this, getArgumentsStrict().chat, params);
          }));
        } else {
          send(new TdApi.EditForumTopic(chatId, topic.info.forumTopicId, name, emojiId[0] != topic.info.icon.customEmojiId, emojiId[0]));
        }
      };
      e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
      e.setOnEditorActionListener((v, actionId, event) -> {
        submit.run();
        return true;
      });
      submitNow[0] = submit;
      refreshPreview[0].run();
    }, false, footer -> footer.addView(Tgx101SavedActions.primaryButton(context(), Lang.getString(R.string.Done), v -> submitNow[0].run())));
    if (field[0] != null) {
      field[0].requestFocus();
      field[0].postDelayed(() -> {
        if (androidx.core.view.ViewCompat.isAttachedToWindow(field[0])) org.thunderdog.challegram.tool.Keyboard.show(field[0]);
      }, 280);
    }
  }

  private void showTopicOptions (TdApi.ForumTopic topic) {
    boolean manage = canManageTopics();
    boolean own = topic.info.isOutgoing && canCreateTopics();
    final boolean muted = tdlib.topicMuteFor(getArgumentsStrict().chat.id, topic.notificationSettings) > 0;
    List<Integer> ids = new ArrayList<>();
    List<String> titles = new ArrayList<>();
    List<Integer> colors = new ArrayList<>();
    List<Integer> icons = new ArrayList<>();
    // (tester 2026-12-24): the menu opened for the topic's owner and admins only; its notifications are everyone's own
    if (muted) {
      ids.add(R.id.btn_tgx101NotifOn); titles.add(Lang.getString(R.string.EnableNotifications)); colors.add(OptionColor.NORMAL); icons.add(R.drawable.baseline_notifications_active_24);
    } else {
      ids.add(R.id.btn_tgx101NotifOff); titles.add(Lang.getString(R.string.Tgx101NotifOff)); colors.add(OptionColor.NORMAL); icons.add(R.drawable.baseline_notifications_off_24);
      ids.add(R.id.btn_mute); titles.add(Lang.getString(R.string.Tgx101MuteFor)); colors.add(OptionColor.NORMAL); icons.add(R.drawable.baseline_notifications_paused_24);
    }
    if (topic.unreadCount > 0 && topic.lastMessage != null) {
      ids.add(R.id.btn_markChatAsRead); titles.add(Lang.getString(R.string.MarkAsRead)); colors.add(OptionColor.NORMAL); icons.add(R.drawable.baseline_done_all_24);
    }
    if (manage || own) {
      ids.add(R.id.btn_tgx101TopicEdit); titles.add(Lang.getString(R.string.Tgx101TopicEdit)); colors.add(OptionColor.NORMAL); icons.add(R.drawable.baseline_edit_24);
    }
    if (manage) {
      ids.add(R.id.btn_tgx101TopicPin); titles.add(Lang.getString(topic.isPinned ? R.string.Tgx101TopicUnpin : R.string.Tgx101TopicPin)); colors.add(OptionColor.NORMAL); icons.add(topic.isPinned ? R.drawable.deproko_baseline_pin_undo_24 : R.drawable.deproko_baseline_pin_24);
    }
    if (manage || own) {
      ids.add(R.id.btn_tgx101TopicClose); titles.add(Lang.getString(topic.info.isClosed ? R.string.Tgx101TopicReopen : R.string.Tgx101TopicClose)); colors.add(OptionColor.NORMAL); icons.add(R.drawable.baseline_lock_24);
    }
    if (manage && topic.info.isGeneral) {
      ids.add(R.id.btn_tgx101TopicHide); titles.add(Lang.getString(topic.info.isHidden ? R.string.Tgx101TopicUnhide : R.string.Tgx101TopicHide)); colors.add(OptionColor.NORMAL); icons.add(R.drawable.baseline_visibility_24);
    }
    if (manage && !topic.info.isGeneral) {
      ids.add(R.id.btn_tgx101TopicDelete); titles.add(Lang.getString(R.string.Tgx101TopicDelete)); colors.add(OptionColor.RED); icons.add(R.drawable.baseline_delete_24);
    }
    showOptions(topic.info.name, toArray(ids), titles.toArray(new String[0]), toArray(colors), toArray(icons), (itemView, id) -> {
      long chatId = getArgumentsStrict().chat.id;
      int topicId = topic.info.forumTopicId;
      if (id == R.id.btn_tgx101NotifOn || id == R.id.btn_tgx101NotifOff) {
        tdlib.setTopicMuteFor(chatId, topicId, topic.notificationSettings, id == R.id.btn_tgx101NotifOn ? 0 : TdlibUi.MUTE_FOREVER, null);
      } else if (id == R.id.btn_mute) {
        tdlib.ui().showTopicMuteOptions(this, chatId, topicId, topic.notificationSettings, null);
      } else if (id == R.id.btn_markChatAsRead) {
        long lastId = topic.lastMessage.id;
        tdlib.send(new TdApi.ViewMessages(chatId, new long[] {lastId}, new TdApi.MessageSourceForumTopicHistory(), true), (ok, error) -> {
          if (error == null) noteRead(tdlib, chatId, topicId, lastId);
          runOnUiThreadOptional(() -> {
            tgx101KeepOwnRead(topic);
            rowsChanged();
          });
        });
      } else if (id == R.id.btn_tgx101TopicEdit) {
        editTopic(topic);
      } else if (id == R.id.btn_tgx101TopicPin) {
        send(new TdApi.ToggleForumTopicIsPinned(chatId, topicId, !topic.isPinned));
      } else if (id == R.id.btn_tgx101TopicClose) {
        send(new TdApi.ToggleForumTopicIsClosed(chatId, topicId, !topic.info.isClosed));
      } else if (id == R.id.btn_tgx101TopicHide) {
        send(new TdApi.ToggleGeneralForumTopicIsHidden(chatId, !topic.info.isHidden));
      } else if (id == R.id.btn_tgx101TopicDelete) {
        showOptions(Lang.getString(R.string.Tgx101TopicDeleteConfirm, topic.info.name), new int[] {R.id.btn_done, R.id.btn_cancel}, new String[] {Lang.getString(R.string.Tgx101TopicDelete), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (v, confirm) -> {
          if (confirm == R.id.btn_done) send(new TdApi.DeleteForumTopic(chatId, topicId));
          return true;
        });
      }
      return true;
    });
  }

  private void send (TdApi.Function<TdApi.Ok> function) {
    tdlib.send(function, (ok, error) -> runOnUiThreadOptional(() -> {
      if (ok == null) UI.showToast(TD.toErrorString(error), Toast.LENGTH_SHORT);
      load();
    }));
  }

  private static int[] toArray (List<Integer> list) {
    int[] array = new int[list.size()];
    for (int i = 0; i < array.length; i++) array[i] = list.get(i);
    return array;
  }

  // List

  private static final int VIEW_TOPIC = 0, VIEW_ACTION = 1, VIEW_EMPTY = 2, VIEW_SWITCH = 3;

  private final class TopicsAdapter extends RecyclerView.Adapter<Row> {
    @Override
    public int getItemViewType (int position) {
      Object item = rows.get(position);
      return item == ROW_SWITCH ? VIEW_SWITCH : item == ROW_EMPTY ? VIEW_EMPTY : item instanceof TdApi.ForumTopic ? VIEW_TOPIC : VIEW_ACTION;
    }

    @NonNull
    @Override
    public Row onCreateViewHolder (@NonNull ViewGroup parent, int viewType) {
      if (viewType == VIEW_SWITCH) {
        org.thunderdog.challegram.component.chat.Tgx101TopicsSwitch view = new org.thunderdog.challegram.component.chat.Tgx101TopicsSwitch(context(), false);
        view.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(org.thunderdog.challegram.component.chat.Tgx101TopicsSwitch.HEIGHT + 4f)));
        view.setPadding(0, Screen.dp(4f), 0, 0);
        view.setListener(toFeed -> {
          if (toFeed) openAllMessages();
        });
        topicsSwitch = view;
        addThemeInvalidateListener(view);
        return new Row(view);
      }
      return new Row(context(), viewType);
    }

    @Override
    public void onBindViewHolder (@NonNull Row holder, int position) {
      Object item = rows.get(position);
      if (item instanceof TdApi.ForumTopic) {
        holder.bindTopic((TdApi.ForumTopic) item);
      } else if (item == ROW_EMPTY) {
        holder.bindEmpty();
      }
    }

    @Override
    public int getItemCount () {
      return rows.size();
    }
  }

  private final class Row extends RecyclerView.ViewHolder {
    private final LinearLayout layout;
    private final TextView icon, title, subtitle, date, badge, mentionBadge;
    private final ImageView reactionBadge, actionIcon, stateIcon, muteIcon, lockIcon;

    private void showState (ImageView view, int res) {
      if (res != 0) {
        Drawable d = ContextCompat.getDrawable(context(), res);
        if (d != null) d.mutate().setColorFilter(Paints.getColorFilter(Theme.textDecentColor())); // TGx101: setTint needs Android 5
        view.setImageDrawable(d);
      }
      view.setVisibility(res != 0 ? View.VISIBLE : View.GONE);
    }

    Row (View view) {
      super(view);
      layout = null;
      icon = title = subtitle = date = badge = mentionBadge = null;
      reactionBadge = actionIcon = stateIcon = muteIcon = lockIcon = null;
    }

    Row (Context context, int viewType) {
      super(new LinearLayout(context));
      layout = (LinearLayout) itemView;
      layout.setOrientation(LinearLayout.HORIZONTAL);
      layout.setGravity(Gravity.CENTER_VERTICAL);
      layout.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, viewType == VIEW_TOPIC ? Screen.dp(72f) : Screen.dp(56f)));
      layout.setPadding(Screen.dp(16f), 0, Screen.dp(16f), 0);

      icon = new TextView(context);
      icon.setGravity(Gravity.CENTER);
      icon.setTextColor(0xffffffff);
      icon.setTypeface(Typeface.DEFAULT_BOLD);
      icon.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f);
      actionIcon = new ImageView(context);
      actionIcon.setScaleType(ImageView.ScaleType.CENTER);
      int iconSize = Screen.dp(viewType == VIEW_TOPIC ? 44f : 24f);
      LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(iconSize, iconSize);
      iconParams.rightMargin = Screen.dp(viewType == VIEW_TOPIC ? 14f : 24f);
      layout.addView(viewType == VIEW_TOPIC ? icon : actionIcon, iconParams);

      LinearLayout texts = new LinearLayout(context);
      texts.setOrientation(LinearLayout.VERTICAL);
      layout.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

      LinearLayout titleLine = new LinearLayout(context);
      titleLine.setOrientation(LinearLayout.HORIZONTAL);
      titleLine.setGravity(Gravity.CENTER_VERTICAL);
      texts.addView(titleLine);
      title = newText(context, 16f, viewType == VIEW_TOPIC);
      titleLine.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      stateIcon = new ImageView(context);
      LinearLayout.LayoutParams stateParams = new LinearLayout.LayoutParams(Screen.dp(16f), Screen.dp(16f));
      stateParams.leftMargin = Screen.dp(6f);
      muteIcon = new ImageView(context);
      titleLine.addView(muteIcon, new LinearLayout.LayoutParams((ViewGroup.MarginLayoutParams) stateParams));
      lockIcon = new ImageView(context);
      titleLine.addView(lockIcon, new LinearLayout.LayoutParams((ViewGroup.MarginLayoutParams) stateParams));
      titleLine.addView(stateIcon, stateParams);
      date = newText(context, 13f, false);
      LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      dateParams.leftMargin = Screen.dp(8f);
      titleLine.addView(date, dateParams);

      LinearLayout subtitleLine = new LinearLayout(context);
      subtitleLine.setOrientation(LinearLayout.HORIZONTAL);
      subtitleLine.setGravity(Gravity.CENTER_VERTICAL);
      texts.addView(subtitleLine);
      subtitle = newText(context, 14f, false);
      subtitleLine.addView(subtitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      // a reaction, a mention, the count — each its own, as in the chat list
      reactionBadge = new ImageView(context);
      reactionBadge.setScaleType(ImageView.ScaleType.CENTER);
      reactionBadge.setVisibility(View.GONE);
      LinearLayout.LayoutParams reactionParams = new LinearLayout.LayoutParams(Screen.dp(22f), Screen.dp(22f));
      reactionParams.leftMargin = Screen.dp(8f);
      subtitleLine.addView(reactionBadge, reactionParams);
      mentionBadge = newBadge(context);
      mentionBadge.setText("@");
      mentionBadge.setVisibility(View.GONE);
      LinearLayout.LayoutParams mentionParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(22f));
      mentionParams.leftMargin = Screen.dp(8f);
      subtitleLine.addView(mentionBadge, mentionParams);
      badge = newBadge(context);
      LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(22f));
      badgeParams.leftMargin = Screen.dp(8f);
      subtitleLine.addView(badge, badgeParams);

      if (viewType == VIEW_EMPTY) {
        layout.setGravity(Gravity.CENTER);
        actionIcon.setVisibility(View.GONE);
      }
    }

    private TextView newText (Context context, float sizeDp, boolean bold) {
      TextView view = new TextView(context);
      view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp);
      view.setSingleLine(true);
      view.setEllipsize(TextUtils.TruncateAt.END);
      if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
      return view;
    }

    private TextView newBadge (Context context) {
      TextView view = newText(context, 12f, true);
      view.setGravity(Gravity.CENTER);
      view.setMinWidth(Screen.dp(22f));
      view.setPadding(Screen.dp(6f), Screen.dp(1f), Screen.dp(6f), Screen.dp(1f));
      return view;
    }

    private GradientDrawable pill (boolean muted) {
      GradientDrawable pill = new GradientDrawable();
      pill.setCornerRadius(Screen.dp(11f));
      pill.setColor(Theme.getColor(muted ? ColorId.badgeMuted : ColorId.badge));
      return pill;
    }

    private void applyTheme () {
      layout.setBackgroundColor(Theme.fillingColor());
      RippleSupport.setSimpleWhiteBackground(layout, Tgx101TopicsController.this);
      title.setTextColor(Theme.textAccentColor());
      subtitle.setTextColor(Theme.textDecentColor());
      date.setTextColor(Theme.textDecentColor());
    }

    void bindTopic (TdApi.ForumTopic topic) {
      applyTheme();
      TdApi.ForumTopicInfo info = topic.info;
      fillTopicIcon(icon, info);

      title.setText(info.isHidden ? info.name + " · " + Lang.getString(R.string.Tgx101TopicHidden) : info.name);
      showState(muteIcon, tdlib.topicMuteFor(getArgumentsStrict().chat.id, topic.notificationSettings) > 0 ? R.drawable.baseline_notifications_off_24 : 0);
      showState(lockIcon, topic.info.isClosed ? R.drawable.baseline_lock_24 : 0); // (a pinned topic didn't show it was closed)
      showState(stateIcon, topic.isPinned ? R.drawable.deproko_baseline_pin_24 : 0);

      TdApi.Message last = topic.lastMessage;
      String draftText = topic.draftMessage != null && topic.draftMessage.content instanceof TdApi.DraftMessageContentText ? ((TdApi.DraftMessageContentText) topic.draftMessage.content).text.text : null;
      if (!StringUtils.isEmpty(draftText)) {
        // the topic's draft first, as in the official app: «Draft:» in red
        String label = Lang.getString(R.string.Tgx101TopicDraft);
        android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(label).append(": ").append(draftText.replace('\n', ' '));
        b.setSpan(new android.text.style.ForegroundColorSpan(Theme.textRedColor()), 0, label.length() + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        subtitle.setText(b);
        if (last != null) {
          date.setText(Lang.timeOrDateShort(Math.max(last.date, topic.draftMessage.date), TimeUnit.SECONDS));
          date.setVisibility(View.VISIBLE);
        }
      } else if (last != null) {
        String text = ContentPreview.getChatListPreview(tdlib, last.chatId, last, false).buildText(true);
        String sender = last.isOutgoing ? Lang.getString(R.string.FromYou) : tdlib.senderName(last, false, true);
        if (StringUtils.isEmpty(sender)) {
          subtitle.setText(text);
        } else {
          // the author in the accent colour, as in the chat list
          android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(sender).append(": ").append(text);
          b.setSpan(new android.text.style.ForegroundColorSpan(Theme.getColor(ColorId.textLink)), 0, sender.length() + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          subtitle.setText(b);
        }
        date.setText(Lang.timeOrDateShort(last.date, TimeUnit.SECONDS));
        date.setVisibility(View.VISIBLE);
      } else {
        subtitle.setText(Lang.getString(R.string.Tgx101TopicNoMessages));
        date.setVisibility(View.GONE);
      }

      // muted: its own setting, or the group's when it uses the default — grey, as in the chat list
      boolean muted = tdlib.topicMuteFor(getArgumentsStrict().chat.id, topic.notificationSettings) > 0;
      if (topic.unreadReactionCount > 0) {
        Drawable heart = ContextCompat.getDrawable(context(), R.drawable.baseline_favorite_14);
        if (heart != null) heart.mutate().setColorFilter(Paints.getColorFilter(Theme.getColor(muted ? ColorId.badgeMutedText : ColorId.badgeText)));
        reactionBadge.setImageDrawable(heart);
        reactionBadge.setBackground(pill(muted));
      }
      reactionBadge.setVisibility(topic.unreadReactionCount > 0 ? View.VISIBLE : View.GONE);
      if (topic.unreadMentionCount > 0) {
        mentionBadge.setBackground(pill(false));
        mentionBadge.setTextColor(Theme.getColor(ColorId.badgeText));
      }
      mentionBadge.setVisibility(topic.unreadMentionCount > 0 ? View.VISIBLE : View.GONE);
      // a mention alone says it all without «1»
      boolean showCount = topic.unreadCount > 0 && !(topic.unreadCount == 1 && topic.unreadMentionCount > 0);
      if (showCount) {
        badge.setBackground(pill(muted));
        badge.setTextColor(Theme.getColor(muted ? ColorId.badgeMutedText : ColorId.badgeText));
        badge.setText(topic.unreadCount > 999 ? "999+" : String.valueOf(topic.unreadCount));
      }
      badge.setVisibility(showCount ? View.VISIBLE : View.GONE);

      layout.setOnClickListener(v -> openTopic(topic));
      layout.setOnLongClickListener(v -> {
        showTopicOptions(topic);
        return true;
      });
    }

    void bindAction (int iconRes, String text, View.OnClickListener listener) {
      applyTheme();
      Drawable d = ContextCompat.getDrawable(context(), iconRes);
      if (d != null) d.mutate().setColorFilter(Paints.getColorFilter(Theme.getColor(ColorId.iconActive))); // TGx101: setTint needs Android 5
      actionIcon.setImageDrawable(d);
      title.setText(text);
      title.setTextColor(Theme.getColor(ColorId.textNeutral));
      subtitle.setVisibility(View.GONE);
      date.setVisibility(View.GONE);
      badge.setVisibility(View.GONE);
      mentionBadge.setVisibility(View.GONE);
      reactionBadge.setVisibility(View.GONE);
      showState(muteIcon, 0);
      showState(lockIcon, 0);
      showState(stateIcon, 0);
      layout.setOnClickListener(listener);
      layout.setOnLongClickListener(null);
    }

    void bindEmpty () {
      layout.setBackgroundColor(Theme.backgroundColor());
      title.setText(Lang.getString(R.string.Tgx101TopicsEmpty));
      title.setGravity(Gravity.CENTER);
      title.setTextColor(Theme.textDecentColor());
      subtitle.setVisibility(View.GONE);
      date.setVisibility(View.GONE);
      badge.setVisibility(View.GONE);
      mentionBadge.setVisibility(View.GONE);
      reactionBadge.setVisibility(View.GONE);
      showState(muteIcon, 0);
      showState(lockIcon, 0);
      showState(stateIcon, 0);
      layout.setOnClickListener(null);
    }
  }

  private static String firstLetter (String name) {
    if (StringUtils.isEmpty(name)) return "#";
    int cp = name.codePointAt(0);
    return new String(Character.toChars(Character.toUpperCase(cp)));
  }
}
