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
 * File created on 26/04/2015 at 12:55
 */
package org.thunderdog.challegram.component.dialogs;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TGChat;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.ui.ChatsController;
import org.thunderdog.challegram.v.ChatsRecyclerView;
import org.thunderdog.challegram.widget.SuggestedChatsView;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

import me.vkryl.core.ArrayUtils;
import tgx.td.ChatPosition;

public class ChatsAdapter extends RecyclerView.Adapter<ChatsViewHolder> {

  private static final int ARCHIVE_INDEX = 0;

  private final ChatsController context;

  private final ArrayList<TGChat> chats;
  private int totalRes = R.string.xChats;

  private final LinearLayoutManager layoutManager;

  public ChatsAdapter (ChatsController context, LinearLayoutManager layoutManager) {
    this.context = context;
    this.layoutManager = layoutManager;
    this.chats = new ArrayList<>();
  }

  public void checkChatListMode () {
    for (TGChat chat : chats) {
      chat.checkChatListMode();
    }
  }

  public ArrayList<TGChat> getChats () {
    return chats;
  }

  public void setTotalRes (@StringRes int totalRes) {
    this.totalRes = totalRes;
  }

  @NonNull
  @Override
  public ChatsViewHolder onCreateViewHolder (@NonNull ViewGroup parent, int viewType) {
    org.thunderdog.challegram.Tgx101ScrollWatch.created();
    return ChatsViewHolder.create(context.context(), context.tdlib(), viewType, context.isInForceTouchMode() ? null : context, context, context);
  }

  private long[] suggestedChatIds = ArrayUtils.EMPTY_LONGS;

  public void setSuggestedChatIds (long[] chatIds) {
    chatIds = chatIds != null ? chatIds : ArrayUtils.EMPTY_LONGS;
    boolean notifyInserted = !hasSuggestedChats() && chatIds.length > 0;
    boolean notifyRemoved = hasSuggestedChats() && chatIds.length == 0;
    boolean notifyChanged = hasSuggestedChats() && chatIds.length > 0 && !Arrays.equals(suggestedChatIds, chatIds);
    this.suggestedChatIds = chatIds;
    if (notifyInserted) {
      tgx101NotifyInserted(0);
    } else if (notifyRemoved) {
      tgx101NotifyRemoved(0);
    } else if (notifyChanged) {
      tgx101NotifyChanged(0);
    }
  }

  public long[] getSuggestedChatIds () {
    return suggestedChatIds;
  }

  private boolean needArchive, hasArchive;

  public void setNeedArchive (boolean needArchive) {
    if (this.needArchive != needArchive) {
      this.needArchive = needArchive;
      checkArchive();
    }
  }

  public boolean hasArchive () {
    return hasArchive;
  }

  public void checkArchive () {
    boolean hasArchive = this.needArchive && context.isInitialLoadFinished() && (chats.size() - tgx101Specials()) > 0;
    if (this.hasArchive != hasArchive) {
      this.hasArchive = hasArchive;
      if (hasArchive) {
        chats.add(ARCHIVE_INDEX, newArchive());
        notifyChatAppeared(-1, getItemPositionByChatIndex(ARCHIVE_INDEX));
      } else {
        if (tgx101StoriesItem != null) { // the stories' row goes with the archive
          chats.remove(ARCHIVE_INDEX + 1);
          tgx101StoriesItem = null;
          tgx101NotifyRemovedKeepingInfo(getItemPositionByChatIndex(ARCHIVE_INDEX + 1));
        }
        chats.remove(ARCHIVE_INDEX);
        tgx101NotifyRemovedKeepingInfo(getItemPositionByChatIndex(ARCHIVE_INDEX));
      }
      invalidateAttachedItemDecorations();
    }
  }

  // TGx101 (user 2026-10-21): the storage's own row, right under the archive — see TGChat#tgx101NewStorage
  private @Nullable TGChat tgx101StorageItem;

  /** the rows that aren't chats of the list (archive, stories, storage) */
  private int tgx101Specials () {
    return (hasArchive ? 1 : 0) + (tgx101StoriesItem != null ? 1 : 0) + (tgx101StorageItem != null ? 1 : 0);
  }

  /** the special rows on top: Telegram's indexes start after them */
  private int tgx101Top () {
    return (hasArchive ? 1 : 0) + (tgx101StoriesItem != null ? 1 : 0) + (tgx101StorageItem != null && tgx101StorageItem.tgx101StoragePinned() ? 1 : 0);
  }

  /** where the unpinned storage's row stands among the chats, -1 — pinned or none */
  private int tgx101LooseStorageAt () {
    return tgx101StorageItem != null && !tgx101StorageItem.tgx101StoragePinned() ? chats.indexOf(tgx101StorageItem) : -1;
  }

  /** a chat already in the list: its Telegram index → its index here (past the unpinned storage's row, if it's above) */
  private int tgx101ChatIndex (int index) {
    int chatIndex = index + tgx101Top();
    int storageAt = tgx101LooseStorageAt();
    return storageAt != -1 && chatIndex >= storageAt ? chatIndex + 1 : chatIndex;
  }

  /** a chat coming in at this Telegram index: right where the unpinned storage's row stands it goes above or under it by date */
  private int tgx101InsertIndex (int index, TGChat chat) {
    int chatIndex = index + tgx101Top();
    int storageAt = tgx101LooseStorageAt();
    if (storageAt == -1 || chatIndex < storageAt) return chatIndex;
    if (chatIndex > storageAt) return chatIndex + 1;
    return tgx101DateKey(chat) >= tgx101DateKey(tgx101StorageItem) ? storageAt : storageAt + 1;
  }

