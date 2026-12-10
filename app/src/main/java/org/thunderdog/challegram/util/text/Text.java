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
 * File created on 02/05/2015 at 13:00
 */
package org.thunderdog.challegram.util.text;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Build;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.ColorInt;
import androidx.annotation.FloatRange;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;
import androidx.collection.LongSparseArray;
import androidx.collection.SparseArrayCompat;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.DiffMatchPatch;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.emoji.EmojiInfo;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.PorterDuffColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.tool.EmojiBidUtil;
import org.thunderdog.challegram.tool.EmojiBidUtilLegacy;
import org.thunderdog.challegram.tool.EmojiCode;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.EmojiStatusHelper;
import org.thunderdog.challegram.util.text.bidi.BiDiEntity;
import org.thunderdog.challegram.util.text.bidi.BiDiUtils;
import org.thunderdog.challegram.util.text.counter.CounterTextPart;
import org.thunderdog.challegram.util.text.quotes.QuoteBackground;

import java.text.Bidi;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.animator.ListAnimator;
import me.vkryl.android.util.SingleViewProvider;
import me.vkryl.android.util.ViewProvider;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;
import tgx.td.Td;

public class Text implements Runnable, Emoji.CountLimiter, CounterTextPart, ListAnimator.Measurable, Destroyable {
  public static final int FLAG_NO_TRIM = 1;
  public static final int FLAG_ALIGN_CENTER = 1 << 1;
  public static final int FLAG_ALL_BOLD = 1 << 2;
  public static final int FLAG_CUSTOM_LONG_PRESS = 1 << 3;
  public static final int FLAG_CUSTOM_LONG_PRESS_NO_SHARE = 1 << 4;
  public static final int FLAG_ARTICLE = 1 << 5;
  public static final int FLAG_BOUNDS_NOT_STRICT = 1 << 6;
  public static final int FLAG_ADJUST_TO_CURRENT_WIDTH = 1 << 7;
  public static final int FLAG_ALIGN_RIGHT = 1 << 8;
  public static final int FLAG_BIG_EMOJI = 1 << 9; // Used by TextWrapper. TODO: make all detection & size changes inside of this class for better performance.
  public static final int FLAG_ELLIPSIZE_NO_FILL = 1 << 10;
  public static final int FLAG_ELLIPSIZE_MIDDLE = 1 << 11; // TODO
  public static final int FLAG_NEED_CLIP_TEXT_AREA = 1 << 12;
  public static final int FLAG_ELLIPSIZE_NEWLINE = 1 << 13;
  public static final int FLAG_IGNORE_CONTINUOUS_NEWLINES = 1 << 14;
  public static final int FLAG_IGNORE_NEWLINES = 1 << 15;
  public static final int FLAG_ANIMATED_EMOJI = 1 << 16; // TODO
  public static final int FLAG_ALL_CLICKABLE = 1 << 17;
  public static final int FLAG_NO_CLICKABLE = 1 << 18;
  public static final int FLAG_TRIM_END = 1 << 19;
  public static final int FLAG_NO_SPACING = 1 << 20;
  public static final int FLAG_ALWAYS_BREAK = 1 << 21;

  private static final int FLAG_DESTROYED = 1 << 23;
  private static final int FLAG_IN_LONG_PRESS = 1 << 24;
  private static final int FLAG_ABORT_PROCESS = 1 << 25;
  private static final int FLAG_FAKE_BOLD = 1 << 26;
  private static final int FLAG_FULL_RTL = 1 << 27;
  private static final int FLAG_ELLIPSIZED = 1 << 29;
  private static final int FLAG_NEED_BACKGROUND = 1 << 30;
  private static final int FLAG_HAS_SPOILERS = 1 << 31;

  public static final int ENTITY_FLAG_URL = 1;
  public static final int ENTITY_FLAG_USERNAME = 1 << 1;
  public static final int ENTITY_FLAG_HASHTAG = 1 << 2;
  public static final int ENTITY_FLAG_COMMAND = 1 << 3;
  public static final int ENTITY_FLAG_TON_ADDRESS = 1 << 4;

  public static final int ENTITY_FLAGS_EXTERNAL = ENTITY_FLAG_URL;
  public static final int ENTITY_FLAGS_ALL_NO_COMMANDS = ENTITY_FLAGS_EXTERNAL | ENTITY_FLAG_USERNAME | ENTITY_FLAG_HASHTAG | ENTITY_FLAG_TON_ADDRESS;
  public static final int ENTITY_FLAGS_ALL = ENTITY_FLAGS_ALL_NO_COMMANDS | ENTITY_FLAG_COMMAND;
  public static final int ENTITY_FLAGS_NONE = 0;

  public static final int LINE_COUNT_UNLIMITED = -1;

  public interface LineWidthProvider {
    int provideLineWidth (int lineIndex, int y, int defaultMaxWidth, int lineHeight);
  }

  public interface LineMarginProvider {
    int provideLineMargin (int lineIndex, int y, int defaultMaxWidth, int lineHeight);
  }

  public interface ClickListener {
    boolean onClick (View v, Text text, TextPart part, @Nullable TdlibUi.UrlOpenParameters openParameters);
  }

  public interface TextMediaListener {
    void onInvalidateTextMedia (Text text, @Nullable TextMedia specificMedia);
  }

  private int maxWidth, textFlags;

  private final @Nullable LineWidthProvider lineWidthProvider;
  private final @Nullable LineMarginProvider lineMarginProvider;
  private final @Nullable ClickListener clickListener;
  private final @Nullable TextMediaListener textMediaListener;
  private final int maxLineCount;
  private final @NonNull TextStyleProvider textStyleProvider;
  private final @NonNull TextColorSet defaultTextColorSet;
  private final String suffix;
  private final int suffixWidth;

  private static class Background {
    public final Path path;
    public TextColorSet theme;

    public Background (Path path, TextColorSet theme) {
      this.path = path;
      this.theme = theme;
    }
  }

  private class Spoiler implements Destroyable {
    private final int startPartIndex;
    private int partsCount;
    private int offset = -1, length;
    private final Path path = new Path();

    private final BoolAnimator isRevealed = new BoolAnimator(0, new FactorAnimator.Target() {
      @Override
      public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
        if (viewProvider != null) {
          viewProvider.invalidate();
        }
      }
    }, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

    public Spoiler (int startPartIndex) {
      this.startPartIndex = startPartIndex;
    }

    public boolean isClickable () {
      return willDraw();
    }

    public void addPart (TextPart part, int startX, int endX, int endXBottomPadding, boolean center) {
      this.partsCount++;

      TdApi.TextEntity spoiler = part.getSpoiler();
      if (spoiler != null) {// null whitespace between two spoilers
        if (offset == -1) {
          offset = spoiler.offset;
        }
        this.length = (spoiler.offset + spoiler.length) - offset;
      }

      // TODO build proper particles
      int bound = Screen.dp(1f);
      final int radius = Screen.dp(3f);
      final TextPaint paint = getTextPaint(part.getEntity());
      final Paint.FontMetricsInt fm = getFontMetrics(paint.getTextSize());

      int x;
      if (center) {
        int width = getLineWidth(part.getLineIndex());
        int cx = startX + maxWidth / 2;
        x = part.makeX(cx - width / 2, cx + width / 2, 0);
      } else {
        x = part.makeX(startX, endX, endXBottomPadding);
      }
      int y = part.getY();
      float width = part.getWidth();

      RectF highlightRect = Paints.getRectF();
      highlightRect.left = x - bound;
      highlightRect.top = y - bound;
      highlightRect.right = highlightRect.left + width + bound + bound;
      highlightRect.bottom = y + (part.getHeight() == -1 ? fm.descent - fm.ascent : part.getHeight()) + bound;
      highlightRect.offset(0, paint.baselineShift + getPartVerticalOffset(part));
      path.addRoundRect(highlightRect, radius, radius, Path.Direction.CW);
      if (tgx101Bounds.isEmpty()) tgx101Bounds.set(highlightRect); else tgx101Bounds.union(highlightRect);
    }

    private final RectF tgx101Bounds = new RectF();

    public boolean willDraw () {
      return isRevealed.getFloatValue() != 1f;
    }

    public void build () {
      // all parts have been added
      // TODO finish building proper particles
    }

    public void setPressed (boolean isPressed, boolean animated) {
      // TODO move particles faster when pressed
    }

    public void draw (Canvas c, int iconColor) {
      // TGx101 (user 2026-10-28 «скрытый текст — ужас»): drifting dust of the text's colour instead of solid blocks
      if (Tgx101SpoilerDust.draw(c, path, tgx101Bounds, iconColor, 1f - getContentAlpha())) {
        if (viewProvider != null) viewProvider.invalidate();
        return;
      }
      c.drawPath(path, Paints.fillingPaint(ColorUtils.alphaColor(1f - getContentAlpha(), iconColor)));
    }

    public float getContentAlpha () {
      return isRevealed.getFloatValue();
    }

    @Override
    public void performDestroy () {
      isRevealed.cancel();
    }
  }

  private String originalText;
  private ArrayList<TextPart> parts;
  private LongSparseArray<Spoiler> spoilers;
  private LongSparseArray<Background> backgrounds;
  private SparseArrayCompat<Path> pressHighlights;
  private List<int[]> lineSizes;
  private int builtInEmojiCount, customEmojiCount;
  private Map<String, TextMedia> media;
  private @Nullable TextEntity[] entities;

  @Nullable public TextEntity[] getEntities () {
    return entities;
  }

  private int paragraphCount;
  private int currentX, currentY;
  private int currentWidth;

  private TextPart lastPart;
  private int maxPartHeight;

  private boolean needRevealSpoiler (TextPart part) {
    Spoiler spoiler = findSpoiler(part.getSpoiler());
    return spoiler != null && spoiler.isClickable();
  }

  private void revealSpoiler (TextPart part) {
    Spoiler spoiler = findSpoiler(part.getSpoiler());
    if (spoiler != null) {
      spoiler.isRevealed.setValue(true, true);
    }
  }

  public static @Nullable TextEntity[] toEntities (CharSequence text, boolean onlyLinks, Tdlib tdlib, @Nullable TdlibUi.UrlOpenParameters openParameters) {
    TdApi.TextEntity[] entities = TD.toEntities(text, onlyLinks);
    if (entities != null && entities.length > 0) {
      TextEntity[] parsedEntities = new TextEntity[entities.length];
      String in = text.toString();
      for (int i = 0; i < entities.length; i++) {
        parsedEntities[i] = new TextEntityMessage(tdlib, in, entities[i], openParameters);
      }
      return parsedEntities;
    }
    return null;
  }

  public static @Nullable TextEntity[] makeEntities (String in, int linkFlags, @Nullable TextEntity[] entities, Tdlib tdlib, @Nullable TdlibUi.UrlOpenParameters openParameters) {
    if (entities != null && entities.length > 0) {
      return entities;
    } else if (linkFlags != ENTITY_FLAGS_NONE) {
      TdApi.TextEntity[] foundEntities = Td.findEntities(in);
      if (foundEntities != null && foundEntities.length > 0) {
        ArrayList<TextEntity> entitiesList = null;
        int skippedCount = 0;
        for (TdApi.TextEntity entity : foundEntities) {
          if (acceptEntity(entity, linkFlags)) {
            if (entitiesList == null) {
              entitiesList = new ArrayList<>(foundEntities.length - skippedCount);
            }
            entitiesList.add(new TextEntityMessage(tdlib, in, entity, openParameters));
          } else {
            skippedCount++;
          }
        }
        if (entitiesList != null) {
          entities = new TextEntity[entitiesList.size()];
          entitiesList.toArray(entities);
          return entities;
        }
      }
    }
    return null;
  }

  private Text (@NonNull String in, int maxWidth, @NonNull TextStyleProvider textStyleProvider, @NonNull TextColorSet textColorSet, int maxLineCount, @Nullable LineWidthProvider lineWidthProvider, @Nullable LineMarginProvider lineMarginProvider, int textFlags, @Nullable TextEntity[] entities, String suffix, @Nullable ClickListener clickListener, @Nullable TextMediaListener textMediaListener) {
    this.textFlags = textFlags;
    this.maxWidth = maxWidth;
    this.maxLineCount = maxLineCount;
    this.lineWidthProvider = lineWidthProvider;
    this.lineMarginProvider = lineMarginProvider;
    this.clickListener = clickListener;
    this.textMediaListener = textMediaListener;
    this.textStyleProvider = textStyleProvider;
    this.defaultTextColorSet = textColorSet;
    this.entities = entities;
    this.suffix = suffix;
    this.suffixWidth = !StringUtils.isEmpty(suffix) ? (int) U.measureText(this.suffix, getLayoutPaint(null)) : 0;
    set(maxWidth, in);
  }

  public static class Builder {
    private final String in;
    private final int maxWidth;

    private TextStyleProvider provider;
    private TextColorSet theme;

    private int maxLineCount = -1;
    private LineWidthProvider lineWidthProvider;
    private LineMarginProvider lineMarginProvider;
    private int textFlags;
    private TextEntity[] entities;
    private String suffix;
    private ViewProvider viewProvider;
    private ClickListener clickListener;
    private TextMediaListener textMediaListener;
    private Highlight highlight; // TODO highlight text

    public Builder (String in, int maxWidth, @NonNull TextStyleProvider provider, @NonNull TextColorSet theme) {
      if (in == null)
        throw new IllegalArgumentException();
      //noinspection ConstantConditions
      if (provider == null)
        throw new IllegalStateException();
      //noinspection ConstantConditions
      if (theme == null)
        throw new IllegalStateException();
      this.in = in;
      this.maxWidth = maxWidth;
      this.provider = provider;
      this.theme = theme;
    }

    public Builder (FormattedText in, int maxWidth, @NonNull TextStyleProvider provider, @NonNull TextColorSet theme, @Nullable TextMediaListener textMediaListener) {
      this(in.text, maxWidth, provider, theme);
      entities(in.entities, textMediaListener);
    }

    public Builder (Tdlib tdlib, CharSequence in, TdlibUi.UrlOpenParameters urlOpenParameters, int maxWidth, TextStyleProvider provider, @NonNull TextColorSet theme, @Nullable TextMediaListener textMediaListener) {
      this(in.toString(), maxWidth, provider, theme);
      TextEntity[] entities = null;
      TdApi.TextEntity[] telegramEntities = TD.toEntities(in, false);
      if (telegramEntities != null && telegramEntities.length > 0) {
        entities = TextEntity.valueOf(tdlib, in.toString(), telegramEntities, urlOpenParameters);
      }
      if (entities == null) {
        entities = TextEntity.toEntities(in);
      }
      entities(entities, textMediaListener);
    }

    public Builder (Tdlib tdlib, TdApi.FormattedText in, TdlibUi.UrlOpenParameters urlOpenParameters, int maxWidth, TextStyleProvider provider, @NonNull TextColorSet theme, @Nullable TextMediaListener textMediaListener) {
      this(in.text, maxWidth, provider, theme);
      entities(TextEntity.valueOf(tdlib, this.in, in.entities, urlOpenParameters), textMediaListener);
    }

    public Builder styleProvider (@NonNull TextStyleProvider provider) {
      //noinspection ConstantConditions
      if (provider == null)
        throw new IllegalStateException();
      this.provider = provider;
      return this;
    }

    public Builder colorSet (@NonNull TextColorSet colorSet) {
      //noinspection ConstantConditions
      if (colorSet == null)
        throw new IllegalStateException();
      this.theme = colorSet;
      return this;
    }

    public Builder onClick (ClickListener listener) {
      this.clickListener = listener;
      return this;
    }

    public Builder highlight (Highlight highlight) {
      this.highlight = highlight;
      return this;
    }

    public Builder allBold () {
      return allBold(true);
    }

    public Builder allBold (boolean allBold) {
      return textFlags(BitwiseUtils.setFlag(textFlags, Text.FLAG_ALL_BOLD, allBold));
    }

    public Builder noSpacing () {
      return noSpacing(true);
    }

    public Builder noSpacing (boolean noSpacing) {
      return textFlags(BitwiseUtils.setFlag(textFlags, Text.FLAG_NO_SPACING, noSpacing));
    }

    public Builder ignoreNewLines () {
      return ignoreNewLines(true);
    }

    public Builder ignoreNewLines (boolean ignoreNewLines) {
      return textFlags(BitwiseUtils.setFlag(textFlags, Text.FLAG_IGNORE_NEWLINES, ignoreNewLines));
    }

    public Builder ignoreContinuousNewLines () {
      return ignoreContinuousNewLines(true);
    }

    public Builder ignoreContinuousNewLines (boolean ignoreContinousNewLines) {
      return textFlags(BitwiseUtils.setFlag(textFlags, Text.FLAG_IGNORE_CONTINUOUS_NEWLINES, ignoreContinousNewLines));
    }

    public Builder singleLine () {
      return maxLineCount(1);
    }

    public Builder singleLine (boolean isSingleLine) {
      return maxLineCount(isSingleLine ? 1 : -1);
    }

    public Builder clipTextArea () {
      return clipTextArea(true);
    }

    public Builder clipTextArea (boolean clipTextArea) {
      return textFlags(BitwiseUtils.setFlag(textFlags, Text.FLAG_NEED_CLIP_TEXT_AREA, clipTextArea));
    }

    public Builder allClickable () {
      return allClickable(true);
    }

    public Builder allClickable (boolean allClickable) {
      return textFlags(BitwiseUtils.setFlag(textFlags, Text.FLAG_ALL_CLICKABLE, allClickable));
    }

    public Builder noClickable () {
      return noClickable(true);
    }

    public Builder noClickable (boolean noClickable) {
      return textFlags(BitwiseUtils.setFlag(textFlags, Text.FLAG_NO_CLICKABLE, noClickable));
    }

    public Builder maxLineCount (int maxLineCount) {
      this.maxLineCount = maxLineCount;
      return this;
    }

    public Builder lineWidthProvider (LineWidthProvider lineWidthProvider) {
      this.lineWidthProvider = lineWidthProvider;
      return this;
    }

    public Builder lineMarginProvider (LineMarginProvider lineMarginProvider) {
      this.lineMarginProvider = lineMarginProvider;
      return this;
    }

    public Builder textFlags (int textFlags) {
      this.textFlags = textFlags;
      return this;
    }

    public Builder addFlags (int textFlags) {
      return textFlags(this.textFlags | textFlags);
    }

    public Builder suffix (String suffix) {
      this.suffix = suffix;
      return this;
    }

    public Builder entities (TextEntity[] entities, TextMediaListener textMediaListener) {
      this.entities = entities;
      this.textMediaListener = textMediaListener;
      return this;
    }

    public Builder view (View view) {
      return viewProvider(new SingleViewProvider(view));
    }

    public Builder viewProvider (ViewProvider viewProvider) {
      this.viewProvider = viewProvider;
      return this;
    }

    private float tgx101EmojiScale = 1f;

    /** TGx101 (user 2026-11-24, the quote's name as the reference's): emoji the letters' height, a little apart from the word */
    public Builder tgx101SmallEmoji () {
      this.tgx101EmojiScale = .82f;
      return this;
    }

    public Text build () {
      TextEntity[] entities = this.entities;
      if (this.highlight != null) {
        entities = new FormattedText(in, entities).highlight(this.highlight).entities;
      }
      Text text;
      TGX101_PENDING_EMOJI_SCALE.set(tgx101EmojiScale);
      try {
        text = new Text(in, maxWidth, provider, theme, maxLineCount, lineWidthProvider, lineMarginProvider, textFlags, entities, suffix, clickListener, textMediaListener);
      } finally {
        TGX101_PENDING_EMOJI_SCALE.set(1f);
      }
      if (viewProvider != null)
        text.setViewProvider(viewProvider);
      return text;
    }
  }

  public static TdApi.TextEntity[] findEntities (String in, int flags) {
    TdApi.TextEntity[] foundEntities = Td.findEntities(in);
    if (foundEntities != null && foundEntities.length > 0) {
      ArrayList<TdApi.TextEntity> entitiesList = null;
      int skippedCount = 0;
      for (TdApi.TextEntity entity : foundEntities) {
        if (acceptEntity(entity, flags)) {
          if (entitiesList == null) {
            entitiesList = new ArrayList<>(foundEntities.length - skippedCount);
          }
          entitiesList.add(entity);
        } else {
          skippedCount++;
        }
      }
      if (entitiesList != null) {
        TdApi.TextEntity[] result = new TdApi.TextEntity[entitiesList.size()];
        entitiesList.toArray(result);
        return result;
      }
    }
    return null;
  }

