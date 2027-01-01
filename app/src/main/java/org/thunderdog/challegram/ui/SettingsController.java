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
 * File created on 16/11/2016
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.text.SpannableStringBuilder;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.IntDef;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.collection.SparseArrayCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.N;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.attach.AvatarPickerManager;
import org.thunderdog.challegram.component.attach.MediaLayout;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.data.TGStickerSetInfo;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.loader.ImageGalleryFile;
import org.thunderdog.challegram.navigation.ActivityResultHandler;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.ComplexHeaderView;
import org.thunderdog.challegram.navigation.ComplexRecyclerView;
import org.thunderdog.challegram.navigation.HeaderButton;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.CallProblems;
import org.thunderdog.challegram.telegram.ConnectionListener;
import org.thunderdog.challegram.telegram.GlobalCallProblemsListener;
import org.thunderdog.challegram.telegram.GlobalTokenStateListener;
import org.thunderdog.challegram.telegram.SessionListener;
import org.thunderdog.challegram.telegram.StickersListener;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.telegram.TdlibNotificationManager;
import org.thunderdog.challegram.telegram.TdlibOptionListener;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Size;
import org.thunderdog.challegram.util.AppBuildInfo;
import org.thunderdog.challegram.util.AppUpdater;
import org.thunderdog.challegram.util.OptionDelegate;
import org.thunderdog.challegram.util.PullRequest;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.util.text.TextWrapper;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.AppInstallationUtil;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.reference.ReferenceList;
import tgx.td.ChatId;
import tgx.td.Td;

