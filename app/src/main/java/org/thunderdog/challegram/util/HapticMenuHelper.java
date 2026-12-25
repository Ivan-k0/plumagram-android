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
package org.thunderdog.challegram.util;

import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.navigation.MenuMoreWrap;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.theme.ThemeListenerList;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.widget.PopupLayout;

import java.util.List;

import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.core.lambda.Destroyable;

public class HapticMenuHelper implements View.OnTouchListener, View.OnLongClickListener {
  public interface Provider {
    List<MenuItem> onCreateHapticMenu (View view);
    default int getAnchorMode (View view) { return MenuMoreWrap.ANCHOR_MODE_RIGHT; }
  }

  public interface OnItemClickListener {
    boolean onHapticMenuItemClick (View view, View parentView, MenuItem item);
  }

  public interface OnItemMenuListener {
    void onHapticMenuOpen ();
    void onHapticMenuClose ();
  }

  public static class MenuItem implements Destroyable {
    public final int id;
    public final CharSequence title;
    public final int iconResId;
    public final Drawable icon;
    public final CharSequence subtitle;
    public final @Nullable TdApi.MessageSender messageSenderId;
    public final boolean isLocked;

    public boolean isCheckbox, isCheckboxSelected;
    /** TGx101 (user 2026-12-20 «галочка без имени не очень выглядит… иконка перечёркнутая или не перечёркнутая»): a checkbox
     *  row drawn as its own icon, crossed out while on, instead of the tick */
    public boolean tgx101CrossOut;
    /** TGx101: a small grey line under a plain row's words */
    public @Nullable CharSequence tgx101Under;
    public BoolAnimator isCheckboxSelectedAnimated;

    private Tdlib tdlib;
    private long userId;
    private TdlibCache.UserStatusChangeListener userStatusChangeListener;

    private OnItemClickListener onClickListener;

    private long tutorialFlag;

    public MenuItem (int id, CharSequence title, int iconResId) {
      this.id = id;
      this.title = title;
      this.iconResId = iconResId;
      this.icon = null;
      this.subtitle = null;
      this.messageSenderId = null;
      this.isLocked = false;
    }

    public MenuItem (int id, CharSequence title, Drawable icon) {
      this.id = id;
      this.title = title;
      this.iconResId = 0;
      this.icon = icon;
      this.subtitle = null;
      this.messageSenderId = null;
      this.isLocked = false;
    }

    public MenuItem (int id, CharSequence title, CharSequence subtitle, int iconResId) {
      this.id = id;
      this.title = title;
      this.subtitle = subtitle;
      this.iconResId = iconResId;
      this.icon = null;
      this.messageSenderId = null;
      this.isLocked = false;
    }

    public MenuItem (int id, CharSequence title, CharSequence subtitle, Drawable icon) {
      this.id = id;
      this.title = title;
      this.subtitle = subtitle;
      this.iconResId = 0;
      this.icon = icon;
      this.messageSenderId = null;
      this.isLocked = false;
    }

    public MenuItem (int id, CharSequence title, CharSequence subtitle, int iconResId, Tdlib tdlib, TdApi.MessageSender sender, boolean isLocked) {
      this.id = id;
      this.title = title;
      this.subtitle = subtitle;
      this.iconResId = iconResId;
      this.icon = null;
      this.messageSenderId = sender;
      this.isLocked = isLocked;
      this.tdlib = tdlib;
    }

    public MenuItem setIsCheckbox (boolean isCheckbox, boolean checkboxSelected) {
      this.isCheckbox = isCheckbox;
      this.isCheckboxSelected = checkboxSelected;
      if (isCheckboxSelectedAnimated != null) {
        isCheckboxSelectedAnimated.forceValue(checkboxSelected, checkboxSelected ? 1f : 0f);
      }
      return this;
    }

    /** TGx101: a hold on the row or a tap on the arrow at its end: more of the same grows out of the menu, which stays */
    public interface Tgx101Expander {
      void expand (PopupLayout menuPopup, View menu);
    }

