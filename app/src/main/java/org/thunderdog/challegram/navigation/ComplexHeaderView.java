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
 * File created on 09/08/2015 at 22:00
 */
package org.thunderdog.challegram.navigation;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.style.ClickableSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.MediaCollectorDelegate;
import org.thunderdog.challegram.component.chat.ChatHeaderView;
import org.thunderdog.challegram.component.sticker.StickerPreviewView;
import org.thunderdog.challegram.component.sticker.StickerSmallView;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.loader.AvatarReceiver;
import android.view.MotionEvent;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.mediaview.MediaViewDelegate;
import org.thunderdog.challegram.mediaview.MediaViewThumbLocation;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibStatusManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Icons;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.PorterDuffPaint;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.SimpleMediaViewController;
import org.thunderdog.challegram.unsorted.Size;
import org.thunderdog.challegram.util.EmojiStatusHelper;
import org.thunderdog.challegram.util.OptionDelegate;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSet;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.widget.BaseView;
import org.thunderdog.challegram.widget.EmojiStatusInfoView;
import org.thunderdog.challegram.widget.PopupLayout;

import java.util.ArrayList;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ScrimUtil;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.Destroyable;
import me.vkryl.core.lambda.Future;

public class ComplexHeaderView extends BaseView implements RtlCheckListener, StickerPreviewView.PreviewCallback, StickerPreviewView.MenuStickerPreviewCallback, StretchyHeaderView, TextChangeDelegate, Destroyable, ColorSwitchPreparator, MediaCollectorDelegate, BaseView.CustomControllerProvider, TdlibStatusManager.HelperTarget, TGLegacyManager.EmojiLoadListener, HeaderView.OffsetChangeListener {
  private static final int FLAG_SHOW_LOCK = 1;
  private static final int FLAG_SHOW_MUTE = 1 << 1;
  private static final int FLAG_SHOW_VERIFY = 1 << 2;
  private static final int FLAG_PHOTO_OPEN_DISABLED = 1 << 4;
  private static final int FLAG_HAD_FULL_EXPAND = 1 << 7;
  private static final int FLAG_IGNORE_CUSTOM_HEIGHT = 1 << 10;
  private static final int FLAG_ALLOW_EMPTY_CLICK = 1 << 11;
  private static final int FLAG_CAUGHT = 1 << 12;
  private static final int FLAG_NEED_ARROW = 1 << 14;
  private static final int FLAG_NO_STATUS = 1 << 15;
  private static final int FLAG_IGNORE_MUTE = 1 << 16;
  private static final int FLAG_RED_HIGHLIGHT = 1 << 17;
  private static final int FLAG_NO_EXPAND = 1 << 18;
  private static final int FLAG_SHOW_SCAM = 1 << 19;
  private static final int FLAG_SHOW_FAKE = 1 << 20;
  private static final int FLAG_ALLOW_TITLE_CLICK = 1 << 21;

  protected float scaleFactor;

  private @NonNull final AvatarReceiver receiver;

  private final EmojiStatusHelper emojiStatusHelper;
  private String title, subtitle, expandedSubtitle;
  private static final float[] TGX101_TITLE_SIZES = {18f, 16.5f, 15.5f};
  private TextEntity[] subtitleEntities;
  private @Nullable Text trimmedTitle, trimmedTitleExpanded, trimmedSubtitle, trimmedSubtitleExpanded;
  private RectF trimmedTitleClickRect = new RectF();
  private RectF emojiStatusClickRect = new RectF();

  private float avatarAllowanceFactor, avatarCollapseFactor;
  private BoolAnimator avatarCollapseAnimator;

  private int flags;

  private final ViewController<?> parent;

  private Drawable arrowDrawable;
  private Drawable topShadow, bottomShadow;

  public ComplexHeaderView (Context context, @NonNull Tdlib tdlib, @Nullable ViewController<?> parent) {
    super(context, tdlib);
    setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    this.parent = parent;
    this.status = new TdlibStatusManager.Helper(UI.getContext(context), tdlib, this, parent);
    setUseDefaultClickListener(false);
    this.receiver = new AvatarReceiver(this);
    this.receiver.setDisplayFullSizeOnlyInFullScreen(true);
    this.emojiStatusHelper = new EmojiStatusHelper(tdlib, this, null);
    this.tgx101Tdlib = tdlib;
    this.tgx101PatternReceiver = new org.thunderdog.challegram.loader.ComplexReceiver(this);
    setCustomControllerProvider(this);
    TGLegacyManager.instance().addEmojiListener(this);
    setOnEmojiStatusClickListener(null);
  }

  public void setIgnoreDrawEmojiStatus (boolean ignoreDrawEmojiStatus) {
    emojiStatusHelper.setIgnoreDraw(ignoreDrawEmojiStatus);
    invalidate();
  }

  public void setOnEmojiStatusClickListener (View.OnClickListener clickListener) {
    if (clickListener == null) {
      emojiStatusHelper.setClickListener(v -> {
        if (!isCollapsed() && BitwiseUtils.hasFlag(flags, FLAG_ALLOW_TITLE_CLICK)) {
          onTitleClick();
        }
      });
      return;
    }
    emojiStatusHelper.setClickListener(clickListener);
  }

  public int getEmojiStatusLastDrawX () {
    return emojiStatusHelper.getLastDrawX();
  }

  public int getEmojiStatusLastDrawY () {
    return emojiStatusHelper.getLastDrawY();
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    emojiStatusHelper.attach();
    tgx101PatternReceiver.attach();
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    emojiStatusHelper.detach();
    tgx101PatternReceiver.detach();
  }

  protected final boolean hasSubtitle () {
    return this.subtitle != null;
  }

  public void setNoExpand (boolean noExpand) {
    if (setFlags(BitwiseUtils.setFlag(flags, FLAG_NO_EXPAND, noExpand))) {
      if (noExpand) {
        setAvatarAllowanceFactor(0f);
      }
    }
  }

  public void setUseRedHighlight (boolean useRedHighlight) {
    if (setFlags(BitwiseUtils.setFlag(flags, FLAG_RED_HIGHLIGHT, useRedHighlight))) {
      layoutTitle();
      invalidate();
    }
  }

  private void updateTopShadow () {
    if (topShadow != null) {
      topShadow.setBounds(0, 0, getMeasuredWidth(), currentHeaderOffset + (int) ((float) HeaderView.getSize(false)) + Size.getHeaderPlayerSize());
    }
  }

  private int getBottomShadowSize () {
    return (int) ((float) ((Screen.dp(28f) + Screen.dp(5f) + getTitleHeight() + Screen.dp(8f)) + Screen.dp(14f)) * (1f / .9f));
    // return (int) ((float) Screen.dp(78f) + getMultiLineAddition());
  }

  private void updateBottomShadow () {
    if (bottomShadow != null) {
      bottomShadow.setBounds(0, 0, getMeasuredWidth(), getBottomShadowSize());
    }
  }

  private Drawable getTopShadow () {
    if (topShadow == null) {
      topShadow = ScrimUtil.makeCubicGradientScrimDrawable(0x77000000, 2, Gravity.TOP, false);
      updateTopShadow();
    }
    return topShadow;
  }

  private Drawable getBottomShadow () {
    if (bottomShadow == null) {
      bottomShadow = ScrimUtil.makeCubicGradientScrimDrawable(0x66000000, 2, Gravity.BOTTOM, false);
      updateBottomShadow();
    }
    return bottomShadow;
  }

  private void setCollapseAvatar (boolean collapse, boolean animated) {
    boolean curCollapse = avatarCollapseAnimator != null && avatarCollapseAnimator.getValue();
    if (curCollapse != collapse) {
      if (avatarCollapseAnimator == null) {
        avatarCollapseAnimator = new BoolAnimator(0, (id, factor, fraction, callee) -> {
          if (avatarCollapseFactor != factor) {
            int oldTextMaxWidth = getCheckTextMaxWidth();
            avatarCollapseFactor = factor;
            if (avatarExpandListener != null) {
              avatarExpandListener.onAvatarExpandFactorChanged(this, getAvatarExpandFactor(), true, avatarAllowanceFactor, avatarCollapseFactor);
            }
            layoutTextsIfNeeded(oldTextMaxWidth);
            invalidate();
          }
        }, AnimatorUtils.DECELERATE_INTERPOLATOR, 220l, false);
      }
      avatarCollapseAnimator.setValue(collapse, animated && avatarAllowanceFactor != 0f);
    }
  }

  private float tgx101CollapseAt = -1f;
  private int tgx101CollapseAtFor;

  /** the scale factor where the avatar used to flip to the small circle; found once per header size */
  private float tgx101CollapsePoint () {
    int key = currentHeaderOffset * 31 + (int) getMultiLineAddition();
    if (tgx101CollapseAt < 0f || tgx101CollapseAtFor != key) {
      float lo = 0f, hi = 1f;
      for (int i = 0; i < 14; i++) {
        float mid = (lo + hi) / 2f;
        if (wouldCollapse(mid)) lo = mid; else hi = mid;
      }
      tgx101CollapseAt = hi;
      tgx101CollapseAtFor = key;
    }
    return tgx101CollapseAt;
  }

