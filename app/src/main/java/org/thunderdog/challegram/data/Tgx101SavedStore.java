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
import org.thunderdog.challegram.telegram.GlobalMessageListener;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * TGx101 (user 2026-10-15, approved mockups «Избранное как хранилище»): what Telegram itself can't keep for Saved
 * Messages lives here, per account, on this phone — folders (name, colour, which messages), tags given by name to
 * messages that can't carry a #hashtag (forwarded ones), which folders / tags are tiles on the home screen, and the
 * Saved settings. Message ids follow a message after it is sent (temporary → real id) and are dropped when deleted.
 */
public final class Tgx101SavedStore implements GlobalMessageListener {

  // Settings

  public static final int SHEET_ALWAYS = 0, SHEET_EXTERNAL_ONLY = 1, SHEET_NEVER = 2;
  public static final int OPEN_HOME = 0, OPEN_FEED = 1;
  /** how the folders look on the storage's home screen (user 2026-10-16: capsules first, the tiles stay to choose) */
  public static final int VIEW_TILES = 0, VIEW_CAPSULES = 1, VIEW_MOSAIC = 2; // mosaic: user 2026-10-17, mockup «Ж»
  public static final int TILE_AUTO = 0, TILE_SMALL = 1, TILE_WIDE = 2, TILE_TALL = 3, TILE_BIG = 4;

  /** blue, orange, green, violet, raspberry, teal, olive gold — and since 2026-10-16 (user «да» to 12 colours and a choice):
   *  red, pink, yellow, indigo, grey. The first seven keep their places: a folder's colour is its number here */
  public static final int[] FOLDER_COLORS = {0xff3f7cad, 0xffc0662a, 0xff2e8a4a, 0xff7c4fb0, 0xffb53c57, 0xff2a8c8c, 0xff8a7a2a,
    0xffd04545, 0xffcc4f96, 0xffc79a14, 0xff4d5fc9, 0xff6c7a87};
  /** the palette size folders were numbered against before the choice existed: their number was taken modulo this */
  private static final int OLD_PALETTE = 7;

  public static final class Folder {
    public final long id;
    public String name;
    public int colorIndex;
    public final LinkedHashSet<Long> messageIds = new LinkedHashSet<>();
    public boolean onHome = true;
    /** (user 2026-10-17, mockup «З» in the look of «Ж») the tile's size in the mosaic: auto (by how many records), or chosen */
    public int tileSize = TILE_AUTO;
    // TGx101 (approved mockup «Поделиться папкой»): the shared copy — a private channel / group, its invite link, what is
    // already copied there (to go on after a break and to add only what's new)
    public long shareChatId;
    public String shareLink;
    public boolean shareChannel = true, shareAuto = true, shareCopies = true, shareApproval;
    public final LinkedHashSet<Long> sharedIds = new LinkedHashSet<>();

    public boolean isShared () {
      return shareChatId != 0;
    }

    /** what is in the folder and not yet in its shared copy, oldest first */
    public List<Long> unshared () {
      List<Long> out = new ArrayList<>();
      for (long id : messageIds) if (!sharedIds.contains(id)) out.add(id);
      java.util.Collections.sort(out);
      return out;
    }

    Folder (long id, String name, int colorIndex) {
      this.id = id;
      this.name = name;
      this.colorIndex = colorIndex;
    }

    public int color () {
      return FOLDER_COLORS[Math.abs(colorIndex) % FOLDER_COLORS.length];
    }
  }

  private static final Map<Integer, Tgx101SavedStore> instances = new java.util.HashMap<>();
  private static boolean listenerAdded;
  @SuppressWarnings("FieldCanBeLocal")
  private static GlobalMessageListener listener;

  public static synchronized Tgx101SavedStore get (Tdlib tdlib) {
    Tgx101SavedStore store = instances.get(tdlib.id());
    if (store == null) {
      store = new Tgx101SavedStore(tdlib);
      instances.put(tdlib.id(), store);
    }
    ensureListener();
    return store;
  }

  /** From app start: the «Saved» banner has to see what is saved before Saved is first opened */
  public static synchronized void ensureListener () {
    if (!listenerAdded) {
      listenerAdded = true;
      org.thunderdog.challegram.Tgx101Diag.mark("saved store: listening");
      // the global list keeps listeners by weak reference: without this field the listener was collected at once
      // (test 2026-10-15: no banner, no id upkeep)
      TdlibManager.instance().global().addMessageListener(listener = new GlobalMessageListener() {
        @Override
        public void onMessageSendSucceeded (Tdlib tdlib, TdApi.Message message, long oldMessageId) {
          org.thunderdog.challegram.Tgx101Diag.mark("saved store: sent " + message.chatId + "/" + message.id + " (self " + tdlib.selfChatId() + ")");
          if (message.chatId == tdlib.selfChatId() && !Tgx101SavedCloud.isCloudFile(message)) {
            get(tdlib).remap(oldMessageId, message.id);
            onSavedHere(tdlib, message); // only what this phone sent arrives here — already with its real id
            Tgx101AiAutoTag.queue(tdlib, message); // (user 2026-10-21) AI tags, when turned on
            Tgx101AutoFile.queue(tdlib, message); // (user 2026-11-14) into a folder by itself, when turned on
          }
        }

        @Override
        public void onMessagesDeleted (Tdlib tdlib, long chatId, long[] messageIds) {
          if (chatId == tdlib.selfChatId()) get(tdlib).forget(messageIds);
        }

      });
    }
  }

  // «Saved» banner (mockups 7 and 9): something this phone just sent to Saved Messages

  private static long externalShareAt;
  private static long suppressUntil;

  /** The share sheet was opened from another app: what is saved in the next minutes counts as «from another app» */
  public static void markExternalShare () {
    externalShareAt = android.os.SystemClock.uptimeMillis();
  }

  private static long routeUntil;
  private static @Nullable org.thunderdog.challegram.telegram.MessageListener routeListener;
  private static @Nullable Tdlib routeTdlib;
  /** sent to Saved while routing, not yet arrived (a video may finish uploading after the folder is shown again) */
  private static final java.util.HashSet<Long> routeWaiting = new java.util.HashSet<>();

