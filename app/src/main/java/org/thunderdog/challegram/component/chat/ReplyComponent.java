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
 * File created on 21/02/2016 at 16:37
 */
package org.thunderdog.challegram.component.chat;

import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.ContentPreview;
import org.thunderdog.challegram.data.MediaWrapper;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.loader.DoubleImageReceiver;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageFileLocal;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSet;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.util.text.TextStyleProvider;

import me.vkryl.android.util.SingleViewProvider;
import me.vkryl.android.util.ViewProvider;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;
import tgx.td.Td;

public class ReplyComponent implements Client.ResultHandler, Destroyable {
  private static final int FLAG_ALLOW_TOUCH_EVENTS = 1 << 1;
  private static final int FLAG_FORCE_TITLE = 1 << 3;
  private static final int FLAG_LOADING = 1 << 4;
  private static final int FLAG_USE_COLORIZE = 1 << 5;

  private final Tdlib tdlib;
  private final @NonNull TGMessage parent;

  private TdApi.MessageSender sender;
  private String senderName;
  // TGx101 (user 2026-12-02 14:40, the reference «Мама ➜ Наташа»): the quoted message was forwarded — who forwarded it, before the author
  private TdApi.MessageSender tgx101Forwarder;
  private static final String TGX101_FWD_ARROW = " \u2192 ";
  private TdlibAccentColor accentColor;

  private int maxWidth;
  private int flags;

  private String title;
  private ContentPreview content;
  private MediaPreview mediaPreview;

  private Text trimmedTitle, trimmedContent;

  private ViewProvider viewProvider;

  public ReplyComponent (@NonNull TGMessage message) {
    if (lineWidth == 0) {
      initSizes();
    }
    this.tdlib = message.tdlib();
    this.parent = message;
    this.translatedText = message.getTranslatedText();
    /*TODO optimize displaying for channels, where you can reply to yourself only?
       if (channelTitle != null) {
      flags |= FLAG_CHANNEL;
      setTitleImpl(channelTitle);
    }*/
  }

  private boolean isChannel () {
    return parent != null ? parent.isChannel() : currentMessage != null && currentMessage.isChannelPost;
  }

  public void setUseColorize (boolean useColorize) {
    flags = BitwiseUtils.setFlag(flags, FLAG_USE_COLORIZE, useColorize);
  }

  public String getAuthor () {
    return sender != null ? tdlib.senderName(sender) : senderName;
  }

  public TdApi.MessageSender getSender () {
    return sender;
  }

  public int getMaxWidth () {
    return maxWidth;
  }

  public void layout (int maxWidth) {
    final int lines = tgx101Lines();
    if ((this.maxWidth != maxWidth || tgx101BuiltLines != lines) && maxWidth > 0) {
      this.maxWidth = maxWidth;
      tgx101BuiltLines = lines;
      buildLayout();
    }
  }

  public void setCurrentView (@Nullable View view) {
    setViewProvider(new SingleViewProvider(view));
  }

  public void setViewProvider (@Nullable ViewProvider viewProvider) {
    this.viewProvider = viewProvider;
  }

  public void invalidate (boolean requestImage) {
    if (!UI.inUiThread()) {
      UI.post(() -> invalidate(requestImage));
      return;
    }
    if (requestImage || (trimmedContent != null && trimmedContent.hasMedia())) {
      viewProvider.invalidateContent(this);
    }
    viewProvider.invalidate();
  }

  private boolean isMessageComponent () {
    return parent != null;
  }

  private boolean isOutBubble () {
    return parent != null && parent.isOutgoingBubble();
  }

  private boolean isPsa () {
    return parent != null && parent.isPsa();
  }

  private void buildLayout () {
    if (maxWidth > 0) {
      buildTitle();
      buildContent();
    }
  }

  private static final float CORNER_PADDING = 1f;

  private int getContentWidth (boolean isTitle) {
    final Drawable cornerDrawable = this.cornerDrawable;
    int maxWidth = this.maxWidth - paddingLeft - lineWidth - paddingLeft;
    if (hasPreview()) {
      maxWidth -= lineWidth + (isMessageComponent() ? mHeight : height);
    }
    if (isTitle && cornerDrawable != null) {
      maxWidth -= cornerDrawable.getMinimumWidth() + Screen.dp(CORNER_PADDING);
    }
    return maxWidth;
  }

  public int width () {
    return width(false);
  }

  public int width (boolean isWhite) {
    int contentWidth = Math.max(getTextWidth() + (tgx101ContentIcon() != 0 ? Screen.dp(TGX101_ICON_SPACE) : 0), getTitleWidth() + (cornerDrawable != null ? cornerDrawable.getMinimumWidth() + Screen.dp(CORNER_PADDING) : 0)) + paddingLeft + paddingLeft + lineWidth;
    if (hasPreview()) {
      contentWidth += lineWidth + (isMessageComponent() ? mHeight : height);
    }
    if (isWhite && !isMessageComponent()) {
      contentWidth += Screen.dp(3f);
    }
    return contentWidth;
  }

  private int getTextWidth () {
    return trimmedContent != null ? trimmedContent.getWidth() : 0;
  }

  private int getTitleWidth () {
    return trimmedTitle != null ? trimmedTitle.getWidth() : 0;
  }

  private static TextStyleProvider getTitleStyleProvider (boolean big) {
    return Paints.robotoStyleProvider(big ? 14 : 13); // TGx101: variant 1A — the quote is a step smaller than the message
  }

  // TGx101: variant 1A — quote text ~82 % of the chat font size (follows the user's text size setting)
  private static TextStyleProvider quoteStyleProvider;
  private static float quoteStyleSize;

  private static TextStyleProvider getQuoteTextStyleProvider () {
    float size = Math.max(12f, org.thunderdog.challegram.unsorted.Settings.instance().getChatFontSize() * .82f);
    if (quoteStyleProvider == null || quoteStyleSize != size) {
      quoteStyleProvider = new TextStyleProvider(org.thunderdog.challegram.tool.Fonts.newRobotoStorage()).setTextSize(size).setAllowSp(true);
      quoteStyleSize = size;
    }
    return quoteStyleProvider;
  }

  private static TextStyleProvider getTextStyleProvider () {
    return Paints.robotoStyleProvider(13);
  }

  private void buildTitle () {
    int width = getContentWidth(true);
    String titleText = computeTitleText(Lang.getString(isChannel() ? R.string.LoadingChannel : R.string.LoadingUser));
    // TGx101 (user 2026-10-24 16:22 «Макс» — the surname was dropped): in a message the author's full name, when it fits;
    // the first name only when the full one would be cut
    if (isMessageComponent() && sender != null && StringUtils.isEmpty(senderName) && !BitwiseUtils.hasFlag(flags, FLAG_FORCE_TITLE)) {
      String fullName = tgx101WithForwarder(tdlib.senderName(sender, false), false);
      if (!StringUtils.isEmpty(fullName) && !fullName.equals(titleText)) {
        Text full = buildTitleText(fullName, width);
        if (!full.isEllipsized()) {
          trimmedTitle = full;
          return;
        }
      }
    }
    trimmedTitle = buildTitleText(titleText, width);
  }

  private Text buildTitleText (String titleText, int width) {
    return new Text.Builder(titleText, width, getTitleStyleProvider(isMessageComponent()), getTitleColorSet())
      .tgx101SmallEmoji()
      .singleLine()
      .clipTextArea()
      .allBold(sender != null || StringUtils.isEmpty(senderName))
      .allClickable()
      .viewProvider(viewProvider)
      .build();
  }

  // TGx101 (user 2026-11-24, the reference's quote): a media message is named with its small icon before it — a mic, a
  // picture… — and in the quote's own tone, not as message text
  private int tgx101ContentIcon () {
    if (!isMessageComponent() || content == null || content.emoji == null || content.emoji.iconRepresentation == 0) return 0;
    return content.emoji.iconRepresentation;
  }

  private boolean tgx101MediaLine () {
    return tgx101ContentIcon() != 0 && content != null && Td.isEmpty(content.formattedText);
  }