    public @Nullable Tgx101Expander tgx101OnExpand;

    public MenuItem setOnClickListener (OnItemClickListener onClickListener) {
      this.onClickListener = onClickListener;
      return this;
    }

    public MenuItem bindToLastSeenAvailability (Tdlib tdlib, long userId) {
      if (tdlib == null || userId == 0)
        return this;
      this.tdlib = tdlib;
      this.userId = userId;
      this.userStatusChangeListener = ((userId1, status, uiOnly) -> {
        if (userId1 == userId) {
          boolean isVisible = status != null && status.getConstructor() == TdApi.UserStatusOffline.CONSTRUCTOR && ((TdApi.UserStatusOffline) status).wasOnline != 0;
          if (boundView != null) {
            boundView.setVisibility(isVisible ? View.VISIBLE : View.GONE);
          }
        }
      });
      tdlib.cache().subscribeToUserStatusChanges(userId, this.userStatusChangeListener);
      return this;
    }

    public MenuItem bindTutorialFlag (long tutorialFlag) {
      this.tutorialFlag = tutorialFlag;
      return this;
    }

    public boolean isVisible () {
      return userId == 0 || tdlib == null || tdlib.cache().userLastSeenAvailable(userId);
    }

    @Nullable
    private View boundView;

    @Override
    public void performDestroy () {
      if (this.tdlib != null && this.userStatusChangeListener != null) {
        this.tdlib.cache().unsubscribeFromUserStatusChanges(userId, userStatusChangeListener);
        this.tdlib = null; this.userStatusChangeListener = null;
        this.boundView = null;
      }
    }
  }

  private PopupLayout hapticMenu;

  private final Provider provider;
  private final OnItemClickListener onItemClickListener;
  @Nullable
  private final ThemeListenerList themeListeners;
  @Nullable
  private final ThemeDelegate forcedTheme;

  @Nullable private OnItemMenuListener onHapticMenuListener;
  private MenuMoreWrap moreWrap;
  private View hapticView;

  public HapticMenuHelper (Provider provider, OnItemClickListener onItemClickListener, @Nullable ThemeListenerList themeListeners, @Nullable ThemeDelegate forcedTheme) {
    this.provider = provider;
    this.onItemClickListener = onItemClickListener;
    this.themeListeners = themeListeners;
    this.forcedTheme = forcedTheme;
  }

  /** TGx101: a view over the menu's rows (with its own LinearLayout.LayoutParams and a fixed height); null — none */
  public interface Tgx101Header {
    @Nullable View create (android.content.Context context);
  }

  public @Nullable Tgx101Header tgx101Header;

  public HapticMenuHelper attachToView (View view) {
    hapticView = view;
    view.setOnLongClickListener(this);
    return this;
  }

  public HapticMenuHelper hapticListener (OnItemMenuListener listener) {
    this.onHapticMenuListener = listener;
    return this;
  }

  public HapticMenuHelper selectableMode (View view) {
    hapticView = view;
    hapticView.setOnTouchListener(this);
    return this;
  }

  public HapticMenuHelper detachFromView (View view) {
    view.setOnLongClickListener(null);
    return this;
  }

  @Override
  public boolean onLongClick (View v) {
    List<MenuItem> items = provider.onCreateHapticMenu(v);
    if (items != null && !items.isEmpty()) {
      // UI.forceVibrate(v, true);
      openMenu(v, items, provider.getAnchorMode(v));
      return true;
    }
    return false;
  }

  private float startX, startY;