  @Override
  public int hashCode() {
    return originalText.hashCode();
  }

  @Override
  public boolean equals (@Nullable Object obj) {
    return obj instanceof Text && ((Text) obj).originalText.equals(this.originalText);
  }

  private static boolean acceptEntity (TdApi.TextEntity entity, int flags) {
    if (flags == ENTITY_FLAGS_ALL) {
      return true;
    }
    switch (entity.type.getConstructor()) {
      case TdApi.TextEntityTypeMention.CONSTRUCTOR:
        return (flags & ENTITY_FLAG_USERNAME) != 0;
      case TdApi.TextEntityTypeBotCommand.CONSTRUCTOR:
        return (flags & ENTITY_FLAG_COMMAND) != 0;
      case TdApi.TextEntityTypeHashtag.CONSTRUCTOR:
      case TdApi.TextEntityTypeCashtag.CONSTRUCTOR:
        return (flags & ENTITY_FLAG_HASHTAG) != 0;
      case TdApi.TextEntityTypeTonAddress.CONSTRUCTOR:
        return (flags & ENTITY_FLAG_TON_ADDRESS) != 0;
      case TdApi.TextEntityTypeEmailAddress.CONSTRUCTOR:
      case TdApi.TextEntityTypePhoneNumber.CONSTRUCTOR:
      case TdApi.TextEntityTypeBankCardNumber.CONSTRUCTOR:
      case TdApi.TextEntityTypeUrl.CONSTRUCTOR:
        return (flags & ENTITY_FLAG_URL) != 0;
      case TdApi.TextEntityTypeMediaTimestamp.CONSTRUCTOR: // TODO
      case TdApi.TextEntityTypeBold.CONSTRUCTOR:
      case TdApi.TextEntityTypeCode.CONSTRUCTOR:
      case TdApi.TextEntityTypeBlockQuote.CONSTRUCTOR:
      case TdApi.TextEntityTypeExpandableBlockQuote.CONSTRUCTOR:
      case TdApi.TextEntityTypeItalic.CONSTRUCTOR:
      case TdApi.TextEntityTypeMentionName.CONSTRUCTOR:
      case TdApi.TextEntityTypePre.CONSTRUCTOR:
      case TdApi.TextEntityTypePreCode.CONSTRUCTOR:
      case TdApi.TextEntityTypeStrikethrough.CONSTRUCTOR:
      case TdApi.TextEntityTypeTextUrl.CONSTRUCTOR:
      case TdApi.TextEntityTypeDateTime.CONSTRUCTOR:
      case TdApi.TextEntityTypeUnderline.CONSTRUCTOR:
      case TdApi.TextEntityTypeCustomEmoji.CONSTRUCTOR:
      case TdApi.TextEntityTypeSpoiler.CONSTRUCTOR:
        break;
      default:
        Td.assertTextEntityType_b8214790();
        throw Td.unsupported(entity.type);
    }
    return false;
  }

  public String getText () {
    return originalText;
  }

  public int getEntityCount () {
    return entities != null ? entities.length : 0;
  }

  public int findAnchorLineIndex (String anchor) {
    if (entities != null && parts != null) {
      for (TextEntity entity : entities) {
        if (entity.hasAnchor(anchor)) {
          int index = entity.getStart();
          for (TextPart part : parts) {
            if (index >= part.getStart() && index < part.getEnd()) {
              return part.getLineIndex();
            }
          }
        }
      }
    }
    return -1;
  }

  public int getTotalEmojiCount () {
    return builtInEmojiCount + customEmojiCount;
  }

  public int getEmojiOnlyCount () {
    final int emojiCount = getTotalEmojiCount();
    return parts == null || emojiCount == 0 || parts.size() > emojiCount ? -1 : emojiCount;
  }

  @Override
  public int getEmojiCount () {
    return builtInEmojiCount;
  }

  public boolean hasBuiltInEmoji () {
    return getEmojiCount() > 0;
  }

  @Override
  public boolean incrementEmojiCount () {
    builtInEmojiCount++;
    return true;
  }

  public void abort () {
    textFlags |= FLAG_ABORT_PROCESS;
  }

  private boolean isAborted () {
    return (textFlags & FLAG_ABORT_PROCESS) != 0;
  }

  public void setTextFlag (int flag, boolean value) {
    setTextFlags(BitwiseUtils.setFlag(textFlags, flag, value));
  }

  public boolean setTextFlags (int flags) {
    if (this.textFlags != flags) {
      this.textFlags = flags;
      return true;
    }
    return false;
  }

  public boolean isEllipsized () {
    return (textFlags & FLAG_ELLIPSIZED) != 0;
  }

  // Getters

  public boolean isEmpty () {
    return StringUtils.isEmpty(originalText);
  }

  public int getMaxWidth () {
    return maxWidth;
  }

  // Entities

  private int entityIndex = -1;
  private int entityStart, entityEnd;
  private boolean entityReleased;

  @Nullable
  private TextEntity findEntity (int start, int end) {
    if (entities == null) {
      return null;
    }

    int startIndex;
    if (entityIndex != -1) {
      if (!(entityReleased && entityEnd == entityStart) && (end <= entityStart || start < entityEnd || (entityEnd == entityStart && start == entityStart))) {
        return (entityReleased = end > entityStart || (entityEnd == entityStart && (start == entityStart || end == entityStart))) ? entities[entityIndex] : null;
      }
      startIndex = entityIndex + 1;
    } else {
      startIndex = 0;
    }

    final int entitiesCount = entities.length;
    for (int entityIndex = startIndex; entityIndex < entitiesCount; entityIndex++) {
      int entityStart = entities[entityIndex].getStart();
      int entityEnd = entities[entityIndex].getEnd();

      if (entityEnd - entityStart == 0 && !entities[entityIndex].isIcon()) // Ignore anchors
        continue;

      if (end <= entityStart || start < entityEnd || (entityEnd == entityStart && start == entityStart)) {
        this.entityIndex = entityIndex;
        this.entityStart = entityStart;
        this.entityEnd = entityEnd;
        return (entityReleased = end > entityStart || (entityEnd == entityStart && (start == entityStart || end == entityStart))) ? entities[entityIndex] : null;
      }

      StringBuilder b = new StringBuilder();
      boolean first = true;
      for (TextEntity entity : entities) {
        if (first) {
          first = false;
        } else {
          b.append('\n');
        }
        b.append("{type: ");
        b.append(entity.getType());
        b.append(", start: ");
        b.append(entity.getStart());
        b.append(", end: ");
        b.append(entity.getEnd());
        b.append(", entity: ");
        b.append(entity.toString());
        b.append("}");
      }
      Log.v("Next entity not found (entities not sorted?), startIndex:%d start:%d, end:%d, entities:\n%s", startIndex, start, end, b.toString());
    }

    return null;
  }

  // Text

  private void reset () {
    bidiClear();
    entityIndex = -1;
    entityStart = entityEnd = 0;
    pressHighlight = null;
    pressedQuote = null;
    builtInEmojiCount = 0;
    customEmojiCount = 0;
    quotes.clear();
    clearMedia();
    maxPartHeight = currentWidth = currentX = currentY = paragraphCount = 0;
    lastPart = null;
    layoutPaint = null;
    layoutPaintEntity = null;
    textFlags &= ~(
      FLAG_FULL_RTL |
      FLAG_ELLIPSIZED |
      FLAG_NEED_BACKGROUND |
      FLAG_HAS_SPOILERS
    );
    if (lineSizes != null) {
      lineSizes.clear();
    }
    clearSpoilers();
  }

  private interface MediaCreator {
    TextMedia onCreateMedia (String keyId, long id);
  }

  private TextMedia newOrExistingMedia (@Nullable String keyId, int start, int end, MediaCreator creator) {
    if (textMediaListener == null)
      throw new IllegalStateException();
    if (media == null)
      media = new LinkedHashMap<>();
    final long nextMediaId = media.size();
    if (keyId == null) {
      keyId = "_" + nextMediaId + "x" + (start != end ? start + ".."  + end : start);
    }
    TextMedia existingMedia = media.get(keyId);
    if (existingMedia != null) {
      return existingMedia;
    }
    TextMedia newMedia = creator.onCreateMedia(keyId, nextMediaId);
    media.put(keyId, newMedia);
    return newMedia;
  }

  private void removeMedia (TextPart part) {
    TextMedia media = part.getMedia();
    if (media != null && media.attachedToParts.remove(part)) {
      if (part.isCustomEmoji()) {
        customEmojiCount--;
      }
    } else if (part.isBuiltInEmoji()) {
      builtInEmojiCount--;
    }
  }

  @UiThread
  public void notifyMediaChanged (@Nullable TextMedia media) {
    if (textMediaListener != null) {
      textMediaListener.onInvalidateTextMedia(this, media);
    }
    if (viewProvider != null) {
      viewProvider.invalidate();
    }
  }

  private void clearSpoilers () {
    if (this.spoilers != null) {
      for (int i = spoilers.size() - 1; i >= 0; i--) {
        Spoiler spoiler = spoilers.valueAt(i);
        if (spoiler != null) {
          spoiler.performDestroy();
        }
      }
      spoilers.clear();
      spoilers = null;
    }
  }

  private Spoiler findSpoiler (TdApi.TextEntity spoilerEntity) {
    if (spoilers == null || spoilerEntity == null) {
      return null;
    }
    for (int i = 0; i < spoilers.size(); i++) {
      Spoiler spoiler = spoilers.valueAt(i);
      if (spoilerEntity.offset >= spoiler.offset && spoilerEntity.offset < spoiler.offset + spoiler.length) {
        return spoiler;
      }
    }
    return null;
  }

  public void set (int maxWidth, String in) {
    set(maxWidth, in, entities);
  }

  public void changeMaxWidth (int maxWidth) {
    changeMaxWidth(maxWidth, false);
  }

  public void changeMaxWidth (int maxWidth, boolean force) {
    if (this.maxWidth != maxWidth || force) {
      set(maxWidth, originalText, entities);
    }
  }

  public void set (int maxWidth, String in, TextEntity[] entities) {
    if (in == null)
      throw new IllegalArgumentException();
    this.maxWidth = maxWidth;
    this.entities = entities;
    try {
      if (Log.isEnabled(Log.TAG_SPEED_TEXT) && Log.checkLogLevel(Log.LEVEL_INFO)) {
        long elapsed = SystemClock.elapsedRealtime();
        setImpl(in);
        int ms = (int) (SystemClock.elapsedRealtime() - elapsed);
        if (ms >= 150) {
          Log.w(Log.TAG_SPEED_TEXT, "Text.set took %dms for %d chars, maxWidth: %d, text:\n%s", ms, in.length(), maxWidth, in);
        } else {
          Log.v(Log.TAG_SPEED_TEXT, "Text.set took %dms for %d chars, maxWidth: %d", ms, in.length(), maxWidth);
        }
      } else {
        setImpl(in);
      }
    } catch (Throwable cause) {
      Log.w(Log.TAG_SPEED_TEXT, "Couldn't parse %d chars for max width: %d, fontSize: %f, text:\n%s", cause, in.length(), maxWidth, Settings.instance().getChatFontSize(), in);
      throw cause;
    }
  }

  private void setImpl (final String in) {
    if (BitwiseUtils.hasFlag(textFlags, FLAG_DESTROYED))
      throw new IllegalStateException();

    reset();

    if ((textFlags & FLAG_ALL_BOLD) != 0 && Text.needFakeBold(in, 0, in.length())) {
      textFlags |= FLAG_FAKE_BOLD;
    } else {
      textFlags &= ~FLAG_FAKE_BOLD;
    }

    originalText = in;

    if (maxWidth <= 0) {
      this.parts = null;
      if (this.pressHighlights != null)
        this.pressHighlights.clear();
      clearSpoilers();
      return;
    }

    final ArrayList<TextPart> out = new ArrayList<>(10);
    final Emoji.Callback emojiCallback = (input, code, info, position, length) -> {
      if (position > emojiStart) {
        processPartSplitty(in, emojiStart, position, out, emojiEntity, false);
      }
      processEmoji(in, position, position + length, info, out, emojiEntity);
      emojiStart = position + length;
      return true;
    };

    bidiProcessTextStart(in);

    try {
      boolean prevIsNewLine = false;
      final int totalLength = in.length();
      for (int index = 0; index < totalLength; ) {
        int indexOfNewLine;
        if (BitwiseUtils.hasFlag(textFlags, Text.FLAG_ALWAYS_BREAK)) {
          indexOfNewLine = indexOfSpaceOrNewLine(in, index);
        } else {
          indexOfNewLine = indexOfParagraphSeparator(in, index); //in.indexOf('\n', index);
        }

        int length = indexOfNewLine == -1 ? totalLength - index : indexOfNewLine - index;

        processLine(in, index, index + length, out, emojiCallback);
        if (length != 0) {
          prevIsNewLine = false;
        }

        index += length;

        if (indexOfNewLine != -1) {
          if (!prevIsNewLine || !BitwiseUtils.hasFlag(textFlags, Text.FLAG_IGNORE_CONTINUOUS_NEWLINES)) {
            if (BitwiseUtils.hasFlag(textFlags, Text.FLAG_IGNORE_NEWLINES)) {
              if (currentX > 0 && !out.isEmpty()) {
                currentX += (int) makeSpaceSize(getLayoutPaint(null));
                if (currentX > getLineMaxWidth(out.get(out.size() - 1).getLineIndex(), currentY)) {
                  newLineOrEllipsis(out, in);
                }
              }
            } else {
              newLineOrEllipsis(out, in);
            }
          }
          prevIsNewLine = true;
          index++;
          // TGx101: Windows line breaks ("\r\n", text pasted from Word / Excel) are one line break, not two
          if (in.charAt(indexOfNewLine) == '\r' && index < totalLength && in.charAt(index) == '\n') {
            index++;
          }
        }
      }
      do {
        TextEntity entity = findEntity(totalLength, totalLength);
        if (entity != null) {
          if (entity.end > totalLength)
            throw new IllegalArgumentException(entity.end + " > " + totalLength);
          processTextOrEmoji(in, totalLength, totalLength, out, emojiCallback, entity);
        } else {
          break;
        }
      } while (true);
      currentWidth = Math.max(currentWidth, currentX);
      if (currentX != 0) {
        addLine(currentX, getCurrentLineHeight());
      }
      currentY += getCurrentLineHeight();
      paragraphCount++;
    } catch (LimitReachedException ignored) { }

    int lineCount = out.isEmpty() ? 1 : out.get(out.size() - 1).getLineIndex() + 1;
    while (getLineCount() < lineCount) {
      addLine(0, getCurrentLineHeight());
    }

    if (!StringUtils.isEmpty(suffix) && !out.isEmpty()) {
      TextPart lastPart = out.get(out.size() - 1);
      int[] lastLineSize = getLineSize(getLineCount() - 1);
      TextPart suffixPart = new TextPart(this, suffix, 0, suffix.length(), lastPart.getLineIndex(), lastPart.getParagraphIndex());
      suffixPart.setBidiEntity(lastPart.getBidiEntity());
      suffixPart.setXY(lastLineSize[0], lastPart.getY());
      suffixPart.setWidth(suffixWidth);
      lastLineSize[0] += suffixWidth;
      currentWidth = Math.max(currentWidth, lastLineSize[0]);
      out.add(suffixPart);
    }

    out.trimToSize();
    this.parts = out;
    if (this.pressHighlights != null)
      this.pressHighlights.clear();
    if (BuildConfig.TGX101_DIAG) tgx101CheckWidths(maxWidth);

    if (BuildConfig.DEBUG && maxLineCount == -1) {
      StringBuilder debug = new StringBuilder();
      for (TextPart part : parts) {
        debug.append(part.getLine(), part.getStart(), part.getEnd());
      }
      LinkedList<DiffMatchPatch.Diff> list = DiffMatchPatch.instance().diff_main(in, debug.toString());
      for (DiffMatchPatch.Diff diff : list) {
        if (!diff.operation.equals(DiffMatchPatch.Operation.EQUAL) && diff.text.trim().length() > 0) {
          UI.showToast("TEXT PARSING PROBABLY FAILED:\n" + diff.operation + ": " + diff.text + "\n" + in, Toast.LENGTH_LONG);
        }
      }
    }

    bidiPartsReorder();
    bidiClear();
    buildQuotes();

    if (BuildConfig.DEBUG) {
      int partCount = parts.size();
      for (int i = 0; i < partCount; i++) {
        getLineWidth(parts.get(i).getLineIndex());
      }
    }
  }

  // TGx101 (user's screenshot 2026-11-10 14:04, a long link sticking out of the bubble): after the layout each line is
  // measured as it will be drawn — a line wider than the room is told with both widths, the font and its first characters
  private static long tgx101WidthLogAt;
  private static int tgx101WidthLogs;

  private void tgx101CheckWidths (int maxWidth) {
    if (parts == null || parts.isEmpty() || maxWidth <= 0 || maxWidth >= Integer.MAX_VALUE / 2) return; // unlimited room: nothing to stick out of
    int lines = parts.get(parts.size() - 1).getLineIndex() + 1;
    for (int line = 0; line < lines; line++) {
      float measured = 0, actual = 0;
      TextPart first = null;
      int count = 0;
      for (TextPart part : parts) {
        if (part.getLineIndex() != line || part.getEnd() <= part.getStart()) continue;
        if (first == null) first = part;
        count++;
        measured = Math.max(measured, part.getX() + part.getWidth());
        TextPaint paint = getTextPaint(part.getEntity());
        actual = Math.max(actual, part.getX() + paint.measureText(part.getLine(), part.getStart(), part.getEnd()));
      }
      if (first == null || actual <= (float) maxWidth + Screen.dp(1f)) continue;
      long now = android.os.SystemClock.uptimeMillis();
      if (now - tgx101WidthLogAt > 60_000) {
        tgx101WidthLogAt = now;
        tgx101WidthLogs = 0;
      }
      if (++tgx101WidthLogs > 6) return;
      TextPaint paint = getTextPaint(first.getEntity());
      String head = first.getLine().substring(first.getStart(), Math.min(first.getEnd(), first.getStart() + 16));
      String extra = ", part width " + Math.round(first.getWidth());
      org.thunderdog.challegram.Tgx101Diag.mark("text: line " + line + " of " + lines + " wider than its room — room " + maxWidth +
        ", counted " + Math.round(measured) + ", drawn " + Math.round(actual) + ", parts " + count + ", size " + paint.getTextSize() +
        ", font " + (paint.getTypeface() != null ? Integer.toHexString(paint.getTypeface().hashCode()) + (paint.getTypeface().isBold() ? " bold" : "") : "default") +
        ", fake bold " + paint.isFakeBoldText() + ", entity " + (first.getEntity() != null ? first.getEntity().getClass().getSimpleName() : "none") +
        ", starts «" + head + "»" + extra);
      return;
    }
  }

  private static int findMoreSpaces (String in, int start) {
    final int length = in.length();
    int c = 0;
    for (int i = start; i < length; ) {
      int codePoint = in.codePointAt(i);
      if (codePoint == '\n' || Character.charCount(codePoint) != 1 || Character.getType(codePoint) != Character.SPACE_SEPARATOR) {
        return c;
      }
      c++;
      i++;
    }
    return c;
  }

  private static int indexOfParagraphSeparator (String in, int start) {
    final int length = in.length();
    for (int index = start; index < length; index++) {
      // All characters of Character.DIRECTIONALITY_PARAGRAPH_SEPARATOR
      final char c = in.charAt(index);
      if (c == '\n' || c == '\r' || (c >= 0x1C && c <= 0x1E) || c == 0x85 || c == 0x2029) {
        return index;
      }
    }
    return -1;
  }

  private static int indexOfSpaceOrNewLine (String in, int start) {
    final int length = in.length();
    for (int index = start; index < length; ) {
      int codePoint = in.codePointAt(index);
      int size = Character.charCount(codePoint);
      if (codePoint == '\n' || codePoint == ' ') {
        return index;
      }
      index += size;
    }
    return -1;
  }

  private static int indexOfSpace (String in, int start) {
    final int length = in.length();
    for (int i = start; i < length; ) {
      int codePoint = in.codePointAt(i);
      int size = Character.charCount(codePoint);
      if (codePoint == '\n') {
        return -1;
      }
      if (size == 1 && Character.getType(codePoint) == Character.SPACE_SEPARATOR) {
        return i;
      }
      i += size;
    }
    return -1;
  }

