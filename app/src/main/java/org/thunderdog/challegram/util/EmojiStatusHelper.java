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
 * File created on 31/05/2023
 */
package org.thunderdog.challegram.util;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.Tgx101Badges;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.gif.GifFile;
import org.thunderdog.challegram.loader.gif.GifReceiver;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.PorterDuffPaint;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSet;
import org.thunderdog.challegram.util.text.TextMedia;

import me.vkryl.core.ColorUtils;
import me.vkryl.core.lambda.Destroyable;
import tgx.td.Td;

public class EmojiStatusHelper implements Destroyable {
  private final @Nullable Tdlib tdlib;
  public final ComplexReceiver emojiStatusReceiver;
  private final View parentView;

  private @Nullable EmojiStatusDrawable emojiStatusDrawable;
  private @Nullable View.OnClickListener clickListenerToSet;

  private @Nullable String sharedUsageId;
  private int tgx101BadgeMode = TGX101_BADGE_NONE;

  // TGx101 (user 2026-12-24 «давай как у них»): the supporter's badge in the chat list, messages, members and search.
  // SHARED: one place by the name, an emoji status takes it; BOTH: the badge comes after the status
  public static final int TGX101_BADGE_NONE = 0, TGX101_BADGE_SHARED = 1, TGX101_BADGE_BOTH = 2;

  public EmojiStatusHelper setTgx101BadgeMode (int mode) {
    this.tgx101BadgeMode = mode;
    return this;
  }

  public EmojiStatusHelper (@Nullable Tdlib tdlib, View v, @Nullable String sharedUsageId) {
    this.tdlib = tdlib;
    this.parentView = v;
    this.sharedUsageId = sharedUsageId;
    emojiStatusReceiver = new ComplexReceiver(v, Config.MAX_ANIMATED_EMOJI_REFRESH_RATE);
  }

  public void setSharedUsageId (@Nullable String sharedUsageId) {
    this.sharedUsageId = sharedUsageId;
  }

  public void setClickListener (@Nullable View.OnClickListener clickListenerToSet) {
    this.clickListenerToSet = clickListenerToSet;
  }

  public void invalidateEmojiStatusReceiver (@Nullable TextMedia specificMedia) {
    invalidateEmojiStatusReceiver(emojiStatusDrawable != null ? emojiStatusDrawable.emojiStatus : null, specificMedia);
  }

  public void invalidateEmojiStatusReceiver (Text text, @Nullable TextMedia specificMedia) {
    if (text != null) {
      text.requestMedia(emojiStatusReceiver, 0, 1);
    }
    if (parentView != null) {
      parentView.invalidate();
    }
  }

  public void updateEmoji (TdlibAccount account, TextColorSet textColorSet) {
    updateEmoji(account, textColorSet, R.drawable.baseline_premium_star_16, 15);
  }

  public void updateEmoji (TdlibAccount account, TextColorSet textColorSet, @DrawableRes int defaultStarIconId, int textSize) {
    TdApi.User user = account.getUser();
    if (user != null) {
      updateEmoji(account.tdlib(), user, textColorSet, defaultStarIconId, textSize);
    } else {
      TdApi.Sticker cachedSticker = account.getEmojiStatusSticker();
      if (cachedSticker != null || account.isPremium()) {
        updateEmojiWithoutTdlib(account.isPremium(), cachedSticker, textColorSet, defaultStarIconId, textSize);
      } else {
        clear();
      }
    }
  }

  public void updateEmojiWithoutTdlib (boolean isPremium, @Nullable TdApi.Sticker sticker, TextColorSet textColorSet, int defaultStarIconId, int textSize) {
    emojiStatusDrawable = new EmojiStatusDrawable(parentView, sharedUsageId, isPremium, sticker, clickListenerToSet, textColorSet, defaultStarIconId, textSize);
    emojiStatusDrawable.ignoreDraw = ignoreDraw;
    invalidateEmojiStatusReceiver(null, null);
  }

  public void updateEmoji (@Nullable TdApi.User user, TextColorSet textColorSet) {
    updateEmoji(tdlib, user, textColorSet);
  }