  /** what puts the unpinned storage's row among the chats: the date of the last message (Telegram's order isn't a date),
   *  pinned chats above any date */
  private static long tgx101DateKey (TGChat chat) {
    if (chat.tgx101IsStorage()) return org.thunderdog.challegram.unsorted.Settings.instance().tgx101ChatOrder() != 0 ? Long.MAX_VALUE - 1 : chat.tgx101StorageDate(); // chats not by date: right under the pinned
    if (chat.isPinnedOrSpecial()) return Long.MAX_VALUE;
    TdApi.Chat c = chat.getChat();
    return c != null && c.lastMessage != null ? c.lastMessage.date : 0;
  }

  /** the unpinned storage's row goes where its date puts it among the loaded chats */
  public void tgx101PlaceStorage () {
    int storageAt = tgx101LooseStorageAt();
    if (storageAt == -1) return;
    long key = tgx101DateKey(tgx101StorageItem);
    int top = tgx101Top();
    int target = top;
    for (int i = top; i < chats.size(); i++) {
      if (i != storageAt && tgx101DateKey(chats.get(i)) > key) target++;
    }
    if (target != storageAt) {
      chats.remove(storageAt);
      chats.add(target, tgx101StorageItem);
      tgx101Op("storage " + storageAt + "→" + target);
      notifyItemMoved(getItemPositionByChatIndex(storageAt), getItemPositionByChatIndex(target));
      invalidateAttachedItemDecorations();
    }
  }

  // TGx101 (mockup «Где жить историям» В): the stories' row, right under the archive — see TGChat#tgx101NewStoriesRow
  private @Nullable TGChat tgx101StoriesItem;

  public boolean tgx101HasStoriesRow () {
    return tgx101StoriesItem != null;
  }

  public void tgx101SetStoriesRow (@Nullable TGChat item) {
    int at = ARCHIVE_INDEX + 1;
    if (item == null) {
      if (tgx101StoriesItem != null) {
        chats.remove(at);
        tgx101StoriesItem = null;
        tgx101NotifyRemovedKeepingInfo(getItemPositionByChatIndex(at));
        invalidateAttachedItemDecorations();
      }
      return;
    }
    if (!hasArchive) return; // it lives under the archive only
    if (tgx101StoriesItem != null) {
      chats.set(at, item);
      tgx101StoriesItem = item;
      notifyItemChanged(getItemPositionByChatIndex(at));
      return;
    }
    chats.add(at, item);
    tgx101StoriesItem = item;
    notifyChatAppeared(-1, getItemPositionByChatIndex(at));
    invalidateAttachedItemDecorations();
  }

  public boolean tgx101HasStorage () {
    return tgx101StorageItem != null;
  }

  public boolean tgx101StoragePinned () {
    return tgx101StorageItem != null && tgx101StorageItem.tgx101StoragePinned();
  }

  public void tgx101SetStorage (@Nullable TGChat item) {
    int at = (hasArchive ? ARCHIVE_INDEX + 1 : 0) + (tgx101StoriesItem != null ? 1 : 0);
    if (tgx101StorageItem != null && (item == null || item.tgx101StoragePinned() != tgx101StorageItem.tgx101StoragePinned())) {
      // gone, or pinned ↔ unpinned: out from where it stands, then in at its new place
      int storageAt = chats.indexOf(tgx101StorageItem);
      if (storageAt != -1) {
        chats.remove(storageAt);
        tgx101StorageItem = null;
        tgx101NotifyRemovedKeepingInfo(getItemPositionByChatIndex(storageAt));
        invalidateAttachedItemDecorations();
      }
      tgx101StorageItem = null;
    }
    if (item != null && !item.tgx101StoragePinned()) {
      if (tgx101StorageItem != null) {
        int storageAt = chats.indexOf(tgx101StorageItem);
        chats.set(storageAt, item);
        tgx101StorageItem = item;
        notifyItemChanged(getItemPositionByChatIndex(storageAt));
      } else {
        chats.add(at, item); // under the specials on top, then where its date puts it
        tgx101StorageItem = item;
        notifyChatAppeared(-1, getItemPositionByChatIndex(at));
        invalidateAttachedItemDecorations();
      }
      tgx101PlaceStorage();
      return;
    }
    if (item == null) {
      if (tgx101StorageItem != null) {
        chats.remove(at);
        tgx101StorageItem = null;
        tgx101NotifyRemovedKeepingInfo(getItemPositionByChatIndex(at));
        invalidateAttachedItemDecorations();
      }
      return;
    }
    if (tgx101StorageItem != null) {
      chats.set(at, item);
      tgx101StorageItem = item;
      notifyItemChanged(getItemPositionByChatIndex(at));
      return;
    }
    chats.add(at, item);
    tgx101StorageItem = item;
    notifyChatAppeared(-1, getItemPositionByChatIndex(at));
    invalidateAttachedItemDecorations();
  }

  /** @return its position when what it shows changed, -1 otherwise */
  public int tgx101UpdateStorage (String text, int date) {
    if (tgx101StorageItem == null || !tgx101StorageItem.tgx101SetStorageInfo(text, date)) return -1;
    tgx101PlaceStorage(); // a newer date moves an unpinned one up
    return getItemPositionByChatIndex(chats.indexOf(tgx101StorageItem));
  }

