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
 * lives now. (user 2026-12-28, a review «ничего не найти», mockup «Настройки словами», variant А): sections by the screen a setting
 * is seen on, plain rows with their values, what a setting does — by holding it (tip, Tgx101Look.samples).
 * A setting that was dropped keeps working with the value it has: while that value is not the usual one, it is listed under
 * «Changed earlier», where it can be put back.
 */
final class Tgx101MagixMap {
  private Tgx101MagixMap () { }

  static final int LIST = 30, FEATURES = 31, GESTURES = 32, CALLS = 33, NOTIFICATIONS = 34, LANGUAGE = 35, MEDIA = 36, REPLIES = 37, EARLIER = 38, CHAT = 39, FIELD = 40, CHANNELS = 41, TEXT = 42, MOTION = 43, TRY = 44;

  /** in the lists below: 0 — a new block; the rows that share one id (switches of Telegram X's own) go by their flag */
  private static final int PAUSE_MEDIA = -1, HD_PHOTOS = -2, KEEP_ALIVE = -3, LOOP_STICKERS = -4, ANIMATED_EMOJI = -5;

  static long flagOf (int row) {
    return row == PAUSE_MEDIA ? Settings.SETTING_FLAG_PAUSE_MEDIA_ON_RECORD : row == HD_PHOTOS ? Settings.SETTING_FLAG_SEND_PHOTOS_IN_HD : row == ANIMATED_EMOJI ? Settings.SETTING_FLAG_NO_ANIMATED_EMOJI : row == LOOP_STICKERS ? Settings.SETTING_FLAG_NO_ANIMATED_STICKERS_LOOP : Settings.SETTING_FLAG_KEEP_ALIVE_CONNECTION;
  }

  /** the name over a block, 0 — none */
  static int header (int section, int block) {
    final int[] names;
    switch (section) {
      case LIST: names = new int[] {R.string.Tgx101GroupLook, R.string.Tgx101GroupBars, R.string.Tgx101GroupStories}; break;
      case CHAT: names = new int[] {R.string.Tgx101GroupLook, R.string.Tgx101GroupMenu}; break;
      case FIELD: names = new int[] {R.string.Tgx101GroupField, R.string.Tgx101GroupVoice, R.string.Tgx101GroupRound}; break;
      case CHANNELS: names = new int[] {R.string.Tgx101GroupPosts, R.string.Tgx101GroupButtons}; break;
      case MEDIA: names = new int[] {R.string.Tgx101GroupViewer, R.string.Tgx101GroupFiles}; break;
      case CALLS: names = new int[] {R.string.Tgx101GroupCallScreen, R.string.Tgx101GroupRinging}; break;
      case MOTION: names = new int[] {R.string.Tgx101GroupMotionChats, R.string.Tgx101GroupMotionScreens, R.string.Tgx101GroupMotionSpeed}; break;
      default: return 0;
    }
    return block < names.length ? names[block] : 0;
  }

  /** what a setting does, in a sentence: by holding its row and over its choices; 0 — its name says it all */
  static int tip (int id, long flag) {
    if (id == R.id.btn_toggleNewSetting) return flag == Settings.SETTING_FLAG_PAUSE_MEDIA_ON_RECORD ? R.string.Tgx101TipPauseMedia : flag == Settings.SETTING_FLAG_SEND_PHOTOS_IN_HD ? R.string.Tgx101TipHd : flag == Settings.SETTING_FLAG_KEEP_ALIVE_CONNECTION ? R.string.Tgx101TipKeepAlive : flag == Settings.SETTING_FLAG_NO_ANIMATED_STICKERS_LOOP ? R.string.Tgx101TipLoopStickers : flag == Settings.SETTING_FLAG_NO_ANIMATED_EMOJI ? R.string.Tgx101TipAnimatedEmoji : 0;
    for (int[] t : TIPS) if (t[0] == id) return t[1];
    return 0;
  }