  private void tgx101FollowCollapse (float scaleFactor) {
    float at = tgx101CollapsePoint();
    float band = .22f;
    float f = MathUtils.clamp((at + band - scaleFactor) / (band * 2f));
    f = f * f * (3f - 2f * f); // smoothstep: eases in and out of the change
    boolean collapse = f >= .5f;
    if (avatarCollapseAnimator == null || avatarCollapseAnimator.getValue() != collapse) {
      setCollapseAvatar(collapse, false);
    }
    if (avatarCollapseFactor != f) {
      int oldTextMaxWidth = getCheckTextMaxWidth();
      avatarCollapseFactor = f;
      if (avatarExpandListener != null) {
        avatarExpandListener.onAvatarExpandFactorChanged(this, getAvatarExpandFactor(), true, avatarAllowanceFactor, avatarCollapseFactor);
      }
      layoutTextsIfNeeded(oldTextMaxWidth);
      invalidate();
    }
  }

  private int currentHeaderOffset;

  @Override
  public void onHeaderOffsetChanged (HeaderView headerView, int newOffset) {
    if (this.currentHeaderOffset != newOffset) {
      this.currentHeaderOffset = newOffset;
      updateTopShadow();
      layoutReceiver();
      invalidate();
    }
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    invalidate();
  }

  @Override
  public void checkRtl () {
    invalidate();
  }

  public void initWithController (ViewController<?> themeProvider, boolean addListener) {
    int colorId = themeProvider.getHeaderTextColorId();
    setTextColor(Theme.getColor(colorId));
    if (addListener)
      themeProvider.addThemeTextColorListener(this, colorId);
  }

