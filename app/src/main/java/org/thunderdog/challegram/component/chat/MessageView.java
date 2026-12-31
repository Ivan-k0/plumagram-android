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
 * File created on 01/05/2015 at 15:23
 */
package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.ContentPreview;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.data.Tgx101RichMessage;
import org.thunderdog.challegram.data.Tgx101Stars;
import org.thunderdog.challegram.data.TGMessageBotInfo;
import org.thunderdog.challegram.data.TGMessageLocation;
import org.thunderdog.challegram.data.TGMessageSticker;
import org.thunderdog.challegram.data.TGMessageText;
import org.thunderdog.challegram.data.TGWebPage;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.loader.DoubleImageReceiver;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.loader.gif.GifReceiver;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.player.TGPlayerController;
import org.thunderdog.challegram.receiver.RefreshRateLimiter;
import org.thunderdog.challegram.telegram.RightId;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.EditRightsController;
import org.thunderdog.challegram.ui.HashtagChatController;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.DrawableProvider;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextMedia;
import org.thunderdog.challegram.v.MessagesRecyclerView;
import org.thunderdog.challegram.voip.VoIPLogs;
import org.thunderdog.challegram.widget.RootFrameLayout;
import org.thunderdog.challegram.widget.SparseDrawableView;

import java.util.List;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.Destroyable;
import me.vkryl.core.lambda.RunnableData;
import tgx.td.ChatId;
import tgx.td.Td;

public class MessageView extends SparseDrawableView implements org.thunderdog.challegram.Tgx101RedrawWatch.Describable, Destroyable, DrawableProvider, MessagesManager.MessageProvider {
  private static final int FLAG_USE_COMMON_RECEIVER = 1;
  private static final int FLAG_CAUGHT_CLICK = 1 << 1;
  private static final int FLAG_CAUGHT_MESSAGE_TOUCH = 1 << 2;
  private static final int FLAG_WILL_CALL_LONG_PRESS = 1 << 3;
  private static final int FLAG_LONG_PRESSED = 1 << 4;
  private static final int FLAG_DISABLE_MEASURE = 1 << 6;
  private static final int FLAG_USE_COMPLEX_RECEIVER = 1 << 7;
  private static final int FLAG_IGNORE_PARENT_ON_MEASURE = 1 << 8;

  private @Nullable TGMessage msg;

  private int flags;

  private final AvatarReceiver avatarReceiver;
  private final AvatarReceiver tgx101FwdAvatar; // the small photo by a forward's name
  private final GifReceiver gifReceiver;
  private final ComplexReceiver avatarsReceiver;
  private final ComplexReceiver giveawayAvatarsReceiver;
  private final ComplexReceiver reactionAvatarsReceiver;
  private final ComplexReceiver emojiStatusReceiver;
  private final ComplexReceiver reactionsComplexReceiver, textMediaReceiver, replyTextMediaReceiver;
  private final DoubleImageReceiver replyReceiver;
  private final RefreshRateLimiter refreshRateLimiter, highRefreshRateLimiter;
  private ComplexReceiver footerTextMediaReceiver;

  private ImageReceiver contentReceiver;
  private DoubleImageReceiver previewReceiver;
  private ComplexReceiver complexReceiver;
  private MessageViewGroup parentMessageViewGroup;
  private MessagesManager manager;


  public MessageView (Context context) {
    super(context);
    this.refreshRateLimiter = new RefreshRateLimiter(this, Config.MAX_ANIMATED_EMOJI_REFRESH_RATE);
    this.highRefreshRateLimiter = new RefreshRateLimiter(this, 60.0f);
    this.highRefreshRateLimiter.attachOtherRefreshLimiter(refreshRateLimiter);

    avatarReceiver = new AvatarReceiver(this)
      .setUpdateListener(refreshRateLimiter.passThroughUpdateListener());
    avatarsReceiver = new ComplexReceiver(this)
      .setUpdateListener(refreshRateLimiter.passThroughComplexUpdateListener());
    tgx101FwdAvatar = new AvatarReceiver(this)
      .setUpdateListener(refreshRateLimiter.passThroughUpdateListener());
    giveawayAvatarsReceiver = new ComplexReceiver(this)
      .setUpdateListener(refreshRateLimiter.passThroughComplexUpdateListener());
    reactionAvatarsReceiver = new ComplexReceiver(this)
      .setUpdateListener(refreshRateLimiter.passThroughComplexUpdateListener());
    gifReceiver = new GifReceiver(this)
      .setUpdateListener(refreshRateLimiter.passThroughUpdateListener());
    reactionsComplexReceiver = new ComplexReceiver()
      .setUpdateListener(highRefreshRateLimiter);
    textMediaReceiver = new ComplexReceiver()
      .setUpdateListener(refreshRateLimiter);
    emojiStatusReceiver = new ComplexReceiver()
      .setUpdateListener(refreshRateLimiter);
    replyTextMediaReceiver = new ComplexReceiver()
      .setUpdateListener(refreshRateLimiter);
    //noinspection ContantConditions
    replyReceiver = new DoubleImageReceiver(this, Config.USE_SCALED_ROUNDINGS ? Screen.dp(Theme.getImageRadius()) : 0)
      .setUpdateListener(refreshRateLimiter);

    setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    if (Config.HARDWARE_MESSAGE_LAYER) {
      Views.setLayerType(this, LAYER_TYPE_HARDWARE);
    }
  }

  public void setManager (MessagesManager manager) {
    this.manager = manager;
  }

  public void setParentMessageViewGroup (MessageViewGroup parentViewGroup) {
    this.parentMessageViewGroup = parentViewGroup;
  }

  public MessageViewGroup getParentMessageViewGroup () {
    return parentMessageViewGroup;
  }

  public void setCustomMeasureDisabled (boolean disabled) {
    this.flags = BitwiseUtils.setFlag(this.flags, FLAG_DISABLE_MEASURE, disabled);
  }

  public void setParentOnMeasureDisabled (boolean disabled) {
    this.flags = BitwiseUtils.setFlag(this.flags, FLAG_IGNORE_PARENT_ON_MEASURE, disabled);
  }

  @Override
  public void performDestroy () {
    avatarReceiver.destroy();
    tgx101FwdAvatar.destroy();
    avatarsReceiver.performDestroy();
    giveawayAvatarsReceiver.performDestroy();
    reactionAvatarsReceiver.performDestroy();
    replyReceiver.destroy();
    replyTextMediaReceiver.performDestroy();
    gifReceiver.destroy();
    reactionsComplexReceiver.performDestroy();
    textMediaReceiver.performDestroy();
    emojiStatusReceiver.performDestroy();
    if (contentReceiver != null) {
      contentReceiver.destroy();
    }
    if (previewReceiver != null) {
      previewReceiver.destroy();
    }
    if (complexReceiver != null) {
      complexReceiver.performDestroy();
    }
    if (msg != null) {
      msg.onDestroy();
    }
  }

  public void setUseReceivers () {
    contentReceiver = new ImageReceiver(this, 1);
    contentReceiver.setRadius(0);
    previewReceiver = new DoubleImageReceiver(this, 1);
    previewReceiver.setRadius(0);
    flags |= FLAG_USE_COMMON_RECEIVER;
  }

  public void setUseComplexReceiver () {
    complexReceiver = new ComplexReceiver(this)
      .setUpdateListener(refreshRateLimiter.passThroughComplexUpdateListener());
    flags |= FLAG_USE_COMPLEX_RECEIVER;
  }

