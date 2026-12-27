/*
 * This file is a part of PlumaGram
 * Copyright © 2026 1vank0 (https://github.com/Ivan-k0/plumagram-android)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.thunderdog.challegram.ui;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.unsorted.Settings;

/**
 * TGx101 (user 2026-12-22 «меню перегружено… разгрузить», the approved list «Разгрузка настроек»): where each of our settings
 * lives now. MagiX itself keeps six rows; the look is on one picture (Tgx101Look); the rest is in the ordinary sections.
 * A setting that was dropped keeps working with the value it has: while that value is not the usual one, it is listed under
 * «Changed earlier», where it can be put back.
 */
final class Tgx101MagixMap {
  private Tgx101MagixMap () { }

  static final int LOOK = 30, FEATURES = 31, GESTURES = 32, CALLS = 33, NOTIFICATIONS = 34, LANGUAGE = 35, MEDIA = 36, REPLIES = 37, EARLIER = 38;

  /** in the lists below: 0 — a new block; the rows that share one id (switches of Telegram X's own) go by their flag */
  private static final int PAUSE_MEDIA = -1, HD_PHOTOS = -2, KEEP_ALIVE = -3;

  static long flagOf (int row) {
    return row == PAUSE_MEDIA ? Settings.SETTING_FLAG_PAUSE_MEDIA_ON_RECORD : row == HD_PHOTOS ? Settings.SETTING_FLAG_SEND_PHOTOS_IN_HD : Settings.SETTING_FLAG_KEEP_ALIVE_CONNECTION;
  }

  /** the line under a block */
  static int note (int section, int block) {
    if (section == NOTIFICATIONS) return block == 1 ? R.string.KeepAliveConnectionHint : block == 2 ? R.string.Tgx101IdleCutHint : 0;
    if (section == LANGUAGE) return isShown(section, block == 0 ? R.id.btn_tgx101TranslateModels : R.id.btn_tgx101SpeechModel) ? block == 0 ? R.string.Tgx101TranslateOnDeviceHint : R.string.Tgx101SpeechModelHint : 0;
    if (section == REPLIES) return R.string.Tgx101QuickRepliesHint;
    if (section == EARLIER) return R.string.Tgx101ChangedEarlierHint;
    return 0;
  }

  /** «Changed earlier» opened by the search's reader: every dropped setting, whatever its value */
  static final int REVEAL_ALL = -1;

  /** {@code reveal}: the dropped setting the search has led to, 0 — none */
  static boolean isShown (int section, int id, int reveal) {
    return section == EARLIER && (reveal == REVEAL_ALL || reveal == id) || isShown(section, id);
  }

  static boolean isShown (int section, int id) {
    if (section == EARLIER) return isChanged(id);
    if (id == R.id.btn_tgx101KeepHighRate) return android.os.Build.VERSION.SDK_INT >= 35; // (user 2026-12-23): always in the menu, not only while it is on
    if (id == R.id.btn_tgx101TranslateModels) return Settings.instance().tgx101TranslateEngine() == Settings.TGX101_TRANSLATE_DEVICE;
    if (id == R.id.btn_tgx101SpeechModel) return Settings.instance().tgx101SpeechEngine() != Settings.TGX101_SPEECH_CLOUDFLARE; // the phone also steps in when Telegram can't
    return true;
  }

