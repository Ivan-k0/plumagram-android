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
 * File created on 09/05/2015 at 13:01
 */
package org.thunderdog.challegram.navigation;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.util.EmojiStatusHelper;
import org.thunderdog.challegram.util.text.Counter;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSet;
import org.thunderdog.challegram.util.text.TextColorSetOverride;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.widget.AttachDelegate;
import org.thunderdog.challegram.widget.BaseView;
import org.thunderdog.challegram.widget.SimplestCheckBox;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;

public class DrawerItemView extends BaseView implements FactorAnimator.Target, AttachDelegate, Destroyable, TGLegacyManager.EmojiLoadListener {
  private int iconLeft, iconTop;
  private @Nullable Drawable icon;

  private String text;
  private Text trimmedText;
  private int textLeft;

  private float checkFactor;
  private BoolAnimator checkAnimator;
  private AvatarReceiver receiver;
  private final EmojiStatusHelper emojiStatusHelper;
  private Counter counter;

  public DrawerItemView (Context context, Tdlib tdlib) {
    super(context, tdlib);
    emojiStatusHelper = new EmojiStatusHelper(tdlib, this, null);
    TGLegacyManager.instance().addEmojiListener(this);
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    invalidate();
  }

  private boolean isChecked () {
    return (checkAnimator != null && checkAnimator.getValue());
  }

  public boolean hasAvatar () {
    return receiver != null;
  }

