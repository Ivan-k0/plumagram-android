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
 * File created on 27/04/2015 at 15:32
 */
package org.thunderdog.challegram.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.location.Location;
import android.location.LocationManager;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.style.ClickableSpan;
import android.util.SparseIntArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.annotation.UiThread;
import androidx.collection.LongSparseArray;
import androidx.collection.SparseArrayCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.PagerAdapter;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.MainActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.MediaCollectorDelegate;
import org.thunderdog.challegram.component.attach.CustomItemAnimator;
import org.thunderdog.challegram.component.attach.MediaBottomFilesController;
import org.thunderdog.challegram.component.attach.MediaLayout;
import org.thunderdog.challegram.component.attach.MediaToReplacePickerManager;
import org.thunderdog.challegram.component.attach.SponsoredMessagesInfoController;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.component.chat.AttachLinearLayout;
import org.thunderdog.challegram.component.chat.AudioFile;
import org.thunderdog.challegram.component.chat.ChatBottomBarView;
import org.thunderdog.challegram.component.chat.ChatHeaderView;
import org.thunderdog.challegram.component.chat.ChatSearchMembersView;
import org.thunderdog.challegram.component.chat.CircleCounterBadgeView;
import org.thunderdog.challegram.component.chat.CommandKeyboardLayout;
import org.thunderdog.challegram.component.chat.CounterBadgeView;
import org.thunderdog.challegram.component.chat.EmojiToneHelper;
import org.thunderdog.challegram.component.chat.InlineResultsWrap;
import org.thunderdog.challegram.component.chat.InputView;
import org.thunderdog.challegram.component.chat.InvisibleImageView;
import org.thunderdog.challegram.component.chat.JoinRequestsView;
import org.thunderdog.challegram.component.chat.MessageSenderButton;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.MessageViewGroup;
import org.thunderdog.challegram.component.chat.MessagesAdapter;
import org.thunderdog.challegram.component.chat.MessagesHolder;
import org.thunderdog.challegram.component.chat.MessagesLayout;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.component.chat.MessagesSearchManagerMiddleware;
import org.thunderdog.challegram.component.chat.PinnedMessagesBar;
import org.thunderdog.challegram.component.chat.RaiseHelper;
import org.thunderdog.challegram.component.chat.ReplyBarView;
import org.thunderdog.challegram.component.chat.SilentButton;
import org.thunderdog.challegram.component.chat.StickerSuggestionAdapter;
import org.thunderdog.challegram.component.chat.TdlibSingleUnreadReactionsManager;
import org.thunderdog.challegram.component.chat.TopBarView;
import org.thunderdog.challegram.component.chat.VoiceVideoButtonView;
import org.thunderdog.challegram.component.chat.WallpaperAdapter;
import org.thunderdog.challegram.component.chat.WallpaperRecyclerView;
import org.thunderdog.challegram.component.chat.WallpaperView;
import org.thunderdog.challegram.component.popups.MessageSeenController;
import org.thunderdog.challegram.component.popups.ModernActionedLayout;
import org.thunderdog.challegram.component.sticker.StickerSmallView;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.core.Media;
import org.thunderdog.challegram.data.ContentPreview;
import org.thunderdog.challegram.data.InlineResult;
import org.thunderdog.challegram.data.InlineResultButton;
import org.thunderdog.challegram.data.InlineResultCommand;
import org.thunderdog.challegram.data.InlineResultCommon;
import org.thunderdog.challegram.data.InlineResultSticker;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGAudio;
import org.thunderdog.challegram.data.TGBotStart;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.data.TGMessageBotInfo;
import org.thunderdog.challegram.data.TGMessageLocation;
import org.thunderdog.challegram.data.TGMessageMedia;
import org.thunderdog.challegram.data.TGMessageSticker;
import org.thunderdog.challegram.data.TGSwitchInline;
import org.thunderdog.challegram.data.TGUser;
import org.thunderdog.challegram.data.ThreadInfo;
import org.thunderdog.challegram.filegen.PhotoGenerationInfo;
import org.thunderdog.challegram.filegen.VideoGenerationInfo;
import org.thunderdog.challegram.helper.BotHelper;
import org.thunderdog.challegram.helper.FoundUrls;
import org.thunderdog.challegram.helper.LinkPreview;
import org.thunderdog.challegram.helper.LiveLocationHelper;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageGalleryFile;
import org.thunderdog.challegram.loader.ImageReader;
import org.thunderdog.challegram.loader.ImageStrictCache;
import org.thunderdog.challegram.mediaview.MediaSelectDelegate;
import org.thunderdog.challegram.mediaview.MediaSpoilerSendDelegate;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.mediaview.MediaViewDelegate;
import org.thunderdog.challegram.mediaview.MediaViewThumbLocation;
import org.thunderdog.challegram.mediaview.SliderView;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.mediaview.data.MediaStack;
import org.thunderdog.challegram.navigation.ActivityResultHandler;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.ComplexHeaderView;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.HeaderButton;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MenuMoreWrap;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.NavigationStack;
import org.thunderdog.challegram.navigation.OptionsLayout;
import org.thunderdog.challegram.navigation.SelectDelegate;
import org.thunderdog.challegram.navigation.SettingsWrapBuilder;
import org.thunderdog.challegram.navigation.StopwatchHeaderButton;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.navigation.ViewPagerController;
import org.thunderdog.challegram.navigation.ViewPagerHeaderViewCompact;
import org.thunderdog.challegram.navigation.ViewPagerTopView;
import org.thunderdog.challegram.player.RecordAudioVideoController;
import org.thunderdog.challegram.player.RoundVideoController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.ChatListener;
import org.thunderdog.challegram.telegram.DateChangeListener;
import org.thunderdog.challegram.telegram.EmojiMediaType;
import org.thunderdog.challegram.telegram.GlobalAccountListener;
import org.thunderdog.challegram.telegram.ListManager;
import org.thunderdog.challegram.telegram.MessageListManager;
import org.thunderdog.challegram.telegram.MessageThreadListener;
import org.thunderdog.challegram.telegram.NotificationSettingsListener;
import org.thunderdog.challegram.telegram.RightId;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.telegram.TdlibSettingsManager;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.theme.TGBackground;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeManager;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.camera.CameraAccessImageView;
import org.thunderdog.challegram.unsorted.Passcode;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Test;
import org.thunderdog.challegram.util.CancellableResultHandler;
import org.thunderdog.challegram.util.HapticMenuHelper;
import org.thunderdog.challegram.util.OptionDelegate;
import org.thunderdog.challegram.util.Permissions;
import org.thunderdog.challegram.util.SenderPickerDelegate;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.util.Unlockable;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.v.HeaderEditText;
import org.thunderdog.challegram.v.MessagesLayoutManager;
import org.thunderdog.challegram.v.MessagesRecyclerView;
import org.thunderdog.challegram.voip.VoIPLogs;
import org.thunderdog.challegram.widget.AvatarView;
import org.thunderdog.challegram.widget.CheckBoxView;
import org.thunderdog.challegram.widget.CircleButton;
import org.thunderdog.challegram.widget.CollapseListView;
import org.thunderdog.challegram.widget.CustomTextView;
import org.thunderdog.challegram.widget.EmojiLayout;
import org.thunderdog.challegram.widget.EmojiPacksInfoView;
import org.thunderdog.challegram.widget.FillingSpace;
import org.thunderdog.challegram.widget.ForceTouchView;
import org.thunderdog.challegram.widget.KeyboardFrameLayout;
import org.thunderdog.challegram.widget.NoScrollTextView;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.ProgressComponentView;
import org.thunderdog.challegram.widget.RippleRevealView;
import org.thunderdog.challegram.widget.SendButton;
import org.thunderdog.challegram.widget.SeparatorView;
import org.thunderdog.challegram.widget.ShadowView;
import org.thunderdog.challegram.widget.TextFormattingLayout;
import org.thunderdog.challegram.widget.TripleAvatarView;
import org.thunderdog.challegram.widget.ViewPager;
import org.thunderdog.challegram.widget.WallpaperParametersView;
import org.thunderdog.challegram.widget.rtl.RtlViewPager;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.ClickHelper;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.collection.LongList;
import me.vkryl.core.collection.LongSet;
import me.vkryl.core.lambda.RunnableInt;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.Future;
import me.vkryl.core.lambda.RunnableBool;
import me.vkryl.core.lambda.RunnableData;
import tgx.td.ChatId;
import tgx.td.MessageId;
import tgx.td.Td;
import tgx.td.TdConstants;
import tgx.td.data.MessageWithProperties;
import tgx.td.ui.TdUi;

public class MessagesController extends ViewController<MessagesController.Arguments> implements
  Menu, Unlockable, View.OnClickListener,
  ActivityResultHandler, MoreDelegate, CommandKeyboardLayout.Callback, MediaCollectorDelegate, SelectDelegate,
  ReplyBarView.Callback, RaiseHelper.Listener,
  TGLegacyManager.EmojiLoadListener, ChatHeaderView.Callback, DateChangeListener,
  ChatListener, NotificationSettingsListener, EmojiLayout.Listener,
  MessageThreadListener, TdlibSingleUnreadReactionsManager.UnreadSingleReactionListener,
  TdlibCache.SupergroupDataChangeListener, TdlibCache.BasicGroupDataChangeListener, TdlibCache.SecretChatDataChangeListener,
  TdlibCache.UserDataChangeListener,
  TdlibCache.UserStatusChangeListener,
  FactorAnimator.Target,
  StickerSuggestionAdapter.Callback,
  MediaViewDelegate,
  ForceTouchView.PreviewDelegate,
  Settings.VideoModePreferenceListener,
  Settings.SettingsChangeListener,
  RecordAudioVideoController.RecordStateListeners,
  ViewPager.OnPageChangeListener, ViewPagerTopView.OnItemClickListener,
  TGMessage.SelectableDelegate, GlobalAccountListener, EmojiToneHelper.Delegate, ComplexHeaderView.Callback, LiveLocationHelper.Callback, CreatePollController.Callback,
  HapticMenuHelper.Provider, HapticMenuHelper.OnItemClickListener, TdlibSettingsManager.DismissRequestsListener, InputView.SelectionChangeListener {

  private boolean reuseEnabled;
  private boolean destroyInstance;

  public void setReuseEnabled (boolean enabled) {
    this.reuseEnabled = enabled;
  }

  public void setDestroyInstance () {
    destroyInstance = true;
  }

  private int flags;

  private @Nullable TdApi.Chat chat;
  private @Nullable TdApi.ChatList openedFromChatList;

  private ChatHeaderView headerCell;
  private DoubleHeaderView headerDoubleCell;

  private MessagesLayout contentView;
  private LinearLayout bottomWrap;
  private @Nullable Tgx101InputPlayer tgx101InputPlayer;
  private FillingSpace bottomSpace;
  private MessagesRecyclerView messagesView;

  private final MessagesManager manager;
  private BotHelper botHelper;

  private @Nullable InputView inputView;

  /** TGx101: while our in-bubble text selection is shown the input's system popup («Paste / Clipboard») and its
   * cursor handle are hidden (user's video 2026-10-05 18:01) */
  /** the chat's own field takes the focus (the keyboard stays up, now for it); false if there is none */
  public boolean tgx101FocusInput () {
    if (inputView == null || !androidx.core.view.ViewCompat.isAttachedToWindow(inputView)) return false;
    return inputView.requestFocus();
  }

  public void tgx101SetInputQuiet (boolean quiet) {
    if (inputView == null) return;
    inputView.setCursorVisible(!quiet);
    if (quiet) {
      inputView.cancelLongPress();
      int pos = inputView.getSelectionEnd();
      if (pos >= 0 && inputView.hasFocus()) inputView.setSelection(pos); // drops the insertion popup
    }
  }
  private final ClickHelper inputViewDisabledClickHelper = new ClickHelper(new ClickHelper.Delegate() {
    @Override
    public boolean needClickAt (View view, float x, float y) {
      return !hasSendBasicMessagePermission();
    }

    @Override
    public void onClickAt (View view, float x, float y) {
      context().tooltipManager().builder(view).show(tdlib, R.string.MessageInputTextDisabledHint).hideDelayed();
    }
  });
  private SeparatorView bottomShadowView;
  private boolean enableOnResume;

  private KeyboardFrameLayout emojiKeyboardFrameLayout;

  private EmojiLayout emojiLayout;
  private TextFormattingLayout textFormattingLayout;
  private AttachLinearLayout attachButtons;
  private ImageView emojiButton;
  private VoiceVideoButtonView recordButton;
  private SendButton sendButton;
  private HapticMenuHelper sendMenu;
  private CameraAccessImageView mediaButton;
  private InvisibleImageView cameraButton, scheduleButton;
  private InvisibleImageView commandButton;
  private @Nullable SilentButton silentButton;

  private HapticMenuHelper sendAsMenu;
  private MessageSenderButton messageSenderButton;

  private WallpaperView wallpaperViewBlurPreview;
  private WallpaperParametersView backgroundParamsView;

  private CircleCounterBadgeView goToNextFoundMessageButtonBadge, goToPrevFoundMessageButtonBadge;
  private FrameLayoutFix scrollToBottomButtonWrap, mentionButtonWrap, reactionsButtonWrap;
  private CircleButton scrollToBottomButton, mentionButton, reactionsButton;
  private CounterBadgeView unreadCountView, mentionCountView, reactionsCountView;

  public MessagesController (Context context, Tdlib tdlib) {
    super(context, tdlib);
    this.manager = new MessagesManager(this);
  }

  @Override
  public List<HapticMenuHelper.MenuItem> onCreateHapticMenu (View view) {
    TdApi.FormattedText currentText = null;
    boolean canSendWithoutMarkdown = inputView != null && !Td.equalsTo(inputView.getOutputText(true), currentText = inputView.getOutputText(false), true);
    List<HapticMenuHelper.MenuItem> items = tdlib.ui().fillDefaultHapticMenu(getChatId(), isEditingMessage(), canSendWithoutMarkdown, true);
    if (!canSendWithoutMarkdown && tdlib.shouldSendAsDice(currentText) && !isEditingMessage()) {
      if (items == null)
        items = new ArrayList<>();
      if (ContentPreview.EMOJI_DART.textRepresentation.equals(currentText.text)) {
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendNoMarkdown, Lang.getString(R.string.SendDiceAsEmoji), R.drawable.baseline_gps_fixed_24));
      } else if (ContentPreview.EMOJI_DICE.textRepresentation.equals(currentText.text)) {
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendNoMarkdown, Lang.getString(R.string.SendDiceAsEmoji), R.drawable.baseline_casino_24));
      } else {
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendNoMarkdown, Lang.getString(R.string.SendDiceAsEmoji), Drawables.emojiDrawable(currentText.text)));
      }
    }
    if (BuildConfig.DEBUG) {
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendToast, "Show toast", R.drawable.baseline_warning_24));
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_debugLtrEmoji, "Send LTR emoji", R.drawable.baseline_warning_24));
    }
    if (canSelectSender()) {
      items.add(0, createHapticSenderItem(R.id.btn_openSendersMenu, chat.messageSenderId, false, false));
    }
    if (tgx101CanUseAi()) {
      if (items == null) items = new ArrayList<>();
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_tgx101Ai, Lang.getString(R.string.Tgx101Ai), R.drawable.baseline_stars_24));
    }
    // TGx101 (user 2026-11-25 «в подобных меню нужно добавить кнопку перевода», mockup «Перевод в меню отправки» А):
    // «Translate · to English» first — the typed text becomes its translation in the field; held, the row picks another
    // language. While the field still holds that translation the row says «Back to the original»
    String typed = inputView != null && inputView.getText() != null ? inputView.getText().toString().trim() : "";
    if (!typed.isEmpty() && !isEditingMessage()) {
      if (items == null) items = new ArrayList<>();
      if (tgx101SendTranslated != null && tgx101SendTranslated.equals(inputView.getText().toString())) {
        items.add(0, new HapticMenuHelper.MenuItem(R.id.btn_tgx101SendUntranslate, Lang.getString(R.string.Tgx101SendUntranslate), R.drawable.baseline_undo_24));
      } else {
        String lang = tgx101SendTranslateLanguage();
        // (user 2026-12-25, the reference: «Перевести на» and the language under it — short, and it's seen there is more)
        HapticMenuHelper.MenuItem tr = new HapticMenuHelper.MenuItem(R.id.btn_tgx101SendTranslate,
          Lang.getString(R.string.Tgx101TranslateToTitle), R.drawable.baseline_translate_24);
        tr.tgx101Under = Lang.tgx101LanguageName(lang);
        tr.tgx101OnExpand = (menuPopup, menu) -> tgx101PickSendTranslateLanguage(menuPopup, menu, lang);
        items.add(0, tr);
      }
    }
    hideCursorsForInputView();
    return items;
  }

  // TGx101: translating the typed text before sending (see onCreateHapticMenu)
  private @Nullable CharSequence tgx101SendOriginal;
  private @Nullable String tgx101SendTranslated;
  private static final String KEY_TGX101_SEND_TRANSLATE = "tgx101_send_translate_lang";

  /** the last language picked; at first the last one used for translating, or English (Russian for an English UI) */
  private String tgx101SendTranslateLanguage () {
    String saved = Settings.instance().pmc().getString(KEY_TGX101_SEND_TRANSLATE, null);
    if (!StringUtils.isEmpty(saved)) return saved;
    String ui = Lang.locale().getLanguage();
    for (String recent : Settings.instance().getTranslateLanguageRecents()) {
      if (!recent.equals(ui)) return recent;
    }
    return "en".equals(ui) ? "ru" : "en";
  }

  /** the language's own name, «Deutsch», with a capital */
  static String tgx101NativeName (String code) {
    String script = Lang.tgx101ChineseScript(code);
    if (script != null) return script + "中文";
    try {
      java.util.Locale l = new java.util.Locale(code); // forLanguageTag is Android 5+ (lint, Android 4)
      String n = l.getDisplayName(l);
      if (!StringUtils.isEmpty(n) && !n.equalsIgnoreCase(code)) return n.substring(0, 1).toUpperCase(l) + n.substring(1);
    } catch (Throwable ignored) { }
    return Lang.getLanguageName(code, code);
  }

  // TGx101 (user 2026-11-25 «меню выбора странное, нет поиска»; 2026-12-25 «начинает расти окно вниз с языками»): a search,
  // the recent languages, then all — each by its own name with ours beside it; see Tgx101LanguageDrop
  private void tgx101PickSendTranslateLanguage (PopupLayout menuPopup, View menu, String current) {
    Tgx101LanguageDrop.open(this, menuPopup, menu, current, Lang.getSupportedLanguagesForTranslate(), Settings.instance().getTranslateLanguageRecents(), code -> {
      Settings.instance().pmc().putString(KEY_TGX101_SEND_TRANSLATE, code);
      java.util.ArrayList<String> rec = Settings.instance().getTranslateLanguageRecents();
      rec.remove(code);
      rec.add(0, code);
      while (rec.size() > 5) rec.remove(rec.size() - 1);
      Settings.instance().setTranslateLanguageRecents(rec);
      org.thunderdog.challegram.Tgx101Diag.mark("send translate: language " + code);
      UI.post(() -> tgx101TranslateInput(code), 200);
    });
  }

  private boolean tgx101Translating;
  private @Nullable android.animation.ValueAnimator tgx101TranslatePulse;

  /** mockup 2: the text stays and breathes while it is translated, then gives way to the translation in a short fade */
  private void tgx101TranslateInput (String language) {
    if (inputView == null || tgx101Translating) return;
    final CharSequence original = new android.text.SpannableStringBuilder(inputView.getText());
    TdApi.FormattedText text = inputView.getOutputText(false);
    if (Td.isEmpty(text)) return;
    tgx101Translating = true;
    org.thunderdog.challegram.Tgx101Diag.mark("send translate: " + text.text.length() + " chars to " + language);
    final View field = inputView;
    tgx101TranslatePulse = android.animation.ValueAnimator.ofFloat(1f, .4f);
    tgx101TranslatePulse.setDuration((long) (650 / Math.max(.1f, U.getAnimationScale(context))));
    tgx101TranslatePulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);
    tgx101TranslatePulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);
    tgx101TranslatePulse.addUpdateListener(a -> field.setAlpha((float) a.getAnimatedValue()));
    tgx101TranslatePulse.start();
    tdlib.send(new TdApi.TranslateText(text, language, tgx.td.TdConstants.TEXT_FORMAT_NEUTRAL), (result, error) -> runOnUiThreadOptional(() -> {
      tgx101Translating = false;
      if (tgx101TranslatePulse != null) {
        tgx101TranslatePulse.cancel();
        tgx101TranslatePulse = null;
      }
      if (error != null || result == null || inputView == null) {
        field.animate().alpha(1f).setDuration(150).start();
        UI.showToast(R.string.Tgx101TranslateFailed, android.widget.Toast.LENGTH_SHORT);
        org.thunderdog.challegram.Tgx101Diag.mark("send translate failed: " + (error != null ? error.message : "no result"));
        return;
      }
      long out = (long) (110 / Math.max(.1f, U.getAnimationScale(context)));
      field.animate().alpha(0f).setDuration(out).withEndAction(() -> {
        if (inputView == null) return;
        tgx101SendOriginal = original;
        inputView.setInput(TD.toCharSequence(result), true, true);
        tgx101SendTranslated = inputView.getText().toString();
        field.animate().alpha(1f).setDuration(out * 2).start();
        UI.showToast(Lang.getString(R.string.Tgx101SendTranslated, Lang.tgx101LanguageName(language)), android.widget.Toast.LENGTH_SHORT);
      }).start();
    }));
  }

  @Override
  public boolean onHapticMenuItemClick (View view, View parentView, HapticMenuHelper.MenuItem item) {
    final int viewId = view.getId();
    if (viewId == R.id.btn_setMsgSender) {
      if (item.isLocked) {
        context().tooltipManager().builder(messageSenderButton.getButtonView())
          .show(tdlib, Lang.getString(R.string.error_PREMIUM_ACCOUNT_REQUIRED))
          .hideDelayed(2000, TimeUnit.MILLISECONDS);
        return true;
      }
      TdApi.MessageSender sender = item.messageSenderId;
      if (sender != null) {
        setNewMessageSender(sender);
      } else {
        openSetSenderPopup();
      }
    } else if (viewId == R.id.btn_openSendersMenu) {
      openSetSenderPopup();
    } else if (viewId == R.id.btn_tgx101Ai) {
      tgx101ShowAiMenu();
    } else if (viewId == R.id.btn_tgx101SendTranslate) {
      tgx101TranslateInput(tgx101SendTranslateLanguage());
    } else if (viewId == R.id.btn_tgx101SendUntranslate) {
      if (tgx101SendOriginal != null && inputView != null) {
        inputView.setInput(tgx101SendOriginal, true, true);
        org.thunderdog.challegram.Tgx101Diag.mark("send translate: back to the original");
      }
      tgx101SendOriginal = null;
      tgx101SendTranslated = null;
    } else if (viewId == R.id.btn_sendOnceOnline) {
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(new TdApi.MessageSchedulingStateSendWhenOnline());
      send(sendOptions, true);
    } else if (viewId == R.id.btn_sendScheduled) {
      tdlib.ui().pickSchedulingState(this, sendOptions -> {
        send(sendOptions, true);
      }, getChatId(), false, false, null, null);
    } else if (viewId == R.id.btn_sendNoMarkdown) {
      if (isEditingMessage()) {
        saveMessage(false);
      } else {
        pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> send(sendOptions, false));
      }
    } else if (viewId == R.id.btn_sendToast) {
      TdApi.FormattedText newText = inputView.getOutputText(true);
      CharSequence text = TD.toCharSequence(newText);
      showCallbackToast(text);
    } else if (viewId == R.id.btn_sendNoSound) {
      ReplyInfo replyInfo = getCurrentReplyId();
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
        getInputSuggestedPostInfo(replyInfo),
        true
      );
      pickDateOrProceed(sendOptions, (modifiedSendOptions, disableMarkdown) -> {
        send(modifiedSendOptions, true);
      });
    } else if (viewId == R.id.btn_debugLtrEmoji) {
      pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> send(new TdApi.InputMessageText(new TdApi.FormattedText(Text.bidiGenerateTestMessage(), new TdApi.TextEntity[0]), null, false), false, sendOptions, null));
    }
    return true;
  }

  public void pickDateOrProceed (@NonNull TdApi.MessageSendOptions initialSendOptions, TdlibUi.SimpleSendCallback sendCallback) {
    if (initialSendOptions.schedulingState == null && areScheduledOnly()) {
      tdlib().ui().showScheduleOptions(this, getChatId(), false, (modifiedSendOptions, disableMarkdown) -> {
        if (!isDestroyed()) {
          sendCallback.onSendRequested(modifiedSendOptions, disableMarkdown);
        }
      }, null, null);
    } else {
      sendCallback.onSendRequested(initialSendOptions, false);
    }
  }

  @Override
  public boolean allowThemeChanges () {
    return !inWallpaperMode();
  }

  @Override
  public View getViewForApplyingOffsets () {
    return /*pagerContentView != null ? null : */topBar;
  }

  @Override
  protected boolean shouldApplyPlayerMargin () {
    return false; // pagerContentView != null;
  }

  @Override
  protected boolean applyPlayerOffset (float factor, float top) {
    if (super.applyPlayerOffset(factor, top)) {
      if (messagesView != null) {
        messagesView.invalidateDate();
      }
      return true;
    }
    return false;
  }

  private WallpaperView wallpaperView;
  private RecyclerView wallpapersList;

  public WallpaperView wallpaper () {
    return wallpaperView;
  }

  @Override
  public void performComplexPhotoOpen () {
    long headerChatId = getHeaderChatId();
    TdApi.Chat chat = headerChatId == this.chat.id ? this.chat : tdlib.chat(headerChatId);
    if (chat != null && chat.photo != null && !TD.isFileEmpty(chat.photo.small)) {
      MediaViewController.openFromChat(this, chat, headerCell);
    }
  }

  private org.thunderdog.challegram.ui.Tgx101StorageSwitch tgx101StorageSwitch;

  /** TGx101 (approved mockup 8 А, user 2026-10-16): Saved Messages' round «to the storage» button */
  private void tgx101UpdateStorageSwitch () {
    boolean need = contentView != null && chat != null && isSelfChat() && !isInForceTouchMode() && !inPreviewMode()
      && !areScheduledOnly() && getMessageTopicId() == null && previewMode == PREVIEW_MODE_NONE;
    if (need && tgx101StorageSwitch == null) {
      tgx101StorageSwitch = new Tgx101StorageSwitch(context, this, Tgx101StorageSwitch.IN_CHAT, new Tgx101StorageSwitch.Host() {
        @Override
        public int bottomReserved () {
          return bottomWrap != null && bottomWrap.getVisibility() == View.VISIBLE ? Math.max(0, contentView.getHeight() - Math.round(bottomWrap.getTop() + bottomWrap.getTranslationY())) : 0;
        }

        @Override
        public boolean hideForNow () {
          return emojiShown; // as with the keyboard: opened straight from the chat, the emoji panel had the button lying on it
        }

        @Override
        public int usualGap () {
          return Screen.dp(76f); // over the «down» arrow's place
        }

        @Override
        public View passTarget () {
          return messagesView;
        }
      });
      contentView.addView(tgx101StorageSwitch, Tgx101StorageSwitch.params(contentView));
      tgx101StorageSwitch.setVisibility(View.GONE);
    }
    if (tgx101StorageSwitch != null) {
      if (need) tgx101StorageSwitch.updateVisibility();
      else tgx101StorageSwitch.setVisibility(View.GONE);
    }
  }

  public final boolean needTabs () {
    // TGx101 (user 2026-10-21): Saved Messages in one of two looks, chosen in its ⋮ and kept — the usual chat header as in
    // exteraGram / the official app, or Telegram X's own tabs (messages, media…). Fixed for the screen's life
    if (tgx101TabsLook == null) tgx101TabsLook = Settings.instance().tgx101SavedTgxTabs();
    return tgx101TabsLook && isSelfChat() && !isInForceTouchMode() && !inPreviewMode() && !areScheduledOnly();
  }

  private Boolean tgx101TabsLook;

  /** (user 2026-10-21 «выход свайпом из любого избранного должен вести в список чатов всегда»): Saved Messages, in
   *  whatever look or topic and from wherever it was opened, has the chat list right under it */
  private void tgx101BackToChatsFromSaved () {
    if (!isSelfChat() || inPreviewMode() || isInForceTouchMode()) return;
    NavigationController navigation = navigationController();
    if (navigation == null) return;
    org.thunderdog.challegram.navigation.NavigationStack stack = navigation.getStack();
    int at = stack.indexOf(this);
    if (at < 2 || !(stack.get(0) instanceof MainController)) return;
    // (user 2026-10-22 18:38/18:39, video 2026-10-23 10:38) opened from the storage — a folder, a tag, the search — back
    // goes there, then a level up each time: the storage's screens stay under it, only what lies between goes
    int closed = 0;
    for (int i = at - 1; i >= 1; i--) {
      ViewController<?> under = stack.get(i);
      if (under instanceof Tgx101SavedListController || under instanceof Tgx101SavedHomeController) break;
      stack.destroy(i);
      closed++;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("saved: back leads " + (closed == at - 1 ? "to the chats" : "to the storage") + " (" + closed + " screens under it closed)");
  }

  /** the other look of Saved Messages: kept, and the chat opened again in it */
  private void tgx101ToggleSavedLook () {
    boolean tabs = !Settings.instance().tgx101SavedTgxTabs();
    Settings.instance().setTgx101SavedTgxTabs(tabs);
    org.thunderdog.challegram.Tgx101Diag.mark("saved: look → " + (tabs ? "Telegram X tabs" : "chat header"));
    // (user 2026-10-21 «вкладки tgx не включаются»): opening the same chat again only highlights it — a new screen is
    // made directly, the old one goes once it's covered
    TdApi.Chat self = tdlib.chat(tdlib.selfChatId());
    if (self == null) return;
    MessagesController c = new MessagesController(context, tdlib);
    c.setArguments(new MessagesController.Arguments(tdlib, null, self, null, null, null));
    navigateTo(c);
    UI.post(() -> destroyStackItemByIdExcludingLast(R.id.controller_messages), 450);
  }

  public float getPagerScrollOffsetInPixels () {
    return getValue().getMeasuredWidth() * pagerScrollOffset;
  }

  public float getPagerScrollOffset () {
    return pagerScrollOffset;
  }

  public void onKnownMessageCountChanged (long chatId, int knownMessageCount) {
    if (getChatId() == chatId) {
      if (previewMode == PREVIEW_MODE_SEARCH && (previewSearchSender != null || previewSearchFilter != null)) {
        updateSearchSubtitle();
      }
      // TODO other cases?
    }
  }

  private void updateSearchSubtitle () {
    int totalCount = manager != null ? manager.getKnownTotalMessageCount() : -1;

    if (previewSearchFilter != null) {
      if (savedMessagesTag != null) {
        String tag = Lang.getString(R.string.SavedTagSubtitle, savedMessagesTagLabel);
        headerCell.setForcedSubtitle(totalCount > 0 ? tag + " · " + totalCount : tag);
      } else if (Td.isPinnedFilter(previewSearchFilter)) {
        if (totalCount > 0) {
          headerCell.setForcedSubtitle(Lang.pluralBold(R.string.XPinnedMessages, totalCount));
        } else {
          headerCell.setForcedSubtitle(Lang.getString(R.string.PinnedMessages));
        }
      }
      return;
    }

    if (totalCount > 0) {
      if (tdlib.isSelfSender(previewSearchSender)) {
        headerCell.setForcedSubtitle(Lang.pluralBold(R.string.XFoundMessagesFromSelf, totalCount));
      } else {
        headerCell.setForcedSubtitle(Lang.pluralBold(previewSearchSender.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR ? R.string.XFoundMessagesFromUser : R.string.XFoundMessagesFromChat, totalCount, tdlib.senderName(previewSearchSender, true)));
      }
    } else {
      if (tdlib.isSelfSender(previewSearchSender)) {
        headerCell.setForcedSubtitle(Lang.getString(R.string.FoundMessagesFromSelf));
      } else {
        headerCell.setForcedSubtitle(Lang.getStringBold(previewSearchSender.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR ? R.string.FoundMessagesFromUser : R.string.FoundMessagesFromChat, tdlib.senderName(previewSearchSender, true)));
      }
    }
  }

  private void updateMessageThreadSubtitle () {
    if (messageThread == null)
      return;
    if (areScheduled) {
      headerCell.setForcedSubtitle(Lang.lowercase(Lang.getString(R.string.ScheduledMessages)));
    } else {
      headerCell.setForcedSubtitle(messageThread.chatHeaderSubtitle());
    }
  }

  // TGx101 (user 2026-12-07, mockup А: «шапка полностью пустая… оставить название… цифру немножечко выделить»): selecting
  // keeps the chat's header — its photo and name stay, ← turns into ✕, ⋮ into ✎ — and only the line under the name says
  // how many are selected, the number in bold
  private boolean tgx101SelectKeepsChat () {
    return headerCell != null && !inPreviewMode && !isInForceTouchMode() && previewMode == PREVIEW_MODE_NONE;
  }

  @Override
  public boolean disableHeaderTransformation () {
    return inSelectMode() && !inSearchMode() && tgx101SelectKeepsChat();
  }

  @Override
  protected void onSelectedCountChanged (int count) {
    super.onSelectedCountChanged(count);
    if (inSelectMode()) updateForcedSubtitle();
  }

  private void updateForcedSubtitle () {
    if (inSelectMode() && !inSearchMode() && tgx101SelectKeepsChat()) {
      int count = selectedMessageIds != null && pagerScrollPosition == 0 ? selectedMessageIds.size() : getSelectedCount();
      headerCell.setForcedSubtitle(Lang.getStringBold(R.string.Tgx101SelectedX, String.valueOf(Math.max(count, 1))));
      org.thunderdog.challegram.Tgx101Diag.mark("select header: «selected " + count + "» under the name (counter " + getSelectedCount() + ")");
      return;
    }
    if (messageThread != null) {
      updateMessageThreadSubtitle();
    } else if (areScheduled) {
      headerCell.setForcedSubtitle(Lang.lowercase(Lang.getString(isSelfChat() ? R.string.Reminders : R.string.ScheduledMessages)));
    } else if (chat != null && getMessageTopicId() instanceof TdApi.MessageTopicForum) {
      // TGx101: a topic's header — its name over the group's (the group's status replaced it: «Ideas / 3 участника»)
      headerCell.setForcedSubtitle(tdlib.chatTitle(chat));
    } else {
      headerCell.setForcedSubtitle(null);
    }
  }

  @Override
  public boolean supportsBottomInset () {
    return !isInForceTouchMode();
  }

  private @Nullable View tgx101KeyboardFiller;
  private @Nullable View tgx101NavScrim;
  // TGx101 (user 2026-12-13 «внизу поля ввода нужна лёгкая дымка, как в оф. телеге»; frames of the official app the same day:
  // the messages passing under the field are dimmed to about a quarter there, ours went on at full brightness): the
  // messages fade into the wallpaper from the field's middle down to the screen's edge
  private @Nullable View tgx101BottomHaze;
  private static final float TGX101_HAZE_FADE = 28f, TGX101_HAZE_ALPHA = .72f;

  private void tgx101UpdateBottomHaze (int height, int underKeyboard) {
    if (tgx101BottomHaze == null) return;
    // (vivo 2026-12-20 05:40, perfetto of the keyboard opened and closed, h64: the veil's own layer was 1440×1247 with the
    // keyboard up — the part behind the keyboard too — drawn again on every frame of the ride): the part the keyboard
    // covers is left out, the veil stands on the keyboard's top instead. Its top edge stays where it was
    int cut = Math.max(0, Math.min(underKeyboard, height));
    ViewGroup.LayoutParams params = tgx101BottomHaze.getLayoutParams();
    int newHeight = height - cut + Screen.dp(TGX101_HAZE_FADE);
    if (params instanceof ViewGroup.MarginLayoutParams) {
      ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) params;
      if (margins.height != newHeight || margins.bottomMargin != cut) {
        margins.height = newHeight;
        margins.bottomMargin = cut;
        tgx101BottomHaze.setLayoutParams(margins);
      }
    } else {
      Views.setLayoutHeight(tgx101BottomHaze, height + Screen.dp(TGX101_HAZE_FADE));
    }
  }

  /** the field's haze runs on under the system buttons as in the reference; without the field the common fade */
  @Override
  public boolean tgx101NeedNavShade () {
    return !inPreviewMode && (tgx101BottomHaze == null || tgx101BottomHaze.getVisibility() != View.VISIBLE) && (bottomBar == null || bottomBar.getVisibility() != View.VISIBLE);
  }

  private void tgx101UpdateNavScrim () {
    if (tgx101NavScrim == null) return;
    int height = inPreviewMode || Settings.instance().tgx101NavBarColor() == Settings.TGX101_NAVBAR_CLEAR || Settings.isGestureNavigation() ? 0 : extraBottomInsetWithoutIme;
    tgx101NavScrim.setVisibility(height > 0 ? View.VISIBLE : View.GONE);
    if (height > 0) Views.setLayoutHeight(tgx101NavScrim, height);
  }
  private @Nullable org.thunderdog.challegram.component.chat.Tgx101DeleteEffect tgx101DeleteEffect;
  private @Nullable org.thunderdog.challegram.component.chat.Tgx101ListSwap tgx101ListSwap;

  private void tgx101AddListSwap (Context context) {
    tgx101ListSwap = new org.thunderdog.challegram.component.chat.Tgx101ListSwap(context);
    tgx101ListSwap.setBase(() -> tgx101ListBaseY + tgx101PaddingShift);
    tgx101ListSwap.setVisibility(View.INVISIBLE); // laid out (it needs its size), drawn only during a far jump
    tgx101ListSwap.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    contentView.addView(tgx101ListSwap);
  }

  /** TGx101: a far jump in one move, as in the official app (see Tgx101ListSwap); false — jump the old way */
  public boolean tgx101SwapList (Runnable jump, boolean down) {
    if (tgx101ListSwap == null || messagesView == null || !isFocused() || !androidx.core.view.ViewCompat.isAttachedToWindow(messagesView)) return false;
    try {
      return tgx101ListSwap.swap(messagesView, jump, down);
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("list swap: failed " + t.getClass().getSimpleName());
      tgx101ListSwap.finish();
      return false;
    }
  }

  public boolean tgx101IsListSwapping () {
    return tgx101ListSwap != null && tgx101ListSwap.isRunning();
  }

  /**
   * TGx101: a message view about to leave the list turns to pixel dust (user 2026-10-12 «как пыль в оффе, но пиксельная»);
   * called for each message of a deletion while it's still whole ({@code null} — not on screen), then
   * {@link #tgx101LaunchDust()} lets the whole batch go together (2026-10-24)
   */
  /** «Without animation» chosen (user 2026-12-14: for weak phones, as in the original app): no pictures, no glide */
  public static boolean tgx101PlainDelete () {
    return Settings.instance().tgx101DeleteStyle() == Settings.TGX101_DELETE_NONE;
  }

  public void tgx101TakeLeavingMessage (@Nullable View messageView) {
    if (!isFocused() || tgx101PlainDelete()) return;
    // (user 2026-10-24 «просто исчезают даже без аккуратного подъезда»): the rows below glide up even when the messages
    // themselves give no dust (off screen, a weak phone)
    try { tgx101CaptureGapClose(); } catch (Throwable ignored) { }
    if (tgx101DeleteEffect == null) return;
    try { // (4PDA 2026-10-18: crashes on deleting / clearing) the dust is a nicety — it never takes the app down
      TGMessage leaving = messageView != null ? tgx101MessageOf(messageView) : null;
      boolean right = leaving != null && (leaving.isOutgoingBubble() != Lang.rtl());
      TGMessage.tgx101NoSelection = true;
      try {
        tgx101DeleteEffect.take(messageView, messageView != null ? tgx101BubbleOutline(messageView) : null, right);
      } finally {
        TGMessage.tgx101NoSelection = false;
      }
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("delete effect: failed at start " + t.getClass().getSimpleName());
    }
  }

  // the chat on screen, for the early pictures of a deletion asked for anywhere (Tdlib.deleteMessages)
  private static @Nullable java.lang.ref.WeakReference<MessagesController> tgx101Shown;

  /** A deletion was just asked for: the messages of it on screen are photographed now, while still sharp */
  public static void tgx101BeforeDelete (long chatId, long[] messageIds) {
    MessagesController c = tgx101Shown != null ? tgx101Shown.get() : null;
    if (c == null || messageIds == null || messageIds.length == 0) return;
    try {
      c.tgx101TakeEarly(chatId, messageIds);
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("delete effect: early pictures failed " + t.getClass().getSimpleName());
    }
  }

  private void tgx101TakeEarly (long chatId, long[] messageIds) {
    if (!isFocused() || tgx101DeleteEffect == null || messagesView == null || getChatId() != chatId || tgx101PlainDelete()) return;
    int taken = 0;
    java.util.ArrayList<TGMessage> gone = new java.util.ArrayList<>();
    for (int i = 0; i < messagesView.getChildCount(); i++) {
      View child = messagesView.getChildAt(i);
      TGMessage msg = tgx101MessageOf(child);
      if (msg == null) continue;
      int leaving = 0;
      for (long id : messageIds) if (msg.isDescendantOrSelf(id)) leaving++;
      if (leaving == 0) continue;
      if (leaving >= msg.getCombinedMessageCount()) gone.add(msg);
      boolean albumStays = msg.getCombinedMessageCount() > 1 && leaving < msg.getCombinedMessageCount();
      TGMessage.tgx101NoSelection = true;
      try {
        tgx101DeleteEffect.takeEarly(child, albumStays ? null : tgx101BubbleOutline(child), albumStays);
      } finally {
        TGMessage.tgx101NoSelection = false;
      }
      taken++;
    }
    if (taken > 0) org.thunderdog.challegram.Tgx101Diag.mark("delete effect: " + taken + " early picture(s) when asked");
    messagesView.tgx101NoteLeavingDates(gone);
  }

  /** An album about to lose some of its pictures: its old look dissolves over the new one */
  public void tgx101TakeChangingAlbum (View messageView) {
    if (!isFocused() || tgx101PlainDelete()) return;
    // (phone check 2026-12-14: one photo out of an album — the album got shorter and the messages above it jumped down
    // at once, the old look fading over them): they glide to their new places like after a deleted message
    try { tgx101CaptureGapClose(); } catch (Throwable ignored) { }
    if (tgx101DeleteEffect == null) return;
    try {
      tgx101DeleteEffect.takeFade(messageView);
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("delete effect: album snapshot failed " + t.getClass().getSimpleName());
    }
  }

  public void tgx101LaunchDust () {
    if (tgx101PlainDelete()) {
      org.thunderdog.challegram.Tgx101Diag.mark("delete effect: none (without animation)");
    } else if (tgx101DeleteEffect != null) {
      tgx101DeleteEffect.launch();
      if (messagesView != null) messagesView.tgx101FadeLeftDates();
    } else if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      org.thunderdog.challegram.Tgx101Diag.mark("delete effect: skipped (" + (isFocused() ? "no layer" : "chat not focused") + ")");
    }
  }

  private static @Nullable TGMessage tgx101MessageOf (View view) {
    if (view instanceof MessageView) return ((MessageView) view).getMessage();
    if (view instanceof MessageViewGroup) return ((MessageViewGroup) view).getMessage();
    return null;
  }

  /** The bubble's outline in the row view's coordinates — the dust takes exactly the message, not the whole row (selection highlight, empty side) */
  private static @Nullable android.graphics.Path tgx101BubbleOutline (View view) {
    TGMessage msg = tgx101MessageOf(view);
    android.graphics.Path bubble = msg != null ? msg.getBubblePath() : null;
    if (bubble == null) return null;
    android.graphics.Path copy;
    synchronized (bubble) {
      copy = new android.graphics.Path(bubble);
    }
    if (view instanceof MessageViewGroup) {
      View inner = ((MessageViewGroup) view).getMessageView();
      if (inner != null) copy.offset(inner.getLeft(), inner.getTop());
    }
    return copy;
  }

  // TGx101 (user 2026-10-12 «подстраивание сообщений должно быть плавным и бесшовным»): the chat list has no item animator,
  // so the messages around a deleted one jumped into its place. Remember where every row stood before the removal, and
  // after the list has laid out again let each one glide from its old place to the new one (bubble merges included)
  private @Nullable java.util.IdentityHashMap<TGMessage, Integer> tgx101GapTops;
  // the effect says when the chat may close in (the haze a moment after its front sets off, the dissolve at once); with no
  // effect (the field not floating) nothing is waited for
  private long tgx101GapDelay () {
    return tgx101DeleteEffect != null ? tgx101DeleteEffect.tgx101GapDelay() : 0;
  }

  /** The pause before the rows close a deletion's gap (the dust goes first), or 0 when this isn't one of ours */
  public long tgx101GapGlideDelay () {
    return tgx101GapTops != null ? tgx101GapDelay() : 0;
  }

  /** The rows close a gap left by one of our delete animations (not a plain removal) */
  public boolean tgx101GapGlideOurs () {
    return tgx101GapTops != null && tgx101DeleteEffect != null;
  }

  private void tgx101CaptureGapClose () {
    if (tgx101GapTops != null || messagesView == null) return;
    tgx101GapTops = new java.util.IdentityHashMap<>();
    for (int i = 0; i < messagesView.getChildCount(); i++) {
      View child = messagesView.getChildAt(i);
      TGMessage msg = tgx101MessageOf(child);
      if (msg != null) tgx101GapTops.put(msg, Math.round(child.getTop() + child.getTranslationY()));
    }
    messagesView.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        if (messagesView.isLayoutRequested()) return true; // the removal hasn't been laid out yet
        messagesView.getViewTreeObserver().removeOnPreDrawListener(this);
        tgx101ApplyGapClose();
        return true;
      }
    });
  }

  private void tgx101ApplyGapClose () {
    java.util.IdentityHashMap<TGMessage, Integer> tops = tgx101GapTops;
    tgx101GapTops = null;
    if (tops == null || messagesView == null) return;
    int n = messagesView.getChildCount();
    float[] deltas = new float[n];
    boolean[] known = new boolean[n];
    float last = Float.NaN;
    for (int i = 0; i < n; i++) {
      View child = messagesView.getChildAt(i);
      TGMessage msg = tgx101MessageOf(child);
      Integer was = msg != null ? tops.get(msg) : null;
      if (was != null) {
        deltas[i] = was - child.getTop();
        known[i] = true;
        last = deltas[i];
      } else if (!Float.isNaN(last)) {
        deltas[i] = last; // came into view in the freed space — moves with its neighbour
      }
    }
    // (user recording 2026-10-30 09:34 «чёрная подложка бежит следом»): rows that weren't on screen before and now stand
    // in the freed space showed through behind the dust at once — a dark post looked like a backing running after the
    // sweep. They come in once most of the dust has gone
    // (user video 2026-12-14 20:27 «две разные анимации одновременно?»): with the haze / the dissolve the deleted message
    // lies UNDER the list — rows fading in showed it through themselves, a double picture. They come in whole and cover it
    boolean under = tgx101DeleteEffect != null && tgx101DeleteEffect.dustUnderList();
    int faded = 0;
    for (int i = 0; i < n && !under; i++) {
      View child = messagesView.getChildAt(i);
      TGMessage msg = tgx101MessageOf(child);
      if (msg == null || tops.containsKey(msg)) continue;
      child.setAlpha(0f); // hidden through the delay too — the animator sets its first value only when it starts
      android.animation.ObjectAnimator in = android.animation.ObjectAnimator.ofFloat(child, View.ALPHA, 0f, 1f);
      in.setStartDelay(tgx101GapDelay());
      in.setDuration(220);
      in.addUpdateListener(a -> messagesView.invalidate()); // its date fades with it (drawn by the list)
      in.start();
      faded++;
    }
    if (faded > 0) org.thunderdog.challegram.Tgx101Diag.mark("delete effect: " + faded + " row(s) come into the freed space after the dust");
    // rows before the first known one take its shift
    float first = Float.NaN;
    for (int i = 0; i < n; i++) if (known[i]) { first = deltas[i]; break; }
    if (Float.isNaN(first)) return;
    for (int i = 0; i < n && !known[i]; i++) deltas[i] = first;
    // (user 2026-12-04 «после удаления чат подпрыгнул», recording 10:18:47): the rows glided twice — here and by
    // MessagesManager's own move (step 2 of the chat bottom); its glide ran at once, this one woke after the delay and
    // set every row back to its old place for a frame. The manager moves them alone now, with this delay (tgx101GapGlideDelay)
    float farthest = 0f;
    for (int i = 0; i < n; i++) farthest = Math.max(farthest, Math.abs(deltas[i]));
    org.thunderdog.challegram.Tgx101Diag.mark("delete effect: gap closes after " + tgx101GapDelay() + " ms, rows go " + Math.round(farthest) + " px");
  }

  private void tgx101UpdateKeyboardFiller () {
    if (tgx101KeyboardFiller == null) return;
    boolean held = inputView != null && context().tgx101IsKeyboardHeld(inputView);
    int imeHeight = Math.max(0, extraBottomInset - extraBottomInsetWithoutIme);
    // (user video 2026-11-03 18:31 «поле ввода едет за подложкой», 19:17 log: this panel stood at the keyboard's final place
    // from the first frame of every keyboard slide, the field rode up through it): while the keyboard slides by its own
    // animation it covers its place itself — the panel is only for a keyboard that is held and not moving yet
    boolean show = held && imeHeight > 0 && !tgx101ImeRiding;
    if (show) {
      ViewGroup.LayoutParams params = tgx101KeyboardFiller.getLayoutParams();
      if (params.height != imeHeight) {
        params.height = imeHeight;
        tgx101KeyboardFiller.setLayoutParams(params);
      }
      tgx101KeyboardFiller.setBackgroundColor(Theme.fillingColor());
    }
    int visibility = show ? View.VISIBLE : View.GONE;
    if (tgx101KeyboardFiller.getVisibility() != visibility) {
      tgx101KeyboardFiller.setVisibility(visibility);
      if (!show) return;
      // keep checking while it stands: the hold ends on its own (keyboard back or not) without a layout of its own
      tgx101KeyboardFiller.postDelayed(new Runnable() {
        @Override
        public void run () {
          tgx101UpdateKeyboardFiller();
          if (tgx101KeyboardFiller != null && tgx101KeyboardFiller.getVisibility() == View.VISIBLE) tgx101KeyboardFiller.postDelayed(this, 120);
        }
      }, 120);
    }
  }

  @Override
  protected boolean tgx101HoldBottomInset (int newExtraBottomInset) {
    return floatingInput && inputView != null && context().tgx101IsKeyboardHeld(inputView);
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    if (emojiKeyboardFrameLayout != null) {
      emojiKeyboardFrameLayout.setExtraBottomInset(extraBottomInset, extraBottomInsetWithoutIme);
    }
    updateBottomWrapOffset();
    tgx101UpdateNavScrim();
    iterateMediaTabs(c ->
      c.setBottomInset(extraBottomInset, extraBottomInsetWithoutIme)
    );
    Views.setLayoutHeight(bottomBar, Screen.dp(48f) + extraBottomInsetWithoutIme);
    Views.setPaddingBottom(bottomBar, extraBottomInsetWithoutIme);
    checkScrollButtonOffsets();
    updateMessagesViewInset();
    onMessagesFrameChanged();
    if (searchControlsForChannel) {
      Views.setLayoutHeight(searchControlsLayout, Screen.dp(48f) + extraBottomInset);
    }
    Views.setPaddingBottom(searchControlsReveal, extraBottomInset);
    if (searchControlsLayout != null && needSearchControlsTranslate()) {
      searchControlsLayout.setTranslationY((Screen.dp(49f) + extraBottomInset) * (1f - searchControlsFactor));
    }
    updateSearchControlsInset();
    updateCommandKeyboardHeight();
  }

  private void updateSearchControlsInset () {
    if (searchControlsLayout != null) {
      for (int i = 0; i < searchControlsLayout.getChildCount(); i++) {
        View view = searchControlsLayout.getChildAt(i);
        if (view != null && view != searchControlsReveal) {
          Views.setBottomMargin(view, extraBottomInset / 2);
        }
      }
    }
  }

  private void updateMessagesViewInset () {
    // …and with no field too (user 2026-11-08 17:31 «при переходе в канал чат мигнул», journal: a channel's list padding went
    // 64 → 0 → 64 within 6 ms as its bottom bar came) — the floating input's room has its own case without the capsule
    if (floatingInput && bottomWrap != null) {
      // TGx101 (Vivo 0.1.551 diag, share sheet «желе»): this reset the list padding to 0 on every keyboard show / hide,
      // then the floating input put its own padding back — two relayouts of the chat (16–22 ms frames). The floating
      // input owns the padding while it's shown
      updateFloatingListPadding();
      return;
    }
    int inset = bottomWrap != null && bottomWrap.getVisibility() == View.VISIBLE ? 0 : extraBottomInset;
    int appliedInset = Views.getAppliedBottomInset(messagesView);
    if (inset != appliedInset) {
      manager.maintainScrollPositionAndOffset(() -> {
        return Views.applyBottomInset(messagesView, inset);
      });
    }
  }

  @Override
  protected View onCreateView (final Context context) {
    if (!isInForceTouchMode()) {
      UI.setSoftInputMode(UI.getContext(context), Config.DEFAULT_WINDOW_PARAMS);
    }

    contentView = new MessagesLayout(context);
    contentView.setController(this);
    contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    RelativeLayout.LayoutParams params;

    headerCell = new ChatHeaderView(context, tdlib, this);
    headerCell.setPhotoOpenCallback(this);
    switch (previewMode) {
      case PREVIEW_MODE_EVENT_LOG: {
        headerCell.setForcedSubtitle(Lang.lowercase(Lang.getString(R.string.EventLogAllEvents)));
        break;
      }
      case PREVIEW_MODE_SEARCH: {
        if (previewSearchSender != null || previewSearchFilter != null) {
          updateSearchSubtitle();
        } else {
          headerCell.setForcedSubtitle(Lang.getString(R.string.FoundMessagesQuery, previewSearchQuery));
          headerCell.setCallback(this);
        }
        break;
      }
      case PREVIEW_MODE_WALLPAPER_OBJECT: {
        headerDoubleCell = new DoubleHeaderView(context);
        headerDoubleCell.setThemedTextColor(this);
        headerDoubleCell.initWithMargin(Screen.dp(12f), true);
        headerDoubleCell.setTitle(getName());
        if (getArguments().wallpaperObject.document != null) {
          headerDoubleCell.setSubtitle(Strings.buildSize(getArguments().wallpaperObject.document.document.size));
        } else if (getArguments().wallpaperObject.type.getConstructor() == TdApi.BackgroundTypePattern.CONSTRUCTOR) {
          headerDoubleCell.setSubtitle(Lang.getString(R.string.ChatBackgroundTypePattern));
        } else if (getArguments().wallpaperObject.type.getConstructor() == TdApi.BackgroundTypeFill.CONSTRUCTOR) {
          TdApi.BackgroundTypeFill filledWp = (TdApi.BackgroundTypeFill) getArguments().wallpaperObject.type;

          switch (filledWp.fill.getConstructor()) {
            case TdApi.BackgroundFillGradient.CONSTRUCTOR:
              headerDoubleCell.setSubtitle(Lang.getString(R.string.ChatBackgroundTypeGradient));
              break;
            case TdApi.BackgroundFillFreeformGradient.CONSTRUCTOR:
              headerDoubleCell.setSubtitle(Lang.getString(R.string.ChatBackgroundTypeMulticolor));
              break;
            case TdApi.BackgroundFillSolid.CONSTRUCTOR:
              headerDoubleCell.setSubtitle(Lang.getString(R.string.ChatBackgroundTypeSolid));
              break;
            default:
              throw new UnsupportedOperationException(filledWp.fill.toString());
          }
        }
        break;
      }
      default: {
        break;
      }
    }
    headerCell.initWithController(this, true);

    wallpaperView = new WallpaperView(context, manager, tdlib);
    if (previewMode == PREVIEW_MODE_WALLPAPER_OBJECT) {
      wallpaperView.initWithCustomWallpaper(new TGBackground(tdlib, getArguments().wallpaperObject));
    } else {
      wallpaperView.initWithSetupMode(previewMode == PREVIEW_MODE_WALLPAPER);
    }
    wallpaperView.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    addThemeInvalidateListener(wallpaperView);

    // TGx101 (user 2026-10-24/25 «перевести классику на движок плавающего поля»): one engine for both fields — the list runs
    // down under the field and its bottom room follows the field's drawn top every frame (keyboard, growth, reply bar,
    // files, sending all come out of that). Only the look differs: floatingLook = the capsule, otherwise the docked panel
    floatingLook = Settings.instance().useFloatingInput() && previewMode == PREVIEW_MODE_NONE && !isInForceTouchMode();
    floatingInput = previewMode == PREVIEW_MODE_NONE && !isInForceTouchMode();
    // TGx101 (approved mockup «Шапка: вариант В»; test builds only for now — user 2026-10-19): the chat runs on under the
    // header, which dissolves into a veil once the list is scrolled
    tgx101Veil = BuildConfig.TGX101_TEST && org.thunderdog.challegram.navigation.Tgx101Veil.ENABLED && floatingLook && !needTabs();
    if (tgx101Veil) {
      tgx101VeilShift = HeaderView.getSize(true);
      ((FrameLayoutFix.LayoutParams) contentView.getLayoutParams()).topMargin = -tgx101VeilShift;
      contentView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
        @Override
        public void onViewAttachedToWindow (View v) {
          if (v.getParent() instanceof ViewGroup) ((ViewGroup) v.getParent()).setClipToPadding(false); // drawn up under the header
        }

        @Override
        public void onViewDetachedFromWindow (View v) { }
      });
    }
    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    if (floatingInput) {
      params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM); // TGx101: messages scroll under the floating capsule (bottom padding keeps the last one visible)
    } else {
      params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
    }

    MessagesLayoutManager messagesManager;

    messagesManager = new MessagesLayoutManager(context, RecyclerView.VERTICAL, true);
    messagesManager.setManager(manager);

    messagesView = (MessagesRecyclerView) Views.inflate(context(), R.layout.recycler_messages, contentView);
    org.thunderdog.challegram.data.Tgx101Peek.register(messagesView); // TGx101: «Не подглядывай!» redraws the messages' photos
    // TGx101 (user 2026-10-14 «полоса скролла как будто съедает часть экрана, у экстеры такого нет»): no scroll bar in chats
    messagesView.setVerticalScrollBarEnabled(false);
    addThemeInvalidateListener(messagesView);
    messagesView.setId(R.id.msg_list);
    messagesView.setManager(manager);
    messagesView.setController(this);
    messagesView.setHasFixedSize(true);
    messagesView.setLayoutManager(messagesManager);
    messagesView.setLayoutParams(params);
    org.thunderdog.challegram.Tgx101ScrollWatch.attach(messagesView, "messages"); // TGx101: scroll measure (diagnostics builds)
    Views.setScrollBarPosition(messagesView);
    if (tgx101Veil) {
      messagesView.setClipToPadding(false);
      messagesView.setPadding(messagesView.getPaddingLeft(), tgx101VeilShift, messagesView.getPaddingRight(), messagesView.getPaddingBottom());
      messagesView.addOnScrollListener(new RecyclerView.OnScrollListener() {
        @Override
        public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
          // only the finger (and its fling) moves the pinned row — jumps, «↓» and other auto scrolls don't (2026-10-19:
          // the pinned «→» down hid it)
          if (newState == RecyclerView.SCROLL_STATE_DRAGGING) tgx101FingerScroll = true;
          // (user 2026-12-18): the files' list opened over the chat folds back once the chat is dragged
          if (newState == RecyclerView.SCROLL_STATE_DRAGGING && attachedFiles != null && attachedFiles.tgx101IsExpanded()) attachedFiles.tgx101SetExpanded(false, true);
          else if (newState == RecyclerView.SCROLL_STATE_IDLE) tgx101FingerScroll = false;
        }

        @Override
        public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
          if (tgx101FingerScroll) tgx101TrackPinnedHide(dy);
          tgx101UpdateVeil();
        }
      });
    }
    if (Config.HARDWARE_MESSAGES_LIST) {
      Views.setLayerType(messagesView, View.LAYER_TYPE_HARDWARE);
    }

    manager.modifyRecycler(messagesView, messagesManager);

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0);
    params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);

    bottomSpace = new FillingSpace(context);
    bottomSpace.setLayoutParams(params);
    if (!floatingLook) { // TGx101: with the floating capsule the chat shows around and under it
      bottomSpace.setThemedBackground(ColorId.filling, this);
    }

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
    if (floatingLook) {
      params.leftMargin = params.rightMargin = Screen.dp(FLOATING_INPUT_SIDE);
    }

    bottomWrap = new LinearLayout(context) {
      int lastHeight;

      // TGx101 «Плеер в поле ввода»: a swipe up from the field brings the player out
      @Override
      public boolean onInterceptTouchEvent (MotionEvent ev) {
        if (tgx101InputPlayer != null && tgx101InputPlayer.interceptField(ev)) return true;
        return super.onInterceptTouchEvent(ev);
      }

      @Override
      public boolean onTouchEvent (MotionEvent ev) {
        if (tgx101InputPlayer != null && tgx101InputPlayer.onFieldTouch(ev)) return true;
        return super.onTouchEvent(ev);
      }

      @Override
      protected void dispatchDraw (Canvas c) {
        if (!floatingLook) {
          tgx101DrawWell(c, this);
          if (tgx101TopReveal > 0f) {
            // (user 2026-10-24) the classic field growing a line: nothing of it above its drawn top
            int saved = c.save();
            c.clipRect(0, tgx101TopReveal, getWidth(), getHeight());
            super.dispatchDraw(c);
            c.restoreToCount(saved);
            return;
          }
        }
        super.dispatchDraw(c);
      }

      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        // (the classic field's own growth handling went with the one engine — onLayout below reveals both fields' growth)
        updateButtonsY();
      }

      int tgx101LastContent = -1, tgx101LastPad = -1;

      @Override
      protected void onLayout (boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        int content = (b - t) - getPaddingBottom(), pad = getPaddingBottom();
        if (floatingInput && TGX101_CHAT_KEYBOARD_ENGINE && androidx.core.view.ViewCompat.isAttachedToWindow(this) && getVisibility() == View.VISIBLE) {
          // user video 2026-10-08 21:33 «прыгающие стрелка и смайлы»: the glide moved the whole field — on every new line the
          // field with its buttons dropped ~90 px and slid back up. Like stock TGX now: the bottom (and the buttons) stay,
          // the field just grows at the top
          // if (tgx101LastContent > 0 && content != tgx101LastContent && Math.abs(content - tgx101LastContent) < Screen.dp(400f)) {
          //   tgx101GlideGrowth(content - tgx101LastContent);
          // }
          if (tgx101LastPad >= 0 && pad != tgx101LastPad && (!tgx101ImeRiding || (tgx101ImeStarted && tgx101RiseAnim != null)) && extraBottomInset > extraBottomInsetWithoutIme) {
            int tgx101Left = emojiShown ? 0 : tgx101TakeGrowth(pad - tgx101LastPad); // the emoji panel took the room: no glide
            if (tgx101Left != 0 && !tgx101ImeRiding) tgx101GlideIme(tgx101Left); // the keyboard changed size without an animation (suggestion strip)
          }
        }
        // the emoji panel put in the keyboard's place: the content takes over the padding, nothing has grown
        boolean tgx101PanelForKeys = emojiShown && tgx101LastPad >= 0 && pad < tgx101LastPad;
        boolean tgx101Reveal = floatingInput && !tgx101PanelForKeys && tgx101LastContent > 0 && content != tgx101LastContent && Math.abs(content - tgx101LastContent) < Screen.dp(400f) && !tgx101ImeRiding && getVisibility() == View.VISIBLE;
        if (TGX101_MOTION_TRACE && content != tgx101LastContent) {
          org.thunderdog.challegram.Tgx101Diag.mark("field height " + tgx101LastContent + " → " + content + (tgx101Reveal ? ", glides" : ", no glide (floating " + floatingInput + ", riding " + tgx101ImeRiding + ", visible " + (getVisibility() == View.VISIBLE) + ")") + ", pad " + pad);
          tgx101TraceMotion("field height");
        }
        if (tgx101Reveal) {
          tgx101RevealGrowth(content - tgx101LastContent);
        }
        tgx101LastContent = content;
        tgx101LastPad = pad;
        updateButtonsY();
        updateFloatingListPadding();
      }
    };
    bottomWrap.setId(R.id.msg_bottom);
    if (!floatingLook) { bottomWrap.setWillNotDraw(false); addThemeInvalidateListener(bottomWrap); } // TGx101: the well follows the theme
    if (floatingLook) applyFloatingInputShape(bottomWrap, false);
    if (floatingInput) {
      // user 2026-10-07 09:49/10:00 (Xiaomi, 0.1.507): the capsule still covered the last message — it moves without its
      // own layout (keyboard hides, reply bar, the list resized later), so check the room before every frame
      android.view.ViewTreeObserver.OnPreDrawListener paddingCheck = () -> {
        // Never cancel a frame: on Android 11+ the keyboard itself is moved by the app's frames — cancelled frames froze
        // its slide and it popped up at once (adb test 10:54: exteraGram slides, PlumaGram Т didn't)
        long tgx101T0 = BuildConfig.TGX101_DIAG ? System.nanoTime() : 0;
        tgx101PaddingChanged = false;
        updateFloatingListPadding();
        // (user 2026-12-14 «латки убрать, приложение лёгкое, журнал оставить»): the reply bar is kept in step where it moves
        // (updateReplyView, the selection bar's animation); here the diagnostic build only writes down a frame it wasn't
        if (BuildConfig.TGX101_DIAG) tgx101CheckReplyBarInStep();
        tgx101PlaceSelectBar();
        tgx101UpdateKeyboardFiller();
        tgx101GlassFollowMoves();
        tgx101CheckStuckReveal();
        if (BuildConfig.TGX101_DIAG) {
          tgx101FrameWorkNs += System.nanoTime() - tgx101T0;
          if (++tgx101FrameWorkN == 300) {
            org.thunderdog.challegram.Tgx101Diag.mark("chat frame check: " + (tgx101FrameWorkNs / 300 / 1000) + " µs a frame (300 frames)");
            tgx101FrameWorkN = 0;
            tgx101FrameWorkNs = 0;
          }
        }
        return true;
      };
      if (floatingLook && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // the blur under the field follows the list (variant В); not every frame — only when the list moves
        messagesView.addOnScrollListener(new RecyclerView.OnScrollListener() {
          @Override
          public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
            if (bottomWrap != null) bottomWrap.invalidate();
            if (replyBarView != null && replyBarView.getAlpha() > 0f) replyBarView.invalidate(); // its blur follows the list too
            // (vivo video 2026-12-18 22:08 «подложка меняет прозрачность при свайпах»): the files' strip has the same glass —
            // it stayed with the picture of the chat as it was, then jumped to the new one when something else redrew it
            if (attachedFiles != null && attachedFiles.getParent() != null && attachedFiles.getVisibleFactor() > 0f) attachedFiles.getRecyclerView().invalidate();
            if (scrollToBottomButtonWrap != null && scrollToBottomButtonWrap.getAlpha() > 0f && scrollToBottomButton != null) scrollToBottomButton.invalidate(); // and the arrow's
          }
        });
      }
      bottomWrap.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
        @Override
        public void onViewAttachedToWindow (@NonNull View v) {
          v.getViewTreeObserver().addOnPreDrawListener(paddingCheck);
        }

        @Override
        public void onViewDetachedFromWindow (@NonNull View v) {
          v.getViewTreeObserver().removeOnPreDrawListener(paddingCheck);
        }
      });
    }
    bottomWrap.setOrientation(LinearLayout.VERTICAL);
    bottomWrap.setMinimumHeight(Screen.dp(TGX101_FIELD_HEIGHT));
    bottomWrap.setLayoutParams(params);

    if (previewMode == PREVIEW_MODE_NONE && !isInForceTouchMode()) {
      inputView = new InputView(context, tdlib, this) {
        @Override
        protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
          super.onMeasure(widthMeasureSpec, heightMeasureSpec);
          updateButtonsY();
        }

        @Override
        protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
          super.onLayout(changed, left, top, right, bottom);
          updateButtonsY();
        }

        @Override
        public boolean onTouchEvent (MotionEvent event) {
          boolean r = super.onTouchEvent(event);
          inputViewDisabledClickHelper.onTouchEvent(this, event);
          if (emojiKeyboardFrameLayout != null) {
            emojiKeyboardFrameLayout.contentView.textFormattingLayout.onInputViewTouchEvent(event);
          }
          return r;
        }
      };
      inputView.setNoPersonalizedLearning(Settings.instance().needsIncognitoMode(chat));
      inputView.setId(R.id.msg_input);
      inputView.tgx101SetRidesKeyboard();
      inputView.setTextColor(Theme.textAccentColor());
      addThemePaintColorListener(inputView.getPlaceholderPaint(), ColorId.textPlaceholder);
      addThemeTextColorListener(inputView, ColorId.text);
      inputView.setHintTextColor(Theme.textPlaceholderColor());
      addThemeHintTextColorListener(inputView, ColorId.textPlaceholder);
      // TGx101 (user's voice note 2026-10-19 «мигающая полоска в поле ввода слишком тонкая… в хранилище нормальная»): the
      // chat's cursor is the storage's — 2 dp wide, 20 dp tall, in the app's colour
      Tgx101SavedHomeController.cursor(inputView);
      inputView.setLinkTextColor(Theme.textLinkColor());
      addThemeLinkTextColorListener(inputView, ColorId.textLink);
      if (!floatingInput) {
        // TGx101 (approved mockup «Поле ввода — классика», variant Б): the docked panel draws the filling and the well
        inputView.setBackground(null);
      } else {
        inputView.setBackground(null); // otherwise the system EditText background draws its blue underline
      }
      inputView.setHighlightColor(Theme.fillingTextSelectionColor());
      addThemeHighlightColorListener(inputView, ColorId.textSelectionHighlight);
      bindLocaleChanger(inputView.setController(this));
      if (inPreviewMode) {
        inputView.setEnabled(false);
        inputView.setInputPlaceholder(R.string.Message);
      }
      inputView.setSelectionChangeListener(this);
      inputView.setSpanChangeListener(this::onInputSpansChanged);
    }

    if (!inPreviewMode) {
      params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f));
      params.addRule(RelativeLayout.ALIGN_TOP, R.id.msg_bottom);
      if (floatingLook) { // TGx101: it lies behind the capsule; full width it showed as a white strip at the sides
        params.leftMargin = params.rightMargin = Screen.dp(FLOATING_INPUT_SIDE);
      }

      replyBarView = new ReplyBarView(context(), tdlib);
      if (floatingLook) {
        replyBarView.setAlpha(0f); // no reply yet: out of sight behind the see-through capsule (journal 12:56:54 — it began opaque)
        // user 2026-10-08 10:01 «это должно краситься в цвет поля ввода во всех случаях»: the same see-through, blurred filling
        applyFloatingInputShape(replyBarView, true);
      } else {
        ViewSupport.setThemedBackground(replyBarView, ColorId.filling, this);
      }
      replyBarView.setId(R.id.msg_bottomReply);
      replyBarView.setAnimationsDisabled(true);
      replyBarView.initWithCallback(this, this);
      if (floatingLook) replyBarView.tgx101SetTransparent();
      replyBarView.setOnClickListener(this);
      replyBarView.setLayoutParams(params);
      if (floatingLook && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        // TGx101: rounded like the capsule, so its square corners don't show behind it
        replyBarView.setOutlineProvider(new android.view.ViewOutlineProvider() {
          @Override
          public void getOutline (View v, android.graphics.Outline outline) {
            // user 2026-10-07 10:55: one capsule with the input — rounded on top only, the input's top edge goes straight
            float radius = Math.min(Screen.dp(FLOATING_INPUT_RADIUS), v.getHeight() / 2f);
            outline.setRoundRect(0, (int) (-radius * floatingAttachedFactor()), v.getWidth(), (int) (v.getHeight() + radius), radius);
          }
        });
        replyBarView.setClipToOutline(true);
      }
    }

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    params.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    params.addRule(RelativeLayout.ALIGN_TOP, R.id.msg_bottom);
    if (tgx101Veil) params.topMargin = tgx101VeilShift; // below the header, as before

    topBar = new CollapseListView(context);
    topBar.setId(R.id.msg_topBar);
    topBar.setLayoutParams(params);
    if (Settings.instance().useFloatingInput()) topBar.tgx101SetNoShadows(true); // capsules, no full-width shadow lines
    topBar.setTotalHeightChangeListener(listView -> {
      onMessagesFrameChanged();
      if (isFocused()) org.thunderdog.challegram.navigation.RootDrawable.tgx101SidesChanged(context()); // the pinned bar goes on beside the chat
    });

    int liveLocationHeight = Screen.dp(36f);
    liveLocationView = new View(context) {
      @Override
      public boolean onTouchEvent (MotionEvent e) {
        return liveLocation != null && liveLocation.onTouchEvent(e);
      }

      @Override
      protected void onDraw (Canvas c) {
        c.drawRect(0, 0, getMeasuredWidth(), Screen.dp(36f), Paints.fillingPaint(Theme.fillingColor()));
        if (liveLocation != null) {
          liveLocation.draw(c, 0);
        }
      }
    };
    liveLocationView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, liveLocationHeight));
    addThemeInvalidateListener(liveLocationView);

    int actionBarHeight = Screen.dp(36f);
    actionView = new TopBarView(context);
    actionView.setDismissListener(barView ->
      dismissActionBar()
    );
    actionView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, actionBarHeight));
    actionView.addThemeListeners(this);

    tgx101TranslateBar = new org.thunderdog.challegram.component.chat.Tgx101TranslateBarView(context, this);
    tgx101TranslateBar.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(40f)));
    tgx101TranslateBar.setOnBarClickListener(v -> {
      if (tgx101TranslateUndo != null) { // «Hidden — tap to bring it back»
        Runnable undo = tgx101TranslateUndo;
        tgx101TranslateUndo = null;
        undo.run();
        return;
      }
      tgx101ToggleChatTranslation(true);
    });
    tgx101TranslateBar.setOnMoreClickListener(v -> tgx101ShowTranslateBarOptions());

    int requestsViewHeight = Screen.dp(48f);
    requestsView = new JoinRequestsView(context, tdlib);
    requestsView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, requestsViewHeight));
    requestsView.setOnClickListener(v -> ModernActionedLayout.showJoinRequests(this, chat.id, requestsView.getInfo()));
    requestsView.setOnDismissRunnable(() -> tdlib.settings().dismissRequests(chat.id, requestsView.getInfo()));
    tdlib.settings().addJoinRequestsDismissListener(this);
    RippleSupport.setSimpleWhiteBackground(requestsView, this);
    Views.setClickable(requestsView);

    toastAlertView = new CustomTextView(context, tdlib);
    toastAlertItem = new CollapseListView.Item() {
      @Override
      public int getVisualHeight () {
        return toastAlertView.getCurrentHeight(toastAlertView.getMeasuredWidth());
      }

      @Override
      public boolean allowCollapse () {
        return false;
      }

      @Override
      public View getValue () {
        return toastAlertView;
      }
    };
    toastAlertView.setTextSize(15f);
    addThemeTextAccentColorListener(toastAlertView);
    ViewSupport.setThemedBackground(toastAlertView, ColorId.filling, this);
    toastAlertView.setTextColorId(ColorId.text);
    toastAlertView.setPadding(Screen.dp(16f), Screen.dp(8f), Screen.dp(16f), Screen.dp(8f));
    toastAlertView.setHeightChangeListener((v, newHeight) -> topBar.notifyItemHeightChanged(toastAlertItem));

    pinnedMessagesBar = new PinnedMessagesBar(context, true) {
      @Override
      protected void onViewportChanged () {
        super.onViewportChanged();
        topBar.notifyItemHeightChanged(pinnedMessagesItem);
      }
    };
    pinnedMessagesBar.setAnimationsDisabled(true);
    pinnedMessagesBar.initialize(this);
    if (tgx101Veil) {
      // TGx101 (approved mockup «Шапка как одно целое», 1): a row of the header's veil, not a capsule of its own
      pinnedMessagesBar.tgx101SetOnHeader();
      pinnedMessagesBar.setPadding(Screen.dp(6f), 0, Screen.dp(4f), 0);
      addThemeInvalidateListener(pinnedMessagesBar);
    } else if (Settings.instance().tgx101PinnedHeader()) {
      // (user 2026-11-27): the bar in the header's colour, as one piece with it (MagiX → Messages and menus); the player's
      // bar keeps its own colours
      pinnedMessagesBar.tgx101SetHeaderColored();
      pinnedMessagesBar.setPadding(Screen.dp(6f), 0, Screen.dp(4f), 0);
      addThemeInvalidateListener(pinnedMessagesBar);
    } else if (Settings.instance().useFloatingInput()) {
      tgx101FloatPinnedBar(pinnedMessagesBar);
      pinnedMessagesBar.tgx101SetCompact(); // one line + the list button, in the capsule too (all builds since 2026-10-19)
    } else {
      // (user 2026-10-23 «в классике нужна кнопка открытия всех закрепов, а не стрелка»): the full-width bar keeps its look,
      // with the list button
      pinnedMessagesBar.tgx101SetCompact();
    }
    pinnedMessagesBar.setMessageListener(new PinnedMessagesBar.MessageListener() {
      @Override
      public void onMessageClick (PinnedMessagesBar view, TdApi.Message message, TdApi.InputTextQuote quote) {
        highlightMessage(new MessageId(message.chatId, message.id));
        // (user 2026-11-27): the pinned message's date shows at the top for a moment, once the chat has got there
        if (messagesView != null) messagesView.postDelayed(() -> { if (messagesView != null && !isDestroyed()) messagesView.tgx101FlashDate(); }, 350);
      }

      @Override
      public void onDismissRequest (PinnedMessagesBar view) {
        dismissPinnedMessage();
      }

      @Override
      public void onShowAllRequest (PinnedMessagesBar view) {
        MessagesController c = new MessagesController(context, tdlib);
        c.setArguments(new Arguments(tdlib, null, chat, null, getMessageTopicId() instanceof TdApi.MessageTopicForum ? getMessageTopicId() : null, new TdApi.SearchMessagesFilterPinned())); // TGx101: the topic's own
        navigateTo(c);
      }
    });
    pinnedMessagesItem = new CollapseListView.Item() {
      @Override
      public int getVisualHeight () {
        return pinnedMessagesBar.getTotalHeight();
      }

      @Override
      public View getValue () {
        return pinnedMessagesBar;
      }

      @Override
      public void onCompletelyHidden () {
        pinnedMessagesBar.collapse(false);
      }
    };

    // TGx101: the voice chat bar (step 1 of group calls) — «Voice chat · N participants · Join», as in the official app
    tgx101VoiceBar = new org.thunderdog.challegram.component.chat.Tgx101VoiceChatBar(context, tdlib, new org.thunderdog.challegram.component.chat.Tgx101VoiceChatBar.Callback() {
      @Override
      public void onVoiceChatBarClick (long chatId, int groupCallId) {
        org.thunderdog.challegram.voip.Tgx101GroupCall current = org.thunderdog.challegram.voip.Tgx101GroupCall.current();
        if (current != null && current.chatId == chatId && current.groupCallId == groupCallId) {
          Tgx101GroupCallController.open(context());
        } else {
          Tgx101GroupCallController.join(MessagesController.this, chatId, groupCallId, null);
        }
      }

      @Override
      public void onVoiceChatBarVisibilityChanged (boolean visible) {
        if (topBar != null && tgx101VoiceItem != null) topBar.setItemVisible(tgx101VoiceItem, visible, isFocused());
      }
    });
    tgx101VoiceBar.setOnHeader(tgx101Veil); // TGx101 (mockup «Шапка как одно целое», 1): a row of the header's veil
    tgx101VoiceBar.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(tgx101VoiceBar.heightDp())));
    addThemeInvalidateListener(tgx101VoiceBar);
    tgx101VoiceItem = new CollapseListView.ViewItem(tgx101VoiceBar, Screen.dp(tgx101VoiceBar.heightDp()));

    // TGx101 (approved mockup «Группы с темами», Б): «Topics | Feed» over a group's one feed
    tgx101TopicsSwitch = new org.thunderdog.challegram.component.chat.Tgx101TopicsSwitch(context, true);
    tgx101TopicsSwitch.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(org.thunderdog.challegram.component.chat.Tgx101TopicsSwitch.HEIGHT)));
    tgx101TopicsSwitch.setListener(toFeed -> {
      if (!toFeed && chat != null) Tgx101TopicsController.switchToTopics(this, chat);
    });
    addThemeInvalidateListener(tgx101TopicsSwitch);
    tgx101TopicsItem = new CollapseListView.ViewItem(tgx101TopicsSwitch, Screen.dp(org.thunderdog.challegram.component.chat.Tgx101TopicsSwitch.HEIGHT));

    topBar.initWithList(new CollapseListView.Item[] {
      tgx101TopicsItem,
      tgx101VoiceItem,
      pinnedMessagesItem,
      requestsItem = new CollapseListView.ViewItem(requestsView, requestsViewHeight),
      liveLocationItem = new CollapseListView.ViewItem(liveLocationView, liveLocationHeight),
      actionItem = new CollapseListView.ViewItem(actionView, actionBarHeight),
      tgx101TranslateItem = new CollapseListView.ViewItem(tgx101TranslateBar, Screen.dp(40f)),
      toastAlertItem
    }, this);

    // Mention button

    params = new RelativeLayout.LayoutParams(Screen.dp(118f), Screen.dp(74f));
    params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);

    mentionButtonWrap = new FrameLayoutFix(context);
    mentionButtonWrap.setLayoutParams(params);
    setMentionButtonFactor(0f);

    final int padding = Screen.dp(4);
    FrameLayoutFix.LayoutParams fparams = FrameLayoutFix.newParams(Screen.dp(24f) * 2 + padding * 2, Screen.dp(24f) * 2 + padding * 2, Gravity.RIGHT | Gravity.BOTTOM);
    params.rightMargin = params.bottomMargin = Screen.dp(16f) - padding;

    mentionButton = new CircleButton(context);
    mentionButton.setId(R.id.btn_mention);
    mentionButton.setOnClickListener(this);
    mentionButton.setOnLongClickListener(v -> {
      long chatId = getChatId();
      if (chatId != 0 && !isDestroyed()) {
        tdlib.send(tgx101InForumTopic() ? new TdApi.ReadAllForumTopicMentions(chatId, ((TdApi.MessageTopicForum) getMessageTopicId()).forumTopicId) : new TdApi.ReadAllChatMentions(chatId), tdlib.typedOkHandler());
        return true;
      }
      return false;
    });
    addThemeInvalidateListener(mentionButton);
    mentionButton.init(R.drawable.baseline_alternate_email_24, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
    mentionButton.setLayoutParams(fparams);
    mentionButtonWrap.addView(mentionButton);

    int buttonPadding = Screen.dp(24f);
    fparams = FrameLayoutFix.newParams(buttonPadding + fparams.width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.BOTTOM);
    fparams.bottomMargin = Screen.dp(24f) * 2 - Screen.dp(28f) / 2;

    mentionCountView = new CounterBadgeView(context);
    mentionCountView.setLayoutParams(fparams);
    mentionCountView.setPadding(buttonPadding, 0, 0, 0);
    addThemeInvalidateListener(mentionCountView);
    mentionButtonWrap.addView(mentionCountView);
    mentionButton.setTag(mentionCountView);

    // Scroll button

    params = new RelativeLayout.LayoutParams(Screen.dp(118f + 190f), Screen.dp(74f)); // TGx101: room for «✨ What I missed» left of the arrow
    params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);

    scrollToBottomButtonWrap = new FrameLayoutFix(context);
    scrollToBottomButtonWrap.setLayoutParams(params);
    scrollToBottomButtonWrap.setAlpha(0f);
    if (isInForceTouchMode()) {
      scrollToBottomButtonWrap.setTranslationY(-Screen.dp(16f) + Screen.dp(4f));
    }

    fparams = FrameLayoutFix.newParams(Screen.dp(24f) * 2 + padding * 2, Screen.dp(24f) * 2 + padding * 2, Gravity.RIGHT | Gravity.BOTTOM);
    params.rightMargin = params.bottomMargin = Screen.dp(16f) - padding;

    scrollToBottomButton = new CircleButton(context());
    scrollToBottomButton.setId(R.id.btn_scroll);
    scrollToBottomButton.setOnClickListener(this);
    scrollToBottomButton.setOnLongClickListener(v -> {
      manager.scrollToStart(true);
      return true;
    });
    addThemeInvalidateListener(scrollToBottomButton);
    scrollToBottomButton.init(R.drawable.baseline_arrow_downward_24, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
    scrollToBottomButton.tgx101SetChevrons(0f);
    if (floatingLook) {
      applyFloatingCircleShape(scrollToBottomButton, 48f);
    }
    scrollToBottomButton.setLayoutParams(fparams);
    scrollToBottomButtonWrap.addView(scrollToBottomButton);

    fparams = FrameLayoutFix.newParams(buttonPadding + fparams.width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.BOTTOM);
    fparams.bottomMargin = Screen.dp(24f) * 2 - Screen.dp(28f) / 2;

    unreadCountView = new CounterBadgeView(context);
    unreadCountView.setPadding(buttonPadding, 0, 0, 0);
    unreadCountView.setLayoutParams(fparams);
    addThemeInvalidateListener(unreadCountView);
    scrollToBottomButtonWrap.addView(unreadCountView);
    scrollToBottomButton.setTag(unreadCountView);
    // (user 2026-12-04 «кнопка темнеет») after the tag: the no-press refresh runs the button's raise animator, which lifts the
    // tagged badge with it — set before the tag it lifted the button alone and the badge went under it, cut (11:20 screenshot)
    scrollToBottomButton.tgx101SetNoPress(true);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      unreadCountView.setTranslationZ(scrollToBottomButton.getTranslationZ());
    }

    // TGx101 (user 2026-10-21, mockup «ИИ/Кратко-и-Пропущенное» 2а): «✨ What I missed» left of the arrow when much is unread
    tgx101MissedPill = new android.widget.TextView(context);
    tgx101MissedPill.setText("✨ " + Lang.getString(R.string.Tgx101AiMissed));
    tgx101MissedPill.setTextColor(0xffffffff);
    tgx101MissedPill.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    tgx101MissedPill.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 13f);
    tgx101MissedPill.setGravity(Gravity.CENTER);
    tgx101MissedPill.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
    android.graphics.drawable.GradientDrawable pillBg = new android.graphics.drawable.GradientDrawable();
    pillBg.setCornerRadius(Screen.dp(17f));
    pillBg.setColor(Theme.getColor(ColorId.textLink));
    tgx101MissedPill.setBackground(pillBg);
    Views.setClickable(tgx101MissedPill);
    tgx101MissedPill.setOnClickListener(v -> {
      TdApi.Chat c = getChat();
      if (c != null) Tgx101AiMissed.open(this, c);
    });
    FrameLayoutFix.LayoutParams pillParams = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(34f), Gravity.RIGHT | Gravity.BOTTOM);
    pillParams.rightMargin = Screen.dp(24f) * 2 + padding * 2 + Screen.dp(6f);
    pillParams.bottomMargin = padding + Screen.dp(7f);
    tgx101MissedPill.setLayoutParams(pillParams);
    tgx101MissedPill.setVisibility(View.GONE);
    scrollToBottomButtonWrap.addView(tgx101MissedPill);

    // Reaction button

    params = new RelativeLayout.LayoutParams(Screen.dp(118f), Screen.dp(74f));
    params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);

    reactionsButtonWrap = new FrameLayoutFix(context);
    reactionsButtonWrap.setLayoutParams(params);

    fparams = FrameLayoutFix.newParams(Screen.dp(24f) * 2 + padding * 2, Screen.dp(24f) * 2 + padding * 2, Gravity.RIGHT | Gravity.BOTTOM);
    params.rightMargin = params.bottomMargin = Screen.dp(16f) - padding;

    reactionsButton = new CircleButton(context(), tdlib);
    reactionsButton.setId(R.id.btn_reaction);
    reactionsButton.setOnClickListener(this);
    addThemeInvalidateListener(reactionsButton);
    reactionsButton.init(R.drawable.baseline_favorite_20, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
    reactionsButton.setLayoutParams(fparams);
    reactionsButton.setOnClickListener(this);
    reactionsButton.setOnLongClickListener(v -> {
      long chatId = getChatId();
      if (chatId != 0 && !isDestroyed()) {
        tdlib.send(tgx101InForumTopic() ? new TdApi.ReadAllForumTopicReactions(chatId, ((TdApi.MessageTopicForum) getMessageTopicId()).forumTopicId) : new TdApi.ReadAllChatReactions(chatId), tdlib.typedOkHandler());
        return true;
      }
      return false;
    });

    fparams = FrameLayoutFix.newParams(buttonPadding + fparams.width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.BOTTOM);
    fparams.bottomMargin = Screen.dp(24f) * 2 - Screen.dp(28f) / 2;

    reactionsCountView = new CounterBadgeView(context);
    reactionsCountView.setLayoutParams(fparams);
    reactionsCountView.setPadding(buttonPadding, 0, 0, 0);
    addThemeInvalidateListener(reactionsCountView);
    reactionsButton.setTag(reactionsCountView);
    reactionsButtonWrap.addView(reactionsButton);
    reactionsButtonWrap.addView(reactionsCountView);

    setReactionButtonFactor(0f);

    goToNextFoundMessageButtonBadge = new CircleCounterBadgeView(this, R.id.btn_search_next, this, null);
    goToNextFoundMessageButtonBadge.init(R.drawable.baseline_keyboard_arrow_up_24, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
    goToNextFoundMessageButtonBadge.setTranslationX(CircleCounterBadgeView.BUTTON_WRAPPER_WIDTH);
    goToNextFoundMessageButtonBadge.setTranslationY(Screen.dp(16 - 74));
    goToNextFoundMessageButtonBadge.setEnabled(false, false);

    goToPrevFoundMessageButtonBadge = new CircleCounterBadgeView(this, R.id.btn_search_prev, this, null);
    goToPrevFoundMessageButtonBadge.init(R.drawable.baseline_keyboard_arrow_down_24, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
    goToPrevFoundMessageButtonBadge.setTranslationX(CircleCounterBadgeView.BUTTON_WRAPPER_WIDTH);
    goToPrevFoundMessageButtonBadge.setEnabled(false, false);
    searchNavigationButtonVisibleAnimator.setValue(false, false);

    searchByUserViewWrapper = new ChatSearchMembersView(context, this);
    searchByUserViewWrapper.setVisibility(View.GONE);
    searchByUserViewWrapper.setDelegate(new ChatSearchMembersView.Delegate() {
      @Override
      public void onSetMessageSender (@Nullable TdApi.MessageSender sender) {
        onSetSearchMessagesSenderId(sender);
        showSearchByUserView(false, true);
        searchChatMessages(getLastMessageSearchQuery());
      }

      @Override
      public void onClose () {
        showSearchByUserView(false, true);
      }
    });

    // Shadow & bottom controls

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(1f));
    params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
    bottomShadowView = SeparatorView.simpleSeparator(context, params, false);
    bottomShadowView.setAlignBottom();
    addThemeInvalidateListener(bottomShadowView);
    bottomShadowView.setId(R.id.msg_bottomShadow);
    if (floatingInput) {
      bottomShadowView.setVisibility(View.GONE); // the capsule has its own shadow
    } else {
      bottomShadowView.setVisibility(View.GONE); // TGx101 (variants А/Б): a hairline on the panel instead of the shadow
    }

    params = new RelativeLayout.LayoutParams(Screen.dp(55f), Screen.dp(49f));
    params.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    if (Lang.rtl()) {
      params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    } else {
      params.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
    }
    if (floatingLook) {
      params.leftMargin = params.rightMargin = Screen.dp(FLOATING_INPUT_SIDE);
    }

    emojiButton = new ImageView(context);
    emojiButton.setId(R.id.msg_emoji);
    emojiButton.setScaleType(ImageView.ScaleType.CENTER);
    emojiButton.setImageResource(EmojiLayout.getTargetIcon(true));
    emojiButton.setColorFilter(Theme.iconColor());
    addThemeFilterListener(emojiButton, ColorId.icon);
    emojiButton.setOnClickListener(this);
    emojiButton.setLayoutParams(params);

    // TGx101 (user 2026-12-09 «где у нас кнопка арена в поле?»): the bot's menu button at the field's left edge
    tgx101MenuPill = new org.thunderdog.challegram.component.chat.Tgx101BotMenuPill(context);
    {
      RelativeLayout.LayoutParams mp = new RelativeLayout.LayoutParams(Screen.dp(230f), Screen.dp(49f));
      mp.addRule(RelativeLayout.ALIGN_PARENT_TOP);
      mp.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
      mp.leftMargin = (floatingLook ? Screen.dp(FLOATING_INPUT_SIDE) : 0) + Screen.dp(6f);
      tgx101MenuPill.setLayoutParams(mp);
    }
    tgx101MenuPill.setVisibility(View.GONE);
    tgx101MenuPill.setOnFoldChanged(this::tgx101UpdateInputStart);
    Tgx101MiniApps.addListener(tgx101MiniAppsChanged);
    tgx101MenuPill.setOnClickListener(v -> {
      TdApi.BotMenuButton b = tgx101MenuButton();
      if (b != null && chat != null) {
        v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
        // TGx101 (user 2026-12-10 «через кнопку у поля ввода не получилось зайти, а с кнопки под пузырём открылось»):
        // the bot may have moved its mini app to a new address while our copy of its info is old — ask TDLib
        // first (it reloads the bot's info from the server once its copy is a minute old) and open the fresh url
        final long chatId = chat.id, botUserId = TD.getUserId(chat);
        final String cachedUrl = b.url;
        tdlib.send(new TdApi.GetUserFullInfo(botUserId), (full, error) -> UI.post(() -> {
          if (isDestroyed()) return;
          TdApi.BotMenuButton fresh = full != null && full.botInfo != null ? full.botInfo.menuButton : null;
          String url = fresh != null && !StringUtils.isEmpty(fresh.url) ? fresh.url : cachedUrl;
          Tgx101WebAppController.openInChat(this, chatId, botUserId, url);
          tgx101UpdateInputStart(); // the pill's label may have changed too
        }));
      }
    });

    // TGx101 (user 2026-12-07): MagiX «the clip on the left» — the clip stands in the smiley's place, the smiley in the clip's
    tgx101LeftClip = new ImageView(context);
    tgx101LeftClip.setScaleType(ImageView.ScaleType.CENTER);
    tgx101LeftClip.setImageResource(R.drawable.deproko_baseline_attach_26);
    tgx101LeftClip.setColorFilter(Theme.iconColor());
    addThemeFilterListener(tgx101LeftClip, ColorId.icon);
    tgx101LeftClip.setContentDescription(Lang.getString(R.string.Tgx101SavedAttach));
    tgx101LeftClip.setOnClickListener(v -> onClick(mediaButton));
    // a copy by hand: RelativeLayout.LayoutParams(RelativeLayout.LayoutParams) is API 19 — Android 4.1–4.3 would crash here
    RelativeLayout.LayoutParams clipParams = new RelativeLayout.LayoutParams(params.width, params.height);
    clipParams.setMargins(params.leftMargin, params.topMargin, params.rightMargin, params.bottomMargin);
    int[] clipRules = params.getRules();
    for (int rule = 0; rule < clipRules.length; rule++) {
      if (clipRules[rule] != 0) clipParams.addRule(rule, clipRules[rule]);
    }
    tgx101LeftClip.setLayoutParams(clipParams);
    tgx101LeftClip.setVisibility(View.GONE);

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(49f));
    params.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    if (Lang.rtl()) {
      params.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
    } else {
      params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    }
    if (floatingLook) {
      params.leftMargin = params.rightMargin = Screen.dp(FLOATING_INPUT_SIDE);
    }

    attachButtons = new AttachLinearLayout(context) {
      // TGx101 (user 2026-12-19 «скрепка спряталась, нажимаю на пустое место, где она была, — срабатывает»): the clip and
      // its neighbours only fade and shrink while typing, they stay in place — a touch on a faded one is not taken
      @Override
      public boolean dispatchTouchEvent (MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
          for (int i = getChildCount() - 1; i >= 0; i--) {
            View child = getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || e.getX() < child.getLeft() || e.getX() >= child.getRight()) continue;
            if (child != recordButton && child.getAlpha() * getAlpha() < .5f) {
              org.thunderdog.challegram.Tgx101Diag.mark("input: a touch on a hidden button beside the field — not taken");
              return false;
            }
            break;
          }
        }
        return super.dispatchTouchEvent(e);
      }

      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (inputView != null && getMeasuredWidth() > 0) {
          inputView.checkPlaceholderWidth();
        }
        if (messageSenderButton != null) {
          messageSenderButton.checkPosition();
        }
      }
    };
    attachButtons.setOrientation(LinearLayout.HORIZONTAL);
    attachButtons.setLayoutParams(params);

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(49f));
    params.addRule(RelativeLayout.ALIGN_PARENT_TOP);

    messageSenderButton = new MessageSenderButton(context, this) {
      @Override
      public void setVisibility (int visibility) {
        super.setVisibility(tgx101InputVisibility(this, visibility));
        tgx101CheckInputCollapse();
      }
    };
    messageSenderButton.setLayoutParams(params);
    messageSenderButton.setDelegate(new MessageSenderButton.Delegate() {
      @Override
      public void onClick () {
        openSetSenderPopup();
      }
    });
    messageSenderButton.setOnLongClickListener(v -> {
      if (canSelectSender()) {
        getChatAvailableMessagesSenders(() -> sendAsMenu.openMenu(messageSenderButton.getButtonView()));
      }
      return true;
    });

    final float ATTACH_BUTTONS_WIDTH = 47f;

    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(49f));

    mediaButton = new CameraAccessImageView(context, this);
    mediaButton.setId(R.id.msg_attach);
    mediaButton.setScaleType(ImageView.ScaleType.CENTER);
    mediaButton.setImageResource(R.drawable.deproko_baseline_attach_26);
    mediaButton.setColorFilter(Theme.iconColor());
    addThemeFilterListener(mediaButton, ColorId.icon);
    mediaButton.setOnClickListener(this);
    mediaButton.setLayoutParams(lp);


    lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(49f));
    cameraButton = new CameraAccessImageView(context, this) {
      @Override
      public void setVisibility (int visibility) {
        super.setVisibility(tgx101InputVisibility(this, visibility));
        tgx101CheckInputCollapse();
      }

      // TGx101 (user's video 2026-10-12 20:12: «Отложенные» and «Команды бота» stuck in ⋯ of every chat): while the
      // buttons are folded into ⋯ they are GONE on screen, so «hide» compared with GONE and did nothing — the
      // wanted state stayed «visible» from the previous chat. Visible / not is what this chat wants
      @Override
      public boolean setVisible (boolean visible) {
        if (tgx101WantedVisible(this) != visible) {
          setVisibility(visible ? VISIBLE : INVISIBLE);
          return true;
        }
        return false;
      }

      @Override
      public boolean isVisible () {
        return tgx101WantedVisible(this);
      }
    };
    cameraButton.setId(R.id.btn_camera);
    cameraButton.setScaleType(ImageView.ScaleType.CENTER);
    cameraButton.setImageResource(R.drawable.deproko_baseline_camera_26);
    cameraButton.setColorFilter(Theme.iconColor());
    addThemeFilterListener(cameraButton, ColorId.icon);
    cameraButton.setOnClickListener(this);
    cameraButton.setLayoutParams(lp);

    if (!areScheduled /*&& isSelfChat()*/) {
      lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(49f));
      scheduleButton = new CameraAccessImageView(context, this) {
        @Override
        public void setVisibility (int visibility) {
          super.setVisibility(tgx101InputVisibility(this, visibility));
          tgx101CheckInputCollapse();
        }
        // TGx101 (test 2026-10-15: «⋯» with «Scheduled» in a chat with none): the same as the command button below —
        // folded into ⋯ it's GONE on screen, so «hide» compared with GONE and kept wanting to be visible
        @Override
        public boolean setVisible (boolean visible) {
          if (tgx101WantedVisible(this) != visible) {
            setVisibility(visible ? VISIBLE : INVISIBLE);
            // (user 2026-12-03 22:28 recording «после отправки — мигание»): the first scheduled message put the icon
            // into the field in one frame, right as the time menu faded — it comes in softly now
            animate().cancel();
            if (visible && isShown()) {
              setAlpha(0f);
              setScaleX(.6f);
              setScaleY(.6f);
              animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(org.thunderdog.challegram.widget.PopupLayout.TGX101_IN_CURVE).start();
            } else {
              setAlpha(1f);
              setScaleX(1f);
              setScaleY(1f);
            }
            return true;
          }
          return false;
        }

        @Override
        public boolean isVisible () {
          return tgx101WantedVisible(this);
        }
      };
      scheduleButton.setId(R.id.btn_viewScheduled);
      scheduleButton.setScaleType(ImageView.ScaleType.CENTER);
      scheduleButton.setImageResource(R.drawable.baseline_date_range_24);
      scheduleButton.setColorFilter(Theme.iconColor());
      addThemeFilterListener(scheduleButton, ColorId.icon);
      scheduleButton.setOnClickListener(this);
      scheduleButton.setLayoutParams(lp);
      scheduleButton.setVisibility(View.INVISIBLE); // shown when the chat turns out to have scheduled messages
    }

    lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(49f));

    commandButton = new InvisibleImageView(context) {
      @Override
      public void setVisibility (int visibility) {
        super.setVisibility(tgx101InputVisibility(this, visibility));
        tgx101CheckInputCollapse();
      }

      // TGx101 (user's video 2026-10-12 20:12: «Отложенные» and «Команды бота» stuck in ⋯ of every chat): while the
      // buttons are folded into ⋯ they are GONE on screen, so «hide» compared with GONE and did nothing — the
      // wanted state stayed «visible» from the previous chat. Visible / not is what this chat wants
      @Override
      public boolean setVisible (boolean visible) {
        if (tgx101WantedVisible(this) != visible) {
          setVisibility(visible ? VISIBLE : INVISIBLE);
          return true;
        }
        return false;
      }

      @Override
      public boolean isVisible () {
        return tgx101WantedVisible(this);
      }
    };
    commandButton.setId(R.id.msg_command);
    commandButton.setColorFilter(Theme.iconColor());
    addThemeFilterListener(commandButton, ColorId.icon);
    commandButton.setScaleType(ImageView.ScaleType.CENTER);
    commandButton.setOnClickListener(this);
    commandButton.setVisibility(View.INVISIBLE);
    commandButton.setLayoutParams(lp);
    Views.setClickable(commandButton);
    updateCommandButton(0);

    if (Config.NEED_SILENT_BROADCAST) {
      lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(49f));

      silentButton = new SilentButton(context) {
        @Override
        public void setVisibility (int visibility) {
          super.setVisibility(tgx101InputVisibility(this, visibility));
          tgx101CheckInputCollapse();
        }

        @Override
        public boolean setVisible (boolean visible) {
          if (tgx101WantedVisible(this) != visible) { // the same ⋯ fix as for the other buttons
            setVisibility(visible ? VISIBLE : INVISIBLE);
            return true;
          }
          return false;
        }
      };
      silentButton.setId(R.id.btn_silent);
      silentButton.setOnClickListener(this);
      silentButton.setLayoutParams(lp);
      addThemeInvalidateListener(silentButton);
      updateSilentButton(false);
    }

    lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(49f));
    lp.rightMargin = Screen.dp(2f);

    recordButton = new VoiceVideoButtonView(context);
    recordButton.setPadding(0, 0, Screen.dp(2f), 0);
    recordButton.setHasTouchControls(true);
    recordButton.setTgx101Square(!floatingLook && Settings.instance().tgx101InputWell());
    addThemeInvalidateListener(recordButton);
    recordButton.setLayoutParams(lp);
    recordButton.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> tgx101UpdateMicExclusion());
    // the keyboard moves the bar by a layout, or by an animation — that one ends in tgx101ApplyFieldShift (no 450 ms retry)
    contentView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> tgx101UpdateMicExclusion());

    attachButtons.addView(commandButton);
    if (silentButton != null) {
      attachButtons.addView(silentButton);
    }
    if (scheduleButton != null) {
      attachButtons.addView(scheduleButton);
    }
    if (cameraButton != null && !Settings.instance().isCameraInAttach()) { // TGx101: the camera can live in the attach menu instead
      attachButtons.addView(cameraButton);
    }
    tgx101InputMore = new ImageView(context);
    tgx101InputMore.setId(R.id.btn_tgx101InputMore);
    tgx101InputMore.setScaleType(ImageView.ScaleType.CENTER);
    tgx101InputMore.setImageResource(R.drawable.baseline_more_horiz_24);
    tgx101InputMore.setColorFilter(Theme.iconColor());
    addThemeFilterListener(tgx101InputMore, ColorId.icon);
    tgx101InputMore.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(49f)));
    tgx101InputMore.setVisibility(View.GONE);
    Views.setClickable(tgx101InputMore);
    tgx101InputMore.setBackgroundResource(R.drawable.bg_btn_header);
    tgx101InputMoreMenu = new HapticMenuHelper(view -> tgx101InputMoreItems(), (view, parentView, item) -> tgx101OnInputMoreItem(item.id), getThemeListeners(), null);
    tgx101InputMore.setOnClickListener(v -> {
      org.thunderdog.challegram.Tgx101Diag.mark("input ⋯: menu opened");
      tgx101InputMoreMenu.openMenu(v);
    });
    attachButtons.addView(tgx101InputMore);
    attachButtons.addView(mediaButton);
    attachButtons.addView(recordButton);
    // what each button wants right now (its own code keeps setting it; while collapsed it's GONE on screen)
    for (View v : new View[] {messageSenderButton, commandButton, silentButton, scheduleButton, cameraButton}) {
      if (v != null) tgx101InputWanted.put(v, v.getVisibility());
    }
    tgx101CheckInputCollapse();
    attachButtons.setOnButtonsChanged(() -> {
      if (inputView != null) inputView.checkPlaceholderWidth();
    });
    attachButtons.updatePivot();

    params = new RelativeLayout.LayoutParams(Screen.dp(55f), Screen.dp(49f));
    params.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    if (Lang.rtl()) {
      params.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
    } else {
      params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    }
    if (floatingLook) {
      params.leftMargin = params.rightMargin = Screen.dp(FLOATING_INPUT_SIDE);
    }

    sendButton = new SendButton(context, areScheduled ? R.drawable.dotvhs_baseline_send_schedule_24 : R.drawable.tgx101_send_field_24); // TGx101: the nib, a size up in the field
    sendButton.setIgnoreDrawMessageSender();
    // (user 2026-12-17, mockup «перо в нашем поле», variant 2): the feather on a blue rounded square in the floating field too
    sendButton.setTgx101Square(floatingLook || Settings.instance().tgx101InputWell());
    sendButton.setOnClickListener(this);
    addThemeInvalidateListener(sendButton);
    sendButton.setId(R.id.msg_send);
    sendButton.setVisibility(View.INVISIBLE);
    sendButton.setAlpha(0f);
    sendButton.setLayoutParams(params);

    sendMenu = new HapticMenuHelper(this, this, getThemeListeners(), null).attachToView(sendButton);
    sendAsMenu = new HapticMenuHelper(hapticSendAsMenuProvider, this, getThemeListeners(), null).selectableMode(messageSenderButton).hapticListener(messageSenderButton);
    messageSenderButton.setHapticMenuHelper(sendAsMenu);

    if (inPreviewMode) {
      switch (previewMode) {
        case PREVIEW_MODE_WALLPAPER: {
          wallpapersList = new WallpaperRecyclerView(context);
          wallpapersList.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, Lang.rtl()));
          wallpapersList.setAdapter(new WallpaperAdapter(this, ThemeManager.instance().currentTheme(false).getId()));
          wallpapersList.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets (Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {
              final int spacing = Screen.dp(3f);
              outRect.top = outRect.bottom = spacing;
              RecyclerView.ViewHolder holder = parent.getChildViewHolder(view);
              int position = holder != null ? holder.getBindingAdapterPosition() : RecyclerView.NO_POSITION;
              if (holder == null || holder.getItemViewType() != 0 || position == RecyclerView.NO_POSITION) {
                outRect.left = outRect.right = 0;
              } else {
                if (Lang.rtl()) {
                  outRect.right = spacing; // position == 0 ? spacing : spacing / 2 + spacing % 2
                  outRect.left = position == parent.getAdapter().getItemCount() - 1 ? spacing : 0;
                } else {
                  outRect.left = spacing;
                  outRect.right = position == parent.getAdapter().getItemCount() - 1 ? spacing : 0;
                }
              }
            }
          });
          wallpapersList.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(105f) + Screen.dp(3f) * 2));
          ViewSupport.setThemedBackground(wallpapersList, ColorId.filling, this);
          bottomWrap.addView(wallpapersList);
          break;
        }
        case PREVIEW_MODE_WALLPAPER_OBJECT: {
          ViewSupport.setThemedBackground(wallpapersList, ColorId.filling, this);
          break;
        }
        case PREVIEW_MODE_FONT_SIZE: {
          FrameLayoutFix textWrap = new FrameLayoutFix(context);
          textWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(49f)));
          ViewSupport.setThemedBackground(textWrap, ColorId.filling, this);

          TextView tv1 = new NoScrollTextView(context);
          tv1.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
          tv1.setText("T");
          tv1.setTypeface(Fonts.getRobotoBold());
          tv1.setTextColor(Theme.textDecentColor());
          addThemeTextDecentColorListener(tv1);
          tv1.setGravity(Gravity.CENTER);
          tv1.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(46f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
          textWrap.addView(tv1);

          TextView tv2 = new NoScrollTextView(context);
          tv2.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
          tv2.setText("T");
          tv2.setGravity(Gravity.CENTER);
          tv2.setPadding(0, 0, 0, Screen.dp(1f));
          tv2.setTypeface(Fonts.getRobotoBold());
          tv2.setTextColor(Theme.textDecentColor());
          addThemeTextDecentColorListener(tv2);
          tv2.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(46f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));
          textWrap.addView(tv2);

          fontSliderView = new SliderView(context);
          addThemeInvalidateListener(fontSliderView);
          fontSliderView.setSlideEnabled(true, false);
          fontSliderView.setValueCount(Settings.CHAT_FONT_SIZES.length);
          updateFontSliderValue(fontSliderView);
          fontSliderView.setListener(new SliderView.Listener() {
            @Override
            public void onSetStateChanged (SliderView view, boolean isSetting) {
              if (!isSetting) {
                int index = Math.round(view.getValue() * (float) (Settings.CHAT_FONT_SIZES.length - 1));
                view.animateValue((float) index / (float) (Settings.CHAT_FONT_SIZES.length - 1));
              }
            }

            @Override
            public void onValueChanged (SliderView view, float factor) {
              int index = Math.round(factor * (float) (Settings.CHAT_FONT_SIZES.length - 1));
              if (Settings.instance().setChatFontSize(Settings.CHAT_FONT_SIZES[index])) {
                manager.onUpdateTextSize();
                manager.rebuildLayouts();
              }
            }

            @Override
            public boolean allowSliderChanges (SliderView view) {
              return true;
            }
          });
          fontSliderView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
          fontSliderView.setForceBackgroundColorId(ColorId.sliderInactive);
          fontSliderView.setPadding(tv2.getLayoutParams().width, 0, tv2.getLayoutParams().width, 0);
          fontSliderView.setColorId(ColorId.sliderActive, false);
          textWrap.addView(fontSliderView);

          bottomWrap.addView(textWrap);
          break;
        }
        case PREVIEW_MODE_NONE: {
          bottomWrap.addView(inputView);
          break;
        }
      }
    } else if (inputView != null) {
      bottomWrap.addView(inputView);
    }

    if (inWallpaperMode()) {
      TdApi.Background currentBackgroundObj = getArgumentsStrict().wallpaperObject;
      TGBackground currentBackground = tdlib.settings().getWallpaper(Theme.getWallpaperIdentifier());
      boolean shouldUseParams = !inWallpaperPreviewMode() || currentBackgroundObj != null && currentBackgroundObj.type.getConstructor() == TdApi.BackgroundTypeWallpaper.CONSTRUCTOR;

      if (shouldUseParams) {
        int height = Screen.dp(49f);
        backgroundParamsView = new WallpaperParametersView(context);
        params = new RelativeLayout.LayoutParams(RelativeLayout.LayoutParams.MATCH_PARENT, height);
        params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
        backgroundParamsView.setLayoutParams(params);

        wallpaperViewBlurPreview = new WallpaperView(context, manager, tdlib);
        wallpaperViewBlurPreview.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        wallpaperViewBlurPreview.setAlpha(0f);

        if (inWallpaperPreviewMode() && currentBackgroundObj != null) {
          backgroundParamsView.initWith(currentBackgroundObj, new WallpaperParametersView.WallpaperParametersListener() {
            @Override
            public void onBlurValueAnimated (float factor) {
              wallpaperViewBlurPreview.setAlpha(MathUtils.clamp(factor));
            }
          });

          wallpaperViewBlurPreview.initWithCustomWallpaper(new TGBackground(tdlib, currentBackgroundObj, !backgroundParamsView.isBlurred()));
          messagesView.setTranslationY(-height);
        } else {
          backgroundParamsView.initWith(currentBackground, new WallpaperParametersView.WallpaperParametersListener() {
            @Override
            public void onParametersViewScaleChanged (float factor) {
              float clamped = MathUtils.clamp(factor);
              backgroundParamsView.setTranslationY(height * (1f - clamped));
              messagesView.setTranslationY(-(height * clamped));
            }

            @Override
            public void onBlurValueAnimated (float factor) {
              wallpaperViewBlurPreview.setAlpha(MathUtils.clamp(factor));
            }
          });

          boolean previewBlurValue = !backgroundParamsView.isBlurred();
          wallpaperViewBlurPreview.initWithCustomWallpaper(TGBackground.newBlurredWallpaper(tdlib, currentBackground, previewBlurValue));
          wallpaperViewBlurPreview.setSelfBlur(previewBlurValue);
          wallpaperView.setSelfBlur(!previewBlurValue);
          backgroundParamsView.setParametersAvailability(currentBackground != null && currentBackground.isWallpaper(), false);
          if (currentBackground != null && currentBackground.isWallpaper()) {
            messagesView.setTranslationY(-height);
          }
        }
      }
    }

    // Bottom bar

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f) + extraBottomInsetWithoutIme);
    params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);

    bottomBar = new ChatBottomBarView(context, tdlib) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        updateBottomBarStyle();
      }
    };
    Views.setPaddingBottom(bottomBar, extraBottomInsetWithoutIme);
    bottomBar.setOnClickListener(this);
    bottomBar.setLayoutParams(params);
    addThemeInvalidateListener(bottomBar);
    checkScrollButtonOffsets();
    updateMessagesViewInset();

    if (previewMode == PREVIEW_MODE_WALLPAPER_OBJECT) {
      showBottomButton(BOTTOM_ACTION_APPLY_WALLPAPER, 0, false);
      bottomShadowView.setVisibility(View.GONE);
    }

    // Setup

    contentView.addView(wallpaperView);
    if (wallpaperViewBlurPreview != null) {
      contentView.addView(wallpaperViewBlurPreview);
    }
    if (floatingInput) {
      tgx101DeleteEffect = new org.thunderdog.challegram.component.chat.Tgx101DeleteEffect(context);
      tgx101DeleteEffect.setVisibility(View.INVISIBLE); // laid out (it needs its size), drawn only while cubes fall
      tgx101DeleteEffect.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      // (user 2026-12-14 «пыль улетает, и пока летит, чат сдвигается и как бы прикрывает»; phone check: the haze lay over
      // the neighbour sliding into the place, a smudge on it): the deleted message goes UNDER the list, over the
      // wallpaper — the messages closing in cover what is left of it, it shows only in the free space
      contentView.addView(tgx101DeleteEffect);
      contentView.addView(messagesView); // TGx101: the list goes first, the floating capsule lies over it
      View albumFade = tgx101DeleteEffect.overLayer(); // an album's old look fades over its new one, over the list
      albumFade.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      contentView.addView(albumFade);
      tgx101AddListSwap(context);
      if (tgx101Veil) {
        // TGx101 (approved mockup «Шапка как одно целое», 1): under the header's rows (call, pinned) — the header's own
        // colour, as dense as the header's bottom edge; below the last row a short fade to nothing
        tgx101VeilTail = new View(context) {
          private final android.graphics.Paint fadePaint = new android.graphics.Paint();
          private android.graphics.Shader fade;
          private int fadeColor, fadeTop;

          @Override
          protected void onDraw (Canvas c) {
            int color = Theme.headerColor();
            int rows = tgx101TailRows;
            float veil = tgx101TailVeil;
            if (rows > 0) {
              c.drawRect(0, 0, getWidth(), rows, Paints.fillingPaint(ColorUtils.alphaColor(1f - (1f - org.thunderdog.challegram.navigation.Tgx101Veil.EDGE_ALPHA) * veil, color)));
            }
            if (veil > 0f) {
              int fadeHeight = Screen.dp(TGX101_VEIL_FADE);
              if (fade == null || fadeColor != color || fadeTop != rows) {
                fadeColor = color;
                fadeTop = rows;
                fade = org.thunderdog.challegram.navigation.Tgx101Veil.fade(color, rows); // longer, eased (user 2026-10-19 «ещё плавнее»)
              }
              fadePaint.setShader(fade);
              fadePaint.setAlpha((int) (255 * veil));
              c.drawRect(0, rows, getWidth(), rows + fadeHeight, fadePaint);
            }
          }
        };
        RelativeLayout.LayoutParams tailParams = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(TGX101_VEIL_FADE));
        tailParams.addRule(RelativeLayout.ALIGN_PARENT_TOP);
        tailParams.topMargin = tgx101VeilShift;
        tgx101VeilTail.setLayoutParams(tailParams);
        tgx101VeilTail.setWillNotDraw(false);
        contentView.addView(tgx101VeilTail);
      }
      // TGx101 (user 2026-10-19, check with navigation buttons): the list runs on under the floating field down to the
      // screen's edge — with buttons the messages showed through under ☰ ⌂ ↩; there a plain strip covers them (with
      // gestures nothing changes: the thin bar stays see-through)
      tgx101NavScrim = new View(context);
      ViewSupport.setThemedBackground(tgx101NavScrim, ColorId.background, this);
      RelativeLayout.LayoutParams scrimParams = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0);
      scrimParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      tgx101NavScrim.setLayoutParams(scrimParams);
      tgx101NavScrim.setVisibility(View.GONE);
      contentView.addView(tgx101NavScrim);
      tgx101UpdateNavScrim();
      messagesView.addOnScrollListener(new RecyclerView.OnScrollListener() {
        @Override
        public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
          if (tgx101DeleteEffect != null) tgx101DeleteEffect.onListScrolled(dy); // the dust stays with the chat while it scrolls (as in exteraGram)
        }
      });
    }
    if (!floatingInput) { // previews (no field): the list as it was
      contentView.addView(messagesView);
    }
    if (!inPreviewMode) {
      contentView.addView(replyBarView);
    }
    if (floatingInput && !inPreviewMode) {
      // (user 2026-12-13 «хорошо видно, что она не нативная: справа на тёмном фоне она видна, а не должна»; the reference
      // keeps the wallpaper beside and under the field the same colour): not a colour over everything — the wallpaper
      // itself comes back over the messages, so only they fade into it and the wallpaper shows no strip
      tgx101BottomHaze = new View(context) {
        private final android.graphics.Paint mask = new android.graphics.Paint();
        private final int[] hazeLoc = new int[2], wallLoc = new int[2];
        private android.graphics.LinearGradient shader;
        private int shaderHeight, shaderFade;

        @Override
        protected void onDraw (Canvas c) {
          if (wallpaperView == null || wallpaperView.getWidth() == 0) return;
          int w = getWidth(), h = getHeight(), fade = Math.min(h, Screen.dp(TGX101_HAZE_FADE));
          if (w <= 0 || h <= 0) return;
          getLocationInWindow(hazeLoc);
          wallpaperView.getLocationInWindow(wallLoc);
          // (audit 2026-12-13): no saveLayer here — the view has a layer of its own (LAYER_TYPE_HARDWARE below), kept between
          // frames and drawn again only when the veil itself is; the mask cuts into that layer
          int save = c.save();
          c.translate(wallLoc[0] - hazeLoc[0], wallLoc[1] - hazeLoc[1]);
          wallpaperView.draw(c);
          c.restoreToCount(save);
          if (shader == null || shaderHeight != h || shaderFade != fade) {
            shaderHeight = h;
            shaderFade = fade;
            int full = (int) (255 * TGX101_HAZE_ALPHA) << 24;
            shader = new android.graphics.LinearGradient(0, 0, 0, h, new int[] {0, full, full}, new float[] {0f, (float) fade / h, 1f}, android.graphics.Shader.TileMode.CLAMP);
            mask.setShader(shader);
            mask.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN));
          }
          c.drawRect(0, 0, w, h, mask);
        }
      };
      tgx101BottomHaze.setLayerType(View.LAYER_TYPE_HARDWARE, null);
      tgx101BottomHaze.setWillNotDraw(false);
      RelativeLayout.LayoutParams hazeParams = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0);
      hazeParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      tgx101BottomHaze.setLayoutParams(hazeParams);
      addThemeInvalidateListener(tgx101BottomHaze);
      contentView.addView(tgx101BottomHaze);
    }
    contentView.addView(bottomSpace);
    contentView.addView(bottomWrap);
    if (!inPreviewMode && org.thunderdog.challegram.unsorted.Settings.instance().tgx101InputPlayer()) {
      // TGx101 «Плеер в поле ввода» (user 2026-11-13, mockup approved): a line on the field's edge, the player above it
      tgx101InputPlayer = new Tgx101InputPlayer(this, contentView, bottomWrap, inputView);
      messagesView.addOnScrollListener(new RecyclerView.OnScrollListener() {
        @Override
        public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
          if (tgx101InputPlayer != null) tgx101InputPlayer.onChatScrolled(dy);
        }
      });
    }
    if (floatingInput) {
      // TGx101 (user video 2026-10-11 23:46): while the keyboard comes back after the attach menu, its place showed the
      // chat under the held field — a plain panel stands there until the keyboard slides over it
      tgx101KeyboardFiller = new View(context);
      tgx101KeyboardFiller.setVisibility(View.GONE);
      RelativeLayout.LayoutParams fillerParams = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0);
      fillerParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      tgx101KeyboardFiller.setLayoutParams(fillerParams);
      contentView.addView(tgx101KeyboardFiller);
    }
    updateBottomWrapOffset(); // TGx101: apply the bottom gap right away, insets may have arrived before bottomWrap existed
    // (user 2026-10-24 «чат подъезжает резко»): the classic field rides the keyboard too — it jumped in one frame
    if (TGX101_CHAT_KEYBOARD_ENGINE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      tgx101RideKeyboard(contentView);
    }
    contentView.addView(bottomShadowView);

    contentView.addView(topBar);
    if (floatingInput) {
      View.OnLayoutChangeListener room = (v, l, t, r, b, ol, ot, or, ob) -> {
        if (t != ot || b != ob || r != or) tgx101CheckRoom();
      };
      contentView.addOnLayoutChangeListener(room);
      bottomWrap.addOnLayoutChangeListener(room);
    }
    tgx101AddTranslateButton(context);
    contentView.addView(bottomBar);
    contentView.addView(reactionsButtonWrap);
    contentView.addView(mentionButtonWrap);
    contentView.addView(scrollToBottomButtonWrap);
    contentView.addView(goToNextFoundMessageButtonBadge);
    contentView.addView(goToPrevFoundMessageButtonBadge);
    // TGx101 (user video 2026-12-06 14:15): a scroll that starts on a round button goes on in the list
    org.thunderdog.challegram.widget.Tgx101DragThrough.install(goToNextFoundMessageButtonBadge.getCircleButton(), messagesView);
    org.thunderdog.challegram.widget.Tgx101DragThrough.install(goToPrevFoundMessageButtonBadge.getCircleButton(), messagesView);
    org.thunderdog.challegram.widget.Tgx101DragThrough.install(scrollToBottomButton, messagesView);
    org.thunderdog.challegram.widget.Tgx101DragThrough.install(mentionButton, messagesView);
    org.thunderdog.challegram.widget.Tgx101DragThrough.install(reactionsButton, messagesView);

    if (previewMode == PREVIEW_MODE_NONE) {
      contentView.addView(emojiButton);
      contentView.addView(tgx101LeftClip);
      contentView.addView(tgx101MenuPill);
      contentView.addView(attachButtons);
      contentView.addView(sendButton);
      contentView.addView(messageSenderButton);

      initSearchControls();
      contentView.addView(searchControlsLayout);

      addStaticListeners();
    }

    if (backgroundParamsView != null) {
      contentView.addView(backgroundParamsView, 2);
    }

    contentView.addView(searchByUserViewWrapper);

    updateView();

    TGLegacyManager.instance().addEmojiListener(this);
    tdlib.context().dateManager().addListener(this);

    if (needTabs()) {
      pagerHeaderView = new ViewPagerHeaderViewCompact(context);
      pagerHeaderView.getTopView().setShowLabelOnActiveOnly(!Settings.instance().needReduceMotion());
      addThemeInvalidateListener(pagerHeaderView.getTopView());
      fparams = (FrameLayoutFix.LayoutParams) pagerHeaderView.getRecyclerView().getLayoutParams();
      fparams.leftMargin = Screen.dp(56f);
      fparams.rightMargin = Screen.dp(56f + 48f + 49f); // search + tags + ⋮ (TGx101: the look switch)
      pagerHeaderView.getTopView().setOnItemClickListener(this);
      addThemeInvalidateListener(pagerHeaderView.getTopView());

      List<SharedBaseController<?>> mediaControllers = new ArrayList<>(8);
      ProfileController.fillMediaControllers(mediaControllers, context(), tdlib());
      List<ViewPagerTopView.Item> items = new ArrayList<ViewPagerTopView.Item>(mediaControllers.size() + 1);
      items.add(new ViewPagerTopView.Item(
        Lang.uppercase(Lang.getString(R.string.Tgx101SavedChatTab)), // TGx101 (user 2026-10-21): «ЧАТ» — the tabs fit
        R.drawable.baseline_chat_bubble_24,
        null
      ));
      for (SharedBaseController<?> c : mediaControllers) {
        items.add(new ViewPagerTopView.Item(
          Lang.uppercase(c.getName().toString()),
          c.getIcon(),
          null
        ));
      }
      pagerHeaderView.getTopView().setItems(items);

      pagerContentAdapter = new MediaTabsAdapter(this, mediaControllers);

      pagerContentView = new RtlViewPager(context) {
        boolean blocked;

        @Override
        public boolean onInterceptTouchEvent (MotionEvent ev) {
          if (ev.getAction() == MotionEvent.ACTION_DOWN) {
            blocked = false;
          }
          if (!blocked) {
            blocked = getCurrentItem() == 0 && (UI.getContext(MessagesController.this.context()).getRecordAudioVideoController().isOpen() || (inputView != null && inputView.getInlineSearchContext().isVisibleOrActive()) || (attachedFiles != null && attachedFiles.isDisplayingItems()));
          }

          return !blocked && super.onInterceptTouchEvent(ev);
        }
      };
      pagerContentView.setOffscreenPageLimit(1);
      pagerContentView.setOverScrollMode(Config.HAS_NICE_OVER_SCROLL_EFFECT ? View.OVER_SCROLL_IF_CONTENT_SCROLLS : View.OVER_SCROLL_NEVER);
      pagerContentView.addOnPageChangeListener(this);
      pagerContentView.setAdapter(pagerContentAdapter);
      pagerContentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

      FrameLayoutFix contentView = new FrameLayoutFix(context);
      contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      contentView.addView(pagerContentView);

      return contentView;

    }

    return contentView;
  }

  /** TGx101 (user 2026-10-26 «птичке — возможность быть в чатах, каналах, группах (опционально)»; not in Saved Messages) */
  public boolean tgx101EmojiShown () {
    return emojiShown;
  }

  /** how far the field's card still stands over its rest: the emoji panel has gone, its top glides down */
  public float tgx101FieldTail () {
    return Math.max(0f, -tgx101TopReveal);
  }

  /** the field the bird stands over and rides up and down with; null — no field here (a channel's button, a preview). The text
   *  itself, not the whole wrap: the wrap has the keyboard's room and the panels in it, its bottom stays as the field goes up */
  public @Nullable View tgx101BirdField () {
    return bottomWrap != null && bottomWrap.getVisibility() == View.VISIBLE && inputView != null && inputView.getVisibility() == View.VISIBLE ? inputView : null;
  }

  /** (user 2026-12-01 11:25): the bottom is taken by something other than the keyboard — the bird steps aside */
  public boolean tgx101BottomBusy () {
    try {
      return (emojiShown && tgx101BirdField() == null) || inSelectMode() || tgx101Recording || tgx101AttachOpen
        || (context().getInlineResultsView() != null && context().getInlineResultsView().isDisplayingItems());
    } catch (Throwable t) {
      return false;
    }
  }

  // (user's recording 2026-12-02 20:22: the paperclip tapped with the keyboard up — the keyboard went for the attach panel and the bird
  // came back over the microphone and the gallery): the attach panel takes the bottom from the tap till it is gone
  private boolean tgx101AttachOpen;

  public void tgx101SetAttachOpen (boolean open) {
    if (tgx101AttachOpen == open) return;
    tgx101AttachOpen = open;
    tgx101SyncBirdBottom();
  }

  private void tgx101SyncBirdBottom () {
    UI.post(() -> Tgx101Bird.syncBottom(this));
  }

  public boolean tgx101WantsBird () {
    return Tgx101Bird.enabledInChats() && chat != null && !isSelfChat() && previewMode == PREVIEW_MODE_NONE && !isInForceTouchMode();
  }

  private SliderView fontSliderView;
  private SliderView blurSliderView;

  private static void updateFontSliderValue (SliderView sliderView) {
    boolean found = false;
    int index = 0;
    for (float dp : Settings.CHAT_FONT_SIZES) {
      if (dp == Settings.instance().getChatFontSize()) {
        found = true;
        break;
      }
      index++;
    }
    if (found) {
      sliderView.setValue((float) index / (float) (Settings.CHAT_FONT_SIZES.length - 1));
    }
  }

  private static void updateWpBlurSliderValue (SliderView sliderView) {
    boolean found = false;
    int index = 0;
    for (float dp : Settings.CHAT_FONT_SIZES) {
      if (dp == Settings.instance().getChatFontSize()) {
        found = true;
        break;
      }
      index++;
    }
    if (found) {
      sliderView.setValue((float) index / (float) (Settings.CHAT_FONT_SIZES.length - 1));
    }
  }

  // SELF-CHAT

  private static class MediaTabsAdapter extends PagerAdapter {
    private final MessagesController context;

    boolean isLocked;
    private final List<SharedBaseController<?>> mediaControllers;

    public MediaTabsAdapter (MessagesController context, List<SharedBaseController<?>> mediaControllers) {
      this.context = context;
      this.mediaControllers = mediaControllers;
    }

    @Override
    public void destroyItem (ViewGroup container, int position, Object object) {
      if (object instanceof MessagesController) {
        container.removeView(((MessagesController) object).contentView);
      } else {
        container.removeView(((ViewController<?>) object).getValue());
      }
    }

    @Override
    public int getCount () {
      return isLocked ? 1 : 1 + mediaControllers.size();
    }

    private static final int POSITION_MESSAGES = 0;
    private static final int POSITION_MEDIA = 1;

    private final SparseArrayCompat<SharedBaseController<?>> cachedItems = new SparseArrayCompat<>();

    public void destroy () {
      final int size = cachedItems.size();
      for (int i = 0; i < size; i++) {
        if (!cachedItems.valueAt(i).isDestroyed())
          cachedItems.valueAt(i).destroy();
      }
      cachedItems.clear();
    }

    @Override
    public Object instantiateItem (ViewGroup container, int position) {
      if (position == 0) {
        container.addView(context.contentView);
        return context;
      }
      SharedBaseController<?> c = cachedItems.get(position);
      if (c == null) {
        c = mediaControllers.get(position - 1);
        c.setArguments(new SharedBaseController.Args(context.getChatId(), context.getMessageTopicId()));
        c.setParent(context);
        cachedItems.put(position, c);
        c.bindThemeListeners(context);
        String input = context.lastMediaSearchQuery;
        if (!StringUtils.isEmpty(input)) {
          c.getValue();
          c.search(input);
        }
      }
      container.addView(c.getValue());
      c.setBottomInset(context.extraBottomInset, context.extraBottomInsetWithoutIme);
      return c;
    }

    @Override
    public boolean isViewFromObject (View view, Object o) {
      if (o instanceof MessagesController) {
        return ((MessagesController) o).contentView == view;
      } else {
        return o instanceof ViewController && ((ViewController<?>) o).getValue() == view;
      }
    }
  }

  private MediaTabsAdapter pagerContentAdapter;
  private RtlViewPager pagerContentView;
  private ViewPagerHeaderViewCompact pagerHeaderView;

  private float pagerScrollOffset;
  private int pagerScrollPosition;

  @Override
  public void onPageScrolled (int position, float positionOffset, int positionOffsetPixels) {
    positionOffset = ViewPager.clampPositionOffset(positionOffset);
    float offset = (float) position + positionOffset;
    pagerHeaderView.getTopView().setSelectionFactor(offset);
    if (this.pagerScrollOffset != offset) {
      this.pagerScrollOffset = offset;
      if (hideKeyboardOnPageScroll) {
        hideKeyboardOnPageScroll = false;
        hideSoftwareKeyboard();
      }
      checkPagerInputBlocked();
      checkRoundVideo();
      checkInlineResults();
      onMessagesFrameChanged();
    }
  }

  @Override
  public void onPageSelected (int position) {
    if (this.pagerScrollPosition != position) {
      this.pagerScrollPosition = position;
      checkPagerInputBlocked();
    }
  }

  private boolean pagerInputBlocked;

  private void checkPagerInputBlocked () {
    boolean blocked = pagerScrollOffset > 0f || pagerScrollPosition != 0;
    if (pagerInputBlocked != blocked) {
      pagerInputBlocked = blocked;
      if (blocked) {
        Keyboard.hide(inputView);
      }
      setInputBlockFlag(FLAG_INPUT_OFFSCREEN, blocked);
    }
  }

  private int pagerScrollState = ViewPager.SCROLL_STATE_IDLE;
  private boolean hideKeyboardOnPageScroll;

  @Override
  public void onPageScrollStateChanged (int scrollState) {
    if (pagerScrollState != scrollState) {
      boolean wasScrolling = pagerScrollState != ViewPager.SCROLL_STATE_IDLE;
      boolean nowScrolling = scrollState != ViewPager.SCROLL_STATE_IDLE;
      this.pagerScrollState = scrollState;
      if (wasScrolling != nowScrolling && nowScrolling) {
        hideKeyboardOnPageScroll = pagerScrollOffset % 1f == 0f;
        if (!hideKeyboardOnPageScroll) {
          hideSoftwareKeyboard();
        }
      }
      if (pagerHeaderView != null && scrollState != ViewPager.SCROLL_STATE_SETTLING) {
        pagerHeaderView.getTopView().resetFromTo();
      }
    }
  }

  @Override
  public void onPagerItemClick (int position) {
    if (pagerContentView.getCurrentItem() == 0 && UI.getContext(MessagesController.this.context()).getRecordAudioVideoController().isOpen()) {
      return;
    }
    if (pagerContentView.getCurrentItem() != position) {
      pagerHeaderView.getTopView().setFromTo(pagerContentView.getCurrentItem(), position);
      pagerContentView.setCurrentItem(position, true);
    }
  }

  private void showMessagesListIfNeeded () {
    if (pagerScrollPosition != 0 && pagerContentView != null) {
      pagerContentView.setCurrentItem(0, true);
    }
  }

  @Override
  protected void onEnterSelectMode () {
    UI.post(this::tgx101UpdateVeil); // TGx101: the veil and its fade go while selecting / searching, come back after
    if (pagerContentView != null) {
      pagerContentView.setPagingEnabled(false);
    }
    UI.post(() -> tgx101CheckTranslateBar(true)); // the translation button hides while messages are selected
    tgx101SyncBirdBottom();
    // (Xiaomi 21:09, the bot's keyboard open): the bar takes the field's place, the panel under the field goes — with it
    // the bar stood at the panel's bottom, under it, and the field stayed in sight
    if (commandsShown && tgx101UsesSelectBar()) {
      forceCloseCommandsKeyboard();
      org.thunderdog.challegram.Tgx101Diag.mark("select bar: the bot's keyboard closed for it");
    }
    tgx101ShowSelectBar(true);
    updateForcedSubtitle();
    tgx101UpdateHeaderRoom();
  }

  @Override
  public void onLeaveSelectMode () {
    UI.post(this::tgx101UpdateVeil); // TGx101: the veil and its fade go while selecting / searching, come back after
    if (pagerContentView != null) {
      pagerContentView.setPagingEnabled(true);
    }
    UI.post(() -> tgx101CheckTranslateBar(true));
    tgx101SyncBirdBottom();
    tgx101ShowSelectBar(false);
    updateForcedSubtitle();
    tgx101UpdateHeaderRoom();
    if (exitOnTransformFinish)
      tdlib.ui().post(this::navigateBack);
  }

  // SELF-CHAT END

  private void addStaticListeners () {
    Settings.instance().addVideoPreferenceChangeListener(this);
    Settings.instance().addNewSettingsListener(this);
    context().getRecordAudioVideoController().addRecordStateListener(this);
  }

  public void removeStaticListeners () {
    Settings.instance().removeVideoPreferenceChangeListener(this);
    Settings.instance().removeNewSettingsListener(this);
    context().getRecordAudioVideoController().removeRecordStateListener(this);
  }

  private boolean tgx101Recording;

  @Override
  public void onSettingsChanged (long newSettings, long oldSettings) {
    if (BitwiseUtils.hasFlag(newSettings ^ oldSettings, Settings.SETTING_FLAG_WRAP_CODE_BLOCKS)) {
      manager.rebuildLayouts();
    }
  }

  @Override
  public void onRecordStateChanged (boolean isRecording) {
    setInputBlockFlag(FLAG_INPUT_RECORDING, isRecording);
    // TGx101 (user 2026-10-05): the recording bar is 49dp high, our input row is taller (gap, several lines) — the
    // typed text showed above / through it; hide the text while recording
    // (user 2026-10-05 17:59: nothing is hidden while recording — the recording bar covers the whole input row instead,
    // see RecordAudioVideoController.updatePositions)
    // the round «scroll down» button stuck out from under the lock capsule (user's video 2026-10-05 14:17)
    tgx101Recording = isRecording;
    // (forum report 2026-12-14 «при записи значок смайликов слева не пропадает и анимация записи накладывается на него —
    // не каждый раз»): nothing hides the smiley under the bar, the recording dot is placed on its centre. Its state when a
    // recording starts, and again once the bar is in, to see what showed it
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      org.thunderdog.challegram.Tgx101Diag.mark("voice record " + (isRecording ? "start" : "stop") + ": " + tgx101EmojiState() + ", " + UI.getContext(context()).getRecordAudioVideoController().tgx101BarState());
      if (isRecording && emojiButton != null) {
        emojiButton.postDelayed(() -> {
          if (tgx101Recording && !isDestroyed()) org.thunderdog.challegram.Tgx101Diag.mark("voice record +400 ms: " + tgx101EmojiState() + ", " + UI.getContext(context()).getRecordAudioVideoController().tgx101BarState());
        }, 400);
      }
    }
    tgx101SyncBirdBottom();
    if (mentionButtonWrap != null) mentionButtonWrap.setVisibility(isRecording || tgx101CameraPick || tgx101RecordOverlay || tgx101RecordedVoiceBar ? View.INVISIBLE : View.VISIBLE);
    if (reactionsButtonWrap != null) reactionsButtonWrap.setVisibility(isRecording || tgx101CameraPick || tgx101RecordOverlay || tgx101RecordedVoiceBar ? View.INVISIBLE : View.VISIBLE);
    if (scrollToBottomButtonWrap != null) {
      if (tgx101ArrowAwayAnim != null) tgx101ArrowAwayAnim.cancel();
      tgx101ArrowAway = isRecording || tgx101CameraPick || tgx101RecordOverlay || tgx101RecordedVoiceBar || tgx101SelectArrowAway ? 1f : 0f;
      tgx101ApplyArrowAlpha();
    }
  }

  // (user 2026-12-21 16:06/16:08 «стрелка не пропадала… я записал голосовое, был наверху, потом спустился, и стрелочка зависла,
  // не мог её нажать», journal 16:07:11): sending the voice closed the recording screen — the arrow faded back in towards
  // «shown» with its own 200 ms view animation — and in the same moment the chat glided to the end and the arrow hid (180 ms).
  // Both set its alpha every frame and the fade-in, ending last, left it at 1 while it was hidden: it stood there for good.
  // The arrow's alpha is one product now — shown × not away — each part animated on its own
  private float tgx101ArrowAway;
  private android.animation.ValueAnimator tgx101ArrowAwayAnim;

  private void tgx101ApplyArrowAlpha () {
    if (scrollToBottomButtonWrap == null) return;
    scrollToBottomButtonWrap.setAlpha(MathUtils.clamp(scrollToBottomVisible.getFloatValue()) * (1f - tgx101ArrowAway));
  }

  private boolean tgx101CameraPick;

  /** TGx101 (user 2026-11-26 «когда я выбираю камеры… стрелку прячь»): the «scroll down» arrow sits where the
   *  camera capsule opens — gone while the capsule is up, back (faded in) if it closes without a recording */
  public void tgx101SetCameraPick (boolean picking) {
    if (tgx101CameraPick == picking) return;
    tgx101CameraPick = picking;
    if (scrollToBottomButtonWrap == null) return;
    tgx101UpdateArrow(picking);
  }

  private boolean tgx101RecordOverlay;

  /** TGx101 (user 2026-11-26 «сзади плэй чёрное пятно»): on pause the recording is «stopped» and the «scroll down»
   *  arrow came back right under «continue» — it stays away while the recording screen is open at all */
  public void tgx101SetRecordOverlay (boolean open) {
    if (tgx101RecordOverlay == open) return;
    tgx101RecordOverlay = open;
    tgx101UpdateArrow(open);
  }

  private boolean tgx101RecordedVoiceBar;

  /** a voice (going on or paused) has its bar in the field's place: the selection's buttons go up to the header and down again */
  public void tgx101SetVoiceBar (boolean stands) {
    if (tgx101RecordedVoiceBar == stands) return;
    tgx101RecordedVoiceBar = stands;
    // (user 2026-12-25 «во время записи стрелка появляться не должна, она за стрелкой play»): on pause the record overlay ends
    // and the arrow came back under ▶ — it is away as long as the voice's bar stands, and back with the field
    if (scrollToBottomButton != null) scrollToBottomButton.setClickable(!stands && !tgx101SelectArrowAway);
    tgx101UpdateArrow(stands);
    if (inSelectMode()) {
      tgx101ShowSelectBar(true);
      updateSelectButtons();
    }
  }

  /** (user 2026-12-14 «когда открыто нижнее поле при выборе… стрелка должна исчезать»): away while the selection bar is up */
  private boolean tgx101SelectArrowAway;

  private void tgx101SetSelectArrowAway (boolean away) {
    if (tgx101SelectArrowAway == away) return;
    tgx101SelectArrowAway = away;
    if (scrollToBottomButtonWrap != null) {
      if (scrollToBottomButton != null) scrollToBottomButton.setClickable(!away && !tgx101RecordedVoiceBar); // not pressed through while hidden
      tgx101UpdateArrow(away);
    }
  }

  private void tgx101UpdateArrow (boolean hiding) {
    if (scrollToBottomButtonWrap == null) return;
    // (user 2026-11-26 video: still a dark circle by ▶): with the arrow gone the mentions / reactions buttons slide down
    // into its place — away too while the camera choice or the recording screen is up
    boolean blocked = tgx101CameraPick || tgx101Recording || tgx101RecordOverlay || tgx101RecordedVoiceBar;
    if (mentionButtonWrap != null) mentionButtonWrap.setVisibility(blocked ? View.INVISIBLE : View.VISIBLE);
    if (reactionsButtonWrap != null) reactionsButtonWrap.setVisibility(blocked ? View.INVISIBLE : View.VISIBLE);
    float to = tgx101CameraPick || tgx101Recording || tgx101RecordOverlay || tgx101RecordedVoiceBar || tgx101SelectArrowAway ? 1f : 0f;
    boolean picking = hiding;
    scrollToBottomButtonWrap.animate().cancel();
    if (tgx101ArrowAwayAnim != null) tgx101ArrowAwayAnim.cancel();
    if (tgx101ArrowAway == to) { tgx101ApplyArrowAlpha(); return; }
    tgx101ArrowAwayAnim = android.animation.ValueAnimator.ofFloat(tgx101ArrowAway, to);
    tgx101ArrowAwayAnim.setDuration(picking ? 120 : 200);
    tgx101ArrowAwayAnim.addUpdateListener(a -> {
      tgx101ArrowAway = (float) a.getAnimatedValue();
      tgx101ApplyArrowAlpha();
    });
    tgx101ArrowAwayAnim.start();
  }

  public MessagesManager getManager () {
    return manager;
  }

  public TdApi.Chat getChat () {
    return chat;
  }

  public long getActiveChatId () {
    return isFocused() && !isPaused() && manager.isFocused() ? getChatId() : 0l;
  }

  @Override
  public long getChatId () {
    return chat != null ? chat.id : 0l;
  }

  public final long getHeaderChatId () {
    return messageThread != null ? messageThread.getContextChatId() : getChatId();
  }

  @Nullable
  public final TdApi.MessageTopic getMessageTopicId () {
    return messageThread != null ? messageThread.getMessageTopicId() : messageTopicId;
  }

  @Nullable
  public final TdApi.MessageTopic getMessageTopicId (ReplyInfo replyInfo) {
    if (replyInfo != null && replyInfo.inTopicId != null) {
      return replyInfo.inTopicId;
    }
    return getMessageTopicId();
  }

  private boolean matchesTopic (@Nullable TdApi.MessageTopic topicId) {
    return Td.matchesTopic(topicId, messageTopicId);
  }

  @Nullable
  public final TdApi.InputSuggestedPostInfo getInputSuggestedPostInfo (ReplyInfo replyInfo) {
    return null;
  }

  @Nullable
  public ThreadInfo getMessageThread () {
    return messageThread;
  }

  @Nullable
  public TdApi.DraftMessage getDraftMessage () {
    if (messageThread == null && tgx101InForumTopic()) {
      return tgx101TopicDraft; // the topic's own, not the group's (chat.draftMessage)
    }
    return messageThread != null ? messageThread.getDraft() : chat != null ? chat.draftMessage : null;
  }

  // TGx101 (user 2026-10-22 «как в официальном»: a draft per topic): a forum topic opened with the group's draft in its field,
  // and its own draft — saved to the topic — never came back. Its draft is the topic's, loaded with it
  private @Nullable TdApi.DraftMessage tgx101TopicDraft;

  // (tester 2026-12-24 «чаты с темами»): what this one topic knows of itself — its read mark, unread count, last message and
  // notifications. The arrow, «New messages» and the mute went by the whole group's
  private volatile @Nullable TdApi.ForumTopic tgx101Topic;
  private volatile long tgx101TopicLastId;

  private void tgx101ResetTopic () {
    tgx101Topic = null;
    tgx101TopicLastId = 0;
    if (chat != null && messageThread == null && messageTopicId instanceof TdApi.MessageTopicForum) {
      // from the topics list: known at once. Its last message isn't taken for the end — newer ones may have come since
      tgx101Topic = Tgx101TopicsController.takeOpeningTopic(chat.id, ((TdApi.MessageTopicForum) messageTopicId).forumTopicId);
    }
  }

  /** the topic open here, null — the whole group, comments, or not known yet */
  public @Nullable TdApi.ForumTopic tgx101TopicState (long chatId) {
    return messageThread == null && messageTopicId instanceof TdApi.MessageTopicForum && getChatId() == chatId ? tgx101Topic : null;
  }

  /** the newest message of the topic open here, 0 — not known */
  public long tgx101TopicLastMessageId (long chatId) {
    return tgx101TopicState(chatId) != null ? tgx101TopicLastId : 0;
  }

  public long tgx101LastReadInbox (TdApi.Chat chat) {
    TdApi.ForumTopic topic = tgx101TopicState(chat.id);
    return topic != null ? topic.lastReadInboxMessageId : tgx101TopicPending(chat.id) ? tgx101PendingLastRead() : chat.lastReadInboxMessageId;
  }

  public boolean tgx101HasUnread (TdApi.Chat chat) {
    TdApi.ForumTopic topic = tgx101TopicState(chat.id);
    return topic != null ? topic.unreadCount > 0 : tgx101TopicPending(chat.id) ? tgx101PendingLastRead() != 0 : chat.unreadCount > 0;
  }

  /** a topic is open, and the server hasn't told about it yet: the group's own marks say nothing about it */
  public boolean tgx101TopicPending (long chatId) {
    return messageThread == null && messageTopicId instanceof TdApi.MessageTopicForum && getChatId() == chatId && tgx101Topic == null;
  }

  private long tgx101PendingLastRead () {
    return tdlib.listeners().tgx101TopicLastRead(getChatId(), ((TdApi.MessageTopicForum) messageTopicId).forumTopicId);
  }

  private boolean tgx101CanGoUnread () {
    if (messageThread == null && messageTopicId instanceof TdApi.MessageTopicForum) {
      TdApi.ForumTopic topic = tgx101Topic;
      return topic != null && topic.unreadCount > 0 && topic.lastReadInboxMessageId != 0 && tgx101TopicLastId > topic.lastReadInboxMessageId;
    }
    return MessagesManager.canGoUnread(chat, messageThread);
  }

  private MessageId tgx101UnreadAnchor () {
    TdApi.ForumTopic topic = tgx101TopicState(getChatId());
    return topic != null ? new MessageId(getChatId(), topic.lastReadInboxMessageId) : MessagesManager.getAnchorMessageId(tdlib.id(), chat, messageThread, MessagesManager.HIGHLIGHT_MODE_UNREAD);
  }

  /** a new message of this topic is on the screen's list */
  public void tgx101NoteTopicMessage (TdApi.Message message) {
    TdApi.ForumTopic topic = tgx101TopicState(message.chatId);
    if (topic == null || message.schedulingState != null) return;
    if (tgx101TopicLastId != 0) tgx101TopicLastId = Math.max(tgx101TopicLastId, message.id);
    if (!message.isOutgoing && message.id > topic.lastReadInboxMessageId) topic.unreadCount++;
  }

  private void tgx101ApplyTopic (TdApi.ForumTopic topic) {
    TdApi.ForumTopic old = tgx101Topic;
    if (old != null && old.info.forumTopicId == topic.info.forumTopicId) {
      topic.lastReadInboxMessageId = Math.max(topic.lastReadInboxMessageId, old.lastReadInboxMessageId); // the server is late with it
    }
    tgx101Topic = topic;
    if (topic.lastMessage != null) tgx101TopicLastId = Math.max(tgx101TopicLastId, topic.lastMessage.id);
    if (topic.lastMessage != null && topic.lastReadInboxMessageId >= tgx101TopicLastId) topic.unreadCount = 0;
    manager.onCanLoadMoreBottomChanged();
    if (old == null ? topic.info.isClosed : old.info.isClosed != topic.info.isClosed) updateBottomBar(true);
  }

  private boolean tgx101TopicClosedForMe () {
    TdApi.ForumTopic topic = tgx101TopicState(getChatId());
    return topic != null && topic.info.isClosed && !topic.info.isOutgoing && !Tgx101TopicsController.canManageTopics(tdlib, getChatId());
  }

  /** do messages here ring: the topic's own setting, or the chat's */
  private boolean tgx101NotificationsOn () {
    TdApi.ForumTopic topic = tgx101TopicState(getChatId());
    return topic != null ? tdlib.topicMuteFor(getChatId(), topic.notificationSettings) == 0 : tdlib.chatNotificationsEnabled(getChatId());
  }

  private boolean tgx101InForumTopic () {
    return getMessageTopicId() instanceof TdApi.MessageTopicForum;
  }

  private void tgx101LoadTopicDraft () {
    tgx101TopicDraft = null;
    if (chat == null || messageThread != null || !tgx101InForumTopic()) return;
    final long chatId = chat.id;
    final TdApi.MessageTopic topicId = getMessageTopicId();
    // what the topics list knew — in the field at once (the field is filled from getDraftMessage() right after this)
    tgx101TopicDraft = Tgx101TopicsController.takeOpeningDraft(chatId, ((TdApi.MessageTopicForum) topicId).forumTopicId);
    tdlib.send(new TdApi.GetForumTopic(chatId, ((TdApi.MessageTopicForum) topicId).forumTopicId), (topic, error) -> runOnUiThreadOptional(() -> {
      org.thunderdog.challegram.Tgx101Diag.mark("draft: topic " + ((TdApi.MessageTopicForum) topicId).forumTopicId + " loaded → " + (topic == null ? "error " + error : topic.draftMessage == null ? "no draft" : "draft " + (topic.draftMessage.content instanceof TdApi.DraftMessageContentText ? ((TdApi.DraftMessageContentText) topic.draftMessage.content).text.text.length() : -1) + " chars")
        + ", same screen " + (getChatId() == chatId && Td.equalsTo(getMessageTopicId(), topicId)) + ", typed " + (inputView != null && inputView.textChangedSinceChatOpened()) + ", editing " + isEditingMessage());
      if (topic == null || getChatId() != chatId || !Td.equalsTo(getMessageTopicId(), topicId)) return;
      tgx101ApplyTopic(topic);
      boolean same = Td.equalsTo(Td.textContent(tgx101TopicDraft), Td.textContent(topic.draftMessage));
      tgx101TopicDraft = topic.draftMessage;
      if (!same && inputView != null && !inputView.textChangedSinceChatOpened() && !isEditingMessage()) {
        updateDraftMessage(chatId, tgx101TopicDraft);
        // (user 2026-11-02 «пока на поле не нажмёшь — текст не появляется»): the field shows it at once
        inputView.requestLayout();
        inputView.invalidate();
      }
    }));
  }

  public long getChatUserId () {
    return TD.getUserId(chat);
  }

  public boolean compareChat (long chatId, @Nullable ThreadInfo threadInfo) {
    return getChatId() == chatId && ((this.messageThread == null && threadInfo == null) || (this.messageThread != null && this.messageThread.equals(threadInfo)));
  }

  /** would this message of the open chat be on this screen */
  public boolean tgx101Shows (TdApi.Message message) {
    return messageThread != null || Td.matchesTopic(message.topicId, messageTopicId);
  }

  /** this very screen: the topic, or the whole chat when {@code topicId} is null */
  public boolean tgx101ShowsExactly (long chatId, @Nullable TdApi.MessageTopic topicId) {
    return getChatId() == chatId && Td.equalsTo(getMessageTopicId(), topicId);
  }

  public boolean compareChat (long chatId, TdApi.MessageTopic topicId) {
    return getChatId() == chatId && matchesTopic(topicId);
  }

  public boolean compareChat (long chatId) {
    return getChatId() == chatId;
  }

  public boolean compareChat (long chatId, @Nullable ThreadInfo threadInfo, boolean areScheduledOnly) {
    return getChatId() == chatId && ((this.messageThread == null && threadInfo == null) || (this.messageThread != null && this.messageThread.equals(threadInfo))) && areScheduledOnly == areScheduledOnly();
  }

  public boolean isChannel () {
    return tdlib.isChannel(getChatId());
  }

  // TGx101: pull up at the end of a channel → the next unread channel (official clients do the same)

  private @Nullable TdApi.Chat tgx101NextChannel;
  private @Nullable Tgx101NextChannelCard tgx101NextChannelCard;

  public void tgx101PrepareNextChannel () {
    final long currentChatId = getChatId();
    tdlib.send(new TdApi.GetChats(new TdApi.ChatListMain(), 200), (chats, error) -> {
      TdApi.Chat next = null;
      if (chats != null) {
        for (long chatId : chats.chatIds) {
          if (chatId == currentChatId) continue;
          TdApi.Chat chat = tdlib.chat(chatId);
          if (chat != null && chat.unreadCount > 0 && tdlib.isChannel(chatId)) {
            next = chat;
            break;
          }
        }
      }
      final TdApi.Chat result = next;
      runOnUiThreadOptional(() -> tgx101NextChannel = result);
    });
  }

  public void tgx101ShowNextChannel (float progress, boolean ready) {
    // (4PDA 2026-10-31 #358, mockup «Следующий канал»): a card with the next channel's photo, name and unread count
    // rises from the bottom; the ring round the photo fills as the finger goes, a full ring turns it green
    if (progress <= 0f) {
      if (tgx101NextChannelCard != null) {
        tgx101NextChannelCard.animate().alpha(0f).translationY(Tgx101NextChannelCard.cardHeight() + Screen.dp(64f)).setDuration(180).start();
      }
      return;
    }
    if (tgx101NextChannelCard == null) {
      Tgx101NextChannelCard card = new Tgx101NextChannelCard(context());
      RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(Tgx101NextChannelCard.cardWidth(), Tgx101NextChannelCard.cardHeight());
      params.addRule(RelativeLayout.CENTER_HORIZONTAL);
      params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params.bottomMargin = Screen.dp(64f) + extraBottomInsetWithoutIme; // above the input / «Mute» bar
      card.setLayoutParams(params);
      card.setAlpha(0f);
      contentView.addView(card);
      tgx101NextChannelCard = card;
    }
    Tgx101NextChannelCard card = tgx101NextChannelCard;
    TdApi.Chat next = tgx101NextChannel;
    card.setChat(tdlib, next);
    card.setProgress(progress, ready && next != null);
    card.animate().cancel();
    card.setAlpha(Math.min(1f, progress * 2f));
    card.setTranslationY((1f - Math.min(1f, progress * 1.25f)) * (Tgx101NextChannelCard.cardHeight() + Screen.dp(64f)));
  }

  public void tgx101OpenNextChannel () {
    TdApi.Chat next = tgx101NextChannel;
    if (next == null) return;
    org.thunderdog.challegram.Tgx101Diag.mark("chat: pull up → next unread channel");
    TdlibUi.ChatOpenParameters params = new TdlibUi.ChatOpenParameters().removeDuplicates();
    if (!Settings.instance().tgx101NextChannelBackToList()) params.keepStack(); // otherwise it replaces this channel
    if (navigationController != null) navigationController.tgx101OpenNextFromBelow();
    tdlib.ui().openChat(this, next, params);
  }

  public boolean comparePrivateUserId (long userId) {
    return userId != 0 && ChatId.toUserId(getChatId()) == userId;
  }

  public MessagesRecyclerView getMessagesView () {
    return messagesView;
  }

  private boolean isInputLess () {
    return tdlib.isChannel(getChatId()) && !tdlib.canSendBasicMessage(chat);
  }

  @Override
  public void unlock () {
    if (enableOnResume) {
      enableOnResume = false;
    }
    if (inputView != null && !inputView.isEnabled() && !isInputLess()) {
      inputView.setEnabled(true);
      inputView.requestFocus();
    }
  }

  public @Nullable InlineResultsWrap.PickListener getInlineResultListener () {
    return canWriteMessages() ? inputView : null;
  }

  public void removeInlineBot (long userId) {
    if (inputView != null) {
      inputView.getInlineSearchContext().removeInlineBot(userId);
    }
  }

  @Override
  public void onChatHeaderClick () {
    if (chat != null) {
      if (Test.NEED_CLICK) {
        if (Test.onChatClick(tdlib, chat)) {
          return;
        }
      }
      if (inPreviewSearchMode()) {
        ViewController<?> parent = getParentOrSelf();
        if (parent instanceof ViewPagerController<?>) {
          int index = ((ViewPagerController<?>) parent).getCurrentPagerItemPosition() == 1 ? 0 : 1;
          ((ViewPagerController<?>) parent).onPagerItemClick(index);
        }
      } else {
        if (messageThread != null && messageThread.getChatId() != messageThread.getContextChatId()) {
          TdApi.Chat contextChat = tdlib.chatSync(messageThread.getContextChatId());
          if (contextChat != null) {
            openChatProfile(contextChat);
          } else {
            openChatProfile(messageThread.getContextChatId());
          }
        } else {
          openChatProfile(chat);
        }
      }
    }
  }

  private void openChatProfile (TdApi.Chat chat) {
    ProfileController controller = new ProfileController(context, tdlib);
    controller.setShareCustomHeaderView(true);
    controller.setArguments(new ProfileController.Args(chat, /* threadInfo */ null, false));
    navigateTo(controller);
  }

  private void openChatProfile (long chatId) {
    tdlib.ui().openChatProfile(this, chatId, /* messageThread */ null, null);
  }

  @Override
  public boolean needAsynchronousAnimation () {
    return manager != null && !manager.isTotallyEmpty() && manager.getAdapter().getMessageCount() == 0;
  }

  @Override
  public long getAsynchronousAnimationTimeout (boolean fastAnimation) {
    // TGx101 (user 2026-10-20 12:24 «если долго не заходил в канал, первый переход — с пролагом», log 12:23:26: 0.17 s
    // waiting for the messages from the disk before the slide, up to 0.5–2 s allowed): the slide starts after 0.22 s at
    // most, the messages come in while it runs
    return Math.min(220L, super.getAsynchronousAnimationTimeout(fastAnimation));
  }

  private void openLinkedChat (boolean directMessages) {
    if (messageThread != null && messageThread.getChatId() != 0 && messageThread.getChatId() != messageThread.getContextChatId()) {
      tdlib.ui().openChat(this, messageThread.getChatId(), new TdlibUi.ChatOpenParameters().keepStack().removeDuplicates());
    } else {
      tdlib.ui().openLinkedChat(this, ChatId.toSupergroupId(getChatId()), directMessages, new TdlibUi.ChatOpenParameters().keepStack().removeDuplicates());
    }
  }

  private void manageGroup () {
    ProfileController controller = new ProfileController(context, tdlib);
    controller.setArguments(new ProfileController.Args(chat, /*messageThread*/ null, true));
    navigateTo(controller);
  }

  private void deleteThread () {
    if (messageThread == null)
      return;
    TdApi.Message message = messageThread.getOldestMessage();
    tdlib.getMessageProperties(message, properties -> {
      if (properties.canGetMessageThread && properties.canBeDeletedForAllUsers) {
        tdlib.deleteMessages(messageThread.getChatId(), new long[]{message.id}, true);
      }
    });
  }

  private void joinChat () {
    if (referrer != null) {
      org.thunderdog.challegram.Tgx101Diag.mark("join: chat bar by invite link, chat " + chat.id);
      tdlib.send(new TdApi.JoinChatByInviteLink(referrer.inviteLink), (chatJoinResult, error) -> {
        org.thunderdog.challegram.Tgx101Diag.mark("join: invite link → " + (error != null ? TD.toErrorString(error) : chatJoinResult.getClass().getSimpleName()));
        if (error != null || chatJoinResult.getConstructor() == TdApi.ChatJoinResultDeclined.CONSTRUCTOR) {
          tdlib.send(new TdApi.AddChatMember(chat.id, tdlib.myUserId(), 0), tdlib.tgx101JoinHandler("chat bar, add self", chat.id));
        }
      });
    } else {
      tdlib.send(new TdApi.AddChatMember(chat.id, tdlib.myUserId(), 0), tdlib.tgx101JoinHandler("chat bar, add self", chat.id));
    }
  }

  private boolean preventHideKeyboard;

  public void viewScheduledMessages (boolean force) {
    MessagesController c = new MessagesController(context, tdlib);
    boolean keyboardVisible = getKeyboardState();
    c.setArguments(new Arguments(openedFromChatList, chat, /* messageThread */ null, null, null, MessagesManager.HIGHLIGHT_MODE_NONE, null).setScheduled(true).setOpenKeyboard(keyboardVisible));
    if (force) {
      c.forceFastAnimationOnce();
    }
    if (keyboardVisible) {
      preventHideKeyboardOnBlur();
      preventHideKeyboard = true;
    }
    navigateTo(c);
  }

  public void viewMessagesFromSender (TdApi.MessageSender sender, boolean animated) {
    if (headerView != null) {
      headerView.openSearchMode(animated, false);
      onSetSearchMessagesSenderId(sender);
      onSetSearchFilteredShowMode(true);
      searchChatMessages(getLastMessageSearchQuery());
    }
  }

  @Override
  @SuppressWarnings("deprecation")
  public void onClick (View v) {
    final int viewId = v.getId();
    if (inPreviewMode) {
      if (viewId == R.id.btn_help) {
        context()
          .tooltipManager()
          .builder(v)
          .icon(R.drawable.baseline_info_24)
          .controller(this)
          .needBlink(true)
          .chatTextSize()
          .show(tdlib, tdlib.isChannel(chat.id) ? R.string.EventLogInfoDetailChannel : R.string.EventLogInfoDetail);
      } else if (viewId == R.id.btn_chatAction) {
        if (previewMode == PREVIEW_MODE_EVENT_LOG) {
          processChatAction();
        }
      } else if (viewId == R.id.btn_scroll) {
        scrollToUnreadOrStartMessage();
      }
    }
    if (viewId == R.id.btn_camera) {
      if (!showPhotoVideoRestriction(v)) {
        openInAppCamera(new CameraOpenOptions().anchor(v).noTrace(isSecretChat()));
      }
    } else if (viewId == R.id.btn_viewScheduled) {
      viewScheduledMessages(false);
    } else if (viewId == R.id.msg_bottomReply) {
      if (reply != null) {
        // (vivo video 2026-12-18 22:18 «почему не подсвечивается медиа по цитате?»): the quote over the field is a reply's
        // quote too — the message it answers lights up as from a quote in the chat (a photo inside its own picture)
        org.thunderdog.challegram.component.chat.MessagesManager.tgx101AllowFlashOnce(reply.toMessageId().getMessageId());
        highlightMessage(reply.toMessageId());
      }
    } else if (viewId == R.id.btn_mute) {
      if (chat != null) {
        tdlib.ui().toggleMute(this, chat.id, false, null);
      }
    } else if (viewId == R.id.btn_openLinkedChat) {
      openLinkedChat(false);
    } else if (viewId == R.id.btn_openDirectMessages) {
      openLinkedChat(true);
    } else if (viewId == R.id.btn_test) {
      bottomBar.setAction(R.id.btn_test_crash1, "try again", R.drawable.baseline_remove_circle_24, true);
    } else if (viewId == R.id.btn_test_crash1) {
      bottomBar.setAction(R.id.btn_test, "test", R.drawable.baseline_warning_24, true);
    } else if (viewId == R.id.btn_follow) {
      joinChat();
    } else if (viewId == R.id.btn_unpinAll) {
      dismissPinnedMessage();
    } else if (viewId == R.id.btn_applyWallpaper) {
      TdApi.BackgroundType newBackgroundType = getArgumentsStrict().wallpaperObject.type;

      if (newBackgroundType.getConstructor() == TdApi.BackgroundTypeWallpaper.CONSTRUCTOR && backgroundParamsView != null) {
        ((TdApi.BackgroundTypeWallpaper) newBackgroundType).isBlurred = backgroundParamsView.isBlurred();
      }

      tdlib().send(new TdApi.SetDefaultBackground(
        new TdApi.InputBackgroundRemote(getArgumentsStrict().wallpaperObject.id),
        newBackgroundType,
        Theme.isDark()
      ), (result, error) -> {
        if (result != null) {
          runOnUiThread(() -> {
            TGBackground bg = new TGBackground(tdlib(), result);
            tdlib.wallpaper().addBackground(bg, Theme.isDark());
            tdlib.settings().setWallpaper(bg, true, Theme.getWallpaperIdentifier());
            navigateBack();
          });
        }
      });
    } else if (viewId == R.id.btn_silent) {
      if (tdlib.isChannel(chat.id)) {
        boolean silent = silentButton.toggle();
        tdlib.send(new TdApi.ToggleChatDefaultDisableNotification(chat.id, silent), tdlib.typedOkHandler());
        int[] pos = new int[2];
        Views.getPosition(bottomWrap, pos);
        UI.showCustomToast(silentButton.getIsSilent() ? R.string.ChannelNotifyMembersInfoOff : R.string.ChannelNotifyMembersInfoOn, Toast.LENGTH_SHORT, pos[1] <= Screen.currentHeight() / 2 + Screen.dp(60f) ? -(contentView.getMeasuredHeight() - bottomWrap.getTop() + Screen.dp(14f)) : 0);
        if (inputView != null) {
          updateInputHint();
        }
      }
    } else if (viewId == R.id.btn_chatAction) {
      processChatAction();
    } else if (viewId == R.id.msg_emoji) {
      toggleEmojiKeyboard();
    } else if (viewId == R.id.msg_attach) {
      hideBottomHint();
      if (isEditingMessage() && editContext != null) {
        // TGx101 (4PDA report 2026-10-12 21:22, user 2026-10-13 «как в exteraGram или официальном»): while editing, the
        // paper clip replaces the message's photo / video / file instead of sending a new message
        if (tgx101CanReplaceMedia(editContext.message)) {
          onMessageMediaReplaceRequested(replyBarView, editContext.message);
        }
        return;
      }
      openMediaView(false, false);
    } else if (viewId == R.id.msg_send) {
      if (!leaveInlineMode()) {
        if (inputView != null && !isSelfChat() && !tdlib.hasPremium() && inputView.hasOnlyPremiumFeatures()) {
          showBottomHint(Strings.buildMarkdown(this, Lang.getString(R.string.MessageContainsPremiumFeatures), null), false);
        } else if (isEditingMessage()) {
          saveMessage(true);
        } else if (areScheduled) {
          tdlib.ui().showScheduleOptions(this, getChatId(), false, (modifiedSendOptions, disableMarkdown) -> send(modifiedSendOptions), null, null);
        } else {
          send(null);
        }
      }
    } else if (viewId == R.id.btn_scroll) {
      scrollToUnreadOrStartMessage();
    } else if (viewId == R.id.btn_mention) {
      manager.scrollToNextMention();
    } else if (viewId == R.id.btn_reaction) {
      manager.scrollToNextUnreadReaction();
    } else if (viewId == R.id.msg_command) {
      // FIXME: rely on some state, not on icon id
      if (lastCmdResource == R.drawable.deproko_baseline_bots_command_26) {
        onCommandClick();
      } else if (lastCmdResource == R.drawable.deproko_baseline_bots_keyboard_26 ||
        lastCmdResource == R.drawable.baseline_direction_arrow_down_24 ||
        lastCmdResource == R.drawable.baseline_keyboard_24) {
        toggleCommandsKeyboard();
      }
    } else if (viewId == R.id.btn_search_prev) {
      manager.moveToNextResult(false);
    } else if (viewId == R.id.btn_search_next) {
      manager.moveToNextResult(true);
    }
  }

  private boolean leaveInlineMode () {
    if (sendButton.inInlineMode()) {
      CharSequence currentUsername = inputView.getInlineSearchContext().getInlineUsername();
      if (currentUsername != null) {
        currentUsername = "@" + currentUsername + " ";
        if (inputView.getText().toString().equals(currentUsername.toString())) {
          inputView.setInput("", false, true);
        } else {
          inputView.setInput(currentUsername, true, true);
        }
      }
      return true;
    }
    return false;
  }

  private void send (TdApi.MessageSendOptions sendOptions) {
    send(sendOptions, true);
  }

  private void send (TdApi.MessageSendOptions sendOptions, boolean applyMarkdown) {
    if (tgx101Translating) {
      // the original must not go while its translation is on the way (mockup «Язык перевода и загрузка»)
      UI.showToast(R.string.Tgx101TranslateWait, android.widget.Toast.LENGTH_SHORT);
      return;
    }
    if (isEditingMessage()) {
      saveMessage(applyMarkdown);
    } else if (pendingAttachment != null) {
      sendPendingAttachment(sendOptions, applyMarkdown);
    } else if (tgx101Forward != null) {
      tgx101SendForward(sendOptions, applyMarkdown);
    } else if (tgx101Share != null) {
      tgx101SendShare(sendOptions, applyMarkdown);
    } else if (hasAttachedFiles()) {
      if (isSendingText) {
        return;
      }

      final TdApi.FormattedText caption = inputView != null ? inputView.getOutputText(applyMarkdown) : null;
      final TdApi.FormattedText typedText =
        inputView != null ? inputView.getOutputText(false) : null;
      final ArrayList<InlineResult<?>> selectedItems = attachedFiles.getCurrentItems();

      final ArrayList<MediaBottomFilesController.MusicEntry> musicEntries = new ArrayList<>();
      final ArrayList<String> files = new ArrayList<>();
      final ArrayList<String> fileNames = new ArrayList<>();

      for (InlineResult<?> result : selectedItems) {
        switch (result.getType()) {
          case InlineResult.TYPE_AUDIO: {
            musicEntries.add((MediaBottomFilesController.MusicEntry) ((InlineResultCommon) result).getTag());
            break;
          }
          case InlineResult.TYPE_DOCUMENT: {
            files.add(result.getId());
            fileNames.add(getFileName(result));
            break;
          }
        }
      }

      if (musicEntries.isEmpty() && files.isEmpty()) {
        return;
      }
      if (showAttachedFilesRestriction(musicEntries, files, fileNames, caption, sendOptions)) {
        return;
      }

      final List<TdApi.Message> sentMessages = new ArrayList<>(selectedItems.size());
      final ReplyInfo replyTo = getCurrentReplyId();
      final boolean[] isTimeout = new boolean[1];
      final long chatId = getChatId();
      final Arguments openedChat = getArguments();

      setIsSendingText(true);
      manager.setSentMessages(sentMessages);
      Runnable clearInputRunnable = () -> {
        if (getChatId() == chatId) {
          clearSentFiles(true, replyTo, selectedItems, typedText);
          UI.showToast(Lang.getString(R.string.SlowFileAccess), Toast.LENGTH_LONG);
          isTimeout[0] = true;
        }
      };

      UI.post(clearInputRunnable, MathUtils.clamp(50 * selectedItems.size(), 200, 500));

      final boolean musicReplies = files.isEmpty();
      final List<TdApi.Function<?>> music = musicEntries.isEmpty() ? null :
        getSendMusicFunctions(sendButton, musicEntries, true, musicReplies, caption, sendOptions);
      final boolean hasFilesAndMusic = !musicEntries.isEmpty() && !files.isEmpty();
      final TdApi.FormattedText fileCaption = hasFilesAndMusic ? null : caption;
      final boolean isSchedule = sendOptions != null && sendOptions.schedulingState != null;
      sendFiles(
        sendButton, files, fileNames, true, replyTo, fileCaption, sendOptions, music,
        functions -> {
          // Music isn't sent without the files that can't be: both stay in the input, or come back
          // to it while the chat is open as it was
          if (functions == null) {
            if (isTimeout[0]) {
              restoreRefusedFiles(openedChat, selectedItems, typedText);
            } else {
              clearSentFiles(false, replyTo, selectedItems, typedText);
            }
            UI.cancel(clearInputRunnable);
            return;
          }
          executeSendMessageFunctions(functions, sentMessages, isSchedule, done -> UI.post(() -> {
            if (!isTimeout[0] && getChatId() == chatId) {
              clearSentFiles(!sentMessages.isEmpty(), replyTo, selectedItems, typedText);
            } else if (!isTimeout[0]) {
              setIsSendingText(false);
            }
            UI.cancel(clearInputRunnable);
          }));
        }
      );
    } else {
      sendText(applyMarkdown, sendOptions);
    }
  }

  @Override
  public void onMoreItemPressed (int id) {
    if (tdlib.ui().processLeaveButton(this, null, getChatId(), id, null)) {
      return;
    }
    if (id == R.id.btn_tgx101SavedByChats) {
      tgx101ToggleSavedLook(); // the other look of Saved Messages («as chats» comes later — user 2026-10-21)
      return;
    }
    if (id == R.id.menu_btn_tgx101SavedSettings) {
      navigateTo(new Tgx101SavedSettingsController(context, tdlib));
      return;
    }
    if (id == R.id.btn_tgx101ChatBackground) {
      tgx101ShowChatBackgroundOptions();
      return;
    }
    if (id == R.id.btn_copyLink || id == R.id.btn_share) {
      tdlib.client().send(new TdApi.GetBackgroundUrl(getArgumentsStrict().wallpaperObject.name, TGBackground.makeBlurredBackgroundType(getArgumentsStrict().wallpaperObject.type, backgroundParamsView != null && backgroundParamsView.isBlurred())), result -> {
        if (result.getConstructor() == TdApi.HttpUrl.CONSTRUCTOR) {
          TdApi.HttpUrl url = (TdApi.HttpUrl) result;
          runOnUiThreadOptional(() -> {
            if (id == R.id.btn_copyLink) {
              UI.copyText(url.url, R.string.CopiedLink);
            } else {
              ShareController c = new ShareController(context(), tdlib());
              c.setArguments(new ShareController.Args(url.url));
              c.show();
              hideCursorsForInputView();
            }
          });
        }
      });
    } else if (id == R.id.btn_openLinkedChat) {
      openLinkedChat(false);
    } else if (id == R.id.btn_openDirectMessages) {
      openLinkedChat(true);
    } else if (id == R.id.btn_manageGroup) {
      manageGroup();
    } else if (id == R.id.btn_deleteThread) {
      deleteThread();
    } else if (id == R.id.btn_viewScheduled) {
      viewScheduledMessages(false);
    } else if (id == R.id.btn_sendScreenshotNotification) {
      UI.showToast("Sent screenshot notification", Toast.LENGTH_SHORT);
      tdlib.onScreenshotTaken((int) (System.currentTimeMillis() / 1000l));
    } else if (id == R.id.btn_debugShowHideBottomBar) {
      if (bottomButtonAction == BOTTOM_ACTION_NONE) {
        showBottomButton(BOTTOM_ACTION_TEST, 0, true);
      } else {
        hideBottomBar(true);
      }
    } else if (id == R.id.btn_chatFontSizeScale) {
      Settings.instance().toggleChatFontSizeScaling();
      manager.rebuildLayouts();
    } else if (id == R.id.btn_chatFontSizeReset) {
      Settings.instance().resetChatFontSize();
      updateFontSliderValue(fontSliderView);
      manager.rebuildLayouts();
    } else if (id == R.id.btn_botHelp || id == R.id.btn_botSettings) {
      if (chat != null) {
        if (tdlib.chatFullyBlocked(chat.id)) {
          tdlib.unblockSender(tdlib.sender(chat.id), tdlib.okHandler());
        }
        if (actionMode == ACTION_BOT_START) {
          hideActionButton();
        }
        sendText(id == R.id.btn_botHelp ? "/help" : "/settings", false, false, false, Td.newSendOptions());
      }
    } else if (id == R.id.btn_showPinnedMessage) {
      manager.restorePinnedMessage();
    } else if (id == R.id.btn_shareMyContact) {
      TdApi.User user = tdlib.myUser();
      if (user == null) {
        return;
      }
      showOptions(TD.getUserName(user) + ", " + Strings.formatPhone(user.phoneNumber), new int[] {R.id.btn_shareMyContact, R.id.btn_cancel}, new String[] {Lang.getString(R.string.ShareMyContactInfo), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.BLUE, OptionColor.NORMAL}, new int[] {R.drawable.baseline_contact_phone_24, R.drawable.baseline_cancel_24}, (itemView, id1) -> {
        if (id1 == R.id.btn_shareMyContact) {
          sendContact(tdlib.myUser(), true, Td.newSendOptions());
        }
        return true;
      });
    } else if (id == R.id.btn_reportChat) {
      reportChat(null, null);
    } else if (id == R.id.btn_phone_call) {
      // TGx101: after the ⋮ menu has closed — its fade-out over the opening call screen flickered
      tdlib.context().calls().makeCallDelayed(this, TD.getUserId(chat), null, Settings.instance().needOutboundCallsPrompt());
    } else if (id == R.id.btn_tgx101VideoCall) {
      long userId = TD.getUserId(chat);
      Runnable call = () -> {
        org.thunderdog.challegram.voip.Tgx101Video.requestVideoCall(userId);
        tdlib.context().calls().makeCallDelayed(this, userId, null, Settings.instance().needOutboundCallsPrompt()); // TGx101: after the menu closes
      };
      if (org.thunderdog.challegram.voip.Tgx101Video.hasCameraPermission()) {
        call.run();
      } else {
        context().requestCustomPermissions(new String[] {android.Manifest.permission.CAMERA}, (code, permissions, grantResults, grantCount) -> call.run());
      }
    } else if (id == R.id.btn_savedMessagesTags) {
      showSavedMessagesTags();
    } else if (id == R.id.btn_exportChat) {
      Tgx101ChatExport.start(this, chat);
    } else if (id == R.id.btn_tgx101VoiceChat) {
      if (chat.videoChat != null && chat.videoChat.groupCallId != 0) {
        Tgx101GroupCallController.join(this, chat.id, chat.videoChat.groupCallId, null);
      }
    } else if (id == R.id.btn_tgx101DeleteMine) {
      if (chat != null) tgx101DeleteMine(chat.id);
    } else if (id == R.id.btn_tgx101AutoDelete) {
      tgx101ShowAutoDelete();
    } else if (id == R.id.btn_tgx101ShowTopics) {
      Tgx101TopicsController.switchToTopics(this, chat);
    } else if (id == R.id.btn_tgx101VoiceChatStart) {
      Tgx101GroupCallController.start(this, chat.id);
    } else if (id == R.id.btn_translateWholeChat) {
      tgx101ToggleChatTranslation(false);
    } else if (id == R.id.btn_attachFromMenu) {
      hideBottomHint();
      if (isEditingMessage() && editContext != null) {
        // TGx101 (user video 2026-10-24 21:44 «прикрепить не работает»): while editing, the picked photo was kept as a
        // separate attachment and went out as a new message on save. A message with media gets it replaced; a text one
        // can't take media (Telegram doesn't allow it) — say so
        if (editContext.message.content.getConstructor() == TdApi.MessageText.CONSTRUCTOR) {
          UI.showToast(R.string.Tgx101EditNoMedia, android.widget.Toast.LENGTH_SHORT);
        } else {
          onMessageMediaReplaceRequested(replyBarView, editContext.message);
        }
      } else {
        openPendingAttachmentPicker();
      }
    } else if (id == R.id.btn_tgx101ChatProxy) {
      tgx101ShowChatProxy();
    } else if (id == R.id.btn_tgx101JumpToDate) {
      TGMessage bottom = manager.findBottomMessage();
      tgx101OpenCalendar(bottom != null ? bottom.getDate() : 0);
    } else if (id == R.id.btn_search) {
      if (manager.isReadyToSearch()) {
        openSearchMode();
      }
    } else if (id == R.id.btn_mute) {
      TdApi.ForumTopic topic = tgx101TopicState(getChatId());
      if (topic != null) {
        tdlib.ui().showTopicMuteOptions(this, chat.id, topic.info.forumTopicId, topic.notificationSettings, null);
      } else if (chat != null) {
        tdlib.ui().toggleMute(this, chat.id, false, null);
      }
    } else if (id == R.id.btn_tgx101TopicClose) {
      TdApi.ForumTopic topic = tgx101TopicState(getChatId());
      if (topic != null) tdlib.send(new TdApi.ToggleForumTopicIsClosed(chat.id, topic.info.forumTopicId, !topic.info.isClosed), tdlib.typedOkHandler());
    } else if (id == R.id.btn_tgx101NotifSound) {
      if (chat != null) tgx101ToggleChatSound(chat.id);
    } else if (id == R.id.btn_tgx101NotifOff) {
      tgx101SetMute(TdlibUi.MUTE_FOREVER);
    } else if (id == R.id.btn_tgx101NotifOn) {
      tgx101SetMute(0);
    } else if (id == R.id.btn_tgx101ChatMedia) {
      if (chat != null) {
        org.thunderdog.challegram.data.Tgx101ChatMedia.openSheet(this, chat.id);
      }
    } else if (id == R.id.btn_tgx101ChatNotifications) {
      if (chat != null) {
        SettingsNotificationController c = new SettingsNotificationController(context, tdlib);
        c.setArguments(new SettingsNotificationController.Args(chat.id));
        navigateTo(c);
      }
    }
  }

  private void reportChat (@Nullable MessageWithProperties[] messages, final @Nullable Runnable after) {
    TdApi.Message[] array;
    if (messages != null) {
      array = new TdApi.Message[messages.length];
      for (int i = 0; i < array.length; i++) {
        array[i] = messages[i].message;
      }
    } else {
      array = null;
    }
    TdlibUi.reportChat(this, getChatId(), array, null, after, true);
  }

  public static final int PREVIEW_MODE_NONE = 0;
  public static final int PREVIEW_MODE_WALLPAPER = 1;
  public static final int PREVIEW_MODE_FONT_SIZE = 2;
  public static final int PREVIEW_MODE_EVENT_LOG = 3;
  public static final int PREVIEW_MODE_SEARCH = 4;
  public static final int PREVIEW_MODE_WALLPAPER_OBJECT = 5;

  /** the chat opened by itself (at the end, at the unread, at the place left), not at a message asked for */
  private static boolean tgx101IsPlaceOfOpening (int highlightMode) {
    return highlightMode == MessagesManager.HIGHLIGHT_MODE_NONE || highlightMode == MessagesManager.HIGHLIGHT_MODE_UNREAD ||
      highlightMode == MessagesManager.HIGHLIGHT_MODE_UNREAD_NEXT || highlightMode == MessagesManager.HIGHLIGHT_MODE_POSITION_RESTORE;
  }

  @Override
  public boolean saveInstanceState (Bundle outState, String keyPrefix) {
    Arguments args = getArguments();
    if (args != null) {
      super.saveInstanceState(outState, keyPrefix);
      // a topic opened at its end (0) is kept with its place too, as one opened at the unread (1)
      final TdApi.ForumTopic topic = args.constructor <= 1 && args.searchFilter == null && args.chat != null ? tgx101TopicState(args.chat.id) : null;
      final int constructor = topic != null ? 1 : args.constructor;
      outState.putInt(keyPrefix + "type", constructor);
      outState.putLong(keyPrefix + "chat_id", args.chat != null ? args.chat.id : 0);
      outState.putString(keyPrefix + "chat_list", args.chatList != null ? TD.makeChatListKey(args.chatList) : "");
      if (args.messageThread != null) {
        args.messageThread.saveTo(outState, keyPrefix + "thread");
      }
      Td.put(outState, keyPrefix + "topicId", args.messageTopicId);
      Td.put(outState, keyPrefix + "filter_", args.searchFilter);
      if (constructor == 1 || constructor == 4) {
        int highlightMode = args.highlightMode;
        MessageId highlightMessageId = args.highlightMessageId;
        if (topic != null && tgx101IsPlaceOfOpening(highlightMode)) {
          // (night run 2026-12-24): the app closed by the system at the end of a topic came back where the topic had been
          // opened. After the last read one now: nothing came since — the end, something came — the first unread
          long readUpTo = topic.unreadCount > 0 ? topic.lastReadInboxMessageId : Math.max(topic.lastReadInboxMessageId, tgx101TopicLastId);
          if (readUpTo != 0) {
            highlightMode = MessagesManager.HIGHLIGHT_MODE_UNREAD;
            highlightMessageId = new MessageId(args.chat.id, readUpTo);
          }
        }
        org.thunderdog.challegram.Tgx101Diag.mark("place kept for a restart: mode " + highlightMode + ", msg " + (highlightMessageId != null ? highlightMessageId.getMessageId() >> 20 : 0) + ", opened with " + args.highlightMode + ", topic " + (topic != null ? "last " + (tgx101TopicLastId >> 20) + " read " + (topic.lastReadInboxMessageId >> 20) + " unread " + topic.unreadCount : "—"));
        outState.putInt(keyPrefix + "mode", highlightMode);
        if (highlightMessageId != null) {
          outState.putLong(keyPrefix + "message_id", highlightMessageId.getMessageId());
          outState.putLong(keyPrefix + "message_chat_id", highlightMessageId.getChatId());
        }
      }
      if (args.constructor == 2) {
        outState.putInt(keyPrefix + "mode", args.previewMode);
      }
      if (args.constructor == 3 || args.constructor == 4) {
        outState.putString(keyPrefix + "query", args.searchQuery);
        Td.put(outState, keyPrefix + "sender_", args.searchSender);
      }
      outState.putBoolean(keyPrefix + "scheduled", args.areScheduled);
      return true;
    }
    return false;
  }

  @Override
  public boolean restoreInstanceState (Bundle in, String keyPrefix) {
    int constructor = in.getInt(keyPrefix + "type", 0);
    long chatId = in.getLong(keyPrefix + "chat_id", 0);
    TdApi.Chat chat = tdlib.chatSync(chatId);
    if (chatId != 0 && chat == null)
      return false;
    TdApi.ChatList chatList = TD.chatListFromKey(in.getString(keyPrefix + "chat_list", null));
    ThreadInfo messageThread = ThreadInfo.restoreFrom(tdlib, in, keyPrefix + "thread");
    TdApi.MessageTopic topicId = Td.restoreMessageTopic(in, keyPrefix + "topicId");
    if (messageThread == ThreadInfo.INVALID)
      return false;
    TdApi.SearchMessagesFilter filter = Td.restoreSearchMessagesFilter(in, keyPrefix + "filter_");
    Arguments args = null;
    switch (constructor) {
      case 0: {
        args = new Arguments(tdlib, chatList, chat, messageThread, topicId, filter);
        break;
      }
      case 1: {
        int highlightMode = in.getInt(keyPrefix + "mode", 0);
        long highlightMessageId = in.getLong(keyPrefix + "message_id", 0);
        long highlightMessageChatId = in.getLong(keyPrefix + "message_chat_id", 0);
        MessageId place = highlightMessageId != 0 ? new MessageId(highlightMessageChatId, highlightMessageId) : null;
        if (chat != null && topicId == null && filter == null && tgx101IsPlaceOfOpening(highlightMode)) {
          // a whole chat: decided anew, as when it is opened — it was read further since, or something came
          highlightMode = MessagesManager.getAnchorHighlightMode(tdlib.id(), chat, messageThread);
          place = MessagesManager.getAnchorMessageId(tdlib.id(), chat, messageThread, highlightMode);
        }
        org.thunderdog.challegram.Tgx101Diag.mark("place after a restart: mode " + highlightMode + ", msg " + (place != null ? place.getMessageId() >> 20 : 0) + ", topic " + (topicId != null));
        args = new Arguments(chatList, chat, messageThread, topicId, place, highlightMode, filter);
        break;
      }
      case 2: {
        int previewMode = in.getInt(keyPrefix + "mode", 0);
        args = new Arguments(previewMode, chatList, chat);
        break;
      }
      case 3: {
        String query = in.getString(keyPrefix + "query", null);
        TdApi.MessageSender sender = Td.restoreMessageSender(in, keyPrefix + "sender_");
        args = new Arguments(chatList, chat, query, sender, filter);
        break;
      }
      case 4: {
        String query = in.getString(keyPrefix + "query", null);
        TdApi.MessageSender sender = Td.restoreMessageSender(in, keyPrefix + "sender_");
        int highlightMode = in.getInt(keyPrefix + "mode", 0);
        long highlightMessageId = in.getLong(keyPrefix + "message_id", 0);
        long highlightMessageChatId = in.getLong(keyPrefix + "message_chat_id", 0);
        args = new Arguments(chatList, chat, query, sender, filter, highlightMessageId != 0 ? new MessageId(highlightMessageChatId, highlightMessageId) : null, highlightMode);
        break;
      }
    }
    if (args != null) {
      super.restoreInstanceState(in, keyPrefix);
      args.areScheduled = in.getBoolean(keyPrefix + "scheduled", false);
      setArguments(args);
      return true;
    }
    return false;
  }

  public static class Arguments {
    private final int constructor;

    public final TdApi.Chat chat;
    public final TdApi.ChatList chatList;
    public final MessageId highlightMessageId;
    public final int highlightMode;

    public final boolean inPreviewMode;
    public final int previewMode;

    public MessageId foundMessageId;
    public @Nullable String searchQuery;
    public TdApi.MessageSender searchSender;
    public TdApi.SearchMessagesFilter searchFilter;
    public @Nullable TdApi.ReactionType savedMessagesTag;
    public @Nullable String savedMessagesTagLabel;

    public boolean areScheduled, openKeyboard;

    public final @Nullable ThreadInfo messageThread;
    public final @Nullable TdApi.MessageTopic messageTopicId;

    public Referrer referrer;
    public TdApi.InternalLinkTypeVideoChat videoChatOrLiveStreamInvitation;
    public TdApi.FormattedText fillDraft;
    public boolean startCall;

    public long eventLogUserId;

    public @Nullable TdApi.Background wallpaperObject;

    public Arguments (Tdlib tdlib, TdApi.ChatList chatList, TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable TdApi.MessageTopic messageTopicId, TdApi.SearchMessagesFilter filter) {
      this.constructor = 0;
      this.chatList = chatList;
      this.chat = chat;
      this.messageThread = messageThread;
      this.messageTopicId = messageTopicId;
      if (messageThread == null && messageTopicId instanceof TdApi.MessageTopicForum) {
        // one topic: the whole group's unread say nothing about it, it opened somewhere in the middle — its end
        this.highlightMode = MessagesManager.HIGHLIGHT_MODE_NONE;
        this.highlightMessageId = null;
      } else {
        this.highlightMode = MessagesManager.getAnchorHighlightMode(tdlib.id(), chat, messageThread);
        this.highlightMessageId = MessagesManager.getAnchorMessageId(tdlib.id(), chat, messageThread, highlightMode);
      }
      this.searchFilter = filter;

      this.inPreviewMode = false;
      this.previewMode = 0;
    }

    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable TdApi.MessageTopic messageTopicId, MessageId highlightMessageId, int highlightMode, TdApi.SearchMessagesFilter filter) {
      this.constructor = 1;
      this.chatList = chatList;
      this.chat = chat;
      this.messageThread = messageThread;
      this.messageTopicId = messageTopicId;
      this.highlightMessageId = highlightMessageId;
      this.highlightMode = highlightMode;
      this.searchFilter = filter;

      this.inPreviewMode = false;
      this.previewMode = 0;
    }

    public Arguments (int previewMode, TdApi.ChatList chatList, TdApi.Chat chat) {
      this.constructor = 2;
      this.previewMode = previewMode;
      this.chat = chat;
      this.chatList = chatList;
      this.messageThread = null;
      this.messageTopicId = null;

      this.inPreviewMode = true;
      this.highlightMode = MessagesManager.HIGHLIGHT_MODE_NONE;
      this.highlightMessageId = null;
    }

    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, @Nullable String query, @Nullable TdApi.MessageSender sender, @Nullable TdApi.SearchMessagesFilter filter) {
      this.constructor = 3;
      this.chat = chat;
      this.chatList = chatList;
      this.messageThread = null;
      this.messageTopicId = null;
      this.searchQuery = query;
      this.searchSender = sender;
      this.searchFilter = filter;

      this.inPreviewMode = true;
      this.previewMode = PREVIEW_MODE_SEARCH;
      this.highlightMode = 0;
      this.highlightMessageId = null;
    }

    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, @Nullable String query, @Nullable TdApi.MessageSender sender, @Nullable TdApi.SearchMessagesFilter filter,  MessageId highlightMessageId, int highlightMode) {
      this.constructor = 4;
      this.chat = chat;
      this.chatList = chatList;
      this.messageThread = null;
      this.messageTopicId = null;
      this.searchQuery = query;
      this.searchSender = sender;
      this.searchFilter = filter;

      this.inPreviewMode = true;
      this.previewMode = PREVIEW_MODE_SEARCH;
      this.highlightMessageId = highlightMessageId;
      this.highlightMode = highlightMode;
    }

    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable TdApi.MessageTopic messageTopicId, MessageId highlightMessageId, int highlightMode, TdApi.SearchMessagesFilter filter, MessageId foundMessageId, String globalSearchQuery) {
      this.constructor = 5;
      this.chatList = chatList;
      this.chat = chat;
      this.messageThread = messageThread;
      this.messageTopicId = messageTopicId;
      this.highlightMessageId = highlightMessageId;
      this.highlightMode = highlightMode;
      this.searchFilter = filter;

      this.foundMessageId = foundMessageId;
      this.searchQuery = globalSearchQuery;

      this.inPreviewMode = false;
      this.previewMode = 0;
    }

    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, @Nullable TdApi.MessageSender sender) {
      this.constructor = 6;
      this.chatList = chatList;
      this.chat = chat;
      this.highlightMessageId = null;
      this.highlightMode = 0;
      this.searchSender = sender;
      this.inPreviewMode = false;
      this.previewMode = 0;
      this.messageThread = null;
      this.messageTopicId = null;
    }

    public Arguments referrer (Referrer referrer) {
      this.referrer = referrer;
      return this;
    }

    public Arguments setSavedMessagesTag (TdApi.ReactionType tag, String label) {
      this.savedMessagesTag = tag;
      this.savedMessagesTagLabel = label;
      return this;
    }

    public Arguments setScheduled (boolean areScheduled) {
      if (areScheduled && messageThread != null) {
        throw new IllegalArgumentException();
      }
      this.areScheduled = areScheduled;
      return this;
    }

    public Arguments fillDraft (@Nullable TdApi.FormattedText fillDraft) {
      this.fillDraft = !Td.isEmpty(fillDraft) ? fillDraft : null;
      return this;
    }

    public Arguments startCall (boolean startCall) {
      this.startCall = startCall;
      return this;
    }

    public Arguments setOpenKeyboard (boolean openKeyboard) {
      this.openKeyboard = openKeyboard;
      return this;
    }

    public Arguments setWallpaperObject (TdApi.Background wallpaperObject) {
      this.wallpaperObject = wallpaperObject;
      return this;
    }

    public Arguments voiceChatInvitation (TdApi.InternalLinkTypeVideoChat voiceChatInvitation) {
      this.videoChatOrLiveStreamInvitation = voiceChatInvitation;
      return this;
    }

    public Arguments eventLogUserId (long eventLogUserId) {
      this.eventLogUserId = eventLogUserId;
      return this;
    }
  }

  public static class Referrer {
    public final String inviteLink;

    public Referrer (String inviteLink) {
      this.inviteLink = inviteLink;
    }
  }

  public boolean areScheduledOnly () {
    return areScheduled;
  }

  private boolean inPreviewMode;
  private int previewMode;
  private @Nullable MessageId foundMessageId;
  private @Nullable MessageId searchFromUserMessageId;
  private @Nullable String previewSearchQuery;
  private TdApi.MessageSender previewSearchSender;
  private TdApi.SearchMessagesFilter previewSearchFilter;

  /** TGx101: the list of a chat's pinned messages (a chat shown through the «pinned» filter) */
  public boolean tgx101IsPinnedList () {
    return previewSearchFilter != null && Td.isPinnedFilter(previewSearchFilter);
  }

  /**
   * TGx101 (user 2026-11-21 «в списке закреплённых, когда есть цитата, нажимаешь на неё — должен открываться чат с этой
   * цитатой»): the quoted message isn't in the pinned list — back to the chat under it, the quote shown there; a chat
   * opened from elsewhere opens at it
   */
  public void tgx101OpenFromPinnedList (MessageId target) {
    ViewController<?> under = previousStackItem();
    if (under instanceof MessagesController && ((MessagesController) under).getChatId() == target.getChatId() && !((MessagesController) under).tgx101IsPinnedList()) {
      final MessagesController chatUnder = (MessagesController) under;
      navigateBack();
      UI.post(() -> {
        if (!chatUnder.isDestroyed()) chatUnder.highlightMessage(target);
      }, 320);
      return;
    }
    tdlib.ui().openMessage(this, target.getChatId(), target, null);
  }
  private ThreadInfo messageThread;
  private TdApi.MessageTopic messageTopicId;
  private boolean areScheduled;
  private Referrer referrer;
  private TdApi.InternalLinkTypeVideoChat voiceChatInvitation;
  private boolean needStartCall;
  private TdApi.FormattedText fillDraft;
  private boolean openKeyboard;

  public boolean inWallpaperMode () {
    return inPreviewMode && (previewMode == PREVIEW_MODE_WALLPAPER || previewMode == PREVIEW_MODE_WALLPAPER_OBJECT);
  }

  public boolean inWallpaperPreviewMode () {
    return inPreviewMode && previewMode == PREVIEW_MODE_WALLPAPER_OBJECT;
  }

  public boolean inPreviewMode () {
    return inPreviewMode;
  }

  public boolean inTextSizeMode () {
    return inPreviewMode && previewMode == PREVIEW_MODE_FONT_SIZE;
  }

  private long linkedChatId;

  public void setArguments (Arguments args) {
    super.setArguments(args);

    this.chat = args.chat;
    this.customBotPlaceholder = null;
    this.customCaptionPlaceholder = null;
    this.messageThread = args.messageThread;
    this.messageTopicId = args.messageTopicId;
    tgx101ResetTopic();
    this.openedFromChatList = args.chatList;
    this.linkedChatId = 0;
    this.areScheduled = args.areScheduled;
    this.referrer = args.referrer;
    this.voiceChatInvitation = args.videoChatOrLiveStreamInvitation;
    this.needStartCall = args.startCall;
    this.previewSearchQuery = args.searchQuery;
    this.previewSearchSender = args.searchSender;
    this.previewSearchFilter = args.searchFilter;
    this.savedMessagesTag = args.savedMessagesTag;
    this.savedMessagesTagLabel = args.savedMessagesTagLabel;
    this.manager.setSavedMessagesTag(args.savedMessagesTag);
    this.manager.setHighlightMessageId(args.highlightMessageId, args.highlightMode);
    this.inPreviewMode = args.inPreviewMode;
    this.previewMode = args.previewMode;
    this.openKeyboard = args.openKeyboard;
    this.foundMessageId = args.foundMessageId;
    this.fillDraft = args.fillDraft;

    if (contentView != null) {
      updateView();
    }
  }

  private boolean isEventLog () {
    return inPreviewMode && previewMode == PREVIEW_MODE_EVENT_LOG;
  }

  private boolean ignoreDraftLoad;
  private Object itemToShare;

  public void setShareItem (Object shareItem) {
    this.itemToShare = shareItem;
    this.ignoreDraftLoad = shareItem != null && shouldIgnoreDraftLoad(shareItem);
  }

  private static boolean shouldIgnoreDraftLoad (Object object) {
    return object instanceof TGSwitchInline;
  }

  private void shareItem () {
    if (itemToShare != null) {
      shareItem(itemToShare);
      itemToShare = null;
    }
  }

  public void shareItem (Object item) {
    if (item instanceof InlineResultButton) {
      if (!hasSendBasicMessagePermission()) {
        return;
      }
      processSwitchPm((InlineResultButton) item);
      return;
    }

    if (item instanceof TGSwitchInline) {
      if (!hasSendBasicMessagePermission()) {
        return;
      }
      if (inputView != null) {
        inputView.setInput(item.toString(), true, false);
      }
      return;
    }

    if (item instanceof String) {
      sendText((String) item, false, false, false, Td.newSendOptions());
      return;
    }

    if (item instanceof TdApi.User) {
      sendContact((TdApi.User) item, true, Td.newSendOptions());
      return;
    }

    if (item instanceof TGBotStart) {
      TGBotStart start = (TGBotStart) item;

      if (start.isGame()) {
        ReplyInfo replyInfo = getCurrentReplyId();
        TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          getInputSuggestedPostInfo(replyInfo),
          obtainSilentMode()
        );
        tdlib.sendMessage(chat.id, topicId, null, sendOptions, new TdApi.InputMessageGame(start.getUserId(), start.getArgument()));
        return;
      } else if (start.useDeepLinking()) {
        if (!ChatId.isUserChat(chat.id) || start.ignoreExplicitUserInteraction()) {
          tdlib.sendBotStartMessage(start.getUserId(), chat.id, start.getArgument());
        } else {
          showActionBotButton(start.getArgument());
        }
        return;
      } else if (ChatId.isPrivate(chat.id)) {
        return;
      }

      tdlib.client().send(new TdApi.AddChatMember(chat.id, ((TGBotStart) item).getUserId(), 0), object -> {
        if (object.getConstructor() != TdApi.Ok.CONSTRUCTOR) {
          UI.showToast("Bot is already in chat", Toast.LENGTH_SHORT);
        }
      });

      return;
    }

    if (item instanceof TdApi.Message) {
      forwardMessage((TdApi.Message) item);
      return;
    }

    if (item instanceof TdApi.Audio) {
      sendAudio((TdApi.Audio) item, false);
      return;
    }
  }

  public void reloadData () {
    manager.loadFromStart();
  }

  private CancellableResultHandler adminsHandler;

  private void updateView () {
    if (selectedMessageIds != null) {
      clearSelectedMessageIds();
    }

    if (sendButton != null) {
      sendButton.getSlowModeCounterController(tdlib).setCurrentChat(getChatId());
      sendButton.getSlowModeCounterController(tdlib).setSlowModeCounterUpdateListener(this::onSlowModeCounterUpdate);
    }
    if (messageSenderButton != null) {
      messageSenderButton.setInSlowMode(tdlib.inSlowMode(getChatId()));
    }
    clearSwitchPmButton();
    clearReply();
    canSendMessageToUser = null;

    resetEditState();
    forceHideToast();
    topBar.hideAll(false);

    resetSearchControls();
    updateSelectMessageSenderInterface(false);
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.dismiss();
    }

    tdlib.ui().updateTTLButton(R.id.menu_secretChat, headerView, chat, true);
    messagesView.setMessageAnimatorEnabled(false);
    // messagesView.showDateForcely();

    if (botHelper != null) {
      botHelper.destroy();
      botHelper = null;
    }
    if (liveLocation != null) {
      liveLocation.destroy();
      liveLocation = null;
    }

    if (previewMode == PREVIEW_MODE_NONE) {
      updateForcedSubtitle(); // must be called before calling headerCell.setChat
      headerCell.setCallback(areScheduled ? null : this);
    }
    TdApi.Chat headerChat = messageThread != null ? tdlib.chatSync(messageThread.getContextChatId()) : null;
    headerCell.setChat(tdlib, headerChat != null ? headerChat : chat, messageThread);
    Tgx101TopicsController.bindTopicHeader(this, headerCell, chat, messageTopicId); // TGx101: topic name in forum topics
    tgx101LoadTopicDraft();
    if (tgx101TopicsItem != null) {
      // the group with topics opened as one feed: the switch back to its topics
      // (crash 2026-10-22, 0.2.240): the chat screen made ahead has no chat yet
      boolean feed = chat != null && previewMode == PREVIEW_MODE_NONE && !areScheduled && messageThread == null && messageTopicId == null && tdlib.isForum(chat.id);
      tgx101TopicsSwitch.setFeed(true, false);
      topBar.setItemVisible(tgx101TopicsItem, false, false); // (user 2026-11-08 23:13): the strip isn't needed in the feed at all, not even folding away
      if (feed) Tgx101TopicsController.prefetch(tdlib, chat.id); // «Topics» then opens at once
      tgx101NeedTopicsUnder = feed && chat.id != tgx101NoTopicsUnderChatId;
      if (chat != null && chat.id == tgx101NoTopicsUnderChatId) tgx101NoTopicsUnderChatId = 0;
      tgx101FeedNow = feed;
      if (tgx101TopicsButton != null) tgx101TopicsButton.setVisibility(View.GONE);
      tgx101HeaderRight = Screen.dp(feed ? 97f : 49f);
      headerCell.setInnerMargins(Screen.dp(56f), tgx101HeaderRight); // (user's screenshot 2026-11-08 22:30): the name ran under «Topics»
      tgx101UpdateHeaderRoom();
      if (feed) {
        // (mockup Б, 1 and 2): the strip shows where it was, then folds away while «Topics» comes up in the header — the eye
        // sees where it went; the first time a hint says it once
        final long chatId = chat.id;
        UI.post(() -> {
          if (isDestroyed() || chat == null || chat.id != chatId || !tgx101FeedNow) return;
          if (tgx101TopicsButton != null) {
            tgx101TopicsButton.setVisibility(View.VISIBLE);
            tgx101TopicsButton.setScaleX(.4f);
            tgx101TopicsButton.setScaleY(.4f);
            tgx101TopicsButton.setAlpha(0f);
            tgx101TopicsButton.animate().scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(120).setDuration(260)
              .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
            if (!Settings.instance().tgx101TopicsButtonHintShown()) {
              Settings.instance().setTgx101TopicsButtonHintShown();
              tgx101TopicsButton.postDelayed(() -> {
                if (!isDestroyed() && tgx101TopicsButton.isShown()) {
                  context().tooltipManager().builder(tgx101TopicsButton).show(tdlib, Lang.getString(R.string.Tgx101TopicsButtonHint)).hideDelayed(4000, java.util.concurrent.TimeUnit.MILLISECONDS);
                }
              }, 450);
            }
          }
        }, 450);
      }
    }

    if (inPreviewMode) {
      switch (previewMode) {
        case PREVIEW_MODE_EVENT_LOG:
          showActionButton(R.string.Settings, ACTION_EVENT_LOG_SETTINGS);
          manager.openEventLog(chat);
          messagesView.setItemAnimator(new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 120l));
          if (getArgumentsStrict().eventLogUserId != 0 && headerCell != null) {
            manager.applyEventLogFilters(new TdApi.ChatEventLogFilters(true, true, true, true, true, true, true, true, true, true, true, true, true, true, true), new long[] { getArgumentsStrict().eventLogUserId });
          }
          break;
        case PREVIEW_MODE_SEARCH:
          manager.openSearch(chat, previewSearchQuery, previewSearchSender, previewSearchFilter);
          updateBottomBar(false);
          break;
        default:
          manager.loadPreview();
          break;
      }
      return;
    }

    setLockFocusView(chat != null && tdlib.canSendBasicMessage(chat) ? inputView : null, false);

    if (chat == null) {
      return;
    }
    if (chat.messageSenderId != null) {
      getChatAvailableMessagesSenders(null);
    }
    if (inputView != null) {
      // inputView.setIgnoreAnyChanges(true);
      boolean enabled = !isInputLess();
      if (inputView.isEnabled() != enabled) {
        inputView.setEnabled(enabled);
      }
      if (enabled) {
        inputView.setNoPersonalizedLearning(Settings.instance().needsIncognitoMode(chat));
      }
    }

    TdApi.DraftMessage draftMessage = null;
    if (tdlib.canSendBasicMessage(chat)) {
      draftMessage = getDraftMessage();
      if (!Td.isEmpty(fillDraft)) {
        if (Td.isEmpty(draftMessage) /*allow dropping replyTo*/) {
          draftMessage = new TdApi.DraftMessage(
            null,
            0,
            new TdApi.DraftMessageContentText(fillDraft, null),
            0,
            null
          );
        } else if (!Td.equalsTo(Td.textContent(draftMessage), fillDraft)) {
          promptDraftPrefillOnFocus = true;
        }
      }
      TdApi.InputMessageReplyTo replyTo = draftMessage != null ? draftMessage.replyTo : null;
      if (replyTo != null && replyTo.getConstructor() != TdApi.InputMessageReplyToStory.CONSTRUCTOR) {
        if (!ignoreDraftLoad) {
          forceDraftReply(replyTo);
        }
      }
      updateSilentButton(tdlib.isChannel(chat.id));
    }
    if (!inPreviewMode && !isInForceTouchMode()) {
      checkActionBar();
      tgx101TranslateBarOffered = tgx101TranslateBarHidden = false; // per chat opening
      tgx101DetectedLanguage = null;
      tgx101TranslateUndo = null;
      tgx101CheckTranslateBar(false);
      tgx101ScheduleTranslationOffer();
      checkJoinRequests(chat.pendingJoinRequests);
      if (tgx101VoiceBar != null) tgx101VoiceBar.setVideoChat(chat.id, messageThread == null ? chat.videoChat : null);
      checkCanSendMessagesToUser(true);
    }
    if (inputView != null) {
      // a forum topic never takes the group's own draft (chat.draftMessage) — its own, or an empty field
      TdApi.DraftMessageContent forceDraft = draftMessage != null ? draftMessage.content : messageThread == null && tgx101InForumTopic() ? new TdApi.DraftMessageContentText(new TdApi.FormattedText("", new TdApi.TextEntity[0]), null) : null;
      inputView.setChat(chat, messageThread, forceDraft, getCustomInputPlaceholder(), silentButton != null && silentButton.getIsSilent());
      tgx101RestoreTyped();
    }
    ignoreDraftLoad = false;
    discardAttachedFiles(false);
    updateBottomBar(false);

    closeCommandsKeyboard(false);

    if (previewSearchSender == null) {
      org.thunderdog.challegram.data.Tgx101BlockedSenders.refresh(tdlib, false); // TGx101: «Hide messages from blocked»
      manager.openChat(chat, messageThread, messageTopicId, previewSearchFilter, this, areScheduled, !inPreviewMode && !isInForceTouchMode());
    }
    // TGx101 (4PDA ausypher 2026-10-19 «перевод будет, но кнопка исчезнет»): the check above ran before the manager
    // knew this chat's saved translation — the previous chat's (often none) hid the button; asked again now it does
    if (!inPreviewMode && !isInForceTouchMode()) tgx101CheckTranslateBar(false);

    updateShadowColor();
    if (scheduleButton != null && scheduleButton.setVisible(messageThread == null && tdlib.chatHasScheduled(chat.id))) {
      attachButtons.updatePivot();
    }

    // Preloading data so profile will not jump when opening
    switch (chat.type.getConstructor()) {
      case TdApi.ChatTypePrivate.CONSTRUCTOR:
      case TdApi.ChatTypeSecret.CONSTRUCTOR: {
        tdlib.cache().userFull(TD.getUserId(chat));
        break;
      }
      case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
        tdlib.cache().basicGroupFull(ChatId.toBasicGroupId(chat.id));
        break;
      }
      case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
        tdlib.cache().supergroupFull(ChatId.toSupergroupId(chat.id));
        break;
      }
    }

    // Loading bot information after the messages to display them faster

    boolean isMultiChat = tdlib.isMultiChat(chat.id);

    if (isMultiChat || tdlib.isBotChat(chat)/* || (TGUtils.isChannel(chat) && TGUtils.hasWritePermission(chat))*/) {
      updateCommandButton(R.drawable.deproko_baseline_bots_command_26);
      updateCommandButton(false);
      botHelper = new BotHelper(this, chat);
    } else {
      updateCommandButton(0);
      botHelper = null;
    }

    liveLocation = new LiveLocationHelper(context, tdlib, chat.id, getMessageTopicId(), liveLocationView, false, this);
    liveLocation.init();

    if (inputView != null) {
      inputView.setCommandListProvider(botHelper);
      // inputView.setIgnoreAnyChanges(false);
    }

    final long chatId = getChatId();
    tdlib.client().send(new TdApi.GetChatAdministrators(chatId), adminsHandler = new CancellableResultHandler() {
      @Override
      public void processResult (TdApi.Object object) {
        if (object.getConstructor() == TdApi.ChatAdministrators.CONSTRUCTOR) {
          tdlib.ui().post(() -> {
            if (!isCancelled()) {
              if (getChatId() == chatId) {
                manager.setChatAdmins((TdApi.ChatAdministrators) object);
              }
            }
          });
        }
      }
    });

    if (emojiLayout != null) {
      emojiLayout.setAllowPremiumFeatures(isSelfChat());
    }

    updateCounters(false);
    checkRestriction();
    checkLinkedChat();
  }

  public void updateShadowColor () {
    if (bottomShadowView != null) {
      bottomShadowView.setColorId(manager.useBubbles() ? ColorId.bubble_chatSeparator : ColorId.chatSeparator);
    }
  }

  private void cancelAdminsRequest () {
    if (adminsHandler != null) {
      adminsHandler.cancel();
      adminsHandler = null;
    }
  }

  private void updateCounters (boolean animated) {
    if (chat != null) {
      if (messageThread != null) {
        int unreadCount;
        if (messageThread.hasUnreadMessages(chat) && !areScheduledOnly()) {
          unreadCount = messageThread.getUnreadMessageCount() != ThreadInfo.UNKNOWN_UNREAD_MESSAGE_COUNT ? messageThread.getUnreadMessageCount() : Tdlib.CHAT_MARKED_AS_UNREAD;
        } else {
          unreadCount = 0;
        }
        setUnreadCountBadge(unreadCount, animated);
        setMentionCountBadge(0);
        setReactionCountBadge(0);
      } else if (messageTopicId instanceof TdApi.MessageTopicForum) {
        tgx101UpdateForumTopicCounters(animated); // TGx101: a forum topic counts its own unread messages, not the whole chat's
      } else {
        setUnreadCountBadge(chat.unreadCount, true);
        setMentionCountBadge(chat.unreadMentionCount);
        setReactionCountBadge(chat.unreadReactionCount);
      }
      if (bottomButtonAction == BOTTOM_ACTION_TOGGLE_MUTE) {
        showBottomButton(bottomButtonAction, 0, animated);
      }
    }
  }

  private @Nullable String tgx101CountersAsked; // UI thread
  private boolean tgx101CountersAgain;

  private void tgx101UpdateForumTopicCounters (boolean animated) {
    final TdApi.Chat chat = this.chat;
    if (chat == null || !(messageTopicId instanceof TdApi.MessageTopicForum)) return;
    final int forumTopicId = ((TdApi.MessageTopicForum) messageTopicId).forumTopicId;
    // each message read on the way asked anew, dozens a second in a long topic: one at a time, and once more after it
    final String asking = chat.id + ":" + forumTopicId;
    if (asking.equals(tgx101CountersAsked)) {
      tgx101CountersAgain = true;
      return;
    }
    tgx101CountersAsked = asking;
    tgx101CountersAgain = false;
    TdApi.GetForumTopic request = new TdApi.GetForumTopic();
    request.chatId = chat.id;
    request.forumTopicId = forumTopicId;
    tdlib.send(request, (topic, error) -> runOnUiThreadOptional(() -> {
      if (asking.equals(tgx101CountersAsked)) {
        UI.post(() -> {
          if (!asking.equals(tgx101CountersAsked)) return;
          tgx101CountersAsked = null;
          if (tgx101CountersAgain && !isDestroyed()) tgx101UpdateForumTopicCounters(true);
        }, 250);
      }
      if (topic == null || this.chat == null || this.chat.id != chat.id || !(messageTopicId instanceof TdApi.MessageTopicForum) || ((TdApi.MessageTopicForum) messageTopicId).forumTopicId != forumTopicId) return;
      tgx101ApplyTopic(topic);
      setUnreadCountBadge(areScheduledOnly() ? 0 : topic.unreadCount, animated);
      setMentionCountBadge(topic.unreadMentionCount);
      setReactionCountBadge(topic.unreadReactionCount);
    }));
  }

  @Override
  public void onForumTopicUpdated (long chatId, long messageThreadId, boolean isPinned, long lastReadInboxMessageId, long lastReadOutboxMessageId, TdApi.ChatNotificationSettings notificationSettings) {
    // TGx101: messages read in this forum topic → the arrow counter goes down
    tdlib.ui().post(() -> {
      if (getChatId() == chatId && messageTopicId instanceof TdApi.MessageTopicForum && ((TdApi.MessageTopicForum) messageTopicId).forumTopicId == messageThreadId) {
        TdApi.ForumTopic topic = tgx101Topic;
        if (topic != null) {
          topic.lastReadInboxMessageId = Math.max(topic.lastReadInboxMessageId, lastReadInboxMessageId);
          topic.notificationSettings = notificationSettings;
          if (headerCell != null) headerCell.setShowMute(!tgx101NotificationsOn());
        }
        updateCounters(true);
      }
    });
  }

  @Override
  public void onForumTopicInfoChanged (TdApi.ForumTopicInfo info) {
    tdlib.ui().post(() -> {
      TdApi.ForumTopic topic = tgx101TopicState(info.chatId);
      if (topic == null || topic.info.forumTopicId != info.forumTopicId || isDestroyed()) return;
      boolean closedChanged = topic.info.isClosed != info.isClosed;
      topic.info = info;
      if (headerCell != null) Tgx101TopicsController.showTopicHeader(MessagesController.this, headerCell, chat, topic);
      if (closedChanged) updateBottomBar(true);
    });
  }

  private void scrollToUnreadOrStartMessage () {
    int anchorMode = MessagesManager.getAnchorHighlightMode(tdlib.id(), chat, messageThread);
    org.thunderdog.challegram.Tgx101Diag.mark("arrow: pressed (return " + manager.hasReturnMessage() + ", anchor " + anchorMode + ")");
    // (user 2026-12-04) a step short of the end keeps the arrow for the next one — held before the step, not after: the
    // step itself asked the arrow's state with no way back left and no hold yet, and the arrow went out and came back
    // 30 ms later (user 11:07 «не должна мигать»)
    boolean midway;
    try {
      midway = tgx101ArrowStep(false);
    } catch (Throwable t) {
      midway = false;
    }
    if (midway) manager.tgx101SetArrowHold(true);
    midway = tgx101ArrowStep(true);
    manager.tgx101SetArrowHold(midway);
  }

  /** Whether the arrow's next tap stops short of the end (a remembered place, the first unread); with {@code act} it goes there */
  public boolean tgx101ArrowStep (boolean act) {
    if (!manager.hasReturnMessage()) {
      // TGx101 (user 2026-10-29 «при нажатиях сообщения просто съезжают вниз»): since chats open on the first unread
      // (27.10) the anchor is «unread» whenever there are any, and every tap went to the first unread one again, a
      // little lower each time. Without the remembered place the tap goes by what is on screen (below): to the first
      // unread if it is still below, else to the end
      // (2026-11-17, the place always remembered): the arrow keeps going by what is on screen — the «first unread
      // again» way it took with the switch on is the one that slid down a little on every tap
      if (chat != null && tgx101CanGoUnread()) {
        MessageId messageId = tgx101UnreadAnchor();
        int firstUnreadIndex = manager.indexOfFirstUnreadMessage();
        TGMessage bottom = manager.findBottomMessage();
        MessageId bottomMessageId = bottom != null ? bottom.toMessageId() : null;
        int messageIndex = manager.getAdapter().indexOfMessageContainer(messageId);
        if (bottomMessageId == null || bottomMessageId.getChatId() != messageId.getChatId()) {
          if (messageIndex != -1) {
            if (act) manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_UNREAD_NEXT, null, true);
          } else {
            if (act) manager.resetByMessage(messageId, MessagesManager.HIGHLIGHT_MODE_UNREAD);
          }
          return true;
        } else if (bottomMessageId.getMessageId() < messageId.getMessageId()) {
          int bottomMessageIndex = manager.getAdapter().indexOfMessageContainer(bottomMessageId);
          if (firstUnreadIndex == -1 || bottomMessageIndex > firstUnreadIndex) {
            if (messageIndex != -1 && (bottomMessageIndex - messageIndex > 1 || (firstUnreadIndex != -1 && bottomMessageIndex > firstUnreadIndex))) {
              if (act) manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_UNREAD_NEXT, null, true);
              return true;
            }
            if (messageIndex == -1) {
              if (act) manager.resetByMessage(messageId, MessagesManager.HIGHLIGHT_MODE_UNREAD);
              return true;
            }
          }
        }
      }
    }
    boolean toEnd = manager.tgx101ReturnIsEnd();
    boolean midway = manager.hasReturnMessage() && !manager.inSpecialModeTgx101() && !toEnd;
    if (act) manager.scrollToStart(toEnd); // from the end: straight to the end, the way back dropped
    return midway;
  }

  public boolean centerMessage (long chatId, long messageId, boolean delayed, boolean centered) {
    if (getChatId() == chatId && chatId != 0) {
      return manager.centerMessage(chatId, messageId, delayed, centered);
    }
    return false;
  }

  public boolean calculateScrollDyForCenterVideoMessage (final long chatId, final long messageId, MessagesManager.VideoScrollParameters out) {
    if (getChatId() == chatId && chatId != 0) {
      return manager.calculateScrollDyForCenterVideoMessage(chatId, messageId, out);
    }
    return false;
  }

  @Override
  protected void onFocusStateChanged () {
    checkRoundVideo();
    checkInlineResults();
    checkBroadcastingSomeAction();
    if (pinnedMessagesBar != null) {
      pinnedMessagesBar.setAnimationsDisabled(!isFocused());
    }
  }

  private void checkInlineResults () {
    context().setInlineResultsHidden(this, !isFocused() || pagerScrollOffset >= 1f);
    context().setEmojiSuggestionsVisible(isFocused() && !(pagerScrollOffset >= 1f) && canShowEmojiSuggestions);
  }

  public void checkRoundVideo () {
    checkRoundVideo(-1, -1, false);
  }

  public void checkRoundVideo (int first, int last, boolean onScroll) {
    if (isInForceTouchMode()) {
      /*NavigationController navigation = UI.getContext(getContext()).getNavigation();
      if (navigation != null) {
        ViewController c = navigation.getCurrentStackItem();
        if (c instanceof MessagesController && ((MessagesController) c).getChatId() == getChatId()) {
          return;
        }
        c = navigation.getPreviousStackItem();
        if (c instanceof MessagesController && ((MessagesController) c).getChatId() == getChatId()) {
          return;
        }
      }*/
      return;
    }

    if (messagesView.isComputingLayout()) {
      UI.post(() -> {
        if (!isDestroyed()) {
          checkRoundVideo(-1, -1, onScroll);
        }
      });
      return;
    }

    final RoundVideoController roundVideoController = context().getRoundVideoController();
    MessageViewGroup targetView = null;
    boolean targetChat = false;
    targetChat = getChatId() == roundVideoController.getPlayingChatId();
    if (targetChat) {
      long playingMessageId = roundVideoController.getPlayingMessageId();
      LinearLayoutManager manager = this.manager.getLayoutManager();
      if (first == -1) {
        first = manager.findFirstVisibleItemPosition();
      }
      if (last == -1) {
        last = manager.findLastVisibleItemPosition();
      }
      if (first != -1 && last != -1 && !messagesView.isComputingLayout()) {
        MessagesAdapter adapter = this.manager.getAdapter();
        final int messageCount = adapter.getMessageCount();
        if (messageCount > 0) {
          for (int i = first; i <= last; i++) {
            if (i >= 0 && i < messageCount && MessagesHolder.isMessageType(adapter.getItemViewType(i)) && adapter.getItem(i).getId() == playingMessageId) {
              View view = manager.findViewByPosition(i);
              if (view instanceof MessageViewGroup) {
                TGMessage msg = ((MessageViewGroup) view).getMessageView().getMessage();
                if (msg != null && msg.getId() == playingMessageId) {
                  targetView = ((MessageViewGroup) view);
                  break;
                }
              }
            }
          }
        }
      }
    }
    roundVideoController.setAttachedToView(targetView, isInForceTouchMode() ? this : null);
    if (targetChat && onScroll) {
      roundVideoController.onMessagesScroll();
    }
  }

  @Override
  public void onChatDefaultMessageSenderIdChanged (long chatId, TdApi.MessageSender senderId) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        updateInputHint();
        updateSelectMessageSenderInterface(true);
      }
    });
  }

  public void updateInputHint () {
    if (inputView != null) {
      inputView.updateMessageHint(chat, messageThread, getCustomInputPlaceholder(), Config.NEED_SILENT_BROADCAST && silentButton != null ? silentButton.getIsSilent() : tdlib.chatDefaultDisableNotifications(getChatId()));
    }
  }

  private boolean isReplyRequired () {
    if (reply != null) {
      return false;
    }
    TdApi.Supergroup supergroup = tdlib.chatToSupergroup(getChatId());
    if (supergroup != null && supergroup.isAdministeredDirectMessagesGroup) {
      return true;
    }

    return false;
  }

  private void updateBottomBar (boolean isUpdate) {
    setInputBlockFlag(FLAG_INPUT_TEXT_DISABLED, !tdlib.canSendBasicMessage(chat));
    if (sendButton != null) {
      sendButton.getSlowModeCounterController(tdlib).updateSlowModeTimer(isUpdate);
    }
    if (messageSenderButton != null) {
      messageSenderButton.setInSlowMode(tdlib.inSlowMode(getChatId()));
    }
    if (isUpdate) {
      updateInputHint();
    }
    if (isInForceTouchMode()) {
      setInputVisible(false, false);
      return;
    }
    if (inPreviewSearchMode()) {
      setInputVisible(false, false);
      if (false && arePinnedMessages()) { // TGx101: «Unpin all» is in the pinned list's ⋮ (all builds since 2026-10-19)
        showBottomButton(BOTTOM_ACTION_UNPIN_ALL, 0, isUpdate);
      }
      return;
    }
    TdApi.ChatMemberStatus status = tdlib.chatStatus(chat.id);
    if (tdlib.isChannel(chat.id) && status != null && !TD.isAdmin(status)) {
      setInputVisible(false, false);
      if (TD.isLeft(status)) {
        if (Settings.instance().tgx101HideJoinButton()) hideBottomBar(isUpdate); // TGx101: joining from the profile
        else showBottomButton(BOTTOM_ACTION_FOLLOW, 0, isUpdate);
      } else {
        TdApi.SupergroupFullInfo info = tdlib.cache().supergroupFull(ChatId.toSupergroupId(chat.id));
        if (info != null && info.linkedChatId != 0 && Settings.instance().showDiscussButton()) {
          showBottomButton(BOTTOM_ACTION_DISCUSS, info.linkedChatId, isUpdate);
        } else if (Settings.instance().showChannelMuteButton()) {
          showBottomButton(BOTTOM_ACTION_TOGGLE_MUTE, 0, isUpdate);
        } else {
          hideBottomBar(isUpdate); // TGx101: mute stays in the ⋮ menu
        }
      }
    } else if (tdlib.isRepliesChat(chat.id)) {
      setInputVisible(false, false);
      if (Settings.instance().showChannelMuteButton()) {
        showBottomButton(BOTTOM_ACTION_TOGGLE_MUTE, 0, isUpdate);
      } else {
        hideBottomBar(isUpdate); // TGx101: the «Mute» button and bell switched off — the «Replies» chat too
      }
    } else {
      hideBottomBar(isUpdate);

      TdApi.SecretChat secretChat = tdlib.chatToSecretChat(chat.id);
      TdApi.Supergroup supergroup = tdlib.chatToSupergroup(chat.id);
      boolean joinSupergroupToSendMessages = messageThread == null || supergroup != null && supergroup.joinToSendMessages;
      if (canSendMessageToUser != null && canSendMessageToUser.getConstructor() != TdApi.CanSendMessageToUserResultOk.CONSTRUCTOR) {
        switch (canSendMessageToUser.getConstructor()) {
          case TdApi.CanSendMessageToUserResultOk.CONSTRUCTOR:
            throw new IllegalStateException(); // unreachable
          case TdApi.CanSendMessageToUserResultUserIsDeleted.CONSTRUCTOR:
            showActionDeleteChatButton();
            break;
          case TdApi.CanSendMessageToUserResultUserRestrictsNewChats.CONSTRUCTOR: {
            showActionButton(Lang.getMarkdownString(this, R.string.UserNewChatRetricted, Lang.boldCreator(), tdlib.chatTitleShort(chat.id)), ACTION_EMPTY, false);
            break;
          }
          case TdApi.CanSendMessageToUserResultUserHasPaidMessages.CONSTRUCTOR: {
            TdApi.CanSendMessageToUserResultUserHasPaidMessages paidMessages = (TdApi.CanSendMessageToUserResultUserHasPaidMessages) canSendMessageToUser;
            showActionButton(Lang.getMarkdownPlural(this, R.string.UserMessagesPaid, paidMessages.outgoingPaidMessageStarCount, Lang.boldCreator(), tdlib.chatTitleShort(chat.id)), ACTION_EMPTY, false);
            break;
          }
          default:
            Td.assertCanSendMessageToUserResult_15fb1d0f();
            throw Td.unsupported(canSendMessageToUser);
        }
      } else if (secretChat != null && !TD.isSecretChatReady(secretChat)) {
        showSecretChatAction(secretChat);
      } else if (tdlib.chatFullyBlocked(chat.id) && tdlib.isUserChat(chat)) {
        showActionUnblockButton();
      } else if (tdlib.chatUserDeleted(chat) || (ChatId.isBasicGroup(chat.id) && (!tdlib.chatBasicGroupActive(chat.id) || TD.isNotInChat(status))) || (tdlib.isSupergroupChat(chat) && TD.isNotInChat(status) && joinSupergroupToSendMessages)) {
        if (tdlib.isSupergroupChat(chat) && status != null && TD.canReturnToChat(status)) {
          showActionJoinChatButton();
        } else if (messageThread != null) {
          CharSequence restrictionStatus = tdlib.getBasicMessageRestrictionText(chat);
          if (restrictionStatus != null && !hasSendSomeMediaPermission()) {
            showActionButton(restrictionStatus, ACTION_EMPTY, false);
          } else {
            hideActionButton();
          }
        } else {
          showActionDeleteChatButton();
        }
      } else if (tdlib.isBotChat(chat) && (chat.lastMessage == null || botStartArgument != null)) {
        showActionBotButton();
      } else {
        CharSequence restrictionStatus = tdlib.getBasicMessageRestrictionText(chat);
        if (restrictionStatus != null && !hasSendSomeMediaPermission()) {
          showActionButton(restrictionStatus, ACTION_EMPTY, false);
        } else if (tgx101TopicClosedForMe()) {
          showActionButton(Lang.getString(R.string.Tgx101TopicClosedHint), ACTION_EMPTY, false);
        } else if (isReplyRequired()) {
          showActionButton(Lang.getMarkdownString(this, R.string.ReplyRequiredHint), ACTION_AWAITING_REPLY, false);
        } else {
          hideActionButton();
        }
      }
    }
  }

  // video/audio btn

  private TooltipOverlayView.TooltipInfo tooltipInfo;

  private void showBottomHint (@StringRes int res) {
    showBottomHint(Lang.getString(res), false);
  }

  public void hideBottomHint () {
    if (tooltipInfo != null) {
      tooltipInfo.hide(true);
    }
  }

  private void showBottomHint (CharSequence text, boolean isError) {
    if (!isAttachedToNavigationController())
      return;
    if (tooltipInfo == null) {
      tooltipInfo = context().tooltipManager().builder(sendButton).locate((targetView, rect) -> sendButton.getTargetBounds(targetView, rect))
        .icon(isError ? R.drawable.baseline_warning_24 : 0)
        .ignoreViewScale(true)
        .controller(this)
        .show(tdlib, text);
      tooltipInfo.addOnCloseListener(this::onTooltipInfoClose);
    } else {
      tooltipInfo.reset(context().tooltipManager().newContent(tdlib, text, 0), isError ? R.drawable.baseline_warning_24 : 0);
      tooltipInfo.show();
    }
    isSlowModeRestrictionHintVisible = false;
    tooltipInfo.hideDelayed(false);
  }

  private boolean isSlowModeRestrictionHintVisible;

  private void onTooltipInfoClose (long duration) {
    isSlowModeRestrictionHintVisible = false;
  }

  private void onSlowModeCounterUpdate (int duration) {
    if (sendButton != null && tooltipInfo != null && tooltipInfo.isVisible() && isSlowModeRestrictionHintVisible) {
      CharSequence restriction = tdlib().getSlowModeRestrictionText(getChatId(), null);
      if (restriction != null) {
        tooltipInfo.reset(context().tooltipManager().newContent(tdlib, restriction, 0), R.drawable.baseline_warning_24);
      } else {
        tooltipInfo.hideNow();
      }
    }
  }

  @Override
  public void onPreferVideoModeChanged (boolean preferVideoMode) {
    if (!sendShown.getValue() && org.thunderdog.challegram.Tgx101Hints.take(org.thunderdog.challegram.Tgx101Hints.HOLD_TO_RECORD)) { // TGx101: twice at most
      showBottomHint(preferVideoMode ? R.string.HoldToVideo : R.string.HoldToAudio);
    }
  }

  @Override
  public void onRecordAudioVideoError (boolean preferVideoMode) {
    if (!sendShown.getValue() && org.thunderdog.challegram.Tgx101Hints.take(org.thunderdog.challegram.Tgx101Hints.HOLD_TO_RECORD)) { // TGx101: twice at most
      showBottomHint(preferVideoMode ? R.string.HoldToVideo : R.string.HoldToAudio);
    }
  }

  public void setInputVisible (boolean visible, boolean notEmpty) {
    RelativeLayout.LayoutParams params1 = (RelativeLayout.LayoutParams) scrollToBottomButtonWrap.getLayoutParams();
    RelativeLayout.LayoutParams params2 = (RelativeLayout.LayoutParams) mentionButtonWrap.getLayoutParams();
    RelativeLayout.LayoutParams params3 = (RelativeLayout.LayoutParams) reactionsButtonWrap.getLayoutParams();
    RelativeLayout.LayoutParams params4 = (RelativeLayout.LayoutParams) goToNextFoundMessageButtonBadge.getLayoutParams();
    RelativeLayout.LayoutParams params5 = (RelativeLayout.LayoutParams) goToPrevFoundMessageButtonBadge.getLayoutParams();
    if (visible) {
      params1.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      params1.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
      params2.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      params2.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
      params3.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      params3.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
      params4.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      params4.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
      params5.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      params5.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
    } else {
      params1.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params1.addRule(RelativeLayout.ABOVE, 0);
      params2.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params2.addRule(RelativeLayout.ABOVE, 0);
      params3.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params3.addRule(RelativeLayout.ABOVE, 0);
      params4.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params4.addRule(RelativeLayout.ABOVE, 0);
      params5.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params5.addRule(RelativeLayout.ABOVE, 0);
    }
    if (visible) {
      bottomWrap.setVisibility(View.VISIBLE);
      bottomSpace.setVisibility(View.VISIBLE);
      bottomShadowView.setVisibility(View.GONE); // TGx101: the capsule has its own shadow; the docked panel (А/Б) a hairline
      if (replyBarView != null) {
        replyBarView.setVisibility(View.VISIBLE);
      }
      emojiButton.setVisibility(Settings.instance().tgx101InputEmojiHidden() ? View.GONE : View.VISIBLE); // TGx101: MagiX
      tgx101UpdateInputStart();
      if (notEmpty) {
        attachButtons.setVisibility(View.INVISIBLE);
        sendButton.setVisibility(View.VISIBLE);
        messageSenderButton.setVisibility(tgx101SenderOnLeft() ? View.VISIBLE : View.INVISIBLE);
      } else {
        attachButtons.setVisibility(View.VISIBLE);
        sendButton.setVisibility(View.INVISIBLE);
        if (canSelectSender() && !actionShowing) {
          messageSenderButton.setVisibility(View.VISIBLE);
        }
      }
    } else {
      hideActionButton();
      bottomWrap.setVisibility(View.GONE);
      bottomSpace.setVisibility(View.GONE);
      if (replyBarView != null) {
        replyBarView.setVisibility(View.GONE);
      }
      bottomShadowView.setVisibility(View.GONE);
      emojiButton.setVisibility(View.GONE);
      if (tgx101LeftClip != null) tgx101LeftClip.setVisibility(View.GONE);
      if (tgx101MenuPill != null) tgx101MenuPill.setVisibility(View.GONE);
      attachButtons.setVisibility(View.GONE);
      sendButton.setVisibility(View.GONE);
      messageSenderButton.setVisibility(View.GONE);
    }
    updateBottomBarStyle();
    updateMessagesViewInset();
    tgx101UpdateHazeVisible();
  }

  /** (user 2026-12-14 «нижняя дымка должна быть только когда активно поле ввода»): a channel one can't write in, or one with
   * the Join / Mute button in place of the field, has no veil */
  private void tgx101UpdateHazeVisible () {
    if (tgx101BottomHaze == null) return;
    boolean field = bottomWrap != null && bottomWrap.getVisibility() == View.VISIBLE && !actionShowing;
    tgx101BottomHaze.setVisibility(field ? View.VISIBLE : View.GONE);
    contentView.invalidate(); // the fade under the system buttons depends on it
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    invalidateEmojiViews(false);
  }

  private boolean emojiScheduled;

  public void invalidateEmojiViews (boolean force) {
    if (isNavigationAnimating() && !force) {
      emojiScheduled = true;
      return;
    }
    if (replyBarView != null) {
      replyBarView.invalidate();
    }
    if (messagesView != null) {
      LinearLayoutManager manager = (LinearLayoutManager) messagesView.getLayoutManager();
      for (int i = 0; i < manager.getChildCount(); i++) {
        View v = manager.getChildAt(i);
        if (v != null) {
          v.invalidate();
        }
      }
    }
    if (emojiLayout != null) {
      emojiLayout.invalidateAll();
    }
    if (keyboardLayout != null) {
      for (int i = 0; i < keyboardLayout.getChildCount(); i++) {
        View v = keyboardLayout.getChildAt(i);
        if (v != null && v.getVisibility() == View.VISIBLE) {
          v.invalidate();
        }
      }
    }
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_BACK;
  }

  @Override
  public int getId () {
    if (inPreviewMode) {
      switch (previewMode) {
        case PREVIEW_MODE_FONT_SIZE:
          return R.id.controller_fontSize;
        case PREVIEW_MODE_WALLPAPER:
          return R.id.controller_wallpaper;
        case PREVIEW_MODE_WALLPAPER_OBJECT:
          return R.id.controller_wallpaper_preview;
        case PREVIEW_MODE_EVENT_LOG:
          return R.id.controller_eventLog;
        case PREVIEW_MODE_SEARCH:
          return R.id.controller_searchPreview;
      }
      return 0;
    }
    return R.id.controller_messages;
  }

  public static int getSlideBackBound () {
    return TGMessage.getContentLeft();
  }

  /**
   * TGx101 (user 2026-11-18 «16:12 были свайпы назад выхода из канала и они не сработали», journal: in a channel with no
   * field every touch in the lower half was «over the emoji panel»): the panel opened in the chat before stayed VISIBLE
   * when the screen went on to the channel — closed but in place. The back swipe minds it only while it is really up
   */
  private boolean tgx101EmojiPanelUp () {
    return emojiLayout != null && emojiShown && emojiLayout.getVisibility() == View.VISIBLE && emojiLayout.isShown();
  }

  /** TGx101: the journal — which of canSlideBackFrom's rules refuses the back swipe at this point */
  public String tgx101WhyNoSlideBack (NavigationController navigationController, float x, float y) {
    if (context().getRecordAudioVideoController().tgx101Blocks()) return "recording open";
    if (pagerScrollOffset > 0f) return "pager offset " + pagerScrollOffset;
    if (hasAttachedFiles()) return "attached files";
    if (hasEditedChanges()) return "edited changes";
    if (getChatId() == 0 || inPreviewMode) return "preview";
    int baseY = Views.getLocationInWindow(navigationController.getValue())[1];
    if (tgx101EmojiPanelUp() && y >= Views.getLocationInWindow(emojiLayout)[1] - baseY) return "over the emoji panel";
    if (inputView != null && inputView.getVisibility() == View.VISIBLE) {
      int inputY = Views.getLocationInWindow(inputView)[1] - baseY;
      if (y >= inputY && y < inputY + inputView.getMeasuredHeight()) return "over the input field (y " + inputY + "–" + (inputY + inputView.getMeasuredHeight()) + ")";
    }
    if (needTabs() && y < HeaderView.getSize(true)) return "over the tabs";
    if (Settings.instance().needChatQuickShare()) return "quick share: only from the left " + getSlideBackBound() + " px";
    return "?";
  }

  @Override
  public boolean canSlideBackFrom (NavigationController navigationController, float x, float y) {
    if (context().getRecordAudioVideoController().tgx101Blocks()) {
      return false;
    }

    if (pagerScrollOffset > 0f) {
      return false;
    }

    if (hasAttachedFiles()) {
      return false;
    }

    if (hasEditedChanges()) {
      return false;
    }

    if (getChatId() == 0 || inPreviewMode) {
      /*switch (previewMode) {
          case PREVIEW_MODE_WALLPAPER:
            View view = wallpapersList.getLayoutManager().findViewByPosition(0);
            return view != null && view.getLeft() >= 0;
        }*/
      return previewMode == PREVIEW_MODE_NONE || !(y > contentView.getMeasuredHeight() - bottomWrap.getMeasuredHeight() + HeaderView.getSize(true));
    }

    int baseY = Views.getLocationInWindow(navigationController.getValue())[1];

    /*if (areInlineResultsVisible()) {
      return false;
    }*/

    int bound = (getSlideBackBound());

    if (tgx101EmojiPanelUp() && y >= Views.getLocationInWindow(emojiLayout)[1] - baseY) {
      return emojiLayout.canSlideBack() && x <= bound;
    }

    if (inputView != null && inputView.getVisibility() == View.VISIBLE) {
      int inputY = Views.getLocationInWindow(inputView)[1] - baseY;
      if (y >= inputY && y < inputY + inputView.getMeasuredHeight()) {
        return x < Screen.dp(55f) || inputView.isEmpty(); // the left button (smiley or, swapped, the clip)
      }
    }

    if (needTabs() && y < HeaderView.getSize(true))
      return false;

    if (Settings.instance().needChatQuickShare()) {
      if (Lang.rtl()) {
        int width = contentView.getMeasuredWidth();
        return width != 0 && x >= width - bound;
      } else {
        return x <= bound;
      }
    }

    return true;
  }

  @Override
  protected int getMenuId () {
    if (areScheduled)
      return 0;
    if (arePinnedMessages()) {
      return R.id.menu_more; // TGx101 (user 2026-10-19): «Unpin all» lives in the pinned list's ⋮, not in a bar at the bottom
    }
    switch (previewMode) {
      case PREVIEW_MODE_EVENT_LOG:
        return R.id.menu_search;
      case PREVIEW_MODE_SEARCH:
        return 0;
      case PREVIEW_MODE_WALLPAPER_OBJECT:
      case PREVIEW_MODE_FONT_SIZE:
        return R.id.menu_more;
      case PREVIEW_MODE_WALLPAPER:
        return R.id.menu_gallery;
    }
    if (getChatId() != 0) {
      if (isSelfChat()) {
        // Saved Messages has no "more" menu: tags get their own header button.
        // TGx101: the tabs look has its own menu — the header keeps built menus by id (the chat look's tags button came back)
        return previewSearchFilter == null && messageThread == null ? (needTabs() ? R.id.menu_tgx101SavedTabs : R.id.menu_savedMessages) : R.id.menu_search;
      }
      if (isSecretChat()) {
        return R.id.menu_secretChat;
      }
      return R.id.menu_more;
    }
    return 0;
  }

  @Override
  protected int getSelectMenuId () {
    return R.id.menu_messageActions;
  }

  @Override
  public CharSequence getName () {
    switch (previewMode) {
      case PREVIEW_MODE_WALLPAPER:
        return Lang.getString(R.string.Wallpaper);
      case PREVIEW_MODE_WALLPAPER_OBJECT:
        return Lang.getString(R.string.ChatBackgroundPreview);
      case PREVIEW_MODE_FONT_SIZE:
        return Lang.getString(R.string.TextSize);
      default:
        return Lang.getString(isSelfChat() ? R.string.SavedMessages : R.string.ChatPreview);
    }
  }

  @Override
  public View getCustomHeaderCell () {
    return inWallpaperPreviewMode() ? headerDoubleCell : needTabs() ? pagerHeaderView : getChatId() != 0 ? headerCell : null;
  }

  @Override
  public void onConfigurationChanged (Configuration newConfig) {
    super.onConfigurationChanged(newConfig);

    manager.rebuildLayouts();

    if (emojiKeyboardFrameLayout != null) {
      emojiState = false;
      if (emojiShown) {
        closeEmojiKeyboard();
      }
      emojiKeyboardFrameLayout.rebuildLayout();
    }

    if (keyboardLayout != null) {
      commandsState = false;
      if (commandsShown) {
        closeCommandsKeyboard(false);
      }
    }
  }

  public void checkEventLogSubtitle (boolean inSearch) {
    int res = inSearch ? R.string.EventLogSelectedEvents : R.string.EventLogAllEvents;
    String str = Lang.lowercase(Lang.getString(res));
    headerCell.setForcedSubtitle(str);
    headerCell.setSubtitle(str);
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_more) {
      if (tgx101Veil && tgx101TrButton != null && getChatId() != 0) {
        // TGx101 (approved mockup «Шапка как одно целое», 1): «文A» stands in the header's row, next to ⋮
        if (tgx101TrButton.getParent() instanceof ViewGroup) ((ViewGroup) tgx101TrButton.getParent()).removeView(tgx101TrButton);
        menu.addView(tgx101TrButton, Lang.rtl() ? 0 : -1);
      }
      // TGx101 (user 2026-11-07 20:24, mockup «Темы и Лента» Б): a group with topics opened as one feed — «Topics» in the header
      // instead of the «Темы | Лента» strip, which took a whole row over the messages
      tgx101TopicsButton = header.addButton(menu, R.id.menu_btn_tgx101Topics, R.drawable.baseline_apps_24, getHeaderIconColorId(), this, Screen.dp(48f));
      tgx101TopicsButton.setTag(Lang.getString(R.string.Tgx101TopicsButton));
      tgx101TopicsButton.tgx101SetSwipeHint(-1); // the topics lie to the left — a swipe right brings them
      tgx101TopicsButton.setVisibility(tgx101FeedNow ? View.VISIBLE : View.GONE);
      header.addMoreButton(menu, this);
    } else if (id == R.id.menu_gallery) {
      header.addButton(menu, R.id.menu_btn_gallery, R.drawable.baseline_image_24, getHeaderIconColorId(), this, Screen.dp(52f));
    } else if (id == R.id.menu_share) {
      header.addButton(menu, R.id.menu_btn_share, R.drawable.baseline_share_arrow_24, getHeaderIconColorId(), this, Screen.dp(52f));
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, this).setColorId(ColorId.headerLightIcon);
    } else if (id == R.id.menu_search) {
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_savedMessages || id == R.id.menu_tgx101SavedTabs) {
      // (user 2026-10-21 «ярлыки — отдельно, между поиском и вкладками, чтобы не двигались»): a fixed button in both looks
      header.addButton(menu, R.id.menu_btn_savedMessagesTags, R.drawable.baseline_label_24, getHeaderIconColorId(), this, Screen.dp(48f));
      header.addSearchButton(menu, this);
      header.addMoreButton(menu, this); // TGx101 (user 2026-10-21): ⋮ as in the official app — «as chats» and the rest
    } else if (id == R.id.menu_chat) {
      HeaderButton btn = header.addButton(menu, R.id.menu_btn_viewScheduled, R.drawable.baseline_date_range_24, getHeaderIconColorId(), this, Screen.dp(52f));
      btn.setVisibility(tdlib.chatHasScheduled(getChatId()) ? View.VISIBLE : View.GONE);
      header.addMoreButton(menu, this);
    } else if (id == R.id.menu_secretChat) {
      StopwatchHeaderButton headerButton = header.addStopwatchButton(menu, this);
      headerButton.forceValue(tdlib.ui().getTTLShort(getChatId()), isSecretChat() && tdlib.canChangeMessageAutoDeleteTime(chat.id));
      header.addMoreButton(menu, this);
    } else if (id == R.id.menu_messageActions) {
      int iconColorId = getSelectHeaderIconColorId();
      HeaderButton selectInBetweenBtn = header.addButton(menu, R.id.menu_btn_selectInBetween, R.drawable.baseline_toc_24, iconColorId, this, Screen.dp(49f));
      selectInBetweenBtn.setThemeColorId(getSelectHeaderIconColorId());
      selectInBetweenBtn.setTag(Lang.getString(R.string.SelectMessagesInBetween));
      selectInBetweenBtn.setVisibility(View.GONE);
      int totalButtonsCount = 0;
      boolean value;
      header.addButton(menu, R.id.menu_btn_send, R.drawable.baseline_send_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = canSendSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addViewButton(menu, this, iconColorId)
        .setVisibility((value = canViewSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addReplyButton(menu, this, iconColorId)
        .setVisibility((value = !tgx101UsesSelectBar() && canReplyToSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addEditButton(menu, this, iconColorId)
        .setVisibility((value = canEditSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addButton(menu, R.id.menu_btn_clearCache, R.drawable.templarian_baseline_broom_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = canClearCacheSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addButton(menu, R.id.menu_btn_unpinAll, R.drawable.deproko_baseline_pin_undo_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = canUnpinSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addRetryButton(menu, this, iconColorId)
        .setVisibility((value = canResendSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      // TGx101 (user 2026-10-22): «Copy» before «Delete»
      header.addCopyButton(menu, this, iconColorId)
        .setVisibility((value = !tgx101UsesSelectBar() && canCopySelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addDeleteButton(menu, this, iconColorId)
        .setVisibility((value = !tgx101UsesSelectBar() && canDeleteSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;

      HeaderButton reportButton = header.addButton(menu, R.id.menu_btn_report, R.drawable.baseline_report_24, iconColorId, this, Screen.dp(52f));

      // TGx101 (user 2026-10-17): the selected Saved messages go to a folder / get tags at once
      header.addButton(menu, R.id.menu_btn_tgx101SaveFiles, R.drawable.baseline_file_download_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = !tgx101BarSaves() && !tgx101SelectedSavable().isEmpty()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addButton(menu, R.id.menu_btn_tgx101ToStorage, R.drawable.tgx101_storage_put_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = canTgx101StoreSelected()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addForwardButton(menu, this, iconColorId)
        .setVisibility((value = !tgx101UsesSelectBar() && canShareSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;

      reportButton.setVisibility(canReportSelectedMessages(totalButtonsCount) ? View.VISIBLE : View.GONE);
      // (user 2026-12-07 «резко исчезает, появляется… должны заменять друг дружку плавно»): the selection's buttons
      // (✎ with one message, «in between» with two, …) turn into each other as the back arrow does, the rest glide aside
      android.animation.LayoutTransition swap = new android.animation.LayoutTransition();
      for (int type : new int[] {android.animation.LayoutTransition.APPEARING, android.animation.LayoutTransition.DISAPPEARING,
        android.animation.LayoutTransition.CHANGE_APPEARING, android.animation.LayoutTransition.CHANGE_DISAPPEARING}) {
        swap.setStartDelay(type, 0);
        swap.setDuration(type, 180);
      }
      swap.setAnimator(android.animation.LayoutTransition.APPEARING, android.animation.ObjectAnimator.ofPropertyValuesHolder((Object) null,
        android.animation.PropertyValuesHolder.ofFloat(View.ALPHA, 0f, 1f), android.animation.PropertyValuesHolder.ofFloat(View.ROTATION, -90f, 0f)));
      swap.setAnimator(android.animation.LayoutTransition.DISAPPEARING, android.animation.ObjectAnimator.ofPropertyValuesHolder((Object) null,
        android.animation.PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0f), android.animation.PropertyValuesHolder.ofFloat(View.ROTATION, 0f, 90f)));
      menu.setLayoutTransition(swap);
      // (user screenshot 2026-10-22 20:00: «стрелка «ответить» наехала на цифру»): with five buttons or more they sit closer
      // (46 dp, the icons stay 24 dp) so the number of selected messages keeps its room
      tgx101FitSelectionButtons(menu);
    }
  }

  private void tgx101FitSelectionButtons (LinearLayout menu) {
    int visible = 0;
    for (int i = 0; i < menu.getChildCount(); i++) if (menu.getChildAt(i).getVisibility() == View.VISIBLE) visible++;
    int width = visible >= 5 ? Screen.dp(46f) : Screen.dp(52f);
    int buttonsWidth = 0;
    for (int i = 0; i < menu.getChildCount(); i++) {
      View b = menu.getChildAt(i);
      ViewGroup.LayoutParams lp = b.getLayoutParams();
      if (lp != null && lp.width > 0 && lp.width != width && lp.width >= Screen.dp(46f)) {
        lp.width = width;
        b.setLayoutParams(lp);
      }
      if (b.getVisibility() == View.VISIBLE) buttonsWidth += lp != null && lp.width > 0 ? lp.width : width;
    }
    // TGx101 (user 2026-11-18 «либо спрячь его, либо найди ему место»): the count shows only where it fits between
    // the close button (counter starts at 68dp) and the leftmost button; otherwise it stays away until buttons go
    if (headerView != null) {
      org.thunderdog.challegram.navigation.CounterHeaderView counter = getCounterHeaderView(headerView);
      int headerWidth = headerView.getMeasuredWidth() > 0 ? headerView.getMeasuredWidth() : Screen.currentWidth();
      int room = headerWidth - buttonsWidth - Screen.dp(68f) - Screen.dp(6f);
      counter.tgx101SetCrowded(room < counter.tgx101DigitsWidth(), isFocused());
    }
    tgx101SelectButtonsWidth = buttonsWidth;
    tgx101UpdateHeaderRoom();
  }

  // TGx101 (user 2026-12-08 17:41 «смотри на шапку, иконки налазят на имя»): while selecting, the chat's name and «Selected: N»
  // stay in the header, but their room was the chat's own (⋮ only) — the selection's buttons stood over the name. The name
  // now ends before the leftmost of them, and gets its room back when the selection ends
  private int tgx101HeaderRight = Screen.dp(49f);
  private int tgx101SelectButtonsWidth;

  private void tgx101UpdateHeaderRoom () {
    if (headerCell == null) return;
    boolean selecting = inSelectMode() && !inSearchMode() && tgx101SelectKeepsChat();
    int right = Math.max(tgx101HeaderRight, tgx101MenuWidth());
    headerCell.setInnerRightMargin(selecting ? Math.max(right, tgx101SelectButtonsWidth + Screen.dp(4f)) : right);
  }

  // The chat's own buttons, when there are more of them than ⋮: the name ran under the tags button in Saved Messages
  // («Saved Messages» in English), under the timer in a secret chat and under «文A»
  private int tgx101MenuWidth () {
    if (chat == null) return 0;
    int menuId = getMenuId();
    if (menuId == R.id.menu_savedMessages || menuId == R.id.menu_tgx101SavedTabs) {
      return Screen.dp(48f + 49f + 49f - 8f); // the leftmost button's icon stands 12 dp inside it
    } else if (menuId == R.id.menu_secretChat) {
      return Screen.dp(39f + 49f); // StopwatchHeaderButton.WIDTH and ⋮
    } else if (menuId == R.id.menu_more && tgx101Veil && tgx101TrButton != null && tgx101TrButton.isShown2()) {
      return tgx101HeaderRight + Screen.dp(48f);
    }
    return 0;
  }

  // TGx101: header button to drop a confirmation under
  private @Nullable View findTgx101HeaderButton (int buttonId) {
    return headerView != null ? headerView.findViewById(buttonId) : null;
  }

  private static String tgx101NoQuestion (String text) {
    return text.endsWith("?") ? text.substring(0, text.length() - 1) : text;
  }

  private void showTgx101Dropdown (int buttonId, int[] ids, String[] titles, int[] icons, RunnableInt onItemPressed) {
    View anchor = findTgx101HeaderButton(buttonId);
    if (headerView != null && anchor != null) {
      headerView.showMore(ids, titles, icons, anchor, this, onItemPressed);
    }
  }

  private MessageWithProperties getSingleSelectedMessage () {
    if (selectedMessageIds != null && selectedMessageIds.size() == 1) {
      long messageId = selectedMessageIds.keyAt(0);
      TGMessage m = selectedMessageIds.valueAt(0);
      TdApi.Message message = m.getMessage(messageId);
      TdApi.MessageProperties properties = m.lastMessageProperties(messageId);
      return new MessageWithProperties(message, properties);
    }
    return null;
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_tgx101Topics) {
      if (chat != null) Tgx101TopicsController.switchToTopics(this, chat);
      return;
    }
    if (id == R.id.menu_btn_savedMessagesTags) {
      showSavedMessagesTags();
      return;
    }
    if (id == R.id.menu_btn_more && arePinnedMessages()) {
      showTgx101Dropdown(R.id.menu_btn_more, new int[] {R.id.btn_unpinAll},
        new String[] {Lang.getString(canPinAnyMessage(false) ? R.string.UnpinAll : R.string.DismissAllPinned)},
        new int[] {R.drawable.deproko_baseline_pin_undo_24}, viewId -> dismissPinnedMessage()); // asks before unpinning
      return;
    }
    if (id == R.id.menu_btn_more) {
      if (inPreviewMode) {
        if (previewMode == PREVIEW_MODE_FONT_SIZE) {
          IntList ids = new IntList(2);
          StringList strings = new StringList(2);
          ids.append(R.id.btn_chatFontSizeScale);
          strings.append(Settings.instance().needChatFontSizeScaling() ? R.string.TextSizeScaleDisable : R.string.TextSizeScaleEnable);
          if (Settings.instance().canResetChatFontSize()) {
            ids.append(R.id.btn_chatFontSizeReset);
            strings.append(R.string.TextSizeReset);
          }
          showMore(ids.get(), strings.get(), 0);
        } else if (previewMode == PREVIEW_MODE_WALLPAPER_OBJECT) {
          IntList ids = new IntList(2);
          StringList strings = new StringList(2);
          ids.append(R.id.btn_share);
          strings.append(R.string.Share);
          ids.append(R.id.btn_copyLink);
          strings.append(R.string.CopyLink);
          showMore(ids.get(), strings.get(), 0);
        }
      } else {
        if (inputView != null && inputView.canFormatText()) {
          int count = 6;
          IntList ids = new IntList(count);
          StringList strings = new StringList(count);
          IntList icons = new IntList(count);

          if (inputView.canClearTextFormat()) {
            ids.append(R.id.btn_plain);
            strings.append(R.string.TextFormatClear);
            icons.append(R.drawable.baseline_format_clear_24);
          }

          ids.append(R.id.btn_bold);
          strings.append(R.string.TextFormatBold);
          icons.append(R.drawable.baseline_format_bold_24);

          ids.append(R.id.btn_italic);
          strings.append(R.string.TextFormatItalic);
          icons.append(R.drawable.baseline_format_italic_24);

          ids.append(R.id.btn_underline);
          strings.append(R.string.TextFormatUnderline);
          icons.append(R.drawable.baseline_format_underlined_24);

          ids.append(R.id.btn_strikethrough);
          strings.append(R.string.TextFormatStrikethrough);
          icons.append(R.drawable.baseline_strikethrough_s_24);

          ids.append(R.id.btn_monospace);
          strings.append(R.string.TextFormatCode);
          icons.append(R.drawable.baseline_code_24);

          ids.append(R.id.btn_spoiler);
          strings.append(R.string.TextFormatSpoiler);
          icons.append(R.drawable.baseline_eye_off_24);

          ids.append(R.id.btn_link);
          strings.append(R.string.TextFormatLink);
          icons.append(R.drawable.baseline_link_24);

          ids.append(R.id.btn_quote);
          strings.append(R.string.TextFormatQuote);
          icons.append(R.drawable.baseline_format_quote_close_24);

          showOptions(null, ids.get(), strings.get(), null, icons.get(), (itemView, id1) -> inputView.setSpan(id1));
        } else {
          showMore();
        }
      }
    } else if (id == R.id.menu_btn_gallery) {
      Intents.openGallery(context, false);
    } else if (id == R.id.menu_btn_clear) {
      if (isEventLog()) {
        clearSearchInput();
      } else {
        clearChatSearchInput();
      }
    } else if (id == R.id.menu_btn_search) {
      if (manager.isReadyToSearch()) {
        hideBottomHint();
        openSearchMode();
      }
    } else if (id == R.id.menu_btn_selectInBetween) {
      selectMessagesInBetween();
    } else if (id == R.id.menu_btn_stopwatch) {
      if (isSecretChat()) {
        tdlib.ui().showTTLPicker(context(), chat);
      }
    } else if (id == R.id.menu_btn_viewScheduled) {
      viewScheduledMessages(false);
    } else if (id == R.id.menu_btn_tgx101SaveFiles) {
      java.util.List<TdApi.Message> savable = tgx101SelectedSavable();
      if (!savable.isEmpty()) {
        tgx101DownloadAndSave(savable.get(0).chatId, savable.toArray(new TdApi.Message[0]));
        finishSelectMode(-1);
      }
    } else if (id == R.id.menu_btn_tgx101ToStorage) {
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        java.util.List<TdApi.Message> messages = new java.util.ArrayList<>();
        for (int i = 0; i < selectedMessageIds.size(); i++) {
          TdApi.Message message = selectedMessageIds.valueAt(i).getMessage(selectedMessageIds.keyAt(i));
          if (message != null) messages.add(message);
        }
        org.thunderdog.challegram.ui.Tgx101SavedActions.organize(this, messages, () -> finishSelectMode(-1));
      }
    } else if (id == R.id.menu_btn_copy) {
      if (selectedMessageIds != null) {
        copySelectedMessages();
        finishSelectMode(-1);
      }
    } else if (id == R.id.menu_btn_report) {
      if (selectedMessageIds != null) {
        MessageWithProperties[] messages = selectedMessagesToArray();
        if (messages != null) {
          reportChat(messages, () -> finishSelectMode(-1));
        }
      }
    } else if (id == R.id.menu_btn_forward) {
      if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
        SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
        if (c != null) {
          c.shareMessages();
        }
        return;
      }
      if (selectedMessageIds != null) {
        int size = selectedMessageIds.size();
        if (size > 0) {
          TdApi.Message[] messages = new TdApi.Message[size];
          for (int i = 0; i < size; i++) {
            long messageId = selectedMessageIds.keyAt(i);
            TdApi.Message message = selectedMessageIds.valueAt(i).getMessage(messageId);
            messages[i] = message;
          }
          shareMessages(messages, true);
        }
      }
    } else if (id == R.id.menu_btn_reply) {
      MessageWithProperties m = getSingleSelectedMessage();
      if (m != null) {
        showReply(m, null, 0, "", true, true);
        finishSelectMode(-1);
        if (inputView != null && inputView.isEmpty()) {
          Keyboard.show(inputView);
        }
      }
    } else if (id == R.id.menu_btn_edit) {
      MessageWithProperties m = getSingleSelectedMessage();
      if (m != null) {
        editMessage(m);
      }
    } else if (id == R.id.menu_btn_view) {
      if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
        SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
        if (c != null) {
          MessageId messageId = c.getSingularMessageId();
          if (messageId != null) {
            highlightMessage(messageId);
            c.setInMediaSelectMode(false);
          }
        }
      }
    } else if (id == R.id.menu_btn_send) {
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        showTgx101Dropdown(R.id.menu_btn_send, new int[] {R.id.btn_send}, new String[] {tgx101NoQuestion(Lang.plural(R.string.SendXMessagesNow, selectedMessageIds.size()))}, new int[] {R.drawable.baseline_send_24}, optionId -> {
          if (optionId == R.id.btn_send && selectedMessageIds != null) {
            for (int i = selectedMessageIds.size() - 1; i >= 0; i--) {
              long messageId = selectedMessageIds.keyAt(i);
              tdlib.send(new TdApi.EditMessageSchedulingState(selectedMessageIds.valueAt(i).getChatId(), messageId, null), tdlib.typedOkHandler());
            }
            finishSelectMode(-1);
          }
        });
      }
    } else if (id == R.id.menu_btn_clearCache) {
      if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
        SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
        if (c != null) {
          c.clearMessages(findTgx101HeaderButton(R.id.menu_btn_clearCache));
        }
        return;
      }
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        final int size = selectedMessageIds.size();
        final SparseArrayCompat<TdApi.File> files = new SparseArrayCompat<>(size);
        for (int i = 0; i < size; i++) {
          TdApi.Message message = selectedMessageIds.valueAt(i).getMessage(selectedMessageIds.keyAt(i));
          List<TdApi.File> filesList = TD.getFiles(message);
          if (filesList != null) {
            for (TdApi.File file : filesList) {
              if (TD.canDeleteFile(message, file)) {
                files.put(file.id, file);
              }
            }
          }
        }
        TD.deleteFiles(this, ArrayUtils.asArray(files, new TdApi.File[files.size()]), findTgx101HeaderButton(R.id.menu_btn_clearCache), () -> finishSelectMode(-1));
      }
    } else if (id == R.id.menu_btn_unpinAll) {
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        showTgx101Dropdown(R.id.menu_btn_unpinAll, new int[] {R.id.btn_unpinAll}, new String[] {tgx101NoQuestion(Lang.plural(R.string.UnpinXMessages, selectedMessageIds.size()))}, new int[] {R.drawable.deproko_baseline_pin_undo_24}, viewId -> {
          if (viewId == R.id.btn_unpinAll) {
            final int size = selectedMessageIds.size();
            for (int i = 0; i < size; i++) {
              tdlib.send(new TdApi.UnpinChatMessage(chat.id, selectedMessageIds.keyAt(i)), tdlib.typedOkHandler());
            }
            exitOnTransformFinish = true;
            finishSelectMode(-1);
          }
        });
      }
    } else if (id == R.id.menu_btn_delete) {
      if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
        SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
        if (c != null) {
          c.deleteMessages(tgx101DeleteAnchor(view));
        }
        return;
      }
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        final int size = selectedMessageIds.size();
        final MessageWithProperties[] messages = new MessageWithProperties[size];
        for (int i = 0; i < size; i++) {
          long messageId = selectedMessageIds.keyAt(i);
          TGMessage m = selectedMessageIds.valueAt(i);
          TdApi.Message message = m.getMessage(messageId);
          TdApi.MessageProperties properties = m.lastMessageProperties(messageId);
          messages[i] = new MessageWithProperties(message, properties);
        }
        // TGx101: confirmation drops down under the delete button instead of a bottom sheet
        tdlib.ui().showDeleteDropdown(this, messages, tgx101DeleteAnchor(view), () -> finishSelectMode(-1));
      }
    } else if (id == R.id.menu_btn_retry) {
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        int count = 0;
        long lastMediaGroupId = 0;
        long lastChatId = 0;
        for (int i = 0; i < selectedMessageIds.size(); i++) {
          long messageId = selectedMessageIds.keyAt(i);
          TdApi.Message message = selectedMessageIds.valueAt(i).getMessage(messageId);
          if (lastChatId != message.chatId || lastMediaGroupId != message.mediaAlbumId || lastMediaGroupId == 0) {
            lastChatId = message.chatId;
            lastMediaGroupId = message.mediaAlbumId;
            count++;
          }
        }
        if (count > 0) {
          showTgx101Dropdown(R.id.menu_btn_retry, new int[] {R.id.btn_messageResend}, new String[] {Lang.plural(R.string.ResendXMessages, count)}, new int[] {R.drawable.baseline_repeat_24}, optionId -> {
            if (optionId == R.id.btn_messageResend) {
              resendSelectedMessages();
              finishSelectMode(-1);
            }
          });
        }
      }
    } else if (id == R.id.menu_btn_up) {
      moveSearchSelection(true);
    } else if (id == R.id.menu_btn_down) {
      moveSearchSelection(false);
    }
  }

  private void resendSelectedMessages () {
    if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
      // TGx101: only the failed ones — a selected album also holds its sent parts
      java.util.List<TdApi.Message> failed = new java.util.ArrayList<>();
      for (int i = 0; i < selectedMessageIds.size(); i++) {
        TdApi.Message message = selectedMessageIds.valueAt(i).getMessage(selectedMessageIds.keyAt(i));
        if (message != null) failed.add(message);
      }
      tdlib.tgx101ResendFailed(getChatId(), failed);
    }
  }

  public boolean isChatFocused () {
    return manager.isFocused();
  }

  private boolean resetOnFocus;

  public void setResetOnFocus () {
    if (!this.resetOnFocus) {
      this.resetOnFocus = true;
      tdlib.context().global().addAccountListener(this);
    }
  }

  private void clearResetOnFocus () {
    if (this.resetOnFocus) {
      this.resetOnFocus = false;
      tdlib.context().global().removeAccountListener(this);
    }
  }

  @Override
  public void onAccountSwitched (TdlibAccount newAccount, TdApi.User profile, int reason, TdlibAccount oldAccount) {
    if (tdlib.id() != newAccount.id) {
      clearResetOnFocus();
    }
  }

  private static HashSet<String> shownTutorials;

  private void showMessageMenuTutorial () {
    if (sendShown.getValue() && !areScheduledOnly() && !isInputLess() && canWriteMessages() && hasSendBasicMessagePermission() && !isEditingMessage() && !isSecretChat() && isFocused() && !sendButton.inInlineMode()) {
      long tutorialFlag;
      if (isSelfChat()) {
        tutorialFlag = Settings.TUTORIAL_SET_REMINDER;
      } else {
        tutorialFlag = Settings.TUTORIAL_SCHEDULE;
      }
      if (Settings.instance().needTutorial(tutorialFlag)) {
        long userId = tdlib.chatUserId(getChatId());
        boolean canSendOnceOnline = !isSelfChat() && tdlib.cache().userLastSeenAvailable(userId);
        String tutorialKey = tutorialFlag + (isSelfChat() ? "_self" : canSendOnceOnline ? "_online" : isChannel() ? "_channel" : "");
        if ((shownTutorials == null || !shownTutorials.contains(tutorialKey)) && org.thunderdog.challegram.Tgx101Hints.take(org.thunderdog.challegram.Tgx101Hints.HOLD_TO_SCHEDULE)) { // TGx101: twice at most
          if (shownTutorials == null)
            shownTutorials = new HashSet<>();
          shownTutorials.add(tutorialKey);
          if (isSelfChat()) {
            showBottomHint(R.string.HoldToRemind);
          } else if (canSendOnceOnline) {
            showBottomHint(Lang.getStringBold(R.string.HoldToSchedule2, tdlib.cache().userFirstName(userId)), false);
          } else if (isChannel()) {
            showBottomHint(R.string.HoldToSilentBroadcast);
          } else {
            showBottomHint(R.string.HoldToSchedule);
          }
        }
      }
    }
  }

  public void openVoiceChatInvitation (TdApi.InternalLinkTypeVideoChat invitation) {
    tdlib.ui().openVoiceChatInvitation(this, invitation);
  }

  private boolean promptDraftPrefillOnFocus;

  public boolean fillDraft (TdApi.FormattedText fillDraft, boolean checkCurrentDraft) {
    if (Td.isEmpty(fillDraft)) {
      return false;
    }
    Runnable act = () -> {
      if (inputView != null) {
        inputView.setDraft(new TdApi.DraftMessageContentText(fillDraft, null));
      }
    };
    TdApi.DraftMessage currentDraft = getDraftMessage();
    if (checkCurrentDraft && !Td.isEmpty(currentDraft)) {
      TdApi.FormattedText currentText = Td.textContent(currentDraft);
      if (!Td.isEmpty(currentText) && !Td.equalsTo(currentText, fillDraft)) {
        showWarning(Lang.getMarkdownString(this, R.string.DraftPreFillWarning), isConfirmed -> {
          if (isConfirmed) {
            act.run();
          }
        });
        return true;
      }
    }
    act.run();
    return true;
  }

  private @Nullable MessageId tgx101PendingHighlight;


  @Override
  public void onFocus () {
    tgx101ResetMotion("focus");
    tgx101CheckRoom();
    UI.post(() -> org.thunderdog.challegram.navigation.RootDrawable.tgx101SidesChanged(context()), 400);
    if (attachedFiles != null && attachedFiles.getAlpha() < 1f) {
      attachedFiles.animate().cancel();
      attachedFiles.animate().alpha(1f).setDuration(150L).start();
    }
    tgx101Shown = new java.lang.ref.WeakReference<>(this);
    super.onFocus();
    // (user 2026-12-18 «последние 3 чата, в которых я был, — зарезервировать место в «Поделиться»»): the chats opened last
    if (chat != null && !isInForceTouchMode() && !inPreviewMode() && !areScheduledOnly()) Tgx101ShareOrder.recordOpened(tdlib, chat.id);
    tgx101RedrawGlass("focus"); // (vivo 21:16 «после возврата в чат поле просвечивает»): the glass took the list mid-way in
    if (tgx101NeedTopicsUnder && chat != null) {
      tgx101NeedTopicsUnder = false;
      Tgx101TopicsController.ensureTopicsUnder(this, chat); // back from the group's feed — to its topics
    }
    tgx101Leaving = false;
    tgx101ResetOnHide = false; // a cancelled back: tgx101ResetMotion above has done it
    syncFloatingReplyBar(); // a chat screen used again for another chat starts with its own bar's state
    if (tgx101PaddingSkippedLeaving) {
      tgx101PaddingSkippedLeaving = false;
      updateFloatingListPadding();
    }
    tgx101BackToChatsFromSaved();
    if (tgx101PendingHighlight != null) {
      MessageId id = tgx101PendingHighlight;
      tgx101PendingHighlight = null;
      // the pinned list's «→» flashes the message, as a reply jump does (user 2026-10-19 «без подсвечивания» — before,
      // per 2026-10-07, only reply jumps flashed)
      org.thunderdog.challegram.component.chat.MessagesManager.tgx101AllowFlashOnce(id.getMessageId());
      manager.tgx101LongGlideOnce = true;
      highlightMessage(id);
    }
    tgx101UpdateMicExclusion();
    tgx101DropPreventHideKeyboard();
    updateBottomWrapOffset(); // TGx101
    tgx101UpdateStorageSwitch();
    if (promptDraftPrefillOnFocus) {
      promptDraftPrefillOnFocus = false;
      fillDraft(this.fillDraft, true);
    }
    if (chat != null && !isInForceTouchMode()) {
      TdApi.ChatSource source = tdlib.chatSource(openedFromChatList, chat.id);
      if (source != null && Settings.instance().needTutorial(source)) {
        context().tooltipManager().builder(headerCell)
          .controller(this)
          .preventHideOnTouch(true)
          .fillWidth(true)
          .noPivot(true)
          .needBlink(true)
          .icon(R.drawable.baseline_info_24)
          .chatTextSize()
          .show(tdlib, Lang.getTutorial(this, source))
          .addOnCloseListener(duration -> {
            if (duration >= TimeUnit.SECONDS.toMillis(5)) {
              Settings.instance().markTutorialAsComplete(source);
            }
          })
          .hideDelayed(10, TimeUnit.SECONDS);
      }
      if (voiceChatInvitation != null) {
        openVoiceChatInvitation(voiceChatInvitation);
        voiceChatInvitation = null;
      }
      if (needStartCall) {
        needStartCall = false;
        if (!Passcode.instance().isLockedAndVisible()) {
          tdlib.context().calls().makeCall(this, tdlib.chatUserId(getChatId()), null);
        }
      }
    }
    showMessageMenuTutorial();
    if (!resetOnFocus && !inPreviewMode && !isInForceTouchMode()) {
      TdlibManager.instance().changePreferredAccountId(tdlib.id(), TdlibManager.SWITCH_REASON_CHAT_FOCUS, success -> {
        if (success && isFocused()) {
          resetOnFocus = true;
          resetOnFocus();
        }
      });
    }
    UI.setSoftInputMode(context, Config.DEFAULT_WINDOW_PARAMS);
    if (!inPreviewMode() && tdlib != null) {
      ((MainActivity) context).destroyMessageControllers(tdlib.id());
    }
    if (pagerContentAdapter != null && pagerContentAdapter.isLocked) {
      pagerContentAdapter.isLocked = false;
      pagerContentAdapter.notifyDataSetChanged();
    }
    messagesView.setMessageAnimatorEnabled(true);
    registerRaiseListener();
    manager.setParentFocused(true);
    if (scheduledKeyboardMessageId != 0) {
      openCommandsKeyboard(scheduledKeyboardMessageId, scheduledKeyboard, false, false);
      scheduledKeyboardMessageId = 0;
      scheduledKeyboard = null;
    }
    if (InputView.USE_ANDROID_SELECTION_FIX) {
      if (bottomWrap.getVisibility() == View.VISIBLE && inputView != null && inputView.isEnabled() && !isInputLess()) {
        inputView.setEnabled(false);
        inputView.setEnabled(true);
      }
    }
    if (inputView != null && inputView.isEnabled()) {
      inputView.requestFocus();
    }
    if (emojiScheduled) {
      invalidateEmojiViews(true);
      emojiScheduled = false;
    }
    updateCounters(true);
    if (!inPreviewMode) {
      int stackSize = stackSize();
      if (stackSize == 4 && stackItemAt(2) instanceof CreateGroupController) {
        destroyStackItemAt(2);
        destroyStackItemAt(1);
      } else if (stackSize == 3 && stackItemAt(1) instanceof CreateGroupController) {
        destroyStackItemAt(1);
      }
      destroyStackItemById(R.id.controller_call);
      ViewController<?> c = previousStackItem();
      if (c instanceof ChatsController && ((ChatsController) c).isPicker()) {
        destroyStackItemAt(stackSize() - 2);
      }
    }
    resetOnFocus();
    if (openKeyboard) {
      openKeyboard = false;
      Keyboard.show(inputView);
    }
    // showEmojiSuggestionsIfTemporarilyHidden();
    // tdlib.context().changePreferredAccountId(tdlib.id(), TdlibManager.SWITCH_REASON_CHAT_FOCUS);
  }

  /** TGx101: the top of the message field in the window (0 — none), for a notification's picture of this chat */
  public int tgx101FieldTopInWindow () {
    if (bottomWrap == null || bottomWrap.getVisibility() != View.VISIBLE || bottomWrap.getHeight() == 0) return 0;
    int[] loc = new int[2];
    bottomWrap.getLocationInWindow(loc);
    return loc[1];
  }

  /** TGx101: the keyboard is sliding and the chat rides it */
  public boolean tgx101IsKeyboardRiding () {
    return tgx101ImeRiding || tgx101Closing();
  }

  /** TGx101: the chat has its messages laid out — a notification's cover can go */
  public boolean tgx101ReadyToShow () {
    return manager.getAdapter().getMessageCount() > 0;
  }

  /** TGx101: the chat looks finished — its first page of messages laid out where it will stay */
  public boolean tgx101FullyShown () {
    return manager.tgx101FirstPageShown();
  }

  private static final int[] TGX101_AUTO_DELETE = {0, 86400, 7 * 86400, 31 * 86400};

  private static String tgx101AutoDeleteName (int seconds) {
    switch (seconds) {
      case 0: return Lang.getString(R.string.Tgx101AutoDeleteOff);
      case 86400: return Lang.getString(R.string.Tgx101AutoDeleteDay);
      case 7 * 86400: return Lang.getString(R.string.Tgx101AutoDeleteWeek);
      case 31 * 86400: return Lang.getString(R.string.Tgx101AutoDeleteMonth);
    }
    return Lang.getDuration(seconds);
  }

  private void tgx101ShowAutoDelete () {
    if (chat == null) return;
    if (!isSecretChat()) {
      tgx101ShowAutoDeleteList();
      return;
    }
    final long chatId = chat.id;
    final int current = chat.messageAutoDeleteTime;
    int[] optionIds = {R.id.btn_tgx101AutoDelete0, R.id.btn_tgx101AutoDelete1, R.id.btn_tgx101AutoDelete2, R.id.btn_tgx101AutoDelete3};
    String[] titles = new String[optionIds.length];
    int[] icons = new int[optionIds.length];
    for (int i = 0; i < optionIds.length; i++) {
      titles[i] = tgx101AutoDeleteName(TGX101_AUTO_DELETE[i]) + (TGX101_AUTO_DELETE[i] == current ? " ✓" : "");
      icons[i] = i == 0 ? R.drawable.baseline_cancel_24 : R.drawable.baseline_auto_delete_24;
    }
    showOptions(Lang.getString(R.string.Tgx101AutoDeleteInfo), optionIds, titles, null, icons, (itemView, optionId) -> {
      for (int i = 0; i < optionIds.length; i++) {
        if (optionIds[i] == optionId && TGX101_AUTO_DELETE[i] != current) {
          org.thunderdog.challegram.Tgx101Diag.mark("auto-delete: " + TGX101_AUTO_DELETE[i] + " s");
          tdlib.setChatMessageAutoDeleteTime(chatId, TGX101_AUTO_DELETE[i]);
        }
      }
      return true;
    });
  }

  // TGx101 (user 2026-11-20): off, a day, a week, a month, a year, one's own period (picked on a wheel, remembered; a hold
  // picks it anew, «Hold to change» once)
  private void tgx101ShowAutoDeleteList () {
    final long chatId = chat.id;
    final int current = tdlib.chatTTL(chatId);
    final int[] values = {0, 86400, 604800, 2678400, 31536000};
    final int[] optionIds = {R.id.btn_tgx101AutoDelete0, R.id.btn_tgx101AutoDelete1, R.id.btn_tgx101AutoDelete2, R.id.btn_tgx101AutoDelete3, R.id.btn_tgx101AutoDelete4, R.id.btn_tgx101AutoDeleteOwn};
    final int own = Settings.instance().pmc().getInt("tgx101_autodelete_own", 0);
    String[] titles = new String[optionIds.length];
    int[] icons = new int[optionIds.length];
    String[] names = {Lang.getString(R.string.Off), Lang.plural(R.string.xDays, 1), Lang.plural(R.string.xWeeks, 1), Lang.plural(R.string.xMonths, 1), Lang.plural(R.string.xYears, 1)};
    for (int i = 0; i < values.length; i++) {
      titles[i] = names[i] + (values[i] == current ? " ✓" : "");
      icons[i] = i == 0 ? R.drawable.baseline_cancel_24 : R.drawable.baseline_auto_delete_24;
    }
    titles[5] = (own > 0 ? Lang.getString(R.string.Tgx101AutoDeleteOwn, Lang.getDuration(own)) : Lang.getString(R.string.Tgx101AutoDeleteOwnSet))
      + (own > 0 && own == current ? " ✓" : "");
    icons[5] = R.drawable.baseline_schedule_24;
    if (own > 0 && !Settings.instance().pmc().getBoolean("tgx101_autodelete_own_hint", false)) {
      Settings.instance().pmc().putBoolean("tgx101_autodelete_own_hint", true);
      UI.showToast(R.string.Tgx101SendOwnTimeHint, Toast.LENGTH_LONG);
    }
    final RunnableData<Integer> pickOwn = seconds -> {
      Settings.instance().pmc().putInt("tgx101_autodelete_own", seconds);
      tdlib.setChatMessageAutoDeleteTime(chatId, seconds);
    };
    showOptions(Lang.getString(R.string.Tgx101ChatAutoDelete), optionIds, titles, null, icons, new org.thunderdog.challegram.util.OptionDelegate() {
      @Override
      public boolean onOptionItemPressed (View optionItemView, int id) {
        if (id == R.id.btn_tgx101AutoDeleteOwn) {
          if (own > 0) {
            if (own != current) tdlib.setChatMessageAutoDeleteTime(chatId, own);
          } else {
            tdlib.ui().tgx101PickAutoDeletePeriod(context(), current, pickOwn);
          }
          return true;
        }
        for (int i = 0; i < values.length; i++) {
          if (optionIds[i] == id && values[i] != current) tdlib.setChatMessageAutoDeleteTime(chatId, values[i]);
        }
        return true;
      }

      @Override
      public boolean onOptionItemLongPressed (View optionItemView, int id) {
        if (id != R.id.btn_tgx101AutoDeleteOwn) return false;
        tdlib.ui().tgx101PickAutoDeletePeriod(context(), own > 0 ? own : current, pickOwn);
        return true;
      }
    });
  }

  private void resetOnFocus () {
    if (resetOnFocus && navigationController() != null) {
      clearResetOnFocus();
      NavigationStack stack = navigationController().getStack();
      stack.destroyAllButSaveLast(1);
      MainController c = new MainController(context, tdlib);
      c.getValue();
      stack.insert(c, 0);
    }
  }

  @Override
  public final boolean shouldDisallowScreenshots () {
    return !Config.ENABLE_TEST_HOOKS && ((chat != null && (isSecretChat() || chat.hasProtectedContent || manager.hasVisibleProtectedContent())) || super.shouldDisallowScreenshots());
  }

  @Override
  public void onPrepareToShow () {
    tgx101Leaving = false; // opened again (the chat may be reused): coming in, not leaving
    tgx101ApplyRestPadding("opened again");
    super.onPrepareToShow();
    triggerOneShot = false;
    if (headerCell != null) { // Fix for new profiles
      headerCell.setTranslationX(0f);
    }
    tdlib.ui().updateTTLButton(R.id.menu_secretChat, headerView, chat, true);
    shareItem();
    if (!StringUtils.isEmpty(previewSearchQuery) && headerView != null) {
      headerView.openSearchMode(false, false);
      setSearchInput(previewSearchQuery);
      lastMessageSearchQuery = previewSearchQuery;
      previewSearchQuery = null;
      return;
    }
    if (previewSearchSender != null && headerView != null) {
      viewMessagesFromSender(previewSearchSender, false);
    }
  }

  public boolean canSaveDraft () {
    return canWriteMessagesOrWaitingForReply() && getChatId() != 0 && !inPreviewMode() && !isInForceTouchMode();
  }

  // TGx101: the text being typed or edited outlives a crash, see Tgx101TypedKeep

  private boolean tgx101TypedScheduled;
  private final Runnable tgx101KeepTyped = this::tgx101KeepTypedNow;

  private void tgx101KeepTypedNow () {
    tgx101TypedScheduled = false;
    if (inputView == null || isDestroyed() || isSendingText || isSecretChat() || !canSaveDraft()) return;
    String text = inputView.getInput();
    if (text.trim().isEmpty()) return;
    org.thunderdog.challegram.data.Tgx101TypedKeep.save(tgx101TypedKey(), isEditingMessage() && editContext != null ? editContext.message.id : 0, text);
  }

  private String tgx101TypedKey () {
    TdApi.MessageTopic topic = messageThread != null ? messageThread.getMessageTopicId() : getMessageTopicId();
    return tdlib.id() + "_" + getChatId() + (topic != null ? "_" + Integer.toHexString(topic.toString().hashCode()) : "");
  }

  private void tgx101ForgetTyped () {
    UI.removePendingRunnable(tgx101KeepTyped);
    tgx101TypedScheduled = false;
    if (getChatId() != 0 && !inPreviewMode() && !isInForceTouchMode()) org.thunderdog.challegram.data.Tgx101TypedKeep.forget(tgx101TypedKey());
  }

  private void tgx101RestoreTyped () {
    UI.removePendingRunnable(tgx101KeepTyped); // of the chat this screen showed before
    tgx101TypedScheduled = false;
    if (inputView == null || isSecretChat() || !canSaveDraft()) return;
    final String key = tgx101TypedKey();
    org.thunderdog.challegram.data.Tgx101TypedKeep.take(key, kept -> {
      if (isDestroyed() || inputView == null || !canSaveDraft() || !key.equals(tgx101TypedKey()) || isEditingMessage() || inputView.textChangedSinceChatOpened()) return;
      org.thunderdog.challegram.Tgx101Diag.mark("typed text kept through a crash: " + kept.text.length() + " chars, editing " + (kept.editedMessageId != 0));
      if (kept.editedMessageId == 0) {
        TdApi.DraftMessage draft = getDraftMessage();
        if (draft != null && draft.date * 1000L > kept.savedAt) return; // saved later, maybe on another device
        tgx101PutTyped(kept.text);
        inputView.setTextChangedSinceChatOpened(true); // leaving the chat saves it as its draft
        return;
      }
      tdlib.getMessage(getChatId(), kept.editedMessageId, message -> {
        if (message == null) return;
        tdlib.getMessageProperties(message, properties -> runOnUiThreadOptional(() -> {
          if (inputView == null || !key.equals(tgx101TypedKey()) || isEditingMessage() || inputView.textChangedSinceChatOpened()) return;
          if (properties == null || !properties.canBeEdited) return;
          tgx101FillEdit(new MessageWithProperties(message, properties));
          tgx101PutTyped(kept.text);
        }));
      });
    });
  }

  private void tgx101PutTyped (String text) {
    inputView.setInput(text, true, false);
    updateSendButton(text, false);
  }

  private void saveDraft () {
    // TGx101 (user video 2026-11-02 22:44, forum topics: a draft typed and left wasn't kept, a cleared one stayed): why
    // a draft is or isn't saved, and what Telegram answers
    org.thunderdog.challegram.Tgx101Diag.mark("draft: save? can " + canSaveDraft() + ", editing " + isEditingMessage()
      + ", changed " + (inputView != null && inputView.textChangedSinceChatOpened()) + ", focused " + isFocused()
      + ", thread " + (messageThread != null) + ", forum topic " + tgx101InForumTopic() + ", text " + (inputView != null ? inputView.getText().length() : -1));
    if (canSaveDraft()) {
      if (isEditingMessage()) {
        // TODO save local draft
      } else if (inputView != null && inputView.textChangedSinceChatOpened() && isFocused()) {
        // TGx101 (4PDA 2026-11-02, Android 5, forum topics: «сообщения отправил, а в ветках фантомы этих сообщений как
        // черновики»): the field is emptied only once the server has the message — a draft saved before that (leaving the
        // topic, the reply bar going with the send) kept the text that was already sent. Text on its way is no draft
        final TdApi.FormattedText outputText = isSendingText ? new TdApi.FormattedText("", new TdApi.TextEntity[0]) : inputView.getOutputText(false);
        if (isSendingText) org.thunderdog.challegram.Tgx101Diag.mark("draft: saved empty — the field's text is being sent");
        final @Nullable ReplyInfo replyTo = getCurrentReplyId();
        final long date = tdlib.currentTime(TimeUnit.SECONDS);
        final TdApi.DraftMessageContentText draftText = new TdApi.DraftMessageContentText(
          outputText,
          findTargetContext().linkPreviewOptions
        );
        final TdApi.DraftMessage draftMessage = new TdApi.DraftMessage(
          replyTo != null ? replyTo.toInputMessageReply() : null,
          (int) date,
          draftText,
          0,
          null
        );
        final long outputChatId = messageThread != null ? messageThread.getChatId() : getChatId();
        TdApi.MessageTopic topicId = messageThread != null ? messageThread.getMessageTopicId() : getMessageTopicId();
        if (messageThread != null) {
          messageThread.setDraft(draftMessage);
        } else if (tgx101InForumTopic()) {
          tgx101TopicDraft = !Td.isEmpty(draftMessage) ? draftMessage : null;
        }
        tgx101ForgetTyped(); // the draft has it now
        final int draftLength = outputText.text.length();
        tdlib.send(new TdApi.SetChatDraftMessage(
          outputChatId,
          topicId,
          !Td.isEmpty(draftMessage) ? draftMessage : null
        ), (ok, error) -> org.thunderdog.challegram.Tgx101Diag.mark("draft: set " + draftLength + " chars in chat " + outputChatId
          + ", topic " + (topicId != null ? topicId.getClass().getSimpleName() : "none") + " → " + (error != null ? "error " + error.code + " " + error.message : "ok")));
        if (hasAttachedFiles()) {
          // TODO save local draft ?
        }
      }
    }
  }

  @Override
  public void onCleanAfterHide () {
    super.onCleanAfterHide();
    collapsePinnedMessagesBar(false);
    // the chat slid off screen: what was held while it left is put now (was polled every 60 ms)
    if (tgx101ResetOnHide && !isFocused() && messagesView != null) {
      tgx101ResetOnHide = false;
      tgx101ResetMotion("blur (off screen)");
      tgx101ApplyRestPadding("left");
    }
    tgx101PaddingAfterLeaving();
  }

  public void collapsePinnedMessagesBar (boolean animated) {
    if (pinnedMessagesBar != null) {
      pinnedMessagesBar.collapse(animated);
    }
  }

  private boolean tgx101KeepKeyboardGoingBack () {
    if (!areScheduled || !getKeyboardState() || navigationController() == null || !navigationController().isAnimatingBackward()) return false;
    ViewController<?> below = previousStackItem();
    return below instanceof MessagesController && ((MessagesController) below).getChatId() == getChatId() && !((MessagesController) below).areScheduled;
  }

  // TGx101 (user 2026-10-18 voice note «при записи голосового свайп влево должен только отменять запись»; 2026-10-19
  // «защита не сработала»): the mic sits at the right edge — with gesture navigation a slide from there was the system's
  // «back». The area from the mic to the screen's edge is kept out of it (the button's own rect left the strip between it
  // and the edge, where the finger often lands), and only while this chat is the one on screen: a chat kept in memory
  // or the prepared storage blocked «back» at that spot on other screens
  private static final boolean TGX101_HOLD_IME_ON_BACK = false;
  private final android.graphics.Rect tgx101MicExclusion = new android.graphics.Rect();
  private int[] tgx101MicLoc, tgx101RootLoc;
  private void tgx101UpdateMicExclusion () {
    tgx101UpdateMicExclusion(true);
  }

  private void tgx101UpdateMicExclusion (boolean allow) {
    if (Build.VERSION.SDK_INT < 29 || contentView == null) return;
    boolean on = allow && recordButton != null && isFocused() && recordButton.isShown() && recordButton.getWidth() > 0;
    if (!on) {
      if (!tgx101MicExclusion.isEmpty()) {
        tgx101MicExclusion.setEmpty();
        contentView.setSystemGestureExclusionRects(java.util.Collections.emptyList());
      }
      return;
    }
    if (tgx101MicLoc == null) {
      tgx101MicLoc = new int[2];
      tgx101RootLoc = new int[2];
    }
    recordButton.getLocationInWindow(tgx101MicLoc);
    contentView.getLocationInWindow(tgx101RootLoc);
    int left = tgx101MicLoc[0] - tgx101RootLoc[0], top = tgx101MicLoc[1] - tgx101RootLoc[1];
    boolean rtl = Lang.rtl();
    int from = rtl ? 0 : left, to = rtl ? left + recordButton.getWidth() : contentView.getWidth();
    if (tgx101MicExclusion.left == from && tgx101MicExclusion.top == top && tgx101MicExclusion.right == to && tgx101MicExclusion.bottom == top + recordButton.getHeight()) return;
    tgx101MicExclusion.set(from, top, to, top + recordButton.getHeight());
    contentView.setSystemGestureExclusionRects(java.util.Collections.singletonList(new android.graphics.Rect(tgx101MicExclusion)));
  }

  @Override
  public void onBlur () {
    tgx101Leaving = true;
    tgx101UnfoldAtOnce();
    // (vivo video 2026-12-18 22:54 «после сбросить как-то долго окно было»): the files' strip lives on the window's root,
    // not in the chat — it stayed over the chat list ~10 frames after the chat had gone, then vanished at once. It fades
    // out as the chat starts to leave, and back in if the chat is focused again
    if (attachedFiles != null && attachedFiles.getParent() != null && attachedFiles.getAlpha() > 0f) {
      float scale = U.getAnimationScale(context());
      attachedFiles.animate().cancel();
      attachedFiles.animate().alpha(0f).setDuration(scale > 0f && scale < 1f ? (long) (120 / scale) : 120L).start();
    }
    if (tgx101Shown != null && tgx101Shown.get() == this) tgx101Shown = null;
    tgx101UpdateMicExclusion(false);
    if (tgx101StorageSwitch != null) tgx101StorageSwitch.setKeyboardShown(false); // TGx101: a keyboard closed elsewhere would leave it hidden
    // (user video 2026-10-22 12:32 «прыжок на 20-й секунде»: back pressed while the keyboard went down — the field was put
    // in place at once, −893 px in one frame on the leaving chat): while the chat slides away the field keeps riding the
    // keyboard; the rest is reset once it is off screen (a cancelled back is reset by onFocus)
    if (navigationController() != null && navigationController().isAnimating() && messagesView != null) {
      tgx101ResetOnHide = true; // done in onCleanAfterHide, when the chat is off screen (no 60 ms polling, user 2026-12-14)
    } else {
      tgx101ResetMotion("blur");
    }
    if (isEditingMessage()) tgx101ForgetTyped(); // left on purpose: not a crash
    saveDraft();
    if (inputView != null) {
      inputView.tgx101DismissSelectionBar();
    }

    // (user 2026-11-30 19:23, journal «layout asked during back swipe … onApplyWindowInsets»): back in the app with the
    // keyboard up and a swipe back at once — the keyboard went down mid-swipe and the leaving chat was rebuilt under
    // the finger. The keyboard now stays while the chat slides off and goes once it is gone (a cancelled swipe keeps it)
    // (user 2026-12-01 13:37 «после правки — подозрительные скачки, и клавиатура, доезжающая уже после выхода из чата, выглядит не
    // очень… если других вариантов пока нет — верни как было»): off — the keyboard goes as the swipe starts, as before 30.11
    boolean tgx101HoldIme = TGX101_HOLD_IME_ON_BACK && !preventHideKeyboard && navigationController() != null && navigationController().tgx101IsLeaving(this) &&
      context().isKeyboardVisible() && inputView != null && inputView.hasFocus() && !tgx101KeepKeyboardGoingBack();
    if (tgx101HoldIme) {
      preventHideKeyboardOnBlur();
      navigationController().tgx101HoldImeUntilGone(this);
      org.thunderdog.challegram.Tgx101Diag.mark("back: the keyboard stays until the chat is gone");
    }

    super.onBlur();

    messagesView.stopScroll();

    if (preventHideKeyboard) {
      preventHideKeyboard = false;
    } else if (tgx101HoldIme) {
      // hidden by the navigation once the slide is over
    } else if (tgx101KeepKeyboardGoingBack()) {
      // TGx101 (user's Vivo video 21:01): back from «Scheduled» with the keyboard up hid it and the chat below opened it
      // again — the screen jumped twice; the chat below keeps its input focused, so the keyboard just stays
      org.thunderdog.challegram.Tgx101Diag.mark("scheduled: back with the keyboard kept");
    } else {
      hideSoftwareKeyboard();
    }
    unregisterRaiseListener();
    manager.setParentFocused(false);

    if (translationPopup != null) {
      translationPopup.hidePopupWindow(true);
    }
    cancelSheduledKeyboardOpeningAndHideAllKeyboards();
    // hideEmojiSuggestionsTemporarily();
    // closeEmojiKeyboard();
    // Media.instance().stopVoice();
  }

  private boolean messagesHidden;

  private void setHideMessages (boolean hide) {
    if (this.messagesHidden != hide) {
      this.messagesHidden = hide;
      manager.setParentHidden(hide);
      // messagesView.setVisibility(hide ? View.GONE : View.VISIBLE);
      // TODO checkPinnedMessage();
      if (hide) {
        setScrollToBottomVisible(false, isFocused());
      }
    }
  }

  private void checkLinkedChat () {
    long supergroupId = ChatId.toSupergroupId(getChatId());
    TdApi.SupergroupFullInfo info = supergroupId != 0 ? tdlib.cache().supergroupFull(supergroupId) : null;
    long linkedChatId = info != null ? info.linkedChatId : 0;
    if (this.linkedChatId != linkedChatId) {
      this.linkedChatId = linkedChatId;
      updateBottomBar(true);
    }
  }

  private void checkRestriction () {
    if (!inPreviewMode() && !isEventLog()) {
      setHideMessages(tdlib.chatRestricted(chat));
    }
  }

  @Override
  public void onActivityPause () {
    super.onActivityPause();
    checkBroadcastingSomeAction();
    unregisterRaiseListener();
    manager.setParentPaused(true);
    saveDraft();
    if (!getKeyboardState() && !isInputLess()) {
      enableOnResume = true;
      if (inputView != null) {
        inputView.setEnabled(false);
      }
    }
    /* FIXME I hope it works fine

    emojiState = false;
    closeEmojiKeyboard();*/
  }

  @Override
  public void onActivityResume () {
    super.onActivityResume();
    checkBroadcastingSomeAction();
    registerRaiseListener();
    manager.setParentPaused(false);
    if (enableOnResume) {
      UI.unlock(this, 200l);
    }
  }

  @Override
  public void destroy () {
    if (BuildConfig.TGX101_DIAG && isInForceTouchMode()) {
      // (2026-12-09, the preview from the chat's menu went blank «Загрузка сообщений» while still on screen): who closes it
      StringBuilder b = new StringBuilder();
      StackTraceElement[] st = new Throwable().getStackTrace();
      for (int i = 1; i < Math.min(st.length, 9); i++) {
        String c = st[i].getClassName();
        b.append(' ').append(c.substring(c.lastIndexOf('.') + 1)).append('.').append(st[i].getMethodName()).append(':').append(st[i].getLineNumber());
      }
      org.thunderdog.challegram.Tgx101Diag.mark("preview chat destroyed, by" + b);
    }
    UI.removePendingRunnable(tgx101CloseEmojiFallback); // a global post: it would run on the closed chat
    // (user 2026-11-13 «плеер не включился», log 20:46: the track played, the field's player never heard of it): this
    // screen is reused for the next chat after destroy(), and the player was made only once with the view — it is put
    // away here and taken down only with the screen itself (below)
    if (tgx101InputPlayer != null) tgx101InputPlayer.setExpanded(false, false);
    resetSelectableControl();

    discardAttachedFiles(false);
    setScrollToBottomVisible(false, false);
    applyPlayerOffset(0f, 0f);
    hideActionButton();
    setBroadcastAction(TdApi.ChatActionCancel.CONSTRUCTOR);

    cancelJumpToDate();
    cancelAdminsRequest();
    resetSearchControls();
    triggerOneShot = true;

    if (searchByAvatarView != null) {
      searchByAvatarView.performDestroy();
    }
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.dismiss();
    }
    canSendMessageToUser = null;

    if (manager != null) {
      manager.destroy(this);
    }
    if (attachedFiles != null) {
      context.removeFromRoot(attachedFiles);
    }

    if (tooltipInfo != null) {
      tooltipInfo.destroy();
      tooltipInfo = null;
    }

    if (emojiLayout != null) {
      emojiLayout.reset();
    }

    if (wallpaperViewBlurPreview != null) {
      wallpaperViewBlurPreview.performDestroy();
    }

    if (backgroundParamsView != null) {
      backgroundParamsView.performDestroy();

      if (inWallpaperMode() && !inWallpaperPreviewMode()) {
        TGBackground background = tdlib.settings().getWallpaper(Theme.getWallpaperIdentifier());
        if (background != null && background.isWallpaper()) {
          tdlib.settings().setWallpaper(TGBackground.newBlurredWallpaper(tdlib, background, backgroundParamsView.isBlurred()), true, Theme.getWallpaperIdentifier());
        }
      }
    }

    botStartArgument = null;

    // switch pm state
    clearSwitchPmButton();

    // edit message state

    resetEditState();

    setInputBlockFlags(0);

    if (inputView != null) {
      String inputText = inputView.getInput();
      if (inputText.isEmpty()) {
        updateSendButton("", false);
      } else {
        inputView.setText("");
      }
    }

    if (pagerContentAdapter != null) {
      pagerContentAdapter.destroy();
    }

    // toast shit

    forceHideToast();

    pinnedMessagesBar.performDestroy();
    if (tgx101VoiceBar != null) tgx101VoiceBar.performDestroy();

    if (requestsView != null) {
      requestsView.performDestroy();
    }

    if (reactionsButton != null) {
      reactionsButton.performDestroy();
    }

    if (sendButton != null) {
      sendButton.destroySlowModeCounterController();
    }

    // messagesView.clear();

    closeEmojiKeyboard();
    clearScheduledKeyboard();

    setSearchTransformFactor(0f, false);

    if (headerCell != null) {
      headerCell.pause();
    }

    Views.destroyRecyclerView(messagesView);

    // TODO chat = null;

    if (destroyInstance || !reuseEnabled) {
      super.destroy();
      if (tgx101InputPlayer != null) {
        tgx101InputPlayer.destroy();
        tgx101InputPlayer = null;
      }
      if (liveLocation != null) {
        liveLocation.destroy();
        liveLocation = null;
      }
      if (pinnedMessagesBar != null)
        pinnedMessagesBar.completeDestroy();
      if (replyBarView != null)
        replyBarView.completeDestroy();
      if (topBar != null)
        topBar.performDestroy();
      if (replyBarView != null)
        replyBarView.performDestroy();
      recordButton.performDestroy();
      if (inputView != null)
        inputView.performDestroy();
      if (wallpaperView != null)
        wallpaperView.performDestroy();
      if (botHelper != null) {
        botHelper.destroy();
      }
      removeStaticListeners();
      Views.destroyRecyclerView(wallpapersList);
      if (wallpapersList != null) {
        ((WallpaperAdapter) wallpapersList.getAdapter()).destroy();
      }
      tdlib.settings().removeJoinRequestsDismissListener(this);
      TGLegacyManager.instance().removeEmojiListener(this);
      tdlib.context().dateManager().removeListener(this);
      if (emojiLayout != null) {
        emojiLayout.destroy();
      }
      manager.release();
    }

    checkBroadcastingSomeAction();

    U.gc();
  }

  // Show more

  public void showMore () {
    if (chat == null) {
      return;
    }

    IntList ids = new IntList(4);
    StringList strings = new StringList(4);

    TdApi.ChatMemberStatus status = tdlib.chatStatus(chat.id);

    if (messageThread != null) {
      if (messageThread.getChatId() != 0 && messageThread.getChatId() != messageThread.getContextChatId()) {
        // TGx101 (user 2026-10-27 14:20, as the official app's bubble): the whole discussion chat — first in ⋮
        ids.append(R.id.btn_openLinkedChat);
        strings.append(R.string.Tgx101OpenWholeChat);
      }
      if (!manager.isTotallyEmpty() && !messagesHidden) {
        ids.append(R.id.btn_search);
        strings.append(R.string.Search);
      }
      if (status != null && TD.isAdmin(status) || tdlib.canChangeInfo(chat)) {
        ids.append(R.id.btn_manageGroup);
        strings.append(R.string.ManageGroup);
      }
      if (tdlib.canDeleteMessages(messageThread.getChatId())) {
        TdApi.Message message = messageThread.getOldestMessage();
        TdApi.MessageProperties properties = tdlib.getMessagePropertiesSync(message);
        if (properties.canGetMessageThread && properties.canBeDeletedForAllUsers) {
          ids.append(R.id.btn_deleteThread);
          strings.append(R.string.DeleteThread);
        }
      }
      if (tdlib.chatHasScheduled(messageThread.getChatId())) {
        ids.append(R.id.btn_viewScheduled);
        strings.append(R.string.ScheduledMessages);
      }
      appendAttachMoreItem(ids, strings);
      showMore(ids.get(), strings.get());
      return;
    }

    if (canCallChatUser()) {
      ids.append(R.id.btn_phone_call);
      strings.append(R.string.Call);
      ids.append(R.id.btn_tgx101VideoCall); // TGx101: video calls
      strings.append(R.string.Tgx101VideoCall);
    }

    if (!manager.isTotallyEmpty() && (Config.USE_SECRET_SEARCH || !isSecretChat()) && !messagesHidden) {
      ids.append(R.id.btn_search);
      strings.append(R.string.Search);
    }

    if (!manager.isTotallyEmpty() && !isSecretChat() && !messagesHidden && !areScheduledOnly()) {
      ids.append(R.id.btn_tgx101JumpToDate); // TGx101: our calendar of months with media previews (mockup «Поиск-по-дате»)
      strings.append(R.string.Tgx101JumpToDate);
    }

    if (tdlib.isSelfChat(chat.id) && getMessageTopicId() == null) {
      ids.append(R.id.btn_tgx101SavedByChats); // TGx101: the other look of Saved Messages
      strings.append(needTabs() ? R.string.Tgx101SavedLookChat : R.string.Tgx101SavedLookTgx);
      ids.append(R.id.menu_btn_tgx101SavedSettings); // TGx101: the storage's settings — the only way back to them while the storage is off
      strings.append(R.string.Tgx101SavedSettings);
    }

    if (tdlib.isUserChat(chat.id) && !tdlib.isSelfChat(chat.id) && !tdlib.isBotChat(chat.id) && !isSecretChat()) {
      ids.append(R.id.btn_tgx101ChatBackground); // TGx101: a wallpaper for this chat
      strings.append(R.string.Tgx101ChatBackground);
    }

    if ((!tdlib.isChannel(chat.id) || (status != null && !TD.isLeft(status))) && !tdlib.isSelfChat(chat.id)) {
      // TGx101 (user 2026-11-26, mockup «Меню чата и Ночь» approved): one «Notifications ›» — mute, mute for a while and
      // this chat's settings open as the menu's second page (were two rows: «Mute» and «Notifications»)
      ids.append(R.id.btn_tgx101NotifMenu);
      strings.append(R.string.Notifications);
    }

    if (tdlib.isChannel(chat.id)) {
      ids.append(R.id.btn_tgx101ChatMedia); // TGx101 (user 2026-10-27): this channel's downloads and autoplay
      strings.append(R.string.Tgx101ChatMedia);
    }

    if (tdlib.canReportChatSpam(chat.id)) {
      ids.append(R.id.btn_reportChat);
      strings.append(R.string.Report);
    }

    if (tdlib.canSetPasscode(chat)) {
      ids.append(R.id.btn_setPasscode);
      strings.append(R.string.PasscodeTitle);
    }
    // TGx101: joining a channel / group is in this ⋮ menu — first only with the «Join» bar hidden (user 2026-10-08 18:0x),
    // now always (user's voice note 2026-10-19 «через три точки в канале дать подписаться, или присоединиться в группу»)
    // (2026-12-24): one topic's menu has nothing of the whole group — «Clear history» there cleared every topic
    final boolean inTopic = tgx101InForumTopic();
    if (!inTopic) tdlib.ui().addDeleteChatOptions(getChatId(), ids, strings, !tdlib.isChannel(chat.id), true);

    if (!messagesHidden) {
      if (ChatId.isUserChat(chat.id)) {
        TdApi.User user = tdlib.chatUser(chat);
        if (TD.suggestSharingContact(user)) {
          ids.append(R.id.btn_shareMyContact);
          strings.append(R.string.ShareMyContactInfo);
        }
      }
      if (manager.canRestorePinnedMessage()) {
        ids.append(R.id.btn_showPinnedMessage);
        strings.append(R.string.PinnedMessage);
      }

      if (tdlib.isBotChat(chat) && botHelper != null) {
        if (botHelper.findHelpCommand() != null) {
          ids.append(R.id.btn_botHelp);
          strings.append(R.string.BotHelp);
        }
        if (botHelper.findSettingsCommand() != null) {
          ids.append(R.id.btn_botSettings);
          strings.append(R.string.BotSettings);
        }
      }
    }

    if (linkedChatId != 0 && bottomButtonAction != BOTTOM_ACTION_DISCUSS) {
      ids.append(R.id.btn_openLinkedChat);
      strings.append(tdlib.isChannel(getChatId()) ? R.string.LinkedGroup : R.string.LinkedChannel);
    }
    if (tdlib.hasDirectMessagesChat(getChatId())) {
      ids.append(R.id.btn_openDirectMessages);
      strings.append(R.string.DirectMessages);
    }

    if (BuildConfig.DEBUG) {
      if (TD.isSecretChat(chat.type)) {
        ids.append(R.id.btn_sendScreenshotNotification);
        strings.append("Send screenshot notification");
      }
      if (!hasSendBasicMessagePermission()) {
        ids.append(R.id.btn_debugShowHideBottomBar);
        strings.append("Show/hide bottom bar");
      }
    }

    if (tdlib.isSelfChat(chat.id) && previewSearchFilter == null && messageThread == null) {
      ids.append(R.id.btn_savedMessagesTags);
      strings.append(R.string.SavedTags);
    }

    // TGx101: a forum opened as one feed can switch back to its topics
    if (messageThread == null && messageTopicId == null && !areScheduledOnly() && tdlib.isForum(chat.id)) {
      ids.append(R.id.btn_tgx101ShowTopics);
      strings.append(R.string.Tgx101TopicsShow);
    }

    // TGx101: join the chat's voice chat, or start one
    if (chat.videoChat != null && chat.videoChat.groupCallId != 0 && !areScheduledOnly()) {
      ids.append(R.id.btn_tgx101VoiceChat);
      strings.append(R.string.Tgx101VoiceChatJoin);
    } else if (!inTopic && !areScheduledOnly() && Tgx101GroupCallController.canStart(tdlib, chat)) {
      ids.append(R.id.btn_tgx101VoiceChatStart);
      strings.append(R.string.Tgx101VoiceChatStart);
    }

    // TGx101 (task from 4PDA 2026-11-26 «как массово удалить все свои отправленные сообщения в заданном канале»): every
    // message of mine in this chat (its comments / a group), for everyone
    if (!inTopic && !areScheduledOnly() && messageThread == null && !tdlib.isSelfChat(chat.id) && !isSecretChat()) {
      ids.append(R.id.btn_tgx101DeleteMine);
      strings.append(R.string.Tgx101DeleteMine);
    }

    // TGx101 (user 2026-10-15 «дать возможность включать и выключать автоудаление»): right in the chat menu
    if (!inTopic && !areScheduledOnly() && messageThread == null && !tdlib.isSelfChat(chat.id) && tdlib.canChangeMessageAutoDeleteTime(chat.id)) {
      ids.append(R.id.btn_tgx101AutoDelete);
      strings.append(chat.messageAutoDeleteTime != 0 ? Lang.getString(R.string.Tgx101AutoDeleteOn, tgx101AutoDeleteName(chat.messageAutoDeleteTime)) : Lang.getString(R.string.Tgx101AutoDelete));
    }

    // TGx101: translate every message of the chat into one language
    if (!messagesHidden && !areScheduledOnly() && Settings.instance().getChatTranslateMode() != Settings.TRANSLATE_MODE_NONE) {
      ids.append(R.id.btn_translateWholeChat);
      strings.append(manager.getWholeChatTranslateLanguage() != null ? R.string.TranslateWholeChatOff : R.string.TranslateWholeChat);
    }

    // TGx101: export the chat history to a file (Android 7.0+)
    if (!inTopic && !messagesHidden && Tgx101ChatExport.canExport(chat)) {
      ids.append(R.id.btn_exportChat);
      strings.append(R.string.ChatExport);
    }

    appendAttachMoreItem(ids, strings);
    // TGx101 (user 2026-10-12): «Proxy» right in the chat (switched on in MagiX → «Chat ⋮ menu items»), and the user's order
    ids.append(R.id.btn_tgx101ChatProxy);
    strings.append(R.string.Proxy);
    boolean tgx101HadMedia = ids.indexOf(R.id.btn_tgx101ChatMedia) != -1;
    IntList moreIds = new IntList(4);
    StringList moreStrings = new StringList(4);
    Tgx101BarOrder.applyToChatMenu(ids, strings, moreIds, moreStrings);
    org.thunderdog.challegram.Tgx101Diag.mark("chat menu: " + ids.size() + " items, channel " + tdlib.isChannel(chat.id) + ", media " + tgx101HadMedia + " → " + (ids.indexOf(R.id.btn_tgx101ChatMedia) != -1));
    TdApi.ForumTopic openTopic = tgx101TopicState(chat.id);
    if (openTopic != null && (openTopic.info.isOutgoing || Tgx101TopicsController.canManageTopics(tdlib, chat.id))) {
      ids.append(R.id.btn_tgx101TopicClose);
      strings.append(openTopic.info.isClosed ? R.string.Tgx101TopicReopen : R.string.Tgx101TopicClose);
    }
    int notifAt = ids.indexOf(R.id.btn_tgx101NotifMenu);
    if (notifAt > 0) { // «Notifications ›» first, as on the mockup (after Saved Messages' «as chats», which is first too)
      int[] srcIds = ids.get().clone();
      String[] srcStrings = strings.get();
      ids.clear();
      strings.clear();
      int top = srcIds[0] == R.id.btn_tgx101SavedByChats ? 1 : 0;
      for (int i = 0; i < top; i++) { ids.append(srcIds[i]); strings.append(srcStrings[i]); }
      ids.append(srcIds[notifAt]); strings.append(srcStrings[notifAt]);
      for (int i = top; i < srcIds.length; i++) if (i != notifAt) { ids.append(srcIds[i]); strings.append(srcStrings[i]); }
    }
    // (user 2026-11-27): «More…» in the middle of the plain rows — not among «Notifications ›» on top / «Leave» at the bottom
    tgx101MoreIds = moreIds.get().clone();
    tgx101MoreTitles = moreStrings.get().clone();
    if (tgx101MoreIds.length > 0) {
      int[] srcIds = ids.get().clone();
      String[] srcStrings = strings.get();
      int from = 0, to = srcIds.length;
      while (from < to && (srcIds[from] == R.id.btn_tgx101SavedByChats || srcIds[from] == R.id.btn_tgx101NotifMenu)) from++;
      if (to > from && Tgx101BarOrder.CHAT_LEAVE.equals(Tgx101BarOrder.chatKeyOf(srcIds[to - 1]))) to--;
      // (user 2026-11-29 21:41 «пункт „Ещё“… размещать внизу, как раньше — предпоследним»): right above «Leave»
      int at = to;
      ids.clear();
      strings.clear();
      for (int i = 0; i <= srcIds.length; i++) {
        if (i == at) { ids.append(R.id.btn_tgx101ChatMore); strings.append(Lang.getString(R.string.Tgx101ChatMenuMore)); }
        if (i < srcIds.length) { ids.append(srcIds[i]); strings.append(srcStrings[i]); }
      }
    }
    tgx101MenuIds = ids.get().clone();
    tgx101MenuTitles = strings.get().clone();
    tgx101MenuIcons = new int[tgx101MenuIds.length];
    for (int i = 0; i < tgx101MenuIds.length; i++) tgx101MenuIcons[i] = tgx101ChatMenuIcon(tgx101MenuIds[i]);
    // (user 2026-12-01 20:32 «не должно менять размер»): the card is as wide as «More»'s rows from the start
    if (headerView != null && tgx101MoreTitles != null && tgx101MoreTitles.length > 0) {
      String[] all = new String[tgx101MoreTitles.length + 1];
      System.arraycopy(tgx101MoreTitles, 0, all, 0, tgx101MoreTitles.length);
      all[all.length - 1] = Lang.getString(R.string.Tgx101MenuBack);
      headerView.tgx101ReserveMoreTitles(all);
    }
    showMore(tgx101MenuIds, tgx101MenuTitles, tgx101MenuIcons, 0);
  }

  // TGx101 (user 2026-11-26 «наше окно… простыня», mockup approved): the ⋮ menu with icons; «Notifications ›» as a page
  private int[] tgx101MenuIds, tgx101MenuIcons, tgx101MoreIds;
  private String[] tgx101MenuTitles, tgx101MoreTitles;

  private int tgx101ChatMenuIcon (int id) {
    if (id == R.id.btn_tgx101NotifMenu) return tgx101NotificationsOn() ? R.drawable.baseline_notifications_24 : R.drawable.baseline_notifications_off_24;
    if (id == R.id.btn_clearChatHistory) return R.drawable.baseline_delete_sweep_24;
    if (id == R.id.btn_tgx101TopicClose) return R.drawable.baseline_lock_24;
    if (id == R.id.btn_tgx101AutoDelete) return R.drawable.baseline_auto_delete_24;
    if (id == R.id.btn_exportChat) return R.drawable.baseline_file_download_24;
    if (id == R.id.btn_attachFromMenu) return R.drawable.deproko_baseline_attach_26;
    if (id == R.id.btn_removeChatFromList || id == R.id.btn_removeChatFromListAndStop || id == R.id.btn_removeChatFromListOrClearHistory) return R.drawable.baseline_exit_to_app_24;
    if (id == R.id.btn_returnToChat) return R.drawable.baseline_person_add_24;
    if (id == R.id.btn_manageGroup) return R.drawable.baseline_settings_24;
    if (id == R.id.btn_shareMyContact) return R.drawable.tgx101_share_links_24;
    if (id == R.id.btn_botHelp) return R.drawable.baseline_help_24;
    if (id == R.id.btn_botSettings) return R.drawable.baseline_settings_24;
    if (id == R.id.btn_savedMessagesTags) return R.drawable.baseline_bookmark_24;
    if (id == R.id.menu_btn_tgx101SavedSettings) return R.drawable.baseline_settings_24;
    if (id == R.id.btn_deleteThread) return R.drawable.baseline_delete_24;
    if (id == R.id.btn_tgx101DeleteMine) return R.drawable.baseline_backspace_24;
    if (id == R.id.btn_tgx101ChatMore) return R.drawable.tgx101_more_dots_24;
    if (id == R.id.btn_tgx101ChatMoreBack) return R.drawable.baseline_arrow_back_24; // «стереть своё» — not the clear-history broom (user 2026-11-27 «иконку придумай другую»)
    if (id == R.id.btn_sendScreenshotNotification) return R.drawable.baseline_info_24;
    return Tgx101BarOrder.chatIconOf(Tgx101BarOrder.chatKeyOf(id));
  }

  private void tgx101SetMute (int muteFor) {
    if (chat == null) return;
    TdApi.ForumTopic topic = tgx101TopicState(chat.id);
    if (topic != null) tdlib.setTopicMuteFor(chat.id, topic.info.forumTopicId, topic.notificationSettings, muteFor, null);
    else if (!tgx101InForumTopic()) tdlib.setMuteFor(chat.id, muteFor); // a topic not loaded yet never mutes the whole group
  }

  /** «Silent»: this chat's notifications without a sound (an empty custom sound); a custom sound it had comes back */
  private void tgx101ToggleChatSound (long chatId) {
    org.thunderdog.challegram.telegram.TdlibNotificationManager n = tdlib.notifications();
    me.vkryl.leveldb.LevelDB pmc = org.thunderdog.challegram.unsorted.Settings.instance().pmc();
    String key = "tgx101_silent_" + tdlib.accountId() + "_" + chatId;
    if (n.isSoundEnabled(chatId)) {
      String had = n.hasCustomSound(chatId) ? n.getCustomSound(chatId, null) : null;
      if (had != null) {
        pmc.putString(key, had);
        pmc.putString(key + "_name", n.getCustomSoundName(chatId) != null ? n.getCustomSoundName(chatId) : "");
        pmc.putString(key + "_path", n.getCustomSoundPath(chatId) != null ? n.getCustomSoundPath(chatId) : "");
      } else {
        pmc.remove(key);
      }
      n.setCustomSound(chatId, "", null, null);
      UI.showToast(R.string.Tgx101NotifSilentDone, android.widget.Toast.LENGTH_SHORT);
    } else {
      String had = pmc.getString(key, null);
      if (had != null) {
        n.setCustomSound(chatId, had, pmc.getString(key + "_name", null), pmc.getString(key + "_path", null));
      } else {
        n.setCustomSound(chatId, null, null, null);
      }
      pmc.remove(key);
      UI.showToast(R.string.Tgx101NotifSoundDone, android.widget.Toast.LENGTH_SHORT);
    }
  }

  /** Ctrl+Enter on a hardware keyboard: what the send button would do now (send, or save the edit) */
  public boolean tgx101SendByKeyboard () {
    if (sendButton == null || sendButton.getVisibility() != View.VISIBLE || !sendButton.isEnabled()) return false;
    org.thunderdog.challegram.Tgx101Diag.mark("input: Ctrl+Enter → send");
    return sendButton.performClick();
  }

  /** Every message of mine in the chat, deleted for everyone: counted first, asked, then removed a hundred at a time */
  private void tgx101DeleteMine (long chatId) {
    TdApi.MessageSender me = new TdApi.MessageSenderUser(tdlib.myUserId());
    tdlib.client().send(new TdApi.SearchChatMessages(chatId, null, "", me, 0, 0, 1, null), result -> runOnUiThreadOptional(() -> {
      if (!(result instanceof TdApi.FoundChatMessages) || ((TdApi.FoundChatMessages) result).totalCount <= 0) {
        UI.showToast(R.string.Tgx101DeleteMineNone, android.widget.Toast.LENGTH_SHORT);
        return;
      }
      int total = ((TdApi.FoundChatMessages) result).totalCount;
      showOptions(Lang.getString(R.string.Tgx101DeleteMineConfirm, Lang.plural(R.string.xMessages, total), tdlib.chatTitle(chatId)),
        new int[] {R.id.btn_delete, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.Tgx101DeleteMineGo), Lang.getString(R.string.Cancel)},
        new int[] {OptionColor.RED, OptionColor.NORMAL},
        new int[] {R.drawable.baseline_delete_sweep_24, R.drawable.baseline_cancel_24},
        (v, optionId) -> {
          if (optionId == R.id.btn_delete) {
            org.thunderdog.challegram.Tgx101Diag.mark("delete mine: " + total + " in " + chatId);
            UI.showToast(Lang.getString(R.string.Tgx101DeleteMineStarted, total), android.widget.Toast.LENGTH_SHORT);
            tgx101DeleteMineStep(chatId, me, 0, 0, total);
          }
          return true;
        });
    }));
  }

  private void tgx101DeleteMineStep (long chatId, TdApi.MessageSender me, long fromMessageId, int done, int total) {
    tdlib.client().send(new TdApi.SearchChatMessages(chatId, null, "", me, fromMessageId, 0, 100, null), result -> {
      if (!(result instanceof TdApi.FoundChatMessages)) {
        UI.post(() -> UI.showToast(Lang.getString(R.string.Tgx101DeleteMineDone, done), android.widget.Toast.LENGTH_LONG));
        return;
      }
      TdApi.FoundChatMessages found = (TdApi.FoundChatMessages) result;
      if (found.messages.length == 0) {
        org.thunderdog.challegram.Tgx101Diag.mark("delete mine: done " + done);
        UI.post(() -> UI.showToast(Lang.getString(R.string.Tgx101DeleteMineDone, done), android.widget.Toast.LENGTH_LONG));
        return;
      }
      long[] ids = new long[found.messages.length];
      for (int i = 0; i < ids.length; i++) ids[i] = found.messages[i].id;
      final long next = found.nextFromMessageId != 0 ? found.nextFromMessageId : ids[ids.length - 1];
      tdlib.client().send(new TdApi.DeleteMessages(chatId, ids, true), deleted -> {
        if (deleted instanceof TdApi.Error) {
          // can't for everyone (a deleted account, old messages…): at least here
          tdlib.client().send(new TdApi.DeleteMessages(chatId, ids, false), tdlib.silentHandler());
        }
        int nowDone = done + ids.length;
        if (nowDone % 500 < ids.length && nowDone < total) {
          UI.post(() -> UI.showToast(Lang.getString(R.string.Tgx101DeleteMineProgress, nowDone, total), android.widget.Toast.LENGTH_SHORT));
        }
        if (found.nextFromMessageId == 0) {
          UI.post(() -> UI.showToast(Lang.getString(R.string.Tgx101DeleteMineDone, nowDone), android.widget.Toast.LENGTH_LONG));
          return;
        }
        tgx101DeleteMineStep(chatId, me, next, nowDone, total);
      });
    });
  }

  /** a tap in the ⋮ menu that changes its page instead of closing it; true — handled */
  public boolean tgx101MenuPage (int id, org.thunderdog.challegram.navigation.HeaderView header) {
    if (chat == null || tgx101MenuIds == null) return false;
    if (id == R.id.btn_tgx101NotifMenu) {
      final boolean inTopic = tgx101InForumTopic();
      boolean enabled = tgx101NotificationsOn();
      IntList ids = new IntList(5);
      StringList strings = new StringList(5);
      IntList icons = new IntList(5);
      ids.append(R.id.btn_tgx101NotifBack); strings.append(R.string.Tgx101MenuBack); icons.append(R.drawable.baseline_arrow_back_24);
      if (enabled) {
        // (user 2026-11-26 «без звука — нужна»): notifications come, only silent
        boolean sound = tdlib.notifications().isSoundEnabled(chat.id);
        if (!inTopic) { // the sound is kept for a whole chat only
        ids.append(R.id.btn_tgx101NotifSound); strings.append(sound ? R.string.Tgx101NotifSilent : R.string.Tgx101NotifSound); icons.append(sound ? R.drawable.baseline_volume_off_24 : R.drawable.baseline_volume_up_24);
        }
        ids.append(R.id.btn_mute); strings.append(R.string.Tgx101MuteFor); icons.append(R.drawable.baseline_notifications_paused_24);
      }
      if (!inTopic) { ids.append(R.id.btn_tgx101ChatNotifications); strings.append(R.string.Tgx101NotifCustomize); icons.append(R.drawable.baseline_tune_24); }
      if (enabled) {
        ids.append(R.id.btn_tgx101NotifOff); strings.append(R.string.Tgx101NotifOff); icons.append(R.drawable.baseline_notifications_off_24);
      } else {
        ids.append(R.id.btn_tgx101NotifOn); strings.append(R.string.EnableNotifications); icons.append(R.drawable.baseline_notifications_active_24);
      }
      header.tgx101SwapMore(ids.get(), strings.get(), icons.get(), true);
      return true;
    }
    if (id == R.id.btn_tgx101NotifBack) {
      header.tgx101SwapMore(tgx101MenuIds, tgx101MenuTitles, tgx101MenuIcons, false);
      return true;
    }
    if (id == R.id.btn_tgx101ChatMore && tgx101MoreIds != null && tgx101MoreIds.length > 0) {
      header.tgx101MorphMore(tgx101MoreOpened());
      return true;
    }
    if (id == R.id.btn_tgx101ChatMoreBack) {
      header.tgx101MorphMore(new Object[] {tgx101MenuIds, tgx101MenuTitles, tgx101MenuIcons});
      return true;
    }
    return false;
  }

  /**
   * (user 2026-11-27 «при нажатии на кнопку ещё она превращается в стрелочку "назад", а снизу и сверху кнопки из ещё меняют
   * соседние кнопки незаметно. только соседние поровну выше и ниже»): the opened menu — «More…» turned «Back» in its place,
   * the extra rows over its nearest neighbours, half above and half below; when the neighbours run out, the rest are added
   */
  private Object[] tgx101MoreOpened () {
    int[] base = tgx101MenuIds;
    int m = -1;
    for (int i = 0; i < base.length; i++) if (base[i] == R.id.btn_tgx101ChatMore) m = i;
    int from = 0, to = base.length;
    while (from < to && (base[from] == R.id.btn_tgx101SavedByChats || base[from] == R.id.btn_tgx101NotifMenu)) from++;
    if (to > from && Tgx101BarOrder.CHAT_LEAVE.equals(Tgx101BarOrder.chatKeyOf(base[to - 1]))) to--;
    int k = tgx101MoreIds.length;
    // (user 2026-11-29 21:41 «кнопки из „Ещё“ плавно вытекают вверх и заменяют кнопки… снизу вверх»): «More…» stands at
    // the bottom now — its rows take the places above it, the nearest first; the rest come above them
    int above = Math.min(k, m - from), below = 0;
    int extra = k - above;
    java.util.List<Integer> ids = new java.util.ArrayList<>();
    java.util.List<String> titles = new java.util.ArrayList<>();
    int e = 0;
    for (int i = 0; i < base.length; i++) {
      if (i == m - above) for (int x = 0; x < extra; x++) { ids.add(tgx101MoreIds[e]); titles.add(tgx101MoreTitles[e]); e++; } // the rest, above
      if (i >= m - above && i < m) { ids.add(tgx101MoreIds[e]); titles.add(tgx101MoreTitles[e]); e++; continue; }
      if (i == m) { ids.add(R.id.btn_tgx101ChatMoreBack); titles.add(Lang.getString(R.string.Tgx101MenuBack)); continue; }
      if (i > m && i <= m + below) {
        ids.add(tgx101MoreIds[e]); titles.add(tgx101MoreTitles[e]); e++;
        if (i == m + below) for (int x = 0; x < extra; x++) { ids.add(tgx101MoreIds[e]); titles.add(tgx101MoreTitles[e]); e++; }
        continue;
      }
      ids.add(base[i]); titles.add(tgx101MenuTitles[i]);
    }
    // (nothing above to take — m == from — the rest came right above «Back» in the loop)
    int[] outIds = new int[ids.size()], outIcons = new int[ids.size()];
    for (int i = 0; i < outIds.length; i++) { outIds[i] = ids.get(i); outIcons[i] = tgx101ChatMenuIcon(outIds[i]); }
    return new Object[] {outIds, titles.toArray(new String[0]), outIcons, tgx101MoreIds.clone()};
  }


  // TGx101: the ⋮ «Proxy» — switch it on/off at once, or open the list of proxies
  private void tgx101ShowChatProxy () {
    Tgx101ProxyQuick.show(this);
  }

  // Saved Messages tags: reactions in Saved Messages work as tags. Pick one to see only the
  // messages marked with it. With Premium the server lists tags and searches; without it the
  // recent history is scanned locally (see MessagesLoader.setSavedMessagesTag).

  private @Nullable TdApi.ReactionType savedMessagesTag;
  private @Nullable String savedMessagesTagLabel;

  private static final int SAVED_TAGS_LOCAL_SCAN_LIMIT = 3000;
  private boolean resolvingCustomTagEmoji;

  private void showSavedMessagesTags () {
    final long chatId = getChatId();
    if (tdlib.hasPremium()) {
      tdlib.client().send(new TdApi.GetSavedMessagesTags(0), result -> {
        if (result instanceof TdApi.SavedMessagesTags) {
          TdApi.SavedMessagesTag[] tags = ((TdApi.SavedMessagesTags) result).tags;
          java.util.List<TdApi.ReactionType> types = new java.util.ArrayList<>();
          java.util.List<String> labels = new java.util.ArrayList<>();
          java.util.List<Integer> counts = new java.util.ArrayList<>();
          for (TdApi.SavedMessagesTag tag : tags) {
            types.add(tag.tag);
            labels.add(savedTagLabel(tag.tag, tag.label));
            counts.add(tag.count);
          }
          runOnUiThreadOptional(() -> showSavedMessagesTagsPicker(types, labels, counts, false));
        } else {
          collectSavedMessagesTagsLocally(chatId);
        }
      });
    } else {
      collectSavedMessagesTagsLocally(chatId);
    }
  }

  private void collectSavedMessagesTagsLocally (long chatId) {
    runOnUiThreadOptional(() -> UI.showToast(R.string.SavedTagsScanning, Toast.LENGTH_SHORT));
    final java.util.LinkedHashMap<String, TdApi.ReactionType> types = new java.util.LinkedHashMap<>();
    final java.util.Map<String, Integer> counts = new java.util.HashMap<>();
    final int[] scanned = new int[1];
    final Client.ResultHandler[] handler = new Client.ResultHandler[1];
    handler[0] = result -> {
      TdApi.Message[] page = result instanceof TdApi.Messages ? ((TdApi.Messages) result).messages : new TdApi.Message[0];
      long lastId = 0;
      for (TdApi.Message message : page) {
        lastId = message.id;
        if (message.interactionInfo != null && message.interactionInfo.reactions != null) {
          for (TdApi.MessageReaction reaction : message.interactionInfo.reactions.reactions) {
            if (reaction.type.getConstructor() == TdApi.ReactionTypePaid.CONSTRUCTOR) {
              continue;
            }
            String key = TD.makeReactionKey(reaction.type);
            types.put(key, reaction.type);
            Integer count = counts.get(key);
            counts.put(key, count != null ? count + 1 : 1);
          }
        }
      }
      scanned[0] += page.length;
      if (page.length > 0 && scanned[0] < SAVED_TAGS_LOCAL_SCAN_LIMIT) {
        tdlib.client().send(new TdApi.GetChatHistory(chatId, lastId, 0, 100, false), handler[0]);
        return;
      }
      java.util.List<TdApi.ReactionType> typeList = new java.util.ArrayList<>(types.values());
      java.util.List<String> labels = new java.util.ArrayList<>();
      java.util.List<Integer> countList = new java.util.ArrayList<>();
      for (java.util.Map.Entry<String, TdApi.ReactionType> entry : types.entrySet()) {
        labels.add(savedTagLabel(entry.getValue(), null));
        countList.add(counts.get(entry.getKey()));
      }
      runOnUiThreadOptional(() -> showSavedMessagesTagsPicker(typeList, labels, countList, scanned[0] >= SAVED_TAGS_LOCAL_SCAN_LIMIT));
    };
    tdlib.client().send(new TdApi.GetChatHistory(chatId, 0, 0, 100, false), handler[0]);
  }

  private static String savedTagLabel (TdApi.ReactionType type, @Nullable String customLabel) {
    String base = type.getConstructor() == TdApi.ReactionTypeEmoji.CONSTRUCTOR ? ((TdApi.ReactionTypeEmoji) type).emoji : "⭐";
    return StringUtils.isEmpty(customLabel) ? base : base + " " + customLabel;
  }

  private void showSavedMessagesTagsPicker (java.util.List<TdApi.ReactionType> types, java.util.List<String> labels, java.util.List<Integer> counts, boolean partial) {
    if (isDestroyed()) {
      return;
    }
    // Custom emoji tags: show the emoji each custom emoji stands for instead of a placeholder.
    java.util.List<Long> customIds = new java.util.ArrayList<>();
    for (TdApi.ReactionType type : types) {
      if (type.getConstructor() == TdApi.ReactionTypeCustomEmoji.CONSTRUCTOR) {
        customIds.add(((TdApi.ReactionTypeCustomEmoji) type).customEmojiId);
      }
    }
    if (!customIds.isEmpty() && !resolvingCustomTagEmoji) {
      long[] ids = new long[customIds.size()];
      for (int i = 0; i < ids.length; i++) {
        ids[i] = customIds.get(i);
      }
      resolvingCustomTagEmoji = true;
      tdlib.client().send(new TdApi.GetCustomEmojiStickers(ids), result -> runOnUiThreadOptional(() -> {
        java.util.List<String> resolved = new java.util.ArrayList<>(labels);
        if (result instanceof TdApi.Stickers) {
          java.util.Map<Long, String> emojiById = new java.util.HashMap<>();
          for (TdApi.Sticker sticker : ((TdApi.Stickers) result).stickers) {
            if (sticker.fullType instanceof TdApi.StickerFullTypeCustomEmoji && !StringUtils.isEmpty(sticker.emoji)) {
              emojiById.put(((TdApi.StickerFullTypeCustomEmoji) sticker.fullType).customEmojiId, sticker.emoji);
            }
          }
          for (int i = 0; i < types.size(); i++) {
            TdApi.ReactionType type = types.get(i);
            if (type.getConstructor() == TdApi.ReactionTypeCustomEmoji.CONSTRUCTOR) {
              String emoji = emojiById.get(((TdApi.ReactionTypeCustomEmoji) type).customEmojiId);
              if (emoji != null && resolved.get(i).startsWith("⭐")) {
                resolved.set(i, emoji + resolved.get(i).substring("⭐".length()));
              }
            }
          }
        }
        showSavedMessagesTagsPicker(types, resolved, counts, partial);
        resolvingCustomTagEmoji = false;
      }));
      return;
    }
    if (types.isEmpty()) {
      UI.showToast(R.string.SavedTagsEmpty, Toast.LENGTH_LONG);
      return;
    }
    int[] ids = new int[types.size()];
    String[] titles = new String[types.size()];
    for (int i = 0; i < types.size(); i++) {
      ids[i] = i + 1;
      titles[i] = labels.get(i) + "   " + counts.get(i);
    }
    String info = Lang.getString(partial ? R.string.SavedTagsInfoPartial : R.string.SavedTagsInfo);
    showOptions(info, ids, titles, (itemView, id) -> {
      int index = id - 1;
      if (index >= 0 && index < types.size()) {
        MessagesController c = new MessagesController(context, tdlib);
        c.setArguments(new Arguments(null, chat, null, null, new TdApi.SearchMessagesFilterEmpty()).setSavedMessagesTag(types.get(index), labels.get(index)));
        navigateTo(c);
      }
      return true;
    });
  }

  // The attach button disappears once you start typing; this keeps it reachable
  // from the header menu, always as the last item.
  private void appendAttachMoreItem (IntList ids, StringList strings) {
    // TGx101 (user 2026-11-26 «прикрепить должно появляться только когда начинаешь печатать»): with an empty field the
    // clip is right there in the input
    boolean typing = inputView != null && inputView.getText() != null && inputView.getText().length() > 0;
    if (canWriteMessages() && typing) {
      ids.append(R.id.btn_attachFromMenu);
      strings.append(R.string.AttachFromMenu);
    }
  }

  private boolean canCallChatUser () {
    long userId = TD.getUserId(chat);
    if (!BuildConfig.CALLS_AVAILABLE || userId == 0 || tdlib.isSelfUserId(userId) || tdlib.isBotChat(chat.id)) {
      return false;
    }
    TdApi.UserFullInfo userFull = tdlib.cache().userFull(userId, false);
    return userFull == null || userFull.canBeCalled || userFull.hasPrivateCalls;
  }

  // Clear history

  public void deleteAndLeave () {
    if (!isFocused() || chat == null) {
      return;
    }
    tdlib.deleteChat(getChatId(), false, null);
    tdlib.ui().exitToChatScreen(this, getChatId());
  }

  // Message options

  public static class MessageContext {
    public final TGMessage message;
    public final Object tag;
    public final TdApi.ChatMember messageSender;
    public final boolean disableMetadata;

    public MessageContext (TGMessage message) {
      this(message, null, null, false);
    }

    public MessageContext (TGMessage message, Object tag, TdApi.ChatMember messageSender, boolean disableMetadata) {
      this.message = message;
      this.tag = tag;
      this.messageSender = messageSender;
      this.disableMetadata = disableMetadata;
    }
  }

  public void showMessageOptions (TGMessage msg, int[] ids, String[] options, int[] icons, Object selectedMessageTag, TdApi.ChatMember selectedMessageSender, boolean disableMessageMetadata) {
    showMessageOptions(new MessageContext(msg, selectedMessageTag, selectedMessageSender, disableMessageMetadata), ids, options, icons);
  }

  private static OptionItem readItem (Tdlib tdlib, int readDate) {
    return new OptionItem.Builder()
      .name(Lang.getRelativeDate(readDate, TimeUnit.SECONDS, tdlib.currentTimeMillis(), TimeUnit.MILLISECONDS, false, 0, R.string.ReadDate, false))
      .icon(R.drawable.deproko_baseline_check_double_24)
      .color(OptionColor.LIGHT, OptionColor.BLUE)
      .build();
  }

  public void showMessageOptions (MessageContext messageContext, int[] ids, String[] options, int[] icons) {
    final TGMessage msg = messageContext.message;
    SpannableStringBuilder b = new SpannableStringBuilder();
    if (chat != null) {
      final boolean isChannel = tdlib.isChannel(chat.id);
      if (!isChannel && msg.getMessage().content != null) {
        switch (msg.getMessage().content.getConstructor()) {
          case TdApi.MessageSticker.CONSTRUCTOR: {
            String from = tdlib.messageAuthor(msg.getMessage(), true, true);
            if (!StringUtils.isEmpty(from)) {
              b.append(from);
              b.append(": ");
            }
            ContentPreview contentPreview = ContentPreview.getChatListPreview(tdlib, msg.getChatId(), msg.getMessage(), true);
            b.append(contentPreview.buildText(false));
            break;
          }
          case TdApi.MessageDice.CONSTRUCTOR: {
            String emoji = ((TdApi.MessageDice) msg.getMessage().content).emoji;
            b.append(Lang.getString(ContentPreview.EMOJI_DART.textRepresentation.equals(emoji) ? R.string.SendDartHint : ContentPreview.EMOJI_DICE.textRepresentation.equals(emoji) ? R.string.SendDiceHint : R.string.SendUnknownDiceHint, emoji));
            break;
          }
        }
      }
      if (isChannel && !msg.isScheduled()) {
        if (msg.getViewCount() > 0) {
          if (b.length() > 0) {
            b.append(", ");
          }
          b.append(Lang.pluralBold(R.string.xViews, msg.getViewCount()));
        }
        if (msg.getForwardCount() > 0) {
          if (b.length() > 0) {
            b.append(", ");
          }
          b.append(Lang.pluralBold(R.string.StatsXShared, msg.getForwardCount()));
        }
        if (msg.getMessageReactions().getTotalCount() > 0) {
          if (b.length() > 0) {
            b.append(", ");
          }
          b.append(Lang.pluralBold(R.string.xReacted, msg.getMessageReactions().getTotalCount()));
        }
      }
    }
    if (msg.isFailed()) {
      String[] errors = msg.getFailureMessages();
      if (errors != null) {
        if (b.length() > 0) {
          // b.append("\n");
          b.append(". ");
        }
        b.append(Lang.getString(R.string.SendFailureInfo, Strings.join(", ", (Object[]) errors)));
      }
    }
    if (msg.isSponsoredMessage()) {
      String additionalInfo = msg.getSponsoredMessage().additionalInfo;
      if (!StringUtils.isEmpty(additionalInfo)) {
        if (b.length() > 0) {
          b.append('\n');
        }
        b.append(additionalInfo);
      }
    }
    if (!msg.canBeSaved()) {
      if (b.length() > 0) {
        // b.append("\n\n");
        b.append(". ");
      }
      TdApi.MessageSender senderId = msg.getMessage().senderId;
      int resId;
      if (tdlib.cache().senderBot(senderId)) {
        resId = R.string.RestrictSavingBotInfo;
      } else if (tdlib.isChannel(senderId)) {
        resId = R.string.RestrictSavingChannelInfo;
      } else if (tdlib.isUser(senderId)) {
        resId = R.string.RestrictSavingUserInfo;
      } else {
        resId = R.string.RestrictSavingGroupInfo;
      }
      b.append(Lang.getString(resId));
    }

    CharSequence text = StringUtils.trim(b);

    msg.tgx101LoadForMenu(() -> {
      {
        AtomicBoolean shown = new AtomicBoolean(false);
        AtomicReference<RunnableData<TdApi.MessageReadDate>> inject = new AtomicReference<>();
        msg.checkReadDate(expectAgain -> {
          TdApi.MessageReadDate readDate = msg.getReadDate();

          if (shown.getAndSet(true)) {
            if (!expectAgain && readDate != null && readDate.getConstructor() != TdApi.MessageReadDateRead.CONSTRUCTOR) {
              RunnableData<TdApi.MessageReadDate> act = inject.get();
              if (act != null) {
                act.runWithData(readDate); // TGx101: the compact menu shows why there is no read time
              }
            }
            if (!expectAgain && readDate != null && readDate.getConstructor() == TdApi.MessageReadDateRead.CONSTRUCTOR) {
              RunnableData<TdApi.MessageReadDate> act = inject.get();
              if (act != null) {
                act.runWithData(readDate);
              }
            }
            return;
          }

          OptionDelegate messageHandler = newMessageOptionDelegate(messageContext);
          Options.Builder messageOptionsBuilder = new Options.Builder()
            .info(StringUtils.isEmpty(text) ? null : text)
            .items(ids, options, null, icons);
          if (readDate != null) {
            switch (readDate.getConstructor()) {
              case TdApi.MessageReadDateRead.CONSTRUCTOR: {
                int date = ((TdApi.MessageReadDateRead) readDate).readDate;
                messageOptionsBuilder.subtitle(readItem(tdlib, date));
                break;
              }
              // Nothing to show
              case TdApi.MessageReadDateUnread.CONSTRUCTOR:
              case TdApi.MessageReadDateTooOld.CONSTRUCTOR:
              case TdApi.MessageReadDateUserPrivacyRestricted.CONSTRUCTOR:
              // TODO?: "View read date by allowing X to see yours or by subscribing to Telegram Premium."
              case TdApi.MessageReadDateMyPrivacyRestricted.CONSTRUCTOR: {
                break;
              }
              default: {
                Td.assertMessageReadDate_5a6e5fbf();
                throw Td.unsupported(readDate);
              }
            }
          }
          Options messageOptions = messageOptionsBuilder.build();
          if (!messageContext.disableMetadata && Settings.instance().useTgx101MessageMenu()) {
            // TGx101: compact menu in the lower corner (MagiX → Message menu)
            PopupLayout popupLayout = showTgx101MessageMenu(messageOptions, messageContext.message, messageHandler, expectAgain && readDate == null);
            if (expectAgain && popupLayout != null) {
              inject.set((loadedReadDate) -> {
                if (loadedReadDate.getConstructor() == TdApi.MessageReadDateRead.CONSTRUCTOR) {
                  Tgx101MessageMenu.setReadDate(popupLayout, readItem(tdlib, ((TdApi.MessageReadDateRead) loadedReadDate).readDate));
                } else {
                  Tgx101MessageMenu.setReadDateUnavailable(popupLayout, loadedReadDate);
                }
              });
            }
          } else if (!messageContext.disableMetadata && msg.canBeReacted()) {
            PopupLayout popupLayout = showMessageOptions(messageOptions, messageContext.message, null, messageHandler);
            if (expectAgain && popupLayout != null) {
              inject.set((loadedReadDate) -> {
                if (!popupLayout.isDestroyed() && loadedReadDate.getConstructor() == TdApi.MessageReadDateRead.CONSTRUCTOR) {
                  OptionItem item = readItem(tdlib, ((TdApi.MessageReadDateRead) loadedReadDate).readDate);
                  messageOptionsBuilder.subtitle(item);
                  MessageOptionsController c = ((MessageOptionsPagerController) popupLayout.getBoundController()).findOptionsController();
                  if (c != null) {
                    c.updateSubtitle(messageOptionsBuilder.build());
                  }
                }
              });
            }
          } else {
            messageOptions.tgx101Wide = true; // its view is patched below as the wide card
            PopupLayout popupLayout = showOptions(messageOptions, messageHandler);
            patchReadReceiptsOptions(popupLayout, messageContext);
            patchUsedEmojiPacks(popupLayout, messageContext);
            if (expectAgain && popupLayout != null) {
              inject.set((loadedReadDate) -> {
                if (!popupLayout.isDestroyed() && loadedReadDate.getConstructor() == TdApi.MessageReadDateRead.CONSTRUCTOR) {
                  OptionItem item = readItem(tdlib, ((TdApi.MessageReadDateRead) loadedReadDate).readDate);
                  ((OptionsLayout) popupLayout.getBoundView()).setSubtitle(item);
                }
              });
            }
          }
        }, 200L);
      }
    });
  }

  public void showMessageAddedReactions (TGMessage message, TdApi.ReactionType reactionType) {
    // TGx101 (user 2026-11-29, mockup variant А): who reacted — the new card, on this reaction's chip
    Tgx101ReactorsSheet.show(this, message, reactionType);
  }

  private boolean isMessageOptionsVisible;

  private boolean tgx101MenuAfterKeyboard;

  /** user 2026-10-06 20:16: «у меня нормально выглядит с клавиатурой» — keep it whenever the menu fits above it */
  private boolean tgx101MenuFitsAboveKeyboard (Options options) {
    int items = options != null && options.items != null ? Math.min(options.items.length, Tgx101MessageMenu.MAX_MENU_ITEMS) + 1 : 6;
    int needed = Screen.dp(48f) * items + Screen.dp(56f + 24f + 16f); // rows + reactions + paddings
    android.graphics.Rect visible = new android.graphics.Rect();
    context.getWindow().getDecorView().getWindowVisibleDisplayFrame(visible);
    int available = visible.height() - Screen.dp(56f); // without the header
    return needed <= available;
  }

  // TGx101: compact message menu; "⌄" in its reactions opens the stock sheet with all reactions
  private PopupLayout showTgx101MessageMenu (Options options, TGMessage message, OptionDelegate delegate, boolean readDatePending) {
    if (isMessageOptionsVisible) {
      return null;
    }
    // user 2026-10-06 20:05: with the keyboard open the menu didn't fit («даже „Удалить“ не влезла»). Like the official
    // app: the keyboard closes first, the menu opens once the chat has its full height
    if (context.isKeyboardVisible() && inputView != null && !tgx101MenuAfterKeyboard && Settings.instance().tgx101MenuHidesKeyboard() && !tgx101MenuFitsAboveKeyboard(options)) {
      tgx101MenuAfterKeyboard = true;
      Keyboard.hide(inputView);
      UI.post(() -> {
        tgx101MenuAfterKeyboard = false;
        if (!isDestroyed()) showTgx101MessageMenu(options, message, delegate, readDatePending);
      }, 260);
      return null;
    }
    isMessageOptionsVisible = true;
    PopupLayout popup = Tgx101MessageMenu.show(this, message, options, delegate, readDatePending,
      callback -> tgx101LoadMore(message, null, callback),
      () -> UI.post(() -> { // TGx101: run as the compact menu is gone (its onDismiss above has reset the state)
        tgx101NextPickerOnly = true; // (user video 2026-10-27 21:09: the full options sheet showed for a frame first)
        PopupLayout full = showMessageOptions(options, message, null, delegate);
        tgx101NextPickerOnly = false;
        org.thunderdog.challegram.Tgx101Diag.mark("menu: picker " + (full != null ? "opened" : "did not open") + (full != null && !(full.getBoundController() instanceof MessageOptionsPagerController) ? " (not the pager)" : ""));
        if (full != null && full.getBoundController() instanceof MessageOptionsPagerController) {
          MessageOptionsPagerController pager = (MessageOptionsPagerController) full.getBoundController();
          pager.setTgx101PickerOnly(true);
          // (log 2026-10-27 21:01: closing the picker brought the compact menu back, a second tap closed it) — as the
          // official app, closing the picker closes it all
        }
      }),
      // TGx101 (user 2026-10-18 «как в офф телеге»): the reactions row of the compact menu — who reacted, with tabs per reaction
      () -> UI.post(() -> Tgx101ReactorsSheet.show(this, message, null), 220), // (user 2026-11-29, mockup variant А) the new card
      this::onHideMessageOptions,
      () -> {
        optimizeEmojiLayoutForOptionsWindow(false);
        isMessageOptionsVisible = false;
      });
    // The keyboard (closed above) is not brought back after the menu
    needShowKeyboardAfterHideMessageOptions = false;
    needShowEmojiKeyboardAfterHideMessageOptions = false;
    return popup;
  }

  private PopupLayout showMessageOptions (Options options, TGMessage message, @Nullable TdApi.ReactionType reactionType, OptionDelegate optionsDelegate) {
    return showMessageOptions(options, message, reactionType, optionsDelegate, false);
  }

  private boolean tgx101NextPickerOnly;

  private PopupLayout showMessageOptions (Options options, TGMessage message, @Nullable TdApi.ReactionType reactionType, OptionDelegate optionsDelegate, boolean tgx101AtReactors) {
    if (isMessageOptionsVisible) {
      org.thunderdog.challegram.Tgx101Diag.mark("menu: full options / picker NOT shown — a menu is still marked visible");
      return null;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("menu: full options / picker shown (keyboard " + getKeyboardState() + ", emoji panel " + emojiShown + ")");
    isMessageOptionsVisible = true;

    MessageOptionsPagerController r = new MessageOptionsPagerController(context, tdlib, options, message, reactionType, optionsDelegate) {
      @Override
      protected void onCustomShowComplete () {
        super.onCustomShowComplete();
        optimizeEmojiLayoutForOptionsWindow(true);
      }
    };
    if (tgx101AtReactors) r.tgx101StartAtReactors();
    if (tgx101NextPickerOnly) r.setTgx101PickerOnly(true); // before it is shown — the emoji picker from the first frame
    PopupLayout result = r.show();
    r.setDismissListener(new PopupLayout.DismissListener() {
      @Override
      public void onPopupDismiss (PopupLayout popup) {
        optimizeEmojiLayoutForOptionsWindow(false);
        isMessageOptionsVisible = false;
        Runnable after = r.takeTgx101AfterClose(); // TGx101: back to the compact menu
        if (after != null) {
          UI.post(after);
        }
      }

      @Override
      public void onPopupDismissPrepare (PopupLayout popup) {
        onHideMessageOptions();
      }
    });
    prepareToShowMessageOptions();
    hideCursorsForInputView();
    return result;
  }

  private boolean needShowKeyboardAfterHideMessageOptions;
  private boolean needShowEmojiKeyboardAfterHideMessageOptions;

  private void prepareToShowMessageOptions () {
    needShowKeyboardAfterHideMessageOptions = getKeyboardState();
    needShowEmojiKeyboardAfterHideMessageOptions = emojiShown;
    if (needShowKeyboardAfterHideMessageOptions) {    // показываем emoji-клавиатуру, чтобы скрыть системную
      // TGx101 (user video 2026-10-27 19:57 / 20:38, log «emoji panel shown» as «All emoji» opened): the panel came up for
      // a frame before it was made invisible — invisible first now, then opened in the keyboard's place
      if (emojiLayout != null) emojiLayout.optimizeForDisplayMessageOptionsWindow(true);
      openEmojiKeyboard();                            // делаем emojiLayout невидимым для оптимизации
      emojiLayout.optimizeForDisplayMessageOptionsWindow(true);
    }                                                 // todo: если меню сообщения ниже EmojiLayout, то не скрывать?
  }

  private void optimizeEmojiLayoutForOptionsWindow (boolean needOptimize) {
    if (needShowKeyboardAfterHideMessageOptions || needShowEmojiKeyboardAfterHideMessageOptions) {
      emojiLayout.optimizeForDisplayMessageOptionsWindow(needOptimize);
    }
  }

  private void onHideMessageOptions () {
    if (needShowEmojiKeyboardAfterHideMessageOptions) {
      openEmojiKeyboard();
      emojiLayout.optimizeForDisplayMessageOptionsWindow(false);
    } else if (needShowKeyboardAfterHideMessageOptions) {
      showKeyboard();
    }
  }


  private void patchUsedEmojiPacks (PopupLayout layout, MessageContext messageContext) {
    TGMessage message = messageContext.message;
    long[] emojiPackIds = message.getUniqueEmojiPackIdList();
    if (emojiPackIds.length == 0) {
      return;
    }

    OptionsLayout optionsLayout = OptionsLayout.find(layout);
    if (optionsLayout == null) return;
    EmojiPacksInfoView emojiPacksInfoView = new EmojiPacksInfoView(layout.getContext(), this, tdlib);
    emojiPacksInfoView.update(message.getFirstEmojiId(), emojiPackIds, new ClickableSpan() {
      @Override
      public void onClick (@NonNull View widget) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        tdlib.ui().showStickerSets(MessagesController.this, emojiPackIds, true, null);
        layout.hideWindow(true);
      }
    }, false);
    optionsLayout.addView(emojiPacksInfoView, 1);

  }

  private void patchReadReceiptsOptions (PopupLayout layout, MessageContext messageContext) {
    TGMessage message = messageContext.message;
    if (!message.canGetViewers() || messageContext.disableMetadata || (message.isUnread() && !message.noUnread()) || !(layout.getChildAt(1) instanceof OptionsLayout)) {
      return;
    }

    OptionsLayout optionsLayout = (OptionsLayout) layout.getChildAt(1);

    LinearLayout receiptWrap = new LinearLayout(layout.getContext());
    receiptWrap.setOrientation(LinearLayout.HORIZONTAL);

    FrameLayout frameLayout = new FrameLayoutFix(layout.getContext());
    frameLayout.setLayoutParams(new LinearLayout.LayoutParams(0, Screen.dp(54f), 1f));
    TextView receiptText = OptionsLayout.genOptionView(layout.getContext(), R.id.more_btn_openReadReceipts, Lang.getString(R.string.LoadingMessageSeen), OptionColor.NORMAL, 0, OptionColor.NORMAL, null, getThemeListeners(), null);

    TripleAvatarView tav = new TripleAvatarView(layout.getContext());

    receiptText.setLayoutParams(FrameLayoutFix.newParams(
      ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
      Gravity.CENTER_VERTICAL,
      Screen.dp(18f) + Screen.dp(24f), 0, 0, 0
    ));
    ImageView iconView = new ImageView(context);
    iconView.setScaleType(ImageView.ScaleType.CENTER);
    iconView.setLayoutParams(FrameLayoutFix.newParams(
      ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
      Gravity.CENTER_VERTICAL,
      Screen.dp(17f), 0, 0, 0
    ));
    iconView.setImageResource(R.drawable.baseline_visibility_24);
    iconView.setColorFilter(Theme.iconColor());
    addThemeFilterListener(iconView, ColorId.icon);
    frameLayout.addView(iconView);
    receiptText.setClickable(false);
    frameLayout.addView(receiptText);
    tav.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(TripleAvatarView.AVATAR_SIZE * 3 + Screen.dp(6)), Screen.dp(54f)));
    receiptWrap.addView(frameLayout);
    receiptWrap.addView(tav);

    Views.setClickable(receiptWrap);
    RippleSupport.setSimpleWhiteBackground(receiptWrap);

    optionsLayout.addView(receiptWrap, 2);

    TextView subtitleView = OptionsLayout.genOptionView(layout.getContext(), 0, null, OptionColor.NORMAL, 0, OptionColor.NORMAL, null, getThemeListeners(), null);

    BoolAnimator isSubtitleVisible = new BoolAnimator(0, (id, factor, fraction, callee) -> {
      receiptText.setTranslationY(-Screen.dp(10f) * factor);
      subtitleView.setTranslationY(Screen.dp(10f) + Screen.dp(10f) * (1f - factor));
      subtitleView.setAlpha(factor);
    }, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

    RunnableData<CharSequence> viewSubtitle = subtitleText -> {
      subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
      subtitleView.setTextColor(Theme.textDecentColor());
      subtitleView.setLayoutParams(FrameLayoutFix.newParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
        Gravity.CENTER_VERTICAL,
        Screen.dp(18f) + Screen.dp(24f), 0, 0, 0
      ));
      subtitleView.setClickable(false);
      subtitleView.setText(subtitleText);
      subtitleView.setAlpha(0f);
      frameLayout.addView(subtitleView);
      isSubtitleVisible.setValue(true, true);
    };

    tdlib.client().send(new TdApi.GetMessageViewers(message.getChatId(), message.getId()), (obj) -> {
      if (obj.getConstructor() != TdApi.MessageViewers.CONSTRUCTOR) return;
      runOnUiThreadOptional(() -> {
        TdApi.MessageViewers viewers = (TdApi.MessageViewers) obj;

        if (viewers.viewers.length > 1) {
          receiptText.setText(MessageSeenController.getViewString(message, viewers.viewers.length).toString());
        } else if (viewers.viewers.length == 1) {
          TdApi.MessageViewer viewer = viewers.viewers[0];
          receiptText.setText(tdlib.senderName(new TdApi.MessageSenderUser(viewer.userId)));
          if (viewer.viewDate != 0) {
            String viewedText = TGUser.getActionDateStatus(tdlib, viewer.viewDate, message.getMessage());
            viewSubtitle.runWithData(viewedText);
          }
        } else {
          receiptText.setText(MessageSeenController.getNobodyString(message));
        }

        tav.setUsers(tdlib, viewers);
        receiptWrap.setOnClickListener((v) -> {
          layout.hideWindow(true);
          if (viewers.viewers.length > 1) {
            ModernActionedLayout.showMessageSeen(this, message, viewers);
          } else if (viewers.viewers.length == 1) {
            tdlib.ui().openPrivateProfile(this, viewers.viewers[0].userId, new TdlibUi.UrlOpenParameters().tooltip(context().tooltipManager().builder(v)));
          }
        });
      });
    });
  }

  public boolean onCommandLongPressed (InlineResultCommand command) {
    if (!canWriteMessages() || actionShowing) {
      return false;
    }

    String str;
    if (ChatId.isPrivate(getChatId())) {
      str = command.getCommand() + " ";
    } else {
      str = command.getCommand() + "@" + command.getUsername() + " ";
    }
    inputView.setInput(str, true, true);
    Keyboard.show(inputView);

    return true;
  }

  /** TGx101 (user 2026-10-23): a quick double swipe up at the bottom of the chat brings the keyboard up */
  public void tgx101OpenKeyboardBySwipe () {
    if (inputView == null || !canWriteMessages() || inPreviewMode() || isEventLog() || inputView.getVisibility() != View.VISIBLE) return;
    if (context().isKeyboardVisible() || emojiShown) return;
    org.thunderdog.challegram.Tgx101Diag.mark("chat: double swipe up → keyboard");
    inputView.requestFocus();
    Keyboard.show(inputView);
  }

  public boolean onCommandLongPressed (TGMessage msg, String command) {
    if (!canWriteMessages()) {
      return false;
    }
    String str;
    if (tdlib.isMultiChat(getChatId()) && msg.getSender().isBot()) {
      str = command + '@' + msg.getSender().getUsername() + ' ';
    } else {
      str = command + ' ';
    }
    inputView.setInput(str, true, true);
    Keyboard.show(inputView);
    return true;
  }

  public void setInputInlineBot (long userId, String username) {
    if (canWriteMessages()) {
      // pressed via @NephoBot message
      inputView.setInput(username + " ", true, true);
      Keyboard.show(inputView);
    } else {
      tdlib.ui().openPrivateChat(this, userId, new TdlibUi.ChatOpenParameters().keepStack());
    }
  }

  // Message selection

  private @Nullable LongSparseArray<TGMessage> selectedMessageIds;

  private @Nullable MessageWithProperties[] selectedMessagesToArray () {
    if (selectedMessageIds == null) {
      return null;
    }
    final int size = selectedMessageIds.size();
    if (size == 0) {
      return null;
    }
    MessageWithProperties[] messages = new MessageWithProperties[size];
    for (int i = 0; i < size; i++) {
      long messageId = selectedMessageIds.keyAt(i);
      TGMessage msg = selectedMessageIds.valueAt(i);
      TdApi.Message message = msg.getMessage(messageId);
      TdApi.MessageProperties properties = msg.lastMessageProperties(messageId);
      messages[i] = new MessageWithProperties(message, properties);
    }
    return messages;
  }

  private boolean canSelectInBetween () {
    if (selectedMessageIds == null || selectedMessageIds.size() != 2) {
      return false;
    }

    long firstMessageId = selectedMessageIds.keyAt(0);
    long secondMessageId = selectedMessageIds.keyAt(1);

    int firstContainerIndex = manager.getAdapter().indexOfMessageContainer(firstMessageId);
    int secondContainerIndex = manager.getAdapter().indexOfMessageContainer(secondMessageId);
    if (firstContainerIndex == -1 || secondContainerIndex == -1) {
      return false;
    }

    if (firstContainerIndex - secondContainerIndex > 1) {
      return true;
    }

    TGMessage firstContainer = selectedMessageIds.valueAt(0);
    TGMessage secondContainer = selectedMessageIds.valueAt(1);

    return firstContainer.getMessageCountBetween(firstMessageId, secondMessageId) + secondContainer.getMessageCountBetween(firstMessageId, secondMessageId) > 0;
  }

  private void selectMessagesInBetween () {
    if (selectedMessageIds == null || selectedMessageIds.size() != 2) {
      return;
    }

    long firstMessageId = selectedMessageIds.keyAt(0);
    long secondMessageId = selectedMessageIds.keyAt(1);

    int firstContainerIndex = manager.getAdapter().indexOfMessageContainer(firstMessageId);
    int secondContainerIndex = manager.getAdapter().indexOfMessageContainer(secondMessageId);
    if (firstContainerIndex == -1 || secondContainerIndex == -1) {
      return;
    }

    int selectedCount = 0;
    LongSet ids = new LongSet(TdConstants.MAX_MESSAGE_GROUP_SIZE);
    for (int i = secondContainerIndex; i <= firstContainerIndex; i++) {
      TGMessage container = manager.getAdapter().getMessage(i);
      if (!container.canBeSelected()) {
        continue;
      }
      container.getIds(ids, firstMessageId, secondMessageId);
      for (long id : ids) {
        container.setSelected(id, true, true, -1, -1, null);
        putSelectedMessageId(id, container);
      }
      selectedCount += ids.size();
      ids.clear();
    }

    if (selectedCount > 0) {
      updateSelectButtons();
      setSelectedCount(selectedMessageIds.size());
    }
  }

  // (user 2026-11-05 «при выделении нескольких медиа нужно дать возможность их сохранять»)
  private java.util.List<TdApi.Message> tgx101SelectedSavable () {
    java.util.List<TdApi.Message> out = new java.util.ArrayList<>();
    if (selectedMessageIds == null) return out;
    for (int i = 0; i < selectedMessageIds.size(); i++) {
      TGMessage container = selectedMessageIds.valueAt(i);
      TdApi.Message message = container.getMessage(selectedMessageIds.keyAt(i));
      if (message != null && container.canBeSaved() && TD.getFile(message) != null) out.add(message);
    }
    return out;
  }

  private boolean canTgx101StoreSelected () {
    return chat != null && tdlib.isSelfChat(chat.id) && getMessageTopicId() == null && !areScheduledOnly() && selectedMessageIds != null && selectedMessageIds.size() > 0;
  }

  public final void updateSelectButtons () {
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      MessageWithProperties single = getSingleSelectedMessage();
      org.thunderdog.challegram.Tgx101Diag.mark("select buttons: " + (selectedMessageIds != null ? selectedMessageIds.size() : -1) + " selected, edit " + canEditSelectedMessages()
        + (single != null ? " (canBeEdited " + single.properties.canBeEdited + ", text " + TD.canEditText(single.message.content) + ", " + single.message.content.getClass().getSimpleName() + ")" : "")
        + ", in between " + canSelectInBetween() + ", header menu " + (headerView != null && headerView.findViewById(R.id.menu_btn_edit) != null));
    }
    if (headerView != null) {
      int totalButtonsCount = 0;
      boolean value;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_selectInBetween, (value = canSelectInBetween()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_reply, (value = !tgx101UsesSelectBar() && canReplyToSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_forward, (value = !tgx101UsesSelectBar() && canShareSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_edit, (value = canEditSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_copy, (value = !tgx101UsesSelectBar() && canCopySelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_tgx101ToStorage, (value = canTgx101StoreSelected()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_tgx101SaveFiles, (value = !tgx101BarSaves() && !tgx101SelectedSavable().isEmpty()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_retry, (value = canResendSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_delete, (value = !tgx101UsesSelectBar() && canDeleteSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_view, (value = canViewSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_send, (value = canSendSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_clearCache, (value = canClearCacheSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.btn_unpinAll, (value = canUnpinSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_report, canReportSelectedMessages(totalButtonsCount) ? View.VISIBLE : View.GONE, 0);
      View copy = headerView.findViewById(R.id.menu_btn_copy);
      if (copy != null && copy.getParent() instanceof LinearLayout) tgx101FitSelectionButtons((LinearLayout) copy.getParent());
    }
    tgx101UpdateSelectBar(true);
  }

  // TGx101 (user 2026-12-07, mockup Б, «2б — бледнеет»): while messages are selected the field gives its place to a bar
  // drawn as the floating field (its glass, corners and hairline, in the classic look too) — Delete · Reply · Copy ·
  // Forward; what the selection can't do goes pale in its place. The header keeps the rest (edit, in between, …)
  private Tgx101SelectBar tgx101SelectBar;
  // (user 2026-12-07 «плавно выезжало из поля ввода… и потом также плавно в него возвращалось», as the photo viewer's caption):
  // the field itself grows into the bar — its glass rises from the field's top to the bar's, the buttons come up inside
  private final BoolAnimator tgx101SelectBarShown = new BoolAnimator(0, (id, factor, fraction, callee) -> tgx101PlaceSelectBar(), AnimatorUtils.DECELERATE_INTERPOLATOR, 260l);

  /** The selection bar's «Delete» when it was pressed there (the confirmation rises over it), else the header's */
  private @Nullable View tgx101DeleteAnchor (@Nullable View pressed) {
    return pressed != null && tgx101SelectBar != null && pressed.getParent() == tgx101SelectBar ? pressed : findTgx101HeaderButton(R.id.menu_btn_delete);
  }

  /** Several messages with media among them: the bar's Reply place is Save (and the header has none) */
  private boolean tgx101BarSaves () {
    // (user 2026-12-08 «не очевидно, что кнопка … сверху вниз перепрыгивает»): Save stays in the header, the bar keeps Reply
    // (pale when it can't) — no more swapping
    if (true) return false;
    return tgx101UsesSelectBar() && selectedMessageIds != null && selectedMessageIds.size() > 1 && !tgx101SelectedSavable().isEmpty();
  }

  private boolean tgx101UsesSelectBar () {
    // while a voice is recorded its bar stands there: Delete, Reply, Copy and Forward are in the header, as without the bar
    return floatingInput && !inPreviewMode && contentView != null && bottomWrap != null && !tgx101RecordedVoiceBar;
  }

  private void tgx101ShowSelectBar (boolean show) {
    show = show && tgx101UsesSelectBar();
    if (show && tgx101SelectBar == null) {
      tgx101SelectBar = new Tgx101SelectBar(context(), (id, cell) -> onMenuItemPressed(id, cell));
      RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(Tgx101SelectBar.HEIGHT));
      params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params.leftMargin = params.rightMargin = Screen.dp(FLOATING_INPUT_SIDE);
      tgx101SelectBar.setLayoutParams(params);
      tgx101SelectBar.setGlass(tgx101RecordBarBackground(tgx101SelectBar, false));
      tgx101SelectBar.setVisibility(View.GONE);
      addThemeInvalidateListener(tgx101SelectBar);
      for (int i = 0; i < tgx101SelectBar.getChildCount(); i++) addThemeInvalidateListener(tgx101SelectBar.getChildAt(i));
      contentView.addView(tgx101SelectBar);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        messagesView.addOnScrollListener(new RecyclerView.OnScrollListener() {
          @Override
          public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
            if (tgx101SelectBar != null && tgx101SelectBar.getVisibility() == View.VISIBLE) tgx101SelectBar.invalidate(); // its glass follows the list
          }
        });
      }
    }
    tgx101SetSelectArrowAway(show && tgx101SelectBar != null);
    if (tgx101SelectBar == null) return;
    if (show) tgx101UpdateSelectBar(false);
    org.thunderdog.challegram.Tgx101Diag.mark("select bar: " + (show ? "show" : "hide"));
    // showing: 260 ms, decelerating; leaving (variant Б): 420 ms, its own phases on a straight time line
    tgx101SelectBarShown.setDuration(show ? 260l : 420l);
    tgx101SelectBarShown.setInterpolator(show ? AnimatorUtils.DECELERATE_INTERPOLATOR : AnimatorUtils.LINEAR_INTERPOLATOR);
    tgx101SelectBarShown.setValue(show, isFocused());
    tgx101PlaceSelectBar();
  }

  private void tgx101UpdateSelectBar (boolean animated) {
    if (tgx101SelectBar == null || !inSelectMode()) return;
    tgx101SelectBar.setAvailable(R.id.menu_btn_delete, canDeleteSelectedMessages(), animated);
    boolean save = tgx101BarSaves();
    tgx101SelectBar.setReplySave(save, animated);
    tgx101SelectBar.setAvailable(R.id.menu_btn_reply, canReplyToSelectedMessages(), animated);
    tgx101SelectBar.setAvailable(R.id.menu_btn_tgx101SaveFiles, save, animated);
    tgx101SelectBar.setAvailable(R.id.menu_btn_copy, canCopySelectedMessages(), animated);
    tgx101SelectBar.setAvailable(R.id.menu_btn_forward, canShareSelectedMessages(), animated);
  }

  /** The bar stands where the field is (its bottom on the field's): it starts as the field's own shape and grows up into
   *  the bar (and back), the field's content fading under it, the buttons coming up once there is room */
  private boolean tgx101SelectBarClassic;

  /** the classic panel under the bar: its filling, its hairline on top */
  private android.graphics.drawable.Drawable tgx101ClassicSelectBack () {
    return new android.graphics.drawable.Drawable() {
      @Override
      public void draw (@NonNull Canvas c) {
        android.graphics.Rect b = getBounds();
        c.drawRect(b, Paints.fillingPaint(Theme.fillingColor()));
        c.drawRect(b.left, b.top, b.right, b.top + Math.max(1, Screen.dp(.5f)), Paints.fillingPaint(Theme.separatorColor()));
      }

      @Override
      public void getOutline (@NonNull android.graphics.Outline outline) {
        outline.setRect(getBounds());
      }

      @Override public void setAlpha (int alpha) { }
      @Override public void setColorFilter (@Nullable android.graphics.ColorFilter filter) { }
      @Override public int getOpacity () { return android.graphics.PixelFormat.OPAQUE; }
    };
  }

  private void tgx101PlaceSelectBar () {
    if (tgx101SelectBar == null || bottomWrap == null || contentView == null) return;
    // (user 2026-12-07 21:55 vivo «меню выбора не скрылось и теперь висит во всех чатах»): the selection ended without
    // onLeaveSelectMode (the chat came back after 28 min with the screen off, log 21:41) and the one chat screen kept its bar
    // for every chat. No selection — no bar, whatever way it ended
    if (tgx101SelectBarShown.getValue() && !inSelectMode()) {
      org.thunderdog.challegram.Tgx101Diag.mark("select bar: no selection any more — hidden");
      tgx101SelectBarShown.setValue(false, false);
      tgx101SetSelectArrowAway(false);
    }
    float f = tgx101SelectBarShown.getFloatValue();
    if (f <= 0f) {
      if (tgx101SelectBar.getVisibility() != View.GONE) {
        tgx101SelectBar.setVisibility(View.GONE);
        bottomWrap.setAlpha(1f);
        tgx101FadeFieldParts(1f);
        if (replyBarView != null) syncFloatingReplyBar();
      }
      return;
    }
    if (replyBarView != null) syncFloatingReplyBar(); // the quote steps aside as the selection bar grows
    if (tgx101SelectBar.getVisibility() != View.VISIBLE) tgx101SelectBar.setVisibility(View.VISIBLE);
    float fieldBottom, fieldHeight;
    if (bottomWrap.getVisibility() == View.VISIBLE && bottomWrap.getHeight() > 0) {
      fieldBottom = bottomWrap.getBottom() + bottomWrap.getTranslationY() - bottomWrap.getPaddingBottom();
      fieldHeight = bottomWrap.getHeight() - bottomWrap.getPaddingBottom();
      // the classic field: the bar stands on the panel's own bottom, as tall as the panel (user 2026-12-07 21:03 screenshot
      // «в классике меню налазит на пузырь» — lifted by 8 dp and 58 dp tall it covered the newest message)
    } else {
      // (user photo 2026-12-14 08:15, a channel one can't write in, gesture navigation: «нижнее меню налазит на кнопки»):
      // with no field here the bar stood 16 dp over the very edge — under the gesture line. It keeps the field's own lift,
      // which counts the system bar (and the gap) as well
      int lift = bottomWrap.getPaddingBottom();
      fieldBottom = contentView.getHeight() - (lift > 0 ? lift : Screen.dp(FLOATING_INPUT_BOTTOM));
      fieldHeight = Screen.dp(TGX101_FIELD_HEIGHT);
    }
    float barHeight = Screen.dp(Tgx101SelectBar.HEIGHT);
    // (user 2026-12-07 «у классики я бы переделал меню»): with the classic field the bar is the classic panel itself — the
    // full width, flat, the panel's colour with its hairline on top, exactly the field's height in the field's place; only
    // the field's content and the buttons trade places
    boolean classic = !floatingLook;
    tgx101SelectBar.setCompact(!classic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q); // older: the full bar covers the field's buttons
    int wantHeight = classic ? Math.max(Screen.dp(TGX101_FIELD_HEIGHT), Math.round(fieldHeight)) : Screen.dp(Tgx101SelectBar.HEIGHT);
    ViewGroup.MarginLayoutParams barParams = (ViewGroup.MarginLayoutParams) tgx101SelectBar.getLayoutParams();
    int wantSide = classic ? 0 : Screen.dp(FLOATING_INPUT_SIDE);
    if (tgx101SelectBarClassic != classic || barParams.height != wantHeight || barParams.leftMargin != wantSide) {
      tgx101SelectBarClassic = classic;
      barParams.height = wantHeight;
      barParams.leftMargin = barParams.rightMargin = wantSide;
      tgx101SelectBar.setLayoutParams(barParams);
      tgx101SelectBar.setGlass(classic ? tgx101ClassicSelectBack() : tgx101RecordBarBackground(tgx101SelectBar, false));
      org.thunderdog.challegram.Tgx101Diag.mark("select bar: " + (classic ? "classic panel, " + wantHeight + " px" : "floating"));
    }
    if (classic) {
      barHeight = wantHeight;
      fieldHeight = wantHeight;
    }
    float y = fieldBottom - contentView.getHeight();
    if (tgx101SelectBar.getTranslationY() != y) tgx101SelectBar.setTranslationY(y);
    float fieldAlpha;
    if (!tgx101SelectBarShown.getValue()) {
      // (user 2026-12-08 «прячется как-то не современно», variant Б): leaving is its own motion, not the showing played back —
      // the buttons go one after another, the glass settles into the field with a soft give, the field comes in under it
      float t = 1f - f;
      float h = MathUtils.clamp((t - .2f) / .6f);
      float hb = h <= 0f ? 0f : 1f + 2.4f * (float) Math.pow(h - 1f, 3) + 1.4f * (float) Math.pow(h - 1f, 2);
      float height = barHeight - (barHeight - fieldHeight) * hb;
      tgx101SelectBar.setLeave(barHeight - height, t);
      float barAlpha = 1f - MathUtils.clamp((t - .55f) / .3f);
      if (tgx101SelectBar.getAlpha() != barAlpha) tgx101SelectBar.setAlpha(barAlpha);
      // the field starts while the last buttons are still going: no empty moment between them (Xiaomi recording: 2 frames)
      float fa = MathUtils.clamp((t - .3f) / .5f);
      fieldAlpha = 1f - (float) Math.pow(1f - fa, 3);
    } else {
      // (user 2026-12-11, the reference filmed): the field fades while the buttons come in over it, rising a little — no
      // empty capsule between them (ours: the field's content went at 40 %, the buttons began at 35 %, one frame empty)
      float height = fieldHeight + (barHeight - fieldHeight) * f;
      float content = MathUtils.clamp((f - .1f) / .7f);
      tgx101SelectBar.setReveal(barHeight - height, content);
      float barAlpha = MathUtils.clamp(f / .3f);
      if (tgx101SelectBar.getAlpha() != barAlpha) tgx101SelectBar.setAlpha(barAlpha);
      tgx101SelectBar.setTranslationY(y + Screen.dp(8f) * (1f - content) * (1f - content));
      fieldAlpha = 1f - MathUtils.clamp(f / .55f);
    }
    if (bottomWrap.getAlpha() != fieldAlpha) bottomWrap.setAlpha(fieldAlpha);
    tgx101FadeFieldParts(fieldAlpha);
  }

  /** the field's buttons stand beside it, not in it: they go with it under the selection capsule (it no longer covers them) */
  private void tgx101FadeFieldParts (float alpha) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
    for (View v : new View[] {emojiButton, tgx101LeftClip, tgx101MenuPill, attachButtons, sendButton, messageSenderButton}) {
      if (v != null && v.getTransitionAlpha() != alpha) v.setTransitionAlpha(alpha);
    }
  }


  private void copySelectedMessages () {
    if (selectedMessageIds == null || selectedMessageIds.size() == 0) {
      return;
    }
    if (selectedMessageIds.size() == 1) {
      MessageWithProperties message = getSingleSelectedMessage();
      TdApi.FormattedText formattedText = message != null ? Td.textOrCaption(message.message.content) : null;
      if (formattedText != null) {
        UI.copyText(TD.toCopyText(formattedText), R.string.CopiedText);
      }
      return;
    }

    SpannableStringBuilder b = new SpannableStringBuilder();
    boolean first = true;
    final int size = selectedMessageIds.size();
    for (int i = 0; i < size; i++) {
      long messageId = selectedMessageIds.keyAt(i);
      TGMessage m = selectedMessageIds.valueAt(i);
      TdApi.Message msg = m.getMessage(messageId);

      if (msg == null) {
        continue;
      }

      if (first) {
        first = false;
      } else {
        b.append("\n\n");
      }

      String author = tdlib.messageAuthor(msg);
      if (msg.viaBotUserId != 0) {
        b.append(Lang.getString(R.string.message_nameViaBot, author, "@" + tdlib.cache().userUsername(msg.viaBotUserId)));
      } else {
        b.append(author);
      }
      b.append(", [");
      b.append(Lang.getTimestamp(msg.date, TimeUnit.SECONDS));
      b.append("]");
      if (msg.isChannelPost) {
        if (!StringUtils.isEmpty(msg.authorSignature)) {
          b.append("\n[");
          b.append(Lang.getString(R.string.PostedBy, msg.authorSignature));
          b.append("]");
        }
      }
      if (msg.replyTo != null) {
        String inReply = m.getInReplyTo();
        if (!StringUtils.isEmpty(inReply)) {
          b.append("\n[");
          b.append(Lang.getString(R.string.InReplyToX, inReply));
          b.append("]");
        }
      }
      if (msg.forwardInfo != null) {
        b.append("\n[ ");
        b.append(Lang.getString(R.string.ForwardedFromX, m.getSourceName()));
        b.append(" ]");
      }
      TdApi.FormattedText text = Td.textOrCaption(msg.content);
      if (msg.content.getConstructor() != TdApi.MessageText.CONSTRUCTOR && msg.content.getConstructor() != TdApi.MessageAnimatedEmoji.CONSTRUCTOR) {
        b.append("\n[");
        ContentPreview preview = ContentPreview.getChatListPreview(tdlib, msg.chatId, msg, true);
        b.append(preview.buildText(false));
        b.append("]");
      }
      //noinspection UnsafeOptInUsageError
      if (!Td.isEmpty(text)) {
        b.append('\n');
        b.append(TD.toCopyText(text));
      }
    }

    UI.copyText(b, R.string.CopiedMessages);
  }

  private boolean canCopySelectedMessages () {
    if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
      SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
      return c != null && c.canCopyMessages();
    }
    if (selectedMessageIds == null || selectedMessageIds.size() == 0) {
      return false;
    }
    if (selectedMessageIds.size() == 1) {
      MessageWithProperties m = getSingleSelectedMessage();
      return m.message.canBeSaved && TD.canCopyText(m.message);
    }
    // TGx101 (user 2026-12-08 «2 файла могу копировать, а 1 файл копировать не могу»): «Copy» takes the text — one photo
    // without a caption had none and was pale, two of them gave «name, [time] Photo» twice; now several need a text too
    boolean anyText = false;
    for (int i = 0; i < selectedMessageIds.size(); i++) {
      TdApi.Message message = selectedMessageIds.valueAt(i).getMessage(selectedMessageIds.keyAt(i));
      if (message == null || !message.canBeSaved) {
        return false;
      }
      if (TD.canCopyText(message)) anyText = true;
    }
    return anyText && !isSecretChat();
  }

  private boolean canDeleteSelectedMessages () {
    if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
      SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
      return c != null && c.canDeleteMessages();
    }
    if (selectedMessageIds != null) {
      final int size = selectedMessageIds.size();
      for (int i = 0; i < size; i++) {
        long messageId = selectedMessageIds.keyAt(i);
        TGMessage m = selectedMessageIds.valueAt(i);
        TdApi.Message msg = m.getMessage(messageId);
        TdApi.MessageProperties properties = m.lastMessageProperties(messageId);
        if (msg == null || (!properties.canBeDeletedForAllUsers && !properties.canBeDeletedOnlyForSelf)) {
          return false;
        }
      }
      return size > 0;
    }
    return false;
  }

  private boolean canResendSelectedMessages () {
    if (chat != null && chat.canBeReported && selectedMessageIds != null && !isEventLog()) {
      int size = selectedMessageIds.size();
      if (size > 1) {
        for (int i = 0; i < size; i++) {
          if (!selectedMessageIds.valueAt(i).tgx101CanSendAgain()) {
            return false;
          }
        }
        return true;
      }
    }
    return false;
  }

  private boolean canReportSelectedMessages (int otherButtonsCount) {
    if (chat != null && chat.canBeReported && selectedMessageIds != null && otherButtonsCount <= 3 && !isEventLog()) {
      int size = selectedMessageIds.size();
      if (size > 1) {
        for (int i = 0; i < size; i++) {
          if (!selectedMessageIds.valueAt(i).canBeReported()) {
            return false;
          }
        }
        return true;
      }
    }
    return false;
  }

  private boolean canViewSelectedMessages () {
    if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
      SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
      return c != null && c.getSelectedMediaCount() == 1;
    }
    return false;
  }

  private boolean canSendSelectedMessages () {
    if (pagerScrollPosition == 0 && selectedMessageIds != null && selectedMessageIds.size() > 0) {
      for (int i = 0; i < selectedMessageIds.size(); i++) {
        TGMessage msg = selectedMessageIds.valueAt(i);
        TdApi.Message message = msg.getMessage(selectedMessageIds.keyAt(i));
        if (message == null || message.schedulingState == null)
          return false;
      }
      return true;
    }
    return false;
  }

  private boolean canClearCacheSelectedMessages () {
    if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
      SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
      return c != null && c.canClearMessages();
    }
    if (selectedMessageIds != null) {
      boolean hasMergedMessages = false;
      int canClearCache = 0;
      for (int i = 0; i < selectedMessageIds.size(); i++) {
        TGMessage msg = selectedMessageIds.valueAt(i);
        TdApi.Message message = msg.getMessage(selectedMessageIds.keyAt(i));
        if (TD.canDeleteFiles(tdlib(), message)) {
          canClearCache++;
          hasMergedMessages = hasMergedMessages || msg.getCombinedMessageCount() > 0;
        }
      }
      return canClearCache > 1 || hasMergedMessages;
    }
    return false;
  }

  private boolean canUnpinSelectedMessages () {
    return arePinnedMessages() && canPinAnyMessage(false);
  }

  private boolean canReplyToSelectedMessages () {
    MessageWithProperties msg = getSingleSelectedMessage();
    return pagerScrollPosition == 0 && msg != null && TD.canReplyTo(msg.message) && canWriteMessages();
  }

  private boolean canEditSelectedMessages () {
    MessageWithProperties msg = getSingleSelectedMessage();
    return !arePinnedMessages() && pagerScrollPosition == 0 && msg != null && msg.properties.canBeEdited && TD.canEditText(msg.message.content);
  }

  private boolean canShareSelectedMessages () {
    if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
      SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
      return c != null && c.canShareMessages();
    }
    if (selectedMessageIds != null) {
      final int size = selectedMessageIds.size();
      for (int i = 0; i < size; i++) {
        long messageId = selectedMessageIds.keyAt(i);
        TGMessage m = selectedMessageIds.valueAt(i);
        TdApi.Message msg = m.getMessage(messageId);
        if (msg == null || !m.lastMessageProperties(messageId).canBeForwarded) {
          return false;
        }
      }
      return size > 0;
    }
    return false;
  }

  public boolean unselectMessage (long messageId, TGMessage msg) {
    if (selectedMessageIds != null && msg != null && selectedMessageIds.get(messageId) != null) {
      selectMessage(messageId, msg, -1, -1, false, 0);
      updateSelectButtons();
      return true;
    }
    return false;
  }

  public void selectAllMessages (TGMessage msg, float pivotX, float pivotY) {
    LongSet ids = new LongSet(msg.getMessageCount());
    msg.getIds(ids);
    final int size = ids.size();
    final boolean unselect = msg.isCompletelySelected();
    boolean counterSet = false;
    for (long messageId : ids) {
      boolean ok = false;
      if (unselect) {
        ok = selectedMessageIds != null && selectedMessageIds.get(messageId) != null;
      } else {
        ok = selectedMessageIds == null || selectedMessageIds.get(messageId) == null;
      }
      if (ok && selectMessage(messageId, msg, pivotX, pivotY, false, size)) {
        counterSet = true;
      }
    }
    if (!counterSet) {
      int messageCount = getSelectedMessageCount();
      if (messageCount == 0) {
        closeSelectMode();
        return;
      }
      setSelectedCount(messageCount);
    }
    updateSelectButtons();
  }

  public void selectMessage (final long messageId, TGMessage msg, float pivotX, float pivotY) {
    selectMessage(messageId, msg, pivotX, pivotY, true, -1);
  }

  @Override
  protected org.thunderdog.challegram.navigation.CounterHeaderView getCounterHeaderView (org.thunderdog.challegram.navigation.HeaderView view) {
    org.thunderdog.challegram.navigation.CounterHeaderView counter = super.getCounterHeaderView(view);
    counter.tgx101SetHideSingle(true); // TGx101: one message selected — no «1» in the header, the count starts at 2
    return counter;
  }

  public int getSelectedMessageCount () {
    return selectedMessageIds != null ? selectedMessageIds.size() : 0;
  }

  private boolean selectMessage (final long messageId, final TGMessage msg, final float pivotX, final float pivotY, final boolean needCounter, final int openCount) {
    if (inTransformMode() && !inSelectMode()) {
      if (inSearchMode()) {
        closeSearchMode(() -> selectMessage(messageId, msg, pivotX, pivotY, needCounter, openCount));
      }
      return false;
    }
    synchronized (this) {
      if (selectedMessageIds == null) {
        selectedMessageIds = new LongSparseArray<>(50);
      }
    }
    boolean counterSet = false;
    if (!inSelectMode()) {
      msg.setSelected(messageId, true, true, pivotX, pivotY, this);
      putSelectedMessageId(messageId, msg);
      openSelectMode(needCounter ? 1 : openCount);
      counterSet = true;
    } else {
      TGMessage selected = selectedMessageIds.get(messageId);
      if (selected != null) {
        deleteSelectedMessageId(messageId);
        boolean finished = selectedMessageIds.size() == 0;
        msg.setSelected(messageId, false, true, pivotX, pivotY, finished ? this : null);
        if (finished) {
          closeSelectMode();
          return false;
        }
      } else {
        if (selectedMessageIds.size() < tdlib.forwardMaxCount()) {
          msg.setSelected(messageId, true, true, pivotX, pivotY, null);
          putSelectedMessageId(messageId, msg);
        } else {
          UI.showToast(Lang.plural(R.string.YouCantForwardMoreMessages, tdlib.forwardMaxCount()), Toast.LENGTH_SHORT);
        }
      }
      if (needCounter) {
        setSelectedCount(selectedMessageIds.size());
        counterSet = true;
      }
    }
    if (needCounter) {
      updateSelectButtons();
    }
    return counterSet;
  }

  /** TGx101: «Camera» in the attach menu (the camera button left the message input) */
  public void tgx101OpenCameraFromAttach () {
    View anchor = mediaButton != null ? mediaButton : inputView;
    if (!showPhotoVideoRestriction(anchor)) {
      openInAppCamera(new CameraOpenOptions().anchor(anchor).noTrace(isSecretChat()));
    }
  }

  /** TGx101: text selection for a message (its text or caption, or a finished transcription). Returns false if there's no text. */
  public boolean tgx101OpenSelectText (TGMessage msg) {
    return tgx101OpenSelectText(msg, null, 0, 0);
  }

  /** TGx101: in-bubble selection for text messages (double long press); the quote window for captions, the old dialog for transcriptions */
  public boolean tgx101OpenSelectText (TGMessage msg, @Nullable org.thunderdog.challegram.component.chat.MessageView view, float touchX, float touchY) {
    String transcription = org.thunderdog.challegram.data.Tgx101Transcription.canTranscribe(msg.getMessage().content) ?
      org.thunderdog.challegram.data.Tgx101Transcription.doneText(tdlib, msg.getMessage()) : null;
    TdApi.FormattedText text = null;
    if (transcription == null) {
      TdApi.Message message = null;
      if (msg instanceof TGMessageMedia) {
        message = msg.getMessage(((TGMessageMedia) msg).getCaptionMessageId());
      }
      if (message == null) {
        message = msg.getNewestMessage();
      }
      text = Td.textOrCaption(message.content);
      if (text == null || StringUtils.isEmpty(text.text) || !msg.canBeSaved() || !msg.canCopyText()) {
        return false;
      }
    }
    // the message stays selected while its text is selected (no jump) and after it closes — a tap unchecks it as usual
    if (view != null && Settings.instance().useTgx101TextEditor() && Tgx101MessageTextSelection.show(this, tdlib, view, msg, touchX, touchY, null)) {
      return true;
    }
    finishSelectMode(-1);
    if (transcription != null) {
      SelectTextForQuoteDialog.showForTranscription(this, tdlib, msg, transcription);
    } else if (Settings.instance().useTgx101TextEditor()) {
      Tgx101TextEditor.showQuote(this, tdlib, msg, text); // TGx101: no old «Select text» dialog with the new system
    } else {
      SelectTextForQuoteDialog.show(this, tdlib, msg, text);
    }
    return true;
  }

  @Override
  public void finishSelectMode (int position) {
    if ((position == -2 || position == -1)) {
      if (selectedMessageIds != null) {
        int size = selectedMessageIds.size();
        for (int i = 0; i < size; i++) {
          long messageId = selectedMessageIds.keyAt(i);
          selectedMessageIds.valueAt(i).setSelected(messageId, false, position == -1, -1, -1, i == size - 1 ? this : null);
        }
        clearSelectedMessageIds();
      }
      if (pagerContentAdapter != null) {
        iterateMediaTabs(c ->
          c.setInMediaSelectMode(false)
        );
      }
      if (position == -1) {
        closeSelectMode();
      }
    }
    if (position == -2) {
      leaveTransformMode();
      if (tgx101SelectBar != null && tgx101SelectBarShown.getValue()) {
        tgx101SelectBarShown.setValue(false, false); // this way out has no onLeaveSelectMode (vivo 21:41: the bar stayed)
        org.thunderdog.challegram.Tgx101Diag.mark("select bar: hide (the chat reset)");
      }
    }
  }

  private FactorAnimator selectableAnimator;
  private float selectableFactor;

  private void resetSelectableControl () {
    selectableAnimator = null;
    selectableFactor = 0f;
  }

  @Override
  public void onSelectableModeChanged (boolean isSelectable, FactorAnimator animator) {
    selectableAnimator = animator;
  }

  private void putSelectedMessageId (long messageId, TGMessage container) {
    synchronized (this) {
      if (selectedMessageIds == null) {
        selectedMessageIds = new LongSparseArray<>();
      }
      selectedMessageIds.put(messageId, container);
    }
  }

  private void deleteSelectedMessageId (long messageId) {
    synchronized (this) {
      if (selectedMessageIds != null) {
        selectedMessageIds.remove(messageId);
      }
    }
  }

  private void clearSelectedMessageIds () {
    synchronized (this) {
      if (selectedMessageIds != null) {
        selectedMessageIds.clear();
      }
    }
  }

  public boolean isMessageSelected (long chatId, long messageId, TGMessage container) {
    synchronized (this) {
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        int i = selectedMessageIds.indexOfKey(messageId);
        if (i >= 0) {
          TGMessage msg = selectedMessageIds.valueAt(i);
          if (msg != null && msg.getChatId() == chatId) {
            selectedMessageIds.setValueAt(i, container);
            return true;
          }
        }
      }
    }
    return false;
  }

  public float getSelectableFactor () {
    return selectableFactor;
  }

  @Override
  public void onSelectableFactorChanged (float factor, FactorAnimator callee) {
    if (selectableAnimator == callee && selectableFactor != factor) {
      selectableFactor = factor;
      MessagesAdapter adapter = manager.getAdapter();
      final int messageCount = adapter.getMessageCount();
      for (int i = 0; i < messageCount; i++) {
        TGMessage msg = adapter.getMessage(i);
        if (msg != null) {
          msg.onSelectableFactorChanged();
        }
      }
    }
  }

  public boolean canWriteMessages () {
    return inputView != null && bottomWrap.getVisibility() == View.VISIBLE && inputView.getVisibility() == View.VISIBLE;
  }

  public boolean canWriteMessagesOrWaitingForReply () {
    return canWriteMessages() || (actionShowing && actionMode == ACTION_AWAITING_REPLY);
  }

  public boolean canPinAnyMessage (boolean checkUi) {
    return (checkUi ? canWriteMessages() : hasWritePermission()) && chat != null && tdlib.canPinMessages(chat) && !areScheduled;
  }

  public boolean isSecretChat () {
    return chat != null && ChatId.isSecret(chat.id);
  }

  public boolean inPreviewSearchMode () {
    return inPreviewMode && previewMode == PREVIEW_MODE_SEARCH;
  }

  public boolean isSelfChat () {
    return chat != null && tdlib.isSelfChat(chat.id);
  }

  @Deprecated
  private boolean hasWritePermission () {
    // FIXME: this check is outdated and no longer correct
    return chat != null && tdlib.canSendBasicMessage(chat) && !isEventLog();
  }

  public boolean canSendPhotosAndVideos () { // FIXME separate photos and videos
    return
      tdlib.canSendMessage(chat, RightId.SEND_PHOTOS) &&
      tdlib.canSendMessage(chat, RightId.SEND_VIDEOS);
  }

  public boolean hasSendMessagePermission (@RightId int rightId) {
    return chat != null && tdlib.canSendMessage(chat, rightId) && !isEventLog();
  }

  public boolean hasSendBasicMessagePermission () {
    return chat != null && tdlib.canSendBasicMessage(chat) && !isEventLog();
  }

  public boolean hasSendSomeMediaPermission () {
    return chat != null && tdlib.canSendSendSomeMedia(chat) && !isEventLog();
  }

  // test

  private OptionDelegate newMessageOptionDelegate (final MessageContext context) {
    return newMessageOptionDelegate(context.message, context.messageSender, context.tag);
  }

  private void cancelSheduledKeyboardOpeningAndHideAllKeyboards () {
    if (needShowKeyboardAfterHideMessageOptions || needShowEmojiKeyboardAfterHideMessageOptions) {
      needShowEmojiKeyboardAfterHideMessageOptions = false;
      needShowKeyboardAfterHideMessageOptions = false;
      hideAllKeyboards();
    }
  }

  @SuppressWarnings("unchecked")
  /** TGx101: runs a message menu action without the menu (the swipe actions) */
  public boolean tgx101RunMessageAction (TGMessage message, int id) {
    return newMessageOptionDelegate(message, null, null).onOptionItemPressed(null, id);
  }

  /** TGx101 (user 2026-10-11): «Delete for everyone» from a double tap or the swipe — always asks first; where it
   * can't be deleted for everyone, asks to delete it for me */
  public void tgx101ConfirmDeleteForAll (TGMessage message) {
    if (!message.canBeDeletedForSomebody()) {
      return;
    }
    final boolean forAll = message.tgx101CanDeleteForAll();
    final long chatId = message.getChatId();
    final TdApi.Message[] all = message.getAllMessages();
    final long[] messageIds = new long[all.length];
    for (int i = 0; i < all.length; i++) messageIds[i] = all[i].id;
    showOptions(Lang.getString(forAll ? R.string.Tgx101DeleteForAllInfo : R.string.Tgx101DeleteForMeInfo),
      new int[] {R.id.btn_done, R.id.btn_cancel},
      new String[] {Lang.getString(forAll ? R.string.Tgx101DeleteForAll : R.string.Tgx101DeleteForMe), Lang.getString(R.string.Cancel)},
      new int[] {OptionColor.RED, OptionColor.NORMAL},
      new int[] {R.drawable.baseline_delete_forever_24, R.drawable.baseline_cancel_24},
      (itemView, id) -> {
        if (id == R.id.btn_done) {
          org.thunderdog.challegram.Tgx101Diag.mark("delete: " + messageIds.length + " message(s), for all " + forAll);
          tdlib.deleteMessages(chatId, messageIds, forAll);
        }
        return true;
      });
  }

  private OptionDelegate newMessageOptionDelegate (final TGMessage selectedMessage, final TdApi.ChatMember selectedMessageSender, final Object selectedMessageTag) {
    return (itemView, id) -> {
      if (id == R.id.btn_cancel) {
        return true;
      }
      if (selectedMessage == null) {
        return false;
      }
      if (id == R.id.btn_emojiPackInfoButton) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        tdlib.ui().showStickerSets(MessagesController.this, ((EmojiPacksInfoView) itemView).getEmojiPacksIds(), true, null);
        return true;
      } else if (id == R.id.btn_messageApplyLocalization) {
        if (selectedMessage.getMessage().content.getConstructor() == TdApi.MessageDocument.CONSTRUCTOR) {
          TdApi.Document document = ((TdApi.MessageDocument) selectedMessage.getMessage().content).document;
          tdlib.ui().readCustomLanguage(this, document, langPack -> tdlib.ui().showLanguageInstallPrompt(this, langPack, selectedMessage.getMessage()), null);
        }
        return true;
      } else if (id == R.id.btn_messageInstallTheme) {
        if (selectedMessage.getMessage().content.getConstructor() == TdApi.MessageDocument.CONSTRUCTOR) {
          TdApi.Document document = ((TdApi.MessageDocument) selectedMessage.getMessage().content).document;
          tdlib.ui().readCustomTheme(this, document, null, null);
        }
        return true;
      } else if (id == R.id.btn_messageSponsorInfo) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        ModernActionedLayout mal = new ModernActionedLayout(this);
        mal.setController(new SponsoredMessagesInfoController(mal, R.string.SponsoredInfoMenu));
        mal.initCustom();
        mal.show();
        return true;
      } else if (id == R.id.btn_messageCopyLink) {
        tdlib.getMessageLink(selectedMessage.getNewestMessage(), selectedMessage.getMessageCount() > 1, messageThread != null, link -> UI.copyText(link.url, link.isPublic ? R.string.CopiedLink : R.string.CopiedLinkPrivate));
        return true;
      } else if (id == R.id.btn_messageRetractVote) {
        TdApi.Message message = selectedMessage.getMessage();
        tdlib.send(new TdApi.SetPollAnswer(message.chatId, message.id, null), tdlib.typedOkHandler());
        return true;
      } else if (id == R.id.btn_messagePollStop) {
        TdApi.Message message = selectedMessage.getMessage();
        TdApi.Poll poll = ((TdApi.MessagePoll) message.content).poll;
        boolean isQuiz = poll.type.getConstructor() == TdApi.PollTypeQuiz.CONSTRUCTOR;
        showOptions(Lang.getStringBold(isQuiz ? R.string.StopQuizWarn : R.string.StopPollWarn, poll.question), new int[] {R.id.btn_done, R.id.btn_cancel}, new String[] {Lang.getString(isQuiz ? R.string.StopQuiz : R.string.StopPoll), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_poll_24, R.drawable.baseline_cancel_24}, (optionItemView, optionId) -> {
          if (optionId == R.id.btn_done) {
            tdlib.send(new TdApi.StopPoll(message.chatId, message.id, message.replyMarkup), tdlib.typedOkHandler());
          }
          return true;
        });
        return true;
      } else if (id == R.id.btn_messageLiveStop) {
        ((TGMessageLocation) selectedMessage).stopLiveLocation();
        return true;
      } else if (id == R.id.btn_messageAddContact) {
        TdApi.Contact contact = ((TdApi.MessageContact) selectedMessage.getMessage().content).contact;
        tdlib.ui().addContact(this, contact);
        return true;
      } else if (id == R.id.btn_messageCallContact) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        TdApi.Contact contact = ((TdApi.MessageContact) selectedMessage.getMessage().content).contact;
        showCallOptions(contact.phoneNumber, contact.userId);
        return true;
      } else if (id == R.id.btn_messageResend) {
        tdlib.tgx101ResendFailed(selectedMessage.getChatId(), java.util.Arrays.asList(selectedMessage.getAllMessages())); // TGx101: only the parts that didn't leave
        return true;
      } else if (id == R.id.btn_messageSendNow) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        context().tgx101ForgetInputRestore();
        if (!showRestriction(null, tdlib.getSlowModeRestrictionText(getChatId()))) {
          tdlib.send(new TdApi.EditMessageSchedulingState(getChatId(), selectedMessage.getId(), null), tdlib.typedOkHandler());
        }
        return true;
      } else if (id == R.id.btn_messageReschedule) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        tdlib.ui().showScheduleOptions(this, getChatId(), false, (sendOptions, disableMarkdown) -> {
          if (sendOptions.schedulingState != null) {
            tdlib.send(new TdApi.EditMessageSchedulingState(getChatId(), selectedMessage.getId(), sendOptions.schedulingState), tdlib.typedOkHandler());
          }
        }, null, null);
        return true;
      } else if (id == R.id.btn_messageShowSource) {
        selectedMessage.openSourceMessage();
        return true;
      } else if (id == R.id.btn_messageShowInChat) {
        long chatId = selectedMessage.getChatId();
        long messageId = selectedMessage.getSmallestId();
        long[] otherMessageIds = selectedMessage.getOtherMessageIds(messageId);
        tdlib.ui().openMessage(this, chatId, new MessageId(chatId, messageId, otherMessageIds), selectedMessage.openParameters());
        return true;
      } else if (id == R.id.btn_messageShowInChatSearch) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        if (inOnlyFoundMode()) {
          long chatId = selectedMessage.getChatId();
          long messageId = selectedMessage.getSmallestId();
          long[] otherMessageIds = selectedMessage.getOtherMessageIds(messageId);
          manager.setHighlightMessageId(new MessageId(chatId, messageId), MessagesManager.HIGHLIGHT_MODE_NORMAL);
          onSetSearchFilteredShowMode(false);
        }
        return true;
      } else if (id == R.id.btn_messageDirections) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        TdApi.MessageContent content = selectedMessage.getMessage().content;
        switch (content.getConstructor()) {
          case TdApi.MessageVenue.CONSTRUCTOR: {
            TdApi.Venue venue = ((TdApi.MessageVenue) content).venue;
            Intents.openDirections(venue.location.latitude, venue.location.longitude, venue.title, venue.address);
            break;
          }
          case TdApi.MessageLocation.CONSTRUCTOR: {
            TdApi.Location location = ((TdApi.MessageLocation) content).location;
            Intents.openDirections(location.latitude, location.longitude, null, null);
            break;
          }
        }
        return true;
      } else if (id == R.id.btn_messageFoursquare) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        String venueId = ((TdApi.MessageVenue) selectedMessage.getMessage().content).venue.id;
        tdlib.ui().openUrl(this, "https://foursquare.com/v/" + venueId, selectedMessage.openParameters());
        return true;
      } else if (id == R.id.btn_messageCall) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        tdlib.context().calls().makeCall(this, tdlib.calleeUserId(selectedMessage.getMessage()), null);
        return true;
      } else if (id == R.id.btn_messageShareCallLogs) {
        VoIPLogs.Pair logFiles = (VoIPLogs.Pair) selectedMessageTag;
        tdlib.ui().shareCallLogs(this, logFiles, true);
      } else if (id == R.id.btn_messageDelete) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        tdlib.ui().showDeleteOptions(this, selectedMessage.getAllMessagesAndProperties(), null);
        return true;
      } else if (id == R.id.btn_messageReport) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        if (selectedMessage.isSponsoredMessage()) {
          TdUi.reportChatSponsoredMessage(this, tdlib, getChatId(), selectedMessage.getSponsoredMessage());
        } else {
          reportChat(selectedMessage.getAllMessagesAndProperties(), null);
        }
        return true;
      } else if (id == R.id.btn_messageSelect) {
        selectAllMessages(selectedMessage, -1, -1);
        return true;
      } else if (id == R.id.btn_messageViewList) {//FIXME?
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        foundMessageId = new MessageId(selectedMessage.getMessage().chatId, selectedMessage.getMessage().id);
        searchFromUserMessageId = foundMessageId;
        manager.setHighlightMessageId(foundMessageId, MessagesManager.HIGHLIGHT_MODE_NORMAL);
        viewMessagesFromSender(selectedMessage.getMessage().senderId, true);
        return true;
      } else if (id == R.id.btn_messageRestrictMember) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        EditRightsController c = new EditRightsController(context, tdlib);
        c.setArguments(new EditRightsController.Args(selectedMessage.getChatId(), selectedMessage.getMessage().senderId, true, tdlib.chatStatus(selectedMessage.getChatId()), selectedMessageSender));
        navigateTo(c);
        return true;
      } else if (id == R.id.btn_messageBlockUser) {
        if (selectedMessageSender != null) {
          tdlib.ui().kickMember(this, selectedMessage.getChatId(), selectedMessage.getMessage().senderId, selectedMessageSender.status);
        }
      } else if (id == R.id.btn_messageUnblockMember) {
        if (selectedMessageSender != null) {
          tdlib.ui().unblockMember(this, selectedMessage.getChatId(), selectedMessage.getMessage().senderId, selectedMessageSender.status);
        }
        return true;
      } else if (id == R.id.btn_messageMore) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        IntList ids = new IntList(3);
        IntList icons = new IntList(3);
        StringList strings = new StringList(3);
        final long chatId = selectedMessage.getChatId();
        if (ChatId.isMultiChat(chatId) && !tdlib.isChannel(chatId) && TD.isAdmin(tdlib.chatStatus(chatId)) && Td.getSenderId(selectedMessage.getMessage().senderId) != chatId) {
          TdApi.MessageSender senderId = selectedMessage.getMessage().senderId;
          tdlib.send(new TdApi.GetChatMember(chatId, senderId), (otherMember, error) -> {
            runOnUiThreadOptional(() -> {
              if (!selectedMessage.isDestroyed()) {
                Object tag = MessageView.fillMessageOptions(this, selectedMessage, otherMember, ids, icons, strings, true);
                tgx101AddMoreActions(ids, icons, strings);
                if (!ids.isEmpty()) {
                  showMessageOptions(selectedMessage, ids.get(), strings.get(), icons.get(), tag, otherMember, true);
                }
              }
            });
          });
        } else {
          Object tag = MessageView.fillMessageOptions(this, selectedMessage, selectedMessageSender, ids, icons, strings, true);
          tgx101AddMoreActions(ids, icons, strings);
          if (!ids.isEmpty()) {
            showMessageOptions(selectedMessage, ids.get(), strings.get(), icons.get(), tag, selectedMessageSender, true);
          }
        }
        return true;
      } else if (id == R.id.btn_messageStickerSet) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        ((TGMessageSticker) selectedMessage).openStickerSet();
      } else if (id == R.id.btn_messageFavoriteContent || id == R.id.btn_messageUnfavoriteContent) {
        boolean isFavorite = id == R.id.btn_messageFavoriteContent;
        int fileId = ((TdApi.MessageSticker) selectedMessage.getMessage().content).sticker.sticker.id;
        TdApi.InputFile inputFile = new TdApi.InputFileId(fileId);
        tdlib.send(isFavorite ? new TdApi.AddFavoriteSticker(inputFile) : new TdApi.RemoveFavoriteSticker(inputFile), tdlib.typedOkHandler());
      } else if (id == R.id.btn_messageUnpin || id == R.id.btn_messagePin) {
        pinUnpinMessage(selectedMessage, id == R.id.btn_messagePin);
        return true;
      } else if (id == R.id.btn_messageReply) {
        TdApi.Message message = selectedMessage.getNewestMessage();
        selectedMessage.getMessageProperties(message.id, properties -> runOnUiThreadOptional(() -> {
          if (properties != null) {
            showReply(new MessageWithProperties(message, properties), null, 0, "", true, true);
            if (inputView.isEmpty()) {
              Keyboard.show(inputView);
            }
          }
        }));
        return true;
      } else if (id == R.id.btn_messageReplies) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        selectedMessage.openMessageThread();
        return true;
      } else if (id == R.id.btn_tgx101FilterSimilar) { // TGx101: message filters
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        Tgx101FiltersController.addRule(this, org.thunderdog.challegram.data.Tgx101MessageFilters.suggestion(selectedMessage.getMessage()), selectedMessage.getChatId(), tdlib.chatTitle(selectedMessage.getChatId()));
        return true;
      } else if (id == R.id.btn_messageReplyWithDice) {
        // TGx101 (user 2026-12-06 15:31 «екстераграм форум… куда ушло?»): from a forum's whole feed the dice went to General —
        // it goes to the topic of the dice it answers, as from inside that topic
        TdApi.MessageTopic diceTopic = selectedMessage.getMessage().topicId instanceof TdApi.MessageTopicForum ? selectedMessage.getMessage().topicId : null;
        sendDice(itemView, ((TdApi.MessageDice) selectedMessage.getMessage().content).emoji, diceTopic);
        return true;
      } else if (id == R.id.btn_copyTranslation || id == R.id.btn_messageCopy) {
        if (!selectedMessage.canBeSaved()) {
          context().tooltipManager().builder(itemView).show(tdlib, R.string.ChannelNoCopy).hideDelayed();
          return false;
        }
        TdApi.Message message = null;
        if (selectedMessage instanceof TGMessageMedia) {
          long messageId = ((TGMessageMedia) selectedMessage).getCaptionMessageId();
          message = selectedMessage.getMessage(messageId);
        }
        if (message == null) {
          message = selectedMessage.getNewestMessage();
        }
        TdApi.FormattedText text = id == R.id.btn_copyTranslation ? selectedMessage.getTranslatedText() : Td.textOrCaption(message.content);
        if (text != null)
          UI.copyText(TD.toCopyText(text), R.string.CopiedText);
        return true;
      } else if (id == R.id.btn_tgx101QuoteShare) {
        TdApi.Message message = null;
        if (selectedMessage instanceof TGMessageMedia) {
          message = selectedMessage.getMessage(((TGMessageMedia) selectedMessage).getCaptionMessageId());
        }
        if (message == null) message = selectedMessage.getNewestMessage();
        TdApi.FormattedText text = selectedMessage.isTranslated() ? selectedMessage.getTranslatedText() : Td.textOrCaption(message.content);
        ShareController.tgx101ShareAsQuote(this, text);
        return true;
      } else if (id == R.id.btn_messageTranscribe) {
        String transcription = org.thunderdog.challegram.data.Tgx101Transcription.doneText(tdlib, selectedMessage.getMessage());
        if (transcription != null) {
          UI.copyText(transcription, R.string.CopiedText); // TGx101: the whole transcription; a second long press selects part of it
        }
        return true;
      } else if (id == R.id.btn_starsPay) {
        org.thunderdog.challegram.data.Tgx101Stars.payForMessage(this, selectedMessage.getMessage());
        return true;
      } else if (id == R.id.btn_messageOpenRich) {
        org.thunderdog.challegram.data.Tgx101RichMessage.open(this, selectedMessage.getMessage());
        return true;
      } else if (id == R.id.btn_messageSelectText) {
        TdApi.Message message = null;
        if (selectedMessage instanceof TGMessageMedia) {
          long messageId = ((TGMessageMedia) selectedMessage).getCaptionMessageId();
          message = selectedMessage.getMessage(messageId);
        }
        if (message == null) {
          message = selectedMessage.getNewestMessage();
        }
        TdApi.FormattedText text = Td.textOrCaption(message.content);
        if (text != null) {
          Tgx101TextEditor.showQuote(this, tdlib, selectedMessage, text); // TGx101: the quote window
        }
        return true;
      } else if (id == R.id.btn_messageEdit || id == R.id.btn_tgx101EditorWindow) {
        TdApi.Message message = null;
        if (selectedMessage instanceof TGMessageMedia) {
          long messageId = ((TGMessageMedia) selectedMessage).getCaptionMessageId();
          message = selectedMessage.getMessage(messageId);
        }
        if (message == null) {
          message = selectedMessage.getNewestMessage();
        }
        TdApi.Message editingMessage = message;
        if (id == R.id.btn_tgx101EditorWindow && Tgx101TextEditor.canEdit(editingMessage)) { // TGx101: the message text window with formatting buttons
          Tgx101TextEditor.showEdit(this, tdlib, editingMessage);
          return true;
        }
        TdApi.MessageProperties properties = selectedMessage.lastMessageProperties(editingMessage.id);
        editMessage(new MessageWithProperties(editingMessage, properties));
        return true;
      } else if (id == R.id.btn_tgx101DownloadSave) {
        tgx101DownloadAndSave(selectedMessage);
        return true;
      } else if (id == R.id.btn_tgx101SelectInPlace) {
        View view = selectedMessage.findCurrentView();
        if (view instanceof org.thunderdog.challegram.component.chat.MessageView) {
          int[] loc = new int[2];
          view.getLocationOnScreen(loc);
          tgx101OpenSelectText(selectedMessage, (org.thunderdog.challegram.component.chat.MessageView) view,
            Tgx101MessageMenu.lastTouchRawX - loc[0], Tgx101MessageMenu.lastTouchRawY - loc[1]);
        } else {
          tgx101OpenSelectText(selectedMessage);
        }
        return true;
      } else if (id == R.id.btn_tgx101ToStorage) {
        org.thunderdog.challegram.ui.Tgx101SavedActions.organize(this, java.util.Arrays.asList(selectedMessage.getAllMessages()), null);
        return true;
      } else if (id == R.id.btn_tgx101SaveFavorite) {
        TdApi.Message[] all = selectedMessage.getAllMessages();
        long[] messageIds = new long[all.length];
        for (int i = 0; i < all.length; i++) messageIds[i] = all[i].id;
        tdlib.send(new TdApi.ForwardMessages(tdlib.selfChatId(), null, selectedMessage.getChatId(), messageIds, null, false, false), (result, error) -> {
          if (error != null) UI.showError(error);
          else if (org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib).bannerOff()) UI.showToast(R.string.Tgx101SwipeSaved, android.widget.Toast.LENGTH_SHORT); // else the «Saved» banner says it
          else org.thunderdog.challegram.data.Tgx101SavedStore.onSavedResult(tdlib, result);
        });
        return true;
      } else if (id == R.id.btn_messageShare) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        if (selectedMessage.canBeForwarded()) {
          shareMessages(selectedMessage.getAllMessages(), false);
        }
        return true;
      } else if (id == R.id.btn_chatTranslate) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        String spoken = !selectedMessage.isTranslatable() ? org.thunderdog.challegram.data.Tgx101Transcription.doneText(tdlib, selectedMessage.getMessage()) : null;
        if (spoken != null) {
          tgx101TranslateSpoken(spoken);
        } else {
          startTranslateMessages(selectedMessage);
        }
        return true;
      } else if (id == R.id.btn_tgx101ProfileMusicToggle) {
        TdApi.Audio audio = Tgx101ProfileMusic.audioOf(selectedMessage != null ? selectedMessage.getMessage() : null);
        if (audio != null) Tgx101ProfileMusic.toggle(tdlib, audio);
        return true;
      } else if (id == R.id.btn_tgx101Summary) {
        selectedMessage.tgx101ToggleSummary();
        return true;
      } else if (id == R.id.btn_chatTranslateOff) {
        stopTranslateMessages(selectedMessage);
        return true;
      } else if (id == R.id.btn_saveGif) {
        if (selectedMessageTag != null) {
          if (!selectedMessage.canBeSaved()) {
            context().tooltipManager().builder(itemView).show(tdlib, R.string.ChannelNoSave).hideDelayed();
            return false;
          }
          tdlib.ui().saveGifs(((List<TD.DownloadedFile>) selectedMessageTag));
        }
        return true;
      } else if (id == R.id.btn_saveFile) {
        if (selectedMessageTag != null) {
          if (!selectedMessage.canBeSaved()) {
            context().tooltipManager().builder(itemView).show(tdlib, R.string.ChannelNoSave).hideDelayed();
            return false;
          }
          TD.saveFiles(context, (List<TD.DownloadedFile>) selectedMessageTag);
        }
        return true;
      } else if (id == R.id.btn_openIn) {
        if (selectedMessageTag != null) {
          TdApi.Document document = ((TdApi.MessageDocument) selectedMessage.getMessage().content).document;
          String kind = Tgx101OpenWith.kindOf(document.fileName, document.mimeType);
          File file = new File(document.document.local.path);
          if (kind != null && file.exists()) {
            String name = U.getFileName(document.document.local.path);
            Tgx101OpenWith.choose(this, file, kind, Tgx101OpenWith.mimeOf(kind, document.mimeType), () -> {
              Tgx101OpenWith.skipRememberedOnce();
              U.openFile(this, name, file, document.mimeType, 0);
            });
          } else if (kind != null) {
            TdApi.File f = document.document;
            tdlib.files().downloadFile(f); // not on the phone yet: it downloads, the choice comes on the next tap
            UI.showToast(R.string.Tgx101FileWorking, android.widget.Toast.LENGTH_SHORT);
          } else {
            U.openFile(this, U.getFileName(document.document.local.path), file, document.mimeType, 0);
          }
        }
        return true;
      } else if (id == R.id.btn_addToPlaylist) {
        TdlibManager.instance().player().addToPlayList(selectedMessage.getMessage());
        return true;
      } else if (id == R.id.btn_downloadFile) {
        if (!selectedMessage.canBeSaved()) {
          context().tooltipManager().builder(itemView).show(tdlib, R.string.ChannelNoSave).hideDelayed();
          return false;
        }
        TdApi.File file = TD.getFile(selectedMessage);
        if (file != null && !file.local.isDownloadingActive && !file.local.isDownloadingCompleted) {
          tdlib.files().downloadFile(file);
        }
        return true;
      } else if (id == R.id.btn_pauseFile) {
        TdApi.File file = TD.getFile(selectedMessage);
        if (file != null && file.local.isDownloadingActive && !tdlib.context().player().isPlayingFileId(file.id)) {
          tdlib.files().cancelDownloadOrUploadFile(file, false, true);
        }
        return true;
      } else if (id == R.id.btn_viewStatistics) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        TdApi.Message[] messages = selectedMessage.getAllMessages();
        MessageStatisticsController statsController = new MessageStatisticsController(context, tdlib);
        if (messages.length == 1) {
          statsController.setArguments(new MessageStatisticsController.Args(messages[0].chatId, messages[0]));
        } else {
          statsController.setArguments(new MessageStatisticsController.Args(messages[0].chatId, Arrays.asList(messages)));
        }
        navigateTo(statsController);

        return true;
      } else if (id == R.id.btn_deleteFile) {
        if (selectedMessageTag != null) {
          TD.deleteFiles(this, (List<TD.DownloadedFile>) selectedMessageTag, null);
        } else {
          TdApi.Message[] messages = selectedMessage.getAllMessages();
          final SparseArrayCompat<TdApi.File> files = new SparseArrayCompat<>(messages.length);
          for (TdApi.Message message : messages) {
            List<TdApi.File> filesList = TD.getFiles(message);
            if (filesList != null) {
              for (TdApi.File file : filesList) {
                if (TD.canDeleteFile(message, file)) {
                  files.put(file.id, file);
                }
              }
            }
          }
          if (!files.isEmpty()) {
            TD.deleteFiles(this, ArrayUtils.asArray(files, new TdApi.File[files.size()]), null);
          }
        }
        return true;
      } else if (id == R.id.btn_stickerSetInfo) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        TdApi.MessageContent content = selectedMessage.getMessage().content;
        if (content.getConstructor() == TdApi.MessageSticker.CONSTRUCTOR) {
          TdApi.MessageSticker sticker = (TdApi.MessageSticker) content;
          tdlib.ui().showStickerSet(this, sticker.sticker.setId, null);
        }
        return true;
      }
      return true;
    };
  }

  // Action button

  private ChatBottomBarView bottomBar;

  private static final int BOTTOM_ACTION_NONE = 0;
  private static final int BOTTOM_ACTION_FOLLOW = 1;
  private static final int BOTTOM_ACTION_TOGGLE_MUTE = 2;
  private static final int BOTTOM_ACTION_UNPIN_ALL = 3;
  private static final int BOTTOM_ACTION_DISCUSS = 4;
  private static final int BOTTOM_ACTION_APPLY_WALLPAPER = 5;
  private static final int BOTTOM_ACTION_TEST = 100;

  private int bottomButtonAction;
  private boolean needBigPadding;

  private void checkExtraPadding () {
    boolean needBigPadding = bottomBarVisible.getValue(); //  && !scrollToBottomVisible;
    if (this.needBigPadding != needBigPadding) {
      this.needBigPadding = needBigPadding;
      manager.rebuildLastItem();
    }
  }

  public boolean needExtraBigPadding () {
    return needBigPadding && !inWallpaperPreviewMode();
  }

  private void showBottomButton (int bottomButtonAction, long bottomButtonData, boolean animated) {
    this.bottomButtonAction = bottomButtonAction;
    boolean animateButtonContent = animated && bottomBarVisible.getFloatValue() > 0f;
    switch (bottomButtonAction) {
      case BOTTOM_ACTION_FOLLOW:
        bottomBar.setAction(R.id.btn_follow, Lang.getString(R.string.Follow),  R.drawable.baseline_group_add_24, animateButtonContent);
        bottomBar.clearPreviewChat();
        break;
      case BOTTOM_ACTION_DISCUSS:
        bottomBar.setAction(R.id.btn_openLinkedChat, Lang.getString(R.string.Discuss), R.drawable.baseline_chat_bubble_24, animateButtonContent);
        bottomBar.setPreviewChatId(null, bottomButtonData, null);
        break;
      case BOTTOM_ACTION_TOGGLE_MUTE: {
        boolean notificationsEnabled = tdlib.chatNotificationsEnabled(getChatId());
        bottomBar.setAction(R.id.btn_mute, Lang.getString(notificationsEnabled ? R.string.Mute : R.string.Unmute), notificationsEnabled ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_active_24, animateButtonContent);
        bottomBar.clearPreviewChat();
        break;
      }
      case BOTTOM_ACTION_UNPIN_ALL: {
        bottomBar.setAction(R.id.btn_unpinAll, Lang.getString(canPinAnyMessage(false) ? R.string.UnpinAll : R.string.DismissAllPinned), R.drawable.deproko_baseline_pin_undo_24, animated);
        bottomBar.clearPreviewChat();
        break;
      }
      case BOTTOM_ACTION_TEST: {
        bottomBar.setAction(R.id.btn_test, "test", R.drawable.baseline_warning_24, animateButtonContent);
        bottomBar.clearPreviewChat();
        break;
      }
      case BOTTOM_ACTION_APPLY_WALLPAPER: {
        bottomBar.setAction(R.id.btn_applyWallpaper, Lang.getString(R.string.ChatBackgroundApply), R.drawable.baseline_warning_24, animateButtonContent);
        bottomBar.clearPreviewChat();
        break;
      }
    }
    bottomBarVisible.setValue(true, animated);
    checkExtraPadding();
  }

  private void hideBottomBar (boolean animated) {
    bottomBarVisible.setValue(false, animated);
    checkExtraPadding();
  }

  private void updateBottomBarStyle () {
    if (bottomBar == null)
      return;
    float bottomButtonFactor = bottomBarVisible.getFloatValue();
    // TGx101: with «Bell while scrolling» off the «Mute» bar stays a bar at the bottom
    float detachFactor = tgx101MuteBarPinned() ? 0f : scrollToBottomVisible.getFloatValue();
    float fromY = getBottomBarY();
    float alpha = (1f - 1f * detachFactor * (1f - bottomButtonFactor)) * (1f - searchControlsFactor);
    int moveBy = Screen.dp(74f) - Screen.dp(16f);
    float toY = -getButtonsOffset() - Screen.dp(16f) - moveBy - moveBy * mentionButtonFactor + (bottomWrap.getVisibility() == View.VISIBLE ? 0 : extraBottomInsetWithoutIme); //  -getReplyOffset() - (Screen.dp(74f) - Screen.dp(48f)) / 2f;
    bottomBar.setCollapseFactor(detachFactor);
    bottomBar.setAlpha(alpha);
    int dx = (int) ((bottomBar.getMeasuredWidth() / 2f - Screen.dp(16f) - Screen.dp(48f) / 2f) * detachFactor);
    bottomBar.setTranslationY(bottomButtonFactor == 1f && detachFactor == 0f ? fromY : fromY + (toY - fromY) * detachFactor);
    bottomBar.setTranslationX(dx);
    int desiredVisibility = (bottomButtonFactor > 0f && searchControlsFactor != 1f) ? View.VISIBLE : View.GONE;
    if (bottomBar.getVisibility() != desiredVisibility) {
      bottomBar.setVisibility(desiredVisibility);
    }
    final int bottomCover = getBottomCover();
    if (this.bottomCover != bottomCover) {
      this.bottomCover = bottomCover;
      manager.invalidateStickyElements();
    }
  }

  private float getBottomBarY () {
    final float bottomButtonFactor = bottomBarVisible.getFloatValue();
    final int barHeight = Screen.dp(48f) + extraBottomInset;
    final int baseY = needSearchControlsTranslate() ?
      (int) ((float) barHeight * MathUtils.clamp(searchControlsFactor)) : 0;
    return bottomButtonFactor == 1f ? baseY :
      baseY + (int) ((float) barHeight * (1f - bottomButtonFactor));
  }

  private int bottomCover;

  public int getBottomCover () {
    // The list ends above the bottom inset
    if (bottomBar == null || bottomWrap == null || bottomWrap.getVisibility() == View.VISIBLE) {
      return 0;
    }
    final int height = Screen.dp(48f);
    final float detachFactor = scrollToBottomVisible.getFloatValue();
    final float barCover = (height - getBottomBarY()) * (1f - detachFactor);
    float searchCover = 0f;
    if (searchControlsFactor > 0f) {
      searchCover = needSearchControlsTranslate() ?
        height - (Screen.dp(49f) + extraBottomInset) * (1f - searchControlsFactor) :
        height * searchControlsFactor;
    }
    return Math.round(Math.max(0f, Math.min(height, Math.max(barCover, searchCover))));
  }

  private static final int ANIMATOR_BOTTOM_BUTTON = 12;
  private final BoolAnimator bottomBarVisible = new BoolAnimator(ANIMATOR_BOTTOM_BUTTON, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  public int getBottomOffset () {
    return (int) (getReplyOffset() + getAttachedFilesOffset());
  }

  private static final int ACTION_DELETE_CHAT = 1;
  private static final int ACTION_BOT_START = 2;
  private static final int ACTION_JOIN_CHAT = 3;
  private static final int ACTION_OPEN_SUPERGROUP = 4;
  private static final int ACTION_UNBAN_USER = 5;
  private static final int ACTION_EMPTY = 6;
  private static final int ACTION_EVENT_LOG_SETTINGS = 7;
  private static final int ACTION_AWAITING_REPLY = 8;

  private FrameLayoutFix actionButtonWrap;
  private TextView actionButton;
  private boolean actionShowing;
  private int actionMode;

  public void showActionButton (int resource, int mode) {
    showActionButton(Lang.uppercase(Lang.getString(resource)), mode, true);
  }

  public void showActionButton (String string, int mode) {
    showActionButton(string, mode, true);
  }

  private String botStartArgument;

  public boolean showActionBotButton () {
    return showActionBotButton(botStartArgument);
  }

  public boolean showActionBotButton (String argument) {
    if (tdlib.isBotChat(chat)) {
      this.botStartArgument = argument;
      showActionButton(R.string.BotStart, ACTION_BOT_START);
      return true;
    }
    return false;
  }

  public void showActionDeleteChatButton () {
    if (ChatId.isBasicGroup(getChatId()) && chat.lastMessage != null && chat.lastMessage.content.getConstructor() == TdApi.MessageChatUpgradeTo.CONSTRUCTOR) {
      showActionButton(Lang.uppercase(Lang.getString(R.string.OpenSupergroup)), ACTION_OPEN_SUPERGROUP);
    } else {
      showActionButton(R.string.DeleteChat, ACTION_DELETE_CHAT);
    }
  }

  public void showActionJoinChatButton () {
    if (Settings.instance().tgx101HideJoinButton()) { // TGx101: no wide «Join» / «Request to join» bar, joining from the profile
      hideActionButton();
      setInputVisible(false, false);
      hideBottomBar(false);
      return;
    }
    TdApi.Supergroup supergroup = tdlib.chatToSupergroup(getChatId());
    if (supergroup != null && supergroup.joinByRequest && !TD.isAdmin(supergroup.status)) {
      showActionButton(supergroup.isChannel ? R.string.RequestJoinChannel : R.string.RequestJoinGroup, ACTION_JOIN_CHAT);
    } else {
      showActionButton(R.string.JoinChat, ACTION_JOIN_CHAT);
    }
  }

  public void showActionUnblockButton () {
    long userId = tdlib.chatUserId(chat);
    if (!tdlib.isRepliesChat(chat.id) && tdlib.isBotChat(chat)) {
      showActionButton(R.string.RestartBot, ACTION_BOT_START);
    } else {
      showActionButton(R.string.Unblock, ACTION_UNBAN_USER);
    }
  }

  public void showSecretChatAction (TdApi.SecretChat secretChat) {
    switch (secretChat.state.getConstructor()) {
      case TdApi.SecretChatStatePending.CONSTRUCTOR: {
        showActionButton(Lang.getString(R.string.AwaitingEncryption, tdlib.cache().userFirstName(secretChat.userId)), ACTION_EMPTY, false);
        break;
      }
      case TdApi.SecretChatStateClosed.CONSTRUCTOR: {
        showActionButton(Lang.getString(R.string.SecretChatCancelled), ACTION_EMPTY, false);
        break;
      }
    }
  }

  private void updateActionButton (CharSequence text, int mode, boolean isActive) {
    actionMode = mode;
    actionButton.setEnabled(isActive);
    actionButton.setTextColor(isActive ? Theme.textLinkColor() : Theme.textAccentColor());
    removeThemeListenerByTarget(actionButton);
    addThemeTextColorListener(actionButton, isActive ? ColorId.textLink : ColorId.text);
    Views.setMediumText(actionButton, text);
  }

  public void showActionButton (CharSequence text, int mode, boolean isActive) {
    if (actionShowing) {
      hideSoftwareKeyboard();
      updateActionButton(text, mode, isActive);
      return;
    }

    boolean initialized;

    if (actionButtonWrap == null) {
      actionButtonWrap = new FrameLayoutFix(context());
      actionButtonWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(49f)));

      actionButton = new NoScrollTextView(context());
      actionButton.setId(R.id.btn_chatAction);
      actionButton.setOnClickListener(this);
      actionButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
      actionButton.setTypeface(Fonts.getRobotoMedium());
      actionButton.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
      // actionButton.setSingleLine(false);
      RippleSupport.setSimpleWhiteBackground(actionButton, this);
      actionButton.setEllipsize(TextUtils.TruncateAt.END);
      actionButton.setGravity(Gravity.CENTER);
      actionButton.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

      actionButtonWrap.addView(actionButton);

      if (mode == ACTION_EVENT_LOG_SETTINGS) {
        ImageView imageView = new ImageView(context());
        imageView.setOnClickListener(this);
        imageView.setScaleType(ImageView.ScaleType.CENTER);
        imageView.setImageResource(R.drawable.baseline_help_outline_24);
        imageView.setColorFilter(Theme.getColor(ColorId.textNeutral));
        addThemeFilterListener(imageView, ColorId.textNeutral);
        imageView.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(49f), Screen.dp(49f), Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        imageView.setId(R.id.btn_help);
        actionButtonWrap.addView(imageView);
      }

      initialized = true;
    } else {
      initialized = false;
    }

    actionShowing = true;

    updateActionButton(text, mode, isActive);

    closeCommandsKeyboard(false);
    closeEmojiKeyboard();

    if (inputView != null) {
      inputView.setVisibility(View.GONE);
      inputView.setInput("", false, false);
    }

    hideAttachButtons();
    hideSendButton();
    hideEmojiButton();

    if (initialized) {
      bottomWrap.addView(actionButtonWrap, Math.min(bottomWrap.getChildCount(), 1));
    } else {
      actionButtonWrap.setVisibility(View.VISIBLE);
    }

    hideSoftwareKeyboard();
    tgx101UpdateHazeVisible();
  }

  public void hideActionButton () {
    if (!actionShowing) {
      return;
    }

    actionButtonWrap.setVisibility(View.GONE);
    if (inputView != null) {
      inputView.setVisibility(View.VISIBLE);
      checkSendButton(false);
    }

    displayEmojiButton();

    actionShowing = false;
    if (messageSenderButton != null) updateSelectMessageSenderInterface(false); // the field is back, and its avatar with it
    tgx101UpdateHazeVisible();
  }

  private void processChatAction () {
    switch (actionMode) {
      case ACTION_OPEN_SUPERGROUP: {
        if (chat != null && chat.lastMessage != null && chat.lastMessage.content.getConstructor() == TdApi.MessageChatUpgradeTo.CONSTRUCTOR) {
          TdApi.MessageChatUpgradeTo to = (TdApi.MessageChatUpgradeTo) chat.lastMessage.content;
          tdlib.ui().openSupergroupChat(this, to.supergroupId, null);
        }
        break;
      }
      case ACTION_DELETE_CHAT: {
        hideSoftwareKeyboard();
        tdlib.ui().showDeleteChatConfirm(this, getChatId());
        break;
      }
      case ACTION_BOT_START: {
        long chatId = getChatId();
        Runnable after = () -> {
          if (!isDestroyed() && getChatId() == chatId) {
            tdlib.sendBotStartMessage(tdlib.chatUserId(chatId), chat.id, botStartArgument);
            botStartArgument = null;
            hideActionButton();
          }
        };
        if (tdlib.chatFullyBlocked(chat.id)) {
          tdlib.unblockSender(tdlib.sender(chat.id), result -> {
            if (TD.isOk(result)) {
              tdlib.ui().postDelayed(after, 200);
            } else {
              tdlib.okHandler().onResult(result);
            }
          });
        } else {
          after.run();
        }
        break;
      }
      case ACTION_JOIN_CHAT: {
        // TGx101 (4PDA 2026-11-22, Android 5.1, public group @Vlessforu: «не присоединяется, при нажатии ничего не
        // происходит»): the wide «Join» bar asked AddChatMember for oneself and showed an error only as a tooltip over the
        // bar, and nothing went to the journal. Public chats are joined with JoinChat (a join request comes back as
        // INVITE_REQUEST_SENT); every outcome goes to the journal and an error is shown as a toast too
        final long joinChatId = chat.id;
        final boolean isChannelChat = tdlib.isChannel(joinChatId);
        final String title = tdlib.chatTitle(joinChatId);
        org.thunderdog.challegram.Tgx101Diag.mark("join: wide bar, chat " + joinChatId + ", status " + Tdlib.tgx101StatusName(tdlib.chatStatus(joinChatId)) + ", api " + android.os.Build.VERSION.SDK_INT);
        tdlib.client().send(ChatId.isUserChat(joinChatId) || ChatId.isSecret(joinChatId) ? new TdApi.AddChatMember(joinChatId, tdlib.myUserId(), 0) : new TdApi.JoinChat(joinChatId), result -> {
          if (result.getConstructor() == TdApi.Error.CONSTRUCTOR) {
            String err = TD.toErrorString(result);
            boolean requestSent = err != null && err.contains("INVITE_REQUEST_SENT");
            org.thunderdog.challegram.Tgx101Diag.mark("join: wide bar, chat " + joinChatId + (requestSent ? " — join request sent" : " refused: " + err));
            runOnUiThreadOptional(() -> {
              if (requestSent) {
                UI.showToast(Lang.getString(isChannelChat ? R.string.RequestJoinChannelSent : R.string.RequestJoinGroupSent, title), android.widget.Toast.LENGTH_SHORT);
                return;
              }
              UI.showError(result);
              if (isFocused()) {
                context
                  .tooltipManager()
                  .builder(actionButton)
                  .show(this, tdlib, R.drawable.baseline_error_24, err);
              }
            });
          } else {
            org.thunderdog.challegram.Tgx101Diag.mark("join: wide bar, chat " + joinChatId + " → joined, status now " + Tdlib.tgx101StatusName(tdlib.chatStatus(joinChatId)));
          }
        });
        break;
      }
      case ACTION_UNBAN_USER: {
        tdlib.unblockSender(tdlib.sender(chat.id), tdlib.okHandler());
        break;
      }
      case ACTION_EMPTY:
      case ACTION_AWAITING_REPLY: {
        // Nothing to do
        break;
      }
      case ACTION_EVENT_LOG_SETTINGS: {
        openEventLogSettings();
        break;
      }
    }
  }

  // Scroll button

  public void setScrollToBottomVisible (boolean isVisible, boolean isReverse) {
    setScrollToBottomVisible(isVisible, isReverse, isFocused() || getParentOrSelf().isFocused());
  }

  private static final int ANIMATOR_SCROLL_TO_BOTTOM = 6;
  private final BoolAnimator scrollToBottomVisible = new BoolAnimator(ANIMATOR_SCROLL_TO_BOTTOM, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
  private final BoolAnimator scrollToBottomReverse = new BoolAnimator(0, new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      scrollToBottomButton.setRotation(180f * factor);
    }
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 120l);

  public void setScrollToBottomVisible (boolean isVisible, boolean isReverse, boolean animated) {
    if (messagesHidden) {
      isVisible = false;
    }
    // TGx101 (user's video 2026-10-12 14:06 «во время печати стрелка прыгает… можно её вообще убирать во время набора»):
    // while something is being typed the arrow rode up and down with the growing field — it waits until the field is empty
    // user 2026-10-12 18:5x: only while typing — scrolling the chat brings the arrow back the usual way
    if (isVisible && tgx101TypingHidesArrow && inputView != null && inputView.getText() != null && inputView.getText().length() > 0 && getKeyboardState()) {
      isVisible = false;
    }
    scrollToBottomVisible.setValue(isVisible, animated);
    scrollToBottomReverse.setValue(isReverse, animated && scrollToBottomVisible.getFloatValue() > 0f);
    checkExtraPadding();
  }

  // TGx101: two chevrons while the arrow's next tap stops short of the end, one for the last step (the upper one rises away)
  private final BoolAnimator tgx101ArrowDouble = new BoolAnimator(0, new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      if (scrollToBottomButton != null) scrollToBottomButton.tgx101SetChevrons(factor);
    }
  }, androidx.core.view.animation.PathInterpolatorCompat.create(.4f, 0f, .2f, 1f), 260L);

  public void tgx101CheckArrowSteps () {
    boolean midway;
    try {
      midway = tgx101ArrowStep(false);
    } catch (Throwable t) {
      midway = false;
    }
    if (tgx101ArrowDouble.getValue() != midway) {
      org.thunderdog.challegram.Tgx101Diag.mark("arrow: " + (midway ? "two steps (double chevron)" : "last step (one chevron)"));
    }
    // the blue chevron rises and fades, the grey one glides to the middle — at once it jumped in one frame (user 2026-12-04
    // 11:16 recording «меняется на глазах так резко»); the blink before was the arrow going out and back, not this
    tgx101ArrowDouble.setValue(midway, scrollToBottomVisible.getFloatValue() > 0f && isFocused());
  }

  public void onFirstChatScroll () {

  }

  private void setUnreadCountBadge (int unreadCount, boolean isUpdate) {
    if (unreadCount != 0 && (inPreviewMode || isInForceTouchMode())) {
      return;
    }
    boolean animated = isUpdate && scrollToBottomVisible.getFloatValue() > 0f && isFocused();
    boolean isMuted = messageThread == null && !tgx101NotificationsOn();
    unreadCountView.setCounter(unreadCount, isMuted, animated);
    if (tgx101MissedPill != null) {
      tgx101MissedPill.setVisibility(messageThread == null && Tgx101AiMissed.canShow(tdlib, getChat(), unreadCount) ? View.VISIBLE : View.GONE);
    }
  }

  private @Nullable android.widget.TextView tgx101MissedPill;

  private static final int ANIMATOR_MENTION_BUTTON = 7;
  private FactorAnimator mentionButtonAnimator;
  private boolean mentionButtonVisible;
  private float mentionButtonFactor = 1f;
  private int mentionCountBadge;

  private void setMentionButtonVisible (boolean visible, boolean animated) {
    if (this.mentionButtonVisible != visible) {
      this.mentionButtonVisible = visible;
      final float toFactor = visible ? 1f : 0f;
      if (animated) {
        if (mentionButtonAnimator == null) {
          mentionButtonAnimator = new FactorAnimator(ANIMATOR_MENTION_BUTTON, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, this.mentionButtonFactor);
        }
        mentionButtonAnimator.animateTo(toFactor);
      } else {
        if (mentionButtonAnimator != null) {
          mentionButtonAnimator.forceFactor(toFactor);
        }
        setMentionButtonFactor(toFactor);
      }
    }
  }

  private void setMentionCountBadge (int mentionCount) {
    if (mentionCount > 0 && (inPreviewMode || isInForceTouchMode() || areScheduledOnly())) {
      return;
    }
    if (mentionCountBadge != mentionCount) {
      mentionCountBadge = mentionCount;
      boolean visible = mentionCount > 0;
      boolean animate = isFocused();
      mentionCountView.setCounter(mentionCount, false, animate && mentionButtonFactor > 0f);
      setMentionButtonVisible(visible, animate);
    }
  }

  private void setMentionButtonFactor (float factor) {
    if (this.mentionButtonFactor != factor) {
      this.mentionButtonFactor = factor;
      float range = MathUtils.clamp(factor);
      mentionButtonWrap.setAlpha(range);
      updateBottomBarStyle();
    }
  }



  private static final int ANIMATOR_REACTION_BUTTON = 15;
  private FactorAnimator reactionButtonAnimator;
  private boolean reactionButtonVisible;
  private float reactionButtonFactor = 1f;
  private int reactionCountBadge;

  private void setReactionButtonVisible (boolean visible, boolean animated) {
    if (this.reactionButtonVisible != visible) {
      this.reactionButtonVisible = visible;
      final float toFactor = visible ? 1f : 0f;
      if (animated) {
        if (reactionButtonAnimator == null) {
          reactionButtonAnimator = new FactorAnimator(ANIMATOR_REACTION_BUTTON, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, this.reactionButtonFactor);
        }
        reactionButtonAnimator.animateTo(toFactor);
      } else {
        if (reactionButtonAnimator != null) {
          reactionButtonAnimator.forceFactor(toFactor);
        }
        setReactionButtonFactor(toFactor);
      }
    }
  }

  private void setReactionCountBadge (int reactionCount) {
    if (reactionCount > 0 && (inPreviewMode || isInForceTouchMode() || areScheduledOnly())) {
      return;
    }
    if (reactionCountBadge != reactionCount) {
      reactionCountBadge = reactionCount;
      boolean visible = reactionCount > 0;
      boolean animate = isFocused();
      reactionsCountView.setCounter(reactionCount, true, animate && reactionButtonFactor > 0f);
      setReactionButtonVisible(visible, animate);
    }
    if (reactionCount > 0) {
      reactionsButton.setUnreadReaction(tdlib.getSingleUnreadReaction(getChatId()));
    }
  }

  private void setReactionButtonFactor (float factor) {
    if (this.reactionButtonFactor != factor) {
      this.reactionButtonFactor = factor;
      float range = MathUtils.clamp(factor);
      reactionsButtonWrap.setAlpha(range);
      updateBottomBarStyle();
    }
  }



  // Etc

  /** TGx101 (user 2026-12-02 «вставь изображение в поле ввода» → «предпросмотр»): a pasted image in the send preview, as a
   *  camera shot; the field's text goes as its caption and leaves the field once it is sent */
  public void tgx101PreviewPastedImage (java.io.File file) {
    if (isDestroyed() || showSlowModeRestriction(mediaButton, null) || showRestriction(mediaButton, RightId.SEND_PHOTOS)) {
      return;
    }
    final TdApi.FormattedText caption = inputView != null ? inputView.getOutputText(false) : null;
    final boolean hasCaption = caption != null && !StringUtils.isEmpty(caption.text);
    // (user 2026-12-02, recorded next to the reference «делай как в эталоне, и не нужно сразу открывать поле ввода»): there
    // the keyboard goes first and the preview opens over the whole chat; the caption takes the keyboard only on a tap. Ours
    // opened over the keyboard — the chat under it stayed squeezed, sent, the new message jumped in mid-screen and the
    // keyboard came back. The keyboard goes, the window waits for it
    boolean keyboardUp = getKeyboardState();
    if (keyboardUp) hideSoftwareKeyboard();
    U.toGalleryFile(file, false, galleryFile -> {
      if (isDestroyed()) {
        ImageStrictCache.instance().forget(galleryFile);
        return;
      }
      if (galleryFile == null) {
        UI.showToast(R.string.Tgx101PasteImageFailed, Toast.LENGTH_SHORT);
        return;
      }
      if (hasCaption) galleryFile.setCaption(caption);
      if (keyboardUp && getKeyboardState()) {
        UI.post(() -> tgx101OpenPastedPreview(galleryFile, hasCaption), 220); // the keyboard still going down
        return;
      }
      tgx101OpenPastedPreview(galleryFile, hasCaption);
    });
  }

  private void tgx101OpenPastedPreview (ImageGalleryFile galleryFile, boolean hasCaption) {
    if (isDestroyed()) {
      ImageStrictCache.instance().forget(galleryFile);
      return;
    }
    {
      MediaStack stack = new MediaStack(context, tdlib);
      stack.set(new MediaItem(context, tdlib, galleryFile));
      MediaViewController controller = new MediaViewController(context, tdlib);
      controller.setArguments(
        MediaViewController.Args.fromGallery(this, null, null,
          new MediaSpoilerSendDelegate() {
            @Override
            public boolean sendSelectedItems (View view, ArrayList<ImageFile> images, TdApi.MessageSendOptions options, boolean disableMarkdown, boolean asFiles, boolean showCaptionAboveMedia, boolean hasSpoiler) {
              sendPhotosAndVideosCompressed(new ImageGalleryFile[] {galleryFile}, false, options, disableMarkdown, asFiles, showCaptionAboveMedia, hasSpoiler);
              if (hasCaption && inputView != null) inputView.setInput("", false, true);
              return true;
            }
          },
          stack, areScheduledOnly()
        ).setReceiverChatId(getChatId())
         .setFlag(MediaViewController.Args.FLAG_DELETE_FILE_ON_EXIT, true));
      controller.open();
    }
  }

  public void startSwipe (View view) {
    messagesView.startSwipe(view);
  }

  // Reply utils

  public boolean highlightMessage (MessageId messageId, boolean isScheduled) {
    if (areScheduledOnly() == isScheduled) {
      highlightMessage(messageId);
      return true;
    }
    return false;
  }

  public void highlightMessage (MessageId messageId, @Nullable TdlibUi.UrlOpenParameters parameters) {
    if (parameters != null && parameters.messageId != null && parameters.messageId.getChatId() == messageId.getChatId()) {
      highlightMessage(messageId, parameters.messageId);
    } else {
      highlightMessage(messageId);
    }
  }

  public void highlightMessage (MessageId messageId) {
    if (inPreviewSearchMode()) {
      tdlib.ui().openMessage(this, getChatId(), messageId, null);
      return;
    }
    manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_NORMAL, null, pagerScrollPosition == 0);
    showMessagesListIfNeeded();
  }

  public void highlightMessage (MessageId messageId, MessageId fromMessageId) {
    if (inOnlyFoundMode()) {
      manager.setHighlightMessageId(messageId, MessagesManager.HIGHLIGHT_MODE_NORMAL);
      onSetSearchFilteredShowMode(false);
      return;
    }
    long[] returnToMessageIds = manager.tgx101ReturnForJump(messageId, fromMessageId);
    highlightMessage(messageId, returnToMessageIds);
  }

  public void highlightMessage (MessageId messageId, long[] returnToMessageIds) {
    if (inPreviewSearchMode()) {
      tdlib.ui().openMessage(this, getChatId(), messageId, null);
      return;
    }
    manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_NORMAL, returnToMessageIds, pagerScrollPosition == 0);
    showMessagesListIfNeeded();
  }

  public static class ReplyInfo {
    public final Tdlib tdlib;
    public final MessageWithProperties message;
    public final @Nullable TdApi.InputTextQuote quote;
    public final int checklistTaskId;
    public final String pollOptionId;
    public final long inChatId;
    public final @Nullable TdApi.MessageTopic inTopicId;

    public ReplyInfo (Tdlib tdlib, MessageWithProperties message, @Nullable TdApi.InputTextQuote quote, int checklistTaskId, String pollOptionId) {
      this(tdlib, message, quote, checklistTaskId, pollOptionId, 0, null);
    }

    public ReplyInfo (Tdlib tdlib, MessageWithProperties message, @Nullable TdApi.InputTextQuote quote, int checklistTaskId, String pollOptionId, long inChatId, @Nullable TdApi.MessageTopic inTopicId) {
      this.tdlib = tdlib;
      this.message = message;
      this.quote = quote;
      this.checklistTaskId = checklistTaskId;
      this.pollOptionId = pollOptionId;
      this.inChatId = inChatId;
      this.inTopicId = inTopicId;
    }

    public MessageId toMessageId () {
      return new MessageId(message.message);
    }

    public ReplyInfo withTopic (long inChatId, @Nullable TdApi.MessageTopic inTopicId) {
      if (inTopicId == null && inChatId == message.message.chatId) {
        inTopicId = message.message.topicId;
      }
      if (inTopicId != null && inTopicId.getConstructor() == TdApi.MessageTopicSavedMessages.CONSTRUCTOR) {
        inTopicId = null;
      }
      return new ReplyInfo(tdlib, message, quote, checklistTaskId, pollOptionId, inChatId, inTopicId);
    }

    @Override
    public boolean equals (@Nullable Object obj) {
      if (this == obj) return true;
      if (obj instanceof ReplyInfo) {
        ReplyInfo other = (ReplyInfo) obj;
        return Td.equalsTo(toInputMessageReply(), other.toInputMessageReply());
      }
      return false;
    }

    public long getDirectMessagesTopicId () {
      if (inTopicId != null && inTopicId.getConstructor() == TdApi.MessageTopicDirectMessages.CONSTRUCTOR) {
        return ((TdApi.MessageTopicDirectMessages) inTopicId).directMessagesChatTopicId;
      }
      return 0L;
    }

    public TdApi.InputMessageReplyTo toInputMessageReply () {
      if (inChatId != message.message.chatId || (inTopicId != null && !Td.equalsTo(inTopicId, message.message.topicId))) {
        return new TdApi.InputMessageReplyToExternalMessage(
          message.message.chatId,
          message.message.id,
          quote,
          checklistTaskId,
          pollOptionId
        );
      } else {
        return new TdApi.InputMessageReplyToMessage(
          message.message.id,
          quote,
          checklistTaskId,
          pollOptionId
        );
      }
    }
  }

  private ReplyInfo reply;
  private @Nullable ReplyBarView replyBarView;

  private CollapseListView topBar;
  private TopBarView actionView;
  private CollapseListView.Item actionItem;

  private CustomTextView toastAlertView;
  private CollapseListView.Item toastAlertItem;

  private PinnedMessagesBar pinnedMessagesBar;
  private CollapseListView.Item pinnedMessagesItem;

  private JoinRequestsView requestsView;
  private CollapseListView.Item requestsItem;
  private org.thunderdog.challegram.component.chat.Tgx101VoiceChatBar tgx101VoiceBar;
  private CollapseListView.Item tgx101VoiceItem;
  private CollapseListView.Item tgx101TopicsItem;
  private org.thunderdog.challegram.component.chat.Tgx101TopicsSwitch tgx101TopicsSwitch;
  // TGx101 (user 2026-12-07 «пустое место слева как исправить», chose «просто сдвинуть текст»): with the smiley button
  // hidden the text starts at the field's own edge, not after the empty place of the button (55 dp → 16 dp)
  private int tgx101InputStartBase = -1;

  /** TGx101 (user 2026-12-07 «слева, как в эталоне»): who sends — the avatar at the field's left edge, before the smiley */
  public boolean tgx101SenderOnLeft () {
    // not over «Only admins can write», «Join» and the like: there is no field to send from (user 2026-12-22)
    return Settings.instance().tgx101InputSenderAvatar() && messageSenderButton != null && canSelectSender() && !actionShowing;
  }

  public int tgx101SenderLeftX () {
    return (floatingLook ? Screen.dp(FLOATING_INPUT_SIDE) : 0) + Screen.dp(4f);
  }

  private static final float TGX101_SENDER_ROOM = 42f;

  /** the bot's menu button that opens its web app, or null (a menu of commands keeps the «/» button) */
  @Nullable
  private TdApi.BotMenuButton tgx101MenuButton () {
    if (chat == null || previewMode != PREVIEW_MODE_NONE || !tdlib.isBotChat(chat)) return null;
    TdApi.UserFullInfo full = tdlib.cache().userFull(TD.getUserId(chat), false);
    TdApi.BotMenuButton b = full != null && full.botInfo != null ? full.botInfo.menuButton : null;
    return b != null && !StringUtils.isEmpty(b.text) && !StringUtils.isEmpty(b.url) ? b : null;
  }

  /** the menu pill folds to its icon while a message is typed, the keyboard or the emoji panel is up */
  private void tgx101CheckPillFold () {
    if (tgx101MenuPill == null) return;
    boolean fold = sendFactor > .5f || emojiShown || (context().isKeyboardVisible() && inputView != null && inputView.hasFocus());
    tgx101MenuPill.setFolded(fold, isFocused());
  }

  private void tgx101UpdateInputStart () {
    if (inputView == null) return;
    boolean rtl = Lang.rtl();
    if (tgx101InputStartBase < 0) {
      tgx101InputStartBase = rtl ? inputView.getPaddingRight() : inputView.getPaddingLeft();
      tgx101InputEndBase = rtl ? inputView.getPaddingLeft() : inputView.getPaddingRight();
    }
    boolean swapped = tgx101ClipSwapped();
    tgx101ApplyClipSwap(swapped);
    int start = Settings.instance().tgx101InputEmojiHidden() && !swapped ? Math.max(Screen.dp(12f), tgx101InputStartBase - Screen.dp(39f)) : tgx101InputStartBase;
    int end = tgx101InputEndBase + (swapped ? Screen.dp(TGX101_SWAP_SMILEY_WIDTH) : 0);
    boolean senderLeft = tgx101SenderOnLeft();
    int room = senderLeft ? Screen.dp(TGX101_SENDER_ROOM) : 0;
    if (tgx101MenuPill != null) {
      TdApi.BotMenuButton b = tgx101MenuButton();
      boolean pill = b != null && !rtl && !senderLeft && !isEditingMessage() && bottomWrap != null && bottomWrap.getVisibility() == View.VISIBLE;
      if (pill && !b.text.equals(tgx101MenuPill.getText())) tgx101MenuPill.setText(b.text);
      tgx101MenuPill.setDot(pill && Tgx101MiniApps.find(tdlib, TD.getUserId(chat)) != null);
      tgx101MenuPill.setVisibility(pill ? View.VISIBLE : View.GONE);
      if (pill) room = tgx101MenuPill.pillWidth() + Screen.dp(2f);
    }
    start += room;
    if (emojiButton != null) emojiButton.setTranslationX(swapped ? 0 : rtl ? -room : room);
    if (tgx101LeftClip != null) tgx101LeftClip.setTranslationX(rtl ? -room : room);
    if (messageSenderButton != null) messageSenderButton.checkPosition();
    int left = rtl ? end : start, right = rtl ? start : end;
    if (inputView.getPaddingLeft() != left || inputView.getPaddingRight() != right) {
      inputView.setPadding(left, inputView.getPaddingTop(), right, inputView.getPaddingBottom());
    }
  }

  // TGx101 (user 2026-12-07 «вместо этого… возможность менять местами скрепку со смайлом»): MagiX «the clip on the left»
  private static final float TGX101_SWAP_SMILEY_WIDTH = 47f;
  public static final float TGX101_LEFT_ICON_SCALE = 1.12f;
  /** TGx101 (user 2026-12-07 «высоту немножечко сместить», no other rounding): the message field's one-line height */
  public static final float TGX101_FIELD_HEIGHT = 45f;
  private ImageView tgx101LeftClip;
  private org.thunderdog.challegram.component.chat.Tgx101BotMenuPill tgx101MenuPill;
  private final Runnable tgx101MiniAppsChanged = () -> { if (!isDestroyed()) tgx101UpdateInputStart(); };
  private boolean tgx101AttachEditHidden, tgx101SwapApplied;
  private int tgx101InputEndBase = -1;

  private boolean tgx101ClipSwapped () {
    return tgx101LeftClip != null && previewMode == PREVIEW_MODE_NONE && Settings.instance().tgx101SwapClipEmoji();
  }

  /** the smiley goes to the clip's place on the right (left of the microphone / send, where it stays while typing),
   * the clip to the smiley's place on the left */
  private void tgx101ApplyClipSwap (boolean swapped) {
    if (tgx101LeftClip == null || emojiButton == null) return;
    boolean rtl = Lang.rtl();
    if (swapped != tgx101SwapApplied) {
      tgx101SwapApplied = swapped;
      RelativeLayout.LayoutParams p = (RelativeLayout.LayoutParams) emojiButton.getLayoutParams();
      int side = floatingLook ? Screen.dp(FLOATING_INPUT_SIDE) : 0;
      p.addRule(RelativeLayout.ALIGN_PARENT_LEFT, 0);
      p.addRule(RelativeLayout.ALIGN_PARENT_RIGHT, 0);
      if (swapped) {
        p.width = Screen.dp(TGX101_SWAP_SMILEY_WIDTH);
        p.addRule(rtl ? RelativeLayout.ALIGN_PARENT_LEFT : RelativeLayout.ALIGN_PARENT_RIGHT);
        // the microphone's (and the send button's) place is the last 47 dp of the row
        p.leftMargin = p.rightMargin = side + Screen.dp(47f);
      } else {
        p.width = Screen.dp(55f);
        p.addRule(rtl ? RelativeLayout.ALIGN_PARENT_RIGHT : RelativeLayout.ALIGN_PARENT_LEFT);
        p.leftMargin = p.rightMargin = side;
      }
      emojiButton.setLayoutParams(p);
      // swapped, the clip's place stays held (invisible) for the smiley — the bot keyboard ▦ and the rest keep theirs
      if (mediaButton != null) mediaButton.setVisibility(swapped ? View.INVISIBLE : tgx101AttachEditHidden ? View.GONE : View.VISIBLE);
      if (attachButtons != null) attachButtons.setTgx101KeepPlace(swapped ? mediaButton : null);
    }
    boolean show = swapped && !tgx101AttachEditHidden && !actionShowing && bottomWrap != null && bottomWrap.getVisibility() == View.VISIBLE;
    // (user 2026-12-07 «значок слева, будь то скрепка или смайлик, чуточку больше, чем те, что справа»)
    float leftScale = TGX101_LEFT_ICON_SCALE, emojiScale = swapped ? 1f : leftScale;
    if (emojiButton.getScaleX() != emojiScale) { emojiButton.setScaleX(emojiScale); emojiButton.setScaleY(emojiScale); }
    if (tgx101LeftClip.getScaleX() != leftScale) { tgx101LeftClip.setScaleX(leftScale); tgx101LeftClip.setScaleY(leftScale); }
    tgx101LeftClip.setVisibility(show ? View.VISIBLE : View.GONE);
  }


  private boolean tgx101NeedTopicsUnder, tgx101FeedNow;
  /** a group with topics opened after «Send and open» (ShareController): Back goes to where the person was, so no
   * topics are put under its feed — once */
  public static long tgx101NoTopicsUnderChatId;
  private @Nullable HeaderButton tgx101TopicsButton;

  public @Nullable ReplyInfo getCurrentReplyId () {
    if (reply != null) {
      return reply.withTopic(getMessageThreadChatId(), getMessageTopicId());
    }
    return null;
  }

  public long getMessageThreadChatId () {
    return messageThread != null ? messageThread.getChatId() : getChatId();
  }

  public @Nullable ReplyInfo obtainReplyTo () {
    if (reply != null) {
      ReplyInfo replyTo = getCurrentReplyId();
      tgx101HoldBarForSend();
      // TGx101 (user 2026-10-14 11:32, exteraGram vs ours «что это за прыжки»): the reply bar was dropped in one frame as
      // the message went — now it slides away together with the new message gliding up
      closeReply(true, true);
      return replyTo;
    }
    return null;
  }

  public void removeReply (long chatId, long[] messageIds) {
    if (reply != null) {
      for (long msgId : messageIds) {
        if (reply.message.message.chatId == chatId && msgId == reply.message.message.id) {
          setReplyInfo(null, true);
          break;
        }
      }
    }
  }

  public void showReply (MessageWithProperties msg, @Nullable TdApi.InputTextQuote quote, int checklistTaskId, String pollOptionId, boolean byUser, boolean showKeyboard) {
    // TGx101 diag (user 2026-10-07 22:52 «я не свайпал сообщения на ответ, а ответ уже был»): who opened the reply bar
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      StackTraceElement[] st = new Throwable().getStackTrace();
      StringBuilder b = new StringBuilder("reply bar: shown (byUser " + byUser + ") by");
      for (int i = 1; i < Math.min(st.length, 6); i++) b.append(' ').append(st[i].getMethodName()).append(':').append(st[i].getLineNumber());
      org.thunderdog.challegram.Tgx101Diag.mark(b.toString());
    }
    if (inPreviewMode || isInForceTouchMode()) {
      return;
    }
    if (msg == null || msg.message.id == 0) {
      setReplyInfo(null, true);
      return;
    }
    if (inSearchMode()) {
      // TODO prevent keyboard close
      closeSearchMode(null);
    } else if (inSelectMode()) {
      finishSelectMode(-1);
    }
    if (context().getRecordAudioVideoController().isOpen()) showKeyboard = false; // the voice being recorded is the answer
    collapsePinnedMessagesBar(true);
    // TODO show keyboard properly
    if (reply == null || reply.message.message.id != msg.message.id || reply.message.message.chatId != msg.message.chatId || !Td.equalsTo(reply.quote, quote) || reply.checklistTaskId != checklistTaskId || !StringUtils.equalsOrBothEmpty(reply.pollOptionId, pollOptionId)) {
      final ReplyInfo newReply = new ReplyInfo(tdlib, msg, quote, checklistTaskId, pollOptionId);
      // TGx101 (user 2026-10-12 «раскрытие клавиатуры во время ответа должно быть плавным»): the reply bar slid in
      // ~35 ms before the keyboard started (two pushes). With the keyboard closed the bar now starts with the keyboard's
      // own animation (or after 150 ms if it never comes), so the field, the bar and the chat rise as one
      if (showKeyboard && floatingInput && !context().isKeyboardVisible() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        tgx101PendingReply = () -> {
          setReplyInfo(newReply, true);
          if (byUser) saveDraft(); // the draft keeps the reply too
        };
        messagesView.postDelayed(tgx101PendingReplyFallback, 150);
      } else {
        setReplyInfo(newReply, true);
      }

      if (byUser) {
        inputView.setTextChangedSinceChatOpened(true);
        saveDraft();
      }
    }
    if (showKeyboard) {
      Keyboard.show(inputView);
    }
    if (byUser) {
      tgx101KeepVisible(msg.message.id);
    }
  }

  private @Nullable Runnable tgx101PendingReply;
  private final Runnable tgx101PendingReplyFallback = this::tgx101RunPendingReply;

  private void tgx101RunPendingReply () {
    Runnable r = tgx101PendingReply;
    tgx101PendingReply = null;
    if (messagesView != null) messagesView.removeCallbacks(tgx101PendingReplyFallback);
    if (r != null && !isDestroyed()) r.run();
  }

  /** TGx101 (user's Vivo video 2026-10-05 «само скроллит вниз»): a reply opens the keyboard and the reply bar; the
   * list keeps its bottom, so the replied message slid off the top. 2026-10-06 (video 11:40 «подпрыгиваний быть не
   * должно»): it was scrolled back afterwards — up, then down. Now, while the keyboard and the bar open, every frame
   * is corrected before it is drawn, so the message never leaves the screen and nothing jumps */
  private @Nullable android.view.ViewTreeObserver.OnPreDrawListener tgx101KeepVisibleListener;
  private final Runnable tgx101KeepVisibleEnd = this::tgx101StopKeepVisible;

  /** Removed by time too: with no frame drawn (app in the background) it stayed, and every reply added one more */
  private void tgx101StopKeepVisible () {
    android.view.ViewTreeObserver.OnPreDrawListener l = tgx101KeepVisibleListener;
    tgx101KeepVisibleListener = null;
    if (messagesView != null) {
      messagesView.removeCallbacks(tgx101KeepVisibleEnd);
      if (l != null) messagesView.getViewTreeObserver().removeOnPreDrawListener(l);
    }
  }

  private void tgx101KeepVisible (long messageId) {
    if (messagesView == null) return;
    tgx101StopKeepVisible();
    final android.view.ViewTreeObserver observer = messagesView.getViewTreeObserver();
    final long until = android.os.SystemClock.uptimeMillis() + 900; // the keyboard and the reply bar are open by then
    final int[] logged = {0};
    // (user 2026-12-13 21:51 «нажал ответ на сообщение и чат резко спустился», journal 21:50:25: the chat at its end, the
    // message at the screen's top — it was held there, so the chat stopped riding with the keyboard and its newest 470 px went
    // under the field). At the end of the chat the chat rides up with the keyboard as the official app does; the quote in
    // the bar shows what the reply is to
    if (!messagesView.canScrollVertically(1)) {
      org.thunderdog.challegram.Tgx101Diag.mark("reply: the chat is at its end — it rides with the keyboard, nothing held");
      return;
    }
    // where the message is now (before the keyboard / bar move anything): it must not go higher than that. A message
    // whose top is already above the screen is not pulled down to it (logs 11:51: −585 / −1116 px jumps)
    int initialTop = Integer.MAX_VALUE;
    for (int i = 0; i < messagesView.getChildCount(); i++) {
      View child = messagesView.getChildAt(i);
      if (child instanceof org.thunderdog.challegram.component.chat.MessageView) {
        TGMessage m = ((org.thunderdog.challegram.component.chat.MessageView) child).getMessage();
        if (m != null && m.getMessage(messageId) != null) {
          // (user 2026-12-13 01:14, video vs the official app «когда текст внизу и я отвечаю — пузырь прыгает»): a message
          // standing at the bottom, by the field. Its top was held, so with the keyboard opening the chat only made a quick
          // 192 px step for the bar and the keyboard covered 895 px of the message. The official app keeps such a message
          // above the field: it rides up with the keyboard and the bar, a long one's top goes off the screen
          int visibleBottom = messagesView.getHeight() - messagesView.getPaddingBottom();
          if (child.getBottom() >= visibleBottom - Screen.dp(24f)) {
            org.thunderdog.challegram.Tgx101Diag.mark("reply: the message is at the bottom (" + child.getBottom() + " of " + visibleBottom + ") — it rides with the keyboard");
            return;
          }
          initialTop = child.getTop();
          break;
        }
      }
    }
    if (initialTop == Integer.MAX_VALUE) return; // not on the screen: nothing to keep
    final int allowedTop = Math.min(Screen.dp(8f), initialTop);
    tgx101KeepVisibleListener = new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        if (isDestroyed() || messagesView == null || android.os.SystemClock.uptimeMillis() > until) {
          if (tgx101KeepVisibleListener == this) {
            tgx101StopKeepVisible();
          } else if (messagesView != null) {
            messagesView.getViewTreeObserver().removeOnPreDrawListener(this);
          }
          return true;
        }
        for (int i = 0; i < messagesView.getChildCount(); i++) {
          View child = messagesView.getChildAt(i);
          if (child instanceof org.thunderdog.challegram.component.chat.MessageView) {
            TGMessage m = ((org.thunderdog.challegram.component.chat.MessageView) child).getMessage();
            if (m != null && m.getMessage(messageId) != null) {
              int top = child.getTop(), limit = allowedTop;
              if (top < limit) {
                messagesView.scrollBy(0, top - limit); // before this frame is drawn: no visible jump
                if (logged[0]++ == 0) org.thunderdog.challegram.Tgx101Diag.mark("reply: kept the message in view (" + top + "), frame by frame");
              } else {
                // TGx101 (user 2026-11-21 15:00 «при ответе сообщение ушло за клавиатуру и выровнялось», journal: a message
                // higher up the chat, the field rode up with the keyboard over it, the chat put it back half a second later):
                // it rides up with the field too — its bottom stays above the field, its top never above the screen
                int visibleBottom = messagesView.getHeight() - messagesView.getPaddingBottom() - Screen.dp(8f);
                int under = child.getBottom() - visibleBottom;
                int room = top - limit;
                int by = Math.min(under, room);
                if (by > 0) {
                  messagesView.scrollBy(0, by);
                  if (logged[0]++ == 0) org.thunderdog.challegram.Tgx101Diag.mark("reply: the message rides up over the keyboard (" + under + " px under the field), frame by frame");
                }
              }
              return true;
            }
          }
        }
        return true;
      }
    };
    observer.addOnPreDrawListener(tgx101KeepVisibleListener);
    messagesView.postDelayed(tgx101KeepVisibleEnd, 1000);
  }

  private void updateReplyBarVisibility (boolean animated) {
    if (replyBarView == null || (tgx101BarHeld && animated)) {
      return;
    }
    boolean shouldBeVisible = true;
    if (showingLinkPreview()) {
      replyBarView.showWebPage(findTargetContext(), findTargetContext().findSelectedUrlIndex());
    } else if (isEditingMessage()) {
      replyBarView.setEditingMessage(new MessageWithProperties(editContext.message, editContext.messageProperties), editContext.localPickedFile);
    } else if (pendingAttachment != null) {
      replyBarView.setPendingAttachment(pendingAttachmentPlaceholder(), pendingAttachment);
    } else if (tgx101Forward != null) {
      replyBarView.tgx101SetForward(tgx101Forward[0], tgx101ForwardTitle(), tgx101ForwardChip());
    } else if (tgx101Share != null) {
      replyBarView.tgx101SetForward(tgx101ShareMessage(), Lang.getString(R.string.Share), null);
    } else if (reply != null) {
      replyBarView.setReplyTo(reply.message, reply.quote);
    } else {
      shouldBeVisible = false;
    }
    final float toFactor = shouldBeVisible ? 1f : 0f;
    if (shouldBeVisible && !floatingLook && replyBarView.getAlpha() != 1f) replyBarView.setAlpha(1f); // hidden for a send, see tgx101SettleBarsForSend
    if (animated && replyBarVisible.getFloatValue() != toFactor) {
      setForceHw(true); // Resets back in onFactorChangeFinished
    }
    replyBarVisible.setValue(shouldBeVisible, animated);
  }

  @Override
  public void onDismissReplyBar (ReplyBarView view) {
    if (showingLinkPreview()) {
      closeLinkPreview();
    } else if (isEditingMessage()) {
      closeEdit(false);
    } else if (pendingAttachment != null) {
      setPendingAttachment(null);
    } else if (tgx101Forward != null) {
      tgx101SetPendingForward(null);
    } else if (tgx101Share != null) {
      tgx101SetPendingShare(null, null);
    } else {
      closeReply(true, true);
    }
  }

  // TGx101 (user 2026-12-16 «делай как в айфоне», iPhone screenshots): a chat tapped in the share list opens with the
  // forwarded messages over the field — a comment, «Send» and its hold (without sound, later) as any message; a tap on
  // the bar offers hiding the sender's name and captions

  private @Nullable TdApi.Message[] tgx101Forward;
  private boolean tgx101ForwardNoName, tgx101ForwardNoCaptions;

  public void tgx101SetPendingForward (@Nullable TdApi.Message[] messages) {
    tgx101SetPendingForward(messages, false, false, null);
  }

  /** (user 2026-12-16 «кнопка в чат»): from the share grid — its «no name» / «no captions» and the typed comment come along */
  public void tgx101SetPendingForward (@Nullable TdApi.Message[] messages, boolean noName, boolean noCaptions, @Nullable String comment) {
    tgx101Forward = messages != null && messages.length > 0 ? messages : null;
    if (tgx101Forward != null) tgx101Share = null; // the last thing shared here
    tgx101ForwardNoName = noName || noCaptions;
    tgx101ForwardNoCaptions = noCaptions;
    if (comment != null && !comment.trim().isEmpty() && inputView != null) {
      inputView.setInput(comment, true, true);
    }
    org.thunderdog.challegram.Tgx101Diag.mark("forward in the field: " + (tgx101Forward != null ? tgx101Forward.length + " message(s)" : "removed"));
    updateReplyBarVisibility(true);
    checkSendButton(true);
  }

  // (user 2026-12-24 «один раз нажал — открывается чат, и оно там цитатой»): a chat tapped in the share window opens with
  // whatever is shared over its field — a link, a text, a photo or a file, not only messages; it goes by «Send»

  public interface Tgx101PendingShare {
    /** what it is, in a line: the link, the file's name, «Photo» */
    @NonNull String preview ();
    /** @return what sends it with the comment typed under it */
    @NonNull ArrayList<TdApi.Function<?>> functions (long chatId, @Nullable TdApi.MessageTopic topicId, @Nullable TdApi.FormattedText comment, TdApi.MessageSendOptions options);
  }

  private @Nullable Tgx101PendingShare tgx101Share;

  public void tgx101SetPendingShare (@Nullable Tgx101PendingShare share, @Nullable String comment) {
    tgx101Share = share;
    if (share != null) tgx101Forward = null;
    if (comment != null && !comment.trim().isEmpty() && inputView != null) inputView.setInput(comment, true, true);
    org.thunderdog.challegram.Tgx101Diag.mark("share in the field: " + (share != null ? "set" : "removed"));
    updateReplyBarVisibility(true);
    checkSendButton(true);
  }

  private TdApi.Message tgx101ShareMessage () {
    TdApi.Message message = pendingAttachmentPlaceholder();
    message.content = new TdApi.MessageText(new TdApi.FormattedText(tgx101Share != null ? tgx101Share.preview() : "", new TdApi.TextEntity[0]), null, null);
    return message;
  }

  private void tgx101SendShare (TdApi.MessageSendOptions sendOptions, boolean applyMarkdown) {
    Tgx101PendingShare share = tgx101Share;
    if (share == null) return;
    TdApi.FormattedText comment = inputView != null && !inputView.isEmpty() ? inputView.getOutputText(applyMarkdown) : null;
    ArrayList<TdApi.Function<?>> functions = share.functions(getChatId(), getMessageTopicId(), Td.isEmpty(comment) ? null : comment, Td.newSendOptions(sendOptions, null, obtainSilentMode()));
    org.thunderdog.challegram.Tgx101Diag.mark("share in the field: sent, " + functions.size() + " request(s), comment " + !Td.isEmpty(comment));
    if (functions.isEmpty()) return; // nothing could be made of it: the bar and the words stay
    tdlib.runOnTdlibThread(() -> { // one after another, in their order
      for (TdApi.Function<?> function : functions) {
        tdlib.client().send(function, org.thunderdog.challegram.data.Tgx101SavedStore.savedAware(tdlib, function, tdlib.messageHandler()));
      }
    });
    tgx101Share = null;
    if (inputView != null) inputView.setInput("", false, true);
    updateReplyBarVisibility(true);
    checkSendButton(true);
  }

  private String tgx101ForwardTitle () {
    return tgx101Forward.length == 1 ? Lang.getString(R.string.Tgx101ForwardOne) : Lang.getString(R.string.Tgx101ForwardMany, tgx101Forward.length);
  }

  // (user 2026-12-16, variant 4): the mode stands after the title as a small pill — it reads as a switch to tap
  private String tgx101ForwardChip () {
    if (tgx101ForwardNoCaptions) return Lang.getString(R.string.Tgx101ForwardNoCaptions);
    if (tgx101ForwardNoName) return Lang.getString(R.string.Tgx101ForwardNoName);
    return Lang.getString(R.string.Tgx101ForwardWithNameShort);
  }

  /** TGx101 (user 2026-12-16 «делай как ты предложил»): the forward's settings — the message as it will look on top
   *  (the «Forwarded from» line comes and goes with the choice), the modes with icons, «Forward to another chat»,
   *  «Don't forward» in red. A choice shows in the preview first, then the sheet goes down and the bar changes after it */
  /** the open emoji panel's height, 0 without it */
  int tgx101EmojiPanelHeight () {
    return emojiShown && emojiLayout != null ? emojiLayout.getHeight() : 0;
  }

  private void tgx101ForwardOptions () {
    if (tgx101Forward == null) return;
    final TdApi.Message[] messages = tgx101Forward;
    boolean canDropCaptions = false;
    for (TdApi.Message m : messages) if (!Td.isText(m.content) && TD.canCopyText(m)) canDropCaptions = true;
    final boolean dropCaptions = canDropCaptions;
    final Runnable[] after = new Runnable[1];
    final Tgx101Sheet.Handle[] h = new Tgx101Sheet.Handle[1];
    final View[][] checks = new View[1][];
    final View[] fromLine = new View[2]; // the «Forwarded from» line, the caption
    org.thunderdog.challegram.Tgx101Diag.mark("forward in the field: the settings opened");
    // (user 2026-12-16 «окно не как в макете»): it stands right over the forward bar — the bar and the field stay seen
    final boolean keyboardUp = Tgx101MessageMenu.imeHeight(context()) > 0 && Settings.instance().useEdgeToEdge();
    final boolean atFinger = replyBarView != null && replyBarView.getHeight() > 0 && Settings.instance().tgx101MenuAtFinger() && (keyboardUp || emojiShown);
    float touchY = 0f, bottomY = 0f;
    if (atFinger) {
      int[] at = new int[2];
      replyBarView.getLocationOnScreen(at);
      touchY = at[1] + replyBarView.getHeight() / 2f;
      // (user 2026-12-24 «меню слишком низко… нижний край должен быть там, где начинается shift»): the menu's bottom stands
      // where the keyboard's third row of letters begins — a little over a half of its height — on any keyboard
      int panel = keyboardUp ? Tgx101MessageMenu.imeHeight(context()) : emojiLayout != null ? emojiLayout.getHeight() : 0;
      View panelView = keyboardUp || emojiLayout == null ? replyBarView.getRootView() : emojiLayout;
      panelView.getLocationOnScreen(at);
      bottomY = at[1] + panelView.getHeight() - panel * .47f;
      org.thunderdog.challegram.Tgx101Diag.mark("forward in the field: the menu at the finger, over the " + (keyboardUp ? "keyboard" : "emoji panel"));
    } else if (replyBarView != null && replyBarView.getHeight() > 0) {
      int[] at = new int[2];
      replyBarView.getLocationOnScreen(at);
      View root = replyBarView.getRootView();
      int nav = 0;
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M && root.getRootWindowInsets() != null) nav = root.getRootWindowInsets().getStableInsetBottom();
      Tgx101Sheet.tgx101NextLift = Math.max(0, root.getHeight() - nav - at[1]);
    }
    final Runnable gone = () -> {
      Runnable r = after[0];
      after[0] = null;
      if (r != null) r.run(); // after the sheet is down: the bar changes under no moving sheet
    };
    final me.vkryl.core.lambda.RunnableData<LinearLayout> fill = sheetBody -> {
      final View preview = tgx101ForwardPreview(messages, fromLine); // (mockup А): no title — the preview says what it is
      sheetBody.addView(preview);
      final LinearLayout body = Tgx101Sheet.card(context());
      sheetBody.addView(body, tgx101MenuCardParams(Screen.dp(6f)));
      final int[] mode = {tgx101ForwardNoCaptions ? 2 : tgx101ForwardNoName ? 1 : 0};
      final java.util.List<View> rows = new java.util.ArrayList<>();
      // (user 2026-12-16 «предпросмотр как в эталоне — сейчас показывается на мгновение и меню уходит»): a mode only
      // changes the preview, the sheet stays; the choice is taken when the sheet goes (back, a tap outside, a swipe)
      // (user 2026-12-17 «не вижу кнопки применить изменения», as the reference): a mode only shows itself in the preview;
      // «Apply changes» takes it, back or a tap outside leaves the forward as it was
      final int startMode = mode[0];
      final View[] apply = new View[1];
      me.vkryl.core.lambda.RunnableInt choose = chosen -> {
        if (mode[0] == chosen) return;
        mode[0] = chosen;
        for (int i = 0; i < checks[0].length; i++) tgx101MarkRow(checks[0][i], i == chosen);
        if (android.os.Build.VERSION.SDK_INT >= 19 && preview instanceof ViewGroup) {
          // the bubble grows and shrinks in place; the rows under it stay
          android.transition.ChangeBounds t = new android.transition.ChangeBounds();
          t.setDuration(200);
          t.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
          android.transition.TransitionManager.beginDelayedTransition((ViewGroup) preview, t);
        }
        tgx101ShowForwardMode(fromLine, chosen);
        if (apply[0] != null) tgx101MarkRow(apply[0], chosen != startMode);
      };
      rows.add(tgx101CompactRow(Tgx101Sheet.row(context(), R.drawable.baseline_person_24, 0, Lang.getString(R.string.Tgx101ForwardWithNameShort), null, true, v -> choose.runWithInt(0))));
      rows.get(0).setContentDescription(Lang.getString(R.string.Tgx101ForwardWithName));
      rows.add(tgx101CompactRow(Tgx101Sheet.row(context(), R.drawable.infanf_baseline_incognito_24, 0, Lang.getString(R.string.Tgx101ForwardNoName), null, true, v -> choose.runWithInt(1))));
      if (dropCaptions) {
        rows.add(tgx101CompactRow(Tgx101Sheet.row(context(), R.drawable.baseline_eye_off_24, 0, Lang.getString(R.string.Tgx101ForwardNoCaptions), null, true, v -> choose.runWithInt(2))));
      }
      checks[0] = new View[rows.size()];
      for (int i = 0; i < rows.size(); i++) {
        View row = rows.get(i);
        if (row instanceof ViewGroup) {
          ViewGroup g = (ViewGroup) row;
          g.getChildAt(g.getChildCount() - 1).setVisibility(View.GONE); // (mockup А) no tick: the chosen row is blue
        }
        checks[0][i] = row;
        tgx101MarkRow(row, i == mode[0]);
        if (i > 0) tgx101AddDivider(body);
        body.addView(row);
      }
      // (user 2026-12-19 «нужно отделить подтвердить, другой чат и отмена от верхних кнопок»): the actions in a card of
      // their own under the modes
      final LinearLayout actions = Tgx101Sheet.card(context());
      sheetBody.addView(actions, tgx101MenuCardParams(Screen.dp(6f)));
      apply[0] = tgx101CompactRow(Tgx101Sheet.row(context(), R.drawable.baseline_check_circle_24, 0, Lang.getString(R.string.Tgx101ForwardApply), null, false, v -> {
        final int chosen = mode[0];
        if (chosen != startMode) {
          after[0] = () -> {
            tgx101ForwardNoName = chosen != 0;
            tgx101ForwardNoCaptions = chosen == 2;
            org.thunderdog.challegram.Tgx101Diag.mark("forward in the field: mode " + (chosen == 0 ? "with the name" : chosen == 1 ? "no name" : "no captions"));
            updateReplyBarVisibility(true);
          };
        }
        h[0].dismiss();
      }));
      tgx101MarkRow(apply[0], false);
      actions.addView(apply[0]);
      tgx101AddDivider(actions);
      // (user 2026-12-24 «всё исправил, нажал — и сообщение сразу ушло, а так „Применить“ и потом ещё „Отправить“»): it goes
      // at once in the mode chosen here, the same way as by the send button
      actions.addView(tgx101CompactRow(Tgx101Sheet.row(context(), Settings.instance().tgx101MenuOutlinedIcons() ? R.drawable.tgx101_ph_send_24 : R.drawable.baseline_send_24, 0, Lang.getString(R.string.Send), null, false, v -> {
        final int chosen = mode[0];
        after[0] = () -> {
          if (tgx101Forward != messages || sendButton == null) return;
          tgx101ForwardNoName = chosen != 0;
          tgx101ForwardNoCaptions = chosen == 2;
          org.thunderdog.challegram.Tgx101Diag.mark("forward in the field: sent from the menu, mode " + chosen);
          sendButton.performClick();
        };
        h[0].dismiss();
      })));
      tgx101AddDivider(actions);
      actions.addView(tgx101CompactRow(Tgx101Sheet.row(context(), R.drawable.baseline_forward_24, 0, Lang.getString(R.string.Tgx101ForwardElsewhere), null, false, v -> {
        after[0] = () -> {
          org.thunderdog.challegram.Tgx101Diag.mark("forward in the field: to another chat");
          tgx101SetPendingForward(null);
          shareMessages(messages, false);
        };
        h[0].dismiss();
      })));
      View cancel = tgx101CompactRow(Tgx101Sheet.row(context(), R.drawable.baseline_close_24, 0, Lang.getString(R.string.Tgx101ForwardCancel), null, false, v -> {
        after[0] = () -> tgx101SetPendingForward(null);
        h[0].dismiss();
      }));
      tgx101PaintRed(cancel);
      tgx101AddDivider(actions);
      actions.addView(cancel);
      tgx101FitMenuCards(body, actions);
    };
    if (atFinger) {
      h[0] = Tgx101Sheet.showAtFinger(this, touchY, bottomY, keyboardUp, gone, fill);
      return;
    }
    Tgx101Sheet.tgx101NextBare = true; // (user 2026-12-19 mockup): the bubble alone on the chat, the rows in a card under it
    h[0] = Tgx101Sheet.show(this, gone, fill);
    // (user 2026-12-19 «пузырь плохо выглядит»): over the bare chat the bubble ran into its messages — the chat dims under
    // this menu as under the message menu, the bubble stands out
    h[0].popup.tgx101SetKeepsDim();
  }

  /** the preview follows the mode: the «Forwarded from» line and the caption fold away and come back, the bubble
   *  resizing with them */
  private static void tgx101ShowForwardMode (View[] lines, int mode) {
    View from = lines[0], caption = lines[1];
    if (from != null) from.setVisibility(mode == 0 ? View.VISIBLE : View.GONE);
    if (caption != null) caption.setVisibility(mode == 2 ? View.GONE : View.VISIBLE);
  }

  /** (user 2026-12-19 «само меню громоздкое» → «окно меньше не стало… сделай его компактным»): the forward menu's rows as
   *  a context menu's — lower, smaller words and icons */
  private static View tgx101CompactRow (View row) {
    // (user 2026-12-24 «меню очень маленькое, несоизмеримо нашему шрифту… должен меняться в соответствии со шрифтом»)
    row.setMinimumHeight(Settings.tgx101MenuRow(40f));
    row.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
    if (row instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) row;
      for (int i = 0; i < g.getChildCount(); i++) {
        View v = g.getChildAt(i);
        if (v instanceof android.widget.TextView) {
          Settings.tgx101StyleRow((android.widget.TextView) v, 15f);
        } else if (v instanceof ImageView && v.getLayoutParams() instanceof LinearLayout.LayoutParams) {
          LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) v.getLayoutParams();
          p.width = p.height = Math.round(Screen.dp(20f) * Math.max(1f, Settings.tgx101UiScale()));
          p.rightMargin = Screen.dp(12f);
        }
      }
    }
    return row;
  }

  /** (user 2026-12-24 «зачем такое широкое меню? надо узеньким, как наше всплывающее»): as wide as the longest of its
   *  words needs, both cards the same */
  private static void tgx101FitMenuCards (LinearLayout... cards) {
    int widest = Screen.dp(156f);
    for (LinearLayout card : cards) {
      for (int i = 0; i < card.getChildCount(); i++) {
        if (!(card.getChildAt(i) instanceof ViewGroup)) continue;
        ViewGroup row = (ViewGroup) card.getChildAt(i);
        int need = row.getPaddingLeft() + row.getPaddingRight() + Screen.dp(6f);
        for (int j = 0; j < row.getChildCount(); j++) {
          View v = row.getChildAt(j);
          if (v.getVisibility() == View.GONE) continue;
          if (v instanceof android.widget.TextView) {
            android.widget.TextView text = (android.widget.TextView) v;
            need += (int) Math.ceil(text.getPaint().measureText(text.getText().toString()));
          } else if (v.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams p = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            need += p.width + p.leftMargin + p.rightMargin;
          }
        }
        widest = Math.max(widest, need);
      }
    }
    widest = Math.min(widest, Screen.currentWidth() - Screen.dp(24f));
    for (LinearLayout card : cards) card.getLayoutParams().width = widest;
  }

  /** a card of the forward menu: narrow, under the bubble, on the side of the hand chosen for the menus */
  private static LinearLayout.LayoutParams tgx101MenuCardParams (int top) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Math.min(Screen.currentWidth() - Screen.dp(24f), Math.round(Screen.dp(248f) * Math.max(1f, Settings.tgx101UiScale()))), ViewGroup.LayoutParams.WRAP_CONTENT);
    p.gravity = Settings.instance().isTgx101MessageMenuLeftHand() ? Gravity.LEFT : Gravity.RIGHT;
    p.topMargin = top;
    p.leftMargin = p.rightMargin = Screen.dp(4f);
    return p;
  }

  private void tgx101AddDivider (LinearLayout body) {
    View divider = new View(context());
    divider.setBackgroundColor(Theme.separatorColor());
    body.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Screen.dp(.5f))));
  }

  /** the chosen mode: its icon and words in the accent, the others as usual */
  private static void tgx101MarkRow (View row, boolean on) {
    if (!(row instanceof ViewGroup)) return;
    ViewGroup g = (ViewGroup) row;
    for (int i = 0; i < g.getChildCount(); i++) {
      View v = g.getChildAt(i);
      if (v instanceof android.widget.TextView) {
        ((android.widget.TextView) v).setTextColor(on ? Theme.getColor(ColorId.textLink) : Theme.textAccentColor());
      } else if (v instanceof ImageView && v.getVisibility() == View.VISIBLE) {
        ((ImageView) v).setColorFilter(Theme.getColor(on ? ColorId.iconActive : ColorId.icon));
      }
    }
  }

  private static void tgx101PaintRed (View v) {
    if (v instanceof android.widget.TextView) {
      ((android.widget.TextView) v).setTextColor(Theme.getColor(ColorId.textNegative));
    } else if (v instanceof ImageView) {
      ((ImageView) v).setColorFilter(Theme.getColor(ColorId.iconNegative));
    } else if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) tgx101PaintRed(g.getChildAt(i));
    }
  }

  /** the first message as the receiver will see it: our own outgoing bubble — «Forwarded from», the sender's picture
   *  and name, the text in the chat's font size, the time and ticks in its corner — standing alone over the chat */
  /** (user's video 2026-12-19 «Фотог / Пере / носы»): a wrap-content vertical LinearLayout leaves its match-parent
   *  children out of its width — the bubble took the width of the time alone. Its lines wrap their own words */
  private static LinearLayout.LayoutParams tgx101Wrap () {
    return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
  }

  private View tgx101ForwardPreview (TdApi.Message[] messages, View[] fromLineOut) {
    TdApi.Message first = messages[0];
    // (user 2026-12-19 «зачем там огромное пустое место и маленький пузырь? только маленький пузырь»): no card under it —
    // the bubble alone, on the chat itself, as wide as its words
    // (user 2026-12-17 «вид сообщения не как наш пузырь — должен быть такой же»): the chat's bubble — its colour and
    // corners, the forward header as TGMessage draws it, the chat's font size
    LinearLayout bubble = new LinearLayout(context());
    bubble.setOrientation(LinearLayout.VERTICAL);
    bubble.setPadding(Screen.dp(11f), Screen.dp(7f), Screen.dp(9f), Screen.dp(5f));
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setColor(Theme.getColor(ColorId.bubbleOut_background));
    bg.setCornerRadius(Screen.dp(Theme.getBubbleDefaultRadius()));
    bubble.setBackground(bg);

    TdApi.MessageSender origin = first.senderId;
    String originName = null;
    if (first.forwardInfo != null) {
      TdApi.MessageOrigin o = first.forwardInfo.origin;
      if (o instanceof TdApi.MessageOriginUser) origin = new TdApi.MessageSenderUser(((TdApi.MessageOriginUser) o).senderUserId);
      else if (o instanceof TdApi.MessageOriginChat) origin = new TdApi.MessageSenderChat(((TdApi.MessageOriginChat) o).senderChatId);
      else if (o instanceof TdApi.MessageOriginChannel) origin = new TdApi.MessageSenderChat(((TdApi.MessageOriginChannel) o).chatId);
      else if (o instanceof TdApi.MessageOriginHiddenUser) { origin = null; originName = ((TdApi.MessageOriginHiddenUser) o).senderName; }
    }
    if (originName == null) originName = tdlib.senderName(origin, false);

    LinearLayout head = new LinearLayout(context());
    head.setOrientation(LinearLayout.VERTICAL);
    android.widget.TextView label = new android.widget.TextView(context());
    label.setText(Lang.getString(R.string.Tgx101ForwardedFrom));
    label.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
    label.setTextColor(Theme.getColor(ColorId.bubbleOut_messageAuthor));
    Settings.tgx101MenuText(label, 15f);
    label.setSingleLine(true);
    head.addView(label, tgx101Wrap());
    LinearLayout who = new LinearLayout(context());
    who.setOrientation(LinearLayout.HORIZONTAL);
    who.setGravity(Gravity.CENTER_VERTICAL);
    if (origin != null) {
      org.thunderdog.challegram.widget.AvatarView avatar = new org.thunderdog.challegram.widget.AvatarView(context());
      avatar.setMessageSender(tdlib, origin);
      LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(Screen.dp(20f), Screen.dp(20f));
      ap.rightMargin = Screen.dp(5f);
      who.addView(avatar, ap);
    }
    android.widget.TextView name = new android.widget.TextView(context());
    name.setText(originName);
    name.setTextColor(Theme.getColor(ColorId.bubbleOut_messageAuthor));
    Settings.tgx101MenuText(name, 15f);
    name.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    name.setSingleLine(true);
    name.setEllipsize(android.text.TextUtils.TruncateAt.END);
    who.addView(name);
    LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    wp.topMargin = Screen.dp(1f);
    head.addView(who, wp);
    LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    hp.bottomMargin = Screen.dp(4f);
    bubble.addView(head, hp);
    fromLineOut[0] = head;

    String text = TD.getTextFromMessage(first);
    org.thunderdog.challegram.data.ContentPreview cp = !Td.isText(first.content) ? org.thunderdog.challegram.data.ContentPreview.getChatListPreview(tdlib, first.chatId, first, false) : null;
    if (cp != null && cp.placeholderText != 0) {
      // a media message: its kind on top, the caption under it is what «without captions» drops
      android.widget.TextView kind = new android.widget.TextView(context());
      kind.setText(Lang.getString(cp.placeholderText));
      kind.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
      kind.setTextColor(Theme.getColor(ColorId.bubbleOut_textLink));
      kind.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, Settings.instance().getChatFontSize());
      bubble.addView(kind, tgx101Wrap());
    }
    if (StringUtils.isEmpty(text) && (cp == null || cp.placeholderText == 0)) text = Lang.getString(R.string.Tgx101ForwardOne);
    android.widget.TextView body = null;
    if (!StringUtils.isEmpty(text)) {
      body = new org.thunderdog.challegram.widget.EmojiTextView(context());
      body.setText(text);
      body.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
      body.setTextColor(Theme.getColor(ColorId.bubbleOut_text));
      body.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, Settings.instance().getChatFontSize());
      body.setMaxLines(3);
      body.setEllipsize(android.text.TextUtils.TruncateAt.END);
      bubble.addView(body, tgx101Wrap());
      if (cp != null && cp.placeholderText != 0) fromLineOut[1] = body;
    }
    if (messages.length > 1) {
      android.widget.TextView more = new android.widget.TextView(context());
      more.setText(Lang.getString(R.string.Tgx101ForwardMore, messages.length - 1));
      more.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
      more.setTextColor(Theme.getColor(ColorId.bubbleOut_textLink));
      Settings.tgx101MenuText(more, 14f);
      bubble.addView(more, tgx101Wrap());
    }
    // the time and the ticks in the bubble's corner, as in the chat
    LinearLayout meta = new LinearLayout(context());
    meta.setOrientation(LinearLayout.HORIZONTAL);
    meta.setGravity(Gravity.CENTER_VERTICAL);
    android.widget.TextView time = new android.widget.TextView(context());
    time.setText(Lang.time(System.currentTimeMillis() / 1000L, java.util.concurrent.TimeUnit.SECONDS));
    time.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
    time.setTextColor(Theme.getColor(ColorId.bubbleOut_time));
    time.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12f);
    meta.addView(time);
    ImageView ticks = new ImageView(context());
    ticks.setImageResource(R.drawable.deproko_baseline_check_double_24);
    ticks.setColorFilter(Theme.getColor(ColorId.bubbleOut_ticks));
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(Screen.dp(16f), Screen.dp(16f));
    tp.leftMargin = Screen.dp(2f);
    meta.addView(ticks, tp);
    LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    mp.gravity = Gravity.RIGHT;
    mp.topMargin = -Screen.dp(2f);
    bubble.addView(meta, mp);

    tgx101ShowForwardMode(fromLineOut, tgx101ForwardNoCaptions ? 2 : tgx101ForwardNoName ? 1 : 0);
    FrameLayoutFix.LayoutParams bp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, (Settings.instance().isTgx101MessageMenuLeftHand() ? Gravity.LEFT : Gravity.RIGHT) | Gravity.BOTTOM);
    if (Settings.instance().isTgx101MessageMenuLeftHand()) bp.rightMargin = Screen.dp(56f); // over its menu
    else bp.leftMargin = Screen.dp(56f); // an outgoing bubble keeps the chat's room on its left
    bubble.setClickable(true); // a part of the menu: a tap on it doesn't close
    FrameLayoutFix outer = new FrameLayoutFix(context());
    outer.setPadding(Screen.dp(4f), 0, Screen.dp(4f), 0);
    outer.addView(bubble, bp);
    return outer;
  }

  private void tgx101SendForward (TdApi.MessageSendOptions sendOptions, boolean applyMarkdown) {
    TdApi.Message[] messages = tgx101Forward;
    if (messages == null) return;
    boolean hasText = inputView != null && !inputView.isEmpty();
    tgx101Forward = null; // the comment goes as a plain message first, as the iPhone app does
    if (hasText) sendText(applyMarkdown, sendOptions);
    ArrayList<TdApi.Function<?>> functions = new ArrayList<>();
    TdApi.MessageSendOptions options = Td.newSendOptions(sendOptions, null, obtainSilentMode());
    if (TD.forwardMessages(getChatId(), getMessageTopicId(), messages, tgx101ForwardNoName, tgx101ForwardNoCaptions, options, functions)) {
      for (TdApi.Function<?> function : functions) tdlib.client().send(function, tdlib.messageHandler());
      org.thunderdog.challegram.Tgx101Diag.mark("forward in the field: sent " + messages.length + " (comment " + hasText + ", no name " + tgx101ForwardNoName + ", no captions " + tgx101ForwardNoCaptions + ")");
    }
    tgx101ForwardNoName = false;
    tgx101ForwardNoCaptions = false;
    updateReplyBarVisibility(true);
    checkSendButton(true);
  }

  private MediaToReplacePickerManager mediaPickerManager;

  @Override
  public void onMessageMediaReplaceRequested (ReplyBarView view, TdApi.Message message) {
    if (!isEditingMessage() && pendingAttachment != null) {
      openPendingAttachmentPicker();
      return;
    }
    if (mediaPickerManager == null) {
      mediaPickerManager = new MediaToReplacePickerManager(this);
    }
    mediaPickerManager.openMediaView(this::setMessageMediaEdited, getChatId(), null, false, this, message);
  }

  @Override
  public void onMessageMediaEditRequested (ReplyBarView view, TdApi.Message message) {
    if (editContext != null && editContext.localPickedFile != null && editContext.localPickedFile.imageGalleryFile != null) {
      onMessageMediaEditRequestedImpl(editContext.localPickedFile.imageGalleryFile);
    } else {
      U.toGalleryFile(message, this::onMessageMediaEditRequestedImpl);
    }
  }

  private void onMessageMediaEditRequestedImpl (ImageGalleryFile imageGalleryFile) {
    if (imageGalleryFile == null || isDestroyed()) {
      return;
    }
    if (inputView != null) {
      imageGalleryFile.setCaption(inputView.getOutputText(false));
    }

    final MediaStack stack = new MediaStack(context, tdlib);
    stack.set(new MediaItem(context, tdlib, imageGalleryFile));

    MediaViewController controller = new MediaViewController(context, tdlib);
    controller.setArguments(
      MediaViewController.Args.fromGallery(this, null, new MediaSelectDelegate() {
            @Override
            public boolean isMediaItemSelected (int index, MediaItem item) {
              return false;
            }

            @Override
            public void setMediaItemSelected (int index, MediaItem item, boolean isSelected) {

            }

            @Override
            public int getSelectedMediaCount () {
              return 0;
            }

            @Override
            public long getOutputChatId () {
              return MessagesController.this.getOutputChatId();
            }

            @Override
            public boolean canDisableMarkdown () {
              return false;
            }

            @Override
            public ArrayList<ImageFile> getSelectedMediaItems (boolean copy) {
              return null;
            }
          },
          new MediaSpoilerSendDelegate() {
            @Override
            public boolean sendSelectedItems (View view, ArrayList<ImageFile> images, TdApi.MessageSendOptions options, boolean disableMarkdown, boolean asFiles, boolean showCationAboveMedia, boolean hasSpoiler) {
              if (isDestroyed()) {
                return false;
              }
              // FIXME: hasSpoiler, showCationAboveMedia
              setMessageMediaEdited(new MediaToReplacePickerManager.LocalPickedFile(imageGalleryFile));
              return true;
            }
          },
          stack, areScheduledOnly())
        .setFlag(MediaViewController.Args.FLAG_DISALLOW_MULTI_SELECTION_MEDIA)
        .setFlag(MediaViewController.Args.FLAG_DISALLOW_SET_DESTRUCTION_TIMER)
        .setFlag(MediaViewController.Args.FLAG_DISALLOW_SEND_BUTTON_HAPTIC_MENU)
        .setSendButtonIcon(R.drawable.baseline_check_circle_24)
        .setReceiverChatId(getChatId()));
    controller.open();
  }

  private void setMessageMediaEdited (MediaToReplacePickerManager.LocalPickedFile file) {
    editContext.localPickedFile = file;
    if (inputView != null && file.imageGalleryFile != null) {
      TdApi.FormattedText formattedText = file.imageGalleryFile.getCaption(true, false);
      if (!Td.isEmpty(formattedText)) {
        CharSequence text = TD.toCharSequence(formattedText);
        inputView.setText(text);
        inputView.setSelection(text.length());
      }
    }

    updateReplyBarVisibility(true);
  }

  // Pending attachment: a single file picked from the "Attach" menu item stays above the
  // message field (like a reply) until Send, so text can still be typed as its caption.
  // Tapping it offers to pick another file instead.

  private @Nullable MediaToReplacePickerManager.LocalPickedFile pendingAttachment;

  private void openPendingAttachmentPicker () {
    if (mediaPickerManager == null) {
      mediaPickerManager = new MediaToReplacePickerManager(this);
    }
    int rightsFlags = (1 << RightId.SEND_PHOTOS) | (1 << RightId.SEND_VIDEOS) | (1 << RightId.SEND_DOCS) | (1 << RightId.SEND_AUDIO) | (1 << RightId.SEND_OTHER_MESSAGES);
    mediaPickerManager.openMediaView(this::setPendingAttachment, getChatId(), null, false, this, rightsFlags, false);
  }

  private void setPendingAttachment (@Nullable MediaToReplacePickerManager.LocalPickedFile file) {
    if (file != null && file.imageGalleryFile != null) {
      // A caption typed in the media preview goes to the message field, where it can be edited.
      TdApi.FormattedText caption = file.imageGalleryFile.getCaption(true, false);
      file.imageGalleryFile.setCaption(null);
      if (!Td.isEmpty(caption) && inputView != null && inputView.isEmpty()) {
        CharSequence text = TD.toCharSequence(caption);
        inputView.setText(text);
        inputView.setSelection(text.length());
      }
    }
    this.pendingAttachment = file;
    updateReplyBarVisibility(true);
    checkSendButton(true);
  }

  private TdApi.Message pendingAttachmentPlaceholder () {
    TdApi.Message message = new TdApi.Message();
    message.chatId = getChatId();
    message.senderId = new TdApi.MessageSenderUser(tdlib.myUserId());
    message.canBeSaved = true; // (emulator 2026-12-24): taken for a protected one, it forbade screenshots here and in the chats opened after
    message.content = new TdApi.MessageText(new TdApi.FormattedText("", new TdApi.TextEntity[0]), null, null);
    return message;
  }

  private void sendPendingAttachment (TdApi.MessageSendOptions sendOptions, boolean applyMarkdown) {
    MediaToReplacePickerManager.LocalPickedFile file = pendingAttachment;
    if (file == null) {
      return;
    }
    TdApi.FormattedText caption = inputView != null ? inputView.getOutputText(false) : null;
    boolean sent;
    if (file.imageGalleryFile != null) {
      file.imageGalleryFile.setCaption(caption);
      sent = sendPhotosAndVideosCompressed(new ImageGalleryFile[] {file.imageGalleryFile}, false, sendOptions, !applyMarkdown, false, false, false);
    } else if (file.inlineResult != null && file.inlineResult.getType() == InlineResult.TYPE_AUDIO) {
      TdApi.FormattedText audioCaption = inputView != null ? inputView.getOutputText(applyMarkdown) : null;
      List<MediaBottomFilesController.MusicEntry> music = java.util.Collections.singletonList((MediaBottomFilesController.MusicEntry) ((InlineResultCommon) file.inlineResult).getTag());
      List<TdApi.Function<?>> functions = getSendMusicFunctions(sendButton, music, false, true, audioCaption, sendOptions);
      sent = functions != null && !functions.isEmpty();
      if (sent) {
        for (TdApi.Function<?> function : functions) {
          tdlib.client().send(function, tdlib.messageHandler());
        }
      }
    } else if (file.inlineResult != null) {
      TdApi.FormattedText fileCaption = inputView != null ? inputView.getOutputText(applyMarkdown) : null;
      sendFiles(sendButton, java.util.Collections.singletonList(file.inlineResult.getId()), null, false, obtainReplyTo(), Td.isEmpty(fileCaption) ? null : fileCaption, sendOptions, null, functions -> {
        if (functions == null) return;
        for (TdApi.Function<?> function : functions) {
          tdlib.client().send(function, tdlib.messageHandler());
        }
      });
      sent = true;
    } else {
      sent = false;
    }
    if (sent) {
      tgx101HoldBarForSend();
      pendingAttachment = null;
      if (inputView != null) {
        inputView.setInput("", false, true);
      }
      updateReplyBarVisibility(true);
      checkSendButton(true);
    }
  }

  private TooltipOverlayView.TooltipInfo anotherChatHint;

  @Override
  public void onMessageHighlightRequested (ReplyBarView view, TdApi.Message message, @Nullable TdApi.InputTextQuote quote) {
    if (!isEditingMessage() && pendingAttachment == null && tgx101Forward != null) {
      tgx101ForwardOptions();
      return;
    }
    if (!isEditingMessage() && pendingAttachment == null && tgx101Share != null) return; // nothing to choose or to go to
    if (!isEditingMessage() && pendingAttachment != null) {
      // Tapping the attached file offers to replace it.
      openPendingAttachmentPicker();
      return;
    }
    if (message.chatId == getChatId()) {
      highlightMessage(new MessageId(message.chatId, message.id));
    } else {
      if (anotherChatHint != null && anotherChatHint.isVisible()) {
        tdlib.ui().openMessage(this, message.chatId, new MessageId(message.chatId, message.id), new TdlibUi.UrlOpenParameters().controller(this));
        return;
      }
      anotherChatHint = context()
        .tooltipManager()
        .builder(view)
        .show(this, tdlib, R.drawable.baseline_info_24, Lang.getString(R.string.AnotherChatReplyHint))
        .hideDelayed();
    }
  }

  private void forceDraftReply (final TdApi.InputMessageReplyTo replyTo) {
    final long currentChatId = chat.id;
    final long replyToChatId, replyToMessageId;
    final TdApi.InputTextQuote replyToQuote;
    final int replyToChecklistTaskId;
    final String replyToPollOptionId;
    switch (replyTo.getConstructor()) {
      case TdApi.InputMessageReplyToMessage.CONSTRUCTOR: {
        TdApi.InputMessageReplyToMessage replyToMessage = (TdApi.InputMessageReplyToMessage) replyTo;
        replyToChatId = currentChatId;
        replyToMessageId = replyToMessage.messageId;
        replyToQuote = replyToMessage.quote;
        replyToChecklistTaskId = replyToMessage.checklistTaskId;
        replyToPollOptionId = replyToMessage.pollOptionId;
        break;
      }
      case TdApi.InputMessageReplyToExternalMessage.CONSTRUCTOR: {
        TdApi.InputMessageReplyToExternalMessage replyToExternalMessage = (TdApi.InputMessageReplyToExternalMessage) replyTo;
        replyToChatId = replyToExternalMessage.chatId;
        replyToMessageId = replyToExternalMessage.messageId;
        replyToQuote = replyToExternalMessage.quote;
        replyToChecklistTaskId = replyToExternalMessage.checklistTaskId;
        replyToPollOptionId = replyToExternalMessage.pollOptionId;
        break;
      }
      case TdApi.InputMessageReplyToStory.CONSTRUCTOR: // Unreachable.
      case TdApi.InputMessageReplyToEphemeralMessage.CONSTRUCTOR: // Unreachable
        return;
      default:
        Td.assertInputMessageReplyTo_a271ad89();
        throw Td.unsupported(replyTo);
    }
    if (replyToChatId == currentChatId) {
      TGMessage foundMessage = manager.getAdapter().findMessageById(replyToMessageId);
      if (foundMessage != null) {
        foundMessage.getMessageWithProperties(msg -> runOnUiThreadOptional(() -> {
          forceReply(msg, replyToQuote, replyToChecklistTaskId, replyToPollOptionId);
        }));
        return;
      }
    }
    tdlib.send(new TdApi.GetMessage(replyToChatId, replyToMessageId), (foundReplyMessage, error) -> {
      if (foundReplyMessage != null) {
        runOnUiThreadOptional(() -> {
          if (chat != null && chat.id == currentChatId) {
            TdApi.DraftMessage draftMessage = getDraftMessage();
            TdApi.InputMessageReplyTo currentReplyTo = draftMessage != null ? draftMessage.replyTo : null;
            if (Td.equalsTo(replyTo, currentReplyTo)) {
              tdlib.getMessageProperties(foundReplyMessage, properties -> runOnUiThreadOptional(() -> {
                if (properties != null) {
                  forceReply(
                    new MessageWithProperties(foundReplyMessage, properties),
                    replyToQuote,
                    replyToChecklistTaskId,
                    replyToPollOptionId
                  );
                }
              }));
            }
          }
        });
      }
    });
  }

  public void forceReply (MessageWithProperties message, @Nullable TdApi.InputTextQuote quote, int checklistTaskId, String pollOptionId) {
    if (message == null || chat == null || inPreviewMode || isInForceTouchMode()) {
      clearReply();
      return;
    }

    setReplyInfo(new ReplyInfo(tdlib, message, quote, checklistTaskId, pollOptionId), false);
  }

  private void setReplyInfo (ReplyInfo replyInfo, boolean animated) {
    boolean replyRequired = this.isReplyRequired();
    this.reply = replyInfo;
    updateReplyBarVisibility(animated);
    if (this.isReplyRequired() != replyRequired) {
      updateBottomBar(true);
    }
  }

  private void clearReply () {
    pendingAttachment = null;
    draftContext.reset();
    setReplyInfo(null, false);
    updateReplyBarVisibility(false);
  }

  // TGx101 (user video 2026-10-26 10:21 «при отправке файлом чат подпрыгивает»): the reply / attachment bar started sliding
  // away at the tap, the new message came 20–30 ms later — by then the chat had dropped with the bar, then the message's
  // glide raised it. Now the bar stays until the message is there and goes within its one glide (or after 600 ms)
  private boolean tgx101BarHeld;
  private final Runnable tgx101ReleaseBar = () -> {
    if (tgx101BarHeld) {
      tgx101BarHeld = false;
      updateReplyBarVisibility(true);
    }
  };

  // (user 2026-12-02 21:04 «ответил на сообщение и цитата ушла с задержкой», journal: sent far up the history at 21:04:38.82, the bar
  // went at 21:04:39.44): there the new message came in before the bar was held — the «let go» found nothing held, the hold that
  // followed waited the whole 600 ms. A «let go» just before the hold means the message is already in: no hold
  private long tgx101BarReleasedAt;

  private void tgx101HoldBarForSend () {
    if (replyBarView == null || replyBarVisible.getFloatValue() == 0f) return;
    if (android.os.SystemClock.uptimeMillis() - tgx101BarReleasedAt < 250) return;
    tgx101BarHeld = true;
    UI.cancel(tgx101ReleaseBar);
    UI.post(tgx101ReleaseBar, 600);
  }

  /** sent far up the history (the chat reloads at its end): a held bar slides away now, without waiting the 600 ms */
  public void tgx101ReleaseBarForSend () {
    tgx101BarReleasedAt = android.os.SystemClock.uptimeMillis();
    UI.cancel(tgx101ReleaseBar);
    tgx101ReleaseBar.run();
  }

  /** The sent message is in the list: a held bar goes at once, the new message's glide covers its height */
  public void tgx101SettleBarsForSend () {
    // attached files: they were taken off only once the server confirmed the send — after the new message's glide had begun
    if (isSendingText && attachedFiles != null && attachedFiles.getVisibleFactor() > 0f) {
      attachedFiles.setHidden(true, false);
      updateReplyView();
    }
    if (!tgx101BarHeld) return;
    tgx101BarHeld = false;
    UI.cancel(tgx101ReleaseBar);
    // (user 2026-11-18 «после отправки ответом белое поле цитаты исчезает слишком заметно, как белое бельмо», frame by
    // frame on a light theme): the bar was emptied at once but stood one more frame where it was — a blank white strip.
    // It goes out of sight in this same frame; it comes back whole with the next reply
    if (replyBarView != null && !floatingLook) replyBarView.setAlpha(0f);
    updateReplyBarVisibility(false);
    setForceHw(false);
    if (replyBarView != null && !replyBarVisible.getValue()) replyBarView.reset();
    updateReplyView();
    syncFloatingReplyBar();
  }

  public void closeReply (final boolean byUser, boolean animated) {
    tdlib.uiExecute(() -> {
      if (reply != null) {
        setReplyInfo(null, animated);
        if (byUser) {
          inputView.setTextChangedSinceChatOpened(true);
          saveDraft();
        }
      }
    });
  }

  private boolean forceHw;
  private int originalLayerType1, originalLayerType2, originalLayerType3;

  private void setForceHw (boolean forceHw) {
    if (!Views.HARDWARE_LAYER_ENABLED)
      return;
    if (this.forceHw != forceHw) {
      this.forceHw = forceHw;
      if (forceHw) {
        originalLayerType1 = messagesView.getLayerType();
        if (originalLayerType1 != View.LAYER_TYPE_HARDWARE) {
          Views.setLayerType(messagesView, View.LAYER_TYPE_HARDWARE);
        }
        if (replyBarView != null) {
          originalLayerType2 = replyBarView.getLayerType();
          if (originalLayerType2 != View.LAYER_TYPE_HARDWARE) {
            Views.setLayerType(replyBarView, View.LAYER_TYPE_HARDWARE);
          }
        }
        originalLayerType3 = bottomShadowView.getLayerType();
        if (originalLayerType3 != View.LAYER_TYPE_HARDWARE) {
          Views.setLayerType(bottomShadowView, View.LAYER_TYPE_HARDWARE);
        }
      } else {
        if (originalLayerType1 != View.LAYER_TYPE_HARDWARE) {
          Views.setLayerType(messagesView, originalLayerType1);
        }
        if (originalLayerType2 != View.LAYER_TYPE_HARDWARE) {
          Views.setLayerType(replyBarView, originalLayerType2);
        }
        if (originalLayerType3 != View.LAYER_TYPE_HARDWARE) {
          Views.setLayerType(bottomShadowView, originalLayerType3);
        }
      }
    }
  }

  private static final boolean ANIMATE_REPLY_BAR = false;

  private final BoolAnimator replyBarVisible = new BoolAnimator(0, new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      if (ANIMATE_REPLY_BAR && replyBarView != null) {
        replyBarView.setAnimationsDisabled(factor == 0f);
      }
      updateReplyView();
    }

    @Override
    public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
      if (finalFactor == 1f || finalFactor == 0f) {
        setForceHw(false);
      }
      if (finalFactor == 0f) {
        replyBarView.reset();
      }
    }
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 200L);

  /** how much of the reply bar stands over the field now: the voice's card and its pause button stand above it */
  public int tgx101ReplyBarShown () {
    return Math.round(getReplyOffset());
  }

  private float getReplyOffset () {
    if (replyBarView == null) {
      return 0;
    }
    return replyBarVisible.getFloatValue() * (1f - getSearchTransformFactor()) * (float) (replyBarView.getLayoutParams().height);
  }

  private float getButtonsOffset () {
    return getReplyOffset() + getAttachedFilesOffset() + getSearchControlsOffset() + getKeyboardOffset() + (bottomWrap.getVisibility() == View.VISIBLE ? 0 : extraBottomInsetWithoutIme)
      + (tgx101MuteBarPinned() ? Screen.dp(48f) * bottomBarVisible.getFloatValue() : 0); // the «down» button stands over the pinned bar
  }

  /** The «Mute» bar of a channel stays at the bottom instead of turning into a bell (4PDA 2026-10-31 #358) */
  private boolean tgx101MuteBarPinned () {
    return bottomButtonAction == BOTTOM_ACTION_TOGGLE_MUTE && !Settings.instance().tgx101ChannelMuteBell();
  }

  private float getMentionButtonY () {
    int moveY = Screen.dp(74f) - Screen.dp(16f);
    float y = -getButtonsOffset() - moveY * scrollToBottomVisible.getFloatValue();
    if (isInForceTouchMode()) {
      y += -Screen.dp(16f) + Screen.dp(4f);
    }
    return y;
  }

  private float getReactionButtonY () {
    int scrollToBottomOffset = Screen.dp(74f) - Screen.dp(16f);
    int mentionButtonOffset = Screen.dp(74f) - Screen.dp(16f);

    float y = -getButtonsOffset();
    y -= scrollToBottomOffset * scrollToBottomVisible.getFloatValue();
    y -= mentionButtonOffset * mentionButtonFactor;

    if (isInForceTouchMode()) {
      y += -Screen.dp(16f) + Screen.dp(4f);
    }

    return y;
  }

  private void checkScrollButtonOffsets () {
    if (isInForceTouchMode()) {
      return;
    }
    float offsetY = -getButtonsOffset();
    if (scrollToBottomButtonWrap != null) {
      scrollToBottomButtonWrap.setTranslationY(offsetY);
    }
    if (mentionButtonWrap != null) {
      mentionButtonWrap.setTranslationY(getMentionButtonY());
    }

    if (reactionsButtonWrap != null) {
      reactionsButtonWrap.setTranslationY(getReactionButtonY());
    }
    if (goToPrevFoundMessageButtonBadge != null) {
      goToPrevFoundMessageButtonBadge.setTranslationY(offsetY);
    }
    if (goToNextFoundMessageButtonBadge != null) {
      goToNextFoundMessageButtonBadge.setTranslationY(offsetY - Screen.dp(74 - 16));
    }
    updateBottomBarStyle();
  }

  // TGx101 (user 2026-12-25 «решил перевернуть телефон, и тут катастрофа»): on its side the keyboard leaves some 150 dp, the
  // clock, the header and the pinned row take 130 of them, and the field went under those. The reference puts the field
  // over all of it. Here the rows under the header go first; the field (with its reply, files) still has no room — the
  // header folds up too, and the chat starts under the clock. All of it is back with the keyboard gone

  /** (a phone on its side, Yandex's tall keyboard) the last few dp short for a quote: it slides down over the empty edge of the field, else its name was cut by the status bar */
  private int tgx101QuoteDrop;
  private boolean tgx101NoRoomForBars, tgx101HeaderFolded, tgx101RoomPosted;
  private float tgx101HeaderFold;
  private @Nullable android.animation.ValueAnimator tgx101FoldAnimator;

  private void tgx101CheckRoom () {
    if (tgx101RoomPosted || contentView == null || !floatingInput) return;
    tgx101RoomPosted = true;
    contentView.post(() -> {
      tgx101RoomPosted = false;
      if (!isDestroyed()) tgx101CheckRoomNow();
    });
  }

  private void tgx101CheckRoomNow () {
    if (topBar == null || bottomWrap == null) return;
    boolean covered = isFocused() && contentView.getHeight() > 0 && bottomWrap.getVisibility() == View.VISIBLE && !inSearchMode() && !inSelectMode() &&
      (emojiShown || commandsShown || extraBottomInset > extraBottomInsetWithoutIme);
    boolean bars = false, fold = false;
    int drop = 0;
    if (covered) {
      int[] at = new int[2];
      contentView.getLocationInWindow(at);
      int headerBottom = HeaderView.getSize(true);
      int fieldTop = at[1] + contentView.getHeight() - bottomWrap.getMeasuredHeight() - attachedFilesLastHeightIfShown();
      if (replyBarView != null && replyBarVisible.getValue()) fieldTop -= replyBarView.getLayoutParams().height;
      bars = fieldTop < headerBottom + topBar.tgx101FullHeight() + Screen.dp(4f);
      fold = fieldTop < headerBottom + Screen.dp(2f);
      if (fold && replyBarView != null && replyBarVisible.getValue() && !hasAttachedFiles()) {
        drop = Math.max(0, Math.min(Screen.dp(5f), HeaderView.getTopOffset() - fieldTop));
      }
    }
    if (tgx101QuoteDrop != drop) {
      tgx101QuoteDrop = drop;
      updateReplyView();
    }
    if (tgx101NoRoomForBars != bars) {
      tgx101NoRoomForBars = bars;
      org.thunderdog.challegram.Tgx101Diag.mark("chat: no room for the rows under the header " + bars);
      topBar.setGlobalVisibility(bars ? 0f : 1f - getSearchTransformFactor(), isFocused());
    }
    if (tgx101HeaderFolded != fold) {
      tgx101HeaderFolded = fold;
      org.thunderdog.challegram.Tgx101Diag.mark("chat: header folded " + fold);
      tgx101AnimateFold(fold);
    }
  }

  /** squeezed for a moment, the field had scrolled its only line half away and stayed so until a letter was typed */
  private void tgx101ShowInputLine () {
    if (inputView == null || inputView.getLayout() == null || inputView.getScrollY() == 0) return;
    int room = inputView.getHeight() - inputView.getExtendedPaddingTop() - inputView.getExtendedPaddingBottom();
    if (inputView.getLayout().getHeight() <= room) inputView.scrollTo(inputView.getScrollX(), 0);
    else if (inputView.getSelectionEnd() >= 0) inputView.bringPointIntoView(inputView.getSelectionEnd());
  }

  private int attachedFilesLastHeightIfShown () {
    return hasAttachedFiles() ? (int) attachedFilesLastHeight : 0;
  }

  private void tgx101SetHeaderFold (float fold) {
    tgx101HeaderFold = fold;
    if (headerView != null) headerView.tgx101SetFold(fold);
    org.thunderdog.challegram.navigation.RootDrawable.tgx101SidesChanged(context());
  }

  /** the chat goes on under the folded header; no other time than its start and its end the chat is laid out anew */
  private void tgx101SetFoldMargin (boolean folded) {
    if (tgx101Veil) return; // runs under the header as it is
    FrameLayoutFix.LayoutParams params = (FrameLayoutFix.LayoutParams) contentView.getLayoutParams();
    int margin = folded ? -org.thunderdog.challegram.navigation.HeaderView.getSize(false) : 0;
    if (params.topMargin != margin) {
      params.topMargin = margin;
      if (folded && contentView.getParent() instanceof ViewGroup) ((ViewGroup) contentView.getParent()).setClipToPadding(false); // drawn up in the header's place
      contentView.setLayoutParams(params);
    }
  }

  private void tgx101AnimateFold (boolean fold) {
    if (tgx101FoldAnimator != null) {
      tgx101FoldAnimator.removeAllListeners();
      tgx101FoldAnimator.cancel();
      tgx101FoldAnimator = null;
    }
    if (fold) tgx101SetFoldMargin(true);
    if (!isFocused()) { // the header is another screen's already
      tgx101SetHeaderFold(0f);
      tgx101SetFoldMargin(false);
      return;
    }
    android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofFloat(tgx101HeaderFold, fold ? 1f : 0f);
    animator.setDuration(200);
    animator.setInterpolator(org.thunderdog.challegram.widget.PopupLayout.TGX101_OUT_CURVE);
    animator.addUpdateListener(a -> tgx101SetHeaderFold((float) a.getAnimatedValue()));
    animator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        tgx101FoldAnimator = null;
        if (!fold) tgx101SetFoldMargin(false);
        tgx101ShowInputLine();
      }
    });
    tgx101FoldAnimator = animator;
    animator.start();
  }

  /** leaving: the header goes to the next screen as it should be */
  private void tgx101UnfoldAtOnce () {
    if (tgx101FoldAnimator != null) {
      tgx101FoldAnimator.removeAllListeners();
      tgx101FoldAnimator.cancel();
      tgx101FoldAnimator = null;
    }
    if (tgx101HeaderFold != 0f || tgx101HeaderFolded) {
      tgx101HeaderFolded = false;
      tgx101SetHeaderFold(0f);
      tgx101SetFoldMargin(false);
    }
    if (tgx101NoRoomForBars) {
      tgx101NoRoomForBars = false;
      topBar.setGlobalVisibility(1f - getSearchTransformFactor(), false);
    }
  }

  @Override
  public void tgx101DrawSide (Canvas c, boolean left, int seam) {
    if (wallpaperView == null || wallpaperView.getWidth() == 0) return;
    int[] at = new int[2], root = new int[2];
    wallpaperView.getLocationInWindow(at);
    context().getRootView().getLocationInWindow(root);
    c.save();
    c.translate(seam, at[1] - root[1]);
    c.scale(-1f, 1f);
    if (!left) c.translate(-wallpaperView.getWidth(), 0f);
    c.clipRect(0, 0, wallpaperView.getWidth(), wallpaperView.getHeight());
    wallpaperView.draw(c);
    c.restore();
    if (pinnedMessagesBar == null || pinnedMessagesBar.getVisibility() != View.VISIBLE || topBar == null) return;
    final int color = pinnedMessagesBar.tgx101SideColor();
    if (color == 0) return;
    pinnedMessagesBar.getLocationInWindow(at);
    final int y = at[1] - root[1];
    c.drawRect(left ? 0 : seam, y, left ? seam : context().getRootView().getWidth(), y + pinnedMessagesBar.getHeight(), Paints.fillingPaint(color));
  }

  private void updateReplyView () {
    tgx101CheckRoom();
    float y = -getReplyOffset();
    float offset = -getAttachedFilesOffset();
    final float keyboardOffset = -getKeyboardOffset();
    tgx101ListBaseY = floatingInput ? y + offset + keyboardOffset : keyboardOffset;
    messagesView.setTranslationY(tgx101ListBaseY + tgx101PaddingShift);
    bottomShadowView.setTranslationY(y + offset + keyboardOffset + tgx101FieldShift() + tgx101TopReveal);
    if (replyBarView != null) {
      replyBarView.setTranslationY(y + keyboardOffset + tgx101FieldShift() + tgx101TopReveal + tgx101QuoteDrop);
      if (!floatingLook && bottomWrap != null) bottomWrap.invalidate(); // the hairline under the quote follows the bar
      if (floatingLook) {
        // TGx101: hidden behind the see-through capsule while there's no reply (it would show through); the selection
        // bar's share counted too — one place sets it
        syncFloatingReplyBar();
        if (bottomWrap != null) {
          bottomWrap.invalidate(); // its top corners follow the reply bar
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            bottomWrap.invalidateOutline();
          }
        }
        // (vivo video 2026-12-18 22:21 «файлом и цитаты нет правильного соединения, видны прорезы»): the quote's clip kept
        // its round top corners from before the files came over it — the chat showed in the two corners of the join
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && replyBarView.getVisibility() == View.VISIBLE) {
          replyBarView.invalidateOutline();
          replyBarView.invalidate();
        }
      }
    }
    checkScrollButtonOffsets();
    onMessagesFrameChanged();
  }

  // Edit utils

  public boolean isEditingMessage () {
    return editContext != null;
  }

  public boolean hasEditedChanges () {
    if (isEditingMessage()) {
      TdApi.FormattedText newText = inputView != null ? inputView.getOutputText(true) : null;
      TdApi.LinkPreviewOptions newOptions = inputView != null ? editContext.takeOutputLinkPreviewOptions(false) : null;

      //noinspection SwitchIntDef
      switch (editContext.message.content.getConstructor()) {
        case TdApi.MessageAnimatedEmoji.CONSTRUCTOR: {
          TdApi.FormattedText oldText = Td.textOrCaption(editContext.message.content);
          if (!Td.equalsTo(oldText, newText) || !Td.equalsTo(null, newOptions)) {
            return true;
          }
          break;
        }
        case TdApi.MessageText.CONSTRUCTOR: {
          TdApi.MessageText oldMessageText = (TdApi.MessageText) editContext.message.content;
          TdApi.LinkPreviewOptions oldLinkPreviewOptions = oldMessageText.linkPreviewOptions;
          if (!Td.equalsTo(oldMessageText.text, newText) || !Td.equalsTo(oldLinkPreviewOptions, newOptions)) {
            return true;
          }
          break;
        }
        case TdApi.MessageRichMessage.CONSTRUCTOR: {
          TdApi.MessageRichMessage oldMessageRich = (TdApi.MessageRichMessage) editContext.message.content;
          // TODO rich message changes
          return true;
        }
        case TdApi.MessagePhoto.CONSTRUCTOR:
        case TdApi.MessageVideo.CONSTRUCTOR:
        case TdApi.MessageAudio.CONSTRUCTOR:
        case TdApi.MessageVoiceNote.CONSTRUCTOR:
        case TdApi.MessageDocument.CONSTRUCTOR:
        case TdApi.MessageAnimation.CONSTRUCTOR: {
          TdApi.FormattedText oldText = Td.textOrCaption(editContext.message.content);
          return !Td.equalsTo(oldText, newText);
        }
        default: {
          Td.assertMessageContent_e4738066();
          break;
        }
      }
    }

    return false;
  }

  public boolean isEditingCaption () {
    return editContext != null && editContext.isMediaCaption();
  }

  public static class MessageInputContext {
    private final MessagesController context;
    private final Tdlib tdlib;
    private final TdApi.Message message;
    private final TdApi.MessageProperties messageProperties;
    private @NonNull FoundUrls foundUrls;
    private MediaToReplacePickerManager.LocalPickedFile localPickedFile;

    private FoundUrls dismissedFoundUrls;

    private final TdApi.LinkPreviewOptions linkPreviewOptions;

    MessageInputContext (MessagesController context, Tdlib tdlib, @Nullable TdApi.Message existingMessage, @Nullable TdApi.MessageProperties existingMessageProperties) {
      this.context = context;
      this.tdlib = tdlib;
      this.foundUrls = FoundUrls.emptyResult();
      this.message = existingMessage;
      this.messageProperties = existingMessageProperties;
      if (existingMessage != null && Td.isText(existingMessage.content)) {
        TdApi.MessageText messageText = (TdApi.MessageText) existingMessage.content;
        linkPreviewOptions = Td.copyOf(messageText.linkPreviewOptions);
        if (linkPreviewOptions.isDisabled) {
          dismissedFoundUrls = foundUrls = new FoundUrls(messageText);
        }
      } else {
        linkPreviewOptions = new TdApi.LinkPreviewOptions();
      }
    }

    public TdApi.Message getExistingMessage () {
      return message;
    }

    public boolean isMediaCaption () {
      return message != null && !Td.isText(message.content);
    }

    public @NonNull FoundUrls getFoundUrls () {
      return foundUrls;
    }

    public boolean setLinkPreviewUrl (@NonNull String url) {
      if (url.equals(this.linkPreviewOptions.url)) {
        return false;
      }
      if (StringUtils.isEmpty(this.linkPreviewOptions.url) && !foundUrls.isEmpty() && url.equals(foundUrls.urls[0])) {
        return false;
      }
      this.linkPreviewOptions.url = url;
      return true;
    }

    private final Map<String, LinkPreview> linkPreviews = new HashMap<>();

    public @Nullable LinkPreview getSelectedLinkPreview () {
      if (linkPreviewOptions.isDisabled) {
        return null;
      }
      int index = findSelectedUrlIndex();
      if (index == -1)
        return null;
      String url = foundUrls.urls[index];
      return getLinkPreview(url);
    }

    public @NonNull LinkPreview getLinkPreview (String url) {
      LinkPreview linkPreview = linkPreviews.get(url);
      if (linkPreview == null) {
        linkPreview = new LinkPreview(tdlib, url, message);
        linkPreview.addLoadCallback(loadedLinkPreview -> {
          if (loadedLinkPreview.isNotFound()) {
            context.updateReplyBarVisibility(true);
          }
        });
        linkPreviews.put(url, linkPreview);
      }
      return linkPreview;
    }

    public int findSelectedUrlIndex () {
      if (foundUrls.isEmpty()) {
        return -1;
      } else if (StringUtils.isEmpty(linkPreviewOptions.url)) {
        return 0;
      } else {
        int index = foundUrls.indexOfUrl(linkPreviewOptions.url);
        if (index != -1) {
          return index;
        }
        return 0;
      }
    }

    public TdApi.LinkPreviewOptions takeOutputLinkPreviewOptions (boolean copy) {
      LinkPreview linkPreview = getSelectedLinkPreview();
      if (linkPreview != null) {
        boolean forceLargeMedia = linkPreview.forceLargeMedia();
        boolean forceSmallMedia = linkPreview.forceSmallMedia();
        if (linkPreviewOptions.forceLargeMedia != forceLargeMedia || linkPreviewOptions.forceSmallMedia != forceSmallMedia) {
          linkPreviewOptions.forceLargeMedia = forceLargeMedia;
          linkPreviewOptions.forceSmallMedia = forceSmallMedia;
        }
        if ((forceLargeMedia || forceSmallMedia) && StringUtils.isEmpty(linkPreviewOptions.url)) {
          linkPreviewOptions.url = linkPreview.url;
        }
      }
      return copy ? Td.copyOf(linkPreviewOptions) : linkPreviewOptions;
    }

    public boolean takeOutputShowCaptionAboveMedia () {
      // TODO
      return Td.showCaptionAboveMedia(message.content);
    }

    public TdApi.LinkPreview takePreloadedOutputLinkPreview () {
      LinkPreview preview = getSelectedLinkPreview();
      TdApi.LinkPreview linkPreview = preview != null ? preview.linkPreview : null;
      if (linkPreview != null && linkPreview.hasLargeMedia) {
        boolean showLargeMedia = preview.getOutputShowLargeMedia();
        if (linkPreview.showLargeMedia != showLargeMedia) {
          linkPreview = Td.copyOf(linkPreview);
          linkPreview.showLargeMedia = showLargeMedia;
        }
      }
      return linkPreview;
    }

    public boolean checkMessage (long chatId, long messageId) {
      return message != null && message.chatId == chatId && message.id == messageId;
    }

    boolean setFoundUrls (@Nullable FoundUrls foundUrls) {
      if (foundUrls == null) {
        foundUrls = FoundUrls.emptyResult();
      }

      FoundUrls previouslyFoundUrls = this.foundUrls;
      this.foundUrls = foundUrls;

      boolean wasEmpty = previouslyFoundUrls.isEmpty();
      boolean nowEmpty = foundUrls.isEmpty();

      boolean hasChanges = wasEmpty != nowEmpty || (!nowEmpty && !previouslyFoundUrls.equals(foundUrls));

      if (dismissedFoundUrls != null && !foundUrls.equals(dismissedFoundUrls)) {
        linkPreviewOptions.isDisabled = false;
        dismissedFoundUrls = null;
        hasChanges = true;
      }
      if (!StringUtils.isEmpty(linkPreviewOptions.url) && !foundUrls.hasUrl(linkPreviewOptions.url)) {
        linkPreviewOptions.url = null;
        hasChanges = true;
      }
      if (hasChanges && !foundUrls.isEmpty()) {
        linkPreviewOptions.isDisabled = false;
      }
      if (hasChanges && foundUrls.size() > 1 && Settings.instance().needTutorial(Settings.TUTORIAL_MULTIPLE_LINK_PREVIEWS)) {
        Settings.instance().markTutorialAsShown(Settings.TUTORIAL_MULTIPLE_LINK_PREVIEWS);
        context.context()
          .tooltipManager()
          .builder(context.replyBarView)
          .icon(R.drawable.baseline_info_24)
          .show(tdlib, R.string.SwipeToSwapLinkPreview);
      }

      return hasChanges;
    }

    void dismiss () {
      dismissedFoundUrls = foundUrls;
      Td.reset(linkPreviewOptions);
      linkPreviewOptions.isDisabled = true;
    }

    void reset () {
      dismissedFoundUrls = null;
      foundUrls = FoundUrls.emptyResult();
      Td.reset(linkPreviewOptions);
    }

    public boolean isVisible () {
      if (!linkPreviewOptions.isDisabled && !foundUrls.isEmpty()) {
        for (String url : foundUrls.urls) {
          LinkPreview linkPreview = linkPreviews.get(url);
          if (linkPreview == null || !linkPreview.isNotFound()) {
            return true;
          }
        }
      }
      return false;
    }
  }

  private void setInEditMode (boolean inEditMode, String futureText) {
    sendButton.setInEditMode(inEditMode);
    messageSenderButton.setAnimateVisible(!inEditMode);
    if (inputView != null) {
      inputView.setIsInEditMessageMode(inEditMode, futureText);
    }
  }

  public boolean inSimpleSendMode () {
    return sendButton.inSimpleSendMode();
  }

  private static final int FLAG_INPUT_EDITING = 1;
  private static final int FLAG_INPUT_OFFSCREEN = 1 << 1;
  private static final int FLAG_INPUT_RECORDING = 1 << 2;
  private static final int FLAG_INPUT_TEXT_DISABLED = 1 << 3;

  private int inputBlockFlags;

  private boolean setInputBlockFlags (int flags) {
    if (this.inputBlockFlags != flags) {
      boolean prevIsBlocked = this.inputBlockFlags != 0;
      this.inputBlockFlags = flags;
      boolean nowIsBlocked = flags != 0;
      if (prevIsBlocked != nowIsBlocked && inputView != null) {
        inputView.setInputBlocked(nowIsBlocked);
      }
      return true;
    }
    return false;
  }

  private void setInputBlockFlag (int flag, boolean active) {
    if (setInputBlockFlags(BitwiseUtils.setFlag(inputBlockFlags, flag, active))) {
      if ((flag == FLAG_INPUT_OFFSCREEN || flag == FLAG_INPUT_TEXT_DISABLED) && inputView != null) {
        inputView.setEnabled(
          !BitwiseUtils.hasFlag(inputBlockFlags, FLAG_INPUT_OFFSCREEN) &&
          !BitwiseUtils.hasFlag(inputBlockFlags, FLAG_INPUT_TEXT_DISABLED)
        );
      }
    }
  }

  public boolean arePinnedMessages () {
    return previewSearchFilter != null && Td.isPinnedFilter(previewSearchFilter);
  }

  public void openPreviewMessage (TGMessage msg) {
    if (arePinnedMessages()) {
      ViewController<?> c = previousStackItem();
      if (c instanceof MessagesController && c.getChatId() == getChatId()) {
        if (true) { // all builds since 2026-10-19
          // TGx101 (user 2026-10-19, video of the official app 15:21): back to the chat where it was, then one smooth scroll
          // to the message — up or down, the whole way when it's loaded — and it flashes as on a reply jump
          MessagesController chatScreen = (MessagesController) c;
          if (!chatScreen.manager.tgx101HasMessage(msg.toMessageId())) {
            // not loaded (far from where the chat stands): it reloads around the message now, behind this screen, so after
            // the back animation only the glide is seen — not the history being swapped (log 2026-10-19 15:34)
            org.thunderdog.challegram.component.chat.MessagesManager.tgx101AllowFlashOnce(msg.toMessageId().getMessageId());
            chatScreen.highlightMessage(msg.toMessageId());
          } else {
            chatScreen.tgx101PendingHighlight = msg.toMessageId(); // loaded: glides there once the chat is on screen
          }
          navigateBack();
          return;
        }
        ((MessagesController) c).highlightMessage(msg.toMessageId());
        navigateBack();
        return;
      }
    }
    tdlib().ui().openMessage(this, msg.getChatId(), msg.toMessageId(), null);
  }

  private void resetEditState () {
    editContext = null;
    tgx101UpdateAttachForEdit();
    if (inputView != null) {
      inputView.resetState();
      setInputBlockFlag(FLAG_INPUT_EDITING, false);
    }
    sendButton.forceState(false, false);
  }

  /** Media that Telegram lets an edit replace (a text message can't get a file added) */
  private static boolean tgx101CanReplaceMedia (@Nullable TdApi.Message message) {
    if (message == null || message.content == null) return false;
    switch (message.content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR:
      case TdApi.MessageVideo.CONSTRUCTOR:
      case TdApi.MessageDocument.CONSTRUCTOR:
      case TdApi.MessageAudio.CONSTRUCTOR:
      case TdApi.MessageAnimation.CONSTRUCTOR:
        return true;
    }
    return false;
  }

  /** While editing, the paper clip is there only for a message whose media can be replaced (as in the official app) */
  private void tgx101UpdateAttachForEdit () {
    if (mediaButton == null) return;
    boolean hide = isEditingMessage() && editContext != null && !tgx101CanReplaceMedia(editContext.message);
    tgx101AttachEditHidden = hide;
    mediaButton.setVisibility(tgx101ClipSwapped() ? View.INVISIBLE : hide ? View.GONE : View.VISIBLE); // swapped: its place is the smiley's
    tgx101UpdateInputStart();
  }

  private void editMessage (@NonNull MessageWithProperties m) {
    if (context().getRecordAudioVideoController().isOpen()) { // the field is taken by the voice: the edited text went in under its bar
      UI.showToast(R.string.Tgx101EditAfterVoice, android.widget.Toast.LENGTH_SHORT);
      return;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("edit: start, message " + m.message.id);
    tgx101TraceMotion("edit start");
    if (TGX101_MOTION_TRACE) org.thunderdog.challegram.Tgx101FrameTrace.start(context(), "edit-start");
    if (isEditingMessage() || tgx101PendingEdit != null) {
      return;
    }

    TdApi.Message msg = m.message;
    TdApi.MessageProperties properties = m.properties;

    needShowEmojiKeyboardAfterHideMessageOptions = false;
    saveDraft();

    if (inSelectMode()) {
      finishSelectMode(-1);
    } else if (inSearchMode()) {
      closeSearchMode(null);
    }

    // TGx101 (user 2026-11-24 «сделай плавнее, как в эталоне», recorded side by side): the field grew under the message's
    // text at once (76 px in a frame), 50 ms without frames, then the keyboard pushed the chat again. As the reference:
    // the keyboard first, the text and the «Editing» bar when it is up — the field then grows on its own soft glide
    if (floatingInput && inputView != null && !context().isKeyboardVisible() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      tgx101PendingEdit = () -> tgx101FillEdit(m);
      Keyboard.show(inputView);
      messagesView.postDelayed(tgx101PendingEditFallback, 450);
      org.thunderdog.challegram.Tgx101Diag.mark("edit: keyboard first, the text after it");
      return;
    }
    tgx101FillEdit(m);
    Keyboard.show(inputView);
  }

  private @Nullable Runnable tgx101PendingEdit;
  private final Runnable tgx101PendingEditFallback = this::tgx101RunPendingEdit;

  private void tgx101RunPendingEdit () {
    Runnable r = tgx101PendingEdit;
    tgx101PendingEdit = null;
    if (messagesView != null) messagesView.removeCallbacks(tgx101PendingEditFallback);
    if (r != null && !isDestroyed() && !isEditingMessage()) r.run();
  }

  private void tgx101FillEdit (@NonNull MessageWithProperties m) {
    TdApi.Message msg = m.message;
    TdApi.MessageProperties properties = m.properties;
    this.editContext = new MessageInputContext(this, tdlib, msg, properties);
    tgx101UpdateAttachForEdit();
    TdApi.FormattedText text = Td.textOrCaption(msg.content);
    setInEditMode(true, text.text);
    checkAttachedFiles(true);
    sendButton.setIsActive(!StringUtils.isEmpty(text.text) || isEditingCaption());
    updateReplyBarVisibility(true);
    if (inputView != null) {
      TdApi.FormattedText pendingText = tdlib.getPendingFormattedText(msg.chatId, msg.id);
      if (pendingText != null) {
        text = pendingText;
      }
      inputView.setInput(Settings.instance().getNewSetting(Settings.SETTING_FLAG_EDIT_MARKDOWN) ? TD.toMarkdown(text) : TD.toCharSequence(text), true, false);
    }
  }

  private void closeEdit (boolean isSaved) {
    org.thunderdog.challegram.Tgx101Diag.mark("edit: " + (isSaved ? "saved" : "cancelled"));
    tgx101TraceMotion(isSaved ? "edit saved" : "edit cancelled");
    if (TGX101_MOTION_TRACE) org.thunderdog.challegram.Tgx101FrameTrace.start(context(), isSaved ? "edit-saved" : "edit-cancel");
    if (!isEditingMessage()) {
      return;
    }

    if (inputView != null) {
      TdApi.DraftMessage draftMessage = getDraftMessage();
      inputView.setDraft(draftMessage != null ? draftMessage.content : null);
      setInputBlockFlag(FLAG_INPUT_EDITING, false);
    }
    setInEditMode(false, "");
    editContext = null;
    tgx101ForgetTyped();
    tgx101UpdateAttachForEdit();
    checkAttachedFiles(true);
    if (inputView != null) {
      updateSendButton(inputView.getInput(), true);
    }

    // Intentionally doesn't match the send logic (where there's no animation after send).
    // For the exact match, !isSaved could be passed here instead.
    updateReplyBarVisibility(true);
  }

  /** TGx101: saves the text from the message text window; false keeps the window open (too long / empty). */
  boolean tgx101SaveEditedText (TdApi.Message message, TdApi.FormattedText newText) {
    switch (message.content.getConstructor()) {
      case TdApi.MessageText.CONSTRUCTOR:
      case TdApi.MessageAnimatedEmoji.CONSTRUCTOR: {
        if (Td.isEmpty(newText)) {
          return false;
        }
        final int maxLength = tdlib.maxMessageTextLength();
        final int newTextLength = newText.text.codePointCount(0, newText.text.length());
        if (newTextLength > maxLength) {
          UI.showToast(Lang.pluralBold(R.string.EditMessageTextTooLong, newTextLength - maxLength), android.widget.Toast.LENGTH_SHORT);
          return false;
        }
        TdApi.LinkPreviewOptions options = message.content.getConstructor() == TdApi.MessageText.CONSTRUCTOR ? ((TdApi.MessageText) message.content).linkPreviewOptions : null;
        if (!Td.equalsTo(newText, Td.textOrCaption(message.content))) {
          tdlib.editMessageText(message.chatId, message.id, new TdApi.InputMessageText(newText, options, false), null);
        }
        return true;
      }
      default: {
        String newString = newText.text.trim();
        final int maxLength = tdlib.maxCaptionLength();
        final int newCaptionLength = newString.codePointCount(0, newString.length());
        if (newCaptionLength > maxLength) {
          UI.showToast(Lang.pluralBold(R.string.EditMessageCaptionTooLong, newCaptionLength - maxLength), android.widget.Toast.LENGTH_SHORT);
          return false;
        }
        if (!Td.equalsTo(Td.textOrCaption(message.content), newText)) {
          tdlib.editMessageCaption(message.chatId, message.id, newText, Td.showCaptionAboveMedia(message.content));
        }
        return true;
      }
    }
  }

  private void saveMessage (boolean applyMarkdown) {
    if (!isEditingMessage() || inputView == null) {
      return;
    }

    TdApi.FormattedText newText = inputView.getOutputText(applyMarkdown);
    TdApi.LinkPreviewOptions newOptions = editContext.takeOutputLinkPreviewOptions(true);
    boolean newShowCaptionAboveMedia = editContext.takeOutputShowCaptionAboveMedia();

    switch (editContext.message.content.getConstructor()) {
      case TdApi.MessageText.CONSTRUCTOR:
      case TdApi.MessageRichMessage.CONSTRUCTOR:
      case TdApi.MessageAnimatedEmoji.CONSTRUCTOR: {
        if (Td.isEmpty(newText)) {
          return;
        }

        TdApi.InputMessageText newInputMessageText = new TdApi.InputMessageText(newText, newOptions, false);

        TdApi.MessageText oldMessageText;
        if (editContext.message.content.getConstructor() == TdApi.MessageAnimatedEmoji.CONSTRUCTOR) {
          oldMessageText = new TdApi.MessageText(Td.textOrCaption(editContext.message.content), null, null);
        } else {
          oldMessageText = (TdApi.MessageText) editContext.message.content;
        }
        TdApi.LinkPreviewOptions oldLinkPreviewOptions = oldMessageText.linkPreviewOptions;

        if (!Td.equalsTo(newInputMessageText.text, oldMessageText.text) || !Td.equalsTo(newInputMessageText.linkPreviewOptions, oldLinkPreviewOptions)) {
          final int maxLength = tdlib.maxMessageTextLength();
          final int newTextLength = newText != null ? newText.text.codePointCount(0, newText.text.length()) : 0;
          if (newTextLength > maxLength) {
            showBottomHint(Lang.pluralBold(R.string.EditMessageTextTooLong, newTextLength - maxLength), true);
            return;
          }
          TdApi.LinkPreview linkPreview = editContext.takePreloadedOutputLinkPreview();
          tdlib.editMessageText(editContext.message.chatId, editContext.message.id, newInputMessageText, linkPreview);
        }
        break;
      }
      case TdApi.MessagePhoto.CONSTRUCTOR:
      case TdApi.MessageVideo.CONSTRUCTOR:
      case TdApi.MessageAudio.CONSTRUCTOR:
      case TdApi.MessageVoiceNote.CONSTRUCTOR:
      case TdApi.MessageDocument.CONSTRUCTOR:
      case TdApi.MessageAnimation.CONSTRUCTOR: {
        final MessageInputContext editContext = this.editContext;
        final TdApi.FormattedText oldText = Td.textOrCaption(editContext.message.content);
        final boolean oldShowCaptionAboveMedia = Td.showCaptionAboveMedia(editContext.message.content);
        if (!Td.equalsTo(oldText, newText) || oldShowCaptionAboveMedia != newShowCaptionAboveMedia || editContext.localPickedFile != null) {
          String newString = newText.text.trim();
          final int maxLength = tdlib.maxCaptionLength();
          final int newCaptionLength = newString.codePointCount(0, newString.length());
          if (newCaptionLength > maxLength) {
            showBottomHint(Lang.pluralBold(R.string.EditMessageCaptionTooLong, newCaptionLength - maxLength), true);
            return;
          }
          if (editContext.localPickedFile != null && editContext.localPickedFile.inlineResult != null) {
            final boolean allowAudio = !tdlib.hasReplaceMediaRestriction(editContext.message, RightId.SEND_AUDIO) && tdlib.getRestrictionStatus(chat, RightId.SEND_AUDIO) == null;
            final boolean allowDocs = !tdlib.hasReplaceMediaRestriction(editContext.message, RightId.SEND_DOCS) && tdlib.getRestrictionStatus(chat, RightId.SEND_DOCS) == null;
            final boolean allowVideos = !tdlib.hasReplaceMediaRestriction(editContext.message, RightId.SEND_VIDEOS) && tdlib.getRestrictionStatus(chat, RightId.SEND_VIDEOS) == null;
            final boolean allowGifs = !tdlib.hasReplaceMediaRestriction(editContext.message, RightId.SEND_OTHER_MESSAGES) && tdlib.getRestrictionStatus(chat, RightId.SEND_OTHER_MESSAGES) == null;
            final InlineResult<?> pickedFile = editContext.localPickedFile.inlineResult;
            final boolean isMusic = pickedFile.getType() == InlineResult.TYPE_AUDIO;
            final boolean canBeMedia = isMusic ? allowAudio : TD.getCombineMode(
              pickedFile.getId(), getFileName(pickedFile), allowAudio, allowVideos, allowGifs
            ) != TD.COMBINE_MODE_FILES;
            if (!allowDocs && !canBeMedia) {
              showRestriction(sendButton, Lang.getString(R.string.EditMediaRestricted));
              return;
            }

            Media.instance().post(() -> {
              // FIXME: hasSpoiler
              TdApi.InputMessageContent content = TD.toInputMessageContent(newText, editContext.localPickedFile.inlineResult, newShowCaptionAboveMedia, false, allowDocs, allowAudio, allowVideos, allowGifs);
              if (content != null) {
                content = tdlib.filegen().createThumbnail(content, isSecretChat());
                TdApi.InputMessageContent finalContent = content;
                UI.post(() -> tdlib.editMessageMedia(editContext.message.chatId, editContext.message.id, finalContent, editContext.localPickedFile));
              } else {
                UI.post(() -> showRestriction(sendButton, Lang.getString(R.string.EditMediaRestricted)));
              }
            });
          } else if (editContext.localPickedFile != null && editContext.localPickedFile.imageGalleryFile != null) {
            editContext.localPickedFile.imageGalleryFile.setCaption(newText);
            Media.instance().post(() -> {
              // FIXME: hasSpoiler
              TdApi.InputMessageContent content = TD.toContent(tdlib, editContext.localPickedFile.imageGalleryFile, false, false, newShowCaptionAboveMedia, false, isSecretChat());
              UI.post(() -> tdlib.editMessageMedia(editContext.message.chatId, editContext.message.id, content, editContext.localPickedFile));
            });
          } else {
            tdlib.editMessageCaption(editContext.message.chatId, editContext.message.id, newText, newShowCaptionAboveMedia);
          }
        }
        break;
      }
      default: {
        Td.assertMessageContent_e4738066();
        throw Td.unsupported(editContext.message.content);
      }
    }

    closeEdit(true);
  }

  // Share utils

  public void shareMessages (TdApi.Message[] messages, boolean isExplicitSelection) {
    if (messages == null || messages.length == 0) {
      return;
    }
    hideAllKeyboards();
    final ShareController c = new ShareController(context, tdlib);
    c.setArguments(new ShareController.Args(messages).setDisallowReply(isExplicitSelection).setAfter(() -> finishSelectMode(-1)));
    c.show();
    hideCursorsForInputView();
  }

  // Markup utils

  private int lastCmdResource;

  private boolean setCameraVisible (boolean isVisible) {
    int visibility = isVisible ? View.VISIBLE : View.INVISIBLE;
    // TODO
    return false;
  }

  public void updateCommandButton (boolean isVisible) {
    if (Settings.instance().tgx101HideInputCommands()) isVisible = false; // TGx101: MagiX → hide the «/» button
    // TGx101 (user 2026-12-08 «ищи пропажу»: ▦ missing in every other opening of «Клод TGX»): this is the bots' commands
    // answer — «no commands, no «/»». One button is both: when the bot's keyboard came first, the answer arriving after it
    // hid the ▦ and the keyboard could not be opened until the chat was opened again. The ▦ (˅ ⌨) stays
    if (!isVisible && lastCmdResource != 0 && lastCmdResource != R.drawable.deproko_baseline_bots_command_26) {
      org.thunderdog.challegram.Tgx101Diag.mark("bot keyboard button: kept — the commands answer came after the keyboard");
      isVisible = true;
    }
    boolean ok = setCameraVisible(!isVisible || !ChatId.isUserChat(getChatId()));
    if (commandButton.setVisible(isVisible) || ok) {
      attachButtons.updatePivot();
    }
  }

  private void updateCommandButton (int resource) {
    // TGx101: MagiX → hide the «/» button — the «/» only: the same button opens and closes a bot's keyboard (▦ ˅ ⌨), and
    // with it gone the keyboard could not be brought back (user 2026-12-07 «если мы уберём кнопку бота в магикс…»)
    if (Settings.instance().tgx101HideInputCommands() && resource == R.drawable.deproko_baseline_bots_command_26) resource = 0;
    if (resource == 0) {
      if (commandButton.setVisible(false)) {
        attachButtons.updatePivot();
      }
      return;
    }
    if (commandButton.setVisible(true)) {
      attachButtons.updatePivot();
    }
    if (lastCmdResource != resource) {
      lastCmdResource = resource;
      commandButton.setImageResource(resource);
    }
  }

  private void onCommandClick () {
    inputView.setInput("/", true, true);
    Keyboard.show(inputView);
  }

  public void showKeyboard () {
    if (isFocused()) {
      Keyboard.show(inputView);
    }
  }

  public void hideAllKeyboards () {
    hideSoftwareKeyboard();
    closeCommandsKeyboard(false);
    closeEmojiKeyboard(true);
  }

  public void hideKeyboard (boolean personal) {
    if (personal && commandsShown) {
      commandsState = false;
    }
    closeCommandsKeyboardImpl(true, false);
  }

  private boolean commandsShown;
  private boolean commandsState;
  private long commandsMessageId;
  private TdApi.ReplyMarkupShowKeyboard commandsKeyboard;
  private ScrollView keyboardWrapper;
  private CommandKeyboardLayout keyboardLayout;

  private void setCommandsShown (boolean commandsShown) {
    if (this.commandsShown != commandsShown) {
      this.commandsShown = commandsShown;
      updateBottomWrapOffset();
    }
  }

  private void toggleCommandsKeyboard () {
    if (commandsShown) {
      closeCommandsKeyboard(true);
    } else {
      openCommandsKeyboard(true);
    }
  }

  private void closeCommandsKeyboard (boolean byUserEvent) {
    closeCommandsKeyboardImpl(false, byUserEvent);
  }

  // TGx101 (user 2026-12-07 «клавиатура просто появляется без анимаций»): like the emoji panel — the bot's keyboard stays
  // until the system keyboard is up (closeCommandsKeyboardImpl(…, true) from onKeyboardStateChanged), so nothing gapes
  // under the field and the keyboard slides in on its own; a fallback in case no keyboard comes
  private long tgx101CommandsClosedAt;
  private int tgx101CommandsClosedHeight;
  private final Runnable tgx101CloseCommandsFallback = () -> closeCommandsKeyboardImpl(false, true, true);

  private void closeCommandsKeyboardImpl (boolean destroy, boolean byUserEvent) {
    closeCommandsKeyboardImpl(destroy, byUserEvent, false);
  }

  private void closeCommandsKeyboardImpl (boolean destroy, boolean byUserEvent, boolean byKeyboardOpen) {
    if (commandsShown && !destroy && !byKeyboardOpen && commandsState && isFocused() && keyboardLayout != null) {
      if (floatingInput) inputView.tgx101FreezeLocation(700); // the keyboard takes the panel's place: the field doesn't move
      keyboardLayout.showKeyboard(inputView);
      UI.removePendingRunnable(tgx101CloseCommandsFallback);
      UI.post(tgx101CloseCommandsFallback, 500);
      return;
    }
    UI.removePendingRunnable(tgx101CloseCommandsFallback);
    if (commandsShown) {
      if (byKeyboardOpen && keyboardWrapper != null && keyboardWrapper.getVisibility() == View.VISIBLE) {
        tgx101CommandsClosedAt = android.os.SystemClock.uptimeMillis();
        tgx101CommandsClosedHeight = keyboardWrapper.getHeight(); // from the screen bottom, as the inset (ime | bars)
      }
      if (keyboardWrapper != null) {
        keyboardWrapper.setVisibility(View.GONE);
      }

      // updateButtonsY();

      if (commandsState && isFocused() && !byKeyboardOpen) {
        keyboardLayout.showKeyboard(inputView);
      }

      setCommandsShown(false);
      if (destroy) {
        updateCommandButton(R.drawable.deproko_baseline_bots_command_26);
      } else {
        updateCommandButton(R.drawable.deproko_baseline_bots_keyboard_26);
        if (byUserEvent) {
          Settings.instance().onRequestKeyboardClose(tdlib.id(), chat.id, chat.replyMarkupMessageId, true);
        }
      }
    } else if (destroy) {
      updateCommandButton(R.drawable.deproko_baseline_bots_command_26);
    }
  }

  private void forceCloseCommandsKeyboard () {
    if (commandsShown) {
      if (keyboardWrapper != null) {
        keyboardWrapper.setVisibility(View.GONE);
      }
      setCommandsShown(false);
      updateCommandButton(R.drawable.deproko_baseline_bots_keyboard_26);
    }
  }

  private void openCommandsKeyboard (boolean byUserEvent) {
    openCommandsKeyboard(commandsMessageId, commandsKeyboard, true, byUserEvent);
  }

  private void updateCommandKeyboardHeight () {
    if (keyboardWrapper != null && keyboardLayout != null) {
      Views.setLayoutHeight(keyboardWrapper, Math.min(Keyboard.getSize(), keyboardLayout.getSize()) + extraBottomInsetWithoutIme);
      Views.applyBottomInset(keyboardWrapper, extraBottomInsetWithoutIme);
    }
  }

  private void openCommandsKeyboard (long messageId, TdApi.ReplyMarkupShowKeyboard keyboard, boolean force, boolean byUserEvent) {
    if (keyboardLayout == null) {
      keyboardWrapper = new ScrollView(context());
      ViewSupport.setThemedBackground(keyboardWrapper, ColorId.chatKeyboard, this);

      keyboardLayout = new CommandKeyboardLayout(context());
      keyboardLayout.setThemeProvider(this);
      keyboardLayout.setCallback(this);

      keyboardWrapper.addView(keyboardLayout);
      keyboardWrapper.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.min(Keyboard.getSize(), keyboardLayout.getSize()) + extraBottomInsetWithoutIme));
      Views.applyBottomInset(keyboardWrapper, extraBottomInsetWithoutIme);

      bottomWrap.addView(keyboardWrapper);
      contentView.getViewTreeObserver().addOnPreDrawListener(keyboardLayout);
      keyboardWrapper.setVisibility(View.GONE);
    }

    if (commandsMessageId != messageId) {
      commandsMessageId = messageId;
      commandsKeyboard = keyboard;
      keyboardLayout.setKeyboard(keyboard);
      updateCommandKeyboardHeight();
    }

    if (byUserEvent) {
      Settings.instance().onRequestKeyboardClose(tdlib.id(), getChatId(), messageId, false);
    }

    if (!force && (!keyboard.isPersonal || Settings.instance().shouldKeepKeyboardClosed(tdlib.id(), getChatId(), messageId))) {
      keyboardWrapper.setVisibility(View.GONE);
      updateCommandButton(R.drawable.deproko_baseline_bots_keyboard_26);
      // updateButtonsY();
      return;
    }

    if (emojiShown) {
      commandsState = emojiState;
      forceCloseEmojiKeyboard();
    } else {
      commandsState = getKeyboardState();
    }

    keyboardWrapper.setVisibility(View.VISIBLE);
    // updateButtonsY();
    setCommandsShown(true);

    if (commandsState) {
      updateCommandButton(R.drawable.baseline_keyboard_24);
      keyboardLayout.hideKeyboard(inputView);
    } else {
      updateCommandButton(R.drawable.baseline_direction_arrow_down_24);
    }
  }

  private float prevButtonsY;

  private void updateButtonsY () {
    // TGx101: the buttons go with the field while it rides / glides (0.1.571 08:28: the field moved, they stayed)
    // (user 2026-12-07) the field is 45 dp, the buttons stay 49: their middle on the field's last line's middle.
    // (user 2026-12-08 «смайл в поле ввода не по центру?»): one line is taller than 45 dp with a larger text (48 dp on vivo,
    // 49.5 on Xiaomi) — counted as 45, every button sat 6 px under the field's middle; now the line's real height
    float line = Screen.dp(TGX101_FIELD_HEIGHT);
    if (inputView != null) {
      line = Math.max(line, inputView.getPaddingTop() + inputView.getPaddingBottom() + inputView.getLineHeight());
      if (inputView.getLineCount() <= 1 && inputView.getHeight() > 0) line = inputView.getHeight();
    }
    float y = bottomWrap.getTop() + (inputView != null ? inputView.getBottom() : Screen.dp(TGX101_FIELD_HEIGHT)) - line / 2f - Screen.dp(49f) / 2f - getKeyboardOffset() + tgx101FieldShift();

    sendButton.setTranslationY(y);
    emojiButton.setTranslationY(y);
    if (tgx101LeftClip != null) tgx101LeftClip.setTranslationY(y);
    if (tgx101MenuPill != null) tgx101MenuPill.setTranslationY(y);
    attachButtons.setTranslationY(y);
    messageSenderButton.setTranslationY(y);

    if (prevButtonsY != y) {
      prevButtonsY = y;
      onMessagesFrameChanged();
      updateRecordLayout();
    }
  }

  private long scheduledKeyboardMessageId;
  private TdApi.ReplyMarkupShowKeyboard scheduledKeyboard;

  private void clearScheduledKeyboard () {
    scheduledKeyboardMessageId = 0;
    scheduledKeyboard = null;
  }

  public void showKeyboard (long messageId, TdApi.ReplyMarkupShowKeyboard markup) {
    if (false && !isFocused() && commandsMessageId != messageId) { // Смотрится как говно
      scheduledKeyboardMessageId = messageId;
      scheduledKeyboard = markup;
    } else {
      openCommandsKeyboard(messageId, markup, false, false);
    }
  }

  @Override
  public void onCommandPressed (String command) {
    pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) ->
      sendText(command, false, true, false, sendOptions)
    );
  }

  @Override
  public void onRequestPoll (boolean oneTime, boolean forceQuiz, boolean forceRegular) {
    if (chat != null && tdlib.canSendPolls(chat.id)) {
      CreatePollController c = new CreatePollController(context, tdlib);
      c.setArguments(new CreatePollController.Args(chat.id, getMessageTopicId(getCurrentReplyId()), getInputSuggestedPostInfo(null), this, forceQuiz, forceRegular));
      navigateTo(c);
    }
  }

  @Override
  public boolean onSendPoll (CreatePollController context, long chatId, @Nullable TdApi.MessageTopic topicId, TdApi.InputMessagePoll poll, TdApi.MessageSendOptions sendOptions, RunnableData<TdApi.Message> after) {
    if (getChatId() == chatId && matchesTopic(topicId)) {
      send(poll, true, sendOptions, after);
      return true;
    }
    return false;
  }

  @Override
  public boolean areScheduledOnly (CreatePollController context) {
    return areScheduledOnly();
  }

  @Override
  public TdApi.ChatList provideChatList (CreatePollController context) {
    return openedFromChatList;
  }

  @Nullable
  public TdApi.ChatList chatList () {
    return openedFromChatList;
  }

  @Override
  public void tgx101OnWebAppButton (String url, String text) {
    long botUserId = tdlib.chatUserId(getChatId());
    if (botUserId != 0) {
      Tgx101WebAppController.openKeyboardButton(this, botUserId, url, text);
    }
  }

  @Override
  public void onRequestContact (final boolean oneTime) {
    if (chat != null && ChatId.isPrivate(getChatId())) {
      AlertDialog.Builder builder = new AlertDialog.Builder(context(), Theme.dialogTheme());
      builder.setTitle(Lang.getString(R.string.ShareYourPhoneNumberTitle));
      builder.setMessage(Lang.getString(R.string.ShareYourPhoneNumberDesc, tdlib.chatTitle(chat)));
      builder.setPositiveButton(Lang.getOK(), (dialog, which) -> {
        shareMyContact(true);
        if (oneTime) {
          onDestroyCommandKeyboard();
        }
      });
      builder.setNegativeButton(Lang.getString(R.string.Cancel), (dialog, which) -> dialog.dismiss());
      showAlert(builder);
    }
  }

  @Override
  public void onRequestLocation (final boolean oneTime) {
    if (chat != null && ChatId.isPrivate(chat.id)) {
      AlertDialog.Builder builder = new AlertDialog.Builder(context(), Theme.dialogTheme());
      builder.setTitle(Lang.getString(R.string.ShareYourLocation));
      builder.setMessage(Lang.getString(R.string.ShareYouLocationInfo));
      builder.setPositiveButton(Lang.getOK(), (dialog, which) -> shareCurrentLocation(oneTime));
      builder.setNegativeButton(Lang.getString(R.string.Cancel), (dialog, which) -> dialog.dismiss());
      showAlert(builder);
    }
  }

  private boolean currentShareLocationDestroyKeyboard;
  private long currentShareLocationChatId;

  private void shareCurrentLocation (final boolean destroyKeyboard) {
    currentShareLocationDestroyKeyboard = destroyKeyboard;
    currentShareLocationChatId = getChatId();

    if (context().checkLocationPermissions(false) != PackageManager.PERMISSION_GRANTED) {
      context().requestLocationPermission(false, false, null);
      return;
    }

    shareCurrentLocationViaManager(destroyKeyboard);
  }

  public void sendPickedLocation (TdApi.Location location, final TdApi.MessageSendOptions sendOptions) {
    if (getChatId() == currentShareLocationChatId) {
      send(new TdApi.InputMessageLocation(location), true, sendOptions, null);
      if (currentShareLocationDestroyKeyboard) {
        onDestroyCommandKeyboard();
      }
    }
  }

  private void shareCurrentLocation (final boolean destroyKeyboard, Location location) {
    if (getChatId() == currentShareLocationChatId) {
      send(new TdApi.InputMessageLocation(new TdApi.Location(location.getLatitude(), location.getLongitude(), location.getAccuracy())), true, Td.newSendOptions(), null);
      if (destroyKeyboard) {
        onDestroyCommandKeyboard();
      }
    }
  }

  private void getCustomCurrentLocation (final boolean destroyKeyboard, boolean byError, boolean byTimeout) {
    if (getChatId() == currentShareLocationChatId) {
      AlertDialog.Builder builder = new AlertDialog.Builder(context(), Theme.dialogTheme());
      builder.setTitle(Lang.getString(R.string.AppName));
      builder.setMessage(Lang.getString(R.string.DetectLocationError));
      builder.setPositiveButton(Lang.getOK(), (dialog, which) -> dialog.dismiss());
      builder.setNegativeButton(Lang.getString(R.string.ShareYouLocationUnableManually), (dialog, which) -> pickCustomCurrentLocation(destroyKeyboard));
      showAlert(builder);
    }
  }

  private void pickCustomCurrentLocation (final boolean destroyKeyboard) {
    MediaLayout mediaLayout = new MediaLayout(this);
    mediaLayout.init(MediaLayout.MODE_LOCATION, this);
    mediaLayout.show();
    // TODO run MediaLayout with only map available
  }

  private static final long LOCATION_MAX_WAIT_TIME = 3000L;
  private static final boolean USE_LAST_KNOWN_LOCATION = false;

  private void shareCurrentLocationViaManager (final boolean destroyKeyboard) {
    try {
      final LocationManager manager = (LocationManager) context().getSystemService(Context.LOCATION_SERVICE);

      final CancellableRunnable[] timeout = new CancellableRunnable[1];
      final boolean[] sent = new boolean[1];
      final android.location.LocationListener listener = new android.location.LocationListener() {
        @Override
        public void onLocationChanged (Location location) {
          timeout[0].cancel();
          try {
            manager.removeUpdates(this);
          } catch (SecurityException ignored) { }
            catch (Throwable t) {
            Log.w("removeUpdates failed. Probable resource leak", t);
          }
          if (!sent[0]) {
            sent[0] = true;
            shareCurrentLocation(destroyKeyboard, location);
          }
        }

        @Override
        public void onStatusChanged (String provider, int status, Bundle extras) { }

        @Override
        public void onProviderEnabled (String provider) { }

        @Override
        public void onProviderDisabled (String provider) { }
      };
      timeout[0] = new CancellableRunnable() {
        @Override
        public void act () {
          if (!sent[0]) {
            sent[0] = true;
            Location location = USE_LAST_KNOWN_LOCATION ? U.getLastKnownLocation(context(), true) : null;
            if (location != null) {
              shareCurrentLocation(destroyKeyboard, location);
            } else {
              getCustomCurrentLocation(destroyKeyboard, false, true);
            }
          }
        }
      };
      UI.post(timeout[0], LOCATION_MAX_WAIT_TIME);
      manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1, 0, listener);
      manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1, 0, listener);
    } catch (SecurityException ignored) {
      getCustomCurrentLocation(destroyKeyboard, true, false);
    } catch (Throwable t) {
      Log.w("Error occured", t);
      getCustomCurrentLocation(destroyKeyboard, true, false);
    }
  }

  @Override
  public void onDestroyCommandKeyboard () {
    clearScheduledKeyboard();
    closeCommandsKeyboardImpl(true, false);
    updateCommandButton(R.drawable.deproko_baseline_bots_command_26);
    if (commandsMessageId != 0) {
      botHelper.onDestroyKeyboard(commandsMessageId);
    }
    setCustomBotPlaceholder(null);
  }

  private String customBotPlaceholder;

  public void setCustomBotPlaceholder (@Nullable String customPlaceholder) {
    if (!StringUtils.equalsOrBothEmpty(this.customBotPlaceholder, customPlaceholder)) {
      this.customBotPlaceholder = customPlaceholder;
      updateInputHint();
    }
  }

  private String customCaptionPlaceholder;

  public void setCustomCaptionPlaceholder (@Nullable String customPlaceholder) {
    if (!StringUtils.equalsOrBothEmpty(this.customCaptionPlaceholder, customPlaceholder)) {
      this.customCaptionPlaceholder = customPlaceholder;
      updateInputHint();
    }
  }

  private String getCustomInputPlaceholder () {
    if (!StringUtils.isEmpty(customBotPlaceholder)) {
      return customBotPlaceholder;
    } else if (!StringUtils.isEmpty(customCaptionPlaceholder)) {
      return customCaptionPlaceholder;
    }
    return null;
  }

  @Override
  protected void onTranslationChanged (float newTranslationX) {
    context().reactionsOverlayManager().setControllerTranslationX((int) newTranslationX);
  }

  @Override
  public void onResizeCommandKeyboard (int size) {
    // updateButtonsY();
  }

  // Silent mode

  public int getHorizontalInputPadding () {
    return attachButtons.getVisibleChildrenWidth() + (tgx101ClipSwapped() ? Screen.dp(TGX101_SWAP_SMILEY_WIDTH) : 0) + (canSelectSender() && !tgx101InputCollapsed && !Settings.instance().tgx101InputSenderAvatar() ? Screen.dp(47) : 0);
  }

  // TGx101 (user 2026-10-11, approved mockup «Поле-ввода-кнопки», variant А): when more than one button besides the
  // clip and the microphone wants to be in the input (send as, bot commands / keyboard, silent, scheduled, camera), they
  // all go into one «⋯» with a drop-down menu — the field had shrunk to «Комм…». One such button stays as it is.

  private ImageView tgx101InputMore;
  private HapticMenuHelper tgx101InputMoreMenu;
  private final java.util.Map<View, Integer> tgx101InputWanted = new java.util.LinkedHashMap<>();
  private boolean tgx101InputCollapsed, tgx101InputApplying;

  private int tgx101InputVisibility (View view, int wanted) {
    if (!tgx101InputApplying) {
      tgx101InputWanted.put(view, wanted);
    }
    if (view == messageSenderButton && Settings.instance().tgx101InputSenderAvatar()) return wanted; // stays in the field
    return tgx101InputCollapsed ? View.GONE : wanted;
  }

  private boolean tgx101WantedVisible (View view) {
    Integer wanted = tgx101InputWanted.get(view);
    return wanted != null ? wanted == View.VISIBLE : view.getVisibility() == View.VISIBLE;
  }

  private boolean tgx101InputWants (View view) {
    Integer wanted = view != null ? tgx101InputWanted.get(view) : null;
    return wanted != null && wanted == View.VISIBLE;
  }

  private void tgx101CheckInputCollapse () {
    if (tgx101InputApplying || tgx101InputMore == null) {
      return;
    }
    int count = 0;
    boolean senderOwn = Settings.instance().tgx101InputSenderAvatar(); // the sender's avatar stays apart, not in «⋯»
    for (java.util.Map.Entry<View, Integer> entry : tgx101InputWanted.entrySet()) {
      if (entry.getValue() == View.VISIBLE && !(senderOwn && entry.getKey() == messageSenderButton)) count++;
    }
    boolean collapse = count >= 2;
    if (collapse == tgx101InputCollapsed) {
      return;
    }
    tgx101InputCollapsed = collapse;
    tgx101InputApplying = true;
    for (java.util.Map.Entry<View, Integer> entry : tgx101InputWanted.entrySet()) {
      entry.getKey().setVisibility(entry.getValue()); // through the override: GONE while collapsed, the wanted state after
    }
    tgx101InputApplying = false;
    tgx101InputMore.setVisibility(collapse ? View.VISIBLE : View.GONE);
    attachButtons.updatePivot();
    attachButtons.requestLayout();
    if (messageSenderButton != null) {
      messageSenderButton.checkPosition();
    }
    org.thunderdog.challegram.Tgx101Diag.mark("input ⋯: " + (collapse ? count + " buttons in one" : "buttons back"));
  }

  private List<HapticMenuHelper.MenuItem> tgx101InputMoreItems () {
    List<HapticMenuHelper.MenuItem> items = new ArrayList<>();
    if (tgx101InputWants(messageSenderButton) && canSelectSender() && !Settings.instance().tgx101InputSenderAvatar()) {
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_tgx101InputSendAs, Lang.getString(R.string.Tgx101InputSendAs), R.drawable.baseline_account_circle_24));
    }
    if (tgx101InputWants(commandButton)) {
      boolean commands = lastCmdResource == R.drawable.deproko_baseline_bots_command_26;
      items.add(new HapticMenuHelper.MenuItem(R.id.msg_command, Lang.getString(commands ? R.string.Tgx101InputBotCommands : R.string.Tgx101InputBotKeyboard), lastCmdResource != 0 ? lastCmdResource : R.drawable.deproko_baseline_bots_command_26));
    }
    if (silentButton != null && tgx101InputWants(silentButton)) {
      boolean silent = silentButton.getIsSilent();
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_silent, Lang.getString(silent ? R.string.Tgx101InputSound : R.string.Tgx101InputSilent), silent ? R.drawable.baseline_notifications_24 : R.drawable.baseline_notifications_off_24));
    }
    if (tgx101InputWants(scheduleButton)) {
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_viewScheduled, Lang.getString(R.string.Tgx101InputScheduled), R.drawable.baseline_date_range_24));
    }
    if (tgx101InputWants(cameraButton)) {
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_camera, Lang.getString(R.string.Tgx101InputCamera), R.drawable.deproko_baseline_camera_26));
    }
    hideCursorsForInputView();
    return items;
  }

  private boolean tgx101OnInputMoreItem (int id) {
    org.thunderdog.challegram.Tgx101Diag.mark("input ⋯: item " + Lang.getResourceEntryName(id));
    if (id == R.id.btn_tgx101InputSendAs) {
      openSetSenderPopup();
    } else if (id == R.id.msg_command && commandButton != null) {
      onClick(commandButton);
    } else if (id == R.id.btn_silent && silentButton != null) {
      onClick(silentButton);
    } else if (id == R.id.btn_viewScheduled && scheduleButton != null) {
      onClick(scheduleButton);
    } else if (id == R.id.btn_camera && cameraButton != null) {
      onClick(cameraButton);
    }
    return true;
  }

  // TGx101 (user 2026-10-20, AI variant 1): Telegram's AI over the text being written — fix, shorter, a style, a
  // translation or an own request. It runs on Telegram's servers; the text is replaced, «Bring the text back» undoes it

  private TdApi.FormattedText tgx101AiBefore;
  private boolean tgx101AiBusy;

  private boolean tgx101CanUseAi () {
    return Settings.instance().tgx101AiCompose() && inputView != null && !isSecretChat() && !inPreviewMode && inputView.getText().toString().trim().length() > 0;
  }

  private void tgx101ShowAiMenu () {
    if (!tgx101CanUseAi()) return;
    IntList ids = new IntList(7);
    StringList titles = new StringList(7);
    IntList icons = new IntList(7);
    ids.append(R.id.btn_tgx101AiFix); titles.append(R.string.Tgx101AiFix); icons.append(R.drawable.baseline_check_24);
    ids.append(R.id.btn_tgx101AiShorten); titles.append(R.string.Tgx101AiShorten); icons.append(R.drawable.baseline_format_text_24);
    TdApi.TextCompositionStyle[] styles = tdlib.tgx101AiStyles;
    if (styles != null && styles.length > 0) {
      ids.append(R.id.btn_tgx101AiStyle); titles.append(R.string.Tgx101AiStyle); icons.append(R.drawable.baseline_palette_24);
    }
    ids.append(R.id.btn_tgx101AiTranslate); titles.append(R.string.Tgx101AiTranslate); icons.append(R.drawable.baseline_translate_24);
    ids.append(R.id.btn_tgx101AiPrompt); titles.append(R.string.Tgx101AiPrompt); icons.append(R.drawable.baseline_edit_24);
    if (tgx101AiBefore != null) {
      ids.append(R.id.btn_tgx101AiUndo); titles.append(R.string.Tgx101AiUndo); icons.append(R.drawable.baseline_undo_24);
    }
    showOptions(org.thunderdog.challegram.data.Tgx101OwnAi.mode() == org.thunderdog.challegram.data.Tgx101OwnAi.MODE_ALWAYS_OWN && org.thunderdog.challegram.data.Tgx101OwnAi.isReady() ? Lang.getString(R.string.Tgx101OwnAiInfo, org.thunderdog.challegram.data.Tgx101OwnAi.displayName(context(), org.thunderdog.challegram.data.Tgx101OwnAi.providerId())) : Lang.getString(R.string.Tgx101AiInfo), ids.get(), titles.get(), null, icons.get(), (itemView, id) -> {
      final TdApi.FormattedText text = inputView.getOutputText(false);
      if (id == R.id.btn_tgx101AiFix) {
        tgx101RunAi(new TdApi.FixTextWithAi(text), "fix");
      } else if (id == R.id.btn_tgx101AiShorten) {
        tgx101RunAiPrompt(text, "Сократи этот текст, сохрани смысл и язык. Верни только текст.", "shorter");
      } else if (id == R.id.btn_tgx101AiStyle) {
        tgx101PickAiStyle(text);
      } else if (id == R.id.btn_tgx101AiTranslate) {
        tgx101PickAiLanguage(text);
      } else if (id == R.id.btn_tgx101AiPrompt) {
        openInputAlert(Lang.getString(R.string.Tgx101AiPrompt), Lang.getString(R.string.Tgx101AiPromptHint), R.string.Done, R.string.Cancel, null, (inputGroup, result) -> {
          if (StringUtils.isEmpty(result.trim())) return false;
          tgx101RunAiPrompt(text, result.trim(), "prompt");
          return true;
        }, true);
      } else if (id == R.id.btn_tgx101AiUndo && tgx101AiBefore != null) {
        tgx101SetInputText(tgx101AiBefore);
        tgx101AiBefore = null;
      }
      return true;
    });
  }

  private void tgx101PickAiStyle (TdApi.FormattedText text) {
    TdApi.TextCompositionStyle[] styles = tdlib.tgx101AiStyles;
    if (styles == null || styles.length == 0) return;
    int count = Math.min(styles.length, 12);
    int[] ids = new int[count];
    String[] titles = new String[count];
    for (int i = 0; i < count; i++) {
      ids[i] = i + 1;
      titles[i] = !StringUtils.isEmpty(styles[i].title) ? styles[i].title : styles[i].name;
    }
    showOptions(Lang.getString(R.string.Tgx101AiStyle), ids, titles, null, null, (itemView, id) -> {
      if (id >= 1 && id <= count) {
        tgx101RunAi(new TdApi.ComposeTextWithAi(text, "", styles[id - 1].name, false), "style " + styles[id - 1].name);
      }
      return true;
    });
  }

  private void tgx101PickAiLanguage (TdApi.FormattedText text) {
    final String[] codes = {"en", "ru", "uk", "de", "pl", "es", "fr", "it", "tr", "zh"};
    String[] titles = new String[codes.length];
    int[] ids = new int[codes.length];
    for (int i = 0; i < codes.length; i++) {
      ids[i] = i + 1;
      java.util.Locale locale = new java.util.Locale(codes[i]);
      String name = locale.getDisplayLanguage(java.util.Locale.getDefault());
      titles[i] = name.isEmpty() ? codes[i] : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }
    showOptions(Lang.getString(R.string.Tgx101AiTranslate), ids, titles, null, null, (itemView, id) -> {
      if (id >= 1 && id <= codes.length) {
        tgx101RunAi(new TdApi.ComposeTextWithAi(text, codes[id - 1], "", false), "translate " + codes[id - 1]);
      }
      return true;
    });
  }

  private void tgx101RunAiPrompt (TdApi.FormattedText text, String prompt, String what) {
    TdApi.InputRichMessage message = new TdApi.InputRichMessage(new TdApi.RichMessageSourceMarkdown(text.text, new TdApi.InputRichMessageMedia[0]), false, false);
    tgx101RunAi(new TdApi.ComposeRichMessageWithAi(message, "", "", prompt, false), what);
  }

  private void tgx101RunAi (TdApi.Function<?> function, String what) {
    if (tgx101AiBusy) return;
    tgx101AiBusy = true;
    final TdApi.FormattedText before = inputView.getOutputText(false);
    org.thunderdog.challegram.Tgx101Diag.mark("ai: " + what + ", " + before.text.length() + " chars");
    UI.showToast(R.string.Tgx101AiWorking, android.widget.Toast.LENGTH_SHORT);
    org.thunderdog.challegram.data.Tgx101OwnAi.send(tdlib, function, object -> runOnUiThreadOptional(() -> {
      tgx101AiBusy = false;
      TdApi.FormattedText result = null;
      switch (object.getConstructor()) {
        case TdApi.FormattedText.CONSTRUCTOR:
          result = (TdApi.FormattedText) object;
          break;
        case TdApi.FixedText.CONSTRUCTOR:
          result = ((TdApi.FixedText) object).text;
          break;
        case TdApi.RichMessage.CONSTRUCTOR:
          result = org.thunderdog.challegram.data.Tgx101RichMessage.toText((TdApi.RichMessage) object);
          break;
        case TdApi.Error.CONSTRUCTOR: {
          String error = ((TdApi.Error) object).message;
          org.thunderdog.challegram.Tgx101Diag.mark("ai: " + what + " failed — " + error);
          UI.showToast(error != null && error.contains("PREMIUM") ? Lang.getString(R.string.Tgx101AiPremium) : Lang.getString(R.string.Tgx101AiFailed, TD.toErrorString(object)), android.widget.Toast.LENGTH_LONG);
          return;
        }
      }
      if (result == null || StringUtils.isEmpty(result.text) || inputView == null) return;
      tgx101AiBefore = before;
      tgx101SetInputText(result);
      org.thunderdog.challegram.Tgx101Diag.mark("ai: " + what + " done, " + result.text.length() + " chars");
      UI.showToast(R.string.Tgx101AiDone, android.widget.Toast.LENGTH_SHORT);
    }));
  }

  private void tgx101SetInputText (TdApi.FormattedText text) {
    if (inputView == null) return;
    inputView.setInput(TD.toCharSequence(text), true, true);
  }

  /** TGx101 (user 2026-10-20 15:57 «спускаешься вниз чата — закреп спускается вместе с чатом»): the pinned row follows the chat */
  public void tgx101PinnedFollow (long messageId) {
    if (pinnedMessagesBar != null) pinnedMessagesBar.tgx101FollowChat(messageId);
  }

  private void updateSilentButton (boolean visible) {
    if (Config.NEED_SILENT_BROADCAST) {
      if (silentButton.setVisible(visible)) {
        attachButtons.updatePivot();
      }
      if (visible) {
        silentButton.forceState(tdlib.chatDefaultDisableNotifications(getChatId()));
      }
    }
  }

  public boolean obtainSilentMode () {
    return tdlib.chatDefaultDisableNotifications(getChatId());
  }

  // pinned messages

  // TGx101 (user 2026-11-20 «выбор фона должен иметь выбор прямо из меню»): ⋮ → «Chat wallpaper» opens the theme sheet
  private @Nullable Tgx101ChatThemeSheet tgx101ThemeSheet;

  private void tgx101ShowChatBackgroundOptions () {
    if (tgx101ThemeSheet != null) return;
    org.thunderdog.challegram.Tgx101Diag.mark("chat theme sheet: open");
    tgx101ThemeSheet = Tgx101ChatThemeSheet.show(this, getChatId(), () -> tgx101ThemeSheet = null);
  }

  /** TGx101: a wallpaper from the list set for this one chat (for yourself or, with Premium, for both) */
  void tgx101SetChatWallpaper (long chatId, TGBackground wallpaper, boolean onlyForSelf) {
    if (wallpaper == null || wallpaper.isEmpty()) {
      tdlib.send(new TdApi.DeleteChatBackground(chatId, false), tdlib.typedOkHandler());
      return;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("chat wallpaper: " + (wallpaper.isCustom() ? "custom" : wallpaper.isFill() ? "fill" : "remote") + (onlyForSelf ? "" : ", both"));
    TdApi.BackgroundType type = tgx101PlainColors(wallpaper.getType());
    if (wallpaper.isCustom() && wallpaper.tgx101CustomPath() != null) {
      tdlib.send(new TdApi.SetChatBackground(chatId, new TdApi.InputBackgroundLocal(new TdApi.InputFileLocal(wallpaper.tgx101CustomPath())), new TdApi.BackgroundTypeWallpaper(false, false), 0, onlyForSelf), tdlib.typedOkHandler());
    } else if (wallpaper.isFill()) {
      tdlib.send(new TdApi.SetChatBackground(chatId, null, type, 0, onlyForSelf), tdlib.typedOkHandler());
    } else {
      tdlib.send(new TdApi.SearchBackground(wallpaper.getName()), (background, error) -> {
        if (background == null) {
          UI.showError(error);
          return;
        }
        tdlib.send(new TdApi.SetChatBackground(chatId, new TdApi.InputBackgroundRemote(background.id), type != null ? type : background.type, 0, onlyForSelf), tdlib.typedOkHandler());
      });
    }
  }

  /**
   * TGx101 (user 2026-11-20 «не могу сменить фон, ошибка», journal: «#400 Invalid solid fill color value»): the app keeps
   * colours with their opacity (0xFF……), the server takes the colour alone (24 bits) — a fill goes without it
   */
  private static @Nullable TdApi.BackgroundType tgx101PlainColors (@Nullable TdApi.BackgroundType type) {
    if (type instanceof TdApi.BackgroundTypePattern) {
      TdApi.BackgroundTypePattern p = (TdApi.BackgroundTypePattern) type;
      TdApi.BackgroundType fill = tgx101PlainColors(new TdApi.BackgroundTypeFill(p.fill));
      return new TdApi.BackgroundTypePattern(((TdApi.BackgroundTypeFill) fill).fill, p.intensity, p.isInverted, p.isMoving);
    }
    if (!(type instanceof TdApi.BackgroundTypeFill)) return type;
    TdApi.BackgroundFill fill = ((TdApi.BackgroundTypeFill) type).fill;
    TdApi.BackgroundFill plain = fill;
    if (fill instanceof TdApi.BackgroundFillSolid) {
      plain = new TdApi.BackgroundFillSolid(((TdApi.BackgroundFillSolid) fill).color & 0xFFFFFF);
    } else if (fill instanceof TdApi.BackgroundFillGradient) {
      TdApi.BackgroundFillGradient g = (TdApi.BackgroundFillGradient) fill;
      plain = new TdApi.BackgroundFillGradient(g.topColor & 0xFFFFFF, g.bottomColor & 0xFFFFFF, g.rotationAngle);
    } else if (fill instanceof TdApi.BackgroundFillFreeformGradient) {
      int[] colors = ((TdApi.BackgroundFillFreeformGradient) fill).colors.clone();
      for (int i = 0; i < colors.length; i++) colors[i] &= 0xFFFFFF;
      plain = new TdApi.BackgroundFillFreeformGradient(colors);
    }
    return new TdApi.BackgroundTypeFill(plain);
  }

  // TGx101 (user 2026-10-06): «Save» on a photo / video / file that isn't downloaded yet — download, then save as usual
  private void tgx101DownloadAndSave (TGMessage message) {
    tgx101DownloadAndSave(message.getChatId(), message.getAllMessages());
  }

  private void tgx101DownloadAndSave (final long chatId, TdApi.Message[] all) {
    java.util.List<Integer> fileIds = new java.util.ArrayList<>();
    for (TdApi.Message m : all) {
      TdApi.File file = TD.getFile(m);
      if (file != null) fileIds.add(file.id);
    }
    if (fileIds.isEmpty()) return;
    UI.showToast(R.string.Tgx101Downloading, android.widget.Toast.LENGTH_SHORT);
    final long[] messageIds = new long[all.length];
    for (int i = 0; i < all.length; i++) messageIds[i] = all[i].id;
    final java.util.concurrent.atomic.AtomicInteger left = new java.util.concurrent.atomic.AtomicInteger(fileIds.size());
    final java.util.concurrent.atomic.AtomicBoolean failed = new java.util.concurrent.atomic.AtomicBoolean();
    for (int fileId : fileIds) {
      tdlib.send(new TdApi.DownloadFile(fileId, 32, 0, 0, true), (file, error) -> {
        if (error != null || file == null || !file.local.isDownloadingCompleted) failed.set(true);
        if (left.decrementAndGet() > 0) return;
        if (failed.get()) {
          UI.showToast(R.string.Tgx101DownloadFailed, android.widget.Toast.LENGTH_SHORT);
          return;
        }
        // fresh copies of the messages carry the downloaded files
        tdlib.send(new TdApi.GetMessages(chatId, messageIds), (messages, error2) -> {
          if (messages == null) return;
          java.util.List<TdApi.Message> list = new java.util.ArrayList<>();
          for (TdApi.Message m : messages.messages) if (m != null) list.add(m);
          java.util.List<TD.DownloadedFile> files = TD.getDownloadedFiles(tdlib, list.toArray(new TdApi.Message[0]));
          runOnUiThreadOptional(() -> {
            if (!files.isEmpty()) TD.saveFiles(context(), files);
          });
        });
      });
    }
  }

  // TGx101: «More…» items for the compact menu, shown inside it (the screen behind stays dimmed, no second window)
  private void tgx101LoadMore (TGMessage selectedMessage, TdApi.ChatMember selectedMessageSender, Tgx101MessageMenu.MoreCallback callback) {
    IntList ids = new IntList(3);
    IntList icons = new IntList(3);
    StringList strings = new StringList(3);
    final long chatId = selectedMessage.getChatId();
    RunnableData<TdApi.ChatMember> build = (member) -> {
      Object tag = MessageView.fillMessageOptions(this, selectedMessage, member, ids, icons, strings, true);
      if (tag == null) {
        // TGx101 (user 2026-10-06 10:50, log): «Save» moved under «More…» got no downloaded files (the More list is
        // built with isMore = true, which skips them) and silently did nothing — take them from the full list
        tag = MessageView.fillMessageOptions(this, selectedMessage, member, new IntList(4), new IntList(4), new StringList(4), false);
      }
      tgx101AddMoreActions(ids, icons, strings);
      java.util.List<OptionItem> items = new java.util.ArrayList<>();
      int[] idArray = ids.get(), iconArray = icons.get();
      String[] stringArray = strings.get();
      for (int i = 0; i < idArray.length; i++) {
        items.add(new OptionItem(idArray[i], stringArray[i], idArray[i] == R.id.btn_messageDelete ? OptionColor.RED : OptionColor.NORMAL, iconArray[i]));
      }
      callback.onMoreLoaded(items, newMessageOptionDelegate(selectedMessage, member, tag));
    };
    if (ChatId.isMultiChat(chatId) && !tdlib.isChannel(chatId) && TD.isAdmin(tdlib.chatStatus(chatId)) && Td.getSenderId(selectedMessage.getMessage().senderId) != chatId) {
      tdlib.send(new TdApi.GetChatMember(chatId, selectedMessage.getMessage().senderId), (otherMember, error) -> runOnUiThreadOptional(() -> {
        if (!selectedMessage.isDestroyed()) {
          build.runWithData(otherMember);
        }
      }));
    } else {
      build.runWithData(selectedMessageSender);
    }
  }

  // TGx101: «More…» = the actions the user moved there (MagiX → message menu) + Telegram X's own extra ones
  private void tgx101AddMoreActions (IntList ids, IntList icons, StringList strings) {
    java.util.List<OptionItem> moved = Tgx101MessageMenu.takePendingMore();
    int[] oldIds = ids.get(), oldIcons = icons.get();
    String[] oldStrings = strings.get();
    ids.clear();
    icons.clear();
    strings.clear();
    java.util.HashSet<Integer> added = new java.util.HashSet<>();
    for (OptionItem item : moved) {
      if (added.add(item.id)) {
        ids.append(item.id);
        icons.append(item.icon);
        strings.append(item.name.toString());
      }
    }
    for (int i = 0; i < oldIds.length; i++) {
      if (Tgx101MessageMenu.isShownInMenu(oldIds[i]) || !added.add(oldIds[i])) continue; // already in the menu itself
      ids.append(oldIds[i]);
      icons.append(oldIcons[i]);
      strings.append(oldStrings[i]);
    }
  }

  private void pinUnpinMessage (TGMessage m, boolean pin) {
    long chatId = m.getMessage().chatId;
    if (chatId == 0) {
      return;
    }
    if (!pin) {
      m.iterate(message -> {
        if (message.isPinned != pin) {
          TdApi.Function<TdApi.Ok> function = pin ?
            new TdApi.PinChatMessage(getChatId(), message.id, false, false) :
            new TdApi.UnpinChatMessage(getChatId(), message.id);
          tdlib.send(function, tdlib.typedOkHandler());
        }
      }, false);
      return;
    }
    if (tdlib.isSelfChat(getChatId())) {
      tdlib.send(new TdApi.PinChatMessage(chatId, m.getSmallestId(), false, false), tdlib.typedOkHandler());
      return;
    }
    int hintRes;
    ListItem item;
    switch (ChatId.getType(chatId)) {
      case TdApi.ChatTypePrivate.CONSTRUCTOR:
      case TdApi.ChatTypeSecret.CONSTRUCTOR: {
        hintRes = R.string.PinMessageInChat;
        item = new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_notifyMembers, 0, Lang.getStringBold(R.string.PinMessageOther, tdlib.chatTitle(chatId, false, true)), true);
        break;
      }
      case TdApi.ChatTypeBasicGroup.CONSTRUCTOR:
      case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
        boolean isChannel = tdlib.isChannel(getChatId());
        hintRes = isChannel ? R.string.PinMessageInThisChannel : R.string.PinMessageInThisGroup;
        item = new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_notifyMembers, 0, isChannel ? R.string.PinNotify2 : R.string.PinNotify, true);
        break;
      }
      default:
        throw new RuntimeException();
    }
    showSettings(new SettingsWrapBuilder(R.id.btn_messagePin)
      .addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, hintRes)
      ).setIntDelegate((id, result) -> {
        boolean checkbox = result.get(R.id.btn_notifyMembers) != 0;
        boolean isUserChat = ChatId.isUserChat(chatId);
        boolean disableNotification = !isUserChat && !checkbox;
        boolean onlyForSelf = isUserChat && !checkbox;
        tdlib.send(new TdApi.PinChatMessage(chatId, m.getSmallestId(), disableNotification, onlyForSelf), tdlib.typedOkHandler());
      })
    .setRawItems(new ListItem[] {item}).setSaveStr(R.string.Pin));
  }

  public void showHidePinnedMessage (boolean show, @Nullable TdApi.Message message) {
    if (show) {
      pinnedMessagesBar.setCollapseButtonVisible(false);
      pinnedMessagesBar.setContextChatId(getChatId() != getHeaderChatId() ? getHeaderChatId() : 0);
      pinnedMessagesBar.setMessage(tdlib, message);
    }
    topBar.setItemVisible(pinnedMessagesItem, show, isFocused());
    tgx101RefreshPinnedExtra(); // the translation button: the pinned capsule makes room or gives it back
  }

  public void showHidePinnedMessages (boolean show, MessageListManager messageList) {
    if (arePinnedMessages()) {
      if (!show)
        navigateBack();
      return;
    }
    if (show) {
      pinnedMessagesBar.setCollapseButtonVisible(true);
      pinnedMessagesBar.setContextChatId(getChatId() != getHeaderChatId() ? getHeaderChatId() : 0);
      pinnedMessagesBar.setMessageList(messageList);
    }
    topBar.setItemVisible(pinnedMessagesItem, show, isFocused());
    tgx101RefreshPinnedExtra(); // the translation button: the pinned capsule makes room or gives it back
  }

  private void dismissPinnedMessage () {
    if (!canPinAnyMessage(false)) { // Just hide locally.
      manager.dismissPinnedMessage();
      return;
    }
    int pinnedCount = manager.getPinnedMessageCount();
    if (pinnedCount == ListManager.COUNT_UNKNOWN) {
      return;
    }
    showOptions(new Options.Builder()
      .info(pinnedCount > 1 ? Lang.pluralBold(R.string.UnpinXMessages, pinnedCount) : null)
      .item(canPinAnyMessage(false) ? new OptionItem.Builder()
        .id(R.id.btn_unpinMessage)
        .name(Lang.getString(pinnedCount == 1 ? R.string.UnpinMessage : R.string.UnpinMessagesConfirm))
        .color(OptionColor.RED)
        .icon(R.drawable.deproko_baseline_pin_undo_24)
        .build() : null
      )
      .item(!isSelfChat() ? new OptionItem.Builder()
        .id(R.id.btn_dismissForSelf)
        .name(R.string.HideForYourself)
        .icon(R.drawable.baseline_close_24)
        .build() : null)
      .cancelItem()
      .build(),
      (itemView, id) -> {
        if (id == R.id.btn_unpinMessage) {
          tdlib.send(tgx101InForumTopic() ? new TdApi.UnpinAllForumTopicMessages(getChatId(), ((TdApi.MessageTopicForum) getMessageTopicId()).forumTopicId) : new TdApi.UnpinAllChatMessages(getChatId()), tdlib.typedOkHandler());
        } else if (id == R.id.btn_dismissForSelf) {
          manager.dismissPinnedMessage();
        }
        return true;
      }
    );
  }

  public void onMessageChanged (long chatId, long messageId, TdApi.MessageContent content) {
    if (isEditingMessage() && editContext.checkMessage(chatId, messageId)) {
      if (!editContext.messageProperties.canBeEdited) {
        closeEdit(false);
      } else {
        TdApi.MessageContent oldContent = editContext.message.content;
        editContext.message.content = content;
        updateReplyBarVisibility(true);
        // This is required because we work with a reference from TGMessage, not a copy.
        editContext.message.content = oldContent;
      }
    }
  }

  public void onInlineTranslationChanged (long chatId, long messageId, TdApi.FormattedText text) {

  }

  public void onMessagesDeleted (long chatId, long[] messageIds) {
    if (isEditingMessage() && editContext.getExistingMessage().chatId == chatId && ArrayUtils.indexOf(messageIds, editContext.getExistingMessage().id) != -1) {
      closeEdit(false);
    }
  }

  @Override
  public void onMessageThreadReplyCountChanged (long chatId, TdApi.MessageTopic topicId, int replyCount) {
    if (messageThread != null && messageThread.belongsTo(chatId, topicId)) {
      updateMessageThreadSubtitle();
    }
  }

  @Override
  public void onMessageThreadReadInbox (long chatId, TdApi.MessageTopic topicId, long lastReadInboxMessageId, int remainingUnreadCount) {
    if (messageThread != null && messageThread.belongsTo(chatId, topicId)) {
      updateCounters(true);
    }
  }

  @Override
  public void onMessageThreadDeleted (long chatId, TdApi.MessageTopic topicId) {
    if (messageThread != null && messageThread.belongsTo(chatId, topicId)) {
      forceFastAnimationOnce();
      navigateBack();
    }
  }

  // Live location

  private View liveLocationView;
  private CollapseListView.Item liveLocationItem;
  private LiveLocationHelper liveLocation;

  @Override
  public boolean onBeforeVisibilityStateChanged (LiveLocationHelper helper, boolean isVisible, boolean willAnimate) {
    return isFocused();
  }

  @Override
  public void onAfterVisibilityStateChanged (LiveLocationHelper helper, boolean isVisible, boolean willAnimate) {

  }

  @Override
  public void onApplyVisibility (LiveLocationHelper helper, boolean isVisible, float visibilityFactor, boolean finished) {
    topBar.forceItemVisibility(liveLocationItem, isVisible, visibilityFactor);
  }

  // TGx101 (user 2026-10-11, approved mockup «Перевод-чата»): the translated chat's bar — «Show original», then
  // «Translate to …» in the same chat; ⋮ — another language or hide it. Never offered on its own.

  private org.thunderdog.challegram.component.chat.Tgx101TranslateBarView tgx101TranslateBar;
  private CollapseListView.Item tgx101TranslateItem;
  private boolean tgx101TranslateBarOffered, tgx101TranslateBarHidden;
  private String tgx101LastChatTranslateLanguage;

  // TGx101 (approved mockup «Плашка перевода», 3; user 2026-10-18 — the behaviour written out and agreed in the chat)
  private @Nullable org.thunderdog.challegram.component.chat.Tgx101TranslateButton tgx101TrButton;
  private @Nullable TextView tgx101TrTip;
  private @Nullable Runnable tgx101TrTipHide;
  private boolean tgx101TrWasShown;

  private void tgx101AddTranslateButton (Context context) {
    if (!Settings.instance().useFloatingInput()) return; // the old bar keeps the old look
    int size = Screen.dp(org.thunderdog.challegram.component.chat.Tgx101TranslateButton.SIZE_DP);
    tgx101TrButton = new org.thunderdog.challegram.component.chat.Tgx101TranslateButton(context);
    if (tgx101Veil) {
      tgx101TrButton.setFlat(true);
      tgx101TrButton.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(48f), ViewGroup.LayoutParams.MATCH_PARENT));
    }
    RelativeLayout.LayoutParams bp = new RelativeLayout.LayoutParams(size, size);
    bp.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    bp.addRule(Lang.rtl() ? RelativeLayout.ALIGN_PARENT_LEFT : RelativeLayout.ALIGN_PARENT_RIGHT);
    bp.leftMargin = bp.rightMargin = Screen.dp(FLOATING_INPUT_SIDE);
    if (!tgx101Veil) tgx101TrButton.setLayoutParams(bp);
    tgx101TrButton.setContentDescription(Lang.getString(R.string.TranslateWholeChat));
    Views.setClickable(tgx101TrButton);
    tgx101TrButton.setOnClickListener(v -> {
      tgx101HideTranslateTip();
      tgx101ToggleChatTranslation(true);
    });
    tgx101TrButton.setOnLongClickListener(v -> {
      tgx101HideTranslateTip();
      tgx101ShowTranslateBarOptions();
      return true;
    });
    addThemeInvalidateListener(tgx101TrButton);
    if (!tgx101Veil) contentView.addView(tgx101TrButton); // the veil mode puts it into the header's menu (fillMenuItems)

    tgx101TrTip = new TextView(context);
    tgx101TrTip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
    tgx101TrTip.setTextColor(0xffffffff);
    tgx101TrTip.setPadding(Screen.dp(11f), Screen.dp(7f), Screen.dp(11f), Screen.dp(7f));
    android.graphics.drawable.GradientDrawable tipBg = new android.graphics.drawable.GradientDrawable();
    tipBg.setColor(0xee1d2733);
    tipBg.setCornerRadius(Screen.dp(10f));
    tgx101TrTip.setBackground(tipBg);
    tgx101TrTip.setMaxWidth(Screen.dp(260f));
    tgx101TrTip.setVisibility(View.GONE);
    RelativeLayout.LayoutParams tp = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    tp.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    tp.addRule(Lang.rtl() ? RelativeLayout.ALIGN_PARENT_LEFT : RelativeLayout.ALIGN_PARENT_RIGHT);
    tp.leftMargin = tp.rightMargin = Screen.dp(FLOATING_INPUT_SIDE);
    tgx101TrTip.setLayoutParams(tp);
    contentView.addView(tgx101TrTip);
    if (messagesView != null) {
      messagesView.addOnScrollListener(new RecyclerView.OnScrollListener() {
        @Override
        public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
          if (dy != 0 && tgx101TrTip != null && tgx101TrTip.getVisibility() == View.VISIBLE && tgx101TrTip.getTag() == null) tgx101HideTranslateTip();
        }
      });
    }
  }

  /** the pinned capsule came or went after the button did (user's video 2026-10-18 22:44: the button lay over it) */
  private void tgx101RefreshPinnedExtra () {
    if (tgx101TrButton == null) return;
    boolean pinned = pinnedMessagesBar != null && topBar.isVisible(pinnedMessagesItem);
    tgx101SetPinnedRightExtra(tgx101TrButton.isShown2() && pinned ? Screen.dp(org.thunderdog.challegram.component.chat.Tgx101TranslateButton.SIZE_DP + 6f) : 0, isFocused());
    tgx101PlaceTranslateButton();
  }

  /** at the pinned capsule's height when there is one, else right under the header's bars */
  private void tgx101PlaceTranslateButton () {
    if (tgx101TrButton == null || topBar == null) return;
    int size = Screen.dp(org.thunderdog.challegram.component.chat.Tgx101TranslateButton.SIZE_DP);
    if (tgx101Veil) { // the button is in the header: only its tip goes, right under the header's rows
      if (tgx101TrTip != null) tgx101TrTip.setTranslationY(topBar.getTop() + topBar.getTotalVisualHeight() + Screen.dp(6f));
      return;
    }
    float y;
    if (pinnedMessagesBar != null && topBar.isVisible(pinnedMessagesItem) && pinnedMessagesBar.getVisibility() == View.VISIBLE) {
      int h = Math.min(pinnedMessagesBar.getHeight(), Screen.dp(52f));
      y = topBar.getTop() + pinnedMessagesBar.getTranslationY() + (h - size) / 2f;
    } else {
      y = topBar.getTop() + topBar.getTotalVisualHeight() + Screen.dp(6f);
    }
    if (tgx101TrButton.getTranslationY() != y) tgx101TrButton.setTranslationY(y);
    if (tgx101TrTip != null) tgx101TrTip.setTranslationY(y + size + Screen.dp(6f));
  }

  private void tgx101UpdateTranslateButton (boolean visible, @Nullable String language, boolean animated) {
    if (tgx101TrButton == null) return;
    boolean show = visible && tgx101TranslateUndo == null && !inSearchMode() && !inSelectMode();
    tgx101TrButton.setState(language != null ? org.thunderdog.challegram.component.chat.Tgx101TranslateButton.STATE_ON : org.thunderdog.challegram.component.chat.Tgx101TranslateButton.STATE_OFFER);
    tgx101PlaceTranslateButton();
    tgx101TrButton.setShown(show, animated && isFocused());
    tgx101UpdateHeaderRoom();
    boolean pinned = pinnedMessagesBar != null && topBar.isVisible(pinnedMessagesItem);
    tgx101SetPinnedRightExtra(show && pinned ? Screen.dp(org.thunderdog.challegram.component.chat.Tgx101TranslateButton.SIZE_DP + 6f) : 0, animated && isFocused());
    if (tgx101TranslateUndo != null) {
      // «Hidden · Bring back», a tap brings it back
      final Runnable undo = tgx101TranslateUndo;
      tgx101ShowTranslateTip(Lang.getString(R.string.Tgx101TranslateHiddenUndo), 4000, v -> {
        if (tgx101TranslateUndo == undo) {
          tgx101TranslateUndo = null;
          undo.run();
        }
      });
    } else if (show && !tgx101TrWasShown && language == null && chat != null) {
      // the first time in this chat: «The chat is in English. Translate?» for 3 s
      String key = "tgx101_tr_tip_" + tdlib.id() + "_" + chat.id;
      if (!Settings.instance().pmc().getBoolean(key, false)) {
        Settings.instance().pmc().putBoolean(key, true);
        String name = tgx101DetectedLanguage != null ? Lang.getLanguageName(tgx101DetectedLanguage, tgx101DetectedLanguage) : null;
        tgx101ShowTranslateTip(name != null ? Lang.getString(R.string.Tgx101TranslateTipOffer, name.toLowerCase()) : Lang.getString(R.string.Tgx101TranslateTipOfferAny), 3000, null);
      }
    } else if (!show && tgx101TrTip != null && tgx101TrTip.getTag() == null) {
      tgx101HideTranslateTip();
    }
    tgx101TrWasShown = show;
  }

  private void tgx101ShowTranslateTip (String text, long duration, @Nullable View.OnClickListener click) {
    if (tgx101TrTip == null) return;
    tgx101TrTip.setText(text);
    tgx101TrTip.setTag(click != null ? Boolean.TRUE : null); // an «undo» tip doesn't go on scroll
    tgx101TrTip.setOnClickListener(click != null ? v -> {
      tgx101HideTranslateTip();
      click.onClick(v);
    } : v -> tgx101HideTranslateTip());
    tgx101PlaceTranslateButton();
    tgx101TrTip.animate().cancel();
    if (tgx101TrTip.getVisibility() != View.VISIBLE) {
      tgx101TrTip.setAlpha(0f);
      tgx101TrTip.setVisibility(View.VISIBLE);
    }
    tgx101TrTip.animate().alpha(1f).setDuration(180).start();
    if (tgx101TrTipHide != null) tgx101TrTip.removeCallbacks(tgx101TrTipHide);
    tgx101TrTipHide = this::tgx101HideTranslateTip;
    tgx101TrTip.postDelayed(tgx101TrTipHide, duration);
  }

  private void tgx101HideTranslateTip () {
    if (tgx101TrTip == null || tgx101TrTip.getVisibility() != View.VISIBLE) return;
    if (tgx101TrTipHide != null) tgx101TrTip.removeCallbacks(tgx101TrTipHide);
    tgx101TrTip.setTag(null);
    tgx101TrTip.animate().cancel();
    tgx101TrTip.animate().alpha(0f).setDuration(200).withEndAction(() -> {
      if (tgx101TrTip != null && tgx101TrTip.getAlpha() == 0f) tgx101TrTip.setVisibility(View.GONE);
    }).start();
  }

  private void tgx101ToggleChatTranslation (boolean fromBar) {
    String current = manager.getWholeChatTranslateLanguage();
    if (current != null) {
      tgx101LastChatTranslateLanguage = current;
      manager.setWholeChatTranslateLanguage(null);
      tgx101TranslateBarOffered = fromBar; // from the bar it stays, offering to translate back
    } else {
      manager.setWholeChatTranslateLanguage(tgx101LastChatTranslateLanguage != null ? tgx101LastChatTranslateLanguage : Lang.getDefaultLanguageToTranslateV2(null));
      tgx101TranslateBarHidden = false;
      if (chat != null) Settings.instance().setTgx101ChatTranslationRefused(tdlib.id(), chat.id, false); // asked for it: offered again
    }
    org.thunderdog.challegram.Tgx101Diag.mark("chat translation: " + (current != null ? "off" : "on") + (fromBar ? " (bar)" : " (menu)"));
    tgx101CheckTranslateBar(true);
    if (current == null && fromBar && tgx101TrButton != null) {
      String name = tgx101DetectedLanguage != null ? Lang.getLanguageName(tgx101DetectedLanguage, tgx101DetectedLanguage) : null;
      tgx101ShowTranslateTip(name != null ? Lang.getString(R.string.Tgx101TranslateTipDone, name.toLowerCase()) : Lang.getString(R.string.Tgx101TranslateTipDoneAny), 2500, null);
    }
  }

  private void tgx101CheckTranslateBar (boolean animated) {
    if (tgx101TranslateBar == null || tgx101TranslateItem == null) {
      return;
    }
    String language = manager.getWholeChatTranslateLanguage();
    boolean visible = needActionBar() && !tgx101TranslateBarHidden && (language != null || tgx101TranslateBarOffered);
    if (tgx101TrButton != null) {
      // (approved mockup «Плашка перевода», 3) the round button at the top right; the full-width bar stays unused
      topBar.setItemVisible(tgx101TranslateItem, false, false);
      tgx101UpdateTranslateButton(visible, language, animated);
      return;
    }
    if (visible) {
      if (tgx101TranslateUndo != null) {
        tgx101TranslateBar.setText(Lang.getString(R.string.Tgx101TranslateUndo));
      } else if (language != null) {
        tgx101TranslateBar.setText(Lang.getString(R.string.TranslateWholeChatOff));
      } else {
        String target = tgx101LastChatTranslateLanguage != null ? tgx101LastChatTranslateLanguage : Lang.getDefaultLanguageToTranslateV2(null);
        String name = Lang.getLanguageName(target, target);
        tgx101TranslateBar.setText(Lang.getString(R.string.Tgx101TranslateChatTo, name != null ? name.toLowerCase() : ""));
      }
    }
    topBar.setItemVisible(tgx101TranslateItem, visible, animated && isFocused());
  }

  // TGx101 (user 2026-10-17): offered on its own, as in the official app, when the last messages are in another
  // language — not that of «Do not translate» (Settings → Language), not refused for this chat. ⋮ of the bar: «Don't
  // translate <language>», «Don't offer in this chat»; right after either the bar says «Hidden — tap to bring it back»
  // for a few seconds. Later: the chat's ⋮ → «Translate the whole chat» brings it back for the chat, the languages
  // come back in Settings → Language → Do not translate, and MagiX turns the offers off altogether

  private String tgx101DetectedLanguage;
  private @Nullable Runnable tgx101TranslateUndo;

  private void tgx101ScheduleTranslationOffer () {
    if (chat == null) return;
    final long chatId = chat.id;
    UI.post(() -> tgx101OfferTranslation(chatId, 0), 1200);
  }

  // TGx101 (user 2026-10-18 «посмотри, по какой логике появляется плашка в офф»): as Telegram's TranslateController —
  // each incoming message's language on its own (the mixed text of 15 gave one wrong language in two-language chats);
  // offered once at least 6 were checked, at least 60 % of those with a known language are in another language
  // (not the app's, not «Do not translate»), and under 65 % are unknown. New incoming messages count as they come
  private static final int TRANSLATE_MIN_CHECKED = 6, TRANSLATE_LOOK_AT = 20;
  private static final float TRANSLATE_MIN_SHARE = .60f, TRANSLATE_MAX_UNKNOWN = .65f;
  private final java.util.Map<String, String> tgx101MessageLanguages = new java.util.HashMap<>(); // message text → language
  private long tgx101LanguagesChatId;

  public void tgx101OnIncomingMessage () {
    if (chat != null && !tgx101TranslateBarOffered && !tgx101TranslateBarHidden) {
      final long chatId = chat.id;
      UI.post(() -> tgx101OfferTranslation(chatId, 3), 600); // no retries: it's a later look
    }
  }

  private void tgx101OfferTranslation (long chatId, int attempt) {
    if (isDestroyed() || chat == null || chat.id != chatId || inPreviewMode || isInForceTouchMode() || messageThread != null) return;
    if (!Settings.instance().tgx101SuggestChatTranslation() || tdlib.isSelfChat(chatId)) return;
    if (manager.getWholeChatTranslateLanguage() != null || tgx101TranslateBarOffered || tgx101TranslateBarHidden) return;
    if (Settings.instance().tgx101ChatTranslationRefused(tdlib.id(), chatId)) return;
    if (tgx101LanguagesChatId != chatId) {
      tgx101LanguagesChatId = chatId;
      tgx101MessageLanguages.clear();
    }
    List<String> texts = new ArrayList<>();
    org.thunderdog.challegram.component.chat.MessagesAdapter adapter = manager.getAdapter();
    for (int i = 0; adapter != null && i < adapter.getMessageCount() && texts.size() < TRANSLATE_LOOK_AT; i++) {
      TGMessage m = adapter.getMessage(i);
      if (m == null || m.isOutgoing() || m.isSponsoredMessage()) continue;
      TdApi.FormattedText t = m.getTextToTranslate();
      if (t == null || t.text == null || t.text.trim().isEmpty()) continue;
      texts.add(t.text);
    }
    if (texts.size() < TRANSLATE_MIN_CHECKED) {
      if (attempt < 2) UI.post(() -> tgx101OfferTranslation(chatId, attempt + 1), 1500); // not loaded yet
      return;
    }
    final int[] left = {0};
    for (String text : texts) if (!tgx101MessageLanguages.containsKey(text)) left[0]++;
    Runnable decide = () -> tgx101DecideTranslation(chatId, texts);
    if (left[0] == 0) {
      decide.run();
      return;
    }
    for (String text : texts) {
      if (tgx101MessageLanguages.containsKey(text)) continue;
      org.thunderdog.challegram.util.LanguageDetector.detectLanguage(context, text, lang -> UI.post(() -> {
        tgx101MessageLanguages.put(text, lang != null ? lang : "und");
        if (--left[0] == 0) decide.run();
      }), error -> UI.post(() -> {
        tgx101MessageLanguages.put(text, "und");
        if (--left[0] == 0) decide.run();
      }));
    }
  }

  private void tgx101DecideTranslation (long chatId, List<String> texts) {
    if (isDestroyed() || chat == null || chat.id != chatId || tgx101TranslateBarOffered || tgx101TranslateBarHidden) return;
    if (manager.getWholeChatTranslateLanguage() != null) return;
    String target = Lang.getDefaultLanguageToTranslateV2(null);
    int translatable = 0, notTranslatable = 0, unknown = 0;
    java.util.Map<String, Integer> byLanguage = new java.util.HashMap<>();
    for (String text : texts) {
      String lang = tgx101MessageLanguages.get(text);
      if (lang == null || "und".equals(lang)) {
        unknown++;
      } else if ((target != null && (lang.equalsIgnoreCase(target) || target.toLowerCase().startsWith(lang.toLowerCase() + "-"))) || Settings.instance().isNotTranslatableLanguage(lang)) {
        notTranslatable++;
      } else {
        translatable++;
        byLanguage.put(lang, (byLanguage.containsKey(lang) ? byLanguage.get(lang) : 0) + 1);
      }
    }
    int total = texts.size();
    boolean offer = total >= TRANSLATE_MIN_CHECKED
      && translatable + notTranslatable > 0 && translatable >= TRANSLATE_MIN_SHARE * (translatable + notTranslatable)
      && unknown < TRANSLATE_MAX_UNKNOWN * total;
    org.thunderdog.challegram.Tgx101Diag.mark("chat translation: " + total + " checked, " + translatable + " in other languages, " + notTranslatable + " not to translate, " + unknown + " unknown → " + (offer ? "offered" : "not offered"));
    if (!offer) return;
    String lang = null;
    int best = 0;
    for (java.util.Map.Entry<String, Integer> e : byLanguage.entrySet()) {
      if (e.getValue() > best) {
        best = e.getValue();
        lang = e.getKey();
      }
    }
    tgx101DetectedLanguage = lang;
    tgx101TranslateBarOffered = true;
    org.thunderdog.challegram.Tgx101Diag.mark("chat translation: offered, the chat is in " + lang);
    tgx101CheckTranslateBar(true);
  }

  /** the bar says «Hidden — tap to bring it back» for a while, then goes */
  private void tgx101HideWithUndo (Runnable undo) {
    tgx101TranslateBarOffered = true; // the bar stays a few seconds, saying how to bring it back
    tgx101TranslateBarHidden = false;
    tgx101TranslateUndo = () -> {
      undo.run();
      tgx101TranslateBarHidden = false;
      tgx101CheckTranslateBar(true);
    };
    tgx101CheckTranslateBar(true);
    final Runnable token = tgx101TranslateUndo;
    UI.post(() -> {
      if (tgx101TranslateUndo != token) return;
      tgx101TranslateUndo = null;
      tgx101TranslateBarHidden = true;
      tgx101TranslateBarOffered = false;
      tgx101CheckTranslateBar(true);
    }, 4000);
  }

  private void tgx101ShowTranslateBarOptions () {
    final String source = tgx101DetectedLanguage;
    final boolean offer = manager.getWholeChatTranslateLanguage() == null;
    String sourceName = source != null ? Lang.getLanguageName(source, source) : null;
    IntList optionIds = new IntList(4);
    StringList optionNames = new StringList(4);
    IntList optionIcons = new IntList(4);
    optionIds.append(R.id.btn_tgx101TranslateOtherLanguage);
    optionNames.append(Lang.getString(R.string.Tgx101TranslateOtherLanguage));
    optionIcons.append(R.drawable.baseline_translate_24);
    if (sourceName != null) {
      optionIds.append(R.id.btn_tgx101TranslateNotLanguage);
      optionNames.append(Lang.getString(R.string.Tgx101TranslateNotLanguage, sourceName.toLowerCase()));
      optionIcons.append(R.drawable.baseline_block_24);
    }
    if (chat != null) {
      optionIds.append(R.id.btn_tgx101TranslateNotChat);
      optionNames.append(Lang.getString(R.string.Tgx101TranslateNotChat));
      optionIcons.append(R.drawable.baseline_close_24);
    }
    if (!offer) {
      optionIds.append(R.id.btn_tgx101TranslateBarHide);
      optionNames.append(Lang.getString(R.string.Tgx101TranslateBarHide));
      optionIcons.append(R.drawable.baseline_eye_off_24);
    }
    showOptions(null,
      optionIds.get(),
      optionNames.get(),
      null,
      optionIcons.get(),
      (itemView, optionId) -> {
        if (optionId == R.id.btn_tgx101TranslateNotLanguage && source != null) {
          final boolean wasList = Settings.instance().getChatDoNotTranslateMode() == Settings.DO_NOT_TRANSLATE_MODE_SELECTED;
          final String appLanguage = Settings.instance().getLanguage().packInfo.pluralCode;
          final boolean hadApp = Settings.instance().containsInNotTranslatableLanguageList(appLanguage);
          if (!wasList) { // «only the app's language» → a list: the app's language and this one
            Settings.instance().setIsNotTranslatableLanguage(appLanguage, true);
            Settings.instance().setChatDoNotTranslateMode(Settings.DO_NOT_TRANSLATE_MODE_SELECTED);
          }
          Settings.instance().setIsNotTranslatableLanguage(source, true);
          if (!offer) tgx101ToggleChatTranslation(false);
          tgx101HideWithUndo(() -> {
            Settings.instance().setIsNotTranslatableLanguage(source, false);
            if (!wasList) {
              if (!hadApp) Settings.instance().setIsNotTranslatableLanguage(appLanguage, false);
              Settings.instance().setChatDoNotTranslateMode(Settings.DO_NOT_TRANSLATE_MODE_APP_LANG);
            }
            tgx101TranslateBarOffered = true;
          });
          return true;
        } else if (optionId == R.id.btn_tgx101TranslateNotChat && chat != null) {
          final long chatId = chat.id;
          Settings.instance().setTgx101ChatTranslationRefused(tdlib.id(), chatId, true);
          if (!offer) tgx101ToggleChatTranslation(false);
          tgx101HideWithUndo(() -> {
            Settings.instance().setTgx101ChatTranslationRefused(tdlib.id(), chatId, false);
            tgx101TranslateBarOffered = true;
          });
          return true;
        }
        if (optionId == R.id.btn_tgx101TranslateOtherLanguage) {
          String current = manager.getWholeChatTranslateLanguage();
          TranslationControllerV2.LanguageSelectorPopup popup = new TranslationControllerV2.LanguageSelectorPopup(context, this, language -> {
            tgx101LastChatTranslateLanguage = language;
            manager.setWholeChatTranslateLanguage(language);
            tgx101TranslateBarHidden = false;
            org.thunderdog.challegram.Tgx101Diag.mark("chat translation: language " + language);
            tgx101CheckTranslateBar(true);
          }, current != null ? current : tgx101LastChatTranslateLanguage, null);
          popup.show();
        } else if (optionId == R.id.btn_tgx101TranslateBarHide) {
          // the bar goes, the translation stays (⋮ of the chat → «Show original»)
          tgx101TranslateBarHidden = true;
          tgx101CheckTranslateBar(true);
        }
        return true;
      });
  }

  // Action bar

  private void dismissActionBar () {
    tdlib.send(new TdApi.RemoveChatActionBar(getChatId()), tdlib.typedOkHandler());
  }

  private boolean needActionBar () {
    return !(inPreviewMode || isInForceTouchMode() || areScheduledOnly() || messageThread != null);
  }

  private TopBarView.Item newAddContactItem (long chatId) {
    return new TopBarView.Item(R.id.btn_addContact, R.string.AddContact, v -> {
      tdlib.ui().addContact(this, tdlib.chatUser(chatId));
    });
  }

  private TopBarView.Item newUnarchiveItem (long chatId) {
    return new TopBarView.Item(R.id.btn_unarchiveChat, R.string.UnarchiveUnmute, v -> {
      tdlib.send(new TdApi.AddChatToList(chatId, new TdApi.ChatListMain()), tdlib.typedOkHandler());
      TdApi.ChatNotificationSettings settings = tdlib.chatSettings(chatId);
      if (settings != null) {
        TdApi.ChatNotificationSettings newSettings = new TdApi.ChatNotificationSettings(
          true, 0,
          settings.useDefaultSound, settings.soundId,
          settings.useDefaultShowPreview, settings.showPreview,
          settings.useDefaultMuteStories, settings.muteStories,
          settings.useDefaultStorySound, settings.storySoundId,
          settings.useDefaultShowStoryPoster, settings.showStoryPoster,
          settings.useDefaultDisablePinnedMessageNotifications, settings.disablePinnedMessageNotifications,
          settings.useDefaultDisableMentionNotifications, settings.disableMentionNotifications
        );
        tdlib.send(new TdApi.SetChatNotificationSettings(chatId, newSettings), tdlib.typedOkHandler());
      }
    });
  }

  private TopBarView.Item newReportItem (long chatId, boolean isBlock) {
    return new TopBarView.Item(R.id.btn_reportChat, isBlock ? R.string.BlockContact : R.string.ReportSpam, v -> {
      showSettings(new SettingsWrapBuilder(R.id.btn_reportSpam)
        .addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, Lang.getStringBold(R.string.ReportChatSpam, chat.title), false))
        .setRawItems(getChatUserId() != 0 ? new ListItem[] {
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_reportSpam, 0, R.string.ReportSpam, true),
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_removeChatFromList, 0, R.string.DeleteChat, true),
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_blockSender, 0, R.string.BlockUser, true),
        } : new ListItem[] {
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_reportSpam, 0, R.string.ReportSpam, true),
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_removeChatFromList, 0, R.string.DeleteChat, true)
        })
        .setIntDelegate((id, result) -> {
          if (id != R.id.btn_reportSpam || chatId != getChatId() || !isFocused()) {
            return;
          }

          boolean reportSpam = result.get(R.id.btn_reportSpam) != 0;
          boolean deleteChat = result.get(R.id.btn_removeChatFromList) != 0;
          boolean blockSender = result.get(R.id.btn_blockSender) != 0;

          if (!reportSpam && !deleteChat && !blockSender) {
            return;
          }

          if (blockSender) {
            tdlib.blockSender(tdlib.sender(chat.id), new TdApi.BlockListMain(), tdlib.okHandler());
          }

          if (reportSpam) {
            tdlib.send(new TdApi.ReportChat(getChatId(), null, null, null), tdlib.errorHandler());
          }
          if (deleteChat) {
            deleteAndLeave();
          }
        })
        .setSaveStr(R.string.Done)
        .setSaveColorId(ColorId.textNegative));
    }).setIsNegative();
  }

  private void checkJoinRequests (TdApi.ChatJoinRequestsInfo info) {
    if (!needActionBar())
      return;

    if (info == null || info.totalCount == 0 || (chat != null && tdlib.settings().isRequestsDismissed(chat.id, info))) {
      topBar.setItemVisible(requestsItem, false, isFocused());
    } else {
      if (info.totalCount > 0) {
        tdlib.settings().restoreRequests(chat.id, true);
      }

      requestsView.setInfo(info, isFocused());
      topBar.setItemVisible(requestsItem, true, isFocused());
    }
  }

  private void checkActionBar () {
    if (!needActionBar())
      return;

    List<TopBarView.Item> items = new ArrayList<>();

    final long chatId = getChatId();
    TdApi.Chat chat = tdlib.chat(chatId);
    TdApi.ChatActionBar actionBar = chat != null ? chat.actionBar : null;
    if (actionBar != null) {
      switch (actionBar.getConstructor()) {
        case TdApi.ChatActionBarAddContact.CONSTRUCTOR: {
          items.add(newAddContactItem(chatId));
          break;
        }

        case TdApi.ChatActionBarReportSpam.CONSTRUCTOR: {
          TdApi.ChatActionBarReportSpam reportSpam = (TdApi.ChatActionBarReportSpam) actionBar;
          items.add(newReportItem(chatId, false));
          if (reportSpam.canUnarchive) {
            items.add(newUnarchiveItem(chatId));
          }
          break;
        }

        case TdApi.ChatActionBarReportAddBlock.CONSTRUCTOR: {
          TdApi.ChatActionBarReportAddBlock reportAddBlock = (TdApi.ChatActionBarReportAddBlock) actionBar;
          items.add(newReportItem(chatId, true));
          items.add(newAddContactItem(chatId));
          if (reportAddBlock.canUnarchive) {
            items.add(newUnarchiveItem(chatId));
          }
          break;
        }

        case TdApi.ChatActionBarInviteMembers.CONSTRUCTOR: {
          items.add(new TopBarView.Item(R.id.btn_invite, R.string.AddMember, v -> {
            ContactsController c = new ContactsController(context, tdlib);
            c.initWithMode(ContactsController.MODE_ADD_MEMBER);
            c.setAllowBots(true);
            c.setArguments(new ContactsController.Args(new SenderPickerDelegate() {
              @Override
              public boolean onSenderPick (ContactsController context, View view, TdApi.MessageSender senderId) {
                if (tdlib.isSelfSender(senderId)) {
                  return false;
                }

                tdlib.setChatMemberStatus(chat.id, senderId, new TdApi.ChatMemberStatusMember(), null, (ok, error, failedToAddMember) -> {
                  runOnUiThreadOptional(() -> {
                    if (!ok && error != null) {
                      context.context()
                        .tooltipManager()
                        .builder(view)
                        .show(context, tdlib, R.drawable.baseline_error_24, TD.toErrorString(error));
                    } else {
                      context.navigateBack();
                    }
                  });
                });

                return true;
              }
            }));
            c.setChatTitle(R.string.AddMember, chat.title);
            navigateTo(c);
          }));
          break;
        }

        case TdApi.ChatActionBarSharePhoneNumber.CONSTRUCTOR: {
          items.add(new TopBarView.Item(R.id.btn_shareMyContact, R.string.SharePhoneNumber, v -> {
            TdApi.User user = tdlib.myUser();
            if (user != null) {
              showOptions(TD.getUserName(user) + ", " + Strings.formatPhone(user.phoneNumber), new int[] {R.id.btn_shareMyContact, R.id.btn_cancel}, new String[] {Lang.getString(R.string.SharePhoneNumberAction), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.BLUE, OptionColor.NORMAL}, new int[] {R.drawable.baseline_contact_phone_24, R.drawable.baseline_cancel_24}, (itemView, id1) -> {
                if (id1 == R.id.btn_shareMyContact) {
                  tdlib.send(new TdApi.SharePhoneNumber(tdlib.chatUserId(chatId)), tdlib.typedOkHandler());
                }
                return true;
              });
            }
          }));
          break;
        }
        case TdApi.ChatActionBarJoinRequest.CONSTRUCTOR: {
          TdApi.ChatActionBarJoinRequest joinRequest = (TdApi.ChatActionBarJoinRequest) actionBar;
          // TODO
          break;
        }
        case TdApi.ChatActionBarBotInvite.CONSTRUCTOR: {
          TdApi.ChatActionBarBotInvite botInvite = (TdApi.ChatActionBarBotInvite) actionBar;
          items.add(newReportItem(chatId, false));
          if (botInvite.canUnarchive) {
            items.add(newUnarchiveItem(chatId));
          }
          break;
        }
        default: {
          Td.assertChatActionBar_8cc14ec5();
          throw Td.unsupported(actionBar);
        }
      }
    }
    if (ChatId.isSecret(chatId)) {
      TdApi.SecretChat secretChat = tdlib.chatToSecretChat(chatId);
      if (secretChat != null && secretChat.state.getConstructor() == TdApi.SecretChatStateClosed.CONSTRUCTOR) {
        items.add(new TopBarView.Item(R.id.btn_delete, R.string.DeleteAndLeave, v -> {
          if (manager.isTotallyEmpty()) {
            deleteAndLeave();
          } else {
            tdlib.ui().showDeleteChatConfirm(this, getChatId());
          }
        }).setNoDismiss().setIsNegative());
      }
    }
    if (!items.isEmpty()) {
      actionView.setItems(items.toArray(new TopBarView.Item[0]));
    }
    topBar.setItemVisible(actionItem, !items.isEmpty(), isFocused());
  }

  // Callback shit

  private InlineResultButton currentSwitchPmButton;

  private void processSwitchPm (InlineResultButton button) {
    currentSwitchPmButton = button;
    tdlib.sendBotStartMessage(button.getUserId(), getChatId(), button.botStartParameter());
  }

  public void switchBackToSourcePmIfNeeded (TdApi.InlineKeyboardButtonTypeSwitchInline button) {
    if (currentSwitchPmButton != null) {
      TdApi.Chat chat = tdlib.chat(currentSwitchPmButton.getSourceChatId());
      TdApi.User user = tdlib.cache().user(currentSwitchPmButton.getUserId());
      if (chat != null && user != null) {
        tdlib.ui().openChat(this, chat, new TdlibUi.ChatOpenParameters().shareItem(new TGSwitchInline(Td.primaryUsername(user), button.query)));
      }
    }
  }

  private void clearSwitchPmButton () {
    currentSwitchPmButton = null;
  }

  public void checkSwitchPm (TdApi.Message msg) {
    if (currentSwitchPmButton != null && msg.replyMarkup != null && msg.replyMarkup.getConstructor() == TdApi.ReplyMarkupInlineKeyboard.CONSTRUCTOR) {
      TdApi.ReplyMarkupInlineKeyboard keyboard = (TdApi.ReplyMarkupInlineKeyboard) msg.replyMarkup;
      for (TdApi.InlineKeyboardButton[] row : keyboard.rows) {
        for (TdApi.InlineKeyboardButton button : row) {
          if (button.type.getConstructor() == TdApi.InlineKeyboardButtonTypeSwitchInline.CONSTRUCTOR) {
            switchBackToSourcePmIfNeeded((TdApi.InlineKeyboardButtonTypeSwitchInline) button.type);
            break;
          }
        }
      }
    }
  }

  public void onSwitchPm (InlineResultButton button) {
    tdlib.sendBotStartMessage(button.getUserId(), getChatId(), button.botStartParameter());
    inputView.setText("");
  }

  public void openGame (long ownerUserId, TdApi.Game game, final String url, TdApi.Message message) {
    TdApi.User user = tdlib.cache().user(ownerUserId);
    GameController controller = new GameController(context, tdlib);
    controller.setArguments(new GameController.Args(user != null ? user.id : 0, game, user != null ? "@" + Td.primaryUsername(user) : "Game", url, message, this));
    /*PopupLayout popupLayout = new PopupLayout(getContext());
    popupLayout.init(true);
    popupLayout.showSimplePopupView(controller.getWrap(), Screen.currentHeight());*/
    navigateTo(controller);
  }

  public void switchInline (long viaBotUserId, final TdApi.InlineKeyboardButtonTypeSwitchInline switchInline) {
    if (chat == null) {
      return;
    }
    final TdApi.User user = viaBotUserId != 0 ? tdlib.cache().user(viaBotUserId) : tdlib.chatUser(chat);
    if (user == null || !Td.hasUsername(user)) {
      return;
    }

    final String username = Td.primaryUsername(user);

    if (switchInline.targetChat.getConstructor() == TdApi.TargetChatCurrent.CONSTRUCTOR && canWriteMessages() && hasSendMessagePermission(RightId.SEND_OTHER_MESSAGES)) {
      if (inputView != null) {
        inputView.setInput("@" + username + " " + switchInline.query, true, true);
      }
      return;
    }

    // TODO support TargetChatInternalLink

    tdlib.ui().switchInline(this, username, switchInline.query, false);
  }

  // Toast, Report Spam, Share my contact info

  public void showCallbackToast (CharSequence text) {
    toastAlertView.setText(text, null, topBar.isVisible(toastAlertItem));
    cancelScheduledToastHide();
    scheduledToastHide = new CancellableRunnable() {
      @Override
      public void act () {
        topBar.setItemVisible(toastAlertItem, false, true);
      }
    };
    topBar.setItemVisible(toastAlertItem, true, true);
    runOnUiThread(scheduledToastHide, 3000L);
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_SCROLL_TO_BOTTOM: {
        tgx101ApplyArrowAlpha();
        checkScrollButtonOffsets();
        break;
      }
      case ANIMATOR_MENTION_BUTTON: {
        setMentionButtonFactor(factor);
        checkScrollButtonOffsets();
        break;
      }
      /*case ANIMATOR_BOTTOM_HINT: {
        setBottomHintFactor(factor);
        break;
      }*/
      case ANIMATOR_SEND: {
        setSendFactor(factor);
        break;
      }
      case ANIMATOR_SEARCH_PROGRESS: {
        setSearchInProgress(factor);
        break;
      }
      case ANIMATOR_BOTTOM_BUTTON: {
        updateBottomBarStyle();
        if (tgx101MuteBarPinned()) checkScrollButtonOffsets(); // the «down» button rides over the pinned bar
        break;
      }
      case ANIMATOR_REACTION_BUTTON: {
        setReactionButtonFactor(factor);
        checkScrollButtonOffsets();
        break;
      }
      case ANIMATOR_SEARCH_BY_USER: {
        setSearchByUserTransformFactor(factor);
        applySearchByUserTransformFactor(factor);
        break;
      }
      case ANIMATOR_SEARCH_NAVIGATION: {
        setBadgesButtonsTranslationX(searchControlsFactor, factor);
        break;
      }
    }
  }

  private CancellableRunnable scheduledToastHide;

  private void cancelScheduledToastHide () {
    if (scheduledToastHide != null) {
      scheduledToastHide.cancel();
      removeCallbacks(scheduledToastHide);
      scheduledToastHide = null;
    }
  }

  private void forceHideToast () {
    cancelScheduledToastHide();
    topBar.setItemVisible(toastAlertItem, false, false);
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_BOTTOM_BUTTON: {
        if (finalFactor == 0f) {
          bottomButtonAction = 0;
        }
        break;
      }
    }
  }

  // Emoji tones

  @Override
  public int[] displayBaseViewWithAnchor (EmojiToneHelper context, View anchorView, View viewToDisplay, int viewWidth, int viewHeight, int horizontalMargin, int horizontalOffset, int verticalOffset) {
    return EmojiToneHelper.defaultDisplay(context, anchorView, viewToDisplay, viewWidth, viewHeight, horizontalMargin, horizontalOffset, verticalOffset, contentView, bottomWrap, emojiKeyboardFrameLayout);
  }

  @Override
  public void removeView (EmojiToneHelper context, View displayedView) {
    contentView.removeView(displayedView);
  }

  public void onUsernamePick (String username) {
    inputView.setInput("@" + username + " ", true, true);
  }

  // Link preview

  private void closeLinkPreview () {
    findTargetContext().dismiss();
    updateReplyBarVisibility(!isEditingMessage());
    inputView.setTextChangedSinceChatOpened(true);
  }

  @Override
  public void onSelectLinkPreviewUrl (ReplyBarView view, MessageInputContext messageContext, String url) {
    if (messageContext.setLinkPreviewUrl(url)) {
      Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_MULTIPLE_LINK_PREVIEWS);
      inputView.setTextChangedSinceChatOpened(true);
    }
  }

  @Override
  public boolean onRequestToggleLargeMedia (ReplyBarView view, View buttonView, MessageInputContext messageContext, LinkPreview linkPreview) {
    TdApi.LinkPreviewOptions options = messageContext.takeOutputLinkPreviewOptions(false);
    if (options.isDisabled) {
      return false;
    }
    if (linkPreview.toggleLargeMedia()) {
      options.forceSmallMedia = linkPreview.forceSmallMedia();
      options.forceLargeMedia = linkPreview.forceLargeMedia();
      if (StringUtils.isEmpty(options.url)) {
        options.url = linkPreview.url;
      }
      inputView.setTextChangedSinceChatOpened(true);
      showLinkPreviewHint(Lang.getString(linkPreview.getOutputShowLargeMedia() ? R.string.LinkPreviewEnlarged : R.string.LinkPreviewMinimized));
      return true;
    }
    return false;
  }

  @Override
  public boolean onRequestToggleShowAbove (ReplyBarView view, View buttonView, MessageInputContext messageContext) {
    TdApi.LinkPreviewOptions options = messageContext.takeOutputLinkPreviewOptions(false);
    if (!options.isDisabled) {
      options.showAboveText = !options.showAboveText;
      showLinkPreviewHint(Lang.getString(options.showAboveText ? R.string.LinkPreviewShowAbove : R.string.LinkPreviewShowBelow));
      return true;
    }
    return false;
  }

  private TooltipOverlayView.TooltipInfo linkPreviewHint;

  private void showLinkPreviewHint (CharSequence text) {
    if (linkPreviewHint == null) {
      linkPreviewHint = context().tooltipManager().builder(replyBarView.getLinkPreviewToggleView()).locate((targetView, rect) -> replyBarView.getLinkPreviewToggleView().getTargetBounds(targetView, rect))
        .icon(R.drawable.baseline_info_24)
        .ignoreViewScale(true)
        .controller(this)
        .show(tdlib, text);
    } else {
      linkPreviewHint.reset(context().tooltipManager().newContent(tdlib, text, 0), R.drawable.baseline_info_24);
      linkPreviewHint.show();
    }
    linkPreviewHint.hideDelayed(false);
  }

  private @NonNull TdApi.LinkPreviewOptions obtainLinkPreviewOptions (boolean close) {
    TdApi.LinkPreviewOptions linkPreviewOptions = findTargetContext().takeOutputLinkPreviewOptions(true);
    if (close) {
      findTargetContext().reset();
      // TGx101 (user 2026-10-25 «при ответе чаты прыгают», black box 21:14:25): on sending, the reply bar's slide away
      // (obtainReplyTo) was cut to one frame here — the chat dropped by the bar's height and glided back up with the message
      updateReplyBarVisibility(true);
    }
    return linkPreviewOptions;
  }

  private final MessageInputContext draftContext = new MessageInputContext(this, tdlib, null, null);
  private MessageInputContext editContext;

  private MessageInputContext findTargetContext () {
    return isEditingMessage() ? editContext : draftContext;
  }

  public void showLinkPreview (@Nullable FoundUrls foundUrls) {
    if (inPreviewMode || isInForceTouchMode()) {
      return;
    }
    MessageInputContext targetContext = findTargetContext();
    if (targetContext.setFoundUrls(foundUrls)) {
      updateReplyBarVisibility(true);
    }
  }

  private boolean showingLinkPreview () {
    return findTargetContext().isVisible();
  }

  // Guess about the future RecyclerView height

  public int makeGuessAboutWidth () {
    if (isInForceTouchMode()) {
      return Screen.currentWidth() - ForceTouchView.getMatchParentHorizontalMargin() * 2;
    } else {
      return Screen.currentWidth();
    }
  }

  public static int getForcePreviewHeight (boolean hasHeader, boolean hasFooter) {
    int forcePreviewHeight = Screen.currentHeight()
      - ForceTouchView.getMatchParentTopMargin()
      - ForceTouchView.getMatchParentBottomMargin();
    if (hasHeader) {
      forcePreviewHeight -= Screen.dp(ForceTouchView.HEADER_HEIGHT);
    }
    if (hasFooter) {
      forcePreviewHeight -= Screen.dp(ForceTouchView.FOOTER_HEIGHT);
    }
    return forcePreviewHeight;
  }

  public int makeGuessAboutHeight () {
    if (isInForceTouchMode()) {
      return makeGuessAboutForcePreviewHeight();
    } else {
      int height;
      if (Settings.instance().useEdgeToEdge()) {
        height = context().getVisibleContentHeight() - context().getRootView().getTopInset() - HeaderView.getSize(false);
      } else {
        height = Screen.currentHeight() - HeaderView.getSize(true);
      }

      if (canWriteMessages() || actionShowing) {
        height -= Screen.dp(49f);
      }
      /*if (bottomWrap == null || bottomWrap.getVisibility() == View.VISIBLE) {
        height -= Screen.dp(49f);
      }*/
      return height;
    }
  }

  protected int makeGuessAboutForcePreviewHeight () {
    return getForcePreviewHeight(/* hasHeader */ true, /* hasFooter */ true);
  }

  // Commands

  public boolean getCommandsState () {
    return commandsState;
  }

  public CommandKeyboardLayout getKeyboardLayout () {
    return keyboardLayout;
  }

  // Emoji

  public boolean getEmojiState () {
    return emojiState;
  }

  public @Nullable
  KeyboardFrameLayout getEmojiKeyboardLayout () {
    return emojiKeyboardFrameLayout;
  }

  @Override
  public void hideSoftwareKeyboard () {
    super.hideSoftwareKeyboard();
    Keyboard.hide(inputView);
  }

  @Override
  public boolean onKeyboardStateChanged (boolean visible) {
    if (tgx101MenuPill != null) tgx101MenuPill.post(this::tgx101CheckPillFold);
    updateBottomWrapOffset(); // TGx101: the 16dp gap under the input bar depends on the keyboard
    if (manager != null) UI.post(() -> { if (manager != null) manager.checkScrollToBottomButton(); }); // the arrow is back once the keyboard is down
    if (isEventLog()) {
      bottomWrap.setVisibility(visible ? View.INVISIBLE : View.VISIBLE);
      bottomSpace.setVisibility(visible ? View.INVISIBLE : View.VISIBLE);
      bottomShadowView.setVisibility(visible ? View.INVISIBLE : View.VISIBLE);
      RelativeLayout.LayoutParams params = ((RelativeLayout.LayoutParams) messagesView.getLayoutParams());
      params.addRule(RelativeLayout.ABOVE, visible ? 0 : R.id.msg_bottom);
      messagesView.setLayoutParams(params);

      params = ((RelativeLayout.LayoutParams) scrollToBottomButtonWrap.getLayoutParams());
      params.addRule(RelativeLayout.ABOVE, visible ? 0 : R.id.msg_bottom);
      params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, visible ? RelativeLayout.TRUE : 0);
      scrollToBottomButtonWrap.setLayoutParams(params);

      updateBottomBarStyle();
      updateMessagesViewInset();
    }

    if (isFocused()) {
      //boolean emojiShown = this.emojiShown;
      // boolean commandsShown = this.commandsShown;
      if (visible && !getKeyboardState()) {
        if (emojiShown) {
          // TGx101 (user 2026-10-08 21:45, gfxinfo: no frames for 1005 ms after «⌨»): the emoji panel holds drawing until
          // it hears the keyboard is up — it was closed first, never heard it and held on to its 1 s timeout
          if (emojiKeyboardFrameLayout != null) emojiKeyboardFrameLayout.onKeyboardStateChanged(true);
          closeEmojiKeyboard(true);
        }
        if (commandsShown) {
          if (keyboardLayout != null) keyboardLayout.onKeyboardStateChanged(true);
          closeCommandsKeyboardImpl(false, true, true);
        }
      }
      boolean result = super.onKeyboardStateChanged(visible);
      if (tgx101StorageSwitch != null) tgx101StorageSwitch.setKeyboardShown(visible); // TGx101
      if (emojiShown && emojiKeyboardFrameLayout != null) {
        emojiKeyboardFrameLayout.onKeyboardStateChanged(visible);
      }
      if (commandsShown && keyboardLayout != null) {
        keyboardLayout.onKeyboardStateChanged(visible);
      }
      return result;
    } else {
      // (user 2026-12-03 18:02 «отложенное отправляешь прямо сейчас — в чате оно подпрыгивает», recording 22:28): «Send
      // now» on the scheduled screen closes it and the keyboard together — the chat was prepared to show while the keyboard
      // still counted as up, so it kept the keyboard's room (1315 px instead of 212) and slid ~400 px down once in place.
      // The keyboard going while the chat comes in puts the room without it back at once
      if (!visible) tgx101ApplyRestPadding("keyboard went while coming in", true);
      return super.onKeyboardStateChanged(visible);
    }
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    BaseActivity context = context();
    if (Tgx101Bird.closeRing(context, commit)) {
      return true;
    }
    if (context.getRecordAudioVideoController().tgx101Blocks() && !(inSelectMode() && context.getRecordAudioVideoController().tgx101VoiceGoesOn())) {
      if (commit) {
        context.getRecordAudioVideoController().finishRecording(true);
      }
      return true;
    }
    if (hasEditedChanges()) {
      if (commit) {
        if (isEditingCaption()) {
          showUnsavedChangesPromptBeforeLeaving(Lang.getString(R.string.DiscardEditCaptionHint), Lang.getString(R.string.DiscardEditCaption), null);
        } else {
          showUnsavedChangesPromptBeforeLeaving(Lang.getString(R.string.DiscardEditMsgHint), Lang.getString(R.string.DiscardEditMsg), null);
        }
      }
      return true;
    }

    if (hasAttachedFiles()) {
      if (commit) {
        showUnsavedChangesPromptBeforeLeaving(Lang.getString(R.string.DiscardCaptionHint), Lang.getString(R.string.DiscardEditCaption), null);
      }
      return true;
    }

    if (!fromTop) {
      // TGx101: the system back with the keyboard up only hides the keyboard (the back gesture used to leave the chat
      // at the same time); the next back leaves the chat
      if (inputView != null && inputView.hasFocus() && context.isKeyboardVisible()) {
        if (commit) {
          org.thunderdog.challegram.Tgx101Diag.mark("back: keyboard hidden, chat stays");
          inputView.tgx101DismissSelectionBar();
          hideSoftwareKeyboard();
        }
        return true;
      }
      if (emojiShown) {
        if (commit) {
          emojiState = false;
          closeEmojiKeyboard();
        }
        return true;
      }
      if (commandsShown) {
        if (commit) {
          commandsState = false;
          closeCommandsKeyboard(true);
        }
        return true;
      }
    }

    if (commit && inputView != null) {
      inputView.tgx101DismissSelectionBar(); // TGx101: the input's selection bar goes right away, not after the chat is gone
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  private boolean emojiShown, emojiState;

  private void toggleEmojiKeyboard () {
    if (emojiShown) {
      closeEmojiKeyboard();
    } else {
      openEmojiKeyboard();
    }
  }

  private float getKeyboardOffset () {
    return emojiKeyboardFrameLayout != null ? emojiKeyboardFrameLayout.getLayoutTranslationOffset() : 0f;
  }

  private void onKeyboardLayoutTranslation (float translationY) {
    tgx101EmojiTranslation = translationY;
    updateButtonsY();
    updateReplyView();
    if (bottomWrap != null) {
      bottomWrap.setTranslationY(translationY + tgx101FieldShift());
    }
  }

  // TGx101 (user 2026-10-07 23:10 «тот же движок, что в „Поделиться“ — в чатах, группах»): the field and the messages ride
  // the keyboard animation frame by frame (Android 11+). The layout is already in the end state while the keyboard moves,
  // so everything is drawn shifted by what the keyboard still has to travel
  private float tgx101ImeShift, tgx101EmojiTranslation;
  private boolean tgx101ImeRiding;
  private int tgx101ImeEnd, tgx101ImeStart, tgx101HeldFrames, tgx101ProgressLogs;
  /** Between onPrepare and onStart the layout is already in the end state, but the shift isn't known yet */
  private boolean tgx101ImeStarted = true;
  private boolean tgx101PaddingChanged;

  private static int tgx101BottomInset (@Nullable android.view.WindowInsets insets) {
    if (insets == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return 0;
    return insets.getInsets(android.view.WindowInsets.Type.ime() | android.view.WindowInsets.Type.systemBars()).bottom;
  }

  private int tgx101LastImeHeight;

  private long tgx101FrameWorkNs;
  private int tgx101FrameWorkN;

  private boolean tgx101ImeMoving () {
    return tgx101ImeRiding || tgx101Closing() || (tgx101LiftDrop != null && tgx101LiftDrop.isRunning()) || (tgx101ImeGlide != null && tgx101ImeGlide.isRunning()) || (tgx101GrowGlide != null && tgx101GrowGlide.isRunning());
  }
  private android.animation.ValueAnimator tgx101ImeGlide;

  // (user 2026-12-22 «у нас оно резко, а у них плавно — делаем как у них», both apps recorded side by side, Gboard and a
  // Yandex-like keyboard): opening was the same to the pixel; closing, the reference's field doesn't follow the keyboard — it
  // goes down on a curve of its own with a soft start and is only never lower than the keyboard's top (820 → 702, 482, 310,
  // 182, 94, 42; ours, glued to the keyboard, 614, 302, 154, 62). The same curve and rule here
  private static final long TGX101_CLOSE_DURATION = 250;
  private @Nullable android.animation.ValueAnimator tgx101CloseGlide;
  private float tgx101CloseV, tgx101CloseKeys; // the bottom room by the curve and by the keyboard, px
  private float tgx101CloseStrip; // the strip drawn over what the keyboard tells, when it goes before having told it

  /** The room the keyboard takes on its way down: its untold strip counts too, fading out near the end (the keys vanish there) */
  private float tgx101CloseKeysAt (float told) {
    return tgx101CloseStrip > 0f ? told + tgx101CloseStrip * Math.min(1f, Math.max(0f, told) / (tgx101CloseStrip * 2f)) : told;
  }
  private float tgx101ReopenV = -1f; // the keyboard asked for again mid-close: where the field was

  private boolean tgx101Closing () {
    return tgx101CloseGlide != null && tgx101CloseGlide.isRunning();
  }

  private void tgx101StartClose (float from, int to, int keys, float strip) {
    tgx101CancelClose();
    tgx101CloseStrip = strip;
    if (tgx101ImeGlide != null) tgx101ImeGlide.cancel();
    tgx101CloseV = from;
    tgx101CloseKeys = tgx101CloseKeysAt(keys);
    final android.animation.ValueAnimator glide = android.animation.ValueAnimator.ofFloat(from, to);
    glide.setDuration(TGX101_CLOSE_DURATION);
    glide.setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.19919473f, .01064453f, .27920937f, .91025391f));
    glide.addUpdateListener(a -> {
      if (tgx101CloseGlide != a) return;
      tgx101CloseV = (float) a.getAnimatedValue();
      if (tgx101ImeRiding) {
        if (bottomWrap != null) bottomWrap.postInvalidateOnAnimation(); // the keyboard's step of this same frame puts the field
      } else {
        tgx101SetImeShift(to - Math.max(tgx101CloseV, tgx101CloseKeys));
      }
    });
    tgx101CloseGlide = glide;
    glide.start();
  }

  /** The field was put elsewhere after this frame's layout: the messages take their new room in the same frame, not the next */
  private void tgx101LayListNow () {
    if (messagesView != null && messagesView.isLayoutRequested() && messagesView.getWidth() > 0 && !messagesView.isComputingLayout()
        && (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2 || !messagesView.isInLayout())) { // asked only on Android 4.3+
      // the layout pass skips a view asked to lay out but not measured again
      messagesView.measure(View.MeasureSpec.makeMeasureSpec(messagesView.getWidth(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(messagesView.getHeight(), View.MeasureSpec.EXACTLY));
      messagesView.layout(messagesView.getLeft(), messagesView.getTop(), messagesView.getRight(), messagesView.getBottom());
    }
  }

  private void tgx101CancelClose () {
    android.animation.ValueAnimator glide = tgx101CloseGlide;
    tgx101CloseGlide = null;
    if (glide != null) glide.cancel();
  }

  // A keyboard that tells less than it draws (Yandex, 0.3 s after it stands it tells the rest, its suggestions strip): the
  // field stood under the strip, then hopped up by it. What it told and what it grew to is kept; told the same again, the
  // field goes over the strip at once. Only a keyboard that has grown so — one that is really lower is never guessed about
  private static final long TGX101_GROW_WAIT_MS = 600, TGX101_GROW_LEARN_MS = 450;
  private static int tgx101ToldInset = -1, tgx101ToldGrowth;
  private static String tgx101ToldKey;
  private float tgx101Lift; // how much higher than the keyboard's word the field stands
  private @Nullable android.animation.ValueAnimator tgx101LiftDrop;
  private long tgx101RiseEndedAt;
  private int tgx101RiseTold;
  private boolean tgx101StripTaken; // the awaited strip came while the keyboard still rose

  private boolean tgx101MayLift () {
    return floatingInput && isFocused() && !emojiShown;
  }

  private static String tgx101ToldKey () {
    return "tgx101_ime_told_" + (UI.isLandscape() ? "land" : "port");
  }

  private static int tgx101AwaitedGrowth (int told) {
    String key = tgx101ToldKey();
    if (tgx101ToldInset < 0 || !key.equals(tgx101ToldKey)) {
      tgx101ToldKey = key;
      tgx101ToldInset = Settings.instance().pmc().getInt(key, 0);
      tgx101ToldGrowth = Settings.instance().pmc().getInt(key + "_grew", 0);
    }
    return told > 0 && told == tgx101ToldInset ? tgx101ToldGrowth : 0;
  }

  private static void tgx101KeepGrowth (int told, int growth) {
    if (tgx101AwaitedGrowth(told) == growth) return;
    tgx101ToldInset = told;
    tgx101ToldGrowth = growth;
    Settings.instance().pmc().putInt(tgx101ToldKey, told);
    Settings.instance().pmc().putInt(tgx101ToldKey + "_grew", growth);
  }

  private final Runnable tgx101LiftTimeout = () -> {
    if (tgx101Lift <= 0f) return;
    org.thunderdog.challegram.Tgx101Diag.mark("keyboard strip: it stayed " + Math.round(tgx101Lift) + "px lower than the last time — the field goes down");
    tgx101KeepGrowth(tgx101RiseTold, 0);
    final android.animation.ValueAnimator drop = android.animation.ValueAnimator.ofFloat(tgx101Lift, 0f);
    drop.setDuration(200);
    drop.setInterpolator(tgx101RevealCurve());
    drop.addUpdateListener(a -> {
      if (tgx101LiftDrop == a) tgx101SetLift((float) a.getAnimatedValue());
    });
    tgx101LiftDrop = drop;
    drop.start();
  };

  private void tgx101SetLift (float lift) {
    if (tgx101Lift == lift) return;
    tgx101Lift = lift;
    tgx101ApplyFieldShift();
  }

  private void tgx101ClearLift () {
    android.animation.ValueAnimator drop = tgx101LiftDrop;
    tgx101LiftDrop = null;
    if (drop != null) drop.cancel();
    if (bottomWrap != null) bottomWrap.removeCallbacks(tgx101LiftTimeout);
    tgx101Lift = 0f;
  }

  /** The keyboard's room changed at rest by {@code delta}; what is left of it once the awaited strip is taken off */
  private int tgx101TakeGrowth (int delta) {
    if (tgx101Lift > 0f && delta > 0) {
      int taken = Math.min(delta, Math.round(tgx101Lift));
      tgx101StripTaken = true;
      org.thunderdog.challegram.Tgx101Diag.mark("keyboard strip: grew by " + delta + "px as awaited, the field stays");
      tgx101ClearLift(); // the layout has taken its place
      tgx101ApplyFieldShift();
      return delta - taken;
    }
    boolean rising = tgx101ImeRiding && tgx101RiseAnim != null;
    if (delta > 0 && delta <= Screen.dp(80f) && (rising || (tgx101RiseEndedAt != 0 && android.os.SystemClock.uptimeMillis() - tgx101RiseEndedAt <= TGX101_GROW_LEARN_MS))) {
      org.thunderdog.challegram.Tgx101Diag.mark("keyboard strip: it told " + tgx101RiseTold + "px and grew by " + delta + "px — kept for the next time");
      tgx101KeepGrowth(tgx101RiseTold, delta);
    }
    tgx101RiseEndedAt = 0;
    return delta;
  }

  private void tgx101GlideIme (int delta) {
    org.thunderdog.challegram.Tgx101Diag.mark("keyboard: size changed by " + delta + "px without animation — gliding");
    if (tgx101ImeGlide != null) tgx101ImeGlide.cancel();
    tgx101ImeGlide = android.animation.ValueAnimator.ofFloat(tgx101ImeShift + delta, 0f);
    tgx101ImeGlide.setDuration(200);
    tgx101ImeGlide.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    tgx101ImeGlide.addUpdateListener(a -> tgx101SetImeShift((float) a.getAnimatedValue()));
    tgx101SetImeShift(tgx101ImeShift + delta);
    tgx101ImeGlide.start();
  }

  /** The field glides from where it is drawn now to its place, 250 ms (a keyboard that came without a real animation) */
  private void tgx101GlideImeFrom (float from) {
    org.thunderdog.challegram.Tgx101Diag.mark("keyboard: the field glides by itself from " + Math.round(from) + " px");
    if (tgx101ImeGlide != null) tgx101ImeGlide.cancel();
    tgx101ImeGlide = android.animation.ValueAnimator.ofFloat(from, 0f);
    tgx101ImeGlide.setDuration(250);
    tgx101ImeGlide.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    tgx101ImeGlide.addUpdateListener(a -> tgx101SetImeShift((float) a.getAnimatedValue()));
    tgx101SetImeShift(from);
    tgx101ImeGlide.start();
  }

  private void tgx101SetImeShift (float shift) {
    // 11:13 (adb video): leaving the chat with the keyboard open, its close animation kept running after the blur and left
    // the field shifted by −161 px — the list's room stayed 161 px too big and the messages dropped as the chat came back.
    // Off screen nothing rides
    if (!isFocused()) {
      // (user 2026-10-28 «свайп назад при открытой клавиатуре работает плохо», recording 14:29): the keyboard goes down
      // as the back swipe starts — the leaving chat put its field down at once and laid its messages out again while
      // sliding away. It stays as it was until it's off screen (reset there, or by onFocus if the swipe is cancelled)
      if (tgx101Leaving) {
        if (tgx101ImeRiding && tgx101ImeStarted) shift = tgx101ImeEnd - tgx101ImeStart;
        else return;
      } else {
        shift = 0f;
      }
    }
    // user video 2026-10-08 20:16 «прыжки»: keyboard ↔ emoji panel — the panel takes the keyboard's place in the layout, so
    // the field stays where it is; riding the keyboard as well threw it to the top of the screen for a frame
    if (emojiShown || android.os.SystemClock.uptimeMillis() - tgx101EmojiToggledAt < 450) shift = 0f;
    // (user 2026-12-07 «клавиатура просто появляется без анимаций», recording 10:5x): a bot's keyboard → the system one. That
    // panel is lower than the keyboard: it went as the keyboard started and the field dropped to the keyboard's rising edge
    // (below where the panel was) and rode up from there. It stays at the panel's top until the keyboard gets there
    if (tgx101ImeRiding && android.os.SystemClock.uptimeMillis() - tgx101CommandsClosedAt < 450) {
      float atPanel = tgx101ImeEnd - tgx101CommandsClosedHeight + tgx101Lift;
      if (atPanel >= 0 && shift > atPanel) shift = atPanel;
    }
    if (tgx101ImeShift == shift) return;
    tgx101ImeShift = shift;
    tgx101ApplyFieldShift();
    if (shift == 0f && bottomWrap != null) {
      // the ride is over: the glass is drawn once more in its place, whatever the last frame of the ride took
      bottomWrap.postOnAnimation(() -> {
        for (View glass : new java.util.ArrayList<>(tgx101AllGlass)) tgx101InvalidateTree(glass);
      });
    }
  }

  // TGx101 chat motion (user 2026-10-08 01:0x «делай движок как полагается», like exteraGram / official): ONE rule — the
  // field (with the reply bar) is drawn where it was and glides / rides the keyboard to its new place, and the list's
  // bottom room follows the field's drawn edge every frame (updateFloatingListPadding reads its position on screen). Nothing
  // else moves the list: no list translation, no separate glides, no waiting.
  private float tgx101GrowShift;
  private android.animation.ValueAnimator tgx101GrowGlide;

  /** Leaving / coming back mid-animation (10:59: back swipe while the keyboard was closing) left the field shifted —
   *  the keyboard animation's end never came. Every screen change starts from rest */
  private void tgx101ResetMotion (String why) {
    tgx101ReopenV = -1f;
    if (tgx101ImeShift == 0f && tgx101GrowShift == 0f && !tgx101ImeRiding && !tgx101Closing() && tgx101Lift == 0f) return;
    org.thunderdog.challegram.Tgx101Diag.mark("chat motion: reset on " + why + " (ime " + tgx101ImeShift + ", grow " + tgx101GrowShift + ", riding " + tgx101ImeRiding + ")");
    if (tgx101ImeGlide != null) tgx101ImeGlide.cancel();
    if (tgx101GrowGlide != null) tgx101GrowGlide.cancel();
    tgx101CancelClose();
    tgx101ClearLift();
    tgx101ClearDropHold();
    tgx101ImeRiding = false;
    tgx101ImeStarted = true;
    tgx101ShrinkConfirmed = false;
    tgx101GrowShift = 0f;
    tgx101ImeShift = 0f;
    tgx101ApplyFieldShift();
    // and the list's room at once — waiting the usual 120 ms made the messages jump as the chat came back (11:06:00)
    tgx101ShrinkConfirmed = true;
    updateFloatingListPadding();
    tgx101ShrinkConfirmed = false;
  }

  private float tgx101FieldShift () {
    return tgx101ImeShift + tgx101GrowShift - tgx101Lift;
  }

  private void tgx101ApplyFieldShift () {
    if (bottomWrap != null) bottomWrap.setTranslationY(tgx101EmojiTranslation + tgx101FieldShift());
    InlineResultsWrap suggestions = context().getInlineResultsView();
    if (suggestions != null && suggestions.getParent() != null) suggestions.tgx101FollowField(); // the card of stickers over the field
    // (user video 2026-11-03 18:31 «поле ввода едет за подложкой», log 19:17: the white strip under the docked field stood at
    // the keyboard's final top from the first frame, the field rode up through it) — the strip rides with the field
    if (bottomSpace != null) bottomSpace.setTranslationY(tgx101ImeShift - tgx101Lift);
    if (tgx101BottomHaze != null && tgx101BottomHaze.getTranslationY() != tgx101ImeShift - tgx101Lift) {
      tgx101BottomHaze.setTranslationY(tgx101ImeShift - tgx101Lift); // the veil rides with the field
      tgx101BottomHaze.invalidate(); // the wallpaper under it is another part now
    }
    updateReplyView();
    if (bottomWrap != null) updateButtonsY();
    // (group 2026-12-19 22:07 «открытие клавиатуры и её скрытие как-то не плавно», emulator journal 2026-12-20 02:48): the
    // field moved here, before the frame's layout, but the list's room followed only in the pre-draw — laid out a frame
    // later: opening, the newest message went under the field by up to 287 px; closing, a 322 px gap opened under it.
    // While the field rides, the room is put now, so the list is laid out in this same frame
    // (lint, 21.12) isInLayout is Android 4.3+, and a new line grows the field (a glide) on Android 4.1–4.2 too: there the
    // room follows in the pre-draw, as before
    if (tgx101ImeMoving() && messagesView != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2 && !messagesView.isInLayout()) updateFloatingListPadding();
    if (tgx101FieldShift() == 0f) {
      tgx101UpdateMicExclusion(); // the field came to rest: the mic's no-back-gesture strip where it stands now
      if (BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("chat motion: field in place (top " + (bottomWrap != null ? bottomWrap.getTop() : -1) + ", translation " + (bottomWrap != null ? bottomWrap.getTranslationY() : 0) + ")");
    }
  }

  // TGx101 (user 2026-10-11 «чат должен плавно двигаться вслед за полосой ввода»): a new line grows the field at the TOP
  // only — the capsule's top edge (drawn and clipped) starts where it was and rises to its new place in 160 ms, the
  // buttons and the bottom stay; the reply bar and the list's bottom room follow that drawn edge every frame. (The old
  // glide moved the whole field with its buttons down and back up — user 2026-10-08 21:33 «прыгающие стрелка и смайлы».)
  private float tgx101TopReveal;
  private android.animation.ValueAnimator tgx101RevealAnimator;

  /** The field's top is gliding to a new height right now (a field emptied by sending shrinks over 250 ms) */
  public boolean tgx101IsFieldRevealing () {
    return tgx101RevealAnimator != null && tgx101RevealAnimator.isRunning();
  }

  /** How far the field's top glide has gone (ms), so a glide started with it can run on the same clock */
  public long tgx101RevealPlayTime () {
    return tgx101RevealAnimator != null && tgx101RevealAnimator.isRunning() ? tgx101RevealAnimator.getCurrentPlayTime() : 0;
  }

  public static final long TGX101_REVEAL_DURATION = 250;

  public static android.view.animation.Interpolator tgx101RevealCurve () {
    return androidx.core.view.animation.PathInterpolatorCompat.create(.25f, .1f, .25f, 1f);
  }

  private void tgx101RevealGrowth (int delta) {
    // a shrinking field draws its top above its own bounds while it comes down — the container must not cut it off (it
    // showed the chat through that strip and tore the reply bar off the field for a moment, user 2026-10-11)
    if (delta < 0 && bottomWrap != null && bottomWrap.getParent() instanceof ViewGroup && (android.os.Build.VERSION.SDK_INT < 18 || ((ViewGroup) bottomWrap.getParent()).getClipChildren())) {
      ((ViewGroup) bottomWrap.getParent()).setClipChildren(false);
    }
    if (tgx101RevealAnimator != null) tgx101RevealAnimator.cancel();
    float from = tgx101TopReveal + delta;
    tgx101RevealAnimator = android.animation.ValueAnimator.ofFloat(from, 0f);
    // TGx101 (user 2026-10-13 «ход поля ввода намного резче, чем в exteraGram — у нас резко, там плавно»): 160 ms with a
    // strong deceleration put most of the move into the first frames — the field and the chat behind it jumped. Like the
    // official app: longer, with a soft start and a soft stop (the chat follows the same curve)
    // (user 2026-11-18 «точно как в оффе», frame by frame): emptied by sending, the field goes down at once and stops
    // softly, with the words flying out of it — the soft start held everything still for ~100 ms
    boolean bySend = delta < 0 && tgx101JustSent();
    tgx101RevealAnimator.setDuration(bySend ? TGX101_SEND_DURATION : TGX101_REVEAL_DURATION);
    tgx101RevealAnimator.setInterpolator(bySend ? tgx101SendCurve() : tgx101RevealCurve());
    tgx101RevealAnimator.addUpdateListener(a -> tgx101SetTopReveal((float) a.getAnimatedValue()));
    tgx101SetTopReveal(from);
    tgx101RevealAnimator.start();
  }

  // (user 2026-12-14 «текст не помещается в поле ввода, обрезается»; «не нужно латку, если не знаешь причину — только логи»):
  // the text is drawn shifted while a new line's growth glides; whether a glide cut off on the way leaves that shift (the
  // text off its place, cut by the field's edge) is only written down here — once, with what the field was doing
  private float tgx101StuckRevealLogged;

  private void tgx101CheckStuckReveal () {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG) return;
    if (tgx101TopReveal == 0f || (tgx101RevealAnimator != null && tgx101RevealAnimator.isRunning())) {
      tgx101StuckRevealLogged = 0f;
      return;
    }
    if (tgx101StuckRevealLogged == tgx101TopReveal) return;
    tgx101StuckRevealLogged = tgx101TopReveal;
    org.thunderdog.challegram.Tgx101Diag.mark("field: the text stays shifted by " + tgx101TopReveal + " px with no glide running (field " + (bottomWrap != null ? bottomWrap.getHeight() : -1) + " px, input " + (inputView != null ? inputView.getHeight() + " px, " + inputView.getLineCount() + " lines, scroll " + inputView.getScrollY() : "none") + ", ime shift " + tgx101ImeShift + ", grow " + tgx101GrowShift + ")");
  }

  private void tgx101SetTopReveal (float reveal) {
    if (tgx101TopReveal == reveal) return;
    tgx101TopReveal = reveal;
    if (inputView != null) inputView.tgx101SetContentShift(reveal); // the text rides with the field's top
    if (bottomWrap != null) {
      bottomWrap.invalidate();
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) bottomWrap.invalidateOutline();
    }
    updateReplyView();
    updateFloatingListPadding();
  }

  /** The field's own height changed by {@code delta} (a new line, attachments, reply…): its top glides there */
  private void tgx101GlideGrowth (int delta) {
    if (tgx101GrowGlide != null) tgx101GrowGlide.cancel();
    float from = tgx101GrowShift + delta; // drawn where its top was
    tgx101GrowGlide = android.animation.ValueAnimator.ofFloat(from, 0f);
    tgx101GrowGlide.setDuration(180);
    tgx101GrowGlide.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    tgx101GrowGlide.addUpdateListener(a -> {
      tgx101GrowShift = (float) a.getAnimatedValue();
      tgx101ApplyFieldShift();
    });
    tgx101GrowShift = from;
    tgx101ApplyFieldShift();
    tgx101GrowGlide.start();
  }

  // (vivo 2026-12-21 14:30:03, journal: the keyboard rose to 54 %, was «hidden» with no animation, then shown again 30 ms later
  // from zero — the field fell under the screen's edge for 3 frames and rose again; emulator, the test keyboard's «flicker»:
  // an instant hide animation then a new rise — the field jumped to the top for a frame, then to the bottom): a drop in the
  // middle of a rise isn't trusted at once. The field stays where it is drawn up to 100 ms: shown again — it waits there
  // until the new keyboard reaches it and rides on with it; not — it goes down by itself, as a close
  private static final long TGX101_DROP_WAIT_MS = 100;
  private @Nullable Object tgx101RiseAnim, tgx101CatchAnim, tgx101DropIgnored; // WindowInsetsAnimation (Android 11+): Object so Android 4–10 never resolve the type
  private float tgx101RiseV = -1f, tgx101HoldV = -1f, tgx101CatchV = -1f;
  private long tgx101HoldAt;
  private boolean tgx101HoldTentative;
  private @Nullable View tgx101RideView;
  private final Runnable tgx101HoldRelease = () -> {
    if (tgx101HoldV < 0f) return;
    int now = tgx101RideView != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? tgx101BottomInset(tgx101RideView.getRootWindowInsets()) : 0;
    float from = now - tgx101HoldV - tgx101Lift;
    tgx101ClearLift();
    org.thunderdog.challegram.Tgx101Diag.mark("keyboard drop: a real close — no keyboard in " + TGX101_DROP_WAIT_MS + " ms, the field goes down from " + Math.round(tgx101HoldV) + "px (layout " + now + "px)");
    tgx101HoldV = -1f;
    tgx101HoldTentative = false;
    if (tgx101DropIgnored == null) tgx101ImeRiding = false; // nothing of the keyboard's runs any more
    tgx101GlideImeFrom(from);
  };

  private void tgx101EnterDropHold (String why, boolean tentative) {
    tgx101HoldV = tgx101RiseV;
    tgx101HoldAt = android.os.SystemClock.uptimeMillis();
    tgx101HoldTentative = tentative;
    if (!tentative) tgx101DropIgnored = tgx101RiseAnim; // the rise that lost its room: its later frames don't move the field
    tgx101RiseAnim = null;
    org.thunderdog.challegram.Tgx101Diag.mark("keyboard drop: " + why + " mid-rise — the field waits at " + Math.round(tgx101HoldV) + "px up to " + TGX101_DROP_WAIT_MS + " ms");
    if (tgx101RideView != null) {
      tgx101RideView.removeCallbacks(tgx101HoldRelease);
      tgx101RideView.postDelayed(tgx101HoldRelease, TGX101_DROP_WAIT_MS);
    }
  }

  private void tgx101ClearDropHold () {
    tgx101HoldV = -1f;
    tgx101CatchV = -1f;
    tgx101CatchAnim = null;
    tgx101RiseAnim = null;
    tgx101DropIgnored = null;
    tgx101HoldTentative = false;
    if (tgx101RideView != null) tgx101RideView.removeCallbacks(tgx101HoldRelease);
  }

  @android.annotation.TargetApi(Build.VERSION_CODES.R)
  private void tgx101RideKeyboard (View view) {
    org.thunderdog.challegram.Tgx101Diag.mark("keyboard ride: attached to the chat");
    tgx101RideView = view;
    // after the layout, before the frame is drawn: a keyboard's room gone with no animation while it rose, and the held field
    // kept where it is drawn whatever the layout did
    view.getViewTreeObserver().addOnPreDrawListener(() -> {
      if (tgx101RiseAnim == null && tgx101HoldV < 0f) return true;
      int now = tgx101BottomInset(view.getRootWindowInsets());
      if (tgx101HoldV < 0f && tgx101RiseAnim != null && tgx101RiseV >= 0f && now < tgx101ImeEnd - Screen.dp(40f) && ((android.view.WindowInsetsAnimation) tgx101RiseAnim).getInterpolatedFraction() < .97f) {
        tgx101EnterDropHold("the keyboard's room gone (" + tgx101ImeEnd + " → " + now + "px) with no animation", false);
      }
      if (tgx101HoldV >= 0f) tgx101SetImeShift(now - tgx101HoldV);
      return true;
    });
    view.setWindowInsetsAnimationCallback(new android.view.WindowInsetsAnimation.Callback(android.view.WindowInsetsAnimation.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
      private @Nullable android.view.WindowInsetsAnimation ime;

      @Override
      public void onPrepare (@NonNull android.view.WindowInsetsAnimation animation) {
        // (user video 2026-10-28 20:06 «после отправки посмотри на чат»): the share sheet's own keyboard went down as it
        // sent, the chat under it rode that keyboard and, the sheet gone mid-way, came out 63 px up and slid down. A
        // keyboard opened by a window over the chat is not the chat's
        boolean notOurs = context().getCurrentPopupWindow() != null && (inputView == null || !inputView.hasFocus());
        if ((animation.getTypeMask() & android.view.WindowInsets.Type.ime()) != 0 && !isDestroyed() && !notOurs && !context().tgx101IsKeyboardHeld(inputView)) {
          if (tgx101HoldV < 0f && tgx101RiseAnim != null && tgx101RiseAnim == ime && tgx101RiseV >= 0f && ((android.view.WindowInsetsAnimation) tgx101RiseAnim).getInterpolatedFraction() < .97f) {
            tgx101EnterDropHold("a new keyboard animation", true); // a hide from where the keyboard is goes on as usual (onProgress)
          }
          tgx101ReopenV = tgx101Closing() ? tgx101ImeEnd - tgx101ImeShift : -1f;
          tgx101CancelClose();
          tgx101RiseEndedAt = 0;
          ime = animation;
          tgx101ImeRiding = true;
          tgx101ImeStart = tgx101BottomInset(view.getRootWindowInsets());
          tgx101ImeStarted = false;
          tgx101HeldFrames = 0;
          tgx101ShrinkConfirmed = true; // the keyboard's padding change applies at once — the shift covers it
        }
      }

      @NonNull
      @Override
      public android.view.WindowInsetsAnimation.Bounds onStart (@NonNull android.view.WindowInsetsAnimation animation, @NonNull android.view.WindowInsetsAnimation.Bounds bounds) {
        if (animation == ime) {
          tgx101ImeEnd = tgx101BottomInset(view.getRootWindowInsets());
          if (tgx101HoldV >= 0f && tgx101ImeEnd > tgx101HoldV) {
            // shown again: the field waits where it is until this keyboard reaches it
            org.thunderdog.challegram.Tgx101Diag.mark("keyboard drop: false — shown again " + (android.os.SystemClock.uptimeMillis() - tgx101HoldAt) + " ms later, the field goes on from " + Math.round(tgx101HoldV) + "px (keyboard from " + tgx101ImeStart + " to " + tgx101ImeEnd + "px)");
            if (tgx101RideView != null) tgx101RideView.removeCallbacks(tgx101HoldRelease);
            tgx101CatchV = tgx101HoldV + tgx101Lift;
            tgx101ClearLift();
            tgx101CatchAnim = animation;
            tgx101DropIgnored = null;
            tgx101HoldV = -1f;
            tgx101HoldTentative = false;
            tgx101SetImeShift(tgx101ImeEnd - Math.max(tgx101CatchV, tgx101ImeStart));
          } else if (tgx101HoldV < 0f && tgx101ReopenV > tgx101ImeStart && tgx101ImeEnd > tgx101ReopenV) {
            // asked for again while the field was still coming down: it turns back from where it is
            org.thunderdog.challegram.Tgx101Diag.mark("keyboard ride: shown again mid-close, the field turns at " + Math.round(tgx101ReopenV) + "px");
            tgx101CatchV = tgx101ReopenV;
            tgx101CatchAnim = animation;
            tgx101SetImeShift(tgx101ImeEnd - tgx101CatchV);
          } else if (tgx101HoldV < 0f && tgx101ImeStart - tgx101ImeEnd >= Screen.dp(40f)) {
            // a strip taken off just before the close was still gliding: from where the field is drawn
            float gliding = tgx101ImeGlide != null && tgx101ImeGlide.isRunning() ? tgx101ImeShift : 0f;
            float strip = tgx101Lift, from = tgx101ImeStart + strip + Math.max(0f, -gliding);
            tgx101ClearLift();
            tgx101StartClose(from, tgx101ImeEnd, tgx101ImeStart, strip);
            tgx101SetImeShift(tgx101ImeEnd - from);
          } else if (tgx101HoldV < 0f) {
            tgx101SetImeShift(tgx101ImeEnd - tgx101ImeStart); // the first frame already in place, before any progress
          }
          tgx101ReopenV = -1f;
          if (tgx101ImeEnd > tgx101ImeStart) {
            tgx101ClearLift();
            tgx101StripTaken = false;
            tgx101RiseTold = tgx101ImeEnd;
            tgx101RiseAnim = animation;
            tgx101RiseV = tgx101CatchAnim == animation ? Math.max(tgx101CatchV, tgx101ImeStart) : tgx101ImeStart;
          }
          if (tgx101AwaitingRealIme && tgx101ImeEnd != tgx101ImeStart) {
            tgx101AwaitingRealIme = false;
            context().tgx101ReleaseHeldDraw(); // the real keyboard animation: the shift is in place, draw on
          }
          tgx101ImeStarted = true;
          // (vivo 2026-12-20 09:31, the same keyboard opened in «Клод TGX» recorded here and in the reference, the keys and the
          // field found in every frame): the reference's field stays 201 px over the keys in every frame — it follows the
          // keyboard's own animation. An own 250 ms curve (tried 12-20) started slower than the keyboard: it covered the
          // field for 4 frames and the field caught up 50 → 9 px behind it. The field follows the keyboard's progress
          tgx101UpdateKeyboardFiller(); // the panel goes before the first frame of the slide
          tgx101RunPendingReply(); // a reply waiting for the keyboard slides in with it
          org.thunderdog.challegram.Tgx101Diag.mark("keyboard ride: from " + tgx101ImeStart + " to " + tgx101ImeEnd + "px, " + animation.getDurationMillis() + " ms, bounds " + bounds.getLowerBound().bottom + "…" + bounds.getUpperBound().bottom);
          tgx101TraceMotion("keyboard " + (tgx101ImeEnd > tgx101ImeStart ? "up" : "down"));
          if (TGX101_MOTION_TRACE) org.thunderdog.challegram.Tgx101FrameTrace.start(context(), tgx101ImeEnd > tgx101ImeStart ? "keyboard-up" : "keyboard-down");
          tgx101ProgressLogs = 0;
        }
        return bounds;
      }

      // (user 2026-11-02 «при открытии экран мигнул», frames 11:14:20; as the official app's AdjustPanLayoutHelper does):
      // back in the app the keyboard comes with an «animation» already at 100 % on its first step — the field and the
      // messages jumped in one frame. Then the field glides there by itself over 250 ms, not following that animation
      private boolean ownGlide;
      private boolean caughtMidRise; // the field has just been put elsewhere in one step: lay the messages out now

      @NonNull
      @Override
      public android.view.WindowInsets onProgress (@NonNull android.view.WindowInsets insets, @NonNull java.util.List<android.view.WindowInsetsAnimation> running) {
        if (ime != null && running.contains(ime) && (tgx101HoldV >= 0f || ime == tgx101DropIgnored)) {
          int at = tgx101BottomInset(insets);
          if (tgx101HoldV >= 0f && tgx101HoldTentative && ime != tgx101DropIgnored) {
            if (at >= tgx101HoldV - Screen.dp(40f)) {
              // a close from where the keyboard was: an ordinary one, the field rides it
              org.thunderdog.challegram.Tgx101Diag.mark("keyboard drop: a close from the keyboard's place (" + at + "px) — rides it as usual");
              if (tgx101RideView != null) tgx101RideView.removeCallbacks(tgx101HoldRelease);
              // (emulator 2026-12-22): asked away mid-rise the system shows the keyboard whole for a frame, then takes it
              // down — the field is over it at once, as in the reference
              float strip = tgx101Lift, from = Math.max(tgx101HoldV, at) + strip;
              tgx101ClearLift();
              tgx101HoldV = -1f;
              tgx101StartClose(from, tgx101ImeEnd, at, strip);
              caughtMidRise = true;
              tgx101HoldTentative = false;
            } else {
              tgx101HoldTentative = false;
              tgx101DropIgnored = ime; // its frames don't move the field: it waits, then goes down by itself
              org.thunderdog.challegram.Tgx101Diag.mark("keyboard drop: the new animation starts at the bottom already (" + at + "px) — waiting");
            }
          }
          if (tgx101HoldV >= 0f || ime == tgx101DropIgnored) {
            view.postInvalidateOnAnimation();
            return insets;
          }
        }
        if (ime != null && running.contains(ime) && ime == tgx101CatchAnim) {
          // (vivo 15:00:22.7, user «выехала с запозданием, с пролагом»): waiting until the new keyboard reached the field stood it
          // still ~50 ms. It goes on at once on the keyboard's own curve, from where it is to the end — arriving with the keyboard
          int at = tgx101BottomInset(insets);
          float f = ((android.view.WindowInsetsAnimation) ime).getInterpolatedFraction();
          int strip = tgx101ImeEnd > tgx101ImeStart && tgx101MayLift() ? tgx101AwaitedGrowth(tgx101ImeEnd) : 0;
          float v = tgx101CatchV + (tgx101ImeEnd + strip - tgx101CatchV) * f - strip;
          if (tgx101ImeEnd >= tgx101ImeStart) v = Math.max(v, at); // the keyboard never covers the field
          if (strip > 0 && !tgx101StripTaken) tgx101Lift = strip; // drawn by the shift below
          tgx101RiseV = v;
          tgx101SetImeShift(tgx101ImeEnd - v);
          view.postInvalidateOnAnimation();
          return insets;
        }
        if (ime != null && running.contains(ime)) {
          if (ime == tgx101RiseAnim) {
            tgx101RiseV = tgx101BottomInset(insets);
            // the strip is drawn over the told height from the keyboard's first frame: the whole of it at once
            if (tgx101Lift == 0f && !tgx101StripTaken && tgx101MayLift()) {
              float strip = tgx101AwaitedGrowth(tgx101ImeEnd);
              if (strip > 0f) {
                tgx101SetLift(strip);
                caughtMidRise = true; // the messages with it, in this same frame
              }
            }
          }
          if (tgx101ProgressLogs < 4) {
            tgx101ProgressLogs++;
            org.thunderdog.challegram.Tgx101Diag.mark("keyboard ride: progress " + Math.round(ime.getInterpolatedFraction() * 100) + " %, inset " + tgx101BottomInset(insets));
            if (!ownGlide && !tgx101Closing() && tgx101ProgressLogs == 1 && ime.getInterpolatedFraction() >= .9f && Math.abs(tgx101ImeEnd - tgx101ImeStart) >= Screen.dp(40f)) {
              ownGlide = true;
              tgx101GlideImeFrom(tgx101ImeShift);
            }
          }
          if (ownGlide) {
            view.postInvalidateOnAnimation();
            return insets;
          }
          if (tgx101Closing()) {
            tgx101CloseKeys = tgx101CloseKeysAt(tgx101BottomInset(insets));
            tgx101SetImeShift(tgx101ImeEnd - Math.max(tgx101CloseV, tgx101CloseKeys));
          } else {
            tgx101SetImeShift(tgx101ImeEnd - tgx101BottomInset(insets));
          }
          if (caughtMidRise) {
            caughtMidRise = false;
            tgx101LayListNow();
          }
          // user 2026-10-08 21:45 «не могу свернуть смайлы кнопкой клавиатуры»: emoji → keyboard the field doesn't move (the
          // shift stays 0), nothing was redrawn and the keyboard's own animation stood at 21 % for a second (no app
          // frames, gfxinfo). A frame on every step keeps it going
          view.postInvalidateOnAnimation();
        }
        return insets;
      }

      @Override
      public void onEnd (@NonNull android.view.WindowInsetsAnimation animation) {
        if (animation == ime && tgx101PendingEdit != null) {
          view.post(MessagesController.this::tgx101RunPendingEdit); // «Edit»: the text goes in once the keyboard is up
        }
        if (animation == ime && tgx101ImeEnd == tgx101ImeStart && tgx101ImeStart == 0 && inputView != null && inputView.hasFocus() && !context().isKeyboardVisible()) {
          // (11:33:16) a keyboard «animation» of no height while the field asks for the keyboard: the real one follows
          // within ~50 ms and the window shrinks before it — hold the frames until it starts
          tgx101AwaitingRealIme = true;
          context().tgx101HoldDrawBriefly(150, "a keyboard animation of no height, the real one coming");
        }
        if (animation == ime && animation == tgx101RiseAnim && tgx101HoldV < 0f && tgx101RiseV >= 0f && animation.getInterpolatedFraction() < .97f) {
          // the rise ended before its end (the emulator's flicker: then an instant hide and a new rise): not trusted yet
          tgx101EnterDropHold("the rise cut short at " + Math.round(animation.getInterpolatedFraction() * 100) + " %", true);
        }
        if (animation == tgx101RiseAnim) tgx101RiseAnim = null;
        if (animation == tgx101CatchAnim) {
          tgx101CatchAnim = null;
          tgx101CatchV = -1f;
        }
        if (animation == ime && (tgx101HoldV >= 0f || animation == tgx101DropIgnored)) {
          // held (or gliding down by itself): this animation's end doesn't put the field anywhere
          if (animation == tgx101DropIgnored) tgx101DropIgnored = null;
          ime = null;
          tgx101ImeRiding = tgx101HoldV >= 0f; // the list's room keeps following the held field
          tgx101ShrinkConfirmed = false;
          return;
        }
        if (animation == ime) {
          if (tgx101ImeEnd > tgx101ImeStart) {
            tgx101RiseEndedAt = android.os.SystemClock.uptimeMillis();
            if (tgx101Lift > 0f && bottomWrap != null) {
              bottomWrap.removeCallbacks(tgx101LiftTimeout);
              bottomWrap.postDelayed(tgx101LiftTimeout, TGX101_GROW_WAIT_MS);
            }
          }
          ime = null;
          tgx101ImeRiding = false;
          tgx101ShrinkConfirmed = false;
          if (ownGlide) {
            ownGlide = false; // the own glide finishes by itself
          } else if (tgx101Closing()) {
            tgx101CloseKeys = tgx101ImeEnd; // the keyboard is gone, the curve goes on to its end
          } else {
            tgx101SetImeShift(0f);
          }
        }
      }
    });
  }

  // TGx101: floating message field — a rounded capsule with a shadow; the bottom padding (gap) stays transparent

  // user 2026-10-14 («поле ввода стыкуется с медиа»; then «подгони поле тоже» to exteraGram): bubbles start 12 dp from
  // the edge now, the field 8 dp — it reaches 4 dp past them, as in exteraGram
  private static final float FLOATING_INPUT_SIDE = 8f, FLOATING_INPUT_BOTTOM = 8f, FLOATING_INPUT_RADIUS = 18f, FLOATING_INPUT_ALPHA = 1f; // see-through (.85) was tried: file icons and messages under it showed through, user rejected
  // TGx101 (user 2026-10-07 19:05, mockup «Поле-ввода-углы» variant В): corners like a message bubble (18), 65 % over a blur of
  // what's under the field on Android 12+; without the blur (older Android) the text under it would show through, so 90 % there
  private static final float FLOATING_INPUT_ALPHA_BLUR = .65f, FLOATING_INPUT_ALPHA_NO_BLUR = .9f, FLOATING_INPUT_BLUR_DP = 14f;
  private boolean floatingInput, floatingLook;
  /** TGx101: the menu → field transition snapshot draws the field's contents without its capsule */
  public boolean tgx101NoFieldShape;

  /** The floating field (with the reply bar) for the menu → field transition, or null */
  @Override
  public @Nullable View tgx101BottomCapsule () {
    return floatingLook && bottomWrap != null && bottomWrap.getVisibility() == View.VISIBLE && !emojiShown && !commandsShown ? bottomWrap : null;
  }

  /** TGx101: the recording bar takes the floating field's shape (mockup «Запись-голосового» 1) */
  // TGx101 (approved mockup «Поле ввода — классика», variant Б, user 2026-10-23): the docked field — the theme's panel,
  // on it a «well» for the words (a rectangle with 10 dp corners, a shade off the panel) from the smile to the clip; the
  // send / mic button stands beside it on its own rounded square
  private static final boolean TGX101_FIELD_CARD = false; // (user 2026-11-13 «возвращаем старый стиль»): kept, off

  private void tgx101DrawWell (Canvas c, View wrap) {
    int w = wrap.getWidth(), h = wrap.getHeight() - wrap.getPaddingBottom();
    if (w <= 0 || h <= 0) return;
    int filling = Theme.fillingColor();
    float top = tgx101TopReveal; // a growing field's top rises, a shrinking one comes down (above its own bounds)
    int gap = wrap.getHeight() - h;
    if (TGX101_FIELD_CARD && gap > 0) {
      // (user 2026-11-13, mockup «Низ поля ввода» variant В «посмотрим вживую»): the field is a card with round bottom
      // corners lying on a darker base — the room under it (the gesture bar's or the buttons') reads as its base, not as
      // more empty field
      int base = me.vkryl.core.ColorUtils.compositeColor(filling, Theme.isDark() ? 0x47000000 : 0x12000000);
      c.drawRect(0, Math.max(top, h - Screen.dp(20f)), w, wrap.getHeight(), Paints.fillingPaint(base));
      android.graphics.RectF card = Paints.getRectF();
      float r = Screen.dp(18f);
      card.set(0, top, w, h);
      c.drawRoundRect(card, r, r, Paints.fillingPaint(filling));
      c.drawRect(0, top, w, Math.max(top, h - r), Paints.fillingPaint(filling)); // only the bottom corners round
    } else {
      c.drawRect(0, top, w, wrap.getHeight(), Paints.fillingPaint(filling));
    }
    // variant А (flat): the panel with no line on top (user 2026-11-15 «поле выделяется серой полосой вверху — не нужно»);
    // variant Б adds the well
    // (user 2026-11-18 «нужно тонкое разделение между цитатой и полем ввода, мы раньше её убрали»): with a reply / edit /
    // forward bar over the field the hairline comes back between them, fading in and out with the bar
    float tgx101Quote = replyBarView != null && replyBarView.getVisibility() == View.VISIBLE ? MathUtils.clamp(getReplyOffset() / (float) Screen.dp(48f)) : 0f;
    // (user 2026-11-26 «на файлах полоска в поле ввода отличается… обычно темнее» — the thin line): the same hairline under
    // the attached files' strip
    if (attachedFiles != null && hasAttachedFiles()) tgx101Quote = Math.max(tgx101Quote, MathUtils.clamp(attachedFiles.getVisibleFactor()));
    if (tgx101Quote > 0f) {
      c.drawRect(0, top, w, top + Math.max(1, Screen.dp(.5f)), Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(tgx101Quote, Theme.separatorColor())));
    }
    // (user 2026-12-07) the classic field's plain grey line at its bottom, its own switch (MagiX → Input field)
    if (Settings.instance().tgx101FieldLine()) c.drawRect(0, h, w, h + Math.max(1, Screen.dp(.5f)), Paints.fillingPaint(Theme.separatorColor()));
    if (!Settings.instance().tgx101InputWell()) return;
    int wash = Theme.isDark() ? 0x0dffffff : 0x0f1e3a5a;
    int well = me.vkryl.core.ColorUtils.compositeColor(filling, wash);
    android.graphics.RectF r = Paints.getRectF();
    float side = Screen.dp(6f), slot = Screen.dp(54f), vertical = Screen.dp(6f);
    if (Lang.rtl()) {
      r.set(slot, vertical, w - side, h - vertical);
    } else {
      r.set(side, vertical, w - slot, h - vertical);
    }
    c.drawRoundRect(r, Screen.dp(10f), Screen.dp(10f), Paints.fillingPaint(well));
  }

  public boolean tgx101FloatingInput () {
    return floatingInput;
  }

  /** the capsule look (not the docked panel) — both run on the one engine */
  public boolean tgx101FloatingLook () {
    return floatingLook;
  }

  private boolean tgx101ShrinkPending, tgx101ShrinkConfirmed;
  private boolean tgx101AwaitingRealIme;
  private int tgx101PendingPadding;
  private final Runnable tgx101ApplyPending = () -> {
    tgx101ShrinkPending = false;
    tgx101ShrinkConfirmed = true;
    updateFloatingListPadding(); // measured again: applies only what the field still is
    tgx101ShrinkConfirmed = false;
  };

  // TGx101 (user 2026-10-07 22:47 «смещение чата, когда увеличивается поле ввода, слишком резкое — плавно, как в exteraGram»):
  // the new padding moves the messages at once; they're drawn where they were and glide to the new place
  private float tgx101ListBaseY, tgx101PaddingShift;
  private android.animation.ValueAnimator tgx101GlideAnimator;

  private long tgx101LastPaddingChange;

  // TGx101 (user 2026-10-08 00:3x «таких рывков даже в официальном нет… может, твой движок тут неуместен — верни как в стоке»):
  // the keyboard ride, the list glide and the late-keyboard glide fought each other — off in chats, as before
  private static final boolean TGX101_CHAT_KEYBOARD_ENGINE = true; // user 2026-10-08 «релиз не так плавно, как тестовая» — on everywhere; // test builds only

  private void tgx101GlideList (int delta) {
    // TGx101 (11.10): only a shrinking field (a line erased, the reply bar gone) — growth follows the field's drawn top
    if (delta >= 0 || tgx101TopReveal != 0f || (tgx101RevealAnimator != null && tgx101RevealAnimator.isRunning())) return;
    long now = android.os.SystemClock.uptimeMillis();
    boolean following = now - tgx101LastPaddingChange < 150;
    tgx101LastPaddingChange = now;
    if (tgx101ImeMoving()) return; // the keyboard animation moves the list itself
    // (user 2026-12-06 09:51 «чат съехал вниз, когда он и так был внизу, тем более так резко»): this screen is reused — a
    // chat opened right after one left with the keyboard up got that keyboard's room (1347 instead of 244); put right 10 ms
    // later, the room glided 1103 px down in 0.1 s while the chat slid in. A chat not on screen yet takes its room at once
    if (!isFocused()) {
      if (tgx101GlideAnimator != null) tgx101GlideAnimator.cancel();
      if (tgx101PaddingShift != 0f) {
        tgx101PaddingShift = 0f;
        messagesView.setTranslationY(tgx101ListBaseY);
      }
      return;
    }
    // the field animates its own height (a new line): the padding already follows it frame by frame — a glide on every
    // step made it jerky (Vivo 00:02:58, six steps in 40 ms)
    if (following) return;
    if (Math.abs(delta) < Screen.dp(2f) || !messagesView.isShown() || !androidx.core.view.ViewCompat.isLaidOut(messagesView)) return;
    float from = tgx101PaddingShift + delta;
    if (tgx101GlideAnimator != null) tgx101GlideAnimator.cancel();
    tgx101GlideAnimator = android.animation.ValueAnimator.ofFloat(from, 0f);
    tgx101GlideAnimator.setDuration(220);
    tgx101GlideAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    tgx101GlideAnimator.addUpdateListener(a -> {
      tgx101PaddingShift = (float) a.getAnimatedValue();
      messagesView.setTranslationY(tgx101ListBaseY + tgx101PaddingShift);
    });
    tgx101PaddingShift = from;
    messagesView.setTranslationY(tgx101ListBaseY + tgx101PaddingShift);
    tgx101GlideAnimator.start();
  }

  private boolean tgx101PaddingSkippedLeaving;
  private boolean tgx101Leaving; // was focused, lost it: going away (or covered by the next screen)
  private int tgx101RestPadding = -1;
  // (black box 2026-10-29 20:17, a channel opened from «Газета»: «rest room 0 → 218 (opened again)», then «list padding
  // 218 → 0» and a jump of 117 px caught): this screen is reused for another chat — the room remembered for the chat left
  // before (a group with its field) was put on a channel with none. It is put back only on the chat it was taken from
  private long tgx101RestPaddingChatId;

  /** (user 2026-10-22 «отправить сообщение и выйти, не скрывая клавиатуру — при повторном заходе чат подъезжает заново»):
   *  a chat left with the keyboard up kept the keyboard's room (1403 px instead of 259) — measured off screen it can't be
   *  worked out from the field's place — and opened again it slid down to the right one. Put back directly, no glide */
  public void tgx101PutRestRoom (String why) {
    tgx101ApplyRestPadding(why);
  }

  private void tgx101ApplyRestPadding (String why) {
    tgx101ApplyRestPadding(why, false);
  }

  private void tgx101ApplyRestPadding (String why, boolean keyboardGone) {
    if (messagesView == null || tgx101RestPadding <= 0 || messagesView.getPaddingBottom() == tgx101RestPadding) {
      if (keyboardGone) org.thunderdog.challegram.Tgx101Diag.mark("floating input: rest room not put (" + why + ") — " + (messagesView == null ? "no list" : "rest " + tgx101RestPadding + ", now " + messagesView.getPaddingBottom()));
      return;
    }
    // (0.3.446 check): the activity still counts the keyboard as up while it tells the screens it went
    if (!keyboardGone && context().isKeyboardVisible()) return;
    if (tgx101RestPaddingChatId != getChatId()) { // remembered for another chat this screen showed before
      if (keyboardGone) org.thunderdog.challegram.Tgx101Diag.mark("floating input: rest room not put (" + why + ") — remembered for another chat");
      return;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("floating input: rest room " + messagesView.getPaddingBottom() + " → " + tgx101RestPadding + " (" + why + ")");
    if (tgx101GlideAnimator != null) tgx101GlideAnimator.cancel();
    tgx101PaddingShift = 0f;
    messagesView.setTranslationY(tgx101ListBaseY);
    messagesView.setClipToPadding(false);
    messagesView.setPadding(messagesView.getPaddingLeft(), messagesView.getPaddingTop(), messagesView.getPaddingRight(), tgx101RestPadding);
    tgx101PaddingChanged = true;
  }

  private boolean tgx101ResetOnHide;

  // (user 2026-10-22 «после возврата в чат… съезжает вниз каждый раз, должен быть сразу внизу»): the room skipped while
  // leaving is put once the chat is off screen — at once, no glide — so the chat opened again stands at the bottom already
  private void tgx101PaddingAfterLeaving () {
    {
      if (!tgx101PaddingSkippedLeaving || messagesView == null) return;
      tgx101PaddingSkippedLeaving = false;
      tgx101ShrinkConfirmed = true; // no 120 ms wait: nothing on screen to jump
      tgx101OffScreenPass = true; // the navigation may still count as animating at this point
      updateFloatingListPadding();
      tgx101OffScreenPass = false;
      tgx101ShrinkConfirmed = false;
      if (tgx101GlideAnimator != null) tgx101GlideAnimator.end();
      tgx101ApplyRestPadding("left");
    }
  }

  private boolean tgx101OffScreenPass;

  // TGx101 (user 2026-11-03: «логи и чёрный ящик должны писать всё, что связано с анимациями, полем ввода и поведением
  // чатов»): while anything at the bottom of the chat moves — the keyboard, the field, the list's room, the reply / edit
  // bar — one line per frame that changed: the field's top and shift, the list's room and shift, the newest message's
  // bottom and its gap to the field, the keyboard. Own diagnostics builds only (not «Т»); stops after 0.4 s of rest
  private static final boolean TGX101_MOTION_TRACE = org.thunderdog.challegram.BuildConfig.TGX101_DIAG && !org.thunderdog.challegram.BuildConfig.TGX101_TEST;
  private long tgx101MotionUntil;
  private boolean tgx101MotionRunning;
  private String tgx101MotionLast;
  private long tgx101MotionStartedAt;
  private String tgx101MotionWhy;

  public void tgx101TraceMotion (String why) {
    if (!TGX101_MOTION_TRACE || messagesView == null || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.JELLY_BEAN) return;
    long now = android.os.SystemClock.uptimeMillis();
    tgx101MotionUntil = now + 400;
    if (tgx101MotionRunning) return;
    tgx101MotionRunning = true;
    tgx101MotionStartedAt = now;
    tgx101MotionWhy = why;
    tgx101MotionLast = null;
    org.thunderdog.challegram.Tgx101Diag.mark("motion: start (" + why + ")");
    android.view.Choreographer.getInstance().postFrameCallback(tgx101MotionFrame);
  }

  private static String tgx101IdName (View v) {
    try { return v.getResources().getResourceEntryName(v.getId()); } catch (Throwable t) { return String.valueOf(v.getId()); }
  }

  private void tgx101HitsAt (View v, int x, int y, StringBuilder out) {
    if (v.getVisibility() != View.VISIBLE || v.getAlpha() <= 0f) return;
    int[] at = new int[2];
    v.getLocationInWindow(at);
    if (x < at[0] || y < at[1] || x >= at[0] + v.getWidth() || y >= at[1] + v.getHeight()) return;
    boolean draws = v.getBackground() != null || !v.willNotDraw();
    if (draws) {
      String label = v == wallpaperView ? "WALLPAPER" : v == contentView ? "CONTENT" : v == bottomWrap ? "FIELD" : v == getValue() ? "CHAT" : v == messagesView ? "LIST" : v == context().getContentView() ? "ROOT" : v.getId() == android.R.id.content ? "ANDROID_CONTENT" : v.getClass().getSimpleName();
      out.append(" | ").append(label).append(' ').append(at[1]).append('–').append(at[1] + v.getHeight());
      if (v.getBackground() != null) {
        out.append(" bg");
        if (v.getBackground() instanceof android.graphics.drawable.ColorDrawable) out.append(String.format(java.util.Locale.US, " #%08x", ((android.graphics.drawable.ColorDrawable) v.getBackground()).getColor()));
      }
      if (v.getId() != View.NO_ID) {
        try { out.append(" id ").append(v.getResources().getResourceEntryName(v.getId())); } catch (Throwable ignored) { }
      }
      View parent = v.getParent() instanceof View ? (View) v.getParent() : null;
      if (parent != null) out.append(" in ").append(parent == contentView ? "CONTENT" : parent == bottomWrap ? "FIELD" : parent == getValue() ? "CHAT" : parent.getClass().getSimpleName() + (parent.getId() != View.NO_ID ? "#" + tgx101IdName(parent) : ""));
      if (Math.abs(v.getTranslationY()) >= 1f) out.append(" ty ").append(Math.round(v.getTranslationY()));
    }
    if (v instanceof android.view.ViewGroup) {
      android.view.ViewGroup g = (android.view.ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) tgx101HitsAt(g.getChildAt(i), x, y, out);
    }
  }

  /** Where the list and each of its parents end on screen, and their bottom padding — the view that cuts the chat short */
  private String tgx101MotionBounds () {
    StringBuilder b = new StringBuilder(", ends:");
    int[] at = new int[2];
    View v = messagesView;
    for (int depth = 0; v != null && depth < 6; depth++) {
      v.getLocationInWindow(at);
      b.append(' ').append(v.getClass().getSimpleName()).append('=').append(at[1] + v.getHeight());
      if (v.getPaddingBottom() != 0) b.append("/p").append(v.getPaddingBottom());
      if (Build.VERSION.SDK_INT >= 18 && v instanceof android.view.ViewGroup && !((android.view.ViewGroup) v).getClipChildren()) b.append("/nc");
      v = v.getParent() instanceof View ? (View) v.getParent() : null;
    }
    return b.toString();
  }

  private final android.view.Choreographer.FrameCallback tgx101MotionFrame = new android.view.Choreographer.FrameCallback() {
    @Override
    public void doFrame (long frameTimeNanos) {
      if (isDestroyed() || messagesView == null) {
        tgx101MotionRunning = false;
        return;
      }
      long now = android.os.SystemClock.uptimeMillis();
      int fieldTop = -1, fieldShift = 0, lastBottom = -1, kb = 0;
      if (bottomWrap != null) {
        int[] at = new int[2];
        bottomWrap.getLocationInWindow(at);
        fieldTop = at[1];
        fieldShift = Math.round(bottomWrap.getTranslationY());
      }
      View newest = manager != null && manager.getLayoutManager() != null ? manager.getLayoutManager().findViewByPosition(0) : null;
      if (newest != null) {
        int[] at = new int[2];
        newest.getLocationInWindow(at);
        lastBottom = at[1] + newest.getHeight();
      }
      androidx.core.view.WindowInsetsCompat insets = androidx.core.view.ViewCompat.getRootWindowInsets(messagesView);
      if (insets != null) kb = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.ime()).bottom;
      String line = "field " + fieldTop + " (ty " + fieldShift + "), list room " + messagesView.getPaddingBottom() + " ty " + Math.round(messagesView.getTranslationY()) +
        ", newest bottom " + (lastBottom < 0 ? "—" : lastBottom + " gap " + (fieldTop >= 0 ? fieldTop - lastBottom : 0)) +
        ", ime " + kb + (tgx101ImeMoving() ? " riding" : "") + (replyBarView != null && replyBarView.getVisibility() == View.VISIBLE ? ", bar a " + Math.round(replyBarView.getAlpha() * 100) + "%" : "") +
        (inputView != null ? ", field h " + (bottomWrap != null ? bottomWrap.getHeight() : 0) : "") + tgx101MotionBounds();
      if (tgx101MotionLast == null && getValue() != null) {
        // the first frame: every view drawing at the left edge, 300 px under the field's final top — what paints there
        StringBuilder hits = new StringBuilder();
        tgx101HitsAt(getValue().getRootView(), 60, Math.min(getValue().getRootView().getHeight() - 10, (fieldTop >= 0 ? Math.min(fieldTop, 2400) : 2300) - 60), hits);
        org.thunderdog.challegram.Tgx101Diag.mark("  motion: at the edge " + hits);
        StringBuilder chain = new StringBuilder();
        int[] wa = new int[2];
        for (View p = wallpaperView; p != null; p = p.getParent() instanceof View ? (View) p.getParent() : null) {
          p.getLocationInWindow(wa);
          String label = p == wallpaperView ? "WALLPAPER" : p == contentView ? "CONTENT" : p == getValue() ? "CHAT" : p == context().getContentView() ? "ROOT" : p.getId() == android.R.id.content ? "ANDROID_CONTENT" : p.getClass().getSimpleName();
          chain.append(' ').append(label).append('=').append(wa[1]).append('–').append(wa[1] + p.getHeight());
          if (p.getPaddingBottom() != 0) chain.append("/p").append(p.getPaddingBottom());
          if (p.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams && ((android.view.ViewGroup.MarginLayoutParams) p.getLayoutParams()).bottomMargin != 0) chain.append("/m").append(((android.view.ViewGroup.MarginLayoutParams) p.getLayoutParams()).bottomMargin);
          if (Build.VERSION.SDK_INT >= 18 && p instanceof android.view.ViewGroup && !((android.view.ViewGroup) p).getClipChildren()) chain.append("/nc");
        }
        org.thunderdog.challegram.Tgx101Diag.mark("  motion: wallpaper chain" + chain);
      }
      if (!line.equals(tgx101MotionLast)) {
        tgx101MotionLast = line;
        org.thunderdog.challegram.Tgx101Diag.mark("  motion +" + (now - tgx101MotionStartedAt) + " ms: " + line);
      }
      if (now < tgx101MotionUntil) {
        android.view.Choreographer.getInstance().postFrameCallback(this);
      } else {
        tgx101MotionRunning = false;
        org.thunderdog.challegram.Tgx101Diag.mark("motion: rest after " + (now - tgx101MotionStartedAt) + " ms (" + tgx101MotionWhy + ")");
      }
    }
  };

  private static final long TGX101_VIEWER_SETTLE_MS = 450; // the viewer's opening flight is over by then
  private long tgx101ViewerSince;
  private final Runnable tgx101PaddingAfterViewer = () -> {
    if (isDestroyed() || messagesView == null) return;
    updateFloatingListPadding();
  };

  private void updateFloatingListPadding () {
    if (!floatingInput || messagesView == null || bottomWrap == null) return;
    if (tgx101ImeRiding && !tgx101ImeStarted) return; // the end-state layout before the ride starts: not real yet
    if (context().tgx101IsRising()) return; // the window scales in after unlocking: positions on screen aren't real (log 00:41:16)
    // TGx101 (Vivo 0.1.552, share sheet still twitching): a window over the chat (share sheet with its own keyboard) made
    // the chat under it relayout for that keyboard (16–17 ms frame while the sheet rose); it catches up once it's closed
    // …but not when the keyboard is this chat's own (user video 2026-11-03 18:31 «рывки при редактировании»): «Edit» in the
    // message menu brings the keyboard up while the menu is still fading out — the room stood at 218 px for 120 ms and
    // then jumped by 1247 px in one frame
    if (context().getCurrentPopupWindow() != null && !(inputView != null && inputView.hasFocus())) return;
    // (user's video 2026-11-09 16:34): a photo opened with the keyboard up — the viewer goes full screen, the keyboard goes
    // down and the field's room was counted with the keyboard's height twice (1356 → 2500 px in one frame): the chat jumped
    // under the photo flying out of it. Under the viewer the chat keeps its place; it catches up once the viewer is gone
    PopupLayout tgx101Popup = context().getCurrentPopupWindow();
    if (tgx101Popup != null && tgx101Popup.getBoundController() instanceof org.thunderdog.challegram.mediaview.MediaViewController) {
      long now = android.os.SystemClock.uptimeMillis();
      if (tgx101ViewerSince == 0) tgx101ViewerSince = now;
      long left = TGX101_VIEWER_SETTLE_MS - (now - tgx101ViewerSince);
      if (left > 0) { // still flying out: the chat stays; caught up once the photo covers the screen
        messagesView.removeCallbacks(tgx101PaddingAfterViewer);
        messagesView.postDelayed(tgx101PaddingAfterViewer, left + 16);
        return;
      }
    } else {
      tgx101ViewerSince = 0;
    }
    // (user 2026-10-22 «притормаживает, если напишешь и сразу выйдешь из чата»): leaving with the keyboard up, the keyboard
    // went down while the chat slid away and the list was laid out again for every step of it — the chat is leaving, its
    // room doesn't matter. If the back is cancelled, onFocus catches up
    // only a chat that was on screen and is leaving — a chat coming in is not focused yet either (0.2.231–0.2.232 held its
    // room at 16 px through the whole opening and the messages slid 243 px at its end, user video 2026-10-22 12:32)
    if (tgx101Leaving && !tgx101OffScreenPass && !isFocused() && navigationController() != null && navigationController().isAnimating()) {
      tgx101PaddingSkippedLeaving = true; // put in onCleanAfterHide, once the chat is off screen
      return;
    }
    // user 2026-10-07 00:08 «нижняя полоса наезжает на текст»: the capsule is lifted above the navigation bar, so the
    // room is everything from its top edge down, not just its height
    int padding = 0;
    if (bottomWrap.getVisibility() == View.VISIBLE) {
      int[] list = tgx101PadListLoc, capsule = tgx101PadCapsuleLoc; // per frame: no new arrays
      messagesView.getLocationInWindow(list);
      bottomWrap.getLocationInWindow(capsule);
      // the list's own translation (the reply bar / attached files lift it, animated) is not room: counting it too made the
      // padding shrink while the reply bar slid in and grow back as it closed — the chat jumped twice (user 2026-10-08 11:18)
      int fromTop = list[1] - Math.round(messagesView.getTranslationY() - tgx101PaddingShift) + messagesView.getHeight() - (capsule[1] + Math.round(tgx101TopReveal));
      // user 2026-10-07 22:57 «вспышки вместо анимаций»: while the chat slides in, the capsule isn't placed yet and was
      // measured near the top (padding 2848 px for 150 ms) — the chat came in empty, then the messages popped in. Even with
      // the keyboard up the capsule sits in the lower part, so a position above the list's upper third is not real yet
      // TGx101 (user video 2026-10-14 13:42 «фото должно быть НАД полем ввода, а оно перемещается само вниз»): a tall field
      // (14+ lines) over the keyboard really does reach above that third — the room was refused and stayed without the
      // keyboard, the last messages sank under the field. The unplaced capsule's BOTTOM is up there too; judge by it
      int listTop = list[1] - Math.round(messagesView.getTranslationY() - tgx101PaddingShift);
      int capsuleBottom = capsule[1] + bottomWrap.getHeight() - listTop;
      if (!androidx.core.view.ViewCompat.isLaidOut(bottomWrap) || bottomWrap.getHeight() == 0 || capsuleBottom < messagesView.getHeight() / 3) {
        fromTop = messagesView.getPaddingBottom() > 0 ? messagesView.getPaddingBottom() - Screen.dp(4f) : bottomWrap.getHeight();
      }
      // the floor is the field itself, not its keyboard room below (0.1.573 09:00: with the keyboard the floor was the
      // whole 1391 px, so the room never followed the field down while it rode the keyboard — the list jumped at once)
      // …and while a grown field's top still glides up, the floor follows that drawn top too (log 2026-11-03 19:54:33,
      // «Изменить»: the field grew 202 → 484 with its glide on, but the floor took its full height at once — the room jumped
      // 218 → 500 in one frame and the messages with it)
      padding = Math.max(bottomWrap.getHeight() - bottomWrap.getPaddingBottom() - Math.max(0, Math.round(tgx101TopReveal)), fromTop) + Screen.dp(4f);
    } else {
      // user 2026-10-08 17:25 (three-button navigation, a channel without the bottom bar): the last post went under the
      // navigation buttons — without the capsule the room is the part of the list behind the navigation bar
      androidx.core.view.WindowInsetsCompat insets = androidx.core.view.ViewCompat.getRootWindowInsets(messagesView);
      int nav = insets != null ? insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars()).bottom : 0;
      // (user 2026-11-06, «Ответы» «чат сильно низко, подними»): with no field the last message sat on the very edge —
      // it now stands 16 dp above whatever is at the bottom
      // (2026-12-10: the newest message's own extra padding went 7 → 3 dp under the floating field — the 4 dp come back here)
      final int air = Screen.dp(16f) + Screen.dp(4f);
      padding = Math.max(padding, air);
      if (nav > 0) {
        int[] list = tgx101PadListLoc;
        messagesView.getLocationInWindow(list);
        int listBottom = list[1] - Math.round(messagesView.getTranslationY()) + messagesView.getHeight();
        int behind = listBottom - (messagesView.getRootView().getHeight() - nav);
        if (behind > 0) padding = behind + air;
      }
    }
    // TGx101 (Vivo 0.1.545 19:38 «после применения экран прыгнул»; 0.1.564 00:17 — a new line): the field changes size for a
    // frame or two while text is rewritten (T9 suggestion: two lines shorter; Enter: one line too tall) and the list jumped
    // there and back. A new padding applies once it holds for 40 ms; with the keyboard moving — at once (the ride covers it)
    int current = messagesView.getPaddingBottom();
    if (!context().isKeyboardVisible() && !tgx101ImeMoving() && messagesView.isShown()) {
      tgx101RestPadding = padding; // the room without the keyboard, put back at once on a chat left with it up
      tgx101RestPaddingChatId = getChatId();
    }
    // …but a field emptied by sending (video 20:16, second jump) shrinks for good: the list follows at once, not 120 ms late
    boolean tgx101Cleared = inputView != null && inputView.getText() != null && inputView.getText().length() == 0;
    boolean tgx101Revealing = tgx101RevealAnimator != null && tgx101RevealAnimator.isRunning(); // the field's top glides down: follow it
    if (padding < current && !tgx101ShrinkConfirmed && !tgx101ImeMoving() && !tgx101Cleared && !tgx101Revealing) {
      if (!tgx101ShrinkPending) {
        tgx101ShrinkPending = true;
        messagesView.postDelayed(tgx101ApplyPending, 120);
      }
      return;
    }
    if (messagesView.getPaddingBottom() != padding) {
      // At the newest message? Stay there, otherwise it ends up under the capsule until the next layout
      // TGx101 (user's log 2026-10-13 11:34, «Не повредит, Одесса» drifted ~18 posts per visit): an empty list, or one
      // not on screen yet, is not «at the newest» — the post below then ran on attach, after the position restore, and
      // threw the channel to the bottom of the loaded page, which was saved as the new place
      boolean atBottom = androidx.core.view.ViewCompat.isAttachedToWindow(messagesView) && messagesView.getAdapter() != null && messagesView.getAdapter().getItemCount() > 0
        && !messagesView.canScrollVertically(1);
      org.thunderdog.challegram.Tgx101Diag.mark("floating input: list padding " + messagesView.getPaddingBottom() + " → " + padding + (atBottom ? " (at bottom)" : ""));
      tgx101TraceMotion("room");
      messagesView.setClipToPadding(false);
      int delta = padding - messagesView.getPaddingBottom();
      messagesView.setPadding(messagesView.getPaddingLeft(), messagesView.getPaddingTop(), messagesView.getPaddingRight(), padding);
      tgx101PaddingChanged = true;
      tgx101GlideList(delta);
      if (atBottom && !tgx101ImeMoving()) {
        messagesView.post(() -> {
          if (manager == null || !manager.tgx101IsRestoringPosition()) messagesView.scrollToPosition(0); // reverse layout: 0 is the newest message
        });
      }
    }
  }

  /** 0 — no reply bar above the floating input, 1 — the reply bar is fully out and joins it into one capsule */
  private float floatingReplyFactor () {
    return replyBarView != null && replyBarView.getVisibility() == View.VISIBLE ? MathUtils.clamp(getReplyOffset() / (float) Screen.dp(48f)) : 0f;
  }

  /** Attached files shown above the floating input (they are the top of the capsule then) */
  private float floatingAttachedFactor () {
    return attachedFiles != null && !needHideAttachedFiles() ? MathUtils.clamp(attachedFiles.getVisibleFactor()) : 0f;
  }

  private float floatingJoinFactor () {
    return Math.max(floatingReplyFactor(), floatingAttachedFactor());
  }

  // user 2026-10-07 11:10 (Xiaomi, «рандомно, не в первый раз»): the closed reply bar sometimes stayed opaque behind the
  // capsule (the last updateReplyView didn't come) and its square corners showed around it — keep it in sync every frame
  private float lastFloatingJoin = -1f;

  // (user video 2026-12-14 12:05, dark theme, the keyboard open): the field's glass kept a light picture from the chat with a
  // sharp edge until a swipe — the keyboard moves the field and the list by their positions (no scroll), and a moved view
  // isn't drawn again, so its blur stayed the old place's. The glass is drawn again whenever the field or the list moved
  private final int[] tgx101GlassLoc = new int[2];
  private int tgx101GlassLastFieldY = Integer.MIN_VALUE, tgx101GlassLastListY = Integer.MIN_VALUE, tgx101GlassLastFieldX = Integer.MIN_VALUE;
  private int tgx101GlassMoves;
  private long tgx101GlassMovesSince;

  private void tgx101GlassFollowMoves () {
    if (!floatingLook || Build.VERSION.SDK_INT < Build.VERSION_CODES.S || bottomWrap == null || messagesView == null) return;
    bottomWrap.getLocationInWindow(tgx101GlassLoc);
    int fieldY = tgx101GlassLoc[1];
    // (user video 2026-12-18 21:14, back into the chat): the chat slides in sideways — the field moved only in x and its glass
    // kept the list as it was before the list was put at its place (−941 px), a dark band over the words for 2 frames, until
    // the focus drew the glass again. x counts now: the glass follows the slide frame by frame
    int fieldX = tgx101GlassLoc[0];
    messagesView.getLocationInWindow(tgx101GlassLoc);
    int listY = tgx101GlassLoc[1] + Math.round(messagesView.getTranslationY());
    if (fieldY == tgx101GlassLastFieldY && listY == tgx101GlassLastListY && fieldX == tgx101GlassLastFieldX) return;
    tgx101GlassLastFieldY = fieldY;
    tgx101GlassLastListY = listY;
    tgx101GlassLastFieldX = fieldX;
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      // (user 2026-12-14 «нагружает немножечко больше систему»): how often the glass is drawn again for a move — in 10 s
      tgx101GlassMoves++;
      long now = android.os.SystemClock.uptimeMillis();
      if (tgx101GlassMovesSince == 0) tgx101GlassMovesSince = now;
      if (now - tgx101GlassMovesSince >= 10000) {
        org.thunderdog.challegram.Tgx101Diag.mark("glass: drawn again for a move " + tgx101GlassMoves + " times in " + (now - tgx101GlassMovesSince) / 1000 + " s (field at " + fieldY + ", list at " + listY + ")");
        tgx101GlassMoves = 0;
        tgx101GlassMovesSince = now;
      }
    }
    bottomWrap.invalidate();
    if (replyBarView != null && replyBarView.getAlpha() > 0f) replyBarView.invalidate();
    if (attachedFiles != null && attachedFiles.getParent() != null && attachedFiles.getVisibleFactor() > 0f) attachedFiles.getRecyclerView().invalidate();
    if (scrollToBottomButtonWrap != null && scrollToBottomButtonWrap.getAlpha() > 0f && scrollToBottomButton != null) scrollToBottomButton.invalidate();
    for (View v : new java.util.ArrayList<>(tgx101BlurViews)) {
      if (androidx.core.view.ViewCompat.isAttachedToWindow(v) && v.isShown()) v.invalidate();
    }
  }

  private float tgx101ReplyBarOffLogged = -1f;

  /** diagnostic build only: the reply bar's alpha or the field's corners not where they should be in this frame */
  private void tgx101CheckReplyBarInStep () {
    if (!floatingInput || replyBarView == null || bottomWrap == null) return;
    float want = floatingReplyFactor() * (1f - tgx101SelectBarShown.getFloatValue());
    boolean off = Math.abs(replyBarView.getAlpha() - want) > .01f || (lastFloatingJoin >= 0f && floatingJoinFactor() != lastFloatingJoin); // -1: not drawn yet
    if (off && tgx101ReplyBarOffLogged != want) {
      tgx101ReplyBarOffLogged = want;
      org.thunderdog.challegram.Tgx101Diag.mark("floating input: reply bar out of step — alpha " + replyBarView.getAlpha() + ", should be " + want + ", join " + lastFloatingJoin + " → " + floatingJoinFactor() + " (offset " + getReplyOffset() + ", visible " + (replyBarView.getVisibility() == View.VISIBLE) + ", select " + tgx101SelectBarShown.getFloatValue() + ", attached " + floatingAttachedFactor() + ")");
    } else if (!off) {
      tgx101ReplyBarOffLogged = -1f;
    }
  }

  private void syncFloatingReplyBar () {
    if (!floatingInput || replyBarView == null || bottomWrap == null) return;
    float join = floatingJoinFactor();
    if (join != lastFloatingJoin) {
      lastFloatingJoin = join;
      bottomWrap.invalidate();
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        bottomWrap.invalidateOutline();
        replyBarView.invalidateOutline();
      }
    }
    float alpha = floatingReplyFactor() * (1f - tgx101SelectBarShown.getFloatValue()); // the selection bar grows over it: the quote steps aside
    if (replyBarView.getAlpha() != alpha) {
      if (BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("floating input: reply bar alpha " + replyBarView.getAlpha() + " → " + alpha);
      tgx101TraceMotion("bar");
      replyBarView.setAlpha(alpha);
      bottomWrap.invalidate();
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        bottomWrap.invalidateOutline();
      }
    }
  }

  /** The field's filling: a bit denser in a light theme — over a bright photo the words and buttons were lost (10:00) */
  private static float tgx101FieldAlpha (boolean blurred) {
    // (user 2026-10-23 «стекло нужно давать выключать везде, и в поле ввода тоже; закрепы — в цвет поля»): «Solid buttons and
    // bottom menu» makes the field, its reply bar, the pinned capsule and the arrow solid too
    if (Settings.instance().tgx101SolidControls()) return 1f;
    return blurred ? (Theme.isDark() ? .74f : .86f) : FLOATING_INPUT_ALPHA_NO_BLUR;
  }

  /** A software snapshot of the chat (the blurred background under a menu) can't blur: on Android 12+ it keeps the
   *  blurred look's density instead of the dense 90 % — the reply bar came out darker than the field there (log 12.10) */
  private static float tgx101FieldAlpha (boolean blurred, Canvas c) {
    if (!blurred && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !c.isHardwareAccelerated()) {
      return tgx101FieldAlpha(true);
    }
    return tgx101FieldAlpha(blurred);
  }

  // (user 2026-12-12 «при возврате в чат окна без прозрачности», log 00:56:58): leaving the chat, the message list is taken
  // off the screen for a moment while the voice's card and bar draw once more — their glass then holds the wallpaper only,
  // and nothing redraws them after coming back. Those views are kept and drawn again once the list is back
  private final java.util.Set<View> tgx101BlurStale = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
  private boolean tgx101BlurStaleListening;

  private void tgx101MarkBlurStale (View view) {
    tgx101BlurStale.add(view);
    if (tgx101BlurStaleListening || messagesView == null) return;
    tgx101BlurStaleListening = true;
    messagesView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      @Override
      public void onViewAttachedToWindow (@NonNull View v) {
        // once the list is back on screen (no second try 300 ms later — user 2026-12-14 «латки убрать»)
        v.post(() -> {
          if (BuildConfig.TGX101_DIAG && !tgx101BlurStale.isEmpty()) org.thunderdog.challegram.Tgx101Diag.mark("field blur: " + tgx101BlurStale.size() + " stale glass views drawn again after the list came back");
          for (View stale : new java.util.ArrayList<>(tgx101BlurStale)) tgx101InvalidateTree(stale);
          tgx101BlurStale.clear();
        });
      }

      @Override
      public void onViewDetachedFromWindow (@NonNull View v) { }
    });
  }

  // (user 2026-12-12 «посвайпай по чату с открытым полем»): the glass over the list (the voice's card, its chips, the bar)
  // draws again as the list scrolls — it held the messages of the place it was drawn at
  private final java.util.Set<View> tgx101BlurViews = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
  private boolean tgx101BlurScrollListening;

  private void tgx101TrackBlurView (View view) {
    if (view == bottomWrap || view == replyBarView) return; // these follow the list already
    tgx101BlurViews.add(view);
    if (tgx101BlurScrollListening || messagesView == null) return;
    tgx101BlurScrollListening = true;
    messagesView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        if (dx == 0 && dy == 0) return;
        for (View v : new java.util.ArrayList<>(tgx101BlurViews)) {
          if (androidx.core.view.ViewCompat.isAttachedToWindow(v) && v.isShown()) v.invalidate();
        }
      }
    });
  }

  // (vivo 21:16, log 17:02 «поле ввода просвечивает, стрелка тоже»): the glass records the list under it when it draws;
  // coming into the chat it drew while the list was still empty or half laid out, and nothing drew it again — the field
  // showed its thin filling over the sharp messages. Each piece of glass is drawn again once the chat is in front, and
  // when rows come into the list (one redraw a frame)
  private final java.util.Set<View> tgx101AllGlass = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
  private boolean tgx101ListChildrenListening, tgx101GlassRedrawPosted;

  private void tgx101ListenListChildren () {
    if (tgx101ListChildrenListening || messagesView == null) return;
    tgx101ListChildrenListening = true;
    messagesView.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
      @Override
      public void onChildViewAttachedToWindow (@NonNull View view) {
        tgx101RedrawGlassSoon();
      }

      @Override
      public void onChildViewDetachedFromWindow (@NonNull View view) { }
    });
  }

  private void tgx101RedrawGlassSoon () {
    if (tgx101GlassRedrawPosted || messagesView == null) return;
    tgx101GlassRedrawPosted = true;
    messagesView.postOnAnimation(() -> {
      tgx101GlassRedrawPosted = false;
      for (View v : new java.util.ArrayList<>(tgx101AllGlass)) tgx101InvalidateTree(v);
    });
  }

  private void tgx101RedrawGlass (String why) {
    if (tgx101AllGlass.isEmpty()) return;
    if (BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("glass: " + tgx101AllGlass.size() + " pieces drawn again (" + why + ")");
    for (View v : new java.util.ArrayList<>(tgx101AllGlass)) tgx101InvalidateTree(v);
  }

  private static void tgx101InvalidateTree (View v) {
    v.invalidate();
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) tgx101InvalidateTree(g.getChildAt(i));
    }
  }

  private static final float TGX101_BLUR_DOWN = 4f;

  // diagnostics builds only (2026-12-22, the strip at the field's bottom on the vivo isn't caught yet): «mode down» from
  // files/blur.txt, looked at twice a second. Goes away with the strip
  private static int tgx101TestMode; private static float tgx101TestDown = TGX101_BLUR_DOWN; private static long tgx101TestReadAt;
  private static void tgx101ReadTest () {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG) return;
    long now = android.os.SystemClock.uptimeMillis();
    if (tgx101TestReadAt != 0 && now - tgx101TestReadAt < 500) return;
    tgx101TestReadAt = now;
    int mode = 0; float down = TGX101_BLUR_DOWN;
    try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(new java.io.File(org.thunderdog.challegram.tool.UI.getContext().getExternalFilesDir(null), "blur.txt")))) {
      String[] p = r.readLine().trim().split(" ");
      mode = Integer.parseInt(p[0]); down = Float.parseFloat(p[1]);
    } catch (Throwable ignored) { }
    if (mode != tgx101TestMode || down != tgx101TestDown) org.thunderdog.challegram.Tgx101Diag.mark("blur test: mode " + mode + " down " + down);
    tgx101TestMode = mode; tgx101TestDown = down;
  }

  private static float tgx101DiagProp (String name, float otherwise) {
    try {
      String value = (String) Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, name);
      if (value != null && !value.isEmpty()) {
        float f = Float.parseFloat(value);
        org.thunderdog.challegram.Tgx101Diag.mark("field blur: " + name + " = " + f);
        return f;
      }
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("field blur: " + name + " not read: " + t.getClass().getSimpleName());
    }
    return otherwise;
  }

  /** TGx101: the wallpaper and messages under a floating control, blurred (Android 12+) — the field, its reply bar, the arrow */
  private final class FloatingBlur {
    private final int[] loc = new int[2], underLoc = new int[2], wallLoc = new int[2];
    private Object node; // android.graphics.RenderNode on Android 12+
    private int recordedW, recordedH;
    private float cutL, cutT, cutR, cutB; // the part of the glass's area (with margins) the picture holds, from its top left
    // (vivo 2026-12-20 05:54, h64: coloured squares in the lower half of the field's glass — texels of the quarter-size picture
    // the GPU never drew; not seen on the emulator) diagnostics builds only: «adb shell setprop debug.tgx101.blurdown 1» (full
    // size) and «… debug.tgx101.blurkeep 1» (kept while the keyboard rides) tell which of the two leaves them, without a
    // new build; read when the chat opens
    private float down = TGX101_BLUR_DOWN; private int mode; private Object outer, testNode; private String testLine;
    private final boolean mayKeep = org.thunderdog.challegram.BuildConfig.TGX101_DIAG && tgx101DiagProp("debug.tgx101.blurkeep", 0f) != 0f;

    /** Draws what's under {@code rect} of {@code view}, blurred and clipped to {@code clip}. False — no blur here. */
    private String lastReason;

    private void note (View view, String reason) {
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && !reason.equals(lastReason)) {
        lastReason = reason;
        org.thunderdog.challegram.Tgx101Diag.mark("field blur: " + (view == replyBarView ? "reply bar" : view == bottomWrap ? "field" : "other") + " " + reason + " (alpha " + view.getAlpha() + ", layer " + view.getLayerType() + ")");
      }
    }

    private void drawUnder (Canvas rc, View under) {
      if (under.getVisibility() != View.VISIBLE || under.getWidth() == 0) return;
      under.getLocationInWindow(underLoc);
      int save = rc.save();
      rc.translate(underLoc[0], underLoc[1]);
      under.draw(rc);
      rc.restoreToCount(save);
    }

    boolean draw (Canvas c, View view, android.graphics.RectF rect, android.graphics.Path clip) {
      if (Settings.instance().tgx101SolidControls()) return false; // TGx101: no glass at all
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) { note(view, "off: Android < 12"); return false; }
      if (!c.isHardwareAccelerated()) { note(view, "off: software canvas"); return false; }
      if (messagesView == null || wallpaperView == null) { note(view, "off: no content"); return false; }
      int w = (int) rect.width(), h = (int) rect.height();
      if (w <= 0 || h <= 0) { note(view, "off: empty " + w + "x" + h); return false; }
      if (!messagesView.isAttachedToWindow()) tgx101MarkBlurStale(view);
      tgx101TrackBlurView(view);
      tgx101AllGlass.add(view);
      tgx101ListenListChildren();
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
        // (user 2026-12-12 «при возврате в чат окна без прозрачности»): whether the list under the glass is there
        // (audit 2026-12-13): only in the diagnostics builds — the public ones built this text on every frame for nothing
        note(view, "on " + w + "x" + h + (wallpaperView.getVisibility() != View.VISIBLE ? ", no wallpaper" : "")
          + (messagesView.isAttachedToWindow() ? "" : ", list off the screen (drawn again once back)"));
      }
      tgx101ReadTest();
      if (tgx101TestMode != mode || tgx101TestDown != down) { mode = tgx101TestMode; down = tgx101TestDown; this.node = null; outer = null; }
      android.graphics.RenderNode node = (android.graphics.RenderNode) this.node;
      if (node == null) {
        node = new android.graphics.RenderNode("tgx101InputBlur");
        float r = Screen.dp(FLOATING_INPUT_BLUR_DP) / down;
        node.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(r, r, android.graphics.Shader.TileMode.CLAMP));
        this.node = node;
      }
      // user 2026-10-14 («эффект зеркала на поле — выглядит хорошо, если бы так было всегда»): the blur takes what's around
      // the field too (a margin of two radii), not the edges of what's under it stretched — a light message near the
      // field lights its edge up softly, like frosted glass
      int m = (int) (Screen.dp(FLOATING_INPUT_BLUR_DP) * 2);
      // (group 2026-12-19 22:07 «нет лёгкости», vivo 2026-12-20 03:35, the keyboard opened and closed in «Клод TGX»: with the
      // glass 10.5 % of the frames late and 11 ms a frame, without it 1.2 % and 8 ms): the blur was made at full size, every
      // frame, for every piece of glass. It is made at a quarter now — 16 times fewer points to blur — and drawn stretched
      // back: a blurred picture loses nothing by it (the reference blurs a small picture too)
      // (user 2026-12-21 17:49 «поле ввода с такими точками»; 18:2x «внизу тёмная полоса на поле»; 17:15 «при записи голосового
      // смайл не скрылся»): 1) the picture took the margins around the glass even under the screen's bottom edge, where there
      // is no chat — it is cut at the chat's edges now (the blur repeats the edge there); 2) its size was rounded — the last
      // row stayed half empty and, stretched back, made a dark strip at the field's bottom: the content is scaled to fill the
      // picture exactly; 3) kept while the keyboard rides, a picture made at another place of the field left the field's
      // lower half bare — it is kept only while it covers the same part. Its ground is the chat's colour, never see-through
      view.getLocationInWindow(loc);
      wallpaperView.getLocationInWindow(wallLoc);
      float areaL = loc[0] + rect.left - m, areaT = loc[1] + rect.top - m;
      float cl = Math.max(areaL, wallLoc[0]), ct = Math.max(areaT, wallLoc[1]);
      float cr = Math.min(areaL + w + m * 2, wallLoc[0] + wallpaperView.getWidth()), cb = Math.min(areaT + h + m * 2, wallLoc[1] + wallpaperView.getHeight());
      if (cr - cl < down || cb - ct < down) { cl = areaL; ct = areaT; cr = areaL + w + m * 2; cb = areaT + h + m * 2; }
      int bw = Math.max(1, (int) Math.ceil((cr - cl) / down)), bh = Math.max(1, (int) Math.ceil((cb - ct) / down));
      if (mode == 2) { bw = (bw + 7) / 8 * 8; bh = (bh + 7) / 8 * 8; }
      boolean sameCut = Math.abs(cutL - (cl - areaL)) < 1f && Math.abs(cutT - (ct - areaT)) < 1f && Math.abs(cutR - (cr - areaL)) < 1f && Math.abs(cutB - (cb - areaT)) < 1f;
      // (vivo 2026-12-20 03:50, h58, framestats of the keyboard opened and closed: drawing 0.6 ms, layout 0.2, but 5 ms giving
      // the frame to the GPU — the whole chat drawn again under every piece of glass and blurred again, each frame): while
      // the keyboard rides, the glass kept the blur it had (it moves with the field); once the ride ended it was made anew
      // (user 2026-12-21 21:54, 2026-12-22 «поле мутнеет, пока поднимается, потом опять прозрачное»; emulator, frame by frame):
      // the kept picture isn't a still one — it holds the messages' own render nodes, and they went on moving with the list
      // while the picture's place stayed the old one: up to 820 px off, the glass stood empty over a bright photo till the
      // ride's end. It is made anew every frame again, at a quarter of the size. Diagnostics builds: «setprop
      // debug.tgx101.blurkeep 1» gives the old way back, to compare the two by frame times
      boolean keep = mayKeep && sameCut && recordedW == bw && recordedH == bh && node.hasDisplayList() && tgx101ImeMoving();
      // (vivo 2026-12-21 18:34, keyboard up over a light picture: the arrow's glass stayed dark, the field's showed what was under
      // it before the ride) the call that should make it anew once the ride is over came while the ride still counted as
      // running — the kept picture stayed for good. A kept picture asks for one more frame: the first one after the ride makes it anew
      if (keep) view.postInvalidateOnAnimation();
      if (!keep) {
        if (mode == 3 && (recordedW != bw || recordedH != bh)) {
          node = new android.graphics.RenderNode("tgx101InputBlur");
          float r = Screen.dp(FLOATING_INPUT_BLUR_DP) / down;
          node.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(r, r, android.graphics.Shader.TileMode.CLAMP));
          this.node = node;
        }
        int layerH = bh;
        if (org.thunderdog.challegram.Tgx101GlassProbe.ON && view == tgx101ProbedGlass()) { // the black box renews the layer's parts one by one
          int step = org.thunderdog.challegram.Tgx101GlassProbe.takeStep();
          if (step == org.thunderdog.challegram.Tgx101GlassProbe.STEP_NODE) node = new android.graphics.RenderNode("tgx101InputBlur");
          if (step == org.thunderdog.challegram.Tgx101GlassProbe.STEP_NODE || step == org.thunderdog.challegram.Tgx101GlassProbe.STEP_FILTER) {
            float r = Screen.dp(FLOATING_INPUT_BLUR_DP) / down;
            node.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(r, r, android.graphics.Shader.TileMode.CLAMP));
            this.node = node;
          }
          if (step == org.thunderdog.challegram.Tgx101GlassProbe.STEP_SURFACE) layerH = bh + 128; // the system keeps surfaces in steps of 64
        }
        node.setPosition(0, 0, bw, layerH);
        // (vivo 2026-12-20 04:05, perfetto of the keyboard opened and closed, h59): the picture shared by all the glass
        // (BlurSource, 2026-12-13) was a whole-window node — the GPU drew the whole chat again into a 1440×3200 layer
        // every frame («drawLayer [tgx101BlurSource]» 806 of 837 frames, «flush layers» 1.6 ms a frame). Each piece
        // draws only the part under itself now, at a quarter, straight into its own small blurred node
        android.graphics.RecordingCanvas rc = node.beginRecording(bw, layerH);
        try {
          rc.scale(bw / (cr - cl), bh / (cb - ct)); // fills the picture to its last row
          rc.translate(-cl, -ct);
          rc.clipRect(cl, ct, cr, cb);
          rc.drawColor(Theme.getColor(ColorId.chatBackground));
          drawUnder(rc, wallpaperView);
          drawUnder(rc, messagesView);
        } finally {
          node.endRecording();
        }
        recordedW = bw;
        recordedH = bh;
        cutL = cl - areaL; cutT = ct - areaT; cutR = cr - areaL; cutB = cb - areaT;
      }
      int save = c.save();
      c.clipPath(clip);
      c.translate(rect.left - m + cutL, rect.top - m + cutT);
      c.scale((cutR - cutL) / bw, (cutB - cutT) / bh);
      if (mode == 1) {
        android.graphics.RenderNode o = (android.graphics.RenderNode) outer;
        if (o == null) { o = new android.graphics.RenderNode("tgx101InputBlurOuter"); o.setUseCompositingLayer(true, null); outer = o; }
        o.setPosition(0, 0, bw, bh);
        android.graphics.RecordingCanvas oc = o.beginRecording(bw, bh);
        try { oc.drawRenderNode(node); } finally { o.endRecording(); }
        c.drawRenderNode(o);
      } else {
        c.drawRenderNode(node);
      }
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && view == tgx101ProbedGlass()) {
        if (mode == 5) { // a try of the black box itself: dots that only a new node takes away
          if (testNode == null) testNode = node;
          if (testNode == node) for (int x = 16; x < bw - 4; x += 16) c.drawRect(x, bh * .64f, x + 2, bh * .64f + 2, Paints.fillingPaint(x % 32 == 0 ? 0xffff4000 : 0xff0040ff));
        }
        String line = (view == bottomWrap ? "field" : "VOICE BAR") + " at " + loc[1] + " view " + view.getHeight() + " rect " + (int) rect.width() + "x" + (int) rect.height() + " wall " + wallLoc[1] + "+" + wallpaperView.getHeight() + " cut " + (int) cutT + "–" + (int) cutB + " pic " + bw + "x" + bh
          + " list " + messagesView.getHeight() + "+" + (int) messagesView.getTranslationY() + (tgx101ImeMoving() ? " riding" : "") + (messagesView.getScrollState() == RecyclerView.SCROLL_STATE_IDLE ? "" : messagesView.getScrollState() == RecyclerView.SCROLL_STATE_DRAGGING ? " dragged" : " gliding") + (keep ? " kept" : "") + (mode != 0 ? " mode " + mode : "");
        boolean same = line.equals(testLine);
        testLine = line;
        org.thunderdog.challegram.Tgx101GlassProbe.ride(tgx101ImeMoving(), messagesView.getScrollState() != RecyclerView.SCROLL_STATE_IDLE, bh, loc[1], bw + "x" + bh);
        org.thunderdog.challegram.Tgx101GlassProbe.drawn(view, rect, UI.getUiContext(), same ? null : line);
      }
      c.restoreToCount(save);
      return true;
    }
  }

  // TGx101 (user 11.10 21:33): the scroll-down arrow in the field's see-through colour (blur + the same filling and
  // hairline instead of the solid circle with a shadow); the arrow keeps its icon colour, readable on that filling
  private void applyFloatingCircleShape (View view, float sizeDp) {
    final FloatingBlur blur = new FloatingBlur();
    android.graphics.drawable.Drawable shape = new android.graphics.drawable.Drawable() {
      private final android.graphics.RectF rect = new android.graphics.RectF();
      private final android.graphics.Path path = new android.graphics.Path();
      private android.graphics.Paint shadowPaint;
      private float shadowRadius;

      @Override
      public void draw (@NonNull Canvas c) {
        android.graphics.Rect bounds = getBounds();
        float radius = Screen.dp(sizeDp) / 2f;
        rect.set(bounds.centerX() - radius, bounds.centerY() - radius, bounds.centerX() + radius, bounds.centerY() + radius);
        path.reset();
        path.addCircle(rect.centerX(), rect.centerY(), radius, android.graphics.Path.Direction.CW);
        // (4PDA 23.10) «Solid buttons and bottom menu»: no blur, the full filling
        final boolean solid = Settings.instance().tgx101SolidControls();
        // (user 2026-12-14 screenshot «стрелка с двойным фоном»): the system's shadow lay under the whole see-through circle
        // and showed through it as a grey ring inside; the button's own soft shadow, outside the circle only
        float spread = Screen.dp(4f);
        if (shadowPaint == null || shadowRadius != radius) {
          shadowRadius = radius;
          shadowPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
          shadowPaint.setShader(new android.graphics.RadialGradient(0, 0, radius + spread, new int[] {0x24000000, 0x24000000, 0x0a000000, 0}, new float[] {0f, (radius - Screen.dp(1f)) / (radius + spread), (radius + spread * .45f) / (radius + spread), 1f}, android.graphics.Shader.TileMode.CLAMP));
        }
        int shadowSave = c.save();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          c.clipOutPath(path);
        } else {
          c.clipPath(path, android.graphics.Region.Op.DIFFERENCE);
        }
        c.translate(rect.centerX(), rect.centerY() + Screen.dp(1f));
        c.drawCircle(0, 0, radius + spread, shadowPaint);
        c.restoreToCount(shadowSave);
        boolean blurred = !solid && blur.draw(c, view, rect, path);
        c.drawCircle(rect.centerX(), rect.centerY(), radius, Paints.fillingPaint(solid ? Theme.fillingColor() : me.vkryl.core.ColorUtils.alphaColor(tgx101FieldAlpha(blurred, c), Theme.fillingColor())));
        float half = Math.max(1, Screen.dp(.5f)) / 2f;
        c.drawCircle(rect.centerX(), rect.centerY(), radius - half, Paints.strokeSeparatorPaint(Theme.separatorColor()));
      }

      @Override
      public void setAlpha (int alpha) { }

      @Override
      public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }

      @Override
      public int getOpacity () {
        return android.graphics.PixelFormat.TRANSLUCENT;
      }
    };
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      android.graphics.drawable.ShapeDrawable mask = new android.graphics.drawable.ShapeDrawable(new android.graphics.drawable.shapes.OvalShape());
      int inset = (int) ((Screen.dp(sizeDp + 8f) - Screen.dp(sizeDp)) / 2f);
      view.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(me.vkryl.core.ColorUtils.alphaColor(.12f, Theme.getColor(ColorId.text))), shape,
        new android.graphics.drawable.InsetDrawable(mask, inset)));
    } else {
      view.setBackground(shape);
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      view.setOutlineProvider(null); // the shadow is drawn above, outside the circle only
    }
    addThemeInvalidateListener(view);
  }

  /**
   * TGx101 (user 2026-10-14 10:02 «сообщение-цитата не красится в цвет поля ввода», exteraGram side by side): the pinned
   * message bar under the header is a floating capsule like the message field — same filling and blur, rounded, the
   * field's side gap — instead of a white strip across the screen
   */
  // the translation button stands at the right of the pinned capsule: the capsule is that much shorter
  private int tgx101PinnedRightExtra;
  private @Nullable android.animation.ValueAnimator tgx101PinnedExtraAnimator;

  private void tgx101SetPinnedRightExtra (int extra, boolean animated) {
    if (pinnedMessagesBar == null || !Settings.instance().useFloatingInput() || tgx101Veil) return;
    if (tgx101PinnedExtraAnimator != null) tgx101PinnedExtraAnimator.cancel();
    if (!animated) {
      tgx101PinnedRightExtra = extra;
      pinnedMessagesBar.setPadding(pinnedMessagesBar.getPaddingLeft(), 0, Screen.dp(FLOATING_INPUT_SIDE) + extra, 0);
      pinnedMessagesBar.invalidate();
      return;
    }
    tgx101PinnedExtraAnimator = android.animation.ValueAnimator.ofInt(tgx101PinnedRightExtra, extra);
    tgx101PinnedExtraAnimator.setDuration(240);
    tgx101PinnedExtraAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
    tgx101PinnedExtraAnimator.addUpdateListener(a -> {
      tgx101PinnedRightExtra = (int) a.getAnimatedValue();
      pinnedMessagesBar.setPadding(pinnedMessagesBar.getPaddingLeft(), 0, Screen.dp(FLOATING_INPUT_SIDE) + tgx101PinnedRightExtra, 0);
      pinnedMessagesBar.invalidate();
    });
    tgx101PinnedExtraAnimator.start();
  }

  private void tgx101FloatPinnedBar (PinnedMessagesBar bar) {
    final FloatingBlur blur = new FloatingBlur();
    final int side = Screen.dp(FLOATING_INPUT_SIDE), vertical = Screen.dp(3f);
    bar.tgx101SetTransparent();
    bar.setPadding(side, 0, side, 0);
    bar.setBackground(new android.graphics.drawable.Drawable() {
      private final android.graphics.RectF rect = new android.graphics.RectF();
      private final android.graphics.Path path = new android.graphics.Path();

      @Override
      public void draw (@NonNull Canvas c) {
        android.graphics.Rect bounds = getBounds();
        rect.set(bounds.left + side, bounds.top + vertical, bounds.right - side - tgx101PinnedRightExtra, bounds.bottom - vertical);
        if (rect.height() <= 0) return;
        float radius = Math.min(Screen.dp(FLOATING_INPUT_RADIUS), rect.height() / 2f);
        path.reset();
        path.addRoundRect(rect, radius, radius, android.graphics.Path.Direction.CW);
        boolean blurred = blur.draw(c, bar, rect, path);
        c.drawPath(path, Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(tgx101FieldAlpha(blurred, c), Theme.fillingColor())));
        float half = Math.max(1, Screen.dp(.5f)) / 2f;
        rect.inset(half, half);
        path.reset();
        path.addRoundRect(rect, radius, radius, android.graphics.Path.Direction.CW);
        c.drawPath(path, Paints.strokeSeparatorPaint(Theme.separatorColor()));
      }

      @Override
      public void setAlpha (int alpha) { }

      @Override
      public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }

      @Override
      public int getOpacity () {
        return android.graphics.PixelFormat.TRANSLUCENT;
      }
    });
    addThemeInvalidateListener(bar);
  }

  /** TGx101 (user 2026-12-07): the voice recording bar over the floating field, drawn as the field — the glass behind,
   *  the same density and hairline, its top corners square while a quote or files sit on top */
  /**
   * TGx101 (user 2026-12-11 «корзинка открывается… крышка закрывается»): the trash can of a thrown-away voice stands
   * where the emoji button is — the button steps away while it plays. Returns the button's centre in the window, or null.
   */
  /**
   * TGx101 (user 2026-12-11 «почему корзина не крутится назад в смайл?»): the voice bar goes in 180 ms and took the
   * trash with it — the field's own smiley now turns back out of the trash where it stands
   */
  private long tgx101EmojiStepAt, tgx101EmojiTurnAt;

  /** For the journal: the smiley's visibility, alpha, picture and how long ago the trash moved it */
  public String tgx101EmojiState () {
    if (emojiButton == null) return "smiley none";
    long now = android.os.SystemClock.uptimeMillis();
    StringBuilder b = new StringBuilder("smiley vis ").append(emojiButton.getVisibility()).append(" a ").append(emojiButton.getAlpha());
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) b.append(" ta ").append(emojiButton.getTransitionAlpha());
    android.graphics.drawable.Drawable d = emojiButton.getDrawable();
    b.append(" pic ").append(d instanceof org.thunderdog.challegram.player.Tgx101SwapIcon ? "trash-morph" : d != null ? "icon" : "none");
    b.append(" w ").append(emojiButton.getWidth()).append(" shown ").append(emojiButton.isShown());
    if (tgx101EmojiStepAt != 0) b.append(", stepped aside ").append(now - tgx101EmojiStepAt).append(" ms ago");
    if (tgx101EmojiTurnAt != 0) b.append(", turned back ").append(now - tgx101EmojiTurnAt).append(" ms ago");
    b.append(", field a ").append(bottomWrap != null ? bottomWrap.getAlpha() : -1f);
    return b.toString();
  }

  public void tgx101TurnEmojiBack () {
    tgx101EmojiTurnAt = android.os.SystemClock.uptimeMillis();
    if (emojiButton == null || emojiButton.getVisibility() != View.VISIBLE || Settings.instance().getEmojiPosition() != 0) return;
    final org.thunderdog.challegram.player.Tgx101SwapIcon icon = new org.thunderdog.challegram.player.Tgx101SwapIcon();
    icon.setMorph(0f);
    emojiButton.setImageDrawable(icon);
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
    a.setDuration(440);
    a.setInterpolator(new android.view.animation.DecelerateInterpolator(1.4f));
    a.addUpdateListener(v -> icon.setMorph((float) v.getAnimatedValue()));
    a.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (emojiButton.getDrawable() == icon) emojiButton.setImageResource(EmojiLayout.getTargetIcon(true));
      }
    });
    a.start();
  }

  /** (user 2026-12-21 «корзинка превращается в смайлик, а смайлик уезжает вниз, не по центру»): the smiley is drawn 12 %
   *  larger (TGX101_LEFT_ICON_SCALE), its place in the window is the enlarged view's corner — with half the plain size
   *  added the centre came out 3 dp up and left, and the trash stood there */
  private int[] tgx101EmojiCenterFrom (int[] p) {
    return new int[] {p[0] + Math.round(emojiButton.getWidth() * emojiButton.getScaleX() / 2f), p[1] + Math.round(emojiButton.getHeight() * emojiButton.getScaleY() / 2f)};
  }

  /** how much larger than its picture the smiley is drawn: the trash that turns into it takes the same size */
  public float tgx101EmojiScale () {
    return emojiButton != null ? emojiButton.getScaleX() : 1f;
  }

  /** the emoji button's centre in the window now, or null */
  public @Nullable int[] tgx101EmojiCenter () {
    if (emojiButton == null || emojiButton.getWidth() == 0 || !androidx.core.view.ViewCompat.isAttachedToWindow(emojiButton)) return null;
    int[] p = Views.getLocationInWindow(emojiButton);
    return tgx101EmojiCenterFrom(p);
  }

  public @Nullable int[] tgx101StepEmojiAside (long holdMs) {
    if (emojiButton == null || emojiButton.getVisibility() != View.VISIBLE || emojiButton.getWidth() == 0) return null;
    tgx101EmojiStepAt = android.os.SystemClock.uptimeMillis();
    int[] p = Views.getLocationInWindow(emojiButton);
    emojiButton.animate().cancel();
    emojiButton.animate().alpha(0f).setStartDelay(0).setDuration(100).withEndAction(() ->
      emojiButton.animate().alpha(1f).setStartDelay(Math.max(0, holdMs - 160)).setDuration(0).start() // the can has turned into it; a little before it goes — a frame stood empty
    ).start();
    return tgx101EmojiCenterFrom(p);
  }

  /** TGx101 (user 2026-12-11 «пузырёк должен быть такой же формы, как наше поле ввода»): the field's glass, round all around */
  public android.graphics.drawable.Drawable tgx101FieldBackground (View view) {
    return tgx101RecordBarBackground(view, false);
  }

  public android.graphics.drawable.Drawable tgx101RecordBarBackground (View view) {
    return tgx101RecordBarBackground(view, true);
  }

  /** {@code join} false: always rounded all around (the selection bar — the quote steps aside for it) */
  private @Nullable View tgx101VoiceGlass;

  /** the glass the black box watches: the voice's bar while it stands over the field (the box renewed the field's under it), else the field's */
  private View tgx101ProbedGlass () {
    return tgx101RecordedVoiceBar && tgx101VoiceGlass != null && tgx101VoiceGlass.isShown() ? tgx101VoiceGlass : bottomWrap;
  }

  private android.graphics.drawable.Drawable tgx101RecordBarBackground (View view, boolean join) {
    if (join) tgx101VoiceGlass = view;
    final FloatingBlur blur = new FloatingBlur();
    return new android.graphics.drawable.Drawable() {
      private final android.graphics.RectF rect = new android.graphics.RectF();
      private final android.graphics.Path path = new android.graphics.Path();
      private final float[] radii = new float[8];

      private float radius (float height) {
        return Math.min(Screen.dp(FLOATING_INPUT_RADIUS), height / 2f);
      }

      @Override
      public void draw (@NonNull Canvas c) {
        android.graphics.Rect bounds = getBounds();
        rect.set(bounds);
        if (rect.height() <= 0) return;
        float radius = radius(rect.height()), top = radius * (1f - (join ? floatingJoinFactor() : 0f));
        radii[0] = radii[1] = radii[2] = radii[3] = top;
        radii[4] = radii[5] = radii[6] = radii[7] = radius;
        path.reset();
        path.addRoundRect(rect, radii, android.graphics.Path.Direction.CW);
        boolean blurred = blur.draw(c, view, rect, path);
        c.drawPath(path, Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(tgx101FieldAlpha(blurred, c), Theme.fillingColor())));
        float half = Math.max(1, Screen.dp(.5f)) / 2f;
        rect.inset(half, half);
        path.reset();
        path.addRoundRect(rect, radii, android.graphics.Path.Direction.CW);
        c.drawPath(path, Paints.strokeSeparatorPaint(Theme.separatorColor()));
      }

      @android.annotation.TargetApi(21)
      @Override
      public void getOutline (@NonNull android.graphics.Outline outline) {
        android.graphics.Rect b = getBounds();
        int r = (int) radius(b.height());
        if (join && floatingJoinFactor() > .5f) {
          outline.setRoundRect(b.left, b.top - r, b.right, b.bottom, r); // the top corners out of bounds: square
        } else {
          outline.setRoundRect(b, r);
        }
      }

      @Override
      public void setAlpha (int alpha) { }

      @Override
      public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }

      @Override
      public int getOpacity () {
        return android.graphics.PixelFormat.TRANSLUCENT;
      }
    };
  }

  private void applyFloatingInputShape (View view, boolean replyBar) {
    final FloatingBlur blur = new FloatingBlur();
    view.setBackground(new android.graphics.drawable.Drawable() {
      private final android.graphics.RectF rect = new android.graphics.RectF();
      private final android.graphics.Path path = new android.graphics.Path();
      private final float[] radii = new float[8];

      /** Draws the wallpaper and messages under the field, blurred, clipped to the field. False — no blur here. */
      private boolean drawBlurBehind (Canvas c) {
        return blur.draw(c, view, rect, path);
      }

      @Override
      public void draw (@NonNull Canvas c) {
        android.graphics.Rect bounds = getBounds();
        float radius;
        if (replyBar) {
          // the reply bar on top of the field: rounded on top, straight where it meets the field
          rect.set(bounds.left, bounds.top, bounds.right, bounds.bottom);
          radius = Math.min(Screen.dp(FLOATING_INPUT_RADIUS), rect.height() / 2f);
          // the attached files above it are the capsule's top then: its own top goes square to meet them
          float top = radius * (1f - floatingAttachedFactor());
          radii[0] = radii[1] = radii[2] = radii[3] = top;
          radii[4] = radii[5] = radii[6] = radii[7] = 0;
        } else {
          rect.set(bounds.left, bounds.top + tgx101TopReveal, bounds.right, bounds.bottom - view.getPaddingBottom()); // < 0: a shrinking field's top comes down
          radius = Math.min(Screen.dp(FLOATING_INPUT_RADIUS), rect.height() / 2f);
          float top = radius * (1f - floatingJoinFactor()); // the reply bar / attached files above make one capsule with it: square top corners
          radii[0] = radii[1] = radii[2] = radii[3] = top;
          radii[4] = radii[5] = radii[6] = radii[7] = radius;
        }
        path.reset();
        path.addRoundRect(rect, radii, android.graphics.Path.Direction.CW);
        if (tgx101NoFieldShape && !replyBar) return; // menu → field transition snapshot: the overlay draws the capsule
        boolean blurred = drawBlurBehind(c);
        c.drawPath(path, Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(tgx101FieldAlpha(blurred, c), Theme.fillingColor())));
        if (replyBar) {
          // (user 2026-12-07 «поле ввода и цитата не стыкуются»): the field's hairline goes on around the quote — its sides
          // and top — so the two make one outline; none across the join with the field
          float half = Math.max(1, Screen.dp(.5f)) / 2f;
          float l = rect.left + half, t = rect.top + half, r = rect.right - half, b = rect.bottom;
          float rr = Math.max(0, radii[0] - half);
          if (floatingAttachedFactor() >= .5f) {
            // the files above go on with the outline: the sides only, none across the join
            c.drawLine(l, t, l, b, Paints.strokeSeparatorPaint(Theme.separatorColor()));
            c.drawLine(r, t, r, b, Paints.strokeSeparatorPaint(Theme.separatorColor()));
            return;
          }
          path.reset();
          path.moveTo(l, b);
          path.lineTo(l, t + rr);
          path.arcTo(new android.graphics.RectF(l, t, l + rr * 2, t + rr * 2), 180, 90, false);
          path.lineTo(r - rr, t);
          path.arcTo(new android.graphics.RectF(r - rr * 2, t, r, t + rr * 2), 270, 90, false);
          path.lineTo(r, b);
          c.drawPath(path, Paints.strokeSeparatorPaint(Theme.separatorColor()));
          return;
        }
        // No elevation (it would lift the capsule above the input buttons and the recording overlay): a hairline instead
        float half = Math.max(1, Screen.dp(.5f)) / 2f;
        rect.inset(half, half);
        path.reset();
        path.addRoundRect(rect, radii, android.graphics.Path.Direction.CW);
        c.drawPath(path, Paints.strokeSeparatorPaint(Theme.separatorColor()));
      }

      @Override
      public void setAlpha (int alpha) { }

      @Override
      public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }

      @Override
      public int getOpacity () {
        return android.graphics.PixelFormat.TRANSLUCENT;
      }
    });
    addThemeInvalidateListener(view);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      view.setOutlineProvider(new android.view.ViewOutlineProvider() {
        @Override
        public void getOutline (View v, android.graphics.Outline outline) {
          int bottom = v.getHeight() - v.getPaddingBottom();
          float radius = Math.min(Screen.dp(FLOATING_INPUT_RADIUS), bottom / 2f);
          // with the reply bar the top corners go above the view, so the clip's top edge is straight
          int revealTop = v == bottomWrap ? Math.round(tgx101TopReveal) : 0; // a growing field's top rises, a shrinking one comes down
          outline.setRoundRect(0, (int) (-radius * floatingJoinFactor()) + revealTop, v.getWidth(), Math.max(1, bottom), radius);
        }
      });
      view.setClipToOutline(true); // reply / edit bars inside get the rounded corners too
      view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> v.invalidateOutline());
    }
  }

  private void updateBottomWrapOffset () {
    if (bottomWrap != null) {
      int height = emojiShown || commandsShown ? 0 : extraBottomInset;
      // TGx101: lift the input bar 16dp above the screen edge (only the part the system inset
      // doesn't already give), but not when the keyboard is open. The keyboard is detected by the
      // IME inset only: the activity's keyboard flag is updated after this runs and would lag.
      if (Settings.instance().needBottomGap() && !emojiShown && !commandsShown && extraBottomInset <= extraBottomInsetWithoutIme) {
        height += Settings.instance().tgx101BottomGap(extraBottomInset);
      }
      if (floatingLook && !commandsShown) {
        // TGx101: the capsule floats above the edge (or the keyboard). Above the emoji panel too (user's video
        // 2026-10-13 12:02 «сдвиг чата при нажатии на смайлы»): without this gap the field and the chat dropped 9 dp on
        // every switch keyboard ↔ emoji — the panel is as tall as the keyboard, the gap above it must match as well
        height += Screen.dp(FLOATING_INPUT_BOTTOM);
      }
      int previous = bottomWrap.getPaddingBottom();
      Views.setPaddingBottom(bottomWrap, height);
      // TGx101 (Vivo 0.1.564 00:25 «поле ввода улетело вверх»): the keyboard grows once more after it has opened (the
      // suggestion strip) without an animation — the field jumped 50 dp. Such a late change glides like the keyboard did
      if (false && floatingInput && !tgx101ImeRiding && previous > 0 && height != previous && extraBottomInset > extraBottomInsetWithoutIme && tgx101LastImeHeight > 0) {
        tgx101GlideIme(height - previous);
      }
      tgx101LastImeHeight = extraBottomInset > extraBottomInsetWithoutIme ? height : 0;
      if (bottomSpace.setLayoutHeight(height, false)) {
        onMessagesFrameChanged();
      }
      tgx101UpdateBottomHaze(height, extraBottomInset - extraBottomInsetWithoutIme);
    }
  }

  private void openEmojiKeyboard () {
    if (!emojiShown) {
      if (emojiKeyboardFrameLayout == null) {
        emojiKeyboardFrameLayout = new KeyboardFrameLayout(context());
        emojiKeyboardFrameLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        emojiKeyboardFrameLayout.setParentView(bottomWrap, contentView, contentView);
        emojiKeyboardFrameLayout.setUpdateTranslationListener(this::onKeyboardLayoutTranslation);
        emojiKeyboardFrameLayout.setExtraBottomInset(extraBottomInset, extraBottomInsetWithoutIme);

        textFormattingLayout = emojiKeyboardFrameLayout.contentView.textFormattingLayout;
        textFormattingLayout.init(this, inputView, new TextFormattingLayout.Delegate() {
          @Override
          public void onWantsCloseTextFormattingKeyboard () {
            closeTextFormattingKeyboard();
          }

          @Override
          public void onWantsOpenTextFormattingKeyboard () {
            openEmojiKeyboard();
          }

          @Override
          public boolean allowTranslation () {
            return !isSecretChat();
          }
        });

        emojiLayout = emojiKeyboardFrameLayout.contentView.emojiLayout;
        emojiLayout.initWithMediasEnabled(this, true, this, this, false);
        emojiLayout.setAllowPremiumFeatures(isSelfChat());
        emojiLayout.setAllowMedia(!hasAttachedFiles());
        emojiLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        bottomWrap.addView(emojiKeyboardFrameLayout);
      }
      emojiKeyboardFrameLayout.setVisible(true);

      // updateButtonsY();

      if (commandsShown) {
        emojiState = commandsState;
        forceCloseCommandsKeyboard();
      } else {
        emojiState = getKeyboardState();
      }

      setEmojiShown(true, true);
      if (emojiState) {
        emojiButton.setImageResource(R.drawable.baseline_keyboard_24);
        emojiKeyboardFrameLayout.hideKeyboard(inputView);
      } else {
        emojiButton.setImageResource(R.drawable.baseline_direction_arrow_down_24);
      }
    }
  }

  @Override
  public void onSectionSwitched (EmojiLayout layout, int section, int prevSection) {
    if (emojiShown) {
      if (section != prevSection) {
        notifyChoosingEmoji(prevSection, false);
      }
      updateEmojiStatus();
    }
  }

  private void updateEmojiStatus () {
    @EmojiMediaType int type = emojiLayout != null ? emojiLayout.getCurrentEmojiSection() : EmojiLayout.getTargetSection();
    notifyChoosingEmoji(type, emojiShown);
  }

  private long tgx101EmojiToggledAt;

  private void setEmojiShown (boolean emojiShown, boolean animated) {
    if (this.emojiShown != emojiShown) {
      this.emojiShown = emojiShown;
      if (tgx101StorageSwitch != null) {
        if (emojiShown) tgx101StorageSwitch.updateVisibility();
        else tgx101StorageSwitch.postDelayed(tgx101StorageSwitch::updateVisibility, 360); // once the field is down
      }
      if (tgx101MenuPill != null) tgx101MenuPill.post(this::tgx101CheckPillFold);
      tgx101EmojiToggledAt = android.os.SystemClock.uptimeMillis();
      // TGx101 (user video 2026-10-14 13:57): emoji tapped while the keyboard was still coming back after the attach menu —
      // the held keyboard room stayed under the panel, the chat flew up a keyboard height and slid back 0.5 s later
      context().tgx101ReleaseKeyboardHold();
      if (inputView != null && floatingInput) inputView.tgx101FreezeLocation(450); // the field stays put: so do its cursor handles
      org.thunderdog.challegram.Tgx101Diag.mark("emoji panel " + (emojiShown ? "shown" : "hidden") + ": saved keyboard " + org.thunderdog.challegram.tool.Keyboard.getSize() + ", ime inset " + extraBottomInset + " (without ime " + extraBottomInsetWithoutIme + "), field pad " + (bottomWrap != null ? bottomWrap.getPaddingBottom() : -1));
      if (tgx101Lift != 0f) {
        tgx101ClearLift();
        tgx101ApplyFieldShift();
      }
      tgx101SetImeShift(0f);
      if (emojiShown) {
        hideSoftwareKeyboard();
      }
      updateEmojiStatus();
      setTextFormattingLayoutVisible(textInputHasSelection);
      updateBottomWrapOffset();
      tgx101SyncBirdBottom();

      if (inputView != null) {
        inputView.setActionModeVisibility(!textInputHasSelection || !emojiShown);
      }
    }
  }

  private void forceCloseEmojiKeyboard () {
    if (emojiShown) {
      if (emojiKeyboardFrameLayout != null) {
        emojiKeyboardFrameLayout.setVisible(false);
      }
      setEmojiShown(false, false);
      emojiButton.setImageResource(getTargetIcon(true));
    }
  }

  private void closeEmojiKeyboard () {
    closeEmojiKeyboard(false);
  }

  // TGx101: switching from emoji to the keyboard used to hide the emoji panel first and only then ask
  // for the keyboard, so for a few frames nothing was below the input and the chat jumped (a flash).
  // Now the panel stays until the keyboard is actually shown (closeEmojiKeyboard(true) from
  // onKeyboardStateChanged), with a fallback in case no keyboard appears.
  private final Runnable tgx101CloseEmojiFallback = () -> closeEmojiKeyboard(true);

  private void closeEmojiKeyboard (boolean byKeyboardOpen) {
    if (emojiShown) {
      if (emojiState && isFocused() && !byKeyboardOpen && emojiKeyboardFrameLayout != null) {
        if (floatingInput) inputView.tgx101FreezeLocation(700); // the keyboard takes the panel's place: the field doesn't move
        emojiKeyboardFrameLayout.showKeyboard(inputView);
        UI.removePendingRunnable(tgx101CloseEmojiFallback);
        UI.post(tgx101CloseEmojiFallback, 500);
        return;
      }
      UI.removePendingRunnable(tgx101CloseEmojiFallback);
      if (emojiKeyboardFrameLayout != null) {
        emojiKeyboardFrameLayout.setVisible(false);
      }
      setEmojiShown(false, true);
      emojiButton.setImageResource(getTargetIcon(true));
    }
  }

  private void updateRecordLayout () {
    context().getRecordAudioVideoController().updatePositions();
  }

  /*@Override
  public boolean onBackspace () {
    if (inputView.length() > 0) {
      inputView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
      return true;
    }
    return false;
  }

  @Override
  public void onEmojiSelected (String emoji) {
    inputView.onEmojiSelected(emoji);
  }*/

  @Override
  public void onEnterEmoji (String emoji) {
    inputView.onEmojiSelected(emoji);
  }

  @Override
  public void onEnterCustomEmoji (TGStickerObj sticker) {
    inputView.onCustomEmojiSelected(sticker);
  }

  @Override
  public long getStickerSuggestionsChatId () {
    return getChatId();
  }

  @Override
  public long getOutputChatId () {
    return getChatId();
  }

  @Override
  public boolean onSendSticker (View view, TGStickerObj sticker, TdApi.MessageSendOptions sendOptions) {
    if (lastJunkTime == 0l || SystemClock.uptimeMillis() - lastJunkTime >= JUNK_MINIMUM_DELAY) {
      if (sendSticker(view, sticker.getSticker(), sticker.getFoundByEmoji(), true, sendOptions)) {
        lastJunkTime = SystemClock.uptimeMillis();
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean onSendGIF (View view, TdApi.Animation animation) {
    if (lastJunkTime == 0l || SystemClock.uptimeMillis() - lastJunkTime >= JUNK_MINIMUM_DELAY) {
      if (sendAnimation(view, animation, true)) {
        lastJunkTime = SystemClock.uptimeMillis();
        return true;
      }
    }
    return false;
  }

  @Override
  public android.widget.EditText tgx101EmojiField () {
    return inputView;
  }

  @Override
  public void onDeleteEmoji () {
    if (inputView.length() > 0) {
      inputView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
    }
  }

  @Override
  public void onSearchRequested (EmojiLayout layout, boolean areStickers) {
    setInputInlineBot(0, "@" + tdlib.getAnimationSearchBotUsername());
  }

  private boolean tgx101TypingHidesArrow;

  /** TGx101: the finger scrolled the chat — the arrow is allowed again even with text in the field */
  public void tgx101OnUserScroll () {
    if (tgx101TypingHidesArrow) {
      tgx101TypingHidesArrow = false;
      if (manager != null) manager.checkScrollToBottomButton();
    }
  }

  // TGx101 (user 2026-10-16 «калькулятор в поле ввода, как на iPhone»): the field holds a sum — its result rides
  // above the field at the right; a tap writes « = 41» after it (or the answer after a typed «=»), a long press copies it

  private TextView tgx101CalcChip;
  private String tgx101CalcResult;
  private final android.view.ViewTreeObserver.OnPreDrawListener tgx101CalcFollow = () -> {
    tgx101PlaceCalcChip();
    return true;
  };

  /** (user 2026-11-04, video 17:53 «не считает, если в поле уже есть текст»): the sum is the line the cursor stands on, not the whole field */
  private CharSequence tgx101CalcLine (CharSequence all) {
    if (all == null || inputView == null) return all;
    int cursor = Math.max(0, Math.min(all.length(), inputView.getSelectionEnd()));
    tgx101CalcLineEnd = cursor;
    while (tgx101CalcLineEnd < all.length() && all.charAt(tgx101CalcLineEnd) != '\n') tgx101CalcLineEnd++;
    int start = cursor;
    while (start > 0 && all.charAt(start - 1) != '\n') start--;
    return all.subSequence(start, tgx101CalcLineEnd);
  }

  private int tgx101CalcLineEnd;

  private void tgx101UpdateCalc (CharSequence all) {
    CharSequence text = tgx101CalcLine(all);
    String result = org.thunderdog.challegram.tool.Tgx101Calc.evaluate(text);
    if (result != null && (contentView == null || bottomWrap == null)) result = null;
    if (result == null && text != null && tgx101CalcResult != null) {
      String t = text.toString().trim();
      // «12*3+» — still typing the sum: the last answer stays (test 2026-10-16: it went away and didn't come back)
      if (!t.isEmpty() && "+-*/×÷x^(−".indexOf(t.charAt(t.length() - 1)) >= 0 && org.thunderdog.challegram.tool.Tgx101Calc.evaluate(t.substring(0, t.length() - 1)) != null) return;
    }
    if (result == null) {
      if (tgx101CalcChip != null && tgx101CalcChip.getVisibility() == View.VISIBLE) {
        tgx101CalcChip.animate().cancel();
        tgx101CalcChip.animate().alpha(0f).setDuration(120).withEndAction(() -> tgx101CalcChip.setVisibility(View.GONE)).start();
        contentView.getViewTreeObserver().removeOnPreDrawListener(tgx101CalcFollow);
      }
      tgx101CalcResult = null;
      return;
    }
    tgx101CalcResult = result;
    if (tgx101CalcChip == null) {
      tgx101CalcChip = new TextView(context());
      tgx101CalcChip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
      tgx101CalcChip.setTypeface(Fonts.getRobotoMedium());
      tgx101CalcChip.setTextColor(0xffffffff);
      tgx101CalcChip.setGravity(Gravity.CENTER);
      tgx101CalcChip.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
      android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
      bg.setColor(Theme.getColor(ColorId.fillingPositive));
      bg.setCornerRadius(Screen.dp(18f));
      tgx101CalcChip.setBackground(bg);
      if (Build.VERSION.SDK_INT >= 21) tgx101CalcChip.setElevation(Screen.dp(3f));
      Views.setClickable(tgx101CalcChip);
      tgx101CalcChip.setOnClickListener(v -> {
        if (inputView == null || tgx101CalcResult == null) return;
        String now = tgx101CalcLine(inputView.getText()).toString();
        String add = now.trim().endsWith("=") ? (now.endsWith(" ") ? "" : " ") + tgx101CalcResult : " = " + tgx101CalcResult;
        int at = tgx101CalcLineEnd;
        inputView.getText().insert(at, add);
        inputView.setSelection(at + add.length());
        org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.TICK);
      });
      tgx101CalcChip.setOnLongClickListener(v -> {
        if (tgx101CalcResult != null) UI.copyText(tgx101CalcResult, R.string.CopiedText);
        return true;
      });
      RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(36f));
      lp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      lp.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
      lp.rightMargin = Screen.dp(12f);
      contentView.addView(tgx101CalcChip, lp);
      tgx101CalcChip.setVisibility(View.GONE);
    }
    tgx101CalcChip.setText("= " + result);
    tgx101CalcChip.animate().cancel(); // a hide on its way (its end would take the chip away again)
    if (tgx101CalcChip.getVisibility() != View.VISIBLE || tgx101CalcChip.getAlpha() < 1f) {
      if (tgx101CalcChip.getVisibility() != View.VISIBLE) tgx101CalcChip.setAlpha(0f);
      tgx101CalcChip.setVisibility(View.VISIBLE);
      tgx101CalcChip.animate().alpha(1f).setDuration(150).start();
      contentView.getViewTreeObserver().removeOnPreDrawListener(tgx101CalcFollow);
      contentView.getViewTreeObserver().addOnPreDrawListener(tgx101CalcFollow);
      tgx101PlaceCalcChip();
    }
  }

  private final int[] tgx101PadListLoc = new int[2], tgx101PadCapsuleLoc = new int[2], tgx101CalcAt = new int[2], tgx101CalcRoot = new int[2];

  /** just above the field, wherever the keyboard or the floating field put it */
  private void tgx101PlaceCalcChip () {
    if (tgx101CalcChip == null || tgx101CalcChip.getVisibility() != View.VISIBLE || bottomWrap == null) return;
    int[] at = tgx101CalcAt, root = tgx101CalcRoot;
    bottomWrap.getLocationOnScreen(at);
    contentView.getLocationOnScreen(root);
    float y = (at[1] - root[1]) - Screen.dp(8f) - contentView.getHeight();
    if (tgx101CalcChip.getTranslationY() != y) tgx101CalcChip.setTranslationY(y);
  }


  public void onInputTextChange (CharSequence charSequence, boolean byUserAction) {
    tgx101UpdateCalc(charSequence);
    if (byUserAction && charSequence != null && charSequence.length() > 0 && !tgx101TypingHidesArrow) {
      tgx101TypingHidesArrow = true;
      if (manager != null) manager.checkScrollToBottomButton(); // TGx101: typing hides the arrow
    } else if (manager != null && (charSequence == null || charSequence.length() == 0)) {
      manager.checkScrollToBottomButton(); // and an empty field brings it back
    }
    if (sendMenu != null) {
      sendMenu.hideMenu();
    }
    if (emojiLayout != null) {
      emojiLayout.onTextChanged(charSequence);
    }
    updateSendButton(charSequence, true);
    if (byUserAction && charSequence != null && charSequence.length() > 0) {
      if (!tgx101TypedScheduled) {
        tgx101TypedScheduled = true;
        UI.post(tgx101KeepTyped, 1200);
      }
    } else if (byUserAction) {
      tgx101ForgetTyped();
    }
    if (byUserAction) {
      setTyping(charSequence.length() > 0);
      inputView.setTextChangedSinceChatOpened(true);
    }
  }

  @Override
  public boolean isEmojiInputEmpty () {
    return inputView == null || inputView.getText().length() == 0;
  }

  public int getTopOffset () {
    int total = topBar.getTotalVisualHeight();
    total *= (1f - getSearchTransformFactor());
    return total + tgx101VeilShift; // TGx101: the list starts under the header in the veil mode
  }

  private boolean tgx101Veil;
  private int tgx101VeilShift;
  private float tgx101VeilValue;
  private @Nullable View tgx101VeilTail;
  private int tgx101TailRows;
  private float tgx101TailVeil;
  private static final float TGX101_VEIL_FADE = org.thunderdog.challegram.navigation.Tgx101Veil.FADE_DP;

  /** room a jump leaves under the header's rows so a message's top isn't under their fade */
  public int tgx101VeilFadeGap () {
    return tgx101Veil ? Screen.dp(14f) : 0; // under the dense part of the fade
  }

  /** the header's rows (call, pinned) continue the header: no shadow between them */
  @Override
  public boolean tgx101HeaderShadowHidden () {
    return tgx101Veil && tgx101TailRows > 0;
  }

  @Override
  public float tgx101HeaderVeil () {
    return tgx101Veil && !inSearchMode() && !inSelectMode() ? tgx101VeilValue : 0f;
  }

  // TGx101 (user 2026-10-19 «давай оба варианта»): in the veil mode the pinned row slides away under the header while
  // the chat is scrolled down (towards newer messages) and comes back on scrolling up; the list itself doesn't move
  private float tgx101PinnedHide, tgx101PinnedHideTarget;
  private boolean tgx101FingerScroll;
  private int tgx101PinnedScrollSum;
  private @Nullable android.animation.ValueAnimator tgx101PinnedHideAnimator;

  private void tgx101TrackPinnedHide (int dy) {
    if (!tgx101Veil || pinnedMessagesBar == null || dy == 0) return;
    if (Integer.signum(dy) != Integer.signum(tgx101PinnedScrollSum)) tgx101PinnedScrollSum = 0;
    tgx101PinnedScrollSum += dy;
    if (Math.abs(tgx101PinnedScrollSum) < Screen.dp(24f)) return;
    tgx101SetPinnedHidden(tgx101PinnedScrollSum > 0 && topBar.isVisible(pinnedMessagesItem) && !inSearchMode() && !inSelectMode());
  }

  private void tgx101SetPinnedHidden (boolean hidden) {
    float target = hidden ? 1f : 0f;
    if (tgx101PinnedHideTarget == target) return;
    tgx101PinnedHideTarget = target;
    if (tgx101PinnedHideAnimator != null) tgx101PinnedHideAnimator.cancel();
    tgx101PinnedHideAnimator = android.animation.ValueAnimator.ofFloat(tgx101PinnedHide, target);
    tgx101PinnedHideAnimator.setDuration(220);
    tgx101PinnedHideAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
    tgx101PinnedHideAnimator.addUpdateListener(a -> {
      tgx101PinnedHide = (float) a.getAnimatedValue();
      tgx101ApplyPinnedHide();
    });
    tgx101PinnedHideAnimator.start();
  }

  private void tgx101ApplyPinnedHide () {
    if (pinnedMessagesBar == null) return;
    float f = tgx101PinnedHide;
    pinnedMessagesBar.tgx101SetSlide(f); // its place in the header's rows belongs to CollapseListView: it slides within it
    tgx101UpdateVeil();
  }

  /** how far the veil has come: none while the oldest message stands below the header, whole once it's 80 dp under it */
  private void tgx101UpdateVeil () {
    if (!tgx101Veil || messagesView == null) return;
    float value = 1f;
    RecyclerView.LayoutManager lm = messagesView.getLayoutManager();
    if (lm instanceof LinearLayoutManager) {
      int count = lm.getItemCount();
      if (count == 0) {
        value = 0f;
      } else if (((LinearLayoutManager) lm).findLastVisibleItemPosition() >= count - 1) {
        View oldest = lm.findViewByPosition(count - 1);
        if (oldest != null) value = MathUtils.clamp((float) (messagesView.getPaddingTop() + topBar.getTotalVisualHeight() - oldest.getTop()) / Screen.dp(80f));
      }
    }
    boolean shadowWas = tgx101HeaderShadowHidden();
    if (tgx101VeilTail != null) {
      if (pinnedMessagesBar != null && !topBar.isVisible(pinnedMessagesItem) && tgx101PinnedHideTarget != 0f) { // gone: back in place for next time
        if (tgx101PinnedHideAnimator != null) tgx101PinnedHideAnimator.cancel();
        tgx101PinnedHide = tgx101PinnedHideTarget = 0f;
        pinnedMessagesBar.tgx101SetSlide(0f);
      }
      int rows = topBar.getTotalVisualHeight();
      if (pinnedMessagesBar != null && topBar.isVisible(pinnedMessagesItem)) rows -= Math.round(pinnedMessagesBar.getHeight() * tgx101PinnedHide);
      float tailVeil = !inSearchMode() && !inSelectMode() ? value : 0f;
      int tail = rows + Screen.dp(TGX101_VEIL_FADE);
      if (tgx101VeilTail.getLayoutParams().height != tail) Views.setLayoutHeight(tgx101VeilTail, tail);
      if (tgx101TailRows != rows || tgx101TailVeil != tailVeil) {
        tgx101TailRows = rows;
        tgx101TailVeil = tailVeil;
        tgx101VeilTail.invalidate();
      }
    }
    if (shadowWas != tgx101HeaderShadowHidden() && tgx101VeilValue == value) {
      NavigationController navigation = navigationController();
      if (navigation != null && navigation.getHeaderView() != null) navigation.getHeaderView().invalidate();
    }
    if (tgx101VeilValue != value) {
      tgx101VeilValue = value;
      NavigationController navigation = navigationController();
      if (navigation != null && navigation.getHeaderView() != null) navigation.getHeaderView().invalidate();
    }
  }

  public final void onMessagesFrameChanged () {
    tgx101PlaceTranslateButton();
    tgx101UpdateVeil();
    context().updateHackyOverlaysPositions();
    manager.onViewportMeasure();
    if (attachedFiles != null && attachedFiles.getParent() != null) {
      attachedFiles.updatePosition(true);
    }
    if (messagesView != null) {
      messagesView.invalidate();
    }
  }

  private final int[] cursorCoordinates = new int[2], symbolUnderCursorPosition = new int[2];

  public int[] getInputCursorOffset () {
    if (inputView == null) {
      cursorCoordinates[0] = cursorCoordinates[1] = 0;
      return cursorCoordinates;
    }
    inputView.getSymbolUnderCursorPosition(symbolUnderCursorPosition);
    cursorCoordinates[0] = symbolUnderCursorPosition[0] + inputView.getLeft() + inputView.getPaddingLeft();
    int y = context.getRootView().getMeasuredHeight() - getInputOffset(true) - extraBottomInset;
    // cursorCoordinates[1] = symbolUnderCursorPosition[1] - inputView.getLineHeight() + context.getRootView().getMeasuredHeight() - extraBottomInset - getInputOffset(true) - Screen.dp(40);
    cursorCoordinates[1] = y;
    return cursorCoordinates;
  }

  public int getInputOffset (boolean excludeTranslation) {
    if (bottomWrap.getVisibility() == View.GONE) {
      return 0;
    }
    float bottom = bottomWrap.getMeasuredHeight();
    if (!excludeTranslation) {
      bottom += getReplyOffset();
      // TGx101 (user 2026-10-14 10:03 «с такими вложениями плавности при вводе уже нет»): the attached files sat on the
      // field's real top, which jumps a line at once, while the drawn top glides — they follow the drawn top now
      bottom -= tgx101TopReveal + tgx101FieldShift();
    }
    bottom += getKeyboardOffset();
    bottom -= extraBottomInset;
    return (int) bottom;
  }

  // Stickers

  private static final long JUNK_MINIMUM_DELAY = 200l;
  private long lastJunkTime;

  // Record

  public LinearLayout getBottomWrap () {
    return bottomWrap;
  }

  /** TGx101: what of {@link #getBottomWrap()} is panels under the input row (the emoji / stickers / GIF panel, a bot's
   *  keyboard) — the voice recording bar covers the row only, not them */
  public int tgx101PanelsUnderInput () {
    int h = 0;
    if (bottomWrap == null) return 0;
    for (View v : new View[] {emojiKeyboardFrameLayout, keyboardWrapper}) {
      if (v != null && v.getParent() == bottomWrap && v.getVisibility() == View.VISIBLE) h += v.getHeight();
    }
    return h;
  }

  // Send sticker

  private boolean sendContent (View view, int rightId, int defaultRes, int specificRes, int specificUntilRes, boolean canReply, TdApi.MessageSendOptions sendOptions, Future<TdApi.InputMessageContent> content) {
    return sendContent(view, rightId, defaultRes, specificRes, specificUntilRes, canReply ? this::obtainReplyTo : null, sendOptions, content);
  }

  private boolean showGifRestriction (View view) {
    return showSlowModeRestriction(view, null) || showRestriction(view, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledStickers, R.string.ChatRestrictedStickers, R.string.ChatRestrictedStickersUntil);
  }

  public boolean showPhotoVideoRestriction (View view) { // TODO separate photos & videos
    return showPhotoVideoRestriction(view, true, true);
  }

  public boolean showPhotoVideoRestriction (View view, boolean checkPhotos, boolean checkVideos) { // TODO separate photos & videos
    Tdlib.RestrictionStatus photosStatus = checkPhotos ? tdlib.getRestrictionStatus(chat, RightId.SEND_PHOTOS) : null;
    Tdlib.RestrictionStatus videosStatus = checkVideos ? tdlib.getRestrictionStatus(chat, RightId.SEND_VIDEOS) : null;
    if (photosStatus == null && videosStatus == null) {
      return false;
    }

    if (showSlowModeRestriction(view, null)) {
      return true;
    }

    if (videosStatus == null || (videosStatus.isGlobal() && photosStatus != null && !photosStatus.isGlobal())) {
      // photo
      return showRestriction(view, RightId.SEND_PHOTOS, R.string.ChatDisabledPhoto, R.string.ChatRestrictedPhoto, R.string.ChatRestrictedPhotoUntil);
    }
    if (photosStatus == null || (photosStatus.isGlobal() && videosStatus != null && !videosStatus.isGlobal())) {
      // video
      return showRestriction(view, RightId.SEND_PHOTOS, R.string.ChatDisabledVideo, R.string.ChatRestrictedVideo, R.string.ChatRestrictedVideoUntil);
    }
    return showRestriction(view, RightId.SEND_PHOTOS, R.string.ChatDisabledMedia, R.string.ChatRestrictedMedia, R.string.ChatRestrictedMediaUntil);
  }

  public boolean showRestriction (View view, @RightId int rightId) {
    CharSequence text = tdlib.getDefaultRestrictionText(chat, rightId);
    return showRestriction(view, text);
  }

  public boolean showSlowModeRestriction (View v, @Nullable TdApi.MessageSendOptions sendOptions) {
    CharSequence restriction = tdlib().getSlowModeRestrictionText(getChatId(), sendOptions != null ? sendOptions.schedulingState : null);
    if (restriction != null) {
      if (v == sendButton || v == recordButton) {
        showBottomHint(restriction, true);
        isSlowModeRestrictionHintVisible = true;
        return true;
      }
      showRestriction(v, restriction);
      return true;
    }

    return false;
  }

  public boolean showRestriction (View view, CharSequence restrictionText) {
    if (restrictionText != null) {
      if (view == sendButton || view == recordButton) {
        showBottomHint(restrictionText, true);
      } else if (view == null) {
        UI.showToast(restrictionText, Toast.LENGTH_SHORT);
      } else {
        // A tooltip of the chat waits until it's focused, so one at a view of a screen above it,
        // e.g. the camera, isn't tied to the chat
        context().tooltipManager()
          .builder(view)
          .icon(R.drawable.baseline_warning_24)
          .controller(isFocused() ? this : null)
          .show(tdlib, restrictionText)
          .hideDelayed();
      }
      return true;
    }
    return false;
  }

  public boolean showRestriction (View view, @RightId int rightId, int defaultRes, int specificRes, int specificUntilRes) {
    CharSequence restrictionText = tdlib.buildRestrictionText(chat, rightId, defaultRes, specificRes, specificUntilRes);
    return showRestriction(view, restrictionText);
  }

  private boolean showAttachedFilesRestriction (
    List<MediaBottomFilesController.MusicEntry> musicEntries,
    List<String> files,
    List<String> fileNames,
    @Nullable TdApi.FormattedText caption,
    TdApi.MessageSendOptions sendOptions
  ) {
    if (showSlowModeRestriction(sendButton, sendOptions)) {
      return true;
    }
    if (!musicEntries.isEmpty() && showRestriction(sendButton, RightId.SEND_AUDIO)) {
      return true;
    }
    if (showFilesRestriction(sendButton, files, fileNames)) {
      return true;
    }
    int musicCount = musicEntries.size();
    if (showSingleMessageRestriction(sendButton, files, fileNames, musicCount, true, sendOptions)) {
      return true;
    }
    if (caption != null) {
      String text = caption.text.trim();
      int excessLength = text.codePointCount(0, text.length()) - tdlib.maxCaptionLength();
      if (excessLength > 0) {
        showBottomHint(Lang.pluralBold(R.string.EditMessageCaptionTooLong, excessLength), true);
        return true;
      }
    }
    return false;
  }

  private static @Nullable String getFileName (InlineResult<?> result) {
    // Paths of the system picker don't name files, unlike the names it gave
    if (result.getId().startsWith("content://") && result instanceof InlineResultCommon) {
      return ((InlineResultCommon) result).getTitle();
    }
    return null;
  }

  private int[] getCombineModes (List<String> files, @Nullable List<String> fileNames) {
    boolean allowAudio = tdlib.getRestrictionStatus(chat, RightId.SEND_AUDIO) == null;
    boolean allowVideos = tdlib.getRestrictionStatus(chat, RightId.SEND_VIDEOS) == null;
    boolean allowGifs = tdlib.getRestrictionStatus(chat, RightId.SEND_OTHER_MESSAGES) == null;
    int[] combineModes = new int[files.size()];
    for (int i = 0; i < combineModes.length; i++) {
      String path = files.get(i);
      String fileName = fileNames != null ? fileNames.get(i) : null;
      combineModes[i] = TD.getCombineMode(path, fileName, allowAudio, allowVideos, allowGifs);
    }
    return combineModes;
  }

  public boolean showFilesRestriction (
    View view,
    List<String> files,
    @Nullable List<String> fileNames
  ) {
    if (tdlib.getRestrictionStatus(chat, RightId.SEND_DOCS) != null) {
      for (int combineMode : getCombineModes(files, fileNames)) {
        if (combineMode == TD.COMBINE_MODE_FILES) {
          return showRestriction(view, RightId.SEND_DOCS);
        }
      }
    }
    return false;
  }

  public boolean showSendAsFileRestriction (View view, ImageGalleryFile file, boolean asFile) {
    return asFile && !file.isVideo() && showRestriction(view, RightId.SEND_DOCS);
  }

  public boolean showSingleMessageRestriction (
    View view,
    List<String> files,
    @Nullable List<String> fileNames,
    int musicCount,
    boolean needGroupMedia,
    @Nullable TdApi.MessageSendOptions sendOptions
  ) {
    int[] musicCombineModes = new int[musicCount];
    Arrays.fill(musicCombineModes, TD.COMBINE_MODE_AUDIO);
    int messageCount =
      TD.getMessageCount(getCombineModes(files, fileNames), needGroupMedia) +
      TD.getMessageCount(musicCombineModes, needGroupMedia);
    return messageCount > 1 && showSingleMessageRestriction(view, sendOptions);
  }

  public boolean showSingleMessageRestriction (
    View view,
    @Nullable TdApi.MessageSendOptions sendOptions
  ) {
    return showSingleMessageRestriction(view, sendOptions, R.string.SlowModeSingleMessage);
  }

  private boolean showSingleMessageRestriction (
    View view,
    @Nullable TdApi.MessageSendOptions sendOptions,
    @StringRes int restrictionRes
  ) {
    return
      isSingleMessageOnly(sendOptions) &&
      showRestriction(view, Lang.getString(restrictionRes));
  }

  private boolean isSingleMessageOnly (@Nullable TdApi.MessageSendOptions sendOptions) {
    // Slow mode lets one message or album through at a time, except scheduled ones and for admins
    long chatId = getChatId();
    boolean isScheduled = sendOptions != null && sendOptions.schedulingState != null;
    if (isScheduled || !tdlib.isSupergroup(chatId)) {
      return false;
    }
    long supergroupId = ChatId.toSupergroupId(chatId);
    TdApi.SupergroupFullInfo info = tdlib.cache().supergroupFull(supergroupId, false);
    TdApi.ChatMemberStatus status = tdlib.chatStatus(chatId);
    return info != null && info.slowModeDelay != 0 && status != null && !TD.isAdmin(status);
  }

  private boolean sendContent (View view, @RightId int rightId, int defaultRes, int specificRes, int specificUntilRes, Future<ReplyInfo> replyToFuture, TdApi.MessageSendOptions initialSendOptions, Future<TdApi.InputMessageContent> content) {
    return sendContent(view, rightId, defaultRes, specificRes, specificUntilRes, replyToFuture, initialSendOptions, content, null);
  }

  /** {@code inTopic}: the forum topic to send to instead of the one on screen (TGx101: the topic of the message acted on) */
  private boolean sendContent (View view, @RightId int rightId, int defaultRes, int specificRes, int specificUntilRes, Future<ReplyInfo> replyToFuture, TdApi.MessageSendOptions initialSendOptions, Future<TdApi.InputMessageContent> content, @Nullable TdApi.MessageTopic inTopic) {
    if (showSlowModeRestriction(view, initialSendOptions) || showRestriction(view, rightId, defaultRes, specificRes, specificUntilRes))
      return false;
    pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
      ReplyInfo replyInfo = replyToFuture != null ? replyToFuture.getValue() : null;
      TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
      TdApi.MessageTopic topicId = inTopic != null ? inTopic : getMessageTopicId(replyInfo);
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
        modifiedSendOptions,
        getInputSuggestedPostInfo(replyInfo),
        obtainSilentMode()
      );

      TdApi.InputMessageContent inputMessageContent = content.getValue();
      tdlib.sendMessage(chat.id, topicId, replyTo, sendOptions, inputMessageContent, null);
    });
    return true;
  }

  private boolean sendSticker (View view, TdApi.Sticker sticker, String emoji, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    if (sticker == null) {
      return false;
    }
    if (Td.isPremium(sticker) && tdlib.ui().showPremiumAlert(this, view, TdlibUi.PremiumFeature.STICKER)) {
      return false;
    }
    if (Td.customEmojiId(sticker) != 0 && canWriteMessages() && inputView != null) {
      inputView.onCustomEmojiSelected(sticker);
      return false;
    }
    if (Td.customEmojiId(sticker) != 0 && canWriteMessages() && inputView != null) {
      inputView.onCustomEmojiSelected(sticker);
      return false;
    }
    // TGx101 «Подтверждение» (user 2026-11-13): asked first when switched on
    if (Tgx101SendConfirmSheet.ask(this, org.thunderdog.challegram.unsorted.Settings.CONFIRM_STICKER, getChatId(), null, !StringUtils.isEmpty(emoji) ? emoji : sticker.emoji, null,
      () -> sendContent(view, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledStickers, R.string.ChatRestrictedStickers, R.string.ChatRestrictedStickersUntil, allowReply, initialSendOptions, () -> new TdApi.InputMessageSticker(new TdApi.InputSticker(new TdApi.InputFileId(sticker.sticker.id), null, 0, 0), emoji)), null)) {
      return true;
    }
    return sendContent(view, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledStickers, R.string.ChatRestrictedStickers, R.string.ChatRestrictedStickersUntil, allowReply, initialSendOptions, () -> new TdApi.InputMessageSticker(new TdApi.InputSticker(new TdApi.InputFileId(sticker.sticker.id), null, 0, 0), emoji));
  }

  private void sendSticker (String path, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    sendContent(null, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledStickers, R.string.ChatRestrictedStickers, R.string.ChatRestrictedStickersUntil, allowReply, initialSendOptions, () -> new TdApi.InputMessageSticker(new TdApi.InputSticker(TD.createInputFile(path), null, 0, 0), null));
  }

  private boolean sendAnimation (View view, TdApi.Animation animation, boolean allowReply) {
    if (Tgx101SendConfirmSheet.ask(this, org.thunderdog.challegram.unsorted.Settings.CONFIRM_GIF, getChatId(), null, null,
      animation.duration > 0 ? "GIF · " + Strings.buildDuration(animation.duration) : "GIF",
      () -> sendContent(view, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledGifs, R.string.ChatRestrictedGifs, R.string.ChatRestrictedGifsUntil, allowReply, Td.newSendOptions(), () -> TD.toInputMessageContent(animation)), null)) {
      return true;
    }
    return sendContent(view, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledGifs, R.string.ChatRestrictedGifs, R.string.ChatRestrictedGifsUntil, allowReply, Td.newSendOptions(), () -> TD.toInputMessageContent(animation));
  }

  private void sendDice (View view, String emoji) {
    sendDice(view, emoji, null);
  }

  private void sendDice (View view, String emoji, @Nullable TdApi.MessageTopic inTopic) {
    int disabledRes, restrictedRes, restrictedUntilRes;
    if (ContentPreview.EMOJI_DART.textRepresentation.equals(emoji)) {
      disabledRes = R.string.ChatDisabledDart;
      restrictedRes = R.string.ChatRestrictedDart;
      restrictedUntilRes = R.string.ChatRestrictedDartUntil;
    } else if (ContentPreview.EMOJI_DICE.textRepresentation.equals(emoji)) {
      disabledRes = R.string.ChatDisabledDice;
      restrictedRes = R.string.ChatRestrictedDice;
      restrictedUntilRes = R.string.ChatRestrictedDiceUntil;
    } else {
      disabledRes = R.string.ChatDisabledStickers;
      restrictedRes = R.string.ChatRestrictedStickers;
      restrictedUntilRes = R.string.ChatRestrictedStickersUntil;
    }
    sendContent(view, RightId.SEND_OTHER_MESSAGES, disabledRes, restrictedRes, restrictedUntilRes, (Future<ReplyInfo>) null, Td.newSendOptions(), () -> new TdApi.InputMessageDice(emoji, false), inTopic);
  }

  // Event log

  private TdApi.ChatAdministrators chatAdmins;
  private RunnableData<TdApi.ChatAdministrators> pendingChatAdminsCallback;

  private void loadChannelAdmins (RunnableData<TdApi.ChatAdministrators> after) {
    if (chatAdmins != null) {
      after.runWithData(chatAdmins);
      return;
    }
    if (pendingChatAdminsCallback != null) {
      pendingChatAdminsCallback = after;
      return;
    }
    pendingChatAdminsCallback = after;

    // TdApi.Function function = new TdApi.GetSupergroupMembers(TD.getChatSupergroupId(chat), new TdApi.ChannelMembersFilterAdministrators(), 0, 200);

    long chatId = chat.id;
    Client.ResultHandler handler = object -> {
      switch (object.getConstructor()) {
        case TdApi.ChatAdministrators.CONSTRUCTOR: {
          tdlib.ui().post(() -> {
            if (!isDestroyed()) {
              TdApi.ChatAdministrators members = (TdApi.ChatAdministrators) object;
              chatAdmins = members;
              pendingChatAdminsCallback.runWithData(members);
            }
          });
          break;
        }
        case TdApi.Error.CONSTRUCTOR: {
          UI.showError(object);
          break;
        }
      }
    };
    if (tdlib.isSupergroupChat(chat) && tdlib.telegramAntiSpamUserId() != 0) {
      tdlib.client().send(new TdApi.GetUser(tdlib.telegramAntiSpamUserId()), ignored -> {
        tdlib.client().send(new TdApi.GetChatAdministrators(chatId), handler);
      });
    } else {
      tdlib.client().send(new TdApi.GetChatAdministrators(chatId), handler);
    }
  }

  private static boolean checkFilter (@IdRes int filterId, TdApi.ChatEventLogFilters filters) {
    if (filters == null) {
      return true;
    }
    if (filterId == R.id.btn_filterAll) {
      return TD.isAll(filters);
    } else if (filterId == R.id.btn_filterRestrictions) {
      return filters.memberRestrictions;
    } else if (filterId == R.id.btn_filterAdmins) {
      return filters.memberPromotions;
    } else if (filterId == R.id.btn_filterMembers) {
      return filters.memberJoins || filters.memberInvites;
    } else if (filterId == R.id.btn_filterInviteLinks) {
      return filters.inviteLinkChanges;
    } else if (filterId == R.id.btn_filterInfo) {
      return filters.infoChanges;
    } else if (filterId == R.id.btn_filterSettings) {
      return filters.settingChanges;
    } else if (filterId == R.id.btn_filterDeletedMessages) {
      return filters.messageDeletions;
    } else if (filterId == R.id.btn_filterEditedMessages) {
      return filters.messageEdits;
    } else if (filterId == R.id.btn_filterPinnedMessages) {
      return filters.messagePins;
    } else if (filterId == R.id.btn_filterLeavingMembers) {
      return filters.memberLeaves;
    } else if (filterId == R.id.btn_filterVideoChats) {
      return filters.videoChatChanges;
    }
    return false;
  }

  private void openEventLogSettings () {
    loadChannelAdmins(result -> {
        if (!isFocused()) {
          return;
        }

        TdApi.ChatEventLogFilters filters = manager.getEventLogFilters();
        long[] userIds = manager.getEventLogUserIds();

        ArrayList<ListItem> items = new ArrayList<>();

        final int[] ids;
        final String[] strings;

        final boolean isChannel = tdlib.isChannel(chat.id);

        if (isChannel) {
          ids = new int[] {
            R.id.btn_filterAll,
            R.id.btn_filterAdmins,
            R.id.btn_filterMembers,
            R.id.btn_filterInviteLinks,
            R.id.btn_filterInfo,
            R.id.btn_filterSettings,
            R.id.btn_filterDeletedMessages,
            R.id.btn_filterEditedMessages,
            R.id.btn_filterPinnedMessages,
            R.id.btn_filterLeavingMembers,
            R.id.btn_filterVideoChats
          };
          strings = new String[] {
            Lang.getString(R.string.EventLogFilterAll),
            Lang.getString(R.string.EventLogFilterNewAdmins),
            Lang.getString(R.string.EventLogFilterNewMembers),
            Lang.getString(R.string.EventLogFilterInviteLinks),
            Lang.getString(R.string.EventLogFilterChannelInfo),
            Lang.getString(R.string.EventLogFilterChannelSettings),
            Lang.getString(R.string.EventLogFilterDeletedMessages),
            Lang.getString(R.string.EventLogFilterEditedMessages),
            Lang.getString(R.string.EventLogFilterPinnedMessages),
            Lang.getString(R.string.EventLogFilterLeavingMembers),
            Lang.getString(R.string.EventLogFilterLiveStreams)
          };
        } else {
          ids = new int[] {
            R.id.btn_filterAll,
            R.id.btn_filterRestrictions,
            R.id.btn_filterAdmins,
            R.id.btn_filterMembers,
            R.id.btn_filterInviteLinks,
            R.id.btn_filterInfo,
            R.id.btn_filterSettings,
            R.id.btn_filterDeletedMessages,
            R.id.btn_filterEditedMessages,
            R.id.btn_filterPinnedMessages,
            R.id.btn_filterLeavingMembers,
            R.id.btn_filterVideoChats
          };
          strings = new String[] {
            Lang.getString(R.string.EventLogFilterAll),
            Lang.getString(R.string.EventLogFilterNewRestrictions),
            Lang.getString(R.string.EventLogFilterNewAdmins),
            Lang.getString(R.string.EventLogFilterNewMembers),
            Lang.getString(R.string.EventLogFilterInviteLinks),
            Lang.getString(R.string.EventLogFilterGroupInfo),
            Lang.getString(R.string.EventLogFilterGroupSettings),
            Lang.getString(R.string.EventLogFilterDeletedMessages),
            Lang.getString(R.string.EventLogFilterEditedMessages),
            Lang.getString(R.string.EventLogFilterPinnedMessages),
            Lang.getString(R.string.EventLogFilterLeavingMembers),
            Lang.getString(R.string.EventLogFilterVoiceChats)
          };
        }

        boolean isFirst = true;
        int i = 0;

        for (int id : ids) {
          if (isFirst) {
            isFirst = false;
          } else {
            items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          }
          items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, id == R.id.btn_filterAll ? id : R.id.btn_filter, 0, strings[i], id, checkFilter(id, filters)).setData(filters));
          i++;
        }
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM).setTextColorId(ColorId.background));

        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP).setTextColorId(ColorId.background));

        items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_members, 0, R.string.EventLogAllAdmins, userIds == null));

        if (tdlib.isSupergroupChat(chat)) {
          TdApi.SupergroupFullInfo fullInfo = tdlib.cache().supergroupFull(ChatId.toSupergroupId(chat.id));
          if (fullInfo != null && fullInfo.hasAggressiveAntiSpamEnabled) {
            long userId = tdlib.telegramAntiSpamUserId();
            if (userId != 0) {
              items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
              items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR, R.id.user, 0, tdlib.cache().userName(userId), userIds == null || ArrayUtils.indexOf(userIds, userId) != -1).setLongId(userId).setLongValue(userId));
            }
          }
        }

        for (TdApi.ChatAdministrator admin : chatAdmins.administrators) {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR, R.id.user, 0, tdlib.cache().userName(admin.userId), userIds == null || ArrayUtils.indexOf(userIds, admin.userId) != -1).setLongId(admin.userId).setLongValue(admin.userId));
        }


        ListItem[] array = new ListItem[items.size()];
        items.toArray(array);

        final SettingsWrapBuilder b = new SettingsWrapBuilder(R.id.btn_filter);
        showSettings(b
          .setNeedSeparators(false)
          .setNeedRootInsets(true)
          .setRawItems(array)
          .setSaveStr(R.string.Apply)
          .setAllowResize(true)
          .setDisableToggles(true)
          .setOnActionButtonClick((wrap, view, isCancel) -> {
            if (isCancel) {
              return false;
            }

            final TdApi.ChatEventLogFilters filter = new TdApi.ChatEventLogFilters(
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true
            );
            final LongList userIds1;


            int i12 = wrap.adapter.indexOfViewById(R.id.btn_members);
            if (i12 != -1 && wrap.adapter.getItems().get(i12).isSelected()) {
              userIds1 = null;
            } else {
              userIds1 = new LongList(chatAdmins != null ? chatAdmins.administrators.length : 10);
            }

            int filterCount = 0;

            final List<ListItem> listItems = wrap.adapter.getItems();
            final int totalCount = listItems.size();
            for (i12 = 0; i12 < totalCount; i12++) {
              ListItem item = listItems.get(i12);
              final int itemId = item.getId();

              if (itemId == R.id.btn_filter) {
                boolean isSelected = item.isSelected();
                if (isSelected) {
                  filterCount++;
                }
                final int checkId = item.getCheckId();
                if (checkId == R.id.btn_filterRestrictions) {
                  filter.memberRestrictions = isSelected;
                } else if (checkId == R.id.btn_filterAdmins) {
                  filter.memberPromotions = isSelected;
                } else if (checkId == R.id.btn_filterMembers) {
                  filter.memberJoins = filter.memberInvites = isSelected;
                } else if (checkId == R.id.btn_filterInviteLinks) {
                  filter.inviteLinkChanges = isSelected;
                } else if (checkId == R.id.btn_filterInfo) {
                  filter.infoChanges = isSelected;
                } else if (checkId == R.id.btn_filterDeletedMessages) {
                  filter.messageDeletions = isSelected;
                } else if (checkId == R.id.btn_filterSettings) {
                  filter.settingChanges = isSelected;
                } else if (checkId == R.id.btn_filterEditedMessages) {
                  filter.messageEdits = isSelected;
                } else if (checkId == R.id.btn_filterPinnedMessages) {
                  filter.messagePins = isSelected;
                } else if (checkId == R.id.btn_filterLeavingMembers) {
                  filter.memberLeaves = isSelected;
                } else if (checkId == R.id.btn_filterVideoChats) {
                  filter.videoChatChanges = isSelected;
                }
              } else if (itemId == R.id.user) {
                if (item.isSelected() && userIds1 != null) {
                  userIds1.append(item.getLongValue());
                }
              }
            }

            if (filterCount == 0 || (userIds1 != null && userIds1.size() == 0)) {
              context.tooltipManager().builder(view).show(null, tdlib, R.drawable.baseline_warning_24, Lang.getString(R.string.EventLogEmptyFilter));
              return true;
            }

            manager.applyEventLogFilters(filter, userIds1 != null ? userIds1.get() : null);

            return false;
          })
          .setSettingProcessor((item, view, isUpdate) -> {
            switch (item.getViewType()) {
              case ListItem.TYPE_CHECKBOX_OPTION:
              case ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR: {
                long userId = item.getLongValue();
                view.setEmojiStatus(userId != 0 ? tdlib.cache().user(userId) : null);
                ((CheckBoxView) view.getChildAt(0)).setChecked(item.isSelected(), isUpdate);
                break;
              }
            }
          })
          .setOnSettingItemClick((view, settingsId, item, doneButton, settingsAdapter, window) -> {
            switch (item.getViewType()) {
              case ListItem.TYPE_CHECKBOX_OPTION:
              case ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR:
                break;
              default:
                return;
            }
            final boolean isSelect = ((CheckBoxView) ((SettingView) view).getChildAt(0)).toggle();
            item.setSelected(isSelect);

            final List<ListItem> allItems = settingsAdapter.getItems();
            final int size = allItems.size();

            final int itemId = item.getId();
            if (itemId == R.id.btn_members) {
              // Select/unselect all admins
              for (int i1 = 0; i1 < size; i1++) {
                ListItem userItem = allItems.get(i1);
                if (userItem.getId() == R.id.user && userItem.isSelected() != isSelect) {
                  userItem.setSelected(isSelect);
                  settingsAdapter.updateValuedSettingByPosition(i1);
                }
              }
            } else if (itemId == R.id.user) {
              // Select/unselect user, unselect "All admins"
              int i1 = settingsAdapter.indexOfViewById(R.id.btn_members);
              if (i1 != -1) {
                ListItem allItem = allItems.get(i1);
                if (allItem.isSelected()) {
                  allItem.setSelected(false);
                  settingsAdapter.updateValuedSettingByPosition(i1);
                }
              }
            } else if (itemId == R.id.btn_filterAll) {
              // Select/Unselect all filters
              for (int i1 = 0; i1 < size; i1++) {
                ListItem filterItem = allItems.get(i1);
                if (filterItem.getId() == R.id.btn_filter && filterItem.isSelected() != isSelect) {
                  filterItem.setSelected(isSelect);
                  settingsAdapter.updateValuedSettingByPosition(i1);
                }
              }
            } else if (itemId == R.id.btn_filter) {
              int selectedFilters = 0;
              for (int i1 = 0; i1 < size; i1++) {
                ListItem filterItem = allItems.get(i1);
                if (filterItem.getId() == R.id.btn_filter && filterItem.isSelected()) {
                  selectedFilters++;
                }
              }

              boolean allSelected = selectedFilters == ids.length - 1;

              int i1 = settingsAdapter.indexOfViewById(R.id.btn_filterAll);
              if (i1 != -1) {
                ListItem allItem = allItems.get(i1);
                if (allItem.isSelected() != allSelected) {
                  allItem.setSelected(allSelected);
                  settingsAdapter.updateValuedSettingByPosition(i1);
                }
              }
            }
          })
        );
    });
  }

  // Send text

  public void updateSendButton (CharSequence message, boolean animated) {
    sendButton.setIsActive(message.length() > 0 || isEditingCaption());
    checkSendButton(animated);
  }

  private void checkSendButton (boolean animated) {
    setSendVisible(inputView.getText().length() > 0 || isEditingMessage() || hasAttachedFiles() || pendingAttachment != null || tgx101Forward != null || tgx101Share != null, animated && getParentOrSelf().isAttachedToNavigationController());
  }

  private void displaySendButton () {
    sendButton.setVisibility(View.VISIBLE);
  }

  private void hideSendButton () {
    sendButton.setVisibility(View.INVISIBLE);
  }

  private void displayAttachButtons () {
    attachButtons.setVisibility(View.VISIBLE);
    if (canSelectSender()) {
      messageSenderButton.setVisibility(View.VISIBLE);
    }
  }

  private void hideAttachButtons () {
    attachButtons.setVisibility(View.INVISIBLE);
    if (!tgx101SenderOnLeft()) messageSenderButton.setVisibility(View.INVISIBLE); // on the left it stays while typing
  }

  private void displayEmojiButton () {
    emojiButton.setVisibility(Settings.instance().tgx101InputEmojiHidden() ? View.GONE : View.VISIBLE); // TGx101: MagiX
      tgx101UpdateInputStart();
    emojiButton.setOnClickListener(this);
  }

  private void hideEmojiButton () {
    emojiButton.setVisibility(View.INVISIBLE);
    emojiButton.setOnClickListener(null);
    if (tgx101LeftClip != null) tgx101LeftClip.setVisibility(View.GONE);
  }

  public SendButton getSendButton () {
    return sendButton;
  }

  public View getAttachButton () {
    return mediaButton;
  }

  private float sendFactor;

  private void setSendFactor (float factor) {
    if (this.sendFactor != factor) {
      this.sendFactor = factor;

      // (user 2026-12-18 «чтобы все 3 иконки вырастали из друг друга»): the mic (or the camera) goes into a turning ring and
      // the feather grows out of it, as the mic and the camera do; the clip and the rest only fade, quickly
      // (user 2026-12-23 «анимацию делаем как у пера»): the paper plane comes the same way
      sendButton.setAlpha(factor > 0f ? 1f : 0f);
      sendButton.tgx101SetMorph(factor);
      recordButton.tgx101SetSendMorph(factor);
      // (user 2026-12-18 «прятать скрепку и все кнопки рядом так же, как перо»): the clip and its neighbours go as the mic
      // does — smaller, a little turn, fading — one after another from the feather outwards; back, they grow in the same
      // order with the feather's light spring. Their places stay: nothing beside them moves
      boolean goingToSend = sendShown.getValue();
      int k = 0;
      for (int i = attachButtons.getChildCount() - 1; i >= 0; i--) {
        View child = attachButtons.getChildAt(i);
        if (child == recordButton || child.getVisibility() == View.GONE) continue;
        float delay = Math.min(.3f, k * .08f);
        k++;
        float shown; // 1 — in its place, 0 — gone
        float scale;
        if (goingToSend) {
          float out = MathUtils.clamp((factor - delay) / .45f);
          shown = 1f - out;
          scale = 1f - out;
        } else {
          float in = MathUtils.clamp(((1f - factor) - delay) / .5f);
          shown = in;
          scale = in >= 1f ? 1f : org.thunderdog.challegram.widget.SendButton.TGX101_GROW.getInterpolation(in);
        }
        child.setAlpha(Math.min(1f, shown * 1.4f));
        child.setScaleX(Math.max(0f, scale));
        child.setScaleY(Math.max(0f, scale));
        child.setRotation(shown >= 1f ? 0f : -100f * (1f - shown)); // back the way it went
      }
      messageSenderButton.setSendFactor(sendFactor);
      tgx101CheckPillFold();

      if (tooltipInfo != null && tooltipInfo.isVisible()) {
        tooltipInfo.reposition();
      }
    }
  }

  private static final int ANIMATOR_SEND = 9;

  private final BoolAnimator sendShown = new BoolAnimator(ANIMATOR_SEND, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 150l);

  private void setSendVisible (boolean isVisible, boolean animated) {
    if (isVisible && sendButton != null && sendButton.getVisibility() != View.VISIBLE) { // fix
      displaySendButton();
    }
    if (this.sendShown.getValue() != isVisible || !animated) {
      hideBottomHint();
      if (!sendShown.isAnimating()) {
        if (isVisible) {
          displaySendButton();
        } else {
          displayAttachButtons();
        }
      }
      float durationScale = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? android.animation.ValueAnimator.getDurationScale() : 1f; // Android 8+ only
      sendShown.setInterpolator(AnimatorUtils.LINEAR_INTERPOLATOR);
      sendShown.setDuration(durationScale > 0f && durationScale < 1f ? Math.round(340 / durationScale) : 340); // as the mic ↔ camera
      sendShown.setValue(isVisible, animated && isFocused());
      showMessageMenuTutorial();
    }
  }

  public void sendText (boolean applyMarkdown, TdApi.MessageSendOptions sendOptions) {
    if (inputView != null) {
      sendText(inputView.getOutputText(applyMarkdown), true, applyMarkdown, true, true, sendOptions);
    }
  }

  public void sendCommand (InlineResultCommand command) {
    pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> {
      if (ChatId.isUserChat(getChatId()) || command.getUsername() == null) {
        sendText(command.getCommand(), true, true, false, sendOptions);
      } else {
        sendText(command.getCommand() + '@' + command.getUsername(), true, true, false, sendOptions);
      }
    });
  }

  public void sendCommand (String command, String username) {
    pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> {
      if (ChatId.isPrivate(getChatId()) || username == null || command.contains("@")) {
        if (actionShowing && actionMode == ACTION_BOT_START) {
          hideActionButton();
        }
        sendText(command, false, false, false, sendOptions);
      } else {
        sendText(command + '@' + username, false, false, false, sendOptions);
      }
    });
  }

  private void sendText (String msg, boolean clearInput, boolean allowReply, boolean allowLinkPreview, TdApi.MessageSendOptions sendOptions) {
    sendText(new TdApi.FormattedText(msg, null), clearInput, true, allowReply, allowLinkPreview, sendOptions);
  }

  private boolean isSendingText;

  private void setIsSendingText (boolean isSendingText) {
    if (this.isSendingText != isSendingText) {
      this.isSendingText = isSendingText;
      if (isSendingText) tgx101ForgetTyped();
      setStackLocked(isSendingText);
      inputView.setInputBlocked(isSendingText);

    }
  }

  @SuppressWarnings("unchecked")
  private void sendText (TdApi.FormattedText msg, boolean clearInput, boolean allowDice, boolean allowReply, boolean allowLinkPreview, TdApi.MessageSendOptions initialSendOptions) {
    if ((Td.isEmpty(msg) && !(clearInput && inputView != null && inputView.getText().length() > 0)) || (isSendingText && clearInput)) {
      return;
    }
    if (!hasSendBasicMessagePermission()) {
      context().tooltipManager().builder(sendButton != null ? sendButton : inputView).show(tdlib, R.string.MessageInputTextDisabledHint).hideDelayed();
      return;
    }

    long chatId = getChatId();
    final @Nullable ReplyInfo replyInfo = allowReply ? (clearInput ? getCurrentReplyId() : obtainReplyTo()) : null;
    final TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
    final TdApi.LinkPreviewOptions linkPreviewOptions = allowLinkPreview ? obtainLinkPreviewOptions(false) : new TdApi.LinkPreviewOptions(
      true, "", false, false, false
    );
    final TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);

    TdApi.InputMessageContent content;
    if (allowDice && tdlib.shouldSendAsDice(msg)) {
      int disabledRes, restrictedRes, restrictedUntilRes;
      if (ContentPreview.EMOJI_DART.textRepresentation.equals(msg.text)) {
        disabledRes = R.string.ChatDisabledDart;
        restrictedRes = R.string.ChatRestrictedDart;
        restrictedUntilRes = R.string.ChatRestrictedDartUntil;
      } else if (ContentPreview.EMOJI_DICE.textRepresentation.equals(msg.text)) {
        disabledRes = R.string.ChatDisabledDice;
        restrictedRes = R.string.ChatRestrictedDice;
        restrictedUntilRes = R.string.ChatRestrictedDiceUntil;
      } else {
        disabledRes = R.string.ChatDisabledStickers;
        restrictedRes = R.string.ChatRestrictedStickers;
        restrictedUntilRes = R.string.ChatRestrictedStickersUntil;
      }
      if (showRestriction(sendButton, RightId.SEND_OTHER_MESSAGES, disabledRes, restrictedRes, restrictedUntilRes)) {
        return;
      }
      content = new TdApi.InputMessageDice(msg.text.trim(), clearInput);
    } else {
      content = new TdApi.InputMessageText(msg, linkPreviewOptions, clearInput);
    }

    boolean forceUpdateOrderOfInstalledStickerSets = Settings.instance().getNewSetting(Settings.SETTING_FLAG_DYNAMIC_ORDER_EMOJI_PACKS);
    final TdApi.MessageSendOptions finalSendOptions = Td.newSendOptions(
      initialSendOptions,
      getInputSuggestedPostInfo(replyInfo),
      obtainSilentMode(),
      forceUpdateOrderOfInstalledStickerSets
    );
    List<TdApi.Function<?>> functions = (List<TdApi.Function<?>>) (List<?>) TD.sendMessageText(chatId, topicId, replyTo, finalSendOptions, content, tdlib.maxMessageTextLength());

    View view = sendButton != null ? sendButton : inputView;
    if (showSlowModeRestriction(view, finalSendOptions)) {
      return;
    }
    int tooLongRes = R.string.SlowModeTextTooLong;
    if (functions.size() > 1 && showSingleMessageRestriction(view, finalSendOptions, tooLongRes)) {
      return;
    }

    if (clearInput) {
      if (finalSendOptions.schedulingState == null && functions.size() == 1) tgx101ArmSendFlight();
      final List<TdApi.Message> sentMessages = new ArrayList<>(functions.size());
      setIsSendingText(true);
      manager.setSentMessages(sentMessages);
      executeSendMessageFunctions(functions, sentMessages, finalSendOptions.schedulingState != null, success -> {
        clearInputAfterSend(success, allowReply, replyInfo, allowLinkPreview);
      });
    } else {
      for (TdApi.Function<?> function : functions) {
        tdlib.client().send(function, tdlib.messageHandler());
      }
    }
  }

  // TGx101 (user 2026-11-18 «точно как в оффе»): the words fly from the field into the new bubble (see Tgx101SendFlight)
  private Tgx101SendFlight tgx101Flight;
  private long tgx101SentAt;

  // (user 2026-11-18 «нам точно нужно, чтобы текст плыл из поля в чат? выглядит кринжово»): off — a copy of the words
  // flying apart from the bubble read as two texts; the quick start of the chat's glide stays. Code kept
  private static final boolean TGX101_SEND_FLIGHT = false;

  private void tgx101ArmSendFlight () {
    tgx101SentAt = android.os.SystemClock.uptimeMillis();
    if (!TGX101_SEND_FLIGHT) return;
    if (inputView == null || messagesView == null || contentView == null || inPreviewMode) return;
    if (tgx101Flight == null) {
      tgx101Flight = new Tgx101SendFlight(context(), messagesView);
      contentView.addView(tgx101Flight, new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    } else if (contentView.indexOfChild(tgx101Flight) != contentView.getChildCount() - 1) {
      tgx101Flight.bringToFront(); // something was added over it since (it must lie over the field and the chat)
    }
    tgx101Flight.arm(inputView);
  }

  /** A sent text message came into the chat: the words waiting over the field fly to it (it needs no rise-and-fade) */
  public boolean tgx101FlightBind (TGMessage message) {
    if (!(message instanceof org.thunderdog.challegram.data.TGMessageText)) return false;
    // no flight: a text just sent from here rises with the chat, whole, with no fade of its own (none in the official app)
    if (!TGX101_SEND_FLIGHT) return tgx101JustSent();
    return tgx101Flight != null && tgx101Flight.bind(message);
  }

  /** The field was emptied by sending a moment ago: its shrink and the chat's glide go quick, as the words fly */
  public boolean tgx101JustSent () {
    return tgx101SentAt != 0 && android.os.SystemClock.uptimeMillis() - tgx101SentAt < 400;
  }

  // (user 2026-12-14 23:03 «глянь как появляются сообщения и поднимается чат, сравни с эталоном», recorded side by side:
  // the reference's chat starts softly and stops softly over ~110 ms at the phone's 0.5× — its list animator's 250 ms
  // on (.199, .011, .279, .910); ours shot up at once (.2, 0, 0, 1) and was there in ~75 ms, a jerk)
  public static final long TGX101_SEND_DURATION = 250;

  public static android.view.animation.Interpolator tgx101SendCurve () {
    return androidx.core.view.animation.PathInterpolatorCompat.create(.199f, .011f, .279f, .910f);
  }

  private void clearInputAfterSend (boolean success, boolean allowReply, ReplyInfo replyTo, boolean allowLinkPreview) {
    if (!isDestroyed()) {
      manager.setSentMessages(null);
      if (success) {
        if (allowReply) {
          closeSentReply(replyTo);
        }
        if (allowLinkPreview) {
          obtainLinkPreviewOptions(true);
        }
        discardAttachedFiles(true);
        inputView.setInput("", false, true);
      }
      setIsSendingText(false);
      /*if (success) {
        inputView.setInput("", false);
      }*/
    }
  }

  private void clearSentFiles (
    boolean success,
    @Nullable ReplyInfo replyTo,
    List<InlineResult<?>> sentFiles,
    @Nullable TdApi.FormattedText sentText
  ) {
    // Only what was sent: files that came back or were attached meanwhile stay, and so does a text
    // other than the sent one
    if (isDestroyed()) {
      return;
    }
    manager.setSentMessages(null);
    if (success) {
      closeSentReply(replyTo);
      obtainLinkPreviewOptions(true);
      if (attachedFiles != null && attachedFiles.isDisplayingItems()) {
        ArrayList<InlineResult<?>> items = attachedFiles.getCurrentItems();
        ArrayList<InlineResult<?>> left = new ArrayList<>(items);
        left.removeAll(sentFiles);
        if (left.isEmpty()) {
          discardAttachedFiles(true);
        } else if (left.size() != items.size()) {
          setFilesToAttach(left, false);
        }
      }
      String text = inputView.getOutputText(false).text;
      if (sentText == null || StringUtils.equalsOrBothEmpty(sentText.text, text)) {
        inputView.setInput("", false, true);
      }
    }
    setIsSendingText(false);
  }

  private void restoreRefusedFiles (
    @Nullable Arguments openedChat,
    List<InlineResult<?>> files,
    @Nullable TdApi.FormattedText typedText
  ) {
    // Files that only their read refused, once the input was cleared for a slow reading, into the
    // chat as it was opened then, not opened again
    boolean isClosed =
      isDestroyed() ||
      getArguments() != openedChat ||
      context().navigation().getStack().indexOf(this) == -1;
    if (isClosed) {
      return;
    }
    if (!isFocused()) {
      // Their list lies above every screen of the navigation, so they come back once the chat is
      // on top again
      addOneShotFocusListener(() -> restoreRefusedFiles(openedChat, files, typedText));
      return;
    }
    RecordAudioVideoController recorder = context().getRecordAudioVideoController();
    if (recorder.isOpen()) {
      // Nor over the recorder of voice and round video messages, which leaves the chat focused
      recorder.runOnceClosed(() -> restoreRefusedFiles(openedChat, files, typedText));
      return;
    }
    ArrayList<InlineResult<?>> items = new ArrayList<>();
    if (attachedFiles != null && attachedFiles.isDisplayingItems()) {
      items.addAll(attachedFiles.getCurrentItems());
    }
    items.addAll(files);
    setFilesToAttach(items, false);
    // Under popups open over the chat, e.g. options of its message, as when files are attached
    // before them
    ViewGroup rootView = context().getRootView();
    for (int i = 0; i < rootView.getChildCount(); i++) {
      View view = rootView.getChildAt(i);
      if (view == attachedFiles) {
        break;
      }
      if (view instanceof PopupLayout) {
        context().removeFromRoot(attachedFiles);
        rootView.addView(attachedFiles, i);
        break;
      }
    }
    boolean isPlainInput = !needHideAttachedFiles();
    if (isPlainInput && !Td.isEmpty(typedText) && inputView.getText().length() == 0) {
      inputView.setInput(TD.toCharSequence(typedText), true, false);
    }
  }

  private void closeSentReply (@Nullable ReplyInfo replyTo) {
    if (replyTo != null && replyTo.equals(getCurrentReplyId())) {
      obtainReplyTo();
    }
  }

  private void executeSendMessageFunctions (List<TdApi.Function<?>> functions, List<TdApi.Message> sentMessages, final boolean isSchedule, RunnableBool onDone) {
    if (functions.isEmpty()) {
      onDone.runWithBool(false);
      return;
    }
    final int expectedCount = functions.size();
    final int[] sentFunctionsCount = new int[1];

    Client.ResultHandler handler = new Client.ResultHandler() {
      @Override
      public void onResult (TdApi.Object result) {
        boolean done = false;
        switch (result.getConstructor()) {
          case TdApi.Message.CONSTRUCTOR: {
            TdApi.Message message = (TdApi.Message) result;
            sentMessages.add(message);
            sentFunctionsCount[0] += 1;
            int sentCount = sentFunctionsCount[0];
            if (sentCount < expectedCount) {
              tdlib.listeners().subscribeToUpdates(message);
              tdlib.client().send(functions.get(sentCount), this);
            } else {
              done = true;
            }
            tdlib.messageHandler().onResult(result);
            break;
          }
          case TdApi.Messages.CONSTRUCTOR: {
            TdApi.Messages messages = (TdApi.Messages) result;
            for (TdApi.Message message: messages.messages) {
              if (message == null) continue;
              sentMessages.add(message);
            }
            sentFunctionsCount[0] += 1;
            int sentCount = sentFunctionsCount[0];
            if (sentCount < expectedCount) {
              for (TdApi.Message message: messages.messages) {
                if (message == null) continue;
                tdlib.listeners().subscribeToUpdates(message);
              }
              tdlib.client().send(functions.get(sentCount), this);
            } else {
              done = true;
            }
            tdlib.messageHandler().onResult(result);
            break;
          }
          case TdApi.Error.CONSTRUCTOR: {
            tdlib.ui().post(() -> {
              if (isFocused()) {
                showBottomHint(TD.toErrorString(result), true);
              } else {
                UI.showError(result);
              }
            });
            done = true;
            break;
          }
          default: {
            throw new UnsupportedOperationException(result.toString());
          }
        }
        if (done) {
          int sentMessagesCount = sentMessages.size();
          if (sentMessagesCount > 0) {
            for (int i = sentMessagesCount - 1; i >= 0; i--) {
              tdlib.listeners().unsubscribeFromUpdates(sentMessages.get(i));
            }
            List<TGMessage> parsedMessages = manager.parseMessages(sentMessages);
            tdlib.ui().post(() -> {
              if (isSchedule == areScheduled) {
                manager.addSentMessages(parsedMessages);
              }
              onDone.runWithBool(sentFunctionsCount[0] == expectedCount);
              if (!areScheduled && isSchedule && isFocused()) {
                // TGx101 (user's Vivo recording 2026-10-04): jumping into «Scheduled messages» while the date sheet was
                // still closing and the keyboard coming back made the screen flash; stay in the chat, like the
                // official apps — the scheduled messages button in the input shows them
                org.thunderdog.challegram.Tgx101Diag.mark("scheduled: sent, staying in the chat");
                UI.showToast(R.string.Tgx101ScheduledDone, android.widget.Toast.LENGTH_SHORT);
              }
            });
          } else {
            tdlib.ui().post(() -> onDone.runWithBool(false));
          }
        }
      }
    };
    tdlib.client().send(functions.get(0), handler);
  }

  public void sendContact (TdApi.User user, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    if (hasSendMessagePermission(RightId.SEND_BASIC_MESSAGES)) {
      pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
        ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          modifiedSendOptions,
          getInputSuggestedPostInfo(replyInfo),
          obtainSilentMode()
        );

        TdApi.InputMessageContact inputMessageContact = new TdApi.InputMessageContact(new TdApi.Contact(user.phoneNumber, user.firstName, user.lastName, null, user.id));
        tdlib.sendMessage(chat.id, topicId, replyTo, sendOptions, inputMessageContact, null);
      });
    }
  }

  public void shareMyContact (boolean allowReply) {
    shareMyContact(allowReply ? obtainReplyTo() : null);
  }

  public void shareMyContact (@Nullable ReplyInfo forceReplyTo) {
    if (hasSendMessagePermission(RightId.SEND_BASIC_MESSAGES)) {
      TdApi.User user = tdlib.myUser();
      if (user != null) {
        pickDateOrProceed(Td.newSendOptions(), (modifiedSendOptions, disableMarkdown) -> {
          TdApi.InputMessageReplyTo replyTo = forceReplyTo != null ? forceReplyTo.toInputMessageReply() : null;
          TdApi.MessageTopic topicId = getMessageTopicId(forceReplyTo);
          TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
            modifiedSendOptions,
            getInputSuggestedPostInfo(forceReplyTo),
            obtainSilentMode()
          );

          TdApi.InputMessageContact inputMessageContact = new TdApi.InputMessageContact(new TdApi.Contact(user.phoneNumber, user.firstName, user.lastName, null, user.id));
          tdlib.sendMessage(chat.id, topicId, replyTo, sendOptions, inputMessageContact, null);
        });
      }
    }
  }

  public void send (TdApi.InputMessageContent content, boolean allowReply, TdApi.MessageSendOptions initialSendOptions, RunnableData<TdApi.Message> after) {
    if (tdlib().getRestrictionText(chat, content) == null) {
      pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
        ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          modifiedSendOptions,
          getInputSuggestedPostInfo(replyInfo),
          obtainSilentMode()
        );
        tdlib.sendMessage(chat.id, topicId, replyTo, sendOptions, content, after);
      });
    }
  }

  public void sendInlineQueryResult (long inlineQueryId, String id, boolean allowReply, boolean clearInput, TdApi.MessageSendOptions initialSendOptions) {
    if (hasSendMessagePermission(RightId.SEND_OTHER_MESSAGES)) {
      pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
        ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          modifiedSendOptions,
          getInputSuggestedPostInfo(replyInfo),
          obtainSilentMode()
        );
        tdlib.sendInlineQueryResult(chat.id, topicId, replyTo, sendOptions, inlineQueryId, id);
        if (clearInput) {
          inputView.setInput("", false, true);
          inputView.getInlineSearchContext().resetInlineBotsCache();
        }
      });
    }
  }

  public void sendAudio (TdApi.Audio audio, boolean allowReply) {
    if (hasSendMessagePermission(RightId.SEND_AUDIO)) {
      pickDateOrProceed(Td.newSendOptions(), (modifiedSendOptions, disableMarkdown) -> {
        ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          modifiedSendOptions,
          getInputSuggestedPostInfo(replyInfo),
          obtainSilentMode()
        );
        tdlib.sendMessage(chat.id, topicId, replyTo, sendOptions, TD.toInputMessageContent(audio), null);
      });
    }
  }

  public void sendMusic (View view, List<MediaBottomFilesController.MusicEntry> musicFiles, boolean needGroupMedia, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    sendMusic(view, musicFiles, needGroupMedia, allowReply, null, initialSendOptions);
  }

  public void sendMusic (View view, List<MediaBottomFilesController.MusicEntry> musicFiles, boolean needGroupMedia, boolean allowReply, @Nullable TdApi.FormattedText lastFileCaption, TdApi.MessageSendOptions initialSendOptions) {
    ReplyInfo replyInfo = allowReply ? getCurrentReplyId() : null;
    List<TdApi.Function<?>> functions = getSendMusicFunctions(view, musicFiles, needGroupMedia, allowReply, lastFileCaption, initialSendOptions);
    if (functions == null) {
      return;
    }
    closeSentReply(replyInfo);
    for (TdApi.Function<?> function : functions) {
      tdlib.client().send(function, tdlib.messageHandler());
    }
  }

  private List<TdApi.Function<?>> getSendMusicFunctions (View view, List<MediaBottomFilesController.MusicEntry> musicFiles, boolean needGroupMedia, boolean allowReply, @Nullable TdApi.FormattedText lastFileCaption, TdApi.MessageSendOptions initialSendOptions) {
    if (!showSlowModeRestriction(view, initialSendOptions) && !showRestriction(view, RightId.SEND_AUDIO)) {
      TdApi.InputMessageContent[] content = new TdApi.InputMessageContent[musicFiles.size()];
      for (int i = 0; i < content.length; i++) {
        final TdApi.FormattedText caption = i == content.length - 1 ? lastFileCaption : null;
        MediaBottomFilesController.MusicEntry musicFile = musicFiles.get(i);
        content[i] = tdlib.filegen().createThumbnail(new TdApi.InputMessageAudio(new TdApi.InputAudio(TD.createInputFile(musicFile.getPath(), musicFile.getMimeType()), null, (int) (musicFile.getDuration() / 1000l), musicFile.getTitle(), musicFile.getArtist()), caption), isSecretChat());
      }
      ReplyInfo replyInfo = allowReply ? getCurrentReplyId() : null;
      TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
      TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
      TdApi.MessageSendOptions finalSendOptions = Td.newSendOptions(
        initialSendOptions,
        getInputSuggestedPostInfo(replyInfo),
        obtainSilentMode()
      );
      return TD.toFunctions(chat.id, topicId, replyTo, finalSendOptions, content, needGroupMedia);
    }
    return null;
  }

  public void forwardMessage (TdApi.Message message) { // TODO remove all related to Forward stuff to replace with ShareLayout
    if (tdlib.getRestrictionText(chat, message) == null) {
      ReplyInfo replyInfo = getCurrentReplyId();
      TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
        getInputSuggestedPostInfo(replyInfo),
        obtainSilentMode()
      );
      tdlib.forwardMessage(chat.id, topicId, message.chatId, message.id, sendOptions);
    }
  }

  // Attach

  private boolean openingMediaLayout;

  /** TGx101 (approved mockup Ж): the Saved home's paperclip opens the feed with this menu */
  public void tgx101OpenAttach () {
    openMediaView(false, false);
  }

  private void openMediaView (boolean ignorePermissionRequest, boolean noMedia) {
    if (openingMediaLayout) {
      return;
    }

    if (!ignorePermissionRequest && context().permissions().requestReadExternalStorage(Permissions.ReadType.IMAGES_AND_VIDEOS, grantType -> {
      openMediaView(true, grantType == Permissions.GrantResult.NONE);
    })) {
      return;
    }

    final MediaLayout mediaLayout;

    mediaLayout = new MediaLayout(this);
    mediaLayout.initDefault(this);
    if (noMedia) {
      mediaLayout.setNoMediaAccess();
    }

    openingMediaLayout = true;
    tgx101SetAttachOpen(true);
    mediaLayout.preload(() -> {
      if (isFocused() && !isDestroyed()) {
        mediaLayout.show();
      } else {
        tgx101SetAttachOpen(false);
      }
      openingMediaLayout = false;
    }, 300l);

    // mediaLayout.show();
  }

  /*@Override
  public void onSendPaths (String[] paths, boolean areFiles) {
    if (areFiles) {
      for (String path : paths) {
        sendFile(path, true);
      }
    } else {
      for (String path : paths) {
        sendPhotoCompressed(path, 0, true);
      }
    }
  }*/

  @Override
  public void onRequestPermissionResult (int requestCode, boolean success) {
    switch (requestCode) {
      case BaseActivity.REQUEST_FINE_LOCATION: {
        if (success) {
          // TODO
        } else {
          openMissingLocationPermissionAlert(false);
        }
        break;
      }
    }
  }

  /*@Override
  public void onActivityResultCancel (int requestCode, int resultCode) {
    switch (requestCode) {
      case Intents.ACTIVITY_RESULT_RESOLUTION: {
        // getCustomCurrentLocation(currentShareLocationDestroyKeyboard, false, false);
        break;
      }
    }
  }*/

  @Override
  public void onActivityResult (int requestCode, int resultCode, Intent data) {
    if (resultCode != Activity.RESULT_OK) {
      return;
    }
    switch (requestCode) {
      case Intents.ACTIVITY_RESULT_RESOLUTION: {
        shareCurrentLocationViaManager(currentShareLocationDestroyKeyboard);
        break;
      }
      case Intents.ACTIVITY_RESULT_IMAGE_CAPTURE:
      case Intents.ACTIVITY_RESULT_VIDEO_CAPTURE: {
        File file = Intents.takeLastOutputMedia();
        boolean isVideo = requestCode == Intents.ACTIVITY_RESULT_VIDEO_CAPTURE;
        if (showSlowModeRestriction(mediaButton, null) || showRestriction(mediaButton, isVideo ? RightId.SEND_VIDEOS : RightId.SEND_PHOTOS)) {
          return;
        }
        if (file != null) {
          if (!isSecretChat()) {
            U.addToGallery(file);
          }
          U.toGalleryFile(file, isVideo, galleryFile -> {
            if (isDestroyed()) {
              ImageStrictCache.instance().forget(galleryFile);
              return;
            }
            if (galleryFile == null) {
              UI.showToast(requestCode == Intents.ACTIVITY_RESULT_VIDEO_CAPTURE ? R.string.TakeVideoError : R.string.TakePhotoError, Toast.LENGTH_SHORT);
              return;
            }
            MediaStack stack = new MediaStack(context, tdlib);
            stack.set(new MediaItem(context, tdlib, galleryFile));
            MediaViewController controller = new MediaViewController(context, tdlib);
            AtomicBoolean hideMedia = new AtomicBoolean(false);
            controller.setArguments(
              MediaViewController.Args.fromGallery(this, null, null,
                new MediaSpoilerSendDelegate() {
                  @Override
                  public boolean sendSelectedItems (View view, ArrayList<ImageFile> images, TdApi.MessageSendOptions options, boolean disableMarkdown, boolean asFiles, boolean showCaptionAboveMedia, boolean hasSpoiler) {
                    if (showSendAsFileRestriction(view, galleryFile, asFiles)) {
                      return false;
                    }
                    sendPhotosAndVideosCompressed(new ImageGalleryFile[] {galleryFile}, false, options, disableMarkdown, asFiles, showCaptionAboveMedia, hasSpoiler);
                    return true;
                  }
                },
                stack, areScheduledOnly()
              ).setReceiverChatId(getChatId())
               .setFlag(MediaViewController.Args.FLAG_DELETE_FILE_ON_EXIT, isSecretChat() || !Settings.instance().getNewSetting(Settings.SETTING_FLAG_CAMERA_KEEP_DISCARDED_MEDIA)));
            controller.open();
          });
        }

        break;
      }
      case Intents.ACTIVITY_RESULT_GALLERY:
      case Intents.ACTIVITY_RESULT_GALLERY_FILE: {
        final Uri path = data != null ? data.getData() : null;
        if (path == null) break;
        String imagePath = U.resolveSharedFilePath(path);
        if (imagePath == null) {
          break;
        }

        if (inPreviewMode) {
          if (previewMode == PREVIEW_MODE_WALLPAPER) {
            tdlib.settings().setWallpaper(new TGBackground(tdlib, imagePath), true, Theme.getWallpaperIdentifier());
            return;
          }
          return;
        }

        if (imagePath != null && imagePath.endsWith(".webp") && tdlib.getRestrictionStatus(chat, RightId.SEND_OTHER_MESSAGES) == null) {
          sendSticker(imagePath, true, Td.newSendOptions());
        } else if (requestCode == Intents.ACTIVITY_RESULT_GALLERY_FILE) {
          sendFiles(mediaButton, Collections.singletonList(imagePath), false, true, Td.newSendOptions());
        } else {
          sendPhotoCompressed(imagePath, null, true);
        }

        break;
      }
      case Intents.ACTIVITY_RESULT_AUDIO: {
        final Uri path = data.getData();
        if (path == null) break;
        if (showSlowModeRestriction(mediaButton, null) || showRestriction(mediaButton, RightId.SEND_AUDIO)) {
          return;
        }
        final String audioPath = U.resolveSharedFilePath(path);
        if (audioPath != null) {
          final long chatId = chat.id;
          final boolean disableNotification = obtainSilentMode();
          ReplyInfo replyInfo = obtainReplyTo();
          TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
          TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
          TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
            getInputSuggestedPostInfo(replyInfo),
            disableNotification
          );
          Background.instance().post(() -> {
            AudioFile file;

            file = new AudioFile(audioPath);
            file.loadId3Tags();

            TdApi.InputMessageAudio inputMessageAudio = new TdApi.InputMessageAudio(new TdApi.InputAudio(TD.createInputFile(audioPath), null, file.getDuration(), file.getTitle(), file.getPerformer()), null);

            tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, inputMessageAudio);
          });
        }
        break;
      }
    }
  }

  public void sendFiles (View view, final List<String> paths, boolean needGroupMedia, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    sendFiles(view, paths, null, needGroupMedia, allowReply, initialSendOptions);
  }

  // Like the official app: text already typed in the message field becomes the caption
  // of media or files attached through the attach menu, and the field is cleared.
  private @Nullable TdApi.FormattedText takeInputAsCaption () {
    if (inputView == null || isEditingMessage() || sendButton.inInlineMode() || inputView.isEmpty()) {
      return null;
    }
    TdApi.FormattedText text = inputView.getOutputText(false);
    if (Td.isEmpty(text)) {
      return null;
    }
    inputView.setInput("", false, true);
    return text;
  }

  public void sendFiles (
    View view,
    final List<String> paths,
    @Nullable List<MediaBottomFilesController.MusicEntry> musicFiles,
    boolean needGroupMedia,
    boolean allowReply,
    TdApi.MessageSendOptions initialSendOptions
  ) {
    final boolean hasMusic = musicFiles != null && !musicFiles.isEmpty();
    final List<TdApi.Function<?>> musicFunctions = !hasMusic ? null :
      getSendMusicFunctions(view, musicFiles, needGroupMedia, false, null, initialSendOptions);
    if ((hasMusic && musicFunctions == null) || showSlowModeRestriction(view, initialSendOptions)) {
      return;
    }
    final ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
    sendFiles(
      view, paths, null, needGroupMedia, replyInfo, takeInputAsCaption(), initialSendOptions, musicFunctions, // TGx101: the typed text is the caption
      functions -> {
        if (functions == null) {
          return;
        }
        for (TdApi.Function<?> function : functions) {
          tdlib.client().send(function, tdlib.messageHandler());
        }
      }
    );
  }

  private void sendFiles (
    View view,
    final List<String> paths,
    @Nullable List<String> fileNames,
    boolean needGroupMedia,
    @Nullable ReplyInfo replyInfo,
    @Nullable TdApi.FormattedText lastFileCaption,
    TdApi.MessageSendOptions initialSendOptions,
    @Nullable List<TdApi.Function<?>> musicFunctions,
    RunnableData<List<TdApi.Function<?>>> onReadyToSend
  ) {
    if (showSlowModeRestriction(view, initialSendOptions)) {
      onReadyToSend.runWithData(null);
      return;
    }

    final long chatId = chat.id;
    final boolean isSecretChat = isSecretChat();
    TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
    TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
    final TdApi.MessageSendOptions finalSendOptions = Td.newSendOptions(
      initialSendOptions,
      getInputSuggestedPostInfo(replyInfo),
      obtainSilentMode()
    );
    boolean allowAudio = tdlib.getRestrictionStatus(chat, RightId.SEND_AUDIO) == null;
    boolean allowDocs = tdlib.getRestrictionStatus(chat, RightId.SEND_DOCS) == null;
    boolean allowVideos = tdlib.getRestrictionStatus(chat, RightId.SEND_VIDEOS) == null;
    boolean allowGifs = tdlib.getRestrictionStatus(chat, RightId.SEND_OTHER_MESSAGES) == null;
    boolean isSingleMessageOnly = isSingleMessageOnly(initialSendOptions);
    boolean needsReading = filesBeingRead > 0 || TD.needsReading(paths, fileNames);
    Runnable createFunctions = () -> {
      List<TdApi.InputMessageContent> content = new ArrayList<>();
      for (int a = 0; a < paths.size(); a++) {
        final String path = paths.get(a);
        final boolean isLast = a == paths.size() - 1;
        final TdApi.FormattedText caption = isLast ? lastFileCaption : null;
        final boolean showCaptionAboveMedia = false; // FIXME: showCaptionAboveMedia
        final String fileName = fileNames != null ? fileNames.get(a) : null;
        TD.FileInfo info = new TD.FileInfo();
        TdApi.InputFile inputFile = needsReading ?
          TD.createInputFile(path, null, info) :
          TD.createDocumentFile(path, fileName, info);
        TdApi.InputMessageContent inputMessageContent = TD.toInputMessageContent(
          path,
          inputFile,
          info,
          caption,
          allowAudio,
          allowGifs,
          allowVideos,
          allowDocs,
          showCaptionAboveMedia,
          false
        );
        if (inputMessageContent == null) {
          // Only reading tells some files apart, e.g. a video without a length goes as a document
          boolean isVideo = info.mimeType != null && info.mimeType.startsWith("video/");
          @RightId int rightId = isVideo && !allowVideos ? RightId.SEND_VIDEOS : RightId.SEND_DOCS;
          runOnUiThreadOptional(() -> {
            if (getChatId() == chatId && isFocused()) {
              showRestriction(sendButton, rightId);
            }
            onReadyToSend.runWithData(null);
          });
          return;
        }
        content.add(inputMessageContent);
      }
      for (int i = 0; i < content.size(); i++) {
        TdApi.InputMessageContent inputMessageContent = content.get(i);
        content.set(i, tdlib.filegen().createThumbnail(inputMessageContent, isSecretChat));
      }

      TdApi.InputMessageContent[] contents = content.toArray(new TdApi.InputMessageContent[0]);
      List<TdApi.Function<?>> functions = new ArrayList<>(
        TD.toFunctions(chatId, topicId, replyTo, finalSendOptions, contents, needGroupMedia)
      );
      if (musicFunctions != null) {
        functions.addAll(musicFunctions);
      }
      UI.post(() -> {
        if (isSingleMessageOnly && functions.size() > 1) {
          if (getChatId() == chatId && isFocused()) {
            showRestriction(sendButton, Lang.getString(R.string.SlowModeSingleMessage));
          }
          onReadyToSend.runWithData(null);
        } else {
          onReadyToSend.runWithData(functions);
        }
      });
    };
    if (needsReading) {
      readFiles(createFunctions);
    } else {
      createFunctions.run();
    }
  }

  // Sends of files read on the thread of media start going to TDLib by UI.post after their reads,
  // in the order they were queued, though a send of several messages from the input sends each
  // after the result of the one before, so a later send may come between them; sends of
  // sendFiles, e.g. of files and music of the input or of files of the attach menu, queue behind
  // them too, other sends don't, e.g. text, stickers, voice or music sent alone from the attach
  // menu
  private int filesBeingRead;

  private void readFiles (Runnable read) {
    filesBeingRead++;
    Media.instance().post(() -> {
      read.run();
      UI.post(() -> filesBeingRead--);
    });
  }

  public void sendPhotoCompressed (final String path, final @Nullable TdApi.MessageSelfDestructType selfDestructType, final boolean allowReply) {
    if (showSlowModeRestriction(mediaButton, null) || showRestriction(mediaButton, RightId.SEND_PHOTOS)) {
      return;
    }
    if (StringUtils.isEmpty(path)) {
      return;
    }
    if (path != null) {
      final long chatId = chat.id;
      ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
      TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
      TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
        getInputSuggestedPostInfo(replyInfo),
        obtainSilentMode()
      );
      final boolean isSecret = isSecretChat();

      readFiles(() -> {
        BitmapFactory.Options opts = ImageReader.getImageSize(path);
        int orientation = U.getExifOrientation(path);
        int resolutionLimit = PhotoGenerationInfo.outgoingPhotoResolutionLimit();
        int sizeLimit = resolutionLimit != 0 ? resolutionLimit : PhotoGenerationInfo.SIZE_LIMIT;
        int inSampleSize = ImageReader.calculateInSampleSize(opts, sizeLimit, sizeLimit);
        int sampledWidth = opts.outWidth / inSampleSize;
        int sampledHeight = opts.outHeight / inSampleSize;
        int width, height;
        if (U.isExifRotated(orientation)) {
          width = sampledHeight;
          height = sampledWidth;
        } else {
          width = sampledWidth;
          height = sampledHeight;
        }
        TdApi.InputFileGenerated inputFile = PhotoGenerationInfo.newFile(path, U.getRotationForExifOrientation(orientation), resolutionLimit);
        TdApi.InputMessagePhoto photo = tdlib.filegen().createThumbnail(new TdApi.InputMessagePhoto(new TdApi.InputPhoto(inputFile, null, null, null, width, height), null, false, selfDestructType, false), isSecret);
        UI.post(() -> tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, photo));
      });
    }
  }

  private boolean tgx101MediaConfirmed;

  private static String tgx101Capital (String s) {
    return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(java.util.Locale.getDefault()) + s.substring(1);
  }

  public boolean sendPhotosAndVideosCompressed (final ImageGalleryFile[] files, final boolean needGroupMedia, final TdApi.MessageSendOptions modifiedSendOptions, boolean disableMarkdown, boolean asFiles, boolean showCaptionAboveMedia, boolean hasSpoiler) {
    if (files == null || files.length == 0) {
      return false;
    }
    if (!tgx101MediaConfirmed) {
      // TGx101 «Подтверждение» (user 2026-11-13): how many photos and videos, asked first when switched on
      int videos = 0;
      for (ImageGalleryFile f : files) if (f.isVideo()) videos++;
      int photos = files.length - videos;
      String detail = photos > 0 && videos > 0 ? Lang.getString(R.string.Tgx101ConfirmPhotos, photos) + " · " + Lang.getString(R.string.Tgx101ConfirmVideos, videos)
        : videos > 0 ? tgx101Capital(Lang.getString(R.string.Tgx101ConfirmVideos, videos)) : Lang.getString(R.string.Tgx101ConfirmPhotos, photos);
      if (Tgx101SendConfirmSheet.ask(this, org.thunderdog.challegram.unsorted.Settings.CONFIRM_MEDIA, getChatId(), null, null, detail, () -> {
        tgx101MediaConfirmed = true;
        try {
          sendPhotosAndVideosCompressed(files, needGroupMedia, modifiedSendOptions, disableMarkdown, asFiles, showCaptionAboveMedia, hasSpoiler);
        } finally {
          tgx101MediaConfirmed = false;
        }
      }, null)) {
        return true;
      }
    }

    boolean hasCaption = false;
    for (ImageGalleryFile file : files) {
      if (file.hasCaption()) {
        hasCaption = true;
        break;
      }
    }
    if (!hasCaption) {
      TdApi.FormattedText caption = takeInputAsCaption();
      if (caption != null) {
        files[0].setCaption(caption);
      }
    }

    // TODO check RightId.SEND_PHOTOS / RightId.SEND_VIDEOS

    final long chatId = chat.id;
    ReplyInfo replyInfo = obtainReplyTo();
    TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
    TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
    TdApi.MessageSendOptions finalSendOptions = Td.newSendOptions(
      modifiedSendOptions,
      getInputSuggestedPostInfo(replyInfo),
      obtainSilentMode()
    );

    final boolean isSecretChat = isSecretChat();
    // TGx101: SD / HD chosen in the send menu is reset right after send() returns — read it now, not on the media thread
    final int photoResolutionLimit = PhotoGenerationInfo.outgoingPhotoResolutionLimit();

    readFiles(() -> {
      final TdApi.InputMessageContent[] inputContent = new TdApi.InputMessageContent[files.length];
      int i = 0;
      for (ImageGalleryFile file : files) {
        if (file.getSelfDestructType() != null && asFiles)
          throw new IllegalArgumentException();
        TdApi.InputMessageContent content;
        if (file.isVideo()) {
          boolean sendAsAnimation = file.shouldMuteVideo();
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            MediaMetadataRetriever retriever = null;
            try {
              retriever = U.openRetriever(file.getFilePath());
              if (!sendAsAnimation) {
                String hasAudioStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO);
                if (StringUtils.isEmpty(hasAudioStr) || !StringUtils.equalsOrBothEmpty(hasAudioStr.toLowerCase(Locale.ROOT), "yes")) {
                  sendAsAnimation = true;
                }
              }
              String rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
              if (StringUtils.isNumeric(rotation)) {
                file.setRotation(StringUtils.parseInt(rotation));
              }
            } catch (Throwable ignored) {
              // Doing nothing
            }
            U.closeRetriever(retriever);
          }

          int[] size = new int[2];
          file.getOutputSize(size);

          final int width = size[0];
          final int height = size[1];

          final TD.FileInfo fileInfo = new TD.FileInfo();
          boolean forceVideo = Config.USE_VIDEO_COMPRESSION && !(asFiles && VideoGenerationInfo.isEmpty(file));
          final TdApi.InputFile inputVideo = forceVideo ? VideoGenerationInfo.newFile(file.getFilePath(), file, asFiles) : TD.createInputFile(file.getFilePath(), null, fileInfo);
          TdApi.FormattedText caption = file.getCaption(true, !disableMarkdown);
          if (asFiles && !forceVideo) {
            content = tdlib.filegen().createThumbnail(TD.toInputMessageContent(file.getFilePath(), inputVideo, fileInfo, caption, showCaptionAboveMedia, hasSpoiler), isSecretChat);
          } else if (sendAsAnimation && file.getSelfDestructType() == null && (files.length == 1 || !needGroupMedia)) {
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessageAnimation(new TdApi.InputAnimation(inputVideo, null, null, file.getVideoDuration(true), width, height), caption, showCaptionAboveMedia, hasSpoiler), isSecretChat);
          } else {
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessageVideo(new TdApi.InputVideo(inputVideo, null, null, 0, null, file.getVideoDuration(true), width, height, U.canStreamVideo(inputVideo)), caption, showCaptionAboveMedia, file.getSelfDestructType(), hasSpoiler), isSecretChat);
          }
        } else {
          int[] size = new int[2];
          int resolutionLimit = photoResolutionLimit;
          file.getOutputSize(size, resolutionLimit != 0 ? resolutionLimit : PhotoGenerationInfo.SIZE_LIMIT);

          final int width = size[0];
          final int height = size[1];

          final TdApi.InputFile inputFile;
          if (asFiles && PhotoGenerationInfo.isEmpty(file)) {
            inputFile = TD.createInputFile(file.getFilePath());
          } else {
            inputFile = PhotoGenerationInfo.newFile(file, resolutionLimit);
          }

          TdApi.FormattedText caption = file.getCaption(true, !disableMarkdown);

          if (asFiles) {
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessageDocument(new TdApi.InputDocument(inputFile, null, false), caption), isSecretChat);
          } else {
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessagePhoto(new TdApi.InputPhoto(inputFile, null, null, null, width, height), caption, showCaptionAboveMedia, file.getSelfDestructType(), hasSpoiler), isSecretChat);
          }
        }
        inputContent[i] = content;
        i++;
      }
      List<TdApi.Function<?>> functions = TD.toFunctions(chatId, topicId, replyTo, finalSendOptions, inputContent, needGroupMedia);
      UI.post(() -> {
        for (TdApi.Function<?> function : functions) {
          tdlib.client().send(function, tdlib.messageHandler());
        }
      });
    });

    return true;
  }

  /*private void uploadFile (boolean isSecretChat, TdApi.InputMessageContent content) {
    if (true) {
      // FIXME TDLib uploadFile
      return;
    }
    TdApi.FileType fileType;
    TdApi.InputFile inputFile;
    switch (content.getConstructor()) {
      case TdApi.InputMessagePhoto.CONSTRUCTOR:
        fileType = new TdApi.FileTypePhoto();
        inputFile = isSecretChat ? null : ((TdApi.InputMessagePhoto) content).photo;
        break;
      case TdApi.InputMessageAnimation.CONSTRUCTOR:
        fileType = new TdApi.FileTypeAnimation();
        inputFile = isSecretChat ? null : ((TdApi.InputMessageAnimation) content).animation;
        break;
      case TdApi.InputMessageVideo.CONSTRUCTOR:
        fileType = new TdApi.FileTypeVideo();
        inputFile = isSecretChat ? null : ((TdApi.InputMessageVideo) content).video;
        break;
      default:
        return;
    }
    if (isSecretChat) {
      fileType = new TdApi.FileTypeSecret();
    }
    tdlib.client().send(new TdApi.UploadFile(inputFile, fileType, 2), tdlib.silentHandler());
  }*/

  // Typing utils

  private boolean broadcastingSomeAction;
  private CancellableRunnable broadcastActor;

  private void checkBroadcastingSomeAction () {
    boolean needBroadcast = broadcastingAction != 0 && context.getActivityState() == UI.State.RESUMED && !isDestroyed();
    if (this.broadcastingSomeAction != needBroadcast) {
      if (needBroadcast) {
        broadcastActor = new CancellableRunnable() {
          @Override
          public void act () {
            if (broadcastActor == this && broadcastingAction != 0) {
              setChatAction(broadcastingAction, true, false);
              tdlib.ui().postDelayed(this, 4500l);
            }
          }
        };
        tdlib.ui().postDelayed(broadcastActor, 4500l);
      } else {
        broadcastActor.cancel();
        broadcastActor = null;
      }
      this.broadcastingSomeAction = needBroadcast;
    }
  }

  private int broadcastingAction;

  @SuppressWarnings("WrongConstant")
  public void setBroadcastAction (@TdApi.ChatAction.Constructors int action) {
    if (action == TdApi.ChatActionCancel.CONSTRUCTOR) {
      action = 0;
    }
    boolean hadAction = this.broadcastingAction != 0;
    boolean hasAction = action != 0;
    if (hadAction != hasAction) {
      if (hasAction) {
        setChatAction(action, true, true);
      } else {
        setChatAction(broadcastingAction, false, false);
      }
      this.broadcastingAction = action;
      checkBroadcastingSomeAction();
    } else if (this.broadcastingAction != action) {
      if (actions != null) {
        actions.delete(broadcastingAction);
      }
      setChatAction(action, true, true);
      this.broadcastingAction = action;
    }
  }

  private SparseIntArray actions;
  private boolean lastActionCancelled;

  public void setChatAction (@TdApi.ChatAction.Constructors int action, boolean set, boolean force) {
    if (chat == null) {
      return;
    }
    if (actions == null) {
      actions = new SparseIntArray(5);
    }
    Tdlib.ResultHandler<TdApi.Ok> handler = (ok, error) -> {
      if (error != null && (error.code != 400 || !"Have no rights to send a message".equals(error.message))) {
        tdlib.okHandler().onResult(error);
      }
    };
    TdApi.MessageTopic topicId;
    if (isEditingMessage()) {
      topicId = editContext.getExistingMessage().topicId;
    } else {
      topicId = getMessageTopicId(reply);
      TdApi.MessageTopic replyTopicId = reply != null && reply.message.message.chatId == chat.id ?
        reply.message.message.topicId :
        null;
      if (topicId == null && replyTopicId != null) {
        switch (replyTopicId.getConstructor()) {
          case TdApi.MessageTopicForum.CONSTRUCTOR:
          case TdApi.MessageTopicDirectMessages.CONSTRUCTOR:
            topicId = replyTopicId;
            break;
          // Other apps show typing of a thread only in the view of that thread
          case TdApi.MessageTopicThread.CONSTRUCTOR:
          case TdApi.MessageTopicSavedMessages.CONSTRUCTOR:
            break;
          default:
            Td.assertMessageTopic_98b4a9a3();
            throw Td.unsupported(replyTopicId);
        }
      }
    }
    if (set) {
      int time = (int) (SystemClock.uptimeMillis() / 1000L);
      if (time - actions.get(action) >= 4 || force || lastActionCancelled) {
        actions.put(action, time);
        tdlib.send(new TdApi.SendChatAction(chat.id, topicId, null, Td.constructChatAction(action)), handler);
        lastActionCancelled = false;
      }
    } else {
      if (actions.get(action, 0) != 0) {
        actions.delete(action);
        tdlib.send(new TdApi.SendChatAction(chat.id, topicId, null, new TdApi.ChatActionCancel()), handler);
        lastActionCancelled = true;
      }
    }
  }

  public void setTyping (boolean isTyping) {
    if (chat != null) {
      setChatAction(TdApi.ChatActionTyping.CONSTRUCTOR, isTyping, false);
    }
  }

  @Override
  public void onSectionInteracted (EmojiLayout layout, int emojiType, boolean interactionFinished) {
    notifyChoosingEmoji(emojiType, !interactionFinished);
  }

  public void notifyChoosingEmoji (int emojiType, boolean isChoosingEmoji) {
    if (chat != null) {
      @TdApi.ChatAction.Constructors int action;
      switch (emojiType) {
        case EmojiMediaType.STICKER:
          action = TdApi.ChatActionChoosingSticker.CONSTRUCTOR;
          if (suggestionYDiff > Screen.dp(50) || stickerPreviewIsVisible) {
            hideEmojiSuggestionsTemporarily();
          } else if (suggestionYDiff <= 0) {
            showEmojiSuggestionsIfTemporarilyHidden();
          }
          break;
        case EmojiMediaType.EMOJI:
          if (suggestionXDiff > Screen.dp(50)) {
            hideStickersSuggestionsTemporarily();
          } else if (suggestionXDiff <= 0) {
            showStickersSuggestionsIfTemporarilyHidden();
          }
          return;
        case EmojiMediaType.GIF:
        default:
          return;
      }
      setChatAction(action, isChoosingEmoji, false);
    }
  }

  // Audio utils

  @Override
  public MediaStack collectMedias (long fromMessageId, boolean isSponsored, @Nullable TdApi.SearchMessagesFilter filter) {
    if (!needTabs() || pagerScrollPosition == MediaTabsAdapter.POSITION_MESSAGES) {
      return manager.collectMedias(fromMessageId, isSponsored, filter);
    } else {
      SharedBaseController<?> c = pagerContentAdapter != null ? pagerContentAdapter.cachedItems.get(pagerScrollPosition) : null;
      if (c != null) {
        return c.collectMedias(fromMessageId, isSponsored, filter);
      }
    }
    return null;
  }

  @Override
  public void modifyMediaArguments (Object cause, MediaViewController.Args args) {
    if (!needTabs() || pagerScrollPosition == MediaTabsAdapter.POSITION_MESSAGES) {
      args.delegate = this;
    } else {
      SharedBaseController<?> c = pagerContentAdapter != null ? pagerContentAdapter.cachedItems.get(pagerScrollPosition) : null;
      if (c instanceof MediaCollectorDelegate) {
        ((MediaCollectorDelegate) c).modifyMediaArguments(cause, args);
      }
    }
  }

  @Override
  public MediaViewThumbLocation getTargetLocation (int indexInStack, MediaItem item) {
    if (!needTabs() || pagerScrollPosition == MediaTabsAdapter.POSITION_MESSAGES) {
      int i = manager.getAdapter().findMessageByMediaItem(item);
      if (i != -1) {
        View view = manager.getLayoutManager().findViewByPosition(i);
        if (view != null) {
          RecyclerView.ViewHolder holder = messagesView.getChildViewHolder(view);
          if (holder instanceof MessagesHolder && ((MessagesHolder.isMessageType(holder.getItemViewType())))) {
            TGMessage msg = manager.getAdapter().getMessage(i);
            // FIXME state with FOLLOW
            int offset = (int) messagesView.getTranslationY();
            // TGx101 (user 2026-10-12: «медиа близко к полю ввода — сворачивание налазит на поле и выглядит рвано»): with the
            // floating field the list runs on under it — the photo must land clipped at the field's top edge, not over it
            int hiddenBottom = tgx101FloatingInput() ? messagesView.getPaddingBottom() : 0;
            // TGx101 (user video 2026-10-14 13:42): with the keyboard up the field rides on its own translation and the
            // list padding doesn't cover it — the photo flew out over the field; clip at the field's drawn top on screen
            if (tgx101FloatingInput()) {
              int fieldTop = tgx101FieldTopInWindow();
              if (fieldTop > 0) {
                int[] listLoc = new int[2];
                messagesView.getLocationInWindow(listLoc);
                int visibleTop = fieldTop + Math.round(tgx101TopReveal - Math.max(0f, getReplyOffset()));
                hiddenBottom = Math.max(hiddenBottom, listLoc[1] + messagesView.getHeight() - visibleTop);
              }
            }
            return msg.getMediaThumbLocation(item.getSourceMessageId(), view, view.getTop() - getTopOffset(), messagesView.getBottom() - hiddenBottom - view.getBottom(), view.getTop() + (tgx101Veil ? 0 : HeaderView.getSize(true)) + offset); // TGx101: the veil mode's list starts at the screen's top
          }
        }
      }
    } else {
      SharedBaseController<?> c = pagerContentAdapter != null ? pagerContentAdapter.cachedItems.get(pagerScrollPosition) : null;
      if (c instanceof MediaViewDelegate) {
        return ((MediaViewDelegate) c).getTargetLocation(indexInStack, item);
      }
    }
    return null;
  }

  private long tgx101ViewerStartMessageId;
  private final Runnable tgx101ViewerClosed = () -> tgx101ViewerStartMessageId = 0;

  @Override
  public void tgx101OnMediaFocused (int index, MediaItem item) {
    if (!needTabs() || pagerScrollPosition == MediaTabsAdapter.POSITION_MESSAGES) {
      int i = manager.getAdapter().findMessageByMediaItem(item);
      tgx101ViewerFarEnd = i == -1 && item != null && item.getSourceChatId() == getChatId() ? item : null;
      if (i != -1) {
        manager.tgx101KeepMessageInView(i);
        TGMessage msg = manager.getAdapter().getMessage(i);
        if (msg != null && tgx101ViewerStartMessageId != 0) {
          manager.tgx101SetViewerReturn(getChatId(), tgx101ViewerStartMessageId, msg.getSmallestId());
        }
      }
    } else {
      SharedBaseController<?> c = pagerContentAdapter != null ? pagerContentAdapter.cachedItems.get(pagerScrollPosition) : null;
      if (c instanceof MediaViewDelegate) {
        ((MediaViewDelegate) c).tgx101OnMediaFocused(index, item);
      }
    }
  }

  @Override
  public void setMediaItemVisible (int index, MediaItem item, boolean isVisible) {
    if (!needTabs() || pagerScrollPosition == MediaTabsAdapter.POSITION_MESSAGES) {
      int i = manager.getAdapter().findMessageByMediaItem(item);
      if (i != -1) {
        TGMessage msg = manager.getAdapter().getMessage(i);
        // the viewer opened on this photo (a hidden thumb with no session yet) — or closed (shown again, no new one hidden)
        UI.cancel(tgx101ViewerClosed);
        if (!isVisible && tgx101ViewerStartMessageId == 0) {
          tgx101ViewerStartMessageId = msg.getSmallestId();
          tgx101ViewerFarEnd = null;
        } else if (isVisible) {
          UI.post(tgx101ViewerClosed, 600);
        }
        msg.setMediaVisible(item, isVisible);
        tgx101MediaHiddenIn = isVisible ? null : msg;
      } else if (isVisible && tgx101MediaHiddenIn != null) {
        // TGx101 (user 2026-11-16 15:47 video: a photo drawn on in the viewer and sent — the original stayed an empty
        // plate): the send jumped the chat to the newest message and the original left the list, so the viewer's «show it
        // again» found nothing. The message the photo was hidden in is shown again all the same
        org.thunderdog.challegram.Tgx101Diag.mark("media viewer: the hidden photo's message left the list — shown again (" + tgx101MediaHiddenIn.getChatId() + "/" + tgx101MediaHiddenIn.getSmallestId() + ")");
        tgx101MediaHiddenIn.setMediaVisible(item, true);
        tgx101MediaHiddenIn = null;
      }
      if (isVisible && tgx101ViewerFarEnd != null) { // the viewer closes, paged to a photo the chat hasn't loaded
        MediaItem end = tgx101ViewerFarEnd;
        tgx101ViewerFarEnd = null;
        tgx101JumpToViewerEnd(end);
      }
    } else if (isVisible && tgx101MediaHiddenIn != null) {
      tgx101MediaHiddenIn.setMediaVisible(item, true);
      tgx101MediaHiddenIn = null;
    }
  }

  private @Nullable TGMessage tgx101MediaHiddenIn;
  private @Nullable MediaItem tgx101ViewerFarEnd; // the viewer stands on a photo whose message isn't loaded

  /**
   * TGx101 (user 2026-12-05 23:31 «пролистываю медиа влево или вправо, выхожу — должно возвращать к этому сообщению…
   * стрелочка первым делом — туда, откуда я начал»): the viewer was closed on a photo whose message isn't in the part of
   * the chat that is loaded (in groups the media lie far apart, in channels close) — the chat behind couldn't follow and
   * stayed where it began. It goes to that message now, and the arrow's first press brings back the one it began on
   */
  private void tgx101JumpToViewerEnd (MediaItem item) {
    long start = tgx101ViewerStartMessageId;
    long end = item != null ? item.getSourceMessageId() : 0;
    if (item == null || item.getSourceChatId() != getChatId() || end == 0 || start == 0 || end == start || isDestroyed()) return;
    UI.cancel(tgx101ViewerClosed);
    tgx101ViewerStartMessageId = 0;
    org.thunderdog.challegram.Tgx101Diag.mark("viewer: closed on message " + (end >> 20) + ", not loaded — the chat goes there, the arrow returns to " + (start >> 20) + " first");
    highlightMessage(new MessageId(getChatId(), end), new long[] {start});
  }

  // Updates (new)

  @Override
  public void onChatBackgroundChanged (long chatId, @Nullable TdApi.ChatBackground background) {
    runOnUiThreadOptional(() -> {
      if (chat != null && chat.id == chatId && wallpaperView != null) {
        wallpaperView.tgx101SetChatBackground(background); // TGx101
      }
      if (tgx101ThemeSheet != null) tgx101ThemeSheet.onChatChanged();
    });
  }

  @Override
  public void onChatThemeChanged (long chatId, TdApi.ChatTheme theme) {
    runOnUiThreadOptional(() -> {
      if (chat != null && chat.id == chatId && wallpaperView != null) {
        wallpaperView.tgx101SetChatTheme(theme); // TGx101: the chat theme's wallpaper, on sight
      }
      if (tgx101ThemeSheet != null) tgx101ThemeSheet.onChatChanged();
    });
  }

  public void subscribeToUpdates (long chatId) {
    tdlib.listeners().subscribeToChatUpdates(chatId, this);
    if (wallpaperView != null && chat != null && chat.id == chatId) {
      wallpaperView.tgx101SetChatLook(chat.background, chat.theme); // TGx101: the chat's own wallpaper or theme
    }
    tdlib.singleUnreadReactionsManager().subscribeToUnreadSingleReactionUpdates(chatId, this);
    if (chatId != getHeaderChatId()) {
      tdlib.listeners().subscribeToChatUpdates(getHeaderChatId(), this);
    }
    tdlib.listeners().subscribeToSettingsUpdates(this);
    if (messageThread != null) {
      messageThread.addListener(this);
    }
    if (getChatId() == chatId) {
      switch (chat.type.getConstructor()) {
        case TdApi.ChatTypePrivate.CONSTRUCTOR: {
          tdlib.cache().subscribeToUserUpdates(TD.getUserId(chat), this);
          break;
        }
        case TdApi.ChatTypeSecret.CONSTRUCTOR: {
          tdlib.cache().subscribeToUserUpdates(TD.getUserId(chat), this);
          tdlib.cache().subscribeToSecretChatUpdates(TD.getSecretChatId(chat), this);
          // tdlib.listeners().subscribeToChatUpdates(TD.userIdToChatId(TD.getUserId(chat)), privateChatListener);
          break;
        }
        case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
          tdlib.cache().subscribeToSupergroupUpdates(((TdApi.ChatTypeSupergroup) chat.type).supergroupId, this);
          break;
        }
        case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
          tdlib.cache().subscribeToGroupUpdates(((TdApi.ChatTypeBasicGroup) chat.type).basicGroupId, this);
          break;
        }
      }
    }
  }

  public void unsubscribeFromUpdates (long chatId) {
    tdlib.listeners().unsubscribeFromChatUpdates(chatId, this);
    tdlib.singleUnreadReactionsManager().unsubscribeFromUnreadSingleReactionUpdates(chatId, this);
    if (chatId != getHeaderChatId()) {
      tdlib.listeners().unsubscribeFromChatUpdates(getHeaderChatId(), this);
    }
    tdlib.listeners().unsubscribeFromSettingsUpdates(this);
    // tdlib.status().unsubscribeFromChatUpdates(chatId, this);
    if (messageThread != null) {
      messageThread.removeListener(this);
    }
    if (getChatId() == chatId) {
      switch (chat.type.getConstructor()) {
        case TdApi.ChatTypePrivate.CONSTRUCTOR: {
          tdlib.cache().unsubscribeFromUserUpdates(TD.getUserId(chat), this);
          break;
        }
        case TdApi.ChatTypeSecret.CONSTRUCTOR: {
          tdlib.cache().unsubscribeFromUserUpdates(TD.getUserId(chat), this);
          tdlib.cache().unsubscribeFromSecretChatUpdates(TD.getSecretChatId(chat), this);
          // tdlib.listeners().unsubscribeFromChatUpdates(TD.userIdToChatId(TD.getUserId(chat)), privateChatListener);
          break;
        }
        case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
          tdlib.cache().unsubscribeFromSupergroupUpdates(((TdApi.ChatTypeSupergroup) chat.type).supergroupId, this);
          break;
        }
        case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
          tdlib.cache().unsubscribeFromGroupUpdates(((TdApi.ChatTypeBasicGroup) chat.type).basicGroupId, this);
          break;
        }
      }
    }
  }

  @Override
  public void onJoinRequestsDismissed (long chatId) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId && chat != null) {
        checkJoinRequests(chat.pendingJoinRequests);
      }
    });
  }

  @Override
  public void onJoinRequestsRestore (long chatId) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId && chat != null) {
        checkJoinRequests(chat.pendingJoinRequests);
      }
    });
  }

  @Override
  public void onChatVideoChatChanged (long chatId, TdApi.VideoChat videoChat) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId && tgx101VoiceBar != null && messageThread == null && !inPreviewMode && !isInForceTouchMode()) {
        tgx101VoiceBar.setVideoChat(chatId, videoChat);
      }
    });
  }

  @Override
  public void onChatPendingJoinRequestsChanged (long chatId, TdApi.ChatJoinRequestsInfo pendingJoinRequests) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        checkJoinRequests(pendingJoinRequests);
      }
    });
  }

  @Override
  public void onChatActionBarChanged (long chatId, TdApi.ChatActionBar actionBar) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        checkActionBar();
      }
    });
  }

  @Override
  public void onChatTopMessageChanged (final long chatId, @Nullable final TdApi.Message topMessage) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        if (topMessage == null) {
          manager.onMissedMessagesHintReceived();
        }
      }
    });
  }

  @Override
  public void onChatTitleChanged (final long chatId, final String title) {
    runOnUiThreadOptional(() -> {
      if (getHeaderChatId() == chatId) {
        headerCell.setTitle(title);
      }
    });
  }

  private boolean exitOnTransformFinish;

  @Override
  public void onChatHasScheduledMessagesChanged (long chatId, boolean hasScheduledMessages) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId) {
        if (scheduleButton != null && scheduleButton.setVisible(messageThread == null && tdlib.chatHasScheduled(chatId))) {
              attachButtons.updatePivot();
        }
        if (areScheduled && !hasScheduledMessages) {
          forceFastAnimationOnce();
          if (inTransformMode()) {
            exitOnTransformFinish = true;
          } else {
            navigateBack();
          }
        }
      }
    });
  }

  @Override
  public void onChatPermissionsChanged (long chatId, TdApi.ChatPermissions permissions) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId) {
        updateBottomBar(true);
      }
    });
  }

  @Override
  public void onChatReadInbox(final long chatId, final long lastReadInboxMessageId, final int unreadCount, boolean availabilityChanged) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId) {
        updateCounters(true);
      }
    });
  }

  @Override
  public void onChatUnreadMentionCount(final long chatId, final int unreadMentionCount, boolean availabilityChanged) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId) {
        updateCounters(true);
      }
    });
  }

  @Override
  public void onChatUnreadReactionCount (long chatId, int unreadReactionCount, boolean availabilityChanged) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId) {
        updateCounters(true);
      }
    });
  }

  @Override
  public void onUnreadSingleReactionUpdate (long chatId, @Nullable TdApi.UnreadReaction unreadReaction) {
    UI.execute(() -> {
      if (getChatId() == chatId) {
        updateCounters(true);
      }
    });
  }

  @Override
  public void onChatReadOutbox (final long chatId, final long lastReadOutboxMessageId) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId && messageThread == null) {
        manager.updateChatReadOutbox(lastReadOutboxMessageId);
      }
    });
  }

  @Override
  public void onChatReplyMarkupChanged (final long chatId, final @Nullable TdApi.Message replyMarkupMessage) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId && botHelper != null) {
        botHelper.updateReplyMarkup(chatId, replyMarkupMessage);
      }
    });
  }

  @Override
  public void onChatDefaultDisableNotifications (long chatId, boolean defaultDisableNotifications) {
    tdlib.ui().post(() -> {
      if (Config.NEED_SILENT_BROADCAST && silentButton != null && getChatId() == chatId) {
        silentButton.setValue(defaultDisableNotifications);
        updateInputHint();
      }
    });
  }

  @Override
  public void onChatDraftMessageChanged (final long chatId, final @Nullable TdApi.DraftMessage draftMessage) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId && inputView != null && !inputView.textChangedSinceChatOpened() && !isSecretChat() && messageThread == null && !tgx101InForumTopic() /* the group's draft, not this topic's */) {
        // Applying server chat draft changes only if text wasn't changed while chat was open
        updateDraftMessage(chatId, draftMessage);
      }
    });
  }

  private void updateDraftMessage (long chatId, @Nullable TdApi.DraftMessage draftMessage) {
    if (isEditingMessage()) {
      return;
    }
    TdApi.InputMessageReplyTo replyTo = draftMessage != null ? draftMessage.replyTo : null;
    if (replyTo == null || replyTo.getConstructor() == TdApi.InputMessageReplyToStory.CONSTRUCTOR) {
      closeReply(false, true);
    } else {
      long replyChatId, replyMessageId;
      TdApi.InputTextQuote replyQuote;
      int replyChecklistTaskId;
      String replyPollOptionId;
      switch (replyTo.getConstructor()) {
        case TdApi.InputMessageReplyToMessage.CONSTRUCTOR: {
          TdApi.InputMessageReplyToMessage replyToMessage = (TdApi.InputMessageReplyToMessage) replyTo;
          replyChatId = getChatId();
          replyMessageId = replyToMessage.messageId;
          replyQuote = replyToMessage.quote;
          replyChecklistTaskId = replyToMessage.checklistTaskId;
          replyPollOptionId = replyToMessage.pollOptionId;
          break;
        }
        case TdApi.InputMessageReplyToExternalMessage.CONSTRUCTOR: {
          TdApi.InputMessageReplyToExternalMessage replyToExternalMessage = (TdApi.InputMessageReplyToExternalMessage) replyTo;
          replyChatId = replyToExternalMessage.chatId;
          replyMessageId = replyToExternalMessage.messageId;
          replyQuote = replyToExternalMessage.quote;
          replyChecklistTaskId = replyToExternalMessage.checklistTaskId;
          replyPollOptionId = replyToExternalMessage.pollOptionId;
          break;
        }
        case TdApi.InputMessageReplyToStory.CONSTRUCTOR: // Unreachable
        case TdApi.InputMessageReplyToEphemeralMessage.CONSTRUCTOR: // Unreachable
        default:
          Td.assertInputMessageReplyTo_a271ad89();
          throw Td.unsupported(replyTo);
      }
      tdlib.send(new TdApi.GetMessage(replyChatId, replyMessageId), (remoteMessage, error) -> tdlib.send(new TdApi.GetMessageProperties(replyChatId, replyMessageId), (properties, error1) -> {
        runOnUiThreadOptional(() -> {
          if (getChatId() == chatId && Td.equalsTo(getDraftMessage(), draftMessage) && remoteMessage != null && properties != null) {
            showReply(new MessageWithProperties(remoteMessage, properties), replyQuote, replyChecklistTaskId, replyPollOptionId, false, false);
          } else {
            closeReply(false, true);
          }
        });
      }));
    }
    inputView.setDraft(draftMessage != null ? draftMessage.content : null);
  }

  private TdApi.CanSendMessageToUserResult canSendMessageToUser;

  @UiThread
  private void checkCanSendMessagesToUser (boolean allowRemote) {
    if (chat != null && TD.isPrivateChat(chat.type) && !inPreviewMode && !isInForceTouchMode()) {
      TdApi.User user = tdlib.chatUser(chat);
      if (user != null && user.restrictsNewChats) {
        long userId = user.id;
        tdlib.send(new TdApi.CanSendMessageToUser(userId, true), (localCanSendMessageToUser, error) -> {
          if (localCanSendMessageToUser != null) {
            processCanSendMessagesToUser(userId, localCanSendMessageToUser);
          }
          if (allowRemote || error != null) {
            tdlib.send(new TdApi.CanSendMessageToUser(userId, false), (remoteCanSendMessageToUser, error1) -> {
              if (remoteCanSendMessageToUser != null) {
                processCanSendMessagesToUser(userId, remoteCanSendMessageToUser);
              }
            });
          }
        });
        return;
      }
    }
    processCanSendMessagesToUser(tdlib.chatUserId(chat), null);
  }

  private void processCanSendMessagesToUser (long userId, TdApi.CanSendMessageToUserResult result) {
    executeOnUiThreadOptional(() -> {
      if (getChatId() == ChatId.fromUserId(userId) && !Td.equalsTo(this.canSendMessageToUser, result)) {
        this.canSendMessageToUser = result;
        updateBottomBar(true);
      }
    });
  }

  @Override
  public void onUserUpdated (TdApi.User user) {
    if (chat != null && user != null && headerCell != null && TD.getUserId(chat) == user.id) {
      runOnUiThreadOptional(() -> {
        headerCell.setEmojiStatus(user);
        checkCanSendMessagesToUser(false);
      });
    }
  }

  @Override
  public void onUserFullUpdated (final long userId, final TdApi.UserFullInfo userFull) {
    tdlib.ui().post(() -> {
      if (chat != null && TD.getUserId(chat) == userId) {
        updateBottomBar(true);
      }
    });
  }

  @Override
  public boolean needUserStatusUiUpdates () {
    return true;
  }

  @UiThread
  @Override
  public void onUserStatusChanged (long userId, TdApi.UserStatus status, boolean uiOnly) {
    if (chat != null && headerCell != null && TD.getUserId(chat) == userId) {
      headerCell.updateUserStatus(chat);
    }
  }

  /*@UiThread
  @Override
  public void onChatActionsChanged (long chatId, @Nullable ArrayList<int[]> actions) {
    if (chat != null && chat.id == chatId && headerCell != null) {
      headerCell.updateChatAction(chat, actions);
    }
  }*/

  @Override
  public void onSupergroupUpdated (final TdApi.Supergroup supergroup) {
    tdlib.ui().post(() -> {
      if (ChatId.toSupergroupId(getChatId()) == supergroup.id) {
        updateBottomBar(true);
      }
    });
  }

  @Override
  public void onSupergroupFullUpdated (final long supergroupId, final TdApi.SupergroupFullInfo newSupergroupFull) {
    tdlib.ui().post(() -> {
      if (ChatId.toSupergroupId(getHeaderChatId()) == supergroupId) {
        headerCell.updateUserStatus(chat);
      }
      if (ChatId.toSupergroupId(getChatId()) == supergroupId) {
        checkLinkedChat();
        if (messageSenderButton != null) {
          messageSenderButton.setInSlowMode(tdlib.inSlowMode(getChatId()));
        }
      }
    });
  }

  @Override
  public void onBasicGroupUpdated (final TdApi.BasicGroup basicGroup, boolean migratedToSupergroup) {
    tdlib.ui().post(() -> {
      if (ChatId.toBasicGroupId(getChatId()) == basicGroup.id) {
        if (migratedToSupergroup) {
          long newChatId = ChatId.fromSupergroupId(basicGroup.upgradedToSupergroupId);
          tdlib.chat(newChatId, newChat -> tdlib.uiExecute(() -> {
            if (newChat != null) {
              if (manager != null) {
                manager.destroy(this);
              }
              setArguments(new Arguments(tdlib, openedFromChatList, newChat, null, null, null));
            } else if (ChatId.toBasicGroupId(getChatId()) == basicGroup.id) {
              updateBottomBar(true);
            }
          }));
        } else {
          updateBottomBar(true);
        }
      }
    });
  }

  @Override
  public void onBasicGroupFullUpdated (final long basicGroupId, TdApi.BasicGroupFullInfo basicGroupFull) {
    tdlib.ui().post(() -> {
      if (chat != null && ChatId.toBasicGroupId(getHeaderChatId()) == basicGroupId) {
        headerCell.updateUserStatus(chat);
      }
    });
  }

  @Override
  public void onChatOnlineMemberCountChanged (long chatId, int onlineMemberCount) {
    tdlib.ui().post(() -> {
      if (chat != null && getHeaderChatId() == chatId) {
        headerCell.updateUserStatus(chat);
      }
    });
  }

  @Override
  public void onChatMessageTtlSettingChanged (long chatId, int messageAutoDeleteTime) {
    tdlib.ui().post(() -> {
      if (chat != null && chat.id == chatId) {
        tdlib.ui().updateTTLButton(R.id.menu_secretChat, headerView, chat, false);
      }
    });
  }

  @Override
  public void onSecretChatUpdated (final TdApi.SecretChat secretChat) {
    tdlib.ui().post(() -> {
      if (chat != null && TD.getSecretChatId(chat) == secretChat.id) {
        updateBottomBar(true);
        if (secretChat.state.getConstructor() == TdApi.SecretChatStateClosed.CONSTRUCTOR) {
          checkActionBar();
        }
      }
    });
  }

  @Override
  public void onNotificationSettingsChanged (TdApi.NotificationSettingsScope scope, TdApi.ScopeNotificationSettings settings) {
    tdlib.ui().post(() -> {
      if (Td.matchesScope(tdlib.chatType(getChatId()), scope)) {
        updateCounters(true);
      }
    });
  }

  @Override
  public void onNotificationSettingsChanged (long chatId, TdApi.ChatNotificationSettings settings) {
    tdlib.ui().post(() -> {
      if (getHeaderChatId() == chatId) {
        headerCell.setShowMute(tgx101TopicState(chatId) != null ? !tgx101NotificationsOn() : TD.needMuteIcon(settings, tdlib.scopeNotificationSettings(chatId)));
      }
      if (getChatId() == chatId) {
        updateCounters(true);
      }
    });
  }

  // Raise to speak / listen utils

  private void registerRaiseListener () {
    if (canWriteMessages()) {
      // FIXME RaiseHelper.instance().register(this);
    }
  }

  private void unregisterRaiseListener () {
    // FIXME RaiseHelper.instance().unregister(this);
  }

  @Override
  public boolean enterRaiseMode () {
    final BaseActivity context = context();
    if (context.isPasscodeShowing()) {
      return false;
    }
    /*if (Player.instance().currentIsVoice()) {
      Player.instance().playIfRequested();
      return true;
    }*/
    ArrayList<TGAudio> audio = null; // collectAudios(true, true);
    if (audio != null && audio.size() != 0) {
      // Player.instance().playPause(audio.get(0), true);
      return true;
    }
    return context.getRecordAudioVideoController().enterRaiseRecordMode();
  }

  @Override
  public boolean leaveRaiseMode () {
    /*if (Player.instance().currentIsVoice()) {
      Player.instance().pauseIfPlaying();
    }*/
    context().getRecordAudioVideoController().leaveRaiseRecordMode();
    return true;
  }

  // Messages search

  private FrameLayoutFix searchControlsLayout;
  private RippleRevealView searchControlsReveal;
  private ImageView searchByButton;
  private ImageView searchJumpToDateButton;
  private TextView searchCounterView;
  private ProgressComponentView searchProgressView;
  private ImageView searchSetTypeFilterButton;
  private ImageView searchShowOnlyFoundButton;
  private AvatarView searchByAvatarView;

  private boolean canSetSearchFilteredMode () {
    return !isEventLog() && chat != null && (searchMessagesSender != null || searchMessagesFilterIndex != 0 || !StringUtils.isEmpty(getLastMessageSearchQuery()));
  }

  private boolean canSearchByUserId () {
    return !isEventLog() && chat != null && !tdlib.isDirectMessagesChat(chat.id) && (tdlib.isMultiChat(chat.id) || tdlib.isUserChat(chat.id));
  }

  private void checkSearchByVisible () {
    setSearchByVisible(canSearchByUserId());
  }

  private void checkSearchFilteredModeButton (boolean animated) {
    boolean isVisible = canSetSearchFilteredMode();
    if (searchShowOnlyFoundButton != null && searchCounterView != null && searchProgressView != null) {
      searchShowOnlyFoundButton.setVisibility(isVisible ? View.VISIBLE : View.GONE);
      searchCounterView.setTranslationX(isVisible ? 0 : Screen.dp(42.5f));
      searchProgressView.setTranslationX(isVisible ? 0 : Screen.dp(42.5f));
    }
    if (!isVisible) {
      onSetSearchFilteredShowMode(false);
    }
  }

  private void setSearchByVisible (boolean isVisible) {
    searchByButton.setVisibility(isVisible ? View.VISIBLE : View.GONE);
    searchSetTypeFilterButton.setTranslationX(isVisible ? 0 : Screen.dp(-42.5f));
  }

  private TdApi.Function<?> jumpToDateRequest;

  private void cancelJumpToDate () {
    jumpToDateRequest = null;
  }

  /** TGx101: «Go to date» — our calendar; a picked day jumps to its first message, «To the first message» — to the start */
  public void tgx101OpenCalendar (int focusDate) {
    if (chat == null || isSecretChat()) return;
    Tgx101DateCalendar.show(this, tdlib, chat.id, getMessageTopicId(), focusDate, dayStart -> {
      if (dayStart == 0) jumpToDate(0);
      else tgx101JumpToDay(dayStart);
    });
  }

  // TGx101 (user 2026-10-12 «переход по дате из чата не работает»): jumpToDate asks for the last message before midnight
  // (the day before) and relies on «highlight the next one», which our jump lost — the chat stood on the previous day.
  // Find the day's first message itself: the last one before the day, then the one right after it
  private void tgx101JumpToDay (int dayStart) {
    final long chatId = getChatId();
    final int dayEnd = dayStart + 24 * 60 * 60;
    setSearchInProgress(true, true);
    tdlib.client().send(new TdApi.GetChatMessageByDate(chatId, dayStart), before -> {
      if (!(before instanceof TdApi.Message)) {
        tdlib.ui().post(() -> { setSearchInProgress(false, true); jumpToDate(0); }); // before the chat began — its start
        return;
      }
      final TdApi.Message last = (TdApi.Message) before;
      tdlib.client().send(new TdApi.GetChatHistory(chatId, last.id, -2, 3, false), result -> {
        TdApi.Message first = null;
        if (result instanceof TdApi.Messages && ((TdApi.Messages) result).messages != null) {
          for (TdApi.Message m : ((TdApi.Messages) result).messages) {
            if (m.id > last.id && (first == null || m.id < first.id)) first = m;
          }
        }
        final TdApi.Message target = first != null && first.date < dayEnd ? first : first != null ? first : last; // an empty day — the next message there is
        org.thunderdog.challegram.Tgx101Diag.mark("calendar: day " + dayStart + " → message " + target.id + (first == null ? " (nothing after)" : first.date >= dayEnd ? " (empty day, next one)" : ""));
        tdlib.ui().post(() -> {
          if (isDestroyed()) return;
          setSearchInProgress(false, true);
          manager.highlightMessage(new MessageId(target.chatId, target.id), MessagesManager.HIGHLIGHT_MODE_NORMAL, null, true);
        });
      });
    });
  }

  private void jumpToDate () {
    TGMessage msg = manager.findBottomMessage();
    if (!isSecretChat()) { // TGx101: our calendar instead of the system date picker
      tgx101OpenCalendar(msg != null ? msg.getDate() : 0);
      return;
    }

    long currentTime = msg != null ? msg.getDate() * 1000l : System.currentTimeMillis();
    Calendar c = Calendar.getInstance();

    c.set(Calendar.YEAR, 2013);
    c.set(Calendar.MONTH, Calendar.AUGUST);
    c.set(Calendar.DAY_OF_MONTH, 14);
    c.set(Calendar.HOUR_OF_DAY, 0);
    c.set(Calendar.MINUTE, 0);
    c.set(Calendar.SECOND, 0);
    c.set(Calendar.MILLISECOND, 0);
    long sourceMinDate = c.getTimeInMillis();

    long minDate = manager.getMinimumDate();
    long maxDate = System.currentTimeMillis(); // manager.getMaximumDate();

    if (minDate == -1) {
      minDate = sourceMinDate;
    } else {
      minDate *= 1000l;
    }

    /*if (maxDate == -1) {
      maxDate = System.currentTimeMillis();
    } else {
      maxDate *= 1000l;
    }*/


    c.setTimeInMillis(Math.max(minDate, Math.min(maxDate, currentTime)));

    int year = c.get(Calendar.YEAR);
    int monthOfYear = c.get(Calendar.MONTH);
    int dayOfMonth = c.get(Calendar.DAY_OF_MONTH);
    final DatePickerDialog datePickerDialog = new DatePickerDialog(context(), Theme.dialogTheme(), (view, year1, month, dayOfMonth1) -> {
      Calendar c1 = Calendar.getInstance();
      c1.set(Calendar.YEAR, year1);
      c1.set(Calendar.MONTH, month);
      c1.set(Calendar.DAY_OF_MONTH, dayOfMonth1);
      c1.set(Calendar.HOUR_OF_DAY, 0);
      c1.set(Calendar.MINUTE, 0);
      c1.set(Calendar.SECOND, 0);
      c1.set(Calendar.MILLISECOND, 0);
      jumpToDate((int) (c1.getTimeInMillis() / 1000l));
    }, year, monthOfYear, dayOfMonth);
    datePickerDialog.setButton(DialogInterface.BUTTON_NEUTRAL, Lang.getString(R.string.Beginning), (dialog, which) -> jumpToDate(0));

    datePickerDialog.getDatePicker().setMaxDate(maxDate);
    try {
      datePickerDialog.getDatePicker().setMinDate(minDate);
    } catch (Throwable ignored) {
      if (minDate != sourceMinDate) {
        try { datePickerDialog.getDatePicker().setMinDate(sourceMinDate); } catch (Throwable ignored1) { }
      }
    }

    ViewSupport.showDatePicker(datePickerDialog);
  }

  @Override
  protected void handleLanguageDirectionChange () {
    super.handleLanguageDirectionChange();
    if (needTabs()) {
      if (pagerContentView != null) {
        pagerContentView.checkRtl();
      }
    }
    if (inputView != null) {
      inputView.checkRtl();
    }
    Views.setScrollBarPosition(messagesView);
    if (wallpapersList != null) {
      ((LinearLayoutManager) wallpapersList.getLayoutManager()).setReverseLayout(Lang.rtl());
      wallpapersList.invalidateItemDecorations();
      ((WallpaperAdapter) wallpapersList.getAdapter()).centerWallpapers(false);
    }
  }

  @Override
  public void onTimeFormatChanged () {
    if (chat == null) {
      return;
    }
    manager.updateDateSeparators();
    manager.updateTimeFormat();
    if (headerCell != null) {
      headerCell.setChat(tdlib, chat, messageThread);
      Tgx101TopicsController.bindTopicHeader(this, headerCell, chat, messageTopicId);
      if (messageThread != null) {
        updateMessageThreadSubtitle();
      }
    }
  }

  @Override
  public void handleLanguagePackEvent (int event, int arg1) {
    if (emojiLayout != null) {
      emojiLayout.onLanguagePackEvent(event, arg1);
    }
    if (isFocused() && !inPreviewMode()) {
      manager.rebuildLayouts();
      if (headerCell != null) {
        headerCell.setChat(tdlib, chat, messageThread);
        Tgx101TopicsController.bindTopicHeader(this, headerCell, chat, messageTopicId);
        if (messageThread != null) {
          updateMessageThreadSubtitle();
        }
      }
    }
  }

  public void jumpToBeginningOfTheDay (int date) {
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis((long) date * 1000l);
    c.set(Calendar.HOUR_OF_DAY, 0);
    c.set(Calendar.MINUTE, 0);
    c.set(Calendar.SECOND, 0);
    c.set(Calendar.MILLISECOND, 0);
    jumpToDate((int) (c.getTimeInMillis() / 1000l));
  }

  public void jumpToDate (int date) {
    final boolean inSearchMode = canSetSearchFilteredMode();
    if (date == 0) {
      MessageId messageId = new MessageId(getChatId(), MessageId.MIN_VALID_ID);
      jumpToDateRequest = null;
      setSearchInProgress(false, true);
      if (inSearchMode) {
        manager.searchMoveToMessage(messageId);
        return;
      }
      manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_NORMAL, null, true);
      return;
    }
    final TdApi.GetChatMessageByDate request = new TdApi.GetChatMessageByDate(getChatId(), 0);
    jumpToDateRequest = request;
    request.date = date;
    setSearchInProgress(true, true);
    tdlib.client().send(request, object -> {
      final MessageId messageId;
      final TdApi.Message message;
      if (object.getConstructor() == TdApi.Message.CONSTRUCTOR) {
        message = (TdApi.Message) object;
        messageId = new MessageId(message.chatId, message.id);
      } else {
        message = null;
        messageId = new MessageId(getChatId(), MessageId.MIN_VALID_ID);
      }
      tdlib.ui().post(() -> {
        if (jumpToDateRequest == request) {
          jumpToDateRequest = null;
          setSearchInProgress(false, true);
          if (inSearchMode) {
            manager.searchMoveToMessage(messageId);
            return;
          }
          manager.highlightMessage(messageId, messageId.isHistoryStart() ? MessagesManager.HIGHLIGHT_MODE_NORMAL : MessagesManager.HIGHLIGHT_MODE_NORMAL_NEXT, null, true);
        }
      });
    });
  }

  private void initSearchControls () {
    if (searchControlsLayout != null) {
      return;
    }

    final View.OnClickListener onClickListener = v -> {
      final int viewId = v.getId();
      if (viewId == R.id.btn_search_setTypeFilter) {
        showSearchTypeOptions();
      } else if (viewId == R.id.btn_search_by) {
        showSearchByUserView(true, true);
      } else if (viewId == R.id.btn_search_counter) {
        // TODO open search by text
      } else if (viewId == R.id.btn_search_jump) {
        jumpToDate();
      } else if (viewId == R.id.btn_search_onlyResult) {
        toggleSearchFilteredShowMode();
      }
    };

    Context context = context();

    RelativeLayout.LayoutParams rp;
    FrameLayoutFix.LayoutParams fp;

    rp = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    rp.addRule(RelativeLayout.ALIGN_TOP, R.id.msg_bottom);
    rp.addRule(RelativeLayout.ALIGN_BOTTOM, R.id.msg_bottom);

    searchControlsLayout = new FrameLayoutFix(context) {
      @Override
      public boolean onInterceptTouchEvent (MotionEvent ev) {
        return getSearchTransformFactor() == 0f || super.onInterceptTouchEvent(ev);
      }

      @Override
      public boolean onTouchEvent (MotionEvent event) {
        return getSearchTransformFactor() > 0f;
      }

      /*@Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(heightMeasureSpec), MeasureSpec.EXACTLY));
      }*/
    };
    searchControlsLayout.setMinimumHeight(Screen.dp(49f));
    searchControlsLayout.setLayoutParams(rp);

    searchControlsReveal = new RippleRevealView(context);
    searchControlsReveal.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    searchControlsLayout.addView(searchControlsReveal);
    Views.setPaddingBottom(searchControlsReveal, extraBottomInset);
    addThemeInvalidateListener(searchControlsReveal);

    fp = FrameLayoutFix.newParams(Screen.dp(52f), Screen.dp(49f), Gravity.LEFT | Gravity.CENTER_VERTICAL);
    fp.leftMargin = Screen.dp(42.5f);
    searchByButton = Views.newImageButton(context, R.drawable.baseline_person_24, ColorId.icon, this);
    searchByButton.setId(R.id.btn_search_by);
    searchByButton.setOnClickListener(onClickListener);
    searchByButton.setLayoutParams(fp);
    searchControlsLayout.addView(searchByButton);

    searchByAvatarView = new AvatarView(context);
    searchByAvatarView.setId(R.id.btn_search_by);
    searchByAvatarView.setOnClickListener(onClickListener);
    searchByAvatarView.setLayoutParams(fp);
    searchByAvatarView.setPadding(Screen.dp(16), Screen.dp(14.5f), Screen.dp(16), Screen.dp(14.5f));
    searchControlsLayout.addView(searchByAvatarView);

    fp = FrameLayoutFix.newParams(Screen.dp(52f), Screen.dp(49f), Gravity.LEFT | Gravity.CENTER_VERTICAL);
    searchJumpToDateButton = Views.newImageButton(context, R.drawable.baseline_date_range_24, ColorId.icon, this);
    searchJumpToDateButton.setId(R.id.btn_search_jump);
    searchJumpToDateButton.setOnClickListener(onClickListener);
    searchJumpToDateButton.setLayoutParams(fp);
    searchControlsLayout.addView(searchJumpToDateButton);

    fp = FrameLayoutFix.newParams(Screen.dp(52f), Screen.dp(49f), Gravity.LEFT | Gravity.CENTER_VERTICAL);
    fp.leftMargin = Screen.dp(42.5f * 2);
    searchSetTypeFilterButton = Views.newImageButton(context, R.drawable.baseline_filter_variant_remove_24, ColorId.icon, this);
    searchSetTypeFilterButton.setId(R.id.btn_search_setTypeFilter);
    searchSetTypeFilterButton.setOnClickListener(onClickListener);
    searchSetTypeFilterButton.setLayoutParams(fp);
    searchControlsLayout.addView(searchSetTypeFilterButton);

    fp = FrameLayoutFix.newParams(Screen.dp(52f), Screen.dp(49f), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
    searchShowOnlyFoundButton = Views.newImageButton(context, R.drawable.baseline_text_search_variant_24, ColorId.icon, this);
    searchShowOnlyFoundButton.setId(R.id.btn_search_onlyResult);
    searchShowOnlyFoundButton.setOnClickListener(onClickListener);
    searchShowOnlyFoundButton.setPadding(0, 0, Screen.dp(12f), 0);
    searchShowOnlyFoundButton.setLayoutParams(fp);
    searchControlsLayout.addView(searchShowOnlyFoundButton);

    final int padding = Screen.dp(22f);
    fp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
    fp.rightMargin = Screen.dp(60);
    fp.leftMargin = Screen.dp(5f) + padding;
    searchCounterView = new NoScrollTextView(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        setPivotX(getMeasuredWidth() - padding);
        setPivotY(getMeasuredHeight() / 2);
      }
    };
    searchCounterView.setId(R.id.btn_search_counter);
    // TODO searchCounterView.setOnClickListener(onClickListener);
    searchCounterView.setSingleLine(true);
    searchCounterView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    searchCounterView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
    searchCounterView.setTypeface(Fonts.getRobotoMedium());
    searchCounterView.setTextColor(Theme.textAccentColor());
    addThemeTextAccentColorListener(searchCounterView);
    searchCounterView.setLayoutParams(fp);
    searchControlsLayout.addView(searchCounterView);

    fp = FrameLayoutFix.newParams(Screen.dp(49f), Screen.dp(49f), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
    fp.rightMargin = Screen.dp(60);
    searchProgressView = new ProgressComponentView(context);
    searchProgressView.initCustom(4.5f, 0f, 10f);
    searchProgressView.setLayoutParams(fp);
    searchProgressView.forceFactor(1f);
    searchControlsLayout.addView(searchProgressView);
    addThemeInvalidateListener(searchProgressView);

    setSearchInProgress(0f);
    setSearchControlsFactor(0f);
    updateSearchControlsInset();
  }

  private boolean searchControlsForChannel;

  private void resetSearchControls () {
    resetSearchControls(false);
  }

  private void resetSearchControls (boolean animated) {
    lastMessageSearchQuery = "";
    lastMembersSearchQuery = "";
    onSetSearchTypeFilter(0);
    onSetSearchMessagesSenderId(null);
    onSetSearchFilteredShowMode(false);
    showSearchByUserView(false, animated);
    if (searchControlsLayout != null) {
      searchCounterView.setText("");
      setSearchInProgress(false, animated);
      checkSearchByVisible();
      checkSearchFilteredModeButton(animated);
      setSearchControlsFactor(0f);
      updateSearchNavigation();

      boolean isChannel = tdlib.isChannelChat(chat);
      if (searchControlsForChannel != isChannel) {
        searchControlsForChannel = isChannel;

        RelativeLayout.LayoutParams rp = (RelativeLayout.LayoutParams) searchControlsLayout.getLayoutParams();
        if (isChannel) {
          rp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
          rp.addRule(RelativeLayout.ALIGN_BOTTOM, 0);
          rp.addRule(RelativeLayout.ALIGN_TOP, 0);
          rp.height = Screen.dp(48f) + extraBottomInset;
        } else {
          rp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
          rp.addRule(RelativeLayout.ALIGN_BOTTOM, R.id.msg_bottom);
          rp.addRule(RelativeLayout.ALIGN_TOP, R.id.msg_bottom);
          rp.height = ViewGroup.LayoutParams.MATCH_PARENT;
        }

        searchControlsLayout.setLayoutParams(rp);
      }
    }
    if (goToPrevFoundMessageButtonBadge != null && goToNextFoundMessageButtonBadge != null) {
      goToNextFoundMessageButtonBadge.setEnabled(false, animated);
      goToPrevFoundMessageButtonBadge.setEnabled(false, animated);
      goToNextFoundMessageButtonBadge.setInProgress(false);
      goToPrevFoundMessageButtonBadge.setInProgress(false);
    }
    searchNavigationButtonVisibleAnimator.setValue(false, animated);
  }

  private boolean searchInProgress;
  private FactorAnimator searchProgressAnimator;
  private static final int ANIMATOR_SEARCH_PROGRESS = 11;

  private boolean setSearchInProgress (boolean inProgress, boolean animated) {
    if (this.searchInProgress != inProgress || !animated) {
      boolean oldValue = this.searchInProgress;
      this.searchInProgress = inProgress;
      final float toFactor = inProgress ? 1f : 0f;
      if (animated) {
        if (searchProgressAnimator == null) {
          searchProgressAnimator = new FactorAnimator(ANIMATOR_SEARCH_PROGRESS, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 90l, this.searchInProgressFactor);
        }
        searchProgressAnimator.animateTo(toFactor);
      } else {
        if (searchProgressAnimator != null) {
          searchProgressAnimator.forceFactor(toFactor);
        }
        setSearchInProgress(toFactor);
      }
      return oldValue != inProgress;
    }
    return false;
  }

  private float searchInProgressFactor = -1f;

  private void setSearchInProgress (float factor) {
    if (this.searchInProgressFactor != factor) {
      this.searchInProgressFactor = factor;
      updateSearchNavigation();
    }
  }

  private void updateSearchNavigation () {
    if (searchControlsLayout != null) {
      float maxAlpha = searchControlsFactor;

      float counterAlpha = maxAlpha * (1f - searchInProgressFactor);
      float counterScale = .6f + .4f * (1f - searchInProgressFactor);
      float progressAlpha = maxAlpha * searchInProgressFactor;
      float progressScale = .6f + .4f * searchInProgressFactor;

      searchCounterView.setAlpha(counterAlpha);
      searchCounterView.setScaleX(counterScale);
      searchCounterView.setScaleY(counterScale);

      searchProgressView.setAlpha(progressAlpha);
      searchProgressView.setScaleX(progressScale);
      searchProgressView.setScaleY(progressScale);
    }
  }

  private float searchControlsFactor = -1f;

  private void setSearchControlsFactor (float factor) {
    setBadgesButtonsTranslationX(factor, searchNavigationButtonVisibleAnimator.getFloatValue());
    updateBottomBarStyle();
    if (this.searchControlsLayout != null) {
      if (searchControlsFactor != factor) {
        searchControlsFactor = factor;
        searchJumpToDateButton.setAlpha(factor);
        searchByButton.setAlpha(factor);
        searchShowOnlyFoundButton.setAlpha(factor);
        searchByAvatarView.setAlpha(factor);
        searchSetTypeFilterButton.setAlpha(factor);
        updateSearchNavigation();
      }
      boolean translate = needSearchControlsTranslate();
      searchControlsReveal.setRevealFactor(translate ? 1f : factor);
      searchControlsLayout.setTranslationY(translate ? (Screen.dp(49f) + extraBottomInset) * (1f - factor) : 0f);
      if (translate) {
        checkScrollButtonOffsets();
      }
    }
  }

  private boolean needSearchControlsTranslate () {
    return tdlib.isChannelChat(chat) && !canWriteMessages();
  }

  private float getSearchControlsOffset () {
    return needSearchControlsTranslate() && searchControlsFactor != -1f ? (Screen.dp(49f) + extraBottomInset) * (searchControlsFactor) : 0f;
  }

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  @Override
  protected boolean useGraySearchHeader () {
    return true;
  }

  private static final float DISABLED_BUTTON_ALPHA = .6f;

  @Override
  protected void applySearchTransformFactor (float factor, boolean isOpening) {
    super.applySearchTransformFactor(factor, isOpening);
    topBar.setGlobalVisibility(tgx101NoRoomForBars ? 0f : 1f - factor, false);
    tgx101CheckRoom();
    updateReplyView();
    setSearchControlsFactor(factor);
    // checkBottomOffsetFactor();
  }

  @Override
  protected void onEnterSearchMode () {
    UI.post(this::tgx101UpdateVeil); // TGx101: the veil and its fade go while selecting / searching, come back after
    super.onEnterSearchMode();
    tgx101CheckTranslateBar(true); // the translation button hides while searching
    checkAttachedFiles(true);
    manager.onPrepareToSearch();
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.prepare();
    }
  }

  @Override
  protected void onLeaveSearchMode () {
    if (searchFromUserMessageId != null) {
      manager.setHighlightMessageId(searchFromUserMessageId, MessagesManager.HIGHLIGHT_MODE_WITHOUT_HIGHLIGHT);
    }
    onSetSearchFilteredShowMode(false);
    UI.post(() -> tgx101CheckTranslateBar(true));
    manager.onDestroySearch();
    manager.getAdapter().checkAllMessages();
    searchMedia(null);
  }

  // TGx101 (user 2026-11-29 10:46–10:47, photo: «при подобных выделениях шапка не должна перекрашиваться в белый, а оставаться
  // в цвет шапки… только если включен режим „Закреп в цвет шапки“»): selecting keeps the chat header's colours
  private boolean tgx101SelectInHeaderColor () {
    return Settings.instance().tgx101PinnedHeader();
  }

  @Override
  protected int getSelectHeaderColorId () {
    return tgx101SelectInHeaderColor() ? super.getHeaderColorId() : super.getSelectHeaderColorId();
  }

  @Override
  protected int getSelectTextColorId () {
    return tgx101SelectInHeaderColor() ? ColorId.headerText : super.getSelectTextColorId();
  }

  @Override
  protected int getSelectHeaderIconColorId () {
    return tgx101SelectInHeaderColor() ? ColorId.headerIcon : super.getSelectHeaderIconColorId();
  }

  @Override
  protected int getHeaderColorId () {
    if (previewSearchSender != null) {
      return ColorId.filling;
    }
    return super.getHeaderColorId();
  }

  @Override
  protected void onAfterLeaveSearchMode () {
    UI.post(this::tgx101UpdateVeil); // TGx101: the veil and its fade go while selecting / searching, come back after
    super.onAfterLeaveSearchMode();
    checkAttachedFiles(true);
    resetSearchControls(true);
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.dismiss();
    }
  }

  private void moveSearchSelection (boolean next) {
    manager.moveToNextResult(next);
  }

  // Search counter

  private boolean showingSearchIndex;
  private int lastSearchIndex = -1, lastSearchTotalCount = -1;

  public void onChatSearchStarted () {
    if (setSearchInProgress(true, true)) {
      lastSearchIndex = lastSearchTotalCount = -1;
    }
  }

  public void onChatSearchAwaitNext (boolean next) {
    goToNextFoundMessageButtonBadge.setInProgress(next);
    goToPrevFoundMessageButtonBadge.setInProgress(!next);
  }

  public void onChatSearchFinished (String counter, int index, int totalCount) {
    lastSearchIndex = index;
    lastSearchTotalCount = totalCount;
    searchCounterView.setText(counter);
    setSearchInProgress(false, true);
    updateSearchNavigation();
    goToNextFoundMessageButtonBadge.setEnabled(manager.canSearchNext(), true);
    goToPrevFoundMessageButtonBadge.setEnabled(manager.canSearchPrev(), true);
    goToNextFoundMessageButtonBadge.setInProgress(false);
    goToPrevFoundMessageButtonBadge.setInProgress(false);
    searchNavigationButtonVisibleAnimator.setValue((index < totalCount) || (index > 0), true);
    manager.getAdapter().checkAllMessages();
  }

  private String lastMediaSearchQuery;

  private void iterateMediaTabs (RunnableData<SharedBaseController<?>> callback) {
    if (pagerContentAdapter != null) {
      final int size = pagerContentAdapter.cachedItems.size();
      for (int i = 0; i < size; i++) {
        SharedBaseController<?> c = pagerContentAdapter.cachedItems.valueAt(i);
        if (c != null) {
          callback.runWithData(c);
        }
      }
    }
  }

  private void searchMedia (String query) {
    if (pagerContentAdapter != null && !StringUtils.equalsOrBothEmpty(lastMediaSearchQuery, query)) {
      lastMediaSearchQuery = query;
      iterateMediaTabs(c ->
        c.search(query)
      );
    }
  }

  private void clearChatSearchInput () {
    clearSearchInput();
    // TODO clear input on first tap, clear "From: " on second tap
  }

  private boolean triggerOneShot;

  @Override
  protected boolean allowLeavingSearchMode () {
    return triggerOneShot;
  }

  @Override
  protected void modifySearchHeaderView (HeaderEditText headerEditText) {
    headerEditText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    int padding = Screen.dp(112f);
    if (Lang.rtl()) {
      headerEditText.setPadding(padding, headerEditText.getPaddingTop(), headerEditText.getPaddingRight(), headerEditText.getPaddingBottom());
    } else {
      headerEditText.setPadding(headerEditText.getPaddingLeft(), headerEditText.getPaddingTop(), padding, headerEditText.getPaddingBottom());
    }
  }

  // Locale change


  /*TODO LANG
  @Override
  public void onLocaleChange () {
    super.onLocaleChange();
    if (chat != null) {
      if (headerCell != null) {
        headerCell.setChat(tdlib, chat);
      }
    }
    if (manager != null) {
      MessagesAdapter adapter = manager.getAdapter();
      if (adapter != null && adapter.updateLocale()) {
        messagesView.invalidateAll();
      }
    }
  }*/

  // Force preview

  @Override
  public void onPrepareForceTouchContext (ForceTouchView.ForceTouchContext context) {
    ThreadInfo messageThread = getMessageThread();
    long boundChatId = messageThread != null ? messageThread.getContextChatId() : getChatId();
    context.setIsMatchParent(true);
    context.setBoundChatId(boundChatId, messageThread);
    context.setAllowFullscreen(true);
    context.setAnimationType(ForceTouchView.ForceTouchContext.ANIMATION_TYPE_EXPAND_VERTICALLY);
  }

  public static boolean maximizeFrom (final Tdlib tdlib, final Context context, final FactorAnimator target, final float animateToWhenReady, final MessagesController controller, final RunnableData<MessagesController> modifier) {
    MessagesController c = new MessagesController(context, tdlib);
    c.setArguments(controller.getArgumentsStrict());
    c.forceFastAnimationOnce();
    if (modifier != null) {
      modifier.runWithData(c);
    }
    c.postOnAnimationReady(() -> target.animateTo(animateToWhenReady));
    UI.getContext(context).navigation().navigateTo(c);
    return true;
  }




  public @Nullable TdApi.MessageSender getChatMessageSender () {
    return chat.messageSenderId;
  }

  public boolean canSelectSender () {
    return chat != null && chat.messageSenderId != null;
  }

  public boolean isCameraButtonVisibleOnAttachPanel () {
    // TGx101: «hide the camera button» moves it into the attachment screen, like moeGramX
    return !canSelectSender() && !Settings.instance().tgx101HideInputCamera();
  }

  public HapticMenuHelper.MenuItem createHapticSenderItem (int id, TdApi.MessageSender sender, boolean useUsername, boolean isLocked) {
    String title = useUsername ? tdlib.senderName(sender) : Lang.getString(R.string.SendAs);
    if (tdlib.isSelfSender(sender)) {
      return new HapticMenuHelper.MenuItem(id, title, Lang.getString(R.string.YourAccount), R.drawable.dot_baseline_acc_personal_24, tdlib, sender, false);
    } else if (!tdlib.isChannel(sender)) {
      return new HapticMenuHelper.MenuItem(id, title, Lang.getString(R.string.AnonymousAdmin), R.drawable.dot_baseline_acc_anon_24, tdlib, sender, false);
    } else {
      String username = tdlib.chatUsername(Td.getSenderId(sender));
      String subtitle = useUsername && !StringUtils.isEmpty(username) ? ("@" + username) : tdlib.getMessageSenderTitle(sender);
      return new HapticMenuHelper.MenuItem(id, title, subtitle, 0, tdlib, sender, isLocked);
    }
  }

  // Call methods

  public static void getChatAvailableMessagesSenders (Tdlib tdlib, long chatId, @NonNull RunnableData<TdApi.ChatMessageSenders> callback) {
    tdlib.send(new TdApi.GetChatAvailableMessageSenders(chatId), (result, error) -> UI.post(() -> {
      if (error != null) {
        UI.showError(error);
      } else {
        callback.runWithData(result);
      }
    }));
  }

  public static void setNewMessageSender (Tdlib tdlib, long chatId, TdApi.ChatMessageSender sender, @Nullable Runnable after) {
    tdlib.send(new TdApi.SetChatMessageSender(chatId, sender.sender), tdlib.typedOkHandler(after));
  }

  private void setNewMessageSender (TdApi.ChatMessageSender sender) {
    tdlib.send(new TdApi.SetChatMessageSender(getChatId(), sender.sender), tdlib.typedOkHandler());
  }

  private void setNewMessageSender (TdApi.MessageSender sender) {
    tdlib.send(new TdApi.SetChatMessageSender(getChatId(), sender), tdlib.typedOkHandler());
  }

  private void getChatAvailableMessagesSenders (Runnable after) {
    getChatAvailableMessagesSenders(tdlib, getChatId(), result -> {
      onUpdateChatAvailableMessagesSenders(result.senders);
      if (after != null) {
        tdlib.ui().post(after);
      }
    });
  }


  // Interface

  private void updateSelectMessageSenderInterface (boolean animated) {
    boolean cameraVisible = isCameraButtonVisibleOnAttachPanel();
    boolean canSetSender = canSelectSender();
    if (cameraButton != null) {
      cameraButton.setVisibility(cameraVisible ? View.VISIBLE : View.GONE);  //.setVisible(cameraVisible);
    }

    messageSenderButton.setVisibility((canSetSender && (attachButtons.getVisibility() == View.VISIBLE || (tgx101SenderOnLeft() && bottomWrap.getVisibility() == View.VISIBLE))) ? View.VISIBLE : View.GONE);
    if (canSetSender) {
      messageSenderButton.update(getChatMessageSender(), animated);
    }
    tgx101UpdateInputStart(); // the avatar on the left makes room before the smiley
  }


  private CancellableRunnable clearCurrentNonAnonymousActionHash;
  private long currentNonAnonymousActionHash;


  public boolean callNonAnonymousProtection (long hash, TGMessage message, @NonNull TooltipOverlayView.LocationProvider locationProvider) {
    return callNonAnonymousProtection(hash, message.findCurrentView(), locationProvider);
  }

  public boolean callNonAnonymousProtection (long hash, View view, @NonNull TooltipOverlayView.LocationProvider locationProvider) {
    return callNonAnonymousProtection(hash, context.tooltipManager().builder(view).locate(locationProvider));
  }

  public boolean callNonAnonymousProtection (long hash, @Nullable TooltipOverlayView.TooltipBuilder tooltipBuilder) {
    if (chat == null || tdlib.isSelfSender(chat.messageSenderId) || (chat.messageSenderId == null && !tdlib.isAnonymousAdmin(chat.id))) {
      return true;
    }

    if (currentNonAnonymousActionHash == hash) {
      currentNonAnonymousActionHash = 0;
      if (clearCurrentNonAnonymousActionHash != null) {
        clearCurrentNonAnonymousActionHash.cancel();
        clearCurrentNonAnonymousActionHash = null;
      }
      return true;
    }

    if (clearCurrentNonAnonymousActionHash != null) {
      clearCurrentNonAnonymousActionHash.cancel();
      clearCurrentNonAnonymousActionHash = null;
    }

    currentNonAnonymousActionHash = hash;
    clearCurrentNonAnonymousActionHash = new CancellableRunnable() {
      @Override
      public void act () {
        currentNonAnonymousActionHash = 0;
        clearCurrentNonAnonymousActionHash = null;
      }
    };

    tdlib.ui().postDelayed(clearCurrentNonAnonymousActionHash, 10000);

    if (tooltipBuilder != null) {
      tooltipBuilder
        .show(tdlib, Lang.getString(R.string.AnonWarning))
        .hideDelayed(2000, TimeUnit.MILLISECONDS);
    } else {
      UI.showToast(Lang.getString(R.string.AnonWarning), Toast.LENGTH_LONG);
    }

    return false;
  }





  // Updates

  private TdApi.ChatMessageSender[] chatAvailableSenders;
  private void onUpdateChatAvailableMessagesSenders (TdApi.ChatMessageSender[] senders) {
    tdlib.ui().post(() -> {
      this.chatAvailableSenders = senders;
    });
  }



  //

  private void openSetSenderPopup () {
    getChatAvailableMessagesSenders(() -> {
      final SetSenderController c = new SetSenderController(context, tdlib);
      c.setArguments(new SetSenderController.Args(chat, chatAvailableSenders, chat.messageSenderId));
      c.setDelegate(this::setNewMessageSender);
      c.show();
      hideCursorsForInputView();
    });
  }



  //

  private final HapticMenuHelper.Provider hapticSendAsMenuProvider = new HapticMenuHelper.Provider() {
    @Override
    public List<HapticMenuHelper.MenuItem> onCreateHapticMenu (View view) {
      if (chatAvailableSenders == null || chatAvailableSenders.length == 0) return new ArrayList<>();

      final int maxCount = 5;
      final boolean needMoreButton = chatAvailableSenders.length > maxCount;
      final int senderButtonsCount = needMoreButton ? maxCount - 1 : chatAvailableSenders.length;
      List<HapticMenuHelper.MenuItem> items = new ArrayList<>(Math.min(chatAvailableSenders.length, maxCount));

      for (int i = 0; i < senderButtonsCount; i++) {
        items.add(0, createHapticSenderItem(R.id.btn_setMsgSender, chatAvailableSenders[i].sender, true, chatAvailableSenders[i].needsPremium && !tdlib.hasPremium()));
      }

      if (needMoreButton) {
        items.add(0, new HapticMenuHelper.MenuItem(R.id.btn_openSendersMenu, Lang.getString(R.string.MoreMessageSenders), R.drawable.baseline_more_horiz_24));
      }

      hideCursorsForInputView();
      return items;
    }

    @Override
    public int getAnchorMode (View view) {
      return MenuMoreWrap.ANCHOR_MODE_CENTER;
    }
  };

  public boolean isMessageFound (TdApi.Message message) {
    if (foundMessageId != null && foundMessageId.getMessageId() == message.id) {
      return true;
    }
    return manager.isMessageFound(message);
  }

  // Search Input Callbacks

  private String lastMessageSearchQuery = "";
  private String lastMembersSearchQuery = "";

  public String getLastMessageSearchQuery () {
    return !StringUtils.isEmpty(previewSearchQuery) ? previewSearchQuery : lastMessageSearchQuery;
  }

  public String getLastMembersSearchQuery () {
    return lastMembersSearchQuery;
  }

  @Override
  protected void onSearchInputChanged (String query) {
    if (searchMode == SEARCH_MODE_MESSAGES) {
      if (!query.equals(lastMessageSearchQuery)) {
        searchChatMessages(query);
      }
      lastMessageSearchQuery = query;
      checkSearchFilteredModeButton(false);
    } else if (searchMode == SEARCH_MODE_USERS) {
      if (!query.equals(lastMembersSearchQuery)) {
        searchChatMembers(query);
      }
      lastMembersSearchQuery = query;
    }
  }

  private void searchChatMessages (final String query) {
    if (chat == null) return;
    if (searchMessagesFilterMode) {
      applyQueryForManagerInFilteredShowMode(query);
    }

    manager.search(chat.id, messageThread, messageTopicId, searchMessagesSender, searchFiltersTdApi[searchMessagesFilterIndex], chat.type.getConstructor() == TdApi.ChatTypeSecret.CONSTRUCTOR, query, foundMessageId);
    foundMessageId = null;
    searchMedia(query);
    manager.getAdapter().checkAllMessages();
  }

  private void searchChatMembers (final String query) {
    searchByUserViewWrapper.search(query);
  }



  private static final int SEARCH_MODE_MESSAGES = 0;
  private static final int SEARCH_MODE_USERS = 1;
  private int searchMode = 0;

  private ChatSearchMembersView searchByUserViewWrapper;
  private boolean isSearchByUserContentVisible;
  private float searchByUserTransformFactor;
  private static final int ANIMATOR_SEARCH_BY_USER = 21;
  private static final int ANIMATOR_SEARCH_NAVIGATION = 22;
  private final BoolAnimator searchByUserTransformAnimator = new BoolAnimator(ANIMATOR_SEARCH_BY_USER, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 200l);
  private final BoolAnimator searchNavigationButtonVisibleAnimator = new BoolAnimator(ANIMATOR_SEARCH_NAVIGATION, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 200l);

  private void showSearchByUserView (boolean show, boolean animated) {
    searchByUserTransformAnimator.setValue(show, animated);
    searchMode = show ? SEARCH_MODE_USERS : SEARCH_MODE_MESSAGES;
    if (show) {
      setSearchInput(getLastMembersSearchQuery());
    } else {
      setSearchInput(getLastMessageSearchQuery());
    }
  }

  private final void setSearchByUserTransformFactor (float factor) {
    if (this.searchByUserTransformFactor != factor) {
      this.searchByUserTransformFactor = factor;
      applySearchByUserTransformFactor(factor);
    }
  }

  private void applySearchByUserTransformFactor (float factor) {
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.setAlpha(factor);
      setSearchContentVisible(factor != 0f);
    }
  }

  private void setSearchContentVisible (boolean isVisible) {
    if (this.isSearchByUserContentVisible != isVisible) {
      this.isSearchByUserContentVisible = isVisible;
      if (searchByUserViewWrapper != null) {
        searchByUserViewWrapper.setVisibility(isVisible ? View.VISIBLE : View.GONE);
      }
    }
  }

  private void showSearchTypeOptions () {
    showOptions(null, searchFilterIds, searchFilterTexts, null, searchFilterIcons, (View v, int id) -> {
      int index = ArrayUtils.indexOf(searchFilterIds, id);
      if (index >= 0) {
        onSetSearchTypeFilter(index);
        searchChatMessages(getLastMessageSearchQuery());
      }
      return true;
    });
  }

  private void setBadgesButtonsTranslationX (float searchFactor, float navVisible) {
    final float translationX = CircleCounterBadgeView.BUTTON_WRAPPER_WIDTH * searchFactor;
    final float translationX2 = CircleCounterBadgeView.BUTTON_WRAPPER_WIDTH * (1f - Math.min(searchFactor, navVisible));

    if (scrollToBottomButtonWrap != null) {
      scrollToBottomButtonWrap.setTranslationX(translationX);
    }
    if (mentionButtonWrap != null) {
      mentionButtonWrap.setTranslationX(translationX);
    }
    if (reactionsButtonWrap != null) {
      reactionsButtonWrap.setTranslationX(translationX);
    }
    if (goToNextFoundMessageButtonBadge != null) {
      goToNextFoundMessageButtonBadge.setTranslationX(translationX2);
    }
    if (goToPrevFoundMessageButtonBadge != null) {
      goToPrevFoundMessageButtonBadge.setTranslationX(translationX2);
    }
  }



  // Search Callbacks

  private TdApi.MessageSender searchMessagesSender = null;
  private int searchMessagesFilterIndex = 0;
  private boolean searchMessagesFilterMode = false;

  private void onSetSearchMessagesSenderId (TdApi.MessageSender sender) {
    searchMessagesSender = sender;
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.setMessageSender(sender);
    }
    if (searchByAvatarView != null && searchByButton != null) {
      searchByAvatarView.setMessageSender(tdlib, sender);
      searchByAvatarView.setVisibility((sender != null && canSearchByUserId()) ? View.VISIBLE : View.GONE);
      searchByButton.setVisibility((sender == null && canSearchByUserId()) ? View.VISIBLE : View.GONE);
    };
    checkSearchFilteredModeButton(false);
  }

  private void onSetSearchTypeFilter (int index) {
    searchMessagesFilterIndex = index;

    if (searchSetTypeFilterButton != null && index < searchFilterIcons.length && index >= 0) {
      searchSetTypeFilterButton.setImageResource(searchFilterIcons[index]);
      searchSetTypeFilterButton.setColorFilter(Theme.getColor(index == 0 ? ColorId.icon : ColorId.iconActive));
    }
    checkSearchFilteredModeButton(false);
  }

  private void toggleSearchFilteredShowMode () {
    onSetSearchFilteredShowMode(!searchMessagesFilterMode);
  }

  public boolean inOnlyFoundMode () {
    return searchMessagesFilterMode;
  }

  private void onSetSearchFilteredShowMode (boolean inSearchMode) {
    // Reopen chat if needed
    if (!inSearchMode && searchMessagesFilterMode) {
      org.thunderdog.challegram.data.Tgx101BlockedSenders.refresh(tdlib, false); // TGx101: «Hide messages from blocked»
      manager.openChat(chat, messageThread, messageTopicId, previewSearchFilter, this, areScheduled, !inPreviewMode && !isInForceTouchMode());
    } else if (inSearchMode && !searchMessagesFilterMode) {
      applyQueryForManagerInFilteredShowMode(getLastMessageSearchQuery());
    }

    searchMessagesFilterMode = inSearchMode;
    if (searchShowOnlyFoundButton != null) {
      searchShowOnlyFoundButton.setColorFilter(Theme.getColor(inSearchMode ? ColorId.iconActive : ColorId.icon));
    }
  }

  public boolean inSearchFilteredShowMode () {
    return searchMessagesFilterMode;
  }

  private void applyQueryForManagerInFilteredShowMode (String query) {
    manager.openSearch(chat, query, searchMessagesSender, searchFiltersTdApi[searchMessagesFilterIndex]);
  }



  // Controller Callbacks

  @Override
  public boolean onBeforeLeaveSearchMode () {
    if (searchMode == SEARCH_MODE_USERS) {
      showSearchByUserView(false, true);
      return false;
    }
    if (previewSearchSender != null) {
      navigateBack();
      return false;
    }
    return true;
  }

  @Override
  protected boolean needHideKeyboardOnTouchBackButton () {
    return searchMode != SEARCH_MODE_USERS;
  }



  // Filter Type Utils

  public static final int MESSAGE_TYPE_UNKNOWN = -1;
  public static final int MESSAGE_TYPE_TEXT = MessagesSearchManagerMiddleware.SearchMessagesFilterTextPolyfill.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_PHOTO = TdApi.SearchMessagesFilterPhoto.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_VIDEO = TdApi.SearchMessagesFilterVideo.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_VOICE = TdApi.SearchMessagesFilterVoiceNote.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_ROUND = TdApi.SearchMessagesFilterVideoNote.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_FILE = TdApi.SearchMessagesFilterDocument.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_MUSIC = TdApi.SearchMessagesFilterAudio.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_GIF = TdApi.SearchMessagesFilterAnimation.CONSTRUCTOR;

  public static int getMessageType (Tdlib tdlib, TdApi.Message msg, TdApi.MessageContent content) {
    try {
      if (content == null) {
        return MESSAGE_TYPE_TEXT;
      }
      if (Td.hasRestriction(msg.restrictionInfo, Settings.instance().needRestrictContent())) {
        return MESSAGE_TYPE_TEXT;
      }
      switch (content.getConstructor()) {
        case TdApi.MessageAnimatedEmoji.CONSTRUCTOR: {
          TdApi.MessageAnimatedEmoji emoji = (TdApi.MessageAnimatedEmoji) content;
          TdApi.MessageContent pendingContent = tdlib.getPendingMessageText(msg.chatId, msg.id);
          if (pendingContent != null) {
            if (pendingContent.getConstructor() == TdApi.MessageAnimatedEmoji.CONSTRUCTOR && !Settings.instance().getNewSetting(Settings.SETTING_FLAG_NO_ANIMATED_EMOJI)) {
              return MESSAGE_TYPE_UNKNOWN;
            } else {
              return MESSAGE_TYPE_TEXT;
            }
          }
          if (Settings.instance().getNewSetting(Settings.SETTING_FLAG_NO_ANIMATED_EMOJI)) {
            return MESSAGE_TYPE_TEXT;
          } else {
            return MESSAGE_TYPE_UNKNOWN;
          }
        }

        case TdApi.MessageText.CONSTRUCTOR: {
          TdApi.MessageContent pendingContent = tdlib.getPendingMessageText(msg.chatId, msg.id);
          if (pendingContent != null && pendingContent.getConstructor() == TdApi.MessageAnimatedEmoji.CONSTRUCTOR) {
            return MESSAGE_TYPE_UNKNOWN;
          }
          return MESSAGE_TYPE_TEXT;
        }
        case TdApi.MessagePhoto.CONSTRUCTOR: {
          return MESSAGE_TYPE_PHOTO;
        }
        case TdApi.MessageVideo.CONSTRUCTOR: {
          return MESSAGE_TYPE_VIDEO;
        }
        case TdApi.MessageAnimation.CONSTRUCTOR: {
          return MESSAGE_TYPE_GIF;
        }
        case TdApi.MessageVideoNote.CONSTRUCTOR: {
          return MESSAGE_TYPE_ROUND;
        }
        case TdApi.MessageVoiceNote.CONSTRUCTOR: {
          return MESSAGE_TYPE_VOICE;
        }
        case TdApi.MessageAudio.CONSTRUCTOR: {
          return MESSAGE_TYPE_MUSIC;
        }
        case TdApi.MessageDocument.CONSTRUCTOR: {
          return MESSAGE_TYPE_FILE;
        }
        default: {
          return MESSAGE_TYPE_UNKNOWN;
        }
      }
    } catch (Throwable t) {
      return MESSAGE_TYPE_UNKNOWN;
    }
  }

  private static int[] searchFilterIds = new int[]{
    R.id.btn_messageSearchFilterAll,
    R.id.btn_messageSearchFilterText,
    R.id.btn_messageSearchFilterPhoto,
    R.id.btn_messageSearchFilterVideo,
    R.id.btn_messageSearchFilterVoice,
    R.id.btn_messageSearchFilterRound,
    R.id.btn_messageSearchFilterFiles,
    R.id.btn_messageSearchFilterMusic,
    R.id.btn_messageSearchFilterGif
  };

  private static final int[] searchFilterIcons = new int[] {
    R.drawable.baseline_filter_variant_remove_24,
    R.drawable.baseline_format_text_24,
    R.drawable.baseline_image_24,
    R.drawable.baseline_videocam_24,
    R.drawable.baseline_mic_24,
    R.drawable.deproko_baseline_msg_video_24,
    R.drawable.baseline_insert_drive_file_24,
    R.drawable.baseline_music_note_24,
    R.drawable.deproko_baseline_gif_filled_24
  };

  private static final String[] searchFilterTexts = new String[] {
    Lang.getString(R.string.MessageSearchFilterAll),
    Lang.getString(R.string.MessageSearchFilterText),
    Lang.getString(R.string.MessageSearchFilterPhoto),
    Lang.getString(R.string.MessageSearchFilterVideo),
    Lang.getString(R.string.MessageSearchFilterVoice),
    Lang.getString(R.string.MessageSearchFilterRound),
    Lang.getString(R.string.MessageSearchFilterFiles),
    Lang.getString(R.string.MessageSearchFilterMusic),
    Lang.getString(R.string.MessageSearchFilterGif)
  };

  private static final TdApi.SearchMessagesFilter[] searchFiltersTdApi = new TdApi.SearchMessagesFilter[] {
    null,
    new MessagesSearchManagerMiddleware.SearchMessagesFilterTextPolyfill(),
    new TdApi.SearchMessagesFilterPhoto(),
    new TdApi.SearchMessagesFilterVideo(),
    new TdApi.SearchMessagesFilterVoiceNote(),
    new TdApi.SearchMessagesFilterVideoNote(),
    new TdApi.SearchMessagesFilterDocument(),
    new TdApi.SearchMessagesFilterAudio(),
    new TdApi.SearchMessagesFilterAnimation()
  };

  // Translate

  TranslationControllerV2.Wrapper translationPopup;

  public void startTranslateMessages (TGMessage message) {
    startTranslateMessages(message, false);
  }

  public void startTranslateMessages (TGMessage message, boolean forcePopup) {
    if (message.translationStyleMode() == Settings.TRANSLATE_MODE_INLINE && !(message instanceof TGMessageBotInfo) && !forcePopup) {
      message.startTranslated();
    } else {
      translationPopup = new TranslationControllerV2.Wrapper(context, tdlib, this);
      translationPopup.setArguments(new TranslationControllerV2.Args(message));
      translationPopup.setClickCallback(message.clickCallback());
      translationPopup.setTextColorSet(TextColorSets.Regular.NORMAL);
      translationPopup.show();
      translationPopup.setDismissListener(popup -> translationPopup = null);
      hideCursorsForInputView();
    }
  }

  /** TGx101 (4PDA request 2026-11-30): the words recognised in a voice or round message, in the translation window */
  private void tgx101TranslateSpoken (String text) {
    final TdApi.FormattedText words = new TdApi.FormattedText(text, new TdApi.TextEntity[0]);
    translationPopup = new TranslationControllerV2.Wrapper(context, tdlib, this);
    translationPopup.setArguments(new TranslationControllerV2.Args(new org.thunderdog.challegram.data.TranslationsManager.Translatable() {
      @Override
      public String getOriginalMessageLanguage () {
        return null;
      }

      @Override
      public TdApi.FormattedText getTextToTranslate () {
        return words;
      }
    }));
    translationPopup.setTextColorSet(TextColorSets.Regular.NORMAL);
    translationPopup.show();
    translationPopup.setDismissListener(popup -> translationPopup = null);
    hideCursorsForInputView();
    org.thunderdog.challegram.Tgx101Diag.mark("translate: the words of a voice / round message, " + text.length() + " chars");
  }

  public void stopTranslateMessages (TGMessage message) {
    message.stopTranslated();
  }

  /**/

  private boolean textInputHasSelection;
  private boolean textFormattingVisible;

  @Override
  public void onInputSelectionChanged (InputView v, int start, int end) {
    if (start == end && v == inputView) tgx101UpdateCalc(v.getText()); // the cursor went to another line
    if (textFormattingLayout != null) {
      textFormattingLayout.onInputViewSelectionChanged(start, end);
    }
  }

  @Override
  public void onInputSelectionExistChanged (InputView v, boolean hasSelection) {
    // TGx101: with the new editing system the own selection bar has the formatting — no «T» in place of the emoji button
    textInputHasSelection = hasSelection && !Settings.instance().useTgx101TextEditor();
    if (!emojiShown) {
      emojiButton.setImageResource(getTargetIcon(true));
    }
  }

  public void onInputSpansChanged (InputView view) {
    if (textFormattingLayout != null) {
      textFormattingLayout.onInputViewSpansChanged();
    }
  }

  private void setTextFormattingLayoutVisible (boolean visible) {
    textFormattingVisible = emojiKeyboardFrameLayout != null && emojiKeyboardFrameLayout.contentView.setTextFormattingLayoutVisible(visible);
  }

  private void closeTextFormattingKeyboard () {
    if (textFormattingVisible && emojiShown) {
      closeEmojiKeyboard();
    }
  }

  public @DrawableRes int getTargetIcon (boolean isMessage) {
    return (textInputHasSelection || (textFormattingVisible && emojiShown)) ? R.drawable.baseline_format_text_24 : EmojiLayout.getTargetIcon(isMessage);
  }

  @Override
  protected void onCreatePopupLayout (PopupLayout popupLayout) {
    hideCursorsForInputView();
  }

  public void hideCursorsForInputView () {
    if (inputView != null) {
      inputView.hideSelectionCursors();
    }
  }

  /* * */


  private ArrayList<InlineResult<?>> stickerSuggestionItems;
  private boolean canShowEmojiSuggestions;
  private boolean isStickerSuggestionsTemporarilyHidden;

  public void showStickerSuggestions (@Nullable ArrayList<TGStickerObj> stickers, boolean isMore) {
    ArrayList<InlineResult<?>> items;
    if (stickers != null) {
      items = new ArrayList<>(stickers.size());
      for (TGStickerObj sticker : stickers) {
        items.add(new InlineResultSticker(context, tdlib, "x", new TdApi.InlineQueryResultSticker("x", sticker.getSticker())));
      }
    } else {
      items = null;
    }

    if (!isMore) {
      stickerSuggestionItems = items;
      context.showInlineResults(this, tdlib, items, true, null, getInlineResultsStickerScrollListener(), getInlineResultsStickerMovementsCallback());
    } else {
      // (user 2026-12-22): with no stickers of one's own for the smiley the first answer is empty, nothing was shown — and
      // those found on the server were added to a list that wasn't there: no suggestions at all
      if (items != null && !items.isEmpty() && !isStickerSuggestionsTemporarilyHidden && (stickerSuggestionItems == null || stickerSuggestionItems.isEmpty())) {
        stickerSuggestionItems = items;
        context.showInlineResults(this, tdlib, items, true, null, getInlineResultsStickerScrollListener(), getInlineResultsStickerMovementsCallback());
        return;
      }
      InlineResultsWrap shown = context.getInlineResultsView();
      if (items != null && stickerSuggestionItems != null && (shown == null || shown.getCurrentItems() != stickerSuggestionItems)) {
        stickerSuggestionItems.addAll(items); // the shown list is this same one: it adds them itself
      }
      context.addInlineResults(this, items, null, getInlineResultsStickerScrollListener(), getInlineResultsStickerMovementsCallback());
    }
  }

  private String lastFoundByEmoji;
  private boolean needSkipMoreEmojiSuggestions;

  public void showEmojiSuggestions (@Nullable ArrayList<TGStickerObj> stickers, String foundByEmoji,  boolean isMore) {
    if (StringUtils.equalsOrBothEmpty(lastFoundByEmoji, foundByEmoji)) {
      if (!isMore || needSkipMoreEmojiSuggestions) {
        if (context.hasEmojiSuggestions()) {
          if (isFocused() && pagerScrollOffset < 1f) {
            context.setEmojiSuggestionsVisible(true);
          }
          canShowEmojiSuggestions = true;
        }
        return;
      }
      needSkipMoreEmojiSuggestions = true;
    } else {
      lastFoundByEmoji = foundByEmoji;
      needSkipMoreEmojiSuggestions = false;
    }

    if (stickers == null || stickers.isEmpty()) {
      if (!isMore) {
        context.setEmojiSuggestions(this, null, getInlineEmojiStickerScrollListener(), this::notifyChoosingEmoji);
        context().setEmojiSuggestionsVisible(false);
        canShowEmojiSuggestions = false;
      }
      return;
    }

    if (isMore && context.hasEmojiSuggestions() && context.isEmojiSuggestionsVisible()) {
      context.addEmojiSuggestions(this, stickers);
    } else {
      context.setEmojiSuggestions(this, stickers, getInlineEmojiStickerScrollListener(), this::notifyChoosingEmoji);
    }
    if (isFocused() && pagerScrollOffset < 1f) {
      context.setEmojiSuggestionsVisible(true);
    }

    canShowEmojiSuggestions = true;
  }

  private void showStickersSuggestionsIfTemporarilyHidden () {
    if (isStickerSuggestionsTemporarilyHidden && stickerSuggestionItems != null) {
      isStickerSuggestionsTemporarilyHidden = false;
      context.showInlineResults(this, tdlib, stickerSuggestionItems, true, null, getInlineResultsStickerScrollListener(), getInlineResultsStickerMovementsCallback());
    }
  }

  private void hideStickersSuggestionsTemporarily () {
    isStickerSuggestionsTemporarilyHidden = true;
    context.showInlineResults(this, tdlib, null, true, null);
  }

  private void showEmojiSuggestionsIfTemporarilyHidden () {
    if (canShowEmojiSuggestions) {
      context().setEmojiSuggestionsVisible(true);
    }
  }

  private void hideEmojiSuggestionsTemporarily () {
    context().setEmojiSuggestionsVisible(false);
  }

  private void hideEmojiAndStickerSuggestionsFinally () {
    onHideEmojiAndStickerSuggestionsFinally();
    context.showInlineResults(this, tdlib, null, false, null);
  }

  public void onHideEmojiAndStickerSuggestionsFinally () {
    canShowEmojiSuggestions = false;
    stickerSuggestionItems = null;
    hideEmojiSuggestionsTemporarily();
  }

  private StickerSmallView.StickerMovementCallback getInlineResultsStickerMovementsCallback () {
    return new StickerSmallView.StickerMovementCallback() {
      @Override
      public boolean onStickerClick (StickerSmallView view, View clickView, TGStickerObj sticker, boolean isMenuClick, TdApi.MessageSendOptions sendOptions) {
        if (onSendStickerSuggestion(clickView, sticker, sendOptions)) {
          hideEmojiAndStickerSuggestionsFinally();
          return true;
        }

        return false;
      }

      @Override
      public long getStickerOutputChatId () {
        return getOutputChatId();
      }

      @Override
      public void setStickerPressed (StickerSmallView view, TGStickerObj sticker, boolean isPressed) {
        InlineResultsWrap inlineResultsWrap = context.getInlineResultsView();
        if (inlineResultsWrap != null) {
          inlineResultsWrap.setStickerPressed(view, sticker, isPressed);
        }
      }

      @Override
      public boolean canFindChildViewUnder (StickerSmallView view, int recyclerX, int recyclerY) {
        return true;
      }

      @Override
      public boolean needsLongDelay (StickerSmallView view) {
        return true;
      }

      @Override
      public int getStickersListTop () {
        return -getInputOffset(false);
      }

      @Override
      public int getViewportHeight () {
        return getStickerSuggestionPreviewViewportHeight();
      }

      @Override
      public void onStickerPreviewOpened (StickerSmallView view, TGStickerObj sticker) {
        notifyChoosingEmoji(EmojiMediaType.STICKER, stickerPreviewIsVisible = true);
      }

      @Override
      public void onStickerPreviewChanged (StickerSmallView view, TGStickerObj otherOrThisSticker) {
        notifyChoosingEmoji(EmojiMediaType.STICKER, stickerPreviewIsVisible = true);
      }

      @Override
      public void onStickerPreviewClosed (StickerSmallView view, TGStickerObj thisSticker) {
        notifyChoosingEmoji(EmojiMediaType.STICKER, stickerPreviewIsVisible = false);
      }
    };
  }

  private int suggestionXDiff = 0;
  private int suggestionYDiff = 0;
  private boolean stickerPreviewIsVisible;

  private RecyclerView.OnScrollListener getInlineResultsStickerScrollListener () {
    suggestionYDiff = 0;
    return new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        if (dy == 0) return;
        suggestionYDiff = recyclerView.computeVerticalScrollOffset();
        notifyChoosingEmoji(EmojiMediaType.STICKER, true);
      }
    };
  }

  private RecyclerView.OnScrollListener getInlineEmojiStickerScrollListener () {
    suggestionYDiff = 0;
    return new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        if (dx == 0) return;
        suggestionXDiff = recyclerView.computeHorizontalScrollOffset();
        notifyChoosingEmoji(EmojiMediaType.EMOJI, true);
      }
    };
  }

  @Override
  public boolean onSendStickerSuggestion (View view, TGStickerObj sticker, TdApi.MessageSendOptions initialSendOptions) {
    if (lastJunkTime == 0l || SystemClock.uptimeMillis() - lastJunkTime >= JUNK_MINIMUM_DELAY) {
      if (sticker.isCustomEmoji()) {
        inputView.onCustomEmojiSelected(sticker, true);
        return true;
      }
      if (showGifRestriction(view))
        return false;
      pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
        if (sendSticker(view, sticker.getSticker(), sticker.getFoundByEmoji(), true, modifiedSendOptions)) {
          lastJunkTime = SystemClock.uptimeMillis();
          inputView.setInput("", false, true);
        }
      });
      return true;
    }
    return false;
  }

  @Override
  public int getStickerSuggestionsTop (boolean isEmoji) {
    View v = context().getEmojiSuggestionsView();
    return v != null ? Views.getLocationInWindow(v)[1] : 0;
  }

  @Override
  public int getStickerSuggestionPreviewViewportHeight () {
    return HeaderView.getSize(true) + messagesView.getMeasuredHeight();
  }

  @Override
  public long getCurrentChatId () {
    return getChatId();
  }

  private void checkAttachedFiles (boolean animated) {
    final boolean hasAttachedFiles = hasAttachedFiles();

    if (attachedFiles != null) {
      attachedFiles.setHidden(!hasAttachedFiles, animated);
    }
    if (bottomWrap != null) { // the hairline under the files' strip follows it (its animation redraws it, updateReplyView)
      bottomWrap.invalidate();
    }

    setCustomCaptionPlaceholder(hasAttachedFiles ? Lang.getString(R.string.Caption) : null);
    if (inputView != null) {
      inputView.getInlineSearchContext().setIsCaption(hasAttachedFiles);
      checkSendButton(animated);
    }
    if (emojiLayout != null) {
      emojiLayout.setAllowMedia(!hasAttachedFiles);
    }
  }

  private float getAttachedFilesOffset () {
    return attachedFilesLastHeight * (1f - getSearchTransformFactor()) * (attachedFiles != null ? attachedFiles.getVisibleFactor() : 0f);
  }

  public boolean hasAttachedFiles () {
    return !needHideAttachedFiles() && attachedFiles != null && attachedFiles.isDisplayingItems();
  }

  private void discardAttachedFiles (boolean animated) {
    if (attachedFiles != null) {
      attachedFiles.showItems(this, null, false, null, null, null, !isFocused());
      checkAttachedFiles(animated);
    }
  }

  private boolean needHideAttachedFiles () {
    return inSearchMode() || isEditingMessage();
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (attachedFiles != null) {
      attachedFiles.getThemeProvider().onThemeColorsChanged(areTemp);
    }
  }

  private InlineResultsWrap attachedFiles;
  private CustomItemAnimator attachedFilesAnimator;
  private ClickHelper.Delegate attachedFilesClickHelperDelegate;
  private int attachedFilesLastHeight;

  private ClickHelper.Delegate getAttachedFilesClickHelperDelegate () {
    if (attachedFilesClickHelperDelegate == null) {
      attachedFilesClickHelperDelegate = new ClickHelper.Delegate() {
        @Override
        public boolean needClickAt (View view, float x, float y) {
          return true;
        }

        @Override
        public void onClickAt (View view, float x, float y) {
          if (x < view.getMeasuredWidth() - Screen.dp(36)) {
            return;
          }

          Object tag = view.getTag();
          if (tag instanceof InlineResult<?>) {
            if (attachedFiles.getRecyclerView().getItemAnimator() == null) {
              attachedFiles.getRecyclerView().setItemAnimator(attachedFilesAnimator);
            }

            attachedFiles.removeItem((InlineResult<?>) tag);
            scheduleRemoveAttachedFilesAnimator();
            checkAttachedFiles(true);
          }
        }
      };
    }
    return attachedFilesClickHelperDelegate;
  }

  private Runnable attachedFilesAnimatorRemoveRunnable;

  private void scheduleRemoveAttachedFilesAnimator () {
    if (attachedFilesAnimatorRemoveRunnable != null) {
      UI.cancel(attachedFilesAnimatorRemoveRunnable);
    }
    attachedFilesAnimatorRemoveRunnable = this::removeAttachedFilesAnimator;
    UI.post(attachedFilesAnimatorRemoveRunnable, 500);
  }

  private void removeAttachedFilesAnimator () {
    attachedFilesAnimatorRemoveRunnable = null;
    final RecyclerView recyclerView = attachedFiles.getRecyclerView();
    if (recyclerView.getItemAnimator() != null && recyclerView.getItemAnimator().isRunning()) {
      scheduleRemoveAttachedFilesAnimator();
      return;
    }
    recyclerView.setItemAnimator(null);
  }

  public void setFilesToAttach (ArrayList<InlineResult<?>> results, boolean needShowKeyboard) {
    if (results == null || results.isEmpty()) {
      discardAttachedFiles(true);
      return;
    }

    for (InlineResult<?> result : results) {
      if (result instanceof InlineResultCommon) {
        ((InlineResultCommon) result).setNeedCloseButton(true);
        ((InlineResultCommon) result).setClickHelper(new ClickHelper(getAttachedFilesClickHelperDelegate()));
        ((InlineResultCommon) result).rebuildLayout();
      }
    }

    if (attachedFiles == null) {
      attachedFiles = new InlineResultsWrap(context) {
        // (vivo video 2026-12-18 22:21 «фото пропадают до сих пор», journal: swipes on the strip moved nothing): the files'
        // strip took every swipe though it had nothing to scroll — the chat under it couldn't be brought out. A vertical drag
        // the strip can't use goes to the chat, as if the strip weren't there; taps and the crosses stay the strip's
        private boolean tgx101ToChat;
        private float tgx101DownX, tgx101DownY;
        private long tgx101DownTime;
        private final int[] tgx101ChatLoc = new int[2];

        private void tgx101FeedChat (MotionEvent e, int action, float rawX, float rawY) {
          messagesView.getLocationOnScreen(tgx101ChatLoc);
          MotionEvent m = MotionEvent.obtain(tgx101DownTime, e.getEventTime(), action, rawX - tgx101ChatLoc[0], rawY - tgx101ChatLoc[1], e.getMetaState());
          messagesView.dispatchTouchEvent(m);
          m.recycle();
        }

        @Override
        public boolean dispatchTouchEvent (MotionEvent e) {
          if (!floatingLook || messagesView == null) return super.dispatchTouchEvent(e);
          boolean rowTap = !tgx101ToChat && tgx101RowTap(e);
          switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
              tgx101ToChat = false;
              tgx101DownX = e.getRawX();
              tgx101DownY = e.getRawY();
              tgx101DownTime = e.getDownTime();
              break;
            case MotionEvent.ACTION_MOVE:
              if (!tgx101ToChat) {
                float dx = e.getRawX() - tgx101DownX, dy = e.getRawY() - tgx101DownY;
                if (Math.abs(dy) > Screen.getTouchSlop() && Math.abs(dy) > Math.abs(dx) && (tgx101Folded() || !getRecyclerView().canScrollVertically(dy > 0 ? -1 : 1))) {
                  tgx101ToChat = true;
                  MotionEvent cancel = MotionEvent.obtain(e);
                  cancel.setAction(MotionEvent.ACTION_CANCEL);
                  super.dispatchTouchEvent(cancel);
                  cancel.recycle();
                  tgx101FeedChat(e, MotionEvent.ACTION_DOWN, tgx101DownX, tgx101DownY);
                  org.thunderdog.challegram.Tgx101Diag.mark("attached files: a swipe on the strip goes to the chat (" + Math.round(dy) + "px)");
                }
              }
              break;
          }
          if (tgx101ToChat) {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
              tgx101FeedChat(e, action, e.getRawX(), e.getRawY());
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) tgx101ToChat = false;
            return true;
          }
          if (rowTap) {
            // the tap opened or folded the strip: the file under it isn't pressed
            MotionEvent cancel = MotionEvent.obtain(e);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
            return true;
          }
          boolean handled = super.dispatchTouchEvent(e);
          if (!handled && e.getActionMasked() == MotionEvent.ACTION_DOWN && getVisibleFactor() > 0f) {
            // (vivo video 2026-12-18 22:21, journal «file touch: caught» under the strip): a touch on the strip's drawn part fell
            // through to the photo under it — it pressed the photo and the strip went see-through for a few frames. What is
            // drawn as the strip keeps its touches; a drag from there goes to the chat above
            int drawnTop = getRecyclerView().getTop() + Math.round(getRecyclerView().getTranslationY()) + detectRecyclerTopEdge();
            if (e.getY() >= drawnTop) {
              org.thunderdog.challegram.Tgx101Diag.mark("attached files: a touch on the strip kept from the chat under it (at " + Math.round(e.getY()) + ", strip from " + drawnTop + ")");
              return true;
            }
          }
          return handled;
        }

        private int checkTopEdge (int top) {
          // (user 2026-12-18, the files' strip folds to one row): with the floating field the chat is lifted by the strip's
          // height at rest (tgx101RestHeight) — opened over the chat it doesn't move the chat
          int height = floatingLook ? tgx101RestHeight() : Math.min(getHeightLimit(), Math.max(getMinItemsHeight(), getRecyclerView().getMeasuredHeight() - top));
          if (attachedFilesLastHeight != height) {
            attachedFilesLastHeight = height;
            UI.post(MessagesController.this::updateReplyView);
          }
          return top;
        }

        @Override
        public int detectRecyclerTopEdge () {
          final RecyclerView recyclerView = getRecyclerView();
          final LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
          int i = manager.findFirstVisibleItemPosition();
          if (i != 0) {
            return checkTopEdge(0);
          }

          int topA = 0;
          if (i == 0) {
            View view = manager.findViewByPosition(0);
            if (view != null) {
              topA = view.getMeasuredHeight();
              topA += view.getTop();
            }
          }

          int top = recyclerView.getMeasuredHeight();
          for (int a = 0; a < recyclerView.getChildCount(); a++) {
            View view = recyclerView.getChildAt(a);
            if (view instanceof ShadowView) {
              continue;
            }
            top = Math.min(top, (int) (view.getTop() + view.getTranslationY() + (view.getMeasuredHeight() * (1f - view.getAlpha()))));
          }
          return checkTopEdge(Math.min(top, topA));

        }

        @Override
        public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
          super.onFactorChanged(id, factor, fraction, callee);
          updateReplyView();
          // Attached files stay on the screen once a search or an edit stops hiding them
          if (factor == 0f && !isDisplayingItems()) {
            if (getParent() != null) {
              context.removeFromRoot(this);
            }
          } else {
            if (getParent() == null) {
              context.addToRoot(this, false);
            }
          }
        }
      };
      if (floatingLook) { // user 2026-10-07 11:47 «А должно быть так»: the attached file is one capsule with the input, like a reply
        attachedFiles.tgx101SetCapsule(Screen.dp(FLOATING_INPUT_SIDE), Screen.dp(FLOATING_INPUT_RADIUS));
        attachedFiles.tgx101SetCollapsible(true);
        attachedFiles.tgx101SetCapsuleAlpha(() -> tgx101FieldAlpha(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S));
        final FloatingBlur filesBlur = new FloatingBlur();
        attachedFiles.tgx101SetGlass(filesBlur::draw);
      }
      attachedFilesAnimator = new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 150L);
      attachedFiles.getRecyclerView().setItemAnimator(null);
      attachedFiles.setListener(new InlineResultsWrap.PickListener() {});
    }

    if (attachedFiles.getParent() == null) {
      context().addToRoot(attachedFiles, false);
    }

    attachedFiles.showItems(this, results, false, null, null, null, needHideAttachedFiles());
    checkAttachedFiles(true);
    if (inputView != null && needShowKeyboard) {
      showKeyboard();
    }
  }
}