  /**
   * TGx101 (user 2026-11-28 23:07 «в папке хранилища или при нажатии на хэштег должно появляться поле ввода, чтобы туда
   * отправить медиа, голосовое или текст, которое автоматом закрепляется за хэштегом или за папкой»): the attachment menu
   * of a folder's / tag's field lives in the Saved feed — what is sent to Saved from this phone meanwhile goes into that
   * folder / gets that tag once it arrives, until the folder's screen is shown again or {@code ms} pass
   */
  public static void routeTo (Tdlib tdlib, long folderId, @Nullable String tag, long ms) {
    stopRoute();
    dropRouteListener();
    final long chatId = tdlib.selfChatId();
    routeUntil = android.os.SystemClock.uptimeMillis() + ms;
    routeTdlib = tdlib;
    routeListener = new org.thunderdog.challegram.telegram.MessageListener() {
      @Override
      public void onNewMessage (TdApi.Message message) {
        if (message.chatId != chatId || message.sendingState == null || message.schedulingState != null) return;
        org.thunderdog.challegram.tool.UI.post(() -> {
          if (android.os.SystemClock.uptimeMillis() < routeUntil) routeWaiting.add(message.id);
        });
      }

      @Override
      public void onMessageSendSucceeded (TdApi.Message message, long oldMessageId) {
        org.thunderdog.challegram.tool.UI.post(() -> {
          if (!routeWaiting.remove(oldMessageId)) return;
          get(tdlib).remap(oldMessageId, message.id);
          if (folderId != 0) {
            get(tdlib).putInFolder(folderId, new long[] {message.id});
          } else if (tag != null) {
            java.util.List<TdApi.Message> one = new java.util.ArrayList<>();
            one.add(message);
            org.thunderdog.challegram.ui.Tgx101SavedActions.tagQuietly(tdlib, one, tag);
          }
          org.thunderdog.challegram.Tgx101Diag.mark("saved store: " + message.id + " routed to " + (folderId != 0 ? "folder " + folderId : "#" + tag));
          if (routeUntil == 0 && routeWaiting.isEmpty()) dropRouteListener();
        });
      }

      @Override
      public void onMessageSendFailed (TdApi.Message message, long oldMessageId, TdApi.Error error) {
        org.thunderdog.challegram.tool.UI.post(() -> {
          routeWaiting.remove(oldMessageId);
          if (routeUntil == 0 && routeWaiting.isEmpty()) dropRouteListener();
        });
      }
    };
    tdlib.listeners().subscribeToMessageUpdates(chatId, routeListener);
    org.thunderdog.challegram.Tgx101Diag.mark("saved store: what is sent to Saved now goes to " + (folderId != 0 ? "folder " + folderId : "#" + tag));
  }

  /** no new sends are routed; the ones on their way still arrive where they were meant */
  public static void stopRoute () {
    if (routeUntil != 0) org.thunderdog.challegram.Tgx101Diag.mark("saved store: routing ended, " + routeWaiting.size() + " on their way");
    routeUntil = 0;
    if (routeWaiting.isEmpty()) dropRouteListener();
  }

  private static void dropRouteListener () {
    if (routeListener != null && routeTdlib != null) {
      routeTdlib.listeners().unsubscribeFromMessageUpdates(routeTdlib.selfChatId(), routeListener);
    }
    routeListener = null;
    routeTdlib = null;
    routeWaiting.clear();
  }

  /** No banner for a moment (a note typed on the Saved home screen, a reminder copy) */
  public static void suppressBanner (long ms) {
    suppressUntil = android.os.SystemClock.uptimeMillis() + ms;
  }

  private static final List<Long> pendingIds = new ArrayList<>();
  private static long pendingSource; // the chat all of them came from, 0 when none or different ones (a channel's id is negative)
  private static Runnable pendingShow;

  /**
   * TGx101 (test 2026-10-15: a message forwarded to Saved arrives ready, never «sent», so the update listeners can't
   * tell it was saved here): the places that save — share / forward sheet, swipe «Save», the menu — pass what Telegram
   * answered here. Several answers in a row (an album, several chats) make one banner.
   */
  public static void onSavedResult (Tdlib tdlib, TdApi.Object result) {
    if (result == null) return;
    if (result.getConstructor() == TdApi.Message.CONSTRUCTOR) {
      onSavedHere(tdlib, (TdApi.Message) result);
    } else if (result.getConstructor() == TdApi.Messages.CONSTRUCTOR) {
      for (TdApi.Message m : ((TdApi.Messages) result).messages) onSavedHere(tdlib, m);
    }
  }

  /** The chat a send / forward request goes to (0 for anything else) */
  public static long targetChatId (TdApi.Function<?> f) {
    switch (f.getConstructor()) {
      case TdApi.SendMessage.CONSTRUCTOR: return ((TdApi.SendMessage) f).chatId;
      case TdApi.SendMessageAlbum.CONSTRUCTOR: return ((TdApi.SendMessageAlbum) f).chatId;
      case TdApi.ForwardMessages.CONSTRUCTOR: return ((TdApi.ForwardMessages) f).chatId;
    }
    return 0;
  }

  /** {@code base} for any request; one to Saved Messages also reports what was saved (the banner) */
  public static org.drinkless.tdlib.Client.ResultHandler savedAware (Tdlib tdlib, TdApi.Function<?> f, org.drinkless.tdlib.Client.ResultHandler base) {
    if (targetChatId(f) != tdlib.selfChatId() || tdlib.selfChatId() == 0) return base;
    return object -> {
      base.onResult(object);
      onSavedResult(tdlib, object);
    };
  }