  private static final int[][] TIPS = {
    {R.id.btn_tgx101ChatsFlat, R.string.Tgx101TipChatsFlat},
    {R.id.btn_tgx101ChatsTags, R.string.Tgx101TipChatsTags},
    {R.id.btn_tgx101HideCompose, R.string.Tgx101TipCompose},
    {R.id.btn_tgx101NavCapsule, R.string.Tgx101TipNav},
    {R.id.btn_tgx101CapsuleTabs, R.string.Tgx101TipCapsuleTabs},
    {R.id.btn_tgx101ChatsHoldMenu, R.string.Tgx101TipChatsHold},
    {R.id.btn_tgx101CapsuleMenu, R.string.Tgx101TipSettingsHold},
    {R.id.btn_tgx101ContactsMenu, R.string.Tgx101TipContactsHold},
    {R.id.btn_tgx101DrawerOrder, R.string.Tgx101TipDrawer},
    {R.id.btn_tgx101SolidControls, R.string.Tgx101TipGlass},
    {R.id.btn_tgx101StoriesMode, R.string.Tgx101TipStories},
    {R.id.btn_tgx101StoriesFolders, R.string.Tgx101TipStoriesFolders},
    {R.id.btn_tgx101PinnedHeader, R.string.Tgx101TipPin},
    {R.id.btn_tgx101MessageOnline, R.string.Tgx101TipOnline},
    {R.id.btn_tgx101HideAllReactions, R.string.Tgx101TipReactions},
    {R.id.btn_tgx101TopicTabs, R.string.Tgx101TipTopics},
    {R.id.btn_tgx101DeleteStyle, R.string.Tgx101TipDelete},
    {R.id.btn_tgx101NavBarColor, R.string.Tgx101TipNavBar},
    {R.id.btn_tgx101MessageMenuBlocks, R.string.Tgx101TipMenuView},
    {R.id.btn_tgx101MessageMenuOrder, R.string.Tgx101TipMenuOrder},
    {R.id.btn_tgx101ChatMenuOrder, R.string.Tgx101TipChatMenu},
    {R.id.btn_tgx101MessageMenuHand, R.string.Tgx101TipLeftHand},
    {R.id.btn_tgx101MessageMenuBlockIcons, R.string.Tgx101TipBlockIcons},
    {R.id.btn_tgx101FormatMenu, R.string.Tgx101TipFormatMenu},
    {R.id.btn_tgx101FloatingInput, R.string.Tgx101TipField},
    {R.id.btn_tgx101SendLook, R.string.Tgx101TipSend},
    {R.id.btn_tgx101HideInputCamera, R.string.Tgx101TipCamera},
    {R.id.btn_tgx101HideHeaderTyping, R.string.Tgx101TipHeaderTyping},
    {R.id.btn_tgx101VoiceLook, R.string.Tgx101TipVoiceLook},
    {R.id.btn_tgx101VoiceAnim, R.string.Tgx101TipVoiceAnim},
    {R.id.btn_tgx101VoiceMic, R.string.Tgx101VoiceMicHint},
    {R.id.btn_tgx101VoiceQueue, R.string.Tgx101TipVoiceQueue},
    {R.id.btn_tgx101RoundCamera, R.string.Tgx101TipRoundCamera},
    {R.id.btn_roundVideoQuality, R.string.Tgx101TipRoundQuality},
    {R.id.btn_tgx101HideChannelReactions, R.string.Tgx101TipPostReactions},
    {R.id.btn_showCommentsButton, R.string.Tgx101TipComments},
    {R.id.btn_separateChannelPosts, R.string.Tgx101TipPosts},
    {R.id.btn_tgx101HideSponsored, R.string.Tgx101TipAds},
    {R.id.btn_showChannelMuteButton, R.string.Tgx101TipMute},
    {R.id.btn_tgx101HideJoin, R.string.Tgx101TipJoin},
    {R.id.btn_tgx101HideDirect, R.string.Tgx101TipDirect},
    {R.id.btn_tgx101NextChannelSwipe, R.string.Tgx101TipNextChannel},
    {R.id.btn_tgx101ViewerBar, R.string.Tgx101TipViewer},
    {R.id.btn_tgx101MediaDots, R.string.Tgx101TipDots},
    {R.id.btn_tgx101ViewerOrientation, R.string.Tgx101TipOrientation},
    {R.id.btn_tgx101TypeMedia, R.string.Tgx101TipTypeMedia},
    {R.id.btn_tgx101AnimatedAvatars, R.string.Tgx101TipAnimatedAvatars},
    {R.id.btn_tgx101NoAnimation, R.string.Tgx101TipChatMotion},
    {R.id.btn_autoplayGIFs, R.string.Tgx101AutoplayHint},
    {R.id.btn_reduceMotion, R.string.Tgx101TipReduceMotion},
    {R.id.btn_tgx101SaveFolder, R.string.Tgx101TipSaveFolder},
    {R.id.btn_tgx101CallPhoto, R.string.Tgx101TipCallPhoto},
    {R.id.btn_tgx101CallTheme, R.string.Tgx101TipCallTheme},
    {R.id.btn_tgx101CallPattern, R.string.Tgx101TipFeathers},
    {R.id.btn_tgx101CallNameColor, R.string.Tgx101TipCallColor},
    {R.id.btn_tgx101CallCard, R.string.Tgx101TipCallCard},
    {R.id.btn_tgx101QuickCalls, R.string.Tgx101TipQuickCalls},
    {R.id.btn_tgx101QuickReplies, R.string.Tgx101TipQuickReplies},
    {R.id.btn_tgx101CallBubble, R.string.Tgx101TipCallBubble},
    {R.id.btn_tgx101RingRamp, R.string.Tgx101TipRingRamp},
    {R.id.btn_tgx101RingStart, R.string.Tgx101TipRingStart},
    {R.id.btn_tgx101Font, R.string.Tgx101TipFont},
    {R.id.btn_tgx101TextWeight, R.string.Tgx101TipTextWeight},
    {R.id.btn_bigEmojiSize, R.string.Tgx101TipEmoji},
    {R.id.btn_tgx101Gestures, R.string.Tgx101TipGestures},
    {R.id.btn_pullToSearch, R.string.Tgx101TipPull},
    {R.id.btn_tgx101SwipeToStorage, R.string.Tgx101TipSwipeStorage},
    {R.id.btn_tgx101SwipeKeyboard, R.string.Tgx101TipSwipeKeyboard},
    {R.id.btn_tgx101SmallReactions, R.string.Tgx101TipSmallReactions},
    {R.id.btn_tgx101Haptics, R.string.Tgx101TipHaptics},
    {R.id.btn_tgx101SavedSettingsOpen, R.string.Tgx101TipSaved},
    {R.id.btn_tgx101Peek, R.string.Tgx101TipPeek},
    {R.id.btn_tgx101AiOpen, R.string.Tgx101TipAi},
    {R.id.btn_tgx101BirdOpen, R.string.Tgx101TipBird},
    {R.id.btn_tgx101Filters, R.string.Tgx101TipFilters},
    {R.id.btn_tgx101ShowPeerIds, R.string.Tgx101TipPeerIds},
    {R.id.btn_tgx101KeepHighRate, R.string.Tgx101TipHighRate},
    {R.id.btn_tgx101Snooze, R.string.Tgx101TipSnooze},
    {R.id.btn_tgx101ForegroundNotif, R.string.Tgx101TipForeground},
    {R.id.btn_tgx101IdleCut, R.string.Tgx101TipIdleCut},
    {R.id.btn_tgx101TranslateOnDevice, R.string.Tgx101TipTranslate},
    {R.id.btn_tgx101TranslateModels, R.string.Tgx101TipTranslateModels},
    {R.id.btn_tgx101SuggestChatTranslation, R.string.Tgx101TipSuggestTranslate},
    {R.id.btn_tgx101SpeechEngine, R.string.Tgx101TipSpeech},
    {R.id.btn_tgx101SpeechModel, R.string.Tgx101TipSpeechModel},
    {R.id.btn_tgx101TryRecent, R.string.Tgx101TipTryRecent},
    {R.id.btn_tgx101TryOrder, R.string.Tgx101TipTryOrder},
    {R.id.btn_tgx101TryAdmin, R.string.Tgx101TipTryAdmin},
    {R.id.btn_tgx101TryForwardEdit, R.string.Tgx101TipTryForwardEdit},
    {R.id.btn_tgx101TryMarks, R.string.Tgx101TipTryMarks},
    {R.id.btn_tgx101TryOwnNames, R.string.Tgx101TipTryOwnNames},
    {R.id.btn_tgx101TryWho, R.string.Tgx101TipTryWho},
    {R.id.btn_tgx101TryLinks, R.string.Tgx101TipTryLinks}
  };

