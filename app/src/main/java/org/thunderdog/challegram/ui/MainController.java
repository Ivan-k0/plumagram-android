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
 * File created on 27/05/2017
 */
package org.thunderdog.challegram.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;
import android.os.SystemClock;
import android.provider.ContactsContract;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.AnyThread;
import androidx.annotation.CheckResult;
import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.Px;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.collection.SparseArrayCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.os.CancellationSignal;
import androidx.core.util.ObjectsCompat;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.MainActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.dialogs.SearchManager;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.filegen.PhotoGenerationInfo;
import org.thunderdog.challegram.filegen.VideoGenerationInfo;
import org.thunderdog.challegram.loader.ImageReader;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.widget.Tgx101NavCapsule;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MenuMoreWrap;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.OverlayButtonWrap;
import org.thunderdog.challegram.navigation.RecyclerViewProvider;
import org.thunderdog.challegram.navigation.SettingsWrap;
import org.thunderdog.challegram.navigation.SettingsWrapBuilder;
import org.thunderdog.challegram.navigation.ToggleHeaderView2;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.navigation.ViewPagerController;
import org.thunderdog.challegram.navigation.ViewPagerHeaderViewCompact;
import org.thunderdog.challegram.navigation.ViewPagerTopView;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.sync.SyncAdapter;
import org.thunderdog.challegram.telegram.ChatFilter;
import org.thunderdog.challegram.telegram.TdlibChatListSlice;
import org.thunderdog.challegram.telegram.ChatFolderStyle;
import org.thunderdog.challegram.telegram.ChatFoldersListener;
import org.thunderdog.challegram.telegram.CounterChangeListener;
import org.thunderdog.challegram.telegram.GlobalCountersListener;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibCounter;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.telegram.TdlibOptionListener;
import org.thunderdog.challegram.telegram.TdlibSettingsManager;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.PropertyId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.TGMimeType;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Passcode;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Test;
import org.thunderdog.challegram.util.AppUpdater;
import org.thunderdog.challegram.util.FeatureAvailability;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.util.text.Counter;
import org.thunderdog.challegram.util.text.IconSpan;
import org.thunderdog.challegram.util.text.TextColorSet;
import org.thunderdog.challegram.widget.BubbleLayout;
import org.thunderdog.challegram.widget.FillingSpace;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.ShadowView;
import org.thunderdog.challegram.widget.SnackBar;
import org.thunderdog.challegram.widget.ViewPager;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.ObjectUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.collection.LongSparseIntArray;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.FutureBool;
import tgx.td.ChatId;
import tgx.td.ChatPosition;
import tgx.td.Td;
import tgx.td.TdConstants;

public class MainController extends ViewPagerController<Void> implements Menu, MoreDelegate, OverlayButtonWrap.Callback, TdlibOptionListener, AppUpdater.Listener, ChatFoldersListener, GlobalCountersListener, Settings.ChatFolderSettingsListener {
  private static final long MAIN_PAGER_ITEM_ID = Long.MIN_VALUE;
  private static final long ARCHIVE_PAGER_ITEM_ID = Long.MIN_VALUE + 1;
  private static final long INVALID_PAGER_ITEM_ID = Long.MAX_VALUE;
  private static final int NO_PENDING_FILTER = -1;

  public MainController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  // TGx101: selecting chats keeps the header's colours, as selecting messages does — the bars under it are in that colour
  @Override
  protected boolean tgx101SelectInHeaderColor () {
    return org.thunderdog.challegram.unsorted.Settings.instance().tgx101PinnedHeader();
  }

  @Override
  public int getId () {
    return R.id.controller_main;
  }

  private FrameLayoutFix mainWrap;
  private FrameLayoutFix pagerWrap;
  private OverlayButtonWrap composeWrap;
  private org.thunderdog.challegram.widget.Tgx101NavCapsule tgx101Capsule;