  private static void onSavedHere (Tdlib tdlib, TdApi.Message m) {
    org.thunderdog.challegram.Tgx101Diag.mark("saved store: saved here " + (m != null ? m.id : 0) + (m != null && m.schedulingState != null ? " scheduled" : "") + (m != null && m.sendingState != null ? " (sending)" : ""));
    if (m == null || m.chatId != tdlib.selfChatId() || m.schedulingState != null || Tgx101SavedCloud.isCloudFile(m)) return;
    if (m.sendingState instanceof TdApi.MessageSendingStatePending) {
      // (user 2026-10-20: a video shared into Saved from another app — no «where to keep it» sheet): a file still being
      // sent has only a temporary id; the sheet waits for the real one (the chat's own listener, which always comes)
      waitSent(tdlib, m.id);
      return;
    }
    long now = android.os.SystemClock.uptimeMillis();
    if (now < suppressUntil) return;
    final boolean external = now - externalShareAt < 120_000L;
    org.thunderdog.challegram.tool.UI.post(() -> {
      // typing in the Saved feed itself: every message is «saved», no banner for each
      org.thunderdog.challegram.BaseActivity a = org.thunderdog.challegram.tool.UI.getUiContext();
      org.thunderdog.challegram.navigation.ViewController<?> top = a != null ? a.navigation().getCurrentStackItem() : null;
      if (!external && top instanceof org.thunderdog.challegram.ui.MessagesController && ((org.thunderdog.challegram.ui.MessagesController) top).getChatId() == tdlib.selfChatId()) return;
      synchronized (pendingIds) {
        long source = sourceChatOf(tdlib, m);
        pendingSource = pendingIds.isEmpty() || pendingSource == source ? source : 0;
        if (!pendingIds.contains(m.id)) pendingIds.add(m.id); // one message may be announced twice (single and batch)
        if (pendingShow != null) org.thunderdog.challegram.tool.UI.removePendingRunnable(pendingShow);
        pendingShow = () -> {
          long[] ids;
          long sourceChat;
          synchronized (pendingIds) {
            ids = new long[pendingIds.size()];
            for (int i = 0; i < ids.length; i++) ids[i] = pendingIds.get(i);
            pendingIds.clear();
            pendingShow = null;
            sourceChat = pendingSource;
          }
          if (external) externalShareAt = 0;
          org.thunderdog.challegram.ui.Tgx101SavedActions.showSavedBanner(tdlib, ids, external, sourceChat);
        };
        // an album or several forwarded messages arrive together: one banner for all of them
        org.thunderdog.challegram.tool.UI.post(pendingShow, 600);
      }
    });
  }

  /** The chat a saved message was forwarded from: what a chat's remembered choice is looked up by; 0 for a note of one's own */
  private static long sourceChatOf (Tdlib tdlib, TdApi.Message m) {
    if (m.forwardInfo == null) return 0;
    long chatId = 0;
    if (m.forwardInfo.source != null && m.forwardInfo.source.chatId != 0) {
      chatId = m.forwardInfo.source.chatId;
    } else if (m.forwardInfo.origin instanceof TdApi.MessageOriginChannel) {
      chatId = ((TdApi.MessageOriginChannel) m.forwardInfo.origin).chatId;
    } else if (m.forwardInfo.origin instanceof TdApi.MessageOriginChat) {
      chatId = ((TdApi.MessageOriginChat) m.forwardInfo.origin).senderChatId;
    }
    return chatId == tdlib.selfChatId() ? 0 : chatId;
  }

  // (user 2026-11-05 «для каждого канала или группы своя память … запомнить для этого чата»): what is saved from a chat goes
  // on its own to the folder, tag and reaction picked once for that chat

  public static final class ChatRule {
    public long folderId;
    public @Nullable String tag, reaction;

    boolean isEmpty () {
      return folderId == 0 && tag == null && reaction == null;
    }
  }

  private final java.util.HashMap<Long, ChatRule> chatRules = new java.util.HashMap<>();

  public synchronized @Nullable ChatRule chatRule (long chatId) {
    return chatRules.get(chatId);
  }

  public synchronized void rememberForChat (long chatId, long folderId, @Nullable String tag, @Nullable String reaction) {
    if (chatId == 0) return;
    ChatRule rule = chatRules.get(chatId);
    if (rule == null) {
      rule = new ChatRule();
      chatRules.put(chatId, rule);
    }
    if (folderId != 0) rule.folderId = folderId;
    if (tag != null) rule.tag = tag;
    if (reaction != null) rule.reaction = reaction;
    save();
  }

  public synchronized void forgetChat (long chatId) {
    if (chatRules.remove(chatId) != null) save();
  }

  private static void waitSent (Tdlib tdlib, long tempId) {
    final long chatId = tdlib.selfChatId();
    final org.thunderdog.challegram.telegram.MessageListener[] l = new org.thunderdog.challegram.telegram.MessageListener[1];
    l[0] = new org.thunderdog.challegram.telegram.MessageListener() {
      @Override
      public void onMessageSendSucceeded (TdApi.Message message, long oldMessageId) {
        if (oldMessageId != tempId) return;
        tdlib.listeners().unsubscribeFromMessageUpdates(chatId, l[0]);
        get(tdlib).remap(oldMessageId, message.id);
        onSavedHere(tdlib, message);
      }

      @Override
      public void onMessageSendFailed (TdApi.Message message, long oldMessageId, TdApi.Error error) {
        if (oldMessageId == tempId) tdlib.listeners().unsubscribeFromMessageUpdates(chatId, l[0]);
      }
    };
    tdlib.listeners().subscribeToMessageUpdates(chatId, l[0]);
  }

  private final int accountId;
  final Tdlib tdlib;
  /** set by the folder sharing: a shared folder got something new */
  public static me.vkryl.core.lambda.RunnableData<long[]> onShareChanged;

  public synchronized void markShared (long folderId, long[] ids) {
    Folder f = folder(folderId);
    if (f == null) return;
    for (long id : ids) f.sharedIds.add(id);
    save();
  }

  public synchronized void setShare (long folderId, long chatId, @Nullable String link) {
    Folder f = folder(folderId);
    if (f == null) return;
    f.shareChatId = chatId;
    f.shareLink = link;
    if (chatId == 0) f.sharedIds.clear();
    save();
  }
  private final List<Folder> folders = new ArrayList<>();
  /** tag name (without #, lower case) → message ids tagged by name on this phone */
  private final Map<String, LinkedHashSet<Long>> localTags = new LinkedHashMap<>();
  /** tags shown as tiles on the home screen */
  private final LinkedHashSet<String> homeTags = new LinkedHashSet<>();
  private long nextFolderId = 1;
  /** reaction (emoji) → message ids marked with it on this phone (Telegram's own reaction tags need Premium) */
  private final Map<String, LinkedHashSet<Long>> localReactions = new LinkedHashMap<>();
  /** where the swipe buttons on «Recent» put a message with one tap */
  public long lastFolderId;
  public String lastTag;
  /** (group 2026-11-05) where the music player's ♥ saves: 0 — not chosen yet, the folder named after the default */
  public long playerFolderId;