  private void processLine (String in, int start, int end, ArrayList<TextPart> out, Emoji.Callback emojiCallback) {
    if (start == end) {
      processEntities(in, start, end, out, emojiCallback, false);
      return;
    }

    bidiProcessLineStart(in, start, end);

    boolean first = true;
    boolean lastIsSpace = false;
    int count = 0;
    for (int i = start; i < end; ) {
      int codePoint = in.codePointAt(i);
      int size = Character.charCount(codePoint);
      if (codePoint == '\n' && !BitwiseUtils.hasFlag(textFlags, FLAG_IGNORE_NEWLINES)) {
        break;
      }
      // The only ASCII character of SPACE_SEPARATOR type is space
      boolean isSpace = codePoint < 0x80 ?
        codePoint == ' ' || codePoint == '\n' :
        size == 1 && Character.getType(codePoint) == Character.SPACE_SEPARATOR;
      if (first) {
        first = false;
        lastIsSpace = isSpace;
        count += size;
      } else if (lastIsSpace == isSpace) {
        count += size;
      } else {
        processEntities(in, start, start + count, out, emojiCallback, false);
        start += count;
        count = size;
        lastIsSpace = isSpace;
      }
      i += size;
    }
    processEntities(in, start, start + count, out, emojiCallback, false);
    if (start + count < end) {
      processEntities(in, start + count, end, out, emojiCallback, false);
    }

    bidiProcessLineComplete();
  }

  private int processEntities (String in, int start, int end, ArrayList<TextPart> out, Emoji.Callback emojiCallback, boolean isChild) {
    if (start != end) {
      final int bidiRunEnd = findBidiRunEnd(start);
      if (bidiRunEnd != -1 && bidiRunEnd < end) {
        processEntities(in, start, bidiRunEnd, out, emojiCallback, false);
        processEntities(in, bidiRunEnd, end, out, emojiCallback, false);
        return -1;
      }
    }

    TextEntity entity = findEntity(start, end);
    TextColorSet theme = pickTheme(null, entity);

    if (theme.backgroundId(false) != 0) {
      textFlags |= FLAG_NEED_BACKGROUND;
    }

    if (entity == null) {
      processTextOrEmoji(in, start, end, out, emojiCallback, null);
      return -1;
    }

    if (entity.getSpoiler() != null) {
      textFlags |= FLAG_HAS_SPOILERS;
    }

    int entityStart = Math.max(start, this.entityStart);
    if (entityStart > start) {
      processTextOrEmoji(in, start, entityStart, out, emojiCallback,null);
    }
    if (entityEnd < end) {
      processTextOrEmoji(in, entityStart, entityEnd, out, emojiCallback, entity);
      if (isChild) {
        return entityEnd;
      } else {
        int newStart = entityEnd;
        do {
          newStart = processEntities(in, newStart, end, out, emojiCallback, true);
        } while (newStart != -1 && newStart < end);
      }
    } else {
      processTextOrEmoji(in, entityStart, end, out, emojiCallback, entity);
    }
    return -1;
  }

  // Emoji

  private int emojiStart;
  private int emojiSize;
  private static final ThreadLocal<Float> TGX101_PENDING_EMOJI_SCALE = new ThreadLocal<Float>() { // (withInitial is Android 8+)
    @Override
    protected Float initialValue () {
      return 1f;
    }
  };
  /** below 1: emoji drawn smaller than the line, centred on it, with a small gap before them (Builder.tgx101SmallEmoji) */
  final float tgx101EmojiScale = TGX101_PENDING_EMOJI_SCALE.get();
  int tgx101EmojiGap, tgx101EmojiShift;
  private TextEntity emojiEntity;

  private TextPaint layoutPaint;
  private TextEntity layoutPaintEntity;

  // Paint of entity and size of its emoji, prepared once for each entity of the text,
  // because preparing paint converts units of its text size
  private TextPaint getLayoutPaint (@Nullable TextEntity entity) {
    if (layoutPaint == null || layoutPaintEntity != entity) {
      // TGx101 (user's screenshot 2026-11-10, a long link sticking out of the bubble; the log: counted 1100 px, drawn 1289):
      // the paints are shared by every text of the app and each one sets its own size on them before use. Messages are laid
      // out off the main thread while the main thread draws other texts (sizes 48–52 px) — the layout measured a link at
      // their size, ~15 % smaller. The layout measures with its own copy, its size set from this text's style
      TextPaint shared = getTextPaint(entity);
      TextPaint own = new TextPaint(shared);
      float size = textStyleProvider.getTextSizeInPixels();
      if (entity != null && entity.isSmall()) size *= .75f;
      own.setTextSize(size);
      own.baselineShift = shared.baselineShift;
      layoutPaint = own;
      layoutPaintEntity = entity;
      Paint.FontMetricsInt fontMetricsInt = Paints.getFontMetricsInt(layoutPaint);
      emojiSize = Math.abs(tgx101LineHeight(fontMetricsInt, layoutPaint.getTextSize())) + Screen.dp(2f); // TGx101: as the line, brought to Roboto's
      if (tgx101EmojiScale < 1f) {
        int full = emojiSize;
        emojiSize = Math.round(full * tgx101EmojiScale);
        tgx101EmojiGap = Screen.dp(3f);
        tgx101EmojiShift = (full - emojiSize) / 2;
      }
    }
    return layoutPaint;
  }

  private void processTextOrEmoji (final String in, final int start, final int end, final ArrayList<TextPart> out, final Emoji.Callback emojiCallback, final @Nullable TextEntity entity) {
    getLayoutPaint(entity);

    if (in.endsWith("wtftest")) {
      in.toString();
    }

    if (entity != null && entity.isCustomEmoji()) {
      String emojiCode = in.substring(start, end);
      EmojiInfo info;
      if (!EmojiStatusHelper.EMOJI.equals(emojiCode)) {
        info = Emoji.instance().getEmojiInfo(emojiCode, true);
      } else {
        info = null;
      }
      processEmoji(in, start, end, info, out, entity);
      return;
    }

    if (end - start == 0) {
      if (entity != null && entity.isIcon()) {
        processIcon(in, start, out, entity);
      }
      return;
    }

    emojiStart = start;
    emojiEntity = entity;

    if (mayContainEmoji(in, start, end)) {
      Emoji.instance().replaceEmoji(in, start, end, this, emojiCallback);
    }

    if (emojiStart < end) {
      processPartSplitty(in, emojiStart, end, out, entity, false);
    }
  }

  private void processIcon (String in, int index, ArrayList<TextPart> out, @NonNull TextEntity entity) {
    lastPart = null;

    if (entity.tdlib == null)
      throw new IllegalArgumentException();

    TdApi.RichTextIcon icon = entity.getIcon();

    int iconWidth = Screen.dp(icon.width);
    int iconHeight = Screen.dp(icon.height);

    int maxWidth = getLineMaxWidth(getLineCount(), currentY);

    if (currentX > 0 && currentX + iconWidth > maxWidth) {
      newLineOrEllipsis(out, in);
      maxWidth = getLineMaxWidth(getLineCount(), currentY);
    }
    if (iconWidth > maxWidth) {
      iconHeight *= (float) maxWidth / (float) iconWidth;
      iconWidth = maxWidth;
    }

    TextPart part;

    part = new TextPart(this, in, index, index, getLineCount(), paragraphCount);
    part.setXY(currentX, currentY);
    part.setWidth(iconWidth);
    part.setHeight(iconHeight);
    part.setEntity(entity);
    part.setBidiEntity(getBidiEntity(index));
    part.attachToMedia(newOrExistingMedia(TextMedia.keyForIcon(entity.tdlib, icon), index, index, (keyId, id) ->
      new TextMedia(this, entity.tdlib, keyId, id, icon)
    ));

    out.add(part);

    currentX += iconWidth;
    maxPartHeight = Math.max(iconHeight, maxPartHeight);
  }

  private void processEmoji (String in, int start, int end, @Nullable EmojiInfo info, ArrayList<TextPart> out, @Nullable TextEntity entity) {
    lastPart = null;

    final int maxWidth = getLineMaxWidth(getLineCount(), currentY);
    if (currentX + emojiSize > maxWidth) {
      newLineOrEllipsis(out, in);
    }

    final int quoteFlags = quoteCheckAndMakeNewLines(in, start, end, out, entity);
    quoteShiftCords(quoteFlags);
    TextPart part;

    part = new TextPart(this, in, start, end, getLineCount(), paragraphCount);
    int gap = tgx101EmojiGap > 0 && start > 0 && in.charAt(start - 1) != ' ' ? tgx101EmojiGap : 0; // apart from a word it follows
    currentX += gap;
    part.setXY(currentX, currentY);
    part.setWidth(emojiSize);
    part.setEntity(entity);
    part.setBidiEntity(getBidiEntity(start));
    part.setEmoji(info);
    if (entity != null && entity.tdlib != null && entity.isCustomEmoji()) {
      part.attachToMedia(newOrExistingMedia(TextMedia.keyForEmoji(entity.getCustomEmojiId(), emojiSize), start, end, (keyId, id) ->
        new TextMedia(this, entity.tdlib, keyId, id, emojiSize, entity.getCustomEmojiId())
      ));
    }

    out.add(part);

    currentX += emojiSize;
  }

  // Utils

  // Emoji.replaceEmoji finds emoji only by these characters
  private static boolean mayContainEmoji (String in, int start, int end) {
    for (int i = start; i < end; i++) {
      char c = in.charAt(i);
      if (c == 0x00A9 || c == 0x00AE ||
        (c >= 0x203C && c <= 0x3299) ||
        (c >= 0xD83C && c <= 0xD83E)) {
        return true;
      }
    }
    return false;
  }

  private static boolean hasSpaceSeparators (String in, int start, int end) {
    for (int i = start; i < end;) {
      int codePoint = in.codePointAt(i);
      if (Character.getType(codePoint) == Character.SPACE_SEPARATOR) {
        return true;
      }
      i += Character.charCount(codePoint);
    }
    return false;
  }

  public static boolean isSplitterCodePoint (int codePoint, boolean allowWhitespace) {
    final int codePointType = Character.getType(codePoint);
    return isSplitterCodePointType(codePoint, codePointType, allowWhitespace);
  }

  private static boolean areSplitters (String in, int start, int end, boolean allowWhitespace) {
    if (end - start == 0) {
      return false;
    }

    for (int i = start; i < end; ) {
      int codePoint = in.codePointAt(i);
      if (!isSplitterCodePoint(codePoint, allowWhitespace)) {
        return false;
      }
      i += Character.charCount(codePoint);
    }

    return true;
  }

  public static boolean isSplitterCodePointType (int codePoint, int codePointType, boolean allowWhitespace) {
    return isSplitterCodePointType(codePoint, codePointType, allowWhitespace, null);
  }

  public static boolean isSplitterCodePointType (int codePoint, int codePointType, boolean allowWhitespace, @Nullable char[] special) {
    switch (codePoint) {
      case '\'':
      case '"':
      case '(':
      case '`':
      case '·':
      case '\u00A0': // NO-BREAK SPACE
        return false;
      case '_':
        return true;
    }
    if (codePointType == Character.END_PUNCTUATION || codePointType == Character.OTHER_PUNCTUATION || codePointType == Character.DASH_PUNCTUATION || (allowWhitespace && codePointType == Character.SPACE_SEPARATOR)) {
      return true;
    }
    if (special != null) {
      for (char c : special) {
        if (c == codePoint) {
          return true;
        }
      }
    }
    return false;
  }

  public static boolean needFakeBold (CharSequence in) {
    return !StringUtils.isEmpty(in) && needFakeBold(in, 0, in.length());
  }

  public static boolean needFakeBold (CharSequence in, int start, int end) {
    if (StringUtils.isEmpty(in))
      return false;
    int i = Math.max(0, start);
    end = Math.min(in.length(), end);
    while (i < end) {
      int codePoint = Character.codePointAt(in, i);
      if (needsFakeBold(codePoint)) {
        return true;
      }
      i += Character.charCount(codePoint);
    }
    return false;
  }

  public static boolean needFakeBoldFull (String in, int start, int end) {
    if (end - start <= 0) {
      return false;
    }
    int i = start;
    while (i < end) {
      int codePoint = in.codePointAt(i);
      if (!needsFakeBold(codePoint) ) {
        return false;
      }
      i += Character.charCount(codePoint);
    }
    return false;
  }

  public static boolean needsFakeBold (int codePoint) {
    return needsFill(codePoint) ||
      (codePoint >= 0x0D00 && codePoint <= 0x0D7F /*Malayalam*/) ||
      (codePoint >= 0x0600 && codePoint <= 0x06FF /*Arabic*/) ||
      (codePoint >= 0x0590 && codePoint <= 0x05FF /*Hebrew*/) ||
      (codePoint >= 0xFF00 && codePoint <= 0xFF00 /*Halfwidth and Fullwidth Forms*/);
  }

  public static boolean needsFill (int codePoint) {
    // Logger.v("%c: ideographic: %b, type: %d, code: %16X", (char) codePoint, Character.isIdeographic(codePoint), Character.getType(codePoint), codePoint);
    // http://www.fileformat.info/info/unicode/block/index.htm
    return (
        (codePoint >= 0x3040 && codePoint <= 0x309F /*Hiragana*/) ||
        (codePoint >= 0x30A0 && codePoint <= 0x30FF /*Katakana*/) ||
        (codePoint >= 0x3100 && codePoint <= 0x312F /*Bopomofo*/) ||
        (codePoint >= 0xAC00 && codePoint <= 0xD7AF /*Hangul Syllables*/) ||

        (codePoint >= 0x2E80 && codePoint <= 0x9FFF) ||
        (codePoint >= 0x20000 && codePoint <= 0x2FA1F)

        /*(codePoint >= 0x2E80 && codePoint <= 0x2EFF *//*CJK Radicals Supplement*//*) ||
        (codePoint >= 0x3000 && codePoint <= 0x303F *//*CJK Symbols and Punctuation*//*) ||
        (codePoint >= 0x31C0 && codePoint <= 0x31EF *//*CJK Strokes*//*) ||
        (codePoint >= 0x3200 && codePoint <= 0x32FF *//*Enclosed CJK Letters and Months*//*) ||
        (codePoint >= 0x3300 && codePoint <= 0x33FF *//*CJK Compatibility*//*) ||
        (codePoint >= 0x3400 && codePoint <= 0x4DBF *//*CJK Unified Ideographs Extension A*//*) ||
        (codePoint >= 0x4E00 && codePoint <= 0x9FFF *//*CJK Unified Ideographs*//*) ||
        (codePoint >= 0xF900 && codePoint <= 0xFAFF *//*CJK Compatibility Ideographs*//*) ||
        (codePoint >= 0xFE30 && codePoint <= 0xFE4F *//*CJK Compatibility Forms*//*) || // FIXME maybe
        (codePoint >= 0x20000 && codePoint <= 0x2A6DF *//*CJK Unified Ideographs Extension B*//*) ||
        (codePoint >= 0x2A700 && codePoint <= 0x2B73F *//*CJK Unified Ideographs Extension C*//*) ||
        (codePoint >= 0x2B740 && codePoint <= 0x2B81F *//*CJK Unified Ideographs Extension D*//*) ||
        (codePoint >= 0x2B820 && codePoint <= 0x2CEAF *//*CJK Unified Ideographs Extension E*//*) ||
        (codePoint >= 0x2CEB0 && codePoint <= 0x2EBEF *//*CJK Unified Ideographs Extension F*//*) ||
        (codePoint >= 0x2F800 && codePoint <= 0x2FA1F *//*CJK Compatibility Ideographs Supplement*//*)*/
    );
    // || Character.isIdeographic(codePoint));
  }

  // Processing

  private int processPartSplitty (final String in, final int start, final int end, final ArrayList<TextPart> out, final @Nullable TextEntity entity, boolean isChild) {
    /*final char[] test = new char[] { '[', ']' };
    Logger.v("== debug chars ==");
    for (char c : test) {
      Logger.v("Char %c is %d", c, Character.getType(c));
    }*/

    int nextSplit = -1;

    int searchStart = start;

    // +1 is to avoid commands and username splitting /nexample
    int startCodePoint = in.codePointAt(searchStart);
    if (isSplitterCodePoint(startCodePoint, false)) {
      int codePointSize = Character.charCount(startCodePoint);
      if (searchStart + codePointSize < end) {
        searchStart += codePointSize;
      }
    }

    int nextSplitSearch = -1;

    for (int i = searchStart; i < end; ) {
      // ASCII letters and digits are neither splitters nor need fill
      char c = in.charAt(i);
      if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
        i++;
        continue;
      }
      int codePoint = in.codePointAt(i);
      int charCount = Character.charCount(codePoint);
      int codePointType = Character.getType(codePoint);
      if (isSplitterCodePointType(codePoint, codePointType, true)) {
        if (i == searchStart || i + charCount == end || !isSplitterCodePoint(in.codePointAt(i + charCount), false)) {
          nextSplit = i + charCount;
          nextSplitSearch = nextSplit;
        } else {
          nextSplit = i;
          nextSplitSearch = nextSplit + charCount;
        }
        if (codePointType == Character.SPACE_SEPARATOR) {
          /*if (i == searchStart) {
            int j = i;
            while (j < end - 1) {
              int nextCodePoint = in.codePointAt(j);
              int nextCodePointType = Character.getType(nextCodePoint);
              if (nextCodePointType != Character.SPACE_SEPARATOR) {
                break;
              }
              int nextCharCount = Character.charCount(nextCodePoint);
              nextSplit += nextCharCount;
              j += nextCharCount;
            }
          }*/
          nextSplitSearch = -1;
        }
      } else if (needsFill(codePoint)) {
        nextSplit = i + charCount;
        nextSplitSearch = nextSplit;
      }
      if (nextSplit != -1) {
        int nextCodePoint, nextCodePointType;
        if (nextSplitSearch != -1) {
          while (nextSplitSearch < end && isSplitterCodePointType(codePoint, nextCodePointType = Character.getType(nextCodePoint = in.codePointAt(nextSplitSearch)), true)) {
            int nextCharCount = Character.charCount(nextCodePoint);
            if (nextSplitSearch + nextCharCount <= end) {
              nextSplitSearch += nextCharCount;
              nextSplit = nextSplitSearch;
            } else {
              break;
            }
            if (nextCodePointType == Character.SPACE_SEPARATOR) {
              break;
            }
          }
        }
        break;
      }
      i += charCount;
    }

