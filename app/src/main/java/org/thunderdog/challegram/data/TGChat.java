/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 27/04/2015 at 18:40
 */
package org.thunderdog.challegram.data;

import android.os.SystemClock;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.dialogs.ChatView;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.ReactionLoadListener;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.telegram.TdlibChatList;
import org.thunderdog.challegram.telegram.TdlibCounter;
import org.thunderdog.challegram.telegram.TdlibStatusManager;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.PorterDuffColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Icons;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.EmojiStatusHelper;
import org.thunderdog.challegram.util.ReactionsCounterDrawable;
import org.thunderdog.challegram.util.ReactionsListAnimator;
import org.thunderdog.challegram.util.text.Counter;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSetOverride;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.util.text.TextEntityCustom;
import org.thunderdog.challegram.util.text.TextMedia;
import org.thunderdog.challegram.util.text.TextStyleProvider;
import org.thunderdog.challegram.v.MessagesRecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BounceAnimator;
import me.vkryl.android.util.MultipleViewProvider;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.lambda.Destroyable;
import me.vkryl.core.reference.ReferenceList;
import tgx.td.ChatId;
import tgx.td.ChatPosition;
import tgx.td.Td;
import tgx.td.TdExt;

public class TGChat implements TdlibStatusManager.HelperTarget, ContentPreview.RefreshCallback, Counter.Callback, ReactionLoadListener, Destroyable, TdlibUi.MessageProvider {
  private static final int FLAG_HAS_PREFIX = 1;
  private static final int FLAG_TEXT_DRAFT = 1 << 4;
  private static final int FLAG_SHOW_VERIFY = 1 << 5;
  private static final int FLAG_SELF_CHAT = 1 << 7;
  private static final int FLAG_ATTACHED = 1 << 8;
  private static final int FLAG_CONTENT_HIDDEN = 1 << 9;
  private static final int FLAG_CONTENT_STRING = 1 << 10;
  private static final int FLAG_ONLINE = 1 << 12;
  private static final int FLAG_ARCHIVE = 1 << 14;
  private static final int FLAG_SHOW_SCAM = 1 << 15;
  private static final int FLAG_SHOW_FAKE = 1 << 16;
  private static final int FLAG_MESSAGE = 1 << 17;
  private static final int FLAG_CHANGES_POSTED = 1 << 18;

  private static final int ARCHIVE_PREVIEW_LIMIT = 9;

  private int flags, listMode;

  private static final int CHANGE_COUNTER = 1;
  private static final int CHANGE_TIME = 1 << 1;
  private static final int CHANGE_TEXT = 1 << 2;
  private static final int CHANGE_TITLE = 1 << 3;
  private int pendingChanges;
  private long lastChangesLayoutAt;
  private static final ArrayList<TGChat> chatsWithChanges = new ArrayList<>();
  private static boolean isChangesFramePosted;
  private static final Choreographer.FrameCallback changesFrame =
    frameTimeNanos -> layoutPostedChanges();
  // Test hooks: how long changes waited for their layout, for the tools of floods
  private long changesPendingSince;
  private static long changesLagMax, changesLagSum, changesLagCount;

  private final ViewController<?> context;
  private final Tdlib tdlib;
  @Nullable
  private final TdApi.Chat chat;
  private final TdApi.ChatList chatList;
  @Nullable
  private final TdlibChatList archive;
  private long dataId;
  private int dataType;

  private int currentWidth;

  private AvatarPlaceholder.Metadata avatarPlaceholder;

  private String title;
  private Text trimmedTitle;

  private @Nullable EmojiStatusHelper.EmojiStatusDrawable emojiStatusDrawable;

  private String time;
  private int timeDate = Integer.MIN_VALUE;
  private int timeWidth;

  private Text prefix;

  private String text;
  private TextEntity[] entities;
  private Text trimmedText;

  private ContentPreview currentPreview;
  private IntList textIconIds;
  private @PorterDuffColorId int textIconColorId;

  private int textLeft;
  private int timeLeft;
  private int muteLeft, verifyLeft;
  private int emojiStatusLeft;
  private int checkRight;
  private int reactionsRight;

  private Text chatMark;

  private final MultipleViewProvider currentViews = new MultipleViewProvider();

  private final BounceAnimator scheduleAnimator;
  private final Counter counter, mentionCounter, reactionsCounter, viewCounter;

  private final ReactionsCounterDrawable reactionsCounterDrawable;
  private final HashMap<String, TGReactions.MessageReactionEntry> reactionsMapEntry = new HashMap<>();
  private final ReactionsListAnimator reactionsAnimator;
  private final ArrayList<TGReactions.MessageReactionEntry> reactionsListEntry = new ArrayList<>();
  private Set<String> awaitingReactions;