  public void updateEmoji (Tdlib tdlib, @Nullable TdApi.User user, TextColorSet textColorSet) {
    updateEmoji(tdlib, user, textColorSet, R.drawable.baseline_premium_star_16, 15);
  }

  public boolean onTouchEvent (View v, MotionEvent ev) {
    return emojiStatusDrawable != null && emojiStatusDrawable.onTouchEvent(v, ev);
  }

  public void performClick (View v) {
    if (emojiStatusDrawable != null && emojiStatusDrawable.clickListener != null) {
      emojiStatusDrawable.clickListener.onClick(v);
    }
  }

  public void updateEmoji (Tdlib tdlib, @Nullable TdApi.User user, TextColorSet textColorSet, int defaultStarIconId, int textSize) {
    if (user == null || !(user.isPremium || (tgx101BadgeMode != TGX101_BADGE_NONE && Tgx101Badges.of(user.id) != Tgx101Badges.NONE))) {
      clear();
      return;
    }
    emojiStatusDrawable = new EmojiStatusDrawable(sharedUsageId, tdlib, user, clickListenerToSet, textColorSet, this::invalidateEmojiStatusReceiver, defaultStarIconId, textSize, tgx101BadgeMode);
    emojiStatusDrawable.ignoreDraw = ignoreDraw;
    invalidateEmojiStatusReceiver(emojiStatusDrawable.emojiStatus, null);
  }

  public int getLastDrawX () {
    return emojiStatusDrawable != null ? emojiStatusDrawable.lastDrawX : 0;
  }

  public int getLastDrawY () {
    return emojiStatusDrawable != null ? emojiStatusDrawable.lastDrawY : 0;
  }

  public void attach () {
    emojiStatusReceiver.attach();
  }

  /** TGx101: draw animated statuses as a still first frame (call screen) */
  public void setAnimationDisabled (boolean disabled) {
    emojiStatusReceiver.setAnimationDisabled(disabled);
  }

  public void detach () {
    emojiStatusReceiver.detach();
  }

  @Override
  public void performDestroy () {
    clear();
  }

  public boolean needDrawEmojiStatus () {
    return emojiStatusDrawable != null && emojiStatusDrawable.needDrawEmojiStatus;
  }

  public int getWidth () {
    return emojiStatusDrawable != null ? emojiStatusDrawable.getWidth() : 0;
  }

  public int getWidth (int offset) {
    return emojiStatusDrawable != null ? emojiStatusDrawable.getWidth(offset) : 0;
  }

  public void draw (Canvas c, int startX, int startY) {
    draw(c, startX, startY, 1f);
  }

  public void draw (Canvas c, int startX, int startY, float alpha) {
    if (emojiStatusDrawable != null) {
      emojiStatusDrawable.draw(c, startX, startY, alpha, emojiStatusReceiver);
    }
  }

  public void draw (Canvas c, int startX, int startY, float alpha, float scale) {
    if (emojiStatusDrawable != null) {
      emojiStatusDrawable.draw(c, startX, startY, alpha, scale, emojiStatusReceiver);
    }
  }

  public interface EmojiStatusReceiverInvalidateDelegate {
    void invalidateEmojiStatusReceiver (Text text, @Nullable TextMedia specificMedia);
  }

  /** how much lower than a line's own emoji the status stands: by the middle of the capitals */
  public static final float TGX101_LOWER = .8f;

  /** a list's name is bigger than 15, the size the status counts from: this much lower, to stand by the middle of it */
  public static int tgx101LowerFor (float nameSize) {
    return Math.round(Screen.dpf((nameSize - 15f) * .6f));
  }

  /** the square of an emoji status by a name of this text size: 15 by the names in lists, 18 in the header */
  public static int tgx101StatusSize (int textSize) {
    return Screen.dp(textSize + 6f);
  }

  /**
   * TGx101: a status of one colour takes the theme's accent, as in the lists, and not the colour of the name. On a header
   * where the accent can't be seen, the name's colour, softened
   */
  public static int tgx101StatusColor (int background, int nameColor) {
    int accent = Theme.getColor(ColorId.iconActive);
    double a = androidx.core.graphics.ColorUtils.calculateLuminance(accent), b = androidx.core.graphics.ColorUtils.calculateLuminance(background);
    double contrast = (Math.max(a, b) + .05) / (Math.min(a, b) + .05);
    return contrast >= 3. ? accent : ColorUtils.compositeColor(background, ColorUtils.alphaColor(.78f, nameColor));
  }

