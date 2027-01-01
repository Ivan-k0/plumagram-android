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
 * File created on 03/05/2015 at 10:59
 */
package org.thunderdog.challegram.data;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.loader.DoubleImageReceiver;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.mediaview.MediaViewThumbLocation;
import org.thunderdog.challegram.telegram.MessageEditMediaPending;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.text.BlockSwitches;
import org.thunderdog.challegram.util.text.Highlight;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.util.text.TextWrapper;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.Animatable;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.animator.ListAnimator;
import me.vkryl.android.animator.ReplaceAnimator;
import me.vkryl.android.animator.VariableFloat;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import tgx.td.Td;
import tgx.td.TdConstants;

public class TGMessageFile extends TGMessage implements Tgx101Transcription.Listener {
  private int objectCount;

  private class CaptionedFile implements ListAnimator.Measurable, Animatable {
    public final int receiverId;
    public long messageId;
    public FileComponent component;
    public TdApi.FormattedText serverCaption;
    public TdApi.FormattedText pendingCaption;
    public TdApi.FormattedText translatedCaption;

    public FactorAnimator checkAnimator;

    private TdApi.FormattedText effectiveCaption;
    public final ReplaceAnimator<TextWrapper> caption;
    private TextWrapper captionWrapper;
    private final BlockSwitches blockSwitches = new BlockSwitches(new BlockSwitchListener() {
      @Override
      protected boolean hasContentBelow () {
        return filesList.get(filesList.size() - 1) != CaptionedFile.this;
      }

      @Override
      protected void onSwitchFrame (Text text) {
        files.measure(false);
      }
    });
    private long captionMediaKeyOffset;
    private final VariableFloat lastLineWidth = new VariableFloat(0);
    private final VariableFloat needBottomLineExpand = new VariableFloat(1f);
    private float tgx101MoveFactor = 1f; // TGx101: below 1 — its height is on the way to a new one

    public float getCheckFactor () {
      return checkAnimator != null ? checkAnimator.getFactor() * MathUtils.clamp(files.getMetadata().getSize() - 1f) : 0f;
    }

    public CaptionedFile (TdApi.Message message, FileComponent component, TdApi.FormattedText serverCaption) {
      this.receiverId = ++objectCount;
      this.messageId = message.id;
      this.component = component;
      this.serverCaption = serverCaption;
      this.pendingCaption = tdlib.getPendingMessageCaption(message.chatId, message.id);
      this.caption = new ReplaceAnimator<>(animator -> {
        if (isDestroyed()) return; // TGx101: nothing to measure in a message that goes away
        files.measure(needAnimateChanges());
        invalidate();
      }, TGX101_FOLD_CURVE, TGX101_FOLD_MS);
      updateCaption(false);
    }

    @Nullable org.thunderdog.challegram.util.text.Text tgx101CaptionText () {
      return captionWrapper != null ? captionWrapper.getCurrent() : null;
    }

    public boolean hasTextMedia () {
      return captionWrapper != null && captionWrapper.hasMedia();
    }

    @Override
    public boolean equals (@Nullable Object obj) {
      return obj == this || (obj instanceof CaptionedFile && ((CaptionedFile) obj).messageId == this.messageId);
    }

    @Override
    public int hashCode () {
      return BitwiseUtils.hashCode(messageId);
    }

    private boolean tgx101Transcribable (TdApi.Message message) {
      return component.isVoice() || Tgx101Transcription.isAudioFile(message.content);
    }

    private boolean hasCaption () {
      return !Td.isEmpty(effectiveCaption);
    }

    private boolean updateCaption (boolean animated) {
      return updateCaption(animated, false);
    }

    private boolean updateCaption (boolean animated, boolean force) {
      TdApi.FormattedText caption = translatedCaption != null ? translatedCaption : (this.pendingCaption != null ? this.pendingCaption : this.serverCaption);
      // TGx101: a voice message transcription is shown above its caption
      TdApi.Message fileMessage = getMessage(messageId);
      TdApi.FormattedText transcription = fileMessage != null && tgx101Transcribable(fileMessage) ? Tgx101Transcription.captionFor(tdlib, fileMessage) : null;
      if (transcription != null) {
        caption = Td.isEmpty(caption) ? transcription : Td.concat(transcription, new TdApi.FormattedText("\n\n", null), caption);
      }
      if (!Td.equalsTo(this.effectiveCaption, caption) || force) {
        // TGx101: a transcription that only goes on keeps its shown lines — no fade of the whole text, the new lines open below
        boolean goesOn = transcription != null && !Td.isEmpty(this.effectiveCaption) && !Tgx101Transcription.PENDING_BLANK.equals(this.effectiveCaption.text) && caption.text.startsWith(this.effectiveCaption.text);
        this.effectiveCaption = Td.isEmpty(caption) ? null : caption;
        if (this.captionWrapper != null) {
          this.captionMediaKeyOffset += this.captionWrapper.getMaxMediaCount();
        }
        TextWrapper wrapper;
        if (!Td.isEmpty(caption)) {
          wrapper = new TextWrapper(caption.text, getTextStyleProvider(), getTextColorSet())
            .setEntities(TextEntity.valueOf(tdlib, caption, openParameters()), (wrapper1, text, specificMedia) -> {
              if (captionWrapper == wrapper1) {
                invalidateTextMediaReceiver(text, specificMedia);
              }
            })
            .setHighlightText(getHighlightedText(Highlight.Pool.KEY_FILE_CAPTION, caption.text))
            .addTextFlags(Text.FLAG_BIG_EMOJI)
            .setClickCallback(clickCallback());
          wrapper.setBlockSwitches(blockSwitches);
          wrapper.setViewProvider(currentViews);
          wrapper.prepare(tgx101CaptionWidth(getContentMaxWidth()));
        } else {
          wrapper = null;
        }
        this.caption.replace(this.captionWrapper = wrapper, animated && !goesOn);
        return true;
      }
      return false;
    }

    @Override
    public int getSpacingStart (boolean isFirst) {
      return isFirst ? 0 : Screen.dp(SPACING);
    }

    @Override
    public int getSpacingEnd (boolean isLast) {
      if (isLast) {
        if (hasCaption() && useBubbles() && !useForward()) {
          return Math.max(0, Screen.dp(TEXT_MARGIN) - getBubbleContentPadding());
        }
        return 0;
      }
      return Screen.dp(SPACING);
    }

