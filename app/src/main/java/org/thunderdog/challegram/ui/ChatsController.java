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
 * File created on 23/04/2015 at 18:34
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.os.Looper;
import android.os.SystemClock;
import android.text.SpannableStringBuilder;
import android.util.SparseIntArray;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;
import androidx.collection.LongSparseArray;
import androidx.core.os.CancellationSignal;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.attach.CustomItemAnimator;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.component.dialogs.ChatView;
import org.thunderdog.challegram.component.dialogs.ChatsAdapter;
import org.thunderdog.challegram.component.dialogs.ChatsViewHolder;
import org.thunderdog.challegram.component.dialogs.SearchManager;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.AvatarPlaceholder;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGChat;
import org.thunderdog.challegram.data.TGFoundChat;
import org.thunderdog.challegram.helper.LiveLocationHelper;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.ContentFrameLayout;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.RecyclerViewProvider;
import org.thunderdog.challegram.navigation.SelectDelegate;
import org.thunderdog.challegram.navigation.SettingsWrapBuilder;
import org.thunderdog.challegram.navigation.TelegramViewController;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.navigation.ViewPagerController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.ChatFilter;
import org.thunderdog.challegram.telegram.ChatFolderListener;
import org.thunderdog.challegram.telegram.ChatListListener;
import org.thunderdog.challegram.telegram.ChatListener;
import org.thunderdog.challegram.telegram.ConnectionListener;
import org.thunderdog.challegram.telegram.ConnectionState;
import org.thunderdog.challegram.telegram.CounterChangeListener;
import org.thunderdog.challegram.telegram.DateChangeListener;
import org.thunderdog.challegram.telegram.MessageEditListener;
import org.thunderdog.challegram.telegram.MessageListener;
import org.thunderdog.challegram.telegram.NotificationSettingsListener;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibChatList;
import org.thunderdog.challegram.telegram.TdlibChatListSlice;
import org.thunderdog.challegram.telegram.TdlibContactManager;
import org.thunderdog.challegram.telegram.TdlibCounter;
import org.thunderdog.challegram.telegram.TdlibMessageViewer;
import org.thunderdog.challegram.telegram.TdlibSettingsManager;
import org.thunderdog.challegram.telegram.TdlibThread;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Test;
import org.thunderdog.challegram.util.Poller;
import org.thunderdog.challegram.util.RateLimiter;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.v.ChatsRecyclerView;
import org.thunderdog.challegram.widget.BaseView;
import org.thunderdog.challegram.widget.ForceTouchView;
import org.thunderdog.challegram.widget.JoinedUsersView;
import org.thunderdog.challegram.widget.ProgressComponentView;
import org.thunderdog.challegram.widget.ShadowView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.Filter;
import me.vkryl.core.lambda.RunnableBool;
import me.vkryl.core.lambda.RunnableInt;
import tgx.td.ChatId;
import tgx.td.ChatPosition;
import tgx.td.Td;