  public TGChat (ViewController<?> context, TdApi.ChatList chatList, TdApi.Chat chat, boolean makeMeasures) {
    this.context = context;
    this.statusHelper = new TdlibStatusManager.Helper(context.context(), context.tdlib(), this, context);
    this.tdlib = context.tdlib();
    this.chatList = chatList;
    this.chat = Td.copyOf(chat);
    this.archive = null;
    this.listMode = Settings.instance().getChatListMode();
    this.dataType = chat.type.getConstructor();
    switch (dataType) {
      case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
        this.dataId = ((TdApi.ChatTypeBasicGroup) chat.type).basicGroupId;
        break;
      }
      case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
        this.dataId = ((TdApi.ChatTypeSupergroup) chat.type).supergroupId;
        break;
      }
      case TdApi.ChatTypeSecret.CONSTRUCTOR: {
        this.dataId = TD.getUserId(chat.type);
        break;
      }
      case TdApi.ChatTypePrivate.CONSTRUCTOR: {
        this.dataId = ((TdApi.ChatTypePrivate) chat.type).userId;
        if (dataId != 0 && tdlib.isSelfUserId(dataId)) {
          flags |= FLAG_SELF_CHAT;
        }
        break;
      }
    }
    this.scheduleAnimator = new BounceAnimator(currentViews);
    this.reactionsAnimator = new ReactionsListAnimator(
      (a) -> currentViews.invalidate(),
      AnimatorUtils.DECELERATE_INTERPOLATOR,
      MessagesRecyclerView.ITEM_ANIMATOR_DURATION + 50L);
    this.reactionsCounterDrawable = new ReactionsCounterDrawable(reactionsAnimator);
    this.counter = new Counter.Builder().backgroundPadding(6.5f).callback(this).build(); // TGx101 (user 2026-11-26 «смотри цифры, в эталоне правильнее»): roomier pill
    this.mentionCounter = new Counter.Builder()
      .drawable(R.drawable.baseline_at_16, 16f, 0f, Gravity.CENTER)
      .callback(this)
      .build();
    this.reactionsCounter = new Counter.Builder()
      .drawable(R.drawable.baseline_favorite_14, 16f, 0f, Gravity.CENTER)
      .callback(this)
      .build();
    this.viewCounter = new Counter.Builder()
      .textSize(11f)
      .callback(this)
      .noBackground()
      .allBold(false)
      .textColor(ColorId.ticksRead)
      .drawable(R.drawable.baseline_visibility_14, 14f, 3f, Gravity.RIGHT)
      .build();
    setCounter(false);
    setReactions(false);
    setViews();
    this.tdlib.singleUnreadReactionsManager().checkChat(chat);
    this.scheduleAnimator.setValue(hasScheduledMessages(), false);
    checkOnline();
    if (makeMeasures) {
      buildLayout(Screen.currentWidth());
    }
  }

  public TGChat (ViewController<?> context, TdlibChatList list, boolean makeMeasures) {
    this.context = context;
    this.statusHelper = null;
    this.tdlib = context.tdlib();
    this.chat = null;
    this.chatList = null;
    this.archive = list;
    this.listMode = Settings.instance().getChatListMode();
    this.scheduleAnimator = new BounceAnimator(currentViews);
    this.reactionsAnimator = new ReactionsListAnimator(
      (a) -> currentViews.invalidate(),
      AnimatorUtils.DECELERATE_INTERPOLATOR,
      MessagesRecyclerView.ITEM_ANIMATOR_DURATION + 50L);
    this.reactionsCounterDrawable = new ReactionsCounterDrawable(reactionsAnimator);
    this.counter = new Counter.Builder().backgroundPadding(6.5f).callback(this).build(); // TGx101 (user 2026-11-26 «смотри цифры, в эталоне правильнее»): roomier pill
    this.mentionCounter = new Counter.Builder()
      .drawable(R.drawable.baseline_at_16, 16f, 0f, Gravity.CENTER)
      .callback(this)
      .build();
    this.reactionsCounter = new Counter.Builder()
      .drawable(R.drawable.baseline_favorite_14, 16f, 0f, Gravity.CENTER)
      .callback(this)
      .build();
    this.viewCounter = null;
    this.flags |= FLAG_ARCHIVE;
    setCounter(false);
    this.scheduleAnimator.setValue(hasScheduledMessages(), false);
    if (makeMeasures) {
      buildLayout(Screen.currentWidth());
    }
  }

  private int lastCounterAddWidth;

  private void layoutContent () {
    if (listMode == Settings.CHAT_MODE_2LINE) {
      layoutText();
    } else {
      setPrefix();
    }
  }

  public void onAttachToView () {
    if (emojiStatusDrawable != null) {
      emojiStatusDrawable.onAppear();
    }
  }

  @Override
  public void onCounterAppearanceChanged (Counter counter, boolean sizeChanged) {
    if (sizeChanged) {
      if (counter == viewCounter) {
        layoutTitle(false);
      } else {
        int newWidth = getCounterAddWidth();
        if (lastCounterAddWidth != newWidth) {
          layoutContent();
        }
      }
    }
    currentViews.invalidate();
  }

  @Override
  public boolean needAnimateChanges (Counter counter) {
    return needAnimateChanges();
  }

  public void onArchiveCounterChanged () {
    setCounter(true);
    scheduleAnimator.setValue(hasScheduledMessages(), true);
  }

  public void onArchiveMessageChanged () {
    setTime();
  }

  public void onArchiveChanged () {
    setCounter(true);
    setTime();
    setText();
  }

  public int getListMode () {
    return listMode;
  }

  private float listTextScale = Settings.instance().getChatListTextScale();

  private int tgx101Look = -1;

  public void checkChatListMode () {
    int newMode = Settings.instance().getChatListMode();
    float newScale = Settings.instance().getChatListTextScale(); // TGx101: MagiX text size
    int look = (Settings.instance().tgx101ChatListFlat() ? 1 : 0) | (Settings.instance().tgx101ChatFolderTags() ? 2 : 0);
    if (listMode != newMode || listTextScale != newScale || tgx101Look != look) {
      listMode = newMode;
      listTextScale = newScale;
      tgx101Look = look;
      currentWidth = 0;
      if (avatarPlaceholder != null) {
        setAvatar();
      }
      currentViews.requestLayout();
      currentViews.invalidate();
    }
  }

  public boolean needRefreshInteractionInfo () {
    return chat != null && chat.lastMessage != null && isChannel() && showViews();
  }

  public boolean checkOnline () {
    boolean isOnline = !isArchive() && ChatId.isUserChat(chat.id) && tdlib.status().isOnline(TD.getUserId(chat));
    int newFlags = BitwiseUtils.setFlag(this.flags, FLAG_ONLINE, isOnline);
    if (this.flags != newFlags) {
      this.flags = newFlags;
      return true;
    }
    return false;
  }

  public void makeMeasures () {
    buildLayout(Screen.currentWidth());
  }

  private void buildLayout (int width) {
    if (width > 0) {
      currentWidth = width;
      setCounter(true);
      setTime();
      setTitle();
      setText();
      setAvatar();
    }
  }

  public boolean isOnline () {
    return (flags & FLAG_ONLINE) != 0;
  }

  public boolean checkLayout (int width) {
    if (currentWidth == 0) {
      boolean changed = width > 0;
      buildLayout(width);
      return changed;
    } else {
      if (currentWidth != width && width > 0) {
        currentWidth = width;
        layoutTime();
        layoutTitle(false);
        layoutContent();
        return true;
      }
    }
    return false;
  }

  public boolean isArchive () {
    return (flags & FLAG_ARCHIVE) != 0;
  }

  public TdApi.Chat getChat () {
    return tdlib.chat(getChatId());
  }

  public long getChatUserId () {
    return TD.getUserId(this.chat);
  }

  public long getChatId () {
    if (tgx101StoriesRow) return TGX101_STORIES_ID;
    if (tgx101Storage) return TGX101_STORAGE_ID;
    return chat != null ? chat.id : 0;
  }

  // TGx101 (user 2026-10-21 «Хранилище в отдельный чат, чтобы закрепить; Избранное оставить как есть»): the storage's own
  // row, on top of every list Saved Messages is in. It is drawn from the Saved chat (avatar slot, time, look), with its
  // own title, the cabinet icon and a summary of what's kept; its id is not a chat's
  public static final long TGX101_STORAGE_ID = Long.MIN_VALUE + 101;
  private boolean tgx101Storage;
  private String tgx101StorageText = "";
  private int tgx101StorageDate;

  // TGx101 (approved mockup «Где жить историям» В, 2026-11-01): the stories' row in «All chats», right under the hidden
  // archive — folded and pulled out with it, a tap drops the stories panel. Drawn from the Saved chat like the storage's
  // row (nothing of that chat shows), with its own title, icon and the first names
  public static final long TGX101_STORIES_ID = Long.MIN_VALUE + 102;
  private boolean tgx101StoriesRow;

  public static TGChat tgx101NewStoriesRow (ViewController<?> context, TdApi.ChatList list, TdApi.Chat saved, String text) {
    TGChat c = new TGChat(context, list, saved, false);
    c.tgx101Storage = true; // behaves as the storage's row: no counters, draft, pin, preview
    c.tgx101StoriesRow = true;
    c.tgx101StorageText = text;
    c.setAvatar();
    c.makeMeasures();
    return c;
  }

  public boolean tgx101IsStoriesRow () {
    return tgx101StoriesRow;
  }

  private boolean tgx101StoragePinned = true;

  public int tgx101StorageDate () {
    return tgx101StorageDate;
  }

  /** the storage's row: pinned on top, or among the chats by its date */
  public boolean tgx101StoragePinned () {
    return tgx101StoriesRow || tgx101StoragePinned;
  }

  public void tgx101SetStoragePinned (boolean pinned) {
    tgx101StoragePinned = pinned;
  }

  public static TGChat tgx101NewStorage (ViewController<?> context, TdApi.ChatList list, TdApi.Chat saved, String text, int date) {
    TGChat c = new TGChat(context, list, saved, false);
    c.tgx101Storage = true;
    c.tgx101StorageText = text;
    c.tgx101StorageDate = date;
    c.setAvatar();
    c.makeMeasures();
    return c;
  }

  /** (trace 2026-10-21: from the tap to the chat's first frame 46–67 ms, of which 25–45 the screen waited for its messages
   *  from the database) asked for as the finger goes down — 60–100 ms before it lifts — they're in memory by then */
  private long tgx101PrewarmedAt;

  public void tgx101Prewarm () {
    if (chat == null || tgx101Storage || isArchive()) return;
    long now = android.os.SystemClock.uptimeMillis();
    if (now - tgx101PrewarmedAt < 15000) return;
    tgx101PrewarmedAt = now;
    org.drinkless.tdlib.Client.ResultHandler ignore = result -> { };
    tdlib.client().send(new TdApi.GetChatHistory(chat.id, 0, 0, 30, true), ignore); // the latest
    if (chat.lastReadInboxMessageId != 0 && chat.unreadCount > 0) {
      tdlib.client().send(new TdApi.GetChatHistory(chat.id, chat.lastReadInboxMessageId, -15, 30, true), ignore); // around the first unread
    }
  }

  public boolean tgx101IsStorage () {
    return tgx101Storage && !tgx101StoriesRow;
  }

  /** @return changed */
  public boolean tgx101SetStorageInfo (String text, int date) {
    if (text.equals(tgx101StorageText) && date == tgx101StorageDate) return false;
    tgx101StorageText = text;
    tgx101StorageDate = date;
    makeMeasures();
    return true;
  }

  public TdApi.ChatList getChatList () {
    return chatList;
  }

  public long getChatOrder () {
    if (tgx101Storage) return tgx101StoragePinned() ? Long.MAX_VALUE - 1 : ((long) tgx101StorageDate << 32); // unpinned: by its date, as chats go
    return isArchive() ? Long.MAX_VALUE : ChatPosition.getOrder(chat, chatList);
  }

  private int getTotalUnreadCount () {
    if (tgx101Storage) return 0;
    if (isArchive()) {
      TdlibCounter counter = tdlib.getCounter(ChatPosition.CHAT_LIST_ARCHIVE);
      int unreadCount = counter.chatCount;
      int markedAsUnreadCount = counter.markedAsUnreadCount;
      unreadCount -= markedAsUnreadCount;
      return unreadCount > 0 ? unreadCount : markedAsUnreadCount > 0 ? Tdlib.CHAT_MARKED_AS_UNREAD : 0;
    } else {
      return chat.unreadCount > 0 ? chat.unreadCount : chat.isMarkedAsUnread ? Tdlib.CHAT_MARKED_AS_UNREAD : 0;
    }
  }

  public long getPrivateId () {
    return dataType == TdApi.ChatTypePrivate.CONSTRUCTOR ? dataId : 0;
  }

  public long getGroupId () {
    return dataType == TdApi.ChatTypeBasicGroup.CONSTRUCTOR ? dataId : 0;
  }

  public long getChannelId () {
    return dataType == TdApi.ChatTypeSupergroup.CONSTRUCTOR ? dataId : 0;
  }

  public int getSecretChatId () {
    return TD.getSecretChatId(chat);
  }

  public boolean updateDraftMessage (long chatId, TdApi.DraftMessage draftMessage) {
    if (getChatId() == chatId) {
      chat.draftMessage = draftMessage;
      setText();
      setTime();
      layoutTitle(false);
      return true;
    }
    return false;
  }

  public boolean updateTopMessage (long chatId, @Nullable TdApi.Message message) {
    if (getChatId() == chatId) {
      TdApi.Message oldMessage = chat.lastMessage;
      chat.lastMessage = message;
      if ((oldMessage == null && message == null) || (oldMessage != null && message != null && oldMessage.id == message.id))
        return false;
      postChanges(CHANGE_COUNTER | CHANGE_TIME | CHANGE_TEXT | CHANGE_TITLE);
      return true;
    }
    return false;
  }

  private void postChanges (int changes) {
    if (Config.ENABLE_TEST_HOOKS && pendingChanges == 0) {
      changesPendingSince = SystemClock.uptimeMillis();
    }
    pendingChanges |= changes;
    if ((flags & FLAG_ATTACHED) == 0) {
      return;
    }
    if ((flags & FLAG_CHANGES_POSTED) == 0) {
      flags |= FLAG_CHANGES_POSTED;
      chatsWithChanges.add(this);
    }
    postChangesFrame();
  }

  private static void postChangesFrame () {
    if (isChangesFramePosted || chatsWithChanges.isEmpty()) {
      return;
    }
    final long now = SystemClock.uptimeMillis();
    long delay = Long.MAX_VALUE;
    for (int i = 0; i < chatsWithChanges.size(); i++) {
      final long layoutAt = chatsWithChanges.get(i).lastChangesLayoutAt;
      delay = Math.min(delay, layoutAt + Config.CHAT_CHANGES_INTERVAL_MS - now);
    }
    isChangesFramePosted = true;
    Choreographer.getInstance().postFrameCallbackDelayed(changesFrame, Math.max(0, delay));
  }

  private static void layoutPostedChanges () {
    isChangesFramePosted = false;
    final long now = SystemClock.uptimeMillis();
    for (int i = chatsWithChanges.size() - 1; i >= 0; i--) {
      final TGChat chat = chatsWithChanges.get(i);
      if ((chat.flags & FLAG_ATTACHED) == 0) {
        chatsWithChanges.remove(i);
        chat.flags &= ~FLAG_CHANGES_POSTED;
      } else if (now >= chat.lastChangesLayoutAt + Config.CHAT_CHANGES_INTERVAL_MS) {
        chatsWithChanges.remove(i);
        chat.flags &= ~FLAG_CHANGES_POSTED;
        if (Config.ENABLE_TEST_HOOKS) {
          final long lag = now - chat.changesPendingSince;
          changesLagMax = Math.max(changesLagMax, lag);
          changesLagSum += lag;
          changesLagCount++;
        }
        chat.applyChanges();
        chat.lastChangesLayoutAt = now;
        chat.currentViews.invalidate();
      }
    }
    postChangesFrame();
  }

  public static String takeChangesLag () {
    // Test hooks: how long changes of chats waited since the last call
    final String lag = "max " + changesLagMax + " ms, mean " +
      (changesLagCount > 0 ? changesLagSum / changesLagCount : 0) + " ms of " + changesLagCount;
    changesLagMax = changesLagSum = changesLagCount = 0;
    return lag;
  }

  private void applyChanges () {
    final int changes = pendingChanges;
    pendingChanges = 0;
    if ((changes & CHANGE_COUNTER) != 0) {
      setCounter(true);
    }
    if ((changes & CHANGE_TIME) != 0) {
      setTime();
    }
    if ((changes & CHANGE_TEXT) != 0) {
      setText();
    }
    if ((changes & CHANGE_TITLE) != 0) {
      layoutTitle(false);
    }
  }

  public boolean updateChatPermissions (long chatId, TdApi.ChatPermissions permissions) {
    if (getChatId() == chatId) {
      chat.permissions = permissions;
    }
    return false;
  }

  public boolean updateChatClientData (long chatId, String clientData) {
    if (getChatId() == chatId) {
      boolean hadPasscode = tdlib.hasPasscode(chat);
      chat.clientData = clientData;
      boolean hasPasscode = tdlib.hasPasscode(chat);
      if (hadPasscode != hasPasscode) {
        setText();
        return true;
      }
    }
    return false;
  }

  public boolean updateChatPosition (long chatId, TdApi.ChatPosition position, final boolean sourceChanged, final boolean pinStateChanged) {
    if (getChatId() == chatId) {
      TdApi.ChatPosition prevPosition = ChatPosition.findPosition(chat, chatList);
      if (Tdlib.updateChatPosition(chat, position) && Td.equalsTo(chatList, position.list)) {
        if (sourceChanged) {
          setTime();
          setCounter(true);
          if (position.source instanceof TdApi.ChatSourcePublicServiceAnnouncement || (prevPosition != null && prevPosition.source instanceof TdApi.ChatSourcePublicServiceAnnouncement)) {
            setText();
          }
          layoutTitle(false);
        }
        return true;
      }
    }
    return false;
  }

  public TdApi.ChatPosition getPosition () {
    return ChatPosition.findPosition(chat, chatList);
  }

  public boolean isPinned () {
    if (tgx101Storage) return false; // on top, but not among the chats Telegram pins
    TdApi.ChatPosition position = getPosition();
    return position != null && position.isPinned;
  }

  public boolean isPinnedOrSpecial () {
    if (tgx101Storage) return tgx101StoragePinned();
    TdApi.ChatPosition position = getPosition();
    return position != null && (position.isPinned || position.source != null);
  }

  public TdApi.ChatSource getSource () {
    TdApi.ChatPosition position = getPosition();
    return position != null ? position.source : null;
  }

  private @Nullable ContentPreview actualPreview () {
    return (pendingChanges & CHANGE_TEXT) == 0 ? currentPreview : null;
  }

  public boolean checkLastMessageId (long messageId) {
    if (chat != null && chat.lastMessage != null && chat.lastMessage.id == messageId) {
      return true;
    }
    ContentPreview preview = actualPreview();
    if (preview != null) {
      Tdlib.Album album = preview.getAlbum();
      if (album != null) {
        for (TdApi.Message message : album.messages) {
          if (message.id == messageId) {
            return true;
          }
        }
      }
    }
    return false;
  }

  public boolean updateMessageSendSucceeded (TdApi.Message message, long oldMessageId) {
    if (checkLastMessageId(oldMessageId)) {
      return updateTopMessage(message.chatId, message);
    }
    return false;
  }

  public boolean updateMessageInteractionInfo (long chatId, long messageId, @Nullable TdApi.MessageInteractionInfo interactionInfo) {
    if (getChatId() == chatId && checkLastMessageId(messageId)) {
      chat.lastMessage.interactionInfo = interactionInfo;
      setViews();
      boolean r = setReactions(true);
      return showViews() || r;
    }
    return false;
  }

  public boolean updateMessageContent (long chatId, long messageId, TdApi.MessageContent newContent) {
    if (getChatId() == chatId && chat.lastMessage != null) {
      ContentPreview preview = actualPreview();
      if (preview != null) {
        Tdlib.Album album = preview.getAlbum();
        if (album != null) {
          boolean updatedAlbum = false;
          for (TdApi.Message message : album.messages) {
            if (message.id == messageId) {
              message.content = newContent;
              updatedAlbum = true;
              break;
            }
          }
          if (updatedAlbum) {
            setContentPreview(ContentPreview.getAlbumPreview(tdlib, chat.lastMessage, album, true));
            return true;
          }
        }
        if (preview.updateRelatedMessage(chatId, messageId, newContent, this)) {
          return true;
        }
      }
      if (chat.lastMessage.id == messageId) {
        chat.lastMessage.content = newContent;
        setText();
        return true;
      }
    }
    return false;
  }

  public boolean updateMessagesDeleted (long chatId, long[] messageIds) {
    if (chat.id == chatId && chat.lastMessage != null) {
      if (ArrayUtils.contains(messageIds, chat.lastMessage.id)) {
        chat.lastMessage = null;
        setText();
        return true;
      }

      ContentPreview preview = actualPreview();
      if (preview != null) {
        Tdlib.Album album = preview.getAlbum();
        if (album != null) {
          boolean albumChanged = false;
          for (int index = album.messages.size() - 1; index >= 0; index--) {
            if (ArrayUtils.contains(messageIds, album.messages.get(index).id)) {
              album.messages.remove(index);
              albumChanged = true;
            }
          }
          if (album.messages.size() <= 1) {
            setText();
            return true;
          }
          if (albumChanged) {
            setContentPreview(ContentPreview.getAlbumPreview(tdlib, chat.lastMessage, album, true));
          }
        }
        if (preview.belongsToRelatedMessage(chatId, messageIds)) {
          setText();
          return true;
        }
      }
      return true;
    }
    return false;
  }

  public boolean updateChatReadOutbox (long chatId, final long lastReadOutboxMessageId) {
    if (chat.id == chatId) {
      chat.lastReadOutboxMessageId = lastReadOutboxMessageId;
      return chat.lastMessage != null && TD.isOut(chat.lastMessage);
    }
    return false;
  }

  public boolean updateChatReadInbox (long chatId, final long lastReadInboxMessageId, final int unreadCount) {
    if (chat.id == chatId) {
      boolean showDraft = showDraft();
      chat.lastReadInboxMessageId = lastReadInboxMessageId;
      chat.unreadCount = unreadCount;
      boolean newShowDraft = showDraft();
      postChanges(CHANGE_COUNTER | (showDraft != newShowDraft ? CHANGE_TEXT : 0));
      return true;
    }
    return false;
  }

  public boolean updateChatUnreadReactionCount (long chatId, int unreadReactionCount) {
    if (chat.id == chatId) {
      boolean hadBadge = chat.unreadReactionCount > 0;
      chat.unreadReactionCount = unreadReactionCount;
      boolean hasBadge = unreadReactionCount > 0;
      if (hasBadge != hadBadge) {
        setCounter(needAnimateChanges());
        return true;
      }
    }
    return false;
  }

  public boolean updateChatUnreadMentionCount (long chatId, int unreadMentionCount) {
    if (chat.id == chatId) {
      boolean hadBadge = chat.unreadMentionCount > 0;
      chat.unreadMentionCount = unreadMentionCount;
      boolean hasBadge = unreadMentionCount > 0;
      if (hasBadge != hadBadge) {
        setCounter(needAnimateChanges());
        return true;
      }
    }
    return false;
  }

  public boolean updateChatHasScheduledMessages (long chatId, boolean hasScheduledMessages) {
    if (chat.id == chatId && chat.hasScheduledMessages != hasScheduledMessages) {
      chat.hasScheduledMessages = hasScheduledMessages;
      scheduleAnimator.setValue(hasScheduledMessages, needAnimateChanges());
      return true;
    }
    return false;
  }

  public boolean updateUser (TdApi.User user) {
    if (chat == null)
      return false;
    switch (chat.type.getConstructor()) {
      case TdApi.ChatTypePrivate.CONSTRUCTOR: {
        if (getPrivateId() == user.id) {
          setTitle();
          setAvatar();
          return true;
        }
        break;
      }
      case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
        if (Td.getSenderUserId(chat.lastMessage) == user.id) {
          setText();
          return true;
        }
        break;
      }
      case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
        if (tdlib.isSupergroupChat(chat) && Td.getSenderId(chat.lastMessage) == user.id) {
          setText();
          return true;
        }
        break;
      }
    }
    return false;
  }

  public boolean updateChatTitle (long chatId, String newTitle) {
    if (getChatId() == chatId) {
      chat.title = newTitle;
      setTitleImpl(tdlib.chatTitle(chat));
      layoutTitle(true);
      if (tdlib.isMultiChat(chat) && !ChatId.isUserChat(chatId) && Td.getSenderId(chat.lastMessage) == chatId) {
        setText();
      }
      return true;
    }
    return false;
  }

  public boolean updateMarkedAsUnread (long chatId, boolean isMarkedAsUnread) {
    if (getChatId() == chatId) {
      chat.isMarkedAsUnread = isMarkedAsUnread;
      setCounter(true);
      return true;
    }
    return false;
  }

  public boolean updateChatPhoto (long chatId, TdApi.ChatPhotoInfo photo) {
    if (getChatId() == chatId) {
      chat.photo = photo;
      setAvatar();
      return true;
    }
    return false;
  }

  public boolean updateChatSettings (long chatId, final TdApi.ChatNotificationSettings settings) {
    if (getChatId() == chatId) {
      chat.notificationSettings = settings;
      layoutTitle(false);
      setCounter(true);
      return true;
    }
    return false;
  }

  private void setAvatar () {
    if (tgx101StoriesRow) {
      avatarPlaceholder = new AvatarPlaceholder.Metadata(tdlib.accentColor(TdlibAccentColor.InternalId.ARCHIVE), R.drawable.tgx101_stories_24);
    } else if (tgx101Storage) {
      avatarPlaceholder = new AvatarPlaceholder.Metadata(tdlib.accentColor(TdlibAccentColor.InternalId.SAVED_MESSAGES), R.drawable.tgx101_storage_tiles_24);
    } else if (isArchive()) {
      avatarPlaceholder = new AvatarPlaceholder.Metadata(tdlib.accentColor(TdlibAccentColor.InternalId.ARCHIVE), R.drawable.baseline_archive_24);
    } else {
      avatarPlaceholder = null;
    }
  }

  public AvatarPlaceholder.Metadata getAvatarPlaceholder () {
    return avatarPlaceholder;
  }

  public boolean isOutgoing () {
    return !tgx101Storage && !isArchive() && !showDraft() && chat.lastMessage != null && chat.lastMessage.isOutgoing;
  }

  public boolean showDraft () {
    // TODO rich message
    // TGx101 (user 2026-12-11, the reference's list: «Черновик: Голосовое сообщение»): a paused voice left in the chat too
    return !tgx101Storage && !isArchive() && chat.unreadCount == 0 && chat.draftMessage != null && (chat.draftMessage.content.getConstructor() == TdApi.DraftMessageContentText.CONSTRUCTOR || chat.draftMessage.content.getConstructor() == TdApi.DraftMessageContentVoiceNote.CONSTRUCTOR);
  }

  public boolean isUnread () {
    if (!isArchive() && chat.lastMessage != null && !tdlib.isChannelChat(chat)) {
      if (isOutgoing()) {
        return chat.lastMessage.id > chat.lastReadOutboxMessageId;
      } else {
        return chat.lastMessage.id > chat.lastReadInboxMessageId;
      }
    }
    return false;
  }

  public boolean isPrivate () {
    return ChatId.isPrivate(getChatId());
  }

  public boolean isSecretChat () {
    return ChatId.isSecret(getChatId());
  }

  public boolean isGroup () {
    return ChatId.isBasicGroup(getChatId());
  }

  public boolean isChannel () {
    return ChatId.isSupergroup(getChatId()) && !tdlib.isSupergroupChat(chat);
  }

  public boolean showViews () {
    return !isSending() && isOutgoing() && isChannel() && chat.lastMessage != null && TD.getViewCount(chat.lastMessage.interactionInfo) > 0;
  }

  public boolean isSupergroup () {
    return ChatId.isSupergroup(getChatId()) && tdlib.isSupergroupChat(chat);
  }

  public boolean showMute () {
    return tdlib.chatNeedsMuteIcon(chat);
  }

  public boolean showVerify () {
    return (flags & FLAG_SHOW_VERIFY) != 0;
  }

  public boolean showScam () {
    return (flags & FLAG_SHOW_SCAM) != 0;
  }

  public boolean showFake () {
    return (flags & FLAG_SHOW_FAKE) != 0;
  }

  public boolean isSelfChat () {
    return (flags & FLAG_SELF_CHAT) != 0;
  }

  public int getCurrentWidth () {
    return currentWidth;
  }

  private void setCounter (boolean allowAnimation) {
    boolean hasReactions = hasUnreadReactions();
    boolean hasMentions = hasUnreadMentions();
    int unreadCount = getUnreadCount();

    reactionsCounter.setCount(hasReactions ? Tdlib.CHAT_MARKED_AS_UNREAD : 0, !notificationsEnabled(), allowAnimation && needAnimateChanges());
    mentionCounter.setCount(hasMentions ? Tdlib.CHAT_MARKED_AS_UNREAD : 0, false, allowAnimation && needAnimateChanges());
    int tgx101Count = hasMentions && unreadCount == 1 ? 0 : unreadCount;
    // … and the number whole, «1634», not «1 634»
    counter.setCount(tgx101Count, !notificationsEnabled(), tgx101Count > 0 ? String.valueOf(tgx101Count) : null, allowAnimation && needAnimateChanges());
  }

  public boolean needAnimateChanges () {
    View view = currentViews.findAnyTarget();
    ViewController<?> c = ViewController.findRoot(view);
    return view != null && (c == null || c.isAttachedToNavigationController());
  }

  public int getUnreadCount () {
    if (isFailed()) {
      return Tdlib.CHAT_FAILED;
    } else if (isArchive()) {
      return getTotalUnreadCount();
    } else if (getSource() != null) {
      return 0;
    } else {
      return chat.unreadCount > 0 ? chat.unreadCount : chat.isMarkedAsUnread ? Tdlib.CHAT_MARKED_AS_UNREAD : 0;
    }
  }

  public boolean hasUnreadReactions () {
    if (isArchive()) {
      return archive != null && archive.hasUnreadReactions();
    } else {
      return chat != null && chat.unreadReactionCount > 0;
    }
  }

  public boolean hasUnreadMentions () {
    if (isArchive()) {
      return archive.hasUnreadMentions();
    } else {
      return chat.unreadMentionCount > 0;
    }
  }

  public boolean hasScheduledMessages () {
    if (isArchive()) {
      return archive.hasScheduledMessages();
    } else {
      return chat.hasScheduledMessages;
    }
  }

  public boolean isFailed () {
    if (isArchive()) {
      return archive.hasFailedMessages();
    } else {
      return TD.isFailed(chat.lastMessage);
    }
  }

  public boolean isSending () {
    return chat != null && (tdlib.messageSending(chat.lastMessage) || tdlib.messageBeingEdited(chat.lastMessage) || tdlib.albumBeingEdited(currentPreview != null ? currentPreview.getAlbum() : null));
  }

  public boolean notificationsEnabled () {
    if (isArchive()) {
      TdlibCounter counter = tdlib.getCounter(ChatPosition.CHAT_LIST_ARCHIVE);
      return counter.chatUnmutedCount > 0;
    } else {
      return tdlib.chatNotificationsEnabled(chat);
    }
  }

  public boolean updateSecretChat (TdApi.SecretChat secretChat) {
    if (isSecretChat() && TD.getSecretChatId(chat) == secretChat.id) {
      if (chat.lastMessage == null && !showDraft()) {
        setText();
        return true;
      }
    }
    return false;
  }

  private int lastAvailWidth = -1;

  // TGx101 «Where I'm an admin» (mockup 4): «owner» or «admin» in a small plate by the name
  private boolean tgx101RoleShown;
  private @androidx.annotation.Nullable String tgx101Role;
  private int tgx101RoleWidth, tgx101RoleLeft;

  public void tgx101ShowRole () {
    tgx101RoleShown = true;
    if (currentWidth > 0) layoutTitle(true);
  }

  public @androidx.annotation.Nullable String tgx101Role () { return tgx101Role; }
  public int tgx101RoleWidth () { return tgx101RoleWidth; }
  public int tgx101RoleLeft () { return tgx101RoleLeft; }

  public void layoutTitle (boolean changed) {
    int avail = currentWidth - ChatView.getLeftPadding(listMode) - timeWidth - ChatView.getTimePaddingRight() - ChatView.getTimePaddingLeft();
    final boolean isSecret = isSecretChat();
    if (showMute()) {
      avail = avail - ChatView.getMuteOffset() - Icons.getChatMuteDrawableWidth();
    }
    boolean showVerify = tdlib.chatVerified(chat);
    this.flags = BitwiseUtils.setFlag(flags, FLAG_SHOW_VERIFY, showVerify);
    if (showVerify) {
      avail = avail - Screen.dp(20f);
    }
    this.flags = BitwiseUtils.setFlag(flags, FLAG_SHOW_SCAM, tdlib.chatScam(chat));
    this.flags = BitwiseUtils.setFlag(flags, FLAG_SHOW_FAKE, tdlib.chatFake(chat));
    boolean showChatMark = showFake() || showScam();
    if (showChatMark) {
      chatMark = new Text.Builder(Lang.getString(showFake() ? R.string.FakeMark : R.string.ScamMark), avail, Paints.robotoStyleProvider(12f), TextColorSets.Regular.NEGATIVE)
        .singleLine()
        .allBold()
        .clipTextArea()
        .build();
      avail -= chatMark.getWidth() + (Screen.dp(4f) * 2);
    }
    if (showViews()) {
      avail -= viewCounter.getScaledWidth(Screen.dp(3f));
    } else if (isSending() || isOutgoing()) {
      avail = avail - ChatView.getTimePaddingLeft() - Screen.dp(20f);
    }
    if (isSecret) {
      avail = avail - Screen.dp(14f);
    }

    if (!tdlib.isSelfChat(chat)) {
      emojiStatusDrawable = EmojiStatusHelper.makeDrawable(null, tdlib, chat != null ? tdlib.chatUser(chat) : null, new TextColorSetOverride(TextColorSets.Regular.NORMAL) {
        @Override
        public long mediaTextComplexColor () {
          return Theme.newComplexColor(true, ColorId.iconActive);
        }
      }, this::invalidateEmojiStatusReceiver, EmojiStatusHelper.TGX101_BADGE_SHARED);
      emojiStatusDrawable.invalidateTextMedia();
      avail -= emojiStatusDrawable.getWidth(Screen.dp(6));
    }
    if (needDrawReactionsPreview()) {
      int reactionsWidth = reactionsCounterDrawable.getTargetWidth();
      avail -= reactionsWidth + (reactionsWidth > 0 ? Screen.dp(3) : 0);
    }
    tgx101LayoutTags(); // (user 2026-11-26 «можем их размещать снизу как у эталона?»): a line of their own under the text
    if (tgx101ShowPin()) avail -= tgx101PinWidth();
    if (tgx101RoleShown && chat != null) {
      int role = org.thunderdog.challegram.telegram.ChatFilter.tgx101Role(tdlib, chat.id);
      tgx101Role = role != 0 ? Lang.getString(role) : null;
      tgx101RoleWidth = role != 0 ? (int) Math.ceil(tgx101TagPaint().measureText(tgx101Role)) + Screen.dp(12f) : 0;
      if (role != 0) avail -= tgx101RoleWidth + Screen.dp(8f);
    }

    if (changed || lastAvailWidth != avail) {
      lastAvailWidth = avail;
      if (StringUtils.isEmpty(title)) {
        trimmedTitle = null;
      } else {
        // TGx101 (user 2026-10-07 22:43 «их что-то обрезает», MagiX text size up): with a bigger text the bold title is drawn
        // wider than it was measured and the clip cut its last letters; it's single-line and ellipsized anyway
        trimmedTitle = new Text.Builder(title, avail, getTitleStyleProvider(listMode), isSecretChat() ? TextColorSets.Regular.SECURE : TextColorSets.Regular.NORMAL)
          .singleLine()
          .allBold()
          .clipTextArea(listTextScale <= 1f)
          .build();
      }
    }
    int titleWidth = getTitleWidth();
    verifyLeft = ChatView.getLeftPadding(listMode) + titleWidth;
    muteLeft = ChatView.getLeftPadding(listMode) + titleWidth + ChatView.getMutePadding();
    emojiStatusLeft = ChatView.getLeftPadding(listMode) + titleWidth + Screen.dp(3);
    if (emojiStatusDrawable != null) {
      muteLeft += emojiStatusDrawable.getWidth(Screen.dp(6));
      verifyLeft += emojiStatusDrawable.getWidth(Screen.dp(6));
    }
    if (showVerify) {
      muteLeft += Screen.dp(20f);
    }
    if (showChatMark) {
      muteLeft += chatMark.getWidth() + Screen.dp(14f);
    }
    if (isSecret) {
      verifyLeft += Screen.dp(14f);
      muteLeft += Screen.dp(14f);
    }
    if (tgx101Role != null) {
      tgx101RoleLeft = muteLeft + Screen.dp(4f);
      muteLeft += tgx101RoleWidth + Screen.dp(8f);
    }
    if (changed && avatarPlaceholder != null) {
      setAvatar();
    }
  }

  public boolean needDrawReactionsPreview () {
    return isPrivate() && !isSelfChat() && !showDraft();
  }

  public @Nullable EmojiStatusHelper.EmojiStatusDrawable getEmojiStatus () {
    return emojiStatusDrawable;
  }

  public void invalidateEmojiStatusReceiver (Text text, @Nullable TextMedia specificMedia) {
    currentViews.performWithViews(view -> {
      if (view instanceof EmojiStatusHelper.EmojiStatusReceiverInvalidateDelegate) {
        ((EmojiStatusHelper.EmojiStatusReceiverInvalidateDelegate) view).invalidateEmojiStatusReceiver(text, specificMedia);
      }
    });
  }

  public void invalidateReactionsReceiver () {
    currentViews.performWithViews(view -> {
      if (view instanceof ChatView) {
        requestReactionFiles(((ChatView) view).getReactionsReceiver());
      }
    });
    currentViews.invalidate();
  }

  public void requestReactionFiles (ComplexReceiver complexReceiver) {
    for (Map.Entry<String, TGReactions.MessageReactionEntry> pair : reactionsMapEntry.entrySet()) {
      TGReactions.MessageReactionEntry entry = pair.getValue();
      entry.requestReactionFiles(complexReceiver);
    }
  }

  private void setTitleImpl (String title) {
    this.title = title;
  }

  public void setTitle () {
    setTitleImpl(tgx101StoriesRow ? Lang.getString(R.string.Tgx101StoriesRowTitle) : tgx101Storage ? Lang.getString(R.string.Tgx101BirdStorage) : isArchive() ? Lang.getString(R.string.ArchiveTitleList) : tdlib.chatTitle(chat));
    layoutTitle(true);
  }

  public Text getTitle () {
    return trimmedTitle;
  }

  public boolean setTime () {
    String time;
    if (tgx101Storage) {
      timeDate = Integer.MIN_VALUE;
      time = tgx101StorageDate != 0 ? Lang.timeOrDateShort(tgx101StorageDate, TimeUnit.SECONDS) : "";
    } else if (isArchive()) {
      timeDate = Integer.MIN_VALUE;
      int maxDate = archive.maxDate();
      time = maxDate != 0 ? Lang.timeOrDateShort(maxDate, TimeUnit.SECONDS) : "";
    } else {
      TdApi.ChatSource source = getSource();
      if (source != null) {
        timeDate = Integer.MIN_VALUE;
        switch (source.getConstructor()) {
          case TdApi.ChatSourceMtprotoProxy.CONSTRUCTOR:
            time = Lang.getString(R.string.ProxySponsor);
            break;
          case TdApi.ChatSourcePublicServiceAnnouncement.CONSTRUCTOR: {
            time = Lang.getPsaType(((TdApi.ChatSourcePublicServiceAnnouncement) source));
            break;
          }
          default: {
            Td.assertChatSource_12b21238();
            throw Td.unsupported(source);
          }
        }
      } else {
        int date = chat.draftMessage != null && showDraft() ? chat.draftMessage.date : chat.lastMessage != null ? chat.lastMessage.date : 0;
        if (date != timeDate || this.time == null) {
          time = date != 0 ? Lang.timeOrDateShort(date, TimeUnit.SECONDS) : "";
          timeDate = date;
        } else {
          time = this.time;
        }
      }
    }
    boolean changed = !time.equals(this.time);
    if (changed) {
      this.time = time;
      this.timeWidth = (int) U.measureText(time, ChatView.getTimePaint());
    }
    layoutTime();
    setReactions(UI.inUiThread());
    setViews();
    return changed;
  }

  private int getViewCount () {
    return chat == null || !TD.isOut(chat.lastMessage) ? 0 : TD.getViewCount(chat.lastMessage.interactionInfo);
  }

  private void setViews () {
    if (viewCounter != null) {
      int count = getViewCount();
      viewCounter.setCount(count, needAnimateChanges());
    }
  }

  public void updateDate () {
    timeDate = Integer.MIN_VALUE;
    if (setTime()) {
      layoutTitle(false);
    }
  }

  public void updateLocale (boolean forceText) {
    timeDate = Integer.MIN_VALUE;
    setTime();
    setCounter(true);
    if (forceText || (flags & FLAG_CONTENT_STRING) != 0 || (flags & FLAG_TEXT_DRAFT) != 0) {
      setText();
    }
    if ((flags & FLAG_SELF_CHAT) != 0) {
      setTitle();
    } else {
      layoutTitle(false);
    }
  }

  private void layoutTime () {
    timeLeft = currentWidth - ChatView.getTimePaddingRight() - timeWidth;
    checkRight = timeLeft - ChatView.getTimePaddingLeft() - (tgx101ShowPin() ? tgx101PinWidth() : 0); // the pin stands by the time
    reactionsRight = checkRight - ChatView.getTimePaddingLeft();
  }

  public String getTime () {
    return time;
  }

  public int getTimeLeft () {
    return timeLeft;
  }

  public int getTitleWidth () {
    return trimmedTitle != null ? trimmedTitle.getWidth() : 0;
  }

  public int getTextWidth () {
    return trimmedText != null ? trimmedText.getWidth() : 0;
  }

  public int getTimeWidth () {
    return timeWidth;
  }

  public Counter getViewCounter () {
    return viewCounter;
  }

  public int getMuteLeft() {
    return muteLeft;
  }

  public int getVerifyLeft () {
    return verifyLeft;
  }

  public int getEmojiStatusLeft () {
    return emojiStatusLeft + (isSecretChat() ? Screen.dp(12) : 0);
  }

  public int getChecksRight () {
    return checkRight;
  }

  public int getReactionsWidth () {
    return reactionsCounterDrawable.getMinimumWidth();
  }

  // TGx101 (user 2026-11-26): folder tags by the title — the folders this chat is in, but not the one being shown
  // («если папка каналы — там этой плашки быть не должно… если папка все, кастомная или личные — будет плашка»)
  private String[] tgx101Tags;
  private int[] tgx101TagWidths, tgx101TagColors;
  public int[] tgx101TagColors () { return tgx101TagColors; }

  /** the row is taller by this to hold the tags under the text */
  public static int tgx101TagsRowHeight () { return Screen.dp(15f); }

  public boolean tgx101HasTags () {
    tgx101LayoutTags();
    return tgx101Tags != null;
  }
  private int tgx101TagsWidth;

  public String[] tgx101Tags () { return tgx101Tags; }
  public int[] tgx101TagWidths () { return tgx101TagWidths; }

  public static android.text.TextPaint tgx101TagPaint () {
    if (tgx101TagPaint == null) {
      tgx101TagPaint = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
      tgx101TagPaint.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    }
    tgx101TagPaint.setTextSize(Screen.dp(10.5f));
    return tgx101TagPaint;
  }
  private static android.text.TextPaint tgx101TagPaint;

  private void tgx101LayoutTags () {
    tgx101Tags = null;
    tgx101TagWidths = null;
    tgx101TagsWidth = 0;
    if (chat == null || chat.chatLists == null || !org.thunderdog.challegram.unsorted.Settings.instance().tgx101ChatFolderTags()) return;
    int current = chatList instanceof TdApi.ChatListFolder ? ((TdApi.ChatListFolder) chatList).chatFolderId : 0;
    // (user 2026-11-26 «если папка каналы — плашки быть не должно, если папка группы — их не будет»): none at all inside a
    // «Groups» / «Channels» folder; the tags themselves are only those folders — what kind of chat it is
    if (current != 0 && tgx101IsTypeFolder(tdlib.chatFolderInfo(current))) return;
    java.util.List<String> names = new java.util.ArrayList<>();
    java.util.List<Integer> colors = new java.util.ArrayList<>();
    for (TdApi.ChatList list : chat.chatLists) {
      if (!(list instanceof TdApi.ChatListFolder)) continue;
      int id = ((TdApi.ChatListFolder) list).chatFolderId;
      if (id == current) continue;
      TdApi.ChatFolderInfo info = tdlib.chatFolderInfo(id);
      if (info == null || (info.colorId < 0 && !tgx101IsTypeFolder(info))) continue; // as the reference: folders with a colour (and the kinds)
      if (info == null || info.name == null || info.name.text == null || StringUtils.isEmpty(info.name.text.text)) continue;
      names.add(info.name.text.text.toUpperCase(java.util.Locale.ROOT));
      // (user 2026-11-26 «плашки группы и каналы нужны разных цветов»)
      String kind = info.icon != null ? info.icon.name : null;
      int[] palette = {0xffe55858, 0xfff0a23f, 0xff9c7cf4, 0xff4caf50, 0xff26b5d6, 0xff3d95e3, 0xffe56cb4};
      colors.add(info.colorId >= 0 && info.colorId < palette.length ? palette[info.colorId]
        : "Channels".equals(kind) ? 0xffff9800 : "Bots".equals(kind) ? 0xff9c7cf4 : 0xff4caf50);
      if (names.size() == 2) break;
    }
    if (names.isEmpty()) return;
    android.text.TextPaint p = tgx101TagPaint();
    tgx101Tags = names.toArray(new String[0]);
    tgx101TagColors = new int[colors.size()];
    for (int i = 0; i < tgx101TagColors.length; i++) tgx101TagColors[i] = colors.get(i);
    tgx101TagWidths = new int[tgx101Tags.length];
    for (int i = 0; i < tgx101Tags.length; i++) {
      tgx101TagWidths[i] = (int) Math.ceil(p.measureText(tgx101Tags[i])) + Screen.dp(12f);
      tgx101TagsWidth += tgx101TagWidths[i] + (i > 0 ? Screen.dp(4f) : 0);
    }
  }

  private static boolean tgx101IsTypeFolder (@androidx.annotation.Nullable TdApi.ChatFolderInfo info) {
    if (info == null || info.icon == null || info.icon.name == null) return false;
    String n = info.icon.name;
    return "Groups".equals(n) || "Channels".equals(n) || "Bots".equals(n);
  }

  /** (user 2026-11-26 «привести к эталону»): a pinned chat shows a small pin just left of its time (the flat chat list) */
  public boolean tgx101ShowPin () {
    return isPinned() && !isArchive() && org.thunderdog.challegram.unsorted.Settings.instance().tgx101ChatListFlat();
  }

  public static int tgx101PinWidth () {
    return Screen.dp(16f);
  }

  private int getCounterAddWidth () {
    return Math.round(
      counter.getScaledWidth(ChatView.getTimePaddingLeft()) +
      mentionCounter.getScaledWidth(ChatView.getTimePaddingLeft()) +
      reactionsCounter.getScaledWidth(ChatView.getTimePaddingLeft())
    );
  }

  public Counter getCounter () {
    return counter;
  }

  public Counter getMentionCounter () {
    return mentionCounter;
  }

  public Counter getReactionsCounter () {
    return reactionsCounter;
  }

  public BounceAnimator getScheduleAnimator () {
    return scheduleAnimator;
  }

  private void layoutText () {
    int avail = currentWidth - ChatView.getLeftPadding(listMode) - ChatView.getRightPadding() - (lastCounterAddWidth = getCounterAddWidth());
    textLeft = ChatView.getLeftPadding(listMode);
    if ((flags & FLAG_HAS_PREFIX) != 0 && prefix != null && listMode == Settings.CHAT_MODE_2LINE) {
      int prefixWidth = prefix.getWidth();
      avail -= prefixWidth;
      textLeft += prefixWidth;
    } else if (tgx101Inline != null) { // «Who:» before the text of a group with topics
      int inlineWidth = tgx101Inline.getWidth();
      avail -= inlineWidth;
      textLeft += inlineWidth;
    }

    this.textIconsPadding = textIconIds != null && textIconIds.size() > 0 ? Screen.dp(2f) + Screen.dp(18f) * textIconIds.size() : 0;

    if (avail > 0 && !StringUtils.isEmpty(text)) {
      trimmedText = new Text.Builder(text, avail, getTextStyleProvider(listMode), TextColorSets.Regular.LIGHT)
        .maxLineCount(isSingleLine() ? 1 : 2)
        .textFlags(Text.FLAG_ELLIPSIZE_NEWLINE)
        .ignoreContinuousNewLines()
        .ignoreNewLines(isSingleLine())
        .lineMarginProvider((lineIndex, y, defaultMaxWidth, lineHeight) -> lineIndex == 0 ? textIconsPadding : 0)
        .viewProvider(currentViews)
        .entities(entities, (text, specificMedia) -> {
          if (this.trimmedText == text) {
            for (View view : currentViews) {
              ComplexReceiver receiver = ((ChatView) view).getTextMediaReceiver();
              if (!text.invalidateMediaContent(receiver, specificMedia)) {
                text.requestMedia(receiver);
              }
            }
          }
        })
        .noClickable()
        .build();
      currentViews.invalidateContent(this);
    } else {
      trimmedText = null;
    }

    layoutChatAction();
  }

  private int textIconsPadding;

  private static TextStyleProvider getTextStyleProvider (int chatListMode) {
    return Paints.robotoStyleProvider((chatListMode == Settings.CHAT_MODE_3LINE ? 15 : 16) * org.thunderdog.challegram.component.dialogs.ChatView.textScale()); // TGx101: MagiX text size
  }

  private static TextStyleProvider getTitleStyleProvider (int chatListMode) {
    return Paints.robotoStyleProvider((chatListMode == Settings.CHAT_MODE_3LINE ? 16 : 17) * org.thunderdog.challegram.component.dialogs.ChatView.textScale()); // TGx101: MagiX text size
  }

  public @Nullable IntList getTextIconIds () {
    return textIconIds;
  }

  public @PorterDuffColorId int getTextIconColorId () {
    return textIconColorId;
  }

  /** TGx101 (as in the official app, user 2026-10-22): a group with topics shows its latest topics on the second line
   *  («⁉️ НЕПОЛАДКИ   # ПОЛЕМИКА») and «Who:» before the text on the third; until the topics are known — «who · topic» */
  private @Nullable Text tgx101Inline;

  public @Nullable Text tgx101GetInlinePrefix () {
    return tgx101Inline;
  }

  private String tgx101WithTopic (String prefix) {
    tgx101InlineText = null;
    if (StringUtils.isEmpty(prefix) || listMode == Settings.CHAT_MODE_2LINE || showDraft() || chat == null || chat.lastMessage == null || !tdlib.isForum(chat.id)) return prefix;
    final TdApi.Message last = chat.lastMessage;
    Runnable refresh = () -> {
      if (chat != null && chat.lastMessage == last) {
        setPrefix();
        currentViews.invalidate();
      }
    };
    String line = org.thunderdog.challegram.ui.Tgx101TopicsController.recentTopicsLine(tdlib, chat, refresh);
    if (line != null) {
      tgx101InlineText = prefix + ": ";
      return line;
    }
    String topic = org.thunderdog.challegram.ui.Tgx101TopicsController.topicName(tdlib, chat.id, last.topicId, refresh);
    return topic != null ? prefix + " · " + topic : prefix;
  }

  private @Nullable String tgx101InlineText;

  private void setPrefix () {
    tgx101Inline = null;
    if ((flags & FLAG_HAS_PREFIX) != 0) {
      final String prefix;
      boolean needSuffix = true;
      if (showDraft()) {
        TdApi.DraftMessage draftMessage = chat.draftMessage;
        Td.assertDraftMessageContent_f690069b();
        needSuffix = draftMessage != null && ((draftMessage.content.getConstructor() == TdApi.DraftMessageContentText.CONSTRUCTOR && !Td.isEmpty(((TdApi.DraftMessageContentText) draftMessage.content).text)) || draftMessage.content.getConstructor() == TdApi.DraftMessageContentVoiceNote.CONSTRUCTOR);
        prefix = Lang.getString(R.string.Draft);
        flags |= FLAG_CONTENT_STRING;
      } else if (isOutgoing()) {
        prefix = Lang.getString(listMode != Settings.CHAT_MODE_2LINE && tdlib.isMultiChat(chat) && Td.getSenderId(chat.lastMessage) == chat.id ? R.string.FromYouAnonymous : R.string.FromYou);
        flags |= FLAG_CONTENT_STRING;
      } else if (chat.lastMessage != null && !Td.isProximityAlertTriggered(chat.lastMessage.content)) {
        prefix = listMode == Settings.CHAT_MODE_2LINE && Td.getMessageAuthorId(chat.lastMessage) == chat.lastMessage.chatId && StringUtils.isEmpty(chat.lastMessage.authorSignature) ?
          Lang.getString(R.string.FromAnonymous) :
          tdlib.senderName(chat.lastMessage, false, listMode == Settings.CHAT_MODE_2LINE);
      } else {
        prefix = null;
      }
      String tgx101Prefix = tgx101WithTopic(prefix);

      if (!StringUtils.isEmpty(tgx101Prefix)) {
        int avail;
        if (listMode != Settings.CHAT_MODE_2LINE) {
          avail = currentWidth - ChatView.getLeftPadding(listMode) - ChatView.getRightPadding() - getCounterAddWidth();
        } else {
          avail = Screen.dp(120f);
        }
        if (avail > 0) {
          Text.Builder b = new Text.Builder(tgx101Prefix, avail, getTextStyleProvider(listMode), BitwiseUtils.hasFlag(flags, FLAG_TEXT_DRAFT) ? TextColorSets.Regular.NEGATIVE : TextColorSets.Regular.NORMAL)
            .singleLine()
            .textFlags(Text.FLAG_ELLIPSIZE_NO_FILL);
          if (needSuffix && listMode == Settings.CHAT_MODE_2LINE) {
            b.suffix(": ");
          }
          this.prefix = b.build();
          if (tgx101InlineText != null) {
            tgx101Inline = new Text.Builder(tgx101InlineText, Math.max(Screen.dp(40f), avail / 2), getTextStyleProvider(listMode), TextColorSets.Regular.NORMAL)
              .singleLine()
              .textFlags(Text.FLAG_ELLIPSIZE_NO_FILL)
              .build();
          }
        } else {
          this.prefix = null;
        }
      } else {
        this.prefix = null;
      }
    } else {
      this.prefix = null;
    }
    layoutText();
  }

  private void setTextValue (@StringRes int resId) {
    setTextValue(Lang.getString(resId), true);
  }

  private void setTextValue (String text, boolean isTranslatable) {
    setTextValue(text, (TextEntity[]) null, isTranslatable);
  }

  private boolean isSingleLine () {
    return listMode == Settings.CHAT_MODE_2LINE || (flags & FLAG_HAS_PREFIX) != 0;
  }

  private void setTextValue (String text, TextEntity[] entities, boolean isTranslatable) {
    this.text = text;
    this.entities = entities != null && entities.length > 0 ? entities : null;;
    this.flags = BitwiseUtils.setFlag(this.flags, FLAG_CONTENT_STRING, isTranslatable);
  }

  private void setTextValue (String text, TdApi.TextEntity[] entities, boolean isTranslatable) {
    setTextValue(text, TextEntity.valueOf(tdlib, text, entities, null), isTranslatable);
  }

  public void setText () {
    pendingChanges &= ~CHANGE_TEXT;
    flags &= ~FLAG_HAS_PREFIX;
    flags &= ~FLAG_TEXT_DRAFT;
    flags &= ~FLAG_CONTENT_HIDDEN;
    flags &= ~FLAG_CONTENT_STRING;
    flags &= ~FLAG_MESSAGE;
    if (textIconIds != null) {
      textIconIds.clear();
    }
    visibleMessage = null;
    currentPreview = null;

    if (tdlib.hasPasscode(chat)) {
      flags |= FLAG_CONTENT_HIDDEN;
      setContentPreview(new ContentPreview(ContentPreview.EMOJI_LOCK, R.string.ChatContentProtected));
      return;
    }

    String restrictionText = Lang.getRestrictionText(tdlib.chatRestriction(chat));
    if (!StringUtils.isEmpty(restrictionText)) {
      setContentPreview(new ContentPreview(ContentPreview.EMOJI_ERROR, 0, restrictionText, false));
      return;
    }

    if (tgx101Storage) {
      setTextValue(tgx101StorageText, (TdApi.TextEntity[]) null, false);
      setPrefix();
      return;
    }
    if (isArchive()) {
      List<TextEntity> entities = new ArrayList<>();
      StringBuilder b = new StringBuilder();
      archive.iterate(chat -> {
        if (b.length() > 0) {
          b.append(Lang.getConcatSeparator());
        }
        int startIndex = b.length();
        b.append(tdlib.chatTitle(chat));
        if (chat.unreadCount > 0) {
          entities.add(new TextEntityCustom(context, tdlib, null, startIndex, b.length(), 0, null)
            .setCustomColorSet(TextColorSets.Regular.NORMAL)
          );
        }
      }, ARCHIVE_PREVIEW_LIMIT, (remainingCount) -> {
        b.append(Lang.getConcatSeparatorLast(false));
        b.append(Lang.plural(R.string.xOtherChatTitles, remainingCount));
      });
      if (b.length() == 0) {
        b.append(Lang.pluralBold(R.string.xChats, archive.totalCount()));
      }
      setTextValue(b.toString(), !entities.isEmpty() ? entities.toArray(new TextEntity[0]) : null, false);
      setPrefix();
      return;
    }

    if (chat.draftMessage != null && showDraft()) {
      flags |= FLAG_TEXT_DRAFT | FLAG_HAS_PREFIX;
      // TODO rich message
      Td.assertDraftMessageContent_f690069b();
      if (chat.draftMessage.content.getConstructor() == TdApi.DraftMessageContentVoiceNote.CONSTRUCTOR) {
        setTextValue(Lang.getString(R.string.ChatContentVoice), (TdApi.TextEntity[]) null, false);
        setPrefix();
        return;
      }
      TdApi.FormattedText text = ((TdApi.DraftMessageContentText) chat.draftMessage.content).text;
      setTextValue(text.text, text.entities, false);
      setPrefix();
      return;
    }

    TdApi.ChatSource source = getSource();
    String psaText = source instanceof TdApi.ChatSourcePublicServiceAnnouncement ? ((TdApi.ChatSourcePublicServiceAnnouncement) source).text : null;
    if (!StringUtils.isEmpty(psaText)) {
      setContentPreview(new ContentPreview(ContentPreview.EMOJI_INFO, 0, psaText, false));
      return;
    }

    if (chat.lastMessage == null && ChatId.isSecret(chat.id)) {
      boolean specialState = true;
      TdApi.SecretChat secretChat = tdlib.chatToSecretChat(chat.id);
      if (secretChat != null) {
        switch (secretChat.state.getConstructor()) {
          case TdApi.SecretChatStatePending.CONSTRUCTOR: { // not yet started
            setTextValue(secretChat.isOutbound ? Lang.getString(R.string.AwaitingEncryption, tdlib.cache().userFirstName(secretChat.userId)) : Lang.getString(R.string.VoipExchangingKeys), true);
            break;
          }
          case TdApi.SecretChatStateReady.CONSTRUCTOR: { // active
            if (secretChat.isOutbound)
              setTextValue(Lang.getString(R.string.XJoinedSecretChat, tdlib.cache().userFirstName(secretChat.userId)), true);
            else
              setTextValue(Lang.getString(R.string.YouJoinedSecretChat), true);
            break;
          }
          case TdApi.SecretChatStateClosed.CONSTRUCTOR: {
            setTextValue(R.string.SecretChatCancelled);
            break;
          }
          default:
            throw new RuntimeException();
        }
      } else {
        specialState = false;
      }

      if (specialState) {
        setPrefix();
        return;
      }
    }

    TdApi.Message msg = chat.lastMessage;
    if (msg != null) {
      flags |= FLAG_MESSAGE;
      // No need to check tdlib.chatRestrictionReason, because it's already handled above
      ContentPreview preview = ContentPreview.getChatListPreview(tdlib, msg.chatId, msg, false);
      setContentPreview(preview);
      visibleMessage = msg;
    } else {
      // TGx101 (user 2026-10-27, 4PDA report: auto-delete): no last message — the history is empty, as the official app
      // says «History cleared» (not «Deleted message»)
      setTextValue(R.string.Tgx101HistoryCleared);
      setPrefix();
    }
  }

  private TdApi.Message visibleMessage;

  @Override
  public boolean isMediaGroup () {
    return currentPreview != null && currentPreview.getAlbum() != null;
  }

  @Override
  public List<TdApi.Message> getVisibleMediaGroup () {
    Tdlib.Album album = currentPreview != null ? currentPreview.getAlbum() : null;
    return album != null ? album.messages : null;
  }

  @Override
  public TdApi.Message getVisibleMessage () {
    return visibleMessage;
  }

  private void addIcon (int icon) {
    if (icon != 0) {
      if (textIconIds == null)
        textIconIds = new IntList(2);
      textIconIds.append(icon);
    }
  }

  private void setContentPreview (ContentPreview preview) {
    if (textIconIds != null)
      textIconIds.clear();
    setTextValue(preview.buildText(true), preview.formattedText != null ? preview.formattedText.entities : null, preview.isTranslatable);
    this.currentPreview = preview;
    TdApi.Message lastMessage = chat != null ? chat.lastMessage : null;
    if (preview.parentEmoji != null) {
      addIcon(preview.parentEmoji.iconRepresentation);
    } else if (lastMessage != null && (lastMessage.isChannelPost || getPrefixIconCount() == 0)) {
      boolean needShareIcon = false;
      if (lastMessage.forwardInfo != null) {
        TdApi.MessageOrigin origin = lastMessage.forwardInfo.origin;
        switch (origin.getConstructor()) {
          case TdApi.MessageOriginChannel.CONSTRUCTOR:
            needShareIcon = chat.id != ((TdApi.MessageOriginChannel) origin).chatId;
            break;
          case TdApi.MessageOriginHiddenUser.CONSTRUCTOR:
            needShareIcon = true;
            break;
          case TdApi.MessageOriginUser.CONSTRUCTOR:
            needShareIcon = Td.getSenderUserId(chat.lastMessage) != ((TdApi.MessageOriginUser) origin).senderUserId;
            break;
          case TdApi.MessageOriginChat.CONSTRUCTOR:
            needShareIcon = Td.getSenderId(chat.lastMessage) != ((TdApi.MessageOriginChat) origin).senderChatId;
            break;
          default:
            Td.assertMessageOrigin_f2224a59();
            throw Td.unsupported(origin);
        }
      }
      if (needShareIcon) {
        addIcon(R.drawable.baseline_share_arrow_16);
      } else if (lastMessage.importInfo != null) {
        addIcon(R.drawable.templarian_baseline_import_16);
      } else if (lastMessage.replyTo != null && lastMessage.replyTo.getConstructor() == TdApi.MessageReplyToMessage.CONSTRUCTOR) {
        TdApi.MessageReplyToMessage replyToMessage = (TdApi.MessageReplyToMessage) lastMessage.replyTo;
        if (replyToMessage.chatId != lastMessage.chatId) {
          addIcon(R.drawable.baseline_reply_16);
        }
      }
    }
    if (preview.emoji != null) {
      addIcon(preview.emoji.iconRepresentation);
    }
    this.textIconColorId = ColorId.chatListIcon;

    if ((isGroup() || isSupergroup()) && !preview.hideAuthor) {
      flags |= FLAG_HAS_PREFIX;
    } else if (chat.lastMessage != null && Td.isCall(chat.lastMessage.content)) {
      if (textIconIds != null)
        textIconIds.clear();
      addIcon(CallItem.getSubtitleIcon((TdApi.MessageCall) chat.lastMessage.content, TD.isOut(chat.lastMessage)));
      textIconColorId = CallItem.getSubtitleIconColorId((TdApi.MessageCall) chat.lastMessage.content);
    }

    setPrefix();

    if (preview.hasRefresher()) {
      preview.refreshContent(this);
    }
  }

  @Override
  public void onContentPreviewChanged (long chatId, long messageId, ContentPreview newPreview, ContentPreview oldPreview) {
    tdlib.ui().post(() -> {
      if (actualPreview() == oldPreview) {
        setContentPreview(newPreview);
        currentViews.invalidate();
      }
    });
  }

  public int getPrefixIconCount () {
    return textIconIds != null ? textIconIds.size() : 0;
  }

  public Text getPrefix () {
    return (flags & FLAG_HAS_PREFIX) != 0 ? prefix : null;
  }

  @Nullable
  public Text getText () {
    return trimmedText;
  }

  @Nullable
  public Text getChatMark () {
    return chatMark;
  }

  public int getTextLeft () {
    return textLeft;
  }

  // Typing utils

  @Nullable
  private final TdlibStatusManager.Helper statusHelper;

  public void attachToView (View view) {
    if (pendingChanges != 0) {
      applyChanges();
    }
    if (currentViews.attachToView(view)) {
      setViewAttached(true);
    }
  }

  public void detachFromView (View view) {
    if (currentViews.detachFromView(view)) {
      setViewAttached(currentViews.hasAnyTargetToInvalidate());
    }
  }

  private void setViewAttached (boolean isAttached) {
    boolean nowIsAttached = (flags & FLAG_ATTACHED) != 0;
    if (isAttached != nowIsAttached) {
      flags = BitwiseUtils.setFlag(flags, FLAG_ATTACHED, isAttached);
      if (statusHelper != null) {
        if (isAttached) {
          statusHelper.attachToChat(chat.id, null);
        } else {
          statusHelper.detachFromAnyChat();
        }
      }
    }
  }

  @Nullable
  public final TdlibStatusManager.Helper statusHelper () {
    return statusHelper;
  }

  @Override
  public void layoutChatAction () {
    if (statusHelper == null)
      return;
    String chatActionText = statusHelper.fullText();
    Text trimmedChatAction;
    if (StringUtils.isEmpty(chatActionText)) {
      trimmedChatAction = null;
    } else {
      int avail = currentWidth - ChatView.getLeftPadding(listMode) - ChatView.getRightPadding() - getCounterAddWidth();
      int iconWidth = statusHelper.actionIconWidth();
      if (avail > 0) {
        Text.Builder b = new Text.Builder(chatActionText, avail, getTextStyleProvider(listMode), TextColorSets.Regular.LIGHT).maxLineCount(listMode == Settings.CHAT_MODE_2LINE ? 1 : 2);
        if (iconWidth > 0) {
          b.lineMarginProvider((lineIndex, y, defaultMaxWidth, lineHeight) -> lineIndex == 0 ? iconWidth : 0);
        }
        trimmedChatAction = b.build();
      } else {
        trimmedChatAction = null;
      }
    }
    statusHelper.setDrawingText(trimmedChatAction);
  }

  @Override
  public boolean canLoop () {
    return BitwiseUtils.hasFlag(flags, FLAG_ATTACHED);
  }

  @Override
  public void invalidateTypingPart (boolean onlyIcon) {
    ReferenceList<View> views = currentViews.getViewsList();
    for (View view : views) {
      ((ChatView) view).invalidateTypingPart(onlyIcon);
    }
  }

  @Override
  public boolean canAnimate () {
    return ((flags & FLAG_ATTACHED) != 0) && currentViews.hasAnyTargetToInvalidate() && context.getParentOrSelf().getAttachState();
  }

  private boolean isDestroyed;

  @Override
  public void performDestroy () {
    currentViews.detachFromAllViews();
    setViewAttached(false);
    isDestroyed = true;
    if (awaitingReactions != null) {
      for (String reactionKey : awaitingReactions) {
        tdlib.listeners().removeReactionLoadListener(reactionKey, this);
      }
      awaitingReactions.clear();
    }
  }

  public ReactionsCounterDrawable getReactionsCounterDrawable () {
    return reactionsCounterDrawable;
  }

  private boolean setReactions (boolean animated) {
    return setReactions(chat != null && chat.lastMessage != null && chat.lastMessage.interactionInfo != null ?
      chat.lastMessage.interactionInfo.reactions : null, animated);
  }

  private boolean setReactions (@Nullable TdApi.MessageReactions reactions, boolean animated) {
    this.reactionsListEntry.clear();

    if (!Td.isEmpty(reactions) && !isDestroyed) {
      for (TdApi.MessageReaction reaction : reactions.reactions) {
        if (TdExt.isUnsupported(reaction.type))
          continue;
        String reactionKey = TD.makeReactionKey(reaction.type);

        TGReaction reactionObj = tdlib.getReaction(reaction.type);
        if (reactionObj == null) {
          if (awaitingReactions == null) {
            awaitingReactions = new LinkedHashSet<>();
          }
          if (awaitingReactions.add(reactionKey)) {
            tdlib.listeners().addReactionLoadListener(reactionKey, this);
          }
          continue;
        }
        TGReactions.MessageReactionEntry entry = getMessageReactionEntry(reactionObj);
        entry.setMessageReaction(reaction);
        reactionsListEntry.add(entry);
        if (awaitingReactions != null && awaitingReactions.remove(reactionKey)) {
          tdlib.listeners().removeReactionLoadListener(reactionKey, this);
        }
      }
    }

    boolean r = !reactionsAnimator.compareContents(reactionsListEntry);
    reactionsAnimator.reset(reactionsListEntry, animated);
    layoutTitle(false);
    currentViews.invalidate();
    invalidateReactionsReceiver();
    return r;
  }

  private TGReactions.MessageReactionEntry getMessageReactionEntry (TGReaction reactionObj) {
    final TGReactions.MessageReactionEntry entry;
    if (!reactionsMapEntry.containsKey(reactionObj.key)) {
      entry = new TGReactions.MessageReactionEntry(tdlib, null, null, reactionObj, null) {
        @Override
        public int getBubbleTargetWidth () {
          return 0;
        }

        @Override
        public int getBubbleWidth () {
          return 0;
        }

        @Override
        public void invalidate () {
          currentViews.invalidate();
        }
      };
      reactionsMapEntry.put(reactionObj.key, entry);
    } else {
      entry = reactionsMapEntry.get(reactionObj.key);
    }
    return entry;
  }

  @Override
  public void onReactionLoaded (String reactionKey) {
    if (awaitingReactions != null && awaitingReactions.remove(reactionKey)) {
      UI.post(() -> {
        setReactions(true);
        invalidateReactionsReceiver();
      });
    }
  }
}