  @Override
  protected View onCreateView (Context context) {
    org.thunderdog.challegram.data.Tgx101SavedStore.ensureListener(); // TGx101: the «Saved» banner from app start
    org.thunderdog.challegram.ui.Tgx101FolderShare.init();
    tdlib.awaitInitialization(() -> {
      org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib); // subscribes to this account's Saved chat
      org.thunderdog.challegram.tool.UI.post(() -> org.thunderdog.challegram.ui.Tgx101FolderShare.resumeAll(tdlib), 5000); // a shared folder's copying goes on
    });
    initPagerSections();
    View view = super.onCreateView(context);
    tgx101SetupVeil(context, view);
    return view;
  }

  // TGx101 (approved mockup «Шапки списка и Хранилища», А without the title row; test builds): the folders' chats run on
  // under the header, which turns into the chat screen's veil once they do; a short eased fade continues it below
  private @Nullable View tgx101VeilTail;
  private float tgx101TailVeil;

  private void tgx101SetupVeil (Context context, View view) {
    if (!BuildConfig.TGX101_TEST || !org.thunderdog.challegram.navigation.Tgx101Veil.ENABLED || !(view instanceof ViewGroup)) return;
    int shift = HeaderView.getSize(true);
    ViewGroup.LayoutParams lp = view.getLayoutParams();
    if (!(lp instanceof ViewGroup.MarginLayoutParams)) {
      lp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
      view.setLayoutParams(lp);
    }
    ((ViewGroup.MarginLayoutParams) lp).topMargin = -shift; // the chats' lists keep this room on top (ChatsController)
    view.setWillNotDraw(true); // the pager's band under the header would show through the veil
    tgx101VeilTail = new View(context) {
      private final android.graphics.Paint paint = new android.graphics.Paint();
      private android.graphics.Shader fade;
      private int fadeColor;

      @Override
      protected void onDraw (android.graphics.Canvas c) {
        if (tgx101TailVeil <= 0f) return;
        int color = Theme.headerColor();
        if (fade == null || fadeColor != color) {
          fadeColor = color;
          fade = org.thunderdog.challegram.navigation.Tgx101Veil.fade(color, 0);
        }
        paint.setShader(fade);
        paint.setAlpha((int) (255 * tgx101TailVeil));
        c.drawRect(0, 0, getWidth(), org.thunderdog.challegram.navigation.Tgx101Veil.fadeHeight(), paint);
      }
    };
    tgx101VeilTail.setWillNotDraw(false);
    FrameLayoutFix.LayoutParams tp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, org.thunderdog.challegram.navigation.Tgx101Veil.fadeHeight(), Gravity.TOP);
    tp.topMargin = shift;
    ((ViewGroup) view).addView(tgx101VeilTail, tp);
  }

  private @Nullable ChatsController tgx101CurrentChats () {
    ViewController<?> c = getCachedControllerForPosition(getCurrentPagerItemPosition());
    return c instanceof ChatsController ? (ChatsController) c : null;
  }

  @Override
  public float tgx101HeaderVeil () {
    if (!BuildConfig.TGX101_TEST || !org.thunderdog.challegram.navigation.Tgx101Veil.ENABLED || inSearchMode() || inSelectMode()) return 0f;
    ChatsController chats = tgx101CurrentChats();
    return chats != null ? chats.tgx101VeilValue() : 0f;
  }

  @Override
  public boolean tgx101HeaderShadowHidden () {
    ChatsController chats = BuildConfig.TGX101_TEST && org.thunderdog.challegram.navigation.Tgx101Veil.ENABLED ? tgx101CurrentChats() : null;
    return chats != null && chats.tgx101StoriesUnderHeader();
  }

  /** a folder's list scrolled or another folder came: the header and its fade follow */
  public void tgx101UpdateVeil () {
    if (tgx101VeilTail == null) return;
    float veil = tgx101HeaderVeil();
    if (tgx101TailVeil != veil) {
      tgx101TailVeil = veil;
      tgx101VeilTail.invalidate();
    }
    NavigationController navigation = navigationController();
    if (navigation != null && navigation.getHeaderView() != null) navigation.getHeaderView().invalidate();
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    if (composeWrap != null) {
      checkComposeWrapPaddings();
    }
    Views.setPaddingBottom(updateSnackBar, extraBottomInsetWithoutIme);
    updateBottomBarMargins();
    checkMargins();
  }

  private void updateBottomBarMargins () {
    if (bottomBar != null) {
      int height = Math.round(extraBottomInsetWithoutIme * (1f - (updateSnackBar != null ? updateSnackBar.getVisibilityFactor() : 0)));
      Views.setBottomMargin(bottomBar, height);
      bottomBarSpace.setLayoutHeight(height, true);
    }
  }

  @Override
  protected void onCreateView (Context context, FrameLayoutFix contentView, ViewPager pager) {
    if (BuildConfig.DEBUG) {
      Test.execute();
    }

    pagerWrap = new FrameLayoutFix(context);
    pagerWrap.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    pagerWrap.addView(pager);
    // TGx101: the first folder pulled to the right opens Saved as a storage
    final Tgx101StoragePull storagePull = new Tgx101StoragePull(context, new Tgx101StoragePull.Host() {
      @Override
      public boolean canPull () {
        // (user 2026-10-21 «переделай на избранное»): with the storage off the swipe opens Saved Messages itself
        boolean can = getCurrentPagerItemPosition() == 0 && !Lang.rtl() && !inSearchMode() && !inSelectMode()
          && (org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib).storageOn || tdlib.chat(tdlib.selfChatId()) != null);
        if (can) {
          if (tgx101MakesAhead()) tgx101PrepareStorage(); // the finger is down, not moving yet: the screen gets made now, not on the first step
          tgx101MeasureAhead(true); // and measured again if what it loaded since asked for it (trace 2026-10-21: 9–14 ms on the first step)
        }
        return can;
      }

      @Override
      public boolean startDrag () {
        NavigationController navigation = context().navigation();
        if (navigation == null || navigation.isAnimating() || navigation.getCurrentStackItem() != MainController.this) return false;
        ViewController<?> storage;
        if (org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib).storageOn) {
          storage = tgx101PreparedStorage != null ? tgx101PreparedStorage : new Tgx101SavedHomeController(context(), tdlib);
          tgx101PreparedStorage = null;
        } else {
          TdApi.Chat saved = tdlib.chat(tdlib.selfChatId());
          if (saved == null) return false;
          MessagesController chat = new MessagesController(context(), tdlib);
          chat.setArguments(new MessagesController.Arguments(tdlib, null, saved, null, null, null));
          storage = chat;
        }
        boolean started = navigation.tgx101StartDragForward(storage, true);
        if (!started) storage.destroy();
        org.thunderdog.challegram.Tgx101Diag.mark("storage pull: " + (started ? "follows the finger" : "can't start"));
        return started;
      }

      @Override
      public void drag (float progress) {
        NavigationController navigation = context().navigation();
        if (navigation != null) navigation.tgx101DragForward(progress);
      }

      @Override
      public void endDrag (boolean open, float velocity) {
        NavigationController navigation = context().navigation();
        org.thunderdog.challegram.Tgx101Diag.mark("storage pull: " + (open ? "opened" : "back to the chats"));
        if (navigation != null) navigation.tgx101EndDragForward(open, velocity);
      }
    });
    pagerWrap.addView(storagePull, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    if (pager instanceof org.thunderdog.challegram.widget.rtl.RtlViewPager) {
      ((org.thunderdog.challegram.widget.rtl.RtlViewPager) pager).setTgx101EdgeGesture(e -> storagePull.onPagerTouch(pager, e));
    }

    mainWrap = new FrameLayoutFix(context);
    mainWrap.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    mainWrap.addView(pagerWrap);
    generateChatSearchView(mainWrap);

    contentView.addView(mainWrap);

    UI.setSoftInputMode(UI.getContext(context), Config.DEFAULT_WINDOW_PARAMS);

    composeWrap = new OverlayButtonWrap(context);
    composeWrap.tgx101SetMainButtonSize(48f);
    checkComposeWrapPaddings();
    composeWrap.initWithList(this,
      ColorId.circleButtonActive,
      ColorId.circleButtonActiveIcon,
      new int[]{
        R.id.btn_float_compose,
        R.id.btn_float_newSecretChat,
        R.id.btn_float_newChannel,
        R.id.btn_float_newGroup,
        R.id.btn_float_newChat
      }, new int[]{
        R.drawable.baseline_create_24,
        R.drawable.baseline_lock_24,
        R.drawable.baseline_bullhorn_24,
        R.drawable.baseline_group_24,
        R.drawable.baseline_person_24
      }, new int[]{ // TGx101 (variant В): one brand colour instead of red / orange / yellow / green
        ColorId.circleButtonRegular,
        ColorId.circleButtonRegular,
        ColorId.circleButtonRegular,
        ColorId.circleButtonRegular,
        ColorId.circleButtonRegular
      }, new int[] {
        ColorId.circleButtonRegularIcon,
        ColorId.circleButtonRegularIcon,
        ColorId.circleButtonRegularIcon,
        ColorId.circleButtonRegularIcon,
        ColorId.circleButtonRegularIcon
      }, new int[]{
        R.string.NewSecretChat,
        R.string.NewChannel,
        R.string.NewGroup,
        R.string.NewChat
      }, false);
    composeWrap.setCallback(this);
    tgx101AddCapsule(context, contentView);
    contentView.addView(composeWrap);
    tgx101AddStoriesPanel(context, contentView);
    if (Settings.instance().tgx101HideCompose()) {
      composeWrap.setVisibility(View.GONE); // user 2026-10-08: the ✎ button can be hidden (MagiX → Нижнее меню)
    }
    // TGx101 (user 2026-10-21): the bird at the edge, over every folder — the app's one bird (Tgx101Bird.install)
    Tgx101Bird.setSearch(this, this::openSearchMode);

    makeStartupChecks();

    if (shareIntent != null) {
      shareIntentImpl();
    }

    tdlib.wallpaper().ensureWallpaperAvailability();
    tdlib.listeners().addOptionsListener(this);
    tdlib.listeners().subscribeToChatFoldersUpdates(this);
    tdlib.context().global().addCountersListener(this);
    Settings.instance().addChatFolderSettingsListener(this);
    if (Settings.instance().chatFoldersEnabled()) {
      if (this.chatFolderInfos != tdlib.chatFolders()) {
        updatePagerSections(true);
      }
      tdlib.settings().addChatListPositionListener(chatListPositionListener = new ChatListPositionListener());
    }

    prepareControllerForPosition(0, this::executeScheduledAnimation);

    if (headerCell != null) {
      headerCell.getTopView().setOnSlideOffListener(new ViewPagerTopView.OnSlideOffListener() {

        private long selectedPagerItemId = INVALID_PAGER_ITEM_ID;

        @Override
        public boolean onSlideOffPrepare (View view, MotionEvent event, int index) {
          if (hasFolders()) {
            return !useGlobalFilter() || globalFilter == FILTER_NONE;
          }
          return getPagerItemId(index) == MAIN_PAGER_ITEM_ID;
        }

        @Override
        public void onSlideOffStart (View view, MotionEvent event, int index) {
          selectedPagerItemId = getPagerItemId(index);
          setMenuVisible(view, selectedPagerItemId, true);
          if (composeWrap != null && displayTabsAtBottom()) {
            composeWrap.hide();
          }
        }

        @Override
        public void onSlideOffFinish (View view, MotionEvent event, int index, boolean apply) {
          float offsetX = getOffsetX(view);
          float offsetY = getOffsetX(view);
          if (apply && selectedSection != -1) {
            View selectedView = menu.getChildAt(selectedSection);
            int selectedFilter = (int) selectedView.getTag(R.id.btn_filter);
            if (selectedFilter >= TGX101_ORDER_TAG) {
              tgx101ApplyOrder(selectedFilter - TGX101_ORDER_TAG);
            } else {
              requestChatsFilter(selectedFilter, selectedPagerItemId);
            }
            setSelectedSection(-1, event, offsetX, offsetY, true);
          } else {
            setSelectedSection(-1, event, offsetX, offsetY, false);
          }
          setMenuVisible(view, selectedPagerItemId, false);
          selectedPagerItemId = INVALID_PAGER_ITEM_ID;
        }

        @Override
        public void onSlideOffMovement (View view, MotionEvent event, int index) {
          float x = event.getX();
          float y = event.getY();
          float offsetX = getOffsetX(view);
          float offsetY = getOffsetY(view);
          x -= offsetX;
          y -= offsetY + mainWrap.getTranslationY() + pagerWrap.getTranslationY();
          int selectedSection = -1;
          if (x >= 0 && x < menu.getMeasuredWidth()) {
            int firstItemEnd = menu.getChildAt(0).getBottom();
            if (y <= firstItemEnd) {
              selectedSection = 0;
            } else if (y < menu.getHeight()) {
              for (int section = 1; section < menu.getChildCount(); section++) {
                View child = menu.getChildAt(section);
                if (y >= child.getTop() && y < child.getBottom() && child.getVisibility() != View.GONE && (int) child.getTag(R.id.btn_filter) != TGX101_ORDER_TITLE_TAG) {
                  selectedSection = section;
                  break;
                }
              }
            }
          }
          setSelectedSection(selectedSection, event, offsetX, offsetY, false);
        }

        private float getOffsetX (View view) {
          return menu.getX() - getX(view, headerCell.getView());
        }

        private float getOffsetY (View view) {
          FrameLayoutFix.LayoutParams lp = (FrameLayoutFix.LayoutParams) menu.getLayoutParams();
          int verticalGravity = Gravity.VERTICAL_GRAVITY_MASK & lp.gravity;
          return verticalGravity == Gravity.BOTTOM ? -menu.getHeight() : view.getHeight();
        }
      });
      if (Settings.instance().chatFoldersEnabled()) {
        headerCell.getTopView().setCounterAlphaProvider(new ViewPagerTopView.CounterAlphaProvider() {
          @Override
          public float getTextAlpha (Counter counter, float alphaFactor) {
            return MathUtils.fromTo(1f, .5f + .5f * alphaFactor, counter.getMuteFactor());
          }
        });
      }
    }

    // tdlib.awaitConnection(this::unlockTabs);

    checkTabs();
    checkMargins();

    context().appUpdater().addListener(this);
    if (context().appUpdater().state() == AppUpdater.State.READY_TO_INSTALL) {
      onAppUpdateAvailable(context().appUpdater().flowType() == AppUpdater.FlowType.TELEGRAM_CHANNEL, true);
    }
  }

  @Override
  public CharSequence getName () {
    if (useGlobalFilter()) {
      return Lang.getString(getGlobalFilterName(globalFilter));
    }
    return Lang.getString(R.string.Chats);
  }

  private @Nullable ToggleHeaderView2 toggleHeaderView;

  @Override
  public View getCustomHeaderCell () {
    if (displayTabsAtBottom()) {
      if (useGlobalFilter()) {
        if (toggleHeaderView == null) {
          toggleHeaderView = new ToggleHeaderView2(context);
          toggleHeaderView.setTextTop(17f);
          toggleHeaderView.setTriangleTop(16f);
          toggleHeaderView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f), Gravity.TOP, Screen.dp(56f), 0, Screen.dp(68f), 0));
          toggleHeaderView.setOnClickListener(v -> showGlobalFilter());
          toggleHeaderView.setOnLongClickListener(v -> applyGlobalFilter(FILTER_NONE));
          toggleHeaderView.setTitle(Lang.getString(getGlobalFilterName(globalFilter)), /* animated */ false);
          toggleHeaderView.setColorSet(new ToggleHeaderView2.ColorSet() {
            @Override
            public int titleColor () {
              return getHeaderTextColor();
            }

            @SuppressLint("WrongConstant")
            @Override
            public int iconColorId () {
              return getHeaderIconColorId();
            }
          });
          addThemeInvalidateListener(toggleHeaderView);
        }
        return toggleHeaderView;
      }
      return null;
    }
    if (headerCell != null) {
      View headerCellView = headerCell.getView();
      if (bottomBar != null && headerCellView.getParent() == bottomBar) {
        return null;
      }
      return headerCellView;
    }
    return null;
  }

  // Menu

  private int selectedSection = -1;
  private long downTime;

  private void setSelectedSection (int section, MotionEvent event, float xOffset, float yOffset, boolean apply) {
    float eventX = event.getX() - xOffset;
    float eventY = event.getY() - yOffset;
    if (this.selectedSection != section) {
      if (this.selectedSection != -1) {
        View view = menu.getChildAt(this.selectedSection);
        view.dispatchTouchEvent(MotionEvent.obtain(this.downTime, event.getEventTime(), apply ? MotionEvent.ACTION_UP : MotionEvent.ACTION_CANCEL, eventX, eventY - view.getTop(), event.getMetaState()));
      }
      this.selectedSection = section;
      if (section != -1) {
        View view = menu.getChildAt(this.selectedSection);
        view.dispatchTouchEvent(MotionEvent.obtain(this.downTime = SystemClock.uptimeMillis(), event.getEventTime(), MotionEvent.ACTION_DOWN, eventX, eventY - view.getTop(), event.getMetaState()));
      }
    } else if (section != -1) {
      View view = menu.getChildAt(this.selectedSection);
      view.dispatchTouchEvent(MotionEvent.obtain(this.downTime, event.getEventTime(), MotionEvent.ACTION_MOVE, eventX, eventY - view.getTop(), event.getMetaState()));
    }
  }

  private @Nullable BubbleLayout menu;
  private boolean menuNeedArchive;
  private View menuAnchor;

  private @PendingFilter int pendingFilter = NO_PENDING_FILTER;
  private long pendingPagerItemId = INVALID_PAGER_ITEM_ID;
  private @Nullable ChatsController pendingChatsController;

  private void cancelPendingFilter () {
    if (pendingChatsController != null) {
      pendingChatsController.destroy();
      pendingChatsController = null;
    }
    this.pendingFilter = NO_PENDING_FILTER;
    this.pendingPagerItemId = INVALID_PAGER_ITEM_ID;
  }

  private int applyPendingFilter (@PendingFilter int filter, long pagerItemId, ChatsController chatsController) {
    if (this.pendingFilter != filter || this.pendingPagerItemId != pagerItemId || this.pendingChatsController != chatsController) {
      chatsController.destroy();
      return NO_POSITION;
    }

    this.pendingFilter = NO_PENDING_FILTER;
    this.pendingPagerItemId = INVALID_PAGER_ITEM_ID;
    this.pendingChatsController = null;

    int pagerItemPosition = getPagerItemPosition(pagerItemId);
    if (pagerItemPosition == NO_POSITION) {
      chatsController.destroy();
      return NO_POSITION;
    }
    if (!useGlobalFilter() || filter != globalFilter || filter == FILTER_NONE) {
      setSelectedFilter(pagerItemId, filter);
      replaceSectionItem(pagerItemId, pagerItemPosition);
    }
    replaceController(pagerItemId, chatsController);
    if (getCurrentPagerItemPosition() == pagerItemPosition) {
      showComposeWrap(/* controller */ null);
    }
    return pagerItemPosition;
  }

  private void replaceSectionItem (long pagerItemId, int pagerItemPosition) {
    if (headerCell == null) {
      return;
    }
    ViewPagerTopView.Item item = buildSectionItem(pagerItemId, pagerItemPosition);
    if (item == null) {
      return;
    }
    if (!hasFolders()) {
      getDefaultSectionItems().set(0, item);
    }
    headerCell.getTopView().setItemAt(pagerItemPosition, item, isFocused());
  }

  private @Nullable ViewPagerTopView.Item buildSectionItem (long pagerItemId, int pagerItemPosition) {
    final ViewPagerTopView.Item item;
    if (hasFolders()) {
      int chatFolderStyle = tdlib.settings().chatFolderStyle();
      if (pagerItemId == MAIN_PAGER_ITEM_ID) {
        item = buildMainSectionItem(pagerItemPosition, chatFolderStyle);
      } else if (pagerItemId == ARCHIVE_PAGER_ITEM_ID) {
        item = buildArchiveSectionItem(pagerItemPosition, chatFolderStyle);
      } else {
        TdApi.ChatList chatList = pagerChatLists.get(pagerItemPosition);
        if (TD.isChatListFolder(chatList)) {
          TdApi.ChatListFolder chatListFolder = (TdApi.ChatListFolder) chatList;
          TdApi.ChatFolderInfo chatFolderInfo = tdlib.chatFolderInfo(chatListFolder.chatFolderId);
          if (chatFolderInfo == null) {
            return null;
          }
          item = buildSectionItem(pagerItemId, pagerItemPosition, chatList, chatFolderInfo, chatFolderStyle);
        } else {
          throw new UnsupportedOperationException("chatList = " + chatList);
        }
      }
    } else {
      int filter = getSelectedFilter(pagerItemId);
      if (filter == FILTER_NONE && !menuNeedArchive) {
        item = getDefaultMainItem();
      } else {
        CharSequence sectionName = getMenuSectionName(pagerItemId, pagerItemPosition, /* hasFolders */ false, ChatFolderStyle.LABEL_ONLY, /* upperCase */ true);
        item = new ViewPagerTopView.Item(sectionName);
      }
    }
    return item;
  }

  private void setNeedArchive (boolean needArchive) {
    if (this.menuNeedArchive != needArchive) {
      this.menuNeedArchive = needArchive;
    }
  }

  private void requestChatsFilter (@Filter int requestedFilter, long pagerItemId) {
    if (pagerItemId == INVALID_PAGER_ITEM_ID)
      return;
    int selectedFilter = getSelectedFilter(pagerItemId);
    if ((selectedFilter == requestedFilter && (requestedFilter != FILTER_NONE || (pagerItemId == MAIN_PAGER_ITEM_ID && !menuNeedArchive))) ||
        (pagerItemId == MAIN_PAGER_ITEM_ID && menuNeedArchive && selectedFilter == FILTER_NONE && requestedFilter == FILTER_ARCHIVE)) {
      cancelPendingFilter();
      int pagerItemPosition = getPagerItemPosition(pagerItemId);
      if (pagerItemPosition != NO_POSITION) {
        setCurrentPagerPosition(pagerItemPosition, true);
      }
      return;
    }
    if (this.pendingFilter == requestedFilter && this.pendingPagerItemId == pagerItemId) {
      return; // Still waiting to switch, do nothing
    }
    cancelPendingFilter();

    int position = getPagerItemPosition(pagerItemId);
    if (position == NO_POSITION)
      return;
    int filter;
    if (requestedFilter == FILTER_NONE) {
      filter = FILTER_NONE;
      if (pagerItemId == MAIN_PAGER_ITEM_ID) {
        setNeedArchive(false);
      }
    } else if (requestedFilter == FILTER_ARCHIVE) {
      filter = FILTER_NONE;
      if (pagerItemId == MAIN_PAGER_ITEM_ID) {
        setNeedArchive(selectedFilter != FILTER_NONE || !menuNeedArchive);
      }
    } else {
      filter = requestedFilter;
    }
    TdApi.ChatList chatList;
    if (pagerItemId == MAIN_PAGER_ITEM_ID) {
      chatList = menuNeedArchive ? ChatPosition.CHAT_LIST_ARCHIVE : ChatPosition.CHAT_LIST_MAIN;
    } else {
      chatList = pagerChatLists.get(position);
    }
    postApplyFilter(pagerItemId, chatList, filter);
  }

  private void postApplyFilter (long pagerItemId, TdApi.ChatList chatList, @Filter int filter) {
    ChatsController chatsController = newChatsController(chatList, filter);
    modifyNewPagerItemController(chatsController);

    this.pendingFilter = filter;
    this.pendingPagerItemId = pagerItemId;
    this.pendingChatsController = chatsController;

    chatsController.postOnAnimationExecute(() -> {
      int pagerItemPosition = applyPendingFilter(filter, pagerItemId, chatsController);
      if (pagerItemPosition != NO_POSITION && (!useGlobalFilter() || filter != globalFilter)) {
        setCurrentPagerPosition(pagerItemPosition, /* animated */ true);
      }
    });
  }

  private void layoutMenu (@NonNull View view) {
    if (menu == null || headerCell == null)
      return;
    menuAnchor = view;
    int menuWidth = menu.getMeasuredWidth();
    if (menuWidth == 0)
      return;
    float x = getX(view, headerCell.getView());
    boolean displayTabsAtBottom = displayTabsAtBottom();
    int viewWidth = headerCell.getTopView().getItemWidth(view);
    float translationX = x - menuWidth / 2 + viewWidth / 2;
    int dx = displayTabsAtBottom ? 0 : Screen.dp(7f);
    menu.setTranslationX(MathUtils.clamp(translationX, dx, Screen.currentWidth() - menuWidth - dx));
    int cornerCenterX = menuWidth / 2 + Math.round(translationX - menu.getTranslationX());
    menu.setCornerCenterX(MathUtils.clamp(cornerCenterX, Screen.dp(18f), menuWidth - Screen.dp(18f)));
  }

  private static float getX (View view, View parent) {
    float x = view.getX();
    View currentView = view;
    do {
      currentView = (View) currentView.getParent();
      if (currentView == null)
        break;
      x += currentView.getX();
    } while (currentView != parent);
    return x;
  }

  // TGx101 «Order» (user 2026-12-31, mockup 3): under the filters, for all the lists at once

  private static final int TGX101_ORDER_TAG = 100, TGX101_ORDER_TITLE_TAG = -100;
  private static final int[] TGX101_ORDERS = {TdlibChatListSlice.ORDER_TIME, TdlibChatListSlice.ORDER_UNREAD, TdlibChatListSlice.ORDER_NAME};
  private static final int[] TGX101_ORDER_NAMES = {R.string.Tgx101ChatOrderTime, R.string.Tgx101ChatOrderUnread, R.string.Tgx101ChatOrderName};
  private static final int[] TGX101_ORDER_ICONS = {R.drawable.tgx101_sort_24, R.drawable.baseline_mark_chat_unread_24, R.drawable.tgx101_sort_name_24};

  private void tgx101AddOrderSections () {
    TextView title = new AppCompatTextView(context);
    title.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
    title.setGravity(Lang.gravity(Gravity.CENTER_VERTICAL));
    title.setTag(R.id.btn_filter, TGX101_ORDER_TITLE_TAG);
    Views.setMediumText(title, Lang.getString(bindLocaleChanger(R.string.Tgx101ChatOrder, title, false, true)));
    menu.addView(title);
    for (int i = 0; i < TGX101_ORDERS.length; i++) {
      TextView row = new AppCompatTextView(context);
      row.setId(R.id.btn_filter);
      row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      row.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      row.setGravity(Lang.gravity(Gravity.CENTER_VERTICAL));
      row.setTypeface(Fonts.getRobotoMedium());
      row.setTag(R.id.btn_filter, TGX101_ORDER_TAG + TGX101_ORDERS[i]);
      row.setOnClickListener(v -> { });
      row.setCompoundDrawablePadding(Screen.dp(16));
      row.setCompoundDrawablesWithIntrinsicBounds(Lang.rtl() ? 0 : TGX101_ORDER_ICONS[i], 0, Lang.rtl() ? TGX101_ORDER_ICONS[i] : 0, 0);
      Views.setMediumText(row, Lang.getString(bindLocaleChanger(TGX101_ORDER_NAMES[i], row, false, true)));
      RippleSupport.setTransparentBlackSelector(row);
      menu.addView(row);
    }
  }

  /** the rows closer together where the screen is too low for all of them (an old phone, a phone on its side) */
  private void tgx101FitMenu () {
    int rows = 0;
    for (int i = 0; i < menu.getChildCount(); i++) if (menu.getChildAt(i).getVisibility() == View.VISIBLE) rows++;
    final int room = pagerWrap.getMeasuredHeight() - menu.getPaddingTop() - menu.getPaddingBottom() - Screen.dp(8f);
    int padding = Screen.dp(11.5f);
    if (rows > 0 && room > 0) padding = Math.max(Screen.dp(2f), Math.min(padding, (room / rows - Screen.dp(24f)) / 2));
    for (int i = 0; i < menu.getChildCount(); i++) {
      View row = menu.getChildAt(i);
      boolean title = (int) row.getTag(R.id.btn_filter) == TGX101_ORDER_TITLE_TAG;
      row.setPadding(Screen.dp(Lang.rtl() ? 24f : 16f), padding, Screen.dp(Lang.rtl() ? 16f : 24f), title ? padding / 2 : padding);
    }
  }

  private int tgx101ShownOrder = Settings.instance().tgx101ChatOrder();

  /** back from MagiX: «Order of chats» or «Where I'm an admin» may have been turned off or on there */
  private void tgx101CheckTries () {
    if (tgx101ShownOrder != Settings.instance().tgx101ChatOrder()) tgx101ShowOrder();
    if (Settings.instance().tgx101Try(Settings.TGX101_TRY_ADMIN)) return;
    if (globalFilter == FILTER_ADMIN) applyGlobalFilter(FILTER_NONE);
    for (int position = 0; position < getPagerItemCount(); position++) {
      final long itemId = getPagerItemId(position);
      if (pagerChatListFilters.get(itemId, FILTER_NONE) != FILTER_ADMIN) continue;
      setSelectedFilter(itemId, FILTER_NONE);
      replaceSectionItem(itemId, position);
      ViewController<?> cached = getCachedControllerForPosition(position);
      if (!(cached instanceof ChatsController)) continue;
      ChatsController controller = newChatsController(((ChatsController) cached).chatList(), FILTER_NONE);
      modifyNewPagerItemController(controller);
      replaceController(itemId, controller);
    }
  }

  private void tgx101ApplyOrder (int order) {
    if (Settings.instance().tgx101ChatOrder() == order) return;
    Settings.instance().setTgx101ChatOrder(order);
    tgx101ShowOrder();
  }

  private void tgx101ShowOrder () {
    tgx101ShownOrder = Settings.instance().tgx101ChatOrder();
    cancelPendingFilter();
    tgx101LetFoldersGo();
    final int count = getPagerItemCount(), current = getCurrentPagerItemPosition();
    for (int position = 0; position < count; position++) {
      ViewController<?> cached = getCachedControllerForPosition(position);
      if (!(cached instanceof ChatsController)) continue;
      final ChatsController old = (ChatsController) cached;
      if (old.tgx101AdminOnly()) continue; // in parts of its own
      final TdApi.ChatList chatList = old.chatList();
      final long itemId = getPagerItemId(position);
      final int filter = getSelectedFilter(itemId);
      if (position == current) {
        postApplyFilter(itemId, chatList, filter);
      } else {
        ChatsController controller = newChatsController(chatList, filter);
        modifyNewPagerItemController(controller);
        replaceController(itemId, controller, /* notifyAdapter */ false);
      }
    }
    notifyPagerItemsChanged();
  }

  private void setMenuVisible (View anchorView, long pagerItemId, boolean visible) {
    if (!visible && menu == null)
      return;
    View parent = null;
    if (menu == null) {
      boolean top = !displayTabsAtBottom();
      menu = new BubbleLayout(context, this, top) {
        @Override
        protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
          super.onMeasure(widthMeasureSpec, heightMeasureSpec);
          if (menuAnchor != null) {
            layoutMenu(menuAnchor);
          }
        }
      };
      int gravity = (top ? Gravity.TOP : Gravity.BOTTOM) | Gravity.LEFT;
      int marginBottom = top ? 0 : getHeaderHeight();
      menu.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, gravity, 0, 0, 0, marginBottom));

      menu.setPadding(menu.getPaddingLeft(), menu.getPaddingTop() + Screen.dp(14f), menu.getPaddingRight(), menu.getPaddingBottom() + Screen.dp(13f));
      for (int filter : FILTERS) {
        int filterName = getFilterName(filter);
        int filterIcon = getFilterIcon(filter, false);

        TextView sectionView = new AppCompatTextView(context);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.CENTER_HORIZONTAL;

        sectionView.setId(R.id.btn_filter);
        sectionView.setLayoutParams(params);
        sectionView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        sectionView.setGravity(Lang.gravity(Gravity.CENTER_VERTICAL));
        sectionView.setPadding(Screen.dp(Lang.rtl()  ? 24f : 16f), Screen.dp(11.5f), Screen.dp(Lang.rtl() ? 16f : 24f), Screen.dp(11.5f));
        sectionView.setTypeface(Fonts.getRobotoMedium());
        sectionView.setTag(R.id.btn_filter, filter);
        sectionView.setOnClickListener(v -> { });
        sectionView.setCompoundDrawablePadding(Screen.dp(16));
        if (!Lang.rtl()) {
          sectionView.setCompoundDrawablesWithIntrinsicBounds(filterIcon, ResourcesCompat.ID_NULL, ResourcesCompat.ID_NULL, ResourcesCompat.ID_NULL);
        } else {
          sectionView.setCompoundDrawablesWithIntrinsicBounds(ResourcesCompat.ID_NULL, ResourcesCompat.ID_NULL, filterIcon, ResourcesCompat.ID_NULL);
        }
        Views.setMediumText(sectionView, Lang.getString(bindLocaleChanger(filterName, sectionView, false, true)));
        RippleSupport.setTransparentBlackSelector(sectionView);
        menu.addView(sectionView);
      }
      tgx101AddOrderSections();
      pagerWrap.addView(menu, 1);
      parent = pagerWrap;
    }
    if (visible) {
      int selectedFilter = getSelectedFilter(pagerItemId);

      boolean needArchive = pagerItemId == MAIN_PAGER_ITEM_ID && (menuNeedArchive || (!tdlib.settings().isChatListEnabled(ChatPosition.CHAT_LIST_ARCHIVE) && tdlib.hasArchivedChats()));
      menu.getChildAt(FILTER_ARCHIVE).setVisibility(needArchive ? View.VISIBLE : View.GONE);

      TdApi.ChatList chatList;
      if (pagerItemId == MAIN_PAGER_ITEM_ID) {
        chatList = selectedFilter == FILTER_ARCHIVE || menuNeedArchive ? ChatPosition.CHAT_LIST_ARCHIVE : ChatPosition.CHAT_LIST_MAIN;
      } else {
        int pagerItemPosition = getPagerItemPosition(pagerItemId);
        chatList = hasFolders() && pagerItemPosition < pagerChatLists.size() ? pagerChatLists.get(pagerItemPosition) : null;;
      }

      boolean hasUnreadChats = chatList != null && tdlib.hasUnreadChats(chatList);
      boolean needUnread = selectedFilter == FILTER_UNREAD || hasUnreadChats;
      menu.getChildAt(FILTER_UNREAD).setVisibility(needUnread ? View.VISIBLE : View.GONE);
      final boolean canOrder = Settings.instance().tgx101Try(Settings.TGX101_TRY_ORDER);
      for (int index = 0; index < menu.getChildCount(); index++) {
        final int tag = (int) menu.getChildAt(index).getTag(R.id.btn_filter);
        if (tag >= TGX101_ORDER_TAG || tag == TGX101_ORDER_TITLE_TAG) menu.getChildAt(index).setVisibility(canOrder ? View.VISIBLE : View.GONE);
        else if (tag == FILTER_ADMIN) menu.getChildAt(index).setVisibility(Settings.instance().tgx101Try(Settings.TGX101_TRY_ADMIN) ? View.VISIBLE : View.GONE);
      }

      for (int index = 0; index < menu.getChildCount(); index++) {
        TextView sectionView = (TextView) menu.getChildAt(index);
        if (sectionView.getVisibility() != View.VISIBLE)
          continue;
        int filter = (int) sectionView.getTag(R.id.btn_filter);
        boolean isSelected;
        if (filter >= TGX101_ORDER_TAG) {
          isSelected = filter - TGX101_ORDER_TAG == Settings.instance().tgx101ChatOrder();
        } else if (filter == FILTER_NONE && pagerItemId == MAIN_PAGER_ITEM_ID) {
          isSelected = selectedFilter == FILTER_NONE && !menuNeedArchive;
        } else if (filter == FILTER_ARCHIVE && pagerItemId == MAIN_PAGER_ITEM_ID) {
          isSelected = menuNeedArchive;
        } else {
          isSelected = selectedFilter == filter;
        }
        int textColorId = isSelected ? ColorId.textNeutral : ColorId.textLight;
        sectionView.setTextColor(Theme.getColor(textColorId));
        int iconColorId = isSelected ? ColorId.iconActive : ColorId.iconLight;
        TextViewCompat.setCompoundDrawableTintList(sectionView, ColorStateList.valueOf(Theme.getColor(iconColorId)));
        addThemeTextColorListener(sectionView, textColorId);
        addThemeCompoundDrawableColorListener(sectionView, iconColorId);
      }
      tgx101FitMenu();
      layoutMenu(anchorView);
    } else {
      for (int index = 0; index < menu.getChildCount(); index++) {
        removeThemeListenerByTarget(menu.getChildAt(index));
      }
    }
    menu.setBubbleVisible(visible, parent);
  }

  // Language

  @Override
  public void onSuggestedLanguagePackChanged (String languagePackId, TdApi.LanguagePackInfo languagePackInfo) {
    executeOnUiThreadOptional(() -> {
      if (isFocused()) {
        showSuggestions();
      }
    });
  }

  @Override
  protected void handleLanguageDirectionChange () {
    super.handleLanguageDirectionChange();
    if (composeWrap != null)
      composeWrap.updateRtl();
    checkHeaderMargins();
  }

  public void setComposeAlpha (float alpha) {
    if (composeWrap != null) {
      composeWrap.close();
      composeWrap.setAlpha(alpha);
    }
  }

  @Override
  public void onActivityResume () {
    super.onActivityResume();
    UI.startNotificationService();
    if (getValue() != null && isFocused()) {
      getValue().removeCallbacks(tgx101RefreshStorage);
      getValue().postDelayed(tgx101RefreshStorage, 900);
    }
    showAnnoyingAlertsForCompliance(true);
  }

  private void makeStartupChecks () {
    tdlib.context().checkDeviceToken();
  }

  @Override
  public boolean needAsynchronousAnimation () {
    ViewController<?> c = getCachedControllerForPosition(0);
    return c == null || c.needAsynchronousAnimation();
  }

  @Override
  public void onBlur () {
    super.onBlur();
    if (composeWrap != null) {
      composeWrap.close();
    }
  }

  @Override
  protected boolean useCenteredTitle () {
    return true;
  }

  // Search

  @Override
  protected void onEnterSearchMode () {
    super.onEnterSearchMode();
    composeWrap.forceHide();
    if (tgx101Capsule != null) { tgx101Capsule.closeMenu(); tgx101ShowCapsule(false); }
    Tgx101Bird.hideFor(this);
  }

  @Override
  public boolean onBeforeLeaveSearchMode () {
    boolean leave = super.onBeforeLeaveSearchMode();
    if (leave) Tgx101Bird.showLeavingSearch(this); // the bird is back as the search starts to close, not after
    return leave;
  }

  @Override
  protected void onLeaveSearchMode () {
    super.onLeaveSearchMode();
    composeWrap.showIfWasHidden();
    Tgx101Bird.showLeavingSearch(this); // the search flag is still set here
    if (tgx101Capsule != null && isFocused()) tgx101ShowCapsule(true);
    // TGx101 (user 2026-10-05 «тёмная фантомная полоса после поиска»): the stories row is laid out again after search
    ViewController<?> current = getCurrentPagerItem();
    if (current instanceof ChatsController) {
      ((ChatsController) current).tgx101RelayoutStories();
    }
  }

  /*@Override
  protected void onEnterSelectMode () {
    super.onEnterSelectMode();
    composeWrap.forceHide();
  }

  @Override
  protected void onLeaveSelectMode () {
    super.onLeaveSelectMode();
    composeWrap.showIfWasHidden();
  }*/

  @Override
  protected View getSearchAntagonistView () {
    return pagerWrap;
  }

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  @Override
  protected int getChatSearchFlags () {
    return SearchManager.FLAG_NEED_TOP_CHATS | SearchManager.FLAG_NEED_MESSAGES | SearchManager.FLAG_NEED_GLOBAL_SEARCH;
  }

  @Override
  protected TdApi.ChatList getChatMessagesSearchChatList () {
    ChatsController c = findChatsControllerForSearchMessages();
    if (c != null && TD.isChatListArchive(c.chatList())) {
      return ChatPosition.CHAT_LIST_ARCHIVE;
    }
    return null;
  }

  @Nullable
  public final ChatsController findMainChatsController () {
    return (ChatsController) getCachedControllerForItemId(MAIN_PAGER_ITEM_ID);
  }

  @Nullable
  public final ChatsController getCurrentChatsController () {
    ViewController<?> current = getCurrentPagerItem();
    return current instanceof ChatsController ? (ChatsController) current : null;
  }

  @Nullable
  public final ChatsController findChatsControllerForSearchMessages () {
    return hasFolders() ? getCurrentChatsController() : findMainChatsController();
  }

  @Override
  protected boolean filterChatMessageSearchResult (TdApi.Chat chat) {
    ChatsController c = findChatsControllerForSearchMessages();
    if (c != null) {
      TdApi.ChatList chatList = c.chatList();
      if (TD.isChatListFolder(chatList) && Config.SEARCH_MESSAGES_ONLY_IN_SELECTED_FOLDER) {
        if (ChatPosition.findPosition(chat, chatList) == null)
          return false;
      }
      ChatFilter filter = c.getFilter();
      if (filter != null && filter.canFilterMessages()) {
        return filter.accept(chat);
      }
    }
    return super.filterChatMessageSearchResult(chat);
  }

  @Override
  protected int getChatMessagesSearchTitle () {
    ChatsController c = findChatsControllerForSearchMessages();
    ChatFilter filter = c != null ? c.getFilter() : null;
    boolean isArchive = c != null && TD.isChatListArchive(c.chatList());
    if (filter != null && filter.canFilterMessages())
      return filter.getMessagesStringRes(isArchive);
    if (isArchive)
      return R.string.MessagesArchive;
    return super.getChatMessagesSearchTitle();
  }

  // Main

  @Override
  protected boolean overridePagerParent () {
    return true;
  }

  @Override
  public View getViewForApplyingOffsets () {
    return mainWrap;
  }

  // Overlay wrap

  @Override
  public boolean isIntercepted () {
    return composeWrap != null && composeWrap.isShowing();
  }

  @Override
  public void dismissIntercept () {
    if (composeWrap != null) {
      composeWrap.close();
    }
  }

  @Override
  public boolean onOverlayButtonClick (int id, View view) {
    // TODO check if viewPager is scrolling
    if (id == R.id.user) {
      TdApi.User user = ((TdApi.User) view.getTag());
      if (user != null) {
        tdlib.ui().openPrivateChat(this, user.id, null);
      }
    } else if (id == R.id.btn_float_addContact) {
      navigateTo(new PhoneController(context, tdlib).setMode(PhoneController.MODE_ADD_CONTACT));
    } else if (id == R.id.btn_float_call) {
      ContactsController c = new ContactsController(context, tdlib);
      c.initWithMode(ContactsController.MODE_CALL);
      navigateTo(c);
    } else if (id == R.id.btn_float_compose) {
      if (navigationController != null && headerView != null && !navigationController.isAnimating() && !headerView.isAnimating() && composeWrap != null) {
        composeWrap.toggle();
      }
      return false;
    } else if (id == R.id.btn_float_newChannel) {
      navigateTo(new CreateChannelController(context, tdlib));
    } else if (id == R.id.btn_float_newGroup) {
      ContactsController c = new ContactsController(context, tdlib);
      c.initWithMode(ContactsController.MODE_NEW_GROUP);
      navigateTo(c);
    } else if (id == R.id.btn_float_newSecretChat) {
      ContactsController c = new ContactsController(context, tdlib);
      c.initWithMode(ContactsController.MODE_NEW_SECRET_CHAT);
      navigateTo(c);
    } else if (id == R.id.btn_float_newChat) {
      ContactsController c = new ContactsController(context, tdlib);
      c.initWithMode(ContactsController.MODE_NEW_CHAT);
      navigateTo(c);
    }
    return true;
  }

  // TGx101 (user 2026-10-08 15:36 «полоса прокрутки прыгает при переключении папок… не оставалась слева»): while folders
  // slide, no page shows its scrollbar; it comes back on the page that settled, at its own place, as in exteraGram
  @Override
  protected void tgx101OnPageScrollState (int state) {
    // 16:3x «полоса должна появляться только после свайпа по чату. после переключения папки её не должно быть»:
    // a list gets its scrollbar back only when the finger drags that list (a page shown again awakens it otherwise)
    if (state == androidx.viewpager.widget.ViewPager.SCROLL_STATE_IDLE) return;
    for (int i = 0; i < getPagerItemCount(); i++) {
      ViewController<?> c = getCachedControllerForPosition(i);
      if (c instanceof ChatsController) {
        androidx.recyclerview.widget.RecyclerView list = ((ChatsController) c).provideRecyclerView();
        if (list == null) continue;
        if (list.getTag(R.id.tgx101_scrollbar_watch) == null) {
          list.setTag(R.id.tgx101_scrollbar_watch, Boolean.TRUE);
          list.addOnScrollListener(new androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged (@NonNull androidx.recyclerview.widget.RecyclerView rv, int newState) {
              if (newState == androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_DRAGGING && !rv.isVerticalScrollBarEnabled()) {
                rv.setVerticalScrollBarEnabled(true);
              }
            }
          });
        }
        if (list.isVerticalScrollBarEnabled()) {
          list.setVerticalScrollBarEnabled(false);
          list.invalidate();
        }
      }
    }
  }

  @Override
  protected boolean tgx101InstantTabSwitch () {
    return true; // folders: a tap switches at once, the indicator slides (user 2026-10-11)
  }

  @Override
  public void onPageScrolled (int position, int actualPosition, float actualPositionOffset, int actualPositionOffsetPixels) {
    super.onPageScrolled(position, actualPosition, actualPositionOffset, actualPositionOffsetPixels);
    tgx101UpdateVeil();
    if (actualPositionOffset == 0f) tgx101PausePagesBeside(position); // settled: a page made beside it since is held too
    if (Config.CHAT_FOLDERS_HIDE_BOTTOM_BAR_ON_SCROLL && displayTabsAtBottom()) {
      showBottomBar();
    }
  }

  /** under the passcode screen every page holds still; unlocked, the one on screen goes on */
  public void tgx101HoldPages (boolean hold) {
    tgx101PausePagesBeside(hold ? -1 : getCurrentPagerItemPosition());
  }

  // TGx101: only the page on screen animates its chat rows (see ChatsController#tgx101SetPageHidden)
  private void tgx101PausePagesBeside (int current) {
    androidx.collection.SparseArrayCompat<ViewController<?>> all = getAllCachedControllers();
    if (all == null) return;
    for (int i = 0; i < all.size(); i++) {
      ViewController<?> c = all.valueAt(i);
      if (c instanceof ChatsController) ((ChatsController) c).tgx101SetPageHidden(all.keyAt(i) != current);
    }
  }

  @Override
  public void onPageSelected (int position, int actualPosition) {
    tgx101PausePagesBeside(position);
    if (!inSearchMode()) {
      composeWrap.show();
    }
    if (hasFolders()) {
      if (composeWrap.getMainButtonId() != R.id.btn_float_compose) {
        composeWrap.replaceMainButton(R.id.btn_float_compose, R.drawable.baseline_create_24);
      }
      return;
    }
    switch (position) {
      case POSITION_CHATS: {
        composeWrap.replaceMainButton(R.id.btn_float_compose, R.drawable.baseline_create_24);
        break;
      }
      case POSITION_CALLS: {
        composeWrap.replaceMainButton(R.id.btn_float_call, R.drawable.baseline_phone_24);
        break;
      }
      case POSITION_PEOPLE: {
        composeWrap.replaceMainButton(R.id.btn_float_addContact, R.drawable.baseline_person_add_24);
        break;
      }
    }
    context.notifyBackPressAvailabilityChanged();
  }

  @Override
  public void onPrepareToShow () {
    super.onPrepareToShow();
    if (needUpdatePagerSections) {
      needUpdatePagerSections = false;
      updatePagerSections(true);
      if (headerCell != null) {
        ViewUtils.runJustBeforeBeingDrawn(headerCell.getView(), () ->
          headerCell.getTopView().updateAnchorPosition(false)
        );
      }
    }
    if (headerView != null) {
      headerView.updateLockButton(getMenuId());
    }
    checkTabs();
    checkMenu();
    checkMargins();
  }

  private void checkMargins () {
    checkPagerMargins();
    checkHeaderMargins();
    checkComposeWrapPaddings();
  }

  // TGx101 (user 2026-10-06 «с пилюлей без подписей», «капсула по всем кнопкам»): floating bottom navigation instead of the side menu button.
  // It lives over the whole navigation (not inside this screen), so it stays on Contacts, Calls and Settings too;
  // tab screens replace each other instead of piling up, Back from any of them returns to the chats.
  private final java.util.WeakHashMap<ViewController<?>, Integer> tgx101TabRoots = new java.util.WeakHashMap<>();
  private boolean tgx101Switching;
  private android.animation.ValueAnimator tgx101CapsuleFade;

  private final FocusStateListener tgx101TabFocus = (c, isFocused) -> {
    if (tgx101Capsule == null || isDestroyed())
      return;
    Integer tab = tgx101TabRoots.get(c);
    if (tab == null)
      return;
    if (isFocused) {
      tgx101Switching = false;
      tgx101RefreshCapsuleTabs();
      if (c != MainController.this && !(c instanceof SettingsController)) tgx101AddCapsuleSpace(c.getValue());
      tgx101Capsule.setSelectedTab(tab, false);
      tgx101Capsule.setScrollHidden(false); // never hides on scroll (user 2026-10-08)
      tgx101ApplyCapsulePadding(tab);
      // ✎ belongs to the chats only — it showed through under Contacts / Calls / Settings
      tgx101SetFabHidden(tab != Tgx101NavCapsule.TAB_CHATS);
      tgx101ShowCapsule(!inSearchMode() || tab != Tgx101NavCapsule.TAB_CHATS);
      // the previous tab screen (under this one) is no longer needed
      NavigationController navigation = context().navigation();
      if (navigation != null && c != this) {
        for (ViewController<?> other : new java.util.ArrayList<>(tgx101TabRoots.keySet())) {
          if (other != null && other != this && other != c && !other.isDestroyed() && navigation.getStack().indexOf(other) != -1) {
            navigation.getStack().destroy(other);
          }
        }
      }
    } else if (!tgx101Switching) {
      if (c == this) { // user 2026-10-08: in the release too
        // no fade — the menu stays under the sliding chat (tgx101FollowSlide) and goes once it's covered. If no slide
        // takes it away (animations off, a chat opened from elsewhere — 4PDA video 08.10 14:09: the menu stayed over chats),
        // it goes anyway
        tgx101Capsule.closeMenu();
        tgx101Capsule.postDelayed(MainController.this.tgx101HideIfCovered, 500);
        return;
      }
      // user 2026-10-06 18:18: between Chats / Contacts / Calls / Settings the capsule stays still, it hides only over other screens
      NavigationController navigation = context().navigation();
      ViewController<?> target = navigation != null ? navigation.tgx101TransitionTarget(c) : null;
      if (target != null && tgx101TabRoots.containsKey(target))
        return;
      tgx101Capsule.closeMenu();
      tgx101ShowCapsule(false);
    }
  };

  // user 2026-10-07 (video 22:11): on a hard fling ✎ hid but the capsule stayed — on the chats screen it simply mirrors ✎
  private void tgx101SyncCapsuleWithFab () {
    // the capsule follows ✎'s own animation (OverlayButtonWrap → setScrollHideFactor), nothing to do here
  }

  private void tgx101ShowCapsule (boolean show) {
    if (tgx101CapsuleFade != null) {
      tgx101CapsuleFade.cancel();
      tgx101CapsuleFade = null;
    }
    float to = show ? 1f : 0f;
    if (show && tgx101Capsule.getVisibility() != View.VISIBLE) {
      tgx101Capsule.setAlpha(0f);
      tgx101Capsule.setVisibility(View.VISIBLE);
    }
    if (tgx101Capsule.getAlpha() == to) {
      if (!show) tgx101Capsule.setVisibility(View.GONE);
      return;
    }
    if (show && tgx101Capsule.getWidth() > 0) {
      // TGx101 (user's video 2026-10-12 19:21 «нижнее меню должно выезжать как после свайпа, плавно сбоку»): coming back
      // with the back button the menu is uncovered from the left, as if the chat slid away to the right — like the swipe
      final float width = tgx101Capsule.getWidth();
      tgx101Capsule.setAlpha(1f);
      tgx101Capsule.setTranslationY(0f);
      tgx101Capsule.setTranslationX(0f);
      tgx101Capsule.tgx101SetCoveredFrom(0f);
      tgx101CapsuleFade = android.animation.ValueAnimator.ofFloat(0f, 1f);
      tgx101CapsuleFade.setDuration(300);
      tgx101CapsuleFade.setInterpolator(new android.view.animation.DecelerateInterpolator(1.8f));
      tgx101CapsuleFade.addUpdateListener(a -> tgx101Capsule.tgx101SetCoveredFrom(width * (float) a.getAnimatedValue()));
      tgx101CapsuleFade.addListener(new android.animation.AnimatorListenerAdapter() {
        @Override public void onAnimationEnd (android.animation.Animator animation) { tgx101Capsule.tgx101SetCoveredFrom(Float.NaN); }
        @Override public void onAnimationCancel (android.animation.Animator animation) { tgx101Capsule.tgx101SetCoveredFrom(Float.NaN); }
      });
      tgx101CapsuleFade.start();
      return;
    }
    tgx101CapsuleFade = android.animation.ValueAnimator.ofFloat(tgx101Capsule.getAlpha(), to);
    tgx101CapsuleFade.setDuration(180); // user 2026-10-06: appears as fast as it hides
    tgx101CapsuleFade.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
    tgx101CapsuleFade.addUpdateListener(a -> {
      float f = (float) a.getAnimatedValue();
      tgx101Capsule.setAlpha(f);
      tgx101Capsule.setTranslationY(Screen.dp(24f) * (1f - f));
    });
    tgx101CapsuleFade.addListener(new android.animation.AnimatorListenerAdapter() {
      private boolean cancelled;
      @Override public void onAnimationCancel (android.animation.Animator animation) { cancelled = true; }
      @Override public void onAnimationEnd (android.animation.Animator animation) {
        if (!cancelled && !show) tgx101Capsule.setVisibility(View.GONE);
      }
    });
    tgx101CapsuleFade.start();
  }

  // user 2026-10-06 (Xiaomi): «звонки спускаются вниз» — this screen gets the navigation bar inset only while it is shown,
  // so the capsule keeps the last one it saw on every tab
  private int tgx101NavInset;
  private boolean tgx101FabHidden, tgx101FabTabAnim;

  private void tgx101SetFabHidden (boolean hide) {
    if (composeWrap == null || tgx101FabHidden == hide)
      return;
    tgx101FabHidden = hide;
    tgx101FabTabAnim = true;
    if (hide) composeWrap.hide(); else if (!inSearchMode()) composeWrap.show();
    if (!hide && tgx101Capsule != null) tgx101Capsule.setScrollHideFactor(0f); // the capsule itself stays put
  }

  private final Runnable tgx101HideIfCovered = () -> {
    if (tgx101Capsule != null && !isDestroyed() && !isFocused() && !inSearchMode()) {
      NavigationController navigation = context().navigation();
      if (navigation == null || !navigation.isAnimating()) {
        tgx101Capsule.setVisibility(View.GONE);
        tgx101Capsule.tgx101SetCoveredFrom(Float.NaN);
        tgx101Capsule.setTranslationX(0f);
      } else {
        tgx101Capsule.postDelayed(this.tgx101HideIfCoveredAgain, 300);
      }
    }
  };
  private final Runnable tgx101HideIfCoveredAgain = () -> tgx101HideIfCovered.run();

  public void tgx101InvalidateCapsule () {
    if (tgx101Capsule != null && tgx101Capsule.getVisibility() == View.VISIBLE) tgx101Capsule.invalidate();
  }

  /** Called after every finished transition: the menu is only for the tab screens (15:48 log: it stayed over a chat) */
  public void tgx101SyncCapsuleAfterTransition (@Nullable ViewController<?> current) {
    if (tgx101Capsule == null || isDestroyed()) return;
    if (current != null && !tgx101TabRoots.containsKey(current)) {
      tgx101Capsule.setVisibility(View.GONE);
      tgx101Capsule.tgx101SetCoveredFrom(Float.NaN);
      tgx101Capsule.setTranslationX(0f);
    }
  }

  /** TGx101 test builds (exteraGram-like): a screen slides over the chat list. {@code listShift} — the list's own parallax,
   *  {@code coverX} — the sliding screen's left edge; {@code covered} 1 — fully covered (gone), 0 — the list is back */
  public void tgx101FollowSlide (float listShift, float coverX, float covered) {
    tgx101FollowSlide(listShift, coverX, covered, false);
  }

  public void tgx101FollowSlide (float listShift, float coverX, float covered, boolean fromRightEdge) {
    if (tgx101Capsule == null || inSearchMode()) return;
    if (tgx101CapsuleFade != null) {
      tgx101CapsuleFade.cancel();
      tgx101CapsuleFade = null;
    }
    if (covered >= 1f) {
      tgx101Capsule.setVisibility(View.GONE);
      tgx101Capsule.tgx101SetCoveredFrom(Float.NaN);
      tgx101Capsule.setTranslationX(0f);
      return;
    }
    tgx101Capsule.setVisibility(View.VISIBLE);
    tgx101Capsule.setAlpha(1f);
    tgx101Capsule.setTranslationY(0f);
    if (covered <= 0f) {
      tgx101Capsule.setTranslationX(0f);
      tgx101Capsule.tgx101SetCoveredFrom(Float.NaN);
    } else {
      // user 2026-10-08 «нижнее меню смотри»: like exteraGram the menu stays still while the list's parallax moves —
      // only the chat's edge covers / uncovers it
      tgx101Capsule.setTranslationX(0f);
      tgx101Capsule.tgx101SetCoveredFrom(coverX, fromRightEdge);
    }
  }

  /** TGx101: the bottom menu for the seamless menu → message field transition */
  @Override
  public @Nullable View tgx101BottomCapsule () {
    if (tgx101Capsule == null || inSearchMode()) return null;
    if (tgx101Capsule.tgx101OnMorphBack == null) {
      tgx101Capsule.tgx101OnMorphBack = () -> {
        if (tgx101CapsuleFade != null) {
          tgx101CapsuleFade.cancel();
          tgx101CapsuleFade = null;
        }
        tgx101Capsule.setVisibility(View.VISIBLE);
        tgx101Capsule.setAlpha(1f);
        tgx101Capsule.setTranslationY(0f);
      };
    }
    return tgx101Capsule;
  }

  private void tgx101ApplyCapsulePadding (int tab) {
    // (user 2026-10-16 «съехала панель»: after the 3-button bar was switched back to gestures the capsule stayed a bar's
    // height up — a zero inset was never taken). The window's own navigation bar is the truth whenever it is known;
    // the last inset this screen saw is only for when it isn't
    androidx.core.view.WindowInsetsCompat rootInsets = tgx101Capsule != null ? androidx.core.view.ViewCompat.getRootWindowInsets(tgx101Capsule) : null;
    if (!Settings.instance().useEdgeToEdge()) {
      // old Androids: the window already ends above the system buttons — their height was added twice and the capsule covered ✎
      tgx101NavInset = 0;
    } else if (rootInsets != null) {
      tgx101NavInset = rootInsets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars()).bottom;
    } else if (extraBottomInsetWithoutIme > 0) {
      tgx101NavInset = extraBottomInsetWithoutIme;
    }
    int capsulePadding = (tab == Tgx101NavCapsule.TAB_CHATS && displayTabsAtBottom() ? getHeaderHeight() : 0) + tgx101NavInset;
    if (tgx101Capsule.getPaddingBottom() != capsulePadding) {
      tgx101Capsule.setPadding(0, 0, 0, capsulePadding);
      tgx101Capsule.invalidate();
    }
  }

  // TGx101 (approved mockup «Где жить историям» А, 2026-11-01): the stories leave the top of the chat list — it fought the
  // hidden archive and the pull for search. A stack of up to three circles sits in the header; a tap drops the whole
  // strip down over the list as a panel, a tap outside it (or back) puts it away
  private org.thunderdog.challegram.widget.Tgx101StoriesStrip tgx101HeaderStrip;
  private @Nullable android.widget.LinearLayout tgx101StoriesStackView;
  private FrameLayoutFix tgx101StoriesPanel;
  private View tgx101StoriesSheet;
  private boolean tgx101StoriesPanelOpen;
  private android.animation.ValueAnimator tgx101StoriesPanelAnimator;
  private String tgx101StackKey = "";

  private static final float TGX101_STORIES_PULL_DP = 140f;

  private void tgx101AddStoriesPanel (Context context, FrameLayoutFix contentView) {
    // (user 2026-11-01): the panel is there in both modes — with rings on the avatars the pull drops it too
    tgx101HeaderStrip = new org.thunderdog.challegram.widget.Tgx101StoriesStrip(context, tdlib, new org.thunderdog.challegram.widget.Tgx101StoriesStrip.Callback() {
      @Override
      public void onStoryClick (java.util.List<TdApi.ChatActiveStories> ordered, int index) {
        org.thunderdog.challegram.Tgx101Diag.mark("stories: open " + index + " of " + ordered.size() + " from the header panel");
        tgx101PlayStories(ordered, index);
      }

      @Override
      public void onStoryLongClick (View view, TdApi.ChatActiveStories stories) {
        ChatsController chats = tgx101CurrentChats();
        if (chats != null) chats.tgx101ShowStoryMenu(stories);
      }

      @Override
      public void onAddStoryClick () {
        tgx101SetStoriesPanelOpen(false);
        Tgx101StoryEditor.pickAndOpen(context(), tdlib);
      }

      @Override
      public void onStripVisibilityChanged (boolean hasItems) {
        tgx101FillStoriesStack();
        if (!hasItems) tgx101SetStoriesPanelOpen(false);
        ChatsController main = findMainChatsController();
        if (main != null) main.tgx101CheckStoriesRow();
      }
    });
    // (user 2026-11-01 «первый свайп открывает плашку с историями, повторный запускает проигрывание»): with the pull set
    // to «Stories», the pull drops this panel; a swipe down on the open panel (over the sheet or the dim) plays them
    // (user 2026-11-01 «повторный свайп с историями нужно тоже как-то предохранить»): the swipe down that plays them is a
    // long, clearly downward pull let go. The panel stays still («анимация не очень… не нужно трогать панель»): a light
    // tick tells the pull went far enough, and (user 2026-11-01 «нужно визуально показывать повторный свайп, не только
    // вибрация») a circle under the panel fills its ring with the pull — full, it turns into a ▶ to let go on
    tgx101StoriesPanel = new FrameLayoutFix(context) {
      private float downX, downY;
      private boolean pulling, sideways, ready;
      private long readyAt;
      private float progress;
      private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
      private final android.graphics.RectF arc = new android.graphics.RectF();
      private final android.graphics.Path play = new android.graphics.Path();

      private void setProgress (float value) {
        if (progress != value) {
          progress = value;
          invalidate();
        }
      }

      @Override
      protected void dispatchDraw (android.graphics.Canvas c) {
        super.dispatchDraw(c);
        if (progress <= 0f || tgx101StoriesSheet == null) return;
        float cx = getWidth() / 2f, cy = tgx101StoriesSheet.getBottom() + Screen.dp(44f) + Screen.dp(12f) * progress;
        float radius = Screen.dp(22f);
        int accent = Theme.getColor(ColorId.iconActive);
        int alpha = Math.round(255 * Math.min(1f, progress * 2.5f));
        paint.setStyle(android.graphics.Paint.Style.FILL);
        paint.setColor(ready ? accent : Theme.fillingColor());
        paint.setAlpha(alpha);
        c.drawCircle(cx, cy, radius, paint);
        if (!ready) {
          paint.setStyle(android.graphics.Paint.Style.STROKE);
          paint.setStrokeWidth(Screen.dp(2.5f));
          paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
          paint.setColor(accent);
          paint.setAlpha(alpha);
          float inset = Screen.dp(2.5f);
          arc.set(cx - radius + inset, cy - radius + inset, cx + radius - inset, cy + radius - inset);
          c.drawArc(arc, -90f, 360f * progress, false, paint);
        }
        float t = Screen.dp(7f);
        play.reset();
        play.moveTo(cx - t * .6f, cy - t);
        play.lineTo(cx + t, cy);
        play.lineTo(cx - t * .6f, cy + t);
        play.close();
        paint.setStyle(android.graphics.Paint.Style.FILL);
        paint.setColor(ready ? 0xffffffff : accent);
        paint.setAlpha(alpha);
        c.drawPath(play, paint);
      }

      @Override
      public boolean dispatchTouchEvent (MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN:
            downX = e.getX();
            downY = e.getY();
            pulling = sideways = ready = false;
            setProgress(0f);
            break;
          case MotionEvent.ACTION_MOVE: {
            float dy = e.getY() - downY, dx = Math.abs(e.getX() - downX);
            if (!pulling && !sideways && tgx101StoriesPanelOpen && dy > Screen.getTouchSlop() * 2 && dy > dx * 2f) {
              pulling = true;
              MotionEvent cancel = MotionEvent.obtain(e);
              cancel.setAction(MotionEvent.ACTION_CANCEL);
              super.dispatchTouchEvent(cancel); // a circle under the finger isn't tapped
              cancel.recycle();
            } else if (!pulling && dx > Screen.getTouchSlop()) {
              sideways = true; // the circles scroll sideways: no pull in this gesture
            }
            if (pulling) {
              boolean nowReady = dy >= Screen.dp(TGX101_STORIES_PULL_DP) && dy > dx * 2f;
              if (nowReady != ready) {
                ready = nowReady;
                readyAt = android.os.SystemClock.uptimeMillis();
                if (ready) org.thunderdog.challegram.tool.Tgx101Haptics.feedback(this, android.view.HapticFeedbackConstants.CLOCK_TICK);
              }
              setProgress(MathUtils.clamp(dy / Screen.dp(TGX101_STORIES_PULL_DP)));
              return true;
            }
            break;
          }
          case MotionEvent.ACTION_UP:
          case MotionEvent.ACTION_CANCEL:
            if (pulling) {
              pulling = false;
              setProgress(0f);
              float dy = e.getY() - downY, dx = Math.abs(e.getX() - downX);
              // (user 2026-11-03): like the pull to the next channel — a flick doesn't play, «ready» has to hold 0.15 s
              long held = android.os.SystemClock.uptimeMillis() - readyAt;
              if (e.getActionMasked() == MotionEvent.ACTION_UP && ready && held >= 150 && dy >= Screen.dp(TGX101_STORIES_PULL_DP) && dy > dx * 2f) {
                tgx101PlayFirstStories();
              } else if (ready) {
                org.thunderdog.challegram.Tgx101Diag.mark("stories: panel pull flicked, ready held only " + held + " ms");
              } else {
                org.thunderdog.challegram.Tgx101Diag.mark("stories: panel pulled " + Math.round(dy / Screen.dp(1f)) + " dp — too short, nothing played");
              }
              return true;
            }
            break;
        }
        return super.dispatchTouchEvent(e);
      }
    };
    tgx101StoriesPanel.setBackgroundColor(0x59000000);
    tgx101StoriesPanel.setVisibility(View.GONE);
    tgx101StoriesPanel.setOnClickListener(v -> tgx101SetStoriesPanelOpen(false));
    android.widget.LinearLayout sheet = new android.widget.LinearLayout(context);
    sheet.setOrientation(android.widget.LinearLayout.VERTICAL);
    sheet.setClickable(true); // taps on the sheet itself don't close it
    android.graphics.drawable.GradientDrawable sheetBackground = new android.graphics.drawable.GradientDrawable();
    sheetBackground.setColor(Theme.fillingColor());
    // (user 2026-11-05 «без нижней губы»): straight bottom edge, nothing under the circles
    sheet.setBackground(sheetBackground);
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
      sheet.setElevation(Screen.dp(8f));
    }
    sheet.addView(tgx101HeaderStrip, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(org.thunderdog.challegram.widget.Tgx101StoriesStrip.HEIGHT_DP)));
    // a swipe up on the sheet puts it away too
    sheet.setOnTouchListener(new View.OnTouchListener() {
      private float downY;

      @Override
      public boolean onTouch (View v, android.view.MotionEvent e) {
        if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
          downY = e.getRawY();
        } else if (e.getActionMasked() == android.view.MotionEvent.ACTION_MOVE && downY - e.getRawY() > Screen.dp(24f)) {
          tgx101SetStoriesPanelOpen(false);
        }
        return false;
      }
    });
    tgx101StoriesSheet = sheet;
    tgx101StoriesPanel.addView(sheet, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));
    contentView.addView(tgx101StoriesPanel, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
  }

  public java.util.List<TdApi.ChatActiveStories> tgx101HeaderStories () {
    return tgx101HeaderStrip != null ? tgx101HeaderStrip.ordered() : java.util.Collections.emptyList();
  }

  public void tgx101OpenStoriesPanel () {
    tgx101SetStoriesPanelOpen(true);
  }

  public boolean tgx101StoriesPanelOpen () {
    return tgx101StoriesPanelOpen;
  }

  private void tgx101PlayStories (java.util.List<TdApi.ChatActiveStories> ordered, int index) {
    Tgx101StoryViewer viewer = new Tgx101StoryViewer(context(), tdlib, new java.util.ArrayList<>(ordered), index);
    viewer.setTargetProvider(storyChatId -> tgx101HeaderStrip != null ? tgx101HeaderStrip.circleOf(storyChatId) : null);
    viewer.setOnClosed(() -> {
      if (tgx101HeaderStrip != null) tgx101HeaderStrip.refresh();
    });
    viewer.show();
  }

  /** The first chat with unseen stories (else the first one) — what a swipe down plays */
  private void tgx101PlayFirstStories () {
    java.util.List<TdApi.ChatActiveStories> ordered = tgx101HeaderStories();
    if (ordered.isEmpty()) return;
    int index = 0;
    for (int i = 0; i < ordered.size(); i++) {
      TdApi.ChatActiveStories s = ordered.get(i);
      if (s.stories.length > 0 && s.stories[s.stories.length - 1].storyId > s.maxReadStoryId) {
        index = i;
        break;
      }
    }
    org.thunderdog.challegram.Tgx101Diag.mark("stories: swipe down on the panel → play " + index + " of " + ordered.size());
    tgx101PlayStories(ordered, index);
  }

  private android.widget.LinearLayout tgx101StoriesStack (Context context) {
    android.widget.LinearLayout stack = new android.widget.LinearLayout(context);
    stack.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    stack.setGravity(Gravity.CENTER_VERTICAL);
    stack.setPadding(Screen.dp(6f), 0, Screen.dp(14f), 0);
    stack.setLayoutParams(new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
    stack.setOnClickListener(v -> tgx101SetStoriesPanelOpen(!tgx101StoriesPanelOpen));
    org.thunderdog.challegram.tool.Views.setClickable(stack);
    tgx101StoriesStackView = stack;
    tgx101StackKey = "";
    tgx101FillStoriesStack();
    return stack;
  }

  private Tgx101ProxyPing tgx101ProxyPing;

  private int tgx101StoriesStackWidth () {
    android.widget.LinearLayout stack = tgx101StoriesStackView;
    int count = stack != null && stack.getVisibility() == View.VISIBLE ? stack.getChildCount() : 0;
    return count == 0 ? 0 : Screen.dp(6f + 14f + 28f + 17f * (count - 1));
  }

  /** Up to three overlapping avatars with rings, the first on top */
  private void tgx101FillStoriesStack () {
    android.widget.LinearLayout stack = tgx101StoriesStackView;
    if (stack == null) return;
    java.util.List<TdApi.ChatActiveStories> ordered = tgx101HeaderStrip != null ? tgx101HeaderStrip.ordered() : java.util.Collections.emptyList();
    StringBuilder key = new StringBuilder();
    for (int i = 0; i < Math.min(3, ordered.size()); i++) key.append(ordered.get(i).chatId).append(',');
    int visibility = ordered.isEmpty() ? View.GONE : View.VISIBLE;
    if (stack.getVisibility() != visibility) {
      stack.setVisibility(visibility);
      UI.post(this::checkHeaderMargins);
    }
    if (key.toString().equals(tgx101StackKey) && stack.getChildCount() > 0) return;
    tgx101StackKey = key.toString();
    stack.removeAllViews();
    int count = Math.min(3, ordered.size());
    UI.post(this::checkHeaderMargins);
    for (int i = 0; i < count; i++) {
      android.widget.FrameLayout ringWrap = new android.widget.FrameLayout(context()) {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        { setWillNotDraw(false); p.setStyle(android.graphics.Paint.Style.STROKE); }
        @Override
        protected void dispatchDraw (android.graphics.Canvas c) {
          super.dispatchDraw(c);
          p.setStrokeWidth(Screen.dp(2.5f));
          p.setColor(Theme.headerColor());
          c.drawCircle(getWidth() / 2f, getHeight() / 2f, getWidth() / 2f - Screen.dp(1.25f), p);
          p.setStrokeWidth(Screen.dp(1.5f));
          p.setColor(0xff3fa9f5);
          c.drawCircle(getWidth() / 2f, getHeight() / 2f, getWidth() / 2f - Screen.dp(2.75f), p);
        }
      };
      org.thunderdog.challegram.widget.AvatarView avatar = new org.thunderdog.challegram.widget.AvatarView(context());
      avatar.setChat(tdlib, tdlib.chat(ordered.get(i).chatId));
      ringWrap.addView(avatar, new android.widget.FrameLayout.LayoutParams(Screen.dp(20f), Screen.dp(20f), Gravity.CENTER));
      android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(Screen.dp(28f), Screen.dp(28f));
      if (i > 0) params.leftMargin = -Screen.dp(11f);
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
        ringWrap.setTranslationZ(count - i); // the first one on top
      }
      stack.addView(ringWrap, params);
    }
  }

  private void tgx101SetStoriesPanelOpen (boolean open) {
    if (tgx101StoriesPanel == null || tgx101StoriesPanelOpen == open) return;
    tgx101StoriesPanelOpen = open;
    org.thunderdog.challegram.Tgx101Diag.mark("stories: header panel " + (open ? "opened" : "closed"));
    if (open && tgx101HeaderStrip != null) tgx101HeaderStrip.refresh();
    if (tgx101StoriesPanelAnimator != null) tgx101StoriesPanelAnimator.cancel();
    float from = tgx101StoriesPanel.getVisibility() == View.VISIBLE ? tgx101StoriesPanel.getAlpha() : 0f;
    tgx101StoriesPanel.setVisibility(View.VISIBLE);
    tgx101StoriesPanel.bringToFront();
    tgx101StoriesPanelAnimator = android.animation.ValueAnimator.ofFloat(from, open ? 1f : 0f);
    tgx101StoriesPanelAnimator.setDuration(open ? 220 : 180);
    tgx101StoriesPanelAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
    tgx101StoriesPanelAnimator.addUpdateListener(a -> {
      float f = (float) a.getAnimatedValue();
      tgx101StoriesPanel.setAlpha(f);
      int h = tgx101StoriesSheet.getHeight() > 0 ? tgx101StoriesSheet.getHeight() : Screen.dp(org.thunderdog.challegram.widget.Tgx101StoriesStrip.HEIGHT_DP + 20f);
      tgx101StoriesSheet.setTranslationY(-h * (1f - f));
    });
    tgx101StoriesPanelAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (!tgx101StoriesPanelOpen) tgx101StoriesPanel.setVisibility(View.GONE);
      }
    });
    tgx101StoriesPanelAnimator.start();
  }

  private void tgx101AddCapsule (Context context, FrameLayoutFix contentView) {
    if (!Settings.instance().tgx101NavCapsule())
      return;
    NavigationController navigation = context().navigation();
    if (navigation == null)
      return;
    tgx101Capsule = new Tgx101NavCapsule(context);
    // the navigation changed (buttons ↔ gestures, rotation): the capsule follows at once, on whatever tab
    androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(tgx101Capsule, (v, insets) -> {
      v.post(this::checkComposeWrapPaddings);
      return insets;
    });
    tgx101Capsule.setCallback(new Tgx101NavCapsule.Callback() {
      @Override
      public void onTabClick (int tab) {
        tgx101OnTabClick(tab);
      }

      @Override
      public boolean onTabLongClick (int tab) {
        return tgx101OpenHoldMenu(tab);
      }

      @Override
      public boolean onTabDown (int tab) {
        return tgx101CheckSecondTapDown(tab);
      }

      @Override
      public void onMenuItem (int id) {
        tgx101OnCapsuleMenuItem(id);
      }

      @Override
      public void onCollapsedChanged (boolean collapsed) {
        checkComposeWrapPaddings(); // ✎ goes down with the collapsed capsule
      }
    });
    addThemeInvalidateListener(tgx101Capsule);
    composeWrap.setTgx101HideListener(factor -> {
      // not while ✎ is put away for another tab or brought back from it (user 2026-10-07 00:54 video: on the way back to
      // Chats ✎ played its show animation and the capsule jumped down and up with it)
      if (tgx101FabTabAnim) {
        if (factor <= 0f || factor >= 1f) tgx101FabTabAnim = false;
        return;
      }
      // user 2026-10-08 10:3x «меню уезжать не должно при свайпах (никогда)»: the capsule stays, only ✎ hides
      // if (tgx101Capsule != null && !tgx101FabHidden && !inSearchMode()) tgx101Capsule.setScrollHideFactor(factor);
    });
    tgx101TabRoots.put(this, Tgx101NavCapsule.TAB_CHATS);
    tgx101RefreshCapsuleTabs();
    addFocusListener(tgx101TabFocus);
    Tgx101QuickCalls.refreshTop(tdlib); // the «Calls» hold menu has its contacts at once
    navigation.addViewUnderHeader(tgx101Capsule);
    // user 2026-10-08 17:38 «меню опять наехало на чаты»: a cold start from a notification opens the chat straight away —
    // no transition, no blur, so nothing hid the menu. Before any frame: outside a transition, over a non-tab screen
    // the menu is gone
    org.thunderdog.challegram.U.tgx101BeforeEachFrame(tgx101Capsule, () -> {
      if (tgx101Capsule.getVisibility() == View.VISIBLE && !tgx101Capsule.tgx101IsCovered() && !navigation.isAnimating() && !isDestroyed()) {
        ViewController<?> current = navigation.getCurrentStackItem();
        if (current != null && !tgx101TabRoots.containsKey(current)) {
          tgx101Capsule.setVisibility(View.GONE);
          tgx101Capsule.setTranslationX(0f);
          org.thunderdog.challegram.Tgx101Diag.mark("bottom menu: hidden over " + current.getClass().getSimpleName());
        }
      }
      return true;
    });
    tgx101Capsule.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
  }

  /** Hold menu of «Settings»: the order here is the order of the bits in {@link Settings#tgx101CapsuleMenu()} */
  public static final int[] TGX101_CAPSULE_MENU_ICONS = {
    R.drawable.baseline_bookmark_24, R.drawable.baseline_format_list_bulleted_type_24, R.drawable.baseline_brightness_2_24,
    R.drawable.baseline_account_circle_24, R.drawable.baseline_stars_24, R.drawable.baseline_security_24, R.drawable.baseline_visibility_24,
    R.drawable.tgx101_gazeta_24, R.drawable.baseline_music_note_24
  };
  public static final int[] TGX101_CAPSULE_MENU_TITLES = {
    R.string.SavedMessages, R.string.Tgx101SavedByChats, R.string.NightMode, R.string.Tgx101MyProfile, R.string.Tgx101Settings, R.string.Proxy, R.string.Tgx101Peek, R.string.Tgx101Gazeta, R.string.Tgx101BirdPlayer
  };
  private static final int TGX101_CAPSULE_MENU_PEEK = 6, TGX101_CAPSULE_MENU_GAZETA = 7, TGX101_CAPSULE_MENU_PLAYER = 8;

  /** (user 2026-12-14 «плеер и газету и избранное из кнопки настроек по удержанию убери» — they are in the «Chats» hold
   * menu now): rows of the «Settings» hold menu shown nowhere; their bits stay, so the others keep their places */
  public static boolean tgx101HoldItemGone (int[] titles, int i) {
    return titles == TGX101_CAPSULE_MENU_TITLES && (i == 0 || i == TGX101_CAPSULE_MENU_GAZETA || i == TGX101_CAPSULE_MENU_PLAYER);
  }

  // Hold menus of «Contacts» (user 2026-10-06: «как настройки, с возможностью добавлять кнопки») and «Calls» (5 quick contacts)
  public static final int[] TGX101_CONTACTS_MENU_ICONS = {
    R.drawable.baseline_person_add_24, R.drawable.baseline_group_24, R.drawable.baseline_bullhorn_24,
    R.drawable.baseline_lock_24, R.drawable.tgx101_share_links_24, R.drawable.baseline_sync_24
  };
  public static final int[] TGX101_CONTACTS_MENU_TITLES = {
    R.string.AddContact, R.string.NewGroup, R.string.NewChannel, R.string.NewSecretChat, R.string.InviteFriends, R.string.Tgx101SyncContacts
  };
  private static final int TGX101_MENU_CONTACTS = 100, TGX101_MENU_CALLS = 200, TGX101_MENU_CALLS_EDIT = 299;

  private boolean tgx101CallsFetched;

  // TGx101 (user 2026-10-18 «анимация выезда не плавная от слова совсем»): the storage that comes in from the left is made
  // ahead — made on the first step of the finger it took ~30 ms and the first frames 55–66 ms (log). Made and laid out
  // when the chats are shown, or at the latest when the finger goes down
  private @Nullable Tgx101SavedHomeController tgx101PreparedStorage;

  private final Runnable tgx101MeasureLater = this::tgx101MeasureAhead;

  // the storage made ahead stays fresh while the chats are on screen: refreshed on coming back and every 90 s
  private final Runnable tgx101RefreshStorage = new Runnable() {
    @Override
    public void run () {
      if (isDestroyed() || !isFocused() || getValue() == null || !UI.isResumed()) return; // onActivityResume starts it again
      if (tgx101PreparedStorage != null) tgx101PreparedStorage.tgx101RefreshAhead();
      getValue().postDelayed(tgx101MeasureLater, 1500); // after what the refresh loads
      getValue().postDelayed(this, 90000);
    }
  };

  /** the storage made ahead, laid out again where its own loads (recent, tiles) asked for it — not on the swipe's first frame */
  private void tgx101MeasureAhead () {
    tgx101MeasureAhead(false);
  }

  /** Two passes, ahead: some of the storage's parts (folder tiles, the recent rows) size themselves by their own width,
   *  which is 0 on the very first pass — laid out once, it came empty (test 2026-10-21); the second pass has the widths */
  private static void tgx101LayOut (View v, int w, int h) {
    int ws = View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), hs = View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY);
    v.measure(ws, hs);
    v.layout(0, 0, w, h);
    tgx101ForceLayoutAll(v);
    v.measure(ws, hs);
    v.layout(0, 0, w, h);
  }

  private static void tgx101ForceLayoutAll (View v) {
    v.forceLayout();
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) tgx101ForceLayoutAll(g.getChildAt(i));
    }
  }

  /** (log 2026-10-21 19:50: the navigation gives its screens 1440×2832 — the screen less the header — and the storage
   *  measured ahead at the root's 1440×3200 was measured again on the swipe's first frame, 8–12 ms) the size a screen
   *  gets there: the chats' own */
  private int[] tgx101StorageSize (View root) {
    View own = getValue();
    if (own != null && own.getWidth() > 0 && own.getHeight() > 0) return new int[] {own.getWidth(), own.getHeight()};
    return new int[] {root.getWidth(), root.getHeight()};
  }

  private @Nullable Object tgx101WarmedFor;

  private void tgx101MeasureAhead (boolean fingerDown) {
    if (tgx101PreparedStorage == null) return;
    NavigationController navigation = context().navigation();
    View root = navigation != null ? navigation.getValue() : null;
    View v = tgx101PreparedStorage.getValue();
    if (root == null || root.getWidth() == 0 || v.getParent() != null) return;
    // (user 2026-10-22 «часто притормаживает, если что-то напишешь и сразу выйдешь из чата… не всегда», log 11:33:45):
    // 1–2.5 s after coming back to the chats the storage was laid out again (35 ms) and drawn off screen (14 ms + the GPU's
    // frames) right while the list was scrolled or the next chat opened. Done only in a pause: nothing touched for 1.2 s,
    // nothing moving, and the drawing a frame after the layout
    if (!fingerDown && (org.thunderdog.challegram.BaseActivity.tgx101RecentlyTouched(1200) || (navigation != null && navigation.isAnimating()) || !isFocused())) {
      View own = getValue();
      if (own != null) {
        own.removeCallbacks(tgx101MeasureLater);
        own.postDelayed(tgx101MeasureLater, 700);
      }
      return;
    }
    if (v.isLayoutRequested()) {
      long t = android.os.SystemClock.uptimeMillis();
      int[] wh = tgx101StorageSize(root);
      if (tgx101WarmedFor == tgx101PreparedStorage && v.getWidth() == wh[0] && v.getHeight() == wh[1]) {
        // laid out before at this size: its parts know their widths, one pass is enough
        v.measure(View.MeasureSpec.makeMeasureSpec(wh[0], View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(wh[1], View.MeasureSpec.EXACTLY));
        v.layout(0, 0, wh[0], wh[1]);
      } else {
        tgx101LayOut(v, wh[0], wh[1]);
      }
      org.thunderdog.challegram.Tgx101Diag.mark("storage pull: laid out again ahead in " + (android.os.SystemClock.uptimeMillis() - t) + " ms");
    }
    // drawn off screen once per storage: its pictures stay in the GPU's cache; drawing it again after every refresh
    // took the GPU away from the chats' own frames
    if (!fingerDown && tgx101WarmedFor != tgx101PreparedStorage) {
      tgx101WarmedFor = tgx101PreparedStorage;
      View own = getValue();
      if (own != null) {
        own.postOnAnimation(() -> {
          if (tgx101PreparedStorage != null && tgx101PreparedStorage.getValue() == v && v.getParent() == null && !org.thunderdog.challegram.BaseActivity.tgx101RecentlyTouched(1200)) {
            tgx101WarmUp(v);
          } else {
            tgx101WarmedFor = null;
          }
        });
      } else {
        tgx101WarmUp(v);
      }
    }
  }

  /** (trace 2026-10-21: the storage's first frames waited 18 and 10 ms for the GPU — its pictures uploaded then) drawn
   *  once off screen while the chats stand, so its pictures are already in the GPU when it slides in. The render thread
   *  is one for the whole app, its texture cache too */
  private void tgx101WarmUp (View v) {
    if (android.os.Build.VERSION.SDK_INT < 29 || v.getWidth() == 0 || v.getHeight() == 0) return;
    long t = android.os.SystemClock.uptimeMillis();
    android.media.ImageReader reader = null;
    android.graphics.HardwareRenderer renderer = null;
    try {
      int w = v.getWidth(), h = v.getHeight();
      android.graphics.RenderNode node = new android.graphics.RenderNode("tgx101StorageWarmUp");
      node.setPosition(0, 0, w, h);
      android.graphics.RecordingCanvas canvas = node.beginRecording(w, h);
      v.draw(canvas);
      node.endRecording();
      reader = android.media.ImageReader.newInstance(w, h, android.graphics.PixelFormat.RGBA_8888, 1, android.hardware.HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE | android.hardware.HardwareBuffer.USAGE_GPU_COLOR_OUTPUT);
      renderer = new android.graphics.HardwareRenderer();
      renderer.setSurface(reader.getSurface());
      renderer.setContentRoot(node);
      renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw();
      org.thunderdog.challegram.Tgx101Diag.mark("storage pull: drawn ahead off screen in " + (android.os.SystemClock.uptimeMillis() - t) + " ms");
    } catch (Throwable e) {
      org.thunderdog.challegram.Tgx101Diag.mark("storage pull: warm-up failed " + e);
    } finally {
      if (renderer != null) renderer.destroy();
      if (reader != null) reader.close();
    }
  }

  private void tgx101PrepareStorage () {
    if (tgx101PreparedStorage != null || isDestroyed() || !org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib).storageOn || !Settings.instance().tgx101SwipeToStorage()) return;
    NavigationController navigation = context().navigation();
    View root = navigation != null ? navigation.getValue() : null;
    long t = android.os.SystemClock.uptimeMillis();
    Tgx101SavedHomeController c = new Tgx101SavedHomeController(context(), tdlib);
    View v = c.getValue();
    // (2026-10-21: laid out ahead at the chats' own size, the storage came with empty folders and the button in the corner
    // — user «папки не прогрузились»; back to the navigation's size)
    if (root != null && root.getWidth() > 0 && !(BuildConfig.TGX101_TEST && org.thunderdog.challegram.navigation.Tgx101Veil.ENABLED)) { // test builds: the storage under the header's veil came empty when laid out here ahead (2026-10-19)
      int[] wh = tgx101StorageSize(root);
      tgx101LayOut(v, wh[0], wh[1]);
    }
    tgx101PreparedStorage = c;
    org.thunderdog.challegram.Tgx101Diag.mark("storage pull: storage made ahead in " + (android.os.SystemClock.uptimeMillis() - t) + " ms");
  }

  // TGx101 (user 2026-10-18): the capsule's tabs are the user's (MagiX → «Bottom menu tabs»); «Profile» shows the active account
  private int tgx101CapsuleVersion = -1;

  private void tgx101RefreshCapsuleTabs () {
    if (tgx101Capsule == null) return;
    if (tgx101CapsuleVersion != Tgx101BarOrder.capsuleVersion()) {
      tgx101CapsuleVersion = Tgx101BarOrder.capsuleVersion();
      tgx101Capsule.setTabs(Tgx101BarOrder.capsuleTabs());
    }
    if (tgx101Capsule.hasTab(Tgx101NavCapsule.TAB_PROFILE)) tgx101Capsule.setProfileAccount(tdlib);
  }

  private static final int TGX101_MENU_ACCOUNTS = 300, TGX101_MENU_ADD_ACCOUNT = 399;
  private final java.util.List<org.thunderdog.challegram.telegram.TdlibAccount> tgx101MenuAccounts = new java.util.ArrayList<>();

  /** Hold menu of «Profile» (approved mockup «Вкладка Профиль», 1): the accounts — ✓ on the active one, unread on the others — and «Add account» */
  private void tgx101OpenAccountsMenu () {
    java.util.List<org.thunderdog.challegram.telegram.TdlibAccount> accounts = org.thunderdog.challegram.telegram.TdlibManager.instance().getActiveAccounts();
    int n = Math.min(accounts.size(), TGX101_MENU_ADD_ACCOUNT - TGX101_MENU_ACCOUNTS);
    tgx101MenuAccounts.clear();
    int[] ids = new int[n + 1], icons = new int[n + 1], accountIds = new int[n + 1];
    String[] titles = new String[n + 1], badges = new String[n + 1];
    int checked = -1;
    for (int i = 0; i < n; i++) {
      org.thunderdog.challegram.telegram.TdlibAccount account = accounts.get(i);
      tgx101MenuAccounts.add(account);
      ids[i] = TGX101_MENU_ACCOUNTS + i;
      accountIds[i] = account.id;
      titles[i] = account.getName();
      if (account.id == tdlib.id()) {
        checked = i;
      } else {
        int unread = account.getUnreadBadge().getCount();
        if (unread > 0) badges[i] = unread > 99 ? "99+" : Integer.toString(unread);
      }
    }
    ids[n] = TGX101_MENU_ADD_ACCOUNT;
    icons[n] = R.drawable.baseline_add_24;
    accountIds[n] = -1;
    titles[n] = Lang.getString(R.string.AddAccount);
    tgx101Capsule.openAccountMenu(ids, icons, titles, tdlib, accountIds, badges, checked);
  }

  /** the bottom capsule's height above the navigation bar, for the bird standing on it (0 without the capsule) */
  public int tgx101CapsuleRoom () {
    return tgx101Capsule != null && Settings.instance().tgx101NavCapsule() ? tgx101Capsule.roomAbove() : 0;
  }

  private static final int TGX101_MENU_FOLDERS = 400, TGX101_MENU_SAVED = 494, TGX101_MENU_ARCHIVE = 495,
    TGX101_MENU_STORAGE = 496, TGX101_MENU_GAZETA = 497, TGX101_MENU_PLAYER = 498;

  /** TGx101 (user 2026-12-14, a screenshot of the reference: «вот так у нас делай по удержанию чатов… и не отводя палец»):
   * holding «Chats» lists what MagiX → «Hold «Chats» menu» has on, in its order; «Folders» are the folders as the top tabs
   * have them, a line on each side of them; the finger slides to one */
  private void tgx101OpenChatsMenu () {
    java.util.List<Integer> ids = new java.util.ArrayList<>(), icons = new java.util.ArrayList<>();
    java.util.List<String> titles = new java.util.ArrayList<>();
    java.util.List<Boolean> lineAfter = new java.util.ArrayList<>();
    boolean archiveInTabs = false;
    for (TdApi.ChatList list : pagerChatLists) if (TD.isChatListArchive(list)) archiveInTabs = true;
    for (String entry : Tgx101BarOrder.getOrder(Tgx101BarOrder.BAR_CHATS_HOLD)) {
      if (entry.startsWith("-")) continue;
      if (Tgx101BarOrder.HOLD_FOLDERS.equals(entry)) {
        if (!hasFolders()) continue;
        if (!lineAfter.isEmpty()) lineAfter.set(lineAfter.size() - 1, true);
        @ChatFolderStyle int style = tdlib.settings().chatFolderStyle();
        int added = 0;
        for (int i = 0; i < pagerChatLists.size(); i++) {
          TdApi.ChatList list = pagerChatLists.get(i);
          String title;
          int icon;
          if (TD.isChatListMain(list)) {
            title = Lang.getString(getMainSectionNameRes(FILTER_NONE, true));
            icon = SettingsFoldersController.tgx101MainIcon(tdlib);
          } else if (TD.isChatListArchive(list)) {
            title = Lang.getString(getArchiveSectionNameRes(FILTER_NONE, style));
            icon = TD.tgx101Pack(R.drawable.baseline_archive_24);
          } else if (list instanceof TdApi.ChatListFolder) {
            TdApi.ChatFolderInfo info = tdlib.chatFolderInfo(((TdApi.ChatListFolder) list).chatFolderId);
            if (info == null) continue;
            title = info.name.text.text;
            icon = TD.findFolderIcon(info.icon, R.drawable.baseline_folder_24);
          } else {
            continue;
          }
          ids.add(TGX101_MENU_FOLDERS + i);
          icons.add(icon);
          titles.add(title);
          lineAfter.add(false);
          added++;
        }
        if (added > 0) lineAfter.set(lineAfter.size() - 1, true);
        continue;
      }
      int id;
      switch (entry) {
        case Tgx101BarOrder.HOLD_SAVED: id = TGX101_MENU_SAVED; break;
        case Tgx101BarOrder.HOLD_ARCHIVE:
          if (archiveInTabs && Tgx101BarOrder.getOrder(Tgx101BarOrder.BAR_CHATS_HOLD).contains(Tgx101BarOrder.HOLD_FOLDERS)) continue; // already among the folders
          id = TGX101_MENU_ARCHIVE;
          break;
        case Tgx101BarOrder.HOLD_STORAGE: id = TGX101_MENU_STORAGE; break;
        case Tgx101BarOrder.HOLD_GAZETA: id = TGX101_MENU_GAZETA; break;
        case Tgx101BarOrder.HOLD_PLAYER: id = TGX101_MENU_PLAYER; break;
        default: continue;
      }
      ids.add(id);
      // (user 2026-12-14 «контурным, если включены контурные»): the menus' thin icons with «Контурные значки» on; the archive
      // as the folders' icon pack draws it otherwise, next to the folders
      int icon = Tgx101BarOrder.holdIconOf(entry);
      icons.add(Settings.instance().tgx101MenuOutlinedIcons() ? Tgx101MessageMenu.outlined(icon) : TD.tgx101Pack(icon));
      titles.add(Lang.getString(Tgx101BarOrder.holdNameOf(entry)));
      lineAfter.add(false);
    }
    if (ids.isEmpty()) return;
    int n = ids.size();
    int[] outIds = new int[n], outIcons = new int[n];
    boolean[] lines = new boolean[n];
    for (int k = 0; k < n; k++) {
      outIds[k] = ids.get(k);
      outIcons[k] = icons.get(k);
      lines[k] = lineAfter.get(k);
    }
    tgx101Capsule.openMenu(outIds, outIcons, titles.toArray(new String[0]), lines);
  }

  private void tgx101OnChatsMenuItem (int id, ViewController<?> current) {
    if (id == TGX101_MENU_SAVED) {
      TdApi.Chat saved = tdlib.chat(tdlib.selfChatId());
      org.thunderdog.challegram.Tgx101Diag.mark("bottom menu: Chats hold → Saved");
      if (saved != null) {
        MessagesController chat = new MessagesController(context(), tdlib);
        chat.setArguments(new MessagesController.Arguments(tdlib, null, saved, null, null, null));
        current.navigateTo(chat);
      } else {
        tdlib.ui().openChat(current, tdlib.selfChatId(), null);
      }
      return;
    }
    if (id == TGX101_MENU_STORAGE) {
      org.thunderdog.challegram.Tgx101Diag.mark("bottom menu: Chats hold → Storage");
      Tgx101SavedHomeController.open(context(), tdlib);
      return;
    }
    if (id == TGX101_MENU_GAZETA) {
      org.thunderdog.challegram.Tgx101Diag.mark("bottom menu: Chats hold → Gazeta");
      Tgx101Gazeta.open(context(), tdlib);
      return;
    }
    if (id == TGX101_MENU_PLAYER) {
      org.thunderdog.challegram.Tgx101Diag.mark("bottom menu: Chats hold → player");
      Tgx101Bird.openPlayer(context().navigation());
      return;
    }
    if (id == TGX101_MENU_ARCHIVE) {
      org.thunderdog.challegram.Tgx101Diag.mark("bottom menu: Chats hold → Archive");
      ChatsController c = new ChatsController(context(), tdlib);
      c.setArguments(new ChatsController.Arguments(ChatPosition.CHAT_LIST_ARCHIVE).setNeedMessagesSearch(true));
      current.navigateTo(c);
      return;
    }
    int position = id - TGX101_MENU_FOLDERS;
    org.thunderdog.challegram.Tgx101Diag.mark("bottom menu: Chats hold → folder " + position);
    if (current != this) tgx101OnTabClickNow(Tgx101NavCapsule.TAB_CHATS); // from another tab: back to the chats first
    if (position >= 0 && position < pagerChatLists.size()) setCurrentPagerPosition(position, true);
  }

  private boolean tgx101OpenHoldMenu (int tab) {
    int[] icons, titles;
    int mask, base;
    if (tab == Tgx101NavCapsule.TAB_CHATS) {
      tgx101OpenChatsMenu();
      return true;
    }
    if (tab == Tgx101NavCapsule.TAB_PROFILE) {
      tgx101OpenAccountsMenu();
      return true;
    }
    if (tab == Tgx101NavCapsule.TAB_SETTINGS) {
      icons = TGX101_CAPSULE_MENU_ICONS; titles = TGX101_CAPSULE_MENU_TITLES; mask = Settings.instance().tgx101CapsuleMenu(); base = 0;
    } else if (tab == Tgx101NavCapsule.TAB_CONTACTS) {
      icons = TGX101_CONTACTS_MENU_ICONS; titles = TGX101_CONTACTS_MENU_TITLES; mask = Settings.instance().tgx101ContactsMenu(); base = TGX101_MENU_CONTACTS;
    } else if (tab == Tgx101NavCapsule.TAB_CALLS) {
      if (Tgx101QuickCalls.needsFetch() && !tgx101CallsFetched) {
        Tgx101QuickCalls.refreshTop(tdlib, () -> {
          tgx101CallsFetched = true; // no calls at all: the menu still opens, with «Add»
          if (!isDestroyed()) tgx101OpenHoldMenu(tab);
        });
        return true;
      }
      long[] userIds = Tgx101QuickCalls.userIds(tdlib);
      int n = userIds.length;
      int[] ids = new int[n + 1], outIcons = new int[n + 1], colors = new int[n + 1];
      String[] names = new String[n + 1], letters = new String[n + 1];
      for (int i = 0; i < n; i++) {
        TdApi.User user = tdlib.cache().user(userIds[i]);
        ids[i] = TGX101_MENU_CALLS + i;
        names[i] = TD.getUserName(userIds[i], user);
        letters[i] = user != null ? TD.getLetters(user).text : "?";
        colors[i] = tdlib.cache().userAccentColor(userIds[i]).getPrimaryColor();
      }
      ids[n] = TGX101_MENU_CALLS_EDIT;
      outIcons[n] = R.drawable.baseline_edit_24;
      names[n] = Lang.getString(n == 0 ? R.string.Tgx101QuickCallsAdd : R.string.Tgx101QuickCallsEdit);
      tgx101Capsule.openMenu(ids, outIcons, names, letters, colors);
      return true;
    } else {
      return false;
    }
    java.util.List<Integer> on = new java.util.ArrayList<>();
    for (int i = 0; i < icons.length; i++) {
      if ((mask & (1 << i)) != 0 && !tgx101HoldItemGone(titles, i)) on.add(i);
    }
    int[] outIds = new int[on.size()], outIcons = new int[on.size()];
    String[] outTitles = new String[on.size()];
    for (int k = 0; k < on.size(); k++) {
      int i = on.get(k);
      outIds[k] = base + i;
      outIcons[k] = icons[i];
      if (base == 0 && i == TGX101_CAPSULE_MENU_PEEK && org.thunderdog.challegram.data.Tgx101Peek.isOn()) {
        outIcons[k] = R.drawable.baseline_eye_off_24; // «Не подглядывай!» on: the eye crossed out
      }
      outTitles[k] = Lang.getString(titles[i]);
    }
    tgx101Capsule.openMenu(outIds, outIcons, outTitles);
    return true;
  }

  private void tgx101OnCapsuleMenuItem (int id) {
    if (isDestroyed())
      return;
    NavigationController navigation = context().navigation();
    ViewController<?> current = navigation != null ? navigation.getCurrentStackItem() : this;
    if (current == null) current = this;
    if (id == TGX101_MENU_ADD_ACCOUNT) {
      tdlib.ui().addAccount(context(), true, false);
      return;
    }
    if (id >= TGX101_MENU_FOLDERS && id <= TGX101_MENU_PLAYER) {
      tgx101OnChatsMenuItem(id, current);
      return;
    }
    if (id >= TGX101_MENU_ACCOUNTS && id < TGX101_MENU_ADD_ACCOUNT) {
      int i = id - TGX101_MENU_ACCOUNTS;
      if (i < tgx101MenuAccounts.size()) {
        org.thunderdog.challegram.telegram.TdlibAccount account = tgx101MenuAccounts.get(i);
        if (account.id != tdlib.id()) {
          org.thunderdog.challegram.Tgx101Diag.mark("bottom menu: switch account " + tdlib.id() + " → " + account.id);
          account.context().changePreferredAccountId(account.id, org.thunderdog.challegram.telegram.TdlibManager.SWITCH_REASON_USER_CLICK);
        }
      }
      return;
    }
    if (id == TGX101_MENU_CALLS_EDIT) {
      Tgx101QuickCalls.openEditor(current, tdlib);
      return;
    }
    if (id >= TGX101_MENU_CALLS && id < TGX101_MENU_CALLS + 5) {
      long[] userIds = Tgx101QuickCalls.userIds(tdlib);
      int i = id - TGX101_MENU_CALLS;
      if (i < userIds.length) {
        tdlib.context().calls().makeCall(current, userIds[i], null, false); // user: «звонок происходит моментально»
      }
      return;
    }
    if (id >= TGX101_MENU_CONTACTS) {
      switch (id - TGX101_MENU_CONTACTS) {
        case 0: {
          PhoneController c = new PhoneController(context, tdlib);
          c.setMode(PhoneController.MODE_ADD_CONTACT);
          current.navigateTo(c);
          break;
        }
        case 1: {
          ContactsController c = new ContactsController(context, tdlib);
          c.initWithMode(ContactsController.MODE_NEW_GROUP);
          current.navigateTo(c);
          break;
        }
        case 2:
          current.navigateTo(new CreateChannelController(context, tdlib));
          break;
        case 3: {
          ContactsController c = new ContactsController(context, tdlib);
          c.initWithMode(ContactsController.MODE_NEW_SECRET_CHAT);
          current.navigateTo(c);
          break;
        }
        case 4:
          tdlib.cache().getInviteText(text -> UI.post(() -> org.thunderdog.challegram.tool.Intents.shareText(text.text)));
          break;
        case 5:
          tdlib.contacts().startSyncIfNeeded(context, true, () -> UI.showToast(R.string.Tgx101SyncContactsDone, android.widget.Toast.LENGTH_SHORT));
          break;
      }
      return;
    }
    switch (id) {
      case 0: {
        long myUserId = tdlib.myUserId();
        if (myUserId != 0) {
          tdlib.ui().openChat(current, ChatId.fromUserId(myUserId), null);
        }
        break;
      }
      case 1:
        current.navigateTo(new Tgx101SavedTopicsController(context, tdlib));
        break;
      case 2:
        org.thunderdog.challegram.theme.ThemeManager.instance().toggleNightMode();
        break;
      case 3: {
        long myUserId = tdlib.myUserId();
        if (myUserId != 0) {
          tdlib.ui().openPrivateProfile(current, myUserId, null);
        }
        break;
      }
      case 4: {
        SettingsDataController c = new SettingsDataController(context, tdlib);
        c.setArguments(new SettingsDataController.Args(SettingsDataController.MODE_TGX101));
        current.navigateTo(c);
        break;
      }
      case 5: // user 2026-10-08 hotfix: proxies on the «Settings» hold
        tdlib.ui().openProxySettings(current, false);
        break;
      case TGX101_CAPSULE_MENU_PEEK:
        Tgx101PeekController.toggleWithToast();
        break;
      case TGX101_CAPSULE_MENU_GAZETA:
        current.navigateTo(new Tgx101GazetaController(context, tdlib));
        break;
      case TGX101_CAPSULE_MENU_PLAYER:
        Tgx101Bird.openPlayer(navigation);
        break;
    }
  }

  /** (user's voice note 2026-10-19 «двойной тап по настройкам в нижнем меню должен тоже переключать профиль»): as in the
   *  official app, a double tap on «Settings» (or «Profile») goes to the next account, round. (4PDA 2026-11-16, user:
   *  «срабатывает редко, потому что сначала открывает профиль и он не ждёт второго касания… как двойной тап для
   *  реакции»): with two accounts or more the first tap waits 200 ms for a second one — as the message's double tap —
   *  and only then opens the tab; a second tap in that time switches the account and nothing opens */
  private static final long TGX101_TAB_DOUBLE_TAP_WINDOW = 170; // as a message's double tap (user 2026-12-16)
  private me.vkryl.core.lambda.CancellableRunnable tgx101PendingTab;
  private int tgx101PendingTabId = -1;

  private boolean tgx101HasOtherAccounts () {
    return org.thunderdog.challegram.telegram.TdlibManager.instance().getActiveAccounts().size() >= 2;
  }

  private void tgx101SwitchToNextAccount () {
    java.util.List<org.thunderdog.challegram.telegram.TdlibAccount> accounts = org.thunderdog.challegram.telegram.TdlibManager.instance().getActiveAccounts();
    if (accounts.size() < 2) return;
    int at = 0;
    for (int i = 0; i < accounts.size(); i++) if (accounts.get(i).id == tdlib.id()) at = i;
    org.thunderdog.challegram.telegram.TdlibAccount next = accounts.get((at + 1) % accounts.size());
    org.thunderdog.challegram.Tgx101Diag.mark("bottom menu: double tap → switch account " + tdlib.id() + " → " + next.id);
    UI.forceVibrate(tgx101Capsule, false);
    next.context().changePreferredAccountId(next.id, org.thunderdog.challegram.telegram.TdlibManager.SWITCH_REASON_USER_CLICK);
  }

  /** true — the tap is taken here: either it waits for a second one, or it was the second one */
  private boolean tgx101CheckDoubleTapAccount (int tab) {
    if (tgx101PendingTab != null) {
      boolean same = tgx101PendingTabId == tab;
      tgx101PendingTab.cancel();
      tgx101PendingTab = null;
      tgx101PendingTabId = -1;
      if (same) {
        tgx101SwitchToNextAccount();
        return true;
      }
    }
    if ((tab != Tgx101NavCapsule.TAB_SETTINGS && tab != Tgx101NavCapsule.TAB_PROFILE) || !tgx101HasOtherAccounts()) return false;
    // (user 2026-12-14 «переключение как в эталоне»: the tab opened at once — then the double tap broke, 4PDA 2026-12-16;
    // a version that opened the tab and took it back on the second tap «выглядит не очень» → user 2026-12-16 «делай по
    // принципу как сообщение»): with two accounts or more the first tap waits 170 ms, as a message's double tap; a second
    // finger in that time switches the account (counted when it comes down), nothing opens
    tgx101PendingTabId = tab;
    tgx101PendingTab = new me.vkryl.core.lambda.CancellableRunnable() {
      @Override
      public void act () {
        tgx101PendingTab = null;
        tgx101PendingTabId = -1;
        if (!isDestroyed()) tgx101OnTabClickNow(tab);
      }
    };
    UI.post(tgx101PendingTab, TGX101_TAB_DOUBLE_TAP_WINDOW);
    return true;
  }

  /** (4PDA 2026-12-16; broken by 14.12 «the tab opens at once»: the second tap, counted on release, came while «Settings»
   *  was already opening and switched nothing one could see): the second finger on the same tab within the window switches
   *  the account at once and brings the new account's chats, whatever the first tap opened */
  private boolean tgx101CheckSecondTapDown (int tab) {
    if (tgx101PendingTab == null || tgx101PendingTabId != tab) return false;
    tgx101PendingTab.cancel();
    tgx101PendingTab = null;
    tgx101PendingTabId = -1;
    org.thunderdog.challegram.Tgx101Diag.mark("bottom menu: second tap on tab " + tab + " — account switch, back to chats");
    NavigationController navigation = context().navigation();
    ViewController<?> current = navigation != null ? navigation.getCurrentStackItem() : null;
    if (current != this && navigation != null) {
      tgx101Capsule.setSelectedTab(Tgx101NavCapsule.TAB_CHATS, true);
      tgx101BackThenSwitch(navigation, 0); // the tab the first tap opened goes; the switch follows on the chats
    } else {
      tgx101SwitchToNextAccount();
    }
    return true;
  }

  private void tgx101BackThenSwitch (NavigationController navigation, int tries) {
    if (navigation.isAnimating() && tries < 20) { // the tab is still coming in: «back» would be refused now
      UI.post(() -> tgx101BackThenSwitch(navigation, tries + 1), 25);
      return;
    }
    if (navigation.getCurrentStackItem() != this) navigation.navigateBack();
    UI.post(this::tgx101SwitchToNextAccount, 120);
  }

  private void tgx101OnTabClick (int tab) {
    if (tgx101CheckDoubleTapAccount(tab)) return;
    tgx101OnTabClickNow(tab);
  }

  private void tgx101OnTabClickNow (int tab) {
    NavigationController navigation = context().navigation();
    ViewController<?> current = navigation != null ? navigation.getCurrentStackItem() : null;
    Integer currentTab = current != null ? tgx101TabRoots.get(current) : null;
    if (navigation == null || navigation.isAnimating() || currentTab == null) {
      tgx101Capsule.setSelectedTab(currentTab != null ? currentTab : Tgx101NavCapsule.TAB_CHATS, true); // a slide that led nowhere snaps back
      return;
    }
    if (currentTab == tab) {
      tgx101Capsule.setSelectedTab(tab, true);
      if (tab == Tgx101NavCapsule.TAB_CHATS && getViewPager().getCurrentItem() != 0) {
        getViewPager().setCurrentItem(0, true);
      }
      return;
    }
    tgx101Capsule.setSelectedTab(tab, true);
    tgx101Switching = true;
    if (tab != Tgx101NavCapsule.TAB_CHATS) tgx101SetFabHidden(true);
    if (tab == Tgx101NavCapsule.TAB_CHATS) {
      navigation.setTgx101BlurFade(true);
      tgx101ApplyCapsulePadding(tab);
      if (!navigation.navigateBack()) navigation.setTgx101BlurFade(false);
      return;
    }
    tgx101OpenTab(tab); // user 2026-10-06: «переход на контакты слишком долгий» — no delay, a quick fade instead of a slide
  }

  // TGx101 (user 2026-12-14 «переключение как в эталоне или лучше», recorded against the reference): every tap built its
  // screen anew — Settings 476/567 ms from the finger, Profile 405, Contacts 223 (journal «screen → … after the finger») —
  // and Chats destroyed it. The tab screens are kept ready: made once (ahead, in a pause), taken off the stack without
  // being destroyed, shown again as they were
  /** the birthdays' bar was put away in one folder — in all of them */
  void tgx101CheckBirthdays () {
    androidx.collection.SparseArrayCompat<ViewController<?>> all = getAllCachedControllers();
    if (all != null) for (int i = 0; i < all.size(); i++) {
      if (all.valueAt(i) instanceof ChatsController) ((ChatsController) all.valueAt(i)).tgx101CheckBirthdays();
    }
  }

  private final android.util.SparseArray<ViewController<?>> tgx101TabScreens = new android.util.SparseArray<>();

  private @Nullable ViewController<?> tgx101KeptTab (int tab) {
    ViewController<?> c = tgx101TabScreens.get(tab);
    if (c != null && (c.isDestroyed() || c.tdlib() != tdlib)) {
      tgx101TabScreens.remove(tab);
      c = null;
    }
    return c;
  }

  private void tgx101KeepTab (int tab, ViewController<?> c) {
    ViewController<?> old = tgx101TabScreens.get(tab);
    if (old != null && old != c) tgx101DropTab(old);
    c.tgx101KeepAlive = true;
    tgx101TabScreens.put(tab, c);
  }

  private static void tgx101DropTab (ViewController<?> c) {
    c.tgx101KeepAlive = false;
    if (!c.isDestroyed() && c.navigationController() == null) c.destroy(); // one on the stack is destroyed by the stack
  }

  private void tgx101DropTabs () {
    for (int i = 0; i < tgx101TabScreens.size(); i++) tgx101DropTab(tgx101TabScreens.valueAt(i));
    tgx101TabScreens.clear();
  }

  /** one tab screen made ahead in a pause on the chats (nothing touched for 1.2 s, nothing moving): Settings first — the
   *  slowest to make — then Profile; Contacts wait for their first sync and are made on the first tap */
  private final Runnable tgx101PrepareTabsLater = this::tgx101PrepareTabs;

  /** (Lenovo S820, Android 4.2, 2026-12-29): there the screens made ahead — the storage, Settings, Profile — stood the main
   *  screen for seconds right after the start, on top of the chats' own loading. Each is made on its tap or pull instead */
  private static boolean tgx101MakesAhead () {
    return android.os.Build.VERSION.SDK_INT >= 21;
  }

  // (user 2026-12-31 09:30 and 15:56 «пролаг при переключении между папками», journal of Vivo): with one page kept on each side
  // the pager took the far folder out of the window and put the next one in at the very moment a swipe came to rest — both lists
  // attached and laid out again in that one frame, 12–18 ms of it, and a frame of 120 Hz was lost at the stop. Every folder is
  // kept in the window instead (held still while not on screen, see tgx101PausePagesBeside), added one by one in pauses
  private static final int TGX101_FOLDERS_KEPT = 8; // on each side; with more folders the farthest come and go as before
  private final Runnable tgx101KeepFoldersLater = this::tgx101KeepFolders;

  private void tgx101KeepFoldersSoon (long delay) {
    View own = getWrapUnchecked();
    if (own == null || !tgx101MakesAhead()) return;
    own.removeCallbacks(tgx101KeepFoldersLater);
    own.postDelayed(tgx101KeepFoldersLater, delay);
  }

  /** all the lists are about to be others: only the neighbours are made at once, the rest one by one in pauses, as after the start.
   *  (vivo 2026-12-31): the order of chats changed — every folder was built and laid out in one frame of 73 ms */
  private void tgx101LetFoldersGo () {
    ViewPager pager = getViewPager();
    if (pager == null || pager.getOffscreenPageLimit() <= 1) return;
    pager.setOffscreenPageLimit(1);
    tgx101KeepFoldersSoon(1200);
  }

  private void tgx101KeepFolders () {
    ViewPager pager = getViewPager();
    if (isDestroyed() || pager == null || !hasFolders() || !isFocused()) return; // asked again with the focus
    int limit = pager.getOffscreenPageLimit();
    if (limit >= Math.min(getPagerItemCount() - 1, TGX101_FOLDERS_KEPT)) return;
    NavigationController navigation = context().navigation();
    boolean busy = navigation == null || navigation.isAnimating() || !tgx101PagesStill() || org.thunderdog.challegram.BaseActivity.tgx101RecentlyTouched(600);
    if (!busy) {
      pager.setOffscreenPageLimit(limit + 1);
      tgx101PausePagesBeside(getCurrentPagerItemPosition()); // the one just made is not on screen
    }
    tgx101KeepFoldersSoon(busy ? 700 : 250);
  }

  private void tgx101PrepareTabs () {
    if (isDestroyed() || tgx101Capsule == null || !Settings.instance().tgx101NavCapsule()) return;
    NavigationController navigation = context().navigation();
    View own = getValue();
    if (own == null || navigation == null) return;
    if (!isFocused() || navigation.isAnimating() || org.thunderdog.challegram.BaseActivity.tgx101RecentlyTouched(1200)) {
      own.removeCallbacks(tgx101PrepareTabsLater);
      own.postDelayed(tgx101PrepareTabsLater, 1500);
      return;
    }
    ViewController<?> made = null;
    int tab = -1;
    if (tgx101Capsule.hasTab(Tgx101NavCapsule.TAB_SETTINGS) && tgx101KeptTab(Tgx101NavCapsule.TAB_SETTINGS) == null) {
      tab = Tgx101NavCapsule.TAB_SETTINGS;
      made = new SettingsController(context, tdlib);
    } else if (tgx101Capsule.hasTab(Tgx101NavCapsule.TAB_PROFILE) && tgx101KeptTab(Tgx101NavCapsule.TAB_PROFILE) == null) {
      TdApi.Chat self = tdlib.myUserId() != 0 ? tdlib.chat(ChatId.fromUserId(tdlib.myUserId())) : null;
      if (self != null) {
        tab = Tgx101NavCapsule.TAB_PROFILE;
        ProfileController p = new ProfileController(context, tdlib);
        p.setArguments(new ProfileController.Args(self, null, false));
        made = p;
      }
    }
    if (made == null) return;
    long t = android.os.SystemClock.uptimeMillis();
    View v = made.getValue();
    View root = navigation.getValue();
    if (root != null && root.getWidth() > 0 && v.getParent() == null) {
      int[] wh = tgx101StorageSize(root);
      tgx101LayOut(v, wh[0], wh[1]);
    }
    tgx101KeepTab(tab, made);
    tgx101TabRoots.put(made, tab);
    made.addFocusListener(tgx101TabFocus);
    org.thunderdog.challegram.Tgx101Diag.mark("tabs: " + made.getClass().getSimpleName() + " made ahead in " + (android.os.SystemClock.uptimeMillis() - t) + " ms");
    own.postDelayed(tgx101PrepareTabsLater, 1500); // the next one, in another pause
  }

  private void tgx101OpenTab (int tab) {
    if (isDestroyed())
      return;
    ViewController<?> kept = tgx101KeptTab(tab);
    if (kept != null) {
      org.thunderdog.challegram.Tgx101Diag.mark("tabs: " + kept.getClass().getSimpleName() + " shown as kept");
      tgx101PushTab(kept, tab);
      return;
    }
    switch (tab) {
      case Tgx101NavCapsule.TAB_CONTACTS:
        tdlib.contacts().startSyncIfNeeded(context, true, () -> {
          PeopleController c = new PeopleController(context, tdlib);
          c.setNeedSearch();
          tgx101PushTab(c, tab);
        });
        break;
      case Tgx101NavCapsule.TAB_CALLS:
        tgx101PushTab(new CallListController(context, tdlib), tab);
        break;
      case Tgx101NavCapsule.TAB_SETTINGS:
        tgx101PushTab(new SettingsController(context, tdlib), tab);
        break;
      case Tgx101NavCapsule.TAB_GAZETA:
        tgx101PushTab(new Tgx101GazetaController(context, tdlib), tab);
        break;
      case Tgx101NavCapsule.TAB_PROFILE: {
        // the own profile, as a tab: the chat with oneself is made first when it isn't known yet
        long myUserId = tdlib.myUserId();
        if (myUserId == 0) {
          tgx101PushTab(null, tab);
          break;
        }
        tdlib.client().send(new TdApi.CreatePrivateChat(myUserId, false), result -> runOnUiThreadOptional(() -> {
          ProfileController c = null;
          if (result.getConstructor() == TdApi.Chat.CONSTRUCTOR) {
            c = new ProfileController(context, tdlib);
            c.setArguments(new ProfileController.Args(tdlib.objectToChat(result), null, false));
          }
          tgx101PushTab(c, tab);
        }));
        break;
      }
    }
  }

  /**
   * TGx101 (user 2026-10-18, screenshot: the bottom menu over the last contact): every tab's lists end above the capsule,
   * not only the chats' and the settings' — a space under the last row of each vertical list in the tab's screen
   */
  private static void tgx101AddCapsuleSpace (@Nullable View view) {
    if (view == null || MainController.tgx101CapsuleSpace() == 0) return;
    if (view instanceof RecyclerView) {
      RecyclerView list = (RecyclerView) view;
      RecyclerView.LayoutManager manager = list.getLayoutManager();
      boolean vertical = !(manager instanceof androidx.recyclerview.widget.LinearLayoutManager) || ((androidx.recyclerview.widget.LinearLayoutManager) manager).getOrientation() == RecyclerView.VERTICAL;
      if (vertical && list.getTag(R.id.btn_tgx101CapsuleTabs) == null) {
        list.setTag(R.id.btn_tgx101CapsuleTabs, Boolean.TRUE);
        list.addItemDecoration(new RecyclerView.ItemDecoration() {
          @Override
          public void getItemOffsets (@androidx.annotation.NonNull android.graphics.Rect outRect, @androidx.annotation.NonNull View child, @androidx.annotation.NonNull RecyclerView parent, @androidx.annotation.NonNull RecyclerView.State state) {
            int position = parent.getChildAdapterPosition(child);
            outRect.bottom = position != RecyclerView.NO_POSITION && position == state.getItemCount() - 1 ? MainController.tgx101CapsuleSpace() : 0;
          }
        });
      }
      return;
    }
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++) tgx101AddCapsuleSpace(group.getChildAt(i));
    }
  }

  private void tgx101PushTab (@Nullable ViewController<?> c, int tab) {
    if (c == null) { // the screen couldn't be made: the pill goes back
      if (context().navigation() != null) context().navigation().setTgx101BlurFade(false);
      tgx101Switching = false;
      NavigationController navigation = context().navigation();
      ViewController<?> current = navigation != null ? navigation.getCurrentStackItem() : null;
      Integer currentTab = current != null ? tgx101TabRoots.get(current) : null;
      tgx101Capsule.setSelectedTab(currentTab != null ? currentTab : Tgx101NavCapsule.TAB_CHATS, true);
      return;
    }
    tgx101TabRoots.put(c, tab);
    c.addFocusListener(tgx101TabFocus);
    if (tab != Tgx101NavCapsule.TAB_CHATS) tgx101KeepTab(tab, c);
    NavigationController navigation = context().navigation();
    if (navigation != null && !navigation.isAnimating()) {
      navigation.setTgx101BlurFade(true);
      navigation.setControllerAnimated(c, false, true); // [chats, tab]: blur dissolve (variant C), the previous tab screen goes away
    } else {
      if (navigation != null) navigation.setTgx101BlurFade(false);
      tgx101Switching = false;
      ViewController<?> current = navigation != null ? navigation.getCurrentStackItem() : null;
      Integer currentTab = current != null ? tgx101TabRoots.get(current) : null;
      tgx101Capsule.setSelectedTab(currentTab != null ? currentTab : Tgx101NavCapsule.TAB_CHATS, true);
    }
  }

  public boolean tgx101CloseCapsuleMenu () {
    if (tgx101Capsule != null && tgx101Capsule.isMenuOpen()) {
      tgx101Capsule.closeMenu();
      return true;
    }
    return false;
  }

  /** TGx101: chat lists keep their last rows above the capsule */
  public static int tgx101CapsuleSpace () {
    return Settings.instance().tgx101NavCapsule() ? Screen.dp(org.thunderdog.challegram.widget.Tgx101NavCapsule.HEIGHT_DP + org.thunderdog.challegram.widget.Tgx101NavCapsule.MARGIN_DP * 2) : 0;
  }

  private void checkComposeWrapPaddings () {
    if (tgx101Capsule != null) {
      NavigationController navigation = context().navigation();
      Integer tab = navigation != null && navigation.getCurrentStackItem() != null ? tgx101TabRoots.get(navigation.getCurrentStackItem()) : null;
      tgx101ApplyCapsulePadding(tab != null ? tab : Tgx101NavCapsule.TAB_CHATS);
    }
    if (composeWrap != null) {
      int paddingBottom = (displayTabsAtBottom() ? getHeaderHeight() : 0) + extraBottomInsetWithoutIme + (tgx101Capsule != null && !tgx101Capsule.isCollapsed() ? Screen.dp(org.thunderdog.challegram.widget.Tgx101NavCapsule.HEIGHT_DP + org.thunderdog.challegram.widget.Tgx101NavCapsule.MARGIN_DP) : 0);
      composeWrap.setPadding(composeWrap.getPaddingLeft(), composeWrap.getPaddingTop(), composeWrap.getPaddingRight(), paddingBottom);
      composeWrap.setClipToPadding(paddingBottom == 0);
    }
  }

  private void checkPagerMargins () {
    if (!Config.CHAT_FOLDERS_HIDE_BOTTOM_BAR_ON_SCROLL && displayTabsAtBottom()) {
      Views.setBottomMargin(getViewPager(), getHeaderHeight());
      Views.setBottomMargin(pagerWrap, updateSnackBar != null ? Math.round(updateSnackBar.getHeight() * updateSnackBar.getVisibilityFactor()) : 0); // FIXME
    } else {
      Views.setBottomMargin(getViewPager(), 0);
      Views.setBottomMargin(pagerWrap, 0);
    }
  }

  private void checkHeaderMargins () {
    if (headerCell == null)
      return;
    ViewPagerHeaderViewCompact headerCellView = ((ViewPagerHeaderViewCompact) headerCell.getView());
    RecyclerView recyclerView = headerCellView.getRecyclerView();
    ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) recyclerView.getLayoutParams();
    if (params.rightMargin != 0 || params.leftMargin != 0) {
      params.leftMargin = 0;
      params.rightMargin = 0;
      recyclerView.setLayoutParams(params);
    }
    int paddingLeft, paddingRight;
    if (displayTabsAtBottom()) {
      paddingLeft = paddingRight = 0;
      recyclerView.setPadding(0, 0, 0, 0);
    } else {
      recyclerView.setClipToPadding(false);
      recyclerView.setPadding(Screen.dp(12), 0, Screen.dp(12), 0);
      int menuWidth = Screen.dp(44f);
      if (Passcode.instance().isEnabled()) {
        menuWidth += Screen.dp(48f);
      }
      menuWidth += tgx101StoriesStackWidth(); // the tabs end before the stories stack, not under it
      menuWidth += tgx101ProxyPing != null ? tgx101ProxyPing.takenWidth() : 0; // and before the proxy's ping (user 2026-12-04)
      int backWidth = Settings.instance().tgx101NavCapsule() ? 0 : Screen.dp(44f); // TGx101: no ☰ with the capsule
      if (Lang.rtl()) {
        paddingLeft = menuWidth;
        paddingRight = backWidth;
      } else {
        paddingLeft = backWidth;
        paddingRight = menuWidth;
      }
    }
    if (headerCellView.getPaddingLeft() != paddingLeft || headerCellView.getPaddingRight() != paddingRight) {
      headerCellView.setPadding(paddingLeft, headerCellView.getPaddingTop(), paddingRight, headerCellView.getPaddingBottom());
    }
  }

  private SnackBar updateSnackBar;

  private void onAppUpdateAvailable (boolean isApk, boolean immediate) {
    if (updateSnackBar == null) {
      updateSnackBar = new SnackBar(context);
      Views.setPaddingBottom(updateSnackBar, extraBottomInsetWithoutIme);
      updateSnackBar.setCallback(new SnackBar.Callback() {
        @Override
        public void onSnackBarTransition (SnackBar v, float factor) {
          float offsetBySnackBar = v.getMeasuredHeight() * factor;
          composeWrap.setTranslationY(-offsetBySnackBar);
          boolean tabsAtBottom = displayTabsAtBottom();
          if (Config.CHAT_FOLDERS_HIDE_BOTTOM_BAR_ON_SCROLL) {
            bottomBarOffsetBySnackBar = -offsetBySnackBar;
            invalidateBottomBarOffset();
          } else if (tabsAtBottom) {
            Views.setBottomMargin(pagerWrap, Math.round(offsetBySnackBar)); // FIXME
          }
          if (tabsAtBottom) {
            updateBottomBarMargins();
          }
        }

        @Override
        public void onDestroySnackBar (SnackBar v) {
          if (Config.CHAT_FOLDERS_HIDE_BOTTOM_BAR_ON_SCROLL) {
            bottomBarOffsetBySnackBar = 0;
            invalidateBottomBarOffset();
          } else {
            Views.setBottomMargin(pagerWrap, 0); // FIXME
          }
          if (updateSnackBar == v) {
            mainWrap.removeView(updateSnackBar);
            updateSnackBar.removeThemeListeners(MainController.this);
            updateSnackBar = null;
          }
        }
      });
      updateSnackBar.addThemeListeners(this);
      updateSnackBar.setText(Lang.getString(R.string.AppUpdateReady));
      mainWrap.addView(updateSnackBar);
    }
    updateSnackBar.setAction(Lang.getString(isApk ? R.string.AppUpdateInstall : R.string.AppUpdateRestart), context().appUpdater()::installUpdate, !isApk);
    updateSnackBar.showSnackBar(!immediate && isFocused());
  }

  @Override
  public void onAppUpdateStateChanged (int state, int oldState, boolean isApk) {
    if (state == AppUpdater.State.READY_TO_INSTALL) {
      onAppUpdateAvailable(isApk, false);
    } else if (updateSnackBar != null) {
      updateSnackBar.dismissSnackBar(isFocused());
    }
  }

  @Override
  public void destroy () {
    tgx101DropTabs();
    View own = getValue();
    if (own != null) { // (leaks check 2026-12-27) the 90 s refresh waited in the queue and held the closed window all that time
      own.removeCallbacks(tgx101RefreshStorage);
      own.removeCallbacks(tgx101MeasureLater);
      own.removeCallbacks(tgx101PrepareTabsLater);
      own.removeCallbacks(tgx101HideStrayKeyboard);
    }
    UI.removePendingRunnable(tgx101PrepareChat);
    if (tgx101PreparedStorage != null) {
      tgx101PreparedStorage.destroy();
      tgx101PreparedStorage = null;
    }
    super.destroy();
    if (tgx101Capsule != null && tgx101Capsule.getParent() instanceof ViewGroup) {
      ((ViewGroup) tgx101Capsule.getParent()).removeView(tgx101Capsule); // the capsule sits in the navigation, not in this screen
    }
    tdlib.listeners().removeOptionListener(this);
    context().appUpdater().removeListener(this);
    tdlib.context().global().removeCountersListener(this);
    Settings.instance().removeChatFolderSettingsListener(this);
    tdlib.listeners().unsubscribeFromChatFoldersUpdates(this);
    if (chatListUnreadCountListener != null) {
      tdlib.listeners().removeTotalChatCounterListener(chatListUnreadCountListener);
      chatListUnreadCountListener = null;
    }
    if (defaultCounterListener != null) {
      tdlib.listeners().removeTotalChatCounterListener(defaultCounterListener);
      defaultCounterListener = null;
      defaultMainItem = null;
    }
    if (chatListPositionListener != null) {
      tdlib.settings().removeChatListPositionListener(chatListPositionListener);
      chatListPositionListener = null;
    }
  }

  private void showSuggestions () {
    if (!UI.inUiThread())
      throw new IllegalStateException();
    if (showLanguageSuggestion()) {
      return;
    }
    if (showEmojiUpdateSuggestion()) {
      return;
    }
    if (showFoldersSetupSuggestion()) {
      return;
    }
  }

  private TdApi.LanguagePackInfo loadingLanguagePack;

  private boolean showLanguageSuggestion () {
    String languagePackId = tdlib.suggestedLanguagePackId();
    TdApi.LanguagePackInfo languagePack = Settings.instance().suggestedLanguagePackInfo(languagePackId, tdlib);
    if (languagePack == null) {
      loadingLanguagePack = null;
      return false;
    }
    if (loadingLanguagePack != null && loadingLanguagePack.id.equals(languagePack.id))
      return true;
    loadingLanguagePack = languagePack;
    String[] keys = Lang.getKeys(new int[] {
      R.string.language_continueInLanguage,
      R.string.language_continueInLanguagePopupText,
      R.string.language_appliedLanguage
    });
    tdlib.getStrings(languagePack, keys, cloudStrings -> {
      boolean isBadLanguage = cloudStrings == null || cloudStrings.size() < keys.length;
      if (isBadLanguage) {
        Log.w("Suggested language is bad, ignoring. languagePackId:%s", languagePack.id);
        if (loadingLanguagePack != null && languagePack.id.equals(loadingLanguagePack.id))
          loadingLanguagePack = null;
        return;
      }
      tdlib.ui().post(() -> {
        if (!isDestroyed() && loadingLanguagePack != null && languagePack.id.equals(loadingLanguagePack.id)) {
          IntList ids = new IntList(3);
          StringList strings = new StringList(3);
          IntList colors = new IntList(3);
          IntList icons = new IntList(3);

          ids.append(R.id.btn_done);
          strings.append(TD.findOrdinary(cloudStrings, Lang.getResourceEntryName(R.string.language_continueInLanguage), () -> Lang.getString(R.string.language_continueInLanguage)));
          colors.append(OptionColor.BLUE);
          icons.append(R.drawable.baseline_check_24);

          ids.append(R.id.btn_cancel);
          icons.append(R.drawable.baseline_cancel_24);
          colors.append(OptionColor.NORMAL);
          strings.append(R.string.Cancel);

          ids.append(R.id.btn_languageSettings);
          strings.append(R.string.MoreLanguages);
          colors.append(OptionColor.NORMAL);
          icons.append(R.drawable.baseline_language_24);

          CharSequence text = Strings.buildMarkdown(this, TD.findOrdinary(cloudStrings, Lang.getResourceEntryName(R.string.language_continueInLanguagePopupText), () -> Lang.getString(R.string.language_continueInLanguagePopupText)), null);

          PopupLayout popupLayout = showOptions(text, ids.get(), strings.get(), colors.get(), icons.get(), (itemView, id) -> {
            if (id == R.id.btn_done) {
              tdlib.applyLanguage(languagePack, applySuccess -> {
                if (applySuccess) {
                  UI.showToast(R.string.language_appliedLanguage, Toast.LENGTH_SHORT);
                  Settings.instance().setRecommendedLanguagePackId(languagePackId);
                }
              }, true);
            } else if (id == R.id.btn_cancel) {
              Settings.instance().setRecommendedLanguagePackId(languagePackId);
            } else if (id == R.id.btn_languageSettings) {
              Settings.instance().setRecommendedLanguagePackId(languagePackId);
              navigateTo(new SettingsLanguageController(context, tdlib));
            }
            return true;
          });
          if (popupLayout != null) {
            popupLayout.setDisableCancelOnTouchDown(true);
          }
          loadingLanguagePack = null;
        }
      });
    });
    return true;
  }

  private boolean showEmojiUpdateSuggestion () {
    Settings.EmojiPack emojiPack = Settings.instance().getOutdatedEmojiPack();
    if (emojiPack == null)
      return false;
    tdlib.ui().postDelayed(() -> {
      if (!isFocused() || isDestroyed() || context.isPasscodeShowing())
        return;
      showOptions(Lang.getStringBold(R.string.EmojiSetUpdated, emojiPack.displayName), new int[] {R.id.btn_downloadFile, R.id.btn_cancel}, new String[] {Lang.getString(R.string.EmojiSetUpdate), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.BLUE, OptionColor.NORMAL}, new int[] {R.drawable.baseline_sync_24, R.drawable.baseline_cancel_24}, (v, id) -> {
        if (id == R.id.btn_downloadFile) {
          SettingsCloudEmojiController c = new SettingsCloudEmojiController(context, tdlib);
          c.setArguments(new SettingsCloudController.Args<>(emojiPack));
          navigateTo(c);
        } else if (id == R.id.btn_cancel) {
          Settings.instance().revokeOutdatedEmojiPack();
        }
        return true;
      });
    }, 100);
    return true;
  }

  private boolean foldersAlertShown;

  private boolean showFoldersSetupSuggestion () {
    if (isFocused() && hasFolders() && Settings.instance().hasPendingFeatureAddedNotification(FeatureAvailability.Feature.CHAT_FOLDERS) && !foldersAlertShown) {
      foldersAlertShown = true;
      ChatFoldersFeatureController c = new ChatFoldersFeatureController(context(), tdlib());
      c.show();
      c.setDismissListener(popup -> {
        if (!isNavigationAnimating()) {
          Settings.instance().revokeFeatureNotifications(FeatureAvailability.Feature.CHAT_FOLDERS);
          showFolderTooltip(ChatPosition.CHAT_LIST_MAIN, Lang.getString(R.string.HoldToEditChatFoldersHint));
        }
      });
      return true;
    }
    return false;
  }

  private CancellationSignal suggestionsSignal;

  @Override
  protected void onFocusStateChanged () {
    super.onFocusStateChanged();
    if (suggestionsSignal != null) {
      suggestionsSignal.cancel();
      suggestionsSignal = null;
    }
    if (isFocused()) {
      CancellationSignal signal = new CancellationSignal();
      suggestionsSignal = signal;
      tdlib.awaitConnection(() -> {
        executeOnUiThreadOptional(() -> {
          if (isFocused() && !signal.isCanceled()) {
            signal.cancel();
            showSuggestions();
          }
        });
      });
    }
  }

  private boolean oneShot;

  // (journal of a Lenovo S820, Android 4.2, 2026-12-22): the chat screen made ahead stood the chat list 1.5–1.8 s right as
  // it opened. On old phones it is made once the finger has rested; a chat opened sooner makes it itself
  private final Runnable tgx101PrepareChat = new Runnable() {
    private boolean classesReady;

    @Override
    public void run () {
      if (isDestroyed() || ((MainActivity) context()).getMessagesController(tdlib, false) != null) return;
      if (!isFocused() || context().isActivityBusyWithSomething() || org.thunderdog.challegram.BaseActivity.tgx101RecentlyTouched(3000)) {
        UI.post(this, 1500);
        return;
      }
      if (!classesReady && android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.LOLLIPOP) {
        // (2026-12-29) the old runtime checks these big classes whole on their first use, longer than the screen itself is
        // made: a step of its own, and the finger is answered between the two
        classesReady = true;
        try {
          Class.forName(MessagesController.class.getName());
          Class.forName(org.thunderdog.challegram.component.chat.MessagesManager.class.getName());
          Class.forName(org.thunderdog.challegram.component.chat.InputView.class.getName());
        } catch (ClassNotFoundException ignored) { }
        UI.post(this, 300);
        return;
      }
      ((MainActivity) context()).getMessagesController(tdlib, true);
    }
  };

  private final Runnable tgx101HideStrayKeyboard = () -> {
    if (isDestroyed() || inSearchMode() || !isFocused() || !context.isKeyboardVisible()) return;
    if (context.navigation() != null && context.navigation().getCurrentStackItem() != this) return;
    android.view.View focused = context.getCurrentFocus();
    if (focused != null) focused.clearFocus();
    org.thunderdog.challegram.tool.Keyboard.hide(focused != null ? focused : getValue());
    org.thunderdog.challegram.Tgx101Diag.mark("main: keyboard came back over the chats list — hidden again");
  };

  @Override
  public void onFocus () {
    super.onFocus();
    org.thunderdog.challegram.data.Tgx101Badges.refresh(null); // at most every six hours
    Tgx101NewLogin.onMainFocus(this); // TGx101: a new login that came while the chats were away
    if (getValue() != null) {
      if (tgx101MakesAhead()) getValue().postDelayed(this::tgx101PrepareStorage, 700); // after the chats settle
      getValue().postDelayed(tgx101MeasureLater, 2200); // and laid out again once its own loads came
      getValue().removeCallbacks(tgx101RefreshStorage);
      getValue().postDelayed(tgx101RefreshStorage, 900);
      getValue().removeCallbacks(tgx101PrepareTabsLater);
      if (tgx101MakesAhead()) getValue().postDelayed(tgx101PrepareTabsLater, 2500); // the bottom menu's screens, ready before their tap
      tgx101KeepFoldersSoon(1200);
    }
    Tgx101Bird.sync(this); // back from MagiX: shown or not, and the ring
    tgx101CheckTries();
    ViewController<?> page = getCurrentPagerItem();
    if (page instanceof ChatsController) ((ChatsController) page).tgx101CheckStorageRow(); // the storage's row: settings may have changed
    // TGx101 (user's log 2026-10-06 23:29): swiped back from a chat with the keyboard up — the chats page itself doesn't
    // get focus here, so the main screen hides it (the list has no input)
    if (!inSearchMode() && context.isKeyboardVisible()) {
      android.view.View focused = context.getCurrentFocus();
      org.thunderdog.challegram.tool.Keyboard.hide(focused != null ? focused : getValue());
      org.thunderdog.challegram.Tgx101Diag.mark("main: keyboard left over from a chat — hidden");
    }
    // TGx101 (2026-10-23, cold start after the app was closed with a chat's keyboard up): the system brings the keyboard
    // back once the window gets focus (~0.15 s after the hide above) and it hung over the chats list — the keys took taps
    // meant for the list. Checked again once the window has settled
    if (getValue() != null) {
      getValue().removeCallbacks(tgx101HideStrayKeyboard);
      getValue().postDelayed(tgx101HideStrayKeyboard, 350);
      getValue().postDelayed(tgx101HideStrayKeyboard, 800);
    }
    // FIXME check tdlib.isUnauthorized()
    tdlib.context().changePreferredAccountId(tdlib.id(), TdlibManager.SWITCH_REASON_NAVIGATION);
    if (UI.TEST_MODE == UI.TEST_MODE_USER) {
      UI.TEST_MODE = UI.TEST_MODE_NONE;
    }
    if (!oneShot) {
      oneShot = true;
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
        UI.post(tgx101PrepareChat, 8000); // at 3 s the chats were still loading there
      } else {
        ((MainActivity) context()).getMessagesController(tdlib, true);
      }
    }
    showAnnoyingAlertsForCompliance(false);
  }

  private boolean syncContactsInitiated;

  private void syncContacts (Runnable after) {
    if (!syncContactsInitiated) {
      tdlib.contacts().startSyncIfNeeded(context(), false, () -> {
        syncContactsInitiated = true;
        U.run(after);
      });
    } else {
      U.run(after);
    }
  }

  private void addStartupMarker () {
    if (Config.ENABLE_TEST_HOOKS) {
      tdlib.awaitConnection(() -> runOnUiThreadOptional(() -> {
        ViewGroup group = (ViewGroup) getWrapUnchecked();
        if (group.findViewById(R.id.startup_marker) == null) {
          group.addView(newStartupMarker());
        }
      }));
    }
  }

  private static boolean tgx101PhoneBookSynced;
  private boolean notificationsRequested;
  private static boolean localNetworkAccessChecked;

  private void showAnnoyingAlertsForCompliance (boolean fromAppResume) {
    if (Config.ENABLE_TEST_HOOKS) {
      addStartupMarker();
    }
    // TGx101: bring the phone book copy of Telegram contacts up to date once per launch
    if (!tgx101PhoneBookSynced) {
      tgx101PhoneBookSynced = true;
      org.thunderdog.challegram.telegram.TdlibPhoneBookSync.instance().fullResync(context(), tdlib);
    }
    if (checkSyncAlert()) {
      return;
    }
    tdlib.checkDeadlocks(() -> runOnUiThreadOptional(() -> {
      if (isFocused() && context.getActivityState() == UI.State.RESUMED) {
        // TGx101: ask for the notification permission once, not on every return to the app
        // (from Telegram X FOSS by Amano Team)
        boolean requested = false;
        if (Settings.instance().needTutorial(Settings.TUTORIAL_NOTIFICATION_PERMISSION)) {
          Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_NOTIFICATION_PERMISSION);
          requested = context().permissions().requestPostNotifications(granted -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && granted) {
              tdlib.notifications().onNotificationPermissionGranted();
            }
            syncContacts(this::checkLocalNetworkAccess);
          });
        }
        if (!requested) {
          syncContacts(this::checkLocalNetworkAccess);
        }
      }
    }, null, 1000L));
  }

  private void checkLocalNetworkAccess () {
    if (!localNetworkAccessChecked) {
      localNetworkAccessChecked = true;
      tdlib.ui().requestLocalNetworkAccess(this, true);
    }
  }

  @Override
  protected int getBackButton () {
    return Settings.instance().tgx101NavCapsule() ? BackHeaderButton.TYPE_NONE : BackHeaderButton.TYPE_MENU; // TGx101: the capsule replaces ☰
  }

  @Override
  protected boolean useDrawer () {
    return !Settings.instance().tgx101NavCapsule(); // user 2026-10-06: with the capsule the side menu is not needed
  }

  @Override
  public boolean tgx101DrawerBySwipe () {
    // (user 2026-10-20 «вправо — в Хранилище, меню — кнопкой ☰»): on the first folder the swipe right is the storage's
    return !(getCurrentPagerItemPosition() == 0 && Settings.instance().tgx101SwipeToStorage()); // storage, or Saved Messages with it off
  }

  @Override
  public boolean canSlideBackFrom (NavigationController navigationController, float x, float y) {
    if (!super.canSlideBackFrom(navigationController, x, y)) {
      return false;
    }
    if (headerCell != null) {
      int top, bottom;
      if (displayTabsAtBottom()) {
        top = Views.getLocationInWindow(headerCell.getView())[1];
        bottom = top + headerCell.getView().getHeight();
      } else {
        top = HeaderView.getTopOffset();
        bottom = HeaderView.getSize(true);
      }
      if (y < bottom && y >= top && x < headerCell.getView().getMeasuredWidth()) {
        return !((ViewPagerHeaderViewCompact) headerCell.getView()).canScrollLeft();
      }
    }
    return true;
  }

  @Override
  protected int getMenuButtonsWidth () {
    return 0; // disable header margins
  }

  public boolean showComposeWrap (ViewController<?> controller) {
    if (!inSearchMode() && (controller == null || getCurrentPagerItem() == controller)) {
      composeWrap.show();
      tgx101SyncCapsuleWithFab();
      return true;
    }
    return false;
  }

  private boolean showHideCompose (ViewController<?> controller, boolean show) {
    if (getCurrentPagerItem() == controller) {
      if (show) {
        if (Config.CHAT_FOLDERS_HIDE_BOTTOM_BAR_ON_SCROLL) {
          showBottomBar();
        }
        tgx101SyncCapsuleWithFab();
        return showComposeWrap(null);
      } else {
        if (getCurrentPagerItemId() == MAIN_PAGER_ITEM_ID) {
          ChatsController c = findMainChatsController();
          if (c != null && c.isPullingArchive()) {
            return false;
          }
        }
        composeWrap.hide();
        tgx101SyncCapsuleWithFab();
        if (Config.CHAT_FOLDERS_HIDE_BOTTOM_BAR_ON_SCROLL) {
          hideBottomBar();
        }
        return true;
      }
    }
    return false;
  }

  // Controllers

  private static final int POSITION_CHATS = 0;
  private static final int POSITION_CALLS = 1;
  private static final int POSITION_PEOPLE = 2;

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({FILTER_NONE, FILTER_ARCHIVE, FILTER_PRIVATE, FILTER_GROUPS, FILTER_CHANNELS, FILTER_BOTS, FILTER_UNREAD, FILTER_ADMIN})
  private @interface Filter { }

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({FILTER_NONE, FILTER_PRIVATE, FILTER_GROUPS, FILTER_CHANNELS, FILTER_BOTS, FILTER_UNREAD, FILTER_ADMIN, NO_PENDING_FILTER})
  private @interface PendingFilter { }

  private static final int FILTER_NONE = 0;
  private static final int FILTER_ARCHIVE = 1;
  private static final int FILTER_PRIVATE = 2;
  private static final int FILTER_GROUPS = 3;
  private static final int FILTER_CHANNELS = 4;
  private static final int FILTER_BOTS = 5;
  private static final int FILTER_UNREAD = 6;
  private static final int FILTER_ADMIN = 7; // TGx101 (user 2026-12-31, mockup 4)

  private static final int[] FILTERS = {
    FILTER_NONE,
    FILTER_ARCHIVE,
    FILTER_PRIVATE,
    FILTER_GROUPS,
    FILTER_CHANNELS,
    FILTER_BOTS,
    FILTER_UNREAD,
    FILTER_ADMIN,
  };

  private static final int[] GLOBAL_FILTERS = {
    FILTER_NONE,
    FILTER_PRIVATE,
    FILTER_GROUPS,
    FILTER_CHANNELS,
    FILTER_BOTS,
    FILTER_UNREAD,
    FILTER_ADMIN,
  };

  private boolean useGlobalFilter () {
    return displayTabsAtBottom();
  }

  private @Filter int getSelectedFilter (long pagerItemId) {
    if (useGlobalFilter() && globalFilter != FILTER_NONE) {
      return globalFilter;
    }
    return pagerChatListFilters.get(pagerItemId, FILTER_NONE);
  }

  private void setSelectedFilter (long pagerItemId, @Filter int filter) {
    if (filter != FILTER_NONE) {
      pagerChatListFilters.put(pagerItemId, filter);
    } else {
      pagerChatListFilters.delete(pagerItemId);
    }
  }

  private boolean hasSelectedFilters () {
    for (int i = 0; i < pagerChatListFilters.size(); i++) {
      if (pagerChatListFilters.valueAt(i) != FILTER_NONE) {
        return true;
      }
    }
    return false;
  }

  @Override
  protected int getPagerItemCount () {
    return hasFolders() ? pagerChatLists.size() : 2;
  }

  protected long getPagerItemId (int position) {
    if (hasFolders()) {
      return getPagerItemId(pagerChatLists.get(position));
    }
    if (position == POSITION_CHATS) {
      return MAIN_PAGER_ITEM_ID;
    }
    return position;
  }

  private long getPagerItemId (TdApi.ChatList chatList) {
    switch (chatList.getConstructor()) {
      case TdApi.ChatListMain.CONSTRUCTOR:
        return MAIN_PAGER_ITEM_ID;
      case TdApi.ChatListArchive.CONSTRUCTOR:
        return ARCHIVE_PAGER_ITEM_ID;
      case TdApi.ChatListFolder.CONSTRUCTOR:
        return ((TdApi.ChatListFolder) chatList).chatFolderId;
      default:
        throw new UnsupportedOperationException();
    }
  }

  @Override
  public boolean onPagerItemLongClick (int index) {
    if (hasFolders()) {
      TdApi.ChatList chatList = pagerChatLists.get(index);
      showChatListOptions(chatList);
      return true;
    } else if (Config.ENABLE_DELETE_CALL_HISTORY && index == POSITION_CALLS) {
      ViewController<?> controller = getCachedControllerForPosition(index);
      if (controller instanceof CallListController && ((CallListController) controller).hasRecentCalls()) {
        tdlib.ui().showClearCallHistoryOptions(this);
        return true;
      }
    }
    return false;
  }

  private ChatsController newChatsController (TdApi.ChatList chatList, @Filter int filter) {
    ChatsController chats = new ChatsController(this.context, tdlib).setParent(this);
    ChatFilter chatFilter;
    switch (filter) {
      case FILTER_NONE:
        chatFilter = null;
        break;
      case FILTER_UNREAD:
        chatFilter = ChatFilter.unreadFilter(tdlib);
        break;
      case FILTER_PRIVATE:
        chatFilter = ChatFilter.privateFilter(tdlib);
        break;
      case FILTER_GROUPS:
        chatFilter = ChatFilter.groupsFilter(tdlib);
        break;
      case FILTER_CHANNELS:
        chatFilter = ChatFilter.channelsFilter(tdlib);
        break;
      case FILTER_BOTS:
        chatFilter = ChatFilter.botsFilter(tdlib);
        break;
      case FILTER_ADMIN:
        chatFilter = ChatFilter.tgx101AdminFilter(tdlib);
        chats.tgx101SetAdminOnly();
        break;
      case FILTER_ARCHIVE:
      default:
        throw new IllegalArgumentException();
    }
    if (chatFilter != null) {
      chats.setArguments(new ChatsController.Arguments(chatFilter).setTag(filter).setChatList(chatList).setIsBase(true));
    } else if (chatList != null) {
      chats.setArguments(new ChatsController.Arguments(chatList).setTag(filter).setIsBase(true));
    }
    return chats;
  }

  private CharSequence getMenuSectionName (long pagerItemId, int pagerItemPosition, boolean hasFolders, @ChatFolderStyle int chatFolderStyle, boolean upperCase) {
    int selectedFilter = getSelectedFilter(pagerItemId);
    boolean isMain = pagerItemId == MAIN_PAGER_ITEM_ID;
    boolean isArchive = pagerItemId == ARCHIVE_PAGER_ITEM_ID;
    if (!isMain && !isArchive) {
      throw new UnsupportedOperationException();
    }
    boolean showAsArchive = (isMain && menuNeedArchive) || isArchive;
    if (hasFolders) {
      String source;
      boolean iconOnly = chatFolderStyle == ChatFolderStyle.ICON_ONLY || (isMain && pagerItemPosition == 0);
      if (iconOnly) {
        source = "";
      } else if (showAsArchive) {
        source = Lang.getString(getArchiveSectionNameRes(FILTER_NONE, chatFolderStyle));
      } else {
        source = Lang.getString(getMainSectionNameRes(FILTER_NONE, /* hasFolders */ true));
      }
      if (upperCase) {
        source = Lang.uppercase(source);
      }
      if (useGlobalFilter() && selectedFilter == globalFilter || selectedFilter == FILTER_NONE) {
        return source;
      }
      return appendFilterIcon(source, selectedFilter);
    }
    String sectionName;
    if (showAsArchive) {
      sectionName = Lang.getString(getArchiveSectionNameRes(selectedFilter, chatFolderStyle));
    } else {
      sectionName = Lang.getString(getMainSectionNameRes(selectedFilter, hasFolders));
    }
    return upperCase ? Lang.uppercase(sectionName) : sectionName;
  }

  @StringRes
  private int getMainSectionNameRes (int selectedFilter, boolean hasFolders) {
    if (selectedFilter != FILTER_NONE) {
      return getFilterName(selectedFilter);
    }
    return hasFolders ? R.string.CategoryMain : R.string.Chats;
  }

  @StringRes
  private int getArchiveSectionNameRes (int selectedFilter, @ChatFolderStyle int chatFolderStyle) {
    if (chatFolderStyle == ChatFolderStyle.LABEL_ONLY) {
      switch (selectedFilter) {
        case FILTER_UNREAD:
          return R.string.CategoryArchiveUnread;
        case FILTER_PRIVATE:
          return R.string.CategoryArchivePrivate;
        case FILTER_GROUPS:
          return R.string.CategoryArchiveGroup;
        case FILTER_CHANNELS:
          return R.string.CategoryArchiveChannels;
        case FILTER_BOTS:
          return R.string.CategoryArchiveBots;
        case FILTER_ADMIN:
          return R.string.Tgx101AdminChats;
        case FILTER_NONE:
        case FILTER_ARCHIVE:
          return R.string.CategoryArchive;
        default:
          throw new UnsupportedOperationException("selectedFilter=" + selectedFilter);
      }
    }
    return selectedFilter == FILTER_NONE ? R.string.CategoryArchive : getFilterName(selectedFilter);
  }

  private CharSequence getFolderSectionName (long pagerItemId, CharSequence folderName, @ChatFolderStyle int chatFolderStyle) {
    int selectedFilter = getSelectedFilter(pagerItemId);
    CharSequence sectionName;
    if (selectedFilter != FILTER_NONE) {
      CharSequence source = chatFolderStyle == ChatFolderStyle.ICON_ONLY ? "" : folderName;
      if (useGlobalFilter() && selectedFilter == globalFilter) {
        sectionName = source;
      } else {
        sectionName = appendFilterIcon(source, selectedFilter);
      }
    } else {
      sectionName = chatFolderStyle == ChatFolderStyle.ICON_ONLY ? "" : folderName;
    }
    return Emoji.instance().replaceEmoji(sectionName);
  }

  @CheckResult
  private CharSequence appendFilterIcon (CharSequence source, @Filter int selectedFilter) {
    SpannableString string = new SpannableString(source + (StringUtils.isEmpty(source) ? "∇" : " ∇"));
    int filterIcon = getFilterVariantIcon(selectedFilter);
    string.setSpan(new IconSpan(filterIcon, ColorId.NONE), string.length() - 1, string.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
    return string;
  }

  private @StringRes int getGlobalFilterName (@Filter int filter) {
    return filter == FILTER_NONE ? R.string.Chats : getFilterName(filter);
  }

  private @StringRes int getFilterName (@Filter int filter) {
    switch (filter) {
      case FILTER_UNREAD:
        return R.string.CategoryUnread;
      case FILTER_PRIVATE:
        return R.string.CategoryPrivate;
      case FILTER_GROUPS:
        return R.string.CategoryGroup;
      case FILTER_CHANNELS:
        return R.string.CategoryChannels;
      case FILTER_BOTS:
        return R.string.CategoryBots;
      case FILTER_ADMIN:
        return R.string.Tgx101AdminChats;
      case FILTER_ARCHIVE:
        return R.string.CategoryArchive;
      case FILTER_NONE:
        return R.string.NoFilter;
      default:
        throw new UnsupportedOperationException("filter=" + filter);
    }
  }

  @DrawableRes
  private int getFilterIcon (@Filter int filter, boolean isGlobal) {
    switch (filter) {
      case FILTER_NONE:
        return isGlobal ? R.drawable.baseline_forum_24 : R.drawable.baseline_filter_variant_remove_24;
      case FILTER_PRIVATE:
        return R.drawable.baseline_person_24;
      case FILTER_GROUPS:
        return R.drawable.baseline_group_24;
      case FILTER_CHANNELS:
        return R.drawable.baseline_bullhorn_24;
      case FILTER_ARCHIVE:
        return R.drawable.baseline_archive_24;
      case FILTER_BOTS:
        return R.drawable.deproko_baseline_bots_24;
      case FILTER_ADMIN:
        return R.drawable.baseline_security_24;
      case FILTER_UNREAD:
        return R.drawable.baseline_mark_chat_unread_24;
      default:
        throw new UnsupportedOperationException("filter = " + filter);
    }
  }

  @DrawableRes
  private int getFilterVariantIcon (@Filter int filter) {
    switch (filter) {
      case FILTER_NONE:
      case FILTER_ARCHIVE:
        return ResourcesCompat.ID_NULL;
      case FILTER_PRIVATE:
        return R.drawable.baseline_filter_variant_user_18;
      case FILTER_GROUPS:
        return R.drawable.baseline_filter_variant_group_18;
      case FILTER_CHANNELS:
        return R.drawable.baseline_filter_variant_channel_18;
      case FILTER_BOTS:
        return R.drawable.baseline_filter_variant_bot_18;
      case FILTER_ADMIN:
        return R.drawable.tgx101_filter_variant_admin_18;
      case FILTER_UNREAD:
        return R.drawable.baseline_filter_variant_unread_18;
      default:
        throw new UnsupportedOperationException("filter = " + filter);
    }
  }

  private void modifyNewPagerItemController (final ViewController<?> c) {
    if (c instanceof RecyclerViewProvider) {
      c.getValue();
      ((RecyclerViewProvider) c).provideRecyclerView().addOnScrollListener(new RecyclerView.OnScrollListener() {
        private float lastY;
        private float lastShowY;

        @Override
        public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
          lastY += dy;
          if (dy < 0 && lastShowY - lastY >= Screen.getTouchSlop()) {
            showHideCompose(c, true);
            lastShowY = lastY;
          } else if (lastY - lastShowY > Screen.getTouchSlopBig()) {
            showHideCompose(c, false);
            lastShowY = lastY;
          }
          if (Math.abs(lastY - lastShowY) > Screen.getTouchSlopBig()) {
            lastY = 0;
            lastShowY = 0;
          }
        }
      });
    }
  }

  @Override
  public boolean supportsBottomInset () {
    return true;
  }

  @Override
  protected ViewController<?> onCreatePagerItemForPosition (Context context, final int position) {
    final ViewController<?> c;
    long pagerItemId = getPagerItemId(position);
    if (pagerItemId == MAIN_PAGER_ITEM_ID) {
      TdApi.ChatList chatList = this.menuNeedArchive ? ChatPosition.CHAT_LIST_ARCHIVE : ChatPosition.CHAT_LIST_MAIN;
      c = newChatsController(chatList, getSelectedFilter(MAIN_PAGER_ITEM_ID));
    } else if (hasFolders()) {
      TdApi.ChatList chatList = pagerChatLists.get(position);
      c = newChatsController(chatList, getSelectedFilter(pagerItemId));
    } else if (position == POSITION_CALLS) {
      c = new CallListController(this.context, tdlib);
    } else if (position == POSITION_PEOPLE) {
      c = new PeopleController(this.context, tdlib);
    } else {
      throw new IllegalArgumentException("position == " + position);
    }
    modifyNewPagerItemController(c);
    return c;
  }

  @Override
  protected void tgx101OnPageCreated (ViewController<?> c) {
    if (!(c instanceof ChatsController)) tgx101AddCapsuleSpace(c.getValue()); // the calls beside the chats; a chat list keeps the room itself
  }

  private @Nullable TdApi.ChatFolderInfo[] chatFolderInfos;
  private List<ViewPagerTopView.Item> pagerSections = Collections.emptyList();
  private List<TdApi.ChatList> pagerChatLists = Collections.emptyList();
  private final LongSparseIntArray pagerChatListFilters = new LongSparseIntArray();
  private @Filter int globalFilter = FILTER_NONE;

  private boolean hasFolders () {
    return Settings.instance().chatFoldersEnabled() && !pagerChatLists.isEmpty();
  }

  @Override
  protected CharSequence[] getPagerSections () {
    if (hasFolders()) {
      throw new UnsupportedOperationException();
    }
    return new CharSequence[] {
      getMenuSectionName(MAIN_PAGER_ITEM_ID, /* pagerItemPosition */ 0, /* hasFolders */ false, ChatFolderStyle.LABEL_ONLY, /* upperCase */ true),
      Lang.uppercase(Lang.getString(R.string.Calls))/*, UI.getString(R.string.Contacts).toUpperCase()*/
    };
  }

  private List<ViewPagerTopView.Item> defaultSectionItems;
  private ViewPagerTopView.Item defaultMainItem;
  private CounterChangeListener defaultCounterListener;
  private String tgx101DefaultItemsLang; // TGx101 (2026-12-20): the texts the default tabs were made with

  // TGx101 (2026-12-20): the default tabs «CHATS / CALLS» were made once and kept their first language:
  // after the language pack changed they stayed English. Remake their titles, keeping the same unread counter.
  private void tgx101RefreshDefaultItemsLang () {
    String lang = Lang.getString(R.string.Chats) + '\n' + Lang.getString(R.string.Calls);
    if (lang.equals(tgx101DefaultItemsLang)) {
      return;
    }
    boolean changed = tgx101DefaultItemsLang != null;
    tgx101DefaultItemsLang = lang;
    if (changed) {
      if (defaultMainItem != null) {
        defaultMainItem = new ViewPagerTopView.Item(getMenuSectionName(MAIN_PAGER_ITEM_ID, 0, false, ChatFolderStyle.LABEL_ONLY, /* upperCase */ true), defaultMainItem.counter);
      }
      defaultSectionItems = null;
    }
  }

  private ViewPagerTopView.Item getDefaultMainItem () {
    tgx101RefreshDefaultItemsLang();
    if (defaultMainItem == null) {
      CharSequence mainItem = getMenuSectionName(MAIN_PAGER_ITEM_ID, 0, false, ChatFolderStyle.LABEL_ONLY,  /* upperCase */ true);
      UnreadCounterColorSet unreadCounterColorSet = UnreadCounterColorSet.create(this);
      Counter unreadCounter = new Counter.Builder()
        .textSize(12f)
        .backgroundPadding(4f)
        .outlineAffectsBackgroundSize(false)
        .colorSet(unreadCounterColorSet)
        .callback(unreadCounterCallback(MAIN_PAGER_ITEM_ID))
        .build();
      unreadCounterColorSet.setCounter(unreadCounter);
      updateCounter(ChatPosition.CHAT_LIST_MAIN, unreadCounter, tdlib.getCounter(ChatPosition.CHAT_LIST_MAIN), false);
      defaultCounterListener = new CounterChangeListener() {
        @Override
        public void onChatCounterChanged (@NonNull TdApi.ChatList chatList, TdlibCounter counter, boolean availabilityChanged, int totalCount, int unreadCount, int unreadUnmutedCount) {
          handleCounterChange(chatList, counter, false);
        }

        @Override
        public void onMessageCounterChanged (@NonNull TdApi.ChatList chatList, TdlibCounter counter, int unreadCount, int unreadUnmutedCount) {
          handleCounterChange(chatList, counter, true);
        }

        private void handleCounterChange (@NonNull TdApi.ChatList chatList, TdlibCounter counter, boolean areMessages) {
          int badgeFlags = tdlib.settings().getChatFolderBadgeFlags();
          if (areMessages != BitwiseUtils.hasFlag(badgeFlags, Settings.BADGE_FLAG_MESSAGES)) {
            return;
          }
          if (chatList.getConstructor() == TdApi.ChatListMain.CONSTRUCTOR) {
            executeOnUiThreadOptional(() -> {
              updateCounter(chatList, unreadCounter, counter, isFocused());
            });
          } else if (chatList.getConstructor() == TdApi.ChatListArchive.CONSTRUCTOR && BitwiseUtils.hasFlag(badgeFlags, Settings.BADGE_FLAG_ARCHIVED)) {
            executeOnUiThreadOptional(() -> {
              updateCounter(ChatPosition.CHAT_LIST_MAIN, unreadCounter, tdlib.getCounter(ChatPosition.CHAT_LIST_MAIN), isFocused());
            });
          }
        }
      };
      defaultMainItem = new ViewPagerTopView.Item(mainItem, unreadCounter);
      tdlib.listeners().addTotalChatCounterListener(defaultCounterListener);
    }
    return defaultMainItem;
  }

  private List<ViewPagerTopView.Item> getDefaultSectionItems () {
    tgx101RefreshDefaultItemsLang();
    if (defaultSectionItems == null) {
      String callsItem = Lang.uppercase(Lang.getString(R.string.Calls));
      defaultSectionItems = Arrays.asList(
        getDefaultMainItem(),
        new ViewPagerTopView.Item(callsItem)
      );
    }
    return defaultSectionItems;
  }

  @Override
  protected List<ViewPagerTopView.Item> getPagerSectionItems () {
    return hasFolders() ? pagerSections : getDefaultSectionItems();
  }

  // Menu

  @Override
  protected int getMenuId () {
    return R.id.menu_main;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_main) {
      header.addLockButton(menu);
      if (Tgx101Stories.mode() == Tgx101Stories.MODE_HEADER) {
        header.addButton(menu, tgx101StoriesStack(menu.getContext()));
      }
      tgx101ProxyPing = Tgx101ProxyPing.add(this, menu, getHeaderIconColorId(), this::checkHeaderMargins); // TGx101 (user 2026-12-04, variant «А»): the proxy's ping before the search
      Tgx101ProxyQuick.bindSearchHold(this, header.addSearchButton(menu, this), header);
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, getSearchHeaderIconColorId(), getSearchBackButtonResource());
    } else {
      super.fillMenuItems(id, header, menu);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_search) {
      tdlib.checkDeadlocks(() -> runOnUiThreadOptional(() -> {
        if (isFocused()) {
          openSearchMode();
        }
      }));
      /*case R.id.menu_btn_more: {
        showMore(new int[] {
          R.id.more_btn_settings,
          R.id.more_btn_help
        }, new String[] {Lang.getString(R.string.Settings), Lang.getString(R.string.Help)}, 0);
        break;
      }*/
    } else if (id == R.id.menu_btn_clear) {
      clearSearchInput();
    } else {
      super.onMenuItemPressed(id, view);
    }
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    if (Tgx101Bird.closeRing(context, commit)) {
      return true;
    }
    if (tgx101StoriesPanelOpen) {
      if (commit) tgx101SetStoriesPanelOpen(false);
      return true;
    }
    if (tgx101Capsule != null && tgx101Capsule.isMenuOpen()) {
      if (commit) tgx101Capsule.closeMenu();
      return true;
    }
    if (composeWrap != null && composeWrap.isShowing()) {
      if (commit) {
        composeWrap.close();
      }
      return true;
    }
    if (commit) {
      if (scrollToFirstPosition()) {
        return true;
      }
    } else {
      if (!isAtFirstPosition()) {
        return true;
      }
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  // Intent process

  private Tdlib shareTdlib;
  private String shareIntentAction;
  private Intent shareIntent;

  public void shareIntent (final Tdlib tdlib, final String intentAction, Intent intent) {
    this.shareTdlib = tdlib;
    this.shareIntentAction = intentAction;
    this.shareIntent = intent;
    org.thunderdog.challegram.data.Tgx101SavedStore.markExternalShare(); // what goes to Saved next came from another app
    shareIntentImpl();
  }

  private void shareIntentImpl () {
    final Tdlib tdlib = shareTdlib;
    final Intent intent = shareIntent;
    final String intentAction = shareIntentAction;
    if (intent == null) {
      return;
    }

    BaseActivity activity = context();
    if (activity.isPasscodeShowing()) {
      activity.tgx101ReleaseForShare("passcode");
      activity.addPasscodeListener(new BaseActivity.PasscodeListener() {
        @Override
        public void onPasscodeShowing (BaseActivity context, boolean isShowing) {
          if (isShowing) {
            activity.removePasscodeListener(this);
            shareIntentImpl();
          }
        }
      });
      return;
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      if (context().checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
        activity.tgx101ReleaseForShare("asks for the files");
        context().requestCustomPermissions(new String[] {Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, (code, permissions, grantResults, grantCount) -> {
          if (grantCount == permissions.length) {
            shareIntentImpl();
          } else {
            UI.showToast(R.string.NoStorageAccess, Toast.LENGTH_SHORT);
          }
        });
        return;
      }
    }

    shareTdlib = null;
    shareIntent = null;
    shareIntentAction = null;
    new Thread(() -> {
      CancellableRunnable runnable = new CancellableRunnable() {
        @Override
        public void act () {
          UI.showToast(R.string.ProcessingFileWait, Toast.LENGTH_SHORT);
        }
      };
      runnable.removeOnCancel(UI.getAppHandler());
      UI.post(runnable, 1000l);
      Runnable share = () -> {
        try {
          switch (intentAction) {
            case Intent.ACTION_SEND: {
              shareIntentImplSingle(tdlib, intent);
              break;
            }
            case Intent.ACTION_SEND_MULTIPLE: {
              shareIntentImplMultiple(tdlib, intent);
              break;
            }
          }
        } catch (Throwable t) {
          Log.e(t);
          UI.post(() -> activity.tgx101ReleaseForShare("nothing to share"));
          UI.showToast(t instanceof Tgx101NothingShared ? R.string.Tgx101NothingShared : R.string.ShareContentUnsupported, Toast.LENGTH_SHORT);
        }
      };
      try {
        // TGx101: a shared WhatsApp chat export can be imported instead of sent as files
        if (!Tgx101ChatImport.tryHandle(this, tdlib, intent, share)) {
          share.run();
        } else {
          UI.post(() -> activity.tgx101ReleaseForShare("a chat to import"));
        }
      } finally {
        runnable.cancel();
      }
    }).start();
  }

  @SuppressWarnings("deprecation")
  @Nullable
  private static Uri getUri (@NonNull Bundle bundle, @NonNull String key) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      return bundle.getParcelable(key, Uri.class);
    } else {
      return (Uri) bundle.get(key);
    }
  }

  private void shareIntentImplSingle (Tdlib tdlib, final Intent intent) throws Throwable {
    String type = intent.getType();
    final ArrayList<TdApi.InputMessageContent> out = new ArrayList<>();

    if (!StringUtils.isEmpty(type) && ContactsContract.Contacts.CONTENT_VCARD_TYPE.equals(type)) {
      Bundle extras = intent.getExtras();
      if (extras == null) {
        throw new IllegalArgumentException("extras == null");
      }
      Uri uri = getUri(extras, Intent.EXTRA_STREAM);
      if (uri == null) {
        throw new IllegalArgumentException("uri == null");
      }
      Uri card = Uri.parse(uri.toString());
      if (U.isInternalUri(card)) {
        throw new IllegalArgumentException("Tried to share internal file: " + uri);
      }
      ContentResolver cr = UI.getContext().getContentResolver();
      try (InputStream stream = cr.openInputStream(card)) {
        if (stream == null) {
          throw new IllegalArgumentException("stream == null (vcard)");
        }

        boolean vCardStarted = false;
        String currentName = null;

        try (BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(stream, StringUtils.UTF_8))) {
          String line;
          while ((line = bufferedReader.readLine()) != null) {
            String[] args = line.split(":");
            if (args.length != 2) {
              continue;
            }
            if (args[0].equals("BEGIN") && args[1].equals("VCARD")) {
              vCardStarted = true;
              currentName = null;
            } else if (args[0].equals("END") && args[1].equals("VCARD")) {
              vCardStarted = false;
            }
            if (!vCardStarted) {
              continue;
            }
            if (args[0].startsWith("FN") || (args[0].startsWith("ORG") && StringUtils.isEmpty(currentName))) {
              String nameEncoding = null;
              String nameCharset = "UTF-8";
              String[] params = args[0].split(";");
              for (String param : params) {
                String[] args2 = param.split("=");
                if (args2.length != 2) {
                  continue;
                }
                if (args2[0].equals("CHARSET")) {
                  nameCharset = args2[1];
                } else if (args2[0].equals("ENCODING")) {
                  nameEncoding = args2[1];
                }
              }
              currentName = args[1];
              if (nameEncoding != null && nameEncoding.equalsIgnoreCase("QUOTED-PRINTABLE")) {
                while (currentName.endsWith("=")) {
                  currentName = currentName.substring(0, currentName.length() - 1);
                  line = bufferedReader.readLine();
                  if (line == null) {
                    break;
                  }
                  currentName += line;
                }
                byte[] bytes = U.decodeQuotedPrintable(currentName.getBytes());
                if (bytes != null && bytes.length != 0) {
                  currentName = new String(bytes, nameCharset);
                }
              }
            } else if (args[0].startsWith("TEL")) {
              String phone = Strings.getNumber(args[1]);
              if (!phone.isEmpty()) {
                boolean found = false;
                if (!out.isEmpty()) {
                  for (TdApi.InputMessageContent content : out) {
                    if (content instanceof TdApi.InputMessageContact && StringUtils.equalsOrBothEmpty(((TdApi.InputMessageContact) content).contact.phoneNumber, phone)) {
                      found = true;
                      break;
                    }
                  }
                }
                if (!found) {
                  out.add(new TdApi.InputMessageContact(new TdApi.Contact(phone, currentName, null, null, 0))); // TODO VCARD sharing
                }
              }
            }
          }
        }
        if (out.isEmpty()) {
          UI.showToast("No phone number available to share", Toast.LENGTH_SHORT);
          return;
        }
      }
    } else {
      // First, obtain text
      String sendingText = obtainText(intent);

      // Second, obtain media
      Parcelable parcelable = intent.getParcelableExtra(Intent.EXTRA_STREAM);
      Uri uri = U.getUri(parcelable);
      if (uri != null) {
        if (U.isInternalUri(uri)) {
          throw new IllegalArgumentException("Tried to share internal file: " + uri.toString());
        }
        if (addShareUri(tdlib, out, type, uri, sendingText)) {
          sendingText = null;
        }
      }

      // TGx101 (vivo 2027-01-01 21:05, Kinorium gave an empty text and «this type of media is not supported» was shown):
      // the name given along with the text is sent then; without it — the plain truth
      if (out.isEmpty() && StringUtils.isEmpty(sendingText) && uri == null) {
        CharSequence title = intent.getCharSequenceExtra(Intent.EXTRA_TITLE);
        sendingText = title != null ? title.toString().trim() : null;
        org.thunderdog.challegram.Tgx101Diag.mark("share: no text, its title " + (StringUtils.isEmpty(sendingText) ? "is empty too" : "is sent instead"));
        if (StringUtils.isEmpty(sendingText)) throw new Tgx101NothingShared();
      }

      // If sendingText still unused, then add it to the beginning of send queue
      if (!StringUtils.isEmpty(sendingText)) {
        out.addAll(0, TD.explodeText(new TdApi.InputMessageText(new TdApi.FormattedText(sendingText, null), null, false), tdlib.maxMessageTextLength()));
      }
    }
    shareContents(tdlib, type, out, false);
  }

  /** the other app opened «Share» with nothing in it */
  private static final class Tgx101NothingShared extends IllegalArgumentException { }

  private static String obtainText (Intent intent) {
    String text = intent.getStringExtra(Intent.EXTRA_TEXT);
    if (text == null) {
      CharSequence textSequence = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
      if (textSequence != null) {
        text = textSequence.toString();
      }
    }
    String subject = intent.getStringExtra(Intent.EXTRA_SUBJECT);
    String result = getShareText(subject, text);
    return result != null ? result.trim() : null;
  }

  private void shareIntentImplMultiple (Tdlib tdlib, Intent intent) {
    ArrayList<Parcelable> uris = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
    ArrayList<TdApi.InputMessageContent> out = new ArrayList<>(uris.size());
    String type = intent.getType();

    // First, obtain text
    String sendingText = obtainText(intent);

    for (Parcelable parcelable : uris) {
      Uri uri = U.getUri(parcelable);
      if (uri == null) {
        throw new IllegalArgumentException("Unknown parcelable type: " + parcelable);
      }
      if (addShareUri(tdlib, out, type, uri, sendingText)) {
        sendingText = null;
      }
    }
    // If sendingText still unused, then add it to the beginning of send queue
    if (!StringUtils.isEmpty(sendingText)) {
      out.addAll(0, TD.explodeText(new TdApi.InputMessageText(new TdApi.FormattedText(sendingText, null), null, false), tdlib.maxMessageTextLength()));
    }

    shareContents(tdlib, type, out, true);
  }

  private static String getShareText (String subject, String text) {
    if (StringUtils.isEmpty(text) && StringUtils.isEmpty(subject)) {
      return null;
    }
    StringBuilder b = new StringBuilder(StringUtils.length(text) + 1 + StringUtils.length(subject));
    if (!StringUtils.isEmpty(subject) && (StringUtils.isEmpty(text) || text.startsWith("https://") || text.startsWith("http://"))) {
      b.append(subject);
    }
    if (!StringUtils.isEmpty(text)) {
      if (b.length() > 0) {
        b.append('\n');
      }
      b.append(text);
    }
    String res = b.toString().trim();
    return res.isEmpty() ? null : res;
  }

  /**
   *
   * @return true if provided caption parameter has been used as caption
   */
  /** TGx101: the shared file's own name (content:// URIs hide it in the path) */
  private static @Nullable String tgx101DisplayName (Uri uri) {
    if (!"content".equals(uri.getScheme())) return null;
    try (android.database.Cursor c = org.thunderdog.challegram.unsorted.AppContext.get().getContentResolver().query(uri, new String[] {android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
      if (c != null && c.moveToFirst()) return c.getString(0);
    } catch (Throwable ignored) { }
    return null;
  }

  private static boolean addShareUri (Tdlib tdlib, ArrayList<TdApi.InputMessageContent> out, String mimeType, Uri uri, final @Nullable String rawCaption) {
    if (uri == null) {
      return false;
    }

    String filePath = U.resolveSharedFilePath(uri);

    if (filePath == null) {
      // TGX 1826: the app's own private files shared back to it by another app are refused
      throw new IllegalArgumentException("Tried to share internal file: " + uri);
    }

    if (StringUtils.isEmpty(filePath)) {
      // TGx101: files from Downloads / file managers often have no real path — send the content itself
      if (!U.canReadContentUri(uri)) {
        throw new IllegalArgumentException("filePath cannot be resolved for type " + mimeType + ", uri: " + uri);
      }
      filePath = uri.toString();
    }

    if (mimeType == null) {
      mimeType = "";
    }
    // TGx101: a generic type («any file») says nothing — guess from the file name, else send as a document
    if (mimeType.isEmpty() || mimeType.equals("application/octet-stream") || mimeType.equals("*/*")) {
      String name = tgx101DisplayName(uri);
      String extension = U.getExtension(name != null ? name : filePath);
      String guessed = extension != null ? TGMimeType.mimeTypeForExtension(extension) : null;
      mimeType = guessed != null ? guessed : "";
    }

    if (mimeType.isEmpty()) {
      String extension = U.getExtension(filePath);
      if (extension != null) {
        mimeType = TGMimeType.mimeTypeForExtension(extension);
      }
    }

    if (!U.canReadFile(filePath)) {
      filePath = uri.toString();

      if (!U.canReadContentUri(uri)) {
        return false;
      }
    }

    final int captionCodePointCount = rawCaption != null ? rawCaption.codePointCount(0, rawCaption.length()) : 0;
    final TdApi.FormattedText messageCaption = captionCodePointCount > 0 && captionCodePointCount <= tdlib.maxCaptionLength() ? new TdApi.FormattedText(rawCaption, null) : null;

    if (!StringUtils.isEmpty(mimeType)) {
      if (mimeType.equals("image/webp")) {
        BitmapFactory.Options options = ImageReader.getImageWebpSize(filePath);
        out.add(new TdApi.InputMessageSticker(new TdApi.InputSticker(TD.createInputFile(filePath), null, options.outWidth, options.outHeight), null));
        return false;
      }

      if (mimeType.equals("image/gif")) {
        BitmapFactory.Options options = ImageReader.getImageSize(filePath);
        out.add(new TdApi.InputMessageAnimation(new TdApi.InputAnimation(TD.createInputFile(filePath), null, null, 0, options.outWidth, options.outHeight), messageCaption, false, false));
        return messageCaption != null;
      }

      if (mimeType.startsWith("image/")) {
        BitmapFactory.Options opts = ImageReader.getImageSize(filePath);

        int rotation = U.getRotation(filePath);
        // TGx101 (user 2026-11-29, two photos in «Клод TGX» 23:17 / 23:18: the one shared from the phone's gallery went in SD
        // while ours went in HD) a photo shared into the app follows «Send photos in HD» too
        int resolutionLimit = PhotoGenerationInfo.outgoingPhotoResolutionLimit();
        int box = resolutionLimit != 0 ? resolutionLimit : PhotoGenerationInfo.SIZE_LIMIT;
        int inSampleSize = ImageReader.calculateInSampleSize(opts, box, box);
        int width = rotation == 90 || rotation == 270 ? opts.outHeight / inSampleSize : opts.outWidth / inSampleSize;
        int height = rotation == 90 || rotation == 270 ? opts.outWidth / inSampleSize : opts.outHeight / inSampleSize;

        TdApi.InputFileGenerated inputFile = PhotoGenerationInfo.newFile(filePath, rotation, resolutionLimit);
        org.thunderdog.challegram.Tgx101Diag.mark("send photo (shared in): " + (resolutionLimit != 0 ? "HD " + resolutionLimit : "SD " + PhotoGenerationInfo.SIZE_LIMIT));
        out.add(new TdApi.InputMessagePhoto(new TdApi.InputPhoto(inputFile, null, null, null, width, height), messageCaption, false, null, false));
        return messageCaption != null;
      }

      if (mimeType.startsWith("video/")) {
        MediaMetadataRetriever media = null;
        try {
          media = U.openRetriever(filePath);
        } catch (Throwable ignored) { }
        if (media != null) {

          int duration, width, height;
          try {
            String rawDuration = media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            duration = StringUtils.isNumeric(rawDuration) ? (int) (Long.parseLong(rawDuration) / 1000l) : 0;
            String rawWidth = media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
            width = StringUtils.isNumeric(rawWidth) ? StringUtils.parseInt(rawWidth) : 0;
            String rawHeight = media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
            height = StringUtils.isNumeric(rawHeight) ? StringUtils.parseInt(rawHeight) : 0;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
              String rawRotation = media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
              int rotation = StringUtils.isNumeric(rawRotation) ? StringUtils.parseInt(rawRotation) : 0;
              if (rotation == 90 || rotation == 270) {
                int temp = height;
                height = width;
                width = temp;
              }
            }
          } finally {
            U.closeRetriever(media);
          }

          TdApi.InputFile inputVideo;
          if (Config.USE_VIDEO_COMPRESSION) {
            inputVideo = VideoGenerationInfo.newFile(filePath, null, false);
          } else {
            inputVideo = TD.createInputFile(filePath);
          }

          out.add(new TdApi.InputMessageVideo(new TdApi.InputVideo(inputVideo, null, null, 0, null, duration, width, height, U.canStreamVideo(inputVideo)), messageCaption, false, null, false));
          return messageCaption != null;
        }
      }
    }

    TD.FileInfo info = new TD.FileInfo();
    TdApi.InputFile file = TD.createInputFile(filePath, mimeType, info);

    out.add(TD.toInputMessageContent(filePath, file, info, messageCaption, false, false));
    return messageCaption != null;
  }

  /**
   * TGx101: something was shared into the app while a chat with the keyboard was open. Coming back, Android puts the
   * keyboard back on the chat's input a moment later and it covered the chat picker (only the keyboard was seen):
   * the input loses focus first, so there is nothing to bring the keyboard back for.
   */
  private void tgx101ShowOverKeyboard (ShareController c) {
    View focus = context.getCurrentFocus();
    if (focus instanceof android.widget.EditText && context.isKeyboardVisible() && !context.tgx101IsHoldingForShare()) {
      org.thunderdog.challegram.Tgx101Diag.mark("share picker: keyboard was up, hidden first");
      org.thunderdog.challegram.tool.Keyboard.hide(focus);
      UI.post(c::show, 250);
    } else {
      c.show();
    }
  }

  /** TGx101: the local path of a shared video (it may be wrapped into a conversion), null if it isn't one */
  private static @Nullable String tgx101SharedVideoPath (TdApi.InputMessageContent content) {
    if (!(content instanceof TdApi.InputMessageVideo)) return null;
    TdApi.InputFile file = ((TdApi.InputMessageVideo) content).video.video;
    if (file instanceof TdApi.InputFileLocal) return ((TdApi.InputFileLocal) file).path;
    if (file instanceof TdApi.InputFileGenerated) return ((TdApi.InputFileGenerated) file).originalPath;
    return null;
  }

  /**
   * TGx101: a single video shared into the app: the chat picker only picks the chat; after «Send» the chat opens
   * with the same preview as a video from the gallery — quality, trim, caption, how to send. Several chats: as before.
   */
  private boolean tgx101ShareVideoWithPreview (final Tdlib tdlib, final ArrayList<TdApi.InputMessageContent> contents) {
    if (contents.size() != 1) return false;
    final String path = tgx101SharedVideoPath(contents.get(0));
    if (path == null || !new java.io.File(path).exists()) return false;
    final TdApi.InputMessageVideo video = (TdApi.InputMessageVideo) contents.get(0);
    final ArrayList<Long> picked = new ArrayList<>();
    final ArrayList<TdApi.MessageSendOptions> pickedOptions = new ArrayList<>();
    tdlib.ui().post(() -> tdlib.awaitInitialization(() -> tdlib.ui().post(() -> {
      ShareController c = new ShareController(context, tdlib);
      ShareController.ShareProviderDelegate delegate = new ShareController.ShareProviderDelegate() {
        @Override
        public void generateFunctionsForChat (long chatId, @Nullable TdApi.MessageTopic topicId, TdApi.Chat chat, TdApi.MessageSendOptions sendOptions, ArrayList<TdApi.Function<?>> functions) {
          picked.add(chatId); // nothing is sent yet
          pickedOptions.add(sendOptions);
        }

        @Override
        public CharSequence generateErrorMessageForChat (long chatId) {
          return tdlib.getRestrictionText(tdlib.chatStrict(chatId), video);
        }
      };
      final TdApi.FormattedText[] caption = new TdApi.FormattedText[1];
      c.setArguments(new ShareController.Args(delegate).setTgx101FromOutside().setNeedOpenChat(true).setTgx101CommentSink(text -> caption[0] = text).setAfter(() -> UI.post(() -> {
        if (picked.size() > 1) {
          // several chats: no preview, the video goes to each of them as before
          for (int i = 0; i < picked.size(); i++) {
            ArrayList<TdApi.Function<?>> functions = new ArrayList<>();
            if (caption[0] != null) video.caption = caption[0]; // the picker's comment as the video's caption
            TD.processSingle(tdlib, picked.get(i), null, pickedOptions.get(i), functions, tdlib.filegen().createThumbnail(video, ChatId.isSecret(picked.get(i))));
            for (TdApi.Function<?> function : functions) tdlib.client().send(function, org.thunderdog.challegram.data.Tgx101SavedStore.savedAware(tdlib, function, tdlib.messageHandler()));
          }
          return;
        }
        if (picked.isEmpty()) return;
        org.thunderdog.challegram.Tgx101Diag.mark("share: video preview before sending");
        // the chat opens 250 ms after the picker closes — then the preview goes over it
        if (caption[0] != null) video.caption = caption[0]; // the picker's comment — the preview's caption
        UI.post(() -> tgx101OpenSharedVideoPreview(tdlib, picked.get(0), path, video), 600);
      })));
      tgx101ShowOverKeyboard(c);
    })));
    return true;
  }

  private void tgx101OpenSharedVideoPreview (Tdlib tdlib, long chatId, String path, TdApi.InputMessageVideo video) {
    ViewController<?> top = context.navigation().getCurrentStackItem();
    final MessagesController m = top instanceof MessagesController && ((MessagesController) top).getChatId() == chatId ? (MessagesController) top : null;
    if (m == null) {
      org.thunderdog.challegram.Tgx101Diag.mark("share: the chat isn't open, video sent as is");
      ArrayList<TdApi.Function<?>> functions = new ArrayList<>();
      TD.processSingle(tdlib, chatId, null, Td.newSendOptions(), functions, tdlib.filegen().createThumbnail(video, ChatId.isSecret(chatId)));
      for (TdApi.Function<?> function : functions) tdlib.client().send(function, org.thunderdog.challegram.data.Tgx101SavedStore.savedAware(tdlib, function, tdlib.messageHandler())); // TGx101: Saved → the «where to keep it» sheet
      return;
    }
    final org.thunderdog.challegram.loader.ImageGalleryFile file = new org.thunderdog.challegram.loader.ImageGalleryFile(-1, path, System.currentTimeMillis(), video.video.width, video.video.height, -1, true);
    file.setIsVideo(video.video.duration * 1000L, "video/mp4");
    file.setNoCache();
    if (video.caption != null && !Td.isEmpty(video.caption)) file.setCaption(video.caption); // the picker's comment
    org.thunderdog.challegram.mediaview.data.MediaStack stack = new org.thunderdog.challegram.mediaview.data.MediaStack(context, tdlib);
    org.thunderdog.challegram.mediaview.data.MediaItem item = new org.thunderdog.challegram.mediaview.data.MediaItem(context, tdlib, file);
    stack.set(item);
    org.thunderdog.challegram.mediaview.MediaViewController viewer = new org.thunderdog.challegram.mediaview.MediaViewController(context, tdlib);
    org.thunderdog.challegram.mediaview.MediaViewController.Args args = org.thunderdog.challegram.mediaview.MediaViewController.Args.fromGallery(m, new org.thunderdog.challegram.mediaview.MediaViewDelegate() {
      @Override
      public org.thunderdog.challegram.mediaview.MediaViewThumbLocation getTargetLocation (int indexInStack, org.thunderdog.challegram.mediaview.data.MediaItem item) {
        View root = m.getValue();
        org.thunderdog.challegram.mediaview.MediaViewThumbLocation location = new org.thunderdog.challegram.mediaview.MediaViewThumbLocation(0, 0, root != null ? root.getMeasuredWidth() : Screen.currentWidth(), root != null ? root.getMeasuredHeight() : Screen.currentHeight());
        location.setNoBounce();
        location.setNoPlaceholder();
        return location;
      }

      @Override
      public void setMediaItemVisible (int index, org.thunderdog.challegram.mediaview.data.MediaItem item, boolean isVisible) { }
    }, new org.thunderdog.challegram.mediaview.MediaSelectDelegate() {
      @Override
      public boolean isMediaItemSelected (int index, org.thunderdog.challegram.mediaview.data.MediaItem item) {
        return false;
      }

      @Override
      public void setMediaItemSelected (int index, org.thunderdog.challegram.mediaview.data.MediaItem item, boolean isSelected) { }

      @Override
      public int getSelectedMediaCount () {
        return 0;
      }

      @Override
      public boolean canDisableMarkdown () {
        return file.canDisableMarkdown();
      }

      @Override
      public long getOutputChatId () {
        return chatId;
      }

      @Override
      public ArrayList<org.thunderdog.challegram.loader.ImageFile> getSelectedMediaItems (boolean copy) {
        return null;
      }
    }, new org.thunderdog.challegram.mediaview.MediaSpoilerSendDelegate() {
      @Override
      public boolean sendSelectedItems (View view, ArrayList<org.thunderdog.challegram.loader.ImageFile> images, TdApi.MessageSendOptions options, boolean disableMarkdown, boolean asFiles, boolean showCaptionAboveMedia, boolean hasSpoiler) {
        org.thunderdog.challegram.loader.ImageGalleryFile galleryFile = (org.thunderdog.challegram.loader.ImageGalleryFile) images.get(0);
        return m.sendPhotosAndVideosCompressed(new org.thunderdog.challegram.loader.ImageGalleryFile[] {galleryFile}, false, options, disableMarkdown, asFiles, showCaptionAboveMedia, hasSpoiler);
      }
    }, stack, m.areScheduledOnly());
    args.setReceiverChatId(chatId);
    viewer.setArguments(args);
    viewer.open();
  }

  /** the caption of a shared file, where it can carry one */
  private static boolean tgx101SetCaption (TdApi.InputMessageContent content, TdApi.FormattedText caption) {
    if (content instanceof TdApi.InputMessagePhoto) ((TdApi.InputMessagePhoto) content).caption = caption;
    else if (content instanceof TdApi.InputMessageVideo) ((TdApi.InputMessageVideo) content).caption = caption;
    else if (content instanceof TdApi.InputMessageDocument) ((TdApi.InputMessageDocument) content).caption = caption;
    else if (content instanceof TdApi.InputMessageAudio) ((TdApi.InputMessageAudio) content).caption = caption;
    else if (content instanceof TdApi.InputMessageAnimation) ((TdApi.InputMessageAnimation) content).caption = caption;
    else if (content instanceof TdApi.InputMessageVoiceNote) ((TdApi.InputMessageVoiceNote) content).caption = caption;
    else return false;
    return true;
  }

  private static TdApi.FormattedText tgx101Prepend (TdApi.FormattedText head, TdApi.FormattedText tail) {
    if (tail == null || tail.text == null || tail.text.isEmpty()) return head;
    String separator = "\n\n";
    int shift = head.text.length() + separator.length();
    int headCount = head.entities != null ? head.entities.length : 0;
    int tailCount = tail.entities != null ? tail.entities.length : 0;
    TdApi.TextEntity[] entities = new TdApi.TextEntity[headCount + tailCount];
    for (int i = 0; i < headCount; i++) entities[i] = head.entities[i];
    for (int i = 0; i < tailCount; i++) {
      TdApi.TextEntity e = tail.entities[i];
      entities[headCount + i] = new TdApi.TextEntity(e.offset + shift, e.length, e.type);
    }
    return new TdApi.FormattedText(head.text + separator + tail.text, entities);
  }

  private void shareContents (final Tdlib tdlib, final String type, final ArrayList<TdApi.InputMessageContent> contents, boolean mergeAlbum) {
    if (contents.isEmpty()) {
      throw new IllegalArgumentException("Unsupported content type: " + type);
    }
    // (user 2026-10-27 15:30 «двойное поле отправки — первого подтверждения достаточно»): no second screen of ours after
    // the chat picker — the picker's comment is the caption, sent at once (tgx101ShareVideoWithPreview kept, unused)
    tdlib.ui().post(() -> tdlib.awaitInitialization(() -> tdlib.ui().post(() -> {
      ShareController c = new ShareController(context, tdlib);

      final TdApi.FormattedText[] comment = new TdApi.FormattedText[1];
      ShareController.ShareProviderDelegate shareDelegate = new ShareController.ShareProviderDelegate() {
        @Override
        public void generateFunctionsForChat (long chatId, @Nullable TdApi.MessageTopic topicId, TdApi.Chat chat, TdApi.MessageSendOptions sendOptions, ArrayList<TdApi.Function<?>> functions) {
          List<TdApi.InputMessageContent> album = null;
          boolean captionPut = comment[0] == null;
          final int firstFunction = functions.size();
          for (TdApi.InputMessageContent content : contents) {
            content = tdlib.filegen().createThumbnail(content, ChatId.isSecret(chatId));
            if (!captionPut && content instanceof TdApi.InputMessageText) {
              // TGx101 (user's video 2026-11-10 10:37 «где подпись?»): a link shared from Maps — the picker's comment is
              // the message's first line (it was dropped: text has no caption); a copy, as the same contents go to every chat
              TdApi.InputMessageText text = (TdApi.InputMessageText) content;
              content = new TdApi.InputMessageText(tgx101Prepend(comment[0], text.text), text.linkPreviewOptions, text.clearDraft);
              captionPut = true;
            }
            if (!captionPut && tgx101SetCaption(content, comment[0])) captionPut = true; // the picker's comment on the first file
            if (mergeAlbum) {
              int combineMode = TD.getCombineMode(content);
              if (combineMode == TD.COMBINE_MODE_MEDIA) {
                if (album == null)
                  album = new ArrayList<>();
                album.add(content);
                if (album.size() == TdConstants.MAX_MESSAGE_GROUP_SIZE)
                  TD.processAlbum(tdlib, chatId, topicId, sendOptions, functions, album);
              } else {
                TD.processAlbum(tdlib, chatId, topicId, sendOptions, functions, album);
                TD.processSingle(tdlib, chatId, topicId, sendOptions, functions, content);
              }
            } else {
              TD.processSingle(tdlib, chatId, topicId, sendOptions, functions, content);
            }
          }
          if (mergeAlbum) {
            TD.processAlbum(tdlib, chatId, topicId, sendOptions, functions, album);
          }
          if (!captionPut) {
            // nothing could carry it (a contact, a location…): the comment goes first, on its own, as in the picker
            functions.addAll(firstFunction, TD.sendMessageText(chatId, topicId, null, sendOptions, new TdApi.InputMessageText(comment[0], null, false), tdlib.maxMessageTextLength()));
          }
        }

        @Override
        public CharSequence generateErrorMessageForChat (long chatId) {
          for (TdApi.InputMessageContent content : contents) {
            CharSequence errorMessage = tdlib.getRestrictionText(tdlib.chatStrict(chatId), content);
            if (errorMessage != null)
              return errorMessage;
          }
          return null;
        }

        @Override
        public String tgx101Preview () {
          return ShareController.tgx101Preview(contents);
        }
      };

      c.setArguments(new ShareController.Args(shareDelegate).setTgx101FromOutside().setNeedOpenChat(true).setTgx101CommentSink(text -> comment[0] = text));
      // TGx101: shared into the app while a chat with the keyboard was open — the keyboard came back over the chat
      // picker and only the keyboard was visible: hide it first, show the picker once it is down
      tgx101ShowOverKeyboard(c);
    })));
  }

  // Sync alert

  private SettingsWrap syncAlertWrap;
  private boolean syncShown;

  private boolean showSyncAlert () {
    if (syncShown || (syncAlertWrap != null && syncAlertWrap.window != null && !syncAlertWrap.window.isWindowHidden()))
      return true;
    if (!Settings.instance().needTutorial(Settings.TUTORIAL_SYNC_SETTINGS))
      return false;
    syncAlertWrap = showSettings(new SettingsWrapBuilder(R.id.btn_notificationSettings).setIntDelegate((id, result) -> {
      SyncAdapter.turnOnSync(context, tdlib, true);
    }).setDismissListener(popup -> {
      syncAlertWrap = null;
      showAnnoyingAlertsForCompliance(false);
    }).setOnActionButtonClick((wrap, view, isCancel) -> {
      if (isCancel) {
        int i = wrap.adapter.indexOfViewById(R.id.btn_neverAllow);
        if (i != -1 && wrap.adapter.getItems().get(i).isSelected()) {
          Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_SYNC_SETTINGS);
        }
      }
      return false;
    }).setCancelStr(R.string.NotificationSyncDecline).setSaveStr(R.string.NotificationSyncAccept).setAllowResize(false).setRawItems(new ListItem[] {
      new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_neverAllow, 0, R.string.NeverShowAgain, false)
    }).addHeaderItem(Lang.getMarkdownString(this, R.string.NotificationSyncOffWarn)));
    if (syncAlertWrap != null) {
      syncShown = true;
      return true;
    }
    return false;
  }

  private void hideSyncAlert () {
    if (syncAlertWrap != null) {
      if (syncAlertWrap.window != null)
        syncAlertWrap.window.hideWindow(true);
      syncAlertWrap = null;
      syncShown = false;
    }
  }

  private boolean checkSyncAlert () {
    if (tdlib.notifications().needSyncAlert()) {
      return showSyncAlert();
    } else {
      hideSyncAlert();
      return false;
    }
  }

  // Chat folders

  private void showChatListOptions (TdApi.ChatList chatList) {
    boolean isMain = TD.isChatListMain(chatList);
    boolean isFolder = TD.isChatListFolder(chatList);
    boolean isArchive = TD.isChatListArchive(chatList);
    int chatFolderId = isFolder ? ((TdApi.ChatListFolder) chatList).chatFolderId : 0;
    TdApi.ChatFolderInfo chatFolderInfo;
    CharSequence title;
    if (isMain) {
      title = Lang.getString(R.string.CategoryMain);
      chatFolderInfo = null;
    } else if (isArchive) {
      title = Lang.getString(R.string.CategoryArchive);
      chatFolderInfo = null;
    } else if (isFolder) {
      chatFolderInfo = tdlib.chatFolderInfo(chatFolderId);
      title = chatFolderInfo != null ? TD.toCharSequence(chatFolderInfo.name) : null;
    } else {
      title = null;
      chatFolderInfo = null;
    }
    Options.Builder options = new Options.Builder();
    if (!StringUtils.isEmptyOrBlank(title)) {
      options.info(title);
    }
    if (tdlib.hasUnreadChats(chatList)) {
      options.item(new OptionItem(R.id.btn_markFolderAsRead, Lang.getString(R.string.MarkFolderAsRead), OptionColor.NORMAL, R.drawable.baseline_done_all_24));
    }
    if (isFolder) {
      options.item(new OptionItem(R.id.btn_editFolder, Lang.getString(R.string.EditFolder), OptionColor.NORMAL, R.drawable.baseline_edit_24));
      int chatFolderStyle = tdlib.settings().chatFolderStyle();
      if (hasIcon(chatFolderStyle)) {
        options.item(new OptionItem(R.id.btn_changeFolderIcon, Lang.getString(R.string.ChatFolderChangeIcon), OptionColor.NORMAL, R.drawable.baseline_image_24));
      }
      options.item(new OptionItem(R.id.btn_folderIncludeChats, Lang.getString(R.string.ChatFolderAddChats), OptionColor.NORMAL, R.drawable.baseline_add_24));
      if (chatFolderInfo != null) {
        options.item(new OptionItem(R.id.btn_shareFolder, Lang.getString(R.string.ShareFolder), OptionColor.NORMAL, R.drawable.baseline_share_arrow_24));
      }
    }
    if (isMain && hasIcon(tdlib.settings().chatFolderStyle())) {
      options.item(new OptionItem(R.id.btn_changeFolderIcon, Lang.getString(R.string.ChatFolderChangeIcon), OptionColor.NORMAL, R.drawable.baseline_image_24)); // TGx101
    }
    if (isMain) {
      if (!Config.RESTRICT_HIDING_MAIN_LIST) {
        options.item(new OptionItem(R.id.btn_hideFolder, Lang.getString(R.string.HideAllChats), OptionColor.NORMAL, R.drawable.baseline_eye_off_24));
      }
    } else if (isFolder || isArchive) {
      options.item(new OptionItem(R.id.btn_hideFolder, Lang.getString(R.string.HideFolder), OptionColor.NORMAL, R.drawable.baseline_eye_off_24));
    }
    if (isFolder) {
      options.item(new OptionItem(R.id.btn_removeFolder, Lang.getString(R.string.RemoveFolder), OptionColor.RED, R.drawable.baseline_delete_24));
    }
    if (options.itemCount() > 0) {
      options.item(OptionItem.SEPARATOR);
    }
    options.item(new OptionItem(R.id.btn_chatFolders, Lang.getString(R.string.EditFolders), OptionColor.NORMAL, R.drawable.baseline_edit_folders_24));
    options.item(new OptionItem(R.id.btn_tgx101Filters, Lang.getString(R.string.Tgx101Filters), OptionColor.NORMAL, R.drawable.baseline_filter_variant_remove_24)); // TGx101
    showOptions(options.build(), (v, id) -> {
      if (id == R.id.btn_editFolder) {
        tdlib.send(new TdApi.GetChatFolder(chatFolderId), (chatFolder, error) -> runOnUiThreadOptional(() -> {
          if (error != null) {
            UI.showError(error);
          } else {
            EditChatFolderController controller = new EditChatFolderController(context, tdlib);
            controller.setArguments(new EditChatFolderController.Arguments(chatFolderId, chatFolder));
            navigateTo(controller);
          }
        }));
      } else if (id == R.id.btn_hideFolder) {
        tdlib.settings().setChatListEnabled(chatList, false);
        if (headerCell != null && !StringUtils.isEmptyOrBlank(title)) {
          CharSequence text = TD.isChatListArchive(chatList) ?
            Lang.getString(R.string.HideArchiveFolderInfo) :
            Lang.getString(R.string.HideFolderInfo2, title);
          context()
            .tooltipManager()
            .builder(headerCell.getTopView())
            .locate((targetView, outRect) -> outRect.left = outRect.right = Screen.dp(56f) - (int) targetView.getX())
            .controller(this)
            .show(tdlib, text)
            .hideDelayed(3500, TimeUnit.MILLISECONDS);
        }
      } else if (id == R.id.btn_folderIncludeChats) {
        tdlib.send(new TdApi.GetChatFolder(chatFolderId), (chatFolder, error) -> runOnUiThreadOptional(() -> {
          if (error != null) {
            UI.showError(error);
          } else {
            boolean showChatTypes = !chatFolder.isShareable;
            SelectChatsController controller = new SelectChatsController(context, tdlib);
            controller.setArguments(SelectChatsController.Arguments.includedChats(chatFolderId, chatFolder, showChatTypes));
            navigateTo(controller);
          }
        }));
      } else if (id == R.id.btn_changeFolderIcon && isMain) {
        SettingsFoldersController.tgx101ChangeMainIcon(this, null); // TGx101: «All chats» — kept on the phone
      } else if (id == R.id.btn_changeFolderIcon) {
        tdlib.send(new TdApi.GetChatFolder(chatFolderId), (chatFolder, error) -> runOnUiThreadOptional(() -> {
          if (error != null) {
            UI.showError(error);
          } else {
            ChatFolderIconSelector.show(this, chatFolder, selectedIcon ->
              tdlib.setChatFolderIcon(chatFolderId, selectedIcon, Config.CHAT_FOLDERS_UNSET_DEFAULT_ICONS)
            );
          }
        }));
      } else if (id == R.id.btn_shareFolder) {
        TdApi.ChatFolderInfo info = ObjectsCompat.requireNonNull(chatFolderInfo);
        if (info.hasMyInviteLinks) {
          tdlib.send(new TdApi.GetChatFolderInviteLinks(chatFolderId), (result, error) -> {
            if (error != null) {
              UI.showError(error);
            } else {
              runOnUiThreadOptional(() -> showChatFolderInviteLinks(chatFolderId, title, result.inviteLinks));
            }
          });
        } else {
          return onCreateChatFolderInviteLinkClick(v, chatFolderId, info.isShareable, /* chatFolderInviteLinkCount */ 0L);
        }
      } else if (id == R.id.btn_removeFolder) {
        tdlib.ui().showDeleteChatFolderOrLeaveChats(this, chatFolderId);
      } else if (id == R.id.btn_chatFolders) {
        navigateTo(new SettingsFoldersController(context, tdlib));
      } else if (id == R.id.btn_tgx101Filters) {
        navigateTo(new Tgx101FiltersController(context, tdlib));
      } else if (id == R.id.btn_markFolderAsRead) {
        tdlib.readAllChats(chatList, /* after */ null);
      }
      return true;
    });
  }

  private void showChatFolderInviteLinks (int chatFolderId, @Nullable CharSequence title, TdApi.ChatFolderInviteLink[] inviteLinks) {
    Options.Builder options = new Options.Builder();
    if (!StringUtils.isEmptyOrBlank(title)) {
      options.info(title);
    }
    long chatFolderInviteLinkCount = inviteLinks.length;
    long chatFolderInviteLinkCountMax = tdlib.chatFolderInviteLinkCountMax();
    boolean canCreateInviteLink = chatFolderInviteLinkCount < chatFolderInviteLinkCountMax;
    int createNewLinkOptionColor = canCreateInviteLink ? OptionColor.BLUE : OptionColor.INACTIVE;
    SparseArrayCompat<TdApi.ChatFolderInviteLink> inviteLinkById = new SparseArrayCompat<>(inviteLinks.length);
    for (TdApi.ChatFolderInviteLink inviteLink : inviteLinks) {
      int id = ViewCompat.generateViewId();
      inviteLinkById.append(id, inviteLink);
      String name = StringUtils.isEmptyOrInvisible(inviteLink.name) ? StringUtils.urlWithoutProtocol(inviteLink.inviteLink) : inviteLink.name;
      options.item(new OptionItem(id, name, OptionColor.NORMAL, R.drawable.baseline_link_24));
    }
    options.item(new OptionItem(R.id.btn_createInviteLink, Lang.getString(R.string.CreateANewLink), createNewLinkOptionColor, R.drawable.baseline_add_link_24));
    PopupLayout popupLayout = showOptions(options.build(), (view, id) -> {
      if (id == R.id.btn_createInviteLink) {
        return onCreateChatFolderInviteLinkClick(view, chatFolderId, true, chatFolderInviteLinkCount);
      }
      TdApi.ChatFolderInviteLink inviteLink = ObjectsCompat.requireNonNull(inviteLinkById.get(id));
      showChatFolderInviteLinkOptions(chatFolderId, inviteLink);
      return true;
    });
    if (!canCreateInviteLink) {
      View button = popupLayout.getBoundView().findViewById(R.id.btn_createInviteLink);
      if (button instanceof TextView) {
        TextView textView = (TextView) button;
        Views.setMediumText(textView, textView.getText());
        Drawable[] drawables = textView.getCompoundDrawables();
        Drawable lock = Drawables.get(R.drawable.baseline_lock_16);
        lock.setColorFilter(Paints.getColorFilter(Theme.textAccentColor()));
        addThemeFilterListener(lock, ColorId.text);
        button.setTag(R.id.tag_tooltip_location_provider, (TooltipOverlayView.LocationProvider) (targetView, outRect) -> {
          outRect.set(lock.getBounds());
          int top = (targetView.getHeight() - outRect.height()) / 2;
          int left = Lang.rtl() ? targetView.getPaddingLeft() : targetView.getWidth() - targetView.getPaddingRight() - outRect.width();
          outRect.offsetTo(left, top);
          outRect.inset(0, -Screen.dp(10f));
        });
        if (Lang.rtl()) {
          textView.setCompoundDrawablesWithIntrinsicBounds(lock, null, drawables[2], null);
        } else {
          textView.setCompoundDrawablesWithIntrinsicBounds(drawables[0], null, lock, null);
        }
      }
    }
  }

  private boolean onCreateChatFolderInviteLinkClick (View view, int chatFolderId, boolean isChatFolderShareable, long chatFolderInviteLinkCount) {
    if (chatFolderInviteLinkCount == 0 && !isChatFolderShareable && !tdlib.canAddShareableFolder()) {
      showShareableFoldersLimitReached(view);
      return false;
    }
    if (chatFolderInviteLinkCount >= tdlib.chatFolderInviteLinkCountMax()) {
      showChatFolderInviteLinksLimitReached(view);
      return false;
    }
    createChatFolderInviteLink(chatFolderId);
    return true;
  }

  private void showShareableFoldersLimitReached (View view) {
    UI.forceVibrateError(view);
    PopupLayout popupLayout = PopupLayout.parentOf(view);
    tdlib.ui().showLimitReachedInfo(this, popupLayout.tooltipManager(), view, TdlibUi.PremiumLimit.SHAREABLE_FOLDER_COUNT);
  }

  private void showChatFolderInviteLinksLimitReached (View view) {
    UI.forceVibrateError(view);
    PopupLayout popupLayout = PopupLayout.parentOf(view);
    tdlib.ui().showLimitReachedInfo(this, popupLayout.tooltipManager(), view, TdlibUi.PremiumLimit.CHAT_FOLDER_INVITE_LINK_COUNT);
  }

  private void showChatFolderInviteLinkOptions (int chatFolderId, TdApi.ChatFolderInviteLink inviteLink) {
    String title = StringUtils.isEmptyOrInvisible(inviteLink.name) ? StringUtils.urlWithoutProtocol(inviteLink.inviteLink) : inviteLink.name;
    Options.Builder options = new Options.Builder();
    options.info(title);
    options.item(new OptionItem(R.id.btn_shareLink, Lang.getString(R.string.ShareLink), OptionColor.NORMAL, R.drawable.baseline_share_arrow_24));
    options.item(new OptionItem(R.id.btn_copyLink, Lang.getString(R.string.InviteLinkCopy), OptionColor.NORMAL, R.drawable.baseline_content_copy_24));
    options.item(new OptionItem(R.id.btn_edit, Lang.getString(R.string.InviteLinkEdit), OptionColor.NORMAL, R.drawable.baseline_edit_24));
    showOptions(options.build(), (view, id) -> {
      if (id == R.id.btn_shareLink) {
        tdlib.ui().shareUrl(this, inviteLink.inviteLink);
      } else if (id == R.id.btn_copyLink) {
        UI.copyText(inviteLink.inviteLink, R.string.CopiedLink);
      } else if (id == R.id.btn_edit) {
        tdlib.send(new TdApi.GetChatFolder(chatFolderId), (chatFolder, error) ->  runOnUiThreadOptional(() -> {
          if (error != null) {
            UI.showError(error);
          } else {
            EditChatFolderInviteLinkController controller = new EditChatFolderInviteLinkController(context, tdlib);
            controller.setArguments(new EditChatFolderInviteLinkController.Arguments(chatFolderId, chatFolder, inviteLink));
            navigateTo(controller);
          }
        }));
      } else {
        throw new UnsupportedOperationException();
      }
      return true;
    });
  }

  @AnyThread
  private void createChatFolderInviteLink (int chatFolderId) {
    tdlib.send(new TdApi.GetChatFolder(chatFolderId), (chatFolder, error) -> {
      if (error != null) {
        UI.showError(error);
      } else {
        createChatFolderInviteLink(chatFolderId, chatFolder);
      }
    });
  }

  @AnyThread
  private void createChatFolderInviteLink (int chatFolderId, TdApi.ChatFolder chatFolder) {
    if (TD.countIncludedChatTypes(chatFolder) > 0 || TD.countExcludedChatTypes(chatFolder) > 0) {
      runOnUiThreadOptional(() -> {
        CharSequence message = Lang.getMarkdownString(this, R.string.ChatFolderInviteLinkChatTypesNotSupported);
        if (showFolderTooltip(chatFolderId, message)) {
          View topView = headerCell != null ? headerCell.getTopView() : null;
          if (topView != null) {
            UI.forceVibrateError(topView);
          }
        } else {
          UI.showCustomToast(message, Toast.LENGTH_LONG, 0);
        }
      });
      return;
    }
    tdlib.send(new TdApi.GetChatsForChatFolderInviteLink(chatFolderId), (chats, error) -> {
      if (error != null) {
        UI.showError(error);
      } else {
        createChatFolderInviteLink(chatFolderId, chatFolder, chats.chatIds);
      }
    });
  }

  @AnyThread
  private void createChatFolderInviteLink (int chatFolderId, TdApi.ChatFolder chatFolder, long[] shareableChatIds) {
    if (shareableChatIds.length == 0) {
      UI.showCustomToast(R.string.ChatFolderInviteLinkNoChatsToShare, Toast.LENGTH_SHORT, 0);
      return;
    }
    tdlib.createChatFolderInviteLink(chatFolderId, /* name */ "", shareableChatIds, (inviteLink, error) -> runOnUiThreadOptional(() -> {
      if (error != null) {
        UI.showError(error);
      } else {
        EditChatFolderInviteLinkController controller = new EditChatFolderInviteLinkController(context, tdlib);
        controller.setArguments(new EditChatFolderInviteLinkController.Arguments(chatFolderId, chatFolder, shareableChatIds, inviteLink));
        navigateTo(controller);
      }
    }));
  }

  private @Nullable ViewGroup bottomBar;
  private @Nullable FillingSpace bottomBarSpace;
  private @Px float bottomBarOffsetByPlayer;
  private @Px float bottomBarOffsetBySnackBar;
  private final BoolAnimator isBottomBarVisible = new BoolAnimator(0, (id, factor, fraction, callee) -> {
    invalidateBottomBarOffset();
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 200l, true);

  private void showBottomBar () {
    if (bottomBar != null) {
      isBottomBarVisible.setValue(true, isFocused());
    }
  }

  private void hideBottomBar () {
    if (bottomBar != null) {
      isBottomBarVisible.setValue(false, isFocused());
    }
  }

  private void invalidateBottomBarOffset () {
    if (bottomBar != null) {
      float bottomBarOffsetByScroll = (getHeaderHeight() + Screen.dp(2f) + Views.getBottomMargin(bottomBar)) * (1f - isBottomBarVisible.getFloatValue());
      float y = bottomBarOffsetByPlayer + bottomBarOffsetByScroll + bottomBarOffsetBySnackBar;
      bottomBar.setTranslationY(y);
      bottomBarSpace.setTranslationY(Math.max(0, y));
    }
  }

  @Override
  protected boolean applyPlayerOffset (float factor, float top) {
    boolean result = super.applyPlayerOffset(factor, top);
    if (result) {
      bottomBarOffsetByPlayer = factor < 1f ? -top : 0;
      invalidateBottomBarOffset();
    }
    if (tgx101StoriesPanel != null) tgx101StoriesPanel.setTranslationY(top); // the stories drop from under the player's bar, not behind it (user 2026-12-25)
    return result;
  }

  private boolean showFolderTooltip (int chatFolderId, CharSequence message) {
    return showFolderTooltip(new TdApi.ChatListFolder(chatFolderId), message);
  }

  private boolean showFolderTooltip (TdApi.ChatList chatList, CharSequence message) {
    if (headerCell == null) {
      return false;
    }
    int index = indexOfChatList(chatList);
    if (index == -1) {
      return false;
    }
    ViewPagerTopView topView = headerCell.getTopView();
    Rect itemRect = new Rect();
    if (topView == null || !topView.getItemRect(index, itemRect)) {
      return false;
    }
    int topViewX = Math.round(topView.getX());
    int topViewParentWidth = ((View) topView.getParent()).getWidth();
    int horizontalInset = Screen.dp(16f);
    itemRect.left = Math.max(itemRect.left, horizontalInset - topViewX);
    itemRect.right = Math.min(itemRect.right, topViewParentWidth - topViewX - horizontalInset);
    if (itemRect.isEmpty()) {
      return false;
    }
    context()
      .tooltipManager()
      .builder(topView)
      .locate((targetView, outRect) -> outRect.set(itemRect))
      .controller(this)
      .show(tdlib, message)
      .hideDelayed(3500, TimeUnit.MILLISECONDS);
    return true;
  }

  private int indexOfChatList (TdApi.ChatList chatList) {
    for (int i = 0; i < pagerChatLists.size(); i++) {
      if (Td.equalsTo(chatList, pagerChatLists.get(i))) {
        return i;
      }
    }
    return -1;
  }

  private void checkTabs () {
    if (headerCell == null)
      return;
    ViewPagerHeaderViewCompact headerCellView = (ViewPagerHeaderViewCompact) headerCell.getView();
    boolean hasFolders = hasFolders();
    boolean displayTabsAtBottom = displayTabsAtBottom();
    headerCell.getTopView().setAnimateItemChanges(!Settings.instance().needReduceMotion());
    headerCell.getTopView().setShowLabelOnActiveOnly(hasFolders && tdlib.settings().chatFolderStyle() == ChatFolderStyle.ICON_WITH_LABEL_ON_ACTIVE_FOLDER);
    headerCell.getTopView().setUseDarkBackground(displayTabsAtBottom);
    headerCell.getTopView().setDrawSelectionAtTop(displayTabsAtBottom);
    headerCell.getTopView().setSlideOffDirection(displayTabsAtBottom ? ViewPagerTopView.SLIDE_OFF_DIRECTION_TOP : ViewPagerTopView.SLIDE_OFF_DIRECTION_BOTTOM);
    headerCell.getTopView().setItemPadding(Screen.dp(hasFolders ? ViewPagerTopView.COMPACT_ITEM_PADDING : ViewPagerTopView.DEFAULT_ITEM_PADDING));
    headerCell.getTopView().setItemSpacing(Screen.dp(hasFolders ? ViewPagerTopView.COMPACT_ITEM_SPACING : ViewPagerTopView.DEFAULT_ITEM_SPACING));
    headerCellView.setFadingEdgeLength(displayTabsAtBottom ? 0f : 16f);

    if (displayTabsAtBottom) {
      if (bottomBar == null) {
        ViewGroup parent = (ViewGroup) headerCellView.getParent();
        if (parent != null) {
          if (headerView != null && isFocused() && !inTransformMode()) {
            headerView.setTitle(this);
            View titleView = headerView.findViewById(getId());
            if (titleView != null) {
              titleView.setAlpha(1f);
              titleView.setTranslationX(0);
              titleView.setTranslationY(0);
              titleView.setVisibility(View.VISIBLE);
            }
          } else {
            parent.removeView(headerCellView);
          }
        }
        int shadowHeight = Screen.dp(3f);
        ShadowView shadowView = new ShadowView(context);
        shadowView.setVerticalShadow(new int[]{0x00000000, 0x40000000}, null, shadowHeight);
        shadowView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, shadowHeight));
        Views.setTopMargin(headerCellView, shadowHeight - Screen.dp(1f));

        ViewSupport.setThemedBackground(headerCellView, ColorId.headerLightBackground, this);
        headerCell.getTopView().setSelectionColorId(ColorId.headerLightText, .9f);
        headerCell.getTopView().setTextFromToColorId(ColorId.headerLightText, ColorId.headerLightText, PropertyId.SUBTITLE_ALPHA);

        int headerHeight = getHeaderHeight();
        bottomBar = new FrameLayoutFix(context);
        bottomBar.addView(shadowView);
        bottomBar.addView(headerCellView);
        pagerWrap.addView(bottomBar, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, headerHeight + Views.getTopMargin(headerCellView), Gravity.BOTTOM));

        bottomBarSpace = new FillingSpace(context);
        bottomBarSpace.setThemedBackground(ColorId.headerLightBackground, this);
        pagerWrap.addView(bottomBarSpace, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.BOTTOM));

        updateBottomBarMargins();

        if (Config.CHAT_FOLDERS_HIDE_BOTTOM_BAR_ON_SCROLL) {
          isBottomBarVisible.setValue(true, false);
          invalidateBottomBarOffset();
        }
      }
      headerCellView.setAlpha(1f);
      headerCellView.setTranslationX(0f);
      headerCellView.setTranslationY(0f);
      headerCellView.setVisibility(View.VISIBLE);
      headerCellView.setScaleFactor(0f, 0f, 0f, false);
    } else {
      if (bottomBar != null) {
        pagerWrap.removeView(bottomBar);
        pagerWrap.removeView(bottomBarSpace);
        bottomBarSpace.performDestroy();
        bottomBar.removeView(headerCellView);
        bottomBar = null;
        bottomBarSpace = null;
        if (Config.CHAT_FOLDERS_HIDE_BOTTOM_BAR_ON_SCROLL) {
          isBottomBarVisible.setValue(false, false);
        }
        headerCell.getTopView().setSelectionColorId(ColorId.headerTabActive);
        headerCell.getTopView().setTextFromToColorId(ColorId.headerTabInactiveText, ColorId.headerTabActiveText);
        ViewUtils.setBackground(headerCellView, null);
        Views.setTopMargin(headerCellView, 0);
        if (headerView != null && isFocused() && !inTransformMode()) {
          headerView.setTitle(this);
        }
      }
    }
  }

  private void checkMenu () {
    if (menu != null) {
      FrameLayoutFix.LayoutParams layoutParams = (FrameLayoutFix.LayoutParams) menu.getLayoutParams();
      boolean displayTabsAtBottom = displayTabsAtBottom();
      int gravity = (displayTabsAtBottom ? Gravity.BOTTOM : Gravity.TOP) | Gravity.LEFT;
      int bottomMargin = displayTabsAtBottom ? getHeaderHeight() : 0;
      if (menu.setTop(!displayTabsAtBottom)) {
        menu.setDefaultPadding();
        menu.setPadding(menu.getPaddingLeft(), menu.getPaddingTop() + Screen.dp(14f), menu.getPaddingRight(), menu.getPaddingBottom() + Screen.dp(13f));
      }
      if (gravity != layoutParams.gravity || bottomMargin != layoutParams.bottomMargin) {
        layoutParams.gravity = gravity;
        layoutParams.bottomMargin = bottomMargin;
      }
    }
  }

  private boolean displayTabsAtBottom () {
    return hasFolders() && !tdlib.settings().displayFoldersAtTop();
  }

  private void initPagerSections () {
    if (Settings.instance().chatFoldersEnabled()) {
      updatePagerSections(true);
    }
  }

  private boolean needUpdatePagerSections;

  private void updatePagerSections (boolean force) {
    if (force || isAttachedToNavigationController()) {
      updatePagerSections(tdlib.chatFolders(), tdlib.mainChatListPosition(), tdlib.settings().archiveChatListPosition());
    } else {
      needUpdatePagerSections = true;
    }
  }

  private void updatePagerSections (TdApi.ChatFolderInfo[] chatFolders, int mainChatListPosition, int archiveChatListPosition) {
    boolean oldHasFolders = hasFolders();
    List<TdApi.ChatList> chatLists;
    List<ViewPagerTopView.Item> sections;
    if (chatFolders.length > 0 || tdlib.settings().isChatListEnabled(ChatPosition.CHAT_LIST_ARCHIVE)) {
      int chatListCount = chatFolders.length;
      if (tdlib.settings().isChatListEnabled(ChatPosition.CHAT_LIST_MAIN)) {
        mainChatListPosition = MathUtils.clamp(mainChatListPosition, 0, chatListCount);
        chatListCount++;
      } else {
        mainChatListPosition = NO_POSITION;
      }
      if (tdlib.settings().isChatListEnabled(ChatPosition.CHAT_LIST_ARCHIVE)) {
        archiveChatListPosition = MathUtils.clamp(archiveChatListPosition, 0, chatListCount);
        chatListCount++;
        if (mainChatListPosition >= archiveChatListPosition) {
          mainChatListPosition++;
        }
      } else {
        archiveChatListPosition = NO_POSITION;
      }
      @ChatFolderStyle int chatFolderStyle = tdlib.settings().chatFolderStyle();
      chatLists = new ArrayList<>(chatListCount);
      sections = new ArrayList<>(chatListCount);
      int chatFolderIndex = 0;
      for (int position = 0; position < chatListCount; position++) {
        TdApi.ChatList chatList;
        ViewPagerTopView.Item sectionItem;
        if (position == mainChatListPosition) {
          chatList = ChatPosition.CHAT_LIST_MAIN;
          sectionItem = buildMainSectionItem(position, chatFolderStyle);
        } else if (position == archiveChatListPosition) {
          chatList = ChatPosition.CHAT_LIST_ARCHIVE;
          sectionItem = buildArchiveSectionItem(position, chatFolderStyle);
        } else {
          TdApi.ChatFolderInfo chatFolder = chatFolders[chatFolderIndex++];
          if (!tdlib.settings().isChatFolderEnabled(chatFolder.id))
            continue;
          chatList = new TdApi.ChatListFolder(chatFolder.id);
          sectionItem = buildSectionItem(getPagerItemId(chatList), position, chatList, chatFolder, chatFolderStyle);
        }
        chatLists.add(chatList);
        sections.add(sectionItem);
      }
    } else {
      sections = Collections.emptyList();
      chatLists = Collections.emptyList();
    }
    if (chatLists.size() > 1 || (!chatLists.isEmpty() && !TD.isChatListMain(chatLists.get(0)))) {
      this.pagerSections = sections;
      this.pagerChatLists = chatLists;
      this.chatFolderInfos = chatFolders;
      if (chatListUnreadCountListener == null) {
        chatListUnreadCountListener = new ChatListUnreadCountListener();
        tdlib.listeners().addTotalChatCounterListener(chatListUnreadCountListener);
      }
    } else {
      this.pagerSections = Collections.emptyList();
      this.pagerChatLists = Collections.emptyList();
      this.chatFolderInfos = null;
      if (chatListUnreadCountListener != null) {
        tdlib.listeners().removeTotalChatCounterListener(chatListUnreadCountListener);
        chatListUnreadCountListener = null;
      }
    }
    notifyPagerItemPositionsChanged();
    ViewPager pager = getViewPager();
    if (pager != null) {
      onPageSelected(pager.getCurrentItem());
    }
    tgx101KeepFoldersSoon(1200); // a folder may have been added
    if (oldHasFolders != hasFolders() && pagerWrap != null) {
      checkTabs();
      checkMenu();
      checkMargins();
      showFoldersSetupSuggestion();
    }
  }

  private ViewPagerTopView.Item buildMainSectionItem (int pagerItemPosition, @ChatFolderStyle int chatFolderStyle) {
    CharSequence sectionName = getMenuSectionName(MAIN_PAGER_ITEM_ID, pagerItemPosition, /* hasFolders */ true, chatFolderStyle, /* upperCase */ false);
    int iconResource = menuNeedArchive ? TD.tgx101Pack(R.drawable.baseline_archive_24) : SettingsFoldersController.tgx101MainIcon(tdlib); // TGx101: its chosen icon
    return buildSectionItem(MAIN_PAGER_ITEM_ID, pagerItemPosition, ChatPosition.CHAT_LIST_MAIN, sectionName, iconResource, chatFolderStyle);
  }

  private ViewPagerTopView.Item buildArchiveSectionItem (int pagerItemPosition, @ChatFolderStyle int chatFolderStyle) {
    CharSequence sectionName = getMenuSectionName(ARCHIVE_PAGER_ITEM_ID, pagerItemPosition, /* hasFolders */ true, chatFolderStyle, /* upperCase */ false);
    int iconResource = TD.tgx101Pack(R.drawable.baseline_archive_24);
    return buildSectionItem(ARCHIVE_PAGER_ITEM_ID, pagerItemPosition, ChatPosition.CHAT_LIST_ARCHIVE, sectionName, iconResource, chatFolderStyle);
  }

  private ViewPagerTopView.Item buildSectionItem (long pagerItemId, int pagerItemPosition, TdApi.ChatList chatList, TdApi.ChatFolderInfo chatFolderInfo, @ChatFolderStyle int chatFolderStyle) {
    CharSequence sectionName = getFolderSectionName(pagerItemId, TD.toCharSequence(chatFolderInfo.name), chatFolderStyle);
    int iconResource = TD.findFolderIcon(chatFolderInfo.icon, R.drawable.baseline_folder_24);
    return buildSectionItem(pagerItemId, pagerItemPosition, chatList, sectionName, iconResource, chatFolderStyle);
  }

  private ViewPagerTopView.Item buildSectionItem (long pagerItemId, int pagerItemPosition, TdApi.ChatList chatList, CharSequence sectionName, @DrawableRes int iconResource, @ChatFolderStyle int chatFolderStyle) {
    int selectedFilter = getSelectedFilter(pagerItemId);
    Counter unreadCounter = buildUnreadCounter(pagerItemId, selectedFilter);
    if (unreadCounter != null) {
      TdlibCounter counter = tdlib.getCounter(chatList);
      updateCounter(chatList, unreadCounter, counter, /* animated */ false);
    }
    boolean showIcon = hasIcon(chatFolderStyle) || (pagerItemId == MAIN_PAGER_ITEM_ID && pagerItemPosition == 0);
    if (!showIcon) {
      iconResource = ResourcesCompat.ID_NULL;
    }
    if (TextUtils.isEmpty(sectionName)) {
      sectionName = null;
    }
    ViewPagerTopView.Item item = new ViewPagerTopView.Item(sectionName, iconResource, unreadCounter);
    item.setMinWidth(Screen.dp(56f - ViewPagerTopView.COMPACT_ITEM_PADDING * 2));
    return item;
  }

  private @Nullable Counter buildUnreadCounter (long pagerItemId, int selectedFilter) {
    if (selectedFilter != FILTER_NONE || (pagerItemId == MAIN_PAGER_ITEM_ID && menuNeedArchive)) {
      return null;
    }
    UnreadCounterColorSet unreadCounterColorSet = UnreadCounterColorSet.create(this);
    Counter unreadCounter = new Counter.Builder()
      .textSize(12f)
      .backgroundPadding(4f)
      .outlineAffectsBackgroundSize(false)
      .colorSet(unreadCounterColorSet)
      .callback(unreadCounterCallback(pagerItemId))
      .build();
    unreadCounterColorSet.setCounter(unreadCounter);
    return unreadCounter;
  }

  private Counter.Callback unreadCounterCallback (long pagerItemId) {
    return (counter, sizeChanged) -> {
      if (headerCell != null) {
        int position = getPagerItemPosition(pagerItemId);
        if (position != NO_POSITION) {
          ViewPagerTopView topView = headerCell.getTopView();
          if (sizeChanged) {
            topView.requestItemLayoutAt(position);
          }
          topView.invalidate();
        }
      }
    };
  }

  private void updateCounter (TdApi.ChatList chatList, Counter target, TdlibCounter counter, boolean animated) {
    updateCounter(tdlib, chatList, target, counter, animated);
  }

  public static void updateCounter (Tdlib tdlib, TdApi.ChatList chatList, Counter target, TdlibCounter counter, boolean animated) {
    int mutedCount, unmutedCount;
    int badgeFlags = tdlib.settings().getChatFolderBadgeFlags();
    boolean countMessages = BitwiseUtils.hasFlag(badgeFlags, Settings.BADGE_FLAG_MESSAGES);
    if (countMessages) {
      mutedCount = Math.max(0, counter.messageCount);
      unmutedCount = Math.max(0, counter.messageUnmutedCount);
    } else {
      mutedCount = Math.max(0, counter.chatCount);
      unmutedCount = Math.max(0, counter.chatUnmutedCount);
    }
    if (BitwiseUtils.hasFlag(badgeFlags, Settings.BADGE_FLAG_ARCHIVED) && chatList.getConstructor() == TdApi.ChatListMain.CONSTRUCTOR) {
      TdlibCounter archiveCounter = tdlib.getCounter(ChatPosition.CHAT_LIST_ARCHIVE);
      if (countMessages) {
        mutedCount += Math.max(0, archiveCounter.messageCount);
        unmutedCount += Math.max(0, archiveCounter.messageUnmutedCount);
      } else {
        mutedCount += Math.max(0, archiveCounter.chatCount);
        unmutedCount += Math.max(0, archiveCounter.chatUnmutedCount);
      }
    }
    if (BitwiseUtils.hasFlag(badgeFlags, Settings.BADGE_FLAG_MUTED)) {
      boolean muted = mutedCount > 0 ? unmutedCount == 0 : target.isMuted();
      target.setCount(mutedCount, muted, animated);
    } else {
      target.setCount(unmutedCount, false, animated);
    }
  }

  public static class UnreadCounterColorSet implements TextColorSet {
    private @Nullable Counter counter;
    private final FutureBool displayTabsAtBottom;

    public UnreadCounterColorSet (FutureBool displayTabsAtBottom) {
      this.displayTabsAtBottom = displayTabsAtBottom;
    }

    private static UnreadCounterColorSet create(MainController parent) {
      return new UnreadCounterColorSet(parent::displayTabsAtBottom);
    }

    public void setCounter (@Nullable Counter counter) {
      this.counter = counter;
    }

    @ColorInt
    @Override
    public int defaultTextColor () {
      return counter != null ? ColorUtils.fromToArgb(foregroundColor(), backgroundColor(), counter.getMuteFactor()) : foregroundColor();
    }

    @ColorInt
    @Override
    public int backgroundColor (boolean isPressed) {
      return counter != null ? ColorUtils.alphaColor(1f - counter.getMuteFactor(), backgroundColor()) : backgroundColor();
    }

    @ColorInt
    @Override
    public int outlineColor (boolean isPressed) {
      return counter != null ? backgroundColor() : Color.TRANSPARENT;
    }

    @ColorInt
    private int foregroundColor () {
      return Theme.getColor(displayTabsAtBottom.getBoolValue() ? ColorId.headerLightBackground : ColorId.headerBackground);
    }

    @ColorInt
    private int backgroundColor() {
      return Theme.getColor(displayTabsAtBottom.getBoolValue() ? ColorId.headerLightText : ColorId.headerText);
    }
  }

  private @Nullable ChatListPositionListener chatListPositionListener;
  private @Nullable ChatListUnreadCountListener chatListUnreadCountListener;

  private class ChatListPositionListener implements TdlibSettingsManager.ChatListPositionListener {
    @Override
    public void onArchiveChatListPositionChanged (Tdlib tdlib, int archiveChatListPosition) {
      if (tdlib.settings().isChatListEnabled(ChatPosition.CHAT_LIST_ARCHIVE)) {
        updatePagerSections(false);
      }
    }

    @Override
    public void onChatListStateChanged (Tdlib tdlib, TdApi.ChatList chatList, boolean isEnabled) {
      updatePagerSections(false);
    }

    @Override
    public void onBadgeFlagsChanged (Tdlib tdlib, int newFlags) {
      if (hasFolders()) {
        updatePagerCounters();
      }
    }

    @Override
    public void onChatFolderStyleChanged (Tdlib tdlib, int newStyle) {
      onFoldersAppearanceChanged();
    }

    @Override
    public void onChatFolderOptionsChanged (Tdlib tdlib, int newOptions) {
      onFoldersAppearanceChanged();
    }
  }

  @Override
  public void onBadgeSettingsChanged () {
    if (hasFolders()) {
      updatePagerCounters();
    }
  }

  private void onFoldersAppearanceChanged () {
    if (hasFolders()) {
      if (!displayTabsAtBottom() && globalFilter != FILTER_NONE) {
        applyGlobalFilter(FILTER_NONE);
      }
      updatePagerSections(false);
    }
  }

  @Override
  public void onChatFolderOptionsChanged (int newOptions) {
    onFoldersAppearanceChanged();
  }

  @Override
  public void onChatFolderStyleChanged (int newStyle) {
    onFoldersAppearanceChanged();
  }

  private class ChatListUnreadCountListener implements CounterChangeListener {
    @Override
    public void onChatCounterChanged (@NonNull TdApi.ChatList chatList, TdlibCounter counter, boolean availabilityChanged, int totalCount, int unreadCount, int unreadUnmutedCount) {
      dispatchCounterChange(chatList, counter, false);
      /*TODO update visibility?
      if (chatList instanceof TdApi.ChatListArchive && availabilityChanged) {
        runOnUiThreadOptional(() -> {
          if (menu != null) {
            menu.getChildAt(FILTER_ARCHIVE).setVisibility(tdlib.hasArchivedChats() ? View.VISIBLE : View.GONE);
          }
        });
      }*/
    }

    @Override
    public void onMessageCounterChanged (@NonNull TdApi.ChatList chatList, TdlibCounter counter, int unreadCount, int unreadUnmutedCount) {
      dispatchCounterChange(chatList, counter, true);
    }

    private void dispatchCounterChange (TdApi.ChatList chatList, TdlibCounter counter, boolean areMessages) {
      runOnUiThreadOptional(() -> {
        int badgeFlags = tdlib.settings().getChatFolderBadgeFlags();
        if (areMessages != BitwiseUtils.hasFlag(badgeFlags, Settings.BADGE_FLAG_MESSAGES)) {
          return;
        }
        dispatchCounter(chatList, counter);
        if (chatList.getConstructor() == TdApi.ChatListArchive.CONSTRUCTOR && BitwiseUtils.hasFlag(badgeFlags, Settings.BADGE_FLAG_ARCHIVED)) {
          dispatchCounter(ChatPosition.CHAT_LIST_MAIN, tdlib.getCounter(ChatPosition.CHAT_LIST_MAIN));
        }
      });
    }

    private void dispatchCounter (TdApi.ChatList chatList, TdlibCounter counter) {
      long itemId = getPagerItemId(chatList);
      int positionToUpdate = getPagerItemPosition(itemId);
      if (positionToUpdate != NO_POSITION) {
        ViewPagerTopView.Item pagerSection = pagerSections.get(positionToUpdate);
        if (pagerSection.counter != null) {
          updateCounter(chatList, pagerSection.counter, counter, isFocused());
        }
      }
    }
  }

  private void updatePagerCounters () {
    for (int i = 0; i < pagerSections.size(); i++) {
      TdApi.ChatList chatList = pagerChatLists.get(i);
      ViewPagerTopView.Item section = pagerSections.get(i);
      if (section.counter != null) {
        TdlibCounter counter = tdlib.getCounter(chatList);
        updateCounter(chatList, section.counter, counter, isFocused());
      }
    }
  }

  @Override
  public void onChatFoldersChanged (TdApi.ChatFolderInfo[] chatFolders, int mainChatListPosition) {
    if (Settings.instance().chatFoldersEnabled()) {
      runOnUiThreadOptional(() ->
        updatePagerSections(false)
      );
    }
  }

  private @Nullable PopupLayout globalFilterLayout;

  private void showGlobalFilter () {
    if (headerView == null) return;
    MenuMoreWrap menu = new MenuMoreWrap(context, /* scrollable */ true);
    menu.init(getThemeListeners());
    View.OnClickListener onFilterClickListener = v -> {
      PopupLayout popupLayout = PopupLayout.parentOf(v);
      popupLayout.hideWindow(true);
      int selectedFilter = (int) v.getTag(R.id.btn_filter);
      applyGlobalFilter(selectedFilter);
    };
    for (int globalFilter : GLOBAL_FILTERS) {
      if (globalFilter == FILTER_UNREAD && !tdlib.hasUnreadChats(pagerChatLists)) {
        continue;
      }
      if (globalFilter == FILTER_ADMIN && !Settings.instance().tgx101Try(Settings.TGX101_TRY_ADMIN)) continue;
      int name = getGlobalFilterName(globalFilter);
      int icon = getFilterIcon(globalFilter, true);
      TextView itemView = menu.addItem(View.NO_ID, Lang.getString(name), icon, null, onFilterClickListener);
      itemView.setTag(R.id.btn_filter, globalFilter);
      if (globalFilter == this.globalFilter) tgx101Tick(itemView);
    }
    final boolean canOrder = Settings.instance().tgx101Try(Settings.TGX101_TRY_ORDER);
    TextView orderTitle = !canOrder ? null : menu.addItem(View.NO_ID, Lang.getString(R.string.Tgx101ChatOrder), 0, null, null);
    if (orderTitle != null) {
      orderTitle.setTextColor(Theme.textDecentColor());
      orderTitle.setEnabled(false);
    }
    for (int i = 0; canOrder && i < TGX101_ORDERS.length; i++) {
      final int order = TGX101_ORDERS[i];
      TextView itemView = menu.addItem(View.NO_ID, Lang.getString(TGX101_ORDER_NAMES[i]), TGX101_ORDER_ICONS[i], null, v -> {
        PopupLayout.parentOf(v).hideWindow(true);
        tgx101ApplyOrder(order);
      });
      if (order == Settings.instance().tgx101ChatOrder()) tgx101Tick(itemView);
    }
    menu.setAnchorMode(MenuMoreWrap.ANCHOR_MODE_HEADER);
    menu.setTranslationY(headerView.getTranslationY() + headerView.getCurrentHeaderOffset());
    globalFilterLayout = new PopupLayout(context);
    globalFilterLayout.init(true);
    globalFilterLayout.setNeedRootInsets();
    globalFilterLayout.setOverlayStatusBar(true);
    globalFilterLayout.setDismissListener((popup) -> globalFilterLayout = null);
    globalFilterLayout.showMoreView(menu);
  }

  /** the chosen row of the menu, in the accent's colour */
  private static void tgx101Tick (TextView row) {
    final int color = Theme.getColor(ColorId.textNeutral);
    row.setTextColor(color);
    for (android.graphics.drawable.Drawable d : row.getCompoundDrawables()) if (d != null) d.setColorFilter(org.thunderdog.challegram.tool.Paints.getColorFilter(color));
    row.setSelected(true); // read aloud
  }

  private void hideGlobalFilter () {
    if (globalFilterLayout != null) {
      globalFilterLayout.hideWindow(/* animated */ isFocused());
      globalFilterLayout = null;
    }
  }

  private boolean applyGlobalFilter (@Filter int filterToApply) {
    if ((!useGlobalFilter() && filterToApply != FILTER_NONE) || (globalFilter == filterToApply && !menuNeedArchive && !hasSelectedFilters())) {
      return false;
    }
    globalFilter = filterToApply;
    pagerChatListFilters.clear();
    cancelPendingFilter();
    setNeedArchive(false);
    if (toggleHeaderView != null) {
      String title = Lang.getString(getGlobalFilterName(filterToApply));
      toggleHeaderView.setTitle(title, /* animated */ isFocused());
    }
    tgx101LetFoldersGo();
    int itemCount = getPagerItemCount();
    List<ViewPagerTopView.Item> sections = new ArrayList<>(itemCount);
    int currentItemPosition = getCurrentPagerItemPosition();
    for (int itemPosition = 0; itemPosition < itemCount; itemPosition++) {
      // replace item
      long itemId = getPagerItemId(itemPosition);
      sections.add(buildSectionItem(itemId, itemPosition));
      ViewController<?> cachedController = getCachedControllerForPosition(itemPosition);
      TdApi.ChatList chatList = pagerChatLists.get(itemPosition);
      if (sameChatsController(cachedController, chatList, filterToApply)) {
        continue;
      }
      if (currentItemPosition == itemPosition) {
        postApplyFilter(itemId, chatList, filterToApply);
        continue;
      }
      // replace controller (if cached)
      if (cachedController != null) {
        ViewController<?> controller = newChatsController(chatList, filterToApply);
        modifyNewPagerItemController(controller);
        replaceController(itemId, controller, /* notifyAdapter */ false);
      }
    }
    notifyPagerItemsChanged();
    pagerSections = sections;
    if (headerCell != null) {
      headerCell.getTopView().setItems(sections);
    } else {
      needUpdatePagerSections = true;
    }
    return true;
  }

  private boolean hasIcon (@ChatFolderStyle int chatFolderStyle) {
    switch (chatFolderStyle) {
      case ChatFolderStyle.ICON_ONLY:
      case ChatFolderStyle.LABEL_AND_ICON:
      case ChatFolderStyle.ICON_WITH_LABEL_ON_ACTIVE_FOLDER:
        return true;
      case ChatFolderStyle.LABEL_ONLY:
        return false;
      default:
        throw new IllegalArgumentException("chatFolderStyle = " + chatFolderStyle);
    }
  }

  private boolean sameChatsController (@Nullable ViewController<?> controller, TdApi.ChatList chatList, @Filter int filter) {
      if (!(controller instanceof ChatsController)) {
          return false;
      }
      ChatsController c = (ChatsController) controller;
      return Td.equalsTo(c.chatList(), chatList) && ObjectUtils.equals(filter, c.getArgumentsStrict().tag);
  }
}