  /** the line under a block */
  static int note (int section, int block) {
    if (section == NOTIFICATIONS) return block == 1 ? R.string.KeepAliveConnectionHint : block == 2 ? R.string.Tgx101IdleCutHint : 0;
    if (section == LANGUAGE) return isShown(section, block == 0 ? R.id.btn_tgx101TranslateModels : R.id.btn_tgx101SpeechModel) ? block == 0 ? R.string.Tgx101TranslateOnDeviceHint : R.string.Tgx101SpeechModelHint : 0;
    if (section == MOTION) return block == 0 ? R.string.Tgx101MotionNote : 0;
    if (section == TRY) return R.string.Tgx101TryNote;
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
    if (id == R.id.btn_tgx101CapsuleTabs || id == R.id.btn_tgx101ChatsHoldMenu || id == R.id.btn_tgx101CapsuleMenu || id == R.id.btn_tgx101ContactsMenu) return Settings.instance().tgx101NavCapsule(); // the bottom menu's own
    if (id == R.id.btn_tgx101DrawerOrder) return !Settings.instance().tgx101NavCapsule(); // with the bottom menu there is no side one
    if (id == R.id.btn_tgx101MessageMenuBlockIcons) return Settings.instance().tgx101MessageMenuBlocks(); // only the «blocks» menu has them
    if (id == R.id.btn_tgx101AnimatedAvatars) return android.os.Build.VERSION.SDK_INT >= 21; // they never move on Android 4 (Tdlib.tgx101AvatarsMove)
    if (id == R.id.btn_tgx101KeepHighRate) return android.os.Build.VERSION.SDK_INT >= 35; // (user 2026-12-23): always in the menu, not only while it is on
    if (id == R.id.btn_tgx101TranslateModels) return Settings.instance().tgx101TranslateEngine() == Settings.TGX101_TRANSLATE_DEVICE;
    if (id == R.id.btn_tgx101SpeechModel) return Settings.instance().tgx101SpeechEngine() != Settings.TGX101_SPEECH_CLOUDFLARE; // the phone also steps in when Telegram can't
    return true;
  }