  @Override
  public boolean onTouch (View v, MotionEvent e) {
    final float x = e.getX();
    final float y = e.getY();

    if (e.getAction() == MotionEvent.ACTION_DOWN) {
      this.startX = x;
      this.startY = y;
    }

    if (hapticMenu == null) return false;

    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN:
        break;
      case MotionEvent.ACTION_MOVE:
        processMovement(v, x, y, startX, startY);
        break;
      case MotionEvent.ACTION_CANCEL:
      case MotionEvent.ACTION_UP:
        dropMenu(v, e.getX(), e.getY(), e.getAction() == MotionEvent.ACTION_UP);
        break;
    }
    return false;
  }

  public boolean openMenu (View view) {
    List<MenuItem> items = provider.onCreateHapticMenu(view);
    if (items != null && !items.isEmpty()) {
      openMenu(view, items, provider.getAnchorMode(view));
      return true;
    }
    return false;
  }

  public boolean isMenuOpened () {
    return hapticMenu != null && !hapticMenu.isWindowHidden();
  }

  private void openMenu (View view, List<MenuItem> items, int anchorMode) {
    if (hapticMenu != null) {
      hapticMenu.hideWindow(false);
      if (onHapticMenuListener != null) {
        onHapticMenuListener.onHapticMenuClose();
      }
    }

    if (onHapticMenuListener != null) {
      onHapticMenuListener.onHapticMenuOpen();
    }

    moreWrap = new MenuMoreWrap(view.getContext());
    moreWrap.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
      ViewParent parent = v.getParent();
      if (parent == null)
        return;

      int viewWidth = v.getMeasuredWidth();
      int viewHeight = v.getMeasuredHeight();

      int targetWidth = view.getMeasuredWidth();
      int targetHeight = view.getMeasuredHeight();

      int parentWidth = ((ViewGroup) parent).getMeasuredWidth();
      int parentHeight = ((ViewGroup) parent).getMeasuredHeight();

      if (viewWidth <= 0 || viewHeight <= 0 || parentWidth <= 0 || parentHeight <= 0)
        return;

      int[] out = new int[2]; // on the screen: the menu may stand in a window of its own
      view.getLocationOnScreen(out);
      int targetCenterX = out[0] + targetWidth / 2;
      int targetCenterY = out[1] + targetHeight / 2;

      v.getLocationOnScreen(out);
      out[0] -= v.getTranslationX();
      out[1] -= v.getTranslationY();
      int centerX = out[0] + viewWidth / 2;
      int centerY = out[1] + viewHeight / 2;

      // between the side insets (the camera, the buttons of a phone on its side), under the clock
      final int[] root = new int[2];
      final org.thunderdog.challegram.widget.RootFrameLayout rootView = UI.getContext(view.getContext()).getRootView();
      rootView.getLocationOnScreen(root);
      final android.graphics.Rect insets = rootView.getSystemInsetsWithoutIme();
      final int fromX = root[0] + insets.left, toX = root[0] + rootView.getWidth() - insets.right;

      int resultCenterX = Math.max(fromX + viewWidth / 2, Math.min(toX - viewWidth / 2, targetCenterX));
      int resultCenterY = targetCenterY - targetHeight / 2 - (anchorMode == MenuMoreWrap.ANCHOR_MODE_CENTER ? Screen.dp(12) : viewHeight / 2);
      if (anchorMode != MenuMoreWrap.ANCHOR_MODE_CENTER) resultCenterY = Math.max(root[1] + insets.top + viewHeight / 2, resultCenterY);

      v.setTranslationX(resultCenterX - centerX + (anchorMode == MenuMoreWrap.ANCHOR_MODE_CENTER ? Screen.dp(8) : 0));
      v.setTranslationY(resultCenterY - centerY);

      if (anchorMode == MenuMoreWrap.ANCHOR_MODE_CENTER) {
        moreWrap.setBubbleTailX(targetCenterX - (out[0] + resultCenterX - centerX));
      }
    });
    moreWrap.init(themeListeners, forcedTheme);
    if (tgx101Header != null) {
      View header = tgx101Header.create(view.getContext());
      if (header != null) moreWrap.addView(header);
    }
    for (MenuItem item : items) {
      item.boundView = moreWrap.addItem(item.tdlib, item, itemView -> onMenuItemClick(item, itemView, view));
      item.boundView.setVisibility(item.isVisible() ? View.VISIBLE : View.GONE);
      if (item.tgx101Under != null) moreWrap.tgx101SetUnder(item.boundView, item.tgx101Under);
      if (item.tgx101OnExpand != null) {
        final Runnable expand = () -> {
          if (hapticMenu != null && !hapticMenu.isWindowHidden()) item.tgx101OnExpand.expand(hapticMenu, moreWrap);
        };
        item.boundView.setOnLongClickListener(v -> {
          expand.run();
          return true;
        });
        moreWrap.tgx101AddEndButton(item.boundView, expand);
      }
      if (item.tutorialFlag != 0) {
        Settings.instance().markTutorialAsComplete(item.tutorialFlag);
      }
    }
    moreWrap.setAnchorMode(anchorMode);
    moreWrap.setShouldPivotBottom(true);
    moreWrap.setRightNumber(0);

    hapticMenu = new PopupLayout(view.getContext());
    hapticMenu.init(false);
    hapticMenu.tgx101CloseOnTurn = true;
    // (user 2026-12-25, the phone on its side with the keyboard: only «Send later» of the menu was seen, the rest above the
    // screen): no room over the button — it goes down over the keyboard, in a window of its own
    final int[] button = new int[2];
    view.getLocationOnScreen(button);
    moreWrap.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    if (anchorMode != MenuMoreWrap.ANCHOR_MODE_CENTER && UI.getContext(view.getContext()).isKeyboardVisible() &&
      button[1] - org.thunderdog.challegram.navigation.HeaderView.getTopOffset() < moreWrap.getMeasuredHeight()) {
      hapticMenu.tgx101MayMoveIntoActivity();
    } else {
      hapticMenu.setNeedRootInsets();
    }
    hapticMenu.setOverlayStatusBar(true);
    hapticMenu.setDismissListener(popup -> {
      if (onHapticMenuListener != null) {
        onHapticMenuListener.onHapticMenuClose();
      }
      for (MenuItem item : items) {
        item.performDestroy();
      }
      if (this.hapticMenu == popup) {
        this.hapticMenu = null;
      }
    });
    hapticMenu.showMoreView(moreWrap);
  }

  public void hideMenu () {
    if (this.hapticMenu != null) {
      this.hapticMenu.hideWindow(true);
      if (!this.hapticMenu.isWindowHidden()) return; // a step is up over it: it comes back when the step is cancelled
      this.hapticMenu = null;
      if (onHapticMenuListener != null) {
        onHapticMenuListener.onHapticMenuClose();
      }
    }
  }

  private void processMovement (View view, float x, float y, float startX, float startY) {
    if (hapticMenu == null || moreWrap == null || hapticMenu.isWindowHidden()) return;
    moreWrap.processMoveEvent(view, x, y, startX, startY);
  }

  private void dropMenu (View view, float x, float y, boolean apply) {
    if (hapticMenu != null && !hapticMenu.isWindowHidden()) {
      if (apply) {
        moreWrap.onApply();
      }
      hideMenu();
    }
    // TODO handle click ? ? ?
  }

  private void onMenuItemClick (MenuItem item, View view, View parentView) {
    if (hapticMenu != null && !hapticMenu.isWindowHidden()) {
      // TGx101 (user 2026-11-28 «затемнение одно на всех шагах»): a window this item opens is a step over the menu
      PopupLayout.tgx101SetStepSource(hapticMenu);
      final int shownBefore = PopupLayout.tgx101ShownCount;
      boolean res;
      try {
        res = onItemClickListener.onHapticMenuItemClick(view, parentView, item);
      } finally {
        PopupLayout.tgx101SetStepSource(null);
      }
      if (item.onClickListener != null && !item.onClickListener.onHapticMenuItemClick(view, parentView, item)) {
        res = false;
      }
      if (!item.isCheckbox && res) {
        if (hapticMenu != null && PopupLayout.tgx101ShownCount != shownBefore) hapticMenu.tgx101SetFadeOutOnHide();
        hideMenu();
      }
    }
  }
}
