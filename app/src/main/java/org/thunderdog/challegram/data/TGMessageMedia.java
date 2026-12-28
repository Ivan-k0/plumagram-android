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
 * File created on 03/05/2015 at 10:56
 */
package org.thunderdog.challegram.data;

import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.mediaview.MediaViewThumbLocation;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.MessageEditMediaPending;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.util.text.BlockSwitches;
import org.thunderdog.challegram.util.text.Highlight;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.util.text.TextWrapper;

import java.util.ArrayList;

import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.MathUtils;
import me.vkryl.core.lambda.CancellableRunnable;
import tgx.td.Td;

public class TGMessageMedia extends TGMessage {
  // private MediaWrapper mediaWrapper;
  private @Nullable TextWrapper wrapper;
  private final BlockSwitches blockSwitches = new BlockSwitches(new BlockSwitchListener());

  // Timer stuff

  private String timerText;
  private int timerWidth;
  // private int pTimerRight, pTimerTop;

  protected TGMessageMedia (MessagesManager context, TdApi.Message msg, @NonNull TdApi.MessagePhoto photo, TdApi.FormattedText caption) {
    super(context, msg);
    MediaWrapper mediaWrapper = new MediaWrapper(context(), tdlib, photo, msg.chatId, msg.id, this, true);
    mediaWrapper.setViewProvider(currentViews);
    init(mediaWrapper, caption);
  }

  protected TGMessageMedia (MessagesManager context, TdApi.Message msg, @NonNull TdApi.MessageVideo video, TdApi.FormattedText caption) {
    super(context, msg);
    MediaWrapper mediaWrapper = new MediaWrapper(context(), tdlib, video, msg.chatId, msg.id, this, true);
    mediaWrapper.setViewProvider(currentViews);
    init(mediaWrapper, caption);
  }

  protected TGMessageMedia (MessagesManager context, TdApi.Message msg, @NonNull TdApi.MessageAnimation animation, TdApi.FormattedText caption) {
    super(context, msg);
    MediaWrapper mediaWrapper = new MediaWrapper(context(), tdlib, animation, msg.chatId, msg.id, this, true);
    mediaWrapper.setViewProvider(currentViews);
    init(mediaWrapper, caption);
  }

  protected TGMessageMedia (MessagesManager context, TdApi.Message msg, @NonNull TdApi.Document document, TdApi.FormattedText caption) {
    super(context, msg);
    MediaWrapper mediaWrapper = new MediaWrapper(context(), tdlib, document, msg.chatId, msg.id, this, true);
    mediaWrapper.setViewProvider(currentViews);
    init(mediaWrapper, caption);
  }

  protected TGMessageMedia (MessagesManager context, TdApi.SponsoredMessage sponsoredMessage, long inChatId, boolean isBelowAllMessages) {
    super(context, sponsoredMessage, inChatId, isBelowAllMessages);
    MediaWrapper mediaWrapper;
    TdApi.FormattedText caption;
    switch (sponsoredMessage.content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR: {
        TdApi.MessagePhoto photo = (TdApi.MessagePhoto) sponsoredMessage.content;
        mediaWrapper = new MediaWrapper(context(), tdlib, photo, msg.chatId, msg.id, this, false);
        caption = photo.caption;
        break;
      }
      case TdApi.MessageVideo.CONSTRUCTOR: {
        TdApi.MessageVideo video = (TdApi.MessageVideo) sponsoredMessage.content;
        mediaWrapper = new MediaWrapper(context(), tdlib, video, msg.chatId, msg.id, this, true);
        caption = video.caption;
        break;
      }
      case TdApi.MessageAnimation.CONSTRUCTOR: {
        TdApi.MessageAnimation animation = (TdApi.MessageAnimation) sponsoredMessage.content;
        mediaWrapper = new MediaWrapper(context(), tdlib, animation, msg.chatId, msg.id, this, false);
        caption = animation.caption;
        break;
      }
      default:
        throw new UnsupportedOperationException(sponsoredMessage.content.toString());
    }
    mediaWrapper.setViewProvider(currentViews);
    init(mediaWrapper, caption);
  }

  private MediaWrapper createMediaWrapper (TdApi.Message message) {
    return createMediaWrapper(message.chatId, message.id, message.content);
  }

  private MediaWrapper createMediaWrapper (long chatId, long messageId, TdApi.MessageContent content) {
    MediaWrapper mediaWrapper;
    //noinspection SwitchIntDef
    switch (content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR:
        mediaWrapper = new MediaWrapper(context(), tdlib, (TdApi.MessagePhoto) content, chatId, messageId, this, true);
        break;
      case TdApi.MessageVideo.CONSTRUCTOR:
        mediaWrapper = new MediaWrapper(context(), tdlib, (TdApi.MessageVideo) content, chatId, messageId, this, true);
        break;
      case TdApi.MessageAnimation.CONSTRUCTOR:
        mediaWrapper = new MediaWrapper(context(), tdlib, (TdApi.MessageAnimation) content, chatId, messageId, this, true);
        break;
      default:
        throw new UnsupportedOperationException(content.toString());
    }
    mediaWrapper.setViewProvider(currentViews);
    mediaWrapper.setSelectionAnimator(findSelectionAnimator(messageId));
    return mediaWrapper;
  }

  private MediaWrapper createMediaWrapper (MessageEditMediaPending pending) {
    MediaWrapper mediaWrapper = MediaWrapper.valueOf(context(), tdlib, this, pending);
    mediaWrapper.setViewProvider(currentViews);
    mediaWrapper.setSelectionAnimator(findSelectionAnimator(pending.messageId));
    return mediaWrapper;
  }

  private MosaicWrapper mosaicWrapper;

  private void init (MediaWrapper wrapper, TdApi.FormattedText caption) {
    if (msg.chatId == 0) {
      wrapper.loadStubPhoto(((TdApi.MessagePhoto) msg.content).photo.sizes[0].type);
    }
    mosaicWrapper = new MosaicWrapper(wrapper, this);
    updateRounds();
    setCaption(caption, msg.id);
    checkCommonCaption();
    checkHasEditedMedia();
    if (isHotTimerStarted()) {
      onHotTimerStarted(false);
    }
  }

  @Override
  protected boolean isBeingEdited () {
    return this.hasEditedText || hasEditedMedia;
  }

  @Override
  protected int onMessagePendingContentChanged (long chatId, long messageId, int oldHeight) {
    final TdApi.Message message = getMessage(messageId);
    final boolean captionChanged = checkCommonCaption();
    final boolean mediaChanged = updateMediaWrapperImpl(chatId, messageId, message != null ? message.content : null, tdlib.getPendingMessageMedia(chatId, messageId));
    checkHasEditedMedia();
    if (captionChanged || mediaChanged) {
      if (mediaChanged) {
        invalidateContentReceiver();
      }
      rebuildContent();
      return (getHeight() == oldHeight ? MESSAGE_INVALIDATED : MESSAGE_CHANGED);
    }
    return MESSAGE_NOT_CHANGED;
  }

  public TdApi.File getTargetFile () {
    // TODO
    return mosaicWrapper.getSingularItem().getTargetFile();
  }