  private TGChat newArchive () {
    return new TGChat(context, context.tdlib().chatList(ChatPosition.CHAT_LIST_ARCHIVE), true);
  }

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({
    ArchiveUpdate.ALL,
    ArchiveUpdate.COUNTER,
    ArchiveUpdate.MESSAGE
  })
  public @interface ArchiveUpdate {
    int
      NONE = 0,
      ALL = 1,
      COUNTER = 1 << 1,
      MESSAGE = 1 << 2;
  }

  public int updateArchive (int reason) {
    if (this.hasArchive) {
      TGChat chat = getChatAt(ARCHIVE_INDEX);
      if (chat != null && chat.isArchive()) {
        switch (reason) {
          case ArchiveUpdate.COUNTER:
            chat.onArchiveCounterChanged();
            break;
          case ArchiveUpdate.MESSAGE:
            chat.onArchiveMessageChanged();
            break;
          case ArchiveUpdate.ALL:
          default:
            chat.onArchiveChanged();
            break;
        }
        return getItemPositionByChatIndex(ARCHIVE_INDEX);
      }
    }
    return -1;
  }

  @Override
  public void onViewRecycled (ChatsViewHolder holder) {
    if (holder.getItemViewType() == VIEW_TYPE_CHAT) {
      ((ChatView) holder.itemView).setChat(null);
    } else if (holder.getItemViewType() == VIEW_TYPE_SUGGESTED_CHATS) {
      ((SuggestedChatsView) holder.itemView).setChatIds(ArrayUtils.EMPTY_LONGS, false);
    }
  }

  @Override
  public void onBindViewHolder (@NonNull ChatsViewHolder holder, int position) {
    org.thunderdog.challegram.Tgx101LagBox.event(org.thunderdog.challegram.Tgx101LagBox.ROW, position);
    int viewType = getItemViewType(position);
    switch (viewType) {
      case VIEW_TYPE_CHAT: {
        TGChat currentChat = getChatByItemPosition(position);
        TGChat nextChat = getChatByItemPosition(position + 1);
        long tgx101At = org.thunderdog.challegram.Tgx101ScrollWatch.on() ? System.nanoTime() : 0;
        holder.setChat(currentChat, false, nextChat != null && currentChat.isPinnedOrSpecial() && !nextChat.isPinnedOrSpecial(), context.isChatSelected(currentChat));
        if (tgx101At != 0) org.thunderdog.challegram.Tgx101ScrollWatch.bound(System.nanoTime() - tgx101At);
        break;
      }
      case VIEW_TYPE_INFO: {
        if (!context.isEndReached()) {
          holder.setInfo(null);
        } else if (chats.size() == 0) {
          holder.setEmpty(R.string.NoChats);
        } else {
          holder.setInfo(Lang.pluralBold(totalRes != 0 ? totalRes : R.string.xChats, chats.size() - tgx101Specials()));
        }
        break;
      }
      case VIEW_TYPE_EMPTY: {
        ((TextView) holder.itemView).setText(context.isEndReached() ? Lang.getString(R.string.NoChats) : "");
        break;
      }
      case VIEW_TYPE_SUGGESTED_CHATS: {
        holder.setChatIds(suggestedChatIds);
        break;
      }
    }
  }

  @Override
  public void onViewAttachedToWindow (ChatsViewHolder holder) {
    final int viewType = holder.getItemViewType();
    switch (viewType) {
      case VIEW_TYPE_CHAT: {
        ((ChatView) holder.itemView).attach();
        ((ChatView) holder.itemView).tgx101SetHeld(context.tgx101PageHidden() || context.context().isPasscodeShowing()); // TGx101: a folder page not on screen, or under the passcode screen
        break;
      }
      case VIEW_TYPE_INFO: {
        break;
      }
      case VIEW_TYPE_SUGGESTED_CHATS: {
        ((SuggestedChatsView) holder.itemView).attach();
        break;
      }
    }
  }

  @Override
  public void onViewDetachedFromWindow (ChatsViewHolder holder) {
    final int viewType = holder.getItemViewType();
    switch (viewType) {
      case VIEW_TYPE_CHAT: {
        ((ChatView) holder.itemView).detach();
        break;
      }
      case VIEW_TYPE_INFO: {
        break;
      }
      case VIEW_TYPE_SUGGESTED_CHATS: {
        ((SuggestedChatsView) holder.itemView).detach();
        break;
      }
    }
  }

  @Override
  public int getItemCount () {
    int itemCount = 0;
    if (hasSuggestedChats()) {
      itemCount++;
    }
    if (hasChats()) {
      itemCount += chats.size() + 1;
    }
    return itemCount;
  }

  public int getChatCount () {
    return chats.size();
  }

  public boolean hasChats () {
    return !chats.isEmpty();
  }

  public boolean hasSuggestedChats () {
    return suggestedChatIds.length > 0;
  }

  @IntDef({VIEW_TYPE_CHAT, VIEW_TYPE_INFO, VIEW_TYPE_EMPTY, VIEW_TYPE_SUGGESTED_CHATS})
  public @interface ViewType {
  }

  public static final int VIEW_TYPE_CHAT = 0;
  public static final int VIEW_TYPE_INFO = 1;
  public static final int VIEW_TYPE_EMPTY = 2;
  public static final int VIEW_TYPE_SUGGESTED_CHATS = 3;