public class SettingsController extends ViewController<Void> implements
  View.OnClickListener, ComplexHeaderView.Callback,
  Menu, MoreDelegate, OptionDelegate,
  TdlibCache.MyUserDataChangeListener, ConnectionListener, StickersListener, MediaLayout.MediaGalleryCallback,
  ActivityResultHandler, View.OnLongClickListener, SessionListener, GlobalTokenStateListener, TdlibCache.UserDataChangeListener,
  TdlibOptionListener, GlobalCallProblemsListener, org.thunderdog.challegram.service.Tgx101Updates.Listener {

  private final AvatarPickerManager avatarPickerManager;
  private ComplexHeaderView headerCell;
  private ComplexRecyclerView contentView;
  private SettingsAdapter adapter;

  public SettingsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
    avatarPickerManager = new AvatarPickerManager(this);
  }

  @Override
  public int getId () {
    return R.id.controller_settings;
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_BACK;
  }

  private boolean oneShot;

  @Override
  public void onFocus () {
    super.onFocus();
    Tgx101NewMarks.refresh(contentView);
    tgx101BindAccounts(); // unread counts, an account added or gone meanwhile
    contentView.setFactorLocked(false);
    stickerSetsPreloader.preloadStickers();
    emojiPacksPreloader.preloadStickers();
    if (!oneShot) {
      oneShot = true;
      tdlib.listeners().subscribeToStickerUpdates(this);
    } else {
      // Problems may have been fixed on the screens opened from here
      CallProblems.refresh(tdlib);
      checkErrors(true);
      loadActiveSessions();
    }
  }

  private CancellableRunnable supportOpen;

  private void cancelSupportOpen () {
    if (supportOpen != null) {
      supportOpen.cancel();
      supportOpen = null;
    }
  }

  @Override
  public void onBlur () {
    if (tgx101BackgroundNoticeShown) {
      org.thunderdog.challegram.unsorted.Settings.instance().pmc().putBoolean(KEY_TGX101_BACKGROUND_NOTICE_SEEN, true);
    }
    super.onBlur();
    contentView.setFactorLocked(true);
    cancelSupportOpen();
  }

  @Override
  protected int getHeaderIconColorId () {
    return ColorId.headerIcon;
  }

  // TGx101 (approved mockup Н1+, user 2026-10-26 «в настройках не нужна такая огромная аватарка, делаем кружок»): a plain
  // «Settings» bar — me as a card with a round photo at the top of the list, it opens my profile
  @Override
  protected int getHeaderHeight () {
    return Size.getHeaderPortraitSize();
  }

  @Override
  protected int getMaximumHeaderHeight () {
    return Size.getHeaderPortraitSize();
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.Settings);
  }

  @Override
  protected int getFloatingButtonId () {
    return 0;
  }

  @Override
  protected int getMenuId () {
    return R.id.menu_more_settings;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_more_settings) {
      // TGx101 (user 2026-10-26 «лупу в шапке убери, поменяй на иконку добавить аккаунт»): the search is the plaque below
      header.addButton(menu, R.id.menu_btn_tgx101AddAccount, R.drawable.baseline_person_add_24, 52f, this, ColorId.headerIcon);
      header.addMoreButton(menu, this);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_more) {
      showMore(new int[] {R.id.more_btn_logout}, new String[] {Lang.getString(R.string.LogOut)}, 0);
    } else if (id == R.id.menu_btn_search) {
      Tgx101SettingsSearch.open(this);
    } else if (id == R.id.menu_btn_tgx101AddAccount) {
      tdlib.ui().addAccount(context, true, false);
    }
  }

  @Override
  public boolean onOptionItemPressed (View optionItemView, int id) {
    return tdlib.ui().handleProfileOption(this, id, tdlib.myUser());
  }

  @Override
  protected void onFloatingButtonPressed () {
    EditNameController editNameController = new EditNameController(context, tdlib);
    editNameController.setMode(EditNameController.Mode.RENAME_SELF);
    navigateTo(editNameController);
  }

  // https://bitbucket.org/challegram/challegram/issues/416
  private float textSize;
  @Override
  public void onPrepareToShow () {
    super.onPrepareToShow();
    if (adapter != null) {
      float textSize = Settings.instance().getChatFontSize();
      if (this.textSize != 0 && this.textSize != textSize) {
        int i = adapter.indexOfViewById(R.id.btn_bio);
        if (i != -1) {
          View view = contentView.getLayoutManager().findViewByPosition(i);
          if (view != null) {
            view.requestLayout();
          } else {
            adapter.notifyItemChanged(i);
          }
        }
      }
      this.textSize = textSize;
    }
    checkErrors(true);
  }

  @Override
  public void onMoreItemPressed (int id) {
    if (id == R.id.menu_btn_more) {
      tdlib.ui().logOut(this, true);
    } else {
      tdlib.ui().handleProfileMore(this, id, tdlib.myUser(), null);
    }
  }

  @Override
  protected void attachNavigationController (NavigationController navigationController) {
    super.attachNavigationController(navigationController);
    contentView.setFloatingButton(navigationController.getFloatingButton());
  }

  @Override
  protected void detachNavigationController () {
    super.detachNavigationController();
    contentView.setFloatingButton(null);
  }

  @Override
  public View getCustomHeaderCell () {
    return null;
  }

  private void changeProfilePhoto () {
    avatarPickerManager.showMenuForProfile(headerCell, false);
  }

  @Override
  public void onActivityResult (int requestCode, int resultCode, Intent data) {
    avatarPickerManager.handleActivityResult(requestCode, resultCode, data, AvatarPickerManager.MODE_PROFILE, null, null);
  }

  private boolean hasNotificationError;
  private int notificationErrorDescriptionRes;
  private long problematicChatId;

  private int getNotificationErrorDescription () {
    this.problematicChatId = 0;
    @TdlibNotificationManager.Status int status = tdlib.notifications().getNotificationBlockStatus();
    switch (status) {
      case TdlibNotificationManager.Status.BLOCKED_ALL:
        return R.string.NotificationsErrorBlocked;
      case TdlibNotificationManager.Status.MISSING_PERMISSION:
        return R.string.NotificationsErrorPermission;
      case TdlibNotificationManager.Status.BLOCKED_CATEGORY:
        return R.string.NotificationsErrorBlockedCategory;
      case TdlibNotificationManager.Status.BACKGROUND_RESTRICTED:
        return R.string.NotificationsErrorBackgroundRestricted;
      case TdlibNotificationManager.Status.DISABLED_SYNC:
      case TdlibNotificationManager.Status.DISABLED_APP_SYNC:
      case TdlibNotificationManager.Status.PUSH_SERVICE_MISSING:
      case TdlibNotificationManager.Status.PUSH_SERVICE_ERROR:
        return R.string.NotificationsErrorBackground;
      case TdlibNotificationManager.Status.INTERNAL_ERROR: {
        this.problematicChatId = tdlib.settings().getLastNotificationProblematicChat();
        if (problematicChatId != 0) {
          TdApi.Chat chat = tdlib.chatSync(problematicChatId);
          if (chat != null) {
            return R.string.NotificationsErrorErrorChat;
          }
        }
        return R.string.NotificationsErrorError;
      }
      case TdlibNotificationManager.Status.ACCOUNT_NOT_SELECTED:
        return R.string.NotificationsErrorUnselected;
      case TdlibNotificationManager.Status.NOT_BLOCKED:
        break;
    }

    return tdlib.notifications().getBlockedScopesDescription();
  }

  // TGx101 (user 2026-10-29 «когда нет гапсов — один раз показать и потом убрать»): the warning that notifications can't
  // come in the background (no Google services, sync off) is shown at «Notifications» once; after this screen is left it
  // doesn't come back. Blocked notifications or a missing permission keep their mark — the person can fix those
  private static final String KEY_TGX101_BACKGROUND_NOTICE_SEEN = "tgx101_background_notice_seen";
  private boolean tgx101BackgroundNoticeShown;

  private boolean tgx101IsBackgroundProblem () {
    @TdlibNotificationManager.Status int status = tdlib.notifications().getNotificationBlockStatus();
    return status == TdlibNotificationManager.Status.DISABLED_SYNC || status == TdlibNotificationManager.Status.DISABLED_APP_SYNC ||
      status == TdlibNotificationManager.Status.PUSH_SERVICE_MISSING || status == TdlibNotificationManager.Status.PUSH_SERVICE_ERROR;
  }

  private void checkErrors (boolean updateList) {
    checkNotificationErrors(updateList);
    checkCallErrors(updateList);
  }

  private void checkNotificationErrors (boolean updateList) {
    long oldProblematicChatId = this.problematicChatId;
    boolean hasNotificationError = tdlib.notifications().hasLocalNotificationProblem();
    if (hasNotificationError && tgx101IsBackgroundProblem()) {
      if (org.thunderdog.challegram.unsorted.Settings.instance().pmc().getBoolean(KEY_TGX101_BACKGROUND_NOTICE_SEEN, false)) {
        hasNotificationError = false;
      } else {
        tgx101BackgroundNoticeShown = true;
      }
    }
    int notificationErrorDescriptionRes = hasNotificationError ? getNotificationErrorDescription() : 0;
    boolean hadDescription = this.notificationErrorDescriptionRes != 0;
    boolean hasDescription = notificationErrorDescriptionRes != 0;

    if (this.hasNotificationError != hasNotificationError || (hasNotificationError && (this.notificationErrorDescriptionRes != notificationErrorDescriptionRes || this.problematicChatId != oldProblematicChatId))) {
      this.hasNotificationError = hasNotificationError;
      this.notificationErrorDescriptionRes = notificationErrorDescriptionRes;
      if (updateList) {
        updateErrorRow(R.id.btn_notificationSettings, hadDescription, hasDescription);
      }
    } else {
      this.notificationErrorDescriptionRes = notificationErrorDescriptionRes;
    }
  }

  private @StringRes int callErrorDescriptionRes;
  private long problematicCallChatId;

  private @StringRes int getCallErrorDescription () {
    this.problematicCallChatId = 0;
    if (CallProblems.isOffForDevice(tdlib)) {
      return R.string.CallProblemOffForDevice;
    }
    @CallProblems.Type int problem = CallProblems.getOfSettings(tdlib);
    if (problem == CallProblems.Type.DISPLAY_FAILED) {
      problematicCallChatId = tdlib.settings().getLastCallProblematicChat();
      if (problematicCallChatId != 0) {
        return R.string.CallProblemFailedFrom;
      }
    }
    return CallProblems.getDescription(problem);
  }

  private void checkCallErrors (boolean updateList) {
    if (!BuildConfig.CALLS_AVAILABLE) {
      return;
    }
    long oldProblematicCallChatId = this.problematicCallChatId;
    int callErrorDescriptionRes = getCallErrorDescription();
    if (this.callErrorDescriptionRes != callErrorDescriptionRes ||
      this.problematicCallChatId != oldProblematicCallChatId) {
      boolean hadDescription = this.callErrorDescriptionRes != 0;
      this.callErrorDescriptionRes = callErrorDescriptionRes;
      if (updateList) {
        updateErrorRow(R.id.btn_callSettings, hadDescription, callErrorDescriptionRes != 0);
      }
    }
  }

  private void updateErrorRow (int id, boolean hadDescription, boolean hasDescription) {
    if (adapter == null) {
      return;
    }
    int position = adapter.indexOfViewById(id);
    if (position != -1) {
      final ListItem item = adapter.getItems().get(position);
      if (hadDescription != hasDescription) {
        item.setViewType(hasDescription ?
          ListItem.TYPE_VALUED_SETTING_COMPACT :
          ListItem.TYPE_SETTING
        );
        adapter.notifyItemChanged(position);
      } else {
        adapter.updateValuedSettingByPosition(position);
      }
    }
  }

  @Override
  public void onTokenStateChanged (int newState, @Nullable String error, @Nullable Throwable fullError) {
    runOnUiThreadOptional(() -> {
      checkErrors(true);
    });
  }

  @Override
  public void onActivityResume () {
    super.onActivityResume();
    checkErrors(true);
  }

  private void updateButtonsColor () {
    if (headerView != null) {
      headerView.getBackButton().setColor(ColorUtils.fromToArgb(Theme.headerBackColor(), Color.WHITE, headerCell != null ? headerCell.getAvatarExpandFactor() : 0f));
      headerView.updateButtonsTransform(getMenuId(), this, getTransformFactor());
    }
  }

  @Override
  protected void applyHeaderMenuTransform (LinearLayout menu, float factor) {
    super.applyHeaderMenuTransform(menu, factor);
    for (int i = 0; i < menu.getChildCount(); i++ ){
      View v = menu.getChildAt(i);
      if (v instanceof HeaderButton) {
        ((HeaderButton) v).setThemeColorId(ColorId.headerIcon, ColorId.white, headerCell != null ? headerCell.getAvatarExpandFactor() : 0f);
      }
    }
  }

  private AppBuildInfo previousBuildInfo;

  @Override
  public boolean supportsBottomInset () {
    return true;
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    Views.applyBottomInset(contentView, extraBottomInset);
  }

  @Override
  protected View onCreateView (Context context) {
    this.headerCell = new ComplexHeaderView(context, tdlib, this);
    this.headerCell.setAvatarExpandListener((headerView1, expandFactor, byCollapse, allowanceFactor, collapseFactor) -> updateButtonsColor());
    this.headerCell.setAllowEmptyClick();
    this.headerCell.initWithController(this, true);
    this.headerCell.setInnerMargins(Screen.dp(56f), Screen.dp(49f));
    this.headerCell.setPhotoOpenCallback(this);
    this.headerCell.setOnEmojiStatusClickListener(v -> {
      EmojiStatusSelectorEmojiPage.Wrapper c = new EmojiStatusSelectorEmojiPage.Wrapper(context, tdlib, SettingsController.this, new EmojiStatusSelectorEmojiPage.AnimationsEmojiStatusSetDelegate() {
        @Override
        public void onAnimationStart () {
          headerCell.setIgnoreDrawEmojiStatus(true);
        }

        @Override
        public void onAnimationEnd () {
          headerCell.setIgnoreDrawEmojiStatus(false);
        }

        @Override
        public int getDestX () {
          return headerCell.getEmojiStatusLastDrawX() + Screen.dp(12);
        }

        @Override
        public int getDestY () {
          return headerCell.getEmojiStatusLastDrawY() + Screen.dp(12);
        }
      });
      c.show();
    });
    updateHeader();

    initMyUser();

    this.contentView = new ComplexRecyclerView(context, this);
    Views.applyBottomInset(contentView, extraBottomInset);
    this.contentView.setHasFixedSize(true);
    // (mockup Н1+): no stretchy header any more — headerCell stays only as the photo picker's anchor
    this.contentView.setItemAnimator(null);
    ViewSupport.setThemedBackground(contentView, ColorId.background, this);
    this.contentView.setLayoutManager(new LinearLayoutManager(context, RecyclerView.VERTICAL, false));
    this.contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    this.adapter = new SettingsAdapter(this) {
      @Override
      protected SettingHolder initCustom (ViewGroup parent) {
        return new SettingHolder(tgx101MakeTop(parent.getContext()));
      }

      @Override
      protected void setCustom (ListItem item, SettingHolder holder, int position) {
        tgx101BindCard();
      }

      @Override
      public void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        boolean hasError = false;
        boolean hasProblem = false;
        final int itemId = item.getId();
        if (itemId == R.id.btn_notificationSettings) {
          checkNotificationErrors(false);
          hasProblem = hasNotificationError;
          item.setIconRes(hasProblem ?
            R.drawable.baseline_notification_important_24 :
            R.drawable.baseline_notifications_24
          );
          view.setIcon(item.getIconResource());
        } else if (itemId == R.id.btn_callSettings) {
          checkCallErrors(false);
          hasProblem = callErrorDescriptionRes != 0;
          item.setIconRes(hasProblem ?
            R.drawable.baseline_call_alert_24 :
            R.drawable.baseline_call_settings_24
          );
          view.setIcon(item.getIconResource());
        } else if (itemId == R.id.btn_devices) {
          hasError = sessions != null && sessions.incompleteLoginAttempts.length > 0;
        }
        view.setIconColorId(hasProblem ? ColorId.iconNegative : ColorId.NONE);
        view.setUnreadCounter(hasError ? Tdlib.CHAT_FAILED : 0, false, isUpdate);
        view.setTgx101IconSquare(0); // (user 2026-10-26 «цвета иконок верни как были — сероватые»): the default grey
        if (itemId == R.id.btn_tgx101Channel) {
          view.setData("@plumagram");
        }
        if (itemId == R.id.btn_tgx101CheckUpdates) {
          view.getToggler().setRadioEnabled(org.thunderdog.challegram.service.Tgx101Updates.isEnabled(context()), isUpdate);
        } else if (itemId == R.id.btn_tgx101UpdateNow) {
          int st = org.thunderdog.challegram.service.Tgx101Updates.state();
          boolean has = org.thunderdog.challegram.service.Tgx101Updates.release() != null && st != org.thunderdog.challegram.service.Tgx101Updates.STATE_NONE;
          view.setName(has ? org.thunderdog.challegram.service.Tgx101Updates.rowTitle() : Lang.getString(R.string.Tgx101UpdateCheckNow));
          view.setEnabledAnimated(st != org.thunderdog.challegram.service.Tgx101Updates.STATE_CHECKING && st != org.thunderdog.challegram.service.Tgx101Updates.STATE_DOWNLOADING, isUpdate);
        }
        if (itemId == R.id.btn_sourceCode) {
          PullRequest specificPullRequest = (PullRequest) item.getData();
          CharSequence buildInfoShort;
          if (specificPullRequest != null) {
            buildInfoShort = Lang.getString(R.string.CommitInfo,
              (target, argStart, argEnd, argIndex, needFakeBold) -> argIndex == 0 ? Lang.newCodeSpan(needFakeBold) : null,
              specificPullRequest.getCommit(),
              Lang.getUTCTimestamp(specificPullRequest.getCommitDate(), TimeUnit.SECONDS)
            );
          } else {
            buildInfoShort = Lang.getString(R.string.CommitInfo,
              (target, argStart, argEnd, argIndex, needFakeBold) -> argIndex == 0 ? Lang.newCodeSpan(needFakeBold) : null,
              BuildConfig.COMMIT,
              Lang.getUTCTimestamp(BuildConfig.COMMIT_DATE, TimeUnit.SECONDS)
            );
            if (BuildConfig.PULL_REQUEST_ID.length > 0) {
              SpannableStringBuilder b = new SpannableStringBuilder(buildInfoShort).append(" + ");
              if (BuildConfig.PULL_REQUEST_ID.length > 1) {
                b.append(Lang.plural(R.string.xPRs, BuildConfig.PULL_REQUEST_ID.length));
              } else {
                b.append(Lang.getString(R.string.PR, BuildConfig.PULL_REQUEST_ID[0]));
              }
              buildInfoShort = b;
            }
          }
          view.setData(buildInfoShort);
        } else if (itemId == R.id.btn_tdlib) {
          view.setData(TdlibUi.getTdlibVersionSignature());
        } else if (itemId == R.id.btn_sourceCodeChanges) {
          String previousVersionName = previousBuildInfo.getVersionName();
          int index = previousVersionName.indexOf('-');
          if (index != -1) {
            previousVersionName = previousVersionName.substring(0, index);
          }
          int dotCount = 0;
          for (int i = 0; i < previousVersionName.length(); i++) {
            if (previousVersionName.charAt(i) == '.') {
              dotCount++;
            }
          }
          if (dotCount == 2) { // Missing build no: 0.24.9
            previousVersionName = previousVersionName + "." + previousBuildInfo.getVersionCode();
          }
          view.setData(Lang.getString(R.string.ViewSourceCodeChangesSince, Lang.codeCreator(), previousVersionName, previousBuildInfo.getCommit()));
        } else if (itemId == R.id.btn_copyDebug) {
          view.setData(R.string.CopyReportDataInfo);
        } else if (itemId == R.id.btn_devices) {
          if (sessions == null) {
            view.setData(R.string.LoadingInformation);
          } else if (sessions.incompleteLoginAttempts.length > 0) {
            view.setData(Lang.pluralBold(R.string.XSignInAttempts, sessions.incompleteLoginAttempts.length));
          } else if (sessions.otherActiveSessions.length == 0) {
            view.setData(R.string.SignedInNoOtherSessions);
          } else if (sessions.otherActiveSessions.length == 1) {
            TdApi.Session otherSession = sessions.otherActiveSessions[0];
            if (sessions.otherDevicesCount == 1 && !StringUtils.isEmpty(otherSession.deviceModel)) {
              view.setData(Lang.getStringBold(R.string.SignedInOtherDevice, otherSession.deviceModel));
            } else {
              view.setData(Lang.getStringBold(R.string.SignedInOtherSession, otherSession.applicationName));
            }
          } else if (sessions.otherDevicesCount == 0) {
            view.setData(Lang.pluralBold(R.string.SignedInXOtherApps, sessions.otherActiveSessions.length));
          } else if (sessions.sessionCountOnCurrentDevice == 1) { // All sessions on other devices
            if (sessions.otherActiveSessions.length == sessions.otherDevicesCount) {
              view.setData(Lang.pluralBold(R.string.SignedInXOtherDevices, sessions.otherDevicesCount));
            } else {
              view.setData(Lang.getCharSequence(R.string.format_signedInAppsOnDevices, Lang.pluralBold(R.string.part_SignedInXApps, sessions.otherActiveSessions.length), Lang.pluralBold(R.string.part_SignedInXOtherDevices, sessions.otherDevicesCount)));
            }
          } else {
            view.setData(Lang.getCharSequence(R.string.format_signedInAppsOnDevices, Lang.pluralBold(R.string.part_SignedInXOtherApps, sessions.otherActiveSessions.length), Lang.pluralBold(R.string.part_SignedInXDevices, sessions.otherDevicesCount + 1)));
          }
        } else if (itemId == R.id.btn_notificationSettings) {
          if (notificationErrorDescriptionRes != 0) {
            if (notificationErrorDescriptionRes == R.string.NotificationsErrorErrorChat) {
              view.setData(Lang.getStringBold(notificationErrorDescriptionRes, tdlib.chatTitle(problematicChatId)));
            } else {
              view.setData(notificationErrorDescriptionRes);
            }
          }
        } else if (itemId == R.id.btn_callSettings) {
          if (callErrorDescriptionRes == R.string.CallProblemFailedFrom) {
            view.setData(Lang.getStringBold(callErrorDescriptionRes,
              tdlib.chatTitle(problematicCallChatId)));
          } else if (callErrorDescriptionRes != 0) {
            view.setData(callErrorDescriptionRes);
          }
        } else if (itemId == R.id.btn_suggestion) {
          TdApi.SuggestedAction action = (TdApi.SuggestedAction) item.getData();
          switch (action.getConstructor()) {
            case TdApi.SuggestedActionCheckPhoneNumber.CONSTRUCTOR:
              view.setText(obtainWrapper(Lang.getStringBold(R.string.ReminderCheckPhoneNumberText, originalPhoneNumber != null ? myPhone : Strings.ELLIPSIS), action.getConstructor()));
              break;
            case TdApi.SuggestedActionCheckPassword.CONSTRUCTOR:
              view.setText(obtainWrapper(Lang.getString(R.string.ReminderCheckTfaPasswordText), action.getConstructor()));
              break;
            case TdApi.SuggestedActionSetBirthdate.CONSTRUCTOR:
              view.setText(obtainWrapper(Lang.getString(R.string.ReminderSetBirthdateText), action.getConstructor()));
              break;
            case TdApi.SuggestedActionSetLoginEmailAddress.CONSTRUCTOR:
              view.setText(obtainWrapper(Lang.getString(R.string.ReminderSetLoginEmailText), action.getConstructor()));
              break;
            case TdApi.SuggestedActionAddLoginPasskey.CONSTRUCTOR: {
              String text = Lang.getString(R.string.ReminderAddPasskeyText);
              view.setText(obtainWrapper(text, action.getConstructor()));
              break;
            }
            default:
              Td.assertSuggestedAction_17e8d183();
              throw Td.unsupported(action);
          }
        } else if (itemId == R.id.btn_birthdate) {
          if (userFull == null) {
            view.setData(R.string.LoadingInformation);
          } else if (userFull.birthdate == null) {
            view.setData(R.string.SetBirthdate);
          } else {
            view.setData(Lang.getBirthdate(userFull.birthdate, true, true));
          }
        } else if (itemId == R.id.btn_username) {
          if (myUsernames == null) {
            view.setData(R.string.LoadingUsername);
          } else if (StringUtils.isEmpty(myUsernames.editableUsername)) {
            view.setData(R.string.SetUpUsername);
          } else {
            int collectibleCount = Td.secondaryUsernamesCount(myUsernames);
            view.setData("@" + myUsernames.editableUsername + (collectibleCount != 0 ? " + " + Lang.pluralBold(R.string.xOtherUsernames, collectibleCount) : "")); // TODO multi-username support
          }
        } else if (itemId == R.id.btn_tgx101NameColor) {
          TdApi.User me = tdlib.myUser();
          int id = me != null ? me.accentColorId : -1;
          view.setData(id >= 0 && id < TGX101_COLOR_NAMES.length ? TGX101_COLOR_EMOJI[id] + " " + Lang.getString(TGX101_COLOR_NAMES[id]) : Lang.getString(R.string.Tgx101NameColorOther));
        } else if (itemId == R.id.btn_peer_id) {
          view.setData(Strings.buildCounter(tdlib.myUserId(true)));
        } else if (itemId == R.id.btn_phone) {
          view.setData(myPhone);
        } else if (itemId == R.id.btn_bio) {
          TdApi.FormattedText text;
          if (about == null) {
            text = TD.toFormattedText(Lang.getString(R.string.LoadingInformation), false);
          } else {
            TdApi.FormattedText about = SettingsController.this.about;
            if (Td.isEmpty(about)) {
              text = TD.toFormattedText(Lang.getString(R.string.BioNone), false);
            } else {
              text = about;
            }
          }
          view.setText(obtainWrapper(text, TdApi.SetBio.CONSTRUCTOR));
        }
      }
    };
    this.adapter.setOnLongClickListener(this);

    List<ListItem> items = adapter.getItems();
    ArrayUtils.ensureCapacity(items, 27);

    items.add(new ListItem(ListItem.TYPE_CUSTOM_SINGLE)); // TGx101 (mockup Н1+): «Search settings» plaque and my card (the account rows went to «Edit»)
    // (adding an account is the header's person+ button — user 2026-10-26)

    TdApi.SuggestedAction[] actions = tdlib.getSuggestedActions();
    int addedActionItems = 0;
    for (TdApi.SuggestedAction action : actions) {
      if (!Tdlib.isSettingSuggestion(action)) {
        continue;
      }
      items.add(new ListItem(addedActionItems == 0 ? ListItem.TYPE_SHADOW_TOP : ListItem.TYPE_SEPARATOR));
      items.add(newSuggestionItem(action));
      addedActionItems++;
    }
    if (addedActionItems > 0) {
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }

    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    // TGx101: mod settings first, set apart by a full-width line
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101Settings, R.drawable.tgx101_magix_24, R.string.Tgx101Settings));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));

    checkErrors(false);

    items.add(new ListItem(
      notificationErrorDescriptionRes != 0 ?
        ListItem.TYPE_VALUED_SETTING_COMPACT :
        ListItem.TYPE_SETTING,
      R.id.btn_notificationSettings,
      hasNotificationError ?
        R.drawable.baseline_notification_important_24 :
        R.drawable.baseline_notifications_24,
      R.string.Notifications
    ));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    if (BuildConfig.CALLS_AVAILABLE) {
      items.add(new ListItem(
        callErrorDescriptionRes != 0 ?
          ListItem.TYPE_VALUED_SETTING_COMPACT :
          ListItem.TYPE_SETTING,
        R.id.btn_callSettings,
        callErrorDescriptionRes != 0 ?
          R.drawable.baseline_call_alert_24 :
          R.drawable.baseline_call_settings_24,
        R.string.Calls
      ));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    }
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_chatSettings, R.drawable.baseline_data_usage_24, R.string.DataSettings));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_privacySettings, R.drawable.baseline_lock_24, R.string.PrivacySettings));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_stickerSettingsAndEmoji, R.drawable.deproko_baseline_stickers_filled_24, R.string.StickersAndEmoji));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_themeSettings, R.drawable.baseline_palette_24, R.string.ThemeSettings));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tweakSettings, R.drawable.baseline_extension_24, R.string.TweakSettings));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    if (Settings.instance().chatFoldersEnabled()) {
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_chatFolders, R.drawable.baseline_folder_copy_24, R.string.ChatFolders));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    }
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_devices, R.drawable.baseline_devices_other_24, R.string.Devices));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_languageSettings, R.drawable.baseline_language_24, R.string.Language));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    // TGx101 (user 2026-10-26): Stars and Premium on their own, after Language, before help
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101Stars, R.drawable.baseline_star_24, R.string.Tgx101Stars));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101Premium, R.drawable.baseline_stars_24, R.string.Tgx101Premium));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_help, R.drawable.baseline_live_help_24, R.string.AskAQuestion));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_faq, R.drawable.baseline_help_24, R.string.TelegramFAQ));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_privacyPolicy, R.drawable.baseline_policy_24, R.string.PrivacyPolicy));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

    // TGx101 (user 2026-12-24, mockup «Поддержка PlumaGram»): on its own, before the updates
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101Support, R.drawable.baseline_favorite_24, R.string.Tgx101Support));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    AppInstallationUtil.DownloadUrl downloadUrl = AppUpdater.getDownloadUrl(null);
    @DrawableRes int downloadIconRes;
    @StringRes int downloadStringRes = R.string.CheckForUpdates;
    if (tdlib.hasUrgentInAppUpdate() && tdlib.isProduction()) {
      downloadIconRes = R.drawable.baseline_warning_24;
      downloadUrl = new AppInstallationUtil.DownloadUrl(downloadUrl.installerId, tdlib.tMeUrl(BuildConfig.TELEGRAM_UPDATES_CHANNEL));
    } else {
      switch (downloadUrl.installerId) {
        case AppInstallationUtil.InstallerId.UNKNOWN:
        case AppInstallationUtil.InstallerId.MEMU_EMULATOR: {
          if (!StringUtils.isEmpty(BuildConfig.GOOGLE_PLAY_URL)) {
            downloadUrl = new AppInstallationUtil.DownloadUrl(AppInstallationUtil.InstallerId.GOOGLE_PLAY, BuildConfig.GOOGLE_PLAY_URL);
            downloadIconRes = R.drawable.baseline_google_play_24;
            downloadStringRes = R.string.AppOnGooglePlay;
          } else {
            downloadIconRes = R.drawable.baseline_update_24;
          }
          break;
        }
        case AppInstallationUtil.InstallerId.GOOGLE_PLAY: {
          downloadIconRes = R.drawable.baseline_google_play_24;
          break;
        }
        case AppInstallationUtil.InstallerId.GALAXY_STORE: {
          downloadIconRes = R.drawable.baseline_galaxy_store_24;
          break;
        }
        case AppInstallationUtil.InstallerId.HUAWEI_APPGALLERY: {
          downloadIconRes = R.drawable.baseline_huawei_24;
          break;
        }
        case AppInstallationUtil.InstallerId.AMAZON_APPSTORE: {
          downloadIconRes = R.drawable.baseline_amazon_24;
          break;
        }
        default:
          throw new UnsupportedOperationException();
      }
    }
    // TGx101 (user 2026-10-26 13:01 «убрать обновление из интерфейса и соединить в общем меню внизу настроек»): our
    // releases (GitHub, or the channel) — the check / download / install row and the daily-check switch, here only
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101UpdateNow, R.drawable.baseline_system_update_24, R.string.Tgx101UpdateCheckNow));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101CheckUpdates, R.drawable.baseline_update_24, R.string.Tgx101CheckUpdates));
    org.thunderdog.challegram.service.Tgx101Updates.restore(context());
    org.thunderdog.challegram.service.Tgx101Updates.addListener(this);
    if (downloadUrl.installerId == AppInstallationUtil.InstallerId.GOOGLE_PLAY) {
      items.add(new ListItem(ListItem.TYPE_SEPARATOR));
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_subscribeToBeta, R.drawable.templarian_baseline_flask_24, R.string.SubscribeToBeta));
    }
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_sourceCode, R.drawable.baseline_github_24, R.string.ViewSourceCode));
    // TGx101: our news channel
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101Channel, R.drawable.baseline_logo_telegram_24, R.string.Tgx101Channel));
    this.previousBuildInfo = Settings.instance().getPreviousBuildInformation();
    if (this.previousBuildInfo != null) {
      items.add(new ListItem(ListItem.TYPE_SEPARATOR));
      items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_sourceCodeChanges, R.drawable.baseline_code_24, R.string.ViewSourceCodeChanges));
    }
    AppBuildInfo currentBuildInfo = Settings.instance().getCurrentBuildInformation();
    if (!currentBuildInfo.getPullRequests().isEmpty()) {
      for (PullRequest pullRequest : currentBuildInfo.getPullRequests()) {
        String title = Lang.getString(R.string.PullRequestCommit, pullRequest.getId());
        if (!pullRequest.getCommitAuthor().isEmpty()) {
          title = Lang.getString(R.string.format_PRMadeBy, title, pullRequest.getCommitAuthor());
        }
        items.add(new ListItem(ListItem.TYPE_SEPARATOR));
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_sourceCode, R.drawable.templarian_baseline_source_merge_24, title, false).setData(pullRequest));
      }
    }
    if (Config.SHOW_COPY_REPORT_DETAILS_IN_SETTINGS) {
      items.add(new ListItem(ListItem.TYPE_SEPARATOR));
      items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_copyDebug, R.drawable.baseline_bug_report_24, R.string.CopyReportData));
    }
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));

    items.add(new ListItem(ListItem.TYPE_BUILD_NO, R.id.btn_build, 0, Lang.getAppBuildAndVersion(tdlib), false));

    processUserFull(tdlib.myUserFull());

    tgx101MakeCards(items);
    this.contentView.setAdapter(adapter);
    // (user 2026-11-06 «сделай тут поиск по свайпу сверху вниз»): a pull down from the very top opens the settings search —
    // since 2026-11-10 with the chat list's safety: the ring, a hold past the line, open on letting go (Tgx101PullSearch)
    Tgx101PullSearch.attach(this.contentView, () -> Tgx101SettingsSearch.open(SettingsController.this));
    tgx101RoundGroups();
    if (MainController.tgx101CapsuleSpace() > 0) {
      // TGx101 (a 4PDA user's screenshot 2026-10-16 «нижняя панель накладывается на пункт „Канал PlumaGram“»): the last
      // rows scroll up above the bottom capsule, as the chat list's do
      this.contentView.addItemDecoration(new RecyclerView.ItemDecoration() {
        @Override
        public void getItemOffsets (@androidx.annotation.NonNull android.graphics.Rect outRect, @androidx.annotation.NonNull View view, @androidx.annotation.NonNull RecyclerView parent, @androidx.annotation.NonNull RecyclerView.State state) {
          int position = parent.getChildAdapterPosition(view);
          outRect.bottom = position != RecyclerView.NO_POSITION && position == state.getItemCount() - 1 ? MainController.tgx101CapsuleSpace() : 0;
        }
      });
    }

    tdlib.cache().addMyUserListener(this);
    setMyUserId(tdlib.myUserId());
    tdlib.listeners().subscribeToConnectivityUpdates(this);
    tdlib.listeners().subscribeToSessionUpdates(this);
    tdlib.listeners().addOptionsListener(this);
    TGLegacyManager.instance().addEmojiListener(adapter);
    TdlibManager.instance().global().addTokenStateListener(this);
    TdlibManager.instance().global().addCallProblemsListener(this);

    loadActiveSessions();

    return contentView;
  }

  @Override
  public void onSessionListChanged (Tdlib tdlib, boolean isWeakGuess) {
    runOnUiThreadOptional(this::loadActiveSessions);
  }

  @Override
  public void onSessionCanAcceptCallsChanged (Tdlib tdlib, long sessionId, boolean canAcceptCalls) {
    runOnUiThreadOptional(() -> checkCallErrors(true));
  }

  @Override
  public void onCallProblemsChanged () {
    checkCallErrors(true);
  }

  private boolean loadingActiveSessions;
  private Tdlib.SessionsInfo sessions;

  private void loadActiveSessions () {
    if (loadingActiveSessions)
      return;
    loadingActiveSessions = true;
    tdlib.getSessions(false, sessionsInfo ->
      runOnUiThreadOptional(() -> {
        this.sessions = sessionsInfo;
        this.loadingActiveSessions = false;
        adapter.updateValuedSettingById(R.id.btn_devices);
        checkCallErrors(true);
        executeScheduledAnimation();
      })
    );
  }

  @Override
  public boolean needAsynchronousAnimation () {
    return sessions == null;
  }

  @Override
  public long getAsynchronousAnimationTimeout (boolean fastAnimation) {
    return 400l;
  }

  @Override
  public boolean onLongClick (View v) {
    final int viewId = v.getId();
    if (viewId == R.id.btn_build) {
      showBuildOptions(true);
      return true;
    }
    return false;
  }

  @Override
  protected void handleLanguageDirectionChange () {
    super.handleLanguageDirectionChange();
    for (int i = 0; i < textWrappers.size(); i++) {
      textWrappers.valueAt(i).setTextFlagEnabled(Text.FLAG_ALIGN_RIGHT, Lang.rtl());
      adapter.updateValuedSettingById(textWrappers.keyAt(i));
    }
  }

  @Override
  public void handleLanguagePackEvent (int event, int arg1) {
    // TGx101 (2026-12-20): the «Search settings» plaque is a plain view outside the list's strings, so it kept its first language
    if (tgx101SearchPlaque != null && (event == Lang.EVENT_PACK_CHANGED || (event == Lang.EVENT_STRING_CHANGED && arg1 == R.string.Tgx101SearchSettings))) {
      tgx101SearchPlaque.setText(Lang.getString(R.string.Tgx101SearchSettings));
    }
    if (adapter != null) {
      switch (event) {
        case Lang.EVENT_PACK_CHANGED:
          adapter.notifyAllStringsChanged();
          if (headerCell != null) {
            headerCell.setSubtitle(getSubtext());
          }
          break;
        case Lang.EVENT_DIRECTION_CHANGED:
          adapter.notifyAllStringsChanged();
          break;
        case Lang.EVENT_STRING_CHANGED:
          adapter.notifyStringChanged(arg1);
          break;
        case Lang.EVENT_DATE_FORMAT_CHANGED:
          // Nothing to change
          break;
      }
    }
  }

  private final SparseArrayCompat<TextWrapper> textWrappers = new SparseArrayCompat<>();
  private final SparseArrayCompat<TdApi.FormattedText> currentTexts = new SparseArrayCompat<>();

  private TextWrapper obtainWrapper (CharSequence text, int id) {
    return obtainWrapper(TD.toFormattedText(text, false), id);
  }

  private TextWrapper obtainWrapper (TdApi.FormattedText text, int id) {
    TextWrapper textWrapper = textWrappers.get(id);
    if (textWrapper == null || !Td.equalsTo(currentTexts.get(id), text)) {
      currentTexts.put(id, text);
      // TODO: custom emoji support
      textWrapper = new TextWrapper(tdlib, text, TGMessage.simpleTextStyleProvider(), TextColorSets.Regular.NORMAL, null, null);
      textWrapper.addTextFlags(Text.FLAG_CUSTOM_LONG_PRESS | (Lang.rtl() ? Text.FLAG_ALIGN_RIGHT : 0));
      textWrappers.put(id, textWrapper);
    }
    return textWrapper;
  }

  private @Nullable TdApi.UserFullInfo userFull;

  private void processUserFull (final TdApi.UserFullInfo userFull) {
    if (userFull == null) {
      return;
    }
    executeOnUiThreadOptional(() -> {
      this.userFull = userFull;
      checkBirthdate();
      setBio(userFull.bio);
    });
  }

  private static ListItem newBirthdateItem () {
    return new ListItem(ListItem.TYPE_INFO_SETTING, R.id.btn_birthdate, R.drawable.baseline_cake_variant_24, R.string.Birthdate).setContentStrings(R.string.LoadingInformation, R.string.SetBirthdate);
  }

  private static ListItem newSuggestionItem (TdApi.SuggestedAction action) {
    ListItem item;
    switch (action.getConstructor()) {
      case TdApi.SuggestedActionCheckPhoneNumber.CONSTRUCTOR:
        item = new ListItem(ListItem.TYPE_INFO_MULTILINE, R.id.btn_suggestion, R.drawable.baseline_sim_card_alert_24, R.string.ReminderCheckPhoneNumber);
        break;
      case TdApi.SuggestedActionCheckPassword.CONSTRUCTOR:
        item = new ListItem(ListItem.TYPE_INFO_MULTILINE, R.id.btn_suggestion, R.drawable.baseline_gpp_maybe_24, R.string.ReminderCheckTfaPassword);
        break;
      case TdApi.SuggestedActionSetBirthdate.CONSTRUCTOR:
        item = new ListItem(ListItem.TYPE_INFO_MULTILINE, R.id.btn_suggestion, R.drawable.baseline_cake_variant_24, R.string.ReminderSetBirthdate);
        break;
      case TdApi.SuggestedActionSetLoginEmailAddress.CONSTRUCTOR:
        item = new ListItem(ListItem.TYPE_INFO_MULTILINE, R.id.btn_suggestion, R.drawable.baseline_alternate_email_24, R.string.ReminderSetLoginEmail);
        break;
      case TdApi.SuggestedActionAddLoginPasskey.CONSTRUCTOR:
        item = new ListItem(
          ListItem.TYPE_INFO_MULTILINE,
          R.id.btn_suggestion,
          R.drawable.baseline_vpn_key_24,
          R.string.ReminderAddPasskey
        );
        break;
      default:
        Td.assertSuggestedAction_17e8d183();
        throw Td.unsupported(action);
    }
    item
      .setData(action)
      .setLongId(action.getConstructor());
    return item;
  }

  private void checkBirthdate () {
    if (adapter.indexOfViewById(R.id.btn_phone) == -1) return; // TGx101: the account rows live on «Edit» now
    int position = adapter.indexOfViewById(R.id.btn_birthdate);
    boolean hadBirthdate = position != -1;
    boolean hasBirthdate = userFull != null && userFull.birthdate != null;
    if (hadBirthdate != hasBirthdate) {
      if (hasBirthdate) {
        position = adapter.indexOfViewById(R.id.btn_phone);
        adapter.addItems(position + 1,
          new ListItem(ListItem.TYPE_SEPARATOR),
          newBirthdateItem()
        );
      } else {
        adapter.removeRange(position - 1, 2);
      }
    } else if (hasBirthdate) {
      adapter.updateValuedSettingByPosition(position);
    }
  }

  private void setBio (@Nullable TdApi.FormattedText about) {
    if (about == null) {
      about = new TdApi.FormattedText("", new TdApi.TextEntity[0]);
    }
    if (this.about == null || !Td.equalsTo(this.about, about)) {
      this.about = about;
      adapter.updateValuedSettingById(R.id.btn_bio);
    }
  }

  @Override
  public void onSuggestedActionsChanged (TdApi.SuggestedAction[] addedActions, TdApi.SuggestedAction[] removedActions) {
    executeOnUiThreadOptional(() -> {
      for (TdApi.SuggestedAction action : addedActions) {
        addSuggestionToList(action);
      }
      for (TdApi.SuggestedAction action : removedActions) {
        removeSuggestionFromList(action);
      }
    });
  }

  // TGx101 (approved mockup Н1+, user 2026-10-26): the top of Settings — the search plaque and me as a card with a round
  // photo; the card opens my profile, the photo — the photo menu
  private org.thunderdog.challegram.widget.AvatarView tgx101CardAvatar;
  private android.widget.TextView tgx101CardName, tgx101CardSub;

  // (user 2026-11-06, screenshots 00:04 and 00:19 «плеер перекрывает поиск»): moving the whole list (as the chats do) didn't
  // work here and left a grey band at the bottom; only the top block — search and my card — gets the bar's room above it
  private View tgx101Top;
  private android.widget.TextView tgx101SearchPlaque; // TGx101 (2026-12-20): kept to retitle it when the language changes

  private float tgx101PlayerTop () {
    return context().navigation() != null && context().navigation().getHeaderView() != null ? context().navigation().getHeaderView().getFilling().getPlayerOffset() : 0f;
  }

  @Override
  protected boolean applyPlayerOffset (float factor, float top) {
    super.applyPlayerOffset(factor, top);
    if (tgx101Top != null) {
      int pad = Screen.dp(8f) + Math.round(top);
      if (tgx101Top.getPaddingTop() != pad) {
        tgx101Top.setPadding(tgx101Top.getPaddingLeft(), pad, tgx101Top.getPaddingRight(), tgx101Top.getPaddingBottom());
      }
    }
    return true;
  }

  // (user 2026-12-23): the theme changed while Settings were open or lay under another screen — the plaque and my card were
  // painted once, when made, and stayed in the old colours
  private android.graphics.drawable.Drawable tgx101Lens;
  private View tgx101CardBox;
  private android.widget.TextView tgx101CardArrow;

  private void tgx101PaintTop () {
    if (tgx101CardBox == null) return;
    tgx101SearchPlaque.setTextColor(Theme.textDecentColor());
    tgx101SearchPlaque.setBackground(tgx101CardBackground());
    if (tgx101Lens != null) tgx101Lens.setColorFilter(new android.graphics.PorterDuffColorFilter(Theme.iconColor(), android.graphics.PorterDuff.Mode.SRC_IN));
    tgx101CardBox.setBackground(tgx101CardBackground());
    tgx101CardName.setTextColor(Theme.textAccentColor());
    tgx101CardSub.setTextColor(Theme.textDecentColor());
    tgx101CardArrow.setTextColor(Theme.textDecentColor());
    tgx101AccountsTitle.setTextColor(Theme.textAccentColor());
    tgx101AccountsArrow.setColorFilter(Theme.iconColor());
    tgx101AccountsDivider.setBackgroundColor(Theme.separatorColor());
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, org.thunderdog.challegram.theme.ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    tgx101PaintTop();
    if (!areTemp) tgx101BindAccounts(); // the names and the counts under the photos are made anew
  }

  private View tgx101MakeTop (Context context) {
    android.widget.LinearLayout top = new android.widget.LinearLayout(context);
    top.setOrientation(android.widget.LinearLayout.VERTICAL);
    top.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    top.setPadding(0, Screen.dp(8f) + Math.round(tgx101PlayerTop()), 0, Screen.dp(2f));
    tgx101Top = top;

    android.widget.TextView plaque = new android.widget.TextView(context);
    plaque.setText(Lang.getString(R.string.Tgx101SearchSettings));
    tgx101SearchPlaque = plaque;
    plaque.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f);
    plaque.setGravity(android.view.Gravity.CENTER_VERTICAL);
    plaque.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
    plaque.setCompoundDrawablePadding(Screen.dp(10f));
    android.graphics.drawable.Drawable lens = org.thunderdog.challegram.tool.Drawables.get(R.drawable.baseline_search_24);
    if (lens != null) {
      lens = lens.mutate();
      tgx101Lens = lens;
      plaque.setCompoundDrawablesWithIntrinsicBounds(lens, null, null, null);
    }
    plaque.setOnClickListener(v -> Tgx101SettingsSearch.open(SettingsController.this));
    top.addView(plaque, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(44f)));

    android.widget.LinearLayout card = new android.widget.LinearLayout(context);
    card.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    card.setGravity(android.view.Gravity.CENTER_VERTICAL);
    card.setPadding(Screen.dp(12f), Screen.dp(12f), Screen.dp(14f), Screen.dp(12f));
    tgx101CardAvatar = new org.thunderdog.challegram.widget.AvatarView(context);
    card.addView(tgx101CardAvatar, new android.widget.LinearLayout.LayoutParams(Screen.dp(56f), Screen.dp(56f)));
    tgx101CardAvatar.setOnClickListener(v -> changeProfilePhoto());
    android.widget.LinearLayout texts = new android.widget.LinearLayout(context);
    texts.setOrientation(android.widget.LinearLayout.VERTICAL);
    android.widget.LinearLayout.LayoutParams tp = new android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    tp.leftMargin = Screen.dp(14f);
    card.addView(texts, tp);
    tgx101CardName = new android.widget.TextView(context);
    tgx101CardName.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 17f);
    tgx101CardName.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    tgx101CardName.setSingleLine(true);
    tgx101CardName.setEllipsize(android.text.TextUtils.TruncateAt.END);
    texts.addView(tgx101CardName);
    tgx101CardSub = new android.widget.TextView(context);
    tgx101CardSub.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
    tgx101CardSub.setSingleLine(true);
    tgx101CardSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
    texts.addView(tgx101CardSub);
    android.widget.TextView chev = new android.widget.TextView(context);
    chev.setText("›");
    chev.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 24f);
    tgx101CardArrow = chev;
    card.addView(chev);
    // (user 2026-10-26 «не вытягивается фото, нет публикаций и медиа как в старом профиле»): the card opens the full
    // profile — the same one as the «Profile» tab (pull-down photo, posts, media)
    card.setOnClickListener(v -> {
      long myUserId = tdlib.myUserId();
      if (myUserId == 0) return;
      tdlib.client().send(new TdApi.CreatePrivateChat(myUserId, false), result -> runOnUiThreadOptional(() -> {
        if (result.getConstructor() == TdApi.Chat.CONSTRUCTOR) {
          ProfileController c = new ProfileController(context, tdlib);
          c.setArguments(new ProfileController.Args(tdlib.objectToChat(result), null, false));
          navigateTo(c);
        }
      }));
    });
    // (approved mockup «Аккаунты в Настройках» Б, user 2026-10-26): my card and, under it, the other accounts as a row of
    // round photos with their unread counts and «+» at the end; one card for both
    android.widget.LinearLayout cardBox = new android.widget.LinearLayout(context);
    cardBox.setOrientation(android.widget.LinearLayout.VERTICAL);
    tgx101CardBox = cardBox;
    cardBox.addView(card, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    android.widget.HorizontalScrollView stripScroll = new android.widget.HorizontalScrollView(context);
    stripScroll.setHorizontalScrollBarEnabled(false);
    stripScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    tgx101Accounts = new android.widget.LinearLayout(context);
    tgx101Accounts.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    tgx101Accounts.setPadding(Screen.dp(4f), 0, Screen.dp(8f), Screen.dp(12f));
    stripScroll.addView(tgx101Accounts);
    tgx101AccountsScroll = stripScroll;
    // (user 2026-10-26 «посмотри, куда ты стрелку влепил»): the arrow has a line of its own at the card's bottom —
    // «Accounts · N», the photos overlapped, the unread total; the whole line opens / closes the row (the choice is kept)
    android.widget.LinearLayout toggle = new android.widget.LinearLayout(context);
    toggle.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    toggle.setGravity(android.view.Gravity.CENTER_VERTICAL);
    toggle.setPadding(Screen.dp(12f), 0, Screen.dp(10f), 0);
    org.thunderdog.challegram.tool.Views.setClickable(toggle);
    toggle.setOnClickListener(v -> tgx101ToggleAccounts());
    tgx101AccountsStack = new android.widget.LinearLayout(context);
    tgx101AccountsStack.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    toggle.addView(tgx101AccountsStack, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    tgx101AccountsTitle = new android.widget.TextView(context);
    tgx101AccountsTitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f);
    tgx101AccountsTitle.setSingleLine(true);
    android.widget.LinearLayout.LayoutParams ttp = new android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    ttp.leftMargin = Screen.dp(10f);
    toggle.addView(tgx101AccountsTitle, ttp);
    tgx101AccountsTotal = new android.widget.TextView(context);
    tgx101AccountsTotal.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12f);
    tgx101AccountsTotal.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    tgx101AccountsTotal.setTextColor(0xffffffff);
    tgx101AccountsTotal.setGravity(android.view.Gravity.CENTER);
    tgx101AccountsTotal.setIncludeFontPadding(false);
    tgx101AccountsTotal.setMinWidth(Screen.dp(22f));
    tgx101AccountsTotal.setPadding(Screen.dp(6f), 0, Screen.dp(6f), 0);
    toggle.addView(tgx101AccountsTotal, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(22f)));
    tgx101AccountsArrow = new android.widget.ImageView(context);
    tgx101AccountsArrow.setScaleType(android.widget.ImageView.ScaleType.CENTER);
    tgx101AccountsArrow.setImageResource(R.drawable.baseline_keyboard_arrow_down_24);
    android.widget.LinearLayout.LayoutParams arp = new android.widget.LinearLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f));
    arp.leftMargin = Screen.dp(6f);
    toggle.addView(tgx101AccountsArrow, arp);
    View divider = new View(context);
    android.widget.LinearLayout.LayoutParams dp = new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Screen.dp(.5f)));
    dp.leftMargin = Screen.dp(12f);
    cardBox.addView(divider, dp);
    cardBox.addView(toggle, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f)));
    tgx101AccountsToggle = toggle;
    tgx101AccountsDivider = divider;
    cardBox.addView(stripScroll, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    android.widget.LinearLayout.LayoutParams cp = new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    cp.topMargin = Screen.dp(10f);
    top.addView(cardBox, cp);
    tgx101PaintTop();
    tgx101BindCard();
    return top;
  }

  private android.graphics.drawable.Drawable tgx101CardBackground () {
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setColor(Theme.fillingColor());
    bg.setCornerRadius(Screen.dp(TGX101_CARD_RADIUS));
    return bg;
  }

  private void tgx101BindCard () {
    if (tgx101CardAvatar == null) return;
    TdApi.User me = tdlib.myUser();
    tgx101CardAvatar.setUser(tdlib, me, false);
    tgx101CardName.setText(me != null ? TD.getUserName(me) : "");
    StringBuilder sub = new StringBuilder();
    // (user 2026-10-31): «hide the phone number» covers the account card too — it showed the number by the accounts switch
    if (me != null && !StringUtils.isEmpty(me.phoneNumber) && !Settings.instance().needHidePhoneNumber()) sub.append(Strings.formatPhone(me.phoneNumber));
    if (me != null && Td.hasUsername(me)) sub.append(sub.length() > 0 ? " · " : "").append('@').append(Td.primaryUsername(me));
    tgx101CardSub.setText(sub);
    tgx101BindAccounts();
  }

  private android.widget.LinearLayout tgx101Accounts;
  private View tgx101AccountsScroll;
  private android.widget.ImageView tgx101AccountsArrow;
  private android.widget.LinearLayout tgx101AccountsStack;
  private android.widget.TextView tgx101AccountsTitle, tgx101AccountsTotal;
  private View tgx101AccountsToggle, tgx101AccountsDivider;
  private @Nullable android.animation.ValueAnimator tgx101AccountsAnimator;

  private void tgx101ToggleAccounts () {
    boolean open = !Settings.instance().tgx101SettingsAccountsOpen();
    Settings.instance().setTgx101SettingsAccountsOpen(open);
    View strip = tgx101AccountsScroll;
    if (tgx101AccountsAnimator != null) tgx101AccountsAnimator.cancel();
    tgx101AccountsArrow.animate().rotation(open ? 180f : 0f).setDuration(200).setInterpolator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR);
    int width = ((View) strip.getParent()).getWidth();
    strip.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    int full = strip.getMeasuredHeight();
    int from = strip.getVisibility() == View.VISIBLE ? strip.getHeight() : 0, to = open ? full : 0;
    ViewGroup.LayoutParams lp = strip.getLayoutParams();
    lp.height = from;
    strip.setLayoutParams(lp);
    strip.setVisibility(View.VISIBLE);
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofInt(from, to);
    a.setDuration(220);
    a.setInterpolator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR);
    a.addUpdateListener(an -> {
      lp.height = (int) an.getAnimatedValue();
      strip.setLayoutParams(lp);
      strip.setAlpha(full > 0 ? lp.height / (float) full : 1f);
    });
    a.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (tgx101AccountsAnimator != animation) return;
        tgx101AccountsAnimator = null;
        lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        strip.setLayoutParams(lp);
        strip.setAlpha(1f);
        strip.setVisibility(open ? View.VISIBLE : View.GONE);
      }
    });
    tgx101AccountsAnimator = a;
    a.start();
  }

  private void tgx101BindAccounts () {
    if (tgx101Accounts == null) return;
    tgx101Accounts.removeAllViews();
    java.util.List<org.thunderdog.challegram.telegram.TdlibAccount> accounts = org.thunderdog.challegram.telegram.TdlibManager.instance().getActiveAccounts();
    boolean any = false;
    for (org.thunderdog.challegram.telegram.TdlibAccount account : accounts) {
      if (account.id == tdlib.id()) continue;
      any = true;
      int unread = account.getUnreadBadge().getCount();
      View item = tgx101AccountItem(account.getName(), unread > 0 ? (unread > 99 ? "99+" : Integer.toString(unread)) : null, account.getUnreadBadge().isMuted(), avatar -> avatar.setUser(account));
      item.setOnClickListener(v -> {
        org.thunderdog.challegram.Tgx101Diag.mark("settings: switch account " + tdlib.id() + " → " + account.id);
        account.context().changePreferredAccountId(account.id, org.thunderdog.challegram.telegram.TdlibManager.SWITCH_REASON_USER_CLICK);
      });
      item.setOnLongClickListener(v -> {
        tgx101AccountOptions(account);
        return true;
      });
      tgx101Accounts.addView(item);
    }
    // only my account — no row; adding one is the header's person+ (user 2026-10-26 «кнопка Добавить не нужна, она есть вверху»)
    boolean open = Settings.instance().tgx101SettingsAccountsOpen();
    if (tgx101AccountsAnimator == null) {
      tgx101AccountsScroll.setVisibility(any && open ? View.VISIBLE : View.GONE);
      tgx101AccountsArrow.setRotation(open ? 180f : 0f);
    }
    tgx101AccountsToggle.setVisibility(any ? View.VISIBLE : View.GONE);
    tgx101AccountsDivider.setVisibility(any ? View.VISIBLE : View.GONE);
    // the line: up to 3 photos overlapped, «Accounts · N», the unread total (grey when all of it is muted)
    tgx101AccountsStack.removeAllViews();
    int others = 0, total = 0;
    boolean loud = false;
    for (org.thunderdog.challegram.telegram.TdlibAccount account : accounts) {
      if (account.id == tdlib.id()) continue;
      others++;
      int unread = account.getUnreadBadge().getCount();
      total += unread;
      if (unread > 0 && !account.getUnreadBadge().isMuted()) loud = true;
      if (tgx101AccountsStack.getChildCount() < 3) {
        org.thunderdog.challegram.widget.AvatarView mini = new org.thunderdog.challegram.widget.AvatarView(context());
        mini.setUser(account);
        android.widget.LinearLayout.LayoutParams mp = new android.widget.LinearLayout.LayoutParams(Screen.dp(26f), Screen.dp(26f));
        if (tgx101AccountsStack.getChildCount() > 0) mp.leftMargin = -Screen.dp(8f);
        tgx101AccountsStack.addView(mini, mp);
      }
    }
    tgx101AccountsTitle.setText(Lang.getString(R.string.Tgx101AccountsRow, Integer.toString(others)));
    tgx101AccountsTotal.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
    tgx101AccountsTotal.setText(total > 99 ? "99+" : Integer.toString(total));
    android.graphics.drawable.GradientDrawable tbg = new android.graphics.drawable.GradientDrawable();
    tbg.setColor(Theme.getColor(loud ? ColorId.badge : ColorId.badgeMuted));
    tbg.setCornerRadius(Screen.dp(11f));
    tgx101AccountsTotal.setBackground(tbg);
  }

  private View tgx101AccountItem (String name, @Nullable String badge, boolean muted, me.vkryl.core.lambda.RunnableData<org.thunderdog.challegram.widget.AvatarView> bind) {
    Context context = context();
    android.widget.LinearLayout item = new android.widget.LinearLayout(context);
    item.setOrientation(android.widget.LinearLayout.VERTICAL);
    item.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
    item.setPadding(Screen.dp(4f), Screen.dp(4f), Screen.dp(4f), Screen.dp(2f));
    org.thunderdog.challegram.tool.Views.setClickable(item);
    // (user 2026-10-26 «счётчик не влазит, крестик не по центру»): the photo sits inside a 4 dp wider frame, the count
    // stays within it
    android.widget.FrameLayout photo = new android.widget.FrameLayout(context);
    int size = Screen.dp(48f), frame = size + Screen.dp(8f);
    android.widget.FrameLayout.LayoutParams pp = new android.widget.FrameLayout.LayoutParams(size, size, android.view.Gravity.CENTER);
    org.thunderdog.challegram.widget.AvatarView avatar = new org.thunderdog.challegram.widget.AvatarView(context);
    bind.runWithData(avatar);
    photo.addView(avatar, pp);
    if (badge != null) {
      android.widget.TextView b = new android.widget.TextView(context);
      b.setText(badge);
      b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 11f);
      b.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
      b.setTextColor(0xffffffff);
      b.setGravity(android.view.Gravity.CENTER);
      b.setIncludeFontPadding(false);
      b.setPadding(Screen.dp(5f), 0, Screen.dp(5f), 0);
      b.setMinWidth(Screen.dp(20f));
      android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
      bg.setColor(Theme.getColor(muted ? ColorId.badgeMuted : ColorId.badge));
      bg.setCornerRadius(Screen.dp(10f));
      bg.setStroke(Screen.dp(2f), Theme.fillingColor());
      b.setBackground(bg);
      photo.addView(b, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(20f), android.view.Gravity.TOP | android.view.Gravity.END));
    }
    item.addView(photo, new android.widget.LinearLayout.LayoutParams(frame, frame));
    android.widget.TextView label = new android.widget.TextView(context);
    label.setText(name);
    label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12f);
    label.setTextColor(Theme.textDecentColor());
    label.setSingleLine(true);
    label.setEllipsize(android.text.TextUtils.TruncateAt.END);
    label.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
    android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(Screen.dp(60f), ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.topMargin = Screen.dp(2f);
    item.addView(label, lp);
    android.widget.LinearLayout.LayoutParams ip = new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    ip.rightMargin = Screen.dp(4f);
    item.setLayoutParams(ip);
    return item;
  }

  /** hold on another account: switch to it or log out of it (asked again) */
  private void tgx101AccountOptions (org.thunderdog.challegram.telegram.TdlibAccount account) {
    showOptions(account.getName(), new int[] {R.id.btn_tgx101AccountSwitch, R.id.btn_logout}, new String[] {Lang.getString(R.string.Tgx101AccountsSwitch), Lang.getString(R.string.LogOut)},
      new int[] {OptionColor.NORMAL, OptionColor.RED}, new int[] {R.drawable.baseline_swap_horiz_24, R.drawable.baseline_logout_24}, (v, id) -> {
        if (id == R.id.btn_tgx101AccountSwitch) {
          account.context().changePreferredAccountId(account.id, org.thunderdog.challegram.telegram.TdlibManager.SWITCH_REASON_USER_CLICK);
        } else if (id == R.id.btn_logout) {
          showOptions(Lang.getString(R.string.Tgx101AccountsLogOutAsk, account.getName()), new int[] {R.id.btn_logout, R.id.btn_cancel},
            new String[] {Lang.getString(R.string.LogOut), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, null, (v2, id2) -> {
              if (id2 == R.id.btn_logout) {
                org.thunderdog.challegram.Tgx101Diag.mark("settings: log out of account " + account.id);
                account.tdlib().signOut();
                runOnUiThreadOptional(this::tgx101BindAccounts);
              }
              return true;
            });
        }
        return true;
      });
  }

  // TGx101 (user 2026-10-26 «как лучше выделить, чтобы без серых полос» — variant А): the groups are rounded cards on the
  // plain background, 12 dp from the sides, no shadows between them
  private static final float TGX101_CARD_RADIUS = 14f;

  private static void tgx101MakeCards (List<ListItem> items) {
    for (int i = items.size() - 1; i >= 0; i--) {
      int type = items.get(i).getViewType();
      if (type == ListItem.TYPE_SHADOW_TOP) {
        items.remove(i);
      } else if (type == ListItem.TYPE_SHADOW_BOTTOM) {
        items.set(i, new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
      }
    }
  }

  private static boolean tgx101InCard (int type) {
    switch (type) {
      case ListItem.TYPE_EMPTY_OFFSET:
      case ListItem.TYPE_EMPTY_OFFSET_SMALL:
      case ListItem.TYPE_CUSTOM_SINGLE:
      case ListItem.TYPE_BUILD_NO:
      case ListItem.TYPE_DESCRIPTION:
      case ListItem.TYPE_HEADER:
      case ListItem.TYPE_SHADOW_TOP:
      case ListItem.TYPE_SHADOW_BOTTOM:
        return false;
    }
    return true;
  }

  private int tgx101TypeAt (int position) {
    List<ListItem> items = adapter.getItems();
    return position >= 0 && position < items.size() ? items.get(position).getViewType() : ListItem.TYPE_EMPTY_OFFSET_SMALL;
  }

  private void tgx101RoundGroups () {
    int side = Screen.dp(12f);
    contentView.setPadding(side, 0, side, 0);
    contentView.setClipToPadding(false);
    org.thunderdog.challegram.support.ViewSupport.setThemedBackground(contentView, ColorId.background, this);
    final android.graphics.Path corner = new android.graphics.Path();
    final android.graphics.RectF oval = new android.graphics.RectF();
    contentView.addItemDecoration(new RecyclerView.ItemDecoration() {
      @Override
      public void getItemOffsets (@androidx.annotation.NonNull android.graphics.Rect outRect, @androidx.annotation.NonNull View view, @androidx.annotation.NonNull RecyclerView parent, @androidx.annotation.NonNull RecyclerView.State state) {
        int pos = parent.getChildAdapterPosition(view);
        if (pos != RecyclerView.NO_POSITION && tgx101InCard(tgx101TypeAt(pos)) && !tgx101InCard(tgx101TypeAt(pos - 1))) {
          outRect.top = Screen.dp(6f); // a gap above each card
        }
      }

      @Override
      public void onDrawOver (@androidx.annotation.NonNull android.graphics.Canvas c, @androidx.annotation.NonNull RecyclerView parent, @androidx.annotation.NonNull RecyclerView.State state) {
        float r = Screen.dp(TGX101_CARD_RADIUS);
        android.graphics.Paint paint = org.thunderdog.challegram.tool.Paints.fillingPaint(Theme.backgroundColor());
        for (int i = 0; i < parent.getChildCount(); i++) {
          View v = parent.getChildAt(i);
          int pos = parent.getChildAdapterPosition(v);
          if (pos == RecyclerView.NO_POSITION || !tgx101InCard(tgx101TypeAt(pos))) continue;
          float l = v.getLeft(), rt = v.getRight(), t = v.getTop() + v.getTranslationY(), b = v.getBottom() + v.getTranslationY();
          if (!tgx101InCard(tgx101TypeAt(pos - 1))) {
            tgx101Corner(c, corner, oval, l, t, r, 180f, paint);
            tgx101Corner(c, corner, oval, rt - r * 2, t, r, 270f, paint);
          }
          if (!tgx101InCard(tgx101TypeAt(pos + 1))) {
            tgx101Corner(c, corner, oval, l, b - r * 2, r, 90f, paint);
            tgx101Corner(c, corner, oval, rt - r * 2, b - r * 2, r, 0f, paint);
          }
        }
      }
    });
  }

  /** covers one corner of the 2r box at (x, y) outside its quarter circle; {@code start} — the quarter (0 = bottom right) */
  private static void tgx101Corner (android.graphics.Canvas c, android.graphics.Path path, android.graphics.RectF oval, float x, float y, float r, float start, android.graphics.Paint paint) {
    oval.set(x, y, x + r * 2, y + r * 2);
    float cx = start == 0f || start == 270f ? x + r * 2 : x, cy = start == 0f || start == 90f ? y + r * 2 : y;
    path.reset();
    path.moveTo(cx, cy);
    path.arcTo(oval, start, 90f);
    path.close();
    c.drawPath(path, paint);
  }

  /** (mockup Н1) the coloured square behind each row's icon; 0 — a plain grey icon */
  private static int tgx101SquareColor (int id) {
    if (id == R.id.btn_tgx101Settings) return 0xff03a1fc; // (user 2026-10-26: X4 feather, #03a1fc)
    if (id == R.id.btn_tgx101Stars) return 0xfff5a623;
    if (id == R.id.btn_tgx101Premium) return 0xffb760e6;
    if (id == R.id.btn_notificationSettings) return 0xffe0533d;
    if (id == R.id.btn_chatSettings) return 0xff43a047;
    if (id == R.id.btn_privacySettings) return 0xff7a8794;
    if (id == R.id.btn_stickerSettingsAndEmoji) return 0xfff39c12;
    if (id == R.id.btn_themeSettings) return 0xff3a8bd0;
    if (id == R.id.btn_tweakSettings) return 0xffef6c00;
    if (id == R.id.btn_chatFolders) return 0xff00acc1;
    if (id == R.id.btn_devices) return 0xff5c6bc0;
    if (id == R.id.btn_languageSettings) return 0xff26a69a;
    if (id == R.id.btn_help) return 0xff3a8bd0;
    if (id == R.id.btn_faq) return 0xff00acc1;
    if (id == R.id.btn_privacyPolicy) return 0xff7a8794;
    if (id == R.id.btn_tgx101UpdateNow) return 0xff43a047;
    if (id == R.id.btn_tgx101CheckUpdates) return 0xff5c6bc0;
    if (id == R.id.btn_sourceCode) return 0xff455a64;
    if (id == R.id.btn_tgx101Channel) return 0xff2aa3e0;
    if (id == R.id.btn_sourceCodeChanges) return 0xff607d8b;
    return 0;
  }

  @Override
  public void onTgx101UpdateStateChanged () {
    UI.post(() -> {
      if (adapter != null && !isDestroyed()) adapter.updateValuedSettingById(R.id.btn_tgx101UpdateNow);
    });
  }

  @Override
  public void destroy () {
    super.destroy();
    org.thunderdog.challegram.service.Tgx101Updates.removeListener(this);
    tdlib.cache().removeMyUserListener(this);
    setMyUserId(0);
    tdlib.listeners().unsubscribeFromConnectivityUpdates(this);
    tdlib.listeners().unsubscribeFromStickerUpdates(this);
    tdlib.listeners().unsubscribeFromSessionUpdates(this);
    tdlib.listeners().removeOptionListener(this);
    TGLegacyManager.instance().removeEmojiListener(adapter);
    TdlibManager.instance().global().removeTokenStateListener(this);
    TdlibManager.instance().global().removeCallProblemsListener(this);
    headerCell.performDestroy();
  }

  private void updateHeader () {
    TdApi.User user = tdlib.myUser();
    if (headerCell != null) {
      long chatId = user != null ? ChatId.fromUserId(user.id) : 0;
      headerCell.getAvatarReceiver().requestUser(tdlib, tdlib.myUserId(), AvatarReceiver.Options.FULL_SIZE);
      headerCell.setText(user != null ? TD.getUserName(user) : Lang.getString(R.string.LoadingUser), getSubtext());
      headerCell.setEmojiStatus(user);
      headerCell.setAllowTitleClick(chatId);
      headerCell.invalidate();
    }
  }

  private String getSubtext () {
    if (tdlib.isConnected()) {
      return Lang.lowercase(Lang.getString(tdlib.myUser() != null ? R.string.status_Online : R.string.network_Connecting));
    } else {
      return Lang.lowercase(tdlib.connectionStateText());
    }
  }

  // Callbacks

  private long myUserId;

  private void setMyUserId (long myUserId) {
    long oldMyUserId = this.myUserId;
    if (oldMyUserId != myUserId) {
      this.myUserId = myUserId;
      if (oldMyUserId != 0) {
        tdlib.cache().removeUserDataListener(oldMyUserId, this);
      }
      if (myUserId != 0) {
        tdlib.cache().addUserDataListener(myUserId, this);
      }
    }
  }

  @Override
  public void onUserFullUpdated (long userId, TdApi.UserFullInfo userFull) {
    runOnUiThreadOptional(() -> {
      if (myUserId == userId) {
        processUserFull(userFull);
      }
    });
  }

  @Override
  public void onMyUserUpdated (final TdApi.User myUser) {
    if (myUser == null) { // Ignoring log-out update
      return;
    }
    runOnUiThreadOptional(() -> {
      setMyUserId(myUser.id);
      updateHeader();
      tgx101BindCard();
      if (setUsername(myUser)) {
        adapter.updateValuedSettingById(R.id.btn_username);
      }
      if (setPhoneNumber(myUser)) {
        adapter.updateValuedSettingById(R.id.btn_phone);
        adapter.updateValuedSettingById(R.id.btn_changePhoneNumber);
      }
    });
  }

  @Override
  public void onMyUserBioUpdated (@Nullable TdApi.FormattedText newBio) {
    setBio(newBio);
  }

  private @Nullable TdApi.Usernames myUsernames;
  private String myPhone, originalPhoneNumber;
  private @Nullable TdApi.FormattedText about;

  private void initMyUser () {
    TdApi.User user = tdlib.myUser();
    setUsername(user);
    setPhoneNumber(user);
  }

  private boolean setUsername (@Nullable TdApi.User myUser) {
    TdApi.Usernames usernames = myUser != null ? myUser.usernames : null;
    if (myUser != null && usernames == null) {
      usernames = new TdApi.Usernames(new String[0], new String[0], "", new String[0], "");
    }
    if ((myUsernames == null && usernames != null) || (myUsernames != null && !Td.equalsTo(myUsernames, usernames))) {
      this.myUsernames = usernames;
      return true;
    }
    return false;
  }

  private boolean setPhoneNumber (@Nullable TdApi.User user) {
    String displayPhoneNumber;
    if (user != null) {
      displayPhoneNumber = originalPhoneNumber = Strings.formatPhone(user.phoneNumber);
      if (Settings.instance().needHidePhoneNumber()) {
        displayPhoneNumber = Strings.replaceNumbers(displayPhoneNumber);
      }
    } else {
      displayPhoneNumber = Lang.getString(R.string.LoadingPhone);
      originalPhoneNumber = null;
    }
    if (!StringUtils.equalsOrBothEmpty(myPhone, displayPhoneNumber)) {
      this.myPhone = displayPhoneNumber;
      return true;
    }
    return false;
  }

  @Override
  public void onConnectionDisplayStatusChanged () {
    runOnUiThreadOptional(() -> {
      if (headerCell != null) {
        headerCell.setSubtitle(getSubtext());
      }
    });
  }

  @Override
  public void performComplexPhotoOpen () {
    TdApi.User user = tdlib.myUser();
    if (user != null) {
      changeProfilePhoto();
    }
  }

  @Override
  public void onSendVideo (ImageGalleryFile file, boolean isFirst) { }

  @Override
  public void onSendPhoto (ImageGalleryFile file, boolean isFirst) {
    
  }

  private void openInstallerPage (@Nullable AppInstallationUtil.DownloadUrl downloadUrl) {
    String url = downloadUrl != null ? downloadUrl.url : BuildConfig.DOWNLOAD_URL;
    tdlib.ui().openUrl(this, url, new TdlibUi.UrlOpenParameters().disableInstantView());
  }

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({
    SourceCodeType.TELEGRAM_X,
    SourceCodeType.TDLIB,
    SourceCodeType.TGCALLS,
    SourceCodeType.WEBRTC,
    SourceCodeType.FFMPEG,
    SourceCodeType.WEBP,
    SourceCodeType.OPENSSL
  })
  private @interface SourceCodeType {
    int TELEGRAM_X = 0, TDLIB = 1, TGCALLS = 2, WEBRTC = 3, FFMPEG = 4, WEBP = 5, OPENSSL = 6;
  }

  private void viewSourceCode (@SourceCodeType int sourceCodeType) {
    String url;
    switch (sourceCodeType) {
      case SourceCodeType.TELEGRAM_X: {
        AppBuildInfo appBuildInfo = Settings.instance().getCurrentBuildInformation();
        url = appBuildInfo.commitUrl();
        break;
      }
      case SourceCodeType.TDLIB: {
        String tdlibCommitHash = Td.tdlibCommitHashFull().replaceAll("-.*", ""); // TGx101: ours has a mark after it (layer 239)
        url = AppBuildInfo.tdlibCommitUrl(tdlibCommitHash);
        break;
      }
      case SourceCodeType.TGCALLS:
        url = BuildConfig.TGCALLS_COMMIT_URL;
        break;
      case SourceCodeType.WEBRTC:
        url = BuildConfig.WEBRTC_COMMIT_URL;
        break;
      case SourceCodeType.FFMPEG:
        url = BuildConfig.FFMPEG_COMMIT_URL;
        break;
      case SourceCodeType.WEBP:
        url = BuildConfig.WEBP_COMMIT_URL;
        break;
      case SourceCodeType.OPENSSL:
        url = BuildConfig.OPENSSL_COMMIT_URL;
        break;
      default:
        throw new IllegalArgumentException(Integer.toString(sourceCodeType));
    }
    if (!StringUtils.isEmpty(url)) {
      tdlib.ui().openUrl(this,
        url,
        new TdlibUi.UrlOpenParameters().disableInstantView()
      );
    }
  }

  private static final String[] TGX101_COLOR_EMOJI = {"🔴", "🟠", "🟣", "🟢", "🩵", "🔵", "🩷"};
  private static final int[] TGX101_COLOR_NAMES = {R.string.Tgx101ColorRed, R.string.Tgx101ColorOrange, R.string.Tgx101ColorViolet, R.string.Tgx101ColorGreen, R.string.Tgx101ColorCyan, R.string.Tgx101ColorBlue, R.string.Tgx101ColorPink};

  /** «🔵 Blue» — the name colour as a row value (also on the account screen) */
  static String tgx101NameColorValue (@Nullable TdApi.User me) {
    int id = me != null ? me.accentColorId : -1;
    return id >= 0 && id < TGX101_COLOR_NAMES.length ? TGX101_COLOR_EMOJI[id] + " " + Lang.getString(TGX101_COLOR_NAMES[id]) : Lang.getString(R.string.Tgx101NameColorOther);
  }

  static String tgx101NameColorName (@Nullable TdApi.User me) {
    int id = me != null ? me.accentColorId : -1;
    return id >= 0 && id < TGX101_COLOR_NAMES.length ? Lang.getString(TGX101_COLOR_NAMES[id]) : Lang.getString(R.string.Tgx101NameColorOther);
  }

  /** TGx101 (approved mockup «Цвет и узор», user 2026-12-05): the name's and the profile's colour and pattern */
  static void tgx101PickNameColor (ViewController<?> c, Runnable after) {
    Tgx101AppearanceController screen = new Tgx101AppearanceController(c.context(), c.tdlib());
    screen.setArguments(after);
    c.navigateTo(screen);
  }


  @Override
  public void onClick (View v) {
    cancelSupportOpen();
    if (tdlib.ui().handleProfileClick(this, v, v.getId(), tdlib.myUser(), true)) {
      return;
    }
    final int viewId = v.getId();
    if (viewId == R.id.btn_tgx101NameColor) {
      tgx101PickNameColor(this, () -> adapter.updateValuedSettingById(R.id.btn_tgx101NameColor));
      return;
    }
    if (viewId == R.id.btn_bio) {
      EditBioController c = new EditBioController(context, tdlib);
      c.setArguments(new EditBioController.Arguments(about != null ? about.text : "", 0));
      navigateTo(c);
    } else if (viewId == R.id.btn_birthdate) {
      tdlib.ui().openBirthdateEditor(this, v, TdlibUi.BirthdateOpenOrigin.PROFILE);
    } else if (viewId == R.id.btn_peer_id) {
      long selfId = tdlib.myUserId(true);
      if (selfId == 0) return;

      showOptions(Long.toString(selfId), new int[]{R.id.btn_peer_id_copy}, new String[]{Lang.getString(R.string.Copy)}, null, new int[]{R.drawable.baseline_content_copy_24}, (itemView, id) -> {
        if (id == R.id.btn_peer_id_copy) {
          UI.copyText(Long.toString(selfId), R.string.CopiedMyUserId);
        }
        return true;
      });
    } else if (viewId == R.id.btn_languageSettings) {
      navigateTo(new SettingsLanguageController(context, tdlib));
    } else if (viewId == R.id.btn_notificationSettings) {
      navigateTo(new SettingsNotificationController(context, tdlib));
    } else if (viewId == R.id.btn_callSettings) {
      tdlib.ui().openCallSettings(this);
    } else if (viewId == R.id.btn_devices) {
      navigateTo(new SettingsSessionsController(context, tdlib));
    } else if (viewId == R.id.btn_addAccount) {
      tdlib.ui().addAccount(context, true, false);
    } else if (viewId == R.id.btn_tgx101UpdateNow) {
      int st = org.thunderdog.challegram.service.Tgx101Updates.state();
      if (st == org.thunderdog.challegram.service.Tgx101Updates.STATE_READY) {
        org.thunderdog.challegram.service.Tgx101Updates.install(context());
      } else if (st == org.thunderdog.challegram.service.Tgx101Updates.STATE_AVAILABLE) {
        org.thunderdog.challegram.service.Tgx101Updates.onRowClick(this);
      } else if (st == org.thunderdog.challegram.service.Tgx101Updates.STATE_NONE) {
        org.thunderdog.challegram.service.Tgx101Updates.checkNow(context());
      }
    } else if (viewId == R.id.btn_tgx101CheckUpdates) {
      org.thunderdog.challegram.service.Tgx101Updates.setEnabled(context(), adapter.toggleView(v));
    } else if (viewId == R.id.btn_checkUpdates) {
      openInstallerPage(((AppInstallationUtil.DownloadUrl) ((ListItem) v.getTag()).getData()));
    } else if (viewId == R.id.btn_subscribeToBeta) {
      tdlib.ui().subscribeToBeta(this);
    } else if (viewId == R.id.btn_sourceCodeChanges) {// TODO provide an ability to view changes in PRs if they are present in both builds
      AppBuildInfo appBuildInfo = Settings.instance().getCurrentBuildInformation();
      tdlib.ui().openUrl(this, appBuildInfo.changesUrlFrom(previousBuildInfo), new TdlibUi.UrlOpenParameters().disableInstantView());
    } else if (viewId == R.id.btn_tdlib) {
      viewSourceCode(SourceCodeType.TDLIB);
    } else if (viewId == R.id.btn_tgx101Support) {
      navigateTo(new Tgx101SupportController(context, tdlib));
    } else if (viewId == R.id.btn_tgx101Channel) {
      tdlib.ui().openUrl(this, "https://t.me/plumagram", new TdlibUi.UrlOpenParameters());
    } else if (viewId == R.id.btn_sourceCode) {
      AppBuildInfo appBuildInfo = Settings.instance().getCurrentBuildInformation();
      PullRequest specificPullRequest = (PullRequest) ((ListItem) v.getTag()).getData();
      if (specificPullRequest != null) {
        tdlib.ui().openUrl(this, specificPullRequest.getCommitUrl(), new TdlibUi.UrlOpenParameters().disableInstantView());
      } else if (!appBuildInfo.getPullRequests().isEmpty() || appBuildInfo.getTdlibCommitFull() != null) {
        Options.Builder b = new Options.Builder();
        SpannableStringBuilder hint = new SpannableStringBuilder(Lang.getMarkdownString(this, R.string.OpenSourceGuide));
        if (!appBuildInfo.getPullRequests().isEmpty()) {
          hint.append("\n\n");
          hint.append(Lang.pluralBold(R.string.PullRequestsInfo, appBuildInfo.getPullRequests().size()));
        }
        b.info(hint);
        b.item(new OptionItem(R.id.btn_sourceCode, Lang.getCharSequence(R.string.format_commit, BuildConfig.PROJECT_NAME, appBuildInfo.getCommit()), OptionColor.NORMAL, R.drawable.baseline_plumagram_24));
        // TGx101: the Telegram X version the fork is built on
        b.item(new OptionItem(R.id.btn_tgx101BaseSource, Lang.getCharSequence(R.string.format_commit, "Telegram X", "9291ce1"), OptionColor.NORMAL, R.drawable.baseline_logo_telegram_24));
        if (appBuildInfo.getTdlibCommitFull() != null) {
          b.item(new OptionItem(R.id.btn_tdlib, Lang.getCharSequence(R.string.format_commit, "TDLib " + Td.tdlibVersion(), Td.tdlibCommitHash()), OptionColor.NORMAL, R.drawable.baseline_tdlib_24));
        }
        b.item(new OptionItem(R.id.btn_openssl, Lang.getCharSequence(R.string.format_commit, "OpenSSL " + BuildConfig.OPENSSL_VERSION_FULL, BuildConfig.OPENSSL_COMMIT), OptionColor.NORMAL, R.drawable.baseline_lock_24));
        b.item(new OptionItem(R.id.btn_tgcalls, Lang.getCharSequence(R.string.format_commit, "tgcalls", BuildConfig.TGCALLS_COMMIT), OptionColor.NORMAL, R.drawable.baseline_phone_in_talk_24));
        b.item(new OptionItem(R.id.btn_webrtc, Lang.getCharSequence(R.string.format_commit, "WebRTC", BuildConfig.WEBRTC_COMMIT), OptionColor.NORMAL, R.drawable.baseline_webrtc_24));
        b.item(new OptionItem(R.id.btn_ffmpeg, Lang.getCharSequence(R.string.format_commit, "FFmpeg", BuildConfig.FFMPEG_COMMIT), OptionColor.NORMAL, R.drawable.baseline_ffmpeg_24));
        if (BuildConfig.WEBP_ENABLED && N.hasBuiltInWebpSupport()) {
          b.item(new OptionItem(R.id.btn_webp, Lang.getCharSequence(R.string.format_commit, "WebP", BuildConfig.WEBP_COMMIT), OptionColor.NORMAL, R.drawable.dotvhs_baseline_webp_24));
        }
        int i = 0;
        for (PullRequest pullRequest : appBuildInfo.getPullRequests()) {
          b.item(new OptionItem(i++, Lang.getString(R.string.format_commit, Lang.getString(R.string.PullRequestCommit, pullRequest.getId()), pullRequest.getCommit()), OptionColor.NORMAL, R.drawable.templarian_baseline_source_merge_24));
        }
        showOptions(b.build(), (view, id) -> {
          if (id == R.id.btn_sourceCode) {
            viewSourceCode(SourceCodeType.TELEGRAM_X);
          } else if (id == R.id.btn_tgx101BaseSource) {
            tdlib.ui().openUrl(this, BuildConfig.TGX101_BASE_URL, new TdlibUi.UrlOpenParameters().disableInstantView());
          } else if (id == R.id.btn_tdlib) {
            viewSourceCode(SourceCodeType.TDLIB);
          } else if (id == R.id.btn_openssl) {
            viewSourceCode(SourceCodeType.OPENSSL);
          } else if (id == R.id.btn_webrtc) {
            viewSourceCode(SourceCodeType.WEBRTC);
          } else if (id == R.id.btn_ffmpeg) {
            viewSourceCode(SourceCodeType.FFMPEG);
          } else if (id == R.id.btn_webp) {
            viewSourceCode(SourceCodeType.WEBP);
          } else if (id == R.id.btn_tgcalls) {
            viewSourceCode(SourceCodeType.TGCALLS);
          } else if (id >= 0 && id < appBuildInfo.getPullRequests().size()) {
            PullRequest pullRequest = appBuildInfo.getPullRequests().get(id);
            tdlib.ui().openUrl(this, pullRequest.getCommitUrl(), new TdlibUi.UrlOpenParameters().disableInstantView());
          }
          return true;
        });
      }
    } else if (viewId == R.id.btn_copyDebug) {
      copyReportDetails();
    } else if (viewId == R.id.btn_themeSettings) {
      navigateTo(new SettingsThemeController(context, tdlib));
    } else if (viewId == R.id.btn_tweakSettings) {
      SettingsThemeController c = new SettingsThemeController(context, tdlib);
      c.setArguments(new SettingsThemeController.Args(SettingsThemeController.MODE_INTERFACE_OPTIONS));
      navigateTo(c);
    } else if (viewId == R.id.btn_tgx101Premium) {
      navigateTo(new Tgx101PremiumController(context, tdlib));
    } else if (viewId == R.id.btn_tgx101Stars) {
      navigateTo(new Tgx101StarsController(context, tdlib));
    } else if (viewId == R.id.btn_tgx101Settings) {
      SettingsDataController c = new SettingsDataController(context, tdlib);
      c.setArguments(new SettingsDataController.Args(SettingsDataController.MODE_TGX101));
      navigateTo(c);
    } else if (viewId == R.id.btn_chatSettings) {
      navigateTo(new SettingsDataController(context, tdlib));
    } else if (viewId == R.id.btn_privacySettings) {
      navigateTo(new SettingsPrivacyController(context, tdlib));
    } else if (viewId == R.id.btn_help) {
      supportOpen = tdlib.ui().openSupport(this);
    } else if (viewId == R.id.btn_stickerSettingsAndEmoji) {
      SettingsStickersAndEmojiController c = new SettingsStickersAndEmojiController(context, tdlib);
      c.setArguments(this);
      navigateTo(c);
    } else if (viewId == R.id.btn_chatFolders) {
      navigateTo(new SettingsFoldersController(context, tdlib));
    } else if (viewId == R.id.btn_faq) {
      tdlib.ui().openFaq(this);
    } else if (viewId == R.id.btn_privacyPolicy) {
      tdlib.ui().openPrivacyPolicy(this);
    } else if (viewId == R.id.btn_suggestion) {
      ListItem listItem = (ListItem) v.getTag();
      showSuggestionPopup(v, (TdApi.SuggestedAction) listItem.getData());
    } else if (viewId == R.id.btn_build) {
      if (Settings.instance().hasLogsEnabled()) {
        showBuildOptions(true);
      } else {
        tdlib.getTesterLevel(testerLevel -> runOnUiThreadOptional(() ->
          showBuildOptions(testerLevel >= Tdlib.TesterLevel.TESTER)
        ));
      }
    }
  }

  public void showSuggestionPopup (View suggestionView, TdApi.SuggestedAction suggestedAction) {
    if (!Tdlib.isSettingSuggestion(suggestedAction)) {
      return;
    }
    CharSequence info = null;
    IntList ids = new IntList(3);
    StringList titles = new StringList(3);
    IntList colors = new IntList(3);
    IntList icons = new IntList(3);

    switch (suggestedAction.getConstructor()) {
      case TdApi.SuggestedActionCheckPhoneNumber.CONSTRUCTOR: {
        info = Lang.getString(R.string.ReminderCheckPhoneNumberDescription);

        ids.append(R.id.btn_changePhoneNumber);
        titles.append(R.string.ReminderActionChangePhoneNumber);
        colors.append(OptionColor.NORMAL);
        icons.append(R.drawable.baseline_edit_24);

        ids.append(R.id.btn_cancel);
        titles.append(Lang.getString(R.string.ReminderCheckPhoneNumberHide, originalPhoneNumber));
        colors.append(OptionColor.NORMAL);
        icons.append(R.drawable.baseline_check_24);

        ids.append(R.id.btn_info);
        titles.append(R.string.ReminderActionLearnMore);
        colors.append(OptionColor.NORMAL);
        icons.append(R.drawable.baseline_info_24);

        break;
      }
      case TdApi.SuggestedActionCheckPassword.CONSTRUCTOR: {
        info = Lang.getString(R.string.ReminderCheckTfaPasswordDescription);

        ids.append(R.id.btn_2fa);
        titles.append(R.string.ReminderActionVerifyPassword);
        colors.append(OptionColor.BLUE);
        icons.append(R.drawable.mrgrigri_baseline_textbox_password_24);

        ids.append(R.id.btn_cancel);
        titles.append(R.string.ReminderCheckTfaPasswordHide);
        colors.append(OptionColor.NORMAL);
        icons.append(R.drawable.baseline_cancel_24);

        break;
      }
      case TdApi.SuggestedActionSetBirthdate.CONSTRUCTOR: {
        tdlib.ui().openBirthdateEditor(this, suggestionView, TdlibUi.BirthdateOpenOrigin.SUGGESTED_ACTION);
        return;
      }
      case TdApi.SuggestedActionSetLoginEmailAddress.CONSTRUCTOR: {
        tdlib.ui().editLoginEmail(this);
        return;
      }
      case TdApi.SuggestedActionAddLoginPasskey.CONSTRUCTOR: {
        info = Lang.getString(R.string.ReminderAddPasskeyDescription);

        ids.append(R.id.btn_addPasskey);
        titles.append(R.string.PasskeyAdd);
        colors.append(OptionColor.BLUE);
        icons.append(R.drawable.baseline_vpn_key_24);

        ids.append(R.id.btn_cancel);
        titles.append(R.string.ReminderAddPasskeyHide);
        colors.append(OptionColor.NORMAL);
        icons.append(R.drawable.baseline_cancel_24);

        break;
      }
      default: {
        Td.assertSuggestedAction_17e8d183();
        throw Td.unsupported(suggestedAction);
      }
    }

    showOptions(info, ids.get(), titles.get(), colors.get(), icons.get(), (view, id) -> {
      if (id == R.id.btn_changePhoneNumber) {
        navigateTo(new SettingsPhoneController(context, tdlib));
      } else if (id == R.id.btn_2fa) {
        tdlib.client().send(new TdApi.GetPasswordState(), result -> {
          if (result.getConstructor() == TdApi.PasswordState.CONSTRUCTOR) {
            runOnUiThreadOptional(() -> {
              PasswordController controller = new PasswordController(context, tdlib);
              controller.setArguments(new PasswordController.Args(PasswordController.MODE_CONFIRM, (TdApi.PasswordState) result).setSuccessListener((pwd) -> {
                dismissSuggestion(suggestedAction);
              }));
              navigateTo(controller);
            });
          } else {
            UI.showError(result);
          }
        });
      } else if (id == R.id.btn_addPasskey) {
        SettingsPasskeysController controller = new SettingsPasskeysController(context, tdlib);
        controller.setArguments(new SettingsPasskeysController.Args(true, null, null));
        navigateTo(controller);
      } else if (id == R.id.btn_info) {
        tdlib.ui().openUrl(this, Lang.getStringSecure(R.string.url_faqPhoneNumber), new TdlibUi.UrlOpenParameters().forceInstantView());
      } else if (id == R.id.btn_cancel) {
        dismissSuggestion(suggestedAction);
      }

      return true;
    });
  }

  private void addSuggestionToList (TdApi.SuggestedAction suggestedAction) {
    if (!Tdlib.isSettingSuggestion(suggestedAction))
      return;
    int index = adapter.indexOfViewByIdReverse(R.id.btn_suggestion);
    if (index != -1) {
      // add separator & item
      adapter.addItems(index + 1,
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        newSuggestionItem(suggestedAction)
      );
    } else {
      index = adapter.indexOfViewById(R.id.btn_bio);
      adapter.addItems(index + 2,
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        newSuggestionItem(suggestedAction),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM)
      );
    }
  }

  private void removeSuggestionFromList (TdApi.SuggestedAction suggestedAction) {
    if (!Tdlib.isSettingSuggestion(suggestedAction))
      return;

    int removalIndex = adapter.indexOfViewByLongId(suggestedAction.getConstructor());
    if (removalIndex == -1)
      return;
    ListItem previousItem = adapter.getItem(removalIndex - 1);
    ListItem nextItem = adapter.getItem(removalIndex + 1);
    if (nextItem == null || previousItem == null)
      return;
    int previousViewType = previousItem.getViewType();
    int nextViewType = nextItem.getViewType();

    switch (nextViewType) {
      case ListItem.TYPE_SHADOW_BOTTOM: {
        if (previousViewType == ListItem.TYPE_SHADOW_TOP) {
          adapter.removeRange(removalIndex - 1, 3);
        } else if (previousViewType == ListItem.TYPE_SEPARATOR) {
          adapter.removeRange(removalIndex - 1, 2);
        }
        break;
      }

      case ListItem.TYPE_SEPARATOR: {
        adapter.removeRange(removalIndex, 2);
        break;
      }
    }
  }

  private void dismissSuggestion (TdApi.SuggestedAction suggestedAction) {
    tdlib.send(new TdApi.HideSuggestedAction(suggestedAction), tdlib.typedOkHandler());
  }

  private void showBuildOptions (boolean allowDebug) {
    final int size = allowDebug ? 3 : 2;
    IntList ids = new IntList(size);
    IntList icons = new IntList(size);
    IntList colors = new IntList(size);
    StringList strings = new StringList(size);

    ids.append(R.id.btn_copyText);
    strings.append(R.string.CopyVersion);
    icons.append(R.drawable.baseline_content_copy_24);
    colors.append(OptionColor.NORMAL);

    if (!Config.SHOW_COPY_REPORT_DETAILS_IN_SETTINGS) {
      ids.append(R.id.btn_copyDebug);
      strings.append(R.string.CopyReportData);
      icons.append(R.drawable.baseline_bug_report_24);
      colors.append(OptionColor.NORMAL);
    }

    boolean notificationError = tdlib.context().getTokenState() == TdlibManager.TokenState.ERROR && !Settings.instance().getNewSetting(Settings.SETTING_FLAG_KEEP_ALIVE_CONNECTION);
    if (allowDebug || notificationError) {
      ids.append(R.id.btn_pushService);
      strings.append(R.string.PushServices);
      icons.append(notificationError ? R.drawable.baseline_sync_problem_24 : R.drawable.baseline_sync_24);
      colors.append(notificationError ? OptionColor.RED : OptionColor.NORMAL);
    }

    if (allowDebug) {
      ids.append(R.id.btn_tdlib);
      strings.append(R.string.TdlibLogs);
      icons.append(R.drawable.baseline_build_24);
      colors.append(OptionColor.NORMAL);

      ids.append(R.id.btn_build);
      strings.append(R.string.AppLogs);
      icons.append(R.drawable.baseline_build_24);
      colors.append(OptionColor.NORMAL);
      
      ids.append(R.id.btn_experiment);
      strings.append(R.string.ExperimentalSettings);
      icons.append(R.drawable.templarian_baseline_flask_24);
      colors.append(OptionColor.NORMAL);
    }

    SpannableStringBuilder b = new SpannableStringBuilder();
    b.append(Lang.getMarkdownStringSecure(this, R.string.AppSignature, U.getVersionName()));

    showOptions(b, ids.get(), strings.get(), colors.get(), icons.get(), (itemView, id) -> {
      if (id == R.id.btn_copyText) {
        UI.copyText(Lang.getAppBuildAndVersion(tdlib), R.string.CopiedText);
      } else if (id == R.id.btn_copyDebug) {
        copyReportDetails();
      } else if (id == R.id.btn_pushService) {
        SettingsBugController c = new SettingsBugController(context, tdlib);
        c.setArguments(new SettingsBugController.Args(SettingsBugController.Section.PUSH));
        navigateTo(c);
      } else if (id == R.id.btn_build) {
        navigateTo(new SettingsBugController(context, tdlib));
      } else if (id == R.id.btn_tdlib || id == R.id.btn_experiment) {
        boolean isTdlib = id == R.id.btn_tdlib;
        tdlib.getTesterLevel(level -> runOnUiThreadOptional(() -> {
          if (isTdlib) {
            openTdlibLogs(level, null);
          } else {
            openExperimentalSettings(level);
          }
        }));
      }
      return true;
    });
  }

  private void copyReportDetails () {
    String details = U.getUsefulMetadata(tdlib);
    UI.copyText(TD.toExpandableQuoteCopyText(details), R.string.CopiedText);
  }

  @Override
  public void onInstalledStickerSetsUpdated (long[] stickerSetIds, TdApi.StickerType stickerType) {
    if (stickerType.getConstructor() == TdApi.StickerTypeRegular.CONSTRUCTOR || stickerType.getConstructor() == TdApi.StickerTypeCustomEmoji.CONSTRUCTOR) {
      runOnUiThreadOptional(() -> {
        stickerSetsPreloader.reloadStickersIfEqualTypes(stickerType);
        emojiPacksPreloader.reloadStickersIfEqualTypes(stickerType);
      });
    }
  }

  // Stickers preloading

  public interface StickerSetLoadListener {
    void onStickerSetsLoaded (ArrayList<TGStickerSetInfo> stickerSets, TdApi.StickerType type);
  }


  private final StickerSetsPreloader stickerSetsPreloader = new StickerSetsPreloader(this, new TdApi.StickerTypeRegular());
  private final StickerSetsPreloader emojiPacksPreloader = new StickerSetsPreloader(this, new TdApi.StickerTypeCustomEmoji());

  public void addStickerSetListener (boolean isEmoji, StickerSetLoadListener listener) {
    (isEmoji ? emojiPacksPreloader : stickerSetsPreloader).addStickerSetListener(listener);
  }

  public void removeStickerSetListener (boolean isEmoji, StickerSetLoadListener listener) {
    (isEmoji ? emojiPacksPreloader : stickerSetsPreloader).removeStickerSetListener(listener);
  }

  public @Nullable ArrayList<TGStickerSetInfo> getStickerSets (boolean isEmoji) {
    return (isEmoji ? emojiPacksPreloader : stickerSetsPreloader).getStickerSets();
  }

  public int getStickerSetsCount (boolean isEmoji) {
    ArrayList<TGStickerSetInfo> sets = getStickerSets(isEmoji);
    return sets != null ? sets.size() : -1;
  }

  private static class StickerSetsPreloader {
    private final ReferenceList<StickerSetLoadListener> listeners = new ReferenceList<>(false);

    private final ViewController<?> context;
    private final Tdlib tdlib;
    private final TdApi.StickerType type;

    private @Nullable ArrayList<TGStickerSetInfo> allStickerSets;
    private boolean hasPreloadedStickers;

    public StickerSetsPreloader (ViewController<?> context, TdApi.StickerType type) {
      this.context = context;
      this.tdlib = context.tdlib();
      this.type = type;
    }

    public @Nullable ArrayList<TGStickerSetInfo> getStickerSets () {
      return allStickerSets;
    }

    public void reloadStickersIfEqualTypes (TdApi.StickerType type) {
      if (this.type.getConstructor() == type.getConstructor()) {
        allStickerSets = null;
        hasPreloadedStickers = false;
        preloadStickers();
      }
    }

    public void preloadStickers () {
      if (hasPreloadedStickers) {
        return;
      }
      hasPreloadedStickers = true;
      tdlib.client().send(new TdApi.GetInstalledStickerSets(type), object -> {
        if (!context.isDestroyed()) {
          switch (object.getConstructor()) {
            case TdApi.StickerSets.CONSTRUCTOR: {
              TdApi.StickerSetInfo[] stickerSets = ((TdApi.StickerSets) object).sets;
              final ArrayList<TGStickerSetInfo> parsedStickerSets = new ArrayList<>(stickerSets.length);
              for (TdApi.StickerSetInfo stickerSet : stickerSets) {
                parsedStickerSets.add(new TGStickerSetInfo(tdlib, stickerSet));
              }
              parsedStickerSets.trimToSize();
              context.runOnUiThreadOptional(() ->
                setStickerSets(parsedStickerSets)
              );
              break;
            }
            case TdApi.Error.CONSTRUCTOR: {
              UI.showError(object);
              break;
            }
          }
        }
      });
    }

    private void setStickerSets (@Nullable ArrayList<TGStickerSetInfo> stickerSets) {
      this.allStickerSets = stickerSets;
      for (StickerSetLoadListener listener : listeners) {
        listener.onStickerSetsLoaded(stickerSets, type);
      }
    }

    public void addStickerSetListener (StickerSetLoadListener listener) {
      this.listeners.add(listener);
    }

    public void removeStickerSetListener (StickerSetLoadListener listener) {
      this.listeners.remove(listener);
    }
  }
}