  @Override
  protected void onMessageIdChanged (long oldMessageId, long newMessageId, boolean success) {
    mosaicWrapper.updateMessageId(oldMessageId, newMessageId, success);
    if (captionMessageId == oldMessageId) {
      captionMessageId = newMessageId;
    }
  }

  @Override
  protected void onMessageAttachedToView (@NonNull MessageView view, boolean attached) {
    mosaicWrapper.notifyInvalidateTargetsChanged();
  }

  @Override
  public MediaViewThumbLocation getMediaThumbLocation (long messageId, View view, int viewTop, int viewBottom, int top) {
    MediaViewThumbLocation location = mosaicWrapper.getMediaThumbLocation(messageId, view, viewTop, viewBottom, top);
    if (location != null) {
      location.setColorId(useBubbles() && isOutgoingBubble() ? ColorId.bubbleOut_background : ColorId.filling);
    }
    return location;
  }

  private static final float MIN_RATIO = .5f;
  private static final float MIN_RATIO_GIF = .8f;
  private static final float MAX_RATIO = 1.5f;
  private static final float MAX_RATIO_GIF = 1.08f;
  private static final float TGX101_JOURNAL_MEDIA_MARGIN = 14f;

  /** «Journal», as the feed's «Paper» look: a tall photo no taller than a square, a tall video 5:4 */
  private static float tgx101JournalMaxRatio (MediaWrapper item) {
    return item.isVideo() ? 1.25f : 1f;
  }

  @Override
  protected boolean tgx101JournalEdgeToEdge () {
    return true;
  }

  @Override
  public boolean tgx101JournalSingleMedia () {
    return mosaicWrapper.isSingular();
  }

  @Override
  protected int tgx101JournalMediaMargin () {
    return Screen.dp(TGX101_JOURNAL_MEDIA_MARGIN);
  }

  @Override
  protected boolean preferFullWidth () {
    return UI.isPortrait() && !UI.isTablet() && isChannel() && !isEventLog() && !Td.isAnimation(msg.content) && (!mosaicWrapper.isSingular() || mosaicWrapper.getAspectRatio() >= (mosaicWrapper.getSingularItem().isGif() ? MIN_RATIO_GIF : MIN_RATIO));
  }

  @Override
  protected void onMessageContainerDestroyed () {
    mosaicWrapper.destroy();
    cancelScheduledHotOpening(null, false);
    closeHot(null, true, false);
    if (wrapper != null) {
      wrapper.performDestroy();
    }
  }

  private void updateRounds () {
    if (tgx101Journal() && !isOutgoing()) {
      // (user 2026-10-30, channel ЗеРада: «групповые медиа не скруглены»): «Journal» albums stand between margins — their
      // outer corners always round, at 10 dp like a single picture
      mosaicWrapper.setNeedDefaultRounds(true, true);
    } else if (useBubbles()) {
      mosaicWrapper.setNeedDefaultRounds(needTopContentRounding(), needBottomContentRounding());
    }
  }

  private boolean hasEditedText;
  private boolean hasEditedMedia;

  private boolean checkCommonCaption () {
    return checkCommonCaption(false);
  }

  private boolean checkCommonCaption (boolean force) {
    TdApi.FormattedText caption = null;
    long captionMessageId = 0;
    boolean hasEditedText = false;
    synchronized (this) {
      ArrayList<TdApi.Message> combinedMessages = getCombinedMessagesUnsafely();
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        TdApi.Message captionMessage = ContentPreview.getAlbumCaptionMessage(tdlib, combinedMessages);
        if (captionMessage != null) {
          caption = tdlib.getPendingFormattedText(captionMessage.chatId, captionMessage.id);
          if (caption != null) {
            hasEditedText = true;
          } else {
            caption = Td.textOrCaption(captionMessage.content);
          }
          captionMessageId = captionMessage.id;
        } else {
          // TGx101: several items of the album have captions (often the same one after forwarding).
          // Telegram X showed none; show each distinct caption once, in album order.
          ArrayList<String> seen = new ArrayList<>();
          for (TdApi.Message message : combinedMessages) {
            TdApi.FormattedText text = tdlib.getFormattedText(message);
            if (Td.isEmpty(text) || seen.contains(text.text.trim())) continue;
            seen.add(text.text.trim());
            if (caption == null) {
              caption = text;
              captionMessageId = message.id;
            } else {
              caption = Td.concat(caption, new TdApi.FormattedText("\n\n", null), text);
            }
          }
        }
      } else {
        caption = tdlib.getPendingFormattedText(msg.chatId, msg.id);
        if (caption != null) {
          hasEditedText = true;
        } else {
          caption = Td.textOrCaption(msg.content);
        }
        captionMessageId = msg.id;
      }
    }

