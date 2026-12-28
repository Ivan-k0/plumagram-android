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
 * File created on 10/08/2015 at 19:56
 */
package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.view.MotionEvent;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.data.ThreadInfo;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.navigation.ComplexHeaderView;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ThemeDeprecated;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.core.StringUtils;
import tgx.td.ChatId;

public class ChatHeaderView extends ComplexHeaderView {
  public interface Callback {
    void onChatHeaderClick ();
  }

  private Callback callback;

  public ChatHeaderView (Context context, Tdlib tdlib, @Nullable ViewController<?> parent) {
    super(context, tdlib, parent);
    setPhotoOpenDisabled(true);
    setOnClickListener(v -> {
      if (callback != null) {
        callback.onChatHeaderClick();
      }
    });
    setUseDefaultClickListener(true);
    setBackgroundResource(ThemeDeprecated.headerSelector());
    setInnerMargins(Screen.dp(56f), Screen.dp(49f));
  }

  private CharSequence forcedSubtitle;

  public void setForcedSubtitle (CharSequence subtitle) {
    if (!StringUtils.equalsOrBothEmpty(forcedSubtitle, subtitle)) {
      boolean hadForced = !StringUtils.isEmpty(forcedSubtitle);
      this.forcedSubtitle = subtitle;
      setNoStatus(!StringUtils.isEmpty(subtitle));
      if (hasSubtitle()) {
        if (StringUtils.isEmpty(subtitle) && hadForced && tgx101Chat != null && tdlib != null) {
          // TGx101: the forced line goes — the chat's own status comes back at once («3 участника» after selecting)
          setSubtitle(tgx101Thread != null ? tgx101Thread.chatHeaderSubtitle() : tdlib.status().chatStatus(tgx101Chat));
        } else {
          setSubtitle(subtitle);
        }
      } else if (!StringUtils.isEmpty(subtitle)) {
        // TGx101 (user 2026-12-07 «в избранном… пусть отображаются под словом «Избранное»»): a chat without a status line
        // (Saved Messages) gets one for the forced text, and loses it again after
        setSubtitle(subtitle);
        tgx101AddedSubtitle = true;
      }
      if (tgx101AddedSubtitle && StringUtils.isEmpty(subtitle) && hadForced) {
        tgx101AddedSubtitle = false;
        CharSequence own = tgx101Chat != null && tdlib != null ? (tgx101Thread != null ? tgx101Thread.chatHeaderSubtitle() : tdlib.status().chatStatus(tgx101Chat)) : null;
        setSubtitle(StringUtils.isEmpty(own) ? null : own);
      }
    }
  }

  private TdApi.Chat tgx101Chat;
  private ThreadInfo tgx101Thread;
  private boolean tgx101AddedSubtitle;

  public void setCallback (Callback callback) {
    this.callback = callback;
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    setMeasuredDimension(widthMeasureSpec, HeaderView.getSize(scaleFactor != 0f, true));
  }

  @Override
  public void setScaleFactor (float scaleFactor, float fromFactor, float toScaleFactor, boolean byScroll) {
    if (this.scaleFactor != scaleFactor) {
      boolean layout = this.scaleFactor == 0f || scaleFactor == 0f;
      super.setScaleFactor(scaleFactor, fromFactor, toScaleFactor, byScroll);
      if (layout) {
        setEnabled(scaleFactor == 0f);
        requestLayout();
      }
    }
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    return callback != null && super.onTouchEvent(e);
  }

  public void setChat (Tdlib tdlib, TdApi.Chat chat, @Nullable ThreadInfo messageThread) {
    this.tdlib = tdlib;
    this.tgx101Chat = chat;
    this.tgx101Thread = messageThread;

    if (chat == null) {
      setText("Debug controller", "nobody should find this view");
      return;
    }

    getAvatarReceiver().requestChat(tdlib, chat.id, AvatarReceiver.Options.FULL_SIZE);
    setTgx101PeekChatId(chat.id); // TGx101 «Не подглядывай!»
    setShowVerify(tdlib.chatVerified(chat));
    setShowScam(tdlib.chatScam(chat));
    setShowFake(tdlib.chatFake(chat));
    setShowMute(tdlib.chatNeedsMuteIcon(chat));
    setShowLock(ChatId.isSecret(chat.id));
    if (messageThread != null) {
      setEmojiStatus(null);
      setText(messageThread.chatHeaderTitle(), !StringUtils.isEmpty(forcedSubtitle) ? forcedSubtitle : messageThread.chatHeaderSubtitle());
      setExpandedSubtitle(null);
      setUseRedHighlight(false);
      attachChatStatus(messageThread.getChatId(), messageThread.getMessageTopicId());
    } else {
      setEmojiStatus(tdlib.isSelfChat(chat) ? null : tdlib.chatUser(chat));
      setText(tdlib.chatTitle(chat), !StringUtils.isEmpty(forcedSubtitle) ? forcedSubtitle : tdlib.status().chatStatus(chat));
      setExpandedSubtitle(tdlib.status().chatStatusExpanded(chat));
      setUseRedHighlight(tdlib.isRedTeam(chat.id));
      attachChatStatus(chat.id, null);
    }
  }

  /** (user 2026-12-24 «давай как у них») the supporter's badge in an open chat's header too; a tap there opens the profile as before */
  @Override
  public void setEmojiStatus (TdApi.User user) {
    super.setEmojiStatus(user);
    setTgx101Badge(user != null ? org.thunderdog.challegram.data.Tgx101Badges.of(user.id) : org.thunderdog.challegram.data.Tgx101Badges.NONE, null);
    setTgx101Cake(user != null && tdlib != null && org.thunderdog.challegram.data.Tgx101Birthdays.isToday(tdlib, user.id));
  }

  // Updates (new)

  private Tdlib tdlib;

  public void updateUserStatus (TdApi.Chat chat) {
    if (StringUtils.isEmpty(forcedSubtitle)) {
      CharSequence status = tdlib.status().chatStatus(chat);
      setSubtitle(status);
      org.thunderdog.challegram.Tgx101DiagHooks.onChatHeaderStatus(chat.id, status); // TGx101: diagnostics builds only
      setExpandedSubtitle(tdlib.status().chatStatusExpanded(chat));
    }
  }
}