  private static final float TGX101_ICON_SPACE = 20f;

  private void buildContent () {
    final ContentPreview content = this.content;
    int width = getContentWidth(false);
    if (tgx101ContentIcon() != 0) width -= Screen.dp(TGX101_ICON_SPACE);

    //noinspection UnsafeOptInUsageError
    Text trimmedContent = new Text.Builder(content != null ? content.buildText(true) : Lang.getString(R.string.LoadingMessage), width, isMessageComponent() ? getQuoteTextStyleProvider() : getTextStyleProvider(), tgx101MediaLine() ? getTitleColorSet() : getContentColorSet())
      .maxLineCount(tgx101Lines())
      .textFlags(Text.FLAG_CUSTOM_LONG_PRESS)
      .ignoreNewLines().ignoreContinuousNewLines()
      .entities(
        content != null && !Td.isEmpty(content.formattedText) ? TextEntity.valueOf(tdlib, content.formattedText.text, content.formattedText.entities, null) : null,
        (text, specificMedia) -> {
          if (isMessageComponent()) {
            parent.invalidateReplyTextMediaReceiver(text, specificMedia);
          } else {
            /*viewProvider.performWithViews((view) -> {
              if (view instanceof ReplyView) {
                ComplexReceiver receiver = ((ReplyView) view).getTextMediaReceiver();
                if (!text.invalidateMediaContent(receiver, specificMedia)) {
                  requestTextContent(receiver);
                }
              } else {
                throw new UnsupportedOperationException();
              }
            });*/
          }
        }
      )
      .viewProvider(viewProvider)
      .build();

    if (Looper.myLooper() == Looper.getMainLooper()) {
      this.trimmedContent = trimmedContent;
    } else {
      final Text __trimmedContent = trimmedContent;
      UI.post(() -> {
        ReplyComponent.this.trimmedContent = __trimmedContent;
      });
    }
    if (trimmedContent.hasMedia()) {
      invalidate(true);
    }
  }

  /** beside a sticker a quote has up to three lines, the rest — one */
  private int tgx101Lines () {
    return isMessageComponent() && !Td.isEmpty(quote) && parent.alignReplyHorizontally() ? TGX101_ASIDE_LINES : 1;
  }

  private int tgx101BuiltLines = 1;
  private static final int TGX101_ASIDE_LINES = 3;

  /** the tallest the block may be beside its sticker */
  public int tgx101MaxHeight () {
    tgx101Refresh();
    return Td.isEmpty(quote) ? mHeight : mHeight + Math.round(getQuoteTextStyleProvider().getTextSizeInPixels() * 1.3f * (TGX101_ASIDE_LINES - 1));
  }

  private int tgx101Height () {
    final Text text = trimmedContent;
    return text != null && text.getLineCount() > 1 ? Math.max(mHeight, tgx101ContentY + text.getHeight() + Screen.dp(5f)) : mHeight;
  }

  public void requestTextContent (ComplexReceiver textMediaReceiver) {
    if (trimmedContent != null) {
      trimmedContent.requestMedia(textMediaReceiver);
    } else {
      textMediaReceiver.clear();
    }
    if (tgx101Pattern != null) {
      tgx101Pattern.requestMedia(textMediaReceiver, TGX101_PATTERN_KEY, 1);
    }
  }

  public void requestPreview (DoubleImageReceiver receiver, ComplexReceiver textMediaReceiver) {
    final MediaPreview mediaPreview = this.mediaPreview;
    int imageHeight = isMessageComponent() ? mHeight : height;
    if (mediaPreview != null) {
      receiver.setRadius(mediaPreview.previewCircle ? imageHeight / 2f : 0);
      receiver.requestFile(mediaPreview.miniThumbnail, mediaPreview.preview);
    }
    requestTextContent(textMediaReceiver);
  }

  private Path path;
  private int pathLeft, pathTop, pathRight, pathBottom, pathRadius;

  private void layoutPath (int left, int top, int right, int bottom) {
    if (path == null) {
      path = new Path();
    }
    int radius = Screen.dp(Theme.getImageRadius());
    if (pathLeft != left || pathTop != top || pathRight != right || pathBottom != bottom || pathRadius != radius) {
      pathLeft = left;
      pathTop = top;
      pathRight = right;
      pathBottom = bottom;
      pathRadius = radius;
      path.reset();
      RectF rectF = Paints.getRectF();
      rectF.set(left, top, right, bottom);
      path.addRoundRect(rectF, radius, radius, Path.Direction.CCW);
    }
  }

  public int lastX, lastY;

  public boolean isInside (float x, float y, boolean needWhite) {
    // TGx101 (user 2026-10-22 «переход — только по нажатию на саму цитату, не по тексту и не по пустому рядом»): the
    // quote's own drawn box, with a little slop
    int slop = Screen.dp(4f);
    return x >= lastX - slop && x <= lastX + lastWidth + slop && y >= lastY - slop && y <= lastY + tgx101Height() + slop;
  }

  private int lastWidth;

  private boolean hasPreview () {
    MediaPreview preview = this.mediaPreview;
    return preview != null && (preview.miniThumbnail != null || preview.preview != null);
  }

  private int getTextLeft () {
    return hasPreview() ? lineWidth + paddingLeft + lineWidth + mHeight : lineWidth + paddingLeft;
  }

  private TextColorSet getTitleColorSet () {
    if (parent != null) {
      if (parent.separateReplyFromContent())
        return parent::getBubbleMediaReplyTextColor;
      if (isPsa())
        return parent.getChatAuthorPsaColorSet();
      if (useAccentColor())
        return accentColorSet();
      return parent.getChatAuthorColorSet();
    }
    if (useAccentColor())
      return accentColorSet();
    return TextColorSets.Regular.NORMAL;
  }

  private TextColorSet accentColorSet () {
    if (accentColor == null) {
      throw new IllegalStateException();
    }
    return new TextColorSet() {
      @Override
      public int defaultTextColor () {
        return accentColor.getNameColor();
      }

      @Override
      public long mediaTextComplexColor () {
        return accentColor.getNameComplexColor();
      }
    };
  }

  private TextColorSet getContentColorSet () {
    if (parent != null) {
      return parent.separateReplyFromContent() ? new TextColorSet() {
        @Override
        public int defaultTextColor () {
          return parent.getBubbleMediaReplyTextColor();
        }

        @Override
        public int clickableTextColor (boolean isPressed) {
          return defaultTextColor(); // U.alphaColor(.7f, parent.getBubbleMediaReplyTextColor());
        }
      } : new TextColorSet() {
        @Override
        public int defaultTextColor () {
          return parent.getTextColor();
        }

        @Override
        public int clickableTextColor (boolean isPressed) {
          return defaultTextColor(); // U.alphaColor(.35f, parent.getTextColor());
        }
      };
    }
    if (BitwiseUtils.hasFlag(flags, FLAG_ALLOW_TOUCH_EVENTS)) {
      return TextColorSets.Regular.NORMAL;
    }
    return new TextColorSet() {
      @Override
      public int defaultTextColor () {
        return Theme.textAccentColor();
      }

      @Override
      public int clickableTextColor (boolean isPressed) {
        return defaultTextColor();
      }
    };
  }

  public int getLastX () {
    return lastX;
  }

  public int getLastY () {
    return lastY;
  }

