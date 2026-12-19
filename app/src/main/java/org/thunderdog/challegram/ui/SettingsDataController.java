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

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Bundle;
import android.util.SparseIntArray;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.IdRes;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TGNetworkStats;
import org.thunderdog.challegram.data.TGStorageStatsFast;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.SettingsWrapBuilder;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.GlobalConnectionListener;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.voip.annotation.DataSavingOption;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.core.ArrayUtils;

public class SettingsDataController extends RecyclerViewController<SettingsDataController.Args> implements View.OnClickListener, ViewController.SettingsIntDelegate,
  GlobalConnectionListener, Client.ResultHandler, Settings.ProxyChangeListener {
  public static class Args {
    public int mode;
    public Object data;
    /** TGx101 (user 2026-10-05): MagiX split into sections; -1 — the list of sections */
    public int tgx101Section = -1;

    public Args setTgx101Section (int section) {
      this.tgx101Section = section;
      return this;
    }

    public Args (int mode) {
      this.mode = mode;
    }

    public Args setData (Object data) {
      this.data = data;
      return this;
    }
  }

  public SettingsDataController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public void setArguments (Args args) {
    super.setArguments(args);
    this.mode = args.mode;
    this.tgx101Section = args.tgx101Section;
    switch (mode) {
      case MODE_STATISTICS: {
        networkStats = (TGNetworkStats) args.data;
        break;
      }
    }
  }

  private int mode;
  private int tgx101Section = -1;

  private static final int MODE_NONE = 0;
  private static final int MODE_STATISTICS = 1;
  /** TGx101: all of the mod's own settings, opened from the main settings list. */
  public static final int MODE_TGX101 = 2;

  @Override
  public int getId () {
    return R.id.controller_chatSettings;
  }

  @Override
  protected int getMenuId () {
    return mode == MODE_TGX101 && tgx101Section == -1 ? R.id.menu_search : 0; // MagiX: the settings search
  }

  @Override
  public void fillMenuItems (int id, org.thunderdog.challegram.navigation.HeaderView header, android.widget.LinearLayout menu) {
    if (id == R.id.menu_search) {
      header.addSearchButton(menu, this);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_search) {
      Tgx101SettingsSearch.open(this);
    }
  }

  @Override
  public CharSequence getName () {
    if (mode == MODE_TGX101 && tgx101SubIndex(tgx101Section) != -1) {
      return Lang.getString(TGX101_SUB_TITLES[tgx101SubIndex(tgx101Section)]);
    }
    if (mode == MODE_TGX101 && tgx101Section >= 0 && tgx101Section < TGX101_SECTION_TITLES.length) {
      return Lang.getString(TGX101_SECTION_TITLES[tgx101Section]);
    }
    return Lang.getString(mode == MODE_STATISTICS ? R.string.NetworkUsage : mode == MODE_TGX101 ? R.string.Tgx101Settings : R.string.DataSettings);
  }

  @Override
  public boolean saveInstanceState (Bundle outState, String keyPrefix) {
    super.saveInstanceState(outState, keyPrefix);
    outState.putInt(keyPrefix + "mode", mode);
    outState.putInt(keyPrefix + "tgx101Section", tgx101Section);
    if (mode == MODE_NONE) {
      outState.putBoolean(keyPrefix + "advanced", adapter.indexOfViewById(R.id.btn_showAdvanced) == -1);
    }
    return true;
  }

  private boolean forceOpenAdvanced;

  @Override
  public boolean restoreInstanceState (Bundle in, String keyPrefix) {
    super.restoreInstanceState(in, keyPrefix);
    int mode = in.getInt(keyPrefix + "mode", MODE_NONE);
    forceOpenAdvanced = mode == MODE_NONE && in.getBoolean(keyPrefix + "advanced", false);
    if (mode != MODE_NONE) {
      setArguments(new Args(mode).setTgx101Section(in.getInt(keyPrefix + "tgx101Section", -1)));
    }
    return true;
  }

  @Override
  protected boolean needPersistentScrollPosition () {
    return true;
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_BACK;
  }

  private SettingsAdapter adapter;

  @Override
  public void onFocus () {
    super.onFocus();
    if (adapter != null && mode == MODE_TGX101) {
      adapter.updateValuedSettingById(R.id.btn_tgx101Gestures); // TGx101: back from «Message gestures»
      adapter.updateValuedSettingById(R.id.btn_tgx101Backup); // back from «Settings backup»: when it was last saved
      adapter.updateValuedSettingById(R.id.btn_tgx101Peek);
      adapter.updateValuedSettingById(R.id.btn_tgx101AiOpen);
      adapter.updateValuedSettingById(R.id.btn_tgx101BirdOpen);
      adapter.updateValuedSettingById(R.id.btn_tgx101ForegroundNotif);
    }
  }

  private View headerCell;

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  @SuppressLint("InflateParams")
  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    org.thunderdog.challegram.data.Tgx101SpeechModels.addListener(tgx101SpeechListener);
    this.adapter = new SettingsAdapter(this) {
      // TGx101 (user 2026-10-14): the app icon is picked from the icons themselves, as in Telegram
      @Override
      protected SettingHolder initCustom (ViewGroup parent, int customViewType) {
        if (customViewType == TGX101_APP_ICON_PICKER) {
          return new SettingHolder(new Tgx101AppIconPicker(context));
        }
        if (customViewType == TGX101_PREVIEW) {
          return new SettingHolder(new Tgx101MagixPreview(context));
        }
        if (customViewType == TGX101_PILLS) {
          return new SettingHolder(new org.thunderdog.challegram.widget.Tgx101Pills(context));
        }
        return super.initCustom(parent, customViewType);
      }

      @Override
      protected void modifyCustom (SettingHolder holder, int position, ListItem item, int customViewType, View view, boolean isUpdate) {
        if (view instanceof Tgx101MagixPreview) {
          tgx101Preview = (Tgx101MagixPreview) view;
          tgx101Preview.setMode((int) item.getLongId());
          tgx101Preview.invalidate();
        }
        if (view instanceof org.thunderdog.challegram.widget.Tgx101Pills) {
          final int hint = tgx101HoldHint(item.getId());
          ((org.thunderdog.challegram.widget.Tgx101Pills) view).setHold(hint == 0 ? null : v -> {
            context().tooltipManager().builder(v).show(tdlib, Lang.getString(hint)).hideDelayed();
            return true;
          });
          tgx101BindPills((org.thunderdog.challegram.widget.Tgx101Pills) view, item.getId());
        }
        if (view instanceof Tgx101AppIconPicker) {
          ((Tgx101AppIconPicker) view).updateColors();
          ((Tgx101AppIconPicker) view).update();
        }
      }

      @Override
      public void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        final int itemId = item.getId();
        if (isUpdate && tgx101Preview != null) tgx101Preview.invalidate(); // a setting changed: the example follows
        if (mode == MODE_TGX101) {
          // TGx101: hold to read a title cut with "…"; tap only toggles
          view.setOnLongClickListener(v -> {
            int hint = tgx101HoldHint(itemId);
            if (hint != 0) {
              context().tooltipManager().builder(v).show(tdlib, Lang.getString(hint)).hideDelayed();
              return true;
            }
            if (((SettingView) v).isNameEllipsized()) {
              context().tooltipManager().builder(v).show(tdlib, ((SettingView) v).getName().toString()).hideDelayed();
              return true;
            }
            return false;
          });
        }
        if (itemId == R.id.btn_tgx101Backup) {
          view.setData(Tgx101BackupController.lastBackupText());
          return;
        }
        if (itemId == R.id.btn_tgx101SectionConfirm) {
          view.setData(Tgx101ConfirmController.value());
          return;
        }
        int tgx101SectionIndex = tgx101SectionIndex(itemId);
        if (tgx101SectionIndex != -1) {
          view.setData(Lang.getString(TGX101_SECTION_HINTS[tgx101SectionIndex]));
          return;
        }
        for (int k = 0; k < TGX101_SUB_IDS.length; k++) {
          if (TGX101_SUB_IDS[k] == itemId) {
            view.setData(Lang.getString(TGX101_SUB_HINTS[k]));
            return;
          }
        }
        if (itemId == R.id.btn_dataSaver) {
          final boolean isEnabled = !tdlib.files().isDataSaverEventuallyEnabled();
          if (isUpdate) {
            view.setEnabledAnimated(isEnabled);
          } else {
            view.setEnabled(isEnabled);
          }
          view.getToggler().setRadioEnabled(tdlib.files().isDataSaverActive(), isUpdate);
        } else if (itemId == R.id.btn_dataSaverForce) {
          final boolean overMobile = tdlib.files().isDataSaverEnabledOverMobile();
          final boolean overRoaming = tdlib.files().isDataSaverEnabledOverRoaming();
          final int resource = overMobile && overRoaming ? R.string.WhenUsingMobileDataOrRoaming : overMobile ? R.string.WhenUsingMobileData : overRoaming ? R.string.WhenUsingRoaming : R.string.Never;
          view.setData(resource);

          final boolean isEnabled = tdlib.files().isDataSaverEventuallyEnabled() || !tdlib.files().isDataSaverAlwaysEnabled();
          if (isUpdate) {
            view.setEnabledAnimated(isEnabled);
          } else {
            view.setEnabled(isEnabled);
          }
        } else if (itemId == R.id.btn_proxy) {
          int proxyId = Settings.instance().getEffectiveProxyId();
          if (proxyId != Settings.PROXY_ID_NONE) {
            view.setData(Settings.instance().getProxyName(proxyId));
          } else {
            view.setData(Settings.instance().getAvailableProxyCount() == 0 ? R.string.ProxySetup : R.string.ProxyDisabled);
          }
        } else if (itemId == R.id.btn_inPrivateChats) {
          view.setData(tdlib.files().getDownloadInPrivateChatsList());
        } else if (itemId == R.id.btn_inGroupChats) {
          view.setData(tdlib.files().getDownloadInGroupChatsList());
        } else if (itemId == R.id.btn_inChannelChats) {
          view.setData(tdlib.files().getDownloadInChannelChatsList());
        } else if (itemId == R.id.btn_mediaWiFiLimits) {
          view.setData(tdlib.files().getDownloadLimitOverWiFiString());
        } else if (itemId == R.id.btn_mediaMobileLimits) {
          view.setData(tdlib.files().getDownloadLimitOverMobileString());
        } else if (itemId == R.id.btn_mediaRoamingLimits) {
          view.setData(tdlib.files().getDownloadLimitOverRoamingString());
          // Voice
        } else if (itemId == R.id.btn_tgx101RingRampTime) {
          view.setData(Lang.getString(R.string.Tgx101RingRampSeconds, Settings.instance().getTgx101RingRampSeconds()));
        } else if (itemId == R.id.btn_tgx101RingStart) {
          int ms = Settings.instance().getTgx101RingStartMs();
          view.setData(ms > 0 ? org.thunderdog.challegram.tool.Strings.buildDuration(ms / 1000) : Lang.getString(R.string.Tgx101RingStartBeginning));
        } else if (itemId == R.id.btn_lessDataForCalls) {
          switch (tdlib.files().getVoipDataSavingOption()) {
            case DataSavingOption.ALWAYS:
              view.setData(R.string.UseLessDataAlways);
              break;
            case DataSavingOption.MOBILE:
              view.setData(R.string.OnMobileNetwork);
              break;
            case DataSavingOption.ROAMING:
              view.setData(R.string.OnRoaming);
              break;
            case DataSavingOption.NEVER:
            default:
              view.setData(R.string.Never);
              break;
          }
          // Storage usage
        } else if (itemId == R.id.btn_storageUsage) {
          view.setData(storageStats != null ? storageStats.isEmpty() ? Lang.getString(R.string.StorageUsageHint) : storageStats.getTotalSizeEntry() : Lang.getString(R.string.Calculating));
          // Data usage
        } else if (itemId == R.id.btn_dataUsageTotal) {
          view.setData(networkStats != null ? networkStats.getTotalEntry() : Lang.getString(R.string.Calculating));
        } else if (itemId == R.id.btn_dataUsageMobile) {
          view.setData(networkStats != null ? networkStats.getMobileEntry() : Lang.getString(R.string.Calculating));
        } else if (itemId == R.id.btn_dataUsageRoaming) {
          view.setData(networkStats != null ? networkStats.getRoamingEntry() : Lang.getString(R.string.Calculating));
        } else if (itemId == R.id.btn_dataUsageWiFi) {
          view.setData(networkStats != null ? networkStats.getWiFiEntry() : Lang.getString(R.string.Calculating));
        } else if (itemId == R.id.btn_resetNetworkStats) {
          view.setData(networkStats != null ? networkStats.getDateEntry() : Lang.getString(R.string.LoadingInformation));
        } else if (itemId == R.id.btn_tgx101CallPhoto) {
          view.setData(callPhotoModeName(Settings.instance().getCallPhotoMode()));
        } else if (itemId == R.id.btn_tgx101CallCard) {
          view.setData(callCardModeName(Settings.instance().getCallCardMode()));
        } else if (itemId == R.id.btn_tgx101CallPattern) {
          view.getToggler().setRadioEnabled(Settings.instance().getCallPattern() != Settings.CALL_PATTERN_NONE, isUpdate);
        } else if (itemId == R.id.btn_tgx101RingRamp) {
          view.getToggler().setRadioEnabled(Settings.instance().isRingRampEnabled(), isUpdate);
        } else if (itemId == R.id.btn_tgx101CallBubble) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101CallBubble() && Tgx101CallBubble.canDrawOverlays(context()), isUpdate);
        } else if (itemId == R.id.btn_tgx101CameraInAttach) {
          view.getToggler().setRadioEnabled(Settings.instance().isCameraInAttach(), isUpdate);
        } else if (itemId == R.id.btn_tgx101StoriesFolders) {
          view.setData(tgx101StoriesFoldersValue());
        } else if (itemId == R.id.btn_tgx101StoriesMode) {
          int storiesMode = Tgx101Stories.mode();
          view.setData(storiesMode == Tgx101Stories.MODE_RINGS ? R.string.Tgx101StoriesModeRings : R.string.Tgx101StoriesModeHeader);
        } else if (itemId == R.id.btn_tgx101NextChannelBackToList) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101NextChannelBackToList(), isUpdate);
        } else if (itemId == R.id.btn_tgx101RememberChatPlace) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101RememberChatPlace(), isUpdate);
        } else if (itemId == R.id.btn_tgx101NextChannelSwipe) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101NextChannelSwipe(), isUpdate);
        } else if (itemId == R.id.btn_tgx101HideAllReactions) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101HideAllReactions(), isUpdate);
        } else if (itemId == R.id.btn_tgx101HideInputCamera) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101HideInputCamera(), isUpdate);
        } else if (itemId == R.id.btn_tgx101HideInputCommands) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101HideInputCommands(), isUpdate);
        } else if (itemId == R.id.btn_tgx101InputSenderAvatar) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101InputSenderAvatar(), isUpdate);
        } else if (itemId == R.id.btn_tgx101CapsuleMenu) {
          view.setData(tgx101MaskValue(Settings.instance().tgx101CapsuleMenu(), MainController.TGX101_CAPSULE_MENU_TITLES));
        } else if (itemId == R.id.btn_tgx101ContactsMenu) {
          view.setData(tgx101MaskValue(Settings.instance().tgx101ContactsMenu(), MainController.TGX101_CONTACTS_MENU_TITLES));
        } else if (itemId == R.id.btn_tgx101NavCapsule) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101NavCapsule(), isUpdate);
        } else if (itemId == R.id.btn_tgx101HideCompose) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101HideCompose(), isUpdate);
        } else if (itemId == R.id.btn_tgx101HideJoin) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101HideJoinButton(), isUpdate);
        } else if (itemId == R.id.btn_tgx101HideSponsored) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101HideSponsored(), isUpdate);
        } else if (itemId == R.id.btn_tgx101Bird) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101Bird(), isUpdate);
        } else if (itemId == R.id.btn_tgx101SwipeToStorage) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101SwipeToStorage(), isUpdate);
        } else if (itemId == R.id.btn_tgx101BirdRing) {
          view.setData(Tgx101GesturesController.birdRingValue());
        } else if (itemId == R.id.btn_tgx101AiOpen) {
          view.setData(Tgx101AiSettingsController.value());
        } else if (itemId == R.id.btn_tgx101BirdOpen) {
          view.setData(Settings.instance().tgx101Bird() ? Tgx101BirdSettingsController.doubleTapValue() : Lang.getString(R.string.Tgx101AiOff));
        } else if (itemId == R.id.btn_tgx101Peek) {
          view.setData(Tgx101PeekController.value());
        } else if (itemId == R.id.btn_tgx101NoAnimation) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101NoAnimation(), isUpdate);
        } else if (itemId == R.id.btn_tgx101AiAll) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101Ai(), isUpdate);
        } else if (itemId == R.id.btn_tgx101AiCompose) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101AiCompose(), isUpdate);
          view.setEnabledAnimated(Settings.instance().tgx101Ai(), isUpdate);
        } else if (itemId == R.id.btn_tgx101AiSummary) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101AiSummary(), isUpdate);
          view.setEnabledAnimated(Settings.instance().tgx101Ai(), isUpdate);
        } else if (itemId == R.id.btn_tgx101AiMissed) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101AiMissed(), isUpdate);
          view.setEnabledAnimated(Settings.instance().tgx101Ai(), isUpdate);
        } else if (itemId == R.id.btn_tgx101AiSort) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101AiSort(), isUpdate);
          view.setEnabledAnimated(Settings.instance().tgx101Ai(), isUpdate);
        } else if (itemId == R.id.btn_tgx101SearchHoldProxy) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101SearchHoldProxy(), isUpdate);
        } else if (itemId == R.id.btn_tgx101CapsuleScrollHide) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101CapsuleScrollHide(), isUpdate);
        } else if (itemId == R.id.btn_tgx101HideInputEmoji) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101HideInputEmoji(), isUpdate);
        } else if (itemId == R.id.btn_tgx101FieldLine) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101FieldLine(), isUpdate);
        } else if (itemId == R.id.btn_tgx101SwapClipEmoji) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101SwapClipEmoji(), isUpdate);
        } else if (itemId == R.id.btn_tgx101RearRounds) {
          view.getToggler().setRadioEnabled(Settings.instance().startRoundWithRear(), isUpdate);
        } else if (itemId == R.id.btn_tgx101RoundAskCamera) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101RoundAskCamera(), isUpdate);
        } else if (itemId == R.id.btn_tgx101RoundRememberCamera) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101RoundRememberCamera(), isUpdate);
        } else if (itemId == R.id.btn_tgx101HidePhone) {
          view.getToggler().setRadioEnabled(Settings.instance().needHidePhoneNumber(), isUpdate);
        } else if (itemId == R.id.btn_tgx101ChatsFlat) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101ChatListFlat(), isUpdate);
        } else if (itemId == R.id.btn_tgx101ChatsTags) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101ChatFolderTags(), isUpdate);
        } else if (itemId == R.id.btn_tgx101MessageOnline) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101MessageOnlineDot(), isUpdate);
        } else if (itemId == R.id.btn_tgx101ShowPeerIds) {
          view.getToggler().setRadioEnabled(Settings.instance().showPeerIds(), isUpdate);
        } else if (itemId == R.id.btn_tgx101HideChannelReactions) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101HideChannelReactions(), isUpdate);
        } else if (itemId == R.id.btn_tgx101ZoomPullClose) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101ZoomPullClose(), isUpdate);
        } else if (itemId == R.id.btn_tgx101SwipeActions) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101SwipeActions(), isUpdate);
        } else if (itemId == R.id.btn_tgx101LongPressMenu) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101LongPressMenu(), isUpdate);
        } else if (itemId == R.id.btn_tgx101MenuHidesKeyboard) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101MenuHidesKeyboard(), isUpdate);
        } else if (itemId == R.id.btn_tgx101MenuBlur) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101MenuBlur(), isUpdate);
        } else if (itemId == R.id.btn_tgx101SolidControls) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101SolidControls(), isUpdate);
        } else if (itemId == R.id.btn_tgx101Haptics) {
          // TGx101 (user 2026-10-12 «не дублируй»): one row — off or how strong
          int st = Settings.instance().tgx101HapticStrength();
          view.setData(!Settings.instance().tgx101Haptics() ? R.string.Tgx101HapticOff : st == 0 ? R.string.Tgx101HapticLight : st == 2 ? R.string.Tgx101HapticStrong : R.string.Tgx101HapticNormal);
        } else if (itemId == R.id.btn_tgx101MenuAtFinger) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101MenuAtFinger(), isUpdate);
        } else if (itemId == R.id.btn_tgx101UiText) {
          view.setData(Settings.instance().tgx101UiTextSize() + "%");
        } else if (itemId == R.id.btn_tgx101HeaderIcons) {
          int hs = Settings.instance().tgx101HeaderIconSize();
          view.setData(hs == 150 ? R.string.Tgx101HeaderIconsLarge : hs == 125 ? R.string.Tgx101HeaderIconsMedium : R.string.Tgx101HeaderIconsStandard);
        } else if (itemId == R.id.btn_tgx101UiBold) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101UiBold(), isUpdate);
        } else if (itemId == R.id.btn_tgx101InputFontScale) {
          view.setData(tgx101InputSizeName(Settings.instance().tgx101InputTextSize()));
        } else if (itemId == R.id.btn_tgx101AppIcon) {
          view.setData(org.thunderdog.challegram.tool.Tgx101AppIcon.isAvailable() ? Lang.getString(org.thunderdog.challegram.tool.Tgx101AppIcon.NAMES[org.thunderdog.challegram.tool.Tgx101AppIcon.current(context)]) : Lang.getString(R.string.Tgx101AppIconOld));
        } else if (itemId == R.id.btn_tgx101ForegroundNotif) {
          view.setData(Tgx101ForegroundNotifController.value());
        } else if (itemId == R.id.btn_tgx101Snooze) {
          int minutes = Settings.instance().tgx101SnoozeMinutes();
          view.setData(tgx101SnoozeName(minutes));
        } else if (itemId == R.id.btn_tgx101VoiceAnim) {
          view.setData(Settings.instance().tgx101VoiceAnim() == Settings.TGX101_VOICE_ANIM_STANDARD ? R.string.Tgx101VoiceAnimStandard : R.string.Tgx101VoiceAnimWave);
        } else if (itemId == R.id.btn_tgx101VoiceQueue) {
          view.setData(Settings.instance().skipOwnVoiceInQueue() ? R.string.Tgx101VoiceQueueSkipOwn : R.string.Tgx101VoiceQueueAll);
        } else if (itemId == R.id.btn_tgx101DeleteStyle) {
          view.setData(tgx101DeleteStyleName(Settings.instance().tgx101DeleteStyle()));
        } else if (itemId == R.id.btn_tgx101PhotoOrientation || itemId == R.id.btn_tgx101VideoOrientation) {
          int m = itemId == R.id.btn_tgx101PhotoOrientation ? Settings.instance().tgx101PhotoOrientation() : Settings.instance().tgx101PlayerOrientation();
          view.setData(m == Settings.PLAYER_ORIENTATION_AUTO ? R.string.Tgx101OrientationAuto : m == Settings.PLAYER_ORIENTATION_PORTRAIT ? R.string.Tgx101OrientationPortrait : R.string.Tgx101OrientationSystem);
        } else if (itemId == R.id.btn_tgx101VoiceMic) {
          int m = Settings.instance().tgx101VoiceMic();
          view.setData(m == Settings.TGX101_VOICE_MIC_EXTERNAL ? R.string.Tgx101VoiceMicExternal : m == Settings.TGX101_VOICE_MIC_PHONE ? R.string.Tgx101VoiceMicPhone : R.string.Tgx101VoiceMicAuto);
        } else if (itemId == R.id.btn_tgx101Gestures) {
          int action = Settings.instance().tgx101DoubleTapAction();
          // (user 2026-11-10 «не могу найти, где включается меню по удержанию»): the long press is named here too
          String holdAction = Lang.getString(Settings.instance().tgx101LongPressMenu() ? R.string.Tgx101LongPressOpenMenu : R.string.Tgx101LongPressSelect);
          if (!holdAction.isEmpty()) holdAction = Character.toLowerCase(holdAction.charAt(0)) + holdAction.substring(1);
          String hold = Lang.getString(R.string.Tgx101GesturesHold, holdAction);
          view.setData(hold + " · " + (action == Settings.DOUBLE_TAP_OFF ? Lang.getString(R.string.Tgx101GesturesSummaryOff) : Lang.getString(R.string.Tgx101GesturesSummary, Tgx101GesturesController.doubleTapName(action))));
        } else if (itemId == R.id.btn_tgx101NewCallScreen) {
          view.getToggler().setRadioEnabled(Settings.instance().useNewCallScreen(), isUpdate);
        } else if (quickReplyIndex(itemId) != -1) {
          view.setData(Settings.instance().getQuickReply(quickReplyIndex(itemId)));
        } else if (itemId == R.id.btn_tgx101TranslateOnDevice) {
          int e = Settings.instance().tgx101TranslateEngine();
          view.setData(e == Settings.TGX101_TRANSLATE_GOOGLE ? R.string.Tgx101TranslateGoogle : e == Settings.TGX101_TRANSLATE_DEVICE ? R.string.Tgx101TranslateDevice : R.string.Tgx101TranslateTelegram);
        } else if (itemId == R.id.btn_tgx101SpeechModel) {
          view.setData(tgx101SpeechModelStatus());
        } else if (itemId == R.id.btn_tgx101SpeechEngine) {
          int se = Settings.instance().tgx101SpeechEngine();
          view.setData(se == Settings.TGX101_SPEECH_DEVICE ? R.string.Tgx101SpeechEngineDevice : se == Settings.TGX101_SPEECH_CLOUDFLARE ? R.string.Tgx101SpeechEngineCloudflare : R.string.Tgx101SpeechEngineTelegram);
        } else if (itemId == R.id.btn_tgx101SuggestChatTranslation) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101SuggestChatTranslation(), isUpdate);
        } else if (itemId == R.id.btn_tgx101FakeNoPremium) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101FakeNoPremium(), isUpdate);
        } else if (itemId == R.id.btn_showChannelMuteButton) {
          view.getToggler().setRadioEnabled(Settings.instance().showChannelMuteButton(), isUpdate);
        } else if (itemId == R.id.btn_tgx101ChannelMuteBell) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101ChannelMuteBell(), isUpdate);
        } else if (itemId == R.id.btn_showDiscussButton) {
          view.getToggler().setRadioEnabled(Settings.instance().showDiscussButton(), isUpdate);
        } else if (itemId == R.id.btn_showCommentsButton) {
          view.getToggler().setRadioEnabled(Settings.instance().showCommentsButton(), isUpdate);
        } else if (itemId == R.id.btn_hideSubscribeLink) {
          view.getToggler().setRadioEnabled(Settings.instance().hideChannelSubscribeLink(), isUpdate);
        } else if (itemId == R.id.btn_tgx101CheckUpdates) {
          view.getToggler().setRadioEnabled(org.thunderdog.challegram.service.Tgx101Updates.isEnabled(context()), isUpdate);
        } else if (itemId == R.id.btn_separateChannelPosts) {
          view.getToggler().setRadioEnabled(Settings.instance().separateChannelPosts(), isUpdate);
        } else if (itemId == R.id.btn_tgx101FloatingInput) {
          int style = Settings.instance().tgx101InputStyle();
          view.setData(style == 0 ? R.string.Tgx101InputStyleFloating : style == 2 ? R.string.Tgx101InputStyleWell : R.string.Tgx101InputStyleFlat);
        } else if (itemId == R.id.btn_tgx101BottomGap) {
          view.getToggler().setRadioEnabled(Settings.instance().bottomGapEnabled(), isUpdate);
        } else if (itemId == R.id.btn_tgx101SwipeKeyboard) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101SwipeKeyboard(), isUpdate);
        } else if (itemId == R.id.btn_tgx101NotificationPlane) {
          view.getToggler().setRadioEnabled(Settings.instance().useTgx101NotificationPlane(), isUpdate);
        } else if (itemId == R.id.btn_tgx101HideBlocked) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101HideBlocked(), isUpdate);
        } else if (itemId == R.id.btn_tgx101SaveFolder) {
          view.setData(tgx101SaveFolderPaths());
        } else if (itemId == R.id.btn_tgx101IdleCut) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101IdleCut(), isUpdate);
        } else if (itemId == R.id.btn_tgx101KeepHighRate) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101KeepHighRate(), isUpdate);
        } else if (itemId == R.id.btn_tgx101CompactBubbles) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101CompactBubbles(), isUpdate);
        } else if (itemId == R.id.btn_tgx101SameSettings) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101SameSettingsAllAccounts(), isUpdate);
        } else if (itemId == R.id.btn_tgx101Filters) {
          int count = org.thunderdog.challegram.data.Tgx101MessageFilters.getRules().size();
          view.setData(count == 0 || !org.thunderdog.challegram.data.Tgx101MessageFilters.isEnabled() ? Lang.getString(R.string.Tgx101FiltersOff) : Integer.toString(count));
        } else if (itemId == R.id.btn_pullToSearch) {
          int action = Settings.instance().tgx101PullAction();
          view.setData(action == Settings.TGX101_PULL_STORIES ? R.string.Tgx101PullStories : action == Settings.TGX101_PULL_NOTHING ? R.string.Tgx101PullNothing : R.string.Tgx101PullSearch);
        } else if (itemId == R.id.btn_roundStabilization) {
          view.setData(roundStabilizationName(Settings.instance().getRoundStabilizationMode()));
        } else if (itemId == R.id.btn_roundVideoQuality) {
          view.setData(roundVideoQualityName(Settings.instance().getRoundVideoQuality()));
        } else if (itemId == R.id.btn_bigEmojiSize) {
          view.setData(bigEmojiSizeName(Settings.instance().getBigEmojiSize()));
        } else if (itemId == R.id.btn_tgx101MessageMenu) {
          view.getToggler().setRadioEnabled(Settings.instance().useTgx101MessageMenu(), isUpdate);
        } else if (itemId == R.id.btn_tgx101TextEditor) {
          view.getToggler().setRadioEnabled(Settings.instance().useTgx101TextEditor(), isUpdate);
        } else if (itemId == R.id.btn_tgx101CallBar) {
          view.getToggler().setRadioEnabled(Settings.instance().showTgx101CallBar(), isUpdate);
        } else if (itemId == R.id.btn_tgx101MessageMenuBlockIcons) {
          view.setData(Settings.instance().tgx101MessageMenuBlocks() ? R.string.Tgx101MessageMenuViewBlocks : R.string.Tgx101MessageMenuViewList);
        } else if (itemId == R.id.btn_tgx101MessageMenuOrder) {
          // (user 2026-11-24): each view has its own items — the screen edits the view that is on
          view.setData(Settings.instance().tgx101MessageMenuBlocks() ? R.string.Tgx101MessageMenuViewBlocks : R.string.Tgx101MessageMenuViewList);
        } else if (itemId == R.id.btn_tgx101EmojiEffects) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101EmojiEffects(), isUpdate);
        } else if (itemId == R.id.btn_tgx101MenuOutlinedIcons) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101MenuOutlinedIcons(), isUpdate);
        } else if (itemId == R.id.btn_tgx101ViewerBar) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101ViewerBar(), isUpdate);
        } else if (itemId == R.id.btn_tgx101PinnedHeader) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101PinnedHeader(), isUpdate);
        } else if (itemId == R.id.btn_tgx101MessageMenuBlocks) {
          view.getToggler().setRadioEnabled(Settings.instance().tgx101MessageMenuBlocks(), isUpdate);
        } else if (itemId == R.id.btn_tgx101MessageMenuHand) {
          view.setData(Settings.instance().isTgx101MessageMenuLeftHand() ? R.string.Tgx101MessageMenuHandLeft : R.string.Tgx101MessageMenuHandRight);
        } else if (itemId == R.id.btn_tgx101ChatListTextSize) {
          view.setData(chatListTextSizeName(Settings.instance().getChatListTextSize()));
        } else if (itemId == R.id.btn_tgx101TextWeight) {
          view.setData(textWeightName(Settings.instance().getTextWeight()));
        } else if (itemId == R.id.btn_tgx101Font) {
          int appFont = Settings.instance().getAppFont();
          view.setData(appFont == Settings.APP_FONT_SYSTEM ? R.string.Tgx101FontSystem : appFont == Settings.APP_FONT_ROBOTO ? R.string.Tgx101FontRoboto : appFont == Settings.APP_FONT_MONTSERRAT ? R.string.Tgx101FontMontserrat : appFont == Settings.APP_FONT_PT_SERIF ? R.string.Tgx101FontPtSerif : appFont == Settings.APP_FONT_MERRIWEATHER ? R.string.Tgx101FontMerriweather : appFont == Settings.APP_FONT_CONDENSED ? R.string.Tgx101FontCondensed : appFont == Settings.APP_FONT_INTER ? R.string.Tgx101FontInter : appFont == Settings.APP_FONT_GOOGLE_SANS ? R.string.Tgx101FontGoogleSans : appFont == Settings.APP_FONT_GOLOS ? R.string.Tgx101FontGolos : R.string.Tgx101FontManrope);
        } else if (itemId == R.id.btn_toggleNewSetting) {
          updateSettingView(view, item, isUpdate);
        }
      }
    };

    final ListItem[] rawItems;

    if (mode == MODE_STATISTICS) {
      if (tdlib.context().isMultiUser()) {
        DoubleHeaderView headerCell = new DoubleHeaderView(context);
        headerCell.setThemedTextColor(this);
        headerCell.initWithMargin(0, true);
        headerCell.setTitle(getName());
        headerCell.setSubtitle(tdlib.account().getName());
        this.headerCell = headerCell;
      }
      rawItems = new ListItem[] {
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_dataUsageMobile, R.drawable.baseline_signal_cellular_alt_24, R.string.MobileUsage),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_dataUsageWiFi, R.drawable.baseline_wifi_24, R.string.WiFiUsage),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_dataUsageRoaming, R.drawable.baseline_public_24, R.string.RoamingUsage),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_resetNetworkStats, 0, R.string.ResetStatistics).setTextColorId(ColorId.textNegative),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM)
      };
    } else if (mode == MODE_TGX101) {
      rawItems = new ListItem[] {
        new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL),
        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.RecordingAndPhotos),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_toggleNewSetting, 0, R.string.PauseMediaOnRecord).setLongId(Settings.SETTING_FLAG_PAUSE_MEDIA_ON_RECORD),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101VoiceMic, 0, R.string.Tgx101VoiceMic),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101VoiceQueue, 0, R.string.Tgx101VoiceQueue),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101CameraInAttach, 0, R.string.Tgx101CameraInAttach),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101ZoomPullClose, 0, R.string.Tgx101ZoomPullClose),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101PhotoOrientation, 0, R.string.Tgx101PhotoOrientation),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101VideoOrientation, 0, R.string.Tgx101VideoOrientation),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101Snooze, 0, R.string.Tgx101SnoozeSetting),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_toggleNewSetting, 0, R.string.SendPhotosInHD).setLongId(Settings.SETTING_FLAG_SEND_PHOTOS_IN_HD),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_roundVideoQuality, 0, R.string.RoundVideoQuality),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_roundStabilization, 0, R.string.RoundStabilization),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

        // TGx101: text size and weight
        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Tgx101TextSection),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101UiText, 0, R.string.Tgx101UiText),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101HeaderIcons, 0, R.string.Tgx101HeaderIcons),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101UiBold, 0, R.string.Tgx101UiBold),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101ChatListTextSize, 0, R.string.Tgx101ChatListTextSize),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101Font, 0, R.string.Tgx101Font),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101InputFontScale, 0, R.string.Tgx101InputFontScale),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101TextWeight, 0, R.string.Tgx101TextWeight),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_chatFontSize, 0, R.string.TextSize),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

        // TGx101: compact message menu
        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Tgx101MessageMenuSection),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        // (user 2026-10-18) the compact menu has its switch back (off — the original full-screen menu); «at the finger» stays always on
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101MessageMenu, 0, R.string.Tgx101MessageMenu),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101TextEditor, 0, R.string.Tgx101TextEditorSetting),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        // (user 2026-12-08 «плашка текущего звонка над чатами всегда активна. убери её из настроек»): no switch, always shown
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101MessageMenuHand, 0, R.string.Tgx101MessageMenuHand),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        // (user 2026-11-23 «вынеси в отдельное меню, чтобы не загромождать»): the view and its icons on one screen of their own
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101MessageMenuBlockIcons, 0, R.string.Tgx101MessageMenuView),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101MenuOutlinedIcons, 0, R.string.Tgx101MenuOutlinedIcons),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        // (user 2026-11-29): the photo viewer's iPhone-style bottom — on by default with gestures, off with three buttons
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101ViewerBar, 0, R.string.Tgx101ViewerBar),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101EmojiEffects, 0, R.string.Tgx101EmojiEffects),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101PinnedHeader, 0, R.string.Tgx101PinnedHeader),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        // TGx101 (user 2026-10-11): long press, swipe and double tap are on the «Message gestures» screen
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101Gestures, 0, R.string.Tgx101Gestures),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101DeleteStyle, 0, R.string.Tgx101DeleteStyle),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101Haptics, 0, R.string.Tgx101Haptics),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        // (user 2026-11-10 «размытие под меню окнами нужно убрать вообще, всегда выключено»): no blur setting any more
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101MessageMenuOrder, 0, R.string.Tgx101MessageMenuOrder),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101ChatMenuOrder, 0, R.string.Tgx101ChatMenuOrder),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

        // TGx101: the input's own section, so the mini editor's buttons are easy to find
        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Tgx101InputSection),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101FormatMenu, 0, R.string.Tgx101FormatMenu),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101InputSectionHint),

        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.ChatListSection),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_bigEmojiSize, 0, R.string.BigEmojiSize),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101Filters, 0, R.string.Tgx101Filters),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101HideBlocked, 0, R.string.Tgx101HideBlocked),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        // (user 2026-11-10 «компактные пузыри не нужны, можно вообще убрать эту функцию»): no setting, always off
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101SameSettings, 0, R.string.Tgx101SameSettings),
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101SameSettingsHint),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_CUSTOM - TGX101_PILLS, R.id.btn_tgx101StoriesMode, 0, R.string.Tgx101StoriesMode),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101StoriesFolders, 0, R.string.Tgx101StoriesFolders),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101HideChannelReactions, 0, R.string.Tgx101HideChannelReactions),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101HideAllReactions, 0, R.string.Tgx101HideAllReactions),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101NextChannelSwipe, 0, R.string.Tgx101NextChannelSwipe),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_pullToSearch, 0, R.string.Tgx101PullAction),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101ChatsFlat, 0, R.string.Tgx101ChatsFlat),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101ChatsTags, 0, R.string.Tgx101ChatsTags),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_CUSTOM - TGX101_PILLS, R.id.btn_tgx101FloatingInput, 0, R.string.Tgx101InputStyle),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101NavCapsule, 0, R.string.Tgx101NavCapsule),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101SolidControls, 0, R.string.Tgx101SolidControls),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_CUSTOM - TGX101_PILLS, R.id.btn_tgx101NavBarColor, 0, R.string.Tgx101NavBarColor),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101DrawerOrder, 0, R.string.Tgx101DrawerOrder),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        // (user 2026-10-16) the storage's settings stay reachable while the storage itself is off
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101SavedSettingsOpen, 0, R.string.Tgx101SavedSettings),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101Peek, 0, R.string.Tgx101Peek),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101NoAnimation, 0, R.string.Tgx101NoAnimation),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_CUSTOM - TGX101_PILLS, R.id.btn_tgx101MediaDots, 0, R.string.Tgx101MediaDots),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101SaveFolder, 0, R.string.Tgx101SaveFolder),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        // (user 2026-10-26 «функции ИИ отдельным подменю», «настройки птички вынеси в Фишки»): one row each, the rest inside
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101AiOpen, 0, R.string.Tgx101AiSection),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101BirdOpen, 0, R.string.Tgx101BirdSection),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        // (user 2026-10-24 21:26, 4PDA nyan_ame «как отключить попадание в хранилище свайпом»): it was only under message gestures
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101SwipeToStorage, 0, R.string.Tgx101SwipeToStorage),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),

        new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101CapsuleTabs, 0, R.string.Tgx101CapsuleTabs),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101ChatsHoldMenu, 0, R.string.Tgx101ChatsHoldMenu),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101CapsuleMenu, 0, R.string.Tgx101CapsuleMenu),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101ContactsMenu, 0, R.string.Tgx101ContactsMenu),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101QuickCalls, 0, R.string.Tgx101QuickCalls),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101HideInputCamera, 0, R.string.Tgx101HideInputCamera),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101HideInputCommands, 0, R.string.Tgx101HideInputCommands),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101InputSenderAvatar, 0, R.string.Tgx101InputSenderAvatar),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101HideInputEmoji, 0, R.string.Tgx101HideInputEmoji),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101SwapClipEmoji, 0, R.string.Tgx101SwapClipEmoji),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101FieldLine, 0, R.string.Tgx101FieldLine),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101VoiceAnim, 0, R.string.Tgx101VoiceAnim),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101RearRounds, 0, R.string.Tgx101RearRounds),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101RoundRememberCamera, 0, R.string.Tgx101RoundRememberCamera),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101RoundAskCamera, 0, R.string.Tgx101RoundAskCamera),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101HidePhone, 0, R.string.Tgx101HidePhone),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101ShowPeerIds, 0, R.string.Tgx101ShowPeerIds),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101MessageOnline, 0, R.string.Tgx101MessageOnline),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101BottomGap, 0, R.string.Tgx101BottomGap),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101SwipeKeyboard, 0, R.string.Tgx101SwipeKeyboard),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_CUSTOM - TGX101_APP_ICON_PICKER, R.id.btn_tgx101AppIcon),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101NotificationPlane, 0, R.string.Tgx101NotificationPlane),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101ForegroundNotif, 0, R.string.Tgx101ForegroundNotif),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101KeepHighRate, 0, R.string.Tgx101KeepHighRate),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101IdleCut, 0, R.string.Tgx101IdleCut),
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.PullToSearchHint),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Tgx101TranslateSection),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101TranslateOnDevice, 0, R.string.Tgx101TranslateEngine),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101SuggestChatTranslation, 0, R.string.Tgx101SuggestChatTranslation),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101TranslateModels, 0, R.string.Tgx101TranslateModels),
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101TranslateOnDeviceHint),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Tgx101SpeechSection),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101SpeechEngine, 0, R.string.Tgx101SpeechEngine),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101SpeechModel, 0, R.string.Tgx101SpeechModel),
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101SpeechModelHint),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.ChannelsSection),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_showDiscussButton, 0, R.string.ShowDiscussButton),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_showCommentsButton, 0, R.string.ShowCommentsButton),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_showChannelMuteButton, 0, R.string.ShowChannelMuteButton),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101ChannelMuteBell, 0, R.string.Tgx101ChannelMuteBell),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_hideSubscribeLink, 0, R.string.HideSubscribeLink),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_separateChannelPosts, 0, R.string.SeparateChannelPosts),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101TypeMedia, 0, R.string.Tgx101TypeMedia), // (user 2026-10-28) downloads and autoplay by kind of chat
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.ChannelButtonsHint),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Tgx101CallsSection),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101NewCallScreen, 0, R.string.Tgx101NewCallScreen),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101CallPhoto, 0, R.string.Tgx101CallPhoto),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101CallCard, 0, R.string.Tgx101CallCard),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101CallPattern, 0, R.string.Tgx101CallPattern),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101CallBubble, 0, R.string.Tgx101CallBubble),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101RingRamp, 0, R.string.Tgx101RingRamp),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101RingRampTime, 0, R.string.Tgx101RingRampTime),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101RingStart, 0, R.string.Tgx101RingStart),

        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101CallPatternHint),

        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Tgx101QuickReplies),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101QuickReply1, 0, Lang.getString(R.string.Tgx101QuickReplyN, 1), false),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101QuickReply2, 0, Lang.getString(R.string.Tgx101QuickReplyN, 2), false),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101QuickReply3, 0, Lang.getString(R.string.Tgx101QuickReplyN, 3), false),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101QuickReply4, 0, Lang.getString(R.string.Tgx101QuickReplyN, 4), false),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101QuickReply5, 0, Lang.getString(R.string.Tgx101QuickReplyN, 5), false),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101QuickRepliesHint),

        // TGx101: the update check moved to Settings → Interface, in place of Telegram X's in-app updates

        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Contacts),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_toggleNewSetting, 0, R.string.WriteContactsToPhoneBook).setLongId(Settings.SETTING_FLAG_WRITE_CONTACTS_TO_PHONEBOOK),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.BackgroundConnection),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_toggleNewSetting, 0, R.string.KeepAliveConnectionSetting).setLongId(Settings.SETTING_FLAG_KEEP_ALIVE_CONNECTION),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.KeepAliveConnectionHint), // after the block: shown in the section
      };
    } else {
      rawItems = new ListItem[] {
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_storageUsage, R.drawable.baseline_data_usage_24, R.string.StorageUsage),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_dataUsageTotal, R.drawable.baseline_import_export_24, R.string.NetworkUsage),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_dataSaver, 0, R.string.DataSaver),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_dataSaverForce, 0, R.string.TurnOnAutomatically),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),
        new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.DataSaverDesc),

        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Connection),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_lessDataForCalls, 0, R.string.VoipUseLessData),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_proxy, 0, R.string.Proxy),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

        new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.AutomaticMediaDownload),
        new ListItem(ListItem.TYPE_SHADOW_TOP),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_inPrivateChats, 0, R.string.InPrivateChats),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_inGroupChats, 0, R.string.InGroups),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_inChannelChats, 0, R.string.InChannels),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_SETTING, R.id.btn_showAdvanced, 0, R.string.Advanced),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM),

      };
    }
    ListItem[] shown = rawItems;
    if (true /* user 2026-10-08: all test changes go to the release */) {
      shown = tgx101TestItems(rawItems);
    }
    this.adapter.setItems(shown, false);
    // (user 2026-10-16 «убрать») no test switches («as without Premium») in MagiX any more
    if (mode == MODE_TGX101) {
      tgx101ApplySection();
    }
    if (forceOpenAdvanced) {
      List<ListItem> items = adapter.getItems();
      int index = adapter.indexOfViewById(R.id.btn_showAdvanced);
      if (index != -1) {
        items.remove(index);
        items.remove(index);

        ListItem[] advancedItems = newAdvancedItems();

        ArrayUtils.ensureCapacity(items, items.size() + advancedItems.length);
        int i = index;
        for (ListItem item : advancedItems) {
          items.add(i++, item);
        }
      }
    }
    recyclerView.setAdapter(adapter);

    switch (mode) {
      case MODE_NONE: {
        tdlib.client().send(new TdApi.GetStorageStatisticsFast(), this);
        tdlib.client().send(new TdApi.GetNetworkStatistics(), this);

        TdlibManager.instance().global().addConnectionListener(this);
        Settings.instance().addProxyListener(this);
        break;
      }
      case MODE_STATISTICS: {
        if (networkStats == null) {
          tdlib.client().send(new TdApi.GetNetworkStatistics(), this);
        }
        break;
      }
    }
  }

  @Override
  public void destroy () {
    super.destroy();
    org.thunderdog.challegram.data.Tgx101SpeechModels.removeListener(tgx101SpeechListener);
    if (mode == MODE_NONE) {
      TdlibManager.instance().global().removeConnectionListener(this);
      Settings.instance().removeProxyListener(this);
    }
  }

  private TGStorageStatsFast storageStats;

  public interface StorageStatsFastCallback {
    void onStorageStatsFastLoaded (TGStorageStatsFast stats);
  }

  private StorageStatsFastCallback statsCallback;

  public void setStorageStats (final TGStorageStatsFast stats) {
    if (!isDestroyed()) {
      this.storageStats = stats;
      adapter.updateValuedSettingById(R.id.btn_storageUsage);
      if (statsCallback != null) {
        statsCallback.onStorageStatsFastLoaded(stats);
        statsCallback = null;
      }
    }
  }

  public @Nullable TGStorageStatsFast getStorageStats () {
    return storageStats;
  }

  public void setStorageStatsCallback (StorageStatsFastCallback callback) {
    this.statsCallback = callback;
  }

  private TGNetworkStats networkStats;

  private void setNetworkStats (TGNetworkStats stats) {
    this.networkStats = stats;

    if (mode == MODE_STATISTICS) {
      adapter.updateValuedSettingById(R.id.btn_dataUsageWiFi);
      adapter.updateValuedSettingById(R.id.btn_dataUsageMobile);
      adapter.updateValuedSettingById(R.id.btn_dataUsageRoaming);
      adapter.updateValuedSettingById(R.id.btn_resetNetworkStats);

      ViewController<?> c = previousStackItem();
      if (c != null) {
        ((SettingsDataController) c).setNetworkStats(stats);
      }
    } else {
      adapter.updateValuedSettingById(R.id.btn_dataUsageTotal);
    }
  }

  @Override
  public void onProxyConfigurationChanged (int proxyId, @Nullable TdApi.Proxy proxy, String description, boolean isCurrent, boolean isNewAdd) {
    if (isCurrent) {
      adapter.updateValuedSettingById(R.id.btn_proxy);
    }
  }

  @Override
  public void onProxyAvailabilityChanged (boolean isAvailable) { }

  @Override
  public void onProxyAdded (Settings.Proxy proxy, boolean isCurrent) { }

  @Override
  public void onResult (final TdApi.Object object) {
    switch (object.getConstructor()) {
      case TdApi.StorageStatisticsFast.CONSTRUCTOR: {
        final TGStorageStatsFast stats = new TGStorageStatsFast((TdApi.StorageStatisticsFast) object, null);
        tdlib.ui().post(() -> {
          if (!isDestroyed()) {
            setStorageStats(stats);
          }
        });
        break;
      }
      case TdApi.NetworkStatistics.CONSTRUCTOR: {
        final TGNetworkStats stats = new TGNetworkStats((TdApi.NetworkStatistics) object);
        tdlib.ui().post(() -> {
          if (!isDestroyed()) {
            setNetworkStats(stats);
          }
        });
        break;
      }
      /*case TdApi.ProxyEmpty.CONSTRUCTOR:
      case TdApi.ProxySocks5.CONSTRUCTOR: {
        tdlib.ui().post(new Runnable() {
          @Override
          public void run () {
            if (!isDestroyed()) {
              setProxy((TdApi.Proxy) object);
            }
          }
        });
        break;
      }*/
      case TdApi.Error.CONSTRUCTOR: {
        tdlib.ui().post(() -> {
          if (!isDestroyed()) {
            if (storageStats == null) {
              setStorageStats(new TGStorageStatsFast(null, null));
            } else {
              UI.showError(object);
            }
          }
        });
        break;
      }
    }
  }

  @Override
  public void onConnectionStateChanged (Tdlib tdlib, int newState, boolean isCurrent) { }

  @Override
  public void onConnectionTypeChanged (int oldConnectionType, int connectionType) {
    if (!isDestroyed()) {
      adapter.updateValuedSettingById(R.id.btn_dataSaver);
      adapter.updateValuedSettingById(R.id.btn_dataSaverForce);
    }
  }

  @Override
  public void onSystemDataSaverStateChanged (boolean isEnabled) {
    if (!isDestroyed()) {
      adapter.updateValuedSettingById(R.id.btn_dataSaver);
      adapter.updateValuedSettingById(R.id.btn_dataSaverForce);
    }
  }

  private String tgx101StoriesFoldersValue () {
    java.util.Set<Integer> chosen = Tgx101Stories.folders();
    if (chosen.isEmpty()) return Lang.getString(R.string.Tgx101StoriesFoldersAll);
    if (chosen.contains(Tgx101Stories.FOLDERS_NONE)) return Lang.getString(R.string.Tgx101StoriesFoldersNone);
    StringBuilder b = new StringBuilder();
    for (TdApi.ChatFolderInfo info : tdlib.chatFolders()) {
      if (chosen.contains(info.id)) {
        if (b.length() > 0) b.append(", ");
        b.append(info.name != null && info.name.text != null ? info.name.text.text : "");
      }
    }
    return b.length() > 0 ? b.toString() : Lang.getString(R.string.Tgx101StoriesFoldersAll);
  }

  private static String tgx101MaskValue (int mask, int[] titles) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < titles.length; i++) {
      if ((mask & (1 << i)) != 0 && !MainController.tgx101HoldItemGone(titles, i)) {
        if (b.length() > 0) b.append(", ");
        b.append(Lang.getString(titles[i]));
      }
    }
    return b.toString();
  }

  /** TGx101: items of a capsule hold menu («Settings» or «Contacts»); at least two stay on */
  private void tgx101ChooseHoldMenu (int settingId, int[] titles, int mask, me.vkryl.core.lambda.RunnableInt save) {
    java.util.List<ListItem> list = new java.util.ArrayList<>();
    for (int i = 0; i < titles.length; i++) {
      if (MainController.tgx101HoldItemGone(titles, i)) continue;
      list.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, 2000000 + i, 0, titles[i], (mask & (1 << i)) != 0));
    }
    ListItem[] items = list.toArray(new ListItem[0]);
    showSettings(new SettingsWrapBuilder(settingId)
      .addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.Tgx101CapsuleMenuHint))
      .setRawItems(items)
      .setSaveStr(R.string.Done)
      .setIntDelegate((id, result) -> {
        int next = mask; // the rows shown nowhere keep their bits
        int shownOn = 0;
        for (int i = 0; i < titles.length; i++) {
          if (MainController.tgx101HoldItemGone(titles, i)) continue;
          if (result.get(2000000 + i) != 0) {
            next |= 1 << i;
            shownOn++;
          } else {
            next &= ~(1 << i);
          }
        }
        if (shownOn < 2) {
          UI.showToast(R.string.Tgx101CapsuleMenuMin, android.widget.Toast.LENGTH_SHORT);
          return;
        }
        save.runWithInt(next);
        adapter.updateValuedSettingById(settingId);
      }));
  }

  /** Stories from which folders: «All chats», any number of folders, or «None» */
  private void tgx101ChooseStoriesFolders () {
    TdApi.ChatFolderInfo[] folders = tdlib.chatFolders();
    java.util.Set<Integer> chosen = Tgx101Stories.folders();
    java.util.List<ListItem> items = new java.util.ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_tgx101StoriesFoldersAll, 0, R.string.Tgx101StoriesFoldersAll, chosen.isEmpty()));
    for (TdApi.ChatFolderInfo info : folders) {
      String name = info.name != null && info.name.text != null ? info.name.text.text : ("#" + info.id);
      items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, info.id + 1000000, 0, name, chosen.contains(info.id)));
    }
    items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_tgx101StoriesFoldersNone, 0, R.string.Tgx101StoriesFoldersNone, chosen.contains(Tgx101Stories.FOLDERS_NONE)));
    showSettings(new SettingsWrapBuilder(R.id.btn_tgx101StoriesFolders)
      .addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.Tgx101StoriesFoldersHint))
      .setRawItems(items.toArray(new ListItem[0]))
      .setSaveStr(R.string.Done)
      .setIntDelegate((id, result) -> {
        java.util.Set<Integer> next = new java.util.HashSet<>();
        if (result.get(R.id.btn_tgx101StoriesFoldersNone) != 0) {
          next.add(Tgx101Stories.FOLDERS_NONE);
        } else if (result.get(R.id.btn_tgx101StoriesFoldersAll) == 0) {
          for (TdApi.ChatFolderInfo info : folders) {
            if (result.get(info.id + 1000000) != 0) next.add(info.id);
          }
        }
        Tgx101Stories.setFolders(next);
        adapter.updateValuedSettingById(R.id.btn_tgx101StoriesFolders);
        org.thunderdog.challegram.Tgx101Diag.mark("stories: folders " + next);
      }));
  }

  // TGx101 MagiX sections (user 2026-10-05, approved mockup ~/Desktop/TGX/Макеты/MagiX)

  // TGx101: MagiX → Notifications → «When the app is open», in Settings.TGX101_FOREGROUND_NOTIF_* order
  private static final int[] FOREGROUND_NOTIF_NAMES = {R.string.Tgx101ForegroundNotifShow, R.string.Tgx101ForegroundNotifQuiet, R.string.Tgx101ForegroundNotifHide};

  // TGx101 (approved mockup «Окна Material 3» В): a choice of two right in its row as pills, no window
  /** TGx101: where saved things land now, «Download/PlumaGram, Pictures/PlumaGram, Music/PlumaGram» */
  private static String tgx101SaveFolderPaths () {
    String sub = Settings.instance().tgx101SaveSubfolder();
    String tail = sub != null ? "/" + sub : "";
    return "Download" + tail + ", Pictures" + tail + ", Music" + tail;
  }

  private void tgx101AskSaveFolderName () {
    String own = Settings.instance().tgx101SaveFolderName();
    openInputAlert(Lang.getString(R.string.Tgx101SaveFolderName), Lang.getString(R.string.Tgx101SaveFolderNameHint), R.string.Save, R.string.Cancel, own, (inputView, result) -> {
      String clean = Settings.tgx101CleanFolderName(result);
      if (clean.isEmpty()) return false; // nothing usable: the field stays
      Settings.instance().setTgx101SaveFolderName(clean);
      Settings.instance().setTgx101SaveFolderMode(Settings.TGX101_SAVE_CUSTOM);
      adapter.updateValuedSettingById(R.id.btn_tgx101SaveFolder);
      return true;
    }, true);
  }

  /** TGx101: what holding a setting explains — the explanation lives here, not in the title (user 2026-11-08) */
  private static int tgx101HoldHint (int id) {
    if (id == R.id.btn_tgx101MediaDots) return R.string.Tgx101MediaDotsHint;
    if (id == R.id.btn_tgx101NavBarColor) return R.string.Tgx101NavBarColorHint;
    if (id == R.id.btn_tgx101SaveFolder) return R.string.Tgx101SaveFolderHint;
    if (id == R.id.btn_tgx101CompactBubbles) return R.string.Tgx101CompactBubblesHint;
    if (id == R.id.btn_tgx101KeepHighRate) return R.string.Tgx101KeepHighRateHint;
    if (id == R.id.btn_tgx101IdleCut) return R.string.Tgx101IdleCutHint;
    return 0;
  }

  private void tgx101BindPills (org.thunderdog.challegram.widget.Tgx101Pills pills, int id) {
    if (id == R.id.btn_tgx101FloatingInput) {
      int style = Settings.instance().tgx101InputStyle();
      pills.bind(Lang.getString(R.string.Tgx101InputStyle),
        new String[] {Lang.getString(R.string.Tgx101InputStyleFloating), Lang.getString(R.string.Tgx101InputStyleFlat)},
        style == 0 ? 0 : 1, index -> {
          boolean changed = (index == 0) != Settings.instance().useFloatingInput();
          Settings.instance().setUseFloatingInput(index == 0);
          if (index != 0) Settings.instance().setTgx101InputWell(false);
          adapter.updateItemById(R.id.btn_tgx101FloatingInput);
          if (tgx101Preview != null) tgx101Preview.invalidate();
          // user 2026-11-10: chats already made keep the old field — the restart is offered, as with fonts
          if (changed) tgx101AskRestart(R.string.Tgx101AppliesAfterRestart);
        });
    } else if (id == R.id.btn_tgx101NavBarColor) {
      pills.bind(Lang.getString(R.string.Tgx101NavBarColor),
        new String[] {Lang.getString(R.string.Tgx101NavBarStandard), Lang.getString(R.string.Tgx101NavBarField), Lang.getString(R.string.Tgx101NavBarClear)},
        Settings.instance().tgx101NavBarColor(), index -> {
          Settings.instance().setTgx101NavBarColor(index);
          adapter.updateItemById(R.id.btn_tgx101NavBarColor);
          context.tgx101RefreshNavBar();
          org.thunderdog.challegram.Tgx101Diag.mark("navigation bar colour: " + index);
        });
    } else if (id == R.id.btn_tgx101MediaDots) {
      pills.bind(Lang.getString(R.string.Tgx101MediaDots),
        new String[] {Lang.getString(R.string.Tgx101MediaDotsOn), Lang.getString(R.string.Tgx101MediaDotsHidden), Lang.getString(R.string.Tgx101MediaDotsOff)},
        Settings.instance().tgx101MediaDots(), index -> {
          Settings.instance().setTgx101MediaDots(index);
          adapter.updateItemById(R.id.btn_tgx101MediaDots);
        });
    } else if (id == R.id.btn_tgx101StoriesMode) {
      int current = Tgx101Stories.mode();
      pills.bind(Lang.getString(R.string.Tgx101StoriesMode),
        new String[] {Lang.getString(R.string.Tgx101StoriesModeHeader), Lang.getString(R.string.Tgx101StoriesModeRings)},
        current == Tgx101Stories.MODE_RINGS ? 1 : 0, index -> {
          Tgx101Stories.setMode(index == 1 ? Tgx101Stories.MODE_RINGS : Tgx101Stories.MODE_HEADER);
          adapter.updateItemById(R.id.btn_tgx101StoriesMode);
          UI.showToast(R.string.Tgx101StoriesModeRestart, android.widget.Toast.LENGTH_SHORT);
        });
    }
  }

  private static final int TGX101_APP_ICON_PICKER = 1, TGX101_PREVIEW = 2, TGX101_PILLS = 3;
  private Tgx101MagixPreview tgx101Preview;

  private static final int[] TGX101_SECTION_IDS = {
    R.id.btn_tgx101SectionChatList, R.id.btn_tgx101SectionStories, R.id.btn_tgx101SectionMessages, R.id.btn_tgx101SectionChannels,
    R.id.btn_tgx101SectionMedia, R.id.btn_tgx101SectionNotifications, R.id.btn_tgx101SectionText, R.id.btn_tgx101SectionCalls,
    R.id.btn_tgx101SectionTranslate, R.id.btn_tgx101SectionIcon, R.id.btn_tgx101SectionData,
    R.id.btn_tgx101SectionFeatures, // (user 2026-10-21) PlumaGram's own things: storage, bird, editors, AI — shown first
    R.id.btn_tgx101SectionNav, R.id.btn_tgx101SectionInput // (user 2026-10-23, MagiX revision) out of the overloaded «Chat list»
  };
  private static final int TGX101_SECTION_DATA = 10, TGX101_SECTION_FEATURES = 11, TGX101_SECTION_NAV = 12, TGX101_SECTION_INPUT = 13;

  // TGx101 (user 2026-11-29 «пункт „Сообщения и меню“ нужно разгрузить… с примерами»): its settings split by where they
  // show on the screen — screens of their own inside «Messages and menu», each with a live example on top
  private static final int TGX101_SUB_MENU = 20, TGX101_SUB_CHAT = 21, TGX101_SUB_VIEWER = 22;
  private static final int[] TGX101_SUB_SECTIONS = {TGX101_SUB_MENU, TGX101_SUB_CHAT, TGX101_SUB_VIEWER};
  private static final int[] TGX101_SUB_IDS = {R.id.btn_tgx101SubMenu, R.id.btn_tgx101SubChat, R.id.btn_tgx101SubViewer};
  private static final int[] TGX101_SUB_TITLES = {R.string.Tgx101SubMenu, R.string.Tgx101SubChat, R.string.Tgx101SubViewer};
  private static final int[] TGX101_SUB_HINTS = {R.string.Tgx101SubMenuHint, R.string.Tgx101SubChatHint, R.string.Tgx101SubViewerHint};
  private static final int[] TGX101_SUB_ICONS = {R.drawable.baseline_more_horiz_24, R.drawable.baseline_chat_bubble_24, R.drawable.baseline_image_24};

  private static int tgx101SubIndex (int section) {
    for (int k = 0; k < TGX101_SUB_SECTIONS.length; k++) if (TGX101_SUB_SECTIONS[k] == section) return k;
    return -1;
  }

  /** the screen inside «Messages and menu» a setting moved to, -1 — none */
  private static int tgx101SubOf (ListItem item) {
    int id = item.getId();
    if (id == R.id.btn_tgx101MessageMenu || id == R.id.btn_tgx101MessageMenuHand || id == R.id.btn_tgx101MessageMenuBlockIcons || id == R.id.btn_tgx101MessageMenuBlocks
      || id == R.id.btn_tgx101MenuOutlinedIcons || id == R.id.btn_tgx101MessageMenuOrder || id == R.id.btn_tgx101EmojiEffects || id == R.id.btn_tgx101MenuBlur
      || id == R.id.btn_tgx101MenuHidesKeyboard || id == R.id.btn_tgx101LongPressMenu || id == R.id.btn_tgx101MenuAtFinger) return TGX101_SUB_MENU;
    if (id == R.id.btn_tgx101PinnedHeader || id == R.id.btn_tgx101ChatMenuOrder || id == R.id.btn_tgx101Gestures || id == R.id.btn_tgx101SwipeActions || id == R.id.btn_tgx101TapMode || id == R.id.btn_tgx101DeleteStyle) return TGX101_SUB_CHAT;
    if (id == R.id.btn_tgx101ViewerBar || id == R.id.btn_tgx101ZoomPullClose || id == R.id.btn_tgx101PhotoOrientation || id == R.id.btn_tgx101VideoOrientation) return TGX101_SUB_VIEWER;
    return -1;
  }
  /** the order of the sections on MagiX's first screen */
  private static final int[] TGX101_SECTION_ORDER = {11, 0, 12, 13, 2, 3, 1, 4, 5, 6, 7, 8, 9, 10};
  /** for the settings search: MagiX's sections, the last one being Telegram X's own «Data» */
  /** the screens «Messages and menus» (section 2) was split into: their sections, titles and icons — for the settings search */
  public static int[][] tgx101SubScreens () {
    return new int[][] {TGX101_SUB_SECTIONS.clone(), TGX101_SUB_TITLES.clone(), TGX101_SUB_ICONS.clone()};
  }

  public static int[] tgx101SectionTitles () {
    return TGX101_SECTION_TITLES.clone();
  }

  /** the sections' icons, for the settings search's history */
  public static int[] tgx101SectionIcons () {
    return TGX101_SECTION_ICONS.clone();
  }

  private static final int[] TGX101_SECTION_TITLES = {
    R.string.Tgx101SectionChatList, R.string.Tgx101SectionStories, R.string.Tgx101SectionMessages, R.string.Tgx101SectionChannels,
    R.string.Tgx101SectionMedia, R.string.Tgx101SectionNotifications, R.string.Tgx101SectionText, R.string.Tgx101SectionCalls,
    R.string.Tgx101SectionTranslate, R.string.Tgx101SectionIcon, R.string.Tgx101SectionData, R.string.Tgx101SectionFeatures,
    R.string.Tgx101SectionNav, R.string.Tgx101SectionInput
  };
  private static final int[] TGX101_SECTION_HINTS = {
    R.string.Tgx101SectionChatListHint, R.string.Tgx101SectionStoriesHint, R.string.Tgx101SectionMessagesHint, R.string.Tgx101SectionChannelsHint,
    R.string.Tgx101SectionMediaHint, R.string.Tgx101SectionNotificationsHint, R.string.Tgx101SectionTextHint, R.string.Tgx101SectionCallsHint,
    R.string.Tgx101SectionTranslateHint, R.string.Tgx101SectionIconHint, R.string.Tgx101SectionDataHint, R.string.Tgx101SectionFeaturesHint,
    R.string.Tgx101SectionNavHint, R.string.Tgx101SectionInputHint
  };
  private static final int[] TGX101_SECTION_ICONS = {
    R.drawable.baseline_forum_24, R.drawable.baseline_history_24, R.drawable.baseline_chat_bubble_24, R.drawable.baseline_bullhorn_24,
    R.drawable.baseline_camera_alt_24, R.drawable.baseline_notifications_24, R.drawable.baseline_format_text_24, R.drawable.baseline_call_24,
    R.drawable.baseline_translate_24, R.drawable.baseline_palette_24, R.drawable.baseline_data_usage_24, R.drawable.baseline_stars_24,
    R.drawable.tgx101_menu_24, R.drawable.baseline_keyboard_24
  };

  // TGx101 (user 2026-11-23, approved mockup «Значки внизу меню»): the row of icons as in the menu; a tap on an icon
  // opens the list of actions — the ones already in the row greyed out, the current one ticked; the 5th place may be empty
  private void tgx101ShowBlockIcons () {
    final Tgx101Sheet.Handle[] h = new Tgx101Sheet.Handle[1];
    h[0] = Tgx101Sheet.show(this, () -> {
      adapter.updateValuedSettingById(R.id.btn_tgx101MessageMenuBlockIcons);
      adapter.updateValuedSettingById(R.id.btn_tgx101MessageMenuOrder);
    }, body -> tgx101FillBlockIcons(body));
  }

  private static int tgx101Place (int itemId) {
    for (int k = 0; k < Tgx101MessageMenu.ORDERABLE_IDS.length; k++) if (Tgx101MessageMenu.ORDERABLE_IDS[k] == itemId) return k;
    return -1;
  }

  private void tgx101SaveBlockIcons (List<Integer> ids) {
    StringBuilder places = new StringBuilder();
    for (int itemId : ids) {
      int k = tgx101Place(itemId);
      if (k < 0) continue;
      if (places.length() > 0) places.append(',');
      places.append(k);
    }
    Settings.instance().setTgx101MessageMenuBlockIcons(places.toString());
  }

  private void tgx101FillBlockIcons (android.widget.LinearLayout body) {
    body.removeAllViews();
    body.addView(Tgx101Sheet.title(context, Lang.getString(R.string.Tgx101MessageMenuView)));
    final boolean blocksOn = Settings.instance().tgx101MessageMenuBlocks();
    // (user 2026-11-23 «галочка не очевидна — поставь в нашем стиле, как везде»): the row with our switch, as in the settings
    android.widget.FrameLayout switchRow = new android.widget.FrameLayout(context);
    switchRow.setMinimumHeight(Screen.dp(56f));
    org.thunderdog.challegram.tool.Views.setClickable(switchRow);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(switchRow);
    android.widget.TextView switchLabel = new android.widget.TextView(context);
    switchLabel.setText(Lang.getString(R.string.Tgx101MessageMenuBlocks));
    switchLabel.setTextColor(Theme.textAccentColor());
    switchLabel.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16f);
    android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.LEFT);
    lp.leftMargin = Screen.dp(20f);
    switchRow.addView(switchLabel, lp);
    final org.thunderdog.challegram.component.base.TogglerView toggler = new org.thunderdog.challegram.component.base.TogglerView(context);
    toggler.init(blocksOn);
    android.widget.FrameLayout.LayoutParams tp = new android.widget.FrameLayout.LayoutParams(Screen.dp(74f), ViewGroup.LayoutParams.MATCH_PARENT, android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.RIGHT);
    tp.rightMargin = Screen.dp(6f);
    switchRow.addView(toggler, tp);
    switchRow.setOnClickListener(v -> {
      boolean on = !Settings.instance().tgx101MessageMenuBlocks();
      Settings.instance().setTgx101MessageMenuBlocks(on);
      toggler.setRadioEnabled(on, true);
      v.postDelayed(() -> tgx101FillBlockIcons(body), 180); // the switch moves first
    });
    body.addView(switchRow, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f)));
    android.widget.TextView iconsHeader = Tgx101Sheet.title(context, Lang.getString(R.string.Tgx101MessageMenuBlockIcons));
    iconsHeader.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
    body.addView(iconsHeader);
    final List<Integer> ids = new ArrayList<>();
    for (int itemId : Tgx101MessageMenu.blockIconIds()) ids.add(itemId);
    android.widget.LinearLayout row = new android.widget.LinearLayout(context);
    row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setColor(Theme.getColor(org.thunderdog.challegram.theme.ColorId.background));
    bg.setCornerRadius(Screen.dp(16f));
    row.setBackground(bg);
    for (int place = 0; place < Tgx101MessageMenu.MAX_BLOCK_ICONS; place++) {
      final int slot = place;
      android.widget.ImageView b = new android.widget.ImageView(context);
      b.setScaleType(android.widget.ImageView.ScaleType.CENTER);
      if (slot < ids.size()) {
        int k = tgx101Place(ids.get(slot));
        b.setImageResource(Tgx101MessageMenu.outlined(Tgx101MessageMenu.ORDERABLE_ICONS[k]));
        b.setColorFilter(Theme.getColor(org.thunderdog.challegram.theme.ColorId.text));
      } else {
        b.setImageResource(R.drawable.baseline_add_24);
        b.setColorFilter(Theme.getColor(org.thunderdog.challegram.theme.ColorId.icon));
      }
      org.thunderdog.challegram.tool.Views.setClickable(b);
      org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(b);
      b.setOnClickListener(v -> tgx101PickBlockIcon(body, ids, Math.min(slot, ids.size())));
      if (slot < ids.size()) {
        // (user 2026-11-23 «значки нужно дать возможность перемещать по удержанию»): hold an icon and drag it along the row
        final float[] drag = {Float.NaN, 0f};
        b.setOnLongClickListener(v -> {
          drag[0] = drag[1];
          if (android.os.Build.VERSION.SDK_INT >= 21) v.setElevation(Screen.dp(6f));
          v.animate().scaleX(1.15f).scaleY(1.15f).setDuration(120).start();
          org.thunderdog.challegram.tool.UI.forceVibrate(v, false);
          return true;
        });
        b.setOnTouchListener((v, e) -> {
          switch (e.getActionMasked()) {
            case android.view.MotionEvent.ACTION_DOWN:
              drag[1] = e.getRawX();
              drag[0] = Float.NaN;
              break;
            case android.view.MotionEvent.ACTION_MOVE:
              if (!Float.isNaN(drag[0])) {
                v.setTranslationX(e.getRawX() - drag[0]);
                v.getParent().requestDisallowInterceptTouchEvent(true);
                return true;
              }
              break;
            case android.view.MotionEvent.ACTION_UP:
            case android.view.MotionEvent.ACTION_CANCEL:
              if (!Float.isNaN(drag[0])) {
                float dx = e.getRawX() - drag[0];
                int to = Math.max(0, Math.min(ids.size() - 1, slot + Math.round(dx / Math.max(1, v.getWidth()))));
                drag[0] = Float.NaN;
                if (to != slot) {
                  Integer moved = ids.remove(slot);
                  ids.add(to, moved);
                  tgx101SaveBlockIcons(ids);
                }
                tgx101FillBlockIcons(body);
                return true;
              }
              break;
          }
          return false;
        });
      }
      row.addView(b, new android.widget.LinearLayout.LayoutParams(0, Screen.dp(56f), 1f));
    }
    android.widget.LinearLayout.LayoutParams rp = new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    rp.leftMargin = rp.rightMargin = Screen.dp(20f);
    rp.topMargin = Screen.dp(6f);
    body.addView(row, rp);
    if (!blocksOn) { // the menu is a list: its icons are greyed and can't be changed
      iconsHeader.setAlpha(.4f);
      row.setAlpha(.4f);
      for (int c = 0; c < row.getChildCount(); c++) {
        row.getChildAt(c).setEnabled(false);
        row.getChildAt(c).setOnLongClickListener(null);
        row.getChildAt(c).setOnTouchListener(null);
      }
    }
    android.widget.TextView hint = new android.widget.TextView(context);
    hint.setText(Lang.getString(R.string.Tgx101MessageMenuBlockIconsHint));
    hint.setTextColor(Theme.textDecentColor());
    hint.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13f);
    hint.setPadding(Screen.dp(20f), Screen.dp(12f), Screen.dp(20f), Screen.dp(16f));
    body.addView(hint);
  }

  private void tgx101PickBlockIcon (android.widget.LinearLayout body, List<Integer> ids, int slot) {
    body.removeAllViews();
    body.addView(Tgx101Sheet.title(context, Lang.getString(R.string.Tgx101MessageMenuBlockIcons) + " · " + (slot + 1)));
    final Integer current = slot < ids.size() ? ids.get(slot) : null;
    if (slot >= Tgx101MessageMenu.MIN_BLOCK_ICONS && current != null && slot == ids.size() - 1) {
      body.addView(Tgx101Sheet.row(context, R.drawable.baseline_remove_circle_24, 0, Lang.getString(R.string.Tgx101Empty), null, false, v -> {
        ids.remove(slot);
        tgx101SaveBlockIcons(ids);
        tgx101FillBlockIcons(body);
      }));
    }
    for (int k = 0; k < Tgx101MessageMenu.ORDERABLE_IDS.length; k++) {
      final int itemId = Tgx101MessageMenu.ORDERABLE_IDS[k];
      if (itemId == R.id.btn_messageMore || itemId == R.id.btn_tgx101SelectInPlace) continue;
      boolean used = ids.contains(itemId) && (current == null || current != itemId);
      boolean isCurrent = current != null && current == itemId;
      View r = Tgx101Sheet.row(context, Tgx101MessageMenu.outlined(Tgx101MessageMenu.ORDERABLE_ICONS[k]), 0, Lang.getString(Tgx101MessageMenu.ORDERABLE_NAMES[k]),
        used ? Lang.getString(R.string.Tgx101InRow) : null, isCurrent, used ? null : v -> {
          if (slot < ids.size()) ids.set(slot, itemId); else ids.add(itemId);
          tgx101SaveBlockIcons(ids);
          tgx101FillBlockIcons(body);
        });
      if (used) {
        r.setAlpha(.4f);
        r.setClickable(false);
      }
      body.addView(r);
    }
  }

  private static int tgx101SectionIndex (int id) {
    for (int i = 0; i < TGX101_SECTION_IDS.length; i++) {
      if (TGX101_SECTION_IDS[i] == id) return i;
    }
    return -1;
  }

  /** Which section a MagiX setting goes to; the last one (data) also gets anything not listed */
  private static int tgx101SectionOf (ListItem item) {
    int id = item.getId();
    if (id == R.id.btn_toggleNewSetting) {
      long flag = item.getLongId();
      if (flag == Settings.SETTING_FLAG_PAUSE_MEDIA_ON_RECORD || flag == Settings.SETTING_FLAG_SEND_PHOTOS_IN_HD) return 4;
      if (flag == Settings.SETTING_FLAG_KEEP_ALIVE_CONNECTION) return 5; // user 2026-10-06: looked for it under «Notifications»
      if (flag == Settings.SETTING_FLAG_WRITE_CONTACTS_TO_PHONEBOOK) return 0; // with the other contacts settings: the data section opens Telegram X's own screen, it was unreachable
      return TGX101_SECTION_DATA;
    }
    // (user 2026-10-23, MagiX revision — Ревизия-MagiX-список.md) the side / bottom menu and the bird together; the field's
    // things together; filters with the messages; quick calls with the calls
    if (id == R.id.btn_tgx101NavCapsule || id == R.id.btn_tgx101CapsuleTabs || id == R.id.btn_tgx101CapsuleMenu || id == R.id.btn_tgx101ContactsMenu || id == R.id.btn_tgx101ChatsHoldMenu
      || id == R.id.btn_tgx101DrawerOrder || id == R.id.btn_tgx101HidePhone || id == R.id.btn_tgx101CapsuleScrollHide
      || id == R.id.btn_tgx101Bird || id == R.id.btn_tgx101BirdRing || id == R.id.btn_tgx101SwipeToStorage || id == R.id.btn_tgx101SolidControls || id == R.id.btn_tgx101NavBarColor) return TGX101_SECTION_NAV;
    if (id == R.id.btn_tgx101FloatingInput || id == R.id.btn_tgx101BottomGap || id == R.id.btn_tgx101SwipeKeyboard || id == R.id.btn_tgx101HideInputCamera || id == R.id.btn_tgx101HideInputCommands || id == R.id.btn_tgx101InputSenderAvatar
      || id == R.id.btn_tgx101HideInputEmoji || id == R.id.btn_tgx101SwapClipEmoji || id == R.id.btn_tgx101FieldLine || id == R.id.btn_tgx101VoiceAnim || id == R.id.btn_tgx101FormatMenu || id == R.id.btn_tgx101TextEditor) return TGX101_SECTION_INPUT;
    if (id == R.id.btn_tgx101QuickCalls) return 7;
    if (id == R.id.btn_tgx101Filters || id == R.id.btn_tgx101HideBlocked || id == R.id.btn_tgx101CompactBubbles || id == R.id.btn_tgx101RememberChatPlace) return 2;
    if (id == R.id.btn_tgx101SavedSettingsOpen || id == R.id.btn_tgx101AiAll || id == R.id.btn_tgx101AiCompose || id == R.id.btn_tgx101AiSummary || id == R.id.btn_tgx101AiMissed || id == R.id.btn_tgx101AiSort || id == R.id.btn_tgx101Peek
      || id == R.id.btn_tgx101AiOpen || id == R.id.btn_tgx101BirdOpen) return TGX101_SECTION_FEATURES;
    if (id == R.id.btn_pullToSearch || id == R.id.btn_tgx101ChatsFlat || id == R.id.btn_tgx101ChatsTags) return 0;
    if (id == R.id.btn_tgx101StoriesMode || id == R.id.btn_tgx101StoriesFolders) return 1;
    if (id == R.id.btn_tgx101ChatMenuOrder || id == R.id.btn_tgx101ShowPeerIds || id == R.id.btn_tgx101MessageOnline) return 2;
    if (id == R.id.btn_tgx101SwipeActions || id == R.id.btn_tgx101Haptics || id == R.id.btn_tgx101MenuBlur || id == R.id.btn_tgx101MenuHidesKeyboard || id == R.id.btn_tgx101LongPressMenu || id == R.id.btn_tgx101MenuAtFinger || id == R.id.btn_tgx101MessageMenu || id == R.id.btn_tgx101MessageMenuHand || id == R.id.btn_tgx101MessageMenuBlocks || id == R.id.btn_tgx101MessageMenuBlockIcons || id == R.id.btn_tgx101MenuOutlinedIcons || id == R.id.btn_tgx101ViewerBar || id == R.id.btn_tgx101EmojiEffects || id == R.id.btn_tgx101PinnedHeader || id == R.id.btn_tgx101MessageMenuOrder
      || id == R.id.btn_tgx101TapMode || id == R.id.btn_tgx101Gestures || id == R.id.btn_tgx101DeleteStyle) return 2;
    // quick replies to a call by message — with the calls (user 2026-10-22 «быстрые ответы на звонок перенести в «Звонки»»)
    if (id == R.id.btn_tgx101QuickReply1 || id == R.id.btn_tgx101QuickReply2 || id == R.id.btn_tgx101QuickReply3
      || id == R.id.btn_tgx101QuickReply4 || id == R.id.btn_tgx101QuickReply5) return 7;
    if (id == R.id.btn_tgx101HideCompose || id == R.id.btn_tgx101HideJoin || id == R.id.btn_tgx101HideSponsored) return 0;
    if (id == R.id.btn_tgx101HideInputCamera || id == R.id.btn_tgx101HideInputCommands || id == R.id.btn_tgx101InputSenderAvatar || id == R.id.btn_tgx101HideInputEmoji || id == R.id.btn_tgx101SwapClipEmoji || id == R.id.btn_tgx101HidePhone || id == R.id.btn_tgx101NavCapsule || id == R.id.btn_tgx101DrawerOrder || id == R.id.btn_tgx101SearchHoldProxy || id == R.id.btn_tgx101CapsuleScrollHide || id == R.id.btn_tgx101CapsuleMenu || id == R.id.btn_tgx101CapsuleTabs || id == R.id.btn_tgx101ContactsMenu || id == R.id.btn_tgx101ChatsHoldMenu || id == R.id.btn_tgx101QuickCalls) return 0;
    if (id == R.id.btn_tgx101RearRounds || id == R.id.btn_tgx101RoundRememberCamera || id == R.id.btn_tgx101RoundAskCamera) return 4;
    if (id == R.id.btn_tgx101NoAnimation || id == R.id.btn_tgx101MediaDots || id == R.id.btn_tgx101SaveFolder) return 4; // «Media»
    if (id == R.id.btn_tgx101HideAllReactions || id == R.id.btn_tgx101HideChannelReactions || id == R.id.btn_tgx101NextChannelSwipe || id == R.id.btn_tgx101NextChannelBackToList || id == R.id.btn_showDiscussButton || id == R.id.btn_showCommentsButton
      || id == R.id.btn_showChannelMuteButton || id == R.id.btn_tgx101ChannelMuteBell || id == R.id.btn_hideSubscribeLink || id == R.id.btn_separateChannelPosts || id == R.id.btn_tgx101TypeMedia) return 3;
    if (id == R.id.btn_tgx101VoiceQueue || id == R.id.btn_tgx101VoiceMic || id == R.id.btn_tgx101CameraInAttach || id == R.id.btn_tgx101ZoomPullClose || id == R.id.btn_tgx101PhotoOrientation || id == R.id.btn_tgx101VideoOrientation || id == R.id.btn_roundVideoQuality
      || id == R.id.btn_roundStabilization) return 4;
    if (id == R.id.btn_tgx101Snooze || id == R.id.btn_tgx101ForegroundNotif || id == R.id.btn_tgx101KeepHighRate || id == R.id.btn_tgx101IdleCut) return 5;
    if (id == R.id.btn_tgx101AppIcon || id == R.id.btn_tgx101NotificationPlane) return 9; // user 2026-10-14: the plane icon goes with the app icon
    if (id == R.id.btn_tgx101UiText || id == R.id.btn_tgx101HeaderIcons || id == R.id.btn_tgx101UiBold || id == R.id.btn_tgx101ChatListTextSize || id == R.id.btn_tgx101Font || id == R.id.btn_tgx101InputFontScale || id == R.id.btn_tgx101TextWeight || id == R.id.btn_chatFontSize || id == R.id.btn_bigEmojiSize) return 6;
    if (id == R.id.btn_tgx101CallBar || id == R.id.btn_tgx101NewCallScreen || id == R.id.btn_tgx101CallPhoto || id == R.id.btn_tgx101CallCard || id == R.id.btn_tgx101CallPattern
      || id == R.id.btn_tgx101RingRamp || id == R.id.btn_tgx101RingRampTime || id == R.id.btn_tgx101RingStart || id == R.id.btn_tgx101CallBubble) return 7;
    if (id == R.id.btn_tgx101TranslateOnDevice || id == R.id.btn_tgx101TranslateModels || id == R.id.btn_tgx101SpeechModel || id == R.id.btn_tgx101SpeechEngine || id == R.id.btn_tgx101SuggestChatTranslation || id == R.id.btn_tgx101FakeNoPremium) return 8;
    return 10;
  }

  /** The full MagiX list was built; keep the section list (root) or this section's settings, grouped under their old headers */
  private void tgx101ApplySection () {
    List<ListItem> all = new java.util.ArrayList<>(adapter.getItems());
    List<ListItem> out = new java.util.ArrayList<>();
    out.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    if (tgx101Section < 0) {
      out.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      for (int k = 0; k < TGX101_SECTION_ORDER.length; k++) {
        int i = TGX101_SECTION_ORDER[k];
        if (k > 0) out.add(new ListItem(ListItem.TYPE_SEPARATOR));
        out.add(new ListItem(ListItem.TYPE_VALUED_SETTING, TGX101_SECTION_IDS[i], TGX101_SECTION_ICONS[i], TGX101_SECTION_TITLES[i]));
        if (i == 2) {
          // (user 2026-11-13 «"подтверждение" отдельный пункт в меню MagiX»): right after «Messages and menu»
          out.add(new ListItem(ListItem.TYPE_SEPARATOR));
          out.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101SectionConfirm, R.drawable.baseline_playlist_add_check_24, R.string.Tgx101Confirm));
        }
      }
      out.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      // TGx101 (approved mockup «Копия настроек», variant В): the whole app's settings to a file and back
      out.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      out.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_tgx101Backup, R.drawable.baseline_import_export_24, R.string.Tgx101Backup));
      out.add(new ListItem(ListItem.TYPE_SEPARATOR));
      // (user 2026-10-23, MagiX revision) it sat under «Data», which opens Telegram X's own screen — nowhere to be seen
      out.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101SameSettings, R.drawable.baseline_group_24, R.string.Tgx101SameSettings));
      out.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      out.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101SameSettingsHint));
      adapter.setItems(out.toArray(new ListItem[0]), false);
      return;
    }
    // TGx101 (approved mockup «Фильтры и живые примеры» Е/Ж/З): a live example over the sections whose switches change
    // what the screen looks like
    int previewMode = tgx101Section == 3 ? Tgx101MagixPreview.MODE_CHANNEL : tgx101Section == TGX101_SECTION_INPUT ? Tgx101MagixPreview.MODE_INPUT : tgx101Section == TGX101_SECTION_NAV ? Tgx101MagixPreview.MODE_NAV
      : tgx101Section == TGX101_SUB_MENU ? Tgx101MagixPreview.MODE_MENU : tgx101Section == TGX101_SUB_CHAT ? Tgx101MagixPreview.MODE_CHAT : tgx101Section == TGX101_SUB_VIEWER ? Tgx101MagixPreview.MODE_VIEWER : -1;
    if (previewMode != -1) {
      out.add(new ListItem(ListItem.TYPE_CUSTOM - TGX101_PREVIEW, R.id.btn_tgx101MagixPreview).setLongId(previewMode));
    }
    if (tgx101Section == 2) {
      // the screens it was split into, first
      out.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      for (int k = 0; k < TGX101_SUB_IDS.length; k++) {
        if (k > 0) out.add(new ListItem(ListItem.TYPE_SEPARATOR));
        out.add(new ListItem(ListItem.TYPE_VALUED_SETTING, TGX101_SUB_IDS[k], TGX101_SUB_ICONS[k], TGX101_SUB_TITLES[k]));
      }
      out.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }
    final boolean sub = tgx101SubIndex(tgx101Section) != -1;
    // walk the blocks: HEADER, SHADOW_TOP, items / separators (a description may sit inside), SHADOW_BOTTOM, description
    ListItem header = null;
    List<ListItem> kept = new java.util.ArrayList<>();
    int blockCount = 0;
    boolean afterKeptBlock = false;
    for (int i = 0; i < all.size(); i++) {
      ListItem item = all.get(i);
      int type = item.getViewType();
      if (type == ListItem.TYPE_HEADER) {
        header = item;
        kept.clear();
        blockCount = 0;
        afterKeptBlock = false;
      } else if (type == ListItem.TYPE_SHADOW_TOP) {
        afterKeptBlock = false;
      } else if (type == ListItem.TYPE_SHADOW_BOTTOM) {
        if (!kept.isEmpty()) {
          // the old header only when most of its block came along (a lone «Quiet» is not «Recording and photos»)
          if (header != null && kept.size() * 2 >= blockCount) out.add(header);
          out.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
          for (int k = 0; k < kept.size(); k++) {
            if (k > 0) out.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
            out.add(kept.get(k));
          }
          out.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
          afterKeptBlock = kept.size() == blockCount; // its description only when the whole block is here
        }
        header = null;
        kept.clear();
        blockCount = 0;
      } else if (type == ListItem.TYPE_DESCRIPTION) {
        if (afterKeptBlock && i > 0 && all.get(i - 1).getViewType() == ListItem.TYPE_SHADOW_BOTTOM) out.add(item);
        afterKeptBlock = false;
      } else if (type != ListItem.TYPE_SEPARATOR_FULL && type != ListItem.TYPE_SEPARATOR
        && type != ListItem.TYPE_EMPTY_OFFSET_SMALL && type != ListItem.TYPE_EMPTY_OFFSET && item.getId() != 0) {
        blockCount++;
        boolean here = sub ? tgx101SubOf(item) == tgx101Section : tgx101SectionOf(item) == tgx101Section && tgx101SubOf(item) == -1;
        if (here && !(item.getId() == R.id.btn_tgx101KeepHighRate && android.os.Build.VERSION.SDK_INT < 35)) kept.add(item); // the rate: Android 15+ only
      }
    }
    adapter.setItems(out.toArray(new ListItem[0]), false);
  }


  /** TGx101 test builds (user 2026-10-08 11:3x «приведи MagiX в порядок»): settings that are fixed now go, the long chat
   *  list section is split into labelled groups */
  private static ListItem[] tgx101TestItems (ListItem[] raw) {
    java.util.Set<Integer> gone = new java.util.HashSet<>(java.util.Arrays.asList(
      // R.id.btn_tgx101FloatingInput — back as a choice (user 2026-10-23, the docked field in variant Б)
      R.id.btn_tgx101TextEditor, R.id.btn_tgx101MenuAtFinger, // always on (the hand choice is back — user 2026-10-08 15:40)
      R.id.btn_tgx101MenuHidesKeyboard)); // the keyboard never closes for the menu
    if (true /* all T changes in the release (user 2026-10-08) */) {
      gone.add(R.id.btn_tgx101NewCallScreen); // always on in test builds (user 2026-10-08)
      gone.add(R.id.btn_tgx101ZoomPullClose);
    }
    int[] bottomMenu = {R.id.btn_tgx101ChatsHoldMenu, R.id.btn_tgx101CapsuleMenu, R.id.btn_tgx101ContactsMenu, R.id.btn_tgx101QuickCalls, R.id.btn_tgx101BottomGap, R.id.btn_tgx101HideCompose};
    int[] inputButtons = {R.id.btn_tgx101HideInputCamera, R.id.btn_tgx101HideInputCommands, R.id.btn_tgx101InputSenderAvatar, R.id.btn_tgx101HideInputEmoji, R.id.btn_tgx101SwapClipEmoji, R.id.btn_tgx101FieldLine, R.id.btn_tgx101VoiceAnim}; // «Line and pulse while typing» gone (user 2026-11-18 «функция не нужна»)
    // TGx101 (user 2026-10-12 14:52 «не видно где выключатель рекламы»): channel switches get their own section
    int[] channels = {R.id.btn_tgx101HideSponsored, R.id.btn_tgx101HideJoin};
    int[] other = {R.id.btn_tgx101RearRounds, R.id.btn_tgx101RoundRememberCamera, R.id.btn_tgx101RoundAskCamera, R.id.btn_tgx101HidePhone, R.id.btn_tgx101NotificationPlane, R.id.btn_tgx101ForegroundNotif};
    java.util.Map<Integer, ListItem> byId = new java.util.HashMap<>();
    byId.put(R.id.btn_tgx101HideCompose, new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101HideCompose, 0, R.string.Tgx101HideCompose));
    byId.put(R.id.btn_tgx101HideJoin, new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101HideJoin, 0, R.string.Tgx101HideJoin));
    byId.put(R.id.btn_tgx101HideSponsored, new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101HideSponsored, 0, R.string.Tgx101HideSponsored));
    for (ListItem item : raw) if (item.getId() != 0) byId.put(item.getId(), item);
    java.util.Set<Integer> moved = new java.util.HashSet<>();
    for (int[] g : new int[][] {bottomMenu, inputButtons, channels, other}) for (int id : g) moved.add(id);
    java.util.List<ListItem> out = new java.util.ArrayList<>();
    for (int i = 0; i < raw.length; i++) {
      ListItem item = raw[i];
      int id = item.getId();
      if (gone.contains(id) || moved.contains(id)) {
        if (i + 1 < raw.length && raw[i + 1].getViewType() == ListItem.TYPE_SEPARATOR_FULL) i++;
        continue;
      }
      // the bottom gap moved out: the chat list section's hint keeps only its pull-to-search part
      if (item.getViewType() == ListItem.TYPE_SEPARATOR_FULL && i + 1 < raw.length && raw[i + 1].getViewType() == ListItem.TYPE_DESCRIPTION && !out.isEmpty() && out.get(out.size() - 1).getViewType() == ListItem.TYPE_SEPARATOR_FULL) {
        continue;
      }
      out.add(item);
      if (item.getViewType() == ListItem.TYPE_SHADOW_BOTTOM && i > 0 && tgx101SectionHas(raw, i, R.id.btn_pullToSearch)) {
        tgx101AddGroup(out, byId, R.string.Tgx101SectionBottomMenu, bottomMenu, 0);
        tgx101AddGroup(out, byId, R.string.Tgx101SectionInputButtons, inputButtons, R.string.Tgx101SectionInputButtonsHint);
        tgx101AddGroup(out, byId, R.string.Tgx101SectionChannelsAds, channels, R.string.Tgx101SectionChannelsAdsHint);
        tgx101AddGroup(out, byId, R.string.Tgx101SectionOther, other, 0);
      }
    }
    // no separator right before a section's end
    for (int i = out.size() - 2; i >= 0; i--) {
      if (out.get(i).getViewType() == ListItem.TYPE_SEPARATOR_FULL && (out.get(i + 1).getViewType() == ListItem.TYPE_SHADOW_BOTTOM || out.get(i + 1).getViewType() == ListItem.TYPE_DESCRIPTION)) out.remove(i);
    }
    return out.toArray(new ListItem[0]);
  }

  private static boolean tgx101SectionHas (ListItem[] raw, int shadowBottom, int id) {
    for (int i = shadowBottom - 1; i >= 0 && raw[i].getViewType() != ListItem.TYPE_SHADOW_TOP; i--) if (raw[i].getId() == id) return true;
    return false;
  }

  private static void tgx101AddGroup (java.util.List<ListItem> out, java.util.Map<Integer, ListItem> byId, int title, int[] ids, int hint) {
    out.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, title));
    out.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    boolean first = true;
    for (int id : ids) {
      ListItem item = byId.get(id);
      if (item == null) continue;
      if (!first) out.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      out.add(item);
      first = false;
    }
    out.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    if (hint != 0) out.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, hint));
  }

  @Override
  public void onClick (View v) {
    if (tgx101Preview != null) {
      final Tgx101MagixPreview preview = tgx101Preview;
      UI.post(preview::invalidate); // after the switch below has saved its value
    }
    final int id = v.getId();
    final boolean toggleResult = adapter.toggleView(v);
    if (id == R.id.btn_tgx101SectionConfirm) {
      navigateTo(new Tgx101ConfirmController(context, tdlib));
      return;
    }
    for (int k = 0; k < TGX101_SUB_IDS.length; k++) {
      if (TGX101_SUB_IDS[k] == id) {
        SettingsDataController c = new SettingsDataController(context, tdlib);
        c.setArguments(new Args(MODE_TGX101).setTgx101Section(TGX101_SUB_SECTIONS[k]));
        navigateTo(c);
        return;
      }
    }
    int tgx101SectionIndex = tgx101SectionIndex(id);
    if (tgx101SectionIndex != -1) {
      if (tgx101SectionIndex == TGX101_SECTION_DATA) {
        navigateTo(new SettingsDataController(context, tdlib)); // Telegram X's own «Data and storage»
        return;
      }
      SettingsDataController c = new SettingsDataController(context, tdlib);
      c.setArguments(new Args(MODE_TGX101).setTgx101Section(tgx101SectionIndex));
      navigateTo(c);
      return;
    }


    if (id == R.id.btn_resetNetworkStats) {
      showOptions(Lang.getString(R.string.ResetStatsHint), new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {Lang.getString(R.string.Reset), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_forever_24, R.drawable.baseline_cancel_24}, (itemView, optionId) -> {
        if (optionId == R.id.btn_delete) {
          tdlib.client().send(new TdApi.ResetNetworkStatistics(), object -> {
            switch (object.getConstructor()) {
              case TdApi.Ok.CONSTRUCTOR: {
                tdlib.client().send(new TdApi.GetNetworkStatistics(), SettingsDataController.this);
                break;
              }
              case TdApi.Error.CONSTRUCTOR: {
                UI.showError(object);
                break;
              }
            }
          });
        }
        return true;
      });
    } else if (id == R.id.btn_storageUsage) {
      SettingsCacheController cacheController = new SettingsCacheController(context, tdlib);
      cacheController.setArguments(this);
      navigateTo(cacheController);
    } else if (id == R.id.btn_dataUsageTotal) {
      if (networkStats == null) {
        return;
      }
      SettingsDataController c = new SettingsDataController(context, tdlib);
      c.setArguments(new Args(MODE_STATISTICS).setData(networkStats));
      navigateTo(c);
    } else if (id == R.id.btn_dataUsageMobile || id == R.id.btn_dataUsageWiFi || id == R.id.btn_dataUsageRoaming) {
      if (networkStats == null) {
        return;
      }

      int type;
      if (id == R.id.btn_dataUsageMobile) {
        type = TGNetworkStats.TYPE_MOBILE;
      } else if (id == R.id.btn_dataUsageRoaming) {
        type = TGNetworkStats.TYPE_ROAMING;
      } else if (id == R.id.btn_dataUsageWiFi) {
        type = TGNetworkStats.TYPE_WIFI;
      } else {
        return;
      }

      SettingsNetworkStatsController c = new SettingsNetworkStatsController(context, tdlib);
      c.setArguments(new SettingsNetworkStatsController.Args(type, networkStats));
      navigateTo(c);
    } else if (id == R.id.btn_tgx101RingStart) {
      int ms = Settings.instance().getTgx101RingStartMs();
      String current = ms > 0 ? (ms / 60000) + ":" + String.format(java.util.Locale.US, "%02d", (ms / 1000) % 60) : "";
      openInputAlert(Lang.getString(R.string.Tgx101RingStart), Lang.getString(R.string.Tgx101RingStartHint), R.string.Done, R.string.Cancel, current, (inputView, result) -> {
        String text = result.trim().replace('.', ':').replace(',', ':');
        int seconds;
        try {
          if (text.isEmpty()) {
            seconds = 0;
          } else if (text.contains(":")) {
            String[] parts = text.split(":");
            seconds = Integer.parseInt(parts[0].trim()) * 60 + Integer.parseInt(parts[1].trim());
          } else {
            seconds = Integer.parseInt(text);
          }
        } catch (Throwable t) {
          return false;
        }
        Settings.instance().setTgx101RingStartMs(seconds * 1000);
        org.thunderdog.challegram.Tgx101Diag.mark("ringtone: starts at " + seconds + " s");
        adapter.updateValuedSettingById(R.id.btn_tgx101RingStart);
        return true;
      }, true);
    } else if (id == R.id.btn_tgx101RingRampTime) {
      int current = Settings.instance().getTgx101RingRampSeconds();
      int[] ids = {R.id.btn_tgx101RingRamp5, R.id.btn_tgx101RingRamp10, R.id.btn_tgx101RingRamp15, R.id.btn_tgx101RingRamp20, R.id.btn_tgx101RingRamp30};
      ListItem[] items = new ListItem[ids.length];
      for (int k = 0; k < ids.length; k++) {
        int seconds = Settings.TGX101_RING_RAMP_OPTIONS[k];
        items[k] = new ListItem(ListItem.TYPE_RADIO_OPTION, ids[k], 0, Lang.getString(R.string.Tgx101RingRampSeconds, seconds), id, current == seconds);
      }
      showSettings(new SettingsWrapBuilder(id).addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.Tgx101RingRampHint)).setRawItems(items).setIntDelegate(this));
    } else if (id == R.id.btn_lessDataForCalls) {
      showSettings(new SettingsWrapBuilder(id).addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.UseLessDataForCallsDesc)).setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_disabled, 0, R.string.Never, id, tdlib.files().getVoipDataSavingOption() == DataSavingOption.NEVER),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_roaming, 0, R.string.OnRoaming, id, tdlib.files().getVoipDataSavingOption() == DataSavingOption.ROAMING),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_mobile, 0, R.string.OnMobileNetwork, id, tdlib.files().getVoipDataSavingOption() == DataSavingOption.MOBILE),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_always, 0, R.string.UseLessDataAlways, id, tdlib.files().getVoipDataSavingOption() == DataSavingOption.ALWAYS)
      }).setIntDelegate(this));
    } else if (id == R.id.btn_tgx101FloatingInput) {
      // (user 2026-10-23) three looks: floating, docked flat (А), docked with the well (Б); applies to chats opened afterwards
      int style = Settings.instance().tgx101InputStyle();
      showOptions(Lang.getString(R.string.Tgx101InputStyle), new int[] {R.id.btn_tgx101InputStyleFloating, R.id.btn_tgx101InputStyleFlat},
        new String[] {Lang.getString(R.string.Tgx101InputStyleFloating) + (style == 0 ? "  ✓" : ""), Lang.getString(R.string.Tgx101InputStyleFlat) + (style != 0 ? "  ✓" : "")}, null, null, (optionView, optionId) -> {
          Settings.instance().setUseFloatingInput(optionId == R.id.btn_tgx101InputStyleFloating);
          if (optionId != R.id.btn_tgx101InputStyleFloating) Settings.instance().setTgx101InputWell(optionId == R.id.btn_tgx101InputStyleWell);
          adapter.updateValuedSettingById(R.id.btn_tgx101FloatingInput);
          return true;
        });
    } else if (id == R.id.btn_tgx101BottomGap) {
      Settings.instance().setBottomGapEnabled(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101SwipeKeyboard) {
      Settings.instance().setTgx101SwipeKeyboard(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101NotificationPlane) {
      Settings.instance().setTgx101NotificationPlane(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101Filters) {
      navigateTo(new Tgx101FiltersController(context, tdlib));
    } else if (id == R.id.btn_pullToSearch) {
      // TGx101 (user 2026-10-12 14:54): what a pull down at the top of the chat list does
      showOptions(Lang.getString(R.string.Tgx101PullAction), new int[] {R.id.btn_search, R.id.btn_tgx101NewStory, R.id.btn_disabled},
        new String[] {Lang.getString(R.string.Tgx101PullSearch), Lang.getString(R.string.Tgx101PullStories), Lang.getString(R.string.Tgx101PullNothing)},
        null, new int[] {R.drawable.baseline_search_24, R.drawable.baseline_camera_alt_24, R.drawable.baseline_block_24}, (optionView, optionId) -> {
          int action = optionId == R.id.btn_tgx101NewStory ? Settings.TGX101_PULL_STORIES : optionId == R.id.btn_disabled ? Settings.TGX101_PULL_NOTHING : Settings.TGX101_PULL_SEARCH;
          Settings.instance().setTgx101PullAction(action);
          adapter.updateValuedSettingById(R.id.btn_pullToSearch);
          return true;
        });
    } else if (id == R.id.btn_showDiscussButton) {
      Settings.instance().setShowDiscussButton(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101CallPhoto) {
      showCallPhotoModes();
    } else if (id == R.id.btn_tgx101CallCard) {
      showCallCardModes();
    } else if (id == R.id.btn_tgx101CallPattern) {
      Settings.instance().setCallPattern(toggleResult ? Settings.CALL_PATTERN_PAPER_PLANES : Settings.CALL_PATTERN_NONE); // the view was already toggled above
    } else if (id == R.id.btn_tgx101RingRamp) {
      Settings.instance().setRingRampEnabled(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101CallBubble) {
      Settings.instance().setTgx101CallBubble(toggleResult);
      if (toggleResult && !Tgx101CallBubble.canDrawOverlays(context())) Tgx101CallBubble.requestPermission(context()); // «Display over other apps»
    } else if (id == R.id.btn_tgx101CapsuleMenu) {
      tgx101ChooseHoldMenu(id, MainController.TGX101_CAPSULE_MENU_TITLES, Settings.instance().tgx101CapsuleMenu(), mask -> Settings.instance().setTgx101CapsuleMenu(mask));
    } else if (id == R.id.btn_tgx101ContactsMenu) {
      tgx101ChooseHoldMenu(id, MainController.TGX101_CONTACTS_MENU_TITLES, Settings.instance().tgx101ContactsMenu(), mask -> Settings.instance().setTgx101ContactsMenu(mask));
    } else if (id == R.id.btn_tgx101QuickCalls) {
      Tgx101QuickCalls.openEditor(this, tdlib);
    } else if (id == R.id.btn_tgx101StoriesFolders) {
      tgx101ChooseStoriesFolders();
    } else if (id == R.id.btn_tgx101StoriesMode) {
      int current = Tgx101Stories.mode();
      // (user 2026-11-01 «историю над чатами убираем как опцию, она конфликтует с архивом»): no strip above the chats
      showOptions(Lang.getString(R.string.Tgx101StoriesMode), new int[] {3, 2},
        new String[] {
          Lang.getString(R.string.Tgx101StoriesModeHeader) + (current == Tgx101Stories.MODE_HEADER ? "  ✓" : ""),
          Lang.getString(R.string.Tgx101StoriesModeRings) + (current == Tgx101Stories.MODE_RINGS ? "  ✓" : "")
        }, null, null, (itemView, optionId) -> {
          Tgx101Stories.setMode(optionId == 2 ? Tgx101Stories.MODE_RINGS : Tgx101Stories.MODE_HEADER);
          adapter.updateValuedSettingById(R.id.btn_tgx101StoriesMode);
          UI.showToast(R.string.Tgx101StoriesModeRestart, android.widget.Toast.LENGTH_SHORT);
          return true;
        });
    } else if (id == R.id.btn_tgx101NextChannelBackToList) {
      Settings.instance().setTgx101NextChannelBackToList(toggleResult);
    } else if (id == R.id.btn_tgx101RememberChatPlace) {
      Settings.instance().setTgx101RememberChatPlace(toggleResult);
    } else if (id == R.id.btn_tgx101NextChannelSwipe) {
      Settings.instance().setTgx101NextChannelSwipe(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101HideAllReactions) {
      Settings.instance().setTgx101HideAllReactions(toggleResult);
    } else if (id == R.id.btn_tgx101HideInputCamera) {
      Settings.instance().setTgx101HideInputCamera(toggleResult);
    } else if (id == R.id.btn_tgx101InputSenderAvatar) {
      Settings.instance().setTgx101InputSenderAvatar(toggleResult);
    } else if (id == R.id.btn_tgx101HideInputCommands) {
      Settings.instance().setTgx101HideInputCommands(toggleResult);
    } else if (id == R.id.btn_tgx101Bird) {
      Settings.instance().setTgx101Bird(toggleResult);
    } else if (id == R.id.btn_tgx101SwipeToStorage) {
      Settings.instance().setTgx101SwipeToStorage(toggleResult);
    } else if (id == R.id.btn_tgx101BirdRing) {
      Tgx101GesturesController.chooseBirdRing(this, () -> adapter.updateValuedSettingById(R.id.btn_tgx101BirdRing));
    } else if (id == R.id.btn_tgx101NoAnimation) {
      Settings.instance().setTgx101NoAnimation(toggleResult);
      Settings.instance().setAutoplayGIFs(!toggleResult); // (user 2026-10-26 17:59): animations back on — GIFs play in the chat again
      UI.showToast(R.string.Tgx101NoAnimationHint, android.widget.Toast.LENGTH_LONG);
    } else if (id == R.id.btn_tgx101AiAll) {
      Settings.instance().setTgx101Ai(toggleResult); // user 2026-10-21: all AI things off / on at once
      adapter.updateValuedSettingById(R.id.btn_tgx101AiCompose);
      adapter.updateValuedSettingById(R.id.btn_tgx101AiSummary);
      adapter.updateValuedSettingById(R.id.btn_tgx101AiMissed);
      adapter.updateValuedSettingById(R.id.btn_tgx101AiSort);
    } else if (id == R.id.btn_tgx101AiCompose) {
      Settings.instance().setTgx101AiCompose(toggleResult);
    } else if (id == R.id.btn_tgx101AiSummary) {
      Settings.instance().setTgx101AiSummary(toggleResult);
    } else if (id == R.id.btn_tgx101AiMissed) {
      Settings.instance().setTgx101AiMissed(toggleResult);
    } else if (id == R.id.btn_tgx101AiSort) {
      Settings.instance().setTgx101AiSort(toggleResult);
    } else if (id == R.id.btn_tgx101SearchHoldProxy) {
      Settings.instance().setTgx101SearchHoldProxy(toggleResult); // user 2026-10-12: hold the chat list search → proxy
    } else if (id == R.id.btn_tgx101HideSponsored) {
      Settings.instance().setTgx101HideSponsored(toggleResult); // applies from the next opened channel
    } else if (id == R.id.btn_tgx101HideJoin) {
      Settings.instance().setTgx101HideJoinButton(toggleResult); // 4PDA 2026-10-08: applies from the next opened chat
    } else if (id == R.id.btn_tgx101HideCompose) {
      Settings.instance().setTgx101HideCompose(toggleResult); // user 2026-10-08 «дай возможность убирать синий карандаш»
      // (user 2026-12-15 17:24): the side menu's «Create» is there only while ✎ is hidden
      if (context().getDrawer() != null) context().getDrawer().tgx101RebuildMenu();
      tgx101AskRestart(R.string.Tgx101AppliesAfterRestart);
    } else if (id == R.id.btn_tgx101CapsuleScrollHide) {
      Settings.instance().setTgx101CapsuleScrollHide(toggleResult); // user 2026-10-07 22:46 «дай возможность его не скрывать»
    } else if (id == R.id.btn_tgx101NavCapsule) {
      Settings.instance().setTgx101NavCapsule(toggleResult);
      // (user 2026-12-14 «да, убери»): no question about the side menu — it isn't shown with the bottom one, and items taken
      // out of it then were missing there after switching back
      tgx101AskRestart(R.string.Tgx101AppliesAfterRestart);
    } else if (id == R.id.btn_tgx101HideInputEmoji) {
      Settings.instance().setTgx101HideInputEmoji(toggleResult);
    } else if (id == R.id.btn_tgx101FieldLine) {
      Settings.instance().setTgx101FieldLine(toggleResult);
    } else if (id == R.id.btn_tgx101SwapClipEmoji) {
      Settings.instance().setTgx101SwapClipEmoji(toggleResult);
    } else if (id == R.id.btn_tgx101RearRounds) {
      Settings.instance().setStartRoundWithRear(toggleResult);
    } else if (id == R.id.btn_tgx101RoundRememberCamera) {
      Settings.instance().setTgx101RoundRememberCamera(toggleResult);
    } else if (id == R.id.btn_tgx101RoundAskCamera) {
      Settings.instance().setTgx101RoundAskCamera(toggleResult);
    } else if (id == R.id.btn_tgx101HidePhone) {
      Settings.instance().setHidePhoneNumber(toggleResult);
    } else if (id == R.id.btn_tgx101ChatsFlat) {
      Settings.instance().setTgx101ChatListFlat(toggleResult);
      Settings.instance().tgx101NotifyChatListLook();
    } else if (id == R.id.btn_tgx101ChatsTags) {
      Settings.instance().setTgx101ChatFolderTags(toggleResult);
      Settings.instance().tgx101NotifyChatListLook();
    } else if (id == R.id.btn_tgx101MessageOnline) {
      Settings.instance().setTgx101MessageOnlineDot(toggleResult);
    } else if (id == R.id.btn_tgx101ShowPeerIds) {
      // TGx101 (user 2026-11-25): the ID in profiles out of the testers' menu — the same switch
      Settings.instance().setExperimentEnabled(Settings.EXPERIMENT_FLAG_SHOW_PEER_IDS, toggleResult);
    } else if (id == R.id.btn_tgx101HideChannelReactions) {
      Settings.instance().setTgx101HideChannelReactions(toggleResult); // the view was already toggled above; chats opened afterwards
    } else if (id == R.id.btn_tgx101ZoomPullClose) {
      Settings.instance().setTgx101ZoomPullClose(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101CameraInAttach) {
      Settings.instance().setCameraInAttach(toggleResult); // the view was already toggled above; applies to chats opened afterwards
    } else if (id == R.id.btn_tgx101VoiceAnim) {
      boolean standard = Settings.instance().tgx101VoiceAnim() == Settings.TGX101_VOICE_ANIM_STANDARD;
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101VoiceAnim)
        .setRawItems(new ListItem[] {
          new ListItem(ListItem.TYPE_RADIO_OPTION, 1, 0, R.string.Tgx101VoiceAnimWave, R.id.btn_tgx101VoiceAnim, !standard),
          new ListItem(ListItem.TYPE_RADIO_OPTION, 2, 0, R.string.Tgx101VoiceAnimStandard, R.id.btn_tgx101VoiceAnim, standard)
        })
        .setIntDelegate((resultId, result) -> {
          Settings.instance().setTgx101VoiceAnim(result.get(R.id.btn_tgx101VoiceAnim) == 2 ? Settings.TGX101_VOICE_ANIM_STANDARD : Settings.TGX101_VOICE_ANIM_WAVE);
          adapter.updateValuedSettingById(R.id.btn_tgx101VoiceAnim);
        }));
    } else if (id == R.id.btn_tgx101DeleteStyle) {
      int m = Settings.instance().tgx101DeleteStyle();
      final int sid = R.id.btn_tgx101DeleteStyle;
      showSettings(new SettingsWrapBuilder(sid)
        .setRawItems(new ListItem[] {
          new ListItem(ListItem.TYPE_RADIO_OPTION, Settings.TGX101_DELETE_DISSOLVE + 1, 0, R.string.Tgx101DeleteDissolve, sid, m == Settings.TGX101_DELETE_DISSOLVE),
          new ListItem(ListItem.TYPE_RADIO_OPTION, Settings.TGX101_DELETE_SAND + 1, 0, R.string.Tgx101DeleteSand, sid, m == Settings.TGX101_DELETE_SAND),
          new ListItem(ListItem.TYPE_RADIO_OPTION, Settings.TGX101_DELETE_NONE + 1, 0, R.string.Tgx101DeleteNone, sid, m == Settings.TGX101_DELETE_NONE)
        })
        .setIntDelegate((resultId, result) -> {
          int r = result.get(sid) - 1;
          if (r < 0) return;
          Settings.instance().setTgx101DeleteStyle(r);
          adapter.updateValuedSettingById(sid);
        }));
    } else if (id == R.id.btn_tgx101PhotoOrientation || id == R.id.btn_tgx101VideoOrientation) {
      final boolean photo = id == R.id.btn_tgx101PhotoOrientation;
      final int sid = id;
      int m = photo ? Settings.instance().tgx101PhotoOrientation() : Settings.instance().tgx101PlayerOrientation();
      showSettings(new SettingsWrapBuilder(sid)
        .setRawItems(new ListItem[] {
          new ListItem(ListItem.TYPE_RADIO_OPTION, Settings.PLAYER_ORIENTATION_SYSTEM + 1, 0, R.string.Tgx101OrientationSystem, sid, m == Settings.PLAYER_ORIENTATION_SYSTEM),
          new ListItem(ListItem.TYPE_RADIO_OPTION, Settings.PLAYER_ORIENTATION_AUTO + 1, 0, R.string.Tgx101OrientationAuto, sid, m == Settings.PLAYER_ORIENTATION_AUTO),
          new ListItem(ListItem.TYPE_RADIO_OPTION, Settings.PLAYER_ORIENTATION_PORTRAIT + 1, 0, R.string.Tgx101OrientationPortrait, sid, m == Settings.PLAYER_ORIENTATION_PORTRAIT)
        })
        .setIntDelegate((resultId, result) -> {
          int r = result.get(sid) - 1;
          if (r < 0) return;
          if (photo) Settings.instance().setTgx101PhotoOrientation(r);
          else Settings.instance().setTgx101PlayerOrientation(r);
          adapter.updateValuedSettingById(sid);
        }));
    } else if (id == R.id.btn_tgx101VoiceMic) {
      int m = Settings.instance().tgx101VoiceMic();
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101VoiceMic)
        .addHeaderItem(Lang.getString(R.string.Tgx101VoiceMicHint))
        .setRawItems(new ListItem[] {
          new ListItem(ListItem.TYPE_RADIO_OPTION, 1, 0, R.string.Tgx101VoiceMicAuto, R.id.btn_tgx101VoiceMic, m == Settings.TGX101_VOICE_MIC_AUTO),
          new ListItem(ListItem.TYPE_RADIO_OPTION, 2, 0, R.string.Tgx101VoiceMicExternal, R.id.btn_tgx101VoiceMic, m == Settings.TGX101_VOICE_MIC_EXTERNAL),
          new ListItem(ListItem.TYPE_RADIO_OPTION, 3, 0, R.string.Tgx101VoiceMicPhone, R.id.btn_tgx101VoiceMic, m == Settings.TGX101_VOICE_MIC_PHONE)
        })
        .setIntDelegate((resultId, result) -> {
          int r = result.get(R.id.btn_tgx101VoiceMic);
          Settings.instance().setTgx101VoiceMic(r == 2 ? Settings.TGX101_VOICE_MIC_EXTERNAL : r == 3 ? Settings.TGX101_VOICE_MIC_PHONE : Settings.TGX101_VOICE_MIC_AUTO);
          adapter.updateValuedSettingById(R.id.btn_tgx101VoiceMic);
        }));
    } else if (id == R.id.btn_tgx101VoiceQueue) {
      boolean skip = Settings.instance().skipOwnVoiceInQueue();
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101VoiceQueue)
        .setRawItems(new ListItem[] {
          new ListItem(ListItem.TYPE_RADIO_OPTION, 1, 0, R.string.Tgx101VoiceQueueAll, R.id.btn_tgx101VoiceQueue, !skip),
          new ListItem(ListItem.TYPE_RADIO_OPTION, 2, 0, R.string.Tgx101VoiceQueueSkipOwn, R.id.btn_tgx101VoiceQueue, skip)
        })
        .setIntDelegate((resultId, result) -> {
          Settings.instance().setSkipOwnVoiceInQueue(result.get(R.id.btn_tgx101VoiceQueue) == 2);
          adapter.updateValuedSettingById(R.id.btn_tgx101VoiceQueue);
        }));
    } else if (id == R.id.btn_tgx101SwipeActions) {
      Settings.instance().setTgx101SwipeActions(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101LongPressMenu) {
      Settings.instance().setTgx101LongPressMenu(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101MenuBlur) {
      Settings.instance().setTgx101MenuBlur(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101SolidControls) {
      Settings.instance().setTgx101SolidControls(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101Haptics) {
      showOptions(Lang.getString(R.string.Tgx101Haptics), new int[] {R.id.btn_disabled, R.id.btn_tgx101HapticLight, R.id.btn_tgx101HapticNormal, R.id.btn_tgx101HapticStrong},
        new String[] {Lang.getString(R.string.Tgx101HapticOff), Lang.getString(R.string.Tgx101HapticLight), Lang.getString(R.string.Tgx101HapticNormal), Lang.getString(R.string.Tgx101HapticStrong)}, null, null, (optionView, optionId) -> {
          boolean on = optionId != R.id.btn_disabled;
          Settings.instance().setTgx101Haptics(on);
          if (on) Settings.instance().setTgx101HapticStrength(optionId == R.id.btn_tgx101HapticLight ? 0 : optionId == R.id.btn_tgx101HapticStrong ? 2 : 1);
          adapter.updateValuedSettingById(R.id.btn_tgx101Haptics);
          org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.CLICK); // feel it at once
          return true;
        });
    } else if (id == R.id.btn_tgx101SameSettings) {
      Settings.instance().setTgx101SameSettingsAllAccounts(toggleResult);
    } else if (id == R.id.btn_tgx101IdleCut) {
      Settings.instance().setTgx101IdleCut(toggleResult);
      org.thunderdog.challegram.telegram.TdlibManager.instance().tgx101Wake("the cut turned " + (toggleResult ? "on" : "off")); // off: back at once
    } else if (id == R.id.btn_tgx101KeepHighRate) {
      Settings.instance().setTgx101KeepHighRate(toggleResult);
      if (context() instanceof org.thunderdog.challegram.BaseActivity) ((org.thunderdog.challegram.BaseActivity) context()).tgx101AskHighRefreshRate(); // at once
    } else if (id == R.id.btn_tgx101CompactBubbles) {
      Settings.instance().setTgx101CompactBubbles(toggleResult);
      tgx101AskRestart(R.string.Tgx101AppliesAfterRestart);
    } else if (id == R.id.btn_tgx101HideBlocked) {
      Settings.instance().setTgx101HideBlocked(toggleResult);
      org.thunderdog.challegram.data.Tgx101BlockedSenders.refresh(tdlib, true);
    } else if (id == R.id.btn_tgx101MenuHidesKeyboard) {
      Settings.instance().setTgx101MenuHidesKeyboard(toggleResult);
    } else if (id == R.id.btn_tgx101MenuAtFinger) {
      Settings.instance().setTgx101MenuAtFinger(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101InputFontScale) {
      int current = Settings.instance().tgx101InputTextSize();
      int[] values = Settings.TGX101_INPUT_SIZES;
      ListItem[] items = new ListItem[values.length];
      for (int i = 0; i < values.length; i++) {
        items[i] = new ListItem(ListItem.TYPE_RADIO_OPTION, i + 1, 0, tgx101InputSizeName(values[i]), R.id.btn_tgx101InputFontScale, values[i] == current);
      }
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101InputFontScale)
        .setRawItems(items)
        .setIntDelegate((resultId, result) -> {
          int index = result.get(R.id.btn_tgx101InputFontScale) - 1;
          if (index >= 0 && index < values.length) Settings.instance().setTgx101InputTextSize(values[index]); // the fields of chats opened afterwards
          adapter.updateValuedSettingById(R.id.btn_tgx101InputFontScale);
        }));
    } else if (id == R.id.btn_tgx101UiBold) {
      Settings.instance().setTgx101UiBold(toggleResult); // the view was already toggled above; menus opened afterwards
    } else if (id == R.id.btn_tgx101HeaderIcons) {
      int current = Settings.instance().tgx101HeaderIconSize();
      int[] values = {100, 125, 150};
      int[] names = {R.string.Tgx101HeaderIconsStandard, R.string.Tgx101HeaderIconsMedium, R.string.Tgx101HeaderIconsLarge};
      ListItem[] items = new ListItem[values.length];
      for (int i = 0; i < values.length; i++) {
        items[i] = new ListItem(ListItem.TYPE_RADIO_OPTION, i + 1, 0, names[i], R.id.btn_tgx101HeaderIcons, values[i] == current);
      }
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101HeaderIcons)
        .setRawItems(items)
        .setIntDelegate((resultId, result) -> {
          int index = result.get(R.id.btn_tgx101HeaderIcons) - 1;
          if (index >= 0 && index < values.length) Settings.instance().setTgx101HeaderIconSize(values[index]);
          adapter.updateValuedSettingById(R.id.btn_tgx101HeaderIcons);
          if (context.navigation() != null && context.navigation().getHeaderView() != null) context.navigation().getHeaderView().invalidate();
        }));
    } else if (id == R.id.btn_tgx101UiText) {
      int current = Settings.instance().tgx101UiTextSize();
      int[] values = {100, 115, 130, 145, 160};
      ListItem[] items = new ListItem[values.length];
      for (int i = 0; i < values.length; i++) {
        items[i] = new ListItem(ListItem.TYPE_RADIO_OPTION, i + 1, 0, values[i] + "%", R.id.btn_tgx101UiText, values[i] == current);
      }
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101UiText)
        .setRawItems(items)
        .setIntDelegate((resultId, result) -> {
          int index = result.get(R.id.btn_tgx101UiText) - 1;
          if (index >= 0 && index < values.length) Settings.instance().setTgx101UiTextSize(values[index]);
          adapter.updateValuedSettingById(R.id.btn_tgx101UiText);
        }));
    } else if (id == R.id.btn_tgx101AppIcon) {
      if (!org.thunderdog.challegram.tool.Tgx101AppIcon.isAvailable()) {
        UI.showToast(R.string.Tgx101AppIconOld, android.widget.Toast.LENGTH_SHORT);
        return;
      }
      int[] names = org.thunderdog.challegram.tool.Tgx101AppIcon.NAMES;
      int current = org.thunderdog.challegram.tool.Tgx101AppIcon.current(context);
      ListItem[] items = new ListItem[names.length];
      for (int i = 0; i < items.length; i++) {
        items[i] = new ListItem(ListItem.TYPE_RADIO_OPTION, i + 1, 0, names[i], R.id.btn_tgx101AppIcon, i == current);
      }
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101AppIcon)
        .addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.Tgx101AppIconHint))
        .setRawItems(items)
        .setIntDelegate((resultId, result) -> {
          int index = result.get(R.id.btn_tgx101AppIcon) - 1;
          if (index >= 0 && index != org.thunderdog.challegram.tool.Tgx101AppIcon.current(context)) {
            org.thunderdog.challegram.tool.Tgx101AppIcon.apply(context, index);
            org.thunderdog.challegram.Tgx101Diag.mark("app icon: " + index);
            UI.showToast(R.string.Tgx101AppIconChanged, android.widget.Toast.LENGTH_LONG);
          }
          adapter.updateValuedSettingById(R.id.btn_tgx101AppIcon);
        }));
    } else if (id == R.id.btn_tgx101ForegroundNotif) {
      // (user 2026-10-27 «уведомления в приложении — настроить грамотно»): its own screen — show / sound / vibration
      navigateTo(new Tgx101ForegroundNotifController(context, tdlib));
    } else if (id == R.id.btn_tgx101SaveFolder) {
      // (user 2026-11-09, mockup «Папка для сохранения»): PlumaGram / Telegram / none / a name of one's own
      int current = Settings.instance().tgx101SaveFolderMode();
      String own = Settings.instance().tgx101SaveFolderName();
      ListItem[] items = {
        new ListItem(ListItem.TYPE_RADIO_OPTION, 1, 0, org.thunderdog.challegram.BuildConfig.PROJECT_NAME, R.id.btn_tgx101SaveFolder, current == Settings.TGX101_SAVE_APP),
        new ListItem(ListItem.TYPE_RADIO_OPTION, 2, 0, Lang.getString(R.string.Tgx101SaveFolderTelegram), R.id.btn_tgx101SaveFolder, current == Settings.TGX101_SAVE_TELEGRAM),
        new ListItem(ListItem.TYPE_RADIO_OPTION, 3, 0, Lang.getString(R.string.Tgx101SaveFolderNone), R.id.btn_tgx101SaveFolder, current == Settings.TGX101_SAVE_NONE),
        new ListItem(ListItem.TYPE_RADIO_OPTION, 4, 0, own.isEmpty() ? Lang.getString(R.string.Tgx101SaveFolderOwn) : Lang.getString(R.string.Tgx101SaveFolderOwnNamed, own), R.id.btn_tgx101SaveFolder, current == Settings.TGX101_SAVE_CUSTOM),
      };
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101SaveFolder)
        .setRawItems(items)
        .setIntDelegate((resultId, result) -> {
          int picked = result.get(R.id.btn_tgx101SaveFolder);
          if (picked == 4) {
            tgx101AskSaveFolderName();
          } else if (picked >= 1 && picked <= 3) {
            Settings.instance().setTgx101SaveFolderMode(picked - 1);
            adapter.updateValuedSettingById(R.id.btn_tgx101SaveFolder);
          }
        }));
    } else if (id == R.id.btn_tgx101Snooze) {
      int current = Settings.instance().tgx101SnoozeMinutes();
      // (user 2026-10-20 «в уведомлении вместо «Тихо» — «Нравится»», «реакция как при двойном тапе, первая выбранная»):
      // the third button may set the first quick reaction instead
      int[] values = {5, 10, 30, 60, 180, Settings.TGX101_NOTIF_BUTTON_LIKE, 0};
      ListItem[] items = new ListItem[values.length];
      for (int i = 0; i < values.length; i++) {
        items[i] = new ListItem(ListItem.TYPE_RADIO_OPTION, i + 1, 0, tgx101SnoozeName(values[i]), R.id.btn_tgx101Snooze, values[i] == current);
      }
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101Snooze)
        .setRawItems(items)
        .setIntDelegate((resultId, result) -> {
          int index = result.get(R.id.btn_tgx101Snooze) - 1;
          if (index >= 0 && index < values.length) Settings.instance().setTgx101SnoozeMinutes(values[index]);
          adapter.updateValuedSettingById(R.id.btn_tgx101Snooze);
        }));
    } else if (id == R.id.btn_tgx101NewCallScreen) {
      Settings.instance().setUseNewCallScreen(toggleResult); // the view was already toggled above
    } else if (quickReplyIndex(id) != -1) {
      final int index = quickReplyIndex(id);
      openInputAlert(Lang.getString(R.string.Tgx101QuickReplyN, index + 1), Lang.getString(R.string.Tgx101QuickReplies), R.string.Done, R.string.Cancel, Settings.instance().getQuickReply(index), (inputView, result) -> {
        Settings.instance().setQuickReply(index, result);
        adapter.updateValuedSettingById(id);
        return true;
      }, true);
    } else if (id == R.id.btn_tgx101TranslateOnDevice) {
      int cur = Settings.instance().tgx101TranslateEngine();
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101TranslateOnDevice).setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101TranslateTelegram, 0, R.string.Tgx101TranslateTelegram, R.id.btn_tgx101TranslateOnDevice, cur == Settings.TGX101_TRANSLATE_TELEGRAM),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101TranslateDevice, 0, R.string.Tgx101TranslateDevice, R.id.btn_tgx101TranslateOnDevice, cur == Settings.TGX101_TRANSLATE_DEVICE),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101TranslateGoogle, 0, R.string.Tgx101TranslateGoogle, R.id.btn_tgx101TranslateOnDevice, cur == Settings.TGX101_TRANSLATE_GOOGLE),
      }).setIntDelegate((sid, result) -> {
        int picked = result.get(R.id.btn_tgx101TranslateOnDevice);
        int engine = picked == R.id.btn_tgx101TranslateGoogle ? Settings.TGX101_TRANSLATE_GOOGLE : picked == R.id.btn_tgx101TranslateDevice ? Settings.TGX101_TRANSLATE_DEVICE : Settings.TGX101_TRANSLATE_TELEGRAM;
        if (engine == Settings.TGX101_TRANSLATE_GOOGLE && cur != engine) {
          // one warning: the message text goes to Google's server
          showOptions(Lang.getString(R.string.Tgx101TranslateGoogleWarning), new int[] {R.id.btn_done}, new String[] {Lang.getString(R.string.OK)}, null, null, null);
        }
        Settings.instance().setTgx101TranslateEngine(engine);
        adapter.updateValuedSettingById(R.id.btn_tgx101TranslateOnDevice);
      }).setAllowResize(false));
    } else if (id == R.id.btn_tgx101SpeechModel) {
      showTgx101SpeechModels();
    } else if (id == R.id.btn_tgx101SpeechEngine) {
      int cur = Settings.instance().tgx101SpeechEngine();
      showSettings(new SettingsWrapBuilder(R.id.btn_tgx101SpeechEngine).setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101SpeechEngineTelegram, 0, R.string.Tgx101SpeechEngineTelegram, R.id.btn_tgx101SpeechEngine, cur == Settings.TGX101_SPEECH_TELEGRAM),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101SpeechEngineDevice, 0, R.string.Tgx101SpeechEngineDevice, R.id.btn_tgx101SpeechEngine, cur == Settings.TGX101_SPEECH_DEVICE),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101SpeechEngineCloudflare, 0, R.string.Tgx101SpeechEngineCloudflare, R.id.btn_tgx101SpeechEngine, cur == Settings.TGX101_SPEECH_CLOUDFLARE),
      }).setIntDelegate((sid, result) -> {
        int picked = result.get(R.id.btn_tgx101SpeechEngine);
        int engine = picked == R.id.btn_tgx101SpeechEngineDevice ? Settings.TGX101_SPEECH_DEVICE : picked == R.id.btn_tgx101SpeechEngineCloudflare ? Settings.TGX101_SPEECH_CLOUDFLARE : Settings.TGX101_SPEECH_TELEGRAM;
        if (engine == Settings.TGX101_SPEECH_CLOUDFLARE) {
          askTgx101Cloudflare(); // saved once both are typed in
          return;
        }
        Settings.instance().setTgx101SpeechEngine(engine);
        adapter.updateValuedSettingById(R.id.btn_tgx101SpeechEngine);
        if (engine == Settings.TGX101_SPEECH_DEVICE && org.thunderdog.challegram.data.Tgx101SpeechModels.active() == null) {
          UI.showToast(R.string.Tgx101SpeechEngineNeedModel, android.widget.Toast.LENGTH_LONG);
          showTgx101SpeechModels(); // straight to the models: GigaAM is there
        }
      }).setAllowResize(false));
    } else if (id == R.id.btn_tgx101TranslateModels) {
      showTgx101TranslateModels();
    } else if (id == R.id.btn_tgx101SuggestChatTranslation) {
      Settings.instance().setTgx101SuggestChatTranslation(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101FakeNoPremium) {
      Settings.instance().setTgx101FakeNoPremium(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_showChannelMuteButton) {
      Settings.instance().setShowChannelMuteButton(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101ChannelMuteBell) {
      Settings.instance().setTgx101ChannelMuteBell(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_showCommentsButton) {
      Settings.instance().setShowCommentsButton(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_hideSubscribeLink) {
      Settings.instance().setHideChannelSubscribeLink(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_tgx101CheckUpdates) {
      org.thunderdog.challegram.service.Tgx101Updates.setEnabled(context(), toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_separateChannelPosts) {
      Settings.instance().setSeparateChannelPosts(toggleResult); // the view was already toggled above
    } else if (id == R.id.btn_roundStabilization) {
      int mode = Settings.instance().getRoundStabilizationMode();
      showSettings(new SettingsWrapBuilder(id).addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.RoundStabilizationHint)).setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_roundStabilizationOff, 0, R.string.RoundStabilizationOff, id, mode == Settings.ROUND_STABILIZATION_OFF),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_roundStabilizationSystem, 0, R.string.RoundStabilizationSystem, id, mode == Settings.ROUND_STABILIZATION_SYSTEM),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_roundStabilizationGyro, 0, R.string.RoundStabilizationGyro, id, mode == Settings.ROUND_STABILIZATION_GYRO),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_roundStabilizationCamera2, 0, R.string.RoundStabilizationCamera2, id, mode == Settings.ROUND_STABILIZATION_CAMERA2)
      }).setIntDelegate(this));
    } else if (id == R.id.btn_roundVideoQuality) {
      int quality = Settings.instance().getRoundVideoQuality();
      showSettings(new SettingsWrapBuilder(id).addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.RoundVideoQualityHint)).setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_roundQualitySd, 0, R.string.RoundVideoQualitySd, id, quality == Settings.ROUND_VIDEO_QUALITY_SD),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_roundQualityHq, 0, R.string.RoundVideoQualityHq, id, quality == Settings.ROUND_VIDEO_QUALITY_HQ),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_roundQualityHigh, 0, R.string.RoundVideoQualityHigh, id, quality == Settings.ROUND_VIDEO_QUALITY_HIGH),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_roundQualityMax, 0, R.string.RoundVideoQualityMax, id, quality == Settings.ROUND_VIDEO_QUALITY_MAX)
      }).setIntDelegate(this));
    } else if (id == R.id.btn_tgx101MessageMenu) {
      Settings.instance().setUseTgx101MessageMenu(toggleResult);
    } else if (id == R.id.btn_tgx101TextEditor) {
      Settings.instance().setUseTgx101TextEditor(toggleResult);
    } else if (id == R.id.btn_tgx101CallBar) {
      Settings.instance().setShowTgx101CallBar(toggleResult);
    } else if (id == R.id.btn_tgx101MessageMenuBlockIcons) {
      tgx101ShowBlockIcons();
    } else if (id == R.id.btn_tgx101MenuOutlinedIcons) {
      Settings.instance().setTgx101MenuOutlinedIcons(toggleResult); // already toggled above
      tdlib.settings().tgx101NotifyMainChanged(); // the folder tabs redraw with the pack that follows it
    } else if (id == R.id.btn_tgx101ViewerBar) {
      Settings.instance().setTgx101ViewerBarMode(toggleResult ? 1 : 0);
    } else if (id == R.id.btn_tgx101EmojiEffects) {
      Settings.instance().setTgx101EmojiEffects(toggleResult);
    } else if (id == R.id.btn_tgx101PinnedHeader) {
      Settings.instance().setTgx101PinnedHeader(toggleResult); // the next chat opened shows it
    } else if (id == R.id.btn_tgx101MessageMenuBlocks) {
      Settings.instance().setTgx101MessageMenuBlocks(toggleResult); // already toggled above
    } else if (id == R.id.btn_tgx101MessageMenuHand) {
      boolean left = Settings.instance().isTgx101MessageMenuLeftHand();
      showSettings(new SettingsWrapBuilder(id).setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101MessageMenuHandRight, 0, R.string.Tgx101MessageMenuHandRight, id, !left),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101MessageMenuHandLeft, 0, R.string.Tgx101MessageMenuHandLeft, id, left)
      }).setIntDelegate(this));
    } else if (id == R.id.btn_tgx101FormatMenu) {
      navigateTo(new Tgx101FormatMenuController(context, tdlib));
    } else if (id == R.id.btn_tgx101MessageMenuOrder) {
      navigateTo(new Tgx101MenuOrderController(context, tdlib));
    } else if (id == R.id.btn_tgx101ChatsHoldMenu) {
      Tgx101MenuOrderController c = new Tgx101MenuOrderController(context, tdlib);
      c.setArguments(new Tgx101MenuOrderController.Args(Tgx101MenuOrderController.MODE_CHATS_HOLD));
      navigateTo(c);
    } else if (id == R.id.btn_tgx101CapsuleTabs) {
      Tgx101MenuOrderController c = new Tgx101MenuOrderController(context, tdlib);
      c.setArguments(new Tgx101MenuOrderController.Args(Tgx101MenuOrderController.MODE_CAPSULE));
      navigateTo(c);
    } else if (id == R.id.btn_tgx101TypeMedia) {
      org.thunderdog.challegram.data.Tgx101ChatMedia.openTypes(this);
    } else if (id == R.id.btn_tgx101DrawerOrder || id == R.id.btn_tgx101ChatMenuOrder) {
      Tgx101MenuOrderController c = new Tgx101MenuOrderController(context, tdlib);
      c.setArguments(new Tgx101MenuOrderController.Args(id == R.id.btn_tgx101DrawerOrder ? Tgx101MenuOrderController.MODE_DRAWER : Tgx101MenuOrderController.MODE_CHAT_MENU));
      navigateTo(c);
    } else if (id == R.id.btn_tgx101AiOpen) {
      navigateTo(new Tgx101AiSettingsController(context, tdlib));
    } else if (id == R.id.btn_tgx101BirdOpen) {
      navigateTo(new Tgx101BirdSettingsController(context, tdlib));
    } else if (id == R.id.btn_tgx101SavedSettingsOpen) {
      navigateTo(new Tgx101SavedSettingsController(context, tdlib));
    } else if (id == R.id.btn_tgx101Peek) {
      navigateTo(new Tgx101PeekController(context, tdlib));
    } else if (id == R.id.btn_tgx101Backup) {
      navigateTo(new Tgx101BackupController(context, tdlib));
    } else if (id == R.id.btn_tgx101Gestures) {
      navigateTo(new Tgx101GesturesController(context, tdlib));
    } else if (id == R.id.btn_tgx101ChatListTextSize) {
      int size = Settings.instance().getChatListTextSize();
      showSettings(new SettingsWrapBuilder(id).setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101ChatListTextSize100, 0, R.string.Tgx101ChatListTextSize100, id, size == 100),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101ChatListTextSize110, 0, R.string.Tgx101ChatListTextSize110, id, size == 110),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101ChatListTextSize120, 0, R.string.Tgx101ChatListTextSize120, id, size == 120),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101ChatListTextSize130, 0, R.string.Tgx101ChatListTextSize130, id, size == 130)
      }).setIntDelegate(this));
    } else if (id == R.id.btn_tgx101TextWeight) {
      int weight = Settings.instance().getTextWeight();
      showSettings(new SettingsWrapBuilder(id).addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.Tgx101TextWeightHint)).setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101TextWeight0, 0, R.string.Tgx101TextWeightNormal, id, weight == Settings.TEXT_WEIGHT_NORMAL),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101TextWeight1, 0, R.string.Tgx101TextWeightSlightlyBolder, id, weight == Settings.TEXT_WEIGHT_SLIGHTLY_BOLDER),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_tgx101TextWeight2, 0, R.string.Tgx101TextWeightSemibold, id, weight == Settings.TEXT_WEIGHT_SEMIBOLD)
      }).setIntDelegate(this));
    } else if (id == R.id.btn_tgx101Font) {
      tgx101ShowFonts();
    } else if (id == R.id.btn_chatFontSize) {
      MessagesController controller = new MessagesController(context, tdlib);
      controller.setArguments(new MessagesController.Arguments(MessagesController.PREVIEW_MODE_FONT_SIZE, null, null));
      navigateTo(controller);
    } else if (id == R.id.btn_bigEmojiSize) {
      int size = Settings.instance().getBigEmojiSize();
      showSettings(new SettingsWrapBuilder(id).addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.BigEmojiSizeHint)).setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_bigEmojiSizeOff, 0, R.string.BigEmojiSizeOff, id, size == Settings.BIG_EMOJI_SIZE_OFF),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_bigEmojiSize60, 0, R.string.BigEmojiSize60, id, size == 60),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_bigEmojiSize80, 0, R.string.BigEmojiSize80, id, size == 80),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_bigEmojiSize100, 0, R.string.BigEmojiSize100, id, size == 100),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_bigEmojiSize125, 0, R.string.BigEmojiSize125, id, size == 125)
      }).setIntDelegate(this));
    } else if (id == R.id.btn_proxy) {
      tdlib.ui().openProxySettings(this, true);
    } else if (id == R.id.btn_dataSaver) {
      if (tdlib.files().setDataSaverEnabled(toggleResult)) {
        adapter.updateValuedSettingById(R.id.btn_dataSaverForce);
      }
    } else if (id == R.id.btn_dataSaverForce) {
      showSettings(id, new ListItem[] {
        new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_forceMobile, 0, R.string.WhenUsingMobileData, tdlib.files().isDataSaverEnabledOverMobile()),
        new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_forceRoaming, 0, R.string.WhenUsingRoaming, tdlib.files().isDataSaverEnabledOverRoaming())
      }, this);
    } else if (id == R.id.btn_inPrivateChats || id == R.id.btn_inGroupChats || id == R.id.btn_inChannelChats || id == R.id.btn_mediaMobileLimits || id == R.id.btn_mediaWiFiLimits || id == R.id.btn_mediaRoamingLimits) {
      int flags;
      int sizeOption = 0;
      int size = 0;
      if (id == R.id.btn_inPrivateChats) {
        flags = tdlib.files().getDownloadInPrivateChats();
      } else if (id == R.id.btn_inGroupChats) {
        flags = tdlib.files().getDownloadInGroupChats();
      } else if (id == R.id.btn_inChannelChats) {
        flags = tdlib.files().getDownloadInChannelChats();
      } else if (id == R.id.btn_mediaMobileLimits) {
        flags = tdlib.files().getExcludeOverMobile();
        size = tdlib.files().getDownloadLimitOverMobile();
        sizeOption = R.id.btn_size;
      } else if (id == R.id.btn_mediaWiFiLimits) {
        flags = tdlib.files().getExcludeOverWiFi();
        size = tdlib.files().getDownloadLimitOverWifi();
        sizeOption = R.id.btn_size;
      } else if (id == R.id.btn_mediaRoamingLimits) {
        flags = tdlib.files().getExcludeOverRoaming();
        size = tdlib.files().getDownloadLimitOverRoaming();
        sizeOption = R.id.btn_size;
      } else {
        throw new RuntimeException();
      }

      int currentValue = 0;
      String[] sizeOptions;
      if (sizeOption != 0) {
        sizeOptions = new String[TdlibFilesManager.DOWNLOAD_LIMIT_OPTIONS.length];
        for (int i = 0; i < sizeOptions.length; i++) {
          sizeOptions[i] = TdlibFilesManager.getDownloadLimitString(TdlibFilesManager.DOWNLOAD_LIMIT_OPTIONS[i]);
          if (TdlibFilesManager.DOWNLOAD_LIMIT_OPTIONS[i] == size) {
            currentValue = i;
          }
        }
      } else {
        sizeOptions = null;
      }

      showSettings(new SettingsWrapBuilder(id).setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_photos, 0, sizeOption != 0 ? R.string.NoPhotos : R.string.Photos, (flags & TdlibFilesManager.DOWNLOAD_FLAG_PHOTO) != 0),
        new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_voice, 0, sizeOption != 0 ? R.string.NoVoiceMessages : R.string.VoiceMessages, (flags & TdlibFilesManager.DOWNLOAD_FLAG_VOICE) != 0),
        new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_videoNote, 0, sizeOption != 0 ? R.string.NoVideoMessages : R.string.VideoMessages, (flags & TdlibFilesManager.DOWNLOAD_FLAG_VIDEO_NOTE) != 0),
        new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_video, 0, sizeOption != 0 ? R.string.NoVideos : R.string.Videos, (flags & TdlibFilesManager.DOWNLOAD_FLAG_VIDEO) != 0),
        new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_file, 0, sizeOption != 0 ? R.string.NoFiles : R.string.Files, (flags & TdlibFilesManager.DOWNLOAD_FLAG_FILE) != 0),
        new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_music, 0, sizeOption != 0 ? R.string.NoMusic : R.string.Music, (flags & TdlibFilesManager.DOWNLOAD_FLAG_MUSIC) != 0),
        new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_gif, 0, sizeOption != 0 ? R.string.NoGIFs : R.string.GIFs, (flags & TdlibFilesManager.DOWNLOAD_FLAG_GIF) != 0),
      }).setIntDelegate(this).setSizeOptionId(sizeOption).setSizeValue(currentValue).setSizeValues(sizeOptions).setAllowResize(false));
    } else if (id == R.id.btn_cacheSettings) {
      navigateTo(new SettingsCacheController(context, tdlib));
    } else if (id == R.id.btn_toggleNewSetting) {
      applySettingToggle((ListItem) v.getTag(), toggleResult);
    } else if (id == R.id.btn_showAdvanced) {
      final int index = adapter.indexOfViewById(R.id.btn_showAdvanced);

      if (index != -1) {
        List<ListItem> items = adapter.getItems();

        items.remove(index);
        items.remove(index);

        ListItem[] advancedItems = newAdvancedItems();

        ArrayUtils.ensureCapacity(items, items.size() + advancedItems.length);
        int i = index;
        for (ListItem item : advancedItems) {
          items.add(i++, item);
        }

        adapter.notifyItemRangeRemoved(index, 2);
        adapter.notifyItemRangeInserted(index, advancedItems.length);
      }
    }
  }

  private ListItem[] newAdvancedItems () {
    return new ListItem[] {
      new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_mediaMobileLimits, 0, R.string.RestrictOverMobile),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_mediaWiFiLimits, 0, R.string.RestrictOnWiFi),
        new ListItem(ListItem.TYPE_SEPARATOR_FULL),
        new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_mediaRoamingLimits, 0, R.string.RestrictOnRoaming),
        new ListItem(ListItem.TYPE_SHADOW_BOTTOM)
      // new SettingItem(SettingItem.TYPE_DESCRIPTION, 0, 0, R.string.SizeLimitDesc)
    };
  }

  private static String tgx101SnoozeName (int value) {
    if (value == Settings.TGX101_NOTIF_BUTTON_LIKE || value == Settings.TGX101_NOTIF_BUTTON_HEART) return Lang.getString(R.string.Tgx101SnoozeLike);
    return value > 0 ? Lang.getString(R.string.Tgx101SnoozeMinutes, value) : Lang.getString(R.string.Tgx101SnoozeOff);
  }

  private static int roundStabilizationName (int mode) {
    switch (mode) {
      case Settings.ROUND_STABILIZATION_OFF: return R.string.RoundStabilizationOff;
      case Settings.ROUND_STABILIZATION_SYSTEM: return R.string.RoundStabilizationSystem;
      case Settings.ROUND_STABILIZATION_CAMERA2: return R.string.RoundStabilizationCamera2;
      default: return R.string.RoundStabilizationGyro;
    }
  }

  private static int chatListTextSizeName (int size) {
    switch (size) {
      case 110: return R.string.Tgx101ChatListTextSize110;
      case 120: return R.string.Tgx101ChatListTextSize120;
      case 130: return R.string.Tgx101ChatListTextSize130;
      default: return R.string.Tgx101ChatListTextSize100;
    }
  }

  private static int textWeightName (int weight) {
    switch (weight) {
      case Settings.TEXT_WEIGHT_SLIGHTLY_BOLDER: return R.string.Tgx101TextWeightSlightlyBolder;
      case Settings.TEXT_WEIGHT_SEMIBOLD: return R.string.Tgx101TextWeightSemibold;
      default: return R.string.Tgx101TextWeightNormal;
    }
  }

  private static int bigEmojiSizeName (int size) {
    switch (size) {
      case Settings.BIG_EMOJI_SIZE_OFF: return R.string.BigEmojiSizeOff;
      case 60: return R.string.BigEmojiSize60;
      case 80: return R.string.BigEmojiSize80;
      case 125: return R.string.BigEmojiSize125;
      default: return R.string.BigEmojiSize100;
    }
  }

  private static int tgx101DeleteStyleName (int style) {
    return style == Settings.TGX101_DELETE_NONE ? R.string.Tgx101DeleteNone : style == Settings.TGX101_DELETE_SAND ? R.string.Tgx101DeleteSand : R.string.Tgx101DeleteDissolve;
  }

  private static int roundVideoQualityName (int quality) {
    switch (quality) {
      case Settings.ROUND_VIDEO_QUALITY_SD: return R.string.RoundVideoQualitySd;
      case Settings.ROUND_VIDEO_QUALITY_HQ: return R.string.RoundVideoQualityHq;
      case Settings.ROUND_VIDEO_QUALITY_MAX: return R.string.RoundVideoQualityMax;
      default: return R.string.RoundVideoQualityHigh;
    }
  }

  // (user 2026-11-05 «кнопка перезапуска»): what is read once, at start, applies by one tap: a new process with the main
  // screen on top, as after restoring a backup
  private void tgx101AskRestart (int messageRes) {
    final Tgx101Sheet.Handle[] handle = new Tgx101Sheet.Handle[1];
    handle[0] = Tgx101Sheet.show(this, null, body -> {
      body.addView(Tgx101Sheet.title(context, Lang.getString(messageRes)));
      body.addView(Tgx101SavedActions.primaryButton(context, Lang.getString(R.string.Tgx101RestartNow), v -> {
        handle[0].dismiss();
        final org.thunderdog.challegram.BaseActivity activity = context();
        UI.post(() -> {
          android.content.Intent intent = android.content.Intent.makeRestartActivityTask(new android.content.ComponentName(activity, org.thunderdog.challegram.MainActivity.class));
          activity.startActivity(intent);
          Runtime.getRuntime().exit(0);
        }, 300);
      }));
      body.addView(Tgx101Sheet.row(context, 0, 0, Lang.getString(R.string.Tgx101RestartLater), null, false, v -> handle[0].dismiss()));
    });
  }

  // (user 2026-11-05 «шрифты должны быть наглядны»): each name in its own font, with a sample beside it in the app's language
  private void tgx101ShowFonts () {
    final int[][] fonts = {
      {Settings.APP_FONT_MANROPE, R.string.Tgx101FontManrope},
      {Settings.APP_FONT_ROBOTO, R.string.Tgx101FontRoboto},
      {Settings.APP_FONT_MONTSERRAT, R.string.Tgx101FontMontserrat},
      {Settings.APP_FONT_PT_SERIF, R.string.Tgx101FontPtSerif},
      {Settings.APP_FONT_MERRIWEATHER, R.string.Tgx101FontMerriweather},
      {Settings.APP_FONT_CONDENSED, R.string.Tgx101FontCondensed},
      {Settings.APP_FONT_INTER, R.string.Tgx101FontInter},
      {Settings.APP_FONT_GOOGLE_SANS, R.string.Tgx101FontGoogleSans},
      {Settings.APP_FONT_GOLOS, R.string.Tgx101FontGolos},
      {Settings.APP_FONT_SYSTEM, R.string.Tgx101FontSystem}
    };
    final Tgx101Sheet.Handle[] handle = new Tgx101Sheet.Handle[1];
    handle[0] = Tgx101Sheet.show(this, null, body -> {
      final int current = Settings.instance().getAppFont();
      body.addView(Tgx101Sheet.title(context, Lang.getString(R.string.Tgx101Font)));
      for (int[] font : fonts) {
        final int value = font[0];
        final android.graphics.Typeface face = org.thunderdog.challegram.tool.Fonts.tgx101PreviewFont(value);
        android.widget.LinearLayout row = new android.widget.LinearLayout(context);
        row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(Screen.dp(20f), Screen.dp(9f), Screen.dp(20f), Screen.dp(9f));
        org.thunderdog.challegram.tool.Views.setClickable(row);
        org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(row);
        android.widget.LinearLayout texts = new android.widget.LinearLayout(context);
        texts.setOrientation(android.widget.LinearLayout.VERTICAL);
        android.widget.TextView name = new android.widget.TextView(context);
        name.setText(Lang.getString(font[1]));
        name.setTypeface(face);
        name.setTextColor(Theme.textAccentColor());
        name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 17f);
        texts.addView(name);
        android.widget.TextView sample = new android.widget.TextView(context);
        sample.setText(Lang.getString(R.string.Tgx101FontSample));
        sample.setTypeface(face);
        sample.setTextColor(Theme.textDecentColor());
        sample.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
        sample.setSingleLine(true);
        sample.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(sample);
        row.addView(texts, new android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (value == current) {
          android.widget.ImageView check = new android.widget.ImageView(context);
          check.setImageResource(R.drawable.baseline_check_24);
          check.setColorFilter(Theme.getColor(org.thunderdog.challegram.theme.ColorId.iconActive));
          row.addView(check);
        }
        row.setOnClickListener(v -> {
          handle[0].dismiss();
          if (value != Settings.instance().getAppFont()) {
            Settings.instance().setAppFont(value);
            adapter.updateValuedSettingById(R.id.btn_tgx101Font);
            tgx101AskRestart(R.string.Tgx101FontRestart);
          }
        });
        body.addView(row);
      }
      android.widget.TextView hint = new android.widget.TextView(context);
      hint.setText(Lang.getString(R.string.Tgx101FontHint));
      hint.setTextColor(Theme.textDecentColor());
      hint.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13f);
      hint.setPadding(Screen.dp(20f), Screen.dp(8f), Screen.dp(20f), Screen.dp(12f));
      body.addView(hint);
    });
  }

  @Override
  public void onApplySettings (@IdRes int id, SparseIntArray result) {
    if (id == R.id.btn_dataSaverForce) {
      final boolean forceMobile = result.get(R.id.btn_forceMobile) != 0;
      final boolean forceRoaming = result.get(R.id.btn_forceRoaming) != 0;

      if (tdlib.files().setDataSaverForcedOptions(forceMobile, forceRoaming)) {
        adapter.updateValuedSettingById(R.id.btn_dataSaver);
        adapter.updateValuedSettingById(id);
      }
    } else if (id == R.id.btn_roundStabilization) {
      final int res = result.get(R.id.btn_roundStabilization);
      int mode;
      if (res == R.id.btn_roundStabilizationOff) {
        mode = Settings.ROUND_STABILIZATION_OFF;
      } else if (res == R.id.btn_roundStabilizationSystem) {
        mode = Settings.ROUND_STABILIZATION_SYSTEM;
      } else if (res == R.id.btn_roundStabilizationCamera2) {
        mode = Settings.ROUND_STABILIZATION_CAMERA2;
      } else {
        mode = Settings.ROUND_STABILIZATION_GYRO;
      }
      Settings.instance().setRoundStabilizationMode(mode);
      adapter.updateValuedSettingById(R.id.btn_roundStabilization);
    } else if (id == R.id.btn_tgx101MessageMenuBlockIcons) {
      // the ticked ones, in the default row's order first (reply, delete, edit, forward), then the menu's order; 5 at most
      StringBuilder places = new StringBuilder();
      int count = 0;
      List<Integer> wanted = new ArrayList<>();
      for (int d : Tgx101MessageMenu.defaultBlockIconIds()) wanted.add(d);
      for (int o : Tgx101MessageMenu.ORDERABLE_IDS) if (!wanted.contains(o)) wanted.add(o);
      for (int itemId : wanted) {
        if (count >= Tgx101MessageMenu.MAX_BLOCK_ICONS || result.get(itemId) == 0) continue;
        for (int k = 0; k < Tgx101MessageMenu.ORDERABLE_IDS.length; k++) {
          if (Tgx101MessageMenu.ORDERABLE_IDS[k] == itemId) {
            if (places.length() > 0) places.append(',');
            places.append(k);
            count++;
          }
        }
      }
      Settings.instance().setTgx101MessageMenuBlockIcons(places.toString());
      adapter.updateValuedSettingById(R.id.btn_tgx101MessageMenuBlockIcons);
    } else if (id == R.id.btn_tgx101MessageMenuHand) {
      Settings.instance().setTgx101MessageMenuLeftHand(result.get(R.id.btn_tgx101MessageMenuHand) == R.id.btn_tgx101MessageMenuHandLeft);
      adapter.updateValuedSettingById(R.id.btn_tgx101MessageMenuHand);
    } else if (id == R.id.btn_tgx101ChatListTextSize) {
      final int res = result.get(R.id.btn_tgx101ChatListTextSize);
      int size = res == R.id.btn_tgx101ChatListTextSize110 ? 110 : res == R.id.btn_tgx101ChatListTextSize120 ? 120 : res == R.id.btn_tgx101ChatListTextSize130 ? 130 : 100;
      Settings.instance().setChatListTextSize(size);
      adapter.updateValuedSettingById(R.id.btn_tgx101ChatListTextSize);
    } else if (id == R.id.btn_tgx101TextWeight) {
      final int res = result.get(R.id.btn_tgx101TextWeight);
      int weight = res == R.id.btn_tgx101TextWeight1 ? Settings.TEXT_WEIGHT_SLIGHTLY_BOLDER : res == R.id.btn_tgx101TextWeight2 ? Settings.TEXT_WEIGHT_SEMIBOLD : Settings.TEXT_WEIGHT_NORMAL;
      if (weight != Settings.instance().getTextWeight()) {
        Settings.instance().setTextWeight(weight);
        adapter.updateValuedSettingById(R.id.btn_tgx101TextWeight);
        tgx101AskRestart(R.string.Tgx101TextWeightRestart);
      }
    } else if (id == R.id.btn_bigEmojiSize) {
      final int res = result.get(R.id.btn_bigEmojiSize);
      int size;
      if (res == R.id.btn_bigEmojiSizeOff) {
        size = Settings.BIG_EMOJI_SIZE_OFF;
      } else if (res == R.id.btn_bigEmojiSize60) {
        size = 60;
      } else if (res == R.id.btn_bigEmojiSize80) {
        size = 80;
      } else if (res == R.id.btn_bigEmojiSize125) {
        size = 125;
      } else {
        size = Settings.BIG_EMOJI_SIZE_DEFAULT;
      }
      Settings.instance().setBigEmojiSize(size);
      adapter.updateValuedSettingById(R.id.btn_bigEmojiSize);
    } else if (id == R.id.btn_roundVideoQuality) {
      final int res = result.get(R.id.btn_roundVideoQuality);
      int quality;
      if (res == R.id.btn_roundQualitySd) {
        quality = Settings.ROUND_VIDEO_QUALITY_SD;
      } else if (res == R.id.btn_roundQualityHq) {
        quality = Settings.ROUND_VIDEO_QUALITY_HQ;
      } else if (res == R.id.btn_roundQualityMax) {
        quality = Settings.ROUND_VIDEO_QUALITY_MAX;
      } else {
        quality = Settings.ROUND_VIDEO_QUALITY_HIGH;
      }
      Settings.instance().setRoundVideoQuality(quality);
      adapter.updateValuedSettingById(R.id.btn_roundVideoQuality);
    } else if (id == R.id.btn_tgx101RingRampTime) {
      final int res = result.get(R.id.btn_tgx101RingRampTime);
      int seconds = res == R.id.btn_tgx101RingRamp5 ? 5 : res == R.id.btn_tgx101RingRamp10 ? 10 : res == R.id.btn_tgx101RingRamp15 ? 15 : res == R.id.btn_tgx101RingRamp20 ? 20 : 30;
      Settings.instance().setTgx101RingRampSeconds(seconds);
      adapter.updateValuedSettingById(R.id.btn_tgx101RingRampTime);
    } else if (id == R.id.btn_lessDataForCalls) {
      final int res = result.get(R.id.btn_lessDataForCalls);
      final @DataSavingOption int option =
        res == R.id.btn_always ? DataSavingOption.ALWAYS :
        res == R.id.btn_mobile ? DataSavingOption.MOBILE :
        res == R.id.btn_roaming ? DataSavingOption.ROAMING :
        DataSavingOption.NEVER;

      if (tdlib.files().setVoipDataSavingOption(option)) {
        adapter.updateValuedSettingById(R.id.btn_lessDataForCalls);
      }
    } else if (id == R.id.btn_inPrivateChats || id == R.id.btn_inGroupChats || id == R.id.btn_inChannelChats || id == R.id.btn_mediaMobileLimits || id == R.id.btn_mediaWiFiLimits || id == R.id.btn_mediaRoamingLimits) {
      int size = 0;
      int flags = 0;
      final int itemCount = result.size();
      for (int i = 0; i < itemCount; i++) {
        int key = result.keyAt(i);
        int value = result.valueAt(i);
        if (key == R.id.btn_size) {
          size = TdlibFilesManager.DOWNLOAD_LIMIT_OPTIONS[value];
        } else if (key == R.id.btn_photos) {
          flags |= TdlibFilesManager.DOWNLOAD_FLAG_PHOTO;
        } else if (key == R.id.btn_voice) {
          flags |= TdlibFilesManager.DOWNLOAD_FLAG_VOICE;
        } else if (key == R.id.btn_videoNote) {
          flags |= TdlibFilesManager.DOWNLOAD_FLAG_VIDEO_NOTE;
        } else if (key == R.id.btn_video) {
          flags |= TdlibFilesManager.DOWNLOAD_FLAG_VIDEO;
        } else if (key == R.id.btn_file) {
          flags |= TdlibFilesManager.DOWNLOAD_FLAG_FILE;
        } else if (key == R.id.btn_music) {
          flags |= TdlibFilesManager.DOWNLOAD_FLAG_MUSIC;
        } else if (key == R.id.btn_gif) {
          flags |= TdlibFilesManager.DOWNLOAD_FLAG_GIF;
        }
      }

      boolean changed = false;
      if (id == R.id.btn_inPrivateChats) {
        changed = tdlib.files().setDownloadInPrivateChats(flags);
      } else if (id == R.id.btn_inGroupChats) {
        changed = tdlib.files().setDownloadInGroupChats(flags);
      } else if (id == R.id.btn_inChannelChats) {
        changed = tdlib.files().setDownloadInChannelChats(flags);
      } else if (id == R.id.btn_mediaMobileLimits) {
        changed = tdlib.files().setLimitsOverMobile(flags, size);
      } else if (id == R.id.btn_mediaWiFiLimits) {
        changed = tdlib.files().setLimitsOverWiFi(flags, size);
      } else if (id == R.id.btn_mediaRoamingLimits) {
        changed = tdlib.files().setLimitsOverRoaming(flags, size);
      }

      if (changed) {
        adapter.updateValuedSettingById(id);
      }
    }
  }

  // TGx101: photo on the call screen

  private static int callPhotoModeName (int mode) {
    switch (mode) {
      case Settings.CALL_PHOTO_FULL_SCREEN: return R.string.Tgx101CallPhotoFullScreen;
      case Settings.CALL_PHOTO_NONE: return R.string.Tgx101CallPhotoNone;
      default: return R.string.Tgx101CallPhotoCircle;
    }
  }

  private static int quickReplyIndex (int id) {
    if (id == R.id.btn_tgx101QuickReply1) return 0;
    if (id == R.id.btn_tgx101QuickReply2) return 1;
    if (id == R.id.btn_tgx101QuickReply3) return 2;
    if (id == R.id.btn_tgx101QuickReply4) return 3;
    if (id == R.id.btn_tgx101QuickReply5) return 4;
    return -1;
  }

  // TGx101: own speech recognition models (MagiX → Speech recognition)

  private final org.thunderdog.challegram.data.Tgx101SpeechModels.Listener tgx101SpeechListener = model -> {
    if (!isDestroyed() && adapter != null) {
      adapter.updateValuedSettingById(R.id.btn_tgx101SpeechModel);
    }
  };

  private String tgx101SpeechModelStatus () {
    java.util.List<String> packs = org.thunderdog.challegram.dictation.Tgx101Asr.downloadedPacks();
    for (String name : packs) {
      if (org.thunderdog.challegram.data.Tgx101SpeechModels.packProgress(name) >= 0) return Lang.getString(R.string.Tgx101SpeechModelDownloading, org.thunderdog.challegram.data.Tgx101SpeechModels.packProgress(name));
    }
    if (packs.isEmpty()) return Lang.getString(R.string.Tgx101SpeechModelNone);
    if (packs.size() > 1) return Lang.getString(R.string.Tgx101SpeechPacksCount, packs.size());
    String[] codes = org.thunderdog.challegram.dictation.Tgx101Asr.packCodes(packs.get(0));
    return codes != null ? org.thunderdog.challegram.dictation.Tgx101Asr.packTitle(codes) : packs.get(0);
  }

  // TGx101: on-device translation dictionaries with their size (user 2026-10-03)
  private void showTgx101TranslateModels () {
    org.thunderdog.challegram.util.Tgx101OnDeviceTranslator.downloadedModels(languages -> {
      if (isDestroyed()) return;
      int size = org.thunderdog.challegram.util.Tgx101OnDeviceTranslator.MODEL_SIZE_MB;
      if (languages.isEmpty()) {
        showOptions(Lang.getString(R.string.Tgx101TranslateModelsNone, size), new int[] {R.id.btn_done}, new String[] {Lang.getString(R.string.OK)}, null, null, (v, id) -> true);
        return;
      }
      int[] ids = new int[languages.size()];
      String[] names = new String[languages.size()];
      int[] icons = new int[languages.size()];
      for (int i = 0; i < ids.length; i++) {
        ids[i] = i + 1;
        names[i] = org.thunderdog.challegram.util.Tgx101OnDeviceTranslator.languageName(languages.get(i)) + " · ≈" + size + " " + Lang.getString(R.string.Tgx101Megabytes) + " · " + Lang.getString(R.string.Tgx101SpeechModelDelete);
        icons[i] = R.drawable.baseline_delete_24;
      }
      showOptions(Lang.getString(R.string.Tgx101TranslateModelsHint, languages.size() * size), ids, names, null, icons, (v, optionId) -> {
        String language = languages.get(optionId - 1);
        org.thunderdog.challegram.util.Tgx101OnDeviceTranslator.deleteModel(language, () -> UI.showToast(R.string.Tgx101TranslateModelDeleted, android.widget.Toast.LENGTH_SHORT));
        return true;
      });
    });
  }

  /** (user 2026-10-17) Cloudflare Whisper: the account ID, then the token; the engine is switched once both are here */
  private static String tgx101InputSizeName (int dp) {
    int[] names = {R.string.Tgx101InputSize18, R.string.Tgx101InputSize20, R.string.Tgx101InputSize22, R.string.Tgx101InputSize24, R.string.Tgx101InputSize27};
    int[] values = Settings.TGX101_INPUT_SIZES;
    for (int i = 0; i < values.length; i++) if (values[i] == dp) return Lang.getString(names[i]);
    return String.valueOf(dp);
  }

  private void askTgx101Cloudflare () {
    openInputAlert(Lang.getString(R.string.Tgx101CloudflareAccount), Lang.getString(R.string.Tgx101CloudflareAccountHint), R.string.Done, R.string.Cancel, Settings.instance().tgx101CloudflareAccount(), (inputView, account) -> {
      String id = account.trim();
      if (!id.matches("[0-9a-fA-F]{16,64}")) return false;
      UI.post(() -> openInputAlert(Lang.getString(R.string.Tgx101CloudflareToken), Lang.getString(R.string.Tgx101CloudflareTokenHint), R.string.Done, R.string.Cancel, Settings.instance().tgx101CloudflareToken(), (inputView2, token) -> {
        String t = token.trim();
        if (t.length() < 20 || t.contains(" ")) return false;
        Settings.instance().setTgx101Cloudflare(id, t);
        Settings.instance().setTgx101SpeechEngine(Settings.TGX101_SPEECH_CLOUDFLARE);
        if (adapter != null) adapter.updateValuedSettingById(R.id.btn_tgx101SpeechEngine);
        UI.post(() -> showOptions(Lang.getString(R.string.Tgx101CloudflareWarning), new int[] {R.id.btn_done}, new String[] {Lang.getString(R.string.OK)}, null, null, null), 300);
        return true;
      }, true), 300);
      return true;
    }, true);
  }

  private void showTgx101SpeechModels () {
    if (!org.thunderdog.challegram.data.Tgx101SpeechModels.isSupported()) {
      return;
    }
    navigateTo(new Tgx101SpeechPacksController(context, tdlib)); // (user 2026-12-11 «должно быть списком»)
  }

  private static int callCardModeName (int mode) {
    switch (mode) {
      case Settings.CALL_CARD_SYSTEM: return R.string.Tgx101CallCardSystem;
      case Settings.CALL_CARD_OWN: return R.string.Tgx101CallCardOwn;
      default: return R.string.Tgx101CallCardAuto;
    }
  }

  private void showCallCardModes () {
    final int[] modes = {Settings.CALL_CARD_AUTO, Settings.CALL_CARD_SYSTEM, Settings.CALL_CARD_OWN};
    final int current = Settings.instance().getCallCardMode();
    ListItem[] items = new ListItem[modes.length];
    for (int i = 0; i < modes.length; i++) {
      items[i] = new ListItem(ListItem.TYPE_RADIO_OPTION, modes[i] + 1, 0, callCardModeName(modes[i]), R.id.btn_tgx101CallCard, modes[i] == current);
    }
    showSettings(new SettingsWrapBuilder(R.id.btn_tgx101CallCard)
      .setRawItems(items)
      .addHeaderItem(Lang.getString(R.string.Tgx101CallCardHint))
      .setIntDelegate((id, result) -> {
        int selected = result.get(R.id.btn_tgx101CallCard);
        if (selected > 0) {
          Settings.instance().setCallCardMode(selected - 1);
          adapter.updateValuedSettingById(R.id.btn_tgx101CallCard);
        }
      }));
  }

  private void showCallPhotoModes () {
    final int[] modes = {Settings.CALL_PHOTO_CIRCLE, Settings.CALL_PHOTO_FULL_SCREEN, Settings.CALL_PHOTO_NONE};
    final int current = Settings.instance().getCallPhotoMode();
    ListItem[] items = new ListItem[modes.length];
    for (int i = 0; i < modes.length; i++) {
      items[i] = new ListItem(ListItem.TYPE_RADIO_OPTION, modes[i] + 1, 0, callPhotoModeName(modes[i]), R.id.btn_tgx101CallPhoto, modes[i] == current);
    }
    showSettings(new SettingsWrapBuilder(R.id.btn_tgx101CallPhoto)
      .setRawItems(items)
      .setIntDelegate((id, result) -> {
        int selected = result.get(R.id.btn_tgx101CallPhoto);
        if (selected > 0) {
          Settings.instance().setCallPhotoMode(selected - 1);
          adapter.updateValuedSettingById(R.id.btn_tgx101CallPhoto);
        }
      }));
  }
}