  /**
   * (group 2027-01-02 «анимированные эмодзи не затрагивают подарки, которые можно ставить в ник»): a status, a gift's too, moved by
   * the name with «Animated Emoji» or «Animations in chats» off. Android 4 — see TextMedia.setIsEmojiStatus
   */
  public static boolean tgx101StatusesStill () {
    org.thunderdog.challegram.unsorted.Settings settings = org.thunderdog.challegram.unsorted.Settings.instance();
    return android.os.Build.VERSION.SDK_INT < 21 || settings.tgx101NoAnimation() ||
      settings.getNewSetting(org.thunderdog.challegram.unsorted.Settings.SETTING_FLAG_NO_ANIMATED_EMOJI);
  }

  public static int emojiSizeToTextSize (int emojiSize) {
    return emojiSize - 3;
  }

  public static int textSizeToEmojiSize (int textSize) {
    return textSize + 3;
  }

  private boolean ignoreDraw;

  public void clear () {
    if (emojiStatusDrawable != null) {
      emojiStatusDrawable.performDestroy();
      emojiStatusDrawable = null;
    }
    emojiStatusReceiver.performDestroy();
  }

  public void setIgnoreDraw (boolean ignoreDraw) {
    this.ignoreDraw = ignoreDraw;
    if (emojiStatusDrawable != null) {
      emojiStatusDrawable.ignoreDraw = ignoreDraw;
    }
  }

  public void onAppear () {
    if (emojiStatusDrawable != null) {
      emojiStatusDrawable.onAppear();
    }
  }

  @Nullable
  public TdApi.Sticker getSticker () {
    if (emojiStatusDrawable == null) {
      return null;
    }

    if (emojiStatusDrawable.sticker != null) {
      return emojiStatusDrawable.sticker;
    }

    final Text t = emojiStatusDrawable.emojiStatus;
    final TextMedia tm = t != null ? t.getTextMediaFromLastPart() : null;

    return tm != null ? tm.getSticker() : null;
  }

  public static EmojiStatusDrawable makeDrawable (String sharedUsageId, Tdlib tdlib, @Nullable TdApi.User user, TextColorSet textColorSet, Text.TextMediaListener textMediaListener, int tgx101BadgeMode) {
    return new EmojiStatusDrawable(sharedUsageId, tdlib, user, null, textColorSet, textMediaListener, R.drawable.baseline_premium_star_16, 15, tgx101BadgeMode);
  }

  public static class EmojiStatusDrawable implements Destroyable {
    private final @Nullable Text emojiStatus;
    private final @Nullable Drawable starDrawable;
    private final @Nullable TextColorSet textColorSet;
    private final @Nullable View.OnClickListener clickListener;
    private final boolean needDrawEmojiStatus;
    private final Text.TextMediaListener textMediaListener;
    private final int textSize;
    private final @Nullable ImageReceiver preview;
    private final @Nullable ImageReceiver imageReceiver;
    private final @Nullable GifReceiver gifReceiver;
    private final boolean needThemedColorFilter;
    private int lastDrawX, lastDrawY;
    private float lastDrawScale = 1f;
    private final @Nullable TdApi.Sticker sticker;
    private boolean ignoreDraw;
    private final int tgx101Badge;

