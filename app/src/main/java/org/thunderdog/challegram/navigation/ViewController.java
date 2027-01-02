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
 * File created on 23/04/2015 at 16:15
 */
package org.thunderdog.challegram.navigation;

import android.animation.Animator;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.util.SparseIntArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.WindowManager;
import android.view.animation.Interpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.CallSuper;
import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.annotation.UiThread;
import androidx.collection.SparseArrayCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.FillingDrawable;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.mediaview.AvatarPickerMode;
import org.thunderdog.challegram.mediaview.MediaSelectDelegate;
import org.thunderdog.challegram.mediaview.MediaSendDelegate;
import org.thunderdog.challegram.mediaview.MediaViewDelegate;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.telegram.TdlibContext;
import org.thunderdog.challegram.telegram.TdlibDelegate;
import org.thunderdog.challegram.service.KeepAliveService;
import org.thunderdog.challegram.telegram.TdlibPhoneBookSync;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeChangeListener;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.theme.ThemeDeprecated;
import org.thunderdog.challegram.theme.ThemeListenerEntry;
import org.thunderdog.challegram.theme.ThemeListenerList;
import org.thunderdog.challegram.theme.ThemeManager;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.SettingHolder;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.ui.SettingsBugController;
import org.thunderdog.challegram.ui.camera.CameraController;
import org.thunderdog.challegram.unsorted.Passcode;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Size;
import org.thunderdog.challegram.util.ColumnDataPicker;
import org.thunderdog.challegram.util.Crash;
import org.thunderdog.challegram.util.OptionDelegate;
import org.thunderdog.challegram.util.SimpleStringItem;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.v.HeaderEditText;
import org.thunderdog.challegram.widget.CustomTextView;
import org.thunderdog.challegram.widget.ForceTouchView;
import org.thunderdog.challegram.widget.InfiniteRecyclerView;
import org.thunderdog.challegram.widget.MaterialEditText;
import org.thunderdog.challegram.widget.MaterialEditTextGroup;
import org.thunderdog.challegram.widget.NoScrollTextView;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.RootFrameLayout;
import org.thunderdog.challegram.widget.SeparatorView;
import org.thunderdog.challegram.widget.ShadowView;
import org.thunderdog.challegram.widget.TimerView;
import org.thunderdog.challegram.widget.decoration.BottomInsetFillingDecoration;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.DateUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.Destroyable;
import me.vkryl.core.lambda.Future;
import me.vkryl.core.lambda.FutureBool;
import me.vkryl.core.lambda.FutureInt;
import me.vkryl.core.lambda.FutureLong;
import me.vkryl.core.lambda.RunnableBool;
import me.vkryl.core.lambda.RunnableData;
import me.vkryl.core.lambda.RunnableInt;
import me.vkryl.core.lambda.RunnableLong;
import me.vkryl.core.reference.ReferenceList;
import tgx.td.ChatId;
import tgx.td.Td;

// TODO separate Telegram-related stuff to TelegramViewController<T>. This will allow reusing navigation logic in other projects

public abstract class ViewController<T> implements Future<View>, ThemeChangeListener, Lang.Listener, ForceTouchView.StateListener, BaseActivity.ActivityListener, BaseActivity.KeyEventListener, TdlibDelegate, Destroyable {
  // hint: stop at 0x40000000
  private static final int FLAG_PAUSED                      = 1 << 12;
  private static final int FLAG_FOCUSED                     = 1 << 13;
  private static final int FLAG_DESTROYED                   = 1 << 14;
  private static final int FLAG_LOCK_ALWAYS                 = 1 << 15;
  private static final int FLAG_KEYBOARD_SHOWN              = 1 << 16;
  private static final int FLAG_KEYBOARD_STATE              = 1 << 17;
  private static final int FLAG_SWIPE_DISABLED              = 1 << 18;
  private static final int FLAG_IN_SELECT_MODE              = 1 << 19;
  private static final int FLAG_IN_SEARCH_MODE              = 1 << 20;
  private static final int FLAG_IN_CUSTOM_MODE              = 1 << 21;
  private static final int FLAG_ATTACHED_TO_NAVIGATION      = 1 << 22;
  private static final int FLAG_PREVENT_LEAVING_SEARCH_MODE = 1 << 23;
  private static final int FLAG_SHARE_CUSTOM_HEADER         = 1 << 24;
  private static final int FLAG_IN_FORCE_TOUCH_MODE         = 1 << 25;
  private static final int FLAG_ATTACH_STATE                = 1 << 26;
  private static final int FLAG_CONTENT_INTERACTED          = 1 << 27;
  private static final int FLAG_MAXIMIZING                  = 1 << 28;
  private static final int FLAG_PREVENT_KEYBOARD_HIDE       = 1 << 29;

  protected final @NonNull BaseActivity context;
  protected final Tdlib tdlib;

  private int flags;
  private CharSequence name;
  private T args;
  private View contentView;

  private View lockFocusView;

  private @Nullable ViewController<?> parentWrapper;

  protected @Nullable HeaderView headerView;

  // TGx101: header access for dropdowns anchored to header buttons
  public final @Nullable HeaderView getTgx101HeaderView () {
    return headerView;
  }
  protected @Nullable FloatingButton floatingButton;
  protected @Nullable NavigationController navigationController;

  public ViewController (@NonNull Context context, Tdlib tdlib) {
    this.context = UI.getContext(context);
    this.tdlib = tdlib;
    if (this.context == null) {
      throw new IllegalArgumentException();
    }
  }

  public void onInteractedWithContent () {
    setFlags(flags | FLAG_CONTENT_INTERACTED);
  }

  public boolean hasInteractedWithContent () {
    return (flags & FLAG_CONTENT_INTERACTED) != 0;
  }

  public ViewController<?> getParentOrSelf () {
    return parentWrapper != null ? parentWrapper : this;
  }

  public void setParentWrapper (@Nullable ViewController<?> parentWrapper) {
    this.parentWrapper = parentWrapper;
  }

  // Theme stuff

  private void subscribeToNeededUpdates () {
    ThemeManager.instance().addThemeListener(this);
    Lang.addLanguageListener(this);
    context.addActivityListener(this);
  }

  private void unsubscribeFromControllerUpdates () {
    ThemeManager.instance().removeThemeListener(this);
    Lang.removeLanguageListener(this);
    context.removeActivityListener(this);
  }

  public boolean allowThemeChanges () {
    return true;
  }

  private @Nullable ThemeListenerList themeListeners;

  public final @NonNull ThemeListenerList getThemeListeners () {
    if (themeListeners == null)
      themeListeners = new ThemeListenerList();
    return themeListeners;
  }

  private ThemeListenerEntry addThemeListener (ThemeListenerEntry listenerEntry) {
    if (listenerEntry != null && !listenerEntry.isEmpty()) {
      getThemeListeners().add(listenerEntry);
    }
    return listenerEntry;
  }

  public final void attachToThemeListeners (ThemeListenerList themeListeners) {
    if (this.themeListeners != null)
      themeListeners.addAll(this.themeListeners);
    this.themeListeners = themeListeners;
  }

  public final void bindThemeListeners (ViewController<?> c) {
    if (c != null) {
      if (c.themeListeners == null)
        c.themeListeners = new ThemeListenerList();
      if (this.themeListeners != null)
        c.themeListeners.getList().addAll(this.themeListeners.getList());
      this.themeListeners = c.themeListeners;
    }
  }