  private static final int[] LIST_ROWS = {R.id.btn_tgx101ChatsFlat, R.id.btn_tgx101ChatsTags, R.id.btn_tgx101HideCompose, 0,
    R.id.btn_tgx101NavCapsule, R.id.btn_tgx101CapsuleTabs, R.id.btn_tgx101ChatsHoldMenu, R.id.btn_tgx101CapsuleMenu, R.id.btn_tgx101ContactsMenu, R.id.btn_tgx101DrawerOrder, R.id.btn_tgx101SolidControls, 0, R.id.btn_tgx101StoriesMode, R.id.btn_tgx101StoriesFolders};
  private static final int[] CHAT_ROWS = {R.id.btn_tgx101PinnedHeader, R.id.btn_tgx101MessageOnline, R.id.btn_tgx101HideAllReactions, R.id.btn_tgx101SmallReactions, R.id.btn_tgx101TopicTabs, R.id.btn_tgx101NavBarColor, 0,
    // (user 2026-12-28 «это всё нужно вернуть в настройки»): what is in the menus stands beside how they look
    R.id.btn_tgx101MessageMenuBlocks, R.id.btn_tgx101MessageMenuOrder, R.id.btn_tgx101MessageMenuBlockIcons, R.id.btn_tgx101MessageMenuHand, R.id.btn_tgx101ChatMenuOrder, R.id.btn_tgx101FormatMenu};
  private static final int[] FIELD_ROWS = {R.id.btn_tgx101FloatingInput, R.id.btn_tgx101SendLook, R.id.btn_tgx101HideInputCamera, R.id.btn_tgx101HideHeaderTyping, 0,
    R.id.btn_tgx101VoiceLook, R.id.btn_tgx101VoiceAnim, R.id.btn_tgx101VoiceMic, R.id.btn_tgx101VoiceQueue, PAUSE_MEDIA, 0, R.id.btn_tgx101RoundCamera, R.id.btn_roundVideoQuality};
  private static final int[] CHANNELS_ROWS = {R.id.btn_tgx101HideChannelReactions, R.id.btn_showCommentsButton, R.id.btn_separateChannelPosts, R.id.btn_tgx101HideSponsored, 0,
    R.id.btn_showChannelMuteButton, R.id.btn_tgx101HideJoin, R.id.btn_tgx101HideDirect, R.id.btn_tgx101NextChannelSwipe};
  private static final int[] FEATURES_ROWS = {R.id.btn_tgx101SavedSettingsOpen, R.id.btn_tgx101Peek, R.id.btn_tgx101AiOpen, R.id.btn_tgx101BirdOpen, R.id.btn_tgx101Filters, R.id.btn_tgx101ShowPeerIds};
  private static final int[] GESTURES_ROWS = {R.id.btn_tgx101Gestures, R.id.btn_pullToSearch, R.id.btn_tgx101SwipeToStorage, R.id.btn_tgx101SwipeKeyboard, R.id.btn_tgx101Haptics};
  private static final int[] CALLS_ROWS = {R.id.btn_tgx101CallPhoto, R.id.btn_tgx101CallTheme, R.id.btn_tgx101CallPattern, R.id.btn_tgx101CallNameColor, R.id.btn_tgx101CallCard, 0,
    R.id.btn_tgx101QuickCalls, R.id.btn_tgx101QuickReplies, R.id.btn_tgx101CallBubble, R.id.btn_tgx101RingRamp, R.id.btn_tgx101RingStart};
  private static final int[] NOTIFICATIONS_ROWS = {R.id.btn_tgx101Snooze, R.id.btn_tgx101ForegroundNotif, 0, KEEP_ALIVE, 0, R.id.btn_tgx101IdleCut};
  private static final int[] LANGUAGE_ROWS = {R.id.btn_tgx101TranslateOnDevice, R.id.btn_tgx101TranslateModels, R.id.btn_tgx101SuggestChatTranslation, 0, R.id.btn_tgx101SpeechEngine, R.id.btn_tgx101SpeechModel};
  private static final int[] MEDIA_ROWS = {R.id.btn_tgx101ViewerBar, R.id.btn_tgx101MediaDots, R.id.btn_tgx101ViewerOrientation, 0,
    HD_PHOTOS, R.id.btn_tgx101TypeMedia, R.id.btn_tgx101SaveFolder};
  // (user 2026-12-30 «свести в какое-то одно меню… разделить, чтобы это было понятно, что это работа с анимацией, с быстродействием»):
  // MagiX's own and Telegram X's (they stood in «Tweaks» and in the stickers' settings, a row there leads here)
  private static final int[] MOTION_ROWS = {R.id.btn_tgx101NoAnimation, R.id.btn_tgx101AnimatedAvatars, ANIMATED_EMOJI, LOOP_STICKERS, R.id.btn_autoplayGIFs, 0,
    R.id.btn_reduceMotion, R.id.btn_tgx101DeleteStyle, 0, R.id.btn_tgx101KeepHighRate};
  private static final int[] TRY_ROWS = {R.id.btn_tgx101TryRecent, R.id.btn_tgx101TryOrder, R.id.btn_tgx101TryAdmin, R.id.btn_tgx101TryMarks, R.id.btn_tgx101TryForwardEdit, R.id.btn_tgx101TryOwnNames, R.id.btn_tgx101TryWho, R.id.btn_tgx101TryLinks};
  private static final int[] REPLIES_ROWS = {R.id.btn_tgx101QuickReply1, R.id.btn_tgx101QuickReply2, R.id.btn_tgx101QuickReply3, R.id.btn_tgx101QuickReply4, R.id.btn_tgx101QuickReply5};

