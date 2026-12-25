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
 * File created on 24/03/2016 at 12:01
 */
package org.thunderdog.challegram.navigation;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;

public class RootDrawable extends Drawable {
  private final RootState state;

  public RootDrawable (BaseActivity context) {
    this.state = new RootState(context);
  }

  @Nullable
  @Override
  public ConstantState getConstantState () {
    return state;
  }

  public RootDrawable setDisabled (boolean isDisabled) {
    state.isDisabled = isDisabled;
    return this;
  }

  /** the theme's background all over, whatever the screen; beside it — what the screen goes on with */
  public RootDrawable tgx101Plain () {
    state.plain = true;
    return this;
  }

  @Override
  public void draw (@NonNull final Canvas c) {
    if (state.plain) {
      c.drawColor(Theme.backgroundColor());
      if (!state.isDisabled && Settings.instance().useEdgeToEdge() && state.context.getRootView() != null) {
        Rect sides = state.context.getRootView().getSystemInsetsWithoutIme();
        if (sides.left != 0 || sides.right != 0) tgx101DrawSides(c, state.context.getRootView().getMeasuredWidth(), state.context.getRootView().getMeasuredHeight(), sides);
      }
      return;
    }
    if (!state.isDisabled) {
      c.drawColor(Theme.getColor(state.getColorId()));
    }
    if (Settings.instance().useEdgeToEdge()) {
      int width = state.context.getRootView().getMeasuredWidth();
      int height = state.context.getRootView().getMeasuredHeight();
      Rect rect = state.context.getRootView().getSystemInsetsWithoutIme();
      Paint paint = Paints.fillingPaint(Color.BLACK);
      // TGx101 (the reference: ActionBarLayout.drawInsets): beside and under a screen that ends before the bar — the background's
      // colour; it was black under the system's film, and dark buttons of a light theme can't be seen on black
      // top part
      if (rect.top != 0) {
        c.drawRect(0, 0, width, rect.top, paint);
      }
      if (!state.isDisabled) paint = Paints.fillingPaint(Theme.backgroundColor());
      // bottom part
      if (rect.bottom != 0) {
        c.drawRect(0, height - rect.bottom, width, height, paint);
      }
      // left part
      if (rect.left != 0) {
        c.drawRect(0, 0, rect.left, height, paint);
      }
      // right part
      if (rect.right != 0) {
        c.drawRect(width - rect.right, 0, width, height, paint);
      }
      if (!state.isDisabled && (rect.left != 0 || rect.right != 0)) tgx101DrawSides(c, width, height, rect);
    } else {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
        int height = Screen.getNavigationBarHeight();
        if (height > 0 && state.context.hadSoftwareKeysOnActivityLaunch()) {
          int rotation = state.context.getWindowRotationDegrees();
          Rect bounds = getBounds();
          switch (rotation) {
            case 0:
            case 180:
              c.drawRect(bounds.left, bounds.bottom - height, bounds.right, bounds.bottom, Paints.fillingPaint(UI.NAVIGATION_BAR_COLOR));
              break;
            case 90:
              c.drawRect(bounds.right - height, bounds.top, bounds.right, bounds.bottom, Paints.fillingPaint(UI.NAVIGATION_BAR_COLOR));
              break;
            case 270:
              c.drawRect(bounds.left, bounds.top, bounds.left + height, bounds.bottom, Paints.fillingPaint(UI.NAVIGATION_BAR_COLOR));
              break;
          }
        }
      }
    }
  }

  /** TGx101 (user 2026-12-25, the phone on its side: a white strip by the camera): the screen goes on to the edge — the
   *  header's colour beside the header, under it the screen's own colour or the chat's wallpaper, mirrored at the seam */
  private void tgx101DrawSides (Canvas c, int width, int height, Rect rect) {
    if (state.context.isPasscodeShowing() || state.context.getCurrentlyOpenWindowedViewController() != null) return;
    final NavigationController navigation = state.context.navigation();
    final ViewController<?> v = navigation != null ? navigation.getCurrentStackItem() : null;
    if (v == null || v.usePopupMode()) return;
    final HeaderView header = navigation.getHeaderView();
    int top = 0;
    if (header != null && header.getVisibility() == android.view.View.VISIBLE) {
      top = Math.max(0, Math.round(header.getFilling().getBottom() + header.getTranslationY()));
    }
    for (int side = 0; side < 2; side++) {
      int left = side == 0 ? 0 : width - rect.right, right = side == 0 ? rect.left : width;
      if (left == right) continue;
      c.save();
      c.clipRect(left, 0, right, height);
      final int own = v instanceof org.thunderdog.challegram.ui.RecyclerViewController || v instanceof ViewPagerController ? 0 : tgx101FillingOf(v.getValue(), 0); // cards stand on the grey; rows go from edge to edge, and so does their white
      c.drawColor(Theme.getColor(own != 0 ? own : state.getColorId()));
      v.tgx101DrawSide(c, side == 0, side == 0 ? right : left);
      if (top > 0) c.drawRect(left, 0, right, top, Paints.fillingPaint(header.getFilling().getColor()));
      c.restore();
    }
  }

  /** the colour the screen stands on: its own view's, or that of what fills it */
  private static int tgx101FillingOf (@Nullable android.view.View view, int depth) {
    if (view == null || view.getVisibility() != android.view.View.VISIBLE) return 0;
    final Drawable background = view.getBackground();
    if (background instanceof org.thunderdog.challegram.FillingDrawable) return ((org.thunderdog.challegram.FillingDrawable) background).getColorId();
    if (depth >= 4 || !(view instanceof android.view.ViewGroup)) return 0;
    final android.view.ViewGroup group = (android.view.ViewGroup) view;
    for (int i = 0; i < group.getChildCount(); i++) {
      final android.view.View child = group.getChildAt(i);
      if (child == null || child.getWidth() < view.getWidth() || child.getHeight() < view.getHeight() * .7f) continue;
      final int id = tgx101FillingOf(child, depth + 1);
      if (id != 0) return id;
    }
    return 0;
  }

  /** the header's colour or the screen beside the strips is another now */
  public static void tgx101SidesChanged (@Nullable BaseActivity context) {
    if (context == null || context.getRootView() == null || !Settings.instance().useEdgeToEdge()) return;
    Rect rect = context.getRootView().getSystemInsetsWithoutIme();
    if (rect.left != 0 || rect.right != 0) {
      final android.view.View decor = context.getWindow().getDecorView(); // it is the window's background, not the root's
      final Drawable background = decor.getBackground();
      final Runnable redraw = () -> {
        if (background != null) background.invalidateSelf();
        decor.invalidate();
      };
      redraw.run();
      decor.post(redraw); // told before the screen is on the stack or laid out: once more after it
    }
  }

  @Override
  public void setAlpha (int alpha) {

  }

  @Override
  public void setColorFilter (ColorFilter colorFilter) {

  }

  @Override
  @SuppressWarnings("deprecation")
  public int getOpacity () {
    return PixelFormat.UNKNOWN;
  }

  private static class RootState extends ConstantState {
    private final BaseActivity context;
    private boolean isDisabled, plain;

    public RootState (BaseActivity context) {
      this.context = context;
    }

    private int getColorId () {
      if (context.isPasscodeShowing()) {
        return ColorId.headerBackground;
      }
      final NavigationController navigation = context.navigation();
      int colorId = ColorId.filling;
      final ViewController<?> popup = context.getCurrentlyOpenWindowedViewController();
      if (popup != null) {
        colorId = popup.getRootColorId();
      } else if (navigation != null) {
        final ViewController<?> v = navigation.getCurrentStackItem();
        if (v != null && !v.usePopupMode()) {
          colorId = v.getRootColorId();
        }
      }
      return colorId;
    }

    @NonNull
    @Override
    public Drawable newDrawable () {
      RootDrawable rootDrawable = new RootDrawable(context);
      rootDrawable.state.isDisabled = isDisabled;
      rootDrawable.state.plain = plain;
      return rootDrawable;
    }

    @Override
    public int getChangingConfigurations () {
      return 0;
    }
  }
}