    private EmojiStatusDrawable (@Nullable String sharedUsageId, Tdlib tdlib, @Nullable TdApi.User user, @Nullable View.OnClickListener clickListener, @Nullable TextColorSet textColorSet, Text.TextMediaListener textMediaListener, int defaultStarIconId, int textSize, int tgx101BadgeMode) {
      this.emojiStatus = makeText(sharedUsageId, tdlib, user, clickListener, textColorSet, textMediaListener, textSize);
      this.tgx101Badge = user != null && (tgx101BadgeMode == TGX101_BADGE_BOTH || (tgx101BadgeMode == TGX101_BADGE_SHARED && emojiStatus == null)) ? Tgx101Badges.of(user.id) : Tgx101Badges.NONE;
      this.needDrawEmojiStatus = user != null && (user.isPremium || tgx101Badge != Tgx101Badges.NONE);
      this.textSize = textSize;
      this.textColorSet = textColorSet;
      this.textMediaListener = textMediaListener;
      this.clickListener = clickListener;
      // the badge stands in for the plain premium star, as in the reference
      this.starDrawable = emojiStatus == null && needDrawEmojiStatus && tgx101Badge == Tgx101Badges.NONE ? Drawables.get(defaultStarIconId) : null;
      this.preview = null;
      this.imageReceiver = null;
      this.gifReceiver = null;
      this.needThemedColorFilter = false;
      this.sticker = null;
    }

    private EmojiStatusDrawable (View v, @Nullable String sharedUsageId, boolean isPremium, @Nullable TdApi.Sticker sticker, @Nullable View.OnClickListener clickListener, @Nullable TextColorSet textColorSet, int defaultStarIconId, int textSize) {
      this.emojiStatus = null;
      this.tgx101Badge = Tgx101Badges.NONE;
      this.needDrawEmojiStatus = isPremium;
      this.textSize = textSize;
      this.textColorSet = textColorSet;
      this.textMediaListener = null;
      this.clickListener = clickListener;
      this.starDrawable = needDrawEmojiStatus && (sticker == null || !TD.isFileLoaded(sticker.sticker)) ? Drawables.get(defaultStarIconId) : null;
      this.needThemedColorFilter = TD.needThemedColorFilter(sticker);
      this.sticker = sticker;

      if (sticker != null && TD.isFileLoaded(sticker.sticker)) {
        this.imageReceiver = new ImageReceiver(v, 0);
        this.gifReceiver = new GifReceiver(v);
        this.preview = new ImageReceiver(v, 0);
        if (Td.isAnimated(sticker.format)) {
          GifFile gifFile = new GifFile(null, sticker);
          gifFile.setScaleType(GifFile.FIT_CENTER);
          gifFile.setOptimizationMode(GifFile.OptimizationMode.EMOJI);
          gifFile.setRequestedSize(tgx101StatusSize(textSize));
          gifFile.tgx101SetExactSize();
          if (tgx101StatusesStill()) {
            gifFile.setIsStill(true);
          } else {
            gifFile.setRepeatCount(2);
            gifFile.setPlayOnceId(sharedUsageId);
          }
          gifReceiver.requestFile(gifFile);
        } else {
          ImageFile imageFile = new ImageFile(null, sticker.sticker);
          imageFile.setScaleType(GifFile.FIT_CENTER);
          imageReceiver.requestFile(imageFile);
        }
        if (sticker.thumbnail != null && TD.isFileLoaded(sticker.thumbnail.file)) {
          preview.requestFile(TD.toImageFile(null, sticker.thumbnail));
        }
      } else {
        this.preview = null;
        this.imageReceiver = null;
        this.gifReceiver = null;
      }
    }

    @Override
    public void performDestroy () {
      if (imageReceiver != null) {
        imageReceiver.destroy();
      }
      if (preview != null) {
        preview.destroy();
      }
      if (gifReceiver != null) {
        gifReceiver.destroy();
      }
    }

    public void setIgnoreDraw (boolean ignoreDraw) {
      this.ignoreDraw = ignoreDraw;
    }

    public void invalidateTextMedia () {
      if (emojiStatus != null) {
        textMediaListener.onInvalidateTextMedia(emojiStatus, null);
      }
    }

    public int getWidth () {
      if (imageReceiver != null) {
        return tgx101StatusSize(textSize);
      } else if (emojiStatus != null) {
        return tgx101StatusSize(textSize) + tgx101SecondWidth();
      } else if (needDrawEmojiStatus) {
        return tgx101StarWidth();
      }
      return 0;
    }

    public int getWidth (int offset) {
      if (imageReceiver != null) {
        return tgx101StatusSize(textSize) + offset;
      } else if (emojiStatus != null) {
        return tgx101StatusSize(textSize) + tgx101SecondWidth() + offset;
      } else if (needDrawEmojiStatus) {
        return tgx101StarWidth() + offset;
      }
      return 0;
    }