  private static final int[] FEATURES_ROWS = {R.id.btn_tgx101SavedSettingsOpen, R.id.btn_tgx101Peek, R.id.btn_tgx101AiOpen, R.id.btn_tgx101BirdOpen, R.id.btn_tgx101Filters, R.id.btn_tgx101ShowPeerIds, R.id.btn_tgx101KeepHighRate};
  private static final int[] GESTURES_ROWS = {R.id.btn_tgx101Gestures, R.id.btn_pullToSearch, R.id.btn_tgx101SwipeToStorage, R.id.btn_tgx101NextChannelSwipe, R.id.btn_tgx101SwipeKeyboard, R.id.btn_tgx101HideHeaderTyping, R.id.btn_tgx101Haptics};
  private static final int[] CALLS_ROWS = {R.id.btn_tgx101QuickCalls, R.id.btn_tgx101QuickReplies, R.id.btn_tgx101CallBubble, R.id.btn_tgx101RingRamp, R.id.btn_tgx101RingStart};
  private static final int[] NOTIFICATIONS_ROWS = {R.id.btn_tgx101Snooze, R.id.btn_tgx101ForegroundNotif, 0, KEEP_ALIVE, 0, R.id.btn_tgx101IdleCut};
  private static final int[] LANGUAGE_ROWS = {R.id.btn_tgx101TranslateOnDevice, R.id.btn_tgx101TranslateModels, R.id.btn_tgx101SuggestChatTranslation, 0, R.id.btn_tgx101SpeechEngine, R.id.btn_tgx101SpeechModel};
  private static final int[] MEDIA_ROWS = {R.id.btn_tgx101VoiceMic, R.id.btn_tgx101VoiceQueue, PAUSE_MEDIA, 0, R.id.btn_tgx101RoundCamera, R.id.btn_roundVideoQuality, 0,
    HD_PHOTOS, R.id.btn_tgx101ViewerOrientation, R.id.btn_tgx101TypeMedia, R.id.btn_tgx101NoAnimation, R.id.btn_tgx101SaveFolder};
  private static final int[] REPLIES_ROWS = {R.id.btn_tgx101QuickReply1, R.id.btn_tgx101QuickReply2, R.id.btn_tgx101QuickReply3, R.id.btn_tgx101QuickReply4, R.id.btn_tgx101QuickReply5};

  /** the dropped ones, in the order they are listed in when changed */
  private static final int[] DROPPED = {
    R.id.btn_tgx101MessageMenu, R.id.btn_tgx101MessageMenuOrder, R.id.btn_tgx101MenuOutlinedIcons, R.id.btn_tgx101EmojiEffects, R.id.btn_tgx101ChatMenuOrder, R.id.btn_tgx101DrawerOrder,
    R.id.btn_tgx101ChatsHoldMenu, R.id.btn_tgx101CapsuleMenu, R.id.btn_tgx101ContactsMenu,
    R.id.btn_tgx101UiText, R.id.btn_tgx101HeaderIcons, R.id.btn_tgx101UiBold, R.id.btn_tgx101ChatListTextSize, R.id.btn_tgx101InputFontScale,
    R.id.btn_tgx101HideInputCommands, R.id.btn_tgx101InputSenderAvatar, R.id.btn_tgx101HideInputEmoji, R.id.btn_tgx101SwapClipEmoji, R.id.btn_tgx101FieldLine, R.id.btn_tgx101BottomGap,
    R.id.btn_roundStabilization, R.id.btn_showDiscussButton, R.id.btn_tgx101ChannelMuteBell, R.id.btn_hideSubscribeLink
  };

  static int[] rows (int section) {
    switch (section) {
      case FEATURES: return FEATURES_ROWS;
      case GESTURES: return GESTURES_ROWS;
      case CALLS: return CALLS_ROWS;
      case NOTIFICATIONS: return NOTIFICATIONS_ROWS;
      case LANGUAGE: return LANGUAGE_ROWS;
      case MEDIA: return MEDIA_ROWS;
      case REPLIES: return REPLIES_ROWS;
      case EARLIER: return DROPPED;
      default: return new int[0];
    }
  }

  static int title (int section) {
    switch (section) {
      case LOOK: return R.string.Tgx101Look;
      case FEATURES: return R.string.Tgx101Functions;
      case GESTURES: return R.string.Tgx101GesturesAll;
      case CALLS: return R.string.Tgx101MoreCalls;
      case NOTIFICATIONS: return R.string.Tgx101MoreNotifications;
      case LANGUAGE: return R.string.Tgx101MoreLanguage;
      case MEDIA: return R.string.Tgx101MoreMedia;
      case REPLIES: return R.string.Tgx101QuickReplies;
      case EARLIER: return R.string.Tgx101ChangedEarlier;
      default: return 0;
    }
  }

  static int hint (int section) {
    switch (section) {
      case LOOK: return R.string.Tgx101LookHint;
      case FEATURES: return R.string.Tgx101FunctionsHint;
      case GESTURES: return R.string.Tgx101GesturesAllHint;
      case CALLS: return R.string.Tgx101MoreCallsHint;
      case NOTIFICATIONS: return R.string.Tgx101MoreNotificationsHint;
      case LANGUAGE: return R.string.Tgx101MoreLanguageHint;
      case MEDIA: return R.string.Tgx101MoreMediaHint;
      default: return 0;
    }
  }