  public int sheetMode = SHEET_NEVER; // (user 2026-12-07 «плашка папка метка… отключена для новых пользователей по умолчанию»): who has a store keeps its «sheet»
  // TGx101 (user 2026-11-20, the Storage's defaults for a new install): Saved Messages first, no «Inbox» tile, the
  // buttons' names on; who has the app keeps what is saved (the loader below keeps the old defaults for missing keys)
  public int openMode = OPEN_FEED;
  public boolean inboxTile = false;
  public boolean showPinned = true;
  public boolean hashtagOwn = true;
  /** words on the selection panel's buttons (off: signs only) */
  public boolean panelLabels = true; // (user 2026-10-17 icons only; 2026-11-20 — a new install has the names on)
  /** (user 2026-10-17 «свайп — на выбор, кому как удобно») the home screen's swipe «back»: either way, to the right, to the left */
  public static final int BACK_BOTH = 0, BACK_RIGHT = 1, BACK_LEFT = 2;
  public int backSwipe = BACK_LEFT; // (user 2026-10-17 «по умолчанию свайп налево»)
  public int folderView = VIEW_MOSAIC;
  /** (user 2026-10-16) off: Saved Messages is the usual chat — no storage screen, button or pull to it; the folders stay */
  public boolean storageOn = true;
  /** the round «chat ↔ storage» button (approved mockup 8 А) */
  public boolean switchButton = true;
  /** where the button was put, apart for the chat [0] and the storage [1]: the side and the height (0…1 of the free room, −1: the usual place) */
  public final boolean[] switchLeft = new boolean[2];
  public final float[] switchY = {-1f, -1f};
  /** (user 2026-10-18 «одна высота и расположение»): where the chat ↔ storage button stands — dp from the screen's bottom, -1 its usual place */
  public float switchBottomDp = -1f;

  /** no «Saved» banner after saving: turned off, or the storage itself is */
  public boolean bannerOff () {
    return !storageOn || sheetMode == SHEET_NEVER;
  }

  /** Saved Messages opens as the storage — not while the storage has its own row in the chat list (user 2026-10-21: then
   *  Saved Messages opens as Saved Messages) */
  public boolean opensStorage () {
    return storageOn && openMode == OPEN_HOME && !Settings.instance().tgx101StorageRow();
  }

  // the storage's row: the chat lists it was hidden from («main», «archive», «folder:<id>»)
  private String rowHiddenKey () {
    return "tgx101_storage_row_hidden_" + accountId;
  }

  public synchronized boolean isRowHidden (String listKey) {
    String raw = Settings.instance().pmc().getString(rowHiddenKey(), "");
    for (String k : raw.split(",")) if (k.equals(listKey)) return true;
    return false;
  }

  public synchronized void setRowHidden (String listKey, boolean hidden) {
    java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
    for (String k : Settings.instance().pmc().getString(rowHiddenKey(), "").split(",")) if (!k.isEmpty()) set.add(k);
    if (hidden) set.add(listKey); else set.remove(listKey);
    Settings.instance().pmc().putString(rowHiddenKey(), android.text.TextUtils.join(",", set));
  }

  // (user 2026-11-01 «хранилище отдельно, избранное отдельно закрепляется»): the storage's row has its own pin per list —
  // pinned it stands on top, unpinned among the chats by its date. Pinned unless unpinned by hand
  private String rowUnpinnedKey () {
    return "tgx101_storage_row_unpinned_" + accountId;
  }

  public synchronized boolean isRowPinned (String listKey) {
    for (String k : Settings.instance().pmc().getString(rowUnpinnedKey(), "").split(",")) if (k.equals(listKey)) return false;
    return true;
  }

  public synchronized void setRowPinned (String listKey, boolean pinned) {
    java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
    for (String k : Settings.instance().pmc().getString(rowUnpinnedKey(), "").split(",")) if (!k.isEmpty()) set.add(k);
    if (pinned) set.remove(listKey); else set.add(listKey);
    Settings.instance().pmc().putString(rowUnpinnedKey(), android.text.TextUtils.join(",", set));
  }

  public synchronized void showRowEverywhere () {
    Settings.instance().pmc().remove(rowHiddenKey());
  }

  public synchronized boolean hasHiddenRows () {
    return !Settings.instance().pmc().getString(rowHiddenKey(), "").isEmpty();
  }

  /** Kept here: the listener lists hold their listeners weakly */
  private org.thunderdog.challegram.telegram.MessageListener chatListener;

  private Tgx101SavedStore (Tdlib tdlib) {
    this.accountId = tdlib.id();
    this.tdlib = tdlib;
    load();
    // (test 2026-10-15: the app-wide message listener never got the «sent» update) — the Saved chat's own updates,
    // the path the chat screens use
    final long selfChatId = tdlib.selfChatId();
    if (selfChatId != 0) {
      chatListener = new org.thunderdog.challegram.telegram.MessageListener() {
        @Override
        public void onMessageSendSucceeded (TdApi.Message message, long oldMessageId) {
          org.thunderdog.challegram.Tgx101Diag.mark("saved store: sent " + message.id);
          remap(oldMessageId, message.id);
          onSavedHere(tdlib, message);
        }

        @Override
        public void onMessagesDeleted (long chatId, long[] messageIds) {
          forget(messageIds);
        }
      };
      tdlib.listeners().subscribeToMessageUpdates(selfChatId, chatListener);
      org.thunderdog.challegram.Tgx101Diag.mark("saved store: listening to " + selfChatId);
    }
  }

  private String key () {
    return "tgx101_saved_store_" + accountId;
  }

  // Folders

  public synchronized List<Folder> folders () {
    return new ArrayList<>(folders);
  }

  public synchronized @Nullable Folder folder (long id) {
    for (Folder f : folders) if (f.id == id) return f;
    return null;
  }

  public synchronized Folder createFolder (String name) {
    Folder f = new Folder(nextFolderId++, name.trim(), folders.size() % FOLDER_COLORS.length);
    folders.add(f);
    save();
    return f;
  }

