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
 * File created on 16/05/2015 at 16:02
 */
package org.thunderdog.challegram.navigation;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.theme.ThemeListenerList;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.PorterDuffPaint;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.HapticMenuHelper;
import org.thunderdog.challegram.widget.NoScrollTextView;
import org.thunderdog.challegram.widget.SimplestCheckBox;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.Animated;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import tgx.td.Td;

public class MenuMoreWrap extends MenuMoreWrapAbstract implements Animated {
  public static final int ITEM_HEIGHT = 44; // TGx101 (user 2026-11-26 «простыня»): 48 → 44, the text 16 → 15
  public static final int PADDING = 8;

  public static final float START_SCALE = .56f;

  public static final long REVEAL_DURATION = 258l;
  public static final Interpolator REVEAL_INTERPOLATOR = AnimatorUtils.DECELERATE_INTERPOLATOR;

  public static final int ANCHOR_MODE_RIGHT = 0;
  public static final int ANCHOR_MODE_HEADER = 1;
  public static final int ANCHOR_MODE_CENTER = 2;

  // private int currentWidth;
  private int anchorMode;

  private @Nullable ThemeListenerList themeListeners;
  private @Nullable ThemeDelegate forcedTheme;
  private final ComplexReceiver complexAvatarReceiver;

  private final LinearLayout itemsLayout;

  public MenuMoreWrap (Context context) {
    this(context, false);
  }