    // (user 2026-12-30, the call screen «не помещается… и смещено»): the call's star is 28 dp and was counted as 18 — its
    // right side was cut off by the name's edge, and it stood low
    private int tgx101StarWidth () {
      return starDrawable != null ? Math.max(Screen.dp(18f), starDrawable.getMinimumWidth()) : Screen.dp(18f);
    }

    /** the badge standing after an emoji status, with the gap between them */
    private int tgx101SecondWidth () {
      return tgx101Badge != Tgx101Badges.NONE ? Screen.dp(3f) + Screen.dp(18f) : 0;
    }

    private void tgx101DrawBadge (Canvas c, float x, int startY, float alpha) {
      Drawable d = Drawables.get(Tgx101Badges.icon(tgx101Badge));
      if (d == null) return;
      float scale = (float) Screen.dp(18f) / d.getMinimumWidth();
      int save = Views.save(c);
      c.translate(x, startY + (Screen.dp(textSize + 2) - Screen.dp(18f)) / 2f + Screen.dp(2f)); // by the middle of the letters
      c.scale(scale, scale);
      Drawables.draw(c, d, 0, 0, Tgx101Badges.paint(tgx101Badge, Theme.isDark() ? 0xffffffff : 0xff000000, alpha));
      Views.restore(c, save);
    }

    public void requestMedia (ComplexReceiver complexReceiver) {
      if (emojiStatus != null) {
        emojiStatus.requestMedia(complexReceiver, 0, 1);
      }
    }

    boolean isCapture;

    public boolean onTouchEvent (View v, MotionEvent e) {
      if (emojiStatus != null) {
        return emojiStatus.onTouchEvent(v, e);
      }

      int width = starDrawable != null ? starDrawable.getMinimumWidth() :
        imageReceiver != null ? imageReceiver.getWidth() : 0;
      int height = starDrawable != null ? starDrawable.getMinimumHeight() :
        imageReceiver != null ? imageReceiver.getHeight() : 0;

      if (clickListener == null || width == 0 || height == 0) return false;

      int touchX = (int) e.getX();
      int touchY = (int) e.getY();

      boolean isInside = (lastDrawX <= touchX) && (lastDrawY <= touchY) &&
        (touchX <= lastDrawX + width) &&
        (touchY <= lastDrawY + height);

      switch (e.getAction()) {
        case MotionEvent.ACTION_DOWN: {
          return isCapture = isInside;
        }
        case MotionEvent.ACTION_CANCEL: {
          boolean r = isCapture;
          isCapture = false;
          return r;
        }
        case MotionEvent.ACTION_MOVE: {
          if (isCapture) {
            if (Math.max(Math.abs(touchX - e.getX()), Math.abs(touchY - e.getY())) > Screen.getTouchSlop()) {
              isCapture = false;
            }
            return true;
          }
          return false;
        }
        case MotionEvent.ACTION_UP: {
          if (isCapture) {
            clickListener.onClick(v);
            isCapture = false;
            return true;
          }
          break;
        }
      }
      return isCapture;
    }

    public void draw (Canvas c, int startX, int startY, float alpha, ComplexReceiver emojiStatusReceiver) {
      draw(c, startX, startY, alpha, 1f, emojiStatusReceiver);
    }