    /** TGx101: a voice's transcription and caption wrap inside the voice's own width (user 2026-11-03 «голосовые уже») */
    int tgx101CaptionWidth (int maxWidth) {
      if (component.isVoice()) {
        int own = component.getWidth();
        if (own > 0) return Math.min(maxWidth, own);
      }
      return maxWidth;
    }

    @Override
    public int getWidth () {
      return Math.max(component.getWidth(), hasCaption() ? captionWrapper.getWidth() : 0);
    }

    @Override
    public int getHeight () {
      return component.getHeight() + (hasCaption() ? Screen.dp(TEXT_MARGIN) + captionWrapper.getHeight() : 0);
    }

    // Animation

    private int calculateLastLineWidth () {
      if (captionWrapper != null) {
        // Time goes below a code block or an expandable quote at the end
        if (captionWrapper.getLastLineIsRtl() != Lang.rtl() ||
          (Config.CODE_BLOCK_TIME_BELOW && captionWrapper.endsWithCodeBlock()) ||
          captionWrapper.endsWithExpandableQuote()) {
          return BOTTOM_LINE_EXPAND_HEIGHT;
        }
        return captionWrapper.getLastLineWidth();
      } else {
        if (useBubbles() && component.tgx101BigPreview()) {
          int width = component.tgx101TimeLineWidth(computeBubbleTimePartWidth(true));
          return width != -1 ? width : BOTTOM_LINE_EXPAND_HEIGHT;
        }
        return component.getLastLineWidth();
      }
    }

    private boolean needExpandHeight () {
      if (useBubbles()) {
        int maxLineWidth = tgx101CaptionWidth(getRealContentMaxWidth()); // a voice keeps its own width: the time that doesn't fit in it takes its own row
        int lastLineWidth = calculateLastLineWidth();
        int bubbleTimePartWidth = computeBubbleTimePartWidth(/* includePadding */ true);
        boolean expand = needExpandBubble(lastLineWidth, bubbleTimePartWidth, maxLineWidth);
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && captionWrapper != null) {
          org.thunderdog.challegram.Tgx101Diag.mark("file time: message " + messageId + " last line " + lastLineWidth + " (caption " + captionWrapper.getLastLineWidth() + ", rtl " + captionWrapper.getLastLineIsRtl() + "), time " + bubbleTimePartWidth + ", max " + maxLineWidth + ", width " + getWidth() + " → " + (expand ? "own row" : "beside"));
        }
        return expand;
      }
      return false;
    }

    private int calculateVisualLastLineWidth () {
      int lastLineWidth = calculateLastLineWidth();
      if (useBubbles()) {
        int maxLineWidth = tgx101CaptionWidth(getRealContentMaxWidth()); // a voice keeps its own width: the time that doesn't fit in it takes its own row
        int bubbleTimePartWidth = computeBubbleTimePartWidth(/* includePadding */ true);
        if (needExpandBubble(lastLineWidth, bubbleTimePartWidth, maxLineWidth)) {
          return getWidth() - bubbleTimePartWidth;
        }
      }
      return lastLineWidth;
    }

    @Override
    public void finishAnimation (boolean applyFutureState) {
      tgx101MoveFactor = 1f;
      lastLineWidth.finishAnimation(applyFutureState);
      needBottomLineExpand.finishAnimation(applyFutureState);
    }

    @Override
    public boolean applyAnimation (float factor) {
      tgx101MoveFactor = factor;
      boolean changed = lastLineWidth.applyAnimation(factor);
      changed = needBottomLineExpand.applyAnimation(factor) || changed;
      return changed;
    }

    @Override
    public boolean hasChanges () {
      return this.lastLineWidth.differs(calculateVisualLastLineWidth()) ||
             this.needBottomLineExpand.differs(needExpandHeight() ? 1f : 0f);
    }

    @Override
    public void prepareChanges () {
      tgx101MoveFactor = 0f;
      this.lastLineWidth.setTo(calculateVisualLastLineWidth());
      this.needBottomLineExpand.setTo(needExpandHeight() ? 1f : 0f);
    }