  public MenuMoreWrap (Context context, boolean scrollable) {
    super(context);
    setWillNotDraw(false);
    complexAvatarReceiver = new ComplexReceiver(this);
    factorAnimator.forceFactor(-1);
    if (scrollable) {
      itemsLayout = new LinearLayout(context);
      itemsLayout.setOrientation(LinearLayout.VERTICAL);
      ScrollView scrollView = new ScrollView(context);
      scrollView.addView(itemsLayout, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      scrollView.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      addView(scrollView);
    } else {
      itemsLayout = this;
    }
  }

  public void updateDirection () {
    if (Views.setGravity(this, Gravity.TOP | (Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT)))
      Views.updateLayoutParams(this);
  }

  public void init (@Nullable ThemeListenerList themeProvider) {
    init(themeProvider, /* forceTheme */ null);
  }

  public void init (@Nullable ThemeListenerList themeProvider, @Nullable ThemeDelegate forcedTheme) {
    this.themeListeners = themeProvider;
    this.forcedTheme = forcedTheme;

    setMinimumWidth(Screen.dp(196f));
    Drawable drawable;
    if (forcedTheme != null) {
      drawable = ViewSupport.getDrawableFilter(getContext(), R.drawable.bg_popup_fixed, new PorterDuffColorFilter(forcedTheme.getColor(ColorId.overlayFilling), PorterDuff.Mode.MULTIPLY));
    } else {
      drawable = ViewSupport.getDrawableFilter(getContext(), R.drawable.bg_popup_fixed, new PorterDuffColorFilter(Theme.headerFloatBackgroundColor(), PorterDuff.Mode.MULTIPLY));
    }
    ViewUtils.setBackground(this, OptionsLayout.TGX101_CARD ? tgx101RoundBackground(drawable) : drawable);

    if (themeProvider != null && forcedTheme == null) {
      themeProvider.addThemeSpecialFilterListener(drawable, ColorId.overlayFilling);
      themeProvider.addThemeInvalidateListener(this);
    }

    setOrientation(VERTICAL);
    setLayerType(LAYER_TYPE_HARDWARE, Views.getLayerPaint());
    setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | (Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT)));
  }

  /** TGx101 (mockup «Окна», variant А): the dropdown is a rounded card like the message field; the old 9-patch only gives
   *  the shadow room (its padding) */
  private Drawable tgx101RoundBackground (Drawable ninePatch) {
    final android.graphics.Rect pad = new android.graphics.Rect();
    ninePatch.getPadding(pad);
    return new Drawable() {
      private final android.graphics.RectF rect = new android.graphics.RectF();

      @Override
      public boolean getPadding (@androidx.annotation.NonNull android.graphics.Rect padding) {
        padding.set(pad);
        return true;
      }

      @Override
      public void draw (@androidx.annotation.NonNull android.graphics.Canvas c) {
        android.graphics.Rect b = getBounds();
        float r = Screen.dp(TGX101_RADIUS);
        // a soft shadow in the 9-patch's room: a few faint, growing outlines
        for (int i = 3; i >= 1; i--) {
          float g = Screen.dp(i * 1.5f);
          rect.set(b.left + pad.left - g, b.top + pad.top - g * .5f, b.right - pad.right + g, b.bottom - pad.bottom + g * 1.5f);
          c.drawRoundRect(rect, r + g, r + g, Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(.035f, 0xff000000)));
        }
        rect.set(b.left + pad.left, b.top + pad.top, b.right - pad.right, b.bottom - pad.bottom);
        int color = forcedTheme != null ? forcedTheme.getColor(ColorId.overlayFilling) : Theme.headerFloatBackgroundColor();
        boolean dark = forcedTheme != null ? forcedTheme.isDark() : Theme.isDark();
        color = Theme.tgx101WindowColor(color, dark); // (user 2026-11-29, variant В): never the screen's own colour
        c.drawRoundRect(rect, r, r, Paints.fillingPaint(color));
        float half = Theme.tgx101WindowEdgeWidth() / 2f;
        rect.inset(half, half);
        c.drawRoundRect(rect, r - half, r - half, Paints.strokeSmallPaint(Theme.tgx101WindowEdge(dark)));
      }

      @Override public void setAlpha (int alpha) { }
      @Override public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }
      @Override @SuppressWarnings("deprecation") public int getOpacity () { return android.graphics.PixelFormat.TRANSLUCENT; }
    };
  }

  public static final float TGX101_RADIUS = 18f;

  public void setRightNumber (int number) {
    setTranslationX(-Screen.dp(49f) * number);
  }

  public void setAnchorMode (int anchorMode) {
    if (this.anchorMode != anchorMode) {
      this.anchorMode = anchorMode;
      FrameLayoutFix.LayoutParams params = (FrameLayoutFix.LayoutParams) getLayoutParams();
      switch (anchorMode) {
        case ANCHOR_MODE_RIGHT: {
          params.gravity = Gravity.TOP | (Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT);
          break;
        }
        case ANCHOR_MODE_CENTER: {
          params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
          break;
        }
        case ANCHOR_MODE_HEADER: {
          params.gravity = Gravity.TOP | (Lang.rtl() ? Gravity.RIGHT : Gravity.LEFT);
          setTranslationX(Lang.rtl() ? -Screen.dp(46f) : Screen.dp(46f));
          break;
        }
      }
    }
  }

  @Override
  public int getAnchorMode () {
    return anchorMode;
  }

  public void updateItem (int index, int id, CharSequence title, int icon, OnClickListener listener, @Nullable ThemeListenerList themeProvider) {
    TextView menuItem = (TextView) getChildAt(index);
    menuItem.setId(id);
    menuItem.setOnClickListener(listener);
    menuItem.setText(title);
    org.thunderdog.challegram.unsorted.Settings.tgx101StyleRow(menuItem, 15f);
    Drawable drawable = icon != 0 ? Drawables.get(getResources(), org.thunderdog.challegram.ui.Tgx101MessageMenu.outlined(icon)) : null;
    menuItem.setGravity(Gravity.CENTER_VERTICAL | Lang.gravity());
    menuItem.setVisibility(View.VISIBLE);
    if (drawable != null) {
      drawable = drawable.mutate();
      drawable.setColorFilter(Paints.getColorFilter(tgx101IconColor(null)));
      tgx101SetIcon(menuItem, drawable);
    } else {
      menuItem.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null);
    }

    menuItem.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    menuItem.setTag(menuItem.getMeasuredWidth());
    menuItem.setTag(R.id.btn_tgx101NotifMenu, null); // the «›» room is added again if this row is «Notifications»
  }

  public View addItem (@Nullable Tdlib tdlib, HapticMenuHelper.MenuItem menuItem, OnClickListener listener) {
    if (!menuItem.isCheckbox && ((StringUtils.isEmpty(menuItem.subtitle) && menuItem.messageSenderId == null) || tdlib == null)) {
      return addItem(menuItem.id, menuItem.title, menuItem.iconResId, menuItem.icon, listener);
    }

    final int maxWidth = Screen.dp(250);
    final int textRightOffset = Screen.dp(menuItem.isLocked ? 41 : 17);
    final Drawable finalIcon = menuItem.iconResId != 0 ? Drawables.get(getResources(), org.thunderdog.challegram.ui.Tgx101MessageMenu.outlined(menuItem.iconResId)) : menuItem.icon;
    final AvatarReceiver receiver = (menuItem.messageSenderId != null && menuItem.iconResId == 0) ?
      complexAvatarReceiver.getAvatarReceiver(Td.getSenderId(menuItem.messageSenderId)) : null;
    if (receiver != null) {
      receiver.requestMessageSender(tdlib, menuItem.messageSenderId, AvatarReceiver.Options.NONE);
    }

    FrameLayout.LayoutParams lp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, StringUtils.isEmpty(menuItem.subtitle) ? tgx101RowHeight() : Screen.dp(ITEM_HEIGHT), Gravity.LEFT);
    FrameLayout frameLayout = new FrameLayoutFix(getContext()) {
      @Override
      protected void onDraw (Canvas canvas) {
        super.onDraw(canvas);
        if (receiver != null) {
          receiver.draw(canvas);
        }

        if (menuItem.isLocked) {
          Drawable icon = Drawables.get(getResources(), R.drawable.baseline_lock_16);
          if (icon != null) {
            float x = getMeasuredWidth() - Screen.dp(17 + 16);
            float y = (getMeasuredHeight() - icon.getMinimumHeight()) / 2f;
            Drawables.draw(canvas, icon, x, y, PorterDuffPaint.get(ColorId.text));
          }
        }

        if (menuItem.isCheckbox && menuItem.tgx101CrossOut && finalIcon != null) {
          float f = menuItem.isCheckboxSelectedAnimated != null ? menuItem.isCheckboxSelectedAnimated.getFloatValue() : menuItem.isCheckboxSelected ? 1f : 0f;
          int iconColor = forcedTheme != null ? forcedTheme.getColor(ColorId.icon) : Theme.getColor(ColorId.icon);
          int onColor = forcedTheme != null ? forcedTheme.getColor(ColorId.textLink) : Theme.getColor(ColorId.textLink);
          int color = me.vkryl.core.ColorUtils.fromToArgb(iconColor, onColor, f);
          float cx = tgx101IconCenterX(), cy = getMeasuredHeight() / 2f;
          canvas.save();
          canvas.translate(cx - finalIcon.getMinimumWidth() / 2f, cy - finalIcon.getMinimumHeight() / 2f);
          Drawables.draw(canvas, finalIcon, 0, 0, Paints.getPorterDuffPaint(color));
          canvas.restore();
          if (f > 0f) { // the stroke grows from the top left, a gap of the menu's colour along it
            float d = Screen.dp(9f);
            float ex = cx - d + 2f * d * f, ey = cy - d + 2f * d * f;
            int gap = forcedTheme != null ? forcedTheme.getColor(ColorId.filling) : Theme.fillingColor();
            android.graphics.Paint p = Paints.getProgressPaint(gap, Screen.dp(4.6f));
            canvas.drawLine(cx - d, cy - d, ex, ey, p);
            canvas.drawLine(cx - d, cy - d, ex, ey, Paints.getProgressPaint(color, Screen.dp(2f)));
          }
        } else if (menuItem.isCheckbox) {
          int fillingColor, checkColor, outlineColor;
          if (forcedTheme != null) {
            fillingColor = forcedTheme.getColor(ColorId.checkActive);
            checkColor = forcedTheme.getColor(ColorId.checkContent);
            outlineColor = forcedTheme.getColor(ColorId.icon);
          } else {
            fillingColor = Theme.checkFillingColor();
            checkColor = Theme.checkCheckColor();
            outlineColor = Theme.getColor(ColorId.icon);
          }

          // TODO move into SimplestCheckbox
          int checkBoxCenterX = tgx101IconCenterX();
          int progressCy = getMeasuredHeight() / 2;
          int progressRadius = Screen.dp(9f);
          RectF rectF = Paints.getRectF();
          progressRadius -= Screen.dp(1f);
          rectF.set(checkBoxCenterX - progressRadius, progressCy - progressRadius, checkBoxCenterX + progressRadius, progressCy + progressRadius);
          int outlineRadius = Screen.dp(3f);
          canvas.drawRoundRect(rectF, outlineRadius, outlineRadius, Paints.getProgressPaint(outlineColor, Screen.dp(1f)));

          float selectionFactor = menuItem.isCheckboxSelectedAnimated != null ?
            menuItem.isCheckboxSelectedAnimated.getFloatValue() :
            menuItem.isCheckboxSelected ? 1f :
            0f;

          SimplestCheckBox.draw(
            canvas,
            tgx101IconCenterX(), getMeasuredHeight() / 2,
            selectionFactor, null, null,
            fillingColor, checkColor,
            SimplestCheckBox.MODE_NORMAL, 1f
          );
        } else if (finalIcon != null) {
          canvas.save();
          canvas.translate(tgx101IconCenterX() - finalIcon.getMinimumWidth() / 2f, (getMeasuredHeight() - finalIcon.getMinimumHeight()) / 2f);
          if (menuItem.iconResId == 0) {
            finalIcon.draw(canvas);
          } else {
            Drawables.draw(canvas, finalIcon, 0, 0, PorterDuffPaint.get(ColorId.icon));
          }
          canvas.restore();
        }
      }
    };

    frameLayout.setLayoutParams(lp);
    frameLayout.setId(menuItem.id);
    if (menuItem.isCheckbox) {
      menuItem.isCheckboxSelectedAnimated = new BoolAnimator(frameLayout, AnimatorUtils.DECELERATE_INTERPOLATOR, 165l, menuItem.isCheckboxSelected);
      frameLayout.setOnClickListener(v -> {
        menuItem.isCheckboxSelected = menuItem.isCheckboxSelectedAnimated.toggleValue(true);
        listener.onClick(v);
      });
    } else {
      frameLayout.setOnClickListener(listener);
    }
    frameLayout.setWillNotDraw(false);
    if (receiver != null) {
      receiver.setBounds(tgx101IconCenterX() - Screen.dp(10), Screen.dp(ITEM_HEIGHT / 2f - 10), tgx101IconCenterX() + Screen.dp(10), Screen.dp(ITEM_HEIGHT / 2f + 10));
      receiver.setUpdateListener(r -> frameLayout.invalidate());
    }

    TextView titleTextItem = new NoScrollTextView(getContext());
    titleTextItem.setTypeface(Fonts.getRobotoRegular());
    titleTextItem.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f * (StringUtils.isEmpty(menuItem.subtitle) ? org.thunderdog.challegram.unsorted.Settings.tgx101UiScale() : 1f));
    titleTextItem.setText(menuItem.title);
    titleTextItem.setSingleLine(true);
    titleTextItem.setEllipsize(TextUtils.TruncateAt.END);
    titleTextItem.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(ITEM_HEIGHT)));
    if (!StringUtils.isEmpty(menuItem.subtitle)) {
      titleTextItem.setGravity(Gravity.TOP | Lang.gravity());
      titleTextItem.setPadding(tgx101TextLeft(), Screen.dp(5f), textRightOffset, 0);
    } else {
      titleTextItem.setGravity(Gravity.CENTER_HORIZONTAL | Lang.gravity());
      titleTextItem.setPadding(tgx101TextLeft(), 0, textRightOffset, 0);
      titleTextItem.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL | Lang.gravity()));
    }
    titleTextItem.setMaxWidth(Math.max(maxWidth, Screen.currentWidth() - Screen.dp(32f)));

    TextView subtitleTextItem;
    if (!StringUtils.isEmpty(menuItem.subtitle)) {
      subtitleTextItem = new NoScrollTextView(getContext());
      subtitleTextItem.setTypeface(Fonts.getRobotoRegular());
      subtitleTextItem.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
      subtitleTextItem.setText(menuItem.subtitle);
      subtitleTextItem.setGravity(Gravity.BOTTOM | Lang.gravity());
      subtitleTextItem.setSingleLine(true);
      subtitleTextItem.setEllipsize(TextUtils.TruncateAt.END);
      subtitleTextItem.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(ITEM_HEIGHT)));
      subtitleTextItem.setPadding(tgx101TextLeft(), 0, textRightOffset, Screen.dp(8f));
      subtitleTextItem.setMaxWidth(maxWidth);

      if (forcedTheme != null) {
        subtitleTextItem.setTextColor(forcedTheme.getColor(ColorId.textLight));
      } else {
        subtitleTextItem.setTextColor(Theme.getColor(ColorId.textLight));
        if (themeListeners != null) {
          themeListeners.addThemeTextDecentColorListener(subtitleTextItem);
        }
      }
    } else {
      subtitleTextItem = null;
    }

    if (forcedTheme != null) {
      titleTextItem.setTextColor(forcedTheme.getColor(ColorId.text));
    } else {
      titleTextItem.setTextColor(Theme.textAccentColor());
      if (themeListeners != null) {
        themeListeners.addThemeTextAccentColorListener(titleTextItem);
      }
    }

    if (themeListeners != null) {
      themeListeners.addThemeInvalidateListener(frameLayout);
    }

    frameLayout.addView(titleTextItem);
    if (subtitleTextItem != null) {
      frameLayout.addView(subtitleTextItem);
    }

    Views.setClickable(frameLayout);
    RippleSupport.setTransparentSelector(frameLayout);
    itemsLayout.addView(frameLayout);
    frameLayout.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    frameLayout.setTag(frameLayout.getMeasuredWidth());
    return frameLayout;
  }

  public TextView addItem (int id, CharSequence title, int iconRes, Drawable icon, OnClickListener listener) {
    TextView menuItem = id == R.id.btn_tgx101ChatMore ? new Tgx101MoreMorph.Row(getContext()) : new NoScrollTextView(getContext());
    menuItem.setId(id);
    menuItem.setTypeface(Fonts.getRobotoRegular());
    menuItem.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    if (forcedTheme != null) {
      menuItem.setTextColor(forcedTheme.getColor(ColorId.text));
    } else {
      menuItem.setTextColor(Theme.textAccentColor());
      if (themeListeners != null) {
        themeListeners.addThemeTextAccentColorListener(menuItem);
      }
    }
    menuItem.setText(title);
    menuItem.setGravity(Gravity.CENTER_VERTICAL | Lang.gravity());
    menuItem.setSingleLine(true);
    menuItem.setEllipsize(TextUtils.TruncateAt.END);
    menuItem.setOnClickListener(listener);
    menuItem.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(ITEM_HEIGHT)));
    menuItem.setPadding(Screen.dp(17f), 0, Screen.dp(17f), 0);
    menuItem.setCompoundDrawablePadding(Screen.dp(18f));
    icon = iconRes != 0 ? Drawables.get(getResources(), org.thunderdog.challegram.ui.Tgx101MessageMenu.outlined(iconRes)) : icon;
    if (icon != null) {
      icon = icon.mutate();
      icon.setColorFilter(Paints.getColorFilter(tgx101IconColor(forcedTheme)));
      tgx101SetIcon(menuItem, icon);
    }
    // TGx101 (user 2026-11-24 screenshot: «Удалить» stayed small at a big text): rows grow with the text
    org.thunderdog.challegram.unsorted.Settings.tgx101StyleRow(menuItem, 15f);
    menuItem.getLayoutParams().height = tgx101RowHeight();
    Views.setClickable(menuItem);
    org.thunderdog.challegram.support.Tgx101PressBubble.set(menuItem);
    itemsLayout.addView(menuItem);
    menuItem.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    menuItem.setTag(menuItem.getMeasuredWidth());
    return menuItem;
  }

  /** TGx101 (user 2026-12-25, the reference «Перевести на / Английский»): a small grey line under the row's words */
  public void tgx101SetUnder (View row, CharSequence under) {
    if (!(row instanceof TextView)) return;
    final TextView item = (TextView) row;
    android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(item.getText()).append('\n');
    int start = b.length();
    b.append(under);
    b.setSpan(new android.text.style.RelativeSizeSpan(.8f), start, b.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    b.setSpan(new android.text.style.ForegroundColorSpan(forcedTheme != null ? forcedTheme.getColor(ColorId.textLight) : Theme.textDecentColor()), start, b.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    item.setSingleLine(false);
    item.setMaxLines(2);
    item.setEllipsize(TextUtils.TruncateAt.END);
    item.setText(b);
    item.getLayoutParams().height = Math.round(tgx101RowHeight() * 1.2f);
    item.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    item.setTag(item.getMeasuredWidth());
  }

  /** TGx101 (user 2026-12-25 «непонятно, что ее можно удержать»): what a hold on the row does, in sight — an
   *  arrow at its end, tapped by itself; the rest of the row stays the row */
  public void tgx101AddEndButton (View row, Runnable onClick) {
    if (!(row instanceof TextView)) return;
    final TextView item = (TextView) row;
    final int zone = Screen.dp(52f), size = Screen.dp(24f);
    final Drawable arrow = Drawables.get(getResources(), R.drawable.baseline_keyboard_arrow_down_24).mutate();
    arrow.setColorFilter(Paints.getColorFilter(tgx101IconColor(forcedTheme)));
    // (user 2026-12-25 «разделение это не нужно, оно лишнее»): the arrow alone
    final Drawable end = new android.graphics.drawable.InsetDrawable(arrow, (zone - size) / 2, 0, (zone - size) / 2, 0);
    end.setBounds(0, 0, zone, size);
    Drawable[] d = item.getCompoundDrawables();
    if (Lang.rtl()) {
      item.setCompoundDrawables(end, null, d[2], null);
      item.setPadding(0, 0, item.getPaddingRight(), 0);
    } else {
      item.setCompoundDrawables(d[0], null, end, null);
      item.setPadding(item.getPaddingLeft(), 0, 0, 0);
    }
    item.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    item.setTag(item.getMeasuredWidth());
    final boolean[] downOnEnd = {false};
    item.setOnTouchListener((v, e) -> {
      if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
        downOnEnd[0] = Lang.rtl() ? e.getX() < zone : e.getX() >= v.getWidth() - zone;
      } else if (e.getActionMasked() == MotionEvent.ACTION_UP && downOnEnd[0]) {
        downOnEnd[0] = false;
        // still a tap, not a hold (that one has opened the same already)
        if (e.getEventTime() - e.getDownTime() < android.view.ViewConfiguration.getLongPressTimeout() && e.getX() >= 0 && e.getX() < v.getWidth() && e.getY() >= 0 && e.getY() < v.getHeight()) {
          MotionEvent cancel = MotionEvent.obtain(e);
          cancel.setAction(MotionEvent.ACTION_CANCEL);
          v.onTouchEvent(cancel);
          cancel.recycle();
          onClick.run();
          return true;
        }
      }
      return false;
    });
  }

  // TGx101 (user 2026-11-27 «значки мелковаты… вот размер у эталона»): the menu's icons 30 dp (they were the outlined
  // 24 dp, thin and grey) and lighter — between the icon and the text colour
  // (2026-12-20, emulator h64: «No name» with its tick stood ~5 dp left of «Send without sound»): rows with a tick, an
  // avatar or a subtitle put their mark and text where the plain rows do — after the 29 dp icon, not the old 24
  private static int tgx101IconCenterX () {
    return Screen.dp(17f) + tgx101IconSize() / 2;
  }

  private static int tgx101TextLeft () {
    return Screen.dp(17f + 18f) + tgx101IconSize();
  }

  public static int tgx101IconSize () {
    return Screen.dp(29f);
  }

  public static int tgx101IconColor (@Nullable ThemeDelegate theme) {
    int icon = theme != null ? theme.getColor(ColorId.icon) : Theme.getColor(ColorId.icon);
    int text = theme != null ? theme.getColor(ColorId.text) : Theme.getColor(ColorId.text);
    return ColorUtils.fromToArgb(icon, text, .5f);
  }

  /** the icon on the row's start side at the menu's size; keeps a drawable on the end side as it is */
  public static void tgx101SetIcon (TextView row, Drawable icon) {
    int size = tgx101IconSize();
    icon.setBounds(0, 0, size, size);
    Drawable[] d = row.getCompoundDrawables();
    if (Lang.rtl()) row.setCompoundDrawables(d[0] != null && d[0] != icon ? d[0] : null, null, icon, null);
    else row.setCompoundDrawables(icon, null, null, null);
  }

  private static int tgx101RowHeight () {
    return Math.round(Screen.dp(ITEM_HEIGHT) * Math.max(1f, org.thunderdog.challegram.unsorted.Settings.tgx101UiScale() * .85f));
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(MeasureSpec.makeMeasureSpec(getItemsWidth(), MeasureSpec.EXACTLY), heightMeasureSpec);
    if (tgx101ForcedHeight >= 0) setMeasuredDimension(getMeasuredWidth(), tgx101ForcedHeight);
  }

  // TGx101 (user 2026-11-26 video «плавнее переключение и без миганий… уведомления нативно отделить от списка»)
  private int tgx101ForcedHeight = -1;
  private final java.util.Set<Integer> tgx101SepAfter = new java.util.HashSet<>();
  private final android.graphics.Paint tgx101SepPaint = new android.graphics.Paint();

  /** the card's height while it changes page (-1 — its own) */
  public void tgx101SetForcedHeight (int height) {
    if (tgx101ForcedHeight != height) {
      tgx101ForcedHeight = height;
      requestLayout();
    }
  }

  /** a gap with a darker band after these rows — groups of the menu */
  public void tgx101SetSeparators (int... afterRows) {
    tgx101SepAfter.clear();
    if (afterRows != null) for (int i : afterRows) if (i >= 0) tgx101SepAfter.add(i);
    for (int i = 0; i < getChildCount(); i++) {
      View v = getChildAt(i);
      if (v.getLayoutParams() instanceof LinearLayout.LayoutParams) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        int want = tgx101SepAfter.contains(i) && i < getChildCount() - 1 ? Screen.dp(TGX101_SEP) : 0;
        if (lp.bottomMargin != want) {
          lp.bottomMargin = want;
          v.setLayoutParams(lp);
        }
      }
    }
    invalidate();
  }

  private static final int TGX101_SEP = 8;

  @Override
  protected void dispatchDraw (Canvas canvas) {
    super.dispatchDraw(canvas);
    tgx101DrawSeparators(canvas);
  }

  private static int tgx101SepColor () {
    return ColorUtils.alphaColor(Theme.isDark() ? .22f : .06f, 0xff000000);
  }

  private final java.util.Map<View, Tgx101CompactMenu.MoreCover> tgx101Covers = new java.util.HashMap<>();

  public @Nullable Tgx101CompactMenu.MoreCover tgx101Cover (View row) {
    return tgx101Covers.get(row);
  }

  /** the open one of the others goes back as this row's comes out */
  public void tgx101CloseOtherCovers (View row) {
    for (java.util.Map.Entry<View, Tgx101CompactMenu.MoreCover> e : tgx101Covers.entrySet()) {
      if (e.getKey() != row && e.getValue().isOpen()) e.getValue().toggle((TextView) e.getKey());
    }
  }

  /** (user 2026-12-31 «когда „ещё“ нажимаешь, вот там должно быть так же… должно быть с фоном»): the rows next to this one give their
   *  place to its own rows on a grey card, as in the message menu. «More…» — the rows over it, «Notifications ›» — the ones under it */
  public Tgx101CompactMenu.MoreCover tgx101MakeCover (View row) {
    if (tgx101Covers.isEmpty()) {
      setMinimumWidth(getWidth()); // the menu doesn't change its size
      setLayerType(LAYER_TYPE_NONE, null);
      // the bands between the groups are rows now: they move and hide with the others
      final java.util.List<Integer> bands = new java.util.ArrayList<>();
      for (int i : tgx101SepAfter) if (i < getChildCount() - 1) bands.add(i);
      java.util.Collections.sort(bands, java.util.Collections.reverseOrder());
      for (int i : bands) {
        ((LinearLayout.LayoutParams) getChildAt(i).getLayoutParams()).bottomMargin = 0;
        View band = new View(getContext());
        band.setBackgroundColor(tgx101SepColor());
        itemsLayout.addView(band, i + 1, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(TGX101_SEP)));
      }
      tgx101SepAfter.clear();
    }
    final LinearLayout list = (LinearLayout) row.getParent();
    final int at = list.indexOfChild(row);
    final boolean down = row.getId() != R.id.btn_tgx101ChatMore;
    int from = 0, to = at;
    if (down) {
      from = at + 1;
      to = list.getChildCount();
      View more = list.findViewById(R.id.btn_tgx101ChatMore);
      if (more != null && more.getParent() == list) to = list.indexOfChild(more);
      else if (list == itemsLayout && to - 2 > from && !(list.getChildAt(to - 2) instanceof TextView)) to -= 2; // the red one on its own at the bottom stays
    }
    Tgx101CompactMenu.MoreCover cover = new Tgx101CompactMenu.MoreCover(list, from, to, down, Theme.tgx101WindowColor(Theme.headerFloatBackgroundColor(), Theme.isDark()), Theme.isDark(), TGX101_RADIUS);
    tgx101Covers.put(row, cover);
    return cover;
  }

  /** the rows are about to be others: with «More…»'s card, or its row, nothing can be used again */
  public void tgx101DropCover () {
    if (tgx101Covers.isEmpty() && findViewById(R.id.btn_tgx101ChatMore) == null) return;
    tgx101Covers.clear();
    itemsLayout.removeAllViews();
    setLayerType(LAYER_TYPE_HARDWARE, Views.getLayerPaint());
  }

  public void tgx101DrawSeparators (Canvas canvas) {
    if (tgx101SepAfter.isEmpty()) return;
    tgx101SepPaint.setColor(tgx101SepColor());
    for (int i : tgx101SepAfter) {
      if (i >= getChildCount() - 1) continue;
      View v = getChildAt(i);
      float top = v.getBottom(), bottom = top + Screen.dp(TGX101_SEP);
      canvas.drawRect(Screen.dp(PADDING), top, getMeasuredWidth() - Screen.dp(PADDING), bottom, tgx101SepPaint);
    }
  }

  // TGx101 (user 2026-12-01 20:32 video «не должно менять размер»): the chat ⋮ widened under the finger as «More» put its rows in —
  // the card is as wide as the widest row of both pages from the moment it opens
  private @Nullable String[] tgx101ReservedTitles;

  public void tgx101ReserveTitles (@Nullable String[] titles) {
    tgx101ReservedTitles = titles;
    requestLayout();
  }

  private int tgx101ReservedWidth () {
    if (tgx101ReservedTitles == null || tgx101ReservedTitles.length == 0) return 0;
    TextView sample = null;
    for (int i = 0; i < getChildCount() && sample == null; i++) {
      View v = getChildAt(i);
      if (v instanceof TextView && v.getTag() instanceof Integer && v.getTag(R.id.btn_tgx101NotifMenu) == null) sample = (TextView) v;
    }
    if (sample == null || sample.getText() == null) return 0;
    // a row is its text and the room around it (the icon, the paddings): that room taken from a row as it is
    float sampleText = sample.getPaint().measureText(sample.getText().toString());
    int room = (Integer) sample.getTag() - (int) Math.ceil(sampleText);
    int widest = 0;
    for (String title : tgx101ReservedTitles) {
      if (title != null) widest = Math.max(widest, (int) Math.ceil(sample.getPaint().measureText(title)) + room);
    }
    return widest;
  }

  @Override
  public int getItemsWidth () {
    if (!tgx101Covers.isEmpty()) return getMinimumWidth(); // as wide as it opened, whatever rows are in it
    int padding = Screen.dp(PADDING);
    int childCount = getChildCount();
    int maxWidth = tgx101ReservedWidth();
    for (int i = 0; i < childCount; i++) {
      View v = getChildAt(i);
      if (v != null && v.getVisibility() != View.GONE && v.getTag() instanceof Integer) {
        maxWidth = Math.max(maxWidth, (Integer) v.getTag());
      }
    }
    // TGx101 (user 2026-11-24, screenshot at the largest text: the words ran off the left edge, their start and icons
    // gone): never wider than the screen with a margin — a row that doesn't fit runs (tgx101StyleRow's marquee)
    int screenCap = org.thunderdog.challegram.tool.Screen.currentWidth() - org.thunderdog.challegram.tool.Screen.dp(16f);
    // (2026-11-27 screenshot: after «More…» the longest row «Автоудаление сообщений» ran as a marquee, «…ление сообщений»
    // — it fitted to a fraction of a pixel short) a little room, so the longest row always fits
    maxWidth += Screen.dp(2f);
    int width = Math.max(getMinimumWidth(), maxWidth + padding + padding);
    if (width > screenCap) {
      width = screenCap;
      for (int i = 0; i < childCount; i++) {
        View v = getChildAt(i);
        if (v instanceof TextView) ((TextView) v).setMaxWidth(screenCap - padding - padding);
      }
    }
    return width;
  }

  private boolean shouldPivotBottom;

  public void setShouldPivotBottom (boolean shouldPivotBottom) {
    this.shouldPivotBottom = shouldPivotBottom;
  }

  @Override
  public boolean shouldPivotBottom () {
    return shouldPivotBottom;
  }

  @Override
  public int getItemsHeight () {
    int itemHeight = Screen.dp(ITEM_HEIGHT);
    int padding = Screen.dp(PADDING);
    int total = 0;
    int childCount = getChildCount();
    for (int i = 0; i < childCount; i++) {
      View v = getChildAt(i);
      if (v != null && v.getVisibility() != View.GONE) {
        total += v.getLayoutParams() != null && v.getLayoutParams().height > 0 ? v.getLayoutParams().height : v instanceof Tgx101CompactMenu.MoreCover ? v.getMeasuredHeight() : itemHeight; // rows grown with the text
        if (v.getLayoutParams() instanceof LinearLayout.LayoutParams) total += ((LinearLayout.LayoutParams) v.getLayoutParams()).bottomMargin;
      }
    }
    return total + padding + padding;
  }

  private @Nullable Runnable pendingAction;

  @Override
  public void runOnceViewBecomesReady (View view, Runnable action) {
    pendingAction = action;
  }

  @Override
  protected void onLayout (boolean changed, int l, int t, int r, int b) {
    super.onLayout(changed, l, t, r, b);
    if (pendingAction != null) {
      pendingAction.run();
      pendingAction = null;
    }
  }

  private final FactorAnimator factorAnimator = new FactorAnimator(0, (a, b, c, d) -> invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 250L);
  private int lastSelectedIndex = -1;

  public void processMoveEvent (View v, float x, float y, float startX, float startY) {
    int[] location = Views.getLocationOnScreen(v);
    int sourceX = location[0] + (int) x;
    int sourceY = location[1] + (int) y;
    location = Views.getLocationOnScreen(this);
    int innerX = sourceX - location[0];
    int innerY = sourceY - location[1];

    int index = -1; // by the rows' own bounds: the group gaps shift them
    for (int i = 0; i < getChildCount(); i++) {
      View child = getChildAt(i);
      if (innerY >= child.getTop() && innerY < child.getBottom()) {
        index = i;
        break;
      }
    }
    setSelectedIndex(index);

    // Log.i("HAPTIC INNER", String.format("INDEX %d", index));
  }

  public void onApply () {
    if (lastSelectedIndex != -1) {
      View v = getChildAt(lastSelectedIndex);
      if (v != null) v.callOnClick();
    }
  }

  private void setSelectedIndex (int index) {
    if (index == lastSelectedIndex) return;
    if (lastSelectedIndex == -1 || index == -1) {
      factorAnimator.forceFactor(index);
    } else {
      factorAnimator.animateTo(index);
    }
    lastSelectedIndex = index;
    invalidate();
  }

  private int bubbleTailX = -1;

  public void setBubbleTailX (int bubbleTailX) {
    this.bubbleTailX = bubbleTailX;
    invalidate();
  }

  @Override
  protected void onDraw (Canvas canvas) {
    if (bubbleTailX > 0) {
      float cx = bubbleTailX;
      float cy = getMeasuredHeight() - Screen.dp(PADDING);
      canvas.save();
      canvas.rotate(45f, cx, cy);
      canvas.drawRect(
        cx - Screen.dp(4.5f),
        cy - Screen.dp(4.5f),
        cx + Screen.dp(4.5f),
        cy + Screen.dp(4.5f),
        Paints.fillingPaint(Theme.fillingColor())
      );
      canvas.restore();
    }

    if (lastSelectedIndex != -1 && itemsLayout == this) {
      int childCount = getChildCount();
      for (int i = 0; i < childCount; i++) {
        final float alpha = MathUtils.clamp(1f - Math.abs(factorAnimator.getFactor() - i));
        if (alpha > 0f) {
          View row = getChildAt(i);
          canvas.drawRect(Screen.dp(PADDING), row.getTop(), getMeasuredWidth() - Screen.dp(PADDING), row.getBottom(), Paints.fillingPaint(ColorUtils.alphaColor(alpha * 0.05f, Theme.getColor(ColorId.text))));
        }
      }
    }


    super.onDraw(canvas);
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    complexAvatarReceiver.attach();
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    complexAvatarReceiver.detach();
  }
}