  @Override
  public int getItemViewType (int position) {
    if (hasSuggestedChats() && position == 0) {
      return VIEW_TYPE_SUGGESTED_CHATS;
    }
    if (hasChats()) {
      int chatIndex = getChatIndexByItemPosition(position);
      if (chatIndex >= 0 && chatIndex < chats.size()) {
        return VIEW_TYPE_CHAT;
      }
      if (chatIndex == chats.size()) {
        return VIEW_TYPE_INFO;
      }
      throw new IllegalArgumentException("position = " + position);
    }
    return VIEW_TYPE_EMPTY;
  }

  public void updateInfo () {
    if (hasChats()) {
      tgx101NotifyChanged(getInfoItemPosition());
    }
  }

  private TGChat getChatAt (int index) {
    return index >= 0 && index < chats.size() ? chats.get(index) : null;
  }

  public int getFirstChatItemPosition () {
    return hasChats() ? getItemPositionByChatIndex(0) : -1;
  }

  public int getLastChatItemPosition () {
    return hasChats() ? getItemPositionByChatIndex(getChatCount() - 1) : -1;
  }

  public int getArchiveItemPosition () {
    return hasChats() && hasArchive() ? getItemPositionByChatIndex(ARCHIVE_INDEX) : -1;
  }

  public int getInfoItemPosition () {
    return hasChats() ? getItemPositionByChatIndex(getChatCount()) : -1;
  }

  public int getItemPositionByChatIndex (int chatIndex) {
    if (chatIndex == -1) {
      return -1;
    }
    return hasSuggestedChats() ? chatIndex + 1 : chatIndex;
  }

  public int getChatIndexByItemPosition (int itemPosition) {
    if (itemPosition == RecyclerView.NO_POSITION) {
      return -1;
    }
    return hasSuggestedChats() ? itemPosition - 1 : itemPosition;
  }

  public int findChatItemPosition (long chatId) {
    return getItemPositionByChatIndex(indexOfChat(chatId));
  }

  public TGChat getChatByItemPosition (int itemPosition) {
    int index = getChatIndexByItemPosition(itemPosition);
    return index != -1 ? getChatAt(index) : null;
  }

  public int indexOfChat (long chatId) {
    if (chatId == 0)
      return -1;
    int i = 0;
    for (TGChat chat : chats) {
      if (chat.getChatId() == chatId) {
        return i;
      }
      i++;
    }
    return -1;
  }

  private int indexOfSecretChat (int secretChatId) {
    int i = 0;
    for (TGChat chat : chats) {
      if (chat.isSecretChat() && chat.getSecretChatId() == secretChatId) {
        return i;
      }
      i++;
    }
    return -1;
  }

  public void addMore (TGChat[] data) {
    if (data.length == 0)
      return;
    int addedItemCount = 0;
    int atIndex = chats.size();
    TGChat lastChat = getChatAt(atIndex - 1);
    if (atIndex == 0 && needArchive) {
      chats.ensureCapacity(atIndex + data.length + 1);
      chats.add(newArchive());
      this.hasArchive = true;
      addedItemCount++;
    } else {
      chats.ensureCapacity(atIndex + data.length);
    }
    TGChat firstAddedItem = null;
    for (TGChat chat : data) {
      Long id = chat.getChatId();
      if (presentChatIds.add(id)) {
        firstAddedItem = chat;
        chats.add(chat);
        addedItemCount++;
      }
    }
    if (addedItemCount > 0) {
      int positionStart = getItemPositionByChatIndex(atIndex);
      tgx101NotifyRangeInserted(positionStart, addedItemCount + (atIndex == 0 ? 1 : 0)); // into an empty list: the «N chats» line too
      if (firstAddedItem != null && lastChat != null && lastChat.isPinnedOrSpecial() != firstAddedItem.isPinnedOrSpecial()) {
        tgx101NotifyChanged(positionStart - 1);
      }
    }
  }

  public int updateMessageInteractionInfo (long chatId, long messageId, @Nullable TdApi.MessageInteractionInfo interactionInfo) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateMessageInteractionInfo(chatId, messageId, interactionInfo)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateMessageContent (long chatId, long messageId, TdApi.MessageContent newContent) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateMessageContent(chatId, messageId, newContent)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateMessagesDeleted (long chatId, long[] messageIds) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateMessagesDeleted(chatId, messageIds)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatReadInbox (long chatId, final long lastReadInboxMessageId, final int unreadCount) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateChatReadInbox(chatId, lastReadInboxMessageId, unreadCount)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatUnreadReactionCount (long chatId, int unreadReactionCount) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateChatUnreadReactionCount(chatId, unreadReactionCount)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatUnreadMentionCount (long chatId, int unreadMentionCount) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateChatUnreadMentionCount(chatId, unreadMentionCount)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatHasScheduledMessages (long chatId, boolean hasScheduledMessages) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateChatHasScheduledMessages(chatId, hasScheduledMessages)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatDraftMessage (long chatId, TdApi.DraftMessage draftMessage) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateDraftMessage(chatId, draftMessage)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatReadOutbox (long chatId, final long lastReadOutboxMessageId) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateChatReadOutbox(chatId, lastReadOutboxMessageId)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public void updateUser (ChatsRecyclerView recyclerView, TdApi.User user) {
    int i = 0;
    for (TGChat chat : chats) {
      if (chat.updateUser(user) || chat.checkOnline()) {
        recyclerView.invalidateViewAt(getItemPositionByChatIndex(i));
      }
      i++;
    }
  }