    @Override
    public void applyChanges () {
      tgx101MoveFactor = 1f;
      this.lastLineWidth.set(calculateVisualLastLineWidth());
      this.needBottomLineExpand.set(needExpandHeight() ? 1f : 0f);
    }
  }
  // TGx101 (user 2026-10-06): the in-bubble selection works on a file's caption (the last captioned file of a group)
  private @Nullable CaptionedFile tgx101CaptionedFile () {
    for (int i = filesList.size() - 1; i >= 0; i--) {
      if (filesList.get(i).tgx101CaptionText() != null) return filesList.get(i);
    }
    return null;
  }

  @Override
  public @Nullable org.thunderdog.challegram.util.text.Text tgx101SelectableText () {
    CaptionedFile file = tgx101CaptionedFile();
    return file != null ? file.tgx101CaptionText() : null;
  }

  @Override
  public TdApi.Message tgx101SelectableMessage () {
    CaptionedFile file = tgx101CaptionedFile();
    TdApi.Message message = file != null ? getMessage(file.messageId) : null;
    return message != null ? message : getNewestMessage();
  }

  // (user 2026-11-04, the old «Выделить текст» window: «можно сделать выделение текста как при обычном?»): a voice message's
  // transcription is drawn as its caption, so it is selected the same way
  @Override
  public @Nullable TdApi.FormattedText tgx101SelectableFormatted () {
    CaptionedFile file = tgx101CaptionedFile();
    return file != null ? file.effectiveCaption : null;
  }

  @Override
  public boolean tgx101SelectableIsTranscription () {
    CaptionedFile file = tgx101CaptionedFile();
    TdApi.Message message = file != null ? getMessage(file.messageId) : null;
    return message != null && file.tgx101Transcribable(message) && Tgx101Transcription.doneText(tdlib, message) != null;
  }

  private final List<CaptionedFile> filesList = new ArrayList<>();
  private final ListAnimator<CaptionedFile> files = new ListAnimator<>(animator -> {
    if (rebuildContentDimensions()) {
      requestLayout();
    } else {
      invalidate();
    }
  }, TGX101_FOLD_CURVE, TGX101_FOLD_MS); // TGx101 (user 2026-11-27 «сделай анимацию плавнее»): 200 → 500 ms, a soft curve (reference measured 487–520 ms)

  // a voice's transcription opening / folding: the height and the text together, slower, eased out
  private static final long TGX101_FOLD_MS = 500L;
  private static final android.view.animation.Interpolator TGX101_FOLD_CURVE = androidx.core.view.animation.PathInterpolatorCompat.create(.25f, .1f, .1f, 1f);

  @NonNull
  private CaptionedFile newFile (TGMessage context, TdApi.Message message) {
    return newFile(context, message, message.content);
  }

  private CaptionedFile newFile (TGMessage context, TdApi.Message message, TdApi.MessageContent content) {
    FileComponent component;
    TdApi.FormattedText caption;
    boolean disallowTouch = true;
    //noinspection SwitchIntDef
    switch (content.getConstructor()) {
      case TdApi.MessageDocument.CONSTRUCTOR: {
        TdApi.MessageDocument document = (TdApi.MessageDocument) content;
        component = new FileComponent(context, message, document.document);
        caption = document.caption;
        disallowTouch = false; // TGx101: the file name and size open the file too, not only the icon
        break;
      }
      case TdApi.MessageAudio.CONSTRUCTOR: {
        TdApi.MessageAudio audio = (TdApi.MessageAudio) content;
        component = new FileComponent(context, message, audio.audio, message, context.manager);
        caption = audio.caption;
        disallowTouch = false; // TGx101: same for music
        break;
      }
      case TdApi.MessageVoiceNote.CONSTRUCTOR: {
        TdApi.MessageVoiceNote voiceNote = (TdApi.MessageVoiceNote) content;
        component = new FileComponent(context, message, voiceNote.voiceNote, message, context.manager);
        caption = voiceNote.caption;
        disallowTouch = false;
        break;
      }
      default: {
        throw new IllegalArgumentException(content.toString());
      }
    }
    if (disallowTouch) {
      component.setDisallowBoundTouch();
    }
    component.setViewProvider(context.currentViews);
    return new CaptionedFile(message, component, caption);
  }

  protected TGMessageFile (MessagesManager context, TdApi.Message msg) {
    this(context, msg, msg.content);
  }

  protected TGMessageFile (MessagesManager context, TdApi.Message msg, TdApi.MessageContent messageContent) {
    super(context, msg);
    checkHasEditedMedia();
    filesList.add(newFile(this, msg, messageContent));
    files.reset(filesList, false);
    if (Tgx101Transcription.canTranscribe(messageContent)) {
      Tgx101Transcription.addListener(this); // TGx101
    }
  }

  @Override
  protected boolean isBeingEdited () {
    if (hasEditedMedia) {
      return true;
    }

    for (CaptionedFile file : filesList) {
      if (file.pendingCaption != null)
        return true;
    }
    return false;
  }

  @Override
  protected boolean isSupportedMessageContent (TdApi.Message message, TdApi.MessageContent messageContent) {
    return messageContent.getConstructor() == TdApi.MessageVoiceNote.CONSTRUCTOR
      || messageContent.getConstructor() == TdApi.MessageAudio.CONSTRUCTOR
      || messageContent.getConstructor() == TdApi.MessageDocument.CONSTRUCTOR;
  }

  @Override
  protected boolean isSupportedMessagePendingContent (@NonNull MessageEditMediaPending pending) {
    return pending.isDocument() || pending.isAudio();
  }

  @Override
  protected int onMessagePendingContentChanged (long chatId, long messageId, int oldHeight) {
    checkHasEditedMedia();

    final TdApi.Message message = getMessage(messageId);
    return updateMessageContentImpl(chatId, messageId, message != null ? message.content : null) != 0 ? MESSAGE_INVALIDATED : MESSAGE_NOT_CHANGED;
  }

  @Override
  protected void onMessageContentOpened (long messageId) {
    for (CaptionedFile file : filesList) {
      if (file.messageId == messageId) {
        file.component.onContentOpened();
      }
    }
  }

  @Override
  protected void onMessageIdChanged (long oldMessageId, long newMessageId, boolean success) {
    for (CaptionedFile file : filesList) {
      if (file.messageId == oldMessageId) {
        file.messageId = newMessageId;
        file.component.getFileProgress().updateMessageId(oldMessageId, newMessageId, success);
      }
    }
  }

  @Override
  protected boolean onMessageContentChanged (TdApi.Message message, TdApi.MessageContent oldContent, TdApi.MessageContent newContent, boolean isBottomMessage) {
    updateMessageContent(message, newContent, isBottomMessage);
    return true;
  }

  @Override
  protected boolean updateMessageContent (TdApi.Message message, TdApi.MessageContent newContent, boolean isBottomMessage) {
    return updateMessageContentImpl(message.chatId, message.id, newContent) != 0;
  }

  @Nullable
  private CaptionedFile findCaptionedFile (long messageId) {
    for (CaptionedFile file : filesList) {
      if (file.messageId == messageId) {
        return file;
      }
    }

    return null;
  }

  @Nullable
  public FileComponent findFileComponent (long messageId) {
    CaptionedFile file = findCaptionedFile(messageId);
    return file != null ? file.component : null;
  }

  private static final int FLAG_CHANGED_LAYOUT = 1;
  private static final int FLAG_CHANGED_TEXT_RECEIVERS = 1 << 1;
  private static final int FLAG_CHANGED_CONTENT_RECEIVERS = 1 << 2;

  private int updateMessageContentImpl (long chatId, long messageId, @Nullable TdApi.MessageContent content) {
    final CaptionedFile file = findCaptionedFile(messageId);
    final TdApi.Message message = getMessage(messageId);
    if (file == null || message == null) {
      return 0;
    }

    FileComponent component = file.component;
    if (component == null) {
      return 0;
    }

    int result = 0;
    FileComponent newComponent = null;


    final TdApi.FormattedText pendingCaption = tdlib.getPendingMessageCaption(chatId, messageId);
    file.pendingCaption = pendingCaption;
    boolean hadMedia = file.hasTextMedia();
    if (file.updateCaption(needAnimateChanges()) && (hadMedia || file.hasTextMedia())) {
      result |= FLAG_CHANGED_TEXT_RECEIVERS | FLAG_CHANGED_LAYOUT;
    }

    final MessageEditMediaPending pending = tdlib.getPendingMessageMedia(chatId, messageId);
    if (pending != null && pending.getFile() != null) {
      if (pending.isDocument()) {
        if (component.isDocument()) {
          component.setDoc(pending.getDocument());
        } else {
          newComponent = new FileComponent(this, message, pending.getDocument());
        }
        result |= FLAG_CHANGED_CONTENT_RECEIVERS | FLAG_CHANGED_LAYOUT;
      } else if (pending.isAudio()) {
        if (component.isAudio()) {
          component.setAudio(pending.getAudio(), getMessage(messageId), manager);
        } else {
          newComponent = new FileComponent(this, message, pending.getAudio(), message, manager);
        }
        result |= FLAG_CHANGED_CONTENT_RECEIVERS | FLAG_CHANGED_LAYOUT;
      }
    } else if (content != null && pendingCaption == null) {
      TdApi.FormattedText serverCaption = null;
      switch (content.getConstructor()) {
        case TdApi.MessageDocument.CONSTRUCTOR: {
          TdApi.MessageDocument document = (TdApi.MessageDocument) content;
          serverCaption = document.caption;
          if (component.isDocument()) {
            component.setDoc(document.document, message);
          } else {
            newComponent = new FileComponent(this, message, document.document);
          }
          result |= FLAG_CHANGED_CONTENT_RECEIVERS | FLAG_CHANGED_LAYOUT;
          break;
        }
        case TdApi.MessageAudio.CONSTRUCTOR: {
          TdApi.MessageAudio audio = (TdApi.MessageAudio) content;
          serverCaption = audio.caption;
          if (component.isAudio()) {
            component.setAudio(audio.audio, getMessage(messageId), manager);
          } else {
            newComponent = new FileComponent(this, message, audio.audio, message, manager);
          }
          result |= FLAG_CHANGED_CONTENT_RECEIVERS | FLAG_CHANGED_LAYOUT;
          break;
        }
        case TdApi.MessageVoiceNote.CONSTRUCTOR: {
          TdApi.MessageVoiceNote voiceNote = (TdApi.MessageVoiceNote) content;
          serverCaption = voiceNote.caption;
          if (component.isVoice()) {
            component.setVoice(voiceNote.voiceNote, getMessage(messageId), manager);
          } else {
            newComponent = new FileComponent(this, message, voiceNote.voiceNote, message, manager);
          }
          result |= FLAG_CHANGED_CONTENT_RECEIVERS | FLAG_CHANGED_LAYOUT;
          break;
        }
        default:
          break;
      }

      boolean hadTextMedia = file.hasTextMedia();
      file.serverCaption = serverCaption;
      boolean changed = file.updateCaption(needAnimateChanges());
      if (changed && (hadTextMedia || file.hasTextMedia())) {
        result |= FLAG_CHANGED_TEXT_RECEIVERS;
      }
    }

    if (newComponent != null) {
      file.component.performDestroy();
      file.component = newComponent;
      component = newComponent;
      component.buildLayout(getContentMaxWidth());
    }

    if (BitwiseUtils.hasFlag(result, FLAG_CHANGED_TEXT_RECEIVERS)) {
      invalidateTextMediaReceiver();
    }
    if (BitwiseUtils.hasFlag(result, FLAG_CHANGED_CONTENT_RECEIVERS)) {
      invalidateContentReceiver(messageId, file.receiverId);
    }
    if (BitwiseUtils.hasFlag(result, FLAG_CHANGED_LAYOUT)) {
      if (newComponent == null) {
        component.rebuildLayout();
      }
      files.measure(needAnimateChanges());
    }

    return result;
  }

  @Override
  protected void onUpdateHighlightedText () {
    if (filesList == null) return;
    for (CaptionedFile file : filesList) {
      file.updateCaption(needAnimateChanges(), true);
    }
    rebuildContent();
  }

  @Override
  public void autoDownloadContent (TdApi.ChatType type) {
    for (CaptionedFile file : filesList) {
      file.component.getFileProgress().downloadAutomatically(type);
    }
  }

  @Override
  protected void onMessageAttachedToView (@NonNull MessageView view, boolean attached) {
    for (CaptionedFile file : filesList) {
      file.component.getFileProgress().notifyInvalidateTargetsChanged();
    }
  }

  @Override
  protected int getFooterPaddingTop () {
    return Screen.dp(filesList.get(filesList.size() - 1).hasCaption() ? 3f : 6f);
  }

  @Override
  protected int getFooterPaddingBottom () {
    return Screen.dp(4f);
  }

  @Override
  protected void buildContent (int maxWidth) {
    // TGx101 (a tester's crash 2026-12-02, 0.3.400: ConcurrentModificationException here, under MessagesLoader.processMessages on the
    // TDLib thread): the list's entries change while it is built (an animation ends, a file or a caption updates) — walk it by index,
    // an iterator throws on any change
    for (int i = 0; i < files.size(); i++) {
      final ListAnimator.Entry<CaptionedFile> entry;
      try {
        entry = files.getEntry(i);
      } catch (IndexOutOfBoundsException e) {
        break;
      }
      if (entry == null) {
        continue;
      }
      entry.item.component.buildLayout(maxWidth);
      for (ListAnimator.Entry<TextWrapper> caption : entry.item.caption) {
        caption.item.prepare(entry.item.tgx101CaptionWidth(maxWidth));
      }
      entry.item.caption.measure(false);
    }
    files.measure(false);
  }

  @Override
  protected void onMessageContainerDestroyed () {
    for (CaptionedFile file : filesList) {
      file.component.performDestroy();
      file.caption.clear(false);
    }
  }

  @Override
  public void requestTextMedia (ComplexReceiver textMediaReceiver) {
    final int maxMediaCountPerMessage = Integer.MAX_VALUE / (TdConstants.MAX_MESSAGE_GROUP_SIZE * 10);
    int startKey = 0;
    for (CaptionedFile file : filesList) {
      if (file.captionWrapper != null) {
        if (maxMediaCountPerMessage <= file.captionMediaKeyOffset)
          throw new IllegalStateException();
        file.captionWrapper.requestMedia(textMediaReceiver, startKey + file.captionMediaKeyOffset, maxMediaCountPerMessage - file.captionMediaKeyOffset);
      }
      startKey += maxMediaCountPerMessage;
    }
  }

  @Override
  protected void drawContent (MessageView view, Canvas c, final int startX, final int startY, int maxWidth, ComplexReceiver receiver) {
    float alpha = getTranslationLoadingAlphaValue();

    final int backgroundColor = getContentBackgroundColor();
    final int contentReplaceColor = getContentReplaceColor();
    final boolean clip = useBubbles();
    final int restoreToCount;
    if (clip) {
      restoreToCount = Views.save(c);
      c.clipRect(getActualLeftContentEdge(), getTopContentEdge(), getActualRightContentEdge(), getBottomContentEdge());
    } else {
      restoreToCount = -1;
    }
    for (ListAnimator.Entry<CaptionedFile> entry : files) {
      ImageReceiver imageReceiver = receiver.getImageReceiver(entry.item.receiverId);
      DoubleImageReceiver previewReceiver = receiver.getPreviewReceiver(entry.item.receiverId);
      RectF rectF = entry.getRectF();
      rectF.offset(0, startY);
      int pressColor = ColorUtils.alphaColor(entry.item.getCheckFactor(), Theme.getColor(getPressColorId()));
      if (useBubbles()) {
        boolean first = entry.getIndex() == 0;
        boolean last = entry.getIndex() + 1 == filesList.size();
        int left = getActualLeftContentEdge();
        int right = getActualRightContentEdge();
        int top = getTopContentEdge();
        int bottom = getBottomContentEdge();
        Paint paint = Paints.fillingPaint(pressColor);
        if (first || last) {
          RectF drawRect = Paints.getRectF();
          Path path = Paints.getPath();
          path.reset();
          drawRect.set(left, first ? top : rectF.top, right, last ? bottom : rectF.bottom);
          DrawAlgorithms.buildPath(path, drawRect, first ? getBubbleTopLeftRadius() : 0, first ? getBubbleTopRightRadius() : 0, last ? getBubbleBottomRightRadius() : 0, last ? getBubbleBottomLeftRadius() : 0);
          c.drawPath(path, paint);
        } else {
          c.drawRect(left, rectF.top, right, rectF.bottom, paint);
        }
      }
      int contentStartY = Math.round(rectF.top + entry.getSpacingStart());
      entry.item.component.tgx101SetContentWidth(useBubbles() ? getContentWidth() : 0);
      entry.item.component.draw(view, c, startX, contentStartY, previewReceiver, imageReceiver, backgroundColor, useBubbles() ? ColorUtils.compositeColor(contentReplaceColor, pressColor) : contentReplaceColor, entry.getVisibility(), entry.item.getCheckFactor());
      if (entry.item.component.tgx101HasDots() && tgx101HasMenuDots() && org.thunderdog.challegram.unsorted.Settings.instance().tgx101MediaDots() == org.thunderdog.challegram.unsorted.Settings.TGX101_MEDIA_DOTS_ON) {
        // TGx101: ⋮ in the top right corner of the card — a finger-sized area around it opens the message menu
        float dotsX = tgx101DotsRight() - Screen.dp(4f);
        float dotsY = contentStartY + Screen.dp(8f);
        Paint dotPaint = Paints.fillingPaint(ColorUtils.alphaColor(entry.getVisibility() * alpha, getDecentColor()));
        for (int d = 0; d < 3; d++) {
          c.drawCircle(dotsX, dotsY + Screen.dp(5f) * d, Screen.dp(1.6f), dotPaint);
        }
      }
      boolean tgx101Dots = Tgx101Transcription.pendingBlank(tdlib, getMessage(entry.item.messageId));
      for (ListAnimator.Entry<TextWrapper> caption : entry.item.caption) {
        int right = useBubbles() ? startX + getContentWidth() : startX + Math.max(entry.item.component.getWidth(), caption.item.getWidth());
        caption.item.setCodeBlockEnd(useBubbles() ?
          getActualRightContentEdge() - getBubblePaddingRight() :
          Text.NO_CODE_BLOCK_END);
        int captionTop = contentStartY + entry.item.component.getHeight() + Screen.dp(TEXT_MARGIN);
        // TGx101 (user 2026-11-27 video «у нас это сломалось»): a folding transcription faded over the messages below —
        // the file's height folds faster than its text fades; the text is cut at the file's current (animated) bottom
        int tgx101Clip = Views.save(c);
        c.clipRect(startX - Screen.dp(8f), contentStartY, right + Screen.dp(8f), rectF.bottom);
        caption.item.draw(c, startX, right, 0, captionTop, null, entry.getVisibility() * caption.getVisibility() * alpha, view.getTextMediaReceiver());
        Views.restore(c, tgx101Clip);
        if (tgx101Dots && caption.item == entry.item.captionWrapper) {
          // (user 2026-11-10): the transcription on its way — the dots hop over the blank where its text will be
          float a = entry.getVisibility() * caption.getVisibility() * alpha;
          Tgx101HopDots.draw(c, startX + Tgx101HopDots.width() / 2f + Screen.dp(2f), captionTop + caption.item.getLineCenterY(), ColorUtils.alphaColor(a, getTextColor()));
          if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && android.os.SystemClock.uptimeMillis() - tgx101DotsLoggedAt > 3000) {
            tgx101DotsLoggedAt = android.os.SystemClock.uptimeMillis();
            org.thunderdog.challegram.Tgx101Diag.mark("transcription dots: voice " + entry.item.messageId + " drawn, alpha " + a + " (entry " + entry.getVisibility() + ", caption " + caption.getVisibility() + ", view " + alpha + ")");
          }
          view.postInvalidateOnAnimation();
        }
      }
    }
    if (tgx101HighlightedChildId() != 0) {
      RectF row = tgx101FileRow(tgx101HighlightedChildId(), startY);
      if (row != null) {
        // the frame stands inside the bubble, clear of its rim, round the file with its caption
        float left = useBubbles() ? getActualLeftContentEdge() + Screen.dp(3f) : startX - Screen.dp(6f);
        float right = useBubbles() ? getActualRightContentEdge() - Screen.dp(3f) : startX + maxWidth + Screen.dp(6f);
        float top = Math.max(row.top - Screen.dp(2f), useBubbles() ? getTopContentEdge() + Screen.dp(3f) : row.top - Screen.dp(2f));
        float bottom = Math.min(row.bottom + Screen.dp(2f), useBubbles() ? getBottomContentEdge() - Screen.dp(3f) : row.bottom + Screen.dp(2f));
        RectF frame = Paints.getRectF();
        frame.set(left, top, right, bottom);
        float radius = Screen.dp(10f);
        Paint outline = tgx101OutlinePaint();
        c.drawRoundRect(frame, radius, radius, Paints.fillingPaint(ColorUtils.alphaColor(.16f, outline.getColor())));
        c.drawRoundRect(frame, radius, radius, outline);
        if (tgx101OutlineAppearing()) view.postInvalidateOnAnimation();
      }
    }
    if (clip) {
      Views.restore(c, restoreToCount);
    }
  }

  /** where the file of {@code messageId} stands with its caption; null — it isn't in this group */
  private @Nullable RectF tgx101FileRow (long messageId, int startY) {
    for (ListAnimator.Entry<CaptionedFile> entry : files) {
      if (entry.item.messageId == messageId) {
        RectF row = new RectF(entry.getRectF());
        row.top += entry.getSpacingStart();
        row.offset(0, startY);
        return row;
      }
    }
    return null;
  }

  @Override
  protected int[] tgx101ItemBounds (long messageId) {
    RectF row = tgx101FileRow(messageId, getContentY());
    return row != null ? new int[] {Math.round(row.top), Math.round(row.bottom)} : null;
  }

  private static final float TEXT_MARGIN = 10f;
  private static final float SPACING = 3.5f;

  @Override
  public boolean needComplexReceiver () {
    return true;
  }

  @Override
  public void requestMediaContent (ComplexReceiver receiver, boolean invalidate, int invalidateArg) {
    for (ListAnimator.Entry<CaptionedFile> entry : files) {
      if (invalidate && invalidateArg > 0 && entry.item.receiverId != invalidateArg) {
        continue;
      }
      ImageReceiver imageReceiver = receiver.getImageReceiver(entry.item.receiverId);
      DoubleImageReceiver previewReceiver = receiver.getPreviewReceiver(entry.item.receiverId);
      int radius = entry.item.component.getContentRadius(Config.USE_SCALED_ROUNDINGS ? Screen.dp(Theme.getImageRadius()) : 0);
      previewReceiver.setRadius(radius);
      imageReceiver.setRadius(radius);
      if (!invalidate || invalidateArg == entry.item.receiverId) {
        entry.item.component.requestPreview(previewReceiver);
      }
      entry.item.component.requestContent(imageReceiver);
    }
  }

  // TGx101 (user 2026-12-10, screenshot vs the reference «Переслано от Ισαήη»: «слишком большое расстояние от времени
  // 11:39 до 0:07»): a voice whose time takes its own line had ~9 dp between «00:07» and the time against ~4 in the
  // reference — the line rises into the empty room under the duration
  @Override
  protected int tgx101TimeRowOverlap () {
    if (filesList != null && filesList.size() == 1) {
      CaptionedFile e = filesList.get(0);
      if (e.captionWrapper == null && e.component.tgx101IsTwoRowVoice()) return Screen.dp(6f);
    }
    return 0;
  }

  /** (user 2026-12-31, mockup 1): a voice's time ends exactly under «→A»'s edge — the digits stopped a dp short of it, the ticks a dp past it */
  @Override
  protected int getAbsolutelyRealRightContentEdge (android.view.View view, int timePartWidth) {
    int edge = super.getAbsolutelyRealRightContentEdge(view, timePartWidth);
    return edge + Math.round((Screen.dp(isOutgoingBubble() ? -1f : 1.5f) - tgx101ForwardField()) * tgx101VoiceTimeFactor());
  }

  /** (user 2026-12-31, as the official app) its time in the very corner, lower than the duration */
  @Override
  protected int getBubbleTimePartOffsetY () {
    return super.getBubbleTimePartOffsetY() + Math.round((Screen.dp(-1.5f) + tgx101ForwardField()) * tgx101VoiceTimeFactor());
  }

  /** a forwarded message's bubble has 2 dp wider fields than any other */
  private int tgx101ForwardField () {
    return useForward() ? xBubblePaddingSmall : 0;
  }

  @Override
  public boolean setMessageInteractionInfo (long messageId, TdApi.MessageInteractionInfo interactionInfo) {
    boolean changed = super.setMessageInteractionInfo(messageId, interactionInfo);
    if (changed) tgx101FitVoiceTime();
    return changed;
  }

  @Override
  public boolean setIsPinned (long messageId, boolean isPinned) {
    boolean changed = super.setIsPinned(messageId, isPinned);
    if (changed) tgx101FitVoiceTime();
    return changed;
  }

  private void tgx101FitVoiceTime () {
    if (filesList != null && filesList.size() == 1 && filesList.get(0).component.tgx101WaveWidthChanged()) rebuildAndUpdateContent();
  }

  /** 1 — a lone voice with its time on the duration's line, 0 — any other */
  private float tgx101VoiceTimeFactor () {
    if (filesList == null || filesList.size() != 1 || !useBubble() || hasFooter()) return 0f;
    CaptionedFile e = filesList.get(0);
    if (!e.component.tgx101IsTwoRowVoice()) return 0f;
    // the time comes down to the row only when the text and the reactions are nearly gone
    final float near = .35f;
    float factor = 1f - MathUtils.clamp(e.caption.getMetadata().getTotalVisibility() / near);
    if (useReactionBubbles()) factor *= 1f - MathUtils.clamp(messageReactions.getVisibility() / near);
    return factor;
  }

  @Override
  protected boolean tgx101TimeBesideForwardedCaption () {
    if (filesList == null || filesList.isEmpty()) return false;
    CaptionedFile last = filesList.get(filesList.size() - 1);
    // (2026-12-31) a forwarded voice keeps its time on the duration's line, as any other voice — it took a row of its own
    return last.captionWrapper != null || (filesList.size() == 1 && last.component.tgx101IsTwoRowVoice());
  }

  @Override
  protected float getIntermediateBubbleExpandFactor () {
    return filesList.get(filesList.size() - 1).needBottomLineExpand.get();
  }

  @Override
  protected int getAnimatedBottomLineWidth (int bubbleTimePartWidth) {
    return Math.round(filesList.get(filesList.size() - 1).lastLineWidth.get());
  }

  @Override
  protected int getBottomLineContentWidth () {
    return BOTTOM_LINE_DEFINE_BY_FACTOR;
  }

  @Override
  protected int getSwitchingTextCount () {
    return filesList.size();
  }

  @Override
  protected @Nullable Text getSwitchingText (int index) {
    final TextWrapper wrapper = filesList.get(index).captionWrapper;
    return wrapper != null ? wrapper.getCurrent() : null;
  }

  @Override
  protected BlockSwitches getBlockSwitches (int index) {
    return filesList.get(index).blockSwitches;
  }

  @Override
  protected boolean isSwitchingTextTranslated (int index) {
    return filesList.get(index).translatedCaption != null;
  }

  @Override
  protected long getSwitchingTextMessageId (int index) {
    return filesList.get(index).messageId;
  }

  @Override
  protected int getContentWidth () {
    return Math.round(files.getMetadata().getMaximumItemWidth());
  }

  // (user's video 2026-11-04 16:47, a post with files: an opened quote lay over the reactions, the bubble didn't grow): the text's height
  // is the folding quote's of this frame — the files' sizes follow it
  @Override
  protected void tgx101OnQuoteToggled () {
    files.measure(false);
    super.tgx101OnQuoteToggled();
  }

  // TGx101: a voice message keeps its own width — a long reply or name is cut, not stretching the bubble (user 2026-10-30: «все в едином размере, кнопки на одном месте»)
  @Override
  protected boolean tgx101ContentMoving () {
    return filesList != null && !filesList.isEmpty() && filesList.get(filesList.size() - 1).tgx101MoveFactor < 1f;
  }

  @Override
  protected boolean allowBubbleHorizontalExtend () {
    return filesList == null || !(filesList.size() == 1 && filesList.get(0).component.isVoice());
  }

  @Override
  protected void buildReactions (boolean animated) {
    if (!useBubble() || !useReactionBubbles()) {
      super.buildReactions(animated);
    } else {
      int contentWidth = Math.round(files.getMetadata().getMaximumItemWidth());
      messageReactions.measureReactionBubbles(Math.max(contentWidth, (int)(getEstimatedContentMaxWidth() * 0.75f)), computeBubbleTimePartWidth(true, true));
      messageReactions.resetReactionsAnimator(animated);
    }
  }

  @Override
  protected int getContentHeight () {
    return Math.round(files.getMetadata().getTotalHeight());
  }

  @Override
  protected void onMessageCombinedWithOtherMessage (TdApi.Message otherMessage, boolean atBottom, boolean local) {
    checkHasEditedMedia();

    CaptionedFile file = newFile(this, otherMessage);
    if (local) {
      int maxWidth = getContentMaxWidth();
      if (maxWidth > 0) {
        file.component.buildLayout(maxWidth);
        if (file.hasCaption()) {
          file.captionWrapper.prepare(file.tgx101CaptionWidth(maxWidth));
          file.caption.measure(false);
        }
      }
    }
    if (atBottom) {
      filesList.add(file);
    } else {
      filesList.add(0, file);
    }
    files.reset(filesList, needAnimateChanges());
    if (local) {
      invalidateContentReceiver(otherMessage.id, file.receiverId);
    }
  }

  @Override
  protected void onMessageCombinationRemoved (TdApi.Message message, int index) {
    CaptionedFile file = filesList.remove(index);
    file.component.performDestroy();
    files.reset(filesList, needAnimateChanges());
  }

  @Override
  public long findChildMessageIdUnder (float x, float y) {
    if (x >= getContentX() && x < getContentX() + getContentWidth() && y >= getContentY() && y < getContentY() + getContentHeight()) {
      for (ListAnimator.Entry<CaptionedFile> entry : files) {
        RectF rectF = entry.getRectF();
        rectF.offset(0, getContentY());
        if (y >= rectF.top && y < rectF.bottom) {
          return entry.item.messageId;
        }
      }
    }
    return 0;
  }

  @Override
  protected void onAnimatorAttachedToMessage (long messageId, FactorAnimator animator) {
    for (CaptionedFile file : filesList) {
      if (file.messageId == messageId) {
        file.checkAnimator = animator;
        break;
      }
    }
  }

  @Override
  protected void onMessageSelectionChanged (long messageId, float selectionFactor, boolean needInvalidate) {
    if (needInvalidate) {
      invalidate();
    }
  }

  // Touch


  private boolean tgx101MenuZoneTouch;

  /** TGx101 (user 2026-10-06): ⋮ on document cards in the normal mode (the iOS long-press mode uses the long press) */
  private boolean tgx101HasMenuDots () {
    return !org.thunderdog.challegram.unsorted.Settings.instance().tgx101LongPressMenu() && org.thunderdog.challegram.unsorted.Settings.instance().tgx101MediaDots() != org.thunderdog.challegram.unsorted.Settings.TGX101_MEDIA_DOTS_OFF;
  }

  /** («Клод TGX» 2026-12-29 «почему функции смещаются на каких-то треках»): views and time widen a bubble past a short title,
   *  and the ⋮ stood at the title's end, elsewhere on each song. It holds on to the bubble's own right edge */
  private int tgx101DotsRight () {
    int right = getContentX() + getContentWidth();
    return useBubbles() ? Math.max(right, getActualRightContentEdge() - getBubblePaddingRight()) : right;
  }

  /** TGx101: a finger-sized area around the ⋮ (top right of the first card) opens the message menu, the rest opens the file */
  private boolean isInMenuZone (float x, float y) {
    if (filesList.isEmpty() || !filesList.get(0).component.tgx101HasDots() || !tgx101HasMenuDots()) return false;
    for (CaptionedFile file : filesList) {
      if (file.component.tgx101IsOnSlider(x, y)) return false; // the end of a playing song's slider lies under ⋮
    }
    int zone = Screen.dp(48f);
    int right = tgx101DotsRight() + Screen.dp(12f);
    int top = getContentY();
    return x >= right - zone - Screen.dp(12f) && x <= right && y >= top - Screen.dp(8f) && y <= top + zone;
  }

  @Override
  public boolean onTouchEvent (MessageView view, MotionEvent e) {
    if (e.getAction() == MotionEvent.ACTION_DOWN) {
      tgx101MenuZoneTouch = isInMenuZone(e.getX(), e.getY());
    }
    if (tgx101MenuZoneTouch) {
      boolean menuRes = super.onTouchEvent(view, e);
      if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
        tgx101MenuZoneTouch = false;
      }
      return menuRes;
    }
    boolean res;
    if (e.getAction() == MotionEvent.ACTION_UP && isFileTouchCaught()) {
      // TGx101: a tap on the file (name, size) opens it; the message menu must not open as well
      MotionEvent cancel = MotionEvent.obtain(e);
      cancel.setAction(MotionEvent.ACTION_CANCEL);
      super.onTouchEvent(view, cancel);
      cancel.recycle();
      res = true;
    } else {
      res = super.onTouchEvent(view, e);
    }
    for (CaptionedFile file : filesList) {
      for (ListAnimator.Entry<TextWrapper> caption : file.caption) {
        if (caption.item.onTouchEvent(view, e)) {
          res = true;
        }
      }
      if (file.component.onTouchEvent(view, e)) {
        res = true;
      }
    }
    return res;
  }

  private boolean isFileTouchCaught () {
    for (CaptionedFile file : filesList) {
      if (file.component.isTouchCaught()) {
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean performLongPress (View view, float x, float y) {
    boolean res = super.performLongPress(view, x, y);
    for (ListAnimator.Entry<CaptionedFile> entry : files) {
      entry.item.component.clearTouch();
      for (ListAnimator.Entry<TextWrapper> caption : entry.item.caption) {
        if (caption.item.performLongPress(view)) {
          res = true;
        }
      }
    }
    return res;
  }

  @Override
  public MediaViewThumbLocation getMediaThumbLocation (long messageId, View view, int viewTop, int viewBottom, int top) {
    for (ListAnimator.Entry<CaptionedFile> entry : files) {
      if (entry.item.messageId == messageId) {
        return entry.item.component.getMediaThumbLocation(view, viewTop, viewBottom, top);
      }
    }
    return null;
  }

  // Document actions

  @Override
  protected boolean onLocaleChange () {
    boolean changed = false;
    for (ListAnimator.Entry<CaptionedFile> entry : files) {
      changed = entry.item.component.onLocaleChange() || changed;
    }
    return changed;
  }

  private TdApi.FormattedText getTranslationSafeText (TdApi.FormattedText text) {
    if (translationStyleMode() == Settings.TRANSLATE_MODE_POPUP) return text;
    return new TdApi.FormattedText(text.text.replaceAll("\uD83D\uDCC4", "\uD83D\uDCD1"), text.entities);
  }

  @Nullable
  @Override
  public TdApi.FormattedText getTextToTranslateImpl () {
    if (filesList == null) {
      return null;
    }
    if (filesList.size() == 1) {
      CaptionedFile file = filesList.get(0);
      return file.hasCaption() ? getTranslationSafeText(file.serverCaption) : null;
    }

    TdApi.FormattedText resultText = new TdApi.FormattedText("", new TdApi.TextEntity[0]);
    TdApi.FormattedText sep = new TdApi.FormattedText(translationStyleMode() == Settings.TRANSLATE_MODE_POPUP ? "\n\n": "\n\n\uD83D\uDCC4\n", new TdApi.TextEntity[0]);
    int filesWithCaption = 0;

    for (CaptionedFile file : filesList) {
      if (file.hasCaption()) {
        resultText = Td.concat(resultText, sep, getTranslationSafeText(file.serverCaption));
        filesWithCaption++;
      } else {
        resultText = Td.concat(resultText, sep);
      }
    }

    return filesWithCaption > 0 ? Td.trim(resultText) : null;
  }

  @Override
  protected void setTranslationResult (@Nullable TdApi.FormattedText text) {
    ArrayList<TdApi.FormattedText> translatedParts = null;
    if (text != null) {
      translatedParts = new ArrayList<>(filesList.size());
      String sep = "\uD83D\uDCC4";
      int indexStart = text.text.startsWith(sep) ? sep.length() : 0;
      while (true) {
        int index = text.text.indexOf(sep, indexStart);
        TdApi.FormattedText part = (index == -1) ? Td.substring(text, indexStart) : Td.substring(text, indexStart, index);
        translatedParts.add(Td.trim(part));
        if (index == -1) {
          break;
        };
        indexStart = index + sep.length();
      }
    }

    if (translatedParts != null && translatedParts.size() != filesList.size()) {
      translatedParts = null;
    }

    for (int a = 0; a < filesList.size(); a++) {
      CaptionedFile file = filesList.get(a);
      TdApi.FormattedText caption = translatedParts != null ? translatedParts.get(a) : null;
      file.translatedCaption = !Td.isEmpty(caption) ? caption : null;
      file.updateCaption(needAnimateChanges(), true);
    }
    rebuildAndUpdateContent();
    invalidateTextMediaReceiver();
    super.setTranslationResult(text);
  }



  private boolean hasEditedMedia;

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

  // TGx101: background transcription finished or changed for one of the voice messages here

  @Override
  public void onTranscriptionChanged (long chatId, long messageId) {
    if (chatId != getChatId() || isDestroyed()) return;
    boolean changed = false;
    for (CaptionedFile file : filesList) {
      if (file.messageId == messageId) {
        changed |= file.updateCaption(needAnimateChanges(), true);
      }
    }
    if (messageId == tgx101FollowTopId) manager().tgx101KeepMessageTop(messageId, tgx101GrowthAhead(), TGX101_FOLD_MS + 100);
    if (changed) {
      // (user 2026-11-04 «анимации раскрытия нет», recorded: the whole height changed in one frame): a rebuild measures the file
      // at once and ended the move before it began; the text is already laid out, the file only measures itself animated
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
        TdApi.Message changedMessage = getMessage(messageId);
        org.thunderdog.challegram.Tgx101Diag.mark("transcription: voice " + messageId + " text " + (changedMessage != null && Tgx101Transcription.captionFor(tdlib, changedMessage) != null ? "shown" : "hidden") + ", by the button " + (messageId == tgx101FollowTopId) + ", animated " + needAnimateChanges());
      }
      if (needAnimateChanges()) {
        files.measure(true);
      } else {
        rebuildAndUpdateContent();
      }
      invalidateTextMediaReceiver();
      // (user 2026-11-04 15:37): no second move to show the message's start — its top stands still or stops mid-screen as it opens
      if (messageId == tgx101FollowTopId) {
        TdApi.Message fileMessage = getMessage(messageId);
        if (fileMessage == null || Tgx101Transcription.doneText(tdlib, fileMessage) != null) {
          tgx101FollowTopId = 0;
        }
      }
    }
    invalidate(); // the "A" button state
  }

  /** How much taller the files are going to be than they are shown now */
  private int tgx101GrowthAhead () {
    int height = 0;
    for (int i = 0; i < filesList.size(); i++) {
      CaptionedFile file = filesList.get(i);
      height += file.getSpacingStart(i == 0) + file.getHeight() + file.getSpacingEnd(i + 1 == filesList.size());
    }
    return height - getContentHeight();
  }

  private long tgx101DotsLoggedAt;
  private long tgx101FollowTopId; // TGx101: the voice message whose transcription the user just opened

  public void onTranscribeButtonClick (long messageId) {
    TdApi.Message message = getMessage(messageId);
    if (message != null) {
      tgx101FollowTopId = messageId;
      Tgx101Transcription.toggle(tdlib, message, isSecretChat());
    }
  }
}