  public synchronized void setFolderTileSize (long id, int size) {
    Folder f = folder(id);
    if (f != null && size >= TILE_AUTO && size <= TILE_BIG) {
      f.tileSize = size;
      save();
    }
  }

  public synchronized void setFolderColor (long id, int colorIndex) {
    Folder f = folder(id);
    if (f != null && colorIndex >= 0 && colorIndex < FOLDER_COLORS.length) {
      f.colorIndex = colorIndex;
      save();
    }
  }

  public synchronized void renameFolder (long id, String name) {
    Folder f = folder(id);
    if (f != null) {
      f.name = name.trim();
      save();
    }
  }

  public synchronized void deleteFolder (long id) {
    Folder f = folder(id);
    if (f != null) {
      folders.remove(f);
      save();
    }
  }

  /** A message lives in one folder at most (moving it takes it out of the old one) */
  /** The player's ♥: its folder, or the one named so, made when it isn't there */
  public synchronized Folder playerFolder (String defaultName) {
    Folder chosen = folder(playerFolderId);
    if (chosen != null) return chosen;
    for (Folder f : folders) {
      if (defaultName.equalsIgnoreCase(f.name)) return f;
    }
    return createFolder(defaultName);
  }

  /** The same folder, when it's already there */
  public synchronized @Nullable Folder playerFolderIfAny (String defaultName) {
    Folder chosen = folder(playerFolderId);
    if (chosen != null) return chosen;
    for (Folder f : folders) {
      if (defaultName.equalsIgnoreCase(f.name)) return f;
    }
    return null;
  }

  public synchronized void setPlayerFolder (long folderId) {
    playerFolderId = folderId;
    save();
  }

  /** Doesn't become the folder of the quick buttons on «Recent» */
  public synchronized void putInFolderKeepingLast (long folderId, long[] messageIds) {
    final long last = lastFolderId;
    putInFolder(folderId, messageIds);
    if (lastFolderId != last) {
      lastFolderId = last;
      save();
    }
  }

  public synchronized void putInFolder (long folderId, long[] messageIds) {
    Folder target = folder(folderId);
    if (target == null) return;
    for (long id : messageIds) {
      for (Folder f : folders) f.messageIds.remove(id);
      target.messageIds.add(id);
    }
    lastFolderId = folderId;
    save();
    if (target.isShared() && target.shareAuto && onShareChanged != null) onShareChanged.runWithData(new long[] {accountId, folderId}); // «add new from the folder»
  }

  public synchronized void removeFromFolders (long[] messageIds) {
    for (long id : messageIds) for (Folder f : folders) f.messageIds.remove(id);
    save();
  }

  public synchronized @Nullable Folder folderOf (long messageId) {
    for (Folder f : folders) if (f.messageIds.contains(messageId)) return f;
    return null;
  }

  public synchronized boolean isFiled (long messageId) {
    return folderOf(messageId) != null;
  }

  /** (user 2026-10-16 «перемещения нет»): the folder goes right before / after another one — the order everywhere */
  public synchronized void moveFolder (long id, long targetId, boolean after) {
    Folder f = folder(id), target = folder(targetId);
    if (f == null || target == null || f == target) return;
    folders.remove(f);
    int at = folders.indexOf(target);
    folders.add(after ? at + 1 : at, f);
    save();
  }

  public synchronized void setFolderOnHome (long id, boolean onHome) {
    Folder f = folder(id);
    if (f != null) {
      f.onHome = onHome;
      save();
    }
  }

  // Tags

  public static String normalizeTag (String tag) {
    String t = tag.trim();
    while (t.startsWith("#")) t = t.substring(1);
    return t.replaceAll("\\s+", "_").toLowerCase(java.util.Locale.ROOT);
  }

  public synchronized void addLocalTag (String tag, long[] messageIds) {
    String t = normalizeTag(tag);
    if (t.isEmpty()) return;
    lastTag = t;
    LinkedHashSet<Long> set = localTags.get(t);
    if (set == null) {
      set = new LinkedHashSet<>();
      localTags.put(t, set);
    }
    for (long id : messageIds) set.add(id);
    save();
  }

  public synchronized List<Long> localTagged (String tag) {
    LinkedHashSet<Long> set = localTags.get(normalizeTag(tag));
    return set != null ? new ArrayList<>(set) : new ArrayList<>();
  }

  /** Every tag known here: given by name on this phone or shown on the home screen */
  public synchronized List<String> knownTags () {
    LinkedHashSet<String> all = new LinkedHashSet<>(homeTags);
    all.addAll(localTags.keySet());
    return new ArrayList<>(all);
  }

  /** how many messages carry the tag here (given on this phone) — the tags' order in the sheet */
  public synchronized int localTagCount (String tag) {
    LinkedHashSet<Long> set = localTags.get(normalizeTag(tag));
    return set != null ? set.size() : 0;
  }

  public synchronized void rememberTag (String tag) {
    String t = normalizeTag(tag);
    if (!t.isEmpty() && !t.equals(lastTag)) {
      lastTag = t;
      save();
    }
    if (!t.isEmpty() && !localTags.containsKey(t)) {
      localTags.put(t, new LinkedHashSet<>());
      save();
    }
  }

  /** (user 2026-10-17 «переименовывать теги»): the tag's messages, its place on the home screen and «last used» move to the new name */
  public synchronized void renameLocalTag (String from, String to) {
    String a = normalizeTag(from), b = normalizeTag(to);
    if (a.isEmpty() || b.isEmpty() || a.equals(b)) return;
    LinkedHashSet<Long> moved = localTags.remove(a);
    if (moved != null) {
      LinkedHashSet<Long> target = localTags.get(b);
      if (target == null) localTags.put(b, moved); else target.addAll(moved);
    } else if (!localTags.containsKey(b)) {
      localTags.put(b, new LinkedHashSet<>());
    }
    if (homeTags.contains(a)) {
      // the same place among the tiles
      List<String> order = new ArrayList<>(homeTags);
      homeTags.clear();
      for (String t : order) homeTags.add(t.equals(a) ? b : t);
    }
    if (a.equals(lastTag)) lastTag = b;
    save();
  }