  static int tryName (int id) {
    if (id == R.id.btn_tgx101TryRecent) return R.string.Tgx101TryRecent;
    if (id == R.id.btn_tgx101TryOrder) return R.string.Tgx101TryOrder;
    if (id == R.id.btn_tgx101TryAdmin) return R.string.Tgx101TryAdmin;
    if (id == R.id.btn_tgx101TryForwardEdit) return R.string.Tgx101TryForwardEdit;
    if (id == R.id.btn_tgx101TryMarks) return R.string.Tgx101TryMarks;
    if (id == R.id.btn_tgx101TryOwnNames) return R.string.Tgx101TryOwnNames;
    if (id == R.id.btn_tgx101TryWho) return R.string.Tgx101TryWho;
    if (id == R.id.btn_tgx101TryLinks) return R.string.Tgx101TryLinks;
    return 0;
  }

  /** the feature a row of «Experimental» turns on and off, 0 — not such a row */
  static int tryOf (int id) {
    if (id == R.id.btn_tgx101TryRecent) return Settings.TGX101_TRY_RECENT;
    if (id == R.id.btn_tgx101TryOrder) return Settings.TGX101_TRY_ORDER;
    if (id == R.id.btn_tgx101TryAdmin) return Settings.TGX101_TRY_ADMIN;
    if (id == R.id.btn_tgx101TryForwardEdit) return Settings.TGX101_TRY_FORWARD_EDIT;
    if (id == R.id.btn_tgx101TryMarks) return Settings.TGX101_TRY_MARKS;
    if (id == R.id.btn_tgx101TryOwnNames) return Settings.TGX101_TRY_OWN_NAMES;
    if (id == R.id.btn_tgx101TryWho) return Settings.TGX101_TRY_WHO;
    if (id == R.id.btn_tgx101TryLinks) return Settings.TGX101_TRY_LINKS;
    return 0;
  }

