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
 */
package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.attach.MediaToReplacePickerManager;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.data.ContentPreview;
import org.thunderdog.challegram.helper.LinkPreview;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.receiver.RefreshRateLimiter;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.telegram.ChatListener;
import org.thunderdog.challegram.telegram.MessageListener;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibMessageViewer;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.PorterDuffColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.PorterDuffPaint;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.SettingHolder;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.util.text.TextColorSet;
import org.thunderdog.challegram.widget.AttachDelegate;
import org.thunderdog.challegram.widget.BaseView;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.List;

import me.vkryl.core.ColorUtils;
import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.ListAnimator;
import me.vkryl.android.animator.ReplaceAnimator;
import me.vkryl.android.util.ClickHelper;
import me.vkryl.android.util.SingleViewProvider;
import me.vkryl.android.util.ViewProvider;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;
import me.vkryl.core.lambda.RunnableData;
import tgx.td.MessageId;
import tgx.td.Td;

public class MessagePreviewView extends BaseView implements AttachDelegate, Destroyable, ChatListener, MessageListener, TdlibCache.UserDataChangeListener, TGLegacyManager.EmojiLoadListener, TdlibUi.MessageProvider, RunnableData<LinkPreview> {
  private static class TextEntry extends ListAnimator.MeasurableEntry<Text> implements Destroyable {
    public final Drawable drawable;
    public ComplexReceiver receiver;
    public TdlibAccentColor accentColor;
    public int cutWidth; // TGx101: the text goes on past this width and melts there, 0 — it fits

    public TextEntry (Text text, Drawable drawable, ComplexReceiver receiver, TdlibAccentColor accentColor) {
      super(text);
      this.drawable = drawable;
      this.receiver = receiver;
      this.accentColor = accentColor;
    }

    public @PorterDuffColorId int getNameColorId (@PorterDuffColorId int fallbackColorId) {
      if (accentColor != null) {
        long complexColor = accentColor.getNameComplexColor();
        if (Theme.isColorId(complexColor)) {
          return Theme.extractColorValue(complexColor);
        }
      }
      return fallbackColorId;
    }

    @Override
    public void performDestroy () {
      super.performDestroy();
      if (receiver != null) {
        receiver.performDestroy();
      }
    }
  }

  private static class MediaEntry extends ListAnimator.MeasurableEntry<MediaPreview> implements Destroyable {
    final ComplexReceiver receiver;

    public MediaEntry (MediaPreview preview, ComplexReceiver receiver) {
      super(preview);
      this.receiver = receiver;
    }

    @Override
    public void performDestroy () {
      super.performDestroy();
      receiver.performDestroy();
    }
  }

  private final RefreshRateLimiter emojiUpdateLimiter = new RefreshRateLimiter(this, Config.MAX_ANIMATED_EMOJI_REFRESH_RATE);