  public final void addThemePaintColorListener (Paint paint, @ColorId int color) {
    addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_PAINT_COLOR, color, paint));
  }

  public final void addThemeBackgroundColorListener (View view, @ColorId int color) {
    addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_BACKGROUND, color, view));
  }

  public final void addThemeFillingColorListener (View view) {
    addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_BACKGROUND, ColorId.filling, view));
  }

  public final ThemeListenerEntry addThemeTextColorListener (Object view, @ColorId int colorId) {
    ThemeListenerEntry entry;
    addThemeListener(entry = new ThemeListenerEntry(ThemeListenerEntry.MODE_TEXT_COLOR, colorId, view));
    return entry;
  }

  public final void addThemeCompoundDrawableColorListener (TextView view, @ColorId int colorId) {
    addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_COMPOUND_DRAWABLE_COLOR, colorId, view));
  }

  public final ThemeListenerEntry addOrUpdateThemeTextColorListener (Object view, @ColorId int colorId) {
    ThemeListenerEntry entry = getThemeListeners().findThemeListenerByTarget(view, ThemeListenerEntry.MODE_TEXT_COLOR);
    if (entry != null) {
      entry.setTargetColorId(colorId);
      return entry;
    }
    return addThemeTextColorListener(view, colorId);
  }

  public final ThemeListenerEntry addThemeHintTextColorListener (Object view, @ColorId int color) {
    return addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_HINT_TEXT_COLOR, color, view));
  }

  public final void addThemeLinkTextColorListener (Object view, @ColorId int color) {
    addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_LINK_TEXT_COLOR, color, view));
  }

  public final void addThemeHighlightColorListener (Object view, @ColorId int color) {
    addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_HIGHLIGHT_COLOR, color, view));
  }

  public final void addThemeTextAccentColorListener (Object view) {
    addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_TEXT_COLOR, ColorId.text, view));
  }

  public final void addThemeTextDecentColorListener (Object view) {
    addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_TEXT_COLOR, ColorId.textLight, view));
  }

  public final void addThemeInvalidateListener (View view) {
    addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_INVALIDATE, ColorId.NONE, view));
  }

  public final ThemeListenerEntry addThemeFilterListener (Object target, @ColorId int color) {
    ThemeListenerEntry entry;
    addThemeListener(entry = new ThemeListenerEntry(ThemeListenerEntry.MODE_FILTER, color, target));
    return entry;
  }

  public final void addThemeSpecialFilterListener (Object target, @ColorId int colorId) {
    addThemeListener(new ThemeListenerEntry(ThemeListenerEntry.MODE_SPECIAL_FILTER, colorId, target));
  }

  public final void removeThemeListenerByTarget (Object target) {
    if (themeListeners != null) {
      themeListeners.removeThemeListenerByTarget(target);
    }
  }

  @Override
  public boolean needsTempUpdates () {
    return isAttachedToNavigationController() || isInForceTouchMode();
  }

  @Override
  @CallSuper
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    if (themeListeners != null) {
      themeListeners.onThemeColorsChanged(areTemp);
    }
  }

  @Override
  public void onThemeChanged (ThemeDelegate fromTheme, ThemeDelegate toTheme) { }

  @Override
  public void onThemeAutoNightModeChanged (int autoNightMode) { }

  @CallSuper
  protected void handleLanguageDirectionChange () {
    if (searchHeaderView != null)
      HeaderView.updateEditTextDirection(searchHeaderView.editView(), Screen.dp(68f), Screen.dp(49f));
    if (counterHeaderView != null)
      HeaderView.updateLayoutMargins(counterHeaderView, Screen.dp(68f), 0);
    View headerCell = getCustomHeaderCell();
    if (headerCell instanceof RtlCheckListener) {
      ((RtlCheckListener) headerCell).checkRtl();
    }
    // override
  }

  protected void handleLanguagePackEvent (@Lang.EventType int event, int arg1) {
    // override
  }

  @Override
  @CallSuper
  public void onLanguagePackEvent (@Lang.EventType int event, int arg1) {
    boolean directionChanged = Lang.hasDirectionChanged(event, arg1);

    if (directionChanged) {
      handleLanguageDirectionChange();
    }

    switch (event) {
      case Lang.EVENT_PACK_CHANGED:
      case Lang.EVENT_DIRECTION_CHANGED:
      case Lang.EVENT_DATE_FORMAT_CHANGED:
        if (localeChangers != null) {
          for (LocaleChanger changer : localeChangers) {
            changer.onLocaleChange();
          }
        }
        if (event == Lang.EVENT_PACK_CHANGED) {
          setName(getName());
        }
        break;
      case Lang.EVENT_STRING_CHANGED:
        if (localeChangers != null) {
          for (LocaleChanger changer : localeChangers) {
            if (changer.getResource() == arg1)
              changer.onLocaleChange();
          }
        }
        setName(getName());
        break;
    }

    handleLanguagePackEvent(event, arg1);
  }

  // Navigation stuff

  public NavigationController navigationController () {
    return navigationController;
  }

  protected void attachNavigationController (NavigationController navigationController) {
    setFlags(flags | FLAG_ATTACHED_TO_NAVIGATION);
    this.navigationController = navigationController;
    this.headerView = navigationController.getHeaderView();
    this.floatingButton = navigationController.getFloatingButton();
    navigationController.applyBottomInset(this);
  }

  public void attachHeaderViewWithoutNavigation (HeaderView headerView) {
    setFlags(this.flags & (~FLAG_ATTACHED_TO_NAVIGATION)); // since it's false state
    this.headerView = headerView;
    this.navigationController = null;
    this.floatingButton = null;
  }

  protected void detachNavigationController () {
    setFlags(this.flags & (~FLAG_ATTACHED_TO_NAVIGATION));
    this.navigationController = null;
    this.headerView = null;
    this.floatingButton = null;
    setBottomInset(0, 0);
  }

  protected final NavigationStack navigationStack () {
    return navigationController != null ? navigationController.getStack() : null;
  }

  public final int stackSize () {
    return navigationController != null ? navigationController.getStackSize() : 0;
  }

  protected final ViewController<?> previousStackItem () {
    return navigationController != null ? navigationController.getStack().getPrevious() : null;
  }

  public final ViewController<?> stackItemAt (int index) {
    return navigationController != null ? navigationController.getStack().get(index) : null;
  }

  public final ViewController<?> removeStackItemAt (int index) {
    return navigationController != null ? navigationController.getStack().remove(index) : null;
  }

  public final ViewController<?> destroyStackItemAt (int index) {
    return navigationController != null ? navigationController.getStack().destroy(index) : null;
  }

  public final ViewController<?> destroyPreviousStackItem () {
    if (navigationController != null) {
      NavigationStack stack = navigationController.getStack();
      int currentIndex = stack.size() - 1;
      if (currentIndex > 0) {
        return stack.destroy(currentIndex - 1);
      }
    }
    return null;
  }

  public final ViewController<?> removeStackItemById (int id) {
    return navigationController != null ? navigationController.getStack().removeById(id) : null;
  }

  public final ViewController<?> destroyStackItemById (int id) {
    return navigationController != null ? navigationController.getStack().destroyById(id) : null;
  }

  public final void destroyAllStackItemsById (int id) {
    if (navigationController != null) {
      navigationController.getStack().destroyAllById(id);
    }
  }

  public final ViewController<?> destroyStackItemByIdExcludingLast (int id) {
    return navigationController != null ? navigationController.getStack().destroyByIdExcludingLast(id) : null;
  }

  public final ViewController<?> findLastStackItemById (int id) {
    return navigationController != null ? navigationController.getStack().findLastById(id) : null;
  }

  protected final void setStackLocked (boolean isLocked) {
    if (navigationController != null) {
      navigationController.getStack().setIsLocked(isLocked);
    }
  }

  public final boolean isStackLocked () {
    return navigationController != null && navigationController.getStack().isLocked();
  }

  protected final boolean isNavigationAnimating () {
    return navigationController != null && navigationController.isAnimating();
  }

  protected final void postNavigateBack () {
    // TODO proper way
    UI.post(this::navigateBack);
  }

  // Methods which have implementation in NavigationController

  public boolean navigateTo (ViewController<?> c) {
    return !isStackLocked() && navigationController != null && navigationController.navigateTo(c);
  }

  public boolean isAttachedToNavigationController () {
    return (flags & FLAG_ATTACHED_TO_NAVIGATION) != 0;
  }

  public boolean navigateBack () {
    return navigationController != null && navigationController.navigateBack();
  }

  protected void setController (ViewController<?> controller) {
    if (navigationController != null) {
      navigationController.setController(controller);
    }
  }

  protected void setControllerAnimated (ViewController<?> controller, boolean asForward, boolean saveFirst) {
    if (navigationController != null) {
      navigationController.setControllerAnimated(controller, asForward, saveFirst);
    }
  }

  public final void runOnUiThreadOptional (Runnable runnable) {
    runOnUiThreadOptional(runnable, null, 0);
  }

  public final void runOnUiThreadOptional (Runnable runnable, @Nullable FutureBool condition) {
    runOnUiThreadOptional(runnable, condition, 0);
  }

  public final void runOnUiThreadOptional (Runnable runnable, @Nullable FutureBool condition, long delay) {
    if (runnable == null)
      return;
    Runnable act = () -> {
      if (!isDestroyed() && (condition == null || condition.getBoolValue())) {
        runnable.run();
      }
    };
    if (delay > 0) {
      runOnUiThread(act, delay);
    } else {
      runOnUiThread(act);
    }
  }

  protected final void runOnUiThread (@NonNull Runnable runnable) {
    UI.post(runnable);
  }

  protected final void removeCallbacks (@NonNull Runnable runnable) {
    UI.removePendingRunnable(runnable);
  }

  protected final void executeOnUiThread (@NonNull Runnable runnable) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
      runnable.run();
    } else {
      runOnUiThread(runnable);
    }
  }

  protected final void executeOnUiThreadOptional (@NonNull Runnable runnable) {
    if (UI.inUiThread()) {
      if (!isDestroyed()) {
        runnable.run();
      }
    } else {
      runOnUiThreadOptional(runnable);
    }
  }

  protected final void runOnUiThread (@NonNull Runnable runnable, long delay) {
    UI.post(runnable, delay);
  }

  protected final void runOnBackgroundThread (@NonNull Runnable runnable) {
    Background.instance().post(runnable);
  }

  /*protected void setController (Class<? extends ViewController> rawController) {
    if ((flags & FLAG_ATTACHED_TO_NAVIGATION) != 0) {
      navigationController.setController(rawController);
    }
  }

  protected void setControllerAnimated (Class<? extends ViewController> rawController, boolean asForward, boolean saveFirst) {
    if ((flags & FLAG_ATTACHED_TO_NAVIGATION) != 0) {
      navigationController.setControllerAnimated(rawController, asForward, saveFirst);
    }
  }

  protected void setControllerAnimated (Class<? extends ViewController> rawController, Object args, boolean asForward, boolean saveFirst) {
    final NavigationController navigation = this.navigationController;
    if (navigation != null) { // Because we use this method only from background thread
      navigation.setControllerAnimated(rawController, args, asForward, saveFirst);
    }
  }*/

  public final void openSelectMode (int initialCount) {
    if (headerView != null) {
      headerView.openSelectMode(initialCount, true);
    }
  }

  public final void closeSelectMode () {
    if (headerView != null) {
      headerView.closeSelectMode();
    }
  }

  protected void onEnterSelectMode () {

  }

  public void onLeaveSelectMode () {

  }

  private View cachedLockFocusView;

  @CallSuper
  protected void onEnterSearchMode () {
    String text = getSearchStartQuery();
    clearSearchInput(text == null ? "" : text, true);
  }

  protected void onLeaveSearchMode () {

  }

  @CallSuper
  protected void updateSearchMode (boolean inSearch, boolean needUpdateKeyboard) {
    if (inSearch) {
      cachedLockFocusView = lockFocusView;
      lockFocusView = searchHeaderView.editView();
      if (needUpdateKeyboard) {
        Keyboard.show(searchHeaderView.editView());
      }
    } else {
      lockFocusView = cachedLockFocusView;
      if (needUpdateKeyboard) {
        Keyboard.hide(searchHeaderView.editView());
      }
      cachedLockFocusView = null;
    }
  }

  @CallSuper
  @Deprecated
  protected void updateSearchMode (boolean inSearch) {
    updateSearchMode(inSearch, true);
  }

  protected View getCustomFocusView () {
    return null;
  }

  protected final void updateCustomMode (boolean inCustom) {
    if (inCustom) {
      cachedLockFocusView = lockFocusView;
      lockFocusView = getCustomFocusView();
      if (lockFocusView == null) {
        Keyboard.hide(cachedLockFocusView);
      } else {
        Keyboard.show(lockFocusView);
      }
    } else {
      View oldFocusView = lockFocusView;
      lockFocusView = cachedLockFocusView;
      cachedLockFocusView = null;
      if (oldFocusView != null) {
        Keyboard.hide(oldFocusView);
      }
    }
  }

  protected final void openCustomMode () {
    if (headerView != null) {
      headerView.openCustomMode();
    }
  }

  protected final void closeCustomMode () {
    if (headerView != null) {
      headerView.closeCustomMode();
    }
  }

  protected final void openSearchMode () {
    if (headerView != null) {
      headerView.openSearchMode();
    }
  }

  protected boolean launchCustomHeaderTransformAnimator (boolean open, int transformMode, Animator.AnimatorListener listener) {
    return false;
  }

  protected void startHeaderTransformAnimator (final ValueAnimator animator, int mode, boolean open) {
    animator.start();
  }

  protected String getSearchStartQuery () {
    return null;
  }

  private float searchTransformFactor;

  protected float getSearchTransformFactor () {
    return searchTransformFactor;
  }

  protected final void setSearchTransformFactor (float factor, boolean isOpening) {
    if (this.searchTransformFactor != factor) {
      this.searchTransformFactor = factor;
      applySearchTransformFactor(factor, isOpening);
    }
  }

  protected Interpolator getSearchTransformInterpolator () {
    return AnimatorUtils.DECELERATE_INTERPOLATOR;
  }

  protected long getSearchTransformDuration () {
    return 200l;
  }

  @CallSuper
  protected void applySearchTransformFactor (float factor, boolean isOpening) {
    // override
  }

  /** TGx101: what goes on beside the screen, to the edge of a phone lying on its side.
   *  @param seam where the strip meets the screen */
  public void tgx101DrawSide (android.graphics.Canvas c, boolean left, int seam) { }

  public @ColorId int getRootColorId () {
    return ColorId.filling;
  }

  protected final void closeSearchMode (Runnable after) {
    if (headerView != null) {
      headerView.closeSearchMode(true, after);
    }
  }

  protected View getCustomModeHeaderView (HeaderView headerView) {
    return null;
  }

  protected final View getTransformHeaderView (HeaderView headerView) {
    if ((flags & FLAG_IN_SELECT_MODE) != 0) {
      // TGx101 (user 2026-12-29 «возвращаюсь, и верхняя шапка пустая»): a screen that keeps its own header while selecting
      // keeps it on the way back to it as well — the counter, which it never fills, stood there instead
      return disableHeaderTransformation() ? getCustomHeaderCell() : getCounterHeaderView(headerView);
    }
    if ((flags & FLAG_IN_SEARCH_MODE) != 0) {
      return getSearchHeaderView(headerView).view();
    }
    if ((flags & FLAG_IN_CUSTOM_MODE) != 0) {
      return getCustomModeHeaderView(headerView);
    }
    return null;
  }

  public boolean disableHeaderTransformation () {
    return false;
  }

  // Async controller opening

  private Runnable scheduledAnimation;
  private ArrayList<Runnable> animationReadyListeners;

  /** TGx101: a screen with its own ground under the see-through status bar — true for dark icons, false for light; null: the theme's */
  public @Nullable Boolean tgx101LightStatusBar () {
    return null;
  }

  public boolean needAsynchronousAnimation () {
    return false;
  }

  public long getAsynchronousAnimationTimeout (boolean fastAnimation) {
    return fastAnimation ? 2000l : 500l;
  }

  public final void scheduleAnimation (final @NonNull Runnable scheduledAnimation, final long timeout) {
    this.scheduledAnimation = scheduledAnimation;
    if (timeout >= 0) {
      tdlib.ui().postDelayed(scheduledAnimation, timeout);
    }
  }

  protected final void resetScheduledAnimation () {
    this.scheduledAnimation = null;
  }

  public final void postOnAnimationReady (Runnable runnable) {
    if (animationReadyListeners == null) {
      animationReadyListeners = new ArrayList<>();
    }
    animationReadyListeners.add(runnable);
  }

  final void executeAnimationReadyListeners () {
    if (animationReadyListeners != null) {
      for (Runnable runnable : animationReadyListeners) {
        runnable.run();
      }
      animationReadyListeners.clear();
    }
  }

  public final Runnable getScheduledAnimation () {
    return scheduledAnimation;
  }

  private ArrayList<Runnable> animationExecuteListeners;

  public final void postOnAnimationExecute (Runnable runnable) {
    if (animationExecuteListeners == null) {
      animationExecuteListeners = new ArrayList<>();
    }
    animationExecuteListeners.add(runnable);
  }

  public final void executeScheduledAnimation () {
    if (scheduledAnimation != null) {
      scheduledAnimation.run();
      scheduledAnimation = null;
    }
    if (animationExecuteListeners != null) {
      for (Runnable runnable : animationExecuteListeners) {
        runnable.run();
      }
      animationExecuteListeners.clear();
    }
  }

  // Other

  public final void setLockFocusView (View view) {
    setLockFocusView(view, true);
  }

  public View getLockFocusView () {
    return lockFocusView;
  }

  public final boolean needAlwaysShowKeyboardOnFocusView () {
    return BitwiseUtils.hasFlag(flags, FLAG_LOCK_ALWAYS);
  }

  public void setLockFocusView (View view, boolean showAlways) {
    if ((flags & FLAG_IN_SEARCH_MODE) != 0 || (flags & FLAG_IN_CUSTOM_MODE) != 0) {
      this.cachedLockFocusView = view;
    } else {
      this.lockFocusView = view;
    }
    setFlags(BitwiseUtils.setFlag(flags, FLAG_LOCK_ALWAYS, showAlways));
  }

  @CallSuper
  public void setArguments (T args) {
    this.args = args;
  }

  public final @Nullable T getArguments () {
    return args;
  }

  public final @NonNull T getArgumentsStrict () {
    if (args == null) {
      throw new NullPointerException(toString() + " (" + getClass().getSimpleName() + ") arguments are null");
    }
    return args;
  }

  protected int getBackButton () {
    return BackHeaderButton.TYPE_NONE;
  }

  /*protected final int getBackButtonColor () {
    return Theme.headerBackColor();
  }

  protected final @ColorId int getBackButtonColorId () {
    return getHeaderIconColorId(); // ColorId.headerIcon;
  }*/

  protected @DrawableRes int getBackButtonResource () {
    return ThemeDeprecated.headerSelector();
  }

  protected @IdRes int getMenuId () {
    return 0;
  }

  protected boolean allowMenuReuse () {
    return true;
  }

  protected @IdRes int getSelectMenuId () {
    return 0;
  }

  protected @IdRes int getSearchMenuId () {
    return 0;
  }

  protected boolean useLightSearchHeader () {
    return false;
  }

  protected int getSearchBackButton () {
    return BackHeaderButton.TYPE_BACK;
  }

  protected int getSearchHeaderColorId () {
    return useGraySearchHeader() ? ColorId.filling : getHeaderColorId();
  }

  protected @ColorId int getSearchHeaderIconColorId () {
    return useGraySearchHeader() ? ColorId.icon : getHeaderIconColorId();
  }

  protected int getSearchTextColorId () {
    return useGraySearchHeader() ? ColorId.text : getHeaderTextColorId();
  }

  protected int getSearchBackButtonResource () {
    return getBackButtonResource();
  }

  protected @StringRes int getSearchHint () {
    return R.string.Search;
  }

  /** TGx101 (user 2026-11-29): with «Закреп в цвет шапки» selecting keeps the header's colours, on the screens that say so */
  protected boolean tgx101SelectInHeaderColor () {
    return false;
  }

  protected int getSelectHeaderColorId () {
    return tgx101SelectInHeaderColor() ? ColorId.headerBackground : ColorId.headerLightBackground;
  }

  protected @ColorId int getSelectTextColorId () {
    return tgx101SelectInHeaderColor() ? ColorId.headerText : ColorId.headerLightText;
  }

  protected void updateCustomButtonColorFactor (View view, int menuId, float colorFactor) {
    // override
  }

  protected void updateCustomMenu (int menuId, LinearLayout menu) {
    // override
  }

  // DEPRECATED

  protected final int getSelectHeaderIconColor () {
    int custom = tgx101HeaderTextColor();
    return custom != 0 ? custom : Theme.getColor(getSelectHeaderIconColorId());
  }

  protected int getHeaderIconColor () {
    return Theme.getColor(getHeaderIconColorId());
  }

  protected final int getSearchHeaderIconColor () {
    return Theme.getColor(getSearchHeaderIconColorId());
  }

  protected final int getSearchTextColor () {
    return Theme.getColor(getSearchTextColorId());
  }

  protected final int getSelectHeaderColor () {
    int custom = tgx101HeaderColor();
    return custom != 0 ? custom : Theme.getColor(getSelectHeaderColorId());
  }

  protected final int getSearchHeaderColor () {
    return Theme.getColor(getSearchHeaderColorId());
  }

  protected final int getHeaderColor () {
    int custom = tgx101HeaderColor();
    return custom != 0 ? custom : Theme.getColor(getHeaderColorId());
  }

  protected final int getHeaderTextColor () {
    int custom = tgx101HeaderTextColor();
    return custom != 0 ? custom : Theme.getColor(getHeaderTextColorId());
  }

  /** TGx101: a screen with colours of its own («Газета»'s reading colours) paints the header with them; 0 — the theme's */
  protected int tgx101HeaderColor () {
    return 0;
  }

  protected int tgx101HeaderTextColor () {
    return 0;
  }

  // FUTURE

  protected @ColorId int getHeaderIconColorId () {
    return ColorId.headerIcon;
  }

  protected @ColorId int getSelectHeaderIconColorId () {
    return tgx101SelectInHeaderColor() ? ColorId.headerIcon : ColorId.headerLightIcon;
  }

  /*protected int getSelectStatusBarColor () {
    return HeaderView.computeStatusBarColor(Theme.getColor(getSelectHeaderColorId()));
  }*/

  protected int getSelectBackButtonResource () {
    return getBackButtonResource();
  }

  protected boolean useHeaderTranslation () {
    return true;
  }

  /** TGx101 (approved mockup «Шапка: вариант В», test builds first — user 2026-10-19): 0 — the header is solid as usual,
   *  1 — it has dissolved into a veil that is dark at the top and see-through at the bottom (the content scrolls under it) */
  public float tgx101HeaderVeil () {
    return 0f;
  }

  /** TGx101 (approved mockup «Шапка как одно целое», 1): the screen continues the header with rows of its own — no shadow */
  public boolean tgx101HeaderShadowHidden () {
    return false;
  }

  protected boolean forceFadeMode () {
    return false;
  }

  /** TGx101 (user 2026-10-17 «переход во все заметки — плавно, без остаточного предыдущего экрана»): with the fade
   *  mode, the screen below fades out first and this one fades in after it, growing a little — they never overlap */
  public boolean tgx101FadeThrough () {
    return false;
  }

  /** TGx101 (user 2026-10-17): this screen is left by a swipe to either side — right to left, the screen below comes in
   *  from the right. Only where {@link #tgx101CanSlideBackReverseFrom} lets it start */
  public boolean tgx101SlideBackBothWays () {
    return false;
  }

  /** TGx101: the usual swipe «back» (left to right) — off where the user chose «right to left» only */
  public boolean tgx101SlideBackForward () {
    return true;
  }

  /** TGx101: what closes a popup screen by a swipe down: a flick this fast over this distance, or letting go past this share of the height */
  /** How far down a popup screen must be pulled before it starts to follow the finger, 0: the usual touch slop */
  public float tgx101PopupStartDp () {
    return 0f;
  }

  public float tgx101PopupCloseFlingDp () {
    return 1000f;
  }

  public float tgx101PopupCloseDistanceDp () {
    return 72f;
  }

  public float tgx101PopupDropFactor () {
    return Size.NAVIGATION_DROP_FACTOR;
  }

  /** TGx101: the system's back gesture is this screen's own for now (one step inside it): no preview of the screen below, {@link #performOnBackPressed} when it ends */
  public boolean tgx101TakesSystemBack () {
    return false;
  }

  /** TGx101: a back swipe here may go to the right at an angle (up to ~35°), not only straight */
  public boolean tgx101LenientBackSwipe () {
    return false;
  }

  public boolean tgx101CanSlideBackReverseFrom (NavigationController navigationController, float x, float y) {
    return canSlideBackFrom(navigationController, x, y);
  }

  /** TGx101: a screen that comes in by a fade may still be left by the side swipe «back» (the storage's search) */
  public boolean tgx101SlideBackInFadeMode () {
    return false;
  }

  protected boolean forceFastAnimation () {
    if (forceFadeModeOnce) {
      forceFadeModeOnce = false;
      return true;
    }
    return false;
  }

  public View getCustomHeaderCell () {
    return null;
  }

  // Select mode header

  private CounterHeaderView counterHeaderView;

  protected CounterHeaderView getCounterHeaderView (HeaderView view) {
    if (counterHeaderView == null) {
      counterHeaderView = HeaderView.genCounterHeader(context(), getSelectTextColorId());
      addThemeInvalidateListener(counterHeaderView);
    }
    return counterHeaderView;
  }

  protected final void initSelectedCount (int count) {
    if (counterHeaderView != null) {
      counterHeaderView.initCounter(count, false);
    }
  }

  public final void setSelectedCount (int count) {
    if (counterHeaderView != null && counterHeaderView.setCounter(count)) {
      onSelectedCountChanged(count);
    }
  }

  protected void onSelectedCountChanged (int count) {
    // children stuff
  }

  protected final int getSelectedCount () {
    return counterHeaderView != null ? counterHeaderView.getCounter() : 0;
  }

  // Search mode header

  private SearchEditTextDelegate searchHeaderView;

  protected void modifySearchHeaderView (HeaderEditText headerEditText) {
    // called only once
  }

  protected boolean useGraySearchHeader () {
    return false;
  }

  protected SearchEditTextDelegate genSearchHeader (HeaderView headerView) {
    HeaderEditText view = useGraySearchHeader() ? headerView.genGreySearchHeader(this) : headerView.genSearchHeader(useLightSearchHeader(), this);
    return new SearchEditTextDelegate() {
      @NonNull
      @Override
      public View view () {
        return view;
      }

      @NonNull
      @Override
      public HeaderEditText editView () {
        return view;
      }
    };
  }

  protected SearchEditTextDelegate getSearchHeaderView (HeaderView headerView) {
    if (searchHeaderView == null) {
      FrameLayoutFix.LayoutParams params;

      params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Size.getHeaderPortraitSize());

      if (Lang.rtl()) {
        params.rightMargin = Screen.dp(68f);
        params.leftMargin = Screen.dp(49f);
      } else {
        params.leftMargin = Screen.dp(68f);
        params.rightMargin = Screen.dp(49f);
      }

      searchHeaderView = genSearchHeader(headerView);
      searchHeaderView.editView().addTextChangedListener(new TextWatcher() {
        @Override
        public void beforeTextChanged (CharSequence s, int start, int count, int after) {

        }

        @Override
        public void onTextChanged (CharSequence s, int start, int before, int count) {
          if (inSearchMode()) {
            String input = s.toString();
            updateClearSearchButton(input.length() > 0, true);
            if (!lastSearchInput.equals(input)) {
              lastSearchInput = input;
              onSearchInputChanged(input);
            }
          }
        }

        @Override
        public void afterTextChanged (Editable s) {

        }
      });
      searchHeaderView.editView().setHint(Lang.getString(bindLocaleChanger(getSearchHint(), searchHeaderView.editView(), true, false)));
      searchHeaderView.view().setLayoutParams(params);

      modifySearchHeaderView(searchHeaderView.editView());
    }
    return searchHeaderView;
  }

  protected void setSearchInput (String text) {
    clearSearchInput(text, false);
  }

  public final String getLastSearchInput () {
    return lastSearchInput;
  }

  private String lastSearchInput = "";

  public void clearSearchInput () {
    clearSearchInput("", false);
  }

  private void clearSearchInput (String text, boolean reset) {
    if (searchHeaderView != null) {
      if (reset) {
        lastSearchInput = text;
      }
      searchHeaderView.editView().setText(text);
      if (!text.isEmpty()) {
        searchHeaderView.editView().setSelection(text.length());
      }
      updateClearSearchButton(!text.isEmpty(), false);
    }
  }

  protected final void updateClearSearchButton (boolean visible, boolean animated) {
    if (getSearchMenuId() == R.id.menu_clear && headerView != null) {
      headerView.updateMenuClear(R.id.menu_clear, R.id.menu_btn_clear, visible, animated);
    }
  }

  protected final void setClearButtonSearchInProgress (boolean inProgress) {
    if (getSearchMenuId() == R.id.menu_clear && headerView != null) {
      headerView.updateMenuInProgress(R.id.menu_clear, R.id.menu_btn_clear, inProgress);
    }
  }

  protected void onSearchInputChanged (String query) {
    // override in children
  }

  private float lastPlayerFactor;

  protected int extraBottomInset;
  protected int extraBottomInsetWithoutIme;

  // TGx101: a smaller bottom inset can be held back while the keyboard is only away for a window over the screen
  protected boolean tgx101HoldBottomInset (int newExtraBottomInset) {
    return false;
  }

  private int tgx101PendingInset = -1, tgx101PendingInsetWithoutIme;

  private void tgx101CheckHeldInset () {
    if (tgx101PendingInset == -1 || isDestroyed()) return;
    if (tgx101HoldBottomInset(tgx101PendingInset)) {
      UI.post(this::tgx101CheckHeldInset, 150);
      return;
    }
    int inset = tgx101PendingInset, withoutIme = tgx101PendingInsetWithoutIme;
    tgx101PendingInset = -1;
    setBottomInset(inset, withoutIme);
  }

  /** the keyboard is not for this screen: it is on its way out */
  protected boolean tgx101IgnoresBottomInset () {
    return false;
  }

  public final void setBottomInset (int extraBottomInset, int extraBottomInsetWithoutIme) {
    if (tgx101IgnoresBottomInset()) return;
    if (org.thunderdog.challegram.ui.Tgx101Sheet.tgx101KeyboardIsSheets()) extraBottomInset = Math.min(extraBottomInset, extraBottomInsetWithoutIme);
    if (extraBottomInset < this.extraBottomInset && tgx101HoldBottomInset(extraBottomInset)) {
      boolean scheduled = tgx101PendingInset != -1;
      tgx101PendingInset = extraBottomInset;
      tgx101PendingInsetWithoutIme = extraBottomInsetWithoutIme;
      if (!scheduled) UI.post(this::tgx101CheckHeldInset, 150);
      return;
    }
    tgx101PendingInset = -1;
    if (this.extraBottomInset != extraBottomInset || this.extraBottomInsetWithoutIme != extraBottomInsetWithoutIme) {
      this.extraBottomInset = extraBottomInset;
      this.extraBottomInsetWithoutIme = extraBottomInsetWithoutIme;
      onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, extraBottomInset == extraBottomInsetWithoutIme);
    }
  }

  public boolean supportsBottomInset () {
    return false;
  }

  /** TGx101: the screen fades out under the system's three buttons (Tgx101NavShade); false — it has a look of its own there */
  public boolean tgx101NeedNavShade () {
    return true;
  }

  public int tgx101NavShadeColor () {
    return Theme.backgroundColor();
  }

  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    // override in children
  }

  protected final Rect systemInsets = new Rect();
  protected final Rect systemInsetsWithoutIme = new Rect();

  @CallSuper
  public void dispatchSystemInsets (View parentView, ViewGroup.MarginLayoutParams originalParams, Rect legacyInsets, Rect insets, Rect insetsWithoutIme, Rect systemInsets, Rect systemInsetsWithoutIme, boolean fitsSystemWindows) {
    this.systemInsets.set(insets);
    this.systemInsetsWithoutIme.set(insetsWithoutIme);
    // override in children
  }

  public View getViewForApplyingOffsets () {
    return null;
  }

  protected boolean shouldApplyPlayerMargin () {
    return true;
  }

  /**
   * TGx101 (user 2026-12-25: a playing track covered the search field of the settings): a screen without a list to move down
   * gets room for the player's bar at its top. Not a translation: the navigation sets the root's own back to 0 after a move
   */
  protected boolean tgx101PadUnderPlayer () {
    return false;
  }

  private int tgx101PlayerPad, tgx101PlayerPadApplied;

  private void tgx101ApplyPlayerPad () {
    if (contentView == null || tgx101PlayerPadApplied == tgx101PlayerPad) return;
    contentView.setPadding(contentView.getPaddingLeft(), contentView.getPaddingTop() - tgx101PlayerPadApplied + tgx101PlayerPad, contentView.getPaddingRight(), contentView.getPaddingBottom());
    tgx101PlayerPadApplied = tgx101PlayerPad;
  }

  protected boolean applyPlayerOffset (float factor, float top) {
    if (tgx101PadUnderPlayer()) {
      tgx101PlayerPad = (int) top;
      tgx101ApplyPlayerPad();
      boolean changed = lastPlayerFactor != factor;
      lastPlayerFactor = factor;
      return changed;
    }
    if (lastPlayerFactor == factor) {
      return false;
    }

    View view = getViewForApplyingOffsets();

    if (view == null) {
      lastPlayerFactor = factor;
      return false;
    }

    view.setTranslationY(top);

    if (shouldApplyPlayerMargin()) {
      if (factor == 1f) {
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        if (params.bottomMargin != (int) top) {
          params.bottomMargin = (int) top;
          view.setLayoutParams(params);
        }
      } else if (lastPlayerFactor == 1f) {
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        if (params.bottomMargin != 0) {
          params.bottomMargin = 0;
          view.setLayoutParams(params);
        }
      }
    }

    lastPlayerFactor = factor;

    return true;
  }

  public final void drawTransform (Canvas c, int width, int height) {
    if (!transformFullyApplied && transformFactor > 0f) {
      drawTransform(c, transformFactor, width, height);
    }
  }

  protected void drawTransform (Canvas c, float transformFactor, int width, int height) {
    // override
  }

  /** TGx101: a collapsing header's own factor (1 — open, 0 — collapsed), told by ComplexRecyclerView on every scroll step */
  public void tgx101OnScrollCollapse (float scrollFactor) { }

  protected void applyTransformChanges () { }
  protected void clearTransformChanges () { }
  protected void applyStaticTransform (float factor) { }
  protected void applyHeaderMenuTransform (LinearLayout menu, float factor) { }

  private float transformFactor;
  private boolean transformFullyApplied;

  protected final boolean isTransformed () {
    return transformFullyApplied;
  }

  protected final boolean isTransforming () {
    return transformFactor != 0f && !transformFullyApplied;
  }

  /** TGx101: the header is changing by itself, screens must wait; the profile's stays halfway where the scroll has stopped */
  protected boolean tgx101HeaderAnimating () {
    return isTransforming();
  }

  protected final float getTransformFactor () {
    return transformFactor;
  }

  protected final void setTransformFactor (float factor) {
    if (this.transformFactor != factor) {
      this.transformFactor = factor;
      applyStaticTransform(factor);
      setTransformFullyApplied(factor == 1f);
      if (headerView != null) {
        headerView.invalidate();
      }
    }
  }

  private void setTransformFullyApplied (boolean isApplied) {
    if (this.transformFullyApplied != isApplied) {
      this.transformFullyApplied = isApplied;
      if (isApplied) {
        applyTransformChanges();
      } else {
        clearTransformChanges();
      }
    }
  }

  public void updateSetting (int setting, int value) {
    // Must be implemented in ViewControllers
  }

  public final void setShareCustomHeaderView (boolean share) {
    setFlags(BitwiseUtils.setFlag(flags, FLAG_SHARE_CUSTOM_HEADER, share));
  }

  protected final boolean shareCustomHeaderView () {
    return (flags & FLAG_SHARE_CUSTOM_HEADER) != 0 && !tgx101HeaderTransformed() && (transformFactor == 0f || allowTransformedHeaderSharing());
  }

  protected boolean allowTransformedHeaderSharing () {
    return false;
  }

  protected int getHeaderHeight () {
    return Size.getHeaderPortraitSize();
  }

  protected int getMaximumHeaderHeight () {
    return getHeaderHeight();
  }

  protected int getCustomHeaderHeight () {
    return Size.getHeaderPortraitSize();
  }

  protected int getTransformHeaderHeight () {
    return Size.getHeaderPortraitSize();
  }

  protected int getCustomFloatingButtonId () {
    return getFloatingButtonId();
  }

  protected @ColorId int getHeaderColorId () {
    return ColorId.headerBackground;
  }

  @Deprecated
  protected int getStatusBarColor () {
    return HeaderView.defaultStatusColor();
  }

  protected int getHeaderTextColorId () {
    return ColorId.headerText;
  }

  protected final int getNewStatusBarColor () {
    return HeaderView.DEFAULT_STATUS_COLOR;
  }

  protected int getFloatingButtonId () {
    return 0;
  }

  protected void onFloatingButtonPressed () {

  }

  protected boolean useDropShadow () {
    return true;
  }

  protected boolean useDropPlayer () {
    return true;
  }

  protected boolean usePopupMode () {
    return false;
  }

  protected boolean useBigHeaderButtons () {
    return usePopupMode();
  }

  protected int getPopupRestoreColor () {
    return 0;
  }

  protected long getStartDelay (boolean forward) {
    return 0l;
  }

  protected void applyCustomHeaderAnimations (float factor) {

  }

  public void setSwipeNavigationEnabled (boolean enabled) {
    setFlags(BitwiseUtils.setFlag(flags, FLAG_SWIPE_DISABLED, !enabled));
  }

  /** TGx101: false — the side menu doesn't follow a swipe here (its ☰ button still opens it) */
  public boolean tgx101DrawerBySwipe () {
    return true;
  }

  protected boolean swipeNavigationEnabled () {
    return (flags & FLAG_SWIPE_DISABLED) == 0;
  }

  public final boolean inTransformMode () {
    return (flags & FLAG_IN_SEARCH_MODE) != 0 || (flags & FLAG_IN_SELECT_MODE) != 0 || (flags & FLAG_IN_CUSTOM_MODE) != 0;
  }

  public final boolean inCustomMode () {
    return (flags & FLAG_IN_CUSTOM_MODE) != 0;
  }

  protected final void enterCustomMode () {
    setFlags(flags | FLAG_IN_CUSTOM_MODE);
  }

  protected final void leaveCustomMode () {
    setFlags(flags & (~FLAG_IN_CUSTOM_MODE));
  }

  public final boolean inSearchMode () {
    return (flags & FLAG_IN_SEARCH_MODE) != 0;
  }

  /** TGx101 (user 2026-12-31): the search is a bubble over the header, and the header stays as it is */
  public boolean tgx101SearchInBubble () {
    return false;
  }

  public final boolean tgx101SearchInHeader () {
    return inSearchMode() && !tgx101SearchInBubble();
  }

  /** the header shows something else than the screen's own */
  public final boolean tgx101HeaderTransformed () {
    return inTransformMode() && !(inSearchMode() && tgx101SearchInBubble());
  }

  protected void tgx101ShowSearchBubble (boolean animated) { }

  protected void tgx101HideSearchBubble (boolean animated) { }

  public boolean onBeforeLeaveSearchMode () {
    return true;
  }

  protected boolean needHideKeyboardOnTouchBackButton () {
    return true;
  }

  protected final void enterSearchMode () {
    setFlags(flags | FLAG_IN_SEARCH_MODE);
  }

  protected void onAfterLeaveSearchMode () { }

  protected final void leaveSearchMode () {
    setFlags(flags & (~FLAG_IN_SEARCH_MODE));
    onAfterLeaveSearchMode();
    setSearchTransformFactor(0f, false);
  }

  public final void preventLeavingSearchMode () {
    setFlags(flags | FLAG_PREVENT_LEAVING_SEARCH_MODE);
  }

  public final boolean inSelectMode () {
    return BitwiseUtils.hasFlag(flags, FLAG_IN_SELECT_MODE);
  }

  private boolean setFlags (int flags) {
    if (this.flags != flags) {
      int oldFlags = this.flags;
      this.flags = flags;
      int changedFlags = oldFlags ^ flags;
      if (BitwiseUtils.hasFlag(changedFlags,
        FLAG_IN_SELECT_MODE |
          FLAG_IN_SEARCH_MODE |
          FLAG_IN_CUSTOM_MODE
      )) {
        context.notifyBackPressAvailabilityChanged();
      }
      return true;
    }
    return false;
  }

  protected final void enterSelectMode () {
    setFlags(flags | FLAG_IN_SELECT_MODE);
  }

  protected final void leaveSelectMode () {
    setFlags(flags & (~FLAG_IN_SELECT_MODE));
  }

  public final void leaveTransformMode () {
    int flags = this.flags;
    flags &= ~FLAG_IN_SELECT_MODE;
    flags &= ~FLAG_IN_SEARCH_MODE;
    flags &= ~FLAG_IN_CUSTOM_MODE;
    setFlags(flags);
  }

  protected boolean useDrawer () {
    return false;
  }

  // Header utils

  public final void showMore (int[] ids, String[] titles) {
    showMore(ids, titles, null, 0);
  }

  public final void showMore (int[] ids, String[] titles, int buttonIndex) {
    showMore(ids, titles, null, buttonIndex, false);
  }

  public final void showMore (int[] ids, String[] titles, int buttonIndex, boolean isLayered) {
    showMore(ids, titles, null, buttonIndex, isLayered);
  }

  public final void showMore (int[] ids, String[] titles, int[] icons) {
    showMore(ids, titles, icons, 0);
  }

  public final void showMore (int[] ids, String[] titles, int[] icons, int buttonIndex) {
    showMore(ids, titles, icons, buttonIndex, false);
  }

  public final void showMore (int[] ids, String[] titles, int[] icons, int buttonIndex, boolean isLayered) {
    if (isStackLocked() || context.isNavigationBusy()) {
      return;
    }
    if (headerView != null) {
      headerView.showMore(ids, titles, icons, buttonIndex, isLayered, this);
    }
  }

  // Permissions alerts

  @UiThread
  public final void processDeepLinkInfo (TdApi.DeepLinkInfo info) {
    if (info.needUpdateApplication) {
      openUpdateAlert(Td.isEmpty(info.text) ? null : TD.toDisplayCharSequence(info.text));
    } else {
      openAlert(R.string.AppName, TD.toDisplayCharSequence(info.text));
    }
  }

  @UiThread
  public final void openUpdateAlert (CharSequence text) {
    openAlert(R.string.AppUpdateRequiredTitle, text, Lang.getString(R.string.AppUpdateOk), (dialog, which) -> Intents.openSelfGooglePlay(), 0);
  }

  public final AlertDialog showAlert (AlertDialog.Builder b) {
    return modifyAlert(context.showAlert(b), 0);
  }

  public void openFeatureUnavailable (int stringRes) {
    AtomicReference<AlertDialog> atomicDialog = new AtomicReference<>();
    atomicDialog.set(openAlert(R.string.FeatureUnavailableSorry, Strings.buildMarkdown(this, Lang.getString(stringRes), (view, span, clickedText) -> {
      AlertDialog finalDialog = atomicDialog.get();
      if (finalDialog != null) {
        try {
          finalDialog.dismiss();
        } catch (Throwable ignored) { }
      }
      return false;
    })));
  }

  public AlertDialog openAlert (@StringRes int title, CharSequence message) {
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    b.setTitle(Lang.getString(title));
    b.setMessage(message);
    b.setPositiveButton(Lang.getOK(), (dialog, which) -> dialog.dismiss());
    return showAlert(b);
  }

  public void openAlert (@StringRes int title, CharSequence message, DialogInterface.OnClickListener okListener) {
    openAlert(title, message, okListener, true);
  }

  public void openAlert (@StringRes int title, CharSequence message, DialogInterface.OnClickListener okListener, boolean needCancel) {
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    b.setTitle(Lang.getString(title));
    b.setMessage(message);
    b.setPositiveButton(Lang.getOK(), okListener);
    if (needCancel) {
      b.setNegativeButton(Lang.getString(R.string.Cancel), (dialog, which) -> dialog.dismiss());
    } else {
      b.setCancelable(false);
    }
    showAlert(b);
  }

  public void openAlert (@StringRes int title, @StringRes int message) {
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    b.setTitle(Lang.getString(title));
    b.setMessage(Lang.getString(message));
    b.setPositiveButton(Lang.getOK(), (dialog, which) -> dialog.dismiss());
    showAlert(b);
  }

  public void openAlert (@StringRes int title, @StringRes int message, DialogInterface.OnClickListener okListener) {
    openAlert(title, message, Lang.getOK(), okListener);
  }

  public void openAlert (@StringRes int title, @StringRes int message, CharSequence positiveButton, DialogInterface.OnClickListener okListener) {
    openAlert(title, Lang.getString(message), positiveButton, okListener, 0);
  }

  public static final int ALERT_NO_CANCEL = 1;
  public static final int ALERT_NO_CANCELABLE = 1 << 1;
  public static final int ALERT_HAS_LINKS = 1 << 2;

  public AlertDialog openAlert (@StringRes int title, CharSequence message, CharSequence positiveButton, DialogInterface.OnClickListener okListener, int flags) {
    return openAlert(title, message, positiveButton, okListener, (dialog, which) -> dialog.dismiss(), flags);
  }

  public interface InputAlertCallback {
    boolean onAcceptInput (MaterialEditTextGroup inputView, String result);
  }

  public MaterialEditTextGroup openInputAlert (CharSequence title, CharSequence placeholder, @StringRes int doneRes, @StringRes int cancelRes, @Nullable CharSequence value, InputAlertCallback callback, boolean hideKeyboard) {
    return openInputAlert(title, placeholder, doneRes, cancelRes, value, null, callback, hideKeyboard, null, null);
  }

  public MaterialEditTextGroup openInputAlert (CharSequence title, CharSequence placeholder, @StringRes int doneRes, @StringRes int cancelRes, @Nullable CharSequence value, @Nullable String defaultValue, InputAlertCallback callback, boolean hideKeyboard, RunnableData<ViewGroup> layoutOverride, ThemeDelegate forcedTheme) {
    final MaterialEditTextGroup inputView = new MaterialEditTextGroup(context, tdlib);
    inputView.setHint(placeholder);
    inputView.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS);
    if (!StringUtils.isEmpty(value)) {
      inputView.setText(value);
      inputView.getEditText().setSelection(0, value.length());
    }
    inputView.getEditText().addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged (CharSequence s, int start, int count, int after) {

      }

      @Override
      public void onTextChanged (CharSequence s, int start, int before, int count) {
        inputView.setInErrorState(false);
      }

      @Override
      public void afterTextChanged (Editable s) {

      }
    });

    LinearLayout ll = new LinearLayout(context) {
      private boolean first;
      @Override
      protected void onLayout (boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (first && getMeasuredWidth() > 0 && getMeasuredHeight() > 0) {
          first = false;
          Keyboard.show(inputView.getEditText());
        }
      }
    };
    ll.setOrientation(LinearLayout.VERTICAL);
    ll.setGravity(Gravity.CENTER_HORIZONTAL);
    int pad = Screen.dp(16f);
    ll.setPadding(pad, pad, pad, pad);

    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL);
    ll.addView(inputView, params);
    if (layoutOverride != null) {
      layoutOverride.runWithData(ll);
    }

    AlertDialog.Builder alert = new AlertDialog.Builder(context, Theme.dialogTheme())
      .setTitle(title)
      .setView(ll)
      .setPositiveButton(Lang.getString(doneRes), (dialog, which) -> {
        String result = inputView.getText().toString();
        if (callback.onAcceptInput(inputView, result)) {
          if (hideKeyboard) {
            Keyboard.hide(inputView.getEditText());
          }
        } else {
          inputView.setInErrorState(true);
        }
      })
      .setNegativeButton(Lang.getString(cancelRes), (dialog, which) -> {
        if (hideKeyboard) {
          Keyboard.hide(inputView.getEditText());
        }
        dialog.dismiss();
      });
    boolean needReset = !StringUtils.isEmpty(value) && !StringUtils.isEmpty(defaultValue) && !value.equals(defaultValue);
    if (needReset) {
      alert.setNeutralButton(Lang.getString(R.string.ValueReset), (dialog, which) -> {
        if (callback.onAcceptInput(inputView, defaultValue)) {
          if (hideKeyboard) {
            Keyboard.hide(inputView.getEditText());
          }
        } else {
          inputView.setInErrorState(true);
        }
      });
    }
    alert.setCancelable(true); // TGx101: Back closes the input window (it ignored Back); a tap outside still doesn't
    AlertDialog dialog = showAlert(alert);
    dialog.setCanceledOnTouchOutside(false);
    if (dialog.getWindow() != null) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_UNCHANGED);
      } else {
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
      }
    }
    Button button = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
    if (button != null)
      button.setOnClickListener(v -> {
        String result = inputView.getText().toString();
        if (callback.onAcceptInput(inputView, result)) {
          if (hideKeyboard) {
            Keyboard.hide(inputView.getEditText());
          }
          dialog.dismiss();
        } else {
          inputView.setInErrorState(true);
        }
      });
    if (needReset) {
      button = dialog.getButton(DialogInterface.BUTTON_NEUTRAL);
      if (button != null)
        button.setOnClickListener(v -> {
          if (callback.onAcceptInput(inputView, defaultValue)) {
            if (hideKeyboard) {
              Keyboard.hide(inputView.getEditText());
            }
            dialog.dismiss();
          } else {
            inputView.setInErrorState(true);
          }
        });
    }
    return inputView;
  }

  protected final AlertDialog modifyAlert (AlertDialog dialog, int flags) {
    if (dialog == null)
      return null;
    if ((flags & ALERT_HAS_LINKS) != 0) {
      View message = dialog.findViewById(android.R.id.message);
      if (message instanceof TextView) {
        ((TextView) message).setMovementMethod(LinkMovementMethod.getInstance());
      }
    }
    return dialog;
  }

  public AlertDialog openAlert (@StringRes int title, CharSequence message, CharSequence positiveButton, DialogInterface.OnClickListener okListener, DialogInterface.OnClickListener cancelListener, int flags) {
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    b.setTitle(Lang.getString(title));
    b.setMessage(message);
    b.setPositiveButton(positiveButton, okListener);
    if ((flags & ALERT_NO_CANCEL) == 0) {
      b.setNegativeButton(Lang.getString(R.string.Cancel), cancelListener);
    }
    if ((flags & ALERT_NO_CANCELABLE) != 0) {
      b.setCancelable(false);
    }
    return modifyAlert(showAlert(b), flags);
  }

  public void openMissingPermissionAlert (@StringRes int message) {
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    b.setTitle(Lang.getString(R.string.AppName));
    b.setMessage(Lang.getString(message));
    b.setPositiveButton(Lang.getOK(), (dialog, which) -> dialog.dismiss());
    b.setNegativeButton(Lang.getString(R.string.Settings), (dialog, which) -> Intents.openPermissionSettings());
    showAlert(b);
  }

  protected final void openLiveLocationAlert (final long chatId, final RunnableInt callback) {
    SettingsWrapBuilder b = new SettingsWrapBuilder(R.id.btn_shareLiveLocation);
    b.setRawItems(new ListItem[] {
      new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_messageLive15Minutes, 0, Lang.plural(R.string.xMinutes, 15), R.id.btn_shareLiveLocation, true),
      new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_messageLive1Hour, 0, Lang.plural(R.string.xHours, 1), R.id.btn_shareLiveLocation, false),
      new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_messageLive8Hours, 0, Lang.plural(R.string.xHours, 8), R.id.btn_shareLiveLocation, false)
    });
    String text;
    if (ChatId.isUserChat(chatId)) {
      text = Lang.getString(R.string.LiveLocationAlertPrivate, tdlib.cache().userName(tdlib.chatUserId(chatId)));
    } else {
      text = Lang.getString(R.string.LiveLocationAlertGroup);
    }
    b.addHeaderItem(new ListItem(ListItem.TYPE_LIVE_LOCATION_PROMO));
    b.setAllowResize(false);
    b.addHeaderItem(text);
    b.setSaveStr(R.string.Share);
    b.setIntDelegate((id, result) -> {
      final int resId = result.get(id);
      final int time;
      if (resId == R.id.btn_messageLiveTemp) {
        time = 60;
      } else if (resId == R.id.btn_messageLive15Minutes) {
        time = 60 * 15;
      } else if (resId == R.id.btn_messageLive1Hour) {
        time = 60 * 60;
      } else if (resId == R.id.btn_messageLive8Hours) {
        time = 60 * 60 * 8;
      } else {
        return;
      }
      callback.runWithInt(time);
    });
    showSettings(b);
  }

  public void openMissingLocationPermissionAlert (boolean needBackground) {
    openMissingPermissionAlert(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && Config.REQUEST_BACKGROUND_LOCATION && needBackground ? R.string.NoLocationAccessBackground : R.string.NoLocationAccess);
  }

  public void openMissingMicrophonePermissionAlert () {
    openMissingPermissionAlert(R.string.NoMicrophoneAccess);
  }

  public void openMissingStoragePermissionAlert () {
    openMissingPermissionAlert(R.string.NoStorageAccess);
  }

  public void openMissingCameraPermissionAlert () {
    openMissingPermissionAlert(R.string.NoCameraAccess);
  }

  public void openMissingGoogleMapsAlert () {
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    b.setTitle(Lang.getString(R.string.AppName));
    b.setMessage(Lang.getString(R.string.NoGoogleMaps));
    b.setPositiveButton(Lang.getString(R.string.Install), (dialog, which) -> Intents.openGooglePlay("com.google.android.apps.maps"));
    b.setNegativeButton(Lang.getString(R.string.Cancel), (dialog, which) -> dialog.dismiss());
    showAlert(b);
  }

  private AlertDialog linkWarningDialog;
  private List<RunnableBool> linkWarningCallbacks;

  public final void openSecretLinkPreviewAlert (@Nullable RunnableBool onAcceptWarning) {
    if (onAcceptWarning != null) {
      if (this.linkWarningCallbacks == null) {
        this.linkWarningCallbacks = new ArrayList<>();
      }
      this.linkWarningCallbacks.add(onAcceptWarning);
    }
    if (linkWarningDialog != null && linkWarningDialog.isShowing()) {
      return;
    }
    RunnableBool after = isAccepted -> {
      linkWarningDialog = null;
      Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_SECRET_LINK_PREVIEWS);
      Settings.instance().setUseSecretLinkPreviews(isAccepted);
      List<RunnableBool> callbacks = linkWarningCallbacks;
      this.linkWarningCallbacks = null;
      if (callbacks != null) {
        for (RunnableBool callback : callbacks) {
          callback.runWithBool(isAccepted);
        }
      }
    };
    AlertDialog.Builder b = new AlertDialog.Builder(context(), Theme.dialogTheme());
    b.setTitle(Lang.getString(R.string.AppName));
    b.setMessage(Lang.getString(R.string.SecretLinkPreviewAlert));
    b.setPositiveButton(Lang.getString(R.string.SecretLinkPreviewEnable), (dialog, which) ->
      after.runWithBool(true)
    );
    b.setNegativeButton(Lang.getString(R.string.SecretLinkPreviewDisable), (dialog, which) ->
      after.runWithBool(false)
    );
    b.setCancelable(false);
    linkWarningDialog = showAlert(b);
  }

  public void openLinkAlert (final String url, @Nullable TdlibUi.UrlOpenParameters options) {
    tdlib.ui().openUrl(this, url, options == null ? new TdlibUi.UrlOpenParameters().requireOpenPrompt() : options.requireOpenPrompt());
  }

  public void openOkAlert (String title, CharSequence message) {
    AlertDialog.Builder b = new AlertDialog.Builder(context, Theme.dialogTheme());
    if (title != null && !title.isEmpty()) {
      b.setTitle(title);
    }
    b.setMessage(message);
    b.setPositiveButton(Lang.getOK(), (dialog, which) -> dialog.dismiss());
    showAlert(b);
  }

  // Settings delegate

  public interface SettingsIntDelegate {
    void onApplySettings (@IdRes int id, SparseIntArray result);
  }

  public interface SettingsStringDelegate {
    void onApplySettings (@IdRes int id, SparseArrayCompat<String> result);
  }

  public interface OnSettingItemClick {
    void onSettingItemClick (View view, @IdRes int settingsId, ListItem item, TextView doneButton, SettingsAdapter settingsAdapter, PopupLayout window);
  }

  public final void showSettings (final @IdRes int id, ListItem[] rawItems, final SettingsIntDelegate delegate) {
    showSettings(new SettingsWrapBuilder(id).setRawItems(rawItems).setIntDelegate(delegate));
  }

  public final void showSettings (final @IdRes int id, ListItem[] rawItems, final SettingsIntDelegate delegate, boolean allowResize) {
    showSettings(new SettingsWrapBuilder(id).setRawItems(rawItems).setIntDelegate(delegate).setAllowResize(allowResize));
  }

  // TGx101 (user 11.10 18:36): buttons of the option windows — a bit smaller than the old 42 dp pills, the corner of
  // the input capsule and menus (18 dp on a ~48 dp capsule ≈ 14 dp on 40 dp), even gaps from the card edges
  /** the footer's button nearest to {@code x} (the footer's own coordinates), null — none */
  @Nullable
  private static View tgx101NearestButton (ViewGroup footer, float x) {
    int[] own = new int[2], at = new int[2];
    footer.getLocationInWindow(own);
    View best = null;
    float bestD = Float.MAX_VALUE;
    java.util.ArrayDeque<View> queue = new java.util.ArrayDeque<>();
    queue.add(footer);
    while (!queue.isEmpty()) {
      View v = queue.poll();
      if (v instanceof ViewGroup) {
        for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) queue.add(((ViewGroup) v).getChildAt(i));
      }
      if (v == footer || !(v instanceof TextView) || !v.isClickable() || v.getVisibility() != View.VISIBLE || !v.isEnabled()) continue;
      v.getLocationInWindow(at);
      float left = at[0] - own[0], right = left + v.getWidth();
      float d = x < left ? left - x : x > right ? x - right : 0;
      if (d < bestD) { bestD = d; best = v; }
    }
    return bestD <= Screen.dp(48f) ? best : null;
  }

  private static final float TGX101_BUTTON_HEIGHT = 40f, TGX101_BUTTON_RADIUS = 14f, TGX101_BUTTON_SIDE = 16f,
    TGX101_BUTTON_TOP = 12f, TGX101_BUTTON_BOTTOM = 16f, TGX101_BUTTON_BETWEEN = 10f;

  private static boolean tgx101LeftHand () {
    return org.thunderdog.challegram.unsorted.Settings.instance().isTgx101MessageMenuLeftHand();
  }

  /** TGx101 (2027-01-02, «Profile photo next to a reaction»): an explanation counts as two lines; a longer one hid the last choice */
  private int tgx101InfoExtra (List<ListItem> items, int width) {
    int extra = 0;
    for (ListItem item : items) {
      if (item.getViewType() != ListItem.TYPE_INFO) continue;
      org.thunderdog.challegram.widget.CustomTextView view = new org.thunderdog.challegram.widget.CustomTextView(context, tdlib);
      view.setPadding(Screen.dp(16f), Screen.dp(12f), Screen.dp(16f), Screen.dp(12f)); // as in SettingHolder
      view.setText(item.getString(), null, item.getHighlight(), false);
      view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
      extra += view.getMeasuredHeight() - SettingHolder.measureHeightForType(ListItem.TYPE_INFO);
      view.performDestroy();
    }
    return extra;
  }

  private static int tgx101FooterHeight () {
    return OptionsLayout.TGX101_CARD ? Screen.dp(TGX101_BUTTON_TOP + TGX101_BUTTON_HEIGHT + TGX101_BUTTON_BOTTOM) : Screen.dp(56f);
  }

  private static class SettingsWrapLayout extends FrameLayoutFix implements RootFrameLayout.MarginModifier {
    public SettingsWrapLayout (@NonNull Context context) {
      super(context);
    }

    /** the title and the question of a card in a menu's place, over its rows; and the menu's width */
    private @Nullable View tgx101Head;
    private int tgx101Width;

    /** the card's own height (rows and buttons) when it stands in the middle of the screen, else null */
    @Nullable me.vkryl.core.lambda.FutureInt tgx101CenterHeight;

    @Override
    public boolean tgx101MarginsWithoutInsets () {
      return OptionsLayout.TGX101_CARD;
    }

    @Override
    public void onApplyMarginInsets (View child, LayoutParams params, Rect legacyInsets, Rect insets, Rect insetsWithoutIme) {
      if (OptionsLayout.TGX101_CARD && tgx101CenterHeight != null) {
        // TGx101 (as the reference, 2026-11-23): narrow, in the middle of the screen
        // as wide as the reference's (~86 % of the phone, 360 dp at most): at 320 «Уведомление всем участникам» was cut
        int width = tgx101Width > 0 ? tgx101Width : Math.min(Screen.dp(360f), Screen.currentWidth() - Screen.dp(40f));
        int side = Math.max(tgx101Width > 0 ? 0 : Screen.dp(20f), (Screen.currentWidth() - width) / 2);
        int h = tgx101CenterHeight.getIntValue();
        int bottom = Math.max(insetsWithoutIme.bottom + Screen.dp(24f), (Screen.currentHeight() - h) / 2);
        // the card's top too: a long list is held to the screen and scrolls inside, instead of running up to the status bar
        int top = Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP ? insets.top + Math.max(0, Screen.currentHeight() - bottom - h) : Math.max(insets.top, Screen.currentHeight() - bottom - h);
        Views.setMargins(params, insets.left + side, top, insets.right + side, bottom);
        setBottomInset(0);
        return;
      }
      if (OptionsLayout.TGX101_CARD) {
        // TGx101 (mockup «Окна», variant А): a floating card with side and bottom gaps.
        // The popup root drops a bottom inset no taller than the navigation bar, so the card sat on the
        // gesture bar and looked cut off (screenshot 11.10 18:36): the navigation bar is a lower bound.
        int gap = Screen.dp(OptionsLayout.TGX101_CARD_GAP);
        int bottom = insetsWithoutIme.bottom;
        androidx.core.view.WindowInsetsCompat rootInsets = androidx.core.view.ViewCompat.getRootWindowInsets(this);
        if (rootInsets != null) {
          bottom = Math.max(bottom, rootInsets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars()).bottom);
        }
        Views.setMargins(params, insets.left + gap, 0, insets.right + gap, bottom + gap + OptionsLayout.tgx101CardLift());
        org.thunderdog.challegram.Tgx101Diag.mark("settings card: margins applied, bottom " + params.bottomMargin + " (nav " + bottom + ", lift " + OptionsLayout.tgx101CardLift() + ")");
        setBottomInset(0);
        return;
      }
      Views.setMargins(params, insets.left, 0, insets.right, 0);
      setBottomInset(insetsWithoutIme.bottom);
    }

    @Override
    protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
      super.onLayout(changed, left, top, right, bottom);
      if (OptionsLayout.TGX101_CARD && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && recyclerView != null) {
        if (getOutlineProvider() != tgx101Outline) {
          setOutlineProvider(tgx101Outline);
          setClipToOutline(true);
          tgx101CardWatch = true;
        } else {
          invalidateOutline();
        }
      }
    }

    // TGx101 (user 2026-11-29, variant В «свой оттенок окна»): the card's rows are the screen's own white — with no dim
    // under it any more it melted into a white screen. Its tone is laid over the whole card (the same mix as
    // Theme.tgx101WindowColor), with a hairline round it
    private final android.graphics.RectF tgx101TintRect = new android.graphics.RectF();

    private boolean tgx101EdgeOff; // the picture of the card is taken without its edge

    private void tgx101DrawTint (Canvas c) {
      if (!OptionsLayout.TGX101_CARD || recyclerView == null || getChildCount() == 0) return;
      boolean dark = Theme.isDark();
      int top = tgx101CardTop();
      float r = Screen.dp(OptionsLayout.TGX101_CARD_RADIUS);
      tgx101TintRect.set(0, top, getWidth(), getHeight());
      c.drawRoundRect(tgx101TintRect, r, r, Paints.fillingPaint(dark ? me.vkryl.core.ColorUtils.alphaColor(.07f, 0xffffffff) : me.vkryl.core.ColorUtils.alphaColor(.07f, 0xff5b7290)));
      if (tgx101EdgeOff) return;
      float half = Theme.tgx101WindowEdgeWidth() / 2f;
      tgx101TintRect.inset(half, half);
      c.drawRoundRect(tgx101TintRect, r - half, r - half, Paints.strokeSmallPaint(Theme.tgx101WindowEdge(dark)));
    }

    private final android.view.ViewOutlineProvider tgx101Outline = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP ? new android.view.ViewOutlineProvider() {
      @Override
      public void getOutline (View view, android.graphics.Outline outline) {
        int top = tgx101CardTop();
        outline.setRoundRect(0, top, view.getWidth(), view.getHeight(), Screen.dp(OptionsLayout.TGX101_CARD_RADIUS));
        org.thunderdog.challegram.Tgx101Diag.mark("settings card: outline top " + top + " of " + view.getWidth() + "x" + view.getHeight() + ", list top " + (recyclerView != null ? recyclerView.getTop() : -1) + ", first rows " + tgx101FirstRows() + ", clip " + getClipToOutline());
      }
    } : null;

    // TGx101 (user's screenshot 2026-10-13 11:39 «кривая плашка сверху»): the rounded clip followed the list's top, but
    // the card's white starts at its first row, a few dp lower — the round corners were cut flat. The clip follows the row
    private int tgx101LastCardTop = -1;
    private boolean tgx101CardWatch;

    private String tgx101FirstRows () {
      StringBuilder b = new StringBuilder();
      RecyclerView.LayoutManager manager = recyclerView != null ? recyclerView.getLayoutManager() : null;
      for (int position = 0; manager != null && position < 3; position++) {
        View view = manager.findViewByPosition(position);
        if (view == null) break;
        b.append(view.getClass().getSimpleName()).append('@').append(view.getTop()).append('+').append(view.getHeight()).append(' ');
      }
      return b.toString();
    }

    private int tgx101CardTop () {
      if (recyclerView == null || tgx101Head != null) return 0;
      int top = recyclerView.getTop();
      RecyclerView.LayoutManager manager = recyclerView.getLayoutManager();
      View first = null;
      // the list may start with a see-through shadow strip (user's video 2026-10-13 12:45: the corners were still cut
      // flat a few dp above the card) — the card's top is the first real row
      for (int position = 0; manager != null && position < 3; position++) {
        View view = manager.findViewByPosition(position);
        if (view == null) break;
        if (!(view instanceof org.thunderdog.challegram.widget.ShadowView) && !(view instanceof org.thunderdog.challegram.widget.SeparatorView)) {
          first = view;
          break;
        }
      }
      if (first != null) {
        top += Math.round(first.getTop() + first.getTranslationY());
      }
      return Math.max(0, top);
    }

    @Override
    protected void dispatchDraw (android.graphics.Canvas canvas) {
      if (tgx101CardWatch && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        int top = tgx101CardTop();
        if (top != tgx101LastCardTop) { // the card comes in / scrolls: the clip moves with its top row
          tgx101LastCardTop = top;
          invalidateOutline();
        }
      }
      if (OptionsLayout.TGX101_CARD && Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP && recyclerView != null) {
        // no outline to clip by on Android 4: the rows' corners are cut off by hand
        final int cardTop = tgx101CardTop();
        final float r = Screen.dp(OptionsLayout.TGX101_CARD_RADIUS);
        tgx101TintRect.set(0, cardTop, getWidth(), getHeight());
        if (tgx101Corners == null) {
          tgx101Corners = new android.graphics.Path();
          tgx101CornersPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
          tgx101CornersPaint.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT));
        }
        if (!tgx101CornersFor.equals(tgx101TintRect)) {
          tgx101CornersFor.set(tgx101TintRect);
          tgx101Corners.reset();
          tgx101Corners.setFillType(android.graphics.Path.FillType.EVEN_ODD);
          tgx101Corners.addRect(tgx101TintRect, android.graphics.Path.Direction.CW);
          tgx101Corners.addRoundRect(tgx101TintRect, r, r, android.graphics.Path.Direction.CW);
        }
        final int layer = canvas.saveLayer(tgx101TintRect, null, Canvas.ALL_SAVE_FLAG);
        super.dispatchDraw(canvas);
        canvas.drawPath(tgx101Corners, tgx101CornersPaint);
        canvas.restoreToCount(layer);
      } else {
        super.dispatchDraw(canvas);
      }
      tgx101DrawTint(canvas);
    }

    private @Nullable android.graphics.Path tgx101Corners;
    private android.graphics.Paint tgx101CornersPaint;
    private final android.graphics.RectF tgx101CornersFor = new android.graphics.RectF();

    private int bottomInset;

    private void setBottomInset (int extraBottomInsetWithoutIme) {
      if (this.bottomInset != extraBottomInsetWithoutIme) {
        this.bottomInset = extraBottomInsetWithoutIme;
        if (footerView != null) {
          footerView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, tgx101FooterHeight() + extraBottomInsetWithoutIme, Gravity.BOTTOM));
          Views.setPaddingBottom(footerView, extraBottomInsetWithoutIme);
        }
        Views.applyBottomInset(recyclerView, footerView == null ? extraBottomInsetWithoutIme : 0);
        Views.setBottomMargin(shadowView, tgx101FooterHeight() + extraBottomInsetWithoutIme);
        if (footerView != null) Views.setBottomMargin(recyclerView, tgx101FooterHeight() + extraBottomInsetWithoutIme); // TGx101: the rows end where the buttons start
      }
    }

    private RecyclerView recyclerView;
    private FrameLayout footerView;
    private SeparatorView shadowView;

    private void setBottomInsetTargets (RecyclerView recyclerView, FrameLayout footerView, SeparatorView shadowView, int inset) {
      this.recyclerView = recyclerView;
      this.footerView = footerView;
      this.shadowView = shadowView;
      this.bottomInset = inset;
    }
  }

  /** TGx101: a choice of one shown at the row it belongs to, no window; true — done */
  protected boolean tgx101ChooseAtRow (SettingsWrapBuilder b) {
    return false;
  }

  @SuppressWarnings("deprecation")
  public final @Nullable SettingsWrap showSettings (final SettingsWrapBuilder b) {
    if (isStackLocked()) {
      Log.i("Ignoring showSettings because stack is locked");
      return null;
    }
    if (tgx101ChooseAtRow(b)) return null;

    final ArrayList<ListItem> items = new ArrayList<>(b.rawItems.length * 2 + 1 + (b.headerItems != null && !b.headerItems.isEmpty() ? b.headerItems.size() + 1 : 0));
    boolean first = true;
    // TGx101 (user 2026-11-23 «окна с галочками, которые у нас внизу, — все по центру, как „Удалить“»): every window of
    // ticks and choices with buttons stands narrow in the middle, its buttons at the hand's side, leaving by a fade
    final boolean tgx101Center = OptionsLayout.TGX101_CARD && !b.disableFooter;

    final org.thunderdog.challegram.widget.Tgx101Morph morph = tgx101Center ? org.thunderdog.challegram.widget.Tgx101Morph.take() : null; // chosen in the ⋮ menu: a card in its place
    final android.widget.LinearLayout tgx101Head = morph != null ? new android.widget.LinearLayout(context) : null;
    if (morph != null) {
      tgx101Head.setOrientation(android.widget.LinearLayout.VERTICAL);
      tgx101Head.setBackgroundColor(Theme.fillingColor());
      tgx101Head.addView(morph.head(context, Theme.getColor(ColorId.text), Theme.getColor(ColorId.icon), null), new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      if (b.headerItems != null) for (ListItem item : b.headerItems) {
        if (item.getViewType() != ListItem.TYPE_INFO) { // it goes with the rows
          items.add(item);
          continue;
        }
        TextView question = new TextView(context);
        question.setText(item.getString());
        question.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
        question.setTextColor(me.vkryl.core.ColorUtils.alphaColor(.82f, Theme.getColor(ColorId.text)));
        question.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        question.setLineSpacing(Screen.dp(3f), 1f);
        question.setGravity(Lang.gravity());
        question.setPadding(Screen.dp(18f), Screen.dp(4f), Screen.dp(18f), Screen.dp(6f));
        tgx101Head.addView(question, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      }
      if ((b.headerItems == null || b.headerItems.isEmpty()) && !StringUtils.isEmpty(morph.title())) { // what is chosen here
        TextView name = new TextView(context);
        name.setText(morph.title());
        name.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
        name.setTextColor(Theme.getColor(ColorId.textLight));
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        name.setGravity(Lang.gravity());
        name.setPadding(Screen.dp(18f), Screen.dp(2f), Screen.dp(18f), Screen.dp(6f));
        tgx101Head.addView(name, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      }
      tgx101Head.measure(View.MeasureSpec.makeMeasureSpec(morph.width(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    } else {
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    }
    final int tgx101HeadHeight = tgx101Head != null ? tgx101Head.getMeasuredHeight() : 0;
    if (morph == null && b.headerItems != null && !b.headerItems.isEmpty()) {
      items.addAll(b.headerItems);
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    }
    if (b.sizeValues != null) {
      items.add(new ListItem(ListItem.TYPE_SLIDER, b.sizeOptionId, 0, b.sizeStringRes, false).setSliderInfo(b.sizeValues, b.sizeValue));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    }
    if (b.needSeparators) {
      for (ListItem item : b.rawItems) {
        if (first) {
          first = false;
        } else {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        }
        items.add(item);
      }
    } else {
      items.ensureCapacity(items.size() + b.rawItems.length);
      Collections.addAll(items, b.rawItems);
    }

    final SettingsWrapLayout settingsLayout = new SettingsWrapLayout(context);
    settingsLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    final SettingsWrap settings = new SettingsWrap();

    final RecyclerView recyclerView = new RecyclerView(context) {
      @Override
      public boolean onTouchEvent (MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN && settings.adapter != null && settings.adapter.getItemCount() > 0) {
          int i = ((LinearLayoutManager) getLayoutManager()).findFirstVisibleItemPosition();
          if (i == 0) {
            View view = getLayoutManager().findViewByPosition(i);
            if (view != null && e.getY() < view.getTop()) {
              return false;
            }
          }
        }
        return super.onTouchEvent(e);
      }

      private int lastHeight;

      @Override
      protected void onMeasure (int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);

        final int height = getMeasuredHeight();
        if (lastHeight != 0 && lastHeight != height) {
          lastHeight = height;
          post(this::invalidateItemDecorations);
        } else {
          lastHeight = height;
        }
      }
    };
    recyclerView.addItemDecoration(new BottomInsetFillingDecoration(ColorId.filling));
    settings.recyclerView = recyclerView;
    if (b.allowResize && !tgx101Center) { // (in the middle the card is as tall as its rows — no offset above them)
      recyclerView.addItemDecoration(new RecyclerView.ItemDecoration() {
        @Override
        public void getItemOffsets (@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
          int position = parent.getChildAdapterPosition(view);

          if (position == 0) {
            int contentHeight = settings.adapter.measureHeight(-1);
            int controlsHeight = context.getRootView().getSystemInsetsWithoutIme().bottom + (b.disableFooter ? 0 : tgx101FooterHeight()) + (OptionsLayout.TGX101_CARD ? Screen.dp(OptionsLayout.TGX101_CARD_GAP) + OptionsLayout.tgx101CardLift() : 0); // TGx101: the card floats above the bottom gap — without it the last row was cut off
            outRect.top = Math.max((Screen.currentHeight() - controlsHeight) / 2, Screen.currentHeight() - contentHeight - controlsHeight);
          } else {
            outRect.top = 0;
          }
        }
      });
    }
    recyclerView.setOverScrollMode(Config.HAS_NICE_OVER_SCROLL_EFFECT ? View.OVER_SCROLL_IF_CONTENT_SCROLLS : View.OVER_SCROLL_NEVER);
    recyclerView.setItemAnimator(null);
    recyclerView.setLayoutManager(new LinearLayoutManager(context(), RecyclerView.VERTICAL, false));

    final PopupLayout popupLayout = settings.window = new PopupLayout(context);
    popupLayout.setPopupHeightProvider(() -> {
      LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
      int firstPosition = manager.findFirstVisibleItemPosition();
      if (firstPosition == 0) {
        View view = manager.findViewByPosition(0);
        if (view != null) {
          return Math.min(Screen.currentHeight(), Math.min(settingsLayout.getMeasuredHeight() - view.getTop(), settings.adapter.measureHeight(-1)) + tgx101FooterHeight() + extraBottomInsetWithoutIme);
        }
      }
      return Screen.currentHeight();
    });
    popupLayout.init(true);
    if (b.needRootInsets) {
      popupLayout.setNeedRootInsets();
    }
    // popupLayout.addStatusBar();
    popupLayout.setDismissListener(b.dismissListener);
    popupLayout.setNeedFullScreen(true);

    final View.OnClickListener onClickListener = v -> {
      final int viewId = v.getId();
      if (viewId == R.id.btn_cancel) {
        if (b.onActionButtonClick == null || !b.onActionButtonClick.onActionButtonClick(settings, v, true)) {
          popupLayout.hideWindow(true);
        }
      } else if (viewId == R.id.btn_save) {
        if (b.onActionButtonClick != null && b.onActionButtonClick.onActionButtonClick(settings, v, false)) {
          return;
        }
        int type = settings.adapter.getCheckResultType();

        switch (type) {
          case SettingsAdapter.SETTINGS_RESULT_INTS:
          case SettingsAdapter.SETTINGS_RESULT_UNKNOWN: {
            if (b.intDelegate != null) {
              b.intDelegate.onApplySettings(b.id, settings.adapter.getCheckIntResults());
            }
            break;
          }
          case SettingsAdapter.SETTINGS_RESULT_STRING: {
            if (b.stringDelegate != null) {
              b.stringDelegate.onApplySettings(b.id, settings.adapter.getCheckStringResults());
            }
            break;
          }
        }

        popupLayout.hideWindow(true);
      } else {
        Object tag = v.getTag();
        if (!b.disableToggles) {
          settings.adapter.processToggle(v);
        }
        if (tag != null && tag instanceof ListItem && b.onSettingItemClick != null) {
          b.onSettingItemClick.onSettingItemClick(v, b.id, (ListItem) tag, settings.doneButton, settings.adapter, settings.window);
        }
      }
    };
    settings.adapter = new SettingsAdapter(b.tdlibDelegate != null ? b.tdlibDelegate : this, onClickListener, this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        switch (item.getViewType()) {
          case ListItem.TYPE_CHECKBOX_OPTION_DOUBLE_LINE: {
            view.setData(item.getCharSequenceValue());
            break;
          }
          case ListItem.TYPE_CHECKBOX_OPTION:
          case ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR:
          case ListItem.TYPE_CHECKBOX_OPTION_MULTILINE:
          case ListItem.TYPE_CHECKBOX_OPTION_REVERSE: {
            // (2026-11-23, the narrow card: «Уведомление всем участникам» was cut with «…») the words are set a little smaller
            if (tgx101Center) view.setTgx101FitName(true);
            view.findCheckBox().setChecked(item.isSelected(), isUpdate);
            break;
          }
        }
        if (b.settingProcessor != null) {
          b.settingProcessor.setValuedSetting(item, view, isUpdate);
        }
      }

      @Override
      protected void setDrawerItem (ListItem item, DrawerItemView view, TimerView timerView, boolean isUpdate) {
        if (b.drawerProcessor != null) {
          b.drawerProcessor.setDrawerItem(item, view, timerView, isUpdate);
        }
      }
    };
    final int checkedIndex = settings.adapter.setItems(items, true);

    // TGx101 (Xiaomi with the 3-button navigation, user's screenshot 2026-10-16 11:45: a see-through strip between the
    // rows and the buttons): the floating card already stands above the navigation bar — its parts get no extra bottom
    // inset. They were built with the bar's height, and the card's own reset to 0 was skipped as «nothing changed»
    final int footerInset = OptionsLayout.TGX101_CARD ? 0 : extraBottomInsetWithoutIme;

    FrameLayoutFix footerView = null;
    if (!b.disableFooter) {
       footerView = new FrameLayoutFix(context) {
        // TGx101 (4PDA 2026-12-09 «кнопки „Отмена“ и „Применить“ срабатывают, только когда попадёшь на саму надпись, чуть
        // выше или ниже — молчат»): a touch anywhere in the footer goes to the button nearest along the row
        private View tgx101Target;

        @Override
        public boolean onTouchEvent (MotionEvent event) {
          if (OptionsLayout.TGX101_CARD) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) tgx101Target = tgx101NearestButton(this, event.getX());
            View target = tgx101Target;
            if (target != null) {
              int[] at = new int[2], own = new int[2];
              target.getLocationInWindow(at);
              getLocationInWindow(own);
              float x = Math.max(1, Math.min(target.getWidth() - 1, event.getX() + own[0] - at[0]));
              MotionEvent copy = MotionEvent.obtain(event);
              copy.setLocation(x, target.getHeight() / 2f);
              target.dispatchTouchEvent(copy);
              copy.recycle();
              int a = event.getActionMasked();
              if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) tgx101Target = null;
              return true;
            }
          }
          super.onTouchEvent(event);
          return true;
        }
      };
      ViewSupport.setThemedBackground(footerView, ColorId.filling, this);
      footerView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, tgx101FooterHeight() + footerInset, Gravity.BOTTOM));
      Views.setPaddingBottom(footerView, footerInset);

      android.widget.LinearLayout buttonRow = null;
      if (OptionsLayout.TGX101_CARD) {
        // TGx101: «Cancel» and the action share the row equally, with even gaps around and between them
        buttonRow = new android.widget.LinearLayout(context);
        buttonRow.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        // (user 2026-11-23 «кнопки в подобных окнах не растягивать на весь экран — тянуться тяжело; правша — вправо, левша —
        // влево»): the buttons are as wide as their words and stand together at the side of the hand chosen in «Меню под
        // руку», the action nearest the thumb
        buttonRow.setGravity((tgx101LeftHand() ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL);
        FrameLayoutFix.LayoutParams rowParams = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(TGX101_BUTTON_HEIGHT), Gravity.BOTTOM);
        rowParams.leftMargin = rowParams.rightMargin = Screen.dp(TGX101_BUTTON_SIDE);
        rowParams.bottomMargin = Screen.dp(TGX101_BUTTON_BOTTOM);
        buttonRow.setLayoutParams(rowParams);
        footerView.addView(buttonRow);
      }

      for (int i = 0; i < 2; i++) {
        TextView button = new NoScrollTextView(context);

        int colorId = i == 1 ? b.saveColorId : b.cancelColorId;
        button.setTextColor(Theme.getColor(OptionsLayout.TGX101_CARD && i == 0 ? ColorId.text : colorId));
        if (!OptionsLayout.TGX101_CARD) addThemeTextColorListener(button, colorId);
        button.setTextSize(TypedValue.COMPLEX_UNIT_DIP, OptionsLayout.TGX101_CARD ? 15f : 16f);
        button.setOnClickListener(onClickListener);
        if (!OptionsLayout.TGX101_CARD) button.setBackgroundResource(R.drawable.bg_btn_header);
        button.setGravity(Gravity.CENTER);
        button.setPadding(Screen.dp(16f), 0, Screen.dp(16f), 0);

        CharSequence text;
        if (OptionsLayout.TGX101_CARD) {
          // TGx101 (mockup «Окна», variant А; reworked 11.10): «Cancel» grey, the action filled with its colour
          android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable();
          pill.setCornerRadius(Screen.dp(tgx101Center ? TGX101_BUTTON_HEIGHT / 2f : TGX101_BUTTON_RADIUS));
          if (tgx101Center) {
            // as the reference: words only — «Cancel» in the accent, the action in its own colour (a press still shows)
            pill.setColor(0);
            button.setTextColor(Theme.getColor(i == 1 ? colorId : ColorId.textNeutral));
            org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(button, Screen.dp(TGX101_BUTTON_HEIGHT / 2f), this);
          } else {
            pill.setColor(i == 1 ? Theme.getColor(colorId) : me.vkryl.core.ColorUtils.alphaColor(.07f, Theme.getColor(ColorId.text)));
            button.setBackground(pill);
            if (i == 1) button.setTextColor(0xffffffff);
          }
          button.setSingleLine(true);
          button.setEllipsize(android.text.TextUtils.TruncateAt.END);
          button.setMinWidth(Screen.dp(tgx101Center ? 72f : 104f));
          button.setPadding(Screen.dp(tgx101Center ? 14f : 20f), 0, Screen.dp(tgx101Center ? 14f : 20f), 0);
          android.widget.LinearLayout.LayoutParams bp = new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
          button.setLayoutParams(bp);
          button.setText(text = i == 0 ? b.cancelStr : b.saveStr);
          if (i == 0) settings.cancelButton = button; else settings.doneButton = button;
          button.setId(i == 0 ? R.id.btn_cancel : R.id.btn_save);
        } else if (i == 0) {
          button.setId(R.id.btn_cancel);
          button.setText(text = Lang.uppercase(b.cancelStr));
          button.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(55f), (Lang.rtl() ? Gravity.RIGHT : Gravity.LEFT) | Gravity.BOTTOM));
          settings.cancelButton = button;
        } else {
          button.setId(R.id.btn_save);
          button.setText(text = Lang.uppercase(b.saveStr));
          button.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(55f), (Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT) | Gravity.BOTTOM));
          settings.doneButton = button;
        }
        Views.updateMediumTypeface(button, text);

        if (!OptionsLayout.TGX101_CARD) Views.setClickable(button);
        if (buttonRow != null) {
          // right hand: «Cancel», then the action at the very right; left hand: the action at the very left, then «Cancel»
          boolean actionFirst = tgx101LeftHand() != Lang.rtl();
          buttonRow.addView(button, actionFirst ? 0 : buttonRow.getChildCount());
        } else {
          footerView.addView(button);
        }
      }
      if (buttonRow != null && buttonRow.getChildCount() == 2) {
        ((android.widget.LinearLayout.LayoutParams) buttonRow.getChildAt(1).getLayoutParams()).leftMargin = Screen.dp(tgx101Center ? 4f : TGX101_BUTTON_BETWEEN);
      }
    }

    FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    params.bottomMargin = footerView != null ? tgx101FooterHeight() + footerInset : 0;
    params.topMargin = tgx101HeadHeight;

    Views.applyBottomInset(recyclerView, footerView == null ? footerInset : 0);
    recyclerView.setAdapter(settings.adapter);
    recyclerView.setLayoutParams(params);
    addThemeInvalidateListener(recyclerView);

    SeparatorView shadowView = null;

    settingsLayout.addView(recyclerView);
    if (tgx101Head != null) {
      settingsLayout.addView(tgx101Head, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, tgx101HeadHeight, Gravity.TOP));
      settingsLayout.tgx101Head = tgx101Head;
      settingsLayout.tgx101Width = morph.width();
    }
    if (footerView != null) {
      settingsLayout.addView(footerView);
    }

    if (footerView != null) {
      params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(1f), Gravity.BOTTOM);
      params.bottomMargin = tgx101FooterHeight() + footerInset;
      shadowView = SeparatorView.simpleSeparator(context, params, true);
      shadowView.setAlignBottom();
      if (OptionsLayout.TGX101_CARD) shadowView.setAlpha(0f); // the pills need no line above them
      addThemeInvalidateListener(shadowView);
      settingsLayout.addView(shadowView);
    }

    settingsLayout.setBottomInsetTargets(recyclerView, footerView, shadowView, extraBottomInset);

    final int height = settings.adapter.measureHeight(-1);
    final int desiredHeight = height + (footerView != null ? tgx101FooterHeight() : 0) + extraBottomInsetWithoutIme;
    final int popupHeight = Math.min(Screen.currentHeight(), desiredHeight);

    if (desiredHeight > Screen.currentActualHeight() && checkedIndex != -1) {
      int viewHeight = SettingHolder.measureHeightForType(items.get(checkedIndex).getViewType());
      ((LinearLayoutManager) recyclerView.getLayoutManager()).scrollToPositionWithOffset(checkedIndex, (Screen.currentActualHeight() - tgx101FooterHeight()) / 2 - viewHeight / 2);
    }
    popupLayout.addThemeListeners(this);
    if (tgx101Center && footerView != null) {
      popupLayout.tgx101SetStrongDim(true); // the same dim as the menu and the sheets
      if (morph == null || !morph.overDim()) popupLayout.tgx101UseSheetBlur(); // and the same blur, when it is on (a menu's own blur is taken over in place of it)
      // a long list keeps to the screen (with room above and below) and scrolls inside the card
      final int[] infoExtra = {-1, 0}; // for the width of the card
      settingsLayout.tgx101CenterHeight = () -> {
        int width = settingsLayout.tgx101Width > 0 ? settingsLayout.tgx101Width : Math.min(Screen.dp(360f), Screen.currentWidth() - Screen.dp(40f));
        if (infoExtra[0] != width) {
          infoExtra[0] = width;
          infoExtra[1] = tgx101InfoExtra(settings.adapter.getItems(), width);
        }
        return Math.min(tgx101HeadHeight + settings.adapter.measureHeight(-1) + infoExtra[1] + tgx101FooterHeight(), Screen.currentHeight() - Screen.dp(140f));
      };
      popupLayout.showAnimatedPopupView(settingsLayout, new PopupLayout.AnimatedPopupProvider() {
        @Override
        public void prepareShowAnimation () {
          settingsLayout.setAlpha(0f);
          settingsLayout.setScaleX(.92f);
          settingsLayout.setScaleY(.92f);
        }

        @Override
        public void launchShowAnimation (PopupLayout popup) {
          popup.animateRevealFactor(1f);
          if (morph != null) { // the ⋮ menu turns into this card
            settingsLayout.tgx101EdgeOff = true;
            final boolean started = morph.start(popup, settingsLayout, new Rect(0, settingsLayout.tgx101CardTop(), 0, 0), true, true, Screen.dp(OptionsLayout.TGX101_CARD_RADIUS), Theme.tgx101WindowColor(Theme.fillingColor(), Theme.isDark()), null, popup::onCustomShowComplete);
            settingsLayout.tgx101EdgeOff = false;
            if (started) return;
            settingsLayout.setAlpha(0f);
            settingsLayout.setScaleX(.92f);
            settingsLayout.setScaleY(.92f);
          }
          // (user 2026-12-09 recording «окошко „Удалить“ мигает очень резко»): it comes in a little after the menu starts
          // fading under it, slower and softer
          settingsLayout.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(70).setDuration(340).setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.2f, 0f, 0f, 1f))
            .withEndAction(popup::onCustomShowComplete).start();
        }

        @Override
        public boolean launchHideAnimation (PopupLayout popup, me.vkryl.android.animator.FactorAnimator originalAnimator) {
          // as the reference: it fades where it stands, quickly — no slide down
          popup.animateRevealFactor(0f);
          if (morph != null) { // it goes as the menus do
            morph.close(popup::onCustomHideAnimationComplete);
            return true;
          }
          settingsLayout.animate().alpha(0f).scaleX(.98f).scaleY(.98f).setDuration(140).setInterpolator(AnimatorUtils.LINEAR_INTERPOLATOR)
            .withEndAction(popup::onCustomHideAnimationComplete).start();
          return true;
        }
      });
    } else {
      popupLayout.showSimplePopupView(settingsLayout, Math.min(Screen.currentHeight() / 2 + tgx101FooterHeight(), popupHeight));
    }

    onCreatePopupLayout(popupLayout);
    return settings;
  }

  // Copy text

  public final void showCopyUrlOptions (final String url, final @Nullable TdlibUi.UrlOpenParameters options, final @Nullable FutureBool openCallback) {
    IntList ids = new IntList(3);
    StringList strings = new StringList(3);
    IntList icons = new IntList(3);

    ids.append(R.id.btn_openLink);
    strings.append(R.string.Open);
    icons.append(R.drawable.baseline_open_in_browser_24);

    ids.append(R.id.btn_copyLink);
    strings.append(R.string.CopyLink);
    icons.append(R.drawable.baseline_link_24);

    ids.append(R.id.btn_shareLink);
    strings.append(R.string.Share);
    icons.append(R.drawable.baseline_forward_24);

    final int[] shareState = {0};

    showOptions(url, ids.get(), strings.get(), null, icons.get(), (itemView, id) -> {
      if (id == R.id.btn_copyLink) {
        UI.copyText(url, R.string.CopiedLink);
      } else if (id == R.id.btn_shareLink) {
        if (shareState[0] == 0) {
          shareState[0] = 1;
          TD.shareLink(new TdlibContext(context, tdlib), url);
        }
      } else if (id == R.id.btn_openLink) {
        if (openCallback == null || !openCallback.getBoolValue()) {
          tdlib.ui().openUrl(ViewController.this, url, options);
        }
      }
      return true;
    });
  }

  // Options delegate

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({
    OptionColor.NORMAL,
    OptionColor.RED,
    OptionColor.BLUE,
    OptionColor.GREEN,
    OptionColor.INACTIVE,
    OptionColor.LIGHT
  })
  public @interface OptionColor {
    int NORMAL = 1, RED = 2, BLUE = 3, GREEN = 4, INACTIVE = 5, LIGHT = 6;
  }

  public final void showCallOptions (final String phoneNumber, final long userId) {
    if (userId == 0) {
      Intents.openNumber(phoneNumber);
      return;
    }
    showOptions(new int[]{R.id.btn_phone_call, R.id.btn_telegram_call}, new String[]{Lang.getString(R.string.PhoneCall), Lang.getString(R.string.VoipInCallBranding)}, (itemView, id) -> {
      if (id == R.id.btn_phone_call) {
        Intents.openNumber(TD.getPhoneNumber(phoneNumber));
      } else if (id == R.id.btn_telegram_call) {
        tdlib.context().calls().makeCall(ViewController.this, userId, null);
      }
      return true;
    });
  }

  public final PopupLayout showOptions (CharSequence info, int[] ids, String[] titles) {
    return showOptions(info, ids, titles, null, null, null);
  }

  public final PopupLayout showOptions (CharSequence info, int[] ids, String[] titles, OptionDelegate delegate) {
    return showOptions(info, ids, titles, null, null, delegate);
  }

  public final PopupLayout showOptions (int[] ids, String[] titles, int[] colors) {
    return showOptions(null, ids, titles, colors, null, null);
  }

  public final PopupLayout showOptions (int[] ids, String[] titles) {
    return showOptions(null, ids, titles, null, null, null);
  }

  public final PopupLayout showConfirm (@Nullable CharSequence info, @Nullable String okString, @NonNull Runnable onConfirm) {
    return showConfirm(info, okString, R.drawable.baseline_check_circle_24, OptionColor.NORMAL, onConfirm);
  }

  public final PopupLayout showConfirm (@Nullable CharSequence info, @Nullable String okString, int okIcon, int okColor, @NonNull Runnable onConfirm) {
    return showOptions(info, new int[] {R.id.btn_done, R.id.btn_cancel}, new String[] {okString != null ? okString : Lang.getString(R.string.OK), Lang.getString(R.string.Cancel)}, new int[] {okColor, OptionColor.NORMAL}, new int[] {okIcon, R.drawable.baseline_cancel_24}, (itemView, id) -> {
      if (id == R.id.btn_done) {
        onConfirm.run();
      }
      return true;
    });
  }

  public final PopupLayout showOptions (int[] ids, String[] titles, OptionDelegate delegate) {
    return showOptions(null, ids, titles, null, null, delegate);
  }

  public final PopupLayout showOptions (int[] ids, String[] titles, int[] colors, OptionDelegate delegate) {
    return showOptions(null, ids, titles, colors, null, delegate);
  }

  public final PopupLayout showOptions (CharSequence info, int[] ids, String[] titles, int[] colors) {
    return showOptions(info, ids, titles, colors, null, null);
  }

  public final PopupLayout showOptions (CharSequence info, int[] ids, String[] titles, int[] colors, int[] icons) {
    return showOptions(info, ids, titles, colors, icons, null);
  }

  public final void showUnsavedChangesPromptBeforeLeaving (@Nullable Runnable onConfirm) {
    showUnsavedChangesPromptBeforeLeaving(null, Lang.getString(R.string.DiscardChanges), onConfirm);
  }

  public final void showUnsavedChangesPromptBeforeLeaving (@Nullable CharSequence info, @NonNull String discardText, @Nullable Runnable onConfirm) {
    showOptions(info, new int[]{R.id.btn_done, R.id.btn_cancel}, new String[]{discardText, Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
      if (id == R.id.btn_done) {
        if (onConfirm != null)
          onConfirm.run();
        navigateBack();
      }
      return true;
    });
  }

  public final PopupLayout showOptions (CharSequence info, int[] ids, String[] titles, int[] colors, int[] icons, final OptionDelegate delegate) {
    return showOptions(info, ids, titles, colors, icons, delegate, null);
  }

  public final PopupLayout showWarning (CharSequence info, RunnableBool callback) {
    return showOptions(info, new int[] {R.id.btn_done, R.id.btn_cancel}, new String[] {Lang.getString(R.string.TdlibLogsWarningConfirm), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_warning_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
      callback.runWithBool(id == R.id.btn_done);
      return true;
    });
  }

  public static class OptionItem {
    public static final OptionItem SEPARATOR = new OptionItem(0, null, OptionColor.NORMAL, 0, 0);

    public final int id;
    public final CharSequence name;
    public final @OptionColor int textColor, iconColor;
    public final int icon;

    public OptionItem (int id, CharSequence name, @OptionColor int color, int icon) {
      this(id, name, color, icon, color);
    }

    public OptionItem (int id, CharSequence name, @OptionColor int textColor, int icon, @OptionColor int iconColor) {
      this.id = id;
      this.name = name;
      this.textColor = textColor;
      this.icon = icon;
      this.iconColor = iconColor;
    }

    public static class Builder {
      private int id;
      private CharSequence name;
      private int textColor = OptionColor.NORMAL, iconColor = OptionColor.NORMAL;
      private int icon;

      public Builder () {
      }

      public Builder id (int id) {
        this.id = id;
        return this;
      }

      public Builder name (CharSequence name) {
        this.name = name;
        return this;
      }

      public Builder name (int resId) {
        return name(Lang.getString(resId));
      }

      public Builder color (@OptionColor int color) {
        this.textColor = color;
        this.iconColor = color;
        return this;
      }

      public Builder color (@OptionColor int textColor, @OptionColor int iconColor) {
        this.textColor = textColor;
        this.iconColor = iconColor;
        return this;
      }

      public Builder icon (int icon) {
        this.icon = icon;
        return this;
      }

      public OptionItem build () {
        return new OptionItem(id, name, textColor, icon, iconColor);
      }
    }
  }

  public static class Options {
    public final CharSequence info;
    public final CharSequence title;
    public final OptionItem subtitle;
    public final OptionItem[] items;
    public boolean ignoreOtherPopUps;
    public final int maxLineCount;
    /** TGx101: keep the wide card from the bottom instead of the compact card at the finger (its view is patched later) */
    public boolean tgx101Wide;

    public Options (CharSequence info, CharSequence header, OptionItem subtitle, OptionItem[] items, int maxLineCount) {
      this.info = info;
      this.title = header;
      this.subtitle = subtitle;
      this.items = items;
      this.maxLineCount = maxLineCount;
    }

    public void setIgnoreOtherPopUps (boolean ignoreOtherPopUps) {
      this.ignoreOtherPopUps = ignoreOtherPopUps;
    }

    public static class Builder {
      private CharSequence info;
      private CharSequence title;
      private OptionItem subtitle;
      private final List<OptionItem> items = new ArrayList<>();
      private int maxLineCount = Text.LINE_COUNT_UNLIMITED;

      public Builder () {
      }

      public Builder title (CharSequence header) {
        this.title = header;
        return this;
      }

      public Builder subtitle (OptionItem item) {
        this.subtitle = item;
        return this;
      }

      public Builder info (CharSequence info) {
        this.info = info;
        return this;
      }

      public Builder item (OptionItem item) {
        if (item != null) {
          items.add(item);
        }
        return this;
      }

      public Builder items (int[] ids, String[] titles, int[] colors, int[] icons) {
        for (int i = 0; i < ids.length; i++) {
          OptionItem item = new OptionItem.Builder()
            .id(ids[i])
            .name(titles[i])
            .color(colors != null ? colors[i] : OptionColor.NORMAL)
            .icon(icons != null ? icons[i] : 0)
            .build();
          items.add(item);
        }
        return this;
      }

      public Builder cancelItem () {
        return item(new OptionItem.Builder()
          .id(R.id.btn_cancel)
          .name(R.string.Cancel)
          .icon(R.drawable.baseline_cancel_24)
          .build()
        );
      }

      public Builder maxLineCount (int maxLineCount) {
        this.maxLineCount = maxLineCount;
        return this;
      }

      public int itemCount () {
        return items.size();
      }

      public Options build () {
        return new Options(info, title, subtitle, items.toArray(new OptionItem[0]), maxLineCount);
      }
    }
  }

  public final PopupLayout showOptions (CharSequence info, int[] ids, String[] titles, int[] colors, int[] icons, final OptionDelegate delegate, final @Nullable ThemeDelegate forcedTheme) {
    return showOptions(info, ids, titles, colors, icons, Text.LINE_COUNT_UNLIMITED, delegate, forcedTheme);
  }

  public final PopupLayout showOptions (CharSequence info, int[] ids, String[] titles, int[] colors, int[] icons, int maxLineCount, final OptionDelegate delegate, final @Nullable ThemeDelegate forcedTheme) {
    return showOptions(getOptions(info, ids, titles, colors, icons, maxLineCount), delegate, forcedTheme);
  }

  public final Options getOptions (CharSequence info, int[] ids, String[] titles, int[] colors, int[] icons, int maxLineCount) {
    OptionItem[] items = new OptionItem[ids.length];
    for (int i = 0; i < ids.length; i++) {
      items[i] = new OptionItem.Builder()
        .id(ids[i])
        .name(titles[i])
        .color(colors != null ? colors[i] : OptionColor.NORMAL)
        .icon(icons != null ? icons[i] : 0)
        .build();
    }
    return new Options(info, null, null, items, maxLineCount);
  }

  public final PopupLayout showOptions (Options options, final OptionDelegate delegate) {
    return showOptions(options, delegate, null);
  }

  public final PopupLayout showOptions (Options options, final OptionDelegate delegate, final @Nullable ThemeDelegate forcedTheme) {
    if (isStackLocked()) {
      Log.i("Ignoring options show because stack is locked");
      return null;
    }

    // TGx101 (approved mockup «Окна Material 3»): a question with «Cancel» is a dialog in the middle, a choice is a sheet
    // with radio buttons; other options keep the card below
    PopupLayout tgx101M3 = Tgx101M3Sheets.show(this, options, delegate, forcedTheme, extraBottomInsetWithoutIme);
    if (tgx101M3 != null) {
      onCreatePopupLayout(tgx101M3);
      return tgx101M3;
    }
    // TGx101 (user 2026-11-20 «все подобные меню… компактные окна»): the other options are a small card at the finger
    PopupLayout tgx101Compact = Tgx101CompactMenu.show(this, options, delegate, forcedTheme);
    if (tgx101Compact != null) {
      onCreatePopupLayout(tgx101Compact);
      return tgx101Compact;
    }

    final PopupLayout popupLayout = new PopupLayout(context);

    popupLayout.setTag(this);
    popupLayout.init(true);
    popupLayout.setDismissOtherPopUps(!options.ignoreOtherPopUps);
    popupLayout.setNeedFullScreen(true);

    if (delegate != null) {
      popupLayout.setDisableCancelOnTouchDown(delegate.disableCancelOnTouchdown());
    }

    OptionsLayout optionsWrap = new OptionsLayout(context(), this, forcedTheme);
    optionsWrap.setHeader(options.title);
    if (options.subtitle != null) {
      optionsWrap.setSubtitle(options.subtitle);
    }

    optionsWrap.setInfo(this, tdlib(), options.info, false, options.maxLineCount);
    optionsWrap.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

    ShadowView shadowView = new ShadowView(context);
    shadowView.setSimpleTopShadow(true);
    optionsWrap.addView(shadowView, 0);
    addThemeInvalidateListener(shadowView);

    // Item generation
    View.OnClickListener onClickListener;
    if (delegate != null) {
      onClickListener = v -> {
        if (delegate.onOptionItemPressed(v, v.getId())) {
          popupLayout.tgx101HideAsDone();
        }
      };
    } else {
      onClickListener = v -> {
        ViewController<?> c = context.navigation().getCurrentStackItem();
        if (c instanceof OptionDelegate && ((OptionDelegate) c).onOptionItemPressed(v, v.getId())) {
          popupLayout.hideWindow(true);
        }
      };
    }
    int totalHeight = shadowView.getLayoutParams().height + optionsWrap.getTextHeight() + extraBottomInsetWithoutIme + (OptionsLayout.TGX101_CARD ? Screen.dp(OptionsLayout.TGX101_CARD_GAP) + OptionsLayout.tgx101CardLift() : 0);
    int index = 0;
    for (OptionItem item : options.items) {
      if (item == OptionItem.SEPARATOR) {
        ShadowView shadowViewBottom = new ShadowView(context);
        shadowViewBottom.setSimpleBottomTransparentShadow(false);
        ViewSupport.setThemedBackground(shadowViewBottom, ColorId.background, this);
        addThemeInvalidateListener(shadowViewBottom);
        optionsWrap.addView(shadowViewBottom, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(6f)));

        ShadowView shadowViewTop = new ShadowView(context);
        shadowViewTop.setSimpleTopShadow(true, this);
        addThemeInvalidateListener(shadowViewTop);
        optionsWrap.addView(shadowViewTop, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(6f)));
        index++;
        totalHeight += shadowViewBottom.getLayoutParams().height + shadowViewTop.getLayoutParams().height;
        continue;
      }
      TextView text = OptionsLayout.genOptionView(context, item.id, item.name, item.textColor, item.icon, item.iconColor, onClickListener, getThemeListeners(), forcedTheme);
      RippleSupport.setTransparentSelector(text);
      if (delegate != null) text.setOnLongClickListener(lv -> {
        if (!delegate.onOptionItemLongPressed(lv, lv.getId())) return false;
        popupLayout.hideWindow(true);
        return true;
      });

      if (forcedTheme != null)
        Theme.forceTheme(text, forcedTheme);
      text.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(54f)));
      if (delegate != null) {
        text.setTag(delegate.getTagForItem(index));
      }
      optionsWrap.addView(text);
      index++;
      totalHeight += text.getLayoutParams().height;
    }

    // Window

    popupLayout.showSimplePopupView(optionsWrap, totalHeight);
    onCreatePopupLayout(popupLayout);
    
    return popupLayout;
  }

  public interface PopUpBuilder {
    int onBuildPopUp (PopupLayout popupLayout, OptionsLayout optionsLayout);
  }

  public final PopupLayout showPopup (CharSequence title, boolean isTitle, int maxLineCount, @NonNull PopUpBuilder popUpBuilder, @Nullable ThemeDelegate forcedTheme) {
    final PopupLayout popupLayout = new PopupLayout(context);
    popupLayout.setTag(this);
    popupLayout.init(true);
    popupLayout.setNeedFullScreen(true);

    int totalHeight = 0;

    OptionsLayout optionsWrap = new OptionsLayout(context(), this, forcedTheme);
    optionsWrap.setInfo(this, tdlib(), title, isTitle, maxLineCount);
    optionsWrap.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    totalHeight += optionsWrap.getTextHeight();

    ShadowView shadowView = new ShadowView(context);
    shadowView.setSimpleTopShadow(true);
    optionsWrap.addView(shadowView, 0);
    addThemeInvalidateListener(shadowView);
    totalHeight += shadowView.getLayoutParams().height;

    totalHeight += popUpBuilder.onBuildPopUp(popupLayout, optionsWrap);
    totalHeight += extraBottomInsetWithoutIme;

    popupLayout.showSimplePopupView(optionsWrap, totalHeight);
    onCreatePopupLayout(popupLayout);
    return popupLayout;
  }

  public final PopupLayout showText (CharSequence title, CharSequence text, TextEntity[] entities, @Nullable ThemeDelegate forcedTheme) {
    return showPopup(title, true, Text.LINE_COUNT_UNLIMITED, (popupLayout, optionsLayout) -> {
      CustomTextView textView = new CustomTextView(context, tdlib);
      textView.setPadding(Screen.dp(16f), Screen.dp(12f), Screen.dp(16f), Screen.dp(16f));
      textView.setTextColorId(ColorId.text);
      textView.setText(text, entities, false);
      textView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      optionsLayout.addView(textView);
      return textView.getCurrentHeight(context.getControllerWidth(textView));
    }, forcedTheme);
  }

  public interface CalendarDatePickerListener {
    boolean onCommitDate (ColumnDataPicker picker, View commitButtonView, int newDay, int newMonth, int newYear);
    default void onPendingCommitDateChanged (ColumnDataPicker picker, int newDay, int newMonth, int newYear) { }
  }

  public final ColumnDataPicker showCalendarDatePicker (CharSequence title, CharSequence commitButtonText, int day, int month, int year, boolean yearOptional, CalendarDatePickerListener listener) {
    ColumnDataPicker dataPicker = new ColumnDataPicker();

    Calendar c = Calendar.getInstance();

    final int minYear = 1875;
    final int minDayOfMonth = 1;
    final int minMonth = Calendar.JANUARY;
    final int maxYear = c.get(Calendar.YEAR);
    final int maxMonth = c.get(Calendar.MONTH);
    final int maxDayOfMonth = c.get(Calendar.DAY_OF_MONTH);

    c.set(Calendar.DAY_OF_MONTH, 1);
    c.set(Calendar.MONTH, month);
    c.set(Calendar.YEAR, year != 0 ? year : 2024 /*leap year*/);

    int daysCount = c.getActualMaximum(Calendar.DAY_OF_MONTH);
    final List<SimpleStringItem> dayItems = new ArrayList<>();
    for (int currentDay = 1; currentDay <= daysCount; currentDay++) {
      String str = currentDay < 10 ?
        "0" + currentDay :
        Integer.toString(currentDay);
      dayItems.add(new SimpleStringItem(0, str)
        .setArg1(currentDay));
    }

    String[] monthItemsRaw = Lang.getMonths(Lang.locale());
    final List<SimpleStringItem> monthItems = new ArrayList<>();
    int currentMonth = 0;
    for (String monthItem : monthItemsRaw) {
      monthItems.add(new SimpleStringItem(0, monthItem)
        .setArg1(currentMonth));
      currentMonth++;
    }

    final List<SimpleStringItem> yearItems = new ArrayList<>();
    for (int currentYear = minYear; currentYear <= maxYear; currentYear++) {
      String str = Integer.toString(currentYear);
      yearItems.add(new SimpleStringItem(0, str)
        .setArg1(currentYear));
    }
    if (yearOptional) {
      yearItems.add(new SimpleStringItem(0, "—"));
    }
    int yearIndex = yearOptional && year == 0 ? yearItems.size() - 1 : year - minYear;

    ColumnDataPicker.Column dayColumn = new ColumnDataPicker.Column(dayItems, new ColumnDataPicker.Column.StylingOptions(1f).setNoPadding(true), day - 1);
    ColumnDataPicker.Column monthColumn = new ColumnDataPicker.Column(monthItems, new ColumnDataPicker.Column.StylingOptions(2.5f), month);
    ColumnDataPicker.Column yearColumn = new ColumnDataPicker.Column(yearItems, new ColumnDataPicker.Column.StylingOptions(1f).setNoPadding(true), yearIndex);

    List<ColumnDataPicker.Column> columns = Arrays.asList(
      dayColumn,
      monthColumn,
      yearColumn
    );

    FutureInt getDay = () -> dayColumn.index + 1;
    FutureInt getMonth = () -> monthColumn.index;
    FutureInt getYear = () -> yearOptional && yearColumn.index == yearColumn.rows.size() - 1 ? 0 : minYear + yearColumn.index;

    RunnableBool onValueChanged = checkMaxDay -> {
      if (checkMaxDay) {
        int maxDayCount = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        int prevMaxDayCount = dayColumn.rows.size();
        while (dayColumn.rows.size() != maxDayCount) {
          if (dayColumn.rows.size() > maxDayCount) {
            dayColumn.rows.remove(dayColumn.rows.size() - 1);
          } else {
            int addedDay = dayColumn.rows.size() + 1;
            String str = addedDay < 10 ? "0" + addedDay : Integer.toString(addedDay);
            dayColumn.rows.add(new SimpleStringItem(0, str)
              .setArg1(addedDay));
          }
        }
        if (dayColumn.index >= maxDayCount) {
          dayColumn.index = maxDayCount - 1;
          // c.set(Calendar.DAY_OF_MONTH, maxDayCount);
        }
        if (maxDayCount > prevMaxDayCount) {
          dayColumn.view.addRange(prevMaxDayCount, dayColumn.rows.subList(prevMaxDayCount, maxDayCount));
        } else if (prevMaxDayCount > maxDayCount) {
          dayColumn.view.removeRange(maxDayCount, prevMaxDayCount - maxDayCount);
        }
      }
      if (listener != null) {
        int newDay = getDay.getIntValue();
        int newMonth = getMonth.getIntValue();
        int newYear = getYear.getIntValue();
        listener.onPendingCommitDateChanged(dataPicker, newDay, newMonth, newYear);
      }
    };

    dayColumn.setMinMaxProvider((v, index) -> {
      int newMonth = getMonth.getIntValue();
      int newYear = getYear.getIntValue();
      if (newYear == maxYear && newMonth == maxMonth) {
        index = Math.min(index, maxDayOfMonth - 1);
      }
      if (newYear == minYear && newMonth == minMonth) {
        index = Math.max(index, minDayOfMonth - 1);
      }
      return index;
    });
    dayColumn.setItemChangeListener((v, index) -> {
      if (dayColumn.index != index) {
        dayColumn.index = index;
        // c.set(Calendar.DAY_OF_MONTH, index + 1);
        onValueChanged.runWithBool(false);
      }
    });
    monthColumn.setMinMaxProvider((v, index) -> {
      int newYear = getYear.getIntValue();
      if (newYear == maxYear) {
        index = Math.min(index, maxMonth);
      }
      if (newYear == minYear) {
        index = Math.max(index, minMonth);
      }
      return index;
    });
    monthColumn.setItemChangeListener(new InfiniteRecyclerView.ItemChangeListener<SimpleStringItem>() {
      @Override
      public void onCurrentIndexChanged (InfiniteRecyclerView<SimpleStringItem> v, int newMonth) {
        if (monthColumn.index != newMonth) {
          monthColumn.index = newMonth;
          c.set(Calendar.MONTH, newMonth);
          onValueChanged.runWithBool(true);
        }
      }

      @Override
      public void onCurrentIndexFinalized (InfiniteRecyclerView<SimpleStringItem> v, int index) {
        dayColumn.view.checkFitsMinMax();
      }
    });
    yearColumn.setItemChangeListener(new InfiniteRecyclerView.ItemChangeListener<SimpleStringItem>() {
      @Override
      public void onCurrentIndexChanged (InfiniteRecyclerView<SimpleStringItem> v, int newYearIndex) {
        if (yearColumn.index != newYearIndex) {
          yearColumn.index = newYearIndex;
          int newYear = yearOptional && newYearIndex == yearItems.size() - 1 ? 2024 :
            minYear + newYearIndex;
          c.set(Calendar.YEAR, newYear);
          onValueChanged.runWithBool(true);
        }
      }

      @Override
      public void onCurrentIndexFinalized (InfiniteRecyclerView<SimpleStringItem> v, int newYearIndex) {
        monthColumn.view.checkFitsMinMax();
        dayColumn.view.checkFitsMinMax();
      }
    });

    dataPicker.setColumns(columns);
    dataPicker.setSpacing(.5f, .5f);
    dataPicker.showPopup(this, title, commitButtonText, null, (picker, commitButtonView) -> {
      int newDay = getDay.getIntValue();
      int newMonth = getMonth.getIntValue();
      int newYear = getYear.getIntValue();
      return listener != null && listener.onCommitDate(picker, commitButtonView, newDay, newMonth, newYear);
    });
    return dataPicker;
  }

  public final PopupLayout showDateTimePicker (CharSequence title, @StringRes int todayRes, @StringRes int tomorrowRes, @StringRes int futureRes, final RunnableLong callback, final @Nullable ThemeDelegate forcedTheme) {
    return showDateTimePicker(tdlib, title, todayRes, tomorrowRes, futureRes, callback, forcedTheme);
  }

  public final PopupLayout showDateTimePicker (Tdlib tdlib, CharSequence title, @StringRes int todayRes, @StringRes int tomorrowRes, @StringRes int futureRes, final RunnableLong callback, final @Nullable ThemeDelegate forcedTheme) {
    return showDateTimePicker(tdlib, title, todayRes, tomorrowRes, futureRes, callback, null, forcedTheme);
  }

  /** TGx101 (user 2026-11-27, screenshot of the reference): the picked time with a repeat period (s, 0 — never) and «silent» */
  public interface Tgx101ScheduleCallback {
    void onPicked (long millis, int repeatPeriod, boolean silent);
  }

  // the periods the server takes (td_api messageSchedulingStateSendAtDate.repeat_period), in seconds
  private static final int[] TGX101_REPEAT_PERIODS = {0, 86400, 7 * 86400, 14 * 86400, 30 * 86400, 91 * 86400, 182 * 86400, 365 * 86400};
  private static final int[] TGX101_REPEAT_NAMES = {R.string.Tgx101RepeatNever, R.string.Tgx101RepeatDaily, R.string.Tgx101RepeatWeekly, R.string.Tgx101RepeatBiweekly,
    R.string.Tgx101RepeatMonthly, R.string.Tgx101Repeat3Months, R.string.Tgx101Repeat6Months, R.string.Tgx101RepeatYearly};

  public final PopupLayout showDateTimePicker (Tdlib tdlib, CharSequence title, @StringRes int todayRes, @StringRes int tomorrowRes, @StringRes int futureRes, final RunnableLong callback, final @Nullable Tgx101ScheduleCallback tgx101Callback, final @Nullable ThemeDelegate forcedTheme) {
    return showDateTimePicker(tdlib, title, todayRes, tomorrowRes, futureRes, callback, tgx101Callback, -1, forcedTheme);
  }

  /** tgx101OwnRule ≥ 0: one's own time — «When: every day ⌃⌄» instead of the repeat, and onPicked gets the rule
   *  (Tgx101OwnTime) in place of the repeat period; the moment is the first message's */
  public final PopupLayout showDateTimePicker (Tdlib tdlib, CharSequence title, @StringRes int todayRes, @StringRes int tomorrowRes, @StringRes int futureRes, final RunnableLong callback, final @Nullable Tgx101ScheduleCallback tgx101Callback, final int tgx101OwnRule, final @Nullable ThemeDelegate forcedTheme) {
    final int[] tgx101Repeat = {0};
    final boolean[] tgx101Silent = {false};
    final boolean tgx101Own = tgx101OwnRule >= 0 && tgx101Callback != null;
    final int[] tgx101OwnKind = {tgx101Own ? org.thunderdog.challegram.telegram.Tgx101OwnTime.kindOf(tgx101OwnRule) : 0};
    final Runnable[] tgx101PillRefresh = {null};
    return showPopup(title, true, Text.LINE_COUNT_UNLIMITED, (popupLayout, optionsWrap) -> {
      int contentHeight = 0;
      int pickerHeight = InfiniteRecyclerView.getItemHeight() * 5;

      LinearLayout datePickerWrap = new LinearLayout(context);
      datePickerWrap.setOrientation(LinearLayout.HORIZONTAL);
      datePickerWrap.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, pickerHeight));
      ViewUtils.setBackground(datePickerWrap, new Drawable() {
        @Override
        public void draw (@NonNull Canvas c) {
          Rect bounds = getBounds();
          int viewWidth = bounds.width();
          int viewHeight = bounds.height();

          int cy = viewHeight / 2;
          int h2 = InfiniteRecyclerView.getItemHeight() / 2;

          c.drawLine(0, cy - h2, viewWidth, cy - h2, Paints.strokeSeparatorPaint(forcedTheme != null ? forcedTheme.getColor(ColorId.separator) : Theme.separatorColor()));
          c.drawLine(0, cy + h2, viewWidth, cy + h2, Paints.strokeSeparatorPaint(forcedTheme != null ? forcedTheme.getColor(ColorId.separator) : Theme.separatorColor()));
        }

        @Override
        public void setAlpha (int alpha) { }

        @Override
        public void setColorFilter (@Nullable ColorFilter colorFilter) { }

        @Override
        @SuppressWarnings("deprecation")
        public int getOpacity () {
          return PixelFormat.UNKNOWN;
        }
      });
      if (forcedTheme == null)
        addThemeInvalidateListener(datePickerWrap);

      final long nowMs = tdlib.currentTimeMillis();
      final Calendar c = DateUtils.calendarInstance(nowMs);

      final int startAddMinutes = 2;
      final int minAddMinutes = 1;

      int currentDay = c.get(Calendar.DAY_OF_YEAR);
      c.set(Calendar.SECOND, 0);
      c.set(Calendar.MILLISECOND, 0);
      c.add(Calendar.MINUTE, startAddMinutes);
      final int startDay = c.get(Calendar.DAY_OF_YEAR) != currentDay ? 1 : 0;
      final int startHour = c.get(Calendar.HOUR_OF_DAY);
      final int startMinute = c.get(Calendar.MINUTE);

      final TextView sendView = new TextView(context);
      final RunnableLong updateSendButton = targetMillis -> {
        String text;
        if (DateUtils.isToday(targetMillis, TimeUnit.MILLISECONDS)) {
          text = Lang.getString(todayRes, Lang.time(targetMillis, TimeUnit.MILLISECONDS));
        } else if (DateUtils.isTomorrow(targetMillis, TimeUnit.MILLISECONDS)) {
          text = Lang.getString(tomorrowRes, Lang.time(targetMillis, TimeUnit.MILLISECONDS));
        } else {
          text = Lang.getString(futureRes, Lang.getDate(targetMillis, TimeUnit.MILLISECONDS), Lang.time(targetMillis, TimeUnit.MILLISECONDS));
        }
        Views.setMediumText(sendView, Lang.uppercase(text));
      };

      int dayCount = 366;
      ArrayList<SimpleStringItem> days = new ArrayList<>(dayCount);
      for (int day = startDay; day < dayCount; day++) {
        c.setTimeInMillis(nowMs);
        c.add(Calendar.DAY_OF_MONTH, day);
        long startMillis = DateUtils.getStartOfDay(c);
        days.add(new SimpleStringItem(0,
                day == 0 ? Lang.getString(R.string.Today) :
                day == 1 ? Lang.getString(R.string.Tomorrow) :
                Lang.getDate(startMillis, TimeUnit.MILLISECONDS))
                .setArgs(c.get(Calendar.YEAR), c.get(Calendar.DAY_OF_YEAR)));
      }
      final InfiniteRecyclerView<SimpleStringItem> dayPicker = new InfiniteRecyclerView<>(context(), false);
      final AtomicReference<InfiniteRecyclerView<SimpleStringItem>> hourPickerFinal = new AtomicReference<>(), minutePickerFinal = new AtomicReference<>();
      FutureLong calculateDate = () -> {
        SimpleStringItem dayItem = dayPicker.getCurrentItem();
        SimpleStringItem hourItem = hourPickerFinal.get().getCurrentItem();
        SimpleStringItem minuteItem = minutePickerFinal.get().getCurrentItem();
        if (dayItem == null || hourItem == null || minuteItem == null)
          return 0;
        int year = (int) dayItem.getArg1();
        int dayOfYear = (int) dayItem.getArg2();
        int hour = (int) hourItem.getArg1();
        int minute = (int) minuteItem.getArg1();
        c.set(Calendar.YEAR, year);
        c.set(Calendar.DAY_OF_YEAR, dayOfYear);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
      };
      // TGx101: one's own time — the first message by the rule (an odd / even week: maybe a week on); the «When» names
      // the weekday / day of the date on the wheels
      final FutureLong tgx101SendDate = () -> {
        long millis = calculateDate.getLongValue();
        if (!tgx101Own || millis == 0) return millis;
        return org.thunderdog.challegram.telegram.Tgx101OwnTime.firstSend(org.thunderdog.challegram.telegram.Tgx101OwnTime.ruleFor(tgx101OwnKind[0], millis), millis, tdlib.currentTimeMillis());
      };
      InfiniteRecyclerView.ItemChangeListener<SimpleStringItem> listener = (v, index) -> {
        updateSendButton.runWithLong(tgx101SendDate.getLongValue());
        if (tgx101PillRefresh[0] != null) tgx101PillRefresh[0].run();
      };
      dayPicker.setNeedSeparators(false);
      dayPicker.setMinMaxProvider((v, index) -> {
        c.setTimeInMillis(tdlib.currentTimeMillis());
        c.add(Calendar.MINUTE, minAddMinutes);
        int year = c.get(Calendar.YEAR);
        int day = c.get(Calendar.DAY_OF_YEAR);
        for (int minIndex = 0; minIndex < days.size(); minIndex++) {
          if (days.get(minIndex).getArg1() == year && days.get(minIndex).getArg2() == day) {
            return Math.max(minIndex, index);
          }
        }
        return index;
      });
      dayPicker.setItemChangeListener((v, index) -> {
        long millis = calculateDate.getLongValue();
        if (millis < tdlib.currentTimeMillis()) {
          c.setTimeInMillis(tdlib.currentTimeMillis());
          c.add(Calendar.MINUTE, minAddMinutes);
          int hour = c.get(Calendar.HOUR_OF_DAY);
          int minute = c.get(Calendar.MINUTE);
          hourPickerFinal.get().setCurrentItem(hour);
          minutePickerFinal.get().setCurrentItem(minute);
        }
        listener.onCurrentIndexChanged(v, index);
      });
      dayPicker.setForcedTheme(forcedTheme);
      dayPicker.addThemeListeners(this);
      dayPicker.initWithItems(days, 0);
      dayPicker.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 2.5f));
      datePickerWrap.addView(dayPicker);

      ArrayList<SimpleStringItem> hours = new ArrayList<>();
      for (int hour = 0; hour < 24; hour++) {
        c.set(Calendar.HOUR_OF_DAY, hour);
        hours.add(new SimpleStringItem(0, Lang.hour(c.getTimeInMillis(), TimeUnit.MILLISECONDS)).setArg1(hour));
      }
      final InfiniteRecyclerView<SimpleStringItem> hourPicker = new InfiniteRecyclerView<>(context(), false);
      hourPickerFinal.set(hourPicker);
      hourPicker.setTrimItems(false);
      hourPicker.setMinMaxProvider((v, index) -> {
        int minDayIndex = dayPicker.getMinMaxProvider().getMinMax(v, 0);
        if (dayPicker.getCurrentIndex() == minDayIndex) {
          c.setTimeInMillis(tdlib.currentTimeMillis());
          c.add(Calendar.MINUTE, minAddMinutes);
          return Math.max(index, c.get(Calendar.HOUR_OF_DAY));
        }
        return index;
      });
      hourPicker.setNeedSeparators(false);
      hourPicker.setItemChangeListener(listener);
      hourPicker.setForcedTheme(forcedTheme);
      hourPicker.addThemeListeners(this);
      hourPicker.initWithItems(hours, startHour);
      hourPicker.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
      datePickerWrap.addView(hourPicker);

      ArrayList<SimpleStringItem> minutes = new ArrayList<>();
      for (int minute = 0; minute < 60; minute++) {
        minutes.add(new SimpleStringItem(0, minute < 10 ? "0" + minute : Integer.toString(minute))
                .setArg1(minute));
      }
      final InfiniteRecyclerView<SimpleStringItem> minutePicker = new InfiniteRecyclerView<>(context(), false);
      minutePickerFinal.set(minutePicker);
      minutePicker.setNeedSeparators(false);
      minutePicker.setItemChangeListener(listener);
      minutePicker.setMinMaxProvider((v, index) -> {
        int minDayIndex = dayPicker.getMinMaxProvider().getMinMax(v, 0);
        int minHourIndex = hourPicker.getMinMaxProvider().getMinMax(v, 0);
        if (dayPicker.getCurrentIndex() == minDayIndex && hourPicker.getCurrentIndex() == minHourIndex) {
          c.setTimeInMillis(tdlib.currentTimeMillis());
          c.add(Calendar.MINUTE, minAddMinutes);
          return Math.max(index, c.get(Calendar.MINUTE));
        }
        return index;
      });
      minutePicker.setForcedTheme(forcedTheme);
      minutePicker.setTrimItems(false);
      minutePicker.addThemeListeners(this);
      minutePicker.initWithItems(minutes, startMinute);
      minutePicker.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
      datePickerWrap.addView(minutePicker);

      View emptyView = new View(context);
      emptyView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, .5f));
      datePickerWrap.addView(emptyView);

      optionsWrap.addView(datePickerWrap);
      contentHeight += pickerHeight;

      if (tgx101Callback != null) {
        // (user 2026-11-27 «как в эталоне достаточно, и там есть кнопка отправить без звука»): «Repeat: Never ⌃⌄» in the
        // middle, the bell for a silent message at the end. (user 2026-11-27 «повторить должно просто появиться поверх, как
        // в эталоне, с возможностью вернуться на шаг назад, просто нажав где-то рядом»): the choice is a small card over
        // the pill, in this window — no new dim; a tap beside it closes only it. One's own time: «When: …» in its place
        android.widget.FrameLayout row = new android.widget.FrameLayout(context);
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f)));
        final int textColor = forcedTheme != null ? forcedTheme.getColor(ColorId.text) : Theme.textAccentColor();
        final int iconColor = forcedTheme != null ? forcedTheme.getColor(ColorId.icon) : Theme.iconColor();
        final TextView pill = new TextView(context);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        pill.setTextColor(textColor);
        pill.setGravity(Gravity.CENTER);
        pill.setSingleLine(true);
        pill.setEllipsize(android.text.TextUtils.TruncateAt.END);
        pill.setPadding(Screen.dp(18f), 0, Screen.dp(12f), 0);
        android.graphics.drawable.Drawable unfold = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.tgx101_unfold_more_20);
        if (unfold != null) {
          unfold = unfold.mutate();
          unfold.setColorFilter(new android.graphics.PorterDuffColorFilter(iconColor, android.graphics.PorterDuff.Mode.SRC_IN));
          pill.setCompoundDrawablesWithIntrinsicBounds(null, null, unfold, null);
          pill.setCompoundDrawablePadding(Screen.dp(6f));
        }
        android.graphics.drawable.GradientDrawable pillBg = new android.graphics.drawable.GradientDrawable();
        pillBg.setCornerRadius(Screen.dp(19f));
        pillBg.setColor(me.vkryl.core.ColorUtils.alphaColor(.08f, textColor));
        pill.setBackground(pillBg);
        final Runnable updatePill = () -> {
          android.text.SpannableStringBuilder b;
          if (tgx101Own) {
            long millis = calculateDate.getLongValue();
            b = new android.text.SpannableStringBuilder(Lang.getString(R.string.Tgx101OwnWhen) + ": ");
            int start = b.length();
            b.append(org.thunderdog.challegram.telegram.Tgx101OwnTime.name(org.thunderdog.challegram.telegram.Tgx101OwnTime.ruleFor(tgx101OwnKind[0], millis != 0 ? millis : tdlib.currentTimeMillis())));
            b.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), start, b.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          } else {
            int i = 0;
            for (int k = 0; k < TGX101_REPEAT_PERIODS.length; k++) if (TGX101_REPEAT_PERIODS[k] == tgx101Repeat[0]) i = k;
            b = new android.text.SpannableStringBuilder(Lang.getString(R.string.Tgx101Repeat) + ": ");
            int start = b.length();
            b.append(Lang.getString(TGX101_REPEAT_NAMES[i]));
            b.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), start, b.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          }
          pill.setText(b);
        };
        updatePill.run();
        tgx101PillRefresh[0] = updatePill;
        android.widget.FrameLayout.LayoutParams pp = new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(38f), Gravity.CENTER);
        pp.leftMargin = pp.rightMargin = Screen.dp(tgx101Own ? 16f : 56f); // own time: no bell — the pill takes the width (user 2026-11-28 «надпись обрезана»)
        pill.setLayoutParams(pp);
        pill.setOnClickListener(v -> {
          if (tgx101Own) {
            long millis = calculateDate.getLongValue();
            if (millis == 0) millis = tdlib.currentTimeMillis();
            String[] names = new String[org.thunderdog.challegram.telegram.Tgx101OwnTime.KIND_COUNT];
            for (int k = 0; k < names.length; k++) names[k] = org.thunderdog.challegram.telegram.Tgx101OwnTime.capitalized(org.thunderdog.challegram.telegram.Tgx101OwnTime.ruleFor(k, millis));
            tgx101ShowStepMenu(popupLayout, pill, names, tgx101OwnKind[0], forcedTheme, k -> {
              tgx101OwnKind[0] = k;
              listener.onCurrentIndexChanged(null, -1);
            });
            return;
          }
          if (!tdlib.hasPremium()) {
            UI.showToast(R.string.Tgx101RepeatPremium, android.widget.Toast.LENGTH_SHORT);
            return;
          }
          String[] names = new String[TGX101_REPEAT_NAMES.length];
          int checked = 0;
          for (int k = 0; k < names.length; k++) {
            names[k] = Lang.getString(TGX101_REPEAT_NAMES[k]);
            if (TGX101_REPEAT_PERIODS[k] == tgx101Repeat[0]) checked = k;
          }
          tgx101ShowStepMenu(popupLayout, pill, names, checked, forcedTheme, k -> {
            tgx101Repeat[0] = TGX101_REPEAT_PERIODS[k];
            updatePill.run();
          });
        });
        row.addView(pill);
        if (!tgx101Own) {
          final android.widget.ImageView bell = new android.widget.ImageView(context);
          bell.setScaleType(android.widget.ImageView.ScaleType.CENTER);
          final Runnable updateBell = () -> {
            bell.setImageResource(org.thunderdog.challegram.ui.Tgx101MessageMenu.outlined(tgx101Silent[0] ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_24));
            bell.setColorFilter(tgx101Silent[0] ? Theme.getColor(ColorId.iconActive) : iconColor);
            bell.setContentDescription(Lang.getString(tgx101Silent[0] ? R.string.Tgx101SendSilentOn : R.string.Tgx101SendSilentOff));
          };
          updateBell.run();
          bell.setLayoutParams(new android.widget.FrameLayout.LayoutParams(Screen.dp(52f), Screen.dp(52f), Gravity.CENTER_VERTICAL | Gravity.END));
          Views.setClickable(bell);
          bell.setOnClickListener(v -> {
            tgx101Silent[0] = !tgx101Silent[0];
            updateBell.run();
            UI.showToast(tgx101Silent[0] ? R.string.Tgx101SendSilentOn : R.string.Tgx101SendSilentOff, android.widget.Toast.LENGTH_SHORT);
          });
          row.addView(bell);
        }
        optionsWrap.addView(row);
        contentHeight += Screen.dp(56f);
      }

      Views.setClickable(sendView);
      sendView.setGravity(Gravity.CENTER);
      sendView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
      sendView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f)));
      FillingDrawable drawable = ViewSupport.setThemedBackground(sendView, ColorId.fillingPositive, forcedTheme != null ? null : this);
      drawable.setForcedTheme(forcedTheme);
      if (forcedTheme != null) {
        sendView.setTextColor(forcedTheme.getColor(ColorId.fillingPositiveContent));
      } else {
        sendView.setTextColor(Theme.getColor(ColorId.fillingPositiveContent));
        addThemeTextColorListener(sendView, ColorId.fillingPositiveContent);
      }
      contentHeight += Screen.dp(56f);
      sendView.setOnClickListener(v -> {
        long millis = tgx101SendDate.getLongValue();
        if (tdlib.currentTimeMillis() < millis) {
          popupLayout.tgx101MarkStepDone(); // a step over the schedule menu: it goes with this window
          // TGx101 (user 2026-11-20 «как будто мигает экран на мгновение», recording): the message went first and the chat
          // under the dim jumped while the sheet was still leaving — the dim went in one frame. The sheet leaves first
          popupLayout.hideWindow(true);
          if (tgx101Callback != null) {
            final int extra = tgx101Own ? org.thunderdog.challegram.telegram.Tgx101OwnTime.ruleFor(tgx101OwnKind[0], calculateDate.getLongValue()) : tgx101Repeat[0];
            UI.post(() -> tgx101Callback.onPicked(millis, extra, tgx101Silent[0]), 280);
          } else {
            UI.post(() -> callback.runWithLong(millis), 280);
          }
        }
      });
      listener.onCurrentIndexChanged(null, -1);
      optionsWrap.addView(sendView);
      return contentHeight;
    }, forcedTheme);
  }

  /** TGx101 (user 2026-11-27 «повторить должно просто появиться поверх, как в эталоне»): a small card of choices over
   *  the anchor, inside the given window — no dim of its own; a tap beside it (or Back) closes only it */
  private void tgx101ShowStepMenu (PopupLayout popupLayout, View anchor, String[] names, int checked, @Nullable ThemeDelegate forcedTheme, me.vkryl.core.lambda.RunnableInt onPick) {
    final boolean dark = forcedTheme != null ? forcedTheme.isDark() : Theme.isDark();
    final int filling = forcedTheme != null ? forcedTheme.getColor(ColorId.filling) : Theme.getColor(ColorId.filling);
    final int textColor = forcedTheme != null ? forcedTheme.getColor(ColorId.text) : Theme.textAccentColor();
    final int accent = forcedTheme != null ? forcedTheme.getColor(ColorId.textNeutral) : Theme.getColor(ColorId.textNeutral);
    final android.widget.FrameLayout catcher = new android.widget.FrameLayout(context);
    final LinearLayout card = new LinearLayout(context);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setClickable(true);
    card.setPadding(0, Screen.dp(6f), 0, Screen.dp(6f));
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setColor(dark ? me.vkryl.core.ColorUtils.fromToArgb(filling, 0xffffffff, .08f) : filling);
    final float radius = Screen.dp(16f);
    bg.setCornerRadius(radius);
    bg.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(dark));
    card.setBackground(bg);
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
      card.setElevation(Screen.dp(8f));
      card.setOutlineProvider(new android.view.ViewOutlineProvider() {
        @Override
        public void getOutline (View v, android.graphics.Outline outline) {
          outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
        }
      });
      card.setClipToOutline(true);
    }
    card.setMinimumWidth(Screen.dp(200f));
    final boolean[] closing = {false};
    final Runnable close = () -> {
      if (closing[0]) return;
      closing[0] = true;
      popupLayout.setBackListener(null);
      card.animate().cancel();
      card.animate().alpha(0f).scaleX(.92f).scaleY(.92f).setDuration(140).setInterpolator(PopupLayout.TGX101_OUT_CURVE)
        .withEndAction(() -> popupLayout.removeView(catcher)).start();
    };
    android.graphics.drawable.Drawable check = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.baseline_check_24);
    if (check != null) {
      check = check.mutate();
      check.setColorFilter(new android.graphics.PorterDuffColorFilter(accent, android.graphics.PorterDuff.Mode.SRC_IN));
    }
    for (int i = 0; i < names.length; i++) {
      final int index = i;
      TextView item = new TextView(context);
      item.setText(names[i]);
      item.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      item.setSingleLine(true);
      item.setGravity(Gravity.CENTER_VERTICAL | Lang.gravity());
      item.setPadding(Screen.dp(16f), 0, Screen.dp(14f), 0);
      boolean on = i == checked;
      item.setTextColor(on ? accent : textColor);
      if (on) {
        item.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
        item.setCompoundDrawablesWithIntrinsicBounds(null, null, check, null);
        item.setCompoundDrawablePadding(Screen.dp(12f));
      }
      RippleSupport.setTransparentSelector(item);
      item.setOnClickListener(v -> {
        if (closing[0]) return;
        onPick.runWithInt(index);
        close.run();
      });
      card.addView(item, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(46f)));
    }
    android.widget.FrameLayout.LayoutParams cp = new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.LEFT);
    catcher.addView(card, cp);
    catcher.setOnClickListener(v -> close.run());
    card.setAlpha(0f);
    card.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
      @Override
      public void onLayoutChange (View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
        card.removeOnLayoutChangeListener(this);
        int[] a = new int[2], root = new int[2];
        anchor.getLocationOnScreen(a);
        catcher.getLocationOnScreen(root);
        int w = card.getWidth(), h = card.getHeight();
        int edge = Screen.dp(12f), gap = Screen.dp(8f);
        int ax = a[0] - root[0], ay = a[1] - root[1];
        int x = Math.max(edge, Math.min(catcher.getWidth() - edge - w, ax + anchor.getWidth() / 2 - w / 2));
        int top = Screen.getStatusBarHeight() + edge;
        int y = ay - gap - h;
        boolean above = y >= top;
        if (!above) y = Math.max(top, Math.min(catcher.getHeight() - edge - h, ay + anchor.getHeight() + gap));
        card.setTranslationX(x);
        card.setTranslationY(y);
        card.setPivotX(Math.max(0, Math.min(w, ax + anchor.getWidth() / 2f - x)));
        card.setPivotY(above ? h : 0);
        card.setScaleX(.86f);
        card.setScaleY(.86f);
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200).setInterpolator(PopupLayout.TGX101_IN_CURVE).start();
      }
    });
    popupLayout.addView(catcher, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    popupLayout.setBackListener((fromTop, commit) -> {
      if (commit) close.run();
      return true;
    });
  }

  // Other

  @Override
  public final BaseActivity context () {
    return context;
  }

  @Override
  public final Tdlib tdlib () {
    return tdlib;
  }

  public final int tdlibId () {
    return tdlib != null ? tdlib.id() : TdlibAccount.NO_ID;
  }

  public final TooltipOverlayView.TooltipInfo showErrorTooltip (View view, CharSequence text) {
    return showTooltip(view, R.drawable.baseline_error_24, text);
  }

  public final TooltipOverlayView.TooltipInfo showWarningTooltip (View view, CharSequence text) {
    return showTooltip(view, R.drawable.baseline_warning_24, text);
  }

  public final TooltipOverlayView.TooltipInfo showInfoTooltip (View view, CharSequence text) {
    return showTooltip(view, R.drawable.baseline_info_24, text);
  }

  public final TooltipOverlayView.TooltipInfo showTooltip (View view, @DrawableRes int icon, CharSequence text) {
    return context.tooltipManager()
      .builder(view)
      .show(this, tdlib, icon, text);
  }

  public final void openTdlibLogs (int testerLevel, Crash crashInfo) {
    showWarning(Lang.getMarkdownString(this, R.string.TdlibLogsWarning), proceed -> {
      if (proceed) {
        SettingsBugController c = new SettingsBugController(context, tdlib);
        c.setArguments(new SettingsBugController.Args(SettingsBugController.Section.TDLIB, crashInfo).setTesterLevel(testerLevel));
        navigateTo(c);
      }
    });
  }

  public final void openExperimentalSettings (int testerLevel) {
    showWarning(Lang.getMarkdownStringSecure(this, R.string.ExperimentalSettingsWarning), proceed -> {
      if (proceed) {
        SettingsBugController c = new SettingsBugController(context, tdlib);
        c.setArguments(new SettingsBugController.Args(SettingsBugController.Section.EXPERIMENTS).setTesterLevel(testerLevel));
        navigateTo(c);
      }
    });
  }

  private CancellableRunnable pendingActivityRestart;

  public final void cancelPendingActivityRestart () {
    if (pendingActivityRestart != null) {
      pendingActivityRestart.cancel();
      pendingActivityRestart = null;
    }
  }

  public final void scheduleActivityRestart () {
    cancelPendingActivityRestart();
    pendingActivityRestart = new CancellableRunnable() {
      @Override
      public void act () {
        pendingActivityRestart = null;
        context.recreate();
      }
    };
    pendingActivityRestart.removeOnCancel(UI.getAppHandler());
    UI.getAppHandler().postDelayed(pendingActivityRestart, 300L);
  }

  public final boolean isSameTdlib (@NonNull Tdlib tdlib) {
    return tdlibId() == tdlib.id(); // && this.tdlib.isDebug() == tdlib.isDebug();
  }

  public final boolean isSameAccount (@NonNull TdlibAccount account) {
    return tdlibId() == account.id; // && tdlib.isDebug() == account.debug;
  }

  public boolean isFocused () {
    return (flags & FLAG_FOCUSED) != 0;
  }

  public boolean isPaused () {
    return (flags & FLAG_PAUSED) != 0;
  }

  /** TGx101 (user 2026-12-14 «переключение вкладок как в эталоне»): a bottom menu tab's screen is kept ready while its
   *  tab is left — the navigation takes it off the stack without destroying it; its owner destroys it for good */
  public boolean tgx101KeepAlive;

  /** what the navigation calls for a screen it takes off for good: a kept tab screen stays */
  public final void tgx101DestroyFromNavigation () {
    if (isDestroyed()) return;
    if (tgx101KeepAlive) {
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("tabs: " + getClass().getSimpleName() + " kept ready");
      return;
    }
    destroy();
  }

  /** TGx101: «back» in the header is held; true — the screen has something for it */
  public boolean tgx101HoldBack (View back) {
    return false;
  }

  public boolean isDestroyed () {
    return (flags & FLAG_DESTROYED) != 0;
  }

  public boolean isIntercepted () {
    return false;
  }

  public boolean canSlideBackFrom (NavigationController navigationController, float x, float y) {
    return true;
  }

  public void dismissIntercept () { }

  public boolean getKeyboardState () {
    return (flags & FLAG_KEYBOARD_STATE) != 0;
  }

  /** TGx101: the «keep the keyboard» request is for one blur (opening scheduled messages); once the controller is
   * focused again it is dropped — left set, a later swipe back to the chat list kept the keyboard over the list */
  protected final void tgx101DropPreventHideKeyboard () {
    if ((flags & FLAG_PREVENT_KEYBOARD_HIDE) != 0) {
      setFlags(this.flags & ~FLAG_PREVENT_KEYBOARD_HIDE);
    }
  }

  protected final void preventHideKeyboardOnBlur () {
    setFlags(this.flags | FLAG_PREVENT_KEYBOARD_HIDE);
  }

  public final @Nullable View getWrapUnchecked () {
    return contentView;
  }

  @Override
  public final View getValue () {
    if (contentView == null) {
      contentView = onCreateView(context());
      contentView.setTag(this);
      tgx101ApplyPlayerPad();
      if (tdlib != null) {
        tdlib.incrementUiReferenceCount();
      }
      subscribeToNeededUpdates();
    }
    return contentView;
  }

  public static @Nullable ViewController<?> findRoot (View view) {
    ViewController<?> result = null;
    while (view != null) {
      Object tag = view.getTag();
      if (tag instanceof ViewController<?>) {
        result = (ViewController<?>) tag;
      }
      ViewParent parent = view.getParent();
      if (parent instanceof View) {
        view = (View) parent;
      } else {
        break;
      }
    }
    return result;
  }

  public static @Nullable ViewController<?> findAncestor (View view) {
    while (view != null) {
      Object tag = view.getTag();
      if (tag instanceof ViewController<?>) {
        return (ViewController<?>) tag;
      }
      ViewParent parent = view.getParent();
      if (parent instanceof View) {
        view = (View) parent;
      } else {
        break;
      }
    }
    return null;
  }

  protected abstract View onCreateView (Context context);

  @CallSuper
  public boolean saveInstanceState (Bundle outState, String keyPrefix) {
    return false;
  }

  @CallSuper
  public boolean restoreInstanceState (Bundle in, String keyPrefix) {
    return false;
  }

  @CallSuper
  public void onActivityPause () {
    int flags = this.flags;
    flags &= ~FLAG_KEYBOARD_SHOWN;
    flags |= FLAG_PAUSED;
    setFlags(flags);
  }

  @CallSuper
  public void onActivityResume () {
    if (lockFocusView != null && lockFocusView.isEnabled() && isPaused() && (flags & FLAG_KEYBOARD_SHOWN) == 0 && navigationController != null && !navigationController.isAnimating()) {
      if (((flags & FLAG_LOCK_ALWAYS) != 0 || (flags & FLAG_KEYBOARD_STATE) != 0) && !context.isPasscodeShowing() && !context.isWindowPopupShowing() && !context.tgx101KeyboardRestoreBlocked()) {
        setFlags(flags | FLAG_KEYBOARD_SHOWN);
        UI.showKeyboardDelayed(lockFocusView);
      } else {
        Keyboard.hide(lockFocusView);
      }
    }
    setFlags(flags & (~FLAG_PAUSED));
  }

  @CallSuper
  public final void onActivityPermissionResult (int code, boolean granted) { }

  @CallSuper
  public final void onActivityDestroy () {
    if (!isDestroyed()) {
      destroy();
    }
  }

  @CallSuper
  public void onConfigurationChanged (Configuration newConfig) {
    /*View customHeader = getCustomHeaderCell();
    if (customHeader != null && customHeader instanceof ComplexHeaderView) {
      ((ComplexHeaderView) customHeader).rebuildLayout();
    }*/
  }

  public final boolean inMultiWindowMode () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      return context.isInMultiWindowMode();
    }
    return false;
  }

  @CallSuper
  public void onMultiWindowModeChanged (boolean inMultiWindowMode) { }

  @CallSuper
  public boolean onKeyboardStateChanged (boolean visible) {
    View currentPopup = context.getCurrentPopupWindow();
    if (currentPopup != null && !(currentPopup instanceof Keyboard.OnStateChangeListener)) {
      currentPopup = null;
    }

    if (visible) {
      if ((flags & FLAG_KEYBOARD_STATE) != 0) {
        return false;
      }
      if (currentPopup != null) {
        ((Keyboard.OnStateChangeListener) currentPopup).closeAdditionalKeyboards();
      }
      setFlags(flags | FLAG_KEYBOARD_STATE);
    } else {
      if ((flags & FLAG_KEYBOARD_STATE) == 0) {
        return false;
      }
      setFlags(flags & (~FLAG_KEYBOARD_STATE));
    }
    if (currentPopup != null) {
      ((Keyboard.OnStateChangeListener) currentPopup).onKeyboardStateChanged(visible);
    }
    if (!visible && lockFocusView != null && lockFocusView instanceof MaterialEditText/* && ((MaterialEditText) lockFocusView).getText().length() == 0*/) {
      final boolean prevFocusable = lockFocusView.isFocusable();
      final boolean prevFocusableInTouchMode = lockFocusView.isFocusableInTouchMode();
      lockFocusView.setFocusable(false);
      lockFocusView.setFocusableInTouchMode(false);
      lockFocusView.clearFocus();

      context.requestBlankFocus();

      lockFocusView.setFocusable(prevFocusable);
      lockFocusView.setFocusableInTouchMode(prevFocusableInTouchMode);
    }
    return true;
  }

  public void onPrepareToDismissPopup () {
    hideSoftwareKeyboard();
    // Called from PopupLayout
  }

  protected boolean needPreventiveKeyboardHide () {
    return false;
  }

  @CallSuper
  public void onPrepareToShow () {
    if (inSearchMode()) {
      if ((flags & FLAG_PREVENT_LEAVING_SEARCH_MODE) == 0 && allowLeavingSearchMode()) {
        // TODO move this hacky-driven state reset to onCleanAfterHide?
        if (headerView != null && navigationController != null && navigationController.getStack().getCurrent() == this && headerView.getCurrentTransformMode() == HeaderView.TRANSFORM_MODE_SEARCH) {
          // headerView.closeSearchMode(false, null);
          // Do nothing.
          // Reset state only if we are exiting the next screen to this one.
        } else {
          setSearchTransformFactor(0f, false);
          onLeaveSearchMode();
          leaveSearchMode();
        }
      }
    }
  }

  @CallSuper
  public void onCleanAfterHide () { }

  public interface AttachListener {
    void onAttachStateChanged (ViewController<?> context, NavigationController navigation, boolean isAttached);
  }

  private ReferenceList<AttachListener> attachListeners;

  public final boolean getAttachState () {
    return (flags & FLAG_ATTACH_STATE) != 0;
  }

  public final void addAttachStateListener (AttachListener listener) {
    if (attachListeners == null) {
      attachListeners = new ReferenceList<>();
    }
    attachListeners.add(listener);
  }

  public final void removeAttachStateListener (AttachListener listener) {
    if (attachListeners != null) {
      attachListeners.remove(listener);
    }
  }

  public final void onAttachStateChanged (NavigationController navigation, boolean isAttached) {
    boolean nowIsAttached = (this.flags & FLAG_ATTACH_STATE) != 0;
    if (nowIsAttached != isAttached) {
      setFlags(BitwiseUtils.setFlag(this.flags, FLAG_ATTACH_STATE, isAttached));
      if (attachListeners != null) {
        for (AttachListener listener : attachListeners) {
          listener.onAttachStateChanged(this, navigation, isAttached);
        }
      }
    }
  }

  protected boolean allowLeavingSearchMode () {
    return true;
  }

  public void onAfterShow () { }

  public void onRequestPermissionResult (int requestCode, boolean success) { }

  private @Nullable List<LocaleChanger> localeChangers;

  protected int bindLocaleChanger (LocaleChanger localeChanger) {
    if (localeChangers == null) {
      localeChangers = new ArrayList<>();
    }
    localeChangers.add(localeChanger);
    return localeChanger.getResource();
  }

  protected @StringRes int bindLocaleChanger (@StringRes int resource, TextView item, boolean isHint, boolean isMedium) {
    return bindLocaleChanger(new LocaleChanger(resource, item, isHint, isMedium));
  }

  /*@Deprecated
  @CallSuper
  public void onLocaleChange () {
    if (localeChangers != null) {
      for (LocaleChanger changer : localeChangers) {
        changer.onLocaleChange();
      }
    }
  }*/

  protected final void updateSettingView (SettingView v, ListItem item, boolean isUpdate) {
    boolean value = Settings.instance().getNewSetting(item.getLongId());
    if (item.getBoolValue())
      value = !value;
    v.getToggler().setRadioEnabled(value, isUpdate);
  }

  protected final void handleSettingClick (View v, SettingsAdapter adapter) {
    applySettingToggle((ListItem) v.getTag(), adapter.toggleView(v));
  }

  // For controllers whose onClick already called adapter.toggleView(v)
  protected final void applySettingToggle (ListItem item, boolean toggleResult) {
    boolean value = toggleResult;
    if (item.getBoolValue())
      value = !value;
    Settings.instance().setNewSetting(item.getLongId(), value);
    if (value && item.getLongId() == Settings.SETTING_FLAG_DOWNLOAD_BETAS) {
      context().appUpdater().checkForUpdates();
    }
    if (item.getLongId() == Settings.SETTING_FLAG_KEEP_ALIVE_CONNECTION) {
      KeepAliveService.sync(context());
      org.thunderdog.challegram.telegram.TdlibManager.instance().tgx101Wake("the background connection changed"); // TGx101
      if (value) {
        KeepAliveService.requestIgnoreBatteryOptimizations(context());
      }
    }
    if (item.getLongId() == Settings.SETTING_FLAG_WRITE_CONTACTS_TO_PHONEBOOK) {
      if (value) {
        TdlibPhoneBookSync.instance().enable(context(), tdlib);
      } else {
        TdlibPhoneBookSync.instance().disable(context());
      }
    }
  }

  protected void onFocusStateChanged () { }

  public interface FocusStateListener {
    void onFocusStateChanged (ViewController<?> c, boolean isFocused);
  }

  private List<FocusStateListener> focusStateListeners;

  public final void addOneShotFocusListener (Runnable onFocus) {
    if (isFocused()) {
      onFocus.run();
      return;
    }
    addFocusListener(new FocusStateListener() {
      @Override
      public void onFocusStateChanged (ViewController<?> c, boolean isFocused) {
        if (isFocused) {
          onFocus.run();
          removeFocusListener(this);
        }
      }
    });

  }

  public final void addFocusListener (FocusStateListener listener) {
    if (focusStateListeners == null) {
      focusStateListeners = new ArrayList<>();
    }
    if (!focusStateListeners.contains(listener)) {
      focusStateListeners.add(listener);
    }
  }

  public final void removeFocusListener (FocusStateListener listener) {
    if (focusStateListeners != null) {
      focusStateListeners.remove(listener);
    }
  }

  private void notifyFocusChanged (boolean isFocused) {
    if (focusStateListeners != null) {
      final int size = focusStateListeners.size();
      for (int i = size - 1; i >= 0; i--) {
        focusStateListeners.get(i).onFocusStateChanged(this, isFocused);
      }
    }
  }

  /** TGx101: the header grows into a tall one on the way in (a profile) — its transition is given more time */
  public boolean tgx101TallHeaderTransition () {
    return false;
  }

  @CallSuper
  public void onFocus () {
    org.thunderdog.challegram.ui.Tgx101Bird.sync(this); // TGx101: the window's one bird — here or not on this screen
    RootDrawable.tgx101SidesChanged(context);
    int flags = this.flags;
    flags |= FLAG_FOCUSED;
    flags &= ~FLAG_PREVENT_LEAVING_SEARCH_MODE;
    setFlags(flags);
    if (lockFocusView != null && lockFocusView.isEnabled() && (flags & FLAG_KEYBOARD_SHOWN) == 0) {
      if ((flags & FLAG_LOCK_ALWAYS) != 0) {
        setFlags(this.flags | FLAG_KEYBOARD_SHOWN);
        Keyboard.show(lockFocusView);
        UI.showKeyboardDelayed(lockFocusView);
      }
    } else {
      getValue().requestFocus();
    }
    trackUserActivity();
    onFocusStateChanged();
    notifyFocusChanged(true);
    org.thunderdog.challegram.Tgx101DiagHooks.onControllerFocus(this, true); // TGx101: diagnostics builds only
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) context.tgx101LogWindowState("screen", false); // only when it changed
    context.addKeyEventListener(this);
    if (tdlib != null && tdlib.isUnauthorized() &&
      (!context.hasTdlib() || context.currentTdlib() != tdlib)) {
      context.setScreenTdlib(tdlib);
    }
    if (Config.ENABLE_TEST_HOOKS) {
      updateScreenMarker();
    }
  }

  private void releaseScreenTdlib () {
    if (tdlib != null && context.screenTdlib() == tdlib) {
      context.setScreenTdlib(null);
    }
  }

  protected final void trackUserActivity () {
    Passcode.instance().trackUserActivity(false);
  }

  @CallSuper
  public void onBlur () {
    int flags = this.flags;
    flags &= ~FLAG_FOCUSED;
    if (lockFocusView != null && lockFocusView.isEnabled() && ((flags & FLAG_IN_SEARCH_MODE) != 0 || (flags & FLAG_KEYBOARD_SHOWN) != 0 || (flags & FLAG_KEYBOARD_STATE) != 0)) {
      flags &= ~FLAG_KEYBOARD_SHOWN;
      if ((flags & FLAG_PREVENT_KEYBOARD_HIDE) != 0) {
        flags &= ~FLAG_PREVENT_KEYBOARD_HIDE;
      } else {
        Keyboard.hide(lockFocusView);
      }
    }
    setFlags(flags);
    onFocusStateChanged();
    notifyFocusChanged(false);
    context.removeKeyEventListener(this);
    releaseScreenTdlib();
  }

  @CallSuper
  public void hideSoftwareKeyboard () {
    if (inSearchMode()) {
      Keyboard.hide(searchHeaderView.editView());
    }
    if (lockFocusView != null) {
      Keyboard.hide(lockFocusView);
    }
    // children
  }

  @Override
  public boolean onKeyDown (int keyCode, KeyEvent event) {
    // override in children
    return false;
  }

  @Override
  public boolean onKeyUp (int keyCode, KeyEvent event) {
    // override in children
    return false;
  }

  public boolean allowPopupInterruption () {
    return false;
  }

  public boolean closeSearchModeByBackPress (boolean fromTop, boolean commit) {
    return false;
  }

  @CallSuper
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    return false;
  }

  public boolean needPassBackPressToActivity (boolean fromTop) {
    return false;
  }

  public boolean allowLayerTypeChanges () {
    return true;
  }

  public View getNavigationLayerView () {
    return getValue();
  }

  public boolean preventRootInteractions () {
    return false;
  }

  public CharSequence getName () {
    return name;
  }

  public abstract int getId ();

  public final void setName (int string) {
    setName(Lang.getString(string));
  }

  public boolean passNameToHeader () {
    return false;
  }

  public final void setName (CharSequence name) {
    this.name = name;
    if (headerView != null && passNameToHeader()) {
      headerView.updateTextTitle(getId(), name);
    }
  }

  // int lastPaddingTop = -1;

  /*public void setPaddingTop (int top) {
    *//*if (top != lastPaddingTop) {
      lastPaddingTop = top;
      applyOffset(lastPaddingTop);
    }*//*
  }

  public void setClipToPadding (boolean clipToPadding) {
    applyClipOffset(clipToPadding);
  }

  public void applyOffset (int paddingTop) {
    getWrap().setPadding(0, paddingTop, 0, 0);
  }

  public void applyClipOffset (boolean clipOffset) {
    if (getWrap() instanceof ViewGroup) {
      ((ViewGroup) getWrap()).setClipToPadding(clipOffset);
    }
  }*/

  private ArrayList<Destroyable> destroyListeners;

  public final void addDestroyListener (Destroyable delegate) {
    if (delegate != null) {
      if (destroyListeners == null) {
        destroyListeners = new ArrayList<>();
      }
      destroyListeners.add(delegate);
    }
  }

  public final void removeDestroyListener (Destroyable delegate) {
    if (delegate != null && destroyListeners != null) {
      destroyListeners.remove(delegate);
    }
  }

  protected final View newStartupMarker () {
    return newTestMarker(R.id.startup_marker);
  }

  private View newTestMarker (@IdRes int id) {
    View marker = new View(context) {
      @Override
      public boolean onTouchEvent (MotionEvent event) {
        return false;
      }
    };
    marker.setId(id);
    marker.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    marker.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
    return marker;
  }

  private void updateScreenMarker () {
    ViewGroup rootView = context.getRootView();
    View marker = rootView.findViewById(R.id.screen_marker);
    if (marker == null) {
      marker = newTestMarker(R.id.screen_marker);
      rootView.addView(marker);
    }
    String screenName;
    try {
      screenName = context.getResources().getResourceEntryName(getId());
    } catch (Throwable t) {
      screenName = getClass().getSimpleName();
    }
    marker.setContentDescription(screenName);
  }

  @Override
  public final void performDestroy () {
    destroy();
  }

  @CallSuper
  public void destroy () {
    if ((flags & FLAG_DESTROYED) == 0) {
      setFlags(flags | FLAG_DESTROYED);
      org.thunderdog.challegram.ui.Tgx101Bird.forget(this);
      if (localeChangers != null) {
        localeChangers.clear();
      }
      if (contentView != null && tdlib != null) {
        tdlib.decrementUiReferenceCount();
      }
      if (isFocused()) {
        // The next screen of a login, e.g. the password's, destroys the code's in its onFocus
        releaseScreenTdlib();
      }
      unsubscribeFromControllerUpdates();
      View view = getCustomHeaderCell();
      if (view instanceof Destroyable) {
        ((Destroyable) view).performDestroy();
      }
      resetScheduledAnimation();
      if (destroyListeners != null) {
        for (Destroyable destroyable : destroyListeners) {
          destroyable.performDestroy();
        }
      }
    } else {
      Log.bug("Controller is already destroyed: name: %s, class: %s", name, this.getClass().getName());
    }
  }

  // Chat context

  /**
   * @return true if current screen should be shown only when there is no authorization
   */
  public boolean isUnauthorized () {
    return false;
  }

  /**
   * Describes the chatId the current ViewController<?> instance belongs to
   * */
  public long getChatId () {
    return 0;
  }

  // Custom camera utils

  public static class CameraOpenOptions {
    public @Nullable View anchorView;
    public boolean noTrace;
    public boolean allowSystem = true;
    public boolean optionalMicrophone = false;
    public int mode;
    public boolean ignoreAnchor;
    public CameraController.ReadyListener readyListener;
    public CameraController.QrCodeListener qrCodeListener;
    public @StringRes int qrModeSubtitle;
    public boolean qrModeDebug;
    public @AvatarPickerMode int avatarPickerMode;

    public MediaViewDelegate delegate;
    public MediaSelectDelegate selectDelegate;
    public MediaSendDelegate sendDelegate;

    public CameraOpenOptions anchor (View anchorView) {
      this.anchorView = anchorView;
      return this;
    }

    public CameraOpenOptions readyListener (CameraController.ReadyListener readyListener) {
      this.readyListener = readyListener;
      return this;
    }

    public CameraOpenOptions qrCodeListener (CameraController.QrCodeListener qrCodeListener) {
      this.qrCodeListener = qrCodeListener;
      return this;
    }

    public CameraOpenOptions ignoreAnchor (boolean ignoreAnchor) {
      this.ignoreAnchor = ignoreAnchor;
      return this;
    }

    public CameraOpenOptions noTrace (boolean noTrace) {
      this.noTrace = noTrace;
      return this;
    }

    public CameraOpenOptions mode (int mode) {
      this.mode = mode;
      return this;
    }

    public CameraOpenOptions qrModeSubtitle (@StringRes int qrModeSubtitle) {
      this.qrModeSubtitle = qrModeSubtitle;
      return this;
    }

    public CameraOpenOptions allowSystem (boolean allowSystem) {
      this.allowSystem = allowSystem;
      return this;
    }

    public CameraOpenOptions setAvatarPickerMode (@AvatarPickerMode int avatarPickerMode) {
      this.avatarPickerMode = avatarPickerMode;
      return this;
    }

    public CameraOpenOptions setMediaEditorDelegates (MediaViewDelegate delegate, MediaSelectDelegate selectDelegate, MediaSendDelegate sendDelegate) {
      this.delegate = delegate;
      this.selectDelegate = selectDelegate;
      this.sendDelegate = sendDelegate;
      return this;
    }

    public CameraOpenOptions optionalMicrophone (boolean optionalMicrophone) {
      this.optionalMicrophone = optionalMicrophone;
      return this;
    }

    public CameraOpenOptions qrModeDebug (boolean qrModeDebug) {
      this.qrModeDebug = qrModeDebug;
      return this;
    }
  }

  protected final void openInAppCamera () {
    openInAppCamera(new CameraOpenOptions());
  }

  public final void openInAppCamera (@NonNull CameraOpenOptions options) {
    if (options.allowSystem && Settings.instance().getCameraType() == Settings.CAMERA_TYPE_SYSTEM) {
      showOptions(null, new int[] {R.id.btn_takePhoto, R.id.btn_takeVideo}, new String[] {Lang.getString(R.string.TakePhoto), Lang.getString(R.string.TakeVideo)}, null, new int[] {R.drawable.baseline_camera_alt_24, R.drawable.baseline_videocam_24}, (itemView, id) -> {
        if (id == R.id.btn_takePhoto) {
          Intents.openCamera(context, options.noTrace, false);
        } else if (id == R.id.btn_takeVideo) {
          Intents.openCamera(context, options.noTrace, true);
        }
        return true;
      });
    } else {
      openCustomCamera(options.ignoreAnchor(getKeyboardState()));
    }
  }

  private boolean openCustomCamera (CameraOpenOptions options) {
    return context.openCameraByTap(options);
  }

  // Force touch

  public final void setInForceTouchMode (boolean inForceTouchMode) {
    if (isInForceTouchMode() != inForceTouchMode) {
      setFlags(BitwiseUtils.setFlag(this.flags, FLAG_IN_FORCE_TOUCH_MODE, inForceTouchMode));
      onForceTouchModeChanged(inForceTouchMode);
    }
  }

  public final boolean isInForceTouchMode () {
    return (flags & FLAG_IN_FORCE_TOUCH_MODE) != 0;
  }

  public final boolean wouldMaximizeFromPreview () {
    return (flags & FLAG_MAXIMIZING) != 0;
  }

  public final void maximizeFromPreviewIfNeeded (float y, float startY) {
    if ((flags & FLAG_MAXIMIZING) != 0 || boundForceTouchView == null || boundForceTouchView.isAnimatingReveal()) {
      return;
    }
    int startDistanceToList = boundForceTouchView.getDistanceToButtonsList(startY);
    float d = (y - startY + startDistanceToList);
    float maximizeFactor = /*hasInteractedWithContent() ||*/ d >= 0 ? 0f : MathUtils.clamp(-d / (float) Screen.dp(64f));
    if (maximizeFactor == 1f) {
      maximizeFromPreview();
    } else if (boundForceTouchView != null) {
      boundForceTouchView.setBeforeMaximizeFactor(maximizeFactor);
    }
  }

  public final void maximizeFromPreview () {
    if (isInForceTouchMode() && (flags & FLAG_MAXIMIZING) == 0) {
      setFlags(flags | FLAG_MAXIMIZING);
      UI.forceVibrate(getValue(), false);
      context.closeForceTouch();
    }
  }

  public boolean wouldHideKeyboardInForceTouchMode () {
    return true;
  }

  protected void onForceTouchModeChanged (boolean inForceTouchMode) {
    // Override
  }

  /** TGx101: the floating capsule at the bottom of this screen (bottom menu / message field) for the seamless transition */
  public @Nullable View tgx101BottomCapsule () {
    return null;
  }

  protected void onTranslationChanged (float newTranslationX) {
    // Override
  }

  protected void onCreatePopupLayout (PopupLayout popupLayout) {
    // Override
  }

  @Override
  public void onPrepareToExitForceTouch (ForceTouchView.ForceTouchContext context) {
    onBlur();
  }

  @Override
  public void onPrepareToEnterForceTouch (ForceTouchView.ForceTouchContext context) {
    onPrepareToShow();
  }

  @Override
  public void onCompletelyShownForceTouch (ForceTouchView.ForceTouchContext context) {
    onFocus();
  }

  @Override
  public void onDestroyForceTouch (ForceTouchView.ForceTouchContext context) {
    onCleanAfterHide();
    destroy();
  }

  private @Nullable ForceTouchView boundForceTouchView;

  public ForceTouchView forceTouchView () {
    return boundForceTouchView;
  }

  public final void setBoundForceTouchView (@NonNull ForceTouchView forceTouchView) {
    this.boundForceTouchView = forceTouchView;
  }

  // Disabling screenshot

  private List<FutureBool> disallowScreenshotReasons;

  public void addDisallowScreenshotReason (FutureBool reason) {
    if (disallowScreenshotReasons == null) {
      disallowScreenshotReasons = new ArrayList<>();
    }
    disallowScreenshotReasons.add(reason);
  }

  public boolean shouldDisallowScreenshots () {
    if (disallowScreenshotReasons != null) {
      for (FutureBool reason : disallowScreenshotReasons) {
        if (reason.getBoolValue()) {
          return true;
        }
      }
    }
    return false;
  }

  // Drag-n-Drop

  private View thumbnailContentView;

  public View onCreateThumbnailView (Context context) {
    throw new RuntimeException("Stub!");
  }

  public View getThumbnailWrap () {
    if (thumbnailContentView == null) {
      thumbnailContentView = onCreateThumbnailView(context());
    }
    return thumbnailContentView;
  }

  private boolean forceFadeModeOnce;

  public final void forceFastAnimationOnce () {
    forceFadeModeOnce = true;
  }


  public interface SearchEditTextDelegate {
    @NonNull View view();
    @NonNull HeaderEditText editView();
  }

}