  public synchronized boolean isTagOnHome (String tag) {
    return homeTags.contains(normalizeTag(tag));
  }

  public synchronized void setTagOnHome (String tag, boolean onHome) {
    String t = normalizeTag(tag);
    if (t.isEmpty()) return;
    if (onHome) homeTags.add(t); else homeTags.remove(t);
    save();
  }

  public synchronized List<String> homeTags () {
    return new ArrayList<>(homeTags);
  }

  // Reactions kept on this phone

  /** Marks (or, if all of them have it, unmarks) the messages; true when it was added */
  public synchronized boolean toggleLocalReaction (String emoji, long[] messageIds) {
    LinkedHashSet<Long> set = localReactions.get(emoji);
    if (set == null) {
      set = new LinkedHashSet<>();
      localReactions.put(emoji, set);
    }
    boolean all = true;
    for (long id : messageIds) if (!set.contains(id)) all = false;
    for (long id : messageIds) {
      if (all) set.remove(id);
      else set.add(id);
    }
    if (set.isEmpty()) localReactions.remove(emoji);
    save();
    return !all;
  }

  public synchronized List<Long> localReacted (String emoji) {
    LinkedHashSet<Long> set = localReactions.get(emoji);
    return set != null ? new ArrayList<>(set) : new ArrayList<>();
  }

  /** emoji → how many messages carry it here */
  public synchronized LinkedHashMap<String, Integer> localReactionCounts () {
    LinkedHashMap<String, Integer> out = new LinkedHashMap<>();
    for (Map.Entry<String, LinkedHashSet<Long>> e : localReactions.entrySet()) out.put(e.getKey(), e.getValue().size());
    return out;
  }

  public synchronized List<String> reactionsOf (long messageId) {
    List<String> out = new ArrayList<>();
    for (Map.Entry<String, LinkedHashSet<Long>> e : localReactions.entrySet()) if (e.getValue().contains(messageId)) out.add(e.getKey());
    return out;
  }

  public synchronized List<String> tagsOf (long messageId) {
    List<String> out = new ArrayList<>();
    for (Map.Entry<String, LinkedHashSet<Long>> e : localTags.entrySet()) {
      if (e.getValue().contains(messageId)) out.add(e.getKey());
    }
    return out;
  }

  // Message id upkeep

  /** old (sending) id → real id, for what a banner announced before Telegram gave the message its real id */
  private final LinkedHashMap<Long, Long> recentRemaps = new LinkedHashMap<Long, Long>() {
    @Override
    protected boolean removeEldestEntry (Map.Entry<Long, Long> eldest) {
      return size() > 200;
    }
  };

  /** The real ids of these (a banner may hold the ids a message had while it was being sent), without repeats */
  public synchronized long[] resolve (long[] ids) {
    LinkedHashSet<Long> out = new LinkedHashSet<>();
    for (long id : ids) {
      Long real = recentRemaps.get(id);
      out.add(real != null ? real : id);
    }
    long[] arr = new long[out.size()];
    int i = 0;
    for (long id : out) arr[i++] = id;
    return arr;
  }

  synchronized void remap (long oldId, long newId) {
    if (oldId != 0 && oldId != newId) recentRemaps.put(oldId, newId);
    boolean changed = false;
    for (Folder f : folders) {
      if (f.messageIds.remove(oldId)) {
        f.messageIds.add(newId);
        changed = true;
      }
      if (f.sharedIds.remove(oldId)) f.sharedIds.add(newId);
    }
    for (LinkedHashSet<Long> set : localTags.values()) {
      if (set.remove(oldId)) {
        set.add(newId);
        changed = true;
      }
    }
    for (LinkedHashSet<Long> set : localReactions.values()) {
      if (set.remove(oldId)) {
        set.add(newId);
        changed = true;
      }
    }
    if (changed) save();
  }

  /** messages Telegram no longer has (found missing when a list loads) */
  public void forgetGone (long[] messageIds) {
    forget(messageIds);
  }

  /** a shared folder: copied into its channel, then taken out of the folder — the copies stay in the channel */
  public synchronized int sharedNotInFolder (long folderId) {
    Folder f = folder(folderId);
    if (f == null) return 0;
    int n = 0;
    for (long id : f.sharedIds) if (!f.messageIds.contains(id)) n++;
    return n;
  }

  synchronized void forget (long[] messageIds) {
    boolean changed = false;
    for (long id : messageIds) {
      for (Folder f : folders) changed |= f.messageIds.remove(id);
      for (LinkedHashSet<Long> set : localTags.values()) changed |= set.remove(id);
      for (LinkedHashSet<Long> set : localReactions.values()) changed |= set.remove(id);
    }
    if (changed) save();
  }

  // The data part: what the cloud file (Tgx101SavedCloud) carries — the folders, tags given by name and the home tags

  private boolean applyingCloud;

  synchronized JSONObject dataJson () throws org.json.JSONException {
    JSONObject o = new JSONObject();
    o.put("next", nextFolderId);
    JSONArray fs = new JSONArray();
    for (Folder f : folders) {
      JSONObject j = new JSONObject();
      j.put("id", f.id);
      j.put("name", f.name);
      j.put("color", f.colorIndex);
      j.put("home", f.onHome);
      if (f.tileSize != TILE_AUTO) j.put("size", f.tileSize);
      JSONArray ids = new JSONArray();
      for (long id : f.messageIds) ids.put(id);
      j.put("ids", ids);
      if (f.shareChatId != 0) {
        JSONObject sh = new JSONObject();
        sh.put("chat", f.shareChatId);
        if (f.shareLink != null) sh.put("link", f.shareLink);
        sh.put("channel", f.shareChannel);
        sh.put("auto", f.shareAuto);
        sh.put("copies", f.shareCopies);
        sh.put("approval", f.shareApproval);
        JSONArray done = new JSONArray();
        for (long id : f.sharedIds) done.put(id);
        sh.put("done", done);
        j.put("share", sh);
      }
      fs.put(j);
    }
    o.put("folders", fs);
    JSONObject tags = new JSONObject();
    for (Map.Entry<String, LinkedHashSet<Long>> e : localTags.entrySet()) {
      JSONArray ids = new JSONArray();
      for (long id : e.getValue()) ids.put(id);
      tags.put(e.getKey(), ids);
    }
    o.put("tags", tags);
    JSONArray home = new JSONArray();
    for (String t : homeTags) home.put(t);
    o.put("homeTags", home);
    JSONObject rules = new JSONObject();
    for (Map.Entry<Long, ChatRule> e : chatRules.entrySet()) {
      JSONObject r = new JSONObject();
      r.put("folder", e.getValue().folderId);
      if (e.getValue().tag != null) r.put("tag", e.getValue().tag);
      if (e.getValue().reaction != null) r.put("reaction", e.getValue().reaction);
      rules.put(String.valueOf(e.getKey()), r);
    }
    o.put("chatRules", rules);
    return o;
  }