  @Override
  public void invalidate () {
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) tgx101NoteInvalidator();
    super.invalidate();
    if (msg != null) {
      if (msg.needViewGroup()) {
        msg.invalidateOverlay();
      }
      msg.invalidateStickyElements();
    }
  }

  @Override
  public void invalidate (int l, int t, int r, int b) {
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) tgx101NoteInvalidator();
    super.invalidate(l, t, r, b);
    if (msg != null) {
      if (msg.needViewGroup()) {
        msg.invalidateOverlay();
      }
      msg.invalidateStickyElements();
    }
  }

  public void invalidateTextMediaReceiver (@NonNull TGMessage msg, Text text, @Nullable TextMedia textMedia) {
    invalidateTextMediaReceiver(msg, text, textMedia, textMediaReceiver);
  }

  public void invalidateEmojiStatusReceiver (@NonNull TGMessage msg, Text text, @Nullable TextMedia textMedia) {
    invalidateTextMediaReceiver(msg, text, textMedia, emojiStatusReceiver);
  }

  public void invalidateReplyTextMediaReceiver (@NonNull TGMessage msg, @NonNull Text text, @Nullable TextMedia textMedia) {
    invalidateTextMediaReceiver(msg, text, textMedia, replyTextMediaReceiver);
  }

  public void invalidateFooterTextMediaReceiver (@NonNull TGMessage msg, @NonNull Text text, @Nullable TextMedia textMedia) {
    invalidateTextMediaReceiver(msg, text, textMedia, getFooterTextMediaReceiver(true));
  }

  private void invalidateTextMediaReceiver (@NonNull TGMessage msg, @NonNull Text text, @Nullable TextMedia textMedia, @NonNull ComplexReceiver receiver) {
    if (this.msg == msg) {
      if (!text.invalidateMediaContent(receiver, textMedia)) {
        msg.requestTextMedia(receiver);
      }
    }
  }

  public void invalidateReplyReceiver (long chatId, long messageId) {
    if (msg != null && msg.getChatId() == chatId && msg.getId() == messageId) {
      msg.requestReply(replyReceiver, replyTextMediaReceiver);
    }
  }

  public void invalidateReplyReceiver () {
    if (msg != null) {
      msg.requestReply(replyReceiver, replyTextMediaReceiver);
    }
  }

  private void checkLegacyComponents (MessageView view) {
    if (msg != null) {
      msg.layoutAvatar(view, avatarReceiver);
      msg.requestReply(replyReceiver, replyTextMediaReceiver);
    }
  }

  // TGx101 (vivo and emulator 2026-12-20 07:43, «redraw: 96 frames in 3000 ms, dirty: MessageView ×91» in a chat at rest):
  // which message is drawn again and who asks for it — sampled once a second, in the diagnostics builds only
  private long tgx101InvalidatorAt;
  private String tgx101Invalidator;

  private void tgx101NoteInvalidator () {
    long now = android.os.SystemClock.uptimeMillis();
    if (now - tgx101InvalidatorAt < 1000) return;
    tgx101InvalidatorAt = now;
    StackTraceElement[] st = new Throwable().getStackTrace();
    StringBuilder b = new StringBuilder();
    for (int i = 1, n = 0; i < st.length && n < 6; i++, n++) {
      if (b.length() > 0) b.append(" < ");
      String cls = st[i].getClassName();
      b.append(cls.substring(cls.lastIndexOf('.') + 1)).append('.').append(st[i].getMethodName()).append(':').append(st[i].getLineNumber());
    }
    tgx101Invalidator = b.toString();
  }

  @Override
  public String tgx101Describe () {
    TGMessage m = msg;
    return (m != null ? m.getClass().getSimpleName() + " " + m.getId() : "no message") + ", invalidated by " + tgx101Invalidator;
  }

  // message

  @Override
  public TGMessage getMessage () {
    return msg;
  }

  public final long getMessageId () {
    return msg != null ? msg.getId() : 0;
  }

  public final int getCurrentHeight () {
    return msg != null ? msg.getHeight() : 0;
  }

  public void setMessage (TGMessage message) {
    int desiredHeight = message.getHeight();
    int currentHeight = getCurrentHeight();

    if (this.msg != null) {
      this.msg.onDetachedFromView(this);
    }

    if (this.msg == null || getMeasuredHeight() != desiredHeight || currentHeight != desiredHeight) {
      this.msg = message;
      if ((flags & FLAG_DISABLE_MEASURE) == 0) {
        requestLayout();
      }
    } else if (this.msg.getHeaderPadding() != message.getHeaderPadding()) {
      this.msg = message;
      checkLegacyComponents(this);
    } else {
      this.msg = message;
    }

    message.resetTransformState();
    message.requestAvatar(avatarReceiver);
    message.tgx101RequestForwardAvatar(tgx101FwdAvatar);
    message.requestReactions(reactionsComplexReceiver);
    message.requestCommentsResources(avatarsReceiver, false);
    message.requestGiveawayAvatars(giveawayAvatarsReceiver, false);
    message.requestReactionsResources(reactionAvatarsReceiver, false);
    message.requestAllTextMedia(this);

    if ((flags & FLAG_USE_COMMON_RECEIVER) != 0) {
      previewReceiver.setRadius(message.getImageContentRadius(true));
      message.requestPreview(previewReceiver);
      if (message.needGifReceiver()) {
        contentReceiver.requestFile(null);
        message.requestGif(gifReceiver);
      } else {
        gifReceiver.requestFile(null);
        contentReceiver.setRadius(message.getImageContentRadius(false));
        message.requestImage(contentReceiver);
      }
    }

    if ((flags & FLAG_USE_COMPLEX_RECEIVER) != 0) {
      message.requestMediaContent(complexReceiver, false, -1);
    }

    if (this.msg != null) {
      msg.onAttachedToView(this);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && manager.useBubbles()) {
        invalidateOutline();
      }
    }
  }

  public void invalidatePreviewReceiver (long chatId, long messageId) {
    if (msg != null && chatId == msg.getChatId() && messageId == msg.getId() && previewReceiver != null) {
      msg.requestPreview(previewReceiver);
    }
  }

  @NonNull
  public ComplexReceiver getTextMediaReceiver () {
    return textMediaReceiver;
  }

  public ComplexReceiver getEmojiStatusReceiver () {
    return emojiStatusReceiver;
  }

  public void invalidateContentReceiver (long chatId, long messageId, int arg) {
    if (msg != null && chatId == msg.getChatId()) {
      if ((flags & FLAG_USE_COMPLEX_RECEIVER) != 0) {
        if (msg.isDescendantOrSelf(messageId)) {
          msg.requestMediaContent(complexReceiver, true, arg);
          msg.requestTextMedia(textMediaReceiver);
          msg.requestAuthorTextMedia(emojiStatusReceiver);
        }
      } else if (messageId == msg.getId()) {
        if (gifReceiver != null && msg.needGifReceiver()) {
          msg.requestGif(gifReceiver);
        }
        if (msg.needImageReceiver()) {
          if (contentReceiver != null) {
            msg.requestImage(contentReceiver);
          }
          if (previewReceiver != null && previewReceiver.isEmpty()) {
            msg.requestPreview(previewReceiver);
          }
        }
        msg.requestTextMedia(textMediaReceiver);
        msg.requestAuthorTextMedia(emojiStatusReceiver);
        if ((flags & FLAG_DISABLE_MEASURE) != 0 && getParent() instanceof MessageViewGroup) {
          ((MessageViewGroup) getParent()).invalidateContent(msg);
        }
      }
    }
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    if ((flags & FLAG_DISABLE_MEASURE) != 0) {
      super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    } else {
      int width = BitwiseUtils.hasFlag(flags, FLAG_IGNORE_PARENT_ON_MEASURE) ?
        MeasureSpec.getSize(widthMeasureSpec) :
        ((View) getParent()).getMeasuredWidth();
      if (msg != null) {
        msg.buildLayout(width);
      }
      setMeasuredDimension(widthMeasureSpec, MeasureSpec.makeMeasureSpec(getCurrentHeight(), MeasureSpec.EXACTLY));
    }
    checkLegacyComponents(this);
  }

  public final @Nullable MessagesRecyclerView findParentRecyclerView () {
    ViewParent parent = getParent();
    while (parent != null) {
      if (parent instanceof MessagesRecyclerView) {
        return ((MessagesRecyclerView) parent);
      }
      parent = parent.getParent();
    }
    return null;
  }

  public final View findTargetView () {
    View target = this;
    ViewParent parent = target.getParent();
    while (parent != null) {
      if (parent instanceof MessagesRecyclerView) {
        return target;
      }
      target = (View) parent;
      parent = parent.getParent();
    }
    return this;
  }

  @Override
  public void onDraw (Canvas c) {
    float appear = msg.tgx101AppearProgress();
    if (appear < 1f) {
      // TGx101 (user 2026-10-24 «выезд снизу»): a message just sent comes up from below and fades in
      float e = TGX101_APPEAR_CURVE.getInterpolation(appear);
      //noinspection deprecation — the flags form works on every Android
      int save = c.saveLayerAlpha(0, 0, getWidth(), getHeight(), (int) (255 * Math.min(1f, e * 1.5f)), Canvas.ALL_SAVE_FLAG);
      c.translate(0, (1f - e) * Math.min(getHeight(), Screen.dp(40f)));
      msg.draw(this, c, avatarReceiver, replyReceiver, replyTextMediaReceiver, previewReceiver, contentReceiver, gifReceiver, complexReceiver);
      c.restoreToCount(save);
      postInvalidateOnAnimation();
      return;
    }
    msg.draw(this, c, avatarReceiver, replyReceiver, replyTextMediaReceiver, previewReceiver, contentReceiver, gifReceiver, complexReceiver);
  }

  private static final android.view.animation.Interpolator TGX101_APPEAR_CURVE = org.thunderdog.challegram.ui.MessagesController.tgx101RevealCurve();

  public AvatarReceiver getAvatarReceiver () {
    return avatarReceiver;
  }

  public AvatarReceiver tgx101ForwardAvatarReceiver () {
    return tgx101FwdAvatar;
  }

  public ComplexReceiver getAvatarsReceiver () {
    return avatarsReceiver;
  }

  public ComplexReceiver getGiveawayAvatarsReceiver () {
    return giveawayAvatarsReceiver;
  }

  public ComplexReceiver getReactionAvatarsReceiver () {
    return reactionAvatarsReceiver;
  }

  public ImageReceiver getContentReceiver () {
    return contentReceiver;
  }

  public Receiver getAnyReceiver () {
    return contentReceiver != null ? contentReceiver : gifReceiver;
  }

  public GifReceiver getGifReceiver () {
    return gifReceiver;
  }

  public ComplexReceiver getComplexReceiver () {
    return complexReceiver;
  }

  public ComplexReceiver getReactionsComplexReceiver () {
    return reactionsComplexReceiver;
  }

  public DoubleImageReceiver getPreviewReceiver () {
    return previewReceiver;
  }

  public ComplexReceiver getFooterTextMediaReceiver (boolean force) {
    if (footerTextMediaReceiver == null) {
      footerTextMediaReceiver = new ComplexReceiver()
        .setUpdateListener(refreshRateLimiter);
      if (isAttached) {
        footerTextMediaReceiver.attach();
      } else {
        footerTextMediaReceiver.detach();
      }
    }
    return footerTextMediaReceiver;
  }

  private boolean isAttached = true;

  public void onAttachedToRecyclerView () {
    getMessage().checkHighlightedText();
    if (!isAttached) {
      isAttached = true;
      avatarReceiver.attach();
      tgx101FwdAvatar.attach();
      avatarsReceiver.attach();
      giveawayAvatarsReceiver.attach();
      reactionAvatarsReceiver.attach();
      gifReceiver.attach();
      reactionsComplexReceiver.attach();
      textMediaReceiver.attach();
      emojiStatusReceiver.attach();
      replyReceiver.attach();
      replyTextMediaReceiver.attach();
      if ((flags & FLAG_USE_COMMON_RECEIVER) != 0) {
        contentReceiver.attach();
        previewReceiver.attach();
      }
      if ((flags & FLAG_USE_COMPLEX_RECEIVER) != 0) {
        complexReceiver.attach();
      }
    }
  }

  public void onDetachedFromRecyclerView () {
    if (isAttached) {
      isAttached = false;
      avatarReceiver.detach();
      tgx101FwdAvatar.detach();
      avatarsReceiver.detach();
      giveawayAvatarsReceiver.detach();
      reactionAvatarsReceiver.detach();
      gifReceiver.detach();
      reactionsComplexReceiver.detach();
      textMediaReceiver.detach();
      emojiStatusReceiver.detach();
      replyReceiver.detach();
      replyTextMediaReceiver.detach();
      if ((flags & FLAG_USE_COMMON_RECEIVER) != 0) {
        contentReceiver.detach();
        previewReceiver.detach();
      }
      if ((flags & FLAG_USE_COMPLEX_RECEIVER) != 0) {
        complexReceiver.detach();
      }
    }
  }

  public boolean isAttached () {
    return isAttached;
  }

  private float touchX, touchY;

  private static void selectMessage (MessagesController m, TGMessage msg, float touchX, float touchY) {
    long messageId = msg.findMessageIdUnder(touchX, touchY);
    if (messageId == 0) {
      m.selectAllMessages(msg, touchX, touchY);
    } else {
      m.selectMessage(messageId, msg, touchX, touchY);
    }
  }

  /** TGx101: a tap that a block of the message took, waiting for a sideways drag, and doesn't need */
  public void tgx101ClickAt (float x, float y) {
    if (onMessageClick(x, y)) ViewUtils.onClick(this);
  }

  private boolean onMessageClick (float x, float y) {
    if (msg == null /*|| msg instanceof TGMessageBotInfo*/) {
      return false;
    }
    if (getParent() instanceof org.thunderdog.challegram.v.MessagesRecyclerView && ((org.thunderdog.challegram.v.MessagesRecyclerView) getParent()).tgx101StoppedFling()) {
      return true; // TGx101: the tap that stopped scrolling is not a tap on the message
    }
    MessagesController m = msg.messagesController();
    if (!m.isFocused() && !m.getParentOrSelf().isFocused()) {
      return false;
    }

    NavigationController n = m.getParentOrSelf().navigationController();

    if (n == null || n.isAnimating() || n.getHeaderView().isAnimating()) {
      return false;
    }

    if (m.inSelectMode()) {
      if (msg.canBeSelected()) {
        selectMessage(m, msg, touchX, touchY);
        return true;
      }
      return false;
    }

    if (m.inPreviewSearchMode() && !(m.arePinnedMessages() && msg.useBubbles())) { // TGx101: pinned bubbles act as in the chat — their «→» goes to one
      m.openPreviewMessage(msg);
      return true;
    }

    if (msg.onMessageClick(this, m)) {
      return true;
    }

    // TGx101 (user 2026-10-06): with «Долгое нажатие: меню» (iOS mode) the long press opens the menu, so a single tap
    // doesn't duplicate it; failed messages keep the tap (their long press doesn't open the menu)
    final boolean tapMenu = !Settings.instance().tgx101LongPressMenu() || msg.isNotSent() || msg.isEventLog();

    /*if (ChatId.isMultiChat(msg.getChatId()) && !msg.isChannel()) {
      TdApi.ChatMemberStatus myStatus = msg.tdlib().chatStatus(msg.getChatId());
      if (myStatus != null && TD.isAdmin(myStatus)) {
        AtomicBoolean done = new AtomicBoolean(false);
        msg.tdlib().client().send(new TdApi.GetChatMember(msg.getChatId(), msg.getMessage().senderId), response -> {
          TdApi.ChatMemberStatus otherStatus = (response.getConstructor() == TdApi.ChatMember.CONSTRUCTOR) ? ((TdApi.ChatMember) response).status : null;
          msg.tdlib().ui().post(() -> {
            if (!msg.isDestroyed()) {
              onMessageClickImpl(x, y, otherStatus);
            }
          });
        });
        return true;
      }
    }*/
    // TGx101: double tap sets reaction №1; the menu opens after the double-tap timeout (only when the option is on)
    // TGx101: canBeReacted() is false until the menu has loaded the message's reactions, so it's not checked here
    // TGx101 (user 2026-10-11): the double tap can also translate, save to Saved Messages or delete for everyone
    final int doubleTapAction = Settings.instance().tgx101DoubleTapAction();
    if (doubleTapAction != Settings.DOUBLE_TAP_OFF && msg.tgx101CanDoubleTap(doubleTapAction)) {
      if (doubleTapArmed) {
        doubleTapArmed = false;
        return msg.tgx101OnDoubleTap(doubleTapAction) || (tapMenu && onMessageClickImpl(x, y, null));
      }
      if (pendingMenuTap != null) {
        pendingMenuTap.cancel();
      }
      final TGMessage tappedMessage = msg;
      if (doubleTapAction == Settings.DOUBLE_TAP_REACTION) {
        tappedMessage.tgx101PrefetchAvailableReactions(); // arrives during the double-tap wait
      }
      if (tapMenu && !msg.isEventLog() && msg.messagesController() != null && !msg.messagesController().inPreviewSearchMode()) {
        tappedMessage.tgx101PrefetchMenu(); // what the menu needs, asked for while the second tap is awaited
      }
      final boolean quickMenu = tapMenu && !Settings.instance().tgx101TapSelects() && Settings.instance().useTgx101MessageMenu();
      pendingMenuMessage = tappedMessage;
      pendingMenuTap = new CancellableRunnable() {
        @Override
        public void act () {
          pendingMenuTap = null;
          pendingMenuMessage = null;
          if (msg == tappedMessage && !msg.isDestroyed()) {
            if (quickMenu) {
              org.thunderdog.challegram.ui.Tgx101MessageMenu.tgx101ExpectLateSecondTap(tgx101MenuTapAt, () -> {
                if (!tappedMessage.isDestroyed()) tappedMessage.tgx101OnDoubleTap(doubleTapAction);
              });
            }
            tgx101Tap(x, y, tapMenu);
          }
        }
      };
      // (user 2026-10-28 «время открытия меню у нас и в экстере», video 14:04: the menu itself opens as fast, but it came
      // ~360 ms after the tap — the whole 300 ms system double-tap window was waited first). Real double taps on the
      // user's phone come 130–165 ms apart (diagnostics log): 200 ms is enough and the menu is ~100 ms sooner
      // (user 2026-12-16 «касание тоже исправляй», video with the touch screen's own times: the menu stood ~0.23 s after the
      // finger left, 200 ms of it the wait): 170 ms — the user's double taps start 130–165 ms after the first finger left;
      // each real one is written to the journal with its gap, to check the window against
      tgx101MenuTapAt = android.os.SystemClock.uptimeMillis();
      postDelayed(pendingMenuTap, Math.min(quickMenu ? TGX101_MENU_WAIT : TGX101_DOUBLE_TAP_WINDOW, android.view.ViewConfiguration.getDoubleTapTimeout()));
      return true;
    }
    return tgx101Tap(x, y, tapMenu);
  }

  /** A single tap: the menu, or — with «Tap selects the message» (the long press opens the menu) — the selection */
  private boolean tgx101Tap (float x, float y, boolean tapMenu) {
    MessagesController mc = msg.messagesController();
    if (Settings.instance().tgx101TapSelects() && mc != null && !mc.inSelectMode() && !msg.isNotSent() && !msg.isEventLog() && msg.canBeSelected()) {
      selectMessage(mc, msg, x, y);
      return true;
    }
    return tapMenu && onMessageClickImpl(x, y, null);
  }

  private static final long TGX101_DOUBLE_TAP_WINDOW = 170;
  private static final long TGX101_MENU_WAIT = 120; // a slower second tap is caught over the menu: Tgx101MessageMenu.tgx101LateSecondTap
  private long tgx101MenuTapAt;
  private boolean doubleTapArmed;
  private CancellableRunnable pendingMenuTap;
  private TGMessage pendingMenuMessage;

  private boolean onMessageClickImpl (float x, float y, @Nullable TdApi.ChatMember sender) {
    MessagesController m = msg.messagesController();
    boolean isSent = !msg.isNotSent();

    if (msg.isEventLog()) {
      msg.checkTranslatableText(() -> showEventLogOptions(m, msg));
      return true;
    }

    msg.tgx101MenuChildId = msg.findMessageIdUnder(x, y);
    IntList ids = new IntList(6);
    IntList icons = new IntList(6);
    StringList strings = new StringList(6);
    Object tag = fillMessageOptions(m, msg, sender, ids, icons, strings, false);
    if (!ids.isEmpty()) {
      msg.checkTranslatableText(() -> {
        ids.clear();
        icons.clear();
        StringList strings2 = new StringList(6);
        Object tag2 = fillMessageOptions(m, msg, sender, ids, icons, strings2, false);
        m.showMessageOptions(msg, ids.get(), strings2.get(), icons.get(), tag2, sender, false);
      });

      return true;
    }
    return false;
  }

  public static Object fillMessageOptions (MessagesController m, TGMessage msg, @Nullable TdApi.ChatMember sender, IntList ids, IntList icons, StringList strings, boolean isMore) {
    TdApi.Message newestMessage = msg.getNewestMessage();
    TdApi.MessageContent content = newestMessage.content;
    int messageCount = msg.getMessageCount();
    boolean isSent = !msg.isNotSent();
    Object tag = null;

    // Promotion

    if (msg.isSponsoredMessage()) {
      ids.append(R.id.btn_messageCopy);
      strings.append(R.string.Copy);
      icons.append(R.drawable.baseline_content_copy_24);

      if (msg.isTranslated()) {
        ids.append(R.id.btn_chatTranslateOff);
        strings.append(R.string.TranslateOff);
        icons.append(R.drawable.baseline_translate_off_24);
      } else if (!isMore && msg.isTranslatable() && msg.translationStyleMode() != Settings.TRANSLATE_MODE_NONE) {
        ids.append(R.id.btn_chatTranslate);
        strings.append(R.string.Translate);
        icons.append(R.drawable.baseline_translate_24);
      }
      
      ids.append(R.id.btn_messageSponsorInfo);
      strings.append(R.string.SponsoredInfoMenu);
      icons.append(R.drawable.baseline_info_24);

      if (msg.canBeReported()) {
        ids.append(R.id.btn_messageReport);
        strings.append(R.string.ReportAd);
        icons.append(R.drawable.baseline_report_24);
      }

      return null;
    }

    if (!isMore && msg.messagesController().inOnlyFoundMode()) {
      ids.append(R.id.btn_messageShowInChatSearch);
      strings.append(R.string.MessageShowInChat);
      icons.append(R.drawable.baseline_visibility_24);
    }

    if (!isMore) {
      if (msg.isScheduled() && !msg.isNotSent()) {
        ids.append(R.id.btn_messageSendNow);
        strings.append(R.string.SendNow);
        icons.append(R.drawable.baseline_send_24);

        ids.append(R.id.btn_messageReschedule);
        strings.append(R.string.Reschedule);
        icons.append(R.drawable.baseline_date_range_24);
      }
      if (msg.tgx101CanSendAgain()) {
        ids.append(R.id.btn_messageResend);
        strings.append(R.string.Resend);
        icons.append(R.drawable.baseline_repeat_24);
      }
      if (msg.needMessageButton()) {
        ids.append(R.id.btn_messageShowSource);
        strings.append(R.string.ShowSourceMessage);
        icons.append(R.drawable.baseline_forum_24);
      }
      if (m.getMessageThread() != null && msg.isThreadHeader()) {
        ids.append(R.id.btn_messageShowInChat);
        strings.append(msg.isChannelAutoForward() ? R.string.ShowInDiscussionGroup : R.string.MessageShowInChat);
        icons.append(R.drawable.outline_forum_24);
      }

      //noinspection SwitchIntDef
      switch (content.getConstructor()) {
        case TdApi.MessagePoll.CONSTRUCTOR: {
          TdApi.Poll poll = ((TdApi.MessagePoll) content).poll;
          if (!poll.isClosed) {
            boolean isQuiz = poll.type.getConstructor() == TdApi.PollTypeQuiz.CONSTRUCTOR;
            if (TD.canRetractVote(poll)) {
              ids.append(R.id.btn_messageRetractVote);
              icons.append(isQuiz ? R.drawable.baseline_help_24 : R.drawable.baseline_poll_24);
              strings.append(R.string.RetractVote);
            }
            if (msg.lastMessageProperties().canBeEdited) {
              ids.append(R.id.btn_messagePollStop);
              icons.append(isQuiz ? R.drawable.baseline_help_24 : R.drawable.baseline_poll_24);
              strings.append(isQuiz ? R.string.StopQuiz : R.string.StopPoll);
            }
          }
          break;
        }
        case TdApi.MessageCall.CONSTRUCTOR: {
          ids.append(R.id.btn_messageCall);
          icons.append(R.drawable.baseline_phone_24);
          strings.append(msg.isOutgoing() || ((TdApi.MessageCall) content).duration > 0 ? R.string.CallAgain : R.string.CallBack);
          break;
        }
        case TdApi.MessageContact.CONSTRUCTOR: {
          TdApi.Contact contact = ((TdApi.MessageContact) content).contact;
          if (contact.userId != 0) {
            if (m.tdlib().isSelfUserId(contact.userId)) {
              break;
            }
            TdApi.User user = m.tdlib().cache().user(contact.userId);
            if (user != null && !TD.isContact(user)) {
              ids.append(R.id.btn_messageAddContact);
              icons.append(R.drawable.baseline_person_add_24);
              strings.append(R.string.AddContact);
            }
          }
          ids.append(R.id.btn_messageCallContact);
          icons.append(R.drawable.baseline_phone_24);
          strings.append(R.string.Call);
          break;
        }
        case TdApi.MessageLocation.CONSTRUCTOR: {
          if (((TGMessageLocation) msg).canStopAlive()) {
            ids.append(R.id.btn_messageLiveStop);
            icons.append(R.drawable.baseline_remove_circle_24);
            strings.append(R.string.StopSharingLiveLocation);
          }
          ids.append(R.id.btn_messageDirections);
          icons.append(R.drawable.baseline_directions_24);
          strings.append(R.string.Directions);
          break;
        }
        case TdApi.MessageVenue.CONSTRUCTOR: {
          ids.append(R.id.btn_messageDirections);
          icons.append(R.drawable.baseline_directions_24);
          strings.append(R.string.Directions);

          TdApi.Venue venue = ((TdApi.MessageVenue) content).venue;
          if ("foursquare".equals(venue.provider) && !StringUtils.isEmpty(venue.id)) {
            ids.append(R.id.btn_messageFoursquare);
            icons.append(R.drawable.templarian_baseline_foursquare_24);
            strings.append(R.string.ShowOnFoursquare);
          }
          break;
        }
      }

      if (!msg.isChannel() && !msg.isRepliesChat() && !msg.isThreadHeader() && !Td.equalsTo(msg.getMessageTopicId(), m.getMessageTopicId())) {
        long messageThreadId = Td.messageThreadId(msg.getMessageTopicId());
        boolean canGetMessageThread = msg.canGetMessageThread();
        if (canGetMessageThread && msg.isMessageThreadRoot()) {
          int replyCount = msg.getReplyCount();
          if (replyCount > 0) {
            boolean areComments = msg.isChannelAutoForward();
            strings.append(Lang.plural(areComments ? R.string.ViewXComments : R.string.ViewXReplies, replyCount));
            ids.append(R.id.btn_messageReplies);
            icons.append(R.drawable.outline_forum_24);
          }
        } else if (messageThreadId != 0) {
          TdApi.Message repliedMessage = msg.tdlib().getMessageLocally(msg.getChatId(), messageThreadId);
          if (repliedMessage != null) {
            int replyCount = TD.getReplyCount(repliedMessage.interactionInfo);
            if (replyCount > 1) {
              if (msg.tdlib().isChannelAutoForward(repliedMessage)) {
                strings.append(Lang.plural(R.string.ViewXOtherComments, replyCount - 1));
              } else {
                strings.append(Lang.getString(R.string.ViewInThread));
              }
              ids.append(R.id.btn_messageReplies);
              icons.append(R.drawable.outline_forum_24);
            }
          } else {
            strings.append(Lang.getString(R.string.ViewThread));
            ids.append(R.id.btn_messageReplies);
            icons.append(R.drawable.outline_forum_24);
          }
        }
      }

      if (msg.isChannel() && !Settings.instance().showCommentsButton() && msg.findMessageWithReplyInfo() != null) {
        TdApi.Message withReplies = msg.findMessageWithReplyInfo();
        int replyCount = TD.getReplyCount(withReplies.interactionInfo);
        strings.append(replyCount > 0 ? Lang.plural(R.string.ViewXComments, replyCount) : Lang.getString(R.string.LeaveComment));
        ids.append(R.id.btn_messageReplies);
        icons.append(R.drawable.outline_forum_24);
      }

      if (m.canWriteMessagesOrWaitingForReply() && isSent && msg.canReplyTo()) {
        if (msg.getMessage().content.getConstructor() == TdApi.MessageDice.CONSTRUCTOR && !msg.tdlib().hasRestriction(msg.getMessage().chatId, RightId.SEND_OTHER_MESSAGES)) {
          String emoji = ((TdApi.MessageDice) msg.getMessage().content).emoji;
          ids.append(R.id.btn_messageReplyWithDice);
          if (ContentPreview.EMOJI_DART.textRepresentation.equals(emoji)) {
            strings.append(R.string.SendDart);
          } else if (ContentPreview.EMOJI_DICE.textRepresentation.equals(emoji)) {
            strings.append(R.string.SendDice);
          } else {
            strings.append(R.string.SendUnknownDice);
          }
          icons.append(ContentPreview.EMOJI_DART.textRepresentation.equals(emoji) ? R.drawable.baseline_gps_fixed_24 : R.drawable.baseline_casino_24);
        }

        ids.append(R.id.btn_messageReply);
        strings.append(R.string.Reply);
        icons.append(R.drawable.baseline_reply_24);
      }

      if (msg.canBeForwarded() && isSent) {
        ids.append(R.id.btn_messageShare);
        strings.append(R.string.Share);
        icons.append(R.drawable.baseline_forward_24);
        // TGx101 (user 2026-10-06): «Save» — a copy to Saved Messages, like the swipe action
        if (!m.isSecretChat() && !msg.tdlib().isSelfChat(msg.getChatId())) {
          ids.append(R.id.btn_tgx101SaveFavorite);
          strings.append(R.string.Tgx101SaveFavorite);
          icons.append(R.drawable.baseline_bookmark_24);
        }
      }
      // TGx101 (user 2026-10-17 «из Избранного — сортировать по хранилищу»): a folder, tags, a reaction for it
      if (isSent && msg.tdlib().isSelfChat(msg.getChatId()) && m.getMessageTopicId() == null) {
        ids.append(R.id.btn_tgx101ToStorage);
        strings.append(R.string.Tgx101ToStorage);
        icons.append(R.drawable.tgx101_storage_tiles_24);
      }
    }

    int moreOptions = 0;

    if (m.canPinAnyMessage(true) && isSent && msg.canBePinned()) {
      if (!isMore) {
        int totalCount = msg.getMessageCount();
        int pinnedCount = msg.getPinnedMessageCount();
        int pinRes, unpinRes;
        switch (msg.getMessageAlbumType()) {
          case TGMessage.MESSAGE_ALBUM_TYPE_FILES:
            pinRes = R.string.MessagePinFiles;
            unpinRes = R.string.MessageUnpinFiles;
            break;
          case TGMessage.MESSAGE_ALBUM_TYPE_PLAYLIST:
            pinRes = R.string.MessagePinPlaylist;
            unpinRes = R.string.MessageUnpinPlaylist;
            break;
          case TGMessage.MESSAGE_ALBUM_TYPE_MEDIA:
            pinRes = R.string.MessagePinAlbum;
            unpinRes = R.string.MessageUnpinAlbum;
            break;
          case TGMessage.MESSAGE_ALBUM_TYPE_NONE:
          case TGMessage.MESSAGE_ALBUM_TYPE_MIXED:
          default:
            pinRes = R.string.MessagePin;
            unpinRes = R.string.MessageUnpin;
            break;
        }
        if (pinnedCount > 0) {
          ids.append(R.id.btn_messageUnpin);
          strings.append(unpinRes);
          icons.append(R.drawable.deproko_baseline_pin_undo_24);
        } else {
          ids.append(R.id.btn_messagePin);
          strings.append(pinRes);
          icons.append(R.drawable.deproko_baseline_pin_24);
        }
      }
    }

    // Stats

    if (!isMore && msg.canViewStatistics()) {
      ids.append(R.id.btn_viewStatistics);
      strings.append(R.string.ViewStats);
      icons.append(R.drawable.baseline_bar_chart_24);
    }

    // Edit

    if (!isMore && msg.canEditText() && isSent) {
      // TGx101: «Изменить» edits in the message input like the official app; «Редактор» opens the text window
      ids.append(R.id.btn_messageEdit);
      strings.append(R.string.edit);
      icons.append(R.drawable.baseline_edit_24);
      if (org.thunderdog.challegram.ui.Tgx101TextEditor.canEdit(msg.getNewestMessage())) {
        ids.append(R.id.btn_tgx101EditorWindow);
        strings.append(R.string.Tgx101EditorMenu);
        icons.append(R.drawable.baseline_format_text_24);
      }
    }

    // Copy, select

    TdApi.Chat chat = m.tdlib().chat(msg.getChatId());
    if (!isMore && m.tdlib().canCopyPostLink(msg.getMessage())) {
      ids.append(R.id.btn_messageCopyLink);
      strings.append(R.string.CopyLink);
      icons.append(R.drawable.baseline_link_24);
    }

    // TGx101: transcription is started with the "A" button on the message; its text can be selected
    if (!isMore && org.thunderdog.challegram.data.Tgx101Transcription.canTranscribe(msg.getMessage().content) &&
      org.thunderdog.challegram.data.Tgx101Transcription.doneText(m.tdlib(), msg.getMessage()) != null) {
      ids.append(R.id.btn_messageTranscribe); // TGx101: copies the transcription; selecting is a second long press
      strings.append(R.string.Copy);
      icons.append(R.drawable.baseline_content_copy_24);
    }

    // TGx101: pay a bot invoice or unlock paid media with Stars
    String payLabel = !isMore ? Tgx101Stars.payLabel(msg.getMessage()) : null;
    if (payLabel != null) {
      ids.append(R.id.btn_starsPay);
      strings.append(payLabel);
      icons.append(R.drawable.baseline_star_24);
    }

    // TGx101: rich posts open in full in the built-in Instant View viewer
    if (!isMore && Tgx101RichMessage.isRichMessage(msg.getMessage())) {
      ids.append(R.id.btn_messageOpenRich);
      strings.append(R.string.RichMessageOpen);
      icons.append(R.drawable.baseline_open_in_browser_24);
    }

    // TGx101: message filters — a rule made from this message's text, for this chat
    if (!isMore && !msg.isOutgoing() && !msg.isSponsoredMessage() && !msg.isFakeMessage() &&
      org.thunderdog.challegram.data.Tgx101MessageFilters.suggestion(msg.getMessage()) != null) {
      ids.append(R.id.btn_tgx101FilterSimilar);
      strings.append(R.string.Tgx101FilterSimilar);
      icons.append(R.drawable.baseline_filter_variant_remove_24);
    }

    // TGx101 (user 2026-12-30, from Plus): a place in the chat to come back to
    if (!isMore && msg.tgx101CanMark()) {
      ids.append(R.id.btn_tgx101Mark);
      strings.append(org.thunderdog.challegram.data.Tgx101Marks.has(msg.tdlib(), msg.getAllMessages()) ? R.string.Tgx101MarkRemove : R.string.Tgx101Mark);
      icons.append(R.drawable.deproko_baseline_flag_filled_24);
    }

    if (!isMore && msg.canBeSaved() && msg.canCopyText()) {
      if (msg.isTranslated()) {
        ids.append(R.id.btn_copyTranslation);
        strings.append(R.string.TranslationCopy);
      } else {
        ids.append(R.id.btn_messageCopy);
        strings.append(R.string.Copy);
      }
      icons.append(R.drawable.baseline_content_copy_24);

      ids.append(R.id.btn_tgx101QuoteShare); // TGx101 (user 2026-10-20): as a quote to another chat, with a comment
      strings.append(R.string.Tgx101QuoteShare);
      icons.append(R.drawable.baseline_format_quote_close_24);

      // (user 2026-11-24 «убери вообще из кода кнопку „Выделить“ — путается и не нужна»): no «Select» text item in the menu;
      // a long press on a selected message selects its text
      // TGx101: «Select text» left the menu: a second long press on the selected message opens it
      // TGx101: «Цитировать» on others' messages opens the quote window (select a part, copy, reply with it)
      // (user 2026-11-10 «зачем он нужен, если есть другой функционал»): with the new text selection the quote window isn't
      // offered — a second long press selects the text, with copy, quote and reply
      if (!msg.isOutgoing() && !msg.isTranslated() && (org.thunderdog.challegram.ui.Tgx101TextEditor.EDIT_WINDOW || !Settings.instance().useTgx101TextEditor())) {
        ids.append(R.id.btn_messageSelectText);
        strings.append(Settings.instance().useTgx101TextEditor() ? R.string.Tgx101EditorMenu : R.string.Tgx101QuoteAction);
        icons.append(R.drawable.baseline_format_quote_close_24);
      }
    }

    if (!isMore && msg.isTranslated()) {
      ids.append(R.id.btn_chatTranslateOff);
      strings.append(R.string.TranslateOff);
      icons.append(R.drawable.baseline_translate_off_24);
    } else if (!isMore && msg.isTranslatable() && msg.translationStyleMode() != Settings.TRANSLATE_MODE_NONE) {
      ids.append(R.id.btn_chatTranslate);
      strings.append(R.string.Translate);
      icons.append(R.drawable.baseline_translate_24);
    } else if (!isMore && org.thunderdog.challegram.data.Tgx101Transcription.doneText(msg.tdlib(), msg.getMessage()) != null) {
      // TGx101 (4PDA request 2026-11-30): a voice or round message with its words recognised — the words can be translated
      ids.append(R.id.btn_chatTranslate);
      strings.append(R.string.Translate);
      icons.append(R.drawable.baseline_translate_24);
    }
    // TGx101 (user 2026-12-30 «нажимаю как вызов меню… и там будет просто расшифровать»): a call's recording, a song — any audio file
    if (!isMore && messageCount == 1 && !msg.isSponsoredMessage() && org.thunderdog.challegram.data.Tgx101Transcription.isAudioFile(msg.getMessage().content)
      && org.thunderdog.challegram.data.Tgx101SpeechModels.isSupported()) {
      org.thunderdog.challegram.data.Tgx101Transcription.Result spoken = org.thunderdog.challegram.data.Tgx101Transcription.get(m.tdlib(), msg.getMessage());
      if (spoken == null || spoken.state != org.thunderdog.challegram.data.Tgx101Transcription.STATE_PENDING) {
        boolean done = spoken != null && spoken.state == org.thunderdog.challegram.data.Tgx101Transcription.STATE_DONE;
        ids.append(R.id.btn_tgx101TranscribeFile);
        strings.append(!done ? R.string.Transcribe : spoken.collapsed ? R.string.Tgx101TranscriptionShow : R.string.Tgx101TranscriptionHide);
        icons.append(R.drawable.baseline_format_text_24);
      }
    }
    // TGx101 (user 2026-11-19, mockup «Музыка профиля»): a song can be put on one's profile, or taken off it
    if (!isMore && messageCount == 1 && msg.getMessage().content.getConstructor() == TdApi.MessageAudio.CONSTRUCTOR && !msg.isSponsoredMessage()) {
      boolean onProfile = org.thunderdog.challegram.ui.Tgx101ProfileMusic.isMine(m.tdlib(), ((TdApi.MessageAudio) msg.getMessage().content).audio);
      ids.append(R.id.btn_tgx101ProfileMusicToggle);
      strings.append(onProfile ? R.string.Tgx101ProfileMusicRemove : R.string.Tgx101ProfileMusicAdd);
      icons.append(R.drawable.baseline_music_note_24);
    }
    if (!isMore && msg.tgx101CanSummarize()) { // TGx101: «✨ Short» (or back to the whole post)
      ids.append(R.id.btn_tgx101Summary);
      strings.append(msg.tgx101SummaryShown() ? R.string.Tgx101AiShowFull : R.string.Tgx101AiShort);
      icons.append(R.drawable.baseline_stars_24);
    }

    if (messageCount == 1) {
      if (!isMore && msg.getMessage().content.getConstructor() == TdApi.MessageSticker.CONSTRUCTOR) {
        TdApi.Sticker sticker = ((TdApi.MessageSticker) msg.getMessage().content).sticker;
        if (Config.FAVORITE_STICKERS_WITHOUT_SETS || sticker.setId != 0) {
          int stickerId = sticker.sticker.id;
          boolean isFavorite = m.tdlib().isStickerFavorite(stickerId);
          ids.append(isFavorite ? R.id.btn_messageUnfavoriteContent : R.id.btn_messageFavoriteContent);
          strings.append(isFavorite ? R.string.RemoveFromFavorites : R.string.AddToFavorites);
          icons.append(!isFavorite ? R.drawable.baseline_star_border_24 : R.drawable.baseline_star_24);
        }
        if (msg instanceof TGMessageSticker && ((TGMessageSticker) msg).needSuggestOpenStickerPack()) {
          ids.append(R.id.btn_messageStickerSet);
          strings.append(R.string.OpenStickerSet);
          icons.append(R.drawable.deproko_baseline_stickers_24);
        }
      }
    }
    if (isSent && !isMore && (!msg.isHot() || TD.isOut(msg.getMessage()))) {
      int playListAddMode = TdlibManager.instance().player().canAddToPlayList(msg.tdlib(), msg.getMessage());
      TdApi.Message singleMessage = msg.getMessage();
      TdApi.Message[] allMessages = msg.getAllMessages();

      List<TD.DownloadedFile> downloadedFiles = TD.getDownloadedFiles(msg.tdlib(), allMessages);
      if (downloadedFiles.isEmpty() && singleMessage.content.getConstructor() == TdApi.MessageText.CONSTRUCTOR && msg instanceof TGMessageText) {
        TGWebPage webPage = ((TGMessageText) msg).getParsedLinkPreview();
        if (webPage != null) {
          List<TD.DownloadedFile> linkPreviewFiles = TD.getDownloadedFiles(webPage);
          if (linkPreviewFiles != null && !linkPreviewFiles.isEmpty()) {
            downloadedFiles.addAll(linkPreviewFiles);
          }
        }
      }
      if (downloadedFiles.isEmpty() && msg.canBeSaved() && Tgx101MessageMenuHelper.hasSavableFile(allMessages)) {
        // TGx101 (user 2026-10-06): «Save» is always there for photos / videos / files — not downloaded yet, it
        // downloads first and then saves
        ids.append(R.id.btn_tgx101DownloadSave);
        strings.append(R.string.Save);
        icons.append(R.drawable.baseline_file_download_24);
      }
      if (!downloadedFiles.isEmpty()) {
        tag = downloadedFiles;

        TD.DownloadedFile baseDownloadedFile = downloadedFiles.get(0);
        if (msg.canBeSaved() && baseDownloadedFile.getFileType().getConstructor() == TdApi.FileTypeAnimation.CONSTRUCTOR) {
          ids.append(R.id.btn_saveGif);
          if (allMessages.length == 1) {
            strings.append(R.string.SaveGif);
          } else {
            strings.append(Lang.plural(R.string.SaveXGifs, downloadedFiles.size()));
          }
          icons.append(R.drawable.deproko_baseline_gif_24);
        }
        switch (baseDownloadedFile.getFileType().getConstructor()) {
          // TGx101: save voice messages to Music and video messages to the gallery
          case TdApi.FileTypeVoiceNote.CONSTRUCTOR: {
            if (msg.canBeSaved()) {
              ids.append(R.id.btn_saveFile);
              if (allMessages.length == 1) {
                strings.append(R.string.SaveToMusic);
              } else {
                strings.append(Lang.plural(R.string.SaveXToMusic, downloadedFiles.size()));
              }
              icons.append(R.drawable.baseline_music_note_24);
            }
            break;
          }
          case TdApi.FileTypeVideoNote.CONSTRUCTOR: {
            if (msg.canBeSaved()) {
              ids.append(R.id.btn_saveFile);
              if (allMessages.length == 1) {
                strings.append(R.string.SaveToGallery);
              } else {
                strings.append(Lang.plural(R.string.SaveXToGallery, downloadedFiles.size()));
              }
              icons.append(R.drawable.baseline_image_24);
            }
            break;
          }
          case TdApi.FileTypeAnimation.CONSTRUCTOR:
          case TdApi.FileTypeVideo.CONSTRUCTOR:
          case TdApi.FileTypePhoto.CONSTRUCTOR: {
            if (msg.canBeSaved()) {
              ids.append(R.id.btn_saveFile);
              if (allMessages.length == 1) {
                strings.append(R.string.SaveToGallery);
              } else {
                strings.append(Lang.plural(R.string.SaveXToGallery, downloadedFiles.size()));
              }
              icons.append(R.drawable.baseline_image_24);
            }
            break;
          }
          case TdApi.FileTypeAudio.CONSTRUCTOR: {
            if (msg.canBeSaved()) {
              ids.append(R.id.btn_saveFile);
              if (allMessages.length == 1) {
                strings.append(R.string.SaveToMusic);
              } else {
                strings.append(Lang.plural(R.string.SaveXToMusic, downloadedFiles.size()));
              }
              icons.append(R.drawable.baseline_music_note_24);
            }
            break;
          }
          default: {
            if (allMessages.length == 1 && msg.getMessage().content.getConstructor() == TdApi.MessageDocument.CONSTRUCTOR) {
              TdApi.Document document = ((TdApi.MessageDocument) msg.getMessage().content).document;
              // TGx101 (user 2026-12-07 15:01): a PDF or a text file — the choice of app (and the way back to the built-in viewer)
              if (org.thunderdog.challegram.ui.Tgx101OpenWith.kindOf(document.fileName, document.mimeType) != null) {
                ids.append(R.id.btn_openIn);
                strings.append(R.string.Tgx101OpenWith);
                icons.append(R.drawable.baseline_open_in_browser_24);
              }
              if (TdlibUi.canInstallLanguage(document)) {
                ids.append(R.id.btn_messageApplyLocalization);
                strings.append(R.string.LanguageInstall);
                icons.append(R.drawable.baseline_language_24);
              }
              if (TdlibUi.canInstallTheme(document)) {
                ids.append(R.id.btn_messageInstallTheme);
                strings.append(R.string.ThemeInstallDone);
                icons.append(R.drawable.baseline_palette_24);
              }
            }

            if (msg.canBeSaved()) {
              ids.append(R.id.btn_saveFile);
              if (allMessages.length == 1) {
                strings.append(R.string.SaveToDownloads);
              } else {
                strings.append(Lang.plural(R.string.SaveXToDownloads, downloadedFiles.size()));
              }
              icons.append(R.drawable.baseline_file_download_24);
            }
            break;
          }
        }
      }
      if (allMessages.length == 1 && playListAddMode != TGPlayerController.ADD_MODE_NONE) {
        ids.append(R.id.btn_addToPlaylist);
        if (playListAddMode == TGPlayerController.ADD_MODE_MOVE) {
          strings.append(R.string.PlayListPlayNext);
          icons.append(R.drawable.baseline_queue_music_24);
        } else {
          strings.append(playListAddMode == TGPlayerController.ADD_MODE_RESTORE ? R.string.PlayListRestore : R.string.PlayListAdd);
          icons.append(R.drawable.baseline_playlist_add_24);
        }
      }
    }
    TdApi.File file = TD.getFile(msg.getMessage());
    if (file != null && !file.remote.isUploadingActive) {
      if (Config.useCloudPlayback(msg.getMessage()) && !file.local.isDownloadingCompleted) {
        if (file.local.isDownloadingActive && !TdlibManager.instance().player().isPlayingFileId(file.id)) {
          if (isMore) {
            ids.append(R.id.btn_pauseFile);
            strings.append(R.string.CloudPause);
            icons.append(R.drawable.baseline_cloud_pause_24);
          } else {
            moreOptions++;
          }
        }
        if (!file.local.isDownloadingActive) {
          if (isMore) {
            ids.append(R.id.btn_downloadFile);
            if (file.local.downloadedSize > 0)
              strings.append(R.string.CloudResume);
            else
              strings.append(Lang.getString(R.string.CloudDownload, Strings.buildSize(file.size)));
            icons.append(R.drawable.baseline_cloud_download_24);
          } else {
            moreOptions++;
          }
        }
      }
    }

    if (!ChatId.isSecret(msg.getChatId())) {
      boolean hasFilesToRemove = false;
      long cachedSize = 0;
      TdApi.Message[] allMessages = msg.getAllMessages();
      for (TdApi.Message message : allMessages) {
        if (TD.canDeleteFiles(m.tdlib(), message)) {
          hasFilesToRemove = true;
          java.util.List<TdApi.File> files = TD.getFiles(message);
          if (files != null) for (TdApi.File cached : files) if (TD.canDeleteFile(message, cached)) cachedSize += cached.local.downloadedSize;
        }
      }
      if (hasFilesToRemove) {
        // TGx101 (approved mockup «Кэш» 4): in the first menu, with the size — it hid under «More»
        ids.append(R.id.btn_deleteFile);
        strings.append(cachedSize > 0 ? Lang.getString(R.string.DeleteFromCache) + " · " + Strings.buildSize(cachedSize) : Lang.getString(R.string.DeleteFromCache));
        icons.append(R.drawable.templarian_baseline_broom_24);
      }
    }

    if (msg.canBeReported() && !msg.isFakeMessage() && !msg.isSponsoredMessage()) {
      if (isMore) {
        ids.append(R.id.btn_messageReport);
        strings.append(R.string.MessageReport);
        icons.append(R.drawable.baseline_report_24);
      } else {
        moreOptions++;
      }
    }

    if (!isMore && msg.canBeDeletedForSomebody()) {
      ids.append(R.id.btn_messageDelete);
      strings.append(R.string.Delete);
      icons.append(R.drawable.baseline_delete_24);
    }

    // Admin tools inside "More"
    final TdApi.ChatMemberStatus myStatus = m.tdlib().chatStatus(msg.getChatId());
    if (myStatus != null && TD.isAdmin(myStatus) && Td.getSenderId(msg.getMessage().senderId) != msg.getChatId()) {
      if (sender != null) {
        final int restrictMode = TD.canRestrictMember(myStatus, sender.status);
        if (restrictMode != TD.RESTRICT_MODE_NONE) {
          if (!msg.isChannel() && !(restrictMode == TD.RESTRICT_MODE_EDIT && sender.memberId.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR)) {
            if (isMore) {
              ids.append(R.id.btn_messageRestrictMember);
              icons.append(R.drawable.baseline_block_24);
              switch (restrictMode) {
                case TD.RESTRICT_MODE_EDIT:
                  strings.append(msg.getMessage().senderId.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR ? (msg.tdlib().isChannel(Td.getSenderId(msg.getMessage().senderId)) ? R.string.EditChannelRestrictions : R.string.EditGroupRestrictions) : R.string.EditUserRestrictions);
                  break;
                case TD.RESTRICT_MODE_NEW:
                  strings.append(msg.getMessage().senderId.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR ? (msg.tdlib().isChannel(Td.getSenderId(msg.getMessage().senderId)) ? R.string.BanChannel : R.string.BanChat) : R.string.RestrictUser);
                  break;
                case TD.RESTRICT_MODE_VIEW:
                  strings.append(R.string.ViewRestrictions);
                  break;
                default:
                  throw new IllegalStateException();
              }
            } else {
              moreOptions++;
            }
          }

          if (restrictMode != TD.RESTRICT_MODE_VIEW) {
            if (TD.isMember(sender.status)) {
              if (isMore) {
                ids.append(R.id.btn_messageBlockUser);
                icons.append(R.drawable.baseline_remove_circle_24);
                strings.append(msg.isChannel() ? R.string.ChannelRemoveUser : R.string.RemoveFromGroup);
              } else {
                moreOptions++;
              }
            } else {
              boolean canUnblock = false;
              switch (sender.status.getConstructor()) {
                case TdApi.ChatMemberStatusBanned.CONSTRUCTOR:
                case TdApi.ChatMemberStatusRestricted.CONSTRUCTOR: {
                  canUnblock = true;
                  break;
                }
              }
              if (canUnblock) {
                if (isMore) {
                  strings.append(
                    sender.status.getConstructor() == TdApi.ChatMemberStatusRestricted.CONSTRUCTOR ? R.string.RemoveRestrictions :
                      msg.tdlib().cache().senderBot(msg.getMessage().senderId) ? R.string.UnbanMemberBot :
                        msg.getMessage().senderId.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR ? (msg.tdlib().isChannel(Td.getSenderId(msg.getMessage().senderId)) ? R.string.UnbanMemberChannel : R.string.UnbanMemberGroup) :
                          R.string.UnbanMember
                  );
                  ids.append(R.id.btn_messageUnblockMember);
                  icons.append(R.drawable.baseline_remove_circle_24);
                } else {
                  moreOptions++;
                }
              }
            }
          }
        }
      }
    }

    // Messages from X
    if (chat != null && msg.tdlib().isMultiChat(chat.id) && !msg.tdlib().isDirectMessagesChat(chat.id)) {
      if (isMore) {
        ids.append(R.id.btn_messageViewList);
        int icon = R.drawable.baseline_person_24;
        if (msg.getSender().isAnonymousGroupAdmin()) {
          strings.append(R.string.ViewMessagesFromAnonymousAdmins);
          icon = R.drawable.baseline_group_24;
        } else if (msg.isOutgoing()) {
          strings.append(R.string.ViewMessagesFromYou);
        } else if (msg.getMessage().senderId.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR) {
          strings.append(Lang.getString(R.string.ViewMessagesFromChat, msg.getSender().getNameShort()));
          icon = msg.tdlib().isChannel(Td.getSenderId(msg.getMessage().senderId)) ? R.drawable.baseline_bullhorn_24 : R.drawable.baseline_group_24;
        } else {
          strings.append(Lang.getString(R.string.ViewMessagesFromUser, msg.getSender().getNameShort()));
        }
        icons.append(icon);
      } else {
        moreOptions++;
      }
    }

    if (!isMore && content.getConstructor() == TdApi.MessageCall.CONSTRUCTOR) {
      VoIPLogs.Pair callLogs = msg.tdlib().findCallLogInformation(msg.getChatId(), msg.getId());
      if (callLogs != null && callLogs.exists()) {
        ids.append(R.id.btn_messageShareCallLogs);
        icons.append(R.drawable.baseline_bug_report_24);
        strings.append(R.string.ShareCallLogs);
        tag = callLogs;
      }
    }

    if (moreOptions > 1) {
      ids.append(R.id.btn_messageMore);
      icons.append(R.drawable.baseline_more_horiz_24);
      strings.append(R.string.MoreMessageOptions);
    } else if (moreOptions == 1) {
      fillMessageOptions(m, msg, sender, ids, icons, strings, true);
    }

    return tag;
  }

  private void showEventLogRestrict (MessagesController m, boolean isRestrict, TdApi.MessageSender sender, TdApi.ChatMemberStatus myStatus, TdApi.ChatMember member) {
    if (isRestrict && TD.canRestrictMember(myStatus, member.status) == TD.RESTRICT_MODE_NEW) {
      member = null;
    }

    EditRightsController c = new EditRightsController(m.context(), m.tdlib());
    c.setArguments(new EditRightsController.Args(m.getChatId(), sender, isRestrict, myStatus, member).noFocusLock());
    m.navigateTo(c);
  }

  private void showEventLogOptions (MessagesController m, TGMessage msg) {
    TdApi.MessageSender sender = msg.getMessage().senderId;

    IntList ids = new IntList(2);
    StringList strings = new StringList(2);
    IntList icons = new IntList(2);
    IntList colors = new IntList(2);

    TdApi.ChatMemberStatus myStatus = m.tdlib().chatStatus(m.getChatId());

    RunnableData<TdApi.ChatMember> showOptions = (member) -> {
      if (ids.isEmpty()) {
        return;
      }
      m.showOptions(null, ids.get(), strings.get(), colors.get(), icons.get(), (optionItemView, id) -> {
        int optionItemId = optionItemView.getId();
        if (optionItemId == R.id.btn_restrictMember) {
          showEventLogRestrict(m, true, sender, myStatus, member);
        } else if (optionItemId == R.id.btn_editRights) {
          showEventLogRestrict(m, false, sender, myStatus, member);
        } else if (optionItemId == R.id.btn_reportFalsePositive) {
          TdApi.ChatEvent event = msg.getEvent();
          if (event != null && event.action.getConstructor() == TdApi.ChatEventMessageDeleted.CONSTRUCTOR) {
            TdApi.ChatEventMessageDeleted deleted = (TdApi.ChatEventMessageDeleted) event.action;
            m.tdlib().client().send(new TdApi.ReportSupergroupAntiSpamFalsePositive(ChatId.toSupergroupId(deleted.message.chatId), deleted.message.id), result -> {
              if (result.getConstructor() == TdApi.Ok.CONSTRUCTOR) {
                UI.showToast(R.string.ReportFalsePositiveOk, Toast.LENGTH_SHORT);
              } else {
                m.tdlib().okHandler().onResult(result);
              }
            });
          }
        } else if (optionItemId == R.id.btn_messageCopy) {
          TdApi.FormattedText text;

          if (TD.canCopyText(msg.getMessage())) {
            text = Td.textOrCaption(msg.getMessage().content);
          } else if (msg instanceof TGMessageText) {
            text = ((TGMessageText) msg).getText();
          } else if (msg instanceof org.thunderdog.challegram.data.TGMessageRich) {
            text = ((org.thunderdog.challegram.data.TGMessageRich) msg).getText();
          } else {
            text = null;
          }

          if (text != null)
            UI.copyText(TD.toCopyText(text), R.string.CopiedText);
        } else if (optionItemId == R.id.btn_messageViewList) {
          HashtagChatController c2 = new HashtagChatController(m.context(), m.tdlib());
          c2.setArguments(new HashtagChatController.Arguments(null, m.getChatId(), null, sender, m.tdlib().isChannel(Td.getSenderId(sender))));
          m.navigateTo(c2);
        } else if (optionItemId == R.id.btn_blockSender) {
          m.tdlib().ui().kickMember(m, m.getChatId(), sender, member.status);
        } else if (optionItemId == R.id.btn_chatTranslate) {
          manager.controller().startTranslateMessages(msg, true);
        }

        return true;
      });
    };

    m.tdlib().client().send(new TdApi.GetChatMember(m.getChatId(), sender), result -> {
      if (result.getConstructor() != TdApi.ChatMember.CONSTRUCTOR) return;

      TdApi.ChatMember member = (TdApi.ChatMember) result;
      boolean isChannel = m.tdlib().isChannel(m.getChatId());

      TdApi.ChatEvent event = msg.getEvent();
      if (event != null && event.action.getConstructor() == TdApi.ChatEventMessageDeleted.CONSTRUCTOR && ((TdApi.ChatEventMessageDeleted) event.action).canReportAntiSpamFalsePositive) {
        ids.append(R.id.btn_reportFalsePositive);
        strings.append(R.string.ReportFalsePositive);
        icons.append(R.drawable.baseline_report_24);
        colors.append(ViewController.OptionColor.NORMAL);
      }

      if (TD.canCopyText(msg.getMessage()) || (msg instanceof TGMessageText && ((TGMessageText) msg).getText().text.trim().length() > 0) || (msg instanceof org.thunderdog.challegram.data.TGMessageRich && ((org.thunderdog.challegram.data.TGMessageRich) msg).getText().text.trim().length() > 0)) {
        ids.append(R.id.btn_messageCopy);
        strings.append(R.string.Copy);
        icons.append(R.drawable.baseline_content_copy_24);
        colors.append(ViewController.OptionColor.NORMAL);
      }

      if (msg.isTranslatable() && msg.translationStyleMode() != Settings.TRANSLATE_MODE_NONE) {
        ids.append(R.id.btn_chatTranslate);
        strings.append(R.string.Translate);
        icons.append(R.drawable.baseline_translate_24);
        colors.append(ViewController.OptionColor.NORMAL);
      }

      if (!isChannel) {
        ids.append(R.id.btn_messageViewList);
        if (m.tdlib().isSelfUserId(Td.getSenderUserId(sender))) {
          strings.append(R.string.ViewMessagesFromYou);
        } else {
          strings.append(Lang.getString(R.string.ViewMessagesFromUser, m.tdlib().senderName(sender, true)));
        }
        icons.append(R.drawable.baseline_person_24);
        colors.append(ViewController.OptionColor.NORMAL);
      }

      if (myStatus != null && !(TD.isCreator(member.status) && TD.isCreator(myStatus))) {
        int promoteMode = TD.canPromoteAdmin(myStatus, member.status);
        if (promoteMode != TD.PROMOTE_MODE_NONE && promoteMode != TD.PROMOTE_MODE_NEW) {
          ids.append(R.id.btn_editRights);
          icons.append(R.drawable.baseline_stars_24);
          colors.append(ViewController.OptionColor.NORMAL);
          switch (promoteMode) {
            case TD.PROMOTE_MODE_EDIT:
              strings.append(R.string.EditAdminRights);
              break;
            case TD.PROMOTE_MODE_VIEW:
              strings.append(R.string.ViewAdminRights);
              break;
            default:
              throw new IllegalStateException();
          }
        }

        int restrictMode = TD.canRestrictMember(myStatus, member.status);
        if (restrictMode != TD.RESTRICT_MODE_NONE && !(sender.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR && Td.getSenderId(sender) == m.getChatId())) {
          if (!isChannel || (isChannel && restrictMode == TD.RESTRICT_MODE_EDIT)) {
            ids.append(R.id.btn_restrictMember);
            colors.append(restrictMode == TD.RESTRICT_MODE_NEW ? ViewController.OptionColor.RED : ViewController.OptionColor.NORMAL);
            icons.append(R.drawable.baseline_block_24);

            switch (restrictMode) {
              case TD.RESTRICT_MODE_EDIT:
                strings.append(sender.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR ? (m.tdlib().isChannel(Td.getSenderId(sender)) ? R.string.EditChannelRestrictions : R.string.EditGroupRestrictions) : R.string.EditUserRestrictions);
                break;
              case TD.RESTRICT_MODE_NEW:
                strings.append(sender.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR ? (m.tdlib().isChannel(Td.getSenderId(sender)) ? R.string.BanChannel : R.string.BanChat) : R.string.RestrictUser);
                break;
              case TD.RESTRICT_MODE_VIEW:
                strings.append(R.string.ViewRestrictions);
                break;
              default:
                throw new IllegalStateException();
            }
          }

          if (sender.getConstructor() != TdApi.MessageSenderChat.CONSTRUCTOR) {
            ids.append(R.id.btn_blockSender);
            icons.append(R.drawable.baseline_remove_circle_24);
            strings.append(isChannel ? R.string.ChannelRemoveUser : R.string.RemoveFromGroup);
            colors.append(ViewController.OptionColor.RED);
          }
        }
      }

      m.runOnUiThreadOptional(() -> showOptions.runWithData(member));
    });
  }

  public void setLongPressed (boolean longPressed) {
    setLongPressed(longPressed, true);
  }

  public void setLongPressed (boolean longPressed, boolean allowHapticFeedback) {
    if (longPressed) {
      flags |= FLAG_LONG_PRESSED;
      ViewParent parent = getParent();
      if (parent != null) {
        parent.requestDisallowInterceptTouchEvent(true);
      }
      if (allowHapticFeedback) {
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
      }
    } else {
      flags &= ~FLAG_LONG_PRESSED;
      ViewParent parent = getParent();
      if (parent != null) {
        parent.requestDisallowInterceptTouchEvent(false);
      }
    }
  }

  private boolean performLongPress () {
    // (user 2026-12-22 «зажимаю видео с ошибкой — не выделяется, чтобы удалить»): one that failed takes the long press as any
    // other; only one still being sent doesn't
    if (msg instanceof TGMessageBotInfo || (msg.isNotSent() && !msg.isFailed())) {
      return false;
    }
    ViewController<?> c = ViewController.findRoot(this);
    if (!(c instanceof MessagesController)) {
      return false;
    }
    MessagesController m = (MessagesController) c;
    // TGx101: a second long press on an already selected message opens text selection
    if (m.inSelectMode() && m.isMessageSelected(msg.getChatId(), msg.getId(), msg) && m.tgx101OpenSelectText(msg, this, touchX, touchY)) {
      return true;
    }
    if (Settings.instance().tgx101LongPressMenu() && !m.inSelectMode()) {
      // TGx101 (user 2026-10-05, «как iOS», optional): a long press opens the menu; the same finger can slide to an item
      int[] loc = new int[2];
      getLocationOnScreen(loc);
      org.thunderdog.challegram.ui.Tgx101MessageMenu.dragArmed = true;
      if (onMessageClickImpl(touchX, touchY, null)) {
        return true; // the long press itself vibrates once
      }
      org.thunderdog.challegram.ui.Tgx101MessageMenu.dragArmed = false;
    }
    if (msg.canBeSelected()) {
      selectMessage(m, msg, touchX, touchY);
      return true;
    }
    return false;
  }

  public void shake (boolean isPositive) {
    if (msg == null) {
      return;
    }
    final float scaleDelta, degreeDelta;
    if (isPositive) {
      scaleDelta = .13f;
      degreeDelta = 2f;
    } else {
      scaleDelta = -.03f;
      degreeDelta = 3f;
    }

    setPivotX(msg.centerX());
    setPivotY(msg.centerY());
    FactorAnimator animator;
    if (Settings.instance().getNewSetting(Settings.SETTING_FLAG_BATMAN_POLL_TRANSITIONS) || MathUtils.random(0, 1000) == 500) {
      animator = new FactorAnimator(0, (id, factor, fraction, callee) -> {
        float scale, rotation;
        float stepFactor = factor < .5f ? factor / .5f : 1f - (factor - .5f) / .5f;

        if (isPositive) {
          scale = 1f + .5f * stepFactor;
          rotation = 360f * 2 * factor;
        } else {
          scale = 1f - .6f * stepFactor;
          rotation = -360f * 2 * factor;
        }

        setScaleX(scale);
        setScaleY(scale);
        setRotation(rotation);
      }, AnimatorUtils.DECELERATE_INTERPOLATOR, 900l);
    } else {
      animator = new FactorAnimator(0, (id, factor, fraction, callee) -> {
        final float decreaseStep = .35f;
        final float sourceScaleFactor = AnimatorUtils.DECELERATE_INTERPOLATOR.getInterpolation(factor);
        final float scaleFactor = sourceScaleFactor < decreaseStep ? sourceScaleFactor / decreaseStep : 1f - (sourceScaleFactor - decreaseStep) / (1f - decreaseStep);
        final float scale = 1f + scaleDelta * scaleFactor;

        setScaleX(scale);
        setScaleY(scale);

        setRotation((float) Math.sin(Math.toRadians(360f * 1.5f * sourceScaleFactor % 360f)) * degreeDelta);
      }, AnimatorUtils.LINEAR_INTERPOLATOR, 600l);
    }
    animator.animateTo(1f);
  }

  private void onLongPress () {
    if ((flags & FLAG_CAUGHT_CLICK) != 0) {
      if (performLongPress()) {
        flags &= ~FLAG_CAUGHT_CLICK;
        setLongPressed(true);
      }
    } else if ((flags & FLAG_CAUGHT_MESSAGE_TOUCH) != 0) {
      flags &= ~FLAG_CAUGHT_MESSAGE_TOUCH;
      if (msg.performLongPress(this, touchX, touchY) || performLongPress()) {
        setLongPressed(true);
      }
    }
  }

  private CancellableRunnable longPressRunnable;

  private void postLongPress () {
    if ((flags & FLAG_WILL_CALL_LONG_PRESS) != 0) {
      return;
    }
    flags |= FLAG_WILL_CALL_LONG_PRESS;
    longPressRunnable = new CancellableRunnable() {
      @Override
      public void act () {
        flags &= ~FLAG_WILL_CALL_LONG_PRESS;
        longPressRunnable = null;
        onLongPress();
      }
    };
    cancelLongPress();
    postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout());
  }

  private void preventLongPress () {
    flags &= ~FLAG_WILL_CALL_LONG_PRESS;
    if (longPressRunnable != null) {
      longPressRunnable.cancel();
      removeCallbacks(longPressRunnable);
      longPressRunnable = null;
    }
  }

  private boolean startSwipeIfNeeded (MotionEvent e, float diffX) {
    if (msg == null || msg.isNotSent() || !msg.canSwipe() || msg.isSponsoredMessage() || UI.getContext(getContext()).getRecordAudioVideoController().tgx101HoldsChat()) {
      return false;
    }
    MessagesController m = msg.messagesController();
    MessagesRecyclerView recyclerView = findParentRecyclerView();
    if (recyclerView == null) {
      return false;
    }
    RootFrameLayout rootView = Views.findAncestor(this, RootFrameLayout.class, true);
    if (rootView != null && rootView.isWithinSystemGesturesArea(this, e)) {
      return false;
    }

    if (touchX > MessagesController.getSlideBackBound()) {
      msg.checkTranslatableText(() -> {
        msg.loadAvailableReactions(() -> {
          if ((msg.getRightQuickReactions().size() > 0 && diffX < 0) || (msg.getLeftQuickReactions().size() > 0 && diffX > 0)) {
            m.startSwipe(findTargetView());
          }
        });
      });
      return true;
    }

    /*
    if ((msg.getRightQuickReactions().size() > 0 && diffX < 0) || (msg.getLeftQuickReactions().size() > 0 && diffX > 0)) {
      if (touchX > MessagesController.getSlideBackBound()) {
        m.startSwipe(findTargetView());
        return true;
      }
    }
    */
    return false;
  }

  private boolean tgx101SwallowTouch;

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
      if (org.thunderdog.challegram.ui.Tgx101MessageMenu.tgx101LateSecondTap(e.getRawX(), e.getRawY())) { // the menu's window hasn't come up yet
        tgx101SwallowTouch = true;
        return true;
      }
      org.thunderdog.challegram.ui.Tgx101MessageMenu.lastTouchRawY = e.getRawY();
      org.thunderdog.challegram.ui.Tgx101MessageMenu.lastTouchRawX = e.getRawX();
      org.thunderdog.challegram.ui.Tgx101MessageMenu.lastTouchAt = android.os.SystemClock.uptimeMillis();
    }
    // TGx101: the long press that opened the text selection goes on selecting with the same finger
    if (org.thunderdog.challegram.ui.Tgx101MessageTextSelection.followFinger(e, this)) {
      if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
        if ((flags & FLAG_LONG_PRESSED) != 0) setLongPressed(false);
        flags &= ~(FLAG_CAUGHT_CLICK | FLAG_CAUGHT_MESSAGE_TOUCH);
      }
      return true;
    }
    if (msg == null) {
      return false;
    }
    if (msg.getChatId() == 0 && !(msg instanceof TGMessageBotInfo)) {
      return false;
    }
    if (msg.messagesController().isInForceTouchMode()) {
      return false;
    }
    if (msg.messagesController().inPreviewMode() && !msg.manager().isEventLog() && !msg.manager().isSearchPreview()) {
      return false;
    }
    if (UI.getContext(getContext()).getRecordAudioVideoController().tgx101HoldsChat()) {
      return false;
    }
    // TGx101 (user 2026-10-06 09:53): the touch that stops a fling only stops it — no link, photo, file, button or
    // menu under the finger; a drag that follows still scrolls (the list intercepts it)
    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
      tgx101SwallowTouch = getParent() instanceof org.thunderdog.challegram.v.MessagesRecyclerView
        && ((org.thunderdog.challegram.v.MessagesRecyclerView) getParent()).tgx101StoppedFling();
    }
    if (tgx101SwallowTouch) {
      if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
        tgx101SwallowTouch = false;
      }
      return true;
    }
    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        if (msg.shouldIgnoreTap(e)) {
          return false;
        }
        // TGx101: like the official app and Android's GestureDetector, a double tap counts when the second
        // touch STARTS within the double-tap timeout after the first tap; the pending menu is cancelled right away
        doubleTapArmed = false;
        if (pendingMenuTap != null && pendingMenuMessage == msg) {
          pendingMenuTap.cancel();
          pendingMenuTap = null;
          pendingMenuMessage = null;
          doubleTapArmed = true;
          org.thunderdog.challegram.Tgx101Diag.mark("double tap: second finger " + (android.os.SystemClock.uptimeMillis() - tgx101MenuTapAt) + " ms after the first left");
        }
        MessagesController c = msg.messagesController();
        if (c.isEditingMessage()) {
          return false;
        }
        touchX = e.getX();
        touchY = e.getY();
        if (msg.allowLongPress(touchX, touchY)) {
          postLongPress();
        } else {
          preventLongPress();
        }
        if (c.inSelectMode() || !msg.onTouchEvent(this, e)) {
          flags |= FLAG_CAUGHT_CLICK;
        } else {
          flags |= FLAG_CAUGHT_MESSAGE_TOUCH;
        }
        return true;
      }
      case MotionEvent.ACTION_CANCEL: {
        if ((flags & FLAG_LONG_PRESSED) != 0) {
          setLongPressed(false);
        }
        if ((flags & FLAG_WILL_CALL_LONG_PRESS) != 0) {
          preventLongPress();
        }
        if ((flags & FLAG_CAUGHT_MESSAGE_TOUCH) != 0) {
          flags &= ~FLAG_CAUGHT_MESSAGE_TOUCH;
          return msg.onTouchEvent(this, e);
        }
        if ((flags & FLAG_CAUGHT_CLICK) != 0) {
          flags &= ~FLAG_CAUGHT_CLICK;
          return true;
        }
        return false;
      }
      case MotionEvent.ACTION_MOVE: {
        float diffX = Math.abs(touchX - e.getX());
        float diffY = Math.abs(touchY - e.getY());
        float diffMax = Math.max(diffX, diffY);

        if ((flags & FLAG_WILL_CALL_LONG_PRESS) != 0) {
          if (diffMax > Screen.getTouchSlop()) {
            preventLongPress();
          }
        }
        MessagesRecyclerView recyclerView = findParentRecyclerView();
        if (recyclerView != null && !recyclerView.disallowInterceptTouchEvent() && diffY < Screen.getTouchSlop() && diffX > Screen.getTouchSlop()) {
          if (startSwipeIfNeeded(e, e.getX() - touchX)) {
            if ((flags & FLAG_WILL_CALL_LONG_PRESS) != 0) {
              preventLongPress();
            }
            if ((flags & FLAG_CAUGHT_CLICK) != 0) {
              flags &= ~FLAG_CAUGHT_CLICK;
            }
            return false;
          }
        }
        if ((flags & FLAG_CAUGHT_MESSAGE_TOUCH) != 0) {
          return msg.onTouchEvent(this, e);
        }
        if ((flags & FLAG_CAUGHT_CLICK) != 0) {
          if (diffMax > Screen.getTouchSlop()) {
            flags &= ~FLAG_CAUGHT_CLICK;
          } else {
            return true;
          }
        }
        return false;
      }
      case MotionEvent.ACTION_UP: {
        if ((flags & FLAG_LONG_PRESSED) != 0) {
          setLongPressed(false);
        }
        if ((flags & FLAG_WILL_CALL_LONG_PRESS) != 0) {
          preventLongPress();
        }
        if ((flags & FLAG_CAUGHT_MESSAGE_TOUCH) != 0) {
          flags &= ~FLAG_CAUGHT_MESSAGE_TOUCH;
          return msg.onTouchEvent(this, e);
        }
        if ((flags & FLAG_CAUGHT_CLICK) != 0) {
          flags &= ~FLAG_CAUGHT_CLICK;
          if (onMessageClick(e.getX(), e.getY())) {
            ViewUtils.onClick(this);
            return true;
          }
        }
        return false;
      }
    }
    return false;
  }

  /** TGx101: helpers for the message menu */
  public static final class Tgx101MessageMenuHelper {
    public static boolean hasSavableFile (TdApi.Message[] messages) {
      for (TdApi.Message message : messages) {
        switch (message.content.getConstructor()) {
          case TdApi.MessagePhoto.CONSTRUCTOR:
          case TdApi.MessageVideo.CONSTRUCTOR:
          case TdApi.MessageAnimation.CONSTRUCTOR:
          case TdApi.MessageDocument.CONSTRUCTOR:
          case TdApi.MessageAudio.CONSTRUCTOR:
            if (TD.getFile(message) != null) return true;
        }
      }
      return false;
    }
  }
}