  public int updateUserStatus (long userId, int startIndex) {
    if (startIndex == 0) {
      int index = 0;
      for (TGChat chat : chats) {
        if (chat.getChatUserId() == userId && chat.checkOnline())
          return getItemPositionByChatIndex(index);
        index++;
      }
    } else {
      for (int index = startIndex; index < chats.size(); index++) {
        TGChat chat = chats.get(index);
        if (chat.getChatUserId() == userId && chat.checkOnline()) {
          return getItemPositionByChatIndex(index);
        }
      }
    }
    return -1;
  }

  public int updateChatTitle (long chatId, String title) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateChatTitle(chatId, title)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatPermissions (long chatId, TdApi.ChatPermissions permissions) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateChatPermissions(chatId, permissions)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatClientData (long chatId, String clientData) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateChatClientData(chatId, clientData)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatMarkedAsUnread (long chatId, boolean isMarkedAsUnread) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateMarkedAsUnread(chatId, isMarkedAsUnread)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatTopMessage (long chatId, TdApi.Message topMessage) {
    int index = indexOfChat(chatId);
    if (index != -1) {
      chats.get(index).updateTopMessage(chatId, topMessage);
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public boolean canDragPinnedChats () {
    return !context.isFiltered() && getHeaderChatCount(false, null) >= 2;
  }

  public int getPinnedChatCount (boolean secret) {
    int count = 0;
    for (TGChat chat : chats) {
      if (chat.isPinned()) {
        if (secret == chat.isSecretChat())
          count++;
        continue;
      }
      if (chat.isArchive() || chat.isPinnedOrSpecial())
        continue;
      break;
    }
    return count;
  }

  public int getHeaderChatCount (boolean includeSponsor, @Nullable ArrayList<Long> pinnedChatIds) {
    int count = 0;
    for (TGChat chat : chats) {
      if (chat.isArchive() || chat.isPinnedOrSpecial()) {
        count++;
        if (chat.isPinned() && pinnedChatIds != null)
          pinnedChatIds.add(chat.getChatId());
      } else {
        break;
      }
    }
    return count;
  }

  public void movePinnedChat (int fromPosition, int toPosition) {
    TGChat fromChat = getChatByItemPosition(fromPosition);
    TGChat toChat = getChatByItemPosition(toPosition);
    if (fromChat == null || !fromChat.isPinned() || toChat == null || !toChat.isPinned()) {
      return;
    }
    ArrayList<Long> chatIds = new ArrayList<>();
    int promotedCount = getHeaderChatCount(true, chatIds);
    promotedCount -= chatIds.size();
    int fromIndex = getChatIndexByItemPosition(fromPosition);
    int toIndex = getChatIndexByItemPosition(toPosition);
    ArrayUtils.move(chatIds, fromIndex - promotedCount, toIndex - promotedCount);
    context.tdlib().send(new TdApi.SetPinnedChats(context.chatList(), ArrayUtils.asArray(chatIds)), context.tdlib().typedOkHandler());
  }

  public void savePinnedChats () { }

  public int refreshLastMessage (long chatId, long messageId, boolean needRebuild) {
    int index = indexOfChat(chatId);
    if (index != -1) {
      TGChat chat = chats.get(index);
      if (chat.checkLastMessageId(messageId)) {
        if (needRebuild) {
          chat.setText();
        }
        return getItemPositionByChatIndex(index);
      }
    }
    return -1;
  }

  public int updateMessageSendSucceeded (TdApi.Message message, long oldMessageId) {
    int index = indexOfChat(message.chatId);
    if (index != -1 && chats.get(index).updateMessageSendSucceeded(message, oldMessageId)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public static final Comparator<TGChat> CHAT_COMPARATOR = (o1, o2) -> {
    long order1 = o1.getChatOrder();
    long order2 = o2.getChatOrder();

    long id1 = o1.getChatId();
    long id2 = o2.getChatId();

    return order1 != order2 ? Long.compare(order2, order1) : Long.compare(id2, id1);
  };

  public static final int ORDER_REMAIN_SCROLL = 0x01;
  public static final int ORDER_INVALIDATE_DECORATIONS = 0x02;

  private final Set<Long> presentChatIds = new HashSet<>();

  private void addChat (int atIndex, TGChat chat) {
    Long id = chat.getChatId();
    if (atIndex == -1) {
      chats.add(chat);
    } else {
      chats.add(atIndex, chat);
    }
    if (!presentChatIds.add(id)) {
      throw new IllegalStateException("Chat is already present in the list");
    }
  }

  private TGChat removeChat (int fromIndex) {
    TGChat removedChat = chats.remove(fromIndex);
    presentChatIds.remove(removedChat.getChatId());
    return removedChat;
  }

  private boolean needShadowDecoration (TGChat a, TGChat b) {
    if (context.tgx101HasParts()) return true; // the parts' names stand over other chats after any change
    return a != null && b != null && (a.isArchive() != b.isArchive() || a.isPinnedOrSpecial() != b.isPinnedOrSpecial());
  }

  public int removeChatById (TdApi.Chat chat, int fromIndex, Tdlib.ChatChange changeInfo) {
    int chatIndex = tgx101ChatIndex(fromIndex);
    tgx101Op("remove " + chat.id + " at " + fromIndex + " (row " + chatIndex + ")");
    if (chatIndex != -1 && (chatIndex >= chats.size() || chats.get(chatIndex).getChatId() != chat.id)) {
      // TGx101 (as updateChat's crash 2026-11-13): rows out of step — the chat is found by its id before anything is taken
      // out (it took the wrong chat out and only then threw)
      int found = indexOfChat(chat.id);
      org.thunderdog.challegram.Tgx101Diag.mark("chat list: removal of " + chat.id + " expected at row " + chatIndex + (found != -1 ? ", found at " + found : ", not shown"));
      if (found == -1) {
        if (attachedToRecyclers != null && attachedToRecyclers.size() == 1) tgx101ScheduleCheck(attachedToRecyclers.get(0), 200);
        return 0;
      }
      chatIndex = found;
    }
    if (chatIndex != -1) {
      TGChat removedChat = removeChat(chatIndex);

      TGChat prevChat = getChatAt(chatIndex - 1);
      TGChat nextChat = getChatAt(chatIndex);

      boolean invalidateDecorations = changeInfo.metadataChanged() ||
        needShadowDecoration(prevChat, removedChat) ||
        needShadowDecoration(nextChat, removedChat);

      removedChat.updateChatPosition(chat.id, changeInfo.position, changeInfo.sourceChanged(), changeInfo.pinStateChanged());
      tgx101NotifyRemovedKeepingInfo(getItemPositionByChatIndex(chatIndex));
      context.checkListState();
      return invalidateDecorations || needShadowDecoration(prevChat, nextChat) ? ORDER_INVALIDATE_DECORATIONS : 0;
    }
    return 0;
  }

  public int moveChat (TdApi.Chat chat, int fromIndex, int toIndex, Tdlib.ChatChange changeInfo) {
    TGChat parsedChat;
    int tgx101From = fromIndex;
    fromIndex = tgx101ChatIndex(fromIndex);
    parsedChat = chats.remove(fromIndex);
    tgx101Op("move " + chat.id + " " + tgx101From + "→" + toIndex + " (rows " + fromIndex + (parsedChat.getChatId() != chat.id ? ", took " + parsedChat.getChatId() + "!" : "") + ")");
    toIndex = tgx101InsertIndex(toIndex, parsedChat); // in the list without it

    boolean invalidateDecorations = changeInfo.metadataChanged() ||
      needShadowDecoration(getChatAt(fromIndex - 1), parsedChat) ||
      needShadowDecoration(getChatAt(fromIndex), parsedChat) ||
      needShadowDecoration(getChatAt(fromIndex - 1), getChatAt(fromIndex)) ||
      needShadowDecoration(getChatAt(toIndex), getChatAt(toIndex - 1));

    parsedChat.updateChatPosition(chat.id, changeInfo.position, changeInfo.sourceChanged(), changeInfo.pinStateChanged());

    chats.add(toIndex, parsedChat);
    if (!invalidateDecorations) {
      invalidateDecorations = needShadowDecoration(getChatAt(toIndex - 1), parsedChat) ||
        needShadowDecoration(getChatAt(toIndex + 1), parsedChat);
    }
    int flags = invalidateDecorations ? ORDER_INVALIDATE_DECORATIONS : 0;
    if (fromIndex != toIndex) {
      flags |= ORDER_REMAIN_SCROLL;
      int fromPosition = getItemPositionByChatIndex(fromIndex);
      int toPosition = getItemPositionByChatIndex(toIndex);
      notifyChatAppeared(fromPosition, toPosition);
    }
    tgx101PlaceStorage(); // a chat that crossed the unpinned storage's date
    return flags;
  }

  public int addChat (TdApi.Chat chat, int atIndex, Tdlib.ChatChange changeInfo) {
    TGChat newChat = new TGChat(context.getParentOrSelf(), context.chatList(), chat, false);
    if (context.tgx101AdminOnly()) newChat.tgx101ShowRole();
    int index = tgx101InsertIndex(atIndex, newChat);
    newChat.makeMeasures();
    int flags = changeInfo.metadataChanged() ? ORDER_INVALIDATE_DECORATIONS : 0;
    boolean wasEmpty = !hasChats();
    tgx101Op("add " + chat.id + " at " + atIndex + " (row " + index + ")");
    addChat(index, newChat);
    if (wasEmpty) {
      tgx101NotifyRangeInserted(getItemPositionByChatIndex(index), 2); // the first chat brings the «N chats» line with it
    } else {
      notifyChatAppeared(-1, getItemPositionByChatIndex(index));
      tgx101NotifyChanged(getInfoItemPosition());
    }
    context.checkListState();
    return flags;
  }

  public int updateChat (TdApi.Chat chat, int index, Tdlib.ChatChange changeInfo) {
    int chatIndex = tgx101ChatIndex(index);
    TGChat parsedChat = chatIndex >= 0 && chatIndex < chats.size() ? chats.get(chatIndex) : null;
    if (parsedChat == null || parsedChat.getChatId() != chat.id) {
      // TGx101 (crash 2026-11-13 10:37, Xiaomi 2306EPN60G, Android 16, 0.2.982: IllegalStateException here): the shown rows
      // went out of step with Telegram's order (the Storage row among the chats shifts the places). The chat is found by its
      // id; not shown at all — the change waits for the rows check, which redraws the list from its data
      int found = indexOfChat(chat.id);
      org.thunderdog.challegram.Tgx101Diag.mark("chat list: update of " + chat.id + " expected at row " + chatIndex + (found != -1 ? ", found at " + found : ", not shown"));
      if (found == -1) {
        tgx101Op("update " + chat.id + " missed");
        if (attachedToRecyclers != null && attachedToRecyclers.size() == 1) tgx101ScheduleCheck(attachedToRecyclers.get(0), 200);
        return 0;
      }
      chatIndex = found;
      parsedChat = chats.get(found);
    }
    parsedChat.updateChatPosition(chat.id, changeInfo.position, changeInfo.sourceChanged(), changeInfo.pinStateChanged());
    tgx101PlaceStorage();
    return changeInfo.metadataChanged() ? ORDER_INVALIDATE_DECORATIONS : 0;
  }

  public int updateChatPhoto (long chatId, TdApi.ChatPhotoInfo photo) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateChatPhoto(chatId, photo)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public int updateChatSettings (long chatId, final TdApi.ChatNotificationSettings settings) {
    int index = indexOfChat(chatId);
    if (index != -1 && chats.get(index).updateChatSettings(chatId, settings)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public void updateNotificationSettings (TdApi.NotificationSettingsScope scope, TdApi.ScopeNotificationSettings settings) {

  }

  public int updateSecretChat (TdApi.SecretChat secretChat) {
    int index = indexOfSecretChat(secretChat.id);
    if (index != -1 && chats.get(index).updateSecretChat(secretChat)) {
      return getItemPositionByChatIndex(index);
    }
    return -1;
  }

  public void updateRelativeDate () {
    for (TGChat chat : chats) {
      chat.updateDate();
    }
  }

  public void updateLocale (boolean forceText) {
    for (TGChat chat : chats) {
      chat.updateLocale(forceText);
    }
  }

  public TGChat getLastChat () {
    return chats.size() > 0 ? chats.get(chats.size() - 1) : null;
  }

  // Adapter state

  private void notifyChatAppeared (int fromPosition, int toPosition) {
    int firstItem = layoutManager.findFirstVisibleItemPosition();
    int offset;
    if (firstItem != -1) {
      View v = layoutManager.findViewByPosition(firstItem);
      offset = v != null ? layoutManager.getDecoratedTop(v) : 0;
    } else {
      offset = 0;
    }
    if (fromPosition == -1) {
      tgx101NotifyInserted(toPosition);
    } else {
      tgx101NotifyMoved(fromPosition, toPosition);
    }
    if (firstItem != -1) {
      layoutManager.scrollToPositionWithOffset(firstItem, offset);
    }
  }

  public void notifyAllChanged () {
    tgx101NotifyRangeChanged(0, getItemCount());
  }

  public void notifyLastItemChanged () {
    int itemCount = getItemCount();
    if (itemCount > 0) {
      tgx101NotifyChanged(itemCount - 1);
    }
  }

  // TGx101 (user 2026-10-10 logs: 12:39 3.3 s freeze, 21:30 5.5 s → «not responding»): a folder page that isn't on screen
  // gets no layout, so every chat move / change of its list piled up in RecyclerView's queue (thousands), and the swipe
  // to it processed them one by one on the main thread. Past a few dozen queued changes the list is refreshed once
  // instead; the queue is dropped at that refresh.
  private static final int TGX101_MAX_QUEUED_CHANGES = 40;
  private int tgx101Queued;
  private boolean tgx101FullRefreshQueued;

  // TGx101 (a user's screenshot 2026-11-08 23:45, many busy groups: one chat stood three times in a row, same text and
  // counter): a chat can't be twice in the data (addChat would throw), so rows on screen went out of step with it. After
  // changes the shown rows are checked against the data; any chat shown twice or in the wrong place is told (with the
  // last changes of the list) and the list is redrawn from its data.
  private final String[] tgx101Ops = new String[24];
  private int tgx101OpAt, tgx101Heals;
  private boolean tgx101CheckPosted;
  private final Runnable tgx101Check = this::tgx101CheckRows;

  private void tgx101Op (String op) {
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      tgx101Ops[tgx101OpAt++ % tgx101Ops.length] = android.os.SystemClock.uptimeMillis() % 100000 + " " + op;
    }
  }

  private void tgx101ScheduleCheck (RecyclerView recyclerView, long delay) {
    if (!tgx101CheckPosted) {
      tgx101CheckPosted = true;
      recyclerView.postDelayed(tgx101Check, delay);
    }
  }

  private void tgx101CheckRows () {
    tgx101CheckPosted = false;
    RecyclerView rv = attachedToRecyclers != null && attachedToRecyclers.size() == 1 ? attachedToRecyclers.get(0) : null;
    if (rv == null || !rv.isAttachedToWindow()) return;
    if (rv.isComputingLayout() || rv.hasPendingAdapterUpdates() || (rv.getItemAnimator() != null && rv.getItemAnimator().isRunning())) {
      tgx101ScheduleCheck(rv, 250); // still moving: look once it settles
      return;
    }
    StringBuilder problem = null;
    java.util.HashMap<Long, Integer> shown = new java.util.HashMap<>();
    for (int i = 0; i < rv.getChildCount(); i++) {
      View child = rv.getChildAt(i);
      if (!(child instanceof ChatView)) continue;
      RecyclerView.ViewHolder holder = rv.getChildViewHolder(child);
      int position = holder != null ? holder.getAdapterPosition() : RecyclerView.NO_POSITION;
      if (position == RecyclerView.NO_POSITION) continue;
      long id = ((ChatView) child).getChatId();
      if (id == 0) continue;
      TGChat expected = getChatByItemPosition(position);
      Integer before = shown.put(id, position);
      if (before != null || expected == null || expected.getChatId() != id) {
        if (problem == null) problem = new StringBuilder();
        problem.append(" | chat ").append(id).append(" shown at ").append(position)
          .append(before != null ? " and at " + before : "")
          .append(expected == null ? ", there the data has nothing" : expected.getChatId() != id ? ", there the data has " + expected.getChatId() : "");
      }
    }
    if (problem == null) return;
    int dataDuplicates = 0;
    java.util.HashSet<Long> ids = new java.util.HashSet<>();
    for (TGChat chat : chats) if (chat.getChatId() != 0 && !ids.add(chat.getChatId())) dataDuplicates++;
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      StringBuilder ops = new StringBuilder();
      for (int i = 0; i < tgx101Ops.length; i++) {
        String op = tgx101Ops[(tgx101OpAt + i) % tgx101Ops.length];
        if (op != null) ops.append("\n    ").append(op);
      }
      org.thunderdog.challegram.Tgx101Diag.mark("chat list: rows out of step with the data" + problem + " — the data has " + chats.size() + " rows, " +
        dataDuplicates + " doubles; redrawn (" + (++tgx101Heals) + " time). Last changes:" + ops);
    }
    notifyDataSetChanged();
  }

  /**
   * TGx101 (log 2026-11-10 09:06, «аномальное поведение папок при переключении»): the list has been laid out — the full
   * refresh queued by {@link #tgx101Coalesce()} is done. Its mark used to be dropped only by the next change and only if
   * the list had nothing pending then; a folder's list nearly always has some other change pending (a counter, a photo
   * told straight to it), so the mark stayed on for hours and every later move of a channel was thrown away — the rows
   * on screen stood in the old order until the check redrew them, right while switching to that folder.
   */
  public void tgx101LaidOut () {
    if (tgx101FullRefreshQueued || tgx101Queued != 0) {
      tgx101Queued = 0;
      tgx101FullRefreshQueued = false;
    }
  }

  private boolean tgx101Coalesce () {
    RecyclerView recyclerView = attachedToRecyclers != null && attachedToRecyclers.size() == 1 ? attachedToRecyclers.get(0) : null;
    if (recyclerView == null) {
      return false;
    }
    tgx101ScheduleCheck(recyclerView, 400);
    if (!recyclerView.hasPendingAdapterUpdates()) {
      tgx101Queued = 0; // laid out since: the queue is empty
      tgx101FullRefreshQueued = false;
    }
    if (tgx101FullRefreshQueued) {
      // the whole list is redrawn at the next layout anyway — told again in case that refresh already went (a layout
      // without onLayout), so this change is never dropped (cheap: it only marks the list)
      if (!recyclerView.isComputingLayout()) notifyDataSetChanged();
      return true;
    }
    if (++tgx101Queued > TGX101_MAX_QUEUED_CHANGES && !recyclerView.isComputingLayout()) {
      tgx101FullRefreshQueued = true;
      tgx101Op("full refresh after " + tgx101Queued);
      org.thunderdog.challegram.Tgx101Diag.mark("chat list: " + tgx101Queued + " changes queued without a layout → one full refresh");
      notifyDataSetChanged();
      return true;
    }
    return false;
  }

  private void tgx101NotifyInserted (int position) {
    if (!tgx101Coalesce()) notifyItemInserted(position);
  }

  private void tgx101NotifyRemoved (int position) {
    if (!tgx101Coalesce()) notifyItemRemoved(position);
  }

  private void tgx101NotifyChanged (int position) {
    if (!tgx101Coalesce()) notifyItemChanged(position);
  }

  private void tgx101NotifyRangeInserted (int positionStart, int itemCount) {
    if (!tgx101Coalesce()) notifyItemRangeInserted(positionStart, itemCount);
  }

  /**
   * TGx101 (crash report of 0.2.57, 4PDA/group user 2026-10-19: «Прочитать все» on a folder → «Inconsistency detected. Invalid
   * view holder adapter position», ChatsAdapter): the «N chats» line under the chats exists only while there are chats —
   * when the last one went, only the chat's removal was told (and a «change» of the line that was gone), the list expected
   * one item more than there was. Now the line goes with the last chat
   */
  private void tgx101NotifyRemovedKeepingInfo (int position) {
    if (!hasChats()) {
      tgx101NotifyRangeRemoved(position, 2);
    } else {
      tgx101NotifyRemoved(position);
      tgx101NotifyChanged(getInfoItemPosition());
    }
  }

  private void tgx101NotifyRangeRemoved (int positionStart, int itemCount) {
    if (!tgx101Coalesce()) notifyItemRangeRemoved(positionStart, itemCount);
  }

  private void tgx101NotifyMoved (int fromPosition, int toPosition) {
    if (!tgx101Coalesce()) notifyItemMoved(fromPosition, toPosition);
  }

  private void tgx101NotifyRangeChanged (int positionStart, int itemCount) {
    if (!tgx101Coalesce()) notifyItemRangeChanged(positionStart, itemCount);
  }

  // Search mode

  private ArrayList<RecyclerView> attachedToRecyclers;

  @Override
  public void onAttachedToRecyclerView (@NonNull RecyclerView recyclerView) {
    if (attachedToRecyclers == null) {
      attachedToRecyclers = new ArrayList<>();
    }
    attachedToRecyclers.add(recyclerView);
  }

  @Override
  public void onDetachedFromRecyclerView (@NonNull RecyclerView recyclerView) {
    if (attachedToRecyclers != null) {
      attachedToRecyclers.remove(recyclerView);
    }
  }

  public void invalidateAttachedItemDecorations () {
    if (attachedToRecyclers != null) {
      for (RecyclerView view : attachedToRecyclers) {
        view.invalidateItemDecorations();
      }
    }
  }
}
