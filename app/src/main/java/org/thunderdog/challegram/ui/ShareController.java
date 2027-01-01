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
 * File created on 20/07/2017
 */
package org.thunderdog.challegram.ui;

import android.os.Build;

import android.animation.Animator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.Interpolator;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.IntRange;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.collection.LongSparseArray;
import androidx.collection.SparseArrayCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.attach.GridSpacingItemDecoration;
import org.thunderdog.challegram.component.chat.EmojiToneHelper;
import org.thunderdog.challegram.component.chat.InputView;
import org.thunderdog.challegram.component.dialogs.SearchManager;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.InlineResult;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGFoundChat;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.HeaderButton;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MenuMoreWrap;
import org.thunderdog.challegram.navigation.TelegramViewController;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.ChatListListener;
import org.thunderdog.challegram.telegram.RightId;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibChatList;
import org.thunderdog.challegram.telegram.TdlibChatListSlice;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.TGMimeType;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.AppContext;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.HapticMenuHelper;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.v.RtlGridLayoutManager;
import org.thunderdog.challegram.widget.BaseView;
import org.thunderdog.challegram.widget.CustomImageView;
import org.thunderdog.challegram.widget.EmojiLayout;
import org.thunderdog.challegram.widget.FillingSpace;
import org.thunderdog.challegram.widget.ForceTouchView;
import org.thunderdog.challegram.widget.KeyboardFrameLayout;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.SeparatorView;
import org.thunderdog.challegram.widget.TextFormattingLayout;
import org.thunderdog.challegram.widget.VerticalChatView;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.SingleViewProvider;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.FileUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.collection.LongList;
import me.vkryl.core.collection.LongSet;
import me.vkryl.core.lambda.Filter;
import me.vkryl.core.lambda.RunnableBool;
import me.vkryl.core.lambda.RunnableData;
import tgx.td.ChatId;
import tgx.td.ChatPosition;
import tgx.td.Td;

public class ShareController extends TelegramViewController<ShareController.Args> implements
  FactorAnimator.Target, Runnable, PopupLayout.PopupHeightProvider,
  View.OnClickListener, Menu, PopupLayout.TouchSectionProvider,
  EmojiLayout.Listener, BaseView.ActionListProvider, EmojiToneHelper.Delegate,
  ChatListListener, Filter<TdApi.Chat>, InputView.SelectionChangeListener {
  private static final int MODE_MESSAGES = 0;
  private static final int MODE_TEXT = 1;

  /** the quote as a block quote, then the comment on its own line under it */
  private static TdApi.FormattedText tgx101QuoteWithComment (TdApi.FormattedText quote, @Nullable TdApi.FormattedText comment) {
    String quoteText = quote.text.trim();
    int lead = quote.text.indexOf(quoteText);
    java.util.List<TdApi.TextEntity> entities = new java.util.ArrayList<>();
    entities.add(new TdApi.TextEntity(0, quoteText.length(), new TdApi.TextEntityTypeBlockQuote()));
    if (quote.entities != null) {
      for (TdApi.TextEntity e : quote.entities) {
        if (e.type instanceof TdApi.TextEntityTypeBlockQuote || e.type instanceof TdApi.TextEntityTypeExpandableBlockQuote) continue;
        int start = Math.max(0, e.offset - lead), end = Math.min(quoteText.length(), e.offset - lead + e.length);
        if (end > start) entities.add(new TdApi.TextEntity(start, end - start, e.type));
      }
    }
    StringBuilder text = new StringBuilder(quoteText);
    if (comment != null && !Td.isEmpty(comment)) {
      text.append('\n');
      int shift = text.length();
      text.append(comment.text);
      if (comment.entities != null) {
        for (TdApi.TextEntity e : comment.entities) entities.add(new TdApi.TextEntity(e.offset + shift, e.length, e.type));
      }
    }
    return new TdApi.FormattedText(text.toString(), entities.toArray(new TdApi.TextEntity[0]));
  }

  /** opens the chat picker sending the text as a quote, with the comment field under it */
  public static void tgx101ShareAsQuote (ViewController<?> context, TdApi.FormattedText quote) {
    tgx101ShareAsQuote(context, quote, null);
  }

  /** @param after once a chat was chosen, as after a forward; not when the window was closed */
  public static void tgx101ShareAsQuote (ViewController<?> context, TdApi.FormattedText quote, @Nullable Runnable after) {
    if (quote == null || StringUtils.isEmpty(quote.text.trim())) return;
    ShareController c = new ShareController(context.context(), context.tdlib());
    Args args = new Args(quote);
    args.tgx101Quote = true;
    args.setAfter(after);
    c.setArguments(args);
    c.show();
  }

  /** a song without a message (the profile's music): sent as the song, by its file in Telegram — nothing is uploaded again */
  public static void tgx101ShareSong (ViewController<?> context, TdApi.Audio audio) {
    ShareController c = new ShareController(context.context(), context.tdlib());
    Args args = new Args(TD.toInputMessageContent(audio));
    args.tgx101Song = audio;
    c.setArguments(args);
    c.show();
  }

  private static final int MODE_GAME = 2;
  private static final int MODE_FILES = 3;
  private static final int MODE_CONTACT = 4;
  private static final int MODE_STICKER = 5;
  private static final int MODE_CUSTOM = 6;
  private static final int MODE_CUSTOM_CONTENT = 7;
  private static final int MODE_TELEGRAM_FILES = 8;

  public interface ShareProviderDelegate {
    void generateFunctionsForChat (long chatId, @Nullable TdApi.MessageTopic topicId, TdApi.Chat chat, TdApi.MessageSendOptions sendOptions, ArrayList<TdApi.Function<?>> functions);
    CharSequence generateErrorMessageForChat (long chatId);
    /** TGx101: what is shared, for the line over the opened chat's field */
    default @Nullable String tgx101Preview () { return null; }
  }

  public static class FileInfo {
    public final String path, mimeType;

    public FileInfo (String path, String mimeType) {
      this.path = path;
      this.mimeType = mimeType;
    }
  }

  public static class Args {
    private final int mode;

    private TdApi.ChatList chatList;
    private TdApi.Message[] messages;
    private long messageThreadId;

    private TdApi.FormattedText text;

    private String shareText, shareButtonText;
    private CharSequence exportText;

    private TdApi.Game game;
    private long botUserId;
    private TdApi.Message botMessage;
    private boolean withUserScore;

    private TdApi.InputMessageContent customContent;

    private FileInfo[] files;

    private TdApi.User contactUser;

    private TdApi.Sticker sticker;

    private boolean needOpenChat;

    private boolean allowCopyLink;

    private boolean disallowReply;
    /** TGx101 (user 2026-10-20 «скопировать чужой текст как цитату, без имени, а внизу — мой комментарий»): the text
     * goes as a block quote and the comment under it — one message */
    public boolean tgx101Quote;
    private @Nullable TdApi.Audio tgx101Song; // for other apps: its file, once it is on the phone

    private ShareProviderDelegate customDelegate;

    private Runnable after;

    private TdApi.MessageSendOptions defaultSendOptions;

    public Args (TdApi.Message message) {
      this(new TdApi.Message[]{message});
    }

    public Args (TdApi.Message[] messages) {
      this.mode = MODE_MESSAGES;
      this.messages = messages;
    }

    public Args (TdApi.InputMessageContent content) {
      this.mode = MODE_CUSTOM_CONTENT;
      this.customContent = content;
    }

    public Args (String text) {
      this(new TdApi.FormattedText(text, new TdApi.TextEntity[0]));
    }

    public Args (TdApi.FormattedText text) {
      this.mode = MODE_TEXT;
      this.text = text;
    }

    public Args (TdApi.Game game, long botUserId, TdApi.Message message, boolean withUserScore) {
      this.mode = MODE_GAME;
      this.game = game;
      this.botUserId = botUserId;
      this.botMessage = message;
      this.withUserScore = withUserScore;
    }

    public Args (File file, String mimeType) {
      this(file.getPath(), mimeType);
    }

    public Args (String filePath, String mimeType) {
      this(new FileInfo[] {new FileInfo(filePath, mimeType)});
    }

    public Args (FileInfo[] files) {
      this.mode = MODE_FILES;
      this.files = files;
    }

    public Args (TdApi.User contactUser) {
      this.mode = MODE_CONTACT;
      this.contactUser = contactUser;
    }

    public Args (TdApi.Sticker sticker) {
      if (Td.customEmojiId(sticker) != 0) {
        this.mode = MODE_TEXT;
        this.text = TD.toSingleEmojiText(sticker);
      } else {
        this.mode = MODE_STICKER;
        this.sticker = sticker;
      }
    }

    public Args (ShareProviderDelegate delegate) {
      this.mode = MODE_CUSTOM;
      this.customDelegate = delegate;
    }

    private MediaItem[] telegramFiles;
    private CharSequence telegramCaption, telegramExportCaption;

    public Args (MediaItem file, CharSequence caption, CharSequence exportCaption) {
      this(new MediaItem[] {file}, caption, exportCaption);
    }

    public Args (MediaItem[] files, CharSequence caption, CharSequence exportCaption) {
      this.mode = MODE_TELEGRAM_FILES;
      this.telegramFiles = files;
      this.telegramCaption = caption;
      this.telegramExportCaption = exportCaption;
    }

    public Args setExport (CharSequence exportText) {
      this.exportText = exportText;
      return this;
    }

    public Args setDisallowReply (boolean disallowReply) {
      this.disallowReply = disallowReply;
      return this;
    }

    public Args setShare (@NonNull String shareText, @Nullable String shareButtonText) {
      this.shareText = shareText;
      this.shareButtonText = shareButtonText;
      return this;
    }

    public Args setDefaultSendOptions (@Nullable TdApi.MessageSendOptions defaultSendOptions) {
      this.defaultSendOptions = defaultSendOptions;
      return this;
    }

    public Args setAllowCopyLink (boolean allowCopyLink) {
      this.allowCopyLink = allowCopyLink;
      return this;
    }

    private @StringRes int copyLinkActionNameRes;
    private Runnable copyLinkAction;

    public Args setCustomCopyLinkAction (@StringRes int copyLinkActionName, Runnable runnable) {
      this.copyLinkActionNameRes = copyLinkActionName;
      this.copyLinkAction = runnable;
      return this;
    }

    public Args setAfter (Runnable after) {
      this.after = after;
      return this;
    }

    private @Nullable me.vkryl.core.lambda.RunnableData<TdApi.FormattedText> tgx101CommentSink;

    /** TGx101: the comment isn't sent — it is handed over (a caption for what opens next) */
    public Args setTgx101CommentSink (@Nullable me.vkryl.core.lambda.RunnableData<TdApi.FormattedText> sink) {
      this.tgx101CommentSink = sink;
      return this;
    }

    private boolean tgx101FromOutside;

    /** TGx101: shared from another app — the sheet shows the account's avatar, which switches the account */
    public Args setTgx101FromOutside () {
      this.tgx101FromOutside = true;
      return this;
    }

    public Args setNeedOpenChat (boolean needOpenChat) {
      this.needOpenChat = needOpenChat;
      return this;
    }

    public Args setMessageThreadId (long messageThreadId) {
      this.messageThreadId = messageThreadId;
      return this;
    }
  }

  public ShareController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private int mode;
  private TdApi.ChatList displayingChatList;

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.SendTo);
  }

  @Override
  protected int getHeaderTextColorId () {
    return ColorId.text;
  }

  @Override
  protected int getHeaderColorId () {
    return ColorId.filling;
  }

  @Override
  protected int getHeaderIconColorId () {
    return ColorId.icon;
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_CLOSE;
  }

  private TdApi.MessageProperties[] messageProperties;

  @Override
  public void setArguments (Args args) {
    super.setArguments(args);
    this.mode = args.mode;
    this.displayingChatList = args.chatList != null ? args.chatList : ChatPosition.CHAT_LIST_MAIN;
  }

  @Override
  public int getId () {
    return R.id.controller_share;
  }

  @Override
  protected int getMenuId () {
    return R.id.menu_search;
  }

  private int getMenuItemCount () {
    int count = 1;
    if (canExportContent()) {
      count++;
    }
    return count;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_search) {
      // (user 2026-12-17 «и где меню три точки?», «не справа, а слева — сразу слева от кнопки поделиться»): ⋮ — «Change
      // order», «Reset order»
      if (TD.isChatListMain(displayingChatList) && !tgx101ListMode()) { // (the order comes later than the header)
        header.addMoreButton(menu, this, getHeaderIconColorId());
      }
      if (canCopyLink()) {
        header.addButton(menu, R.id.menu_btn_copy, getHeaderIconColorId(), this, R.drawable.baseline_link_24, Screen.dp(49f), R.drawable.bg_btn_header);
      }
      int exportState = getExportContentState();
      if (exportState != EXPORT_NONE) {
        header.addButton(menu, R.id.menu_btn_forward, getHeaderIconColorId(), this, R.drawable.tgx101_share_links_24, Screen.dp(49f), R.drawable.bg_btn_header);
      }
      if (tgx101ShowAccountAvatar()) {
        tgx101AddAccountAvatar(header, menu);
      }
      // (user 2026-12-20 «вернуть как было кнопку поиска (лупу) наверх — освободить место снизу»): the lens is the header's
      // again (the list has its own search at the bottom)
      if (!tgx101ListMode()) {
        header.addSearchButton(menu, this, getHeaderIconColorId()).setTouchDownListener((v, e) -> {
          resetTopEnsuredState();
          hideSoftwareKeyboard();
        });
      }
      // the order mode's «Done», in place of the buttons while it is on
      android.widget.TextView orderDone = new android.widget.TextView(context());
      orderDone.setId(R.id.btn_tgx101ShareOrderDone);
      orderDone.setText(Lang.getString(R.string.Tgx101ShareSearchDone));
      orderDone.setTextColor(Theme.getColor(ColorId.textLink));
      orderDone.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16f);
      orderDone.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
      orderDone.setGravity(Gravity.CENTER);
      orderDone.setPadding(Screen.dp(14f), 0, Screen.dp(16f), 0);
      orderDone.setBackgroundResource(R.drawable.bg_btn_header);
      orderDone.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
      orderDone.setVisibility(tgx101ReorderMode ? View.VISIBLE : View.GONE);
      orderDone.setOnClickListener(v -> tgx101SetReorderMode(false));
      // «Reset»: the order of the first rows the user dragged is forgotten, the sheet sorts them by itself again
      // (vivo 20:45: «Сбросить» and «Готово» squeezed the title and the hint) — an icon, as the ⋮ menu's own item
      android.widget.ImageView orderReset = new android.widget.ImageView(context());
      orderReset.setId(R.id.btn_tgx101ShareOrderReset);
      orderReset.setImageResource(R.drawable.baseline_history_24);
      orderReset.setColorFilter(Theme.getColor(ColorId.textNegative));
      orderReset.setScaleType(android.widget.ImageView.ScaleType.CENTER);
      orderReset.setContentDescription(Lang.getString(R.string.Tgx101ShareOrderReset));
      orderReset.setBackgroundResource(R.drawable.bg_btn_header);
      orderReset.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(44f), ViewGroup.LayoutParams.MATCH_PARENT));
      orderReset.setVisibility(View.GONE);
      orderReset.setOnClickListener(v -> tgx101AskResetOrder());
      header.addButton(menu, orderReset);
      header.addButton(menu, orderDone);
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, this);
      if (TGX101_GRID_SEARCH && !tgx101ListMode()) {
        // (mockup «выбор в поиске»): «Done» ends the search; the ticks stay, the picked ones go to the grid's front
        android.widget.TextView done = new android.widget.TextView(context());
        done.setId(R.id.btn_tgx101ShareSearchDone);
        done.setText(Lang.getString(R.string.Tgx101ShareSearchDone));
        done.setTextColor(Theme.getColor(ColorId.textLink));
        done.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16f);
        done.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
        done.setGravity(Gravity.CENTER);
        done.setPadding(Screen.dp(10f), 0, Screen.dp(14f), 0);
        done.setBackgroundResource(R.drawable.bg_btn_header);
        done.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        done.setOnClickListener(v -> {
          org.thunderdog.challegram.Tgx101Diag.mark("share search: done, " + tgx101SearchPicked.size() + " picked");
          closeSearchMode(null);
        });
        header.addButton(menu, done);
      }
    }
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    // TGx101 (2026-12-31): the open «As is» menu goes first — «back» asked about closing the whole window over it
    if (!fromTop && tgx101ForwardMenu != null && tgx101ForwardMenu.isShowing()) {
      if (commit) tgx101ForwardMenu.dismiss();
      return true;
    }
    if (tgx101List != null && tgx101List.wantsBack()) {
      if (commit) tgx101List.onBackPressed(); // the list's emoji panel, then its search go first
      return true;
    }
    if (tgx101BSearch) {
      if (commit) tgx101CloseRowSearch();
      return true;
    }
    if (tgx101ReorderMode) {
      if (commit) tgx101SetReorderMode(false);
      return true;
    }
    if (inSearchMode()) {
      if (commit) {
        closeSearchMode(null);
      }
      return true;
    }
    if (emojiShown) {
      if (commit) {
        forceCloseEmojiKeyboard();
      }
      return true;
    }
    // (user 2026-10-20 «если открыть поле ввода и клавиатуру, то экран сворачивается при жесте назад»): back hides the
    // keyboard first, as everywhere else
    // (user 2026-12-17 «клавиатура должна стоять на месте»): the ✕ with chats ticked asks at once, over the keyboard
    if (inputView != null && inputView.hasFocus() && (context().isKeyboardVisible() || extraBottomInset - extraBottomInsetWithoutIme > Screen.dp(80f) /* (emulator Android 8.1): the app is not told of a keyboard under this window */) && !(fromTop && tgx101NeedsCloseConfirm())) {
      if (commit) {
        hideSoftwareKeyboard();
      }
      return true;
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_search) {
      if (getDisplayingChats() != null) {
        openSearchMode();
      }
    } else if (id == R.id.menu_btn_more) {
      tgx101ShowMoreMenu();
    } else if (id == R.id.menu_btn_copy) {
      copyLink();
    } else if (id == R.id.menu_btn_forward) {
      exportContent();
    } else if (id == R.id.btn_menu_customize) {
      reloadMessageProperties(this::showShareSettings);
    } else if (id == R.id.menu_btn_clear) {
      clearSearchInput();
    }
  }

  private void revoke (List<Uri> uris) {
    for (Uri uri : uris) {
      context.revokeUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }
  }

  private void exportFiles (TdApi.File[] files, String type, @Nullable String title, @Nullable CharSequence caption) {
    Intent shareIntent;
    if (files.length == 1) {
      Uri uri = U.contentUriFromFile(new File(files[0].local.path));
      if (uri == null)
        return;
      shareIntent = new Intent();
      shareIntent.setAction(Intent.ACTION_SEND);
      shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
    } else {
      ArrayList<Uri> uris = new ArrayList<>(files.length);
      for (TdApi.File file : files) {
        Uri uri = U.contentUriFromFile(new File(file.local.path));
        if (uri == null) {
          revoke(uris);
          return;
        }
        uris.add(uri);
      }
      shareIntent = new Intent();
      shareIntent.setAction(Intent.ACTION_SEND_MULTIPLE);
      shareIntent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
    }
    shareIntent.setType(type);
    if (!StringUtils.isEmpty(caption)) {
      shareIntent.putExtra(Intent.EXTRA_TEXT, caption);
    }
    if (StringUtils.isEmpty(title)) {
      int title1, title2;
      if (type.equals("image/gif")) {
        title1 = R.string.ShareTitleGif;
        title2 = R.string.ShareTitleGifX;
      } else if (type.startsWith("image/")) {
        title1 = R.string.ShareTitleImage;
        title2 = R.string.ShareTitleImageX;
      } else if (type.startsWith("video/")) {
        title1 = R.string.ShareTitleVideo;
        title2 = R.string.ShareTitleVideoX;
      } else if (type.startsWith("audio/")) {
        title1 = R.string.ShareTitleAudio;
        title2 = R.string.ShareTitleAudioX;
      } else {
        title1 = R.string.ShareTitleFile;
        title2 = R.string.ShareTitleFileX;
      }
      title = files.length > 1 ? Lang.plural(title2, files.length) : Lang.getString(title1);
    }
    context.startActivity(org.thunderdog.challegram.tool.Intents.tgx101ChooserWithoutSelf(context, shareIntent, title));
  }

  private List<TdApi.File> awaitingFiles;
  private static class FileEntry {
    public final TdApi.File file;
    public Runnable onTimeout;

    public FileEntry (TdApi.File file) {
      this.file = Td.copyOf(file);
    }

    public long size () {
      return (file.local != null && file.local.isDownloadingActive) ? file.expectedSize : file.size;
    }
  }
  private SparseArrayCompat<FileEntry> downloadingFiles;
  private int downloadedFileCount = 0;
  private float lastDispatchedProgress;

  private float calculateFileProgress () {
    if (downloadingFiles != null) {
      double totalSize = 0;
      for (int i = 0; i < downloadingFiles.size(); i++) {
        totalSize += downloadingFiles.valueAt(i).size();
      }
      float progress = 0f;
      for (int i = 0; i < downloadingFiles.size(); i++) {
        FileEntry file = downloadingFiles.valueAt(i);
        progress += TD.getFileProgress(file.file) * (float) ((double) file.size() / totalSize);
      }
      return progress;
    }
    return 0f;
  }

  private void exportDelayed () {
    tdlib.ui().postDelayed(() -> {
      if (isDestroyed() || popupLayout == null || popupLayout.isWindowHidden() || isSent)
        return;
      int state = getExportContentState();
      if (state == EXPORT_AVAILABLE) {
        exportContent();
      } else {
        Log.w("cant export content #2: %d", state);
      }
    }, 100);

  }

  private void onFileLoaded (FileEntry file) {
    if (downloadingFiles == null || isDestroyed() || popupLayout == null || popupLayout.isWindowHidden() || isSent)
      return;
    dispatchDownloadProgress();
    file.onTimeout = null;
    if (++downloadedFileCount == downloadingFiles.size()) {
      if (headerView != null) {
        headerView.updateCustomButton(getMenuId(), R.id.menu_btn_forward, view -> {
          if (view instanceof HeaderButton) {
            ((HeaderButton) view).setShowProgress(false, 0f);
          }
        });
      }
      exportDelayed();
    }
  }

  private void dispatchDownloadProgress () {
    if (downloadingFiles != null) {
      float newProgress = calculateFileProgress();
      if (lastDispatchedProgress != newProgress && headerView != null) {
        headerView.updateCustomButton(getMenuId(), R.id.menu_btn_forward, view -> {
          if (view instanceof HeaderButton) {
            ((HeaderButton) view).setCurrentProgress(lastDispatchedProgress = calculateFileProgress());
          }
        });
      }
    }
  }

  private void cancelDownloadingFiles () {
    if (downloadingFiles != null) {
      for (int i = 0; i < downloadingFiles.size(); i++) {
        FileEntry file = downloadingFiles.valueAt(i);
        if (file.onTimeout != null) {
          file.onTimeout.run();
          file.onTimeout = null;
        }
      }
      downloadingFiles = null;
      downloadedFileCount = 0;
    }
    if (!isDestroyed() && headerView != null) {
      headerView.updateCustomButton(getMenuId(), R.id.menu_btn_forward, view -> {
        if (view instanceof HeaderButton) {
          ((HeaderButton) view).setShowProgress(false, 0f);
        }
      });
    }
  }

  private TdApi.File getFile (TdApi.Message message) {
    TdApi.File file = TD.getFile(message);
    if (file != null && downloadingFiles != null) {
      FileEntry downloadedFile = downloadingFiles.get(file.id);
      if (downloadedFile != null) {
        file = downloadedFile.file;
      }
    }
    return file;
  }

  private void downloadAwaitingFilesAndExport () {
    if (this.downloadingFiles != null || this.awaitingFiles == null)
      return;
    this.downloadingFiles = new SparseArrayCompat<>(awaitingFiles.size());
    for (TdApi.File file : awaitingFiles) {
      downloadingFiles.put(file.id, new FileEntry(file));
    }

    if (headerView != null) {
      headerView.updateCustomButton(getMenuId(), R.id.menu_btn_forward, view -> {
        if (view instanceof HeaderButton) {
          ((HeaderButton) view).setShowProgress(true, lastDispatchedProgress = calculateFileProgress());
        }
      });
    }
    for (int i = 0; i < downloadingFiles.size(); i++) {
      FileEntry file = downloadingFiles.valueAt(i);
      file.onTimeout = tdlib.files().downloadFileSync(file.file, TdlibFilesManager.PRIORITY_USER_REQUEST_SHARE, -1, downloadedFile -> tdlib.ui().post(() -> onFileLoaded(file)), updatedFile -> tdlib.ui().post(this::dispatchDownloadProgress), null);
    }
  }

  private void exportContact (String phoneNumber, String firstName, String lastName, @Nullable TdApi.Usernames usernames, @Nullable String customVcard) {
    StringBuilder b = new StringBuilder()
      .append("BEGIN:VCARD\r\n")
      .append("VERSION:3.0\r\n")
      .append("N:").append(Strings.vcardEscape(lastName)).append(";").append(Strings.vcardEscape(firstName)).append("\r\n")
      .append("FN:").append(Strings.vcardEscape(TD.getUserName(firstName, lastName))).append("\r\n")
      .append("TEL;TYPE=cell:").append(Strings.vcardEscape(Strings.formatPhone(phoneNumber, true, true))).append("\r\n");
    if (Td.hasUsername(usernames)) {
      b.append("URL:").append(Strings.vcardEscape(tdlib.tMeUrl(usernames))).append("\r\n");
    }
    b.append("END:VCARD\r\n");
    String vcard = b.toString();

    Background.instance().post(() -> {
      try {
        File vcfCacheDirectory = new File(AppContext.get().getFilesDir(), "vcf");
        if (!FileUtils.createDirectory(vcfCacheDirectory))
          return;
        File file = new File(vcfCacheDirectory, "temp.vcf");
        if (!file.exists() && !file.createNewFile())
          return;
        try (FileWriter fw = new FileWriter(file)) {
          fw.append(vcard);
          fw.flush();
        }
        tdlib.ui().post(() -> {
          if (!isDestroyed()) {
            exportSingleFile(file, "text/x-vcard", Lang.getString(R.string.ShareTitleContact));
          }
        });
      } catch (IOException t) {
        Log.e("Cannot create VCF file", t);
      }
    });
  }

  private void exportFiles (FileInfo[] files, String title) {
    if (files.length == 1) {
      FileInfo file = files[0];
      exportSingleFile(new File(file.path), file.mimeType, title);
      return;
    }
    ArrayList<Uri> uris = new ArrayList<>();
    Intent intent = new Intent();
    intent.setAction(Intent.ACTION_SEND_MULTIPLE);
    Set<String> fileTypes = new LinkedHashSet<>();
    for (FileInfo info : files) {
      fileTypes.add(info.mimeType);
    }
    if (fileTypes.size() == 1) {
      intent.setType(fileTypes.iterator().next());
    } else {
      intent.setType("*/*");
    }
    for (FileInfo info : files) {
      File file = new File(info.path);
      uris.add(U.contentUriFromFile(file));
    }
    intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
  }

  private void exportSingleFile (File file, String mimeType, String title) {
    Uri uri = U.contentUriFromFile(file);
    if (uri == null)
      return;
    Intent shareIntent = new Intent();
    shareIntent.setAction(Intent.ACTION_SEND);
    shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
    shareIntent.setType(mimeType);
    context.startActivity(org.thunderdog.challegram.tool.Intents.tgx101ChooserWithoutSelf(context, shareIntent, title));
  }

  @SuppressWarnings("WrongConstant")
  private void exportContent () {
    if (isSent)
      return;

    int exportState = getExportContentState();
    if (exportState == EXPORT_DISABLED) {
      if (downloadingFiles != null) {
        cancelDownloadingFiles();
      } else {
        downloadAwaitingFilesAndExport();
      }
    }
    if (exportState != EXPORT_AVAILABLE) {
      Log.i("cant export content #1: %d", exportState);
      return;
    }

    Args args = getArgumentsStrict();

    if (!StringUtils.isEmpty(args.exportText)) {
      Intents.shareText(args.exportText);
    } else {
      switch (mode) {
        case MODE_MESSAGES: {
          if (args.messages.length == 1 && canExportStaticContent(args.messages[0])) {
            exportStaticContent(args.messages[0]);
            break;
          }
          String mimeType = getExportMimeType(args.messages[0]);
          int count = args.messages.length;

          @TdApi.MessageContent.Constructors int type = args.messages[0].content.getConstructor();
          for (int i = 1; i < count; i++) {
            @TdApi.MessageContent.Constructors int contentType = args.messages[i].content.getConstructor();
            if (contentType != type) {
              type = 0;
              break;
            }
          }

          long authorId = Td.getMessageAuthorId(args.messages[0]);
          for (int i = 1; i < count; i++) {
            long contentAuthorId = Td.getMessageAuthorId(args.messages[i]);
            if (authorId != contentAuthorId) {
              authorId = 0;
              break;
            }
          }

          int title1Res, title2Res, textRes;
          switch (type) {
            case TdApi.MessagePhoto.CONSTRUCTOR:
            case TdApi.MessageChatChangePhoto.CONSTRUCTOR:
              title1Res = R.string.ShareTitleImage;
              title2Res = R.string.ShareTitleImageX;
              textRes = R.string.ShareTextPhoto;
              break;
            case TdApi.MessageVideo.CONSTRUCTOR:
              title1Res = R.string.ShareTitleVideo;
              title2Res = R.string.ShareTitleVideoX;
              textRes = R.string.ShareTextVideo;
              break;
            case TdApi.MessageAnimation.CONSTRUCTOR:
              title1Res = R.string.ShareTitleGif;
              title2Res = R.string.ShareTitleGifX;
              textRes = R.string.ShareTextGif;
              break;
            case TdApi.MessageAudio.CONSTRUCTOR:
              title1Res = R.string.ShareTitleAudio;
              title2Res = R.string.ShareTitleAudioX;
              textRes = R.string.ShareTextMusic;
              break;
            case TdApi.MessageDocument.CONSTRUCTOR:
              title1Res = R.string.ShareTitleFile;
              title2Res = R.string.ShareTitleFileX;
              textRes = R.string.ShareTextFile;
              break;
            case TdApi.MessageAnimatedEmoji.CONSTRUCTOR:
            case TdApi.MessageText.CONSTRUCTOR:
            case TdApi.MessageRichMessage.CONSTRUCTOR:
              title1Res = R.string.ShareTitleText;
              title2Res = R.string.ShareTitleMediaX;
              textRes = R.string.ShareTextPlain;
              break;
            default:
              Td.assertMessageContent_e4738066();
              title1Res = R.string.ShareTitleMedia;
              title2Res = R.string.ShareTitleMediaX;
              textRes = R.string.ShareTextMedia;
              break;
          }

          String title = count > 1 ? Lang.plural(title2Res, count) : Lang.getString(title1Res);

          TdApi.File[] files = new TdApi.File[args.messages.length];
          int i = 0;
          for (TdApi.Message message : args.messages) {
            files[i] = getFile(message);
            i++;
          }

          TdApi.FormattedText messageCaption = null;
          if (authorId != 0) {
            for (TdApi.Message message : args.messages) {
              TdApi.FormattedText formattedCaption = Td.textOrCaption(message.content);
              //noinspection UnsafeOptInUsageError
              if (Td.isEmpty(messageCaption)) {
                messageCaption = formattedCaption;
              } else if (!Td.isEmpty(formattedCaption) && !Td.equalsTo(messageCaption, formattedCaption)) {
                messageCaption = null;
                break;
              }
            }
          }

          boolean isOutgoing = authorId != 0 && args.messages[0].isOutgoing && !tdlib.isChannel(args.messages[0].chatId);
          boolean isPrivateMedia = authorId == 0 && ChatId.isUserChat(args.messages[0].chatId);

          final String author, username, authorSignature;
          if (authorId == 0) {
            author = tdlib.tgx101Real(() -> tdlib.chatTitle(args.messages[0].chatId));
            username = tdlib.chatUsername(args.messages[0].chatId);
            isOutgoing = tdlib.isSelfChat(args.messages[0].chatId);
            isPrivateMedia = isPrivateMedia && !isOutgoing;
          } else {
            author = tdlib.tgx101Real(() -> tdlib.messageAuthor(args.messages[0], false, false));
            username = tdlib.messageAuthorUsername(args.messages[0]);
          }
          authorSignature = !StringUtils.isEmpty(username) ? Lang.getString(R.string.format_ShareAuthorLink, author, tdlib.tMeUrl(username)) : author;

          //noinspection UnsafeOptInUsageError
          if (!Td.isEmpty(messageCaption)) {
            CharSequence caption = TD.toCharSequence(messageCaption);
            if (isOutgoing || isPrivateMedia) {
              exportFiles(files, mimeType, title, caption);
            } else if (canShareLink()) {
              tdlib.getMessageLink(args.messages[0], args.messages.length > 1, args.messageThreadId != 0, link ->
                exportFiles(files, mimeType, title, Lang.getString(R.string.format_ShareTextSignature, caption, link.url))
              );
            } else {
              exportFiles(files, mimeType, title, Lang.getString(R.string.format_ShareTextSignature, caption, Lang.getString(textRes, authorSignature)));
            }
          } else if (isOutgoing) {
            exportFiles(files, mimeType, title, null);
          } else if (isPrivateMedia) {
            exportFiles(files, mimeType, title, Lang.getString(R.string.ShareTextSharedMedia, authorSignature));
          } else if (canShareLink()) {
            tdlib.getMessageLink(args.messages[0], args.messages.length > 1, args.messageThreadId != 0, link -> {
                String signature = Lang.getString(R.string.format_ShareAuthorMessage, author, link.url);
                exportFiles(files, mimeType, title, Lang.getString(textRes, signature));
              }
            );
          } else {
            exportFiles(files, mimeType, title, Lang.getString(textRes, authorSignature));
          }
          break;
        }
        case MODE_TELEGRAM_FILES: {
          String mimeType = args.telegramFiles[0].getShareMimeType();
          TdApi.File[] files = new TdApi.File[args.telegramFiles.length];
          int i = 0;
          for (MediaItem item : args.telegramFiles) {
            files[i] = item.getShareFile();
            i++;
          }
          exportFiles(files, mimeType, null, args.telegramExportCaption);
          break;
        }
        case MODE_CUSTOM_CONTENT: {
          if (args.tgx101Song != null) exportFiles(new TdApi.File[] {args.tgx101Song.audio}, args.tgx101Song.mimeType, null, null);
          break;
        }
        case MODE_FILES: {
          exportFiles(args.files, args.files.length > 1 ? Lang.plural(R.string.ShareTitleFiles, args.files.length) : Lang.getString(R.string.ShareTitleFile));
          break;
        }
        case MODE_CONTACT: {
          exportContact(args.contactUser.phoneNumber, args.contactUser.firstName, args.contactUser.lastName, args.contactUser.usernames, null);
          break;
        }
      }
    }

    onSent();
    if (popupLayout != null)
      popupLayout.hideWindow(true);
  }

  @Override
  protected boolean tgx101SearchResizes () {
    return TGX101_GRID_SEARCH && !tgx101ListMode();
  }

  @Override
  protected boolean useGraySearchHeader () {
    return true;
  }

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  private RelativeLayout contentView;
  private FillingSpace spaceView;
  private CustomRecyclerView chatSearchView;
  private CustomRecyclerView recyclerView;
  private SettingsAdapter adapter;
  private LickView lickView;
  private InputView inputView;
  private View fixView;

  private static class LickView extends View {
    public LickView (Context context) {
      super(context);
    }

    private float factor;

    public void setFactor (float factor) {
      if (this.factor != factor) {
        this.factor = factor;
        invalidate();
      }
    }

    @Override
    protected void onDraw (Canvas c) {
      if (factor > 0f) {
        int bottom = getMeasuredHeight();
        int top = bottom - (int) ((float) bottom * factor);
        c.drawRect(0, top, getMeasuredWidth(), bottom, Paints.fillingPaint(Theme.fillingColor()));
      }
    }
  }

  private DoubleHeaderView headerCell;

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  private GridSpacingItemDecoration decoration;

  @Override
  protected int getChatSearchFlags () {
    return SearchManager.FLAG_NEED_TOP_CHATS | SearchManager.FLAG_ONLY_WRITABLE | SearchManager.FLAG_NEED_GLOBAL_SEARCH;
  }

  @Override
  protected View getSearchAntagonistView () {
    return contentView;
  }

  private SendButton sendButton;
  private SeparatorView bottomShadow;
  private boolean canShareLink;

  private HapticMenuHelper sendMenu;

  private LinearLayout bottomWrap;
  private View stubInputView;

  private ImageView emojiButton;
  private ImageView okButton;

  private FrameLayoutFix wrapView;

  @Override
  public boolean needsTempUpdates () {
    return true;
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (headerView != null) {
      headerView.resetColors(this, null);
    }
    tgx101UpdateOptionsRow(); // its chips hold their colours: «No name» stayed white on white
    if (okButton != null) okButton.invalidate();
  }

  @Override
  public boolean accept (TdApi.Chat chat) {
    if (tdlib.chatAvailable(chat)) {
      Tdlib.RestrictionStatus restrictionStatus = tdlib.getRestrictionStatus(chat, RightId.SEND_BASIC_MESSAGES);
      return restrictionStatus == null || tdlib.canSendSendSomeMedia(chat); // (nyan_ame, 2026-12-30) nor those where only this user may not write
    }
    return false;
  }

  @Override
  protected View onCreateView (Context context) {
    // TGx101 (user 2026-12-04 «отправить и добавить комментарий всегда активны, но кнопка отправить серая; при выборе чата
    // кнопка красится»): forwarding keeps the field and «Send» from the start, posts with a link too — the link is in the
    // header's buttons
    // (user 2026-12-04 video «кнопки по-прежнему нет» — the sheet was opened to share not messages): every mode the same, the
    // link and the system share stay in the header's buttons
    canShareLink = false;

    headerCell = new DoubleHeaderView(context);
    headerCell.setTitle(R.string.SendTo);
    // ⋮ and «copy the link» stand there too: the hint under the title ran beneath them (emulator 2026-12-24)
    headerCell.initWithMargin(Screen.dp(56f) * getMenuItemCount() + Screen.dp(49f) * ((TD.isChatListMain(displayingChatList) && !tgx101ListMode() ? 1 : 0) + (canCopyLink() ? 1 : 0)), false);
    headerCell.setThemedTextColor(ColorId.text, ColorId.textLight, this);
    updateHeader();
    if (Settings.instance().chatFoldersEnabled() && TD.isChatListMain(displayingChatList) && tdlib.chatFolderCount() > 0) {
      headerCell.setTitle(R.string.CategoryMain);
      headerCell.setTitleIcon(R.drawable.baseline_keyboard_arrow_down_20);
      headerCell.setOnClickListener(v -> {
        if (!inSearchMode()) {
          showFolderSelector();
        }
      });
      Views.setClickable(headerCell);
    }

    contentView = new RelativeLayout(context);
    contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    // (user 2026-12-20, vivo video «нажимаем поиск — что-то виднеется»; emulator journal: as the keyboard starts the list is
    // laid out above it at once, 1259 px, while the panel still rides down at 2079 — the chat showed between): the gap
    // between the list's bottom and the riding panel is the sheet's own colour
    tgx101GapFill = new View(context) {
      @Override
      protected void onDraw (Canvas c) {
        if (recyclerView == null || bottomWrap == null) return;
        float top = recyclerView.getBottom() + recyclerView.getTranslationY();
        float bottom = bottomWrap.getTop() + bottomWrap.getTranslationY();
        if (bottom > top) c.drawRect(0, top, getWidth(), bottom, Paints.fillingPaint(Theme.fillingColor()));
        // (user's vivo video 2026-12-21 «при спуске чёрная полоса у нижнего поля»; frames 162–171: as «Done» lowered the
        // keyboard, the system said «no keyboard» in its first frame — the filling under the panel went to nothing while the
        // panel and the keyboard were still up, and the chat showed between them): while the panel rides the keyboard,
        // everything under it is the sheet's colour
        if (tgx101ImeFollow() != 0f) {
          float under = bottomWrap.getBottom() + bottomWrap.getTranslationY();
          if (under < getHeight()) c.drawRect(0, under, getWidth(), getHeight(), Paints.fillingPaint(Theme.fillingColor()));
        }
      }
    };
    tgx101GapFill.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    contentView.addView(tgx101GapFill);
    // rootLayout.addView(contentView);

    RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    params.topMargin = HeaderView.getSize(true);
    if (canShareLink) {
      params.addRule(RelativeLayout.ABOVE, R.id.btn_send);
    }
    recyclerView = new CustomRecyclerView(context) {
      @Override
      public boolean onTouchEvent (MotionEvent e) {
        // (vivo video 2026-12-18 «свайпал наверх — и окно просто исчезло»): the card pulled down moves the list with it, so the
        // list's own Y was short by the pull — a touch on the chats looked like one above the card and went through to the
        // dim behind it, which closes the sheet. The list's place on the screen counts now
        return !(e.getAction() == MotionEvent.ACTION_DOWN && headerView != null && e.getY() + getTranslationY() < headerView.getTranslationY() - HeaderView.getSize(true)) && super.onTouchEvent(e);
      }

      @Override
      protected void onLayout (boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (!tgx101BUserScrolled) tgx101BApplyHold();
        tgx101ApplyKeep();
        tgx101TrimRoom();
        post(ShareController.this);
        if (getAdapter() != null) {
          launchOpenAnimation();
        }
        checkHeaderPosition();
        if (awaitLayout) {
          awaitLayout = false;
          // closing the search with a scrolled list: the keyboard is already going down — join it
          if (!tgx101RideIme(awaitScrollBy, false)) {
            autoScroll(awaitScrollBy);
          }
        }
        launchExpansionAnimation();
      }

      @Override
      public void draw (Canvas c) {
        int top = detectTopRecyclerEdge();
        if (top == 0) {
          c.drawColor(Theme.fillingColor());
        } else {
          c.drawRect(0, top, getMeasuredWidth(), getMeasuredHeight(), Paints.fillingPaint(Theme.fillingColor()));
        }
        super.draw(c);
      }

      @Override
      protected void onMeasure (int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        if (getAdapter() != null) {
          launchOpenAnimation();
        }
        checkHeaderPosition();
      }
    };
    addThemeInvalidateListener(recyclerView);
    recyclerView.setItemAnimator(null);
    recyclerView.setClipToPadding(false);
    recyclerView.setOverScrollMode(View.OVER_SCROLL_NEVER);
    tgx101AddPullToClose(recyclerView);
    // (user 2026-12-17 «поле поиска теперь внизу — пусть клавиатура прячется от свайпа, порог пару сотен пикселей»):
    // searching, a drag over the chats of ~60 dp (about 200 px on the vivo) either way takes the keyboard away; the
    // field, the text and the sheet's place stay; a short or sideways touch does nothing (also when nothing can scroll)
    recyclerView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
      if (b - t != ob - ot && tgx101GridQuery != null && !tgx101BSearch) v.post(() -> { if (!isDestroyed() && inSearchMode()) tgx101ApplyRoom(); });
    });
    recyclerView.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
      private float downY, downX;
      private boolean done, atTop, pulling;
      private int pullAtDown;
      private float rawDownY;
      private long pullT;

      /** (user 2026-12-18, variant 2 «тянуть окно вниз»): a swipe down from the grid's top takes the whole card down to the
       *  thumb — the found chats with it; up again the same way. Where it is let go, it stays */
      private float rawNow;

      private boolean startPull (float dy, float dx) {
        if (!tgx101BSearch || Math.abs(dy) < Screen.dp(8f) || Math.abs(dy) < dx * 1.5f) return false;
        int half = tgx101HalfPull();
        if (dy > 0 && (!tgx101AtHold() || tgx101BPull >= tgx101PullMax() || (half > 0 && tgx101BPull >= half - Screen.dp(4f)))) return false;
        if (dy < 0 && tgx101BPull <= 0) return false;
        pulling = true;
        tgx101DropHold();
        pullT = android.os.SystemClock.uptimeMillis();
        if (tgx101PullAnimator != null) tgx101PullAnimator.cancel();
        pullAtDown = tgx101BPull;
        downY = lastY;
        rawDownY = rawNow;
        return true;
      }

      /** (user 2026-12-17, video 21:23 «первый бросок сверху должен опустить окно до начального состояния, клавиатура не
       *  прячется; повторный бросок — "Готово", клавиатура прячется»; «лагает вверху список»): searching, a pull down from
       *  the grid's top is taken whole — the grid doesn't move under it (it was dragged down and put back every frame) */
      private long downT;
      private float lastY, speed;
      private long lastT;

      /** (user 2026-12-18 «клавиатуру прячем тоже, но нужны предохранители»): a throw down from the grid's top ends the search
       *  as «Done» — the keyboard and the sheet go down together. Guards: the grid at its top when the finger came down, mostly
       *  downwards, and either quick (≥ 70 dp at ≥ 500 dp/s) or long (≥ 150 dp) — a short or slow pull does nothing */
      private void pulled () {
        done = true;
        org.thunderdog.challegram.Tgx101Diag.mark("share row search: thrown down " + Math.round((lastY - downY) / Screen.density()) + " dp at " + Math.round(speed) + " dp/s — the search ends as by «Done»");
        tgx101CloseRowSearch();
      }

      private void track (MotionEvent e) {
        long dt = Math.max(1, e.getEventTime() - lastT);
        speed = speed * .4f + (e.getY() - lastY) / dt * 1000f / Screen.density() * .6f;
        lastY = e.getY();
        lastT = e.getEventTime();
      }

      private boolean thrown (boolean up) {
        float dy = (lastY - downY) / Screen.density();
        return dy >= 150f || (dy >= TGX101_SWIPE_ENDS_SEARCH && (speed >= 500f || !up && speed >= 900f));
      }

      @Override
      public boolean onInterceptTouchEvent (@NonNull RecyclerView rv, @NonNull MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN:
            downX = e.getX();
            downY = lastY = e.getY();
            rawDownY = e.getRawY();
            tgx101KeepUntil = 0; // the finger takes the sheet
            lastT = downT = e.getEventTime();
            speed = 0f;
            done = pulling = false;
            atTop = tgx101BSearch && tgx101AtHold();
            if (tgx101BSearch && org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
              View f0 = rv.getLayoutManager() != null ? rv.getLayoutManager().findViewByPosition(0) : null;
              org.thunderdog.challegram.Tgx101Diag.mark("share row search: finger down, at the top " + atTop + " (first " + (f0 != null ? f0.getTop() : "none") + ", hold " + tgx101BHold + ", start " + tgx101BHoldStart + ", raised " + tgx101BHoldRaised + ")");
            }
            break;
          case MotionEvent.ACTION_MOVE: {
            track(e);
            float dy = e.getY() - downY, dx = Math.abs(e.getX() - downX);
            // (user 2026-12-18, the simple scheme): a swipe over the chats only takes the keyboard away, as in every messenger;
            // the search and its words stay — it ends by «Done» or back only
            if (!done && tgx101BSearch && tgx101BEdit != null && context().isKeyboardVisible()) {
              if (Math.abs(dy) > Screen.dp(TGX101_SWIPE_HIDES_KEYBOARD) && Math.abs(dy) > dx * 1.5f) {
                done = true;
                org.thunderdog.challegram.Tgx101Diag.mark("share row search: a swipe of " + Math.round(Math.abs(dy) / Screen.density()) + " dp hid the keyboard");
                // (vivo video 2026-12-18 «резко всё опускается, клавиатура прыгает»): this phone dropped its keyboard in one
                // frame and the field fell after it — the keyboard is driven down on the sheet's curve, the field riding it
                if (!tgx101LowerWithOwnKeyboard(0, tgx101BEdit)) Keyboard.hide(tgx101BEdit);
              }
            }
            rawNow = e.getRawY();
            if (!pulling && atTop && startPull(dy, dx)) {
              org.thunderdog.challegram.Tgx101Diag.mark("share row search: the card pulled " + (dy > 0 ? "down" : "up") + " from " + tgx101BPull + "px, at most " + tgx101PullMax() + "px");
              return true;
            }
            break;
          }
          case MotionEvent.ACTION_UP:
          case MotionEvent.ACTION_CANCEL:
            pulling = false;
            break;
        }
        return false;
      }

      @Override
      public void onTouchEvent (@NonNull RecyclerView rv, @NonNull MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_MOVE:
            track(e);
            if (pulling && tgx101BSearch) {
              // (vivo video 2026-12-18 «оп, оп — а должно аккуратно, как само окно»): the list moves with the card, so its own
              // Y ran back under the finger and the pull came in halves; the screen's Y follows the finger one to one
              tgx101SetPull(Math.round(pullAtDown + (e.getRawY() - rawDownY)));
            }
            break;
          case MotionEvent.ACTION_UP:
          case MotionEvent.ACTION_CANCEL:
            if (pulling && tgx101BSearch) tgx101SettlePull(pullAtDown, e.getRawY() - rawDownY, e.getEventTime() - pullT);
            pulling = false;
            break;
        }
      }
    });
    recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
        // (vivo 19:55 «иконки не свайпаются наверх»): what the list can do when a finger starts to scroll it
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && newState == RecyclerView.SCROLL_STATE_DRAGGING && !tgx101BSearch) {
          GridLayoutManager glm = (GridLayoutManager) recyclerView.getLayoutManager();
          org.thunderdog.challegram.Tgx101Diag.mark("share grid: finger scrolls — up " + recyclerView.canScrollVertically(1) + ", down " + recyclerView.canScrollVertically(-1) + ", offset " + recyclerView.computeVerticalScrollOffset() + ", range " + recyclerView.computeVerticalScrollRange() + ", extent " + recyclerView.computeVerticalScrollExtent() + ", items " + adapter.getItemCount() + ", seen " + (glm != null ? glm.findFirstVisibleItemPosition() + "–" + glm.findLastVisibleItemPosition() : "?") + ", pad " + recyclerView.getPaddingBottom() + ", h " + recyclerView.getHeight() + ", top " + recyclerView.getTop() + ", ty " + recyclerView.getTranslationY() + ", edge " + getTopEdge());
          tgx101ScrollLogs = 6;
        }
        // (vivo video 11:41 «при выборе список не должен подстраиваться»): a tick moved the grid by ~270 px on its own —
        // who starts a scroll without a finger: the caller is on the stack right here
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && newState == RecyclerView.SCROLL_STATE_SETTLING && tgx101LastScrollState != RecyclerView.SCROLL_STATE_DRAGGING) {
          StringBuilder b = new StringBuilder();
          StackTraceElement[] st = new Throwable().getStackTrace();
          for (int k = 1; k < Math.min(st.length, 14); k++) b.append("\n    at ").append(st[k]);
          org.thunderdog.challegram.Tgx101Diag.mark("share grid: a scroll without a finger, search " + tgx101BSearch + b);
        }
        tgx101LastScrollState = newState;
        if (newState == RecyclerView.SCROLL_STATE_DRAGGING && tgx101BSearch) tgx101BUserScrolled = true;
        if (newState == RecyclerView.SCROLL_STATE_IDLE) {
          setAutoScrollFinished(true);
        } else if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
          resetTopEnsuredState();
          // (vivo video 2026-12-21 12:11, «посмотри, как клавиатура уезжает»; journal: hidden the system's way the keyboard
          // went down to 160 px, not 0 — its suggestions strip stayed on the screen for 0.2 s with the field on it, then the
          // window went and the field fell 160 px in one frame): searching, the app lowers it itself, as «Done» does — the
          // strip goes down with it
          if (!tgx101BSearch && !(TGX101_GRID_SEARCH && inSearchMode() && !tgx101ListMode() && tgx101LowerWithOwnKeyboard(0, getSearchHeaderView(headerView).editView()))) hideSoftwareKeyboard();
        }
      }

      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        tgx101TrimRoom();
        // (vivo 20:56: searching, a swipe down took the sheet down with the grid and it jumped up and down) — while
        // searching the first row never goes below its place; the pull down past it ends the search instead
        if (tgx101BSearch && tgx101BHold != Integer.MIN_VALUE && recyclerView.getLayoutManager() != null) {
          View first = recyclerView.getLayoutManager().findViewByPosition(0);
          if (first != null && first.getTop() > tgx101BHold + 1) {
            recyclerView.stopScroll();
            recyclerView.scrollBy(0, first.getTop() - tgx101BHold);
            return;
          }
        }
        checkHeaderPosition();
        TdlibChatListSlice displayingList = getDisplayingList();
        if (displayingList != null && displayingList.canLoad() && !inSearchMode()) {
          GridLayoutManager gridManager = (GridLayoutManager) recyclerView.getLayoutManager();
          int i = gridManager.findLastVisibleItemPosition();
          if (i >= adapter.getItemCount() - gridManager.getSpanCount()) {
            displayingList.loadMore(30, null);
          }
        }
      }
    });
    recyclerView.setHasFixedSize(true);
    recyclerView.setLayoutManager(new RtlGridLayoutManager(context, 4) {
      @Override
      public int scrollVerticallyBy (int dy, RecyclerView.Recycler recycler, RecyclerView.State state) {
        // (user 2026-12-18 «когда открыт поиск, окно не должно двигаться — вверху ещё как-то двигается»): searching, the
        // grid stops dead at its first row's held place — it was let past it and pulled back every frame
        if (dy < 0 && tgx101BSearch && tgx101BHold != Integer.MIN_VALUE) {
          View first = findViewByPosition(0);
          if (first != null) dy = Math.max(dy, Math.min(0, first.getTop() - tgx101BHold));
          if (dy == 0) return 0;
        }
        if (dy < 0 && tgx101Keeping() && !tgx101BApplying && recyclerView.getScrollState() != RecyclerView.SCROLL_STATE_DRAGGING) {
          if (!tgx101KeepLogged) {
            tgx101KeepLogged = true;
            org.thunderdog.challegram.Tgx101Diag.mark("share: after «Done» the sheet was taken down by " + (-dy) + "px — held; from " + tgx101Where(1200));
          }
          return 0;
        }
        if (dy > 0 && !tgx101BApplying && (tgx101BSearch || tgx101SearchExtraPadding > 0 || tgx101FoundRoom() > 0)) { // the held place moving (the rise, the pull) goes where it is put
          // (user's video 2026-12-18 «внизу слишком много пустого места, которое потом возвращается»): the room under the
          // grid (kept so the first row holds its place) let a swipe take the found chats off the screen into nothing, and
          // the keyboard's going pulled them back with a jerk — the last row now stops over the field
          View last = findViewByPosition(getItemCount() - 1);
          if (last != null) {
            int limit = tgx101GridVisibleBottom();
            int bottom = getDecoratedBottom(last);
            dy = Math.min(dy, Math.max(0, bottom - limit));
            if (dy == 0) return 0;
          }
        }
        int took = super.scrollVerticallyBy(dy, recycler, state);
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && inSearchMode() && tgx101SearchScrollLogs > 0) {
          tgx101SearchScrollLogs--;
          org.thunderdog.challegram.Tgx101Diag.mark("share search: the grid scrolled " + took + "px (asked " + dy + "), pulling " + tgx101CardPulling + ", from " + tgx101Where(900));
        }
        if (tgx101ScrollLogs > 0 && !tgx101BSearch) {
          tgx101ScrollLogs--;
          org.thunderdog.challegram.Tgx101Diag.mark("share grid: asked " + dy + "px, took " + took + "px");
        }
        return took;
      }
    });
    recyclerView.setLayoutParams(params);

    final GridLayoutManager.SpanSizeLookup lookup = new GridLayoutManager.SpanSizeLookup() {
      @Override
      public int getSpanSize (int position) {
        // (crash 2026-12-17 11:59, «Index -1 out of bounds»): a match fading out while the search glides has no position
        // any more, the spacing asks for it anyway
        if (position < 0 || position >= adapter.getItems().size()) return 1;
        return adapter.getItems().get(position).getViewType() == ListItem.TYPE_CHAT_VERTICAL_FULLWIDTH ? 1 : ((GridLayoutManager) recyclerView.getLayoutManager()).getSpanCount();
      }
    };
    decoration = new GridSpacingItemDecoration(calculateSpanCount(), Screen.dp(HORIZONTAL_PADDING_SIZE), true, false, false);
    /*decoration.setNeedDraw(true, SettingItem.TYPE_CHAT_VERTICAL_FULLWIDTH);
    decoration.setDrawColorId(ColorId.filling);*/
    decoration.setSpanSizeLookup(lookup);
    recyclerView.addItemDecoration(decoration);
    tgx101AttachDrag();
    recyclerView.addItemDecoration(new RecyclerView.ItemDecoration() {
      @Override
      public void getItemOffsets (@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        outRect.top = 0;
        outRect.bottom = 0;
        int i = parent.getChildAdapterPosition(view);
        if (i != RecyclerView.NO_POSITION) {
          int spanCount = ((GridLayoutManager) parent.getLayoutManager()).getSpanCount();
          if (i < spanCount) {
            int totalSpanCount = 0;
            for (int pos = 0; pos < i && totalSpanCount <= spanCount; pos++) {
              totalSpanCount += lookup.getSpanSize(pos);
            }
            // only the first row: the picked chats' plates (a whole row) push the matches to the second (vivo 11:08: the
            // match under the plates took the sheet's top room too and went out of sight below)
            if (i <= spanCount && totalSpanCount < spanCount) {
              outRect.top = getContentOffset();
            }
          }
          final int itemCount = adapter.getItemCount();
          // the rows counted by their spans: the picked chats' row and «nothing found» take a whole row each (vivo 12:51:
          // with few matches the plates' row was taken for the last one, its room to the bottom pushed the rest away)
          // counted from the start: counted from the end the last row was taken as full, so with 3 of 4 in it a cell of the
          // row before got the room to the bottom too (emulator 20:34: two rows of empty space above the last one)
          int lastRowStart = 0, inRow0 = spanCount;
          for (int p = 0; p < itemCount; p++) {
            int sp = lookup.getSpanSize(p);
            if (inRow0 + sp > spanCount) { lastRowStart = p; inRow0 = 0; }
            inRow0 += sp;
          }
          if (i >= lastRowStart) {
            int rowCount = 0, inRow = spanCount;
            for (int p = 0; p < itemCount; p++) {
              int sp = lookup.getSpanSize(p);
              if (inRow + sp > spanCount) { rowCount++; inRow = 0; }
              inRow += sp;
            }
            int itemsHeight = rowCount * Screen.dp(org.thunderdog.challegram.widget.VerticalChatView.tgx101TwoLinesHeightDp()) + Screen.dp(HORIZONTAL_PADDING_SIZE) + Screen.dp(VERTICAL_PADDING_SIZE);
            outRect.bottom = Math.max(0, getValue().getMeasuredHeight() == 0 ? Screen.currentHeight() : getValue().getMeasuredHeight() - HeaderView.getSize(true) - itemsHeight - (canShareLink ? Screen.dp(56f) + extraBottomInset : 0));
          }
        }
      }
    });

    ((GridLayoutManager) recyclerView.getLayoutManager()).setSpanSizeLookup(lookup);

    contentView.addView(recyclerView);
    tgx101Skel = new Tgx101Skeleton(context);
    tgx101Skel.setVisibility(View.GONE);
    contentView.addView(tgx101Skel, new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, tgx101SendHeight() + extraBottomInset);
    params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
    sendButton = new SendButton(context);
    sendButton.setLayoutParams(params);
    sendButton.setId(R.id.btn_send);
    if (canShareLink) {
      sendButton.setShareText(getShareButtonText());
    }
    sendButton.getChildAt(0).setId(R.id.btn_send);
    sendButton.getChildAt(0).setOnClickListener(this);
    sendButton.getChildAt(0).setOnLongClickListener(v -> {
      if (selectedChats.size() > 0) {
        sendMessages(true, false, getArgumentsStrict().defaultSendOptions);
        return true;
      }
      return false;
    });
    switch (mode) {
      case MODE_MESSAGES: {
        // sendButton.getChildAt(0).setOnLongClickListener(this);
        break;
      }
    }
    if (!canShareLink) {
      sendButton.setTranslationY(Screen.dp(56f) + extraBottomInset);
      sendButton.setIsReady(true, false);
    }
    addThemeInvalidateListener(sendButton);

    sendMenu = new HapticMenuHelper(view -> {
      if (selectedChats.size() == 0)
        return null;
      List<HapticMenuHelper.MenuItem> items = null;
      if (mode == MODE_MESSAGES) {
        // (mockup «Пересылка: капсулы») without name / captions, silent and later are the row over the field: the hold
        // keeps only the rare two
        // (user 2026-12-24 «тогда и кнопка „Открыть в чате“ не нужна»): a tap on the chat does it
        items = new ArrayList<>(1);
        if (selectedChats.size() == 1) {
          long chatId = selectedChats.valueAt(0).getChatId();
          long userId = ChatId.isUserChat(chatId) && !tdlib.isSelfChat(chatId) ? tdlib.chatUserId(chatId) : 0;
          if (userId != 0 && !tdlib.isBotChat(chatId)) {
            items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendOnceOnline, Lang.getString(R.string.SendOnceOnline), R.drawable.baseline_visibility_24).bindToLastSeenAvailability(tdlib, userId));
          }
        }
        return items.isEmpty() ? null : items;
      }
      if (tgx101Bubbles()) {
        // (user 2026-12-18): sharing from another app, the bell and the calendar are buttons over the field; «Send and
        // open» did nothing new — one chat opens after the send anyway (needOpenChat). The hold keeps «when online»
        if (selectedChats.size() != 1) return null;
        long chatId = selectedChats.valueAt(0).getChatId();
        long userId = ChatId.isUserChat(chatId) && !tdlib.isSelfChat(chatId) ? tdlib.chatUserId(chatId) : 0;
        if (userId == 0 || tdlib.isBotChat(chatId)) return null;
        items = new ArrayList<>(1);
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendOnceOnline, Lang.getString(R.string.SendOnceOnline), R.drawable.baseline_visibility_24).bindToLastSeenAvailability(tdlib, userId));
        return items;
      }
      if (selectedChats.size() == 1) {
        items = tdlib.ui().fillDefaultHapticMenu(selectedChats.valueAt(0).getChatId(), false, false, !forceSendWithoutSound, true);
        if (items == null)
          items = new ArrayList<>(1);
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendAndOpen, Lang.getString(R.string.SendAndOpen), R.drawable.baseline_forward_24));
      } else {
        boolean hasSecretChats = false;
        for (int i = 0; i < selectedChats.size(); i++) {
          TGFoundChat chat = selectedChats.valueAt(i);
          if (chat.isSecret()) {
            hasSecretChats = true;
            break;
          }
        }
        if (!hasSecretChats) {
          items = new ArrayList<>(2);
          items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendScheduled, Lang.tgx101SendLater(), R.drawable.baseline_date_range_24));
          if (!forceSendWithoutSound) {
            items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendNoSound, Lang.getString(R.string.SendNoSound), R.drawable.baseline_notifications_off_24));
          }
        }
      }
      // TGx101 (user 2026-11-29, screenshots: «Дополнительно…» opened a card with only «Send without sound» — the row above
      // it): gone. «No name», «No captions» and the bell are the chips over the send button already
      return items;
    }, (view, parentView, item) -> {
      if (selectedChats == null || selectedChats.size() == 0)
        return false;
      TdApi.MessageSendOptions defaultSendOptions = getArgumentsStrict().defaultSendOptions;
      boolean needHideKeyboard = parentView.getId() == R.id.btn_done;
      final int viewId = view.getId();
      if (viewId == R.id.btn_settings) {
        reloadMessageProperties(this::showShareSettings);
      } else if (viewId == R.id.btn_sendScheduled) {
        tdlib.ui().showScheduleOptions(this, selectedChats.size() == 1 ? selectedChats.valueAt(0).getChatId() : 0, false, (sendOptions, disableMarkdown) -> performSend(needHideKeyboard, sendOptions, false), defaultSendOptions, null);
      } else if (viewId == R.id.btn_sendOnceOnline) {
        performSend(needHideKeyboard, Td.newSendOptions(defaultSendOptions, new TdApi.MessageSchedulingStateSendWhenOnline()), false);
      } else if (viewId == R.id.btn_sendNoSound) {
        performSend(needHideKeyboard, Td.newSendOptions(defaultSendOptions, null, true), false);
      } else if (viewId == R.id.btn_sendAndOpen) {
        performSend(needHideKeyboard, Td.newSendOptions(defaultSendOptions), true);
      }
      return true;
    }, getThemeListeners(), null).attachToView(sendButton.getChildAt(0));

    // Bottom wrap
    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    params.addRule(RelativeLayout.ABOVE, R.id.btn_send);
    bottomWrap = new LinearLayout(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        checkCommentPosition();
      }

      @Override
      protected void onLayout (boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        checkCommentPosition();
      }
    };
    bottomWrap.setLayoutParams(params);
    bottomWrap.setId(R.id.share_bottom);
    bottomWrap.setOrientation(LinearLayout.VERTICAL);
    contentView.addView(bottomWrap);
    if (Settings.instance().useEdgeToEdge()) {
      RelativeLayout.LayoutParams rp = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0);
      rp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      spaceView = new FillingSpace(context);
      spaceView.setLayoutParams(rp);
      spaceView.setVisibility(View.INVISIBLE);
      spaceView.setThemedBackground(ColorId.filling, this);
      contentView.addView(spaceView);
    }

    inputView = new InputView(context, tdlib, this) {
      // (user's vivo video 2026-12-20 17:41:50 «в поиске комментирую — назад опускает, должна просто свернуться
      // клавиатура»): back from the comment no longer ends the search with the keyboard — the first back hides the
      // keyboard only, the next one closes the search
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        checkButtonsPosition();
      }

      @Override
      protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        checkButtonsPosition();
      }

      @Override
      public boolean onTouchEvent (MotionEvent event) {
        boolean r = super.onTouchEvent(event);
        if (textFormattingLayout != null) {
          textFormattingLayout.onInputViewTouchEvent(event);
        }
        return r;
      }
    };
    inputView.tgx101SetRidesKeyboard();
    inputView.setInputListener(new InputView.InputListener() {
      @Override
      public void onInputChanged (InputView v, String input) {
        // (user 2026-12-16 «поле расти не должно, только во время печати»): empty, it is one line whatever the hint
        int lines = input == null || input.isEmpty() ? 1 : 4;
        if (v.getMaxLines() != lines) v.setMaxLines(lines);
        if (emojiLayout != null) {
          emojiLayout.onTextChanged(input);
        }
      }

      @Override
      public boolean canSearchInline (InputView v) {
        return false;
      }

      @Override
      public TdApi.Chat provideInlineSearchChat (InputView v) {
        return null;
      }

      @Override
      public long provideInlineSearchChatId (InputView v) {
        return 0;
      }

      @Override
      public long provideInlineSearchChatUserId (InputView v) {
        return 0;
      }

      @Override
      public void showInlineResults (InputView v, ArrayList<InlineResult<?>> items, boolean isContent) {

      }

      @Override
      public void addInlineResults (InputView v, ArrayList<InlineResult<?>> items) {

      }
    });
    inputView.setEnabled(false);
    inputView.setGravity(Gravity.LEFT | Gravity.BOTTOM);
    inputView.setTypeface(Fonts.getRobotoRegular());
    inputView.setTextColor(Theme.textAccentColor());
    addThemeTextAccentColorListener(inputView);
    inputView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f);
    inputView.setPadding(Screen.dp(60f), Screen.dp(12f), Screen.dp(tgx101Bubbles() ? TGX101_BIG_SEND_ROOM + 8f : 55f), Screen.dp(12f));
    inputView.setHintTextColor(Theme.textPlaceholderColor());
    addThemeHintTextColorListener(inputView, ColorId.textPlaceholder);
    if (tgx101Bubbles()) {
      // (user 2026-12-16 «поле ввода в нашем стиле»): a capsule on the sheet's filling, as the chat's field; it
      // shortens when the «to the chat» bubble comes out
      inputView.setBackground(new android.graphics.drawable.Drawable() {
        @Override
        public void draw (@NonNull android.graphics.Canvas c) {
          android.graphics.Rect b = getBounds();
          c.drawRect(b, Paints.fillingPaint(Theme.fillingColor()));
          android.graphics.RectF r = Paints.getRectF();
          r.set(b.left + Screen.dp(8f), b.top + Screen.dp(5f), b.right - Screen.dp(TGX101_BIG_SEND_ROOM), b.bottom - Screen.dp(5f)); // «Send» on the right, two rows tall
          float radius = Math.min(r.height() / 2f, Screen.dp(Theme.getBubbleDefaultRadius()) * r.height() / Screen.dp(48f)); // as the chat's field
          // (user 2026-12-18 «поле фиолетовым — чтобы было понятно, что мы из поиска возвращаемся»): searching, the field
          // is the violet of the lens pill; on «Done» it turns back to the comment's grey along with the nib
          float searchF = Math.max(0f, Math.min(1f, tgx101SearchIcon));
          int grey = me.vkryl.core.ColorUtils.fromToArgb(Theme.fillingColor(), Theme.textAccentColor(), .07f);
          // (user 2026-12-18 «многовато фиолетового», variant В): the field stays grey; violet are the lens and «Done» only
          c.drawRoundRect(r, radius, radius, Paints.fillingPaint(me.vkryl.core.ColorUtils.fromToArgb(grey, Theme.fillingColor(), searchF)));
          if (searchF > 0f) {
            // searching, the field is an outline — a paler violet than the lens and «Done»
            android.graphics.Paint stroke = tgx101StrokePaint(me.vkryl.core.ColorUtils.alphaColor(searchF * .55f, tgx101SearchStroke()));
            stroke.setStrokeWidth(Math.max(1, Screen.dp(1.5f)));
            float half = stroke.getStrokeWidth() / 2f;
            r.inset(half, half);
            c.drawRoundRect(r, radius - half, radius - half, stroke);
          }
        }
        @Override public void setAlpha (int alpha) { }
        @Override public void setColorFilter (@Nullable android.graphics.ColorFilter cf) { }
        @Override public int getOpacity () { return android.graphics.PixelFormat.OPAQUE; }
      });
    } else {
      ViewSupport.setThemedBackground(inputView, ColorId.filling, this);
    }
    inputView.setHighlightColor(Theme.fillingTextSelectionColor());
    addThemeHighlightColorListener(inputView, ColorId.textSelectionHighlight);
    inputView.setMinimumHeight(Screen.dp(48f));
    inputView.setHint(Lang.getString(tgx101Bubbles() ? R.string.Tgx101CommentHint : R.string.AddComment)); // (variant 3): the shorter field holds «Комментировать…» on one line (user 2026-12-17: with «…» at the end)
    inputView.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    inputView.setInputType(inputView.getInputType() | EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES | EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE);
    inputView.setSingleLine(false);
    inputView.setMaxLines(1); // grows to 4 lines only with typed text
    inputView.setSelectionChangeListener(this);
    inputView.setSpanChangeListener(this::onInputSpansChanged);
    bottomWrap.addView(inputView);
    tgx101AddOptionsRow(context);

    if (OPEN_KEYBOARD_WITH_AUTOSCROLL) {
      params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f));
      params.leftMargin = inputView.getPaddingLeft();
      params.addRule(RelativeLayout.ABOVE, R.id.btn_send);
      stubInputView = new View(context);
      stubInputView.setId(R.id.share_comment_stub);
      stubInputView.setOnClickListener(this);
      stubInputView.setLayoutParams(params);
      contentView.addView(stubInputView);
    }

    // Buttons

    params = new RelativeLayout.LayoutParams(Screen.dp(55f), Screen.dp(48f));
    params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    params.addRule(RelativeLayout.ALIGN_TOP, R.id.share_bottom);

    // (user 2026-12-20 «кнопку "в чат" тоже убираем, но добавляем галочку по удержанию на кнопку отправить»): no «to the
    // chat» bubble — «Open in chat» is a tick in «Send»'s hold menu
    okButton = new CustomImageView(context) {
      private final android.text.TextPaint badgePaint = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);

      @Override
      protected void drawableStateChanged () {
        super.drawableStateChanged();
        invalidate(); // the feather gives under the finger
      }

      @Override
      protected void onDraw (android.graphics.Canvas c) {
        if (!tgx101Bubbles()) {
          super.onDraw(c);
          return;
        }
        // (user 2026-12-20, mockups «просто перо, без кнопки, с прозрачным фоном» → «Серое → синее темы»): no square — only our
        // feather, big, over the room two rows tall: grey until a chat is ticked, then the theme's send blue. «Open in chat»
        // on: a small chat badge by its foot; with several chats ticked the badge is their count
        int count = selectedChats.size();
        int accent = Theme.getColor(ColorId.chatSendButton);
        // (user 2026-12-20, mockup «вариант А»): a tall narrow outlined button over both rows — outline and feather grey
        // until a chat is ticked, then the theme's send blue
        android.graphics.RectF r = new android.graphics.RectF(Screen.dp(8f), Screen.dp(6f), getWidth() - Screen.dp(8f), getHeight() - Screen.dp(5f));
        int nibColor = me.vkryl.core.ColorUtils.fromToArgb(Theme.iconLightColor(), accent, tgx101SendReady);
        float press = isPressed() ? .94f : 1f; // a small give under the finger
        c.save();
        c.scale(press, press, r.centerX(), r.centerY());
        // (user 2026-12-20 17:39 «иконку делаем полностью залитой: серая неактивная, активная залитая синей»): a filled
        // button — the field's grey with a grey feather, then the send blue with a white one
        c.drawRoundRect(r, Screen.dp(14f), Screen.dp(14f), Paints.fillingPaint(me.vkryl.core.ColorUtils.fromToArgb(tgx101FieldGrey(), accent, tgx101SendReady)));
        nibColor = me.vkryl.core.ColorUtils.fromToArgb(Theme.iconLightColor(), 0xffffffff, tgx101SendReady);
        boolean plane = Settings.instance().tgx101SendPlane(); // (user 2026-12-23, mockup А): the same button, the paper plane in it
        android.graphics.drawable.Drawable nib = org.thunderdog.challegram.tool.Drawables.get(getResources(), plane ? R.drawable.tgx101_send_plane_24 : R.drawable.tgx101_send_circle_24);
        float nibScale = Math.min(r.width() * .62f, r.height() * .5f) / Math.max(1, nib.getIntrinsicHeight());
        c.scale(plane && Lang.rtl() ? -nibScale : nibScale, nibScale, r.centerX(), r.centerY());
        org.thunderdog.challegram.tool.Drawables.drawCentered(c, nib, r.centerX(), r.centerY(), Paints.getPorterDuffPaint(nibColor));
        c.restore();
        float bx = r.right - Screen.dp(8f), by = r.top + Screen.dp(9f); // (user 2026-12-20 «цифры и иконка сверху справа»): the badge on the upper corner
        if (count > 1) {
          String text = String.valueOf(count);
          badgePaint.setTextSize(Screen.dp(12f));
          badgePaint.setTypeface(Fonts.getRobotoMedium());
          float tw = badgePaint.measureText(text);
          float bh = Screen.dp(22f), bw = Math.max(bh, tw + Screen.dp(12f));
          bx = Math.min(bx, getWidth() - bw / 2f - Screen.dp(1f));
          android.graphics.RectF br = Paints.getRectF();
          br.set(bx - bw / 2f, by - bh / 2f, bx + bw / 2f, by + bh / 2f);
          c.drawRoundRect(br, bh / 2f, bh / 2f, Paints.fillingPaint(Theme.fillingColor()));
          br.inset(Screen.dp(1.5f), Screen.dp(1.5f));
          // (user 2026-12-20 «иконки сливаются»): a dark chip, not the button's blue
          c.drawRoundRect(br, br.height() / 2f, br.height() / 2f, Paints.fillingPaint(me.vkryl.core.ColorUtils.fromToArgb(Theme.fillingColor(), accent, .16f)));
          badgePaint.setColor(Theme.getColor(ColorId.textLink));
          c.drawText(text, bx - tw / 2f, by + Screen.dp(4.5f), badgePaint);
        }
      }
    };
    if (tgx101Bubbles()) {
      // (user 2026-12-18, the simple scheme «справа текстовая кнопка "Готово" со счётчиком»): searching, «Send» and «to
      // the chat» give way to one plain «Done» — with how many chats are ticked, so it is seen the picks are kept
      RelativeLayout.LayoutParams dp = new RelativeLayout.LayoutParams(Screen.dp(98f), Screen.dp(48f));
      dp.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
      dp.addRule(RelativeLayout.ALIGN_TOP, R.id.share_bottom);
      dp.rightMargin = Screen.dp(4f);
      tgx101DoneButton = new View(context) {
        private final android.text.TextPaint paint = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        @Override
        protected void onDraw (android.graphics.Canvas c) {
          int accent = Theme.isDark() ? 0xffAFA9EC : 0xff534AB7; // (user 2026-12-18): violet — blue is «Send»
          android.graphics.RectF r = Paints.getRectF();
          r.set(Screen.dp(4f), getHeight() / 2f - Screen.dp(19f), getWidth() - Screen.dp(4f), getHeight() / 2f + Screen.dp(19f));
          // (user 2026-12-18): an outline, not a fill
          android.graphics.Paint stroke = tgx101StrokePaint(accent);
          stroke.setStrokeWidth(Math.max(1, Screen.dp(1.5f)));
          float half = stroke.getStrokeWidth() / 2f;
          r.inset(half, half);
          c.drawRoundRect(r, Screen.dp(19f) - half, Screen.dp(19f) - half, stroke);
          String text = Lang.getString(R.string.Tgx101ShareSearchDone);
          int count = selectedChats.size();
          paint.setTypeface(Fonts.getRobotoMedium());
          paint.setTextSize(Screen.dp(15f));
          paint.setColor(accent);
          float tw = paint.measureText(text);
          String n = count > 0 ? String.valueOf(count) : null;
          android.text.TextPaint small = paint;
          float bw = 0f;
          if (n != null) {
            bw = Math.max(Screen.dp(20f), paint.measureText(n) * .85f + Screen.dp(10f));
          }
          float total = tw + (n != null ? Screen.dp(6f) + bw : 0f);
          float x = r.centerX() - total / 2f, cy = r.centerY();
          c.drawText(text, x, cy + Screen.dp(5f), paint);
          if (n != null) {
            float bx = x + tw + Screen.dp(6f);
            android.graphics.RectF b = new android.graphics.RectF(bx, cy - Screen.dp(10f), bx + bw, cy + Screen.dp(10f));
            c.drawRoundRect(b, Screen.dp(10f), Screen.dp(10f), Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(.18f, accent)));
            small.setTextSize(Screen.dp(12.5f));
            small.setColor(accent);
            c.drawText(n, b.centerX() - small.measureText(n) / 2f, cy + Screen.dp(4.5f), small);
          }
        }
      };
      tgx101DoneButton.setLayoutParams(dp);
      tgx101DoneButton.setVisibility(View.INVISIBLE);
      tgx101DoneButton.setContentDescription(Lang.getString(R.string.Tgx101ShareSearchDone));
      tgx101DoneButton.setOnClickListener(v -> tgx101CloseRowSearch());
      Views.setClickable(tgx101DoneButton);
    }
    okButton.setId(R.id.btn_done);
    okButton.setScaleType(ImageView.ScaleType.CENTER);
    okButton.setImageResource(org.thunderdog.challegram.tool.Drawables.tgx101SendIcon(R.drawable.deproko_baseline_send_24));
    okButton.setColorFilter(Theme.chatSendButtonColor());
    addThemeFilterListener(okButton, ColorId.chatSendButton);
    okButton.setVisibility(View.INVISIBLE);
    okButton.setOnClickListener(this);
    if (tgx101Bubbles()) params.width = Screen.dp(TGX101_BIG_SEND_ROOM); // its height follows the options row (checkButtonsPosition)
    okButton.setLayoutParams(params);
    contentView.addView(okButton);
    if (tgx101DoneButton != null) contentView.addView(tgx101DoneButton);
    sendMenu.attachToView(okButton);

    params = new RelativeLayout.LayoutParams(Screen.dp(60f), Screen.dp(48f));
    params.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
    params.addRule(RelativeLayout.ALIGN_TOP, R.id.share_bottom);

    emojiButton = new CustomImageView(context);
    emojiButton.setScaleType(ImageView.ScaleType.CENTER);
    emojiButton.setId(R.id.btn_emoji);
    emojiButton.setOnClickListener(this);
    emojiButton.setImageResource(R.drawable.deproko_baseline_insert_emoticon_26);
    emojiButton.setColorFilter(Theme.iconColor());
    addThemeFilterListener(emojiButton, ColorId.icon);
    emojiButton.setLayoutParams(params);
    contentView.addView(emojiButton);

    // Send

    contentView.addView(sendButton);

    // Shadow

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    params.addRule(RelativeLayout.ABOVE, R.id.share_bottom);
    bottomShadow = SeparatorView.simpleSeparator(context, params, false);
    bottomShadow.setColorId(ColorId.shareSeparator);
    bottomShadow.setAlignBottom();
    if (canShareLink) {
      bottomShadow.setTranslationY(Screen.dp(48f));
    } else {
      bottomShadow.setAlpha(0f);
    }
    bottomShadow.setLayoutParams(params);
    contentView.addView(bottomShadow);

    adapter = new SettingsAdapter(this) {
      @Override
      protected SettingHolder initCustom (ViewGroup parent, int customViewType) {
        if (customViewType == 1) {
          android.widget.TextView nothing = new android.widget.TextView(context());
          nothing.setText(Lang.getString(R.string.Tgx101ShareNothingFound));
          nothing.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f);
          nothing.setTextColor(Theme.getColor(ColorId.textLight));
          nothing.setGravity(Gravity.CENTER);
          nothing.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(96f)));
          return new SettingHolder(nothing);
        }
        return new SettingHolder(tgx101NewPlatesRow()); // the picked chats' plates in the search
      }

      @Override
      protected void modifyCustom (SettingHolder holder, int position, ListItem item, int customViewType, View view, boolean isUpdate) {
        if (view instanceof android.widget.HorizontalScrollView) tgx101FillPlates((android.widget.HorizontalScrollView) view);
      }

      @Override
      protected void setChatData (ListItem item, VerticalChatView chatView) {
        TGFoundChat chat = (TGFoundChat) item.getData();
        chatView.setPreviewActionListProvider(null); // TGx101 (user 2026-12-24): a hold ticks the chat, no preview
        chatView.setChat(chat);
        chatView.setPreviewChatId(null, 0, (TdApi.Message[]) null);
        chatView.setIsChecked(isChecked(chat.getAnyId()), false);
      }
    };
    adapter.setNoEmptyProgress();
    TGLegacyManager.instance().addEmojiListener(adapter);

    headerView = new HeaderView(context);
    headerView.initWithSingleController(this, false);
    headerView.getFilling().setShadowAlpha(0f);
    headerView.getBackButton().setIsReverse(true);
    getSearchHeaderView(headerView);

    // Fix blinking black line between header & content
    FrameLayout.LayoutParams fp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(6f));
    fp.topMargin = HeaderView.getSize(false) - Screen.dp(3f);
    fixView = new View(context);
    ViewSupport.setThemedBackground(fixView, ColorId.filling, this);
    fixView.setLayoutParams(fp);

    wrapView = new FrameLayoutFix(context);
    if (tgx101CardStatic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      wrapView.setOutlineProvider(new Tgx101CardOutline());
      wrapView.setClipToOutline(true);
      tgx101ApplyCardPadding();
    }
    wrapView.addView(fixView);
    // (vivo 18:33 frames: rising, the chat showed between the grid and the keyboard) — under the card, from its top down,
    // the sheet's colour, only while the row search is open
    tgx101CardFill = new View(context);
    ViewSupport.setThemedBackground(tgx101CardFill, ColorId.filling, this);
    tgx101CardFill.setVisibility(View.GONE);
    wrapView.addView(tgx101CardFill, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    wrapView.addView(contentView);
    chatSearchView = generateChatSearchView(wrapView);
    ((ViewGroup.MarginLayoutParams) chatSearchView.getLayoutParams()).topMargin = HeaderView.getSize(true);
    wrapView.addView(headerView);
    if (HeaderView.getTopOffset() > 0) {
      lickView = new LickView(context);
      addThemeInvalidateListener(lickView);
      lickView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, HeaderView.getTopOffset()));
      wrapView.addView(lickView);
    }

    checkCommentPosition();

    org.thunderdog.challegram.Tgx101Diag.mark("share grid: " + calculateSpanCount() + " per row, " + Math.round(Screen.currentWidth() / Screen.density()) + " dp wide");

    if (tgx101ListMode()) {
      tgx101List = new Tgx101ShareList(context, tdlib, tgx101ListHost());
      wrapView.addView(tgx101List, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      // the grid keeps working under it (loading, checks, sending) but isn't seen
      contentView.setVisibility(View.INVISIBLE);
      // the grid's fields must not keep the focus under the list: typed text went to the hidden comment
      contentView.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
      if (chatSearchView instanceof ViewGroup) ((ViewGroup) chatSearchView).setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
      headerView.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
      headerView.setVisibility(View.INVISIBLE);
      fixView.setVisibility(View.INVISIBLE);
      if (lickView != null) lickView.setVisibility(View.INVISIBLE);
      if (chatSearchView != null) chatSearchView.setVisibility(View.INVISIBLE);
      // (2026-12-20, emulator h66 and vivo h64): the grid's card — its side insets and its rounded outline from the
      // grid's top down — cut the list too: the title and the veil gone, the list a card from the middle; the list is the
      // whole window
      wrapView.setPadding(0, 0, 0, 0);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        wrapView.setClipToOutline(false);
        wrapView.setOutlineProvider(null);
      }
      org.thunderdog.challegram.Tgx101Diag.mark("share picker: the list from the bottom");
    }

    // Load message properties

    reloadMessageProperties(null);

    // Load chats

    if (TD.isChatListMain(displayingChatList)) {
      // TGx101: Saved Messages, two rows of private chats you share with most, then chats you share with most
      // (user 2026-12-17 «первые 3 строки заняты своими людьми»): Saved Messages + people = three rows
      Tgx101ShareOrder.load(tdlib, calculateSpanCount() * 3 - 1, chatIds -> {
        if (!isDestroyed()) {
          if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
            StringBuilder b = new StringBuilder();
            java.util.Collection<Long> pinned = Tgx101ShareOrder.places(tdlib).values();
            for (int i = 0; i < Math.min(10, chatIds.size()); i++) {
              long id = chatIds.get(i);
              b.append(i).append(':').append(tdlib.isSelfChat(id) ? "saved" : tdlib.isBotChat(id) ? "bot" : tdlib.isUserChat(id) ? "user" : "group").append(pinned.contains(id) ? "(pinned)" : "").append(' ');
            }
            org.thunderdog.challegram.Tgx101Diag.mark("share order: " + chatIds.size() + " first, pinned " + pinned.size() + " — " + b);
          }
          tgx101Promoted = chatIds;
          initializeChatList(displayingChatList);
        }
      });
    } else {
      initializeChatList(displayingChatList);
    }

    if (tgx101KeepBottom()) {
      // (user 2026-10-20 «появление поля ввода тоже резкое… и выезд списка людей тоже»): when forwarding, the field, the
      // options and «Send» are in place from the start — choosing a chat moves nothing, «Send» just comes alive
      isExpanded = true;
      expandFactor = 1f;
      sendButton.setTranslationY(0f);
      bottomShadow.setAlpha(1f);
      onExpansionFinished(1f);
      tgx101UpdateSendEnabled();
      if (tgx101Bubbles()) setSendButtonHidden(true); // (variant 3): the round bubbles by the field instead of the bar
      tgx101UpdateBar(false); // nothing ticked yet
    }
    return wrapView;
  }

  private void reloadMessageProperties (@Nullable RunnableData<TdApi.MessageProperties[]> after) {
    if (mode == MODE_MESSAGES) {
      TdApi.Message[] messages = getArgumentsStrict().messages;
      List<TdApi.Message> list = Arrays.asList(messages);
      tdlib.getMessageProperties(list, properties -> {
        runOnUiThreadOptional(() -> {
          messageProperties = properties;
          tgx101UpdateOptionsRow();
          if (after != null) {
            after.runWithData(properties);
          }
        });
      });
    } else {
      if (after != null) {
        after.runWithData(null);
      }
    }
  }

  private void initializeChatList (TdApi.ChatList chatList) {
    TdlibChatListSlice list = tdlib.chatList(chatList).slice(this, true, new TdlibChatListSlice.Modifier() {
      @Override
      public boolean modifySlice (TdlibChatListSlice chatListSlice, List<TdlibChatListSlice.Entry> slice, int currentSize) {
        TdApi.ChatList chatList = chatListSlice.chatList();
        int index = 0;
        for (TdlibChatListSlice.Entry entry : slice) {
          if (tdlib.isSelfChat(entry.chat)) {
            if (currentSize > 0) {
              slice.remove(index);
              return true;
            } else if (index == 0 || ChatPosition.isPinned(entry.chat, chatList)) {
              return false;
            } else {
              slice.remove(index);
              entry.bringToTop();
              slice.add(0, entry);
              return true;
            }
          }
          index++;
        }
        if (currentSize == 0 && TD.isChatListMain(chatList)) {
          TdApi.Chat selfChat = tdlib.selfChat();
          if (selfChat != null && !ChatPosition.isPinned(selfChat, chatList)) {
            TdlibChatListSlice.Entry entry = new TdlibChatListSlice.Entry(selfChat, chatList, ChatPosition.findPosition(selfChat, chatList), true);
            entry.bringToTop();
            slice.add(0, entry);
            return true;
          }
          chatListSlice.bringToTop(tdlib.selfChatId(), () -> new TdApi.CreatePrivateChat(tdlib.myUserId(), false), null);
        }
        return false;
      }
    });

    /**/
    // FIXME replace Math.max with proper fix.
    int startLoadCount = Math.max(20, Screen.calculateLoadingItems(Screen.dp(95f), 1) * calculateSpanCount());
    list.initializeList(this, entries -> processChats(list.chatList(), entries), startLoadCount, this::executeScheduledAnimation);
    bindListToChatList(chatList, list);
  }

  private boolean isDisplayingChatList (@Nullable TdApi.ChatList chatList) {
    return Td.equalsTo(chatList, displayingChatList);
  }

  @Override
  public void onChatAdded (TdlibChatList chatList, TdApi.Chat chat, int atIndex, Tdlib.ChatChange changeInfo) {
    if (tgx101Ordered && TD.isChatListMain(chatList.chatList())) {
      return; // TGx101: the reordered Share list stays as opened
    }
    runOnUiThreadOptional(() -> {
      List<TGFoundChat> displayingChats = getChatsByChatList(chatList.chatList());
      if (displayingChats != null) {
        TGFoundChat parsedChat = newChat(chatList.chatList(), chat);
        displayingChats.add(atIndex, parsedChat);
        if (isDisplayingChatList(chatList.chatList())) {
          if (isEmptyItem(adapter.getItem(0))) {
            adapter.removeItem(0);
          }
          adapter.addItem(atIndex, valueOfChat(parsedChat));
          recyclerView.invalidateItemDecorations();
        }
      }
    });
  }

  @Override
  public void onChatRemoved (TdlibChatList chatList, TdApi.Chat chat, int fromIndex, Tdlib.ChatChange changeInfo) {
    if (tgx101Ordered && TD.isChatListMain(chatList.chatList())) {
      return; // TGx101: the reordered Share list stays as opened
    }
    runOnUiThreadOptional(() -> {
      List<TGFoundChat> displayingChats = getChatsByChatList(chatList.chatList());
      if (displayingChats != null) {
        displayingChats.remove(fromIndex);
        if (isDisplayingChatList(chatList.chatList())) {
          adapter.removeItem(fromIndex);
          recyclerView.invalidateItemDecorations();
        }
      }
    });
  }

  @Override
  public void onChatMoved (TdlibChatList chatList, TdApi.Chat chat, int fromIndex, int toIndex, Tdlib.ChatChange changeInfo) {
    if (tgx101Ordered && TD.isChatListMain(chatList.chatList())) {
      return; // TGx101: the reordered Share list stays as opened
    }
    runOnUiThreadOptional(() -> {
      List<TGFoundChat> displayingChats = getChatsByChatList(chatList.chatList());
      if (displayingChats != null) {
        TGFoundChat entry = displayingChats.remove(fromIndex);
        displayingChats.add(toIndex, entry);
        if (isDisplayingChatList(chatList.chatList())) {
          LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
          int savedPosition, savedOffset;
          if (manager != null) {
            savedPosition = manager.findFirstVisibleItemPosition();
            View view = manager.findViewByPosition(savedPosition);
            savedOffset = view != null ? manager.getDecoratedTop(view) : 0;
          } else {
            savedPosition = RecyclerView.NO_POSITION;
            savedOffset = 0;
          }

          adapter.moveItem(fromIndex, toIndex);
          recyclerView.invalidateItemDecorations(); // TODO detect only first-non-first row changes
          if (savedPosition != RecyclerView.NO_POSITION) {
            manager.scrollToPositionWithOffset(savedPosition, savedOffset);
          }
        }
      }
    });
  }

  private TGFoundChat newChat (TdApi.ChatList chatList, TdApi.Chat rawChat) {
    TGFoundChat chat = new TGFoundChat(tdlib, chatList, rawChat, false, null);
    chat.setNoUnread();
    chat.setNoSubscription();
    return chat;
  }

  // TGx101: chats moved to the top of the main list, skipped when their page arrives
  private @Nullable List<Long> tgx101Promoted;
  private final java.util.Set<Long> tgx101PromotedShown = new java.util.HashSet<>();
  private boolean tgx101Ordered;
  /** the chats opened last, shown first after Saved Messages; they keep their places */
  private final java.util.Set<Long> tgx101RecentIds = new java.util.HashSet<>();
  // (user 2026-12-29 «вышел из закреплённого чата — он появляется в первых трёх, и палец уже промахивается»): a chat opened
  // last is one more cell in the first row, its own place below stays its own and nothing moves up. (user 2026-12-30 «чтобы
  // аватарки не дублировались», chosen «без повторов»): the first row takes only those who don't stand in the rows under it;
  // the same chat may still be met once more far below. These are the first row's cells
  private final java.util.Set<TGFoundChat> tgx101RecentCells = Collections.newSetFromMap(new java.util.IdentityHashMap<>());

  private boolean tgx101IsRecentAt (int position) {
    if (position < 0 || position >= adapter.getItems().size()) return false;
    Object data = adapter.getItems().get(position).getData();
    return data instanceof TGFoundChat && tgx101RecentCells.contains(data);
  }

  /** the chats the user put somewhere go to their places in the rows two to four, the rest flow around them */
  private void tgx101PutPlaced (List<TGFoundChat> result) {
    final int row = calculateSpanCount();
    java.util.TreeMap<Integer, TGFoundChat> placed = new java.util.TreeMap<>();
    for (java.util.Map.Entry<Integer, Long> e : Tgx101ShareOrder.places(tdlib).entrySet()) {
      if (e.getKey() < 0 || e.getKey() >= row * Tgx101ShareOrder.MOVABLE_ROWS) continue; // narrower than where it was put
      for (int i = 0; i < result.size(); i++) {
        if (result.get(i).getAnyId() == e.getValue() && !tgx101RecentCells.contains(result.get(i))) {
          placed.put(e.getKey(), result.remove(i));
          break;
        }
      }
    }
    for (java.util.Map.Entry<Integer, TGFoundChat> e : placed.entrySet()) {
      result.add(Math.min(row + e.getKey(), result.size()), e.getValue());
    }
    if (!placed.isEmpty()) org.thunderdog.challegram.Tgx101Diag.mark("share order: places kept " + placed.keySet() + ", " + row + " per row");
  }

  /** the chats opened last that are not in the rows right under the first one, newest first */
  private List<Long> tgx101RecentsNotBelow (List<TGFoundChat> chats, int at) {
    final int row = calculateSpanCount();
    final java.util.TreeMap<Integer, Long> places = Tgx101ShareOrder.places(tdlib);
    places.tailMap(row * Tgx101ShareOrder.MOVABLE_ROWS, true).clear();
    List<Long> opened = new ArrayList<>();
    for (long id : Tgx101ShareOrder.openedIds(tdlib)) {
      if (tdlib.isSelfChat(id)) continue;
      TdApi.Chat chat = tdlib.chat(id);
      if (chat != null && accept(chat)) opened.add(id);
    }
    List<Long> wanted = new ArrayList<>();
    // with fewer of them the first row takes more of the others, and the rows below begin further on
    for (int count = Tgx101ShareOrder.OPENED_SHOWN; count > 0; count--) {
      List<Long> below = new ArrayList<>();
      for (int i = at; i < chats.size(); i++) if (!places.containsValue(chats.get(i).getAnyId())) below.add(chats.get(i).getAnyId());
      final int firstRow = Math.max(0, row - at - count);
      for (java.util.Map.Entry<Integer, Long> e : places.entrySet()) {
        for (int i = at; i < chats.size(); i++) {
          if (chats.get(i).getAnyId() == e.getValue()) {
            below.add(Math.min(firstRow + e.getKey(), below.size()), e.getValue());
            break;
          }
        }
      }
      List<Long> near = below.subList(0, Math.min(below.size(), firstRow + row * Tgx101ShareOrder.MOVABLE_ROWS));
      wanted.clear();
      for (long id : opened) {
        if (wanted.size() >= count) break;
        if (!near.contains(id)) wanted.add(id);
      }
      if (wanted.size() == count) break;
    }
    return wanted;
  }

  private int tgx101RecentCount () {
    return tgx101GridQuery == null ? tgx101RecentIds.size() : 0;
  }

  private void processChats (TdApi.ChatList chatList, List<TdlibChatListSlice.Entry> entries) {
    final List<TGFoundChat> result = new ArrayList<>(entries.size());
    if (tgx101Promoted != null && TD.isChatListMain(chatList)) {
      if (!tgx101Ordered) {
        tgx101Ordered = true;
        int index = 0;
        if (!entries.isEmpty() && tdlib.isSelfChat(entries.get(0).chat) && !tgx101Promoted.contains(entries.get(0).chat.id)) {
          result.add(newChat(chatList, entries.get(0).chat)); // Saved Messages stay first
          tgx101PromotedShown.add(entries.get(0).chat.id);
          index = 1;
        }
        for (long chatId : tgx101Promoted) {
          TdApi.Chat chat = tdlib.chat(chatId);
          if (chat != null && !tgx101PromotedShown.contains(chatId) && accept(chat)) {
            result.add(newChat(chatList, chat));
            tgx101PromotedShown.add(chatId);
          }
        }
        for (int i = index; i < entries.size(); i++) {
          if (!tgx101PromotedShown.contains(entries.get(i).chat.id)) {
            result.add(newChat(chatList, entries.get(i).chat));
          }
        }
        // (user 2026-12-20 «3 иконки из первого ряда — это последние посещённые… их нельзя заменить»): the first row, after
        // Saved Messages, starts with the chats opened last — the one just left is always in the same place, and they are
        // not dragged (was: the third row's start, 2026-12-18)
        int at = !result.isEmpty() && tdlib.isSelfChat(result.get(0).getChatId()) ? 1 : 0;
        int put = 0;
        tgx101RecentIds.clear();
        tgx101RecentCells.clear();
        for (long id : Tgx101ShareOrder.stableSlots(tdlib, tgx101RecentsNotBelow(result, at))) {
          TdApi.Chat chat = tdlib.chat(id);
          if (chat == null) continue;
          TGFoundChat item = newChat(chatList, chat);
          result.add(Math.min(at + put, result.size()), item);
          tgx101RecentIds.add(id);
          tgx101RecentCells.add(item);
          put++;
        }
        if (put > 0) org.thunderdog.challegram.Tgx101Diag.mark("share order: " + put + " chat(s) opened last at the first row's start");
        tgx101PutPlaced(result);
      } else {
        for (TdlibChatList.Entry entry : entries) {
          if (!tgx101PromotedShown.contains(entry.chat.id)) {
            result.add(newChat(chatList, entry.chat));
          }
        }
      }
      runOnUiThreadOptional(() ->
        displayChats(chatList, result)
      );
      return;
    }
    for (TdlibChatList.Entry entry : entries) {
      result.add(newChat(chatList, entry.chat));
    }
    runOnUiThreadOptional(() ->
      displayChats(chatList, result)
    );
  }

  @Override
  public ForceTouchView.ActionListener onCreateActions (final View v, ForceTouchView.ForceTouchContext context, IntList ids, IntList icons, StringList strings, ViewController<?> target) {
    return null;  // Deprecated
  }

  @Override
  public ForceTouchView.ActionListener onCreateActions (View v, ForceTouchView.ForceTouchContext context, ArrayList<BaseView.ActionItem> items, ViewController<?> target) {
    final ListItem item = (ListItem) v.getTag();
    final TGFoundChat chat = (TGFoundChat) item.getData();
    final TdApi.Chat tdChat = chat.getChat();

    context.setExcludeHeader(true);
    context.setShrunkenFooter(true);

    if (tdChat != null && tdChat.messageSenderId != null) {
      if (tdlib.isSelfSender(tdChat.messageSenderId)) {
        items.add(new BaseView.ActionItem(R.id.btn_openSendersMenu, R.drawable.dot_baseline_acc_personal_24, Lang.getString(R.string.SendAsOption)));
      } else if (!tdlib.isChannel(tdChat.messageSenderId)) {
        items.add(new BaseView.ActionItem(R.id.btn_openSendersMenu, R.drawable.dot_baseline_acc_anon_24, Lang.getString(R.string.SendAsOption)));
      } else {
        items.add(new BaseView.ActionItem(R.id.btn_openSendersMenu, Lang.getString(R.string.SendAsOption), tdChat.messageSenderId));
      }
    }

    items.add(new BaseView.ActionItem(R.id.btn_selectChat, R.drawable.baseline_playlist_add_check_24, Lang.getString(isChecked(chat.getAnyId()) ? R.string.Unselect : R.string.Select)));

    return new ForceTouchView.ActionListener() {
      @Override
      public void onForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) {
        if (actionId == R.id.btn_openSendersMenu) {
          MessagesController.getChatAvailableMessagesSenders(tdlib, tdChat.id, result -> {
            final SetSenderController c = new SetSenderController(ShareController.this.context, tdlib);
            c.setArguments(new SetSenderController.Args(tdChat, result.senders, tdChat.messageSenderId));
            c.setDelegate(newSender -> MessagesController.setNewMessageSender(tdlib, tdChat.id, newSender, () -> {
              chat.updateChat();
              ((VerticalChatView) v).onChatDefaultMessageSenderIdChanged(chat.getChatId(), newSender.sender);
            }));
            c.show();
          });
          return;
        }

        toggleChecked(v, chat, isChecked -> tgx101ShowTick(chat.getAnyId(), isChecked, true));
      }

      @Override
      public void onAfterForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) {

      }
    };
  }

  @Override
  protected boolean canSelectFoundChat (TGFoundChat chat) {
    return true;
  }

  private int detectTopRecyclerEdge () {
    GridLayoutManager manager = (GridLayoutManager) recyclerView.getLayoutManager();
    int first = manager.findFirstVisibleItemPosition();
    int spanCount = manager.getSpanCount();
    int top = 0;
    if (first != -1 && first < spanCount) {
      View topView = manager.findViewByPosition(first);
      if (topView != null) {
        final int topViewPos = topView.getTop() - Screen.dp(VERTICAL_PADDING_SIZE);
        if (topViewPos > 0) {
          int totalSpanCount = 0;
          for (int pos = 0; pos < first && totalSpanCount <= spanCount; pos++) {
            totalSpanCount += manager.getSpanSizeLookup().getSpanSize(pos);
          }
          if (totalSpanCount <= spanCount) {
            top = topViewPos;
          }
        }
      }
    }
    return top;
  }

  // Emoji tones

  @Override
  public int[] displayBaseViewWithAnchor (EmojiToneHelper context, View anchorView, View viewToDisplay, int viewWidth, int viewHeight, int horizontalMargin, int horizontalOffset, int verticalOffset) {
    return EmojiToneHelper.defaultDisplay(context, anchorView, viewToDisplay, viewWidth, viewHeight, horizontalMargin, horizontalOffset, verticalOffset, contentView, bottomWrap, keyboardFrameLayout);
  }

  @Override
  public void removeView (EmojiToneHelper context, View displayedView) {
    contentView.removeView(displayedView);
  }

  // Other

  @Override
  public void hideSoftwareKeyboard () {
    super.hideSoftwareKeyboard();
    Keyboard.hide(inputView);
    forceCloseEmojiKeyboard();
  }

  private boolean needPostponeAutoScroll = false;

  @Override
  protected boolean onFoundChatClick (View view, TGFoundChat chat) {
    if (chat.getId() == 0) {
      chat = new TGFoundChat(tdlib, chat.getList(), chat.getAnyId(), false);
    }
    final long chatId = chat.getAnyId();

    final TGFoundChat finalChat = chat;
    final RunnableBool after = (b) -> {
      if (b) {
        onFoundChatClickAfter(finalChat);
      }
    };

    if (!isChecked(chatId)) {
      if (processSingleTap(chat))
        return true;
      if (!toggleChecked(view, chat, after))
        return true;
    } else {
      onFoundChatClickAfter(chat);
    }
    return true;
  }

  private void onFoundChatClickAfter (TGFoundChat chat) {
    tgx101ShowTick(chat.getAnyId(), true, false);
    TdApi.Chat selectedChat = chat.getChat();
    if (selectedChat != null) {
      Runnable after = () -> runOnUiThreadOptional(() -> {
        needPostponeAutoScroll = true;
        closeSearchMode(null);
        needPostponeAutoScroll = false;
      });
      for (TdlibChatListSlice list : listByChatList.values()) {
        TdApi.ChatPosition position = ChatPosition.findPosition(selectedChat, list.chatList());
        if ((position != null && position.order != 0) || TD.isChatListMain(list.chatList())) {
          Runnable doAfter;
          if (isDisplayingChatList(list.chatList())) {
            doAfter = after; after = null;
          } else {
            doAfter = null;
          }
          list.bringToTop(chat.getAnyId(), null, doAfter);
        }
      }
      if (after != null) {
        after.run();
      }
    }
  }

  @Override
  protected boolean canInteractWithFoundChat (TGFoundChat chat) {
    return false;
  }

  private static final float HORIZONTAL_PADDING_SIZE = 8f;
  private static final float VERTICAL_PADDING_SIZE = 4f;
  private boolean autoScrollFinished = true, openKeyboardUponFinishingAutoScroll;

  private View lastFirstView;

  private void checkHeaderPosition () {
    View view = lastFirstView;
    if (view == null || recyclerView.getChildAdapterPosition(view) != 0) {
      view = lastFirstView = recyclerView.getLayoutManager().findViewByPosition(0);
    }
    int top = HeaderView.getTopOffset();
    if (view != null) {
      top = Math.max(view.getTop() - HeaderView.getSize(false) + recyclerView.getTop() - Screen.dp(VERTICAL_PADDING_SIZE), HeaderView.getTopOffset());
    }
    if (!appliedRecyclerMargin && expandFactor != 0f) {
      top = Math.max(HeaderView.getTopOffset(), (int) (top + calculateRecyclerOffset()));
    }
    if (tgx101BSearch && tgx101Card > 0f) {
      // (user 2026-12-18 «свайпаю чуть вверх или вниз — окно растёт ещё на 10 пикселей»): the search's card stops a strip
      // short of the top; a swipe over the grid scrolled the chats and the header rode up that strip too. It stays put —
      // only the chats under it move
      top = Math.max(top, HeaderView.getTopOffset() + Screen.dp(TGX101_CARD_GAP));
    }
    if (tgx101BSearch || tgx101BPull != 0) top += tgx101BPull; // the card pulled down to the thumb
    if (headerView != null) {
      headerView.setTranslationY(top);
      if (tgx101Card > 0f && wrapView != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) wrapView.invalidateOutline(); // the card's top follows the header
      if (tgx101CardFill != null) tgx101CardFill.setTranslationY(top);
      fixView.setTranslationY(top);
      final int topOffset = HeaderView.getTopOffset();
      top -= topOffset;
      checkInputEnabled(top);
      chatSearchView.setTranslationY(top);
      if (lickView != null) {
        lickView.setTranslationY(top);
        float factor = top > topOffset ? 0f : 1f - ((float) top / (float) topOffset);
        lickView.setFactor(factor);
        headerView.getFilling().setShadowAlpha(factor);
      }
      if (top == 0 && needUpdateSearchMode) {
        super.updateSearchMode(true);
        needUpdateSearchMode = false;
      } else if (autoScrollFinished && !tgx101LeavingSearch && top - tgx101BPull > 0 && inSearchMode() && getSearchTransformFactor() == 1f) {
        // searching, the sheet is kept at the top by scrolling the chats up under it — but not the part the finger pulled it
        // down (emulator 20:00: the pull's every move scrolled the chats as much again, the first row went under the title)
        final boolean applying = tgx101BApplying;
        tgx101BApplying |= tgx101FoundRoom() > 0; // not the finger: goes where it is put (not over the keyboard on Android 4–10: the first row went under the title)
        try {
          recyclerView.scrollBy(0, top - tgx101BPull);
        } finally {
          tgx101BApplying = applying;
        }
      }
      if (folderSelectorLayout != null) {
        View boundView = folderSelectorLayout.getBoundView();
        if (boundView != null && boundView.getTranslationY() != headerView.getTranslationY()) {
          boundView.setTranslationY(headerView.getTranslationY());
          boundView.requestLayout();
        }
      }
    }
  }

  private boolean preventAutoScroll;

  private final LongSparseArray<TGFoundChat> selectedChats = new LongSparseArray<>();
  private final LongList selectedChatIds = new LongList(10);

  // the topic chosen in a group with topics, by the group
  private final LongSparseArray<TdApi.ForumTopicInfo> tgx101Topics = new LongSparseArray<>();

  private @Nullable TdApi.MessageTopic tgx101Topic (long chatId) {
    TdApi.ForumTopicInfo info = tgx101Topics.get(chatId);
    return info != null ? new TdApi.MessageTopicForum(info.forumTopicId) : null;
  }

  /** a ticked chat's name, with the topic it goes to */
  private String tgx101TitleOf (TGFoundChat chat, boolean shortOne) {
    String title = String.valueOf(shortOne ? chat.getSingleLineTitle() : chat.getFullTitle());
    TdApi.ForumTopicInfo info = tgx101Topics.get(chat.getAnyId());
    return info != null ? title + " › " + info.name : title;
  }

  private boolean isChecked (long chatId) {
    return selectedChats.get(chatId) != null;
  }

  private boolean hasSelectedAnything;

  private boolean processSingleTap (TGFoundChat chat) {
    // TGx101 (approved mockup «Пересылка: капсулы», user 2026-10-20): Saved is picked as any chat when forwarding —
    // it sent at once with no chance to drop the sender's name
    if (mode == MODE_MESSAGES) return false;
    if (mode == MODE_TEXT && getArgumentsStrict().tgx101Quote) return false; // a quote: room for the comment under it, Saved too
    if (!hasSelectedAnything && chat.isSelfChat() && selectedChats.size() == 0) {
      selectedChats.put(chat.getAnyId(), chat);
      selectedChatIds.append(chat.getAnyId());
      sendMessages(false, true, null);
      return true;
    }
    return false;
  }

  private boolean hasVoiceOrVideoMessageContent () {
    Args args = getArgumentsStrict();
    switch (mode) {
      case MODE_TELEGRAM_FILES: {
        for (MediaItem item : args.telegramFiles) {
          TdApi.InputMessageContent content = item.createShareContent();
          if (content.getConstructor() == TdApi.InputMessageVoiceNote.CONSTRUCTOR ||
            content.getConstructor() == TdApi.InputMessageVideoNote.CONSTRUCTOR) {
            return true;
          }
        }
        break;
      }
      case MODE_MESSAGES: {
        for (TdApi.Message message : args.messages) {
          if (Td.isVoiceNote(message.content) || Td.isVideoNote(message.content)) {
            return true;
          }
        }
        break;
      }
      case MODE_CUSTOM_CONTENT: {
        return
          Td.isVoiceNote(args.customContent) || Td.isVideoNote(args.customContent);
      }
    }
    return false;
  }

  private CharSequence getErrorMessage (long chatId) {
    Args args = getArgumentsStrict();
    TdApi.Chat chat = tdlib.chatStrict(chatId);

    CharSequence slowModeRestrictionText = tdlib().getSlowModeRestrictionText(chatId);
    if (slowModeRestrictionText != null) {
      return slowModeRestrictionText;
    }

    switch (mode) {
      case MODE_TEXT: {
        return tdlib.getBasicMessageRestrictionText(chat);
      }
      case MODE_FILES: {
        return tdlib.getDefaultRestrictionText(chat, RightId.SEND_DOCS);
      }
      case MODE_STICKER: {
        return tdlib.getStickerRestrictionText(chat);
      }
      case MODE_CUSTOM: {
        return args.customDelegate.generateErrorMessageForChat(chatId);
      }
      case MODE_CUSTOM_CONTENT: {
        return tdlib.getRestrictionText(chat, args.customContent);
      }
      case MODE_TELEGRAM_FILES: {
        for (MediaItem item : args.telegramFiles) {
          CharSequence restrictionText = tdlib.getRestrictionText(chat, item.createShareContent());
          if (restrictionText != null)
            return restrictionText;
        }
        break;
      }
      case MODE_MESSAGES: {
        int index = 0;
        for (TdApi.Message message : args.messages) {
          TdApi.MessageProperties properties = messageProperties[index];
          index++;
          if (ChatId.isSecret(chatId)) {
            if (!properties.canBeCopiedToSecretChat)
              return Lang.getString(R.string.SecretChatForwardError);
            TdApi.ForwardMessages function = new TdApi.ForwardMessages(chatId, null, message.chatId, new long[] {message.id}, new TdApi.MessageSendOptions(null, false, false, false, false, 0, false, null, 0, 0, true), needHideAuthor, needRemoveCaptions);
            TdApi.Object check = tdlib.clientExecute(function, 1000L);
            if (check instanceof TdApi.Error) {
              return TD.toErrorString(check);
            }
          }

          if (message.content.getConstructor() == TdApi.MessagePoll.CONSTRUCTOR && !((TdApi.MessagePoll) message.content).poll.isAnonymous && tdlib.isChannel(chatId))
            return Lang.getString(R.string.PollPublicForwardHint);

          if (Td.isVoiceNote(message.content) || Td.isVideoNote(message.content)) {
            CharSequence restrictionText = tdlib.getVoiceVideoRestrictionText(chat, Td.isVideoNote(message.content));
            if (restrictionText != null)
              return restrictionText;
          }

          CharSequence restrictionText = tdlib.getRestrictionText(chat, message);
          if (restrictionText != null)
            return restrictionText;
        }
        break;
      }
    }
    return null;
  }

  /** the tick in every cell of the chat: one opened last also has its own place below */
  private void tgx101ShowTick (long chatId, boolean isChecked, boolean animated) {
    List<ListItem> items = adapter.getItems();
    for (int i = 0; i < items.size(); i++) {
      if (items.get(i).getLongId() != chatId || !(items.get(i).getData() instanceof TGFoundChat)) continue;
      View cell = recyclerView.getLayoutManager().findViewByPosition(i);
      if (cell instanceof VerticalChatView) {
        ((VerticalChatView) cell).setIsChecked(isChecked, animated && cell.getBottom() > 0 && cell.getTop() < recyclerView.getHeight());
      } else {
        adapter.notifyItemChanged(i); // off screen, kept bound with the old tick
      }
    }
  }

  @Nullable
  private View findVisibleChatView (long chatId) {
    int i = adapter.indexOfViewByLongId(chatId);
    if (i != -1) {
      // (emulator 2026-12-24, no tick on a chat picked in the search): the search keeps a screen of room under the grid, and
      // the list counts nothing over its padding as visible — the cell itself is looked at
      View cell = recyclerView.getLayoutManager().findViewByPosition(i);
      if (cell != null && cell.getBottom() > 0 && cell.getTop() < recyclerView.getHeight()) return cell;
    }
    return null;
  }

  private boolean showErrorMessage (View anchorView, long chatId, boolean includeTitle) {
    CharSequence errorMessage = getErrorMessage(chatId);
    if (errorMessage != null) {
      if (anchorView == null) {
        anchorView = findVisibleChatView(chatId);
        includeTitle = includeTitle && anchorView == null;
      }
      if (anchorView == null && isExpanded) {
        anchorView = isSendHidden ? okButton : sendButton;
      }
      if (includeTitle) {
        errorMessage = Lang.getString(R.string.format_chatAndError, (target, argStart, argEnd, argIndex, needFakeBold) -> argIndex == 0 ? Lang.boldCreator().onCreateSpan(target, argStart, argEnd, argIndex, needFakeBold) : null, tdlib.chatTitle(chatId), errorMessage);
      }
      if (anchorView != null) {
        context().tooltipManager().builder(anchorView).icon(R.drawable.baseline_warning_24).show(tdlib, errorMessage).hideDelayed();
      } else {
        UI.showToast(errorMessage, Toast.LENGTH_SHORT);
      }
      return true;
    }
    return false;
  }

  // TGx101 (user 2026-12-16, mockup «вариант 2»): the list from the bottom — see Tgx101ShareList

  private Tgx101ShareList tgx101List;

  private int tgx101ListFolder;
  private static final String TGX101_SHARE_LIST_KEY = "tgx101_share_list";

  /** (group 2026-12-19 14:18 «оставляем только одно окно поделиться (сетка), второе ещё не доработано»): the list is kept
   *  in the code, its setting hidden and a choice made before not taken — everyone gets the grid.
   *  (user 2026-12-20 «ты включай это обязательно»): the grid/list setting shown again */
  public static final boolean TGX101_LIST_AVAILABLE = true;

  public static boolean tgx101ListMode () {
    return TGX101_LIST_AVAILABLE && Settings.instance().pmc().getBoolean(TGX101_SHARE_LIST_KEY, false);
  }

  public static void setTgx101ListMode (boolean list) {
    Settings.instance().pmc().putBoolean(TGX101_SHARE_LIST_KEY, list);
  }

  private boolean tgx101ListFolders () {
    return Settings.instance().chatFoldersEnabled() && TD.isChatListMain(getArgumentsStrict().chatList != null ? getArgumentsStrict().chatList : ChatPosition.CHAT_LIST_MAIN) && tdlib.chatFolderCount() > 0;
  }

  /** sends with the list's comment; the options come only from the hold on «Send» (as the reference), never from saved chips */
  private void tgx101ListSend (String comment, TdApi.MessageSendOptions options, boolean openChat, boolean hideAuthor, boolean removeCaptions) {
    if (selectedChats.size() == 0) return;
    needHideAuthor = hideAuthor;
    needRemoveCaptions = removeCaptions;
    forceSendWithoutSound = false;
    if (inputView != null) inputView.setInput(comment, false, false);
    org.thunderdog.challegram.Tgx101Diag.mark("share list: send to " + selectedChats.size() + " (no name " + hideAuthor + ", no captions " + removeCaptions + ", silent " + (options != null && options.disableNotification) + ", open " + openChat + ")");
    performSend(false, options != null ? options : Td.newSendOptions(), openChat);
  }

  /** (user 2026-12-16 «как в айфоне»): a tap on a chat, nothing chosen yet — the chat opens over where the person was
   *  (Back returns there) with the messages waiting over its field */
  private boolean tgx101OpenWithForward (View view, TGFoundChat chat) {
    if (mode != MODE_MESSAGES || selectedChats.size() > 0) return false;
    return tgx101GoToChat(view, chat, false, false, null);
  }

  private boolean tgx101GoToChat (View view, TGFoundChat chat, boolean noName, boolean noCaptions, @Nullable String comment) {
    if (tgx101Leaving || isSent || isDestroyed()) return true; // the second tap while the window goes away
    final long chatId = chat.getAnyId();
    if (mode == MODE_MESSAGES && messageProperties == null) {
      // tapped before the messages' own rights came: they are asked, then it goes
      reloadMessageProperties(properties -> { if (properties != null) tgx101GoToChat(null, chat, noName, noCaptions, comment); });
      return true;
    }
    if (showErrorMessage(view, chatId, false)) return true; // can't go there: the reason is shown
    if (tdlib.isForum(chatId) && tgx101Topics.get(chatId) == null) {
      Tgx101TopicsController.pickTopic(this, chatId, info -> {
        tgx101Topics.put(chatId, info);
        tgx101GoToChat(null, chat, noName, noCaptions, comment);
        tgx101Topics.remove(chatId);
      });
      return true;
    }
    final TdApi.MessageTopic topicId = tgx101Topic(chatId);
    final Args args = getArgumentsStrict();
    final TdApi.Message[] messages = mode == MODE_MESSAGES ? args.messages : null;
    final MessagesController.Tgx101PendingShare share = messages == null ? tgx101PendingShare(args) : null;
    org.thunderdog.challegram.Tgx101Diag.mark("share: open the chat with " + (messages != null ? messages.length + " message(s)" : "a share, mode " + mode) + " over its field");
    Tgx101ShareOrder.recordShare(tdlib, chat.getChatId());
    tgx101Leaving = true;
    final Tdlib tdlib = this.tdlib;
    final Tgx101ForwardEdit edit = tgx101Edit;
    final BaseActivity activity = context();
    final PopupLayout own = popupLayout;
    popupLayout.hideWindow(true);
    if (args.after != null) args.after.run(); // the ticks in the chat it came from, the open photo — as after a send
    activity.tgx101CloseWindowsForChat(own); // what stood under the share window would cover the chat
    final ViewController<?> top = activity.navigation().getCurrentStackItem();
    final me.vkryl.core.lambda.RunnableData<MessagesController> attach = c -> {
      if (messages != null) {
        c.tgx101SetPendingForward(messages, noName, noCaptions, comment);
        if (edit != null) c.tgx101SetForwardEdit(edit);
      }
      else c.tgx101SetPendingShare(share, comment);
    };
    if (top instanceof MessagesController && top.tdlib() == tdlib && ((MessagesController) top).tgx101ShowsExactly(chatId, topicId)) {
      attach.runWithData((MessagesController) top); // the same chat: only the bar
      return true;
    }
    // (Vivo 2026-12-24 14:08:59, repeated on the emulator): the keyboard that was up in the chat left behind was given back
    // while the other chat was sliding in — it rose there, the field jumped with it. It comes back only in its own chat
    activity.tgx101ForgetInputRestore();
    final org.thunderdog.challegram.navigation.NavigationController navigation = activity.navigation();
    tgx101WhenNavigationFree(activity, 0, () -> {
      org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters open = new org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters().keepStack();
      open.tgx101IgnoreTopics = true;
      open.messageTopicId = topicId;
      if (topicId == null) MessagesController.tgx101NoTopicsUnderChatId = chatId;
      tdlib.ui().openChat(top != null && top.tdlib() == tdlib ? top : this, chatId, open); // (shared as another account: its own chat)
      tgx101Attach(navigation, tdlib, chatId, topicId, attach, 0);
    });
    return true;
  }

  // (emulator 2026-12-24: two messages ticked in a chat, forwarded by a tap — the window went away and no chat opened): the
  // chat they came from was still closing its ticks, and a chat asked for meanwhile is refused without a word
  private static void tgx101WhenNavigationFree (BaseActivity activity, int tries, Runnable act) {
    UI.post(() -> {
      if (tries < 60 && activity.isNavigationBusy()) tgx101WhenNavigationFree(activity, tries + 1, act);
      else act.run();
    }, tries == 0 ? 120 : 25);
  }

  private static void tgx101Attach (org.thunderdog.challegram.navigation.NavigationController navigation, Tdlib tdlib, long chatId, @Nullable TdApi.MessageTopic topicId, me.vkryl.core.lambda.RunnableData<MessagesController> attach, int tries) {
    ViewController<?> c = navigation != null ? navigation.getCurrentStackItem() : null;
    if (c instanceof MessagesController && c.tdlib() == tdlib && ((MessagesController) c).tgx101ShowsExactly(chatId, topicId)) {
      attach.runWithData((MessagesController) c);
    } else if (tries < 40) {
      UI.post(() -> tgx101Attach(navigation, tdlib, chatId, topicId, attach, tries + 1), 50);
    } else {
      org.thunderdog.challegram.Tgx101Diag.mark("share: the chat didn't open in 2 s, what was shared is dropped");
    }
  }

  private MessagesController.Tgx101PendingShare tgx101PendingShare (Args args) {
    final String preview = tgx101Preview(args);
    return new MessagesController.Tgx101PendingShare() {
      @NonNull
      @Override
      public String preview () {
        return preview;
      }

      @NonNull
      @Override
      public ArrayList<TdApi.Function<?>> functions (long chatId, @Nullable TdApi.MessageTopic topicId, @Nullable TdApi.FormattedText comment, TdApi.MessageSendOptions options) {
        ArrayList<TdApi.Function<?>> functions = new ArrayList<>();
        if (!tgx101AddFunctions(args, chatId, topicId, tdlib.chat(chatId), comment, options, functions)) functions.clear();
        return functions;
      }
    };
  }

  private String tgx101Preview (Args args) {
    switch (mode) {
      case MODE_TEXT:
        return args.text.text;
      case MODE_FILES:
        return args.files.length == 1 ? U.getFileName(args.files[0].path) : Lang.plural(R.string.xFiles, args.files.length);
      case MODE_CONTACT:
        return TD.getUserName(args.contactUser);
      case MODE_STICKER:
        return Lang.getString(R.string.Sticker);
      case MODE_GAME:
        return args.game.title;
      case MODE_CUSTOM_CONTENT:
        if (args.tgx101Song != null && !StringUtils.isEmpty(args.tgx101Song.title)) {
          return StringUtils.isEmpty(args.tgx101Song.performer) ? args.tgx101Song.title : args.tgx101Song.performer + " — " + args.tgx101Song.title;
        }
        return tgx101Preview(Collections.singletonList(args.customContent));
      case MODE_CUSTOM: {
        String preview = args.customDelegate.tgx101Preview();
        if (!StringUtils.isEmpty(preview)) return preview;
        break;
      }
      case MODE_TELEGRAM_FILES: {
        List<TdApi.InputMessageContent> contents = new ArrayList<>();
        for (MediaItem item : args.telegramFiles) contents.add(item.createShareContent());
        return tgx101Preview(contents);
      }
    }
    return Lang.getString(R.string.File);
  }

  /** in a line: the text, the file's name, «Photo», «3 files» */
  public static String tgx101Preview (List<TdApi.InputMessageContent> contents) {
    if (contents.size() > 1) return Lang.plural(R.string.xFiles, contents.size());
    TdApi.InputMessageContent content = contents.isEmpty() ? null : contents.get(0);
    if (content instanceof TdApi.InputMessageText) return ((TdApi.InputMessageText) content).text.text;
    if (content instanceof TdApi.InputMessagePhoto) return Lang.getString(R.string.ChatContentPhoto);
    if (content instanceof TdApi.InputMessageVideo) return Lang.getString(R.string.ChatContentVideo);
    if (content instanceof TdApi.InputMessageAnimation) return Lang.getString(R.string.ChatContentAnimation);
    if (content instanceof TdApi.InputMessageSticker) return Lang.getString(R.string.Sticker);
    if (content instanceof TdApi.InputMessageVoiceNote) return Lang.getString(R.string.ChatContentVoice);
    if (content instanceof TdApi.InputMessageVideoNote) return Lang.getString(R.string.ChatContentRoundVideo);
    if (content instanceof TdApi.InputMessageDocument) {
      TdApi.InputFile file = ((TdApi.InputMessageDocument) content).document.document;
      if (file instanceof TdApi.InputFileLocal) return U.getFileName(((TdApi.InputFileLocal) file).path);
    }
    return Lang.getString(R.string.File);
  }

  private boolean tgx101ListCanCopy () {
    if (mode != MODE_MESSAGES || messageProperties == null) return false;
    for (TdApi.MessageProperties p : messageProperties) if (!p.canBeCopied) return false;
    return true;
  }

  private HapticMenuHelper.MenuItem tgx101NoNameItem, tgx101NoCaptionsItem;

  private List<HapticMenuHelper.MenuItem> tgx101ListOptionItems () {
    List<HapticMenuHelper.MenuItem> items = new ArrayList<>(2);
    // (emulator h69: «No captions» on, the person bubble crossed out, but «No name» unticked) — the tick shows what is sent
    tgx101NoNameItem = new HapticMenuHelper.MenuItem(R.id.btn_hideAuthor, Lang.getString(R.string.Tgx101ForwardNoName), R.drawable.baseline_person_24).setIsCheckbox(true, tgx101ListNoName());
    tgx101NoNameItem.tgx101CrossOut = true; // the person crossed out, not a tick
    items.add(tgx101NoNameItem);
    tgx101NoCaptionsItem = null;
    if (tgx101ListCanDropCaptions()) {
      tgx101NoCaptionsItem = new HapticMenuHelper.MenuItem(R.id.btn_removeCaptions, Lang.getString(R.string.Tgx101ForwardNoCaptions), R.drawable.baseline_file_caption_24).setIsCheckbox(true, tgx101ListNoCaptions());
      tgx101NoCaptionsItem.tgx101CrossOut = true;
      items.add(tgx101NoCaptionsItem);
    }
    return items;
  }

  private static void tgx101SetTick (@Nullable HapticMenuHelper.MenuItem item, boolean on) {
    if (item == null || item.isCheckboxSelected == on) return;
    item.isCheckboxSelected = on;
    if (item.isCheckboxSelectedAnimated != null) item.isCheckboxSelectedAnimated.setValue(on, true);
  }

  private boolean tgx101ListOptionClick (View view, HapticMenuHelper.MenuItem item, Tgx101ShareList.MenuDecor decor) {
    boolean on = item.isCheckboxSelected;
    if (view.getId() == R.id.btn_hideAuthor) {
      Settings.instance().pmc().putBoolean("tgx101_fwd_no_name", on);
      if (!on) { // the name back: captions can't be dropped without dropping it
        Settings.instance().pmc().putBoolean("tgx101_fwd_no_captions", false);
        tgx101SetTick(tgx101NoCaptionsItem, false);
      }
    } else {
      Settings.instance().pmc().putBoolean("tgx101_fwd_no_captions", on);
      if (on) { // no captions means no name
        Settings.instance().pmc().putBoolean("tgx101_fwd_no_name", true);
        tgx101SetTick(tgx101NoNameItem, true);
      }
    }
    org.thunderdog.challegram.Tgx101Diag.mark("share list: " + (view.getId() == R.id.btn_hideAuthor ? "no name " : "no captions ") + on);
    decor.onOptionsChanged();
    return true;
  }

  /** the list's «without the name» (kept, the same as the grid's chip); «without captions» drops the name too */
  private boolean tgx101ListNoName () {
    return tgx101ListCanCopy() && (Settings.instance().pmc().getBoolean("tgx101_fwd_no_name", false) || tgx101ListNoCaptions());
  }

  private boolean tgx101ListNoCaptions () {
    return tgx101ListCanDropCaptions() && Settings.instance().pmc().getBoolean("tgx101_fwd_no_captions", false);
  }

  private boolean tgx101ListCanDropCaptions () {
    if (!tgx101ListCanCopy()) return false;
    TdApi.Message[] messages = getArgumentsStrict().messages;
    for (TdApi.Message m : messages) if (!Td.isText(m.content) && TD.canCopyText(m)) return true;
    return false;
  }

  private Tgx101ShareList.Host tgx101ListHost () {
    return new Tgx101ShareList.Host() {
      @Override
      public List<TGFoundChat> chats () {
        List<TGFoundChat> chats = getDisplayingChats();
        return chats != null ? chats : Collections.emptyList();
      }

      @Override
      public boolean isChecked (long chatId) {
        return ShareController.this.isChecked(chatId);
      }

      @Override
      public boolean openChat (View view, TGFoundChat chat) {
        return tgx101OpenWithForward(view, chat);
      }

      @Override
      public void toggle (View view, TGFoundChat chat, Runnable after) {
        if (!processSingleTap(chat)) {
          toggleChecked(view, chat, ok -> after.run());
        }
      }

      @Override
      public CharSequence[] folderNames () {
        if (!tgx101ListFolders()) return new CharSequence[] {Lang.getString(R.string.CategoryMain)};
        TdApi.ChatFolderInfo[] folders = tdlib.chatFolders();
        CharSequence[] names = new CharSequence[folders.length + 1];
        names[0] = Lang.getString(R.string.CategoryMain);
        for (int i = 0; i < folders.length; i++) names[i + 1] = TD.toCharSequence(folders[i].name);
        return names;
      }

      @Override
      public int currentFolder () {
        return tgx101ListFolder;
      }

      @Override
      public void selectFolder (int index) {
        TdApi.ChatFolderInfo[] folders = tdlib.chatFolders();
        if (index == 0 || index - 1 >= folders.length) {
          tgx101ListFolder = 0;
          displayChatList(Lang.getString(R.string.CategoryMain), ChatPosition.CHAT_LIST_MAIN);
        } else {
          tgx101ListFolder = index;
          TdApi.ChatFolderInfo folder = folders[index - 1];
          displayChatList(TD.toCharSequence(folder.name), new TdApi.ChatListFolder(folder.id));
        }
      }

      @Override
      public void search (String query, me.vkryl.core.lambda.RunnableData<List<TGFoundChat>> result) {
        tdlib.client().send(new TdApi.SearchChats(query, null, 50), object -> {
          List<TGFoundChat> found = new ArrayList<>();
          if (object.getConstructor() == TdApi.Chats.CONSTRUCTOR) {
            for (long chatId : org.thunderdog.challegram.data.Tgx101OwnNames.withFound(tdlib, query, ((TdApi.Chats) object).chatIds)) {
              TdApi.Chat chat = tdlib.chat(chatId);
              if (chat != null) found.add(newChat(displayingChatList, chat));
            }
          }
          result.runWithData(found);
        });
      }

      @Override
      public int selectedCount () {
        return selectedChats.size();
      }

      @Override
      public List<TGFoundChat> selectedChats () {
        List<TGFoundChat> chats = new ArrayList<>(selectedChatIds.size());
        for (int i = 0; i < selectedChatIds.size(); i++) {
          TGFoundChat chat = selectedChats.get(selectedChatIds.get(i));
          if (chat != null) chats.add(chat);
        }
        return chats;
      }

      @Override
      public CharSequence selectedNames () {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < selectedChatIds.size(); i++) {
          TGFoundChat chat = selectedChats.get(selectedChatIds.get(i));
          if (chat == null) continue;
          names.add(chat.isSelfChat() ? Lang.getString(R.string.SavedMessages) : tgx101TitleOf(chat, true));
        }
        return android.text.TextUtils.join(", ", names);
      }

      @Override
      public void send (String comment) {
        tgx101ListSend(comment, null, false, tgx101ListNoName(), tgx101ListNoCaptions());
      }

      @Override
      public boolean noNameAvailable () {
        return tgx101ListCanCopy();
      }

      @Override
      public boolean noNameOn () {
        return tgx101ListNoName();
      }

      @Override
      public boolean noCaptionsAvailable () {
        return tgx101ListCanDropCaptions();
      }

      @Override
      public boolean noCaptionsOn () {
        return tgx101ListNoCaptions();
      }

      @Override
      public void setForwardOptions (boolean noName, boolean noCaptions) {
        Settings.instance().pmc().edit().putBoolean("tgx101_fwd_no_name", noName).putBoolean("tgx101_fwd_no_captions", noCaptions).apply();
        org.thunderdog.challegram.Tgx101Diag.mark("share list: the bubble — no name " + noName + ", no captions " + noCaptions);
      }

      @Override
      public void attachOptionsMenu (View view, Tgx101ShareList.MenuDecor decor) {
        new HapticMenuHelper(v -> {
          if (!tgx101ListCanCopy()) return null;
          return tgx101ListOptionItems();
        }, (v, parentView, item) -> tgx101ListOptionClick(v, item, decor), getThemeListeners(), null).attachToView(view);
      }

      @Override
      public ViewController<?> controller () {
        return ShareController.this;
      }

      @Override
      public void showHint (View anchor, CharSequence text) {
        context().tooltipManager().builder(anchor).show(tdlib, text).hideDelayed(2, java.util.concurrent.TimeUnit.SECONDS);
      }

      @Override
      public void attachSendMenu (View sendButton, java.util.function.Supplier<String> comment, Tgx101ShareList.MenuDecor decor) {
        // (user 2026-12-20): «without the name» / «without captions» are ticks that stay (the grid's chips keep the same
        // choice), not a way to send; «send and open» is gone; with several chats, who they are — a row over the menu
        final HapticMenuHelper helper = new HapticMenuHelper(view -> {
          if (selectedChats.size() == 0) return null;
          List<HapticMenuHelper.MenuItem> items = new ArrayList<>();
          if (tgx101ListCanCopy()) items.addAll(tgx101ListOptionItems());
          boolean canSilent = false, hasSecret = false;
          for (int i = 0; i < selectedChats.size(); i++) {
            long chatId = selectedChats.valueAt(i).getChatId();
            if (!tdlib.isSelfChat(chatId) && !ChatId.isSecret(chatId)) canSilent = true;
            if (selectedChats.valueAt(i).isSecret()) hasSecret = true;
          }
          if (canSilent) items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendNoSound, Lang.getString(R.string.SendNoSound), R.drawable.baseline_notifications_off_24));
          if (!hasSecret) items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendScheduled, Lang.tgx101SendLater(), R.drawable.baseline_date_range_24));
          if (selectedChats.size() == 1) {
            long chatId = selectedChats.valueAt(0).getChatId();
            long userId = ChatId.isUserChat(chatId) && !tdlib.isSelfChat(chatId) ? tdlib.chatUserId(chatId) : 0;
            if (userId != 0 && !tdlib.isBotChat(chatId)) {
              items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendOnceOnline, Lang.getString(R.string.SendOnceOnline), R.drawable.baseline_visibility_24).bindToLastSeenAvailability(tdlib, userId));
            }
          }
          return items;
        }, (view, parentView, item) -> {
          final int viewId = view.getId();
          if (viewId == R.id.btn_hideAuthor || viewId == R.id.btn_removeCaptions) {
            return tgx101ListOptionClick(view, item, decor);
          }
          if (selectedChats.size() == 0) return false;
          TdApi.MessageSendOptions defaults = getArgumentsStrict().defaultSendOptions;
          String text = comment.get();
          boolean noName = tgx101ListNoName(), noCaptions = tgx101ListNoCaptions();
          if (viewId == R.id.btn_sendNoSound) {
            tgx101ListSend(text, Td.newSendOptions(defaults, null, true), false, noName, noCaptions);
          } else if (viewId == R.id.btn_sendScheduled) {
            tdlib.ui().showScheduleOptions(ShareController.this, selectedChats.size() == 1 ? selectedChats.valueAt(0).getChatId() : 0, false, (sendOptions, disableMarkdown) -> tgx101ListSend(text, sendOptions, false, noName, noCaptions), defaults, null);
          } else if (viewId == R.id.btn_sendOnceOnline) {
            tgx101ListSend(text, Td.newSendOptions(defaults, new TdApi.MessageSchedulingStateSendWhenOnline()), false, noName, noCaptions);
          }
          return true;
        }, getThemeListeners(), null);
        helper.tgx101Header = context -> selectedChats.size() > 1 ? decor.header(context, helper::hideMenu) : null;
        helper.attachToView(sendButton);
      }

      @Override
      public void close () {
        if (popupLayout != null) popupLayout.hideWindow(true);
      }

      @Override
      public boolean showAccount () {
        return tgx101ShowAccountAvatar(); // (from another app, more than one account)
      }

      @Override
      public void pickAccount () {
        tgx101PickAccount();
      }
    };
  }

  private boolean toggleChecked (View view, TGFoundChat chat, RunnableBool after) {
    return toggleCheckedImpl(view, chat, after, true);
  }

  private final LongSet lockedChatIds = new LongSet();

  private boolean toggleCheckedImpl (View view, TGFoundChat chat, @Nullable RunnableBool after, boolean performAsyncChecks) {
    long chatId = chat.getAnyId();
    if (lockedChatIds.has(chatId)) {
      org.thunderdog.challegram.Tgx101Diag.mark("share tick: a tap while the chat's info is still asked — not counted");
      return false;
    }

    boolean result = !isChecked(chatId);

    if (result) {
      if (performAsyncChecks) {
        // FIXME: view recycling safety
        // By the time `after` is called, initial view could have been already recycled.
        // Current implementation relies on the quick response from GetUserFull,
        // however, there's a chance `view` could have been already taken by some other view.
        // Should be fixed inside `after` contents.
        if (ChatId.isUserChat(chatId) && hasVoiceOrVideoMessageContent()) {
          lockedChatIds.add(chatId);
          tdlib.cache().userFull(tdlib.chatUserId(chatId), userFullInfo -> {
            lockedChatIds.remove(chatId);
            toggleCheckedImpl(view, chat, after, false);
          });
          return false;
        } else if (ChatId.isSupergroup(chatId)) {
          lockedChatIds.add(chatId);
          tdlib.cache().supergroupFull(ChatId.toSupergroupId(chatId), supergroupFullInfo -> {
            lockedChatIds.remove(chatId);
            toggleCheckedImpl(view, chat, after, false);
          });
          return false;
        }
      }
      if ((mode == MODE_MESSAGES && messageProperties == null) || showErrorMessage(view, chatId, false)) {
        result = false;
      } else if (tdlib.isForum(chatId) && tgx101Topics.get(chatId) == null) {
        Tgx101TopicsController.pickTopic(this, chatId, info -> {
          if (isSent || tgx101Leaving) return;
          tgx101Topics.put(chatId, info);
          toggleCheckedImpl(view, chat, after, false);
        });
        return false;
      }
    }

    if (result) {
      selectedChats.put(chatId, chat);
      selectedChatIds.append(chatId);
      hasSelectedAnything = true;
    } else {
      selectedChats.remove(chatId);
      selectedChatIds.remove(chatId);
      tgx101Topics.remove(chatId);
    }
    // (user 2026-12-18 «выбрал человека, нажал Готово, смахнул — не спросило»): each tick written, so the journal tells
    org.thunderdog.challegram.Tgx101Diag.mark("share tick: " + (result ? "ticked" : "unticked") + (tgx101BSearch ? " in the search" : "") + ", " + selectedChatIds.size() + " ticked now");
    checkAbilityToSend();
    updateHeader();
    if (after != null) {
      after.runWithBool(result);
    }
    return result;
  }

  // (user 2026-12-20, «пускай в сетке тоже имена так же появляются красиво»): typed in and taken away letter by letter
  private Tgx101Typewriter tgx101HeaderTyping;

  private void tgx101TypeSubtitle (CharSequence text) {
    if (tgx101HeaderTyping == null) {
      tgx101HeaderTyping = new Tgx101Typewriter(headerCell, new Tgx101Typewriter.Target() {
        @Override public CharSequence current () { return headerCell.getSubtitle(); }
        @Override public void show (CharSequence t) { headerCell.setSubtitle(t); }
      });
    }
    tgx101HeaderTyping.type(text);
  }

  private void updateHeader () {
    if (selectedChats.size() == 0) {
      tgx101TypeSubtitle(Lang.lowercase(Lang.getString(tgx101ListMode() ? R.string.SelectChats : R.string.Tgx101ShareHoldHint)));
    } else if (selectedChats.size() == 1) {
      tgx101TypeSubtitle(tgx101TitleOf(selectedChats.valueAt(0), false));
    } else {
      final int size = selectedChatIds.size();
      int count = 0;
      final int limit = getMenuItemCount() > 1 ? 2 : 3;
      List<String> names = new ArrayList<>();
      int others = 0;
      for (int i = 0; i < size; i++) {
        long chatId = selectedChatIds.get(i);
        TGFoundChat chat = selectedChats.get(chatId);
        if (count == limit - 1 && size > limit) {
          others = size - count;
          break;
        }
        if (chat.isSelfChat()) {
          names.add(Lang.getString(R.string.SavedMessages));
        } else {
          names.add(tgx101TitleOf(chat, true));
        }
        count++;
      }
      tgx101TypeSubtitle(Lang.pluralChatTitles(names, others));
    }
  }

  private static final boolean OPEN_KEYBOARD_WITH_AUTOSCROLL = false;
  private boolean sendOnKeyboardClose;
  private TdApi.MessageSendOptions sendOnKeyboardCloseSendOptions;
  private boolean sendOnKeyboardCloseGoToChat;

  private void performSend (boolean needHideKeyboard, TdApi.MessageSendOptions finalSendOptions, boolean forceGoToChat) {
    // (user 2026-12-18): searching, the field holds the search — the comment's own words come back before anything is sent
    if (tgx101BSearch) tgx101CloseRowSearch();
    org.thunderdog.challegram.Tgx101Diag.mark("share picker: send (hide keyboard " + needHideKeyboard + ", go to chat " + forceGoToChat + ")");
    // (vivo 12:01 «кнопка отправить опять не работает»): the keyboard was already down — the send waited for it to close,
    // which never came, and every later tap was swallowed by the same wait; now: no keyboard, no wait — and a wait never
    // lasts more than 700 ms
    if (needHideKeyboard && !isKeyboardReallyVisible && !emojiShown) needHideKeyboard = false;
    if (needHideKeyboard) {
      if (!sendOnKeyboardClose) {
        sendOnKeyboardClose = true;
        sendOnKeyboardCloseSendOptions = finalSendOptions;
        sendOnKeyboardCloseGoToChat = forceGoToChat;
        hideSoftwareKeyboard();
        runOnUiThread(() -> {
          if (sendOnKeyboardClose && !isDestroyed()) {
            org.thunderdog.challegram.Tgx101Diag.mark("share picker: the keyboard did not report closing in 700 ms — sending anyway");
            sendOnKeyboardClose = false;
            sendMessages(sendOnKeyboardCloseGoToChat, false, sendOnKeyboardCloseSendOptions);
          }
        }, 700);
      }
    } else {
      sendMessages(forceGoToChat, false, finalSendOptions);
    }
  }

  private boolean selectedSelfChatOnly () {
    return selectedChats.size() == 1 && selectedChats.valueAt(0).isSelfChat();
  }

  private boolean hasSelectedSecretChats () {
    for (int i = 0; i < selectedChats.size(); i++) {
      if (selectedChats.valueAt(i).isSecret()) {
        return true;
      }
    }
    return false;
  }

  @Override
  public void onClick (View v) {
    final int viewId = v.getId();
    if (viewId == R.id.btn_send) {
      if (selectedChats.size() == 0) {
        if (canShareLink) {
          shareLink();
          // copyLink();
        }
      } else if (inputView != null && !selectedSelfChatOnly() && !tdlib.hasPremium() && inputView.hasOnlyPremiumFeatures()) {
        context().tooltipManager().builder(sendButton)
          .show(tdlib, Strings.buildMarkdown(this, Lang.getString(R.string.MessageContainsPremiumFeatures), null))
          .hideDelayed();
      } else {
        performSend(false, Td.newSendOptions(), false);
      }
    } else if (viewId == R.id.btn_done && tgx101BSearch) {
      tgx101CloseRowSearch(); // searching, the bubble is «Done»
    } else if (viewId == R.id.btn_done) {
      if (inputView != null && !selectedSelfChatOnly() && !tdlib.hasPremium() && inputView.hasOnlyPremiumFeatures()) {
        context().tooltipManager().builder(okButton)
          .show(tdlib, Strings.buildMarkdown(this, Lang.getString(R.string.MessageContainsPremiumFeatures), null))
          .hideDelayed();
      } else if (selectedChats.size() == 0) {
        hideSoftwareKeyboard();
      } else {
        performSend(true, Td.newSendOptions(), false);
      }
    } else if (viewId == R.id.share_comment_stub) {
      if (OPEN_KEYBOARD_WITH_AUTOSCROLL) {
        final int top = getTopEdge();
        openKeyboardUponFinishingAutoScroll = true;
        smoothScrollBy(top);
      }
    } else if (viewId == R.id.btn_emoji) {
      if (tgx101BSearch) return; // searching, it is the lens
      processEmojiClick();
    } else {
      ListItem item = (ListItem) v.getTag();
      TGFoundChat chat = (TGFoundChat) item.getData();
      final int itemId = item.getId();
      if (itemId == R.id.chat && tgx101ReorderMode) {
        return; // the order mode: taps tick nothing
      } else if (itemId == R.id.chat || itemId == R.id.search_chat) {
        boolean searching = tgx101BSearch || tgx101GridQuery != null || (TGX101_GRID_SEARCH && inSearchMode());
        if (!searching && !autoScrollFinished) return;
        if (selectedChats.size() > 0) {
          tgx101TickCell(v, chat);
        } else {
          tgx101TapChat(v, chat);
        }
      }
    }
  }

  // (user 2026-12-24 «один раз нажал — и открывается чат, оно там цитатой; по долгому удержанию выделяются, и можно сразу
  // несколько»): nothing ticked, a tap opens the chat with the shared over its field, nothing is sent by itself; a hold
  // ticks, and then taps tick more. Saved Messages take it at once — there is nobody to write a word to
  private void tgx101TapChat (View v, TGFoundChat chat) {
    if (tgx101Leaving || isSent) return;
    if (chat.isSelfChat() && !(mode == MODE_TEXT && getArgumentsStrict().tgx101Quote)) {
      if (selectedChats.size() > 0) return;
      org.thunderdog.challegram.Tgx101Diag.mark("share: a tap on Saved Messages — sent at once");
      selectedChats.put(chat.getAnyId(), chat);
      selectedChatIds.append(chat.getAnyId());
      sendMessages(false, true, null);
      return;
    }
    if (chat.getId() == 0) chat = new TGFoundChat(tdlib, chat.getList(), chat.getAnyId(), false);
    hideSoftwareKeyboard();
    if (inSearchMode()) Keyboard.hide(getSearchHeaderView(headerView).editView());
    tgx101GoToChat(v, chat, needHideAuthor, needRemoveCaptions, null);
  }

  private void tgx101TickCell (View v, TGFoundChat chat) {
    // (user 2026-12-17, mockup «выбор в поиске»: «во время поиска окно не должно закрываться — выбираю, аватарка
    // остаётся выделенной, поиск продолжается, пока не нажму Готово»): a tick in the search keeps it open; the picked
    // ones show as plates over the matches, and after «Done» glide to the grid's first places, the others making room
    final boolean searching = tgx101BSearch || tgx101GridQuery != null || (TGX101_GRID_SEARCH && inSearchMode());
    toggleChecked(v, chat, isChecked -> {
      // the cell may show another chat by now (the answer about a group comes a moment later)
      tgx101ShowTick(chat.getAnyId(), isChecked, true);
      if (searching) {
        if (isChecked) tgx101SearchPicked.put(chat.getAnyId(), chat); else tgx101SearchPicked.remove(chat.getAnyId());
        tgx101UpdatePickedPlates();
      }
    });
  }

  // ---- (user 2026-12-24 «нижнее меню у нас теперь пропадает, и его нет»): the field, the options and «Send» are there only
  // while a chat is ticked — they rise from the bottom over the grid and go back down, the grid's end rides with them

  private float tgx101BarShown = 1f, tgx101BarTarget = 1f;
  private android.animation.ValueAnimator tgx101BarAnimator;

  /** how far down the panel stands from its place */
  private float tgx101BarSlide () {
    return tgx101BarShown >= 1f || bottomWrap == null ? 0f : (1f - tgx101BarShown) * Math.max(bottomWrap.getMeasuredHeight(), Screen.dp(48f));
  }

  private void tgx101UpdateBar (boolean animated) {
    if (!tgx101Bubbles() || tgx101List != null || bottomWrap == null || okButton == null) return;
    final float target = selectedChats.size() > 0 && !tgx101ReorderMode ? 1f : 0f;
    if (tgx101BarTarget == target && animated) return;
    tgx101BarTarget = target;
    if (tgx101BarAnimator != null) tgx101BarAnimator.cancel();
    if (target == 0f && (emojiShown || (inputView != null && inputView.hasFocus()))) {
      hideSoftwareKeyboard(); // the last tick taken off while the comment was typed: its words stay for the next tick
      inputView.clearFocus();
    }
    if (!animated) {
      tgx101SetBarShown(target);
      return;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("share: the panel " + (target == 1f ? "comes up" : "goes down") + ", " + bottomWrap.getMeasuredHeight() + "px");
    tgx101BarAnimator = android.animation.ValueAnimator.ofFloat(tgx101BarShown, target);
    tgx101BarAnimator.setDuration(tgx101RealMs(target == 1f ? 240 : 200));
    tgx101BarAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    tgx101BarAnimator.addUpdateListener(a -> { if (!isDestroyed()) tgx101SetBarShown((float) a.getAnimatedValue()); });
    tgx101BarAnimator.start();
  }

  private void tgx101SetBarShown (float shown) {
    tgx101BarShown = shown;
    final int visibility = shown > 0f ? View.VISIBLE : View.INVISIBLE;
    for (View v : new View[] {bottomWrap, okButton, emojiButton, bottomShadow}) {
      if (v == null) continue;
      if (v.getVisibility() != visibility) v.setVisibility(visibility);
      if (v != bottomWrap) v.setAlpha(Math.min(1f, shown * 1.5f)); // the round ones stand over the system bar's strip
    }
    checkCommentPosition();
  }

  // ---- (user 2026-12-24 «кнопка „В избранное“ в трёх точках…» (from the second row's start since 2026-12-30) «подтверждение:
  // вы заменяете такого-то»): the ticked chats are pinned to the rows two to four

  private List<TGFoundChat> tgx101Pinnable (boolean pinned) {
    List<TGFoundChat> chats = new ArrayList<>();
    for (int i = 0; i < selectedChatIds.size(); i++) {
      TGFoundChat chat = selectedChats.get(selectedChatIds.get(i));
      if (chat != null && chat.getAnyId() != 0 && !chat.isSelfChat() && Tgx101ShareOrder.isPinned(tdlib, chat.getAnyId()) == pinned) chats.add(chat);
    }
    return chats;
  }

  private void tgx101PinPicked () {
    final int limit = calculateSpanCount() * Tgx101ShareOrder.MOVABLE_ROWS;
    List<TGFoundChat> picked = tgx101Pinnable(false);
    if (picked.size() > limit) picked = new ArrayList<>(picked.subList(0, limit));
    final List<Long> ids = new ArrayList<>();
    for (TGFoundChat chat : picked) ids.add(chat.getAnyId());
    if (ids.isEmpty()) return;
    final List<TGFoundChat> chats = picked;
    final List<Long> replaced = Tgx101ShareOrder.toReplace(tdlib, ids, limit);
    final Runnable pin = () -> {
      Tgx101ShareOrder.pin(tdlib, ids, replaced, limit);
      org.thunderdog.challegram.Tgx101Diag.mark("share order: pinned " + ids.size() + ", instead of " + replaced.size() + ", " + Tgx101ShareOrder.places(tdlib).size() + " kept");
      tgx101UntickAll();
      tgx101ShowPlaces(chats);
      UI.showToast(R.string.Tgx101SharePinned, Toast.LENGTH_SHORT);
    };
    if (replaced.isEmpty()) {
      pin.run();
      return;
    }
    StringBuilder names = new StringBuilder();
    int shown = replaced.size() > 4 ? 3 : replaced.size();
    for (int i = 0; i < shown; i++) {
      // the last picked ones take the places of the others: the first went to what was free
      names.append('\n').append(tdlib.chatTitle(replaced.get(i))).append(" → ").append(chats.get(chats.size() - replaced.size() + i).getFullTitle());
    }
    if (shown < replaced.size()) names.append('\n').append(Lang.getString(R.string.Tgx101ShareCloseMore, replaced.size() - shown));
    PopupLayout ask = showOptions(replaced.size() == 1 ? Lang.getString(R.string.Tgx101SharePinReplaceOne, limit, tdlib.chatTitle(replaced.get(0)), chats.get(chats.size() - 1).getFullTitle()) : Lang.getString(R.string.Tgx101SharePinReplace, limit) + names,
      new int[] {R.id.btn_tgx101SharePin, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.Tgx101SharePinReplaceDo), Lang.getString(R.string.Cancel)},
      new int[] {OptionColor.BLUE, OptionColor.NORMAL},
      new int[] {R.drawable.deproko_baseline_pin_24, R.drawable.baseline_cancel_24},
      (itemView, optionId) -> {
        if (optionId == R.id.btn_tgx101SharePin) pin.run();
        return true;
      });
    if (ask != null) ask.tgx101SetKeepsDim();
  }

  private void tgx101UnpinPicked () {
    List<TGFoundChat> chats = tgx101Pinnable(true);
    for (TGFoundChat chat : chats) Tgx101ShareOrder.unpin(tdlib, chat.getAnyId());
    org.thunderdog.challegram.Tgx101Diag.mark("share order: unpinned " + chats.size() + ", " + Tgx101ShareOrder.places(tdlib).size() + " kept");
    tgx101UntickAll();
    UI.showToast(R.string.Tgx101ShareUnpinned, Toast.LENGTH_SHORT);
  }

  private void tgx101UntickAll () {
    List<Long> ids = new ArrayList<>();
    for (int i = 0; i < selectedChatIds.size(); i++) ids.add(selectedChatIds.get(i));
    selectedChats.clear();
    selectedChatIds.clear();
    tgx101SearchPicked.clear();
    for (long id : ids) tgx101ShowTick(id, false, true);
    checkAbilityToSend();
    updateHeader();
  }

  /** the pinned ones glide to their places right away */
  private void tgx101ShowPlaces (List<TGFoundChat> fresh) {
    List<TGFoundChat> all = getDisplayingChats();
    if (all == null || isDestroyed() || tgx101GridQuery != null || !TD.isChatListMain(displayingChatList)) return;
    List<TGFoundChat> target = new ArrayList<>(all);
    List<TGFoundChat> own = new ArrayList<>(all);
    own.removeAll(tgx101RecentCells);
    for (TGFoundChat chat : fresh) if (!tgx101BHas(own, chat.getAnyId())) target.add(tgx101RecentCells.contains(chat) ? newChat(displayingChatList, chat.getChat()) : chat); // found past the loaded part
    tgx101PutPlaced(target);
    androidx.recyclerview.widget.DefaultItemAnimator glide = new androidx.recyclerview.widget.DefaultItemAnimator();
    glide.setMoveDuration(320L);
    glide.setAddDuration(220L);
    glide.setSupportsChangeAnimations(false);
    UI.cancel(dropAnimator);
    recyclerView.setItemAnimator(glide);
    final int end = Math.min(target.size(), calculateSpanCount() * (1 + Tgx101ShareOrder.MOVABLE_ROWS));
    for (int i = 0; i < end; i++) tgx101MoveOne(all, target.get(i), i);
    recyclerView.invalidateItemDecorations();
    UI.post(dropAnimator, 700L);
  }

  private void setSmoothScrollFactor (float factor) {
    if (!autoScrollFinished && currentScrollBy != 0) {
      int scrollBy = (int) ((float) currentScrollBy * factor);
      int by = scrollBy - lastScrollBy;
      recyclerView.scrollBy(0, by);
      lastScrollBy = scrollBy;
    }
  }

  private int currentScrollBy, lastScrollBy;

  private int totalScrollingBy;
  private boolean autoScrolling;

  private static final boolean PREVENT_HEADER_ANIMATOR = false; // TODO

  @Override
  protected boolean launchCustomHeaderTransformAnimator (boolean open, int transformMode, Animator.AnimatorListener listener) {
    return PREVENT_HEADER_ANIMATOR && open && getTopEdge() > 0;
  }

  private void smoothScrollBy (int y) {
    if (y == 0) {
      recyclerView.stopScroll();
    }
    setAutoScrollFinished(false);
    /*FIXME replace with
    currentScrollBy = y;
    lastScrollBy = 0;*/
    if (PREVENT_HEADER_ANIMATOR) {
      totalScrollingBy = y;
      autoScrolling = true;
    }
    // the search rise (and its way back) on the same soft curve as the comment field's, 300 ms whatever the distance
    recyclerView.smoothScrollBy(0, y, TGX101_KEYBOARD_CURVE, 300);
  }

  private static final boolean TGX101_OWN_SEARCH_RISE = true;

  @Override
  protected Interpolator getSearchTransformInterpolator () {
    return AnimatorUtils.DECELERATE_INTERPOLATOR;
  }

  @Override
  protected long getSearchTransformDuration () {
    return 220l;
  }

  private int calculateSpanCount () {
    // (emulator h69, split screen: the top half 1080×1062 counts as landscape — 4 per row, the bottom half 1080×1147 —
    // 5): a split window goes by its width whatever its shape
    BaseActivity activity = UI.getUiContext();
    boolean split = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity != null && activity.isInMultiWindowMode();
    if (UI.isLandscape() && !split) {
      int itemWidth = Screen.smallestSide() / 4;
      return Screen.currentWidth() / itemWidth;
    } else {
      // (user 2026-12-20 «давай по ширине»): as many as get at least 80 dp each — 5 on a wide screen or a small display
      // size, 4 on usual and narrow ones where names would be cut more; never past 6 (a tablet kept its 4 big cells)
      return Math.max(4, Math.min(6, Screen.currentWidth() / Screen.dp(80f)));
    }
  }

  @Override
  public void run () {
    int spanCount = calculateSpanCount();
    GridLayoutManager manager = (GridLayoutManager) recyclerView.getLayoutManager();
    if (manager.getSpanCount() != spanCount) {
      manager.setSpanCount(spanCount);
      decoration.setSpanCount(spanCount);
      recyclerView.invalidateItemDecorations();
    }
  }

  // TGx101 (user 2026-11-29 «это окно хорошо бы смахивать свайпом, но не резким»): with the list at its top a pull down
  // takes the whole window along under the finger; let go far or fast enough and it slides away, else it settles back
  private float tgx101PullStartY, tgx101PullLastY;
  private long tgx101PullLastT;
  private float tgx101PullSpeed; // px/ms, down is positive
  private boolean tgx101Pulling, tgx101PullChecked;

  private void tgx101AddPullToClose (RecyclerView list) {
    list.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
      @Override
      public boolean onInterceptTouchEvent (@NonNull RecyclerView rv, @NonNull MotionEvent e) {
        return tgx101OnPull(rv, e);
      }

      @Override
      public void onTouchEvent (@NonNull RecyclerView rv, @NonNull MotionEvent e) {
        tgx101OnPull(rv, e);
      }
    });
  }

  private boolean tgx101CardPulling;
  private int tgx101SearchScrollLogs; // (emulator 19:57: the grid moved ~160 px as a pull began while searching) — who moves it
  private int tgx101CardPullFrom, tgx101CardOver;
  private int tgx101ScrollLogs;
  private int tgx101CardMoves;
  private long tgx101PullDownT;

  /** searching: the first row of chats is wholly in sight under the title (vivo h85: the grid's own scroll estimate said
   *  «at the start» with two rows still under the title) */


  private boolean tgx101SearchChatsAtStart (RecyclerView rv) {
    RecyclerView.LayoutManager lm = rv.getLayoutManager();
    if (lm == null || headerView == null) return false;
    // the grid starts with its top room (vivo 21:02: position 0 stood 1100 px above the screen); the first chat is the mark
    int firstChat = -1;
    List<ListItem> items = adapter.getItems();
    for (int i = 0; i < items.size() && i < 8; i++) if (items.get(i).getData() instanceof TGFoundChat) { firstChat = i; break; }
    if (firstChat < 0) return false;
    View first = lm.findViewByPosition(firstChat);
    if (first == null) return false;
    int[] at = new int[2], head = new int[2];
    rv.getLocationOnScreen(at);
    headerView.getLocationOnScreen(head);
    int rowTop = at[1] + lm.getDecoratedTop(first);
    if (firstChat > 0 && items.get(0).getId() == R.id.btn_tgx101SharePicked) {
      // (vivo 2026-12-29): the picked chats' row over the first one, once scrolled under the title, never came back — a pull
      // down moved the whole sheet with it hidden. Its own top, without the sheet's room above it
      View plates = lm.findViewByPosition(0);
      rowTop = plates != null ? at[1] + plates.getTop() : Integer.MIN_VALUE;
    }
    int headBottom = head[1] + headerView.getHeight();
    boolean atStart = rowTop >= headBottom - Screen.dp(4f);
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && atStart != tgx101LastAtStart) {
      tgx101LastAtStart = atStart;
      org.thunderdog.challegram.Tgx101Diag.mark("share search pull: the first chat (" + firstChat + ") at " + rowTop + ", the title ends at " + headBottom + " — at the start " + atStart);
    }
    return atStart;
  }

  private boolean tgx101LastAtStart;

  /** How far the window goes to be off the screen: from its header's top to the bottom edge */
  private float tgx101PullWay (View root) {
    float top = headerView != null ? Math.max(0f, headerView.getTranslationY()) : 0f;
    return Math.max(1f, root.getHeight() - top);
  }

  /** The dim (and the blur) behind the window goes with it, under the finger and after: 1 at its place, 0 off the screen */
  private void tgx101DimWithPull (View root) {
    if (popupLayout == null || popupLayout.isWindowHidden()) return;
    popupLayout.tgx101SetPullShare(1f - root.getTranslationY() / tgx101PullWay(root));
  }

  private boolean tgx101OnPull (RecyclerView rv, MotionEvent e) {
    View root = getValue();
    if (root == null || popupLayout == null || tgx101ReorderMode) return false; // the order mode: a pull carries a chat
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        tgx101PullStartY = tgx101PullLastY = e.getRawY();
        tgx101PullLastT = e.getEventTime();
        tgx101PullSpeed = 0f;
        tgx101Pulling = tgx101PullChecked = tgx101CardPulling = false;
        root.animate().cancel();
        // (vivo video 2026-12-21 13:41 «если я опускаю, но мне нужно быстро поднять»): a sheet still gliding after the last
        // swipe stops under the finger, as the iPhone's — it went on and fought the finger (pulled to 333, let go at 78)
        tgx101PullCaught = false;
        if (tgx101PullAnimator != null && tgx101PullAnimator.isRunning()) {
          tgx101PullAnimator.cancel();
          tgx101PullCaught = true;
          org.thunderdog.challegram.Tgx101Diag.mark("share picker: the gliding sheet caught at " + tgx101BPull + "px");
        }
        if (inSearchMode()) {
          tgx101SearchScrollLogs = 6;
          tgx101LastAtStart = false;
          org.thunderdog.challegram.Tgx101Diag.mark("share search pull: finger down at " + Math.round(e.getRawY()) + ", scroll " + rv.computeVerticalScrollOffset());
        }
        return false;
      case MotionEvent.ACTION_MOVE: {
        float y = e.getRawY();
        long dt = Math.max(1, e.getEventTime() - tgx101PullLastT);
        tgx101PullSpeed = tgx101PullSpeed * .4f + (y - tgx101PullLastY) / dt * .6f;
        tgx101PullLastY = y;
        tgx101PullLastT = e.getEventTime();
        if (tgx101CardPulling) {
          int target = Math.round(tgx101CardPullFrom + (y - tgx101PullStartY));
          tgx101SetPull(target);
          if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && (++tgx101CardMoves % 4 == 1)) {
            // (vivo video 2026-12-18 21:53 «посередине пути была резкая анимация»): the pull let go at 979 px, yet the sheet was
            // seen ~800 px higher — what moved it besides the pull
            org.thunderdog.challegram.Tgx101Diag.mark("share picker: card move — finger " + Math.round(y - tgx101PullStartY) + "px, pull " + tgx101BPull + ", scroll " + rv.computeVerticalScrollOffset() + ", top edge " + getTopEdge() + ", header " + (headerView != null ? Math.round(headerView.getTranslationY()) : 0) + ", rv ty " + Math.round(rv.getTranslationY()) + ", expand " + expandFactor);
          }
          // (vivo 19:51 «окно зависло внизу, иконки не свайпаются наверх»): up past the top the same move scrolls the chats on,
          // as one sheet — the card comes up, then the icons go on under the finger
          int over = target < 0 ? -target : 0;
          if (over != tgx101CardOver) {
            rv.scrollBy(0, over - tgx101CardOver);
            tgx101CardOver = over;
          }
          return true;
        }
        if (!tgx101Pulling) {
          if (tgx101PullChecked) return false;
          float dy = y - tgx101PullStartY;
          if (Math.abs(dy) < Screen.getTouchSlop()) return false;
          tgx101PullChecked = true;
          // (emulator 19:27: a swipe down while searching took the whole window away) — searching, it only hides the keyboard
          // (user's vivo video 2026-12-20 19:39 «раньше я мог опустить его вниз по свайпу… имя высоко, не дотянуться — убираю
          // клавиатуру и опускаю»): searching with the keyboard down, the sheet comes down to its half place the same way —
          // the search, the found and the ticked stay; it never goes away from there while searching
          boolean searchPull = inSearchMode() && extraBottomInset <= extraBottomInsetWithoutIme;
          if (inSearchMode() && dy > 0) org.thunderdog.challegram.Tgx101Diag.mark("share search pull: keyboard down " + searchPull + ", grid scrolled " + rv.canScrollVertically(-1) + ", half " + tgx101HalfEdge() + ", top " + getTopEdge() + ", pull " + tgx101BPull);
          // searching, the sheet stands at the top by the grid's own scroll (its top room scrolled away, emulator 19:52 «offset
          // 821, half 821»), so «at its start» is the chats' start, not the scroll's
          boolean chatsAtStart = searchPull ? tgx101SearchChatsAtStart(rv) : !rv.canScrollVertically(-1);
          if ((!inSearchMode() || searchPull) && !tgx101BSearch && (dy > 0 ? chatsAtStart : tgx101BPull > 0)) {
            int half = tgx101HalfEdge(), edge = getTopEdge();
            // (vivo video 2026-12-18 «окно смахнулось с самого верха — должно только с середины»): the sheet up at the top
            // with the list at its start (it stands there by more than the list's scroll) — a pull brings it down to the
            // half place first, as the sheet does; only from there a pull takes it away
            if (dy < 0 || (half > 0 && edge < half - Screen.dp(24f))) {
              tgx101CardPulling = true;
              tgx101DropHold();
              tgx101CardOver = 0;
              tgx101CardPullFrom = tgx101BPull;
              tgx101PullStartY = y;
              tgx101PullDownT = e.getEventTime();
              rv.stopScroll();
              if (rv.getParent() != null) rv.getParent().requestDisallowInterceptTouchEvent(true);
              org.thunderdog.challegram.Tgx101Diag.mark("share picker: the sheet up (top " + edge + "px, half " + half + "px, scroll " + rv.computeVerticalScrollOffset() + ", expand " + expandFactor + ", margin " + appliedRecyclerMargin + ") — " + (dy > 0 ? "down to the half place, not away" : "back up"));
              return true;
            }
          }
          if (dy <= 0 || rv.canScrollVertically(-1) || inSearchMode() || tgx101BSearch) return false;
          tgx101Pulling = true;
          tgx101DropHold();
          tgx101PullStartY = y;
          rv.stopScroll();
          if (rv.getParent() != null) rv.getParent().requestDisallowInterceptTouchEvent(true);
          org.thunderdog.challegram.Tgx101Diag.mark("share picker: pulled down");
        }
        root.setTranslationY(Math.max(0f, y - tgx101PullStartY));
        tgx101DimWithPull(root);
        return true;
      }
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL: {
        if (tgx101CardPulling) {
          tgx101CardPulling = false;
          tgx101PullCaught = false;
          if (tgx101CardOver > 0) {
            // came up to the top and on into the chats: the throw goes on as the list's own
            float speedPx = tgx101PullSpeed * 1000f; // px/s, negative upwards
            org.thunderdog.challegram.Tgx101Diag.mark("share picker: the sheet came up and the chats scrolled on " + tgx101CardOver + "px, thrown at " + Math.round(speedPx / Screen.density()) + " dp/s");
            if (speedPx < 0) rv.fling(0, Math.round(-speedPx));
            tgx101CardOver = 0;
            return true;
          }
          org.thunderdog.challegram.Tgx101Diag.mark("share picker: card let go — finger " + Math.round(e.getRawY() - tgx101PullStartY) + "px, pull " + tgx101BPull + ", scroll " + rv.computeVerticalScrollOffset() + ", top edge " + getTopEdge() + ", expand " + expandFactor);
          tgx101CardMoves = 0;
          tgx101SettlePull(tgx101CardPullFrom, e.getRawY() - tgx101PullStartY, e.getEventTime() - tgx101PullDownT);
          return true;
        }
        if (!tgx101Pulling) {
          if (tgx101PullCaught) {
            // caught and only touched: it goes on to the nearer place
            tgx101PullCaught = false;
            tgx101PullSpeed = 0f;
            if (tgx101BPull > 0 && tgx101BPull != tgx101HalfPull()) tgx101SettlePull(tgx101BPull, 0f, 0L);
          }
          return false;
        }
        tgx101Pulling = false;
        float by = root.getTranslationY();
        float speedDp = tgx101PullSpeed * 1000f / Screen.density(); // dp/s
        boolean away = e.getActionMasked() == MotionEvent.ACTION_UP && (by > root.getHeight() * .22f || (speedDp > 900f && by > Screen.dp(40f)));
        if (away && tgx101NeedsCloseConfirm()) {
          // chats are ticked: the window comes back under the finger's release, and asks
          away = false;
          root.postDelayed(() -> { if (popupLayout != null && !popupLayout.isWindowHidden()) tgx101AskClose(() -> {}); }, 120);
        }
        org.thunderdog.challegram.Tgx101Diag.mark("share picker: pull let go at " + Math.round(by / Screen.density()) + " dp, " + Math.round(speedDp) + " dp/s → " + (away ? "closes" : "back"));
        float scale = Math.max(.1f, U.getAnimationScale(context()));
        if (away) {
          // slides on at the finger's pace (never slower than a calm close), then the window goes
          // (user 2026-12-24 «затемнение как будто ждёт, пока окно опустится», frame by frame: the window went the whole
          // screen's height though it takes a bit more than half — gone past the edge, it held the dim for 0.3 s more and
          // dropped it in one frame): it goes exactly its own height, and the dim lightens with it
          float way = tgx101PullWay(root);
          float left = Math.max(0f, way - by);
          float pxPerMs = Math.max(tgx101PullSpeed, way / 280f);
          long duration = (long) (Math.max(120f, Math.min(320f, left / pxPerMs)) / scale);
          if (popupLayout != null) context().tgx101GiveKeyboardBackUnder(popupLayout); // the chat's keyboard rises as it slides away
          Tgx101Sheet.tgx101OnFrame(root.animate().translationY(Math.max(way, by)).setDuration(duration)
            .setInterpolator(new android.view.animation.DecelerateInterpolator(1.2f)), () -> tgx101DimWithPull(root))
            .withEndAction(() -> {
              if (popupLayout != null) popupLayout.hideWindow(false);
            }).start();
        } else {
          Tgx101Sheet.tgx101OnFrame(root.animate().translationY(0f).setDuration((long) (260 / scale))
            .setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.2f, 0f, 0f, 1f)), () -> tgx101DimWithPull(root)).start();
        }
        return true;
      }
    }
    return tgx101Pulling || tgx101CardPulling;
  }

  private int getTopEdge () {
    return Math.max(0, (int) (headerView.getTranslationY() - HeaderView.getTopOffset()));
  }

  private int awaitingChatSearchOpen;

  @Override
  protected void onChatSearchOpenStarted () {
    if (awaitingChatSearchOpen > 0) {
      final int scrollBy = awaitingChatSearchOpen;
      awaitingChatSearchOpen = 0;
      runOnUiThread(() -> smoothScrollBy(scrollBy), 50);
      awaitingChatSearchOpen = 0;
    }
  }

  @Override
  protected void onEnterSearchMode () {
    // (user 2026-12-21 «раньше, пока поиск был внизу, этого не было»; journal: 12-18, the search typed in the comment field,
    // the keyboard came 1103 px tall 151 times of 151; in the header's field 943 px every other time, its suggestions strip
    // added 0.3 s later and the panel hidden under it): the header field gave the keyboard no text class at all — it now
    // asks as the comment field does, so the keyboard comes whole at once
    if (TGX101_GRID_SEARCH && !tgx101ListMode()) {
      org.thunderdog.challegram.v.HeaderEditText searchEdit = getSearchHeaderView(headerView).editView();
      int type = android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
      if (searchEdit.getInputType() != type) searchEdit.setInputType(type);
    }
    tgx101LeavingSearch = false;
    super.onEnterSearchMode();
    if (TGX101_GRID_SEARCH && !tgx101ListMode()) tgx101FilterGrid("");
    final int top = getTopEdge();
    if (top > 0) tgx101HalfTop = top; // the half place a pull brings the sheet back to while searching
    if (top > 0) {
      // TGx101 (user 2026-10-07 16:59 «поиск в окне поделиться открывается рывками»): the sheet started to rise only after the
      // search list had appeared inside the half-open sheet, together with the keyboard — rise right away instead
      awaitingChatSearchOpen = 0;
      // user 2026-10-07 20:16 «меню открывается с поддёргиваниями» (video: the sheet stopped ~25 dp short, then jumped up
      // once the keyboard gave the list room): a short chat list can't scroll the whole way — lend it the missing room
      int range = recyclerView.computeVerticalScrollRange() - recyclerView.computeVerticalScrollExtent() - recyclerView.computeVerticalScrollOffset();
      tgx101SearchExtraPadding = Math.max(0, top - range);
      if (tgx101SearchExtraPadding > 0) {
        recyclerView.setPadding(0, 0, 0, tgx101InsetBottom + tgx101SearchExtraPadding);
      }
      tgx101Track("search on");
      org.thunderdog.challegram.Tgx101Diag.mark("share search: rise " + top + "px, scrollable " + range + "px, extra room " + tgx101SearchExtraPadding + "px");
      // (user 2026-12-20, vivo video «нажимаем поиск — что-то виднеется, то, что не должно»): where everything stands for the
      // first frames of the rise — the chat showed through below the rows
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
        final Runnable probe = new Runnable() {
          int n;
          @Override public void run () {
            View last = recyclerView.getLayoutManager() != null ? recyclerView.getLayoutManager().getChildAt(recyclerView.getLayoutManager().getChildCount() - 1) : null;
            org.thunderdog.challegram.Tgx101Diag.mark("share search frame " + n + ": header y " + Math.round(headerView.getTranslationY()) + ", list " + recyclerView.getTop() + "…" + recyclerView.getBottom() + " ty " + Math.round(recyclerView.getTranslationY()) + " pad " + recyclerView.getPaddingBottom() + ", top edge " + detectTopRecyclerEdge() + ", last child bottom " + (last != null ? last.getBottom() : -1) + ", wrap " + (wrapView != null ? wrapView.getHeight() + " ty " + Math.round(wrapView.getTranslationY()) + " card " + tgx101Card + " gap " + tgx101CardBottomGap() : "none") + ", panel ty " + (bottomWrap != null ? Math.round(bottomWrap.getTranslationY()) + " top " + bottomWrap.getTop() : "none") + ", ime now " + tgx101ImeNow + ", inset " + extraBottomInset
              + ", panel h " + (bottomWrap != null ? bottomWrap.getHeight() + " a " + bottomWrap.getAlpha() + " vis " + bottomWrap.getVisibility() : "-")
              + ", options " + (tgx101OptionsRow != null ? tgx101OptionsRow.getVisibility() + " a " + tgx101OptionsRow.getAlpha() + " ty " + Math.round(tgx101OptionsRow.getTranslationY()) + " h " + tgx101OptionsRow.getHeight() : "-")
              + ", field " + inputView.getVisibility() + " a " + inputView.getAlpha() + " h " + inputView.getHeight() + " y " + inputView.getTop()
              + ", gap fill " + (tgx101GapFill != null ? tgx101GapFill.getVisibility() : -1) + ", content " + contentView.getHeight() + " ty " + Math.round(contentView.getTranslationY()));
            if (++n < 6) recyclerView.postOnAnimation(this);
          }
        };
        recyclerView.postOnAnimation(probe);
      }
      // user 2026-10-07 «окно должно выезжать вместе с клавиатурой, как в официальном»: the keyboard opens right away and
      // the sheet rises frame by frame with its animation (Android 11+); otherwise — the old own animation
      if (tgx101RiseWithOwnKeyboard(top)) {
        // the keyboard and the sheet: one animation, ours
      } else if (tgx101RideIme(top, true)) {
        Keyboard.show(getSearchHeaderView(headerView).editView());
      } else {
        smoothScrollBy(top);
        if (TGX101_OWN_SEARCH_RISE) Keyboard.show(getSearchHeaderView(headerView).editView()); // the keyboard with the tap, as before
        org.thunderdog.challegram.Tgx101Diag.mark("share search: own rise " + top + "px, 300 ms");
      }
    } else {
      setAutoScrollFinished(true);
    }
    hideFolderSelector();
  }

  private void setAutoScrollFinished (boolean isFinished) {
    if (this.autoScrollFinished != isFinished) {
      this.autoScrollFinished = isFinished;
      recyclerView.setScrollDisabled(!isFinished);
      if (isFinished) {
        if (scheduledScrollLock) {
          processScrollLock();
        }
        if (OPEN_KEYBOARD_WITH_AUTOSCROLL) {
          if (openKeyboardUponFinishingAutoScroll) {
            Keyboard.show(inputView);
            openKeyboardUponFinishingAutoScroll = false;
          }
        }
      }
    }
  }

  private boolean awaitLayout;
  private int awaitScrollBy;

  private int tgx101SearchExtraPadding, tgx101InsetBottom;

  // TGx101: the sheet follows the keyboard animation (like Telegram's ShareAlert / AdjustPanLayoutHelper)
  private int tgx101ImeTotal, tgx101ImeDone;
  private boolean tgx101ImeActive, tgx101ImeShowing;
  private @Nullable Object tgx101ImeAnimation;
  private boolean tgx101ImeCallbackSet;

  /** Scrolls the sheet by {@code by} in step with the keyboard showing / hiding; false — no keyboard animation to ride */
  private boolean tgx101RideIme (int by, boolean showing) {
    // (user 2026-12-16 «доработай анимацию при нажатии на лупу», vivo video by frames: the tap at 16.995, the sheet at the top of
    // the screen by 17.104 — 748 px in ~40 ms: this phone's keyboard comes in one frame, «size changed by 1103px without
    // animation», and the sheet rode it). The sheet goes up and down on its own curve, the keyboard comes as it comes
    if (TGX101_OWN_SEARCH_RISE) return false;
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || popupLayout == null || by == 0) return false;
    tgx101EnsureImeCallback();
    android.view.WindowInsetsAnimation running = (android.view.WindowInsetsAnimation) tgx101RunningIme;
    android.view.WindowInsets now = popupLayout.getRootWindowInsets();
    boolean imeVisible = now != null && now.isVisible(android.view.WindowInsets.Type.ime());
    if (running == null && imeVisible == showing) return false; // the keyboard is already where it's going — nothing will animate
    tgx101ImeTotal = by;
    tgx101ImeDone = 0;
    tgx101ImeShowing = showing;
    tgx101ImeActive = true;
    tgx101ImeAnimation = null;
    tgx101ImeFrom = 0f;
    if (running != null && tgx101RunningImeShowing == showing) {
      // the keyboard is already on its way: ride the rest of its animation
      tgx101ImeAnimation = running;
      tgx101ImeFrom = running.getInterpolatedFraction();
      org.thunderdog.challegram.Tgx101Diag.mark("share: joining the keyboard " + (showing ? "up" : "down") + " at " + Math.round(tgx101ImeFrom * 100) + " %, " + by + "px");
    }
    setAutoScrollFinished(false);
    final int token = ++tgx101ImeToken;
    popupLayout.postDelayed(() -> {
      // no keyboard animation started (keyboard refused, hardware keyboard) — finish with the own animation
      if (token == tgx101ImeToken && tgx101ImeActive && tgx101ImeAnimation == null) {
        tgx101ImeActive = false;
        int rest = tgx101ImeTotal - tgx101ImeDone;
        org.thunderdog.challegram.Tgx101Diag.mark("share: no keyboard animation, own scroll " + rest + "px");
        if (rest != 0) smoothScrollBy(rest); else setAutoScrollFinished(true);
      }
    }, 250);
    return true;
  }

  private int tgx101ImeToken;

  // (user 2026-12-16 «клавиатура и окно вместе»; vivo video: this phone slides its keyboard in ~0.13 s, nearly all of it
  // in the first frames, and the sheet that rode it jumped 748 px at once): the app drives the keyboard itself (Android 11+
  // WindowInsetsController.controlWindowInsetsAnimation) — the keyboard and the sheet go up together, 300 ms, soft start
  private static final long TGX101_RISE_MS = 300;

  /** (vivo video 2026-12-18 «опускаю клавиатуру — оп, пролаг»; the phone's animator scale 0.5): the keyboard driven with
   *  the sheet ran in half the time — down in two frames, as dropped. The keyboard and the sheet move in real time */
  static long tgx101RealMs (long ms) {
    float scale = 1f;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) scale = android.animation.ValueAnimator.getDurationScale();
    return scale > 0f && scale < 1f ? Math.round(ms / scale) : ms;
  }
  private static final android.view.animation.Interpolator TGX101_RISE_CURVE = androidx.core.view.animation.PathInterpolatorCompat.create(.3f, 0f, .1f, 1f);

  private boolean tgx101RiseWithOwnKeyboard (int by) {
    return tgx101RiseWithOwnKeyboard(by, getSearchHeaderView(headerView).editView());
  }

  private boolean tgx101RiseWithOwnKeyboard (int by, final android.widget.EditText edit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || by <= 0) return false;
    final android.view.WindowInsetsController insetsController = edit != null ? edit.getWindowInsetsController() : null;
    if (insetsController == null) return false;
    android.view.WindowInsets now = edit.getRootWindowInsets();
    if (now != null && now.isVisible(android.view.WindowInsets.Type.ime())) return false; // already up: nothing to drive
    edit.requestFocus();
    setAutoScrollFinished(false);
    recyclerView.stopScroll();
    final int[] done = {0};
    final boolean[] started = {false}, over = {false};
    final android.os.CancellationSignal cancel = new android.os.CancellationSignal();
    final Runnable fallback = () -> {
      if (over[0]) return;
      over[0] = true;
      int rest = by - done[0];
      org.thunderdog.challegram.Tgx101Diag.mark("share search: keyboard not ours (" + (started[0] ? "cancelled" : "no answer") + "), own rise " + rest + "px");
      if (tgx101ImeDriven) {
        tgx101ImeDriven = false;
        tgx101ImeNow = -1;
        checkCommentPosition();
      }
      Keyboard.show(edit);
      if (rest != 0) smoothScrollBy(rest); else setAutoScrollFinished(true);
    };
    insetsController.controlWindowInsetsAnimation(android.view.WindowInsets.Type.ime(), -1, null, cancel, new android.view.WindowInsetsAnimationControlListener() {
      private android.animation.ValueAnimator animator;

      @Override
      public void onReady (@NonNull android.view.WindowInsetsAnimationController controller, int types) {
        if (over[0]) {
          controller.finish(false);
          return;
        }
        started[0] = true;
        final int from = controller.getHiddenStateInsets().bottom, to = controller.getShownStateInsets().bottom;
        // (vivo video 2026-12-21 12:06:33, the last rise: «the keyboard stayed 160px lower» 2 ms into it — the wait of the rise
        // before, 0.7 s real = 1.4 s at the phone's 0.5 scale, came due now and saw this rise's own awaited growth; it took
        // the kept height away and the field rode under the strip): a new rise ends every wait of the ones before
        tgx101RiseId++;
        tgx101DropLift(false);
        // (emulator, test keyboard 2026-12-21: the height kept without the navigation bar, 1006, against the keyboard's own
        // 909 with it — the field rose 97 px of the strip's 160, rode half under it and jumped 63 px at the end; with the
        // three buttons the bar is 63 px, on the vivo's gestures nearly none): both are the keyboard's inset, as the system tells it
        if (tgx101ImeFullSeen() == 0) {
          // kept by the build before under the old key, without the navigation bar: the first rise after the update knows it too
          int old = Settings.instance().pmc().getInt(tgx101ImeKey().replace("_inset_", "_full_"), 0);
          if (old > 0) tgx101SetImeFullSeen(old + extraBottomInsetWithoutIme);
        }
        final int short_ = tgx101ImeFullSeen() - to;
        final int lift = short_ > 0 && short_ <= Screen.dp(80f) ? short_ : 0;
        tgx101ImeLiftPending = lift;
        org.thunderdog.challegram.Tgx101Diag.mark("share search: keyboard and sheet together, " + TGX101_RISE_MS + " ms, keyboard " + (to - from) + "px (inset " + to + "), sheet " + by + "px" + (lift > 0 ? ", it stood " + tgx101ImeFullSeen() + "px last time — the field goes there" : ""));
        animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(tgx101RealMs(TGX101_RISE_MS));
        animator.setInterpolator(TGX101_RISE_CURVE);
        animator.addUpdateListener(a -> {
          if (over[0]) return;
          float f = (float) a.getAnimatedValue();
          int inset = Math.round(from + (to - from) * f);
          // (vivo video 2026-12-18 «окно резко сужается»): the system took the keyboard back half-way (the field lost its
          // focus) — the sheet then stood still to the end and fell in one frame; it keeps its own curve now
          if (controller.isReady()) controller.setInsetsAndAlpha(android.graphics.Insets.of(0, 0, 0, inset), 1f, f);
          if (!tgx101BSearch) {
            tgx101ImeDriven = true;
            tgx101ImeNow = inset;
            checkCommentPosition();
          }
          if (tgx101ImeLiftPending > 0 && tgx101ImeLift != tgx101ImeLiftPending) {
            // (frames 109–117 of the same video: the strip shows from the keyboard's very first frame, above what it tells,
            // and covered the field while the lift grew with the rise) — the whole lift from the start
            tgx101ImeLift = tgx101ImeLiftPending;
            checkCommentPosition();
          }
          if (tgx101BSearch) {
            // (vivo 18:36 frames: the row search's field vanished while rising) — it rides on the keyboard's top
            tgx101ImeNow = Math.round(from + (to - from) * f);
            checkCommentPosition();
          }
          int target = Math.round(by * f);
          if (tgx101BSearch && tgx101BHoldStart != Integer.MIN_VALUE) {
            tgx101BHold = tgx101BHoldStart - target; // where the first row is now meant to be; a layout keeps to it
            tgx101BApplyHold();
            done[0] = target;
          } else if (target != done[0]) {
            recyclerView.scrollBy(0, target - done[0]);
            done[0] = target;
          }
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
          @Override
          public void onAnimationEnd (android.animation.Animator animation) {
            if (over[0]) return;
            over[0] = true;
            if (controller.isReady()) controller.finish(true);
            if (!tgx101BSearch && tgx101ImeDriven) {
              tgx101ImeDriven = false;
              tgx101ImeNow = -1;
              checkCommentPosition();
            }
            if (tgx101ImeLiftPending > 0) {
              tgx101ImeLift = tgx101ImeLiftPending;
              checkCommentPosition();
              // the keyboard did not grow back to its height soon: the field goes down to where it really is
              // (vivo 10:53:09: a wait left from the rise before fired 0.1 s into the next one) — only this rise's own wait
              final int rise = ++tgx101RiseId;
              recyclerView.postDelayed(() -> {
                if (rise == tgx101RiseId && tgx101ImeLiftPending > 0) {
                  org.thunderdog.challegram.Tgx101Diag.mark("share search: the keyboard stayed " + tgx101ImeLiftPending + "px lower than last time — the field goes down");
                  tgx101SetImeFullSeen(0);
                  tgx101DropLift(true);
                }
              }, tgx101RealMs(700));
            }
            if (tgx101BSearch) tgx101ImeNow = -1;
            if (tgx101BSearch && tgx101BHoldStart != Integer.MIN_VALUE) {
              tgx101BHold = tgx101BHoldStart - by;
              tgx101BApplyHold();
              done[0] = by;
            } else if (done[0] != by) {
              recyclerView.scrollBy(0, by - done[0]);
              done[0] = by;
            }
            setAutoScrollFinished(true);
          }
        });
        animator.start();
      }

      @Override
      public void onFinished (@NonNull android.view.WindowInsetsAnimationController controller) { }

      @Override
      public void onCancelled (@Nullable android.view.WindowInsetsAnimationController controller) {
        fallback.run(); // first: it marks the rise over, so the animator's end below does nothing
        if (animator != null) animator.cancel();
      }
    });
    // the keyboard app never answered (some keyboards refuse to be driven): the old way after 150 ms
    recyclerView.postDelayed(() -> {
      if (!started[0] && !over[0]) {
        cancel.cancel();
        fallback.run();
      }
    }, 150);
    return true;
  }

  /** the keyboard driven down with the sheet: both on one curve, the field riding the keyboard's top. False — not driven */
  private boolean tgx101LowerWithOwnKeyboard (int by, final android.widget.EditText edit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false;
    final android.view.WindowInsetsController insetsController = edit.getWindowInsetsController();
    android.view.WindowInsets now = edit.getRootWindowInsets();
    if (insetsController == null || now == null || !now.isVisible(android.view.WindowInsets.Type.ime())) return false;
    if (by != 0) recyclerView.stopScroll(); // the sheet stays: a finger scrolling the grid goes on
    final int[] done = {0};
    final boolean[] started = {false}, over = {false};
    final android.os.CancellationSignal cancel = new android.os.CancellationSignal();
    final Runnable fallback = () -> {
      if (over[0]) return;
      over[0] = true;
      tgx101ImeDriven = false;
      tgx101ImeNow = -1;
      checkCommentPosition();
      org.thunderdog.challegram.Tgx101Diag.mark("share search: keyboard not ours going down (" + (started[0] ? "cancelled" : "no answer") + ")");
      Keyboard.hide(edit);
      int rest = by - done[0];
      if (rest > 0) smoothScrollBy(-rest);
    };
    insetsController.controlWindowInsetsAnimation(android.view.WindowInsets.Type.ime(), -1, null, cancel, new android.view.WindowInsetsAnimationControlListener() {
      private android.animation.ValueAnimator animator;

      @Override
      public void onReady (@NonNull android.view.WindowInsetsAnimationController controller, int types) {
        if (over[0]) { controller.finish(true); return; }
        started[0] = true;
        final int from = controller.getShownStateInsets().bottom, to = controller.getHiddenStateInsets().bottom;
        org.thunderdog.challegram.Tgx101Diag.mark("share search: keyboard and sheet down together, " + TGX101_RISE_MS + " ms, keyboard " + (from - to) + "px, sheet " + by + "px");
        animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(tgx101RealMs(TGX101_RISE_MS));
        // (vivo video 2026-12-18 «опускаю клавиатуру — оп, пролаг»): the rise's sharp curve put most of the way into the first
        // 80 ms — down, the keyboard looked dropped; down it goes on the system's own even curve
        animator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
        animator.addUpdateListener(a -> {
          if (over[0]) return;
          float f = (float) a.getAnimatedValue();
          int ime = Math.round(from + (to - from) * f);
          if (controller.isReady()) controller.setInsetsAndAlpha(android.graphics.Insets.of(0, 0, 0, ime), 1f, f);
          tgx101ImeDriven = true;
          tgx101ImeNow = ime;
          checkCommentPosition();
          int target = Math.round(by * f);
          if (target != done[0]) {
            recyclerView.scrollBy(0, -(target - done[0]));
            done[0] = target;
          }
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
          @Override
          public void onAnimationEnd (android.animation.Animator animation) {
            if (over[0]) return;
            over[0] = true;
            if (controller.isReady()) controller.finish(false);
            tgx101ImeDriven = false;
            tgx101ImeNow = -1;
            checkCommentPosition();
            if (done[0] != by) recyclerView.scrollBy(0, -(by - done[0]));
            setAutoScrollFinished(true);
          }
        });
        animator.start();
      }

      @Override
      public void onFinished (@NonNull android.view.WindowInsetsAnimationController controller) { }

      @Override
      public void onCancelled (@Nullable android.view.WindowInsetsAnimationController controller) {
        fallback.run();
        if (animator != null) animator.cancel();
      }
    });
    recyclerView.postDelayed(() -> {
      if (!started[0] && !over[0]) {
        cancel.cancel();
        fallback.run();
      }
    }, 150);
    return true;
  }

  private float tgx101ImeFrom;
  private @Nullable Object tgx101RunningIme; // the keyboard animation in progress, if any
  private boolean tgx101RunningImeShowing;

  private void tgx101ImeStep (float fraction) {
    if (tgx101ImeFrom > 0f) fraction = tgx101ImeFrom >= 1f ? 1f : (fraction - tgx101ImeFrom) / (1f - tgx101ImeFrom);
    int target = Math.round(tgx101ImeTotal * Math.max(0f, Math.min(1f, fraction)));
    int delta = target - tgx101ImeDone;
    if (delta != 0) {
      recyclerView.scrollBy(0, delta);
      tgx101ImeDone = target;
    }
  }

  @android.annotation.TargetApi(Build.VERSION_CODES.R)
  private void tgx101EnsureImeCallback () {
    if (tgx101ImeCallbackSet) return;
    tgx101ImeCallbackSet = true;
    popupLayout.setWindowInsetsAnimationCallback(new android.view.WindowInsetsAnimation.Callback(android.view.WindowInsetsAnimation.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
      @Override
      public void onPrepare (@NonNull android.view.WindowInsetsAnimation animation) {
        // (vivo h84 2026-12-20: one frame of the empty band was left as the search opened — the grid was laid out for the new
        // inset a frame before the first keyboard frame told the panel and the grid to stay down): the keyboard is taken to
        // stand where it is laid out now, so the inset that comes next is ridden from its very first layout
        if (tgx101IgnoresBottomInset()) return;
        if ((animation.getTypeMask() & android.view.WindowInsets.Type.ime()) != 0) tgx101Track("ime");
        if ((animation.getTypeMask() & android.view.WindowInsets.Type.ime()) != 0) org.thunderdog.challegram.Tgx101Diag.mark("share ime: prepare, " + animation.getDurationMillis() + " ms, ime now " + tgx101ImeNow + ", laid out for " + extraBottomInset);
        if ((animation.getTypeMask() & android.view.WindowInsets.Type.ime()) != 0 && tgx101ImeNow < 0) {
          tgx101RunningIme = animation;
          tgx101ImeNow = extraBottomInset;
        }
      }

      @NonNull
      @Override
      public android.view.WindowInsetsAnimation.Bounds onStart (@NonNull android.view.WindowInsetsAnimation animation, @NonNull android.view.WindowInsetsAnimation.Bounds bounds) {
        if ((animation.getTypeMask() & android.view.WindowInsets.Type.ime()) != 0) {
          tgx101RunningIme = animation;
          android.view.WindowInsets end = popupLayout.getRootWindowInsets();
          tgx101RunningImeShowing = end != null && end.isVisible(android.view.WindowInsets.Type.ime());
        }
        if (tgx101ImeActive && tgx101ImeAnimation == null && (animation.getTypeMask() & android.view.WindowInsets.Type.ime()) != 0) {
          tgx101ImeAnimation = animation;
          org.thunderdog.challegram.Tgx101Diag.mark("share: riding the keyboard " + (tgx101ImeShowing ? "up" : "down") + ", " + animation.getDurationMillis() + " ms, " + tgx101ImeTotal + "px");
        }
        return bounds;
      }

      @NonNull
      @Override
      public android.view.WindowInsets onProgress (@NonNull android.view.WindowInsets insets, @NonNull java.util.List<android.view.WindowInsetsAnimation> running) {
        if (tgx101IgnoresBottomInset()) return insets;
        if (tgx101ImeActive && tgx101ImeAnimation != null && running.contains((android.view.WindowInsetsAnimation) tgx101ImeAnimation)) {
          tgx101ImeStep(((android.view.WindowInsetsAnimation) tgx101ImeAnimation).getInterpolatedFraction());
        }
        if (tgx101RunningIme != null && running.contains((android.view.WindowInsetsAnimation) tgx101RunningIme)) {
          int was = tgx101ImeNow;
          // (user's vivo video 2026-12-21 «запаздывает нижняя часть», «при спуске чёрная полоса»): while the app drives the
          // keyboard itself, the panel takes the very value it gave the keyboard in that frame — this report comes a frame
          // later and pulled the panel back each frame, behind the keyboard, showing the window's dark under it
          if (tgx101ImeDriven) return insets;
          tgx101ImeNow = insets.getInsets(android.view.WindowInsets.Type.ime()).bottom;
          if (was == -1) org.thunderdog.challegram.Tgx101Diag.mark("share: field follows the keyboard, ime " + tgx101ImeNow + ", laid out for " + extraBottomInset + " / " + extraBottomInsetWithoutIme);
          checkCommentPosition();
        }
        return insets;
      }

      @Override
      public void onEnd (@NonNull android.view.WindowInsetsAnimation animation) {
        if (animation == tgx101RunningIme) {
          tgx101RunningIme = null;
          int left = tgx101ImeNow;
          tgx101ImeNow = -1;
          org.thunderdog.challegram.Tgx101Diag.mark("share: keyboard settled, laid out for " + extraBottomInset + (left > extraBottomInset ? ", the field was still " + (left - extraBottomInset) + "px over it" : ""));
          if (left > extraBottomInset && extraBottomInset <= extraBottomInsetWithoutIme && !tgx101ImeDriven && left - extraBottomInset < Screen.dp(160f)) {
            // (vivo 12:11 journal, the keyboard hidden by the system — back): its animation ends 160 px short, on its suggestions
            // strip, and the strip goes in one frame — the field glides the rest instead of falling
            tgx101GlideImeFrom(left, extraBottomInset);
          } else {
            checkCommentPosition();
          }
        }
        if (animation == tgx101ImeAnimation) {
          tgx101ImeStep(1f);
          tgx101ImeActive = false;
          tgx101ImeAnimation = null;
          setAutoScrollFinished(true);
        }
      }
    });
  }

  /** «Done» or back pressed: the search is still on until the header has turned back, but the sheet is no longer held at the top */
  private boolean tgx101LeavingSearch;

  @Override
  protected void onLeaveSearchMode () {
    // (emulator 2026-12-21, the vivo's «нажимаю готово — окно вернулось наверх»; journal: «the grid scrolled -821px», then in the
    // same moment «+821px» from checkHeaderPosition): the header's turning back had not started, so the search still held the
    // sheet at the top and scrolled the grid back up under it — no holding once the search is being left
    tgx101LeavingSearch = true;
    tgx101Track("search off");
    tgx101DropLift(false);
    // (user's vivo video 2026-12-21 11:09 «нажимаю готово — окно вернулось наверх, а должно было остаться таким же»): pulled
    // down by the finger with the keyboard already away, «Done» keeps the sheet where the finger left it; only with the
    // keyboard still up does it go back up with the header as before
    android.view.WindowInsets rootInsets = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && recyclerView != null ? recyclerView.getRootWindowInsets() : null;
    boolean imeUp = rootInsets != null && rootInsets.isVisible(android.view.WindowInsets.Type.ime());
    final int keepPulled = tgx101BPull > 0 && !imeUp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? tgx101BPull : 0;
    if (keepPulled == 0) tgx101ResetPull(true); // pulled down while searching: back up with the header
    if (TGX101_GRID_SEARCH && tgx101GridQuery != null) tgx101FilterGrid(null); // the whole grid back as the sheet goes down
    if (!tgx101SearchPicked.isEmpty()) {
      final List<TGFoundChat> promote = new ArrayList<>();
      for (TGFoundChat c : tgx101SearchPicked.values()) if (isChecked(c.getAnyId())) promote.add(c);
      tgx101SearchPicked.clear();
      // after the sheet has gone down and the whole grid is laid out: moved earlier, the grid kept the filtered first cell
      // in sight and followed it to its old place mid-list (vivo 10:52, «from 15»)
      // (check 2026-12-20, timer patches): no longer a guessed 420 ms — at the end of the header's closing animation
      // (onAfterLeaveSearchMode), a frame after the whole grid is back
      if (!promote.isEmpty()) tgx101PendingPromote = promote;
    }
    super.onLeaveSearchMode();
    tgx101SearchExtraPadding = 0;
    if (recyclerView.getPaddingBottom() != tgx101InsetBottom) recyclerView.setPadding(0, 0, 0, tgx101InsetBottom);
    if (keepPulled > 0) {
      // the pull turned into the grid's own place: the same spot on the screen, nothing moves
      tgx101ResetPull(false);
      recyclerView.scrollBy(0, -keepPulled);
      org.thunderdog.challegram.Tgx101Diag.mark("share search: done while pulled down " + keepPulled + "px, the sheet stays there, top edge " + getTopEdge());
      preventAutoScroll = false;
      setAutoScrollFinished(true);
      return;
    }
    if (preventAutoScroll) {
      preventAutoScroll = false;
      setAutoScrollFinished(true);
      return;
    }
    final int top = getTopEdge();
    final int contentOffset = getContentOffset() - Screen.dp(VERTICAL_PADDING_SIZE);
    if (top == 0) {
      GridLayoutManager manager = (GridLayoutManager) recyclerView.getLayoutManager();
      int i = manager.findFirstVisibleItemPosition();
      View view = i == 0 ? manager.findViewByPosition(0) : null;
      if (i != 0 || needPostponeAutoScroll) {
        awaitLayout = true;
        awaitScrollBy = -contentOffset;
        manager.scrollToPositionWithOffset(0, Screen.dp(VERTICAL_PADDING_SIZE));
        return;
      } else if (view != null && view.getTop() < Screen.dp(VERTICAL_PADDING_SIZE)) {
        int viewTop = view.getTop();
        recyclerView.scrollBy(0, viewTop - Screen.dp(VERTICAL_PADDING_SIZE));
      }
    }
    // closing the search: the sheet goes down together with the keyboard
    // (user 2026-12-21 «раньше, пока поиск был внизу, этого не было»; journal: 12-17…18 the bottom search lowered the keyboard
    // itself, 190 times of 190, and the keyboard came back whole 1103 px every time; hidden the system's way by «Done» or
    // back, it came back 943 px and added its suggestions strip 0.3 s after, over the panel): lowered by the app as then
    if (TGX101_GRID_SEARCH && !tgx101ListMode() && tgx101LowerWithOwnKeyboard(contentOffset - top, getSearchHeaderView(headerView).editView())) {
      tgx101OwnLowering = true;
    } else if (!tgx101RideIme(top - contentOffset, false)) {
      autoScroll(top - contentOffset);
    }
  }

  private void autoScroll (int by) {
    if (awaitLayout) {
      awaitScrollBy = by;
    } else {
      smoothScrollBy(by);
    }
  }

  private boolean needUpdateSearchMode;
  private boolean tgx101OwnLowering; // the keyboard is being lowered by the app: the header must not hide it the system's way

  @Override
  protected void updateSearchMode (boolean inSearch, boolean needUpdateKeyboard) {
    if (!inSearch && tgx101OwnLowering) {
      tgx101OwnLowering = false;
      needUpdateKeyboard = false;
    }
    super.updateSearchMode(inSearch, needUpdateKeyboard);
  }

  @Override
  protected void updateSearchMode (boolean inSearch) {
    if (!inSearch || getTopEdge() == 0) {
      super.updateSearchMode(inSearch);
      needUpdateSearchMode = false;
    } else {
      needUpdateSearchMode = true;
    }
  }

  // ---- TGx101 (user 2026-12-17, mockup «вариант А»): the lupa keeps the grid — the sheet rises, «All chats» turns into the
  // field, the grid itself narrows to the chats that match, the comment and send stay over the keyboard. The separate
  // full-screen list (people, recent) is not shown any more

  private static final boolean TGX101_GRID_SEARCH = true;
  private @Nullable String tgx101GridQuery;
  private int tgx101GridSearchToken;

  @Override
  protected void onSearchInputChanged (String input) {
    super.onSearchInputChanged(input);
    if (TGX101_GRID_SEARCH && !tgx101ListMode()) tgx101TypeIntoGrid(input);
  }

  // (user 2026-12-20, mockups «пока печатаешь — окно как бы прогружается… остановился — сразу нужные аватарки, появляются
  // красиво», chosen «4 + Б»): while letters come the grid is not laid out anew on each one — the chats there dim and
  // shrink a little; a pause in typing lays out the matches, which rise into place row by row
  private static final long TGX101_TYPE_PAUSE = 280L, TGX101_DIM_MS = 140L, TGX101_RISE_ROW_MS = 320L, TGX101_ROW_STEP = 90L;
  private @Nullable String tgx101PendingInput;
  private boolean tgx101GridDimmed;

  private final Runnable tgx101ApplyTyped = () -> {
    if (isDestroyed() || tgx101PendingInput == null) return;
    String input = tgx101PendingInput;
    tgx101PendingInput = null;
    tgx101ResetCells();
    tgx101FilterGrid(input);
    tgx101RiseRows();
  };

  private void tgx101TypeIntoGrid (String input) {
    recyclerView.removeCallbacks(tgx101ApplyTyped);
    if (input.trim().isEmpty() || !inSearchMode() || Settings.instance().needReduceMotion()) {
      tgx101PendingInput = null;
      boolean wasDimmed = tgx101GridDimmed;
      tgx101ResetCells();
      tgx101FilterGrid(input);
      if (wasDimmed) tgx101RiseRows();
      return;
    }
    tgx101PendingInput = input;
    if (!tgx101GridDimmed) {
      tgx101GridDimmed = true;
      for (int i = 0; i < recyclerView.getChildCount(); i++) {
        View c = recyclerView.getChildAt(i);
        c.animate().cancel();
        c.animate().alpha(.3f).scaleX(.92f).scaleY(.92f).setStartDelay(0).setDuration(TGX101_DIM_MS).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
      }
    }
    recyclerView.postDelayed(tgx101ApplyTyped, TGX101_TYPE_PAUSE);
  }

  /** every cell back to itself before the grid is laid out anew — a recycled one must not come back dimmed */
  private void tgx101ResetCells () {
    tgx101GridDimmed = false;
    for (int i = 0; i < recyclerView.getChildCount(); i++) {
      View c = recyclerView.getChildAt(i);
      c.animate().cancel();
      c.animate().setStartDelay(0);
      c.setAlpha(1f);
      c.setScaleX(1f);
      c.setScaleY(1f);
      c.setTranslationY(0f);
    }
  }

  /** the cells now laid out rise into place, a row after a row */
  private void tgx101RiseRows () {
    recyclerView.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        recyclerView.getViewTreeObserver().removeOnPreDrawListener(this);
        if (isDestroyed()) return true;
        int firstTop = Integer.MAX_VALUE;
        for (int i = 0; i < recyclerView.getChildCount(); i++) {
          View c = recyclerView.getChildAt(i);
          if (c.getBottom() > 0) firstTop = Math.min(firstTop, c.getTop());
        }
        int rowH = Math.max(1, Screen.dp(VerticalChatView.tgx101TwoLinesHeightDp()));
        float rise = Screen.dp(14f);
        for (int i = 0; i < recyclerView.getChildCount(); i++) {
          View c = recyclerView.getChildAt(i);
          if (!(c.getTag() instanceof ListItem) || !(((ListItem) c.getTag()).getData() instanceof TGFoundChat)) continue;
          if (c.getBottom() <= 0 || c.getTop() >= recyclerView.getHeight()) continue;
          int row = Math.max(0, (c.getTop() - firstTop) / rowH);
          c.setAlpha(0f);
          c.setTranslationY(rise);
          c.animate().alpha(1f).translationY(0f).setStartDelay(Math.min(row, 6) * TGX101_ROW_STEP).setDuration(TGX101_RISE_ROW_MS).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).withEndAction(() -> c.animate().setStartDelay(0)).start();
        }
        return true;
      }
    });
  }

  @Override
  protected void onAfterLeaveSearchMode () {
    super.onAfterLeaveSearchMode();
    if (TGX101_GRID_SEARCH && tgx101GridQuery != null) tgx101FilterGrid(null);
    tgx101ApplyRoom(); // the search's room goes with it
    final List<TGFoundChat> promote = tgx101PendingPromote;
    tgx101PendingPromote = null;
    if (promote != null) {
      org.thunderdog.challegram.Tgx101Diag.mark("share search: the picked ones go first after the header closed, " + promote.size());
      recyclerView.post(() -> tgx101MoveToFront(promote));
    }
  }

  private @Nullable List<TGFoundChat> tgx101PendingPromote;

  private static boolean tgx101Matches (String title, String q) {
    if (title == null) return false;
    String t = title.toLowerCase();
    if (t.startsWith(q)) return true;
    for (String word : t.split("[\\s\\-_.,()«»\"']+")) if (word.startsWith(q)) return true;
    return t.contains(q) && q.length() > 2;
  }

  private void tgx101FilterGrid (@Nullable String input) {
    List<TGFoundChat> all = getDisplayingChats();
    String q = input == null ? "" : input.trim().toLowerCase();
    final int token = ++tgx101GridSearchToken;
    if (q.isEmpty() && input != null && (inSearchMode() || tgx101BSearch)) {
      // (user 2026-12-17 «прими решение, чтобы было красиво, как на айфоне»): the search with nothing typed yet shows the
      // whole grid under the picked chats' row — the row is there for the whole search, nothing comes and goes
      tgx101GridQuery = "";
      List<TGFoundChat> everyone = new ArrayList<>();
      if (all != null) everyone.addAll(all);
      if (tgx101BSearch) tgx101SwapFound(everyone); else tgx101ShowFound(everyone);
      return;
    }
    if (q.isEmpty()) {
      if (tgx101GridQuery == null) return;
      tgx101GridQuery = null;
      List<ListItem> items = new ArrayList<>();
      if (all != null) addCells(all, items);
      if (items.isEmpty()) items.add(emptyItem());
      // (user 2026-12-18): «Done» with nothing typed laid the same grid out anew — every picture loaded again, the
      // place lost; the same chats stay as they are, other ones glide in
      if (tgx101SameItems(adapter.getItems(), items)) return;
      tgx101ShowItems(items);
      return;
    }
    tgx101GridQuery = q;
    if (tgx101BSearch) {
      // (vivo 20:03, «UI STALL 110–160 ms» on every letter; user 2026-12-17 «как в эталоне: загрузка идёт, пока иконки
      // подстраиваются»): the names are matched on a worker; the grid shows grey stand-ins if that takes a moment, then
      // the matches at once in their places — nothing glides over anything, no half-faded ghosts, no blank frame
      final List<TGFoundChat> pool = all != null ? new ArrayList<>(all) : new ArrayList<>();
      final String[] titles = new String[pool.size()];
      for (int i = 0; i < titles.length; i++) titles[i] = pool.get(i).getFullTitle();
      recyclerView.postDelayed(() -> {
        if (!isDestroyed() && token == tgx101GridSearchToken && tgx101SkelReadyToken != token) tgx101SkelShow();
      }, TGX101_SKELETON_AFTER);
      TGX101_MATCHER.execute(() -> {
        List<long[]> scored = new ArrayList<>();
        for (int i = 0; i < titles.length; i++) {
          if (token != tgx101GridSearchToken) return; // a newer letter
          int score = Tgx101SmartMatch.score(titles[i], q);
          if (score > 0) scored.add(new long[] {score, i});
        }
        Collections.sort(scored, (x, y) -> x[0] != y[0] ? Long.compare(y[0], x[0]) : Long.compare(x[1], y[1]));
        runOnUiThreadOptional(() -> {
          if (token != tgx101GridSearchToken || tgx101GridQuery == null || !tgx101BSearch) return;
          List<TGFoundChat> found = new ArrayList<>();
          java.util.Set<Long> seen = new java.util.HashSet<>();
          for (long[] sc : scored) {
            TGFoundChat chat = pool.get((int) sc[1]);
            if (seen.add(chat.getAnyId())) found.add(chat);
          }
          tgx101SkelReadyToken = token;
          tgx101SwapFound(found);
          tgx101SearchRemote(input, q, token, found, seen);
        });
      });
      return;
    }
    final List<TGFoundChat> found = new ArrayList<>();
    final java.util.Set<Long> seen = new java.util.HashSet<>();
    if (all != null) {
      // (user 2026-12-17 «поиск умнее: клд — Клод»): letters left out, the other layout, the other alphabet; best first
      List<long[]> scored = new ArrayList<>();
      for (int i = 0; i < all.size(); i++) {
        // (user 2026-12-20 «не показывать в поиске чаты, в которые мы не можем отправить ничего — каналы, группы»)
        TdApi.Chat raw = all.get(i).getChat();
        if (raw != null && !tdlib.isSelfChat(raw.id) && !tdlib.canSendBasicMessage(raw) && !tdlib.canSendSendSomeMedia(raw, true)) continue;
        int score = Tgx101SmartMatch.score(all.get(i).getFullTitle(), q);
        if (score > 0) scored.add(new long[] {score, i});
      }
      Collections.sort(scored, (a, b) -> a[0] != b[0] ? Long.compare(b[0], a[0]) : Long.compare(a[1], b[1]));
      for (long[] sc : scored) {
        TGFoundChat chat = all.get((int) sc[1]);
        if (seen.add(chat.getAnyId())) found.add(chat);
      }
    }
    tgx101ShowFound(found);
    tgx101SearchRemote(input, q, token, found, seen);
  }

  private static final long TGX101_SKELETON_AFTER = 450L; // (user 2026-12-18): the grey stand-ins only when matching is really slow
  private static final java.util.concurrent.ExecutorService TGX101_MATCHER = java.util.concurrent.Executors.newSingleThreadExecutor();
  private int tgx101SkelReadyToken;

  /** the public chats and the account's own search past the loaded part, at the grid's end as they come */
  private void tgx101SearchRemote (@Nullable String input, String q, int token, List<TGFoundChat> found, java.util.Set<Long> seen) {
    if (tgx101BSearch) {
      // the global search under your own: public chats and people by their @name, at the end of the grid
      String pub = q.startsWith("@") ? q.substring(1) : q;
      if (pub.length() >= 3 && pub.matches("[a-z0-9_]+")) {
        final TdApi.ChatList glist = displayingChatList;
        tdlib.client().send(new TdApi.SearchPublicChats(pub, null), result -> {
          if (!(result instanceof TdApi.Chats)) return;
          long[] ids = ((TdApi.Chats) result).chatIds;
          runOnUiThreadOptional(() -> {
            if (token != tgx101GridSearchToken || tgx101GridQuery == null) return;
            boolean added = false;
            for (long id : ids) {
              TdApi.Chat raw = tdlib.chat(id);
              if (raw == null || !tdlib.canSendBasicMessage(raw) || !seen.add(raw.id)) continue;
              found.add(newChat(glist, raw));
              added = true;
            }
            if (added) tgx101ShowFoundSoon(found, token);
          });
        });
      }
    }
    // chats past the loaded part of the list: what the account's own search finds, where one can write
    final TdApi.ChatList list = displayingChatList;
    for (String variant : Tgx101SmartMatch.serverVariants(input)) {
      tdlib.client().send(new TdApi.SearchChats(variant, null, 50), result -> {
        if (!(result instanceof TdApi.Chats)) return;
        long[] ids = org.thunderdog.challegram.data.Tgx101OwnNames.withFound(tdlib, variant, ((TdApi.Chats) result).chatIds);
        runOnUiThreadOptional(() -> {
          if (token != tgx101GridSearchToken || tgx101GridQuery == null) return;
          boolean added = false;
          for (long id : ids) {
            TdApi.Chat raw = tdlib.chat(id);
            if (raw == null || !tdlib.canSendBasicMessage(raw) || !seen.add(raw.id)) continue;
            found.add(newChat(list, raw));
            added = true;
          }
          if (added) tgx101ShowFoundSoon(found, token);
        });
      });
    }
  }

  private final java.util.LinkedHashMap<Long, TGFoundChat> tgx101SearchPicked = new java.util.LinkedHashMap<>();
  private @Nullable List<TGFoundChat> tgx101LastFound;

  /** the chats picked in the search go to the grid's first places, in the order they were picked; the others glide on */
  /** (user 2026-12-18 «добавь логи»: on the vivo the first row's avatars were blank and the names broke mid-word) — every
   *  cell on screen, as it is laid out and drawn */
  private void tgx101DumpCells (String why) {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG || recyclerView == null) return;
    StringBuilder b = new StringBuilder("share cells (" + why + "): list " + recyclerView.getWidth() + "x" + recyclerView.getHeight() + ", scroll " + recyclerView.computeVerticalScrollOffset() + ", animating " + recyclerView.isAnimating() + ", hold " + tgx101BHold);
    int n = Math.min(recyclerView.getChildCount(), 12);
    for (int i = 0; i < n; i++) {
      View v = recyclerView.getChildAt(i);
      int pos = recyclerView.getChildAdapterPosition(v);
      b.append("\n   #").append(pos).append(' ');
      if (v instanceof org.thunderdog.challegram.widget.VerticalChatView) b.append(((org.thunderdog.challegram.widget.VerticalChatView) v).tgx101Describe());
      else b.append(v.getClass().getSimpleName()).append(' ').append(v.getTop()).append(' ').append(v.getHeight());
    }
    org.thunderdog.challegram.Tgx101Diag.mark(b.toString());
  }

  private void tgx101DumpCellsSoon (String why) {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG || recyclerView == null) return;
    recyclerView.postDelayed(() -> { if (!isDestroyed()) tgx101DumpCells(why); }, 1000);
  }

  private void tgx101MoveToFront (List<TGFoundChat> chats) {
    List<TGFoundChat> all = getDisplayingChats();
    if (all == null || isDestroyed() || tgx101GridQuery != null) return;
    androidx.recyclerview.widget.DefaultItemAnimator glide = new androidx.recyclerview.widget.DefaultItemAnimator();
    glide.setMoveDuration(320L);
    glide.setAddDuration(220L);
    glide.setSupportsChangeAnimations(false);
    recyclerView.setItemAnimator(glide);
    // Saved Messages keep the first place, the picked ones come right after them; the cell before stays put, so the grid
    // doesn't follow the moved ones
    int base = (!all.isEmpty() && tdlib.isSelfChat(all.get(0).getChatId()) ? 1 : 0) + tgx101RecentCount(); // after the chats opened last
    int k = 0;
    for (TGFoundChat chat : chats) {
      if (all.size() > 0 && tdlib.isSelfChat(chat.getChatId()) && all.get(0).getAnyId() == chat.getAnyId()) continue; // Saved Messages themselves
      if (tgx101RecentIds.contains(chat.getAnyId())) continue; // a chat opened last stays where it is
      tgx101MoveOne(all, chat, base + k);
      k++;
    }
    recyclerView.invalidateItemDecorations();
    recyclerView.postDelayed(() -> { if (!isDestroyed()) recyclerView.setItemAnimator(null); }, 700);
    tgx101DumpCellsSoon("a second after the picked ones went first");
  }

  private void tgx101MoveOne (List<TGFoundChat> all, TGFoundChat chat, int to) {
    long id = chat.getAnyId();
    int at = -1;
    for (int i = 0; i < all.size(); i++) if (all.get(i) == chat) { at = i; break; }
    if (at == -1) for (int i = 0; i < all.size(); i++) if (all.get(i).getAnyId() == id && !tgx101RecentCells.contains(all.get(i))) { at = i; break; }
    if (at == to || to > all.size()) return;
    List<ListItem> items = adapter.getItems();
    if (at >= 0) {
      TGFoundChat entry = all.remove(at);
      all.add(to, entry);
      if (at < items.size()) {
        ListItem item = items.remove(at);
        items.add(to, item);
        adapter.notifyItemMoved(at, to);
      }
    } else {
      all.add(to, chat); // found past the loaded part: it comes in at the front
      items.add(to, valueOfChat(chat));
      adapter.notifyItemInserted(to);
    }
    org.thunderdog.challegram.Tgx101Diag.mark("share search: a picked chat to the front from " + at + " to " + to);
  }

  /** the sheet's colour from the search field down, fading in a little above it */
  private class Tgx101FieldFloor extends android.graphics.drawable.Drawable {
    private final android.graphics.Paint fade = new android.graphics.Paint();
    private int fadeTop = -1, fadeColor;

    @Override
    public void draw (@NonNull Canvas c) {
      android.graphics.Rect b = getBounds();
      int fill = Theme.fillingColor();
      int top = tgx101BRow != null ? b.top + tgx101BRow.getTop() : b.top;
      int fadeH = Screen.dp(18f);
      if (top - fadeH != fadeTop || fill != fadeColor) {
        fadeTop = top - fadeH;
        fadeColor = fill;
        fade.setShader(new android.graphics.LinearGradient(0, fadeTop, 0, top, fill & 0x00ffffff, fill, android.graphics.Shader.TileMode.CLAMP));
      }
      c.drawRect(b.left, Math.max(b.top, top - fadeH), b.right, top, fade);
      c.drawRect(b.left, top, b.right, b.bottom, Paints.fillingPaint(fill));
    }

    @Override public void setAlpha (int alpha) { }
    @Override public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }
    @Override public int getOpacity () { return android.graphics.PixelFormat.TRANSLUCENT; }
  }

  // ---- (user 2026-12-17 «как в эталоне»): grey stand-ins of the cells while the names are matched
  private Tgx101Skeleton tgx101Skel;

  private void tgx101SkelShow () {
    if (tgx101Skel == null || !tgx101BSearch || tgx101BHold == Integer.MIN_VALUE) return;
    if (tgx101Skel.getVisibility() != View.VISIBLE) {
      GridLayoutManager lm = (GridLayoutManager) recyclerView.getLayoutManager();
      int span = lm != null ? lm.getSpanCount() : 4;
      int rowH = Screen.dp(VerticalChatView.tgx101TwoLinesHeightDp());
      float[] cx = new float[span];
      for (int i = 0; i < span; i++) cx[i] = recyclerView.getLeft() + recyclerView.getWidth() * (i + .5f) / span;
      // the columns where the cells really stand (the grid's own side room)
      int n = 0;
      for (int i = 0; i < recyclerView.getChildCount() && n < span; i++) {
        View v = recyclerView.getChildAt(i);
        if (v instanceof VerticalChatView && Math.abs(v.getTop() - tgx101BHold) <= 2) {
          cx[n++] = recyclerView.getLeft() + v.getLeft() + v.getWidth() / 2f;
          rowH = v.getHeight();
        }
      }
      if (n > 0 && n < span) {
        float step = n > 1 ? (cx[n - 1] - cx[0]) / (n - 1) : recyclerView.getWidth() / (float) span;
        for (int i = n; i < span; i++) cx[i] = cx[0] + step * i;
      }
      tgx101Skel.set(recyclerView.getTop() + tgx101BHold, rowH, cx);
      tgx101Skel.setAlpha(0f);
      tgx101Skel.setVisibility(View.VISIBLE);
    }
    tgx101Skel.animate().cancel();
    tgx101Skel.animate().alpha(1f).setDuration(90L).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
    recyclerView.animate().cancel();
    recyclerView.animate().alpha(0f).setDuration(90L).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
    org.thunderdog.challegram.Tgx101Diag.mark("share search: stand-ins shown");
  }

  private void tgx101SkelHide () {
    if (tgx101Skel == null) return;
    recyclerView.animate().cancel();
    if (tgx101Skel.getVisibility() == View.VISIBLE) {
      tgx101Skel.animate().cancel();
      tgx101Skel.animate().alpha(0f).setDuration(160L).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).withEndAction(() -> tgx101Skel.setVisibility(View.GONE)).start();
      recyclerView.animate().alpha(1f).setDuration(180L).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
    } else if (recyclerView.getAlpha() != 1f) {
      recyclerView.setAlpha(1f);
    }
  }

  private void tgx101SkelGone () {
    tgx101SkelReadyToken = tgx101GridSearchToken;
    if (tgx101Skel != null) {
      tgx101Skel.animate().cancel();
      tgx101Skel.setVisibility(View.GONE);
    }
    if (recyclerView != null) {
      recyclerView.animate().cancel();
      recyclerView.setAlpha(1f);
    }
  }

  private static class Tgx101Skeleton extends View {
    private float firstTop;
    private int rowH;
    private float[] cx = new float[0];
    private final android.graphics.RectF rect = new android.graphics.RectF();

    Tgx101Skeleton (Context context) {
      super(context);
    }

    void set (float firstTop, int rowH, float[] cx) {
      this.firstTop = firstTop;
      this.rowH = Math.max(rowH, Screen.dp(80f));
      this.cx = cx;
      invalidate();
    }

    @Override
    protected void onDraw (Canvas c) {
      // a slow breath, as the stand-ins in the reference
      float t = (android.os.SystemClock.uptimeMillis() % 1200L) / 1200f;
      float pulse = .6f + .4f * (float) (.5 + .5 * Math.cos(t * 2 * Math.PI));
      int color = ColorUtils.alphaColor(.09f * pulse, Theme.textAccentColor());
      android.graphics.Paint paint = Paints.fillingPaint(color);
      float r = Screen.dp(25f), barH = Screen.dp(7f);
      for (float top = firstTop; top < getHeight(); top += rowH) {
        for (float x : cx) {
          c.drawCircle(x, top + Screen.dp(32f), r, paint);
          rect.set(x - Screen.dp(22f), top + Screen.dp(64f), x + Screen.dp(22f), top + Screen.dp(64f) + barH);
          c.drawRoundRect(rect, barH / 2, barH / 2, paint);
          rect.set(x - Screen.dp(14f), top + Screen.dp(77f), x + Screen.dp(14f), top + Screen.dp(77f) + barH);
          c.drawRoundRect(rect, barH / 2, barH / 2, paint);
        }
      }
      postInvalidateOnAnimation();
    }
  }

  /** the matches of a new query in the grid at once: no glide, the first row where the sheet holds it, the stand-ins away */
  private void tgx101SwapFound (List<TGFoundChat> found) {
    tgx101LastFound = found;
    List<ListItem> items = tgx101FoundItems(found);
    if (tgx101SameItems(adapter.getItems(), items)) { // the same grid (the field cleared at the opening): nothing laid out again
      tgx101SkelHide();
      return;
    }
    // (user 2026-12-18 «аватарки перерисовываются и мигают — должны переезжать, лишние уходить»): every cell was bound
    // again with each letter (its picture cleared and loaded anew); now the cells that stay keep their pictures and glide
    // to their new places, the rest fade out and in
    tgx101ShowItems(items);
    tgx101SkelHide();
    tgx101CheckHoldSoon();
  }

  private static boolean tgx101SameItems (List<ListItem> a, List<ListItem> b) {
    if (a.size() != b.size()) return false;
    for (int i = 0; i < a.size(); i++) {
      ListItem x = a.get(i), y = b.get(i);
      if (x.getViewType() != y.getViewType() || x.getId() != y.getId()) return false;
      Object dx = x.getData(), dy = y.getData();
      if (dx instanceof TGFoundChat || dy instanceof TGFoundChat) {
        if (!(dx instanceof TGFoundChat) || !(dy instanceof TGFoundChat) || ((TGFoundChat) dx).getAnyId() != ((TGFoundChat) dy).getAnyId()) return false;
      }
    }
    return true;
  }

  /** (vivo 20:04, «вв»: four matches, the sheet down to one row) — after a new grid the first row must be at the hold */
  private void tgx101CheckHoldSoon () {
    recyclerView.post(() -> {
      if (isDestroyed() || !tgx101BSearch || tgx101BHold == Integer.MIN_VALUE || recyclerView.getLayoutManager() == null) return;
      tgx101EnsureSearchRoom();
      View first = recyclerView.getLayoutManager().findViewByPosition(0);
      int top = first != null ? first.getTop() : Integer.MIN_VALUE;
      if (top == Integer.MIN_VALUE || Math.abs(top - tgx101BHold) > 2) {
        org.thunderdog.challegram.Tgx101Diag.mark("share search: first row " + (first != null ? top : "gone") + " not at the hold " + tgx101BHold + ", pad " + recyclerView.getPaddingBottom() + ", items " + adapter.getItemCount() + " — put back");
        ((LinearLayoutManager) recyclerView.getLayoutManager()).scrollToPositionWithOffset(0, tgx101HoldOffset());
      }
    });
  }

  /**
   * (emulator 20:12, vivo 20:04 «вв»): the hold is the first cell's own top, while a scroll to a position places the top of
   * its decoration — the sheet's room above the first row; given the hold as is, the row went down by that room and came
   * back on the next layout (or, on the vivo, stayed down: the sheet a row high)
   */
  private int tgx101HoldOffset () {
    return tgx101BHold - getContentOffset();
  }

  private static final float TGX101_SWIPE_ENDS_SEARCH = 70f;

  /** the grid at its top while searching: the first row where the sheet holds it */
  private boolean tgx101BApplying;
  private long tgx101KeepUntil;
  private int tgx101KeepTop = Integer.MIN_VALUE;

  /** (emulator Android 13 20:17, the vivo's «иконки не свайпаются наверх»): the search's room under the grid — a whole screen —
   *  stayed after «Done» to hold the sheet up; taller than the list, it made the list think it stood at its start while
   *  scrolled (extent below zero): a swipe down went to the sheet instead of the chats. Out of the search only the room
   *  that holds the sheet where it is stays, and less as the chats come down */
  private void tgx101TrimRoom () {
    if (tgx101BSearch || tgx101SearchExtraPadding <= 0 || recyclerView == null || recyclerView.getLayoutManager() == null) return;
    // (emulator 2026-12-24): trimmed as the search was opening — with the panel gone the list was 32 px short of the top, and
    // the sheet came up in two steps
    if (tgx101GridQuery != null || inSearchMode()) return;
    if (tgx101Keeping()) return; // the sheet is being held right now
    // (vivo video 2026-12-18 22:03 «в конце видно как завис список»): the sheet left at the half place by «Done» stood there
    // by the card's shift over the list scrolled up by the search's room; the room taken, the list fell to its start and the
    // shift stayed — the sheet twice as low (top 2224 of 3200). First the shift becomes the list's own place, then the room goes
    if (tgx101BPull > 0 && !tgx101CardPulling && (tgx101PullAnimator == null || !tgx101PullAnimator.isRunning())) {
      int scrolled = recyclerView.computeVerticalScrollOffset();
      int back = Math.max(0, Math.min(tgx101BPull, scrolled));
      if (back > 0) {
        int was = tgx101BPull;
        tgx101BApplying = true;
        try {
          tgx101SetPull(was - back);
          recyclerView.scrollBy(0, -back);
        } finally {
          tgx101BApplying = false;
        }
        checkHeaderPosition();
        org.thunderdog.challegram.Tgx101Diag.mark("share grid: the card's shift " + was + "px made the list's own place (back by " + back + ", scroll now " + recyclerView.computeVerticalScrollOffset() + ", top edge " + getTopEdge() + ")");
      }
    }
    RecyclerView.LayoutManager lm = recyclerView.getLayoutManager();
    View last = lm.findViewByPosition(adapter.getItemCount() - 1);
    int need = last == null ? 0 : Math.max(0, recyclerView.getHeight() - lm.getDecoratedBottom(last) - tgx101InsetBottom - recyclerView.getPaddingTop());
    if (need < tgx101SearchExtraPadding) {
      org.thunderdog.challegram.Tgx101Diag.mark("share grid: the room under the grid " + tgx101SearchExtraPadding + " → " + need + "px");
      tgx101SearchExtraPadding = need;
      recyclerView.post(() -> {
        if (!tgx101BSearch && recyclerView.getPaddingBottom() != tgx101InsetBottom + tgx101SearchExtraPadding) recyclerView.setPadding(0, 0, 0, tgx101InsetBottom + tgx101SearchExtraPadding);
      });
    }
  }

  /** after «Done», a layout that moved the first row down (the grid laid out again) puts it back */
  private void tgx101ApplyKeep () {
    if (!tgx101Keeping() || tgx101KeepTop == Integer.MIN_VALUE || recyclerView.getLayoutManager() == null) return;
    View first = recyclerView.getLayoutManager().findViewByPosition(0);
    if (first == null) return;
    int delta = first.getTop() - tgx101KeepTop;
    if (delta > 2) {
      if (!tgx101KeepLogged) {
        tgx101KeepLogged = true;
        org.thunderdog.challegram.Tgx101Diag.mark("share: after «Done» a layout took the sheet down by " + delta + "px — put back");
      }
      tgx101BApplying = true;
      try {
        recyclerView.scrollBy(0, delta);
      } finally {
        tgx101BApplying = false;
      }
    }
  }
  private boolean tgx101KeepLogged;

  private boolean tgx101Keeping () {
    return tgx101KeepUntil != 0 && android.os.SystemClock.uptimeMillis() < tgx101KeepUntil && !tgx101BSearch;
  }

  /** (user 2026-12-18, variant 2): how far the whole card (title and grid) is pulled down while searching, to the thumb */
  private int tgx101BPull;

  /** the most the card is pulled: the first row just over the field */
  private int tgx101PullMax () {
    if (recyclerView == null || bottomWrap == null || recyclerView.getLayoutManager() == null) return 0;
    View first = recyclerView.getLayoutManager().findViewByPosition(0);
    if (first == null) return tgx101BPull;
    int[] rv = new int[2], field = new int[2];
    recyclerView.getLocationOnScreen(rv);
    bottomWrap.getLocationOnScreen(field);
    int rvTop = rv[1] - Math.round(recyclerView.getTranslationY());
    int rowH = Screen.dp(VerticalChatView.tgx101TwoLinesHeightDp());
    return Math.max(0, field[1] - Screen.dp(8f) - rowH - (rvTop + first.getTop()));
  }

  private void tgx101SetPull (int pull) {
    int half = tgx101HalfPull();
    pull = Math.max(0, Math.min(half > 0 ? half : tgx101PullMax(), pull));
    if (pull == tgx101BPull) return;
    tgx101BPull = pull;
    recyclerView.setTranslationY(pull);
    checkHeaderPosition();
  }

  /** the sheet's top before the search took it up: the half place it opens at */
  private int tgx101HalfTop;
  private @Nullable android.animation.ValueAnimator tgx101PullAnimator;
  private boolean tgx101PullCaught;

  /** (user's video 2026-12-18 «вот как по-настоящему должен спускаться чат… смахнуть можно только в половинчатом
   *  положении»): the pull that takes the card to the sheet's half place; 0 where there is none (the window itself rose) */
  private int tgx101HalfPull () {
    if (headerView == null || recyclerView == null) return 0;
    // (vivo 19:26: after «Done» the sheet stays up, so the search opened from the top took «the half» as 0 — no settling):
    // the half is the sheet's own opening place, from its layout, wherever it stood when the search opened
    int halfTop = tgx101HalfEdge();
    if (halfTop <= 0) return 0;
    int edgeNow = getTopEdge() - tgx101BPull;
    int half = halfTop - edgeNow;
    return half >= Screen.dp(80f) ? half : 0;
  }

  /** the sheet's top edge at its half place (where it opens), from its layout */
  private int tgx101HalfEdge () {
    if (recyclerView == null) return 0;
    int halfTop = getContentOffset() - HeaderView.getSize(false) + recyclerView.getTop() - Screen.dp(VERTICAL_PADDING_SIZE) - HeaderView.getTopOffset();
    return halfTop > 0 ? halfTop : tgx101HalfTop;
  }

  /** let go: as the sheet itself — to the half place or back to the top, gliding; a further throw from the half closes it */
  private void tgx101SettlePull (int from, float moved, long ms) {
    int half = tgx101HalfPull();
    if (half <= 0) return; // no half place here: it stays where it is let go
    // (user 2026-12-18 «нужно сделать по уму»; vivo 21:53: up, back down, let go 46 dp above the half — it went back, and
    // looked like a jerk): as the iPhone's sheets — where the sheet would come to by the finger's speed decides, the
    // nearer of the two places; from where the pull began doesn't count
    float speed = ms > 0 ? moved / ms * 1000f / Screen.density() : 0f;
    // px/s at the release (+ down): the picker keeps the finger's last speed; the search's own pull only the whole move's
    float speedPx = tgx101BSearch ? (ms > 0 ? moved / ms * 1000f : 0f) : tgx101PullSpeed * 1000f;
    float projected = tgx101BPull + speedPx * .18f;
    // (user's vivo video 2026-12-29 10:24 «окно поднимается не до самого верха»; journal: thrown up at 2646 px/s from 54 px
    // over the half place it fell back): a throw goes where it is thrown, only a slow let go looks for the nearer place
    boolean thrown = !tgx101BSearch && Math.abs(speedPx) > Screen.dp(300f);
    int to = thrown ? (speedPx > 0 ? half : 0) : projected >= half / 2f ? half : 0;
    org.thunderdog.challegram.Tgx101Diag.mark("share row search: the card let go at " + tgx101BPull + "px (" + Math.round(speed) + " dp/s) → " + (to == 0 ? "the top" : "the half place " + to + "px"));
    if (tgx101PullAnimator != null) tgx101PullAnimator.cancel();
    // (vivo video 2026-12-21 12:25 «всё какое-то дерганое»; by frames: under the finger ~3.5 px/ms, at the release one frame
    // standing still, then 6.5 px/ms — the fixed 280 ms took the same way at twice the finger's speed): the glide goes on at
    // the finger's own speed (a decelerating curve starts at twice the mean: 2 × way / time), and moves in the release's frame
    final int way = to - tgx101BPull;
    final float along = way != 0 ? speedPx / 1000f * Math.signum(way) : 0f; // px/ms towards where it goes
    long glideMs = along > .3f ? Math.round(2f * Math.abs(way) / along) : 280L;
    glideMs = Math.max(140L, Math.min(650L, glideMs));
    tgx101PullAnimator = android.animation.ValueAnimator.ofInt(tgx101BPull, to);
    tgx101PullAnimator.setDuration(tgx101RealMs(glideMs));
    tgx101PullAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator(1f));
    tgx101PullAnimator.addUpdateListener(a -> {
      if (recyclerView == null || isDestroyed()) { a.cancel(); return; }
      tgx101BPull = (int) a.getAnimatedValue();
      recyclerView.setTranslationY(tgx101BPull);
      checkHeaderPosition();
    });
    org.thunderdog.challegram.Tgx101Diag.mark("share row search: the glide " + glideMs + " ms for " + way + "px at the finger's " + Math.round(along * 1000f) + " px/s");
    tgx101PullAnimator.start();
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
      android.view.Display display = recyclerView.getDisplay();
      float hz = display != null && display.getRefreshRate() > 20f ? display.getRefreshRate() : 60f;
      tgx101PullAnimator.setCurrentFraction(Math.min(1f, 1000f / hz / glideMs)); // this frame's step already
    }
  }

  /** the card back to its place (the search ends) */
  private void tgx101ResetPull (boolean animated) {
    if (tgx101PullAnimator != null) { tgx101PullAnimator.cancel(); tgx101PullAnimator = null; }
    if (tgx101BPull == 0) return;
    if (!animated || recyclerView == null) {
      tgx101BPull = 0;
      if (recyclerView != null) recyclerView.setTranslationY(0);
      checkHeaderPosition();
      return;
    }
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofInt(tgx101BPull, 0);
    a.setDuration(TGX101_RISE_MS);
    a.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    a.addUpdateListener(v -> {
      tgx101BPull = (int) v.getAnimatedValue();
      recyclerView.setTranslationY(tgx101BPull);
      checkHeaderPosition();
    });
    a.start();
  }

  private boolean tgx101AtHold () {
    if (tgx101BHold == Integer.MIN_VALUE || recyclerView.getLayoutManager() == null) return false;
    View first = recyclerView.getLayoutManager().findViewByPosition(0);
    return first != null && first.getTop() >= tgx101BHold - Screen.dp(2f);
  }

  /** the room under the last row that lets the first one stay at the hold, however few the matches */
  /** where the grid is seen to end while searching: over the field (and the keyboard under it), in the list's coordinates */
  private int tgx101GridVisibleBottom () {
    if (recyclerView == null || bottomWrap == null) return Integer.MAX_VALUE;
    int[] rv = new int[2], field = new int[2];
    recyclerView.getLocationOnScreen(rv);
    bottomWrap.getLocationOnScreen(field);
    return field[1] - rv[1] - Screen.dp(8f);
  }

  /**
   * (user's vivo video 2026-12-29 10:24 «окно поднимается не до самого верха»; journal: «top 224, asked 224, scrolled 0»): the
   * sheet stands at the top by the grid's scroll, and few found chats have nothing to scroll once the keyboard, whose height
   * was the room, is gone — the padding never gets less than what holds one screen under the title. 0: enough rows
   */
  private int tgx101FoundRoom () {
    if (tgx101GridQuery == null || tgx101BSearch || tgx101LeavingSearch || !inSearchMode() || tgx101ListMode() || recyclerView == null || adapter == null) return 0;
    // the list itself ends over the keyboard there; Android 4 makes the window lower for it and tells no inset
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && (extraBottomInset > extraBottomInsetWithoutIme || context().isKeyboardVisible())) return 0;
    int chats = 0;
    for (ListItem item : adapter.getItems()) if (item.getData() instanceof TGFoundChat) chats++;
    int rowH = Screen.dp(VerticalChatView.tgx101TwoLinesHeightDp());
    return Math.max(0, recyclerView.getHeight() - Math.max(rowH / 2, (chats + 3) / 4 * rowH));
  }

  /** Android 4–10: the list itself ends over the keyboard, on 11+ it goes on under it */
  private boolean tgx101ListEndsOverIme (int ime) {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.R && ime > 0 && TGX101_GRID_SEARCH && !tgx101ListMode() && inSearchMode();
  }

  /** the room under the grid */
  private int tgx101GridPad (int ime) {
    // (emulator Android 8.1, 2026-12-24): with the keyboard in the padding of a list that ends over it, the padding came out
    // taller than the list — it lost its place and went back to its start in the middle of the rise. The height it gave to
    // the keyboard is room to scroll as well
    if (tgx101ListEndsOverIme(ime)) return tgx101InsetBottom + Math.max(0, tgx101SearchExtraPadding - ime);
    return Math.max(tgx101InsetBottom + tgx101SearchExtraPadding, tgx101FoundRoom());
  }

  private void tgx101ApplyRoom () {
    if (recyclerView == null || tgx101BSearch) return;
    int pad = tgx101GridPad(extraBottomInset - extraBottomInsetWithoutIme);
    if (recyclerView.getPaddingBottom() != pad) recyclerView.setPadding(0, 0, 0, pad);
  }

  private void tgx101EnsureSearchRoom () {
    int need = Screen.currentHeight();
    if (tgx101SearchExtraPadding < need) {
      org.thunderdog.challegram.Tgx101Diag.mark("share search: the room under the grid was " + tgx101SearchExtraPadding + ", back to " + need);
      tgx101SearchExtraPadding = need;
    }
    if (recyclerView.getPaddingBottom() != tgx101InsetBottom + tgx101SearchExtraPadding) {
      recyclerView.setPadding(0, 0, 0, tgx101InsetBottom + tgx101SearchExtraPadding);
    }
  }

  // (user 2026-12-18 «нажимал буквы — аватарки начали быстро мигать»): the server's answers to one letter came one by
  // one (several spellings searched at once) and each laid the grid out again — 40–50 ms apart; they are gathered now
  // and shown with one move
  private @Nullable List<TGFoundChat> tgx101FoundPending;
  private int tgx101FoundPendingToken;
  private final Runnable tgx101FoundFlush = () -> {
    List<TGFoundChat> pending = tgx101FoundPending;
    tgx101FoundPending = null;
    if (pending == null || isDestroyed() || tgx101FoundPendingToken != tgx101GridSearchToken || tgx101GridQuery == null) return;
    org.thunderdog.challegram.Tgx101Diag.mark("share search: the server's answers shown at once (" + pending.size() + " chats)");
    tgx101ShowFound(new ArrayList<>(pending));
  };

  private void tgx101ShowFoundSoon (List<TGFoundChat> found, int token) {
    tgx101FoundPending = found;
    tgx101FoundPendingToken = token;
    UI.cancel(tgx101FoundFlush);
    UI.post(tgx101FoundFlush, 160L);
  }

  private void tgx101ShowFound (List<TGFoundChat> found) {
    tgx101LastFound = found;
    List<ListItem> items = tgx101FoundItems(found);
    tgx101ShowItems(items);
  }

  private List<ListItem> tgx101FoundItems (List<TGFoundChat> found) {
    List<ListItem> items = new ArrayList<>(found.size() + 1);
    // (user 2026-12-17 «держать место»): the plates' row is there from the search's first letter — with a hint while
    // nothing is picked — so the first tick doesn't push the grid down
    if (tgx101BSearch) {
      // (user 2026-12-17 «без пузырей»): no plates — the ticked chats stand first once something is typed; with nothing
      // typed the grid keeps its own order (vivo 10:26: a ticked chat stood first in the search and jumped to its own
      // place at «Done»)
      List<TGFoundChat> ordered = new ArrayList<>();
      java.util.Set<Long> put = new java.util.HashSet<>();
      // (vivo 11:4x «при выборе список не должен подстраиваться — всё стоит на месте»): the ticked ones no longer jump first
      // in the search; they go first only after «Done»
      for (int i = 0; false && i < selectedChatIds.size(); i++) {
        TGFoundChat c = selectedChats.get(selectedChatIds.get(i));
        if (c != null && put.add(c.getAnyId())) ordered.add(c);
      }
      for (TGFoundChat c : found) if (put.add(c.getAnyId())) ordered.add(c);
      addCells(ordered, items);
    } else {
      items.add(new ListItem(ListItem.TYPE_CUSTOM, R.id.btn_tgx101SharePicked));
      addCells(found, items);
    }
    if (found.isEmpty()) items.add(new ListItem(ListItem.TYPE_CUSTOM - 1, R.id.btn_tgx101ShareNothing));
    return items;
  }

  /**
   * (user's video 2026-12-18 «не думаю, что Стив Джобс хотел, чтобы так выглядело»: with each letter the cells left, then
   * flew across the grid over each other, then the new ones came — three phases, half-empty grids between them): all at
   * once now — the ones that go fade out where they stand, the new ones and the ones that jump far fade in at their places
   * with a slight grow, only the ones a row away or less glide
   */
  private static class Tgx101GridAnimator extends androidx.recyclerview.widget.DefaultItemAnimator {
    private final int glideLimit;

    Tgx101GridAnimator (int rowHeight) {
      this.glideLimit = Math.round(rowHeight * 1.1f);
      setMoveDuration(200L);
      setSupportsChangeAnimations(false);
    }

    // the cells fading out: a new letter ends them at once — left alone, a cancelled fade never told the grid it was
    // done and the cell stayed on as a ghost (emulator 16:59: «Вик» left over in an empty place)
    private final java.util.ArrayList<RecyclerView.ViewHolder> removing = new java.util.ArrayList<>();

    @Override
    public boolean animateRemove (RecyclerView.ViewHolder holder) {
      final View v = holder.itemView;
      v.animate().cancel();
      dispatchRemoveStarting(holder);
      removing.add(holder);
      v.animate().alpha(0f).scaleX(.92f).scaleY(.92f).setDuration(120L).setStartDelay(0L).setInterpolator(AnimatorUtils.ACCELERATE_INTERPOLATOR).withEndAction(() -> finishRemove(holder)).start();
      return false;
    }

    private void finishRemove (RecyclerView.ViewHolder holder) {
      if (!removing.remove(holder)) return;
      View v = holder.itemView;
      v.setAlpha(1f);
      v.setScaleX(1f);
      v.setScaleY(1f);
      dispatchRemoveFinished(holder);
    }

    @Override
    public boolean isRunning () {
      return !removing.isEmpty() || super.isRunning();
    }

    @Override
    public void endAnimations () {
      for (RecyclerView.ViewHolder h : new java.util.ArrayList<>(removing)) {
        h.itemView.animate().cancel();
        finishRemove(h);
      }
      super.endAnimations();
    }

    @Override
    public boolean animateAdd (RecyclerView.ViewHolder holder) {
      tgx101FadeIn(holder.itemView);
      dispatchAddFinished(holder);
      return false;
    }

    @Override
    public boolean animateMove (RecyclerView.ViewHolder holder, int fromX, int fromY, int toX, int toY) {
      int dx = toX - fromX, dy = toY - fromY;
      if (Math.abs(dy) > glideLimit || (dy != 0 && Math.abs(dx) > 0)) {
        // a far jump: no flight over the others — it shows up at its new place
        holder.itemView.setTranslationX(0f);
        holder.itemView.setTranslationY(0f);
        tgx101FadeIn(holder.itemView);
        dispatchMoveFinished(holder);
        return false;
      }
      return super.animateMove(holder, fromX, fromY, toX, toY);
    }

    @Override
    public void endAnimation (@NonNull RecyclerView.ViewHolder item) {
      if (removing.contains(item)) {
        item.itemView.animate().cancel();
        finishRemove(item);
      }
      super.endAnimation(item);
      item.itemView.setTranslationY(0f); // a rise cut short (Android 4.2, 2026-12-29): the cell stayed 14 dp under its row
      item.itemView.setAlpha(1f);
      item.itemView.setScaleX(1f);
      item.itemView.setScaleY(1f);
    }

    private static void tgx101FadeIn (View v) {
      v.animate().cancel();
      v.setTranslationY(0f); // it comes at its place, whatever was cut short
      v.setAlpha(0f);
      v.setScaleX(.92f);
      v.setScaleY(.92f);
      v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180L).setStartDelay(40L).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).withEndAction(null).start();
    }
  }

  private void tgx101ShowItems (List<ListItem> items) {
    // (user 2026-12-17 «аватарки должны плавно перетекать, а не резко вставать»): the matches that stay glide to their
    // new places, the rest fade out and in — the old and the new list compared by chat
    final List<ListItem> before = new ArrayList<>(adapter.getItems());
    androidx.recyclerview.widget.DiffUtil.DiffResult diff = androidx.recyclerview.widget.DiffUtil.calculateDiff(new androidx.recyclerview.widget.DiffUtil.Callback() {
      @Override public int getOldListSize () { return before.size(); }
      @Override public int getNewListSize () { return items.size(); }
      private long key (ListItem item) {
        Object data = item.getData();
        // a chat opened last stands twice: its cell of the first row is another one
        if (data instanceof TGFoundChat) return tgx101RecentCells.contains(data) ? ~((TGFoundChat) data).getChatId() : ((TGFoundChat) data).getChatId();
        return Long.MIN_VALUE + item.getViewType() * 100000L + item.getId();
      }
      @Override public boolean areItemsTheSame (int a, int b) { return key(before.get(a)) == key(items.get(b)); }
      @Override public boolean areContentsTheSame (int a, int b) { return areItemsTheSame(a, b); }
    }, true);
    UI.cancel(dropAnimator);
    // a letter typed while the last glide runs: it ends at once (no half-faded ghosts under the new matches)
    if (recyclerView.getItemAnimator() != null) recyclerView.getItemAnimator().endAnimations();
    recyclerView.setItemAnimator(new Tgx101GridAnimator(Screen.dp(VerticalChatView.tgx101TwoLinesHeightDp())));
    // the grid keeps its first row where it was: the diff alone held on to a cell further down (vivo 12:06: the search
    // opened mid-list, the picked chats' row above, out of sight)
    GridLayoutManager lm = (GridLayoutManager) recyclerView.getLayoutManager();
    View first = lm != null ? lm.findViewByPosition(0) : null;
    int firstTop = first != null ? lm.getDecoratedTop(first) : Integer.MIN_VALUE;
    adapter.getItems().clear();
    adapter.getItems().addAll(items);
    diff.dispatchUpdatesTo(adapter);
    tgx101ApplyRoom();
    tgx101DumpCellsSoon("a second after the found chats were shown");
    if (lm != null && tgx101BSearch && tgx101BHold != Integer.MIN_VALUE) { lm.scrollToPositionWithOffset(0, tgx101HoldOffset()); tgx101BUserScrolled = false; }
    else if (lm != null && firstTop != Integer.MIN_VALUE) lm.scrollToPositionWithOffset(0, firstTop);
    recyclerView.invalidateItemDecorations();
    UI.post(dropAnimator, 600L);
  }

  /** the plates of the picked chats over the matches: they come, go and change with every tick */
  private void tgx101UpdatePickedPlates () {
    if (tgx101GridQuery == null) {
      adapter.notifyItemRangeChanged(0, adapter.getItemCount());
      return;
    }
    List<ListItem> items = adapter.getItems();
    boolean has = !items.isEmpty() && items.get(0).getId() == R.id.btn_tgx101SharePicked;
    boolean need = !tgx101BSearch; // the row stays while searching (a hint in it when nothing is picked); none in the row search
    // (vivo 11:05, 11:08): inserted or removed with a notify at 0 the grid held on to the first match — the plates went out
    // of sight above it, or the match itself was lost; the matches are laid out again with the plates or without them
    if (need != has) {
      if (tgx101LastFound != null) tgx101ShowFound(tgx101LastFound);
    } else if (has) {
      View row = recyclerView.getLayoutManager() != null ? recyclerView.getLayoutManager().findViewByPosition(0) : null;
      if (row instanceof android.widget.HorizontalScrollView) tgx101FillPlates((android.widget.HorizontalScrollView) row); else adapter.notifyItemChanged(0);
    }
  }

  private android.widget.HorizontalScrollView tgx101NewPlatesRow () {
    android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(context());
    scroll.setHorizontalScrollBarEnabled(false);
    scroll.setClipToPadding(false);
    LinearLayout row = new LinearLayout(context());
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setPadding(Screen.dp(10f), Screen.dp(8f), Screen.dp(10f), Screen.dp(2f));
    scroll.addView(row);
    scroll.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return scroll;
  }

  private void tgx101FillPlates (android.widget.HorizontalScrollView scroll) {
    LinearLayout row = (LinearLayout) scroll.getChildAt(0);
    row.removeAllViews();
    if (selectedChatIds.size() == 0) {
      android.widget.TextView hint = new android.widget.TextView(context());
      hint.setText(Lang.getString(R.string.Tgx101SharePickedHint));
      hint.setSingleLine(true);
      hint.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
      hint.setTextColor(Theme.getColor(ColorId.textLight));
      hint.setGravity(Gravity.CENTER_VERTICAL);
      hint.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
      android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
      bg.setStroke(Screen.dp(1f), me.vkryl.core.ColorUtils.alphaColor(.25f, Theme.getColor(ColorId.textLight)), Screen.dp(4f), Screen.dp(3f));
      bg.setCornerRadius(Screen.dp(15f));
      hint.setBackground(bg);
      hint.setAlpha(0f);
      hint.animate().alpha(1f).setDuration(180).start();
      row.addView(hint, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(30f))); // the plates' height: nothing moves
      return;
    }
    for (int i = 0; i < selectedChatIds.size(); i++) {
      final TGFoundChat chat = selectedChats.get(selectedChatIds.get(i));
      if (chat == null) continue;
      android.widget.TextView plate = new android.widget.TextView(context());
      plate.setText(tgx101TitleOf(chat, false) + "  ×");
      plate.setSingleLine(true);
      plate.setMaxWidth(Screen.dp(180f));
      plate.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
      plate.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
      plate.setTextColor(Theme.getColor(ColorId.textLink));
      plate.setGravity(Gravity.CENTER_VERTICAL);
      plate.setPadding(Screen.dp(12f), 0, Screen.dp(10f), 0);
      android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
      bg.setColor(me.vkryl.core.ColorUtils.alphaColor(.12f, Theme.getColor(ColorId.textLink)));
      bg.setCornerRadius(Screen.dp(15f));
      plate.setBackground(bg);
      plate.setOnClickListener(v -> toggleChecked(v, chat, isChecked -> {
        if (!isChecked) tgx101SearchPicked.remove(chat.getAnyId());
        // the matches' ticks follow
        for (int p = 0; p < adapter.getItemCount(); p++) if (adapter.getItems().get(p).getData() == chat || (adapter.getItems().get(p).getData() instanceof TGFoundChat && ((TGFoundChat) adapter.getItems().get(p).getData()).getAnyId() == chat.getAnyId())) adapter.notifyItemChanged(p);
        tgx101UpdatePickedPlates();
      }));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(30f));
      lp.rightMargin = Screen.dp(6f);
      row.addView(plate, lp);
    }
  }

  @Override
  protected void applySearchTransformFactor (float factor, boolean isOpening) {
    super.applySearchTransformFactor(factor, isOpening);
    if (TGX101_GRID_SEARCH && !tgx101ListMode() && chatSearchView != null) {
      chatSearchView.setVisibility(View.INVISIBLE); // the grid is the search: no list over it
      contentView.setVisibility(View.VISIBLE);
    }
    setSmoothScrollFactor(isOpening ? factor : 1f - factor);
    setScrollLocked(factor == 1f);
    if (!Settings.instance().useEdgeToEdge() && !(TGX101_GRID_SEARCH && !tgx101ListMode())) { // (the grid's search has the panel over the keyboard)
      popupLayout.setIgnoreBottom(factor != 0f);
    }
  }

  /** who called, for the journal: a short trace was cut past its end, and the window crashed (emulator Android 8.1) */
  private static String tgx101Where (int max) {
    String trace = android.util.Log.getStackTraceString(new Throwable()).replace('\n', ' ');
    return trace.length() > max ? trace.substring(0, max) : trace;
  }

  private boolean isScrollLocked;

  private boolean scheduledScrollLock;
  private void processScrollLock () {
    scheduledScrollLock = false;
    recyclerView.stopScroll();
    if (getTopEdge() == 0) {
      GridLayoutManager manager = (GridLayoutManager) recyclerView.getLayoutManager();
      int i = manager.findFirstVisibleItemPosition();
      View view = i == 0 ? manager.findViewByPosition(0) : null;
      preventAutoScroll = i > 0 || (view != null && view.getTop() < Screen.dp(VERTICAL_PADDING_SIZE));
    } else {
      preventAutoScroll = false;
    }
  }

  private void setScrollLocked (boolean isLocked) {
    if (this.isScrollLocked != isLocked) {
      this.isScrollLocked = isLocked;
      if (isScrollLocked) {
        if (autoScrollFinished) {
          processScrollLock();
        } else {
          scheduledScrollLock = true;
        }
        forceCloseEmojiKeyboard();
        checkKeyboardVisible();
      } else {
        scheduledScrollLock = false;
      }
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_EXPAND: {
        setExpandFactor(factor);
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_EXPAND: {
        onExpansionFinished(finalFactor);
        break;
      }
    }
  }

  // PopupLayout


  @Override
  public boolean shouldTouchOutside (float x, float y) {
    if (tgx101List != null) return false; // the whole screen is the list
    return headerView != null && y < headerView.getTranslationY() - HeaderView.getSize(true);
  }

  private PopupLayout popupLayout;

  public void show () {
    show(false);
  }

  /** TGx101 (user 2026-12-18 «было 2 окна поделиться — надо закрывать старое»): the sheet opened by the last share from
   *  another app; a new share closes it first */
  private static @Nullable java.lang.ref.WeakReference<ShareController> tgx101OutsideOpen;

  public boolean tgx101IsFromOutside () {
    return getArguments() != null && getArguments().tgx101FromOutside;
  }

  public void show (boolean overlayStatusBar) {
    org.thunderdog.challegram.Tgx101Diag.mark("share picker: open (overlay status bar " + overlayStatusBar + ")");
    if (getArguments() != null && getArguments().tgx101FromOutside) {
      ShareController old = tgx101OutsideOpen != null ? tgx101OutsideOpen.get() : null;
      if (old != null && old != this && !old.isDestroyed() && old.popupLayout != null) {
        org.thunderdog.challegram.Tgx101Diag.mark("share: a new share from outside — the old sheet closed first");
        old.popupLayout.hideWindow(false);
      }
      tgx101OutsideOpen = new java.lang.ref.WeakReference<>(this);
      context().tgx101ClearForOutsideShare(); // opened while this was being made ready, or under the passcode
    }
    // TGx101 (user 2026-12-03 10:29, log 10:28:58 «chat jump caught»): text shared from a browser over a chat left with
    // the keyboard up — the chat under the picker kept the keyboard's room (1315 px, no keyboard), the sent message glided
    // up in it, and the picker's close dropped the room to 212 mid-glide: the chat jerked and the message ended 106 px
    // under the field. The room without the keyboard is put back before anything is sent
    if (context != null && context.navigation() != null) {
      ViewController<?> under = context.navigation().getCurrentStackItem();
      if (under instanceof MessagesController) ((MessagesController) under).tgx101PutRestRoom("share picker");
    }
    if (tdlib == null) {
      if (getExportContentState() == EXPORT_AVAILABLE) {
        exportContent();
        destroy();
      }
      return;
    }
    popupLayout = new PopupLayout(context()) {
      @Override
      public void onCustomShowComplete () {
        super.onCustomShowComplete();
        if (!isDestroyed()) {
          recyclerView.invalidateItemDecorations();
          tgx101WarmUpChatSearch();
          // (bug 2026-10-19) a keyboard of the window under the picker squeezed it to a strip: it goes once the picker is up
          View under = context().getCurrentFocus();
          if (under instanceof android.widget.EditText && context().isKeyboardVisible()) {
            org.thunderdog.challegram.Tgx101Diag.mark("share picker: the keyboard under it hidden");
            Keyboard.hide(under);
            under.clearFocus();
          }
        }
      }
    };
    popupLayout.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    // popupLayout.set®(View.LAYER_TYPE_HARDWARE, Views.LAYER_PAINT);
    popupLayout.setBoundController(this);
    popupLayout.setPopupHeightProvider(this);
    popupLayout.setOverlayStatusBar(overlayStatusBar);
    popupLayout.init(Settings.instance().useEdgeToEdge());
    popupLayout.setAlwaysApplyIme(true);
    popupLayout.setHideKeyboard();
    popupLayout.setNeedRootInsets();
    popupLayout.tgx101KeyboardBackAtOnce = true;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) tgx101EnsureImeCallback(); // the field follows the keyboard frame by frame
    popupLayout.setTouchProvider(this);
    popupLayout.setIgnoreHorizontal();
    popupLayout.tgx101SetKeepsDim(); // TGx101 (user 2026-12-01 11:53): a tap beside it on the chats must not be taken for one on them
    tgx101SetCloseGuard();
    getValue();
    context().addFullScreenView(this, false);
  }

  @Override
  public void dispatchSystemInsets (View parentView, ViewGroup.MarginLayoutParams originalParams, Rect legacyInsets, Rect insets, Rect insetsWithoutIme, Rect systemInsets, Rect systemInsetsWithoutIme, boolean fitsSystemWindows) {
    super.dispatchSystemInsets(parentView, originalParams, legacyInsets, insets, insetsWithoutIme, systemInsets, systemInsetsWithoutIme, fitsSystemWindows);
    originalParams.bottomMargin = 0;
    if (tgx101IgnoresBottomInset()) return; // the chat's keyboard rises under the leaving window: its grid stays as it is
    tgx101InsetBottom = insets.bottom;
    int ime = insets.bottom - insetsWithoutIme.bottom;
    if (tgx101ListEndsOverIme(ime)) tgx101InsetBottom = insetsWithoutIme.bottom;
    recyclerView.setPadding(0, 0, 0, tgx101GridPad(ime));
    setBottomInset(insets.bottom, insetsWithoutIme.bottom);
    if (tgx101List != null) {
      tgx101List.setBottomInset(insets.bottom);
      tgx101List.setTopInset(insets.top);
    }
  }

  @Override
  protected boolean useDropShadow () {
    return false;
  }

  private boolean openLaunched;

  private void launchOpenAnimation () {
    if (!openLaunched) {
      openLaunched = true;
      if (getArguments() != null && getArguments().tgx101FromOutside) {
        // (user 2026-12-19 «окно поделиться из внешнего приложения появляется не плавно… не всегда»; emulator frames: it
        // rose while the system was still zooming the window in, in ~5 frames at 0.5×): from another app it waits for
        // the window to be in place, then rises in its own 400 ms
        // (2026-12-31): built and drawn unseen while the window still comes in, so nothing is left to wait for after it
        final PopupLayout popup = popupLayout;
        if (context().tgx101IsHoldingForShare()) {
          // (user 2027-01-01, variant А): the first frame on the screen already has it open
          popup.tgx101StandsAtOnce = true;
          popup.showSimplePopupView(getValue(), calculateTotalHeight());
          return;
        }
        popup.tgx101RealTimeIn = popup.tgx101RiseHeld = true;
        popup.showSimplePopupView(getValue(), calculateTotalHeight());
        context().tgx101RunWhenInPlace(() -> popup.tgx101RiseHeld = false, 700);
      } else {
        popupLayout.showSimplePopupView(getValue(), calculateTotalHeight());
      }
    }
  }

  private int getTargetHeight () {
    return Screen.currentHeight(); // UI.getContext(getContext()).getNavigation().getWrap().getMeasuredHeight();
  }

  private int getContentOffset () {
    // (2026-12-20, emulator h64 in split screen's smallest window): the 60 % rule left no room for a single row between
    // the title and the field — a low window opens the grid whole, the chats right under the title
    if (getTargetHeight() < Screen.dp(480f)) return 0;
    int offset = getTargetHeight() / 2 - HeaderView.getSize(true) - (isExpanded ? calculateMovementDistance() : 0) + (canShareLink ? 0 : tgx101SendHeight() / 2 + extraBottomInset);
    // (emulator Android 8.1, 2026-12-24): there the keyboard comes at once in the middle of the search's rise — the room over
    // the first row grew by it and the sheet, half way up, went back down and stopped short of the top
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && TGX101_GRID_SEARCH && !tgx101ListMode() && inSearchMode()) {
      int ime = extraBottomInset - extraBottomInsetWithoutIme;
      if (ime > 0) offset += (isExpanded && !canShareLink ? ime : 0) - (canShareLink ? 0 : ime);
    }
    // (user 2026-12-16, mockup Б «окно не выше 60 %»): it opens no higher than 60 % of the screen — the title and the
    // lupa stay in the thumb's reach; pulling the chats up still brings the rest
    return Math.max(offset, Math.round(getTargetHeight() * .40f) - HeaderView.getTopOffset());
  }

  private int calculateTotalHeight () {
    if (tgx101List != null) return getTargetHeight();
    return getTargetHeight() - (getContentOffset() + HeaderView.getTopOffset());
  }

  @Override
  public int getCurrentPopupHeight () {
    if (tgx101List != null) return getTargetHeight();
    return (getTargetHeight() - detectTopRecyclerEdge() - (int) ((float) HeaderView.getTopOffset() * (1f - (lickView != null ? lickView.factor : 0f))));
  }

  // Data loading

  private final Map<String, TdlibChatListSlice> listByChatList = new HashMap<>();
  private final Map<String, List<TGFoundChat>> chatsByChatList = new HashMap<>();

  private @Nullable TdlibChatListSlice getDisplayingList () {
    return getListByChatList(displayingChatList);
  }

  private @Nullable List<TGFoundChat> getDisplayingChats () {
    return getChatsByChatList(displayingChatList);
  }

  private @Nullable TdlibChatListSlice getListByChatList (TdApi.ChatList chatList) {
    return listByChatList.get(TD.makeChatListKey(chatList));
  }

  private void bindListToChatList (TdApi.ChatList chatList, TdlibChatListSlice list) {
    listByChatList.put(TD.makeChatListKey(chatList), list);
  }

  // ---- TGx101 (user 2026-12-04 «при удержании чат можно перемещать и ставить на любое место из 5 первых строк, текущую
  // логику с предпросмотром убираем»): a hold picks a chat of the first five rows up, it goes where the finger lets it go;
  // those five rows stay in that order next times (2026-12-24: the rows two to four, and only the chats carried)

  // (user 2026-12-24): the first row is fixed, the second, the third and the fourth are the user's, the fifth and on are not

  /** the place counted from the second row's start, -1 — not in the rows that can be changed */
  private int tgx101PlaceAt (int position) {
    int row = calculateSpanCount();
    return position >= row && position < row * (1 + Tgx101ShareOrder.MOVABLE_ROWS) ? position - row : -1;
  }

  private boolean tgx101CanDrag () {
    return TD.isChatListMain(displayingChatList) && tgx101Ordered && !inSearchMode();
  }

  private final Runnable dropAnimator = () -> {
    if (recyclerView != null) recyclerView.setItemAnimator(null);
  };

  // ---- TGx101 (user 2026-12-17 «часто бывают ложные нажатия при перемещении» → variant 1, «режим изменить порядок»): a
  // hold no longer picks a chat up; it switches the order mode on — the first rows sway, any of them goes under the
  // finger at once, taps tick nothing; «Done» in the header or back ends it. Out of the mode nothing moves

  private boolean tgx101ReorderMode;
  private androidx.recyclerview.widget.ItemTouchHelper tgx101Dragger;
  private boolean tgx101SwallowUp;

  private void tgx101SetReorderMode (boolean on) {
    if (tgx101ReorderMode == on) return;
    tgx101ReorderMode = on;
    org.thunderdog.challegram.Tgx101Diag.mark("share picker: order mode " + (on ? "on" : "off"));
    // (emulator 2026-12-24: a chat taken in the order mode went left, up and down, but never to the right): the list keeps a
    // move to the right for the back swipe — here it carries a chat
    if (recyclerView != null) recyclerView.setTgx101OwnRightSwipes(on);
    if (on) UI.showToast(R.string.Tgx101ShareRecentHint, Toast.LENGTH_LONG); // why the first ones don't move
    int[] ids = {R.id.menu_btn_copy, R.id.menu_btn_forward, R.id.menu_btn_search, R.id.menu_btn_more};
    for (int id : ids) headerView.updateCustomButton(R.id.menu_search, id, v -> v.setVisibility(on ? View.GONE : View.VISIBLE));
    headerView.updateCustomButton(R.id.menu_search, R.id.btn_tgx101ShareOrderDone, v -> v.setVisibility(on ? View.VISIBLE : View.GONE));
    headerView.updateCustomButton(R.id.menu_search, R.id.btn_tgx101ShareOrderReset, v -> v.setVisibility(on && !Tgx101ShareOrder.places(tdlib).isEmpty() ? View.VISIBLE : View.GONE));
    // (user 2026-12-17 «полоса, где колокольчик, ещё не ушла»): in the order mode the name, the bell, the calendar, the
    // search, the comment and «Send» do nothing — they fade away and the grid runs on to the sheet's bottom
    tgx101UpdateBar(true);
    // (emulator 20:52: with the bottom gone the chat showed through under the grid) — the sheet's own colour to its bottom
    if (tgx101CardFill != null) {
      if (on) {
        tgx101CardFill.setTranslationY(headerView.getTranslationY());
        tgx101CardFill.setVisibility(View.VISIBLE);
      } else if (!tgx101BSearch) {
        recyclerView.postDelayed(() -> { if (!tgx101ReorderMode && !tgx101BSearch) tgx101CardFill.setVisibility(View.GONE); }, 220L);
      }
    }
    if (on) {
      headerCell.setSubtitle(Lang.lowercase(Lang.getString(R.string.Tgx101ShareOrderHint)));
      tgx101SwayStart = android.os.SystemClock.uptimeMillis();
      recyclerView.postOnAnimation(tgx101Sway);
    } else {
      updateHeader();
      for (int i = 0; i < recyclerView.getChildCount(); i++) recyclerView.getChildAt(i).setRotation(0f);
    }
  }

  private long tgx101SwayStart;
  private final Runnable tgx101Sway = new Runnable() {
    @Override
    public void run () {
      if (!tgx101ReorderMode || recyclerView == null || isDestroyed()) return;
      float t = (android.os.SystemClock.uptimeMillis() - tgx101SwayStart) / 1000f;
      for (int i = 0; i < recyclerView.getChildCount(); i++) {
        View child = recyclerView.getChildAt(i);
        int at = recyclerView.getChildAdapterPosition(child);
        // (user 2026-12-21 «верхние 3 иконки не должны танцевать»): what can't be moved stands still — the chats opened last
        // and Saved Messages
        boolean sways = tgx101PlaceAt(at) >= 0 && at < adapter.getItemCount() && adapter.getItems().get(at).getData() instanceof TGFoundChat && child.getScaleX() == 1f
          && !tgx101IsRecentAt(at) && !tdlib.isSelfChat(((TGFoundChat) adapter.getItems().get(at).getData()).getChatId());
        // a soft sway, each a little out of step with its neighbours, as on the iPhone's home screen
        child.setRotation(sways ? (float) Math.sin(t * Math.PI * 2 * 3.2f + at * 1.7f) * 1.6f : 0f);
      }
      recyclerView.postOnAnimation(this);
    }
  };

  private @Nullable android.view.GestureDetector tgx101Hold;

  /**
   * (user's vivo video 2026-12-29 10:24 «опускаешь, поднимаешь окно — под пальцем выделяются имена»; journal: a tick exactly
   * 0.4 s after each touch, the finger long gone): a pull is taken by a listener that stands before the hold's one, which
   * then hears neither the moves nor the lift — its timer went off by itself. Whoever takes the finger ends the hold
   */
  private void tgx101DropHold () {
    if (tgx101Hold == null) return;
    long now = android.os.SystemClock.uptimeMillis();
    MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0);
    tgx101Hold.onTouchEvent(cancel);
    cancel.recycle();
  }

  private void tgx101AttachOrderMode () {
    final android.view.GestureDetector hold = tgx101Hold = new android.view.GestureDetector(context(), new android.view.GestureDetector.SimpleOnGestureListener() {
      @Override
      public void onLongPress (@NonNull MotionEvent e) {
        // (user 2026-12-17 «по долгому удержанию не должно быть вызвано меню перетаскивания»): only ⋮ turns the order mode on;
        // a hold ticks the chat (user 2026-12-24)
        if (tgx101ReorderMode || tgx101Leaving || isSent) return;
        // a finger that pulls the sheet or scrolls the chats is not a hold, however slow
        if (tgx101Pulling || tgx101CardPulling || recyclerView.getScrollState() != RecyclerView.SCROLL_STATE_IDLE || !autoScrollFinished) return;
        View child = recyclerView.findChildViewUnder(e.getX(), e.getY());
        int at = child != null ? recyclerView.getChildAdapterPosition(child) : -1;
        if (!(child instanceof VerticalChatView) || at < 0 || at >= adapter.getItems().size() || !(adapter.getItems().get(at).getData() instanceof TGFoundChat)) return;
        tgx101SwallowUp = true; // the finger's lift after the hold is not a tap
        long now = android.os.SystemClock.uptimeMillis();
        MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0);
        child.dispatchTouchEvent(cancel);
        cancel.recycle();
        child.setPressed(false);
        UI.hapticVibrate(child, true);
        tgx101TickCell(child, (TGFoundChat) adapter.getItems().get(at).getData());
      }
    });
    hold.setIsLongpressEnabled(true);
    recyclerView.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
      @Override
      public boolean onInterceptTouchEvent (@NonNull RecyclerView rv, @NonNull MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) tgx101SwallowUp = false;
        if (tgx101ReorderMode) {
          switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
              // (check 2026-12-17: a swipe down in the mode folded the sheet and asked to close; a drag scrolled the sheet
              // with it): in the mode the sheet under the list does not take the finger
              if (rv.getParent() != null) rv.getParent().requestDisallowInterceptTouchEvent(true);
              View child = rv.findChildViewUnder(e.getX(), e.getY());
              RecyclerView.ViewHolder holder = child != null ? rv.getChildViewHolder(child) : null;
              int at = holder != null ? holder.getBindingAdapterPosition() : -1;
              // (user 2026-12-17 «при перетаскивании должен работать свайп, чтобы нижние чаты поднимать; перетаскивание по
              // небольшому удержанию»): a swipe scrolls the grid; a finger kept still a moment takes the chat — any chat,
              // so one from far below can be carried up to the first rows
              // (user 2026-12-21 «перетаскивание работает, если 2 секунды ждать»): what the finger does in the mode
              org.thunderdog.challegram.Tgx101Diag.mark("share order touch: down at " + at + " (" + Math.round(e.getX()) + "," + Math.round(e.getY()) + ")");
              tgx101PressAt = android.os.SystemClock.uptimeMillis();
              if (at >= 0 && adapter.getItems().get(at).getData() instanceof TGFoundChat) {
                tgx101PressX = e.getX();
                tgx101PressY = e.getY();
                tgx101PressHolder = holder;
                rv.removeCallbacks(tgx101TakeChat);
                rv.postDelayed(tgx101TakeChat, TGX101_TAKE_AFTER);
              }
              break;
            }
            case MotionEvent.ACTION_MOVE: {
              if (tgx101PressHolder != null && Math.hypot(e.getX() - tgx101PressX, e.getY() - tgx101PressY) > Screen.getTouchSlop()) {
                org.thunderdog.challegram.Tgx101Diag.mark("share order touch: moved " + Math.round(Math.hypot(e.getX() - tgx101PressX, e.getY() - tgx101PressY)) + "px (slop " + Screen.getTouchSlop() + ") " + (android.os.SystemClock.uptimeMillis() - tgx101PressAt) + " ms after down, before the take — a scroll");
                rv.removeCallbacks(tgx101TakeChat); // a swipe: the grid scrolls
                tgx101PressHolder = null;
              }
              break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
              if (tgx101PressHolder != null) org.thunderdog.challegram.Tgx101Diag.mark("share order touch: " + (e.getActionMasked() == MotionEvent.ACTION_UP ? "up" : "cancel") + " " + (android.os.SystemClock.uptimeMillis() - tgx101PressAt) + " ms after down, before the take");
              rv.removeCallbacks(tgx101TakeChat);
              tgx101PressHolder = null;
              break;
          }
          return false;
        }
        hold.onTouchEvent(e);
        if (tgx101SwallowUp && (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL)) {
          tgx101SwallowUp = false;
          return true; // the chat gets a cancel, not a tap
        }
        return false;
      }
    });
  }

  private static final long TGX101_TAKE_AFTER = 180L;
  private float tgx101PressX, tgx101PressY;
  private long tgx101PressAt;
  private @Nullable RecyclerView.ViewHolder tgx101PressHolder;
  private final Runnable tgx101TakeChat = () -> {
    RecyclerView.ViewHolder holder = tgx101PressHolder;
    tgx101PressHolder = null;
    org.thunderdog.challegram.Tgx101Diag.mark("share order touch: take " + (holder != null ? holder.getBindingAdapterPosition() : -1) + " " + (android.os.SystemClock.uptimeMillis() - tgx101PressAt) + " ms after down, mode " + tgx101ReorderMode + ", scroll state " + (recyclerView != null ? recyclerView.getScrollState() : -1));
    if (holder == null || !tgx101ReorderMode || tgx101Dragger == null || holder.getBindingAdapterPosition() < 0) return;
    // (user 2026-12-21 «когда выделяю иконку, опять двойная вибрация… одно правило во всём приложении»): the chat's own
    // long press (its preview hold, with its own vibration) would still fire under a finger kept still — the chat is
    // told the touch is over; the only vibration is the take's (onSelectedChanged)
    long now = android.os.SystemClock.uptimeMillis();
    MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0f, 0f, 0);
    holder.itemView.dispatchTouchEvent(cancel);
    cancel.recycle();
    holder.itemView.cancelLongPress();
    holder.itemView.setPressed(false);
    tgx101Dragger.startDrag(holder);
  };

  private void tgx101AttachDrag () {
    tgx101AttachOrderMode();
    tgx101Dragger = new androidx.recyclerview.widget.ItemTouchHelper(new androidx.recyclerview.widget.ItemTouchHelper.Callback() {
      @Override
      public int getMovementFlags (@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder holder) {
        int at = holder.getBindingAdapterPosition();
        if (!tgx101ReorderMode || !tgx101CanDrag() || tgx101GridQuery != null || at < 0 || !(adapter.getItems().get(at).getData() instanceof TGFoundChat)) return 0;
        if (at < calculateSpanCount() || tgx101IsRecentAt(at)) {
          UI.showToast(R.string.Tgx101ShareRecentHint, Toast.LENGTH_SHORT);
          return 0;
        }
        int all = androidx.recyclerview.widget.ItemTouchHelper.UP | androidx.recyclerview.widget.ItemTouchHelper.DOWN | androidx.recyclerview.widget.ItemTouchHelper.LEFT | androidx.recyclerview.widget.ItemTouchHelper.RIGHT;
        return makeMovementFlags(all, 0);
      }

      @Override
      public boolean onMove (@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder from, @NonNull RecyclerView.ViewHolder to) {
        int a = from.getBindingAdapterPosition(), b = to.getBindingAdapterPosition();
        // (user 2026-12-17 «перетаскивать можно все чаты!»): any chat to any place
        if (a < 0 || b < 0 || !(adapter.getItems().get(b).getData() instanceof TGFoundChat)) return false;
        if (tgx101IsRecentAt(b)) return false; // the chats opened last keep their places
        // (user 2026-12-20 «перемещение топорно — чтобы поставить на место, ненужную аватарку вытесняешь тремя другими»,
        // chosen «обмен местами»): nothing gives way while a chat is carried — the one under it is marked, and on release the
        // two change places
        return false;
      }

      private @Nullable View swapTarget;
      private float dragX, dragY;
      private boolean followed; // where the carried chat is drawn, in the list

      // (user 2026-12-21 «усовершенствуй анимацию смены иконок в моменте смены одной на другую, сделай приятнее»): the chat
      // under the finger leans a little towards the place it will go to and softens — it shows where it goes, not just
      // that it is chosen
      private void markSwapTarget (@Nullable View target, @Nullable View carried) {
        if (target == swapTarget) return;
        if (swapTarget != null) swapTarget.animate().translationX(0f).translationY(0f).scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(0).setDuration(180).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
        swapTarget = target;
        if (target != null && carried != null) {
          float dx = carried.getLeft() - target.getLeft(), dy = carried.getTop() - target.getTop();
          float len = (float) Math.hypot(dx, dy), lean = len > 0 ? Screen.dp(9f) / len : 0f;
          target.animate().translationX(dx * lean).translationY(dy * lean).scaleX(.9f).scaleY(.9f).alpha(.7f).setStartDelay(0).setDuration(200).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
        }
      }

      @Override
      public void onChildDraw (@NonNull android.graphics.Canvas c, @NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder holder, float dX, float dY, int actionState, boolean active) {
        super.onChildDraw(c, rv, holder, dX, dY, actionState, active);
        if (actionState != androidx.recyclerview.widget.ItemTouchHelper.ACTION_STATE_DRAG || !active) return;
        View v = holder.itemView;
        if (!followed && (dX != 0f || dY != 0f)) {
          followed = true;
          org.thunderdog.challegram.Tgx101Diag.mark("share order touch: the chat follows the finger " + (android.os.SystemClock.uptimeMillis() - tgx101PressAt) + " ms after down");
        }
        dragX = v.getLeft() + dX;
        dragY = v.getTop() + dY;
        float cx = v.getLeft() + dX + v.getWidth() / 2f, cy = v.getTop() + dY + v.getHeight() / 2f;
        View under = null;
        for (int i = rv.getChildCount() - 1; i >= 0; i--) {
          View child = rv.getChildAt(i);
          if (child == v) continue;
          if (cx >= child.getLeft() && cx < child.getRight() && cy >= child.getTop() && cy < child.getBottom()) { under = child; break; }
        }
        int at = under != null ? rv.getChildAdapterPosition(under) : -1;
        if (at < 0 || !(adapter.getItems().get(at).getData() instanceof TGFoundChat) || tgx101IsRecentAt(at) || tgx101PlaceAt(at) < 0
          || tdlib.isSelfChat(((TGFoundChat) adapter.getItems().get(at).getData()).getChatId())) under = null; // nor Saved Messages
        markSwapTarget(under, v);
      }

      private void swap (int a, int b) {
        List<ListItem> items = adapter.getItems();
        List<TGFoundChat> chats = getChatsByChatList(displayingChatList);
        if (chats != null && a < chats.size() && b < chats.size()) {
          TGFoundChat t = chats.get(a);
          chats.set(a, chats.get(b));
          chats.set(b, t);
        }
        items.add(b, items.remove(a));
        adapter.notifyItemMoved(a, b);
        int back = a < b ? b - 1 : b + 1; // where the one that stood at b is now
        items.add(a, items.remove(back));
        adapter.notifyItemMoved(back, a);
      }

      @Override
      public void onSelectedChanged (@Nullable RecyclerView.ViewHolder holder, int state) {
        super.onSelectedChanged(holder, state);
        org.thunderdog.challegram.Tgx101Diag.mark("share order touch: dragger state " + state + " for " + (holder != null ? holder.getBindingAdapterPosition() : -1) + ", " + (android.os.SystemClock.uptimeMillis() - tgx101PressAt) + " ms after down");
        if (state == androidx.recyclerview.widget.ItemTouchHelper.ACTION_STATE_DRAG && holder != null) {
          followed = false;
          // (user 2026-12-04 «перестановку сделай плавной»): while a chat is carried the others glide to their new places
          // instead of jumping; the list has no animator otherwise
          UI.cancel(dropAnimator);
          androidx.recyclerview.widget.DefaultItemAnimator glide = new androidx.recyclerview.widget.DefaultItemAnimator();
          glide.setMoveDuration(220L);
          glide.setSupportsChangeAnimations(false);
          recyclerView.setItemAnimator(glide);
          holder.itemView.animate().scaleX(1.12f).scaleY(1.12f).setDuration(120).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
          UI.hapticVibrate(holder.itemView, false);
        }
      }

      @Override
      public void clearView (@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder holder) {
        super.clearView(rv, holder);
        View target = swapTarget;
        swapTarget = null;
        final View carried = holder.itemView;
        int a = holder.getBindingAdapterPosition(), b = target != null ? rv.getChildAdapterPosition(target) : -1;
        if (target != null && a >= 0 && b >= 0 && a != b) {
          org.thunderdog.challegram.Tgx101Diag.mark("share picker: chats " + a + " and " + b + " change places");
          // the two are laid out in their new places at once, then drawn from where they were seen: the carried one lands
          // from under the finger with a small settle, the other glides over to the place it leaned to and grows back
          final float carriedX = dragX, carriedY = dragY, carriedScale = carried.getScaleX();
          final float targetX = target.getLeft() + target.getTranslationX(), targetY = target.getTop() + target.getTranslationY();
          final float targetScale = target.getScaleX(), targetAlpha = target.getAlpha();
          UI.cancel(dropAnimator);
          if (rv.getItemAnimator() != null) rv.getItemAnimator().endAnimations();
          rv.setItemAnimator(null);
          carried.animate().cancel();
          target.animate().cancel();
          Object data = adapter.getItems().get(a).getData();
          int place = tgx101PlaceAt(b);
          if (place >= 0 && data instanceof TGFoundChat && ((TGFoundChat) data).getAnyId() != 0) {
            Tgx101ShareOrder.putAt(tdlib, ((TGFoundChat) data).getAnyId(), tgx101PlaceAt(a), place);
            org.thunderdog.challegram.Tgx101Diag.mark("share picker: place " + place + " set, " + Tgx101ShareOrder.places(tdlib).size() + " kept");
          }
          swap(a, b);
          recyclerView.invalidateItemDecorations();
          rv.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw () {
              rv.getViewTreeObserver().removeOnPreDrawListener(this);
              carried.setTranslationX(carriedX - carried.getLeft());
              carried.setTranslationY(carriedY - carried.getTop());
              carried.setScaleX(carriedScale);
              carried.setScaleY(carriedScale);
              carried.animate().translationX(0f).translationY(0f).scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(300)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.4f)).start();
              target.setTranslationX(targetX - target.getLeft());
              target.setTranslationY(targetY - target.getTop());
              target.setScaleX(targetScale);
              target.setScaleY(targetScale);
              target.setAlpha(targetAlpha);
              target.animate().translationX(0f).translationY(0f).scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(0).setDuration(340)
                .setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
              return true;
            }
          });
        } else {
          if (target != null) target.animate().translationX(0f).translationY(0f).scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(0).setDuration(160).start();
          carried.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
        }
        UI.post(dropAnimator, 260L); // the last glides end first
      }

      @Override
      public void onSwiped (@NonNull RecyclerView.ViewHolder holder, int direction) { }

      // released over a chat, the carried one doesn't fly back to its old place first: the two change places from where
      // they are (see clearView)
      @Override
      public long getAnimationDuration (@NonNull RecyclerView rv, int type, float dx, float dy) {
        return swapTarget != null && type == androidx.recyclerview.widget.ItemTouchHelper.ANIMATION_TYPE_DRAG ? 0L : super.getAnimationDuration(rv, type, dx, dy);
      }

      // (user 2026-12-17 «отзывчивость перемещения иконок по уму»): a neighbour gives way once the carried chat covers a
      // quarter of it, not half — the grid answers the finger at once
      @Override
      public float getMoveThreshold (@NonNull RecyclerView.ViewHolder holder) {
        return .25f;
      }

      // (vivo 20:45: carried up to the first row, the chat scrolled the list, and the sheet, whose top follows the first
      // row, slid down with it) — with the first row in sight the list doesn't scroll back; on the way down it does, gently
      @Override
      public int interpolateOutOfBoundsScroll (@NonNull RecyclerView rv, int viewSize, int viewSizeOutOfBounds, int totalSize, long msSinceStartScroll) {
        int by = super.interpolateOutOfBoundsScroll(rv, viewSize, viewSizeOutOfBounds, totalSize, msSinceStartScroll);
        if (by < 0 && rv.getLayoutManager() != null && rv.getLayoutManager().findViewByPosition(0) != null) return 0;
        return by;
      }

      @Override
      public boolean isLongPressDragEnabled () {
        return false; // only in the order mode, at once (see tgx101AttachOrderMode)
      }
    });
    tgx101Dragger.attachToRecyclerView(recyclerView);
  }

  private @Nullable List<TGFoundChat> getChatsByChatList (TdApi.ChatList chatList) {
    return chatsByChatList.get(TD.makeChatListKey(chatList));
  }

  private void bindChatsToChatList (TdApi.ChatList chatList, List<TGFoundChat> chats) {
    chatsByChatList.put(TD.makeChatListKey(chatList), chats);
  }

  private void displayChatList (CharSequence title, TdApi.ChatList chatList) {
    if (isDisplayingChatList(chatList))
      return;
    headerCell.setTitle(StringUtils.isEmptyOrBlank(title) ? getName() : title);
    displayingChatList = chatList;
    if (getListByChatList(chatList) != null) {
      List<TGFoundChat> chats = getChatsByChatList(chatList);
      if (chats != null && !chats.isEmpty()) {
        List<ListItem> items = new ArrayList<>(chats.size());
        addCells(chats, items);
        adapter.setItems(items, false);
      } else {
        adapter.setItems(Collections.singletonList(emptyItem()), false);
      }
    } else {
      adapter.setItems(Collections.singletonList(emptyItem()), false);
      initializeChatList(chatList);
    }
    recyclerView.invalidateItemDecorations();
    if (tgx101List != null) tgx101List.refresh();
  }

  private void displayChats (TdApi.ChatList chatList, List<TGFoundChat> chats) {
    if (tgx101List != null) UI.post(() -> { if (tgx101List != null && !isDestroyed()) tgx101List.refresh(); });
    List<TGFoundChat> displayingChats = getChatsByChatList(chatList);
    if (displayingChats == null) {
      bindChatsToChatList(chatList, chats);
    } else {
      ArrayUtils.ensureCapacity(displayingChats, displayingChats.size() + chats.size());
      displayingChats.addAll(chats);
    }

    if (isDisplayingChatList(chatList) && tgx101GridQuery != null) {
      tgx101FilterGrid(tgx101GridQuery); // a page came while searching: the matches in it join the grid
    } else if (isDisplayingChatList(chatList)) {
      if (isEmptyItem(adapter.getItem(0))) {
        adapter.getItems().remove(0);
        adapter.notifyItemRemoved(0);
      }
      final int startIndex = adapter.getItems().size();
      addCells(chats, adapter.getItems());
      if (recyclerView.getAdapter() == null) {
        recyclerView.setAdapter(adapter);
        launchOpenAnimation();
      } else {
        int newItemCount = adapter.getItems().size() - startIndex;
        if (newItemCount > 0) {
          adapter.notifyItemRangeInserted(startIndex, newItemCount);
          recyclerView.invalidateItemDecorations();
        }
      }
    }
  }

  private static void addCells (List<TGFoundChat> entries, List<ListItem> out) {
    if (entries.isEmpty()) {
      return;
    }
    ArrayUtils.ensureCapacity(out, out.size() + entries.size());
    for (TGFoundChat entry : entries) {
      out.add(valueOfChat(entry));
    }
  }

  private static ListItem valueOfChat (TGFoundChat chat) {
    return new ListItem(ListItem.TYPE_CHAT_VERTICAL_FULLWIDTH, R.id.chat).setData(chat).setLongId(chat.getAnyId());
  }

  private static ListItem emptyItem () {
    return new ListItem(ListItem.TYPE_PADDING, android.R.id.empty).setHeight(Screen.dp(org.thunderdog.challegram.widget.VerticalChatView.tgx101TwoLinesHeightDp()) + Screen.dp(VERTICAL_PADDING_SIZE));
  }

  private static boolean isEmptyItem (@Nullable ListItem item) {
    return item != null && item.getId() == android.R.id.empty;
  }

  // Button

  private static class SendButton extends FrameLayoutFix implements FactorAnimator.Target {
    public SendButton (Context context) {
      super(context);
      ViewUtils.setBackground(this, new Drawable() {
        @Override
        public void draw (@NonNull Canvas c) {
          doDraw(c);
        }

        @Override
        public void setAlpha (@IntRange(from = 0, to = 255) int alpha) {

        }

        @Override
        public void setColorFilter (@Nullable ColorFilter colorFilter) {

        }

        @Override
        @SuppressWarnings("deprecation")
        public int getOpacity () {
          return PixelFormat.UNKNOWN;
        }
      });
      View view = new View(context);
      RippleSupport.setTransparentSelector(view);
      Views.setClickable(view);
      view.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      addView(view);
    }

    private boolean isReady;
    private FactorAnimator animator;

    public void setIsReady (boolean isReady, boolean animated) {
      if (this.isReady != isReady) {
        this.isReady = isReady;
        final float toFactor = isReady ? 1f : 0f;
        if (animated) {
          if (animator == null) {
            animator = new FactorAnimator(0, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, this.factor);
          }
          animator.animateTo(toFactor);
        } else {
          if (animator != null) {
            animator.forceFactor(toFactor);
          }
          setFactor(toFactor);
        }
      }
    }

    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      setFactor(factor);
    }

    @Override
    public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {

    }

    private float factor; // 0f -> copy link, 1f -> send

    private void setFactor (float factor) {
      if (this.factor != factor) {
        this.factor = factor;
        invalidate();
      }
    }

    private String sendText;
    private boolean sendTextFake;
    private float sendWidth;

    private String copyText;
    private boolean copyTextFake;
    private float copyWidth;

    public void setShareText (@NonNull String text) {
      this.copyText = Lang.uppercase(text);
      this.copyTextFake = Text.needFakeBold(copyText);
      this.copyWidth = U.measureText(copyText, Paints.getTitleBigPaint(copyTextFake));
    }

    public void setSendText (@NonNull String text) {
      sendText = Lang.uppercase(text);
      sendTextFake = Text.needFakeBold(sendText);
      sendWidth = U.measureText(sendText, Paints.getTitleBigPaint(sendTextFake));
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      super.onMeasure(widthMeasureSpec, heightMeasureSpec);
      if (sendText == null) {
        setSendText(Lang.getString(R.string.Send));
      }
      if (copyText == null) {
        setShareText(Lang.getString(R.string.ShareBtnLink));
      }
    }

    private boolean tgx101Muted;

    public void tgx101SetMuted (boolean muted) {
      if (this.tgx101Muted != muted) {
        this.tgx101Muted = muted;
        invalidate();
      }
    }

    private void doDraw (Canvas c) {
      final int width = getMeasuredWidth();
      final int height = getMeasuredHeight();
      final int buttonHeight = Screen.dp(tgx101Muted ? 50f : 56f);
      // (user 2026-10-20 «кнопку отправить сделай чуть приглушенней, когда активна. в наших цветах»): when forwarding the
      // ready button is the options' own muted blue — the accent over the panel — with the accent text, not the loud fill
      final int readyColor = tgx101Muted ? ColorUtils.compositeColor(Theme.fillingColor(), ColorUtils.alphaColor(.32f, Theme.getColor(ColorId.textLink))) : Theme.getColor(ColorId.fillingPositive); // (user 2026-10-20) a bit richer: .2 → .32
      final int readyText = tgx101Muted ? Theme.getColor(ColorId.textLink) : Theme.getColor(ColorId.fillingPositiveContent);
      final int idleText = tgx101Muted ? Theme.getColor(ColorId.textLight) : Theme.getColor(ColorId.textNeutral);
      final int color = factor == 0f ? Theme.fillingColor() : factor == 1f ? readyColor : ColorUtils.fromToArgb(Theme.fillingColor(), readyColor, factor);
      c.drawColor(color);
      if (factor != 0f && factor != 1f) {
        float radius = (float) Math.sqrt(width * width + height * height) * .5f;
        c.drawCircle(width / 2f, buttonHeight / 2f, radius * factor, Paints.fillingPaint(ColorUtils.alphaColor(factor, readyColor)));
      }
      final int textColor = factor == 0f ? idleText : factor == 1f ? readyText : ColorUtils.fromToArgb(idleText, readyText, factor);
      if (factor <= .5f) {
        TextPaint paint = Paints.getTitleBigPaint(copyTextFake);
        final int sourceTextColor = paint.getColor();
        paint.setColor(textColor);
        c.drawText(copyText, width / 2f - copyWidth / 2, buttonHeight / 2f + Screen.dp(7f), paint);
        paint.setColor(sourceTextColor);
      }
      if (factor >= .5f) {
        TextPaint paint = Paints.getTitleBigPaint(sendTextFake);
        final int sourceTextColor = paint.getColor();
        paint.setColor(textColor);
        c.drawText(sendText, width / 2f - sendWidth / 2, buttonHeight / 2f + Screen.dp(7f), paint);
        paint.setColor(sourceTextColor);
      }
    }
  }

  private boolean isExpanded;
  private FactorAnimator expandAnimator;
  private float expandFactor;
  private static final int ANIMATOR_EXPAND = 1;

  private void setExpandFactor (float factor) {
    if (this.expandFactor != factor) {
      this.expandFactor = factor;
      float y = calculateRecyclerOffset();
      recyclerView.setTranslationY(y);
      checkCommentPosition();
      checkHeaderPosition();
      if (!canShareLink && !tgx101BSearch) {
        bottomShadow.setAlpha(expandFactor >= .2f ? 1f : expandFactor / .2f);
      }
      if (sendHint != null) {
        sendHint.reposition();
      }
    }
  }

  /** the keyboard's height this frame while it moves, -1 at rest */
  private int tgx101ImeNow = -1;
  private View tgx101GapFill;
  private android.animation.ValueAnimator tgx101ImeGlide;

  /** the panel rides from where a keyboard of {@code from} px put it to where {@code to} puts it */
  // ---- (user 2026-12-21 «нижний навбар с кнопками и полем прыгает… раньше этого не было… сначала логи»): every frame
  // for a while after the keyboard or the search moves — how long it took, where the keyboard, the panel and the grid are,
  // and whether anything was laid out anew in it

  private long tgx101TrackUntil, tgx101TrackLast;
  private int tgx101TrackLayouts, tgx101TrackN;
  private String tgx101TrackWhy;
  private boolean tgx101TrackLayoutHooked;

  private final android.view.Choreographer.FrameCallback tgx101TrackFrame = new android.view.Choreographer.FrameCallback() {
    @Override
    public void doFrame (long frameTimeNanos) {
      if (isDestroyed() || bottomWrap == null) return;
      long now = android.os.SystemClock.uptimeMillis();
      int[] at = new int[2];
      bottomWrap.getLocationOnScreen(at);
      android.view.WindowInsets wi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? bottomWrap.getRootWindowInsets() : null;
      int ime = wi != null ? wi.getInsets(android.view.WindowInsets.Type.ime()).bottom : -1;
      int margin = recyclerView.getLayoutParams() instanceof ViewGroup.MarginLayoutParams ? ((ViewGroup.MarginLayoutParams) recyclerView.getLayoutParams()).bottomMargin : 0;
      org.thunderdog.challegram.Tgx101Diag.mark("share track " + tgx101TrackWhy + " #" + tgx101TrackN + " +" + (now - tgx101TrackLast) + " ms: ime " + ime + ", inset " + extraBottomInset + ", ime now " + tgx101ImeNow + ", follow " + Math.round(tgx101ImeFollow())
        + ", panel y " + at[1] + " (ty " + Math.round(bottomWrap.getTranslationY()) + ", top " + bottomWrap.getTop() + ")"
        + ", grid " + recyclerView.getTop() + "…" + recyclerView.getBottom() + " margin " + margin + ", header y " + Math.round(headerView.getTranslationY())
        + ", layouts " + tgx101TrackLayouts + (recyclerView.isLayoutRequested() ? ", layout asked" : ""));
      tgx101TrackLayouts = 0;
      tgx101TrackLast = now;
      tgx101TrackN++;
      if (now < tgx101TrackUntil) android.view.Choreographer.getInstance().postFrameCallback(this);
    }
  };

  private void tgx101Track (String why) {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG || recyclerView == null || wrapView == null) return;
    if (!tgx101TrackLayoutHooked) {
      tgx101TrackLayoutHooked = true;
      View.OnLayoutChangeListener count = (v, l, t, r, b, ol, ot, or, ob) -> tgx101TrackLayouts++;
      wrapView.addOnLayoutChangeListener(count);
      recyclerView.addOnLayoutChangeListener(count);
      if (bottomWrap != null) bottomWrap.addOnLayoutChangeListener(count);
    }
    boolean running = android.os.SystemClock.uptimeMillis() < tgx101TrackUntil;
    tgx101TrackUntil = android.os.SystemClock.uptimeMillis() + 1200;
    tgx101TrackWhy = why;
    if (!running) {
      tgx101TrackN = 0;
      tgx101TrackLast = android.os.SystemClock.uptimeMillis();
      android.view.Choreographer.getInstance().postFrameCallback(tgx101TrackFrame);
    }
  }

  private void tgx101GlideImeFrom (int from, int to) {
    if (tgx101ImeGlide != null) tgx101ImeGlide.cancel();
    org.thunderdog.challegram.Tgx101Diag.mark("share: keyboard resized at rest " + from + " → " + to + "px, the panel glides");
    tgx101ImeNow = from;
    tgx101ImeGlide = android.animation.ValueAnimator.ofInt(from, to);
    tgx101ImeGlide.setDuration(tgx101RealMs(180));
    tgx101ImeGlide.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    tgx101ImeGlide.addUpdateListener(a -> {
      if (tgx101RunningIme != null) return; // a real keyboard animation took over
      tgx101ImeNow = (Integer) a.getAnimatedValue();
      checkCommentPosition();
    });
    tgx101ImeGlide.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (tgx101ImeGlide != animation) return;
        tgx101ImeGlide = null;
        if (tgx101RunningIme == null) {
          tgx101ImeNow = -1;
          checkCommentPosition();
        }
      }
    });
    checkCommentPosition();
    tgx101ImeGlide.start();
  }

  /** (user 2026-12-17 «поле ввода прыгает», vivo video: the keyboard went down, the field stood and fell at once at the
   * end): while the keyboard moves the field is shifted from where it is laid out to where the keyboard is this frame */
  private float tgx101ImeFollow () {
    if (!Settings.instance().useEdgeToEdge()) return 0f;
    if (tgx101ImeNow < 0) return -tgx101ImeLift;
    // (emulator, test keyboard: the strip shows over the keyboard's told height from its very first frame, even at 0) — the
    // field keeps over the keyboard's drawn top, never lower than its own place over the navigation bar
    int now = Math.max(tgx101ImeNow + Math.round(tgx101ImeLift), extraBottomInsetWithoutIme);
    return extraBottomInset - now;
  }

  // ---- (user's vivo video 2026-12-21 «что-то не доезжает, потом подъезд с запозданием»; frames: the keyboard is drawn whole
  // with its suggestions strip from its first frame, yet tells the app 160 px less until 0.3 s after it stands — the field
  // rode under the strip, then came up). Any keyboard: the height it last stood at is kept; when it comes back lower than
  // that and grows to it right after, the field goes straight to that height. If it does not grow, the field goes down to it

  private boolean tgx101ImeDriven; // the app moves the keyboard itself this moment
  private int tgx101RiseId;
  private static int tgx101ImeFullSeen = -1;
  private static String tgx101ImeFullSeenKey;

  // (vivo video 2026-12-21 11:08, frames 101–112: the first rise after a restart knew nothing yet and the field rode under
  // the strip) — kept between runs, one per orientation
  // the keyboard's whole inset from the screen's bottom (navigation bar included); the old key kept it without the bar
  private static String tgx101ImeKey () {
    return "tgx101_ime_inset_" + (UI.isLandscape() ? "land" : "port");
  }

  private static int tgx101ImeFullSeen () {
    String key = tgx101ImeKey();
    if (tgx101ImeFullSeen < 0 || !key.equals(tgx101ImeFullSeenKey)) { // turned: the other orientation's own height
      tgx101ImeFullSeenKey = key;
      tgx101ImeFullSeen = Settings.instance().pmc().getInt(key, 0);
    }
    return tgx101ImeFullSeen;
  }

  private static void tgx101SetImeFullSeen (int height) {
    if (tgx101ImeFullSeen() == height) return;
    tgx101ImeFullSeen = height;
    Settings.instance().pmc().putInt(tgx101ImeKey(), height);
  } // the keyboard's own height the last time it stood, px
  private float tgx101ImeLift; // how much higher than the keyboard's word the panel stands now
  private int tgx101ImeLiftPending; // the growth still awaited
  private android.animation.ValueAnimator tgx101ImeLiftDrop;

  private void tgx101DropLift (boolean animated) {
    if (tgx101ImeLiftDrop != null) {
      tgx101ImeLiftDrop.cancel();
      tgx101ImeLiftDrop = null;
    }
    tgx101ImeLiftPending = 0;
    if (tgx101ImeLift == 0f) return;
    if (!animated) {
      tgx101ImeLift = 0f;
      checkCommentPosition();
      return;
    }
    final android.animation.ValueAnimator drop = android.animation.ValueAnimator.ofFloat(tgx101ImeLift, 0f);
    drop.setDuration(tgx101RealMs(180));
    drop.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    drop.addUpdateListener(a -> {
      if (tgx101ImeLiftDrop != a) return;
      tgx101ImeLift = (float) a.getAnimatedValue();
      checkCommentPosition();
    });
    tgx101ImeLiftDrop = drop;
    drop.start();
  }

  private void checkCommentPosition () {
    if (tgx101List != null) tgx101List.setImeShift(tgx101ImeFollow()); // the list from the bottom rides the keyboard too
    if (bottomWrap != null) {
      if (tgx101GapFill != null) tgx101GapFill.invalidate();
      float y = (float) calculateMovementDistance() * (1f - expandFactor) - getKeyboardOffset() + tgx101ImeFollow() + tgx101BarSlide();
      bottomWrap.setTranslationY(y);
      // (emulator probe 2026-12-20, «Без имени» and the field gone for 2–3 frames as the search opened): the filling under
      // the panel took the keyboard's whole height at once and covered the panel still riding down there — it rides with it
      if (spaceView != null) spaceView.setTranslationY(tgx101ImeFollow());
      // (user's vivo video 2026-12-20 19:38 «снизу какая-то чёрная подложка, которая едет вместе с клавиатурой»): the grid
      // is laid out above the panel, so it was cut at the keyboard's whole height at once while the panel still rode down
      // there — an empty band between them for the whole rise; the grid's bottom rides with the panel instead
      if (tgx101List == null && recyclerView != null && recyclerView.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
        int margin = -Math.round(tgx101ImeFollow() + tgx101BarSlide());
        ViewGroup.MarginLayoutParams rp = (ViewGroup.MarginLayoutParams) recyclerView.getLayoutParams();
        if (rp.bottomMargin != margin) {
          rp.bottomMargin = margin;
          recyclerView.setLayoutParams(rp);
        }
      }
      if (OPEN_KEYBOARD_WITH_AUTOSCROLL) {
        stubInputView.setTranslationY(y);
      }
      bottomShadow.setTranslationY(y);
      if (!canShareLink) {
        sendButton.setTranslationY(y);
      }
      checkButtonsPosition();
    }
  }

  private void checkButtonsPosition () {
    if (bottomWrap != null) {
      int add = Math.max(0, inputView.getMeasuredHeight() - Screen.dp(48f));
      if (tgx101OptionsRow != null && tgx101OptionsRow.getVisibility() != View.GONE) {
        add += tgx101OptionsRow.getMeasuredHeight(); // the options are over the field
      }
      float y = bottomWrap.getTranslationY() + add;
      if (tgx101Bubbles()) {
        // the big «Send»: from the options row's top to the field's first line, staying by the field when it grows
        int options = tgx101OptionsRow != null && tgx101OptionsRow.getVisibility() != View.GONE ? tgx101OptionsRow.getMeasuredHeight() : 0;
        int h = options + Screen.dp(48f);
        ViewGroup.LayoutParams lp = okButton.getLayoutParams();
        if (lp != null && lp.height != h) {
          lp.height = h;
          okButton.setLayoutParams(lp);
        }
        okButton.setTranslationY(bottomWrap.getTranslationY() + Math.max(0, inputView.getMeasuredHeight() - Screen.dp(48f)));
      } else {
        okButton.setTranslationY(y);
      }
      if (tgx101DoneButton != null) tgx101DoneButton.setTranslationY(y);
      emojiButton.setTranslationY(y);
      if (tgx101InChatButton != null) tgx101InChatButton.setTranslationY(y);
    }
  }

  private boolean needBottomOffset () {
    if (tgx101Bubbles()) return isSendHidden && extraBottomInset > 0; // no bar under the field: it keeps off the system bar itself
    return isSendHidden && extraBottomInset > extraBottomInsetWithoutIme;
  }

  @Override
  public boolean supportsBottomInset () {
    return true;
  }

  private int tgx101LastInset, tgx101LastInsetWithoutIme;

  @Override
  protected boolean tgx101IgnoresBottomInset () {
    return context().tgx101IsKeyboardUnder(popupLayout); // thrown away by the finger, it is not «hidden» yet
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    // (vivo journal 2026-12-21 «inset 1103 → 1103»): the fields are set before this is called — what was is kept here
    int was = tgx101LastInset, wasWithoutIme = tgx101LastInsetWithoutIme;
    tgx101LastInset = extraBottomInset;
    tgx101LastInsetWithoutIme = extraBottomInsetWithoutIme;
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    if (was != extraBottomInset) tgx101Track("inset");
    if (inSearchMode()) org.thunderdog.challegram.Tgx101Diag.mark("share ime: inset " + was + " → " + extraBottomInset + " (without " + extraBottomInsetWithoutIme + "), running " + (tgx101RunningIme != null) + ", ime now " + tgx101ImeNow);
    // (user 2026-12-20, vivo video «клавиатура наезжает, потом панель подпрыгивает»; journal: the search rise drove the
    // keyboard to 943 px, then it added its suggestions, «size changed by 160px without animation»): a keyboard that
    // changes its height at rest without an animation — the panel glides the difference instead of jumping
    if (tgx101ImeLift > 0f && extraBottomInset > was && was > wasWithoutIme) {
      // the awaited growth: the field already stands there
      int left = Math.max(0, tgx101ImeLiftPending - (extraBottomInset - was));
      org.thunderdog.challegram.Tgx101Diag.mark("share search: the keyboard grew " + (extraBottomInset - was) + "px as awaited, the field already there" + (left > 0 ? ", " + left + "px still awaited" : ""));
      if (tgx101ImeLiftDrop != null) { tgx101ImeLiftDrop.cancel(); tgx101ImeLiftDrop = null; }
      tgx101ImeLiftPending = left;
      tgx101ImeLift = Math.max(0f, tgx101ImeLift - (extraBottomInset - was));
      was = extraBottomInset; // no glide
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && tgx101RunningIme == null && tgx101ImeLiftPending == 0 && extraBottomInset > extraBottomInsetWithoutIme) {
      tgx101SetImeFullSeen(extraBottomInset);
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && tgx101RunningIme == null && tgx101ImeNow < 0
      && was > wasWithoutIme && extraBottomInset > extraBottomInsetWithoutIme && extraBottomInset < was
      && was - extraBottomInset < Screen.dp(160f)) {
      // only lower: (emulator, test keyboard «H» 2026-12-21) grown at rest, the keyboard covers the field at once — a glide up
      // left it under the strip 8 frames more; it now goes there in the very frame the app hears of it
      tgx101GlideImeFrom(was, extraBottomInset);
    }
    // pulled down while searching, then the keyboard asked for again: the sheet goes back up over it
    if (inSearchMode() && !tgx101BSearch && tgx101BPull > 0 && extraBottomInset > extraBottomInsetWithoutIme) tgx101ResetPull(true);
    if (tgx101Card > 0f && wrapView != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) wrapView.invalidateOutline();
    if (keyboardFrameLayout != null) {
      keyboardFrameLayout.setExtraBottomInset(extraBottomInset, extraBottomInsetWithoutIme);
    }
    Views.setLayoutHeight(sendButton, tgx101SendHeight() + extraBottomInset);
      if (spaceView != null) {
      spaceView.setLayoutHeight(extraBottomInset, false);
      spaceView.setVisibility(needBottomOffset() ? View.VISIBLE : View.INVISIBLE);
    }
    if (needBottomOffset()) {
      Views.setBottomMargin(bottomWrap, extraBottomInset);
    } else {
      Views.setBottomMargin(bottomWrap, 0);
    }
    checkCommentPosition();
    checkButtonsPosition();
  }

  private int calculateMovementDistance () {
    if (canShareLink) {
      return Math.max(bottomWrap.getMeasuredHeight(), Screen.dp(48f));
    } else {
      return Math.max(bottomWrap.getMeasuredHeight(), Screen.dp(48f)) + tgx101SendHeight() + extraBottomInset;
    }
  }

  private boolean appliedRecyclerMargin;

  private void setAppliedRecyclerMargin (boolean isApplied) {
    if (this.appliedRecyclerMargin != isApplied) {
      this.appliedRecyclerMargin = isApplied;
      recyclerView.setTranslationY(calculateRecyclerOffset());
      ((RelativeLayout.LayoutParams) recyclerView.getLayoutParams()).addRule(RelativeLayout.ABOVE, isApplied ? R.id.share_bottom : canShareLink ? R.id.btn_send : 0);
      recyclerView.setLayoutParams(recyclerView.getLayoutParams());
      recyclerView.invalidateItemDecorations();
      if (ignoreRecyclerMovement && savedPosition == 0) {
        if (isApplied) {
          recyclerView.scrollBy(0, calculateMovementDistance() * -1);
        } else {
          ((LinearLayoutManager) recyclerView.getLayoutManager()).scrollToPositionWithOffset(savedPosition, savedOffset - getContentOffset());
        }
      }
      inputView.setEnabled(isApplied);
    }
  }

  private void checkInputEnabled (int top) {
    final boolean isEnabled = appliedRecyclerMargin /*&& top == 0*/;
    if (inputView.isEnabled() != isEnabled) {
      inputView.setEnabled(isEnabled);
    }
    if (OPEN_KEYBOARD_WITH_AUTOSCROLL) {
      stubInputView.setEnabled(!isEnabled);
    }
    if (OPEN_KEYBOARD_WITH_AUTOSCROLL) {
      if (isEnabled && openKeyboardUponFinishingAutoScroll) {
        openKeyboardUponFinishingAutoScroll = false;
        Keyboard.show(inputView);
      }
    }
  }

  private boolean topEnsured;
  private int topEnsuredBy;

  private void resetTopEnsuredState () {
    topEnsured = false;
  }

  private void ensureTopPosition () {
    int top = getTopEdge();
    if (top > 0) {
      topEnsured = true;
      topEnsuredBy = top;
      tgx101ScrollWithKeyboard(top);
    } else {
      topEnsured = false;
    }
  }

  // TGx101 (user video 2026-10-28 20:06 «дёргание при „Поделиться“»): a tap on the comment put the sheet at the top of
  // the screen in one frame while the keyboard was only starting to slide — now it goes up (and back) along with it
  private static final android.view.animation.Interpolator TGX101_KEYBOARD_CURVE = androidx.core.view.animation.PathInterpolatorCompat.create(.2f, 0f, 0f, 1f);

  private void tgx101ScrollWithKeyboard (int by) {
    recyclerView.stopScroll();
    recyclerView.smoothScrollBy(0, by, TGX101_KEYBOARD_CURVE, 280);
  }

  private void restoreEnsuredTopPosition () {
    if (topEnsured) {
      tgx101ScrollWithKeyboard(-topEnsuredBy);
      topEnsured = false;
    }
  }

  private boolean isSendHidden;

  private void setSendButtonHidden (boolean isHidden) {
    if (this.isSendHidden != isHidden) {
      this.isSendHidden = isHidden;
      sendButton.setVisibility(isHidden ? View.GONE : View.VISIBLE);
      RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) bottomWrap.getLayoutParams();
      if (isHidden) {
        params.addRule(RelativeLayout.ABOVE, 0);
        params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      } else {
        params.addRule(RelativeLayout.ABOVE, R.id.btn_send);
        params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
      }
      params.bottomMargin = needBottomOffset() ? extraBottomInset : 0;
      if (spaceView != null) {
        spaceView.setLayoutHeight(extraBottomInset, false);
        spaceView.setVisibility(needBottomOffset() ? View.VISIBLE : View.INVISIBLE);
      }
      okButton.setVisibility(isHidden ? View.VISIBLE : View.INVISIBLE);
      Views.updateLayoutParams(bottomWrap);
    }
  }

  @Override
  public boolean onKeyboardStateChanged (boolean visible) {
    if (inSearchMode() || isSent) {
      boolean changed = super.onKeyboardStateChanged(visible);
      tgx101ApplyRoom(); // Android 4–10: the room under a few found chats is for the time without the keyboard
      return changed;
    }
    if (visible && !getKeyboardState()) {
      closeEmojiKeyboard(true);
    }
    boolean result = super.onKeyboardStateChanged(visible);
    if (keyboardFrameLayout != null) {
      keyboardFrameLayout.onKeyboardStateChanged(visible);
    }
    checkKeyboardVisible();
    return result;
  }

  private float calculateRecyclerOffset () {
    return appliedRecyclerMargin || ignoreRecyclerMovement ? 0f : (float) calculateMovementDistance() * expandFactor * -1f;
  }

  private int savedPosition, savedOffset;

  // Returns whether animation should start after onLayout
  private boolean onPrepareToExpand (final float toFactor) {
    ignoreRecyclerMovement = getTopEdge() <= HeaderView.getTopOffset() * 2;
    if (ignoreRecyclerMovement) {
      LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
      savedPosition = manager.findFirstVisibleItemPosition();
      /*if (savedPosition == 0) {
        ignoreRecyclerMovement = false;
      }*/
      View view = manager.findViewByPosition(savedPosition);
      savedOffset = view != null ? view.getTop() : 0;
    }
    if (appliedRecyclerMargin && toFactor < 1f) {
      setAppliedRecyclerMargin(false);
      return true;
    }
    return false;
  }

  private void onExpansionFinished (float finalFactor) {
    if (finalFactor == 1f) {
      setAppliedRecyclerMargin(true);
      setLockFocusView(inputView, false);
    } else {
      setLockFocusView(null);
    }
  }

  private boolean expansionAnimationScheduled;
  private float scheduledExpansionFactor;

  private void launchExpansionAnimation () {
    if (expansionAnimationScheduled) {
      expansionAnimationScheduled = false;
      expandAnimator.animateTo(scheduledExpansionFactor);
    }
  }

  private boolean ignoreRecyclerMovement;
  private TooltipOverlayView.TooltipInfo sendHint;

  private void setIsExpanded (boolean isExpanded) {
    if (this.isExpanded != isExpanded) {
      this.isExpanded = isExpanded;

      if (isExpanded) {
        CharSequence hint;
        long tutorialFlag = Settings.TUTORIAL_FORWARD_SCHEDULE;
        long singleChatId = selectedChatIds.size() == 1 ? selectedChatIds.get(0) : 0;
        if (ChatId.isSecret(singleChatId)) {
          hint = null;
        } else if (tdlib.isSelfChat(singleChatId)) {
          hint = Lang.getString(R.string.HoldToRemind);
        } else if (ChatId.isPrivate(singleChatId) && tdlib.cache().userLastSeenAvailable(ChatId.toUserId(singleChatId))) {
          hint = Lang.getStringBold(R.string.HoldToSchedule2, tdlib.cache().userFirstName(ChatId.toUserId(singleChatId)));
        } else if (tdlib.isChannel(singleChatId)) {
          hint = Lang.getString(R.string.HoldToSilentBroadcast);
        } else {
          hint = Lang.getString(R.string.HoldToSchedule);
        }
        if (mode == MODE_MESSAGES) {
          hint = null; // (mockup «Пересылка: капсулы») the options are in sight now
        } else if (mode == MODE_MESSAGES && Settings.instance().needTutorial(Settings.TUTORIAL_FORWARD_COPY)) {
          hint = Lang.getString(R.string.HoldToSendAsCopy);
          tutorialFlag = Settings.TUTORIAL_FORWARD_COPY;
        }
        if (hint != null && Settings.instance().needTutorial(tutorialFlag)) {
          Settings.instance().markTutorialAsShown(tutorialFlag);
          if (tutorialFlag != Settings.TUTORIAL_FORWARD_SCHEDULE) {
            Settings.instance().markTutorialAsShown(Settings.TUTORIAL_FORWARD_SCHEDULE);
          }
          sendHint = context().tooltipManager().builder(new SingleViewProvider(null) {
            @Nullable
            @Override
            public View findAnyTarget () {
              return isSendHidden ? okButton : sendButton;
            }
          }).show(tdlib, hint).hideDelayed();
        }
      } else {
        if (sendHint != null) {
          sendHint.hideNow();
        }
        resetTopEnsuredState();
        hideSoftwareKeyboard();
      }

      final boolean animated = getSearchTransformFactor() == 0f;
      final float toFactor = isExpanded ? 1f : 0f;
      if (animated) {
        if (expandAnimator == null) {
          expandAnimator = new FactorAnimator(ANIMATOR_EXPAND, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, this.expandFactor);
        }
        if (onPrepareToExpand(toFactor)) {
          expansionAnimationScheduled = true;
          scheduledExpansionFactor = toFactor;
        } else {
          expandAnimator.animateTo(toFactor);
        }
      } else {
        if (expandAnimator != null) {
          expandAnimator.forceFactor(toFactor);
        }
        expansionAnimationScheduled = false;
        setExpandFactor(toFactor);
        onExpansionFinished(toFactor);
      }
    }
  }

  /** (user 2026-10-20 «её можно слегка сделать уже по высоте») — a bit lower when forwarding */
  private int tgx101SendHeight () {
    if (tgx101Bubbles()) return 0;
    return Screen.dp(tgx101KeepBottom() ? 50f : 56f);
  }

  private boolean tgx101KeepBottom () {
    return !canShareLink;
  }

  // (user 2026-12-16, variant 3 «в нашем стиле»): forwarding, the field is a capsule with round bubbles at its right —
  // «Send», and, when exactly one chat is ticked, «to the chat» coming out of it (one bubble again for several chats)
  private boolean tgx101Bubbles () {
    // (user 2026-12-18 «окно, когда делюсь из другого приложения, подвести под наш дизайн»): every share, not only forwarding
    return tgx101KeepBottom();
  }

  private static final float TGX101_BIG_SEND_ROOM = 68f; // «Send»'s column: 52 dp wide with 8 dp on each side (user 2026-12-20, mockup «вариант А»: a tall narrow outlined button)
  private View tgx101InChatButton;
  private float tgx101InChatFactor;
  private android.animation.ValueAnimator tgx101InChatAnimator;
  private float tgx101InChatTarget;

  private void tgx101UpdateBubbles () {
    if (!tgx101Bubbles() || okButton == null) return;
    okButton.invalidate();
    if (tgx101DoneButton != null) tgx101DoneButton.invalidate(); // its count
    tgx101AnimateSendReady(selectedChats.size() > 0);
    float target = selectedChats.size() == 1 && mode == MODE_MESSAGES ? 1f : 0f; // «to the chat» takes the messages along: forwarding only
    if (tgx101InChatTarget == target) return;
    tgx101InChatTarget = target;
    if (tgx101InChatAnimator != null) tgx101InChatAnimator.cancel();
    if (tgx101InChatButton == null) return;
    // (user's video 2026-12-16 «смотри как пропадает кнопка в чат»: it was gone in 2 frames, «Send» turned grey at once)
    // — both ways 320 ms on the standard curve; the field gives its room back only when the bubble is inside «Send»
    if (target == 1f) tgx101SetFieldRoom(1f);
    tgx101InChatAnimator = android.animation.ValueAnimator.ofFloat(tgx101InChatFactor, target);
    tgx101InChatAnimator.setDuration(320);
    tgx101InChatAnimator.setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.4f, 0f, .2f, 1f));
    tgx101InChatAnimator.addUpdateListener(a -> tgx101SetInChatFactor((float) a.getAnimatedValue()));
    tgx101InChatAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (tgx101InChatTarget == 0f && tgx101InChatFactor == 0f) tgx101SetFieldRoom(0f);
      }
    });
    tgx101InChatAnimator.start();
  }

  private float tgx101SendReady;
  private android.animation.ValueAnimator tgx101SendReadyAnimator;

  private void tgx101AnimateSendReady (boolean ready) {
    float target = ready ? 1f : 0f;
    if (tgx101SendReadyAnimator != null) tgx101SendReadyAnimator.cancel();
    if (tgx101SendReady == target) return;
    tgx101SendReadyAnimator = android.animation.ValueAnimator.ofFloat(tgx101SendReady, target);
    tgx101SendReadyAnimator.setDuration(240);
    tgx101SendReadyAnimator.addUpdateListener(a -> {
      tgx101SendReady = (float) a.getAnimatedValue();
      if (okButton != null) okButton.invalidate();
    });
    tgx101SendReadyAnimator.start();
  }

  private void tgx101SetFieldRoom (float shown) {
    inputView.setPadding(inputView.getPaddingLeft(), inputView.getPaddingTop(), Screen.dp(TGX101_BIG_SEND_ROOM + 8f), inputView.getPaddingBottom());
  }

  private void tgx101SetInChatFactor (float f) {
    tgx101InChatFactor = f;
    float shown = Math.max(0f, Math.min(1f, f));
    View b = tgx101InChatButton;
    b.setVisibility(shown > 0f && !tgx101BSearch ? View.VISIBLE : View.INVISIBLE); // (check 2026-12-17): not over the search
    b.setAlpha(shown);
    b.setScaleX(.5f + .5f * f);
    b.setScaleY(.5f + .5f * f);
    b.setTranslationX((1f - f) * Screen.dp(47.5f)); // it comes out of «Send» and goes back into it
    inputView.invalidate(); // the capsule follows; the text room changes once, not every frame
  }

  // ---- TGx101 (user 2026-12-18, mockup 3 «только кругленькая иконка профиля, крупненькая, на месте лупы»)

  private boolean tgx101ShowAccountAvatar () {
    return getArguments() != null && getArguments().tgx101FromOutside && context() instanceof org.thunderdog.challegram.MainActivity && ((org.thunderdog.challegram.MainActivity) context()).tgx101CanShareAs();
  }

  private void tgx101AddAccountAvatar (HeaderView header, LinearLayout menu) {
    FrameLayout frame = new FrameLayout(context());
    frame.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT));
    frame.setBackgroundResource(R.drawable.bg_btn_header);
    org.thunderdog.challegram.widget.AvatarView avatar = new org.thunderdog.challegram.widget.AvatarView(context());
    avatar.setUser(tdlib.account());
    FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(Screen.dp(36f), Screen.dp(36f), Gravity.CENTER);
    frame.addView(avatar, ap);
    frame.setContentDescription(tdlib.account().getLongName());
    frame.setOnClickListener(v -> tgx101PickAccount());
    Views.setClickable(frame);
    header.addButton(menu, frame);
  }

  private void tgx101PickAccount () {
    java.util.List<org.thunderdog.challegram.telegram.TdlibAccount> accounts = new ArrayList<>(org.thunderdog.challegram.telegram.TdlibManager.instance().accountsQueue());
    if (accounts.size() < 2) return;
    int[] ids = new int[accounts.size()];
    String[] names = new String[accounts.size()];
    int[] icons = new int[accounts.size()];
    for (int i = 0; i < accounts.size(); i++) {
      ids[i] = i + 1;
      boolean current = accounts.get(i).id == tdlib.id();
      names[i] = current ? accounts.get(i).getLongName() + " ✓" : accounts.get(i).getLongName();
      icons[i] = R.drawable.baseline_account_circle_24;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("share: account menu opened (" + accounts.size() + ")");
    showOptions(Lang.getString(R.string.ShareAs), ids, names, null, icons, (itemView, id) -> {
      org.thunderdog.challegram.telegram.TdlibAccount picked = accounts.get(id - 1);
      if (picked.id == tdlib.id()) return true;
      final org.thunderdog.challegram.MainActivity activity = (org.thunderdog.challegram.MainActivity) context();
      if (popupLayout != null) popupLayout.hideWindow(true);
      UI.post(() -> activity.tgx101ShareAs(picked), 280);
      return true;
    });
  }

  private void tgx101UpdateSendEnabled () {
    if (sendButton == null) return;
    boolean ready = selectedChats.size() > 0;
    sendButton.getChildAt(0).setEnabled(ready);
    // (user's video 2026-10-20: the half-transparent «Send» showed the blurred chat through) — the button's own
    // not-ready look: solid, grey text, and it fills with color from the middle when a chat is picked
    sendButton.setShareText(Lang.getString(R.string.Send));
    sendButton.tgx101SetMuted(true);
    sendButton.setIsReady(ready, sendButton.isShown());
  }

  private void checkAbilityToSend () {
    tgx101UpdateOptionsRow();
    tgx101UpdateBubbles();
    final int selectedCount = selectedChats.size();
    final boolean isReady = selectedCount > 0;

    if (canShareLink) {
      sendButton.setIsReady(isReady, true);
    }
    if (tgx101KeepBottom()) {
      tgx101UpdateSendEnabled();
      tgx101UpdateBar(true);
      return;
    }
    setIsExpanded(isReady);
  }

  private float getKeyboardOffset () {
    return keyboardFrameLayout != null ? keyboardFrameLayout.getLayoutTranslationOffset() : 0f;
  }

  private void onKeyboardLayoutTranslation (float translationY) {
    checkCommentPosition();
  }

  // Emoji keyboard

  private boolean isKeyboardReallyVisible;

  private void setKeyboardVisible (boolean isVisible) {
    if (this.isKeyboardReallyVisible != isVisible) {
      if (tgx101BSearch) org.thunderdog.challegram.Tgx101Diag.mark("share row search: keyboard " + isVisible + ", top " + getTopEdge() + ", ensured " + topEnsured);
      this.isKeyboardReallyVisible = isVisible;
      if (isVisible) {
        // (vivo video 11:40 «окно не должно двигаться, зачем оно поднимается»): searching, the sheet is up and held already —
        // the keyboard coming back moved the chats up under the header
        if (!tgx101BSearch) ensureTopPosition();
      } else if (tgx101BSearch) {
        // (user's video 2026-12-17 «окно прыгает в поиске», choice «1+2»): searching, the sheet stays up whether the
        // keyboard is out or not; it goes back down on «Done»
      } else if (!sendOnKeyboardClose) { // (user video 2026-10-28 20:06): sending, the sheet goes down from where it is, not from the middle it was put back to in one frame
        restoreEnsuredTopPosition();
      }
      setSendButtonHidden(isVisible || tgx101Bubbles());
      if (!isVisible && sendOnKeyboardClose) {
        sendOnKeyboardClose = false;
        sendMessages(sendOnKeyboardCloseGoToChat, false, sendOnKeyboardCloseSendOptions);
      }
    }
  }

  private KeyboardFrameLayout keyboardFrameLayout;
  private EmojiLayout emojiLayout;
  private TextFormattingLayout textFormattingLayout;

  private boolean emojiShown, emojiState;

  private void processEmojiClick () {
    if (emojiShown) {
      closeEmojiKeyboard();
    } else {
      openEmojiKeyboard();
    }
  }

  private void checkKeyboardVisible () {
    setKeyboardVisible(!inSearchMode() && getLockFocusView() != null && (getKeyboardState() || emojiShown));
  }

  private void openEmojiKeyboard () {
    if (!emojiShown) {
      if (keyboardFrameLayout == null) {
        keyboardFrameLayout = new KeyboardFrameLayout(context());
        keyboardFrameLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        keyboardFrameLayout.setParentView(bottomWrap, contentView, wrapView);
        keyboardFrameLayout.setUpdateTranslationListener(this::onKeyboardLayoutTranslation);
        keyboardFrameLayout.setExtraBottomInset(extraBottomInset, extraBottomInsetWithoutIme);

        textFormattingLayout = keyboardFrameLayout.contentView.textFormattingLayout;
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
            return !hasSelectedSecretChats();
          }
        });

        emojiLayout = keyboardFrameLayout.contentView.emojiLayout;
        emojiLayout.initWithMediasEnabled(this, false, this, this, false);
        emojiLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        emojiLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        bottomWrap.addView(keyboardFrameLayout);
      }
      keyboardFrameLayout.setVisible(true);
      emojiState = getKeyboardState();

      setEmojiShown(true);
      if (emojiState) {
        emojiButton.setImageResource(R.drawable.baseline_keyboard_24);
        keyboardFrameLayout.hideKeyboard(inputView);
      } else {
        emojiButton.setImageResource(R.drawable.baseline_direction_arrow_down_24);
      }

      checkKeyboardVisible();
    }
  }

  private void forceCloseEmojiKeyboard () {
    if (emojiShown) {
      if (keyboardFrameLayout != null) {
        keyboardFrameLayout.setVisible(false);
      }
      setEmojiShown(false);
      emojiButton.setImageResource(getTargetIcon());

      checkKeyboardVisible();
    }
  }

  private void closeEmojiKeyboard () {
    closeEmojiKeyboard(false);
  }

  private void closeEmojiKeyboard (boolean byKeyboardOpen) {
    if (emojiShown) {
      if (keyboardFrameLayout != null) {
        keyboardFrameLayout.setVisible(false);
        if (emojiState && !byKeyboardOpen) {
          keyboardFrameLayout.showKeyboard(inputView);
        }
      }
      setEmojiShown(false);
      emojiButton.setImageResource(getTargetIcon());
      checkKeyboardVisible();
    }
  }

  @Override
  public void onEnterEmoji (String emoji) {
    inputView.onEmojiSelected(emoji);
  }

  @Override
  public void onEnterCustomEmoji (TGStickerObj sticker) {
    inputView.onCustomEmojiSelected(sticker);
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
  public boolean isEmojiInputEmpty () {
    return inputView.getText().length() == 0;
  }

  @Override
  public void onSearchRequested (EmojiLayout layout, boolean areStickers) {

  }

  // Settings

  private String getExportMimeType (TdApi.Message message) {
    if (message == null || message.sendingState != null) {
      return null;
    }
    TdApi.File file = getFile(message);
    if (file == null)
      return null;
    //noinspection SwitchIntDef
    switch (message.content.getConstructor()) {
      case TdApi.MessageText.CONSTRUCTOR: {
        return TD.getMimeType(((TdApi.MessageText) message.content).linkPreview);
      }
      case TdApi.MessagePhoto.CONSTRUCTOR: {
        TdApi.MessagePhoto media = (TdApi.MessagePhoto) message.content;
        if (media.isSecret)
          return null;
        return "image/jpeg";
      }
      case TdApi.MessageChatChangePhoto.CONSTRUCTOR:
        return "image/jpeg";
      case TdApi.MessageVideo.CONSTRUCTOR: {
        TdApi.MessageVideo media = (TdApi.MessageVideo) message.content;
        if (media.isSecret)
          return null;
        String mimeType = media.video.mimeType;
        if (StringUtils.isEmpty(mimeType) || !mimeType.startsWith("video/"))
          mimeType = "video/*";
        return mimeType;
      }
      case TdApi.MessageAudio.CONSTRUCTOR: {
        TdApi.MessageAudio media = (TdApi.MessageAudio) message.content;
        String mimeType = media.audio.mimeType;
        if (StringUtils.isEmpty(mimeType) || !mimeType.startsWith("audio/"))
          mimeType = "audio/*";
        return mimeType;
      }
      case TdApi.MessageAnimation.CONSTRUCTOR: {
        TdApi.MessageAnimation media = (TdApi.MessageAnimation) message.content;
        if (media.isSecret)
          return null;
        String mimeType = media.animation.mimeType;
        if (StringUtils.isEmpty(mimeType) || !(mimeType.startsWith("video/") || mimeType.equals("image/gif")))
          mimeType = "video/*";
        return mimeType;
      }
      case TdApi.MessageDocument.CONSTRUCTOR: {
        TdApi.MessageDocument media = (TdApi.MessageDocument) message.content;
        String mimeType = media.document.mimeType;
        if (StringUtils.isEmpty(mimeType)) {
          String extension = U.getExtension(media.document.fileName);
          mimeType = TGMimeType.mimeTypeForExtension(extension);
        }
        if (StringUtils.isEmpty(mimeType))
          return "application/octet-stream";
        return mimeType;
      }
    }
    return null;
  }

  private static final int EXPORT_NONE = 0;
  private static final int EXPORT_AVAILABLE = 1;
  private static final int EXPORT_DISABLED = 2;

  private static final boolean ALLOW_SHARED_PRIVATE = true;

  private boolean canExportContent () {
    return getExportContentState() != EXPORT_NONE;
  }

  private static boolean canExportStaticContent (TdApi.Message msg) {
    //noinspection SwitchIntDef
    switch (msg.content.getConstructor()) {
      case TdApi.MessageContact.CONSTRUCTOR:
        return true;
    }
    return false;
  }

  private void exportStaticContent (TdApi.Message msg) {
    //noinspection SwitchIntDef
    switch (msg.content.getConstructor()) {
      case TdApi.MessageContact.CONSTRUCTOR: {
        TdApi.Contact contact = ((TdApi.MessageContact) msg.content).contact;
        exportContact(contact.phoneNumber, contact.firstName, contact.lastName, contact.userId != 0 ? tdlib.cache().userUsernames(contact.userId) : null, contact.vcard);
        break;
      }
    }
  }

  private int getExportContentState () {
    Args args = getArgumentsStrict();
    if (!StringUtils.isEmpty(args.exportText))
      return EXPORT_AVAILABLE;
    switch (mode) {
      case MODE_MESSAGES: {
        if (args.messages.length == 0)
          return EXPORT_NONE;
        if (args.messages.length == 1 && canExportStaticContent(args.messages[0]))
          return EXPORT_AVAILABLE;
        String lastMimeType = null;
        long lastAuthorId = 0;
        List<TdApi.File> awaitingFiles = null;
        for (TdApi.Message message : args.messages) {
          String mimeType = getExportMimeType(message);
          if (StringUtils.isEmpty(mimeType))
            return EXPORT_NONE;
          if (lastMimeType == null)
            lastMimeType = mimeType;
          else if (!lastMimeType.equals(mimeType))
            return EXPORT_NONE;
          long authorId = Td.getMessageAuthorId(message);
          if (authorId == 0)
            return EXPORT_NONE;
          if (lastAuthorId == 0)
            lastAuthorId = authorId;
          else if (lastAuthorId != authorId && (!ALLOW_SHARED_PRIVATE && ChatId.isUserChat(message.chatId) && !tdlib.isSelfChat(message.chatId)))
            return EXPORT_NONE;
          TdApi.File file = getFile(message);
          if (file == null)
            return EXPORT_NONE;
          if (!TD.isFileLoadedAndExists(file)) {
            if (awaitingFiles == null)
              awaitingFiles = new ArrayList<>();
            awaitingFiles.add(file);
          }
        }
        this.awaitingFiles = awaitingFiles;
        if (awaitingFiles != null) {
          return EXPORT_DISABLED;
        }
        return EXPORT_AVAILABLE;
      }
      case MODE_TELEGRAM_FILES: {
        if (args.telegramFiles.length == 0)
          return EXPORT_NONE;
        String lastMimeType = null;
        for (MediaItem item : args.telegramFiles) {
          String mimeType = item.getShareMimeType();
          if (StringUtils.isEmpty(mimeType))
            return EXPORT_NONE;
          if (lastMimeType == null)
            lastMimeType = mimeType;
          else if (!lastMimeType.equals(mimeType))
            return EXPORT_NONE;
        }
        return EXPORT_AVAILABLE;
      }
      case MODE_CUSTOM_CONTENT: {
        return args.tgx101Song != null && TD.isFileLoadedAndExists(args.tgx101Song.audio) && !StringUtils.isEmpty(args.tgx101Song.mimeType) ? EXPORT_AVAILABLE : EXPORT_NONE;
      }
      case MODE_FILES:
      case MODE_CONTACT: {
        return EXPORT_AVAILABLE;
      }
    }
    return EXPORT_NONE;
  }

  // TGx101 (approved mockup «Пересылка: капсулы», user 2026-10-20): what hid behind the hold of «Send» → «More…» stands
  // over the field when forwarding — «No name» and «No captions» on the left, 🔕 and 🕓 on the right; the choice of
  // name / captions is remembered for the next time
  private @Nullable LinearLayout tgx101OptionsRow;
  private @Nullable TextView tgx101NoName, tgx101NoCaptions;
  private @Nullable ImageView tgx101Silent, tgx101Later;
  private @Nullable org.thunderdog.challegram.navigation.TooltipOverlayView.TooltipInfo tgx101SilentTip;
  private HapticMenuHelper tgx101LaterMenu;
  private boolean tgx101CanSilent;

  /** scheduling needs a chosen chat and none of them secret */
  private boolean tgx101CanLater () {
    if (selectedChats.size() == 0) return false;
    for (int i = 0; i < selectedChatIds.size(); i++) {
      if (ChatId.isSecret(selectedChatIds.get(i))) return false;
    }
    return true;
  }
  private boolean tgx101OptionsInit;
  private @Nullable View tgx101OptionsSpacer;
  private @Nullable TextView tgx101SilentChip, tgx101LaterChip;

  private void tgx101AddOptionsRow (Context context) {
    if (mode != MODE_MESSAGES && !tgx101Bubbles()) return;
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(12f), Screen.dp(8f), Screen.dp(12f), Screen.dp(2f));
    ViewSupport.setThemedBackground(row, ColorId.filling, this);
    row.setClickable(true); // (user 2026-10-20) a tap between the buttons closed the whole window
    row.setClipChildren(false); // the chips' corner tick reaches over their top edge (variant В)
    row.setClipToPadding(false);
    // (user 2026-12-18, mockup A «пузырь с меню»: two chips cut to «Без и…» and «Без п…» said nothing): one chip says how
    // the messages go — «As is», «No name», «No captions», «No name and captions» — and a tap opens both choices with ticks
    tgx101NoName = tgx101Chip(context, R.string.Tgx101ForwardNoName, v -> {
      if (!tgx101CanDropCaptions && !tgx101CanEdit) {
        needHideAuthor = !needHideAuthor; // one choice only: no menu for it
        Settings.instance().pmc().putBoolean("tgx101_fwd_no_name", needHideAuthor);
        tgx101UpdateOptionsRow();
        return;
      }
      tgx101OpenForwardMenu(v);
    });
    tgx101NoName.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> { if (r - l != or - ol) v.post(this::tgx101FitForwardChip); });
    // (sharing from another app): no messages, no «how they go» chip — the bell, the calendar and the lens keep to the right
    tgx101OptionsSpacer = new View(context);
    row.addView(tgx101OptionsSpacer, new LinearLayout.LayoutParams(0, Screen.dp(32f), 1f));
    row.addView(tgx101NoName);
    tgx101NoCaptions = tgx101Chip(context, R.string.Tgx101ForwardNoCaptions, v -> {
      needRemoveCaptions = !needRemoveCaptions;
      Settings.instance().pmc().putBoolean("tgx101_fwd_no_captions", needRemoveCaptions);
      tgx101UpdateOptionsRow();
    });
    // (user 2026-10-20 «лишнее пространство между иконками и кнопками»): the two options share the row's width, no gap
    // in the middle
    tgx101NoName.setLayoutParams(new LinearLayout.LayoutParams(0, Screen.dp(32f), 1f));
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, Screen.dp(32f), 1f);
    cp.leftMargin = Screen.dp(8f);
    row.addView(tgx101NoCaptions, cp);
    tgx101Silent = tgx101Round(context, R.drawable.baseline_notifications_off_24, v -> {
      if (!tgx101CanSilent) return;
      forceSendWithoutSound = !forceSendWithoutSound;
      tgx101UpdateOptionsRow();
      // (user 2026-12-17 «при нажатии на колокольчик — короткое текстовое уведомление (Без звука); переключаешь назад —
      // текста нет»)
      if (tgx101SilentTip != null) { tgx101SilentTip.hide(true); tgx101SilentTip = null; }
      if (forceSendWithoutSound) {
        tgx101SilentTip = context().tooltipManager().builder(v).show(tdlib, Lang.getString(R.string.Tgx101NotifSilent)).hideDelayed(1500, java.util.concurrent.TimeUnit.MILLISECONDS);
      }
    });
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f));
    sp.leftMargin = Screen.dp(8f);
    row.addView(tgx101Silent, sp);
    tgx101Later = tgx101Round(context, R.drawable.baseline_date_range_24, v -> {
      if (!tgx101CanLater()) return;
      // (user's video 2026-10-20): a small menu over the button, as the hold of «Send» — the big options sheet blurred
      // the whole window and came up over «Send»
      tgx101LaterMenu.openMenu(v);
    });
    tgx101LaterMenu = new HapticMenuHelper(v -> {
      if (!tgx101CanLater()) return null;
      long chatId = selectedChats.size() == 1 ? selectedChats.valueAt(0).getChatId() : 0;
      boolean self = chatId != 0 && tdlib.isSelfChat(chatId);
      List<HapticMenuHelper.MenuItem> items = new ArrayList<>(6);
      long userId = chatId != 0 && ChatId.isUserChat(chatId) && !self && !tdlib.isBotChat(chatId) ? tdlib.chatUserId(chatId) : 0;
      if (userId != 0) {
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendOnceOnline, Lang.getString(R.string.SendOnceOnline), R.drawable.baseline_visibility_24).bindToLastSeenAvailability(tdlib, userId));
      }
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendScheduled30Min, Lang.plural(self ? R.string.RemindInXMinutes : R.string.SendInXMinutes, 30), R.drawable.dotvhs_baseline_time_30m_24));
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendScheduled2Hr, Lang.plural(self ? R.string.RemindInXHours : R.string.SendInXHours, 2), R.drawable.dotvhs_baseline_time_2h_24));
      // (user 2026-12-01 20:10 «в данном случае тоже вместо через 8 часов поставь завтра в 8:30 утра»): as the chat's send menu
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendScheduled8Hr, Lang.getString(self ? R.string.Tgx101RemindTomorrowMorning : R.string.Tgx101SendTomorrowMorning), R.drawable.baseline_brightness_5_24));
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendScheduledCustom, Lang.getString(self ? R.string.RemindAtCustomTime : R.string.SendAtCustomTime), R.drawable.baseline_date_range_24));
      return items;
    }, (view, parentView, item) -> {
      if (!tgx101CanLater()) return false;
      TdApi.MessageSendOptions defaults = getArgumentsStrict().defaultSendOptions;
      final int id = view.getId();
      long seconds = 0;
      if (id == R.id.btn_sendOnceOnline) {
        performSend(false, Td.newSendOptions(defaults, new TdApi.MessageSchedulingStateSendWhenOnline()), false);
      } else if (id == R.id.btn_sendScheduled30Min) {
        seconds = java.util.concurrent.TimeUnit.MINUTES.toSeconds(30);
      } else if (id == R.id.btn_sendScheduled2Hr) {
        seconds = java.util.concurrent.TimeUnit.HOURS.toSeconds(2);
      } else if (id == R.id.btn_sendScheduled8Hr) {
        seconds = tdlib.ui().tgx101SecondsUntil(8 * 60 + 30, true); // tomorrow at 8:30
      } else if (id == R.id.btn_sendScheduledCustom) {
        long chatId = selectedChats.size() == 1 ? selectedChats.valueAt(0).getChatId() : 0;
        boolean self = chatId != 0 && tdlib.isSelfChat(chatId);
        showDateTimePicker(self ? Lang.getString(R.string.SendReminder) : Lang.tgx101SendLater(),
          self ? R.string.RemindTodayAt : R.string.SendTodayAt, self ? R.string.RemindTomorrowAt : R.string.SendTomorrowAt, self ? R.string.RemindDateAt : R.string.SendDateAt,
          millis -> performSend(false, Td.newSendOptions(defaults, new TdApi.MessageSchedulingStateSendAtDate((int) java.util.concurrent.TimeUnit.MILLISECONDS.toSeconds(millis), 0)), false), null);
      }
      if (seconds > 0) {
        int sendDate = (int) (tdlib.currentTime(java.util.concurrent.TimeUnit.SECONDS) + seconds);
        performSend(false, Td.newSendOptions(defaults, new TdApi.MessageSchedulingStateSendAtDate(sendDate, 0)), false);
      }
      return true;
    }, getThemeListeners(), null);
    LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f));
    rp.leftMargin = Screen.dp(8f);
    row.addView(tgx101Later, rp);
    if (tgx101Bubbles()) {
      // (user's video 2026-12-16 «кнопки над полем не отцентрованы»): the row stands on the bubbles' columns — the
      // chip starts where the capsule starts and ends where it ends beside «to the chat», the bell is over «to the
      // chat», the calendar over «Send»; the same whether one chat or several are ticked
      // (user 2026-12-20, mockup «Отправить на 4 клетки»): the row ends where the comment's capsule ends — «Send» stands
      // on their right, as tall as the both of them
      final int size = Screen.dp(36f);
      row.setPadding(Screen.dp(8f), Screen.dp(6f), Screen.dp(TGX101_BIG_SEND_ROOM), 0);
      for (View v : new View[] {tgx101NoName, tgx101NoCaptions}) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        lp.height = size;
        v.setMinimumHeight(size);
      }
      // (user 2026-12-20, mockup «вариант А»): «Send» is narrower now — the bell and the calendar take its room, wider
      // buttons with bigger icons (26 dp)
      for (ImageView v : new ImageView[] {tgx101Silent, tgx101Later}) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        lp.width = Screen.dp(48f);
        lp.height = size;
        lp.leftMargin = Screen.dp(8f);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setPadding(Screen.dp(11f), Screen.dp(5f), Screen.dp(11f), Screen.dp(5f));
      }
    }
    if (mode != MODE_MESSAGES) {
      // (user 2026-12-18 «внизу куча пустого места — вместо иконок без звука и календаря делай пузыри со словами»):
      // sharing from another app there is no «how the messages go» chip — «Silent» and «Schedule» take the row with words
      tgx101SilentChip = tgx101Chip(context, R.string.Tgx101NotifSilent, v -> {
        if (!tgx101CanSilent) return;
        forceSendWithoutSound = !forceSendWithoutSound;
        tgx101UpdateOptionsRow();
      });
      tgx101LaterChip = tgx101Chip(context, R.string.Tgx101ShareScheduleChip, v -> { if (tgx101CanLater()) tgx101LaterMenu.openMenu(v); });
      int at = row.indexOfChild(tgx101OptionsSpacer);
      row.removeView(tgx101OptionsSpacer);
      tgx101OptionsSpacer = null;
      int h = tgx101Bubbles() ? Screen.dp(36f) : Screen.dp(32f);
      tgx101SilentChip.setMinHeight(h);
      tgx101LaterChip.setMinHeight(h);
      row.addView(tgx101SilentChip, at, new LinearLayout.LayoutParams(0, h, 1f));
      LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, h, 1f);
      lp2.leftMargin = Screen.dp(8f);
      row.addView(tgx101LaterChip, at + 1, lp2);
      tgx101Silent.setVisibility(View.GONE);
      tgx101Later.setVisibility(View.GONE);
    }
    tgx101OptionsRow = row;
    // (user 2026-10-20, mockup «Пересылка: кнопка Отправить», variant 1): the options go over the comment field — the field
    // stands between them and «Send», which was easy to hit by mistake right under the options
    bottomWrap.addView(row, Math.max(0, bottomWrap.indexOfChild(inputView)), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    tgx101AddBottomSearch(context, row);
    tgx101UpdateOptionsRow();
  }


  // ---- TGx101 (user 2026-12-17, mockups «Поиск внизу» 1–3, «без пузырей», «делай»): the search is in the bottom row —
  // «Find» beside a shorter «No name»; searching, the row turns into the field with «Done» on its right, right over the
  // keyboard; what is found grows from the bottom up over it: your own chats on a band (the ticked ones first, always),
  // the global search over them, the rest of the grid pale behind. The keyboard leaves only with «Done» or back

  private boolean tgx101BSearch;
  private final int[] tgx101BWasVisible = new int[4];
  private @Nullable LinearLayout tgx101BRow, tgx101BPanel;
  private @Nullable android.widget.EditText tgx101BEdit;
  private android.graphics.drawable.GradientDrawable tgx101BPillBg;
  private final List<org.thunderdog.challegram.widget.VerticalChatView> tgx101BCells = new ArrayList<>();
  private List<TGFoundChat> tgx101BMine = new ArrayList<>(), tgx101BGlobal = new ArrayList<>();
  private String tgx101BQuery = "";
  private int tgx101BToken;

  private void tgx101AddBottomSearch (Context context, LinearLayout options) {
    if (!tgx101Bubbles()) return;
    // (user 2026-12-17 «кнопка поиска по размеру как две нижние кнопки, без слов, только большая лупа», «пилюлей на
    // область из двух кнопок»): a pill with a big lens right over «to the chat» and «Send»; the bell and the calendar
    // stand beside «No name»
    ImageView find = new ImageView(context) {
      @Override
      protected void onDraw (android.graphics.Canvas c) {
        if (tgx101BPillBg != null) {
          tgx101BPillBg.setBounds(0, 0, getWidth(), getHeight());
          c.save();
          c.translate(-getTranslationX(), 0); // the colour stays put; only the lens rides
          tgx101BPillBg.draw(c);
          c.restore();
        }
        super.onDraw(c);
      }
    };
    find.setImageResource(R.drawable.baseline_search_24);
    find.setScaleType(ImageView.ScaleType.CENTER);
    // (user 2026-12-17 «новый корпоративный цвет… пилюлю фиолетовой: фон светлый, лупа тёмная»): violet, the blue being
    // «Send»'s and the links'
    final boolean dark = Theme.isDark();
    find.setColorFilter(dark ? 0xffCECBF6 : 0xff3C3489);
    find.setContentDescription(Lang.getString(R.string.Tgx101ShareFind));
    find.setOnClickListener(tgx101Tick(v -> { if (tgx101BSearch) tgx101CloseRowSearch(); else tgx101OpenRowSearch(); }));
    Views.setClickable(find);
    LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(Screen.dp(83.5f), Screen.dp(36f));
    fp.leftMargin = Screen.dp(8f);
    for (View v : new View[] {tgx101Silent, tgx101Later}) {
      if (v != null && v.getLayoutParams() instanceof LinearLayout.LayoutParams) ((LinearLayout.LayoutParams) v.getLayoutParams()).leftMargin = Screen.dp(8f);
    }
    // (user 2026-12-20): the lens went back to the header — the pill is not added; its search stays unused
    // the pill's colour is a separate layer: it stretches to the field, the lens stays its size
    // (user 2026-12-18 «не заливать — контурной, как "Без имени"»): an outline in the search's violet, no fill
    tgx101BPillBg = tgx101Pill(0);
    tgx101BPillBg.setStroke(Math.max(1, Screen.dp(1.5f)), tgx101SearchStroke());
    // (user 2026-12-17 «первый экран поделиться тоже под новый дизайн — при поиске окно просто раскрывается»): the sheet is a
    // card from the start; the search only raises it
    tgx101CardStatic = true;
    tgx101Card = 1f;
    if (wrapView != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      wrapView.setOutlineProvider(new Tgx101CardOutline());
      wrapView.setClipToOutline(true);
      tgx101ApplyCardPadding();
    }

    // the search row: the field and «Done»
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(8f), Screen.dp(6f), Screen.dp(4f), Screen.dp(6f));
    ViewSupport.setThemedBackground(row, ColorId.filling, this);
    row.setClickable(true);
    LinearLayout pill = new LinearLayout(context);
    pill.setOrientation(LinearLayout.HORIZONTAL);
    pill.setGravity(Gravity.CENTER_VERTICAL);
    pill.setPadding(Screen.dp(10f), 0, Screen.dp(4f), 0);
    android.graphics.drawable.GradientDrawable pillBg = new android.graphics.drawable.GradientDrawable();
    pillBg.setCornerRadius(Screen.dp(18f));
    // (user 2026-12-17 «поле поиска не нужно фиолетовым, только лупу внутри»): the field is grey as the comment's, the lens violet
    pillBg.setColor(tgx101FieldGrey());
    pill.setBackground(pillBg);
    ImageView icon = new ImageView(context);
    icon.setImageResource(R.drawable.baseline_search_24);
    icon.setColorFilter(Theme.isDark() ? 0xffCECBF6 : 0xff3C3489);
    pill.addView(icon, new LinearLayout.LayoutParams(Screen.dp(20f), Screen.dp(20f)));
    // (user's vivo video 2026-12-20 «назад — свернуть клавиатуру, второй раз возвращает, отлично»): back hides the keyboard
    // first, as in the comment field; the next back closes the search
    android.widget.EditText edit = new org.thunderdog.challegram.widget.Tgx101Field(context);
    edit.setBackground(null);
    edit.setSingleLine(true);
    edit.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    edit.setTextColor(Theme.textAccentColor());
    edit.setHintTextColor(Theme.textDecentColor());
    edit.setHint(Lang.getString(R.string.Tgx101ShareFindHint));
    edit.setPadding(Screen.dp(8f), 0, Screen.dp(4f), 0);
    edit.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    pill.addView(edit, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    ImageView clear = new ImageView(context);
    clear.setImageResource(R.drawable.baseline_close_24);
    clear.setColorFilter(Theme.textDecentColor());
    clear.setScaleType(ImageView.ScaleType.CENTER);
    clear.setVisibility(View.INVISIBLE);
    clear.setOnClickListener(v -> edit.setText(""));
    Views.setClickable(clear);
    pill.addView(clear, new LinearLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f)));
    row.addView(pill, new LinearLayout.LayoutParams(0, Screen.dp(38f), 1f));
    TextView done = new TextView(context);
    done.setText(Lang.getString(R.string.Tgx101ShareSearchDone));
    done.setTextColor(Theme.getColor(ColorId.textLink));
    done.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    done.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    done.setGravity(Gravity.CENTER);
    done.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
    done.setOnClickListener(v -> tgx101CloseRowSearch());
    Views.setClickable(done);
    row.addView(done, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(38f)));
    row.setVisibility(View.GONE);
    edit.addTextChangedListener(new android.text.TextWatcher() {
      @Override public void beforeTextChanged (CharSequence s, int start, int count, int after) { }
      @Override public void onTextChanged (CharSequence s, int start, int before, int count) { }
      @Override
      public void afterTextChanged (android.text.Editable s) {
        clear.setVisibility(s.length() > 0 ? View.VISIBLE : View.INVISIBLE);
        tgx101BSearchFor(s.toString());
      }
    });
    // (vivo 18:21: the sheet rose, then fell back once the rows swapped and the bottom changed height) — the field lies over
    // the comment row in the same column: its height is taken back by its own negative margin, the bottom never changes
    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(50f));
    rlp.topMargin = -Screen.dp(50f);
    int at = bottomWrap.indexOfChild(inputView);
    bottomWrap.addView(row, at >= 0 ? at + 1 : bottomWrap.getChildCount(), rlp);
    tgx101BRow = row;
    // (user 2026-12-18 «нижнее поле ввода остаётся тем же самым, но там вводишь уже не комментарий, а поиск»): the
    // comment field itself takes the search; the row above it and the buttons stay as they are
    tgx101BEdit = inputView;
    inputView.addTextChangedListener(new android.text.TextWatcher() {
      @Override public void beforeTextChanged (CharSequence s, int start, int count, int after) { }
      @Override public void onTextChanged (CharSequence s, int start, int before, int count) { }
      @Override
      public void afterTextChanged (android.text.Editable s) {
        if (tgx101BSearch && !tgx101BSwapping) tgx101BSearchFor(s.toString());
      }
    });

    // what is found, over the row
    LinearLayout panel = new LinearLayout(context);
    panel.setOrientation(LinearLayout.VERTICAL);
    panel.setGravity(Gravity.BOTTOM);
    ViewSupport.setThemedBackground(panel, ColorId.filling, this);
    panel.setClickable(true);
    panel.setVisibility(View.GONE);
    // (check 2026-12-17: in the bottom row's column it took its height from the grid, and the grid slid down) — it lies
    // over the grid, standing on the row
    RelativeLayout.LayoutParams pp = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    pp.addRule(RelativeLayout.ABOVE, R.id.share_bottom);
    contentView.addView(panel, pp);
    tgx101BPanel = panel;
  }

  // (vivo 18:26 trap: a layout pass in the middle of the rise put the list back to its start, the sheet fell) — while the
  // row search is open the first row is held where it should be: every layout puts it back there
  private int tgx101BHold = Integer.MIN_VALUE, tgx101BHoldStart = Integer.MIN_VALUE, tgx101BHoldRaised = Integer.MIN_VALUE;
  private boolean tgx101BLowered; // searching, the sheet thrown down to where it was (the next pull down is «Done»)

  private static int tgx101FieldGrey () {
    return me.vkryl.core.ColorUtils.alphaColor(.08f, Theme.textAccentColor());
  }

  // (user 2026-12-18 «если не можешь победить сдвиг вверх — сразу на весь экран, без места сверху»): no strip over the card
  private static final float TGX101_CARD_GAP = 0f, TGX101_CARD_INSET = 8f, TGX101_CARD_RADIUS = 20f, TGX101_CARD_BOTTOM = 6f;
  private float tgx101Card;
  private boolean tgx101CardStatic;
  private View tgx101CardFill;
  private android.animation.ValueAnimator tgx101CardAnimator;

  /** the sheet as a card: inset from the sides, rounded on every corner — grows in with the rise, out with the fall */
  private void tgx101AnimateCard (boolean on) {
    if (tgx101List != null) return; // the list is the whole window, never a card
    if (tgx101CardStatic) {
      if (wrapView != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) wrapView.invalidateOutline();
      return;
    }
    if (wrapView == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return;
    if (wrapView.getOutlineProvider() == null || !(wrapView.getOutlineProvider() instanceof Tgx101CardOutline)) {
      wrapView.setOutlineProvider(new Tgx101CardOutline());
    }
    if (tgx101CardAnimator != null) tgx101CardAnimator.cancel();
    tgx101CardAnimator = android.animation.ValueAnimator.ofFloat(tgx101Card, on ? 1f : 0f);
    tgx101CardAnimator.setDuration(300L);
    tgx101CardAnimator.setInterpolator(TGX101_KEYBOARD_CURVE);
    tgx101CardAnimator.addUpdateListener(a -> {
      tgx101Card = (float) a.getAnimatedValue();
      wrapView.setClipToOutline(tgx101Card > 0f);
      wrapView.invalidateOutline();
    });
    tgx101CardAnimator.start();
  }

  private static final float TGX101_SWIPE_HIDES_KEYBOARD = 24f; // (user 2026-12-18 «клавиатура прячется не с первого раза»): was 60

  private int tgx101CardBottomGap () {
    int nav = extraBottomInsetWithoutIme > Screen.dp(32f) ? extraBottomInsetWithoutIme : 0; // three buttons, not the gesture line
    return Math.round((Screen.dp(TGX101_CARD_BOTTOM) + nav) * tgx101Card);
  }

  private void tgx101ApplyCardPadding () {
    if (wrapView == null || tgx101List != null) return;
    int side = Math.round(Screen.dp(TGX101_CARD_INSET) * tgx101Card);
    wrapView.setPadding(side, 0, side, Math.round(Screen.dp(TGX101_CARD_BOTTOM) * tgx101Card));
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) wrapView.invalidateOutline();
  }

  private final class Tgx101CardOutline extends android.view.ViewOutlineProvider {
    @Override
    public void getOutline (View view, android.graphics.Outline outline) {
      int inset = Math.round(Screen.dp(TGX101_CARD_INSET) * tgx101Card);
      int top = headerView != null ? Math.round(headerView.getTranslationY()) : 0;
      // (vivo 19:02 screenshot: the card cut the send button and the comment row) — the content is laid inside the card by
      // the wrap's padding, the outline only rounds it; with three buttons at the bottom it ends above them
      outline.setRoundRect(inset, top, view.getWidth() - inset, view.getHeight() - tgx101CardBottomGap(), Screen.dp(TGX101_CARD_RADIUS));
    }
  }

  private void tgx101BApplyHold () {
    if (!tgx101BSearch || tgx101BHold == Integer.MIN_VALUE || recyclerView == null || recyclerView.getLayoutManager() == null) return;
    View first = recyclerView.getLayoutManager().findViewByPosition(0);
    if (first == null) return; // scrolled past it: the user's own scroll
    int delta = first.getTop() - tgx101BHold;
    if (Math.abs(delta) > 1) {
      tgx101BApplying = true;
      try {
        recyclerView.scrollBy(0, delta);
      } finally {
        tgx101BApplying = false;
      }
    }
  }

  private final java.util.Set<Long> tgx101CheckedAtOpen = new java.util.HashSet<>();

  private @Nullable CharSequence tgx101SavedComment, tgx101SavedHint;
  private boolean tgx101BSwapping;
  private float tgx101SearchIcon;
  private @Nullable View tgx101DoneButton;
  private @Nullable android.animation.ValueAnimator tgx101SearchIconAnimator;

  /** the bubble right of the field: the nib (0) or «Done» with a tick (1) */
  private void tgx101AnimateSearchIcon (boolean search) {
    if (tgx101SearchIconAnimator != null) tgx101SearchIconAnimator.cancel();
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(tgx101SearchIcon, search ? 1f : 0f);
    a.setDuration(search ? 200L : 380L);
    a.setInterpolator(search ? AnimatorUtils.DECELERATE_INTERPOLATOR : new android.view.animation.OvershootInterpolator(1.6f));
    a.addUpdateListener(v -> {
      tgx101SearchIcon = Math.max(-.25f, Math.min(1f, (float) v.getAnimatedValue()));
      float raw = tgx101SearchIcon, f = Math.max(0f, raw);
      if (okButton != null) {
        okButton.setAlpha(1f - f);
        okButton.setScaleX(1f - .4f * raw);
        okButton.setScaleY(1f - .4f * raw);
        okButton.setVisibility(f >= 1f ? View.INVISIBLE : View.VISIBLE);
      }
      if (tgx101DoneButton != null) {
        tgx101DoneButton.setAlpha(f);
        tgx101DoneButton.setScaleX(.85f + .15f * f);
        tgx101DoneButton.setScaleY(.85f + .15f * f);
        tgx101DoneButton.setVisibility(f > 0f ? View.VISIBLE : View.INVISIBLE);
      }
      inputView.invalidate(); // the capsule makes room for «Done»
    });
    tgx101SearchIconAnimator = a;
    a.start();
  }

  private void tgx101OpenRowSearch () {
    if (tgx101BSearch || tgx101BRow == null || tgx101BEdit == null) return;
    if (tgx101ReorderMode) tgx101SetReorderMode(false);
    if (tgx101ForwardMenu != null) tgx101ForwardMenu.dismiss();
    tgx101BSearch = true;
    org.thunderdog.challegram.Tgx101Diag.mark("share: bottom search opened");
    tgx101BUserScrolled = false;
    tgx101ResetPull(false);
    tgx101DumpCells("search opening");
    tgx101DumpCellsSoon("a second after the search opened");
    tgx101SearchPicked.clear();
    tgx101BLowered = false;
    tgx101BHoldRaised = Integer.MIN_VALUE;
    tgx101CheckedAtOpen.clear();
    for (int i = 0; i < selectedChatIds.size(); i++) tgx101CheckedAtOpen.add(selectedChatIds.get(i));
    // (user 2026-12-17 «перестала работать кнопка отправить»: closing put the hidden old «Send» back over the real one)
    // — each comes back as it was
    final View[] hide = {emojiButton, okButton, sendButton, tgx101InChatButton};
    for (int k = 0; k < hide.length; k++) tgx101BWasVisible[k] = hide[k] != null ? hide[k].getVisibility() : View.GONE;
    // (user 2026-12-18): nothing moves but the sheet going up with the keyboard — the comment field takes the search
    // (its words kept aside till the search ends), the smile turns into the lens, the bubble into «Done»
    tgx101SlideOptionsRow(false);
    tgx101SavedComment = new android.text.SpannableStringBuilder(inputView.getText());
    tgx101SavedHint = inputView.getHint();
    inputView.setHint(Lang.getString(R.string.Tgx101ShareFindChatsHint));
    tgx101SetFieldRoom(1f);
    if (tgx101InChatButton != null) tgx101SetInChatFactor(tgx101InChatFactor); // hidden while searching
    if (tgx101SavedComment.toString().trim().length() > 0) {
      // (the simple scheme «комментарий не пропадает молча»): the words go aside, and it is said so
      context().tooltipManager().builder(inputView).show(tdlib, Lang.getString(R.string.Tgx101ShareCommentKept)).hideDelayed(2000, java.util.concurrent.TimeUnit.MILLISECONDS);
    }
    if (emojiButton != null) {
      emojiButton.setImageResource(R.drawable.baseline_search_24);
      emojiButton.setColorFilter(Theme.isDark() ? 0xffCECBF6 : 0xff3C3489);
    }
    tgx101AnimateSearchIcon(true);
    // room to scroll past the last row, so the grid is never pushed down when the keyboard goes or the row changes
    // (the same room the header search lends, kept through the keyboard's insets)
    tgx101SearchExtraPadding = Screen.currentHeight();
    recyclerView.setPadding(0, 0, 0, tgx101InsetBottom + tgx101SearchExtraPadding);
    // (vivo 20:39: the sheet stayed down) — the first row's place is taken before the field is cleared: clearing it shows the
    // whole grid again, and while that is laid out the row is not found, the hold was never set, nothing held the rise
    View tgx101First = recyclerView.getLayoutManager() != null ? recyclerView.getLayoutManager().findViewByPosition(0) : null;
    final int tgx101FirstTop = tgx101First != null ? tgx101First.getTop() : Integer.MIN_VALUE;
    if (tgx101FirstTop == Integer.MIN_VALUE) org.thunderdog.challegram.Tgx101Diag.mark("share row search: the first row is not laid out at the opening");
    tgx101BSwapping = true;
    tgx101BEdit.setText("");
    tgx101BSwapping = false;
    // (vivo 18:15: the sheet stayed mid-screen — its own scroll was refused while the list was locked) — up once,
    // together with the keyboard, frame by frame, as the header's search rises; back down on «Done»
    // (user 2026-12-17, mockup «карточка как на iPhone»: «окно до верха, но не до конца, отдельным окошком, по краям загни»)
    // — it stops a strip short of the top
    final int top = getTopEdge() - Screen.dp(TGX101_CARD_GAP);
    tgx101HalfTop = getTopEdge();
    tgx101AnimateCard(true);
    if (tgx101CardFill != null) {
      tgx101CardFill.setTranslationY(headerView.getTranslationY());
      tgx101CardFill.setVisibility(View.VISIBLE);
    }
    // (user 2026-12-17 «что за поле над полем ввода? убирай, оно же неюзабельно»): the hidden rows' room is clear — the
    // grid runs on under it to the search field; the sheet's colour only under the field, a short fade above it
    // (user 2026-12-18 «на эмуляторе в поиске ничего не видно — не у всех большие телефоны»; emulator Android 8.1): before
    // Android 11 the window itself is pushed up by the keyboard (adjustPan) so the field shows over it — the sheet's own
    // rise on top of that took the first row up past the screen's top: the found chats were laid out, out of sight.
    // There the push is the rise; the first row is held where it stands
    final boolean pushedByWindow = Build.VERSION.SDK_INT < Build.VERSION_CODES.R;
    if (pushedByWindow) org.thunderdog.challegram.Tgx101Diag.mark("share row search: the window rises by itself here (Android " + Build.VERSION.SDK_INT + "), no own rise");
    if (top > 0 && !pushedByWindow) {
      topEnsured = true;
      topEnsuredBy = top;
      tgx101BHoldStart = tgx101FirstTop;
      tgx101BHold = tgx101BHoldStart;
      org.thunderdog.challegram.Tgx101Diag.mark("share row search: rise " + top + "px with the keyboard");
      if (!tgx101RiseWithOwnKeyboard(top, tgx101BEdit)) {
        // (emulator Android 8.1, 19:11: no driven keyboard there — the old smooth scroll fought the hold, the sheet stayed
        // down and the found chats were scrolled away) — the held place itself glides up, on the keyboard's curve
        if (tgx101BHoldStart != Integer.MIN_VALUE) {
          android.animation.ValueAnimator rise = android.animation.ValueAnimator.ofFloat(0f, 1f);
          rise.setDuration(300L);
          rise.setInterpolator(TGX101_KEYBOARD_CURVE);
          rise.addUpdateListener(a -> {
            if (!tgx101BSearch) { a.cancel(); return; }
            tgx101BHold = tgx101BHoldStart - Math.round(top * (float) a.getAnimatedValue());
            tgx101BApplyHold();
          });
          rise.start();
        } else {
          smoothScrollBy(top);
        }
        tgx101BEdit.requestFocus();
        Keyboard.show(tgx101BEdit);
      }
    } else {
      // (emulator 19:25: the keyboard was already up for the comment, the sheet already at the top — the field swap laid
      // the list out again and the sheet slid down behind the field) — it is held where it stands
      tgx101BHoldStart = tgx101BHold = tgx101FirstTop;
      tgx101BEdit.requestFocus();
      Keyboard.show(tgx101BEdit);
    }
  }

  /** (user 2026-12-18 «пусть верхняя полоса прячется полностью и аккуратно выезжает»): searching, the row of options goes
   *  down behind the field and fades, then leaves its room to the grid; on «Done» it comes back up */
  private void tgx101SlideOptionsRow (boolean show) {
    final View row = tgx101OptionsRow;
    if (row == null) return;
    row.animate().cancel();
    if (show) {
      boolean wasGone = row.getVisibility() != View.VISIBLE;
      row.setVisibility(View.VISIBLE);
      if (wasGone) {
        row.setAlpha(0f);
        row.setTranslationY(Screen.dp(24f));
      }
      row.animate().alpha(1f).translationY(0f).setDuration(240L).setStartDelay(80L).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).withEndAction(null).start();
    } else {
      row.animate().alpha(0f).translationY(Screen.dp(24f)).setDuration(160L).setStartDelay(0L).setInterpolator(AnimatorUtils.ACCELERATE_INTERPOLATOR).withEndAction(() -> {
        if (tgx101BSearch) row.setVisibility(View.GONE);
      }).start();
    }
  }

  private static final android.graphics.Paint TGX101_STROKE = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  static { TGX101_STROKE.setStyle(android.graphics.Paint.Style.STROKE); }

  private static android.graphics.Paint tgx101StrokePaint (int color) {
    TGX101_STROKE.setColor(color);
    return TGX101_STROKE;
  }

  /** the search's outline: the lens pill, «Done», the field (paler) */
  private static int tgx101SearchStroke () {
    return Theme.isDark() ? 0xff8F87E6 : 0xff6A61C9;
  }

  private void tgx101CloseRowSearch () {
    if (!tgx101BSearch) return;
    // (vivo video 2026-12-18 «нажимаю Готово — оно спускается, а должно остаться»): the sheet stays — for a while after
    // «Done» nothing but the finger takes it down; what tries is written to the journal
    tgx101KeepUntil = android.os.SystemClock.uptimeMillis() + 900L;
    tgx101KeepLogged = false;
    recyclerView.postDelayed(this::tgx101TrimRoom, 960L);
    View keepFirst = recyclerView.getLayoutManager() != null ? recyclerView.getLayoutManager().findViewByPosition(0) : null;
    tgx101KeepTop = keepFirst != null ? keepFirst.getTop() : Integer.MIN_VALUE;
    // (vivo video 2026-12-18 21:20 «почему окно раскрылось?»): the card pulled down to the half place in the search went back
    // up to the top on «Done». Where the finger left it, it stays: the half place is the sheet's own outside the search too
    int half = tgx101HalfPull();
    if (tgx101BPull > 0 && half > 0 && tgx101BPull >= half - Screen.dp(24f)) {
      if (tgx101PullAnimator != null) { tgx101PullAnimator.cancel(); tgx101PullAnimator = null; }
      // (vivo video 2026-12-18 22:03 «в конце видно как завис список»): held by the card's shift over a list scrolled up by
      // the search, the sheet went twice as low when the room under the grid was taken (scroll 1112 → 0, shift 1112 kept):
      // the shift becomes the list's own place — scrolled back by it, the sheet stands at its half as it opened
      int scrolled = recyclerView.computeVerticalScrollOffset();
      int back = Math.max(0, Math.min(half, scrolled));
      tgx101BApplying = true;
      try {
        tgx101SetPull(half - back);
        if (back > 0) recyclerView.scrollBy(0, -back);
      } finally {
        tgx101BApplying = false;
      }
      checkHeaderPosition();
      View nowFirst = recyclerView.getLayoutManager() != null ? recyclerView.getLayoutManager().findViewByPosition(0) : null;
      tgx101KeepTop = nowFirst != null ? nowFirst.getTop() : Integer.MIN_VALUE;
      org.thunderdog.challegram.Tgx101Diag.mark("share: «Done» with the card at the half place — it stays there (" + half + "px: list back by " + back + ", shift left " + tgx101BPull + ")");
    } else {
      tgx101ResetPull(true);
    }
    tgx101BHold = tgx101BHoldStart = tgx101BHoldRaised = Integer.MIN_VALUE;
    tgx101BLowered = false;
    tgx101AnimateCard(false);
    if (tgx101CardFill != null) recyclerView.postDelayed(() -> { if (!tgx101BSearch) tgx101CardFill.setVisibility(View.GONE); }, 320L);
    tgx101BSearch = false;
    tgx101BToken++;
    tgx101GridSearchToken++; // a match still on the worker is dropped
    tgx101SkelGone();
    // (vivo 20:59, user «выбраны 3 профиля, но вначале их нет»): three ticked in the search, «0 picked» at the close —
    // a tick that went another way was not counted; now each chat ticked since the opening goes first
    for (int i = 0; i < selectedChatIds.size(); i++) {
      long id = selectedChatIds.get(i);
      TGFoundChat c = selectedChats.get(id);
      if (c != null && !tgx101CheckedAtOpen.contains(id) && tgx101SearchPicked.get(c.getAnyId()) == null) tgx101SearchPicked.put(c.getAnyId(), c);
    }
    org.thunderdog.challegram.Tgx101Diag.mark("share: bottom search closed, " + tgx101SearchPicked.size() + " picked in it");
    tgx101DumpCellsSoon("a second after «Done»");
    // (vivo video 10:26 «при нажатии на готово клавиатура съезжает — смотри, как прыгает»): the keyboard went down on its
    // own, the app heard of it only at the end — the field stood over the empty place and fell; the sheet went down at
    // once. Now the keyboard, the field and the sheet go down together, driven frame by frame as on the way up
    // (user 2026-12-18 «по нажатию Готово окно пусть остаётся наверху — клавиатура съезжает, а окно нет, и не будет
    // прыжка»): the sheet stays where the search took it; only the keyboard goes
    topEnsured = false;
    final boolean driven = tgx101BEdit != null && tgx101LowerWithOwnKeyboard(0, tgx101BEdit);
    if (!driven && tgx101BEdit != null) Keyboard.hide(tgx101BEdit);
    if (tgx101BEdit != null) {
      // the focus leaves only when the keyboard is down: taken at once, it made the system pull the keyboard away from
      // under the sheet's own curve
      final android.widget.EditText edit = tgx101BEdit;
      if (driven) recyclerView.postDelayed(() -> { if (!tgx101BSearch) edit.clearFocus(); }, TGX101_RISE_MS + 40L);
      else edit.clearFocus();
    }
    tgx101AnimateSearchIcon(false);
    // (user 2026-12-18 «нужна анимация, чтобы человек понял, что что-то произошло… "Готово" сменяется на иконку красиво, и
    // вибрацией»): a light tick, the tick turns into the nib with a spring, the comment's words come up in the field
    // (user 2026-12-18 «двойная вибрация»): the lens's own tick already played — one only
    if (okButton != null && android.os.SystemClock.uptimeMillis() - tgx101LastTickAt > 200) org.thunderdog.challegram.tool.Tgx101Haptics.feedback(okButton, android.view.HapticFeedbackConstants.KEYBOARD_TAP);
    inputView.setAlpha(0f);
    inputView.animate().alpha(1f).setDuration(220L).setStartDelay(60L).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
    if (tgx101GridQuery != null) tgx101FilterGrid(null);
    // the comment's own words and hint back, the lens a smile again
    tgx101BSwapping = true;
    inputView.setText(tgx101SavedComment != null ? tgx101SavedComment : "");
    inputView.setSelection(inputView.getText() != null ? inputView.getText().length() : 0);
    tgx101BSwapping = false;
    tgx101SavedComment = null;
    if (tgx101SavedHint != null) inputView.setHint(tgx101SavedHint);
    tgx101SetFieldRoom(tgx101InChatTarget);
    if (emojiButton != null) {
      emojiButton.setImageResource(R.drawable.deproko_baseline_insert_emoticon_26);
      emojiButton.setColorFilter(Theme.iconColor());
    }
    tgx101SlideOptionsRow(true);
    inputView.setVisibility(View.VISIBLE);
    View[] back = {emojiButton, okButton, sendButton};
    for (int k = 0; k < back.length; k++) if (back[k] != null) back[k].setVisibility(tgx101BWasVisible[k]);
    if (tgx101InChatButton != null) tgx101SetInChatFactor(tgx101InChatFactor);
    // the room under the grid stays (taken away, a short list fell back down — the jump); the last row stops over the field
    adapter.notifyItemRangeChanged(0, adapter.getItemCount()); // the ticks given in the search
    if (!tgx101SearchPicked.isEmpty()) {
      final List<TGFoundChat> promote = new ArrayList<>();
      for (TGFoundChat c : tgx101SearchPicked.values()) if (isChecked(c.getAnyId())) promote.add(c);
      tgx101SearchPicked.clear();
      if (!promote.isEmpty()) recyclerView.postDelayed(() -> tgx101MoveToFront(promote), 260);
    }
  }

  private void tgx101BSearchFor (String input) {
    // (user 2026-12-17 «окно поиска поверх поделиться сбивает с толку… найдено 51, а показывает 8», mockup «лупа
    // вырастает в поле»): the grid itself is what is found — all of it, scrolling
    tgx101FilterGrid(input.trim().isEmpty() ? "" : input);
    if (true) return;
    final String q = input.trim();
    tgx101BQuery = q;
    final int token = ++tgx101BToken;
    List<TGFoundChat> mine = new ArrayList<>();
    if (!q.isEmpty()) {
      List<TGFoundChat> all = getDisplayingChats();
      List<long[]> scored = new ArrayList<>();
      if (all != null) {
        for (int i = 0; i < all.size(); i++) {
          int score = Tgx101SmartMatch.score(all.get(i).getFullTitle(), q);
          if (score > 0) scored.add(new long[] {score, i});
        }
      }
      Collections.sort(scored, (a, b) -> a[0] != b[0] ? Long.compare(b[0], a[0]) : Long.compare(a[1], b[1]));
      for (long[] s : scored) mine.add(all.get((int) s[1]));
    }
    tgx101BMine = mine;
    tgx101BGlobal = new ArrayList<>();
    tgx101BRender();
    if (q.isEmpty()) return;
    final TdApi.ChatList list = displayingChatList;
    // the account's own chats past the loaded part of the list, the query as typed and in the other layout
    for (String variant : Tgx101SmartMatch.serverVariants(q)) {
      tdlib.client().send(new TdApi.SearchChats(variant, null, 50), result -> {
        if (!(result instanceof TdApi.Chats)) return;
        long[] ids = org.thunderdog.challegram.data.Tgx101OwnNames.withFound(tdlib, variant, ((TdApi.Chats) result).chatIds);
        runOnUiThreadOptional(() -> {
          if (token != tgx101BToken) return;
          boolean added = false;
          for (long id : ids) {
            TdApi.Chat raw = tdlib.chat(id);
            if (raw == null || !tdlib.canSendBasicMessage(raw) || tgx101BHas(tgx101BMine, raw.id)) continue;
            tgx101BMine.add(newChat(list, raw));
            tgx101BGlobal.removeIf(c -> c.getAnyId() == raw.id);
            added = true;
          }
          if (added) tgx101BRender();
        });
      });
    }
    // the global search: public chats and people by their @name
    String pub = q.startsWith("@") ? q.substring(1) : q;
    if (pub.length() >= 3 && pub.matches("[A-Za-z0-9_]+")) {
      tdlib.client().send(new TdApi.SearchPublicChats(pub, null), result -> {
        if (!(result instanceof TdApi.Chats)) return;
        long[] ids = ((TdApi.Chats) result).chatIds;
        runOnUiThreadOptional(() -> {
          if (token != tgx101BToken) return;
          boolean added = false;
          for (long id : ids) {
            TdApi.Chat raw = tdlib.chat(id);
            if (raw == null || !tdlib.canSendBasicMessage(raw) || tgx101BHas(tgx101BMine, raw.id) || tgx101BHas(tgx101BGlobal, raw.id)) continue;
            tgx101BGlobal.add(newChat(list, raw));
            added = true;
          }
          if (added) tgx101BRender();
        });
      });
    }
  }

  private static boolean tgx101BHas (List<TGFoundChat> list, long chatId) {
    for (TGFoundChat c : list) if (c.getAnyId() == chatId) return true;
    return false;
  }

  private org.thunderdog.challegram.widget.VerticalChatView tgx101BCell (int index) {
    while (tgx101BCells.size() <= index) {
      org.thunderdog.challegram.widget.VerticalChatView cell = new org.thunderdog.challegram.widget.VerticalChatView(context(), tdlib);
      cell.setTgx101TwoLines();
      cell.setThemeProvider(this);
      cell.setOnClickListener(v -> {
        Object tag = v.getTag();
        if (!(tag instanceof TGFoundChat)) return;
        TGFoundChat chat = (TGFoundChat) tag;
        toggleChecked(v, chat, isChecked -> {
          ((org.thunderdog.challegram.widget.VerticalChatView) v).setIsChecked(isChecked, true);
          if (isChecked) tgx101SearchPicked.put(chat.getAnyId(), chat); else tgx101SearchPicked.remove(chat.getAnyId());
          tgx101UpdateOptionsRow();
          v.postDelayed(this::tgx101BRender, 220L); // the ticked one goes first, after its tick is seen
        });
      });
      tgx101BCells.add(cell);
    }
    return tgx101BCells.get(index);
  }

  private void tgx101BRender () {
    LinearLayout panel = tgx101BPanel;
    if (panel == null) return;
    if (!tgx101BSearch) {
      panel.setVisibility(View.GONE);
      return;
    }
    for (org.thunderdog.challegram.widget.VerticalChatView cell : tgx101BCells) {
      if (cell.getParent() instanceof ViewGroup) ((ViewGroup) cell.getParent()).removeView(cell);
    }
    panel.removeAllViews();
    final int span = calculateSpanCount();
    // yours: the ticked ones first, always (they stay in sight whatever is typed), then the matches
    List<TGFoundChat> mine = new ArrayList<>();
    for (int i = 0; i < selectedChatIds.size(); i++) {
      TGFoundChat c = selectedChats.get(selectedChatIds.get(i));
      if (c != null) mine.add(c);
    }
    for (TGFoundChat c : tgx101BMine) if (!tgx101BHas(mine, c.getAnyId())) mine.add(c);
    List<TGFoundChat> global = new ArrayList<>();
    for (TGFoundChat c : tgx101BGlobal) if (!tgx101BHas(mine, c.getAnyId())) global.add(c);
    int used = 0;
    if (!global.isEmpty()) {
      panel.addView(tgx101BLabel(Lang.getString(R.string.Tgx101ShareGlobalSearch)));
      used = tgx101BRows(panel, global, Math.min(global.size(), span), span, used, false);
    }
    if (!mine.isEmpty()) {
      panel.addView(tgx101BLabel(Lang.getString(R.string.Tgx101ShareMyChats, mine.size())));
      used = tgx101BRows(panel, mine, Math.min(mine.size(), span * 2), span, used, true);
    } else if (!tgx101BQuery.isEmpty() && global.isEmpty()) {
      TextView nothing = tgx101BLabel(Lang.getString(R.string.Tgx101ShareNothingFound));
      nothing.setGravity(Gravity.CENTER);
      nothing.setPadding(0, Screen.dp(18f), 0, Screen.dp(18f));
      nothing.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      panel.addView(nothing);
    }
    // (choice «1+2»): one height for the whole search — room for the global row and two rows of yours, the rows standing
    // on the field; what is typed changes only what is in them
    int rowH = Screen.dp(org.thunderdog.challegram.widget.VerticalChatView.tgx101TwoLinesHeightDp());
    panel.setMinimumHeight(Screen.dp(30f) * 2 + rowH * 3 + Screen.dp(8f));
    panel.setVisibility(View.VISIBLE);
  }

  private TextView tgx101BLabel (String text) {
    TextView label = new TextView(context());
    label.setText(text);
    label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
    label.setTextColor(Theme.textDecentColor());
    label.setPadding(Screen.dp(14f), Screen.dp(8f), Screen.dp(14f), Screen.dp(2f));
    return label;
  }

  private int tgx101BRows (LinearLayout panel, List<TGFoundChat> chats, int count, int span, int used, boolean band) {
    LinearLayout box = new LinearLayout(context());
    box.setOrientation(LinearLayout.VERTICAL);
    if (band) {
      android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
      bg.setCornerRadius(Screen.dp(14f));
      bg.setColor(me.vkryl.core.ColorUtils.alphaColor(.10f, Theme.getColor(ColorId.textLink)));
      box.setBackground(bg);
    }
    LinearLayout row = null;
    for (int i = 0; i < count; i++) {
      if (i % span == 0) {
        row = new LinearLayout(context());
        row.setOrientation(LinearLayout.HORIZONTAL);
        box.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(org.thunderdog.challegram.widget.VerticalChatView.tgx101TwoLinesHeightDp())));
      }
      TGFoundChat chat = chats.get(i);
      org.thunderdog.challegram.widget.VerticalChatView cell = tgx101BCell(used++);
      boolean same = cell.getTag() == chat;
      cell.setTag(chat);
      cell.setChat(chat);
      cell.setIsChecked(isChecked(chat.getAnyId()), false);
      cell.attach();
      if (!same) {
        cell.setAlpha(0f);
        cell.animate().alpha(1f).setDuration(140L).start();
      }
      row.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    }
    if (row != null) {
      for (int k = row.getChildCount(); k < span; k++) row.addView(new View(context()), new LinearLayout.LayoutParams(0, 1, 1f));
    }
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.leftMargin = lp.rightMargin = Screen.dp(6f);
    lp.bottomMargin = Screen.dp(4f);
    panel.addView(box, lp);
    return used;
  }

  /** TGx101 (user 2026-11-22, mockup «Кнопки «Без имени»», variant В): the words stand in the middle; switched on, the
   *  chip gets an accent outline and a round tick in its top right corner, like the tick on a chosen avatar */
  private static final class Tgx101OptionChip extends TextView {
    float badge; // 0 … 1
    int badgeColor, ringColor;
    private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private android.graphics.drawable.Drawable tick;

    Tgx101OptionChip (Context context) {
      super(context);
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      super.onDraw(c);
      if (badge <= 0f) return;
      // a single-line centred TextView scrolls its wide layout to centre the words: the canvas is shifted by that scroll
      float r = Screen.dp(9f) * badge, cx = getScrollX() + getWidth() - Screen.dp(15f), cy = getScrollY() + Screen.dp(4f);
      paint.setColor(ringColor);
      c.drawCircle(cx, cy, r, paint);
      paint.setColor(badgeColor);
      c.drawCircle(cx, cy, r - Screen.dp(2f) * badge, paint);
      if (tick == null) {
        tick = org.thunderdog.challegram.tool.Drawables.get(getResources(), R.drawable.baseline_check_24).mutate();
        tick.setColorFilter(new android.graphics.PorterDuffColorFilter(0xffffffff, android.graphics.PorterDuff.Mode.SRC_IN));
      }
      int half = Math.round(Screen.dp(6f) * badge);
      tick.setBounds(Math.round(cx) - half, Math.round(cy) - half, Math.round(cx) + half, Math.round(cy) + half);
      tick.draw(c);
    }
  }

  private TextView tgx101Chip (Context context, int textRes, View.OnClickListener click) {
    TextView chip = new Tgx101OptionChip(context);
    chip.setText(Lang.getString(textRes));
    chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
    chip.setGravity(Gravity.CENTER);
    chip.setSingleLine(true);
    chip.setPadding(Screen.dp(8f), 0, Screen.dp(8f), 0);
    chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
    chip.setMinHeight(Screen.dp(32f));
    chip.setOnClickListener(tgx101Tick(click));
    Views.setClickable(chip);
    return chip;
  }

  private ImageView tgx101Round (Context context, int icon, View.OnClickListener click) {
    ImageView v = new ImageView(context);
    v.setImageResource(icon);
    v.setScaleType(ImageView.ScaleType.CENTER);
    v.setOnClickListener(tgx101Tick(click));
    Views.setClickable(v);
    v.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f)));
    return v;
  }

  // (user 2026-10-20 «добавь туда самое легкое вибро»): the lightest tick on every switch of the forward options
  private static long tgx101LastTickAt;

  private static View.OnClickListener tgx101Tick (View.OnClickListener click) {
    return v -> {
      tgx101LastTickAt = android.os.SystemClock.uptimeMillis();
      org.thunderdog.challegram.tool.Tgx101Haptics.feedback(v, android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP ? android.view.HapticFeedbackConstants.CLOCK_TICK : android.view.HapticFeedbackConstants.KEYBOARD_TAP);
      tgx101Pop(v);
      click.onClick(v);
    };
  }

  // a short press-in and a springy way back, as a real button under the finger
  private static void tgx101Pop (View v) {
    v.animate().cancel();
    v.animate().scaleX(.88f).scaleY(.88f).setDuration(80L).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).withEndAction(() ->
      v.animate().scaleX(1f).scaleY(1f).setDuration(320L).setInterpolator(new android.view.animation.OvershootInterpolator(3.2f)).start()
    ).start();
  }

  // the colors flow from the old state into the new one instead of switching at once
  private static void tgx101AnimateColors (View v, int fromBg, int toBg, int fromFg, int toFg, @Nullable Runnable onMiddle, me.vkryl.core.lambda.RunnableData<Integer> applyFg) {
    android.graphics.drawable.GradientDrawable bg = tgx101Pill(fromBg);
    v.setBackground(bg);
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
    a.setDuration(220L);
    a.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    final boolean[] middle = {false};
    a.addUpdateListener(an -> {
      float f = (float) an.getAnimatedValue();
      bg.setColor(me.vkryl.core.ColorUtils.fromToArgb(fromBg, toBg, f));
      applyFg.runWithData(me.vkryl.core.ColorUtils.fromToArgb(fromFg, toFg, f));
      if (!middle[0] && f >= .5f) {
        middle[0] = true;
        if (onMiddle != null) onMiddle.run();
      }
    });
    a.start();
  }

  private static android.graphics.drawable.GradientDrawable tgx101Pill (int color) {
    android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(tgx101Corner(36f));
    return d;
  }

  /**
   * (user 2026-12-20, variant Б «форма поля ввода как у нас везде — мы делали её под форму пузырей»): the chat's field is
   * 48 dp tall with the bubbles' corner (18 dp by default) — a smaller element keeps that look by the same proportion
   */
  private static float tgx101Corner (float heightDp) {
    return Screen.dp(Theme.getBubbleDefaultRadius()) * heightDp / 48f;
  }

  private void tgx101UpdateOptionsRow () {
    if (tgx101OptionsRow == null) return;
    if (!tgx101OptionsInit && messageProperties != null) {
      tgx101OptionsInit = true;
      needHideAuthor = Settings.instance().pmc().getBoolean("tgx101_fwd_no_name", false);
      needRemoveCaptions = Settings.instance().pmc().getBoolean("tgx101_fwd_no_captions", false);
    }
    boolean canCopy = messageProperties != null, canDropCaptions = false;
    if (messageProperties != null) {
      TdApi.Message[] messages = getArgumentsStrict().messages;
      for (int i = 0; i < messages.length && i < messageProperties.length; i++) {
        if (!messageProperties[i].canBeCopied) canCopy = false;
        if (!Td.isText(messages[i].content) && TD.canCopyText(messages[i])) canDropCaptions = true;
      }
    }
    if (!canCopy) {
      needHideAuthor = false;
      needRemoveCaptions = false;
    }
    boolean canSilent = false;
    for (int i = 0; i < selectedChatIds.size(); i++) {
      long chatId = selectedChatIds.get(i);
      if (!tdlib.isSelfChat(chatId) && !ChatId.isSecret(chatId)) canSilent = true;
    }
    if (!canSilent) forceSendWithoutSound = false;
    int accent = Theme.getColor(ColorId.textLink), plain = Theme.textAccentColor(), off = me.vkryl.core.ColorUtils.alphaColor(.08f, plain), on = me.vkryl.core.ColorUtils.alphaColor(.18f, accent);
    tgx101CanDropCaptions = canCopy && canDropCaptions;
    tgx101CanEdit = canCopy && mode == MODE_MESSAGES && Tgx101ForwardEdit.target(getArgumentsStrict().messages) != null;
    if (!tgx101CanEdit) tgx101Edit = null;
    if (!tgx101CanDropCaptions) needRemoveCaptions = false;
    // (user 2026-12-23 «отправил без подписей, а подпись осталась»): captions go only with the name, as in the reference
    if (needRemoveCaptions) needHideAuthor = true;
    tgx101StyleChip(tgx101NoName, canCopy, needHideAuthor || needRemoveCaptions || tgx101Edit != null, R.string.Tgx101ForwardNoName, accent, plain, on, off);
    tgx101StyleChip(tgx101NoCaptions, false, needRemoveCaptions, R.string.Tgx101ForwardNoCaptions, accent, plain, on, off);
    tgx101FitForwardChip();
    if (tgx101OptionsSpacer != null) tgx101OptionsSpacer.setVisibility(tgx101NoName != null && tgx101NoName.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
    tgx101CanSilent = canSilent;
    if (tgx101SilentChip != null) {
      tgx101StyleChip(tgx101SilentChip, true, forceSendWithoutSound, R.string.Tgx101NotifSilent, accent, plain, on, off);
      tgx101SilentChip.animate().alpha(canSilent ? 1f : .35f).setDuration(tgx101SilentChip.isShown() ? 180L : 0L).start();
    }
    if (tgx101LaterChip != null) {
      tgx101StyleChip(tgx101LaterChip, true, false, R.string.Tgx101ShareScheduleChip, accent, plain, on, off);
      tgx101LaterChip.animate().alpha(tgx101CanLater() ? 1f : .35f).setDuration(tgx101LaterChip.isShown() ? 180L : 0L).start();
    }
    if (tgx101Silent != null) {
      // (user's video 2026-10-20): the bell came and went and squeezed the options, cutting «No captions» — it stays now,
      // pale while there's nothing to silence
      tgx101Silent.animate().alpha(canSilent ? 1f : .35f).setDuration(tgx101Silent.isShown() ? 180L : 0L).start();
      Object was = tgx101Silent.getTag();
      boolean silent = forceSendWithoutSound;
      int bg = silent ? on : off, fg = silent ? accent : Theme.iconColor();
      if (was instanceof Boolean && (Boolean) was != silent && tgx101Silent.isShown()) {
        // the bell rings: it shakes, turns into the crossed one (or back) halfway and settles
        final ImageView icon = tgx101Silent;
        int fromBg = (Boolean) was ? on : off, fromFg = (Boolean) was ? accent : Theme.iconColor();
        tgx101AnimateColors(icon, fromBg, bg, fromFg, fg, () -> icon.setImageResource(silent ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_24), icon::setColorFilter);
        icon.setRotation(0f);
        android.animation.ObjectAnimator ring = android.animation.ObjectAnimator.ofFloat(icon, View.ROTATION, 0f, -32f, 28f, -20f, 12f, -5f, 0f);
        ring.setDuration(560L);
        ring.start();
      } else {
        tgx101Silent.setImageResource(silent ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_24);
        tgx101Silent.setBackground(tgx101Pill(bg));
        tgx101Silent.setColorFilter(fg);
      }
      tgx101Silent.setTag(silent);
    }
    if (tgx101Later != null) {
      tgx101Later.animate().alpha(tgx101CanLater() ? 1f : .35f).setDuration(tgx101Later.isShown() ? 180L : 0L).start();
      tgx101Later.setBackground(tgx101Pill(off));
      tgx101Later.setColorFilter(Theme.iconColor());
    }
  }

  private boolean tgx101CanDropCaptions, tgx101CanEdit;
  private @Nullable Tgx101ForwardEdit tgx101Edit; // the words changed before they go
  private @Nullable android.widget.PopupWindow tgx101ForwardMenu;
  private long tgx101ForwardMenuClosedAt;
  private int tgx101LastScrollState;
  /** (vivo video 2026-12-18 «выбираю или снимаю — чат прыгает»): the person scrolled the grid in the search — a layout
   *  (a tick redraws its cell) no longer pulls the first row back to the held place */
  private boolean tgx101BUserScrolled;

  /** the chip's words: the longest that fits — at any font size the row keeps its shape */
  private void tgx101FitForwardChip () {
    TextView chip = tgx101NoName;
    if (chip == null) return;
    int[] options;
    if (tgx101Edit != null) {
      options = new int[] {R.string.Tgx101FwdEdited};
    } else if (needHideAuthor && needRemoveCaptions) {
      options = new int[] {R.string.Tgx101FwdNoBoth, R.string.Tgx101FwdNoBothShort, R.string.Tgx101FwdHiddenTwo};
    } else if (needHideAuthor) {
      options = new int[] {R.string.Tgx101ForwardNoName, R.string.Tgx101FwdHiddenOne};
    } else if (needRemoveCaptions) {
      options = new int[] {R.string.Tgx101ForwardNoCaptions, R.string.Tgx101FwdHiddenOne};
    } else {
      options = new int[] {tgx101CanDropCaptions || tgx101CanEdit ? R.string.Tgx101FwdAsIs : R.string.Tgx101ForwardNoName};
    }
    android.graphics.drawable.Drawable arrow = null;
    if (tgx101CanDropCaptions || tgx101CanEdit) {
      arrow = org.thunderdog.challegram.tool.Drawables.get(chip.getResources(), R.drawable.baseline_keyboard_arrow_down_20).mutate();
      arrow.setBounds(0, 0, Screen.dp(18f), Screen.dp(18f));
      arrow.setColorFilter(new android.graphics.PorterDuffColorFilter(chip.getCurrentTextColor(), android.graphics.PorterDuff.Mode.SRC_IN));
    }
    int room = chip.getWidth() - chip.getPaddingLeft() - chip.getPaddingRight() - (arrow != null ? Screen.dp(18f) + chip.getCompoundDrawablePadding() : 0);
    String text = Lang.getString(options[options.length - 1]);
    if (room > 0) {
      for (int res : options) {
        String t = Lang.getString(res);
        if (chip.getPaint().measureText(t) <= room) { text = t; break; }
      }
    } else {
      text = Lang.getString(options[0]);
    }
    if (!text.contentEquals(chip.getText())) chip.setText(text);
    chip.setCompoundDrawables(null, null, arrow, null);
    chip.setCompoundDrawablePadding(Screen.dp(2f));
  }

  /** both choices, each with its tick; the menu stays till a tap outside — two ticks need no second opening */
  private void tgx101OpenForwardMenu (View anchor) {
    if (tgx101ForwardMenu != null && tgx101ForwardMenu.isShowing()) { tgx101ForwardMenu.dismiss(); return; }
    // (vivo 11:4x «по кнопке менюшка должна скрываться»): the tap on the chip closed the menu as a tap outside it, and the
    // same tap opened it again — a tap that has just closed it opens nothing
    if (android.os.SystemClock.uptimeMillis() - tgx101ForwardMenuClosedAt < 350) return;
    Context context = anchor.getContext();
    LinearLayout box = new LinearLayout(context);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(0, Screen.dp(6f), 0, Screen.dp(6f));
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setColor(Theme.getColor(ColorId.filling));
    bg.setCornerRadius(Screen.dp(14f));
    bg.setStroke(Math.max(1, Screen.dp(.5f)), me.vkryl.core.ColorUtils.alphaColor(.14f, Theme.textAccentColor()));
    box.setBackground(bg);
    final int accent = Theme.getColor(ColorId.textLink);
    final View[] ticks = new View[2];
    for (int k = 0; k < (tgx101CanDropCaptions ? 2 : 1); k++) {
      final boolean name = k == 0;
      LinearLayout item = new LinearLayout(context);
      item.setOrientation(LinearLayout.HORIZONTAL);
      item.setGravity(Gravity.CENTER_VERTICAL);
      item.setPadding(Screen.dp(14f), 0, Screen.dp(18f), 0);
      View tick = new View(context) {
        @Override
        protected void onDraw (Canvas c) {
          boolean on = name ? needHideAuthor || tgx101Edit != null : needRemoveCaptions;
          float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Screen.dp(9f);
          if (on) {
            c.drawCircle(cx, cy, r, Paints.fillingPaint(accent));
            android.graphics.Paint p = Paints.getProgressPaint(0xffffffff, Screen.dp(2f));
            android.graphics.Path path = new android.graphics.Path();
            path.moveTo(cx - Screen.dp(4f), cy + Screen.dp(.2f));
            path.lineTo(cx - Screen.dp(1f), cy + Screen.dp(3f));
            path.lineTo(cx + Screen.dp(4.5f), cy - Screen.dp(3f));
            c.drawPath(path, p);
          } else {
            c.drawCircle(cx, cy, r - Screen.dp(.75f), Paints.getProgressPaint(Theme.textDecentColor(), Screen.dp(1.5f)));
          }
        }
      };
      ticks[k] = tick;
      item.addView(tick, new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f)));
      TextView label = new TextView(context);
      label.setText(Lang.getString(name ? R.string.Tgx101FwdMenuNoName : R.string.Tgx101FwdMenuNoCaptions));
      label.setTextColor(Theme.textAccentColor());
      label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      LinearLayout words = new LinearLayout(context);
      words.setOrientation(LinearLayout.VERTICAL);
      words.setPadding(Screen.dp(10f), 0, 0, 0);
      words.addView(label, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      if (!name) { // why the other tick moves too
        TextView why = new TextView(context);
        why.setText(Lang.getString(R.string.Tgx101FwdMenuNoCaptionsHint));
        why.setTextColor(Theme.textDecentColor());
        why.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        words.addView(why, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      }
      item.addView(words, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      item.setOnClickListener(v -> {
        if (name) {
          needHideAuthor = !(needHideAuthor || tgx101Edit != null);
          if (!needHideAuthor) tgx101Edit = null; // under the author's name only the author's words
          if (!needHideAuthor) needRemoveCaptions = false; // the name back: the captions come with it
        } else {
          needRemoveCaptions = !needRemoveCaptions;
          if (needRemoveCaptions) needHideAuthor = true;
          if (needRemoveCaptions && tgx101Edit != null && !Td.isText(tgx101Edit.original.content)) tgx101Edit = null;
        }
        Settings.instance().pmc().putBoolean("tgx101_fwd_no_name", needHideAuthor);
        Settings.instance().pmc().putBoolean("tgx101_fwd_no_captions", needRemoveCaptions);
        org.thunderdog.challegram.tool.Tgx101Haptics.feedback(v, android.view.HapticFeedbackConstants.KEYBOARD_TAP);
        for (View t : ticks) if (t != null) t.invalidate();
        tgx101UpdateOptionsRow();
      });
      Views.setClickable(item);
      box.addView(item, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(name ? 46f : 56f)));
    }
    if (tgx101CanEdit) { // (user 2026-12-30, mockup 2А): the third row; words are changed in a window of their own
      if (box.getChildCount() > 0) {
        View line = new View(context);
        line.setBackgroundColor(Theme.separatorColor());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Screen.dp(.5f)));
        lp.topMargin = lp.bottomMargin = Screen.dp(4f);
        box.addView(line, lp);
      }
      LinearLayout item = new LinearLayout(context);
      item.setOrientation(LinearLayout.HORIZONTAL);
      item.setGravity(Gravity.CENTER_VERTICAL);
      item.setPadding(Screen.dp(14f), 0, Screen.dp(18f), 0);
      ImageView pencil = new ImageView(context);
      pencil.setImageResource(Settings.instance().tgx101MenuOutlinedIcons() ? R.drawable.tgx101_o_edit_24 : R.drawable.baseline_edit_24);
      pencil.setColorFilter(tgx101Edit != null ? accent : Theme.iconColor());
      item.addView(pencil, new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f)));
      TextView label = new TextView(context);
      label.setText(Lang.getString(R.string.Tgx101FwdEditText));
      label.setTextColor(tgx101Edit != null ? accent : Theme.textAccentColor());
      label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      label.setPadding(Screen.dp(10f), 0, 0, 0);
      item.addView(label, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      item.setOnClickListener(v -> {
        if (tgx101ForwardMenu != null) tgx101ForwardMenu.dismiss();
        TdApi.Message target = Tgx101ForwardEdit.target(getArgumentsStrict().messages);
        if (target == null || isDestroyed()) return;
        Tgx101ForwardEdit.ask(this, tdlib, target, tgx101Edit, edit -> {
          if (isDestroyed()) return;
          tgx101Edit = edit;
          if (edit != null && !Td.isText(edit.original.content)) needRemoveCaptions = false;
          tgx101UpdateOptionsRow();
        });
      });
      Views.setClickable(item);
      box.addView(item, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(46f)));
    }
    // (vivo video 10:58: with the keyboard up the menu took the focus — the keyboard went, the sheet fell, the menu hung
    // where it was, far from its chip) — it takes no focus; the keyboard and the sheet stay, and it rides on its chip
    android.widget.PopupWindow menu = new android.widget.PopupWindow(box, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, false);
    menu.setInputMethodMode(android.widget.PopupWindow.INPUT_METHOD_NOT_NEEDED);
    menu.setOutsideTouchable(true);
    menu.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) menu.setElevation(Screen.dp(8f));
    menu.setAnimationStyle(android.R.style.Animation_Dialog);
    box.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    // over the chip, its left edge on the chip's. (vivo video 2026-12-23 10:41 «окошко открывается с подёргиванием»): the
    // chip springs under the finger and its corner on the screen moves with the scale — the menu jumped after it. The place
    // is counted from the row and the chip's own left and top: these know the keyboard's ride, not the spring
    final View row = (View) anchor.getParent();
    final int up = box.getMeasuredHeight() + Screen.dp(6f);
    final int[] at = new int[2], was = new int[2];
    row.getLocationInWindow(at);
    was[0] = at[0] + anchor.getLeft();
    was[1] = at[1] + anchor.getTop() - up;
    menu.showAtLocation(anchor, Gravity.NO_GRAVITY, was[0], was[1]);
    final android.view.ViewTreeObserver.OnPreDrawListener follow = () -> {
      if (!menu.isShowing()) return true;
      if (!anchor.isShown() || isDestroyed()) { menu.dismiss(); return true; }
      row.getLocationInWindow(at);
      int x = at[0] + anchor.getLeft(), y = at[1] + anchor.getTop() - up;
      if (x != was[0] || y != was[1]) {
        was[0] = x;
        was[1] = y;
        menu.update(x, y, -1, -1);
      }
      return true;
    };
    anchor.getViewTreeObserver().addOnPreDrawListener(follow);
    menu.setOnDismissListener(() -> {
      anchor.getViewTreeObserver().removeOnPreDrawListener(follow);
      tgx101ForwardMenuClosedAt = android.os.SystemClock.uptimeMillis();
    });
    tgx101ForwardMenu = menu;
    org.thunderdog.challegram.Tgx101Diag.mark("share: forward options menu opened");
  }

  private void tgx101StyleChip (@Nullable TextView chip, boolean visible, boolean active, int textRes, int accent, int plain, int on, int off) {
    if (chip == null) return;
    chip.setVisibility(visible ? View.VISIBLE : View.GONE);
    Object was = chip.getTag();
    boolean animate = was instanceof Boolean && (Boolean) was != active && chip.isShown();
    // TGx101 (user 2026-11-22 «чтобы были по центру, а не с края (с местом под галочку)», mockup variant В): no tick in
    // front of the words and no place kept for it — the words are centred; «on» is the outline and the corner tick
    chip.setText(Lang.getString(textRes));
    chip.setTypeface(active ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
    chip.setCompoundDrawables(null, null, null, null);
    final Tgx101OptionChip c = chip instanceof Tgx101OptionChip ? (Tgx101OptionChip) chip : null;
    final android.graphics.drawable.GradientDrawable bg = tgx101Pill(active ? on : off);
    final int stroke = Math.max(1, Screen.dp(1.5f));
    if (c != null) {
      c.badgeColor = accent;
      c.ringColor = Theme.fillingColor();
    }
    if (animate) {
      final boolean w = (Boolean) was;
      final int fromBg = w ? on : off, toBg = active ? on : off, fromFg = w ? accent : plain, toFg = active ? accent : plain;
      final float from = w ? 1f : 0f, to = active ? 1f : 0f;
      chip.setBackground(bg);
      android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
      a.setDuration(220L);
      a.setInterpolator(org.thunderdog.challegram.widget.PopupLayout.TGX101_OUT_CURVE);
      a.addUpdateListener(an -> {
        float f = (float) an.getAnimatedValue(), k = from + (to - from) * f;
        bg.setColor(me.vkryl.core.ColorUtils.fromToArgb(fromBg, toBg, f));
        bg.setStroke(stroke, me.vkryl.core.ColorUtils.alphaColor(k, accent));
        chip.setTextColor(me.vkryl.core.ColorUtils.fromToArgb(fromFg, toFg, f));
        if (c != null) {
          c.badge = k;
          c.invalidate();
        }
      });
      a.start();
    } else {
      bg.setStroke(stroke, active ? accent : 0);
      chip.setBackground(bg);
      chip.setTextColor(active ? accent : plain);
      if (c != null) {
        c.badge = active ? 1f : 0f;
        c.invalidate();
      }
    }
    chip.setTag(active);
  }

  private boolean needShareSettings () {
    if (mode != MODE_MESSAGES) {
      for (int i = 0; i < selectedChatIds.size(); i++) {
        long chatId = selectedChatIds.get(i);
        if (!tdlib.isSelfChat(chatId) && !ChatId.isSecret(chatId)) {
          return true;
        }
      }
      return false;
    }
    return true;
  }

  private void showShareSettings (TdApi.MessageProperties[] messageProperties) {
    boolean canRemoveCaptions = false;
    int canSendWithoutSound = 0;
    boolean hasSecretChats = false;
    List<ListItem> items = new ArrayList<>();
    boolean canBeCopied = true;

    if (mode == MODE_MESSAGES) {
      Args args = getArgumentsStrict();
      for (int i = 0; i < args.messages.length; i++) {
        TdApi.Message message = args.messages[i];
        TdApi.MessageProperties properties = messageProperties[i];
        if (!properties.canBeCopied) {
          canBeCopied = false;
          break;
        }
        if (!Td.isText(message.content) && TD.canCopyText(message)) {
          canRemoveCaptions = true;
        }
      }
      if (canBeCopied) {
        items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_hideAuthor, 0, R.string.SendAsCopy, R.id.btn_hideAuthor, needHideAuthor));
        if (canRemoveCaptions) {
          items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_removeCaptions, 0, R.string.RemoveCaptions, R.id.btn_removeCaptions, needRemoveCaptions));
        }
      }
    }

    for (int i = 0; i < selectedChatIds.size(); i++) {
      long chatId = selectedChatIds.get(i);
      if (ChatId.isSecret(chatId)) {
        hasSecretChats = true;
      }
      if (!tdlib.isSelfChat(chatId) && !ChatId.isSecret(chatId)) {
        canSendWithoutSound++;
      }
    }

    if (canSendWithoutSound > 0) {
      ListItem item = new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_sendNoSound, 0, R.string.SendNoSound, R.id.btn_sendNoSound, forceSendWithoutSound);
      if (hasSecretChats) {
        item.setString(Lang.pluralBold(R.string.SendNoSoundX, canSendWithoutSound));
      }
      items.add(item);
    }
    if (items.isEmpty())
      return;

    ListItem[] itemsArray = items.toArray(new ListItem[0]);
    showSettings(R.id.btn_menu_customize, itemsArray, (id, result) -> {
      needHideAuthor = result.get(R.id.btn_hideAuthor) == R.id.btn_hideAuthor;
      needRemoveCaptions = result.get(R.id.btn_removeCaptions) == R.id.btn_removeCaptions;
      forceSendWithoutSound = result.get(R.id.btn_sendNoSound) == R.id.btn_sendNoSound;
    });
  }

  // Send messages

  private boolean isSent;
  private boolean needHideAuthor, needRemoveCaptions, forceSendWithoutSound;

  private void sendMessages (boolean forceGoToChat, boolean isSingleTap, @Nullable TdApi.MessageSendOptions finalSendOptions) {
    sendMessages(forceGoToChat, isSingleTap, finalSendOptions, true);
  }

  private void sendMessages (boolean forceGoToChat, boolean isSingleTap, @Nullable TdApi.MessageSendOptions finalSendOptions, boolean reloadProperties) {
    if (selectedChats.size() == 0 || isSent) {
      return;
    }

    if (mode == MODE_MESSAGES && reloadProperties) {
      reloadMessageProperties(ignored -> sendMessages(forceGoToChat, isSingleTap, finalSendOptions, false));
      return;
    }

    // Double check if there are any new restrictions
    for (int i = 0; i < selectedChats.size(); i++) {
      long chatId = selectedChats.valueAt(i).getChatId();
      if (showErrorMessage(null, chatId, true)) {
        return;
      }
    }

    final ArrayList<TdApi.Function<?>> functions = new ArrayList<>();
    final TdApi.FormattedText comment = inputView.getOutputText(true);

    //noinspection UnsafeOptInUsageError
    final boolean hasComment = !Td.isEmpty(comment);

    final Args args = getArgumentsStrict();

    TdApi.MessageSendOptions cloudSendOptions = Td.newSendOptions(finalSendOptions, null, forceSendWithoutSound);
    // FIXME: it seems separate sendOptions for secret chats no longer required or something is broken?
    TdApi.MessageSendOptions secretSendOptions = Td.newSendOptions(cloudSendOptions);

    for (int i = 0; i < selectedChatIds.size(); i++) {
      final long chatId = selectedChatIds.get(i);
      if (showErrorMessage(null, chatId, true))
        return;

      final TdApi.Chat chat = tdlib.chat(selectedChatIds.get(i));
      if (chat == null) {
        long myUserId = tdlib.myUserId();
        if (chatId != myUserId) {
          throw new RuntimeException("Unknown chatId:" + chatId);
        }
        tdlib.client().send(new TdApi.CreatePrivateChat(myUserId, true), tdlib.silentHandler());
      }
      TdApi.MessageSendOptions sendOptions = ChatId.isSecret(chatId) ? secretSendOptions : cloudSendOptions;
      if (!tgx101AddFunctions(args, chatId, tgx101Topic(chatId), chat, hasComment ? comment : null, sendOptions, functions)) return;
    }

    if (functions.size() == 1) {
      tdlib.client().send(functions.get(0), org.thunderdog.challegram.data.Tgx101SavedStore.savedAware(tdlib, functions.get(0), tdlib.messageHandler())); // TGx101: the «Saved» banner
    } else {
      tdlib.runOnTdlibThread(() -> {
        for (TdApi.Function<?> function : functions) {
          tdlib.client().send(function, org.thunderdog.challegram.data.Tgx101SavedStore.savedAware(tdlib, function, tdlib.messageHandler()));
        }
      });
    }

    onSent();

    if (isSingleTap) {
      UI.showToast(R.string.DoneSave, Toast.LENGTH_SHORT);
    } else if ((args.needOpenChat || forceGoToChat) && selectedChats.size() == 1) {
      ViewController<?> c = context().navigation().getCurrentStackItem();
      if (!(c instanceof MessagesController && ((MessagesController) c).tgx101ShowsExactly(selectedChats.valueAt(0).getAnyId(), tgx101Topic(selectedChats.valueAt(0).getAnyId())))) {
        context().tgx101ForgetInputRestore(); // the keyboard comes back only in the chat it was up in
        // TGx101 (user 2026-12-07 «делюсь файлом… открывается чат куда ушло сообщение… свайп назад или жест возвращает к
        // предыдущему месту где я был»): the chat opens over where the person was — before, the stack was replaced by
        // «chat list → that chat» and Back went to the list
        // A group with topics opens as its feed (where the message is seen), not as its list of topics over the chat
        UI.post(() -> {
          org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters open = new org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters().keepStack();
          open.tgx101IgnoreTopics = true;
          open.messageTopicId = tgx101Topic(selectedChats.valueAt(0).getAnyId());
          if (open.messageTopicId == null) MessagesController.tgx101NoTopicsUnderChatId = selectedChats.valueAt(0).getAnyId();
          // at the newest messages — the one just sent — not where the chat was last read (Xiaomi check 2026-12-07)
          open.highlightMessage(org.thunderdog.challegram.component.chat.MessagesManager.HIGHLIGHT_MODE_NONE, null);
          final long openedChatId = selectedChats.valueAt(0).getAnyId();
          tdlib.ui().openChat(ShareController.this, openedChatId, open);
          // the sent message comes into the chat a moment after it opened: the chat goes down to it
          UI.post(() -> {
            ViewController<?> top = context().navigation().getCurrentStackItem();
            if (top instanceof MessagesController && ((MessagesController) top).getChatId() == openedChatId) {
              ((MessagesController) top).getManager().scrollToStart(true);
            }
          }, 700);
        }, 250);
      }
    } else {
      UI.showToast(R.string.Done, Toast.LENGTH_SHORT);
    }

    tgx101Leaving = true;
    popupLayout.hideWindow(true);
  }

  /** what sends the shared to one chat (also later, from the opened chat's field) */
  private boolean tgx101AddFunctions (Args args, long chatId, @Nullable TdApi.MessageTopic topicId, @Nullable TdApi.Chat chat, @Nullable TdApi.FormattedText comment, TdApi.MessageSendOptions sendOptions, ArrayList<TdApi.Function<?>> functions) {
    final boolean hasComment = !Td.isEmpty(comment);
    boolean messageReplyIncluded = false;
    if (mode == MODE_TEXT && args.tgx101Quote) {
      functions.addAll(TD.sendMessageText(chatId, topicId, null, sendOptions, new TdApi.InputMessageText(tgx101QuoteWithComment(args.text, hasComment ? comment : null), null, false), tdlib.maxMessageTextLength()));
      return true;
    }
    if (hasComment && args.tgx101CommentSink != null) {
      // TGx101 (user video 2026-10-27 14:56 «текст отправляется отдельно от файла»): a video shared into the app opens
      // our preview first — the comment typed in the picker becomes its caption there, it isn't sent on its own
      args.tgx101CommentSink.runWithData(comment);
    } else if (hasComment) {
      TdApi.InputMessageReplyToMessage replyTo = null;
      if (Config.FORCE_REPLY_WHEN_FORWARDING_WITH_COMMENT && !args.disallowReply && !ChatId.isSecret(chatId) && mode == MODE_MESSAGES && !(needHideAuthor || needRemoveCaptions || tgx101Edit != null) && args.messages[0].chatId != chatId) {
        messageReplyIncluded = true;

        long singleSourceChatId = 0, singleSourceMediaGroupId = 0, contentfulMediaMessageId = 0;
        for (int index = 0; index < args.messages.length; index++) {
          TdApi.Message message = args.messages[index];
          TdApi.MessageProperties properties = messageProperties[index];
          if (!properties.canBeRepliedInAnotherChat) {
            messageReplyIncluded = false;
            break;
          }
          if (index == 0) {
            singleSourceChatId = message.chatId;
            singleSourceMediaGroupId = message.mediaAlbumId;
          } else if (singleSourceChatId != message.chatId || singleSourceMediaGroupId != message.mediaAlbumId || message.mediaAlbumId == 0) {
            messageReplyIncluded = false;
            break;
          }
          if (!Td.isEmpty(Td.textOrCaption(message.content))) {
            if (contentfulMediaMessageId != 0) {
              messageReplyIncluded = false;
              break;
            }
            contentfulMediaMessageId = message.id;
          }
        }

        if (messageReplyIncluded) {
          replyTo = new TdApi.InputMessageReplyToMessage(contentfulMediaMessageId != 0 ? contentfulMediaMessageId : args.messages[0].id, null, 0, "");
        }
      }
      functions.addAll(TD.sendMessageText(chatId, topicId, replyTo, sendOptions, new TdApi.InputMessageText(comment, null, false), tdlib.maxMessageTextLength()));
    }
    switch (mode) {
      case MODE_TEXT: {
        functions.addAll(TD.sendMessageText(chatId, topicId, null, sendOptions, new TdApi.InputMessageText(args.text, null, false), tdlib.maxMessageTextLength()));
        break;
      }
      case MODE_MESSAGES: {
        if (!messageReplyIncluded && !Tgx101ForwardEdit.functions(tdlib, chatId, topicId, args.messages, tgx101Edit, needHideAuthor, needRemoveCaptions, sendOptions, functions))
          return false;
        break;
      }
      case MODE_GAME: {
        functions.add(new TdApi.SendMessage(chatId, topicId, null, sendOptions, null, new TdApi.InputMessageForwarded(args.botMessage.chatId, args.botMessage.id, args.withUserScore, false, 0, null)));
        break;
      }
      case MODE_FILES  : {
        List<TdApi.InputMessageContent> contents = new ArrayList<>(args.files.length);
        for (FileInfo fileInfo : args.files) {
          TdApi.InputMessageDocument document = new TdApi.InputMessageDocument(new TdApi.InputDocument(TD.createInputFile(fileInfo.path), null, false), null);
          contents.add(document);
        }
        TdApi.Function<?> function;
        if (contents.size() == 1) {
          function = new TdApi.SendMessage(chatId, topicId, null, sendOptions, null, contents.get(0));
        } else {
          function = new TdApi.SendMessageAlbum(chatId, topicId, null, sendOptions, contents.toArray(new TdApi.InputMessageContent[0]));
        }
        functions.add(function);
        break;
      }
      case MODE_CONTACT: {
        functions.add(new TdApi.SendMessage(chatId, topicId, null, sendOptions, null, new TdApi.InputMessageContact(new TdApi.Contact(args.contactUser.phoneNumber, args.contactUser.firstName, args.contactUser.lastName, null, args.botUserId))));
        break;
      }
      case MODE_STICKER: {
        functions.add(new TdApi.SendMessage(chatId, topicId, null, sendOptions, null, new TdApi.InputMessageSticker(new TdApi.InputSticker(new TdApi.InputFileId(args.sticker.sticker.id), null, 0, 0), null)));
        break;
      }
      case MODE_CUSTOM: {
        args.customDelegate.generateFunctionsForChat(chatId, topicId, chat, sendOptions, functions);
        break;
      }
      case MODE_CUSTOM_CONTENT: {
        functions.addAll(TD.sendMessageText(chatId, topicId, null, sendOptions, args.customContent, tdlib.maxMessageTextLength()));
        break;
      }
      case MODE_TELEGRAM_FILES: {
        TdApi.FormattedText formattedCaption = StringUtils.isEmpty(args.telegramCaption) ? null : TD.newText(args.telegramCaption);
        TdApi.FormattedText messageCaption = formattedCaption != null && formattedCaption.text.codePointCount(0, formattedCaption.text.length()) <= tdlib.maxCaptionLength() ? formattedCaption : null;
        boolean showCaptionAboveMedia = false; // TODO?
        if (formattedCaption != null && messageCaption == null) {
          functions.addAll(TD.sendMessageText(chatId, topicId, null, sendOptions, new TdApi.InputMessageText(formattedCaption, null, false), tdlib.maxMessageTextLength()));
        }
        for (MediaItem item : args.telegramFiles) {
          boolean last = item == args.telegramFiles[args.telegramFiles.length - 1];
          TdApi.InputMessageContent content = item.createShareContent(last ? messageCaption : null, last && showCaptionAboveMedia);
          if (content == null)
            return false;
          functions.add(new TdApi.SendMessage(chatId, topicId, null, sendOptions, null, content));
        }
        break;
      }
      default:
        return false;
    }
    return true;
  }

  private boolean tgx101Leaving;

  /** something is ticked and not sent: a close by the hand asks first */
  private boolean tgx101NeedsCloseConfirm () {
    // (user 2026-12-18 «вышел из меню поделиться — окна предупреждения не было»; a share from another app, 1 chat ticked):
    // asked before for forwarded messages only — any share with chats ticked asks now
    return selectedChats.size() > 0 && !isSent && !tgx101Leaving && !isDestroyed();
  }

  private boolean tgx101Asking;

  private void tgx101AskClose (Runnable proceed) {
    if (tgx101Asking) return;
    tgx101Asking = true;
    List<TGFoundChat> chats = new ArrayList<>();
    for (int i = 0; i < selectedChatIds.size(); i++) {
      TGFoundChat chat = selectedChats.get(selectedChatIds.get(i));
      if (chat != null) chats.add(chat);
    }
    // (user 2026-12-17 «если я остаюсь, то клавиатура должна оставаться на месте»): the keyboard is not taken away for the
    // question; if the system hides it under the card, «Stay» (or a tap past the card) brings it back to the same field
    final android.widget.EditText typing = context().isKeyboardVisible()
      ? (tgx101BSearch && tgx101BEdit != null && tgx101BEdit.hasFocus() ? tgx101BEdit : inputView != null && inputView.hasFocus() ? inputView : null)
      : null;
    // (user 2026-12-17 «окно не подходит — затемнение всего экрана и окно по центру, как обычное меню из чатов (удалить)»):
    // the centred card of the chat's «Delete», over the whole screen dimmed
    StringBuilder names = new StringBuilder();
    for (int i = 0; i < Math.min(2, chats.size()); i++) {
      if (i > 0) names.append(", ");
      names.append(tgx101TitleOf(chats.get(i), false));
    }
    if (chats.size() > 2) names.append(" ").append(Lang.getString(R.string.Tgx101ShareCloseMore, chats.size() - 2));
    org.thunderdog.challegram.Tgx101Diag.mark("share: asked before closing with " + chats.size() + " chat(s) ticked");
    PopupLayout ask = showOptions(Lang.getString(R.string.Tgx101ShareCloseTitle) + "\n" + names,
      new int[] {R.id.btn_tgx101ShareCloseLeave, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.Tgx101ShareCloseLeave), Lang.getString(R.string.Tgx101ShareCloseStay)},
      new int[] {OptionColor.RED, OptionColor.NORMAL},
      new int[] {R.drawable.baseline_close_24, R.drawable.baseline_check_24},
      (itemView, optionId) -> {
        if (optionId == R.id.btn_tgx101ShareCloseLeave) {
          org.thunderdog.challegram.Tgx101Diag.mark("share: closed without sending");
          tgx101Leaving = true;
          if (popupLayout != null) popupLayout.hideWindow(true);
          proceed.run();
        } else {
          org.thunderdog.challegram.Tgx101Diag.mark("share: stayed");
        }
        return true;
      });
    if (ask != null) {
      ask.tgx101SetKeepsDim(); // the whole screen dimmed under the card, the share window too
      if (typing != null) {
        ask.setDismissListener(popup -> {
          if (tgx101Leaving || isDestroyed() || !androidx.core.view.ViewCompat.isAttachedToWindow(typing)) return;
          typing.requestFocus();
          if (!context().isKeyboardVisible()) Keyboard.show(typing);
        });
      }
    }
    UI.post(() -> tgx101Asking = false, 400);
  }

  /** (user 2026-12-17 «нужно окно подтверждения при нажатии на эту кнопку»): the same centred card as «Delete» */
  private void tgx101AskResetOrder () {
    if (isDestroyed()) return;
    hideSoftwareKeyboard();
    PopupLayout ask = showOptions(Lang.getString(R.string.Tgx101ShareOrderResetTitle),
      new int[] {R.id.btn_tgx101ShareOrderReset, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.Tgx101ShareOrderResetFull), Lang.getString(R.string.Cancel)},
      new int[] {OptionColor.RED, OptionColor.NORMAL},
      new int[] {R.drawable.baseline_history_24, R.drawable.baseline_cancel_24},
      (itemView, optionId) -> {
        if (optionId == R.id.btn_tgx101ShareOrderReset) {
          Tgx101ShareOrder.clearPlaces(tdlib);
          org.thunderdog.challegram.Tgx101Diag.mark("share picker: the order of the first rows reset");
          tgx101SetReorderMode(false);
          UI.showToast(R.string.Tgx101ShareOrderResetDone, Toast.LENGTH_SHORT);
        }
        return true;
      });
    if (ask != null) ask.tgx101SetKeepsDim();
  }

  private void tgx101SetCloseGuard () {
    if (popupLayout == null) return;
    popupLayout.tgx101CloseGuard = proceed -> {
      if (!tgx101NeedsCloseConfirm()) return false;
      tgx101AskClose(() -> {}); // «Close» takes the share window away with the card (a step done)
      return true;
    };
  }

  private void onSent () {
    if (!isSent) {
      isSent = true;
      for (int i = 0; i < selectedChats.size(); i++) {
        Tgx101ShareOrder.recordShare(tdlib, selectedChats.valueAt(i).getChatId()); // TGx101: Share order
      }
      Args args = getArgumentsStrict();
      if (args.after != null) {
        args.after.run();
      }
    }
  }

  private String getShareButtonText () {
    Args args = getArgumentsStrict();
    if (args.copyLinkAction != null) {
      return Lang.getString(args.copyLinkActionNameRes);
    }
    if (!StringUtils.isEmpty(args.shareText) && !StringUtils.isEmpty(args.shareButtonText))
      return args.shareButtonText;
    switch (mode) {
      case MODE_MESSAGES: {
        return Lang.getString(tdlib.isChannel(args.messages[0].chatId) ? R.string.ShareBtnPost : R.string.ShareBtnMessage);
      }
    }
    return Lang.getString(R.string.ShareBtnLink);
  }

  private boolean canShareLink () {
    Args args = getArgumentsStrict();
    if (!StringUtils.isEmpty(args.shareText) || args.copyLinkAction != null)
      return true;
    switch (mode) {
      case MODE_MESSAGES: {
        return canCopyMessageLink();
      }
    }
    return false;
  }

  private void shareLink () {
    if (isSent)
      return;
    Args args = getArgumentsStrict();
    if (args.copyLinkAction != null) {
      args.copyLinkAction.run();
    } else if (!StringUtils.isEmpty(args.shareText)) {
      Intents.shareText(args.shareText);
    } else {
      switch (mode) {
        case MODE_MESSAGES: {
          final String name;
          boolean isUser;
          switch (args.messages[0].senderId.getConstructor()) {
            case TdApi.MessageSenderUser.CONSTRUCTOR:
              name = tdlib.cache().userName(((TdApi.MessageSenderUser) args.messages[0].senderId).userId);
              isUser = true;
              break;
            case TdApi.MessageSenderChat.CONSTRUCTOR:
              name = tdlib.tgx101Real(() -> tdlib.chatTitle(((TdApi.MessageSenderChat) args.messages[0].senderId).chatId));
              isUser = false;
              break;
            default:
              Td.assertMessageSender_439d4c9c();
              throw Td.unsupported(args.messages[0].senderId);
          }
          tdlib.getMessageLink(args.messages[0], args.messages.length > 1, args.messageThreadId != 0, link ->
            Intents.shareText(Lang.getString(args.messageThreadId != 0 && isUser ? R.string.ShareTextComment : isUser || !tdlib.isChannel(args.messages[0].chatId) ? R.string.ShareTextMessage : R.string.ShareTextPost, link.url, name))
          );
          break;
        }
      }
    }

    onSent();
    if (popupLayout != null) {
      popupLayout.hideWindow(true);
    }
  }

  private boolean canCopyMessageLink () {
    Args args = getArgumentsStrict();
    if (args.messages.length == 0)
      return false;
    if (tdlib.canCopyPublicMessageLinks(args.messages[0].chatId)) {
      if (args.messages.length == 1) {
        return true;
      }
      long mediaGroupId = args.messages[0].mediaAlbumId;
      if (mediaGroupId != 0) {
        for (int i = 1; i < args.messages.length; i++) {
          if (mediaGroupId != args.messages[i].mediaAlbumId) {
            return false;
          }
        }
        return true;
      }
    }
    return false;
  }

  private boolean canCopyLink () {
    if (!getArgumentsStrict().allowCopyLink) {
      return false;
    }
    switch (mode) {
      case MODE_MESSAGES: {
        return canCopyMessageLink();
      }
    }
    return false;
  }

  private void copyLink () {
    if (isSent) {
      return;
    }

    Args args = getArgumentsStrict();
    switch (mode) {
      case MODE_MESSAGES:
        tdlib.getMessageLink(args.messages[0], args.messages.length > 1, args.messageThreadId != 0, link -> UI.copyText(link.url, link.isPublic ? R.string.CopiedLink : R.string.CopiedLinkPrivate));
        break;
    }

    onSent();
    if (popupLayout != null) {
      popupLayout.hideWindow(true);
    }
  }

  private @Nullable PopupLayout folderSelectorLayout;

  private static class FolderMenuWrap extends MenuMoreWrap {
    public FolderMenuWrap (Context context) {
      super(context, true);
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      int overrideHeightMeasureSpec;
      int heightSpecMode = MeasureSpec.getMode(heightMeasureSpec);
      if (heightSpecMode == MeasureSpec.UNSPECIFIED) {
        overrideHeightMeasureSpec = heightMeasureSpec;
      } else {
        int heightSpecSize = Math.max(MeasureSpec.getSize(heightMeasureSpec) - Math.round(getTranslationY()), 0);
        overrideHeightMeasureSpec = MeasureSpec.makeMeasureSpec(heightSpecSize, heightSpecMode);
      }
      super.onMeasure(widthMeasureSpec, overrideHeightMeasureSpec);
    }
  }

  private void showFolderSelector () {
    if (headerView == null)
      return;
    FolderMenuWrap menu = new FolderMenuWrap(context);
    menu.init(getThemeListeners(), null);
    // (user 2026-12-17 «все чаты не такие жирные, как остальные иконки»): from the same icon pack as the folders under it
    menu.addItem(0, Lang.getString(R.string.CategoryMain), TD.tgx101Pack(R.drawable.baseline_forum_24), null, v -> {
      PopupLayout popupLayout = PopupLayout.parentOf(v);
      popupLayout.hideWindow(true);
      displayChatList(Lang.getString(R.string.CategoryMain), ChatPosition.CHAT_LIST_MAIN);
    });
    View.OnClickListener onItemClickListener = v -> {
      PopupLayout popupLayout = PopupLayout.parentOf(v);
      popupLayout.hideWindow(true);
      TdApi.ChatFolderInfo chatFolderInfo = (TdApi.ChatFolderInfo) v.getTag();
      displayChatList(TD.toCharSequence(chatFolderInfo.name), new TdApi.ChatListFolder(chatFolderInfo.id));
    };
    for (TdApi.ChatFolderInfo chatFolderInfo : tdlib.chatFolders()) {
      View itemView = menu.addItem(View.NO_ID, TD.toCharSequence(chatFolderInfo.name), TD.findFolderIcon(chatFolderInfo.icon, R.drawable.baseline_folder_24), /* icon */ null, onItemClickListener);
      itemView.setTag(chatFolderInfo);
    }
    menu.setAnchorMode(MenuMoreWrap.ANCHOR_MODE_HEADER);
    menu.setTranslationY(headerView.getTranslationY());
    folderSelectorLayout = new PopupLayout(context);
    folderSelectorLayout.init(!Settings.instance().useEdgeToEdge());
    folderSelectorLayout.setNeedRootInsets();
    folderSelectorLayout.setOverlayStatusBar(true);
    folderSelectorLayout.setDismissListener((popup) -> folderSelectorLayout = null);
    folderSelectorLayout.showMoreView(menu);
  }

  private void tgx101ShowMoreMenu () {
    if (headerView == null) return;
    // (vivo 12:42: the row ran as a marquee): the folders' scrolling menu measures no rows, the plain one fits them
    MenuMoreWrap menu = new MenuMoreWrap(context, false);
    menu.init(getThemeListeners(), null);
    final boolean canPin = TD.isChatListMain(displayingChatList) && !tgx101Pinnable(false).isEmpty();
    if (canPin || (TD.isChatListMain(displayingChatList) && !tgx101Pinnable(true).isEmpty())) {
      menu.addItem(View.NO_ID, Lang.getString(canPin ? R.string.Tgx101SharePin : R.string.Tgx101ShareUnpin), canPin ? R.drawable.deproko_baseline_pin_24 : R.drawable.deproko_baseline_pin_undo_24, null, v -> {
        PopupLayout.parentOf(v).hideWindow(true);
        UI.post(() -> { if (isDestroyed()) return; if (canPin) tgx101PinPicked(); else tgx101UnpinPicked(); }, 180L);
      });
    }
    menu.addItem(View.NO_ID, Lang.getString(R.string.Tgx101ShareOrderChange), R.drawable.baseline_drag_handle_24, null, v -> {
      PopupLayout.parentOf(v).hideWindow(true);
      hideSoftwareKeyboard();
      tgx101SetReorderMode(true);
    });
    if (!Tgx101ShareOrder.places(tdlib).isEmpty()) {
      menu.addItem(View.NO_ID, Lang.getString(R.string.Tgx101ShareOrderResetFull), R.drawable.baseline_history_24, null, v -> {
        PopupLayout.parentOf(v).hideWindow(true);
        UI.post(this::tgx101AskResetOrder, 180L);
      });
    }
    menu.setAnchorMode(MenuMoreWrap.ANCHOR_MODE_RIGHT);
    menu.setTranslationY(headerView.getTranslationY());
    PopupLayout more = new PopupLayout(context);
    more.init(!Settings.instance().useEdgeToEdge());
    more.setNeedRootInsets();
    more.setOverlayStatusBar(true);
    more.showMoreView(menu);
  }

  private void hideFolderSelector () {
    if (folderSelectorLayout != null) {
      folderSelectorLayout.hideWindow(isFocused());
      folderSelectorLayout = null;
    }
  }

  @Override
  public void destroy () {
    if (tgx101ForwardMenu != null) tgx101ForwardMenu.dismiss();
    org.thunderdog.challegram.Tgx101Diag.mark("share picker: closed");
    super.destroy();
    for (TdlibChatListSlice list : listByChatList.values()) {
      list.performDestroy();
    }
    Views.destroyRecyclerView(recyclerView);
    TGLegacyManager.instance().removeEmojiListener(adapter);
    cancelDownloadingFiles();
    context().removeFullScreenView(this, false);
  }

  private void setEmojiShown (boolean emojiShown) {
    if (this.emojiShown != emojiShown) {
      this.emojiShown = emojiShown;
      setTextFormattingLayoutVisible(textInputHasSelection);
      if (inputView != null) {
        inputView.setActionModeVisibility(!textInputHasSelection || !emojiShown);
      }
    }
  }

  /**/

  private boolean textInputHasSelection;
  private boolean textFormattingVisible;

  @Override
  public void onInputSelectionChanged (InputView v, int start, int end) {
    if (textFormattingLayout != null) {
      textFormattingLayout.onInputViewSelectionChanged(start, end);
    }
  }

  @Override
  public void onInputSelectionExistChanged (InputView v, boolean hasSelection) {
    textInputHasSelection = hasSelection;
    if (!emojiShown) {
     emojiButton.setImageResource(getTargetIcon());
    }
  }

  public void onInputSpansChanged (InputView view) {
    if (textFormattingLayout != null) {
      textFormattingLayout.onInputViewSpansChanged();
    }
  }

  private void setTextFormattingLayoutVisible (boolean visible) {
    textFormattingVisible = keyboardFrameLayout != null && keyboardFrameLayout.contentView.setTextFormattingLayoutVisible(visible);
  }

  private void closeTextFormattingKeyboard () {
    if (textFormattingVisible && emojiShown) {
      closeEmojiKeyboard();
    }
  }

  public @DrawableRes int getTargetIcon () {
    return (textInputHasSelection || (textFormattingVisible && emojiShown)) ? R.drawable.baseline_format_text_24 : R.drawable.deproko_baseline_insert_emoticon_26;
  }
}