    public void draw (Canvas c, int startX, int startY, float alpha, float scale, ComplexReceiver emojiStatusReceiver) {
      if (ignoreDraw) return;

      final boolean isScaled = scale != 1f;
      int restoreToCount = -1;
      if (isScaled) {
        restoreToCount = Views.save(c);
        c.scale(scale, scale, startX, startY);
      }
      lastDrawX = startX;
      lastDrawY = startY;
      lastDrawScale = scale;
      if (imageReceiver != null && gifReceiver != null && preview != null) {
        if (!needThemedColorFilter) {
          gifReceiver.disablePorterDuffColorFilter();
          imageReceiver.disablePorterDuffColorFilter();
          preview.disablePorterDuffColorFilter();
        } else if (textColorSet != null) {
          long complexColor = textColorSet.mediaTextComplexColor();
          Theme.applyComplexColor(gifReceiver, complexColor);
          Theme.applyComplexColor(imageReceiver, complexColor);
          Theme.applyComplexColor(preview, complexColor);
        } else {
          gifReceiver.setThemedPorterDuffColorId(ColorId.icon);
          imageReceiver.setThemedPorterDuffColorId(ColorId.icon);
          preview.setThemedPorterDuffColorId(ColorId.icon);
        }
        int size = tgx101StatusSize(textSize);
        // where the line's own emoji would be, as with an account that is loaded
        int top = startY + (org.thunderdog.challegram.util.text.Text.getLineHeight(Paints.robotoStyleProvider(textSize), true) - size) / 2 - Screen.dp(1.5f) + Screen.dp(TGX101_LOWER);
        imageReceiver.setBounds(startX, top, startX + size, top + size);
        preview.setBounds(startX, top, startX + size, top + size);
        gifReceiver.setBounds(startX, top, startX + size, top + size);
        if (!gifReceiver.isEmpty()) {
          if (gifReceiver.needPlaceholder()) {
            preview.draw(c);
          }
          gifReceiver.draw(c);
        } else if (!imageReceiver.isEmpty()) {
          if (imageReceiver.needPlaceholder()) {
            preview.draw(c);
          }
          imageReceiver.draw(c);
        }
      } else if (emojiStatus != null) {
        emojiStatus.draw(c, startX + (tgx101StatusSize(textSize) - emojiStatus.getWidth()) / 2, startY, null, alpha, emojiStatusReceiver);
        if (tgx101Badge != Tgx101Badges.NONE) {
          tgx101DrawBadge(c, startX + tgx101StatusSize(textSize) + Screen.dp(3f), startY, alpha);
        }
      } else if (tgx101Badge != Tgx101Badges.NONE) {
        tgx101DrawBadge(c, startX, startY, alpha);
      } else if (starDrawable != null && textColorSet != null) {
        long complexColor = textColorSet.mediaTextComplexColor();
        Paint p;
        if (Theme.isColorId(complexColor)) {
          p = PorterDuffPaint.get(Theme.extractColorValue(complexColor), alpha);
        } else {
          p = Paints.getPorterDuffPaint(ColorUtils.alphaColor(alpha, Theme.extractColorValue(complexColor)));
        }
        Drawables.draw(c, starDrawable, startX, startY + (Screen.dp(textSize + 2) - starDrawable.getMinimumHeight()) / 2f, p);
      }
      if (isScaled) {
        Views.restore(c, restoreToCount);
      }
    }

    public void onAppear () {
      if (emojiStatus != null) {
        TextMedia part = emojiStatus.getTextMediaFromLastPart();
        if (part != null) {
          part.rebuild();
        }
      }
    }
  }



  private static @Nullable Text makeText (@Nullable String sharedUsageId, Tdlib tdlib, @Nullable TdApi.User user, View.OnClickListener clickListener, TextColorSet textColorSet, Text.TextMediaListener textMediaListener, int textSize) {
    TdApi.FormattedText text = makeEmojiText(user);
    if (text == null) return null;

    Text result = new Text.Builder(tdlib, text, null, Screen.dp(1000), Paints.robotoStyleProvider(textSize), textColorSet, textMediaListener)
      .singleLine()
      .onClick(clickListener != null ? (v, a, b, c) -> {
        clickListener.onClick(v);
        return true;
      }: null)
      .build();

    TextMedia part = result.getTextMediaFromLastPart();
    if (part != null) {
      part.setIsEmojiStatus(sharedUsageId);
      part.tgx101SetStatusSize(tgx101StatusSize(textSize));
    }

    return result;
  }

  private static @Nullable TdApi.FormattedText makeEmojiText (@Nullable TdApi.User user) {
    if (user == null || user.emojiStatus == null) return null;

    long emojiStatusId = Td.customEmojiId(user.emojiStatus);
    TdApi.TextEntity emoji = new TdApi.TextEntity(0, 1, new TdApi.TextEntityTypeCustomEmoji(emojiStatusId));
    return new TdApi.FormattedText(EMOJI, new TdApi.TextEntity[] {emoji});
  }

  public static final String EMOJI = "*";
}