  /** the dropped ones, in the order they are listed in when changed */
  private static final int[] DROPPED = {
    R.id.btn_tgx101MessageMenu, R.id.btn_tgx101MenuOutlinedIcons, R.id.btn_tgx101EmojiEffects,
    R.id.btn_tgx101UiText, R.id.btn_tgx101HeaderIcons, R.id.btn_tgx101UiBold, R.id.btn_tgx101ChatListTextSize, R.id.btn_tgx101InputFontScale,
    R.id.btn_tgx101HideInputCommands, R.id.btn_tgx101InputSenderAvatar, R.id.btn_tgx101HideInputEmoji, R.id.btn_tgx101SwapClipEmoji, R.id.btn_tgx101FieldLine, R.id.btn_tgx101BottomGap,
    R.id.btn_roundStabilization, R.id.btn_showDiscussButton, R.id.btn_tgx101ChannelMuteBell, R.id.btn_hideSubscribeLink
  };

  /** every section with rows of its own */
  static final int[] SECTIONS = {LIST, CHAT, FIELD, CHANNELS, TEXT, MEDIA, MOTION, GESTURES, FEATURES, TRY, CALLS, NOTIFICATIONS, LANGUAGE, REPLIES, EARLIER};

  static int[] rows (int section) {
    switch (section) {
      case LIST: return LIST_ROWS;
      case CHAT: return CHAT_ROWS;
      case FIELD: return FIELD_ROWS;
      case CHANNELS: return CHANNELS_ROWS;
      case FEATURES: return FEATURES_ROWS;
      case GESTURES: return GESTURES_ROWS;
      case CALLS: return CALLS_ROWS;
      case NOTIFICATIONS: return NOTIFICATIONS_ROWS;
      case LANGUAGE: return LANGUAGE_ROWS;
      case MEDIA: return MEDIA_ROWS;
      case MOTION: return MOTION_ROWS;
      case TRY: return TRY_ROWS;
      case REPLIES: return REPLIES_ROWS;
      case EARLIER: return DROPPED;
      default: return new int[0];
    }
  }

  static int title (int section) {
    switch (section) {
      case LIST: return R.string.Tgx101SectionChatList;
      case CHAT: return R.string.Tgx101SecChat;
      case FIELD: return R.string.Tgx101SecField;
      case CHANNELS: return R.string.Tgx101SecChannels;
      case TEXT: return R.string.Tgx101SecText;
      case FEATURES: return R.string.Tgx101Functions;
      case GESTURES: return R.string.Tgx101GesturesAll;
      case CALLS: return R.string.Tgx101SecCalls;
      case NOTIFICATIONS: return R.string.Tgx101SecNotifications;
      case LANGUAGE: return R.string.Tgx101SecLanguage;
      case MEDIA: return R.string.Tgx101SecMedia;
      case MOTION: return R.string.Tgx101SecMotion;
      case TRY: return R.string.Tgx101SecTry;
      case REPLIES: return R.string.Tgx101QuickReplies;
      case EARLIER: return R.string.Tgx101ChangedEarlier;
      default: return 0;
    }
  }

  static int hint (int section) {
    switch (section) {
      case LIST: return R.string.Tgx101SecListHint;
      case CHAT: return R.string.Tgx101SecChatHint;
      case FIELD: return R.string.Tgx101SecFieldHint;
      case CHANNELS: return R.string.Tgx101SecChannelsHint;
      case TEXT: return R.string.Tgx101SecTextHint;
      case FEATURES: return R.string.Tgx101FunctionsHint;
      case GESTURES: return R.string.Tgx101GesturesAllHint;
      case CALLS: return R.string.Tgx101SecCallsHint;
      case NOTIFICATIONS: return R.string.Tgx101SecNotificationsHint;
      case LANGUAGE: return R.string.Tgx101SecLanguageHint;
      case MEDIA: return R.string.Tgx101SecMediaHint;
      case MOTION: return R.string.Tgx101SecMotionHint;
      case TRY: return R.string.Tgx101SecTryHint;
      default: return 0;
    }
  }