  static int icon (int section) {
    switch (section) {
      case LOOK: return R.drawable.baseline_palette_24;
      case FEATURES: return R.drawable.baseline_stars_24;
      case GESTURES: return R.drawable.baseline_gesture_24;
      case CALLS: return R.drawable.baseline_call_24;
      case NOTIFICATIONS: return R.drawable.baseline_notifications_24;
      case LANGUAGE: return R.drawable.baseline_translate_24;
      case MEDIA: return R.drawable.baseline_camera_alt_24;
      default: return R.drawable.baseline_history_24;
    }
  }

  /** the row that opens a section, in MagiX or in an ordinary screen; -1 — not such a row */
  static int sectionOfRow (int id) {
    if (id == R.id.btn_tgx101Look) return LOOK;
    if (id == R.id.btn_tgx101Functions) return FEATURES;
    if (id == R.id.btn_tgx101GesturesAll) return GESTURES;
    if (id == R.id.btn_tgx101MoreCalls) return CALLS;
    if (id == R.id.btn_tgx101MoreNotifications) return NOTIFICATIONS;
    if (id == R.id.btn_tgx101MoreLanguage) return LANGUAGE;
    if (id == R.id.btn_tgx101MoreMedia) return MEDIA;
    if (id == R.id.btn_tgx101QuickReplies) return REPLIES;
    if (id == R.id.btn_tgx101ChangedEarlier) return EARLIER;
    return -1;
  }

  static ListItem row (int id) {
    int section = sectionOfRow(id);
    return new ListItem(ListItem.TYPE_VALUED_SETTING, id, icon(section), title(section));
  }