    if (nextSplit == -1 || nextSplit == end) {
      processPart(in, start, end, out, entity, false, null);
    } else {
      processPart(in, start, nextSplit, out, entity, false, null);
      if (isChild) {
        return nextSplit;
      } else {
        do {
          nextSplit = processPartSplitty(in, nextSplit, end, out, entity, true);
        } while (nextSplit != -1);
      }
    }
    return -1;
  }

  public TextPaint getTextPaint (@Nullable TextEntity entity) {
    boolean forceBold = (textFlags & FLAG_ALL_BOLD) != 0;
    float baselineShift = entity != null ? entity.getBaselineShift() : 0f;
    TextPaint paint;
    if (entity != null) {
      paint = entity.getTextPaint(textStyleProvider, forceBold);
    } else if (forceBold) {
      paint = (textFlags & FLAG_FAKE_BOLD) != 0 ? textStyleProvider.getFakeBoldPaint() : textStyleProvider.getBoldPaint();
    } else {
      paint = textStyleProvider.getTextPaint();
    }
    paint.baselineShift = baselineShift != 0 ? (int) (paint.ascent() * baselineShift) : 0;
    return paint;
  }

  public TextPaint modifyTextPaint (@NonNull TextPaint paint) {
    // paint.setShadowLayer(shadowSize, 0, 0, Color.BLACK);
    return paint;
  }

  private static boolean isMonospace (String in, int start, int end) {
    for (int i = start; i < end; ) {
      int codePoint = in.codePointAt(i);
      int size = Character.charCount(codePoint);
      if (size != 1 || !isMonospace((char) codePoint)) {
        return false;
      }
      i += size;
    }
    return true;
  }

  private static boolean isMonospace (char c) {
    return
      (/*c >= 0x0000 &&*/ c <= 0x007F) ||
        (c >= 0x0080 && c <= 0x00FF) ||
        (c >= 0x0100 && c <= 0x017F) ||
        (c >= 0x0180 && c <= 0x024F) ||

      (c >= 0x0400 && c <= 0x04FF) ||
      (c >= 0x0500 && c <= 0x052F) ||
      (c >= 0x2DE0 && c <= 0x2DFF) || (c >= 0xA640 && c <= 0xA69F) || (c >= 0x1C80 && c <= 0x1C8F) ||

      (c >= 0x0370 && c <= 0x03FF) ||
      (c >= 0x1F00 && c <= 0x1FFF);
    /*0x21,0x23,0x24,0x25,0x26,0x28,0x29,0x2a,0x2b,0x2c,0x2d,0x2e,0x2f,0x30,0x31,0x32,0x33,0x34,0x35,0x36,0x37,0x38,0x39,0x3a,0x3b,0x3c,0x3d,0x3e,0x3f,0x40,0x41,0x42,0x43,0x44,0x45,0x46,0x47,0x48,0x49,0x4a,0x4b,0x4c,0x4d,0x4e,0x4f,0x50,0x51,0x52,0x53,0x54,0x55,0x56,0x57,0x58,0x59,0x5a,0x5b,0x5c,0x5d,0x61,0x62,0x63,0x64,0x65,0x66,0x67,0x68,0x69,0x6a,0x6b,0x6c,0x6d,0x6e,0x6f,0x70,0x71,0x72,0x73,0x74,0x75,0x76,0x77,0x78,0x79,0x7a,0x7b,0x7d,0xa2,0xa3,0xa5,0xa9,0xae,0xc2,0xca,0xd4,0xd7,0xe2,0xea,0xf4,0xf7,0x102,0x103,0x106,0x107,0x10c,0x10d,0x110,0x111,0x160,0x161,0x17d,0x17e,0x1a0,0x1a1,0x1af,0x1b0,0x386,0x388,0x389,0x38a,0x38c,0x38e,0x38f,0x390,0x391,0x392,0x393,0x394,0x395,0x396,0x397,0x398,0x399,0x39a,0x39b,0x39c,0x39d,0x39e,0x39f,0x3a0,0x3a1,0x3a3,0x3a4,0x3a5,0x3a6,0x3a7,0x3a8,0x3a9,0x3ab,0x3ac,0x3ad,0x3ad,0x3af,0x3b0,0x3b1,0x3b2,0x3b3,0x3b4,0x3b5,0x3b6,0x3b7,0x3b8,0x3b9,0x3ba,0x3bb,0x3bc,0x3bd,0x3be,0x3bf,0x3c0,0x3c1,0x3c3,0x3c4,0x3c5,0x3c6,0x3c7,0x3c8,0x3c9,0x3ca,0x3cb,0x3cc,0x3cd,0x401,0x402,0x404,0x405,0x406,0x407,0x408,0x409,0x40a,0x40b,0x40e,0x40f,0x410,0x411,0x412,0x413,0x414,0x415,0x416,0x417,0x418,0x419,0x41a,0x41b,0x41c,0x41d,0x41e,0x41f,0x420,0x421,0x422,0x423,0x424,0x425,0x426,0x427,0x428,0x429,0x42a,0x42b,0x42c,0x42d,0x42e,0x42f,0x430,0x431,0x432,0x433,0x434,0x435,0x436,0x437,0x438,0x439,0x43a,0x43b,0x43c,0x43d,0x43e,0x43f,0x440,0x441,0x442,0x443,0x444,0x445,0x446,0x447,0x448,0x449,0x44a,0x44b,0x44c,0x44d,0x44e,0x44f,0x451,0x452,0x454,0x455,0x456,0x457,0x458,0x459,0x45a,0x45b,0x45e,0x45f,0x490,0x491,0x2018,0x2019,0x201c,0x201d,0x20ac*/
  }

  private static boolean tgx101AllPlainSpaces (String in, int start, int end) {
    for (int i = start; i < end; i++) {
      if (in.charAt(i) != ' ') return false;
    }
    return end > start;
  }

  private int processPart (final String in, final int start, int end, ArrayList<TextPart> out, @Nullable TextEntity entity, boolean isChild, float[] childWidth) {
    /*if (!allowNewLine()) {
      return;
    }*/
    if (start == end) {
      return -1;
    }

    int futureEnd = -1;
    float futureWidth;

    final Paint paint = getLayoutPaint(entity);
    final float spaceSize = makeSpaceSize(paint);
    // TODO optimize https://fonts.google.com/specimen/Roboto+Mono
    final boolean isMonospace = false; // (entity != null && entity.isMonospace());
    final boolean isFullyMonospace = isMonospace && isMonospace(in, start, end);
    final @BiDiEntity int bidiEntity = getBidiEntity(start);
    // final float monospaceSize = spaceSize;

    float fullWidth;
    if (isFullyMonospace) {
      fullWidth = in.codePointCount(start, end) * spaceSize;
    } else {
      int spaceCount = 0;
      for (int i = start; i < end; i++) {
        int codePoint = in.codePointAt(i);
        if (codePoint != ' ') {
          break;
        } else {
          spaceCount++;
        }
      }
      if ((end - start) == spaceCount) {
        fullWidth = spaceSize * spaceCount;
      } else if (isChild && childWidth[0] > getLineMaxWidth(getLineCount(), this.currentY)) {
        // Rest of a word that is split by characters again only needs an estimate.
        // Widths of characters measured one by one don't add up to the width of the word
        // because of kerning, so the last rest is measured, or next parts overlap its end
        fullWidth = childWidth[0];
      } else {
        fullWidth = BiDiUtils.measureTextRun(bidiEntity, in, start, end, paint);
      }
    }
    futureWidth = fullWidth;

    // Log.i("measureText width: %d %d..%d length:%d text: \"%s\"", (int) fullWidth, start, end, end - start, in.substring(start, end));
    // boolean isDirty = false;

    float width;
    if (in.charAt(end - 1) == ' ') {
      width = fullWidth - spaceSize;
    } else {
      width = fullWidth;
    }
    final int maxWidth = getLineMaxWidth(getLineCount(), this.currentY);

    // TGx101: a run of plain spaces that doesn't fit hangs at the end of the line (like Android's StaticLayout and the
    // official app): it fills the line and the next word starts on the next one — text "aligned" with hundreds of
    // spaces no longer turns into several empty lines
    if (!isChild && !isFullyMonospace && fullWidth > maxWidth - currentX && tgx101AllPlainSpaces(in, start, end)) {
      currentX = Math.max(currentX, maxWidth);
      return -1;
    }

    if (width > maxWidth) {
      int currentEnd;

      // TGx101 (user's screenshot 2026-10-12 20:41 «Усо / в / ершенствовуй»): a word longer than a whole line used to
      // glue its head to the end of the current line and then broke after a single letter. Like Android's own layout,
      // such a word starts on a new line and fills it to the end; only the rest goes further
      if (currentX > 0 && !isChild && !isFullyMonospace && maxLineCount == -1) {
        newLineOrEllipsis(out, in, start, end, entity);
      }

      float availWidth = maxWidth - currentX;
      float totalWidth = 0;
      boolean done = false;
      int lastCodePoint = 0;
      float lastCodePointWidth = -1;

      for (currentEnd = start; currentEnd < end && !done; ) {
        int codePoint = in.codePointAt(currentEnd);
        int charCount = Character.charCount(codePoint);

        if (currentEnd + charCount > end) {
          break;
        }

        if (currentEnd + charCount < end && !isSplitterCodePoint(codePoint, true)) {
          boolean lookupSplitters = true; // Character.getType(codePoint) != Character.START_PUNCTUATION;

          int codePointCount = 0;

          int nextCodePoint;

          while (isSplitterCodePoint(nextCodePoint = in.codePointAt(currentEnd + charCount), false) == lookupSplitters && codePointCount < 5) {
            int nextCharCount = Character.charCount(nextCodePoint);
            if (currentEnd + charCount + nextCharCount < end) {
              charCount += nextCharCount;
              codePointCount++;
            } else {
              break;
            }
          }
        }

        int newEnd = Math.min(end, currentEnd + charCount);
        float charWidth;
        if (isFullyMonospace || (isMonospace && isMonospace(in, currentEnd, newEnd))) {
          charWidth = in.codePointCount(currentEnd, newEnd) * spaceSize;
        } else if (newEnd - currentEnd == 1 && lastCodePointWidth != -1 && lastCodePoint == codePoint) {
          charWidth = lastCodePointWidth;
        } else {
          charWidth = BiDiUtils.measureTextRun(bidiEntity, in, currentEnd, newEnd, paint); //    U.measureText(in, currentEnd, newEnd, paint);
          if (newEnd - currentEnd == 1) {
            lastCodePoint = codePoint;
            lastCodePointWidth = charWidth;
          }

        }
        if (availWidth - charWidth < 0) {
          if (currentX > 0 && currentEnd == start && availWidth + currentX - charWidth >= 0) {
            // TGx101: the rest of a long word goes to a new line and keeps filling it (it stopped after one letter)
            newLineOrEllipsis(out, in, start, end, entity);
            availWidth = maxWidth;
          } else {
            break;
          }
        }

        currentEnd += charCount;
        availWidth -= charWidth;
        totalWidth += charWidth;
      }

      if (currentEnd == start) {
        Log.w("No space to fit even a single char/surrogate pair");
        return -1;
      }

      futureEnd = end;
      futureWidth -= totalWidth;
      fullWidth = totalWidth;
      end = currentEnd;
      if (in.charAt(end - 1) == ' ') {
        width = fullWidth - spaceSize;
      } else {
        width = fullWidth;
      }
    }

    float forcedWidth = -1;

    if (currentX + width > maxWidth || (currentX > 0 && ((entity != null && entity.isFullWidth() && lastPart != null && !lastPart.isSameEntity(entity)) || (lastPart != null && lastPart.getEntity() != null && lastPart.getEntity().isFullWidth() && !lastPart.isSameEntity(entity))) )) {
      boolean movedLastLine = false;

      float firstCodePointWidth;
      if ((textFlags & FLAG_BOUNDS_NOT_STRICT) != 0 && in.codePointCount(start, end) == 2 && currentX + (firstCodePointWidth = U.measureText(in, start, start + 1, paint)) <= maxWidth) {
        int firstCodePoint = in.codePointAt(start);
        int secondCodePoint = in.codePointAt(start + Character.charCount(firstCodePoint));

        if (!isSplitterCodePoint(firstCodePoint, true) && isSplitterCodePoint(secondCodePoint, true)) { // FIXME probably secondCodePoint one shouldn't be Character.SPACE_SEPARATOR
          forcedWidth = firstCodePointWidth;
        }
      }

      if (forcedWidth == -1) {
        if (lastPart != null) {
          // This is needed for cases like "<b>photos</b>, <b>videos</b>." to not put line-break before comma.
          if (lastPart.getX() != 0 && !lastPart.isSameEntity(entity) && (currentX - lastPart.getX() + width <= maxWidth) && isSplitterCodePoint(in.codePointAt(start), false) && !isSplitterCodePoint(in.codePointAt(lastPart.getEnd() - 1), true) && !hasSpaceSeparators(in, lastPart.getStart(), lastPart.getEnd())) {
            movedLastLine = moveToNextLine(lastPart);
          }
        }
        if (!movedLastLine) {
          newLineOrEllipsis(out, in, start, end, entity);
        }
      }
    }

    final int quoteFlags = quoteCheckAndMakeNewLines(in, start, end, out, entity);

    if (lastPart != null && (!lastPart.isSameEntity(entity) || start < lastPart.getEnd() || findNewLines(in, lastPart.getEnd(), start))) {
      lastPart = null;
    }

    if (lastPart == null || lastPart.getEntity() != entity || lastPart.getBidiEntity() != bidiEntity) {
      TextPart part;

      quoteShiftCords(quoteFlags);
      part = new TextPart(this, in, start, end, getLineCount(), paragraphCount);
      part.setXY(currentX, currentY);
      part.setWidth(fullWidth);
      part.setEntity(entity);
      part.setBidiEntity(bidiEntity);

      lastPart = part;

      out.add(part);
    } else {
      lastPart.setEnd(end);
      lastPart.setWidth(lastPart.getWidth() + fullWidth);
    }

    currentX += fullWidth;

    if (futureEnd != -1) {
      if (isChild) {
        childWidth[0] -= fullWidth;
        return end;
      } else {
        childWidth = new float[1];
        childWidth[0] = futureWidth;
        do {
          end = processPart(in, end, futureEnd, out, entity, true, childWidth);
        } while (end != -1);
      }
    }
    return -1;
  }

  private static boolean findNewLines (String in, int start, int end) {
    for (int i = start; i < end; ) {
      int codePoint = in.codePointAt(i);
      if (codePoint == '\n')
        return true;
      i += Character.charCount(codePoint);
    }
    return false;
  }

  private void addLine (int width, int height) {
    if (lineSizes == null) {
      lineSizes = new ArrayList<>();
    }
    lineSizes.add(new int[] {width, height});
    if (width == 0) {
      paragraphCount++;
    }
  }

  private boolean moveToNextLine (TextPart part) {
    if (maxLineCount != -1 && getLineCount() + 1 >= maxLineCount) {
      return false;
    }
    currentX = part.getX();
    int lineHeight = getCurrentLineHeight();
    int prevMaxPartHeight = maxPartHeight;
    addLine(currentX, lineHeight);
    currentWidth = Math.max(currentWidth, currentX);
    currentX = (int) part.getWidth();
    currentY += lineHeight;
    maxPartHeight = 0;
    
    if (part.getQuoteEntityId() != -1) {
      final var x = Screen.dp(QuoteBackground.QUOTE_LEFT_PADDING + QuoteBackground.QUOTE_RIGHT_PADDING);
      part.setXY(x, currentY);
      currentX += x;
    } else {
      part.setXY(0, currentY);
    }

    part.setLineIndex(getLineCount(), paragraphCount);
    ensureLineCount(lineHeight, prevMaxPartHeight);
    return true;
  }

  private void newLineOrEllipsis (List<TextPart> out, @NonNull String in) {
    newLineOrEllipsis(out, in, 0, 0, null);   // ?
  }

  private int getCurrentLineHeight () {
    return Math.max(maxPartHeight, getLineHeight());
  }

  private void newLineOrEllipsis (List<TextPart> out, @NonNull String in, final int start, final int end, TextEntity entity) {
    int lineHeight = getCurrentLineHeight();
    int prevMaxPartHeight = maxPartHeight;
    addLine(currentX, lineHeight);
    lastPart = null;
    maxPartHeight = 0;
    currentWidth = Math.max(currentWidth, currentX);
    currentX = 0;
    currentY += lineHeight;
    try {
      ensureLineCount(lineHeight, prevMaxPartHeight);
    } catch (LimitReachedException e) {
      textFlags |= FLAG_ELLIPSIZED;
      if (out.isEmpty())
        throw e;

      @BiDiEntity int bidiEntity = getBidiEntity(start);
      final String defaultEllipsis = Strings.ELLIPSIS;
      TextPart lastPart = out.get(out.size() - 1);
      int currentX = getLineWidth(getLineCount() - 1);
      int lineMaxWidth = getLineMaxWidth(getLineCount() - 1, currentY);
      boolean hasEllipsizedPart = false;
      String ellipsis = defaultEllipsis;
      if (!StringUtils.isEmpty(in) && end > start && !BitwiseUtils.hasFlag(this.textFlags, FLAG_ELLIPSIZE_NO_FILL)) {
        int ellipsisMaxWidth = lineMaxWidth - currentX;
        String ellipsized = TextUtils.ellipsize(
          in.substring(start, end).replace('\n', ' '),
          getLayoutPaint(entity),
          ellipsisMaxWidth,
          TextUtils.TruncateAt.END
        ).toString();
        hasEllipsizedPart = !StringUtils.isEmpty(ellipsized);
        if (hasEllipsizedPart) {
          ellipsis = ellipsized;
        }
      }

      float ellipsisWidth = BiDiUtils.measureTextRun(bidiEntity, ellipsis, getLayoutPaint(entity));
      if (!BiDiUtils.isValid(bidiEntity)) {
        bidiEntity = lastPart.getBidiEntity();
      }
      boolean addLine = false;
      if (currentX + ellipsisWidth <= lineMaxWidth || (addLine = (textFlags & Text.FLAG_ELLIPSIZE_NEWLINE) != 0 && getLineCount() == maxLineCount - 1)) {
        // Easy path: just add ellipsis
        int lineIndex = lastPart.getLineIndex();
        int paragraphIndex = lastPart.getParagraphIndex();
        if (addLine) {
          this.currentX = currentX = 0;
          this.currentY += lineHeight;
          addLine(0, getCurrentLineHeight());
          lineIndex++;
        }

        final float defaultEllipsisWidth = U.measureText(defaultEllipsis, getLayoutPaint(entity));
        if (hasEllipsizedPart && !StringUtils.equalsOrBothEmpty(ellipsis, defaultEllipsis) && ellipsis.length() > defaultEllipsis.length()) {
          TextPart ellipsisPart = new TextPart(this, ellipsis, 0, ellipsis.length() - defaultEllipsis.length(), lineIndex, paragraphIndex);
          ellipsisPart.setXY(currentX, currentY);
          ellipsisPart.setWidth(ellipsisWidth - defaultEllipsisWidth);
          ellipsisPart.setEntity(entity);
          ellipsisPart.setBidiEntity(bidiEntity);
          out.add(ellipsisPart);
          currentX += ellipsisWidth - defaultEllipsisWidth;
        }

        final int bidiParagraphLevel = BiDiUtils.isParagraphRtl(bidiEntity) ? 1 : 0;
        final @BiDiEntity int bidiEntityForEllipsis = BiDiUtils.isValid(bidiEntity) ? BiDiUtils.create(bidiParagraphLevel, bidiParagraphLevel, BiDiUtils.getIndex(bidiEntity)) : bidiEntity;
        TextPart defaultEllipsisPart = new TextPart(this, defaultEllipsis, 0, defaultEllipsis.length(), lineIndex, paragraphIndex);
        defaultEllipsisPart.setXY(currentX, currentY);
        defaultEllipsisPart.setWidth(defaultEllipsisWidth);
        defaultEllipsisPart.setEntity(entity);
        defaultEllipsisPart.setBidiEntity(bidiEntityForEllipsis);
        out.add(defaultEllipsisPart);
        currentX += defaultEllipsisWidth;
      } else {
        // Hard path: find enough place for ellipsis and place it there
        final int requiredLineIndex = lastPart.getLineIndex();
        final int minEnd = lastPart.getEnd();
        final float defaultEllipsisWidth = U.measureText(defaultEllipsis, getLayoutPaint(null));

        boolean done = false;
        do {
          currentX = lastPart.getX();
          final int bidiParagraphLevel = BiDiUtils.isParagraphRtl(lastPart.getBidiEntity()) ? 1 : 0;
          final @BiDiEntity int bidiEntityForEllipsis = BiDiUtils.create(bidiParagraphLevel, bidiParagraphLevel, BiDiUtils.getIndex(lastPart.getBidiEntity()));
          if (lastPart.isStaticElement()) {
            // Easy path: just replace first found media with ellipsis

            boolean changedEllipsis = false;
            if (!ellipsis.equals(defaultEllipsis)) {
              ellipsis = defaultEllipsis;
              changedEllipsis = true;
            }
            ellipsisWidth = changedEllipsis || !lastPart.isSameEntity(entity) ? U.measureText(ellipsis, getLayoutPaint(lastPart.getEntity())) : ellipsisWidth;

            TextPart ellipsisPart = new TextPart(this, ellipsis, 0, ellipsis.length(), lastPart.getLineIndex(), lastPart.getParagraphIndex());
            ellipsisPart.setXY(currentX, currentY);
            ellipsisPart.setWidth(ellipsisWidth);
            ellipsisPart.setEntity(lastPart.getEntity());
            ellipsisPart.setBidiEntity(bidiEntityForEllipsis);
            out.set(out.size() - 1, ellipsisPart);
            currentX += ellipsisPart.getWidth();

            removeMedia(lastPart);

            done = true;
            break;
          }

          if (currentX + defaultEllipsisWidth <= lineMaxWidth) {
            final int ellipsisMaxWidth = lineMaxWidth - lastPart.getX();
            final TextPaint paint = getLayoutPaint(lastPart.getEntity());
            int subEnd = end > start ? Math.max(end, minEnd) : minEnd;
            ellipsis = TextUtils.ellipsize(in.substring(lastPart.getStart(), subEnd).replace('\n', ' '), paint, ellipsisMaxWidth - defaultEllipsisWidth, TextUtils.TruncateAt.END).toString();
            if (!StringUtils.isEmpty(ellipsis)) {
              if (!ellipsis.endsWith(defaultEllipsis)) {
                ellipsis += defaultEllipsis;
              }
              ellipsisWidth = BiDiUtils.measureTextRun(lastPart.getBidiEntity(), ellipsis, paint);
              final float defaultEllipsisWidth2 = U.measureText(defaultEllipsis, paint);
              if (currentX + ellipsisWidth <= lineMaxWidth) {
                lastPart.setLine(ellipsis, 0, ellipsis.length() - defaultEllipsis.length());
                lastPart.setWidth(ellipsisWidth - defaultEllipsisWidth2);
                currentX += (int) (ellipsisWidth - defaultEllipsisWidth2);

                TextPart defaultEllipsisPart = new TextPart(this, defaultEllipsis, 0, defaultEllipsis.length(), lastPart.getLineIndex(), lastPart.getParagraphIndex());
                defaultEllipsisPart.setXY(currentX, lastPart.getY());
                defaultEllipsisPart.setWidth(defaultEllipsisWidth2);
                defaultEllipsisPart.setEntity(entity);
                defaultEllipsisPart.setBidiEntity(bidiEntityForEllipsis);
                out.add(defaultEllipsisPart);
                currentX += (int) defaultEllipsisWidth2;

                done = true;
                break;
              }
            }
          }

          out.remove(out.size() - 1);
          removeMedia(lastPart);
          if (out.isEmpty())
            break;
          lastPart = out.get(out.size() - 1);
          if (lastPart.getLineIndex() != requiredLineIndex) {
            /*lineWidths.set(lineWidths.size() - 1, 0);
            ensureLineCount(true);
            requiredLineIndex = lastPart.getLineIndex();*/
            break;
          }
        } while (!out.isEmpty());
        if (!done) {
          currentX = 0;
          // Well, we have not found space enough to fit at least one character
          out.clear();
        }
      }
      int lastLineIndex = getLineCount() - 1;
      int[] prevSize = getLineSize(lastLineIndex);
      int prevWidth = prevSize[0];
      prevSize[0] = currentX;
      maxPartHeight = 0;
      for (int i = out.size() - 1; i >= 0; i--) {
        TextPart part = out.get(i);
        if (part.getLineIndex() != lastLineIndex)
          break;
        maxPartHeight = Math.max(part.getHeight(), maxPartHeight);
      }
      prevSize[1] = getCurrentLineHeight();
      if (currentX > prevWidth) {
        currentWidth = Math.max(currentWidth, currentX);
      } else if (currentX < prevWidth) {
        currentWidth = 0;
        for (int i = 0; i < getLineCount(); i++) {
          currentWidth = Math.max(getLineWidth(i), currentWidth);
        }
      }
      currentY += getCurrentLineHeight();
      throw e;
    }
  }

  public static class LimitReachedException extends IllegalStateException { }

  private void ensureLineCount (int lastLineHeight, int prevMaxPartHeight) {
    if (maxLineCount != -1 && getLineCount() >= maxLineCount) {
      currentY -= lastLineHeight;
      maxPartHeight = prevMaxPartHeight;
      while (!lineSizes.isEmpty() && (getLineCount() > maxLineCount || (getLineCount() > 1 && getLineWidth(getLineCount() - 1) == 0))) {
        lineSizes.remove(getLineCount() - 1);
        int lineHeight = getLineHeight(getLineCount() - 1);
        currentY -= lineHeight;
        maxPartHeight = lineHeight;
      }
      lastPart = null;
      throw new LimitReachedException();
    }
  }

  @Override
  public int getWidth () {
    return currentWidth;
  }

  public int getLineWidth (int lineIndex) {
    return getLineSize(lineIndex)[0];
  }

  public int getLineHeight (int lineIndex) {
    return getLineSize(lineIndex)[1];
  }

  private int[] getLineSize (int lineIndex) {
    if (lineIndex < 0 || lineIndex >= getLineCount())
      throw new IllegalArgumentException("lineIndex == " + lineIndex);
    return lineSizes.get(lineIndex);
  }

  public int getLineMaxWidth (int lineIndex, int y) {
    if (lineIndex == -1)
      throw new IllegalArgumentException("lineIndex == -1");
    return (lineWidthProvider != null ? lineWidthProvider.provideLineWidth(lineIndex, y, maxWidth, getLineHeight()) : maxWidth - getLineStartMargin(lineIndex, y)) - suffixWidth;
  }

  public int getLineStartMargin (int lineIndex, int y) {
    if (lineIndex == -1)
      throw new IllegalArgumentException("lineIndex == -1");
    return lineMarginProvider != null ? lineMarginProvider.provideLineMargin(lineIndex, y, maxWidth, getLineHeight()) : 0;
  }

  public int getLastLineWidth () {
    // TGx101 (user 2026-12-10 «время наезжает на цитату»): a text ending in a quote — the time goes on a row of its own under
    // it, as in the reference, not over the quote's last (or, folded, hidden) line
    if (!quotes.isEmpty() && parts != null && !parts.isEmpty() && quotes.get(quotes.size() - 1).partEnd >= parts.size()) {
      return Math.max(currentX, maxWidth);
    }
    return currentX;
  }

  public boolean getLastLineIsRtl () {
    return (parts != null && !parts.isEmpty() && parts.get(parts.size() - 1).isRtl()) || alignRight();
  }

  public boolean isFullyRtl () {
    return (textFlags & FLAG_FULL_RTL) != 0;
  }

  @Override
  public int getHeight () {
    return currentY;
  }

  public int getLineCenterY () {
    return getLineHeight(false) / 2 + (parts.isEmpty() ? 0 : getPartVerticalOffset(parts.get(0)));
  }

  public int getNextLineHeight () {
    if (parts.isEmpty())
      return 0;
    TextPart lastPart = parts.get(parts.size() - 1);
    return lastPart.getY() + getLineHeight(lastPart.getLineIndex());
  }

  public boolean alignRight () {
    return (textFlags & FLAG_ALIGN_RIGHT) != 0;
  }

  public int getLineCount () {
    return lineSizes != null ? lineSizes.size() : 0;
  }

  public int getMaxLineCount () {
    return maxLineCount;
  }

  private float mTmpTextSizePx = -1;
  private final Paint.FontMetricsInt fm = new Paint.FontMetricsInt();

  public int getLineHeight () {
    return getLineHeight(true);
  }

  /** TGx101 (user 2026-10-08 19:56 «при переходе на цитату подсвечивать только слова, как в официальном»): where the
   *  characters [from, to) of this text were drawn the last time, one rect per text part, in view coordinates */
  public void tgx101RangeRects (int from, int to, java.util.List<android.graphics.RectF> out) {
    if (parts == null || from >= to) return;
    for (TextPart part : parts) {
      if (part.getLine() != originalText && (originalText == null || !originalText.equals(part.getLine()))) continue;
      int s = Math.max(from, part.getStart()), e = Math.min(to, part.getEnd());
      if (s >= e) continue;
      TextPaint paint = getTextPaint(part.getEntity());
      String line = part.getLine();
      float before = s > part.getStart() ? U.measureText(line, part.getStart(), s, paint) : 0f;
      float width = U.measureText(line, s, e, paint);
      float x = part.makeX(lastStartX, lastEndX, lastEndXBottomPadding);
      if (part.isRtl()) x += part.getWidth() - before - width; else x += before;
      float top = lastStartY + part.getY();
      out.add(new android.graphics.RectF(x, top, x + width, top + getLineHeight(part.getLineIndex())));
    }
  }

  public void toRect (Rect outRect) {
    outRect.set(lastStartX, lastStartY, lastStartX + getWidth(), lastStartY + getHeight());
  }

  public void locatePart (Rect outRect, TextPart part) {
    locatePart(outRect, part, TextEntity.COMPARE_MODE_NORMAL);
  }

  public void locatePart (Rect outRect, TextPart touchPart, int compareMode) {
    if (isDestroyed()) {
      return;
    }
    outRect.set(
      0,
      touchPart.getY(),
      getLineWidth(touchPart.getLineIndex()),
      touchPart.getY() + getLineHeight(touchPart.getLineIndex())
    );
    if (getEntityCount() > 0) {
      outRect.left = touchPart.getX();
      outRect.right = touchPart.getX() + (int) touchPart.getWidth();
    }

    TextEntity entity = touchPart.getEntity();
    if (entity != null) {
      final int lineIndex = touchPart.getLineIndex();
      final int lineWidth = getLineWidth(lineIndex);
      final boolean center = BitwiseUtils.hasFlag(textFlags, FLAG_ALIGN_CENTER);

      int i = parts.indexOf(touchPart);
      if (i != -1) {
        int start = i;
        while (start > 0 && parts.get(start - 1).getLineIndex() == lineIndex && TextEntity.equals(entity, parts.get(start - 1).getEntity(), compareMode, originalText)) {
          start--;
        }
        int end = i;
        while (end + 1 < parts.size() && parts.get(end + 1).getLineIndex() == lineIndex && TextEntity.equals(entity, parts.get(end + 1).getEntity(), compareMode, originalText)) {
          end++;
        }
        int bound = getBackgroundPadding(defaultTextColorSet, entity, compareMode != TextEntity.COMPARE_MODE_NORMAL, false);
        outRect.top -= bound;
        outRect.bottom += bound;

        if (start != end) {
          final TextPart startPart = parts.get(start);
          final TextPart endPart = parts.get(end);
          int startPartStartX, startPartWidth;
          int endPartStartX, endPartWidth;

          startPartWidth = (int) startPart.getWidth();
          endPartWidth = (int) endPart.getWidth();

          if (center) {
            int cx = lastStartX + maxWidth / 2;
            startPartStartX = startPart.makeX(cx - lineWidth / 2, cx + lineWidth / 2, 0);
            endPartStartX = endPart.makeX(cx - lineWidth / 2, cx + lineWidth / 2, 0);
          } else {
            startPartStartX = startPart.makeX(lastStartX, lastEndX, lastEndXBottomPadding);
            endPartStartX = startPart.makeX(lastStartX, lastEndX, lastEndXBottomPadding);
          }
          if (startPartStartX <= endPartStartX) {
            outRect.left = startPartStartX;
            outRect.right = endPartStartX + endPartWidth;
          } else {
            outRect.left = endPartStartX;
            outRect.right = startPartStartX + startPartWidth;
          }
        } else {
          if (center) {
            int cx = lastStartX + maxWidth / 2;
            outRect.left = touchPart.makeX(cx - lineWidth / 2, cx + lineWidth / 2, 0);
          } else {
            outRect.left = touchPart.makeX(lastStartX, lastEndX, lastEndXBottomPadding);
          }
          outRect.right = outRect.left + (int) touchPart.getWidth();
        }
      }
    }
    outRect.offset(0, lastStartY);
  }

  public TextPart getTextPart (int index) {
    return parts.get(index);
  }

  public Paint.FontMetricsInt getFontMetrics (float textSizePx) {
    if (mTmpTextSizePx == -1 || mTmpTextSizePx != textSizePx) {
      TextPaint paint = textStyleProvider.getTextPaint();
      paint.getFontMetricsInt(fm);
      tgx101NormalizeLine(fm, paint.getTextSize());
      mTmpTextSizePx = textSizePx;
    }
    return fm;
  }

  /**
   * TGx101 (user 2026-11-08 «подогнать под все шрифты»): each font sets its own line height — measured against Roboto's
   * 1.172 of the size: Manrope +17 %, PT Serif +13 %, Google Sans and Merriweather +7 %, Montserrat +4 %, Inter +3 %. A line
   * taller than Roboto's is brought to it, the excess taken half above and half below, so the letters stay centred
   */
  public static final float TGX101_LINE_RATIO = 1.172f;

  public static void tgx101NormalizeLine (Paint.FontMetricsInt fm, float textSizePx) {
    if (textSizePx <= 0) return;
    int target = Math.round(textSizePx * TGX101_LINE_RATIO);
    int excess = (fm.descent - fm.ascent + fm.leading) - target;
    if (excess <= 1) return;
    int top = excess / 2;
    fm.ascent += top;
    fm.descent -= excess - top;
    fm.top = Math.min(fm.top, fm.ascent);
    fm.bottom = Math.max(fm.bottom, fm.descent);
  }

  /** the line's height for a paint, brought to Roboto's as above */
  public static int tgx101LineHeight (Paint.FontMetricsInt fm, float textSizePx) {
    int h = fm.descent - fm.ascent;
    return textSizePx > 0 ? Math.min(h, Math.round(textSizePx * TGX101_LINE_RATIO) - fm.leading) : h;
  }

  private Paint.FontMetricsInt getFontMetrics () {
    return getFontMetrics(textStyleProvider.getTextSize());
  }

  int getAscent (float textSizePx) {
    return -getFontMetrics(textSizePx).ascent;
  }


  public static int getLineHeight (TextStyleProvider textStyleProvider, boolean needPadding) {
    TextPaint paint = textStyleProvider.getTextPaint();
    Paint.FontMetricsInt fm = paint.getFontMetricsInt();
    tgx101NormalizeLine(fm, paint.getTextSize()); // a fresh copy — brought to Roboto's line as the text itself
    return (Math.abs(fm.descent - fm.ascent) + fm.leading) + (needPadding ? textStyleProvider.convertUnit(2f) : 0);
  }

  public int getLineHeight (boolean needPadding) {
    Paint.FontMetricsInt fm = getFontMetrics();
    return (Math.abs(fm.descent - fm.ascent) + fm.leading) + (needPadding ? getLineSpacing() : 0);
  }

  public int getLineSpacing () {
    return BitwiseUtils.hasFlag(textFlags, FLAG_NO_SPACING) ? 0 : textStyleProvider.convertUnit((textFlags & FLAG_ARTICLE) != 0 ? 3f : 2f);
  }

  private Paint lastSpacePaint;
  private float lastSpaceSize;

  private float makeSpaceSize (Paint paint) {
    if (lastSpaceSize == 0f || lastSpacePaint != paint) {
      lastSpaceSize = U.measureText(" ", paint);
      lastSpacePaint = paint;
    }
    return lastSpaceSize;
  }

  private int drawPartCentered (int partIndex, Canvas c, int x, int y, int maxWidth, float alpha, @Nullable TextColorSet defaultTheme, @Nullable ComplexReceiver receiver) {
    TextPart part = parts.get(partIndex);
    int width = getLineWidth(part.getLineIndex());
    int cx = x + maxWidth / 2;

    int count = 1;
    int partCount = parts.size();
    TextPart lastPart = part;
    while (++partIndex < partCount) {
      TextPart curPart = parts.get(partIndex);
      if (lastPart.wouldMergeWithNextPart(curPart)) {
        lastPart = curPart;
        count++;
      } else {
        break;
      }
    }

    y += getPartVerticalOffset(part);

    Spoiler spoiler = findSpoiler(part.getSpoiler());
    if (spoiler != null) {
      alpha *= spoiler.getContentAlpha();
    }
    if (alpha > 0f) {
      if (count > 1) {
        part.drawMerged(partIndex, c, lastPart.getEnd(), cx - width / 2, cx + width / 2, 0, y, alpha, defaultTheme);
      } else {
        part.draw(partIndex, c, cx - width / 2, cx + width / 2, 0, y, alpha, defaultTheme, receiver);
      }
    }
    return count;
  }

  public boolean hasMedia () {
    return media != null && !media.isEmpty();
  }

  public int getMediaCount () {
    return hasMedia() ? media.size() : 0;
  }

  public boolean invalidateMediaContent (ComplexReceiver textMediaReceiver, @Nullable TextMedia specificMedia) {
    if (BitwiseUtils.hasFlag(textFlags, FLAG_DESTROYED)) {
      return false;
    }
    if (specificMedia == null) {
      // Force parent to call requestMedia() instead
      return false;
    }
    final long displayMediaKey = specificMedia.getDisplayMediaKey();
    if (displayMediaKey == -1 || media.get(specificMedia.keyId) != specificMedia) {
      return false; // Don't invalidate what wasn't requested
    }
    if (!hasMedia()) {
      textMediaReceiver.clearReceivers(displayMediaKey);
      return false;
    }
    specificMedia.requestFiles(textMediaReceiver);
    return true;
  }

  public int requestMedia (ComplexReceiver textMediaReceiver) {
    return requestMedia(textMediaReceiver, -1, -1);
  }

  public int requestMedia (ComplexReceiver textMediaReceiver, long keyOffset, long maxKeyCount) {
    if (!hasMedia())
      return 0;
    boolean clear = keyOffset == -1 && maxKeyCount == -1;
    if (clear) {
      keyOffset = 0;
      maxKeyCount = Long.MAX_VALUE;
    }
    long maxMediaId = -1;
    int mediaCount = 0;
    for (Map.Entry<String, TextMedia> entry : media.entrySet()) {
      TextMedia media = entry.getValue();
      if (media.id >= maxKeyCount)
        throw new IllegalArgumentException();
      media.setDisplayMediaKeyOffset(keyOffset);
      if (!media.attachedToParts.isEmpty()) {
        media.requestFiles(textMediaReceiver);
      } else {
        textMediaReceiver.clearReceivers(media.getDisplayMediaKey());
      }
      maxMediaId = Math.max(maxMediaId, media.id);
      mediaCount++;
    }
    if (clear && maxMediaId != -1) {
      textMediaReceiver.clearReceiversWithHigherKey(keyOffset + maxMediaId + 1);
    }
    return mediaCount;
  }

  private int drawPart (final int partIndex, Canvas c, int startX, int endX, int endXBottomPadding, int y, float alpha, @Nullable TextColorSet defaultTheme, @Nullable ComplexReceiver receiver) {
    TextPart part = parts.get(partIndex);

    final int firstPartX = part.getX();
    int mergeOffset = 0;
    int count = 1;
    int partCount = parts.size();
    TextPart lastPart = part;
    int i = partIndex;
    while (++i < partCount) {
      TextPart curPart = parts.get(i);
      if (lastPart.wouldMergeWithNextPart(curPart)) {
        lastPart = curPart;
        count++;
        mergeOffset = Math.max(mergeOffset, firstPartX - curPart.getX());
      } else {
        break;
      }
    }

    y += getPartVerticalOffset(part);

    Spoiler spoiler = findSpoiler(part.getSpoiler());
    if (spoiler != null) {
      alpha *= spoiler.getContentAlpha();
    }
    if (alpha > 0f) {
      if (count > 1) {
        part.drawMerged(partIndex, c, lastPart.getEnd(), startX - mergeOffset, endX - mergeOffset, endXBottomPadding, y, alpha, defaultTheme);
      } else {
        part.draw(partIndex, c, startX, endX, endXBottomPadding, y, alpha, defaultTheme, receiver);
      }
    }
    return count;
  }

  private void addHighlightPath (Path path, TextPart part, int startX, int endX, int endXBottomPadding, boolean center, boolean isPressed) {
    final int bound = getBackgroundPadding(defaultTextColorSet, part.getEntity(), isPressed, true);
    final int radius = Screen.dp(3f);
    final TextPaint paint = getTextPaint(part.getEntity());
    final Paint.FontMetricsInt fm = getFontMetrics(paint.getTextSize());

    int x;
    if (center) {
      int width = getLineWidth(part.getLineIndex());
      int cx = startX + maxWidth / 2;
      x = part.makeX(cx - width / 2, cx + width / 2, 0);
    } else {
      x = part.makeX(startX, endX, endXBottomPadding);
    }
    int y = part.getY();
    float width = part.getWidth();

    RectF highlightRect = Paints.getRectF();
    highlightRect.left = x - bound;
    highlightRect.top = y - bound;
    highlightRect.right = highlightRect.left + width + bound + bound;
    highlightRect.bottom = y + (part.getHeight() == -1 ? fm.descent - fm.ascent : part.getHeight()) + bound;
    highlightRect.offset(0, paint.baselineShift + getPartVerticalOffset(part));
    path.addRoundRect(highlightRect, radius, radius, Path.Direction.CW);
  }

  private void drawPressHighlight (Canvas c, int startX, int endX, int endXBottomPadding, int startY, boolean center, @Nullable PressHighlight highlight, float alpha, @Nullable TextColorSet defaultTheme) {
    if (highlight == null || highlight.isSpoilerReveal() || android.os.SystemClock.uptimeMillis() < highlight.visibleAt)
      return;
    final int partsCount = parts.size();
    int index = highlight.startPartIndex;
    if (index < 0 || index >= partsCount)
      return;
    TextEntity textEntity = parts.get(index).getEntity();
    if (textEntity == null)
      return;
    int backgroundColor = ColorUtils.alphaColor(alpha, getBackgroundColor(defaultTheme, textEntity, true));
    int outlineColor = ColorUtils.alphaColor(alpha, getOutlineColor(defaultTheme, textEntity, true));
    boolean hasBackground = Color.alpha(backgroundColor) != 0;
    boolean hasOutline = Color.alpha(outlineColor) != 0;
    if (!hasBackground && !hasOutline)
      return;

    Path pressHighlight = this.pressHighlights != null ? this.pressHighlights.get(index) : null;
    if (pressHighlight != null) {
      c.save();
      c.translate(0, startY);
      drawBackground(c, pressHighlight, backgroundColor, outlineColor);
      c.restore();
      return;
    }

    pressHighlight = new Path();
    if (this.pressHighlights == null)
      this.pressHighlights = new SparseArrayCompat<>();
    this.pressHighlights.put(index, pressHighlight);

    for (int i = index; i < partsCount; i++) {
      TextPart part = parts.get(i);
      if (!part.isSamePressHighlight(textEntity)) {
        break;
      }
      addHighlightPath(pressHighlight, part, startX, endX, endXBottomPadding, center, true);
    }

    c.save();
    c.translate(0, startY);
    drawBackground(c, pressHighlight, backgroundColor, outlineColor);
    c.restore();
  }

  private int lastStartX, lastEndX, lastEndXBottomPadding, lastStartY;

  public void beginDrawBatch (@Nullable ComplexReceiver receiver, int externalBatchId) {
    if (receiver != null) {
      for (TextPart part : parts) {
        part.beginDrawBatch(receiver, externalBatchId);
      }
    }
  }

  public void finishAllDrawBatches (@Nullable ComplexReceiver receiver) {
    finishDrawBatch(receiver, 0);
  }

  public void finishDrawBatch (@Nullable ComplexReceiver receiver, int externalBatchId) {
    if (receiver != null) {
      for (TextPart part : parts) {
        part.finishDrawBatch(receiver, externalBatchId);
      }
    }
  }

  public void draw (Canvas c, int startX, int startY) {
    draw(c, startX, startY, null, 1f);
  }

  public void draw (Canvas c, int startX, int endX, int endXBottomPadding, int startY) {
    draw(c, startX, endX, endXBottomPadding, startY, null, 1f);
  }

  public void draw (Canvas c, int startX, int startY, @Nullable TextColorSet defaultTheme) {
    draw(c, startX, startY, defaultTheme, 1f);
  }

  public void draw (Canvas c, int startX, int endX, int endXBottomPadding, int startY, @Nullable TextColorSet defaultTheme) {
    draw(c, startX, endX, endXBottomPadding, startY, defaultTheme, 1f);
  }

  public void draw (Canvas c, int startX, int startY, @Nullable TextColorSet defaultTheme, @FloatRange(from = 0f, to = 1f) float alpha) {
    draw(c, startX, startY, defaultTheme, alpha, null);
  }

  public void draw (Canvas c, int startX, int startY, @Nullable TextColorSet defaultTheme, @FloatRange(from = 0f, to = 1f) float alpha, ComplexReceiver receiver) {
    draw(c, startX, startX /* + getWidth()*/, 0, startY, defaultTheme, alpha, receiver);
  }

  public void draw (Canvas c, int startX, int endX, int endXBottomPadding, int startY, @Nullable TextColorSet defaultTheme, @FloatRange(from = 0f, to = 1f) float alpha) {
    draw(c, startX, endX, endXBottomPadding, startY, defaultTheme, alpha, null);
  }

  public void draw (Canvas c, int startX, int endX, int endXBottomPadding, int startY, @Nullable TextColorSet defaultTheme, @FloatRange(from = 0f, to = 1f) float alpha, @Nullable ComplexReceiver receiver) {
    if (parts == null || alpha == 0f)
      return;

    //c.drawRect(startX, startY, startX + getWidth(), startY + getHeight(), Paints.strokeSmallPaint(0xFF000000));
    //c.drawRect(startX, startY, endX, startY + getHeight(), Paints.strokeSmallPaint(0xFF00FF00));

    final boolean needRestore = BitwiseUtils.hasFlag(textFlags, FLAG_NEED_CLIP_TEXT_AREA);
    final int saveCount;
    if (needRestore) {
      saveCount = Views.save(c);
      int bound = Screen.dp(4f);
      int lineMargin = 0;
      if (lineMarginProvider != null) {
        for (int i = 0; i < getLineCount(); i++) {
          lineMargin = Math.max(getLineStartMargin(i, 0/*FIXME*/), lineMargin);
        }
      }
      if (isFullyRtl() && startX != endX) {
        // c.drawRect(endX - lineMargin - getWidth() - bound, startY - bound, endX + bound, startY + getHeight() + bound, Paints.strokeSmallPaint(0xFF000000));
        c.clipRect(endX - lineMargin - getWidth() - bound, startY - bound, endX + bound, startY + getHeight() + bound);
      } else {
        // c.drawRect(startX - bound, startY - bound, startX + getWidth() + bound + lineMargin, startY + getHeight() + bound, Paints.strokeSmallPaint(0xFF000000));
        c.clipRect(startX - bound, startY - bound, startX + getWidth() + bound + lineMargin, startY + getHeight() + bound);
      }

    } else {
      saveCount = -1;
    }

    for (int i = 0; i < quotes.size(); i++) {
      quotes.get(i).draw(c, startX, endX, endXBottomPadding, startY);
    }

    lastStartY = startY;

    if (lastStartX != startX || lastEndX != endX || lastEndXBottomPadding != endXBottomPadding) {
      this.backgrounds = null;
      if (this.pressHighlights != null)
        this.pressHighlights.clear();
      clearSpoilers();
      this.lastStartX = startX;
      this.lastEndX = endX;
      this.lastEndXBottomPadding = endXBottomPadding;
    }

    final boolean center = (textFlags & FLAG_ALIGN_CENTER) != 0;

    if ((textFlags & FLAG_NEED_BACKGROUND) != 0) {
      if (backgrounds == null) {
        backgrounds = new LongSparseArray<>();

        Background background = null;
        long lastBackgroundId = 0;

        int partsCount = parts.size();
        for (int i = 0; i < partsCount;) {
          TextPart part = parts.get(i);
          TextEntity entity = part.getEntity();
          if (entity != null) {
            TextColorSet theme = pickTheme(defaultTheme, entity);
            long backgroundId = theme.backgroundId(false);
            if (backgroundId != 0) {
              if (background == null || lastBackgroundId != backgroundId) {
                background = backgrounds.get(lastBackgroundId = backgroundId);
                if (background == null) {
                  background = new Background(new Path(), theme);
                  backgrounds.put(backgroundId, background);
                }
              }
              addHighlightPath(background.path, part, startX, endX, endXBottomPadding, center, false);
              while (++i < partsCount) {
                part = parts.get(i);
                TextEntity nextEntity = part.getEntity();
                if (nextEntity == null) {
                  break;
                }
                TextColorSet nextTheme = pickTheme(defaultTheme, nextEntity);
                long nextBackgroundId = nextTheme.backgroundId(false);
                if (nextBackgroundId != backgroundId) {
                  i--;
                  break;
                }
                addHighlightPath(background.path, part, startX, endX, endXBottomPadding, center, false);
              }
            }
          }
          i++;
        }
      }
      if (backgrounds.size() > 0) {
        boolean saved = false;
        for (int i = 0; i < backgrounds.size(); i++) {
          Background background = backgrounds.valueAt(i);
          int outlineColor = ColorUtils.alphaColor(alpha, background.theme.outlineColor(false));
          int backgroundColor = ColorUtils.alphaColor(alpha, background.theme.backgroundColor(false));
          if (Color.alpha(outlineColor) > 0 || Color.alpha(backgroundColor) > 0) {
            if (!saved) {
              saved = true;
              c.save();
              c.translate(0, startY);
            }
            drawBackground(c, background.path, backgroundColor, outlineColor);
          }
        }
        if (saved) {
          c.restore();
        }
      }
    }
    drawPressHighlight(c, startX, endX, endXBottomPadding, startY, center, pressHighlight, alpha, defaultTheme);
    tgx101DrawSelection(c, startX, endX, endXBottomPadding, startY);

    if ((textFlags & FLAG_HAS_SPOILERS) != 0) {
      if (spoilers == null) {
        spoilers = new LongSparseArray<>();
        int partsCount = parts.size();
        for (int i = 0; i < partsCount;) {
          TextPart part = parts.get(i);
          TextEntity spoilerEntity = part.getSpoilerEntity();
          if (spoilerEntity != null) {
            Spoiler spoiler = new Spoiler(i);
            spoiler.addPart(part, startX, endX, endXBottomPadding, center);
            while (++i < partsCount) {
              part = parts.get(i);
              if (!part.isSameSpoiler(spoilerEntity) && !(part.isWhitespace() && i + 1 < partsCount && parts.get(i + 1).isSameSpoiler(spoilerEntity))) {
                i--;
                break;
              }
              spoiler.addPart(part, startX, endX, endXBottomPadding, center);
              TextEntity newSpoilerEntity = part.getSpoilerEntity();
              if (newSpoilerEntity != null) {
                spoilerEntity = newSpoilerEntity;
              }
            }
            spoiler.build();
            spoilers.put(BitwiseUtils.mergeLong(spoiler.offset, spoiler.length), spoiler);
          }
          i++;
        }
      }
      if (spoilers.size() > 0) {
        boolean saved = false;
        for (int i = 0; i < spoilers.size(); i++) {
          Spoiler spoiler = spoilers.valueAt(i);
          if (spoiler.willDraw()) {
            if (!saved) {
              saved = true;
              c.save();
              c.translate(0, startY);
            }
            TextColorSet theme = pickTheme(defaultTheme, parts.get(spoiler.startPartIndex).getEntity());
            spoiler.draw(c, theme.defaultTextColor());
          }
        }
        if (saved) {
          c.restore();
        }
      }
    }

    int partCount = parts.size();
    int topLayerPartsCount = 0;
    for (int i = 0; i < partCount; ) {
      TextPart part = parts.get(i);
      if (part.requiresTopLayer()) {
        TextPart nextPart;
        do {
          nextPart = i + 1 < partCount ? parts.get(i + 1) : null;
          topLayerPartsCount++;
          i++;
          if (nextPart != null && part.wouldMergeWithNextPart(nextPart)) {
            part = nextPart;
          } else {
            break;
          }
        } while (true);
        continue;
      }
      final float tgx101Alpha = tgx101PartAlpha(i); // a folded quote's lines fade at its edge
      if (tgx101Alpha <= 0f) {
        i++;
        continue;
      }
      final int tgx101Clip = tgx101PartClip != null && i < tgx101PartClip.length ? tgx101PartClip[i] : Integer.MAX_VALUE;
      final int tgx101Save = tgx101Clip != Integer.MAX_VALUE ? Views.save(c) : -1;
      if (tgx101Save != -1) c.clipRect(-Screen.dp(1000f), startY - Screen.dp(1000f), Screen.dp(5000f), startY + tgx101Clip);
      if (center) {
        i += drawPartCentered(i, c, startX, startY, startX == endX ? maxWidth : endX - startX, alpha * tgx101Alpha, defaultTheme, receiver);
      } else {
        i += drawPart(i, c, startX, endX, endXBottomPadding, startY, alpha * tgx101Alpha, defaultTheme, receiver);
      }
      if (tgx101Save != -1) Views.restore(c, tgx101Save);
    }
    if (topLayerPartsCount > 0) {
      for (int i = 0; i < partCount && topLayerPartsCount > 0; ) {
        TextPart part = parts.get(i);
        if (part.requiresTopLayer()) {
          int drawCount;
          if (center) {
            drawCount = drawPartCentered(i, c, startX, startY, startX == endX ? maxWidth : endX - startX, alpha, defaultTheme, receiver);
          } else {
            drawCount = drawPart(i, c, startX, endX, endXBottomPadding, startY, alpha, defaultTheme, receiver);
          }
          topLayerPartsCount -= drawCount;
        }
        i++;
      }
    }
    if (needRestore) {
      Views.restore(c, saveCount);
    }
  }

  private static void drawBackground (Canvas c, Path path, int backgroundColor, int outlineColor) {
    if (Color.alpha(outlineColor) > 0) {
      c.drawPath(path, Paints.getProgressPaint(outlineColor, Screen.dp(1f)));
    }
    if (Color.alpha(backgroundColor) > 0) {
      c.drawPath(path, Paints.fillingPaint(backgroundColor));
    }
  }

  // TGx101: in-bubble text selection — offsets into getText(), the highlight is drawn behind the text

  private int tgx101SelStart = -1, tgx101SelEnd = -1, tgx101SelColor;

  public void tgx101SetSelection (int start, int end, int color) {
    tgx101SelStart = Math.max(0, Math.min(start, end));
    tgx101SelEnd = Math.min(originalText != null ? originalText.length() : 0, Math.max(start, end));
    tgx101SelColor = color;
  }

  public void tgx101ClearSelection () {
    tgx101SelStart = tgx101SelEnd = -1;
  }

  public boolean tgx101HasSelection () {
    return tgx101SelStart >= 0 && tgx101SelEnd > tgx101SelStart;
  }

  public int tgx101SelectionStart () { return tgx101SelStart; }
  public int tgx101SelectionEnd () { return tgx101SelEnd; }

  private boolean tgx101IsTextPart (TextPart part) {
    return part.getLine() == originalText && part.getEnd() > part.getStart();
  }

  private int tgx101PartX (TextPart part, int startX, int endX, int endXBottomPadding) {
    if (BitwiseUtils.hasFlag(textFlags, FLAG_ALIGN_CENTER)) {
      int width = getLineWidth(part.getLineIndex());
      int cx = startX + maxWidth / 2;
      return part.makeX(cx - width / 2, cx + width / 2, 0);
    }
    return part.makeX(startX, endX, endXBottomPadding);
  }

  private float tgx101XInPart (TextPart part, int offset, int partX) {
    int start = part.getStart(), end = part.getEnd();
    float width;
    if (offset <= start) {
      width = 0;
    } else if (offset >= end || part.isRecognizedEmoji() || part.hasMedia()) {
      width = part.getWidth();
    } else {
      width = Math.min(part.getWidth(), getTextPaint(part.getEntity()).measureText(originalText, start, offset));
    }
    return part.isRtl() ? partX + part.getWidth() - width : partX + width;
  }

  // TGx101 (group 2026-11-03 18:22, photo: «выделение текста внутри чата такое же, как в полях ввода»): the selected lines
  // make one block with rounded corners, as the input field draws it (EmojiEditText.tgx101DrawSelection) — the first line
  // from the selection's start to the right edge, the middle ones edge to edge, the last from the left edge to its end —
  // instead of a strip per line as long as its text
  private final android.graphics.Path tgx101SelPath = new android.graphics.Path(), tgx101SelLine = new android.graphics.Path();
  private Paint tgx101SelPaint;

  private void tgx101DrawSelection (Canvas c, int startX, int endX, int endXBottomPadding, int startY) {
    if (!tgx101HasSelection() || parts == null)
      return;
    // per line: top, bottom, the line's own left and right, the selected part's left and right
    java.util.TreeMap<Integer, float[]> lines = new java.util.TreeMap<>();
    for (TextPart part : parts) {
      if (!tgx101IsTextPart(part))
        continue;
      int partX = tgx101PartX(part, startX, endX, endXBottomPadding);
      int lineIndex = part.getLineIndex();
      float[] line = lines.get(lineIndex);
      if (line == null) {
        int top = startY + part.getY();
        line = new float[] {top, top + getLineHeight(lineIndex), Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};
        lines.put(lineIndex, line);
      }
      line[2] = Math.min(line[2], partX);
      line[3] = Math.max(line[3], partX + part.getWidth());
      if (part.getEnd() <= tgx101SelStart || part.getStart() >= tgx101SelEnd)
        continue;
      float a = tgx101XInPart(part, Math.max(part.getStart(), tgx101SelStart), partX);
      float b = tgx101XInPart(part, Math.min(part.getEnd(), tgx101SelEnd), partX);
      line[4] = Math.min(line[4], Math.min(a, b));
      line[5] = Math.max(line[5], Math.max(a, b));
    }
    int first = Integer.MAX_VALUE, last = Integer.MIN_VALUE;
    float minLeft = Float.MAX_VALUE, maxRight = -Float.MAX_VALUE;
    for (java.util.Map.Entry<Integer, float[]> e : lines.entrySet()) {
      float[] line = e.getValue();
      if (line[5] <= line[4]) continue;
      first = Math.min(first, e.getKey());
      last = Math.max(last, e.getKey());
    }
    if (first > last) return;
    for (int i = first; i <= last; i++) {
      float[] line = lines.get(i);
      if (line == null) continue;
      minLeft = Math.min(minLeft, line[2]);
      maxRight = Math.max(maxRight, line[3]);
    }
    float pad = Screen.dp(2f);
    tgx101SelPath.reset();
    for (int i = first; i <= last; i++) {
      float[] line = lines.get(i);
      if (line == null) continue;
      float left = i == first ? line[4] : minLeft;
      float right = i == last ? line[5] : maxRight;
      if (first == last) { left = line[4]; right = line[5]; }
      left = Math.max(startX - pad, left - pad);
      right = Math.min(startX + maxWidth + pad, right + pad);
      if (right <= left) continue;
      if (android.os.Build.VERSION.SDK_INT >= 19) {
        tgx101SelLine.reset();
        tgx101SelLine.addRect(left, line[0], right, line[1], android.graphics.Path.Direction.CW);
        tgx101SelPath.op(tgx101SelLine, android.graphics.Path.Op.UNION);
      } else {
        tgx101SelPath.addRect(left, line[0], right, line[1], android.graphics.Path.Direction.CW);
      }
    }
    if (tgx101SelPaint == null) {
      tgx101SelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
      tgx101SelPaint.setStyle(Paint.Style.FILL);
      tgx101SelPaint.setPathEffect(new android.graphics.CornerPathEffect(Screen.dp(6f)));
    }
    tgx101SelPaint.setColor(tgx101SelColor);
    c.drawPath(tgx101SelPath, tgx101SelPaint);
  }

  /** The text offset nearest to a point (view coordinates of the last draw); -1 when there is no text */
  public int tgx101OffsetAt (float x, float y) {
    if (parts == null || parts.isEmpty() || originalText == null)
      return -1;
    float relY = y - lastStartY;
    // the line: the one under the point, else the nearest
    int lineIndex = -1;
    float bestDistance = Float.MAX_VALUE;
    for (TextPart part : parts) {
      if (!tgx101IsTextPart(part))
        continue;
      int top = part.getY(), bottom = top + getLineHeight(part.getLineIndex());
      float distance = relY < top ? top - relY : relY >= bottom ? relY - bottom + 1 : 0;
      if (distance < bestDistance) {
        bestDistance = distance;
        lineIndex = part.getLineIndex();
        if (distance == 0)
          break;
      }
    }
    if (lineIndex == -1)
      return -1;
    // the part on that line under the point, else the nearest
    TextPart best = null;
    int bestX = 0;
    bestDistance = Float.MAX_VALUE;
    for (TextPart part : parts) {
      if (part.getLineIndex() != lineIndex || !tgx101IsTextPart(part))
        continue;
      int partX = tgx101PartX(part, lastStartX, lastEndX, lastEndXBottomPadding);
      float distance = x < partX ? partX - x : x > partX + part.getWidth() ? x - partX - part.getWidth() : 0;
      if (distance < bestDistance) {
        bestDistance = distance;
        best = part;
        bestX = partX;
      }
    }
    if (best == null)
      return -1;
    int start = best.getStart(), end = best.getEnd();
    if (best.isRecognizedEmoji() || best.hasMedia()) {
      return x < bestX + best.getWidth() / 2f ? start : end;
    }
    // the character boundary nearest to the point
    int result = start;
    float resultDistance = Float.MAX_VALUE;
    for (int i = start; i <= end; ) {
      float distance = Math.abs(tgx101XInPart(best, i, bestX) - x);
      if (distance < resultDistance) {
        resultDistance = distance;
        result = i;
      }
      if (i == end)
        break;
      i += Character.charCount(originalText.codePointAt(i));
      if (i > end)
        i = end;
    }
    return result;
  }

  /**
   * Where an offset is drawn (view coordinates of the last draw): {x, line top, line bottom}.
   * isEnd: an offset at a line break belongs to the end of the previous line, not the start of the next one.
   */
  public @Nullable float[] tgx101LocateOffset (int offset, boolean isEnd) {
    if (parts == null || originalText == null)
      return null;
    TextPart found = null, before = null, after = null;
    for (TextPart part : parts) {
      if (!tgx101IsTextPart(part))
        continue;
      boolean inside = isEnd ? (offset > part.getStart() && offset <= part.getEnd()) : (offset >= part.getStart() && offset < part.getEnd());
      if (inside) {
        found = part;
        break;
      }
      if (part.getEnd() <= offset) {
        before = part;
      } else if (after == null && part.getStart() >= offset) {
        after = part;
      }
    }
    if (found == null) {
      found = isEnd ? (before != null ? before : after) : (after != null ? after : before);
    }
    if (found == null)
      return null;
    int partX = tgx101PartX(found, lastStartX, lastEndX, lastEndXBottomPadding);
    int clamped = Math.max(found.getStart(), Math.min(found.getEnd(), offset));
    float x = tgx101XInPart(found, clamped, partX);
    int top = lastStartY + found.getY();
    return new float[] {x, top, top + getLineHeight(found.getLineIndex())};
  }

  // Touch util

  public interface ClickCallback {
    @Nullable
    default ThemeDelegate getForcedTheme (View view, Text text) { return null; }
    default boolean forceInstantView (String link) { return false; }
    default TdApi.LinkPreview findLinkPreview (String link) { return null; }
    default boolean onCommandClick (View view, Text text, TextPart part, String command, boolean isLongPress) { return false; }
    /** TGx101: an expandable quote was opened or folded — lay the text out again */
    default void tgx101OnQuoteToggled (Text text) { }
    default boolean onDateClick (View view, Text text, TextPart part, String date, TdApi.TextEntityTypeDateTime entity, boolean isLongPress) { return false; }
    default boolean onUsernameClick (String username) { return false; }
    default boolean onUserClick (long userId) { return false; }
    default boolean onEmailClick (String email) { return false; }
    default boolean onPhoneNumberClick (String phoneNumber) { return false; }
    default boolean onBankCardNumberClick (String cardNumber) { return false; }
    default boolean onTonAddressClick (String tonAddress) { return false; }
    default boolean onHashtagClick (String hashtag) { return false; }
    default boolean onUrlClick (View view, String link, boolean promptUser, @NonNull TdlibUi.UrlOpenParameters openParameters) { return false; }
    default boolean onAnchorClick (View view, String anchor) { return false; }
    default boolean onReferenceClick (View view, String name, String referenceAnchorName, @NonNull TdlibUi.UrlOpenParameters openParameters) { return false; }
    default boolean onButtonClick (View view, TdApi.InlineButton button, @NonNull TdlibUi.UrlOpenParameters openParameters) { return false; }
  }

  public boolean highlightPart (int index, boolean onlyClickable) {
    TextPart part = parts.get(index);
    TextEntity entity = part.getClickableEntity();
    if (entity == null) {
      return !onlyClickable;
    }
    if (viewProvider != null) {
      viewProvider.invalidate();
    }
    return true;
  }

  private int getPartHeight (TextPart part) {
    float partHeight = part.getHeight();
    return partHeight != -1 ? (int) partHeight : getLineHeight(part.getLineIndex());
  }

  private int getPartVerticalOffset (TextPart part) {
    return hasMedia() ? (getLineHeight(part.getLineIndex()) - getPartHeight(part)) / 2 : 0;
  }

  private int findTextPart (int touchX, int touchY, int startX, int endX, int endXBottomPadding, int startY, boolean onlyClickable) {
    int x = touchX - startX;
    int y = touchY - startY;

    int i = 0;
    int candidateIndex = -1;
    boolean useCenter = (textFlags & FLAG_ALIGN_CENTER) != 0;
    // int lineHeight = getLineHeight();
    int touchBound = getEntityTouchPadding();
    int tgx101Index = -1;
    for (TextPart part : parts) {
      tgx101Index++;
      if (tgx101PartAlpha(tgx101Index) <= 0f) continue; // folded away in a quote
      int searchX;

      if (useCenter) {
        int width = getLineWidth(part.getLineIndex());
        int cx = startX + maxWidth / 2;
        int sx = cx - width / 2, ex = cx + width / 2;
        searchX = part.makeX(sx, ex, 0) - startX;
      } else {
        searchX = part.makeX(startX, endX, endXBottomPadding) - startX;
      }

      int px = searchX;
      int py = part.getY() + getPartVerticalOffset(part);
      int px1 = px + (int) part.getWidth();
      int py1 = py + getPartHeight(part);

      if (x >= px && x < px1 && y >= py && y < py1) {
        if (candidateIndex == -1) {
          candidateIndex = i;
        }
        if (needRevealSpoiler(part) || part.getClickableEntity() != null) {
          return i;
        }
      } else if (candidateIndex == -1 && x >= px - touchBound && x <= px1 + touchBound && y >= py - touchBound && y <= py1 + touchBound) {
        candidateIndex = i;
      }
      i++;
    }
    if (candidateIndex != -1) {
      TextPart part = parts.get(candidateIndex);
      if (!onlyClickable || needRevealSpoiler(part) || part.getClickableEntity() != null) {
        return candidateIndex;
      }
    }
    return -1;
  }

  private ViewProvider viewProvider;

  private static final long TGX101_PRESS_DELAY_MS = 260;

  private static class PressHighlight {
    public final int causePartIndex;
    public final int startPartIndex, endPartIndex;
    public final Spoiler spoiler;
    // Not drawn at once, so starting a scroll on a link doesn't flash it: the finger often rests a moment first
    // (user 2026-11-05 «подсветки во время жестов быть не должно», video: at the tap timeout a slow scroll still lit it;
    // the same wait as a quote's ripple)
    public final long visibleAt = android.os.SystemClock.uptimeMillis() + TGX101_PRESS_DELAY_MS;

    public PressHighlight (int causePartIndex, int startPartIndex, int endPartIndex, Spoiler spoiler) {
      this.causePartIndex = causePartIndex;
      this.startPartIndex = startPartIndex;
      this.endPartIndex = endPartIndex;
      this.spoiler = spoiler;
    }

    public boolean isSpoilerReveal () {
      return spoiler != null;
    }

    public boolean withinRange (int index) {
      return index >= startPartIndex && index <= endPartIndex;
    }
  }

  public boolean isPressed (int partIndex) {
    return pressHighlight != null && pressHighlight.withinRange(partIndex);
  }

  @Nullable
  private QuoteBackground pressedQuote;
  private @Nullable ClickCallback tgx101QuoteCallback;

  private boolean tgx101PlainInQuote (int partIndex, int x, int y) {
    if (quotes == null || quotes.isEmpty()) return false;
    TextPart part = parts.get(partIndex);
    if (part.isClickable() || findSpoiler(part.getSpoiler()) != null) return false;
    for (QuoteBackground quote : quotes) {
      if (quote.contains(x, y)) return true;
    }
    return false;
  }

  public void tgx101QuoteClicked (QuoteBackground quote) {
    tgx101OnQuoteClick(quote, tgx101QuoteCallback);
  }

  @Nullable
  private PressHighlight pressHighlight;
  private int touchX, touchY;

  public void setViewProvider (ViewProvider viewProvider) {
    this.viewProvider = viewProvider;
    for (QuoteBackground quote : quotes) {
      quote.setViewProvider(viewProvider);
    }
  }

  public ViewProvider getViewProvider () {
    return viewProvider;
  }

  // The quote's ripple only gets the touch-down after the tap timeout, so a scroll that starts
  // on a quote doesn't make it flash.
  private @Nullable Runnable pendingQuotePress;
  private @Nullable View pendingQuotePressView;

  private void cancelPendingQuotePress () {
    if (pendingQuotePress != null && pendingQuotePressView != null) {
      pendingQuotePressView.removeCallbacks(pendingQuotePress);
    }
    pendingQuotePress = null;
    pendingQuotePressView = null;
  }

  public void cancelTouch () {
    boolean canceled = false;
    cancelPendingQuotePress();
    if (pressedQuote != null) {
      pressedQuote.performCancelTouch();
      pressedQuote = null;
      canceled = true;
    }

    if (pressHighlight != null) {
      if (pressHighlight.spoiler != null) {
        pressHighlight.spoiler.setPressed(false, true);
      }
      pressHighlight = null;
      canceled = true;
    }
    if (canceled) {
      if ((textFlags & FLAG_CUSTOM_LONG_PRESS) != 0) {
        cancelLongPress();
      }
      if (viewProvider != null) {
        viewProvider.invalidate();
      }
    }
    setInLongPress(false);
  }

  private void clearTouch () {
    setInLongPress(false);
  }

  private void cancelLongPress () {
    if (longPressTarget != null) {
      longPressTarget.removeCallbacks(this);
    }
  }

  private View longPressTarget;
  private ClickCallback longPressTargetCallback;

  private void scheduleLongPress (View view, ClickCallback clickCallback) {
    cancelLongPress();
    if (view != null) {
      longPressTarget = view;
      longPressTargetCallback = clickCallback;
      view.postDelayed(this, ViewConfiguration.getLongPressTimeout());
    }
  }

  @Override
  public void run () {
    View view = longPressTarget;
    if (view != null && pressHighlight != null && performLongPress(view)) {
      view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
      if ((textFlags & FLAG_CUSTOM_LONG_PRESS) != 0) {
        setInLongPress(true);
      }
    }
  }

  private boolean inLongPress () {
    return (textFlags & FLAG_IN_LONG_PRESS) != 0;
  }

  private ViewGroup lockedView;

  private void setInLongPress (boolean inLongPress) {
    if (inLongPress() != inLongPress) {
      this.textFlags = BitwiseUtils.setFlag(this.textFlags, FLAG_IN_LONG_PRESS, inLongPress);
      if (inLongPress) {
        lockedView = longPressTarget != null ? (ViewGroup) longPressTarget.getParent() : null;
        if (lockedView != null) {
          lockedView.requestDisallowInterceptTouchEvent(true);
        }
      } else if (lockedView != null) {
        lockedView.requestDisallowInterceptTouchEvent(false);
        lockedView = null;
      }
    }
  }

  public boolean onTouchEvent (View view, MotionEvent e) {
    return onTouchEvent(view, e,null);
  }

  public boolean onTouchEvent (View view, MotionEvent e, @Nullable ClickCallback callback) {
    if (parts == null || isDestroyed()) {
      return false;
    }

    if (pressedQuote != null && e.getAction() == MotionEvent.ACTION_UP && pendingQuotePress != null) {
      // TGx101: a quick tap — the ripple starts now, together with the release
      Runnable press = pendingQuotePress;
      if (pendingQuotePressView != null) pendingQuotePressView.removeCallbacks(press);
      press.run();
    }
    if (pressedQuote != null && e.getAction() != MotionEvent.ACTION_DOWN && pendingQuotePress == null) {
      pressedQuote.onTouchEvent(view, e);
    }

    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        touchX = (int) e.getX();
        touchY = (int) e.getY();

        final boolean onlyClickable = clickListener == null;
        final int causeIndex = findTextPart(touchX, touchY, lastStartX, lastEndX, lastEndXBottomPadding, lastStartY, onlyClickable);
        // TGx101 (user 2026-10-27 13:05 «нажатие на цитату — по всей ширине плашки, а не только слева»): plain words inside
        // a quote (no link, no spoiler) are the quote's too
        if (causeIndex == -1 || tgx101PlainInQuote(causeIndex, touchX, touchY)) {

          for (QuoteBackground quote : quotes) {
            if (quote.contains(touchX, touchY)) {
              pressedQuote = quote;
              tgx101QuoteCallback = callback;
              cancelPendingQuotePress();
              final MotionEvent down = MotionEvent.obtain(e);
              pendingQuotePressView = view;
              pendingQuotePress = () -> {
                pendingQuotePress = null;
                pendingQuotePressView = null;
                if (pressedQuote == quote) {
                  quote.onTouchEvent(view, down);
                }
                down.recycle();
              };
              // TGx101 (user's video 2026-10-12 14:17 «ложные мигания… когда пролистываешь цитаты»): with the 100 ms tap
              // timeout a slow scroll (the finger rests a moment first) still started the ripple — it waits longer now
              view.postDelayed(pendingQuotePress, 260);
              if ((textFlags & FLAG_CUSTOM_LONG_PRESS) != 0) {
                scheduleLongPress(view, callback);
              } else {
                longPressTargetCallback = callback;
              }
              return true;
            }
          }

          cancelTouch();
          return false;
        }
        TextPart foundPart = parts.get(causeIndex);
        int startIndex = causeIndex, endIndex = causeIndex;

        Spoiler spoiler = findSpoiler(foundPart.getSpoiler());
        boolean needRevealSpoiler = spoiler != null && spoiler.isClickable();
        if (needRevealSpoiler) {
          startIndex = spoiler.startPartIndex;
          endIndex = spoiler.startPartIndex + spoiler.partsCount;
        } else {
          if (onlyClickable && !foundPart.isClickable()) {
            cancelTouch();
            return false;
          }
          TextEntity clickableEntity = parts.get(causeIndex).getClickableEntity();
          if (clickableEntity != null) {
            while (startIndex > 0 && parts.get(startIndex - 1).isSamePressHighlight(clickableEntity)) {
              startIndex--;
            }
            while (endIndex + 1 < parts.size() && parts.get(endIndex + 1).isSamePressHighlight(clickableEntity)) {
              endIndex++;
            }
          }
        }

        this.pressHighlight = new PressHighlight(causeIndex, startIndex, endIndex, needRevealSpoiler ? spoiler : null);
        view.postDelayed(view::invalidate, TGX101_PRESS_DELAY_MS);
        if (this.pressHighlight.isSpoilerReveal()) {
          this.pressHighlight.spoiler.setPressed(true, true);
        } else {
          if (highlightPart(causeIndex, clickListener == null)) {
            if ((textFlags & FLAG_CUSTOM_LONG_PRESS) != 0) {
              scheduleLongPress(view, callback);
            } else {
              longPressTargetCallback = callback;
            }
          }
        }

        return true;
      }
      case MotionEvent.ACTION_CANCEL: {
        clearTouch();
        if (pressHighlight != null || pressedQuote != null) {
          cancelTouch();
          return true;
        } else {
          return false;
        }
      }
      case MotionEvent.ACTION_MOVE: {
        if (pressHighlight != null || pressedQuote != null) {
          if (Math.max(Math.abs(touchX - e.getX()), Math.abs(touchY - e.getY())) > Screen.getTouchSlop()) {
            cancelTouch();
          }
          return true;
        }
        return false;
      }
      case MotionEvent.ACTION_UP: {
        clearTouch();
        if (pressedQuote != null) {
          cancelTouch();
          return true;
        } else if (pressHighlight != null) {
          TextPart part = parts.get(pressHighlight.causePartIndex);
          if (pressHighlight.isSpoilerReveal()) {
            revealSpoiler(part);
            ViewUtils.onClick(view);
            return true;
          }
          TextEntity entity = part.getClickableEntity();
          boolean done = false;
          if (clickListener != null) {
            done = clickListener.onClick(view, this, part, entity != null ? entity.openParameters(view, this, part, false) : new TdlibUi.UrlOpenParameters().tooltip(part.newTooltipBuilder(view)));
          } else if (entity != null) {
            entity.performClick(view, this, part, callback, false);
            done = true;
          }
          cancelTouch();
          if (done) {
            ViewUtils.onClick(view);
            return true;
          }
        }
        break;
      }
    }
    return pressHighlight != null || pressedQuote != null;
  }

  private static int getEntityTouchPadding () {
    return Screen.dp(4f);
  }

  // Sharing

  public boolean performLongPress (final View view) {
    final ClickCallback callback = longPressTargetCallback;

    if (pressedQuote != null) {
      final QuoteBackground quote = pressedQuote;
      final TextEntity entity = quote.entity;
      pressedQuote.performLongPress(view);
      cancelTouch();

      return entity != null && entity.performLongPress(view, this, null, (textFlags & FLAG_CUSTOM_LONG_PRESS_NO_SHARE) == 0, callback);
    }

    if (pressHighlight == null || pressHighlight.isSpoilerReveal()) {
      return false;
    }

    int causeIndex = this.pressHighlight.causePartIndex;
    cancelTouch();

    final TextPart part = parts.get(causeIndex);
    final TextEntity entity = part.getClickableEntity();

    return entity != null && entity.performLongPress(view, this, parts.get(causeIndex), (textFlags & FLAG_CUSTOM_LONG_PRESS_NO_SHARE) == 0, callback);
  }

  // Colors

  @NonNull
  public TextColorSet pickTheme (@Nullable TextColorSet defaultTheme, @Nullable TextEntity entity) {
    if (defaultTheme == null)
      defaultTheme = this.defaultTextColorSet;
    if (entity != null) {
      TextColorSet themeOverride = entity.getSpecialColorSet(defaultTheme);
      if (themeOverride != null)
        return themeOverride;
    }
    return defaultTheme;
  }

  public final boolean isClickable (TextEntity entity) {
    return (BitwiseUtils.hasFlag(textFlags, FLAG_ALL_CLICKABLE) || (entity != null && entity.isClickable())) && !BitwiseUtils.hasFlag(textFlags, FLAG_NO_CLICKABLE);
  }

  @ColorInt
  public int getTextColor (@Nullable TextColorSet defaultTheme, @Nullable TextEntity entity, boolean allClickable, boolean isPressed) {
    TextColorSet theme = pickTheme(defaultTheme, entity);
    boolean isClickable = isClickable(entity);
    // TGx101 (user 2026-11-06 19:42, screenshots of both apps in a dark theme: «сделай читабельно»): a quote's words were the
    // theme's quote colour — grey #A0A0A0 on its grey fill in the night themes; they are the message's own text colour now,
    // the quote is told by its line and fill
    return isClickable ? tgx101Vivid(theme.clickableTextColor(isPressed)) : theme.defaultTextColor();
  }

  /**
   * TGx101 (user 2026-11-08, screenshots of a channel and a group: «ссылки приглушённые — ярче, везде»): a link's colour of the
   * theme with more colour in it — at least 70 % saturation, bright on a dark theme, deep enough to read on a light one
   */
  private static int tgx101VividIn, tgx101VividOut;
  private static boolean tgx101VividDark;

  public static int tgx101Vivid (int color) {
    boolean dark = org.thunderdog.challegram.theme.Theme.isDark();
    if (color == tgx101VividIn && dark == tgx101VividDark && tgx101VividOut != 0) return tgx101VividOut;
    int out = tgx101VividImpl(color, dark);
    tgx101VividIn = color; tgx101VividDark = dark; tgx101VividOut = out;
    return out;
  }

  private static int tgx101VividImpl (int color, boolean dark) {
    float[] hsv = new float[3];
    android.graphics.Color.colorToHSV(color, hsv);
    if (hsv[1] < .12f) return color; // a grey link (a theme's choice) stays grey
    hsv[1] = Math.max(hsv[1], .7f);
    hsv[2] = dark ? Math.max(hsv[2], .92f) : Math.min(Math.max(hsv[2], .55f), .82f);
    return android.graphics.Color.HSVToColor(android.graphics.Color.alpha(color), hsv);
  }

  public long getMediaTextComplexColor () {
    TextColorSet theme = pickTheme(null, null);
    return theme.mediaTextComplexColor();
  }

  @ColorInt
  public int getTextColor () {
    return getTextColor(null, null, BitwiseUtils.hasFlag(textFlags, FLAG_ALL_CLICKABLE), false);
  }

  @PorterDuffColorId
  public int getQuoteTextColorId () {
    return this.defaultTextColorSet.quoteTextColorId();
  }

  @PorterDuffColorId
  public int getQuoteLineColorId () {
    return this.defaultTextColorSet.quoteLineColorId();
  }

  @ColorInt
  public int getBackgroundColor (@Nullable TextColorSet defaultTheme, @Nullable TextEntity entity, boolean isPressed) {
    boolean isClickable = isClickable(entity);
    if (isClickable) {
      TextColorSet theme = pickTheme(defaultTheme, entity);
      return theme.backgroundColor(isPressed);
    } else {
      return 0;
    }
  }

  @ColorInt
  public int getOutlineColor (@Nullable TextColorSet defaultTheme, @Nullable TextEntity entity, boolean isPressed) {
    boolean isClickable = isClickable(entity);
    if (isClickable) {
      TextColorSet theme = pickTheme(defaultTheme, entity);
      return theme.outlineColor(isPressed);
    } else {
      return 0;
    }
  }

  @ColorInt
  public int getBackgroundPadding (@Nullable TextColorSet defaultTheme, @Nullable TextEntity entity, boolean isPressed, boolean shrinkOutline) {
    boolean isClickable = isClickable(entity);
    if (isClickable) {
      TextColorSet theme = pickTheme(defaultTheme, entity);
      int backgroundColorId = theme.backgroundColorId(isPressed);
      int outlineColorId = theme.outlineColorId(isPressed);
      int padding = theme.backgroundPadding();
      if (shrinkOutline && outlineColorId != 0)
        padding = Math.max(0, padding - Screen.separatorSize());
      return outlineColorId != 0 || backgroundColorId != 0 ? padding : 0;
    } else {
      return 0;
    }
  }

  private void clearMedia () {
    if (hasMedia()) {
      for (Map.Entry<String, TextMedia> entry : media.entrySet()) {
        entry.getValue().performDestroy();
      }
      media.clear();
    }
  }

  public boolean isDestroyed () {
    return BitwiseUtils.hasFlag(textFlags, FLAG_DESTROYED);
  }

  @Override
  public void performDestroy () {
    textFlags |= FLAG_DESTROYED;
    reset();
  }

  // Utils

  public static int indexOfSplitter (String in, int startIndex) {
    return indexOfSplitter(in, startIndex, null);
  }

  public static int indexOfSplitter (String in, int startIndex, @Nullable char[] special) {
    return indexOfSplitter(in, startIndex, in.length(), special);
  }

  public static int indexOfSplitter (String in, int startIndex, int endIndex, @Nullable char[] special) {
    if (startIndex >= endIndex)
      return -1;
    for (int i = startIndex; i < endIndex; ) {
      int codePoint = in.codePointAt(i);
      final int codePointType = Character.getType(codePoint);
      if (isSplitterCodePointType(codePoint, codePointType, true, special))
        return i;
      i += Character.charCount(codePoint);
    }
    return -1;
  }

  public static int lastIndexOfSplitter (String in, int startIndex, int endIndex, @Nullable char[] special) {
    if (startIndex >= endIndex)
      return -1;
    for (int i = endIndex; i > startIndex; ) {
      int codePoint = in.codePointBefore(i);
      final int codePointType = Character.getType(codePoint);
      if (i < endIndex && isSplitterCodePointType(codePoint, codePointType, true, special))
        return Math.max(startIndex, i);
      i -= Character.charCount(codePoint);
    }
    return -1;
  }

  public @Nullable TextMedia getTextMediaFromLastPart () {
    if (parts == null || parts.isEmpty()) return null;
    return parts.get(0).getMedia();
  }



  /* Bidi */

  private Bidi bidi;
  private boolean bidiRequired;
  private char[] bidiTmpChars;
  private int bidiStart;
  private int bidiLength;
  private int bidiIndex;
  private int bidiParagraphCount;

  private void bidiProcessTextStart (String in) {
    if (!useGlobalBidiObject()) {
      return;
    }

    bidiStart = 0;
    bidiLength = in.length();
    bidiRequired = BiDiUtils.requiresBidi(in, 0, bidiLength);

    if (bidiRequired) {
      bidiTmpChars = new char[bidiLength];
      bidiGetChars(in, 0, bidiLength, bidiTmpChars, true, true);

      bidi = new Bidi(bidiTmpChars, 0, null, 0, bidiLength, Lang.rtl() ? Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT : Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT);
      bidiParagraphCount++;
      bidiTmpChars = null;
    } else {
      bidi = null;
    }
  }

  private void bidiProcessLineStart (String in, int start, int end) {
    if (useGlobalBidiObject()) {
      return;
    }

    bidiStart = start;
    bidiLength = end - start;
    bidiRequired = BiDiUtils.requiresBidi(in, start, end);

    if (bidiRequired) {
      if (bidiTmpChars == null || bidiTmpChars.length < bidiLength) {
        final int size = Math.min(bidiLength * 3 / 2, in.length());
        bidiTmpChars = new char[size];
      }

      bidiGetChars(in, start, end, bidiTmpChars, true, false);

      bidi = new Bidi(bidiTmpChars, 0, null, 0, bidiLength, Lang.rtl() ? Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT : Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT);
      bidiParagraphCount++;
    } else {
      bidi = null;
    }
  }

  private void bidiProcessLineComplete () {
    if (useGlobalBidiObject()) {
      return;
    }

    bidi = null;
    bidiIndex++;
  }

  private void bidiPartsReorder () {
    final int partsCount = parts.size();
    if (bidiParagraphCount == 0 || partsCount < 2) {
      return;
    }

    // Fix order
    TextPart[] partsArray = parts.toArray(new TextPart[0]);
    byte[] partsLevels = new byte[parts.size()];
    for (int a = 0; a < partsLevels.length; a++) {
      partsLevels[a] = (byte) BiDiUtils.getLevel(partsArray[a].getBidiEntity());
    }

    int currentBidiIndex = 0;
    int lineIndex = 0;
    int rtlPartsCount = 0;
    int lastLineStartIndex = 0;
    for (int partIndex = 0; partIndex < partsCount; partIndex++) {
      final TextPart part = partsArray[partIndex];
      final @BiDiEntity int bidiEntity = part.getBidiEntity();
      final boolean paragraphIsRtl = BiDiUtils.isParagraphRtl(bidiEntity);
      final int bidiIndex = BiDiUtils.getIndex(bidiEntity);
      final int partLineIndex = part.getY(); //getLineIndex();
      if (lineIndex != partLineIndex || currentBidiIndex != bidiIndex) {
        bidiPartsReorder(partsArray, partsLevels, lastLineStartIndex, partIndex);
        currentBidiIndex = bidiIndex;
        lastLineStartIndex = partIndex;
        lineIndex = partLineIndex;
      }
      if (paragraphIsRtl) {
        rtlPartsCount += 1;
      }
    }
    bidiPartsReorder(partsArray, partsLevels, lastLineStartIndex, partsCount);

    if (rtlPartsCount == partsCount) {
      textFlags |= FLAG_FULL_RTL;
    }
  }

  private void bidiClear () {
    bidi = null;
    bidiRequired = false;
    bidiTmpChars = null;
    bidiStart = 0;
    bidiLength = 0;
    bidiIndex = 0;
    bidiParagraphCount = 0;
  }

  private @BiDiEntity int getBidiEntity (int start) {
    final int offset = start - bidiStart;
    if (0 <= offset && offset < bidiLength) {
      if (bidi != null) {
        return BiDiUtils.create(bidi.getLevelAt(offset), bidi.getBaseLevel(), bidiIndex);
      }
      if (!bidiRequired) {
        return BiDiUtils.create(0, 0, bidiIndex);
      }
    }

    return 0;   // illegal state ?
  }

  private int findBidiRunEnd (int start) {
    if (bidi == null) {
      return -1;
    }

    final int runsCount = bidi.getRunCount();
    if (runsCount > 1) {
      for (int a = 0; a < runsCount; a++) {
        int runEnd = bidiStart + bidi.getRunLimit(a);
        if (start < runEnd) {
          return runEnd;
        }
      }
      throw new RuntimeException("Cannot find bidi run");
    }

    return -1;
  }

  private boolean useGlobalBidiObject () {
    return BitwiseUtils.hasAllFlags(textFlags, Text.FLAG_IGNORE_NEWLINES);
  }

  private void bidiPartsReorder (TextPart[] partsArray, byte[] partsLevels, int partStart, int partEnd ) {
    if (partEnd - partStart < 2) {
      return;
    }

    final boolean addSpaceBetweenLines = useGlobalBidiObject();
    int x = partsArray[partStart].getX();
    Bidi.reorderVisually(partsLevels, partStart, partsArray, partStart, partEnd - partStart);

    for (int index = partStart; index < partEnd; index++) {
      final TextPart part = partsArray[index];
      if (addSpaceBetweenLines && part.getEnd() < originalText.length() && Character.getDirectionality(originalText.charAt(part.getEnd())) == Character.DIRECTIONALITY_PARAGRAPH_SEPARATOR) {
        x += (int) part.getSource().makeSpaceSize(part.getSource().getTextPaint(null));
      }

      part.setXY(x, part.getY());
      x += (int)(part.getWidth());
    }
  }

  private static void bidiGetChars (String in, int start, int end, char[] dst, boolean neutralizeEmoji, boolean ignoreParagraphSeparators) {
    in.getChars(start, end, dst, 0);

    for (int a = start; a < end; ) {
      final int codePoint = in.codePointAt(a);
      int count = Character.charCount(codePoint);

      boolean replaceWithNeutralDirectionChar = false;
      if (neutralizeEmoji) {
        int ltrEmojiCharCount = EmojiBidUtil.ltrEmojiCharCount(codePoint, count, in, a, end);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP && ltrEmojiCharCount == 0) {
          ltrEmojiCharCount = EmojiBidUtilLegacy.ltrEmojiCharCountLegacy(codePoint, count);
        }
        if (ltrEmojiCharCount > 0) {
          count = ltrEmojiCharCount;
          replaceWithNeutralDirectionChar = true;
        }
      }
      if (!replaceWithNeutralDirectionChar && ignoreParagraphSeparators && Character.getDirectionality(codePoint) == Character.DIRECTIONALITY_PARAGRAPH_SEPARATOR) {
        replaceWithNeutralDirectionChar = true;
      }

      if (replaceWithNeutralDirectionChar) {
        for (int b = 0; b < count; b++) {
          dst[a - start + b] = ' ';
        }
      }

      a += count;
    }
  }

  public static String bidiGenerateTestMessage () {
    StringBuilder b = new StringBuilder();
    for (int a = 0; a < EmojiCode.DATA.length; a++) {
      for (String emoji : EmojiCode.DATA[a]) {
        if (Strings.getTextDirection(emoji) == Strings.DIRECTION_LTR) {
          b.append(emoji);
          b.append(' ');
          b.append('\u062A');
          b.append('\n');
        }
      }
    }

    return b.toString();
  }

  /* Quote */

  public boolean allowQuotes () {
    return maxLineCount == -1 && !BitwiseUtils.hasFlag(textFlags, FLAG_ALIGN_CENTER);
  }

  private final ArrayList<QuoteBackground> quotes = new ArrayList<>();

  private void addQuote(QuoteBackground quoteBackground) {
    quoteBackground.calcHeightAddition();
    quotes.add(quoteBackground);
  }

  private void buildQuotes () {
    if (!allowQuotes()) {
      return;
    }

    QuoteBackground quote = null;
    int lastQuoteId = -1;

    for (int a = 0; a < parts.size(); a++) {
      final TextPart part = parts.get(a);
      final TextEntity entity = part.getEntity();
      final int quoteId = entity != null ? entity.getQuoteId() : -1;
      if (quoteId != -1) {
        part.setXY(part.getX() - Screen.dp(QuoteBackground.QUOTE_RIGHT_PADDING), part.getY() - Screen.dp(QuoteBackground.QUOTE_VERTICAL_PADDING + QuoteBackground.QUOTE_VERTICAL_MARGIN));
        if (lastQuoteId != quoteId) {
          if (quote != null) {
            addQuote(quote);
          }
          lastQuoteId = quoteId;
          quote = new QuoteBackground(this, entity);
          quote.setViewProvider(viewProvider);
          quote.partStart = a;
        }
        quote.partEnd = a + 1;

        if (a == parts.size() - 1) {
          currentY -= Screen.dp(QuoteBackground.QUOTE_VERTICAL_MARGIN);
        }
      }
    }
    if (quote != null) {
      addQuote(quote);
    }
    tgx101CollapseQuotes();
  }

  // TGx101 (4PDA 23.10, the official app side by side: «возможность развернуть/свернуть цитаты, порой текст — простыня»):
  // a quote its author marked expandable shows its first lines and an arrow; a tap opens it in full and back. Which
  // ones are open is kept while the app runs, by the quote's words
  public static final int TGX101_QUOTE_COLLAPSED_LINES = 3;
  private static final java.util.Set<String> tgx101OpenQuotes = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

  private static boolean tgx101IsExpandable (@Nullable TextEntity entity) {
    TdApi.TextEntity quote = entity != null ? entity.getQuote() : null;
    return quote != null && quote.type.getConstructor() == TdApi.TextEntityTypeExpandableBlockQuote.CONSTRUCTOR;
  }

  private String tgx101QuoteKey (QuoteBackground quote) {
    StringBuilder b = new StringBuilder();
    for (int a = quote.partStart; a < quote.partEnd && b.length() < 120; a++) {
      TextPart part = parts.get(a);
      String line = part.getLine();
      if (line != null) b.append(line, part.getStart(), Math.min(part.getEnd(), line.length()));
    }
    return b.toString();
  }

  // the layout keeps every line; what is shown of a folded quote is worked out over the base positions, so the fold can
  // move: the quote shows 3½ lines (the half one fading — there's more), the lines at its bottom edge fade, the text
  // below follows, and the message's height changes frame by frame (as the official app / exteraGram)
  private int[] tgx101BaseY;
  private int tgx101BaseHeight;
  private float[] tgx101PartAlpha;
  private int[] tgx101PartClip; // where a folding quote's part is cut off (its edge), or MAX_VALUE

  private void tgx101CollapseQuotes () {
    tgx101BaseY = null;
    tgx101PartAlpha = null;
    if (quotes.isEmpty()) return;
    final int lineHeight = getLineHeight();
    boolean any = false;
    for (QuoteBackground quote : quotes) {
      if (!tgx101IsExpandable(quote.entity)) continue;
      int firstY = parts.get(quote.partStart).getY(), full = firstY;
      for (int a = quote.partStart; a < quote.partEnd; a++) {
        TextPart part = parts.get(a);
        full = Math.max(full, part.getY() + Math.max(lineHeight, part.getHeight()));
      }
      int limit = firstY + Math.round(lineHeight * (TGX101_QUOTE_COLLAPSED_LINES + .5f));
      if (full <= limit + lineHeight / 2) continue; // short enough — nothing to fold
      quote.tgx101Key = tgx101QuoteKey(quote);
      quote.tgx101Expandable = true;
      quote.tgx101Full = full;
      quote.tgx101Limit = limit;
      quote.tgx101Factor = tgx101OpenQuotes.contains(quote.tgx101Key) ? 1f : 0f;
      any = true;
    }
    if (!any) return;
    tgx101BaseY = new int[parts.size()];
    for (int a = 0; a < parts.size(); a++) tgx101BaseY[a] = parts.get(a).getY();
    tgx101BaseHeight = currentY;
    tgx101PartAlpha = new float[parts.size()];
    tgx101PartClip = new int[parts.size()];
    tgx101ApplyQuotes();
  }

  private void tgx101ApplyQuotes () {
    if (tgx101BaseY == null || tgx101BaseY.length != parts.size()) return;
    final int lineHeight = getLineHeight();
    java.util.Arrays.fill(tgx101PartAlpha, 1f);
    java.util.Arrays.fill(tgx101PartClip, Integer.MAX_VALUE);
    int shift = 0, q = 0;
    for (int a = 0; a < parts.size(); a++) {
      while (q < quotes.size() && quotes.get(q).partEnd <= a) {
        QuoteBackground done = quotes.get(q++);
        if (done.tgx101Expandable) shift += done.tgx101Delta;
      }
      if (q < quotes.size() && quotes.get(q).partStart == a) {
        QuoteBackground quote = quotes.get(q);
        if (quote.tgx101Expandable) {
          float visible = quote.tgx101Limit + (quote.tgx101Full - quote.tgx101Limit) * quote.tgx101Factor;
          quote.tgx101Delta = Math.round(quote.tgx101Full - visible);
          quote.tgx101VisibleBottom = Math.round(visible) - shift;
          quote.tgx101Collapsed = quote.tgx101Factor < .5f;
        }
      }
      TextPart part = parts.get(a);
      int y = tgx101BaseY[a] - shift;
      part.setXY(part.getX(), y);
      if (q < quotes.size() && a >= quotes.get(q).partStart && quotes.get(q).tgx101Expandable && quotes.get(q).tgx101Factor < 1f) {
        float alpha = (quotes.get(q).tgx101VisibleBottom - y) / (float) lineHeight;
        tgx101PartAlpha[a] = Math.max(0f, Math.min(1f, alpha));
        if (alpha < 1f) tgx101PartClip[a] = quotes.get(q).tgx101VisibleBottom; // cut at the quote's edge
      }
    }
    while (q < quotes.size()) {
      QuoteBackground done = quotes.get(q++);
      if (done.tgx101Expandable) shift += done.tgx101Delta;
    }
    currentY = tgx101BaseHeight - shift;
  }

  /** how much of a part a folded quote shows (1 — all) */
  private float tgx101PartAlpha (int index) {
    return tgx101PartAlpha != null && index < tgx101PartAlpha.length ? tgx101PartAlpha[index] : 1f;
  }

  /** a tap on an expandable quote: it opens / folds smoothly, the owner relays the height every frame */
  public void tgx101OnQuoteClick (QuoteBackground quote, @Nullable ClickCallback callback) {
    if (!quote.tgx101Expandable || quote.tgx101Key == null) return;
    final boolean open = quote.tgx101Factor < .5f;
    org.thunderdog.challegram.Tgx101Diag.mark("quote: " + (open ? "open" : "fold") + " (factor " + quote.tgx101Factor + ", text " + Integer.toHexString(System.identityHashCode(this)) + ")");
    if (open) {
      tgx101OpenQuotes.add(quote.tgx101Key);
    } else {
      tgx101OpenQuotes.remove(quote.tgx101Key);
    }
    if (quote.tgx101Animator != null) quote.tgx101Animator.cancel();
    android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofFloat(quote.tgx101Factor, open ? 1f : 0f);
    animator.setDuration(260);
    animator.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
    animator.addUpdateListener(v -> {
      quote.tgx101Factor = (float) v.getAnimatedValue();
      tgx101ApplyQuotes();
      if (callback != null) callback.tgx101OnQuoteToggled(this);
    });
    quote.tgx101Animator = animator;
    animator.start();
  }




  private static final int QUOTE_ADD_PADDING_HORIZONTAL = 1;
  private static final int QUOTE_ADD_PADDING_VERTICAL = 1 << 1;
  private static final int QUOTE_ADD_MARGIN_TOP = 1 << 2;
  private static final int QUOTE_ADD_MARGIN_BOTTOM = 1 << 3;

  private int quoteCheckAndMakeNewLines (final String in, final int start, int end, ArrayList<TextPart> out, @Nullable TextEntity entity) {
    final boolean allowQuotes = allowQuotes();
    if (!allowQuotes) {
      return 0;
    }

    final TextPart prevPart = out.isEmpty() ? null : out.get(out.size() - 1);
    final int prevPartQuoteId = prevPart != null ? prevPart.getQuoteEntityId() : -1;
    final boolean prevPartIsQuote = prevPartQuoteId != -1;

    final int nextPartQuoteId = entity != null ? entity.getQuoteId() : -1;
    final boolean nextPartIsQuote = nextPartQuoteId != -1;

    final boolean quoteChanged = prevPartQuoteId != nextPartQuoteId;
    if (quoteChanged) {
      if (prevPartIsQuote) {
        final String line = prevPart.getLine();
        final TextEntity prevEntity = prevPart.getEntity();
        if (prevEntity != null) {
          if (prevEntity.end < line.length() && line.charAt(prevEntity.end) != '\n') {
            newLineOrEllipsis(out, in, start, end, entity);
          }
        }
      }
      if (prevPart != null && nextPartIsQuote && (!prevPartIsQuote || currentX != 0)) {
        if (entity.start > 0 && in.charAt(entity.start - 1) != '\n') {
          newLineOrEllipsis(out, in, start, end, entity);
        }
      }
    }

    if (!nextPartIsQuote) {
      return 0;
    }

    return QUOTE_ADD_PADDING_HORIZONTAL
      | (quoteChanged ? QUOTE_ADD_PADDING_VERTICAL | QUOTE_ADD_MARGIN_BOTTOM : 0)
      | (quoteChanged && prevPart != null && !prevPartIsQuote ? QUOTE_ADD_MARGIN_TOP : 0);
  }


  private void quoteShiftCords (int flags) {
    if (BitwiseUtils.hasFlag(flags, QUOTE_ADD_PADDING_HORIZONTAL) && currentX == 0) {
      currentX = Screen.dp(QuoteBackground.QUOTE_LEFT_PADDING + QuoteBackground.QUOTE_RIGHT_PADDING);
      int offsetDp = 0;
      if (BitwiseUtils.hasFlag(flags, QUOTE_ADD_PADDING_VERTICAL)) {
        offsetDp += QuoteBackground.QUOTE_VERTICAL_PADDING * 2;
      }
      if (BitwiseUtils.hasFlag(flags, QUOTE_ADD_MARGIN_TOP)) {
        offsetDp += QuoteBackground.QUOTE_VERTICAL_MARGIN;
      }
      if (BitwiseUtils.hasFlag(flags, QUOTE_ADD_MARGIN_BOTTOM)) {
        offsetDp += QuoteBackground.QUOTE_VERTICAL_MARGIN;
      }
      currentY += Screen.dp(offsetDp);
    }
  }
}