  /** the sign by the title of a setting's hint: its own, or of the section it is in */
  static int hintIcon (ListItem item, int section) {
    switch (tryOf(item.getId())) {
      case Settings.TGX101_TRY_RECENT: return R.drawable.baseline_history_24;
      case Settings.TGX101_TRY_ORDER: return R.drawable.tgx101_sort_24;
      case Settings.TGX101_TRY_ADMIN: return R.drawable.tgx101_o_shield_24;
      case Settings.TGX101_TRY_FORWARD_EDIT: return R.drawable.baseline_edit_24;
      case Settings.TGX101_TRY_MARKS: return R.drawable.tgx101_flag_24;
      case Settings.TGX101_TRY_OWN_NAMES: return R.drawable.baseline_person_24;
      case Settings.TGX101_TRY_WHO: return R.drawable.baseline_visibility_24;
      case Settings.TGX101_TRY_LINKS: return R.drawable.baseline_link_24;
    }
    return item.getIconResource() != 0 ? item.getIconResource() : section >= 0 ? icon(section) : R.drawable.baseline_info_24;
  }

  static int icon (int section) {
    switch (section) {
      case LIST: return R.drawable.baseline_format_list_bulleted_type_24;
      case CHAT: return R.drawable.baseline_chat_bubble_24;
      case FIELD: return R.drawable.baseline_edit_24;
      case CHANNELS: return R.drawable.baseline_bullhorn_24;
      case TEXT: return R.drawable.baseline_format_text_24;
      case FEATURES: return R.drawable.baseline_stars_24;
      case GESTURES: return R.drawable.baseline_gesture_24;
      case CALLS: return R.drawable.baseline_call_24;
      case NOTIFICATIONS: return R.drawable.baseline_notifications_24;
      case LANGUAGE: return R.drawable.baseline_translate_24;
      case MEDIA: return R.drawable.baseline_camera_alt_24;
      case MOTION: return R.drawable.baseline_flash_on_24;
      case TRY: return R.drawable.templarian_baseline_flask_24;
      default: return R.drawable.baseline_history_24;
    }
  }

  /** the row that opens a section, in MagiX or in an ordinary screen; -1 — not such a row */
  static int sectionOfRow (int id) {
    if (id == R.id.btn_tgx101SecList) return LIST;
    if (id == R.id.btn_tgx101SecChat) return CHAT;
    if (id == R.id.btn_tgx101SecField) return FIELD;
    if (id == R.id.btn_tgx101SecChannels) return CHANNELS;
    if (id == R.id.btn_tgx101SecText) return TEXT;
    if (id == R.id.btn_tgx101Functions) return FEATURES;
    if (id == R.id.btn_tgx101GesturesAll) return GESTURES;
    if (id == R.id.btn_tgx101MoreCalls) return CALLS;
    if (id == R.id.btn_tgx101MoreNotifications) return NOTIFICATIONS;
    if (id == R.id.btn_tgx101MoreLanguage) return LANGUAGE;
    if (id == R.id.btn_tgx101MoreMedia) return MEDIA;
    if (id == R.id.btn_tgx101MoreMotion) return MOTION;
    if (id == R.id.btn_tgx101SecTry) return TRY;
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
    final int section = sectionOfRow(id); // named by what is in it: «Calls» inside «Calls» would say nothing
    items.add(new ListItem(ListItem.TYPE_SETTING, id, 0, section == CALLS ? R.string.Tgx101MoreCalls : section == NOTIFICATIONS ? R.string.Tgx101MoreNotifications : title(section)));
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

  /** a dropped setting whose value is not the usual one of a new install */
  static boolean isChanged (int id) {
    Settings s = Settings.instance();
    if (id == R.id.btn_tgx101MessageMenu) return !s.useTgx101MessageMenu();
    if (id == R.id.btn_tgx101MenuOutlinedIcons) return !s.tgx101MenuOutlinedIcons();
    if (id == R.id.btn_tgx101EmojiEffects) return !s.tgx101EmojiEffects();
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