  public void draw (Canvas c, int startX, int startY, int endX, int width, Receiver receiver, ComplexReceiver textMediaReceiver, boolean rtl) {
    if (isMessageComponent()) tgx101Refresh();
    boolean isWhite = parent != null && parent.separateReplyFromContent();

    lastX = startX;
    lastY = startY;
    lastWidth = width;

    final boolean isOutBubble = isOutBubble();
    final @ColorInt int lineColor;
    if (isMessageComponent()) {
      lineColor = isWhite ? parent.getBubbleMediaReplyTextColor() : isOutBubble ? Theme.getColor(ColorId.bubbleOut_chatVerticalLine) : useAccentColor() ? accentColor.getVerticalLineColor() : Theme.getColor(ColorId.messageVerticalLine);
    } else {
      lineColor = useAccentColor() ? accentColor.getVerticalLineColor() : Theme.getColor(ColorId.messageVerticalLine);
    }

    float cornerPositionX, cornerPositionY;
    cornerPositionX = startX + width;
    cornerPositionY = startY;

    RectF rectF = Paints.getRectF();
    final int boxHeight = isMessageComponent() ? tgx101Height() : mHeight;
    if (isWhite) {
      // TGx101 (user 2026-12-25, the reference): the same shape as inside a bubble — square at the line, round on the far
      // side — over the wallpaper in its tone; the author's pattern in it. It was a grey slab wider than its words
      rectF.set(startX, startY, startX + width, startY + boxHeight);
      float far = Screen.dp(8f), near = Screen.dp(2f);
      for (int i = 0; i < 4; i++) {
        boolean atLine = rtl ? i == 1 || i == 2 : i == 0 || i == 3;
        tgx101Radii[i * 2] = tgx101Radii[i * 2 + 1] = atLine ? near : far;
      }
      tgx101WashPath.reset();
      tgx101WashPath.addRoundRect(rectF, tgx101Radii, android.graphics.Path.Direction.CW);
      c.drawPath(tgx101WashPath, Paints.fillingPaint(parent.getBubbleMediaReplyBackgroundColor()));
      tgx101DrawPattern(c, tgx101WashPath, startX, startY, startX + width, startY + boxHeight, rtl, me.vkryl.core.ColorUtils.alphaColor(.6f, lineColor), textMediaReceiver);
      if (cornerDrawable != null) {
        cornerPositionX -= Screen.dp(4f);
        cornerPositionY += Screen.dp(2f);
      }
    }

    // TGx101 (approved mockup «Ответы — подложка», А3 + Ф2, user 2026-10-24): the replied-to message lies on a wash of its
    // author's colour, the line stands inside it with round ends; a voice note shows a small wave instead of its name
    final boolean tgx101Washed = isMessageComponent() && !isWhite;
    if (tgx101Washed) {
      // (user 2026-10-24 «смотри как красиво и как нет», his screenshot): across the whole bubble, not just its words
      int washRight = parent.tgx101ReplyInsideBubble() ? Math.max(startX + width, endX) : startX + width;
      lastWidth = washRight - startX; // (user 2026-10-27 13:05 «нажатие — по всей ширине плашки, не только слева»): the tap takes the whole wash
      rectF.set(startX, startY, washRight, startY + mHeight);
      // (user 2026-10-24 «у нас сообщения какой формы? подложку такой же формы», his screenshot): the bubble's own corners,
      // smaller — round ones stay round, the small ones between messages in a row stay small
      float[] corners = parent.useBubbles() ? parent.tgx101BubbleCorners() : null;
      float fallback = Screen.dp(Theme.getBubbleDefaultRadius());
      for (int i = 0; i < 4; i++) {
        float r = Math.min(mHeight / 2f, (corners != null && corners[i] > 0 ? corners[i] : fallback) * .55f);
        tgx101Radii[i * 2] = tgx101Radii[i * 2 + 1] = r;
      }
      // (user 2026-11-02 «пузырь просто выходит из линии без скруглений, скругляется в другой стороне»): the wash comes out
      // of the line square, its round corners only on the far side (still following the bubble's corners)
      int lineSide0 = rtl ? 1 : 0, lineSide1 = rtl ? 2 : 3; // top-left and bottom-left; top-right and bottom-right in RTL
      tgx101Radii[lineSide0 * 2] = tgx101Radii[lineSide0 * 2 + 1] = 0;
      tgx101Radii[lineSide1 * 2] = tgx101Radii[lineSide1 * 2 + 1] = 0;
      tgx101WashPath.reset();
      tgx101WashPath.addRoundRect(rectF, tgx101Radii, android.graphics.Path.Direction.CW);
      // (user 2026-10-26 «затухание убери, верни как было 10 %»): an even wash
      // (user 2026-11-17 «контрастность цитаты в шапке пузыря тоже нужно увеличить»: on the dark theme's outgoing bubble the
      // 10 % wash all but vanished): 20 % in a dark theme, 14 % in a light one
      c.drawPath(tgx101WashPath, Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(Theme.isDark() ? .2f : .14f, lineColor)));
      tgx101DrawPattern(c, tgx101WashPath, rectF.left, rectF.top, rectF.right, rectF.bottom, rtl, lineColor, textMediaReceiver);
      rectF.set(startX, startY, washRight, startY + mHeight);
    }

    if (cornerDrawable != null) {
      // TODO: optimize
      Drawables.draw(c, cornerDrawable, cornerPositionX - cornerDrawable.getMinimumWidth(), cornerPositionY, Paints.getPorterDuffPaint(lineColor));
    }

