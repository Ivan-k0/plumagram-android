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
 * File created on 30/05/2017
 */
package org.thunderdog.challegram.data;

import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.MotionEvent;

import androidx.annotation.DrawableRes;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.PorterDuffColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.PorterDuffPaint;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.widget.FileProgressComponent;

import java.util.concurrent.TimeUnit;

import me.vkryl.core.StringUtils;
import tgx.td.ChatId;
import tgx.td.Td;

public class TGMessageCall extends TGMessage {
  private final TdApi.MessageCall callRaw;

  public TGMessageCall (MessagesManager context, TdApi.Message msg, TdApi.MessageCall call) {
    super(context, msg);
    this.callRaw = call;
  }

  // private Drawable phoneIcon, callIcon;
  private @DrawableRes int callIconId;
  private @PorterDuffColorId int callIconColorId;
  // private String title, subtitle;

  private String trimmedTitle, trimmedSubtitle;
  private boolean needFakeTitle;
  private float titleWidth, subtitleWidth;

  @Override
  protected void buildContent (int maxWidth) {
    this.callIconId = CallItem.getSubtitleIcon(callRaw, isOutgoing());
    this.callIconColorId = CallItem.getSubtitleIconColorId(callRaw);
    boolean isFullSubtitle = useBubbles() || callRaw.duration > 0;
    int titleRes = isFullSubtitle ? TD.getCallName(callRaw, isOutgoing(), true) : isOutgoing() ? R.string.OutgoingCall : R.string.IncomingCall;
    if (callRaw.isVideo) { // (user 2026-12-05, the reference: «Входящий видеозвонок»): a video call says so
      if (titleRes == R.string.OutgoingCall) titleRes = R.string.Tgx101OutgoingVideoCall;
      else if (titleRes == R.string.IncomingCall) titleRes = R.string.Tgx101IncomingVideoCall;
    }
    String title = Lang.getString(titleRes);
    String subtitle = CallItem.getSubtitle(msg, isFullSubtitle, 1);
    if (useBubbles()) {
      StringBuilder b = new StringBuilder();
      b.append(Lang.time(msg.date, TimeUnit.SECONDS));
      if (!StringUtils.isEmpty(subtitle)) {
        b.append(", ");
        b.append(subtitle);
      }
      subtitle = b.toString();
      maxWidth -= (int) (Screen.dp(20f) + Screen.dp(26f) * tgx101Scale() + Screen.dp(6f)); // the icon's room on the right
    } else {
      maxWidth -= Screen.dp(40f) + Screen.dp(11f);
    }
    this.needFakeTitle = Text.needFakeBold(title);
    this.trimmedTitle = TextUtils.ellipsize(title, tgx101TitlePaint(0), maxWidth, TextUtils.TruncateAt.END).toString();
    this.trimmedSubtitle = TextUtils.ellipsize(subtitle, tgx101SubtitlePaint(0), maxWidth - Screen.dp(20f), TextUtils.TruncateAt.END).toString();
    this.titleWidth = U.measureText(trimmedTitle, tgx101TitlePaint(0));
    this.subtitleWidth = U.measureText(trimmedSubtitle, tgx101SubtitlePaint(0));
  }

  // TGx101 (user 2026-11-24, screenshot at a big chat text: «Исходящий звонок» stayed small): the call grows with the
  // chat's text size, as messages do (only up, never smaller than before)
  private static float tgx101Scale () {
    return Math.max(1f, Math.min(2f, org.thunderdog.challegram.unsorted.Settings.instance().getChatFontSize() / org.thunderdog.challegram.unsorted.Settings.CHAT_FONT_SIZE_DEFAULT));
  }

  // (user 2026-12-05 «тонкие и аккуратные», the reference): in bubbles the title is of the regular weight
  private android.text.TextPaint tgx101TitlePaint (int color) {
    // (user 2026-12-14, two screenshots of the same chat «шрифт надо подогнать под Экстеру»): the call's title medium in
    // bubbles too, as there — regular it looked thinner than the messages around it
    return Paints.getMediumTextPaint(15f * tgx101Scale(), color, needFakeTitle);
  }

  private static android.text.TextPaint tgx101SubtitlePaint (int color) {
    return Paints.getRegularTextPaint(13f * tgx101Scale(), color);
  }

  @Override
  protected int getBubbleContentPadding () {
    return xBubblePadding + xBubblePaddingSmall;
  }