  /** What the cloud and this phone have together (Tgx101SavedCloud.merge) takes the place of the data part here */
  synchronized void applyData (JSONObject o) throws org.json.JSONException {
    JSONObject rules = o.optJSONObject("chatRules");
    if (rules != null) { // an older copy without them leaves this phone's as they are
      chatRules.clear();
      java.util.Iterator<String> keys = rules.keys();
      while (keys.hasNext()) {
        String key = keys.next();
        JSONObject r = rules.getJSONObject(key);
        ChatRule rule = new ChatRule();
        rule.folderId = r.optLong("folder");
        rule.tag = r.has("tag") ? r.getString("tag") : null;
        rule.reaction = r.has("reaction") ? r.getString("reaction") : null;
        if (!rule.isEmpty()) chatRules.put(Long.parseLong(key), rule);
      }
    }
    List<Folder> was = new ArrayList<>(folders);
    folders.clear();
    JSONArray fs = o.optJSONArray("folders");
    if (fs != null) {
      for (int i = 0; i < fs.length(); i++) {
        JSONObject j = fs.getJSONObject(i);
        long id = j.getLong("id");
        Folder f = null;
        for (Folder old : was) if (old.id == id) f = old; // the same object: screens holding it see the change
        if (f == null) f = new Folder(id, j.optString("name"), j.optInt("color"));
        readFolder(f, j);
        folders.add(f);
        nextFolderId = Math.max(nextFolderId, id + 1);
      }
    }
    nextFolderId = Math.max(nextFolderId, o.optLong("next", 1));
    localTags.clear();
    JSONObject tags = o.optJSONObject("tags");
    if (tags != null) {
      java.util.Iterator<String> keys = tags.keys();
      while (keys.hasNext()) {
        String k = keys.next();
        JSONArray ids = tags.optJSONArray(k);
        LinkedHashSet<Long> set = new LinkedHashSet<>();
        if (ids != null) for (int i = 0; i < ids.length(); i++) set.add(ids.getLong(i));
        localTags.put(k, set);
      }
    }
    homeTags.clear();
    JSONArray home = o.optJSONArray("homeTags");
    if (home != null) for (int i = 0; i < home.length(); i++) homeTags.add(home.getString(i));
    if (folder(lastFolderId) == null) lastFolderId = 0;
    if (folder(playerFolderId) == null) playerFolderId = 0;
    applyingCloud = true;
    try {
      save();
    } finally {
      applyingCloud = false;
    }
  }

  private static void readFolder (Folder f, JSONObject j) throws org.json.JSONException {
    f.name = j.optString("name", f.name);
    f.colorIndex = j.optInt("color", f.colorIndex);
    f.onHome = j.optBoolean("home", true);
    f.tileSize = Math.max(TILE_AUTO, Math.min(TILE_BIG, j.optInt("size", TILE_AUTO)));
    f.messageIds.clear();
    JSONArray ids = j.optJSONArray("ids");
    if (ids != null) for (int k = 0; k < ids.length(); k++) f.messageIds.add(ids.getLong(k));
    JSONObject sh = j.optJSONObject("share");
    f.sharedIds.clear();
    if (sh != null) {
      f.shareChatId = sh.optLong("chat");
      f.shareLink = sh.optString("link", null);
      f.shareChannel = sh.optBoolean("channel", true);
      f.shareAuto = sh.optBoolean("auto", true);
      f.shareCopies = sh.optBoolean("copies", true);
      f.shareApproval = sh.optBoolean("approval", false);
      JSONArray done = sh.optJSONArray("done");
      if (done != null) for (int k = 0; k < done.length(); k++) f.sharedIds.add(done.getLong(k));
    } else {
      f.shareChatId = 0;
      f.shareLink = null;
    }
  }

  // Persistence

  public synchronized void save () {
    try {
      JSONObject o = dataJson();
      o.put("v", 1);
      JSONObject reactions = new JSONObject();
      for (Map.Entry<String, LinkedHashSet<Long>> e : localReactions.entrySet()) {
        JSONArray ids = new JSONArray();
        for (long id : e.getValue()) ids.put(id);
        reactions.put(e.getKey(), ids);
      }
      o.put("reactions", reactions);
      o.put("lastFolder", lastFolderId);
      o.put("playerFolder", playerFolderId);
      if (lastTag != null) o.put("lastTag", lastTag);
      o.put("sheet", sheetMode);
      o.put("open", openMode);
      o.put("inbox", inboxTile);
      o.put("pinned", showPinned);
      o.put("hashtag", hashtagOwn);
      o.put("panelLabels", panelLabels);
      o.put("labelsOff17", true);
      o.put("backSwipe", backSwipe);
      o.put("folderView", folderView);
      o.put("mosaicOffered", true);
      o.put("palette", FOLDER_COLORS.length);
      o.put("storageOn", storageOn);
      o.put("switchButton", switchButton);
      for (int i = 0; i < 2; i++) {
        o.put("switchLeft" + i, switchLeft[i]);
        o.put("switchY" + i, (double) switchY[i]);
        if (i == 0) o.put("switchBottomDp", (double) switchBottomDp);
      }
      Settings.instance().pmc().putString(key(), o.toString());
      shareLook();
      if (!applyingCloud) Tgx101SavedCloud.changed(this);
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("saved store: save failed " + t.getClass().getSimpleName());
    }
  }