    final MediaPreview mediaPreview = this.mediaPreview;
    if (hasPreview()) {
      int imageX = lineWidth + lineWidth;
      if (rtl) {
        imageX = endX - imageX - (isMessageComponent() ? mHeight : height);
      } else {
        imageX += startX;
      }
      if (isMessageComponent()) {
        receiver.setBounds(imageX, startY, imageX + mHeight, startY + mHeight);
      } else {
        receiver.setBounds(imageX, startY, imageX + height, startY + height);
      }
      final int restoreToCount;
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
        layoutPath(receiver.getLeft(), receiver.getTop(), receiver.getRight(), receiver.getBottom());
        restoreToCount = ViewSupport.clipPath(c, path);
      } else {
        restoreToCount = Integer.MIN_VALUE;
      }
      if (receiver.needPlaceholder() && mediaPreview != null) {
        receiver.drawPlaceholderContour(c, mediaPreview.contour);
      }
      receiver.draw(c);
      if (Config.DEBUG_STICKER_OUTLINES && mediaPreview != null) {
        receiver.drawPlaceholderContour(c, mediaPreview.contour);
      }
      if (mediaPreview != null && mediaPreview.needFireIcon) {
        float radius = Theme.getBubbleMergeRadius();
        DrawAlgorithms.drawRoundRect(c, radius, receiver.getLeft(), receiver.getTop(), receiver.getRight(), receiver.getBottom(), Paints.fillingPaint(Theme.getColor(ColorId.spoilerMediaOverlay)));
        DrawAlgorithms.drawParticles(c, radius, receiver.getLeft(), receiver.getTop(), receiver.getRight(), receiver.getBottom(), 1f);
      }
      ViewSupport.restoreClipPath(c, restoreToCount);
    }

    if (isMessageComponent()) {
      int textLeft = getTextLeft();

      if (trimmedTitle != null) {
        trimmedTitle.draw(c, startX + textLeft, startX + textLeft + trimmedTitle.getWidth(), 0, startY + Screen.dp(1f));
      }

      if (trimmedContent != null) {
        // (user 2026-11-24, the reference's quote): the second line a little closer to the name
        tgx101Refresh();
        int contentY = startY + tgx101ContentY;
        int contentX = startX + textLeft;
        int icon = tgx101ContentIcon();
        if (icon != 0) {
          android.graphics.drawable.Drawable d = Drawables.get(icon);
          if (d != null) {
            int color = tgx101MediaLine() ? getTitleColorSet().defaultTextColor() : me.vkryl.core.ColorUtils.alphaColor(.7f, getTitleColorSet().defaultTextColor());
            float cy = contentY + trimmedContent.getHeight() / 2f;
            Drawables.draw(c, d, contentX - Screen.dp(1f), cy - d.getMinimumHeight() / 2f, Paints.getPorterDuffPaint(color));
          }
          contentX += Screen.dp(TGX101_ICON_SPACE);
        }
        trimmedContent.draw(c, contentX, contentX + trimmedContent.getWidth(), 0, contentY, null, 1f, textMediaReceiver);
      }

      // (user 2026-10-25, mockup «Ц»): a 1.5 dp line on the wash's edge, running 3 dp past its top and bottom
      final float drawnLine = Screen.dp(isWhite ? 2.5f : 1.5f);
      final int over = tgx101Washed ? Screen.dp(3f) : 0;
      if (rtl) {
        rectF.set(endX - drawnLine, startY - over, endX, startY + boxHeight + over);
      } else {
        rectF.set(startX, startY - over, startX + drawnLine, startY + boxHeight + over);
      }
      int[] stripes = tgx101Washed ? tgx101LineStripes() : null;
      if (stripes == null) {
        c.drawRoundRect(rectF, drawnLine / 2f, drawnLine / 2f, Paints.fillingPaint(lineColor));
      } else {
        tgx101DrawStripes(c, rectF, stripes);
      }

      return;
    }

    int left = hasPreview() ? startX + lineWidth + paddingLeft + lineWidth + height : startX + lineWidth + paddingLeft;

    if (trimmedTitle != null) {
      trimmedTitle.draw(c, left, left + trimmedTitle.getWidth(), 0, startY + Screen.dp(1f));
    }

    if (trimmedContent != null) {
      trimmedContent.draw(c, left, left + trimmedContent.getWidth(), 0, startY + Screen.dp(19f), null, 1f, textMediaReceiver);
    }

    Paints.getRectF().set(startX, startY, startX + lineWidth, startY + height);
    c.drawRoundRect(Paints.getRectF(), lineWidth / 2f, lineWidth / 2f, Paints.fillingPaint(lineColor));
  }

  // Data workers

  private CharSequence getTitle (@Nullable CharSequence forcedTitle, @Nullable TdApi.Message message) {
    if (!StringUtils.isEmpty(forcedTitle))
      return forcedTitle;
    if (message != null) {
      return tdlib.messageAuthor(message, false, isMessageComponent());
    }
    return Lang.getString(isChannel() ? R.string.LoadingChannel : R.string.LoadingUser);
  }

  public void set (@Nullable CharSequence forcedTitle, @NonNull TdApi.Message msg) {
    this.accentColor = tdlib.senderAccentColor(msg.senderId);
    tgx101SetPattern(msg.senderId);
    setTitleImpl(getTitle(forcedTitle, msg));
    setMessage(msg, false, false);
  }

  public boolean onTouchEvent (View view, MotionEvent e) {
    return (flags & FLAG_ALLOW_TOUCH_EVENTS) != 0 && trimmedContent != null && trimmedContent.onTouchEvent(view, e);
  }

  public void set (String title, ContentPreview content, TdApi.Minithumbnail miniThumbnail, TdApi.File file) {
    ImageFile image;
    if (file == null || TD.isFileEmpty(file)) {
      image = null;
    } else {
      image = new ImageFile(tdlib, file);
      image.setDecodeSquare(true);
      image.setSize(height);
      image.setNoBlur();
      image.setScaleType(ImageFile.CENTER_CROP);
    }

    ImageFile preview;
    if (miniThumbnail != null) {
      preview = new ImageFileLocal(miniThumbnail);
      preview.setScaleType(ImageFile.CENTER_CROP);
      preview.setDecodeSquare(true);
    } else {
      preview = null;
    }

    setContent(title, content, new MediaPreview(preview, image, null, false, false), false);
  }

  private @Nullable TdApi.Function<?> retryFunction;
  private boolean ignoreFailures;
  private @Nullable TdApi.TextQuote quote;
  private String pollOptionId;
  private Drawable cornerDrawable;

  public void load () {
    if (parent == null)
      return;
    TdApi.Message message = parent.getMessage();
    if (message.replyTo == null) {
      return;
    }
    final TdApi.Function<?> function, retryFunction;
    switch (message.replyTo.getConstructor()) {
      case TdApi.MessageReplyToMessage.CONSTRUCTOR: {
        TdApi.MessageReplyToMessage replyToMessage = (TdApi.MessageReplyToMessage) message.replyTo;
        if (!Td.isEmpty(replyToMessage.quote) && replyToMessage.quote.isManual) {
          cornerDrawable = Drawables.load(R.drawable.baseline_format_quote_close_18);
        } else {
          cornerDrawable = null;
        }
        if (replyToMessage.origin != null) {
          handleOrigin(replyToMessage.origin);
        }
        this.pollOptionId = replyToMessage.pollOptionId;
        if (!Td.isEmpty(replyToMessage.quote) || replyToMessage.content != null) {
          this.quote = replyToMessage.quote;
          TdApi.Message fakeMessage = TD.newFakeMessage(replyToMessage.chatId, sender, replyToMessage.content == null ? new TdApi.MessageText(replyToMessage.quote.text, null, null) : replyToMessage.content);
          fakeMessage.id = replyToMessage.messageId;

          ContentPreview contentPreview = ContentPreview.getChatListPreview(tdlib, fakeMessage.chatId, fakeMessage, true);
          if (!Td.isEmpty(replyToMessage.quote)) {
            contentPreview = new ContentPreview(contentPreview, replyToMessage.quote.text);
          }
          MediaPreview mediaPreview = replyToMessage.content != null ? newMediaPreview(replyToMessage.chatId, replyToMessage.content) : null;
          this.content = new ContentPreview(translatedText, contentPreview);
          setTitleImpl(computeTitleText(null));
          this.mediaPreview = mediaPreview;
          buildLayout();
          invalidate(mediaPreview != null);
          this.ignoreFailures = true;
        } else if (message.chatId == replyToMessage.chatId) {
          TdApi.Message foundMessage = parent.manager().getAdapter().tryFindMessage(replyToMessage.chatId, replyToMessage.messageId);
          if (foundMessage != null) {
            setMessage(foundMessage, false, true);
            return;
          }
        }
        if (replyToMessage.origin == null) {
          if (Td.hasMessageSource(message.forwardInfo) && !parent.isRepliesChat()) {
            function = new TdApi.GetRepliedMessage(message.forwardInfo.source.chatId, message.forwardInfo.source.messageId);
          } else {
            function = new TdApi.GetRepliedMessage(message.chatId, message.id);
          }
          if (replyToMessage.chatId != 0 && replyToMessage.messageId != 0) {
            retryFunction = new TdApi.GetMessage(replyToMessage.chatId, replyToMessage.messageId);
          } else {
            retryFunction = null;
          }
        } else {
          function = null;
          retryFunction = null;
        }
        break;
      }
      case TdApi.MessageReplyToStory.CONSTRUCTOR: {
        TdApi.MessageReplyToStory replyToStory = (TdApi.MessageReplyToStory) message.replyTo;
        function = new TdApi.GetStory(replyToStory.storyPosterChatId, replyToStory.storyId, true);
        retryFunction = new TdApi.GetStory(replyToStory.storyPosterChatId, replyToStory.storyId, false);
        break;
      }
      default: {
        Td.assertMessageReplyTo_699c5345();
        throw Td.unsupported(message.replyTo);
      }
    }
    if (function != null) {
      flags |= FLAG_LOADING;
      this.retryFunction = retryFunction;
      tdlib.client().send(function, this);
    }
  }

  private void parseContent (final TdApi.Message msg, final boolean forceRequestImage) {
    Background.instance().post(() -> setMessage(msg, forceRequestImage, false));
  }

  private void parseContent (final TdApi.Story story, final boolean forceRequestImage) {
    Background.instance().post(() -> setStory(story, forceRequestImage, false));
  }

  public void setChannelTitle (final String title) {
    Background.instance().post(() -> {
      setTitleImpl(title);
      buildTitle();
      invalidate(false);
    });
  }

  private void setContent (final String title, final ContentPreview content, MediaPreview mediaPreview, final boolean forceRequest) {
    Background.instance().post(() -> {
      ReplyComponent.this.currentMessage = null;
      ReplyComponent.this.content = new ContentPreview(translatedText, content);
      setTitleImpl(title);
      ReplyComponent.this.mediaPreview = mediaPreview;
      buildLayout();
      invalidate(!isMessageComponent() || mediaPreview != null || forceRequest);
    });
  }

  private TdApi.Message currentMessage;
  private TdApi.Error currentError;

  public boolean hasValidMessage () {
    return currentMessage != null;
  }

  public TdApi.Error getError () {
    return currentError;
  }

  public CharSequence toErrorText () {
    if (currentError != null && currentError.code == 404) {
      return Lang.getString(R.string.ReplyMessageDeletedHint);
    }
    return TD.toErrorString(currentError);
  }

  public boolean replaceMessageContent (long messageId, TdApi.MessageContent content) {
    final TdApi.Message currentMessage = this.currentMessage;
    if (currentMessage != null && currentMessage.id == messageId) {
      currentMessage.content = content;
      parseContent(currentMessage, true);
      return true;
    }
    return false;
  }

  private TdApi.FormattedText translatedText;

  public boolean replaceMessageTranslation (long messageId, TdApi.FormattedText translation) {
    final TdApi.Message currentMessage = this.currentMessage;
    if (currentMessage != null && currentMessage.id == messageId) {
      translatedText = translation;
      parseContent(currentMessage, true);
      return true;
    }
    return false;
  }

  public boolean deleteMessageContent (long messageId) {
    final TdApi.Message currentMessage = this.currentMessage;
    if (currentMessage != null && currentMessage.id == messageId) {
      setContent(Lang.getString(R.string.Error), new ContentPreview(null, R.string.DeletedMessage), null, true);
      return true;
    }
    return false;
  }

  // private boolean isPrivate;

  private void setStory (TdApi.Story story, boolean forceRequestImage, boolean forceLocal) {
    // TODO
  }

  private String tgx101WithForwarder (String author, boolean shortName) {
    if (tgx101Forwarder == null || StringUtils.isEmpty(author) || BitwiseUtils.hasFlag(flags, FLAG_FORCE_TITLE)) return author;
    String by = tdlib.senderName(tgx101Forwarder, shortName);
    return StringUtils.isEmpty(by) ? author : by + TGX101_FWD_ARROW + author;
  }

  private String computeTitleText (String defaultText) {
    return tgx101WithForwarder(computeTitleTextImpl(defaultText), isMessageComponent());
  }

  private String computeTitleTextImpl (String defaultText) {
    return BitwiseUtils.hasFlag(flags, FLAG_FORCE_TITLE) ? this.title :
      sender == null ? StringUtils.isEmpty(senderName) ? (StringUtils.isEmpty(title) ? defaultText : title) : senderName :
      StringUtils.isEmpty(senderName) ? tdlib.senderName(sender, isMessageComponent()) :
      Lang.getString(isChannel() ? R.string.format_channelAndSignature : R.string.format_chatAndSignature, tdlib.senderName(sender, isMessageComponent()), senderName);
  }

  private static class MediaPreview {
    private final ImageFile miniThumbnail;
    private final ImageFile preview;
    private final Path contour;
    private final boolean needFireIcon;
    private final boolean previewCircle;

    public MediaPreview (ImageFile miniThumbnail, ImageFile preview, Path contour, boolean needFireIcon, boolean previewCircle) {
      this.miniThumbnail = miniThumbnail;
      this.preview = preview;
      this.contour = contour;
      this.needFireIcon = needFireIcon;
      this.previewCircle = previewCircle;
    }
  }

  private MediaPreview newMediaPreview (long chatId, TdApi.MessageContent content) {
    boolean isPrivate = Td.isSecret(content);
    Path contour = null;
    TdApi.Thumbnail thumbnail = null;
    TdApi.PhotoSize photoSize = null;
    TdApi.Minithumbnail miniThumbnail = null;
    float[] tgx101Part = null; // a round video's thumbnail may hold more than what is shown
    boolean previewCircle = false;
    boolean hasSpoiler = false;
    //noinspection SwitchIntDef
    switch (content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR: {
        TdApi.MessagePhoto messagePhoto = (TdApi.MessagePhoto) content;
        TdApi.Photo photo = messagePhoto.photo;
        photoSize = MediaWrapper.pickDisplaySize(tdlib, photo.sizes, chatId);
        TdApi.PhotoSize smallest = Td.findSmallest(photo);
        if (smallest != null && smallest != photoSize) {
          thumbnail = TD.toThumbnail(photoSize);
        }
        miniThumbnail = photo.minithumbnail;
        hasSpoiler = messagePhoto.hasSpoiler;
        break;
      }
      case TdApi.MessageChatChangePhoto.CONSTRUCTOR: {
        TdApi.ChatPhoto photo = ((TdApi.MessageChatChangePhoto) content).photo;
        photoSize = MediaWrapper.pickDisplaySize(tdlib, photo.sizes, chatId);
        TdApi.PhotoSize smallest = Td.findSmallest(photo.sizes);
        if (smallest != null && smallest != photoSize) {
          thumbnail = TD.toThumbnail(photoSize);
        }
        miniThumbnail = photo.minithumbnail;
        previewCircle = true;
        break;
      }
      case TdApi.MessageGame.CONSTRUCTOR: {
        TdApi.Photo photo = ((TdApi.MessageGame) content).game.photo;
        photoSize = MediaWrapper.pickDisplaySize(tdlib, photo.sizes, chatId);
        miniThumbnail = photo.minithumbnail;
        break;
      }
      case TdApi.MessageSticker.CONSTRUCTOR: {
        TdApi.Sticker sticker = ((TdApi.MessageSticker) content).sticker;
        thumbnail = sticker.thumbnail != null ? sticker.thumbnail : TD.toThumbnail(sticker);
        // FIXME contour = Td.buildOutline(sticker, isMessageComponent() ? mHeight : height);
        break;
      }
      case TdApi.MessageVideo.CONSTRUCTOR: {
        TdApi.MessageVideo messageVideo = (TdApi.MessageVideo) content;
        TdApi.Video video = messageVideo.video;
        miniThumbnail = video.minithumbnail;
        thumbnail = video.thumbnail;
        hasSpoiler = messageVideo.hasSpoiler;
        break;
      }
      case TdApi.MessageAnimation.CONSTRUCTOR: {
        TdApi.MessageAnimation messageAnimation = (TdApi.MessageAnimation) content;
        TdApi.Animation animation = messageAnimation.animation;
        miniThumbnail = animation.minithumbnail;
        thumbnail = animation.thumbnail;
        hasSpoiler = messageAnimation.hasSpoiler;
        break;
      }
      case TdApi.MessageVideoNote.CONSTRUCTOR: {
        TdApi.VideoNote videoNote = ((TdApi.MessageVideoNote) content).videoNote;
        miniThumbnail = videoNote.minithumbnail;
        thumbnail = videoNote.thumbnail;
        tgx101Part = org.thunderdog.challegram.widget.Tgx101RoundShape.thumbnailPart(videoNote);
        previewCircle = true;
        break;
      }
      case TdApi.MessageDocument.CONSTRUCTOR: {
        TdApi.Document doc = ((TdApi.MessageDocument) content).document;
        miniThumbnail = doc.minithumbnail;
        thumbnail = doc.thumbnail;
        break;
      }
      case TdApi.MessageText.CONSTRUCTOR: {
        TdApi.LinkPreview linkPreview = ((TdApi.MessageText) content).linkPreview;
        if (linkPreview != null) {
          switch (linkPreview.type.getConstructor()) {
            case TdApi.LinkPreviewTypeSticker.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeSticker sticker = (TdApi.LinkPreviewTypeSticker) linkPreview.type;
              thumbnail = sticker.sticker.thumbnail;
              // FIXME contour = Td.buildOutline(sticker.sticker, isMessageComponent() ? mHeight : height);
              break;
            }
            case TdApi.LinkPreviewTypeStickerSet.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeStickerSet stickerSet = (TdApi.LinkPreviewTypeStickerSet) linkPreview.type;
              if (stickerSet.stickers.length > 0) {
                TdApi.Sticker sticker = stickerSet.stickers[0];
                thumbnail = sticker.thumbnail;
                // FIXME contour = Td.buildOutline(sticker, isMessageComponent() ? mHeight : height);
              }
              break;
            }
            case TdApi.LinkPreviewTypeAnimation.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeAnimation animation = (TdApi.LinkPreviewTypeAnimation) linkPreview.type;
              thumbnail = animation.animation.thumbnail;
              miniThumbnail = animation.animation.minithumbnail;
              break;
            }
            case TdApi.LinkPreviewTypeDocument.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeDocument document = (TdApi.LinkPreviewTypeDocument) linkPreview.type;
              thumbnail = document.document.thumbnail;
              miniThumbnail = document.document.minithumbnail;
              break;
            }
            case TdApi.LinkPreviewTypePhoto.CONSTRUCTOR: {
              TdApi.LinkPreviewTypePhoto photo = (TdApi.LinkPreviewTypePhoto) linkPreview.type;
              photoSize = MediaWrapper.pickDisplaySize(tdlib, photo.photo.sizes, chatId);
              miniThumbnail = photo.photo.minithumbnail;
              break;
            }
            case TdApi.LinkPreviewTypeArticle.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeArticle article = (TdApi.LinkPreviewTypeArticle) linkPreview.type;
              if (article.photo != null) {
                photoSize = MediaWrapper.pickDisplaySize(tdlib, article.photo.sizes, chatId);
                miniThumbnail = article.photo.minithumbnail;
              }
              break;
            }
            case TdApi.LinkPreviewTypeVideo.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeVideo video = (TdApi.LinkPreviewTypeVideo) linkPreview.type;
              if (video.video != null) {
                thumbnail = video.video.thumbnail;
                miniThumbnail = video.video.minithumbnail;
              }
              break;
            }
            case TdApi.LinkPreviewTypeEmbeddedAnimationPlayer.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeEmbeddedAnimationPlayer animationPlayer = (TdApi.LinkPreviewTypeEmbeddedAnimationPlayer) linkPreview.type;
              if (animationPlayer.thumbnail != null) {
                photoSize = MediaWrapper.pickDisplaySize(tdlib, animationPlayer.thumbnail.sizes, chatId);
                miniThumbnail = animationPlayer.thumbnail.minithumbnail;
              }
              break;
            }
            case TdApi.LinkPreviewTypeEmbeddedVideoPlayer.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeEmbeddedVideoPlayer videoPlayer = (TdApi.LinkPreviewTypeEmbeddedVideoPlayer) linkPreview.type;
              if (videoPlayer.thumbnail != null) {
                photoSize = MediaWrapper.pickDisplaySize(tdlib, videoPlayer.thumbnail.sizes, chatId);
                miniThumbnail = videoPlayer.thumbnail.minithumbnail;
              }
              break;
            }
            case TdApi.LinkPreviewTypeVideoNote.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeVideoNote videoNote = (TdApi.LinkPreviewTypeVideoNote) linkPreview.type;
              thumbnail = videoNote.videoNote.thumbnail;
              miniThumbnail = videoNote.videoNote.minithumbnail;
              tgx101Part = org.thunderdog.challegram.widget.Tgx101RoundShape.thumbnailPart(videoNote.videoNote);
              previewCircle = true;
              break;
            }
            case TdApi.LinkPreviewTypeAlbum.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeAlbum album = (TdApi.LinkPreviewTypeAlbum) linkPreview.type;
              if (album.media.length > 0) {
                TdApi.LinkPreviewAlbumMedia albumMedia = album.media[0];
                switch (albumMedia.getConstructor()) {
                  case TdApi.LinkPreviewAlbumMediaPhoto.CONSTRUCTOR: {
                    TdApi.LinkPreviewAlbumMediaPhoto photo = (TdApi.LinkPreviewAlbumMediaPhoto) albumMedia;
                    photoSize = MediaWrapper.pickDisplaySize(tdlib, photo.photo.sizes, chatId);
                    miniThumbnail = photo.photo.minithumbnail;
                    break;
                  }
                  case TdApi.LinkPreviewAlbumMediaVideo.CONSTRUCTOR: {
                    TdApi.LinkPreviewAlbumMediaVideo video = (TdApi.LinkPreviewAlbumMediaVideo) albumMedia;
                    miniThumbnail = video.video.minithumbnail;
                    thumbnail = video.video.thumbnail;
                    break;
                  }
                  default: {
                    Td.assertLinkPreviewAlbumMedia_8c33c943();
                    throw Td.unsupported(albumMedia);
                  }
                }
              }
              break;
            }
            case TdApi.LinkPreviewTypeChat.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeChat chat = (TdApi.LinkPreviewTypeChat) linkPreview.type;
              if (chat.photo != null) {
                photoSize = MediaWrapper.pickDisplaySize(tdlib, chat.photo.sizes, chatId);
                TdApi.PhotoSize smallest = Td.findSmallest(chat.photo.sizes);
                if (smallest != null && smallest != photoSize) {
                  thumbnail = TD.toThumbnail(photoSize);
                }
                miniThumbnail = chat.photo.minithumbnail;
                previewCircle = true;
              }
              break;
            }
            case TdApi.LinkPreviewTypeDirectMessagesChat.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeDirectMessagesChat chat = (TdApi.LinkPreviewTypeDirectMessagesChat) linkPreview.type;
              if (chat.photo != null) {
                photoSize = MediaWrapper.pickDisplaySize(tdlib, chat.photo.sizes, chatId);
                TdApi.PhotoSize smallest = Td.findSmallest(chat.photo.sizes);
                if (smallest != null && smallest != photoSize) {
                  thumbnail = TD.toThumbnail(photoSize);
                }
                miniThumbnail = chat.photo.minithumbnail;
                previewCircle = true;
              }
              break;
            }
            case TdApi.LinkPreviewTypeUser.CONSTRUCTOR: {
              TdApi.LinkPreviewTypeUser user = (TdApi.LinkPreviewTypeUser) linkPreview.type;
              if (user.photo != null) {
                photoSize = MediaWrapper.pickDisplaySize(tdlib, user.photo.sizes, chatId);
                TdApi.PhotoSize smallest = Td.findSmallest(user.photo.sizes);
                if (smallest != null && smallest != photoSize) {
                  thumbnail = TD.toThumbnail(photoSize);
                }
                miniThumbnail = user.photo.minithumbnail;
                previewCircle = true;
              }
              break;
            }
            case TdApi.LinkPreviewTypeGroupCall.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeVideoChat.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeVoiceNote.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeApp.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeAudio.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeBackground.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeChannelBoost.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeEmbeddedAudioPlayer.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeInvoice.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeMessage.CONSTRUCTOR:
            case TdApi.LinkPreviewTypePremiumGiftCode.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeShareableChatFolder.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeStory.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeStoryAlbum.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeSupergroupBoost.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeRequestManagedBot.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeBotInvite.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeTheme.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeUnsupported.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeUpgradedGift.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeGiftCollection.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeGiftAuction.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeLiveStory.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeWebApp.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeExternalAudio.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeExternalVideo.CONSTRUCTOR:
            case TdApi.LinkPreviewTypeTextCompositionStyle.CONSTRUCTOR:
              break;
            default:
              Td.assertLinkPreviewType_821de27a();
              throw Td.unsupported(linkPreview.type);
          }
        }
        break;
      }
    }
    ImageFile preview = TD.toImageFile(tdlib, thumbnail);
    boolean webp = preview != null && thumbnail.format.getConstructor() == TdApi.ThumbnailFormatWebp.CONSTRUCTOR;
    if (preview == null && photoSize != null) {
      preview = new ImageFile(tdlib, photoSize.photo);
    }
    if (preview != null) {
      preview.setScaleType(webp ? ImageFile.FIT_CENTER : ImageFile.CENTER_CROP);
      if (!webp) {
        preview.setDecodeSquare(true);
      }
      preview.setSize(height);
      if (tgx101Part != null) preview.tgx101SetPart(tgx101Part);
      preview.setNoBlur();
      if (webp) {
        preview.setWebp();
      }
      if (isPrivate || hasSpoiler) {
        preview.setIsPrivate();
        preview.setNeedBlur();
      }
    }
    ImageFile miniPreview;
    if (miniThumbnail != null) {
      miniPreview = new ImageFileLocal(miniThumbnail);
      miniPreview.setDecodeSquare(true);
      miniPreview.setScaleType(webp ? ImageFile.FIT_CENTER : ImageFile.CENTER_CROP);
      if (tgx101Part != null) miniPreview.tgx101SetPart(tgx101Part);
    } else {
      miniPreview = null;
    }
    return new MediaPreview(miniPreview, preview, contour, isPrivate || hasSpoiler, previewCircle);
  }

  private final android.graphics.Path tgx101WashPath = new android.graphics.Path();
  private final float[] tgx101Radii = new float[8];

  private void setMessage (TdApi.Message msg, boolean forceRequestImage, boolean forceLocal) {
    currentMessage = msg;
    // (user 2026-11-05 «просто подписываться, без линий, без пустоты»): a voice or round message is its name only: no wave,
    // no circle, no length
    final boolean tgx101PlainName = isMessageComponent() && Td.isEmpty(quote) &&
      (msg.content.getConstructor() == TdApi.MessageVoiceNote.CONSTRUCTOR || msg.content.getConstructor() == TdApi.MessageVideoNote.CONSTRUCTOR);
    MediaPreview mediaPreview = tgx101PlainName ? null : newMediaPreview(msg.chatId, msg.content);
    ContentPreview contentPreview = ContentPreview.getChatListPreview(tdlib, msg.chatId, msg, true);
    if (tgx101PlainName) {
      boolean voice = msg.content.getConstructor() == TdApi.MessageVoiceNote.CONSTRUCTOR;
      // (user 2026-11-24, the reference's quote): the name with its small icon — a mic, a round camera
      contentPreview = new ContentPreview(voice ? ContentPreview.EMOJI_VOICE : ContentPreview.EMOJI_ROUND_VIDEO, voice ? R.string.ChatContentVoice : R.string.ChatContentRoundVideo);
    } else if (!Td.isEmpty(quote)) {
      contentPreview = new ContentPreview(contentPreview, quote.text);
    } else if (!StringUtils.isEmpty(pollOptionId) && msg.content.getConstructor() == TdApi.MessagePoll.CONSTRUCTOR) {
      TdApi.MessagePoll poll = (TdApi.MessagePoll) msg.content;
      TdApi.PollOption option = null;
      for (TdApi.PollOption pollOption : poll.poll.options) {
        if (pollOption.id.equals(pollOptionId)) {
          option = pollOption;
          break;
        }
      }
      if (option != null) {
        contentPreview = new ContentPreview(ContentPreview.EMOJI_POLL_OPTION, 0, option.text);
      }
    }
    tgx101Forwarder = null;
    if (msg.forwardInfo != null /*&& (parent != null && parent.getMessage().forwardInfo != null)*/) {
      handleOrigin(msg.forwardInfo.origin);
      // who forwarded it, when that is someone else than its author and not a channel's own repost
      if (isMessageComponent() && msg.senderId != null && !msg.isChannelPost && (sender == null || !Td.equalsTo(sender, msg.senderId))) {
        tgx101Forwarder = msg.senderId;
      }
    } else if (msg.importInfo != null) {
      handleOrigin(new TdApi.MessageOriginHiddenUser(msg.importInfo.senderName));
    } else {
      switch (msg.senderId.getConstructor()) {
        case TdApi.MessageSenderUser.CONSTRUCTOR: {
          handleOrigin(new TdApi.MessageOriginUser(((TdApi.MessageSenderUser) msg.senderId).userId));
          break;
        }
        case TdApi.MessageSenderChat.CONSTRUCTOR: {
          handleOrigin(new TdApi.MessageOriginChat(((TdApi.MessageSenderChat) msg.senderId).chatId, tdlib.isFromAnonymousGroupAdmin(msg) ? msg.authorSignature : null));
          break;
        }
        default: {
          Td.assertMessageSender_439d4c9c();
          throw Td.unsupported(msg.senderId);
        }
      }
    }
    String title = computeTitleText(null);
    if (parent != null) {
      UI.execute(parent::onReplyLoaded);
    }
    if (Thread.currentThread() == Background.instance().thread() || forceLocal) {
      this.content = new ContentPreview(translatedText, contentPreview);
      setTitleImpl(title);
      this.mediaPreview = mediaPreview;
      buildLayout();
      invalidate(forceRequestImage || !isMessageComponent() || mediaPreview != null);
    } else {
      setContent(title, contentPreview, mediaPreview, false);
    }
    if (parent != null) {
      UI.execute(() -> parent.updateReactionAvatars(true));
    }
  }

  private void handleOrigin (TdApi.MessageOrigin origin) {
    switch (origin.getConstructor()) {
      case TdApi.MessageOriginUser.CONSTRUCTOR:
        sender = new TdApi.MessageSenderUser(((TdApi.MessageOriginUser) origin).senderUserId);
        senderName = null;
        break;
      case TdApi.MessageOriginChannel.CONSTRUCTOR: {
        TdApi.MessageOriginChannel channel = ((TdApi.MessageOriginChannel) origin);
        sender = new TdApi.MessageSenderChat(channel.chatId);
        senderName = !StringUtils.isEmpty(channel.authorSignature) ? channel.authorSignature : null;
        break;
      }
      case TdApi.MessageOriginChat.CONSTRUCTOR: {
        TdApi.MessageOriginChat chat = (TdApi.MessageOriginChat) origin;
        sender = new TdApi.MessageSenderChat(chat.senderChatId);
        senderName = chat.authorSignature;
        break;
      }
      case TdApi.MessageOriginHiddenUser.CONSTRUCTOR: {
        senderName = ((TdApi.MessageOriginHiddenUser) origin).senderName;
        sender = null;
        break;
      }
      default: {
        Td.assertMessageOrigin_f2224a59();
        throw Td.unsupported(origin);
      }
    }
    accentColor = sender != null ? tdlib.senderAccentColor(sender) : null;
    tgx101SetPattern(sender);
  }

  // TGx101 (user 2026-12-05 «фон для цитат как в офф.», approved mockup): the replied-to author's own background emoji
  // (the one they picked with their name's colour) is strewn over the wash's far side, fading towards the words
  private Text tgx101Pattern;
  private long tgx101PatternEmojiId;
  private int tgx101PatternColor;
  private static final long TGX101_PATTERN_KEY = 100000;
  // (user 2026-12-05 «реакции как в эталоне», measured off its screen): seven scattered over the far part in three
  // rows, a big one by the edge, the rest smaller and fainter inwards, cut by the wash where they reach it —
  // dp from the wash's far edge, dp from its top (so a tall quote keeps them up by the name), size dp, alpha
  public static final float[][] TGX101_PATTERN = {
    {22f, 16f, 16f, .38f}, {23f, 40f, 9f, .30f}, {51f, 25f, 12f, .30f}, {70f, 3.5f, 8f, .26f},
    {75f, 46f, 13f, .24f}, {96f, 22f, 13f, .22f}, {128f, 9f, 13f, .16f}
  };

  private void tgx101SetPattern (@Nullable TdApi.MessageSender sender) {
    long emojiId = 0;
    if (sender != null) {
      if (sender.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR) {
        TdApi.User user = tdlib.cache().user(((TdApi.MessageSenderUser) sender).userId);
        emojiId = user != null ? user.backgroundCustomEmojiId : 0;
      } else if (sender.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR) {
        TdApi.Chat chat = tdlib.chat(((TdApi.MessageSenderChat) sender).chatId);
        emojiId = chat != null ? chat.backgroundCustomEmojiId : 0;
      }
    }
    if (emojiId == tgx101PatternEmojiId) return;
    tgx101PatternEmojiId = emojiId;
    if (emojiId == 0 || !isMessageComponent()) {
      tgx101Pattern = null;
      return;
    }
    String emoji = "\u2B50";
    TdApi.FormattedText text = new TdApi.FormattedText(emoji, new TdApi.TextEntity[] {
      new TdApi.TextEntity(0, emoji.length(), new TdApi.TextEntityTypeCustomEmoji(emojiId))
    });
    TextColorSet colors = new TextColorSet() {
      @Override
      public int defaultTextColor () {
        return tgx101PatternColor;
      }

      @Override
      public long mediaTextComplexColor () {
        return Theme.newComplexColor(false, tgx101PatternColor);
      }
    };
    tgx101Pattern = new Text.Builder(text.text, Screen.dp(100f), getQuoteTextStyleProvider(), colors)
      .singleLine()
      .entities(TextEntity.valueOf(tdlib, text, null), (t, specificMedia) -> {
        if (parent != null && t == tgx101Pattern) parent.invalidateReplyTextMediaReceiver(t, specificMedia);
      })
      .viewProvider(viewProvider)
      .build();
    tgx101Pattern.tgx101SetMediaStill(); // the pattern stands still: an animated emoji played in it forever
  }

  private void tgx101DrawPattern (Canvas c, android.graphics.Path clip, float left, float top, float right, float bottom, boolean rtl, int color, ComplexReceiver receiver) {
    Text pattern = tgx101Pattern;
    if (pattern == null || receiver == null || pattern.getWidth() <= 0) return;
    tgx101PatternColor = color;
    // (user's screenshot 2027-01-01 20:00, stars on red circles in place of their question marks): the author became known
    // after the reply's pictures were asked for, and with the emoji already at hand nothing asked for them again
    if (!pattern.tgx101IsMediaRequested()) pattern.requestMedia(receiver, TGX101_PATTERN_KEY, 1);
    int saved = Views.save(c);
    c.clipPath(clip);
    float own = Math.max(1, pattern.getHeight());
    for (float[] p : TGX101_PATTERN) {
      float size = Screen.dp(p[2]);
      float cx = rtl ? left + Screen.dp(p[0]) : right - Screen.dp(p[0]);
      if (rtl ? cx > right - Screen.dp(40f) : cx < left + Screen.dp(40f)) continue; // a short wash keeps its words clear
      float cy = top + Screen.dp(p[1]);
      float scale = size / own;
      int one = Views.save(c);
      c.translate(cx - pattern.getWidth() * scale / 2f, cy - own * scale / 2f);
      c.scale(scale, scale);
      pattern.draw(c, 0, pattern.getWidth(), 0, 0, null, p[3], receiver);
      Views.restore(c, one);
    }
    Views.restore(c, saved);
    // (vivo and emulator 2026-12-20 08:02, «redraw asked: … gif … key 100000» 30 times a second in a chat at rest): even
    // still, the pattern's emoji was told of every frame of the same emoji played elsewhere and asked the message to
    // redraw each time. Once its picture is there, it asks no more
    for (int i = 0; i < pattern.getMediaCount(); i++) {
      org.thunderdog.challegram.loader.gif.GifReceiver gif = receiver.getGifReceiver(TGX101_PATTERN_KEY + i);
      gif.tgx101SetHeld(!gif.needPlaceholder());
    }
  }

  /** the author's colour made of two or three paints: the line is striped with them, as theirs is */
  // (user 2026-12-05 «делай косые линии, но так, чтобы было равномерно… вверху много цвета, а снизу обрезано»): slanted
  // dashes of one height that fill the line exactly — with three colours it starts and ends with the first one, with two
  // the first starts it at the top and the second ends it at the bottom
  private static final android.graphics.Path tgx101StripePath = new android.graphics.Path(), tgx101StripePart = new android.graphics.Path();

  public static void tgx101DrawStripes (Canvas c, RectF line, int[] colors) {
    int k = colors.length;
    float height = line.height();
    int tail = k == 2 ? 0 : 1;
    int m = Math.max(1, Math.round((height / Screen.dp(5f) - tail) / k));
    int n = m * k + tail;
    float dash = height / n;
    float slant = line.width();
    int saved = Views.save(c);
    android.graphics.Path round = tgx101StripePath;
    round.rewind();
    round.addRoundRect(line, line.width() / 2f, line.width() / 2f, android.graphics.Path.Direction.CW);
    c.clipPath(round);
    android.graphics.Path part = tgx101StripePart;
    for (int i = 0; i < n; i++) {
      float top = line.top + dash * i, bottom = top + dash;
      if (i == 0) top -= slant + 1;
      if (i == n - 1) bottom += slant + 1;
      part.rewind();
      // a border's slant is centred on its place, so the first dash and the last are of one length, mirrored
      part.moveTo(line.left, top + slant / 2f);
      part.lineTo(line.right, top - slant / 2f);
      part.lineTo(line.right, bottom - slant / 2f);
      part.lineTo(line.left, bottom + slant / 2f);
      part.close();
      c.drawPath(part, Paints.fillingPaint(0xff000000 | colors[i % k]));
    }
    Views.restore(c, saved);
  }

  private int[] tgx101LineStripes () {
    if (accentColor == null || !useAccentColor() || isOutBubble()) return null;
    TdApi.AccentColor remote = accentColor.getRemoteAccentColor();
    if (remote == null) return null;
    int[] colors = Theme.isDark() ? remote.darkThemeColors : remote.lightThemeColors;
    return colors != null && colors.length > 1 ? colors : null;
  }

  private boolean useAccentColor () {
    return accentColor != null && BitwiseUtils.hasFlag(flags, FLAG_USE_COLORIZE);
  }

  private void setTitleImpl (CharSequence title) {
    this.title = title != null ? title.toString() : null; // TODO charSequence?
  }

  public void setAllowTouchEvents (boolean allow) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_ALLOW_TOUCH_EVENTS, allow);
  }

  @Override
  public void onResult (TdApi.Object object) {
    if (isDestroyed)
      return;
    switch (object.getConstructor()) {
      case TdApi.Message.CONSTRUCTOR: {
        parseContent((TdApi.Message) object, false);
        break;
      }
      case TdApi.Story.CONSTRUCTOR: {
        parseContent((TdApi.Story) object, false);
        break;
      }
      case TdApi.Error.CONSTRUCTOR: {
        if (retryFunction != null) {
          TdApi.Function<?> function = retryFunction;
          retryFunction = null;
          tdlib.client().send(function, this);
          return;
        }
        this.currentError = (TdApi.Error) object;
        if (!ignoreFailures) {
          String errorTitle = Lang.getString(R.string.Error);
          setContent((sender == null && StringUtils.isEmpty(senderName)) ? errorTitle : computeTitleText(errorTitle), TD.errorCode(object) == 404 ? new ContentPreview(null, R.string.DeletedMessage) : new ContentPreview(null, 0, TD.toErrorString(object), true), null, false);
          currentMessage = null;
        } else {
          setChannelTitle(TD.errorCode(object) == 404 ? Lang.getString(R.string.DeletedMessage) : TD.toErrorString(object));
        }
        break;
      }
      default: {
        throw new UnsupportedOperationException(object.toString());
      }
    }
    flags &= ~FLAG_LOADING;
  }

  private static int lineWidth;
  private static int height;
  private static int paddingLeft;

  private static int mHeight;

  public static int height () {
    tgx101Refresh();
    return mHeight + Screen.dp(10f);
  }

  // TGx101 (user 2026-11-24, screenshot at a big chat text: the quote's text ran past its wash): in a message the quote
  // is as tall as its two lines at the chosen size — 41 dp at the default, more with a bigger text
  private static int tgx101ContentY = -1;
  private static float tgx101SizesFor = -1;

  private static void tgx101Refresh () {
    float title = getTitleStyleProvider(true).getTextSizeInPixels(), quote = getQuoteTextStyleProvider().getTextSizeInPixels();
    float key = title * 1000f + quote;
    if (key == tgx101SizesFor && tgx101ContentY > 0) return;
    tgx101SizesFor = key;
    tgx101ContentY = Math.max(Screen.dp(20f), Math.round(Screen.dp(1f) + title * 1.36f));
    mHeight = Math.max(Screen.dp(41f), Math.round(tgx101ContentY + quote * 1.3f + Screen.dp(4f)));
  }

  public static void reset () {
    initSizes();
  }

  private static void initSizes () {
    lineWidth = Screen.dp(3f);
    paddingLeft = Screen.dp(7f);

    height = Screen.dp(34f);
    mHeight = Screen.dp(41f);
    tgx101SizesFor = -1; // worked out again at the next use
  }

  private volatile boolean isDestroyed;

  @Override
  public void performDestroy () {
    this.cornerDrawable = null;
    this.isDestroyed = true;
  }
}