  /** the same in an ordinary screen of the settings: a plain row in a block of its own */
  static void addTo (java.util.List<ListItem> items, int id) {
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_SETTING, id, 0, title(sectionOfRow(id))));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, hint(sectionOfRow(id))));
  }

  static void open (org.thunderdog.challegram.navigation.ViewController<?> from, int section) {
    SettingsDataController c = new SettingsDataController(from.context(), from.tdlib());
    c.setArguments(new SettingsDataController.Args(SettingsDataController.MODE_TGX101).setTgx101Section(section));
    from.navigateTo(c);
  }

  // «Changed earlier»

  static int changedCount () {
    int n = 0;
    for (int id : DROPPED) if (isChanged(id)) n++;
    return n;
  }

  private static boolean otherOrder (int bar, String... usual) {
    return Tgx101BarOrder.isOwnOrder(bar, usual);
  }

  private static boolean nonEmpty (int[] ids) {
    return ids != null && ids.length > 0;
  }

  /** a dropped setting whose value is not the usual one of a new install */
  static boolean isChanged (int id) {
    Settings s = Settings.instance();
    if (id == R.id.btn_tgx101MessageMenu) return !s.useTgx101MessageMenu();
    if (id == R.id.btn_tgx101MessageMenuOrder) {
      if (nonEmpty(s.getTgx101MessageMenuOrder()) || s.getTgx101MessageMenuMore() != null) return true;
      for (int hidden : s.getTgx101MessageMenuHidden()) if (hidden != R.id.btn_tgx101QuoteShare && hidden != R.id.btn_tgx101Summary) return true;
      return false;
    }
    if (id == R.id.btn_tgx101MenuOutlinedIcons) return !s.tgx101MenuOutlinedIcons();
    if (id == R.id.btn_tgx101EmojiEffects) return !s.tgx101EmojiEffects();
    if (id == R.id.btn_tgx101ChatMenuOrder) return otherOrder(Tgx101BarOrder.BAR_CHAT_MENU, Tgx101BarOrder.CHAT_NEW_INSTALL, Settings.TGX101_CHAT_MENU_FRESH);
    if (id == R.id.btn_tgx101DrawerOrder) return otherOrder(Tgx101BarOrder.BAR_DRAWER, Tgx101BarOrder.DRAWER_NEW_INSTALL);
    if (id == R.id.btn_tgx101ChatsHoldMenu) return otherOrder(Tgx101BarOrder.BAR_CHATS_HOLD);
    if (id == R.id.btn_tgx101CapsuleMenu) return s.tgx101CapsuleMenuChanged();
    if (id == R.id.btn_tgx101ContactsMenu) return s.tgx101ContactsMenu() != 0x1F;
    if (id == R.id.btn_tgx101UiText) return s.tgx101UiTextSize() != 100 && s.tgx101UiTextSize() != uiText(size());
    if (id == R.id.btn_tgx101HeaderIcons) return s.tgx101HeaderIconSize() != 100;
    if (id == R.id.btn_tgx101UiBold) return s.tgx101UiBold();
    if (id == R.id.btn_tgx101ChatListTextSize) return s.getChatListTextSize() != 100 && s.getChatListTextSize() != chatList(size());
    if (id == R.id.btn_tgx101InputFontScale) return s.tgx101InputTextSize() != 18 && s.tgx101InputTextSize() != input(size());
    if (id == R.id.btn_tgx101HideInputCommands) return s.tgx101HideInputCommands();
    if (id == R.id.btn_tgx101InputSenderAvatar) return !s.tgx101InputSenderAvatar();
    if (id == R.id.btn_tgx101HideInputEmoji) return s.tgx101HideInputEmoji();
    if (id == R.id.btn_tgx101SwapClipEmoji) return s.tgx101SwapClipEmoji();
    if (id == R.id.btn_tgx101FieldLine) return s.tgx101FieldLine();
    if (id == R.id.btn_tgx101BottomGap) return s.bottomGapEnabled();
    if (id == R.id.btn_roundStabilization) return s.getRoundStabilizationMode() != Settings.ROUND_STABILIZATION_GYRO;
    if (id == R.id.btn_showDiscussButton) return s.showDiscussButton();
    if (id == R.id.btn_tgx101ChannelMuteBell) return !s.tgx101ChannelMuteBell();
    if (id == R.id.btn_hideSubscribeLink) return !s.hideChannelSubscribeLink();
    return false;
  }

  // One size of the text instead of four: the lists, the menus and the field follow the messages

  private static float size () {
    return Settings.instance().getChatFontSize();
  }

  private static int uiText (float size) {
    return size >= 24 ? 160 : size >= 22 ? 145 : size >= 20 ? 130 : size >= 18 ? 115 : 100;
  }

  private static int chatList (float size) {
    return size >= 20 ? 130 : size >= 18 ? 120 : size >= 16 ? 110 : 100;
  }

  private static int input (float size) {
    return size >= 24 ? 27 : size >= 22 ? 24 : size >= 20 ? 22 : size >= 18 ? 20 : 18;
  }

  /** the size of all the text; what was set apart from the messages by hand stays as it was set */
  static void setTextSize (float size) {
    Settings s = Settings.instance();
    boolean ui = !isChanged(R.id.btn_tgx101UiText), list = !isChanged(R.id.btn_tgx101ChatListTextSize), field = !isChanged(R.id.btn_tgx101InputFontScale);
    if (!s.setChatFontSize(size)) return;
    if (ui && s.tgx101UiTextSize() != uiText(size)) s.setTgx101UiTextSize(uiText(size));
    if (list && s.getChatListTextSize() != chatList(size)) s.setChatListTextSize(chatList(size));
    if (field && s.tgx101InputTextSize() != input(size)) s.setTgx101InputTextSize(input(size));
  }

  // The camera of a video message: three switches made one choice

  static final int ROUND_ASK = 0, ROUND_FRONT = 1, ROUND_REAR = 2, ROUND_LAST = 3;
  static final int[] ROUND_NAMES = {R.string.Tgx101RoundCameraAsk, R.string.Tgx101RoundCameraFront, R.string.Tgx101RoundCameraRear, R.string.Tgx101RoundCameraLast};

  static int roundCamera () {
    Settings s = Settings.instance();
    return s.tgx101RoundAskCamera() ? ROUND_ASK : s.tgx101RoundRememberCamera() ? ROUND_LAST : s.startRoundWithRear() ? ROUND_REAR : ROUND_FRONT;
  }

  static void setRoundCamera (int choice) {
    Settings s = Settings.instance();
    s.setTgx101RoundAskCamera(choice == ROUND_ASK);
    if (choice == ROUND_ASK) return; // the camera it starts with is asked each time; the two below keep what they had
    s.setTgx101RoundRememberCamera(choice == ROUND_LAST);
    if (choice != ROUND_LAST) s.setStartRoundWithRear(choice == ROUND_REAR);
  }
}
