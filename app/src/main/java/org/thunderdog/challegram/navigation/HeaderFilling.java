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
 * File created on 17/08/2015 at 19:33
 */
package org.thunderdog.challegram.navigation;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.player.TGPlayerController;
import org.thunderdog.challegram.telegram.CallManager;
import org.thunderdog.challegram.telegram.DateChangeListener;
import org.thunderdog.challegram.telegram.TGLegacyAudioManager;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibContext;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.CallController;
import org.thunderdog.challegram.ui.PlaybackController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Size;
import org.thunderdog.challegram.util.CounterPlaybackSpeedDrawableSet;
import org.thunderdog.challegram.util.RateLimiter;
import org.thunderdog.challegram.util.text.Counter;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSet;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.voip.annotation.CallState;
import org.thunderdog.challegram.voip.gui.CallSettings;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.ShadowView;

import java.util.concurrent.TimeUnit;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.ClickHelper;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;
import tgx.td.Td;

public class HeaderFilling extends Drawable implements TGLegacyAudioManager.PlayListener, FactorAnimator.Target, CallManager.CurrentCallListener, TdlibCache.CallStateChangeListener, Runnable, TGPlayerController.TrackChangeListener, TGPlayerController.TrackListener, ClickHelper.Delegate, Destroyable, TGLegacyManager.EmojiLoadListener, org.thunderdog.challegram.voip.Tgx101GroupCall.GlobalListener {
  private HeaderView headerView; // Header that holds the filling
  private final @Nullable NavigationController navigationController;

  // Filling

  private int color;

  private int width, height;
  private float fillingBottom;
  private float shadowTop;

  // private Paint bgPaint;

  private boolean isOutlineBig;
  private boolean outlineBigForced;

  // Player

  private static final int SECTION_AUDIO = 1 << 1;
  private static final int SECTION_CALL = 1 << 2;

  private Tdlib playingMessageTdlib;
  private TdApi.Message playingMessage;

  private float fillFactor;

  private float hideFactor;
  private float showFactor;
  private boolean showOngoingBar;
  private int ongoingSections;

  private Drawable hangIcon, micIcon, forwardIcon;
  private final BoolAnimator speedIsActive;
  private final @Nullable Counter speedCounter;

  private int lastBarType;
  private int playerTop, playerBottom;

  private boolean needOffsets;

  public void setNeedOffsets () {
    needOffsets = true;
  }

  private int getTopOffset () {
    return needOffsets ? headerView.getEffectiveTopOffset() : 0;
  }

  private final ClickHelper helper;

  public HeaderFilling (HeaderView parent, @Nullable NavigationController navigationController) {
    this.headerView = parent;
    this.navigationController = navigationController;

    if (headerView != null) {
      helper = new ClickHelper(this);
      helper.setNoSound(true);
    } else {
      helper = null;
    }

    this.fillFactor = 1f;

    this.micIcon = Drawables.get(parent.getResources(), R.drawable.baseline_mic_24);
    this.hangIcon = Drawables.get(parent.getResources(), R.drawable.baseline_call_end_24);
    this.forwardIcon = Drawables.get(parent.getResources(), R.drawable.baseline_fast_forward_24);
    this.speedIsActive = new BoolAnimator(0, (a, b, c, d) -> invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);


    if (navigationController != null) {
      this.speedCounter = new Counter.Builder()
        .noBackground()
        .allBold(true)
        .drawable(Drawables.get(R.drawable.baseline_playback_speed_x_5), 0, Gravity.LEFT)
        .setCustomTextPartBuilder(new CounterPlaybackSpeedDrawableSet())
        .textSize(13f)
        .colorSet(this::getSpeedCounterColor)
        .callback((a, b) -> invalidate())
        .build();

      TdlibManager.instance().player().addTrackChangeListener(this);
      TdlibManager.instance().dateManager().addListener(timeFormatListener);
      initCallListeners();
      updateSpeedCounter(TdlibManager.instance().player().getSpeed(), false);
    } else {
      this.speedCounter = null;
    }
    TGLegacyManager.instance().addEmojiListener(this);
    org.thunderdog.challegram.voip.Tgx101RemoteMute.addListener(tgx101RemoteMuteChanged);
  }

  private void updateSpeedCounter (int speed, boolean animated) {
    if (speedCounter != null) {
      speedIsActive.setValue(speed != TGPlayerController.PLAY_SPEED_NORMAL, animated);
      speedCounter.setCount(speed, false, PlaybackSpeedLayout.getSpeedText(speed), animated);
    }
  }

  // (user 2026-11-05 «красить в цвет шапки газеты»): over a screen with its own header colours the music's bar takes them
  private static final float TGX101_BAR_LINE_DP = 3f;
  private float tgx101BarCollapse;

  /** 0 the whole bar … 1 a line of the progress; a screen hiding its header says how far it has gone */
  public void tgx101SetBarCollapse (float factor) {
    if (tgx101BarCollapse != factor) {
      tgx101BarCollapse = factor;
      invalidateOngoingBar();
    }
  }

  private @Nullable ViewController<?> tgx101Screen () {
    return navigationController != null ? navigationController.getCurrentStackItem() : null;
  }

  private interface ScreenColor {
    int over (@Nullable ViewController<?> screen);
  }

  private int tgx101ScreenFill () {
    return tgx101BetweenScreens(this::tgx101FillOver);
  }

  private int tgx101ScreenText () {
    return tgx101BetweenScreens(this::tgx101TextOver);
  }

  /**
   * TGx101 (user's video 2026-12-28 18:00): on the way back from a profile of its own colour the bar kept that colour to the
   * very end and then jumped to the list's. Between two screens it now goes from one to the other together with the header
   */
  private int tgx101BetweenScreens (ScreenColor color) {
    ViewController<?> left = navigationController != null ? navigationController.tgx101TransitionSide(false) : null;
    ViewController<?> right = navigationController != null ? navigationController.tgx101TransitionSide(true) : null;
    if (left == null || right == null) return color.over(tgx101Screen());
    float factor = MathUtils.clamp(navigationController.tgx101TransitionFactor());
    int from = color.over(right), to = color.over(left);
    if (from == 0 || to == 0) return factor < .5f ? from : to; // 0: the bar's own colours, there's nothing to mix
    return ColorUtils.fromToArgb(from, to, factor);
  }

  private int tgx101FillOver (@Nullable ViewController<?> screen) {
    int custom = screen != null ? screen.tgx101HeaderColor() : 0;
    if (tgx101HeaderChanged(screen, custom)) {
      return headerView != null && headerView.tgx101Transforms() ? color : HeaderView.getHeaderColor(screen, true);
    }
    if (custom == 0) return tgx101PlayerOnHeader() ? Theme.headerColor() : tgx101Tint.background(Theme.fillingColor());
    return custom;
  }

  /**
   * TGx101 (a user's screenshot 2026-12-29): over the search the header takes the search's colour, and the bar in the header's
   * colour stayed as it was, a red row under a dark header. It goes with the header, over the selection too
   */
  private boolean tgx101HeaderChanged (@Nullable ViewController<?> screen, int custom) {
    return screen != null && (custom != 0 || tgx101PlayerOnHeader()) && (screen.tgx101SearchInHeader() || screen.inSelectMode() || (headerView != null && headerView.tgx101Transforms()));
  }

  private int tgx101TextOver (@Nullable ViewController<?> screen) {
    int custom = screen != null ? screen.tgx101HeaderColor() : 0;
    if (tgx101HeaderChanged(screen, custom)) {
      int changed = HeaderView.getHeaderTextColor(screen, true);
      return headerView != null && headerView.tgx101Transforms() ? ColorUtils.fromToArgb(HeaderView.getHeaderTextColor(screen, false), changed, MathUtils.clamp(headerView.tgx101TransformShare())) : changed;
    }
    if (custom != 0) return screen.tgx101HeaderTextColor();
    return tgx101PlayerOnHeader() ? Theme.headerTextColor() : 0;
  }

  /**
   * TGx101 (user 2026-11-27 «голосовые и кружки тоже нужно красить в цвет, если опция включена»; 2026-12-26 «плеер тоже
   * должен краситься в этот цвет, только выделяться полосочками»): with «Закреп в цвет шапки» the bar of whatever plays,
   * music too, is a row of the header, parted from it by a thin line. While the bar slides away it keeps that
   */
  private boolean tgx101PlayerOnHeader () {
    return (playingMessage != null || showFactor > 0f) && org.thunderdog.challegram.unsorted.Settings.instance().tgx101PinnedHeader();
  }

  private int tgx101BarFill () {
    return tgx101ScreenFill();
  }

  private int tgx101BarIcon () {
    int custom = tgx101ScreenText();
    return custom != 0 ? custom : Theme.iconColor();
  }

  private @Nullable TextColorSet tgx101TextSet () {
    final int custom = tgx101ScreenText();
    return custom == 0 ? null : () -> custom;
  }

  private int getSpeedCounterColor () {
    final int custom = tgx101ScreenText();
    if (custom != 0) return custom;
    return ColorUtils.fromToArgb(Theme.getColor(ColorId.icon), Theme.getColor(ColorId.iconActive), speedIsActive.getFloatValue());
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    invalidateOngoingBar();
  }

  // (user 2026-11-27): the other side's microphone off / on — the bar's 🔇
  private final Runnable tgx101RemoteMuteChanged = () -> {
    if (this.call != null) {
      buildCall();
      invalidateOngoingBar();
    }
  };

  @Override
  public void performDestroy () {
    TGLegacyManager.instance().removeEmojiListener(this);
    org.thunderdog.challegram.voip.Tgx101RemoteMute.removeListener(tgx101RemoteMuteChanged);
    org.thunderdog.challegram.voip.Tgx101GroupCall.removeGlobalListener(this);
    TdlibManager.instance().dateManager().removeListener(timeFormatListener);
  }

  // Component stuff

  public int getExtraHeight () { // Called to get the extra height of the header
    return ShadowView.simpleBottomShadowHeight();
  }