  // TGx101 (4PDA ausypher 2026-10-19 «возвращаю старый дизайн избранного — на втором аккаунте он не применился»): how the
  // storage looks and behaves is one for all accounts; the folders, tags and what is in them stay each account's own
  private static final String LOOK_KEY = "tgx101_saved_look";

  private JSONObject look () throws org.json.JSONException {
    JSONObject o = new JSONObject();
    o.put("sheet", sheetMode);
    o.put("open", openMode);
    o.put("inbox", inboxTile);
    o.put("pinned", showPinned);
    o.put("hashtag", hashtagOwn);
    o.put("panelLabels", panelLabels);
    o.put("backSwipe", backSwipe);
    o.put("folderView", folderView);
    o.put("storageOn", storageOn);
    o.put("switchButton", switchButton);
    return o;
  }

  private void applyLook (JSONObject o) {
    sheetMode = o.optInt("sheet", sheetMode);
    openMode = o.optInt("open", openMode);
    inboxTile = o.optBoolean("inbox", inboxTile);
    showPinned = o.optBoolean("pinned", showPinned);
    hashtagOwn = o.optBoolean("hashtag", hashtagOwn);
    panelLabels = o.optBoolean("panelLabels", panelLabels);
    backSwipe = o.optInt("backSwipe", backSwipe);
    folderView = o.optInt("folderView", folderView);
    storageOn = o.optBoolean("storageOn", storageOn);
    switchButton = o.optBoolean("switchButton", switchButton);
  }

  private void shareLook () throws org.json.JSONException {
    String now = look().toString();
    if (now.equals(Settings.instance().pmc().getString(LOOK_KEY, null))) return;
    Settings.instance().pmc().putString(LOOK_KEY, now);
    JSONObject o = new JSONObject(now);
    synchronized (Tgx101SavedStore.class) {
      for (Tgx101SavedStore other : instances.values()) {
        if (other != this) {
          synchronized (other) { other.applyLook(o); }
        }
      }
    }
  }

  private void load () {
    String raw = Settings.instance().pmc().getString(key(), null);
    if (raw != null && !raw.isEmpty()) loadOwn(raw);
    try {
      String shared = Settings.instance().pmc().getString(LOOK_KEY, null);
      if (shared != null) applyLook(new JSONObject(shared)); // the look last chosen on any account
    } catch (Throwable ignored) { }
  }

  private void loadOwn (String raw) {
    try {
      JSONObject o = new JSONObject(raw);
      nextFolderId = o.optLong("next", 1);
      JSONArray fs = o.optJSONArray("folders");
      if (fs != null) {
        for (int i = 0; i < fs.length(); i++) {
          JSONObject j = fs.getJSONObject(i);
          Folder f = new Folder(j.getLong("id"), j.optString("name"), j.optInt("color"));
          readFolder(f, j);
          folders.add(f);
          nextFolderId = Math.max(nextFolderId, f.id + 1);
        }
      }
      JSONObject tags = o.optJSONObject("tags");
      if (tags != null) {
        java.util.Iterator<String> keys = tags.keys();
        while (keys.hasNext()) {
          String k = keys.next();
          JSONArray ids = tags.getJSONArray(k);
          LinkedHashSet<Long> set = new LinkedHashSet<>();
          for (int i = 0; i < ids.length(); i++) set.add(ids.getLong(i));
          localTags.put(k, set);
        }
      }
      JSONObject reactions = o.optJSONObject("reactions");
      if (reactions != null) {
        java.util.Iterator<String> keys = reactions.keys();
        while (keys.hasNext()) {
          String k = keys.next();
          JSONArray ids = reactions.getJSONArray(k);
          // «❤️» kept by the first test build is Telegram's «❤»
          String key = k.replace("\uFE0F", "");
          LinkedHashSet<Long> set = localReactions.get(key);
          if (set == null) {
            set = new LinkedHashSet<>();
            localReactions.put(key, set);
          }
          for (int i = 0; i < ids.length(); i++) set.add(ids.getLong(i));
        }
      }
      lastFolderId = o.optLong("lastFolder", 0);
      playerFolderId = o.optLong("playerFolder", 0);
      lastTag = o.optString("lastTag", null);
      JSONArray home = o.optJSONArray("homeTags");
      if (home != null) for (int i = 0; i < home.length(); i++) homeTags.add(home.getString(i));
      sheetMode = o.optInt("sheet", SHEET_NEVER);
      openMode = o.optInt("open", OPEN_HOME);
      inboxTile = o.optBoolean("inbox", true);
      showPinned = o.optBoolean("pinned", true);
      hashtagOwn = o.optBoolean("hashtag", true);
      panelLabels = o.optBoolean("panelLabels", false);
      if (!o.optBoolean("labelsOff17", false)) panelLabels = false; // once, for everyone: icons only
      backSwipe = Math.max(BACK_BOTH, Math.min(BACK_LEFT, o.optInt("backSwipe", BACK_LEFT)));
      int view = o.optInt("folderView", VIEW_MOSAIC);
      folderView = view == VIEW_TILES ? VIEW_TILES : view == VIEW_CAPSULES ? VIEW_CAPSULES : VIEW_MOSAIC;
      if (!o.optBoolean("mosaicOffered", false)) folderView = VIEW_MOSAIC; // (user 2026-10-17 chose «Ж») once, for everyone
      if (!o.has("palette")) {
        // saved before the palette grew: the colour each folder had (its number modulo the old 7) stays its colour
        for (Folder f : folders) f.colorIndex = Math.abs(f.colorIndex) % OLD_PALETTE;
      }
      storageOn = o.optBoolean("storageOn", true);
      switchButton = o.optBoolean("switchButton", true);
      for (int i = 0; i < 2; i++) {
        switchLeft[i] = o.optBoolean("switchLeft" + i, false);
        switchY[i] = (float) o.optDouble("switchY" + i, -1d);
        if (i == 0) switchBottomDp = (float) o.optDouble("switchBottomDp", -1d);
      }
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("saved store: load failed " + t.getClass().getSimpleName());
    }
  }

  /** All message ids filed in a folder or tagged by name here (for «Inbox» = saved but not filed) */
  public synchronized Set<Long> filedIds () {
    Set<Long> out = new java.util.HashSet<>();
    for (Folder f : folders) out.addAll(f.messageIds);
    return out;
  }
}