  @Override
  protected void drawContent (MessageView view, Canvas c, int startX, int startY, int maxWidth) {
    Drawable callIcon = view.getSparseDrawable(callIconId, ColorId.NONE);
    final float k = tgx101Scale();
    if (useBubbles()) {
      // (user 2026-12-05 «тонкие и аккуратные», the reference): a thin outline icon on the right, the two lines close
      Drawable phoneIcon = view.getSparseDrawable(callRaw.isVideo ? R.drawable.tgx101_o_videocam_24 : R.drawable.tgx101_o_phone_24, ColorId.NONE);
      int colorId = isOutgoingBubble() ? ColorId.bubbleOut_file : ColorId.file;
      float size = Screen.dp(26f) * k, scale = size / phoneIcon.getMinimumWidth();
      float left = startX + getContentWidth() - Screen.dp(6f) - size, top = startY + getContentHeight() / 2f - size / 2f;
      int saved = org.thunderdog.challegram.tool.Views.save(c);
      c.translate(left, top);
      c.scale(scale, scale);
      Drawables.draw(c, phoneIcon, 0, 0, PorterDuffPaint.get(colorId));
      org.thunderdog.challegram.tool.Views.restore(c, saved);
      float titleY = startY + Screen.dp(15f * k), subtitleY = startY + Screen.dp(35f * k);
      c.drawText(trimmedTitle, startX, titleY, tgx101TitlePaint(getTextColor()));
      float iconY = subtitleY - Screen.dp(14f * k) + Screen.dp(callIconId == R.drawable.baseline_call_missed_18 ? .5f : callIconId == R.drawable.baseline_call_made_18 ? -.5f : 0f);
      Drawables.draw(c, callIcon, startX, iconY, PorterDuffPaint.get(callIconColorId));
      c.drawText(trimmedSubtitle, startX + Screen.dp(20f), subtitleY, tgx101SubtitlePaint(getDecentColor()));
      return;
    }
    Drawable phoneIcon = view.getSparseDrawable(callRaw.isVideo ? R.drawable.baseline_videocam_24 : R.drawable.baseline_phone_24, ColorId.NONE);
    int radius = Screen.dp(FileProgressComponent.DEFAULT_FILE_RADIUS);
    c.drawCircle(startX + radius, startY + radius, radius, Paints.fillingPaint(Theme.getColor(ColorId.file)));
    Drawables.draw(c, phoneIcon, startX + radius - phoneIcon.getMinimumWidth() / 2f, startY + radius - phoneIcon.getMinimumHeight() / 2f, Paints.whitePorterDuffPaint());
    startX += radius * 2 + Screen.dp(11f);
    c.drawText(trimmedTitle, startX, startY + Screen.dp(21f * k), tgx101TitlePaint(getTextColor()));
    float iconY = startY + Screen.dp((callIconId == R.drawable.baseline_call_missed_18 ? 27.5f : callIconId == R.drawable.baseline_call_made_18 ? 26.5f : 27f) + 14f * (k - 1f));
    Drawables.draw(c, callIcon, startX, iconY, PorterDuffPaint.get(callIconColorId));
    c.drawText(trimmedSubtitle, startX + Screen.dp(20f), startY + Screen.dp(41f * k), tgx101SubtitlePaint(getDecentColor()));
  }

  private boolean caught;
  private float startX, startY;

  @Override
  public boolean onTouchEvent (MessageView view, MotionEvent e) {
    if (super.onTouchEvent(view, e)) {
      return true;
    }

    float x = e.getX();
    float y = e.getY();

    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        caught = x >= getContentX() && x <= getContentX() + getContentWidth() && y >= getContentY() && y <= getContentY() + getContentHeight();
        startX = x;
        startY = y;
        return caught;
      }
      case MotionEvent.ACTION_CANCEL: {
        if (caught) {
          caught = false;
          return true;
        }
        break;
      }
      case MotionEvent.ACTION_MOVE: {
        if (caught && Math.abs(x - startX) > Screen.getTouchSlop() && Math.abs(y - startY) > Screen.getTouchSlop()) {
          caught = false;
          return true;
        }
        break;
      }
      case MotionEvent.ACTION_UP: {
        if (caught) {
          caught = true;
          long userId;
          if (isOutgoing()) {
            userId = ChatId.toUserId(msg.chatId);
          } else {
            userId = Td.getSenderUserId(msg);
          }
          if (userId == 0) {
            return false;
          }
          performClickSoundFeedback();
          if (callRaw.isVideo) {
            // TGx101 (user 2026-10-07 14:42 «был видеозвонок, а пришёл аудио»): calling back from a video call bubble is a video call
            org.thunderdog.challegram.voip.Tgx101Video.requestVideoCall(userId);
          }
          tdlib.context().calls().makeCall(controller(), userId, null);
          return true;
        }
        break;
      }
    }

    return caught;
  }

  @Override
  protected int getContentWidth () {
    if (useBubbles()) {
      return (int) (Math.max(titleWidth, subtitleWidth + Screen.dp(20f)) + Screen.dp(20f) + Screen.dp(26f) * tgx101Scale() + Screen.dp(6f));
    }
    return (int) Math.max(titleWidth, subtitleWidth + Screen.dp(20f)) + Screen.dp(40f) + Screen.dp(11f);
  }

  @Override
  protected int getContentHeight () {
    return useBubbles() ? Math.round(Screen.dp(40f) * tgx101Scale()) : Math.max(Screen.dp(FileProgressComponent.DEFAULT_FILE_RADIUS) * 2, Math.round(Screen.dp(46f) * tgx101Scale()) - Screen.dp(4f));
  }
}