  public void forceBigOutline (boolean isBig) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      if (outlineBigForced != isBig) {
        outlineBigForced = isBig;
        headerView.invalidateOutline();
      }
    }
  }

  public int getOutlineBottom () {
    return outlineBigForced ? Size.getHeaderPortraitSize() + Size.getMaximumHeaderSizeDifference() : isOutlineBig ? Math.min((int) fillingBottom, Size.getHeaderPortraitSize() + Size.getMaximumHeaderSizeDifference()) : Size.getHeaderPortraitSize();
  }

  public int getBottom () {
    return height + getPlayerOffset();
  }

  public int getPlayerOffset () {
    return (int) (HeaderView.getPlayerSize() * showFactor * (1f - tgx101BarFold));
  }

  public void setCollapsed (boolean collapsed) {
    if (collapsed) {
      if (showFactor != 0f) {
        hideFactor = 1f;
      }
      fillFactor = 0f;
    } else {
      hideFactor = 0f;
      fillFactor = 1f;
    }
    invalidate();
  }

  public void collapseFilling (float px) {
    boolean updated = false;
    if (showFactor != 0f || true) {
      if (px > playerBottom) {
        if (fillFactor != 1f || hideFactor != 0f) {
          fillFactor = 1f;
          hideFactor = 0f;
          updated = true;
        }
      } else {
        float x = px - playerTop;
        hideFactor = x <= 0 ? 1f : x >= HeaderView.getPlayerSize() ? 0f : 1f - (x / (float) HeaderView.getPlayerSize());

        if (px > fillingBottom) {
          fillFactor = 1f;
        } else {
          fillFactor = px / fillingBottom;
        }
        updated = true;
      }
    } else {
      if (px > fillingBottom) {
        if (fillFactor != 1f) {
          fillFactor = 1f;
          updated = true;
        }
      } else {
        fillFactor = px / fillingBottom;
        updated = true;
      }
    }
    if (updated) {
      invalidate();
    }
  }

  public void layout (int width, int height, float factor) { // Called during the layout
    this.width = width;
    trimText(lastTextPadding);
    layout(height, factor);
  }

  public void layout (int height, float factor) { // Called during the navigation animation
    height += getTopOffset();

    this.height = height;

    if (showFactor != 0f) {
      layoutOngoingBar();
    } else {
      fillingBottom = shadowTop = playerBottom = height;
      playerTop = playerBottom - Size.getHeaderPlayerSize();
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      if (isOutlineBig) {
        if (factor <= .5f) {
          isOutlineBig = false;
          headerView.invalidateOutline();
        } else if (factor == 1f) {
          headerView.invalidateOutline();
        }
      } else {
        if (factor > .5f) {
          isOutlineBig = true;
          headerView.invalidateOutline();
        } else if (factor == 0f) {
          headerView.invalidateOutline();
        }
      }
    }
  }

  public void layout () {
    layoutOngoingBar();
    if (navigationController != null) {
      navigationController.applyPlayerOffset(showFactor, (float) HeaderView.getPlayerSize() * showFactor);
    }
  }

  private float playerAllowance = 1f;

  public void setPlayerAllowance (float allowance) {
    if (this.playerAllowance != allowance) {
      this.playerAllowance = allowance;
      layout();
      invalidate();
      UI.getContext(headerView.getContext()).getRoundVideoController().checkLayout();
    }
  }

  private float tgx101BarFold;

  /** the player goes up under the header's colour together with a folded header (mockup «Шапка на широком экране» А) */
  public void tgx101SetBarFold (float fold) {
    if (this.tgx101BarFold != fold) {
      this.tgx101BarFold = fold;
      if (showFactor != 0f) layoutOngoingBar();
      invalidate();
    }
  }

  private void layoutOngoingBar () {
    playerBottom = height + (int) ((float) HeaderView.getPlayerSize() * (showFactor - MathUtils.clamp((float) (height - HeaderView.getSize(true)) / (float) Size.getHeaderSizeDifference(false))) * playerAllowance * (1f - tgx101BarFold));
    playerTop = playerBottom - HeaderView.getPlayerSize();

    fillingBottom = height;
    shadowTop = Math.max(fillingBottom, playerBottom);
  }

  private float dropShadowAlpha = 1f;

  public void setShadowAlpha (float alpha) {
    if (this.dropShadowAlpha != alpha) {
      this.dropShadowAlpha = alpha;
      invalidate();
    }
  }

  public void setColor (int color) {
    if (this.color != color) RootDrawable.tgx101SidesChanged(UI.getContext(headerView != null ? headerView.getContext() : null));
    this.color = color;
  }

  public int getColor () {
    return color;
  }

  private float radiusFactor;
  private int radiusColor;

  public void setRadiusFactor (float factor, int radiusColor) {
    this.radiusFactor = factor;
    this.radiusColor = radiusColor;
  }

  public void resetRadius () {
    this.radiusFactor = 0f;
    this.radiusColor = 0;
  }

  // Restoring the lost rect

  private boolean restoreRect;
  private float restorePixels;
  private int restoreColor;

  public void setRestorePixels (boolean restore, float pixels, int color) {
    this.restoreRect = restore;
    if (restore) {
      this.restorePixels = pixels;
      this.restoreColor = color;
      invalidate();
    }
  }

  public void restorePixels (float pixels) {
    if (this.restoreRect && this.restorePixels != pixels) {
      this.restorePixels = pixels;
      invalidate();
    }
  }

  // Drawing

  private boolean hasVisibleOngoingBar () {
    return showFactor != 0f && hideFactor != 1f && dropShadowAlpha != 0f;
  }

  @Override
  public void draw (@NonNull Canvas c) {
    if (restoreRect && restorePixels > 0) {
      if (Lang.rtl()) {
        c.drawRect(0, 0, restorePixels, fillingBottom, Paints.fillingPaint(restoreColor));
      } else {
        c.drawRect(width - restorePixels, 0, width, fillingBottom, Paints.fillingPaint(restoreColor));
      }
    }
    if (hasVisibleOngoingBar()) {
      drawOngoingBar(c);
    }
    ViewController<?> veilOwner = navigationController != null ? navigationController.getCurrentStackItem() : null;
    float veil = veilOwner != null && fillFactor == 1f && hideFactor == 0f && radiusFactor == 0f ? veilOwner.tgx101HeaderVeil() : 0f;
    if (veil > 0f) {
      // TGx101 (mockup «Шапка: вариант В»): the solid filling gives way to a veil — the header's colour, dense under the
      // status bar and thinner towards the bottom edge, where the screen itself continues it with a short fade
      if (veil < 1f) c.drawRect(0f, 0f, width, fillingBottom, Paints.fillingPaint(ColorUtils.alphaColor(1f - veil, color)));
      if (tgx101VeilShader == null || tgx101VeilHeight != (int) fillingBottom || tgx101VeilColor != color) {
        tgx101VeilHeight = (int) fillingBottom;
        tgx101VeilColor = color;
        // one smooth fade (user 2026-10-19 «под часами пусть просвечивает, но еле-еле. нужен плавный переход»): barely see-through
        // under the clock, .96 at the status bar's bottom, .92 at the header's bottom edge — no step anywhere
        float statusBar = MathUtils.clamp(headerView.getEffectiveTopOffset() / Math.max(1f, fillingBottom), .01f, .99f);
        tgx101VeilShader = new android.graphics.LinearGradient(0, 0, 0, Math.max(1, fillingBottom),
          new int[] {ColorUtils.alphaColor(.99f, color), ColorUtils.alphaColor(.975f, color), ColorUtils.alphaColor(.95f, color)}, // a bit denser (user 2026-10-19: text read through)
          new float[] {0f, statusBar, 1f}, android.graphics.Shader.TileMode.CLAMP);
      }
      tgx101VeilPaint.setShader(tgx101VeilShader);
      tgx101VeilPaint.setAlpha((int) (255 * veil));
      c.drawRect(0f, 0f, width, fillingBottom, tgx101VeilPaint);
      if (!veilOwner.tgx101HeaderShadowHidden()) ShadowView.drawDropShadow(c, 0, width, (int) shadowTop, dropShadowAlpha * (1f - veil));
    } else if (fillFactor == 1f && hideFactor == 0f) {
      c.drawRect(0f, 0f, width, fillingBottom, Paints.fillingPaint(color));
      if (radiusFactor != 0f && radiusColor != 0) {
        c.save();
        c.clipRect(0, 0, width, fillingBottom);
        float radius = (float) Math.sqrt(width * width + fillingBottom * fillingBottom) * .5f;
        float startX = Lang.rtl() ? Screen.dp(49f) / 2 - Screen.dp(3f) - Screen.dp(5f) : width - Screen.dp(49f) / 2 + Screen.dp(3f) + Screen.dp(5f);
        float endX = width / 2;
        float x = startX + (endX - startX) * radiusFactor;
        float y = headerView.getEffectiveTopOffset() + HeaderView.getSize(false) / 2 + Screen.dp(2f);
        c.drawCircle(x, y, radius * radiusFactor, Paints.fillingPaint(ColorUtils.alphaColor(.35f + .65f * radiusFactor, radiusColor)));
        // c.drawCircle(startX, y, Screen.dp(2f), Paints.fillingPaint(0xaaff0000));
        c.restore();
      }
      if (veilOwner == null || !veilOwner.tgx101HeaderShadowHidden()) ShadowView.drawDropShadow(c, 0, width, (int) shadowTop, dropShadowAlpha);
    } else {
      if (fillFactor == 1f) {
        c.drawRect(0f, 0f, width, fillingBottom, Paints.fillingPaint(color));
      } else {
        c.drawRect(0f, 0f, width, fillingBottom * fillFactor, Paints.fillingPaint(color));
      }
    }
    if (navigationController != null) {
      ViewController<?> current = navigationController.getCurrentStackItem();
      if (current != null) {
        current.drawTransform(c, width, (int) fillingBottom);
      }
      tgx101MatchStatusIcons(radiusFactor >= .5f && radiusColor != 0 && fillFactor == 1f && hideFactor == 0f ? radiusColor : color);
    }
    /*if (needStatusBar) {
      final int offset = getTopOffset();
      if (navigationController == null && offset > 0) {
        c.drawRect(0, 0, width, offset, Paints.fillingPaint(Theme.getColor(ColorId.statusBar)));
      }
    }*/
  }

  private final android.graphics.Paint tgx101VeilPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  private android.graphics.Shader tgx101VeilShader;
  private int tgx101VeilHeight, tgx101VeilColor;

  // TGx101 (user 2026-10-14 14:0x «строка состояния так и появилась»): the status bar is transparent edge to edge, the
  // header paints under it — the search header turns white there and the white icons vanished. Their tone follows what
  // is painted under them now (the bar colour itself is always transparent, so following it changed nothing)
  private int tgx101IconsColor;

  private void tgx101MatchStatusIcons (int color) {
    if (color == tgx101IconsColor || android.graphics.Color.alpha(color) < 200) return;
    tgx101IconsColor = color;
    headerView.post(() -> {
      android.view.Window window = org.thunderdog.challegram.tool.UI.getWindow();
      if (window != null && tgx101IconsColor == color) HeaderView.tgx101MatchStatusIcons(window, color);
    });
  }

  private void invalidate () {
    // invalidateSelf();
    headerView.invalidate();
  }

  private void invalidateOngoingBar () {
    // invalidateSelf();
    headerView.invalidate(0, playerTop, width, playerBottom);
  }

  private boolean isCurrentSection (int section) {
    return (ongoingSections & section) != 0 || (!showOngoingBar && lastBarType == section);
  }

  private boolean canBuildSection (int section) {
    int flags = this.ongoingSections & ~section;
    return section > flags;
  }

  private void drawOngoingBar (Canvas c) {
    int hide = (int) ((float) HeaderView.getPlayerSize() * hideFactor);
    int playerTop = this.playerTop - hide;
    int playerBottom = this.playerBottom - hide;
    float rectWidth;

    // (user 2026-12-11 «зелёная полоса во время звонка… почему она обрезана?»): the bar stopped where a sliding popup screen's
    // restored strip began — the line under it and its fill ended short, the strip on the right stood in another colour.
    // The bar is over the whole header: it takes the whole width
    rectWidth = width;

    if (isCurrentSection(SECTION_CALL)) {
      drawOngoingCall(c, playerTop, rectWidth, playerBottom);
    } else if (isCurrentSection(SECTION_AUDIO)) {
      drawOngoingAudio(c, playerTop, rectWidth, playerBottom);
    }
  }

  // Audio (new)

  private Tdlib currentTrackTdlib;
  private TdApi.Message currentTrack;

  // The bar takes the colours of the track's cover (user 2026-11-04, player mockup)
  private final org.thunderdog.challegram.player.Tgx101CoverTint.Animated tgx101Tint = new org.thunderdog.challegram.player.Tgx101CoverTint.Animated(() -> {
    if (headerView != null) invalidateOngoingBar();
  });

  private void tgx101UpdateTint (Tdlib tdlib, TdApi.Message track) {
    boolean[] sync = {true};
    final boolean visible = hasVisibleOngoingBar();
    org.thunderdog.challegram.player.Tgx101CoverTint.request(tdlib, track, colors -> {
      if (currentTrack == track) {
        tgx101Tint.set(colors, visible || !sync[0]);
      }
    });
    sync[0] = false;
  }

  @Override
  public void onTrackChanged (Tdlib tdlib, @Nullable TdApi.Message newTrack, int fileId, int state, float progress, boolean byUser) {
    boolean changedTrack = false;
    if (newTrack != null && state != TGPlayerController.STATE_NONE && (currentTrack != newTrack || playingMessage == null)) {
      tgx101ResetSwipe(); // the same track played again after it was swiped away too
    }
    if (currentTrackTdlib != tdlib || currentTrack != newTrack) {
      if (currentTrack != null) {
        TdlibManager.instance().player().removeTrackListener(currentTrackTdlib, currentTrack, this);
      }
      currentTrack = newTrack;
      currentTrackTdlib = tdlib;
      changedTrack = true;
      if (newTrack != null && headerView != null) {
        tgx101UpdateTint(tdlib, newTrack);
      }
    }
    boolean isPlaying = state == TGPlayerController.STATE_PLAYING;
    TdApi.Message newMessage = newTrack != null && state != TGPlayerController.STATE_NONE ? newTrack : null;
    boolean updatePlay;
    if (this.playingMessageTdlib != tdlib || this.playingMessage != newMessage) {
      this.playingMessageTdlib = tdlib;
      this.playingMessage = newMessage;
      boolean show = newMessage != null;
      setShowOngoingSection(SECTION_AUDIO, show, true, false);
      updatePlay = show;
    } else {
      updatePlay = newTrack != null && TGPlayerController.compareTracks(newTrack, playingMessage);
    }
    if (updatePlay) {
      setIsPlaying(isPlaying, hasVisibleOngoingBar());
      if (changedTrack) {
        TdlibManager.instance().player().addTrackListener(tdlib, newTrack, this);
      }
    }
  }

  @Override
  public void onTrackContentChanged (Tdlib tdlib, @NonNull TdApi.Message track) {
    boolean isShown = isCurrentSection(SECTION_AUDIO) && !isCurrentSection(SECTION_CALL);
    if (playingMessage == track && isShown) {
      final float seekFactor = this.seekFactor;
      buildAudio();
      this.seekFactor = seekFactor;
      invalidateOngoingBar();
    }
  }

  @Override
  public void onPlaybackSpeedChanged (int newSpeed) {
    UI.execute(() -> updateSpeedCounter(newSpeed, true));
  }

  @Override
  public void onTrackStateChanged (Tdlib tdlib, long chatId, long messageId, int fileId, int state) { }

  @Override
  public void onTrackPlayProgress (Tdlib tdlib, long chatId, long messageId, int fileId, float progress, long playPosition, long playDuration, boolean isBuffering) {
    if (currentTrack != null && !Td.isVideoNote(currentTrack.content)) {
      // (user 2026-12-01 11:36 «полоска воспроизведения голосового вверху иногда проскакивает и пролагивает», journal 11:30:54–
      // 11:31:04: the bar drew twice a second): the line's speed was guessed from the gaps between updates — two sources, uneven
      // gaps, the guess was dropped again and again and the line stood, then jumped. The sound's own pace: position over time
      long now = android.os.SystemClock.uptimeMillis();
      if (playDuration > 0 && !isBuffering) {
        if (tgx101LastPosAt != 0 && playPosition > tgx101LastPos && now - tgx101LastPosAt >= 40 && now - tgx101LastPosAt < 3000) {
          float pace = (playPosition - tgx101LastPos) / (float) (now - tgx101LastPosAt); // 1 at the normal speed
          if (pace > .2f && pace < 4.5f) {
            float rate = pace / playDuration;
            tgx101TrackRate = tgx101TrackRate > 0f ? tgx101TrackRate * .7f + rate * .3f : rate;
          }
        } else if (playPosition < tgx101LastPos) {
          tgx101TrackRate = 0f; // back: measure again
        }
        tgx101LastPos = playPosition;
        tgx101LastPosAt = now;
      } else {
        tgx101TrackRate = 0f;
      }
      setSeekFactor(progress);
    }
  }

  private long tgx101LastPos, tgx101LastPosAt;
  private float tgx101TrackRate; // per ms, from the sound's own pace
  private float tgx101LastShownSeek;

  // Audio

  public boolean playPause () {
    if (playingMessage != null) {
      TdlibManager.instance().player().playPauseMessage(playingMessageTdlib, playingMessage, null);
      return true;
    }
    return false;
  }

  /** music, which has a queue: a swipe to a side goes to the next song */
  private boolean tgx101IsMusic () {
    return playingMessage != null && playingMessage.content.getConstructor() == TdApi.MessageAudio.CONSTRUCTOR;
  }

  public void openPlayer () {
    if (navigationController == null || playingMessageTdlib == null || playingMessage == null) {
      return;
    }
    if (!Td.isAudio(playingMessage.content)) {
      if (playingMessage.chatId == 0 || playingMessage.id == 0) {
        return;
      }

      final BaseActivity context = UI.getContext(navigationController.getContext());

      if (TD.isScheduled(playingMessage)) {
        playingMessageTdlib.ui().openScheduledMessage(new TdlibContext(context, playingMessageTdlib), playingMessage);
      } else {
        playingMessageTdlib.ui().openMessage(new TdlibContext(context, playingMessageTdlib), playingMessage, null);
      }

      return;
    }
    PlaybackController c = new PlaybackController(navigationController.getContext(), playingMessageTdlib);
    if (c.prepare() != -1) {
      navigationController.navigateTo(c);
    }
  }

  @Override
  public void onPlayPause (int fileId, boolean isPlaying, boolean isUpdate) {
    setIsPlaying(isPlaying, true);
  }

  @Override
  public boolean needPlayProgress (int fileId) {
    return true;
  }

  @Override
  public void onPlayProgress (int fileId, float progress, boolean isUpdate) {
    setSeekFactor(progress);
  }

  private float seekFactor;

  // TGx101 (user 2026-11-26 «полосочка, которая бежит под закрепом, бежит рывками — сделай плавнее»): the position comes a
  // few times a second; between updates the line goes on at the measured rate (at most 0.6 s ahead, still on pause)
  private long tgx101SeekTime;
  private float tgx101SeekRate; // per ms
  private float tgx101SeekRateCandidate;

  /** (31.12.2026) the line asked for a frame after each frame: the header was drawn 120 times a second all the while a track
   *  played, for a line that moves a pixel in 20–200 ms. The next frame comes once it has half a dp to go */
  private final Runnable tgx101SeekFrame = this::invalidateOngoingBar;

  private void tgx101NextSeekFrame () {
    float rate = tgx101TrackRate > 0f ? tgx101TrackRate : tgx101SeekRate;
    long wait = rate > 0f && width > 0 ? (long) Math.min(500f, Screen.dpf(.5f) / (rate * width)) : 100;
    headerView.removeCallbacks(tgx101SeekFrame);
    if (wait <= 16) {
      invalidateOngoingBar();
    } else {
      headerView.postDelayed(tgx101SeekFrame, wait);
    }
  }

  private float tgx101ShownSeek () {
    float rate = tgx101TrackRate > 0f ? tgx101TrackRate : tgx101SeekRate;
    float shown;
    if (!isAudioPlaying || rate <= 0f || tgx101SeekTime == 0) {
      shown = seekFactor;
    } else {
      long dt = Math.min(tgx101TrackRate > 0f ? 1500 : 600, android.os.SystemClock.uptimeMillis() - tgx101SeekTime);
      shown = Math.min(1f, seekFactor + rate * dt);
    }
    // never a step back for a small difference — the line waits for the sound instead (a real seek back goes at once)
    if (isAudioPlaying && shown < tgx101LastShownSeek && tgx101LastShownSeek - shown < .03f) shown = tgx101LastShownSeek;
    tgx101LastShownSeek = shown;
    return shown;
  }

  public void setSeekFactor (float seekFactor) { // 0f -> 1f length of the player seek
    long now = android.os.SystemClock.uptimeMillis();
    if (tgx101SeekTime != 0 && seekFactor > this.seekFactor && now - tgx101SeekTime < 2000 && now > tgx101SeekTime) {
      float rate = (seekFactor - this.seekFactor) / (now - tgx101SeekTime);
      // (user 2026-11-28, recording: after a seek forward the line ran on 15 % past the place, then jumped back) a seek
      // forward is a step, not a speed: it measured as a rate many times the playing one and the line glided on at it.
      // A rate far from the one known starts the measuring again; a new rate is taken only once two steps agree
      if (tgx101SeekRate > 0f) {
        if (rate > tgx101SeekRate * 2.5f || rate < tgx101SeekRate / 2.5f) {
          tgx101SeekRate = 0f;
          tgx101SeekRateCandidate = 0f;
        } else {
          tgx101SeekRate = tgx101SeekRate * .6f + rate * .4f;
        }
      } else if (tgx101SeekRateCandidate > 0f && rate < tgx101SeekRateCandidate * 1.6f && rate > tgx101SeekRateCandidate / 1.6f) {
        tgx101SeekRate = (tgx101SeekRateCandidate + rate) / 2f;
      } else {
        tgx101SeekRateCandidate = rate;
      }
    } else if (seekFactor < this.seekFactor || now - tgx101SeekTime >= 2000) {
      tgx101SeekRate = 0f; // a seek back or a long gap: measure again
      tgx101SeekRateCandidate = 0f;
    }
    tgx101SeekTime = now;
    if (this.seekFactor != seekFactor) {
      final int oldWidth = (int) ((float) width * this.seekFactor);
      this.seekFactor = seekFactor;
      final int newWidth = (int) ((float) width * seekFactor);
      if (oldWidth != newWidth) {
        invalidateOngoingBar();
      }
    }
  }

  private boolean isAudioPlaying;

  private static String buildPrivateTitle (Tdlib tdlib, TdApi.Message message) {
    String title;
    if (tdlib.isSelfSender(message)) {
      title = Lang.getString(R.string.FromYou);
    } else {
      title = tdlib.messageAuthor(message);
      if (StringUtils.isEmpty(title)) {
        title = Lang.getString(Td.isVideoNote(message.content) ? R.string.AttachRound : R.string.AttachAudio);
      }
    }
    return title;
  }

  private final DateChangeListener timeFormatListener = new DateChangeListener() {
    @Override
    public void onTimeFormatChanged () {
      if (playingMessage != null && !Td.isAudio(playingMessage.content) &&
        isCurrentSection(SECTION_AUDIO) && !isCurrentSection(SECTION_CALL)) {
        final float seekFactor = HeaderFilling.this.seekFactor;
        buildAudio();
        HeaderFilling.this.seekFactor = seekFactor;
        invalidateOngoingBar();
      }
    }
  };

  private void buildAudio () {
    if (playPausePath == null) {
      playPausePath = new Path();
    }

    this.seekFactor = 0f;
    tgx101LastShownSeek = 0f; tgx101TrackRate = 0f; tgx101LastPos = 0; tgx101LastPosAt = 0; // TGx101: a new track starts its line afresh
    String title, subtitle;
    String fileName = null;
    boolean isVoice = false;

    if (playingMessage.content.getConstructor() != TdApi.MessageAudio.CONSTRUCTOR) {
      title = buildPrivateTitle(playingMessageTdlib, playingMessage);
      if (TD.isScheduled(playingMessage)) {
        subtitle = Lang.getString(R.string.ScheduledMessage);
      } else if (playingMessage.date != 0) {
        subtitle = Lang.getRelativeTimestamp(playingMessage.date, TimeUnit.SECONDS, true, 5);
      } else {
        subtitle = null;
      }
      isVoice = playingMessage.content.getConstructor() == TdApi.MessageVoiceNote.CONSTRUCTOR;
    } else {
      TdApi.Audio audio = ((TdApi.MessageAudio) playingMessage.content).audio;
      title = TD.getTitle(audio);
      subtitle = TD.getSubtitle(audio);
      fileName = audio.fileName;
    }

    if (title != null) {
      title = title.trim();
    }
    if (subtitle != null) {
      subtitle = subtitle.trim();
    }
    if (title != null && subtitle != null && title.length() > 0 && subtitle.length() > 0) {
      subtitle = isVoice && !TD.isScheduled(playingMessage) ? " " + subtitle : " — " + subtitle;
    }

    if (StringUtils.isEmpty(subtitle) && StringUtils.isEmpty(title) && fileName != null) {
      subtitle = fileName.trim();
    }

    setText(StringUtils.isEmpty(title) ? null : title, StringUtils.isEmpty(subtitle) ? null : subtitle, Screen.dp(TGX101_AUDIO_TEXT_LEFT_DP + (SIZE + GAP) * (tgx101ShowsNext() ? 3 : 2) + OFFSET + TGX101_SPEED_GAP));
  }

  private void drawOngoingAudio (Canvas c, int playerTop, float rectWidth, int playerBottom) {
    rectWidth = Math.round(rectWidth); // (user 2026-11-05, screenshot) two pieces split at a fraction of a pixel left a vertical line between them
    if (restoreRect && restorePixels > 0) {
      c.drawRect(rectWidth, playerTop, width, playerBottom, Paints.fillingPaint(tgx101BarFill()));
    }

    final int playerFillingColor = ColorUtils.alphaColor(dropShadowAlpha, tgx101BarFill());
    final int customText = tgx101ScreenText();
    final int seekColor = customText != 0 ? customText : tgx101Tint.accent(Theme.getColor(ColorId.headerBarCallActive));
    // (user 2026-11-05) with a screen's header gone the bar is a line of the progress under the status bar
    final int collapsedBottom = playerTop + Screen.dp(TGX101_BAR_LINE_DP);
    final int shownBottom = tgx101BarCollapse > 0f ? (int) (playerBottom + (collapsedBottom - playerBottom) * tgx101BarCollapse) : playerBottom;

    c.drawRect(0, playerTop, rectWidth, shownBottom, Paints.fillingPaint(playerFillingColor));
    if (tgx101BarCollapse == 0f && tgx101PlayerOnHeader()) { // the same line as over the pinned bar; gone before the bar has slid away
      float edge = Math.max(0f, 1f - Math.max(hideFactor, tgx101BarFold) / .4f) * MathUtils.clamp((showFactor - .6f) / .4f);
      c.drawRect(0, playerTop, rectWidth, playerTop + Math.max(1, Screen.dp(.5f)), Paints.fillingPaint(ColorUtils.alphaColor(.16f * edge * dropShadowAlpha, customText != 0 ? customText : Theme.headerTextColor())));
    }
    if (seekFactor != 0f) {
      float shownSeek = tgx101ShownSeek();
      // TGx101 (user 2026-11-27 23:52, video: «голосовое всё равно уходит с белой подложкой»): a voice played to the end
      // left the line at full width, and as the bar folded away the line stayed bright under it — a white stroke across the
      // screen. The line fades with the bar's own height as it leaves (the last 60 % of it)
      // (2026-11-28, the user's recording: the bar doesn't shrink, it slides up under the header by hideFactor — the line,
      // at its bottom, was the last thing seen, a bright stroke riding up) it goes in the first 40 % of the slide
      float lineAlpha = tgx101BarCollapse > 0f ? 1f : Math.max(0f, 1f - hideFactor / .4f);
      // (user 2026-12-10, third time «когда голосовое заканчивается, закрывается с белым следом»; recording 13:29: a white
      // 1 px row rode up the whole slide) at the end the bar leaves by showFactor 1 → 0, not hideFactor — the line kept full
      // alpha. It goes in the first 40 % of that slide too
      lineAlpha *= MathUtils.clamp((showFactor - .6f) / .4f);
      lineAlpha *= Math.max(0f, 1f - tgx101BarFold / .4f); // the same under a header that folds up
      c.drawRect(0, shownBottom - (Screen.dp(1f) + 1) - (int) (Screen.dp(1f) * tgx101BarCollapse), width * shownSeek, shownBottom, Paints.fillingPaint(ColorUtils.alphaColor(dropShadowAlpha * lineAlpha, seekColor)));
      if (shownSeek != seekFactor) tgx101NextSeekFrame(); // the line glides between the updates
    }
    if (tgx101BarCollapse >= 1f) return;

    final float tgx101ShownAlpha = dropShadowAlpha;
    final int tgx101CollapseSave = tgx101BarCollapse > 0f ? c.save() : -1;
    if (tgx101BarCollapse > 0f) {
      c.clipRect(0, playerTop, width, shownBottom);
      dropShadowAlpha *= Math.max(0f, 1f - tgx101BarCollapse * 1.6f);
    }
    final boolean tgx101Swiped = tgx101SwipeDx != 0f && width > 0;
    if (tgx101Swiped) {
      dropShadowAlpha *= Math.max(0f, 1f - Math.abs(tgx101SwipeDx) / (width * .7f));
      c.save();
      c.translate(tgx101SwipeDx, 0f);
    }

    if (speedCounter != null) {
      // (user 2026-11-04 14:53, a screenshot of another client: «закрыть справа на всех подобных окнах»): ▶ on the left, then the
      // title, the speed and ✕ on the right; «next» only for music, it has a queue
      speedCounter.draw(c, getRightButtonCenter(width - Screen.dp(TGX101_SPEED_GAP), 1), (playerBottom + playerTop) / 2f, Gravity.CENTER, tgx101Swiped ? dropShadowAlpha : 1f);
    }

    TdApi.File file = TD.getFile(playingMessage);
    DrawAlgorithms.drawPlayPause(c, Screen.dp(28f), playerBottom - Size.getHeaderPlayerSize() / 2, Screen.dp(12f), playPausePath, playPauseDrawFactor, playPauseDrawFactor = playPauseFactor, file != null ? TD.getFileProgress(file) : 1f, ColorUtils.alphaColor(dropShadowAlpha, tgx101BarIcon()));

    if (tgx101ShowsNext()) {
      Drawables.draw(c, forwardIcon, getRightButtonLeft(width - Screen.dp(TGX101_SPEED_GAP), 2), playerBottom - Size.getHeaderPlayerSize() / 2 - forwardIcon.getMinimumHeight() / 2, dropShadowAlpha == 1f && customText == 0 ? Paints.getIconGrayPorterDuffPaint() : Paints.getPorterDuffPaint(ColorUtils.alphaColor(dropShadowAlpha, tgx101BarIcon())));
    }
    drawCloseIcon(c, playerTop, width, playerBottom, true);

    final int textLeft = Screen.dp(TGX101_AUDIO_TEXT_LEFT_DP);
    if (tgx101TextSwap < 1f) {
      final int oldTop = playerTop + Screen.dp(9f);
      final float oldAlpha = (1f - tgx101TextSwap) * dropShadowAlpha;
      if (tgx101OldTitle != null) {
        tgx101OldTitle.draw(c, textLeft, oldTop, tgx101TextSet(), oldAlpha);
      }
      if (tgx101OldSubtitle != null) {
        tgx101OldSubtitle.draw(c, textLeft + (tgx101OldTitle != null ? tgx101OldTitle.getWidth() : 0), oldTop, tgx101TextSet(), oldAlpha);
      }
    }
    drawOngoingText(c, playerTop, rectWidth, playerBottom, textLeft, tgx101TextSet(), tgx101TextSwap, tgx101TextSwap);

    if (tgx101Swiped) {
      c.restore();
    }
    if (tgx101CollapseSave != -1) c.restoreToCount(tgx101CollapseSave);
    dropShadowAlpha = tgx101ShownAlpha;
  }

  private static final float TGX101_AUDIO_TEXT_LEFT_DP = 56f;
  // (user 2026-11-04 14:59 «больше расстояния между крестиком и скоростью, пожертвуй названием»)
  private static final int TGX101_SPEED_GAP = 16;

  /** Which button of the player bar is under x: 0 ✕, 1 the speed, 2 next, more for the title */
  private int tgx101AudioButtonIndex (float x) {
    if (x >= width - Screen.dp(OFFSET + SIZE + TGX101_SPEED_GAP / 2f)) return 0;
    return Math.max(1, getRightButtonIndex(width - Screen.dp(TGX101_SPEED_GAP), x));
  }

  private boolean tgx101ShowsNext () {
    // TGx101 (user 2026-11-20 «зачем нам кнопка перемотки в закрепе плеера, если можно свайпать и музыка будет
    // перелистываться?»): a swipe to a side already goes to the next song — no ⏭ on the bar
    return false;
  }

  private void drawCloseIcon (Canvas c, int playerTop, float rectWidth, int playerBottom, boolean alignRight) {
    float cx = alignRight ? rectWidth - Screen.dp(50f) / 2 : Screen.dp(28f);
    DrawAlgorithms.drawMark(c, cx, playerTop + (playerBottom - playerTop) / 2, 1f, Screen.dp(9f), Paints.getProgressPaint(ColorUtils.alphaColor(dropShadowAlpha, isCurrentSection(SECTION_AUDIO) ? tgx101BarIcon() : Theme.iconColor()),  Screen.dp(2f)));
  }

  // Ongoing bar text

  private String title, subtitle;
  private Text trimmedTitle, trimmedSubtitle;

  // The next track on the bar: the old name fades as the new one comes (user 2026-11-04, player mockup)
  private Text tgx101OldTitle, tgx101OldSubtitle;
  private float tgx101TextSwap = 1f;
  private final FactorAnimator tgx101TextSwapAnimator = new FactorAnimator(0, new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      tgx101TextSwap = factor;
      if (headerView != null) invalidateOngoingBar();
    }

    @Override
    public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
      if (finalFactor == 1f) {
        tgx101OldTitle = tgx101OldSubtitle = null;
      }
    }
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 220L);

  private void setText (String title, String text, int textPadding) {
    boolean changed = lastTextPadding != 0 && lastTextPadding != textPadding;
    final boolean renamed = !StringUtils.equalsOrBothEmpty(this.title, title) || !StringUtils.equalsOrBothEmpty(this.subtitle, text);
    if (renamed && headerView != null && isCurrentSection(SECTION_AUDIO) && hasVisibleOngoingBar() && (trimmedTitle != null || trimmedSubtitle != null)) {
      tgx101OldTitle = trimmedTitle;
      tgx101OldSubtitle = trimmedSubtitle;
      tgx101TextSwap = 0f;
      tgx101TextSwapAnimator.forceFactor(0f);
      tgx101TextSwapAnimator.animateTo(1f);
    }
    if (!StringUtils.equalsOrBothEmpty(this.title, title)) {
      this.title = title;
      changed = true;
    }
    if (!StringUtils.equalsOrBothEmpty(this.subtitle, text)) {
      this.subtitle = text;
      changed = true;
    }
    if (changed) {
      trimText(textPadding);
    }
  }

  private int lastTextPadding;

  private void trimText (int textPadding) {
    this.lastTextPadding = textPadding;
    trimTitle(textPadding);
    trimSubtitle(textPadding);
  }

  private void trimTitle (int padding) {
    if (width != 0) {
      final int availWidth = width - padding;
      this.trimmedTitle = !StringUtils.isEmpty(title) && availWidth > 0 ? new Text.Builder(title, availWidth, Paints.getTitleStyleProvider(), TextColorSets.Regular.NORMAL).singleLine().allBold().build() : null;
      if (trimmedTitle != null && !StringUtils.isEmpty(subtitle) && isCurrentSection(SECTION_CALL)) {
        // a long name gives way to the call's time or state, which was cut or gone beside it
        final int statusWidth = new Text.Builder(subtitle, availWidth, Paints.getTitleStyleProvider(), TextColorSets.Regular.LIGHT).singleLine().build().getWidth();
        if (trimmedTitle.getWidth() + statusWidth > availWidth) {
          this.trimmedTitle = new Text.Builder(title, Math.max(availWidth - statusWidth, (int) (availWidth * .4f)), Paints.getTitleStyleProvider(), TextColorSets.Regular.NORMAL).singleLine().allBold().build();
        }
      }
    }
  }

  private int getTitleWidth () {
    return (trimmedTitle != null ? trimmedTitle.getWidth() : 0);
  }

  private void trimSubtitle (int textPadding) {
    if (width != 0) {
      final int availWidth = width - textPadding - getTitleWidth();
      this.trimmedSubtitle = !StringUtils.isEmpty(subtitle) && availWidth > Screen.dp(16) ? new Text.Builder(subtitle, availWidth, Paints.getTitleStyleProvider(), TextColorSets.Regular.LIGHT).singleLine().build() : null;
    }
  }

  private void drawOngoingText (Canvas c, int playerTop, float rectWidth, int playerBottom, int textLeft, TextColorSet theme, float titleAlpha, float textAlpha) {
    int textTop = Screen.dp(9f);
    if (trimmedTitle != null) {
      trimmedTitle.draw(c, textLeft, playerTop + textTop, theme, titleAlpha * dropShadowAlpha);
    }
    if (trimmedSubtitle != null) {
      trimmedSubtitle.draw(c, textLeft + getTitleWidth(), playerTop + textTop, theme, textAlpha * dropShadowAlpha);
    }
  }

  // Audio play state

  private static final int ANIMATOR_PLAY_ID = 1;
  private FactorAnimator playAnimator;
  private Path playPausePath;
  private float playPauseFactor, playPauseDrawFactor = -1;

  public void setIsPlaying (boolean isPlaying, final boolean animated) {
    if (this.isAudioPlaying != isPlaying) {
      this.isAudioPlaying = isPlaying;
      final float toFactor = isPlaying ? 1f : 0f;
      if (animated) {
        if (playAnimator == null) {
          playAnimator = new FactorAnimator(ANIMATOR_PLAY_ID, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 160l, this.playPauseFactor);
        }
        playAnimator.animateTo(toFactor);
      } else {
        if (playAnimator != null) {
          playAnimator.forceFactor(toFactor);
        }
        setPlayPauseFactor(toFactor);
      }
    }
  }

  private void setPlayPauseFactor (float playPauseFactor) {
    if (this.playPauseFactor != playPauseFactor) {
      this.playPauseFactor = playPauseFactor;
      invalidateOngoingBar();
    }
  }

  public void setSeekAnimated (float seekTo, int duration) {
    setSeekFactor(seekTo);
  }

  // Calls

  private Tdlib callTdlib;
  private TdApi.Call call;

  private int getCallId () {
    return call != null ? call.id : 0;
  }

  private void initCallListeners () {
    TdlibManager.instance().calls().addCurrentCallListener(this);
    setCall(TdlibManager.instance().calls().getCurrentCallTdlib(), TdlibManager.instance().calls().getCurrentCall(), true);
    org.thunderdog.challegram.voip.Tgx101GroupCall.addGlobalListener(this);
    onCurrentGroupCallUpdated(org.thunderdog.challegram.voip.Tgx101GroupCall.active());
  }

  // TGx101 (user 2026-10-14, voice chats step 2): «you're in a voice chat» — the call bar under the header while the
  // voice chat's own screen is closed (that screen is a popup, the bar is hidden there): tap — back to it, the
  // microphone on the left, leave on the right. A 1:1 call keeps the bar when both run

  private @Nullable org.thunderdog.challegram.voip.Tgx101GroupCall groupCall;

  private boolean showsGroupCall () {
    return call == null && groupCall != null;
  }

  @Override
  public void onCurrentGroupCallUpdated (@Nullable org.thunderdog.challegram.voip.Tgx101GroupCall groupCall) {
    boolean was = this.groupCall != null;
    this.groupCall = groupCall;
    if (call != null) return;
    boolean show = groupCall != null && org.thunderdog.challegram.unsorted.Settings.instance().showTgx101CallBar();
    if (was != (groupCall != null)) {
      org.thunderdog.challegram.Tgx101Diag.mark("voice chat bar: " + (groupCall != null ? "shown" : "gone"));
    }
    setShowOngoingSection(SECTION_CALL, show, true, false);
  }

  private void buildGroupCall () {
    org.thunderdog.challegram.voip.Tgx101GroupCall gc = groupCall;
    if (gc == null) return;
    String status;
    TdApi.GroupCall info = gc.getGroupCall();
    if (gc.getState() == org.thunderdog.challegram.voip.Tgx101GroupCall.STATE_CONNECTING) {
      status = Lang.getString(R.string.Tgx101VoiceChatBarLoading);
    } else if (info != null) {
      status = Lang.plural(R.string.xMembers, info.participantCount);
    } else {
      status = Lang.getString(R.string.Tgx101VoiceChat);
    }
    setText(gc.getTitle(), "  " + status, tgx101CallTextPadding(true, false));
    setCallMuted(gc.isMuted(), isOngoingBarVisible());
    setCallActive(true, true, null);
    setCallIncoming(false, isOngoingBarVisible());
    setCallFlashing(false);
    setCallIsLooping(false);
  }

  @Override
  public void onCurrentCallChanged (final Tdlib tdlib, @Nullable final TdApi.Call call) {
    UI.post(() -> setCall(tdlib, call, false));
  }

  @Override
  public void onCallUpdated (final TdApi.Call call) {
    if (getCallId() == call.id) {
      updateCall(call);
    }
  }

  @Override
  public void onCallStateChanged (final int callId, final int newState) {
    if (getCallId() == callId && newState == CallState.ESTABLISHED) {
      buildCall();
      invalidateOngoingBar();
    }
  }

  @Override
  public void onCallBarsCountChanged (int callId, int barsCount) { }

  @Override
  public void onCallSettingsChanged (final int callId, final CallSettings settings) {
    if (getCallId() == callId) {
      setCallMuted(settings.isMicMuted(), isOngoingBarVisible());
    }
  }

  private TdApi.CallState previousCallState;

  private void updateCall (TdApi.Call call) {
    this.previousCallState = this.call != null ? this.call.state : null;
    this.call = call;
    buildCall();
    invalidateOngoingBar();
  }

  private boolean tgx101RemoteMicOff;
  private Drawable tgx101MicOffIcon;

  private void buildCall () {
    if (call == null) {
      buildGroupCall();
      return;
    }
    TdApi.User user = callTdlib.cache().user(call.userId);
    String callState;
    if (previousCallState != null && call.state.getConstructor() == TdApi.CallStateHangingUp.CONSTRUCTOR) {
      callState = TD.getCallState2(call, previousCallState, TdlibManager.instance().calls().getCallDuration(callTdlib, call.id), true);
    } else {
      callState = TD.getCallState(call, TdlibManager.instance().calls().getCallDuration(callTdlib, call.id), true);
    }
    // (user 2026-11-27): the other side's microphone off — a sign before the time
    // (user 2026-12-11 «значок того что человек без микрофона нужно переделать»: it was the 🔇 emoji, a crossed speaker —
    // the muted chat's sign): a person with crossed speech waves (our own crossed microphone is on the left), drawn by drawOngoingCall
    tgx101RemoteMicOff = !TD.isFinished(call) && org.thunderdog.challegram.voip.Tgx101RemoteMute.isMuted(call.id);
    if (!TD.isFinished(call) && org.thunderdog.challegram.voip.Tgx101RemoteMute.isReconnecting(call.id)) {
      callState = Lang.getString(R.string.Tgx101CallReconnecting); // (user 2026-12-11) instead of the timer while the connection is restored
    }
    setText(TD.getUserName(user), "  " + callState, tgx101CallTextPadding(!TD.isFinished(call), tgx101RemoteMicOff));
    if (!TD.isFinished(call)) {
      CallSettings settings = callTdlib.cache().getCallSettings(call.id);
      setCallMuted(settings != null && settings.isMicMuted(), isOngoingBarVisible());
    }
    setCallActive(!TD.isFinished(call), true, call != null ? call.state : null);
    if (!TD.isFinished(call)) {
      // (user 2026-12-28 «бросил трубку — на мгновение появился микрофончик»): an unanswered call goes out as it was, an incoming
      // one, not through the look of a conversation
      setCallIncoming(!call.isOutgoing && call.state.getConstructor() == TdApi.CallStatePending.CONSTRUCTOR, isOngoingBarVisible());
    }
    setCallFlashing(TD.getCallNeedsFlashing(call));
    updateCallLooping();
  }

  private void setCall (@Nullable Tdlib tdlib, @Nullable TdApi.Call call, final boolean force) {
    if (this.call != null) {
      this.callTdlib.cache().unsubscribeFromCallUpdates(this.call.id, this);
    }
    final Tdlib oldTdlib = this.callTdlib;
    final TdApi.Call oldCall = this.call;
    if (call != null) {
      this.call = call;
      this.callTdlib = tdlib;
      tdlib.cache().subscribeToCallUpdates(call.id, this);
    }
    if (call != null || oldCall == null || force) {
      this.call = call;
      setShowOngoingSection(SECTION_CALL, (call != null || groupCall != null) && org.thunderdog.challegram.unsorted.Settings.instance().showTgx101CallBar(), false, force); // TGx101: can be turned off
    } else {
      UI.post(() -> {
        if (HeaderFilling.this.callTdlib != null && HeaderFilling.this.callTdlib.id() == oldTdlib.id() &&
          HeaderFilling.this.call != null && oldCall.id == HeaderFilling.this.call.id) {
          HeaderFilling.this.call = null;
          HeaderFilling.this.callTdlib = null;
          setShowOngoingSection(SECTION_CALL, groupCall != null && org.thunderdog.challegram.unsorted.Settings.instance().showTgx101CallBar(), true, false);
        }
      }, isOngoingBarVisible() ? 2000 : 0);
    }
  }

  private void updateCallLooping () {
    setCallIsLooping(call != null && call.state.getConstructor() == TdApi.CallStateReady.CONSTRUCTOR);
  }

  private boolean isCallLooping;

  private void setCallIsLooping (boolean isLooping) {
    if (this.isCallLooping != isLooping) {
      this.isCallLooping = isLooping;
      if (isLooping) {
        UI.post(this);
      } else {
        UI.removePendingRunnable(this);
      }
    }
  }

  @Override
  public void run () {
    if (call != null) {
      buildCall();
      invalidateOngoingBar();
      if (isCallLooping) {
        UI.post(this, getTimeTillNextUpdate());
      }
    }
  }

  private long getTimeTillNextUpdate () {
    return TdlibManager.instance().calls().getTimeTillNextCallDurationUpdate(callTdlib, call.id);
  }

  private boolean isCallActive;
  private static final int ANIMATOR_CALL_ACTIVE_ID = 4;
  private FactorAnimator callActiveAnimator;
  private float callActiveFactor;

  private void setCallActive (boolean isActive, boolean animated, TdApi.CallState state) {
    if (this.isCallActive != isActive) {
      // (user 2026-11-27, variant 1 «красный выдох»): the moment the call ends — the halo flashes red once and fades out
      tgx101CallEndedAt = !isActive && this.isCallActive && animated ? android.os.SystemClock.uptimeMillis() : 0;
      if (!isActive) this.tgx101WasTalking = isCallLooping;
      this.isCallActive = isActive;
      final float toFactor = isActive ? 1f : 0f;
      if (animated) {
        if (callActiveAnimator == null) {
          callActiveAnimator = new FactorAnimator(ANIMATOR_CALL_ACTIVE_ID, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, this.callActiveFactor);
        }
        callActiveAnimator.animateTo(toFactor);
      } else {
        if (callActiveAnimator != null) {
          callActiveAnimator.forceFactor(toFactor);
        }
        setCallActiveFactor(callActiveFactor);
      }
    }
  }

  private void setCallActiveFactor (float factor) {
    if (this.callActiveFactor != factor) {
      this.callActiveFactor = factor;
      invalidateOngoingBar();
    }
  }

  private boolean isCallPendingIncoming;
  private static final int ANIMATOR_CALL_INCOMING_ID = 5;
  private FactorAnimator callIncomingAnimator;
  private float callIncomingFactor;

  private void setCallIncoming (boolean isIncoming, boolean animated) {
    if (this.isCallPendingIncoming != isIncoming) {
      this.isCallPendingIncoming = isIncoming;
      final float toFactor = isIncoming ? 1f : 0f;
      if (animated) {
        if (callIncomingAnimator == null) {
          callIncomingAnimator = new FactorAnimator(ANIMATOR_CALL_INCOMING_ID, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, this.callIncomingFactor);
        }
        callIncomingAnimator.animateTo(toFactor);
      } else {
        if (callIncomingAnimator != null) {
          callIncomingAnimator.forceFactor(toFactor);
        }
        setCallIncomingFactor(toFactor);
      }
    }
  }

  private void setCallIncomingFactor (float factor) {
    if (this.callIncomingFactor != factor) {
      this.callIncomingFactor = factor;
      invalidateOngoingBar();
    }
  }

  private boolean isCallFlashing;
  private static final int ANIMATOR_CALL_FLASH_ID = 6;
  private FactorAnimator callFlashAnimator;
  private float callFlashFactor;

  private void setCallFlashing (boolean isCallFlashing) {
    if (this.isCallFlashing != isCallFlashing) {
      this.isCallFlashing = isCallFlashing;
      if (isCallFlashing) {
        if (callFlashAnimator == null) {
          callFlashAnimator = new FactorAnimator(ANIMATOR_CALL_FLASH_ID, this, AnimatorUtils.DECELERATE_INTERPOLATOR, CallController.CALL_FLASH_DURATION);
          callFlashAnimator.setStartDelay(CallController.CALL_FLASH_DELAY);
        }
        if (!callFlashAnimator.isAnimating()) {
          callFlashAnimator.forceFactor(0f);
          callFlashAnimator.animateTo(1f);
        }
      } else {
        flashCallBar.cancelIfScheduled();
        if (callFlashAnimator != null && callFlashAnimator.getFactor() == 0f) {
          callFlashAnimator.forceFactor(0f);
        }
      }
    }
  }

  private void setCallFlashFactor (float flashFactor) {
    if (this.callFlashFactor != flashFactor) {
      this.callFlashFactor = flashFactor;
      invalidateOngoingBar();
    }
  }

  private static final int ANIMATOR_CALL_MUTE_ID = 2;

  private boolean isCallMuted;
  private FactorAnimator callMuteAnimator;
  private float callMuteFactor;

  private void setCallMuted (boolean isCallMuted, boolean animated) {
    if (this.isCallMuted != isCallMuted) {
      this.isCallMuted = isCallMuted;
      final float toFactor = isCallMuted ? 1f : 0f;
      if (animated) {
        if (callMuteAnimator == null) {
          callMuteAnimator = new FactorAnimator(ANIMATOR_CALL_MUTE_ID, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, this.callMuteFactor);
        }
        callMuteAnimator.animateTo(toFactor);
      } else {
        if (callMuteAnimator != null) {
          callMuteAnimator.forceFactor(toFactor);
        }
        setCallMuteFactor(toFactor);
      }
    }
  }

  private void setCallMuteFactor (float factor) {
    if (this.callMuteFactor != factor) {
      this.callMuteFactor = factor;
      invalidateOngoingBar();
    }
  }

  private void toggleCallMute () {
    if (showsGroupCall()) {
      if (!groupCall.toggleMuted()) {
        UI.showToast(R.string.Tgx101VoiceChatMutedByAdmin, android.widget.Toast.LENGTH_SHORT);
      }
      setCallMuted(groupCall.isMuted(), true);
      return;
    }
    if (call != null) {
      CallSettings settings = callTdlib.cache().getCallSettings(call.id);
      if (settings == null) {
        settings = new CallSettings(callTdlib, call.id);
      }
      setCallMuted(!settings.isMicMuted(), true);
      settings.setMicMuted(isCallMuted);
    }
  }

  private void openCall () {
    if (showsGroupCall() && headerView != null) {
      org.thunderdog.challegram.ui.Tgx101GroupCallController.open(UI.getContext(headerView.getContext()));
      return;
    }
    TdlibManager.instance().calls().openCurrentCall();
  }

  // TGx101 (user 2026-11-27 «да, крась в цвет шапки, но когда идёт разговор кнопка трубки пусть дышит зелёным ореолом»):
  // with «Закреп в цвет шапки» the call bar is a row of the header; the state shows on the hang-up button, not in the colour
  private boolean tgx101CallOnHeader () {
    return org.thunderdog.challegram.unsorted.Settings.instance().tgx101PinnedHeader();
  }

  private static final float TGX101_HANG_WIDTH = 40f, TGX101_HANG_MARGIN = 10f;
  private static final float TGX101_CALL_TEXT_RIGHT = TGX101_HANG_MARGIN + TGX101_HANG_WIDTH + 8f, TGX101_CALL_SIGN_ROOM = 19f;

  /** right after the microphone; it's gone once the call is over */
  private static int tgx101CallTextLeft (boolean active) {
    return Screen.dp(active ? 50f : 16f);
  }

  // (user 2026-12-28 «исправь»): «Call ended» was cut with free room on both sides — all of it, up to the buttons, is the text's
  private static int tgx101CallTextPadding (boolean active, boolean withSign) {
    return tgx101CallTextLeft(active) + Screen.dp(TGX101_CALL_TEXT_RIGHT) + (withSign ? Screen.dp(TGX101_CALL_SIGN_ROOM) : 0);
  }

  private static final int TGX101_HANG_RED = 0xffe5484d, TGX101_ANSWER_GREEN = 0xff2f9e54;

  /** whether a text of this colour is read on the header */
  private static boolean tgx101ReadsOn (int color, int background) {
    return androidx.core.graphics.ColorUtils.calculateContrast(color | 0xff000000, background | 0xff000000) >= 3.0;
  }

  /** a round button of this colour would be lost on a header of nearly the same colour */
  private static boolean tgx101SameColor (int a, int b) {
    return Math.abs(android.graphics.Color.red(a) - android.graphics.Color.red(b))
      + Math.abs(android.graphics.Color.green(a) - android.graphics.Color.green(b))
      + Math.abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b)) < 120;
  }

  /** a green that stands out on the header's colour in any theme: lighter on a dark header, deeper on a light one */
  private static int tgx101ReadableGreen (int background) {
    float lum = (0.299f * android.graphics.Color.red(background) + 0.587f * android.graphics.Color.green(background) + 0.114f * android.graphics.Color.blue(background)) / 255f;
    return lum > .6f ? 0xff1e9e4a : lum > .35f ? 0xff4ce07a : 0xff3ddc6e;
  }

  private boolean tgx101HaloScheduled;
  private long tgx101CallEndedAt;
  private boolean tgx101WasTalking; // before the call ended: the line under the bar was green
  private static final long TGX101_EXHALE_MS = 900;
  private final Runnable tgx101HaloTick = () -> {
    tgx101HaloScheduled = false;
    invalidateOngoingBar();
  };

  private void drawOngoingCall (Canvas c, int playerTop, float rectWidth, int playerBottom) {
    final boolean onHeader = tgx101CallOnHeader();
    final int backgroundColor = onHeader ? tgx101ScreenFill() : ColorUtils.fromToArgb(Theme.getColor(ColorId.headerBarCallMuted), ColorUtils.fromToArgb(Theme.getColor(ColorId.headerBarCallActive), Theme.getColor(ColorId.headerBarCallIncoming), callIncomingFactor), (1f - callMuteFactor) * callActiveFactor);
    final int customText = onHeader ? tgx101ScreenText() : 0;
    final int fg = !onHeader ? 0xffffffff : customText != 0 ? customText : Theme.headerTextColor();
    if (restoreRect && restorePixels > 0) {
      c.drawRect(rectWidth, playerTop, width, playerBottom, Paints.fillingPaint(backgroundColor));
    }
    final int playerFillingColor = ColorUtils.alphaColor(dropShadowAlpha, backgroundColor);

    c.drawRect(0, playerTop, rectWidth, playerBottom, Paints.fillingPaint(playerFillingColor));
    if (onHeader) {
      // (user 2026-11-27 «дышащую кнопку убираем… во время звонка разделяющие полосы красятся из серого в зелёный, так,
      // чтобы читалось на любой теме»): the lines above and under the bar, grey → green while the call is on; when it ends
      // they flash red and go back to grey (variant 1 «красный выдох» moved onto the lines)
      int grey = ColorUtils.alphaColor(.35f, fg);
      int green = tgx101ReadableGreen(backgroundColor);
      int line = ColorUtils.fromToArgb(grey, green, isCallLooping ? callActiveFactor : 0f); // green once the call is connected, grey while it rings / connects
      final long exhale = tgx101CallEndedAt != 0 ? android.os.SystemClock.uptimeMillis() - tgx101CallEndedAt : -1;
      if (!isCallActive && exhale >= 0 && exhale < TGX101_EXHALE_MS) {
        float turn = Math.min(1f, exhale / 150f);
        float fade = exhale <= 150 ? 1f : 1f - (exhale - 150) / (float) (TGX101_EXHALE_MS - 150);
        line = ColorUtils.fromToArgb(grey, ColorUtils.fromToArgb(tgx101WasTalking ? green : grey, 0xffe53935, turn), fade * fade);
        if (!tgx101HaloScheduled && headerView != null) {
          tgx101HaloScheduled = true;
          headerView.postDelayed(tgx101HaloTick, 33);
        }
      }
      // (user 2026-11-27 «верхнюю в зелёный не красить; внизу — только если в чате есть закреп, между звонком и закрепом;
      // нет закрепа — зелёных полос нигде нет»); since 2026-12-22 the lower one is always there («даже если нет закрепа, всё
      // равно будет полосочка: идёт звонок — зелёная, кладёшь трубку — плавно краснеет»)
      int h = Math.max(2, Screen.dp(1.5f));
      c.drawRect(0, playerBottom - h, rectWidth, playerBottom, Paints.fillingPaint(ColorUtils.alphaColor(dropShadowAlpha, line)));
    }

    Paint iconPaint = onHeader ? Paints.getPorterDuffPaint(fg) : Paints.whitePorterDuffPaint();

    // Mute button
    // (user 2026-11-27 «во время звонка трубку красить в зелёный, но не ярко; микрофон — в синий, тоже не ярко»)
    // (same, «микрофон нажимаешь — из синего становится перечёркнутым серым»): blue → grey with the cross as it's muted
    final int micGrey = ColorUtils.alphaColor(.55f, fg);
    // (user 2026-12-02 16:51 «шапки, где звонок и микрофон — верни просто белый цвет, и всё»: blue on a blue header, and on a green
    // one, wasn't read): the header's own text colour — white on a coloured header — and grey with the cross once muted
    final int micColor = ColorUtils.fromToArgb(fg, micGrey, callMuteFactor);
    if (onHeader) iconPaint = Paints.getPorterDuffPaint(micColor);
    iconPaint.setAlpha((int) (255f * dropShadowAlpha * callActiveFactor * (1f - callIncomingFactor)));
    // (user 2026-11-04 «закрыть справа на всех подобных окнах: звонок, музыка, голосовое»): the microphone left, hanging up right
    int cx = Screen.dp(18f);
    int cy = playerTop + Screen.dp(6f);
    Drawables.draw(c, micIcon, cx, cy, iconPaint);
    DrawAlgorithms.drawCross(c, cx + micIcon.getMinimumWidth() / 2, cy + micIcon.getMinimumHeight() / 2, callMuteFactor, ColorUtils.color(iconPaint.getAlpha(), onHeader ? micGrey : fg), playerFillingColor);

    // Call button
    // (user 2026-12-28 «там непонятная трубка, она как бы просто лежит» → «красная кнопка: трубка в красном кружке, время
    // зелёное»): hanging up is a red round button, answering a green one, and once the call is over the circle goes grey
    final float answerFactor = callIncomingFactor * callActiveFactor;
    int circleColor = ColorUtils.fromToArgb(TGX101_HANG_RED, TGX101_ANSWER_GREEN, answerFactor);
    int handsetColor = 0xffffffff;
    if (tgx101SameColor(circleColor, backgroundColor)) {
      handsetColor = circleColor;
      circleColor = 0xffffffff;
    }
    circleColor = ColorUtils.fromToArgb(ColorUtils.fromToArgb(backgroundColor, fg, .25f), circleColor, callActiveFactor);
    handsetColor = ColorUtils.fromToArgb(fg, handsetColor, callActiveFactor);
    // (user 2026-12-28 «кружочек сильно близко к полосе… может, его капсулкой сделать»): lower and wider, in the middle
    // between the bar's top and the line under it
    final float hangHalfWidth = Screen.dp(TGX101_HANG_WIDTH) / 2f, hangHalfHeight = Screen.dp(22f) / 2f;
    final float hangX = width - Screen.dp(TGX101_HANG_MARGIN) - hangHalfWidth;
    final float hangY = (playerTop + playerBottom - (onHeader ? Math.max(2, Screen.dp(1.5f)) : 0)) / 2f;
    c.drawRoundRect(Paints.getRectF(hangX - hangHalfWidth, hangY - hangHalfHeight, hangX + hangHalfWidth, hangY + hangHalfHeight), hangHalfHeight, hangHalfHeight, Paints.fillingPaint(ColorUtils.alphaColor(dropShadowAlpha, circleColor)));
    iconPaint = Paints.getPorterDuffPaint(handsetColor);
    iconPaint.setAlpha((int) (255f * dropShadowAlpha));
    c.save();
    c.scale(.72f, .72f, hangX, hangY);
    if (answerFactor != 0f) c.rotate(225f * answerFactor, hangX, hangY);
    Drawables.draw(c, hangIcon, hangX - hangIcon.getMinimumWidth() / 2f, hangY - hangIcon.getMinimumHeight() / 2f, iconPaint);
    c.restore();
    iconPaint.setAlpha(0xff);

    // (user 2026-11-04 20:11 «мигающее сделать современным»): a soft breath, as on the call screen, not going out
    float textAlpha = ((float) 0xe0 / (float) 0xff) * (.775f + .225f * (float) Math.cos(2 * Math.PI * callFlashFactor));
    // TGx101 (user 2026-10-07 15:31 «по центру имя нужно отображать»): name and timer centred in the bar, never over the icons
    final boolean micOff = tgx101RemoteMicOff && call != null;
    final int signSize = Screen.dp(16f), signRoom = micOff ? Screen.dp(TGX101_CALL_SIGN_ROOM) : 0; // the subtitle starts with two spaces: the sign stands in them
    int textWidth = getTitleWidth() + signRoom + (trimmedSubtitle != null ? trimmedSubtitle.getWidth() : 0);
    int rightLimit = width - Screen.dp(TGX101_CALL_TEXT_RIGHT);
    int centeredLeft = (int) ((rectWidth - textWidth) / 2f);
    int callTextLeft = Math.max(tgx101CallTextLeft(isCallActive), Math.min(centeredLeft, rightLimit - textWidth));
    TextColorSet textTheme = onHeader ? (TextColorSet) () -> fg : TextColorSets.WHITE;
    final boolean talking = call != null ? isCallLooping && !org.thunderdog.challegram.voip.Tgx101RemoteMute.isReconnecting(call.id)
      : groupCall != null && groupCall.getState() != org.thunderdog.challegram.voip.Tgx101GroupCall.STATE_CONNECTING;
    final int green = tgx101ReadableGreen(backgroundColor);
    // green only where it's read: on a blue or a green header the time stays in the header's own text colour
    TextColorSet timeTheme = onHeader && talking && tgx101ReadsOn(green, backgroundColor) ? (TextColorSet) () -> green : textTheme;
    int textTop = Screen.dp(9f);
    if (trimmedTitle != null) {
      trimmedTitle.draw(c, callTextLeft, playerTop + textTop, textTheme, dropShadowAlpha);
    }
    if (micOff && tgx101MicOffIcon == null) {
      tgx101MicOffIcon = Drawables.get(R.drawable.tgx101_voice_over_off_24); // (user 2026-12-11 «перечёркнутый микрофон уже есть слева — это наш, у собеседника должен быть другой»)
    }
    if (micOff && tgx101MicOffIcon != null) {
      int signLeft = callTextLeft + getTitleWidth() + Screen.dp(6f);
      int signTop = playerTop + (HeaderView.getPlayerSize() - signSize) / 2;
      Paint signPaint = Paints.getPorterDuffPaint(fg);
      signPaint.setAlpha((int) (255f * textAlpha * dropShadowAlpha));
      c.save();
      c.translate(signLeft, signTop);
      float scale = signSize / (float) tgx101MicOffIcon.getMinimumWidth();
      c.scale(scale, scale);
      Drawables.draw(c, tgx101MicOffIcon, 0, 0, signPaint);
      c.restore();
      signPaint.setAlpha(0xff);
    }
    if (trimmedSubtitle != null) {
      trimmedSubtitle.draw(c, callTextLeft + getTitleWidth() + signRoom, playerTop + textTop, timeTheme, textAlpha * dropShadowAlpha);
    }
  }

  // Show/hide ongoing bar

  private boolean isOngoingBarVisible () {
    return showFactor > 0f && shadowTop > fillingBottom && hideFactor < 1f;
  }

  private static final int ANIMATOR_SHOW_ID = 0;
  private FactorAnimator barShowAnimator;

  private void setShowOngoingSection (int section, boolean isShowing, boolean needRebuild, boolean force) {
    if (BitwiseUtils.hasFlag(ongoingSections, section) != isShowing) {
      this.ongoingSections = BitwiseUtils.setFlag(ongoingSections, section, isShowing);
      if (isShowing) {
        if (canBuildSection(section)) {
          lastBarType = section;
          buildSection(section);
        }
      }/* else if ((ongoingSections & SECTION_LOCATION) != 0) {
        buildLocation();
      }*/ else if ((ongoingSections & SECTION_CALL) != 0) {
        buildCall();
      } else if ((ongoingSections & SECTION_AUDIO) != 0) {
        buildAudio();
      }
      if (isShowing || ongoingSections != 0) {
        invalidateOngoingBar();
      }
      showHideAnimated(ongoingSections != 0, force);
    } else {
      if (needRebuild) {
        buildSection(section);
      }
      invalidateOngoingBar();
    }
  }

  private void buildSection (int section) {
    switch (section) {
      /*case SECTION_LOCATION:
        buildLocation();
        break;*/
      case SECTION_CALL:
        buildCall();
        break;
      case SECTION_AUDIO:
        buildAudio();
        break;
    }
  }

  private void showHideAnimated (boolean show, boolean force) {
    if (this.showOngoingBar != show) {
      this.showOngoingBar = show;

      if (force) {
        setShowFactor(show ? 1f : 0f);
        return;
      }

      ViewController<?> c = navigationController != null ? navigationController.getCurrentStackItem() : null;
      // TGx101: the call bar appears while the call screen is open or the app is in the background — the slide-in then
      // played on return to the chats and pushed the list down. When nobody sees it, the bar is put in place at once.
      boolean allowAnimation = c != null && !c.usePopupMode() && UI.getUiState() == UI.State.RESUMED && !(c instanceof org.thunderdog.challegram.ui.CallController);
      final float toFactor = show ? 1f : 0f;
      if (allowAnimation) {
        if (barShowAnimator == null) {
          barShowAnimator = new FactorAnimator(ANIMATOR_SHOW_ID, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 200l, this.showFactor);
        }
        barShowAnimator.animateTo(toFactor);
      } else {
        if (barShowAnimator != null) {
          barShowAnimator.forceFactor(toFactor);
        }
        setShowFactor(toFactor);
      }
    } else if (showOngoingBar) {
      invalidate();
    }
  }

  private void setShowFactor (float playerFactor) {
    if (this.showFactor != playerFactor) {
      this.showFactor = playerFactor;
      layout();
      invalidate();

      UI.getContext(headerView.getContext()).getRoundVideoController().checkLayout();
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_SHOW_ID: {
        setShowFactor(factor);
        break;
      }
      case ANIMATOR_PLAY_ID: {
        setPlayPauseFactor(factor);
        break;
      }
      case ANIMATOR_CALL_MUTE_ID: {
        setCallMuteFactor(factor);
        break;
      }
      case ANIMATOR_CALL_ACTIVE_ID: {
        setCallActiveFactor(factor);
        break;
      }
      case ANIMATOR_CALL_INCOMING_ID: {
        setCallIncomingFactor(factor);
        break;
      }
      case ANIMATOR_CALL_FLASH_ID: {
        setCallFlashFactor(factor);
        break;
      }
    }
  }

  private final RateLimiter flashCallBar = new RateLimiter(() -> {
    if (isCallFlashing) {
      callFlashAnimator.animateTo(1f);
    }
  }, 100L, null);

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_CALL_FLASH_ID: {
        if (finalFactor == 1f) {
          callFlashAnimator.forceFactor(0f);
          if (isCallFlashing) {
            flashCallBar.run();
          }
        }
        break;
      }
    }
  }

  // Touch processing

  private float touchDownX, touchDownY;
  private float playbackOffsetY;

  private void performSoundFeedback () {
    if (headerView != null) {
      headerView.playSoundEffect(SoundEffectConstants.CLICK);
    }
  }

  // (user 2026-11-05 «свайп по плашке влево или вправо переключает треки; голосовые и кружки — пусть убирает»): to the side, music goes
  // to the next track (left) or the previous (right), and only ✕ closes it; a voice or video message closes as before.
  // (user 2026-11-04, player mockup) the music's bar: a swipe up or down opens the player, a swipe to a side follows the finger and closes
  private static final int TGX101_SWIPE_NONE = 0, TGX101_SWIPE_WATCHING = 1, TGX101_SWIPE_OPENED = 2, TGX101_SWIPE_SIDE = 3;
  private int tgx101SwipeMode;
  private float tgx101SwipeX, tgx101SwipeY, tgx101SwipeDx;
  private android.view.VelocityTracker tgx101SwipeVelocity;
  private FactorAnimator tgx101SwipeAnimator;
  private boolean tgx101SwipeCloses, tgx101SwipeSkips, tgx101SwipeSkipNext, tgx101SwipeComesIn;

  /** Music, and there's a track that way: dx &lt; 0 — the next */
  private boolean tgx101CanSwipeTo (float dx) {
    return TdlibManager.instance().audio().tgx101CanSkip(dx < 0);
  }

  private void tgx101SetSwipeDx (float dx) {
    if (tgx101SwipeDx != dx) {
      tgx101SwipeDx = dx;
      invalidateOngoingBar();
    }
  }

  private void tgx101CancelClicks (MotionEvent e) {
    MotionEvent cancel = MotionEvent.obtain(e);
    cancel.setAction(MotionEvent.ACTION_CANCEL);
    helper.onTouchEvent(headerView, cancel);
    cancel.recycle();
  }

  /** The bar is back in its place for what comes next: the voice message's ✕ brings the music */
  private void tgx101ResetSwipe () {
    if (tgx101SwipeComesIn || tgx101SwipeSkips) {
      return; // this very track's bar is on its way in
    }
    if (tgx101SwipeAnimator != null) {
      tgx101SwipeAnimator.cancel();
    }
    tgx101SwipeCloses = false;
    tgx101SwipeDx = 0f;
  }

  private void tgx101AnimateSwipeTo (float toDx, boolean closes, float velocity) {
    if (tgx101SwipeAnimator == null) {
      tgx101SwipeAnimator = new FactorAnimator(0, new FactorAnimator.Target() {
        @Override
        public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
          tgx101SetSwipeDx(tgx101SwipeFrom + (tgx101SwipeTo - tgx101SwipeFrom) * factor);
        }

        @Override
        public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
          if (finalFactor != 1f) return;
          if (tgx101SwipeCloses) {
            tgx101SwipeCloses = false;
            UI.hapticVibrate(headerView, false);
            TdlibManager.instance().player().stopPlayback(true);
          } else if (tgx101SwipeSkips) {
            tgx101SwipeSkips = false;
            UI.hapticVibrate(headerView, false);
            TdlibManager.instance().player().skip(tgx101SwipeSkipNext);
            // the next one comes in from the other side
            tgx101SwipeComesIn = true;
            tgx101SwipeDx = (tgx101SwipeSkipNext ? 1f : -1f) * width * .35f;
            tgx101AnimateSwipeTo(0f, false, 0f);
          } else {
            tgx101SwipeComesIn = false;
          }
        }
      }, AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);
    }
    tgx101SwipeFrom = tgx101SwipeDx;
    tgx101SwipeTo = toDx;
    tgx101SwipeCloses = closes;
    tgx101SwipeAnimator.setDuration(closes && Math.abs(velocity) > Screen.dp(800f) ? 120L : 180L);
    tgx101SwipeAnimator.forceFactor(0f);
    tgx101SwipeAnimator.animateTo(1f);
  }

  private float tgx101SwipeFrom, tgx101SwipeTo;

  public boolean onTouchEvent (MotionEvent e) {
    if (helper == null) {
      return false;
    }
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        tgx101SwipeMode = TGX101_SWIPE_NONE;
        if (isCurrentSection(SECTION_AUDIO) && !BitwiseUtils.hasFlag(ongoingSections, SECTION_CALL) && needClickAt(headerView, e.getX(), e.getY()) && playbackSpeedLayout == null && !tgx101SwipeCloses && !tgx101SwipeSkips && !tgx101SwipeComesIn) {
          tgx101SwipeMode = TGX101_SWIPE_WATCHING;
          tgx101SwipeX = e.getX();
          tgx101SwipeY = e.getY();
          if (tgx101SwipeVelocity == null) {
            tgx101SwipeVelocity = android.view.VelocityTracker.obtain();
          } else {
            tgx101SwipeVelocity.clear();
          }
          tgx101SwipeVelocity.addMovement(e);
          if (headerView.getParent() != null) {
            headerView.getParent().requestDisallowInterceptTouchEvent(true); // or «back» takes the side swipe
          }
        }
        break;
      }
      case MotionEvent.ACTION_MOVE: {
        if (tgx101SwipeMode == TGX101_SWIPE_WATCHING || tgx101SwipeMode == TGX101_SWIPE_SIDE) {
          tgx101SwipeVelocity.addMovement(e);
        }
        if (tgx101SwipeMode == TGX101_SWIPE_WATCHING) {
          final float dx = e.getX() - tgx101SwipeX, dy = e.getY() - tgx101SwipeY;
          final float slop = ViewConfiguration.get(headerView.getContext()).getScaledTouchSlop() * 1.5f;
          if (helper.inLongPress() || playbackSpeedLayout != null) {
            tgx101SwipeMode = TGX101_SWIPE_NONE;
          } else if (Math.hypot(dx, dy) > slop) {
            if (Math.abs(dx) > Math.abs(dy)) {
              tgx101SwipeMode = TGX101_SWIPE_SIDE;
              tgx101SwipeX = e.getX(); // no jump: it goes from here
              tgx101CancelClicks(e);
            } else if (tgx101IsMusic() && !(dy > 0 && needLongPress(tgx101SwipeX, tgx101SwipeY))) {
              // (user 2026-11-05) up or down; only down over the speed stays its picker
              tgx101SwipeMode = TGX101_SWIPE_OPENED;
              tgx101CancelClicks(e);
              openPlayer();
            } else {
              tgx101SwipeMode = TGX101_SWIPE_NONE;
            }
          }
        }
        if (tgx101SwipeMode == TGX101_SWIPE_SIDE) {
          float dx = e.getX() - tgx101SwipeX;
          if (tgx101IsMusic() && !tgx101CanSwipeTo(dx)) {
            dx *= .3f; // no track that way: it gives a little and comes back
          }
          tgx101SetSwipeDx(dx);
          return true;
        }
        if (tgx101SwipeMode == TGX101_SWIPE_OPENED) {
          return true;
        }
        break;
      }
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL: {
        final int mode = tgx101SwipeMode;
        tgx101SwipeMode = TGX101_SWIPE_NONE;
        if (mode == TGX101_SWIPE_SIDE) {
          float velocity = 0f;
          if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            tgx101SwipeVelocity.addMovement(e);
            tgx101SwipeVelocity.computeCurrentVelocity(1000);
            velocity = tgx101SwipeVelocity.getXVelocity();
          }
          final boolean flung = Math.abs(velocity) > Screen.dp(500f) && Math.signum(velocity) == Math.signum(tgx101SwipeDx);
          final boolean far = flung || Math.abs(tgx101SwipeDx) > width * .35f;
          if (e.getActionMasked() == MotionEvent.ACTION_UP && far && tgx101IsMusic()) {
            if (tgx101CanSwipeTo(tgx101SwipeDx)) {
              tgx101SwipeSkipNext = tgx101SwipeDx < 0;
              tgx101AnimateSwipeTo(Math.signum(tgx101SwipeDx) * width * .6f, false, velocity);
              tgx101SwipeSkips = true;
            } else {
              tgx101AnimateSwipeTo(0f, false, 0f);
            }
          } else if (e.getActionMasked() == MotionEvent.ACTION_UP && far) {
            tgx101AnimateSwipeTo(Math.signum(tgx101SwipeDx) * width, true, velocity);
          } else {
            tgx101AnimateSwipeTo(0f, false, 0f);
          }
          return true;
        }
        if (mode == TGX101_SWIPE_OPENED) {
          return true;
        }
        break;
      }
    }
    return helper.onTouchEvent(headerView, e);
  }

  @Override
  public boolean needClickAt (View view, float x, float y) {
    touchDownX = x;
    touchDownY = y;
    return (navigationController == null || !navigationController.isAnimating()) && (showOngoingBar || showFactor != 0f) && dropShadowAlpha != 0f && hideFactor != 1f && !(y < playerTop) && !(y > playerBottom) && !(y <= fillingBottom) && tgx101BarCollapse < .5f; // the line lets the feed's scroll through
  }

  @Override
  public boolean needLongPress (float x, float y) {
    if (BitwiseUtils.hasFlag(ongoingSections, SECTION_CALL)) {
      return false;
    }
    if (BitwiseUtils.hasFlag(ongoingSections, SECTION_AUDIO)) {
      return tgx101AudioButtonIndex(x) == 1;
    }
    return false;
  }

  @Override
  public boolean onLongPressRequestedAt (View view, float x, float y) {
    if (needLongPress(x, y) && playbackSpeedLayout == null) {
      showPlaybackSpeedPicker(x, y);
      return true;
    }
    return false;
  }

  @Override
  public void onLongPressMove (View view, MotionEvent e, float x, float y, float startX, float startY) {
    if (playbackSpeedLayout != null) {
      playbackSpeedLayout.processTouchEvent(MotionEvent.ACTION_MOVE, x, y, playbackOffsetY, true);
    }
  }

  @Override
  public void onLongPressFinish (View view, float x, float y) {
    if (playbackSpeedLayout != null) {
      playbackSpeedLayout.processTouchEvent(MotionEvent.ACTION_UP, x, y, playbackOffsetY, true);
    }
  }

  @Override
  public void onLongPressCancelled (View view, float x, float y) {
    if (playbackSpeedLayout != null) {
      playbackSpeedLayout.processTouchEvent(MotionEvent.ACTION_CANCEL, x, y, playbackOffsetY, true);
    }
  }

  @Override
  public void onClickAt (View view, float x, float y) {
    final boolean isAudio = BitwiseUtils.hasFlag(ongoingSections, SECTION_AUDIO);
    int rIndex = tgx101AudioButtonIndex(x);

    int buttonSize = Screen.dp(52f);
    if (isAudio && x <= buttonSize) {
      onRightClick(0); // ▶ on the left
    } else if (isAudio && x <= width && rIndex == 0) {
      onLeftClick(); // ✕ on the right
    } else if (isAudio && x <= width && rIndex == 1) {
      onRightClick(2); // the speed
    } else if (isAudio && x <= width && rIndex == 2 && tgx101ShowsNext()) {
      onRightClick(1); // next
    } else if (!isAudio && x <= width && x >= width - buttonSize) {
      onLeftClick(); // hanging up on the right
    } else if (!isAudio && x >= 0 && x <= buttonSize) {
      onRightClick(0); // the microphone on the left
    } else {
      onBarClick();
    }
  }

  @Override
  public void onClickTouchMove (View view, float x, float y) {
    if (playbackSpeedLayout == null && !helper.inLongPress()){
      final float dx = x - touchDownX;
      final float dy = y - touchDownY;
      if (Math.hypot(dx, dy) > ViewConfiguration.get(view.getContext()).getScaledTouchSlop() * 1.77f && dy > 0 && Math.abs(dy) > Math.abs(dx) && needLongPress(touchDownX, touchDownY)) {
        if (onLongPressRequestedAt(view, touchDownX, touchDownY)) {
          helper.onLongPress(view, x, y);
        }
      }
    }
  }

  private boolean onRightClick (int index) {
    /*if (U.getFlag(ongoingSections, SECTION_LOCATION)) {
      stopAllLiveLocations();
    } else*/
    switch (index) {
      case 0: { // play/pause or mute/unute
        performSoundFeedback();
        if (BitwiseUtils.hasFlag(ongoingSections, SECTION_CALL)) {
          if (isCallActive && !isCallPendingIncoming) {
            toggleCallMute();
          }
        } else if (BitwiseUtils.hasFlag(ongoingSections, SECTION_AUDIO)) {
          if (!playPause()) {
            openPlayer();
          }
        }
        return true;
      }
      case 1: {
        if (BitwiseUtils.hasFlag(ongoingSections, SECTION_CALL)) {
          return false;
        }
        if (BitwiseUtils.hasFlag(ongoingSections, SECTION_AUDIO)) {
          TdlibManager.instance().player().skip(true); // as ⏭ in the player and in the notification: past what is hidden
          return true;
        }
        break;
      }
      case 2: {
        if (BitwiseUtils.hasFlag(ongoingSections, SECTION_CALL)) {
          return false;
        }
        if (BitwiseUtils.hasFlag(ongoingSections, SECTION_AUDIO)) {
          onPlaybackSpeedClick();
          return true;
        }
        break;
      }
    }
    return false;
  }

  private void onLeftClick () {
   /* if (U.getFlag(ongoingSections, SECTION_LOCATION)) {
      // Do nothing
    } else*/
   performSoundFeedback();
   if (BitwiseUtils.hasFlag(ongoingSections, SECTION_CALL) && showsGroupCall()) {
      org.thunderdog.challegram.Tgx101Diag.mark("voice chat bar: leave");
      groupCall.leave();
    } else if (BitwiseUtils.hasFlag(ongoingSections, SECTION_CALL)) {
      if (isCallActive) {
        if (call != null && headerView != null) {
          if (isCallPendingIncoming) {
            TdlibManager.instance().calls().acceptCall(headerView.getContext(), callTdlib, call.id);
          } else {
            TdlibManager.instance().calls().hangUp(callTdlib, call.id);
          }
        }
      }
    } else if (BitwiseUtils.hasFlag(ongoingSections, SECTION_AUDIO)) {
      TdlibManager.instance().player().stopPlayback(true);
    }
  }

  private void onBarClick () {
    /*if (U.getFlag(ongoingSections, SECTION_LOCATION)) {
      openLiveLocationList();
    } else*/
    performSoundFeedback();
    if (BitwiseUtils.hasFlag(ongoingSections, SECTION_CALL)) {
      openCall();
    } else if (BitwiseUtils.hasFlag(ongoingSections, SECTION_AUDIO)) {
      openPlayer();
    }
  }

  // Drawable utils

  @Override
  public void setAlpha (int alpha) { }

  @Override
  public void setColorFilter (ColorFilter colorFilter) { }

  @Override
  @SuppressWarnings("deprecation")
  public int getOpacity () {
    return PixelFormat.UNKNOWN;
  }



  private static final int SIZE = 24;
  private static final int OFFSET = 12;
  private static final int GAP = 8;

  private static int getRightButtonIndex (int width, float x) {
    return Math.max(0, ((int) (width - x - Screen.dp(OFFSET - GAP / 2f))) / Screen.dp(SIZE + GAP));
  }

  private static int getRightButtonLeft (int width, int index) {
    return width - Screen.dp(OFFSET + SIZE * (index + 1) + GAP * index);
  }

  private static int getRightButtonRight (int width, int index) {
    return getRightButtonLeft(width, index) + Screen.dp(SIZE);
  }

  private static int getRightButtonCenter (int width, int index) {
    return getRightButtonLeft(width, index) + Screen.dp(SIZE / 2f);
  }


  // Playback Speed

  private void onPlaybackSpeedClick () {
    final int speed = TdlibManager.instance().player().getSpeed();
    final boolean isVideo = TdlibManager.instance().player().isPlayingRoundVideo();

    if (speed < 100) {
      TdlibManager.instance().player().setPlaybackSpeed(100);
      showPlaybackTooltip(isVideo ? R.string.PlaybackSpeedHintVideo100 : R.string.PlaybackSpeedHintAudio100);
    } else if (speed < 150) {
      TdlibManager.instance().player().setPlaybackSpeed(150);
      showPlaybackTooltip(isVideo ? R.string.PlaybackSpeedHintVideo150 : R.string.PlaybackSpeedHintAudio150);
    } else if (speed < 200) {
      TdlibManager.instance().player().setPlaybackSpeed(200);
      showPlaybackTooltip(isVideo ? R.string.PlaybackSpeedHintVideo200 : R.string.PlaybackSpeedHintAudio200);
    } else {
      TdlibManager.instance().player().setPlaybackSpeed(100);
      showPlaybackTooltip(isVideo ? R.string.PlaybackSpeedHintVideo100 : R.string.PlaybackSpeedHintAudio100);
    }
    UI.hapticVibrate(headerView, false);
  }

  private void showPlaybackTooltip (int res) {
    // tgx101: the speed hint is shown twice in all, then never again (user 2026-12-10 20:13 «показать человеку 2 раза и всё»)
    int shown = Settings.instance().pmc().getInt("tgx101_speed_hint_shown", 0);
    if (shown >= 2) return;
    Settings.instance().pmc().putInt("tgx101_speed_hint_shown", shown + 1);
    String text = Lang.getString(res);
    if (Settings.instance().needTutorial(Settings.TUTORIAL_PLAYBACK_SPEED_HOLD)) {
      showPlaybackTooltip(Lang.getString(R.string.PlaybackSpeedHintTemplate, text, Lang.getString(R.string.PlaybackSpeedHintHold)));
    } else if (Settings.instance().needTutorial(Settings.TUTORIAL_PLAYBACK_SPEED_SWIPE)) {
      showPlaybackTooltip(Lang.getString(R.string.PlaybackSpeedHintTemplate, text, Lang.getString(R.string.PlaybackSpeedHintSwipe)));
    } else {
      showPlaybackTooltip(text);
    }
  }

  private void showPlaybackTooltip (CharSequence text) {
    ((BaseActivity) headerView.getContext()).tooltipManager()
      .builder(headerView)
      .locate((targetView, outRect) -> {
        final int width = targetView.getMeasuredWidth();
        outRect.set(getRightButtonLeft(width - Screen.dp(TGX101_SPEED_GAP), 1), 0, getRightButtonRight(width - Screen.dp(TGX101_SPEED_GAP), 1), playerBottom);
      })
      .maxWidth(300)
      .show(null, text).hideDelayed(3000, TimeUnit.MILLISECONDS);
  }

  private PlaybackSpeedLayout playbackSpeedLayout;
  private PopupLayout playbackSpeedPopup;

  private void showPlaybackSpeedPicker (float touchX, float touchY) {
    playbackOffsetY = Screen.dp(24) - (playerTop + playerBottom) / 2f + touchY;

    Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_PLAYBACK_SPEED_HOLD);

    playbackSpeedPopup = new PopupLayout(headerView.getContext());
    playbackSpeedLayout = new PlaybackSpeedLayout(headerView.getContext());
    playbackSpeedLayout.init(navigationController != null ? navigationController.getThemeListeners() : null, (speed, needClose) -> {
      TdlibManager.instance().player().setPlaybackSpeed(speed);
      if (needClose) {
        playbackSpeedPopup.hideWindow(true);
      }
    }, TdlibManager.instance().player().getSpeed());
    playbackSpeedLayout.setTranslationY((playerTop + playerBottom) / 2f - Screen.dp(24 + 8));
    playbackSpeedLayout.setTranslationX(getRightButtonCenter(-Screen.dp(TGX101_SPEED_GAP), 1) + Screen.dp( 24 + 8));
    playbackSpeedLayout.processTouchEvent(MotionEvent.ACTION_DOWN, touchX, touchY, playbackOffsetY, true);

    playbackSpeedPopup.init(true);
    playbackSpeedPopup.setNeedRootInsets();
    playbackSpeedPopup.setOverlayStatusBar(true);
    playbackSpeedPopup.setDismissListener(new PopupLayout.DismissListener() {
      @Override
      public void onPopupDismissPrepare (PopupLayout popup) {
        if (playbackSpeedLayout == popup.getContentChild()) {
          playbackSpeedLayout = null;
          if (navigationController != null) {
            navigationController.unlockSwipeNavigation();
          }
        }
      }

      @Override
      public void onPopupDismiss (PopupLayout popup) {

      }
    });

    playbackSpeedPopup.showMoreView(playbackSpeedLayout);
    if (navigationController != null) {
      navigationController.lockSwipeNavigation();
    }
  }
}