public class ChatsController extends TelegramViewController<ChatsController.Arguments> implements Menu,
  View.OnClickListener, View.OnLongClickListener, ChatsRecyclerView.LoadMoreCallback,
  ChatListener, ConnectionListener, MessageListener, MessageEditListener, NotificationSettingsListener,
  TdlibCache.SupergroupDataChangeListener, TdlibCache.BasicGroupDataChangeListener, TdlibCache.UserDataChangeListener, TdlibCache.SecretChatDataChangeListener,
  ChatListListener, org.thunderdog.challegram.telegram.TdlibOptionListener,
  RecyclerViewProvider,
  TGLegacyManager.EmojiLoadListener,
  ViewPagerController.ScrollToTopDelegate, BaseView.ActionListProvider,
  TdlibContactManager.Listener, FactorAnimator.Target,
  ForceTouchView.PreviewDelegate, LiveLocationHelper.Callback,
  BaseView.LongPressInterceptor, TdlibCache.UserStatusChangeListener,
  Settings.ChatListModeChangeListener, CounterChangeListener,
  TdlibSettingsManager.PreferenceChangeListener, SelectDelegate, MoreDelegate, DateChangeListener, ChatFolderListener {

  private static final int NO_CHAT_FOLDER_ID = 0;

  private boolean progressVisible, initialLoadFinished;
  @Nullable
  private ChatFilter filter;

  public TdApi.Chat filter (TdApi.Chat chat) {
    return chat != null && (filter == null || filter.accept(chat)) && ChatPosition.findPosition(chat, chatList()) != null ? chat : null;
  }

  public @Nullable ChatFilter getFilter () {
    return filter;
  }

  public boolean isFiltered () {
    return filter != null;
  }

  private FrameLayoutFix contentView;
  private @Nullable ProgressComponentView spinnerView;
  private @Nullable ChatsRecyclerView chatsView;
  private ChatsAdapter adapter;

  private @Nullable Poller<TdApi.Chats> chatFolderNewChatsPoller;

  private Intent shareIntent;

  public ChatsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private MainController parentController;

  public ChatsController setParent (MainController c) {
    this.parentController = c;
    return this;
  }

  public MainController getParentController () {
    return parentController;
  }

  public boolean canOpenSearchByPull () {
    // (user 2026-12-09 recording 20:24 «насчёт выбранного по-прежнему тянется свайп поиска»): not while chats are selected
    return parentController != null && parentController.isFocused() && !isInForceTouchMode() && (selectedChats == null || selectedChats.size() == 0) && Settings.instance().isPullToSearchEnabled();
  }

  public void openSearchByPull () {
    if (Settings.instance().tgx101PullAction() == Settings.TGX101_PULL_STORIES) {
      // (user 2026-11-01 «первый свайп открывает плашку с историями, как нажатие на 3 истории вверху; повторный
      // запускает проигрывание»): with the stack in the header the pull drops the panel; a swipe down on it plays
      if (parentController != null && (Tgx101Stories.mode() == Tgx101Stories.MODE_HEADER || Tgx101Stories.mode() == Tgx101Stories.MODE_RINGS)) {
        if (!parentController.tgx101HeaderStories().isEmpty()) {
          org.thunderdog.challegram.Tgx101Diag.mark("chats: pull down → stories panel");
          parentController.tgx101OpenStoriesPanel();
          return;
        }
        UI.showToast(R.string.Tgx101PullNoStories, android.widget.Toast.LENGTH_SHORT);
        return;
      }
      // the first chat with unseen stories (else the first one) in the strip
      if (tgx101StoriesStrip != null) {
        java.util.List<TdApi.ChatActiveStories> ordered = tgx101StoriesStrip.ordered();
        TdApi.ChatActiveStories pick = null;
        for (TdApi.ChatActiveStories s : ordered) {
          if (s.stories.length > 0 && s.stories[s.stories.length - 1].storyId > s.maxReadStoryId) { pick = s; break; }
        }
        if (pick == null && !ordered.isEmpty()) pick = ordered.get(0);
        if (pick != null) {
          org.thunderdog.challegram.Tgx101Diag.mark("chats: pull down → stories");
          tgx101StoriesHandler.openStoriesOf(pick.chatId);
          return;
        }
      }
      UI.showToast(R.string.Tgx101PullNoStories, android.widget.Toast.LENGTH_SHORT);
      return;
    }
    if (parentController != null) {
      parentController.onMenuItemPressed(R.id.menu_btn_search, null);
    }
  }

  public boolean tgx101PullOpensStories () {
    return Settings.instance().tgx101PullAction() == Settings.TGX101_PULL_STORIES;
  }

  public interface PickerDelegate {
    boolean onChatPicked (TdApi.Chat chat, Runnable onDone);
    default Object getShareItem () { return null; }
    default void modifyChatOpenParams (TdlibUi.ChatOpenParameters params) { }
    default int getTitleStringRes () {
      return R.string.SelectChat;
    }
  }

  private PickerDelegate pickerDelegate;

  public boolean isPicker () {
    return pickerDelegate != null;
  }

  private TdApi.ChatList chatList;

  public @NonNull TdApi.ChatList chatList () {
    if (chatList == null) {
      chatList = ChatPosition.CHAT_LIST_MAIN;
    }
    return chatList;
  }

  public int chatFolderId () {
    TdApi.ChatList chatList = chatList();
    if (TD.isChatListFolder(chatList)) {
      return ((TdApi.ChatListFolder) chatList).chatFolderId;
    }
    return NO_CHAT_FOLDER_ID;
  }

  private boolean needMessagesSearch;

  @Override
  public void setArguments (Arguments args) {
    super.setArguments(args);
    if (this.list != null)
      throw new IllegalStateException();
    if (args == null) {
      this.shareIntent = null;
      this.filter = null;
      this.pickerDelegate = null;
      this.chatList = ChatPosition.CHAT_LIST_MAIN;
      this.needMessagesSearch = false;
    } else {
      this.filter = args.filter;
      this.pickerDelegate = args.pickerDelegate;
      this.chatList = args.chatList != null ? args.chatList : ChatPosition.CHAT_LIST_MAIN;
      this.needMessagesSearch = args.needMessagesSearch;
    }
  }

  private static class ChatPinSeparatorDecoration extends RecyclerView.ItemDecoration {
    private final ChatsController context;
    private final Paint topShadowPaint, bottomShadowPaint;

    public ChatPinSeparatorDecoration (ChatsController context) {
      this.context = context;
      this.topShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
      int[] topShadowColors = ShadowView.topShadowColors();
      topShadowPaint.setShader(new LinearGradient(0, 0, 0, ShadowView.simpleTopShadowHeight(), topShadowColors, null, Shader.TileMode.CLAMP));

      this.bottomShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
      int[] bottomShadowColors = ShadowView.bottomShadowColors();
      bottomShadowPaint.setShader(new LinearGradient(0, 0, 0, ShadowView.simpleBottomShadowHeight(), bottomShadowColors, null, Shader.TileMode.CLAMP));
    }

    @Override
    public void onDraw (@NonNull Canvas c, RecyclerView parent, @NonNull RecyclerView.State state) {
      final int childCount = parent.getChildCount();
      final int separatorLeft = Screen.dp(72f);
      final int separatorHeight = Math.max(1, Screen.dp(.5f, 3f));
      final int separatorColor = Theme.separatorColor();
      final float maxAlpha = Theme.getShadowDepth();
      final float lineFactor = Theme.getSeparatorReplacement();
      final float shadowFactor = 1f - lineFactor;

      boolean needLiveLocation = false;
      int liveLocationClipTop = 0, liveLocationRight = 0, liveLocationTop = 0, liveLocationBottom = 0;

      for (int i = 0; i < childCount; i++) {
        View view = parent.getChildAt(i);
        RecyclerView.ViewHolder viewHolder = parent.getChildViewHolder(view);
        int viewType = viewHolder.getItemViewType();
        final int offsetTop, right;
        if (view instanceof ChatView) {
          final int partPosition = parent.getChildAdapterPosition(view);
          final int partTitle = partPosition != RecyclerView.NO_POSITION ? context.tgx101PartTitle(partPosition) : 0;
          if (partTitle != 0) {
            // TGx101 (mockups 3 and 4): «Unread», «Others» over their chats, as headers in the settings
            android.text.TextPaint p = Paints.getMediumTextPaint(15f, Theme.getColor(ColorId.textNeutral), false);
            String words = Lang.getString(partTitle);
            float x = Lang.rtl() ? view.getMeasuredWidth() - Screen.dp(16f) - p.measureText(words) : Screen.dp(16f);
            c.drawText(words, x, view.getTop() + view.getTranslationY() - Screen.dp(9f), p);
          }
          offsetTop = ((ChatView) view).isDragging() || (context.animatorFlags & ANIMATOR_FLAG_DRAGGING) != 0 ? 0 : (int) view.getTranslationY();
          TGChat chat = ((ChatView) view).getChat();
          right = view.getMeasuredWidth();
          boolean needSeparator = true;
          if (chat != null) {
            int adapterPosition = parent.getChildAdapterPosition(view);
            if (adapterPosition != RecyclerView.NO_POSITION) {
              TGChat nextChat = context.adapter.getChatByItemPosition(adapterPosition + 1);
              boolean flat = org.thunderdog.challegram.unsorted.Settings.instance().tgx101ChatListFlat();
              boolean needSplit = nextChat != null && (chat.isArchive() != nextChat.isArchive() || (!flat && chat.isPinnedOrSpecial() != nextChat.isPinnedOrSpecial()));
              if (flat) needSeparator = false; // (user 2026-11-26): no lines between chats
              boolean needShadowTop = adapterPosition > 0 && context.adapter.getItemViewType(adapterPosition - 1) == ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS;

              if (needShadowTop) {
                int top = view.getTop() + offsetTop;
                if (shadowFactor != 0f) {

                  final int alpha = (int) (255f * maxAlpha * shadowFactor);
                  topShadowPaint.setAlpha(alpha);
                  c.save();
                  c.translate(0, top - ShadowView.simpleTopShadowHeight());
                  c.drawRect(0, 0, right, ShadowView.simpleTopShadowHeight(), topShadowPaint);
                  c.restore();
                }
                if (lineFactor != 0f) {
                  final int color = ColorUtils.alphaColor(lineFactor, Theme.separatorColor());
                  c.drawRect(0, top - separatorHeight, right, top, Paints.fillingPaint(color));
                }
              }

              if (needSplit) {
                final int top = view.getBottom() + offsetTop;
                View nextView = parent.getLayoutManager().findViewByPosition(adapterPosition + 1);
                final int bottom = (nextView != null ? nextView.getTop() : parent.getLayoutManager().getDecoratedBottom(view)) + offsetTop;

                c.drawRect(0, top, right, bottom, Paints.fillingPaint(Theme.backgroundColor()));

                if (shadowFactor != 0f) {
                  final int alpha = (int) (255f * maxAlpha * shadowFactor);

                  topShadowPaint.setAlpha(alpha);
                  bottomShadowPaint.setAlpha(alpha);

                  c.save();
                  int shadowTopTop = bottom - ShadowView.simpleTopShadowHeight();
                  c.translate(0, shadowTopTop);
                  c.drawRect(0, 0, right, ShadowView.simpleTopShadowHeight(), topShadowPaint);
                  c.translate(0, top - shadowTopTop);
                  c.drawRect(0, 0, right, ShadowView.simpleBottomShadowHeight(), bottomShadowPaint);
                  c.restore();
                }

                if (lineFactor != 0f) {
                  final int color = ColorUtils.alphaColor(lineFactor, Theme.separatorColor());
                  c.drawRect(0, top, right, top + separatorHeight, Paints.fillingPaint(color));
                  c.drawRect(0, bottom - separatorHeight, right, bottom, Paints.fillingPaint(color));
                }

                needSeparator = false;
              }
            }
          }
          if (needSeparator) {
            int separatorTop = view.getBottom() + offsetTop;
            if (Lang.rtl()) {
              c.drawRect(0, separatorTop, right - separatorLeft, separatorTop + separatorHeight, Paints.fillingPaint(separatorColor));
            } else {
              c.drawRect(separatorLeft, separatorTop, right, separatorTop + separatorHeight, Paints.fillingPaint(separatorColor));
            }
          }
        } else if (viewType == ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS) {
          offsetTop = (int) view.getTranslationY();
          right = view.getWidth();
          c.drawRect(view.getX(), view.getY(), view.getX() + view.getWidth(), view.getY() + view.getHeight(), Paints.fillingPaint(Theme.backgroundColor()));
        } else {
          offsetTop = (int) view.getTranslationY();
          right = view.getWidth();
        }

        int adapterPosition = parent.getChildAdapterPosition(view);
        if (context.liveLocationHelper != null && (adapterPosition == context.getLiveLocationPosition())) {
          int decoratedTop = parent.getLayoutManager().getDecoratedTop(view) + offsetTop;
          int top = view.getTop() + offsetTop;
          int fillingTop = decoratedTop;
          if (adapterPosition > 0) {
            View prevView = parent.getLayoutManager().findViewByPosition(adapterPosition - 1);
            if (prevView != null) {
              fillingTop = Math.max(fillingTop, prevView.getBottom() + (int) prevView.getTranslationY());
            }
          }
          if (decoratedTop < top && top > 0) {
            c.drawRect(0, fillingTop, right, top, Paints.fillingPaint(Theme.backgroundColor()));
            needLiveLocation = true;
            liveLocationClipTop = fillingTop;
            liveLocationRight = right;
            liveLocationBottom = top;
            liveLocationTop = decoratedTop;

            if (adapterPosition == 0 && viewType == ChatsAdapter.VIEW_TYPE_CHAT) {
              if (shadowFactor != 0f) {
                final int alpha = (int) (255f * maxAlpha * shadowFactor);
                topShadowPaint.setAlpha(alpha);
                c.save();
                c.translate(0, top);
                c.drawRect(0, 0, right, ShadowView.simpleTopShadowHeight(), topShadowPaint);
                c.restore();
              }

              if (lineFactor != 0f) {
                final int color = ColorUtils.alphaColor(lineFactor, Theme.separatorColor());
                c.drawRect(0, top - separatorHeight, right, top, Paints.fillingPaint(color));
              }
            }
          }
        }
      }

      if (needLiveLocation) {
        c.save();
        c.clipRect(0, liveLocationClipTop, liveLocationRight, liveLocationBottom);
        context.liveLocationHelper.draw(c, liveLocationTop);
        c.restore();
      }
    }

    @Override
    public void getItemOffsets (@NonNull Rect outRect, @NonNull View view, RecyclerView parent, @NonNull RecyclerView.State state) {
      int position = parent.getChildAdapterPosition(view);
      if (position == RecyclerView.NO_POSITION) {
        outRect.bottom = outRect.top = 0;
        return;
      }

      TGChat current = context.adapter.getChatByItemPosition(position);
      if (current == null) {
        if (context.adapter.getItemCount() > 0 && context.adapter.hasArchive() && context.hideArchive && position == context.adapter.getItemCount() - 1) {
          outRect.bottom = Math.max(0, parent.getMeasuredHeight() - context.calculateTotalScrollContentHeight());
        } else {
          outRect.bottom = 0;
        }
        if (context.liveLocationHelper != null && context.liveLocationHelper.isVisible() && position == context.getLiveLocationPosition()) {
          outRect.top = LiveLocationHelper.height();
        } else {
          outRect.top = 0;
        }
        return;
      }

      TGChat next = context.adapter.getChatByItemPosition(position + 1);
      // TGx101: the stories' row belongs with the archive — one block, the gap after both
      boolean currentBlock = current.isArchive() || current.tgx101IsStoriesRow(), nextBlock = next != null && (next.isArchive() || next.tgx101IsStoriesRow());
      boolean flat = org.thunderdog.challegram.unsorted.Settings.instance().tgx101ChatListFlat();
      if (next != null && (currentBlock != nextBlock || (!flat && !currentBlock && current.isPinnedOrSpecial() != next.isPinnedOrSpecial()))) {
        outRect.bottom = Screen.dp(12f);
      } else {
        outRect.bottom = flat ? 0 : Screen.separatorSize();
      }

      outRect.top = 0;

      if (context.liveLocationHelper != null && context.liveLocationHelper.isVisible()) {
        int liveLocationPosition = context.getLiveLocationPosition();
        if (position == liveLocationPosition) {
          outRect.top = LiveLocationHelper.height();
        } else if (position == liveLocationPosition - 1) {
          outRect.bottom = Screen.dp(1f);
        }
      }

      if (context.tgx101PartTitle(position) != 0) outRect.top += tgx101PartHeight();

      if (context.archiveCollapsed && outRect.top == 0 && (current.isArchive() || current.tgx101IsStoriesRow())) {
        // folded: the row and whatever follows it (gap, separator) take no room — the stories' row folds with the archive
        // (both then stand in the same place above the top; a pull lifts the archive above it, see tgx101SetShift)
        outRect.top = -ChatView.getViewHeight(current.getListMode()) - outRect.bottom;
      }
    }
  }

  private long initializationTime;
  private boolean listInitialized, myUserLoaded;

  private ItemTouchHelper touchHelper;
  private LiveLocationHelper liveLocationHelper;
  private TdlibChatListSlice list;

  private boolean tgx101AdminOnly;

  /** «Where I'm an admin»: the chats in two parts, with the person's role by the name */
  ChatsController tgx101SetAdminOnly () {
    tgx101AdminOnly = true;
    return this;
  }

  public boolean tgx101AdminOnly () {
    return tgx101AdminOnly;
  }

  /** The words over the part of the list this chat begins, 0 — the chat goes on with the part before it */
  private int tgx101PartTitle (int position) {
    final int order = list != null ? list.tgx101Order() : TdlibChatListSlice.ORDER_TIME;
    if (order != TdlibChatListSlice.ORDER_UNREAD && order != TdlibChatListSlice.ORDER_KIND) return 0;
    final int part = tgx101Part(order, adapter.getChatByItemPosition(position));
    if (part == 0 || part == tgx101Part(order, position > 0 ? adapter.getChatByItemPosition(position - 1) : null)) return 0;
    if (order == TdlibChatListSlice.ORDER_KIND) return part == 1 ? R.string.CategoryChannels : R.string.CategoryGroup;
    return part == 1 ? R.string.Tgx101ChatOrderUnreadPart : R.string.Tgx101ChatOrderOthers;
  }

  private int tgx101Part (int order, @Nullable TGChat chat) {
    if (chat == null || chat.isArchive() || chat.tgx101IsStoriesRow() || chat.tgx101IsStorage()) return 0;
    if (order == TdlibChatListSlice.ORDER_KIND) return tdlib.isChannelChat(chat.getChat()) ? 1 : 2;
    if (chat.isPinnedOrSpecial() || org.thunderdog.challegram.telegram.Tgx101LocalPins.isPinned(tdlib, chatList(), chat.getChatId())) return 0;
    return TdlibChatListSlice.tgx101Unread(chat.getChat()) ? 1 : 2;
  }

  public boolean tgx101HasParts () {
    final int order = list != null ? list.tgx101Order() : TdlibChatListSlice.ORDER_TIME;
    return order == TdlibChatListSlice.ORDER_UNREAD || order == TdlibChatListSlice.ORDER_KIND;
  }

  private static int tgx101PartHeight () {
    return Screen.dp(34f);
  }

  public TdlibChatListSlice list () {
    if (list == null) {
      this.list = tdlib.chatList(chatList()).slice(Tgx101Proxies.chatListFilter(filter)); // TGx101
      if (pickerDelegate == null) list.tgx101SetOrder(tgx101AdminOnly() ? TdlibChatListSlice.ORDER_KIND : Settings.instance().tgx101ChatOrder());
    }
    return list;
  }

  private TdlibMessageViewer.Viewport chatsViewport;

  @Override
  public boolean supportsBottomInset () {
    return true;
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    tgx101ApplyBottomRoom();
  }

  /** TGx101 (a user's report 2026-12-29): the system bar's height took the place of the bottom capsule's room instead of adding to it,
   *  and the last chat stayed under the capsule */
  private void tgx101ApplyBottomRoom () {
    if (chatsView == null) return;
    int room = extraBottomInset + (parentController != null ? MainController.tgx101CapsuleSpace() : 0);
    Views.setPaddingBottom(chatsView, room);
    chatsView.setClipToPadding(room == 0 && chatsView.getPaddingTop() == 0);
  }

  @Override
  protected View onCreateView (Context context) {
    list();
    updateNetworkStatus(tdlib.connectionState());

    contentView = new ContentFrameLayout(context);
    contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    // TGx101 (approved mockup «Шапки списка и Хранилища», А without the title row; test builds): the main screen's content
    // starts at the top of the screen, the chats run on under the header's veil — the list keeps the header's room on top
    tgx101Inset = org.thunderdog.challegram.BuildConfig.TGX101_TEST && org.thunderdog.challegram.navigation.Tgx101Veil.ENABLED && parentController != null ? org.thunderdog.challegram.navigation.HeaderView.getSize(true) : 0;

    chatsViewport = tdlib.messageViewer().createViewport(new TdApi.MessageSourceChatList(), this);
    chatsView = (ChatsRecyclerView) Views.inflate(context(), R.layout.recycler_chats, contentView);
    chatsView.setId(R.id.chats_list);
    tgx101TrackListFinger(); // the order holds still under a finger, see tgx101ListOp
    chatsView.setMeasureListener((v, oldWidth, oldHeight, newWidth, newHeight) -> {
      if (newHeight != oldHeight && adapter.hasArchive() && hideArchive && adapter.getItemCount() > 0) {
        adapter.notifyLastItemChanged();
      }
    });
    tgx101ApplyBottomRoom();
    chatsView.setItemAnimator(null);
    if (filter == null && pickerDelegate == null) setAnimatorFlag(ANIMATOR_FLAG_TGX101_MOVES, true);
    if (isInForceTouchMode()) {
      chatsView.setVerticalScrollBarEnabled(false);
    }
    chatsView.setHasFixedSize(true);
    org.thunderdog.challegram.Tgx101ScrollWatch.attach(chatsView, "chats"); // TGx101: scroll measure (diagnostics builds)
    chatsView.addItemDecoration(new ChatPinSeparatorDecoration(this));
    ViewSupport.setThemedBackground(chatsView, ColorId.filling, this);

    touchHelper = new ItemTouchHelper(new ItemTouchHelper.Callback() {
      @Override
      public int getMovementFlags (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        if (viewHolder.getItemViewType() == ChatsAdapter.VIEW_TYPE_CHAT) {
          TGChat chat = ((ChatView) viewHolder.itemView).getChat();
          if (chat != null && chat.isPinned() && adapter.canDragPinnedChats() && filter == null) {
            int dragFlags = ItemTouchHelper.UP | ItemTouchHelper.DOWN;
            return makeMovementFlags(dragFlags, 0);
          }
        }
        return 0;
      }

      @Override
      public boolean isLongPressDragEnabled () {
        return false;
      }

      @Override
      public void onMoved (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, int fromPos, @NonNull RecyclerView.ViewHolder target, int toPos, int x, int y) {
        super.onMoved(recyclerView, viewHolder, fromPos, target, toPos, x, y);
        viewHolder.itemView.invalidate();
        target.itemView.invalidate();
        if (dragTooltip != null) {
          dragTooltip.reposition();
        }
      }

      private int dragFrom = -1;
      private int dragTo = -1;

      @Override
      public boolean onMove (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
        org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.TICK); // TGx101: a pinned chat takes a new place
        int fromPosition = viewHolder.getBindingAdapterPosition();
        int toPosition = target.getBindingAdapterPosition();

        TGChat fromChat = adapter.getChatByItemPosition(fromPosition);
        TGChat toChat = adapter.getChatByItemPosition(toPosition);

        if (fromChat == null || toChat == null || !fromChat.isPinned() || !toChat.isPinned()) {
          return false;
        }

        if (dragFrom == -1) {
          dragFrom = fromPosition;
        }
        dragTo = toPosition;
        tgx101ListPinDrag = true; // the pinned chats are being reordered by hand: Telegram's changes apply at once
        tgx101FlushListOps();
        adapter.movePinnedChat(fromPosition, toPosition);
        if (dragTooltip != null) {
          dragTooltip.hideNow();
        }

        return false;
      }

      @Override
      public void onSelectedChanged (RecyclerView.ViewHolder viewHolder, int actionState) {
        super.onSelectedChanged(viewHolder, actionState);
        if (viewHolder != null && viewHolder.getItemViewType() == ChatsAdapter.VIEW_TYPE_CHAT) {
          ((ChatView) viewHolder.itemView).setIsDragging(true);
          setAnimatorFlag(ANIMATOR_FLAG_DRAGGING, true);
        }
      }

      @Override
      public void clearView (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        super.clearView(recyclerView, viewHolder);
        if (dragFrom != -1 && dragTo != -1 && dragFrom != dragTo) {
          adapter.savePinnedChats();
        }
        dragFrom = dragTo = -1;
        chatsView.setItemAnimator(null);
        setAnimatorFlag(ANIMATOR_FLAG_DRAGGING, false);
        if (animatorFlags != 0 && chatsAnimator != null) chatsView.setItemAnimator(chatsAnimator); // TGx101: the moves keep sliding
        if (viewHolder.getItemViewType() == ChatsAdapter.VIEW_TYPE_CHAT) {
          ((ChatView) viewHolder.itemView).setIsDragging(false);
        }
        if (dragTooltip != null) {
          dragTooltip.hideDelayed();
        }
      }

      @Override
      public void onSwiped (@NonNull RecyclerView.ViewHolder viewHolder, int direction) { }
    });
    touchHelper.attachToRecyclerView(chatsView);

    adapter = chatsView.initWithController(this, this);
    chatsView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    if (tgx101Inset > 0) {
      chatsView.setClipToPadding(false);
      chatsView.setPadding(chatsView.getPaddingLeft(), tgx101Inset, chatsView.getPaddingRight(), chatsView.getPaddingBottom());
      chatsView.addOnScrollListener(new RecyclerView.OnScrollListener() {
        @Override
        public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
          if (parentController != null) parentController.tgx101UpdateVeil();
        }
      });
    }
    if (filter != null)
      chatsView.setTotalRes(filter.getTotalStringRes());
    tdlib.ui().attachViewportToRecyclerView(chatsViewport, chatsView);
    contentView.addView(chatsView);

    Views.setScrollBarPosition(chatsView);

    checkDisplayProgress();

    if (!isBaseController()) {
      generateChatSearchView(contentView);
    }

    updateNetworkStatus(tdlib.connectionState());

    tdlib.listeners().subscribeForGlobalUpdates(this);
    tdlib.cache().subscribeForGlobalUpdates(this);

    Settings.instance().addChatListModeListener(this);
    TGLegacyManager.instance().addEmojiListener(this);
    tdlib.context().dateManager().addListener(this);
    tdlib.listeners().addChatFolderListener(chatFolderId(), this);

    tdlib.awaitMyUserOrUnauthorizedState(() -> {
      executeOnUiThreadOptional(() -> {
        myUserLoaded = true;
        if (!needAsynchronousAnimation()) {
          executeScheduledAnimation();
        }
      });
    });
    list.initializeList(this, this::displayChats, chatsView.getInitialLoadCount(), () ->
      runOnUiThreadOptional(() -> {
        this.listInitialized = true;
        checkListState();
        if (!needAsynchronousAnimation()) {
          executeScheduledAnimation();
        }
      })
    );

    if (isBaseController()) {
      tdlib.contacts().addListener(this);
      if (filter == null && chatList().getConstructor() == TdApi.ChatListMain.CONSTRUCTOR) {
        chatsView.addOnScrollListener(new RecyclerView.OnScrollListener() {
          @Override
          public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
            // TGx101 (user video 2026-11-01 13:36, «нужен предохранитель выезда архива, как при переключении каналов»):
            // any scroll starting at the very top unfolded the archive — quick flicks up and down kept bringing it out.
            // Now only a deliberate pull does (see tgx101ArchivePull)
            chatScrollState = newState;
            if (tgx101Pulling) return; // taking the pull stops the list's own drag («idle»): that mustn't fold the archive back
            if (hideArchive) {
              if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
                int firstVisiblePosition = manager.findFirstVisibleItemPosition();
                // (group 2026-11-29 17:15, someone's video: a short list jumped by the archive's height and back) what the
                // list does with the archive when it comes to rest — for the test build's journal (once per place)
                if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && android.os.SystemClock.uptimeMillis() - tgx101SnapAt > 1000) {
                  View firstView = manager.findViewByPosition(firstVisiblePosition);
                  org.thunderdog.challegram.Tgx101Diag.mark("archive: list rests — first " + firstVisiblePosition + (firstView != null ? " top " + (int) Screen.px(manager.getDecoratedTop(firstView)) + " dp" : "") + ", folded " + archiveCollapsed + ", items " + adapter.getItemCount() + ", range " + (int) Screen.px(recyclerView.computeVerticalScrollRange()) + " of " + (int) Screen.px(recyclerView.getHeight()) + " dp, offset " + (int) Screen.px(recyclerView.computeVerticalScrollOffset()) + " dp");
                }
                if (firstVisiblePosition == 0) {
                  setArchiveCollapsed(false);
                  View view = manager.findViewByPosition(firstVisiblePosition);
                  int top = view != null ? recyclerView.getPaddingTop() - manager.getDecoratedTop(view) : 0; // from under the birthdays' bar
                  int itemHeight = ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_CHAT);
                  // (group 2026-11-29 17:15 someone's video «интерфейс подпрыгивает», reproduced here 22:09: a list just a
                  // little taller than the screen) the snap to the archive's top couldn't move the list: it came to rest
                  // at once, snapped again — 4000 times in a few seconds, the list shaking and not taking the finger.
                  // A snap that left the list where it was isn't tried again
                  long now = android.os.SystemClock.uptimeMillis();
                  boolean stuck = top != 0 && top == tgx101SnapTop && now - tgx101SnapAt < 1000;
                  if (stuck) {
                    if (!tgx101SnapStuckLogged) {
                      tgx101SnapStuckLogged = true;
                      org.thunderdog.challegram.Tgx101Diag.mark("archive: snap can't move the list (top " + (int) Screen.px(-top) + " dp) — the archive folds back");
                      setArchiveCollapsed(true); // half an archive row can't stay cut at the top
                    }
                  } else if (top != 0) {
                    tgx101SnapTop = top;
                    tgx101SnapAt = now;
                    tgx101SnapStuckLogged = false;
                    if (top < itemHeight / 2) {
                      chatsView.smoothScrollBy(0, -top);
                    } else {
                      onScrollToTopRequested();
                    }
                  }
                } else if (firstVisiblePosition == 1 && adapter.tgx101HasStoriesRow() && !archiveCollapsed) {
                  // the stories' row (unfolded with the archive) still shows: the block comes out whole when most of it
                  // is on screen, else it slides away (and folds when the list rests past it)
                  View stories = manager.findViewByPosition(1);
                  if (stories != null) {
                    int blockHeight = manager.getDecoratedBottom(stories) - manager.getDecoratedTop(stories) + ChatView.getViewHeight(Settings.instance().getChatListMode()) + Screen.dp(12f);
                    int hidden = blockHeight - manager.getDecoratedBottom(stories);
                    if (hidden < blockHeight / 2) {
                      chatsView.smoothScrollBy(0, -hidden);
                    } else {
                      chatsView.smoothScrollBy(0, manager.getDecoratedBottom(stories));
                    }
                  }
                } else if (firstVisiblePosition == 1) {
                  // TGx101: the archive scrolled out of sight folds even if the next chat stopped right at the top —
                  // else a plain scroll brought it back without the pull (test 2026-11-01 17:27)
                  setArchiveCollapsed(true);
                } else {
                  setArchiveCollapsed(true);
                }
              }
            }
          }

          @Override
          public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
            // the list's rest counts from its last real move: pulls at the top that don't move it (quick repeated
            // tries) no longer restart the wait (user video 18:21 — pulls stopped working)
            if (dy != 0 && !tgx101Pulling) tgx101ListRestAt = android.os.SystemClock.uptimeMillis();
            if (hideArchive && !archiveCollapsed && chatScrollState == RecyclerView.SCROLL_STATE_SETTLING && dy > 0 && ((LinearLayoutManager) recyclerView.getLayoutManager()).findFirstVisibleItemPosition() > (adapter.tgx101HasStoriesRow() ? 1 : 0)) {
              setArchiveCollapsed(true);
            }
          }
        });
        chatsView.addOnItemTouchListener(tgx101ArchivePull);
        chatsView.addItemDecoration(tgx101PullRing);
        hideArchive = archiveCollapsed = tdlib.settings().needHideArchive();
        archiveList = tdlib.chatList(ChatPosition.CHAT_LIST_ARCHIVE);
        archiveListListener = new ChatListListener() {
          @Override
          public void onChatListChanged (TdlibChatList chatList, @ChangeFlags int changeFlags) {
            if (BitwiseUtils.hasFlag(changeFlags,
              ChangeFlags.ITEM_ADDED |
                ChangeFlags.ITEM_REMOVED |
                ChangeFlags.ITEM_MOVED
            )) {
              runOnUiThreadOptional(() -> {
                adapter.setNeedArchive(chatList.totalCount() > 0);
                scheduleArchiveUpdate(ChatsAdapter.ArchiveUpdate.ALL);
              });
            }
          }

          @Override
          public void onChatListItemChanged (TdlibChatList chatList, TdApi.Chat chat, @ItemChangeType int changeType) {
            int reason;
            switch (changeType) {
              case ItemChangeType.TITLE:
              case ItemChangeType.UNREAD_AVAILABILITY_CHANGED:
                reason = ChatsAdapter.ArchiveUpdate.ALL;
                break;
              case ItemChangeType.READ_INBOX:
                reason = ChatsAdapter.ArchiveUpdate.COUNTER;
                break;
              case ItemChangeType.LAST_MESSAGE:
              case ItemChangeType.DRAFT:
                reason = ChatsAdapter.ArchiveUpdate.MESSAGE;
                break;
              default:
                return;
            }
            runOnUiThreadOptional(() ->
              scheduleArchiveUpdate(reason)
            );
          }
        };
        adapter.setNeedArchive(archiveList.totalCount() > 0);
        archiveList.subscribeToUpdates(archiveListListener);
        archiveList.loadAtLeast(null, 3, null);
        tdlib.settings().addUserPreferenceChangeListener(this);
      }
    }

    if (filter == null) {
      liveLocationHelper = new LiveLocationHelper(this.context, tdlib, 0, null, chatsView, true, this);
      liveLocationHelper.init();
    }

    initializationTime = SystemClock.uptimeMillis();

    tgx101AddStoriesStrip(context);
    tgx101CheckBirthdays();
    // TGx101 (user 2026-10-21 «птичка должна быть на всех списках чатов»): a list of its own (archive etc.) has the bird
    // too; the folders of the main screen share the main screen's one
    if (tgx101IsOwnList()) {
      Tgx101Bird.setSearch(this, this::openSearchMode);
    }
    return contentView;
  }

  /** a list of its own on the stack (archive etc.), not a folder page of the main screen nor a picker */
  public boolean tgx101IsOwnList () {
    return parentController == null && pickerDelegate == null;
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    if (tgx101IsOwnList() && Tgx101Bird.closeRing(context, commit)) {
      return true;
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  private int archiveUpdateReasons = ChatsAdapter.ArchiveUpdate.NONE;
  private final RateLimiter archiveUpdater = new RateLimiter(() -> {
    int reasons = this.archiveUpdateReasons;
    this.archiveUpdateReasons = ChatsAdapter.ArchiveUpdate.NONE;
    if (BitwiseUtils.hasFlag(reasons, ChatsAdapter.ArchiveUpdate.ALL)) {
      adapter.updateArchive(ChatsAdapter.ArchiveUpdate.ALL);
    } else {
      BitwiseUtils.iterateFlags(reasons, (reason) ->
        adapter.updateArchive(reason)
      );
    }
  }, 15L, Looper.getMainLooper()).setDelayFirstExecution(true);

  private void scheduleArchiveUpdate (int reason) {
    int newReasons = BitwiseUtils.setFlag(archiveUpdateReasons, reason, true);
    if (this.archiveUpdateReasons != newReasons) {
      this.archiveUpdateReasons = newReasons;
      archiveUpdater.run();
    }
  }

  @Override
  protected void onFocusStateChanged () {
    super.onFocusStateChanged();
    if (isFocused()) {
      int chatFolderId = chatFolderId();
      if (chatFolderId != NO_CHAT_FOLDER_ID && tdlib.isFolderShareable(chatFolderId) && !isFiltered()) {
        startChatFolderNewChatsPolling(chatFolderId);
      }
    } else {
      stopChatFolderNewChatsPolling();
    }
  }

  private void startChatFolderNewChatsPolling (int chatFolderId) {
    stopChatFolderNewChatsPolling();
    chatFolderNewChatsPoller = new Poller<>(tdlib, tdlib::chatFolderUpdatePeriodMillis, () -> new TdApi.GetChatFolderNewChats(chatFolderId), (result, error) -> {
      if (result != null) {
        adapter.setSuggestedChatIds(result.chatIds);
      }
    });
    chatFolderNewChatsPoller.start();
  }

  private void stopChatFolderNewChatsPolling () {
    if (chatFolderNewChatsPoller != null) {
      chatFolderNewChatsPoller.stop();
      chatFolderNewChatsPoller = null;
    }
  }

  @TdlibThread
  private void displayChats (List<TdlibChatListSlice.Entry> entries) {
    int initialLoadCount = chatsView.getInitialLoadCount();
    List<TGChat> parsedChats = new ArrayList<>(entries.size());
    for (TdlibChatList.Entry entry : entries) {
      TGChat parsedChat = new TGChat(this, chatList(), entry.chat, initialLoadCount-- >= 0);
      if (tgx101AdminOnly) parsedChat.tgx101ShowRole();
      parsedChats.add(parsedChat);
    }
    runOnUiThreadOptional(() -> {
      initialLoadFinished = true;
      tgx101FlushListOps(); // the next page goes after the changes before it
      adapter.addMore(parsedChats.toArray(new TGChat[0]));
      tgx101CheckStorageRow(); // Saved Messages may have just come with this page (the row was missing after a restart)
    });
  }

  private boolean hideArchive, archiveCollapsed;
  private int tgx101SnapTop;
  private long tgx101SnapAt;
  private boolean tgx101SnapStuckLogged;

  // The archive's safety catch: only a finger that lands on a list already resting at its top (not one a fling just
  // brought there) and pulls down brings it out. TGx101 (approved mockup «Вытягивание архива» Б): the archive row
  // itself rides down with the finger and a ring fills around its icon; a full ring ticks, releasing then keeps the
  // row, releasing earlier (or pulling back up) slides it away. The list doesn't scroll while pulling: its rows only
  // shift down (the folded archive row sits right above the top and comes in with them) — scrolling it fought with the
  // fold and with the next touch and left the list lowered or cut (user video 18:24)
  private long tgx101ListRestAt;
  private boolean tgx101PullTracking, tgx101Pulling, tgx101PullReady;
  private float tgx101PullShift;
  private int tgx101PullLogged;
  private android.animation.ValueAnimator tgx101PullBack;
  private float tgx101PullDownX, tgx101PullDownY, tgx101PullProgress;
  private final android.graphics.Paint tgx101PullPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

  private int tgx101ArchiveFullReveal () {
    int mode = Settings.instance().getChatListMode();
    int full = ChatView.getViewHeight(mode) + Screen.dp(12f);
    if (adapter != null && adapter.tgx101HasStoriesRow()) full += ChatView.getViewHeight(mode) + Screen.separatorSize(); // comes out with it
    return full;
  }

  // the list rests at its very top under the folded archive. Rows of no height right under it (the storage row before
  // it is shown, user video 18:10 — quick pulls did nothing after a restart) don't count
  private boolean tgx101ListAtTop (RecyclerView rv) {
    LinearLayoutManager manager = (LinearLayoutManager) rv.getLayoutManager();
    if (manager == null) return false;
    int count = adapter.getItemCount();
    for (int position = adapter.getArchiveItemPosition() + 1 + (adapter.tgx101HasStoriesRow() ? 1 : 0); position < count; position++) {
      View view = manager.findViewByPosition(position);
      if (view == null || manager.getDecoratedTop(view) < rv.getPaddingTop()) return false;
      if (manager.getDecoratedMeasuredHeight(view) > 0) return true;
    }
    return false;
  }

  // every row the pull ever moved: a row that left the screen meanwhile came back later still moved — an empty band the size
  // of a chat lower in the list and rows on top of each other (user video 20:01). All of them go back when the pull ends
  private final java.util.Set<View> tgx101Shifted = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

  private void tgx101SetShift (RecyclerView rv, float shift) {
    tgx101PullShift = shift;
    if (shift == 0f) {
      for (View view : tgx101Shifted) view.setTranslationY(0f);
      tgx101Shifted.clear();
    }
    // the folded archive and stories' rows stand in the same place: the archive comes in above the stories' row
    int archivePosition = adapter != null && adapter.tgx101HasStoriesRow() && shift != 0f ? adapter.getArchiveItemPosition() : -1;
    float storiesRoom = archivePosition != -1 ? ChatView.getViewHeight(Settings.instance().getChatListMode()) + Screen.dp(12f) : 0f;
    for (int i = 0; i < rv.getChildCount(); i++) {
      View child = rv.getChildAt(i);
      boolean archive = archivePosition != -1 && rv.getChildAdapterPosition(child) == archivePosition;
      child.setTranslationY(archive ? shift - storiesRoom : shift);
      if (shift != 0f) tgx101Shifted.add(child);
    }
    rv.invalidate();
  }

  private void tgx101StopPullBack () {
    if (tgx101PullBack != null) {
      tgx101PullBack.cancel();
      tgx101PullBack = null;
    }
  }

  private void tgx101PullTo (RecyclerView rv, float dy) {
    int full = tgx101ArchiveFullReveal();
    float shift = Math.max(0, Math.min(full, dy * .7f)); // a little behind the finger: it opened too easily (user 18:12)
    tgx101SetShift(rv, shift);
    if (tgx101PullLogged++ == 3) {
      View a = rv.getLayoutManager().findViewByPosition(adapter.getArchiveItemPosition());
      StringBuilder b = new StringBuilder("archive: pull view ");
      if (a == null) b.append("not laid out"); else b.append("y ").append((int) Screen.px(a.getTop())).append("…").append((int) Screen.px(a.getBottom())).append(" shift ").append((int) Screen.px(a.getTranslationY())).append(" vis ").append(a.getVisibility()).append(" alpha ").append(a.getAlpha()).append(" attached ").append(a.getParent() == rv);
      b.append("; children ").append(rv.getChildCount()).append(", first child at ").append(rv.getChildCount() > 0 ? rv.getChildAdapterPosition(rv.getChildAt(0)) : -1);
      org.thunderdog.challegram.Tgx101Diag.mark(b.toString());
    }
    tgx101PullProgress = Math.min(1f, shift / (float) ChatView.getViewHeight(Settings.instance().getChatListMode())); // the archive row out: enough
    // (group 2026-11-04 09:06 «анимация и вибрация спешат»): the ring closes and the phone ticks only when letting go surely
    // opens the archive — after 0.15 s over the line
    boolean over = tgx101PullProgress >= 1f;
    if (over != tgx101PullOver) {
      tgx101PullOver = over;
      tgx101PullReadyAt = android.os.SystemClock.uptimeMillis();
      rv.removeCallbacks(tgx101PullArm);
      if (over) {
        rv.postDelayed(tgx101PullArm, TGX101_PULL_HOLD_MS);
      } else {
        tgx101PullReady = false;
      }
    }
  }

  private boolean tgx101PullOver;
  private static final long TGX101_PULL_HOLD_MS = 150;
  private final Runnable tgx101PullArm = () -> {
    if (tgx101Pulling && tgx101PullOver) {
      tgx101PullReady = true;
      org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.TICK);
      if (chatsView != null) chatsView.invalidate();
    }
  };

  // (user 2026-11-03): like the pull to the next channel — a sharp flick that flies past the line doesn't open the
  // archive, the finger has to stay at «ready» for 0.15 s
  private long tgx101PullReadyAt;

  private void tgx101PullEnd (RecyclerView rv, boolean cancel) {
    tgx101Pulling = false;
    boolean keep = !cancel && tgx101PullReady;
    if (!cancel && tgx101PullOver && !keep) org.thunderdog.challegram.Tgx101Diag.mark("archive: flick, over the line only " + (android.os.SystemClock.uptimeMillis() - tgx101PullReadyAt) + " ms");
    rv.removeCallbacks(tgx101PullArm);
    tgx101PullOver = false;
    tgx101PullReady = false;
    tgx101PullProgress = 0f;
    if (chatsView != null) chatsView.tgx101ExtraTop = 0;
    org.thunderdog.challegram.Tgx101Diag.mark("archive: pull ends at " + (int) Screen.px(tgx101PullShift) + " of " + (int) Screen.px(tgx101ArchiveFullReveal()) + " dp" + (cancel ? ", cancelled" : "") + (keep ? " — pulled out" : " — slides back"));
    if (keep) {
      // the rest of the block (the stories' row) comes out, then it unfolds for real
      tgx101StopPullBack();
      tgx101PullBack = android.animation.ValueAnimator.ofFloat(tgx101PullShift, tgx101ArchiveFullReveal());
      tgx101PullBack.setDuration(140);
      tgx101PullBack.setInterpolator(new android.view.animation.DecelerateInterpolator());
      tgx101PullBack.addUpdateListener(animation -> tgx101SetShift(rv, (float) animation.getAnimatedValue()));
      tgx101PullBack.addListener(new android.animation.AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd (android.animation.Animator animation) {
          tgx101UnfoldPulled(rv);
        }
      });
      tgx101PullBack.start();
    } else {
      tgx101StopPullBack();
      tgx101PullBack = android.animation.ValueAnimator.ofFloat(tgx101PullShift, 0f);
      tgx101PullBack.setDuration(180);
      tgx101PullBack.setInterpolator(new android.view.animation.DecelerateInterpolator());
      tgx101PullBack.addUpdateListener(animation -> tgx101SetShift(rv, (float) animation.getAnimatedValue()));
      tgx101PullBack.start();
    }
  }

  private void tgx101UnfoldPulled (RecyclerView rv) {
    if (!archiveCollapsed || adapter == null || !adapter.hasArchive()) {
      tgx101SetShift(rv, 0f);
      return;
    }
    // unfold for real with the archive at the very top, and drop the shift in the same frame the new layout shows
    // — exactly where the first row stood before the pull (the very start would also bring the stories strip in)
    archiveCollapsed = false;
    int archivePosition = adapter.getArchiveItemPosition();
    LinearLayoutManager manager = (LinearLayoutManager) rv.getLayoutManager();
    View under = manager.findViewByPosition(archivePosition + 1 + (adapter.tgx101HasStoriesRow() ? 1 : 0));
    int top = under != null ? manager.getDecoratedTop(under) : rv.getPaddingTop();
    adapter.notifyItemChanged(archivePosition);
    if (adapter.tgx101HasStoriesRow()) adapter.notifyItemChanged(archivePosition + 1); // it unfolds too
    manager.scrollToPositionWithOffset(archivePosition, top - rv.getPaddingTop());
    rv.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        rv.getViewTreeObserver().removeOnPreDrawListener(this);
        tgx101SetShift(rv, 0f);
        return true;
      }
    });
  }

  private final RecyclerView.ItemDecoration tgx101PullRing = new RecyclerView.ItemDecoration() {
    @Override
    public void onDrawOver (@NonNull android.graphics.Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
      if (!tgx101Pulling || tgx101PullProgress <= 0f || adapter == null) return;
      LinearLayoutManager manager = (LinearLayoutManager) parent.getLayoutManager();
      // around the row that comes in first: the stories' row when it is there (the archive is still above the top)
      View view = manager != null ? manager.findViewByPosition(adapter.getArchiveItemPosition() + (adapter.tgx101HasStoriesRow() ? 1 : 0)) : null;
      if (view == null) return;
      int mode = Settings.instance().getChatListMode();
      float cx = view.getLeft() + ChatView.getAvatarLeftFull(mode);
      float cy = view.getTop() + view.getTranslationY() + ChatView.getAvatarTopFull(mode);
      float radius = ChatView.getAvatarRadius(mode) + Screen.dp(3f);
      int accent = Theme.getColor(ColorId.fillingPositive);
      tgx101PullPaint.setStyle(android.graphics.Paint.Style.STROKE);
      tgx101PullPaint.setStrokeWidth(Screen.dp(2.5f));
      tgx101PullPaint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
      if (tgx101PullReady) {
        // full: the icon's circle takes the theme's colour
        tgx101PullPaint.setStyle(android.graphics.Paint.Style.FILL);
        tgx101PullPaint.setColor(me.vkryl.core.ColorUtils.alphaColor(.45f, accent));
        c.drawCircle(cx, cy, ChatView.getAvatarRadius(mode), tgx101PullPaint);
        tgx101PullPaint.setStyle(android.graphics.Paint.Style.STROKE);
        tgx101PullPaint.setColor(accent);
        c.drawCircle(cx, cy, radius, tgx101PullPaint);
      } else {
        tgx101PullPaint.setColor(me.vkryl.core.ColorUtils.alphaColor(.25f, accent));
        c.drawCircle(cx, cy, radius, tgx101PullPaint);
        tgx101PullPaint.setColor(accent);
        android.graphics.RectF arc = new android.graphics.RectF(cx - radius, cy - radius, cx + radius, cy + radius);
        float shown = Math.min(.85f, tgx101PullProgress);
        if (tgx101PullOver) {
          // the last part of the ring is the hold itself
          shown = .85f + .15f * Math.min(1f, (android.os.SystemClock.uptimeMillis() - tgx101PullReadyAt) / (float) TGX101_PULL_HOLD_MS);
          parent.postInvalidateOnAnimation();
        }
        c.drawArc(arc, -90f, 360f * shown, false, tgx101PullPaint);
      }
    }
  };

  private final RecyclerView.OnItemTouchListener tgx101ArchivePull = new RecyclerView.SimpleOnItemTouchListener() {
    @Override
    public boolean onInterceptTouchEvent (@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
      switch (e.getActionMasked()) {
        case android.view.MotionEvent.ACTION_DOWN: {
          tgx101PullTracking = tgx101Pulling = false;
          if (tgx101PullBack != null) {
            tgx101StopPullBack();
            tgx101SetShift(rv, 0f);
          }
          // (user 2026-11-29 «во время выделения свайп вниз работать не должен»): no archive pull while chats are selected
          if (hideArchive && archiveCollapsed && adapter != null && adapter.hasArchive() && chatScrollState == RecyclerView.SCROLL_STATE_IDLE
            && android.os.SystemClock.uptimeMillis() - tgx101ListRestAt > 250 && getSelectedChatCount() == 0) {
            if (tgx101ListAtTop(rv)) {
              tgx101PullTracking = true;
              tgx101PullDownX = e.getX();
              tgx101PullDownY = e.getY();
            }
          }
          if (!tgx101PullTracking && hideArchive && archiveCollapsed && adapter != null && adapter.hasArchive() && getSelectedChatCount() == 0) {
            LinearLayoutManager m = (LinearLayoutManager) rv.getLayoutManager();
            int first = m != null ? m.findFirstVisibleItemPosition() : -1;
            View v = first >= 0 ? m.findViewByPosition(first) : null;
            org.thunderdog.challegram.Tgx101Diag.mark("archive: finger down, no pull — scroll state " + chatScrollState + ", rested " + (android.os.SystemClock.uptimeMillis() - tgx101ListRestAt) + " ms, first " + first + (v != null ? " top " + (int) Screen.px(m.getDecoratedTop(v)) + " h " + (int) Screen.px(m.getDecoratedMeasuredHeight(v)) : ""));
          }
          break;
        }
        case android.view.MotionEvent.ACTION_MOVE: {
          if (!tgx101PullTracking) break;
          float dy = e.getY() - tgx101PullDownY, dx = Math.abs(e.getX() - tgx101PullDownX);
          if (dy < -Screen.dp(8f) || dx > Screen.dp(24f) || e.getPointerCount() > 1) {
            tgx101PullTracking = false; // a scroll up or a sideways swipe, not a pull
          } else if (dy >= Screen.dp(10f) && dy > dx * 2f) {
            // the pull starts: from now on the rows (and the folded archive above them) follow the finger
            tgx101PullTracking = false;
            tgx101Pulling = true;
            tgx101PullLogged = 0;
            if (chatsView != null) {
              chatsView.tgx101ExtraTop = tgx101ArchiveFullReveal(); // lay out the folded archive row above the top
              chatsView.requestLayout();
            }
            tgx101PullDownY += Screen.dp(10f);
            return true;
          }
          break;
        }
        case android.view.MotionEvent.ACTION_UP:
        case android.view.MotionEvent.ACTION_CANCEL:
          tgx101PullTracking = false;
          break;
      }
      return false;
    }

    @Override
    public void onTouchEvent (@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
      if (!tgx101Pulling) return;
      switch (e.getActionMasked()) {
        case android.view.MotionEvent.ACTION_MOVE:
          tgx101PullTo(rv, e.getY() - tgx101PullDownY);
          break;
        case android.view.MotionEvent.ACTION_UP:
          tgx101PullEnd(rv, false);
          break;
        case android.view.MotionEvent.ACTION_CANCEL:
          tgx101PullEnd(rv, true);
          break;
      }
    }
  };
  private TdlibChatList archiveList;
  private ChatListListener archiveListListener;

  private int chatScrollState = RecyclerView.SCROLL_STATE_IDLE;

  public boolean isPullingArchive () {
    if (!hideArchive || adapter == null || !adapter.hasArchive())
      return false;
    LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
    return manager.findFirstVisibleItemPosition() == adapter.getArchiveItemPosition();
  }

  private void setArchiveCollapsed (boolean collapsed) {
    if (this.archiveCollapsed != collapsed) {
      org.thunderdog.challegram.Tgx101Diag.mark("archive: " + (collapsed ? "folds" : "unfolds") + (chatsView != null ? " (scroll state " + chatScrollState + ", pulling " + tgx101Pulling + ")" : ""));
      if (chatsView == null) {
        this.archiveCollapsed = collapsed;
      } else {
        this.archiveCollapsed = collapsed;
        UI.post(() -> {
          if (!isDestroyed()) {
            int archivePosition = adapter.getArchiveItemPosition();
            if (archivePosition != -1) {
              chatsView.saveScrollPosition();
              adapter.notifyItemChanged(archivePosition);
              if (adapter.tgx101HasStoriesRow()) adapter.notifyItemChanged(archivePosition + 1); // TGx101: folds with it
              chatsView.restoreScrollPosition();
            }
          }
        });
      }
    }
  }

  private void setHideArchive (boolean hide) {
    if (this.archiveList != null && this.hideArchive != hide) {
      this.hideArchive = hide;
      if (chatsView == null) {
        return;
      }
      adapter.notifyLastItemChanged();
      if (hide) {
        onHideArchiveRequested();
        // TODO scroll by so it becomes invisible
        // if it is not visible, just invalidate decoration
      }
    }
  }

  private void onHideArchiveRequested () {
    LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
    int firstVisiblePosition = manager.findFirstVisibleItemPosition();
    if (firstVisiblePosition == 0) {
      View view = manager.findViewByPosition(0);
      if (view != null) {
        int top = Math.max(0, manager.getDecoratedTop(view));
        int bottom = Math.max(0, manager.getDecoratedBottom(view));
        chatsView.smoothScrollBy(0, (bottom - top));
      }
      if (parentController != null) {
        parentController.showComposeWrap(this);
      }
    } else {
      setArchiveCollapsed(true);
    }
  }

  @Override
  public void onChatListModeChanged (int newChatListMode) {
    ChatView.updateTextScale(); // TGx101: MagiX text size
    if (adapter != null) {
      adapter.checkChatListMode();
      adapter.notifyAllChanged(); // TGx101: tags / pins / lines of the flat list
      adapter.invalidateAttachedItemDecorations();
    }
  }

  // TGx101 (user 2026-11-15 «у меня на экране все статично»; journal: an animated emoji status on the next folder's
  // page, laid out beside the screen, kept the list at 38–70 % of a core): a folder page not on screen holds its rows'
  // animations still; they go on when the page is shown
  private boolean tgx101PageHidden;

  public boolean tgx101PageHidden () {
    return tgx101PageHidden;
  }

  public void tgx101SetPageHidden (boolean hidden) {
    boolean changed = tgx101PageHidden != hidden;
    tgx101PageHidden = hidden;
    if (!changed && hidden) return; // un-hiding always walks the rows: some were made held under the passcode screen
    if (chatsView != null) {
      for (int i = 0; i < chatsView.getChildCount(); i++) {
        android.view.View v = chatsView.getChildAt(i);
        if (v instanceof org.thunderdog.challegram.component.dialogs.ChatView) {
          ((org.thunderdog.challegram.component.dialogs.ChatView) v).tgx101SetHeld(hidden || context.isPasscodeShowing());
        }
      }
    }
  }

  public boolean isLaunching () {
    return initializationTime == 0 || SystemClock.uptimeMillis() - initializationTime <= 1000l;
  }

  public boolean needLiveLocationClick () {
    return chatsView != null && liveLocationHelper != null && liveLocationHelper.isVisible();
  }

  public void onLiveLocationClick (float x, float y) {
    if (needLiveLocationClick() && chatsView != null) {
      RecyclerView.LayoutManager manager = chatsView.getLayoutManager();
      View view = manager.findViewByPosition(getLiveLocationPosition());
      int top = view != null ? view.getTop() : 0;
      if (top > 0) {
        int decoratedTop = manager.getDecoratedTop(view);
        if (/*view instanceof ChatView && */decoratedTop < top && y < top && y >= decoratedTop) {
          y -= decoratedTop;
          chatsView.stopScroll();
          liveLocationHelper.onClickAt(x, y);
        }
      }
    }
  }

  @Override
  public boolean onBeforeVisibilityStateChanged (LiveLocationHelper helper, boolean isVisible, boolean willAnimate) {
    if (chatsView == null || !(parentController != null ? parentController.isFocused() : isFocused()) || !adapter.hasChats()) {
      return false;
    }

    LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
    int i = manager.findFirstVisibleItemPosition();
    if (i != 0) {
      return false;
    }

    if (willAnimate) {
      setAnimatorFlag(ANIMATOR_FLAG_LOCATION, true);
      return true;
    }

    return false;
  }

  @Override
  public void onAfterVisibilityStateChanged (LiveLocationHelper helper, boolean isVisible, boolean willAnimate) {
    if (chatsView != null && adapter.hasChats()) {
      int position = getLiveLocationPosition();
      adapter.notifyItemChanged(position);
      if (position > 0) {
        adapter.notifyItemChanged(position - 1);
      }
      if (adapter.hasArchive() && hideArchive) {
        adapter.notifyLastItemChanged();
      }
    }
  }

  public int getLiveLocationPosition () {
    if (adapter.hasSuggestedChats()) {
      return 0;
    }
    if (adapter.hasChats()) {
      return adapter.getFirstChatItemPosition() + (adapter.hasArchive() ? 1 : 0);
    }
    return 0;
  }

  @Override
  public void onApplyVisibility (LiveLocationHelper helper, boolean isVisible, float visibilityFactor, boolean finished) {
    if (finished) {
      setAnimatorFlag(ANIMATOR_FLAG_LOCATION, false);
    }
  }

  private static final int ANIMATOR_FLAG_DRAGGING = 1;
  private static final int ANIMATOR_FLAG_LOCATION = 1 << 1;
  // TGx101 (user video 2026-10-08 22:28 «список прыгает… и так постоянно»): with no item animator a chat that got a new
  // message jumped to the top in one frame and every row below moved down a whole row at once. Moves slide now, like the
  // official app; content changes stay instant (no cross-fade blinking on every new message)
  private static final int ANIMATOR_FLAG_TGX101_MOVES = 1 << 2;

  private int animatorFlags;

  private CustomItemAnimator chatsAnimator;

  private void setAnimatorFlag (int flag, boolean isEnabled) {
    if (isDestroyed() || chatsView == null) {
      return;
    }
    int flags = BitwiseUtils.setFlag(animatorFlags, flag, isEnabled);
    if (this.animatorFlags != flags) {
      boolean hadAnimator = this.animatorFlags != 0;
      boolean hasAnimator = flags != 0;
      this.animatorFlags = flags;
      if (hadAnimator != hasAnimator) {
        if (hasAnimator) {
          if (chatsAnimator == null) {
            chatsAnimator = new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 180l) {
              @Override
              protected void setAlpha (View view, float value) {
                if ((animatorFlags & ANIMATOR_FLAG_LOCATION) == 0) {
                  super.setAlpha(view, value);
                }
              }
            };
            chatsAnimator.setSupportsChangeAnimations(false);
          }
          chatsView.setItemAnimator(chatsAnimator);
        } else {
          chatsView.setItemAnimator(null);
        }
      }
    }
  }

  @Override
  public RecyclerView provideRecyclerView () {
    return chatsView;
  }

  @Override
  public boolean onKeyboardStateChanged (boolean visible) {
    return super.onKeyboardStateChanged(visible);/*if (composeWrap != null) {
      composeWrap.setVisibility(visible ? View.GONE : View.VISIBLE);
    }*/
  }

  private String getHeaderText () {
    return Lang.getString(getHeaderResource());
  }

  private int getHeaderResource () {
    if (pickerDelegate != null) {
      return pickerDelegate.getTitleStringRes();
    }
    if (filter != null) {
      return R.string.Chats;
    }
    switch (chatList().getConstructor()) {
      case TdApi.ChatListArchive.CONSTRUCTOR:
        return R.string.ArchiveTitle;
      case TdApi.ChatListMain.CONSTRUCTOR:
      default:
        return R.string.general_Messages;
    }
  }

  @Override
  protected boolean useGraySearchHeader () {
    return true;
  }

  @Override
  public void onScrollToTopRequested () {
    if (adapter != null && adapter.hasChats() && chatsView != null) {
      chatsView.stopScroll();

      LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
      int pinnedItemCount = adapter.getHeaderChatCount(true, null);
      int chatItemHeight = ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_CHAT);

      int firstVisiblePosition = manager.findFirstVisibleItemPosition();
      if (firstVisiblePosition == RecyclerView.NO_POSITION) {
        return;
      }

      int totalScrollBy = chatItemHeight * firstVisiblePosition;
      int separatorItemCount = firstVisiblePosition;
      int chatsCount = adapter.getChatCount();

      if (adapter.hasArchive() && chatsCount > 1 && firstVisiblePosition > 0) {
        separatorItemCount--;
        totalScrollBy += (liveLocationHelper != null && liveLocationHelper.isVisible() ? LiveLocationHelper.height() + Screen.dp(1f) : Screen.dp(12f));
        pinnedItemCount--;
        chatsCount--;
      }

      if (!adapter.hasArchive() && liveLocationHelper != null && liveLocationHelper.isVisible() && firstVisiblePosition >= getLiveLocationPosition()) {
        totalScrollBy += LiveLocationHelper.height();
      }

      if (pinnedItemCount != 0 && chatsCount > pinnedItemCount && firstVisiblePosition > pinnedItemCount) {
        separatorItemCount--;
        totalScrollBy += Screen.dp(12f);
      }

      totalScrollBy += separatorItemCount * Screen.separatorSize();

      if (adapter.hasArchive() && hideArchive) {
        totalScrollBy -= chatItemHeight + (liveLocationHelper != null && liveLocationHelper.isVisible() ? Screen.dp(1f) : Screen.dp(12f));
      }

      if (adapter.hasSuggestedChats()) {
        totalScrollBy += ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS);
      }

      View firstView = manager.findViewByPosition(firstVisiblePosition);
      if (firstView != null) {
        totalScrollBy -= manager.getDecoratedTop(firstView) - chatsView.getPaddingTop(); // firstView.getTop();
      }
      chatsView.smoothScrollBy(0, -totalScrollBy);
    }
  }

  protected int calculateTotalScrollContentHeight () {
    int pinnedItemCount = adapter.getHeaderChatCount(true, null);
    int chatHeight = ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_CHAT);

    int chatsCount = adapter.getChatCount();

    int totalScrollBy = chatHeight * chatsCount;
    int separatorItemCount = chatsCount;

    if (adapter.hasArchive() && chatsCount > 1) {
      separatorItemCount--;
      totalScrollBy += (liveLocationHelper != null && liveLocationHelper.isVisible() ? LiveLocationHelper.height() + Screen.dp(1f) : Screen.dp(12f));
      pinnedItemCount--;
      chatsCount--;
    }

    if (!adapter.hasArchive() && liveLocationHelper != null && liveLocationHelper.isVisible()) {
      totalScrollBy += LiveLocationHelper.height();
    }

    if (pinnedItemCount != 0 && chatsCount > pinnedItemCount) {
      separatorItemCount--;
      totalScrollBy += Screen.dp(12f);
    }

    totalScrollBy += separatorItemCount * Screen.separatorSize();

    if (adapter.hasArchive() && hideArchive) {
      totalScrollBy -= chatHeight + (liveLocationHelper != null && liveLocationHelper.isVisible() ? Screen.dp(1f) : Screen.dp(12f));
    }

    totalScrollBy += ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_INFO);

    if (adapter.hasSuggestedChats()) {
      totalScrollBy += ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS);
    }

    return totalScrollBy;
  }

  public void updateNetworkStatus (int state) {
    if (state == ConnectionState.CONNECTED) {
      shareIntentIfReady();
      setName(getHeaderText());
    } else {
      setName(tdlib.connectionStateText());
    }
  }

  @Override
  public int getId () {
    return R.id.controller_chats;
  }

  @Override
  public int getBackButton () {
    return isBaseController() ? BackHeaderButton.TYPE_MENU : BackHeaderButton.TYPE_BACK;
  }

  // TGx101 (user 2026-10-04, variant В1): stories strip above the main chat list; it scrolls away with the list
  // (it follows the first item, so it hides and comes back «красиво и легко») and is gone when there are no stories

  private org.thunderdog.challegram.widget.Tgx101StoriesStrip tgx101StoriesStrip;
  private int tgx101StripHeight;
  /** the header's room above the list (test builds: the chats run on under the header's veil), 0 otherwise */
  private int tgx101Inset;

  /** 0 — nothing under the header yet, 1 — chats have scrolled under it */
  public float tgx101VeilValue () {
    if (tgx101Inset == 0 || chatsView == null) return 0f;
    RecyclerView.LayoutManager lm = chatsView.getLayoutManager();
    View first = lm != null ? lm.findViewByPosition(0) : null;
    if (first == null) return chatsView.canScrollVertically(-1) ? 1f : 0f;
    int stripRoom = chatsView.getPaddingTop() - tgx101Inset; // the stories row above the first chat
    int contentTop = first.getTop() - stripRoom;
    return me.vkryl.core.MathUtils.clamp((tgx101Inset - contentTop) / (float) Screen.dp(24f));
  }

  /** the stories row (header-coloured) stands right under the header: no shadow between them */
  public boolean tgx101StoriesUnderHeader () {
    return tgx101Inset > 0 && tgx101StoriesStrip != null && tgx101StoriesStrip.getVisibility() == View.VISIBLE && tgx101VeilValue() < 1f;
  }
  // user 2026-10-04 «как на офе»: at the top the stories sit folded into a thin row of miniatures; the first pull
  // down unfolds them, the second pull opens search; scrolling the list away folds them again
  private int tgx101StripFullHeight, tgx101StripMiniHeight;
  private boolean tgx101StripExpanded;
  private float tgx101StripExpand; // 0 folded … 1 unfolded
  private android.animation.ValueAnimator tgx101StripAnimator;
  private android.widget.LinearLayout tgx101StripMini;
  // TGx101 (user 2026-10-07 «почему прыгают чаты когда я возвращаюсь», video 19:41): the strip came ~2.5 s after the list
  // and pushed it down — when it was there last time, its room is kept from the start
  private static boolean tgx101StripHadItems;
  private static int tgx101StripLastCount;
  private long tgx101StripCreated;

  private void tgx101AddStoriesStrip (Context context) {
    // every folder tab gets the strip (user's Vivo has no «All chats» tab, 2026-10-04), not the archive, pickers, previews
    int listType = chatList().getConstructor();
    boolean folderOrMain = listType == TdApi.ChatListMain.CONSTRUCTOR || listType == TdApi.ChatListFolder.CONSTRUCTOR;
    // TGx101 (user 2026-10-05 «истории должны отображаться во всех папках»): the built-in tabs (Channels, Groups,
    // Bots, Unread…) are the main list with a ChatFilter — they get the strip too
    if (!folderOrMain || isInForceTouchMode() || pickerDelegate != null) {
      org.thunderdog.challegram.Tgx101Diag.mark("stories strip: not here (list " + listType + ", filter " + (filter != null) + ", picker " + (pickerDelegate != null) + ")");
      return;
    }
    tgx101StripFullHeight = Screen.dp(org.thunderdog.challegram.widget.Tgx101StoriesStrip.HEIGHT_DP);
    tgx101StripMiniHeight = Screen.dp(44f);
    tgx101StripHeight = tgx101StripMiniHeight;
    tgx101StoriesStrip = new org.thunderdog.challegram.widget.Tgx101StoriesStrip(context, tdlib, new org.thunderdog.challegram.widget.Tgx101StoriesStrip.Callback() {
      @Override
      public void onStoryClick (java.util.List<TdApi.ChatActiveStories> ordered, int index) {
        org.thunderdog.challegram.Tgx101Diag.mark("stories: open " + index + " of " + ordered.size());
        Tgx101StoryViewer viewer = new Tgx101StoryViewer(context(), tdlib, new java.util.ArrayList<>(ordered), index);
        viewer.setTargetProvider(storyChatId -> tgx101StoriesStrip != null ? tgx101StoriesStrip.circleOf(storyChatId) : null);
        viewer.setOnClosed(() -> {
          if (tgx101StoriesStrip != null) tgx101StoriesStrip.refresh();
          chatsView.post(ChatsController.this::tgx101SyncStoriesStrip); // after the list's layout, not before it
        });
        viewer.show();
      }

      @Override
      public void onStoryLongClick (View view, TdApi.ChatActiveStories stories) {
        tgx101ShowStoryMenu(stories);
      }

      @Override
      public void onAddStoryClick () {
        Tgx101StoryEditor.pickAndOpen(context(), tdlib);
      }

      @Override
      public void onStripVisibilityChanged (boolean hasItems) {
        if (!hasItems && tgx101StripHadItems && android.os.SystemClock.uptimeMillis() - tgx101StripCreated < 3000) {
          return; // the first answers may be empty while the stories load — keep the placeholders a little
        }
        tgx101StripHadItems = hasItems;
        if (hasItems) tgx101StripLastCount = tgx101StoriesStrip.ordered().size();
        tgx101LayoutStoriesStrip(hasItems && Tgx101Stories.mode() == Tgx101Stories.MODE_STRIP);
        if (Tgx101Stories.mode() == Tgx101Stories.MODE_RINGS) {
          tgx101InvalidateRings();
        }
      }
    });
    Tgx101Stories.handler = new java.lang.ref.WeakReference<>(tgx101StoriesHandler);
    tgx101StoriesStrip.setOrderOnly(); // the circles are in the header's panel; Tgx101Stories.mode() never gives MODE_STRIP
    tgx101StoriesStrip.setVisibility(View.GONE);
    contentView.addView(tgx101StoriesStrip, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, tgx101StripFullHeight, Gravity.TOP));
    tgx101StripMini = new android.widget.LinearLayout(context);
    tgx101StripMini.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    tgx101StripMini.setGravity(Gravity.CENTER_VERTICAL);
    tgx101StripMini.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
    ViewSupport.setThemedBackground(tgx101StripMini, tgx101Inset > 0 ? ColorId.headerBackground : ColorId.filling, this); // test builds: part of the header
    tgx101StripMini.setVisibility(View.GONE);
    tgx101StripMini.setOnClickListener(v -> tgx101SetStripExpanded(true, true));
    contentView.addView(tgx101StripMini, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, tgx101StripMiniHeight, Gravity.TOP));
    chatsView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        tgx101SyncStoriesStrip();
      }

      @Override
      public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_IDLE) tgx101SyncStoriesStrip(); // a padding change put off during the fling
      }
    });
    chatsView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> chatsView.post(this::tgx101SyncStoriesStrip));
    tgx101StripCreated = android.os.SystemClock.uptimeMillis();
    if (tgx101StripHadItems && Tgx101Stories.mode() == Tgx101Stories.MODE_STRIP && !tgx101StoriesStrip.hasItems()) {
      tgx101StoriesStrip.showPlaceholders(Math.max(1, tgx101StripLastCount));
      tgx101LayoutStoriesStrip(true); // the room and empty circles right away; the stories take their places
    }
  }

  private void tgx101LayoutStoriesStrip (boolean hasItems) {
    if (tgx101StoriesStrip == null) return;
    // TGx101 (user 2026-10-08 «после выгрузки в „Каналах“ историй вверху не видно — приходится свайпать выше»): the strip
    // came after the list had been laid out, and the list stayed where it was — under the strip. At the top, stay at the top
    boolean appearing = hasItems && tgx101StoriesStrip.getVisibility() != View.VISIBLE;
    boolean atTop = !chatsView.canScrollVertically(-1) || tgx101FirstVisibleIsTop();
    tgx101StoriesStrip.setVisibility(hasItems ? View.VISIBLE : View.GONE);
    tgx101StripMini.setVisibility(hasItems ? View.VISIBLE : View.GONE);
    if (hasItems) tgx101FillMini();
    chatsView.setClipToPadding(false);
    tgx101ApplyStripHeight();
    if (appearing && atTop && true /* all T changes in the release (user 2026-10-08) */) {
      chatsView.scrollToPosition(0);
    }
  }

  private boolean tgx101FirstVisibleIsTop () {
    RecyclerView.LayoutManager lm = chatsView.getLayoutManager();
    if (!(lm instanceof androidx.recyclerview.widget.LinearLayoutManager)) return false;
    androidx.recyclerview.widget.LinearLayoutManager llm = (androidx.recyclerview.widget.LinearLayoutManager) lm;
    if (llm.findFirstVisibleItemPosition() != 0) return false;
    View first = llm.findViewByPosition(0);
    return first != null && first.getTop() >= chatsView.getPaddingTop() - Screen.dp(4f);
  }

  /** Up to 5 overlapping avatars with rings + «Stories · N» */
  private String tgx101MiniKey = "";

  private void tgx101FillMini () {
    java.util.List<TdApi.ChatActiveStories> ordered = tgx101StoriesStrip.ordered();
    // same five chats and count — keep the avatars (rebuilding on every focus blinked, user 2026-10-05)
    StringBuilder key = new StringBuilder();
    for (int i = 0; i < Math.min(5, ordered.size()); i++) key.append(ordered.get(i).chatId).append(',');
    if (key.toString().equals(tgx101MiniKey) && tgx101StripMini.getChildCount() > 0) return;
    tgx101MiniKey = key.toString();
    tgx101StripMini.removeAllViews();
    // placeholders: grey circles where the avatars will be (user 2026-10-07 23:08)
    int count = ordered.isEmpty() ? Math.min(5, Math.max(1, tgx101StripLastCount)) : Math.min(5, ordered.size());
    for (int i = 0; i < count; i++) {
      android.widget.FrameLayout ringWrap = new android.widget.FrameLayout(context()) {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        { setWillNotDraw(false); p.setStyle(android.graphics.Paint.Style.STROKE); }
        @Override
        protected void dispatchDraw (android.graphics.Canvas c) {
          super.dispatchDraw(c);
          p.setStrokeWidth(Screen.dp(2f));
          p.setColor(tgx101Inset > 0 ? Theme.headerColor() : Theme.fillingColor());
          c.drawCircle(getWidth() / 2f, getHeight() / 2f, getWidth() / 2f - Screen.dp(1f), p);
          p.setStrokeWidth(Screen.dp(1.5f));
          p.setColor(0xff3fa9f5);
          c.drawCircle(getWidth() / 2f, getHeight() / 2f, getWidth() / 2f - Screen.dp(.75f), p);
        }
      };
      if (i < ordered.size()) {
        org.thunderdog.challegram.widget.AvatarView avatar = new org.thunderdog.challegram.widget.AvatarView(context());
        avatar.setChat(tdlib, tdlib.chat(ordered.get(i).chatId));
        ringWrap.addView(avatar, new android.widget.FrameLayout.LayoutParams(Screen.dp(26f), Screen.dp(26f), Gravity.CENTER));
      } else {
        View empty = new View(context());
        android.graphics.drawable.GradientDrawable dot = new android.graphics.drawable.GradientDrawable();
        dot.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        dot.setColor(Theme.getColor(ColorId.placeholder));
        empty.setBackground(dot);
        ringWrap.addView(empty, new android.widget.FrameLayout.LayoutParams(Screen.dp(26f), Screen.dp(26f), Gravity.CENTER));
      }
      android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(Screen.dp(30f), Screen.dp(30f));
      if (i > 0) lp.leftMargin = -Screen.dp(10f);
      tgx101StripMini.addView(ringWrap, lp);
    }
    // user 2026-10-07 23:08: «слова „Истории · 11“ убери вообще» — the avatars alone
  }

  private void tgx101ApplyStripHeight () {
    tgx101StripHeight = Math.round(tgx101StripMiniHeight + (tgx101StripFullHeight - tgx101StripMiniHeight) * tgx101StripExpand);
    boolean visible = tgx101StoriesStrip != null && tgx101StoriesStrip.getVisibility() == View.VISIBLE;
    RecyclerView.LayoutManager plm = chatsView.getLayoutManager();
    boolean scrolledAway = plm != null && plm.findViewByPosition(0) == null && chatsView.canScrollVertically(-1);
    int newPadding = tgx101Inset + tgx101BirthdayRoom + (visible && !scrolledAway ? tgx101StripHeight : 0); // no padding for a strip that's scrolled far away
    if (chatsView.getPaddingTop() != newPadding) {
      // user video 2026-10-08 22:01 «список прыгает… и так постоянно, в каналах тоже»: the strip folding away off screen (or
      // laid out again on coming back to a folder) changed the list's top padding — scrolled down, every chat jumped by
      // the difference. Away from the top the first visible chat now stays where it is
      RecyclerView.LayoutManager lm = chatsView.getLayoutManager();
      androidx.recyclerview.widget.LinearLayoutManager llm = lm instanceof androidx.recyclerview.widget.LinearLayoutManager ? (androidx.recyclerview.widget.LinearLayoutManager) lm : null;
      int pos = llm != null ? llm.findFirstVisibleItemPosition() : RecyclerView.NO_POSITION;
      View firstView = pos != RecyclerView.NO_POSITION ? llm.findViewByPosition(pos) : null;
      boolean keep = firstView != null && !(pos == 0 && firstView.getTop() >= chatsView.getPaddingTop() - Screen.dp(4f)) && (tgx101StripAnimator == null || !tgx101StripAnimator.isRunning());
      int top = firstView != null ? firstView.getTop() : 0;
      chatsView.setPadding(chatsView.getPaddingLeft(), newPadding, chatsView.getPaddingRight(), chatsView.getPaddingBottom());
      if (keep) {
        llm.scrollToPositionWithOffset(pos, top - newPadding);
      }
    }
    tgx101SyncStoriesStrip();
  }

  public void tgx101RelayoutStories () {
    if (tgx101StoriesStrip == null) return;
    org.thunderdog.challegram.Tgx101Diag.mark("stories strip: relayout after search");
    tgx101StripExpanded = false;
    tgx101StripExpand = 0f;
    chatsView.post(() -> {
      tgx101LayoutStoriesStrip(tgx101StoriesStrip.hasItems() && Tgx101Stories.mode() == Tgx101Stories.MODE_STRIP);
      chatsView.scrollToPosition(0);
    });
  }

  public boolean tgx101StoriesFolded () {
    return tgx101StoriesStrip != null && tgx101StoriesStrip.getVisibility() == View.VISIBLE && !tgx101StripExpanded;
  }

  public void tgx101SetStripExpanded (boolean expanded, boolean animated) {
    if (tgx101StripExpanded == expanded) return;
    tgx101StripExpanded = expanded;
    org.thunderdog.challegram.Tgx101Diag.mark("stories strip: " + (expanded ? "unfolded" : "folded"));
    if (tgx101StripAnimator != null) tgx101StripAnimator.cancel();
    float target = expanded ? 1f : 0f;
    if (!animated) {
      tgx101StripExpand = target;
      tgx101ApplyStripHeight();
      return;
    }
    tgx101StripAnimator = android.animation.ValueAnimator.ofFloat(tgx101StripExpand, target);
    tgx101StripAnimator.setDuration(240);
    tgx101StripAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
    tgx101StripAnimator.addUpdateListener(a -> {
      tgx101StripExpand = (float) a.getAnimatedValue();
      tgx101ApplyStripHeight();
      if (expanded) chatsView.scrollToPosition(0);
    });
    tgx101StripAnimator.start();
  }

  /** The strip rides on top of the list: its offset is how far the list has scrolled past its top padding */
  private void tgx101SyncStoriesStrip () {
    if (tgx101StoriesStrip == null || tgx101StoriesStrip.getVisibility() != View.VISIBLE) return;
    RecyclerView.LayoutManager slm = chatsView.getLayoutManager();
    boolean topRowShown = slm != null && slm.findViewByPosition(0) != null;
    // something (search, insets) may reset the list padding: the strip then covered the first chats (user's video 21:08)
    if (chatsView.getPaddingTop() != tgx101Inset + tgx101StripHeight && (topRowShown || !chatsView.canScrollVertically(-1))) {
      org.thunderdog.challegram.Tgx101Diag.mark("stories strip: list padding restored (was " + chatsView.getPaddingTop() + ")");
      tgx101SetListPaddingKeepingPlace(tgx101Inset + tgx101StripHeight);
    }
    // TGx101 (user's video 2026-10-06 12:00 «поломались истории»): computeVerticalScrollOffset() is an estimate from
    // the average row height — after scrolling down and back it was off, the strip stayed hidden over an empty band.
    // The exact offset: how far the first row has moved up from under the strip; any other first row = scrolled away
    int offset;
    RecyclerView.LayoutManager lm = chatsView.getLayoutManager();
    View first = lm != null ? lm.findViewByPosition(0) : null;
    if (first != null) {
      offset = Math.max(0, chatsView.getPaddingTop() - first.getTop());
    } else if (chatsView.isLayoutRequested() && chatsView.canScrollVertically(-1)) {
      // TGx101 (user's video 2026-10-12 13:56 «фантомные появления при переходе на папку»): swiping between folders
      // relays the list out — a scrolled list without its first row showed the strip at the top for a frame. Scrolled
      // down it stays hidden; the next layout syncs it again
      offset = Integer.MAX_VALUE / 2;
      chatsView.post(this::tgx101SyncStoriesStrip);
    } else if (!chatsView.canScrollVertically(-1) || chatsView.isLayoutRequested()) {
      // TGx101 (user's screenshot 2026-10-12 10:35 «после выхода из истории появляется залитая плашка»): right after the
      // story viewer closed the list wasn't laid out yet — no first row, so the folded row was slid up behind the header
      // and its room stayed an empty band. At the top (or before layout) it stays; the next layout syncs it again
      offset = 0;
      chatsView.post(this::tgx101SyncStoriesStrip);
    } else {
      offset = Integer.MAX_VALUE / 2;
      // TGx101 (user's screenshot 2026-10-12 12:56 «опять фантомная плашка»): scrolled far down the strip is gone, but the
      // list kept its top padding for it — rows recycled out of that band left it empty (white with the strip's line).
      // Away from the top there's no padding; it comes back (with the strip) when the first row is near again
      // TGx101 (user's video 2026-10-12 15:22 «первый свайп, когда чаты вверху, не работает»): taking the padding off
      // re-positions the list, which stopped the fling that had just scrolled the strip away — it waits until the list rests
      if (chatsView.getPaddingTop() != tgx101Inset && chatsView.getScrollState() == RecyclerView.SCROLL_STATE_IDLE) {
        org.thunderdog.challegram.Tgx101Diag.mark("stories strip: scrolled away, list padding off");
        tgx101SetListPaddingKeepingPlace(tgx101Inset);
      }
    }
    // scrolled away from the top: fold quietly (it is off screen)
    if (tgx101StripExpanded && offset > tgx101StripHeight && (tgx101StripAnimator == null || !tgx101StripAnimator.isRunning())) {
      tgx101StripExpanded = false;
      tgx101StripExpand = 0f;
      tgx101ApplyStripHeight();
      return;
    }
    float y = tgx101Inset - Math.min(offset, tgx101StripHeight); // under the header's room in test builds
    // the full strip slides down from behind the folded row while unfolding
    tgx101StoriesStrip.setTranslationY(y - (tgx101StripFullHeight - tgx101StripHeight));
    tgx101StoriesStrip.setAlpha(tgx101StripExpand);
    tgx101StripMini.setTranslationY(y);
    tgx101StripMini.setAlpha(1f - tgx101StripExpand);
    tgx101StripMini.setVisibility(tgx101StripExpand >= 1f ? View.INVISIBLE : View.VISIBLE);
    tgx101StripMini.bringToFront();
    tgx101StoriesStrip.bringToFront();
  }

  // TGx101 (user 2026-11-19, mockup «Дни рождения»): the bar over all the chats. It isn't a row (the archive, the live
  // location and the suggestions all count from the first one): it rides above the first row, in the list's top padding

  private Tgx101BirthdayBar tgx101BirthdayBar;
  private int tgx101BirthdayRoom;
  private boolean tgx101BirthdayShown;
  private android.animation.ValueAnimator tgx101BirthdayAnimator;

  @Override
  public void onContactCloseBirthdayUsersChanged (TdApi.CloseBirthdayUser[] birthdayUsers) {
    runOnUiThreadOptional(this::tgx101CheckBirthdays);
  }

  void tgx101CheckBirthdays () {
    if (chatsView == null || isDestroyed()) return;
    for (int i = 0; i < chatsView.getChildCount(); i++) chatsView.getChildAt(i).invalidate(); // the cakes at the avatars
    int listType = chatList().getConstructor();
    if (listType != TdApi.ChatListMain.CONSTRUCTOR && listType != TdApi.ChatListFolder.CONSTRUCTOR || isInForceTouchMode() || pickerDelegate != null) return;
    java.util.List<TdApi.CloseBirthdayUser> today = org.thunderdog.challegram.data.Tgx101Birthdays.forBar(tdlib);
    boolean show = !today.isEmpty();
    if (show) {
      if (tgx101BirthdayBar == null) {
        tgx101BirthdayBar = new Tgx101BirthdayBar(this, this::tgx101PlaceBirthdayBar, () -> {
          org.thunderdog.challegram.data.Tgx101Birthdays.hideBar(tdlib);
          if (parentController != null) parentController.tgx101CheckBirthdays(); else tgx101CheckBirthdays();
          UI.showToast(R.string.Tgx101BirthdayLater, android.widget.Toast.LENGTH_LONG);
        });
        contentView.addView(tgx101BirthdayBar, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(Tgx101BirthdayBar.HEIGHT_DP), Gravity.TOP));
      }
      tgx101BirthdayBar.bind(today);
    }
    if (tgx101BirthdayShown == show) return;
    tgx101BirthdayShown = show;
    if (tgx101BirthdayAnimator != null) tgx101BirthdayAnimator.cancel();
    int to = show ? Screen.dp(Tgx101BirthdayBar.HEIGHT_DP) : 0;
    chatsView.setClipToPadding(false);
    if (show) tgx101BirthdayBar.setVisibility(View.VISIBLE);
    boolean atTop = !chatsView.canScrollVertically(-1) || tgx101FirstVisibleIsTop();
    if (!atTop || !isFocused() && (parentController == null || !parentController.isFocused()) || chatsView.getChildCount() == 0) {
      tgx101SetBirthdayRoom(to, atTop);
      if (!show) tgx101RemoveBirthdayBar();
      return;
    }
    tgx101BirthdayAnimator = android.animation.ValueAnimator.ofInt(tgx101BirthdayRoom, to);
    tgx101BirthdayAnimator.setDuration(200);
    tgx101BirthdayAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
    tgx101BirthdayAnimator.addUpdateListener(a -> tgx101SetBirthdayRoom((int) a.getAnimatedValue(), true));
    tgx101BirthdayAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (!tgx101BirthdayShown) tgx101RemoveBirthdayBar();
      }
    });
    tgx101BirthdayAnimator.start();
  }

  private void tgx101RemoveBirthdayBar () {
    if (tgx101BirthdayBar == null) return;
    tgx101BirthdayBar.destroy();
    contentView.removeView(tgx101BirthdayBar);
    tgx101BirthdayBar = null;
  }

  private void tgx101SetBirthdayRoom (int room, boolean stayAtTop) {
    if (chatsView == null || tgx101BirthdayRoom == room) return;
    int padding = chatsView.getPaddingTop() - tgx101BirthdayRoom + room;
    tgx101BirthdayRoom = room;
    if (stayAtTop) {
      chatsView.setPadding(chatsView.getPaddingLeft(), padding, chatsView.getPaddingRight(), chatsView.getPaddingBottom());
      ((LinearLayoutManager) chatsView.getLayoutManager()).scrollToPositionWithOffset(0, 0);
    } else {
      tgx101SetListPaddingKeepingPlace(padding);
    }
  }

  /** before every frame: right above the first row, wherever the list is */
  private void tgx101PlaceBirthdayBar () {
    if (tgx101BirthdayBar == null || chatsView == null) return;
    LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
    View first = manager != null ? manager.findViewByPosition(0) : null;
    int height = Screen.dp(Tgx101BirthdayBar.HEIGHT_DP);
    float y;
    if (first != null) {
      y = Math.max(-height, manager.getDecoratedTop(first) - height);
    } else {
      y = chatsView.canScrollVertically(-1) ? -height : tgx101Inset + tgx101BirthdayRoom - height;
    }
    if (tgx101BirthdayBar.getTranslationY() != y) tgx101BirthdayBar.setTranslationY(y);
  }

  /** Changes the list's top padding so that the rows on screen stay exactly where they are */
  private void tgx101SetListPaddingKeepingPlace (int padding) {
    RecyclerView.LayoutManager lm = chatsView.getLayoutManager();
    androidx.recyclerview.widget.LinearLayoutManager llm = lm instanceof androidx.recyclerview.widget.LinearLayoutManager ? (androidx.recyclerview.widget.LinearLayoutManager) lm : null;
    int pos = llm != null ? llm.findFirstVisibleItemPosition() : RecyclerView.NO_POSITION;
    View firstView = pos != RecyclerView.NO_POSITION ? llm.findViewByPosition(pos) : null;
    int top = firstView != null ? firstView.getTop() : 0;
    chatsView.setPadding(chatsView.getPaddingLeft(), padding, chatsView.getPaddingRight(), chatsView.getPaddingBottom());
    if (firstView != null && !(pos == 0 && padding > tgx101Inset && !chatsView.canScrollVertically(-1))) {
      llm.scrollToPositionWithOffset(pos, top - padding);
    }
  }

  private final Tgx101Stories.Handler tgx101StoriesHandler = new Tgx101Stories.Handler() {
    @Override
    public void openStoriesOf (long chatId) {
      if (tgx101StoriesStrip == null) return;
      java.util.List<TdApi.ChatActiveStories> ordered = tgx101StoriesStrip.ordered();
      int index = -1;
      for (int i = 0; i < ordered.size(); i++) {
        if (ordered.get(i).chatId == chatId) { index = i; break; }
      }
      if (index == -1) {
        TdApi.ChatActiveStories single = tdlib.getActiveStories(chatId, false, null);
        if (single == null) return;
        ordered = java.util.Collections.singletonList(single);
        index = 0;
      }
      org.thunderdog.challegram.Tgx101Diag.mark("stories: open from avatar " + index);
      Tgx101StoryViewer viewer = new Tgx101StoryViewer(context(), tdlib, new java.util.ArrayList<>(ordered), index);
        viewer.setTargetProvider(storyChatId -> tgx101StoriesStrip != null ? tgx101StoriesStrip.circleOf(storyChatId) : null);
      viewer.setOnClosed(() -> {
        if (tgx101StoriesStrip != null) tgx101StoriesStrip.refresh();
        chatsView.post(ChatsController.this::tgx101SyncStoriesStrip);
      });
      viewer.show();
    }

    @Override
    public void showStoriesMenu (long chatId) {
      TdApi.ChatActiveStories stories = tdlib.getActiveStories(chatId, false, null);
      if (stories != null) tgx101ShowStoryMenu(stories);
    }
  };

  private void tgx101InvalidateRings () {
    for (int i = 0; i < chatsView.getChildCount(); i++) {
      View row = chatsView.getChildAt(i);
      if (row instanceof org.thunderdog.challegram.component.dialogs.ChatView) ((org.thunderdog.challegram.component.dialogs.ChatView) row).tgx101CheckMarks();
    }
  }

  @Override
  public void onFocus () {
    super.onFocus();
    tgx101CheckStorageRow(); // back from the storage's settings, a hidden row, a new saved record
    Tgx101Bird.sync(this);
    // TGx101 (user's log 2026-10-05 15:46): swiped back from a chat with the keyboard up (after scheduling a message,
    // the chat stays open) — the keyboard hung over the chat list; the list has no input, so it goes
    if (filter == null && pickerDelegate == null && getKeyboardState()) {
      org.thunderdog.challegram.Tgx101Diag.mark("chats: keyboard left over from a chat — hidden");
      android.view.View focused = context().getCurrentFocus();
      org.thunderdog.challegram.tool.Keyboard.hide(focused != null ? focused : chatsView);
    }
    if (tgx101StoriesStrip != null) {
      Tgx101Stories.handler = new java.lang.ref.WeakReference<>(tgx101StoriesHandler);
      // the list may have been empty at app start (chats not loaded) — ask again, the callback lays it out
      tgx101StoriesStrip.refresh();
      tgx101LayoutStoriesStrip(tgx101StoriesStrip.hasItems() && Tgx101Stories.mode() == Tgx101Stories.MODE_STRIP);
      tgx101InvalidateRings();
    }
  }

  void tgx101ShowStoryMenu (TdApi.ChatActiveStories stories) {
    final long chatId = stories.chatId;
    final boolean less = Tgx101Stories.isShownLess(chatId);
    final boolean notify = Tgx101Stories.notifiesNewStories(tdlib, chatId);
    TdApi.Chat chat = tdlib.chat(chatId);
    // TGx101 (user 2026-10-05): incognito can be started before opening — «Watch incognito» (Premium)
    if (tdlib.hasPremium()) {
      showOptions(chat != null ? tdlib.chatTitle(chat) : null,
        new int[] {R.id.btn_tgx101StoryIncognito, R.id.btn_tgx101StoryProfile, R.id.btn_tgx101StoryHide, R.id.btn_tgx101StoryLess, R.id.btn_tgx101StoryNotify},
        new String[] {
          Lang.getString(R.string.Tgx101StoryWatchIncognito),
          Lang.getString(R.string.Tgx101StoryProfile),
          Lang.getString(R.string.Tgx101StoryHide),
          Lang.getString(less ? R.string.Tgx101StoryShowNormally : R.string.Tgx101StoryShowLess),
          Lang.getString(notify ? R.string.Tgx101StoryNotifyOff : R.string.Tgx101StoryNotifyOn)
        },
        null,
        new int[] {R.drawable.infanf_baseline_incognito_24, R.drawable.baseline_person_24, R.drawable.baseline_eye_off_24, R.drawable.baseline_arrow_downward_24, notify ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_24},
        (itemView, id) -> {
          if (id == R.id.btn_tgx101StoryIncognito) {
            tdlib.send(new TdApi.ActivateStoryStealthMode(), (ok, error) -> UI.post(() -> {
              if (error != null) {
                UI.showError(error);
              } else {
                org.thunderdog.challegram.Tgx101Diag.mark("stories: incognito before opening");
                tgx101StoriesHandler.openStoriesOf(chatId);
              }
            }));
            return true;
          }
          return tgx101OnStoryMenu(id, chatId, less, notify);
        });
      return;
    }
    showOptions(chat != null ? tdlib.chatTitle(chat) : null,
      new int[] {R.id.btn_tgx101StoryProfile, R.id.btn_tgx101StoryHide, R.id.btn_tgx101StoryLess, R.id.btn_tgx101StoryNotify},
      new String[] {
        Lang.getString(R.string.Tgx101StoryProfile),
        Lang.getString(R.string.Tgx101StoryHide),
        Lang.getString(less ? R.string.Tgx101StoryShowNormally : R.string.Tgx101StoryShowLess),
        Lang.getString(notify ? R.string.Tgx101StoryNotifyOff : R.string.Tgx101StoryNotifyOn)
      },
      null,
      new int[] {R.drawable.baseline_person_24, R.drawable.baseline_eye_off_24, R.drawable.baseline_arrow_downward_24, notify ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_24},
      (itemView, id) -> tgx101OnStoryMenu(id, chatId, less, notify));
  }

  private boolean tgx101OnStoryMenu (int id, long chatId, boolean less, boolean notify) {
    {
      {
        if (id == R.id.btn_tgx101StoryProfile) {
          tdlib.ui().openChatProfile(this, chatId, null, null);
        } else if (id == R.id.btn_tgx101StoryHide) {
          Tgx101Stories.setHidden(tdlib, chatId, true);
          org.thunderdog.challegram.Tgx101Diag.mark("stories: hide " + chatId);
        } else if (id == R.id.btn_tgx101StoryLess) {
          Tgx101Stories.setShownLess(chatId, !less);
          if (tgx101StoriesStrip != null) tgx101StoriesStrip.refresh();
        } else if (id == R.id.btn_tgx101StoryNotify) {
          Tgx101Stories.setNotifyNewStories(tdlib, chatId, !notify);
          UI.showToast(!notify ? R.string.Tgx101StoryNotifyOnDone : R.string.Tgx101StoryNotifyOffDone, android.widget.Toast.LENGTH_SHORT);
        }
        return true;
      }
    }
  }

  private boolean isBaseController () {
    return pickerDelegate == null && ((getArguments() != null && getArguments().isBaseController) || TD.isChatListMain(chatList())); // FIXME replace with indexInStack() == 0
  }

  @Override
  protected int getMenuId () {
    return isBaseController() ? R.id.menu_passcode : isArchiveChatList() ? R.id.menu_archive : R.id.menu_search;
  }

  private boolean isArchiveChatList () {
    return pickerDelegate == null && !isFiltered() && TD.isChatListArchive(chatList());
  }

  @Override
  public View getViewForApplyingOffsets () {
    return chatsView;
  }

  @Override
  public void onPrepareToShow () {
    super.onPrepareToShow();
    if (isBaseController()) {
      if (headerView != null) {
        headerView.updateLockButton(getMenuId());
      }
    }
    updateNetworkStatus(tdlib.connectionState());
    updateSelectButtons();
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_passcode) {
      if (isBaseController()) {
        header.addLockButton(menu);
      }
      Tgx101ProxyQuick.bindSearchHold(this, header.addSearchButton(menu, this), header);
    } else if (id == R.id.menu_archive) {
      header.addButton(menu, R.id.menu_btn_settings, R.drawable.baseline_settings_24, 49f, this, getHeaderIconColorId());
      Tgx101ProxyQuick.bindSearchHold(this, header.addSearchButton(menu, this), header);
    } else if (id == R.id.menu_search) {
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, getSearchHeaderIconColorId(), getSearchBackButtonResource());
    } else if (id == R.id.menu_chatBulkActions) {// Pin / unpin
      // Mute / unmute
      // Delete
      // More

      int totalButtonsCount = 0;
      boolean value;
      int mode;

      int iconColorId = getSelectHeaderIconColorId();

      mode = canPinUnpinSelectedChats();
      header.addButton(menu, R.id.menu_btn_pinUnpin, mode == ACTION_MODE_ALL_ENABLED ? R.drawable.deproko_baseline_pin_undo_24 : R.drawable.deproko_baseline_pin_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = shouldShowPin(mode)) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;

      mode = canMuteUnmuteSelectedChats();
      header.addButton(menu, R.id.menu_btn_muteUnmute, mode == ACTION_MODE_ALL_ENABLED ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = mode != ACTION_MODE_NONE) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;

      mode = canDeleteSelectedChats();
      header.addDeleteButton(menu, this, iconColorId)
        .setVisibility((value = mode != ACTION_MODE_NONE && mode != ACTION_MODE_MIXED) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;

      header.addMoreButton(menu, this, getSelectHeaderIconColorId());
    }
  }

  public final void updateSelectButtons () {
    NavigationController navigation = getParentOrSelf().navigationController();
    HeaderView headerView = navigation != null ? navigation.getHeaderView() : null;
    if (headerView != null) {
      int totalButtonsCount = 0;
      boolean value;
      int mode;
      mode = canPinUnpinSelectedChats();
      headerView.updateButton(R.id.menu_chatBulkActions, R.id.menu_btn_pinUnpin, (value = shouldShowPin(mode)) ? View.VISIBLE : View.GONE, mode == ACTION_MODE_ALL_ENABLED ? R.drawable.deproko_baseline_pin_undo_24 : R.drawable.deproko_baseline_pin_24);
      if (value) totalButtonsCount++;
      mode = canMuteUnmuteSelectedChats();
      headerView.updateButton(R.id.menu_chatBulkActions, R.id.menu_btn_muteUnmute, (value = mode != ACTION_MODE_NONE) ? View.VISIBLE : View.GONE, mode == ACTION_MODE_ALL_ENABLED ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_24);
      if (value) totalButtonsCount++;
      mode = canDeleteSelectedChats();
      headerView.updateButton(R.id.menu_chatBulkActions, R.id.menu_btn_delete, (value = mode != ACTION_MODE_NONE && mode != ACTION_MODE_MIXED) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
    }
  }

  private static final int ACTION_MODE_NONE = 0;
  private static final int ACTION_MODE_ALL_ENABLED = 1;
  private static final int ACTION_MODE_ALL_DISABLED = 2;
  private static final int ACTION_MODE_MIXED = 3;

  private int getActionMode (Filter<TdApi.Chat> filter, @Nullable Filter<TdApi.Chat> ignoreFilter) {
    if (selectedChats == null || selectedChats.size() == 0)
      return ACTION_MODE_NONE;
    boolean baseValue = false;
    int count = 0;
    for (int i = 0; i < selectedChats.size(); i++) {
      TdApi.Chat chat = tdlib.chatStrict(selectedChats.keyAt(i));
      if (ignoreFilter != null && !ignoreFilter.accept(chat))
        continue;
      boolean value = filter.accept(chat);
      if (count == 0) {
        baseValue = value;
      } else if (value != baseValue) {
        return ACTION_MODE_MIXED;
      }
      count++;
    }
    return count == 0 ? ACTION_MODE_NONE : baseValue ? ACTION_MODE_ALL_ENABLED : ACTION_MODE_ALL_DISABLED;
  }

  private boolean shouldShowPin (int mode) {
    return mode != ACTION_MODE_NONE && mode != ACTION_MODE_MIXED;
  }

  private int canDeleteSelectedChats () {
    return getActionMode(chat -> tdlib.isSelfChat(chat.id), tdlib::chatAvailable);
  }

  private int canPinUnpinSelectedChats () {
    return getActionMode(chat -> ChatPosition.isPinned(chat, chatList), null);
  }

  private int canMuteUnmuteSelectedChats () {
    return getActionMode(tdlib::chatNotificationsEnabled, chat -> !tdlib.isSelfChat(chat.id));
  }

  @Override
  protected int getSelectMenuId () {
    return R.id.menu_chatBulkActions;
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_search) {
      openSearchMode();
    } else if (id == R.id.menu_btn_settings) {
      if (isArchiveChatList()) {
        SettingsArchiveChatListController c = new SettingsArchiveChatListController(context, tdlib);
        navigateTo(c);
      }
    } else if (id == R.id.menu_btn_clear) {
      clearSearchInput();
    } else if (id == R.id.menu_btn_more) {
      if (selectedChats == null || selectedChats.isEmpty()) {
        return;
      }
      // Archive / unarchive
      // Mark as Read / Unread
      // Report
      // Clear History
      // Block user
      // Clear from cache?

      int size = 2;
      IntList ids = new IntList(size);
      StringList strings = new StringList(size);
      IntList icons = new IntList(size);

      int canArchive = 0, canUnarchive = 0;
      int canMarkAsRead = 0, canMarkAsUnread = 0;
      int canReportSpam = 0;
      int canBlock = 0, canUnblock = 0;
      int canClearHistory = 0;
      for (int i = 0; i < selectedChats.size(); i++) {
        TdApi.Chat chat = selectedChats.valueAt(i);
        if (tdlib.canArchiveOrUnarchiveChat(chat)) {
          if (ChatPosition.isArchived(chat)) {
            canUnarchive++;
          } else {
            canArchive++;
          }
        }
        if (!tdlib.isSelfChat(chat.id) && tdlib.canClearHistory(chat)) {
          canClearHistory++;
        }
        if (tdlib.canMarkAsRead(chat)) {
          canMarkAsRead++;
        } else {
          canMarkAsUnread++;
        }
        if (tdlib.canReportChatSpam(chat))
          canReportSpam++;
        TdApi.BlockList blockList = tdlib.chatBlockList(chat);
        if (blockList != null && blockList.getConstructor() == TdApi.BlockListMain.CONSTRUCTOR) {
          canUnblock++;
        } else {
          canBlock++;
        }
      }

      if (selectedChats.size() < tdlib.getCounter(chatList()).totalChatCount) {
        ids.append(R.id.more_btn_selectAll);
        strings.append(R.string.SelectMore);
        icons.append(R.drawable.baseline_playlist_add_check_24);
      }

      if (canArchive + canUnarchive > 0) {
        ids.append(canUnarchive > 0 ? R.id.more_btn_unarchive : R.id.more_btn_archive);
        strings.append(canUnarchive > 0 ? R.string.Unarchive : R.string.Archive);
        icons.append(canUnarchive > 0 ? R.drawable.baseline_unarchive_24 : R.drawable.baseline_archive_24);
      }

      if (Settings.instance().chatFoldersEnabled()) {
        if (TD.isChatListMain(chatList()) || TD.isChatListArchive(chatList())) {
          ids.append(R.id.more_btn_addToFolder);
          strings.append(R.string.AddToFolder);
          icons.append(R.drawable.templarian_baseline_folder_plus_24);
        } else if (TD.isChatListFolder(chatList())) {
          ids.append(R.id.more_btn_removeFromFolder);
          strings.append(R.string.RemoveFromFolder);
          icons.append(R.drawable.templarian_baseline_folder_remove_24);
        }
      }

      if (canMarkAsRead > 0) {
        ids.append(R.id.more_btn_markAsRead);
        strings.append(R.string.MarkAsRead);
        icons.append(Config.ICON_MARK_AS_READ);
      } else if (canMarkAsUnread > 0) {
        ids.append(R.id.more_btn_markAsUnread);
        strings.append(R.string.MarkAsUnread);
        icons.append(Config.ICON_MARK_AS_UNREAD);
      }

      if (canReportSpam == selectedChats.size()) {
        ids.append(R.id.more_btn_report);
        strings.append(R.string.Report);
        icons.append(R.drawable.baseline_report_24);
      }

      if (canUnblock > 0) {
        ids.append(R.id.more_btn_unblock);
        strings.append(R.string.Unblock);
        icons.append(R.drawable.baseline_block_24);
      } else if (canBlock == selectedChats.size()) {
        ids.append(R.id.more_btn_block);
        strings.append(R.string.BlockContact);
        icons.append(R.drawable.baseline_block_24);
      }

      if (canClearHistory == selectedChats.size()) {
        ids.append(R.id.more_btn_clearHistory);
        strings.append(R.string.ClearHistory);
        icons.append(R.drawable.baseline_delete_24);
      }

      ids.append(R.id.more_btn_clearCache);
      strings.append(R.string.DeleteChatCache);
      icons.append(R.drawable.templarian_baseline_broom_24);

      getParentOrSelf().showMore(ids.get(), strings.get(), icons.get());
    } else if (id == R.id.menu_btn_pinUnpin) {
      // TGx101: chats pinned on this phone only — the pin button unpins them
      boolean allLocal = selectedChats.size() > 0;
      for (int i = 0; i < selectedChats.size(); i++) {
        if (!org.thunderdog.challegram.telegram.Tgx101LocalPins.isPinned(tdlib, chatList, selectedChats.keyAt(i))) {
          allLocal = false;
          break;
        }
      }
      if (allLocal) {
        showOptions(Lang.getString(R.string.Tgx101LocalUnpin), new int[] {R.id.btn_tgx101LocalUnpin, R.id.btn_cancel}, new String[] {Lang.getString(R.string.Tgx101LocalUnpin), Lang.getString(R.string.Cancel)}, null, new int[] {R.drawable.deproko_baseline_pin_undo_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
          if (optionId == R.id.btn_tgx101LocalUnpin) {
            for (int i = 0; i < selectedChats.size(); i++) {
              org.thunderdog.challegram.telegram.Tgx101LocalPins.setPinned(tdlib, chatList, selectedChats.keyAt(i), false);
            }
            onSelectionActionComplete();
          }
          return true;
        });
        return;
      }
      int mode = canPinUnpinSelectedChats();
      int cloudPinCount = 0, secretPinCount = 0;
      long lastChatId = 0;
      if (mode != ACTION_MODE_NONE) {
        for (int i = 0; i < selectedChats.size(); i++) {
          if (mode == ACTION_MODE_MIXED && ChatPosition.isPinned(selectedChats.valueAt(i), chatList))
            continue;
          lastChatId = selectedChats.keyAt(i);
          if (ChatId.isSecret(lastChatId))
            secretPinCount++;
          else
            cloudPinCount++;
        }
      }
      if ((cloudPinCount + secretPinCount) == 1 && tdlib.chatPinned(chatList, lastChatId)) {
        tdlib.ui().processChatAction(this, chatList(), selectedChats.keyAt(0), null, new TdApi.MessageSourceChatList(), R.id.btn_pinUnpinChat,
          this::onSelectionActionComplete);
        return;
      }
      if (cloudPinCount > 0 || secretPinCount > 0) {
        boolean isUnpin = mode == ACTION_MODE_ALL_ENABLED;
        int maxPinnedCount = chatList().getConstructor() == TdApi.ChatListMain.CONSTRUCTOR ? tdlib.pinnedChatsMaxCount() : tdlib.pinnedArchivedChatsMaxCount();
        int pinnedCloudCount = adapter.getPinnedChatCount(false), pinnedSecretCount = adapter.getPinnedChatCount(true);
        if (!isUnpin && (pinnedCloudCount + cloudPinCount > maxPinnedCount || pinnedSecretCount + secretPinCount > maxPinnedCount)) {
          CharSequence message = chatList().getConstructor() == TdApi.ChatListMain.CONSTRUCTOR ? Lang.pluralBold(R.string.PinTooMuchWarn, maxPinnedCount) : Lang.plural(R.string.ErrorPinnedChatsLimit, maxPinnedCount);
          // TGx101: over Telegram's limit — offer pinning on this phone only
          showOptions(message, new int[] {R.id.btn_tgx101LocalPin, R.id.btn_cancel}, new String[] {Lang.getString(R.string.Tgx101LocalPin), Lang.getString(R.string.Cancel)}, null, new int[] {R.drawable.deproko_baseline_pin_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
            if (optionId == R.id.btn_tgx101LocalPin) {
              for (int i = 0; i < selectedChats.size(); i++) {
                long chatId = selectedChats.keyAt(i);
                if (!ChatPosition.isPinned(selectedChats.valueAt(i), chatList)) {
                  org.thunderdog.challegram.telegram.Tgx101LocalPins.setPinned(tdlib, chatList, chatId, true);
                }
              }
              UI.showToast(R.string.Tgx101LocalPinned, android.widget.Toast.LENGTH_SHORT);
              onSelectionActionComplete();
            }
            return true;
          });
          return;
        }
        showOptions((secretPinCount + cloudPinCount) == 1 ? tdlib.chatTitle(lastChatId) : Lang.pluralBold(isUnpin ? R.string.UnpinXChats : R.string.PinXChats, secretPinCount + cloudPinCount), new int[] {
          R.id.btn_pinUnpinChat,
          R.id.btn_cancel
        }, new String[] {
          Lang.getString(isUnpin ? R.string.UnpinFromTop : R.string.PinToTop),
          Lang.getString(R.string.Cancel)
        }, null, new int[] {isUnpin ? R.drawable.deproko_baseline_pin_undo_24 : R.drawable.deproko_baseline_pin_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
          if (optionId == R.id.btn_pinUnpinChat) {
            if (isUnpin) {
              int remainingCount = selectedChats.size();
              for (int i = 0; i < selectedChats.size(); i++) {
                if (!ChatPosition.isPinned(selectedChats.valueAt(i), chatList)) {
                  remainingCount--;
                }
              }
              AtomicInteger remaining = new AtomicInteger(remainingCount);
              Client.ResultHandler handler = object -> {
                switch (object.getConstructor()) {
                  case TdApi.Ok.CONSTRUCTOR:
                    if (remaining.decrementAndGet() == 0) {
                      tdlib.ui().post(this::onSelectionActionComplete);
                    }
                    break;
                  case TdApi.Error.CONSTRUCTOR:
                    UI.showError(object);
                    break;
                }
              };
              for (int i = 0; i < selectedChats.size(); i++) {
                long chatId = selectedChats.keyAt(i);
                if (ChatPosition.isPinned(selectedChats.valueAt(i), chatList)) {
                  tdlib.client().send(new TdApi.ToggleChatIsPinned(chatList, chatId, false), handler);
                }
              }
            } else {
              List<Long> pinnedChats = tdlib.getPinnedChats(chatList);
              TdApi.Chat[] chats = ArrayUtils.asArray(selectedChats, new TdApi.Chat[selectedChats.size()]);
              Td.sort(chats, chatList);
              for (TdApi.Chat chat : chats) {
                if (!ChatPosition.isPinned(chat, chatList)) {
                  pinnedChats.add(chat.id);
                }
              }
              performSelectAction(new TdApi.SetPinnedChats(chatList, ArrayUtils.asArray(pinnedChats)));
            }
          }
          return true;
        });
      }
    } else if (id == R.id.menu_btn_muteUnmute) {/*if (getSelectedChatCount() == 1) {
          tdlib.ui().processChatAction(this, selectedChats.keyAt(0), R.id.btn_notifications, this::onSelectionActionComplete);
          return;
        }*/

      int mode = canMuteUnmuteSelectedChats();
      switch (mode) {
        case ACTION_MODE_ALL_ENABLED: {
          // Mute all

          int muteCount = 0;
          boolean hasBlocked = false;

          SparseIntArray scopeCounters = new SparseIntArray(3);
          for (int i = 0; i < selectedChats.size(); i++) {
            TdApi.Chat chat = selectedChats.valueAt(i);
            if (!tdlib.isSelfChat(chat.id)) {
              muteCount++;

              TdApi.ScopeNotificationSettings scopeNotificationSettings = tdlib.scopeNotificationSettings(chat);
              int count = scopeCounters.get(scopeNotificationSettings.getConstructor());
              scopeCounters.put(scopeNotificationSettings.getConstructor(), count + 1);
              if (!hasBlocked && tdlib.notifications().areNotificationsBlocked(chat.id, true))
                hasBlocked = true;
            }
          }
          TdApi.ScopeNotificationSettings defaultSettings = scopeCounters.size() == 3 ? tdlib.scopeNotificationSettings(Td.constructNotificationSettingsScope(scopeCounters.keyAt(0))) : null;

          RunnableInt act = muteFor -> {
            int mutedCount = 0;
            for (int i = 0; i < selectedChats.size(); i++) {
              TdApi.Chat chat = selectedChats.valueAt(i);
              if (tdlib.isSelfChat(chat.id))
                continue;
              if (muteFor == -1) {
                chat.notificationSettings.useDefaultMuteFor = true;
                tdlib.setChatNotificationSettings(chat.id, chat.notificationSettings);
              } else {
                tdlib.setMuteFor(chat.id, muteFor);
              }
              mutedCount++;
            }
            UI.showToast(Lang.plural(R.string.MutedXChats, mutedCount), Toast.LENGTH_SHORT);
            onSelectionActionComplete();
          };

          int size = 3;
          IntList ids = new IntList(size);
          IntList icons = new IntList(size);
          IntList colors = hasBlocked ? new IntList(size) : null;
          StringList strings = new StringList(size);
          TdlibUi.fillMuteOptions(ids, icons, strings, colors, false, defaultSettings == null || !TD.isMutedForever(defaultSettings.muteFor), true, false, false, defaultSettings != null ? TdlibUi.getValueForSettings(defaultSettings.muteFor, true) : null, hasBlocked);
          showOptions(Lang.pluralBold(R.string.MuteXChats, muteCount), ids.get(), strings.get(), colors != null ? colors.get() : null, icons.get(), (itemView, optionId) -> {
            act.runWithInt(optionId == R.id.btn_menu_resetToDefault ? -1 : TdlibUi.getMuteDurationForId(optionId));
            return true;
          });
          break;
        }
        case ACTION_MODE_ALL_DISABLED:
        case ACTION_MODE_MIXED: {
          // Unmute all

          int overrideCount = 0;
          int unmuteCount = 0;
          int minScopeMute = 0;

          for (int i = 0; i < selectedChats.size(); i++) {
            TdApi.Chat chat = selectedChats.valueAt(i);
            if (tdlib.isSelfChat(chat.id))
              continue;
            if (tdlib.chatMuteFor(chat) > 0) {
              unmuteCount++;
            }
            int scopeMute = tdlib.scopeNotificationSettings(chat).muteFor;
            if (scopeMute > 0) {
              minScopeMute = overrideCount == 0 ? scopeMute : Math.min(scopeMute, minScopeMute);
              overrideCount++;
            }
          }

          Runnable act = () -> {
            int unmutedCount = 0, overriddenCount = 0;
            for (int i = 0; i < selectedChats.size(); i++) {
              TdApi.Chat chat = selectedChats.valueAt(i);
              if (tdlib.isSelfChat(chat.id))
                continue;
              if (tdlib.chatMuteFor(chat) > 0)
                unmutedCount++;
              if (tdlib.scopeNotificationSettings(chat).muteFor > 0)
                overriddenCount++;
              tdlib.setMuteFor(chat.id, 0);
            }
            UI.showToast(Lang.plural(overriddenCount > 0 ? R.string.NotificationsOnXChats : R.string.UnmutedXChats, unmutedCount), Toast.LENGTH_SHORT);
            onSelectionActionComplete();
          };
          if (overrideCount > 0) {
            showOptions(Lang.getString(selectedChats.size() > overrideCount ? R.string.NotificationsEnableOverride3 : R.string.NotificationsEnableOverride2, Lang.lowercase(TdlibUi.getValueForSettings(minScopeMute))),
              new int[] {R.id.btn_unmute, R.id.btn_cancel},
              new String[] {Lang.plural(R.string.EnableNotifications2, unmuteCount), Lang.getString(R.string.Cancel)}, null,
              new int[] {R.drawable.baseline_notifications_24, R.drawable.baseline_cancel_24},
              (v, optionId) -> {
                if (optionId == R.id.btn_unmute) {
                  act.run();
                }
                return true;
              }
            );
          } else {
            act.run();
          }
        }
        break;
      }
    } else if (id == R.id.menu_btn_delete) {
      bulkDeleteChat(false);
    }
  }

  private void bulkDeleteChat (boolean clearHistory) {
    long lastChatId = 0;
    int count = 0;
    for (int i = 0; i < selectedChats.size(); i++) {
      if (tdlib.chatAvailable(selectedChats.valueAt(i))) {
        count++;
        lastChatId = selectedChats.keyAt(i);
      }
    }
    if (count == 1) {
      tdlib.ui().processChatAction(this, chatList(), lastChatId, null, new TdApi.MessageSourceChatList(), clearHistory ? R.id.btn_clearChatHistory : R.id.btn_removeChatFromList, this::onSelectionActionComplete);
      return;
    }

    int revokeCount = 0;
    int losingAdminRights = 0;
    int closingSecretChatCount = 0;
    int noReturnGroupCount = 0, noReturnChannelCount = 0;
    int totalCount = 0;

    for (int i = 0; i < selectedChats.size(); i++) {
      TdApi.Chat chat = selectedChats.valueAt(i);
      if (!tdlib.chatAvailable(chat))
        continue;
      totalCount++;
      if (tdlib.canRevokeChat(chat.id)) {
        revokeCount++;
      }
      if (!clearHistory && ChatId.isSecret(chat.id)) {
        TdApi.SecretChat secretChat = tdlib.chatToSecretChat(chat.id);
        if (secretChat != null && secretChat.state.getConstructor() != TdApi.SecretChatStateClosed.CONSTRUCTOR) {
          closingSecretChatCount++;
        }
      }
      TdApi.ChatMemberStatus status = tdlib.chatStatus(chat.id);
      if (status != null) {
        if (TD.isAdmin(status)) {
          losingAdminRights++;
        }
      }
      if (!tdlib.isUserChat(chat) && !tdlib.chatPublic(chat.id)) {
        if (tdlib.isChannelChat(chat))
          noReturnChannelCount++;
        else
          noReturnGroupCount++;
      }
    }

    SpannableStringBuilder info = new SpannableStringBuilder(Lang.pluralBold(clearHistory ? R.string.ClearXHistoriesConfirm : R.string.DeleteXChatsConfirm, totalCount));

    if (noReturnChannelCount + noReturnGroupCount + losingAdminRights > 0 || (!clearHistory && closingSecretChatCount > 0)) {
      info.append("\n");
      if (losingAdminRights > 0)
        info.append("\n").append(Lang.pluralBold(R.string.LosingXAdminRights, losingAdminRights));
      if (noReturnChannelCount + noReturnGroupCount > 0)
        info.append("\n").append(Lang.pluralBold(noReturnChannelCount == 0 ? R.string.LeaveXPrivateGroup : noReturnGroupCount == 0 ? R.string.LeaveXPrivateChannel : R.string.LeaveXChats, noReturnChannelCount + noReturnGroupCount));
      if (!clearHistory && closingSecretChatCount > 0)
        info.append("\n").append(Lang.pluralBold(R.string.ClosingXSecretChats, closingSecretChatCount));
    }

    String actionStr = Lang.plural(clearHistory ? R.string.ClearXHistories : R.string.DeleteXChats, selectedChats.size());

    RunnableBool deleter = needRevoke -> {
      showOptions(Lang.getString(R.string.NoUndoWarn), new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {actionStr, Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {clearHistory ? R.drawable.templarian_baseline_broom_24 : R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
        if (optionId == R.id.btn_delete) {
          final int size = selectedChats.size();
          AtomicInteger remaining = new AtomicInteger(size);
          Runnable after = () -> {
            if (remaining.decrementAndGet() == 0) {
              UI.showToast(Lang.plural(clearHistory ? R.string.ClearedXHistories : R.string.DeletedXChats, size), Toast.LENGTH_SHORT);
              onSelectionActionComplete();
            }
          };
          for (int i = 0; i < size; i++) {
            tdlib.deleteChat(selectedChats.keyAt(i), needRevoke, after);
          }
        }
        return true;
      });
    };

    if (revokeCount > 0) {
      showSettings(new SettingsWrapBuilder(R.id.btn_removeChatFromList)
        .setAllowResize(false)
        .addHeaderItem(info)
        .setRawItems(new ListItem[]{
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_clearChatHistory, 0, Lang.pluralBold(R.string.RevokeForX, revokeCount), R.id.btn_clearChatHistory, false)
        })
        .setSaveColorId(ColorId.textNegative)
        .setSaveStr(clearHistory ? R.string.ClearHistoryBtn : R.string.Delete)
        .setIntDelegate((id, result) -> {
          boolean needRevoke = result.get(R.id.btn_clearChatHistory) == R.id.btn_clearChatHistory;
          deleter.runWithBool(needRevoke);
        })
      );
    } else {
      showOptions(info,
        new int[]{R.id.btn_delete, R.id.btn_cancel},
        new String[]{actionStr, Lang.getString(R.string.Cancel)},
        new int[]{OptionColor.RED, OptionColor.NORMAL},
        new int[]{R.drawable.templarian_baseline_broom_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
          if (optionId == R.id.btn_delete) {
            deleter.runWithBool(false);
          }
          return true;
        });
    }
  }

  @Override
  public void onMoreItemPressed (int id) {
    if (id == R.id.more_btn_addToFolder) {
      long[] selectedChatIds = ArrayUtils.keys(selectedChats);
      tdlib.ui().showAddChatsToFolderOptions(this, selectedChatIds, this::onSelectionActionComplete);
      // break;
    } else if (id == R.id.more_btn_removeFromFolder) {
      TdApi.ChatList chatList = chatList();
      if (TD.isChatListFolder(chatList)) {
        int chatFolderId = ((TdApi.ChatListFolder) chatList).chatFolderId;
        long[] selectedChatIds = ArrayUtils.keys(selectedChats);
        tdlib.ui().removeChatsFromChatFolder(chatFolderId, selectedChatIds);
      }
      onSelectionActionComplete();
      // break;
    } else if (
      id == R.id.more_btn_archive ||
      id == R.id.more_btn_unarchive ||
      id == R.id.more_btn_markAsRead ||
      id == R.id.more_btn_markAsUnread ||
      id == R.id.more_btn_report ||
      id == R.id.more_btn_block ||
      id == R.id.more_btn_unblock) {
      final int completeStr, count;
      int botCount = 0;
      if (id == R.id.more_btn_archive || id == R.id.more_btn_unarchive) {
        boolean isUnarchive = id == R.id.more_btn_unarchive;
        count = getSelectedChatCount();
        completeStr = count == 1 ? 0 : isUnarchive ? R.string.UnarchivedXChats : R.string.ArchivedXChats; // one chat: showArchiveHint tells
      } else if (id == R.id.more_btn_markAsRead) {
        completeStr = R.string.ReadAllChatsDone;
        count = getSelectedChatCount();
      } else if (id == R.id.more_btn_markAsUnread) {
        completeStr = R.string.MarkedXChats;
        count = getSelectedChatCount();
      } else if (id == R.id.more_btn_report) {
        completeStr = 0; // R.string.ReportedXChats;
        count = getSelectedChatCount();
      } else if (id == R.id.more_btn_block || id == R.id.more_btn_unblock) {
        Set<Long> userIds = new HashSet<>();
        for (int i = 0; i < selectedChats.size(); i++) {
          long userId = tdlib.chatUserId(selectedChats.valueAt(i));
          userIds.add(userId);
          if (tdlib.cache().userBot(userId)) {
            botCount++;
          }
        }
        count = userIds.size();
        completeStr = count == botCount ? (id == R.id.more_btn_unblock ? R.string.UnblockedXBots : R.string.BlockedXBots) : id == R.id.more_btn_unblock ? R.string.UnblockedXUsers : R.string.BlockedXUsers;
      } else {
        return;
      }
      Runnable onDone = () -> {
        if (completeStr != 0) {
          UI.showToast(Lang.plural(completeStr, count), Toast.LENGTH_SHORT);
        }
        onSelectionActionComplete();
      };
      if (count == 1) {
        int simpleActionId = 0;
        if (id == R.id.more_btn_markAsUnread) {
          simpleActionId = R.id.btn_markChatAsUnread;
        } else if (id == R.id.more_btn_markAsRead) {
          simpleActionId = R.id.btn_markChatAsRead;
        } else if (id == R.id.more_btn_archive || id == R.id.more_btn_unarchive) {
          simpleActionId = R.id.btn_archiveUnarchiveChat;
        } else if (id == R.id.more_btn_report) {
          TdlibUi.reportChat(getParentOrSelf(), selectedChats.keyAt(0), null, null, onDone, true);
          return;
        }
        if (simpleActionId != 0) {
          tdlib.ui().processChatAction(this, chatList(), selectedChats.keyAt(0), null, new TdApi.MessageSourceChatList(), simpleActionId, onDone);
          return;
        }
      }
      AtomicInteger remaining = new AtomicInteger(selectedChats.size());
      Runnable after = () -> {
        if (remaining.decrementAndGet() == 0) {
          tdlib.ui().post(onDone);
        }
      };
      if (id == R.id.more_btn_unarchive || id == R.id.more_btn_archive) {
        boolean isUnarchive = id == R.id.more_btn_unarchive;
        int chatsCount = selectedChats.size();
        tdlib.ui().checkNeedArchiveInFolderHint(chatList, isUnarchive, needHint -> {
          CharSequence hint;
          if (needHint) {
            hint = Lang.pluralBold(isUnarchive ? R.string.UnarchiveXChatsInFolder : R.string.ArchiveXChatsInFolder, chatsCount);
          } else {
            hint = Lang.pluralBold(isUnarchive ? R.string.UnarchiveXChats : R.string.ArchiveXChats, chatsCount);
          }
          showOptions(
            hint,
            new int[] {R.id.btn_archiveUnarchiveChat, R.id.btn_cancel},
            new String[] {Lang.getString(isUnarchive ? R.string.Unarchive : R.string.Archive), Lang.getString(R.string.Cancel)}, null,
            new int[] {isUnarchive ? R.drawable.baseline_unarchive_24 : R.drawable.baseline_archive_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
              if (optionId == R.id.btn_archiveUnarchiveChat) {
                TdApi.ChatList chatList = isUnarchive ? new TdApi.ChatListMain() : new TdApi.ChatListArchive();
                for (int i = 0; i < selectedChats.size(); i++) {
                  tdlib.client().send(new TdApi.AddChatToList(selectedChats.keyAt(i), chatList), result -> {
                    switch (result.getConstructor()) {
                      case TdApi.Ok.CONSTRUCTOR:
                        after.run();
                        break;
                      case TdApi.Error.CONSTRUCTOR:
                        UI.showError(result);
                        break;
                    }
                  });
                }
              }
              return true;
            }
          );
        });
      } else if (id == R.id.more_btn_report) {
        long[] chatIds = ArrayUtils.keys(selectedChats);
        TdlibUi.reportChats(getParentOrSelf(), chatIds, onDone, null);
      } else if (id == R.id.more_btn_block || id == R.id.more_btn_unblock) {
        boolean isUnblock = id == R.id.more_btn_unblock;
        if (isUnblock) {
          for (int i = selectedChats.size() - 1; i >= 0; i--) {
            long chatId = selectedChats.keyAt(i);
            tdlib.unblockSender(tdlib.sender(chatId), tdlib.okHandler());
          }
        } else {
          showOptions(
            Lang.pluralBold(botCount == count ? R.string.BlockXBots : R.string.BlockXUsers, count),
            new int[] {R.id.btn_blockSender, R.id.btn_cancel},
            new String[] {Lang.getString(R.string.BlockContact), Lang.getString(R.string.Cancel)},
            new int[] {OptionColor.RED, OptionColor.NORMAL},
            new int[] {R.drawable.baseline_block_24, R.drawable.baseline_cancel_24},
            (v, optionId) -> {
              if (optionId == R.id.btn_unblockSender || optionId == R.id.btn_blockSender) {
                for (int i = selectedChats.size() - 1; i >= 0; i--) {
                  long chatId = selectedChats.keyAt(i);
                  TdApi.MessageSender sender = tdlib.sender(chatId);
                  tdlib.blockSender(sender, optionId == R.id.btn_blockSender ? new TdApi.BlockListMain() : null, tdlib.okHandler(after));
                }
              }
              return true;
            }
          );
        }
      } else {
        for (int i = 0; i < selectedChats.size(); i++) {
          if (id == R.id.more_btn_markAsRead) {
            tdlib.markChatAsRead(selectedChats.keyAt(i), new TdApi.MessageSourceChatList(), true, after);
          } else if (id == R.id.more_btn_markAsUnread) {
            tdlib.markChatAsUnread(selectedChats.valueAt(i), after);
          }
        }
      }
    } else if (id == R.id.more_btn_selectAll) {
      int canMarkAsRead = 0;
      for (int i = 0; i < selectedChats.size(); i++) {
        TdApi.Chat chat = selectedChats.valueAt(i);
        if (tdlib.canMarkAsRead(chat)) {
          canMarkAsRead++;
        }
      }

      IntList ids = new IntList(3);
      StringList strings = new StringList(3);
      IntList icons = new IntList(3);

      ids.append(R.id.btn_selectAll);
      strings.append(R.string.SelectAll);
      icons.append(R.drawable.baseline_playlist_add_check_24);

      if (canMarkAsRead == selectedChats.size() && canMarkAsRead < tdlib.getCounter(chatList()).chatCount) {
        ids.append(R.id.btn_selectUnread);
        strings.append(R.string.SelectUnread);
        icons.append(Config.ICON_MARK_AS_UNREAD);
      }

      ids.append(R.id.btn_selectMuted);
      strings.append(R.string.SelectMuted);
      icons.append(R.drawable.baseline_notifications_off_24);

      showOptions(Lang.getString(R.string.SelectMore), ids.get(), strings.get(), null, icons.get(), (v, optionId) -> {
        if (optionId == R.id.btn_selectAll) {
          selectChats(chat -> true, tdlib.getCounter(chatList()).totalChatCount);
        } else if (optionId == R.id.btn_selectUnread) {
          selectChats(chat -> chat.unreadCount > 0 || chat.isMarkedAsUnread, tdlib.getCounter(chatList()).chatCount);
        } else if (optionId == R.id.btn_selectMuted) {
          selectChats(tdlib::chatNeedsMuteIcon, tdlib.getCounter(chatList()).totalChatCount);
        }
        return true;
      });

      // showOptions()
    } else if (id == R.id.more_btn_clearCache) {
      showOptions(Lang.pluralBold(R.string.ClearXChats, selectedChats.size()),
        new int[] {R.id.btn_clearCache, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.DeleteChatCache), Lang.getString(R.string.Cancel)}, null,
        new int[] {R.drawable.templarian_baseline_broom_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
          if (optionId == R.id.btn_clearCache) {
            long[] chatIds = ArrayUtils.keys(selectedChats);
            UI.showToast(Lang.plural(R.string.ClearingXChats, chatIds.length), Toast.LENGTH_SHORT);
            tdlib.client().send(new TdApi.OptimizeStorage(0, 0, 0, 0, null, chatIds, null, true, 0), result -> {
              switch (result.getConstructor()) {
                case TdApi.StorageStatistics.CONSTRUCTOR: {
                  long totalSize = ((TdApi.StorageStatistics) result).size;
                  if (totalSize > 0) {
                    UI.showToast(Lang.plural(R.string.ClearedSizeChats, chatIds.length, Strings.buildSize(totalSize)), Toast.LENGTH_SHORT);
                  } else {
                    UI.showToast(Lang.plural(R.string.ClearedNoneChats, chatIds.length), Toast.LENGTH_SHORT);
                  }
                  break;
                }
                case TdApi.Error.CONSTRUCTOR:
                  UI.showError(result);
                  break;
              }
            });
            onSelectionActionComplete();
          }
          return true;
        });
    } else if (id == R.id.more_btn_clearHistory) {
      bulkDeleteChat(true);
    }
  }

  @Override
  public void onLeaveSelectMode () {
    super.onLeaveSelectMode();
    cancelSelectionSignals();
  }

  private List<CancellationSignal> pendingSelections;

  private void cancelSelectionSignals () {
    if (pendingSelections != null) {
      for (CancellationSignal signal : pendingSelections)
        signal.cancel();
      pendingSelections.clear();
    }
  }

  private void selectChats (Filter<TdApi.Chat> filter, int totalCount) {
    CancellationSignal selectionSignal = new CancellationSignal();
    for (TGChat parsedChat : adapter.getChats()) {
      if (!canSelectChat(parsedChat))
        continue;
      TdApi.Chat chat = filter(parsedChat.getChat());
      if (chat != null && filter.accept(chat)) {
        if (totalCount > 0) {
          totalCount--;
        }
        if (selectedChats.indexOfKey(chat.id) < 0) {
          selectUnselectChat(chat, false);
        }
      }
    }
    if (pendingSelections == null)
      pendingSelections = new ArrayList<>();
    pendingSelections.add(selectionSignal);
    RunnableBool after = isFinal -> {
      if (!isDestroyed() && !selectionSignal.isCanceled()) {
        getParentOrSelf().setSelectedCount(selectedChats.size());
        updateSelectButtons();
        if (isFinal) {
          pendingSelections.remove(selectionSignal);
        }
      }
    };
    if (totalCount > 0 || totalCount == -1) {
      tdlib.getAllChats(chatList, chat -> {
        if (filter(chat) != null && filter.accept(chat)) {
          tdlib.ui().post(() -> {
            if (!isDestroyed() && !selectionSignal.isCanceled()) {
              if (selectedChats.indexOfKey(chat.id) < 0) {
                selectUnselectChat(chat, false);
              }
            }
          });
        }
      }, isFinal -> tdlib.ui().post(() -> after.runWithBool(isFinal)), true);
    } else {
      after.runWithBool(true);
    }
  }

  private void onSelectionActionComplete () {
    getParentOrSelf().addOneShotFocusListener(() -> {
      if (!isDestroyed()) {
        getParentOrSelf().closeSelectMode();
        finishSelectMode(-1);
      }
    });
  }

  private void performSelectAction (TdApi.Function<?> function) {
    tdlib.client().send(function, result -> {
      switch (result.getConstructor()) {
        case TdApi.Ok.CONSTRUCTOR:
          runOnUiThreadOptional(this::onSelectionActionComplete);
          break;
        case TdApi.Error.CONSTRUCTOR:
          UI.showError(result);
          break;
      }
    });
  }

  @Override
  public boolean passNameToHeader () {
    return true;
  }

  @Override
  protected void handleLanguageDirectionChange () {
    super.handleLanguageDirectionChange();
    if (chatsView != null) {
      Views.setScrollBarPosition(chatsView);
      adapter.notifyAllChanged();
    }
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, org.thunderdog.challegram.theme.ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (tgx101StoriesStrip != null) {
      tgx101StoriesStrip.tgx101ApplyTheme(); // TGx101: the strip took its colours once
    }
    if (tgx101BirthdayBar != null) tgx101BirthdayBar.updateColors();
  }

  @Override
  public void handleLanguagePackEvent (int event, int arg1) {
    updateNetworkStatus(tdlib.connectionState());
    if (chatsView != null) {
      chatsView.updateLocale(Lang.hasDirectionChanged(event, arg1));
    }
  }

  @Override
  protected boolean useDrawer () {
    return true;
  }

  // load more

  @Override
  public boolean ableToLoadMore () {
    return list.canLoad();
  }

  public boolean isEndReached () {
    return list.isEndReached();
  }

  @Override
  public void requestLoadMore () {
    list.loadMore(chatsView != null ? chatsView.getLoadCount() : 40, null);
  }

  // Search mode

  @Override
  protected int getChatSearchFlags () {
    int flags = SearchManager.FLAG_NEED_TOP_CHATS | SearchManager.FLAG_ONLY_WRITABLE;
    if (needMessagesSearch) {
      flags |= SearchManager.FLAG_NEED_MESSAGES;
    }
    return flags;
  }

  @Override
  protected TdApi.ChatList getChatMessagesSearchChatList () {
    TdApi.ChatList chatList = chatList();
    return chatList instanceof TdApi.ChatListMain ? null : chatList;
  }

  @Override
  protected int getChatMessagesSearchTitle () {
    if (filter != null && filter.canFilterMessages()) {
      return filter.getMessagesStringRes(chatList().getConstructor() == TdApi.ChatListArchive.CONSTRUCTOR);
    }
    if (chatList().getConstructor() == TdApi.ChatListArchive.CONSTRUCTOR) {
      return R.string.MessagesArchive;
    }
    return super.getChatMessagesSearchTitle();
  }

  @Override
  protected boolean filterChatMessageSearchResult (TdApi.Chat chat) {
    return chat != null && (filter == null || !filter.canFilterMessages() || filter.accept(chat)) && ChatPosition.findPosition(chat, chatList()) != null;
  }

  @Override
  protected View getSearchAntagonistView () {
    return chatsView;
  }

  // TGx101: selecting chats keeps the header's colours, as selecting messages does — the bars under it are in that colour
  @Override
  protected boolean tgx101SelectInHeaderColor () {
    return org.thunderdog.challegram.unsorted.Settings.instance().tgx101PinnedHeader();
  }

  @Override
  protected int getSearchHeaderColorId () {
    return ColorId.filling;
  }

  @Override
  protected int getSearchHeaderIconColorId () {
    return ColorId.headerLightIcon;
  }

  // click listeners

  @Override
  public void onClick (View v) {
    if (v.getId() == R.id.chat) {
      final TGChat chat = ((ChatView) v).getChat();
      if (chat != null) {
        if (isChatSelected(chat) || getSelectedChatCount() > 0) {
          selectUnselectChat(chat, true);
          return;
        }
        if (chat.tgx101IsStoriesRow()) {
          if (parentController != null) parentController.tgx101OpenStoriesPanel();
        } else if (chat.tgx101IsStorage()) {
          Tgx101SavedHomeController.open(context, tdlib);
        } else if (chat.isArchive()) {
          ChatsController c = new ChatsController(context, tdlib);
          c.setArguments(new Arguments(new TdApi.ChatListArchive()).setNeedMessagesSearch(true));
          context.navigation().navigateTo(c);
        } else {
          onClick(chat.getChat());
        }
      }
    } else if (v.getId() == R.id.btn_chatsSuggestion) {
      long[] suggestedChatIds = adapter.getSuggestedChatIds();
      TdApi.ChatFolderInfo chatFolderInfo = tdlib.chatFolderInfo(chatFolderId());
      if (suggestedChatIds.length > 0 && chatFolderInfo != null) {
        ChatFolderInviteLinkController controller = new ChatFolderInviteLinkController(context, tdlib);
        controller.setArguments(ChatFolderInviteLinkController.Arguments.newChats(chatFolderInfo, suggestedChatIds));
        controller.show();
      }
    }
  }

  @Override
  protected boolean onFoundChatClick (View view, TGFoundChat chat) {
    onClick(tdlib.chat(chat.getAnyId()));
    return true;
  }

  private void openChat (TdApi.Chat chat) {
    // TGx101: Saved Messages from the chat list opens as the storage home (its saved scroll position made it look like
    // a jump to a message, which the general check lets through to the feed); picking a chat to share into stays as is
    if (pickerDelegate == null && chat.id == tdlib.selfChatId()
      && org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib).opensStorage()) {
      Tgx101SavedHomeController.open(context, tdlib);
      return;
    }
    // TGx101 (user 2026-10-21): Saved Messages «as chats» — grouped by where the records came from, as the official apps
    if (false && pickerDelegate == null && chat.id == tdlib.selfChatId() && Settings.instance().tgx101SavedAsChats()) { // «as chats» comes later (user 2026-10-21)
      Tgx101SavedTopicsController.open(getParentOrSelf()); // a folder page has no navigation of its own
      return;
    }
    int highlightMode;
    Object shareItem = pickerDelegate != null ? pickerDelegate.getShareItem() : null;
    TdlibUi.ChatOpenParameters params;
    if ((highlightMode = MessagesManager.getAnchorHighlightMode(tdlib.id(), chat, null)) != MessagesManager.HIGHLIGHT_MODE_NONE) {
      params = new TdlibUi.ChatOpenParameters().shareItem(shareItem).highlightMessage(highlightMode, MessagesManager.getAnchorMessageId(tdlib.id(), chat, null, highlightMode));
    } else {
      params = new TdlibUi.ChatOpenParameters().shareItem(shareItem);
    }
    if (pickerDelegate != null) {
      pickerDelegate.modifyChatOpenParams(params);
    }
    if (chatList().getConstructor() != TdApi.ChatListMain.CONSTRUCTOR) {
      params.keepStack();
    }
    tdlib.ui().openChat(this, chat, params);
  }

  private void onClick (final TdApi.Chat chat) {
    if (Test.NEED_CLICK) {
      if (Test.onChatClick(tdlib, chat)) {
        return;
      }
    }
    if (pickerDelegate == null) {
      openChat(chat);
      return;
    }

    final Runnable onDone = () -> {
      if (!isDestroyed() && isFocused()) {
        openChat(chat);
      }
    };
    if (pickerDelegate.onChatPicked(chat, onDone)) {
      onDone.run();
    }
  }

  @Override
  public ForceTouchView.ActionListener onCreateActions (View v, ForceTouchView.ForceTouchContext context, IntList ids, IntList icons, StringList strings, ViewController<?> target) {
    TGChat chat = v instanceof ChatView ? ((ChatView) v).getChat() : null;

    if (chat != null && chat.isArchive()) {
      if (tdlib.hasUnreadChats(ChatPosition.CHAT_LIST_ARCHIVE)) {
        ids.append(R.id.btn_markChatAsRead);
        strings.append(R.string.ArchiveRead);
        icons.append(Config.ICON_MARK_AS_READ);
      }

      final boolean needHide = tdlib.settings().needHideArchive();

      ids.append(R.id.btn_pinUnpinChat);
      if (needHide) {
        icons.append(R.drawable.deproko_baseline_pin_24);
        strings.append(R.string.ArchivePin);
      } else {
        icons.append(R.drawable.baseline_arrow_upward_24);
        strings.append(R.string.ArchiveHide);
      }

      context.setTdlib(tdlib);
      context.setHeaderAvatar(null, new AvatarPlaceholder.Metadata(tdlib.accentColor(TdlibAccentColor.InternalId.ARCHIVE), R.drawable.baseline_archive_24));
      context.setHeader(Lang.getString(R.string.ArchiveTitle), Lang.plural(R.string.xChats, tdlib.getTotalChatsCount(ChatPosition.CHAT_LIST_ARCHIVE)));

      context.setMaximizeListener((target1, animateToWhenReady, arg) -> {
        ChatsController c = new ChatsController(context(), tdlib);
        c.setArguments(new Arguments(ChatPosition.CHAT_LIST_ARCHIVE).setNeedMessagesSearch(true));
        c.postOnAnimationReady(() -> target1.animateTo(animateToWhenReady));
        c.forceFastAnimationOnce();
        context().navigation().navigateTo(c);
        return true;
      });

      return new ForceTouchView.ActionListener() {
        @Override
        public void onForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) {

        }

        @Override
        public void onAfterForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) {
          if (actionId == R.id.btn_markChatAsRead) {
            tdlib.readAllChats(new TdApi.ChatListArchive(), readCount -> UI.showToast(Lang.plural(R.string.ReadAllChatsDone, readCount), Toast.LENGTH_SHORT));
          } else if (actionId == R.id.btn_pinUnpinChat) {
            tdlib.settings().toggleUserPreference(TdlibSettingsManager.PREFERENCE_HIDE_ARCHIVE);
          }
        }
      };
    }

    return tdlib.ui().createSimpleChatActions(this, ((BaseView) v).getPreviewChatList(), ((BaseView) v).getPreviewChatId(), null, new TdApi.MessageSourceChatList(), ids, icons, strings, getSelectedChatCount() == 0, canSelectChat(chat), isChatSelected(chat), () -> selectUnselectChat(chat, true));
  }

  @Override
  public void finishSelectMode (int position) {
    cancelSelectionSignals();
    if (selectedChats != null) {
      while (selectedChats.size() > 0) {
        selectUnselectChat(selectedChats.valueAt(0), false);
      }
    }
  }

  @Override
  public boolean onLongClick (View v) {
    if (v.getId() == R.id.chat) {
      TGChat chat = ((ChatView) v).getChat();
      if (chat != null) {
        if (chat.tgx101IsStorage()) {
          if (getSelectedChatCount() == 0) tgx101StorageOptions();
        } else if (chat.isArchive()) {
          if (getSelectedChatCount() == 0) {
            tdlib.ui().showArchiveOptions(this, tdlib.chatList(ChatPosition.CHAT_LIST_ARCHIVE));
          }
        } else if (getSelectedChatCount() > 0 && canSelectChat(chat) && chatsView != null) {
          // (user 2026-11-29 «когда выбран чат — дать тянуть пальцем, чтобы выбрать больше, не отрывая»): a held chat in
          // the selection starts a drag that selects the chats the finger passes
          tgx101StartDragSelect(chatsView.getChildAdapterPosition(v));
        } else {
          tdlib.ui().showChatOptions(this, chatList(), chat.getChatId(), null, new TdApi.MessageSourceChatList(), canSelectChat(chat), isChatSelected(chat), () -> selectUnselectChat(chat, true));
        }
        return true;
      }
    }
    return false;
  }

  private LongSparseArray<TdApi.Chat> selectedChats;

  private int getSelectedChatCount () {
    return selectedChats != null ? selectedChats.size() : 0;
  }

  public boolean canSelectChat (TGChat chat) {
    return chat != null && !chat.isArchive() && !chat.tgx101IsStorage() && !chat.tgx101IsStoriesRow() && tdlib.chatAvailable(chat.getChat());
  }

  public boolean isChatSelected (TGChat chat) {
    return canSelectChat(chat) && selectedChats != null && selectedChats.indexOfKey(chat.getChatId()) >= 0;
  }

  private void selectUnselectChat (TGChat chat, boolean updateHeader) {
    if (canSelectChat(chat))
      selectUnselectChat(chat.getChat(), updateHeader);
  }

  private void checkChatSelected (long chatId) {
    if (getSelectedChatCount() > 0) {
      TdApi.Chat chat = selectedChats.get(chatId);
      if (chat != null && !tdlib.chatAvailable(chat)) {
        selectUnselectChat(chat, true);
      }
    }
  }

  private void selectUnselectChat (TdApi.Chat chat, boolean updateHeader) {
    int index = selectedChats != null ? selectedChats.indexOfKey(chat.id) : -1;
    boolean isSelected = index >= 0;
    if (!tdlib.chatAvailable(chat) && !isSelected)
      return;
    isSelected = !isSelected;
    if (isSelected) {
      if (selectedChats == null)
        selectedChats = new LongSparseArray<>();
      selectedChats.put(chat.id, tdlib.chatStrict(chat.id));
      if (updateHeader) {
        if (selectedChats.size() == 1)
          getParentOrSelf().openSelectMode(1);
        else
          getParentOrSelf().setSelectedCount(selectedChats.size());
        updateSelectButtons();
      }
    } else {
      selectedChats.removeAt(index);
      if (updateHeader) {
        if (selectedChats.size() == 0) {
          getParentOrSelf().closeSelectMode();
        } else {
          getParentOrSelf().setSelectedCount(selectedChats.size());
          updateSelectButtons();
        }
      }
    }
    if (chatsView != null) {
      chatsView.updateChatSelectionState(chat.id, isSelected);
    }
  }

  // other stuff

  public void showProgressView () {
    if (!progressVisible) {
      if (spinnerView == null) {
        spinnerView = new ProgressComponentView(context());
        spinnerView.initLarge(1f);
        spinnerView.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(48f), Screen.dp(48f), Gravity.CENTER));
      }
      if (spinnerView.getParent() == null) {
        contentView.addView(spinnerView);
      }
      progressVisible = true;
    }
  }

  public void hideProgressView () {
    if (spinnerView != null && progressVisible) {
      progressVisible = false;
      contentView.removeView(spinnerView);
      spinnerView.performDestroy();
      spinnerView = null;
    }
    shareIntentIfReady();
  }

  public @Nullable ChatsRecyclerView getChatsView () {
    return chatsView;
  }

  public ChatsAdapter getChatsAdapter () {
    return adapter;
  }

  @Override
  public void onActivityPause () {
    super.onActivityPause();
    if (spinnerView != null) {
      spinnerView.detach();
    }
  }

  @Override
  public void onActivityResume () {
    super.onActivityResume();
    if (spinnerView != null) {
      spinnerView.attach();
    }
  }

  // Placeholder

  public final void checkDisplayProgress () {
    if (list.needProgressPlaceholder()) {
      showProgressView();
    } else {
      hideProgressView();
    }
  }

  public final void checkDisplayNoChats () {
    adapter.checkArchive();
    boolean noChats = list.isEndReached() && !adapter.hasChats();
    setDisplayNoChats(noChats);
  }

  public void checkListState () {
    checkDisplayProgress();
    checkDisplayNoChats();
    tgx101CheckStorageRow();
  }

  // TGx101 (user 2026-10-21 «Хранилище в отдельный чат… закреплять в любой папке… если удалит — как восстановит»): the
  // storage's row stands on top of every list Saved Messages is in, unless hidden there (hold → «Hide from this folder»;
  // back in the storage's settings). Saved Messages itself opens as Saved Messages then
  private String tgx101ListKey () {
    TdApi.ChatList list = chatList();
    if (list == null) return "?";
    switch (list.getConstructor()) {
      case TdApi.ChatListMain.CONSTRUCTOR: return "main";
      case TdApi.ChatListArchive.CONSTRUCTOR: return "archive";
      case TdApi.ChatListFolder.CONSTRUCTOR: return "folder:" + ((TdApi.ChatListFolder) list).chatFolderId;
    }
    return "?";
  }

  private String tgx101RowWhy;

  /** «All chats» with the hidden archive: the stories' row under it while there are stories (header stack mode) */
  public void tgx101CheckStoriesRow () {
    // (user 2026-11-08 23:55): no stories' row in the chat list — the stories stay in the header. One special row less to
    // count past in Telegram's indexes (a chat shown three times in a row, a user's screenshot 23:45)
    if (adapter != null && adapter.tgx101HasStoriesRow()) adapter.tgx101SetStoriesRow(null);
    if (TGX101_STORIES_ROW) tgx101AddStoriesRow();
  }

  private static final boolean TGX101_STORIES_ROW = false;

  private void tgx101AddStoriesRow () {
    if (adapter == null || pickerDelegate != null || isDestroyed() || filter != null || chatList().getConstructor() != TdApi.ChatListMain.CONSTRUCTOR) return;
    java.util.List<TdApi.ChatActiveStories> ordered = parentController != null && Tgx101Stories.mode() == Tgx101Stories.MODE_HEADER ? parentController.tgx101HeaderStories() : java.util.Collections.emptyList();
    TdApi.Chat saved = tdlib.selfChatId() != 0 ? tdlib.chat(tdlib.selfChatId()) : null;
    if (ordered.isEmpty() || !adapter.hasArchive() || saved == null) {
      if (adapter.tgx101HasStoriesRow()) adapter.tgx101SetStoriesRow(null);
      return;
    }
    StringBuilder names = new StringBuilder();
    int shown = Math.min(3, ordered.size());
    for (int i = 0; i < shown; i++) {
      if (i > 0) names.append(", ");
      names.append(tdlib.chatTitle(ordered.get(i).chatId));
    }
    String text = ordered.size() > shown ? Lang.getString(R.string.Tgx101StoriesRowMore, names.toString(), ordered.size() - shown) : names.toString();
    if (adapter.tgx101HasStoriesRow() && text.equals(tgx101StoriesRowText)) return;
    tgx101StoriesRowText = text;
    // keep the rows on screen where they are: the folded row takes no room, an unfolded one comes in above
    chatsView.saveScrollPosition();
    adapter.tgx101SetStoriesRow(TGChat.tgx101NewStoriesRow(getParentOrSelf(), chatList(), saved, text));
    chatsView.restoreScrollPosition();
  }

  private String tgx101StoriesRowText;

  public void tgx101CheckStorageRow () {
    if (adapter == null || pickerDelegate != null || isDestroyed()) return;
    tgx101CheckStoriesRow(); // first: the storage's row goes under it
    org.thunderdog.challegram.data.Tgx101SavedStore store = org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib);
    long selfChatId = tdlib.selfChatId();
    // (user 2026-11-01 «строку Хранилище я вообще не вижу»): Saved Messages far down «All chats» wasn't loaded into the list
    // yet, and the row waited for a scroll down to it. The whole list or a folder also knows it by the chat's own positions
    TdApi.Chat savedChat = selfChatId != 0 ? tdlib.chat(selfChatId) : null;
    boolean savedInList = selfChatId != 0 && (adapter.indexOfChat(selfChatId) != -1 || (filter == null && savedChat != null && ChatPosition.findPosition(savedChat, chatList()) != null));
    boolean want = store.storageOn && Settings.instance().tgx101StorageRow() && savedInList && !store.isRowHidden(tgx101ListKey());
    boolean pinned = store.isRowPinned(tgx101ListKey());
    String why = "storageOn " + store.storageOn + ", setting " + Settings.instance().tgx101StorageRow() + ", pinned " + pinned + ", saved in list " + savedInList + ", hidden " + store.isRowHidden(tgx101ListKey()) + " (" + tgx101ListKey() + ")";
    if (!why.equals(tgx101RowWhy)) {
      tgx101RowWhy = why;
      org.thunderdog.challegram.Tgx101Diag.mark("storage row: " + (want ? "shown" : "not shown") + " — " + why);
    }
    if (!want) {
      if (adapter.tgx101HasStorage()) adapter.tgx101SetStorage(null);
      return;
    }
    TdApi.Chat saved = tdlib.chat(selfChatId);
    if (saved == null) return;
    String text = tgx101StorageText(store, saved);
    int date = saved.lastMessage != null ? saved.lastMessage.date : 0;
    if (!adapter.tgx101HasStorage() || adapter.tgx101StoragePinned() != pinned) {
      TGChat item = TGChat.tgx101NewStorage(getParentOrSelf(), chatList(), saved, text, date);
      item.tgx101SetStoragePinned(pinned);
      adapter.tgx101SetStorage(item);
    } else {
      int position = adapter.tgx101UpdateStorage(text, date);
      if (position != -1) adapter.notifyItemChanged(position);
    }
  }

  private static String tgx101StorageText (org.thunderdog.challegram.data.Tgx101SavedStore store, TdApi.Chat saved) {
    StringBuilder b = new StringBuilder();
    int folders = store.folders().size();
    if (folders > 0) b.append(Lang.getString(R.string.Tgx101StorageRowFolders, folders));
    if (saved.lastMessage != null) {
      if (b.length() > 0) b.append(" · ");
      b.append(Tgx101SavedKit.title(saved.lastMessage));
    }
    return b.toString();
  }

  private void tgx101StorageOptions () {
    boolean pinned = org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib).isRowPinned(tgx101ListKey());
    showOptions(Lang.getString(R.string.Tgx101BirdStorage), new int[] {R.id.btn_open, R.id.btn_pinUnpinChat, R.id.btn_tgx101HideStorageRow}, new String[] {
      Lang.getString(R.string.Tgx101StorageRowOpen), Lang.getString(pinned ? R.string.Unpin : R.string.Pin), Lang.getString(R.string.Tgx101StorageRowHide)
    }, new int[] {OptionColor.NORMAL, OptionColor.NORMAL, OptionColor.RED}, new int[] {R.drawable.tgx101_storage_tiles_24, pinned ? R.drawable.deproko_baseline_pin_undo_24 : R.drawable.deproko_baseline_pin_24, R.drawable.baseline_remove_circle_24}, (itemView, id) -> {
      if (id == R.id.btn_open) {
        Tgx101SavedHomeController.open(context, tdlib);
      } else if (id == R.id.btn_pinUnpinChat) {
        // its own pin, apart from Saved Messages' (user 2026-11-01)
        org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib).setRowPinned(tgx101ListKey(), !pinned);
        org.thunderdog.challegram.Tgx101Diag.mark("storage row: " + (pinned ? "unpinned" : "pinned") + " in " + tgx101ListKey());
        tgx101CheckStorageRow();
      } else if (id == R.id.btn_tgx101HideStorageRow) {
        org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib).setRowHidden(tgx101ListKey(), true);
        org.thunderdog.challegram.Tgx101Diag.mark("storage row: hidden by hand from " + tgx101ListKey());
        tgx101CheckStorageRow();
        UI.showToast(R.string.Tgx101StorageRowHidden, android.widget.Toast.LENGTH_LONG);
      }
      return true;
    });
  }

  private static final int ANIMATOR_PLACEHOLDER = 0;

  private boolean displayNoChats;
  private RecyclerView noChatsView;
  private SettingsAdapter noChatsAdapter;
  private BoolAnimator noChatsAnimator;

  private void setDisplayNoChats (boolean displayNoChats) {
    if (this.displayNoChats != displayNoChats) {
      this.displayNoChats = displayNoChats;

      if (noChatsAnimator == null) {
        noChatsAnimator = new BoolAnimator(ANIMATOR_PLACEHOLDER, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, !displayNoChats);
      }
      if (displayNoChats) {
        prepareNoChats();
        if (parentController != null) {
          parentController.showComposeWrap(this);
        }
      }
      boolean animated = chatsView != null && Math.max(chatsView.getMeasuredWidth(), chatsView.getMeasuredHeight()) > 0 && initializationTime != 0 && SystemClock.uptimeMillis() - initializationTime >= 600l && (parentController != null ? parentController.isFocused() : isFocused());
      noChatsAnimator.setValue(displayNoChats, animated);
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_PLACEHOLDER: {
        if (noChatsView != null) {
          noChatsView.setAlpha(factor);
        }
        /*if (parentController != null) {
          parentController.setComposeAlpha(1f - factor);
        }*/
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_PLACEHOLDER: {
        if (finalFactor == 0f) {
          destroyNoChats();
        }
        break;
      }
    }
  }

  private void prepareNoChats () {
    if (noChatsView != null) {
      return;
    }

    noChatsAdapter = new SettingsAdapter(this, v -> {
      final int viewId = v.getId();
      if (viewId == R.id.btn_invite) {
        tdlib.contacts().startSyncIfNeeded(context(), true, () -> {
          if (parentController != null) {
            parentController.navigateTo(new PeopleController(context, tdlib).setNeedSearch().setNeedTutorial());
          }
        });
      } else if (viewId == R.id.btn_archive) {
        ChatsController c = new ChatsController(context, tdlib);
        c.setArguments(new Arguments(ChatPosition.CHAT_LIST_ARCHIVE).setNeedMessagesSearch(true));
        if (parentController != null) {
          parentController.navigateTo(c);
        }
      } else if (viewId == R.id.btn_editFolder) {
        int chatFolderId = chatFolderId();
        tdlib.send(new TdApi.GetChatFolder(chatFolderId), (chatFolder, error) -> runOnUiThreadOptional(() -> {
          if (parentController == null)
            return;
          if (error != null) {
            UI.showError(error);
          } else {
            EditChatFolderController c = new EditChatFolderController(context, tdlib);
            c.setArguments(new EditChatFolderController.Arguments(chatFolderId, chatFolder));
            parentController.navigateTo(c);
          }
        }));
      }
    }, this);
    ArrayList<ListItem> items = new ArrayList<>(5);

    TdApi.ChatList chatList = chatList();
    if (filter != null) {
      items.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, filter.getEmptyStringRes()));
    } else if (chatList instanceof TdApi.ChatListArchive) {
      items.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, R.string.NoArchive));
    } else if (chatList instanceof TdApi.ChatListFolder) {
      items.add(new ListItem(ListItem.TYPE_ICONIZED_EMPTY, R.id.changePhoneText, R.drawable.baseline_folder_open_96, Lang.getMarkdownString(this, R.string.FolderNoChatsToDisplay)));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_editFolder, 0, R.string.EditFolder));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    } else if (archiveList != null && archiveList.totalCount() > 0) {
      items.add(new ListItem(ListItem.TYPE_ICONIZED_EMPTY, R.id.changePhoneText, R.drawable.baseline_archive_96, Lang.getMarkdownString(this, R.string.OpenArchiveHint), false));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_archive, 0, R.string.OpenArchive));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    } else {
      int count = tdlib.contacts().getRegisteredCount();
      items.add(new ListItem(ListItem.TYPE_CHATS_PLACEHOLDER, R.id.inviteFriendsText, R.drawable.baseline_forum_96, makeContactsDesc(), false));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_invite, 0, count > 0 ? R.string.ShowContacts : R.string.InviteContacts));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }

    /*if (ContactsManager.instance().getAvailableRegisteredCount() > 0) {
      items.add(newContactsDesc());
    }*/

    noChatsAdapter.setItems(items, false);

    noChatsView = new RecyclerView(context()) {
      @Override
      public boolean onInterceptTouchEvent (MotionEvent e) {
        return getAlpha() == 0f || super.onInterceptTouchEvent(e);
      }

      @Override
      public boolean onTouchEvent (MotionEvent e) {
        return getAlpha() > 0f && super.onTouchEvent(e);
      }
    };
    noChatsView.setHasFixedSize(true);
    noChatsView.setAlpha(0f);
    noChatsView.setLayoutManager(new LinearLayoutManager(context(), RecyclerView.VERTICAL, false));
    // noChatsView.setItemAnimator(null);
    noChatsView.setAdapter(noChatsAdapter);
    noChatsView.setBackgroundColor(Theme.backgroundColor());
    addThemeBackgroundColorListener(noChatsView, ColorId.background);
    noChatsView.setLayoutParams(new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    contentView.addView(noChatsView, contentView.indexOfChild(chatsView) + 1);
  }

  private CharSequence makeContactsDesc () {
    long[] userIds = tdlib.contacts().getRegisteredUserIds();
    int count = tdlib.contacts().getAvailableRegisteredCount();
    switch (count) {
      case 1:
        // Paul Durov is using Telegram
        return Lang.getStringBold(R.string.ContactsOnTelegramSingle, tdlib.cache().userName(userIds[0]));
      case 2:
        // Mike and Olga are using Telegram
        return Lang.getStringBold(R.string.ContactsOnTelegramSeveral, tdlib.cache().userFirstName(userIds[0]),
                                                                    tdlib.cache().userFirstName(userIds[1]));
      case 3:
        // Mike, Paul and Olga are using Telegram
        return Lang.getStringBold(R.string.ContactsOnTelegramSeveral, Strings.join(Lang.getConcatSeparator(),
                                                                    tdlib.cache().userFirstName(userIds[0]), tdlib.cache().userFirstName(userIds[1])),
                                                                    tdlib.cache().userFirstName(userIds[2]));
      case 4:
        // Mike, Paul, Olga and Igor are using Telegram
        return Lang.getStringBold(R.string.ContactsOnTelegramSeveral, Strings.join(Lang.getConcatSeparator(),
                                                                      tdlib.cache().userFirstName(userIds[0]), tdlib.cache().userFirstName(userIds[1]), tdlib.cache().userFirstName(userIds[2])),
                                                                    tdlib.cache().userFirstName(userIds[3]));
    }
    if (count >= 5) {
      // Mike, Paul, Olga and X others are using Telegram
      return Lang.plural(R.string.ContactsOnTelegramMany, count - 3, Lang.boldCreator(), Strings.join(Lang.getConcatSeparator(),
        tdlib.cache().userFirstName(userIds[0]), tdlib.cache().userFirstName(userIds[1]), tdlib.cache().userFirstName(userIds[2])));
    }
    return null;
  }

  private void destroyNoChats () {
    if (noChatsView != null) {
      removeThemeListenerByTarget(noChatsView);
      Views.destroyRecyclerView(noChatsView);
      contentView.removeView(noChatsView);
      noChatsAdapter = null;
      noChatsView = null;
      if (scheduledUserIdsChange != null) {
        scheduledUserIdsChange.cancel();
        scheduledUserIdsChange = null;
      }
    }
  }

  private CancellableRunnable scheduledUserIdsChange;

  @Override
  public void onRegisteredContactsChanged (final long[] userIds, final int totalCount, boolean newArrival) {
    if (isDestroyed()) {
      return;
    }
    boolean animated = parentController != null && parentController.isFocused() && noChatsAnimator != null && noChatsAnimator.getFloatValue() > 0f;
    checkListState();
    if (noChatsAdapter != null) {
      if (scheduledUserIdsChange != null) {
        scheduledUserIdsChange.cancel();
        scheduledUserIdsChange = null;
      }
      if (animated && userIds != null && userIds.length > 0 && newArrival) {
        scheduledUserIdsChange = new CancellableRunnable() {
          @Override
          public void act () {
            if (scheduledUserIdsChange == this && noChatsAdapter != null) {
              setUserIds(userIds, totalCount, true);
            }
          }
        };
        scheduledUserIdsChange.removeOnCancel(UI.getAppHandler());
        UI.post(scheduledUserIdsChange, 1300);
      } else {
        setUserIds(userIds, totalCount, animated);
      }
    }
  }

  private void setUserIds (long[] userIds, int totalCount, boolean animated) {
    int i = noChatsAdapter.indexOfViewById(R.id.inviteFriendsText);
    if (i != -1) {
      ListItem item = noChatsAdapter.getItems().get(i);
      CharSequence newDesc = makeContactsDesc();
      View view = noChatsView.getLayoutManager().findViewByPosition(i);
      if (newDesc != null && !newDesc.equals(item.getString())) {
        item.setString(newDesc);
        noChatsAdapter.updateValuedSettingByPosition(i);
      }
      if (view != null) {
        ((JoinedUsersView) ((ViewGroup) ((ViewGroup) view).getChildAt(0)).getChildAt(0)).setUserIds(userIds, totalCount, animated);
      }
    }
    i = noChatsAdapter.indexOfViewById(R.id.btn_invite);
    if (i != -1) {
      ListItem item = noChatsAdapter.getItems().get(i);
      int res = totalCount > 0 ? R.string.ShowContacts : R.string.InviteContacts;
      if (item.getStringResource() != res) {
        item.setString(res);
        noChatsAdapter.updateValuedSettingByPosition(i);
      }
    }
  }

  @Override
  public void onUnregisteredContactsChanged (int oldTotalCount, ArrayList<TdlibContactManager.UnregisteredContact> contacts, int totalCount) { }

  // Data load

  public boolean isInitialLoadFinished () {
    return initialLoadFinished;
  }

  @Override
  public boolean needAsynchronousAnimation () {
    return !listInitialized || !myUserLoaded;
  }

  @Override
  public void onChatListStateChanged (TdlibChatList chatList, @TdlibChatList.State int newState, int oldState) {
    runOnUiThreadOptional(() -> {
      if (newState == TdlibChatList.State.END_REACHED) {
        adapter.updateInfo();
      }
      checkListState();
      if (oldState == TdlibChatList.State.LOADING) {
        hideProgressView();
        if (!initialLoadFinished) {
          initialLoadFinished = true;
          adapter.checkArchive();
        }
      }
      if (chatsView != null && newState == TdlibChatList.State.END_NOT_REACHED) {
        LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
        int lastVisiblePosition = manager.findLastVisibleItemPosition();
        if (lastVisiblePosition == adapter.getItemCount() - 1) {
          requestLoadMore();
        }
      }
    });
  }

  @Override
  public void onChatListChanged (TdlibChatList chatList, @ChangeFlags int changeFlags) {
    runOnUiThreadOptional(() -> {
      if (BitwiseUtils.hasFlag(changeFlags, ChangeFlags.ITEM_MOVED | ChangeFlags.ITEM_ADDED)) {
        checkListState();
      }
    });
  }

  @Override
  public void onChatChanged (TdlibChatList chatList, TdApi.Chat chat, int index, Tdlib.ChatChange changeInfo) {
    runOnUiThreadOptional(() -> {
      chatsView.processChatUpdate(
        adapter.updateChat(chat, index, changeInfo)
      );
    });
  }

  // TGx101 (user 2026-10-29 20:47 «в списке мигнул чат» when its place changed): the black box gets the list's changes
  // near the top, and a chat taken out and put back within a moment — such a pair draws the row away for a frame
  private final android.util.LongSparseArray<Long> tgx101RemovedAt = new android.util.LongSparseArray<>();

  private void tgx101MarkListChange (String what, long chatId, int from, int to) {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG || Math.min(from, to) > 30) return;
    long now = android.os.SystemClock.uptimeMillis();
    String back = "";
    if (what.equals("removed")) {
      tgx101RemovedAt.put(chatId, now);
    } else if (what.equals("added")) {
      Long removed = tgx101RemovedAt.get(chatId);
      if (removed != null && now - removed < 1500) back = " — BACK " + (now - removed) + " ms after being removed (blinks)";
      tgx101RemovedAt.remove(chatId);
    }
    org.thunderdog.challegram.Tgx101Diag.mark("chat list: chat " + chatId + " " + what + (from >= 0 ? " from " + from : "") + (to >= 0 ? " to " + to : "") + ", animator " + (chatsView != null && chatsView.getItemAnimator() != null ? "on" : "off") + back);
  }

  @Override
  public void onChatAdded (TdlibChatList chatList, TdApi.Chat chat, int atIndex, Tdlib.ChatChange changeInfo) {
    tgx101MarkListChange("added", chat.id, -1, atIndex);
    runOnUiThreadOptional(() -> tgx101ListOp(() ->
      chatsView.processChatUpdate(
        adapter.addChat(chat, atIndex, changeInfo)
      )
    ));
  }

  @Override
  public void onChatRemoved (TdlibChatList chatList, TdApi.Chat chat, int fromIndex, Tdlib.ChatChange changeInfo) {
    tgx101MarkListChange("removed", chat.id, fromIndex, -1);
    runOnUiThreadOptional(() -> tgx101ListOp(() ->
      chatsView.processChatUpdate(
        adapter.removeChatById(chat, fromIndex, changeInfo)
      )
    ));
  }

  @Override
  public void onChatMoved (TdlibChatList chatList, TdApi.Chat chat, int fromIndex, int toIndex, Tdlib.ChatChange changeInfo) {
    tgx101MarkListChange("moved", chat.id, fromIndex, toIndex);
    runOnUiThreadOptional(() -> tgx101ListOp(() ->
      chatsView.processChatUpdate(
        adapter.moveChat(chat, fromIndex, toIndex, changeInfo)
      )
    ));
  }

  // TGx101 (user 2026-11-10: «когда приходит много сообщений за раз из разных групп, список постоянно подпрыгивает туда
  // сюда»; log 09:48:40 — 38 moves in one second, one chat moved twice within 1 ms): the list's changes on screen are
  // gathered for a moment and told together — one layout, one animation of them all instead of a jump per message — and
  // while a finger is on the list (or it still flies) the order holds still, so the chat under the finger stays put.
  // The changes are kept in Telegram's order and applied in it, so the indexes stay right.
  private static final long TGX101_LIST_GATHER_MS = 220;
  private static final long TGX101_LIST_AFTER_FINGER_MS = 450;
  private final ArrayList<Runnable> tgx101ListOps = new ArrayList<>();
  private boolean tgx101ListFlushPosted, tgx101ListFinger, tgx101ListPinDrag;
  private long tgx101ListFingerAt;
  private final Runnable tgx101ListFlush = () -> {
    tgx101ListFlushPosted = false;
    if (tgx101ListHeld()) {
      tgx101PostListFlush(TGX101_LIST_AFTER_FINGER_MS); // looked again once the finger is up and the list stops
      return;
    }
    tgx101FlushListOps();
  };

  private boolean tgx101ListHeld () {
    // a finger whose «up» was never seen (the list left the window mid-touch) holds it no longer than a few seconds
    boolean finger = tgx101ListFinger && android.os.SystemClock.uptimeMillis() - tgx101ListFingerAt < 6000;
    return chatsView != null && !tgx101ListPinDrag &&
      (finger || chatsView.getScrollState() != RecyclerView.SCROLL_STATE_IDLE);
  }

  private void tgx101PostListFlush (long delay) {
    if (chatsView == null || tgx101ListFlushPosted) return;
    tgx101ListFlushPosted = true;
    chatsView.postDelayed(tgx101ListFlush, delay);
  }

  private void tgx101ListOp (Runnable op) {
    if (isDestroyed() || chatsView == null) return;
    boolean gather = initialLoadFinished && !tgx101ListPinDrag && chatsView.isAttachedToWindow() && chatsView.getVisibility() == View.VISIBLE;
    if (!gather) {
      tgx101FlushListOps(); // off screen or still loading: as before, at once (and after the ones waiting)
      op.run();
      return;
    }
    tgx101ListOps.add(op);
    tgx101PostListFlush(tgx101ListHeld() ? TGX101_LIST_AFTER_FINGER_MS : TGX101_LIST_GATHER_MS);
  }

  /** applies the waiting changes now — before anything else changes the list's rows */
  public void tgx101FlushListOps () {
    if (tgx101ListOps.isEmpty()) return;
    ArrayList<Runnable> ops = new ArrayList<>(tgx101ListOps);
    tgx101ListOps.clear();
    if (ops.size() > 1) org.thunderdog.challegram.Tgx101Diag.mark("chat list: " + ops.size() + " changes shown together");
    for (Runnable op : ops) {
      if (isDestroyed() || chatsView == null) return;
      op.run();
    }
  }

  // TGx101 (user 2026-11-29 «когда выбран чат в списке чатов — нужно дать возможность тянуть пальцем, чтобы выбрать больше,
  // не отрывая»): with chats selected, a finger that holds a chat — or goes up or down from its avatar — selects every
  // chat it passes, as the reference's photos do; going back over them gives them their state again. Near the list's
  // edges the list scrolls by itself
  private boolean tgx101DragSel, tgx101DragTarget;
  private boolean tgx101DragArmed; // the finger landed on an avatar in the selection: a vertical move starts the drag
  private int tgx101DragAnchor = -1, tgx101DragLast = -1;
  private float tgx101DragDownX, tgx101DragDownY, tgx101DragY;
  private final android.util.LongSparseArray<Boolean> tgx101DragWas = new android.util.LongSparseArray<>();

  private final Runnable tgx101DragScroll = new Runnable() {
    @Override
    public void run () {
      if (!tgx101DragSel || chatsView == null) return;
      int h = chatsView.getHeight(), edge = Screen.dp(72f);
      int dy = 0;
      if (tgx101DragY < edge) dy = -Math.round(Screen.dp(14f) * (1f - Math.max(0f, tgx101DragY) / edge));
      else if (tgx101DragY > h - edge) dy = Math.round(Screen.dp(14f) * (1f - Math.max(0f, h - tgx101DragY) / edge));
      if (dy != 0) {
        chatsView.scrollBy(0, dy);
        tgx101DragTo(tgx101DragY);
      }
      chatsView.postOnAnimation(this);
    }
  };

  private void tgx101StartDragSelect (int position) {
    if (position == RecyclerView.NO_POSITION || adapter == null) return;
    TGChat chat = adapter.getChatByItemPosition(position);
    if (!canSelectChat(chat)) return;
    tgx101DragSel = true;
    tgx101DragArmed = false;
    tgx101DragAnchor = tgx101DragLast = position;
    tgx101DragWas.clear();
    tgx101DragWas.put(chat.getChatId(), isChatSelected(chat));
    // (user 2026-12-09 recording 20:52 «если я начинаю проводить по уже выделенному, то выделение не должно уходить»): a drag
    // always selects — one that starts on a selected chat keeps it and adds the rest
    tgx101DragTarget = true;
    if (!isChatSelected(chat)) selectUnselectChat(chat, true);
    if (chatsView.getParent() != null) chatsView.getParent().requestDisallowInterceptTouchEvent(true);
    org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.TICK);
    org.thunderdog.challegram.Tgx101Diag.mark("chats: drag select starts at " + position + ", " + (tgx101DragTarget ? "selecting" : "unselecting"));
    chatsView.postOnAnimation(tgx101DragScroll);
  }

  private void tgx101SetDragState (int position, boolean inRange) {
    TGChat chat = adapter.getChatByItemPosition(position);
    if (!canSelectChat(chat)) return;
    long id = chat.getChatId();
    if (tgx101DragWas.indexOfKey(id) < 0) tgx101DragWas.put(id, isChatSelected(chat));
    boolean want = inRange ? tgx101DragTarget : tgx101DragWas.get(id);
    if (isChatSelected(chat) != want) selectUnselectChat(chat, true);
  }

  private void tgx101DragTo (float y) {
    if (chatsView == null || adapter == null) return;
    View child = chatsView.findChildViewUnder(chatsView.getWidth() / 2f, Math.max(0f, Math.min(chatsView.getHeight() - 1f, y)));
    if (child == null) return;
    int position = chatsView.getChildAdapterPosition(child);
    if (position == RecyclerView.NO_POSITION || position == tgx101DragLast) return;
    int lo = Math.min(tgx101DragAnchor, Math.min(position, tgx101DragLast)), hi = Math.max(tgx101DragAnchor, Math.max(position, tgx101DragLast));
    int from = Math.min(tgx101DragAnchor, position), to = Math.max(tgx101DragAnchor, position);
    for (int p = lo; p <= hi; p++) tgx101SetDragState(p, p >= from && p <= to);
    tgx101DragLast = position;
  }

  private void tgx101EndDragSelect () {
    if (!tgx101DragSel) return;
    tgx101DragSel = false;
    if (chatsView != null) chatsView.removeCallbacks(tgx101DragScroll);
    org.thunderdog.challegram.Tgx101Diag.mark("chats: drag select ends — " + getSelectedChatCount() + " selected");
    tgx101DragWas.clear();
  }

  /** true — the drag has the finger */
  private boolean tgx101DragTouch (RecyclerView rv, android.view.MotionEvent e) {
    switch (e.getActionMasked()) {
      case android.view.MotionEvent.ACTION_DOWN: {
        tgx101DragArmed = false;
        if (getSelectedChatCount() > 0 && !tgx101Pulling) {
          View child = rv.findChildViewUnder(e.getX(), e.getY());
          boolean avatar = Lang.rtl() ? e.getX() > rv.getWidth() - Screen.dp(76f) : e.getX() < Screen.dp(76f);
          if (child instanceof ChatView && avatar && canSelectChat(((ChatView) child).getChat())) {
            tgx101DragArmed = true;
            tgx101DragDownX = e.getX();
            tgx101DragDownY = e.getY();
          }
        }
        tgx101DragY = e.getY();
        return false;
      }
      case android.view.MotionEvent.ACTION_MOVE: {
        tgx101DragY = e.getY();
        if (tgx101DragSel) {
          tgx101DragTo(e.getY());
          return true;
        }
        if (tgx101DragArmed) {
          float dy = Math.abs(e.getY() - tgx101DragDownY), dx = Math.abs(e.getX() - tgx101DragDownX);
          if (dx > Screen.getTouchSlop() && dx > dy) {
            tgx101DragArmed = false; // sideways: the pager's swipe
          } else if (dy > Screen.getTouchSlop()) {
            tgx101DragArmed = false;
            View child = rv.findChildViewUnder(tgx101DragDownX, tgx101DragDownY);
            if (child != null) {
              child.cancelLongPress();
              child.setPressed(false);
              tgx101StartDragSelect(rv.getChildAdapterPosition(child));
              tgx101DragTo(e.getY());
              return tgx101DragSel;
            }
          }
        }
        return false;
      }
      case android.view.MotionEvent.ACTION_UP:
      case android.view.MotionEvent.ACTION_CANCEL: {
        tgx101DragArmed = false;
        boolean had = tgx101DragSel;
        tgx101EndDragSelect();
        return had;
      }
    }
    return tgx101DragSel;
  }

  private void tgx101TrackListFinger () {
    chatsView.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
      @Override
      public boolean onInterceptTouchEvent (@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
        return tgx101DragTouch(rv, e);
      }

      @Override
      public void onTouchEvent (@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
        tgx101DragTouch(rv, e);
      }

      @Override
      public void onRequestDisallowInterceptTouchEvent (boolean disallow) { }
    });
    chatsView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_IDLE && !tgx101ListOps.isEmpty()) tgx101PostListFlush(TGX101_LIST_AFTER_FINGER_MS);
      }
    });
  }

  /** every touch of the list, told by the list's own dispatch: a held row takes the rest of its touch for itself, so item
   *  listeners never saw that finger go up, and a chat archived from the hold menu stayed for up to 6 s (user 2026-12-26) */
  public void tgx101ListFinger (android.view.MotionEvent e) {
    int action = e.getActionMasked();
    if (action == android.view.MotionEvent.ACTION_DOWN) {
      tgx101ListFinger = true;
      tgx101ListFingerAt = android.os.SystemClock.uptimeMillis();
    } else if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
      tgx101ListFinger = false;
      tgx101ListPinDrag = false;
      if (!tgx101ListOps.isEmpty()) tgx101PostListFlush(TGX101_LIST_AFTER_FINGER_MS);
    }
  }

  // Destructor

  @Override
  public void destroy () {
    super.destroy();
    tgx101ListOps.clear();
    if (chatsView != null) chatsView.removeCallbacks(tgx101ListFlush);
    if (tgx101StoriesStrip != null) {
      tgx101StoriesStrip.destroy();
    }
    if (tgx101BirthdayAnimator != null) tgx101BirthdayAnimator.cancel();
    tgx101RemoveBirthdayBar();
    if (liveLocationHelper != null) {
      liveLocationHelper.destroy();
    }
    if (chatsViewport != null) {
      chatsViewport.performDestroy();
    }
    if (archiveList != null) {
      archiveList.unsubscribeFromUpdates(archiveListListener);
    }
    if (adapter != null) {
      List<TGChat> chats = adapter.getChats();
      for (TGChat chat : chats) {
        chat.performDestroy();
      }
    }
    if (chatsView != null) {
      chatsView.setAdapter(null);
    }
    Settings.instance().removeChatListModeListener(this);
    tdlib.settings().removeUserPreferenceChangeListener(this);
    tdlib.listeners().unsubscribeFromGlobalUpdates(this);
    tdlib.cache().unsubscribeFromGlobalUpdates(this);
    list.performDestroy();
    TGLegacyManager.instance().removeEmojiListener(this);
    tdlib.contacts().removeListener(this);
    tdlib.context().dateManager().removeListener(this);
    tdlib.listeners().removeChatFolderListener(chatFolderId(), this);
  }

  // Updates

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    if (chatsView != null) {
      chatsView.invalidateAll();
    }
  }

  @Override
  public void onChatTopMessageChanged (final long chatId, @Nullable final TdApi.Message topMessage) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatTopMessage(chatId, topMessage);
      }
    });
  }

  @Override
  public void onChatPositionChanged (final long chatId, final TdApi.ChatPosition position, boolean orderChanged, boolean sourceChanged, boolean pinStateChanged) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatPosition(chatId, position, orderChanged, sourceChanged, pinStateChanged);
        if (position.order == 0) {
          checkChatSelected(chatId);
        }
      }
    });
  }

  @Override
  public void onChatTitleChanged (final long chatId, final String title) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatTitle(chatId, title);
      }
    });
  }

  @Override
  public void onChatPermissionsChanged (long chatId, TdApi.ChatPermissions permissions) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatPermissionsChanged(chatId, permissions);
      }
    });
  }

  @Override
  public void onChatClientDataChanged (long chatId, @Nullable String clientData) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatClientData(chatId, clientData);
      }
    });
  }

  @Override
  public void onChatMarkedAsUnread (long chatId, boolean isMarkedAsUnread) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatMarkedAsUnread(chatId, isMarkedAsUnread);
      }
    });
  }

  @Override
  public void onChatPhotoChanged (final long chatId, final @Nullable TdApi.ChatPhotoInfo photo) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatPhoto(chatId, photo);
      }
    });
  }

  @Override
  public void onChatReadInbox (final long chatId, final long lastReadInboxMessageId, final int unreadCount, boolean availabilityChanged) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatReadInbox(chatId, lastReadInboxMessageId, unreadCount);
      }
    });
  }

  @Override
  public void onMessageUnreadReactionsChanged (long chatId, long messageId, @Nullable TdApi.UnreadReaction[] unreadReactions, int unreadReactionCount){
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatUnreadReactionCount(chatId, unreadReactionCount);
      }
    });
  }

  @Override
  public void onChatUnreadReactionCount (long chatId, int unreadReactionCount, boolean availabilityChanged) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatUnreadReactionCount(chatId, unreadReactionCount);
      }
    });
  }

  @Override
  public void onChatUnreadMentionCount(final long chatId, final int unreadMentionCount, boolean availabilityChanged) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatUnreadMentionCount(chatId, unreadMentionCount);
      }
    });
  }

  @Override
  public void onChatHasScheduledMessagesChanged (long chatId, boolean hasScheduledMessages) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatHasScheduledMessages(chatId, hasScheduledMessages);
      }
    });
  }

  @Override
  public void onChatReadOutbox (final long chatId, final long lastReadOutboxMessageId) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatReadOutbox(chatId, lastReadOutboxMessageId);
      }
    });
  }

  @Override
  public void onChatDraftMessageChanged (final long chatId, final @Nullable TdApi.DraftMessage draftMessage) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatDraftMessage(chatId, draftMessage);
      }
    });
  }

  // Secret Chat updates

  @Override
  public void onSecretChatUpdated (final TdApi.SecretChat secretChat) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateSecretChat(secretChat);
      }
    });
  }


  // Connection updates

  @Override
  public void onConnectionStateChanged (int newState, int oldState) {
    runOnUiThreadOptional(() -> updateNetworkStatus(newState));
  }

  @Override
  public void onConnectionDisplayStatusChanged () {
    int connectionState = tdlib.connectionState();
    if (connectionState != ConnectionState.CONNECTED) {
      runOnUiThreadOptional(() -> {
        updateNetworkStatus(connectionState);
      });
    }
  }

  // Setting updates

  @Override
  public void onNotificationSettingsChanged (TdApi.NotificationSettingsScope scope, TdApi.ScopeNotificationSettings settings) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateNotificationSettings(scope, settings);
      }
    });
  }

  @Override
  public void onNotificationSettingsChanged (long chatId, TdApi.ChatNotificationSettings settings) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateNotificationSettings(chatId, settings);
      }
    });
  }

  @Override
  public void onPreferenceChanged(Tdlib tdlib, long key, boolean value) {
    if (this.tdlib.id() == tdlib.id() && key == TdlibSettingsManager.PREFERENCE_HIDE_ARCHIVE) {
      setHideArchive(value);
    }
  }

  // Message updates (usually affect only data)

  @Override
  public void onMessageSendAcknowledged (final long chatId, final long messageId) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.refreshLastMessage(chatId, messageId, false);
      }
    });
  }

  @Override
  @UiThread
  public void onDateChanged () {
    if (!isDestroyed() && chatsView != null) {
      chatsView.updateRelativeDate();
      tgx101CheckBirthdays();
    }
  }

  @Override
  public void onTimeFormatChanged () {
    onDateChanged();
  }

  @Override
  public void onMessageSendSucceeded (final TdApi.Message message, final long oldMessageId) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateMessageSendSucceeded(message, oldMessageId);
      }
    });
  }

  @Override
  public void onMessageContentChanged (final long chatId, final long messageId, final TdApi.MessageContent newContent) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateMessageContent(chatId, messageId, newContent);
      }
    });
  }

  @Override
  public void onMessagePendingContentChanged (long chatId, long messageId) {
    tdlib.uiExecute(() -> {
      if (chatsView != null) {
        chatsView.refreshLastMessage(chatId, messageId, true);
      }
    });
  }

  @Override
  public void onMessageInteractionInfoChanged (long chatId, long messageId, @Nullable TdApi.MessageInteractionInfo interactionInfo) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateMessageInteractionInfo(chatId, messageId, interactionInfo);
      }
    });
  }

  @Override
  public void onMessagesDeleted (long chatId, long[] messageIds) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateMessagesDeleted(chatId, messageIds);
      }
    });
  }

  // Counter updates

  @Override
  public void onChatCounterChanged (@NonNull TdApi.ChatList chatList, TdlibCounter counter, boolean availabilityChanged, int totalCount, int unreadCount, int unreadUnmutedCount) {
    if (totalCount == 0 && chatList.getConstructor() != TdApi.ChatListMain.CONSTRUCTOR && Td.equalsTo(this.chatList, chatList)) {
      runOnUiThreadOptional(() -> {
        if (!isDestroyed() && !isBaseController()) {
          navigateBack();
        }
      });
    }
  }

  // Data updates

  @Override
  public void onSupergroupUpdated (final TdApi.Supergroup supergroup) {
    if (!TD.isMember(supergroup.status)) {
      runOnUiThreadOptional(() -> {
        checkChatSelected(ChatId.fromSupergroupId(supergroup.id));
      });
    }
  }

  @Override
  public void onBasicGroupUpdated (final TdApi.BasicGroup basicGroup, boolean migratedToSupergroup) {
    if (!TD.isMember(basicGroup.status)) {
      runOnUiThreadOptional(() -> {
        checkChatSelected(ChatId.fromBasicGroupId(basicGroup.id));
      });
    }
  }

  @Override
  public void onUserUpdated (final TdApi.User user) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateUser(user);
      }
    });
  }

  @Override
  public void onUserStatusChanged (long userId, TdApi.UserStatus status, boolean uiOnly) {
    if (chatsView != null) {
      chatsView.updateUserStatus(userId);
    }
  }

  @Override
  public void onChatFolderNewChatsChanged (int chatFolderId) {
    runOnUiThreadOptional(() -> {
      if (chatFolderId == chatFolderId() && chatFolderNewChatsPoller != null && chatFolderNewChatsPoller.isStarted()) {
        chatFolderNewChatsPoller.restart();
      }
    });
  }

  // System sharing

  public void shareIntent (Intent intent) {
    shareIntent(intent, true);
  }

  private void shareIntent (Intent intent, boolean share) {
    shareIntent = intent;
    if (share) {
      shareIntentIfReady();
    }
  }

  private void shareIntentIfReady () {
    if (shareIntent == null || progressVisible) {
      return;
    }
    final Intent intent = shareIntent;
    shareIntent = null;
    final String type = intent.getType() == null ? "" : intent.getType();
    switch (type) {
      case "text/plain":
      case "message/rfc822": {
        String text = intent.getStringExtra(Intent.EXTRA_TEXT);
        if (text == null) {
          CharSequence sequence = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
          if (sequence != null) {
            text = sequence.toString();
          }
        }
        if (text != null && (text = text.trim()).length() > 0) {
          ShareController c = new ShareController(context, tdlib);
          c.setArguments(new ShareController.Args(text));
          c.show();
        }
        break;
      }
    }
  }

  // Arguments that may be passed to ChatsController

  public static class Arguments {
    public ChatFilter filter;
    public PickerDelegate pickerDelegate;
    public TdApi.ChatList chatList;
    public boolean isBaseController;
    public boolean needMessagesSearch;
    public @Nullable Object tag;

    public Arguments (ChatFilter filter) {
      this.filter = filter;
    }

    public Arguments (TdApi.ChatList chatList) {
      this.chatList = chatList;
    }

    public Arguments (PickerDelegate delegate) {
      this.pickerDelegate = delegate;
    }

    public Arguments (ChatFilter filter, PickerDelegate pickerDelegate) {
      this.filter = filter;
      this.pickerDelegate = pickerDelegate;
    }

    public Arguments setNeedMessagesSearch (boolean needMessagesSearch) {
      this.needMessagesSearch = needMessagesSearch;
      return this;
    }

    public Arguments setChatList (TdApi.ChatList chatList) {
      this.chatList = chatList;
      return this;
    }

    public Arguments setIsBase (boolean isBase) {
      this.isBaseController = isBase;
      return this;
    }

    public Arguments setTag (@Nullable Object tag) {
      this.tag = tag;
      return this;
    }
  }

  // Force

  @Override
  public void onPrepareForceTouchContext (ForceTouchView.ForceTouchContext context) {
    context.setIsMatchParent(true);
  }

  private TooltipOverlayView.TooltipInfo dragTooltip;

  @Override
  public boolean onInterceptLongPress (BaseView v, float x, float y) {
    if (!(v instanceof ChatView) || !((ChatView) v).canStartDrag(x, y))
      return false;
    TGChat chat = ((ChatView) v).getChat();
    if (chatsView != null && chat.isPinned() && adapter.canDragPinnedChats()) {
      RecyclerView.ViewHolder viewHolder = chatsView.getChildViewHolder(v);
      if (viewHolder != null) {
        v.dropPress(x, y);
        context.hideContextualPopups(true);
        touchHelper.startDrag(viewHolder);
        if (dragTooltip != null)
          dragTooltip.hide(true);
        if (org.thunderdog.challegram.Tgx101Hints.take(org.thunderdog.challegram.Tgx101Hints.DRAG_CHATS)) { // TGx101: twice at most
          dragTooltip = context.tooltipManager().builder(v).controller(getParentOrSelf()).locate((targetView, outRect) -> ((ChatView) targetView).getAvatarReceiver().toRect(outRect)).show(tdlib, R.string.DragChatsHint);
        }
        return true;
      }
    }
    return false;
  }
}
