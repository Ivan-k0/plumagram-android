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
 * File created on 03/05/2015 at 10:39
 */
package org.thunderdog.challegram.data;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.SparseIntArray;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.Toast;

import androidx.annotation.AnyThread;
import androidx.annotation.CallSuper;
import androidx.annotation.ColorInt;
import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.annotation.UiThread;
import androidx.collection.LongSparseArray;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.drinkmore.Tracer;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.chat.MessageQuickActionSwipeHelper;
import org.thunderdog.challegram.component.chat.MessageResize;
import org.thunderdog.challegram.component.chat.MessageResizeRules;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.MessageViewGroup;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.component.chat.ReplyComponent;
import org.thunderdog.challegram.component.chat.StickyElements;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.config.Device;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.loader.DoubleImageReceiver;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.loader.gif.GifFile;
import org.thunderdog.challegram.loader.gif.GifReceiver;
import org.thunderdog.challegram.mediaview.MediaViewThumbLocation;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.ReactionsOverlayView;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.MessageEditMediaPending;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.telegram.TdlibDelegate;
import org.thunderdog.challegram.telegram.TdlibEmojiManager;
import org.thunderdog.challegram.telegram.TdlibForumTopicManager;
import org.thunderdog.challegram.telegram.TdlibSender;
import org.thunderdog.challegram.telegram.TdlibThread;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.PorterDuffColorId;
import org.thunderdog.challegram.theme.PropertyId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeManager;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Icons;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import me.vkryl.android.ViewUtils;
import org.thunderdog.challegram.ui.FeatureToggles;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.TranslationControllerV2;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.EmojiStatusHelper;
import org.thunderdog.challegram.util.LanguageDetector;
import org.thunderdog.challegram.util.NonBubbleEmojiLayout;
import org.thunderdog.challegram.util.ReactionsCounterDrawable;
import org.thunderdog.challegram.util.TranslationCounterDrawable;
import org.thunderdog.challegram.util.text.BlockSwitches;
import org.thunderdog.challegram.util.text.Counter;
import org.thunderdog.challegram.util.text.Highlight;
import org.thunderdog.challegram.util.text.Letters;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSet;
import org.thunderdog.challegram.util.text.TextColorSetOverride;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.util.text.TextEntityCustom;
import org.thunderdog.challegram.util.text.TextMedia;
import org.thunderdog.challegram.util.text.TextPart;
import org.thunderdog.challegram.util.text.TextStyleProvider;
import org.thunderdog.challegram.util.text.TextWrapper;
import org.thunderdog.challegram.v.MessagesRecyclerView;
import org.thunderdog.challegram.widget.ShadowView;
import org.thunderdog.challegram.widget.SimplestCheckBox;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.SdkVersion;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.ClickHelper;
import me.vkryl.android.util.InvalidateContentProvider;
import me.vkryl.android.util.MultipleViewProvider;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.DateUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.collection.LongList;
import me.vkryl.core.collection.LongSet;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.FutureBool;
import me.vkryl.core.lambda.RunnableBool;
import me.vkryl.core.lambda.RunnableData;
import me.vkryl.core.reference.ReferenceList;
import tgx.td.ChatId;
import tgx.td.MessageId;
import tgx.td.Td;
import tgx.td.TdExt;
import tgx.td.data.MessageWithProperties;

public abstract class TGMessage implements InvalidateContentProvider, TdlibDelegate, FactorAnimator.Target, Comparable<TGMessage>, Counter.Callback, TGAvatars.Callback, TranslationsManager.Translatable, TdlibForumTopicManager.Observer {
  private static final int MAXIMUM_CHANNEL_MERGE_TIME_DIFF = 150;
  private static final int MAXIMUM_COMMON_MERGE_TIME_DIFF = 900;
  private static final int TGX101_BUBBLE_MERGE_TIME_DIFF = 5 * 60; // Telegram's: neighbours at most 5 minutes apart

  protected static final long TEXT_CROSS_FADE_DURATION_MS = 200L;

  private static final int MAXIMUM_CHANNEL_MERGE_COUNT = 19;
  private static final int MAXIMUM_COMMON_MERGE_COUNT = 14;

  private static final int MESSAGE_FLAG_READ = 1;
  private static final int MESSAGE_FLAG_IS_BOTTOM = 1 << 1;
  private static final int MESSAGE_FLAG_HAS_OLDER_MESSAGE = 1 << 2;
  private static final int MESSAGE_FLAG_IS_THREAD_HEADER = 1 << 3;
  private static final int MESSAGE_FLAG_BELOW_HEADER = 1 << 4;
  private static final int MESSAGE_FLAG_FORCE_AVATAR = 1 << 5; // FIXME conflicts with FLAG_LAYOUT_BUILT
  private static final int MESSAGE_FLAG_FIRST_UNREAD = 1 << 14;

  private static final int FLAG_LAYOUT_BUILT = 1 << 5;
  private static final int FLAG_MERGE_FORWARD = 1 << 6;
  private static final int FLAG_MERGE_BOTTOM = 1 << 7;
  private static final int FLAG_HEADER_ENABLED = 1 << 8;
  private static final int FLAG_SHOW_TICKS = 1 << 9;
  private static final int FLAG_SHOW_BADGE = 1 << 10;
  private static final int FLAG_SHOW_DATE = 1 << 11;
  private static final int FLAG_EXTRA_PADDING = 1 << 12;
  private static final int FLAG_IGNORE_REACTIONS_VIEW = 1 << 13;
  private static final int FLAG_HIDE_MEDIA = 1 << 17;
  private static final int FLAG_VIEWED = 1 << 18;
  private static final int FLAG_DATE_FAKE_BOLD = 1 << 19;
  private static final int FLAG_NO_UNREAD = 1 << 20;
  private static final int FLAG_ATTACHED = 1 << 21;
  private static final int FLAG_EVENT_LOG = 1 << 22;
  private static final int FLAG_BELOW_ALL_MESSAGES = 1 << 24;
  private static final int FLAG_SELF_CHAT = 1 << 25;
  private static final int FLAG_IGNORE_SWIPE = 1 << 26;
  private static final int FLAG_READY_QUICK_LEFT = 1 << 27;
  private static final int FLAG_READY_QUICK_RIGHT = 1 << 28;
  private static final int FLAG_UNSUPPORTED = 1 << 29;
  private static final int FLAG_ERROR = 1 << 30;
  private static final int FLAG_BEING_ADDED = 1 << 31;

  protected TdApi.Message msg;
  protected final TdApi.SponsoredMessage sponsoredMessage;
  private int flags;

  protected int mergeTime, mergeIndex;

  protected int width;
  protected int height;

  protected String time;

  protected @NonNull final TdlibSender sender;

  private final TdlibForumTopicManager.Key forumTopicKey;
  private TdApi.ForumTopicInfo topicInfo;
  private boolean topicObserverRegistered;

  protected @Nullable final String viaBotUsername;
  protected TGSource forwardInfo;
  protected ReplyComponent replyData;
  protected TGInlineKeyboard inlineKeyboard;
  protected final TGReactions messageReactions;
  protected final TGCommentButton commentButton;
  protected MessageQuickActionSwipeHelper swipeHelper;

  // header values

  private String date;
  private @Nullable TdlibAccentColor hAuthorAccentColor;
  private @Nullable Text hAuthorNameT, hPsaTextT, hAuthorChatMark;
  private @Nullable Text hAdminNameT;
  private @Nullable Letters uBadge;
  private EmojiStatusHelper.EmojiStatusDrawable hAuthorEmojiStatus;

  // counters

  private final Counter viewCounter, replyCounter, shareCounter, isPinned, isEdited, isRestricted, isUnsupported;
  private Counter shrinkedReactionsCounter, reactionsCounter;
  private final ReactionsCounterDrawable reactionsCounterDrawable;
  private final Counter isChannelHeaderCounter;

  private boolean translatedCounterForceShow;
  private final Counter isTranslatedCounter;
  private final TranslationCounterDrawable isTranslatedCounterDrawable;

  // counter last-draw positions

  private final RectF isChannelHeaderCounterLastDrawRect = new RectF();
  private final RectF isTranslatedCounterLastDrawRect = new RectF();
  private final RectF isRestrictedCounterLastDrawRect = new RectF();
  private final RectF isEditedCounterLastDrawRect = new RectF();


  // forward values

  private String fTime;
  private TdlibAccentColor fAuthorNameAccentColor;
  private Text fAuthorNameT, fPsaTextT;
  private float fTimeWidth;

  // positions and sizes

  private int pBadgeX, pBadgeIconX;

  private int pRealContentX, pRealContentMaxWidth;
  private int leftContentEdge, topContentEdge, bottomContentEdge, rightContentEdge;
  private float lastMergeRadius, lastDefaultRadius;
  private int pContentX, pContentY, pContentMaxWidth;
  private int timeAddedHeight;
  private final FactorAnimator timeExpandValue = new FactorAnimator(0, new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      if (BitwiseUtils.hasFlag(flags, FLAG_LAYOUT_BUILT)) {
        if (useBubbles() && !useReactionBubbles()) {
          int height = getHeight();
          buildBubble(false);
          if (getHeight() != height) {
            requestLayout();
          }
        }
      }
      invalidate();
    }
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 200L);

  // TGx101 (user 2026-12-08 «делай как в эталоне, чтобы было плавно»): an edited text changes the bubble's width — in the
  // reference it glides there over ~7 frames, here it snapped in one. Right after a content change (an edit waiting for the
  // server, the server's version, a new text) the width glides; everything else (resize, first layout) stays immediate
  private int tgx101WidthTarget = -1;
  private long tgx101WidthGlideUntil;
  private final FactorAnimator tgx101WidthValue = new FactorAnimator(1, new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      if (BitwiseUtils.hasFlag(flags, FLAG_LAYOUT_BUILT) && useBubbles()) {
        buildBubble(false);
      }
      invalidate();
    }
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 220L);

  protected final void tgx101GlideWidthSoon () {
    tgx101WidthGlideUntil = android.os.SystemClock.uptimeMillis() + 1500;
  }

  private int pTimeLeft, pTimeWidth;
  private int pClockLeft, pClockTop;
  private int pTicksLeft, pTicksTop;
  private int pDateWidth;
  private int lastDrawReactionsX, lastDrawReactionsY;

  private final Path bubblePath, bubbleClipPath;
  private float topRightRadius, topLeftRadius, bottomLeftRadius, bottomRightRadius;

  /** TGx101: the bubble's corners {top left, top right, bottom right, bottom left} — the reply's wash copies them */
  public final float[] tgx101BubbleCorners () {
    return new float[] {topLeftRadius, topRightRadius, bottomRightRadius, bottomLeftRadius};
  }
  protected final RectF bubblePathRect, bubbleClipPathRect;

  private boolean needSponsorSmallPadding;

  protected final MessagesManager manager;
  protected final Tdlib tdlib;
  protected final MultipleViewProvider currentViews;
  protected final MultipleViewProvider overlayViews;

  private TdApi.AvailableReactions messageAvailableReactions;

  // Reaction draw mode

  public static final int REACTIONS_DRAW_MODE_BUBBLE = 0;
  public static final int REACTIONS_DRAW_MODE_FLAT = 1;
  public static final int REACTIONS_DRAW_MODE_ONLY_ICON = 2;

  private final TranslationsManager mTranslationsManager;

  protected TGMessage (MessagesManager manager, TdApi.Message msg) {
    this(manager, msg, null, false);
  }

  protected TGMessage (MessagesManager manager, TdApi.SponsoredMessage sponsoredMessage, long inChatId, boolean isBelowAllMessages) {
    this(manager, toFakeMessage(manager, inChatId, sponsoredMessage), sponsoredMessage, isBelowAllMessages);
  }

  private TGMessage (MessagesManager manager, TdApi.Message msg, @Nullable TdApi.SponsoredMessage sponsoredMessage, boolean isBelowAllMessages) {
    if (!initialized) {
      synchronized (TGMessage.class) {
        if (!initialized) {
          init();
        }
      }
    }
    initPaints();

    this.manager = manager;
    this.tdlib = manager.controller().tdlib();

    TdApi.MessageTopic topicId = msg.topicId;
    if (topicId != null && topicId.getConstructor() == TdApi.MessageTopicForum.CONSTRUCTOR) {
      this.forumTopicKey = new TdlibForumTopicManager.Key(msg.chatId, ((TdApi.MessageTopicForum) topicId).forumTopicId);
    } else {
      this.forumTopicKey = null;
    }

    this.mTranslationsManager = new TranslationsManager(tdlib, this, this::setTranslatedStatus, this::setTranslationResult, this::showTranslateErrorMessageBubbleMode);

    this.bubblePath = new Path();
    this.bubblePathRect = new RectF();
    this.bubbleClipPath = new Path();
    this.bubbleClipPathRect = new RectF();

    this.swipeHelper = new MessageQuickActionSwipeHelper(this);
    this.currentViews = new MultipleViewProvider();
    this.currentViews.setContentProvider(this);
    this.msg = msg;
    this.tgx101MadeAt = android.os.SystemClock.uptimeMillis();
    org.thunderdog.challegram.Tgx101Diag.messageMade(msg.chatId, msg.id, getClass().getSimpleName());
    this.sponsoredMessage = sponsoredMessage;
    this.flags |= BitwiseUtils.optional(FLAG_BELOW_ALL_MESSAGES, isBelowAllMessages);
    this.messageReactions = new TGReactions(this, tdlib, msg.interactionInfo != null ? tgx101VisibleReactions(msg, msg.interactionInfo.reactions) : null, new TGReactions.MessageReactionsDelegate() {
      @Override
      public void onClick (View v, TGReactions.MessageReactionEntry entry) {
        boolean hasReaction = messageReactions.hasReaction(entry.getReactionType());
        if (Config.DISABLE_ANONYMOUS_NON_OWNER_REACTIONS && !hasReaction && tdlib.isAnonymousAdminNonCreator(msg.chatId)) {
          showReactionBubbleTooltip(v, entry, Lang.getString(R.string.error_ANONYMOUS_REACTIONS_DISABLED));
        } else if (!Config.PROTECT_ANONYMOUS_REACTIONS || hasReaction || messagesController().callNonAnonymousProtection(getId() + entry.hashCode(), TGMessage.this, getReactionBubbleLocationProvider(entry))) {
          boolean needAnimation = messageReactions.toggleReaction(entry.getReactionType(), false, false, handler(v, entry, () -> {
          }));
          if (needAnimation) {
            scheduleSetReactionAnimation(new NextReactionAnimation(entry.getTGReaction(), NextReactionAnimation.TYPE_CLICK));
          }
        }
      }

      @Override
      public void onLongClick (View v, TGReactions.MessageReactionEntry entry) {
        loadAvailableReactions(() -> {
          loadAllMessageProperties(() -> {
            if (canGetAddedReactions()) {
              MessagesController m = messagesController();
              m.showMessageAddedReactions(TGMessage.this, entry.getReactionType());
            } else {
              showReactionBubbleTooltip(v, entry, Lang.getString(R.string.ChannelReactionsAnonymous));
            }
          });
        });
      }

      @Override
      public void onRebuildRequested () {
        runOnUiThreadOptional(() -> {
          if (isLayoutBuilt()) {
            updateInteractionInfo(true);
          }
        });
      }

      @Override
      public void onInvalidateReceiversRequested () {
        runOnUiThreadOptional(() -> {
          invalidateReactionFilesReceiver();
        });
      }
    });
    this.commentButton = new TGCommentButton(this);

    if (isSponsoredMessage()) {
      this.sender = new TdlibSender(tdlib, msg.chatId, sponsoredMessage);
    } else {
      TdApi.MessageSender sender = msg.senderId;
      if (sender == null) {
        throw new IllegalArgumentException();
      }
      if (tdlib.isSelfChat(msg.chatId)) {
        flags |= FLAG_SELF_CHAT;
        if (msg.forwardInfo != null) {
          switch (msg.forwardInfo.origin.getConstructor()) {
            case TdApi.MessageOriginUser.CONSTRUCTOR:
              sender = new TdApi.MessageSenderUser(((TdApi.MessageOriginUser) msg.forwardInfo.origin).senderUserId);
              break;
            case TdApi.MessageOriginChat.CONSTRUCTOR:
              sender = new TdApi.MessageSenderChat(((TdApi.MessageOriginChat) msg.forwardInfo.origin).senderChatId);
              break;
            case TdApi.MessageOriginChannel.CONSTRUCTOR:
              TdApi.MessageOriginChannel info = (TdApi.MessageOriginChannel) msg.forwardInfo.origin;
              /*FIXME?
                 if (!Td.hasMessageSource(msg.forwardInfo)) {
                msg.forwardInfo.source = new TdApi.ForwardSource(info.chatId, info.messageId, null, "", 0, false);
              }*/
              break;
            case TdApi.MessageOriginHiddenUser.CONSTRUCTOR:
              break;
          }
        }
      }
      this.sender = new TdlibSender(tdlib, msg.chatId, sender, manager, !msg.isOutgoing && isDemoChat());
    }

    this.isPinned = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .callback(this)
      .drawable(R.drawable.deproko_baseline_pin_14, 14f, 0f, Gravity.CENTER_HORIZONTAL)
      .build();
    this.isEdited = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .callback(this)
      .drawable(R.drawable.baseline_edit_12, 12f, 0f, Gravity.CENTER_HORIZONTAL)
      .build();
    this.isEdited.showHide(true, false);
    this.isRestricted = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .callback(this)
      .drawable(R.drawable.baseline_warning_14, 14f, 0f, Gravity.CENTER_HORIZONTAL)
      .colorSet(() -> Theme.getColor(ColorId.messageNegativeLine))
      .build();
    this.isRestricted.showHide(true, false);
    this.isUnsupported = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .callback(this)
      .drawable(R.drawable.baseline_info_14, 14f, 0f, Gravity.CENTER_HORIZONTAL)
      .build();
    this.isUnsupported.showHide(true, false);
    this.isChannelHeaderCounter = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .callback(this)
      .drawable(R.drawable.baseline_bullhorn_16, 16f, 0, Gravity.CENTER_HORIZONTAL)
      .build();
    if (msg.isChannelPost || (msg.forwardInfo != null && (
        msg.forwardInfo.origin.getConstructor() == TdApi.MessageOriginChannel.CONSTRUCTOR ||
        TD.getViewCount(msg.interactionInfo) > 1 ||
        tdlib.isChannel(msg.forwardInfo.source) ||
        this.sender.isChannel()
    ))) {
      this.viewCounter = new Counter.Builder()
        .noBackground()
        .allBold(false)
        .textSize(useBubbles() ? 11f : 12f)
        .callback(this)
        .colorSet(this::getTimePartTextColor)
        .drawable(R.drawable.baseline_visibility_14, 14f, 3f, Gravity.LEFT)
        .build();
    } else {
      this.viewCounter = null;
    }
    this.replyCounter = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .textSize(useBubbles() ? 11f : 12f)
      .callback(this)
      .colorSet(this::getTimePartTextColor)
      .drawable(R.drawable.baseline_reply_14, 14f, 3f, Gravity.LEFT)
      .build();
    this.shareCounter = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .textSize(useBubbles() ? 11f : 12f)
      .callback(this)
      .colorSet(this::getTimePartTextColor)
      .drawable(R.drawable.baseline_share_arrow_14, 14f, 3f, Gravity.LEFT)
      .build();
    this.reactionsCounterDrawable = new ReactionsCounterDrawable(messageReactions.getReactionsAnimator());
    this.reactionsCounter = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .callback(this)
      .textSize(useBubbles() ? 11f : 12f)
      .colorSet(() -> messageReactions.hasChosen() ? Theme.getColor(ColorId.badge) : this.getTimePartTextColor())
      .build();
    this.shrinkedReactionsCounter = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .callback(this)
      .colorSet(() -> messageReactions.hasChosen() ? Theme.getColor(ColorId.badge) : Theme.getColor(ColorId.iconLight))
      .drawable(R.drawable.baseline_favorite_14, 14f, 0f, Gravity.CENTER_HORIZONTAL)
      .build();

    this.isTranslatedCounterDrawable = new TranslationCounterDrawable(Drawables.get(R.drawable.baseline_translate_14));
    this.isTranslatedCounterDrawable.setColors(
      msg.isOutgoing ? ColorId.bubbleOut_time : ColorId.bubbleIn_time,
      msg.isOutgoing ? ColorId.bubbleOut_time : ColorId.bubbleIn_time,
      msg.isOutgoing ? ColorId.bubbleOut_textLink : ColorId.bubbleIn_textLink
    );
    this.isTranslatedCounter = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .callback(this)
      .drawable(isTranslatedCounterDrawable, 3f, Gravity.LEFT)
      .build();

    updateInteractionInfo(false);

    this.time = genTime();

    if (msg.viaBotUserId != 0) {
      TdApi.User viaBot = tdlib.cache().user(msg.viaBotUserId);
      if (viaBot != null && Td.hasUsername(viaBot)) {
        this.viaBotUsername = "@" + Td.primaryUsername(viaBot);
      } else {
        this.viaBotUsername = null;
      }
    } else {
      this.viaBotUsername = null;
    }

    if (needViewGroup()) {
      overlayViews = new MultipleViewProvider();
      overlayViews.setContentProvider(this);
    } else {
      overlayViews = null;
    }

    if (useForward() || forceForwardOrImportInfo()) {
      loadForward();
    }

    ThreadInfo messageThread = messagesController().getMessageThread();
    if (msg.replyTo != null && (messageThread == null || !messageThread.isRootMessage(msg.replyTo)) && !(msg.content != null && msg.content.getConstructor() == TdApi.MessageGiveawayWinners.CONSTRUCTOR)) {
      if (msg.replyTo.getConstructor() == TdApi.MessageReplyToMessage.CONSTRUCTOR) { // TODO: support replies to stories
        loadReply();
      }
    }

    if (isHot() && needHotTimer() && isHotOpened()) {
      startHotTimer(false);
    }

    computeQuickButtons();
    checkHighlightedText();

    UI.post(() -> updateReactionAvatars(false));

    this.isHiddenByFilter = new BoolAnimator(IS_HIDDEN_BY_MESSAGE_FILTER_ANIMATOR_ID, (a, b, c, d) -> {
      if (BitwiseUtils.hasFlag(flags, FLAG_LAYOUT_BUILT)) {
        notifyBubbleChanged();
        invalidate();
      }
    }, AnimatorUtils.DECELERATE_INTERPOLATOR, 320L);
  }

  private static @NonNull <T> T nonNull (@Nullable T value) {
    if (value == null) {
      throw new IllegalArgumentException("TDLib bug");
    }
    return value;
  }

  @Override
  public final BaseActivity context () {
    return manager.controller().context();
  }

  @Override
  public final Tdlib tdlib () {
    return tdlib;
  }

  public final MessagesManager manager () {
    return manager;
  }

  public final MessagesController messagesController () {
    return manager.controller();
  }

  public final ViewController<?> controller () {
    return messagesController().getParentOrSelf();
  }

  public final void navigateTo (ViewController<?> c) {
    if (!controller().navigateTo(c))
      c.destroy();
  }

  // Value Generators

  private String genTime () {
    if (isEventLog()) {
      return Lang.getRelativeTimestampShort(msg.date, TimeUnit.SECONDS);
    } else if (isSponsoredMessage()) {
      return Lang.getString(sponsoredMessage.isRecommended ? R.string.RecommendedSign : R.string.SponsoredSign);
    }
    StringBuilder b = new StringBuilder();
    String signature;
    if (isChannel() && !StringUtils.isEmpty(msg.authorSignature)) {
      signature = msg.authorSignature;
    } else if (forceForwardOrImportInfo() && msg.forwardInfo != null) {
      switch (msg.forwardInfo.origin.getConstructor()) {
        case TdApi.MessageOriginChannel.CONSTRUCTOR:
          signature = ((TdApi.MessageOriginChannel) msg.forwardInfo.origin).authorSignature;
          break;
        case TdApi.MessageOriginChat.CONSTRUCTOR:
          signature = ((TdApi.MessageOriginChat) msg.forwardInfo.origin).authorSignature;
          break;
        default:
          signature = null;
          break;
      }
    } else {
      signature = null;
    }
    if (!StringUtils.isEmpty(signature)) {
      if (Fonts.isLtrCharSupported()) {
        b.append(Strings.LTR_CHAR);
      }
      b.append(Strings.limit(signature, 18));
      if (Fonts.isLtrCharSupported()) {
        b.append(Strings.LTR_CHAR);
      }
      b.append(", ");
    }
    if (!useBubbles() && needAdminSign()) {
      b.append(getAdministratorSign()).append(" ");
    }
    if (isImported()) {
      b.append(Lang.getString(R.string.ImportedSign)).append(" ");
    }
    if (TD.isFailed(msg)) {
      b.append(Lang.getString(R.string.failed));
    } else if (isScheduled()) {
      int date = msg.schedulingState.getConstructor() == TdApi.MessageSchedulingStateSendAtDate.CONSTRUCTOR ? ((TdApi.MessageSchedulingStateSendAtDate) msg.schedulingState).sendDate : 0;
      if (date != 0) {
        b.append(Lang.time(date, TimeUnit.SECONDS));
      }
    } else if ((flags & FLAG_SELF_CHAT) != 0 && !isOutgoing() && msg.forwardInfo != null) {
      int date = replaceTimeWithEditTime() ? msg.editDate : msg.date;
      final int forwardOrImportDate = getForwardOrImportDate();
      if (forwardOrImportDate != 0)
        date = forwardOrImportDate;
      if (date != 0) {
        b.append(Lang.getRelativeTimestampShort(date, TimeUnit.SECONDS));
      }
    } else if (forceForwardOrImportInfo() && getForwardOrImportDate() != 0) {
      int date = getForwardOrImportDate();
      b.append(DateUtils.isSameDay(date, msg.date) ? Lang.time(date, TimeUnit.SECONDS) : Lang.getRelativeTimestampShort(date, TimeUnit.SECONDS));
    } else {
      int date = replaceTimeWithEditTime() ? msg.editDate : msg.date;
      if (date != 0) {
        b.append(Lang.time(date, TimeUnit.SECONDS));
      }
    }

    return b.toString();
  }

  private String genForwardTime () {
    if (!useForward()) {
      return null;
    }
    if (msg.forwardInfo == null) {
      return null;
    }
    // TGx101 (user 2026-10-25 «дату, время не ставь»): «16 окт.», not «16 окт. в 16:44»
    if (useBubbles()) {
      // user 2026-11-21 «Дату сократи до цифр. 30.06.26»
      return new java.text.SimpleDateFormat("dd.MM.yy", java.util.Locale.ROOT).format(new java.util.Date(msg.forwardInfo.date * 1000L));
    }
    return Lang.dateFullShort(msg.forwardInfo.date, TimeUnit.SECONDS);
  }

  public int getForwardTimeStamp () {
    if (msg.forwardInfo == null) {
      return -1;
    }

    return msg.forwardInfo.date;
  }

  // Other

  private String genDate () {
    if (isDemoChat() && (flags & MESSAGE_FLAG_HAS_OLDER_MESSAGE) == 0) {
      return Lang.getString(R.string.ChatPreview);
    }
    if (isScheduled()) {
      switch (msg.schedulingState.getConstructor()) {
        case TdApi.MessageSchedulingStateSendWhenOnline.CONSTRUCTOR:
          return Lang.getString(R.string.ScheduledUntilOnline);
        case TdApi.MessageSchedulingStateSendAtDate.CONSTRUCTOR: {
          int date = ((TdApi.MessageSchedulingStateSendAtDate) msg.schedulingState).sendDate;
          if (DateUtils.isToday(date, TimeUnit.SECONDS)) {
            return Lang.getString(R.string.ScheduledToday);
          } else if (DateUtils.isTomorrow(date, TimeUnit.SECONDS)) {
            return Lang.getString(R.string.ScheduledTomorrow);
          } else {
            return Lang.getString(R.string.ScheduledDate, Lang.getDate(date, TimeUnit.SECONDS));
          }
        }
      }
    }
    if (isEventLog()) {
      return Lang.getRelativeTimestamp(getComparingDate(), TimeUnit.SECONDS);
    }
    return Lang.getDate(getComparingDate(), TimeUnit.SECONDS);
  }

  public final void forceAvatarWhenMerging (boolean value) {
    flags = BitwiseUtils.setFlag(flags, MESSAGE_FLAG_FORCE_AVATAR, value);
  }

  public final boolean mergeWith (@Nullable TGMessage top, boolean isBottom) {
    if (top != null) {
      top.setNeedExtraPadding(false);
      top.setNeedExtraPresponsoredPadding(isSponsoredMessage() && BitwiseUtils.hasFlag(flags, FLAG_BELOW_ALL_MESSAGES));
      flags |= MESSAGE_FLAG_HAS_OLDER_MESSAGE;
    } else {
      flags &= ~MESSAGE_FLAG_HAS_OLDER_MESSAGE;
    }
    if (isBottom) {
      setNeedExtraPadding(true);
    }

    boolean isBelowHeader = top != null && top.isThreadHeader();
    flags = BitwiseUtils.setFlag(flags, MESSAGE_FLAG_BELOW_HEADER, isBelowHeader);
    updateShowBadge();
    updateBadgeText();

    setIsBottom(true);

    if (top == null || top.isThreadHeader() != isThreadHeader() || !(isEventLog() ? needHideEventDate() || (DateUtils.isSameHour(top.getComparingDate(), getComparingDate()) /*|| !(msg.content instanceof TdApiExt.MessageChatEvent)*/) : DateUtils.isSameDay(top.getComparingDate(), getComparingDate()))) {
      if (top != null) {
        top.setIsBottom(true);
      }
      setHeaderEnabled(!headerDisabled());
      if ((top != null || getDate() != 0 || isScheduled()) && !isSponsoredMessage() && (!isBelowHeader || messagesController().areScheduledOnly())) {
        flags |= FLAG_SHOW_DATE;
        setDate(genDate());
      } else {
        flags &= ~FLAG_SHOW_DATE;
      }
      return false;
    }

    flags &= ~FLAG_SHOW_DATE;

    boolean useBubbles = useBubbles();
    boolean isChannel = isChannel();

    TdApi.Message topMessage = top.getMessage();
    if (top.headerDisabled() || top.isSponsoredMessage() != isSponsoredMessage() || (flags & FLAG_SHOW_BADGE) != 0 || !tdlib.isSameSender(topMessage, msg) || !TD.isSameSource(topMessage, msg, forceForwardOrImportInfo()) || topMessage.viaBotUserId != msg.viaBotUserId || !StringUtils.equalsOrBothEmpty(topMessage.authorSignature, msg.authorSignature) || mergeDisabled() || tgx101OtherTopic(topMessage) || (useBubbles ? top.isOutgoingBubble() != isOutgoingBubble() : top.getMessage().mediaAlbumId != msg.mediaAlbumId || msg.mediaAlbumId != 0)) {
      setHeaderEnabled(!headerDisabled());
      top.setIsBottom(true);
      return false;
    }

    int maxTimeDiff, maxIndex;

    if (isEventLog()) {
      maxTimeDiff = MAXIMUM_COMMON_MERGE_TIME_DIFF;
      maxIndex = Integer.MAX_VALUE;
    } else if (useBubbles()) {
      maxTimeDiff = /*isChannel() ? MAXIMUM_CHANNEL_MERGE_TIME_DIFF :*/ MAXIMUM_COMMON_MERGE_TIME_DIFF;
      maxIndex = Integer.MAX_VALUE;
    } else if (isChannel) {
      maxTimeDiff = MAXIMUM_CHANNEL_MERGE_TIME_DIFF;
      maxIndex = MAXIMUM_CHANNEL_MERGE_COUNT;
    } else {
      maxTimeDiff = MAXIMUM_COMMON_MERGE_TIME_DIFF;
      maxIndex = MAXIMUM_COMMON_MERGE_COUNT;
    }

    // TGx101 (user 2026-12-10 23:30 «у них отступы от медиа, у нас прям вплотную»; an album at 23:19, a text at 23:27): Telegram
    // groups a bubble with the one above only when they are at most 5 minutes apart, each with its neighbour — ours took
    // 15 minutes from the group's first message, so messages sent 8 minutes apart stood glued together
    final boolean tgx101InTime = useBubbles() && !isEventLog()
      ? Math.abs(msg.date - top.msg.date) <= TGX101_BUBBLE_MERGE_TIME_DIFF
      : msg.date - top.getMergeTime() < maxTimeDiff;
    if (!(useBubbles && isChannel && msg.forwardInfo != null && msg.forwardInfo.origin.getConstructor() == TdApi.MessageOriginUser.CONSTRUCTOR) &&
      tgx101InTime && top.getMergeIndex() < maxIndex) {
      flags &= ~FLAG_HEADER_ENABLED;
      mergeTime = top.getMergeTime();
      mergeIndex = top.getMergeIndex() + 1;
      if (top.isForward() && isForward()) {
        flags |= FLAG_MERGE_FORWARD;
        top.setMergeBottom(true);
      } else {
        flags &= ~FLAG_MERGE_FORWARD;
        top.setMergeBottom(false);
      }
      if (isOutgoing()) {
        if (!headerDisabled() && !isChannel && ((isSending() || isUnread()) != (top.isUnread() || top.isSending()))) {
          flags |= FLAG_SHOW_TICKS;
        } else {
          flags &= ~FLAG_SHOW_TICKS;
        }
      }

      top.setIsBottom(false);
      return true;
    }

    setHeaderEnabled(!headerDisabled());
    top.setIsBottom(true);

    return false;
  }

  private static boolean showUnreadAlways (TGMessage msg) {
    return msg instanceof TGMessageMedia || msg instanceof TGMessageSticker;
  }

  protected boolean headerDisabled () {
    return false;
  }

  protected boolean disableBubble () {
    return false;
  }

  protected final boolean useBubble () {
    return useBubbles() && (!disableBubble() || useForward());
  }

  /** TGx101: the reply lies inside the bubble above the content — its wash may span the bubble's width */
  public final boolean tgx101ReplyInsideBubble () {
    return useBubble() && !separateReplyFromBubble() && !alignReplyHorizontally();
  }

  protected boolean separateReplyFromBubble () {
    return false;
  }

  protected boolean mergeDisabled () {
    return false;
  }

  public boolean hasHeader () {
    return !headerDisabled() && (flags & FLAG_HEADER_ENABLED) != 0;
  }

  protected int getSmallestMaxContentWidth () {
    return Math.min(pRealContentMaxWidth, Screen.smallestSide() - xPaddingRight - pRealContentX);
  }

  protected int getSmallestMaxContentHeight () {
    return (int) ((float) getSmallestMaxContentWidth() * 1.24f);
  }

  protected static int getEstimatedContentMaxWidth () {
    return Screen.smallestSide() - xPaddingRight - xContentLeft;
  }

  // Layout

  private int computeBubbleLeft () {
    if (tgx101Journal() && !isOutgoing()) return tgx101JournalEdgeToEdge() ? 0 : Screen.dp(6f); // «Journal»: equal gaps; photos edge to edge
    final int x;
    if (needAvatar() && !isOutgoing()) {
      x = Screen.dp(8f) + Screen.dp(40f); // TGx101: beside an avatar the gap stays as it was (the edge gap grew to 12 dp)
    } else {
      x = Device.NEED_BIGGER_BUBBLE_OFFSETS ? xBubbleLeft2 : xBubbleLeft1;
    }
    return x;
  }

  private int computeBubbleTop () {
    return getHeaderPadding() + getBubbleViewPaddingTop();
  }

  private int getAuthorWidth () {
    return hAuthorNameT != null ?
      hAuthorNameT.getWidth() + (hAuthorEmojiStatus != null ? hAuthorEmojiStatus.getWidth(Screen.dp(3)) : 0) + (hAuthorChatMark != null ? hAuthorChatMark.getWidth() + Screen.dp(16f) : 0) :
      needName(true) ? -Screen.dp(3f) : 0;
  }

  private int computeBubbleWidth () {
    final int contentWidth = getContentWidth();
    int width = contentWidth;
    if (allowMessageHorizontalExtend()) {
      if (replyData != null && !alignReplyHorizontally()) {
        width = Math.max(width, replyData.width(!useBubble()));
      }
      if (needName(true) && (flags & FLAG_HEADER_ENABLED) != 0) {
        int nameWidth = getAuthorWidth();
        if (needAdminSign() && hAdminNameT != null) {
          nameWidth += hAdminNameT.getWidth();
        }
        if (needDrawChannelIconInHeader() && hAuthorNameT != null) {
          nameWidth += isChannelHeaderCounter.getScaledWidth(Screen.dp(5));
        }
        width = Math.max(width, nameWidth);
      }
      if (hasFooter()) {
        width = Math.max(width, getFooterWidth());
      }
    }

    if (useForward()) {
      if (allowMessageHorizontalExtend()) {
        boolean isPsa = isPsa() && !forceForwardOrImportInfo();
        float forwardWidth = Math.max((isPsa && fPsaTextT != null ? fAuthorNameT.getWidth() : fAuthorNameT != null ? fAuthorNameT.getWidth() : 0)
          + fTimeWidth + Screen.dp(6f)
          + (getViewCountMode() == VIEW_COUNT_FORWARD ? viewCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN)) + shareCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN)) : 0),
          isPsa && fPsaTextT != null && fAuthorNameT != null ? fAuthorNameT.getWidth() : 0)
          + (replyData != null ? xTextPadding : 0);
        if (tgx101FwdCard()) {
          forwardWidth = Math.max(tgx101FwdLabelWidth() + (TGX101_FWD_DATE ? fTimeWidth + Screen.dp(12f) : 0), Screen.dp(TGX101_FWD_AVATAR + 6f) + (fAuthorNameT != null ? fAuthorNameT.getWidth() : 0));
        }
        width = Math.max(width, Math.max(contentWidth + tgx101FwdIndent(), (int) (forwardWidth + tgx101FwdIndent())));
      } else {
        width = Math.max(width, contentWidth + tgx101FwdIndent());
      }
    }

    if (commentButton.isVisible() && commentButton.isInline()) {
      if (allowMessageHorizontalExtend()) {
        float commentButtonWidth = commentButton.getAnimatedWidth(0, 1f);
        if (commentButtonWidth > width) {
          width = Math.round(MathUtils.fromTo(width, commentButtonWidth, commentButton.getVisibility()));
        }
      }
    }

    if (tgx101Feed() && !isOutgoing()) {
      width = Math.max(width, pRealContentMaxWidth); // a card across the whole width
    }
    return width; //  + getBubblePaddingLeft() + getBubblePaddingRight();
  }

  protected final boolean useForward () {
    // && !((flags & FLAG_SELF_CHAT) == 0 && msg.forwardInfo.origin.getConstructor() != TdApi.MessageOriginChannel.CONSTRUCTOR && msg.content != null && msg.content.getConstructor() == TdApi.MessageAudio.CONSTRUCTOR)
    return msg.forwardInfo != null && (!useBubbles() || !separateReplyFromBubble()) && !forceForwardOrImportInfo();
  }



  //

  private static final int IS_HIDDEN_BY_MESSAGE_FILTER_ANIMATOR_ID = 2;

  private static final int HIDDEN_BY_MESSAGE_FILTER_HEIGHT = 35;

  private final BoolAnimator isHiddenByFilter;

  public void setIsHiddenByMessagesFilter (boolean hidden, boolean animated) {
    isHiddenByFilter.setValue(hidden && !isSponsoredMessage(), BitwiseUtils.hasFlag(flags, FLAG_LAYOUT_BUILT) && currentViews.hasAnyTargetToInvalidate() && UI.inUiThread() && controller() != null && controller().isFocused() && animated);
  }

  public boolean isHiddenByMessagesFilter () {
    return isHiddenByFilter.getValue();
  }



  private static final int VIEW_COUNT_HIDDEN = 0;
  private static final int VIEW_COUNT_MAIN = 1;
  private static final int VIEW_COUNT_FORWARD = 2;

  private int getViewCountMode () {
    if (viewCounter != null) {
      if (useForward() && !msg.isChannelPost && msg.forwardInfo != null && msg.forwardInfo.origin.getConstructor() == TdApi.MessageOriginChannel.CONSTRUCTOR) {
        // TGx101 (user 2026-10-26 «в пересылках не нужно показывать количество пересылок и просмотров, только дату. везде»):
        // a forwarded post shows only its date — the room goes to the name
        return VIEW_COUNT_HIDDEN;
      }
      if (useBubbles() || BitwiseUtils.hasFlag(flags, FLAG_HEADER_ENABLED)) {
        return VIEW_COUNT_MAIN;
      }
    }
    return VIEW_COUNT_HIDDEN;
  }

  private final BoolAnimator openingComments = new BoolAnimator(0, new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      invalidate();
    }
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 200l);

  /** TGx101: the comments' row stands under the message whichever look it has now */
  protected boolean tgx101CommentsUnderBubble () {
    return false;
  }

  protected final int getCommentButtonViewMode () {
    if (!needCommentButton()) {
      return TGCommentButton.VIEW_MODE_HIDDEN;
    }
    if (useBubbles() && (!useBubble() || useCircleBubble() || tgx101CommentsUnderBubble())) {
      return TGCommentButton.VIEW_MODE_BUBBLE;
    }
    return TGCommentButton.VIEW_MODE_INLINE;
  }

  public final @Nullable TdApi.Message findMessageWithReplyInfo () {
    TdApi.Message message = getAnchorMessageThreadMessage();
    TdApi.MessageInteractionInfo interactionInfo = message.interactionInfo;
    if (interactionInfo != null && interactionInfo.replyInfo != null) {
      return message;
    }
    return null;
  }

  // TGx101: a message filter's strip shows neither the hidden post's reactions nor its comments
  private boolean tgx101NoInteractions;

  protected final void tgx101HideInteractions () {
    tgx101NoInteractions = true;
    updateInteractionInfo(false); // the comment button and reactions were set up before this flag
  }

  protected final boolean needCommentButton () {
    if (tgx101NoInteractions || isScheduled() || isSponsoredMessage() || !allowInteraction()) {
      return false;
    }
    if (isChannel()) {
      // Comments stay reachable from the message menu when the button is turned off.
      // TGx101 (user 2026-10-23 16:31, black box «прыжок при отправке»): a post being sent to a channel with comments gets
      // the «Leave a comment» row at once — it came only with the server's answer, the post grew by it in one frame and
      // the whole chat jumped up
      return Settings.instance().showCommentsButton() && (findMessageWithReplyInfo() != null || (isSending() && tgx101ChannelHasComments()));
    }
    if (isRepliesChat()) {
      return FeatureToggles.SHOW_VIEW_IN_CHAT_BUTTON_IN_REPLIES && msg.forwardInfo != null && Td.hasMessageSource(msg.forwardInfo) && msg.forwardInfo.source.chatId != msg.chatId;
    }
    return false;
  }

  private boolean tgx101ChannelHasComments () {
    long supergroupId = ChatId.toSupergroupId(msg.chatId);
    if (supergroupId == 0) return false;
    TdApi.SupergroupFullInfo full = tdlib.cache().supergroupFull(supergroupId, false);
    return full != null && full.linkedChatId != 0;
  }

  protected boolean needCommentButtonSeparator () {
    return !drawBubbleTimeOverContent() || useForward();
  }

  public final void openMessageThread () {
    TdApi.Message messageWithReplyInfo = findMessageWithReplyInfo();
    TdApi.Message targetMessage = messageWithReplyInfo != null ? messageWithReplyInfo : getNewestMessage();
    getMessageProperties(targetMessage.id, properties -> {
      if (!properties.canGetMessageThread) {
        long messageThreadId = Td.messageThreadId(targetMessage.topicId);
        if (messageThreadId != 0) {
          MessageId highlightMessageId = toMessageId();
          openMessageThread(new TdApi.GetMessageThread(targetMessage.chatId, targetMessage.id), highlightMessageId);
        }
        return;
      }
      MessageId highlightMessageId;
      if (isChannel() || isChannelAutoForward()) {
        // View X Comments
        highlightMessageId = null;
      } else if (isMessageThreadRoot()) {
        // View X Replies
        highlightMessageId = new MessageId(targetMessage.chatId, MessageId.MIN_VALID_ID);
      } else {
        // View Thread
        highlightMessageId = toMessageId();
      }
      openMessageThread(new TdApi.GetMessageThread(targetMessage.chatId, targetMessage.id), highlightMessageId);
    });
  }

  /** TGx101 (4PDA report 2026-10-12 21:22 «нажал на сообщение в „Ответах“ — открывает случайное место или конец чата»):
   *  every message from the Replies chat was opened as a comment thread. That fits comments under a channel post; a
   *  reply in an ordinary group has no such thread, and the chat opened somewhere else. Like the official app: comments
   *  open their thread, a reply in a group opens that group at the message, highlighted */
  public final void tgx101OpenRepliesSource () {
    if (!Td.hasMessageSource(msg.forwardInfo)) {
      MessageId replyToMessageId = Td.toMessageId(msg.replyTo);
      if (replyToMessageId != null) openMessageThread(replyToMessageId);
      return;
    }
    final TdApi.ForwardSource source = msg.forwardInfo.source;
    final MessageId sourceId = new MessageId(source);
    final MessageId replyToMessageId = Td.toMessageId(msg.replyTo);
    tdlib.client().send(new TdApi.GetMessageThread(source.chatId, source.messageId), result -> runOnUiThreadOptional(() -> {
      boolean comments = false;
      if (result.getConstructor() == TdApi.MessageThreadInfo.CONSTRUCTOR) {
        TdApi.MessageThreadInfo thread = (TdApi.MessageThreadInfo) result;
        TdApi.Message root = thread.messages != null && thread.messages.length > 0 ? thread.messages[thread.messages.length - 1] : null;
        comments = root != null && tdlib.isChannelAutoForward(root);
      }
      org.thunderdog.challegram.Tgx101Diag.mark("replies: open " + (comments ? "comments thread" : "the chat at the message") + " (chat " + source.chatId + ")");
      if (comments) {
        openMessageThread(sourceId, replyToMessageId);
      } else {
        tdlib.ui().openMessage(controller(), source.chatId, sourceId, openParameters());
      }
    }));
  }

  public final void openMessageThread (@NonNull MessageId highlightMessageId) {
    openMessageThread(highlightMessageId, null);
  }

  public final void openMessageThread (@NonNull MessageId highlightMessageId, @Nullable MessageId fallbackHighlightMessageId) {
    TdApi.GetMessageThread query = new TdApi.GetMessageThread(highlightMessageId.getChatId(), highlightMessageId.getMessageId());
    TdApi.GetMessageThread fallbackQuery;
    if (fallbackHighlightMessageId != null) {
      fallbackQuery = new TdApi.GetMessageThread(fallbackHighlightMessageId.getChatId(), fallbackHighlightMessageId.getMessageId());
    } else {
      fallbackQuery = null;
    }
    openMessageThread(query, highlightMessageId, fallbackQuery, fallbackHighlightMessageId);
  }

  public final void openMessageThread (@NonNull TdApi.GetMessageThread query) {
    openMessageThread(query, null);
  }

  public final void openMessageThread (@NonNull TdApi.GetMessageThread query, @Nullable MessageId highlightMessageId) {
    openMessageThread(query, highlightMessageId, null, null);
  }

  public final void openMessageThread (@NonNull TdApi.GetMessageThread query, @Nullable MessageId highlightMessageId, @Nullable TdApi.GetMessageThread fallbackQuery, @Nullable MessageId fallbackHighlightMessageId) {
    if (openingComments.getValue())
      return;
    openingComments.setValue(true, needAnimateChanges());
    tdlib.client().send(query, result -> runOnUiThreadOptional(() -> {
      switch (result.getConstructor()) {
        case TdApi.MessageThreadInfo.CONSTRUCTOR: {
          TdApi.MessageThreadInfo messageThread = (TdApi.MessageThreadInfo) result;
          ThreadInfo threadInfo = ThreadInfo.openedFromChat(tdlib, messageThread, getChatId());
          if (Config.SHOW_CHANNEL_POST_REPLY_INFO_IN_COMMENTS && isChannel() &&
            msg.replyTo != null &&
            msg.chatId == query.chatId && isDescendantOrSelf(query.messageId)) {
            TdApi.Message message = threadInfo.getOldestMessage();
            if (message != null && message.replyTo == null && tdlib.isChannelAutoForward(message)) {
              message.replyTo = msg.replyTo;
            }
          }
          TdlibUi.ChatOpenParameters params = new TdlibUi.ChatOpenParameters().keepStack().messageThread(threadInfo).after(chatId -> {
            openingComments.setValue(false, needAnimateChanges());
          });
          if (highlightMessageId != null) {
            MessageId finalHighlightMessageId;
            if (highlightMessageId.getChatId() != messageThread.chatId) {
              finalHighlightMessageId = new MessageId(messageThread.chatId, highlightMessageId.getMessageId(), highlightMessageId.getOtherMessageIds());
            } else {
              finalHighlightMessageId = highlightMessageId;
            }
            if (finalHighlightMessageId.isHistoryStart()) {
              params.highlightMessage(MessagesManager.HIGHLIGHT_MODE_UNREAD, finalHighlightMessageId);
            } else {
              params.highlightMessage(finalHighlightMessageId);
              params.ensureHighlightAvailable();
            }
          }
          tdlib.ui().openChat(this, messageThread.chatId, params);
          break;
        }
        case TdApi.Error.CONSTRUCTOR: {
          if ("MSG_ID_INVALID".equals(TD.errorText(result))) {
            boolean needAnimateChanges = needAnimateChanges();
            openingComments.setValue(false, needAnimateChanges);
            if (isChannel()) {
              showCommentButtonError(Lang.getString(R.string.ChannelPostDeleted));
            } else {
              showCommentButtonError(TD.toErrorString(result));
            }
            break;
          }
          if (fallbackQuery != null) {
            openingComments.setValue(false, false);
            openMessageThread(fallbackQuery, fallbackHighlightMessageId);
            break;
          }
          openingComments.setValue(false, needAnimateChanges());
          showCommentButtonError(TD.toErrorString(result));
          break;
        }
      }
    }));
  }

  private void showCommentButtonError (String text) {
    View view = findCurrentView();
    if (!needCommentButton() || view == null) {
      UI.showToast(text, Toast.LENGTH_SHORT);
      return;
    }
    buildContentHint(view, (targetView, outRect) ->
      commentButton.getRect(outRect), false
    ).show(tdlib, text).hideDelayed();
  }

  private int computeBubbleHeight () {
    int height = getContentHeight();
    if (Config.ENABLE_TEST_HOOKS) {
      height += testExtraHeight;
    }
    if (replyData != null && !alignReplyHorizontally()) {
      height += getBubbleReplyOffset();
    }
    if (needName(true) && (flags & FLAG_HEADER_ENABLED) != 0) {
      height += getBubbleNameHeight();
      if (isPsa()) {
        height += getPsaTitleHeight();
      }
    }
    if (useForward()) {
      height += getBubbleForwardOffset();
    }
    if (hasFooter()) {
      height += getFooterHeight() + getFooterPaddingTop() + getFooterPaddingBottom();
    }
    if (!useMediaBubbleReactions() && !useStickerBubbleReactions() && useReactionBubbles()) {
      height += messageReactions.getAnimatedHeight() + (xReactionBubblePaddingBottom - Screen.dp(2)) * messageReactions.getVisibility();
    }
    if (commentButton.isVisible() && commentButton.isInline()) {
      height += commentButton.getAnimatedHeight(0, commentButton.getVisibility());
    }

    return height;
  }

  private int getBubbleForwardOffset () {
    return getBubbleNameHeight() + (tgx101FwdCard() ? Screen.dp(TGX101_FWD_LINE + TGX101_FWD_GAP - TGX101_FWD_TOP_CUT) : 0);
  }

  // TGx101 (user 2026-11-21, the reference «вернуть "переслано от" вверху имени. И имя нужно двойное. Дату сократи до
  // цифр»): in bubbles a forward is «Переслано от» + the date on the first line, a small photo and the full name on
  // the second, the content right under them at the bubble's edge — no bar on the left and no indent for it
  // GAP (user 2026-11-21 «верхнее прямо впритык к имени»): the room between the name and the file or photo under it
  // (user 2026-11-27 23:49 «приведи к эталону: слишком большая пустота сверху над именем»): the name 3 dp closer to
  // «Переслано от» (20 → 17), and no date at the right of it, as the reference
  // (user 2026-11-28 «ты не убрал пустое место сверху «Переслано от» — сделай грамотный отступ, как в эталоне», measured on
  // the 23:49 screenshots: bubble edge → «Переслано от» 17 dp ours, 10 dp the reference; the name → the picture 7 dp
  // ours, 4 dp the reference): the card 7 dp higher, the content 3 dp closer to the name
  private static final float TGX101_FWD_LINE = 17f, TGX101_FWD_AVATAR = 20f, TGX101_FWD_GAP = 3f, TGX101_FWD_TOP_CUT = 7f;
  private static final boolean TGX101_FWD_DATE = false;
  private String tgx101FwdLabel;
  private float tgx101FwdLabelW;

  private boolean tgx101FwdCard () {
    return useBubbles() && !(isPsa() && !forceForwardOrImportInfo());
  }

  private int tgx101FwdIndent () {
    return tgx101FwdCard() ? 0 : Screen.dp(11f);
  }

  private static TextPaint tgx101FwdLabelPaint () {
    return Paints.getRegularTextPaint(15f);
  }

  private float tgx101FwdLabelWidth () {
    String label = Lang.getString(R.string.Tgx101ForwardedFrom);
    if (!label.equals(tgx101FwdLabel)) {
      tgx101FwdLabel = label;
      tgx101FwdLabelW = U.measureText(label, tgx101FwdLabelPaint());
    }
    return tgx101FwdLabelW;
  }

  private AvatarReceiver tgx101FwdAvatarReceiver;

  public final void tgx101RequestForwardAvatar (AvatarReceiver receiver) {
    tgx101FwdAvatarReceiver = receiver;
    if (useForward() && forwardInfo != null && tgx101FwdCard()) {
      forwardInfo.requestAvatar(receiver);
    } else {
      receiver.clear();
    }
  }

  private int getBubbleReplyOffset () {
    // (user 2026-11-30 «отступы хромают — пересмотри эталон»): with «Forwarded from» above it the quote stands 4 dp under
    // the name and 6 dp more over the text than it did under the reply-first order (the text pressed against it)
    if (tgx101ForwardFirst()) return ReplyComponent.height() + Screen.dp(3f) - Screen.dp(9f) + Screen.dp(TGX101_FWD_QUOTE_TOP + TGX101_FWD_QUOTE_BOTTOM);
    return ReplyComponent.height() + Screen.dp(useBubble() ? 3f : 6f) - (useForward() ? Screen.dp(9f) : 0);
  }

  private static final float TGX101_FWD_QUOTE_TOP = 4f, TGX101_FWD_QUOTE_BOTTOM = 6f;

  /**
   * TGx101 (user 2026-11-08 «нижний кружок: верхний лагает, реакции у него мигают»): a round video measures both of its
   * looks before the text folds — 2776 → 1102 → 1162 → 2776 px in one go. Each step told the list, it scrolled by +1674,
   * −60, −1614 px in one frame, the message above left the screen and came back in another view: a frame of the other
   * round's video in it, its reactions blank until their pictures loaded again. While measuring, the list isn't told
   */
  protected boolean tgx101QuietHeight;

  // TGx101 (user 2026-11-08: «заходишь в канал — текст на мгновение пересобирается, слегка мигает»): every rebuild of a
  // message in its first seconds goes to the journal, with what asked for it
  private long tgx101MadeAt;

  public void rebuildLayout () {
    final int width = this.width;
    if (width != 0) {
      int oldHeight = height;
      this.width = 0;
      buildLayout(width);
      org.thunderdog.challegram.Tgx101Diag.messageRebuilt(msg.chatId, msg.id, getClass().getSimpleName(), "layout", tgx101MadeAt, width, width, oldHeight, height);
    }
  }

  public void onUpdateTextSize () {
    messageReactions.onUpdateTextSize();
  }

  public void prepareLayout () {
    if (this.width != 0) {
      rebuildLayout();
    } else {
      buildLayout(manager.getRecyclerWidth());
    }
  }

  public void buildLayout (int width) {
    if (width == 0 || this.width == width) {
      return;
    }

    if (this.width != 0) {
      org.thunderdog.challegram.Tgx101Diag.messageRebuilt(msg.chatId, msg.id, getClass().getSimpleName(), "new width", tgx101MadeAt, this.width, width, height, height);
    }
    this.width = width;

    if (useBubbles()) {
      pRealContentX = computeBubbleLeft();
      pRealContentMaxWidth = width - (Device.NEED_BIGGER_BUBBLE_OFFSETS ? xBubbleLeft2 : xBubbleLeft1) - computeBubbleLeft() - (Screen.dp(isThreadHeader() ? 8f : tgx101Feed() ? 16f : 34f)); // TGx101: was 56 — bubbles as wide as exteraGram's
      if (tgx101Journal() && !isOutgoing()) {
        // user 2026-10-08 23:31 «текст в журнале не по центру»: the text block takes the card's whole inner width,
        // so the gaps on the left and on the right are the same
        pRealContentMaxWidth = width - computeBubbleLeft() * 2;
      }

      if (useForward()) {
        pRealContentX += tgx101FwdIndent();
        pRealContentMaxWidth -= tgx101FwdIndent();
      }

      int bubblePaddingLeft = getBubblePaddingLeft();
      int bubblePaddingRight = getBubblePaddingRight();

      pRealContentX += bubblePaddingLeft;
      pRealContentMaxWidth -= bubblePaddingLeft + bubblePaddingRight;
    } else {
      if (!useForward()) {
        pRealContentX = xContentLeft;
        pContentY = ((flags & FLAG_HEADER_ENABLED) != 0 ? xContentTop : xPaddingTop) + getHeaderPadding();
      } else {
        pRealContentX = xfContentLeft;
        pContentY = getForwardTop() + getForwardHeaderHeight();
      }
      pRealContentMaxWidth = width - xPaddingRight - pRealContentX;
      if (isPsa()) {
        pContentY += getPsaTitleHeight();
      }
    }

    updateContentPositions(true);
    if (allowMessageHorizontalExtend()) {
      if (replyData != null && !alignReplyHorizontally()) {
        pContentY += ReplyComponent.height();
      }
      buildHeader();
      buildForward();
      if (tgx101CanReplyAside() && useBubbles() && !useBubble()) { // the content's size decides where the reply stands
        buildContent(pContentMaxWidth);
        buildReply();
      } else {
        buildReply();
        buildContent(pContentMaxWidth);
      }
    } else {
      if (replyData != null) {
        pContentY += ReplyComponent.height();
      }
      buildContent(pContentMaxWidth);
      buildHeader();
      buildForward();
      buildReply();
    }

    buildFooter();
    buildReactions(false);
    buildBubble(true);

    if (useBubbles()) {
      pContentY = topContentEdge + getBubblePaddingTop();
      if (replyData != null && !alignReplyHorizontally()) {
        pContentY += getBubbleReplyOffset();
      }
      if (needName(true) && (flags & FLAG_HEADER_ENABLED) != 0) {
        pContentY += getBubbleNameHeight();
        if (isPsa()) {
          pContentY += getPsaTitleHeight();
        }
      }
      if (useForward()) {
        pContentY += getBubbleForwardOffset();
      }
    }

    buildMarkup();

    height = computeHeight();

    flags |= FLAG_LAYOUT_BUILT;
  }

  protected int getContentMaxWidth () {
    return pContentMaxWidth;
  }

  public final @ColorInt int getContentReplaceColor () {
    if (useBubbles()) {
      return Theme.getColor(isOutgoingBubble() ? ColorId.bubbleOut_background : ColorId.bubbleIn_background);
    } else {
      int color = Theme.getColor(ColorId.chatBackground);
      if (selectionFactor > 0f && !tgx101NoSelection) {
        return ColorUtils.compositeColor(color, ColorUtils.alphaColor(selectionFactor, Theme.chatSelectionColor()));
      } else {
        return color;
      }
    }
  }

  public final boolean isOutgoingBubble () {
    return useBubbles() && isOutgoing() && !isChannel() && !isEventLog();
  }

  protected boolean alignBubbleRight () {
    return useBubbles() && (isOutgoingBubble() != Lang.rtl());
  }

  private void updateContentPositions (boolean maxOnly) {
    if (useFullWidth()) {
      // TGx101 (user 2026-10-30, channel Jeteed): «Journal» media sit between side margins — laid out, drawn, touched and
      // flown into from the same place (they were drawn from the screen's edge under the card's margin, cut on the left)
      int margin = tgx101Journal() && !isOutgoing() ? tgx101JournalMediaMargin() : 0;
      pContentX = margin;
      pContentMaxWidth = width - margin * 2;
    } else if (alignBubbleRight()) {
      pContentX = width - rightContentEdge - leftContentEdge + pRealContentX;
      pContentMaxWidth = pRealContentMaxWidth;
    } else {
      pContentX = pRealContentX;
      pContentMaxWidth = pRealContentMaxWidth;
    }
  }

  private int measureKeyboardLeft () {
    if (tgx101JournalButtons()) return getActualLeftContentEdge() + Screen.dp(TGX101_JOURNAL_BUTTONS_INSET);
    return useBubbles() ? alignBubbleRight() ? getActualRightContentEdge() - inlineKeyboard.getWidth() : getActualLeftContentEdge() : pRealContentX;
  }

  private int measureKeyboardTop () {
    return useBubbles() ? bottomContentEdge + TGInlineKeyboard.getButtonSpacing() : pContentY + getContentHeight() + getPaddingBottom() + (hasFooter() ? getFooterHeight() + getFooterPaddingTop() + getFooterPaddingBottom() : 0);
  }

  protected boolean rebuildContentDimensions () {
    if ((flags & FLAG_LAYOUT_BUILT) != 0) {
      updateContentPositions(true);
      buildBubble(false);
      int oldHeight = height;
      height = computeHeight();
      return oldHeight != height;
    } else {
      return rebuildContent();
    }
  }

  protected boolean rebuildContent () {
    if ((flags & FLAG_LAYOUT_BUILT) != 0) {
      int tgx101OldHeight = height;
      updateContentPositions(true);
      buildContent(pContentMaxWidth);
      buildBubble(false);
      int oldHeight = height;
      height = computeHeight();
      org.thunderdog.challegram.Tgx101Diag.messageRebuilt(msg.chatId, msg.id, getClass().getSimpleName(), "content", tgx101MadeAt, width, width, tgx101OldHeight, height);
      if (oldHeight != height && !keepsTopOnHeightChange()) {
        if (!tgx101QuietHeight) manager.onMessageHeightChanged(getChatId(), getId(), oldHeight, height);
      }
      return oldHeight != height;
    } else {
      rebuildLayout();
      return false;
    }
  }

  /** TGx101: an expandable quote in this message is opening / folding — called every frame of it */
  protected void tgx101OnQuoteToggled () {
    // (user 2026-12-10 video, the reference side by side: «в зависимости от того, где я нахожусь… отображается по-разному»):
    // the quote opens downwards — the message's top stands, what is under it moves; only at the chat's bottom it lifts
    // the chat (as a voice's transcription does). It always grew upwards, the text above it running off
    manager.tgx101KeepMessageTop(getId(), 120);
    tgx101ContentHeightChanged();
  }

  /** the content's height moved (a quote folding): the bubble and the message's height follow, without a rebuild */
  protected final void tgx101ContentHeightChanged () {
    if ((flags & FLAG_LAYOUT_BUILT) == 0) return;
    if (useBubbles()) {
      buildBubble(false); // the bubble around the new height; it tells the list when the height changed
    } else {
      int oldHeight = height;
      height = computeHeight();
      if (height != oldHeight) {
        if (hasAnyTargetToInvalidate()) manager.onMessageHeightChanged(getChatId(), getId(), oldHeight, height);
        requestLayout();
      }
    }
    invalidate();
  }

  protected void rebuildAndUpdateContent () {
    boolean isBackground = Looper.myLooper() != Looper.getMainLooper();
    if (isBackground) {
      if (rebuildContent()) {
        requestLayout();
      } else {
        postInvalidate(true);
      }
    } else {
      if (rebuildContent()) {
        requestLayout();
      } else {
        invalidate(true);
      }
    }
  }

  /**
   * TGx101 (user 2026-11-19 «текст не по центру, не органично», «… закрепил(а)» between posts): a service line in «Journal»
   * got a post's room for the separator under it but draws none — the pill sat at the top of its band with ~30 dp empty
   * below. It keeps the usual even gaps above and below
   */
  private boolean tgx101JournalServiceRow () {
    return this instanceof TGMessageServiceImpl;
  }

  private int getBubbleViewPaddingTop () {
    if (tgx101Journal() && !isOutgoing() && !tgx101JournalServiceRow()) return 0; // the post starts right under the stripe (no chat background between)
    return useBubble() ? ((flags & FLAG_HEADER_ENABLED) != 0 ? xBubbleViewPadding : tgx101SmallViewPadding()) : xBubbleViewPadding;
  }

  private int getBubbleViewPaddingBottom () {
    if (tgx101Journal() && !isOutgoing() && !tgx101JournalServiceRow()) return Screen.dp(TGX101_JOURNAL_STRIPE); // the stripe with the channel's name
    return useBubble() ? (isBottomMessage() || (inlineKeyboard != null && !inlineKeyboard.isEmpty()) ? xBubbleViewPadding : tgx101SmallViewPadding()) : xBubbleViewPadding;
  }

  /** the gap's half between two bubbles in a row: compact bubbles (MagiX) stand closer, as in Telegram */
  private int tgx101SmallViewPadding () {
    // (user 2026-11-16 «слишком малый отступ между пузырями», screenshots side by side: Telegram's gap 8 px on the 1440 px
    // screen, ours 2 px with .5 dp halves) — 1.15 dp halves, 8 px there
    return useBubbles() && !tgx101Feed() && Settings.instance().tgx101CompactBubbles() ? Screen.dp(1.15f) : xBubbleViewPaddingSmall;
  }

  protected final int getPaddingBottom () {
    return useBubbles() ? getBubbleViewPaddingBottom() : xPaddingBottom;
  }

  public final int getExtraPadding () {
    if (needSponsorSmallPadding) {
      return Screen.dp(7f);
    }

    // (user 2026-12-10 23:20, screenshots side by side: the newest message stood 16 dp above the field, Telegram's 10 dp;
    // full-size shots 23:28: 1 dp gave 8 px less than theirs)
    // the newest message's 7 dp were made for the docked panel; with the floating field (which keeps 4 dp of its own) 3 dp; chats without the field add the 4 dp to their air
    final int tgx101Extra = messagesController() != null && messagesController().tgx101FloatingInput() ? Screen.dp(3f) : Screen.dp(7f);
    return (flags & FLAG_EXTRA_PADDING) != 0 ? tgx101Extra + (messagesController().needExtraBigPadding() ? messagesController().tgx101BigPadding() : 0) : 0;
  }

  public int computeHeight () {
    final int headerPadding = getHeaderPadding();
    final int extraPadding = getExtraPadding();
    if (useBubbles()) {
      int height = bottomContentEdge + getPaddingBottom() + extraPadding;
      if (inlineKeyboard != null && !inlineKeyboard.isEmpty()) {
        height += inlineKeyboard.getHeight() + TGInlineKeyboard.getButtonSpacing();
        if (tgx101JournalButtons()) height += TGInlineKeyboard.getButtonSpacing(); // the same gap under the buttons
      }
      if (useReactionBubbles()) {
        if (useMediaBubbleReactions()) {
          height += messageReactions.getAnimatedHeight() + xReactionBubblePaddingTop * messageReactions.getVisibility();
        } else if (useStickerBubbleReactions()) {
          height += messageReactions.getAnimatedHeight() + xReactionBubblePaddingTop * messageReactions.getVisibility();
        }
      }
      if (commentButton.isBubble()) {
        height += commentButton.getAnimatedHeight(Screen.dp(5f), commentButton.getVisibility());
      }
      return MathUtils.fromTo(height, Screen.dp(HIDDEN_BY_MESSAGE_FILTER_HEIGHT) + extraPadding + headerPadding, isHiddenByFilter.getFloatValue());
    } else {
      int height = pContentY + getContentHeight() + getPaddingBottom() + extraPadding;
      if (Config.ENABLE_TEST_HOOKS) {
        height += testExtraHeight;
      }
      if (inlineKeyboard != null && !inlineKeyboard.isEmpty()) {
        height += inlineKeyboard.getHeight() + xPaddingBottom;
      }
      boolean useReactionBubbles = useReactionBubbles();
      if (useReactionBubbles) {
        height += messageReactions.getAnimatedHeight() + xReactionBubblePaddingTop * messageReactions.getVisibility();
      }
      if (hasFooter()) {
        height += getFooterHeight() + getFooterPaddingTop() + getFooterPaddingBottom();
      }
      if (commentButton.isVisible() && commentButton.isInline()) {
        height += commentButton.getAnimatedHeight(useReactionBubbles ? -Screen.dp(2f) : 0, commentButton.getVisibility());
      }
      return MathUtils.fromTo(height, Screen.dp(HIDDEN_BY_MESSAGE_FILTER_HEIGHT) + extraPadding + headerPadding, isHiddenByFilter.getFloatValue());
    }
  }

  protected boolean useLargeHeight () {
    return false;
  }

  protected final boolean useFullWidth () {
    // TGx101 «Journal»: media across the whole post, like the classic look (user 2026-10-08 23:29 «фото на всю ширину»)
    return !useForward() && (!useBubbles() || (tgx101Journal() && !isOutgoing())) && preferFullWidth() && !isEventLog();
  }

  protected boolean preferFullWidth () {
    return false;
  }

  protected void buildContent (int maxWidth) { }

  protected int getContentWidth () {
    return pRealContentMaxWidth;
  }

  protected int getContentHeight () { return 10; }

  protected boolean centerBubble () {
    return false;
  }

  // Drawing

  private boolean needHeader () {
    return (flags & FLAG_HEADER_ENABLED) != 0;
  }

  private boolean shouldShowTicks () {
    return !headerDisabled() && !isChannel() && !TD.isFailed(msg) && ((needHeader() && isOutgoing()) || (flags & FLAG_SHOW_TICKS) != 0) && !(!useBubbles() && noUnread() && !needHeader()) && !isFailed();
  }

  private boolean shouldShowEdited () {
    return !headerDisabled() && (isEdited() || isBeingEdited()) && msg.viaBotUserId == 0 && !sender.isBot() && !sender.isServiceAccount() && (useBubbles() ? useBubbleTime() : (!isOutgoing() || hasHeader() || !shouldShowTicks())) && (getViewCount() > 0 || !isEventLog());
  }

  private boolean shouldShowMessageRestrictedWarning () {
    return BitwiseUtils.hasFlag(flags, FLAG_UNSUPPORTED) || isRestrictedByTelegram();
  }

  private boolean needAvatar () {
    if (!useBubbles()) {
      return true;
    }
    if (isSponsoredMessage()) {
      return sponsoredMessage.sponsor.photo != null;
    }
    if (isThreadHeader() && messagesController().getMessageThread().areComments()) {
      return false;
    }
    if (chat != null) {
      switch (chat.type.getConstructor()) {
        case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
          return !isOutgoing();
        }
        case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
          return isEventLog() || (tdlib.isSupergroupChat(chat) && !isOutgoing());
        }
        case TdApi.ChatTypePrivate.CONSTRUCTOR: {
          return ((flags & FLAG_SELF_CHAT) != 0 && !isOutgoing()) || isRepliesChat();
        }
      }
    }
    return !isOutgoing() && isDemoGroupChat();
  }

  protected final boolean isDemoChat () {
    return msg.chatId == 0;
  }

  protected final boolean isDemoGroupChat () {
    return isDemoChat() && manager.isDemoGroupChat();
  }

  protected final TdApi.User userForId (long userId) {
    if (!msg.isOutgoing && isDemoChat())
      return manager.demoParticipant(userId);
    else
      return tdlib.cache().user(userId);
  }

  /** TGx101: a post of the channel itself in the channel feed (flat mode) — its name next to views/time is redundant */
  private boolean tgx101IsOwnChannelPost () {
    return !useBubbles() && isChannel() && msg.forwardInfo == null && msg.senderId instanceof TdApi.MessageSenderChat && ((TdApi.MessageSenderChat) msg.senderId).chatId == msg.chatId;
  }

  protected final boolean needName () {
    return needName(true);
  }

  /** TGx101: a channel in the plain mode, drawn as a feed of full-width cards */
  public final boolean tgx101Feed () {
    return manager != null && manager.tgx101FeedCards();
  }

  private static final float TGX101_JOURNAL_STRIPE = 30f, TGX101_JOURNAL_LINE = 3f, TGX101_JOURNAL_LINE_GAP = 3f;
  /** «Journal» posts parted by two hairlines from the edges (user 2026-11-19); the channel photo with three lines kept, off */
  private static final boolean TGX101_JOURNAL_EDGE_LINES = true;

  // (audit 2026-12-13): called on every frame for every «Journal» post — one array, filled in place (main thread only)
  private static final int[] tgx101SameColors = new int[3];
  private static final float[] TGX101_JOURNAL_LENGTHS = {48f, 32f, 16f};
  private static int[] tgx101Same (int color) {
    tgx101SameColors[0] = tgx101SameColors[1] = tgx101SameColors[2] = color;
    return tgx101SameColors;
  }

  /** user 2026-10-11 «увеличь аватарку канала на разделении постов»: 24 dp (was 15 % taller than the three lines, ~17 dp) */
  private static int tgx101JournalIconSize () {
    return Screen.dp(24f);
  }

  private boolean tgx101JournalButtons () {
    return tgx101Journal() && !isOutgoing() && inlineKeyboard != null && !inlineKeyboard.isEmpty();
  }

  /** user 2026-10-11 (screenshot 16:49): in «Journal» the link buttons stay inside the post, the stripe goes under them */
  private int tgx101JournalButtonsHeight () {
    return tgx101JournalButtons() ? inlineKeyboard.getHeight() + TGInlineKeyboard.getButtonSpacing() * 2 : 0;
  }

  private static final float TGX101_JOURNAL_BUTTONS_INSET = 10f;

  /** «Journal» (user 2026-10-08 23:39 «растяни фото на всю»): media posts go from screen edge to screen edge */
  protected boolean tgx101JournalEdgeToEdge () {
    return false;
  }

  /** «Journal»: one picture alone (an album keeps its cells' own corners) */
  public boolean tgx101JournalSingleMedia () {
    return false;
  }

  /** «Journal»: the side margin of full-width content (media) */
  protected int tgx101JournalMediaMargin () {
    return 0;
  }

  public final boolean tgx101Journal () {
    return manager != null && manager.tgx101Journal();
  }

  private boolean needName (boolean allowVia) {
    if (tgx101Journal())
      return false; // «Journal»: the channel is in the header, posts carry no name
    if (tgx101Feed() && useBubble() && !separateReplyFromBubble())
      return true; // the card shows whose post it is, like a feed
    if (!useBubbles() ||
      (useBubble() && ((msg.viaBotUserId != 0 && !useForward() && allowVia) ||
      ((flags & FLAG_SELF_CHAT) != 0 && !isOutgoing())))) {
      return true;
    }
    if (!useBubble() || separateReplyFromBubble()) {
      return false;
    }
    if (isSponsoredMessage() && useBubbles())
      return true;
    if (isPsa() && forceForwardOrImportInfo())
      return true;
    if (isOutgoing() && (sender.isAnonymousGroupAdmin() || sender.isChannel()))
      return true;
    if (chat != null) {
      switch (chat.type.getConstructor()) {
        case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
          return !isOutgoing();
        }
        case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
          return (!isOutgoing() || tgx101OwnInForumFeed()) && !((TdApi.ChatTypeSupergroup) chat.type).isChannel;
        }
      }
    }
    return !isOutgoing() && isDemoGroupChat();
  }

  private boolean useBubbleTime () {
    return !headerDisabled() && (!useForward() || (isOutgoing() || (flags & FLAG_HEADER_ENABLED) != 0)) && !(this instanceof TGMessageCall);
  }

  protected boolean centerReactions () {
    return this instanceof TGMessageService;
  }

  private static Bitmap cornerTopLeftBig, cornerTopLeftSmall;
  private static Bitmap cornerTopRightBig, cornerTopRightSmall;
  private static Bitmap cornerBottomLeftBig, cornerBottomLeftSmall;
  private static Bitmap cornerBottomRightBig, cornerBottomRightSmall;

  private static Paint topShadowPaint, bottomShadowPaint, leftShadowPaint, rightShadowPaint;
  private static Bitmap leftShadow, topShadow, rightShadow, bottomShadow;
  private static Paint shadowPaint;

  private static void initBubbleResources () {
    Resources res = UI.getResources();
    cornerTopLeftSmall = BitmapFactory.decodeResource(res, R.drawable.corner_small_up_left_w);
    cornerTopLeftBig = BitmapFactory.decodeResource(res, R.drawable.corner_big_up_left_w);
    cornerTopRightSmall = BitmapFactory.decodeResource(res, R.drawable.corner_small_up_right_w);
    cornerTopRightBig = BitmapFactory.decodeResource(res, R.drawable.corner_big_up_right_w);

    cornerBottomLeftSmall = BitmapFactory.decodeResource(res, R.drawable.corner_small_down_left_w);
    cornerBottomLeftBig = BitmapFactory.decodeResource(res, R.drawable.corner_big_down_left_w);
    cornerBottomRightSmall = BitmapFactory.decodeResource(res, R.drawable.corner_small_down_right_w);
    cornerBottomRightBig = BitmapFactory.decodeResource(res, R.drawable.corner_big_down_right_w);

    topShadow = BitmapFactory.decodeResource(res, R.drawable.msg_top_w);
    topShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    topShadowPaint.setShader(new BitmapShader(topShadow, Shader.TileMode.REPEAT, Shader.TileMode.CLAMP));

    bottomShadow = BitmapFactory.decodeResource(res, R.drawable.msg_down_w);
    bottomShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    bottomShadowPaint.setShader(new BitmapShader(bottomShadow, Shader.TileMode.REPEAT, Shader.TileMode.CLAMP));

    leftShadow = BitmapFactory.decodeResource(res, R.drawable.msg_left_w);
    leftShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    leftShadowPaint.setShader(new BitmapShader(leftShadow, Shader.TileMode.CLAMP, Shader.TileMode.REPEAT));

    rightShadow = BitmapFactory.decodeResource(res, R.drawable.msg_right_w);
    rightShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    rightShadowPaint.setShader(new BitmapShader(rightShadow, Shader.TileMode.CLAMP, Shader.TileMode.REPEAT));

    shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
  }

  protected boolean needBubbleCornerFix () {
    return false;
  }

  private void drawBubbleShadow (Canvas c, float factor) {
    int alpha = (int) (255f * factor);
    if (alpha <= 0) {
      return;
    }

    Paint paint = shadowPaint;
    paint.setAlpha(alpha);

    if (useCircleBubble()) {
      // c.drawBitmap(videoShadow, bubblePathRect.centerX() - videoShadow.getWidth() / 2, bubblePathRect.centerY() - videoShadow.getHeight() / 2, paint);
      return;
    }

    int offset = Screen.dp(2f);

    float left = bubblePathRect.left - offset;
    float top = bubblePathRect.top - offset;
    float right = bubblePathRect.right + offset;
    float bottom = bubblePathRect.bottom + offset;

    Bitmap topLeft = Theme.isBubbleRadiusBig(topLeftRadius) ? cornerTopLeftBig : cornerTopLeftSmall;
    c.drawBitmap(topLeft, left, top, paint);

    Bitmap bottomLeft = Theme.isBubbleRadiusBig(bottomLeftRadius) ? cornerBottomLeftBig : cornerBottomLeftSmall;
    c.drawBitmap(bottomLeft, left, bottom - bottomLeft.getHeight(), paint);

    Bitmap topRight = Theme.isBubbleRadiusBig(topRightRadius) ? cornerTopRightBig : cornerTopRightSmall;
    c.drawBitmap(topRight, right - topRight.getWidth(), top, paint);

    Bitmap bottomRight = Theme.isBubbleRadiusBig(bottomRightRadius) ? cornerBottomRightBig : cornerBottomRightSmall;
    c.drawBitmap(bottomRight, right - bottomRight.getWidth(), bottom - bottomRight.getHeight(), paint);

    paint.setAlpha(255);

    final int restoreToCount = Views.save(c);

    offset = Screen.dp(18f);
    float shadowLeft, shadowTop, shadowRight, shadowBottom;

    float cx = 0f, cy = 0f;
    float tx, ty;

    shadowLeft = left + topLeft.getWidth();
    shadowRight = right - topRight.getWidth();
    if (shadowRight - shadowLeft > 0) {
      topShadowPaint.setAlpha(alpha);
      tx = shadowLeft;
      ty = bubblePathRect.top - topShadow.getHeight() + offset;
      c.translate(tx - cx, ty - cy);
      c.drawRect(0, 0, shadowRight - shadowLeft, topShadow.getHeight(), topShadowPaint);
      cx = tx; cy = ty;
    }

    shadowLeft = left + bottomLeft.getWidth();
    shadowRight = right - bottomRight.getWidth();
    if (shadowRight - shadowLeft > 0) {
      bottomShadowPaint.setAlpha(alpha);
      tx = shadowLeft;
      ty = bubblePathRect.bottom - offset;
      c.translate(tx - cx, ty - cy);
      c.drawRect(0, 0, shadowRight - shadowLeft, bottomShadow.getHeight(), bottomShadowPaint);
      cx = tx; cy = ty;
    }

    shadowTop = top + topLeft.getHeight();
    shadowBottom = bottom - bottomLeft.getHeight();
    if (shadowBottom - shadowTop > 0) {
      leftShadowPaint.setAlpha(alpha);
      tx = bubblePathRect.left - leftShadow.getWidth() + offset;
      ty = shadowTop;
      c.translate(tx - cx, ty - cy);
      c.drawRect(0, 0, leftShadow.getWidth(), shadowBottom - shadowTop, leftShadowPaint);
      cx = tx; cy = ty;
    }

    shadowTop = top + topRight.getHeight();
    shadowBottom = bottom - bottomRight.getHeight();
    if (shadowBottom - shadowTop > 0) {
      rightShadowPaint.setAlpha(alpha);
      tx = bubblePathRect.right - offset;
      ty = shadowTop;
      c.translate(tx - cx, ty - cy);
      c.drawRect(0, 0, rightShadow.getWidth(), shadowBottom - shadowTop, rightShadowPaint);
      cx = tx; cy = ty;
    }

    Views.restore(c, restoreToCount);
  }

  public static void drawCornerFixes (Canvas c, TGMessage source, float factor, float left, float top, float right, float bottom, float topLeftRadius, float topRightRadius, float bottomRightRadius, float bottomLeftRadius) {
    if (factor == 0f)
      return;
    Paint paint = Paints.strokeBigPaint(ColorUtils.alphaColor(factor, source.getContentReplaceColor()));
    // Paint paint = Paints.strokeBigPaint(0xffff0000);

    float offset = -paint.getStrokeWidth() / 2f;
    float addRadius = 0; // paint.getStrokeWidth();

    left += offset;
    top += offset;
    right -= offset;
    bottom -= offset;

    RectF rectF = Paints.getRectF();

    if (topLeftRadius > 0) {
      float cx = left + topLeftRadius;
      float cy = top + topLeftRadius;
      float radius = topLeftRadius + addRadius;
      rectF.set(cx - radius, cy - radius, cx + radius, cy + radius);
      c.drawArc(rectF, 180f, 90f, false, paint);
    }
    if (topRightRadius > 0) {
      float cx = right - topRightRadius;
      float cy = top + topRightRadius;
      float radius = topRightRadius + addRadius;
      rectF.set(cx - radius, cy - radius, cx + radius, cy + radius);
      c.drawArc(rectF, 270f, 90f, false, paint);
    }
    if (bottomLeftRadius > 0) {
      float cx = left + bottomLeftRadius;
      float cy = bottom - bottomLeftRadius;
      float radius = bottomLeftRadius + addRadius;
      rectF.set(cx - radius, cy - radius, cx + radius, cy + radius);
      c.drawArc(rectF, 90f, 90f, false, paint);
    }
    if (bottomRightRadius > 0) {
      float cx = right - bottomRightRadius;
      float cy = bottom - bottomRightRadius;
      float radius = bottomRightRadius + addRadius;
      rectF.set(cx - radius, cy - radius, cx + radius, cy + radius);
      c.drawArc(rectF, 0f, 90f, false, paint);
    }
  }

  /** the message changes its width by a move of its own, frame by frame: the glide, begun anew on each frame, held it where it was */
  protected boolean tgx101WidthMovesItself () {
    return false;
  }

  protected float tgx101BubbleShadow () {
    return 1f;
  }

  /** the bubble's corners: top left, top right, bottom right, bottom left */
  protected final float tgx101BubbleRadius (int corner) {
    return corner == 0 ? topLeftRadius : corner == 1 ? topRightRadius : corner == 2 ? bottomRightRadius : bottomLeftRadius;
  }

  protected void drawBubble (Canvas c, Paint paint, boolean stroke, int padding) {
    if (paint.getAlpha() == 0) {
      return;
    }

    final float left = bubblePathRect.left - padding;
    final float top = bubblePathRect.top - padding;
    final float right = bubblePathRect.right + padding;
    final float bottom = bubblePathRect.bottom + padding;

    final RectF rectF = Paints.getRectF();
    if (topLeftRadius != 0) {
      rectF.set(left, top, left + topLeftRadius * 2, top + topLeftRadius * 2);
      c.drawArc(rectF, 180f, 90f, !stroke, paint);
      if (topLeftRadius < topRightRadius && !stroke) {
        c.drawRect(left, top + topLeftRadius, left + topLeftRadius, top + topRightRadius, paint);
      }
    }
    if (topRightRadius != 0) {
      rectF.set(right - topRightRadius * 2, top, right, top + topRightRadius * 2);
      c.drawArc(rectF, 270f, 90f, !stroke, paint);
      if (topRightRadius < topLeftRadius && !stroke) {
        c.drawRect(right - topRightRadius, top + topRightRadius, right, top + topLeftRadius, paint);
      }
    }
    if ((topLeftRadius != 0 || topRightRadius != 0) && !stroke) {
      c.drawRect(left + topLeftRadius, top, right - topRightRadius, top + Math.max(topLeftRadius, topRightRadius), paint);
    }
    if (bottomLeftRadius != 0) {
      rectF.set(left, bottom - bottomLeftRadius * 2, left + bottomLeftRadius * 2, bottom);
      c.drawArc(rectF, 90f, 90f, !stroke, paint);
      if (bottomLeftRadius < bottomRightRadius && !stroke) {
        c.drawRect(left, bottom - bottomRightRadius, left + bottomLeftRadius, bottom - bottomLeftRadius, paint);
      }
    }
    if (bottomRightRadius != 0) {
      rectF.set(right - bottomRightRadius * 2, bottom - bottomRightRadius * 2, right, bottom);
      c.drawArc(rectF, 0f, 90f, !stroke, paint);
      if (bottomRightRadius < bottomLeftRadius && !stroke) {
        c.drawRect(right - bottomRightRadius, bottom - bottomLeftRadius, right, bottom - bottomRightRadius, paint);
      }
    }
    if ((bottomLeftRadius != 0 || bottomRightRadius != 0) && !stroke) {
      c.drawRect(left + bottomLeftRadius, bottom - Math.max(bottomLeftRadius, bottomRightRadius), right - bottomRightRadius, bottom, paint);
    }

    if (stroke) {
      c.drawLine(left + topLeftRadius, top, right - topRightRadius, top, paint);
      c.drawLine(left + bottomLeftRadius, bottom, right - bottomRightRadius, bottom, paint);
      c.drawLine(left, top + topLeftRadius, left, bottom - bottomLeftRadius, paint);
      c.drawLine(right, top + topRightRadius, right, bottom - bottomRightRadius, paint);
    } else {
      float bubbleTop = top + Math.max(topLeftRadius, topRightRadius);
      float bubbleBottom = bottom - Math.max(bottomLeftRadius, bottomRightRadius);
      if (bubbleBottom > bubbleTop)
        c.drawRect(left, bubbleTop, right, bubbleBottom, paint);
    }
  }

  public final void drawBackground (MessageView view, Canvas c) {
    final float moveFactor = swipeHelper.getMoveFactor();

    if (moveFactor != 0f && !useBubbles()) {
      c.drawRect(0, findTopEdge(), view.getMeasuredWidth(), findBottomEdge(), Paints.fillingPaint(getSelectionColor(moveFactor)));
    }
    if (selectionFactor != 0f) {
      if (!useBubbles()) {
        drawSelection(view, c);
      } else if (!Theme.isDark()) {
        // TGx101: the row under the bubble darkens once more, so the selected message stands out as in the reference (user 2026-12-08 21:47 «сделай выделенные пузыри более явные… еле еле темнеют»: the reference's row −31, ours −16; the bubble itself stays as it was, −21 against the reference's −19)
        drawSelection(view, c, getSelectionColor(1f));
      }
      if (useBubbles() && tgx101TintUnder > 0f) drawSelection(view, c, getSelectionColor(tgx101TintUnder));
    }
    if (highlightFactor != 0f) {
      drawHighlight(view, c);
    }
  }

  public static int getDateHeight (boolean useBubbles) {
    return (useBubbles ? xDatePadding - Screen.dp(3f) * 2 : xDatePadding);
  }

  public final boolean hasDate () {
    return (flags & FLAG_SHOW_DATE) != 0;
  }

  private Object tag;

  public final void setTag (Object tag) {
    this.tag = tag;
  }

  public final Object getTag () {
    return tag;
  }

  public int getDateWidth () {
    return pDateWidth;
  }

  public int getDatePadding () {
    return Screen.dp(useBubbles() ? 8f : 10f);
  }

  public final int getBubbleDateBackgroundColor () {
    return manager.getOverlayColor(ColorId.NONE, ColorId.bubble_date, ColorId.bubble_date_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_DATE);
  }

  public final int getBubbleDateTextColor () {
    return manager.getColor(ColorId.NONE, ColorId.bubble_dateText, ColorId.bubble_dateText_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_DATE);
  }

  protected final int getUnreadSeparatorBackgroundColor () {
    return manager.getOverlayColor(ColorId.unread, ColorId.bubble_unread, ColorId.bubble_unread_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_UNREAD);
  }

  protected final int getUnreadSeparatorContentColor () {
    return manager.getColor(ColorId.unreadText, ColorId.bubble_unreadText, ColorId.bubble_unreadText_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_UNREAD);
  }

  public final int getBubbleMediaReplyBackgroundColor () {
    return manager.getOverlayColor(ColorId.NONE, ColorId.bubble_mediaReply, ColorId.bubble_mediaReply_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_MEDIA_REPLY);
  }

  public final int getBubbleMediaReplyTextColor () {
    return manager.getColor(ColorId.NONE, ColorId.bubble_mediaReplyText, ColorId.bubble_mediaReplyText_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_MEDIA_REPLY);
  }

  protected final int getBubbleTimeColor () {
    return manager.getOverlayColor(ColorId.NONE, ColorId.bubble_mediaTime, ColorId.bubble_mediaTime_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_TIME);
  }

  protected final int getBubbleTimeTextColor () {
    return manager.getColor(ColorId.NONE, ColorId.bubble_mediaTimeText, ColorId.bubble_mediaTimeText_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_TIME);
  }

  public final int getBubbleButtonBackgroundColor () {
    if (tgx101Journal() && !isOutgoing()) return ColorUtils.compositeColor(Theme.getColor(ColorId.bubbleIn_background), ColorUtils.alphaColor(.10f, Theme.getColor(ColorId.textLink))); // «Journal»: a light link-coloured button
    return manager.getOverlayColor(ColorId.NONE, ColorId.bubble_button, ColorId.bubble_button_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_BUTTON);
  }

  /** the round arrow beside a post (share / go to): see-through over the wallpaper; with MagiX «Solid buttons and
   *  bottom menu» (4PDA 23.10 «стрелка справа») the same colour laid over the chat background, solid */
  private int tgx101CircleButtonColor () {
    int color = getBubbleButtonBackgroundColor();
    if (Settings.instance().tgx101SolidControls() && android.graphics.Color.alpha(color) < 255) {
      color = ColorUtils.compositeColor(Theme.getColor(ColorId.chatBackground), color);
    }
    return color;
  }

  public final int getBubbleButtonRippleColor () {
    if (tgx101Journal() && !isOutgoing()) return ColorUtils.alphaColor(.18f, Theme.getColor(ColorId.textLink));
    return manager.getOverlayColor(ColorId.NONE, ColorId.bubble_buttonRipple, ColorId.bubble_buttonRipple_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_BUTTON);
  }

  public final int getBubbleButtonTextColor () {
    if (tgx101Journal() && !isOutgoing()) return Theme.getColor(ColorId.textLink);
    return manager.getColor(ColorId.NONE, ColorId.bubble_buttonText, ColorId.bubble_buttonText_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_BUTTON);
  }

  public static int getBubbleTransparentColor (MessagesManager manager) {
    return manager.getOverlayColor(ColorId.NONE, ColorId.bubble_overlay, ColorId.bubble_overlay_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_OVERLAY);
  }

  public static int getBubbleTransparentTextColor (MessagesManager manager) {
    return manager.getColor(ColorId.NONE, ColorId.bubble_overlayText, ColorId.bubble_overlayText_noWallpaper, PropertyId.WALLPAPER_OVERRIDE_OVERLAY);
  }

  public boolean drawDate (Canvas c, int centerX, int startY, float detachFactor, float alpha) {
    if (!hasDate()) {
      return false;
    }
    if (alpha == 0f) {
      return true;
    }
    RectF rectF = Paints.getRectF();
    int textX, textY;
    TextPaint textPaint;
    if (useBubbles()) {
      int color = getBubbleDateBackgroundColor();
      int textColor = getBubbleDateTextColor();

      int padding = Screen.dp(8f);
      rectF.set(centerX - pDateWidth / 2 - padding, startY + Screen.dp(5f), centerX + pDateWidth / 2 + padding, startY + Screen.dp(5f) + Screen.dp(26f));
      int radius = Screen.dp(Theme.getBubbleDateRadius());
      c.drawRoundRect(rectF, radius, radius, Paints.fillingPaint(ColorUtils.alphaColor(alpha, color)));
      textX = centerX - pDateWidth / 2;
      textY = startY + xDateTop - Screen.dp(3f);
      textPaint = Paints.getBoldPaint13((flags & FLAG_DATE_FAKE_BOLD) != 0, textColor);
    } else {
      if (detachFactor > 0f) {
        int padding = Screen.dp(10f);
        rectF.set(centerX - pDateWidth / 2 - padding, startY + Screen.dp(8f), centerX + pDateWidth / 2 + padding, startY + Screen.dp(8f) + Screen.dp(26f));
        int radius = Screen.dp(Theme.getDateRadius());
        c.drawRoundRect(rectF, radius, radius, Paints.fillingPaint(ColorUtils.alphaColor(alpha * detachFactor, Theme.getColor(ColorId.chatBackground))));
        c.drawRoundRect(rectF, radius, radius, Paints.getProgressPaint(ColorUtils.alphaColor(alpha * detachFactor, Theme.separatorColor()), Math.max(1, Screen.dp(.5f))));
      }
      textX = centerX - pDateWidth / 2;
      textY = startY + xDateTop;
      if ((flags & FLAG_SHOW_BADGE) != 0) {
        textY += Screen.dp(1f);
      }
      textPaint = Paints.getTitlePaint((flags & FLAG_DATE_FAKE_BOLD) != 0);
    }
    int savedAlpha = alpha != 1f ? textPaint.getAlpha() : 255;
    if (alpha != 1f) {
      textPaint.setAlpha((int) ((float) savedAlpha * alpha));
    }
    c.drawText(date, textX, textY, textPaint);
    if (alpha != 1f) {
      textPaint.setAlpha(savedAlpha);
    }
    return true;
  }

  public String getDrawDateText () {
    return date;
  }

  public final int getDrawDateY () {
    return (flags & FLAG_SHOW_BADGE) != 0 ? xBadgeHeight + (useBubbles() ? Screen.dp(3.5f) : 0) : 0;
  }

  public final boolean separateReplyFromContent () {
    return useBubbles() && (!useBubble() || separateReplyFromBubble());
  }

  public final void draw (MessageView view, Canvas c, @NonNull AvatarReceiver avatarReceiver, Receiver replyReceiver, ComplexReceiver replyTextMediaReceiver, DoubleImageReceiver previewReceiver, ImageReceiver contentReceiver, GifReceiver gifReceiver, ComplexReceiver complexReceiver) {
    if (Config.ENABLE_TEST_HOOKS) {
      manager.messageResize().logFrame(this);
    }
    if (stickyElements != null) {
      stickyElements.clear();
    }
    isStickyMoving = false;
    final ViewParent viewParent = view.getParent();
    if (viewParent instanceof MessagesRecyclerView) {
      stickyListChild = view;
    } else if (viewParent instanceof MessageViewGroup &&
      viewParent.getParent() instanceof MessagesRecyclerView) {
      stickyListChild = (View) viewParent;
    } else {
      stickyListChild = null;
    }
    final int viewWidth = view.getMeasuredWidth();
    final int viewHeight = view.getMeasuredHeight();

    final boolean useBubbles = useBubbles();
    final boolean useReactionBubbles = useReactionBubbles();
    final int reactionsDrawMode = getReactionsDrawMode();

    final float selectableFactor = manager.getSelectableFactor();

    checkEdges();

    final float isHiddenFactor = isHiddenByFilter.getFloatValue();
    stickyAlpha = 1f - isHiddenFactor;
    if (isHiddenFactor == 1f) {
      drawHiddenMessage(view, c, isHiddenFactor);
      return;
    }

    // TGx101 «Journal» (user 2026-10-09 «щель, где дата — фон белым»): the date and «New messages» stand on the posts' own
    // colour, not on a band of chat background across the feed
    final boolean tgx101JournalHeader = tgx101Journal() && !isOutgoing() && (flags & (FLAG_SHOW_DATE | FLAG_SHOW_BADGE)) != 0;
    if (tgx101JournalHeader) {
      c.drawRect(0, 0, viewWidth, computeBubbleTop(), Paints.fillingPaint(Theme.getColor(ColorId.bubbleIn_background)));
    }

    // "Unread messages" / "Discussion started" badge
    if ((flags & FLAG_SHOW_BADGE) != 0) {
      int top = 0;
      if (useBubbles) {
        top += (flags & FLAG_SHOW_DATE) != 0 ? Screen.dp(3.5f) : Screen.dp(2f);
      }
      int bottom = xBadgeHeight + top;
      float shadow = Theme.getBubbleUnreadShadow();
      if (shadow > 0f) {
        ShadowView.drawTopShadow(c, 0, width, top, shadow);
        ShadowView.drawBottomShadow(c, 0, width, bottom, shadow);
      }
      if (tgx101JournalHeader) {
        // a hairline across instead of the grey bar
        float y = (top + bottom) / 2f;
        c.drawLine(Screen.dp(12f), y, width - Screen.dp(12f), y, Paints.strokeSmallPaint(Theme.separatorColor()));
        int pad = Screen.dp(10f);
        float w = U.measureText(uBadge.text, getBadgePaint(uBadge.needFakeBold));
        c.drawRect(pBadgeX - pad, top, pBadgeX + w + pad + (isFirstUnread() ? Screen.dp(20f) : 0), bottom, Paints.fillingPaint(Theme.getColor(ColorId.bubbleIn_background)));
      } else {
        c.drawRect(0, top, width, bottom, Paints.fillingPaint(getUnreadSeparatorBackgroundColor()));
      }
      TextPaint mBadge = getBadgePaint(uBadge.needFakeBold);
      // (user screenshot 2026-11-19: two lines at the edges with nothing between): in «Journal» the label stood in the
      // separator's content colour on the post's own colour — invisible; there it takes the theme's grey text
      int color = tgx101JournalHeader ? Theme.textDecentColor() : getUnreadSeparatorContentColor();
      mBadge.setColor(color);
      c.drawText(uBadge.text, pBadgeX, xBadgeTop + top, mBadge);
      if (isFirstUnread()) {
        int iconTop = Screen.dp(4.5f);
        Drawables.draw(c, iBadge, pBadgeIconX, iconTop + top, Paints.getUnreadSeparationPaint(color));
      }
    }

    if (useBubbles && !needViewGroup()) {
      drawBackground(view, c);
    }

    // TGx101: separator between channel posts (flat layout)
    if (!useBubbles && (flags & FLAG_HEADER_ENABLED) != 0) {
      int postGap = getPostGap();
      if (postGap > 0) {
        float y = postGap / 2f;
        c.drawLine(0, y, viewWidth, y, Paints.strokeSmallPaint(Theme.separatorColor()));
      }
    }

    final boolean savedTranslation = translation != 0f;
    if (savedTranslation) {
      c.save();
      c.translate(translation, 0);
    }

    // selection and highlight background
    if (!useBubbles && !needViewGroup()) {
      drawBackground(view, c);
    }

    final int contentOffset = getSelectableContentOffset(selectableFactor);
    if (contentOffset != 0) {
      c.save();
      c.translate(contentOffset * (Lang.rtl() ? -1 : 1), 0);
    }
    stickyOffsetX = translation + contentOffset * (Lang.rtl() ? -1 : 1);

    boolean hasBubble = useBubbles && useBubble();
    float lineFactor = 0f;
    if (hasBubble) {
      final int bubbleColor = Theme.getColor(isOutgoingBubble() && !useCircleBubble() ? ColorId.bubbleOut_background : ColorId.bubbleIn_background);
      lineFactor = Theme.getBubbleOutlineFactor();
      /*if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP && lineFactor < 1f) {
        c.save();
        int offset = Screen.dp(1.5f);
        c.clipRect(getActualLeftContentEdge(), bottomContentEdge - (xBubblePadding + xBubblePaddingSmall) * 2, getActualRightContentEdge(), bottomContentEdge + offset * 2);
        c.translate(0, offset);
        drawBubble(c, Paints.fillingPaint(Utils.alphaColor((1f - lineFactor) * .2f, 0xff000000)), false);
        c.restore();
      }*/
      if (lineFactor != 1f && !(tgx101Journal() && !isOutgoing())) {
        drawBubbleShadow(c, (1f - lineFactor) * tgx101BubbleShadow());
      }
      if (lineFactor != 0f) {
        int outlineColor = getOutlineColor();
        float outlineWidthDp = Theme.getBubbleOutlineSize();
        if (outlineWidthDp > 0f) {
          int outlineWidth = Math.max(1, Screen.dp(outlineWidthDp));
          drawBubble(c, Paints.getProgressPaint(ColorUtils.alphaColor(lineFactor, outlineColor), outlineWidth), true, 0);
        }
      }
      drawBubble(c, Paints.fillingPaint(bubbleColor), false, 0);
    }

    // Content universal
    if (needComplexReceiver()) {
      drawContent(view, c, pContentX, pContentY, pContentMaxWidth, complexReceiver);
    } else if (needGifReceiver()) {
      drawContent(view, c, pContentX, pContentY, pContentMaxWidth, previewReceiver, gifReceiver);
    } else if (needImageReceiver()) {
      drawContent(view, c, pContentX, pContentY, pContentMaxWidth, previewReceiver, contentReceiver);
    } else {
      drawContent(view, c, pContentX, pContentY, pContentMaxWidth);
    }

    // TGx101 (user 2026-11-15 «подсветка цитат внутри пузыря так и не заработала»): the quoted words are lit here, over
    // the bubble — they were drawn with the wave in drawBackground, which is the row's background under this view, so
    // the bubble's own fill covered them and nothing was seen
    if (highlightFactor != 0f && tgx101QuoteText != null) {
      if (tgx101WaveStart < 0) tgx101WaveStart = android.os.SystemClock.uptimeMillis();
      long quoteElapsed = android.os.SystemClock.uptimeMillis() - tgx101WaveStart;
      if (tgx101DrawQuoteHighlight(c, highlightFactor, quoteElapsed)) {
        if (!tgx101QuoteSeen) {
          tgx101QuoteSeen = true;
          org.thunderdog.challegram.Tgx101Diag.mark("jump: the quoted words are drawn in the message");
        }
        if (quoteElapsed < TGX101_JUMP_HOLD + TGX101_JUMP_FOLD + TGX101_JUMP_RING) view.postInvalidateOnAnimation();
      } else {
        org.thunderdog.challegram.Tgx101Diag.mark("jump: the quote is not found in the message's text — the whole message flashes");
        tgx101QuoteText = null; // the usual flash + wave
        tgx101WaveStart = -1;
        view.invalidate();
        if (view.getParent() instanceof View) ((View) view.getParent()).invalidate(); // the wave is in the row's background
      }
    }

    // TGx101: the jump flash over the bubble and its content — together with the wave in drawHighlight
    // (user 2026-10-05: «верни подсвечивание сообщения при переходе + к волне»)
    if (hasBubble && tgx101Journal() && !isOutgoing()) {
      // «Journal»: a dark stripe under each post with the channel's name in the middle
      // the link buttons are part of the post: its colour goes on under them and the stripe comes after
      float buttons = tgx101JournalButtonsHeight();
      if (buttons > 0) {
        c.drawRect(0, bubblePathRect.bottom, view.getMeasuredWidth(), bubblePathRect.bottom + buttons, Paints.fillingPaint(Theme.getColor(ColorId.bubbleIn_background)));
      }
      float top = bubblePathRect.bottom + buttons;
      if (tgx101JournalItemsUnderBubble()) {
        // (user 2026-11-08 «полоса отделяет реакции — зачем?»): a round video's reactions and comments stand under the
        // circle, outside its bubble — the stripe goes after them, not between the circle and its own reactions
        top = Math.max(top, findBottomEdge() - Screen.dp(TGX101_JOURNAL_STRIPE));
      }
      float bottom = top + Screen.dp(TGX101_JOURNAL_STRIPE);
      // user 2026-10-09 00:25 «разделение бесшовным, между постами 3 полужирные полоски (цвет настраивается), иконка канала
      // на 15 % больше полосок»: the gap has the post's own colour; three bold lines right of the channel's photo
      c.drawRect(0, top, view.getMeasuredWidth(), bottom, Paints.fillingPaint(Theme.getColor(ColorId.bubbleIn_background)));
      if (TGX101_JOURNAL_EDGE_LINES) {
        // (user 2026-11-19 «неплохо было бы разделять все посты подобными линиями, а не тремя полосками — их убрать»):
        // two hairlines from the edges with a gap in the middle, as the «New messages» divider draws them
        // (user 2026-11-19 «чуть толще и дай им менять цвет»): 1.5 dp, round ends, in the colour chosen for the lines between
        // «Journal» posts (theme settings → «Полоски в Журнале»; rainbow: red on the left, blue on the right)
        float y = (top + bottom) / 2f;
        int w = view.getMeasuredWidth();
        float edge = Screen.dp(12f), half = w * .22f, thick = Screen.dp(1.5f);
        int[] colors = Settings.instance().tgx101JournalLines() == Settings.TGX101_LINES_CHANNEL && sender != null && sender.getAccentColor() != null
          ? tgx101Same(sender.getAccentColor().getNameColor())
          : Settings.instance().tgx101JournalLineColors(Theme.isDark(), Theme.getColor(ColorId.textLink));
        android.graphics.RectF lr = Paints.getRectF();
        lr.set(edge, y - thick / 2f, w / 2f - half, y + thick / 2f);
        c.drawRoundRect(lr, thick / 2f, thick / 2f, Paints.fillingPaint(colors[0]));
        lr.set(w / 2f + half, y - thick / 2f, w - edge, y + thick / 2f);
        c.drawRoundRect(lr, thick / 2f, thick / 2f, Paints.fillingPaint(colors[2]));
      } else {
      int[] colors = Settings.instance().tgx101JournalLineColors(Theme.isDark(), Theme.getColor(ColorId.textLink));
      float line = Screen.dp(TGX101_JOURNAL_LINE), gap = Screen.dp(TGX101_JOURNAL_LINE_GAP);
      float block = line * 3 + gap * 2, y = (top + bottom) / 2f - block / 2f;
      // 2026-10-09 «полосы короче, можно лесенкой»: three short lines stepping down in length next to the photo
      float x0 = Screen.dp(12f) + tgx101JournalIconSize() + Screen.dp(10f);
      android.graphics.RectF lr = Paints.getRectF();
      for (int i = 0; i < 3; i++) {
        lr.set(x0, y, x0 + Screen.dp(TGX101_JOURNAL_LENGTHS[i]), y + line);
        c.drawRoundRect(lr, line / 2f, line / 2f, Paints.fillingPaint(colors[i]));
        y += line + gap;
      }
      // the channel's photo on the left — placed on the stripe as it is drawn now (user 2026-11-08 «съехало фото профиля»:
      // the stripe went under a round video's reactions, the photo stayed where layoutAvatar had put it, at the circle)
      int iconSize = tgx101JournalIconSize(), iconTop = Math.round((top + bottom) / 2f - iconSize / 2f);
      if (avatarReceiver.getTop() != iconTop) {
        int iconLeft = Lang.rtl() ? view.getMeasuredWidth() - Screen.dp(12f) - iconSize : Screen.dp(12f);
        avatarReceiver.setBounds(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize);
      }
      tgx101DrawAvatar(c, avatarReceiver);
      }
    }
    if (hasBubble) {
      if (needBubbleCornerFix()) {
        int padding = getBubbleContentPadding();
        drawCornerFixes(c, this, 1f,
          bubblePathRect.left + padding, bubblePathRect.top + padding, bubblePathRect.right - padding, bubblePathRect.bottom - padding,
          topLeftRadius, topRightRadius, bottomRightRadius, bottomLeftRadius);
      }
      // the flash goes after the corner fixes: they repaint the frame around a photo in the bubble colour and left
      // white edges in the highlight (video 10.10 13:00, «по краям пустоты»)
      if (highlightFactor != 0f && tgx101HighlightedChildId == 0 && tgx101QuoteText == null && !tgx101OutlineInsideMedia()) {
        // (user 2026-11-17, mockup «Подсветка при переходе», variant 2 «обводка»): a thin accent frame round the bubble
        // that holds and melts with the highlight, in place of the wash and the wave
        drawBubble(c, tgx101OutlinePaint(), true, 0);
        if (tgx101OutlineAppearing()) view.postInvalidateOnAnimation();
      }
      if (commentButton.isVisible() && commentButton.isInline()) {
        int left = leftContentEdge;
        int right = rightContentEdge;
        int bottom = bottomContentEdge;
        int top = bottom - commentButton.getAnimatedHeight(0, commentButton.getVisibility());
        if (needCommentButtonSeparator()) {
          int separatorColor = ColorUtils.alphaColor(0.15f * commentButton.getVisibility(), getDecentColor());
          Paint separatorPaint = Paints.strokeSmallPaint(separatorColor);
          c.drawLine(left + Screen.dp(7f), top, right - Screen.dp(7f), top, separatorPaint);
        }
        commentButton.draw(view, c, view, left, top, right, bottom);
      }
    }

    if (hasFooter()) {
      drawFooter(view, c);
    }

    // Header
    if ((flags & FLAG_HEADER_ENABLED) != 0) {
      // Avatar
      if (needAvatar()) {
        float cx = avatarReceiver.centerX();
        float cy = avatarReceiver.centerY();
        if (useFullWidth()) {
          c.drawCircle(cx, cy, xAvatarRadius + Screen.dp(2.5f), Paints.fillingPaint(Theme.getColor(ColorId.chatBackground)));
        }
        tgx101DrawAvatar(c, avatarReceiver);
      }

      // Author
      if (needName(true)) {
        int left = useBubbles ? getActualLeftContentEdge() + xBubblePadding + xBubblePaddingSmall : xContentLeft;
        int top = useBubbles ? topContentEdge + xBubbleNameTop : xNameTop + getHeaderPadding();
        boolean isPsa = isPsa() && forceForwardOrImportInfo();
        if (hAuthorNameT != null) {
          int newTop = useBubbles ? topContentEdge + Screen.dp(9f) : getHeaderPadding() + Screen.dp(1f);
          if (isPsa && hPsaTextT != null) {
            hPsaTextT.draw(c, left, left + hPsaTextT.getWidth(), 0, newTop);
            newTop += getPsaTitleHeight();
          }
          tgx101DrawAuthorName(c, left, newTop);
          if (hAuthorEmojiStatus != null) {
            hAuthorEmojiStatus.draw(c, left + hAuthorNameT.getWidth() + Screen.dp(3), newTop, 1f, view.getEmojiStatusReceiver());
          }
          if (sender.hasChatMark() && hAuthorChatMark != null) {
            int cmLeft = left + hAuthorNameT.getWidth() + Screen.dp(3f)
              + (hAuthorEmojiStatus != null ? hAuthorEmojiStatus.getWidth(Screen.dp(3)) : 0);
            RectF rct = Paints.getRectF();
            rct.set(cmLeft, newTop, cmLeft + hAuthorChatMark.getWidth() + Screen.dp(8f), newTop + hAuthorNameT.getLineHeight(false));
            c.drawRoundRect(rct, Screen.dp(2f), Screen.dp(2f), Paints.getProgressPaint(Theme.getColor(ColorId.textNegative), Screen.dp(1.5f)));
            cmLeft += Screen.dp(4f);
            hAuthorChatMark.draw(c, cmLeft, cmLeft + hAuthorChatMark.getWidth(), 0, newTop + ((hAuthorNameT.getLineHeight(false) - hAuthorChatMark.getLineHeight(false)) / 2));
          }
        }
        int right = getActualRightContentEdge() - xBubblePadding - xBubblePaddingSmall;
        if (useBubbles && needAdminSign() && hAdminNameT != null) {
          right -= hAdminNameT.getWidth();
          int y = top - Screen.dp(1.5f);
          hAdminNameT.draw(c, right, top - Screen.dp(12f));
        }
        if (useBubbles && needDrawChannelIconInHeader() && hAuthorNameT != null) {
          isChannelHeaderCounter.draw(c, (right - Screen.dp(6)), (top - Screen.dp(5)), Gravity.RIGHT | Gravity.BOTTOM, 1f, view, isOutgoing() ? ColorId.bubbleOut_time : ColorId.bubbleIn_time, isChannelHeaderCounterLastDrawRect);
        }
      }
    }

    if (!useBubbles) {
      // Plain mode time part

      boolean needMetadata = BitwiseUtils.hasFlag(flags, FLAG_HEADER_ENABLED);
      int top = getHeaderPadding() + xViewsOffset + Screen.dp(7f);

      // Time
      if (needMetadata) {
        c.drawText(time, pTimeLeft, xTimeTop + getHeaderPadding(), mTime(true));
      }

      int clockX = pClockLeft - Icons.getClockIconWidth() - Screen.dp(Icons.CLOCK_SHIFT_X);
      int viewsX = pTicksLeft - Icons.getSingleTickWidth() + ((flags & FLAG_HEADER_ENABLED) != 0 ? 0 : Screen.dp(1f)) - Screen.dp(Icons.TICKS_SHIFT_X);

      if (needDrawChannelIconInHeader() && hAuthorNameT != null) {
        isChannelHeaderCounter.draw(c, ((isSending() ? clockX : viewsX) + Screen.dp(7)), (pTicksTop + Screen.dp(5)), Gravity.LEFT, 1f, view, ColorId.iconLight, isChannelHeaderCounterLastDrawRect);
        clockX -= isChannelHeaderCounter.getScaledWidth(Screen.dp(1));
        viewsX -= isChannelHeaderCounter.getScaledWidth(Screen.dp(1));
      }

      // Clock, tick and views
      if (isSending()) {
        Icons.drawBitmap(
          c,
          R.drawable.deproko_baseline_clock_24,
          clockX,
          pClockTop - Screen.dp(Icons.CLOCK_SHIFT_Y),
          Paints.getIconLightPorterDuffPaint()
        );
      } else if (isFailed()) {
        tgx101DrawFailure(c, viewsX + Screen.dp(Icons.TICKS_SHIFT_X) + Icons.getSingleTickWidth() / 2f, pTicksTop + Screen.dp(6f) - Screen.dp(Icons.TICKS_SHIFT_Y) + Screen.dp(6f));
      } else if (shouldShowTicks() && getViewCountMode() != VIEW_COUNT_MAIN) {
        boolean unread = isUnread() && !noUnread();
        Icons.drawBitmap(
          c,
          unread ?
            R.drawable.deproko_baseline_check_single_24 :
            R.drawable.deproko_baseline_check_double_24,
          viewsX,
          pTicksTop - Screen.dp(Icons.TICKS_SHIFT_Y),
          unread ? Paints.getTicksPaint() : Paints.getTicksReadPaint()
        );
      }

      int right = pTicksLeft - (shouldShowTicks() ? Icons.getSingleTickWidth() + Screen.dp(2.5f) : 0); //needMetadata ? pTimeLeft - Screen.dp(4f) : pTicksLeft;
      if (needDrawChannelIconInHeader() && hAuthorNameT != null) {
        right -= isChannelHeaderCounter.getScaledWidth(Screen.dp(1));
      }

      // Edited
      if (shouldShowEdited()) {
        if (isBeingEdited()) {
          right -= Icons.getEditedIconWidth();
          right -= Screen.dp(COUNTER_ADD_MARGIN);
          Icons.drawBitmap(
            c,
            R.drawable.deproko_baseline_clock_24,
            pTicksLeft - (shouldShowTicks() ? Icons.getSingleTickWidth() + Screen.dp(2.5f) : 0) -
              Icons.getEditedIconWidth() - Screen.dp(6f),
            pTicksTop - Screen.dp(5f),
            Paints.getIconLightPorterDuffPaint()
          );
        } else {
          isEdited.draw(c, right, top, Gravity.RIGHT, 1f, view, ColorId.iconLight, isEditedCounterLastDrawRect);
          right -= isEdited.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN));
        }
      }

      if (shouldShowMessageRestrictedWarning()) {
        if (isRestrictedByTelegram()) {
          isRestricted.draw(c, right, top, Gravity.RIGHT, 1f, view, ColorId.NONE, isRestrictedCounterLastDrawRect);
          right -= isRestricted.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN));
        } else {
          isUnsupported.draw(c, right, top, Gravity.RIGHT, 1f, view, ColorId.iconLight, isRestrictedCounterLastDrawRect);
          right -= isUnsupported.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN));
        }
      }

      isPinned.draw(c, right, top, Gravity.RIGHT, 1f, view, getTimePartIconColorId());
      right -= isPinned.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN));
      if (needMetadata) {
        right -= Screen.dp(COUNTER_ADD_MARGIN);
        if (replyCounter.getVisibility() > 0f) {
          replyCounter.draw(c, right, top, Gravity.RIGHT, 1f, view, getTimePartIconColorId());
          right -= replyCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
        }
        if (getViewCountMode() == VIEW_COUNT_MAIN) {
          shareCounter.draw(c, right, top, Gravity.RIGHT, 1f, view, getTimePartIconColorId());
          right -= shareCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
          viewCounter.draw(c, right, top, Gravity.RIGHT, 1f, view, getTimePartIconColorId());
          right -= viewCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
        }
      }

      if (translationStyleMode() == Settings.TRANSLATE_MODE_INLINE) {
        isTranslatedCounter.draw(c, right, top, Gravity.RIGHT, 1f, isTranslatedCounterLastDrawRect);
        right -= isTranslatedCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
      }
      if (reactionsDrawMode == REACTIONS_DRAW_MODE_FLAT) {
        reactionsCounter.draw(c, right, top, Gravity.RIGHT, 1f, view, getTimePartIconColorId());
        right -= reactionsCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN));
        right -= reactionsCounterDrawable.getMinimumWidth();
        drawReactionsWithoutBubbles(c, right, top);
        right -= Screen.dp(5) * reactionsCounter.getVisibility();
      }
      if (reactionsDrawMode == REACTIONS_DRAW_MODE_ONLY_ICON) {
        shrinkedReactionsCounter.draw(c, right, top, Gravity.RIGHT, 1f, view, ColorId.NONE);
        setLastDrawReactionsPosition(right, top);
        right -= shrinkedReactionsCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN)) + Screen.dp(COUNTER_ADD_MARGIN);
      }
    }

    // Check box
    if (useBubbles) {
      if (selectableFactor > 0 && canBeSelected() && selectionFactor == 0f) { // TGx101: a selected one is drawn over the selection at the end
        tgx101DrawBubbleCheck(c, viewWidth, selectableFactor, contentOffset);
      }
    } else if (selectionFactor > 0f && !tgx101NoSelection) {
      double radians = Math.toRadians(45f);

      int x = (int) (xAvatarCenterX + (float) ((double) (xAvatarRadius) * Math.sin(radians)));
      int y;

      if ((flags & FLAG_HEADER_ENABLED) != 0) {
        y = (int) (xAvatarRadius + getHeaderPadding() + (float) ((double) (xAvatarRadius) * Math.cos(radians)));
      } else {
        y = pContentY + Screen.dp(8f);
      }

      RectF rectF = Paints.getRectF();
      int radius = Screen.dp(11f);
      rectF.set(x - radius, y - radius, x + radius, y + radius);

      if ((flags & FLAG_HEADER_ENABLED) != 0) {
        if (useFullWidth()) {
          final int color = Theme.getColor(ColorId.chatBackground);
          c.drawArc(rectF, 135f, 170f * selectionFactor, false, Paints.getOuterCheckPaint(color));
          c.drawArc(rectF, 305f, 195f * selectionFactor, false, Paints.getOuterCheckPaint(color));
        } else {
          c.drawArc(rectF, 135f, 170f * selectionFactor, false, Paints.getOuterCheckPaint(getSelectionColor(1f)));
        }
      } else if (useFullWidth()) {
        c.drawArc(rectF, 305f, 290f * selectionFactor, false, Paints.getOuterCheckPaint(getSelectionColor(1f)));
      }

      SimplestCheckBox.draw(c, x, y, selectionFactor, null);
    }

    // Inline keyboard
    if (inlineKeyboard != null && !inlineKeyboard.isEmpty()) {
      inlineKeyboard.draw(view, c, measureKeyboardLeft(), measureKeyboardTop());
    }

    // Reaction bubbles
    if (useReactionBubbles) {
      int top = (int) (tgx101ItemsBottomEdge() - messageReactions.getAnimatedHeight());
      if (!useBubbles) {
        if (commentButton.isVisible() && commentButton.isInline()) {
          top -= commentButton.getAnimatedHeight(-Screen.dp(2), commentButton.getVisibility());
        }
        int left = centerReactions() ? (int) (view.getMeasuredWidth() / 2f - messageReactions.getAnimatedWidth() / 2f) : xContentLeft;
        drawReactionsWithBubbles(c, view, left, top - Screen.dp(9));
      } else {
        if (useMediaBubbleReactions()) {
          drawReactionsWithBubbles(c, view, (int) bubblePathRect.left, top - Screen.dp(6));
        } else if (useStickerBubbleReactions()) {
          int left;
          if (centerReactions()) {
            left = (int) (view.getMeasuredWidth() / 2f - messageReactions.getAnimatedWidth() / 2f);
          } else {
            left = isOutgoingBubble() ? (useBubble() ? getContentX() : getActualRightContentEdge() - getContentWidth()) : (useBubble() && useCircleBubble() ? (int) bubblePathRect.left : getContentX());
            if (isOutgoingBubble() && messageReactions.getAnimatedWidth() > getContentWidth()) {
              left = (int) (getActualRightContentEdge() - messageReactions.getAnimatedWidth());
            }
          }
          if (commentButton.isVisible() && commentButton.isBubble()) {
            top -= commentButton.getAnimatedHeight(Screen.dp(5), commentButton.getVisibility());
          }
          drawReactionsWithBubbles(c, view, left, top - Screen.dp(6));
        } else {
          int x = (int) bubblePathRect.left + xReactionBubblePadding;
          int y = bottomContentEdge - (int) messageReactions.getAnimatedHeight() - timeAddedHeight - xReactionBubblePaddingBottom;
          if (commentButton.isVisible() && commentButton.isInline()) {
            y -= commentButton.getAnimatedHeight(0, commentButton.getVisibility());
          }
          float fade = tgx101ReactionsFade();
          if (fade >= 0f) {
            // a round video's text folding / opening: the reactions fade in the bubble and come up under the circle
            tgx101DrawReactionsFaded(c, view, x, y, fade);
            tgx101DrawReactionsFaded(c, view, x + tgx101ReactionsDx(), y + tgx101ReactionsDy(), 1f - fade);
          } else {
            drawReactionsWithBubbles(c, view, x + tgx101ReactionsDx(), y + tgx101ReactionsDy());
          }
        }
      }
    }

    if (commentButton.isVisible()) {
      if (useBubbles) {
        if (commentButton.isBubble()) {
          int left;
          if (useBubble()) {
            left = (int) bubblePathRect.left;
          } else {
            left = getContentX();
          }
          int bottom = tgx101ItemsBottomEdge() - Math.round((Screen.dp(5f) * commentButton.getVisibility()));
          int right = left + commentButton.getAnimatedWidth(0, 1f);
          int top = bottom - commentButton.getAnimatedHeight(0, commentButton.getVisibility());
          int inset = Math.round((right - left) * 0.2f * (1f - commentButton.getVisibility()));
          commentButton.draw(view, c, view, left + inset, top, right - inset, bottom);
        }
      } else {
        if (commentButton.isInline()) {
          float scale = commentButton.getVisibility();
          int bottom = findBottomEdge() - (useReactionBubbles ? Math.round(Screen.dp(2f) * scale) : 0);
          int top = bottom - commentButton.getAnimatedHeight(0, scale);
          commentButton.draw(view, c, view, 0, top, width, bottom);
        }
      }
    }

    if (useBubbles) {
      if (!needViewGroup() && useBubbleTime()) {
        tgx101DrawTime(c, view);
      }
    }

    // forward
    if (useForward() && tgx101FwdCard()) {
      tgx101DrawForwardCard(view, c);
    } else if (useForward()) {
      int forwardY = getForwardTop();
      int forwardTextTop = useBubbles ? pContentY - getBubbleForwardOffset() - (tgx101ForwardFirst() ? getBubbleReplyOffset() : 0) + Screen.dp(15f) : forwardY + Screen.dp(16f);

      // forward author and time
      boolean isPsa = isPsa() && !forceForwardOrImportInfo();
      int nameColor = isPsa ? getChatAuthorPsaColor() : getChatAuthorColor();
      int forwardTextLeft = getForwardAuthorNameLeft();

      int forwardX = forwardTextLeft + (isPsa ? (fPsaTextT != null ? fPsaTextT.getWidth() : 0) : (fAuthorNameT != null ? fAuthorNameT.getWidth() : 0)) + Screen.dp(6f);
      // TGx101 (user 2026-10-26 «область нажатия на того, на кого ссылаются, мала»): the whole «from … date» line is the target
      tgx101ForwardZone.set(forwardTextLeft - Screen.dp(12f), forwardTextTop - Screen.dp(22f), forwardX + fTimeWidth + Screen.dp(16f), forwardTextTop + Screen.dp(10f));
      TextPaint mTimePaint = useBubbles ? Paints.colorPaint(mTimeBubble(), getDecentColor()) : mTime(true);
      if (fTime != null) {
        // TGx101 (user 2026-10-26 «дату сместить максимально вправо, гармонично со временем верхнего сообщения»): in
        // bubbles the date sits at the bubble's right edge, the name gets the room up to it
        float timeX = useBubbles && !isPsa ? Math.max(forwardX, getInternalBubbleEndX() - fTimeWidth) : forwardX;
        c.drawText(fTime, timeX, forwardTextTop, mTimePaint);
        tgx101ForwardZone.right = Math.max(tgx101ForwardZone.right, timeX + fTimeWidth + Screen.dp(8f));
      }
      if (getViewCountMode() == VIEW_COUNT_FORWARD) {
        forwardX += Screen.dp(2f) + fTimeWidth + Screen.dp(COUNTER_ADD_MARGIN);
        int iconTop = forwardTextTop - Screen.dp(3f);
        viewCounter.draw(c, forwardX, iconTop, Gravity.LEFT, 1f, view, getDecentIconColorId());
        forwardX += viewCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
        shareCounter.draw(c, forwardX, iconTop, Gravity.LEFT, 1f, view, getDecentIconColorId());
        forwardX += shareCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
      }
      if (isPsa && fPsaTextT != null) {
        fPsaTextT.draw(c, forwardTextLeft, forwardTextLeft + fPsaTextT.getWidth(), 0, forwardTextTop - Screen.dp(13f));
        forwardTextTop += getPsaTitleHeight();
      }
      if (fAuthorNameT != null) {
        fAuthorNameT.draw(c, forwardTextLeft, forwardTextLeft + fAuthorNameT.getWidth(), 0, forwardTextTop - Screen.dp(13f));
      }

      int lineTop;
      int lineBottom;
      boolean mergeTop, mergeBottom;

      if (useBubbles) {
        lineTop = replyData != null ? (topContentEdge + (useBubble() ? xBubblePadding + xBubblePaddingSmall : Screen.dp(8f)) + (useBubbleName() ? getBubbleNameHeight() : 0)) : forwardY;
        lineBottom = bottomContentEdge - xBubblePadding - xBubblePaddingSmall - (useBubbleTime() ? getBubbleTimePartHeight() : 0);
        if (useReactionBubbles) {
          lineBottom = (int) (lineBottom - (messageReactions.getAnimatedHeight() + xReactionBubblePaddingTop * messageReactions.getVisibility()) + (getBubbleTimePartHeight() * (1f - messageReactions.getTimeHeightExpand()) * messageReactions.getVisibility())); // - xReactionBubblePaddingBottom * messageReactions.getVisibility());
        }
        if (commentButton.isVisible() && commentButton.isInline()) {
          lineBottom -= commentButton.getAnimatedHeight(0, commentButton.getVisibility());
        }
        mergeBottom = mergeTop = false;
      } else {
        if ((flags & FLAG_MERGE_FORWARD) != 0 && (flags & FLAG_HEADER_ENABLED) == 0) {
          lineTop = 0;
          mergeTop = true;
        } else {
          lineTop = forwardY;
          mergeTop = false;
        }

        if ((flags & FLAG_MERGE_BOTTOM) != 0) {
          lineBottom = height;
          mergeBottom = true;
        } else {
          lineBottom = forwardY + getForwardHeight() + (replyData != null ? ReplyComponent.height() : 0);
          mergeBottom = false;
        }
      }

      // TGx101 (user 2026-10-25 «когда "от Сергея" полоска тоже тонкая, 1,5»): as thin as the quote and reply lines
      float lineWidth = Screen.dp(1.5f);
      float lineLeft = getForwardLeft();
      float lineRight = lineLeft + lineWidth;

      RectF rectF = Paints.getRectF();
      rectF.set(lineLeft, lineTop, lineRight, lineBottom);
      final int lineColor = getForwardLineColor();
      c.drawRoundRect(rectF, lineWidth / 2f, lineWidth / 2f, Paints.fillingPaint(lineColor));

      if (mergeTop) {
        c.drawRect(lineLeft, lineTop, lineRight, lineTop + lineWidth, Paints.fillingPaint(lineColor));
      }
      if (mergeBottom) {
        c.drawRect(lineLeft, lineBottom - lineWidth, lineRight, lineBottom, Paints.fillingPaint(lineColor));
      }
      // c.drawRect(getForwardLeft(), lineTop, getForwardLeft() + Screen.dp(3f), lineBottom, Paints.fillingPaint(LINE_COLOR));
    }

    // reply
    if (replyData != null) {
      int startX, top, endX;

      int width = replyData.width(useBubbles && !useBubble());

      if (useBubbles) {
        top = topContentEdge + (useBubble() ? xBubblePadding + xBubblePaddingSmall : Screen.dp(8f)) + (useBubbleName() ? getBubbleNameHeight() : 0);
        if (isOutgoing() && (!useBubble() || separateReplyFromBubble())) {
          startX = getActualRightContentEdge() - width;
          endX = getInternalBubbleEndX();
          if (alignReplyHorizontally()) {
            startX = Math.min(startX - getContentWidth() - Screen.dp(TGX101_ASIDE_GAP), Screen.dp(12f)); // by the screen's other edge, as the reference
            top += Screen.dp(-4f); // from the sticker's own top, as the reference has it
          }
        } else {
          startX = useBubble() ? getInternalBubbleStartX() : getActualLeftContentEdge(); // TGx101: with no bubble, in line with the emoji under it
          endX = getInternalBubbleEndX();
          if (alignReplyHorizontally()) {
            startX = getActualLeftContentEdge() + getContentWidth() + Screen.dp(TGX101_ASIDE_GAP);
            top += Screen.dp(-4f);
          }
        }
      } else {
        top = pContentY - ReplyComponent.height();
        startX = useFullWidth() ? pRealContentX : pContentX;
        endX = viewWidth - startX;
      }

      if (useBubbles && isForward() && !forceForwardOrImportInfo()) {
        startX += xTextPadding;
      }

      if (tgx101ForwardFirst()) top += getBubbleForwardOffset() + Screen.dp(TGX101_FWD_QUOTE_TOP); // under «Forwarded from»
      // TGx101 (vivo screenshot 2026-12-08 22:38, «почему цитата вылезла за пузырь?»): over a narrow video without a caption the
      // quote was laid out for the video's whole width but starts inside the bubble's edge — it stuck out on the right by
      // that inset. A quote that doesn't fit before the bubble's inner end is laid out narrower
      if (useBubbles && !alignReplyHorizontally() && !(isOutgoing() && (!useBubble() || separateReplyFromBubble()))) {
        int available = endX - startX;
        if (available > Screen.dp(40f) && width > available) {
          replyData.layout(replyData.getMaxWidth() - (width - available));
          width = replyData.width(useBubbles && !useBubble());
        }
      }
      replyData.draw(c, startX, top, endX, width, replyReceiver, replyTextMediaReceiver, Lang.rtl());
    }

    if (contentOffset != 0) {
      c.restore();
    }

    if (savedTranslation) {
      c.restore();
      if (!needViewGroup()) {
        drawTranslate(view, c);
      }
    } else if (dismissFactor != 0f && !needViewGroup()) {
      drawTranslate(view, c);
    }

    if (useBubbles && highlightFactor != 0f && tgx101HighlightedChildId == 0) {
      float wash = tgx101JumpWash();
      if (wash > 0f) c.drawRect(0, findTopEdge(), view.getMeasuredWidth(), findBottomEdge(), Paints.fillingPaint(getSelectionColor(wash)));
      if (tgx101JumpWashMoving()) view.postInvalidateOnAnimation();
    }

    // TGx101 (user 2026-11-18 «когда выделено сообщение, то подсветка должна ложиться на сам пузырь или медиа тоже»):
    // the selection tint lies over the whole row — wallpaper, bubble and media alike; the check box stays clear on top
    if (useBubbles && selectionFactor != 0f) {
      if (tgx101TintUnder < 1f) drawSelection(view, c, getSelectionColor(1f - tgx101TintUnder));
      if (selectableFactor > 0 && canBeSelected()) {
        c.save();
        if (savedTranslation) c.translate(translation, 0);
        if (contentOffset != 0) c.translate(contentOffset * (Lang.rtl() ? -1 : 1), 0);
        tgx101DrawBubbleCheck(c, viewWidth, selectableFactor, contentOffset);
        c.restore();
      }
    }

    tgx101DrawGoToButton(c, viewWidth);
    startSetReactionAnimationIfReady();
    highlightUnreadReactionsIfNeeded();
    if (isHiddenFactor > 0f) {
      drawHiddenMessage(view, c, isHiddenFactor);
    }
  }

  // TGx101 (user 2026-10-19, video of the official app): in the screen with all pinned messages a round «→» beside each
  // bubble — right of an incoming one, left of an outgoing one — goes to that message in the chat
  private static final float TGX101_GO_TO_EDGE = 4f;
  private final RectF tgx101GoToRect = new RectF();
  private boolean tgx101GoToPressed;

  private boolean tgx101HasGoToButton () {
    MessagesController m = messagesController();
    return m != null && m.arePinnedMessages() && useBubbles() && !bubblePathRect.isEmpty();
  }

  private void tgx101DrawGoToButton (Canvas c, int viewWidth) {
    if (!tgx101HasGoToButton()) {
      tgx101GoToRect.setEmpty();
      return;
    }
    float r = Screen.dp(15f), gap = Screen.dp(8f);
    boolean onRight = !isOutgoingBubble() != Lang.rtl();
    // (a person's report 2026-12-27): a channel's bubble leaves 28 dp beside it, the button needs 38 — a half of it was cut off
    // by the screen's edge. Closer to the bubble then, never past the edge
    float edge = Screen.dp(TGX101_GO_TO_EDGE) + r;
    float cx = onRight ? Math.min(bubblePathRect.right + gap + r, viewWidth - edge) : Math.max(bubblePathRect.left - gap - r, edge);
    float cy = bubblePathRect.bottom - r;
    tgx101GoToRect.set(cx - r, cy - r, cx + r, cy + r);
    c.drawCircle(cx, cy, r, Paints.fillingPaint(ColorUtils.alphaColor(tgx101GoToPressed ? .8f : 1f, tgx101CircleButtonColor())));
    Drawable icon = Drawables.get(R.drawable.baseline_arrow_forward_24);
    if (icon != null) {
      int restoreToCount = Views.save(c);
      c.scale(Lang.rtl() ? -.75f : .75f, .75f, cx, cy);
      Drawables.draw(c, icon, cx - icon.getMinimumWidth() / 2f, cy - icon.getMinimumHeight() / 2f, Paints.getInlineBubbleIconPaint(getBubbleButtonTextColor()));
      Views.restore(c, restoreToCount);
    }
  }

  private boolean tgx101OnGoToTouch (MessageView view, MotionEvent e) {
    if (tgx101GoToRect.isEmpty() || !tgx101HasGoToButton()) return false;
    float slop = Screen.dp(6f);
    boolean inside = e.getX() >= tgx101GoToRect.left - slop && e.getX() <= tgx101GoToRect.right + slop && e.getY() >= tgx101GoToRect.top - slop && e.getY() <= tgx101GoToRect.bottom + slop;
    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN:
        if (!inside) return false;
        tgx101GoToPressed = true;
        view.invalidate();
        return true;
      case MotionEvent.ACTION_MOVE:
        return tgx101GoToPressed;
      case MotionEvent.ACTION_UP:
        if (!tgx101GoToPressed) return false;
        tgx101GoToPressed = false;
        view.invalidate();
        if (inside) {
          ViewUtils.onClick(view);
          messagesController().openPreviewMessage(this);
        }
        return true;
      case MotionEvent.ACTION_CANCEL:
        if (!tgx101GoToPressed) return false;
        tgx101GoToPressed = false;
        view.invalidate();
        return true;
    }
    return false;
  }

  public final void drawHiddenMessage (MessageView view, Canvas c, float isHiddenFactor) {
    final int viewWidth = view.getMeasuredWidth();
    final int viewHeight = view.getMeasuredHeight();
    final int y = getHeaderPadding();

    c.drawRect(0, y, viewWidth, viewHeight, Paints.fillingPaint(ColorUtils.alphaColor(isHiddenFactor, Theme.getColor(ColorId.filling))));
    // c.drawRect(0, y, viewWidth, y + 1, Paints.fillingPaint(ColorUtils.alphaColor(isHiddenFactor, Theme.getColor(ColorId.separator))));
    c.drawRect(0, viewHeight - 1, viewWidth, viewHeight, Paints.fillingPaint(ColorUtils.alphaColor(isHiddenFactor, Theme.getColor(ColorId.separator))));
  }

  protected final boolean needColoredNames () {
    return !isOutgoingBubble();
  }

  private int getInternalBubbleStartX () {
    return getActualLeftContentEdge() + xBubblePadding + xBubblePaddingSmall;
  }

  private int getInternalBubbleEndX () {
    return getActualRightContentEdge() - xBubblePadding - xBubblePaddingSmall;
  }

  public final int getSelectableContentOffset (float selectableFactor) {
    return useBubbles() && !isOutgoingBubble() && !headerDisabled() ? (int) (Screen.dp(28f) * selectableFactor) : 0;
  }

  /** TGx101: how far the content is drawn to the right of the view (the selection-mode checkbox room) */
  public final int tgx101ContentShiftX () {
    return getSelectableContentOffset(manager.getSelectableFactor()) * (Lang.rtl() ? -1 : 1);
  }

  private void tgx101DrawBubbleCheck (Canvas c, int viewWidth, float selectableFactor, int contentOffset) {
    if (tgx101NoSelection) return;
    int centerY = (findTopEdge() / 2 + findBottomEdge() / 2);
    int centerX = Screen.dp(18f) - contentOffset;
    if (contentOffset != 0) {
      centerX -= Screen.dp(28f) * (1f - selectableFactor);
    }
    if (Lang.rtl()) {
      centerX = viewWidth - centerX;
    }

    // float darkFactor = Theme.getDarkFactor();
    float transparency = manager.controller().wallpaper().getBackgroundTransparency();
    c.drawCircle(centerX, centerY, Screen.dp(9f) + (int) (Screen.dp(1f) * (1f - transparency)), Paints.strokeBigPaint(ColorUtils.alphaColor(selectableFactor, ColorUtils.fromToArgb(Theme.getColor(ColorId.bubble_messageCheckOutline), Theme.getColor(ColorId.bubble_messageCheckOutlineNoWallpaper), transparency))));
    SimplestCheckBox.draw(c, centerX, centerY, selectionFactor, null);
  }

  public final void drawOverlay (MessageView view, Canvas c) {
    int contentOffset = getSelectableContentOffset(manager.getSelectableFactor());
    MessageViewGroup parentViewGroup = view.getParentMessageViewGroup();
    if (parentViewGroup != null) {
      parentViewGroup.setSelectableTranslation(contentOffset);
    }
    final boolean savedContentTranslation = contentOffset != 0;
    int globalRestoreToCount = -1;
    if (savedContentTranslation) {
      globalRestoreToCount = Views.save(c);
      c.translate(contentOffset, 0);
    }
    final boolean savedTranslation = translation != 0f;
    int restoreToCount = -1;
    if (savedTranslation) {
      restoreToCount = Views.save(c);
      c.translate(translation, 0);
    }
    drawOverlay(view, c, pContentX, pContentY, pContentMaxWidth);
    if (savedTranslation) {
      Views.restore(c, restoreToCount);
      drawTranslate(view, c);
    } else if (dismissFactor != 0f) {
      drawTranslate(view, c);
    }
    if (useBubbles()) {
      if (useBubbleTime()) {
        tgx101DrawTime(c, view);
      }
    }
    if (savedContentTranslation) {
      Views.restore(c, globalRestoreToCount);
    }
  }

  protected void drawOverlay (MessageView view, Canvas c, int startX, int startY, int maxWidth) {
    // Override
  }

  protected void drawContent (MessageView view, Canvas c, int startX, int startY, int maxWidth) {
    // These two dots should never appear in MessagesListView

    c.drawCircle(startX + 5f, startY + 5f, 5f, Paints.fillingPaint(Theme.radioFillingColor()));
    c.drawCircle(startX + maxWidth - 5f, startY + 5f, 5f, Paints.fillingPaint(Theme.radioFillingColor()));
  }

  protected void drawContent (MessageView view, Canvas c, int startX, int startY, int maxWidth, ComplexReceiver receiver) {
    // These two dots should never appear in MessagesListView

    c.drawCircle(startX + 5f, startY + 5f, 5f, Paints.fillingPaint(Theme.radioFillingColor()));
    c.drawCircle(startX + maxWidth - 5f, startY + 5f, 5f, Paints.fillingPaint(Theme.radioFillingColor()));
  }

  protected void drawContent (MessageView view, Canvas c, int startX, int startY, int maxWidth, Receiver preview, Receiver receiver) {
    // These two dots should never appear in MessagesListView

    c.drawCircle(startX + 5f, startY + 5f, 5f, Paints.fillingPaint(Theme.radioFillingColor()));
    c.drawCircle(startX + maxWidth - 5f, startY + 5f, 5f, Paints.fillingPaint(Theme.radioFillingColor()));
  }

  public boolean needImageReceiver () {
    return false;
  }

  public boolean needViewGroup () {
    return false;
  }

  public int getChildrenWidth () {
    return getContentWidth();
  }

  public int getChildrenHeight () {
    return getContentHeight();
  }

  public int getChildrenLeft () {
    return pContentX;
  }

  public int getChildrenTop () {
    return pContentY;
  }

  public boolean needGifReceiver () {
    return false;
  }

  public boolean needComplexReceiver () {
    return false;
  }

  // Touch

  private void setViewAttached (boolean isAttached) {
    boolean nowIsAttached = (flags & FLAG_ATTACHED) != 0;
    if (isAttached != nowIsAttached) {
      flags = BitwiseUtils.setFlag(flags, FLAG_ATTACHED, isAttached);
      onMessageAttachStateChange(isAttached);
      if (isAttached) {
        manager.viewMessages(false);
      }
    }
  }

  public boolean isAttachedToView () {
    return BitwiseUtils.hasFlag(flags, FLAG_ATTACHED);
  }

  protected void onMessageAttachStateChange (boolean isAttached) {
    // override
  }

  public void handleUiMessage (int what, int arg1, int arg2) {
    // override
  }

  private boolean hasAttachedToAnything () {
    return currentViews.hasAnyTargetToInvalidate() || (overlayViews != null && overlayViews.hasAnyTargetToInvalidate());
  }

  public final void onAttachedToView (@Nullable MessageView view) {
    if (hAuthorEmojiStatus != null) {
      hAuthorEmojiStatus.onAppear();
    }

    setViewAttached(view != null || hasAttachedToAnything());
    if (currentViews.attachToView(view) && view != null) {
      onMessageAttachedToView(view, true);
    }
    if (view != null) {
      applyWholeChatTranslation();
    }
  }

  public final void onDetachedFromView (@Nullable MessageView view) {
    if (currentViews.detachFromView(view) && view != null) {
      onMessageAttachedToView(view, false);
    }
    setViewAttached(hasAttachedToAnything());
  }

  protected void onMessageAttachedToView (@NonNull MessageView view, boolean attached) { }

  public final void onAttachedToOverlayView (@Nullable View view) {
    setViewAttached(view != null || hasAttachedToAnything());
    if (view != null && overlayViews != null) {
      if (overlayViews.attachToView(view)) {
        onMessageAttachedToOverlayView(view, true);
      }
    }
  }

  public final void onDetachedFromOverlayView (@Nullable View view) {
    if (overlayViews != null && overlayViews.detachFromView(view) && view != null) {
      onMessageAttachedToOverlayView(view, false);
    }
    setViewAttached(hasAttachedToAnything());
  }

  protected void onMessageAttachedToOverlayView (@NonNull View view, boolean attached) { }

  // Invalidate attached views

  public final void requestLayout () {
    currentViews.requestLayout();
  }

  public final boolean hasAnyTargetToInvalidate () {
    return currentViews.hasAnyTargetToInvalidate();
  }

  /**
   * Synonym to {@link #hasAnyTargetToInvalidate()}
   * @return false, when layout must be updated immediately
   */
  protected final boolean needAnimateChanges () {
    return hasAnyTargetToInvalidate() && controller().getParentOrSelf().isAttachedToNavigationController() && BitwiseUtils.hasFlag(flags, FLAG_LAYOUT_BUILT) && UI.inUiThread();
  }

  public final boolean isLayoutBuilt () {
    return BitwiseUtils.hasFlag(flags, FLAG_LAYOUT_BUILT);
  }

  public final void invalidate () {
    currentViews.invalidate();
  }

  public final void invalidateParentOrSelf (boolean invalidateOverlay) {
    invalidate();
    if (needViewGroup()) {
      invalidateParent();
    }
    if (invalidateOverlay) {
      invalidateOverlay();
    }
  }

  public final void invalidateParentOrSelf (int left, int top, int right, int bottom, boolean invalidateOverlay) {
    invalidate(left, top, right, bottom);
    if (needViewGroup()) {
      invalidateParent(left, top, right, bottom);
    }
    if (invalidateOverlay) {
      invalidateOverlay();
    }
  }

  public final void invalidateParent () {
    currentViews.invalidateParent();
  }

  public final void invalidateParent (int left, int top, int right, int bottom) {
    currentViews.invalidateParent(left, top, right, bottom);
  }

  public final void invalidate (boolean withOverlay) {
    currentViews.invalidate();
    if (withOverlay && overlayViews != null) {
      overlayViews.invalidate();
    }
  }

  public final void invalidateOverlay () {
    if (overlayViews != null) {
      overlayViews.invalidate();
    }
  }

  public final void invalidateOverlay (int left, int top, int right, int bottom) {
    if (overlayViews != null) {
      overlayViews.invalidate(left, top, right, bottom);
    }
  }

  /*public final void invalidateOutline (boolean withInvalidate) {
    currentViews.invalidateOutline(withInvalidate);
  }*/

  public final void invalidate (int left, int top, int right, int bottom) {
    currentViews.invalidate(left, top, right, bottom);
  }

  public final void postInvalidate () {
    currentViews.postInvalidate();
  }

  public final void postInvalidate (boolean withOverlay) {
    currentViews.postInvalidate();
    if (withOverlay && overlayViews != null) {
      overlayViews.postInvalidate();
    }
  }

  public final void performClickSoundFeedback () {
    currentViews.performClickSoundFeedback();
  }

  public final void performShakeAnimation (boolean isPositive) {
    performWithViews(view -> view.shake(isPositive));
  }

  public final void performConfettiAnimation (int pivotX, int pivotY) {
    performWithViews(view -> context().performConfetti(view, pivotX, pivotY));
  }

  private void performWithViews (@NonNull RunnableData<MessageView> act) {
    for (View view : currentViews) {
      act.runWithData((MessageView) view);
    }
  }

  public final @Nullable View findCurrentView () {
    return currentViews.findAnyTarget();
  }

  @Override
  public final boolean invalidateContent (Object cause) {
    if (cause == replyData) {
      invalidateReplyReceiver();
    } else {
      invalidateContentReceiver();
    }
    return true;
  }

  public final void invalidateContentReceiver (long messageId, int arg) {
    performWithViews(view -> view.invalidateContentReceiver(msg.chatId, messageId, arg));
  }

  public final void invalidatePreviewReceiver () {
    performWithViews(view -> view.invalidatePreviewReceiver(msg.chatId, msg.id));
  }

  public final void invalidateContentReceiver () {
    performWithViews(view -> view.invalidateContentReceiver(msg.chatId, msg.id, -1));
  }

  public final void invalidateContentReceiver (int arg) {
    performWithViews(view -> view.invalidateContentReceiver(msg.chatId, msg.id, arg));
  }

  public final void invalidateReplyReceiver () {
    performWithViews(view -> view.invalidateReplyReceiver(msg.chatId, msg.id));
  }

  public final void invalidateTextMediaReceiver () {
    performWithViews(view -> requestTextMedia(view.getTextMediaReceiver()));
  }

  public final void invalidateEmojiStatusReceiver () {
    performWithViews(view -> requestAuthorTextMedia(view.getEmojiStatusReceiver()));
  }

  public final void invalidateAvatarsReceiver () {
    performWithViews(view -> requestCommentsResources(view.getAvatarsReceiver(), true));
  }

  public final void invalidateGiveawayReceiver () {
    performWithViews(view -> requestGiveawayAvatars(view.getGiveawayAvatarsReceiver(), true));
  }

  public final void invalidateReactionFilesReceiver () {
    performWithViews(view -> requestReactions(view.getReactionsComplexReceiver()));
  }

  public final void invalidateTextMediaReceiver (@NonNull Text text, @Nullable TextMedia textMedia) {
    performWithViews(view -> view.invalidateTextMediaReceiver(this, text, textMedia));
  }

  public final void invalidateReplyTextMediaReceiver (@NonNull Text text, @Nullable TextMedia textMedia) {
    performWithViews(view -> view.invalidateReplyTextMediaReceiver(this, text, textMedia));
  }

  // Touch

  public boolean allowLongPress (float x, float y) {
    if (messagesController().inSelectMode()) {
      return true;
    }
    if (!tgx101GoToRect.isEmpty() && tgx101GoToRect.contains(x, y)) {
      return false; // TGx101: the pinned list's «→»
    }
    if (commentButton.isVisible() && commentButton.contains(x, y)) {
      // long press is handled in commentButton
      return false;
    }
    return true;
  }

  @CallSuper
  public boolean performLongPress (View view, float x, float y) {
    boolean result = false;
    if (inlineKeyboard != null) {
      result = inlineKeyboard.performLongPress(view);
    }
    if (messageReactions.getTotalCount() > 0 && useReactionBubbles()) {
      result = messageReactions.performLongPress(view) || result;
    }
    if (hasFooter()) {
      result = footerText.performLongPress(view) || result;
    }
    clickHelper.cancel(view, x, y);
    if (hAuthorNameT != null) {
      hAuthorNameT.cancelTouch();
    }
    if (fAuthorNameT != null) {
      fAuthorNameT.cancelTouch();
    }
    return result;
  }

  public boolean shouldIgnoreTap (MotionEvent e) {
    return e.getY() < findTopEdge();
  }

  private static boolean checkClickOnRect (RectF rectF, float x, float y, float accuracy) {
    RectF rect = Paints.getRectF();
    rect.set(rectF);
    rect.inset(-accuracy, -accuracy);
    return rect.contains(x, y);
  }

  private int getClickType (MessageView view, float x, float y) {
    if (isTranslated()) {
      if (checkClickOnRect(isTranslatedCounterLastDrawRect, x, y, Screen.dp(4))) {
        return CLICK_TYPE_TRANSLATE_MESSAGE_ICON;
      }
    }

    if (needDrawChannelIconInHeader() && hAuthorNameT != null) {
      if (checkClickOnRect(isChannelHeaderCounterLastDrawRect, x, y, Screen.dp(4))) {
        return CLICK_TYPE_CHANNEL_MESSAGE_ICON;
      }
    }

    if (shouldShowMessageRestrictedWarning()) {
      if (checkClickOnRect(isRestrictedCounterLastDrawRect, x, y, Screen.dp(4))) {
        return CLICK_TYPE_MESSAGE_RESTRICTED_ICON;
      }
    }

    if (shouldShowEdited()) {
      if (checkClickOnRect(isEditedCounterLastDrawRect, x, y, Screen.dp(4))) {
        return CLICK_TYPE_MESSAGE_EDITED_ICON;
      }
    }

    if (hasHeader() && needAvatar() && view.getAvatarReceiver().isInsideReceiver(x, y)) {
      return CLICK_TYPE_AVATAR; // TGx101: before the reply, which now takes its whole row
    }
    if (replyData != null && replyData.isInside(x, y, useBubbles() && !useBubble())) {
      return CLICK_TYPE_REPLY;
    }
    return CLICK_TYPE_NONE;
  }

  private final ClickHelper clickHelper = new ClickHelper(new ClickHelper.Delegate() {
    @Override
    public boolean needClickAt (View view, float x, float y) {
      clickType = getClickType((MessageView) view, x, y);
      return clickType != CLICK_TYPE_NONE;
    }

    @Override
    public void onClickAt (View view, float x, float y) {
      switch (clickType) {
        case CLICK_TYPE_TRANSLATE_MESSAGE_ICON: {
          openLanguageSelectorInlineMode();
          break;
        }
        case CLICK_TYPE_CHANNEL_MESSAGE_ICON: {
          openMessageFromChannel();
          break;
        }
        case CLICK_TYPE_MESSAGE_RESTRICTED_ICON: {
          showMessageTooltip((targetView, outRect) -> {
            isRestrictedCounterLastDrawRect.round(outRect);
            outRect.top -= Screen.dp(6);
          }, Lang.getString(isRestrictedByTelegram() ?
            R.string.MessageRestrictedByTelegram :
            R.string.MessageUnsupportedHint), 2500);
          break;
        }
        case CLICK_TYPE_MESSAGE_EDITED_ICON: {
          showMessageTooltip((targetView, outRect) -> {
              isEditedCounterLastDrawRect.round(outRect);
              outRect.top -= Screen.dp(6);
            },
            Lang.getRelativeDate(
              getEditDate(), TimeUnit.SECONDS,
              tdlib.currentTimeMillis(), TimeUnit.MILLISECONDS,
              true, 60, R.string.message_edited, false
            ),
            2500);
          break;
        }
        case CLICK_TYPE_REPLY: {
          if (isRepliesChat() && Td.hasMessageSource(msg.forwardInfo)) {
            // TGx101 (user 2026-10-27 14:17, as the official app): in «Replies» a tap on the quoted comment opens the answer
            // to it — in the comments of that post — not the comment itself
            tgx101OpenRepliesSource();
            break;
          }
          if (msg.replyTo != null && msg.replyTo.getConstructor() == TdApi.MessageReplyToMessage.CONSTRUCTOR) {
            TdApi.MessageReplyToMessage replyToMessage = (TdApi.MessageReplyToMessage) msg.replyTo;
            if (replyData != null && replyData.getError() != null) {
              buildContentHint(view, getReplyLocationProvider(), false).show(tdlib, replyData.toErrorText());
            } else {
              if (replyToMessage.chatId != msg.chatId) {
                if (replyToMessage.chatId == 0 || replyToMessage.messageId == 0) {
                  buildContentHint(view, getReplyLocationProvider(), false).show(tdlib, Lang.getString(R.string.MessageReplyPrivate));
                } else {
                  tdlib.ui().openMessage(controller(), replyToMessage.chatId, new MessageId(replyToMessage), openParameters());
                }
              } else if (isScheduled()) {
                tdlib.ui().openMessage(controller(), replyToMessage.chatId, new MessageId(replyToMessage), openParameters());
              } else if (controller() instanceof org.thunderdog.challegram.ui.MessagesController && ((org.thunderdog.challegram.ui.MessagesController) controller()).tgx101IsPinnedList()) {
                org.thunderdog.challegram.component.chat.MessagesManager.tgx101AllowFlashOnce(replyToMessage.messageId);
                org.thunderdog.challegram.component.chat.MessagesManager.tgx101SetQuoteJump(replyToMessage.messageId,
                  !Td.isEmpty(replyToMessage.quote) ? replyToMessage.quote.text.text : null, !Td.isEmpty(replyToMessage.quote) ? replyToMessage.quote.position : -1);
                ((org.thunderdog.challegram.ui.MessagesController) controller()).tgx101OpenFromPinnedList(new MessageId(replyToMessage));
              } else {
                org.thunderdog.challegram.component.chat.MessagesManager.tgx101AllowFlashOnce(replyToMessage.messageId); // TGx101: the only flash + wave
                // a reply to a quote highlights only the quoted words (user 2026-10-08 19:56, like the official app)
                org.thunderdog.challegram.component.chat.MessagesManager.tgx101SetQuoteJump(replyToMessage.messageId,
                  !Td.isEmpty(replyToMessage.quote) ? replyToMessage.quote.text.text : null, !Td.isEmpty(replyToMessage.quote) ? replyToMessage.quote.position : -1);
                highlightOtherMessage(new MessageId(replyToMessage));
              }
            }
          }
          break;
        }
        case CLICK_TYPE_AVATAR: {
          onAvatarClick(view);
          break;
        }
      }
      clickType = CLICK_TYPE_NONE;
    }
  });

  protected final void highlightOtherMessage (MessageId messageId) {
    manager.controller().highlightMessage(messageId, toMessageId());
  }

  protected final void highlightOtherMessage (long otherMessageId) {
    highlightOtherMessage(new MessageId(msg.chatId, otherMessageId));
  }

  private float mInitialTouchX;
  private float mInitialTouchY;
  private final android.graphics.RectF tgx101ForwardZone = new android.graphics.RectF();
  private boolean tgx101ForwardPressed;

  private boolean tgx101ForwardTouch (MessageView view, MotionEvent e) {
    if (!useForward() || forwardInfo == null || isPsa() || tgx101ForwardZone.isEmpty()) return false;
    float x = e.getX(), y = e.getY();
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        tgx101ForwardPressed = tgx101ForwardZone.contains(x, y);
        return tgx101ForwardPressed;
      case MotionEvent.ACTION_MOVE:
        if (tgx101ForwardPressed && (Math.abs(x - mInitialTouchX) > Screen.getTouchSlop() || Math.abs(y - mInitialTouchY) > Screen.getTouchSlop())) {
          tgx101ForwardPressed = false;
        }
        return tgx101ForwardPressed;
      case MotionEvent.ACTION_UP:
        if (tgx101ForwardPressed && tgx101ForwardZone.contains(x, y)) {
          tgx101ForwardPressed = false;
          org.thunderdog.challegram.tool.Tgx101Haptics.feedback(view, android.view.HapticFeedbackConstants.KEYBOARD_TAP);
          forwardInfo.open(view, fAuthorNameT, null, openParameters(), null);
          return true;
        }
        tgx101ForwardPressed = false;
        return false;
      case MotionEvent.ACTION_CANCEL:
        tgx101ForwardPressed = false;
        return false;
    }
    return false;
  }

  public boolean onTouchEvent (MessageView view, MotionEvent e) {
    /*if ((flags & FLAG_HEADER_ENABLED) == 0 && (msg.forwardInfo == null || forwardInfo == null) && replyData == null && (inlineKeyboard == null || inlineKeyboard.isEmpty())) {
      return false;
    }*/
    if (tgx101OnGoToTouch(view, e)) {
      return true;
    }
    if (e.getAction() == MotionEvent.ACTION_DOWN) {
      mInitialTouchX = e.getX();
      mInitialTouchY = e.getY();
    }
    if (tgx101ForwardTouch(view, e)) {
      return true;
    }

    if (hasHeader() && needName(true)) {
      if (hAuthorNameT != null && hAuthorNameT.onTouchEvent(view, e))
        return true;
      if (hPsaTextT != null && hPsaTextT.onTouchEvent(view, e))
        return true;
    }
    if (useForward()) {
      if (fPsaTextT != null && fPsaTextT.onTouchEvent(view, e))
        return true;
      if (fAuthorNameT != null && fAuthorNameT.onTouchEvent(view, e))
        return true;
    }
    if (hasFooter()) {
      if (footerText.onTouchEvent(view, e))
        return true;
    }
    if (!isEventLog() && inlineKeyboard != null && !inlineKeyboard.isEmpty() && inlineKeyboard.onTouchEvent(view, e)) {
      return true;
    }
    if (useReactionBubbles()) {
      if (messageReactions.onTouchEvent(view, e)) {
        return true;
      }
    }
    if (commentButton.onTouchEvent(view, e)) {
      return true;
    }
    return clickHelper.onTouchEvent(view, e);
  }

  private static final int CLICK_TYPE_NONE = 0;
  private static final int CLICK_TYPE_REPLY = 1;
  private static final int CLICK_TYPE_AVATAR = 2;
  private static final int CLICK_TYPE_CHANNEL_MESSAGE_ICON = 3;
  private static final int CLICK_TYPE_TRANSLATE_MESSAGE_ICON = 4;
  private static final int CLICK_TYPE_MESSAGE_RESTRICTED_ICON = 5;
  private static final int CLICK_TYPE_MESSAGE_EDITED_ICON = 6;
  private static final int CLICK_TYPE_CHANNEL_MESSAGE_SENDER_ICON = 7;

  private int clickType = CLICK_TYPE_NONE;

  // Header

  public void updateDate () {
    setDate(genDate());
    if (useBubbles() || (flags & FLAG_HEADER_ENABLED) != 0) {
      layoutInfo();
    }
  }

  private void setDate (String date) {
    this.date = date;
    boolean needFakeBold = Text.needFakeBold(date);
    this.flags = BitwiseUtils.setFlag(flags, FLAG_DATE_FAKE_BOLD, needFakeBold);
    // TextPaint paint = useBubbles() ? Paints.getDatePaint() : Paints.getTitlePaint(false);
    TextPaint paint = useBubbles() ? Paints.getBoldPaint13(needFakeBold) : Paints.getTitlePaint(needFakeBold);
    this.pDateWidth = StringUtils.isEmpty(date) ? 0 : (int) U.measureText(date, paint);
  }

  // TGx101 (user 2026-12-25, a screenshot of the reference «ответ на сообщение… должно быть красиво»): what a sticker or a
  // big emoji answers stands beside it, not as a slab above — while there is room for a few words and the sticker is as
  // tall as the block may be
  protected boolean tgx101CanReplyAside () {
    return false;
  }

  public final boolean alignReplyHorizontally () {
    return replyData != null && useBubbles() && !useBubble() && tgx101CanReplyAside()
      && tgx101ReplyAsideWidth() >= Screen.dp(96f) && getContentHeight() >= replyData.tgx101MaxHeight();
  }

  private int tgx101ReplyAsideWidth () {
    return Math.min(this.width - computeBubbleLeft() - getContentWidth() - Screen.dp(TGX101_ASIDE_GAP) - Screen.dp(8f), Screen.dp(240f));
  }

  private static final float TGX101_ASIDE_GAP = 6f;

  private void buildHeader () {
    int currentWidth = this.width;

    if ((flags & FLAG_HEADER_ENABLED) != 0 || useBubbles()) {
      layoutAvatar();
      layoutInfo();
    }

    if ((flags & FLAG_SHOW_BADGE) != 0) {
      float center = (float) currentWidth / 2f;
      float badgeWidth = uBadge != null ? U.measureText(uBadge.text, getBadgePaint(uBadge.needFakeBold)) : 0;

      if (isFirstUnread()) {
        // badge has icon
        pBadgeX = (int) (center - (badgeWidth + Screen.dp(7f) + iBadge.getMinimumWidth()) / 2f);
      } else {
        // badge has no icon
        pBadgeX = (int) (center - badgeWidth / 2f);
      }
      pBadgeIconX = pBadgeX + (int) badgeWidth + Screen.dp(2f);
    }

    pClockTop = getHeaderPadding() + Screen.dp(3.5f);
    pTicksTop = getHeaderPadding() + Screen.dp(3f);

    if ((flags & FLAG_HEADER_ENABLED) != 0) {
      pClockLeft = pTimeLeft - Screen.dp(6f);
      pTicksLeft = pTimeLeft - Screen.dp(3f);
    } else {
      pClockLeft = currentWidth - Screen.dp(17f);
      pTicksLeft = currentWidth - Screen.dp(15f);

      if (replyData != null && !alignReplyHorizontally()) {
        pClockTop += ReplyComponent.height();
        pTicksTop += ReplyComponent.height();
      }
    }
  }

  public TdApi.Message findReplyMarkupMessage () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        TdApi.Message markup = null;
        for (TdApi.Message msg : combinedMessages) {
          if (msg.replyMarkup != null) {
            if (markup != null) {
              return null;
            }
            markup = msg;
          }
        }
        return markup;
      }
    }
    return msg;
  }

  protected void buildReactions (boolean animated) {
    if (useReactionBubbles()) {
      if (useBubbles()) {
        if (useMediaBubbleReactions()) {
          messageReactions.measureReactionBubbles(computeBubbleWidth() + getBubblePaddingLeft() + getBubblePaddingRight());
        } else if (useStickerBubbleReactions()) {
          messageReactions.measureReactionBubbles(Math.max(getContentWidth(), (int) (getEstimatedContentMaxWidth() * 0.85f)));
        } else {
          messageReactions.measureReactionBubbles((computeBubbleWidth() + getBubblePaddingLeft() + getBubblePaddingRight() - xReactionBubblePadding * 2), computeBubbleTimePartWidth(true, true));
        }
      } else {
        messageReactions.measureReactionBubbles(getEstimatedContentMaxWidth(), 0);
      }
    }
    messageReactions.resetReactionsAnimator(animated);
  }

  private void buildMarkup () {
    TdApi.Message replyMarkupMessage = findReplyMarkupMessage();
    if (replyMarkupMessage != null && replyMarkupMessage.replyMarkup != null && replyMarkupMessage.replyMarkup.getConstructor() == TdApi.ReplyMarkupInlineKeyboard.CONSTRUCTOR) {
      if (inlineKeyboard == null) {
        inlineKeyboard = new TGInlineKeyboard(this, true);
        inlineKeyboard.setViewProvider(currentViews);
      }
      if (useBubbles() && useBubble()) {
        int width = getActualRightContentEdge() - getActualLeftContentEdge();
        int maxWidth = pRealContentMaxWidth + getBubblePaddingLeft() + getBubblePaddingRight();
        if (tgx101Journal() && !isOutgoing()) {
          // «Journal»: the buttons fill the post's width with a margin on each side, like its text
          width = maxWidth = width - Screen.dp(TGX101_JOURNAL_BUTTONS_INSET) * 2;
        }
        inlineKeyboard.set(replyMarkupMessage.id, (TdApi.ReplyMarkupInlineKeyboard) replyMarkupMessage.replyMarkup, width, maxWidth);
      } else {
        inlineKeyboard.set(replyMarkupMessage.id, (TdApi.ReplyMarkupInlineKeyboard) replyMarkupMessage.replyMarkup, getContentWidth(), pRealContentMaxWidth);
      }
    } else if (inlineKeyboard != null) {
      inlineKeyboard.clear();
    }
  }

  public final int getForwardOrImportDate () {
    return msg.forwardInfo != null && msg.forwardInfo.date != 0 ?
      msg.forwardInfo.date :
    msg.importInfo != null && msg.importInfo.date != 0 ?
      msg.importInfo.date :
    0;
  }
  
  public final boolean forceForwardOrImportInfo () {
    if (msg.importInfo != null) {
      return true;
    }
    TdApi.MessageForwardInfo forwardInfo = msg.forwardInfo;
    return forwardInfo != null && !isOutgoing() && (
      BitwiseUtils.hasFlag(flags, FLAG_SELF_CHAT) ||
      (isChannelAutoForward() && forwardInfo.origin.getConstructor() == TdApi.MessageOriginChannel.CONSTRUCTOR &&
        forwardInfo.source != null && forwardInfo.source.chatId == ((TdApi.MessageOriginChannel) forwardInfo.origin).chatId) ||
      (isPsa() && !sender.isUser() && useBubbles()) ||
      isRepliesChat());
  }

  public boolean isImported () {
    return msg.importInfo != null;
  }

  public final boolean isChannelAutoForward () {
    return tdlib.isChannelAutoForward(msg);
  }

  public final boolean isRepliesChat () {
    return tdlib.isRepliesChat(msg.chatId);
  }

  public final boolean isMessageThread () {
    return messagesController().getMessageThread() != null;
  }

  // TGx101 «Не подглядывай!» inside the chat (user 2026-11-12): the photo beside a message blurred like the chat list's

  private org.thunderdog.challegram.data.Tgx101Peek.Painter tgx101PeekName;

  /** The sender's name over a message — a group member, a channel in the classic look (user 2026-11-12 «и названия в
   *  пузырях групп и каналов») — blurred like the chat list's names */
  private void tgx101DrawAuthorName (Canvas c, int left, int top) {
    final Text name = hAuthorNameT;
    if (name == null) return;
    int peek = org.thunderdog.challegram.data.Tgx101Peek.strengthInside(msg.chatId, org.thunderdog.challegram.data.Tgx101Peek.PART_TITLE);
    if (peek <= 0) {
      name.draw(c, left, left + name.getWidth(), 0, top);
      return;
    }
    if (tgx101PeekName == null) tgx101PeekName = new org.thunderdog.challegram.data.Tgx101Peek.Painter();
    int spread = Screen.dp(6f), h = name.getLineHeight(false);
    tgx101PeekName.draw(c, left - spread, top - spread, left + name.getWidth() + spread, top + h + spread, peek,
      cc -> name.draw(cc, left, left + name.getWidth(), 0, top), cc -> {
        float inset = h * .18f;
        android.graphics.RectF r = Paints.getRectF();
        r.set(left, top + inset, left + name.getWidth(), top + h - inset);
        cc.drawRoundRect(r, r.height() / 2f, r.height() / 2f, Paints.fillingPaint(ColorUtils.alphaColor(.35f, Theme.textDecentColor())));
      });
  }

  private org.thunderdog.challegram.data.Tgx101Peek.Painter tgx101PeekAvatar;

  /** TGx101 (user 2026-11-26 «индикатор онлайн в чатах нужно добавить»): the green dot of a sender who is online, on
   *  their avatar by the messages in groups (as in the chat list) */
  private void tgx101DrawOnline (Canvas c, AvatarReceiver avatarReceiver) {
    if (!org.thunderdog.challegram.unsorted.Settings.instance().tgx101MessageOnlineDot()) return;
    if (sender == null || !sender.isUser() || tdlib.isSelfUserId(sender.getUserId()) || isOutgoing()) return;
    if (!tdlib.cache().isOnline(sender.getUserId())) return;
    DrawAlgorithms.drawOnline(c, avatarReceiver, 1f, Theme.getColor(ColorId.chatBackground), Theme.getColor(ColorId.online));
  }

  private void tgx101DrawAvatar (Canvas c, AvatarReceiver avatarReceiver) {
    int peek = org.thunderdog.challegram.data.Tgx101Peek.strengthInside(msg.chatId, org.thunderdog.challegram.data.Tgx101Peek.PART_AVATAR);
    if (peek <= 0) {
      if (avatarReceiver.needPlaceholder()) avatarReceiver.drawPlaceholder(c);
      avatarReceiver.draw(c);
      tgx101DrawOnline(c, avatarReceiver);
      return;
    }
    if (tgx101PeekAvatar == null) tgx101PeekAvatar = new org.thunderdog.challegram.data.Tgx101Peek.Painter();
    int spread = Screen.dp(8f);
    tgx101PeekAvatar.draw(c, avatarReceiver.getLeft() - spread, avatarReceiver.getTop() - spread, avatarReceiver.getRight() + spread, avatarReceiver.getBottom() + spread, peek, cc -> {
      if (avatarReceiver.needPlaceholder()) avatarReceiver.drawPlaceholder(cc);
      avatarReceiver.draw(cc);
    }, cc -> cc.drawCircle(avatarReceiver.centerX(), avatarReceiver.centerY(), avatarReceiver.getWidth() / 2f, Paints.fillingPaint(ColorUtils.alphaColor(.35f, Theme.textDecentColor()))));
  }

  private boolean hasAvatar;

  private void layoutAvatar () {
    if (tgx101Journal() && !isOutgoing()) {
      hasAvatar = true; // «Journal»: the channel's photo on the stripe
      return;
    }
    if (useBubbles() && !needAvatar()) {
      hasAvatar = false;
      return;
    }
    if (this.chat == null) {
      this.chat = tdlib.chat(msg.chatId);
    }
    hasAvatar = true;
    // FIXME: better logic behind this method
  }

  protected static final float LETTERS_SIZE = 16f;
  protected static final float LETTERS_SIZE_SMALL = 15f;

  private boolean onAvatarClick (View view) {
    return openProfile(view, null, null, null, ((MessageView) view).getAvatarReceiver());
  }

  private boolean onNameClick (View view, Text text, TextPart part, @Nullable TdlibUi.UrlOpenParameters openParameters) {
    if (part.getEntity() != null && part.getEntity().getTag() instanceof Long) {
      manager.controller().setInputInlineBot(msg.viaBotUserId, viaBotUsername);
      return true;
    } else if (needDrawChannelIconInHeader()) {
      return openMessageFromChannel();
    } else {
      return openProfile(view, text, part, openParameters, null);
    }
  }

  private boolean openProfile (View view, @Nullable Text text, TextPart part, @Nullable TdlibUi.UrlOpenParameters openParameters, @Nullable Receiver receiver) {
    if (forceForwardOrImportInfo()) {
      forwardInfo.open(view, text, part, openParameters, receiver);
    } else if (isSponsoredMessage()) {
      openSponsoredMessage();
    } else if (sender.isUser()) {
      tdlib.ui().openPrivateProfile(controller(), sender.getUserId(), openParameters);
    } else if (sender.isChat()) {
      tdlib.ui().openChatProfile(controller(), sender.getChatId(), null, openParameters);
    } else {
      return false;
    }
    return true;
  }

  private boolean onForwardClick (View view, Text text, TextPart part, @Nullable TdlibUi.UrlOpenParameters openParameters) {
    if (part.getEntity() == null && text.getEntityCount() == 1)
      return false;
    if (part.getEntity() != null && part.getEntity().getTag() instanceof Long) {
      manager.controller().setInputInlineBot(msg.viaBotUserId, viaBotUsername);
    } else {
      forwardInfo.open(view, text, part, openParameters, null);
    }
    return true;
  }

  public TdlibUi.UrlOpenParameters openParameters () {
    return new TdlibUi.UrlOpenParameters().sourceMessage(this);
  }

  private Text makeChatMark (int maxWidth) {
    return new Text.Builder(Lang.getString(sender.isFake() ? R.string.FakeMark : R.string.ScamMark), maxWidth, Paints.robotoStyleProvider(10f), TextColorSets.Regular.NEGATIVE)
      .singleLine()
      .allBold()
      .clipTextArea()
      .build();
  }

  private static final boolean APPLY_ACCENT_TO_FORWARDS = true;

  /** TGx101 (user 2026-12-06 «неправильно отображаются отправленные сообщения в супер-группу»): in a forum's one feed
   * the own messages had no name line, so nothing said which topic each went to — they get a line with the topic alone */
  private boolean tgx101OwnInForumFeed () {
    if (msg == null || !isOutgoing() || !(msg.topicId instanceof TdApi.MessageTopicForum)) return false;
    org.thunderdog.challegram.ui.MessagesController c = messagesController();
    return c != null && c.getMessageTopicId() == null && tdlib.isForum(msg.chatId);
  }

  /** TGx101: in a forum's one feed two messages of different topics are never one group — each group's name line tells its topic */
  private boolean tgx101OtherTopic (TdApi.Message top) {
    if (msg == null || top == null || !(msg.topicId instanceof TdApi.MessageTopicForum || top.topicId instanceof TdApi.MessageTopicForum)) return false;
    org.thunderdog.challegram.ui.MessagesController c = messagesController();
    if (c == null || c.getMessageTopicId() != null || !tdlib.isForum(msg.chatId)) return false;
    return !Td.equalsTo(top.topicId, msg.topicId);
  }

  /** TGx101 (approved mockup «Группы с темами», Б): in a group's one feed each message's name line carries its topic */
  private String tgx101WithTopic (String authorName) {
    if (StringUtils.isEmpty(authorName) || msg == null || !(msg.topicId instanceof TdApi.MessageTopicForum)) return authorName;
    org.thunderdog.challegram.ui.MessagesController c = messagesController();
    if (c == null || c.getMessageTopicId() != null || !tdlib.isForum(msg.chatId)) return authorName;
    if (isOutgoing()) {
      String own = org.thunderdog.challegram.ui.Tgx101TopicsController.topicName(tdlib, msg.chatId, msg.topicId, () -> {
        if (!isDestroyed()) {
          rebuildLayout();
          requestLayout();
          invalidate();
        }
      });
      return own != null ? own : authorName;
    }
    String topic = org.thunderdog.challegram.ui.Tgx101TopicsController.topicName(tdlib, msg.chatId, msg.topicId, () -> {
      if (!isDestroyed()) {
        rebuildLayout();
        requestLayout();
        invalidate();
      }
    });
    return topic != null ? authorName + " · " + topic : authorName;
  }

  private Text makeName (String authorName, TdlibAccentColor accentColor, boolean available, boolean isPsa, boolean hideName, long viaBotUserId, int maxWidth, boolean isForward) {
    if (maxWidth <= 0)
      return null;
    boolean hasBot = viaBotUserId != 0;
    TdApi.User viaBot = viaBotUserId != 0 ? tdlib.cache().user(viaBotUserId) : null;
    String viaBotUsername = "";
    if (hasBot) {
      if (Td.hasUsername(viaBot)) {
        viaBotUsername = "@" + Td.primaryUsername(viaBot);
      } else if (TD.isUserDeleted(viaBot)) {
        viaBotUsername = Lang.getString(R.string.DeactivatedBot);
      } else {
        viaBotUsername = TD.getUserName(viaBot);
      }
    }
    int textRes = isPsa ? (hasBot ? R.string.PsaFromXViaBot : R.string.PsaFromX) : (hasBot ? hideName ? R.string.message_viaBot : R.string.message_nameViaBot : 0);
    CharSequence text;
    boolean allActive = textRes == R.string.PsaFromXViaBot || textRes == R.string.PsaFromX, allBold = false;
    if (textRes == 0) {
      if (hideName) {
        return null;
      }
      if (isForward) {
        // TGx101 (user 2026-10-25 «переслано убери, от оставь — от и имя»): «от Сергей» + the date — a bare name over the
        // quote read as a second author line, «Forwarded from» left no room for the name
        String fromName = forwardInfo instanceof TGSourceUser ? ((TGSourceUser) forwardInfo).tgx101FromName() : authorName;
        if (tgx101FwdCard()) {
          // the full name, «Наталья страховка», the label above says «from»
          SpannableStringBuilder b = new SpannableStringBuilder(authorName);
          b.setSpan(new TextEntityCustom(controller(), tdlib, authorName, 0, authorName.length(), TextEntityCustom.FLAG_CLICKABLE | (available ? TextEntityCustom.FLAG_BOLD : 0), openParameters()), 0, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          text = b;
          allBold = available; // user 2026-11-21: as heavy as the reference's name
        } else

        text = Lang.getString(R.string.Tgx101ForwardFrom, (target, argStart, argEnd, argIndex, needFakeBold) -> new TextEntityCustom(controller(), tdlib, target.toString(), argStart, argEnd, TextEntityCustom.FLAG_CLICKABLE | (available ? TextEntityCustom.FLAG_BOLD : 0), openParameters()), fromName);
        allActive = true;
      } else {
      SpannableStringBuilder b = new SpannableStringBuilder(authorName);
      b.setSpan(new TextEntityCustom(controller(), tdlib, authorName, 0, authorName.length(), TextEntityCustom.FLAG_CLICKABLE, openParameters()), 0, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      text = b;
      allActive = true;
      allBold = available;
      }
    } else if (textRes == R.string.PsaFromXViaBot || textRes == R.string.message_nameViaBot) { // author via bot
      text = Lang.getString(textRes, (target, argStart, argEnd, argIndex, needFakeBold) -> new TextEntityCustom(controller(), tdlib, target.toString(), argStart, argEnd, TextEntityCustom.FLAG_CLICKABLE | (argIndex == 1 || available ? TextEntityCustom.FLAG_BOLD : 0), openParameters()).setTag(argIndex == 1 ? viaBotUserId : null), authorName, viaBotUsername);
    } else if (textRes == R.string.PsaFromX) { // author
      text = Lang.getString(textRes, (target, argStart, argEnd, argIndex, needFakeBold) -> Lang.newBoldSpan(needFakeBold), authorName);
      allActive = true;
    } else { // via bot
      text = Lang.getString(textRes, (target, argStart, argEnd, argIndex, needFakeBold) -> new TextEntityCustom(controller(), tdlib, target.toString(), argStart, argEnd, TextEntityCustom.FLAG_CLICKABLE | TextEntityCustom.FLAG_BOLD, openParameters()).setTag(viaBotUserId), viaBotUsername);
    }
    TextColorSet colorTheme;
    if (isPsa) {
      colorTheme = getChatAuthorPsaColorSet();
    } else if ((APPLY_ACCENT_TO_FORWARDS || !isForward) && needColoredNames() && accentColor != null) {
      colorTheme = new TextColorSetOverride(getChatAuthorColorSet()) {
        @Override
        public int clickableTextColor (boolean isPressed) {
          return accentColor.getNameColor();
        }

        @Override
        public long mediaTextComplexColor () {
          return accentColor.getNameComplexColor();
        }

        @Override
        public int backgroundColor (boolean isPressed) {
          return isPressed ? ColorUtils.alphaColor(.2f, accentColor.getNameColor()) : 0;
        }

        @Override
        public int backgroundColorId (boolean isPressed) {
          return isPressed ? Theme.extractColorValue(accentColor.getNameComplexColor()) : 0;
        }
      };
    } else {
      colorTheme = getChatAuthorColorSet();
    }

    if (!(tdlib.isSelfChat(chat) && forwardInfo != null) && !hasBot && !isForward && sender.isUser()) {
      hAuthorEmojiStatus = EmojiStatusHelper.makeDrawable(null, tdlib, tdlib.cache().user(sender.getUserId()), tgx101StatusColors(colorTheme), (text1, specificMedia) -> invalidateEmojiStatusReceiver(), EmojiStatusHelper.TGX101_BADGE_SHARED);
      hAuthorEmojiStatus.invalidateTextMedia();
      maxWidth -= hAuthorEmojiStatus.getWidth(Screen.dp(3));
    }

    return new Text.Builder(tdlib, text, openParameters(), maxWidth, getNameStyleProvider(), colorTheme, null)
      .singleLine()
      .clipTextArea()
      .allBold(allBold)
      .allClickable(allActive)
      .viewProvider(currentViews)
      .onClick(isForward ? this::onForwardClick : this::onNameClick)
      .build();
  }

  private void layoutInfo () {
    final int reactionsDrawMode = getReactionsDrawMode();
    boolean isPsa = isPsa() && forceForwardOrImportInfo();

    if (useBubbles()) {
      // time part
      pTimeWidth = (int) U.measureText(time, mTimeBubble());

      // header part
      int maxWidth = (allowMessageHorizontalExtend() ? pRealContentMaxWidth : getContentWidth()) + getBubblePaddingRight() + getBubblePaddingRight() - (xBubblePadding + xBubblePaddingSmall) * 2;

      if (needAdminSign()) {
        hAdminNameT = new Text.Builder(getAdministratorSign(), maxWidth, getTimeTextStyleProvider(), getDecentColorSet()).singleLine().build();
        maxWidth -= hAdminNameT.getWidth();
      } else {
        hAdminNameT = null;
      }

      final String authorName = tgx101WithTopic(getDisplayAuthor());
      if (needName(true) && maxWidth > 0) {
        if (!forceForwardOrImportInfo() && sender.hasChatMark()) {
          hAuthorChatMark = makeChatMark(maxWidth);
          maxWidth -= hAuthorChatMark.getWidth();
        }
        isChannelHeaderCounter.showHide(needDrawChannelIconInHeader(), false);
        if (needDrawChannelIconInHeader()) {
          maxWidth -= isChannelHeaderCounter.getScaledWidth(Screen.dp(5));
        }
        hAuthorAccentColor = forceForwardOrImportInfo() ? forwardInfo.getAuthorAccentColor() : sender.getAccentColor();
        hAuthorNameT = makeName(authorName, hAuthorAccentColor, !(forceForwardOrImportInfo() && forwardInfo instanceof TGSourceHidden), isPsa, !needName(false), msg.forwardInfo == null || forceForwardOrImportInfo() ? msg.viaBotUserId : 0, maxWidth, false);
        if (tgx101IsOwnChannelPost()) {
          hAuthorNameT = null; // TGx101: the channel's own name under its posts is redundant and pushed out the views
        }
      } else {
        hAuthorAccentColor = null;
        hAuthorNameT = null;
        hAuthorChatMark = null;
        isChannelHeaderCounter.showHide(false, false);
      }
      if (isPsa) {
        CharSequence text = Lang.getPsaNotificationType(controller(), msg.forwardInfo.publicServiceAnnouncementType);
        hPsaTextT = new Text.Builder(tdlib, text, openParameters(), maxWidth, getNameStyleProvider(), getChatAuthorPsaColorSet(), null)
          .allClickable()
          .singleLine()
          .viewProvider(currentViews)
          .onClick(this::onNameClick)
          .build();
      } else {
        hPsaTextT = null;
      }

      if ((flags & FLAG_LAYOUT_BUILT) != 0) {
        buildBubble(false);
      }

      return;
    }

    int currentWidth = this.width;

    pTimeWidth = (int) U.measureText(time, mTime(false));
    int timePaddingRight = Screen.dp(16f);
    pTimeLeft = currentWidth - pTimeWidth - timePaddingRight;

    int totalMaxWidth = currentWidth - xContentLeft - Screen.dp(4f);
    int max = totalMaxWidth - timePaddingRight - pTimeWidth;

    if (shouldShowTicks()) {
      max -= Screen.dp(3f) + Icons.getSingleTickWidth() + Screen.dp(3f);
    }

    if (shouldShowEdited()) {
      if (isBeingEdited()) {
        max -= Screen.dp(6f) + Icons.getEditedIconWidth();
      } else {
        max -= isEdited.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN)) + Screen.dp(COUNTER_ADD_MARGIN);
      }
    }

    String authorName;
    if (forceForwardOrImportInfo()) {
      authorName = forwardInfo.getAuthorName();
    } else {
      authorName = tgx101WithTopic(sender.getName());
    }

    max -= isPinned.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN)) + Screen.dp(COUNTER_ADD_MARGIN);
    if (shouldShowMessageRestrictedWarning()) {
      if (isRestrictedByTelegram()) {
        max -= isRestricted.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN)) + Screen.dp(COUNTER_ADD_MARGIN);
      } else {
        max -= isUnsupported.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN)) + Screen.dp(COUNTER_ADD_MARGIN);
      }
    }
    if (replyCounter.getVisibility() > 0f) {
      max -= replyCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
    }
    if (getViewCountMode() == VIEW_COUNT_MAIN) {
      max -= shareCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
      max -= viewCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
    }
    if (reactionsDrawMode == REACTIONS_DRAW_MODE_FLAT) {
      max -= reactionsCounterDrawable.getMinimumWidth();
      max -= reactionsCounter.getScaledWidth(Screen.dp(8));
    }
    if (reactionsDrawMode == REACTIONS_DRAW_MODE_ONLY_ICON) {
      max -= shrinkedReactionsCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
    }
    if (translationStyleMode() == Settings.TRANSLATE_MODE_INLINE) {
      max -= isTranslatedCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
    }
    int nameMaxWidth;
    if (isPsa) {
      nameMaxWidth = totalMaxWidth;
      CharSequence text = Lang.getPsaNotificationType(controller(), msg.forwardInfo.publicServiceAnnouncementType);
      hPsaTextT = max <= 0 ? null :
        new Text.Builder(tdlib, text, openParameters(), max, getNameStyleProvider(), getChatAuthorPsaColorSet(), null)
        .allClickable()
        .singleLine()
        .viewProvider(currentViews)
        .onClick(this::onNameClick)
        .build();
    } else {
      hPsaTextT = null;
      nameMaxWidth = max;
    }
    if (nameMaxWidth > 0) {
      if (!forceForwardOrImportInfo() && sender.hasChatMark()) {
        hAuthorChatMark = makeChatMark(totalMaxWidth);
        nameMaxWidth -= hAuthorChatMark.getWidth() + Screen.dp(8f);
      }
      isChannelHeaderCounter.showHide(needDrawChannelIconInHeader(), false);
      if (needDrawChannelIconInHeader()) {
        nameMaxWidth -= isChannelHeaderCounter.getScaledWidth(Screen.dp(1));
      }
      hAuthorAccentColor = forceForwardOrImportInfo() ? forwardInfo.getAuthorAccentColor() : sender.getAccentColor();
      hAuthorNameT = makeName(authorName, hAuthorAccentColor, !(forceForwardOrImportInfo() && forwardInfo instanceof TGSourceHidden), isPsa, !needName(false), msg.forwardInfo == null || forceForwardOrImportInfo() ? msg.viaBotUserId : 0, nameMaxWidth, false);
      if (tgx101IsOwnChannelPost()) {
        hAuthorNameT = null; // TGx101: see above
      }
    } else {
      hAuthorNameT = null;
      hAuthorAccentColor = null;
      hAuthorChatMark = null;
      isChannelHeaderCounter.showHide(false, false);
    }
  }

  private String getDisplayAuthor () {
    if (forceForwardOrImportInfo()) {
      return forwardInfo.getAuthorName();
    } else {
      return sender.getName();
    }
  }

  private void loadForward () {
    if (msg.forwardInfo != null) {
      switch (msg.forwardInfo.origin.getConstructor()) {
        case TdApi.MessageOriginUser.CONSTRUCTOR: {
          forwardInfo = new TGSourceUser(this, (TdApi.MessageOriginUser) msg.forwardInfo.origin);
          break;
        }
        case TdApi.MessageOriginChat.CONSTRUCTOR: {
          forwardInfo = new TGSourceChat(this, (TdApi.MessageOriginChat) msg.forwardInfo.origin);
          break;
        }
        case TdApi.MessageOriginChannel.CONSTRUCTOR: {
          forwardInfo = new TGSourceChat(this, (TdApi.MessageOriginChannel) msg.forwardInfo.origin);
          break;
        }
        case TdApi.MessageOriginHiddenUser.CONSTRUCTOR: {
          forwardInfo = new TGSourceHidden(this, (TdApi.MessageOriginHiddenUser) msg.forwardInfo.origin);
          break;
        }
        default: {
          Td.assertMessageOrigin_f2224a59();
          throw Td.unsupported(msg.forwardInfo.origin);
        }
      }
    } else if (msg.importInfo != null) {
      forwardInfo = new TGSourceHidden(this, msg.importInfo);
    } else {
      return;
    }
    buildForwardTime();
    forwardInfo.load();
  }

  void rebuildForward () {
    if ((flags & FLAG_LAYOUT_BUILT) != 0) {
      if (useBubbles() && allowMessageHorizontalExtend()) {
        rebuildLayout();
      } else {
        buildForward();
      }
    }
  }

  private void buildForward () {
    if (!useForward() || forwardInfo == null) {
      return;
    }

    fTimeWidth = U.measureText(fTime, useBubbles() ? mTimeBubble() : mTime(false));

    float totalMax;
    if (useBubbles()) {
      totalMax = allowMessageHorizontalExtend() ? pRealContentMaxWidth : getContentWidth() + (getBubblePaddingRight() + getBubblePaddingLeft() - (xBubblePaddingSmall + xBubblePadding) * 2);
    } else {
      totalMax = this.width - xfContentLeft - xPaddingRight;
    }

    float max = tgx101FwdCard() ? totalMax - Screen.dp(TGX101_FWD_AVATAR + 6f) : totalMax - fTimeWidth - xTimePadding;
    if (getViewCountMode() == VIEW_COUNT_FORWARD) {
      max -= viewCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN)) +
        shareCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
    }

    boolean isPsa = isPsa() && !forceForwardOrImportInfo();
    fAuthorNameAccentColor = forwardInfo.getAuthorAccentColor();
    fAuthorNameT = makeName(forwardInfo.getAuthorName(), fAuthorNameAccentColor, !(forwardInfo instanceof TGSourceHidden), isPsa, false, msg.viaBotUserId, (int) (isPsa ? totalMax : max), true);
    if (isPsa) {
      CharSequence text = Lang.getPsaNotificationType(controller(), msg.forwardInfo.publicServiceAnnouncementType);
      fPsaTextT = new Text.Builder(tdlib, text, openParameters(), (int) max, getNameStyleProvider(), getChatAuthorPsaColorSet(), null)
        .allClickable()
        .singleLine()
        .onClick(this::onForwardClick)
        .build();
    } else {
      fPsaTextT = null;
    }
  }

  public int getForwardLineColor () {
    return APPLY_ACCENT_TO_FORWARDS && !isOutgoingBubble() && fAuthorNameAccentColor != null ? fAuthorNameAccentColor.getVerticalLineColor() : getVerticalLineColor();
  }

  public int getForwardAuthorNameLeft () {
    return useBubbles() ? getInternalBubbleStartX() + tgx101FwdIndent() : xfContentLeft;
  }

  private void loadReply () {
    replyData = new ReplyComponent(this);
    replyData.setUseColorize(!isOutgoingBubble());
    replyData.setViewProvider(currentViews);
    replyData.load();
  }

  public void onReplyLoaded () {

  }

  @MessageChangeType
  private int performContentfulUpdate (FutureBool act) {
    int height = getHeight();
    int width = getWidth();
    int contentWidth = getContentWidth();
    boolean updated = act.getBoolValue();
    if (updated) {
      if (width != getWidth() || contentWidth != getContentWidth()) {
        buildMarkup();
      }
      return height == getHeight() ? MESSAGE_INVALIDATED : MESSAGE_CHANGED;
    }
    return MESSAGE_NOT_CHANGED;
  }

  @MessageChangeType
  public final int replaceMessagePreview (long chatId, long messageId, TdApi.MessageContent newContent) {
    return performContentfulUpdate(() -> {
      boolean replyUpdated = Td.equalsTo(msg.replyTo, chatId, messageId) && replyData != null;
      if (replyUpdated) {
        replyData.replaceMessageContent(messageId, newContent);
      }
      return handleMessagePreviewChange(chatId, messageId, newContent) || replyUpdated;
    });
  }

  protected boolean handleMessagePreviewChange (long chatId, long messageId, TdApi.MessageContent newContent) {
    return false;
  }

  @MessageChangeType
  public final int removeMessagePreview (long chatId, long messageId) {
    return performContentfulUpdate(() -> {
      boolean replyUpdated = Td.equalsTo(msg.replyTo, chatId, messageId) && replyData != null;
      if (replyUpdated) {
        replyData.deleteMessageContent(messageId);
      }
      return handleMessagePreviewDelete(chatId, messageId) || replyUpdated;
    });
  }

  protected boolean handleMessagePreviewDelete (long chatId, long messageId) {
    return false;
  }

  public final void replaceReplyTranslation (long chatId, long messageId, @Nullable TdApi.FormattedText translation) {
    if (Td.equalsTo(msg.replyTo, chatId, messageId) && replyData != null) {
      replyData.replaceMessageTranslation(messageId, translation);
    }
  }

  private void buildReply () {
    if (replyData != null) {
      int maxWidth = allowMessageHorizontalExtend() ? pRealContentMaxWidth : getContentWidth();
      if (alignReplyHorizontally()) {
        maxWidth = tgx101ReplyAsideWidth();
      }
      replyData.layout(maxWidth);
    }
  }

  // Bubble stuff

  private void checkEdges () {
    if (useBubbles()) {
      buildBubble(false);
    }

    if (!useBubbles() || useMediaBubbleReactions() || useStickerBubbleReactions()) {
      notifyBubbleChanged();  // не костыль ?
    }
  }

  protected boolean useCircleBubble () {
    return false;
  }

  private boolean allowMessageHorizontalExtend () {
    return /*msg.forwardInfo != null ||*/ !useBubbles() || allowBubbleHorizontalExtend();
  }

  /** TGx101: the content is on its way to a new height, frame by frame */
  protected boolean tgx101ContentMoving () {
    return false;
  }

  protected boolean allowBubbleHorizontalExtend () {
    return true;
  }

  private int bubbleTimePartWidth;

  protected final int getBubbleTimePartWidth () {
    return useBubbles() && useBubbleTime() ? bubbleTimePartWidth : 0;
  }

  protected final boolean moveBubbleTimePartToLeft () {
    return Lang.rtl();
  }

  protected final boolean needExpandBubble (int bottomLineContentWidth, int bubbleTimePartWidth, int maxLineWidth) {
    switch (bottomLineContentWidth) {
      case BOTTOM_LINE_KEEP_WIDTH:
        return false;
      case BOTTOM_LINE_EXPAND_HEIGHT:
        return true;
      case BOTTOM_LINE_DEFINE_BY_FACTOR:
        throw new UnsupportedOperationException();
    }
    return bottomLineContentWidth > 0 && (bottomLineContentWidth + bubbleTimePartWidth > maxLineWidth);
  }

  protected float getIntermediateBubbleExpandFactor () {
    throw new RuntimeException();
  }

  protected int getAnimatedBottomLineWidth (int bubbleTimePartWidth) {
    throw new RuntimeException();
  }

  /** TGx101 (user 2026-11-30, the reference next to ours, the bubble at 17:15: «Переслано от» first, then the quote it
   *  answered): in a bubble a forwarded message's header stands above its reply, not under it */
  private boolean tgx101ForwardFirst () {
    return useBubbles() && useBubble() && replyData != null && useForward() && !alignReplyHorizontally();
  }

  private void tgx101DrawForwardCard (MessageView view, Canvas c) {
    int top = pContentY - getBubbleForwardOffset() - (tgx101ForwardFirst() ? getBubbleReplyOffset() : 0);
    int left = getForwardAuthorNameLeft();
    int labelBaseline = top + Screen.dp(15f - TGX101_FWD_TOP_CUT);
    // the label in the name's own colour (user 2026-11-21: one colour for both lines, as in the reference)
    int nameColor = fAuthorNameT != null ? fAuthorNameT.getTextColor() : getChatAuthorColor();
    String label = tgx101FwdLabel != null ? tgx101FwdLabel : Lang.getString(R.string.Tgx101ForwardedFrom);
    tgx101FwdLabelWidth();
    c.drawText(label, left, labelBaseline, Paints.colorPaint(tgx101FwdLabelPaint(), nameColor));
    float right = left + tgx101FwdLabelW;
    if (TGX101_FWD_DATE && fTime != null) {
      float timeX = Math.max(left + tgx101FwdLabelW + Screen.dp(12f), getInternalBubbleEndX() - fTimeWidth);
      c.drawText(fTime, timeX, labelBaseline, Paints.colorPaint(mTimeBubble(), getDecentColor()));
    }
    int nameTop = labelBaseline + Screen.dp(TGX101_FWD_LINE) - Screen.dp(13f);
    int avatarSize = Screen.dp(TGX101_FWD_AVATAR);
    int avatarCenterY = nameTop + (fAuthorNameT != null ? fAuthorNameT.getHeight() / 2 : Screen.dp(10f)); // «фото как будто выше названия»
    AvatarReceiver receiver = view.tgx101ForwardAvatarReceiver();
    if (receiver != null) {
      receiver.setBounds(left, avatarCenterY - avatarSize / 2, left + avatarSize, avatarCenterY + avatarSize / 2);
      if (receiver.needPlaceholder()) receiver.drawPlaceholder(c);
      receiver.draw(c);
    }
    int nameLeft = left + avatarSize + Screen.dp(6f);
    if (fAuthorNameT != null) {
      fAuthorNameT.draw(c, nameLeft, nameLeft + fAuthorNameT.getWidth(), 0, nameTop);
      right = Math.max(right, nameLeft + fAuthorNameT.getWidth());
    }
    tgx101ForwardZone.set(left - Screen.dp(8f), top, right + Screen.dp(12f), nameTop + Screen.dp(22f));
  }

  /**
   * TGx101 (user 2026-10-16, the official app's screenshot «чтобы снизу не было много места лишнего»): a forwarded text
   * keeps the time on its last line when it fits there, as in Telegram — it always went to a line of its own. The forward
   * draws its content 11 dp in from the bar
   */
  private int tgx101ForwardBottomLineWidth () {
    // (user 2026-11-27 23:49, ours next to the reference: «дата не напротив строки, а перенеслась, хотя места достаточно»):
    // a forwarded photo / video with a caption keeps the time on the caption's last line too
    // (user 2026-12-20 04:40, ours next to the reference: «пузырь великоват» — a forwarded file with the caption «Вот» put
    // the time on a row of its own, 72 px taller than the reference): a forwarded file with a caption does the same
    if (!(this instanceof TGMessageText || this instanceof TGMessageMedia || tgx101TimeBesideForwardedCaption()) || hasFooter()) return BOTTOM_LINE_EXPAND_HEIGHT;
    int width = getBottomLineContentWidth();
    return width >= 0 ? width + tgx101FwdIndent() : width;
  }

  /** TGx101: a forwarded message of this kind keeps the time on its caption's last line when it fits (see tgx101ForwardBottomLineWidth) */
  protected boolean tgx101TimeBesideForwardedCaption () {
    return false;
  }

  private String tgx101LastTimeLine;

  protected final void buildBubble (boolean force) {
    if (useBubbles()) {
      final boolean needBubble = useBubble();

      final int defaultBubbleWidth = computeBubbleWidth();
      final int defaultBubbleHeight = computeBubbleHeight();
      int bubbleWidth = defaultBubbleWidth;
      int bubbleHeight = defaultBubbleHeight;
      boolean needAnimateTimeExpand = true;
      timeAddedHeight = 0;

      if (!headerDisabled() && !(drawBubbleTimeOverContent() && !useForward()) && useBubbleTime()) {
        final int bubbleTimePartWidthWithoutPadding = computeBubbleTimePartWidth(false);
        final int bubbleTimePartWidth = computeBubbleTimePartWidth(true);
        final int bottomLineContentWidth = useForward() ? tgx101ForwardBottomLineWidth() : hasFooter() ? footerText.getLastLineWidth() + Screen.dp(10f) : getBottomLineContentWidth();
        final boolean allowHorizontalExtend = allowBubbleHorizontalExtend();

        final int expandedBubbleWidth = allowHorizontalExtend ? Math.max(bubbleWidth, bubbleTimePartWidthWithoutPadding) : bubbleWidth;
        final int expandedBubbleHeight = bubbleHeight + getBubbleTimePartHeight() - tgx101TimeRowOverlap();

        switch (bottomLineContentWidth) {
          case BOTTOM_LINE_KEEP_WIDTH:
            break;
          case BOTTOM_LINE_DEFINE_BY_FACTOR: {
            int extendedWidth = getAnimatedBottomLineWidth(bubbleTimePartWidth);
            if (extendedWidth != -1 && useForward()) extendedWidth += tgx101FwdIndent(); // the forward draws its content in from the bar
            // (user 2026-11-04 14:33 «А опять смещена»): a voice keeps its own width — the time that doesn't fit after the last
            // line of the transcription took the bubble wider, the «A» stayed at the own width. It takes its own line instead
            if (!allowHorizontalExtend && extendedWidth != -1 && extendedWidth + bubbleTimePartWidth > bubbleWidth) {
              // (user 2026-12-25 «едет и перестраивается»): while the text opens, the row for the time grows with it — it was
              // added whole in one frame near the end, the chat jumped up a line
              int rowHeight = tgx101ContentMoving() ? MathUtils.fromTo(bubbleHeight, expandedBubbleHeight, getIntermediateBubbleExpandFactor()) : expandedBubbleHeight;
              timeAddedHeight = rowHeight - bubbleHeight;
              bubbleHeight = rowHeight;
              needAnimateTimeExpand = false;
              break;
            }
            final int fitBubbleWidth = Math.max(bubbleWidth, extendedWidth != -1 ? extendedWidth + bubbleTimePartWidth : bubbleWidth);

            float factor = getIntermediateBubbleExpandFactor();
            if (factor > 0f) {
              bubbleWidth = MathUtils.fromTo(fitBubbleWidth, expandedBubbleWidth, factor);
              int newBubbleHeight = MathUtils.fromTo(bubbleHeight, expandedBubbleHeight, factor);
              timeAddedHeight = newBubbleHeight - bubbleHeight;
              bubbleHeight = newBubbleHeight;
            } else {
              bubbleWidth = fitBubbleWidth;
            }
            needAnimateTimeExpand = false;
            break;
          }
          default: {
            final int maxLineWidth = allowHorizontalExtend ? pRealContentMaxWidth : Math.min(pRealContentMaxWidth, bubbleWidth);
            if (needExpandBubble(bottomLineContentWidth, bubbleTimePartWidth, maxLineWidth)) {
              bubbleWidth = expandedBubbleWidth;
              timeAddedHeight = expandedBubbleHeight - bubbleHeight;
              bubbleHeight = expandedBubbleHeight;
            } else {
              final int extendedWidth = bottomLineContentWidth + bubbleTimePartWidth;
              //noinspection UnnecessaryLocalVariable
              final int fitBubbleWidth = Math.max(bubbleWidth, extendedWidth);
              bubbleWidth = fitBubbleWidth;
            }
            break;
          }
        }

        // TGx101 (user 2026-11-07 14:02, screenshots of the official app: «пузыри тоньше, короткие на одну строку, иначе часы»):
        // why the time takes a line of its own — the numbers of each text message's decision
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && android.os.Build.VERSION.SDK_INT >= 21 && (this instanceof TGMessageText || this instanceof TGMessageFile) && android.os.SystemClock.uptimeMillis() - tgx101MadeAt < 3000) {
          String tgx101Line = "time line: " + msg.chatId + "/" + msg.id + " last line " + bottomLineContentWidth + " + time " + bubbleTimePartWidth
            + " vs max " + (allowHorizontalExtend ? pRealContentMaxWidth : Math.min(pRealContentMaxWidth, bubbleWidth)) + " (bubble " + defaultBubbleWidth + "), own line " + (timeAddedHeight > 0)
            + ", reactions vis " + messageReactions.getVisibility() + " expand " + messageReactions.getTimeHeightExpand() + " big " + useReactionBubbles()
            + ", forward " + useForward() + ", footer " + hasFooter()
            + " | content " + getContentHeight() + ", bubble h " + defaultBubbleHeight + ", reactions h " + messageReactions.getAnimatedHeight()
            + ", time h " + getBubbleTimePartHeight() + ", pads " + getBubblePaddingTop() + "/" + getBubblePaddingBottom() + ", gap " + getBubbleViewPaddingTop() + "+" + getBubbleViewPaddingBottom()
            + ", compact " + tgx101CompactText();
          // (journal 2026-11-22: 43 659 such lines — a bubble with reactions rebuilds every frame) only what changed
          if (!tgx101Line.equals(tgx101LastTimeLine)) {
            tgx101LastTimeLine = tgx101Line;
            org.thunderdog.challegram.Tgx101Diag.mark(tgx101Line);
          }
        }
        if (messageReactions.getVisibility() > 0f && useReactionBubbles()) {
          final int reactionsWidth = (int) messageReactions.getAnimatedWidth() + xReactionBubblePadding * 2 - getBubblePaddingLeft() - getBubblePaddingRight();
          final int reactionsFitBubbleWidth = Math.max(Math.max(defaultBubbleWidth, reactionsWidth), bubbleTimePartWidthWithoutPadding);

          final int reactionsFinalCorrectedWidth;
          final int reactionsFinalCorrectedHeight;

          reactionsFinalCorrectedWidth = MathUtils.fromTo(reactionsFitBubbleWidth,
            Math.max(expandedBubbleWidth, reactionsWidth),
            messageReactions.getTimeHeightExpand());
          reactionsFinalCorrectedHeight = MathUtils.fromTo(defaultBubbleHeight, expandedBubbleHeight, messageReactions.getTimeHeightExpand());
          timeAddedHeight = (int) MathUtils.fromTo(timeAddedHeight, getBubbleTimePartHeight() * messageReactions.getTimeHeightExpand(), messageReactions.getVisibility());
          needAnimateTimeExpand = false;

          bubbleWidth = MathUtils.fromTo(bubbleWidth, reactionsFinalCorrectedWidth, messageReactions.getVisibility());
          bubbleHeight = MathUtils.fromTo(bubbleHeight, reactionsFinalCorrectedHeight, messageReactions.getVisibility());
        }

        // (group 2026-11-04 14:23 «Кружки в каналах...», user 14:45 «по прежнему белая подложка»): the reactions under a round
        // video took the bubble's width to theirs — the circle under the video grew with it, a white shape around it
        if (useCircleBubble()) {
          bubbleWidth = defaultBubbleWidth;
        }

        if (tgx101WidthTarget != bubbleWidth) {
          boolean glide = tgx101WidthTarget > 0 && !useCircleBubble() && !tgx101WidthMovesItself() && android.os.SystemClock.uptimeMillis() < tgx101WidthGlideUntil && needAnimateChanges();
          tgx101WidthTarget = bubbleWidth;
          if (glide) {
            tgx101WidthValue.animateTo(bubbleWidth);
          } else {
            tgx101WidthValue.forceFactor(bubbleWidth);
          }
        }
        if (tgx101WidthValue.isAnimating()) {
          bubbleWidth = Math.round(tgx101WidthValue.getFactor());
        }

        this.bubbleTimePartWidth = bubbleTimePartWidth;
      } else {
        this.bubbleTimePartWidth = 0;
      }

      if (timeExpandValue.getToFactor() != timeAddedHeight) {
        if (needAnimateChanges() && needAnimateTimeExpand && tgx101AnimateTimeExpand()) {
          timeExpandValue.animateTo(timeAddedHeight);
        } else {
          timeExpandValue.forceFactor(timeAddedHeight);
        }
      }

      bubbleHeight = (int) (bubbleHeight - timeAddedHeight + timeExpandValue.getFactor());

      final int bubblePaddingLeft = getBubblePaddingLeft();
      final int bubblePaddingTop = getBubblePaddingTop();
      final int bubblePaddingRight = getBubblePaddingRight();
      final int bubblePaddingBottom = getBubblePaddingBottom();

      bubbleWidth += bubblePaddingLeft + bubblePaddingRight;
      bubbleHeight += bubblePaddingTop + bubblePaddingBottom;

      int leftContentEdge = centerBubble() ? width / 2 - bubbleWidth / 2 : computeBubbleLeft();
      int rightContentEdge = leftContentEdge + bubbleWidth;

      int topContentEdge = computeBubbleTop();
      int bottomContentEdge = topContentEdge + bubbleHeight;

      int bubbleDefaultRadius = Screen.dp(Theme.getBubbleDefaultRadius());
      int bubbleMergeRadius = Screen.dp(Theme.getBubbleMergeRadius());

      if (this.leftContentEdge == leftContentEdge && this.topContentEdge == topContentEdge && this.rightContentEdge == rightContentEdge && this.bottomContentEdge == bottomContentEdge && this.lastMergeRadius == bubbleMergeRadius && this.lastDefaultRadius == bubbleDefaultRadius && !force) {
        return;
      }

      this.leftContentEdge = leftContentEdge;
      this.topContentEdge = topContentEdge;
      this.rightContentEdge = rightContentEdge;
      this.bottomContentEdge = bottomContentEdge;

      this.lastMergeRadius = bubbleMergeRadius;
      this.lastDefaultRadius = bubbleDefaultRadius;

      if (needBubble) {
        bubblePath.reset();
        bubbleClipPath.reset();
      }

      if (alignBubbleRight()) {
        int translateBy = width - rightContentEdge - leftContentEdge;
        leftContentEdge += translateBy;
        rightContentEdge += translateBy;
      }
      // (group 2026-11-04 14:23, a screenshot «Кружки в каналах...»): a round video keeps its own circle — stretched to the
      // screen's width the post's card showed as a wide white shape behind the circle
      boolean tgx101Journal = tgx101Journal() && !isOutgoing() && !useCircleBubble();
      if (tgx101Journal) {
        // «Journal» (user 2026-10-08 23:xx «как в классике, фото на всю ширину с лёгкими скруглениями, по центру»): the post
        // spans the screen with equal small gaps, lightly rounded
        // 23:35 «у нас блок в блоке, нижнего быть не должно»: no card inside the screen — the post is the whole row
        leftContentEdge = 0;
        rightContentEdge = width;
      }

      if (needBubble) {
        final boolean circleBubble = useCircleBubble();
        int dr, mr;
        if (circleBubble) {
          dr = mr = bubbleWidth / 2;
          topContentEdge = bottomContentEdge - bubbleWidth;
        } else if (tgx101Journal) {
          dr = mr = 0;
        } else {
          dr = bubbleDefaultRadius;
          mr = bubbleMergeRadius;
        }
        // (user 2026-12-31 «верхний пузырь тоже закручивать», the official app's): a group's first bubble has its round top
        // corner, as the last one has its bottom
        final boolean mergeTop = !headerDisabled() && (flags & FLAG_HEADER_ENABLED) == 0; /* && !drawBubbleTimeOverContent()*/ // !hasHeader() && !headerDisabled();
        final boolean mergeBottom = (flags & MESSAGE_FLAG_IS_BOTTOM) == 0 || (msg.content.getConstructor() == TdApi.MessageGame.CONSTRUCTOR);

        synchronized (bubblePath) {
          final boolean alignContentRight = alignBubbleRight();

          if (circleBubble) {
            bottomRightRadius = bottomLeftRadius = topLeftRadius = topRightRadius = dr;
            float centerX = (leftContentEdge + rightContentEdge) * .5f;
            float centerY = bottomContentEdge - dr;
            bubblePath.addCircle(centerX, centerY, dr, Path.Direction.CW);
            bubbleClipPath.addCircle(centerX, centerY, dr, Path.Direction.CW);
            bubblePathRect.set(leftContentEdge, bottomContentEdge - bubbleWidth, rightContentEdge, bottomContentEdge);
            bubbleClipPathRect.set(bubblePathRect);
          } else {
            bubblePathRect.set(leftContentEdge, topContentEdge, rightContentEdge, bottomContentEdge);
            DrawAlgorithms.buildPath(bubblePath, bubblePathRect, topLeftRadius = (mergeTop && !alignContentRight ? mr : dr), topRightRadius = (mergeTop && alignContentRight ? mr : dr), bottomRightRadius = (mergeBottom && alignContentRight ? mr : dr), bottomLeftRadius = (mergeBottom && !alignContentRight ? mr : dr));
            bubbleClipPathRect.set(leftContentEdge + bubblePaddingLeft, topContentEdge + bubblePaddingTop - getBubbleSpecialPaddingTop(), rightContentEdge - bubblePaddingRight, bottomContentEdge - bubblePaddingBottom);
            // (user 2026-12-22 «нижний левый угол, где идёт закругление… баг уже долгое время»): cut at 2/3 of the bubble's
            // radius, a photo reached 0.34 dp from the bubble's edge in the middle of a round corner while the frame painted
            // over it starts at 0.41 dp — a light thread along the frame. The cut now goes along the frame's inner side
            tgx101ClipRadii[0] = tgx101ClipRadius(mergeTop && !alignContentRight ? mr : dr, bubbleClipPathRect.left - bubblePathRect.left, bubbleClipPathRect.top - bubblePathRect.top);
            tgx101ClipRadii[1] = tgx101ClipRadius(mergeTop && alignContentRight ? mr : dr, bubblePathRect.right - bubbleClipPathRect.right, bubbleClipPathRect.top - bubblePathRect.top);
            tgx101ClipRadii[2] = tgx101ClipRadius(mergeBottom && alignContentRight ? mr : dr, bubblePathRect.right - bubbleClipPathRect.right, bubblePathRect.bottom - bubbleClipPathRect.bottom);
            tgx101ClipRadii[3] = tgx101ClipRadius(mergeBottom && !alignContentRight ? mr : dr, bubbleClipPathRect.left - bubblePathRect.left, bubblePathRect.bottom - bubbleClipPathRect.bottom);
            DrawAlgorithms.buildPath(bubbleClipPath, bubbleClipPathRect, tgx101ClipRadii[0], tgx101ClipRadii[1], tgx101ClipRadii[2], tgx101ClipRadii[3]);
          }
        }
      }

      updateContentPositions(false);
      notifyBubbleChanged();
      // invalidateOutline(true);
    }
  }

  public boolean getForceTimeExpandHeightByReactions () {
    return false;
  }

  private void notifyBubbleChanged () {
    int oldHeight = height;
    height = computeHeight();
    onBubbleHasChanged();
    if (height != oldHeight) {
      // FIXME?
      if (hasAnyTargetToInvalidate() && !keepsTopOnHeightChange()) {
        if (!tgx101QuietHeight) manager.onMessageHeightChanged(getChatId(), getId(), oldHeight, height);
      }
      requestLayout();
    }
  }

  protected void onBubbleHasChanged () {
    // override
  }

  public @Nullable Path getBubblePath () {
    return disableBubble() ? null : bubblePath;
  }

  /** the corners of {@link #bubbleClipPath}: top left, top right, bottom right, bottom left */
  protected final float[] tgx101ClipRadii = new float[4];

  /** the corner of the media as seen: the frame painted over it covers a little more than the clip cuts off */
  public final float tgx101SeenRadius (int corner) {
    float bubble = corner == 0 ? topLeftRadius : corner == 1 ? topRightRadius : corner == 2 ? bottomRightRadius : bottomLeftRadius;
    return needBubbleCornerFix() ? Math.max(tgx101ClipRadii[corner], bubble - Screen.dp(2f) / 2f) : tgx101ClipRadii[corner];
  }

  private static float tgx101ClipRadius (int bubbleRadius, float padX, float padY) {
    return Math.max((int) (bubbleRadius / 1.5), bubbleRadius - Math.max(padX, padY));
  }

  public Path getBubbleClipPath () {
    return bubbleClipPath;
  }

  /** TGx101: how far the time's own line may rise into the content's empty bottom (a voice: the room under «00:07») */
  protected int tgx101TimeRowOverlap () {
    return 0;
  }

  protected static int getBubbleTimePartHeight () {
    return Screen.dp(16f);
  }

  protected int getAbsolutelyRealRightContentEdge (View view, int timePartWidth) {
    return getActualRightContentEdge() - timePartWidth;
  }

  protected int getBubbleTimePartOffsetY () {
    return Screen.dp(8f);
  }

  protected int getTimePartTextColor () {
    if (!useBubbles()) {
      return getDecentColor();
    }
    boolean isTransparent = !useBubble() || useCircleBubble();
    boolean isWhite = isTransparent || (drawBubbleTimeOverContent() && !useForward());
    if (!isWhite) { // Inside bubble
      return getDecentColor();
    } else if (isTransparent) {
      return getBubbleTimeTextColor();
    } else {
      return Theme.getColor(ColorId.bubble_mediaOverlayText);
    }
  }

  protected int getTimePartIconColorId () {
    if (!useBubbles()) {
      return getDecentIconColorId();
    }

    boolean isTransparent = !useBubble() || useCircleBubble();
    boolean isWhite = isTransparent || (drawBubbleTimeOverContent() && !useForward());

    if (!isWhite) { // Inside bubble
      return getDecentIconColorId();
    } else if (isTransparent) { // Partially on the content
      return ColorId.bubble_mediaTime;
    } else {
      return ColorId.bubble_mediaOverlayText;
    }
  }

  private static final float COUNTER_ICON_MARGIN = 3f;
  private static final float COUNTER_ADD_MARGIN = 3f;

  // TGx101 (user 2026-10-24 «текст появляется вообще без анимации — выезд снизу»): a message just sent rises a little
  // from under the field and fades in, on the field's curve
  private long tgx101AppearAt;
  public static final long TGX101_APPEAR_DURATION = 250;

  public final void tgx101StartAppear () {
    tgx101AppearAt = android.os.SystemClock.uptimeMillis();
  }

  /** 0 — just sent, 1 — in place (and from then on) */
  public final float tgx101AppearProgress () {
    if (tgx101AppearAt == 0) return 1f;
    float p = (android.os.SystemClock.uptimeMillis() - tgx101AppearAt) / (float) TGX101_APPEAR_DURATION;
    if (p >= 1f) {
      tgx101AppearAt = 0;
      return 1f;
    }
    return Math.max(0f, p);
  }

  /** TGx101: how visible the time is — a photo's time fades with its ⋮ while the photo flies to / from the viewer */
  protected float tgx101TimeAlpha () {
    return 1f;
  }

  private void tgx101DrawTime (Canvas c, MessageView view) {
    float alpha = tgx101TimeAlpha();
    if (alpha <= 0f) return;
    if (alpha >= 1f) {
      drawBubbleTimePart(c, view);
      return;
    }
    //noinspection deprecation — the flags form: the one without them is Android 5+ only
    int save = c.saveLayerAlpha(getActualLeftContentEdge(), topContentEdge, getActualRightContentEdge(), bottomContentEdge, (int) (255 * alpha), Canvas.ALL_SAVE_FLAG);
    drawBubbleTimePart(c, view);
    c.restoreToCount(save);
  }

  private long tgx101TickFrom; // -1: drawn as sending; > 0: when its clock turned to the tick

  protected void drawBubbleTimePart (Canvas c, MessageView view) {
    boolean isTransparent = !useBubble() || useCircleBubble();
    boolean isWhite = isTransparent || (drawBubbleTimeOverContent() && !useForward());
    final int reactionsDrawMode = getReactionsDrawMode();

    final int iconColorId, backgroundColor, textColor;
    final Paint iconPaint, ticksPaint, ticksReadPaint;

    if (!isWhite) { // Inside bubble
      textColor = getDecentColor();
      iconColorId = getDecentIconColorId();
      backgroundColor = 0;
      iconPaint = getDecentIconPaint();
      ticksPaint = Paints.getBubbleTicksPaint();
      ticksReadPaint = Paints.getBubbleTicksReadPaint();
    } else if (isTransparent) { // Partially on the content
      textColor = getBubbleTimeTextColor();
      iconColorId = ColorId.bubble_mediaTimeText;
      backgroundColor = getBubbleTimeColor();
      iconPaint = ticksPaint = ticksReadPaint = Paints.getBubbleTimePaint(textColor);
    } else { // Media
      iconColorId = ColorId.bubble_mediaOverlayText;
      textColor = Theme.getColor(ColorId.bubble_mediaOverlayText);
      backgroundColor = Theme.getColor(ColorId.bubble_mediaOverlay);
      iconPaint = ticksPaint = ticksReadPaint = Paints.getBubbleOverlayTimePaint(textColor);
    }

    int innerWidth = computeBubbleTimePartWidth(false);
    int startX;

    final boolean isSending = isSending();
    final boolean isFailed = isFailed();

    boolean reverseOrder;

    if ((reverseOrder = Config.MOVE_BUBBLE_TIME_RTL_TO_LEFT && moveBubbleTimePartToLeft())) {
      startX = getActualLeftContentEdge() + Screen.dp(10f);
    } else {
      startX = getAbsolutelyRealRightContentEdge(view, innerWidth + Screen.dp(11f));
    }
    int startY = bottomContentEdge - getBubbleTimePartHeight() - getBubbleTimePartOffsetY();
    if (commentButton.isVisible() && commentButton.isInline()) {
      startY -= commentButton.getAnimatedHeight(0, commentButton.getVisibility());
    } else if (!isWhite && useBubble() && useReactionBubbles() && !useMediaBubbleReactions() && !useStickerBubbleReactions()) {
      // TGx101 (user 2026-11-28 15:31, ours next to the reference «почему у нас не влазят цифры рядом, а у эталона влазит?»;
      // journal 2026-11-29 08:18: the row said «time on the row», yet it stood lower): the reactions' last row ends 10 dp
      // over the bubble's edge and the time 8 dp — its middle sat ~9 dp under the row's, as a line of its own. On the
      // row it stands on the row's middle, as in the reference
      float inline = messageReactions.getVisibility() * (1f - messageReactions.getTimeHeightExpand());
      if (inline > 0f) {
        float rowMiddle = xReactionBubblePaddingBottom + TGReactions.getReactionBubbleHeight() / 2f;
        float timeMiddle = getBubbleTimePartOffsetY() + getBubbleTimePartHeight() / 2f;
        startY -= Math.round(inline * Math.max(0f, rowMiddle - timeMiddle));
      }
    }

    if (backgroundColor != 0) {
      startY -= Screen.dp(4f);
      RectF rectF = Paints.getRectF();
      int padding = Screen.dp(6f);
      rectF.set(startX - padding, startY, startX + innerWidth + padding, startY + Screen.dp(21f));
      c.drawRoundRect(rectF, Screen.dp(12f), Screen.dp(12f), Paints.fillingPaint(backgroundColor));
      startY -= Screen.dp(1f);
    }

    int counterY = startY + Screen.dp(11.5f);

    if (reactionsDrawMode == REACTIONS_DRAW_MODE_FLAT) {
      drawReactionsWithoutBubbles(c, startX, counterY);
      startX += reactionsCounterDrawable.getMinimumWidth() + Screen.dp(COUNTER_ADD_MARGIN) * messageReactions.getVisibility();
      reactionsCounter.draw(c, startX, counterY, Gravity.LEFT, 1f, view, iconColorId);
      startX += reactionsCounter.getScaledWidth(Screen.dp(5));
    }

    if (getViewCountMode() == VIEW_COUNT_MAIN) {
      if (isSending) {
        final float viewsWidth = viewCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
        final int clockWidth = Icons.getClockIconWidth() + Screen.dp(3f);
        if ((useBubble() && !drawBubbleTimeOverContent()) && viewsWidth > clockWidth) {
          startX += viewsWidth - clockWidth;
        }
        Icons.drawBitmap(
          c,
          R.drawable.deproko_baseline_clock_24,
          startX - Screen.dp(Icons.CLOCK_SHIFT_X),
          startY + Screen.dp(5f) - Screen.dp(Icons.CLOCK_SHIFT_Y),
          iconPaint
        );
        startX += clockWidth;
      } else {
        viewCounter.draw(c, startX, counterY, Gravity.LEFT, 1f, view, iconColorId);
        startX += viewCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
      }
      shareCounter.draw(c, startX, counterY, Gravity.LEFT, 1f, view, iconColorId);
      startX += shareCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
    }
    if (replyCounter.getVisibility() > 0f) {
      replyCounter.draw(c, startX, counterY, Gravity.LEFT, 1f, view, iconColorId);
      startX += replyCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
    }
    isPinned.draw(c, startX, counterY, Gravity.LEFT, 1f, view, iconColorId);
    startX += isPinned.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN));

    if (shouldShowMessageRestrictedWarning()) {
      if (isRestrictedByTelegram()) {
        isRestricted.draw(c, startX, counterY, Gravity.LEFT, 1f, view, ColorId.NONE, isRestrictedCounterLastDrawRect);
        startX += isRestricted.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN));
      } else {
        isUnsupported.draw(c, startX, counterY, Gravity.LEFT, 1f, view, iconColorId, isRestrictedCounterLastDrawRect);
        startX += isUnsupported.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN));
      }
    }

    if (shouldShowEdited()) {
      if (isBeingEdited()) {
        Icons.drawBitmap(
          c,
          R.drawable.deproko_baseline_clock_24,
          startX - Screen.dp(6f),
          startY + Screen.dp(4.5f) - Screen.dp(5f),
          iconPaint
        );
        startX += Icons.getEditedIconWidth() + Screen.dp(3f);
      } else {
        isEdited.draw(c, startX, counterY, Gravity.LEFT, 1f, view, iconColorId, isEditedCounterLastDrawRect);
        startX += isEdited.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN));
      }
    }

    if (translationStyleMode() == Settings.TRANSLATE_MODE_INLINE) {
      isTranslatedCounter.draw(c, startX, counterY, Gravity.LEFT, 1f, isTranslatedCounterLastDrawRect);
      startX += isTranslatedCounter.getScaledWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN));
    }

    if (time != null) {
      c.drawText(time, startX, startY + Screen.dp(15.5f), Paints.colorPaint(mTimeBubble(), textColor));
      startX += pTimeWidth;
    }

    if (isOutgoingBubble() || (isSending && getViewCountMode() != VIEW_COUNT_MAIN)) {
      int top;

      startX += Screen.dp(3.5f);

      if (isSending) {
        top = startY + Screen.dp(5f);
        startX += Screen.dp(1f);
      } else {
        top = startY + Screen.dp(4.5f);
      }

      if (isFailed) {
        tgx101DrawFailure(c, startX - Screen.dp(Icons.TICKS_SHIFT_X) + Screen.dp(12f), top - Screen.dp(Icons.TICKS_SHIFT_Y) + Screen.dp(12f));
      } else if (isSending) {
        tgx101TickFrom = -1;
        Icons.drawBitmap(
          c,
          R.drawable.deproko_baseline_clock_24,
          startX - Screen.dp(Icons.CLOCK_SHIFT_X),
          top - Screen.dp(Icons.CLOCK_SHIFT_Y),
          iconPaint
        );
      } else {
        // TGx101 (user 2026-12-11 «посмотри, как голосовое отправляется… время отправки… плавнее, подведи к эталону»): the
        // clock went and the tick came in one frame — now the clock fades and shrinks as the tick grows in
        long now = android.os.SystemClock.uptimeMillis();
        if (tgx101TickFrom == -1) tgx101TickFrom = now;
        float k = tgx101TickFrom > 0 ? Math.min(1f, (now - tgx101TickFrom) / 260f) : 1f;
        if (k >= 1f) tgx101TickFrom = 0;
        float e = 1f - (1f - k) * (1f - k);
        boolean unread = isUnread() && !noUnread();
        Paint tickPaint = unread ? ticksPaint : ticksReadPaint;
        if (k < 1f) {
          int clockAlpha = iconPaint.getAlpha();
          float cxClock = startX + Screen.dp(6f), cyClock = top + Screen.dp(6f);
          c.save();
          c.scale(1f - .5f * e, 1f - .5f * e, cxClock, cyClock);
          iconPaint.setAlpha((int) (clockAlpha * (1f - e)));
          Icons.drawBitmap(c, R.drawable.deproko_baseline_clock_24, startX - Screen.dp(Icons.CLOCK_SHIFT_X), top - Screen.dp(Icons.CLOCK_SHIFT_Y), iconPaint);
          iconPaint.setAlpha(clockAlpha);
          c.restore();
          int tickAlpha = tickPaint.getAlpha();
          c.save();
          c.scale(.6f + .4f * e, .6f + .4f * e, cxClock, cyClock);
          tickPaint.setAlpha((int) (tickAlpha * e));
          Icons.drawBitmap(c, unread ? R.drawable.deproko_baseline_check_single_24 : R.drawable.deproko_baseline_check_double_24, startX - Screen.dp(Icons.TICKS_SHIFT_X), top - Screen.dp(Icons.TICKS_SHIFT_Y), tickPaint);
          tickPaint.setAlpha(tickAlpha);
          c.restore();
          view.invalidate();
        } else {
          Icons.drawBitmap(
            c,
            unread ?
              R.drawable.deproko_baseline_check_single_24 :
              R.drawable.deproko_baseline_check_double_24,
            startX - Screen.dp(Icons.TICKS_SHIFT_X),
            top - Screen.dp(Icons.TICKS_SHIFT_Y),
            tickPaint
          );
        }
      }
      startX += Icons.getSingleTickWidth();
    }
  }

  protected final int computeBubbleTimePartWidth (boolean includePadding) {
    return computeBubbleTimePartWidth(includePadding, false);
  }

  protected final int computeBubbleTimePartWidth (boolean includePadding, boolean isTarget) {
    final int reactionsDrawMode = getReactionsDrawMode();
    int width = 0;
    /*if (shouldShowTicks()) {
      width += Screen.dp(3f) + Icons.getSingleTick().getWidth() + Screen.dp(3f);
    }
    if (shouldShowEdited()) {
      width += Screen.dp(5f) + Icons.getEditedIcon().getWidth();
    }*/
    width += pTimeWidth;
    if (width == 0 && !StringUtils.isEmpty(time)) { // TODO do it in a proper place
      width = (int) U.measureText(time, mTimeBubble());
    }
    if (shouldShowEdited()) {
      if (isBeingEdited()) {
        width += Icons.getEditedIconWidth() + Screen.dp(2f);
      } else {
        width += isEdited.getScaledOrTargetWidth(Screen.dp(COUNTER_ICON_MARGIN), isTarget);
      }
    }
    if (translationStyleMode() == Settings.TRANSLATE_MODE_INLINE) {
      width += isTranslatedCounter.getScaledOrTargetWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN), isTarget);
    }
    boolean isSending = isSending();
    if (getViewCountMode() == VIEW_COUNT_MAIN) {
      final float viewsWidth = viewCounter.getScaledOrTargetWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN), isTarget);
      final int clockWidth = Icons.getClockIconWidth() + Screen.dp(3f);
      if (isSending && (drawBubbleTimeOverContent() || !useBubble())) {
        width += clockWidth;
      } else {
        width += viewsWidth;
      }
      width += shareCounter.getScaledOrTargetWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN), isTarget);
    }
    if (replyCounter.getVisibility() > 0f) {
      width += replyCounter.getScaledOrTargetWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN), isTarget);
    }
    width += isPinned.getScaledOrTargetWidth(Screen.dp(COUNTER_ICON_MARGIN), isTarget);
    if (shouldShowMessageRestrictedWarning()) {
      if (isRestrictedByTelegram()) {
        width += isRestricted.getScaledOrTargetWidth(Screen.dp(COUNTER_ICON_MARGIN), isTarget);
      } else {
        width += isUnsupported.getScaledOrTargetWidth(Screen.dp(COUNTER_ICON_MARGIN), isTarget);
      }
    }
    if (reactionsDrawMode == REACTIONS_DRAW_MODE_FLAT) {
      width += reactionsCounterDrawable.getMinimumWidth() + messageReactions.getVisibility() * Screen.dp(3);
      width += reactionsCounter.getScaledOrTargetWidth(Screen.dp(COUNTER_ICON_MARGIN + COUNTER_ADD_MARGIN), isTarget);
    }
    if (!isFailed() && (isOutgoingBubble() || (isSending && getViewCountMode() != VIEW_COUNT_MAIN))) {
      width += /*Screen.dp(3.5f) +*/ Icons.getSingleTickWidth() /*- Screen.dp(3.5f)*/; // singleTick bitmap contains padding
    }
    if (includePadding) {
      width += Screen.dp(8f);
    }
    return width;
  }

  protected boolean drawBubbleTimeOverContent () {
    return false;
  }
  protected final boolean needTopContentRounding () {
    return useBubbleName() || useForward() || replyData != null;
  }
  protected final boolean needBottomContentRounding () {
    if (useForward() || hasFooter()) {
      return true;
    }
    if (drawBubbleTimeOverContent()) {
      return !commentButton.isVisible() || !commentButton.isInline();
    }
    return false;
  }

  protected static final int BOTTOM_LINE_EXPAND_HEIGHT = -1;
  protected static final int BOTTOM_LINE_KEEP_WIDTH = -2;
  protected static final int BOTTOM_LINE_DEFINE_BY_FACTOR = -3;

  protected int getBottomLineContentWidth () {
    return BOTTOM_LINE_EXPAND_HEIGHT;
  }

  /** TGx101: whether the time line's own 200 ms move runs when it comes or goes (a message with its own move says no) */
  protected boolean tgx101AnimateTimeExpand () {
    return true;
  }

  public float getBubbleTopRightRadius () {
    return topRightRadius;
  }

  public float getBubbleTopLeftRadius () {
    return topLeftRadius;
  }

  public float getBubbleBottomLeftRadius () {
    return bottomLeftRadius;
  }

  public float getBubbleBottomRightRadius () {
    return bottomRightRadius;
  }

  // Image receivers

  public final void layoutAvatar (MessageView view, AvatarReceiver receiver) {
    if (tgx101Journal() && !isOutgoing()) {
      // user 2026-10-08 23:5x «вместо названия — иконка канала слева, как в официальном; иконка маленькая»
      // 2026-10-09 «иконку чуть увеличь, чтобы выступала за линию, но не касалась реакций и текста поста»: it rises above
      // the stripe into its own post's empty bottom margin (the next post below is drawn over anything lower)
      int size = tgx101JournalIconSize(), stripe = Screen.dp(TGX101_JOURNAL_STRIPE);
      int top = bottomContentEdge + tgx101JournalButtonsHeight() + (stripe - size) / 2, left = Screen.dp(12f);
      if (Lang.rtl()) left = view.getMeasuredWidth() - left - size;
      receiver.setBounds(left, top, left + size, top + size);
      return;
    }
    int left, top, size;
    if (useBubbles()) {
      left = xBubbleAvatarLeft;
      top = computeBubbleTop();
      size = xBubbleAvatarRadius * 2;
    } else {
      top = getHeaderPadding();
      left = xAvatarLeft;
      size = xAvatarRadius * 2;
    }
    if (Lang.rtl() && useBubbles()) {
      left = view.getMeasuredWidth() - left - size;
    }
    receiver.setBounds(left, top, left + size, top + size);
  }

  public final void requestReply (DoubleImageReceiver receiver, ComplexReceiver textMediaReceiver) {
    if (replyData != null) {
      replyData.requestPreview(receiver, textMediaReceiver);
    } else {
      receiver.clear();
    }
  }

  public final void requestAvatar (AvatarReceiver receiver) {
    requestAvatar(receiver, false);
  }

  public final void requestAvatar (AvatarReceiver receiver, boolean force) {
    if (hasAvatar || force) {
      if (isSponsoredMessage()) {
        if (sponsoredMessage.sponsor.photo != null) {
          receiver.requestSpecific(tdlib, TD.toChatPhotoInfo(sponsoredMessage.sponsor.photo), AvatarReceiver.Options.NONE);
        } else if (needAvatar()) {
          receiver.requestPlaceholder(tdlib, sender.getPlaceholderMetadata(), AvatarReceiver.Options.NONE);
        } else {
          receiver.clear();
        }
      } else if (forceForwardOrImportInfo()) {
        forwardInfo.requestAvatar(receiver);
      } else if (sender.isDemo()) {
        receiver.requestPlaceholder(tdlib, sender.getPlaceholderMetadata(), AvatarReceiver.Options.NONE);
      } else {
        receiver.requestMessageSender(tdlib, sender.toSender(), AvatarReceiver.Options.NONE);
      }
    } else {
      receiver.clear();
    }
  }

  ComplexReceiver currentComplexReceiver;

  public final void requestReactions (ComplexReceiver complexReceiver) {
    currentComplexReceiver = complexReceiver;
    messageReactions.requestReactionFiles(complexReceiver);
    computeQuickButtons();
  }

  public final void requestCommentsResources (ComplexReceiver complexReceiver, boolean isUpdate) {
    if (commentButton != null) {
      commentButton.requestResources(complexReceiver, isUpdate);
    }
  }

  public void requestGiveawayAvatars (ComplexReceiver complexReceiver, boolean isUpdate) {

  }

  public final void requestReactionsResources (ComplexReceiver complexReceiver, boolean isUpdate) {
    if (messageReactions != null) {
      messageReactions.requestAvatarFiles(complexReceiver, isUpdate);
    }
  }


  public final void requestAllTextMedia (MessageView view) {
    requestTextMedia(view.getTextMediaReceiver());
    requestAuthorTextMedia(view.getEmojiStatusReceiver());

    if (footerText != null) {
      footerText.requestMedia(view.getFooterTextMediaReceiver(true));
    } else {
      ComplexReceiver receiver = view.getFooterTextMediaReceiver(false);
      if (receiver != null) {
        receiver.clear();
      }
    }
  }

  public final void requestAuthorTextMedia (ComplexReceiver textMediaReceiver) {
    if (hAuthorEmojiStatus != null) {
      hAuthorEmojiStatus.requestMedia(textMediaReceiver);
    } else {
      textMediaReceiver.clear();
    }
  }

  public void requestTextMedia (ComplexReceiver textMediaReceiver) {
    // override in children
    textMediaReceiver.clear();
  }

  public int getImageContentRadius (boolean isPreview) {
    return 0;
  }

  public void requestImage (ImageReceiver receiver) {
    receiver.requestFile(null);
  }

  public void requestGif (GifReceiver receiver) {
    receiver.requestFile(null);
  }

  public void requestPreview (DoubleImageReceiver receiver) {
    receiver.clear();
  }

  public void requestMediaContent (ComplexReceiver receiver, boolean invalidate, int invalidateArg) {
    receiver.clear();
  }

  public void invalidateMediaContent (ComplexReceiver receiver, long messageId) {
    receiver.clear();
  }

  // Getters

  public boolean onMessageClick (MessageView v, MessagesController c) {
    // TODO
    return /* isEventLog() */ false;
  }

  public int getWidth () {
    return width;
  }

  public int getHeight () {
    return height;
  }

  // Builds of tests: height added below the content, changed like any animated height
  private int testExtraHeight, testExtraHeightFrom, testExtraHeightTo;
  private int testExtraHeightAt = Integer.MAX_VALUE;
  private boolean isMeasuringTestHeight;
  private FactorAnimator testHeightAnimator;

  public void setTestExtraHeight (int extraHeight) {
    if (Config.ENABLE_TEST_HOOKS) {
      manager.messageResize().forgetChanges();
      final int height = getHeight();
      testExtraHeight = Math.max(0, extraHeight);
      rebuildContentDimensions();
      if (getHeight() != height) {
        requestLayout();
      }
    }
  }

  public void animateTestExtraHeight (int extraHeight) {
    if (!Config.ENABLE_TEST_HOOKS) {
      return;
    }
    final boolean isReverse = testHeightAnimator != null && testHeightAnimator.isAnimating();
    testExtraHeightFrom = testExtraHeight;
    testExtraHeightTo = Math.max(0, extraHeight);
    isMeasuringTestHeight = true;
    testExtraHeight = testExtraHeightTo;
    rebuildContentDimensions();
    final int finalHeight = getHeight();
    testExtraHeight = testExtraHeightFrom;
    rebuildContentDimensions();
    isMeasuringTestHeight = false;
    manager.messageResize().start(
      this,
      finalHeight,
      isReverse,
      new int[] {0, getHeight(), 1, 1},
      (visibleTop, visibleBottom) -> new int[] {
        visibleTop, getTestLineAfter(visibleTop), visibleBottom, getTestLineAfter(visibleBottom)
      }
    );
    if (testHeightAnimator == null) {
      testHeightAnimator = new FactorAnimator(0, (id, factor, fraction, callee) -> {
        testExtraHeight = MathUtils.fromTo(testExtraHeightFrom, testExtraHeightTo, factor);
        onAnimatedHeightFrame(factor);
      }, AnimatorUtils.DECELERATE_INTERPOLATOR, Text.CHANGE_DURATION);
    }
    testHeightAnimator.forceFactor(0f);
    testHeightAnimator.animateTo(1f);
  }

  public void setTestExtraHeightAt (int at) {
    if (Config.ENABLE_TEST_HOOKS) {
      testExtraHeightAt = at;
    }
  }

  protected final void onAnimatedHeightFrame (float factor) {
    if (rebuildContentDimensions()) {
      requestLayout();
    } else {
      invalidate();
    }
    manager.messageResize().onFrame(this, factor);
  }

  public boolean isAnimatingHeight () {
    // By frames of onAnimatedHeightFrame, each of which requests layout
    if (Config.ENABLE_TEST_HOOKS && testHeightAnimator != null &&
      testHeightAnimator.isAnimating()) {
      return true;
    }
    for (int i = 0; i < getSwitchingTextCount(); i++) {
      final Text text = getSwitchingText(i);
      if (text != null && text.isAnimatingChange()) {
        return true;
      }
    }
    return false;
  }

  private int getTestLineAfter (int y) {
    // A line in a removed part goes to where that part starts
    final int shift = testExtraHeightTo - testExtraHeightFrom;
    return y < testExtraHeightAt ? y : Math.max(testExtraHeightAt, y + shift);
  }

  protected boolean keepsTopOnHeightChange () {
    // MessageResize moves the message while a block switches
    if (isMeasuringTestHeight || manager.messageResize().isMoving(this)) {
      return true;
    }
    for (int i = 0; i < getSwitchingTextCount(); i++) {
      final Text text = getSwitchingText(i);
      if (text != null && text.isSwitchingBlock()) {
        return true;
      }
    }
    return false;
  }

  protected int getSwitchingTextCount () {
    // Texts with expandable quotes or code blocks that switch
    return 0;
  }

  protected @Nullable Text getSwitchingText (int index) {
    return null;
  }

  protected @Nullable BlockSwitches getBlockSwitches (int index) {
    return null;
  }

  protected boolean isSwitchingTextTranslated (int index) {
    return false;
  }

  protected long getSwitchingTextMessageId (int index) {
    return getId();
  }

  // Block ids are offsets in a text; the bits above them tell the texts apart
  private static final int TEXT_KEY_SHIFT = 16;
  private static final int TEXT_KEY_MASK = 0x7fff;

  private int getSwitchingTextKey (int index) {
    // Local ids differ above their 3 bits of type
    final long messageId = getSwitchingTextMessageId(index);
    final long serverMessageId = MessageId.toServerMessageId(messageId);
    return (int) ((serverMessageId != 0 ? serverMessageId : messageId >> 3) & TEXT_KEY_MASK);
  }

  public @Nullable int[] getSwitchedBlocks () {
    // Blocks switched by the user, except in translations
    final int count = getSwitchingTextCount();
    IntList blocks = null;
    for (int i = 0; i < count; i++) {
      final Text text = isSwitchingTextTranslated(i) ? null : getSwitchingText(i);
      final int[] textBlocks = text != null ? text.getSwitchedBlocks() : null;
      if (textBlocks == null) {
        continue;
      }
      if (count == 1) {
        return textBlocks;
      }
      if (blocks == null) {
        blocks = new IntList(textBlocks.length);
      }
      final int key = getSwitchingTextKey(i) << TEXT_KEY_SHIFT;
      for (int j = 0; j + 1 < textBlocks.length; j += 2) {
        blocks.append(key | textBlocks[j]);
        blocks.append(textBlocks[j + 1]);
      }
    }
    return blocks != null ? blocks.get() : null;
  }

  public void restoreSwitchedBlocks (int[] blocks) {
    // Before its first layout
    final int count = getSwitchingTextCount();
    for (int i = 0; i + 1 < blocks.length; i += 2) {
      final boolean isOn = BitwiseUtils.hasFlag(blocks[i + 1], Settings.MessageState.BLOCK_ON);
      for (int j = 0; j < count; j++) {
        final BlockSwitches blockSwitches = getBlockSwitches(j);
        if (blockSwitches == null) {
          continue;
        }
        if (count == 1) {
          blockSwitches.choose(blocks[i], isOn);
        } else if (getSwitchingTextKey(j) == blocks[i] >>> TEXT_KEY_SHIFT) {
          blockSwitches.choose(blocks[i] & ((1 << TEXT_KEY_SHIFT) - 1), isOn);
        }
      }
    }
  }

  // Keeps the lines being read in place while a block switches, by default of a caption below media
  protected class BlockSwitchListener extends MessageResize.BlockSwitchListener<TGMessage> {
    @Override
    protected MessageResize<TGMessage> getResize () {
      return manager.messageResize();
    }

    @Override
    protected TGMessage getMessage () {
      return TGMessage.this;
    }

    @Override
    protected boolean hasContentAbove () {
      return true;
    }

    @Override
    protected int measureFinalHeight (Text text, boolean isReverse) {
      // The text has its final height already, the message that of the last frame. The time of a
      // caption stays below it or after its last line, which a switch doesn't change
      return getHeight() + text.getChangeRemainingHeight();
    }

    protected void onSwitchFrame (Text text) { }

    @Override
    public void onBlockSwitchStart (Text text, boolean isReverse) {
      isStickyMoving = true;
      super.onBlockSwitchStart(text, isReverse);
    }

    @Override
    public void onTextSizeChanged (Text text) {
      onSwitchFrame(text);
      onAnimatedHeightFrame(text.getChangeProgress());
    }

    @Override
    public int getListHeight (Text text) {
      return manager.getCodeBlockListHeight();
    }

    @Override
    public float placeStickyElement (
      Text text,
      StickyElements.Element element,
      float x,
      float minY,
      float maxY,
      float padding,
      boolean atTop
    ) {
      // The list draws stuck ones, so that a scroll redraws the message only when a state changes
      final View child = stickyListChild;
      if (child == null) {
        return atTop ? minY : maxY;
      }
      final ViewGroup list = (ViewGroup) child.getParent();
      final int top = StickyElements.topOf(child);
      if (text.isAnimatingChange()) {
        isStickyMoving = true;
      }
      if (stickyElements == null) {
        stickyElements = new StickyElements();
      }
      return stickyElements.stick(
        element,
        x + stickyOffsetX,
        minY,
        maxY,
        padding,
        atTop,
        manager.getVisibleTop(list) - top,
        manager.getVisibleBottom(list) - top
      );
    }
  }

  // Added by the last draw, in the list
  private @Nullable StickyElements stickyElements;
  private @Nullable View stickyListChild;
  private float stickyOffsetX, stickyAlpha;
  // From the start of a change of a text to its last draw
  private boolean isStickyMoving;

  public final boolean hasStickyElements () {
    return stickyElements != null && !stickyElements.isEmpty();
  }

  public final boolean hasStuckStickyElements () {
    return stickyElements != null && stickyElements.hasStuck();
  }

  public final void invalidateStickyElements () {
    // Only while one is stuck or a change may make one stick, not for e.g. animated emoji
    if (stickyElements != null && (isStickyMoving || stickyElements.hasStuck())) {
      final View list = manager.controller().getMessagesView();
      if (list != null) {
        list.invalidate();
      }
    }
  }

  public final boolean needsStickyDrawAgain (int visibleTop, int visibleBottom) {
    return stickyElements != null && stickyElements.needsDrawAgain(visibleTop, visibleBottom);
  }

  public final void drawStickyElements (
    Canvas c,
    float dx,
    float dy,
    int visibleTop,
    int visibleBottom,
    float alpha
  ) {
    if (stickyElements != null) {
      stickyElements.draw(c, dx, dy, visibleTop, visibleBottom, alpha * stickyAlpha);
    }
  }

  public int getContentX () {
    return pContentX;
  }

  public int getActualRightContentEdge () {
    return alignBubbleRight() ? width - leftContentEdge : rightContentEdge;
  }

  public int getActualLeftContentEdge () {
    return alignBubbleRight() ? width - rightContentEdge : leftContentEdge;
  }

  public int getBottomContentEdge () {
    return bottomContentEdge;
  }

  public int getTopContentEdge () {
    return topContentEdge;
  }

  public final int centerX () {
    return useBubbles() ? getActualLeftContentEdge() + (getActualRightContentEdge() - getActualLeftContentEdge()) / 2 : getContentX() + getContentWidth() / 2;
  }

  public final int centerY () {
    return useBubbles() ? (int) bubblePathRect.centerY() : getContentY() + getContentHeight() / 2;
  }

  public boolean isInsideBubble (float x, float y) {
    return x >= getActualLeftContentEdge() && x < getActualRightContentEdge() && y >= topContentEdge && y < bottomContentEdge;
  }

  public int getRealContentX () {
    return pRealContentX;
  }

  public int getRealContentMaxWidth () {
    return pRealContentMaxWidth;
  }

  public final int getContentY () {
    return pContentY;
  }

  private int getForwardLeft () {
    return useBubbles() ? getInternalBubbleStartX() : xContentLeft;
  }

  private int getForwardTop () {
    return useBubbles() ?
      pContentY - getBubbleForwardOffset() :
      ((flags & FLAG_HEADER_ENABLED) != 0 ? xContentTop - Screen.dp(3f) : xPaddingTop - Screen.dp(3f)) + getHeaderPadding();
  }

  private static int getForwardHeaderHeight () {
    return Screen.dp(26f);
  }

  private int getForwardHeight () {
    return getContentHeight() + getForwardHeaderHeight() + (isPsa() && !forceForwardOrImportInfo() ? getPsaTitleHeight() : 0);
  }

  public int getHeaderPadding () {
    int result;
    if ((flags & FLAG_SHOW_BADGE) != 0) {
      if ((flags & FLAG_SHOW_DATE) != 0) {
        result = xBadgeHeight + xBadgePadding + (useBubbles() ? xDatePadding - Screen.dp(3f) * 2 : xDatePadding);
      } else {
        result = xBadgeHeight + xBadgePadding;
      }
    } else {
      if ((flags & FLAG_SHOW_DATE) != 0) {
        result = (useBubbles() ? xDatePadding - Screen.dp(3f) * 2 : xDatePadding);
      } else {
        result = 0;
      }
    }
    return (flags & FLAG_HEADER_ENABLED) != 0 && !useBubbles() ? xHeaderPadding + result + getPostGap() : result;
  }

  /**
   * TGx101: extra space above a channel post in the flat (non-bubble) layout, with a separator line
   * drawn in its middle. Skipped when a date or "Unread messages" badge already separates posts.
   */
  private int getPostGap () {
    if ((flags & (FLAG_SHOW_DATE | FLAG_SHOW_BADGE)) != 0 || !isChannel() || !Settings.instance().separateChannelPosts()) {
      return 0;
    }
    return Screen.dp(14f);
  }

  // Data getters

  public TdlibSender getSender () {
    return sender;
  }

  public TdApi.Message getMessage () {
    return msg;
  }

  public int forumTopicId () {
    return forumTopicKey != null ? forumTopicKey.forumTopicId : 0;
  }

  public void getMessageWithProperties (RunnableData<MessageWithProperties> act) {
    getMessageWithProperties(getMessage(), act);
  }

  public void getMessageWithProperties (TdApi.Message message, RunnableData<MessageWithProperties> act) {
    getMessageProperties(message.id, properties -> {
      if (properties != null) {
        act.runWithData(new MessageWithProperties(message, properties));
      }
    });
  }

  @Nullable
  public TdApi.ChatEvent getEvent () {
    return event != null ? event.event : null;
  }

  public TdApi.Message getMessage (long messageId) {
    synchronized (this) {
      if (combinedMessages != null) {
        for (TdApi.Message message : combinedMessages) {
          if (message.id == messageId) {
            return message;
          }
        }
      }
    }
    return msg.id == messageId ? msg : null;
  }

  public int getMessageCountBetween (long afterMessageId, long beforeMessageId) {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        int count = 0;
        for (TdApi.Message msg : combinedMessages) {
          if (msg.id <= afterMessageId) {
            continue;
          }
          if (msg.id >= beforeMessageId) {
            break;
          }
          count++;
        }
        return count;
      }
    }
    return 0;
  }

  public int getMessageCount () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        return combinedMessages.size();
      }
    }
    return 1;
  }

  public static final int MESSAGE_ALBUM_TYPE_NONE = 0;
  public static final int MESSAGE_ALBUM_TYPE_MIXED = 1;
  public static final int MESSAGE_ALBUM_TYPE_MEDIA = 2;
  public static final int MESSAGE_ALBUM_TYPE_PLAYLIST = 3;
  public static final int MESSAGE_ALBUM_TYPE_FILES = 4;

  public int getMessageAlbumType () {
    SparseIntArray counters = new SparseIntArray();
    iterate(message -> {
      int key = MESSAGE_ALBUM_TYPE_MIXED;
      switch (message.content.getConstructor()) {
        case TdApi.MessagePhoto.CONSTRUCTOR:
        case TdApi.MessageVideo.CONSTRUCTOR:
        case TdApi.MessageAnimation.CONSTRUCTOR:
          key = MESSAGE_ALBUM_TYPE_MEDIA;
          break;
        case TdApi.MessageAudio.CONSTRUCTOR:
          key = MESSAGE_ALBUM_TYPE_PLAYLIST;
          break;
        case TdApi.MessageDocument.CONSTRUCTOR:
          key = MESSAGE_ALBUM_TYPE_FILES;
          break;
      }
      ArrayUtils.increment(counters, key);
    }, false);
    if (counters.size() > 1) {
      return MESSAGE_ALBUM_TYPE_MIXED;
    }
    return counters.valueAt(0) > 1 ? counters.keyAt(0) : MESSAGE_ALBUM_TYPE_NONE;
  }

  public TdApi.Message[] getAllMessages () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        TdApi.Message[] result = new TdApi.Message[combinedMessages.size()];
        combinedMessages.toArray(result);
        return result;
      }
    }
    return new TdApi.Message[] {msg};
  }

  public MessageWithProperties[] getAllMessagesAndProperties () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        MessageWithProperties[] result = new MessageWithProperties[combinedMessages.size()];
        for (int i = 0; i < result.length; i++) {
          TdApi.Message message = combinedMessages.get(i);
          TdApi.MessageProperties properties = lastMessageProperties(message.id);
          result[i] = new MessageWithProperties(message, properties);
        }
        return result;
      }
    }
    return new MessageWithProperties[] {
      new MessageWithProperties(msg, lastMessageProperties(msg.id))
    };
  }

  protected final ArrayList<TdApi.Message> getCombinedMessagesUnsafely () {
    return combinedMessages;
  }

  public void iterate (RunnableData<TdApi.Message> callback, boolean reverse) {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        if (reverse) {
          final int size = combinedMessages.size();
          for (int i = size - 1; i >= 0; i--) {
            callback.runWithData(combinedMessages.get(i));
          }
        } else {
          for (TdApi.Message message : combinedMessages) {
            callback.runWithData(message);
          }
        }
      } else {
        callback.runWithData(msg);
      }
    }
  }

  public TGSource getForwardInfo () {
    return forwardInfo;
  }

  public final String getSourceName () {
    if (forwardInfo != null) {
      if (forwardInfo.isReady()) {
        return forwardInfo.getAuthorName();
      }
      if (forwardInfo instanceof TGSourceChat) {
        return null;
      }
      if (forwardInfo instanceof TGSourceUser) {
        final TdApi.User user = tdlib.cache().user(((TGSourceUser) forwardInfo).getSenderUserId());
        return user != null ? user.firstName : null;
      }
      return null;
    }
    return sender.getNameShort();
  }

  public final String getInReplyTo () {
    return replyData != null ? replyData.getAuthor() : null;
  }

  public final TdApi.MessageSender getInReplyToSender () {
    return replyData != null ? replyData.getSender() : null;
  }

  public final int getViewCount () {
    if (isSending() || isFailed()) {
      return 0;
    }
    return TD.getViewCount(msg.interactionInfo);
  }

  public final int getReplyCount () {
    return TD.getReplyCount(getOldestMessage().interactionInfo);
  }

  public final @Nullable TdApi.MessageReplyInfo getReplyInfo () {
    return TD.getReplyInfo(getOldestMessage().interactionInfo);
  }

  public final int getForwardCount () {
    TdApi.MessageInteractionInfo info = msg.interactionInfo;
    return info != null ? info.forwardCount : 0;
  }

  public final long getId () {
    return msg.id;
  }

  public final MessageId toMessageId () {
    return new MessageId(msg.chatId, msg.id, getOtherMessageIds(msg.id));
  }

  public final boolean isRealMessage () {
    return msg != null && !isFakeMessage() && !isSponsoredMessage();
  }

  public boolean isFakeMessage () {
    //noinspection WrongConstant
    if (msg.content.getConstructor() == TdApiExt.MessageChatEvent.CONSTRUCTOR) {
      return true;
    }
    return isDemoChat();
  }

  public final void getIds (@NonNull LongSet ids, long afterMessageId, long beforeMessageId) {
    if (isFakeMessage()) {
      return;
    }
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        ids.ensureCapacity(ids.size() + combinedMessages.size());
        for (TdApi.Message msg : combinedMessages) {
          if (msg.id != 0 && ((afterMessageId == 0 && beforeMessageId == 0) || (msg.id > afterMessageId && msg.id < beforeMessageId))) {
            ids.add(msg.id);
          }
        }
        return;
      }
    }
    if (msg.id != 0 && ((afterMessageId == 0 && beforeMessageId == 0) || (msg.id > afterMessageId && msg.id < beforeMessageId))) {
      ids.add(msg.id);
    }
  }

  public final void getIds (@NonNull LongSet ids) {
    getIds(ids, 0, 0);
  }

  public final long[] getIds () {
    LongSet ids = new LongSet(getMessageCount());
    getIds(ids, 0, 0);
    long[] result = ids.toArray();
    Arrays.sort(result);
    return result;
  }

  public final boolean isMessageThreadRoot () {
    return canGetMessageThread() && (
      isChannel() ||
      (isMessageThread() && isThreadHeader()) ||
      (Td.messageThreadId(msg.topicId) == msg.id || msg.topicId == null /*FIXME TDLib*/)
    );
  }

  @Nullable
  public final TdApi.MessageTopic getMessageTopicId () {
    return getOldestMessage().topicId;
  }

  public final long[] getOtherMessageIds (long exceptMessageId) {
    synchronized (this) {
      if (combinedMessages != null && combinedMessages.size() > 1) {
        long[] result = new long[combinedMessages.size() - 1];
        int i = 0;
        for (TdApi.Message msg : combinedMessages) {
          if (msg.id != exceptMessageId) {
            result[i] = msg.id;
            i++;
          }
        }
        Arrays.sort(result);
        return result;
      }
    }
    return null;
  }

  public final long getSmallestId () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        return combinedMessages.get(0).id;
      }
    }
    return msg.id;
  }

  public final long getBiggestId () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        return combinedMessages.get(combinedMessages.size() - 1).id;
      }
    }
    return msg.id;
  }

  public final TdApi.Message getOldestMessage () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        return combinedMessages.get(0);
      }
    }
    return msg;
  }

  public final TdApi.Message getNewestMessage () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        return combinedMessages.get(combinedMessages.size() - 1);
      }
    }
    return msg;
  }

  public final boolean containsUnreadReactions () {
    synchronized (this) {
      if (combinedMessages != null) {
        for (int i = combinedMessages.size() - 1; i >= 0; i--) {
          if (combinedMessages.get(i).unreadReactions != null && combinedMessages.get(i).unreadReactions.length > 0) {
            return true;
          }
        }
      }
    }
    return msg.unreadReactions != null && msg.unreadReactions.length > 0;
  }

  public final boolean containsUnreadMention () {
    synchronized (this) {
      if (combinedMessages != null) {
        for (int i = combinedMessages.size() - 1; i >= 0; i--) {
          if (combinedMessages.get(i).containsUnreadMention) {
            return true;
          }
        }
      }
    }
    return msg.containsUnreadMention;
  }

  public final void readMention (long messageId) {
    synchronized (this) {
      if (combinedMessages != null) {
        for (TdApi.Message message : combinedMessages) {
          if (message.id == messageId) {
            message.containsUnreadMention = false;
            return;
          }
        }
      }
    }
    if (msg.id == messageId) {
      msg.containsUnreadMention = false;
    }
  }

  public final long getMediaGroupId () {
    return msg.mediaAlbumId;
  }

  private ArrayList<TdApi.Message> combinedMessages;

  @AnyThread
  protected void onMessageCombinedWithOtherMessage (TdApi.Message otherMessage, boolean atBottom, boolean local) {
    // override
  }

  @UiThread
  protected void onMessageCombinationRemoved (TdApi.Message message, int index) {
    // override
  }

  @AnyThread
  public final boolean wouldCombineWith (TdApi.Message message) {
    if (msg.mediaAlbumId == 0 || msg.mediaAlbumId != message.mediaAlbumId ||
      !Td.equalsTo(msg.selfDestructType, message.selfDestructType) ||
      ((msg.forwardInfo == null) != (message.forwardInfo == null)) ||
      ((msg.forwardInfo != null && message.forwardInfo != null && !Td.equalsTo(msg.forwardInfo.origin, message.forwardInfo.origin, false))) ||
      isHot() || isEventLog() || isSponsoredMessage()) {
      return false;
    }
    int combineMode = TD.getCombineMode(msg);
    return combineMode != TD.COMBINE_MODE_NONE && TD.getCombineMode(message) == combineMode;
  }

  @AnyThread
  public final boolean combineWith (TdApi.Message message, boolean atBottom) {
    if (!wouldCombineWith(message))
      return false;
    boolean local = (flags & FLAG_LAYOUT_BUILT) == 0;
    synchronized (this) {
      if (combinedMessages == null) {
        combinedMessages = new ArrayList<>();
        combinedMessages.add(msg);
      }
      if (atBottom) {
        combinedMessages.add(message);
        msg = message;
      } else {
        combinedMessages.add(0, message);
      }
      onMessageCombinedWithOtherMessage(message, atBottom, local);
      forceCancelGlobalAnimation(true);
    }
    updateInteractionInfo(false);
    if (!local) {
      if (atBottom) {
        layoutInfo();
      }
      rebuildAndUpdateContent();
    }
    computeQuickButtons();
    return true;
  }

  public final int getCombinedMessageCount () {
    synchronized (this) {
      return combinedMessages != null ? combinedMessages.size() : 0;
    }
  }

  private static final int MESSAGE_INDEX_NOT_FOUND = -1;
  private static final int MESSAGE_INDEX_SELF = -2;

  private int indexOfMessageInternal (long messageId) {
    if (combinedMessages != null) {
      int index = 0;
      for (TdApi.Message msg : combinedMessages) {
        if (msg.id == messageId) {
          return index;
        }
        index++;
      }
    }
    if (msg.id == messageId) {
      return MESSAGE_INDEX_SELF;
    }
    return MESSAGE_INDEX_NOT_FOUND;
  }

  public static final int REMOVE_NOTHING = 0;
  public static final int REMOVE_COMPLETELY = 1;
  public static final int REMOVE_COMBINATION = 2;

  @UiThread
  public final int removeMessage (long messageId) {
    synchronized (this) {
      int index = indexOfMessageInternal(messageId);
      if (index >= 0) {
        TdApi.Message message = combinedMessages.remove(index);
        boolean tgx101LastChanged = false;
        if (index == combinedMessages.size() && index > 0) {
          msg = combinedMessages.get(index - 1);
          computeQuickButtons();
          tgx101LastChanged = true;
        }
        if (combinedMessages.isEmpty()) {
          return REMOVE_COMPLETELY;
        }
        if (tgx101LastChanged) {
          // TGx101 (user 2026-11-11): the album's time comes from its last part — a failed video removed from the end
          // left «failed» written instead of the time of the photos that stayed
          buildTime();
        }
        onMessageCombinationRemoved(message, index);
        forceRemoveAnimation(messageId);
        updateInteractionInfo(true);
        return REMOVE_COMBINATION;
      }
      if (index == MESSAGE_INDEX_SELF) {
        return combinedMessages != null && !combinedMessages.isEmpty() ? REMOVE_NOTHING : REMOVE_COMPLETELY;
      }
      return REMOVE_NOTHING;
    }
  }

  public final long getChatId () {
    return msg.chatId;
  }

  public final TdApi.MessageSender getChatSenderId () {
    if (ChatId.isUserChat(msg.chatId)) {
      return new TdApi.MessageSenderUser(tdlib.chatUserId(msg.chatId));
    } else {
      return new TdApi.MessageSenderChat(msg.chatId);
    }
  }

  private TdApi.ChatAdministrator administrator;

  private String getAdministratorSign () {
    String result = null;
    if (isSponsoredMessage()) {
      return null;
    } else if (administrator != null) {
      if (!StringUtils.isEmpty(administrator.customTitle))
        result = administrator.customTitle;
      else if (administrator.isOwner)
        result = Lang.getString(R.string.message_ownerSign);
      else
        result = Lang.getString(R.string.message_adminSignPlain);
    } else if (sender.isAnonymousGroupAdmin()) {
      result = !StringUtils.isEmpty(msg.authorSignature) ? msg.authorSignature : Lang.getString(R.string.message_adminSignPlain);
    } else if (StringUtils.isEmpty(msg.authorSignature) && msg.chatId != 0 && tdlib.isMultiChat(msg.chatId)) {
      long chatId = sender.getChatId();
      if (tdlib.isChannel(chatId)) {
        result = null; //Lang.getString(R.string.message_channelSign);
      } else if (ChatId.isMultiChat(chatId)) {
        result = Lang.getString(R.string.message_groupSign);
      }
    }
    if (result != null) {
      if (useBubbles())
        return "  " + result.trim();
      else
        return result;
    }
    return null;
  }

  public final TdApi.ChatAdministrator getAdministrator () {
    return administrator;
  }

  private boolean needAdminSign () {
    return getAdministratorSign() != null;
  }

  public final void setAdministratorSign (@Nullable TdApi.ChatAdministrator administrator) {
    final boolean isAdmin = (this.administrator != null || sender.isAnonymousGroupAdmin()) && !isOutgoing();
    final boolean nowIsAdmin = administrator != null;
    if (isAdmin != nowIsAdmin || isAdmin) {
      this.administrator = administrator;
      if ((flags & FLAG_LAYOUT_BUILT) != 0) {
        if (useBubbles()) {
          buildHeader();
          buildBubble(false);
        } else {
          buildTime();
          buildHeader();
        }
        invalidate();
      } else {
        buildTime();
      }
    }
  }

  public final int getDate () {
    return msg.date;
  }

  public final int getComparingDate () {
    return (event != null && event.event.date != 0) ? event.event.date : msg.schedulingState != null ? (msg.schedulingState.getConstructor() == TdApi.MessageSchedulingStateSendAtDate.CONSTRUCTOR ? ((TdApi.MessageSchedulingStateSendAtDate) msg.schedulingState).sendDate : 0) : msg.date;
  }

  public final boolean isSending () {
    return msg.sendingState != null && msg.sendingState.getConstructor() == TdApi.MessageSendingStatePending.CONSTRUCTOR && !tdlib.qack().isMessageAcknowledged(msg.chatId, msg.id);
  }

  public final boolean isPsa () {
    return msg.forwardInfo != null && !StringUtils.isEmpty(msg.forwardInfo.publicServiceAnnouncementType) && !sender.isUser();
  }

  public final boolean useMediaBubbleReactions () {
    boolean isTransparent = !useBubble() || useCircleBubble();
    boolean isWhite = isTransparent || (drawBubbleTimeOverContent() && !useForward());

    return (isWhite && !isTransparent);
  }

  public final boolean useStickerBubbleReactions () {
    boolean isTransparent = !useBubble() || useCircleBubble();
    boolean isWhite = isTransparent || (drawBubbleTimeOverContent() && !useForward());
    return (isWhite && isTransparent);
  }

  public final int getPinnedMessageCount () {
    if (isThreadHeader()) {
      return 0;
    }
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        int messageCount = 0;
        for (TdApi.Message message : combinedMessages) {
          if (message.isPinned) {
            messageCount++;
          }
        }
        return messageCount;
      }
    }
    return msg.isPinned ? 1 : 0;
  }

  public final boolean isPinned () {
    if (isThreadHeader())
      return false;
    if (msg.isPinned)
      return true;
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        for (TdApi.Message message : combinedMessages) {
          if (message.isPinned) {
            return true;
          }
        }
      }
    }
    return false;
  }

  public final boolean isOld () {
    return tdlib().timeElapsedSinceDate(getDate(), TimeUnit.SECONDS) >= TimeUnit.MINUTES.toMillis(5);
  }

  public final boolean isChatMember () {
    TdApi.Chat chat = tdlib.chat(getChatId());
    if (chat != null) {
      switch (chat.type.getConstructor()) {
        case TdApi.ChatTypePrivate.CONSTRUCTOR:
        case TdApi.ChatTypeSecret.CONSTRUCTOR:
        case TdApi.ChatTypeBasicGroup.CONSTRUCTOR:
          return true;
        case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
          TdApi.ChatMemberStatus status = tdlib.chatStatus(chat.id);
          return status != null && TD.isMember(status, false);
        }
      }
    }
    return false;
  }

  protected boolean isBeingEdited () {
    return false; // override in children
  }

  // TGx101 (user 2026-11-11, a video in an album didn't leave): an album counts as failed when any of its parts failed —
  // its time and ticks come from the last part, a sent photo, and the failed video looked like it was still loading
  public final boolean isFailed () {
    if (msg.sendingState != null && msg.sendingState.getConstructor() == TdApi.MessageSendingStateFailed.CONSTRUCTOR) {
      return true;
    }
    synchronized (this) {
      if (combinedMessages != null) {
        for (TdApi.Message msg : combinedMessages) {
          if (msg.sendingState != null && msg.sendingState.getConstructor() == TdApi.MessageSendingStateFailed.CONSTRUCTOR) {
            return true;
          }
        }
      }
    }
    return false;
  }

  // TGx101: the failed parts can be sent again when each of them allows it, the sent ones stay as they are
  public final boolean canResend () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        boolean any = false;
        for (TdApi.Message msg : combinedMessages) {
          if (msg.sendingState instanceof TdApi.MessageSendingStateFailed) {
            if (!((TdApi.MessageSendingStateFailed) msg.sendingState).canRetry) {
              return false;
            }
            any = true;
          }
        }
        return any;
      }
    }
    return msg.sendingState instanceof TdApi.MessageSendingStateFailed && ((TdApi.MessageSendingStateFailed) msg.sendingState).canRetry;
  }

  /** TGx101: every part that failed can go again — by TDLib itself, or as a new message with the same file (Tdlib.tgx101SendAgain) */
  public final boolean tgx101CanSendAgain () {
    if (!isFailed()) return false;
    for (TdApi.Message m : getAllMessages()) {
      if (!(m.sendingState instanceof TdApi.MessageSendingStateFailed) || ((TdApi.MessageSendingStateFailed) m.sendingState).canRetry) continue;
      switch (m.content.getConstructor()) {
        case TdApi.MessageVideo.CONSTRUCTOR:
        case TdApi.MessagePhoto.CONSTRUCTOR:
        case TdApi.MessageAnimation.CONSTRUCTOR:
        case TdApi.MessageDocument.CONSTRUCTOR:
        case TdApi.MessageAudio.CONSTRUCTOR:
        case TdApi.MessageVoiceNote.CONSTRUCTOR:
        case TdApi.MessageVideoNote.CONSTRUCTOR:
          continue;
        default:
          return false;
      }
    }
    return true;
  }

  /** TGx101: ids of the parts that failed to send, sorted; the message's own id when it isn't an album. */
  public final long[] getFailedIds () {
    LongSet ids = new LongSet();
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        for (TdApi.Message msg : combinedMessages) {
          if (msg.sendingState instanceof TdApi.MessageSendingStateFailed) {
            ids.add(msg.id);
          }
        }
      } else if (msg.sendingState instanceof TdApi.MessageSendingStateFailed) {
        ids.add(msg.id);
      }
    }
    long[] result = ids.toArray();
    Arrays.sort(result);
    return result;
  }

  /** TGx101: the red «!» drawn where the ticks of a sent message are (it was a TODO in the base). */
  private static void tgx101DrawFailure (Canvas c, float cx, float cy) {
    float r = Screen.dp(6.5f);
    c.drawCircle(cx, cy, r, Paints.fillingPaint(Theme.getColor(ColorId.textNegative)));
    Paint white = Paints.fillingPaint(0xffffffff);
    float w = Screen.dp(1.6f);
    RectF rect = Paints.getRectF();
    rect.set(cx - w / 2f, cy - Screen.dp(3.8f), cx + w / 2f, cy + Screen.dp(1f));
    c.drawRoundRect(rect, w / 2f, w / 2f, white);
    c.drawCircle(cx, cy + Screen.dp(2.9f), w / 2f + Screen.dp(.1f), white);
  }

  public final String[] getFailureMessages () {
    Set<String> errors = new HashSet<>();
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        for (TdApi.Message msg : combinedMessages) {
          if (msg.sendingState instanceof TdApi.MessageSendingStateFailed) {
            TdApi.MessageSendingStateFailed failed = (TdApi.MessageSendingStateFailed) msg.sendingState;
            errors.add(TD.toErrorString(failed.error));
          }
        }
      } else {
        if (msg.sendingState instanceof TdApi.MessageSendingStateFailed) {
          TdApi.MessageSendingStateFailed failed = (TdApi.MessageSendingStateFailed) msg.sendingState;
          errors.add(TD.toErrorString(failed.error));
        }
      }
    }
    return errors.isEmpty() ? null : errors.toArray(new String[0]);
  }

  /** TGx101: a bookmark can stand on it */
  public final boolean tgx101CanMark () {
    return Settings.instance().tgx101Try(Settings.TGX101_TRY_MARKS) && !isNotSent() && !isScheduled() && !isSponsoredMessage() && !isFakeMessage() && !isEventLog() && msg.chatId != 0;
  }

  public final boolean isNotSent () {
    return msg.sendingState != null;
  }

  public final boolean isAnimating () {
    return false; // FIXME return correct animation state
  }

  public final boolean canBeDeletedForSomebody () {
    TdApi.MessageProperties properties = lastMessageProperties();
    return (properties.canBeDeletedOnlyForSelf || properties.canBeDeletedForAllUsers) && allowInteraction();
  }

  public final boolean canBeReported () {
    if (isSponsoredMessage()) {
      return sponsoredMessage.canBeReported;
    } else {
      return !isSelfChat() && msg.sendingState == null && !msg.isOutgoing && tdlib.canReportChatSpam(msg.chatId) && !isEventLog();
    }
  }

  public final boolean canViewStatistics () {
    TdApi.MessageProperties properties = lastMessageProperties();
    return properties.canGetStatistics;
  }

  public final boolean canGetViewers () {
    TdApi.MessageProperties properties = lastMessageProperties();
    return properties.canGetViewers;
  }

  public final TdApi.Message getAnchorMessageThreadMessage () {
    return getOldestMessage();
  }

  public final boolean canGetMessageThread () {
    TdApi.MessageProperties properties = lastMessageProperties(getAnchorMessageThreadMessage().id);
    return properties.canGetMessageThread;
  }

  public final boolean canGetAddedReactions () {
    synchronized (this) {
      if (combinedMessages != null) {
        for (TdApi.Message message : combinedMessages) {
          if (Td.canGetAddedReactions(message)) {
            return true;
          }
        }
      }
    }

    return Td.canGetAddedReactions(msg);

    //return !isChannel() && messageReactions.getTotalCount() > 0 && (msg.forwardInfo == null || msg.forwardInfo.origin.getConstructor() != TdApi.MessageOriginChannel.CONSTRUCTOR);
  }

  /** TGx101: a message Telegram X can't show (not an error). */
  public boolean isUnsupportedContent () {
    return (flags & FLAG_UNSUPPORTED) != 0 && (flags & FLAG_ERROR) == 0;
  }

  public boolean canBeSelected () {
    return (!isNotSent() || isFailed()) && (flags & FLAG_UNSUPPORTED) == 0 && allowInteraction() && !isSponsoredMessage() && !messagesController().inSearchMode();
  }

  public boolean canBePinned () {
    return !isNotSent() && allowInteraction() && !isSponsoredMessage();
  }

  public boolean canEditText () {
    TdApi.MessageProperties properties = lastMessageProperties();
    return properties.canBeEdited && TD.canEditText(msg.content) && allowInteraction() && messagesController().canWriteMessages();
  }

  public boolean canBeForwarded () {
    TdApi.MessageProperties properties = lastMessageProperties();
    return properties.canBeForwarded && !isEventLog();
  }

  public boolean canBeReacted () {
    return !isSponsoredMessage() && !isEventLog() && !Td.isEmpty(messageAvailableReactions) && (tdlib.hasPremium() || Td.hasNonPremiumReactions(messageAvailableReactions));
  }

  public boolean canBeSaved () {
    return msg.canBeSaved;
  }

  public boolean isUnread () {
    return (flags & MESSAGE_FLAG_READ) == 0 || (msg.sendingState != null);
  }

  public boolean checkIsUnread (boolean needMention) {
    if (needMention && msg.containsUnreadMention)
      return true;
    TdApi.Chat chat = getChat();
    ThreadInfo messageThread = messagesController().getMessageThread();
    if (chat == null) {
      chat = tdlib.chat(msg.chatId);
      setChatData(chat, messageThread);
    }
    long lastReadMessageId;
    if (messageThread != null) {
      lastReadMessageId = msg.isOutgoing ? messageThread.getLastReadOutboxMessageId() : messageThread.getLastReadInboxMessageId();
    } else if (chat != null) {
      lastReadMessageId = msg.isOutgoing ? chat.lastReadOutboxMessageId : messagesController().tgx101LastReadInbox(chat);
    } else {
      return false;
    }
    return lastReadMessageId < getBiggestId();
  }

  public boolean isChannel () {
    return msg.isChannelPost;
  }

  public final boolean isSecretChat () {
    return ChatId.isSecret(msg.chatId);
  }

  public boolean isGame () {
    return msg.content.getConstructor() != TdApi.MessageGame.CONSTRUCTOR;
  }

  public boolean isOutgoing () {
    return msg.isOutgoing && !isEventLog();
  }

  @CallSuper
  public void markAsBeingAdded (boolean isBeingAdded) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_BEING_ADDED, isBeingAdded);
  }

  public final boolean isBeingAdded () {
    return BitwiseUtils.hasFlag(flags, FLAG_BEING_ADDED);
  }

  public boolean canMarkAsViewed () {
    return msg.id != 0 && msg.chatId != 0 && (flags & FLAG_VIEWED) == 0;
  }

  public boolean markAsViewed () {
    boolean result = false;

    if (canMarkAsViewed()) {
      flags |= FLAG_VIEWED;
      // TGx101 (user 2026-10-07): no flash on a seen mention — only a jump to a reply flashes
      result = true;
    }
    if (containsUnreadReactions() && !BitwiseUtils.hasFlag(flags, FLAG_IGNORE_REACTIONS_VIEW)) {
      flags |= FLAG_IGNORE_REACTIONS_VIEW;

      highlightUnreadReactions(); // TGx101 (user 2026-10-07): the reaction plays, the bubble itself doesn't flash
      tdlib.ui().postDelayed(() -> {
        flags = BitwiseUtils.setFlag(flags, FLAG_IGNORE_REACTIONS_VIEW, false);
      }, 500L);

      result = true;
    }
    return result;
  }

  public boolean needRefreshViewCount () {
    return !isSponsoredMessage() && viewCounter != null && !isSending();
  }

  public void markAsUnread () {
    flags &= ~FLAG_VIEWED;
  }

  public int getEditDate () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        int result = 0;
        for (TdApi.Message message : combinedMessages) {
          result = Math.max(result, message.editDate);
        }
        return result;
      }
    }

    return msg.editDate;
  }

  public boolean isEdited () {
    if (msg.editDate > 0) {
      return true;
    }
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        for (TdApi.Message message : combinedMessages) {
          if (message.editDate > 0) {
            return true;
          }
        }
      }
    }
    return false;
  }

  public boolean isRestrictedByTelegram () {
    return isRestrictedByTelegram(Settings.instance().needRestrictContent());
  }

  public boolean isRestrictedByTelegram (boolean restrictSensitiveContent) {
    synchronized (this) {
      if (combinedMessages != null) {
        for (TdApi.Message message : combinedMessages) {
          if (Td.hasRestriction(message.restrictionInfo, restrictSensitiveContent)) {
            return true;
          }
        }
      }
    }

    return Td.hasRestriction(msg.restrictionInfo, restrictSensitiveContent);
  }

  protected boolean replaceTimeWithEditTime () {
    return false;
  }

  public int getMergeIndex () {
    if ((flags & FLAG_HEADER_ENABLED) != 0) {
      return 0;
    } else {
      return mergeIndex;
    }
  }

  public int getMergeTime () {
    if ((flags & FLAG_HEADER_ENABLED) != 0 || mergeTime == 0) {
      return msg.date;
    } else {
      return mergeTime;
    }
  }

  public int getMergeFlags () {
    return flags & (MESSAGE_FLAG_IS_BOTTOM | MESSAGE_FLAG_HAS_OLDER_MESSAGE |
      MESSAGE_FLAG_BELOW_HEADER | FLAG_MERGE_FORWARD | FLAG_MERGE_BOTTOM | FLAG_HEADER_ENABLED |
      FLAG_SHOW_TICKS | FLAG_SHOW_BADGE | FLAG_SHOW_DATE | FLAG_EXTRA_PADDING);
  }

  public boolean isForward () {
    return msg.forwardInfo != null;
  }

  // Setters

  private @Nullable TdApi.Chat chat;

  public @Nullable TdApi.Chat getChat () {
    return chat;
  }

  public boolean isUserChat () {
    return ChatId.isUserChat(getChatId());
  }

  public long getChannelId () {
    return ChatId.toSupergroupId(msg.chatId);
  }

  private void setChatData (TdApi.Chat chat, @Nullable ThreadInfo messageThread) {
    this.chat = chat;
    int flags = this.flags;
    flags = BitwiseUtils.setFlag(flags, FLAG_NO_UNREAD, needNoUnread());
    flags = BitwiseUtils.setFlag(flags, FLAG_SELF_CHAT, isSelfChat());
    this.flags = flags;

    if (isOutgoing() && !isSending()) {
      setUnread(messageThread != null ? messageThread.getLastReadOutboxMessageId() : chat.lastReadOutboxMessageId);
    }

    /*if (replyData != null && TD.isMultiChat(chat)) {
      replyData.setUseColorize(!useBubbles());
    }*/

    if (tdlib.isChannelChat(chat)) {
      if (replyData != null) {
        replyData.setChannelTitle(tdlib.chatTitle(chat));
      }
      buildTime();
    }
  }

  private boolean needNoUnread () {
    if (chat != null) {
      switch (chat.type.getConstructor()) {
        case TdApi.ChatTypePrivate.CONSTRUCTOR: {
          long userId = ((TdApi.ChatTypePrivate) chat.type).userId;
          return tdlib.isSelfUserId(userId) || tdlib.cache().userBot(userId);
        }
      }
    }
    return false;
  }

  private boolean isSelfChat () {
    return chat != null && chat.type.getConstructor() == TdApi.ChatTypePrivate.CONSTRUCTOR && tdlib.isSelfUserId(((TdApi.ChatTypePrivate) chat.type).userId);
  }

  public final boolean needMessageButton () {
    return ((flags & FLAG_SELF_CHAT) != 0 || isChannelAutoForward() || isRepliesChat()) && Td.hasMessageSource(msg.forwardInfo) && msg.forwardInfo.source.chatId != msg.chatId;
  }

  public final void openSourceMessage () {
    if (Td.hasMessageSource(msg.forwardInfo)) {
      if (isRepliesChat()) {
        tgx101OpenRepliesSource();
      } else {
        tdlib.ui().openMessage(controller(), msg.forwardInfo.source.chatId, new MessageId(msg.forwardInfo.source), openParameters());
      }
    }
  }

  public boolean noUnread () {
    return (flags & FLAG_NO_UNREAD) != 0 || isDemoChat();
  }

  public TdApi.Message findDescendantOrSelf (long messageId, long[] otherMessageIds) {
    if (msg.id == messageId || (otherMessageIds != null && ArrayUtils.contains(otherMessageIds, messageId))) {
      return msg;
    }
    synchronized (this) {
      if (combinedMessages != null) {
        for (TdApi.Message msg : combinedMessages) {
          if (msg.id == messageId || (otherMessageIds != null && ArrayUtils.contains(otherMessageIds, msg.id))) {
            return msg;
          }
        }
      }
    }
    return null;
  }

  public boolean isDescendantOrSelf (long messageId, long[] otherMessageIds) {
    return findDescendantOrSelf(messageId, otherMessageIds) != null;
  }

  public boolean isDescendantOrSelf (long messageId) {
    return findDescendantOrSelf(messageId) != null;
  }

  public @Nullable TdApi.Message findDescendantOrSelf (long messageId) {
    return findDescendantOrSelf(messageId, null);
  }

  protected boolean isSupportedMessageContent (TdApi.Message message, TdApi.MessageContent messageContent) {
    return message.content.getConstructor() == messageContent.getConstructor();
  }

  protected boolean isSupportedMessagePendingContent (@NonNull MessageEditMediaPending pending) {
    return false;
  }

  @MessageChangeType
  public int replaceMessageContent (long chatId, long messageId, TdApi.MessageContent newContent) {
    if (msg.chatId != chatId || !isDescendantOrSelf(messageId)) {
      return replaceMessagePreview(chatId, messageId, newContent);
    }
    TdApi.Message message;
    boolean isBottomMessage;
    synchronized (this) {
      int i = indexOfMessageInternal(messageId);
      if (i >= 0) {
        message = combinedMessages.get(i);
        isBottomMessage = i == combinedMessages.size() - 1;
      } else if (i == MESSAGE_INDEX_SELF) {
        message = msg;
        isBottomMessage = true;
      } else {
        message = null;
        isBottomMessage = false;
      }
    }
    if (message == null) {
      return MESSAGE_NOT_CHANGED;
    }
    if ((flags & FLAG_UNSUPPORTED) != 0) {
      if (message.content.getConstructor() == TdApi.MessageUnsupported.CONSTRUCTOR && newContent.getConstructor() != TdApi.MessageUnsupported.CONSTRUCTOR) {
        message.content = newContent;
        return MESSAGE_REPLACE_REQUIRED;
      }
      return MESSAGE_NOT_CHANGED;
    }
    if (Tgx101Stars.needsReplace(message.content, newContent)) { // TGx101: bought or paid
      return MESSAGE_REPLACE_REQUIRED;
    }
    if (isSupportedMessageContent(message, newContent)) {
      int height = getHeight();
      int width = getWidth();
      int contentWidth = getContentWidth();
      tgx101GlideWidthSoon();
      updateMessageContent(message, newContent, isBottomMessage);
      message.content = newContent;
      if (width != getWidth() || contentWidth != getContentWidth()) {
        buildMarkup();
      }
      updateReactionAvatars(UI.inUiThread());
      return height == getHeight() ? MESSAGE_INVALIDATED : MESSAGE_CHANGED;
    }
    return MESSAGE_REPLACE_REQUIRED;
  }

  protected boolean updateMessageContent (TdApi.Message message, TdApi.MessageContent newContent, boolean isBottomMessage) {
    return false;
  }

  public void autoDownloadContent (TdApi.ChatType type) {
    // Override in children
  }

  protected boolean shouldHideMedia () {
    return BitwiseUtils.hasFlag(flags, FLAG_HIDE_MEDIA);
  }

  public final void setMediaVisible (MediaItem media, boolean isVisible) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_HIDE_MEDIA, !isVisible);
    // (user 2026-10-22 «мигание по фото не ушло», screen recording: the place went empty a frame before the viewer drew
    // its flying copy) emptied only once the flight has begun; shown again at once
    org.thunderdog.challegram.tool.UI.cancel(tgx101HideLater);
    if (isVisible) {
      tgx101HiddenMedia = null;
      invalidate();
    } else {
      tgx101PendingHidden = media;
      org.thunderdog.challegram.tool.UI.post(tgx101HideLater, 60);
    }
  }

  private @Nullable MediaItem tgx101PendingHidden;
  private final Runnable tgx101HideLater = () -> {
    if (BitwiseUtils.hasFlag(flags, FLAG_HIDE_MEDIA)) {
      tgx101HiddenMedia = tgx101PendingHidden;
      invalidate();
    }
  };

  // TGx101 (user video 2026-10-21 17:00 «подложка должна быть пустой, пока туда едет фото»): which photo flies to or from
  // the viewer — its place in the message stays empty meanwhile, as in the official app (the flag was set and never drawn)
  protected @Nullable MediaItem tgx101HiddenMedia;

  public MediaViewThumbLocation getMediaThumbLocation (long messageId, View view, int viewTop, int viewBottom, int top) {
    // override
    return null;
  }

  public boolean updateUnread (long lastReadOutboxId, @Nullable TGMessage topMessage) {
    if (setUnread(lastReadOutboxId)) {
      if (isOutgoing()) {
        if ((flags & FLAG_HEADER_ENABLED) == 0) {
          if (topMessage == null || ((isUnread() || isSending()) != (topMessage.isUnread() || topMessage.isSending()))) {
            flags |= FLAG_SHOW_TICKS;
          } else {
            flags &= ~FLAG_SHOW_TICKS;
          }
        }
      }
      return true;
    }
    return false;
  }

  public boolean setUnread (long lastReadMessageId) {
    boolean wasRead = (flags & MESSAGE_FLAG_READ) != 0;
    if (msg.id > lastReadMessageId) {
      flags &= ~MESSAGE_FLAG_READ;
      return wasRead && !noUnread();
    } else {
      flags |= MESSAGE_FLAG_READ;
      return !wasRead && !noUnread();
    }
  }

  private void buildForwardTime () {
    fTime = genForwardTime();
    if ((flags & FLAG_LAYOUT_BUILT) != 0) {
      buildForward();
    }
  }

  private void buildTime () {
    this.time = genTime();
    if ((flags & FLAG_LAYOUT_BUILT) != 0 && (useBubbles() || (flags & FLAG_HEADER_ENABLED) != 0)) {
      layoutInfo();
    }
  }

  // Hot stuff

  public boolean isHot () {
    return ChatId.isUserChat(msg.chatId) && Td.isSecret(msg.content);
    // return msg.ttl > 0 && ((chat != null && chat.type.getConstructor() == TdApi.ChatTypePrivate.CONSTRUCTOR) || msg.ttl <= 60) && (flags & FLAG_EVENT_LOG) == 0 && !isEventLog();
  }

  public boolean isViewOnce () {
    return msg.selfDestructType != null && msg.selfDestructType.getConstructor() == TdApi.MessageSelfDestructTypeImmediately.CONSTRUCTOR;
  }

  public boolean isHotDone () {
    return isOutgoing() && isHotOpened();
  }

  public boolean isHotOpened () {
    if (msg.selfDestructType != null && msg.selfDestructType.getConstructor() == TdApi.MessageSelfDestructTypeTimer.CONSTRUCTOR) {
      TdApi.MessageSelfDestructTypeTimer timer = (TdApi.MessageSelfDestructTypeTimer) msg.selfDestructType;
      return msg.selfDestructIn != 0 && msg.selfDestructIn < timer.selfDestructTime;
    }
    return false;
  }

  protected boolean needHotTimer () {
    return false; // override
  }

  protected void onHotInvalidate (boolean secondsChanged) {
    // override
  }

  private static final int HOT_CHECK_DELAY = 18;
  private long hotTimerStart;

  public void readContent () {
    if (!isEventLog()) {
      tdlib.send(new TdApi.OpenMessageContent(msg.chatId, msg.id), tdlib.typedOkHandler());
      if (!isOutgoing()) {
        startHotTimer(true);
      }
    }
  }

  public boolean isContentRead () {
    return Td.isListenedOrViewed(msg.content);
  }

  private static @Nullable HotHandler __hotHandler;

  private static HotHandler getHotHandler () {
    if (__hotHandler == null) {
      synchronized (HotHandler.class) {
        if (__hotHandler == null) {
          __hotHandler = new HotHandler();
        }
      }
    }
    return __hotHandler;
  }

  private void startHotTimer (boolean byEvent) {
    if (isHot() && needHotTimer() && hotTimerStart == 0) {
      HotHandler hotHandler = getHotHandler();
      hotTimerStart = SystemClock.uptimeMillis();
      hotHandler.sendMessageDelayed(Message.obtain(hotHandler, HotHandler.MSG_HOT_CHECK, this), HOT_CHECK_DELAY);
      onHotTimerStarted(byEvent);
    }
  }

  protected void onHotTimerStarted (boolean byEvent) {
    // override
  }

  protected boolean isHotTimerStarted () {
    return hotTimerStart != 0;
  }

  private void stopHotTimer () {
    if (hotTimerStart != 0) {
      hotTimerStart = 0;
      getHotHandler().removeMessages(HotHandler.MSG_HOT_CHECK, this);
    }
  }

  private void checkHotTimer () {
    if (msg.selfDestructType == null || msg.selfDestructType.getConstructor() != TdApi.MessageSelfDestructTypeTimer.CONSTRUCTOR) {
      return;
    }
    TdApi.MessageSelfDestructTypeTimer timer = (TdApi.MessageSelfDestructTypeTimer) msg.selfDestructType;
    double preSelfDestructIn = msg.selfDestructIn != 0 ? msg.selfDestructIn : timer.selfDestructTime;
    long now = SystemClock.uptimeMillis();
    long elapsedMs = now - hotTimerStart;
    hotTimerStart = now;
    msg.selfDestructIn = Math.max(0, preSelfDestructIn - (double) elapsedMs / 1000.0d);
    boolean secondsChanged = Math.round(preSelfDestructIn) != Math.round(msg.selfDestructIn);
    onHotInvalidate(secondsChanged);
    if (hotListener != null) {
      hotListener.onHotInvalidate(secondsChanged);
    }
    if (needHotTimer() && hotTimerStart != 0 && msg.selfDestructIn > 0) {
      HotHandler hotHandler = getHotHandler();
      hotHandler.sendMessageDelayed(Message.obtain(hotHandler, HotHandler.MSG_HOT_CHECK, this), HOT_CHECK_DELAY);
    }
  }

  public float getHotExpiresFactor () {
    if (msg.selfDestructType != null && msg.selfDestructType.getConstructor() == TdApi.MessageSelfDestructTypeTimer.CONSTRUCTOR) {
      TdApi.MessageSelfDestructTypeTimer timer = (TdApi.MessageSelfDestructTypeTimer) msg.selfDestructType;
      return msg.selfDestructIn == 0 ? 1f : (float) (msg.selfDestructIn / timer.selfDestructTime);
    }
    return 0f;
  }

  public String getHotTimerText () {
    double selfDestructIn = msg.selfDestructIn;
    if (msg.selfDestructType != null) {
      switch (msg.selfDestructType.getConstructor()) {
        case TdApi.MessageSelfDestructTypeImmediately.CONSTRUCTOR:
          return Lang.getString(R.string.ViewOnce);
        case TdApi.MessageSelfDestructTypeTimer.CONSTRUCTOR: {
          TdApi.MessageSelfDestructTypeTimer timer = (TdApi.MessageSelfDestructTypeTimer) msg.selfDestructType;
          if (selfDestructIn == 0) {
            selfDestructIn = timer.selfDestructTime;
          }
          break;
        }
        default: {
          Td.assertMessageSelfDestructType_58882d8c();
          throw Td.unsupported(msg.selfDestructType);
        }
      }
    }
    return TdlibUi.getDuration(Math.round(selfDestructIn), TimeUnit.SECONDS, false);
  }

  public interface HotListener {
    void onHotInvalidate (boolean secondsChanged);
  }

  private HotListener hotListener;

  public void setHotListener (HotListener listener) {
    this.hotListener = listener;
  }

  // updates

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({MESSAGE_NOT_CHANGED, MESSAGE_INVALIDATED, MESSAGE_CHANGED, MESSAGE_REPLACE_REQUIRED})
  public @interface MessageChangeType {}

  public static final int MESSAGE_NOT_CHANGED = 0;
  public static final int MESSAGE_INVALIDATED = 1;
  public static final int MESSAGE_CHANGED = 2;
  public static final int MESSAGE_REPLACE_REQUIRED = 3;

  public interface MessageIdChangeListener {
    void onMessageIdChanged (TGMessage msg, long oldMessageId, long newMessageId, boolean success);
  }

  @Nullable
  private ReferenceList<MessageIdChangeListener> messageIdChangeListeners;

  private void updateMessageId (long oldMessageId, long newMessageId, boolean success) {
    onMessageIdChanged(oldMessageId, newMessageId, success);
    if (messageIdChangeListeners != null) {
      for (MessageIdChangeListener listener : messageIdChangeListeners) {
        listener.onMessageIdChanged(this, oldMessageId, newMessageId, success);
      }
    }
  }

  public ReferenceList<MessageIdChangeListener> getMessageIdChangeListeners () {
    return messageIdChangeListeners != null ? messageIdChangeListeners : (messageIdChangeListeners = new ReferenceList<>());
  }

  protected void onMessageIdChanged (long oldMessageId, long newMessageId, boolean success) { }

  public boolean onMessageSendAcknowledged (long messageId) {
    updateMessageId(messageId, messageId, true);
    return msg.id == messageId;
  }

  public boolean allowInteraction () {
    return !isFakeMessage() && !isEventLog() && !isThreadHeader();
  }

  public boolean canReplyTo () {
    return TD.canReplyTo(msg) && allowInteraction();
  }

  public boolean isScheduled () {
    return msg.schedulingState != null;
  }

  protected boolean onMessageContentChanged (TdApi.Message message, TdApi.MessageContent oldContent, TdApi.MessageContent newContent, boolean isBottomMessage) {
    // override
    return false;
  }

  private boolean isMediaPending;

  protected TGMessage setIsMediaPending () {
    isMediaPending = true;
    return this;
  }

  public final int setMessagePendingContentChanged (long chatId, long messageId) {
    final MessageEditMediaPending pending = tdlib.getPendingMessageMedia(chatId, messageId);
    if (pending != null && pending.getFile() != null && !isSupportedMessagePendingContent(pending)) {
      return MESSAGE_REPLACE_REQUIRED;
    }

    if (isMediaPending && pending == null) {
      isMediaPending = false;
      final TdApi.Message message = getMessage(messageId);
      if (!isSupportedMessageContent(message, message.content)) {
        return MESSAGE_REPLACE_REQUIRED;
      }
    }

    int oldHeight = getHeight();
    tgx101GlideWidthSoon(); // the edit waiting for the server, and its end
    return onMessagePendingContentChanged(chatId, messageId, oldHeight);
  }

  protected int onMessagePendingContentChanged (long chatId, long messageId, int oldHeight) {
    return MESSAGE_NOT_CHANGED;
  }

  public final int setSendSucceeded (TdApi.Message message, long oldMessageId) {
    TdApi.Message msg = null;
    boolean isBottomMessage = false;
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        for (TdApi.Message combinedMessage : combinedMessages) {
          if (combinedMessage.id == oldMessageId) {
            msg = combinedMessage;
            isBottomMessage = combinedMessage.id == combinedMessages.get(combinedMessages.size() - 1).id;
            break;
          }
        }
      }
      if (msg == null && this.msg.id == oldMessageId) {
        msg = this.msg;
        isBottomMessage = true;
      }
    }
    if (msg == null || msg.id != oldMessageId) {
      return MESSAGE_NOT_CHANGED;
    }

    boolean replaceRequired = !isSupportedMessageContent(msg, message.content) ||
      (msg.forwardInfo == null) == (message.forwardInfo != null) ||
      (msg.forwardInfo != null && msg.forwardInfo.origin.getConstructor() != message.forwardInfo.origin.getConstructor()) ||
      msg.isOutgoing != message.isOutgoing;

    copyFlags(message, msg);
    if (inlineKeyboard != null) {
      inlineKeyboard.updateMessageId(oldMessageId, message.id);
    }

    if (isBottomMessage) {
      buildTime();
    }
    updateInteractionInfo(true);

    updateMessageId(oldMessageId, message.id, true);

    int oldHeight = getHeight();

    if (!replaceRequired && (flags & FLAG_UNSUPPORTED) == 0) {
      if (onMessageContentChanged(msg, msg.content, message.content, isBottomMessage)) {
        msg.content = message.content;
      }
    }

    if (!Td.equalsTo(msg.replyMarkup, message.replyMarkup)) {
      msg.replyMarkup = message.replyMarkup;
      // if (isBottomMessage) {
        buildMarkup();
        height = computeHeight();
      // }
    }

    computeQuickButtons();
    return replaceRequired ? MESSAGE_REPLACE_REQUIRED : getHeight() == oldHeight ? MESSAGE_INVALIDATED : MESSAGE_CHANGED;
  }

  private void updateInteractionInfo (boolean allowAnimation) {
    TdApi.MessageInteractionInfo interactionInfo = msg.interactionInfo;
    boolean animated = allowAnimation && needAnimateChanges();
    if (viewCounter != null) {
      viewCounter.setCount(TD.getViewCount(interactionInfo), animated && getViewCountMode() != VIEW_COUNT_HIDDEN);
    }
    int commentButtonViewMode = getCommentButtonViewMode();
    commentButton.setViewMode(commentButtonViewMode, animated);
    if (commentButtonViewMode != TGCommentButton.VIEW_MODE_HIDDEN) {
      if (isRepliesChat()) {
        commentButton.showAsViewInChat(animated);
      } else {
        commentButton.setReplyInfo(getReplyInfo(), animated);
      }
      replyCounter.hide(animated);
    } else {
      replyCounter.setCount(isThreadHeader() || isChannel() ? 0 : getReplyCount(), animated);
    }
    shareCounter.setCount(interactionInfo != null ? interactionInfo.forwardCount : 0, animated);
    isPinned.showHide(isPinned(), animated);

    if (tgx101NoInteractions) {
      messageReactions.setReactions((TdApi.MessageReactions) null);
    } else if (tgx101HideReactions(msg)) { // an album too: its reactions stayed in sight
      TdApi.MessageReactions all = combinedMessages != null ? TGReactions.tgx101Combined(combinedMessages) : interactionInfo != null ? interactionInfo.reactions : null;
      messageReactions.setReactions(tgx101VisibleReactions(msg, all));
      messageReactions.tgx101KeepChosen(all);
    } else if (combinedMessages != null) {
      messageReactions.setReactions(combinedMessages);
    } else {
      messageReactions.setReactions(interactionInfo != null ? interactionInfo.reactions : null);
    }
    messageReactions.updateCounterAnimators(animated);
    if (allowAnimation) {
      buildReactions(animated);
    }
    if (reactionsCounter != null) {
      int count = messageReactions.getTotalCount();
      if (tdlib.isUserChat(msg.chatId) && messageReactions.getReactions() != null && (count == 1 || Td.reactionTypesCount(messageReactions.getReactions()) > 1)) {
        count = 0;
      }
      reactionsCounter.setCount(count, !messageReactions.hasChosen(), animated);
    }

    if (shrinkedReactionsCounter != null) {
      shrinkedReactionsCounter.showHide(messageReactions.getTotalCount() > 0, animated);
      shrinkedReactionsCounter.setMuted(!messageReactions.hasChosen(), animated);
    }

    if (animated) {
      startReactionAnimationIfNeeded();
    }
    if (allowAnimation) {
      notifyBubbleChanged();
      layoutInfo();
    }
  }

  public TGReactions getMessageReactions () {
    return messageReactions;
  }

  private static void copyFlags (TdApi.Message src, TdApi.Message dst) {
    dst.id = src.id;
    dst.date = src.date;
    dst.sendingState = src.sendingState;
    dst.schedulingState = src.schedulingState;

    dst.canBeSaved = src.canBeSaved;
    dst.hasTimestampedMedia = src.hasTimestampedMedia;
    dst.restrictionInfo = src.restrictionInfo;

    dst.editDate = src.editDate;
    dst.isChannelPost = src.isChannelPost;
    dst.interactionInfo = src.interactionInfo;
  }

  public boolean setSendFailed (TdApi.Message message, long oldMessageId) {
    TdApi.Message msg = getMessage(oldMessageId);
    if (msg != null && msg.id == oldMessageId) {
      copyFlags(message, msg);
      if (inlineKeyboard != null) {
        inlineKeyboard.updateMessageId(oldMessageId, message.id);
      }
      buildTime();
      updateMessageId(oldMessageId, message.id, false);
      updateInteractionInfo(true);
      return true;
    }
    return false;
  }

  protected boolean onMessageEdited (long messageId, int editDate) {
    return false;
  }

  @MessageChangeType
  public int setMessageEdited (long messageId, int editDate, @Nullable TdApi.ReplyMarkup replyMarkup) {
    boolean affectsGroup = false;
    boolean markupChanged = false;
    boolean wasEdited = false;
    synchronized (this) {
      int i = indexOfMessageInternal(messageId);
      if (i >= 0) {
        affectsGroup = i == combinedMessages.size() - 1;
        TdApi.Message msg = combinedMessages.get(i);
        wasEdited = msg.editDate != 0;
        msg.editDate = editDate;
        markupChanged = !Td.equalsTo(msg.replyMarkup, replyMarkup);
        msg.replyMarkup = replyMarkup;
      } else if (i == MESSAGE_INDEX_SELF) {
        affectsGroup = true;
        wasEdited = msg.editDate != 0;
        msg.editDate = editDate;
        markupChanged = !Td.equalsTo(msg.replyMarkup, replyMarkup);
        msg.replyMarkup = replyMarkup;
      }
    }
    if (affectsGroup || markupChanged) {
      if (affectsGroup && !wasEdited && (useBubbles() || (flags & FLAG_HEADER_ENABLED) != 0)) {
        layoutInfo();
      }
      if (markupChanged) {
        buildMarkup();
        int oldHeight = getHeight();
        height = computeHeight();
        return getHeight() == oldHeight ? MESSAGE_INVALIDATED : MESSAGE_CHANGED;
      }
      if (onMessageEdited(messageId, editDate) || !wasEdited) {
        return MESSAGE_INVALIDATED;
      }
    } else if (onMessageEdited(messageId, editDate)) {
      return MESSAGE_INVALIDATED;
    }
    return MESSAGE_NOT_CHANGED;
  }

  public void setMessageOpened (long messageId) {
    synchronized (this) {
      int i = indexOfMessageInternal(messageId);
      if (i >= 0) {
        TD.setMessageOpened(combinedMessages.get(i));
      } else if (i == MESSAGE_INDEX_SELF) {
        TD.setMessageOpened(msg);
      } else {
        return;
      }
    }
    startHotTimer(true);
    onMessageContentOpened(messageId);
  }

  protected void onMessageContentOpened (long messageId) {
    // override
  }

  public boolean setMessageUnreadReactions (long messageId, @Nullable TdApi.UnreadReaction[] unreadReactions) {
    boolean changed;
    synchronized (this) {
      int i = indexOfMessageInternal(messageId);
      if (i >= 0) {
        combinedMessages.get(i).unreadReactions = unreadReactions;
        changed = true; // i == combinedMessages.size() - 1 || i == 0;
      } else if (i == MESSAGE_INDEX_SELF) {
        msg.unreadReactions = unreadReactions;
        changed = true;
      } else {
        return false;
      }
    }
    return changed;
  }

  public boolean setMessageInteractionInfo (long messageId, TdApi.MessageInteractionInfo interactionInfo) {
    boolean changed;
    synchronized (this) {
      int i = indexOfMessageInternal(messageId);
      if (i >= 0) {
        combinedMessages.get(i).interactionInfo = interactionInfo;
        changed = true; //i == combinedMessages.size() - 1;
      } else if (i == MESSAGE_INDEX_SELF) {
        msg.interactionInfo = interactionInfo;
        changed = true;
      } else {
        return false;
      }
      if (changed) {
        updateInteractionInfo(true);
      }
    }
    return changed;
  }

  public boolean setIsPinned (long messageId, boolean isPinned) {
    boolean changed;
    synchronized (this) {
      int i = indexOfMessageInternal(messageId);
      if (i >= 0) {
        if (changed = (combinedMessages.get(i).isPinned != isPinned)) {
          combinedMessages.get(i).isPinned = isPinned;
          changed = true;
        }
        if (changed && !isPinned) {
          for (TdApi.Message message : combinedMessages) {
            if (message.isPinned) {
              changed = false;
              break;
            }
          }
        }
      } else if (i == MESSAGE_INDEX_SELF) {
        changed = msg.isPinned != isPinned;
        msg.isPinned = isPinned;
      } else {
        return false;
      }
    }
    if (changed) {
      this.isPinned.showHide(isPinned, needAnimateChanges());
      this.buildReactions(needAnimateChanges());
      return true;
    }
    return false;
  }

  public void setMergeBottom (boolean mergeBottom) {
    if (mergeBottom) {
      flags |= FLAG_MERGE_BOTTOM;
    } else {
      flags &= ~FLAG_MERGE_BOTTOM;
    }
  }

  @NonNull
  private String getBadgeText () {
    if (isBelowHeader()) {
      return Lang.getString(R.string.DiscussionStart);
    }
    if (isFirstUnread()) {
      return Lang.getString(R.string.NewMessages);
    }
    return "";
  }

  private void updateShowBadge () {
    boolean showBadge = isFirstUnread() || isBelowHeader() && !messagesController().areScheduledOnly();
    flags = BitwiseUtils.setFlag(flags, FLAG_SHOW_BADGE, showBadge);
  }

  private boolean updateBadgeText () {
    String badgeText = getBadgeText();
    if (uBadge == null || !uBadge.text.equals(badgeText)) {
      uBadge = new Letters(badgeText);
      return true;
    }
    return false;
  }

  public void setShowUnreadBadge (boolean show) {
    flags = BitwiseUtils.setFlag(flags, MESSAGE_FLAG_FIRST_UNREAD, show);
    updateShowBadge();
    updateBadgeText();
    if (BitwiseUtils.hasFlag(flags, FLAG_LAYOUT_BUILT)) {
      rebuildLayout();
      requestLayout();
      invalidate();
    }
  }

  public boolean hasBadge () {
    return BitwiseUtils.hasFlag(flags, FLAG_SHOW_BADGE);
  }

  public boolean hasUnreadBadge () {
    return isFirstUnread() && hasBadge();
  }

  public boolean isFirstUnread () {
    return BitwiseUtils.hasFlag(flags, MESSAGE_FLAG_FIRST_UNREAD);
  }

  public boolean isBelowHeader () {
    return BitwiseUtils.hasFlag(flags, MESSAGE_FLAG_BELOW_HEADER);
  }

  private boolean isBottomMessage () {
    return (flags & MESSAGE_FLAG_IS_BOTTOM) != 0;
  }

  public void setIsBottom (boolean isBottom) {
    if (isBottom != isBottomMessage()) {
      if (isBottom) {
        flags |= MESSAGE_FLAG_IS_BOTTOM;
      } else {
        flags &= ~MESSAGE_FLAG_IS_BOTTOM;
      }
      if ((flags & FLAG_LAYOUT_BUILT) != 0) {
        buildBubble(true);
      }
    }
  }

  public void setIsThreadHeader (boolean isThreadHeader) {
    this.flags = BitwiseUtils.setFlag(flags, MESSAGE_FLAG_IS_THREAD_HEADER, isThreadHeader);
    updateInteractionInfo(false);
  }

  protected int getBubbleContentPadding () {
    return xBubblePadding;
  }

  private int getBubblePaddingLeft () {
    return useForward() ? xBubblePadding + xBubblePaddingSmall : getBubbleContentPadding();
  }

  private static int getBubbleNameHeight () {
    return Screen.dp(24f);
  }

  private static int getPsaTitleHeight () {
    return Screen.dp(20f);
  }

  public boolean useBubbleName () {
    return (flags & FLAG_HEADER_ENABLED) != 0 && needName(true);
  }

  /** TGx101: a name, a quote or a repost line stands above the content */
  protected final boolean hasSpecialPaddingTop () {
    return getBubbleSpecialPaddingTop() != 0;
  }

  private int getBubbleSpecialPaddingTop () {
    /*if (disableBubble()) {
      return msg.replyToMessageId != 0 && !alignReplyHorizontally() ? Screen.dp(3f) : 0;
    }*/
    int padding = 0;
    if (hasHeader() && needName(true) && (flags & FLAG_HEADER_ENABLED) != 0) {
      padding = Math.max(xBubblePadding, getBubbleContentPadding());
    } else if (replyData != null && !alignReplyHorizontally()) {
      if (disableBubble()) {
        padding = Screen.dp(3f);
      } else {
        padding = Math.max(xBubblePadding, getBubbleContentPadding());
      }
    }
    if (padding == 0 && useForward()) {
      padding = Math.max(xBubblePadding + xBubblePaddingSmall, getBubbleContentPadding());
    }
    return padding;
  }

  protected final int getBubblePaddingTop () {
    int specialPadding = getBubbleSpecialPaddingTop();
    return specialPadding != 0 ? specialPadding : tgx101CompactText() ? Screen.dp(TGX101_COMPACT_PAD) : getBubbleContentPadding();
  }

  /** TGx101: compact bubbles (MagiX) — a plain text bubble's fields above and below as in Telegram */
  private static final float TGX101_COMPACT_PAD = 7f;
  private boolean tgx101CompactText () {
    return (this instanceof TGMessageText || this instanceof TGMessageRich) && useBubble() && !useForward() && !tgx101Feed() && Settings.instance().tgx101CompactBubbles();
  }

  protected final int getBubblePaddingRight () {
    return useForward() ? xBubblePadding + xBubblePaddingSmall : getBubbleContentPadding();
  }

  private int getBubblePaddingBottom () {
    if (useForward()) {
      // compact bubbles: a forwarded text's time stands on its last line too (user 2026-11-08 «пересланные — по очереди»)
      return (this instanceof TGMessageText || this instanceof TGMessageRich) && !tgx101Feed() && Settings.instance().tgx101CompactBubbles() ? Screen.dp(TGX101_COMPACT_PAD) : xBubblePadding + xBubblePaddingSmall;
    }
    if (drawBubbleTimeOverContent() && commentButton.isVisible() && commentButton.isInline()) {
      return Math.round(getBubbleContentPadding() * (1f - commentButton.getVisibility()));
    }
    return tgx101CompactText() ? Screen.dp(TGX101_COMPACT_PAD) : getBubbleContentPadding();
  }

  public boolean setNeedExtraPadding (boolean needPadding) {
    int oldHeight = height;
    if (needPadding) {
      if ((flags & FLAG_EXTRA_PADDING) == 0) {
        flags |= FLAG_EXTRA_PADDING;
        if ((flags & FLAG_LAYOUT_BUILT) != 0) {
          height = computeHeight();
        }
      }
    } else {
      if ((flags & FLAG_EXTRA_PADDING) != 0) {
        flags &= ~FLAG_EXTRA_PADDING;
        if ((flags & FLAG_LAYOUT_BUILT) != 0) {
          height = computeHeight();
        }
      }
    }
    return oldHeight != height;
  }

  public boolean setNeedExtraPresponsoredPadding (boolean needPadding) {
    int oldHeight = height;
    if (needPadding) {
      if (!needSponsorSmallPadding) {
        needSponsorSmallPadding = true;
        if ((flags & FLAG_LAYOUT_BUILT) != 0) {
          height = computeHeight();
        }
      }
    } else {
      if (needSponsorSmallPadding) {
        needSponsorSmallPadding = false;
        if ((flags & FLAG_LAYOUT_BUILT) != 0) {
          height = computeHeight();
        }
      }
    }
    return oldHeight != height;
  }

  private void setHeaderEnabled (boolean enabled) {
    boolean isEnabledNow = (flags & FLAG_HEADER_ENABLED) != 0;
    if (enabled != isEnabledNow) {
      if (enabled) {
        flags |= FLAG_HEADER_ENABLED;
      } else {
        flags &= ~FLAG_HEADER_ENABLED;
      }
      if ((flags & FLAG_LAYOUT_BUILT) != 0) {
        buildBubble(true);
      }
    }
  }

  // Destructor

  private boolean isDestroyed;

  public final void onDestroy () {
    isDestroyed = true;
    if (topicObserverRegistered) {
      tdlib.topics().stopObserving(forumTopicKey, this);
      topicObserverRegistered = false;
    }
    stopHotTimer();
    if (forwardInfo != null)
      forwardInfo.destroy();
    if (replyData != null)
      replyData.performDestroy();
    messageReactions.performDestroy();
    setViewAttached(false);
    onMessageContainerDestroyed();
  }

  public final boolean isDestroyed () {
    return isDestroyed;
  }

  protected void onMessageContainerDestroyed () {
    // implement in children
  }

  // Selection

  private float highlightFactor = 0f;
  private float selectionFactor;
  private SelectionInfo selection;

  public int getSelectionColor (float factor) {
    final boolean useBubbles = useBubbles();
    if (useBubbles && Theme.isDark()) {
      // TGx101: in a dark theme the reference lightens the row and the bubble with the theme's blue, one layer at ~20% (vivo video 2026-12-08 23:06: the row +17/+23/+33, an incoming bubble +12/+27/+35), where the night themes' bubble_messageSelection was black and darkened them (−4…−7)
      return ColorUtils.alphaColor(factor * .2f, 0xFF000000 | (Theme.getColor(ColorId.messageSelection) & 0xFFFFFF));
    }
    if (useBubbles) {
      // TGx101 (user 2026-10-08 «смотри, с какой интенсивностью выделяется в exteraGram — более прозрачно, менее тёмный»)
      return ColorUtils.alphaColor(factor * .55f, ColorUtils.fromToArgb(Theme.getColor(ColorId.bubble_messageSelection), Theme.getColor(ColorId.bubble_messageSelectionNoWallpaper), manager.controller().wallpaper().getBackgroundTransparency()));
    } else {
      // manager.controller().wallpaper().getOverlayColor(ColorId.chatTransparentColor)
      final int color = Theme.chatSelectionColor();
      return ColorUtils.alphaColor(factor, ColorUtils.compositeColor(Theme.getColor(ColorId.chatBackground), color));
    }
    /*final int color = useBubbles ? Theme.getColor(ColorId.messageBubbleSelection) : Theme.chatSelectionColor();
    return U.alphaColor(factor, useBubbles ? color : U.compositeColor(Theme.getColor(ColorId.chatPlainBackground), color));*/
  }

  private int findBottomEdge () {
    return height - getExtraPadding();
  }

  private static final Paint tgx101SelectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  // (user 2026-12-29 «когда выделен текст, оно мутноватое, бледноватое… и сам пузырь»): the tick's tint lay over the letters and
  // over the selected words. While words are selected it goes under the bubble: the row stays marked, the text is clear
  private float tgx101TintUnder;
  private @Nullable android.animation.ValueAnimator tgx101TintAnimator;

  public final void tgx101SetWordsSelected (boolean selected) {
    if (tgx101TintAnimator != null) tgx101TintAnimator.cancel();
    float to = selected ? 1f : 0f;
    if (tgx101TintUnder == to) return;
    tgx101TintAnimator = android.animation.ValueAnimator.ofFloat(tgx101TintUnder, to);
    tgx101TintAnimator.setDuration(200);
    tgx101TintAnimator.addUpdateListener(a -> {
      tgx101TintUnder = (float) a.getAnimatedValue();
      invalidateParentOrSelf(false);
    });
    tgx101TintAnimator.start();
  }

  private void drawSelection (View view, Canvas c) {
    drawSelection(view, c, getSelectionColor(1f));
  }

  /** TGx101 (phone check 2026-12-15: a sticker deleted from the selection crumbled with the row's blue band and its
   *  check box): while a message is photographed for the delete effect, it is drawn as it is without the selection */
  public static boolean tgx101NoSelection;

  private void drawSelection (View view, Canvas c, int color) {
    if (tgx101NoSelection) return;
    if (selectionFactor == 1f) {
      c.drawRect(0, findTopEdge(), view.getMeasuredWidth(), findBottomEdge(), Paints.fillingPaint(color));
      return;
    }
    if (selection != null) {
      // TGx101 (user 2026-12-11 «смотри как появляется фон выделения пузырей, у них он плавнее и мягче… чтобы никуда не
      // вылазило и не налазило»; the reference filmed): its wave is soft — it comes in by its strength as it spreads, with a
      // blurred edge, and never leaves its own row. Ours was a hard-edged circle of full strength, its first frames over
      // the message above
      final float f = selectionFactor;
      final float r = selection.expectedRadius * (float) Math.pow(f, .7f);
      if (r <= 0f) return;
      c.save();
      c.clipRect(0, Math.max(selection.startY, findTopEdge()), view.getMeasuredWidth(), findBottomEdge());
      float cx = selection.pivotX + selection.diffX * f, cy = selection.pivotY + selection.diffY * f;
      int strong = ColorUtils.alphaColor(Math.min(1f, .25f + f), color);
      float[] stops = {0f, Math.max(.01f, .55f + .4f * f), 1f};
      int[] colors = {strong, strong, ColorUtils.alphaColor(0f, color)};
      tgx101SelectionPaint.setShader(new android.graphics.RadialGradient(cx, cy, r, colors, stops, android.graphics.Shader.TileMode.CLAMP));
      c.drawCircle(cx, cy, r, tgx101SelectionPaint);
      tgx101SelectionPaint.setShader(null);
      c.restore();
    }
  }

  public void onSelectableFactorChanged () {
    invalidate(true);
  }

  private void setSelectionFactor (float factor) {
    if (this.selectionFactor != factor) {
      this.selectionFactor = factor;
      invalidateParentOrSelf(false);
    }
  }

  public int findTopEdge () {
    return getHeaderPadding() - ((flags & FLAG_HEADER_ENABLED) != 0 && !useBubbles() ? xHeaderPadding : 0);
  }

  private LongList selectedMessageIds;
  private LongSparseArray<FactorAnimator> selectionAnimators;

  public final boolean isCompletelySelected () {
    synchronized (this) {
      int selectedCount = selectedMessageIds != null ? selectedMessageIds.size() : 0;
      if (selectedCount == 0) {
        return false;
      }
      int combinedCount = combinedMessages != null ? combinedMessages.size() : 1;
      return combinedCount > 0 && selectedCount >= combinedCount;
    }
  }

  public final boolean hasSelectedMessages () {
    synchronized (this) {
      return selectedMessageIds != null && selectedMessageIds.size() > 0;
    }
  }

  public final boolean shouldApplySelectionFully () {
    synchronized (this) {
      return combinedMessages == null || combinedMessages.size() <= 1;
    }
  }

  protected final FactorAnimator findSelectionAnimator (long messageId) {
    synchronized (this) {
      if (selectionAnimators != null) {
        return selectionAnimators.get(messageId);
      }
    }
    return null;
  }

  protected void onAnimatorAttachedToMessage (long messageId, FactorAnimator animator) {
    // override
  }

  protected void onMessageSelectionChanged (long messageId, float selectionFactor, boolean needInvalidate) { }

  public final float getSelectionFactor (FactorAnimator childAnimator) {
    return childAnimator == null || (childAnimator.getIntValue() & ANIMATION_FLAG_IGNORE_CHILD) != 0f || shouldApplySelectionFully() ? 0f : childAnimator.getFactor();
  }

  /** TGx101: the photo / file of a group its menu was opened on, 0 — the message itself. «Reply» goes to it, as a swipe's does */
  public long tgx101MenuChildId;

  public final long findMessageIdUnder (float x, float y) {
    x -= getSelectableContentOffset(manager.getSelectableFactor());
    return findChildMessageIdUnder(x, y);
  }

  protected long findChildMessageIdUnder (float x, float y) {
    return 0;
  }

  private static final int ANIMATION_FLAG_AFFECTS_CONTAINER = 1;
  private static final int ANIMATION_FLAG_IGNORE_CHILD = 1 << 1;
  private static final int ANIMATION_FLAG_AFFECTS_SELECTABLE = 1 << 2;
  private static final int ANIMATION_FLAG_IGNORE_SELF = 1 << 3;

  private void forceCancelGlobalAnimation (boolean reset) {
    if (selectedMessageIds != null) {
      final int size = selectionAnimators.size();
      for (int i = 0; i < size; i++) {
        FactorAnimator animator = selectionAnimators.valueAt(i);
        if (animator != null && animator.getIntFlag(ANIMATION_FLAG_AFFECTS_CONTAINER)) {
          animator.setIntFlag(ANIMATION_FLAG_AFFECTS_CONTAINER, false);
        }
      }
      if (reset) {
        setSelectionFactor(0f);
      }
    }
  }

  private void forceRemoveAnimation (long messageId) {
    if (selectedMessageIds != null) {
      selectedMessageIds.remove(messageId);

      forceCancelGlobalAnimation(false);

      int totalCount = combinedMessages != null ? combinedMessages.size() : 1;
      boolean needGlobalSelection = totalCount == selectedMessageIds.size();
      boolean animate = needGlobalSelection && currentViews.hasAnyTargetToInvalidate();

      int i = selectionAnimators.indexOfKey(messageId);
      if (i >= 0) {
        FactorAnimator animator = selectionAnimators.valueAt(i);
        if (animate) {
          animator.setIntFlag(ANIMATION_FLAG_IGNORE_CHILD, true);
          animator.forceFactor(selectionFactor);
          animator.animateTo(1f);
        } else if (animator.getIntFlag(ANIMATION_FLAG_AFFECTS_SELECTABLE)) {
          selectionAnimators.removeAt(i);
        } else {
          animator.cancel();
          selectionAnimators.removeAt(i);
        }
      }

      if (needGlobalSelection && !animate) {
        setSelectionFactor(1f);
      }
    }
  }

  private boolean prepareSelectionAnimation (float pivotX, float pivotY) {
    final int viewWidth = currentViews.getMeasuredWidth();
    final View view = findCurrentView();

    if (viewWidth == 0 || view == null || !currentViews.hasAnyTargetToInvalidate() || view.getParent() == null) {
      return false;
    }

    final int viewHeight = view.getMeasuredHeight();
    if (viewHeight > ((View) view.getParent()).getMeasuredHeight() * 2.5f) {
      return false;
    }

    int startY = findTopEdge();
    int endX = viewWidth;
    int endY = findBottomEdge();

    float targetX = (int) ((float) endX * .5f);
    float targetY = startY + (int) ((float) (endY - startY) * .5f);

    if (pivotX == -1 && pivotY == -1) {
      pivotX = targetX;
      pivotY = targetY;
    }

    float diffX = targetX - pivotX;
    float diffY = targetY - pivotY;

    float circleHeight = endY - startY;
    float radius = (float) Math.sqrt(endX * endX + circleHeight * circleHeight) * .5f;

    if (selection == null) {
      selection = new SelectionInfo(startY, pivotX, pivotY, diffX, diffY, radius);
    } else {
      selection.startY = startY;
      selection.pivotX = pivotX;
      selection.pivotY = pivotY;
      selection.diffX = diffX;
      selection.diffY = diffY;
      selection.expectedRadius = radius;
    }

    return true;
  }

  private static final int ANIMATOR_SELECT = -3;

  public interface SelectableDelegate {
    void onSelectableModeChanged (boolean isSelectable, FactorAnimator animator);
    void onSelectableFactorChanged (float factor, FactorAnimator callee);
  }

  /*public interface CommonDelegate {
    boolean isMessageSelected (long chatId, long messageId, TGMessage container);
    float getSelectableFactor ();
  }*/

  // private @Nullable CommonDelegate commonDelegate;

  private void initSelectedMessages () {
    LongList ids = null;
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        int skippedCount = 0;
        for (TdApi.Message message : combinedMessages) {
          if (manager.isMessageSelected(message.chatId, message.id, this)) {
            if (ids == null) {
              ids = new LongList(combinedMessages.size() - skippedCount);
            }
            ids.append(message.id);
          } else {
            skippedCount++;
          }
        }
      }
    }
    if (ids != null) {
      final int size = ids.size();
      for (int i = 0; i < size; i++) {
        long messageId = ids.get(i);
        setSelected(messageId, true, false, -1, -1, null);
      }
    } else if (manager.isMessageSelected(msg.chatId, msg.id, this)) {
      setSelected(msg.id, true, false, -1, -1, null);
    }
  }

  public void setSelected (long messageId, boolean isSelected, boolean animated, float pivotX, float pivotY, @Nullable SelectableDelegate selectable) {
    if (isSelected && !canBeSelected()) {
      return;
    }

    boolean affectsSelectable = selectable != null && useBubbles();
    FactorAnimator targetAnimator;
    boolean hasGlobalEffect;

    synchronized (this) {
      int totalCount = combinedMessages != null && !combinedMessages.isEmpty() ? combinedMessages.size() : 1;

      if (isSelected) {
        if (selectedMessageIds == null) {
          selectedMessageIds = new LongList(totalCount);
        } else if (selectedMessageIds.contains(messageId)) {
          return;
        }
        selectedMessageIds.append(messageId);
        hasGlobalEffect = totalCount == selectedMessageIds.size();
      } else {
        if (selectedMessageIds == null || !selectedMessageIds.remove(messageId)) {
          return;
        }
        hasGlobalEffect = totalCount - 1 == selectedMessageIds.size();
      }

      if (selectionAnimators != null) {
        targetAnimator = selectionAnimators.get(messageId);
      } else {
        targetAnimator = null;
        selectionAnimators = new LongSparseArray<>();
      }
      if (targetAnimator == null) {
        targetAnimator = new FactorAnimator(ANIMATOR_SELECT, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 280l); // TGx101: softer, as the reference
        targetAnimator.setLongValue(messageId);
        selectionAnimators.put(messageId, targetAnimator);
        onAnimatorAttachedToMessage(messageId, targetAnimator);
      }
      targetAnimator.setIntFlag(ANIMATION_FLAG_AFFECTS_CONTAINER, hasGlobalEffect);
      targetAnimator.setIntFlag(ANIMATION_FLAG_AFFECTS_SELECTABLE, affectsSelectable);
      targetAnimator.setObjValue(affectsSelectable ? selectable : null);
      if (affectsSelectable) {
        selectable.onSelectableModeChanged(isSelected, targetAnimator);
      }
    }

    if (hasGlobalEffect) {
      animated = animated && prepareSelectionAnimation(pivotX, pivotY);
    }
    if (animated) {
      animated = currentViews.hasAnyTargetToInvalidate();
    }

    targetAnimator.setIntFlag(ANIMATION_FLAG_IGNORE_SELF, !animated && affectsSelectable);

    final float toFactor = isSelected ? 1f : 0f;

    if (animated || affectsSelectable) {
      targetAnimator.animateTo(toFactor);
    } else {
      targetAnimator.forceFactor(toFactor);
    }
    if (!animated && hasGlobalEffect) {
      setSelectionFactor(toFactor);
    }
  }

  // Animations

  @Override
  public boolean needAnimateChanges (Counter counter) {
    return needAnimateChanges();
  }

  @Override
  public void onCounterAppearanceChanged (Counter counter, boolean sizeChanged) {
    if ((sizeChanged || (counter == reactionsCounter && !useBubbles())) && BitwiseUtils.hasFlag(flags, FLAG_LAYOUT_BUILT)) {
      if (counter == viewCounter) {
        switch (getViewCountMode()) {
          case VIEW_COUNT_FORWARD:
            buildForward();
            break;
          case VIEW_COUNT_MAIN:
            if (useBubbles() || (flags & FLAG_HEADER_ENABLED) != 0) {
              layoutInfo();
            }
            break;
        }
      } else if (counter == replyCounter || counter == shareCounter || counter == shrinkedReactionsCounter || counter == isPinned || counter == isTranslatedCounter) {
        if (useBubbles() || (flags & FLAG_HEADER_ENABLED) != 0) {
          layoutInfo();
        }
      } else if (counter == reactionsCounter) {
        layoutInfo();
      }
    }
    if (counter == isTranslatedCounter && isTranslatedCounter.getVisibility() == 1f) {
      boolean force = !useBubbles() && Settings.instance().needTutorial(Settings.TUTORIAL_SELECT_LANGUAGE_INLINE_MODE);
      if (force) {
        Settings.instance().markTutorialAsShown(Settings.TUTORIAL_SELECT_LANGUAGE_INLINE_MODE);
      }
      checkSelectLanguageWarning(force);
    }
    if (UI.inUiThread()) { // FIXME remove this after reworking combineWith method
      invalidate();
    } else {
      postInvalidate();
    }
  }

  @Override
  public void onSizeChanged () {
    if (UI.inUiThread()) { // FIXME remove this after reworking combineWith method
      invalidate();
    } else {
      postInvalidate();
    }
  }

  @Override
  public void onInvalidateMedia (TGAvatars avatars) {
    performWithViews(view -> requestReactionsResources(view.getReactionAvatarsReceiver(), true));
  }

  @Override
  public final void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    if (id >= 0) {
      onChildFactorChanged(id, factor, fraction);
    } else {
      switch (id) {
        case ANIMATOR_REVOKE: {
          setHighlight(1f - factor);
          break;
        }
        case ANIMATOR_DISMISS: {
          setDismiss(factor);
          break;
        }
        case ANIMATOR_READY_LEFT: {
          if (this.quickLeftReadyFactor != factor) {
            this.quickLeftReadyFactor = factor;
            invalidate();
          }
          break;
        }
        case ANIMATOR_READY_RIGHT: {
          if (this.quickRightReadyFactor != factor) {
            this.quickRightReadyFactor = factor;
            invalidate();
          }
          break;
        }
        case ANIMATOR_QUICK_VERTICAL_LEFT: {
          if (this.leftActionVerticalFactor != factor) {
            this.leftActionVerticalFactor = factor;
            invalidate();
          }
          break;
        }
        case ANIMATOR_QUICK_VERTICAL_RIGHT: {
          if (this.rightActionVerticalFactor != factor) {
            this.rightActionVerticalFactor = factor;
            invalidate();
          }
          break;
        }
        case ANIMATOR_SELECT: {
          long messageId = callee.getLongValue();
          int intValue = callee.getIntValue();
          boolean hasGlobalEffect = (intValue & ANIMATION_FLAG_AFFECTS_CONTAINER) != 0;
          boolean ignoreSelf = (intValue & ANIMATION_FLAG_IGNORE_SELF) != 0;
          if (!ignoreSelf) {
            if ((intValue & ANIMATION_FLAG_IGNORE_CHILD) == 0) {
              onMessageSelectionChanged(messageId, factor, !hasGlobalEffect || this.selectionFactor == factor);
            }
            if (hasGlobalEffect) {
              setSelectionFactor(factor);
            }
          }
          if ((intValue & ANIMATION_FLAG_AFFECTS_SELECTABLE) != 0) {
            SelectableDelegate delegate = (SelectableDelegate) callee.getObjValue();
            if (delegate != null) {
              delegate.onSelectableFactorChanged(factor, callee);
            }
          }
          break;
        }
      }
    }
  }

  @Override
  public final void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    if (id >= 0) {
      onChildFactorChangeFinished(id, finalFactor, callee);
    }
  }

  protected void onChildFactorChanged (int id, float factor, float fraction) {
    // override
  }

  protected void onChildFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    // override
  }

  // Highlight

  // TGx101: jump highlight (user 2026-10-04): the bubble flashes lighter with a blue tint;
  // an album item reply flashes only that item (the row fill was invisible on dark themes)

  private long tgx101HighlightedChildId;

  // TGx101 (user 2026-10-08 19:56 «при переходе на цитату — подсвечивается только это слово и волна, всё сообщение не
  // нужно»): the quoted words of the message a quote-reply was tapped for
  protected @Nullable String tgx101QuoteText;
  protected int tgx101QuotePosition;

  private boolean tgx101QuoteSeen;

  public void tgx101SetHighlightedQuote (@Nullable String text, int position) {
    tgx101QuoteSeen = false;
    tgx101QuoteText = StringUtils.isEmpty(text) ? null : text;
    tgx101QuotePosition = position;
  }

  /** Draws the quoted words' highlight with its wave; false — this message can't (the whole-bubble flash is used) */
  protected boolean tgx101DrawQuoteHighlight (Canvas c, float factor, long elapsed) {
    return false;
  }

  private final java.util.ArrayList<android.graphics.RectF> tgx101QuoteRects = new java.util.ArrayList<>();

  // The jump (user 2026-12-25, variant 1 «их и наше»: «подсвечивается весь пузырь вместе с фоном, и потом весь этот фон
  // аккуратно сводится к цитате»): the row and the bubble light up as in the reference; with a quote the bubble's light
  // then folds into the quoted words while the row's goes out, and our thin frame stays round them till the end
  private static final long TGX101_JUMP_IN = 100L, TGX101_JUMP_HOLD = 420L, TGX101_JUMP_FOLD = 420L, TGX101_JUMP_RING = 220L;

  private long tgx101JumpElapsed () {
    if (tgx101WaveStart == 0) return 0; // not by a jump
    long now = android.os.SystemClock.uptimeMillis();
    if (tgx101WaveStart < 0) tgx101WaveStart = now; // counted from the first draw: the message may have been loaded off screen
    return now - tgx101WaveStart;
  }

  private static float tgx101JumpFold (long elapsed) {
    float t = MathUtils.clamp((elapsed - TGX101_JUMP_HOLD) / (float) TGX101_JUMP_FOLD);
    float r = 1f - t;
    return 1f - r * r * r;
  }

  /** the strength of the light over the whole row */
  private float tgx101JumpWash () {
    long elapsed = tgx101JumpElapsed();
    float wash = Math.min(1f, elapsed / (float) TGX101_JUMP_IN) * highlightFactor;
    return tgx101QuoteText != null ? wash * (1f - tgx101JumpFold(elapsed)) : wash;
  }

  private boolean tgx101JumpWashMoving () {
    long elapsed = tgx101JumpElapsed();
    return elapsed < TGX101_JUMP_IN || (tgx101QuoteText != null && elapsed < TGX101_JUMP_HOLD + TGX101_JUMP_FOLD);
  }

  private static Path tgx101JumpPath, tgx101JumpLine;
  private static Paint tgx101JumpPaint;

  /** the quoted words of {@code text} (the message's text or a caption): the bubble's light folds into them, a frame stays */
  protected final boolean tgx101DrawQuoteIn (Canvas c, @Nullable org.thunderdog.challegram.util.text.Text text, float factor, long elapsed) {
    String quote = tgx101QuoteText;
    String all = text != null ? text.getText() : null;
    if (all == null || quote == null) return false;
    int from = tgx101QuotePosition >= 0 && tgx101QuotePosition + quote.length() <= all.length() && all.startsWith(quote, tgx101QuotePosition) ? tgx101QuotePosition : all.indexOf(quote);
    if (from < 0) return false;
    tgx101QuoteRects.clear();
    text.tgx101RangeRects(from, from + quote.length(), tgx101QuoteRects);
    for (int i = tgx101QuoteRects.size() - 1; i > 0; i--) { // the pieces of one line (bold, links…) make one block
      RectF a = tgx101QuoteRects.get(i - 1), b = tgx101QuoteRects.get(i);
      if (Math.abs(a.top - b.top) < 2f) {
        a.union(b);
        tgx101QuoteRects.remove(i);
      }
    }
    if (tgx101QuoteRects.isEmpty()) return false;

    final boolean dark = Theme.isDark(), bubble = useBubbles() && useBubble();
    final float fold = tgx101JumpFold(elapsed), pad = Screen.dp(3f);
    final float left = bubble ? bubblePathRect.left : 0, right = bubble ? bubblePathRect.right : width;
    final float top = bubble ? bubblePathRect.top : findTopEdge(), bottom = bubble ? bubblePathRect.bottom : findBottomEdge();
    if (tgx101JumpPath == null) {
      tgx101JumpPath = new Path();
      tgx101JumpLine = new Path();
      tgx101JumpPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    }
    // each line goes from the bubble's full width, the first from its top and the last from its bottom: they never overlap
    boolean whole = true;
    tgx101JumpPath.reset();
    for (int i = 0, last = tgx101QuoteRects.size() - 1; i <= last; i++) {
      RectF to = tgx101QuoteRects.get(i);
      float lineTop = i == 0 ? MathUtils.fromTo(top, to.top - Screen.dp(1f), fold) : tgx101QuoteRects.get(i - 1).bottom;
      float lineBottom = i == last ? MathUtils.fromTo(bottom, to.bottom + Screen.dp(1f), fold) : to.bottom;
      tgx101JumpLine.reset();
      tgx101JumpLine.addRect(MathUtils.fromTo(left, to.left - pad, fold), lineTop, MathUtils.fromTo(right, to.right + pad, fold), lineBottom, Path.Direction.CW);
      if (i == 0 || Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT) {
        tgx101JumpPath.addPath(tgx101JumpLine);
        whole = i == 0;
      } else {
        tgx101JumpPath.op(tgx101JumpLine, Path.Op.UNION);
      }
    }
    tgx101JumpPaint.setPathEffect(new android.graphics.CornerPathEffect(MathUtils.fromTo(bubble ? Math.max(topLeftRadius, topRightRadius) : 0f, Screen.dp(5f), fold)));
    float in = Math.min(1f, elapsed / (float) TGX101_JUMP_IN) * factor;
    tgx101JumpPaint.setStyle(Paint.Style.FILL);
    tgx101JumpPaint.setColor(ColorUtils.alphaColor(in * (dark ? MathUtils.fromTo(.08f, .26f, fold) : MathUtils.fromTo(.03f, .18f, fold)), dark ? 0xff6fbcff : 0xff2f8ae0));
    c.drawPath(tgx101JumpPath, tgx101JumpPaint);
    float ring = MathUtils.clamp((elapsed - TGX101_JUMP_HOLD - TGX101_JUMP_FOLD * .6f) / (float) TGX101_JUMP_RING) * factor;
    if (ring > 0f && whole) {
      int accent = Theme.getColor(ColorId.textLink);
      tgx101JumpPaint.setStyle(Paint.Style.STROKE);
      tgx101JumpPaint.setStrokeWidth(Screen.dp(1.5f));
      tgx101JumpPaint.setColor(ColorUtils.alphaColor(ring, dark ? ColorUtils.fromToArgb(accent, 0xffffffff, .2f) : accent));
      c.drawPath(tgx101JumpPath, tgx101JumpPaint);
    }
    return true;
  }

  protected final long tgx101HighlightedChildId () {
    return highlightFactor > 0f ? tgx101HighlightedChildId : 0;
  }

  protected final float tgx101HighlightFactor () {
    return highlightFactor;
  }

  /** TGx101: the text the in-bubble selection works on (text, or a caption) — null when there is none */
  public @Nullable org.thunderdog.challegram.util.text.Text tgx101SelectableText () {
    return null;
  }

  /** TGx101: the message whose text / caption tgx101SelectableText() shows */
  public TdApi.Message tgx101SelectableMessage () {
    return getNewestMessage();
  }

  /** TGx101: the full text behind tgx101SelectableText() */
  public @Nullable TdApi.FormattedText tgx101SelectableFormatted () {
    return Td.textOrCaption(tgx101SelectableMessage().content);
  }

  /** TGx101: tgx101SelectableText() holds a transcription: it isn't in the message, so the server can't quote it */
  public boolean tgx101SelectableIsTranscription () {
    return false;
  }

  /** TGx101: what a jump centers on — the album item the reply was to, or the message without its date / padding */
  public int[] tgx101FocusBounds () {
    int[] item = tgx101HighlightedChildId != 0 ? tgx101ItemBounds(tgx101HighlightedChildId) : null;
    return item != null ? item : new int[] {findTopEdge(), findBottomEdge()};
  }

  public void tgx101SetHighlightedChild (long messageId) {
    // (vivo 21:16 «не подсвечивается пузырь с файлами»): a group of files took the item and drew nothing, then lit up whole;
    // (user 2026-12-30 recording «где тут выделение конкретного файла»): it draws the frame round the one file now
    tgx101HighlightedChildId = (this instanceof TGMessageMedia || this instanceof TGMessageFile) && combinedMessages != null && combinedMessages.size() > 1 && getMessage(messageId) != null ? messageId : 0;
  }

  /** TGx101: a light bluish wash over the bubble (or one album item), ~12 % lighter */
  private int tgx101FlashColor () {
    // dark themes: lighter + bluish; light themes: a visible blue tint (a white wash was invisible there, user 2026-10-04)
    boolean dark = Theme.isDark();
    // user 2026-10-04: a light blue tint visible on any theme (dark themes need more)
    return ColorUtils.alphaColor(highlightFactor * (dark ? .32f : .24f), dark ? ColorUtils.fromToArgb(0xff7fc4ff, Theme.getColor(ColorId.textLink), .3f) : ColorUtils.fromToArgb(0xff5fb3ff, Theme.getColor(ColorId.textLink), .4f));
  }

  // TGx101 «wave» (user 2026-10-04, variant В): two light-blue drops run from the bubble across the empty space to
  // the screen edge and melt (~0.9 s); text, photos and albums alike, nothing covers the message itself
  private static final long TGX101_WAVE_DURATION = 1000L;
  private long tgx101WaveStart;

  public void drawHighlight (View view, Canvas c) {
    if (highlightFactor == 0f || tgx101WaveStart == 0) return;
    if (tgx101HighlightedChildId == 0) { // the row's light: with bubbles it lies over everything, in draw()
      if (!useBubbles()) {
        float wash = tgx101JumpWash();
        if (wash > 0f) c.drawRect(0, findTopEdge(), view.getMeasuredWidth(), findBottomEdge(), Paints.fillingPaint(getSelectionColor(wash)));
        if (tgx101JumpWashMoving()) view.postInvalidateOnAnimation();
      }
      return;
    }
    if (useBubbles() && useBubble()) return; // an album item gets the outline drawn over it in draw()
    if (tgx101WaveStart < 0) {
      // the wave starts when the message is actually drawn — a message loaded off screen (a reply to a photo far
      // above, user 2026-10-05) had its wave over before it scrolled in, only the flash was left
      tgx101WaveStart = android.os.SystemClock.uptimeMillis();
    }
    long elapsed = android.os.SystemClock.uptimeMillis() - tgx101WaveStart;
    if (elapsed >= TGX101_WAVE_DURATION + 250) {
      return;
    }
    boolean toRight = !(useBubbles() && isOutgoingBubble());
    float top = useBubbles() ? bubblePathRect.top : findTopEdge();
    float bottom = useBubbles() ? bubblePathRect.bottom : findBottomEdge();
    if (bottom <= top) { top = findTopEdge(); bottom = findBottomEdge(); }
    float from = useBubbles() ? (toRight ? bubblePathRect.right : bubblePathRect.left) : Screen.dp(8f);
    float to = toRight ? view.getMeasuredWidth() - Screen.dp(6f) : Screen.dp(6f);
    // album: the wave runs at the level of the photo the reply was to (user 2026-10-05 17:29)
    int[] item = tgx101HighlightedChildId != 0 ? tgx101ItemBounds(tgx101HighlightedChildId) : null;
    if (item != null) { top = item[0]; bottom = item[1]; }
    float cy = (top + bottom) / 2f;
    float h = Math.min(Screen.dp(26f), Math.max(Screen.dp(12f), (bottom - top) * .45f));
    boolean dark = Theme.isDark();
    int base = dark ? 0xff6fbcff : 0xff2f8ae0;
    RectF r = Paints.getRectF();
    for (int i = 0; i < 2; i++) {
      float t = (elapsed - i * 160L) / (float) TGX101_WAVE_DURATION;
      if (t <= 0f || t >= 1f) continue;
      float ease = t * (2f - t) * .85f + t * .15f; // gentle ease-out, keeps moving to the edge
      float x = from + (to - from) * ease;
      float w = Screen.dp(i == 0 ? 34f : 22f) * (1f - t * .5f);
      float fade = 1f - t;
      float alpha = (i == 0 ? .6f : .36f) * fade * fade;
      float left = toRight ? x - w : x, right = toRight ? x : x + w;
      if (toRight ? right <= from : left >= from) continue;
      r.set(left, cy - h / 2f, right, cy + h / 2f);
      c.drawRoundRect(r, h / 2f, h / 2f, Paints.fillingPaint(ColorUtils.alphaColor(alpha, base)));
    }
    view.postInvalidateOnAnimation();
  }

  /** Vertical bounds of an album item, in view coordinates; overridden by media messages */
  protected @androidx.annotation.Nullable int[] tgx101ItemBounds (long messageId) {
    return null;
  }

  /** For the album item flash */
  protected final int tgx101ItemFlashColor () {
    return tgx101FlashColor();
  }

  private static Paint tgx101OutlinePaint;
  private long tgx101OutlineAt; // when the frame first showed, 0 — not yet (its breath counts from it)

  /** TGx101: the jump's outline — the accent (lighter in a dark theme), 2 dp, fading with the highlight */
  protected final Paint tgx101OutlinePaint () {
    if (tgx101OutlinePaint == null) {
      tgx101OutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
      tgx101OutlinePaint.setStyle(Paint.Style.STROKE);
    }
    boolean dark = Theme.isDark();
    int accent = dark ? ColorUtils.fromToArgb(Theme.getColor(ColorId.textLink), 0xffffffff, .2f) : Theme.getColor(ColorId.textLink);
    // (user 2026-11-17 «убери дыхание: просто плавное появление и такое же плавное исчезание»): the frame comes in over
    // 0.7 s and goes in 0.7 s on the same curve (the highlight's own fade), 2 dp, steady in between
    long now = android.os.SystemClock.uptimeMillis();
    if (tgx101OutlineAt <= 0) tgx101OutlineAt = now;
    float t = Math.min(1f, (now - tgx101OutlineAt) / (float) TGX101_OUTLINE_IN);
    float in = 1f - (1f - t) * (1f - t); // decelerating, as the fade out
    tgx101OutlinePaint.setStrokeWidth(Screen.dp(2f));
    tgx101OutlinePaint.setColor(ColorUtils.alphaColor(in * highlightFactor, accent));
    return tgx101OutlinePaint;
  }

  private static final long TGX101_OUTLINE_IN = 700L;

  /** a photo or a video draws the jump's highlight inside its own picture (user 2026-11-25, mockup variant А) */
  protected boolean tgx101OutlineInsideMedia () {
    return false;
  }

  /** the jump's highlight is on, and not the quoted words' own */
  protected final boolean tgx101JumpHighlightOn () {
    return highlightFactor != 0f && tgx101QuoteText == null;
  }

  /** the frame is still coming in: one more frame is wanted */
  protected final boolean tgx101OutlineAppearing () {
    return tgx101OutlineAt <= 0 || android.os.SystemClock.uptimeMillis() - tgx101OutlineAt < TGX101_OUTLINE_IN;
  }

  public void highlight (boolean revoke) {
    cancelHighlightRevoke();
    tgx101WaveStart = -1; // set on the first draw
    tgx101OutlineAt = 0;
    setHighlight(1f);
    if (revoke) {
      revokeHighlight();
    }
  }

  private void setHighlight (float highlight) {
    if (this.highlightFactor != highlight) {
      this.highlightFactor = highlight;
      invalidateParentOrSelf(false);
    }
  }

  private @Nullable String highlightedText = null;
  private final Highlight.Pool searchResultsHighlightPool = new Highlight.Pool();

  private void setHighlightedText (@Nullable String text) {
    if (!StringUtils.equalsOrBothEmpty(text, highlightedText)) {
      searchResultsHighlightPool.clear();
      this.highlightedText = text;
      onUpdateHighlightedText();
      invalidate();
    }
  }

  protected final @Nullable Highlight getHighlightedText (int key, String in) {
    Highlight highlight = Highlight.valueOf(in, highlightedText);
    if (highlight == null) return null;

    highlight.setCustomColorSet(getSearchHighlightColorSet());
    int mostRelevantKey = searchResultsHighlightPool.getMostRelevantHighlightKey();
    searchResultsHighlightPool.add(key, highlight);
    if (mostRelevantKey != Highlight.Pool.KEY_NONE && mostRelevantKey != searchResultsHighlightPool.getMostRelevantHighlightKey()) {
      UI.post(this::onUpdateHighlightedText);
      android.util.Log.i("HIGHLIGHT", "UPDATE");
    }

    return searchResultsHighlightPool.isMostRelevant(key) ? highlight : null;
  }

  public void checkHighlightedText () {
    if (messagesController().isMessageFound(getMessage(getSmallestId()))) {
      setHighlightedText(manager.controller().getLastMessageSearchQuery());
    } else {
      setHighlightedText(null);
    }
  }

  // Override
  protected void onUpdateHighlightedText () {

  }

  private FactorAnimator revokeAnimator;
  private static final int ANIMATOR_REVOKE = -1;

  private void cancelHighlightRevoke () {
    if (revokeAnimator != null) {
      revokeAnimator.cancel();
      revokeAnimator = null;
    }
  }

  public void revokeHighlight () {
    if (revokeAnimator != null && revokeAnimator.isAnimating()) {
      return;
    }
    if (revokeAnimator == null) {
      revokeAnimator = new FactorAnimator(ANIMATOR_REVOKE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 700l, 0f); // TGx101: 400 → 700 ms
      revokeAnimator.setStartDelay(2500l); // TGx101 (user 2026-11-17 «чуть продли время», then «2,5 секунды ок»): 2 → 2.5 s
    } else {
      revokeAnimator.forceFactor(0f);
    }
    // the quoted words' frame shows only after the fold: with the phone's animations sped up it went out at once
    float speed = tgx101QuoteText != null ? U.getAnimationScale(manager.controller().context()) : 1f;
    revokeAnimator.setStartDelay(speed > 0f && speed < 1f ? (long) (2500L / speed) : 2500L);
    revokeAnimator.animateTo(1f);
  }

  // Translation

  private float translationOption;
  private float translation;
  private float dismissFactor;

  public void resetTransformState () {
    if (highlightFactor == 1f) {
      revokeHighlight();
    }
  }

  public float getTranslation () {
    return translation;
  }

  public boolean canSwipe () {
    return ((flags & FLAG_IGNORE_SWIPE) == 0);
  }

  public void normalizeTranslation (final View view, @Nullable final Runnable after, final boolean needDelay) {
    if (translation == 0f) {
      return;
    }

    if (after != null && ((flags & FLAG_READY_QUICK_RIGHT) == 0) && (flags & FLAG_READY_QUICK_LEFT) == 0) {
      vibrate();
    }

    if (!needDelay) {
      U.run(after);
    }
    if (quickLeftReadyAnimator != null) {
      quickLeftReadyAnimator.cancel();
    }
    if (quickRightReadyAnimator != null) {
      quickRightReadyAnimator.cancel();
    }
    if (leftActionVerticalAnimator != null) {
      leftActionVerticalAnimator.cancel();
    }
    if (rightActionVerticalAnimator != null) {
      rightActionVerticalAnimator.cancel();
    }

    final boolean[] status = needDelay && after != null ? new boolean[1] : null;
    final float fromTranslation = translation;
    final float fromTranslationOption = translationOption;
    final float fromReplyReadyFactor = quickRightReadyFactor;
    final float fromShareReadyFactor = quickLeftReadyFactor;
    flags |= FLAG_IGNORE_SWIPE;
    FactorAnimator animator = new FactorAnimator(0, new FactorAnimator.Target() {
      @Override
      public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
        if (needDelay && fraction >= .85f && after != null && !status[0]) {
          status[0] = true;
          U.run(after);
        }
        setReadyFactor(false, fromReplyReadyFactor * (1f - factor), false, true);
        setReadyFactor(true, fromShareReadyFactor * (1f - factor), false, true);
        translate(fromTranslation * (1f - factor), fromTranslationOption, false);
        if (view instanceof MessageViewGroup) {
          ((MessageViewGroup) view).setSwipeTranslation(translation);
        }
      }

      @Override
      public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
        setQuickActionVerticalFactor(false, 0f, false, true);
        setQuickActionVerticalFactor(true, 0f, false, true);
        translate(0f, 0f, false);
        flags &= ~FLAG_IGNORE_SWIPE;
        /*if (needDelay) {
          U.run(after);
        }*/
      }
    }, TGX101_SWIPE_BACK_CURVE, 300L); // TGx101 (user 2026-11-30 «мягче»; recording: ours came back in ~7 frames speeding up, the reference glides in ~13): longer, slowing down from the start
    animator.animateTo(1f);
  }

  private static final android.view.animation.Interpolator TGX101_SWIPE_BACK_CURVE = new android.view.animation.DecelerateInterpolator(1.4f);
  private static final float BUBBLE_MOVE_MAX = 64f;
  public static final float BUBBLE_MOVE_THRESHOLD = 42f;
  public static final float QUICK_ACTION_VERTICAL_SWIPE_SIZE = 80f;

  private static final int ANIMATOR_READY_LEFT = -4;
  private static final int ANIMATOR_READY_RIGHT = -5;
  private static final int ANIMATOR_QUICK_VERTICAL_LEFT = -6;
  private static final int ANIMATOR_QUICK_VERTICAL_RIGHT = -7;

  public void vibrate () {
    // TGx101 (user 2026-10-12): the swipe-reply threshold, a quick action and a set reaction — through the motor itself
    org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.CLICK);
  }

  private float quickRightReadyFactor, quickLeftReadyFactor;
  private FactorAnimator quickRightReadyAnimator, quickLeftReadyAnimator;

  private float leftActionVerticalFactor, rightActionVerticalFactor;
  private FactorAnimator leftActionVerticalAnimator, rightActionVerticalAnimator;

  private void setQuickActionVerticalFactor (boolean isLeft, float factor, boolean animated, boolean invalidate) {
    FactorAnimator verticalAnimator = isLeft ? leftActionVerticalAnimator : rightActionVerticalAnimator;
    float verticalFactor = isLeft ? leftActionVerticalFactor : rightActionVerticalFactor;
    if (animated) {
      if (verticalAnimator == null) {
        if (verticalFactor == factor) {
          return;
        }
        verticalAnimator = new FactorAnimator(isLeft ? ANIMATOR_QUICK_VERTICAL_LEFT : ANIMATOR_QUICK_VERTICAL_RIGHT, this, AnimatorUtils.DECELERATE_INTERPOLATOR, useBubbles() ? 110L : 220L, verticalFactor);
        if (isLeft) {
          leftActionVerticalAnimator = verticalAnimator;
        } else {
          rightActionVerticalAnimator = verticalAnimator;
        }
      }
      if (verticalAnimator.getToFactor() == factor) {
        return;
      }
      verticalAnimator.animateTo(factor);
      vibrate();
    } else {
      if (verticalAnimator != null) {
        verticalAnimator.forceFactor(factor);
      }
      if (verticalFactor != factor) {
        if (isLeft) {
          leftActionVerticalFactor = factor;
        } else {
          rightActionVerticalFactor = factor;
        }
        if (invalidate) {
          invalidate();
        }
      }
    }
  }

  private void setReadyFactor (boolean isLeft, float factor, boolean animated, boolean invalidate) {
    FactorAnimator readyAnimator = isLeft ? quickLeftReadyAnimator : quickRightReadyAnimator;
    float readyFactor = isLeft ? quickLeftReadyFactor : quickRightReadyFactor;
    if (animated) {
      if (readyAnimator == null) {
        if (readyFactor == factor) {
          return;
        }
        readyAnimator = new FactorAnimator(isLeft ? ANIMATOR_READY_LEFT : ANIMATOR_READY_RIGHT, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 110l, readyFactor);
        if (isLeft) {
          quickLeftReadyAnimator = readyAnimator;
        } else {
          quickRightReadyAnimator = readyAnimator;
        }
      }
      readyAnimator.animateTo(factor);
    } else {
      if (readyAnimator != null) {
        readyAnimator.forceFactor(factor);
      }
      if (readyFactor != factor) {
        if (isLeft) {
          this.quickLeftReadyFactor = factor;
        } else {
          this.quickRightReadyFactor = factor;
        }
        if (invalidate) {
          invalidate();
        }
      }
    }
  }

  public void translate (float dx, float verticalPosition, boolean bySwipe) {
    if (bySwipe && ((flags & FLAG_IGNORE_SWIPE) != 0)) {
      return;
    }

    boolean useBubbles = useBubbles();

    if (useBubbles) {
      int bound = Screen.dp(BUBBLE_MOVE_MAX);
      if (bySwipe) {
        // TGx101 (user 2026-11-30, «мягче»): the finger as it is up to the reply threshold, then a soft rubber band to the
        // bound instead of a hard stop
        float thr = Screen.dp(BUBBLE_MOVE_THRESHOLD), a = Math.abs(dx);
        if (a > thr) {
          float room = bound - thr;
          a = thr + room * (1f - (float) Math.exp(-(a - thr) / room));
          dx = Math.signum(dx) * a;
        }
      }
      dx = Math.max(-bound, Math.min(bound, dx));
    }

    if (translation == dx && translationOption == verticalPosition) {
      return;
    }

    translation = dx;
    context().reactionsOverlayManager().invalidate();
    translationOption = verticalPosition;
    if (translation == 0f) {
      translationOption = 0f;
      setQuickActionVerticalFactor(true, 0, false, true);
      setQuickActionVerticalFactor(false, 0, false, true);
    } else {
      setQuickActionVerticalFactor(dx >= 0, Math.round(translationOption), true, true);
    }

    if (useBubbles) {
      if (dx >= 0) {
        flags &= ~FLAG_READY_QUICK_RIGHT;
        setReadyFactor(false, 0f, false, false);
      }
      if (dx <= 0) {
        flags &= ~FLAG_READY_QUICK_LEFT;
        setReadyFactor(true, 0f, false, false);
      }
      int threshold = Screen.dp(BUBBLE_MOVE_THRESHOLD);
      if (dx >= threshold && (flags & FLAG_READY_QUICK_LEFT) == 0) {
        flags |= FLAG_READY_QUICK_LEFT;
        vibrate();
        setReadyFactor(true, 1f, true, true);
      } else if (dx <= -threshold && (flags & FLAG_READY_QUICK_RIGHT) == 0) {
        flags |= FLAG_READY_QUICK_RIGHT;
        vibrate();
        setReadyFactor(false, 1f, true, true);
      }
    }

    invalidate(true);
  }

  public float getQuickActionVerticalFactor (boolean isLeft) {
    return (isLeft ? leftActionVerticalFactor : rightActionVerticalFactor) + getQuickDefaultPosition(isLeft);
  }

  public void drawTranslate (View view, Canvas c) {
    float x;
    int quickColor;
    if (translation == 0f) {
      int alpha = (int) (255f * Math.abs(dismissFactor));
      x = Math.signum(dismissFactor) * view.getMeasuredWidth();
      quickColor = ColorUtils.color(alpha, Theme.chatQuickActionColor());
      mQuickText.setAlpha(alpha);
    } else {
      x = this.translation;
      quickColor = Theme.chatQuickActionColor();
      mQuickText.setAlpha(255);
    }

    boolean isLeft = x > 0;
    ArrayList<SwipeQuickAction> actions = isLeft ? getLeftQuickReactions() : getRightQuickReactions();
    float verticalFactor = getQuickActionVerticalFactor(isLeft);
    float readyFactor = isLeft ? quickLeftReadyFactor : quickRightReadyFactor;

    if (useBubbles()) {
      if (translation == 0f) {
        return;
      }

      int height = bottomContentEdge - topContentEdge;
      float shrinkFactor = 0.5f; // 1f - MathUtils.clamp( ((float)(height - Screen.dp(40))) / Screen.dp(75));
      int shrinkSize = (int) (Screen.dp(8) * shrinkFactor);
      int offset = Screen.dp(32) - shrinkSize;
      int positionOffset = -(int) (verticalFactor * offset);

      int centerY = topContentEdge + (bottomContentEdge - topContentEdge) / 2;
      if (!isLeft && Settings.instance().tgx101SwipeActions()) {
        // TGx101 (user 2026-10-06): the column stands under the finger, «Reply» at the point the swipe started
        centerY = (int) MathUtils.clamp(mInitialTouchY, topContentEdge, bottomContentEdge);
      }
      int startY = centerY + positionOffset;
      float cx = translation > 0f ? translation / 2 : view.getMeasuredWidth() + translation / 2;
      for (int a = 0; a < actions.size(); a++) {
        SwipeQuickAction action = actions.get(a);
        float positionFactor = getTranslatePositionFactor(isLeft, a);
        float cy = startY + offset * a;
        float closenessToBorder = 1f - MathUtils.clamp(Math.min(cy - topContentEdge, bottomContentEdge - cy) / Screen.dp(12));
        float maxAlpha = Math.max(positionFactor, 1f - closenessToBorder);
        // TGx101 (user 2026-10-06): at most 5 icons at a time — the picked one and two on each side, the rest fade in
        // as the finger moves to them
        float distance = Math.abs(verticalFactor - a);
        if (distance > 3f) continue;
        if (distance > 2f) maxAlpha *= 3f - distance;
        float ncx = cx + shrinkSize * (1f - positionFactor);
        Drawable icon = (!action.isQuickReaction || nextSetReactionAnimation == null) ? action.icon : null;
        drawTranslateRound(c, ncx, cy, readyFactor, maxAlpha, positionFactor, icon);
      }
      return;
    }

    int startY, endY;
    if (useBubbles()) {
      startY = topContentEdge;
      endY = bottomContentEdge;
    } else {
      startY = getHeaderPadding() - xHeaderPadding;
      endY = findBottomEdge();
    }
    final int height = endY - startY;
    boolean rtl = Lang.rtl();
    float textWidth;
    if (rtl != (x > 0)) {
      textWidth = xQuickShareWidth;
    } else {
      textWidth = xQuickReplyWidth;
    }

    int positionOffset = -(int) (verticalFactor * height);
    final int restoreToCount = Views.save(c);
    c.clipRect(0, startY, view.getMeasuredWidth(), endY);
    for (int a = 0; a < actions.size(); a++) {
      SwipeQuickAction action = actions.get(a);
      float positionFactor = getTranslatePositionFactor(x > 0, a);
      Drawable icon = (!action.isQuickReaction || nextSetReactionAnimation == null) ? action.icon : null;
      drawTranslateRect(c,
        x, startY + positionOffset + height * a,
        view.getMeasuredWidth(), height, positionFactor,
        quickColor, icon, action.text, (int) textWidth,
        height > Screen.dp(256) ? (int) (mInitialTouchY - getHeaderPadding() + xHeaderPadding) : (height / 2)
      );
    }
    Views.restore(c, restoreToCount);
  }

  private float getTranslatePositionFactor (boolean isLeft, int position) {
    return (1f - (MathUtils.clamp(Math.abs(getQuickActionVerticalFactor(isLeft) - position))));
  }

  private void drawTranslateRound (Canvas c, float cx, float cy, float readyFactor, float maxAlpha, float positionFactor, Drawable icon) {
    float threshold = Screen.dp(BUBBLE_MOVE_THRESHOLD);

    float alpha = Math.min(MathUtils.clamp(Math.min(Math.abs(translation / threshold), .6f + 4f * positionFactor)) * readyFactor, maxAlpha);
    float scale = (.6f + .4f * Math.min(readyFactor, positionFactor));
    if (alpha == 0f) {
      return;
    }

    float darkFactor = Theme.getDarkFactor() * (1f - manager.controller().wallpaper().getBackgroundTransparency());
    float radius = Screen.dp(16f) * scale;
    float radius2 = Screen.dp(15.5f) * scale;

    if (darkFactor > 0f) {
      c.drawCircle(cx, cy, radius, Paints.getProgressPaint(ColorUtils.alphaColor(alpha * darkFactor, Theme.headerColor()), Screen.dp(1f)));
    }
    c.drawCircle(cx, cy, radius, Paints.strokeSmallPaint(ColorUtils.alphaColor(alpha * 0.05f, getBubbleButtonTextColor())));
    c.drawCircle(cx, cy, radius2, Paints.fillingPaint(ColorUtils.alphaColor(alpha, getBubbleButtonBackgroundColor())));

    if (icon != null) {
      final int restoreToCount = Views.save(c);
      c.scale((Lang.rtl() ? -.8f : .8f) * scale, .8f * scale, cx, cy);
      icon.setAlpha((int) (alpha * 255));
      Paint paint = Paints.getInlineBubbleIconPaint(ColorUtils.alphaColor(alpha, getBubbleButtonTextColor()));
      Drawables.draw(c, icon, cx - icon.getMinimumWidth() / 2f, cy - icon.getMinimumHeight() / 2f, paint);
      Views.restore(c, restoreToCount);
    }
  }

  private void drawTranslateRect (Canvas c, float x, float y, int width, int height, float positionFactor, int quickColor, Drawable icon, String text, int textWidth, int textY) {
    final Paint iconPaint = Paints.getInlineBubbleIconPaint(
      ColorUtils.alphaColor((float) mQuickText.getAlpha() / 255f,
      Theme.getColor(ColorId.messageSwipeContent)));

    final int iconWidth = icon != null ? icon.getMinimumWidth() : 0;
    final int iconHeight = icon != null ? icon.getMinimumHeight() : 0;

    final int check = Screen.dp(12f) + iconHeight;
    final float iconX, textX;
    final int cy = (int) (y + (int) ((float) height * .5f));
    final boolean rtl = Lang.rtl();

    if (x > 0) {
      c.drawRect(0, y, x, y + height, Paints.fillingPaint(ColorUtils.alphaColor(positionFactor, quickColor)));
      iconX = x - xQuickPadding - iconWidth;
      textX = iconX - xQuickTextPadding - textWidth;
    } else {
      int endX = width;
      c.drawRect(endX + x, y, endX, y + height, Paints.fillingPaint(ColorUtils.alphaColor(positionFactor, quickColor)));
      iconX = endX + x + xQuickPadding;
      textX = iconX + iconWidth + textWidth;
    }
    if (check > height) {
      c.save();
      float scale = (float) height / (float) check;
      c.scale(scale, scale, iconX, cy);
    }
    if (rtl) {
      c.save();
      c.scale(-1f, 1f, iconX + iconWidth / 2f, cy);
    }
    if (icon != null) {
      icon.setAlpha(255);
      Drawables.draw(c, icon, iconX, y + textY - (int) ((float) iconHeight * .5f) + Screen.dp((x > 0) ? 0f : 0.5f), iconPaint);
    }
    if (rtl) {
      c.restore();
    }
    c.drawText(text, textX, y + textY + xQuickTextOffset, mQuickText);
    if (check > height) {
      c.restore();
    }
  }

  public void setDismiss (float dismiss) {
    if (this.dismissFactor != dismiss) {
      this.dismissFactor = dismiss;
      if (dismiss == 0f) {
        translationOption = 0f;
        setQuickActionVerticalFactor(true, 0f, false, true);
        setQuickActionVerticalFactor(false, 0f, false, true);
      }
      invalidateParentOrSelf(true);
    }
  }

  private static final int ANIMATOR_DISMISS = -2;
  private FactorAnimator dismissAnimator;

  private void animateDismiss (float startFactor, float toFactor) {
    if (dismissAnimator != null) {
      dismissAnimator.forceFactor(startFactor);
    }
    setDismiss(startFactor);
    if (dismissAnimator == null) {
      if (dismissFactor == toFactor) {
        return;
      }
      dismissAnimator = new FactorAnimator(ANIMATOR_DISMISS, this, AnimatorUtils.DECELERATE_INTERPOLATOR, MessagesRecyclerView.ITEM_ANIMATOR_DURATION + 60L, this.dismissFactor);
    } else if (!dismissAnimator.isAnimating() && dismissFactor == toFactor) {
      return;
    }
    dismissAnimator.animateTo(toFactor);
  }

  public float getDismiss () {
    return dismissFactor;
  }

  public int currentActualHeight () {
    return height - getHeaderPadding() + (useBubbles() ? 0 : xHeaderPadding);
  }

  public void completeTranslation () {
    float startDismiss = Math.signum(translation);
    translation = 0f;
    swipeHelper.reset();

    animateDismiss(startDismiss, 0f);
  }

  private static class SelectionInfo {
    int startY;
    float pivotX, pivotY;
    float diffX, diffY;
    float expectedRadius;

    public SelectionInfo (int startY, float pivotX, float pivotY, float diffX, float diffY, float radius) {
      this.startY = startY;
      this.pivotX = pivotX;
      this.pivotY = pivotY;
      this.diffX = diffX;
      this.diffY = diffY;
      this.expectedRadius = radius;
    }
  }

  // Chat events

  private TdApiExt.MessageChatEvent event;
  private long eventMessageId;

  protected final TGMessage setIsEventLog (TdApiExt.MessageChatEvent event, long messageId) {
    flags |= FLAG_EVENT_LOG;
    this.event = event;
    this.time = genTime();
    setDate(genDate());
    return this;
  }

  private boolean needHideEventDate () {
    //noinspection WrongConstant
    return (event != null && event.hideDate) || (msg.content.getConstructor() == TdApiExt.MessageChatEvent.CONSTRUCTOR && ((TdApiExt.MessageChatEvent) msg.content).hideDate);
  }

  public final boolean isEventLog () {
    //noinspection WrongConstant
    return (flags & FLAG_EVENT_LOG) != 0 || msg.content.getConstructor() == TdApiExt.MessageChatEvent.CONSTRUCTOR;
  }

  public final boolean isThreadHeader () {
    return BitwiseUtils.hasFlag(flags, MESSAGE_FLAG_IS_THREAD_HEADER);
  }

  protected String footerTitle;
  protected TextWrapper footerText;

  protected boolean hasFooter () {
    return footerTitle != null && footerText != null;
  }

  public void setFooter (String title, String text, TdApi.TextEntity[] entities) {
    this.footerTitle = title;

    final TextWrapper footerWrapper = new TextWrapper(text, getSmallerTextStyleProvider(), getTextColorSet())
      .setEntities(TextEntity.valueOf(tdlib, text, entities, openParameters()), (wrapper, text1, specificMedia) -> {
        if (footerText == wrapper) {
          performWithViews(view -> {
            view.invalidateFooterTextMediaReceiver(this, text1, specificMedia);
          });
        }
      })
      .setClickCallback(clickCallback());
    if (useBubbles()) {
      footerWrapper.addTextFlags(Text.FLAG_ADJUST_TO_CURRENT_WIDTH);
    }
    if (Config.USE_NONSTRICT_TEXT_ALWAYS || !useBubbles()) {
      footerWrapper.addTextFlags(Text.FLAG_BOUNDS_NOT_STRICT);
    }
    footerWrapper.setViewProvider(currentViews);

    this.footerText = footerWrapper;
  }

  protected final int getFooterTop () {
    return pContentY + getContentHeight() + getFooterPaddingTop();
  }

  protected final int getFooterHeight () {
    return Screen.dp(22f) + footerText.getHeight() + Screen.dp(2f);
  }

  protected final int getFooterWidth () {
    return Math.max(trimmedFooterTitleWidth, footerText.getWidth()) + Screen.dp(10f);
  }

  protected int getFooterPaddingTop () {
    return Screen.dp(4f);
  }

  protected int getFooterPaddingBottom () {
    return Screen.dp(2f);
  }

  private String trimmedFooterTitle;
  private int trimmedFooterTitleWidth;

  private void buildFooter () {
    if (!hasFooter()) {
      return;
    }

    int paddingLeft = Screen.dp(10f);
    int maxWidth = allowMessageHorizontalExtend() ? pRealContentMaxWidth : getContentWidth();
    maxWidth -= paddingLeft;
    if (useBubbles()) {
      maxWidth -= xBubblePadding + xBubblePaddingSmall;
    } else {
      maxWidth -= Screen.dp(8f);
    }

    footerText.prepare(maxWidth);

    TextPaint textPaint = getSmallerTextStyleProvider().getBoldPaint();
    trimmedFooterTitle = TextUtils.ellipsize(footerTitle, textPaint, maxWidth, TextUtils.TruncateAt.END).toString();
    trimmedFooterTitleWidth = (int) U.measureText(footerTitle, textPaint);
  }

  // Color Sets

  private TextColorSet pick (TextColorSets.Regular regular, TextColorSets.BubbleOut bubbleOut, TextColorSets.BubbleIn bubbleIn) {
    return useBubbles() ? (isOutgoingBubble() ? bubbleOut : bubbleIn) : regular;
  }

  public final TextColorSet getDecentColorSet () {
    return pick(TextColorSets.Regular.LIGHT, TextColorSets.BubbleOut.LIGHT, TextColorSets.BubbleIn.LIGHT);
  }

  @Nullable
  public final TdlibAccentColor getContentAccentColor () {
    if (true) {
      return null;
    }
    if (needColoredNames()) {
      if (fAuthorNameAccentColor != null) {
        return fAuthorNameAccentColor;
      } else if (forwardInfo != null) {
        return forwardInfo.getAuthorAccentColor();
      }
      if (hAuthorAccentColor != null) {
        return hAuthorAccentColor;
      } else {
        return forceForwardOrImportInfo() ? forwardInfo.getAuthorAccentColor() : sender.getAccentColor();
      }
    }
    return null;
  }

  public final TextColorSet overrideWithAccent (TextColorSet colorSet, boolean onlyClickable) {
    TdlibAccentColor accentColor = getContentAccentColor();
    if (accentColor != null) {
      return new TextColorSetOverride(colorSet) {
        @Override
        public int defaultTextColor () {
          return onlyClickable ? super.defaultTextColor() : accentColor.getNameColor();
        }

        @Override
        public int clickableTextColor (boolean isPressed) {
          return accentColor.getNameColor();
        }

        @Override
        public int backgroundColor (boolean isPressed) {
          return isPressed ? ColorUtils.alphaColor(.2f, accentColor.getNameColor()) : super.backgroundColor(false);
        }

        @Override
        public int backgroundColorId (boolean isPressed) {
          long complexColor = accentColor.getNameComplexColor();
          return Theme.extractColorValue(complexColor);
        }
      };
    }
    return colorSet;
  }

  public final TextColorSet getLinkColorSet () {
    return overrideWithAccent(
      pick(TextColorSets.Regular.LINK, TextColorSets.BubbleOut.LINK, TextColorSets.BubbleIn.LINK),
      false
    );
  }

  public final TextColorSet getTextColorSet () {
    return overrideWithAccent(
      pick(TextColorSets.Regular.NORMAL, TextColorSets.BubbleOut.NORMAL, TextColorSets.BubbleIn.NORMAL),
      true
    );
  }

  public final TextColorSet getChatAuthorColorSet () {
    return overrideWithAccent(
      pick(TextColorSets.Regular.MESSAGE_AUTHOR, TextColorSets.BubbleOut.MESSAGE_AUTHOR, TextColorSets.BubbleIn.MESSAGE_AUTHOR),
      false
    );
  }

  /** TGx101: the status by the author's name is of the name's colour, quieter than the name itself, as in the reference */
  private static TextColorSet tgx101StatusColors (TextColorSet name) {
    return new TextColorSetOverride(name) {
      @Override
      public long mediaTextComplexColor () {
        long color = super.mediaTextComplexColor();
        int value = Theme.extractColorValue(color);
        return Theme.newComplexColor(false, ColorUtils.alphaColor(.45f, Theme.isColorId(color) ? Theme.getColor(value) : value));
      }
    };
  }

  public final TextColorSet getChatAuthorPsaColorSet () {
    return pick(TextColorSets.Regular.MESSAGE_AUTHOR_PSA, TextColorSets.BubbleOut.MESSAGE_AUTHOR_PSA, TextColorSets.BubbleIn.MESSAGE_AUTHOR_PSA);
  }

  public final TextColorSet getSearchHighlightColorSet () {
    return pick(TextColorSets.Regular.MESSAGE_SEARCH_HIGHLIGHT, TextColorSets.BubbleOut.MESSAGE_SEARCH_HIGHLIGHT, TextColorSets.BubbleIn.MESSAGE_SEARCH_HIGHLIGHT);
  }

  // Colors

  public final @ColorInt int getContentBackgroundColor () {
    if (useBubbles()) {
      return Theme.getColor(isOutgoingBubble() ? ColorId.bubbleOut_background : ColorId.bubbleIn_background);
    } else {
      return ColorUtils.compositeColor(Theme.getColor(ColorId.chatBackground), getSelectionColor(selectionFactor));
    }
  }

  public final @PorterDuffColorId int getDecentColorId (@ColorId int defaultColorId) {
    return useBubbles() ? (isOutgoingBubble() ? ColorId.bubbleOut_time : ColorId.bubbleIn_time) : defaultColorId;
  }

  public final @ColorId int getProgressColorId () {
    return useBubbles() ? (isOutgoingBubble() ? ColorId.bubbleOut_progress : ColorId.bubbleIn_progress) : ColorId.progress;
  }

  public final int getProgressColor () {
    return Theme.getColor(getProgressColorId());
  }

  public final @ColorId int getDecentColorId () {
    return getDecentColorId(ColorId.textLight);
  }

  public final @ColorId int getSeparatorColorId () {
    return useBubbles() ? (isOutgoingBubble() ? ColorId.bubbleOut_separator : ColorId.bubbleIn_separator) : ColorId.separator;
  }

  public final @ColorId int getPressColorId () {
    return useBubbles() ? (isOutgoingBubble() ? ColorId.bubbleOut_pressed : ColorId.bubbleIn_pressed) : ColorId.messageSelection;
  }

  public final @PorterDuffColorId int getDecentIconColorId () {
    return getDecentColorId(ColorId.iconLight);
  }

  public final @ColorInt int getDecentColor () {
    return Theme.getColor(getDecentColorId());
  }

  public final @ColorInt int getSeparatorColor () {
    return Theme.getColor(getSeparatorColorId());
  }

  public final @ColorInt int getDecentIconColor () {
    return Theme.getColor(getDecentIconColorId());
  }

  public final Paint getDecentIconPaint () {
    return useBubbles() ? (isOutgoingBubble() ? Paints.getBubbleOutTimePaint() : Paints.getBubbleInTimePaint()) : Paints.getIconLightPorterDuffPaint();
  }

  public final int getTextColor () {
    return Theme.getColor(useBubbles() ? (isOutgoingBubble() ? ColorId.bubbleOut_text : ColorId.bubbleIn_text) : ColorId.text);
  }

  public final int getOutlineColor () {
    return Theme.getColor(useBubbles() ? (isOutgoingBubble() ? ColorId.bubbleOut_outline : ColorId.bubbleIn_outline) : ColorId.separator);
  }

  public final int getTextLinkColor () {
    return Theme.getColor(useBubbles() ? (isOutgoingBubble() ? ColorId.bubbleOut_textLink : ColorId.bubbleIn_textLink) : ColorId.textLink);
  }

  public final int getTextLinkHighlightColor () {
    return Theme.getColor(useBubbles() ? (isOutgoingBubble() ? ColorId.bubbleOut_textLinkPressHighlight : ColorId.bubbleIn_textLinkPressHighlight) : ColorId.textLinkPressHighlight);
  }

  protected final int getTextTopOffset () {
    return (!needHeader() || !needName()) && (!useForward() || ((flags & FLAG_SELF_CHAT) != 0 && !isOutgoing())) && replyData == null ? 0 : -Screen.dp(useBubbles() ? 4f : 2f);
  }

  protected final int getVerticalLineColor () {
    if (isOutgoingBubble()) {
      return Theme.getColor(ColorId.bubbleOut_chatVerticalLine);
    }
    TdlibAccentColor accentColor = getContentAccentColor();
    if (accentColor != null) {
      return accentColor.getVerticalLineColor();
    }
    return Theme.getColor(ColorId.messageVerticalLine);
  }

  protected final int getVerticalLineContentColor () {
    return Theme.getColor(isOutgoingBubble() ? ColorId.bubbleOut_chatNeutralFillingContent : ColorId.messageNeutralFillingContent);
  }

  protected final int getCorrectLineColor (boolean isPersonal) {
    return Theme.getColor(
            isPersonal ?
            isOutgoingBubble() ? ColorId.bubbleOut_chatCorrectChosenFilling : ColorId.messageCorrectChosenFilling :
            isOutgoingBubble() ? ColorId.bubbleOut_chatCorrectFilling : ColorId.messageCorrectFilling
    );
  }

  protected final int getCorrectLineContentColor (boolean isPersonal) {
    return Theme.getColor(
            isPersonal ?
            isOutgoingBubble() ? ColorId.bubbleOut_chatCorrectChosenFillingContent : ColorId.messageCorrectChosenFillingContent :
            isOutgoingBubble() ? ColorId.bubbleOut_chatCorrectFillingContent : ColorId.messageCorrectFillingContent
    );
  }

  protected final int getNegativeLineColor () {
    return Theme.getColor(isOutgoingBubble() ? ColorId.bubbleOut_chatNegativeFilling : ColorId.messageNegativeLine);
  }

  protected final int getNegativeLineContentColor () {
    return Theme.getColor(isOutgoingBubble() ? ColorId.bubbleOut_chatNegativeFillingContent : ColorId.messageNegativeLineContent);
  }

  protected final int getChatAuthorColor () {
    return Theme.getColor(getChatAuthorColorId());
  }

  protected final int getChatAuthorColorId () {
    return isOutgoingBubble() ? ColorId.bubbleOut_messageAuthor : ColorId.messageAuthor;
  }

  protected final int getChatAuthorPsaColor () {
    return Theme.getColor(isOutgoingBubble() ? ColorId.bubbleOut_messageAuthorPsa : ColorId.messageAuthorPsa);
  }

  private void drawFooter (MessageView view, Canvas c) {
    int contentX, contentY = getFooterTop();
    if (useBubbles()) {
      // int bubblePadding = getBubbleContentPadding();
      contentX = getActualLeftContentEdge() + xBubblePadding + xBubblePaddingSmall;
    } else {
      contentX = pContentX;
    }

    RectF rectF = Paints.getRectF();
    rectF.set(contentX, contentY, contentX + Screen.dp(3f), contentY + getFooterHeight());
    c.drawRoundRect(rectF, Screen.dp(1.5f), Screen.dp(1.5f), Paints.fillingPaint(getVerticalLineColor()));

    contentX += Screen.dp(10f);
    // int textY = contentY; // + Screen.dp(14f); //  + getFooterFontSizeOffset() / 2;
    TextStyleProvider provider = getSmallerTextStyleProvider();
    TextPaint paint = provider.getBoldPaint();
    paint.setColor(Theme.getColor(ColorId.textNeutral));
    c.drawText(trimmedFooterTitle != null ? trimmedFooterTitle : footerTitle, contentX, contentY + Screen.dp(15f), paint);

    footerText.draw(c, contentX, contentY + Screen.dp(22f), null, 1f, view.getFooterTextMediaReceiver(true));
  }

  // Locale change

  public final boolean updateLocale () {
    boolean updated = false;
    String time = genTime();
    if (this.time == null || !this.time.equals(time)) {
      this.time = time;
      updated = true;
    }
    String fTime = genForwardTime();
    if (this.fTime == null || !this.fTime.equals(fTime)) {
      this.fTime = fTime;
      updated = true;
    }
    if (hasBadge() && updateBadgeText()) {
      updated = true;
    }
    if ((flags & FLAG_SHOW_DATE) != 0) {
      String date = genDate();
      if (this.date == null || !this.date.equals(date)) {
        setDate(date);
        updated = true;
      }
    }
    updateInteractionInfo(true);
    if (onLocaleChange()) {
      updated = true;
    }
    if (updated) {
      buildHeader();
      return true;
    }
    return false;
  }

  protected boolean onLocaleChange () {
    return false;
  }

  @Override
  public int compareTo (TGMessage o) {
    return Long.compare(o.getId(), getId());
  }

  public TooltipOverlayView.TooltipInfo showContentHint (View view, TooltipOverlayView.LocationProvider locationProvider, @StringRes int stringRes) {
    return showContentHint(view, locationProvider, new TdApi.FormattedText(Lang.getString(stringRes), null));
  }

  public TooltipOverlayView.TooltipInfo showContentHint (View view, TooltipOverlayView.LocationProvider locationProvider, TdApi.FormattedText text) {
    return buildContentHint(view, locationProvider, true).show(tdlib, text);
  }

  public TooltipOverlayView.TooltipBuilder buildContentHint (View view, TooltipOverlayView.LocationProvider locationProvider, boolean applyContentOffset) {
    return context().tooltipManager().builder(view, currentViews)
      .locate((v, outRect) -> {
        if (locationProvider != null) {
          locationProvider.getTargetBounds(v, outRect);
          if (applyContentOffset) {
            outRect.offset(getContentX(), getContentY());
          }
        } else {
          if (applyContentOffset) {
            outRect.left = getContentX();
            outRect.top = getContentY();
          } else {
            outRect.left = outRect.top = 0;
          }
          outRect.right = outRect.left + getContentWidth();
          outRect.bottom = outRect.top + getContentHeight();
        }
      })
      .chatTextSize(-2f)
      .click(clickCallback())
      .controller(controller())
      .source(openParameters());
  }

  private Text.ClickCallback clickCallback;

  @Nullable
  protected TdApi.LinkPreview findLinkPreview (String link) {
    return null;
  }

  protected boolean hasInstantView (String link) {
    return false;
  }

  public final Text.ClickCallback clickCallback () {
    if (clickCallback != null)
      return clickCallback;
    return clickCallback = new Text.ClickCallback() {
      @Override
      public void tgx101OnQuoteToggled (Text text) {
        TGMessage.this.tgx101OnQuoteToggled();
      }

      @Override
      public boolean canCopyContent () {
        return canBeSaved();
      }

      @Override
      public boolean onCommandClick (View view, Text text, TextPart part, String command, boolean isLongPress) {
        if (isLongPress) {
          messagesController().onCommandLongPressed(TGMessage.this, command);
        } else {
          TdApi.Message m = getMessage();
          TdApi.User user;
          if (m.forwardInfo != null) {
            user = m.forwardInfo.origin.getConstructor() == TdApi.MessageOriginUser.CONSTRUCTOR ? ((TGSourceUser) getForwardInfo()).getUser() : null;
          } else {
            user = sender.isUser() ? tdlib.cache().user(sender.getUserId()) : null;
          }
          messagesController().sendCommand(command, user != null && user.type.getConstructor() == TdApi.UserTypeBot.CONSTRUCTOR ? Td.primaryUsername(user) : null);
        }
        return true;
      }

      @Override
      public TdApi.LinkPreview findLinkPreview (String link) {
        return TGMessage.this.findLinkPreview(link);
      }

      @Override
      public boolean forceInstantView (String link) {
        return hasInstantView(link);
      }

      @Override
      public boolean onUsernameClick (String username) {
        if (isSponsoredMessage()) {
          TdApi.Usernames usernames = sender.getUsernames();
          if (usernames != null && Td.findUsername(usernames, username.substring(1), true)) {
            openSponsoredMessage();
            return true;
          }
        }
        trackSponsoredMessageClicked();
        return false;
      }

      @Override
      public boolean onUserClick (long userId) {
        if (isSponsoredMessage() && userId != 0 && sender.getUserId() == userId) {
          openSponsoredMessage();
          return true;
        }
        trackSponsoredMessageClicked();
        return false;
      }

      @Override
      public boolean onEmailClick (String email) {
        trackSponsoredMessageClicked();
        return false;
      }

      @Override
      public boolean onPhoneNumberClick (String phoneNumber) {
        trackSponsoredMessageClicked();
        return false;
      }

      @Override
      public boolean onUrlClick (View view, String link, boolean promptUser, @NonNull TdlibUi.UrlOpenParameters openParameters) {
        if (link != null && link.startsWith("tgx101-summary:")) { // TGx101: «✨ Short» / «Show in full» under a long post
          return tgx101ToggleSummary();
        }
        trackSponsoredMessageClicked();
        return false;
      }
    };
  }

  @Nullable
  protected final TooltipOverlayView.ColorProvider newMessageColorProvider () {
    return useBubbles() && !useBubble() ? null : new TooltipOverlayView.ColorProvider() {
      @Override
      public int tooltipColor () {
        return getContentReplaceColor();
      }

      @Override
      public int defaultTextColor () {
        return getTextColor();
      }

      @Override
      public int clickableTextColor (boolean isPressed) {
        return getTextLinkColor();
      }

      @Override
      public int backgroundColor (boolean isPressed) {
        return isPressed ? getTextLinkHighlightColor() : 0;
      }

      @Override
      public int outlineColor (boolean isPressed) {
        return getOutlineColor();
      }
    };
  }

  // Paints

  protected static Paint mQuickText;

  protected static TextPaint mHotPaint () {
    return Paints.getRegularTextPaint(12f);
  }

  private TextPaint getBadgePaint (boolean needFakeBold) {
    return Paints.getMediumTextPaint(14f, needFakeBold);
  }

  protected static TextPaint mTimeBubble () {
    return Paints.getRegularTextPaint(11f);
  }

  protected static TextPaint mTime (boolean willDraw) {
    TextPaint paint = Paints.getRegularTextPaint(12f);
    if (willDraw)
      paint.setColor(Theme.getColor(ColorId.textLight));;
    return paint;
  }

  private static void initPaints () {
    if (mQuickText == null) {
      mQuickText = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG | Paint.FILTER_BITMAP_FLAG);
      mQuickText.setColor(Theme.chatQuickActionTextColor());
      ThemeManager.addThemeListener(mQuickText, ColorId.messageSwipeContent);
      mQuickText.setTypeface(Fonts.getRobotoRegular());
      mQuickText.setTextSize(Screen.dp(16f));
    }
  }

  private static TextStyleProvider styleProvider, simpleStyleProvider, biggerStyleProvider, smallerStyleProvider, nameProvider, timeProvider, reactionBubbleProvider, bubbleServiceProvider;

  public static TextStyleProvider reactionsTextStyleProvider () {
    if (reactionBubbleProvider == null) {
      // TGx101 (4PDA 23.10): -4 → -5, the count a step smaller beside the bigger emoji
      reactionBubbleProvider = new TextStyleProvider(Fonts.newRobotoStorage()).setTextSizeDiff(-5f).setTextSize(Settings.instance().getChatFontSize()).setAllowSp(true);
      Settings.instance().addChatFontSizeChangeListener(reactionBubbleProvider);
    }
    return reactionBubbleProvider;
  }

  public static TextStyleProvider simpleTextStyleProvider () {
    if (simpleStyleProvider == null) {
      simpleStyleProvider = new TextStyleProvider(Fonts.newRobotoStorage()).setTextSize(Settings.CHAT_FONT_SIZE_DEFAULT);
    }
    return simpleStyleProvider;
  }

  public static TextStyleProvider getNameStyleProvider () {
    if (nameProvider == null) {
      nameProvider = new TextStyleProvider(Fonts.newRobotoStorage()).setTextSize(15f);
    }
    return nameProvider;
  }

  public static TextStyleProvider getTextStyleProvider () {
    if (styleProvider == null) {
      styleProvider = new TextStyleProvider(Fonts.newRobotoStorage()).setTextSize(Settings.instance().getChatFontSize()).setAllowSp(true);
      Settings.instance().addChatFontSizeChangeListener(styleProvider);
    }
    return styleProvider;
  }

  public static TextStyleProvider getServiceTextStyleProvider (boolean bubbleMode) {
    if (bubbleMode) {
      return bubbleServiceTextStyleProvider();
    } else {
      return getTextStyleProvider();
    }
  }

  public static TextStyleProvider bubbleServiceTextStyleProvider () {
    if (bubbleServiceProvider == null) {
      bubbleServiceProvider = new TextStyleProvider(Fonts.newRobotoStorage()).setTextSizeDiff(-2f).setTextSize(Settings.instance().getChatFontSize()).setAllowSp(true);
      Settings.instance().addChatFontSizeChangeListener(bubbleServiceProvider);
    }
    return bubbleServiceProvider;
  }

  public static TextStyleProvider getSmallerTextStyleProvider () {
    if (smallerStyleProvider == null) {
      smallerStyleProvider = new TextStyleProvider(Fonts.newRobotoStorage()).setTextSizeDiff(-1f).setTextSize(Settings.instance().getChatFontSize()).setAllowSp(true);
      Settings.instance().addChatFontSizeChangeListener(smallerStyleProvider);
    }
    return smallerStyleProvider;
  }

  public static TextStyleProvider getBiggerTextStyleProvider () {
    if (biggerStyleProvider == null) {
      biggerStyleProvider = new TextStyleProvider(Fonts.newRobotoStorage()).setTextSizeDiff(1f).setTextSize(Settings.instance().getChatFontSize()).setAllowSp(true);
      Settings.instance().addChatFontSizeChangeListener(biggerStyleProvider);
    }
    return biggerStyleProvider;
  }

  public static TextStyleProvider getTimeTextStyleProvider () {
    if (timeProvider == null) {
      timeProvider = new TextStyleProvider(Fonts.newRobotoStorage()).setTextSize(11f);
    }
    return timeProvider;
  }

  // Sizes

  protected static int xTextLine, xTextSize;

  protected static int xBubbleLeft1, xBubbleLeft2, xBubbleViewPadding, xBubbleViewPaddingSmall, xBubbleNameTop;
  protected static int xBubblePadding, xReactionBubblePadding, xReactionBubblePaddingTop, xReactionBubblePaddingBottom, xBubblePaddingSmall, xBubbleAvatarRadius, xBubbleAvatarLeft;

  protected static int xContentLeft, xContentTop, xContentOffset;
  protected static int xfContentLeft;
  protected static int xPaddingTop, xPaddingBottom, xPaddingRight, xTextPadding, xHeaderPadding;
  protected static int xDatePadding, xDateTop;
  protected static int xBadgeHeight, xBadgeTop, xBadgePadding;

  protected static int xAvatarRadius;
  protected static int xAvatarLeft, xAvatarCenterX;
  protected static int xLettersTop;

  protected static int xNameTop;
  protected static int xTimeTop, xTimePadding;

  protected static int xViewsPaddingRight, xViewsOffset, xViewsPaddingLeft;

  protected static int xQuickPadding, xQuickTextPadding, xQuickTextOffset, xQuickShareWidth, xQuickReplyWidth, xQuickTranslateWidth, xQuickTranslateStopWidth;

  // protected static int xCaptionTouchOffset, xCaptionAddition;

  public static void reset () {
    initialized = false;
    /*initSizes();
    if (mTimeBubble != null)
      mTimeBubble.setTextSize(Screen.dp(11f));
    if (mTime != null)
      mTime.setTextSize(Screen.dp(12f));
    if (mTextDeprecated != null)
      mTextDeprecated.setTextSize(Screen.dp(15f));
    if (mTextItalicDeprecated != null)
      mTextItalicDeprecated.setTextSize(Screen.dp(15f));
    if (mQuickText != null)
      mQuickText.setTextSize(Screen.dp(16f));
    if (mHotPaint != null)
      mHotPaint.setTextSize(Screen.dp(12f));
    initResources();
    initTexts();*/
  }

  private static final float BUBBLE_AVATAR_RADIUS = 18f;
  private static final float AVATAR_RADIUS = 20.5f;

  private static void initSizes () {
    xTextSize = Screen.dp(15f);
    xHeaderPadding = Screen.dp(4.5f);
    xDatePadding = Screen.dp(40f);
    xDateTop = Screen.dp(26f);

    // TGx101 (user 2026-10-14, «Рома» side by side with exteraGram): its bubbles start 12 dp from the screen edge (ours 8),
    // reach ~15 dp wider and keep ~14 dp inside (ours 11) — matched to it
    xBubblePadding = Screen.dp(10f);
    xReactionBubblePadding = Screen.dp(10f);
    xReactionBubblePaddingTop = Screen.dp(9f);
    xReactionBubblePaddingBottom = Screen.dp(10f);
    xBubblePaddingSmall = Screen.dp(2f);
    xBubbleAvatarRadius = Screen.dp(BUBBLE_AVATAR_RADIUS);
    xBubbleLeft1 = Screen.dp(12f);
    xBubbleLeft2 = Screen.dp(12f);
    xBubbleAvatarLeft = Screen.dp(6f);

    xBubbleViewPadding = Screen.dp(3.5f); // (user 2026-12-31): 7 dp between groups
    xBubbleViewPaddingSmall = Screen.dp(1.5f);
    xBubbleNameTop = Screen.dp(22f);

    xAvatarLeft = Screen.dp(9f);
    xAvatarRadius = Screen.dp(AVATAR_RADIUS);
    xAvatarCenterX = xAvatarLeft + xAvatarRadius;
    xLettersTop = Screen.dp(27f);

    xNameTop = Screen.dp(14f);
    xTimeTop = Screen.dp(14f);
    xContentTop = Screen.dp(25f);

    xTimePadding = Screen.dp(8f);

    xViewsOffset = Screen.dp(2.5f);
    xViewsPaddingRight = Screen.dp(3f);
    xViewsPaddingLeft = Screen.dp(5f);

    xTextLine = Screen.dp(20f);

    xContentLeft = xAvatarLeft + xAvatarRadius * 2 + Screen.dp(10f);
    xContentOffset = Screen.dp(12f);
    xPaddingTop = Screen.dp(7.5f);
    xPaddingBottom = Screen.dp(7.5f);
    xPaddingRight = Screen.dp(35f);
    xTextPadding = Screen.dp(10f);

    xfContentLeft = xContentLeft + Screen.dp(11f);

    xBadgeTop = Screen.dp(18f);
    // xBadgeIconTop = Screen.dp(11f);
    xBadgeHeight = Screen.dp(26f);
    xBadgePadding = Screen.dp(4f);

    xQuickPadding = Screen.dp(19f);
    xQuickTextPadding = Screen.dp(22f);
    xQuickTextOffset = Screen.dp(5.5f);

    // xCaptionTouchOffset = Screen.dp(22f);
    // xCaptionOffset = Screen.dp(22f);
    // xCaptionAddition = Screen.dp(14f);
  }

  public static int getContentLeft () {
    return xContentLeft;
  }

  // Icons

  private static Drawable iQuickTranslate, iQuickStopTranslate, iQuickReply, iQuickShare, iBadge;
  private static String shareText, replyText, translateText, translateStopText;
  private static boolean initialized;

  private static void initResources () {
    Resources res = UI.getResources();
    iBadge = Drawables.get(res, R.drawable.baseline_keyboard_arrow_down_20);
    iQuickReply = Drawables.get(res, R.drawable.baseline_reply_24);
    iQuickShare = Drawables.get(res, R.drawable.baseline_forward_24);
    iQuickTranslate = Drawables.get(res, R.drawable.baseline_translate_24);
    iQuickStopTranslate = Drawables.get(res, R.drawable.baseline_translate_off_24);
    initBubbleResources();
  }

  private static void initTexts () {
    if (mQuickText != null) {
      shareText = Lang.getString(R.string.SwipeShare);
      replyText = Lang.getString(R.string.SwipeReply);
      translateText = Lang.getString(R.string.Translate);
      translateStopText = Lang.getString(R.string.TranslateOff);
      xQuickReplyWidth = (int) U.measureText(replyText, mQuickText);
      xQuickShareWidth = (int) U.measureText(shareText, mQuickText);
      xQuickTranslateWidth = (int) U.measureText(translateText, mQuickText);
      xQuickTranslateStopWidth = (int) U.measureText(translateStopText, mQuickText);
    }
  }

  private static boolean isStaticText (int res) {
    return res == R.string.SwipeShare || res == R.string.SwipeReply;
  }

  public static void processLanguageEvent (@Lang.EventType int eventType, int arg1) {
    if (eventType == Lang.EVENT_PACK_CHANGED || (eventType == Lang.EVENT_STRING_CHANGED && (arg1 == 0 || isStaticText(arg1)))) {
      initTexts();
    }
  }

  private static void init () {
    try {
      initResources();
      initPaints();
      initSizes();
      initTexts();
      initialized = true;
    } catch (Throwable t) {
      Tracer.onLaunchError(t);
    }
  }

  protected final void addMessageFlags (int flags) {
    this.flags |= flags;
  }

  protected final boolean isErrorMessage () {
    return (flags & FLAG_ERROR) != 0;
  }

  // Other

  public static TdApi.Message toFakeMessage (MessagesManager manager, long inChatId, TdApi.SponsoredMessage sponsoredMessage) {
    Tdlib tdlib = manager.controller().tdlib();
    TdApi.Message fakeMessage = new TdApi.Message();
    fakeMessage.chatId = inChatId;
    fakeMessage.id = sponsoredMessage.messageId;
    fakeMessage.canBeSaved = true;
    fakeMessage.content = sponsoredMessage.content;
    fakeMessage.authorSignature = Lang.getString(sponsoredMessage.isRecommended ? R.string.RecommendedSign : R.string.SponsoredSign);
    fakeMessage.isChannelPost = tdlib.isChannel(inChatId);
    TdApi.InlineKeyboardButtonType type;
    if (tdlib.isTmeUrl(sponsoredMessage.sponsor.url)) {
      type = new TdApi.InlineKeyboardButtonTypeCallback();
    } else {
      type = new TdApi.InlineKeyboardButtonTypeUrl();
    }
    fakeMessage.replyMarkup = new TdApi.ReplyMarkupInlineKeyboard(new TdApi.InlineKeyboardButton[][]{
      new TdApi.InlineKeyboardButton[] {
        new TdApi.InlineKeyboardButton(sponsoredMessage.buttonText, 0, new TdApi.ButtonStyleDefault(), type)
      }
    }, false);
    return fakeMessage;
  }

  // TGx101: a checklist as text (title + ✅ / ⬜ tasks) until there is a real checklist bubble
  private static TdApi.FormattedText tgx101ChecklistText (TdApi.Checklist list) {
    StringBuilder b = new StringBuilder();
    String title = list.title != null ? list.title.text : "";
    b.append("📋 ").append(title);
    for (TdApi.ChecklistTask task : list.tasks) {
      b.append('\n').append(task.completionDate != 0 ? "✅ " : "⬜ ").append(task.text != null ? task.text.text : "");
    }
    return new TdApi.FormattedText(b.toString(), new TdApi.TextEntity[] {new TdApi.TextEntity(0, 3 + title.length(), new TdApi.TextEntityTypeBold())});
  }

  public static TGMessage valueOf (MessagesManager manager, long inChatId, TdApi.SponsoredMessage sponsoredMessage, boolean isBelowAllMessages) {
    switch (sponsoredMessage.content.getConstructor()) {
      case TdApi.MessageText.CONSTRUCTOR:
        return new TGMessageText(manager, sponsoredMessage, inChatId, isBelowAllMessages);
      case TdApi.MessageAnimation.CONSTRUCTOR:
      case TdApi.MessagePhoto.CONSTRUCTOR:
      case TdApi.MessageVideo.CONSTRUCTOR:
        return new TGMessageMedia(manager, sponsoredMessage, inChatId, isBelowAllMessages);
    }
    throw new UnsupportedOperationException(sponsoredMessage.content.toString());
  }

  public static TGMessage valueOf (MessagesManager context, TdApi.Message msg, TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable LongSparseArray<TdApi.ChatAdministrator> chatAdmins) {
    return valueOf(context, msg, chat, messageThread, msg.senderId.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR && chatAdmins != null ? chatAdmins.get(((TdApi.MessageSenderUser) msg.senderId).userId) : null);
  }

  public static TGMessage valueOf (MessagesManager context, TdApi.Message msg, TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable TdApi.ChatAdministrator admin) {
    TGMessage parsedMessage = Tgx101MessageFilters.placeholder(context, msg, chat); // TGx101: message filters
    if (parsedMessage == null) {
      parsedMessage = valueOf(context, msg);
    }
    if (chat != null) {
      parsedMessage.setChatData(chat, messageThread);
    }
    if (admin != null) {
      parsedMessage.setAdministratorSign(admin);
    }
    parsedMessage.initSelectedMessages();
    return parsedMessage;
  }

  public static TGMessage valueOf (MessagesManager context, TdApi.Message msg) {
    return valueOf(context, msg, msg.content);
  }

  @Nullable
  private static TGMessage checkPendingContent (MessagesManager context, TdApi.Message msg, TdApi.MessageContent oldContent, @Nullable TdApi.MessageContent pendingContent, boolean allowAnimatedEmoji, boolean allowNonBubbleEmoji) {
    if (pendingContent == null || oldContent.getConstructor() != TdApi.MessageAnimatedEmoji.CONSTRUCTOR && oldContent.getConstructor() != TdApi.MessageText.CONSTRUCTOR) {
      return null;
    }

    final @EmojiMessageContentType int emojiPendingContentType = getEmojiMessageContentType(pendingContent, allowAnimatedEmoji, allowNonBubbleEmoji);
    if (emojiPendingContentType == EmojiMessageContentType.NOT_EMOJI) {
      final TdApi.MessageText oldMessageText;
      if (oldContent.getConstructor() == TdApi.MessageAnimatedEmoji.CONSTRUCTOR) {
        TdApi.MessageAnimatedEmoji oldEmoji = nonNull((TdApi.MessageAnimatedEmoji) oldContent);
        oldMessageText = new TdApi.MessageText(Td.textOrCaption(oldEmoji), null, null);
      } else if (oldContent.getConstructor() == TdApi.MessageText.CONSTRUCTOR) {
        oldMessageText = nonNull((TdApi.MessageText) oldContent);
      } else {
        throw new IllegalArgumentException("Wrong content type");
      }

      final TdApi.MessageText newMessageText;
      if (pendingContent.getConstructor() == TdApi.MessageAnimatedEmoji.CONSTRUCTOR) {
        TdApi.MessageAnimatedEmoji newEmoji = nonNull((TdApi.MessageAnimatedEmoji) pendingContent);
        newMessageText = new TdApi.MessageText(Td.textOrCaption(newEmoji), null, null);
      } else if (pendingContent.getConstructor() == TdApi.MessageText.CONSTRUCTOR) {
        newMessageText = (TdApi.MessageText) pendingContent;
      } else {
        throw new IllegalArgumentException("Wrong content type");
      }

      return new TGMessageText(context, msg, oldMessageText, newMessageText);
    } else {
      return new TGMessageSticker(context, msg, oldContent, pendingContent);
    }
  }

  public static TGMessage valueOf (MessagesManager context, TdApi.Message msg, TdApi.MessageContent content) {
    final Tdlib tdlib = context.controller().tdlib();
    int unsupportedStringRes = R.string.UnsupportedMessage;
    try {
      if (content == null) {
        return new TGMessageText(context, msg, new TdApi.FormattedText(Lang.getString(R.string.DeletedMessage), null));
      }
      if (Td.hasRestriction(msg.restrictionInfo, Settings.instance().needRestrictContent())) {
        String restrictionText = Lang.getRestrictionText(msg.restrictionInfo);
        TGMessageText text = new TGMessageText(context, msg, new TdApi.FormattedText(restrictionText, new TdApi.TextEntity[]{
          new TdApi.TextEntity(0, restrictionText.length(), new TdApi.TextEntityTypeItalic())
        }));
        text.addMessageFlags(FLAG_UNSUPPORTED);
        return text;
      }

      //noinspection WrongConstant
      if (content.getConstructor() == TdApiExt.MessageChatEvent.CONSTRUCTOR) {
        return ChatEventUtil.newMessage(context, msg, (TdApiExt.MessageChatEvent) content);
      }

      // TGx101 (user 2026-12-25): a reply of emoji only is big too, as in the reference: one emoji has what it answers beside
      // it, as a sticker does; several have it above (since 2026-10-07 such a reply was a small emoji in a bubble)
      final boolean allowNonBubbleEmoji = Settings.instance().useBigEmoji();
      // TGx101: with Big Emoji off an emoji message stays plain text, even if it has an animated version
      final boolean allowAnimatedEmoji = allowNonBubbleEmoji && !Settings.instance().getNewSetting(Settings.SETTING_FLAG_NO_ANIMATED_EMOJI);
      final MessageEditMediaPending pendingMedia = tdlib.getPendingMessageMedia(msg.chatId, msg.id);
      final TdApi.MessageContent pendingContent = tdlib.getPendingMessageText(msg.chatId, msg.id);

      if (pendingMedia != null && pendingMedia.getFile() != null) {
        if (pendingMedia.isPhoto()) {
          TdApi.MessagePhoto messagePhoto = pendingMedia.getMessagePhoto();
          return new TGMessageMedia(context, msg, messagePhoto, messagePhoto.caption).setIsMediaPending();
        } else if (pendingMedia.isVideo()) {
          TdApi.MessageVideo messageVideo = pendingMedia.getMessageVideo();
          return new TGMessageMedia(context, msg, messageVideo, messageVideo.caption).setIsMediaPending();
        } else if (pendingMedia.isAnimation()) {
          TdApi.MessageAnimation messageAnimation = pendingMedia.getMessageAnimation();
          return new TGMessageMedia(context, msg, messageAnimation, messageAnimation.caption).setIsMediaPending();
        } else if (pendingMedia.isDocument()) {
          return new TGMessageFile(context, msg, pendingMedia.getMessageDocument()).setIsMediaPending();
        } else if (pendingMedia.isAudio()) {
          return new TGMessageFile(context, msg, pendingMedia.getMessageAudio()).setIsMediaPending();
        }
      }

      TGMessage message = checkPendingContent(context, msg, content, pendingContent, allowAnimatedEmoji, allowNonBubbleEmoji);
      if (message != null) {
        return message;
      }

      switch (content.getConstructor()) {
        case TdApi.MessageAnimatedEmoji.CONSTRUCTOR: {
          TdApi.MessageAnimatedEmoji emoji = nonNull((TdApi.MessageAnimatedEmoji) content);
          if (getEmojiMessageContentType(content, allowAnimatedEmoji, allowNonBubbleEmoji) == EmojiMessageContentType.NOT_EMOJI) {
            return new TGMessageText(context, msg, new TdApi.MessageText(Td.textOrCaption(emoji), null, null), null);
          } else {
            return new TGMessageSticker(context, msg, emoji, null);
          }
        }
        case TdApi.MessageText.CONSTRUCTOR: {
          TdApi.MessageText messageText = nonNull((TdApi.MessageText) content);
          if (getEmojiMessageContentType(content, allowAnimatedEmoji, allowNonBubbleEmoji) != EmojiMessageContentType.NOT_EMOJI) {
            return new TGMessageSticker(context, msg, messageText, null);
          }
          return new TGMessageText(context, msg, nonNull((TdApi.MessageText) content), null);
        }
        case TdApi.MessageRichMessage.CONSTRUCTOR: { // TGx101: show the text, full post opens in Instant View
          return Tgx101RichMessage.valueOf(context, msg, (TdApi.MessageRichMessage) content);
        }
        case TdApi.MessageInvoice.CONSTRUCTOR: { // TGx101: invoice text, paid with Stars
          return Tgx101Stars.invoiceMessage(context, msg, (TdApi.MessageInvoice) content);
        }
        case TdApi.MessagePaidMedia.CONSTRUCTOR: { // TGx101: bought paid media is shown as a normal photo or video
          return Tgx101Stars.paidMediaMessage(context, msg, (TdApi.MessagePaidMedia) content);
        }
        case TdApi.MessageCall.CONSTRUCTOR: {
          return new TGMessageCall(context, msg, nonNull(((TdApi.MessageCall) content)));
        }
        case TdApi.MessagePhoto.CONSTRUCTOR: {
          TdApi.MessagePhoto messagePhoto = (TdApi.MessagePhoto) content;
          return new TGMessageMedia(context, msg, messagePhoto, messagePhoto.caption);
        }
        case TdApi.MessageVideo.CONSTRUCTOR: {
          TdApi.MessageVideo messageVideo = (TdApi.MessageVideo) content;
          return new TGMessageMedia(context, msg, messageVideo, messageVideo.caption);
        }
        case TdApi.MessageAnimation.CONSTRUCTOR: {
          TdApi.MessageAnimation messageAnimation = (TdApi.MessageAnimation) content;
          return new TGMessageMedia(context, msg, messageAnimation, messageAnimation.caption);
        }
        case TdApi.MessageVideoNote.CONSTRUCTOR: {
          return new TGMessageVideo(context, msg, nonNull(((TdApi.MessageVideoNote) content).videoNote), ((TdApi.MessageVideoNote) content).isViewed);
        }
        case TdApi.MessageDice.CONSTRUCTOR: {
          return new TGMessageSticker(context, msg, nonNull(((TdApi.MessageDice) content)));
        }
        case TdApi.MessageSticker.CONSTRUCTOR: {
          return new TGMessageSticker(context, msg, nonNull(((TdApi.MessageSticker) content).sticker), false, 0);
        }
        case TdApi.MessageVoiceNote.CONSTRUCTOR:
        case TdApi.MessageAudio.CONSTRUCTOR:
        case TdApi.MessageDocument.CONSTRUCTOR: {
          return new TGMessageFile(context, msg);
        }
        case TdApi.MessagePoll.CONSTRUCTOR: {
          return new TGMessagePoll(context, msg, nonNull((TdApi.MessagePoll) content).poll);
        }
        case TdApi.MessageLocation.CONSTRUCTOR: {
          return new TGMessageLocation(context, msg, (TdApi.MessageLocation) content);
        }
        case TdApi.MessageLiveLocation.CONSTRUCTOR: {
          return new TGMessageLocation(context, msg, (TdApi.MessageLiveLocation) content);
        }
        case TdApi.MessageVenue.CONSTRUCTOR: {
          return new TGMessageLocation(context, msg, ((TdApi.MessageVenue) content).venue);
        }
        case TdApi.MessageContact.CONSTRUCTOR: {
          return new TGMessageContact(context, msg, (TdApi.MessageContact) content);
        }
        case TdApi.MessageGame.CONSTRUCTOR: {
          return new TGMessageGame(context, msg, ((TdApi.MessageGame) content).game);
        }
        case TdApi.MessageExpiredPhoto.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageExpiredPhoto) content);
        }
        case TdApi.MessageExpiredVideo.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageExpiredVideo) content);
        }
        case TdApi.MessageExpiredVoiceNote.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageExpiredVoiceNote) content);
        }
        case TdApi.MessageExpiredVideoNote.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageExpiredVideoNote) content);
        }
        case TdApi.MessagePinMessage.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessagePinMessage) content);
        }
        case TdApi.MessageScreenshotTaken.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageScreenshotTaken) content);
        }
        case TdApi.MessageGiftedPremium.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageGiftedPremium) content);
        }
        case TdApi.MessageGiftedStars.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageGiftedStars) content);
        }
        case TdApi.MessageChatSetTheme.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatSetTheme) content);
        }
        case TdApi.MessageChatSetMessageAutoDeleteTime.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatSetMessageAutoDeleteTime) content);
        }
        case TdApi.MessageGameScore.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageGameScore) content);
        }
        case TdApi.MessageContactRegistered.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageContactRegistered) content);
        }
        case TdApi.MessageChatChangePhoto.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatChangePhoto) content);
        }
        case TdApi.MessageCustomServiceAction.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageCustomServiceAction) content);
        }
        case TdApi.MessagePaymentSuccessful.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessagePaymentSuccessful) content);
        }
        case TdApi.MessagePaymentRefunded.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessagePaymentRefunded) content);
        }
        case TdApi.MessageWebAppDataSent.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageWebAppDataSent) content);
        }
        case TdApi.MessageChatDeletePhoto.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatDeletePhoto) content);
        }
        case TdApi.MessageChatAddMembers.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatAddMembers) content);
        }
        case TdApi.MessageBasicGroupChatCreate.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageBasicGroupChatCreate) content);
        }
        case TdApi.MessageChatChangeTitle.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatChangeTitle) content);
        }
        case TdApi.MessageChatDeleteMember.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatDeleteMember) content);
        }
        case TdApi.MessageChatJoinByLink.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatJoinByLink) content);
        }
        case TdApi.MessageChatJoinFromCommunity.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatJoinFromCommunity) content);
        }
        case TdApi.MessageChatJoinByRequest.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatJoinByRequest) content);
        }
        case TdApi.MessageProximityAlertTriggered.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageProximityAlertTriggered) content);
        }
        case TdApi.MessageInviteVideoChatParticipants.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageInviteVideoChatParticipants) content);
        }
        case TdApi.MessageVideoChatStarted.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageVideoChatStarted) content);
        }
        case TdApi.MessageVideoChatScheduled.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageVideoChatScheduled) content);
        }
        case TdApi.MessageVideoChatEnded.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageVideoChatEnded) content);
        }
        case TdApi.MessageSupergroupChatCreate.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageSupergroupChatCreate) content);
        }
        case TdApi.MessageDirectMessagePriceChanged.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageDirectMessagePriceChanged) content);
        }
        case TdApi.MessageBotWriteAccessAllowed.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageBotWriteAccessAllowed) content);
        }
        case TdApi.MessageChatUpgradeTo.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatUpgradeTo) content);
        }
        case TdApi.MessageChatUpgradeFrom.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatUpgradeFrom) content);
        }
        case TdApi.MessageForumTopicCreated.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageForumTopicCreated) content);
        }
        case TdApi.MessageForumTopicEdited.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageForumTopicEdited) content);
        }
        case TdApi.MessageForumTopicIsClosedToggled.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageForumTopicIsClosedToggled) content);
        }
        case TdApi.MessageForumTopicIsHiddenToggled.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageForumTopicIsHiddenToggled) content);
        }
        case TdApi.MessageGiveawayCreated.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageGiveawayCreated) content);
        }
        case TdApi.MessageGiveawayCompleted.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageGiveawayCompleted) content);
        }
        case TdApi.MessageChatBoost.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatBoost) content);
        }
        case TdApi.MessagePollOptionAdded.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessagePollOptionAdded) content);
        }
        case TdApi.MessagePollOptionDeleted.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessagePollOptionDeleted) content);
        }
        case TdApi.MessagePaidMessagesRefunded.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessagePaidMessagesRefunded) content);
        }
        case TdApi.MessagePaidMessagePriceChanged.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessagePaidMessagePriceChanged) content);
        }
        case TdApi.MessageChecklistTasksAdded.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChecklistTasksAdded) content);
        }
        case TdApi.MessageChecklistTasksDone.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChecklistTasksDone) content);
        }
        case TdApi.MessageChatHasProtectedContentDisableRequested.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatHasProtectedContentDisableRequested) content);
        }
        case TdApi.MessageChatHasProtectedContentToggled.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatHasProtectedContentToggled) content);
        }
        case TdApi.MessageChatOwnerChanged.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatOwnerChanged) content);
        }
        case TdApi.MessageChatOwnerLeft.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatOwnerLeft) content);
        }
        case TdApi.MessageManagedBotCreated.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageManagedBotCreated) content);
        }
        case TdApi.MessageChatAddedToCommunity.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatAddedToCommunity) content);
        }
        case TdApi.MessageChatRemovedFromCommunity.CONSTRUCTOR: {
          return new TGMessageService(context, msg, (TdApi.MessageChatRemovedFromCommunity) content);
        }

        case TdApi.MessagePremiumGiftCode.CONSTRUCTOR: {
          return new TGMessageGift(context, msg, (TdApi.MessagePremiumGiftCode) content);
        }
        case TdApi.MessageGiveawayWinners.CONSTRUCTOR: {
          return new TGMessageGiveawayWinners(context, msg, (TdApi.MessageGiveawayWinners) content);
        }
        case TdApi.MessageGiveaway.CONSTRUCTOR: {
          return new TGMessageGiveaway(context, msg, (TdApi.MessageGiveaway) content);
        }
        // unsupported
        // TGx101: MessageRichMessage, MessageInvoice, MessagePaidMedia are handled above
        // TGx101: service lines instead of «unsupported» (user 2026-10-03)
        case TdApi.MessagePassportDataSent.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessagePassportDataSent) content);
        case TdApi.MessageChatSetBackground.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageChatSetBackground) content);
        case TdApi.MessageSuggestProfilePhoto.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageSuggestProfilePhoto) content);
        case TdApi.MessageSuggestBirthdate.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageSuggestBirthdate) content);
        case TdApi.MessageUsersShared.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageUsersShared) content);
        case TdApi.MessageChatShared.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageChatShared) content);
        case TdApi.MessageGiveawayPrizeStars.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageGiveawayPrizeStars) content);
        case TdApi.MessageGift.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageGift) content);
        case TdApi.MessageUpgradedGift.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageUpgradedGift) content);
        case TdApi.MessageUpgradedGiftPurchaseOffer.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageUpgradedGiftPurchaseOffer) content);
        case TdApi.MessageUpgradedGiftPurchaseOfferRejected.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageUpgradedGiftPurchaseOfferRejected) content);
        case TdApi.MessageUpgradedGiftOnChainPurchaseOffer.CONSTRUCTOR:
        case TdApi.MessageRefundedUpgradedGift.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageRefundedUpgradedGift) content);
        case TdApi.MessageStakeDice.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageStakeDice) content);
        case TdApi.MessageGroupCall.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageGroupCall) content);
        case TdApi.MessageSuggestedPostApprovalFailed.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageSuggestedPostApprovalFailed) content);
        case TdApi.MessageSuggestedPostApproved.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageSuggestedPostApproved) content);
        case TdApi.MessageSuggestedPostDeclined.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageSuggestedPostDeclined) content);
        case TdApi.MessageSuggestedPostPaid.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageSuggestedPostPaid) content);
        case TdApi.MessageSuggestedPostRefunded.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageSuggestedPostRefunded) content);
        case TdApi.MessageGiftedGrams.CONSTRUCTOR:
          return new TGMessageService(context, msg, (TdApi.MessageGiftedGrams) content);
        case TdApi.MessageChecklist.CONSTRUCTOR:
          return new TGMessageText(context, msg, tgx101ChecklistText(((TdApi.MessageChecklist) content).list));
        case TdApi.MessageStory.CONSTRUCTOR:
        {
          // TGx101 (user 2026-10-14): the reposted story opens in the app's own story viewer
          TdApi.MessageStory story = (TdApi.MessageStory) content;
          String text = Lang.getString(R.string.Tgx101StoryMessage);
          String link = Lang.getString(R.string.Tgx101StoryOpen);
          String full = text + " · " + link;
          TdApi.TextEntity entity = new TdApi.TextEntity(full.length() - link.length(), link.length(), new TdApi.TextEntityTypeTextUrl("tgx101story:" + story.storyPosterChatId + "/" + story.storyId));
          return new TGMessageText(context, msg, new TdApi.FormattedText(full, new TdApi.TextEntity[] {entity}));
        }

        case TdApi.MessagePaymentSuccessfulBot.CONSTRUCTOR:
        case TdApi.MessageTonConnectRequest.CONSTRUCTOR:
        case TdApi.MessageTonWalletTransfer.CONSTRUCTOR:
        case TdApi.MessageUnpaidMessagesAllowedByLink.CONSTRUCTOR:
        case TdApi.MessageWidget.CONSTRUCTOR:
        case TdApi.MessageBotInvite.CONSTRUCTOR:
          break;

        case TdApi.MessageUnsupported.CONSTRUCTOR:
          unsupportedStringRes = R.string.UnsupportedMessageType;
          break;
        // bots only
        case TdApi.MessagePassportDataReceived.CONSTRUCTOR:
        case TdApi.MessageWebAppDataReceived.CONSTRUCTOR: {
          Log.e("Received bot message for a regular user:\n%s", msg);
          break;
        }
        default: {
          Td.assertMessageContent_e4738066();
          throw Td.unsupported(msg.content);
        }
      }
    } catch (UnsupportedOperationException e) {
      Log.v("Unsupported message (app-level)", e);
    } catch (Throwable t) {
      Log.e("Cannot parse message", t);
      return valueOfError(context, msg, t);
    }
    String unsupportedText = Tgx101Text.unsupportedText(Lang.getString(unsupportedStringRes), content); // TGx101: + kind
    TGMessageText text = new TGMessageText(context, msg, new TdApi.FormattedText(unsupportedText, new TdApi.TextEntity[]{
      new TdApi.TextEntity(0, unsupportedText.length(), new TdApi.TextEntityTypeItalic())
    }));
    text.addMessageFlags(FLAG_UNSUPPORTED);
    return text;
  }

  public static TGMessage valueOfError (MessagesManager context, TdApi.Message msg, Throwable error) {
    String text = Lang.getString(R.string.FailureMessageText);

    TdApi.TextEntity[] entities = null;
    try {
      TdApi.TextEntities result = Client.execute(new TdApi.GetTextEntities(text));
      entities = result.entities;
    } catch (Client.ExecutionException ignored) { }

    TdApi.TextEntity logEntity = new TdApi.TextEntity(-1, -1, new TdApi.TextEntityTypePreCode());

    if (entities != null && entities.length > 0) {
      TdApi.TextEntity[] newEntities = new TdApi.TextEntity[entities.length + 1];
      System.arraycopy(entities, 0, newEntities, 0, entities.length);
      newEntities[entities.length] = logEntity;
      entities = newEntities;
    } else {
      entities = new TdApi.TextEntity[] {logEntity};
    }


    StringBuilder b = new StringBuilder(text);
    b.append("\n\n");

    logEntity.offset = b.length();

    b.append(Lang.getString(R.string.AppName)).append(' ').append(U.getVersionName()).append("\n");
    b.append("Type: ").append(msg.content != null ? msg.content.getClass().getSimpleName() : "NULL").append("\n");
    b.append("Android: ").append(SdkVersion.getPrettyName()).append(" (").append(Build.VERSION.SDK_INT).append(")\n");
    b.append("Screen: ").append(Screen.widestSide()).append("x").append(Screen.smallestSide()).append("x").append(Screen.density()).append("\n");

    Tdlib tdlib = context.controller().tdlib();
    TdApi.Chat chat = tdlib.chat(msg.chatId);
    if (chat != null) {
      if (chat.type.getConstructor() == TdApi.ChatTypeSupergroup.CONSTRUCTOR) {
        TdApi.Supergroup supergroup = tdlib.chatToSupergroup(msg.chatId);
        if (supergroup != null && Td.hasUsername(supergroup)) {
          b.append("Public post: t.me/").append(Td.primaryUsername(supergroup)).append('/').append(msg.id >> 20).append("\n");
        }
      }
    } else {
      b.append("FROM UNKNOWN CHAT #").append(msg.chatId).append("\n");
    }
    b.append("\n");

    Log.toStringBuilder(error, 2, true, b);

    logEntity.length = b.length() - logEntity.offset;

    TGMessageText result = new TGMessageText(context, msg, new TdApi.FormattedText(b.toString(), entities));
    result.addMessageFlags(FLAG_UNSUPPORTED | FLAG_ERROR);
    return result;
  }

  // Hot stuff

  private static final class HotHandler extends Handler {
    public static final int MSG_HOT_CHECK = 0;

    public HotHandler () {
      super(Looper.getMainLooper());
    }

    @Override
    public void handleMessage (Message msg) {
      switch (msg.what) {
        case MSG_HOT_CHECK: {
          ((TGMessage) msg.obj).checkHotTimer();
          break;
        }
      }
    }
  }

  // Bubbles

  public final boolean useBubbles () {
    return manager().useBubbles();
  }

  /** TGx101 (4PDA request 2026-10-04): MagiX → «Hide reactions under channel posts» */
  private static boolean tgx101HideReactions (TdApi.Message msg) {
    if (msg == null) return false;
    org.thunderdog.challegram.unsorted.Settings s = org.thunderdog.challegram.unsorted.Settings.instance();
    return s.tgx101HideAllReactions() || (msg.isChannelPost && s.tgx101HideChannelReactions());
  }

  final boolean tgx101ReactionsHidden () {
    return tgx101HideReactions(msg);
  }

  final void tgx101HiddenReactionHint (boolean added) {
    int text = added ? R.string.Tgx101ReactionAdded : R.string.Tgx101ReactionRemoved;
    View view = findCurrentView();
    if (view != null && androidx.core.view.ViewCompat.isAttachedToWindow(view)) {
      showContentHint(view, null, text).hideDelayed(true, 1500, java.util.concurrent.TimeUnit.MILLISECONDS);
    } else {
      UI.showToast(text, android.widget.Toast.LENGTH_SHORT);
    }
  }

  /** With the setting on only paid ⭐ reactions stay (user 2026-10-04: stars must always remain) */
  private static @Nullable TdApi.MessageReactions tgx101VisibleReactions (TdApi.Message msg, @Nullable TdApi.MessageReactions reactions) {
    if (reactions == null || reactions.reactions == null || !tgx101HideReactions(msg)) return reactions;
    java.util.List<TdApi.MessageReaction> paid = new java.util.ArrayList<>();
    for (TdApi.MessageReaction reaction : reactions.reactions) {
      if (reaction.type.getConstructor() == TdApi.ReactionTypePaid.CONSTRUCTOR) paid.add(reaction);
    }
    if (paid.isEmpty()) return null;
    return new TdApi.MessageReactions(paid.toArray(new TdApi.MessageReaction[0]), reactions.areTags, reactions.paidReactors, reactions.canGetAddedReactions);
  }

  public final boolean useReactionBubbles () {
    return manager().useReactionBubbles() || forceReactionBubbles();
  }

  protected final boolean forceReactionBubbles () {
    return (this instanceof TGMessageService) || (this instanceof TGMessageCall);
  }

  //

  private TdApi.MessageReadDate readDate;

  public final void checkReadDate (RunnableBool after, long timeoutMs) {
    if (readDate != null || (isUnread() && !noUnread())) {
      after.runWithBool(false);
      return;
    }
    if (tgx101MenuPrefetched()) {
      // TGx101: the properties came during the tap's wait — no second round trip just to learn there's no read time
      TdApi.MessageProperties properties = cachedProperties != null ? cachedProperties.get(msg.id) : null;
      if (properties != null && !properties.canGetReadDate) {
        after.runWithBool(false);
        return;
      }
    }
    getMessageProperties(msg.id, properties -> {
      if (properties.canGetReadDate) {
        loadReadDate(after, timeoutMs);
      } else {
        runOnUiThreadOptional(() ->
          after.runWithBool(false)
        );
      }
    });
  }

  private void loadReadDate (RunnableBool after, long timeoutMs) {
    final AtomicBoolean callbackInvoked = new AtomicBoolean();
    if (timeoutMs > 0) {
      runOnUiThreadOptional(() -> {
        if (!callbackInvoked.getAndSet(true)) {
          after.runWithBool(true);
        }
      }, timeoutMs);
    }
    tdlib.send(new TdApi.GetMessageReadDate(msg.chatId, msg.id), (readDate, error) -> {
      if (readDate != null) {
        this.readDate = readDate;
      }
      runOnUiThreadOptional(() -> {
        callbackInvoked.set(true);
        after.runWithBool(false);
      });
    });
  }

  public TdApi.MessageReadDate getReadDate () {
    return readDate;
  }

  public final void loadAvailableReactions (Runnable after) {
    tdlib.send(new TdApi.GetMessageAvailableReactions(msg.chatId, getSmallestId(), 25), (availableReactions, error) -> {
      if (error != null) {
        runOnUiThreadOptional(after);
      } else {
        tdlib.ensureReactionsAvailable(availableReactions, reactionsUpdated -> {
          messageAvailableReactions = availableReactions;
          computeQuickButtons();
          runOnUiThreadOptional(after);
        });
      }
    });
  }

  @AnyThread
  @NonNull
  public TdApi.MessageProperties lastMessageProperties (long messageId) {
    TdApi.MessageProperties properties = cachedProperties != null ? cachedProperties.get(messageId) : null;
    if (properties == null) {
      if (tdlib.inTdlibThread()) {
        Tracer.onTdlibHandlerError(new AssertionError("Can't access message properties here"));
        throw new IllegalStateException();
      }
      properties = tdlib.getMessagePropertiesSync(getChatId(), messageId);
      cacheMessageProperties(messageId, properties);
    }
    return properties;
  }

  private LongSparseArray<TdApi.MessageProperties> cachedProperties;

  @TdlibThread
  private void cacheMessageProperties (long messageId, TdApi.MessageProperties properties) {
    if (cachedProperties == null) {
      cachedProperties = new LongSparseArray<>();
    }
    cachedProperties.put(messageId, properties);
  }

  public void loadAllMessageProperties (@Nullable Runnable after) {
    long[] messageIds = getIds();
    AtomicInteger remaining = new AtomicInteger(messageIds.length);
    for (long messageId : messageIds) {
      getMessageProperties(messageId, properties -> {
        if (remaining.decrementAndGet() <= 0 && after != null) {
          LongSet set = new LongSet(getIds());
          set.removeAll(messageIds);
          if (set.isEmpty()) {
            runOnUiThreadOptional(after);
          } else {
            // Covering the edge-case when album messages were added during the MessageOptions fetch
            loadAllMessageProperties(after);
          }
        }
      });
    }
  }

  @AnyThread
  @NonNull
  public TdApi.MessageProperties lastMessageProperties () {
    return lastMessageProperties(msg.id);
  }

  public final void getMessageProperties (long messageId, @Nullable RunnableData<TdApi.MessageProperties> callback) {
    TdApi.Message msg = getMessage(messageId);
    if (!isRealMessage()) {
      if (callback != null) {
        callback.runWithData(new TdApi.MessageProperties());
      }
      return;
    }
    tdlib().send(new TdApi.GetMessageProperties(msg.chatId, msg.id), (properties, error) -> {
      if (properties != null) {
        cacheMessageProperties(msg.id, properties);
        runOnUiThread(() -> {
          if (callback != null) {
            callback.runWithData(properties);
          }
        });
      }
    });
  }

  public final boolean isCustomEmojiReactionsAvailable () {
    if (messageAvailableReactions == null)
      return false;

    return messageAvailableReactions.allowCustomEmoji;
  }

  public final TdApi.AvailableReaction[] getMessageAvailableReactions () {
    boolean hasPremium = tdlib.hasPremium();
    TdApi.AvailableReactions availableReactions = messageAvailableReactions;
    if (availableReactions == null)
      return null;
    Set<String> addedReactions = new HashSet<>();
    List<TdApi.AvailableReaction> reactions = new ArrayList<>();
    for (TdApi.AvailableReaction reaction : availableReactions.popularReactions) {
      if (TdExt.isUnsupported(reaction.type))
        continue;
      if ((!reaction.needsPremium || hasPremium) && addedReactions.add(TD.makeReactionKey(reaction.type))) {
        reactions.add(reaction);
      }
    }
    for (TdApi.AvailableReaction reaction : availableReactions.topReactions) {
      if (TdExt.isUnsupported(reaction.type))
        continue;
      if ((!reaction.needsPremium || hasPremium) && addedReactions.add(TD.makeReactionKey(reaction.type))) {
        reactions.add(reaction);
      }
    }
    for (TdApi.AvailableReaction reaction : availableReactions.recentReactions) {
      if (TdExt.isUnsupported(reaction.type))
        continue;
      if ((!reaction.needsPremium || hasPremium) && addedReactions.add(TD.makeReactionKey(reaction.type))) {
        reactions.add(reaction);
      }
    }
    if (reactions.isEmpty()) {
      return null;
    }
    List<TdApi.AvailableReaction> sortedReactions = new ArrayList<>(reactions);
    Set<String> activeEmojiReactions = tdlib.getActiveEmojiReactions();
    if (activeEmojiReactions != null && !activeEmojiReactions.isEmpty()) {
      Collections.sort(sortedReactions, (a, b) -> {
        int aPriority = getPriority(a.type);
        int bPriority = getPriority(b.type);
        if (aPriority != bPriority) {
          return aPriority < bPriority ? -1 : 1;
        }
        if (a.type.getConstructor() == TdApi.ReactionTypeEmoji.CONSTRUCTOR) {
          String aEmoji = ((TdApi.ReactionTypeEmoji) a.type).emoji;
          String bEmoji = ((TdApi.ReactionTypeEmoji) b.type).emoji;
          int aIndex = ArrayUtils.indexOf(activeEmojiReactions, aEmoji);
          int bIndex = ArrayUtils.indexOf(activeEmojiReactions, bEmoji);
          boolean aAvailable = aIndex != -1;
          boolean bAvailable = bIndex != -1;
          if (aAvailable != bAvailable) {
            return aAvailable ? -1 : 1;
          }
          if (aIndex != bIndex) {
            return aIndex < bIndex ? -1 : 1;
          }
        }
        return 0;
      });
    }
    // Most used reactions first; stable sort keeps the default order for the rest.
    Map<String, Integer> usage = new HashMap<>(sortedReactions.size());
    for (TdApi.AvailableReaction reaction : sortedReactions) {
      String key = TD.makeReactionKey(reaction.type);
      usage.put(key, Settings.instance().getReactionUsage(key));
    }
    Collections.sort(sortedReactions, (a, b) -> {
      int aPriority = getPriority(a.type);
      int bPriority = getPriority(b.type);
      if (aPriority == 0 || bPriority == 0) {
        return Integer.compare(aPriority, bPriority);
      }
      return Integer.compare(usage.get(TD.makeReactionKey(b.type)), usage.get(TD.makeReactionKey(a.type)));
    });
    return prioritizeElements(sortedReactions.toArray(new TdApi.AvailableReaction[0]), messageReactions.getChosen());
  }

  private static int getPriority (TdApi.ReactionType type) {
    switch (type.getConstructor()) {
      case TdApi.ReactionTypePaid.CONSTRUCTOR:
        return 0;
      case TdApi.ReactionTypeEmoji.CONSTRUCTOR:
        return 1;
      case TdApi.ReactionTypeCustomEmoji.CONSTRUCTOR:
        return 2;
      default:
        Td.assertReactionType_43844388();
        throw Td.unsupported(type);
    }
  }

  private static TdApi.AvailableReaction[] prioritizeElements(TdApi.AvailableReaction[] inputArray, Set<String> set) {
    if (inputArray == null) {
      return null;
    }

    List<TdApi.AvailableReaction> resultList = new ArrayList<>();

    for (TdApi.AvailableReaction element : inputArray) {
      if (set.contains(TD.makeReactionKey(element.type))) {
        resultList.add(element);
      }
    }

    for (TdApi.AvailableReaction element : inputArray) {
      if (!set.contains(TD.makeReactionKey(element.type))) {
        resultList.add(element);
      }
    }

    TdApi.AvailableReaction[] resultArray = new TdApi.AvailableReaction[resultList.size()];
    resultList.toArray(resultArray);

    return resultArray;
  }

  public final boolean needShowReactionPopupPicker () {
    return messageAvailableReactions != null && (
      messageAvailableReactions.allowCustomEmoji ||
        (messageAvailableReactions.popularReactions.length + messageAvailableReactions.recentReactions.length + messageAvailableReactions.topReactions.length > 25)
    );
  }

  // Utils

  public void runOnUiThread (Runnable act) {
    tdlib.ui().post(act);
  }

  public void runOnUiThread (Runnable act, long delayMillis) {
    if (delayMillis > 0) {
      tdlib.ui().postDelayed(act, delayMillis);
    } else {
      tdlib.ui().post(act);
    }
  }

  public void runOnUiThreadOptional (Runnable act) {
    runOnUiThreadOptional(act, 0);
  }

  public void runOnUiThreadOptional (Runnable act, long delayMs) {
    runOnUiThread(() -> {
      if (!isDestroyed()) {
        act.run();
      }
    }, delayMs);
  }

  public void executeOnUiThreadOptional (Runnable act) {
    if (UI.inUiThread()) {
      if (!isDestroyed()) {
        act.run();
      }
    } else {
      runOnUiThreadOptional(act);
    }
  }

  // quick action

  private final ArrayList<SwipeQuickAction> leftActions = new ArrayList<>();
  private final ArrayList<SwipeQuickAction> rightActions = new ArrayList<>();
  private int leftQuickDefaultPosition = 0;
  private int rightQuickDefaultPosition = 0;

  public static class SwipeQuickAction {
    public String text;
    public Drawable icon;
    public Runnable handler;
    public boolean needDelay;
    public boolean isQuickReaction;

    SwipeQuickAction (String text, Drawable icon, Runnable handler, boolean needDelay, boolean isQuickReaction) {
      this.text = text;
      this.icon = icon;
      this.handler = handler;
      this.needDelay = needDelay;
      this.isQuickReaction = isQuickReaction;
    }

    public void onSwipe () {
      handler.run();
    }
  }

  private static Drawable tgx101Icon (int res) {
    return Drawables.get(UI.getResources(), res);
  }

  private boolean tgx101HasText () {
    TdApi.FormattedText text = Td.textOrCaption(getNewestMessage().content);
    return text != null && !StringUtils.isEmpty(text.text);
  }

  /** TGx101: a swipe action that does what the same item of the message menu does */
  private SwipeQuickAction tgx101SwipeAction (int icon, int menuId) {
    return new SwipeQuickAction("", tgx101Icon(icon), () -> messagesController().tgx101RunMessageAction(this, menuId), true, false);
  }

  private long[] getAllMessageIds () {
    TdApi.Message[] all = getAllMessages();
    long[] ids = new long[all.length];
    for (int i = 0; i < all.length; i++) ids[i] = all[i].id;
    return ids;
  }

  private boolean canSendReaction (TdApi.ReactionType reactionType) {
    return canBeReacted() && !tdlib.isSelfChat(msg.chatId) && Td.isAvailable(messageAvailableReactions, reactionType);
  }

  private void computeQuickButtons () {
    if (!UI.inUiThread()) {
      tdlib.ui().post(this::computeQuickButtons);
      return;
    }

    final boolean canReply = Settings.instance().needChatQuickReply() && messagesController().canWriteMessagesOrWaitingForReply() && !messagesController().needTabs() && canReplyTo();
    final boolean canShare = Settings.instance().needChatQuickShare() && !messagesController().isSecretChat() && canBeForwarded();

    leftActions.clear();
    rightActions.clear();
    rightQuickDefaultPosition = 0;

    SwipeQuickAction replyButton = null;
    if (canReply) {
      replyButton = new SwipeQuickAction(replyText, iQuickReply, () -> {
        // TGx101: in an album the reply goes to the photo / video / file the swipe started on (like the official app)
        long childId = combinedMessages != null && combinedMessages.size() > 1 ? findMessageIdUnder(mInitialTouchX, mInitialTouchY) : 0;
        TdApi.Message child = childId != 0 ? getMessage(childId) : null;
        TdApi.Message message = child != null ? child : getNewestMessage();
        getMessageProperties(message.id, properties -> {
          runOnUiThreadOptional(() -> {
            if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("swipe reply: reply bar for message " + message.id + (child != null ? " (in an album)" : ""));
            messagesController().showReply(new MessageWithProperties(message, properties), null, 0, "", true, true);
          });
        });
      }, true, false);
      rightActions.add(replyButton);
    }

    // TGx101 (user 2026-10-06): with the swipe actions on, the column is the user's 9 actions only
    final boolean tgx101Swipe = replyButton != null && Settings.instance().tgx101SwipeActions();
    if (!tgx101Swipe && Settings.instance().needUseQuickTranslation()) {
      if (isTranslated()) {
        rightActions.add(new SwipeQuickAction(translateStopText, iQuickStopTranslate, () -> {
          stopTranslated();
        }, true, false));
      } else if (isTranslatable() && translationStyleMode() != Settings.TRANSLATE_MODE_NONE) {
        rightActions.add(new SwipeQuickAction(translateText, iQuickTranslate, () -> {
          messagesController().startTranslateMessages(this);
        }, true, false));
      }
    }

    final String[] quickReactions = Settings.instance().getQuickReactions(tdlib);
    final boolean swipeReactions = Settings.instance().tgx101SwipeReactions(); // TGx101: off — the swipe only replies
    for (int a = 0; a < quickReactions.length; a++) {
      final String reactionString = quickReactions[a];
      TdApi.ReactionType reactionType = TD.toReactionType(reactionString);
      final boolean canReact = canSendReaction(reactionType);
      final TGReaction reactionObj = tdlib.getReaction(reactionType);
      if (reactionObj != null && canReact) {
        final TGReaction.ReactionDrawable reactionDrawable = new TGReaction.ReactionDrawable(reactionObj, Screen.dp(48), Screen.dp(48));
        reactionDrawable.setComplexReceiver(currentComplexReceiver);

        final boolean isOdd = a % 2 == 1;
        final SwipeQuickAction quickReaction = new SwipeQuickAction(reactionObj.getTitle(), reactionDrawable, () -> {
          boolean hasReaction = messageReactions.hasReaction(reactionType);
          if (Config.DISABLE_ANONYMOUS_NON_OWNER_REACTIONS && !hasReaction && tdlib.isAnonymousAdminNonCreator(msg.chatId)) {
            showContentHint(findCurrentView(), null, R.string.error_ANONYMOUS_REACTIONS_DISABLED);
          } else if (!Config.PROTECT_ANONYMOUS_REACTIONS || hasReaction || !canGetAddedReactions() || messagesController().callNonAnonymousProtection(getId() + reactionObj.hashCode(), null)) {
            if (messageReactions.toggleReaction(reactionType, false, false, handler(findCurrentView(), null, () -> {}))) {
              scheduleSetReactionAnimation(new NextReactionAnimation(reactionObj, NextReactionAnimation.TYPE_QUICK));
            }
          }
        }, false, true);

        if (!swipeReactions || tgx101Swipe) {
          continue;
        }
        if (isOdd) {
          rightQuickDefaultPosition += 1;
          rightActions.add(0, quickReaction);
        } else {
          rightActions.add(quickReaction);
        }
      }
    }



    // TGx101 (user 2026-10-05, exteraGram variant 1; 2026-10-06: 9 actions, order and visibility in MagiX): a column
    // on the right with «Reply» on a plain swipe; moving the finger up or down picks the others. Icons only.
    if (tgx101Swipe) {
      final boolean isSent = !isNotSent();
      final SwipeQuickAction reply = replyButton;
      rightActions.clear();
      for (String entry : org.thunderdog.challegram.ui.Tgx101BarOrder.getOrder(org.thunderdog.challegram.ui.Tgx101BarOrder.BAR_SWIPE)) {
        if (entry.startsWith("-")) continue;
        SwipeQuickAction action = null;
        switch (entry) {
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_REPLY:
            action = reply;
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_FORWARD:
            if (isSent && canBeForwarded() && !messagesController().isSecretChat()) action = tgx101SwipeAction(R.drawable.baseline_forward_24, R.id.btn_messageShare);
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_SAVE:
            if (isSent && canBeForwarded() && !messagesController().isSecretChat()) {
              action = new SwipeQuickAction(Lang.getString(R.string.Tgx101SwipeSave), tgx101Icon(R.drawable.baseline_bookmark_24), () ->
                tdlib.send(new TdApi.ForwardMessages(tdlib.selfChatId(), null, msg.chatId, getAllMessageIds(), null, false, false), (result, error) -> {
                  // the «Saved» banner says it (unless it's turned off in the Saved settings)
                  if (error == null && Tgx101SavedStore.get(tdlib).bannerOff()) UI.showToast(R.string.Tgx101SwipeSaved, android.widget.Toast.LENGTH_SHORT);
                  else if (error == null) Tgx101SavedStore.onSavedResult(tdlib, result);
                }), true, false);
            }
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_COPY:
            if (canBeSaved() && tgx101HasText()) action = tgx101SwipeAction(R.drawable.baseline_content_copy_24, R.id.btn_messageCopy);
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_PIN:
            if (isSent && canBePinned() && messagesController().canPinAnyMessage(true)) {
              boolean pinned = getPinnedMessageCount() > 0;
              action = tgx101SwipeAction(pinned ? R.drawable.deproko_baseline_pin_undo_24 : R.drawable.deproko_baseline_pin_24, pinned ? R.id.btn_messageUnpin : R.id.btn_messagePin);
            }
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_TRANSLATE:
            if (isTranslated()) {
              action = tgx101SwipeAction(R.drawable.baseline_translate_off_24, R.id.btn_chatTranslateOff);
            } else if (isTranslatable() && translationStyleMode() != Settings.TRANSLATE_MODE_NONE) {
              action = tgx101SwipeAction(R.drawable.baseline_translate_24, R.id.btn_chatTranslate);
            }
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_EDIT:
            if (isSent && canEditText()) action = tgx101SwipeAction(R.drawable.baseline_edit_24, R.id.btn_messageEdit);
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_SELECT:
            if (canBeSelected()) action = tgx101SwipeAction(R.drawable.baseline_playlist_add_check_24, R.id.btn_messageSelect);
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_DELETE:
            if (canBeDeletedForSomebody()) action = tgx101SwipeAction(R.drawable.baseline_delete_24, R.id.btn_messageDelete);
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_REACTION:
            // TGx101 (user 2026-10-11): reaction №1, the same as the double tap
            if (!isSponsoredMessage() && !isEventLog() && !tdlib.isSelfChat(msg.chatId)) {
              final String[] quick = Settings.instance().getQuickReactions(tdlib);
              final TGReaction first = quick != null && quick.length > 0 ? tdlib.getReaction(TD.toReactionType(quick[0])) : null;
              Drawable icon;
              if (first != null) {
                TGReaction.ReactionDrawable drawable = new TGReaction.ReactionDrawable(first, Screen.dp(48), Screen.dp(48));
                drawable.setComplexReceiver(currentComplexReceiver);
                icon = drawable;
              } else {
                icon = tgx101Icon(R.drawable.baseline_favorite_24);
              }
              action = new SwipeQuickAction(first != null ? first.getTitle() : "", icon, this::tgx101SetFirstQuickReaction, false, first != null);
            }
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_DELETE_ALL:
            if (canBeDeletedForSomebody()) {
              action = new SwipeQuickAction("", tgx101Icon(R.drawable.baseline_delete_forever_24), () -> messagesController().tgx101ConfirmDeleteForAll(this), true, false);
            }
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_LINK:
            if (isSent && tdlib.canCopyPostLink(msg)) action = tgx101SwipeAction(R.drawable.baseline_link_24, R.id.btn_messageCopyLink);
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_SAVE_FILE:
            if (isSent && canBeSaved() && org.thunderdog.challegram.component.chat.MessageView.Tgx101MessageMenuHelper.hasSavableFile(getAllMessages())) {
              action = tgx101SwipeAction(R.drawable.baseline_file_download_24, R.id.btn_tgx101DownloadSave);
            }
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_MARK:
            if (tgx101CanMark()) action = tgx101SwipeAction(R.drawable.tgx101_flag_24, R.id.btn_tgx101Mark);
            break;
          case org.thunderdog.challegram.ui.Tgx101BarOrder.SWIPE_REPORT:
            if (canBeReported()) action = tgx101SwipeAction(R.drawable.baseline_report_24, R.id.btn_messageReport);
            break;
        }
        if (action != null) rightActions.add(action);
      }
      rightQuickDefaultPosition = Math.max(0, rightActions.indexOf(reply));
    }

    if (canShare) {
      leftActions.add(new SwipeQuickAction(shareText, iQuickShare, () -> {
        messagesController().shareMessages(getAllMessages(), false);
      }, true, false));
    }
  }

  // TGx101: reaction №1 of the quick reactions, set by a double tap on the message

  /** TGx101: the message's available reactions are loaded lazily (by the menu); a double tap starts loading them on the first tap */
  public boolean tgx101CanTryDoubleTapReaction () {
    return !isSponsoredMessage() && !isEventLog();
  }

  /** TGx101: whether a double tap with this action means anything for this message (otherwise a tap opens the menu at once) */
  public boolean tgx101CanDoubleTap (int action) {
    if (isSponsoredMessage() || isEventLog()) {
      return false;
    }
    switch (action) {
      case Settings.DOUBLE_TAP_REACTION:
        return true;
      case Settings.DOUBLE_TAP_TRANSLATE:
        if (isTranslated()) return true;
        if (translationStyleMode() == Settings.TRANSLATE_MODE_NONE) return false;
        if (textToTranslate == null) {
          // (user 2026-10-20 «двойной тап не сработал с первого раза», log 14:01–14:02) the text to translate was only
          // looked up by the message menu — before it a tap on a fresh message opened the menu at once
          return !Td.isEmpty(getTextToTranslateImpl()) && (flags & FLAG_UNSUPPORTED) == 0;
        }
        return isTranslatable();
      case Settings.DOUBLE_TAP_SAVE:
        return !isNotSent() && canBeForwarded() && !messagesController().isSecretChat();
      case Settings.DOUBLE_TAP_DELETE_ALL:
        return canBeDeletedForSomebody();
    }
    return false;
  }

  public boolean tgx101OnDoubleTap (int action) {
    switch (action) {
      case Settings.DOUBLE_TAP_REACTION:
        return tgx101SetFirstQuickReaction();
      case Settings.DOUBLE_TAP_TRANSLATE:
        org.thunderdog.challegram.Tgx101Diag.mark("double tap: translate " + (isTranslated() ? "off" : "on"));
        if (!isTranslated() && textToTranslate == null) {
          checkTranslatableText(() -> {
            if (isTranslatable()) messagesController().tgx101RunMessageAction(this, R.id.btn_chatTranslate);
          });
          return true;
        }
        return messagesController().tgx101RunMessageAction(this, isTranslated() ? R.id.btn_chatTranslateOff : R.id.btn_chatTranslate);
      case Settings.DOUBLE_TAP_SAVE:
        org.thunderdog.challegram.Tgx101Diag.mark("double tap: save to Saved Messages");
        return messagesController().tgx101RunMessageAction(this, R.id.btn_tgx101SaveFavorite);
      case Settings.DOUBLE_TAP_DELETE_ALL:
        org.thunderdog.challegram.Tgx101Diag.mark("double tap: delete, asking");
        messagesController().tgx101ConfirmDeleteForAll(this);
        return true;
    }
    return false;
  }

  public boolean tgx101CanDeleteForAll () {
    return lastMessageProperties().canBeDeletedForAllUsers;
  }

  public void tgx101PrefetchAvailableReactions () {
    if (Td.isEmpty(messageAvailableReactions)) {
      loadAvailableReactions(() -> { });
    }
  }

  // TGx101 (user 2026-10-29 «меню — тоже нужно делать, но чтобы ничего не сломалось»): the menu waited for three
  // requests one after another (properties → reactions → read date), each a round trip to TDLib and back. They are
  // asked for during the double-tap wait instead; the menu takes what came if it is from this same tap
  private long tgx101MenuPrefetchStart, tgx101MenuPrefetchReady;
  private int tgx101MenuPrefetchToken;
  private static final long TGX101_MENU_PREFETCH_FRESH = 2000;

  /** The count of who has seen it, asked for with the rest of the menu's data, so that the menu opens with it in place */
  public volatile TdApi.MessageViewers tgx101Viewers;

  /** Asks for what the message menu needs; called at the first tap, while a second one is awaited */
  public void tgx101PrefetchMenu () {
    final int token = ++tgx101MenuPrefetchToken;
    if (canGetViewers() && !isUnread() && !noUnread()) {
      tdlib.send(new TdApi.GetMessageViewers(getChatId(), getId()), (viewers, error) -> {
        if (viewers != null) tgx101Viewers = viewers;
      });
    }
    tgx101MenuPrefetchStart = android.os.SystemClock.uptimeMillis();
    tgx101MenuPrefetchReady = 0;
    final AtomicInteger left = new AtomicInteger(2);
    final Runnable done = () -> {
      if (left.decrementAndGet() == 0 && token == tgx101MenuPrefetchToken) {
        tgx101MenuPrefetchReady = android.os.SystemClock.uptimeMillis();
        org.thunderdog.challegram.Tgx101Diag.mark("menu: data asked for during the wait, ready in " + (tgx101MenuPrefetchReady - tgx101MenuPrefetchStart) + " ms");
      }
    };
    loadAllMessageProperties(() -> {
      // the read time, when there can be one: the menu's own check then finds it at once
      TdApi.MessageProperties properties = cachedProperties != null ? cachedProperties.get(msg.id) : null;
      if (properties != null && properties.canGetReadDate && readDate == null && !(isUnread() && !noUnread())) {
        tdlib.send(new TdApi.GetMessageReadDate(msg.chatId, msg.id), (readDate, error) -> {
          if (readDate != null) {
            this.readDate = readDate;
          }
        });
      }
      done.run();
    });
    loadAvailableReactions(done);
    checkTranslatableText(() -> { }); // the language is detected once and kept
  }

  private boolean tgx101MenuPrefetched () {
    return tgx101MenuPrefetchReady != 0 && android.os.SystemClock.uptimeMillis() - tgx101MenuPrefetchStart < TGX101_MENU_PREFETCH_FRESH;
  }

  /** Properties and reactions for the message menu: from the tap's wait when they came, else asked for now */
  public void tgx101LoadForMenu (Runnable after) {
    if (tgx101MenuPrefetched()) {
      org.thunderdog.challegram.Tgx101Diag.mark("menu: data from the wait");
      after.run();
      return;
    }
    final long start = android.os.SystemClock.uptimeMillis();
    loadAllMessageProperties(() -> loadAvailableReactions(() -> {
      org.thunderdog.challegram.Tgx101Diag.mark("menu: data loaded in " + (android.os.SystemClock.uptimeMillis() - start) + " ms");
      after.run();
    }));
  }

  /** TGx101: Telegram can sum this post up (TGMessageText) */
  public boolean tgx101CanSummarize () {
    return false;
  }

  public boolean tgx101SummaryShown () {
    return false;
  }

  /** shows / hides the summary; @return handled */
  public boolean tgx101ToggleSummary () {
    return false;
  }

  public boolean tgx101SetFirstQuickReaction () {
    if (Td.isEmpty(messageAvailableReactions)) {
      org.thunderdog.challegram.Tgx101Diag.mark("double tap: reactions not loaded yet, loading");
      loadAvailableReactions(() -> {
        if (!Td.isEmpty(messageAvailableReactions)) {
          tgx101SetFirstQuickReactionLoaded();
        }
      });
      return true;
    }
    return tgx101SetFirstQuickReactionLoaded();
  }

  private boolean tgx101SetFirstQuickReactionLoaded () {
    // The swipe actions are built only when a swipe starts, so reaction №1 is resolved here directly
    final String[] quickReactions = Settings.instance().getQuickReactions(tdlib);
    if (quickReactions == null || quickReactions.length == 0) {
      org.thunderdog.challegram.Tgx101Diag.mark("double tap: no quick reactions");
      return false;
    }
    // (user 2026-10-20, log 19:38 «👍 unavailable here»): where the first chosen reaction is not allowed, the next chosen
    // one that is, else the chat's first allowed reaction
    TdApi.ReactionType reactionType = null;
    for (String quick : quickReactions) {
      TdApi.ReactionType type = TD.toReactionType(quick);
      if (type != null && tdlib.getReaction(type) != null && canSendReaction(type)) {
        reactionType = type;
        break;
      }
    }
    if (reactionType == null && canBeReacted() && !tdlib.isSelfChat(msg.chatId) && messageAvailableReactions != null) {
      TdApi.AvailableReaction[][] groups = {messageAvailableReactions.topReactions, messageAvailableReactions.recentReactions, messageAvailableReactions.popularReactions};
      for (TdApi.AvailableReaction[] group : groups) {
        if (group == null) continue;
        for (TdApi.AvailableReaction available : group) {
          if (!available.needsPremium && tdlib.getReaction(available.type) != null) {
            reactionType = available.type;
            break;
          }
        }
        if (reactionType != null) break;
      }
    }
    final TGReaction reactionObj = reactionType != null ? tdlib.getReaction(reactionType) : null;
    if (reactionObj == null) {
      org.thunderdog.challegram.Tgx101Diag.mark("double tap: reaction " + quickReactions[0] + " unavailable here, none other");
      return false;
    }
    boolean hasReaction = messageReactions.hasReaction(reactionType);
    if (Config.DISABLE_ANONYMOUS_NON_OWNER_REACTIONS && !hasReaction && tdlib.isAnonymousAdminNonCreator(msg.chatId)) {
      showContentHint(findCurrentView(), null, R.string.error_ANONYMOUS_REACTIONS_DISABLED);
      return true;
    }
    if (!Config.PROTECT_ANONYMOUS_REACTIONS || hasReaction || !canGetAddedReactions() || messagesController().callNonAnonymousProtection(getId() + reactionObj.hashCode(), null)) {
      if (messageReactions.toggleReaction(reactionType, false, false, handler(findCurrentView(), null, () -> {}))) {
        // (user 2026-10-21 17:09 «реакция выпрыгивает с правой части экрана — должна появляться просто в сообщении»):
        // the swipe's flight from the right edge only for the swipe; a double tap shows it in its place
        scheduleSetReactionAnimation(new NextReactionAnimation(reactionObj, NextReactionAnimation.TYPE_CLICK));
      }
    }
    org.thunderdog.challegram.Tgx101Diag.mark("double tap: reaction " + TD.makeReactionKey(reactionType));
    return true;
  }

  /** TGx101 journal: which kind a swipe action is (no texts of the message) */
  public String tgx101ActionKind (@Nullable SwipeQuickAction action) {
    if (action == null) return "none";
    if (action.isQuickReaction) return "reaction";
    if (action.text != null && action.text.equals(replyText)) return "reply";
    if (action.text != null && action.text.equals(shareText)) return "share";
    return "other";
  }

  /** TGx101 journal (a tester's «свайп на ответ не работает», 2026-12-20): why the swipe to reply is there or not — ids and flags only */
  public String tgx101SwipeState () {
    MessagesController c = messagesController();
    return "message " + getId() + " " + getClass().getSimpleName() + ": canSwipe " + canSwipe() + ", sending " + isSending()
      + ", quick reply setting " + Settings.instance().needChatQuickReply() + ", can write " + (c != null && c.canWriteMessagesOrWaitingForReply())
      + ", tabs " + (c != null && c.needTabs()) + ", can reply " + canReplyTo() + ", own swipe actions " + Settings.instance().tgx101SwipeActions()
      + ", actions left " + leftActions.size() + " right " + rightActions.size() + ", bubbles " + useBubbles();
  }

  public ArrayList<SwipeQuickAction> getLeftQuickReactions () {
    return leftActions;
  }

  public ArrayList<SwipeQuickAction> getRightQuickReactions () {
    return rightActions;
  }

  @Nullable public SwipeQuickAction getQuickAction (boolean isLeft, int index) {
    List<SwipeQuickAction> swipeQuickActions = (isLeft ? leftActions : rightActions);
    return index >= 0 && index < swipeQuickActions.size() ? swipeQuickActions.get(index) : null;
  }

  public int getQuickDefaultPosition (boolean isLeft) {
    return isLeft ? leftQuickDefaultPosition : rightQuickDefaultPosition;
  }

  public int getQuickActionsCount (boolean isLeft) {
    return isLeft ? getLeftQuickReactions().size() : getRightQuickReactions().size();
  }

  public MessageQuickActionSwipeHelper getSwipeHelper () {
    return swipeHelper;
  }



  // Reaction positions and draw

  /** TGx101: a shift of the reactions laid out in the bubble (a round video's text folding into the circle) */
  protected int tgx101ReactionsDx () { return 0; }
  /** TGx101: ≥ 0 — the reactions are drawn twice: at their place in the bubble with this alpha, at the shifted one with the rest */
  protected float tgx101ReactionsFade () { return -1f; }

  private void tgx101DrawReactionsFaded (Canvas c, MessageView view, int x, int y, float alpha) {
    if (alpha <= 0f) return;
    if (alpha >= 1f) { drawReactionsWithBubbles(c, view, x, y); return; }
    int save = android.os.Build.VERSION.SDK_INT >= 21 ?
      c.saveLayerAlpha(0, y - Screen.dp(12f), view.getMeasuredWidth(), y + messageReactions.getAnimatedHeight() + Screen.dp(12f), Math.round(alpha * 255)) :
      c.saveLayerAlpha(0, y - Screen.dp(12f), view.getMeasuredWidth(), y + messageReactions.getAnimatedHeight() + Screen.dp(12f), Math.round(alpha * 255), Canvas.ALL_SAVE_FLAG); // Android 4: the five-argument form is 5.0+
    drawReactionsWithBubbles(c, view, x, y);
    c.restoreToCount(save);
  }
  protected int tgx101ReactionsDy () { return 0; }

  /** TGx101: where the reactions in the bubble stand now, and where they would under a transparent (sticker) bubble */
  protected final int tgx101InlineReactionsX () { return (int) bubblePathRect.left + xReactionBubblePadding; }
  protected final int tgx101InlineReactionsY () { return bottomContentEdge - (int) messageReactions.getAnimatedHeight() - timeAddedHeight - xReactionBubblePaddingBottom; }
  protected final int tgx101StickerReactionsY () {
    int y = (int) (tgx101ItemsBottomEdge() - messageReactions.getAnimatedHeight()) - Screen.dp(6);
    // above the comments' row, as they are drawn: without it they rode over the row and jumped up at the end of the move
    if (commentButton.isVisible() && commentButton.isBubble()) y -= commentButton.getAnimatedHeight(Screen.dp(5), commentButton.getVisibility());
    return y;
  }

  /** «Journal»: the reactions or the comments button stand under a bubble of their own (a round video, a sticker) */
  private boolean tgx101JournalItemsUnderBubble () {
    return tgx101Journal() && !isOutgoing() && useBubbles() && useReactionBubbles() && (useStickerBubbleReactions() || useMediaBubbleReactions()) || (tgx101Journal() && !isOutgoing() && useBubbles() && commentButton.isVisible() && commentButton.isBubble());
  }

  /** Where the reactions and comments under the bubble end: above the journal's stripe, which closes the post */
  private int tgx101ItemsBottomEdge () {
    return findBottomEdge() - (tgx101JournalItemsUnderBubble() ? Screen.dp(TGX101_JOURNAL_STRIPE) : 0);
  }

  /** The widest the content can be laid out */
  protected final int tgx101RealContentMaxWidth () { return pRealContentMaxWidth; }

  private void drawReactionsWithBubbles (Canvas c, MessageView v, int x, int y) {
    messageReactions.drawReactionBubbles(c, v, x, y);
    setLastDrawReactionsPosition(x, y);
  }

  private void drawReactionsWithoutBubbles (Canvas c, int x, int y) {
    setLastDrawReactionsPosition(x, y);
    reactionsCounterDrawable.draw(c, x, y);
  }

  private void setLastDrawReactionsPosition (int lastDrawReactionsX, int lastDrawReactionsY) {
    this.lastDrawReactionsX = lastDrawReactionsX;
    this.lastDrawReactionsY = lastDrawReactionsY;
  }

  private Point getReactionPosition (TGReaction reaction) {
    final int reactionsDrawMode = getReactionsDrawMode();

    if (reactionsDrawMode == REACTIONS_DRAW_MODE_BUBBLE) {
      int x = lastDrawReactionsX + messageReactions.getReactionBubbleX(reaction) + TGReactions.getReactionImageSize() / 2 - Screen.dp(1);
      int y = lastDrawReactionsY + messageReactions.getReactionBubbleY(reaction) + TGReactions.getReactionBubbleHeight() / 2;
      return new Point(x, y);
    } else if (reactionsDrawMode == REACTIONS_DRAW_MODE_ONLY_ICON) {
      int x = lastDrawReactionsX - Screen.dp(7);
      int y = lastDrawReactionsY;
      return new Point(x, y);
    } else if (reactionsDrawMode == REACTIONS_DRAW_MODE_FLAT) {
      int x = (int) (lastDrawReactionsX + Screen.dp(6) + Screen.dp(15) * MathUtils.clamp(messageReactions.getReactionPositionInList(reaction.type), 0, 2));
      int y = lastDrawReactionsY;
      return new Point(x, y);
    }

    return new Point(Screen.currentWidth(), 0);
  }

  private int getReactionsDrawMode () {
    if (useReactionBubbles()) {
      return REACTIONS_DRAW_MODE_BUBBLE;
    }

    boolean headerEnabled = BitwiseUtils.hasFlag(flags, FLAG_HEADER_ENABLED);
    boolean isUserChat = tdlib.isUserChat(getChatId());

    if (!useBubbles() && (isChannel() || (!headerEnabled && !isUserChat))) {
      return REACTIONS_DRAW_MODE_ONLY_ICON;
    }

    return REACTIONS_DRAW_MODE_FLAT;
  }

  private Counter getReactionsOnlyIconCounter () {
    if (shrinkedReactionsCounter != null) {
      return shrinkedReactionsCounter;
    }

    shrinkedReactionsCounter = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .callback(this)
      .colorSet(() -> messageReactions.hasChosen() ? Theme.getColor(ColorId.badge) : Theme.getColor(ColorId.iconLight))
      .drawable(R.drawable.baseline_favorite_14, 14f, 0f, Gravity.CENTER_HORIZONTAL)
      .build();

    shrinkedReactionsCounter.showHide(messageReactions.getTotalCount() > 0, false);
    shrinkedReactionsCounter.setMuted(!messageReactions.hasChosen(), false);

    return shrinkedReactionsCounter;
  }

  private Counter getReactionsCounter () {
    if (reactionsCounter != null) {
      return reactionsCounter;
    }

    reactionsCounter = new Counter.Builder()
      .noBackground()
      .allBold(false)
      .callback(this)
      .textSize(useBubbles() ? 11f : 12f)
      .colorSet(() -> messageReactions.hasChosen() ? Theme.getColor(ColorId.badge) : this.getTimePartTextColor())
      .build();

    int count = messageReactions.getTotalCount();
    if (tdlib.isUserChat(msg.chatId) && messageReactions.getReactions() != null && (count == 1 || Td.reactionTypesCount(messageReactions.getReactions()) > 1)) {
      count = 0;
    }
    reactionsCounter.setCount(count, !messageReactions.hasChosen(), false);

    return reactionsCounter;
  }

  // Set Reaction Animations

  @Nullable private NextReactionAnimation nextSetReactionAnimation;
  @Nullable private TdApi.UnreadReaction[] savedUnreadReactions;
  private boolean setReactionAnimationReadyToPlay = false;
  private boolean setReactionAnimationNowPlaying = false;
  private boolean needHighlightUnreadReactions = false;

  /** TGx101 (user 2026-11-24 «убери вообще» — the like flying from under the finger to the message): a reaction picked
   *  in the menu shows in its place, as the double tap's */
  public void tgx101ScheduleReactionInPlace (TGReaction reaction) {
    scheduleSetReactionAnimation(new NextReactionAnimation(reaction, NextReactionAnimation.TYPE_CLICK));
  }

  /** TGx101 (user 2026-11-24, the reference recorded: a reaction held in the menu) a big reaction: the emoji plays large
   *  over the message with its effect around it, then stays on the message as the reaction (switch «Эффекты больших смайлов») */
  public void tgx101PlayBigReaction (TGReaction reaction) {
    if (!Settings.instance().tgx101EmojiEffects() || reaction == null) return;
    View view = findCurrentView();
    if (view == null) return;
    int[] loc = new int[2];
    view.getLocationOnScreen(loc);
    final Point center = new Point(Math.round(Screen.currentWidth() * .42f), loc[1] + Math.min(view.getHeight(), Screen.dp(180f)) / 2);
    TGStickerObj big = reaction.newCenterAnimationSicker();
    if (big != null) {
      context().reactionsOverlayManager().addOverlay(
        new ReactionsOverlayView.ReactionInfo(context().reactionsOverlayManager())
          .setSticker(big, true)
          .setPosition(center, Screen.dp(150f))
      );
    }
    reaction.withEffectAnimation(effect -> {
      if (effect == null || isDestroyed()) return;
      context().reactionsOverlayManager().addOverlay(
        new ReactionsOverlayView.ReactionInfo(context().reactionsOverlayManager())
          .setSticker(effect, true)
          .setPosition(center, Screen.dp(330f))
      );
    });
    org.thunderdog.challegram.Tgx101Diag.mark("reaction: big, played over the message");
  }

  public void scheduleSetReactionAnimationFromBottomSheet (TGReaction reaction, Point startPos) {
    NextReactionAnimation animation = new NextReactionAnimation(reaction, NextReactionAnimation.TYPE_BOTTOM_SHEET);
    animation.setStartPosition(startPos);
    scheduleSetReactionAnimation(animation);
  }

  public void scheduleSetReactionAnimationFullscreenFromBottomSheet (TGReaction reaction, Point startPos) {
    NextReactionAnimation animation = new NextReactionAnimation(reaction, NextReactionAnimation.TYPE_BOTTOM_SHEET_FULLSCREEN);
    animation.setStartPosition(startPos);
    scheduleSetReactionAnimation(animation);
  }

  private void scheduleSetReactionAnimation (NextReactionAnimation animation) {
    if (setReactionAnimationNowPlaying) {
      return;
    }

    nextSetReactionAnimation = animation;
    invalidate(true);
  }

  public void cancelScheduledSetReactionAnimation () {
    clearSetReactionAnimation();
  }

  private void clearSetReactionAnimation () {
    setReactionAnimationNowPlaying = false;
    setReactionAnimationReadyToPlay = false;
    nextSetReactionAnimation = null;
  }

  private void startReactionAnimationIfNeeded () {
    if (nextSetReactionAnimation == null || setReactionAnimationNowPlaying) {
      return;
    }

    setReactionAnimationReadyToPlay = true;
    invalidate();
  }

  private void startSetReactionAnimationIfReady () {
    if (!setReactionAnimationReadyToPlay || setReactionAnimationNowPlaying) {
      return;
    }

    if (nextSetReactionAnimation == null) {
      clearSetReactionAnimation();
      return;
    }

    View view = findCurrentView();
    if (view == null) {
      clearSetReactionAnimation();
      return;
    }

    setReactionAnimationNowPlaying = true;

    TGReaction reaction = nextSetReactionAnimation.reaction;
    Point reactionPosition = getReactionPosition(reaction);

    int[] positionCords = new int[2];
    view.getLocationOnScreen(positionCords);

    int finishX = positionCords[0] + reactionPosition.x;
    int finishY = positionCords[1] + reactionPosition.y;

    TGReactions.MessageReactionEntry entry = messageReactions.getMessageReactionEntry(reaction.key);
    if (entry != null) {
      TdApi.MessageReaction messageReaction = entry.getMessageReaction();
      if (messageReaction.totalCount == 1 && messageReaction.isChosen) {
        entry.setHidden(true);
        entry.prepareAnimation();
      }
    }

    if (nextSetReactionAnimation.type == NextReactionAnimation.TYPE_CLICK) {
      onQuickReactionAnimationFinish();
    } else if (nextSetReactionAnimation.type == NextReactionAnimation.TYPE_QUICK) {
      int startX = positionCords[0];
      int startY = positionCords[1] + view.getMeasuredHeight() / 2;
      if (useBubbles()) {
        final int top = topContentEdge;
        final int bottom = bottomContentEdge;
        final int height = bottom - top;
        if (!Lang.rtl()) {
          startX += view.getMeasuredWidth() - Screen.dp(BUBBLE_MOVE_MAX) / 2;
        } else {
          startX += Screen.dp(BUBBLE_MOVE_MAX) / 2;
        }
        startX -= translation;
        startY = positionCords[1] + top + height / 2;
      } else {
        if (!Lang.rtl()) {
          startX += Screen.dp(BUBBLE_MOVE_MAX) / 2;
        } else {
          startX += view.getMeasuredWidth() - Screen.dp(BUBBLE_MOVE_MAX) / 2;
        }

        // FIXME: rely on dp, not on px
        if (height > 256) {
          startY = (int) (positionCords[1] + (mInitialTouchY - getHeaderPadding() + xHeaderPadding));
        }
      }

      context().reactionsOverlayManager().addOverlay(
        new ReactionsOverlayView.ReactionInfo(context().reactionsOverlayManager())
          .setSticker(nextSetReactionAnimation.reaction.staticCenterAnimationSicker(), false)
          .setAnimationEndListener(this::onQuickReactionAnimationFinish)
          .setRepaintingColorIds(ColorId.text, ColorId.text)
          .setAnimatedPosition(
            new Point(startX, startY),
            new Point(finishX, finishY),
            Screen.dp(40),
            Screen.dp(useReactionBubbles() ? 32 : 24),
            new QuickReactionAnimatedPositionProvider(),
            MessagesRecyclerView.ITEM_ANIMATOR_DURATION + 210
          )
          .setAnimatedPositionOffsetProvider(new QuickReactionAnimatedPositionOffsetProvider())
      );
    } else if (nextSetReactionAnimation.type == NextReactionAnimation.TYPE_BOTTOM_SHEET && nextSetReactionAnimation.startPosition != null) {
      int startX = nextSetReactionAnimation.startPosition.x;
      int startY = nextSetReactionAnimation.startPosition.y;
      context().reactionsOverlayManager().addOverlay(
        new ReactionsOverlayView.ReactionInfo(context().reactionsOverlayManager())
          .setSticker(nextSetReactionAnimation.reaction.staticCenterAnimationSicker(), false)
          .setAnimationEndListener(this::onQuickReactionAnimationFinish)
          .setRepaintingColorIds(ColorId.text, ColorId.text)
          .setAnimatedPosition(
            new Point(startX, startY),
            new Point(finishX, finishY),
            Screen.dp(40),
            Screen.dp(useReactionBubbles() ? 32 : 24),
            new QuickReactionAnimatedPositionProvider(Screen.dp(80)),
            MessagesRecyclerView.ITEM_ANIMATOR_DURATION + 210
          )
          .setAnimatedPositionOffsetProvider(new QuickReactionAnimatedPositionOffsetProvider())
      );
    } else if (nextSetReactionAnimation.type == NextReactionAnimation.TYPE_BOTTOM_SHEET_FULLSCREEN && nextSetReactionAnimation.startPosition != null) {
      int startX = nextSetReactionAnimation.startPosition.x;
      int startY = nextSetReactionAnimation.startPosition.y;

      reaction.withEffectAnimation(effectAnimation -> {
        final QuickReactionAnimatedPositionOffsetProvider offsetProvider = new QuickReactionAnimatedPositionOffsetProvider();
        final Runnable finishRunnable = () -> {
          Point p = new Point();
          offsetProvider.getOffset(p);
          context().replaceReactionPreviewCords(finishX + p.x, finishY + p.y);
          context().closeStickerPreview();
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            onQuickReactionAnimationFinish(view.isAttachedToWindow());
          } else {
            onQuickReactionAnimationFinish();
          }
        };
        final CancellableRunnable finishAnimation = new CancellableRunnable() {
          @Override
          public void act () {
            finishRunnable.run();
          }
        };

        if (effectAnimation != null && effectAnimation.getFullAnimation() != null) {
          effectAnimation.getFullAnimation().setPlayOnce(true);
          effectAnimation.getFullAnimation().setLooped(false);
          effectAnimation.getFullAnimation().addLoopListener(() -> {
            if (nextSetReactionAnimation != null) {
              nextSetReactionAnimation.fullscreenEffectFinished = true;
              if (nextSetReactionAnimation.fullscreenEmojiFinished) {
                finishAnimation.cancel();
                tdlib().ui().postDelayed(finishRunnable, 180l);
              }
            }
          });
        } else {
          nextSetReactionAnimation.fullscreenEffectFinished = true;
        }

        TGStickerObj activateAnimation = nextSetReactionAnimation.reaction.activateAnimationSicker();
        final GifFile activateFullAnimation = activateAnimation.getFullAnimation();
        if (activateAnimation.getFullAnimation() != null) {
          if (!activateAnimation.isCustomReaction()) {
            activateAnimation.getFullAnimation().setPlayOnce(true);
            activateAnimation.getFullAnimation().setLooped(false);
          }
          activateAnimation.getFullAnimation().addLoopListener(() -> {
            if (nextSetReactionAnimation != null) {
              nextSetReactionAnimation.fullscreenEmojiFinished = true;
              if (nextSetReactionAnimation.fullscreenEffectFinished) {
                finishAnimation.cancel();
                tdlib().ui().postDelayed(finishRunnable, 180l);
              }
            }
          });
          activateFullAnimation.setOnTotalFrameCountLoadListener(() -> {
            if (nextSetReactionAnimation != null && !activateFullAnimation.hasFrame(1)) {
              nextSetReactionAnimation.fullscreenEmojiFinished = true;
              if (nextSetReactionAnimation.fullscreenEffectFinished) {
                finishAnimation.cancel();
                tdlib().ui().postDelayed(finishRunnable, 180l);
              }
            }
          });
        } else {
          nextSetReactionAnimation.fullscreenEmojiFinished = true;
        }

        context().openReactionPreview(tdlib, null, reaction, effectAnimation, startX, startY, Screen.dp(30), -1, true);
        tdlib().ui().postDelayed(finishAnimation, 7500l);
      });
    }
  }

  public void onQuickReactionAnimationFinish () {
    onQuickReactionAnimationFinish(true);
  }

  public void onQuickReactionAnimationFinish (boolean needPlayEffectAnimation) {
    if (nextSetReactionAnimation == null) {
      clearSetReactionAnimation();
      return;
    }

    if (needPlayEffectAnimation) {
      vibrate();
      startReactionBubbleAnimation(nextSetReactionAnimation.reaction.type);
    }
    clearSetReactionAnimation();
  }

  public void startReactionBubbleAnimation (TdApi.ReactionType reactionType) {
    View view = findCurrentView();
    TGReaction tgReaction = tdlib.getReaction(reactionType);
    if (tgReaction == null || view == null) {
      return;
    }

    Point reactionPosition = getReactionPosition(tgReaction);

    int[] positionCords = new int[2];
    view.getLocationOnScreen(positionCords);
    int bubbleX = positionCords[0] + reactionPosition.x;
    int bubbleY = positionCords[1] + reactionPosition.y;

    messageReactions.startAnimation(tgReaction.key);
    RunnableData<TGStickerObj> act = overlaySticker -> {
      context().reactionsOverlayManager().addOverlay(
        new ReactionsOverlayView.ReactionInfo(context().reactionsOverlayManager())
          .setSticker(overlaySticker, true)
          .setRepaintingColorIds(ColorId.text, ColorId.text)
          .setUseDefaultSprayAnimation(tgReaction.isCustom())
          .setEmojiStatusEffect(tgReaction.isCustom() ? tgReaction.newCenterAnimationSicker() : null)
          .setPosition(new Point(bubbleX, bubbleY), Screen.dp(90))
          .setAnimatedPositionOffsetProvider(new QuickReactionAnimatedPositionOffsetProvider())
      );
    };
    TGStickerObj overlaySticker = tgReaction.newAroundAnimationSicker();
    if (overlaySticker != null && !Config.TEST_GENERIC_REACTION_EFFECTS) {
      act.runWithData(overlaySticker);
    } else {
      tdlib.pickRandomGenericOverlaySticker(sticker -> {
        if (sticker != null) {
          TGStickerObj genericOverlaySticker = new TGStickerObj(tdlib, sticker, null, sticker.fullType)
            .setReactionType(tgReaction.type);
          executeOnUiThreadOptional(() ->
            act.runWithData(genericOverlaySticker)
          );
        }
      });
    }
  }


  private boolean readyHighlightUnreadReactions = false;
  private void highlightUnreadReactionsIfNeeded () {
    if (readyHighlightUnreadReactions) {
      highlightUnreadReactionsImpl();
      readyHighlightUnreadReactions = false;
    } else if (needHighlightUnreadReactions) {
      readyHighlightUnreadReactions = true;
      invalidate();
    }
  }

  private void highlightUnreadReactions () {
    needHighlightUnreadReactions = true;
    if (combinedMessages != null) {
      for (TdApi.Message message : combinedMessages) {
        if (message.unreadReactions != null && message.unreadReactions.length > 0) {
          savedUnreadReactions = message.unreadReactions;
          break;
        }
      }
    } else {
      savedUnreadReactions = msg.unreadReactions;
    }
    invalidate();
  }

  private void highlightUnreadReactionsImpl () {
    if (savedUnreadReactions == null || savedUnreadReactions.length == 0) {
      return;
    }

    Set<String> reactionKeys = new HashSet<>();
    ArrayList<TdApi.UnreadReaction> reactions = new ArrayList<>();
    for (TdApi.UnreadReaction unreadReaction : savedUnreadReactions) {
      if (reactionKeys.add(TD.makeReactionKey(unreadReaction.type))) {
        reactions.add(unreadReaction);
      }
    }

    for (TdApi.UnreadReaction reaction : reactions) {
      // TODO support reaction.isBig
      startReactionBubbleAnimation(reaction.type);
    }

    needHighlightUnreadReactions = false;
    savedUnreadReactions = null;
  }

  private static class NextReactionAnimation {
    public static final int TYPE_QUICK = 0;
    public static final int TYPE_CLICK = 3;
    public static final int TYPE_BOTTOM_SHEET = 1;
    public static final int TYPE_BOTTOM_SHEET_FULLSCREEN = 2;
    public final int type;
    public final TGReaction reaction;

    @Nullable public Point startPosition;
    public boolean fullscreenEffectFinished = false;
    public boolean fullscreenEmojiFinished = false;

    public NextReactionAnimation (TGReaction reaction, int type) {
      this.reaction = reaction;
      this.type = type;
    }

    public NextReactionAnimation setStartPosition (Point startPosition) {
      this.startPosition = startPosition;
      return this;
    }
  }

  public static class QuickReactionAnimatedPositionProvider implements ReactionsOverlayView.AnimatedPositionProvider {
    private final int jumpHeight;

    public QuickReactionAnimatedPositionProvider () {
      this.jumpHeight = Screen.dp(20);
    }

    public QuickReactionAnimatedPositionProvider (int jumpHeight) {
      this.jumpHeight = jumpHeight;
    }

    @Override
    public void getPosition (ReactionsOverlayView.ReactionInfo reactionInfo, float factor, Rect outPosition) {
      Rect startPosition = reactionInfo.getStartPosition();
      Rect finishPosition = reactionInfo.getFinishPosition();
      if (startPosition == null || finishPosition == null) {
        return;
      }

      float positionFactor = factor; // MathUtils.clamp(factor / 0.9f);
      float scaleFactor = 1f; // - MathUtils.clamp((factor - .9f) * 10f);

      float jumpFactor = -4f * (positionFactor - 0.5f) * (positionFactor - 0.5f) + 1f;
      int yAdd = (int) (-jumpHeight * jumpFactor);

      int width = (int) ((startPosition.width() + (finishPosition.width() - startPosition.width()) * positionFactor) * scaleFactor);
      int height = (int) ((startPosition.height() + (finishPosition.height() - startPosition.height()) * positionFactor) * scaleFactor);
      int x = (int) (startPosition.centerX() + (finishPosition.centerX() - startPosition.centerX()) * positionFactor);
      int y = (int) (startPosition.centerY() + (finishPosition.centerY() - startPosition.centerY()) * positionFactor) + yAdd;
      outPosition.set(x - width / 2, y - height / 2, x + width / 2, y + height / 2);
    }
  }

  private class QuickReactionAnimatedPositionOffsetProvider implements ReactionsOverlayView.AnimatedPositionOffsetProvider {
    private final int startX;
    private final int startY;
    private final int startH;

    public QuickReactionAnimatedPositionOffsetProvider () {
      this.startX = lastDrawReactionsX;
      this.startY = lastDrawReactionsY;
      this.startH = height;
    }

    @Override
    public void getOffset (Point p) {
      p.x = lastDrawReactionsX - startX + (int) translation;
      p.y = lastDrawReactionsY - startY + (startH - height);
    }
  }

  // Set reaction handlers

  private Client.ResultHandler handler (@Nullable View v, @Nullable TGReactions.MessageReactionEntry entry, Runnable onSuccess) {
    return object -> {
      switch (object.getConstructor()) {
        case TdApi.Ok.CONSTRUCTOR:
          tdlib.ui().post(onSuccess);
          break;
        case TdApi.Error.CONSTRUCTOR:
          tdlib.ui().post(() -> onSendError(v, entry, (TdApi.Error) object));
          cancelScheduledSetReactionAnimation();
          break;
      }
    };
  }

  private void onSendError (@Nullable View v, @Nullable TGReactions.MessageReactionEntry entry, TdApi.Error error) {
    if (v == null || entry == null || !androidx.core.view.ViewCompat.isAttachedToWindow(v) || messageReactions.getMessageReactionEntry(TD.makeReactionKey(entry.getReactionType())) != entry) {
      UI.showToast(TGReactions.tgx101RefusalText(error), android.widget.Toast.LENGTH_LONG); // no bubble to point at
      return;
    }
    showReactionBubbleTooltip(v, entry, TGReactions.tgx101RefusalText(error));
  }

  private void showReactionBubbleTooltip (View v, TGReactions.MessageReactionEntry entry, String text) {
    context().tooltipManager().builder(v)
      .locate(getReactionBubbleLocationProvider(entry))
      .show(tdlib, text).hideDelayed(3500, TimeUnit.MILLISECONDS);
  }

  private TooltipOverlayView.LocationProvider getReactionBubbleLocationProvider (TGReactions.MessageReactionEntry entry) {
    return (targetView, outRect) -> {
      if (entry == null) {
        return;
      }
      outRect.set(entry.getX(), entry.getY(), entry.getX() + entry.getBubbleWidth(), entry.getY() + entry.getBubbleHeight());
      outRect.offset(lastDrawReactionsX, lastDrawReactionsY);
    };
  }

  private TooltipOverlayView.LocationProvider getReplyLocationProvider () {
    return (targetView, outRect) -> {
      if (replyData == null) {
        return;
      }
      outRect.left = replyData.getLastX();
      outRect.top = replyData.getLastY();
      outRect.right = outRect.left + replyData.width(!useBubble());
      outRect.bottom = outRect.top + ReplyComponent.height();
    };
  }

  private boolean openMessageFromChannel () {
    TooltipOverlayView.TooltipBuilder tooltipBuilder = context().tooltipManager().builder(findCurrentView()).locate((targetView, outRect) -> isChannelHeaderCounterLastDrawRect.round(outRect));

    tdlib().ui().openChat(this, sender.getChatId(), new TdlibUi.ChatOpenParameters()
      .urlOpenParameters(new TdlibUi.UrlOpenParameters().tooltip(tooltipBuilder)).keepStack()
    );
    return true;
  }

  private boolean needDrawChannelIconInHeader () {
    return sender.isChannel() && !messagesController().isChannel();
  }

  private TooltipOverlayView.TooltipInfo languageSelectorTooltip;

  private void openLanguageSelectorInlineMode () {
    TooltipOverlayView.TooltipBuilder tooltipBuilder = context().tooltipManager().builder(findCurrentView())
      .locate((targetView, outRect) -> isTranslatedCounterLastDrawRect.round(outRect));

    languageSelectorTooltip = tooltipBuilder.show(this, this::showLanguageSelectorInlineMode);//.hideDelayed(3500, TimeUnit.MILLISECONDS);
  }

  private void showTranslateErrorMessageBubbleMode (String message) {
    TooltipOverlayView.TooltipBuilder tooltipBuilder = context().tooltipManager().builder(findCurrentView())
      .locate((targetView, outRect) -> isTranslatedCounterLastDrawRect.round(outRect));
    languageSelectorTooltip = tooltipBuilder.show(tdlib, message).hideDelayed(3500, TimeUnit.MILLISECONDS);
  }

  private TooltipOverlayView.TooltipInfo showMessageTooltip (TooltipOverlayView.LocationProvider locate, String message, long msDuration) {
    TooltipOverlayView.TooltipBuilder tooltipBuilder = context().tooltipManager().builder(findCurrentView()).locate(locate);
    return tooltipBuilder.show(tdlib, message).hideDelayed(msDuration, TimeUnit.MILLISECONDS);
  }

  private void showLanguageSelectorInlineMode (View v) {
    if (languageSelectorTooltip == null) return;

    float x = Math.max(languageSelectorTooltip.getContentRight() - Screen.dp(178 + 16), 0);
    float y;
    float pivotY;
    if (useBubbles()) {
      y = languageSelectorTooltip.getContentBottom() - Screen.dp(280 + 16);
      pivotY = Screen.dp(288);
      if (y < HeaderView.getTopOffset()) {
        pivotY = Screen.dp(288) - (HeaderView.getTopOffset() - y);
        y = HeaderView.getTopOffset();
      }
    } else {
      pivotY = Screen.dp(8);
      y = languageSelectorTooltip.getContentTop();
      if (y > Screen.currentHeight() - Screen.dp(280 + 16)) {
        pivotY = Screen.dp(24) + y - (Screen.currentHeight() - Screen.dp(280 + 16));
        y = Screen.currentHeight() - Screen.dp(280 + 16);
      }
    }

    TranslationControllerV2.LanguageSelectorPopup languagePopupLayout = new TranslationControllerV2.LanguageSelectorPopup(v.getContext(), null, this::onLanguageChanged, mTranslationsManager.getCurrentTranslatedLanguage(), getOriginalMessageLanguage());
    // languagePopupLayout.languageRecyclerWrap.setAnchorMode(MenuMoreWrap.ANCHOR_MODE_RIGHT);
    languagePopupLayout.languageRecyclerWrap.setTranslationX(x);
    languagePopupLayout.languageRecyclerWrap.setTranslationY(y);

    FrameLayoutFix.LayoutParams params = (FrameLayoutFix.LayoutParams) languagePopupLayout.languageRecyclerWrap.getLayoutParams();
    params.gravity = Gravity.TOP | Gravity.LEFT;

    languagePopupLayout.show();
    languagePopupLayout.languageRecyclerWrap.setPivotX(Screen.dp(178 + 8));
    languagePopupLayout.languageRecyclerWrap.setPivotY(pivotY);
  }

  private void onLanguageChanged (String language) {
    if (languageSelectorTooltip != null) {
      languageSelectorTooltip.hide(true);
    }
    mTranslationsManager.requestTranslation(language);
  }

  protected float getTranslationLoadingAlphaValue () {
    return isTranslatedCounterDrawable.getLoadingTextAlpha();
  }

  public void startTranslated () {
    translatedCounterForceShow = true;
    mTranslationsManager.requestTranslation(Lang.getDefaultLanguageToTranslateV2(textToTranslateOriginalLanguage));
  }

  public void stopTranslated () {
    translatedCounterForceShow = false;
    mTranslationsManager.stopTranslation();
  }

  // TGx101: whole chat translation. Language is detected only once the message is on screen
  private @Nullable String wholeChatTranslationTarget;
  private boolean translatedByWholeChat;

  public void applyWholeChatTranslation () {
    final String target = manager().getWholeChatTranslateLanguage();
    if (target == null) {
      wholeChatTranslationTarget = null;
      if (translatedByWholeChat) {
        translatedByWholeChat = false;
        stopTranslated();
      }
      return;
    }
    if (target.equals(wholeChatTranslationTarget) || !hasAttachedToAnything()) {
      return;
    }
    wholeChatTranslationTarget = target;
    checkTranslatableText(() -> {
      if (!target.equals(manager().getWholeChatTranslateLanguage()) || !isTranslatable() || StringUtils.equalsOrBothEmpty(target, getOriginalMessageLanguage())) {
        return;
      }
      translatedByWholeChat = true;
      mTranslationsManager.requestTranslation(target);
    });
  }

  public int translationStyleMode () {
    return manager().getUsedTranslateStyleMode();
  }

  private @Nullable TdApi.FormattedText textToTranslate;
  private @Nullable String textToTranslateOriginalLanguage;

  public @Nullable String getCurrentTranslatedLanguage () {
    return mTranslationsManager.getCurrentTranslatedLanguage();
  }

  public @Nullable TdApi.FormattedText getTranslatedText () {
    if (textToTranslate == null) return null;
    return mTranslationsManager.getCachedTextTranslation(textToTranslate.text, getCurrentTranslatedLanguage());
  }

  @Override
  public @Nullable String getOriginalMessageLanguage () {
    return textToTranslateOriginalLanguage;
  }

  public boolean isTranslated () {
    return mTranslationsManager.getCurrentTranslatedLanguage() != null || translatedCounterForceShow;
  }

  /** the text «Copy» and «as a quote» take: a post made of blocks keeps no text of its own, it is put together from them */
  public final @Nullable TdApi.FormattedText tgx101TextToCopy (@Nullable TdApi.Message message) {
    if (this instanceof TGMessageRich) return ((TGMessageRich) this).getText();
    return message != null ? Td.textOrCaption(message.content) : null;
  }

  public final boolean canCopyText () {
    if (this instanceof TGMessageRich) return !Td.isEmpty(Td.trim(((TGMessageRich) this).getText()));
    if (this instanceof TGMessageMedia) {
      long messageId = ((TGMessageMedia) this).getCaptionMessageId();
      TdApi.Message message = messageId != 0 ? getMessage(messageId) : null;
      return TD.canCopyText(message);
    }
    return TD.canCopyText(getNewestMessage());
  }

  public boolean isTranslatable () {
    return !isSecretChat() && !Td.isEmpty(textToTranslate) && (flags & FLAG_UNSUPPORTED) == 0 &&
      !Settings.instance().isNotTranslatableLanguage(textToTranslateOriginalLanguage);
  }

  @Override
  public @Nullable TdApi.FormattedText getTextToTranslate () {
    return textToTranslate;
  }

  public void checkTranslatableText (Runnable after) {
    final TdApi.FormattedText textToTranslate = getTextToTranslateImpl();
    this.textToTranslate = textToTranslate;
    textToTranslateOriginalLanguage = textToTranslate != null ? mTranslationsManager.getCachedTextLanguage(textToTranslate.text) : null;
    if (textToTranslate != null && textToTranslateOriginalLanguage == null && translationStyleMode() != Settings.TRANSLATE_MODE_NONE) {
      LanguageDetector.detectLanguage(context(), textToTranslate.text, lang -> {
        mTranslationsManager.saveCachedTextLanguage(textToTranslate.text, textToTranslateOriginalLanguage = lang);
        after.run();
      }, err -> {
        textToTranslateOriginalLanguage = null;
        after.run();
      });
    } else {
      after.run();
    }
  }

  protected @Nullable TdApi.FormattedText getTextToTranslateImpl () {
    return null; // override
  }

  private void setTranslatedStatus (int status, boolean animated) {
    boolean show = status != TranslationCounterDrawable.TRANSLATE_STATUS_DEFAULT || translatedCounterForceShow;
    isTranslatedCounterDrawable.setInvalidateCallback(show ? this::invalidate : null);
    isTranslatedCounterDrawable.setStatus(status, animated);
    if (show) {
      isTranslatedCounter.show(animated);
    } else {
      isTranslatedCounter.hide(animated);
    }
    this.buildReactions(animated);
  }

  private void checkSelectLanguageWarning (boolean force) {
    String current = mTranslationsManager.getCurrentTranslatedLanguage();
    if (current == null || StringUtils.equalsOrBothEmpty(current, getOriginalMessageLanguage()) || force) {
      context().tooltipManager().builder(findCurrentView())
        .locate((targetView, outRect) -> isTranslatedCounterLastDrawRect.round(outRect))
        .show(tdlib, Lang.getString(R.string.TapToSelectLanguage)).hideDelayed(3500, TimeUnit.MILLISECONDS);;
    }
  }

  protected void setTranslationResult (@Nullable TdApi.FormattedText text) {
    manager.updateMessageTranslation(getChatId(), getSmallestId(), text);
  };

  /*  */

  public long getFirstEmojiId () {
    TdApi.FormattedText text = getTextToTranslate();
    if (text == null || text.text == null || text.entities == null || text.entities.length == 0) return -1;

    for (TdApi.TextEntity entity : text.entities) {
      if (Td.isCustomEmoji(entity.type)) {
        return ((TdApi.TextEntityTypeCustomEmoji) entity.type).customEmojiId;
      }
    }

    return -1;
  }

  public long[] getUniqueEmojiPackIdList () {
    long[] emojiIds = TD.getUniqueEmojiIdList(getTextToTranslate());

    LongSet emojiSets = new LongSet();
    for (long emojiId : emojiIds) {
      TdlibEmojiManager.Entry entry = tdlib().emoji().find(emojiId);
      if (entry == null || entry.value == null) continue;
      emojiSets.add(entry.value.setId);
    }

    return emojiSets.toArray();
  }
  
  /* Reaction Avatars */

  // todo: update when supergroup updated

  public void updateReactionAvatars (boolean animated) {
    messageReactions.updateCounterAnimators(animated);
    if (BitwiseUtils.hasFlag(flags, FLAG_LAYOUT_BUILT)) {
      buildReactions(animated);
    }
  }

  public boolean matchesReactionSenderAvatarFilter (TdApi.FormattedText messageText, TdApi.MessageReaction reaction, TdApi.MessageSender sender) {
    final long currentChatId = getChatId();

    if (Td.equalsTo(reaction.usedSenderId, sender)) {
      return true;
    }
    if (tdlib.isSelfSender(sender)
      || getChatId() == Td.getSenderId(sender)
      || Td.equalsTo(sender, getInReplyToSender())) {
      return true;
    }

    long userId = Td.getSenderUserId(sender);
    final TdApi.User user = userId != 0 ? tdlib.cache().user(userId) : null;
    if (user != null && (user.isContact || user.isCloseFriend || TD.containsMention(messageText, user))) {
      return true;
    }

    final TdApi.Supergroup supergroup = tdlib.chatToSupergroup(currentChatId);
    if (tdlib.chatMemberCount(currentChatId) < 50 && (supergroup == null || (!supergroup.hasLocation && !supergroup.hasLinkedChat && Td.isEmpty(supergroup.usernames)))) {
      return true;
    }

    return false;
  }

  // Sponsored-related tools

  public final boolean isSponsoredMessage () {
    return sponsoredMessage != null;
  }

  public void trackSponsoredMessageClicked () {
    if (isSponsoredMessage()) {
      tdlib.client().send(new TdApi.ClickChatSponsoredMessage(msg.chatId, sponsoredMessage.messageId, false, false), tdlib.silentHandler());
    }
  }

  public void openSponsoredMessage () {
    openSponsoredMessage(null);
  }

  public void openSponsoredMessage (@Nullable Runnable onFinishProgress) {
    if (!isSponsoredMessage()) {
      return;
    }
    final RunnableBool after = ok -> {
      if (onFinishProgress != null) {
        onFinishProgress.run();
      }
      if (ok) {
        trackSponsoredMessageClicked();
      }
    };
    TdlibUi.UrlOpenParameters openParameters = openParameters()
      .requireOpenPrompt();
    if (onFinishProgress != null) {
      openParameters.openPromptCancellationCallback = onFinishProgress;
    }
    tdlib.ui().openUrl(this, sponsoredMessage.sponsor.url, openParameters, after);
  }

  public TdApi.SponsoredMessage getSponsoredMessage () {
    return sponsoredMessage;
  }

  public String getSponsoredMessageUrl () {
    if (!isSponsoredMessage() || !Config.ALLOW_SPONSORED_MESSAGE_LINK_COPY) {
      return null;
    }
    return sponsoredMessage.sponsor.url;
  }

  /* * */

  @Nullable
  public final TdApi.FormattedText getMessageText () {
    synchronized (this) {
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        final TdApi.FormattedText sep = new TdApi.FormattedText(" ", new TdApi.TextEntity[0]);
        TdApi.FormattedText result = new TdApi.FormattedText("", new TdApi.TextEntity[0]);
        for (TdApi.Message msg : combinedMessages) {
          final TdApi.FormattedText textPart = msg.content != null ? Td.textOrCaption(msg.content) : null;
          if (!Td.isEmpty(textPart)) {
            if (!Td.isEmpty(result)) {
              result = Td.concat(result, sep);
            }
            result = Td.concat(result, textPart);
          }
        }
        return !Td.isEmpty(result) ? result : null;
      }
    }
    return msg.content != null ? Td.textOrCaption(msg.content) : null;
  }


  /* * */

  public static @EmojiMessageContentType int getEmojiMessageContentType (TdApi.MessageContent content) {
    final boolean allowNonBubbleEmoji = Settings.instance().useBigEmoji();
    final boolean allowAnimatedEmoji = allowNonBubbleEmoji && !Settings.instance().getNewSetting(Settings.SETTING_FLAG_NO_ANIMATED_EMOJI);
    return getEmojiMessageContentType(content, allowAnimatedEmoji, allowNonBubbleEmoji);
  }

  public static @EmojiMessageContentType int getEmojiMessageContentType (TdApi.MessageContent content, boolean allowAnimatedEmoji, boolean allowNonBubbleEmoji) {
    if (content == null) {
      return EmojiMessageContentType.NOT_EMOJI;
    }

    if (content.getConstructor() == TdApi.MessageAnimatedEmoji.CONSTRUCTOR) {
      if (allowAnimatedEmoji && TD.isStickerFromAnimatedEmojiPack(content)) {
        return EmojiMessageContentType.ANIMATED_EMOJI;
      } else if (allowNonBubbleEmoji) {
        return EmojiMessageContentType.NON_BUBBLE_EMOJI;
      }
    } else if (content.getConstructor() == TdApi.MessageText.CONSTRUCTOR) {
      if (allowNonBubbleEmoji && NonBubbleEmojiLayout.isValidEmojiText(((TdApi.MessageText) content).text)) {
        return EmojiMessageContentType.NON_BUBBLE_EMOJI;
      }
    }
    return EmojiMessageContentType.NOT_EMOJI;
  }

  // Topics

  private List<RunnableBool> postponedTopicInfoCallbacks;

  protected final void withTopicInfo (RunnableBool after) {
    if (forumTopicKey == null) {
      return;
    }
    boolean needRegister;
    boolean hasTopicInfo;
    synchronized (forumTopicKey) {
      needRegister = !topicObserverRegistered;
      if (needRegister) {
        topicObserverRegistered = true;
      }
      hasTopicInfo = topicInfo != null;
    }
    if (hasTopicInfo) {
      after.runWithBool(true);
    }
    if (needRegister) {
      TdlibForumTopicManager.Entry entry =
        tdlib.topics().findAndObserve(forumTopicKey, this);

      if (entry != null && !entry.isNotFound()) {
        after.runWithBool(true);
      } else {
        synchronized (forumTopicKey) {
          if (topicInfo != null) {
            hasTopicInfo = true;
          } else {
            if (postponedTopicInfoCallbacks == null) {
              postponedTopicInfoCallbacks = new ArrayList<>();
            }
            postponedTopicInfoCallbacks.add(after);
          }
        }
        if (hasTopicInfo) {
          after.runWithBool(true);
        }
      }
    }
  }

  @NonNull
  protected final TdApi.ForumTopicInfo topicInfo () {
    if (forumTopicKey == null)
      throw new IllegalStateException();
    synchronized (forumTopicKey) {
      if (topicInfo == null) {
        throw new NullPointerException();
      }
      return topicInfo;
    }
  }

  private void setTopicInfo (TdApi.ForumTopicInfo topicInfo) {
    List<RunnableBool> postponedCallbacks;
    synchronized (forumTopicKey) {
      if (this.topicInfo == null) {
        postponedCallbacks = this.postponedTopicInfoCallbacks;
        this.postponedTopicInfoCallbacks = null;
      } else {
        postponedCallbacks = null;
      }
      this.topicInfo = topicInfo;
    }
    if (postponedCallbacks != null) {
      for (RunnableBool postponedCallback : postponedCallbacks) {
        postponedCallback.runWithBool(false);
      }
    }
    onTopicInfoUpdated();
  }

  @AnyThread
  protected void onTopicInfoUpdated () {
    // override
  }

  @Override
  public final void onTopicFound (@NonNull TdlibForumTopicManager.Key key, @NonNull TdApi.ForumTopic topic, boolean inPlace) {
    setTopicInfo(topic.info);
  }

  @Override
  public final void onTopicInfoUpdated (@NonNull TdlibForumTopicManager.Key key, @NonNull TdApi.ForumTopicInfo topicInfo) {
    setTopicInfo(topicInfo);
  }

  @Override
  public final void onTopicUpdated (@NonNull TdlibForumTopicManager.Key key, @NonNull TdApi.UpdateForumTopic update) {
    // TODO?
  }
}
