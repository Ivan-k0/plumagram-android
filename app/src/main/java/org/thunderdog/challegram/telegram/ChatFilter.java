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
 * File created on 21/12/2019
 */
package org.thunderdog.challegram.telegram;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;

import me.vkryl.core.lambda.Filter;

public interface ChatFilter extends Filter<TdApi.Chat> {
  default int getTotalStringRes () { return R.string.xChats; }
  default int getEmptyStringRes () { return R.string.NoChats; }
  default boolean canFilterMessages () { return false; }
  default int getMessagesStringRes (boolean isArchive) { return R.string.general_Messages; }

  static ChatFilter gamesFilter (Tdlib tdlib) {
    return chat -> chat.type.getConstructor() != TdApi.ChatTypeSecret.CONSTRUCTOR && !tdlib.isChannelChat(chat);
  }

  static ChatFilter groupsInviteFilter (Tdlib tdlib) {
    return new ChatFilter() {
      @Override
      public boolean accept (TdApi.Chat chat) {
        return tdlib.isMultiChat(chat) && tdlib.canInviteUsers(chat);
      }

      @Override
      public int getTotalStringRes () {
        return R.string.xGroups;
      }

      @Override
      public int getEmptyStringRes () {
        return R.string.NoGroupsToShow;
      }
    };
  }

  static ChatFilter groupsFilter (Tdlib tdlib) {
    return new ChatFilter() {
      @Override
      public boolean accept (TdApi.Chat chat) {
        return tdlib.isMultiChat(chat);
      }

      @Override
      public int getTotalStringRes () {
        return R.string.xGroups;
      }

      @Override
      public int getEmptyStringRes () {
        return R.string.NoGroups;
      }

      @Override
      public int getMessagesStringRes(boolean isArchive) {
        return isArchive ? R.string.MessagesArchiveGroups : R.string.MessagesGroups;
      }

      @Override
      public boolean canFilterMessages () {
        return true;
      }
    };
  }

  static ChatFilter channelsFilter (Tdlib tdlib) {
    return new ChatFilter() {
      @Override
      public boolean accept (TdApi.Chat chat) {
        return tdlib.isChannel(chat.id);
      }

      @Override
      public int getTotalStringRes () {
        return R.string.xChannels;
      }

      @Override
      public int getEmptyStringRes () {
        return R.string.NoChannels;
      }

      @Override
      public int getMessagesStringRes(boolean isArchive) {
        return isArchive ? R.string.MessagesArchiveChannels : R.string.MessagesChannels;
      }

      @Override
      public boolean canFilterMessages () {
        return true;
      }
    };
  }

  static ChatFilter privateFilter (Tdlib tdlib) {
    return new ChatFilter() {
      @Override
      public boolean accept (TdApi.Chat chat) {
        return tdlib.isUserChat(chat) && !tdlib.isBotChat(chat);
      }

      @Override
      public int getEmptyStringRes () {
        return R.string.NoPrivateChats;
      }

      @Override
      public int getMessagesStringRes(boolean isArchive) {
        return isArchive ? R.string.MessagesArchivePrivate : R.string.MessagesPrivate;
      }

      @Override
      public boolean canFilterMessages () {
        return true;
      }
    };
  }

  static ChatFilter botsFilter (Tdlib tdlib) {
    return new ChatFilter() {
      @Override
      public boolean accept (TdApi.Chat chat) {
        return tdlib.isBotChat(chat);
      }

      @Override
      public int getTotalStringRes () {
        return R.string.xBots;
      }

      @Override
      public int getEmptyStringRes () {
        return R.string.NoBotsChats;
      }

      @Override
      public int getMessagesStringRes(boolean isArchive) {
        return isArchive ? R.string.MessagesArchiveBots : R.string.MessagesBots;
      }

      @Override
      public boolean canFilterMessages () {
        return true;
      }
    };
  }

  /** TGx101 «Where I'm an admin» (user 2026-12-31, mockup 4): own channels and groups and the ones run together with others */
  static ChatFilter tgx101AdminFilter (Tdlib tdlib) {
    return new ChatFilter() {
      @Override
      public boolean accept (TdApi.Chat chat) {
        return tgx101Role(tdlib, chat.id) != 0;
      }

      @Override
      public int getEmptyStringRes () {
        return R.string.Tgx101AdminChatsEmpty;
      }
    };
  }

  /** 0 — none, otherwise the word: «owner» or «admin» */
  static int tgx101Role (Tdlib tdlib, long chatId) {
    TdApi.ChatMemberStatus status = tdlib.chatStatus(chatId);
    if (status == null) return 0;
    switch (status.getConstructor()) {
      case TdApi.ChatMemberStatusCreator.CONSTRUCTOR: return R.string.message_ownerSign;
      case TdApi.ChatMemberStatusAdministrator.CONSTRUCTOR: return R.string.message_adminSignPlain;
      default: return 0;
    }
  }

  static ChatFilter unreadFilter (Tdlib tdlib) {
    return new ChatFilter() {
      @Override
      public boolean accept (TdApi.Chat chat) {
        return chat.unreadCount > 0 || chat.isMarkedAsUnread;
      }

      @Override
      public int getEmptyStringRes () {
        return R.string.NoUnreadChats;
      }
    };
  }
}