  public void setNoStatus (boolean noStatus) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_NO_STATUS, noStatus);
  }

  public void setNeedArrow (boolean needArrow) {
    boolean prevNeedArrow = (flags & FLAG_NEED_ARROW) != 0;
    if (prevNeedArrow != needArrow) {
      if (needArrow && arrowDrawable == null) {
        arrowDrawable = Drawables.get(getResources(), R.drawable.round_keyboard_arrow_right_24);
      }
      this.flags = BitwiseUtils.setFlag(flags, FLAG_NEED_ARROW, needArrow);
      layoutTexts();
      invalidate();
    }
  }

  public void setPhotoOpenDisabled (boolean isDisabled) {
    this.flags = BitwiseUtils.setFlag(this.flags, FLAG_PHOTO_OPEN_DISABLED, isDisabled);
  }

  @Override
  public void performDestroy () {
    pause();
    tgx101PatternReceiver.performDestroy();
    TGLegacyManager.instance().removeEmojiListener(this);
  }

  public void pause () {
    if (status != null) {
      status.detachFromAnyChat();
    }
    if (receiver != null) {
      receiver.clear();
    }
  }

  // Public utils

  private boolean hasTrimmedText () {
    return (trimmedTitle != null && trimmedTitle.isEllipsized()) || (trimmedSubtitle != null && trimmedSubtitle.isEllipsized());
  }

  private void setHadFullExpand () {
    int oldTextMaxWidth = getCheckTextMaxWidth();
    if (setFlags(BitwiseUtils.setFlag(flags, FLAG_HAD_FULL_EXPAND, true)) && layoutTextsIfNeeded(oldTextMaxWidth)) {
      invalidate();
    }
  }

  private boolean wouldCollapse (float scaleFactor) {
    int headerHeight = calculateHeaderHeight(scaleFactor);
    return
      (headerHeight <= currentHeaderOffset + Size.getHeaderPortraitSize() + Size.getHeaderDrawerSize()) ||
      (headerHeight - Screen.dp(58f) - (int) getMultiLineAddition()) < currentHeaderOffset + HeaderView.getSize(false) * .7f;
  }

  @Override
  public void setScaleFactor (float scaleFactor, float fromFactor, float toScaleFactor, boolean byScroll) {
    if (scaleFactor == 1f) {
      setHadFullExpand();
    }
    if (this.scaleFactor != scaleFactor) {
      int oldTextMaxWidth = getCheckTextMaxWidth();
      this.scaleFactor = scaleFactor;
      if (!BitwiseUtils.hasFlag(flags, FLAG_NO_EXPAND)) {
        if (!byScroll) {
          if (wouldCollapse(fromFactor) == wouldCollapse(toScaleFactor)) {
            setAvatarAllowanceFactor(1f);
            setCollapseAvatar(wouldCollapse(scaleFactor), false);
          } else if (scaleFactor == toScaleFactor || fromFactor == toScaleFactor) {
            setAvatarAllowanceFactor(1f);
            setCollapseAvatar(wouldCollapse(scaleFactor), false);
          } else if (fromFactor < toScaleFactor) {
            float allowance = (scaleFactor - fromFactor) / (toScaleFactor - fromFactor);
            setAvatarAllowanceFactor(allowance);
            setCollapseAvatar(wouldCollapse(toScaleFactor), false);
          } else {
            float allowance = (scaleFactor - toScaleFactor) / (fromFactor - toScaleFactor);
            setAvatarAllowanceFactor(allowance);
            setCollapseAvatar(wouldCollapse(fromFactor), false);
          }
        } else {
          // TGx101 (user 2026-11-25 «за один свайп происходит 4 анимации», mockup «Профиль: одно движение»): the big photo
          // turns into the small circle along the swipe itself, over a band round the point where it used to flip, and
          // stands where the finger stops — no 220 ms animation started at a threshold (the green went in a frame and the
          // letters burst out)
          tgx101FollowCollapse(scaleFactor);
        }
      }
      layoutTextsIfNeeded(oldTextMaxWidth);
      invalidate();
    }
  }

  public interface AvatarFactorChangeListener {
    void onAvatarExpandFactorChanged (ComplexHeaderView headerView, float expandFactor, boolean byCollapse, float allowanceFactor, float collapseFactor);
  }

  private AvatarFactorChangeListener avatarExpandListener;

  public void setAvatarExpandListener (AvatarFactorChangeListener avatarExpandListener) {
    this.avatarExpandListener = avatarExpandListener;
  }

  public boolean isCollapsed () {
    return avatarCollapseAnimator != null && avatarCollapseAnimator.getValue();
  }

  private void setAvatarAllowanceFactor (float factor) {
    if (this.avatarAllowanceFactor != factor) {
      this.avatarAllowanceFactor = factor;
      if (avatarExpandListener != null) {
        avatarExpandListener.onAvatarExpandFactorChanged(this, getAvatarExpandFactor(), false, avatarAllowanceFactor, avatarCollapseFactor);
      }
      invalidate();
    }
  }

  public float getAvatarExpandFactor () {
    return avatarAllowanceFactor * (1f - avatarCollapseFactor);
  }

  private boolean setFlags (int flags) {
    if (this.flags != flags) {
      this.flags = flags;
      return true;
    }
    return false;
  }

  public void setShowMute (boolean showMute) {
    if (setFlags(BitwiseUtils.setFlag(flags, FLAG_SHOW_MUTE, showMute))) {
      layoutTitle();
      invalidate();
    }
  }

  // TGx101 (user 2026-12-24, mockup «Поддержка PlumaGram»): a supporter's badge after the name and its other icons
  private int tgx101Badge;
  private View.OnClickListener tgx101BadgeClick;
  private final RectF tgx101BadgeClickRect = new RectF();

  public void setTgx101Badge (int badge, View.OnClickListener onClick) {
    this.tgx101BadgeClick = onClick;
    if (this.tgx101Badge != badge) {
      this.tgx101Badge = badge;
      tgx101BadgeClickRect.setEmpty();
      layoutTitle();
      invalidate();
    }
  }

  private boolean tgx101Cake;

  /** the person's birthday is today: a cake after the name */
  public void setTgx101Cake (boolean cake) {
    if (this.tgx101Cake != cake) {
      this.tgx101Cake = cake;
      layoutTitle();
      invalidate();
    }
  }

  private int tgx101BadgeWidth () {
    return (tgx101Badge != 0 ? Screen.dp(24f) : 0) + (tgx101Cake ? Screen.dp(24f) : 0);
  }

  private boolean tgx101OnBadge (float x, float y) {
    return tgx101Badge != 0 && tgx101BadgeClick != null && tgx101BadgeClickRect.contains(x, y);
  }

  public void setShowVerify (boolean showVerify) {
    if (setFlags(BitwiseUtils.setFlag(flags, FLAG_SHOW_VERIFY, showVerify))) {
      layoutTitle();
      invalidate();
    }
  }

  public void setShowScam (boolean showScam) {
    if (setFlags(BitwiseUtils.setFlag(flags, FLAG_SHOW_SCAM, showScam))) {
      layoutTitle();
      invalidate();
    }
  }

  public void setShowFake (boolean showFake) {
    if (setFlags(BitwiseUtils.setFlag(flags, FLAG_SHOW_FAKE, showFake))) {
      layoutTitle();
      invalidate();
    }
  }

  public void setShowLock (boolean showLock) {
    if (setFlags(BitwiseUtils.setFlag(flags, FLAG_SHOW_LOCK, showLock))) {
      layoutTitle();
      invalidate();
    }
  }

  public boolean getShowMute () {
    return (flags & FLAG_SHOW_MUTE) != 0;
  }

  public void setText (@StringRes int titleResId, @StringRes int subtitleResId) {
    setText(Lang.getString(titleResId), Lang.getString(subtitleResId));
  }

  public void setText (String text, CharSequence subtext) {
    this.title = text;
    this.subtitle = StringUtils.isEmpty(subtext) ? null : subtext.toString();
    TdApi.TextEntity[] entities = this.subtitle != null ? TD.toEntities(subtext, false) : null;
    this.subtitleEntities = entities != null ? TextEntity.valueOf(tdlib, this.subtitle, entities, null) : null;
    buildLayout();
    invalidate();
  }

  public void setEmojiStatus (TdApi.User user) {
    emojiStatusHelper.updateEmoji(tdlib, user, getTitleColorSet(), R.drawable.baseline_premium_star_16, 18);
    emojiStatusHelper.invalidateEmojiStatusReceiver(trimmedTitleExpanded, null);
    buildLayout();
    invalidate();
  }

  public void setExpandedSubtitle (CharSequence expandedSubtitleCs) {
    String expandedSubtitle = expandedSubtitleCs != null ? expandedSubtitleCs.toString() : null;
    if ((this.expandedSubtitle == null) != (expandedSubtitle == null) || (expandedSubtitle != null && !expandedSubtitle.equals(this.expandedSubtitle))) {
      this.expandedSubtitle = expandedSubtitle;
      layoutSubtext();
      invalidate();
    }
  }

  public void setTitle (String title) {
    setText(title, subtitle);
  }

  public void setSubtitle (CharSequence subtitle) {
    setText(title, subtitle);
  }

  private int innerLeftMargin, innerRightMargin, innerRightMarginStart = -1;

  private int getInnerRightMargin () {
    return !BitwiseUtils.hasFlag(flags, FLAG_HAD_FULL_EXPAND) && innerRightMarginStart != -1 ? innerRightMarginStart : innerRightMargin;
  }

  public void setInnerRightMarginStart (int rightMarginStart) {
    if (this.innerRightMarginStart != rightMarginStart) {
      int oldTextMaxWidth = getCheckTextMaxWidth();
      this.innerRightMarginStart = rightMarginStart;
      if (layoutTextsIfNeeded(oldTextMaxWidth)) {
        invalidate();
      }
    }
  }

  public void setInnerRightMargin (int rightMargin) {
    setInnerMargins(this.innerLeftMargin, rightMargin);
  }

  public void setInnerMargins (int leftMargin, int rightMargin) {
    if (this.innerLeftMargin != leftMargin) {
      this.innerLeftMargin = leftMargin;
      this.innerRightMargin = rightMargin;
      buildLayout();
    } else if (this.innerRightMargin != rightMargin) {
      int oldTextWidth = getCheckTextMaxWidth();
      this.innerRightMargin = rightMargin;
      if (layoutTextsIfNeeded(oldTextWidth)) {
        invalidate();
      }
    }
  }

  // Position calculation

  // Receiver utils

  private int calculateHeaderHeight () {
    return calculateHeaderHeight(scaleFactor);
  }

  private int calculateHeaderHeight (float scaleFactor) {
    return currentHeaderOffset + HeaderView.getSize(false) + (int) ((HeaderView.getBigSize(false) - HeaderView.getSize(false)) * scaleFactor);
  }

  private float calculateRealScaleFactor () {
    final int startY = Screen.dp(144f) - HeaderView.getSize(false);
    final int currentHeight = calculateHeaderHeight() - currentHeaderOffset - HeaderView.getSize(false);
    if (startY < currentHeight) {
      return 1f;
    }
    return (float) currentHeight / (float) startY;
  }

  // TGx101 (user 2026-12-05 «фон для профиля как в офф.», approved mockup): the profile's background emoji in rings
  // around the photo — brighter near it, fading outwards; it follows the photo as the header folds and fades with it
  private final Tdlib tgx101Tdlib;
  private final org.thunderdog.challegram.loader.ComplexReceiver tgx101PatternReceiver;
  private Text tgx101Pattern;
  private int tgx101OwnColor;

  /** the header's own colour (a profile's), 0 when it's the theme's */
  public void setTgx101OwnColor (int color) {
    tgx101OwnColor = color;
  }

  private long tgx101PatternEmojiId;
  // ring radius in photo radii, count, size dp, alpha, angle offset
  private static final float[][] TGX101_RINGS = {
    {1.5f, 6, 17f, .42f, 0f}, {2.25f, 8, 15f, .26f, 22.5f}, {3.05f, 10, 13f, .14f, 9f}
  };

  public void setTgx101Pattern (long emojiId) {
    if (tgx101PatternEmojiId == emojiId) return;
    tgx101PatternEmojiId = emojiId;
    if (emojiId == 0) {
      tgx101Pattern = null;
      tgx101PatternReceiver.clear();
      invalidate();
      return;
    }
    String emoji = "\u2B50";
    TdApi.FormattedText text = new TdApi.FormattedText(emoji, new TdApi.TextEntity[] {
      new TdApi.TextEntity(0, emoji.length(), new TdApi.TextEntityTypeCustomEmoji(emojiId))
    });
    TextColorSet colors = () -> Color.WHITE;
    tgx101Pattern = new Text.Builder(text.text, Screen.dp(100f), org.thunderdog.challegram.tool.Paints.robotoStyleProvider(16f), colors)
      .singleLine()
      .entities(TextEntity.valueOf(tgx101Tdlib, text, null), (t, specificMedia) -> {
        if (t == tgx101Pattern && !t.invalidateMediaContent(tgx101PatternReceiver, specificMedia)) {
          t.requestMedia(tgx101PatternReceiver);
        }
        invalidate();
      })
      .build();
    tgx101Pattern.requestMedia(tgx101PatternReceiver);
    invalidate();
  }

  private void tgx101DrawPattern (Canvas c, float scaleFactor, float expandFactor) {
    Text pattern = tgx101Pattern;
    if (pattern == null || pattern.getWidth() <= 0 || expandFactor >= 1f) return;
    float fade = (1f - expandFactor) * (.35f + .65f * scaleFactor);
    if (fade <= 0f) return;
    float cx = receiver.centerX(), cy = receiver.centerY();
    float r = (receiver.getRight() - receiver.getLeft()) / 2f;
    float own = Math.max(1, pattern.getHeight());
    for (float[] ring : TGX101_RINGS) {
      int count = (int) ring[1];
      float size = Screen.dp(ring[2]) * (.7f + .3f * scaleFactor);
      float scale = size / own;
      for (int i = 0; i < count; i++) {
        double a = Math.toRadians(ring[4] + 360f * i / count);
        float x = cx + (float) Math.cos(a) * r * ring[0];
        float y = cy + (float) Math.sin(a) * r * ring[0];
        int one = Views.save(c);
        c.translate(x - pattern.getWidth() * scale / 2f, y - own * scale / 2f);
        c.scale(scale, scale);
        pattern.draw(c, 0, pattern.getWidth(), 0, 0, null, ring[3] * fade, tgx101PatternReceiver);
        Views.restore(c, one);
      }
    }
  }

  private void layoutReceiver () {
    float baseRadius = Screen.dp(getBaseAvatarRadiusDp());
    float baseCenterX = innerLeftMargin + Screen.dp(4f) + baseRadius;
    float baseCenterY = currentHeaderOffset + HeaderView.getSize(false) / 2;

    float scaleFactor = calculateRealScaleFactor();

    if (scaleFactor != 0f) {
      baseCenterX += -Screen.dp(33f) * scaleFactor;
      baseCenterY += Screen.dp(64f) * scaleFactor;
      baseRadius += Screen.dp(10f) * scaleFactor;
    }

    float expandFactor = getAvatarExpandFactor();
    int viewCenterX = getMeasuredWidth() / 2;
    int viewCenterY = currentHeaderOffset + (calculateHeaderHeight() - currentHeaderOffset) / 2;
    // avatarReceiver.setRadius(Math.round(baseRadius * (1f - expandFactor)));
    receiver.forceFullScreen(expandFactor != 0f, expandFactor);

    baseRadius += (viewCenterX - baseRadius) * expandFactor;
    baseCenterX += (viewCenterX - baseCenterX) * expandFactor;
    baseCenterY += (viewCenterY - baseCenterY) * expandFactor;
    receiver.setBounds(Math.round(baseCenterX - baseRadius), Math.round(baseCenterY - baseRadius), Math.round(baseCenterX + baseRadius), Math.round(baseCenterY + baseRadius));
  }

  // Private utils

  public void setIgnoreCustomHeight () {
    this.flags |= FLAG_IGNORE_CUSTOM_HEIGHT;
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    buildLayout();
  }

  @Override
  protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
    super.onLayout(changed, left, top, right, bottom);
    if (changed) {
      buildLayout();
    }
  }

  // Layout utils

  private static int getMutePadding () {
    return Screen.dp(1f);
  }

  private void buildLayout () {
    updateTopShadow();
    updateBottomShadow();
    layoutReceiver();
    layoutTexts();
    invalidate();
  }

  private int getCheckTextMaxWidth () {
    return getCurrentScaledTextMaxWidth();
  }

  private boolean layoutTextsIfNeeded (int oldTextMaxWidth) {
    int newTextMaxWidth = getCheckTextMaxWidth();
    if (newTextMaxWidth < oldTextMaxWidth || (newTextMaxWidth > oldTextMaxWidth && hasTrimmedText())) {
      layoutTexts();
      return true;
    }
    return false;
  }

  private void layoutTexts () {
    layoutTitle();
    layoutSubtext();
    layoutChatAction();
  }

  private int getBaseTextMaxWidth () {
    return Math.max(0, getMeasuredWidth() - (innerLeftMargin + getInnerRightMargin()) - Screen.dp(4f) - Screen.dp(getBaseAvatarRadiusDp()) * 2 - Screen.dp(9f));
  }

  private int getScaledTextMaxWidth () {
    return (int) ((float) (getBaseTextMaxWidth() + Screen.dp(11f) + getInnerRightMargin()) / 1.1f);
  }

  private int getCurrentScaledTextMaxWidth () {
    // return getBaseTextMaxWidth() + (int) Math.ceil((float) (getScaledTextMaxWidth() - getBaseTextMaxWidth()) * scaleFactor);
    return Math.min(getBaseTextMaxWidth(), getScaledTextMaxWidth());
  }

  private int getExpandedMaxTextWidth () {
    return (int) ((float) (getMeasuredWidth() - Screen.dp(11f) * 2) / avatarTextScale) - (BitwiseUtils.hasFlag(flags, FLAG_SHOW_VERIFY) ? Screen.dp(20f) : 0) - tgx101BadgeWidth();
  }

  /*private int calculateTextMaxWidth (boolean allowScale) {
    float avatarExpandFactor = getAvatarExpandFactor();
    int baseMaxTextWidth = getMeasuredWidth() - (innerLeftMargin + innerRightMargin) - Screen.dp(4f) - Screen.dp(getBaseAvatarRadiusDp()) * 2 - Screen.dp(9f);
    if (scaleFactor != 0f) {
      baseMaxTextWidth += (Screen.dp(11f) + innerRightMargin) * scaleFactor;
    }
    if (avatarExpandFactor != 0f) {
      baseMaxTextWidth += (getExpandedMaxTextWidth() - baseMaxTextWidth) * avatarExpandFactor;
    }
    if (allowScale) {
      float textScaleFactor = U.fromTo(1f + scaleFactor * .1f, avatarTextScale, avatarExpandFactor);
      if (textScaleFactor != 1f) {
        baseMaxTextWidth = (int) Math.ceil((float) baseMaxTextWidth / textScaleFactor);
      }
    }
    return Math.max(0, baseMaxTextWidth);
  }*/

  private static final float DEFAULT_AVATAR_TEXT_SCALE = 1.3f;
  private float avatarTextScale = DEFAULT_AVATAR_TEXT_SCALE;
  private int additionalTextEndPadding;

  private void layoutTitle () {
    if (StringUtils.isEmpty(title)) {
      trimmedTitle = trimmedTitleExpanded = null;
    } else {
      final boolean showScam = (flags & FLAG_SHOW_SCAM) != 0;
      final boolean showFake = (flags & FLAG_SHOW_FAKE) != 0;

      if (showFake || showScam) {
        additionalTextEndPadding = getOutlinedWidth(Lang.getString(showFake ? R.string.FakeMark : R.string.ScamMark));
      } else {
        additionalTextEndPadding = 0;
      }

      if (emojiStatusHelper.needDrawEmojiStatus()) {
        additionalTextEndPadding += emojiStatusHelper.getWidth();
      }

      avatarTextScale = DEFAULT_AVATAR_TEXT_SCALE;
      // TGx101: a long title (e.g. a channel name next to the verified and mute icons) first shrinks down to ~85 %, then gets «…»
      for (float titleSize : TGX101_TITLE_SIZES) {
        trimmedTitle = new Text.Builder(title, getCurrentScaledTextMaxWidth() - additionalTextEndPadding, Paints.robotoStyleProvider(titleSize), getTitleColorSet())
          .lineWidthProvider((lineIndex, y, defaultMaxWidth, lineHeight) -> defaultMaxWidth - getTextOffsetLeft() - getTextOffsetRight())
          .lineMarginProvider((lineIndex, y, defaultMaxWidth, lineHeight) -> lineIndex == 0 ? getTextOffsetLeft() : 0)
          .singleLine()
          .clipTextArea()
          .allBold()
          .build();
        if (!trimmedTitle.isEllipsized()) {
          break;
        }
      }
      trimmedTitleExpanded = null;
      if (trimmedTitle.isEllipsized()) {
        int maxLineCount = 2;
        do {
          trimmedTitleExpanded = new Text.Builder(title, getExpandedMaxTextWidth() - additionalTextEndPadding, Paints.robotoStyleProvider(18), getTitleColorSet())
            .lineMarginProvider((lineIndex, y, defaultMaxWidth, lineHeight) -> lineIndex == 0 ? getTextOffsetLeft() : 0)
            .maxLineCount(maxLineCount)
            .clipTextArea()
            .allBold()
            .build();
          if (!trimmedTitleExpanded.isEllipsized()) {
            break;
          }
          if (maxLineCount == 2) {
            maxLineCount++;
          }
          avatarTextScale -= .05f;
        } while (true);
      }
      updateBottomShadow();
    }
  }

  private void layoutSubtext () {
    if (StringUtils.isEmpty(subtitle)) {
      trimmedSubtitle = trimmedSubtitleExpanded = null;
    } else {
      TextColorSet colorSet = this::getSubtitleColor;
      trimmedSubtitle = new Text.Builder(subtitle, getCurrentScaledTextMaxWidth(), Paints.robotoStyleProvider(14), colorSet)
        .singleLine()
        .entities(subtitleEntities, null)
        .build();
      if (trimmedSubtitle.isEllipsized() || (expandedSubtitle != null && !expandedSubtitle.equals(subtitle))) {
        trimmedSubtitleExpanded = new Text.Builder(expandedSubtitle != null ? expandedSubtitle : subtitle, getExpandedMaxTextWidth(), Paints.robotoStyleProvider(14), colorSet)
          .singleLine()
          .entities(expandedSubtitle != null ? null /*TODO*/ : subtitleEntities, null)
          .build();
      } else {
        trimmedSubtitleExpanded = null;
      }
    }
  }

  private TextColorSet getTitleColorSet () {
    return new TextColorSet() {
      @Override
      public int defaultTextColor () {
        return getTitleColor();
      }

      @Override
      public long mediaTextComplexColor () {
        if (getAvatarExpandFactor() == 1f) {
          return Theme.newComplexColor(true, ColorId.white);
        } else {
          int color = titleColor == Theme.headerTextColor() || tgx101OwnColor != 0 ? EmojiStatusHelper.tgx101StatusColor(tgx101OwnColor != 0 ? tgx101OwnColor : Theme.headerColor(), titleColor) : ColorUtils.alphaColor(.78f, titleColor);
          return Theme.newComplexColor(false, ColorUtils.fromToArgb(color, Color.WHITE, getAvatarExpandFactor()));
        }
      }
    };
  }

  private int getTypingColor () {
    float darkness = Theme.getDarkFactor();
    if (darkness == 0f) {
      if (this instanceof ChatHeaderView) {
        return Theme.headerTextColor();
      } else {
        return ColorUtils.color(0xff, (subtitleColor & 0x00ffffff));
      }
    } else if (darkness == 1f) {
      return Theme.chatListActionColor();
    } else {
      return ColorUtils.fromToArgb(this instanceof ChatHeaderView ? Theme.headerTextColor() : ColorUtils.color(0xff, (subtitleColor & 0x00ffffff)), Theme.chatListActionColor(), darkness);
    }
  }

  @Override
  public final void prepareColorChangers (int fromColor, int toColor) { }

  public static int subtitleColor (int headerColor) {
    return ColorUtils.alphaColor(Theme.getSubtitleAlpha(), headerColor);
  }

  private int titleColor = Color.WHITE, subtitleColor = ColorUtils.alphaColor(Theme.getSubtitleAlpha(), Color.WHITE);

  @Override
  public final void setTextColor (int textColor) {
    titleColor = textColor;
    subtitleColor = subtitleColor(textColor);
    invalidate();
  }

  public void setTextColors (int textColor, int subtitleColor) {
    this.titleColor = textColor;
    this.subtitleColor = subtitleColor;
    invalidate();
  }

  private float muteFadeFactor;

  public void setMuteFadeFactor (float factor) {
    if (this.muteFadeFactor != factor) {
      this.muteFadeFactor = factor;
      if (BitwiseUtils.hasFlag(flags, FLAG_SHOW_MUTE) && !BitwiseUtils.hasFlag(flags, FLAG_IGNORE_MUTE)) {
        invalidate();
      }
    }
  }

  // Drawing

  private static final int LOCK_ICON = R.drawable.deproko_baseline_lock_24;

  private int getTextOffsetLeft () {
    return (flags & FLAG_SHOW_LOCK) != 0 ? Screen.dp(16f) : 0;
  }

  public static float getBaseAvatarRadiusDp () {
    return 20.5f;
  }

  public void setIgnoreMute (boolean ignoreMute) {
    if (setFlags(BitwiseUtils.setFlag(flags, FLAG_IGNORE_MUTE, ignoreMute)) && BitwiseUtils.hasFlag(flags, FLAG_SHOW_MUTE)) {
      layoutTitle();
      invalidate();
    }
  }

  private int getTextOffsetRight () {
    int right = tgx101BadgeWidth();
    if ((flags & FLAG_SHOW_VERIFY) != 0) {
      right += Screen.dp(20f);
    }
    if ((flags & FLAG_SHOW_MUTE) != 0 && (flags & FLAG_IGNORE_MUTE) == 0) {
      right += getMutePadding() + Icons.getChatMuteDrawableWidth();
    }
    return right;
  }

  public MediaViewThumbLocation getThumbLocation () {
    MediaViewThumbLocation location = new MediaViewThumbLocation();
    location.set(receiver.getLeft(), receiver.getTop(), receiver.getRight(), receiver.getBottom());
    location.setClip(0, Math.max(-receiver.getTop(), 0), 0, Math.max(0, receiver.getBottom() - calculateHeaderHeight()));
    float radius = receiver.getDisplayRadius();
    location.setColorId(ColorId.headerBackground);
    location.setRoundings(radius, radius, radius, radius);
    return location;
  }

  private static final float VERIFY_ALPHA = .7f;

  private static float invert (float x, int viewWidth, float itemWidth) {
    return Lang.rtl() ? viewWidth - x - itemWidth : x;
  }

  private float getMultiLineAddition () {
    return (trimmedTitleExpanded != null && trimmedTitle != null ? (trimmedTitleExpanded.getHeight() - trimmedTitle.getHeight()) * avatarTextScale : 0);
  }

  private int getTitleHeight () {
    return (int) ((float) (trimmedTitleExpanded != null ? trimmedTitleExpanded.getHeight() : trimmedTitle != null ? trimmedTitle.getHeight() : 0) * avatarTextScale);
  }

  private int getTitleColor () {
    return ColorUtils.fromToArgb(this.titleColor, Color.WHITE, getAvatarExpandFactor());
  }

  private int getSubtitleColor () {
    return ColorUtils.fromToArgb(this.subtitleColor, ColorUtils.alphaColor(Theme.getSubtitleAlpha(), Color.WHITE), getAvatarExpandFactor());
  }

  // TGx101: "1/N" badge when the profile has several photos (tap opens the viewer where they can be swiped)
  private int tgx101PhotoCount;

  public void setTgx101PhotoCount (int count) {
    if (this.tgx101PhotoCount != count) {
      this.tgx101PhotoCount = count;
      invalidate();
    }
  }

  // TGx101 (user 2026-10-26 «фото в профиле должны листаться по свайпу сразу, как в офф.»): with the photo open
  // wide, a sideways swipe shows the next / previous one right in the header
  private @Nullable TdApi.ChatPhoto[] tgx101Photos;
  private long tgx101PhotosChatId;
  private int tgx101PhotoIndex;
  private float tgx101DownX, tgx101DownY;
  private boolean tgx101Swiping;

  public void setTgx101Photos (long chatId, @Nullable TdApi.ChatPhoto[] photos) {
    this.tgx101PhotosChatId = chatId;
    this.tgx101Photos = photos;
    this.tgx101PhotoIndex = 0;
  }

  /** the photo swiped to in the header, when it isn't the main one — the viewer opens on it */
  public @Nullable TdApi.ChatPhoto tgx101SwipedPhoto () {
    return tgx101Photos != null && tgx101PhotoIndex > 0 && tgx101PhotoIndex < tgx101Photos.length ? tgx101Photos[tgx101PhotoIndex] : null;
  }

  public boolean tgx101CanSwipePhotos () {
    return tgx101Photos != null && tgx101Photos.length > 1 && getAvatarExpandFactor() >= .5f;
  }

  private boolean tgx101SwipeTouch (MotionEvent e) {
    if (tgx101Photos == null || tgx101Photos.length < 2 || getAvatarExpandFactor() < .5f) return false;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        tgx101DownX = e.getX();
        tgx101DownY = e.getY();
        tgx101Swiping = false;
        return false;
      case MotionEvent.ACTION_MOVE: {
        float dx = e.getX() - tgx101DownX, dy = e.getY() - tgx101DownY;
        if (!tgx101Swiping && Math.abs(dx) > Screen.dp(24f) && Math.abs(dx) > Math.abs(dy) * 1.5f) {
          tgx101Swiping = true;
          if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
          MotionEvent cancel = MotionEvent.obtain(e);
          cancel.setAction(MotionEvent.ACTION_CANCEL);
          super.onTouchEvent(cancel);
          cancel.recycle();
        }
        return tgx101Swiping;
      }
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL: {
        if (!tgx101Swiping) return false;
        tgx101Swiping = false;
        float dx = e.getX() - tgx101DownX;
        if (e.getActionMasked() == MotionEvent.ACTION_UP) tgx101ShowPhoto(tgx101PhotoIndex + (dx < 0 ? 1 : -1));
        return true;
      }
    }
    return tgx101Swiping;
  }

  private void tgx101ShowPhoto (int index) {
    if (tgx101Photos == null) return;
    int n = tgx101Photos.length;
    index = ((index % n) + n) % n;
    if (index == tgx101PhotoIndex) return;
    tgx101PhotoIndex = index;
    receiver.requestSpecific(tdlib, new AvatarReceiver.FullChatPhoto(tgx101Photos[index], tgx101PhotosChatId), AvatarReceiver.Options.FULL_SIZE);
    invalidate(); // (no buzz — user 2026-10-26)
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (tgx101SwipeTouch(e)) return true;
    return super.onTouchEvent(e);
  }

  private void drawTgx101PhotoCount (Canvas c, float avatarExpandFactor) {
    if (tgx101PhotoCount <= 1 || receiver.needPlaceholder()) {
      return;
    }
    // (user 2026-11-29, screenshot in «Клод TGX» 21:02 «цифры фото в шапке лезут на статус»): on the small avatar of the
    // folded header the «1/5» sat over «был(а) недавно» — it shows only as the photo opens, fading in on the way
    float shown = Math.max(0f, Math.min(1f, (avatarExpandFactor - .45f) / .35f));
    if (shown <= 0f) {
      return;
    }
    String text = (tgx101PhotoIndex + 1) + "/" + tgx101PhotoCount;
    android.graphics.Paint paint = Paints.getSmallTitlePaint();
    float textSize = paint.getTextSize();
    paint.setTextSize(Screen.sp(11f + 3f * avatarExpandFactor));
    float textWidth = paint.measureText(text);
    float padding = Screen.dp(6f + 2f * avatarExpandFactor), height = Screen.dp(18f + 8f * avatarExpandFactor);
    float width = textWidth + padding * 2;
    // collapsed: on the corner of the small avatar; expanded: under the ⋮ menu at the right edge
    float collapsedCenterX = receiver.getRight() - Screen.dp(2f), collapsedBottom = receiver.getBottom() + Screen.dp(2f);
    float expandedCenterX = getMeasuredWidth() - Screen.dp(12f) - width / 2f;
    float expandedBottom = HeaderView.getTopOffset() + Screen.dp(56f) + Screen.dp(4f) + height;
    float centerX = collapsedCenterX + (expandedCenterX - collapsedCenterX) * avatarExpandFactor;
    float bottom = collapsedBottom + (expandedBottom - collapsedBottom) * avatarExpandFactor;
    android.graphics.RectF rect = Paints.getRectF();
    rect.set(centerX - width / 2f, bottom - height, centerX + width / 2f, bottom);
    c.drawRoundRect(rect, height / 2f, height / 2f, Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(shown, 0xb3000000)));
    int color = paint.getColor();
    paint.setColor(me.vkryl.core.ColorUtils.alphaColor(shown, 0xffffffff));
    c.drawText(text, rect.left + padding, rect.centerY() - (paint.descent() + paint.ascent()) / 2f, paint);
    paint.setColor(color);
    paint.setTextSize(textSize);
  }

  /** TGx101: the chat this header shows, for «Не подглядывай!»; 0 — none */
  protected long tgx101PeekChatId;
  private final org.thunderdog.challegram.data.Tgx101Peek.Painter tgx101PeekAvatar = new org.thunderdog.challegram.data.Tgx101Peek.Painter();
  private final org.thunderdog.challegram.data.Tgx101Peek.Painter tgx101PeekTitle = new org.thunderdog.challegram.data.Tgx101Peek.Painter();

  public void setTgx101PeekChatId (long chatId) {
    tgx101PeekChatId = chatId;
    if (chatId != 0) org.thunderdog.challegram.data.Tgx101Peek.register(this);
    invalidate();
  }

  @Override
  @SuppressWarnings("deprecation")
  protected void onDraw (@NonNull Canvas c) {
    TdlibStatusManager.ChatState state = (flags & FLAG_NO_STATUS) != 0 ? null : status.drawingState();
    float statusVisibility = state != null ? state.visibility() : 0f;
    float textAlpha = 1f - statusVisibility;
    int dy = (int) (Screen.dp(12f) * statusVisibility);
    int viewWidth = getMeasuredWidth();
    float avatarExpandFactor = getAvatarExpandFactor();

    final int saveCount = Views.save(c);
    try {
      c.clipRect(0, 0, getMeasuredWidth(), calculateHeaderHeight());

      final boolean showLock = (flags & FLAG_SHOW_LOCK) != 0;
      final boolean showMute = (flags & FLAG_SHOW_MUTE) != 0 && (flags & FLAG_IGNORE_MUTE) == 0;
      final boolean showVerify = (flags & FLAG_SHOW_VERIFY) != 0;
      final boolean showArrow = (flags & FLAG_NEED_ARROW) != 0;
      final boolean showScam = (flags & FLAG_SHOW_SCAM) != 0;
      final boolean showFake = (flags & FLAG_SHOW_FAKE) != 0;

      final int titleColor = getTitleColor();
      final int subtitleColor = getSubtitleColor();
      final float scaleFactor = calculateRealScaleFactor();
      final float textScaleFactor = MathUtils.fromTo(1f + scaleFactor * .1f, avatarTextScale, avatarExpandFactor);

      layoutReceiver();
      tgx101DrawPattern(c, scaleFactor, avatarExpandFactor);
      // TGx101 «Не подглядывай!» inside the chat (user 2026-11-12): the chat's photo and name in its header blurred too
      final int peekAvatar = tgx101PeekChatId != 0 ? org.thunderdog.challegram.data.Tgx101Peek.strengthInside(tgx101PeekChatId, org.thunderdog.challegram.data.Tgx101Peek.PART_AVATAR) : 0;
      final int peekTitle = tgx101PeekChatId != 0 ? org.thunderdog.challegram.data.Tgx101Peek.strengthInside(tgx101PeekChatId, org.thunderdog.challegram.data.Tgx101Peek.PART_TITLE) : 0;
      if (peekAvatar <= 0) {
        if (receiver.needPlaceholder()) {
          receiver.drawPlaceholderRounded(c, receiver.getDisplayRadius(), Theme.headerPlaceholderColor());
        }
        receiver.draw(c);
      } else {
        int spread = Screen.dp(8f);
        tgx101PeekAvatar.draw(c, receiver.getLeft() - spread, receiver.getTop() - spread, receiver.getRight() + spread, receiver.getBottom() + spread, peekAvatar, cc -> {
          if (receiver.needPlaceholder()) {
            receiver.drawPlaceholderRounded(cc, receiver.getDisplayRadius(), Theme.headerPlaceholderColor());
          }
          receiver.draw(cc);
        }, cc -> receiver.drawPlaceholderRounded(cc, receiver.getDisplayRadius(), ColorUtils.alphaColor(.35f, Theme.headerTextColor())));
      }
      drawTgx101PhotoCount(c, avatarExpandFactor);
      if (avatarExpandFactor > 0f && receiver.getRequestedPlaceholder() == null) {
        getTopShadow().setAlpha((int) (255f * .8f * avatarExpandFactor));
        getTopShadow().draw(c);

        c.save();
        int headerHeight = calculateHeaderHeight();
        int shadowTop = headerHeight - getBottomShadowSize();
        // c.clipRect(0, Math.max(shadowTop, getTopShadow().getBounds().bottom), getMeasuredWidth(), headerHeight);
        c.translate(0, Math.max(shadowTop, getTopShadow().getBounds().bottom - Screen.dp(28f)));
        getBottomShadow().setAlpha((int) (255f * .8f * avatarExpandFactor));
        getBottomShadow().draw(c);
        c.restore();
      }

      float baseTextLeft = innerLeftMargin + Screen.dp(4f) + Screen.dp(getBaseAvatarRadiusDp()) * 2 + Screen.dp(9f);
      float baseTitleTop = currentHeaderOffset + Screen.dp(7f);
      float baseSubtitleTop = currentHeaderOffset + Screen.dp(30f);
      if (scaleFactor != 0f) {
        baseTextLeft += -Screen.dp(11f) * scaleFactor;
        baseTitleTop += Screen.dp(62f) * scaleFactor;
        baseSubtitleTop += Screen.dp(68f) * scaleFactor;
      }
      if (avatarExpandFactor != 0f) {
        baseTextLeft += (Screen.dp(11f) - baseTextLeft) * avatarExpandFactor;


        // baseTitleTop += ((calculateHeaderHeight() - Screen.dp(28f) - (trimmedTitleExpanded != null ? trimmedTitleExpanded.getHeight() + trimmedTitleExpanded.getLineHeight(false) : trimmedTitle != null ? trimmedTitle.getHeight() + trimmedTitle.getLineHeight(false) : 0) * avatarTextScale) + (trimmedSubtitleExpanded != null ? trimmedSubtitleExpanded.getHeight() : trimmedTitle != null ? trimmedTitle.getHeight() : 0) - baseTitleTop) * avatarExpandFactor;
        baseTitleTop += ((calculateHeaderHeight() - Screen.dp(28f) - Screen.dp(5f) - getTitleHeight()) - baseTitleTop) * avatarExpandFactor;
        baseSubtitleTop += ((calculateHeaderHeight() - Screen.dp(28f)) - baseSubtitleTop) * avatarExpandFactor;
      }

      if (trimmedTitle != null) {
        c.save();
        c.translate(baseTextLeft, baseTitleTop);
        c.scale(textScaleFactor, textScaleFactor);

        // c.drawRect(0, 0, calculateTextMaxWidth(true), trimmedTitle.getHeight(), Paints.fillingPaint(0xffff0000));

        if (showLock) {
          Drawable drawable = getSparseDrawable(LOCK_ICON, 0);
          Drawables.draw(c, drawable, -Screen.dp(5f), trimmedTitle.getHeight() / 2 - drawable.getMinimumHeight() / 2 + Screen.dp(1f), titleColor == Theme.headerTextColor() ? Paints.getHeaderPorterDuffPaint() : Paints.getPorterDuffPaint(titleColor));
        }

        float iconAlpha = 1f - avatarExpandFactor;
        if (trimmedTitleExpanded != null && avatarExpandFactor > 0f) {
          if (avatarExpandFactor < 1f) {
            trimmedTitle.draw(c, 0, 0, null, 1f - avatarExpandFactor);
          }
          trimmedTitleExpanded.draw(c, 0, 0, null, avatarExpandFactor);
          trimmedTitleClickRect.set(0, 0, trimmedTitleExpanded.getWidth(), trimmedTitleExpanded.getHeight());
        } else if (peekTitle > 0) {
          final Text t = trimmedTitle;
          int spread = Screen.dp(6f);
          tgx101PeekTitle.draw(c, -spread, -spread, t.getWidth() + spread, t.getHeight() + spread, peekTitle, cc -> t.draw(cc, 0, 0, null, 1f), cc -> {
            float inset = t.getHeight() * .18f;
            android.graphics.RectF r = Paints.getRectF();
            r.set(0, inset, t.getWidth(), t.getHeight() - inset);
            cc.drawRoundRect(r, r.height() / 2f, r.height() / 2f, Paints.fillingPaint(ColorUtils.alphaColor(.35f, Theme.headerTextColor())));
          });
          trimmedTitleClickRect.set(0, 0, t.getWidth(), t.getHeight());
        } else {
          trimmedTitle.draw(c, 0, 0, null, 1f);
          trimmedTitleClickRect.set(0, 0, trimmedTitle.getWidth(), trimmedTitle.getHeight());
        }

        trimmedTitleClickRect.left *= textScaleFactor;
        trimmedTitleClickRect.top *= textScaleFactor;
        trimmedTitleClickRect.right *= textScaleFactor;
        trimmedTitleClickRect.bottom *= textScaleFactor;
        trimmedTitleClickRect.offset(baseTextLeft, baseTitleTop);
        trimmedTitleClickRect.inset(-Screen.dp(8), -Screen.dp(8));

        float baseIconLeft = trimmedTitle.getWidth()
          + (showLock ? Screen.dp(16f) : 0)
          + (emojiStatusHelper.needDrawEmojiStatus() ? emojiStatusHelper.getWidth() + Screen.dp(6) : 0);
        float toIconLeft = trimmedTitleExpanded != null ? trimmedTitleExpanded.getLastLineWidth() : baseIconLeft;
        float iconLeft = baseIconLeft + (toIconLeft - baseIconLeft) * avatarExpandFactor;
        float iconTop = trimmedTitleExpanded != null ? (trimmedTitleExpanded.getHeight() - trimmedTitle.getHeight()) * avatarExpandFactor : 0;
        float iconsAdded = 0;

        if (showVerify) {
          Paint paint = Paints.getPorterDuffPaint(titleColor);
          int alpha = paint.getAlpha();
          paint.setAlpha((int) ((float) alpha * (VERIFY_ALPHA + (1f - VERIFY_ALPHA) * avatarExpandFactor)));
          Drawable drawable = getSparseDrawable(R.drawable.deproko_baseline_verify_24, 0);
          Drawables.draw(c, drawable, iconLeft, iconTop + trimmedTitle.getHeight() / 2f - drawable.getMinimumHeight() / 2f, paint);
          paint.setAlpha(alpha);
          iconsAdded += drawable.getMinimumWidth();
        }

        if (tgx101Badge != 0) {
          // with the photo opened wide the name may take several lines: after its last one, and after the emoji status there
          float statusWidth = emojiStatusHelper.needDrawEmojiStatus() ? emojiStatusHelper.getWidth() + Screen.dp(6f) : 0;
          float toBadgeLeft = trimmedTitleExpanded != null ? trimmedTitleExpanded.getLastLineWidth() + statusWidth : baseIconLeft;
          float badgeLeft = baseIconLeft + (toBadgeLeft - baseIconLeft) * avatarExpandFactor + iconsAdded + Screen.dp(4f);
          Drawable drawable = getSparseDrawable(org.thunderdog.challegram.data.Tgx101Badges.icon(tgx101Badge), 0);
          float badgeTop = iconTop + trimmedTitle.getHeight() / 2f - drawable.getMinimumHeight() / 2f;
          Drawables.draw(c, drawable, badgeLeft, badgeTop, org.thunderdog.challegram.data.Tgx101Badges.paint(tgx101Badge, titleColor, 1f));
          float left = baseTextLeft + badgeLeft * textScaleFactor, top = baseTitleTop + badgeTop * textScaleFactor;
          float size = drawable.getMinimumWidth() * textScaleFactor;
          tgx101BadgeClickRect.set(left - Screen.dp(3f), top - Screen.dp(12f), left + size + Screen.dp(12f), top + size + Screen.dp(12f));
          iconsAdded += Screen.dp(24f);
        }

        if (tgx101Cake) {
          int cake = Screen.dp(18f);
          org.thunderdog.challegram.data.Tgx101Birthdays.drawCake(c, (int) (baseIconLeft + iconsAdded + Screen.dp(5f)), (int) (iconTop + trimmedTitle.getHeight() / 2f - cake / 2f), cake);
          iconsAdded += Screen.dp(24f);
        }

        if (showFake || showScam) {
          int baseX = (int) (iconLeft + iconsAdded + Screen.dp(10f));
          int baseY = (int) (iconTop - Screen.dp(1.5f));
          drawOutlinedText(c, Lang.getString(showFake ? R.string.FakeMark : R.string.ScamMark), baseX, baseY, trimmedTitleExpanded != null ? MathUtils.fromTo(trimmedTitle.getLineHeight(), trimmedTitleExpanded.getLineHeight(), avatarExpandFactor) : trimmedTitle.getLineHeight());
          iconsAdded += additionalTextEndPadding;
        }

        if (showMute) {
          float muteAlpha = (1f - this.muteFadeFactor) * iconAlpha;
          Drawable drawable = getSparseDrawable(R.drawable.deproko_baseline_notifications_off_24, 0);
          Drawables.draw(c, drawable, baseIconLeft + iconsAdded, trimmedTitle.getHeight() / 2f - drawable.getMinimumHeight() / 2f, PorterDuffPaint.get(ColorId.headerText, muteAlpha * .4f));
          iconLeft += drawable.getMinimumWidth();
        }

        c.restore();
        int statusDrawLeft = (int) (baseTextLeft + (trimmedTitle.getWidth() + Screen.dp(4)) * textScaleFactor) + (showLock ? Screen.dp(16f) : 0);
        int statusDrawTop = (int) baseTitleTop;
        if (trimmedTitleExpanded != null && avatarExpandFactor > 0f) {
          if (avatarExpandFactor < 1f) {
            emojiStatusHelper.draw(c, statusDrawLeft, statusDrawTop, 1f - avatarExpandFactor, textScaleFactor);
          }
          int statusDrawLeft2 = (int) (baseTextLeft + (trimmedTitleExpanded.getLastLineWidth() + Screen.dp(4)) * textScaleFactor) + (showLock ? Screen.dp(16f) : 0);
          int statusDrawTop2 = (int) (baseTitleTop + (trimmedTitleExpanded.getNextLineHeight() - trimmedTitleExpanded.getLineHeight(trimmedTitleExpanded.getLineCount() - 1)) * textScaleFactor);
          emojiStatusHelper.draw(c, statusDrawLeft2, statusDrawTop2, avatarExpandFactor, textScaleFactor);
        } else {
          emojiStatusHelper.draw(c, statusDrawLeft, statusDrawTop, 1f, textScaleFactor);
        }

        emojiStatusClickRect.set(
          emojiStatusHelper.getLastDrawX(),
          emojiStatusHelper.getLastDrawY(),
          emojiStatusHelper.getLastDrawX() + emojiStatusHelper.getWidth() * textScaleFactor,
          emojiStatusHelper.getLastDrawY() + emojiStatusHelper.getWidth() * textScaleFactor
        );
        emojiStatusClickRect.inset(-Screen.dp(8), -Screen.dp(8));
      }

      if (trimmedSubtitle != null) {
        if (trimmedSubtitleExpanded != null && avatarExpandFactor > 0f) {
          if (avatarExpandFactor < 1f) {
            trimmedSubtitle.draw(c, (int) baseTextLeft, (int) baseSubtitleTop + dy, null, textAlpha * (1f - avatarExpandFactor));
          }
          trimmedSubtitleExpanded.draw(c, (int) baseTextLeft, (int) baseSubtitleTop + dy, null, textAlpha * avatarExpandFactor);
        } else {
          trimmedSubtitle.draw(c, (int) baseTextLeft, (int) baseSubtitleTop + dy, null, textAlpha);
        }
      }

      if (showArrow) {
        Drawables.draw(c, arrowDrawable, baseTextLeft + Math.max(trimmedTitle != null ? trimmedTitle.getWidth() : 0, trimmedSubtitle != null ? trimmedSubtitle.getWidth() : 0) + Screen.dp(4f), Size.getHeaderPortraitSize() / 2 - arrowDrawable.getMinimumHeight() / 2, Paints.getPorterDuffPaint(ColorUtils.alphaColor(.25f, titleColor)));
      }

      if (statusVisibility > 0f) {
        Text text = status.drawingText();
        if (text != null) {
          float top = baseSubtitleTop - Screen.dp(13f) * textAlpha;
          int statusTextColor;
          float darkness = Theme.getDarkFactor();
          int knownColorId = 0;
          if (darkness == 0f) {
            if (this instanceof ChatHeaderView) {
              statusTextColor = Theme.headerTextColor();
              knownColorId = ColorId.headerText;
            } else {
              statusTextColor = ColorUtils.color(0xff, (subtitleColor & 0x00ffffff));
            }
          } else if (darkness == 1f) {
            statusTextColor = Theme.chatListActionColor();
            knownColorId = ColorId.chatListAction;
          } else {
            statusTextColor = ColorUtils.fromToArgb(this instanceof ChatHeaderView ? Theme.headerTextColor() : ColorUtils.color(0xff, (subtitleColor & 0x00ffffff)), Theme.chatListActionColor(), darkness);
            knownColorId = ColorId.chatListAction;
          }
          DrawAlgorithms.drawStatus(c, state, baseTextLeft, top + text.getLineHeight() / 2f, ColorUtils.alphaColor(statusVisibility, statusTextColor), this, statusVisibility == 1f ? knownColorId : 0);
          text.draw(c, (int) baseTextLeft, (int) top, null, statusVisibility);
        }
      }
    } finally {
      Views.restore(c, saveCount);
    }
  }

  private void drawOutlinedText (Canvas c, String text, int cx, int cy, int height) {
    int additionalPaddingVert = Screen.dp(2f);
    int additionalPadding = Screen.dp(4f);

    Paint textPaint = Paints.getMediumTextPaint(12, getSubtitleColor(), false);
    float textWidth = U.measureText(text, textPaint);

    RectF rct = Paints.getRectF();
    rct.set(cx - additionalPadding, cy + additionalPaddingVert, cx + textWidth + additionalPadding, cy + height - additionalPaddingVert);
    c.drawRoundRect(rct, Screen.dp(2f), Screen.dp(2f), Paints.getProgressPaint(getSubtitleColor(), Screen.dp(1.5f)));

    c.drawText(text, cx, cy + Screen.dp(16f), textPaint);
  }

  private int getOutlinedWidth (String text) {
    return (int) ((Screen.dp(6f) + (Screen.dp(4f) * 2) + U.measureText(text, Paints.getMediumTextPaint(12, getSubtitleColor(), false))));
  }

  private Callback callback;

  public void setPhotoOpenCallback (Callback callback) {
    this.callback = callback;
  }

  private void openComplexPhoto () {
    if (!usesDefaultClickListener()) {
      ViewUtils.onClick(this);
    }
    if (callback != null) {
      callback.performComplexPhotoOpen();
    }
  }

  public void setAllowEmptyClick () {
    flags |= FLAG_ALLOW_EMPTY_CLICK;
  }

  private boolean checkCaught (float x, float y, boolean set) {
    if ((receiver.getRequestedPlaceholder() != null && (flags & FLAG_ALLOW_EMPTY_CLICK) == 0) || callback == null) {
      if (set) {
        flags &= ~FLAG_CAUGHT;
      }
      return false;
    }

    boolean caught = y < calculateHeaderHeight() && receiver.isInsideReceiver(x, y);
    if (set) {
      this.flags = BitwiseUtils.setFlag(this.flags, FLAG_CAUGHT, caught);
    }
    return caught;
  }

  private Future<ViewController.Options> titleOptionsBuilder;
  private OptionDelegate titleOptionsDelegate;

  public void setAllowTitleClick (long chatId) {
    final ViewController.Options.Builder builder = new ViewController.Options.Builder();

    builder.info(Lang.boldify(title));
    builder.maxLineCount(Config.MAX_COPY_TEXT_LINE_COUNT);
    builder.item(new ViewController.OptionItem(R.id.btn_copyText, Lang.getString(R.string.CopyDisplayName), ViewController.OptionColor.NORMAL, R.drawable.baseline_content_copy_24));

    final String username = chatId != 0 ? tdlib.chatUsername(chatId) : null;
    if (!StringUtils.isEmpty(username)) {
      builder.item(new ViewController.OptionItem(R.id.btn_copyUsername, Lang.getString(R.string.CopyUsername), ViewController.OptionColor.NORMAL, R.drawable.baseline_content_copy_24));
    }

    setAllowTitleClick(builder::build, (itemView, id) -> {
      if (id == R.id.btn_copyText) {
        UI.copyText(title, R.string.CopiedDisplayName);
      } else if (id == R.id.btn_copyUsername) {
        UI.copyText('@' + username, R.string.CopiedUsername);
      }
      return true;
    });
  }

  public void setAllowTitleClick (Future<ViewController.Options> titleOptionsBuilder, OptionDelegate titleOptionsDelegate) {
    this.titleOptionsBuilder = titleOptionsBuilder;
    this.titleOptionsDelegate = titleOptionsDelegate;
    this.flags = BitwiseUtils.setFlag(flags, FLAG_ALLOW_TITLE_CLICK, true);
  }

  @Override
  public boolean needLongPress (float x, float y) {
    return super.needLongPress(x, y) || !isCollapsed() && (emojiStatusClickRect.contains(x, y) || BitwiseUtils.hasFlag(flags, FLAG_ALLOW_TITLE_CLICK) && trimmedTitleClickRect.contains(x, y));
  }

  @Override
  public boolean onLongPressRequestedAt (View view, float x, float y) {
    if (!isCollapsed() && emojiStatusClickRect.contains(x, y)) {
      TdApi.Sticker sticker = emojiStatusHelper.getSticker();
      if (sticker == null) {
        return false;
      }

      emojiStatusPreviewObj = new TGStickerObj(tdlib, sticker, null, sticker.fullType);
      ignoreNextStickerChanges = false;
      context().openStickerPreview(tdlib, this, this, emojiStatusPreviewObj, (int) emojiStatusClickRect.centerX(), (int) emojiStatusClickRect.centerY(), (int) emojiStatusClickRect.width(), Screen.currentHeight(), true);
      scheduleButtons();
      return true;
    }

    if (BitwiseUtils.hasFlag(flags, FLAG_ALLOW_TITLE_CLICK) && trimmedTitleClickRect.contains(x, y)) {
      onTitleClick();
      return true;
    }

    return super.onLongPressRequestedAt(view, x, y);
  }

  @Override
  public void onLongPressFinish (View view, float x, float y) {
    super.onLongPressFinish(view, x, y);
    if (!ignoreNextStickerChanges) {
      closePreview();
    }
  }

  @Override
  public void onLongPressCancelled (View view, float x, float y) {
    super.onLongPressCancelled(view, x, y);
    if (!ignoreNextStickerChanges) {
      closePreview();
    }
  }

  @Override
  public boolean needClickAt (View view, float x, float y) {
    return (super.needClickAt(view, x, y) && y < calculateHeaderHeight())
      || !isCollapsed() && (
        BitwiseUtils.hasFlag(flags, FLAG_ALLOW_TITLE_CLICK) && trimmedTitleClickRect.contains(x, y)
        || emojiStatusClickRect.contains(x, y)
        || tgx101OnBadge(x, y)
      )
      || checkCaught(x, y, false);
  }

  @Override
  public void onClickAt (View view, float x, float y) {
    if (!isCollapsed()) {
      if (tgx101OnBadge(x, y)) {
        tgx101BadgeClick.onClick(view);
        return;
      }

      if (emojiStatusClickRect.contains(x, y)) {
        emojiStatusHelper.performClick(view);
        return;
      }

      if (BitwiseUtils.hasFlag(flags, FLAG_ALLOW_TITLE_CLICK) && trimmedTitleClickRect.contains(x, y)) {
        onTitleClick();
        return;
      }
    }

    if ((flags & FLAG_PHOTO_OPEN_DISABLED) == 0) {
      checkCaught(x, y, true);
      if ((flags & FLAG_CAUGHT) != 0) {
        openComplexPhoto();
        flags &= ~FLAG_CAUGHT;
        return;
      }
    }
    super.onClickAt(view, x, y);
  }

  public interface Callback {
    void performComplexPhotoOpen ();
  }

  @Override
  public void modifyMediaArguments (Object cause, MediaViewController.Args args) {
    args.delegate = new MediaViewDelegate() {
      @Override
      public MediaViewThumbLocation getTargetLocation (int indexInStack, MediaItem item) {
        // TGx101: the header shows the photo swiped to — the viewer goes back into it from that one, wherever it is in the stack
        TdApi.ChatPhoto shown = tgx101SwipedPhoto();
        if (shown != null) {
          return item != null && item.getPhotoId() == shown.id ? getThumbLocation() : null;
        }
        if (indexInStack == 0) {
          return getThumbLocation();
        }
        return null;
      }

      @Override
      public void setMediaItemVisible (int index, MediaItem item, boolean isVisible) {

      }
    };
  }

  // Preview

  @Override
  public boolean needsForceTouch (BaseView v, float x, float y) {
    int bound = Screen.dp(6f);
    return (receiver.getRequestedChatPhoto() != null || receiver.getRequestedProfilePhoto() != null || receiver.getRequestedChatPhotoInfo() != null) && x >= receiver.getLeft() - bound && x < receiver.getRight() + bound && y >= receiver.getTop() - bound && y < receiver.getBottom() + bound;
  }

  public AvatarReceiver getAvatarReceiver () {
    return receiver;
  }

  @Override
  public boolean onSlideOff (BaseView v, float x, float y, @Nullable ViewController<?> openPreview) {
    return false;
  }

  @Override
  public ViewController<?> createForceTouchPreview (BaseView v, float x, float y) {
    SimpleMediaViewController.Args args = null;

    TdApi.ProfilePhoto profilePhoto = receiver.getRequestedProfilePhoto();
    TdApi.ChatPhotoInfo chatPhotoInfo = receiver.getRequestedChatPhotoInfo();
    if (profilePhoto != null) {
      args = new SimpleMediaViewController.Args(profilePhoto, receiver.getRequestedUserId());
    } else if (chatPhotoInfo != null) {
      args = new SimpleMediaViewController.Args(chatPhotoInfo, receiver.getRequestedChatId());
    }

    if (args != null) {
      SimpleMediaViewController m = new SimpleMediaViewController(getContext(), tdlib);
      m.setArguments(args);
      return m;
    }
    return null;
  }

  // Typings

  private final TdlibStatusManager.Helper status;

  public void attachChatStatus (long chatId, @Nullable TdApi.MessageTopic messageTopic) {
    status.attachToChat(chatId, messageTopic);
  }

  public void removeChatStatus () {
    status.detachFromAnyChat();
  }

  @Override
  public void layoutChatAction () {
    String chatActionText = status.fullText();
    Text trimmedChatAction;
    if (StringUtils.isEmpty(chatActionText)) {
      trimmedChatAction = null;
    } else {
      int avail = getCurrentScaledTextMaxWidth();
      if (avail > 0) {
        int width = status.actionIconWidth();
        trimmedChatAction = new Text.Builder(chatActionText, avail, Paints.robotoStyleProvider(14), this::getTypingColor).lineMarginProvider(width > 0 ? (lineIndex, y, defaultMaxWidth, lineHeight) -> lineIndex == 0 ? width : 0 : null).singleLine().build();
      } else {
        trimmedChatAction = null;
      }
    }
    status.setDrawingText(trimmedChatAction);
  }

  @Override
  public void invalidateTypingPart (boolean onlyIcon) {
    // TODO invalidate only specific part
    invalidate();
  }

  @Override
  public boolean canLoop () {
    return true;
  }

  @Override
  public boolean canAnimate () {
    return true;
  }


  private CancellableRunnable scheduledButtons;

  private void cancelScheduledButtons () {
    if (scheduledButtons != null) {
      scheduledButtons.cancel();
      scheduledButtons = null;
    }
  }

  public void scheduleButtons () {
    cancelScheduledButtons();
    scheduledButtons = new CancellableRunnable() {
      @Override
      public void act () {
        openScheduledButtons();
      }
    };
    scheduledButtons.removeOnCancel(UI.getAppHandler());
    UI.post(scheduledButtons, 1000L);
  }

  private void openScheduledButtons () {
    UI.forceVibrate(this, false);
    openStickerMenu();
  }

  private void openStickerMenu () {
    ignoreNextStickerChanges = true;
    context().openStickerMenu(this, emojiStatusPreviewObj);
  }

  public String getTitle () {
    return title;
  }

  private TGStickerObj emojiStatusPreviewObj;
  private boolean ignoreNextStickerChanges;

  private void onTitleClick () {
    if (titleOptionsBuilder == null || titleOptionsDelegate == null) {
      return;
    }

    final PopupLayout layout = parent.showOptions(titleOptionsBuilder.getValue(), titleOptionsDelegate, null);
    patchOptions(layout, emojiStatusHelper.getSticker());
  }

  private void patchOptions (PopupLayout layout, TdApi.Sticker sticker) {
    if (sticker == null) {
      return;
    }

    OptionsLayout optionsLayout = OptionsLayout.find(layout);
    if (optionsLayout == null) return;
    optionsLayout.setInfo(null, null, false, Text.LINE_COUNT_UNLIMITED);

    final long[] sets = new long[]{ sticker.setId };

    EmojiStatusInfoView view = new EmojiStatusInfoView(context(), parent, tdlib);
    view.update(sticker.id, sticker.setId, title, new ClickableSpan() {
      @Override
      public void onClick (@NonNull View widget) {
        tdlib.ui().showStickerSets(parent, sets, true, null);
        layout.hideWindow(true);
      }
    }, false);

    optionsLayout.addView(view, 2);
  }

  /* Emoji Status Preview */

  @Override
  public StickerPreviewView.MenuStickerPreviewCallback getMenuStickerPreviewCallback () {
    return ComplexHeaderView.this;
  }

  @Override
  public int getThemedColorId () {
    return ColorId.iconActive;
  }

  @Override
  public void closePreviewIfNeeded () {
    if (ignoreNextStickerChanges) {
      ignoreNextStickerChanges = false;
      closePreview();
    }
  }

  private void closePreview () {
    ignoreNextStickerChanges = false;
    cancelScheduledButtons();
    ((BaseActivity) getContext()).closeStickerPreview();
  }

  @Override
  public void buildMenuStickerPreview (ArrayList<StickerPreviewView.MenuItem> menuItems, @NonNull TGStickerObj sticker) {
    menuItems.add(new StickerPreviewView.MenuItem(
      StickerPreviewView.MenuItem.MENU_ITEM_TEXT,
      Lang.uppercase(Lang.getString(R.string.ViewPackPreview)),
      R.id.btn_view,
      ColorId.textNeutral
    ));
  }

  @Override
  public void onMenuStickerPreviewClick (View v, ViewController<?> context, @NonNull TGStickerObj sticker, @Nullable StickerSmallView stickerSmallView) {
    final int id = v.getId();
    if (id == R.id.btn_view) {
      tdlib.ui().showStickerSet(context, sticker.getStickerSetId(), null);
      closePreviewIfNeeded();
    }
  }
}