  public void setChecked (boolean isChecked, boolean animated) {
    if (isChecked != isChecked()) {
      if (checkAnimator == null) {
        checkAnimator = new BoolAnimator(ANIMATOR_CHECK, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
      }
      checkAnimator.setValue(isChecked, animated);
    }
  }

  private static final int ANIMATOR_CHECK = 0;

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_CHECK: {
        if (checkFactor != factor) {
          this.checkFactor = factor;
          invalidate();
        }
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) { }

  // (user 2026-12-19 «размер шрифтов не влияет на боковом меню»): the side menu follows «Large interface (menus, lists)»
  private float tgx101Scale = 1f;

  public void setTgx101Scale (float scale) {
    if (this.tgx101Scale != scale) {
      this.tgx101Scale = scale;
      if (text != null) {
        this.textLeft = Screen.dp(72f + 24f * (scale - 1f));
        trimText(true);
      }
      invalidate();
    }
  }

  /** Rows with an icon (the side menu and the like) grow with the setting; rows of accounts with avatars stay */
  public void tgx101ApplyUiScale () {
    if (receiver != null) return;
    final float scale = Math.max(1f, org.thunderdog.challegram.unsorted.Settings.tgx101UiScale());
    final int rowHeight = Math.round(Screen.dp(52f) * Math.max(1f, scale * .85f));
    ViewGroup.LayoutParams params = getLayoutParams();
    if (params != null && params.height != rowHeight) {
      params.height = rowHeight;
      if (getParent() instanceof me.vkryl.android.widget.FrameLayoutFix && ((android.view.View) getParent()).getLayoutParams() != null) {
        ((android.view.View) getParent()).getLayoutParams().height = rowHeight;
        ((android.view.View) getParent()).requestLayout();
      }
      requestLayout();
    }
    setTgx101Scale(scale);
  }

  private float tgx101TextTop () {
    return tgx101Scale == 1f ? Screen.dp(17f) : getMeasuredHeight() / 2f - Screen.dp(9f) * tgx101Scale;
  }

  public void setItemHeight (int height) {
    setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
  }

  public void setIcon (int left, int top, @DrawableRes int rawResource) {
    iconLeft = left;
    iconTop = top;
    icon = rawResource == 0 ? null : Drawables.get(getResources(), rawResource);
  }

  /*public void setIcon (int left, @DrawableRes int rawResource) {
    iconLeft = left;
    icon = rawResource == 0 ? null : BitmapFactory.decodeResource(getResources(), rawResource);
    iconTop = icon == null ? (int) ((float) getLayoutParams().height * .5f) : (int) ((float) getLayoutParams().height * .5f - (float) icon.getHeight() * .5f);
  }*/

  public void setText (String text) {
    if (this.text == null || !StringUtils.equalsOrBothEmpty(this.text, text)) {
      this.textLeft = Screen.dp(72f + 24f * (tgx101Scale - 1f));
      this.text = text;
      trimText(true);
      invalidate();
    }
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    trimText(false);
    layoutReceiver();
  }

  private float lastAvailTextWidth;

  private void trimText (boolean force) {
    if (text == null || StringUtils.isEmpty(text)) {
      trimmedText = null;
      return;
    }
    int availWidth = getMeasuredWidth() - textLeft;
    if (counter != null) {
      availWidth -= counter.getScaledWidth(Screen.dp(24f) + Screen.dp(8f));
    }
    if (emojiStatusHelper.needDrawEmojiStatus()) {
      availWidth -= emojiStatusHelper.getWidth() + Screen.dp(12);
    }
    if (tgx101Scale != 1f && getParent() instanceof me.vkryl.android.widget.FrameLayoutFix) {
      availWidth -= Screen.dp(68f); // the switch at the right end: larger text ends with «…» before it
    }
    if (availWidth <= 0) {
      trimmedText = null;
      return;
    }
    if (force || lastAvailTextWidth != availWidth) {
      lastAvailTextWidth = availWidth;
      trimmedText = new Text.Builder(text, availWidth, Paints.robotoStyleProvider(tgx101Scale == 1f ? 15f : Math.round(15f * tgx101Scale * 2f) / 2f), TextColorSets.Regular.NORMAL).singleLine().allBold().build();
    }
  }

  private static final float AVATAR_SIZE = 40f;

  public void addAvatar () {
    receiver = new AvatarReceiver(this);
    layoutReceiver();
    counter = new Counter.Builder().callback(this).build();
  }

  private void layoutReceiver () {
    if (receiver == null)
      return;
    int left = Screen.dp(12f);
    int top = Screen.dp(6f);
    int size = Screen.dp(AVATAR_SIZE);
    if (Lang.rtl()) {
      int viewWidth = getMeasuredWidth();
      receiver.setBounds(viewWidth - left - size, top, viewWidth - left, top + size);
    } else {
      receiver.setBounds(left, top, left + size, top + size);
    }
  }

  public void setAvatar (Tdlib tdlib, long chatId) {
    this.receiver.requestChat(tdlib, chatId, AvatarReceiver.Options.NONE);
  }

  public void setEmojiStatus (TdlibAccount account) {
    TextColorSet colorSet = new TextColorSetOverride(TextColorSets.Regular.NORMAL) {
      @Override
      public long mediaTextComplexColor () {
        return Theme.newComplexColor(true, ColorId.iconActive);
      }
    };
    emojiStatusHelper.setSharedUsageId("account_" + account.id);
    emojiStatusHelper.updateEmoji(account, colorSet);
    trimText(true);
  }

  public void setAvatar (TdlibAccount account) {
    receiver.requestAccount(tdlib, account.id, AvatarReceiver.Options.NONE);
  }

  public void setClickBait (boolean isError, @DrawableRes int iconRes, boolean animated) {
    if (iconRes != 0) {
      setClickBaitIcon(iconRes, isError, animated);
    } else if (isError) {
      setUnreadCount(Tdlib.CHAT_FAILED, counter != null && counter.isMuted(), animated);
    } else if (iconDrawableRes != 0) {
      setClickBaitIcon(0, false, animated);
    } else {
      setUnreadCount(0, false, animated);
    }
  }

  private @DrawableRes int iconDrawableRes;

  public void setClickBaitIcon (@DrawableRes int drawableRes, boolean isError, boolean animated) {
    if (this.iconDrawableRes != drawableRes) {
      this.iconDrawableRes = drawableRes;
      if (drawableRes != 0) {
        // TODO support icon replacement inside Counter without need in re-creating it
        this.counter = new Counter.Builder()
          .drawable(drawableRes, 14f, 0, Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT)
          .callback((counter, sizeChanged) -> {
          if (sizeChanged) {
            trimText(false);
          }
          invalidate();
        }).build();
        this.counter.setCount(isError ? Tdlib.CHAT_FAILED : Tdlib.CHAT_MARKED_AS_UNREAD, animated);
      } else if (animated && counter != null) {
        this.counter.hide(true);
      } else {
        this.counter = null;
      }
    }
  }

  // TGx101 (user 2026-10-27): «Газета» counts its unread posts in a yellowish badge, like newsprint
  private static final org.thunderdog.challegram.util.text.TextColorSet TGX101_GAZETA_COLORS = new org.thunderdog.challegram.util.text.TextColorSet() {
    @Override
    public int defaultTextColor () {
      return 0xff2a2210;
    }

    @Override
    public int backgroundColor (boolean isPressed) {
      return 0xffd9b46a;
    }
  };

  private boolean tgx101GazetaCounter;

  /** a recycled row that showed «Газета» drops its badge */
  public void tgx101ClearGazetaCount () {
    if (tgx101GazetaCounter) {
      tgx101GazetaCounter = false;
      this.counter = null;
      trimText(false);
      invalidate();
    }
  }

  public void tgx101SetGazetaCount (int count, boolean animated) {
    if (count == 0 && this.counter == null)
      return;
    if (this.counter == null || !tgx101GazetaCounter) {
      tgx101GazetaCounter = true;
      this.counter = new Counter.Builder()
        .colorSet(TGX101_GAZETA_COLORS)
        .callback((counter, sizeChanged) -> {
          if (sizeChanged) {
            trimText(false);
          }
          invalidate();
        }).build();
    }
    this.counter.setCount(count, false, animated);
  }

  public void setUnreadCount (int unreadCount, boolean muted, boolean animated) {
    if (unreadCount == 0 && this.counter == null && iconDrawableRes == 0)
      return;
    if (this.counter == null || iconDrawableRes != 0) {
      this.counter = new Counter.Builder()
        .callback((counter, sizeChanged) -> {
        if (sizeChanged) {
          trimText(false);
        }
        invalidate();
      }).build();
    }
    this.counter.setCount(unreadCount, muted, animated);
  }

  @Override
  public void attach () {
    if (receiver != null) {
      receiver.attach();
    }
    emojiStatusHelper.attach();
  }

  @Override
  public void detach () {
    if (receiver != null) {
      receiver.detach();
    }
    emojiStatusHelper.detach();
  }

  @Override
  public void performDestroy () {
    if (receiver != null) {
      receiver.destroy();
    }
    emojiStatusHelper.performDestroy();
    TGLegacyManager.instance().removeEmojiListener(this);
  }

  public boolean toggle (boolean animated) {
    boolean isChecked = !isChecked();
    setChecked(isChecked, animated);
    return isChecked;
  }

  private boolean isDragging;

  public void setIsDragging (boolean isDragging) {
    if (this.isDragging != isDragging) {
      this.isDragging = isDragging;
      invalidate();
    }
  }

  @Override
  public void onDraw (Canvas c) {
    boolean rtl = Lang.rtl();
    int viewWidth = getMeasuredWidth();
    layoutReceiver();

    if (isDragging) {
      c.drawColor(ColorUtils.alphaColor(.85f, Theme.fillingColor()));
    }
    if (icon != null) {
      int iconX = rtl ? viewWidth - iconLeft - icon.getMinimumWidth() : iconLeft;
      if (tgx101Scale != 1f) {
        // the icon grows with the text, centered in the taller row
        float cx = iconX + icon.getMinimumWidth() / 2f, cy = getMeasuredHeight() / 2f;
        c.save();
        c.scale(tgx101Scale, tgx101Scale, cx, cy);
        Drawables.draw(c, icon, iconX, cy - icon.getMinimumHeight() / 2f, Paints.getIconGrayPorterDuffPaint());
        c.restore();
      } else {
        Drawables.draw(c, icon, iconX, iconTop, Paints.getIconGrayPorterDuffPaint());
      }
    }
    final int textTop = Math.round(tgx101TextTop());
    if (trimmedText != null) {
      trimmedText.draw(c, textLeft, textLeft + trimmedText.getWidth(), 0, textTop);
    }
    emojiStatusHelper.draw(c, textLeft + (trimmedText != null ? trimmedText.getWidth() + Screen.dp(6) : 0), textTop);
    if (receiver != null) {
      layoutReceiver();
      if (receiver.needPlaceholder()) {
        receiver.drawPlaceholder(c);
      }
      receiver.draw(c);
      if (checkFactor > 0f) {
        final double radians = Math.toRadians(rtl ? 315f : 45f);

        final int x = receiver.centerX() + (int) ((float) receiver.getWidth() / 2 * Math.sin(radians));
        final int y = receiver.centerY() + (int) ((float) receiver.getHeight() / 2 * Math.cos(radians));

        SimplestCheckBox.draw(c, x, y, checkFactor, null);

        RectF rectF = Paints.getRectF();
        int r = Screen.dp(11f);
        rectF.set(x - r, y - r, x + r, y + r);

        c.drawArc(rectF, rtl ? 225f + 170f * (1f - checkFactor) : 135f, 170f * checkFactor, false, Paints.getOuterCheckPaint(Theme.fillingColor()));
      }

    }
    if (counter != null) {
      counter.draw(c, rtl ? Screen.dp(24f) : viewWidth - Screen.dp(24f), getMeasuredHeight() / 2f, Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT, 1f, this, ColorId.badgeFailedText);
    }
  }
}