  public MessagePreviewView (Context context, Tdlib tdlib) {
    super(context, tdlib);
    setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, SettingHolder.measureHeightForType(ListItem.TYPE_MESSAGE_PREVIEW)));
    RippleSupport.setTransparentSelector(this);
    TGLegacyManager.instance().addEmojiListener(this);
  }

  private final ViewProvider viewProvider = new SingleViewProvider(this);

  private static class DisplayData implements Destroyable {
    public final Tdlib tdlib;
    public final TdApi.Message message;
    public final @Nullable TdApi.InputTextQuote quote;
    public final @Options int options;
    public @Nullable TdApi.SearchMessagesFilter filter;
    public @Nullable String forcedTitle;
    public boolean messageDeleted;
    public @Nullable LinkPreview linkPreview;
    public @Nullable View.OnClickListener onMediaClickListener;
    public @Nullable MediaToReplacePickerManager.LocalPickedFile forcedLocalPickedFile;

    public DisplayData (Tdlib tdlib, TdApi.Message message, @Nullable TdApi.InputTextQuote quote, int options) {
      this.tdlib = tdlib;
      this.message = message;
      this.quote = quote;
      this.options = options;
    }

    public boolean setForcedTitle (String forcedTitle) {
      if (!StringUtils.equalsOrBothEmpty(this.forcedTitle, forcedTitle)) {
        this.forcedTitle = forcedTitle;
        return true;
      }
      return false;
    }

    public void setForcedLocalPickedFile (@Nullable MediaToReplacePickerManager.LocalPickedFile localPickedFile) {
      this.forcedLocalPickedFile = localPickedFile;
    }

    public void setOnMediaClickListener (View.OnClickListener onClickListener) {
      this.onMediaClickListener = onClickListener;
    }

    public void setPreviewFilter (@Nullable TdApi.SearchMessagesFilter filter) {
      this.filter = filter;
    }

    public void setLinkPreview (@Nullable LinkPreview linkPreview) {
      this.linkPreview = linkPreview;
    }

    public boolean isLinkPreviewShowSmallMedia () {
       return linkPreview != null && linkPreview.hasMedia() && !linkPreview.getOutputShowLargeMedia();
    }

    public boolean equalsTo (TdApi.Message message, @Nullable TdApi.InputTextQuote quote, @Options int options, @Nullable LinkPreview linkPreview, @Nullable MediaToReplacePickerManager.LocalPickedFile forceDisplayMedia) {
      return this.message == message && Td.equalsTo(this.quote, quote) && this.options == options && this.linkPreview == linkPreview && this.forcedLocalPickedFile == forceDisplayMedia;
    }

    public TdlibAccentColor accentColor () {
      if (StringUtils.isEmpty(forcedTitle)) {
        // TODO handle fake messages
        return tdlib.messageAccentColor(message);
      }
      return null;
    }

    public boolean needBoldTitle () {
      if (linkPreview != null && linkPreview.isNotFound()) {
        return false;
      }
      return !StringUtils.isEmpty(forcedTitle) || Td.getMessageAuthorId(message, true) != 0;
    }

    public boolean relatedToChat (long chatId) {
      return this.message.senderId.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR &&
        ((TdApi.MessageSenderChat) this.message.senderId).chatId == chatId;
    }

    public boolean relatedToUser (long userId) {
      return this.message.senderId.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR &&
        ((TdApi.MessageSenderUser) this.message.senderId).userId == userId;
    }

    public boolean updateMessageContent (long chatId, long messageId, TdApi.MessageContent newContent) {
      if (this.message.chatId == chatId && this.message.id == messageId) {
        this.message.content = newContent;
        return true;
      }
      return false;
    }

    @Override
    public void performDestroy () {
      setLinkPreview(null);
    }
  }

  private @Nullable DisplayData data;
  private boolean useAvatarFallback;

  @Retention(RetentionPolicy.SOURCE)
  @IntDef(value = {
    Options.NONE,
    Options.IGNORE_ALBUM_REFRESHERS,
    Options.DISABLE_MESSAGE_PREVIEW,
    Options.NO_UPDATES,
    Options.HANDLE_MEDIA_CLICKS,
    Options.NO_TEXT_CLICKS
  }, flag = true)
  public @interface Options {
    int
      NONE = 0,
      IGNORE_ALBUM_REFRESHERS = 1,
      DISABLE_MESSAGE_PREVIEW = 1 << 1,
      NO_UPDATES = 1 << 2,
      HANDLE_MEDIA_CLICKS = 1 << 3,
      // Links and entities in the text aren't clickable; the whole view handles the tap.
      NO_TEXT_CLICKS = 1 << 4;
  }

  private ContentPreview contentPreview;

  public void setMessage (@Nullable TdApi.Message message, @Nullable TdApi.SearchMessagesFilter filter, @Nullable String forcedTitle, @Options int options) {
    setMessage(message, null, filter, forcedTitle, options);
  }

  public void setMessage (@Nullable TdApi.Message message, @Nullable TdApi.InputTextQuote quote, @Nullable TdApi.SearchMessagesFilter filter, @Nullable String forcedTitle, @Options int options) {
    setMessage(message, quote, filter, forcedTitle, options, null);
  }

  public void setMessage (@Nullable TdApi.Message message, @Nullable TdApi.InputTextQuote quote, @Nullable TdApi.SearchMessagesFilter filter, @Nullable String forcedTitle, @Options int options, @Nullable MediaToReplacePickerManager.LocalPickedFile localPickedFile) {
    if (message != null) {
      DisplayData displayData = new DisplayData(tdlib, message, quote, options);
      displayData.setPreviewFilter(filter);
      displayData.setForcedTitle(forcedTitle);
      displayData.setForcedLocalPickedFile(localPickedFile);
      setDisplayData(displayData);
    } else {
      setDisplayData(null);
    }
  }

  public interface LinkPreviewMediaClickListener {
    void onClick (MessagePreviewView view, @NonNull LinkPreview linkPreview);
  }

  public void setLinkPreview (@Nullable LinkPreview linkPreview, @Nullable LinkPreviewMediaClickListener onMediaClick) {
    if (linkPreview != null) {
      DisplayData displayData = new DisplayData(tdlib, linkPreview.getFakeMessage(), null, Options.DISABLE_MESSAGE_PREVIEW | Options.NO_UPDATES | (onMediaClick != null ? Options.HANDLE_MEDIA_CLICKS : 0));
      displayData.setForcedTitle(linkPreview.getForcedTitle());
      if (onMediaClick != null) {
        displayData.setOnMediaClickListener(v -> {
          onMediaClick.onClick(this, linkPreview);
        });
      }
      displayData.setLinkPreview(linkPreview);
      setDisplayData(displayData);
    } else {
      setDisplayData(null);
    }
  }

  @Override
  public void runWithData (LinkPreview arg) {
    if (this.data != null && this.data.linkPreview == arg) {
      data.setForcedTitle(arg.getForcedTitle());
      updateTitleText();
      buildPreview();
    }
  }

  private void setDisplayData (DisplayData data) {
    if (this.data == null && data == null) {
      return;
    }
    if (this.data != null && data != null && this.data.equalsTo(data.message, data.quote, data.options, data.linkPreview, data.forcedLocalPickedFile)) {
      if (this.data.setForcedTitle(data.forcedTitle)) {
        updateTitleText();
      }
      return;
    }
    if (this.data != null) {
      if (!BitwiseUtils.hasFlag(this.data.options, Options.NO_UPDATES)) {
        unsubscribeFromUpdates(this.data.message);
      }
      if (this.data.linkPreview != null) {
        this.data.linkPreview.removeReference(this);
      }
      this.data.performDestroy();
    }
    this.data = data;
    if (data != null) {
      if (!BitwiseUtils.hasFlag(this.data.options, Options.NO_UPDATES)) {
        subscribeToUpdates(data.message);
      }
      if (data.linkPreview != null && data.linkPreview.isLoading()) {
        data.linkPreview.addReference(this);
      }
      buildPreview();
      if (!BitwiseUtils.hasFlag(data.options, Options.DISABLE_MESSAGE_PREVIEW)) {
        setPreviewChatId(null, data.message.chatId, null, new MessageId(data.message), data.filter);
      } else {
        clearPreviewChat();
      }
    } else {
      this.contentPreview = null;
      this.mediaPreview.replace(null, false);
      this.mediaPreview.measure(false);
      clearPreviewChat();
    }
    invalidate();
  }

  public void setUseAvatarFallback (boolean useAvatarFallback) {
    this.useAvatarFallback = useAvatarFallback;
  }

  // TGx101 (approved mockup «Шапка как одно целое», 1): a row of the header's veil — written in the header's colours
  private boolean tgx101OnHeader;

  // TGx101 «Не подглядывай!» (user 2026-11-12 «я бы ещё блюрил все имена в закрепах»): the sender's name in a pinned message

  private boolean tgx101PeekNames;
  private org.thunderdog.challegram.data.Tgx101Peek.Painter tgx101PeekName;

  public void tgx101SetPeekNames (boolean peek) {
    if (tgx101PeekNames != peek) {
      tgx101PeekNames = peek;
      if (peek) org.thunderdog.challegram.data.Tgx101Peek.register(this);
      invalidate();
    }
  }

  private @Nullable String tgx101TitleChip;
  private android.text.TextPaint tgx101ChipPaint;

  /** TGx101 (user 2026-12-16, forward bar variant 4): a small accent pill after the title that reads as a switch */
  public void tgx101SetTitleChip (@Nullable String chip) {
    if (!StringUtils.equalsOrBothEmpty(this.tgx101TitleChip, chip)) {
      this.tgx101TitleChip = chip;
      invalidate();
    }
  }

  private void tgx101DrawTitleChip (Canvas c, float x, float titleY, int lineHeight, float alpha) {
    if (StringUtils.isEmpty(tgx101TitleChip) || alpha <= 0f) return;
    if (tgx101ChipPaint == null) {
      tgx101ChipPaint = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
      tgx101ChipPaint.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    }
    tgx101ChipPaint.setTextSize(Screen.dp(12f));
    int accent = Theme.getColor(ColorId.textLink);
    float tw = tgx101ChipPaint.measureText(tgx101TitleChip);
    float h = Screen.dp(18f), w = tw + Screen.dp(14f);
    float right = getMeasuredWidth() - getPaddingRight() - Screen.dp(4f);
    if (x + w > right) return; // no room: the title says enough
    float cy = titleY + lineHeight / 2f;
    android.graphics.RectF r = Paints.getRectF();
    r.set(x, cy - h / 2f, x + w, cy + h / 2f);
    c.drawRoundRect(r, h / 2f, h / 2f, Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(.16f * alpha, accent)));
    tgx101ChipPaint.setColor(me.vkryl.core.ColorUtils.alphaColor(alpha, accent));
    c.drawText(tgx101TitleChip, x + Screen.dp(7f), cy + Screen.dp(4f), tgx101ChipPaint);
  }

  private void tgx101DrawTitle (Canvas c, Text text, int x, int y, float alpha) {
    int peek = tgx101PeekNames && data != null ? org.thunderdog.challegram.data.Tgx101Peek.strengthInside(data.message.chatId, org.thunderdog.challegram.data.Tgx101Peek.PART_TITLE) : 0;
    if (peek <= 0) {
      text.draw(c, x, y, null, alpha);
      return;
    }
    if (tgx101PeekName == null) tgx101PeekName = new org.thunderdog.challegram.data.Tgx101Peek.Painter();
    int spread = Screen.dp(6f), h = text.getLineHeight(false);
    tgx101PeekName.draw(c, x - spread, y - spread, x + text.getWidth() + spread, y + h + spread, peek, cc -> text.draw(cc, x, y, null, alpha), cc -> {
      float inset = h * .18f;
      android.graphics.RectF r = Paints.getRectF();
      r.set(x, y + inset, x + text.getWidth(), y + h - inset);
      cc.drawRoundRect(r, r.height() / 2f, r.height() / 2f, Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(.35f * alpha, Theme.textDecentColor())));
    });
  }

  public void tgx101SetOnHeader (boolean onHeader) {
    this.tgx101OnHeader = onHeader;
    tgx101SetOneLine(onHeader);
  }

  // one line, no title (user 2026-10-19 «в офф клиента тоже нет имени в закрепе»)
  private boolean tgx101OneLine;

  public void tgx101SetOneLine (boolean oneLine) {
    this.tgx101OneLine = oneLine;
    if (oneLine) this.tgx101TwoLine = false;
    Views.setLayoutHeight(this, rowHeight());
  }

  // (approved mockup «Закреп с именем», А — user 2026-10-22 «в области закреплённых нужно место под имя, кто отправлял»):
  // the capsule's row in two tight lines — the sender's name in their colour over the text
  public static final float TGX101_TWO_LINE_HEIGHT = 48f;
  private boolean tgx101TwoLine;

  public void tgx101SetTwoLine (boolean twoLine) {
    this.tgx101TwoLine = twoLine;
    if (twoLine) this.tgx101OneLine = false;
    Views.setLayoutHeight(this, rowHeight());
  }

  public static final float TGX101_ONE_LINE_HEIGHT = 36f;
  private static final float TGX101_ONE_LINE_IMAGE = 28f;

  private int rowHeight () {
    return tgx101OneLine ? Screen.dp(TGX101_ONE_LINE_HEIGHT) : tgx101TwoLine ? Screen.dp(TGX101_TWO_LINE_HEIGHT) : SettingHolder.measureHeightForType(ListItem.TYPE_MESSAGE_PREVIEW);
  }

  private int imageHeight () {
    return Screen.dp(tgx101OneLine ? TGX101_ONE_LINE_IMAGE : tgx101TwoLine ? 36f : IMAGE_HEIGHT);
  }

  private final ReplaceAnimator<TextEntry> titleText = new ReplaceAnimator<>(ignored -> invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
  private final ReplaceAnimator<TextEntry> contentText = new ReplaceAnimator<>(ignored -> invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
  private final ReplaceAnimator<MediaEntry> mediaPreview = new ReplaceAnimator<>(ignored -> {
    if (data != null) {
      buildText(true);
    }
    invalidate();
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
  private final BoolAnimator showSmallMedia = new BoolAnimator(this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  private static final float LINE_PADDING = 6f;
  private static final float PADDING_SIZE = 8f;
  private static final float TEXT_SIZE = 14f;
  private static final float IMAGE_HEIGHT = 40f;

  private float customLinePadding = -1;

  private float getLinePadding () {
    return customLinePadding != -1 ? customLinePadding : LINE_PADDING;
  }

  public void setLinePadding (float customLinePadding) {
    this.customLinePadding = customLinePadding;
    buildText(true);
    buildMediaPreview(false);
    invalidate();
  }

  private void buildPreview () {
    if (data == null) {
      throw new IllegalStateException();
    }

    final ContentPreview forcedContentPreview = data.forcedLocalPickedFile != null ?
      data.forcedLocalPickedFile.buildContentPreview() : null;

    if (forcedContentPreview != null) {
      this.contentPreview = forcedContentPreview;
    } else if (!Td.isEmpty(data.quote)) {
      this.contentPreview = new ContentPreview(data.quote.text, false);
    } else {
      this.contentPreview = ContentPreview.getChatListPreview(tdlib, data.message.chatId, data.messageDeleted ? null : data.message, true);
    }
    if (contentPreview.hasRefresher() && !(BitwiseUtils.hasFlag(data.options, Options.IGNORE_ALBUM_REFRESHERS) && contentPreview.isMediaGroup())) {
      contentPreview.refreshContent((chatId, messageId, newPreview, oldPreview) -> {
        tdlib.runOnUiThread(() -> {
          if (this.contentPreview == oldPreview) {
            this.contentPreview = newPreview;
            updateContentText();
            buildMediaPreview(true);
          }
        });
      });
    }
    buildText(false);
    buildMediaPreview(false);
    invalidate();
  }

  private int lastTextWidth;

  private int getTextHorizontalOffset () {
    return getMediaWidth() + Screen.dp(getLinePadding());
  }

  private int getMediaWidth () {
    return (int) (mediaPreview.getMetadata().getTotalWidth() + mediaPreview.getMetadata().getTotalVisibility() * Screen.dp(PADDING_SIZE));
  }

  private int contentInset;

  public void setContentInset (int contentInset) {
    if (this.contentInset != contentInset) {
      this.contentInset = contentInset;
      buildText(true);
    }
  }

  private int calculateTextWidth () {
    return Math.max(0, getMeasuredWidth() - Screen.dp(PADDING_SIZE) * 2 - getTextHorizontalOffset() - Screen.dp(getLinePadding()) - contentInset);
  }

  private ComplexReceiver newComplexReceiver (boolean forTextMedia) {
    ComplexReceiver receiver = new ComplexReceiver(forTextMedia ? null : this);
    if (forTextMedia) {
      receiver.setUpdateListener(emojiUpdateLimiter);
    }
    if (isAttached) {
      receiver.attach();
    } else {
      receiver.detach();
    }
    return receiver;
  }

  private void buildText (boolean isLayout) {
    int textWidth = calculateTextWidth();
    if (this.lastTextWidth != textWidth || !isLayout) {
      this.lastTextWidth = textWidth;
      if (textWidth > 0) {
        if (isLayout && !titleText.isEmpty()) {
          for (ListAnimator.Entry<TextEntry> entry : titleText) {
            entry.item.content.changeMaxWidth(textWidth);
          }
        } else {
          buildTitleText(textWidth, false);
        }
        if (isLayout && !contentText.isEmpty()) {
          for (ListAnimator.Entry<TextEntry> entry : contentText) {
            if (entry.item.content == null) continue;
            tgx101FitContent(entry.item, textWidth);
            if (entry.item.receiver != null || entry.item.content.hasMedia()) {
              if (entry.item.receiver == null) {
                entry.item.receiver = newComplexReceiver(true);
              }
              entry.item.content.requestMedia(entry.item.receiver);
            }
          }
        } else {
          buildContentText(textWidth, false);
        }
      } else {
        this.titleText.replace(null, false);
        this.contentText.replace(null, false);
      }
      invalidate();
    }
  }

  private void buildMediaPreview (boolean animated) {
    MediaPreview preview;
    boolean showSmallMedia = false;

    if (data != null && data.forcedLocalPickedFile != null) {
      preview = data.forcedLocalPickedFile.buildMediaPreview(tdlib, imageHeight(), Screen.dp(3f));
    } else if (data != null) {
      preview = MediaPreview.valueOf(tdlib, data.message, contentPreview, imageHeight(), Screen.dp(3f));
      if (preview == null && useAvatarFallback) {
        TdApi.Chat chat = tdlib.chat(data.message.chatId);
        if (chat != null && chat.photo != null) {
          preview = MediaPreview.valueOf(tdlib, chat.photo, imageHeight(), Screen.dp(3f));
        }
      }
      showSmallMedia = data.isLinkPreviewShowSmallMedia();
    } else {
      preview = null;
    }

    if (preview == null) {
      this.mediaPreview.replace(null, animated);
    } else {
      ComplexReceiver receiver = newComplexReceiver(false);
      preview.requestFiles(receiver, false);
      this.mediaPreview.replace(new MediaEntry(preview, receiver), animated);
      this.showSmallMedia.setValue(showSmallMedia, animated);
    }
  }

  public void updateShowSmallMedia (boolean animated) {
    boolean showSmallMedia = data != null && data.isLinkPreviewShowSmallMedia();
    this.showSmallMedia.setValue(showSmallMedia, animated);
  }

  private void updateTitleText () {
    if (lastTextWidth > 0) {
      buildTitleText(lastTextWidth, true);
      invalidate();
    }
  }

  @Nullable
  private String getTitle () {
    if (this.data != null) {
      if (!StringUtils.isEmpty(this.data.forcedTitle)) {
        return this.data.forcedTitle;
      }
      return tdlib.senderName(this.data.message, true, false);
    }
    return null;
  }

  private static final float CORNER_PADDING = 3f;

  private void buildTitleText (int availWidth, boolean animated) {
    if (data == null) {
      throw new IllegalStateException();
    }
    String title = getTitle();
    TdlibAccentColor accentColor = data.accentColor();

    Drawable drawable;
    if (!Td.isEmpty(data.quote)) {
      @ColorId int colorId = ColorId.messageAuthor;
      if (accentColor != null) {
        long complexColor = accentColor.getNameComplexColor();
        if (Theme.isColorId(complexColor)) {
          colorId = Theme.extractColorValue(complexColor);
        }
      }
      drawable = getSparseDrawable(R.drawable.baseline_format_quote_close_16, colorId);
      availWidth -= drawable.getMinimumWidth() + Screen.dp(CORNER_PADDING);
    } else {
      drawable = null;
    }

    Text newText;
    if (!StringUtils.isEmpty(title)) {
      newText = new Text.Builder(tdlib,
        title,
        null,
        availWidth,
        Paints.robotoStyleProvider(TEXT_SIZE),
        tgx101OnHeader ? (TextColorSet) Theme::headerTextColor :
        accentColor != null ?
          accentColor::getNameColor :
          TextColorSets.Regular.MESSAGE_AUTHOR,
        null
      ).viewProvider(viewProvider)
       .singleLine()
       .allClickable()
       .allBold(data.needBoldTitle())
       .build();
    } else {
      newText = null;
    }
    this.titleText.replace(newText != null || drawable != null ? new TextEntry(newText, drawable, null, accentColor) : null, animated);
  }

  private void updateContentText () {
    if (lastTextWidth > 0) {
      buildContentText(lastTextWidth, true);
    }
  }

  private TdApi.FormattedText getContentText () {
    return contentPreview != null ? contentPreview.buildFormattedText(true) : null;
  }

  private void buildContentText (int availWidth, boolean animated) {
    TdApi.FormattedText text = getContentText();
    int iconRes = contentPreview != null && contentPreview.emoji != null ? contentPreview.emoji.iconRepresentation : 0;
    Text newText;
    ComplexReceiver receiver;
    int cutWidth = 0;
    if (!Td.isEmpty(text)) {
      newText = new Text.Builder(tdlib,
        text, null, availWidth, Paints.robotoStyleProvider(TEXT_SIZE), tgx101OnHeader ? (TextColorSet) () -> ColorUtils.alphaColor(.85f, Theme.headerTextColor()) : TextColorSets.Regular.NORMAL, (text1, specificMedia) -> {
          for (ListAnimator.Entry<TextEntry> entry : contentText) {
            if (entry.item.content == text1) {
              if (!text1.invalidateMediaContent(entry.item.receiver, specificMedia)) {
                text1.requestMedia(entry.item.receiver);
              }
            }
          }
        }
      ).viewProvider(viewProvider)
       .lineMarginProvider(iconRes != 0 ? (lineIndex, y, defaultMaxWidth, lineHeight) -> lineIndex == 0 ? Screen.dp(2f) + Screen.dp(18f) : 0 : null)
       .singleLine()
       .ignoreNewLines()
       .ignoreContinuousNewLines()
       .addFlags(Text.FLAG_CUSTOM_LONG_PRESS)
       .build();
      cutWidth = tgx101CutWidth(newText, availWidth);
      if (newText.hasMedia()) {
        receiver = newComplexReceiver(true);
        newText.requestMedia(receiver);
      } else {
        receiver = null;
      }
    } else {
      newText = null;
      receiver = null;
    }
    final TextEntry newEntry = newText != null || iconRes != 0 ? new TextEntry(newText, getSparseDrawable(iconRes, ColorId.icon), receiver, null) : null;
    if (newEntry != null) newEntry.cutWidth = cutWidth;
    this.contentText.replace(newEntry, animated);
  }

  // TGx101 (user 2027-01-02, mockup «Закреп», variant 2): a line that doesn't fit melts at its end instead of «…»

  private static final float TGX101_MELT = 44f;
  private @Nullable Paint tgx101MeltPaint;
  private @Nullable Matrix tgx101MeltMatrix;

  /** the text is laid out further than it's seen; right-to-left ones keep their «…» */
  private static int tgx101CutWidth (Text text, int width) {
    if (!text.isEllipsized() || text.getLastLineIsRtl()) return 0;
    text.changeMaxWidth(width * 2);
    if (text.getWidth() > width) return width;
    text.changeMaxWidth(width);
    return 0;
  }

  private static void tgx101FitContent (TextEntry entry, int width) {
    entry.content.changeMaxWidth(width);
    entry.cutWidth = tgx101CutWidth(entry.content, width);
  }

  private void tgx101DrawContent (Canvas c, TextEntry entry, int x, int y, float alpha) {
    final Text text = entry.content;
    final int end = entry.cutWidth > 0 ? x + entry.cutWidth : Integer.MAX_VALUE;
    text.tgx101SetPlates(tgx101OnHeader ? ColorUtils.alphaColor(.17f, Theme.headerTextColor()) : 0, end);
    if (entry.cutWidth <= 0) {
      text.draw(c, x, y, null, alpha, entry.receiver);
      return;
    }
    if (tgx101MeltPaint == null) {
      tgx101MeltPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
      tgx101MeltPaint.setShader(new LinearGradient(0f, 0f, 1f, 0f, 0x00000000, 0xff000000, Shader.TileMode.CLAMP));
      tgx101MeltPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
      tgx101MeltMatrix = new Matrix();
    }
    final float melt = Math.min(Screen.dp(TGX101_MELT), entry.cutWidth / 2f);
    final int spread = Screen.dp(4f), top = y - spread, bottom = y + text.getLineHeight(false) + spread;
    tgx101MeltMatrix.setScale(melt, 1f);
    tgx101MeltMatrix.postTranslate(end - melt, 0f);
    tgx101MeltPaint.getShader().setLocalMatrix(tgx101MeltMatrix);
    final int saved = org.thunderdog.challegram.tool.Tgx101Compat.saveLayer(c, x - spread, top, end, bottom);
    text.draw(c, x, y, null, alpha, entry.receiver);
    c.drawRect(end - melt, top, end, bottom, tgx101MeltPaint);
    c.restoreToCount(saved);
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    buildText(true);
  }

  // Drawing

  public boolean getMediaPosition (RectF rectF) {
    float reverseMediaFactor = showSmallMedia.getFloatValue();
    int textX = Screen.dp(getLinePadding()) + Screen.dp(PADDING_SIZE) + getTextHorizontalOffset() - (int) (getMediaWidth() * reverseMediaFactor);
    ListAnimator.Entry<MediaEntry> entry = mediaPreview.singleton();
    if (entry == null) {
      return false;
    }
    float scale = 1f, cx, cy;
    if (reverseMediaFactor <= .5f) {
      cx = textX - entry.item.content.getWidth() / 2f - Screen.dp(PADDING_SIZE);
      cy = (rowHeight() - imageHeight()) / 2f + entry.item.content.getHeight() / 2f;
    } else {
      scale = MINIMIZED_MEDIA_SCALE;
      float x = getMeasuredWidth() - contentInset - getPaddingRight() - entry.item.content.getWidth() + (int) ((1f - reverseMediaFactor) * getMediaWidth());
      float y = (rowHeight() - imageHeight()) / 2f;
      cx = x + entry.item.content.getWidth() / 2f;
      cy = y + entry.item.content.getHeight() / 2f;
    }

    rectF.left = cx - entry.item.content.getWidth() * scale / 2f;
    rectF.right = cx + entry.item.content.getWidth() * scale / 2f;
    rectF.top = cy - entry.item.content.getHeight() * scale / 2f;
    rectF.bottom = cy + entry.item.content.getHeight() * scale / 2f;
    return true;
  }

  private boolean isInsideMedia (float touchX, float touchY) {
    RectF rectF = Paints.getRectF();
    if (getMediaPosition(rectF)) {
      return (touchX >= rectF.left && touchX <= rectF.right && touchY >= rectF.top && touchY <= rectF.bottom);
    } else {
      return false;
    }
  }

  @Override
  protected void onDraw (Canvas c) {
    if (this.data == null)
      return;
    float reverseMediaFactor = showSmallMedia.getFloatValue();
    int textX = Screen.dp(getLinePadding()) + Screen.dp(PADDING_SIZE) + getTextHorizontalOffset() - (int) (getMediaWidth() * reverseMediaFactor);
    for (ListAnimator.Entry<MediaEntry> entry : mediaPreview) {
      if (reverseMediaFactor <= .5f) {
        float alpha = 1f - reverseMediaFactor / .5f;
        entry.item.content.draw(this, c, entry.item.receiver, textX - entry.item.content.getWidth() - Screen.dp(PADDING_SIZE), (rowHeight() - imageHeight()) / 2f, entry.getVisibility() * alpha);
      } else {
        float alpha = (reverseMediaFactor - .5f) / .5f;
        int restoreToCount = Views.save(c);
        float x = getMeasuredWidth() - contentInset - getPaddingRight() - entry.item.content.getWidth() + (int) ((1f - reverseMediaFactor) * getMediaWidth());
        float y = (rowHeight() - imageHeight()) / 2f;
        float cx = x + entry.item.content.getWidth() / 2f;
        float cy = y + entry.item.content.getHeight() / 2f;
        c.scale(MINIMIZED_MEDIA_SCALE, MINIMIZED_MEDIA_SCALE, cx, cy);
        entry.item.content.draw(this, c, entry.item.receiver, x, y, entry.getVisibility() * alpha);
        Views.restore(c, restoreToCount);
      }
    }
    int contextTextY = Screen.dp(7f) + Screen.dp(TEXT_SIZE) + Screen.dp(5f);
    if (tgx101OneLine) { // one line in the middle, no title
      ListAnimator.Entry<TextEntry> first = contentText.isEmpty() ? null : contentText.iterator().next();
      int lineHeight = first != null && first.item.content != null ? first.item.content.getLineHeight(false) : Screen.dp(TEXT_SIZE);
      contextTextY = (rowHeight() - lineHeight) / 2;
    }
    if (tgx101TwoLine) { // the name at the top, the text right under it, both inside 48 dp
      ListAnimator.Entry<TextEntry> title = titleText.isEmpty() ? null : titleText.iterator().next();
      int titleLine = title != null && title.item.content != null ? title.item.content.getLineHeight(false) : Screen.dp(TEXT_SIZE);
      ListAnimator.Entry<TextEntry> first = contentText.isEmpty() ? null : contentText.iterator().next();
      int textLine = first != null && first.item.content != null ? first.item.content.getLineHeight(false) : Screen.dp(TEXT_SIZE);
      int top = (rowHeight() - titleLine - textLine - Screen.dp(2f)) / 2;
      contextTextY = top + titleLine + Screen.dp(2f);
    }
    if (!tgx101OneLine) for (ListAnimator.Entry<TextEntry> entry : titleText) {
      int titleY = tgx101TwoLine ? contextTextY - Screen.dp(2f) - (entry.item.content != null ? entry.item.content.getLineHeight(false) : Screen.dp(TEXT_SIZE)) : Screen.dp(7f);
      if (entry.item.content != null) {
        tgx101DrawTitle(c, entry.item.content, textX, titleY, entry.getVisibility());
        tgx101DrawTitleChip(c, textX + entry.item.content.getWidth() + Screen.dp(8f), titleY, entry.item.content.getLineHeight(false), entry.getVisibility());
      }
      if (entry.item.drawable != null) {
        float textCenterY = titleY + (entry.item.content != null ? entry.item.content.getLineHeight(false) : Screen.dp(TEXT_SIZE)) / 2f;
        float iconX = textX + Math.max(
          (entry.item.content != null ? entry.item.content.getWidth() + Screen.dp(CORNER_PADDING) : 0),
          Math.min(lastTextWidth, contentText.getMetadata().getTotalWidth()) - entry.item.drawable.getMinimumWidth()
        );
        Drawables.draw(c, entry.item.drawable, iconX, textCenterY - entry.item.drawable.getMinimumHeight() / 2f, PorterDuffPaint.get(entry.item.getNameColorId(ColorId.messageAuthor), entry.getVisibility()));
      }
    }
    for (ListAnimator.Entry<TextEntry> entry : contentText) {
      if (entry.item.drawable != null) {
        Drawables.draw(c, entry.item.drawable, textX, contextTextY + (entry.item.content != null ? entry.item.content.getLineHeight(false) : Screen.dp(TEXT_SIZE)) / 2f - entry.item.drawable.getMinimumHeight() / 2f, PorterDuffPaint.get(tgx101OnHeader ? ColorId.headerText : ColorId.icon, entry.getVisibility() * (tgx101OnHeader ? .85f : 1f))); // on the header: its text colour (2026-11-27: grey on blue)
      }
      if (entry.item.content != null) {
        tgx101DrawContent(c, entry.item, textX, contextTextY, entry.getVisibility());
      }
    }
  }

  private static final float MINIMIZED_MEDIA_SCALE = .8f;

  // Touch events

  private final ClickHelper clickHelper = new ClickHelper(new ClickHelper.Delegate() {
    @Override
    public boolean needClickAt (View view, float x, float y) {
      if (data != null && BitwiseUtils.hasFlag(data.options, Options.HANDLE_MEDIA_CLICKS)) {
        return isInsideMedia(x, y);
      }
      return false;
    }

    @Override
    public void onClickAt (View view, float x, float y) {
      if (data != null && BitwiseUtils.hasFlag(data.options, Options.HANDLE_MEDIA_CLICKS) && isInsideMedia(x, y)) {
        if (data.onMediaClickListener != null) {
          data.onMediaClickListener.onClick(MessagePreviewView.this);
        }
      }
    }
  });

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    boolean noTextClicks = data != null && BitwiseUtils.hasFlag(data.options, Options.NO_TEXT_CLICKS);
    for (ListAnimator.Entry<TextEntry> entry : noTextClicks ? java.util.Collections.<ListAnimator.Entry<TextEntry>>emptyList() : contentText) {
      if (entry.item.content != null && entry.item.content.onTouchEvent(this, e)) {
        return true;
      }
    }
    return clickHelper.onTouchEvent(this, e) || super.onTouchEvent(e);
  }

  // Listeners

  public void subscribeToUpdates (TdApi.Message message) {
    switch (message.senderId.getConstructor()) {
      case TdApi.MessageSenderChat.CONSTRUCTOR: {
        tdlib.listeners().subscribeToChatUpdates(((TdApi.MessageSenderChat) message.senderId).chatId, this);
        break;
      }
      case TdApi.MessageSenderUser.CONSTRUCTOR: {
        tdlib.cache().addUserDataListener(((TdApi.MessageSenderUser) message.senderId).userId, this);
        break;
      }
    }
    tdlib.listeners().subscribeToMessageUpdates(message.chatId, this);
  }

  public void unsubscribeFromUpdates (TdApi.Message message) {
    switch (message.senderId.getConstructor()) {
      case TdApi.MessageSenderChat.CONSTRUCTOR: {
        tdlib.listeners().unsubscribeFromChatUpdates(((TdApi.MessageSenderChat) message.senderId).chatId, this);
        break;
      }
      case TdApi.MessageSenderUser.CONSTRUCTOR: {
        tdlib.cache().removeUserDataListener(((TdApi.MessageSenderUser) message.senderId).userId, this);
        break;
      }
    }
    tdlib.listeners().unsubscribeFromMessageUpdates(message.chatId, this);
  }

  private void runOnUiThreadOptional (RunnableData<DisplayData> runnable) {
    tdlib.runOnUiThread(() -> {
      if (this.data != null) {
        runnable.runWithData(this.data);
      }
    });
  }

  @Override
  public void onChatTitleChanged (long chatId, String title) {
    runOnUiThreadOptional(data -> {
      if (data.relatedToChat(chatId)) {
        updateTitleText();
      }
    });
  }

  @Override
  public void onUserUpdated (TdApi.User user) {
    runOnUiThreadOptional(data -> {
      if (data.relatedToUser(user.id)) {
        updateTitleText();
      }
    });
  }

  @Override
  public void onMessageContentChanged (long chatId, long messageId, TdApi.MessageContent newContent) {
    runOnUiThreadOptional(data -> {
      if (data.updateMessageContent(chatId, messageId, newContent)) {
        buildPreview();
      }
    });
  }

  @Override
  public void onMessagesDeleted (long chatId, long[] messageIds) {
    runOnUiThreadOptional(data -> {
      if (data.message.chatId == chatId) {
        boolean needUpdate = false;
        if (ArrayUtils.contains(messageIds, data.message.id)) {
          data.messageDeleted = true;
          needUpdate = true;
        }
        if (this.contentPreview != null) {
          Tdlib.Album album = this.contentPreview.getAlbum();
          if (album != null) {
            for (TdApi.Message albumMessage : album.messages) {
              if (ArrayUtils.contains(messageIds, albumMessage.id)) {
                needUpdate = true; // one of album's message was deleted, force reload album.
                break;
              }
            }
          }
        }
        if (needUpdate) {
          buildPreview();
        }
      }
    });
  }

  // Interface

  private boolean isAttached;

  @Override
  public void attach () {
    this.isAttached = true;
    for (ListAnimator.Entry<MediaEntry> entry : mediaPreview) {
      entry.item.receiver.attach();
    }
    for (ListAnimator.Entry<TextEntry> entry : contentText) {
      if (entry.item.receiver != null) {
        entry.item.receiver.attach();
      }
    }
  }

  @Override
  public void detach () {
    this.isAttached = false;
    for (ListAnimator.Entry<MediaEntry> entry : mediaPreview) {
      entry.item.receiver.attach();
    }
    for (ListAnimator.Entry<TextEntry> entry : contentText) {
      if (entry.item.receiver != null) {
        entry.item.receiver.detach();
      }
    }
  }

  public void clear () {
    setDisplayData(null);
  }

  @Override
  public void performDestroy () {
    clear();
    TGLegacyManager.instance().removeEmojiListener(this);
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    invalidate();
  }

  @Override
  public boolean isMediaGroup () {
    Tdlib.Album album = contentPreview != null ? contentPreview.getAlbum() : null;
    return album != null;
  }

  @Override
  public List<TdApi.Message> getVisibleMediaGroup () {
    Tdlib.Album album = contentPreview != null ? contentPreview.getAlbum() : null;
    return album != null ? album.messages : null;
  }

  @Override
  public TdApi.Message getVisibleMessage () {
    if (data != null && data.message.chatId != 0) {
      return data.message;
    }
    return null;
  }

  @Override
  public int getVisibleMessageFlags () {
    return TdlibMessageViewer.Flags.NO_SENSITIVE_SCREENSHOT_NOTIFICATION;
  }
}
