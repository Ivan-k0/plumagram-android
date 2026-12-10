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
    if (quote == null || StringUtils.isEmpty(quote.text.trim())) return;
    ShareController c = new ShareController(context.context(), context.tdlib());
    Args args = new Args(quote);
    args.tgx101Quote = true;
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
    void generateFunctionsForChat (long chatId, TdApi.Chat chat, TdApi.MessageSendOptions sendOptions, ArrayList<TdApi.Function<?>> functions);
    CharSequence generateErrorMessageForChat (long chatId);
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
      if (canCopyLink()) {
        header.addButton(menu, R.id.menu_btn_copy, getHeaderIconColorId(), this, R.drawable.baseline_link_24, Screen.dp(49f), R.drawable.bg_btn_header);
      }
      int exportState = getExportContentState();
      if (exportState != EXPORT_NONE) {
        header.addButton(menu, R.id.menu_btn_forward, getHeaderIconColorId(), this, R.drawable.tgx101_share_links_24, Screen.dp(49f), R.drawable.bg_btn_header);
      }
      header.addSearchButton(menu, this, getHeaderIconColorId()).setTouchDownListener((v, e) -> {
        resetTopEnsuredState();
        hideSoftwareKeyboard();
      });
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, this);
    }
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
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
    if (inputView != null && inputView.hasFocus() && context().isKeyboardVisible()) {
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
            author = tdlib.chatTitle(args.messages[0].chatId);
            username = tdlib.chatUsername(args.messages[0].chatId);
            isOutgoing = tdlib.isSelfChat(args.messages[0].chatId);
            isPrivateMedia = isPrivateMedia && !isOutgoing;
          } else {
            author = tdlib.messageAuthor(args.messages[0], false, false);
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
  }

  @Override
  public boolean accept (TdApi.Chat chat) {
    if (tdlib.chatAvailable(chat)) {
      Tdlib.RestrictionStatus restrictionStatus = tdlib.getRestrictionStatus(chat, RightId.SEND_BASIC_MESSAGES);
      return restrictionStatus == null || !restrictionStatus.isGlobal() || tdlib.canSendSendSomeMedia(chat, true);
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
    headerCell.initWithMargin(Screen.dp(56f) * getMenuItemCount(), false);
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
    // rootLayout.addView(contentView);

    RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    params.topMargin = HeaderView.getSize(true);
    if (canShareLink) {
      params.addRule(RelativeLayout.ABOVE, R.id.btn_send);
    }
    recyclerView = new CustomRecyclerView(context) {
      @Override
      public boolean onTouchEvent (MotionEvent e) {
        return !(e.getAction() == MotionEvent.ACTION_DOWN && headerView != null && e.getY() < headerView.getTranslationY() - HeaderView.getSize(true)) && super.onTouchEvent(e);
      }

      @Override
      protected void onLayout (boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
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
    recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_IDLE) {
          setAutoScrollFinished(true);
        } else if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
          resetTopEnsuredState();
          hideSoftwareKeyboard();
        }
      }

      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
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
    recyclerView.setLayoutManager(new RtlGridLayoutManager(context, 4));
    recyclerView.setLayoutParams(params);

    final GridLayoutManager.SpanSizeLookup lookup = new GridLayoutManager.SpanSizeLookup() {
      @Override
      public int getSpanSize (int position) {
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
            if (i <= spanCount) {
              outRect.top = getContentOffset();
            }
          }
          final int itemCount = adapter.getItemCount();
          int addSize = itemCount % spanCount;
          if (addSize == 0)
            addSize = spanCount;
          if (i >= itemCount - addSize) {
            int rowCount = (int) Math.ceil((float) itemCount / (float) spanCount);
            int itemsHeight = rowCount * Screen.dp(86f) + Screen.dp(HORIZONTAL_PADDING_SIZE) + Screen.dp(VERTICAL_PADDING_SIZE);
            outRect.bottom = Math.max(0, getValue().getMeasuredHeight() == 0 ? Screen.currentHeight() : getValue().getMeasuredHeight() - HeaderView.getSize(true) - itemsHeight - (canShareLink ? Screen.dp(56f) + extraBottomInset : 0));
          }
        }
      }
    });

    ((GridLayoutManager) recyclerView.getLayoutManager()).setSpanSizeLookup(lookup);

    contentView.addView(recyclerView);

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
        if (selectedChats.size() != 1) return null;
        items = new ArrayList<>(2);
        long chatId = selectedChats.valueAt(0).getChatId();
        long userId = ChatId.isUserChat(chatId) && !tdlib.isSelfChat(chatId) ? tdlib.chatUserId(chatId) : 0;
        if (userId != 0 && !tdlib.isBotChat(chatId)) {
          items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendOnceOnline, Lang.getString(R.string.SendOnceOnline), R.drawable.baseline_visibility_24).bindToLastSeenAvailability(tdlib, userId));
        }
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendAndOpen, Lang.getString(R.string.SendAndOpen), R.drawable.baseline_forward_24));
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
          items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendScheduled, Lang.getString(R.string.SendSchedule), R.drawable.baseline_date_range_24));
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
    inputView.setInputListener(new InputView.InputListener() {
      @Override
      public void onInputChanged (InputView v, String input) {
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
    inputView.setPadding(Screen.dp(60f), Screen.dp(12f), Screen.dp(55f), Screen.dp(12f));
    inputView.setHintTextColor(Theme.textPlaceholderColor());
    addThemeHintTextColorListener(inputView, ColorId.textPlaceholder);
    ViewSupport.setThemedBackground(inputView, ColorId.filling, this);
    inputView.setHighlightColor(Theme.fillingTextSelectionColor());
    addThemeHighlightColorListener(inputView, ColorId.textSelectionHighlight);
    inputView.setMinimumHeight(Screen.dp(48f));
    inputView.setHint(Lang.getString(R.string.AddComment));
    inputView.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    inputView.setInputType(inputView.getInputType() | EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES | EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE);
    inputView.setSingleLine(false);
    inputView.setMaxLines(4);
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

    okButton = new CustomImageView(context);
    okButton.setId(R.id.btn_done);
    okButton.setScaleType(ImageView.ScaleType.CENTER);
    okButton.setImageResource(R.drawable.deproko_baseline_send_24);
    okButton.setColorFilter(Theme.chatSendButtonColor());
    addThemeFilterListener(okButton, ColorId.chatSendButton);
    okButton.setVisibility(View.INVISIBLE);
    okButton.setOnClickListener(this);
    okButton.setLayoutParams(params);
    contentView.addView(okButton);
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
      protected void setChatData (ListItem item, VerticalChatView chatView) {
        TGFoundChat chat = (TGFoundChat) item.getData();
        chatView.setPreviewActionListProvider(TD.isChatListMain(displayingChatList) ? null : ShareController.this); // TGx101 (user 2026-12-04): a hold moves the chat, no preview
        chatView.setChat(chat);
        if (TD.isChatListMain(displayingChatList)) chatView.setPreviewChatId(null, 0, (TdApi.Message[]) null); // the hold is the drag's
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
    wrapView.addView(fixView);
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

    // Load message properties

    reloadMessageProperties(null);

    // Load chats

    if (TD.isChatListMain(displayingChatList)) {
      // TGx101: Saved Messages, two rows of private chats you share with most, then chats you share with most
      Tgx101ShareOrder.load(tdlib, calculateSpanCount() * 2 - 1, chatIds -> { // Saved Messages + private chats = two rows
        if (!isDestroyed()) {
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
    final boolean tgx101CanPin = TD.isChatListMain(displayingChatList) && chat.getChatId() != 0 && !tdlib.isSelfChat(chat.getChatId());
    final boolean tgx101Pinned = tgx101CanPin && Tgx101ShareOrder.isPinned(tdlib, chat.getChatId());
    if (tgx101CanPin) {
      // TGx101: the first two rows of the Share sheet are the user's choice (user 2026-10-03)
      items.add(new BaseView.ActionItem(R.id.btn_tgx101SharePin, R.drawable.deproko_baseline_pin_24, Lang.getString(tgx101Pinned ? R.string.Tgx101ShareUnpin : R.string.Tgx101SharePin)));
    }

    return new ForceTouchView.ActionListener() {
      @Override
      public void onForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) {
        if (actionId == R.id.btn_tgx101SharePin) {
          int limit = calculateSpanCount() * 2 - 1; // two rows, Saved Messages first
          if (Tgx101ShareOrder.setPinned(tdlib, chat.getChatId(), !tgx101Pinned, limit)) {
            UI.showToast(tgx101Pinned ? R.string.Tgx101ShareUnpinned : R.string.Tgx101SharePinned, Toast.LENGTH_SHORT);
          } else {
            UI.showToast(R.string.Tgx101SharePinFull, Toast.LENGTH_SHORT);
          }
          return;
        }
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

        toggleChecked(v, chat, isChecked ->
          ((VerticalChatView) v).setIsChecked(isChecked, true)
        );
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
    int i = adapter.indexOfViewByLongId(chat.getAnyId());
    if (i != -1) {
      View itemView = recyclerView.getLayoutManager().findViewByPosition(i);
      if (itemView != null) {
        ((VerticalChatView) itemView).setIsChecked(true, false);
      } else {
        adapter.notifyItemChanged(i);
      }
    }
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
    if (headerView != null) {
      headerView.setTranslationY(top);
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
      } else if (autoScrollFinished && top > 0 && inSearchMode() && getSearchTransformFactor() == 1f) {
        recyclerView.scrollBy(0, top);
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

  @Nullable
  private View findVisibleChatView (long chatId) {
    int i = adapter.indexOfViewByLongId(chatId);
    if (i != -1) {
      int firstVisiblePosition = ((LinearLayoutManager) recyclerView.getLayoutManager()).findFirstVisibleItemPosition();
      int lastVisiblePosition = ((LinearLayoutManager) recyclerView.getLayoutManager()).findLastVisibleItemPosition();
      if (i >= firstVisiblePosition && i <= lastVisiblePosition) {
        return recyclerView.getLayoutManager().findViewByPosition(i);
      }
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

  private boolean toggleChecked (View view, TGFoundChat chat, RunnableBool after) {
    return toggleCheckedImpl(view, chat, after, true);
  }

  private final LongSet lockedChatIds = new LongSet();

  private boolean toggleCheckedImpl (View view, TGFoundChat chat, @Nullable RunnableBool after, boolean performAsyncChecks) {
    long chatId = chat.getAnyId();
    if (lockedChatIds.has(chatId)) {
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
      }
    }

    if (result) {
      selectedChats.put(chatId, chat);
      selectedChatIds.append(chatId);
      hasSelectedAnything = true;
    } else {
      selectedChats.remove(chatId);
      selectedChatIds.remove(chatId);
    }
    checkAbilityToSend();
    updateHeader();
    if (after != null) {
      after.runWithBool(result);
    }
    return result;
  }

  private void updateHeader () {
    if (selectedChats.size() == 0) {
      headerCell.setSubtitle(Lang.lowercase(Lang.getString(R.string.SelectChats)));
    } else if (selectedChats.size() == 1) {
      headerCell.setSubtitle(selectedChats.valueAt(0).getFullTitle());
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
          names.add(chat.getSingleLineTitle().toString());
        }
        count++;
      }
      headerCell.setSubtitle(Lang.pluralChatTitles(names, others));
    }
  }

  private static final boolean OPEN_KEYBOARD_WITH_AUTOSCROLL = false;
  private boolean sendOnKeyboardClose;
  private TdApi.MessageSendOptions sendOnKeyboardCloseSendOptions;
  private boolean sendOnKeyboardCloseGoToChat;

  private void performSend (boolean needHideKeyboard, TdApi.MessageSendOptions finalSendOptions, boolean forceGoToChat) {
    org.thunderdog.challegram.Tgx101Diag.mark("share picker: send (hide keyboard " + needHideKeyboard + ", go to chat " + forceGoToChat + ")");
    if (needHideKeyboard) {
      if (!sendOnKeyboardClose) {
        sendOnKeyboardClose = true;
        sendOnKeyboardCloseSendOptions = finalSendOptions;
        sendOnKeyboardCloseGoToChat = forceGoToChat;
        hideSoftwareKeyboard();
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
      processEmojiClick();
    } else {
      ListItem item = (ListItem) v.getTag();
      TGFoundChat chat = (TGFoundChat) item.getData();
      final int itemId = item.getId();
      if (itemId == R.id.chat) {
        if (autoScrollFinished) {
          if (!processSingleTap(chat)) {
            toggleChecked(v, chat, isChecked ->
              ((VerticalChatView) v).setIsChecked(isChecked, true)
            );
          }
        }
      } else if (itemId == R.id.search_chat) {
        if (!processSingleTap(chat)) {
          toggleChecked(v, chat, isChecked ->
            ((VerticalChatView) v).setIsChecked(isChecked, true)
          );
          closeSearchMode(null);
        }
      }
    }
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
    recyclerView.smoothScrollBy(0, y);
  }

  @Override
  protected Interpolator getSearchTransformInterpolator () {
    return AnimatorUtils.DECELERATE_INTERPOLATOR;
  }

  @Override
  protected long getSearchTransformDuration () {
    return 220l;
  }

  private int calculateSpanCount () {
    if (UI.isLandscape()) {
      int itemWidth = Screen.smallestSide() / 4;
      return Screen.currentWidth() / itemWidth;
    } else {
      return 4;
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

  private boolean tgx101OnPull (RecyclerView rv, MotionEvent e) {
    View root = getValue();
    if (root == null || popupLayout == null) return false;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        tgx101PullStartY = tgx101PullLastY = e.getRawY();
        tgx101PullLastT = e.getEventTime();
        tgx101PullSpeed = 0f;
        tgx101Pulling = tgx101PullChecked = false;
        root.animate().cancel();
        return false;
      case MotionEvent.ACTION_MOVE: {
        float y = e.getRawY();
        long dt = Math.max(1, e.getEventTime() - tgx101PullLastT);
        tgx101PullSpeed = tgx101PullSpeed * .4f + (y - tgx101PullLastY) / dt * .6f;
        tgx101PullLastY = y;
        tgx101PullLastT = e.getEventTime();
        if (!tgx101Pulling) {
          if (tgx101PullChecked) return false;
          float dy = y - tgx101PullStartY;
          if (Math.abs(dy) < Screen.getTouchSlop()) return false;
          tgx101PullChecked = true;
          if (dy <= 0 || rv.canScrollVertically(-1) || inSearchMode()) return false;
          tgx101Pulling = true;
          tgx101PullStartY = y;
          rv.stopScroll();
          if (rv.getParent() != null) rv.getParent().requestDisallowInterceptTouchEvent(true);
          org.thunderdog.challegram.Tgx101Diag.mark("share picker: pulled down");
        }
        root.setTranslationY(Math.max(0f, y - tgx101PullStartY));
        return true;
      }
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL: {
        if (!tgx101Pulling) return false;
        tgx101Pulling = false;
        float by = root.getTranslationY();
        float speedDp = tgx101PullSpeed * 1000f / Screen.density(); // dp/s
        boolean away = e.getActionMasked() == MotionEvent.ACTION_UP && (by > root.getHeight() * .22f || (speedDp > 900f && by > Screen.dp(40f)));
        org.thunderdog.challegram.Tgx101Diag.mark("share picker: pull let go at " + Math.round(by / Screen.density()) + " dp, " + Math.round(speedDp) + " dp/s → " + (away ? "closes" : "back"));
        float scale = Math.max(.1f, U.getAnimationScale(context()));
        if (away) {
          // slides on at the finger's pace (never slower than a calm close), then the window goes
          float left = root.getHeight() - by;
          float pxPerMs = Math.max(tgx101PullSpeed, root.getHeight() / 320f);
          long duration = (long) (Math.max(120f, Math.min(320f, left / pxPerMs)) / scale);
          root.animate().translationY(root.getHeight()).setDuration(duration)
            .setInterpolator(new android.view.animation.DecelerateInterpolator(1.2f))
            .withEndAction(() -> {
              if (popupLayout != null) popupLayout.hideWindow(false);
            }).start();
        } else {
          root.animate().translationY(0f).setDuration((long) (260 / scale))
            .setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.2f, 0f, 0f, 1f)).start();
        }
        return true;
      }
    }
    return tgx101Pulling;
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
    super.onEnterSearchMode();
    final int top = getTopEdge();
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
      org.thunderdog.challegram.Tgx101Diag.mark("share search: rise " + top + "px, scrollable " + range + "px, extra room " + tgx101SearchExtraPadding + "px");
      // user 2026-10-07 «окно должно выезжать вместе с клавиатурой, как в официальном»: the keyboard opens right away and
      // the sheet rises frame by frame with its animation (Android 11+); otherwise — the old own animation
      if (tgx101RideIme(top, true)) {
        Keyboard.show(getSearchHeaderView(headerView).editView());
      } else {
        smoothScrollBy(top);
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
        if (tgx101ImeActive && tgx101ImeAnimation != null && running.contains((android.view.WindowInsetsAnimation) tgx101ImeAnimation)) {
          tgx101ImeStep(((android.view.WindowInsetsAnimation) tgx101ImeAnimation).getInterpolatedFraction());
        }
        return insets;
      }

      @Override
      public void onEnd (@NonNull android.view.WindowInsetsAnimation animation) {
        if (animation == tgx101RunningIme) tgx101RunningIme = null;
        if (animation == tgx101ImeAnimation) {
          tgx101ImeStep(1f);
          tgx101ImeActive = false;
          tgx101ImeAnimation = null;
          setAutoScrollFinished(true);
        }
      }
    });
  }

  @Override
  protected void onLeaveSearchMode () {
    super.onLeaveSearchMode();
    if (tgx101SearchExtraPadding != 0) {
      tgx101SearchExtraPadding = 0;
      recyclerView.setPadding(0, 0, 0, tgx101InsetBottom);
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
    if (!tgx101RideIme(top - contentOffset, false)) {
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

  @Override
  protected void updateSearchMode (boolean inSearch) {
    if (!inSearch || getTopEdge() == 0) {
      super.updateSearchMode(inSearch);
      needUpdateSearchMode = false;
    } else {
      needUpdateSearchMode = true;
    }
  }

  @Override
  protected void applySearchTransformFactor (float factor, boolean isOpening) {
    super.applySearchTransformFactor(factor, isOpening);
    setSmoothScrollFactor(isOpening ? factor : 1f - factor);
    setScrollLocked(factor == 1f);
    if (!Settings.instance().useEdgeToEdge()) {
      popupLayout.setIgnoreBottom(factor != 0f);
    }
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
    return headerView != null && y < headerView.getTranslationY() - HeaderView.getSize(true);
  }

  private PopupLayout popupLayout;

  public void show () {
    show(false);
  }

  public void show (boolean overlayStatusBar) {
    org.thunderdog.challegram.Tgx101Diag.mark("share picker: open (overlay status bar " + overlayStatusBar + ")");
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
    popupLayout.setTouchProvider(this);
    popupLayout.setIgnoreHorizontal();
    popupLayout.tgx101SetKeepsDim(); // TGx101 (user 2026-12-01 11:53): a tap beside it on the chats must not be taken for one on them
    getValue();
    context().addFullScreenView(this, false);
  }

  @Override
  public void dispatchSystemInsets (View parentView, ViewGroup.MarginLayoutParams originalParams, Rect legacyInsets, Rect insets, Rect insetsWithoutIme, Rect systemInsets, Rect systemInsetsWithoutIme, boolean fitsSystemWindows) {
    super.dispatchSystemInsets(parentView, originalParams, legacyInsets, insets, insetsWithoutIme, systemInsets, systemInsetsWithoutIme, fitsSystemWindows);
    originalParams.bottomMargin = 0;
    tgx101InsetBottom = insets.bottom;
    recyclerView.setPadding(0, 0, 0, insets.bottom + tgx101SearchExtraPadding);
    setBottomInset(insets.bottom, insetsWithoutIme.bottom);
  }

  @Override
  protected boolean useDropShadow () {
    return false;
  }

  private boolean openLaunched;

  private void launchOpenAnimation () {
    if (!openLaunched) {
      openLaunched = true;
      popupLayout.showSimplePopupView(getValue(), calculateTotalHeight());
    }
  }

  private int getTargetHeight () {
    return Screen.currentHeight(); // UI.getContext(getContext()).getNavigation().getWrap().getMeasuredHeight();
  }

  private int getContentOffset () {
    return getTargetHeight() / 2 - HeaderView.getSize(true) - (isExpanded ? calculateMovementDistance() : 0) + (canShareLink ? 0 : tgx101SendHeight() / 2 + extraBottomInset);
  }

  private int calculateTotalHeight () {
    return getTargetHeight() - (getContentOffset() + HeaderView.getTopOffset());
  }

  @Override
  public int getCurrentPopupHeight () {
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
  // those five rows stay in that order next times

  private int tgx101DragLimit () {
    return calculateSpanCount() * 5;
  }

  private boolean tgx101CanDrag () {
    return TD.isChatListMain(displayingChatList) && tgx101Ordered && !inSearchMode();
  }

  private final Runnable dropAnimator = () -> {
    if (recyclerView != null) recyclerView.setItemAnimator(null);
  };

  private void tgx101AttachDrag () {
    new androidx.recyclerview.widget.ItemTouchHelper(new androidx.recyclerview.widget.ItemTouchHelper.Callback() {
      private boolean moved;

      @Override
      public int getMovementFlags (@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder holder) {
        int at = holder.getBindingAdapterPosition();
        if (!tgx101CanDrag() || at < 0 || at >= tgx101DragLimit() || !(adapter.getItems().get(at).getData() instanceof TGFoundChat)) return 0;
        int all = androidx.recyclerview.widget.ItemTouchHelper.UP | androidx.recyclerview.widget.ItemTouchHelper.DOWN | androidx.recyclerview.widget.ItemTouchHelper.LEFT | androidx.recyclerview.widget.ItemTouchHelper.RIGHT;
        return makeMovementFlags(all, 0);
      }

      @Override
      public boolean onMove (@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder from, @NonNull RecyclerView.ViewHolder to) {
        int a = from.getBindingAdapterPosition(), b = to.getBindingAdapterPosition();
        if (a < 0 || b < 0 || b >= tgx101DragLimit() || !(adapter.getItems().get(b).getData() instanceof TGFoundChat)) return false;
        List<TGFoundChat> chats = getChatsByChatList(displayingChatList);
        if (chats != null && a < chats.size() && b < chats.size()) {
          chats.add(b, chats.remove(a));
        }
        adapter.getItems().add(b, adapter.getItems().remove(a));
        adapter.notifyItemMoved(a, b);
        moved = true;
        return true;
      }

      @Override
      public void onSelectedChanged (@Nullable RecyclerView.ViewHolder holder, int state) {
        super.onSelectedChanged(holder, state);
        if (state == androidx.recyclerview.widget.ItemTouchHelper.ACTION_STATE_DRAG && holder != null) {
          moved = false;
          // (user 2026-12-04 «перестановку сделай плавной»): while a chat is carried the others glide to their new places
          // instead of jumping; the list has no animator otherwise
          UI.cancel(dropAnimator);
          androidx.recyclerview.widget.DefaultItemAnimator glide = new androidx.recyclerview.widget.DefaultItemAnimator();
          glide.setMoveDuration(200L);
          glide.setSupportsChangeAnimations(false);
          recyclerView.setItemAnimator(glide);
          holder.itemView.animate().scaleX(1.12f).scaleY(1.12f).setDuration(120).start();
          UI.hapticVibrate(holder.itemView, false);
        }
      }

      @Override
      public void clearView (@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder holder) {
        super.clearView(rv, holder);
        holder.itemView.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
        UI.post(dropAnimator, 260L); // the last glides end first
        if (!moved) return;
        moved = false;
        List<Long> order = new ArrayList<>();
        List<ListItem> items = adapter.getItems();
        for (int i = 0; i < items.size() && order.size() < tgx101DragLimit(); i++) {
          Object data = items.get(i).getData();
          if (data instanceof TGFoundChat && ((TGFoundChat) data).getChatId() != 0) order.add(((TGFoundChat) data).getChatId());
        }
        Tgx101ShareOrder.setOrder(tdlib, order);
        recyclerView.invalidateItemDecorations();
        org.thunderdog.challegram.Tgx101Diag.mark("share picker: order of the first rows set, " + order.size() + " chats");
      }

      @Override
      public void onSwiped (@NonNull RecyclerView.ViewHolder holder, int direction) { }

      @Override
      public boolean isLongPressDragEnabled () {
        return true;
      }
    }).attachToRecyclerView(recyclerView);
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
  }

  private void displayChats (TdApi.ChatList chatList, List<TGFoundChat> chats) {
    List<TGFoundChat> displayingChats = getChatsByChatList(chatList);
    if (displayingChats == null) {
      bindChatsToChatList(chatList, chats);
    } else {
      ArrayUtils.ensureCapacity(displayingChats, displayingChats.size() + chats.size());
      displayingChats.addAll(chats);
    }

    if (isDisplayingChatList(chatList)) {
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
    return new ListItem(ListItem.TYPE_PADDING, android.R.id.empty).setHeight(Screen.dp(86f) + Screen.dp(VERTICAL_PADDING_SIZE));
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
      if (!canShareLink) {
        bottomShadow.setAlpha(expandFactor >= .2f ? 1f : expandFactor / .2f);
      }
      if (sendHint != null) {
        sendHint.reposition();
      }
    }
  }

  private void checkCommentPosition () {
    if (bottomWrap != null) {
      float y = (float) calculateMovementDistance() * (1f - expandFactor) - getKeyboardOffset();
      bottomWrap.setTranslationY(y);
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
      okButton.setTranslationY(y);
      emojiButton.setTranslationY(y);
    }
  }

  private boolean needBottomOffset () {
    return isSendHidden && extraBottomInset > extraBottomInsetWithoutIme;
  }

  @Override
  public boolean supportsBottomInset () {
    return true;
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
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
      return super.onKeyboardStateChanged(visible);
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
    return Screen.dp(tgx101KeepBottom() ? 50f : 56f);
  }

  private boolean tgx101KeepBottom () {
    return !canShareLink;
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
    final int selectedCount = selectedChats.size();
    final boolean isReady = selectedCount > 0;

    if (canShareLink) {
      sendButton.setIsReady(isReady, true);
    }
    if (tgx101KeepBottom()) {
      tgx101UpdateSendEnabled();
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
      this.isKeyboardReallyVisible = isVisible;
      if (isVisible) {
        ensureTopPosition();
      } else if (!sendOnKeyboardClose) { // (user video 2026-10-28 20:06): sending, the sheet goes down from where it is, not from the middle it was put back to in one frame
        restoreEnsuredTopPosition();
      }
      setSendButtonHidden(isVisible);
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

  private void tgx101AddOptionsRow (Context context) {
    if (mode != MODE_MESSAGES) return;
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(12f), Screen.dp(8f), Screen.dp(12f), Screen.dp(2f));
    ViewSupport.setThemedBackground(row, ColorId.filling, this);
    row.setClickable(true); // (user 2026-10-20) a tap between the buttons closed the whole window
    row.setClipChildren(false); // the chips' corner tick reaches over their top edge (variant В)
    row.setClipToPadding(false);
    tgx101NoName = tgx101Chip(context, R.string.Tgx101ForwardNoName, v -> {
      needHideAuthor = !needHideAuthor;
      Settings.instance().pmc().putBoolean("tgx101_fwd_no_name", needHideAuthor);
      tgx101UpdateOptionsRow();
    });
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
        showDateTimePicker(Lang.getString(self ? R.string.SendReminder : R.string.SendSchedule),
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
    tgx101OptionsRow = row;
    // (user 2026-10-20, mockup «Пересылка: кнопка Отправить», variant 1): the options go over the comment field — the field
    // stands between them and «Send», which was easy to hit by mistake right under the options
    bottomWrap.addView(row, Math.max(0, bottomWrap.indexOfChild(inputView)), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    tgx101UpdateOptionsRow();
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
  private static View.OnClickListener tgx101Tick (View.OnClickListener click) {
    return v -> {
      v.performHapticFeedback(android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP ? android.view.HapticFeedbackConstants.CLOCK_TICK : android.view.HapticFeedbackConstants.KEYBOARD_TAP);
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
    d.setCornerRadius(Screen.dp(16f));
    return d;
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
    tgx101StyleChip(tgx101NoName, canCopy, needHideAuthor, R.string.Tgx101ForwardNoName, accent, plain, on, off);
    tgx101StyleChip(tgx101NoCaptions, canCopy && canDropCaptions, needRemoveCaptions, R.string.Tgx101ForwardNoCaptions, accent, plain, on, off);
    tgx101CanSilent = canSilent;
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
      boolean messageReplyIncluded = false;
      if (mode == MODE_TEXT && args.tgx101Quote) {
        functions.addAll(TD.sendMessageText(chatId, null, null, sendOptions, new TdApi.InputMessageText(tgx101QuoteWithComment(args.text, hasComment ? comment : null), null, false), tdlib.maxMessageTextLength()));
        continue;
      }
      if (hasComment && args.tgx101CommentSink != null) {
        // TGx101 (user video 2026-10-27 14:56 «текст отправляется отдельно от файла»): a video shared into the app opens
        // our preview first — the comment typed in the picker becomes its caption there, it isn't sent on its own
        args.tgx101CommentSink.runWithData(comment);
      } else if (hasComment) {
        TdApi.InputMessageReplyToMessage replyTo = null;
        if (Config.FORCE_REPLY_WHEN_FORWARDING_WITH_COMMENT && !args.disallowReply && !ChatId.isSecret(chatId) && mode == MODE_MESSAGES && !(needHideAuthor || needRemoveCaptions) && args.messages[0].chatId != chatId) {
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
        functions.addAll(TD.sendMessageText(chatId, null, replyTo, sendOptions, new TdApi.InputMessageText(comment, null, false), tdlib.maxMessageTextLength()));
      }
      switch (mode) {
        case MODE_TEXT: {
          functions.addAll(TD.sendMessageText(chatId, null, null, sendOptions, new TdApi.InputMessageText(args.text, null, false), tdlib.maxMessageTextLength()));
          break;
        }
        case MODE_MESSAGES: {
          if (!messageReplyIncluded && !TD.forwardMessages(chatId, null, args.messages, needHideAuthor, needRemoveCaptions, sendOptions, functions))
            return;
          break;
        }
        case MODE_GAME: {
          functions.add(new TdApi.SendMessage(chatId, null, null, sendOptions, null, new TdApi.InputMessageForwarded(args.botMessage.chatId, args.botMessage.id, args.withUserScore, false, 0, null)));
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
            function = new TdApi.SendMessage(chatId, null, null, sendOptions, null, contents.get(0));
          } else {
            function = new TdApi.SendMessageAlbum(chatId, null, null, sendOptions, contents.toArray(new TdApi.InputMessageContent[0]));
          }
          functions.add(function);
          break;
        }
        case MODE_CONTACT: {
          functions.add(new TdApi.SendMessage(chatId, null, null, sendOptions, null, new TdApi.InputMessageContact(new TdApi.Contact(args.contactUser.phoneNumber, args.contactUser.firstName, args.contactUser.lastName, null, args.botUserId))));
          break;
        }
        case MODE_STICKER: {
          functions.add(new TdApi.SendMessage(chatId, null, null, sendOptions, null, new TdApi.InputMessageSticker(new TdApi.InputSticker(new TdApi.InputFileId(args.sticker.sticker.id), null, 0, 0), null)));
          break;
        }
        case MODE_CUSTOM: {
          args.customDelegate.generateFunctionsForChat(chatId, chat, sendOptions, functions);
          break;
        }
        case MODE_CUSTOM_CONTENT: {
          functions.addAll(TD.sendMessageText(chatId, null, null, sendOptions, args.customContent, tdlib.maxMessageTextLength()));
          break;
        }
        case MODE_TELEGRAM_FILES: {
          TdApi.FormattedText formattedCaption = StringUtils.isEmpty(args.telegramCaption) ? null : TD.newText(args.telegramCaption);
          TdApi.FormattedText messageCaption = formattedCaption != null && formattedCaption.text.codePointCount(0, formattedCaption.text.length()) <= tdlib.maxCaptionLength() ? formattedCaption : null;
          boolean showCaptionAboveMedia = false; // TODO?
          if (formattedCaption != null && messageCaption == null) {
            functions.addAll(TD.sendMessageText(chatId, null, null, sendOptions, new TdApi.InputMessageText(formattedCaption, null, false), tdlib.maxMessageTextLength()));
          }
          for (MediaItem item : args.telegramFiles) {
            boolean last = item == args.telegramFiles[args.telegramFiles.length - 1];
            TdApi.InputMessageContent content = item.createShareContent(last ? messageCaption : null, last && showCaptionAboveMedia);
            if (content == null)
              return;
            functions.add(new TdApi.SendMessage(chatId, null, null, sendOptions, null, content));
          }
          break;
        }
        default:
          return;
      }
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
      if (!(c instanceof MessagesController && ((MessagesController) c).compareChat(selectedChats.valueAt(0).getAnyId(), (TdApi.MessageTopic) null))) {
        // TGx101 (user 2026-12-07 «делюсь файлом… открывается чат куда ушло сообщение… свайп назад или жест возвращает к
        // предыдущему месту где я был»): the chat opens over where the person was — before, the stack was replaced by
        // «chat list → that chat» and Back went to the list
        // A group with topics opens as its feed (where the message is seen), not as its list of topics over the chat
        UI.post(() -> {
          org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters open = new org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters().keepStack();
          open.tgx101IgnoreTopics = true;
          MessagesController.tgx101NoTopicsUnderChatId = selectedChats.valueAt(0).getAnyId();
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

    popupLayout.hideWindow(true);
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
              name = tdlib.chatTitle(((TdApi.MessageSenderChat) args.messages[0].senderId).chatId);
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
    menu.addItem(0, Lang.getString(R.string.CategoryMain), R.drawable.baseline_forum_24, null, v -> {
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

  private void hideFolderSelector () {
    if (folderSelectorLayout != null) {
      folderSelectorLayout.hideWindow(isFocused());
      folderSelectorLayout = null;
    }
  }

  @Override
  public void destroy () {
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