    this.hasEditedText = hasEditedText;
    return setCaption(caption, captionMessageId, force);
  }

  private void checkHasEditedMedia () {
    boolean hasEditedMedia = false;

    synchronized (this) {
      ArrayList<TdApi.Message> combinedMessages = getCombinedMessagesUnsafely();
      if (combinedMessages != null && !combinedMessages.isEmpty()) {
        for (TdApi.Message message: combinedMessages) {
          final MessageEditMediaPending pending = tdlib.getPendingMessageMedia(message.chatId, message.id);
          hasEditedMedia |= pending != null;
        }
      } else {
        final MessageEditMediaPending pending = tdlib.getPendingMessageMedia(msg.chatId, msg.id);
        hasEditedMedia = pending != null;
      }
    }

    this.hasEditedMedia = hasEditedMedia;
  }

  @Override
  protected int getFooterPaddingBottom () {
    return Screen.dp(8f);
  }

  @Override
  protected int getFooterPaddingTop () {
    return Td.isEmpty(caption) ? Screen.dp(8f) : -Screen.dp(2f);
  }

  @Override
  protected void onBubbleHasChanged () {
    updateRounds();
  }

  // Caption

  private TdApi.FormattedText caption;
  private long captionMessageId;

  // TGx101 (user 2026-10-06): the in-bubble selection works on captions too
  @Override
  public @Nullable org.thunderdog.challegram.util.text.Text tgx101SelectableText () {
    return wrapper != null ? wrapper.getCurrent() : null;
  }

  @Override
  public TdApi.Message tgx101SelectableMessage () {
    TdApi.Message message = getMessage(getCaptionMessageId());
    return message != null ? message : getNewestMessage();
  }

  public long getCaptionMessageId () {
    return captionMessageId;
  }

  private boolean setCaption (TdApi.FormattedText caption, long messageId) {
    return setCaption(caption, messageId, false);
  }

  // TGx101 «Кратко» for captions (user 2026-11-13 «оф. клиент чаще предлагает сокращать большие новости… крупные новости
  // PlumaGram пропускает»): big news come with a photo or a video, their text is a caption — «Short» was drawn only for text
  // messages. Telegram marks the caption's message summarizable just the same (summaryLanguageCode)

  private @Nullable TdApi.FormattedText tgx101Summary;
  private boolean tgx101SummaryShown, tgx101SummaryLoading;

  private @Nullable TdApi.Message tgx101CaptionMessage () {
    if (captionMessageId == 0 || captionMessageId == msg.id) return msg;
    synchronized (this) {
      ArrayList<TdApi.Message> combined = getCombinedMessagesUnsafely();
      if (combined != null) for (TdApi.Message m : combined) if (m.id == captionMessageId) return m;
    }
    return null;
  }

  @Override
  public boolean tgx101CanSummarize () {
    TdApi.Message m = tgx101CaptionMessage();
    return org.thunderdog.challegram.unsorted.Settings.instance().tgx101AiSummary() && m != null && translatedText == null && !Td.isEmpty(caption)
      && (!me.vkryl.core.StringUtils.isEmpty(m.summaryLanguageCode) || Tgx101OwnAi.canSummarizeLong(caption.text));
  }

  @Override
  public boolean tgx101SummaryShown () {
    return tgx101SummaryShown;
  }

  private TdApi.FormattedText tgx101WithSummary (TdApi.FormattedText t) {
    if (!tgx101CanSummarize()) return t;
    java.util.List<TdApi.TextEntity> list = new java.util.ArrayList<>();
    StringBuilder b = new StringBuilder();
    if (tgx101SummaryShown && tgx101Summary != null) {
      String head = "✨ " + Lang.getString(R.string.Tgx101AiShort);
      b.append(head).append("\n\n");
      int sumStart = b.length();
      String sum = tgx101Summary.text.trim();
      b.append(sum);
      list.add(new TdApi.TextEntity(0, head.length(), new TdApi.TextEntityTypeBold()));
      if (tgx101Summary.entities != null) {
        for (TdApi.TextEntity e : tgx101Summary.entities) {
          if (e.offset + e.length <= sum.length()) list.add(new TdApi.TextEntity(sumStart + e.offset, e.length, e.type));
        }
      }
      b.append("\n\n");
      String more = Lang.getString(R.string.Tgx101AiShowFull);
      list.add(new TdApi.TextEntity(b.length(), more.length(), new TdApi.TextEntityTypeTextUrl(TGMessageText.TGX101_FULL_LINK)));
      b.append(more);
    } else {
      return t; // (user 2026-11-19 «просто убери кнопку кратко, значок уже есть»): no «✨ Short» at the end, the sign at the caption's top right (tgx101DrawShort)
    }
    return new TdApi.FormattedText(b.toString(), list.toArray(new TdApi.TextEntity[0]));
  }

  private void tgx101RebuildCaption () {
    setCaption(caption, captionMessageId, true);
    rebuildContent();
    invalidate();
  }

  @Override
  public boolean tgx101ToggleSummary () {
    if (!tgx101CanSummarize()) return false;
    if (tgx101SummaryShown || tgx101Summary != null) {
      tgx101SummaryShown = !tgx101SummaryShown;
      tgx101RebuildCaption();
      return true;
    }
    if (tgx101SummaryLoading) return true;
    TdApi.Message m = tgx101CaptionMessage();
    if (m == null) return false;
    tgx101SummaryLoading = true;
    tgx101RebuildCaption();
    String pack = Lang.packId();
    String to = pack != null && pack.length() >= 2 ? pack.substring(0, 2) : ""; // the summary in the app's language
    org.thunderdog.challegram.Tgx101Diag.mark("ai short (caption): asked for " + m.chatId + "/" + m.id + " (" + m.summaryLanguageCode + (to.isEmpty() ? "" : " → " + to) + ")");
    Tgx101OwnAi.send(tdlib, new TdApi.SummarizeMessage(m.chatId, m.id, to, ""), result -> runOnUiThreadOptional(() -> {
      tgx101SummaryLoading = false;
      if (result.getConstructor() == TdApi.FormattedText.CONSTRUCTOR) {
        tgx101Summary = (TdApi.FormattedText) result;
        tgx101SummaryShown = true;
        org.thunderdog.challegram.Tgx101Diag.mark("ai short (caption): " + tgx101Summary.text.length() + " chars");
      } else {
        org.thunderdog.challegram.Tgx101Diag.mark("ai short (caption): failed " + result);
        org.thunderdog.challegram.tool.UI.showError(result);
      }
      tgx101RebuildCaption();
    }));
    return true;
  }

  @Override
  protected void onUpdateHighlightedText () {
    if (mosaicWrapper != null) {
      checkCommonCaption(true);
      rebuildContent();
    }
  }

  private boolean setCaption (TdApi.FormattedText caption, long messageId, boolean force) {
    this.captionMessageId = messageId;
    if (!Td.equalsTo(this.caption, caption) || force) {
      this.caption = caption;
      if (this.wrapper != null) {
        this.wrapper.performDestroy();
      }
      if (!Td.isEmpty(caption)) {
        TdApi.FormattedText fText = translatedText != null ? translatedText : tgx101WithSummary(Tgx101Text.displayText(this, caption)); // TGx101
        this.wrapper = new TextWrapper(fText.text, getTextStyleProvider(), getTextColorSet())
          .setEntities(TextEntity.valueOf(tdlib, fText, openParameters()), (wrapper, text, specificMedia) -> {
            if (this.wrapper == wrapper) {
              invalidateTextMediaReceiver(text, specificMedia);
            }
          })
          .setHighlightText(getHighlightedText(Highlight.Pool.KEY_MEDIA_CAPTION, fText.text))
          .addTextFlags(Text.FLAG_BIG_EMOJI)
          .setClickCallback(clickCallback());
        this.wrapper.setBlockSwitches(blockSwitches);
        if (tgx101CanSummarize()) {
          // TGx101 (user 2026-11-19 «у постов с медиа нет иконки вверху "кратко"? — да, добавь»): the «Short» sign at the
          // caption's top right, the first line ends before it — as in a text post
          final int room = Screen.dp(TGMessageText.TGX101_SHORT_SIZE + 6f);
          this.wrapper.setLineWidthProvider((lineIndex, y, defaultMaxWidth, lineHeight) -> y < Screen.dp(TGMessageText.TGX101_SHORT_SIZE) ? defaultMaxWidth - room : defaultMaxWidth);
        }
        this.wrapper.setViewProvider(currentViews);
        if (Config.USE_NONSTRICT_TEXT_ALWAYS || !useBubbles()) {
          this.wrapper.addTextFlags(Text.FLAG_BOUNDS_NOT_STRICT);
        }
      } else {
        this.wrapper = null;
      }
      updateRounds();
      invalidateTextMediaReceiver();
      return true;
    }
    return false;
  }

  @Override
  public void requestTextMedia (ComplexReceiver textMediaReceiver) {
    if (wrapper != null) {
      wrapper.requestMedia(textMediaReceiver);
    } else {
      textMediaReceiver.clear();
    }
  }

  @Override
  protected boolean needBubbleCornerFix () {
    return true;
  }

  @Override
  public void autoDownloadContent (TdApi.ChatType type) {
    mosaicWrapper.autoDownloadContent(type);
  }

  // Photo

  private static boolean isAcceptedMessageContent (TdApi.MessageContent content) {
    //noinspection SwitchIntDef
    switch (content.getConstructor()) {
      case TdApi.MessageAnimation.CONSTRUCTOR:
      case TdApi.MessageVideo.CONSTRUCTOR:
      case TdApi.MessagePhoto.CONSTRUCTOR:
        return true;
    }
    return false;
  }

  @Override
  protected boolean isSupportedMessageContent (TdApi.Message message, TdApi.MessageContent messageContent) {
    return isAcceptedMessageContent(messageContent) && isAcceptedMessageContent(message.content);
  }

  @Override
  protected boolean isSupportedMessagePendingContent (@NonNull MessageEditMediaPending pending) {
    return pending.isPhoto() || pending.isVideo() || pending.isAnimation();
  }

  private static final int FLAG_CHANGED_SIMPLY = 1;
  private static final int FLAG_CHANGED_RECEIVERS = 1 << 1;

  @Override
  protected boolean onMessageContentChanged (TdApi.Message message, TdApi.MessageContent oldContent, TdApi.MessageContent newContent, boolean isBottomMessage) {
    if (message.viaBotUserId != 0 && Td.isPhoto(oldContent)) {
      updateMessageContent(message, newContent, isBottomMessage);
      return true;
    }
    return false;
  }

  @Override
  protected boolean updateMessageContent (TdApi.Message message, TdApi.MessageContent newContent, boolean isBottomMessage) {
    int changed = 0;

    if (updateMediaWrapperImpl(message.chatId, message.id, newContent, tdlib.getPendingMessageMedia(message.chatId, message.id))) {
      changed |= FLAG_CHANGED_RECEIVERS;
    }

    message.content = newContent;
    if (checkCommonCaption()) {
      changed |= FLAG_CHANGED_SIMPLY;
    }

    if (changed != 0) {
      rebuildContent();
      if ((changed & FLAG_CHANGED_RECEIVERS) != 0) {
        invalidateContentReceiver();
      }
      return true;
    }

    return false;
  }

  @Override
  protected int getBubbleContentPadding () {
    // «Journal» (23:47 zoomed screenshot: the video started 8 px from the edge, white above it): media touches the edges
    // (user 2026-10-30 «медиа в "Журнале" сделай как в "Газете", в едином стиле»): pictures keep side margins like the
    // text and their own round corners, no longer edge to edge
    if (tgx101Journal() && !isOutgoing()) return Screen.dp(TGX101_JOURNAL_MEDIA_MARGIN);
    return xBubblePaddingSmall;
  }

  @Override
  public boolean needComplexReceiver () {
    return true;
  }

  @Override
  protected void buildContent (final int buildMaxWidth) {
    // (user recording 2026-10-30 09:30: «обрезано резко», «три точки не оцентрованы», «при нажатии медиа сначала
    // расширяется»): «Journal» pictures were laid out across the whole width and only shifted by the margin — cut on the
    // right, the ⋮ off its place, the viewer flying from the whole width. They are laid out between the margins now
    final int origMaxWidth = buildMaxWidth; // «Journal» margins: TGMessage.updateContentPositions gives the narrower width
    int maxWidth, maxHeight;
    boolean needFullWidth = useFullWidth();
    if (needFullWidth) {
      maxWidth = origMaxWidth;
      if (mosaicWrapper.isSingular()) {
        maxHeight = (int) ((float) origMaxWidth * (mosaicWrapper.getSingularItem().isGif() ? MAX_RATIO_GIF : tgx101Journal() && !isOutgoing() ? tgx101JournalMaxRatio(mosaicWrapper.getSingularItem()) : MAX_RATIO));
        MediaWrapper item = mosaicWrapper.getSingularItem();
        float ratio = (float) origMaxWidth / (float) item.getContentWidth();
        maxHeight = Math.min(maxHeight, (int) ((float) item.getContentHeight() * ratio));
      } else {
        maxHeight = (int) ((float) origMaxWidth * .85f);
      }
    } else if (tgx101Journal() && !isOutgoing()) {
      // TGx101 (user 2026-10-11, screenshot 11:07): «Journal» media that can't go edge to edge (a repost, a GIF) take the
      // post's whole inner width, as tall as edge-to-edge photos may be — the bubble size (screen − 56 dp, 1.24× tall)
      // left a narrow picture pressed to the left
      maxWidth = origMaxWidth;
      maxHeight = (int) ((float) origMaxWidth * MAX_RATIO);
    } else if (tgx101Feed() && !isOutgoing() && mosaicWrapper.isSingular() && !useForward()) {
      // TGx101 (user's screenshot 2026-11-13 12:58 «вертикальный контент опять не на весь пузырь»): «Blocks» — one photo or
      // video took the bubble's usual width in a card as wide as the chat, an empty strip on its right. It takes the card's
      // whole inner width as albums do (2026-11-09); a tall video is shown whole in a 5:4 frame with its own frame blurred
      // at the sides, a tall photo no taller than a square — as «Journal»
      maxWidth = origMaxWidth;
      MediaWrapper item = mosaicWrapper.getSingularItem();
      maxHeight = (int) ((float) origMaxWidth * (item.isGif() ? MAX_RATIO_GIF : tgx101JournalMaxRatio(item)));
      if (item.getContentWidth() > 0) {
        maxHeight = Math.min(maxHeight, (int) ((float) item.getContentHeight() * origMaxWidth / item.getContentWidth()));
      }
    } else if (tgx101Feed() && !isOutgoing() && !mosaicWrapper.isSingular()) {
      // TGx101 (user's screenshot 2026-11-09 16:02): «Blocks» — the card is as wide as the chat, an album laid out at the
      // bubble's usual width left an empty strip on its right; it takes the card's whole inner width
      maxWidth = origMaxWidth;
      maxHeight = (int) ((float) origMaxWidth * .85f);
    } else {
      maxWidth = getSmallestMaxContentWidth();
      maxHeight = getSmallestMaxContentHeight();
    }
    final boolean tgx101FillCard = tgx101Feed() && !isOutgoing() && !needFullWidth && (!mosaicWrapper.isSingular() || !useForward());

    int minWidth = Screen.dp(MosaicWrapper.MIN_LAYOUT_WIDTH);
    int minHeight = Screen.dp(MosaicWrapper.MIN_LAYOUT_HEIGHT);

    if (commentButton.isVisible() && commentButton.isInline() && useBubbles() && !allowBubbleHorizontalExtend()) {
      float minContentWidth = commentButton.getAnimatedWidth(0, 1f) - getBubbleContentPadding() * 2;
      if (minContentWidth > minWidth) {
        minWidth = Math.round(MathUtils.fromTo(minWidth, minContentWidth, commentButton.getVisibility()));
      }
    }

    // TGx101: a narrow (portrait) photo with a long caption made a thin bubble with the text in a column
    // (user 2026-10-03: «слишком узко») — such a bubble is at least ~3/4 of the chat width, like in the official app
    if (useBubbles() && !needFullWidth && caption != null && caption.text != null && caption.text.trim().length() > 12) { // TGx101 (user 2026-10-12 20:41): was 40 — a 38-letter caption stayed in a 150 dp column
      int captionMinWidth = Math.min(maxWidth, Math.max(Screen.dp(260f), (int) (maxWidth * .75f)));
      minWidth = Math.max(minWidth, captionMinWidth);
    }

    minWidth = Math.min(minWidth, maxWidth);
    minHeight = Math.min(minHeight, maxHeight);

    mosaicWrapper.build(maxWidth, maxHeight, minWidth, minHeight, needFullWidth || tgx101FillCard ? MosaicWrapper.MODE_FIT_WIDTH : MosaicWrapper.MODE_FIT_AS_IS, false);

    if (isHot()) {
      updateTimerText();
    }

    if (wrapper != null) {
      wrapper.prepare(useBubbles() ? mosaicWrapper.getWidth() - xBubblePadding * 2 : getRealContentMaxWidth());
    }
  }

  @Override
  protected void onAnimatorAttachedToMessage (long messageId, FactorAnimator animator) {
    mosaicWrapper.setSelectionAnimator(messageId, animator);
  }

  @Override
  public long findChildMessageIdUnder (float x, float y) {
    MediaWrapper wrapper = mosaicWrapper.findMediaWrapperUnder(x, y);
    return wrapper != null ? wrapper.getSourceMessageId() : 0;
  }

  @Override
  protected void onMessageSelectionChanged (long messageId, float selectionFactor, boolean needInvalidate) {
    if (needInvalidate) {
      MediaWrapper wrapper = mosaicWrapper.findMediaWrapperByMessageId(messageId);
      if (wrapper != null) {
        int left = wrapper.getCellLeft();
        int top = wrapper.getCellTop();
        invalidateParentOrSelf(left, top, left + wrapper.getCellWidth(), top + wrapper.getCellHeight(), false);
      }
    }
  }

  @Override
  protected void onMessageCombinedWithOtherMessage (TdApi.Message otherMessage, boolean atBottom, boolean local) {
    checkCommonCaption();
    checkHasEditedMedia();
    mosaicWrapper.addItem(createMediaWrapper(otherMessage), atBottom);
  }

  @Override
  protected void onMessageCombinationRemoved (TdApi.Message message, int index) {
    boolean useFullWidth = useFullWidth();
    switch (mosaicWrapper.removeItem(message.id, index)) {
      case MosaicWrapper.MOSAIC_CHANGED: {
        rebuildAndUpdateContent();
        break;
      }
      case MosaicWrapper.MOSAIC_INVALIDATED: {
        if (useFullWidth() != useFullWidth) {
          rebuildAndUpdateContent();
        }
        invalidate();
        break;
      }
    }
  }

  private boolean updateTimerText () {
    String ttl = getHotTimerText();
    if (timerText == null || !timerText.equals(ttl)) {
      timerText = ttl;
      timerWidth = (int) U.measureText(ttl, mHotPaint());
      return true;
    }
    return false;
  }

  @Override
  protected int getBottomLineContentWidth () {
    // Time goes below a code block or an expandable quote at the end
    return wrapper != null && !tgx101CaptionAbove() && Lang.rtl() == wrapper.getLastLineIsRtl() &&
      !(Config.CODE_BLOCK_TIME_BELOW && wrapper.endsWithCodeBlock()) &&
      !wrapper.endsWithExpandableQuote() ?
      wrapper.getLastLineWidth() + (xBubblePaddingSmall + xBubblePadding) * 2 :
      BOTTOM_LINE_EXPAND_HEIGHT;
  }

  @Override
  protected int getSwitchingTextCount () {
    return 1;
  }

  @Override
  protected @Nullable Text getSwitchingText (int index) {
    return wrapper != null ? wrapper.getCurrent() : null;
  }

  @Override
  protected BlockSwitches getBlockSwitches (int index) {
    return blockSwitches;
  }

  @Override
  protected boolean isSwitchingTextTranslated (int index) {
    return translatedText != null;
  }

  /*@Override
  protected boolean moveBubbleTimePartToLeft () {
    return wrapper != null && wrapper.getLastLineIsRtl();
  }*/

  @Override
  protected boolean drawBubbleTimeOverContent () {
    return (wrapper == null || tgx101CaptionAbove()) && !hasFooter();
  }

  @Override
  protected boolean allowBubbleHorizontalExtend () {
    return false;
  }

  /** TGx101: the sender put the caption above the media (official clients: «Move caption up») */
  private boolean tgx101CaptionAbove () {
    if (wrapper == null) return false;
    if (captionMessageId != 0 && captionMessageId != msg.id) {
      TdApi.Message captionMessage = getMessage(captionMessageId);
      if (captionMessage != null) return Td.showCaptionAboveMedia(captionMessage.content);
    }
    return Td.showCaptionAboveMedia(msg.content);
  }

  @Override
  protected boolean tgx101OutlineInsideMedia () {
    return true;
  }

  private int tgx101MediaOffset () {
    return tgx101CaptionAbove() ? Screen.dp(TEXT_MARGIN) + wrapper.getHeight() + Screen.dp(TEXT_MARGIN) : 0;
  }

  @Override
  protected void drawContent (MessageView view, Canvas c, int startX, int startY, int maxWidth, ComplexReceiver complexReceiver) {
    final boolean clipped = useBubbles() && !useForward();
    final int saveCount = clipped ? ViewSupport.clipPath(c, getBubbleClipPath()) : Integer.MIN_VALUE;
    final int textTop = tgx101CaptionAbove() ? startY + Screen.dp(TEXT_MARGIN) : startY + mosaicWrapper.getHeight() + Screen.dp(TEXT_MARGIN);
    startY += tgx101MediaOffset();
    mosaicWrapper.draw(view, c, startX, startY, complexReceiver, useFullWidth(), tgx101HiddenMedia != null ? tgx101HiddenMedia.getSourceMessageId() : 0);
    if (tgx101HighlightedChildId() != 0 || (tgx101JumpHighlightOn() && tgx101OutlineInsideMedia())) {
      // TGx101 (user 2026-11-25 «подсветка должна быть внутри фотографии, внутри контура пусть ещё подсвечивает», mockup
      // «Подсветка фото по цитате» А): a thin accent frame along the picture's own edge and a soft light inwards from it —
      // in an album only that item, a single photo or video its whole picture; the bubble itself gets no frame
      mosaicWrapper.tgx101DrawItemOutline(c, tgx101HighlightedChildId(), tgx101OutlinePaint(), clipped ? getBubbleClipPath() : null);
      if (tgx101OutlineAppearing()) view.postInvalidateOnAnimation();
    }
    // (user video 2026-10-22 «как скрывается и появляется кнопка ⋮ — нужно плавнее»): it vanished at once on the tap and
    // popped back after the photo landed, showing over the viewer's fading dim meanwhile. Now it fades out as the photo
    // leaves and fades in a moment after it is back in its place. (user 2026-10-24 «время справа снизу тоже плавно, синхронно
    // с тремя точками»): the time on the photo goes with it — the same fade
    boolean want = tgx101HiddenMedia == null && !shouldHideMedia();
    if (!tgx101DotsInit) {
      tgx101DotsInit = true;
      tgx101DotsWanted = want;
      tgx101DotsVisible.setValue(want, false);
    } else if (want != tgx101DotsWanted) {
      tgx101DotsWanted = want;
      UI.cancel(tgx101ShowDots);
      if (want) {
        UI.post(tgx101ShowDots, 150);
      } else {
        tgx101DotsVisible.setValue(false, true);
      }
    }
    if (tgx101HasMenuZone() && org.thunderdog.challegram.unsorted.Settings.instance().tgx101MediaDots() == org.thunderdog.challegram.unsorted.Settings.TGX101_MEDIA_DOTS_ON) {
      // ⋮ on a soft dark pill in the top right corner of the photo / video, own and incoming alike (user 2026-10-06)
      float dotsAlpha = tgx101DotsVisible.getFloatValue();
      if (dotsAlpha > 0f) {
        float dotsX = startX + mosaicWrapper.getWidth() - Screen.dp(14f);
        float dotsY = startY + Screen.dp(12f);
        RectF pill = Paints.getRectF();
        pill.set(dotsX - Screen.dp(8f), dotsY - Screen.dp(6f), dotsX + Screen.dp(8f), dotsY + Screen.dp(16f));
        c.drawRoundRect(pill, Screen.dp(8f), Screen.dp(8f), Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(dotsAlpha, 0x55000000)));
        for (int d = 0; d < 3; d++) {
          c.drawCircle(dotsX, dotsY + Screen.dp(5f) * d, Screen.dp(1.6f), Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(dotsAlpha, 0xffffffff)));
        }
      }
    }
    if (clipped) {
      ViewSupport.restoreClipPath(c, saveCount);
    }

    if (timerText != null) {
      MediaWrapper mediaWrapper = mosaicWrapper.getSingularItem();
      int pTimerRight, pTimerLeft;

      int offset = Screen.dp(4f);
      if (true || isOutgoing() || useBubbles()) {
        pTimerLeft = mediaWrapper.getCellLeft() + offset;
        if (useBubbles()) {
          pTimerLeft += offset + Screen.dp(2f);
        } else {
          pTimerLeft += Screen.dp(4f);
        }
        pTimerRight = pTimerLeft + timerWidth + offset;
      } else {
        pTimerRight = mediaWrapper.getCellRight() - offset;
        if (useBubbles()) {
          pTimerRight -= offset + Screen.dp(2f);
        }
        pTimerLeft = pTimerRight - timerWidth - Screen.dp(4f);
      }
      int pTimerTop = startY + mediaWrapper.getCellHeight() - Screen.dp(4f) - Screen.dp(20f) - Screen.dp(4f);
      if (useBubbles()) {
        pTimerTop -= offset;
      }

      RectF rectF = Paints.getRectF();
      rectF.set(pTimerLeft - Screen.dp(4f), pTimerTop + Screen.dp(4f), pTimerRight, pTimerTop + Screen.dp(4f) + Screen.dp(20f));

      c.drawRoundRect(rectF, Screen.dp(4f), Screen.dp(4f), Paints.fillingPaint(0x4c000000));
      c.drawText(timerText, pTimerLeft, pTimerTop + Screen.dp(18f), Paints.colorPaint(mHotPaint(), 0xffffffff));

      if (isHotTimerStarted() && !isOutgoing()) {
        int centerX = mediaWrapper.getCenterX();
        int centerY = mediaWrapper.getCenterY();
        int radius = Screen.dp(10f);

        rectF.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
        c.drawArc(rectF, -90f, -360f * getHotExpiresFactor(), true, Paints.fillingPaint(0xffffffff));
      }
    }

    if (wrapper != null) {
      float alpha = getTranslationLoadingAlphaValue();
      wrapper.setCodeBlockEnd(
        useBubbles() ? getTextX(view, wrapper, true) : Text.NO_CODE_BLOCK_END
      );
      wrapper.draw(c, getTextX(view, wrapper, false), getTextX(view, wrapper, true), Config.MOVE_BUBBLE_TIME_RTL_TO_LEFT || tgx101CaptionAbove() ? 0 : getBubbleTimePartWidth(), textTop, null, alpha, view.getTextMediaReceiver());
    }
    tgx101DrawShort(view, c, textTop);
  }

  private final android.graphics.RectF tgx101ShortRect = new android.graphics.RectF();
  private boolean tgx101ShortPressed;

  private void tgx101DrawShort (View view, Canvas c, int textTop) {
    if (wrapper == null || !tgx101CanSummarize()) {
      tgx101ShortRect.setEmpty();
      return;
    }
    float size = Screen.dp(TGMessageText.TGX101_SHORT_SIZE);
    int left = getTextX(view, wrapper, false);
    float right = left + (useBubbles() ? mosaicWrapper.getWidth() - xBubblePadding * 2 : getRealContentMaxWidth());
    tgx101ShortRect.set(right - size, textTop, right, textTop + size);
    if (TGMessageText.tgx101DrawShortIcon(c, tgx101ShortRect, tgx101SummaryShown || tgx101ShortPressed || tgx101SummaryLoading, tgx101SummaryLoading)) invalidate();
  }

  private boolean tgx101ShortTouch (MessageView view, MotionEvent e) {
    if (tgx101ShortRect.isEmpty()) return false;
    float slop = Screen.dp(6f);
    boolean inside = e.getX() >= tgx101ShortRect.left - slop && e.getX() <= tgx101ShortRect.right + slop && e.getY() >= tgx101ShortRect.top - slop && e.getY() <= tgx101ShortRect.bottom + slop;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        if (!inside) return false;
        tgx101ShortPressed = true;
        view.invalidate();
        return true;
      case MotionEvent.ACTION_MOVE:
        if (tgx101ShortPressed && !inside) {
          tgx101ShortPressed = false;
          view.invalidate();
        }
        return tgx101ShortPressed;
      case MotionEvent.ACTION_UP:
        if (tgx101ShortPressed) {
          tgx101ShortPressed = false;
          org.thunderdog.challegram.tool.Tgx101Haptics.feedback(view, android.view.HapticFeedbackConstants.VIRTUAL_KEY);
          tgx101ToggleSummary();
          view.invalidate();
          return true;
        }
        return false;
      case MotionEvent.ACTION_CANCEL:
        if (tgx101ShortPressed) {
          tgx101ShortPressed = false;
          view.invalidate();
          return true;
        }
        return false;
    }
    return false;
  }

  private static float TEXT_MARGIN = 10f;

  // (user 2026-11-15) a reply quoting a caption: its words light up too
  @Override
  protected boolean tgx101DrawQuoteHighlight (Canvas c, float factor, long elapsed) {
    return tgx101DrawQuoteIn(c, wrapper != null ? wrapper.getCurrent() : null, factor, elapsed);
  }

  private int getTextX (View view, @NonNull TextWrapper wrapper, boolean rtl) {
    if (rtl) {
      if (useBubbles())
        return (getActualRightContentEdge() - xBubblePadding - xBubblePaddingSmall);
      if (useFullWidth())
        return getRealContentX() + getRealContentMaxWidth();
      int startX = getContentX();
      return Math.max(startX + mosaicWrapper.getWidth(), startX + wrapper.getWidth());
    } else {
      return useBubbles() ? (useForward() ? getContentX() : getContentX() + xBubblePadding) : getRealContentX();
    }
  }

  // HOT STUFF

  @Override
  protected void onHotTimerStarted (boolean byEvent) {
    if (!isOutgoing() && mosaicWrapper != null && mosaicWrapper.getSingularItem() != null) {
      mosaicWrapper.getSingularItem().getFileProgress().setHideDownloadedIcon(true);
    }
  }

  @Override
  protected boolean needHotTimer () {
    return !isViewOnce();
  }

  @Override
  protected void onHotInvalidate (boolean secondsChanged) {
    MediaWrapper mediaWrapper = mosaicWrapper != null ? mosaicWrapper.getSingularItem() : null;

    if (mediaWrapper == null) {
      return;
    }

    if (secondsChanged) {
      updateTimerText();
    }

    int cellLeft = getContentX();
    int cellTop = getContentY() + tgx101MediaOffset();
    int cellRight = cellLeft + mediaWrapper.getCellWidth();
    int cellBottom = cellTop + mediaWrapper.getCellHeight();

    int centerX = (cellLeft + cellRight) / 2;
    int centerY = (cellTop + cellBottom) / 2;
    int radius = Screen.dp(15f);
    if (secondsChanged) {
      invalidate(cellLeft, cellTop, cellRight, cellBottom);
    } else {
      invalidate(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
    }
  }

  @Override
  protected void onMessageContentOpened (long messageId) {
    if (isOutgoing() && isHot()) {
      mosaicWrapper.getSingularItem().getFileProgress().setDownloadedIconRes(R.drawable.baseline_check_24);
    }
  }

  // Hot touch

  private boolean scheduledHotOpen, hotOpened;
  private float hotStartX, hotStartY;
  private CancellableRunnable hotOpen;

  private void showHotHint (View view) {
    if (!org.thunderdog.challegram.Tgx101Hints.take(org.thunderdog.challegram.Tgx101Hints.HOLD_MEDIA)) { // TGx101: twice at most
      return;
    }
    context().tooltipManager().builder(view, currentViews).controller(controller()).locate((targetView, outRect) -> mosaicWrapper.getSingularItem().getFileProgress().toRect(outRect)).show(tdlib, R.string.HoldMediaTutorial);
  }

  private void cancelScheduledHotOpening (View view, boolean needHint) {
    if (hotOpen != null) {
      hotOpen.cancel();
      hotOpen = null;
      if (needHint) {
        showHotHint(view);
      }
    }
    scheduledHotOpen = false;
  }

  private void scheduleHotOpen (final MessageView view) {
    cancelScheduledHotOpening(view, false);
    hotOpen = new CancellableRunnable() {
      @Override
      public void act () {
        if (scheduledHotOpen && hotOpen == this) {
          hotOpen = null;
          openHot(view);
        }
      }
    };
    hotOpen.removeOnCancel(UI.getAppHandler());
    scheduledHotOpen = true;
    UI.post(hotOpen, 100);
  }

  private ViewParent currentParent;
  private MediaViewController secretController;
  private long hotOpenTime;

  private void openHot (final MessageView view) {
    if (!hotOpened && view != null) {
      currentParent = view.getParent();
      if (currentParent != null) {
        hotOpened = true;
        hotOpenTime = SystemClock.uptimeMillis();
        currentParent.requestDisallowInterceptTouchEvent(true);
        ViewController<?> c = context().navigation().getCurrentStackItem();
        if (c != null) {
          c.hideSoftwareKeyboard();
        }
        secretController = MediaViewController.openSecret(this);
        if (secretController == null) {
          currentParent.requestDisallowInterceptTouchEvent(false);
          hotOpened = false;
        }
      }
    }
  }

  private void closeHot (View view, boolean delayed, boolean needHint) {
    if (hotOpened) {
      hotOpened = false;
      if (needHint && SystemClock.uptimeMillis() - hotOpenTime <= 200l) {
        showHotHint(view);
      }
      if (delayed) {
        if (mosaicWrapper.getSingularItem().getVideo() != null) {
          ViewParent currentParent = this.currentParent;
          MediaViewController secretController = this.secretController;
          UI.post(() -> {
            currentParent.requestDisallowInterceptTouchEvent(false);
            secretController.closeByDelete();
          }, 20);
        } else {
          currentParent.requestDisallowInterceptTouchEvent(false);
          secretController.closeByDelete();
        }
      } else {
        currentParent.requestDisallowInterceptTouchEvent(false);
        secretController.forceClose();
      }
      currentParent = null;
      secretController = null;
    }
  }

  // Content bounds

  @Override
  public int getImageContentRadius (boolean isPreview) {
    return 0;
  }

  /** (user 2026-12-11) the viewer's last frame the bubble of this video stands on, or null */
  public @Nullable android.graphics.Bitmap tgx101HeldFrame (long messageId) {
    MediaWrapper wrapper = mosaicWrapper != null ? mosaicWrapper.findMediaWrapperByMessageId(messageId) : null;
    return wrapper != null ? wrapper.tgx101HeldFrame() : null;
  }

  /** (user video 2026-11-10 11:18) the frame the video of this message plays by itself in the bubble now, or null */
  public @Nullable android.graphics.Bitmap tgx101PlayingFrame (long messageId) {
    MediaWrapper wrapper = mosaicWrapper != null ? mosaicWrapper.findMediaWrapperByMessageId(messageId) : null;
    org.thunderdog.challegram.loader.Receiver receiver = wrapper != null ? wrapper.getTargetReceiverReference() : null;
    if (!(receiver instanceof org.thunderdog.challegram.loader.gif.GifReceiver) || receiver.needPlaceholder()) return null;
    return ((org.thunderdog.challegram.loader.gif.GifReceiver) receiver).tgx101CopyFrame(1280);
  }

  @Override
  public void requestMediaContent (ComplexReceiver receiver, boolean invalidate, int invalidateArg) {
    mosaicWrapper.requestFiles(receiver, invalidate);
  }

  @Override
  protected int getContentWidth () {
    int mosaicWidth = mosaicWrapper != null ? mosaicWrapper.getWidth() : 0;
    return wrapper == null ?
      mosaicWidth :
      Math.max(mosaicWidth, wrapper.getWidth());
  }

  @Override
  protected int getContentHeight () {
    int mosaicHeight = mosaicWrapper != null ? mosaicWrapper.getHeight() : 0;
    if (tgx101CaptionAbove()) {
      return mosaicHeight + tgx101MediaOffset(); // the media closes the bubble, the time sits over it
    }
    return wrapper == null ?
      mosaicHeight :
      mosaicHeight + wrapper.getHeight() + Screen.dp(TEXT_MARGIN) + (useBubbles() && !useForward() ? Screen.dp(TEXT_MARGIN) - getBubbleContentPadding() : 0);
  }

  // Touch

  @Override
  public boolean onTouchEvent (MessageView view, MotionEvent e) {
    if (tgx101ShortTouch(view, e)) {
      return true;
    }
    if (super.onTouchEvent(view, e)) {
      return true;
    }

    int cellLeft = getContentX();
    int cellTop = getContentY() + tgx101MediaOffset();
    int cellRight = cellLeft + mosaicWrapper.getWidth();
    int cellBottom = cellTop + mosaicWrapper.getHeight();

    // TGx101 (user 2026-10-06): a finger-sized area around the ⋮ in the top right corner opens the message menu;
    // the rest of the photo / video opens it
    if (e.getAction() == MotionEvent.ACTION_DOWN) {
      int zone = Screen.dp(48f);
      tgx101MenuZoneTouch = tgx101HasMenuZone() && e.getX() >= cellRight - zone && e.getX() <= cellRight && e.getY() >= cellTop && e.getY() <= cellTop + zone;
    }
    if (tgx101MenuZoneTouch) {
      if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
        tgx101MenuZoneTouch = false;
      }
      return false;
    }

    if (wrapper != null && wrapper.onTouchEvent(view, e)) {
      return true;
    }

    if (isHot() && !isViewOnce() && mosaicWrapper.getSingularItem().getFileProgress().isLoaded()) {
      switch (e.getAction()) {
        case MotionEvent.ACTION_DOWN: {
          cancelScheduledHotOpening(view, false);
          hotStartX = e.getX();
          hotStartY = e.getY();
          scheduledHotOpen = hotStartX >= cellLeft && hotStartX <= cellRight && hotStartY >= cellTop && hotStartY <= cellBottom;
          if (scheduledHotOpen) {
            scheduleHotOpen(view);
            return true;
          }
          break;
        }
        case MotionEvent.ACTION_MOVE: {
          if (scheduledHotOpen && Math.max(Math.abs(hotStartX - e.getX()), Math.abs(hotStartY - e.getY())) > Screen.getTouchSlop()) {
            cancelScheduledHotOpening(view, false);
            return true;
          }
          break;
        }
        case MotionEvent.ACTION_CANCEL: {
          if (scheduledHotOpen) {
            cancelScheduledHotOpening(view, false);
          }
          if (hotOpened) {
            closeHot(view, false, false);
          }
          break;
        }
        case MotionEvent.ACTION_UP: {
          if (scheduledHotOpen) {
            cancelScheduledHotOpening(view, true);
          }
          if (hotOpened) {
            closeHot(view, false, true);
          }
          break;
        }
      }
      return scheduledHotOpen || hotOpened;
    }

    return mosaicWrapper.onTouchEvent(view, e);
  }

  private boolean tgx101MenuZoneTouch;

  @Override
  protected int[] tgx101ItemBounds (long messageId) {
    return mosaicWrapper != null ? mosaicWrapper.tgx101ItemVerticalBounds(messageId) : null;
  }

  @Override
  protected float tgx101TimeAlpha () {
    return drawBubbleTimeOverContent() && tgx101DotsInit ? tgx101DotsVisible.getFloatValue() : 1f;
  }

  private boolean tgx101DotsInit, tgx101DotsWanted;
  private final me.vkryl.android.animator.BoolAnimator tgx101DotsVisible = new me.vkryl.android.animator.BoolAnimator(0, (id, factor, fraction, callee) -> invalidate(), me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR, 200L);
  private final Runnable tgx101ShowDots = () -> {
    if (tgx101DotsWanted) tgx101DotsVisible.setValue(true, true);
  };

  // user 2026-10-06: ⋮ in the top right corner of a single photo / video (normal mode); in the iOS long-press mode
  // the long press is the menu and the whole photo opens it
  private boolean tgx101HasMenuZone () {
    return !org.thunderdog.challegram.unsorted.Settings.instance().tgx101LongPressMenu() && org.thunderdog.challegram.unsorted.Settings.instance().tgx101MediaDots() != org.thunderdog.challegram.unsorted.Settings.TGX101_MEDIA_DOTS_OFF && useBubbles() && mosaicWrapper != null
      && mosaicWrapper.getSingularItem() != null && !isHot() && !isSponsoredMessage();
  }

  @Override
  public boolean allowLongPress (float x, float y) {
    if (!super.allowLongPress(x, y)) {
      return false;
    }
    int cellLeft = getContentX();
    int cellTop = getContentY() + tgx101MediaOffset();
    int cellRight = cellLeft + mosaicWrapper.getWidth();
    int cellBottom = cellTop + mosaicWrapper.getHeight();

    return !(isHot() && !isViewOnce()) || x < cellLeft || x > cellRight || y < cellTop || y > cellBottom;
  }

  @Override
  public boolean performLongPress (View view, float x, float y) {
    boolean res = super.performLongPress(view, x, y);
    return mosaicWrapper.performLongPress(view) || (wrapper != null && wrapper.performLongPress(view)) || res;
  }

  public boolean isVideoFirstInMosaic (int mediaId) {
    return mosaicWrapper.isSingular() || (mosaicWrapper.getSingularItem() != null && mosaicWrapper.getSingularItem().isVideo() && mosaicWrapper.getSingularItem().getVideo().video.id == mediaId);
  }

  private TdApi.FormattedText translatedText;

  @Nullable
  @Override
  public TdApi.FormattedText getTextToTranslateImpl () {
    return caption;
  }

  @Override
  protected void setTranslationResult (@Nullable TdApi.FormattedText text) {
    translatedText = text;
    checkCommonCaption(true);
    rebuildAndUpdateContent();
    invalidateTextMediaReceiver();
    super.setTranslationResult(text);
  }


  private boolean updateMediaWrapperImpl (long chatId, long messageId, @Nullable TdApi.MessageContent content, @Nullable MessageEditMediaPending pending) {
    final MediaWrapper wrapper = mosaicWrapper.findMediaWrapperByMessageId(messageId);

    if (wrapper == null) {
      return false;
    }

    int oldContentWidth = wrapper.getContentWidth();
    int oldContentHeight = wrapper.getContentHeight();
    boolean updated = false;
    boolean ignoreCheckSize = false;

    if (pending != null && pending.getFile() != null) {
      if (pending.isPhoto() && wrapper.isPhoto()) {
        updated = wrapper.updatePhoto(messageId, pending.getPhoto(), pending.hasSpoiler(), pending.isWebp());
      } else if (pending.isVideo() && wrapper.isVideo()) {
        updated = wrapper.updateVideo(messageId, pending.getVideo(), pending.getVideoCover(), pending.hasSpoiler());
      } else if (pending.isAnimation() && wrapper.isGif()) {
        updated = wrapper.updateAnimation(messageId, pending.getAnimation(), pending.hasSpoiler());
      } else {
        mosaicWrapper.replaceMediaWrapper(createMediaWrapper(pending));
        ignoreCheckSize = true;
        updated = true;
      }
    } else if (content != null) {
      boolean needReplace = false;
      switch (content.getConstructor()) {
        case TdApi.MessagePhoto.CONSTRUCTOR: {
          TdApi.MessagePhoto newPhoto = (TdApi.MessagePhoto) content;
          if (wrapper.isPhoto()) {
            updated = wrapper.updatePhoto(messageId, newPhoto);
          } else {
            needReplace = true;
          }
          break;
        }
        case TdApi.MessageVideo.CONSTRUCTOR: {
          TdApi.MessageVideo newVideo = (TdApi.MessageVideo) content;
          if (wrapper.isVideo()) {
            updated = wrapper.updateVideo(messageId, newVideo);
          } else {
            needReplace = true;
          }
          break;
        }
        case TdApi.MessageAnimation.CONSTRUCTOR: {
          TdApi.MessageAnimation newAnimation = (TdApi.MessageAnimation) content;
          if (wrapper.isGif()) {
            updated = wrapper.updateAnimation(messageId, newAnimation);
          } else {
            needReplace = true;
          }
          break;
        }
        default:
          throw new UnsupportedOperationException(content.toString());
      }
      if (needReplace) {
        mosaicWrapper.replaceMediaWrapper(createMediaWrapper(chatId, messageId, content));
        ignoreCheckSize = true;
        updated = true;
      }
    }
    if (updated && !ignoreCheckSize) {
      if (oldContentWidth != wrapper.getContentWidth() || oldContentHeight != wrapper.getContentHeight()) {
        mosaicWrapper.rebuild();
      }
    }

    return updated;
  }
}
