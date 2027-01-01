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
 * File created on 10/09/2015 at 16:42
 */
package org.thunderdog.challegram.component.chat;

import android.content.res.Configuration;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.AnyThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;
import androidx.annotation.WorkerThread;
import androidx.collection.LongSparseArray;
import androidx.core.os.CancellationSignal;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.data.TGMessageBotInfo;
import org.thunderdog.challegram.data.TGMessageVideo;
import org.thunderdog.challegram.data.ThreadInfo;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.mediaview.data.MediaStack;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.player.TGPlayerController;
import org.thunderdog.challegram.telegram.ListManager;
import org.thunderdog.challegram.telegram.MessageEditListener;
import org.thunderdog.challegram.telegram.MessageListManager;
import org.thunderdog.challegram.telegram.MessageListener;
import org.thunderdog.challegram.telegram.MessageThreadListener;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.telegram.TdlibMessageViewer;
import org.thunderdog.challegram.telegram.TdlibSettingsManager;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.PropertyId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.FeatureToggles;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.SettingHolder;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Size;
import org.thunderdog.challegram.util.CancellableResultHandler;
import org.thunderdog.challegram.util.ScrollJumpCompensator;
import org.thunderdog.challegram.v.MessagesRecyclerView;
import org.thunderdog.challegram.widget.ForceTouchView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import me.vkryl.core.ArrayUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.FutureBool;
import me.vkryl.core.lambda.RunnableData;
import tgx.td.ChatId;
import tgx.td.MessageId;
import tgx.td.Td;

public class MessagesManager implements Client.ResultHandler, MessagesSearchManager.Delegate,
  MessageListener, MessageEditListener, MessageThreadListener, Comparator<TGMessage>, TGPlayerController.PlayListBuilder, BaseActivity.PasscodeListener, TdlibCache.ChatMemberStatusChangeListener, TdlibSettingsManager.DismissMessageListener {
  private final MessagesController controller;
  private final Tdlib tdlib;
  private MessagesAdapter adapter;
  private LinearLayoutManager manager;
  private final RecyclerView.OnScrollListener listener;
  private final MessagesSearchManagerMiddleware searchMiddleware;

  private final MessagesLoader loader;
  private final MessageResize<TGMessage> messageResize =
    new MessageResize<>(new MessageResize.Messages<TGMessage>() {
    @Override
    public int getMessageTop (TGMessage message) {
      return MessagesManager.this.getMessageTop(message);
    }

    @Override
    public boolean setMessageTop (TGMessage message, int top) {
      return MessagesManager.this.setMessageTop(message, top);
    }

    @Override
    public boolean measureResize (TGMessage message, int finalHeight, MessageResizeRules rules) {
      return MessagesManager.this.measureResize(message, finalHeight, rules);
    }

    @Override
    public boolean findVisiblePart (TGMessage message, int[] range) {
      return MessagesManager.this.findVisiblePart(message, range);
    }

    @Override
    public ViewTreeObserver getViewTreeObserver () {
      return controller.getMessagesView().getViewTreeObserver();
    }

    @Override
    public String getLogName (TGMessage message) {
      return String.valueOf(message.getId());
    }

    @Override
    public String getLogEdges (TGMessage message) {
      final int top = getMessageTop(message);
      final boolean useBubbles = message.useBubbles();
      final int bubbleTop = top + (useBubbles ? message.getTopContentEdge() : 0);
      final int bottomEdge =
        useBubbles ? message.getBottomContentEdge() : message.getHeight();
      return bubbleTop + " " + (top + bottomEdge) + " view " + top + " " + message.getHeight();
    }
  });

  private String eventLogQuery;
  private long[] eventLogUserIds;
  private TdApi.ChatEventLogFilters eventLogFilters;

  private LongSparseArray<TdApi.ChatAdministrator> chatAdmins;

  private static final int TOP_PRELOAD_COUNT = 10;
  private static final int BOTTOM_PRELOAD_COUNT = 7;

  private boolean isScrolling;
  private boolean wasScrollByUser;
  private int userScrollActionsCount;

  public MessagesManager (final MessagesController controller) {
    this.controller = controller;
    controller.context().addPasscodeListener(this);
    this.tdlib = controller.tdlib();
    this.searchMiddleware = new MessagesSearchManagerMiddleware(tdlib);
    this.loader = new MessagesLoader(this, searchMiddleware);
    this.listener = new RecyclerView.OnScrollListener() {
      @Override
      public void onScrollStateChanged (RecyclerView recyclerView, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
          messageResize.setListDragged(true);
          controller.collapsePinnedMessagesBar(true);
          if (Settings.instance().needHideChatKeyboardOnScroll()) {
            controller.hideAllKeyboards();
          }
          userScrollActionsCount++;
          wasScrollByUser = true;
        }
        boolean isScrolling = newState != RecyclerView.SCROLL_STATE_IDLE;
        if (MessagesManager.this.isScrolling != isScrolling) {
          MessagesManager.this.isScrolling = isScrolling;
          if (!isScrolling) {
            viewMessages(true);
          }
        }
        if (newState == RecyclerView.SCROLL_STATE_IDLE) {
          messageResize.setListDragged(false);
          saveScrollPosition();
          tgx101GlidingNew = false;
          if (tgx101AutoScrolling) {
            tgx101AutoScrolling = false;
            tgx101ScrollDistance = 0;
            checkScrollToBottomButton();
          }
        } else if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
          tgx101AutoScrolling = false; // the finger takes over
          tgx101GlidingNew = false;
          tgx101UserScrolledSinceJump = true;
          tgx101FingerScroll = true;
        }
        // (group 2026-11-03 22:04, 22:12 «после отправки дата не должна подсвечиваться», «дата только по свайпу по чату»):
        // the glide after sending and the jumps are the app's own scrolls — the date comes with the finger and its fling
        ((MessagesRecyclerView) recyclerView).setIsScrolling(tgx101FingerScroll && newState != RecyclerView.SCROLL_STATE_IDLE);
        if (newState == RecyclerView.SCROLL_STATE_IDLE) tgx101FingerScroll = false;
      }

      @Override
      public void onScrolled (RecyclerView recyclerView, int dx, int dy) {
        viewMessages(true);
        if (dy != 0) {
          messageResize.onListScrolled(dy);
        }
        if (dy == 0) {
          saveScrollPositionOnLayout();
          ((MessagesRecyclerView) recyclerView).showDateForcely();
        }
        if (dy != 0 && !hasScrolled && loader.getChatId() != 0) {
          hasScrolled = true;
          controller.onInteractedWithContent();
          controller.onFirstChatScroll();
        }
        controller.context().reactionsOverlayManager().addOffset(0, -dy);
        tgx101TrackScrollDirection(dy);
      }
    };

    this.useReactionBubblesValue = checkReactionBubbles();
    this.usedTranslateStyleMode = checkTranslateStyleMode();
  }

  public int getUserScrollActionsCount () {
    return userScrollActionsCount;
  }

  public int getKnownTotalMessageCount () {
    return loader.getKnownTotalMessageCount();
  }

  @Override
  public void onChatMemberStatusChange (long chatId, TdApi.ChatMember member) {
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId && chatAdmins != null && member.memberId.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR) {
        final long userId = ((TdApi.MessageSenderUser) member.memberId).userId;
        int existingIndex = chatAdmins.indexOfKey(userId);
        TdApi.ChatAdministrator existingAdmin = existingIndex >= 0 ? chatAdmins.valueAt(existingIndex) : null;
        boolean changed = false;
        if (TD.isAdmin(member.status)) {
          if (existingIndex >= 0) {
            // Just update the title, if needed
            if (!StringUtils.equalsOrBothEmpty(existingAdmin.customTitle, member.tag)) {
              existingAdmin.customTitle = member.tag;
              changed = true;
            }
          } else {
            // Add admin
            boolean canBeEdited = member.status.getConstructor() == TdApi.ChatMemberStatusAdministrator.CONSTRUCTOR && ((TdApi.ChatMemberStatusAdministrator) member.status).canBeEdited;
            chatAdmins.put(userId, new TdApi.ChatAdministrator(userId, member.tag, TD.isCreator(member.status), canBeEdited));
            changed = true;
          }
        } else {
          if (existingIndex >= 0) {
            // Remove admin
            chatAdmins.removeAt(existingIndex);
            changed = true;
          }
        }
        if (changed) {
          updateAdministratorSigns();
        }
      }
    });
  }

  public void setChatAdmins (TdApi.ChatAdministrators administrators) {
    LongSparseArray<TdApi.ChatAdministrator> chatAdmins = new LongSparseArray<>(administrators.administrators.length);
    for (TdApi.ChatAdministrator admin : administrators.administrators) {
      chatAdmins.put(admin.userId, admin);
    }
    this.chatAdmins = chatAdmins;
    updateAdministratorSigns();
  }

  private void updateAdministratorSigns () {
    long adminUserId = 0;
    TdApi.ChatAdministrator administrator = null;
    for (int i = 0; i < adapter.getMessageCount(); i++) {
      TGMessage msg = adapter.getMessage(i);
      if (msg == null) {
        continue;
      }
      long userId = Td.getSenderUserId(msg.getMessage());
      if (adminUserId != userId) {
        administrator = chatAdmins != null ? chatAdmins.get(adminUserId = userId) : null;
      }
      msg.setAdministratorSign(administrator);
    }
  }

  // Utils used by TGMessage

  public final boolean isMessageSelected (long chatId, long messageId, TGMessage container) {
    return controller.isMessageSelected(chatId, messageId, container);
  }

  public float getSelectableFactor () {
    return controller.getSelectableFactor();
  }

  // Implementation

  public LongSparseArray<TdApi.ChatAdministrator> getChatAdmins () {
    return chatAdmins;
  }

  private int firstVisibleProtectedPosition = -1, lastVisibleProtectedPosition = -1;

  private void checkVisibleContentProtection (int first, int last) {
    switch (loader.getSpecialMode()) {
      case MessagesLoader.SPECIAL_MODE_NONE:
      case MessagesLoader.SPECIAL_MODE_SEARCH:
      case MessagesLoader.SPECIAL_MODE_SCHEDULED:
        break;
      case MessagesLoader.SPECIAL_MODE_EVENT_LOG:
      case MessagesLoader.SPECIAL_MODE_RESTRICTED:
        return;
    }

    if (firstVisibleProtectedPosition == first && lastVisibleProtectedPosition == last) {
      return;
    }

    firstVisibleProtectedPosition = first;
    lastVisibleProtectedPosition = last;

    boolean hasVisibleProtectedContent = false;

    for (int i = first; i <= last; i++) {
      View view = manager.findViewByPosition(i);
      if (view instanceof MessageProvider) {
        TGMessage message = ((MessageProvider) view).getMessage();
        if (message != null && !message.canBeSaved() && !message.isSponsoredMessage()) {
          hasVisibleProtectedContent = true;
          break;
        }
      }
    }

    setHasVisibleProtectedContent(hasVisibleProtectedContent);
  }

  public void viewMessages (boolean byScroll) {
    if (!byScroll && messageViewer != null) {
      messageViewer.run();
    }
    if (manager != null) {
      int first = manager.findFirstVisibleItemPosition();
      int last = manager.findLastVisibleItemPosition();

      if (first != -1 && last != -1) {
        boolean checkedMessages = viewDisplayedMessages(first, last);
        if (checkedMessages) {
          firstVisibleProtectedPosition = lastVisibleProtectedPosition = -1;
        } else {
          checkVisibleContentProtection(first, last);
        }
        if (isFocused && !(first - BOTTOM_PRELOAD_COUNT <= 0 && loader.loadMore(false)) && last + TOP_PRELOAD_COUNT >= adapter.getItemCount()) {
          loader.loadMore(true);
        }
        checkMessageThreadUnreadCounter(first);
      }
      checkScrollButton(first, last);
      checkMessageThreadHeaderPreview(last);

      controller.checkRoundVideo(first, last, true);
    }
  }

  public void onViewportMeasure () {
    viewMessages(false);
    saveScrollPositionOnLayout();
  }

  private void saveScrollPositionOnLayout () {
    // A message whose height animates requests layout on each of its frames, so the position is
    // saved once, on the layout after its last frame
    if (!hasAnimatingHeight()) {
      saveScrollPosition();
    }
  }

  private boolean hasAnimatingHeight () {
    for (int i = 0; manager != null && i < manager.getChildCount(); i++) {
      final MessageView messageView = MessagesHolder.findMessageView(manager.getChildAt(i));
      final TGMessage message = messageView != null ? messageView.getMessage() : null;
      if (message != null && message.isAnimatingHeight()) {
        return true;
      }
    }
    return false;
  }

  private long lastViewedMentionMessageId;

  private boolean viewDisplayedMessages (int first, int last) {
    if (first == -1 || last == -1) {
      return false;
    }

    boolean headerVisible = false;
    boolean hasProtectedContent = false;

    for (int viewIndex = first; viewIndex <= last; viewIndex++) {
      View view = manager.findViewByPosition(viewIndex);
      TGMessage msg = view instanceof MessageProvider ? ((MessageProvider) view).getMessage() : null;
      if (msg != null && msg.getChatId() == loader.getChatId()) {
        if (!msg.canBeSaved() && !msg.isSponsoredMessage()) {
          hasProtectedContent = true;
        }
        if (isHeaderMessage(msg)) {
          headerVisible = true;
        }
      }
    }

    setHasVisibleProtectedContent(hasProtectedContent);
    setHeaderVisible(headerVisible);

    return true;
  }

  public interface MessageProvider extends TdlibUi.MessageProvider {
    TGMessage getMessage ();


    // MessageProvider

    @Override
    default boolean isSponsoredMessage () {
      TGMessage msg = getMessage();
      return msg != null && !msg.isFakeMessage() && msg.isSponsoredMessage();
    }

    @Override
    default TdApi.SponsoredMessage getVisibleSponsoredMessage () {
      TGMessage msg = getMessage();
      return msg != null && !msg.isFakeMessage() ? msg.getSponsoredMessage() : null;
    }

    @Override
    default boolean isMediaGroup () {
      TGMessage msg = getMessage();
      return msg != null && !msg.isFakeMessage() && msg.getCombinedMessageCount() > 1;
    }

    @Override
    default List<TdApi.Message> getVisibleMediaGroup () {
      TGMessage msg = getMessage();
      if (msg != null && !msg.isFakeMessage()) {
        return Arrays.asList(msg.getAllMessages());
      }
      return null;
    }

    @Override
    default TdApi.Message getVisibleMessage () {
      TGMessage msg = getMessage();
      return msg != null && !msg.isFakeMessage() ? msg.getMessage() : null;
    }

    @Override
    default long getVisibleChatId () {
      TGMessage msg = getMessage();
      return msg != null && !msg.isFakeMessage() ? msg.getChatId() : 0;
    }

    @Override
    default int getVisibleMessageFlags () {
      TGMessage msg = getMessage();
      if (msg != null && !msg.isFakeMessage()) {
        int flags;
        if (msg.isHot()) {
          flags = TdlibMessageViewer.Flags.NO_SCREENSHOT_NOTIFICATION;
        } else {
          flags = TdlibMessageViewer.Flags.NO_SENSITIVE_SCREENSHOT_NOTIFICATION;
        }
        if (msg.needRefreshViewCount()) {
          flags |= TdlibMessageViewer.Flags.REFRESH_INTERACTION_INFO;
        }
        return flags;
      }
      return 0;
    }
  }

  private boolean lastScrollToBottomVisible;

  private boolean isLastMessageSponsored () {
    TGMessage msg = adapter.getBottomMessage();
    return msg != null && msg.isSponsoredMessage();
  }

  private void checkScrollButton (int first, int last) {
    if (controller().inWallpaperPreviewMode())
      return;
    boolean hasMessages = getActiveMessageCount() > 0;
    boolean isVisible = hasMessages && first != -1 && last != -1 && first >= (isLastMessageSponsored() ? 1 : 0) && last < adapter.getMessageCount();
    if (isVisible) {
      isVisible = first >= 2;
      if (!isVisible) {
        int recyclerHeight = getRecyclerHeight();
        int checkHeight = recyclerHeight / 2;

        long sumHeight = 0;
        for (int i = 0; i < first; i++) {
          TGMessage msg = adapter.getMessage(i);
          if (msg != null && !msg.isSponsoredMessage()) {
            sumHeight += msg.getHeight();
            if (sumHeight >= checkHeight) {
              break;
            }
          }
        }
        View view = manager.findViewByPosition(first);
        if (view != null) {
          sumHeight += view.getBottom() - recyclerHeight;
        }
        isVisible = sumHeight >= checkHeight;
      }
    }
    lastScrollToBottomVisible = isVisible;
    // TGx101: back at the very bottom by hand after jumping to a quoted / pinned message — the «return» arrow is
    // no longer needed (it stayed over the last message although there was nothing below)
    if (!isVisible && first == 0 && hasReturnMessage() && !loader.canLoadBottom() && tgx101UserScrolledSinceJump) { // TGx101: by hand only — on the jump's own first frame the list was still at the bottom and the arrow vanished at once
      View bottomView = manager.findViewByPosition(0);
      if (bottomView != null && bottomView.getBottom() <= getRecyclerHeight()) {
        revokeReturnMessages();
      }
    }
    checkScrollToBottomButton();
  }

  // TGx101 (user 11.10): the scroll-down arrow shows up only while scrolling down towards the newest messages
  // (dy > 0 in the reversed list) and hides again when scrolling up into the history; a short dead zone keeps
  // finger jitter from blinking it. The «return» arrow after a jump to a quote is not affected.
  // (user 2026-11-22 «когда захожу в чат, стрелка не появляется сразу, её нужно вызывать свайпом»): a chat opened above
  // its newest message shows the arrow at once; scrolling up hides it, scrolling down brings it back, as before
  private boolean tgx101ScrollingDown = true;
  private int tgx101ScrollDistance;

  private void tgx101TrackScrollDirection (int dy) {
    if (dy == 0 || tgx101AutoScrolling) {
      return;
    }
    // (2027-01-01): a message that opens downwards is held by moving the list — that counted as a scroll up, the arrow went
    // away and a channel's «Follow» unfolded into the wide bar over the very text that was opening
    if (org.thunderdog.challegram.util.ScrollJumpCompensator.isShifting()) {
      return;
    }
    if (controller.getMessagesView() != null && controller.getMessagesView().getScrollState() == RecyclerView.SCROLL_STATE_DRAGGING) {
      controller.tgx101OnUserScroll();
    }
    if ((dy > 0) != (tgx101ScrollDistance > 0)) {
      tgx101ScrollDistance = 0;
    }
    tgx101ScrollDistance += dy;
    // (user 2026-12-13 «стрелка прозрачная, когда двигаешь чат»: at 24 dp a slow back-and-forth finger flipped it every
    // 0.3–0.5 s, so it hung half-faded; the official app's ChatActivity waits for 100 dp either way)
    if (Math.abs(tgx101ScrollDistance) >= Screen.dp(100f)) {
      boolean down = tgx101ScrollDistance > 0;
      if (!down && tgx101ArrowHold && controller.getMessagesView() != null && controller.getMessagesView().getScrollState() == RecyclerView.SCROLL_STATE_DRAGGING) {
        tgx101ArrowHold = false; // the finger took the chat up: the arrow goes by the scroll direction again
      }
      if (tgx101ScrollingDown != down) {
        tgx101ScrollingDown = down;
        checkScrollToBottomButton();
      }
    }
  }

  private String tgx101LastArrowReason;

  // TGx101 (user 2026-12-04 «стрелка сразу тухнет… чтобы не опуститься в самый низ, нужно провести чат и опять нажать»):
  // after a tap that stops short of the end (the remembered place, the first unread) the arrow stays for the next step
  // until the end is reached, the finger takes the chat up, or the next tap goes all the way
  private boolean tgx101ArrowHold;

  /** the arrow's memory is one chat's own (user 2026-12-28 «висит стрелка, хотя чат в самом низу», journal 13:38–13:40: the hold
   *  for the next step was left by another chat, and the arrow stood in every chat opened after it) */
  private void tgx101ResetArrow () {
    tgx101ArrowHold = false;
    tgx101ScrollingDown = true; // the next chat opens with the arrow in view
    tgx101ScrollDistance = 0;
    tgx101AutoScrolling = false;
    tgx101UserScrolledSinceJump = true;
  }

  public void tgx101SetArrowHold (boolean hold) {
    if (tgx101ArrowHold != hold) {
      tgx101ArrowHold = hold;
      org.thunderdog.challegram.Tgx101Diag.mark("arrow: " + (hold ? "held for the next step" : "hold off"));
      checkScrollToBottomButton();
    }
  }

  private boolean tgx101AtVeryEnd () {
    if (loader.canLoadBottom() || hasReturnMessage() || manager == null) return false;
    if (manager.findFirstVisibleItemPosition() != 0) return false;
    View bottomView = manager.findViewByPosition(0);
    return bottomView != null && bottomView.getBottom() <= getRecyclerHeight() + Screen.dp(2f);
  }

  public void checkScrollToBottomButton () {
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      // TGx101: why the scroll-down arrow is shown (it appeared at the bottom of a chat with nothing below)
      String reason = getActiveMessageCount() == 0 ? "no messages" : "scrolled " + lastScrollToBottomVisible + ", down " + tgx101ScrollingDown + ", canLoadBottom " + loader.canLoadBottom() + ", return " + hasReturnMessage();
      if (!reason.equals(tgx101LastArrowReason)) {
        tgx101LastArrowReason = reason;
        org.thunderdog.challegram.Tgx101Diag.mark("chat arrow: " + reason);
      }
    }
    // (2026-12-13 11:44 test, log: «held for the next step» → «hold off — at the end» in the same ms) the tap that goes back
    // up still finds the list at the end — the hold is dropped only once the end is reached by hand after the jump
    if (tgx101ArrowHold && !tgx101AutoScrolling && tgx101UserScrolledSinceJump && tgx101AtVeryEnd()) {
      tgx101ArrowHold = false;
      org.thunderdog.challegram.Tgx101Diag.mark("arrow: hold off — at the end");
    }
    boolean visible = getActiveMessageCount() > 0 && ((tgx101ScrollingDown && (lastScrollToBottomVisible || loader.canLoadBottom())) || hasReturnMessage() || tgx101ArrowHold);
    controller.setScrollToBottomVisible(visible, isReturnAbove());
    if (visible) controller.tgx101CheckArrowSteps();
  }

  public void checkMessageThreadHeaderPreview (int last) {
    if (last == -1)
      return;
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread == null || !shouldShowThreadHeaderPreview())
      return;
    if (getActiveMessageCount() == 0) {
      controller.showHidePinnedMessage(false, null);
      return;
    }
    int messagePreviewHeight = SettingHolder.measureHeightForType(ListItem.TYPE_MESSAGE_PREVIEW);
    View view = manager.findViewByPosition(last);
    if (view == null || view.getTop() > messagePreviewHeight) {
      controller.showHidePinnedMessage(false, null);
      return;
    }
    TGMessage msg = view instanceof MessageProvider ? ((MessageProvider) view).getMessage() : null;
    int headerBottom = isHeaderMessage(msg) ? view.getBottom() : Integer.MIN_VALUE;
    boolean showHeaderPreview = headerBottom <= messagePreviewHeight;
    controller.showHidePinnedMessage(showHeaderPreview, messageThread.getOldestMessage());
  }

  public boolean shouldShowThreadHeaderPreview () {
    return loader.getMessageThread() != null && !inSpecialMode();
  }

  public void onCanLoadMoreBottomChanged () {
    checkScrollToBottomButton();
  }

  public void release () {
    controller.context().removePasscodeListener(this);
  }

  public void dismissPinnedMessage () {
    if (tdlib.isSelfChat(loader.getChatId()))
      return;
    long maxMessageId = maxPinnedMessageId();
    if (maxMessageId != 0) {
      tdlib.settings().dismissMessage(loader.getChatId(), maxMessageId);
      setPinnedMessagesAvailable(false);
    }
  }

  public long maxPinnedMessageId () {
    return pinnedMessages != null ? pinnedMessages.getMaxMessageId() : 0;
  }

  public int getPinnedMessageCount () {
    return pinnedMessages != null ? pinnedMessages.getTotalCount() : ListManager.COUNT_UNKNOWN;
  }

  private void checkPinnedMessages () {
    long chatId = loader.getChatId();
    setPinnedMessagesAvailable(pinnedMessages != null && pinnedMessages.isAvailable() &&
      !(tdlib.settings().isMessageDismissed(chatId, pinnedMessages.getMaxMessageId()) || tdlib.chatRestricted(chatId))
    );
  }

  @Override
  public void onPinnedMessageDismissed (long chatId, long messageId) {
    if (loader.getChatId() == chatId) {
      checkPinnedMessages();
    }
  }

  @Override
  public void onPinnedMessageRestored (long chatId) {
    if (loader.getChatId() == chatId) {
      checkPinnedMessages();
    }
  }

  public void restorePinnedMessage () {
    tdlib.settings().restorePinnedMessages(loader.getChatId());
    setPinnedMessagesAvailable(pinnedMessages != null && pinnedMessages.isAvailable());
  }

  public boolean canRestorePinnedMessage () {
    return pinnedMessages != null && pinnedMessages.isAvailable() && !pinnedMessagesAvailable;
  }

  public void destroy (ViewController<?> context) {
    resetScroll();
    returnToMessageIds = null;
    returnToStates = null;
    returnState = null;
    highlightMode = 0;
    tdlib.settings().removePinnedMessageDismissListener(this);
    highlightMessageId = null;
    hasScrolled = false;
    tgx101ResetArrow();
    lastViewedMentionMessageId = 0;
    lastViewedReactionMessageId = 0;
    chatAdmins = null;
    if (pinnedMessages != null) {
      pinnedMessages.performDestroy();
      pinnedMessages = null;
    }
    pinnedMessagesAvailable = false;
    hasVisibleProtectedContent = false;
    unsubscribeFromUpdates();
    mentionsHandler = null;
    reactionsHandler = null;
    closestMentions = null;
    closestUnreadReactions = null;
    final long chatId = loader.getChatId();
    if (chatId != 0) {
      if (Log.isEnabled(Log.TAG_MESSAGES_LOADER)) {
        Log.i(Log.TAG_MESSAGES_LOADER, "[DESTROY] chatId:%d", chatId);
      }
      tdlib.closeChat(chatId, context, true);
    }
    loader.destroy();
    resetSponsoredContext();
    messageViewer = null;
    adapter.clear(true);
    clearHeaderMessage();
    awaitingForPinnedMessages = false;
    wasScrollByUser = false;
  }

  public void checkItemAnimatorEnabled () {
    controller.getMessagesView().setMessageAnimatorEnabled(adapter.getMessageCount() > 0);
  }

  public MessagesAdapter getAdapter () {
    return adapter;
  }

  public LinearLayoutManager getLayoutManager () {
    return manager;
  }

  public boolean isTotallyEmpty () {
    return !loader.canLoadBottom() && !loader.canLoadTop() && !loader.isLoading() && (adapter.getMessageCount() == 0); // FIXME bot startMessage
  }

  private boolean hasScrolled;

  public boolean hasScrolledSinceOpen () {
    return hasScrolled;
  }

  // Search

  public void openSearch (TdApi.Chat chat, String query, TdApi.MessageSender sender, TdApi.SearchMessagesFilter filter) {
    // TGx101 (user 2026-10-22 «как работает переход по закрепам» in topics): a search inside a forum topic — the pinned
    // list among them — looks only in that topic
    loader.setChat(chat, null, controller.getMessageTopicId(), MessagesLoader.SPECIAL_MODE_SEARCH, filter);
    loader.setSearchParameters(query, sender, filter);
    adapter.setChatType(chat.type);
    if (filter != null && Td.isPinnedFilter(filter)) {
      initPinned(chat.id, 1, 1);
    }
    if (highlightMessageId != null) {
      loadFromMessage(highlightMessageId, highlightMode, true);
    } else {
      loadFromStart();
    }
    subscribeForUpdates();
  }

  public boolean inSpecialModeTgx101 () {
    return inSpecialMode();
  }

  private boolean inSpecialMode () {
    return loader.getSpecialMode() != MessagesLoader.SPECIAL_MODE_NONE;
  }

  // Event log loader

  public boolean isEventLog () {
    return loader.getSpecialMode() == MessagesLoader.SPECIAL_MODE_EVENT_LOG;
  }

  public boolean isSearchPreview () {
    return loader.getSpecialMode() == MessagesLoader.SPECIAL_MODE_SEARCH;
  }

  public void openEventLog (TdApi.Chat chat) {
    loader.setChat(chat, null, null, MessagesLoader.SPECIAL_MODE_EVENT_LOG, null);
    adapter.setChatType(chat.type);
    loadFromStart();
  }

  public void applyEventLogFilters (TdApi.ChatEventLogFilters filters, long[] userIds) {
    applyEventLogFilters(filters, eventLogQuery, userIds);
  }

  public void applyEventLogFilters (TdApi.ChatEventLogFilters filters, String query, long[] userIds) {
    if (!StringUtils.equalsOrBothEmpty(eventLogQuery, query) || !Td.equalsTo(eventLogFilters, filters) || !ArrayUtils.equalsSorted(this.eventLogUserIds, userIds)) {
      this.eventLogQuery = query;
      this.eventLogFilters = filters;
      this.eventLogUserIds = userIds;
      controller.checkEventLogSubtitle(!StringUtils.isEmpty(eventLogQuery) || userIds != null || !TD.isAll(filters));
      loadFromStart();
    }
  }

  public String getEventLogQuery () {
    return eventLogQuery;
  }

  public long[] getEventLogUserIds () {
    return eventLogUserIds;
  }

  public TdApi.ChatEventLogFilters getEventLogFilters () {
    return eventLogFilters;
  }

  // Chat messages loader

  private MessageListManager pinnedMessages;
  private final MessageListManager.MaxMessageIdListener pinnedMessageAvailabilityChangeListener = new MessageListManager.MaxMessageIdListener() {
    @Override
    public void onMaxMessageIdChanged (ListManager<TdApi.Message> list, long maxMessageId) {
      if (maxMessageId != 0) {
        long chatId = loader.getChatId();
        setPinnedMessagesAvailable(!(tdlib.settings().isMessageDismissed(chatId, maxMessageId) || tdlib.chatRestricted(chatId)));
      } else if (!list.isAvailable()) {
        setPinnedMessagesAvailable(false);
      }
    }
  };
  private final MessageListManager.ChangeListener pinnedMessageListener = new MessageListManager.ChangeListener() {
    @Override
    public void onAvailabilityChanged (ListManager<TdApi.Message> list, boolean isAvailable) {
      long chatId = loader.getChatId();
      if (!isAvailable || !(tdlib.settings().hasDismissedMessages(chatId) || tdlib.chatRestricted(chatId))) {
        // Either list became unavailable,
        // or it has no dismissed pinned messages
        setPinnedMessagesAvailable(isAvailable);
      }
    }
  };

  private boolean pinnedMessagesAvailable;

  private void setPinnedMessagesAvailable (boolean areAvailable) {
    if (this.pinnedMessagesAvailable != areAvailable) {
      this.pinnedMessagesAvailable = areAvailable;
      controller.showHidePinnedMessages(areAvailable, pinnedMessages);
    }
  }

  private void initPinned (long chatId, int initialLoadCount, int loadCount) {
    // TGx101: in a forum topic only that topic's pinned messages — the group's others led out of the topic
    TdApi.MessageTopic tgx101Topic = controller.getMessageTopicId() instanceof TdApi.MessageTopicForum ? controller.getMessageTopicId() : null;
    this.pinnedMessages = new MessageListManager(tdlib, initialLoadCount, loadCount, pinnedMessageListener, chatId, 0, tgx101Topic, null, null, new TdApi.SearchMessagesFilterPinned());
    this.pinnedMessages.addMaxMessageIdListener(pinnedMessageAvailabilityChangeListener);
    this.pinnedMessages.addChangeListener(new MessageListManager.ChangeListener() {
      @Override
      public void onInitialChunkLoaded (ListManager<TdApi.Message> list) {
        tdlib.ui().post(() -> {
          if (pinnedMessages == list && awaitingForPinnedMessages) {
            awaitingForPinnedMessages = false;
            controller.executeScheduledAnimation();
          }
        });
      }
    });
    tdlib.settings().addPinnedMessageDismissListener(this);
  }

  public void setSavedMessagesTag (@Nullable TdApi.ReactionType tag) {
    loader.setSavedMessagesTag(tag);
  }

  public void openChat (TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable TdApi.MessageTopic topicId, TdApi.SearchMessagesFilter filter, MessagesController context, boolean areScheduled, boolean needPinnedMessages) {
    if (chat.id != 0) {
      if (Log.isEnabled(Log.TAG_MESSAGES_LOADER)) {
        Log.i(Log.TAG_MESSAGES_LOADER, "[CREATE] chatId:%d", chat.id);
      }
      tdlib.openChat(chat.id, context);
      if (needPinnedMessages && !areScheduled) context.tgx101Opened(chat.id);
      // readOneShot = true;
    }
    if (chat.id != 0 && messageThread == null && !areScheduled && needPinnedMessages) {
      initPinned(chat.id, 10, 50);
    } else {
      this.pinnedMessages = null;
    }
    if (!areScheduled && tdlib.chatRestricted(chat)) {
      loader.setChat(chat, messageThread, topicId, MessagesLoader.SPECIAL_MODE_RESTRICTED, null);
      clearHeaderMessage();
      adapter.setChatType(chat.type);
      loadFromStart();
    } else {
      loader.setChat(chat, messageThread, topicId, areScheduled ? MessagesLoader.SPECIAL_MODE_SCHEDULED : MessagesLoader.SPECIAL_MODE_NONE, filter);
      clearHeaderMessage();
      adapter.setChatType(chat.type);
      if (highlightMessageId != null) {
        loadFromMessage(highlightMessageId, highlightMode, true);
      } else {
        loadFromStart();
      }
    }
    messageViewer = tdlib.ui().attachViewportToRecyclerView(loader.viewport(), controller.getMessagesView(), new TdlibUi.MessageViewCallback() {
      @Override
      public void onSponsoredMessageViewed (TdlibMessageViewer.Viewport viewport, View view, TdApi.SponsoredMessage sponsoredMessage, long flags, long viewId, boolean allowRequest) {
        MessageProvider provider = (MessageProvider) view;
        provider.getMessage().markAsViewed();
      }

      @Override
      public boolean isMessageContentVisible (TdlibMessageViewer.Viewport viewport, View view) {
        if (inSpecialMode()) {
          return true;
        }
        MessageProvider provider = (MessageProvider) view;
        if ((Config.TEST_MULTI_SPONSORED_MESSAGES || BuildConfig.DEBUG) && provider.isSponsoredMessage()) {
          return false;
        }
        ViewGroup parent = (ViewGroup) view.getParent();
        int bottomEdge = parent.getMeasuredHeight() - parent.getPaddingBottom() - getExtraScrollSpacing();
        int top = view.getTop() + provider.getMessage().getTopContentEdge();
        int visibleHeight = bottomEdge - top;
        return visibleHeight > 0 && (!provider.isSponsoredMessage() || visibleHeight >= Screen.dp(12f));
      }

      @Override
      public boolean onMessageViewed (TdlibMessageViewer.Viewport viewport, View view, TdApi.Message message, long flags, long viewId, boolean allowRequest) {
        if (inSpecialMode() || !allowRequest)
          return false;
        MessageProvider provider = (MessageProvider) view;
        TGMessage msg = provider.getMessage();
        if (msg.markAsViewed() || msg.containsUnreadReactions()) {
          long messageId = msg.getBiggestId();
          if (msg.containsUnreadMention() && messageId > lastViewedMentionMessageId) {
            lastViewedMentionMessageId = messageId;
          }
          if (msg.containsUnreadReactions() && messageId > lastViewedReactionMessageId) {
            lastViewedReactionMessageId = messageId;
          }
          return true;
        }
        return false;
      }

      @Override
      public boolean needForceRead (TdlibMessageViewer.Viewport viewport) {
        return canRead();
      }

      @Override
      public boolean allowViewRequest (TdlibMessageViewer.Viewport viewport) {
        return isFocused;
      }
    });
    subscribeForUpdates();
    this.useReactionBubblesValue = checkReactionBubbles();
    this.usedTranslateStyleMode = checkTranslateStyleMode();
    this.wasScrollByUser = false;
    this.wholeChatTranslateLanguage = chat.id != 0 && !areScheduled ? Settings.instance().getWholeChatTranslateLanguage(tdlib.id(), chat.id) : null;
  }

  public void loadPreview () {
    loadPreviewMessages();
  }

  public void resetByMessage (MessageId highlightMessageId, int highlightMode) {
    tgx101DropRestoreHold();
    clearHeaderMessage();
    this.highlightMessageId = highlightMessageId;
    this.highlightMode = highlightMode;
    loadFromMessage(highlightMessageId, highlightMode, false);
  }

  public void loadFromStart () {
    loadFromStart(new MessageId(loader.getChatId(), 0), null);
  }

  public boolean hasReturnMessage () {
    return highlightMessageId != null && returnToMessageIds != null && returnToMessageIds.length > 0;
  }

  private void revokeReturnMessages () {
    if (hasReturnMessage()) {
      returnToMessageIds = null;
      returnToStates = null;
      saveScrollPosition();
    }
  }

  // TGx101 (user 2026-12-04 11:16 recording «стрелка при нажатии переворачивается и в тот же миг возвращается»): going to
  // a quote, the way back is the message tapped — about the screen's middle, a few px to scroll either way, and the arrow
  // turned up for ~0.1 s as the glide began. The direction changes only once the way back is a quarter screen off
  private boolean tgx101ReturnAbove;

  private boolean isReturnAbove () {
    if (!hasReturnMessage())
      return tgx101ReturnAbove = false;
    long messageId = returnToMessageIds[returnToMessageIds.length - 1];
    int index = adapter.indexOfMessageContainer(messageId);
    if (index == -1) {
      TGMessage message = findTopMessage();
      return tgx101ReturnAbove = message != null && message.getSmallestId() > messageId;
    }

    TGMessage scrollMessage = adapter.getMessage(index);

    final int width = getRecyclerWidth();
    int height = getTargetHeight();

    scrollMessage.buildLayout(width);
    int fullHeight = scrollMessage.getHeight();

    /*if (fullHeight > height - offset) {
      height -= offset;
    }*/

    final Settings.MessageState state = Settings.MessageState.find(returnToStates, messageId);
    int actualOffset = state != null ? state.offsetPixels - scrollMessage.getExtraPadding() :
      height / 2 - fullHeight / 2 + scrollMessage.findTopEdge();

    int scrollBy = calculateScrollBy(index, actualOffset);
    int margin = Math.max(1, height / 4);
    if (scrollBy < -margin) {
      tgx101ReturnAbove = true;
    } else if (scrollBy > margin) {
      tgx101ReturnAbove = false;
    }
    return tgx101ReturnAbove;
  }

  public void scrollToStart (boolean force) {
    tgx101DropRestoreHold();
    if (inSpecialMode()) {
      stopScroll();
      scrollToBottom(false);
      return;
    }
    if (hasReturnMessage() && !force) {
      returnState = Settings.MessageState.find(
        returnToStates,
        returnToMessageIds[returnToMessageIds.length - 1]
      );
      highlightMessage(new MessageId(highlightMessageId.getChatId(), returnToMessageIds[returnToMessageIds.length - 1]),
        HIGHLIGHT_MODE_NORMAL,
        returnToMessageIds.length == 1 ? null : ArrayUtils.removeElement(returnToMessageIds, returnToMessageIds.length - 1),
        true
      );
      return;
    }
    if (force) {
      revokeReturnMessages();
    }

    stopScroll();
    if (loader.canLoadBottom()) {
      tgx101ResetGlide = 1; // the newest come in gliding up (not a snap to the end)
      tgx101TakeJumpShot();
      loadFromStart();
    } else if (!tgx101SmoothScrollToBottom()) {
      scrollToBottom(true);
    }
    wasScrollByUser = false;
  }

  // TGx101 (user 11.10): the arrow scrolls down smoothly instead of jumping. Near the end — one decelerating scroll;
  // far away — the list is put 1.5 screens above the end at once and scrolls the rest, like the official app.
  // The arrow hides at once and doesn't come back while this runs.
  private boolean tgx101AutoScrolling;

  /** for the diagnostics' jump catcher: a scroll of ours is under way (a glide to a message or to the end) */
  private boolean tgx101FingerScroll; // this scroll was started by a finger, not by a glide or a jump
  private boolean tgx101GlidingNew; // a new message's glide (see tgx101GlideToNewMessage) — for the catcher only

  public boolean tgx101IsAutoScrolling () {
    return tgx101AutoScrolling || tgx101GlidingNew;
  }
  private boolean tgx101UserScrolledSinceJump = true;

  private boolean tgx101SmoothScrollToBottom () {
    RecyclerView list = controller.getMessagesView();
    if (list == null || adapter.getMessageCount() == 0 || (adapter.getBottomMessage() != null && adapter.getBottomMessage().isSponsoredMessage()))
      return false;
    int first = manager.findFirstVisibleItemPosition();
    View firstView = first != -1 ? manager.findViewByPosition(first) : null;
    if (firstView == null)
      return false;
    int visibleBottom = list.getHeight() - list.getPaddingBottom();
    long distance = firstView.getBottom() - visibleBottom;
    for (int i = 0; i < first; i++) {
      TGMessage msg = adapter.getMessage(i);
      if (msg != null) distance += msg.getHeight();
    }
    if (distance <= 0) {
      // (user's log 2026-10-13 14:47 «стрелка не сработала с первого раза»): the heights said «already at the end» while
      // the list wasn't — the arrow did nothing. Now it still goes to the newest message
      org.thunderdog.challegram.Tgx101Diag.mark("arrow: counted " + distance + " px to the end (first " + first + ") — going to the newest anyway");
      if (first == 0 && firstView.getBottom() <= visibleBottom) {
        scrollToPositionWithOffsetImpl(0, 0);
        return true;
      }
    }
    tgx101AutoScrolling = true;
    tgx101ScrollingDown = false;
    checkScrollToBottomButton();
    org.thunderdog.challegram.Tgx101Diag.mark("arrow: to the newest, " + distance + " px");
    // the same way as a jump to a quote: far — stand on a real message ~1.5 screens before, then one smooth scroll that
    // stops the newest message exactly at the end (an offset outside the list wasn't kept and the scroll missed)
    scrollToPositionWithOffset(0, 0, true, false);
    return true;
  }

  public TGMessage findTopMessage () {
    int i = manager.findLastVisibleItemPosition();
    if (i != -1) {
      return adapter.getMessage(i);
    }
    return null;
  }

  public TGMessage findBottomMessage () {
    int i = manager.findFirstCompletelyVisibleItemPosition();
    if (i == -1) {
      i = manager.findFirstVisibleItemPosition();
    }
    if (i != -1) {
      return adapter.getMessage(i);
    }
    return null;
  }

  public int indexOfFirstUnreadMessage () {
    if (adapter.getMessageCount() > 0) {
      for (int i = 0; i < adapter.getMessageCount(); i++) {
        TGMessage message = adapter.getMessage(i);
        if (message.hasUnreadBadge()) {
          return i;
        }
      }
    }
    return -1;
  }

  public void resetScroll () {
    scrollToPositionWithOffsetImpl(0, 0);
    stopScroll();
  }

  public long calculateScrollingDistance () {
    int firstVisibleItemPosition = manager.findFirstVisibleItemPosition();
    long totalScrollBottom = 0;
    View view = manager.findViewByPosition(firstVisibleItemPosition);
    if (view != null) {
      totalScrollBottom = view.getBottom() - manager.getHeight();
    }

    int i = 0;
    while (i < firstVisibleItemPosition) {
      TGMessage msg = adapter.getMessage(i);
      if (msg != null) {
        int messageHeight = msg.getHeight();
        totalScrollBottom += messageHeight;
      }
      i++;
    }
    return totalScrollBottom;
  }

  private void scrollToBottom (boolean smooth) {
    stopScroll();
    if (!Config.SMOOTH_SCROLL_TO_BOTTOM_ENABLED || !smooth) {
      if (adapter.getBottomMessage() != null && adapter.getBottomMessage().isSponsoredMessage()) {
        controller.setScrollToBottomVisible(false, false, false);
        if (controller.canWriteMessages()) {
          scrollToPositionImpl(1);
        } else {
          scrollToPositionWithOffsetImpl(1, getExtraScrollSpacing());
        }
      } else {
        scrollToPositionWithOffsetImpl(0, 0);
      }
    } else {
      boolean needScrollBy = false;
      if (adapter.getMessage(0) != null) {
        TGMessage msg = adapter.getMessage(0);
        msg.buildLayout(getRecyclerWidth());
        needScrollBy = msg.getHeight() > getRecyclerHeight(); // FIXME this is needed, because smoothScrollToPosition does not take to the bottom of the last message.
      }
      if (needScrollBy) {
        // scrollToPositionWithOffset(0, 0, true);
        scrollToPositionWithOffsetImpl(0, 0);
      } else {
        controller.getMessagesView().smoothScrollToPosition(0);
      }
    }
  }

  public MessagesController controller () {
    return controller;
  }

  private boolean isDemoGroupChat;
  private LongSparseArray<TdApi.User> demoParticipants;

  public void setDemoParticipants (LongSparseArray<TdApi.User> participants, boolean isGroupChat) {
    this.demoParticipants = participants;
    this.isDemoGroupChat = isGroupChat;
  }

  public TdApi.User demoParticipant (long userId) {
    return demoParticipants != null ? demoParticipants.get(userId) : null;
  }

  public boolean isDemoGroupChat () {
    return isDemoGroupChat;
  }

  public boolean useBubbles () {
    TdlibSettingsManager settings = controller().tdlib().settings();
    // TGx101: channels in the plain mode are a feed of cards — drawn as full-width bubbles (see tgx101FeedCards)
    return (loader.isChannel() ? (!settings.forcePlainModeInChannels() || Settings.instance().tgx101ChannelPlainStyle() != Settings.TGX101_CHANNEL_CLASSIC) : settings.useBubbles()) || controller.inWallpaperMode();
  }

  /** TGx101: «Journal» look of a channel without bubbles (a card per post across the screen, no name, centred text) */
  public boolean tgx101Journal () {
    return tgx101FeedCards() && Settings.instance().tgx101ChannelPlainStyle() == Settings.TGX101_CHANNEL_JOURNAL;
  }

  /** TGx101 (user 2026-10-08, mockup «Лента-каналов» variant Б): «Bubbles in channels» off — each post is a card across
   *  the whole width: the channel's name on top, media inside with its own corners, the text, reactions, views and time */
  public boolean tgx101FeedCards () {
    return loader.isChannel() && controller().tdlib().settings().forcePlainModeInChannels() && !controller.inWallpaperMode() && Settings.instance().tgx101ChannelPlainStyle() != Settings.TGX101_CHANNEL_CLASSIC;
  }

  private boolean useReactionBubblesValue;
  private boolean checkReactionBubbles () {
    // TGx101: private chats follow «Big reactions in chats» like groups (they always had small ones in the footer)

    if (loader.isChannel() && Settings.instance().getBigReactionsInChannels()) {
      return true;
    }

    if (!loader.isChannel() && Settings.instance().getBigReactionsInChats()) {
      return true;
    }

    return false;
  }

  public boolean useReactionBubbles () {
    return useReactionBubblesValue;
  }

  private int usedTranslateStyleMode;
  private int checkTranslateStyleMode () {
    return Settings.instance().getChatTranslateMode();
  }

  public int getUsedTranslateStyleMode () {
    // TGx101: translated chats always show translations inside the messages
    if (wholeChatTranslateLanguage != null && usedTranslateStyleMode != Settings.TRANSLATE_MODE_NONE) {
      return Settings.TRANSLATE_MODE_INLINE;
    }
    return usedTranslateStyleMode;
  }

  // TGx101: translate the whole chat. Each message translates itself when it appears on screen
  private @Nullable String wholeChatTranslateLanguage;

  public @Nullable String getWholeChatTranslateLanguage () {
    return usedTranslateStyleMode != Settings.TRANSLATE_MODE_NONE ? wholeChatTranslateLanguage : null;
  }

  public void setWholeChatTranslateLanguage (@Nullable String language) {
    long chatId = loader.getChatId();
    if (chatId == 0) return;
    this.wholeChatTranslateLanguage = language;
    Settings.instance().setWholeChatTranslateLanguage(tdlib.id(), chatId, language);
    ArrayList<TGMessage> items = adapter.getItems();
    if (items != null) {
      for (TGMessage item : items) {
        item.applyWholeChatTranslation();
      }
    }
  }

  @Nullable
  @Override
  public TGPlayerController.PlayList buildPlayList (TdApi.Message fromMessage) {
    if (loader.getChatId() != fromMessage.chatId) {
      return null;
    }

    int position = adapter.indexOfMessageContainer(fromMessage.id);
    if (position == -1) {
      return null;
    }
    TGMessage mainContainer = adapter.getMessage(position);

    @TdApi.MessageContent.Constructors final int contentType = fromMessage.content.getConstructor();
    ArrayList<TdApi.Message> out = new ArrayList<>();

    final int count = adapter.getMessageCount();

    RunnableData<TdApi.Message> messageCallback = message -> {
      if (org.thunderdog.challegram.data.Tgx101RichMessage.isRichMessage(message)) { // the songs inside of the post
        if (!tdlib.messageSending(message)) out.addAll(org.thunderdog.challegram.data.Tgx101RichMessage.filesOf(message, contentType));
      } else if (filterMedia(message, contentType)) {
        out.add(message);
      }
    };

    // Grab all previous songs
    for (int i = count - 1; i > position; i--) {
      TGMessage container = adapter.getMessage(i);
      if (container != null) {
        container.iterate(messageCallback, false);
      }
    }

    // Grab current songs
    AtomicInteger originIndex = new AtomicInteger(-1);
    mainContainer.iterate(message -> {
      int start = out.size();
      messageCallback.runWithData(message);
      if (message.id == fromMessage.id) {
        if (org.thunderdog.challegram.data.Tgx101RichMessage.isRichMessage(message)) {
          for (int i = start; i < out.size(); i++) {
            if (TGPlayerController.compareTracks(out.get(i), fromMessage)) originIndex.set(i);
          }
        } else {
          originIndex.set(start);
        }
      }
    }, false);
    if (originIndex.get() == -1) {
      if (org.thunderdog.challegram.data.Tgx101RichMessage.isRichMessage(mainContainer.getMessage())) return null; // edited meanwhile: plays alone
      throw new IllegalStateException();
    }

    // Grab all next songs

    for (int i = position - 1; i >= 0; i--) {
      TGMessage container = adapter.getMessage(i);
      if (container != null) {
        container.iterate(messageCallback, false);
      }
    }

    if (out.size() == 1) {
      return null;
    }

    return new TGPlayerController.PlayList(out, originIndex.get());
  }

  @Override
  public boolean wouldReusePlayList (TdApi.Message fromMessage, boolean isReverse, boolean hasAltered, List<TdApi.Message> trackList, long playListChatId) {
    return playListChatId != 0 && playListChatId == fromMessage.chatId && !isReverse;
  }

  private boolean filterMedia (TdApi.Message message, int contentType) {
    return !TD.isSelfDestructTypeImmediately(message) && !tdlib.messageSending(message) && contentType == message.content.getConstructor();
  }

  @Override
  public void onResult (final TdApi.Object object) {
    if (object.getConstructor() != TdApi.Ok.CONSTRUCTOR) {
      tdlib.ui().post(() -> {
        if (UI.getCurrentStackItem() == controller) {
          UI.showToast("open/close chat failed " + object.toString(), Toast.LENGTH_LONG);
        }
      });
    }
  }

  // Private Loaders

  private void loadFromStart (MessageId fromId, TGMessage startMessage) {
    tgx101DropRestoreHold();
    adapter.reset(startMessage);
    scrollToPositionWithOffsetImpl(0, 0);
    loader.loadFromStart(fromId);
    viewMessages(false);
  }

  private void loadFromMessage (MessageId messageId, int highlightMode, boolean force) {
    tgx101DropRestoreHold();
    if (force) {
      adapter.reset(null);
    }
    loader.loadFromMessage(messageId, highlightMode, force);
    viewMessages(false);
  }

  private void loadPreviewMessages () {
    loader.loadPreviewMessages();
  }

  // Displays

  public void onNetworkRequestSent () {
    onChatAwaitFinish();
  }

  public void ensureContentHeight () {
    final int count = adapter.getMessageCount();
    if (count > 0 && (loader.canLoadTop() || loader.canLoadBottom())) {
      long messagesHeight = 0;
      for (int i = 0; i < count; i++) {
        messagesHeight += adapter.getMessage(i).getHeight();
      }
      if (messagesHeight < getRecyclerHeight()) {
        loader.loadMoreInAnyDirection();
      }
    }
  }

  private List<TdApi.Message> sentMessages;

  public void setSentMessages (List<TdApi.Message> sentMessages) {
    this.sentMessages = sentMessages;
  }

  @UiThread
  public void addSentMessages (List<TGMessage> messages) {
    if (messages != null) {
      for (TGMessage msg : messages) {
        if (msg != null)
          updateNewMessage(msg);
      }
    }
  }

  @WorkerThread
  private int indexOfSentMessage (long chatId, long messageId) {
    if (sentMessages != null && !sentMessages.isEmpty()) {
      int i = 0;
      for (TdApi.Message message : sentMessages) {
        if (message.chatId == chatId && message.id == messageId)
          return i;
        i++;
      }
    }
    return -1;
  }

  private boolean awaitingForPinnedMessages;

  private void onChatAwaitFinish () {
    // FIXME once TDLib will have onlyLocal flag in SearchChatMessages query
    boolean pinnedReceived = true; // pinnedMessages == null || pinnedMessages.hasReceivedInitialChunk();
    if (pinnedReceived) {
      controller.executeScheduledAnimation();
    } else {
      awaitingForPinnedMessages = true;
    }
  }

  public void updateAlbum (List<TdApi.Message> prevItems, Tdlib.Album album) {
    TdApi.Message prevNewestMessage = prevItems.get(0);
    if (loader.getChatId() != prevNewestMessage.chatId) {
      return;
    }
    TdApi.Message prevOldestMessage = prevItems.get(prevItems.size() - 1);
    int containerIndex = adapter.indexOfMessageContainer(prevNewestMessage.id);
    if (containerIndex != -1) {
      TGMessage targetAlbum = adapter.getMessage(containerIndex);
      int newerCount = 0;
      int olderCount = 0;
      for (TdApi.Message message : album.messages) {
        if (message.id > prevNewestMessage.id) {
          newerCount++;
        } else if (message.id < prevOldestMessage.id) {
          olderCount++;
        }
      }
      for (int i = newerCount - 1; i >= 0; i--) {
        targetAlbum.combineWith(album.messages.get(i), true);
      }
      for (int i = album.messages.size() - olderCount; i < album.messages.size(); i++) {
        targetAlbum.combineWith(album.messages.get(i), false);
      }
      targetAlbum.invalidateContent(targetAlbum);
    }
  }

  public void displayMessages (ArrayList<TGMessage> items, int mode, int scrollPosition, TGMessage scrollMessage, MessageId scrollMessageId, int highlightMode, boolean willRepeat, boolean canLoadTop) {
    int size = items.size();
    if (size == 0 && mode != MessagesLoader.MODE_INITIAL && mode != MessagesLoader.MODE_REPEAT_INITIAL) {
      if (!willRepeat) {
        onChatAwaitFinish();
      }
      return;
    }
    LongSparseArray<TdApi.ChatAdministrator> chatAdmins = this.chatAdmins;
    if (chatAdmins != null) {
      long adminUserId = 0;
      TdApi.ChatAdministrator administrator = null;
      for (TGMessage message : items) {
        if (message.getAdministrator() != null)
          continue;
        long userId = message.getSender().getUserId();
        if (adminUserId != userId) {
          adminUserId = userId;
          administrator = chatAdmins.get(adminUserId);
        }
        message.setAdministratorSign(administrator);
      }
    }
    switch (mode) {
      case MessagesLoader.MODE_INITIAL:
      case MessagesLoader.MODE_REPEAT_INITIAL: {
        restoreChanges(items);
        if (mode == MessagesLoader.MODE_REPEAT_INITIAL) {
          adapter.resetMessages(items);
        } else {
          insertExtraSponsoredMessages(items, true);
          adapter.addMessages(items, true);
        }
        checkTopEndReached(items, willRepeat, canLoadTop);
        if (scrollMessage == null) {
          if (scrollMessageId != null && scrollMessageId.isHistoryStart() && !items.isEmpty()) {
            scrollToHistoryStart();
          } else if (scrollMessageId != null && isHeaderMessage(scrollMessageId) && !adapter.isEmpty()) {
            scrollToMessage(adapter.getItemCount() - 1, adapter.getTopMessage(), highlightMode == HIGHLIGHT_MODE_NONE ? HIGHLIGHT_MODE_START : highlightMode, false, false);
          } else if (scrollPosition == 0) {
            scrollToPositionWithOffsetImpl(0, 0);
          } else {
            manager.scrollToPosition(scrollPosition);
          }
        } else {
          scrollToMessage(scrollPosition, scrollMessage, highlightMode == HIGHLIGHT_MODE_NONE ? HIGHLIGHT_MODE_START : highlightMode, false, false);
        }
        org.thunderdog.challegram.Tgx101Diag.mark("jump: reloaded (mode " + mode + ", glide " + tgx101ResetGlide + ", repeat " + willRepeat + ")");
        if (tgx101ResetGlide != 0) {
          tgx101GlideIn(tgx101ResetGlide); // once: a repeat right after keeps the list where the glide takes it
          tgx101ResetGlide = 0;
        }
        if (!willRepeat) {
          onChatAwaitFinish();
        }
        viewMessages(false);
        break;
      }
      case MessagesLoader.MODE_MORE_TOP: {
        insertExtraSponsoredMessages(items, true);
        adapter.addMessages(items, true);
        onChatAwaitFinish();
        break;
      }
      case MessagesLoader.MODE_MORE_BOTTOM: {
        int firstIndex = manager.findFirstVisibleItemPosition();
        View view = manager.findViewByPosition(firstIndex);
        int currentOffset = view == null ? 0 : calculateOffsetInPixels(view, 0);
        insertExtraSponsoredMessages(items, false);
        adapter.addMessages(items, false);
        manager.scrollToPositionWithOffset(firstIndex + items.size(), currentOffset);
        break;
      }
    }
  }

  // Bot info

  private TGMessage headerMessage;
  private boolean insertMessageOnLoad;

  private boolean shouldInsertHeaderMessage () {
    TGMessage topMessage = adapter.getTopMessage();
    if (loader.getMessageThread() != null) {
      return topMessage == null || !topMessage.isThreadHeader();
    }
    if (headerMessage != null) {
      return topMessage == null || topMessage != headerMessage;
    }
    return false;
  }

  private boolean isHeaderMessage (MessageId messageId) {
    TGMessage topMessage = adapter.getTopMessage();
    return isHeaderMessage(topMessage) &&
      topMessage.getChatId() == messageId.getChatId() &&
      topMessage.isDescendantOrSelf(messageId.getMessageId());
  }

  private boolean isHeaderMessage (@Nullable TGMessage message) {
    return message != null && (headerMessage == message || message.isThreadHeader());
  }

  public void clearHeaderMessage () {
    if (this.headerMessage != null) {
      this.headerMessage.onDestroy();
    }
    this.headerMessage = null;
    this.insertMessageOnLoad = false;
  }

  public void setHeaderMessage (TGMessage headerMessage) {
    this.headerMessage = headerMessage;
    if (insertMessageOnLoad && shouldInsertHeaderMessage()) {
      if (headerMessage instanceof TGMessageBotInfo) {
        ((TGMessageBotInfo) headerMessage).setBoundAdapter(adapter);
      }
      adapter.addMessage(this.headerMessage, true, false);
      checkBotStart();
    }
  }

  public void onTopEndLoaded () {
    insertHeaderMessageIfNeeded();
    checkBotStart();
    onChatAwaitFinish();
    ensureContentHeight();
    saveScrollPosition();
    checkMessageThreadReplyCounter();
  }

  public void onBottomEndLoaded () {
    onChatAwaitFinish();
    onCanLoadMoreBottomChanged();
    checkMessageThreadReplyCounter();
    checkMessageThreadUnreadCounter();
    if (isFocused) {
      checkSponsoredMessages();
    }
  }

  public void onBottomEndChecked () {
  }

  private void checkTopEndReached (List<TGMessage> items, boolean willRepeat, boolean canLoadTop) {
    if (shouldInsertHeaderMessage()) {
      boolean topEndReached;
      if (!canLoadTop) {
        topEndReached = true;
      } else if (!items.isEmpty()) {
        final int accountId = tdlib.id();
        Settings.SavedMessageId messageId = Settings.instance().getScrollMessageId(accountId, loader.getChatId(), loader.getMessageTopicId());
        if (messageId != null && messageId.topEndMessageId != 0) {
          TGMessage topMessage = items.get(items.size() - 1);
          topEndReached = topMessage.isDescendantOrSelf(messageId.topEndMessageId);
        } else {
          topEndReached = false;
        }
      } else {
        topEndReached = !willRepeat;
      }
      if (topEndReached) {
        insertHeaderMessageIfNeeded();
      }
    }
  }

  private void insertHeaderMessageIfNeeded () {
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread != null && shouldInsertHeaderMessage()) {
      TGMessage threadHeaderMessage = messageThread.buildHeaderMessage(this);
      if (threadHeaderMessage != null) {
        adapter.addMessage(threadHeaderMessage, true, false);
      }
    } else if (headerMessage != null && shouldInsertHeaderMessage()) {
      if (headerMessage instanceof TGMessageBotInfo) {
        ((TGMessageBotInfo) headerMessage).setBoundAdapter(adapter);
      }
      adapter.addMessage(headerMessage, true, false);
    } else {
      insertMessageOnLoad = true;
    }
  }

  public boolean maintainScrollPositionAndOffset (FutureBool modifier) {
    int firstIndex = manager.findFirstVisibleItemPosition();
    if (firstIndex == RecyclerView.NO_POSITION) {
      return modifier.getBoolValue();
    }
    View view = manager.findViewByPosition(firstIndex);
    TGMessage message = adapter.getMessage(firstIndex);
    int currentOffset = view == null ? 0 : calculateOffsetInPixels(view, message != null ? message.getExtraPadding() : 0);
    if (modifier.getBoolValue()) {
      int newIndex = message != null ? adapter.indexOfMessageContainer(message.getId()) : firstIndex;
      if (newIndex == -1) {
        newIndex = firstIndex;
      }
      final int extraPadding = message != null ? message.getExtraPadding() : 0;
      manager.scrollToPositionWithOffset(newIndex, currentOffset - extraPadding);
      return true;
    }
    return false;
  }

  private void scrollToPositionWithOffsetImpl (int position, int offset) {
    // Moving messages go with the list; scrolls that keep what's shown in place, as switches of
    // blocks place their messages, call the manager itself
    messageResize.onListScrolled();
    manager.scrollToPositionWithOffset(position, offset);
  }

  private void scrollToPositionImpl (int position) {
    messageResize.onListScrolled();
    manager.scrollToPosition(position);
  }

  private CancellationSignal sponsoredContext;
  private TdApi.SponsoredMessages sponsoredMessages;

  private void resetSponsoredContext () {
    sponsoredContext = null;
    sponsoredMessages = null;
  }

  private int calculateInsertedSponsoredMessagesCount () {
    if (sponsoredMessages != null && sponsoredMessages.messages.length > 0) {
      return adapter.countMessages(TGMessage::isSponsoredMessage);
    }
    return 0;
  }

  private void insertExtraSponsoredMessages (List<TGMessage> addedItems, boolean fromTop) {
    if (sponsoredMessages == null || sponsoredMessages.messages.length == 0 || sponsoredMessages.messagesBetween == 0) {
      return;
    }

    int keepExtraSponsoredMessagesCount = 0;
    if (!isLastMessageSponsored()) {
      // Keep one sponsored message for bottom.
      keepExtraSponsoredMessagesCount = 1;
    }

    int insertedSponsoredMessagesCount = calculateInsertedSponsoredMessagesCount();
    if (insertedSponsoredMessagesCount >= sponsoredMessages.messages.length - keepExtraSponsoredMessagesCount) {
      return;
    }

    int insertIndex;
    if (fromTop) {
      int indexOfClosestSponsoredMessage = adapter.indexOfMessageReverse(TGMessage::isSponsoredMessage);
      insertIndex = indexOfClosestSponsoredMessage != -1 ? sponsoredMessages.messagesBetween - (adapter.getItemCount() - indexOfClosestSponsoredMessage) : 0;
      if (insertIndex >= addedItems.size()) {
        return;
      }
      if (insertIndex < 0) {
        insertIndex = 0;
      }
    } else {
      int indexOfClosestSponsoredMessage = adapter.indexOfMessage(TGMessage::isSponsoredMessage);
      insertIndex = indexOfClosestSponsoredMessage != -1 ? addedItems.size() - sponsoredMessages.messagesBetween + indexOfClosestSponsoredMessage : addedItems.size();
      if (insertIndex <= 0) {
        return;
      }
      if (insertIndex > addedItems.size()) {
        insertIndex = addedItems.size();
      }
    }

    do {
      TGMessage topMessage = insertIndex < addedItems.size() ? addedItems.get(insertIndex) : null;
      if (topMessage != null) {
        topMessage.setNeedExtraPadding(false);
        topMessage.rebuildLayout();
      }

      boolean isBottom = insertIndex == 0;
      boolean isBelowAllMessages = isBottom && !loader.canLoadBottom() && (!fromTop || adapter.getMessageCount() == 0);
      TGMessage sponsoredMessage = TGMessage.valueOf(this, loader.getChatId(), sponsoredMessages.messages[insertedSponsoredMessagesCount], isBelowAllMessages);
      sponsoredMessage.mergeWith(topMessage, isBottom);
      sponsoredMessage.prepareLayout();
      addedItems.add(insertIndex, sponsoredMessage);
      insertedSponsoredMessagesCount++;

      TGMessage bottomMessage = insertIndex > 0 ? addedItems.get(insertIndex - 1) : null;
      if (bottomMessage != null) {
        bottomMessage.mergeWith(sponsoredMessage, true);
        bottomMessage.rebuildLayout();
      }

      if (fromTop) {
        insertIndex = insertIndex + sponsoredMessages.messagesBetween + 1;
        if (insertIndex >= addedItems.size()) {
          break;
        }
      } else {
        insertIndex = insertIndex - sponsoredMessages.messagesBetween;
        if (insertIndex <= 0) {
          break;
        }
      }
    } while (insertedSponsoredMessagesCount + keepExtraSponsoredMessagesCount < sponsoredMessages.messages.length);
  }

  private void insertFirstSponsoredMessage () {
    UI.post(this::insertFirstSponsoredMessageImpl, 350L);
  }

  private void insertFirstSponsoredMessageImpl () {
    if (sponsoredMessages == null || sponsoredMessages.messages.length == 0 || loader.canLoadBottom()) {
      return;
    }

    TGMessage bottomMessage = adapter.getBottomMessage();
    if (bottomMessage == null) {
      CancellationSignal sponsoredContext = this.sponsoredContext;
      UI.post(() -> {
        if (this.sponsoredContext == sponsoredContext) {
          insertFirstSponsoredMessage();
        }
      }, 1000L);
      return;
    }

    if (bottomMessage.isSponsoredMessage()) {
      return;
    }

    int insertedSponsoredMessagesCount = calculateInsertedSponsoredMessagesCount();
    if (insertedSponsoredMessagesCount >= sponsoredMessages.messages.length) return;

    final TdApi.SponsoredMessage sponsoredMessage = sponsoredMessages.messages[insertedSponsoredMessagesCount];
    adapter.addMessage(TGMessage.valueOf(this, loader.getChatId(), sponsoredMessage, true), false, false);
  }

  private void checkSponsoredMessages () {
    if (sponsoredContext != null) {
      insertFirstSponsoredMessage();
      return;
    }
    CancellationSignal sponsoredContext = new CancellationSignal();
    sponsoredContext.setOnCancelListener(() -> {
      if (sponsoredContext == this.sponsoredContext) {
        resetSponsoredContext();
      }
    });
    this.sponsoredContext = sponsoredContext;

    RunnableData<TdApi.SponsoredMessages> act = sponsoredMessages -> controller.runOnUiThreadOptional(() -> {
      if (sponsoredContext == this.sponsoredContext) {
        if (Config.TEST_MULTI_SPONSORED_MESSAGES && sponsoredMessages != null && sponsoredMessages.messages.length > 0) {
          TdApi.SponsoredMessage[] newMessages = new TdApi.SponsoredMessage[100];
          for (int i = 0; i < newMessages.length; i++) {
            newMessages[i] = sponsoredMessages.messages[i % sponsoredMessages.messages.length];
          }
          sponsoredMessages.messagesBetween = 2;
          sponsoredMessages.messages = newMessages;
        }
        this.sponsoredMessages = sponsoredMessages;
        insertFirstSponsoredMessage();
      }
    });

    loader.requestSponsoredMessages(loader.getChatId(), sponsoredMessages -> {
      if (sponsoredMessages != null && sponsoredMessages.messages.length > 0) {
        filterSponsoredMessages(sponsoredMessages, act);
      } else {
        act.runWithData(sponsoredMessages);
      }
    });
  }

  @SuppressWarnings("SwitchIntDef")
  private static boolean isSupported (@NonNull TdApi.InternalLinkType internalLinkType) {
    // Matches TdlibUi.openInternalLinkType
    switch (internalLinkType.getConstructor()) {
      case TdApi.InternalLinkTypeStory.CONSTRUCTOR:
      case TdApi.InternalLinkTypeLiveStory.CONSTRUCTOR:
      case TdApi.InternalLinkTypeStoryAlbum.CONSTRUCTOR:

      case TdApi.InternalLinkTypeAttachmentMenuBot.CONSTRUCTOR:
      case TdApi.InternalLinkTypeWebApp.CONSTRUCTOR:
      case TdApi.InternalLinkTypeMainWebApp.CONSTRUCTOR:

      case TdApi.InternalLinkTypeInvoice.CONSTRUCTOR:

      case TdApi.InternalLinkTypeRestorePurchases.CONSTRUCTOR:
      case TdApi.InternalLinkTypeChatBoost.CONSTRUCTOR:
      case TdApi.InternalLinkTypeGiftCollection.CONSTRUCTOR:
      case TdApi.InternalLinkTypeGiftAuction.CONSTRUCTOR:
      case TdApi.InternalLinkTypeChatAffiliateProgram.CONSTRUCTOR:
      case TdApi.InternalLinkTypeUpgradedGift.CONSTRUCTOR:

      case TdApi.InternalLinkTypePassportDataRequest.CONSTRUCTOR:

      case TdApi.InternalLinkTypeCallsPage.CONSTRUCTOR:
      case TdApi.InternalLinkTypeChatSelection.CONSTRUCTOR:
      case TdApi.InternalLinkTypeContactsPage.CONSTRUCTOR:
      case TdApi.InternalLinkTypeMyProfilePage.CONSTRUCTOR:
      case TdApi.InternalLinkTypeNewChannelChat.CONSTRUCTOR:
      case TdApi.InternalLinkTypeNewGroupChat.CONSTRUCTOR:
      case TdApi.InternalLinkTypeNewPrivateChat.CONSTRUCTOR:
      case TdApi.InternalLinkTypeNewStory.CONSTRUCTOR:
      case TdApi.InternalLinkTypeOauth.CONSTRUCTOR:
      case TdApi.InternalLinkTypePremiumFeaturesPage.CONSTRUCTOR:
      case TdApi.InternalLinkTypePremiumGiftPurchase.CONSTRUCTOR:
      case TdApi.InternalLinkTypeRequestManagedBot.CONSTRUCTOR:
      case TdApi.InternalLinkTypeBotInvite.CONSTRUCTOR:
      case TdApi.InternalLinkTypeSavedMessages.CONSTRUCTOR:
      case TdApi.InternalLinkTypeSearch.CONSTRUCTOR:
      case TdApi.InternalLinkTypeStarPurchase.CONSTRUCTOR:
      case TdApi.InternalLinkTypeTextCompositionStyle.CONSTRUCTOR:
      case TdApi.InternalLinkTypeTonConnect.CONSTRUCTOR:
      case TdApi.InternalLinkTypeTonWalletTransfer.CONSTRUCTOR:
        return false;

      case TdApi.InternalLinkTypeSettings.CONSTRUCTOR: {
        TdApi.InternalLinkTypeSettings settings = (TdApi.InternalLinkTypeSettings) internalLinkType;
        if (settings.section != null) {
          switch (settings.section.getConstructor()) {
            case TdApi.SettingsSectionAppearance.CONSTRUCTOR: {
              TdApi.SettingsSectionAppearance appearance = (TdApi.SettingsSectionAppearance) settings.section;
              switch (appearance.subsection) {
                case "your-color/profile":
                case "your-color/profile/add-icons":
                case "your-color/profile/use-gift":
                case "your-color/profile/reset":
                case "your-color/name":
                case "your-color/name/add-icons":
                case "your-color/name/use-gift":
                case "app-icon":
                case "tap-for-next-media":
                  return false;
              }
              break;
            }
            case TdApi.SettingsSectionPrivacyAndSecurity.CONSTRUCTOR: {
              TdApi.SettingsSectionPrivacyAndSecurity privacyAndSecurity = (TdApi.SettingsSectionPrivacyAndSecurity) settings.section;
              switch (privacyAndSecurity.subsection) {
                case "calls/ios-integration":
                  return false;
              }
              break;
            }
            case TdApi.SettingsSectionQrCode.CONSTRUCTOR:
            case TdApi.SettingsSectionSearch.CONSTRUCTOR:
            case TdApi.SettingsSectionMyStars.CONSTRUCTOR:
            case TdApi.SettingsSectionMyGrams.CONSTRUCTOR:
            case TdApi.SettingsSectionPowerSaving.CONSTRUCTOR:
            case TdApi.SettingsSectionPremium.CONSTRUCTOR:
            case TdApi.SettingsSectionSendGift.CONSTRUCTOR:
            case TdApi.SettingsSectionBusiness.CONSTRUCTOR:
            case TdApi.SettingsSectionInAppBrowser.CONSTRUCTOR:
            case TdApi.SettingsSectionFeatures.CONSTRUCTOR: {
              return false;
            }
            default: {
              Td.assertSettingsSection_c6f544dd();
              break;
            }
          }
        }
        break;
      }

      default:
        Td.assertInternalLinkType_166bd314();
        break;
    }
    return true;
  }

  private void filterSponsoredMessages (TdApi.SponsoredMessages sponsoredMessages, RunnableData<TdApi.SponsoredMessages> after) {
    Map<String, TdApi.InternalLinkType> internalLinkTypeMap = new HashMap<>();
    Runnable act = () -> {
      List<TdApi.SponsoredMessage> sponsoredMessagesList = new ArrayList<>();
      for (TdApi.SponsoredMessage sponsoredMessage : sponsoredMessages.messages) {
        TdApi.InternalLinkType internalLinkType = internalLinkTypeMap.get(sponsoredMessage.sponsor.url);
        if (internalLinkType == null || isSupported(internalLinkType)) {
          sponsoredMessagesList.add(sponsoredMessage);
        }
      }
      if (sponsoredMessagesList.size() < sponsoredMessages.messages.length) {
        sponsoredMessages.messages = sponsoredMessagesList.toArray(new TdApi.SponsoredMessage[0]);
      }
      after.runWithData(sponsoredMessages);
    };
    AtomicInteger remaining = new AtomicInteger(sponsoredMessages.messages.length);
    for (TdApi.SponsoredMessage sponsoredMessage : sponsoredMessages.messages) {
      tdlib.send(new TdApi.GetInternalLinkType(sponsoredMessage.sponsor.url), (internalLinkType, error) -> {
        if (internalLinkType != null) {
          internalLinkTypeMap.put(sponsoredMessage.sponsor.url, internalLinkType);
        }
        if (remaining.decrementAndGet() == 0) {
          act.run();
        }
      });
    }
  }

  private int getActiveMessageCount () {
    int messageCount = adapter.getMessageCount();
    if (messageCount > 0 && isHeaderMessage(adapter.getTopMessage())) {
      messageCount--;
    }
    TGMessage bottomMessage = adapter.getBottomMessage();
    if (messageCount > 0 && bottomMessage != null && bottomMessage.isSponsoredMessage()) {
      messageCount--;
    }
    return messageCount;
  }

  public void checkBotStart () {
    if (getActiveMessageCount() == 0 && !loader.canLoadTop() && !loader.canLoadBottom() && !loader.isLoading()) {
      controller.showActionBotButton();
    }
  }

  public boolean isWasScrollByUser () {
    return wasScrollByUser;
  }

  // Utils

  public void clear () {
    adapter.clear(false);
    onTopEndLoaded();
  }

  public void invalidateViewAt (int index) {
    if (manager == null) {
      return;
    }
    View view = manager.findViewByPosition(index);
    if (view != null) {
      if (view instanceof MessageViewGroup) {
        Views.invalidateChildren((MessageViewGroup) view);
      } else {
        view.invalidate();
      }
    } else {
      adapter.notifyItemChanged(index);
    }
  }

  // TGx101 (user 2026-10-11): the list is reversed, so a voice message growing with its transcription grows upwards —
  // its start went under the header and the text was read from the end. Brings the message's top back under the header
  public void tgx101ShowMessageTop (long chatId, long messageId, int topEdge) {
    RecyclerView list = controller.getMessagesView();
    View view = findMessageView(chatId, messageId);
    int topOffset = controller.getTopOffset();
    if (view == null || list == null || list.getScrollState() != RecyclerView.SCROLL_STATE_IDLE || view.getBottom() <= topOffset) {
      return; // scrolled away, or the user is scrolling
    }
    int visibleTop = topOffset + Screen.dp(8f);
    int top = view.getTop() + topEdge;
    if (top < visibleTop) {
      org.thunderdog.challegram.Tgx101Diag.mark("transcription: message top shown, scroll " + (top - visibleTop) + " px");
      list.smoothScrollBy(0, top - visibleTop);
    }
  }

  public View findMessageView (long chatId, long messageId) {
    if (loader.getChatId() == chatId) {
      int i = adapter.indexOfMessageContainer(messageId);
      if (i != -1) {
        return manager.findViewByPosition(i);
      }
    }
    return null;
  }

  // View utils

  private View findTopView () {
    int count = adapter.getMessageCount();
    return count == 0 ? manager.findViewByPosition(0) : manager.findViewByPosition(count - 1);
  }

  private View findBottomView () {
    return manager.findViewByPosition(0);
  }

  public void rebuildFirstItem (boolean byLayout, boolean changed) {
    if (adapter.getMessageCount() == 0) {
      return;
    }

    final TGMessage rawMsg = adapter.getTopMessage();
    if (rawMsg == null || !(rawMsg instanceof TGMessageBotInfo)) {
      return;
    }

    final TGMessageBotInfo msg = (TGMessageBotInfo) rawMsg;

    final View view = findTopView();
    if (view == null) {
      adapter.notifyItemChanged(adapter.getMessageCount() - 1);
      return;
    }

    final int oldHeight = msg.getCachedHeight();
    view.post(() -> {
      if (oldHeight != msg.getHeight()) {
        adapter.notifyItemChanged(adapter.getMessageCount() - 1);
      }
    });
  }

  public void rebuildLastItem () {
    if (adapter.getMessageCount() == 0) {
      return;
    }
    final TGMessage rawMsg = adapter.getBottomMessage();
    if (rawMsg != null) {
      rawMsg.rebuildLayout();
      adapter.notifyItemChanged(0);
    }
  }

  public void rebuildLayouts () {
    ArrayList<TGMessage> items = adapter.getItems();
    if (items != null) {
      for (TGMessage m : items) {
        int height = m.getHeight();
        m.rebuildLayout();
        if (height != m.getHeight() && !useBubbles()) {
          m.requestLayout();
        } else {
          m.invalidate();
        }
      }
    }
  }

  public void updateDateSeparators () {
    // Dates and merging follow the days of the time zone as when the messages are loaded, and
    // the topmost visible message keeps its top
    ArrayList<TGMessage> items = adapter.getItems();
    if (items == null || items.isEmpty()) {
      return;
    }
    int anchorIndex = manager.findLastVisibleItemPosition();
    View anchorView = anchorIndex != RecyclerView.NO_POSITION ?
      manager.findViewByPosition(anchorIndex) : null;
    TGMessage anchor = anchorView instanceof MessageProvider ?
      ((MessageProvider) anchorView).getMessage() : null;
    final int count = items.size();
    boolean changed = false;
    int topFlags = 0, topTime = 0, topIndex = 0;
    for (int i = count - 1; i >= 0; i--) {
      TGMessage message = items.get(i);
      int flags = message.getMergeFlags();
      int time = message.getMergeTime();
      int index = message.getMergeIndex();
      TGMessage top = i + 1 < count ? items.get(i + 1) : null;
      message.mergeWith(top, i == 0);
      // mergeWith also changes the message above, so it's final only now
      if (top != null) {
        changed |= updateMerge(top, i + 1, topFlags, topTime, topIndex);
      }
      topFlags = flags;
      topTime = time;
      topIndex = index;
    }
    changed |= updateMerge(items.get(0), 0, topFlags, topTime, topIndex);
    if (changed && anchor != null && anchor == adapter.getMessage(anchorIndex)) {
      setMessageTop(anchor, anchorView.getTop());
    }
  }

  private boolean updateMerge (TGMessage message, int position, int flags, int time, int index) {
    if (message.getMergeFlags() == flags && message.getMergeTime() == time &&
      message.getMergeIndex() == index) {
      return false;
    }
    message.rebuildLayout();
    adapter.notifyItemChanged(position);
    return true;
  }

  public void updateTimeFormat () {
    ArrayList<TGMessage> items = adapter.getItems();
    if (items != null) {
      for (TGMessage m : items) {
        if (m.updateLocale()) {
          int height = m.getHeight();
          m.rebuildLayout();
          if (height != m.getHeight() && !useBubbles()) {
            m.requestLayout();
          } else {
            m.invalidate();
          }
        }
      }
    }
  }

  public void onUpdateTextSize () {
    ArrayList<TGMessage> items = adapter.getItems();
    if (items != null) {
      for (TGMessage m : items) {
        m.onUpdateTextSize();
      }
    }
  }

  private long tgx101KeepTopId, tgx101KeepTopUntil;

  // the whole move, planned at its first step: how much the message grows and how much of that lifts the chat
  private int tgx101KeepGrowth, tgx101KeepGrown, tgx101KeepLift, tgx101KeepLifted;
  private int tgx101KeepPartTop, tgx101KeepPartBottom = -1;

  /** For the next {@code durationMs} this message's height changes keep its top where it is; it grows by {@code growth} in all */
  public void tgx101KeepMessageTop (long messageId, int growth, long durationMs) {
    tgx101KeepTopId = messageId;
    tgx101KeepGrowth = growth;
    tgx101KeepGrown = tgx101KeepLifted = 0;
    tgx101KeepLift = -1;
    tgx101KeepPartTop = 0;
    tgx101KeepPartBottom = -1;
    tgx101KeepTopUntil = android.os.SystemClock.uptimeMillis() + durationMs;
  }

  /** The same for one part of a long message, a section of an article: the chat is lifted for this part to be seen, not for the
   *  whole message. {@code partTop} and {@code partBottom}, once open, are counted from the message's top */
  public void tgx101KeepMessageTop (long messageId, int growth, int partTop, int partBottom, long durationMs) {
    tgx101KeepMessageTop(messageId, growth, durationMs);
    tgx101KeepPartTop = partTop;
    tgx101KeepPartBottom = partBottom;
  }

  /** Called every frame of a move: the plan made at its start goes on */
  public void tgx101KeepMessageTop (long messageId, long durationMs) {
    long until = android.os.SystemClock.uptimeMillis() + durationMs;
    if (messageId == tgx101KeepTopId && tgx101KeepTopUntil > android.os.SystemClock.uptimeMillis()) {
      tgx101KeepTopUntil = Math.max(tgx101KeepTopUntil, until);
    } else {
      tgx101KeepMessageTop(messageId, 0, durationMs);
    }
  }

  public void onMessageHeightChanged (final long chatId, final long messageId, final int oldHeight, final int newHeight) {
    final long playingRoundVideoId = TdlibManager.instance().player().getMessageId();
    final boolean isPlayingRoundVideo = playingRoundVideoId == messageId;
    if (isPlayingRoundVideo || messageResize.isPlacing()) {
      return;
    }

    final int heightDiff = oldHeight - newHeight;
    final int recyclerHeight = getRecyclerHeight();
    final View view = findMessageView(chatId, messageId);
    if (view == null) {
      return;
    }

    if (view instanceof MessageViewGroup) {
      TGMessage message = ((MessageViewGroup) view).getMessage();
      if (message instanceof TGMessageVideo) {
        final TGMessageVideo tgMessageVideo = (TGMessageVideo) message;
        if (tgMessageVideo.inSizeAnimation()) {
          final float factor = tgMessageVideo.getScrollCompensationFactor();
          if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
            RecyclerView rv = controller.getMessagesView();
            org.thunderdog.challegram.Tgx101Diag.mark("round size: " + oldHeight + " → " + newHeight + " factor " + factor + " top " + view.getTop() + " room↓ " + (rv.computeVerticalScrollRange() - rv.computeVerticalScrollOffset() - rv.computeVerticalScrollExtent()) + " room↑ " + rv.computeVerticalScrollOffset());
          }
          if (playingRoundVideoId == 0 && factor != 1f) {
            scrollCompensation(view, Math.round(heightDiff * (1f - factor)));
          }
          return;
        }
      }
    }

    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && view instanceof MessageViewGroup && ((MessageViewGroup) view).getMessage() instanceof TGMessageVideo) {
      org.thunderdog.challegram.Tgx101Diag.mark("round size (not animating): " + oldHeight + " → " + newHeight + " top " + view.getTop() + " bottom " + view.getBottom() + " / " + recyclerHeight);
    }
    // (user 2026-11-04, video 14:42 «А должна оставаться на месте при раскрытии»): a voice message's transcription opens
    // downwards — the message's top and its «A» stand still, what is under it moves. At the very bottom of the chat the list
    // has nowhere to go, the rest of the growth goes up
    if (messageId == tgx101KeepTopId && android.os.SystemClock.uptimeMillis() < tgx101KeepTopUntil) {
      // (user 2026-11-04 15:25, 15:37, video of another client «как там, не нужно весь текст показывать, сделай красиво»): it opens
      // downwards while it fits; a text that doesn't lifts the chat, but only until the message's top reaches about 40 % of
      // the visible part — the rest of a long text goes under the field and is scrolled to as usual
      RecyclerView list = controller.getMessagesView();
      int growth = -heightDiff;
      if (growth > 0 && list != null) {
        // (user 2027-01-01, video «почему-то прыгает… сделать похожим образом»): the chat stood still until the text reached the
        // field and then leapt by the whole lift in a frame. The reference lifts it along with the opening, by the same curve
        int whole = Math.max(growth, tgx101KeepGrowth);
        if (tgx101KeepGrowth <= 0) { // not known ahead: each step by itself
          tgx101KeepGrown = tgx101KeepLifted = 0;
          tgx101KeepLift = -1;
        }
        if (tgx101KeepLift == -1) {
          int visibleTop = controller.getTopOffset(), visibleBottom = list.getHeight() - list.getPaddingBottom();
          int stopAt = visibleTop + Math.round((visibleBottom - visibleTop) * .4f);
          int endsAt = tgx101KeepPartBottom != -1 ? view.getTop() + tgx101KeepPartBottom : view.getBottom() + whole;
          tgx101KeepLift = Math.min(Math.max(0, endsAt - visibleBottom), Math.max(0, view.getTop() + tgx101KeepPartTop - stopAt));
          org.thunderdog.challegram.Tgx101Diag.mark("transcription move: height " + oldHeight + " grows by " + whole + ", top " + view.getTop() + ", bottom " + view.getBottom() + " of " + visibleBottom + ", stops at " + stopAt + ", lifts " + tgx101KeepLift);
        }
        tgx101KeepGrown += growth;
        int lift = Math.round(tgx101KeepLift * Math.min(1f, tgx101KeepGrown / (float) whole)) - tgx101KeepLifted;
        tgx101KeepLifted += lift;
        scrollCompensation(view, -(growth - lift));
      } else {
        org.thunderdog.challegram.Tgx101Diag.mark("transcription move: height " + oldHeight + " → " + newHeight + ", top " + view.getTop() + ", bottom " + view.getBottom() + " (folding)");
        scrollCompensation(view, heightDiff);
      }
      return;
    }

    final int top = view.getTop();
    final int bottom = view.getBottom();
    if (bottom > recyclerHeight) {
      if (top > 0) {
        scrollCompensation(view, heightDiff);
      } else {
        int topHidden = -top;
        int bottomHidden = bottom - recyclerHeight;
        float compensationScale = ((float) bottomHidden) / ((float)(topHidden + bottomHidden));
        scrollCompensation(view, (int) (heightDiff * compensationScale));
      }
      return;
    }

    if (!isWasScrollByUser()) {
      final int index = adapter.indexOfMessageContainer(messageId);
      final int lastVisibleIndex = manager.findLastVisibleItemPosition();
      final int unreadBadgeIndex = index != -1 ?
        adapter.indexOfMessageWithUnreadSeparator(index, lastVisibleIndex) : -1;
      if (unreadBadgeIndex != -1 && index != -1 && index <= unreadBadgeIndex) {
        View unreadBadgeView = manager.findViewByPosition(unreadBadgeIndex);
        if (unreadBadgeView != null && unreadBadgeView.getTop() <= controller.getTopOffset()) {
          scrollCompensation(view, heightDiff);
          return;
        }
      }
    }
  }

  public MessageResize<TGMessage> messageResize () {
    return messageResize;
  }

  int getMessageTop (TGMessage message) {
    final View view = findMessageChild(message);
    return view != null ? view.getTop() : Integer.MIN_VALUE;
  }

  boolean measureResize (TGMessage message, int finalHeight, MessageResizeRules rules) {
    final View view = findMessageChild(message);
    if (view == null) {
      return false;
    }
    final ViewGroup parent = (ViewGroup) view.getParent();
    final View lastView = findBottomView();
    // The list moves up above bars of a reply and of files and with the keyboard
    rules.listTop = controller.getTopOffset() - Math.round(parent.getTranslationY());
    rules.endBottom = parent.getMeasuredHeight() - parent.getPaddingBottom();
    rules.visibleBottom = getVisibleBottom(parent);
    rules.top = view.getTop();
    rules.height = MessagesHolder.findMessageView(view).getHeight();
    rules.finalHeight = finalHeight;
    rules.belowHeight = lastView != null ? lastView.getBottom() - view.getBottom() :
      measureBelowHeight(manager.getPosition(view));
    final boolean useBubbles = message.useBubbles();
    rules.spaceAbove = useBubbles ? message.getTopContentEdge() : 0;
    rules.spaceBelow = useBubbles ? rules.height - message.getBottomContentEdge() : 0;
    return true;
  }

  public int getCodeBlockListHeight () {
    // By the configuration alone, so that a block gets the same default at every layout and in
    // every chat of the same size, whatever the keyboard and bars of the chat
    final Configuration configuration = controller.context().getResources().getConfiguration();
    int height = Screen.dp(configuration.screenHeightDp);
    if (controller.isInForceTouchMode()) {
      height -= ForceTouchView.getMatchParentTopMargin() +
        ForceTouchView.getMatchParentBottomMargin() + Screen.dp(ForceTouchView.HEADER_HEIGHT);
    } else {
      height -= Size.getHeaderPortraitSize() + Screen.dp(49f);
    }
    return Math.max(0, height);
  }

  boolean findVisiblePart (TGMessage message, int[] range) {
    final View view = findMessageChild(message);
    if (view == null) {
      return false;
    }
    final ViewGroup parent = (ViewGroup) view.getParent();
    range[0] = getVisibleTop(parent) - view.getTop();
    range[1] = getVisibleBottom(parent) - view.getTop();
    return true;
  }

  public int getVisibleTop (ViewGroup list) {
    return controller.getTopOffset() - Math.round(list.getTranslationY());
  }

  public int getVisibleBottom (ViewGroup list) {
    return list.getMeasuredHeight() - list.getPaddingBottom() - controller.getBottomCover();
  }

  public void invalidateStickyElements () {
    if (manager == null) {
      return;
    }
    for (int i = 0; i < manager.getChildCount(); i++) {
      final View view = manager.getChildAt(i);
      final MessageView messageView = MessagesHolder.findMessageView(view);
      final TGMessage message = messageView != null ? messageView.getMessage() : null;
      if (message == null) {
        continue;
      }
      final ViewGroup list = (ViewGroup) view.getParent();
      final int top = StickyElements.topOf(view);
      if (message.hasStuckStickyElements() ||
        message.needsStickyDrawAgain(getVisibleTop(list) - top, getVisibleBottom(list) - top)) {
        list.invalidate();
        return;
      }
    }
  }

  private int measureBelowHeight (int position) {
    // So that a message that shrinks above them knows where the end of the list stops it
    if (loader.canLoadBottom()) {
      return -1;
    }
    final int width = getRecyclerWidth();
    int height = 0;
    for (int i = 0; i < position; i++) {
      final TGMessage message = adapter.getMessage(i);
      if (message == null || message.getWidth() != width) {
        return -1;
      }
      height += message.getHeight();
    }
    return height;
  }

  boolean setMessageTop (TGMessage message, int top) {
    // Offset in the reversed list is of the bottom of the message, at its height on this frame,
    // and its position is in the adapter, which a message added since the last layout has moved
    final View view = findMessageChild(message);
    if (view != null) {
      final RecyclerView parent = (RecyclerView) view.getParent();
      final int position = parent.getChildAdapterPosition(view);
      if (position != RecyclerView.NO_POSITION) {
        final int listBottom = parent.getMeasuredHeight() - parent.getPaddingBottom();
        final int offset = listBottom - top - message.getHeight();
        manager.scrollToPositionWithOffset(position, offset);
        return true;
      }
    }
    return false;
  }

  private @Nullable View findMessageChild (TGMessage message) {
    if (manager == null) {
      return null;
    }
    for (int i = 0; i < manager.getChildCount(); i++) {
      final View view = manager.getChildAt(i);
      final MessageView messageView = MessagesHolder.findMessageView(view);
      if (messageView != null && messageView.getMessage() == message) {
        return view;
      }
    }
    return null;
  }

  private void scrollCompensation (View view, int offset) {
    ScrollJumpCompensator listener = new ScrollJumpCompensator(controller.getMessagesView(), view, offset);
    listener.add();
  }

  public void modifyRecycler (RecyclerView recyclerView, LinearLayoutManager manager) {
    this.manager = manager;
    this.adapter = new MessagesAdapter(this.controller.context(), this, this.controller);

    recyclerView.removeOnScrollListener(listener);
    recyclerView.addOnScrollListener(listener);
    recyclerView.setAdapter(adapter);
    messageResize.setList(recyclerView);
    tgx101AttachStickToEnd(recyclerView);
  }

  // TGx101 chat bottom, step 2 (user 2026-12-03, the official app's list read): «at the end — stays at the end». The
  // official list is pinned to its bottom by its layout; ours wasn't — the newest message growing (a translation or a
  // transcription opened, a reaction, an edit) went under the field. Every frame: if the list stood at its end last frame,
  // the same newest message is there and nothing else moves it (a finger, a glide, a new message), it's held at the end
  private boolean tgx101StickAttached, tgx101WasAtEnd;
  private long tgx101StickNewestId;
  private int tgx101StickCount = -1;

  /** The finger scrolls the chat by itself at its edge (messages or words being selected): the end doesn't hold it */
  public void tgx101LeaveEnd () {
    tgx101WasAtEnd = false;
  }

  private void tgx101AttachStickToEnd (final RecyclerView list) {
    if (tgx101StickAttached) return;
    tgx101StickAttached = true;
    org.thunderdog.challegram.U.tgx101BeforeEachFrame(list, () -> {
      if (adapter == null || manager == null) return true;
      int count = adapter.getMessageCount();
      TGMessage newest = count > 0 ? adapter.getMessage(0) : null;
      long newestId = newest != null ? newest.getId() : 0;
      int hidden = tgx101HiddenBelowEnd(list);
      boolean same = count == tgx101StickCount && newestId == tgx101StickNewestId && newestId != 0;
      if (same && tgx101WasAtEnd && hidden != Integer.MIN_VALUE && hidden > 0
        && list.getScrollState() == RecyclerView.SCROLL_STATE_IDLE && !tgx101IsGlidingToEnd() && !tgx101GlidingNew
        && !tgx101AutoScrolling && !tgx101IsRestoringPosition() && controller.isFocused()) {
        list.scrollBy(0, hidden); // a scroll by dy raises the messages by dy
        hidden = tgx101HiddenBelowEnd(list);
      }
      tgx101StickCount = count;
      tgx101StickNewestId = newestId;
      tgx101WasAtEnd = hidden != Integer.MIN_VALUE && hidden <= Screen.dp(2f);
      return true;
    });
  }

  // TGx101 chat bottom, step 2: the official list moves every message from its old place to the new one when one
  // leaves (ChatListItemAnimator, 250 ms). Ours had no item animator at all — the rest jumped there in one frame. The
  // places on screen are taken before the change and the messages glide from there
  private static final android.view.animation.Interpolator TGX101_MOVE_CURVE = androidx.core.view.animation.PathInterpolatorCompat.create(.199f, .011f, .279f, .910f); // the official ChatListItemAnimator's
  private static final long TGX101_MOVE_DURATION = 250;

  private @Nullable java.util.IdentityHashMap<TGMessage, Integer> tgx101TakePlaces () {
    RecyclerView list = controller.getMessagesView();
    if (list == null || manager == null || !list.isShown()) return null;
    java.util.IdentityHashMap<TGMessage, Integer> places = new java.util.IdentityHashMap<>();
    for (int i = 0; i < list.getChildCount(); i++) {
      View view = list.getChildAt(i);
      TGMessage shown = view instanceof MessageProvider ? ((MessageProvider) view).getMessage() : null;
      if (shown != null) places.put(shown, Math.round(view.getTop() + view.getTranslationY()));
    }
    return places.isEmpty() ? null : places;
  }

  // (user 2026-12-04 «после удаления чат подпрыгнул»): one animator per row, held here — the chat's old gap close ran its
  // own over the same rows and put them back for a frame; a view's animate() would also keep a start delay for later moves
  private final java.util.WeakHashMap<View, android.animation.Animator> tgx101Glides = new java.util.WeakHashMap<>();

  // (user video 2026-12-14 22:51 «эталон по-прежнему мягче опускает»; the official ChatListItemAnimator.animateMoveImpl):
  // after a removal with its dust the rows move 1.9× the usual 250 ms with a plain ease-out (0, 0, .58, 1) — they start
  // at once and slow down long; ours sped up in the middle (the usual curve), a leap
  private static final android.view.animation.Interpolator TGX101_DUST_MOVE_CURVE = androidx.core.view.animation.PathInterpolatorCompat.create(0f, 0f, .58f, 1f);
  private static final long TGX101_DUST_MOVE_DURATION = 475;

  private void tgx101GlideRow (View view, float from, long delay, long duration) {
    tgx101GlideRow(view, from, delay, duration, TGX101_MOVE_CURVE);
  }

  private void tgx101GlideRow (View view, float from, long delay, long duration, android.view.animation.Interpolator curve) {
    android.animation.Animator old = tgx101Glides.remove(view);
    if (old != null) old.cancel();
    view.animate().cancel();
    view.setTranslationY(from);
    android.animation.ObjectAnimator glide = android.animation.ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, from, 0f);
    // (phone check 2026-12-14 23:13, two photos in sand: the rows came over the pictures still whole at ~170 ms of a 330 ms
    // wait): the system's animation scale (0.5× on the user's phone) shortens a start delay too, while the dust runs on the
    // real clock. The wait is for the dust — kept in real time; the glide itself follows the scale as every other one
    long wait = Math.max(0, delay);
    if (wait > 0) {
      // getDurationScale() is public from Android 13 only (lint before 0.3.589): the helper reads the setting before it
      float scale = org.thunderdog.challegram.U.getAnimationScale(view.getContext());
      if (scale > 0f) wait = Math.round(wait / scale);
    }
    glide.setStartDelay(wait);
    glide.setDuration(duration);
    glide.setInterpolator(curve);
    // the dates are drawn by the list over its rows, from their translation (phone check 2026-12-15 09:28): a child's
    // translation alone doesn't redraw its parent — the dates stayed where the first frame put them
    glide.addUpdateListener(a -> {
      if (view.getParent() instanceof View) ((View) view.getParent()).invalidate();
    });
    glide.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (tgx101Glides.get(view) == animation) tgx101Glides.remove(view);
      }
    });
    tgx101Glides.put(view, glide);
    glide.start();
  }

  private void tgx101GlideFromPlaces (@Nullable final java.util.IdentityHashMap<TGMessage, Integer> places) {
    final RecyclerView list = controller.getMessagesView();
    if (places == null || list == null) return;
    // a deletion of ours: the rows wait while the dust goes, as the chat's gap close did
    final long delay = controller.tgx101GapGlideDelay();
    final boolean dust = controller.tgx101GapGlideOurs();
    list.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        list.getViewTreeObserver().removeOnPreDrawListener(this);
        int lastShift = 0, moved = 0;
        // (phone check 2026-12-14 23:21, two screen-tall screenshots deleted): none of the rows left had been on screen —
        // no old place to start from, they all stood in place at once. They come from where the deleted ones began: the
        // newest left ends there (a deletion at the chat's end, the usual one)
        boolean anyKnown = false;
        int oldTop = Integer.MAX_VALUE;
        for (int i = 0; i < list.getChildCount(); i++) {
          View view = list.getChildAt(i);
          TGMessage shown = view instanceof MessageProvider ? ((MessageProvider) view).getMessage() : null;
          if (shown != null && places.containsKey(shown)) { anyKnown = true; break; }
        }
        if (!anyKnown && list.getChildCount() > 0) {
          for (Integer top : places.values()) oldTop = Math.min(oldTop, top);
          View newest = list.getChildAt(0);
          if (oldTop != Integer.MAX_VALUE && newest.getBottom() > oldTop) lastShift = oldTop - newest.getBottom();
        }
        // children go from the bottom (newest) up: a message that came into view has no old place — it rides with the
        // one below it
        for (int i = 0; i < list.getChildCount(); i++) {
          View view = list.getChildAt(i);
          TGMessage shown = view instanceof MessageProvider ? ((MessageProvider) view).getMessage() : null;
          Integer old = shown != null ? places.get(shown) : null;
          int shift = old != null ? old - view.getTop() : lastShift;
          if (old != null) lastShift = shift;
          if (shift == 0) continue;
          // (user video 2026-12-14 22:38 «у эталона подъезд сообщений плавный, а у нас нет»): rows farther than the list's
          // height jumped into place, and 2000 px went in the same 250 ms as one message's 150 — a leap. They come from just
          // outside the list now (the glide itself as the reference app's, below)
          if (Math.abs(shift) > list.getHeight()) shift = shift > 0 ? list.getHeight() : -list.getHeight();
          if (dust) {
            tgx101GlideRow(view, shift, delay, TGX101_DUST_MOVE_DURATION, TGX101_DUST_MOVE_CURVE);
          } else {
            tgx101GlideRow(view, shift, delay, TGX101_MOVE_DURATION);
          }
          moved++;
        }
        if (moved > 0) org.thunderdog.challegram.Tgx101Diag.mark("messages left: " + moved + " glide to their new places" + (delay > 0 ? " after " + delay + " ms" : ""));
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) tgx101WatchLateMoves(list, delay);
        return true;
      }
    });
  }

  /**
   * (recording 2026-12-03 13:12:14): ~125 ms after the delete the message above the gone one was laid out again as the
   * last of its group (its tail and bottom gap) — 23 px lower, and everything above jumped by that in one frame in the
   * middle of the glide. For 350 ms after the glide starts any such move of the layout is drawn from where it was and
   * glides on (still waiting out the delay if it hasn't run out)
   */
  // (user 2026-12-14 «латки убрать, журнал оставить»): the late moves aren't smoothed any more — where they come from is
  // unknown (the neighbour is rebuilt in the same pass as the delete, MessagesAdapter.removeItem). The diagnostic build
  // writes each late move down, for 350 ms after the glide starts
  private void tgx101WatchLateMoves (final RecyclerView list, final long delay) {
    final java.util.IdentityHashMap<TGMessage, Integer> lastTops = new java.util.IdentityHashMap<>();
    for (int i = 0; i < list.getChildCount(); i++) {
      View view = list.getChildAt(i);
      TGMessage shown = view instanceof MessageProvider ? ((MessageProvider) view).getMessage() : null;
      if (shown != null) lastTops.put(shown, view.getTop());
    }
    final long start = android.os.SystemClock.uptimeMillis();
    list.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        long now = android.os.SystemClock.uptimeMillis();
        if (now - start > delay + 350 || list.getScrollState() != RecyclerView.SCROLL_STATE_IDLE || tgx101IsGlidingToEnd()) {
          if (list.getViewTreeObserver().isAlive()) list.getViewTreeObserver().removeOnPreDrawListener(this);
          return true;
        }
        long waitLeft = Math.max(0, start + delay - now);
        int lastShift = 0, moved = 0, firstShift = 0;
        long firstId = 0;
        for (int i = 0; i < list.getChildCount(); i++) {
          View view = list.getChildAt(i);
          TGMessage shown = view instanceof MessageProvider ? ((MessageProvider) view).getMessage() : null;
          if (shown == null) continue;
          Integer old = lastTops.get(shown);
          int shift = old != null ? old - view.getTop() : lastShift;
          if (old != null) lastShift = shift;
          lastTops.put(shown, view.getTop());
          if (shift == 0 || Math.abs(shift) > list.getHeight()) continue;
          moved++;
          if (firstShift == 0) { firstShift = shift; firstId = shown.getId(); }
        }
        if (moved > 0) org.thunderdog.challegram.Tgx101Diag.mark("messages left: a late move " + (now - start) + " ms after the delete — " + moved + " rows, message " + firstId + " by " + firstShift + " px (wait left " + waitLeft + " ms)");
        return true;
      }
    });
  }

  public boolean isSecretChat () {
    return loader.isSecretChat();
  }

  public boolean isChannel () {
    return loader.isChannel();
  }

  // Updates

  /** TGx101: no newer messages left to load (the list is at the real end of the chat) */
  public boolean tgx101CanLoadBottom () {
    return loader.canLoadBottom();
  }

  private void updateNewMessage (TGMessage message) {
    switch (loader.getSpecialMode()) {
      case MessagesLoader.SPECIAL_MODE_RESTRICTED:
      case MessagesLoader.SPECIAL_MODE_SEARCH:
        return;
    }
    TdApi.MessageTopic topicId = loader.getMessageTopicId();
    if (!Td.matchesTopic(message.getMessageTopicId(), topicId)) {
      return;
    }
    if (org.thunderdog.challegram.data.Tgx101MessageFilters.anyHiding() && org.thunderdog.challegram.data.Tgx101MessageFilters.hiddenFully(this, message.getMessage())) {
      return; // TGx101: «Hide completely» filter
    }
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread != null) {
      messageThread.updateNewMessage(message);
    } else {
      controller.tgx101NoteTopicMessage(message.getMessage());
    }
    if (!message.isOutgoing()) {
      controller.checkSwitchPm(message.getMessage());
    }
    if (!loader.canLoadBottom()) {
      boolean atBottom = manager.findFirstVisibleItemPosition() == 0;
      TGMessage bottomMessage = adapter.getBottomMessage();
      if (bottomMessage != null && bottomMessage.combineWith(message.getMessage(), true)) {
        if (!atBottom) {
          bottomMessage.markAsUnread();
        }
        bottomMessage.invalidateContentReceiver(message.getId(), -1);
        message.onDestroy();
        return;
      }
      // TGx101 (user 2026-11-17, as the official app): your own message written somewhere else (another device) takes
      // the chat down to it too, as one sent here does
      boolean tgx101OwnElsewhere = message.isOutgoing() && !message.isSending() && !message.isOld() && !message.isSponsoredMessage() && !areScheduled();
      boolean scrollToBottom = (message.isSending() || tgx101OwnElsewhere || (atBottom && (!message.isOld() || message.isChatMember()))) && !message.isSponsoredMessage();
      // message.mergeWith(bottomMessage, true);
      if (scrollToBottom && message.isSending() && !controller.tgx101FlightBind(message)) {
        message.tgx101StartAppear(); // TGx101 (user 2026-10-24 «выезд снизу»): the sent message comes up from under the field
      }
      if (scrollToBottom) {
        // TGx101 (user 2026-10-13, two videos: exteraGram vs ours): the chat at the bottom jumped up by the new message
        // in one frame — it glides there now, as the field does when a line is added
        View oldBottomView = atBottom ? manager.findViewByPosition(0) : null;
        TGMessage oldBottom = oldBottomView != null ? adapter.getMessage(0) : null;
        int oldBottomTop = oldBottomView != null ? oldBottomView.getTop() : 0;
        int oldBottomEdge = oldBottomView != null ? manager.getDecoratedBottom(oldBottomView) : 0;
        RecyclerView tgx101ListNow = controller.getMessagesView();
        // a glide already going (a comment, and the forwarded message a frame later) isn't over yet: read here, before the
        // scroll below ends it
        float oldListShift = tgx101ListNow != null ? tgx101ListNow.getTranslationY() + (tgx101ListNow instanceof org.thunderdog.challegram.v.MessagesRecyclerView ? ((org.thunderdog.challegram.v.MessagesRecyclerView) tgx101ListNow).tgx101SendLift() : 0f) : 0f;
        // TGx101 (user 2026-10-14 13:55 / 20:2x, on the phone: sent while scrolled up — the chat jumped to the end in one
        // frame): it goes down to the new message the way the arrow does — a glide, from 1.5 screens away if it's far
        RecyclerView tgx101List = controller.getMessagesView();
        // TGx101 (user 2026-11-12 «после того как заново загрузил видео после ошибки меня должно бросать сразу вниз чата к
        // этому видео, но стрелка справа должна однократно возвращать к тому месту где было видео с ошибкой»): a failed
        // media sent again comes as a new message at the end — the chat glides down to it even from near the bottom, and
        // the arrow keeps one way back to where the failed one was (it is removed, so the message above it)
        long tgx101ResendReturn = message.isSending() ? tgx101FindResentFailed(message.getMessage()) : 0;
        TGMessage tgx101NewestNow = adapter.getBottomMessage();
        boolean tgx101ResendNear = tgx101ResendReturn != 0 && tgx101NewestNow != null && tgx101AreNear(tgx101ResendReturn, tgx101NewestNow.getBiggestId());
        if (tgx101ResendReturn != 0 && tgx101List != null && androidx.core.view.ViewCompat.isAttachedToWindow(tgx101List) && !tgx101IsRestoringPosition()) {
          adapter.addMessage(message, false, false);
          tgx101List.post(() -> {
            controller.tgx101SettleBarsForSend();
            if (!tgx101SmoothScrollToBottom()) scrollToBottom(false);
          });
          org.thunderdog.challegram.Tgx101Diag.mark("sent again: glides down to it, " + (tgx101ResendNear ? "within 3 screens — no way back" : "the arrow returns to " + (tgx101ResendReturn >> 20)));
          tgx101SetReturnAfterSend(message, tgx101ResendNear ? 0 : tgx101ResendReturn);
          return;
        }
        if (!atBottom && tgx101OwnElsewhere && tgx101List != null && androidx.core.view.ViewCompat.isAttachedToWindow(tgx101List) && !tgx101IsRestoringPosition()) {
          long returnTo = tgx101ReturnPointForSend(message);
          adapter.addMessage(message, false, false);
          tgx101List.post(() -> {
            if (!tgx101SmoothScrollToBottom()) scrollToBottom(false);
          });
          org.thunderdog.challegram.Tgx101Diag.mark("own message from elsewhere while scrolled up: glides down to it");
          tgx101SetReturnAfterSend(message, returnTo);
          return;
        }
        if (!atBottom && message.isSending() && tgx101List != null && androidx.core.view.ViewCompat.isAttachedToWindow(tgx101List) && !tgx101IsRestoringPosition()) {
          long returnTo = tgx101ReturnPointForSend(message);
          adapter.addMessage(message, false, false);
          tgx101List.post(() -> {
            // (user video 2026-10-29 00:33 «баг с ответом на гиф»): this way never let the held reply bar go — it hung
            // over the chat for 600 ms after the jump, then slid away and dropped the chat by its height
            controller.tgx101SettleBarsForSend();
            if (!tgx101SmoothScrollToBottom()) scrollToBottom(false);
          });
          org.thunderdog.challegram.Tgx101Diag.mark("sent while scrolled up: glides down like the arrow");
          tgx101SetReturnAfterSend(message, returnTo);
          return;
        }
        boolean hasScrolled = adapter.addMessage(message, false, scrollToBottom);
        if (!hasScrolled) {
          scrollToBottom(false);
          if (oldBottom != null) {
            tgx101GlideToNewMessage(oldBottom.getId(), oldBottomTop, oldBottomEdge, oldListShift);
          }
        }
        if (message.isSending()) {
          revokeReturnMessages();
        }
      } else if (atBottom) {
        int scrollOffsetInPixels = 0;
        View view = manager.findViewByPosition(0);
        if (view != null && view.getParent() != null) {
          scrollOffsetInPixels = calculateOffsetInPixels(view, 0);
        }

        boolean bottomFullyVisible = manager.findFirstCompletelyVisibleItemPosition() == 0;
        if (!adapter.addMessage(message, false, scrollToBottom)) {
          if (message.isSponsoredMessage() && bottomFullyVisible) {
            if (controller.canWriteMessages()) {
              scrollToPositionImpl(1);
            } else {
              scrollToPositionWithOffsetImpl(1, getExtraScrollSpacing());
            }
          } else {
            scrollToPositionWithOffsetImpl(0, scrollOffsetInPixels);
          }
        }
      } else {
        adapter.addMessage(message, false, scrollToBottom);
      }
    } else if (message.isSending()) {
      // TGx101 (user 2026-10-27 17:43 «отправил файл — не показан, чат не прокручивается»): far up the history the end
      // isn't loaded — it is loaded now and the arrow keeps the way back to where you were
      // a reply has no way back here either: its quote leads there
      boolean reply = message.getMessage() != null && message.getMessage().replyTo instanceof TdApi.MessageReplyToMessage;
      long returnTo = reply ? 0 : tgx101VisibleMessageId();
      tgx101ResetGlide = 1;
      // (user 2026-12-03 15:05 recording next to the reference): the list was emptied for the reload — a whole frame of
      // «Loading messages…», then a jump and a 400 ms creep. The old screen's picture covers the reload as for the arrow, and
      // the end comes in one short slide behind it (the reference: ~150 ms)
      tgx101TakeJumpShot();
      tgx101QuickGlideOnce = true;
      loadFromStart();
      tgx101SetReturnAfterSend(message, returnTo);
      org.thunderdog.challegram.Tgx101Diag.mark("sent far up the history: the end loaded, return to " + (returnTo >> 20));
      // (user's recording 2026-10-30 15:36 «после ответа плашка над полем уезжает крайне долго»): here the reply bar was
      // never let go — it waited for the 600 ms safety timer; it slides away with the reload now
      controller.tgx101ReleaseBarForSend();
    }
  }

  /**
   * TGx101: the new sending message is a failed one sent again (by a tap on it, «Resend» or the selection) when a failed
   * outgoing message in the list holds the same file. Returns the message where the arrow brings you back — the one
   * above the failed (that one is removed after), or the failed itself when it is the oldest loaded; 0 when not a re-send.
   */
  private long tgx101FindResentFailed (TdApi.Message sent) {
    int fileId = tgx101MediaFileId(sent.content);
    if (fileId == 0) return 0;
    for (int i = 0, n = adapter.getMessageCount(); i < n; i++) {
      TGMessage container = adapter.getMessage(i);
      if (container == null || !container.isFailed()) continue;
      for (TdApi.Message m : container.getAllMessages()) {
        if (m.id != sent.id && m.sendingState instanceof TdApi.MessageSendingStateFailed && tgx101MediaFileId(m.content) == fileId) {
          TGMessage above = i + 1 < n ? adapter.getMessage(i + 1) : null;
          return above != null ? above.getBiggestId() : m.id;
        }
      }
    }
    // TDLib's own re-send may take the failed one away before the new one comes
    if (tgx101LeftFailedFileId == fileId && android.os.SystemClock.uptimeMillis() - tgx101LeftFailedAt < 5000) {
      tgx101LeftFailedFileId = 0;
      return tgx101LeftFailedReturn;
    }
    return 0;
  }

  private int tgx101LeftFailedFileId;
  private long tgx101LeftFailedReturn, tgx101LeftFailedAt;

  /** a failed media leaving the list is remembered for a moment, with the message above it */
  private void tgx101RememberFailedLeaving (long[] messageIds) {
    for (int i = 0, n = adapter.getMessageCount(); i < n; i++) {
      TGMessage container = adapter.getMessage(i);
      if (container == null || !container.isFailed()) continue;
      for (TdApi.Message m : container.getAllMessages()) {
        if (!(m.sendingState instanceof TdApi.MessageSendingStateFailed) || !me.vkryl.core.ArrayUtils.contains(messageIds, m.id)) continue;
        int fileId = tgx101MediaFileId(m.content);
        if (fileId == 0) continue;
        TGMessage above = i + 1 < n ? adapter.getMessage(i + 1) : null;
        tgx101LeftFailedFileId = fileId;
        tgx101LeftFailedReturn = above != null ? above.getBiggestId() : m.id;
        tgx101LeftFailedAt = android.os.SystemClock.uptimeMillis();
        return;
      }
    }
  }

  private static int tgx101MediaFileId (TdApi.MessageContent content) {
    if (content == null) return 0;
    switch (content.getConstructor()) {
      case TdApi.MessageVideo.CONSTRUCTOR:
        return ((TdApi.MessageVideo) content).video.video.id;
      case TdApi.MessagePhoto.CONSTRUCTOR: {
        TdApi.PhotoSize[] sizes = ((TdApi.MessagePhoto) content).photo.sizes;
        return sizes.length > 0 ? sizes[sizes.length - 1].photo.id : 0;
      }
      case TdApi.MessageAnimation.CONSTRUCTOR:
        return ((TdApi.MessageAnimation) content).animation.animation.id;
      case TdApi.MessageDocument.CONSTRUCTOR:
        return ((TdApi.MessageDocument) content).document.document.id;
      case TdApi.MessageAudio.CONSTRUCTOR:
        return ((TdApi.MessageAudio) content).audio.audio.id;
      case TdApi.MessageVideoNote.CONSTRUCTOR:
        return ((TdApi.MessageVideoNote) content).videoNote.video.id;
      case TdApi.MessageVoiceNote.CONSTRUCTOR:
        return ((TdApi.MessageVoiceNote) content).voiceNote.voice.id;
    }
    return 0;
  }

  // TGx101 chat bottom, the official app's way (user 2026-12-03 «почему нельзя сделать так же, как в официальном»,
  // its ChatActivity / ChatListViewPaddingsAnimator read): a glide to the newest message is never «N px in 250 ms» — the
  // field shrinking, the keyboard or a stale room changing the end mid-way left it 54…137 px short (11:58, 10:29, 12:14).
  // Each frame it measures how far the real end is and leaves exactly the curve's share of the way: it always lands there
  private static final boolean TGX101_GLIDE_TO_END = true; // false: the old «N px in 250 ms» glides, to compare
  private android.animation.ValueAnimator tgx101EndGlide;

  /** How far the newest message's bottom is below the list's visible end, or {@link Integer#MIN_VALUE} if it isn't laid out */
  private int tgx101HiddenBelowEnd (RecyclerView list) {
    View newest = manager.findViewByPosition(0);
    if (newest == null) return Integer.MIN_VALUE;
    return manager.getDecoratedBottom(newest) - (list.getHeight() - list.getPaddingBottom());
  }

  public boolean tgx101IsGlidingToEnd () {
    return tgx101EndGlide != null && tgx101EndGlide.isRunning();
  }

  // (vivo 2026-12-27, frame by frame): emptied by sending, the field shrank some 4 ms ahead of the chat's own glide and took
  // the chat 5–28 px down in the first frames. The chat's step is made by the field's own animation, just before its room
  private @Nullable me.vkryl.core.lambda.RunnableFloat tgx101FieldStep;

  /** The field starts another move of its own (a new line at once): the glide goes on by itself */
  public void tgx101OnFieldMovesAnew () {
    tgx101FieldStep = null;
  }

  public void tgx101OnFieldStep (float fraction) {
    if (tgx101FieldStep != null) tgx101FieldStep.runWithFloat(fraction);
  }

  /** Glides the list to its very end; {@code from} — the way left now (used until the newest message is laid out) */
  private void tgx101GlideToEnd (int from, int lift, android.view.animation.Interpolator curve, int duration, long playTime, boolean withField, @Nullable Runnable onEnd) {
    final RecyclerView list = controller.getMessagesView();
    if (list == null) return;
    final org.thunderdog.challegram.v.MessagesRecyclerView lifted = lift != 0 && list instanceof org.thunderdog.challegram.v.MessagesRecyclerView ? (org.thunderdog.challegram.v.MessagesRecyclerView) list : null;
    if (tgx101EndGlide != null) tgx101EndGlide.cancel();
    final int start;
    int measured = tgx101HiddenBelowEnd(list);
    start = measured != Integer.MIN_VALUE ? measured : from;
    org.thunderdog.challegram.Tgx101Diag.mark("glide to end: from " + from + ", measured " + (measured == Integer.MIN_VALUE ? "none" : String.valueOf(measured)) + ", " + duration + " ms, at " + playTime + " ms");
    if (start <= 0 && lifted == null) {
      if (onEnd != null) onEnd.run();
      return;
    }
    final int[] want = {start};
    final float[] gone = {0f};
    final android.animation.ValueAnimator glide = android.animation.ValueAnimator.ofFloat(0f, 1f);
    glide.setDuration(duration);
    glide.setInterpolator(curve);
    final me.vkryl.core.lambda.RunnableFloat step = to -> {
      final float f = gone[0] = Math.max(gone[0], to);
      if (lifted != null) lifted.tgx101SetSendLift(lift * (1f - f));
      int hidden = tgx101HiddenBelowEnd(list);
      if (hidden == Integer.MIN_VALUE) hidden = want[0]; // not in sight yet: where the curve put it last frame
      int next = Math.round(Math.max(0, start) * (1f - f));
      if (hidden != next) list.scrollBy(0, hidden - next); // a scroll by dy raises the messages by dy
      want[0] = next;
    };
    glide.addUpdateListener(a -> {
      if (list.getScrollState() == RecyclerView.SCROLL_STATE_DRAGGING) { // the finger took over
        a.cancel();
        return;
      }
      if (tgx101FieldStep == step && controller.tgx101IsFieldRevealing()) return; // the field makes the steps, see tgx101FieldStep
      step.runWithFloat((float) a.getAnimatedValue());
    });
    if (withField) tgx101FieldStep = step;
    glide.addListener(new android.animation.AnimatorListenerAdapter() {
      private boolean cancelled;

      @Override
      public void onAnimationCancel (android.animation.Animator animation) {
        cancelled = true;
      }

      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (lifted != null) lifted.tgx101SetSendLift(0f);
        if (tgx101EndGlide == glide) tgx101EndGlide = null;
        if (tgx101FieldStep == step) tgx101FieldStep = null;
        if (!cancelled) {
          int hidden = tgx101HiddenBelowEnd(list);
          if (hidden > 0) list.scrollBy(0, hidden); // a frame's rounding, or the end moved on the very last frame
        }
        if (onEnd != null) onEnd.run();
      }
    });
    tgx101EndGlide = glide;
    glide.start();
    if (playTime > 0) glide.setCurrentPlayTime(Math.min(duration, playTime));
  }

  /** the message in the middle of what's on screen now — where the arrow brings you back */
  private long tgx101VisibleMessageId () {
    int first = manager.findFirstVisibleItemPosition(), last = manager.findLastVisibleItemPosition();
    if (first < 0) return 0;
    int middle = last >= first ? (first + last) / 2 : first;
    TGMessage m = middle >= 0 && middle < adapter.getMessageCount() ? adapter.getMessage(middle) : null;
    return m != null ? m.getBiggestId() : 0;
  }

  /**
   * Where the arrow takes you back after a send from up the chat, or 0 for no way back (user 2026-12-13 13:31 «когда я
   * отвечаю цитатой, логика стрелки не должна работать — я и так могу перейти по цитате»; 21:52 «если в пределах трёх
   * экранов написал, стрелка появляться не должна»). Read before the new message is added: the distance is to the old end
   */
  private long tgx101ReturnPointForSend (TGMessage sent) {
    TdApi.Message m = sent.getMessage();
    if (m != null && m.replyTo instanceof TdApi.MessageReplyToMessage) {
      org.thunderdog.challegram.Tgx101Diag.mark("sent a reply: no way back, the quote leads there");
      return 0;
    }
    RecyclerView list = controller.getMessagesView();
    int first = manager.findFirstVisibleItemPosition();
    if (list == null || first < 0) return tgx101VisibleMessageId();
    View firstView = manager.findViewByPosition(first);
    int limit = list.getHeight() * TGX101_NEAR_SCREENS;
    // the part of the bottom visible message hidden below the list, then every message under it
    int below = firstView != null ? Math.max(0, manager.getDecoratedBottom(firstView) - list.getHeight()) : 0;
    for (int i = 0; i < first && below <= limit; i++) {
      TGMessage under = adapter.getMessage(i);
      if (under != null) below += under.getHeight();
    }
    if (below <= limit) {
      org.thunderdog.challegram.Tgx101Diag.mark("sent " + below + " px up the chat (under 3 screens): no way back");
      return 0;
    }
    return tgx101VisibleMessageId();
  }

  /** (user 2026-10-27 «стрелка возвращает на то место, где ты был перед отправкой», as after a jump to a reply) */
  private void tgx101SetReturnAfterSend (TGMessage sent, long returnTo) {
    if (returnTo == 0) {
      revokeReturnMessages();
      return;
    }
    highlightMessageId = new MessageId(sent.getChatId(), sent.getId());
    returnToMessageIds = new long[] {returnTo};
    // (user 2026-12-13 11:07, log: «return true» → «return false» 56 ms after the send) the swipes before the send still
    // counted as «back at the bottom by hand», and the glide's arrival dropped the way back at once — the arrow stayed
    // double, pointed down and went to the end it was already at. The way back now waits for a swipe after the send
    tgx101UserScrolledSinceJump = false;
    checkScrollToBottomButton();
  }

  /**
   * The list has just jumped to show a new message at the bottom: before that frame is drawn it's put back where it
   * was and glides up by the same distance (250 ms, soft start and stop — as the official app). Skipped while the keyboard rides
   * or a saved position is being held; nothing changes on old Android except the curve.
   */
  private long tgx101GlideAskedAt; // a glide waits for the coming frame (0 — none)

  private void tgx101GlideToNewMessage (long anchorId, int anchorTop, int anchorEdge, float anchorShift) {
    // (journal 2026-12-27 00:28:14: a comment and a forwarded photo sent at once) the second message came before the list
    // laid the first one out: its «old bottom» was the first new message with the old one's place, and its own glide threw
    // the chat 326 px up in a frame. The glide already waiting measures the whole way of that frame, both messages in it
    long now = android.os.SystemClock.uptimeMillis();
    if (tgx101GlideAskedAt != 0 && now - tgx101GlideAskedAt < 500) return;
    final RecyclerView list = controller.getMessagesView();
    if (list == null || !androidx.core.view.ViewCompat.isAttachedToWindow(list) || tgx101IsRestoringPosition() || controller.tgx101IsKeyboardRiding()) {
      return;
    }
    tgx101GlideAskedAt = now;
    list.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        list.getViewTreeObserver().removeOnPreDrawListener(this);
        tgx101GlideAskedAt = 0;
        // TGx101 (user video 2026-10-26 10:21 «при отправке файлом чат подпрыгивает»): the attachment / reply bar over the
        // field slid away on its own fast-start curve and dropped the chat ~180 px while the new message raised it — down,
        // then up. The bar goes at once here and its height is part of this one glide
        controller.tgx101SettleBarsForSend();
        int shiftDiff = Math.round(list.getTranslationY() - anchorShift);
        int index = adapter.indexOfMessageContainer(anchorId);
        View view = index != -1 ? manager.findViewByPosition(index) : null;
        int delta;
        if (view != null) {
          delta = anchorTop - view.getTop() - shiftDiff; // how far the old bottom message jumped up on screen
        } else {
          // (user 2026-10-25 «отправка, когда много строк»): a tall message over a tall field pushed the old bottom one out
          // of the laid-out part — the glide was skipped and the chat jumped in one frame. The old bottom message ends where
          // the new one begins: the jump is from its old bottom edge to the new message's top
          View newest = manager.findViewByPosition(0);
          if (newest == null) return true;
          delta = anchorEdge - manager.getDecoratedTop(newest) - shiftDiff;
        }
        if (delta == 0 || Math.abs(delta) > list.getHeight()) return true;
        list.stopScroll();
        tgx101GlidingNew = true; // our glide: the catcher takes the put-back below as meant (it's never drawn)
        int hiddenBefore = tgx101HiddenBelowEnd(list);
        list.scrollBy(0, -delta); // back where it was (a scroll by dy raises the messages by dy)
        int hiddenAfter = tgx101HiddenBelowEnd(list);
        // in a chat whose messages don't fill the list the scroll stops at the end (an empty chat, 22:33: 717 asked, 130
        // done) — the rest is made up by drawing the list lower, and that goes away on the glide's own curve
        // (2026-12-27) less than zero: a short message under a bar taller than it — the chat goes down, and did so in one
        // frame (34 px); it's drawn higher then and comes down on the same curve
        int shortfall = view != null && hiddenBefore != Integer.MIN_VALUE && hiddenAfter != Integer.MIN_VALUE ? delta - (hiddenAfter - hiddenBefore) : 0;
        if (delta > 0 && shortfall < 0) shortfall = 0;
        // (user 2026-12-12 19:18 «отправил текст и чат опять прыгнул»: a 7-line field, the new message stood over the tall
        // field in the first frame — the put-back didn't show): what the put-back did, to see why
        org.thunderdog.challegram.Tgx101Diag.mark("new message: put back " + delta + " px by " + (view != null ? "the old bottom" : "the newest's top") + ", hidden below the end " + hiddenBefore + " → " + tgx101HiddenBelowEnd(list) + ", pad " + list.getPaddingBottom() + ", h " + list.getHeight() + ", layout " + (list.isComputingLayout() ? "computing" : "idle") + (list.hasPendingAdapterUpdates() ? ", pending updates" : "") + ", items " + manager.getChildCount() + (shortfall != 0 ? ", drawn " + shortfall + " px lower" : ""));
        if (shortfall != 0 && list instanceof org.thunderdog.challegram.v.MessagesRecyclerView) {
          ((org.thunderdog.challegram.v.MessagesRecyclerView) list).tgx101SetSendLift(shortfall);
        }
        final int lift = list instanceof org.thunderdog.challegram.v.MessagesRecyclerView ? shortfall : 0;
        android.view.animation.Interpolator curve;
        int duration;
        // (user 2026-10-22 «прыгает чат при отправке сообщений средней длины», recorded: up 284 px in 70 ms, then back down
        // 175 px): a multi-line field emptied by sending shrinks over 250 ms on a soft curve and lowers the messages with it,
        // while the glide up was done in ~100 ms. Run on the field's own curve and time, the two moves add up to one
        boolean withField = controller.tgx101IsFieldRevealing();
        if (controller.tgx101JustSent()) {
          // (user 2026-11-18 «точно как в оффе», frame by frame next to it): sent from here — the chat goes up at once and
          // stops softly, ~200 ms, on the same clock as the flying words and the emptied field
          curve = org.thunderdog.challegram.ui.MessagesController.tgx101SendCurve();
          duration = (int) org.thunderdog.challegram.ui.MessagesController.TGX101_SEND_DURATION;
        } else if (withField || !controller.tgx101FloatingLook()) {
          // (user 2026-10-24 «написал — довольно резко или быстро», classic field, black box: 200 of 202 px in the first
          // 25 ms): there ~250 ms with a soft start and stop — the field's own curve
          curve = org.thunderdog.challegram.ui.MessagesController.tgx101RevealCurve();
          duration = (int) org.thunderdog.challegram.ui.MessagesController.TGX101_REVEAL_DURATION;
        } else {
          // the floating field keeps its own 160 ms, fast then soft (user 2026-10-24 «раньше всё было нормально и красиво»)
          curve = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP ?
            new android.view.animation.PathInterpolator(.2f, 0f, 0f, 1f) : new android.view.animation.DecelerateInterpolator(1.5f);
          duration = 160;
        }
        if (TGX101_GLIDE_TO_END) {
          // the field's own clock when it shrinks with the send: the two moves add up frame by frame
          tgx101GlideToEnd(delta, lift, curve, duration, withField ? controller.tgx101RevealPlayTime() : 0, withField, MessagesManager.this::tgx101GlideToNewDone);
        } else if (withField) {
          // (user 2026-10-25 «отправка, когда много строк», recorded: the old messages went down 144 px for two frames, then
          // up): the field's shrink lowers the chat from the frame it starts, a smooth scroll starts a frame or two later.
          // Driven by the field's own clock, the two moves add up frame by frame
          final android.animation.ValueAnimator glide = android.animation.ValueAnimator.ofFloat(0f, 1f);
          glide.setDuration(duration);
          glide.setInterpolator(curve);
          final int total = delta;
          final int[] done = {0};
          glide.addUpdateListener(an -> {
            int target = Math.round(total * (float) an.getAnimatedValue());
            if (target != done[0]) {
              list.scrollBy(0, target - done[0]);
              done[0] = target;
            }
          });
          glide.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd (android.animation.Animator animation) {
              tgx101GlideToNewDone();
            }
          });
          glide.start();
          glide.setCurrentPlayTime(Math.min(duration, controller.tgx101RevealPlayTime()));
        } else {
          list.smoothScrollBy(0, delta, curve, duration);
        }
        org.thunderdog.challegram.Tgx101Diag.mark("new message: chat glides up " + delta + " px" + (withField ? " with the field" : ""));
        controller.tgx101TraceMotion("sent");
        if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && !org.thunderdog.challegram.BuildConfig.TGX101_TEST) {
          org.thunderdog.challegram.Tgx101FrameTrace.start(controller.context(), "sent");
        }
        return false;
      }
    });
  }

  private int getExtraScrollSpacing () {
    if (controller.canWriteMessages()) {
      return 0;
    } else {
      return Screen.dp(48f);
    }
  }

  private int calculateOffsetInPixels (View view, int extraPadding) {
    View parentView = (View) view.getParent();
    return parentView.getMeasuredHeight() - parentView.getPaddingBottom() - view.getBottom() + extraPadding;
  }

  @Override
  public void onMessageSendAcknowledged (final long chatId, final long messageId) {
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        int index = adapter.indexOfMessageContainer(messageId);
        if (index != -1 && adapter.getMessage(index).onMessageSendAcknowledged(messageId)) {
          invalidateViewAt(index);
        }
      }
    });
  }

  @Override
  public void onMessagePendingContentChanged (long chatId, long messageId) {
    tdlib.uiExecute(() -> {
      if (loader.getChatId() == chatId) {
        int index = adapter.indexOfMessageContainer(messageId);
        if (index != -1) {
          TGMessage msg = adapter.getItem(index);
          switch (msg.setMessagePendingContentChanged(chatId, messageId)) {
            case TGMessage.MESSAGE_INVALIDATED: {
              invalidateViewAt(index);
              break;
            }
            case TGMessage.MESSAGE_CHANGED: {
              getAdapter().notifyItemChanged(index);
              break;
            }
            case TGMessage.MESSAGE_REPLACE_REQUIRED: {
              TdApi.Message message = msg.getMessage(messageId);
              replaceMessage(msg, index, messageId, message);
              break;
            }
          }
        }
      }
    });
  }

  private void updateReturnToMessageId (long oldMessageId, long newMessageId) {
    if (hasReturnMessage()) {
      int index = ArrayUtils.indexOf(returnToMessageIds, oldMessageId);
      if (tgx101ReturnFromEndId == oldMessageId) tgx101ReturnFromEndId = newMessageId;
      if (index >= 0) {
        this.returnToMessageIds[index] = newMessageId;
        Arrays.sort(this.returnToMessageIds);
        for (int i = 0; returnToStates != null && i < returnToStates.length; i++) {
          if (returnToStates[i].messageId == oldMessageId) {
            returnToStates[i] = returnToStates[i].withMessageId(newMessageId);
          }
        }
        saveScrollPosition();
      }
    }
  }

  private void updateMessageSendSucceeded (TdApi.Message message, long oldMessageId) {
    updateReturnToMessageId(oldMessageId, message.id);
    int index = adapter.indexOfMessageContainer(oldMessageId);
    if (index != -1) {
      TGMessage msg = adapter.getItem(index);
      switch (msg.setSendSucceeded(message, oldMessageId)) {
        case TGMessage.MESSAGE_INVALIDATED: {
          invalidateViewAt(index);
          break;
        }
        case TGMessage.MESSAGE_CHANGED: {
          getAdapter().notifyItemChanged(index);
          break;
        }
        case TGMessage.MESSAGE_REPLACE_REQUIRED: {
          replaceMessage(msg, index, message.id, message);
          break;
        }
      }
      checkPositionInList(msg, index, message.id);
      ThreadInfo messageThread = loader.getMessageThread();
      if (messageThread != null) {
        messageThread.updateReadInbox(message);
      }
      viewMessages(false);
    } else {
      tgx101ShowMissed(message);
    }
  }

  /**
   * TGx101: a message of ours that never came into the open list (what sends it has to show it, and not every sender does:
   * a forward to Saved Messages, a share, a failed video sent again) comes in with its result instead of at the next opening
   */
  private void tgx101ShowMissed (TdApi.Message message) {
    TGMessage bottom = adapter.getBottomMessage();
    if (TD.isScheduled(message) || areScheduled() || inSpecialMode() || loader.canLoadBottom() || loader.isLoading() || bottom == null || bottom.getBiggestId() >= message.id || adapter.indexOfMessageContainer(message.id) != -1) return;
    org.thunderdog.challegram.Tgx101Diag.mark("own message " + message.id + " wasn't in the list — shown now");
    onNewMessage(message);
  }

  private void checkPositionInList (TGMessage msg, int index, long newMessageId) {
    if (true) {
      return;
    }
    ArrayList<TGMessage> items = adapter.getItems();
    if (items != null) {
      items.remove(index);
      int i = Collections.binarySearch(items, msg, this);
      if (i >= 0) {
        items.add(index, msg);
        return;
      }
      int newIndex = i * -1 - 1;
      items.add(index, msg);
      if (newIndex != index) {
        int firstCompletelyVisibleItemPosition = manager.findFirstCompletelyVisibleItemPosition();
        adapter.moveItem(index, newIndex);
        if (firstCompletelyVisibleItemPosition == 0) {
          scrollToPositionWithOffsetImpl(0, 0);
        }
      } else {
        items.add(newIndex, msg);
      }
    }
  }

  @Override
  public int compare (TGMessage o1, TGMessage o2) {
    return Long.compare(o2.getId(), o1.getId());
  }

  private void updateMessageSendFailed (TdApi.Message message, long oldMessageId) {
    updateReturnToMessageId(oldMessageId, message.id);
    int index = adapter.indexOfMessageContainer(oldMessageId);
    if (index != -1 && adapter.getItem(index).setSendFailed(message, oldMessageId)) {
      invalidateViewAt(index);

      ThreadInfo messageThread = loader.getMessageThread();
      if (messageThread != null) {
        messageThread.updateReadInbox(message);
      }
    } else if (index == -1) {
      tgx101ShowMissed(message);
    }
  }

  private void replaceMessage (TGMessage msg, int index, long messageId, TdApi.Message message) {
    switch (msg.removeMessage(messageId)) {
      case TGMessage.REMOVE_COMPLETELY: {
        TGMessage replace = TGMessage.valueOf(this, message, msg.getChat(), msg.messagesController().getMessageThread(), chatAdmins);
        adapter.replaceItem(index, replace);
        break;
      }
      case TGMessage.REMOVE_COMBINATION: {
        // TODO
        Log.w("Warning: message combination breaking is not supported");
        break;
      }
    }
  }

  // TGx101: a tap on a «Hidden by filter» strip — the message (and the rest of its album) takes its place
  public void tgx101ShowFilteredMessage (TGMessage strip) {
    int index = adapter.indexOfMessageContainer(strip.getId());
    if (index == -1) return;
    TdApi.Message[] messages = strip.getAllMessages();
    if (messages == null || messages.length == 0) return;
    TGMessage replace = TGMessage.valueOf(this, messages[0], strip.getChat(), strip.messagesController().getMessageThread(), chatAdmins);
    for (int i = 1; i < messages.length; i++) {
      replace.combineWith(messages[i], true);
    }
    adapter.replaceItem(index, replace);
  }

  private void replaceMessageContent (TGMessage msg, int index, long chatId, long messageId, TdApi.MessageContent content) {
    switch (msg.replaceMessageContent(chatId, messageId, content)) {
      case TGMessage.MESSAGE_INVALIDATED: {
        invalidateViewAt(index);
        break;
      }
      case TGMessage.MESSAGE_CHANGED: {
        getAdapter().notifyItemChanged(index);
        break;
      }
      case TGMessage.MESSAGE_NOT_CHANGED: {
        // Nothing to do
        break;
      }
      case TGMessage.MESSAGE_REPLACE_REQUIRED: {
        TdApi.Message message = msg.getMessage(messageId);
        message.content = content;
        replaceMessage(msg, index, messageId, message);
        break;
      }
    }
  }

  private void updateMessageContent (long chatId, long messageId, TdApi.MessageContent content) {
    controller.onMessageChanged(chatId, messageId, content);
    ArrayList<TGMessage> items = adapter.getItems();
    if (!adapter.isEmpty() && items != null) {
      int index = 0;
      for (TGMessage item : items) {
        replaceMessageContent(item, index, chatId, messageId, content);
        index++;
      }
    }
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread != null) {
      messageThread.updateMessageContent(messageId, content);
    }
  }

  public void updateMessageTranslation (long chatId, long messageId, TdApi.FormattedText translatedText) {
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        controller.onInlineTranslationChanged(chatId, messageId, translatedText);
        ArrayList<TGMessage> items = adapter.getItems();
        if (!adapter.isEmpty() && items != null) {
          for (TGMessage item : items) {
            item.replaceReplyTranslation(chatId, messageId, translatedText);
          }
        }
      }
    });
  }

  private void updateMessageEdited (long messageId, int editDate, @Nullable TdApi.ReplyMarkup replyMarkup) {
    int index = adapter.indexOfMessageContainer(messageId);
    if (index != -1) {
      TGMessage message = adapter.getItem(index);
      switch (message.setMessageEdited(messageId, editDate, replyMarkup)) {
        case TGMessage.MESSAGE_INVALIDATED: {
          invalidateViewAt(index);
          break;
        }
        case TGMessage.MESSAGE_CHANGED: {
          getAdapter().notifyItemChanged(index);
          break;
        }
      }
      message.stopTranslated();
    }
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread != null) {
      messageThread.updateMessageEdited(messageId, editDate, replyMarkup);
    }
  }

  private void updateMessageOpened (long messageId) {
    int index = adapter.indexOfMessageContainer(messageId);
    if (index != -1) {
      adapter.getItem(index).setMessageOpened(messageId);
      invalidateViewAt(index);
    }
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread != null) {
      messageThread.updateMessageOpened(messageId);
    }
  }

  public void updateMessageMentionRead (long messageId) {
    if (closestMentions != null && !closestMentions.isEmpty()) {
      int i = 0;
      for (TdApi.Message message : closestMentions) {
        if (message.id == messageId) {
          closestMentions.remove(i);
          break;
        }
        i++;
      }
    }
    int index = adapter.indexOfMessageContainer(messageId);
    if (index != -1) {
      adapter.getItem(index).readMention(messageId);
      // TODO nothing?
    }
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread != null) {
      messageThread.updateMessageMentionRead(messageId);
    }
  }

  public void updateMessageUnreadReactions (long messageId, @Nullable TdApi.UnreadReaction[] unreadReactions) {
    int index = adapter.indexOfMessageContainer(messageId);
    if (index != -1 && adapter.getItem(index).setMessageUnreadReactions(messageId, unreadReactions)) {
      invalidateViewAt(index);
      viewMessages(false);
    }
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread != null) {
      messageThread.updateMessageUnreadReactions(messageId, unreadReactions);
    }
  }

  public void updateMessageInteractionInfo (long messageId, @Nullable TdApi.MessageInteractionInfo interactionInfo) {
    int index = adapter.indexOfMessageContainer(messageId);
    if (index != -1 && adapter.getItem(index).setMessageInteractionInfo(messageId, interactionInfo)) {
      invalidateViewAt(index);
    }
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread != null) {
      messageThread.updateMessageInteractionInfo(messageId, interactionInfo);
    }
  }

  public void updateMessageIsPinned (long messageId, boolean isPinned) {
    int index = adapter.indexOfMessageContainer(messageId);
    if (index != -1 && adapter.getItem(index).setIsPinned(messageId, isPinned)) {
      invalidateViewAt(index);
    }
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread != null) {
      messageThread.updateMessageIsPinned(messageId, isPinned);
    }
  }

  private void handleMessageChange (TGMessage msg, int index, long messageId, @TGMessage.MessageChangeType int changeType) {
    switch (changeType) {
      case TGMessage.MESSAGE_INVALIDATED: {
        invalidateViewAt(index);
        break;
      }
      case TGMessage.MESSAGE_CHANGED: {
        getAdapter().notifyItemChanged(index);
        break;
      }
      case TGMessage.MESSAGE_NOT_CHANGED: {
        // Nothing to do
        break;
      }
      case TGMessage.MESSAGE_REPLACE_REQUIRED: {
        TdApi.Message message = msg.getMessage(messageId);
        replaceMessage(msg, index, messageId, message);
        break;
      }
    }
  }

  public void updateMessagesDeleted (long chatId, long[] messageIds) {
    controller.removeReply(chatId, messageIds);
    controller.onMessagesDeleted(chatId, messageIds);

    int removedCount = 0;
    int removedUnreadCount = 0;
    int selectedCount = controller.getSelectedMessageCount();
    boolean unselectedSomeMessages = false;

    TdApi.Chat chat = tdlib.chatStrict(chatId);
    ThreadInfo messageThread = loader.getMessageThread();
    long lastReadInboxMessageId = messageThread != null ? messageThread.getLastReadInboxMessageId() : controller.tgx101LastReadInbox(chat);

    // (user 2026-10-30, recording 09:50 «как в другом клиенте — аккуратно растворяется»): an album losing one picture was
    // laid out again at once, the pictures jumping. Its old look is photographed first and dissolves over the new one
    if (manager != null) {
      for (int i = 0; i < manager.getChildCount(); i++) {
        View view = manager.getChildAt(i);
        TGMessage shown = view instanceof MessageProvider ? ((MessageProvider) view).getMessage() : null;
        if (shown == null || shown.getCombinedMessageCount() < 2) continue;
        int leaving = 0;
        for (long messageId : messageIds) if (shown.isDescendantOrSelf(messageId)) leaving++;
        // the whole album leaving is the usual squash; only one that stays, smaller, dissolves
        if (leaving > 0 && leaving < shown.getCombinedMessageCount()) controller.tgx101TakeChangingAlbum(view);
      }
    }

    tgx101RememberFailedLeaving(messageIds);
    // «Without animation»: the rows stand at their new places at once, as in the original app
    final java.util.IdentityHashMap<TGMessage, Integer> tgx101Places = MessagesController.tgx101PlainDelete() ? null : tgx101TakePlaces();

    int tgx101RemovedRows = 0;
    int index = 0;
    main: while (index < adapter.getMessageCount()) {
      TGMessage item = adapter.getMessage(index);

      for (long messageId : messageIds) {
        switch (item.removeMessage(messageId)) {
          case TGMessage.REMOVE_NOTHING: {
            @TGMessage.MessageChangeType int changeType = item.removeMessagePreview(chatId, messageId);
            if (changeType != TGMessage.MESSAGE_NOT_CHANGED) {
              handleMessageChange(item, index, messageId, changeType);
            }
            break;
          }
          case TGMessage.REMOVE_COMBINATION: {
            if (controller.unselectMessage(messageId, item)) {
              selectedCount--;
              unselectedSomeMessages = true;
            }
            if (!item.isOutgoing() && messageId > lastReadInboxMessageId) {
              removedUnreadCount++;
            }
            if (++removedCount == messageIds.length) {
              break main;
            } else {
              continue main;
            }
          }
          case TGMessage.REMOVE_COMPLETELY: {
            // TGx101: cubes, before it leaves. (user 2026-10-24 «удаляю много — анимации нет, просто исчезают»): the list
            // still holds the old positions until it's laid out again — every message already taken out above shifts the
            // index by one; looking up the bare index found nothing (or the wrong row) after the first
            controller.tgx101TakeLeavingMessage(manager.findViewByPosition(index + tgx101RemovedRows));
            tgx101RemovedRows++;
            TGMessage removed = adapter.removeItem(index);
            if (controller.unselectMessage(messageId, removed)) {
              selectedCount--;
              unselectedSomeMessages = true;
            }
            if (!item.isOutgoing() && messageId > lastReadInboxMessageId) {
              removedUnreadCount++;
            }
            if (++removedCount == messageIds.length) {
              break main;
            } else {
              continue main;
            }
          }
        }
      }

      index++;
    }

    controller.tgx101LaunchDust(); // TGx101: the messages photographed above turn to dust together
    if (tgx101RemovedRows > 0 && tgx101Places != null) tgx101GlideFromPlaces(tgx101Places);

    if (unselectedSomeMessages) {
      if (selectedCount == 0) {
        controller.closeSelectMode();
      } else {
        controller.setSelectedCount(selectedCount);
      }
    }

    if (removedCount > 0) {
      int messageCount = adapter.getMessageCount();
      if (messageCount == 0) {
        if (loader.canLoadTop() || loader.canLoadBottom()) {
          controller.reloadData();
        } else {
          clear();
        }
      } else if (messageCount == 1 && adapter.getMessage(0) instanceof TGMessageBotInfo) {
        rebuildFirstItem(false, false);
        controller.showActionBotButton();
      }
    }
    if (messageThread != null) {
      if (areScheduled()) {
        messageThread.updateMessagesDeleted(messageIds, /* removedCount */ 0, /* removedUnreadCount */ 0);
      } else {
        messageThread.updateMessagesDeleted(messageIds, removedCount, removedUnreadCount);
      }
    }
  }

  public void updateChatReadOutbox (long lastReadOutboxMessageId) {
    TGMessage item, prevItem = null;
    for (int i = adapter.getMessageCount() - 1; i >= 0; i--) {
      item = adapter.getMessage(i);
      if (item.isOutgoing() && item.updateUnread(lastReadOutboxMessageId, prevItem)) {
        invalidateViewAt(i);
      }
      prevItem = item;
    }
  }

  // Collectors

  public MediaStack collectMedias (final long fromMessageId, final boolean isSponsored, @Nullable TdApi.SearchMessagesFilter filter) {
    ArrayList<TGMessage> items = adapter.getItems();
    if (items == null) {
      return null;
    }

    final ArrayList<MediaItem> result = new ArrayList<>();

    AtomicBoolean found = new AtomicBoolean();
    AtomicInteger addedAfter = new AtomicInteger();

    RunnableData<MediaItem> addItem = item -> {
      if (item != null) {
        result.add(0, item);
        if (found.get()) {
          addedAfter.incrementAndGet();
        }
      }
    };
    RunnableData<TdApi.Message> callback = message -> {
      if (Td.isSecret(message.content))
        return;
      boolean matchesFilter = filter == null || Td.matchesFilter(message, filter);
      MediaItem item = matchesFilter ? MediaItem.valueOf(controller.context(), tdlib, message) : null;
      if (item != null) {
        addItem.runWithData(item);
        if (message.id == fromMessageId) {
          found.set(true);
        }
      }
    };

    for (TGMessage parsedMessage : items) {
      if (parsedMessage.isSponsoredMessage() != isSponsored) {
        continue;
      }
      if (!isSponsored) {
        parsedMessage.iterate(callback, true);
        continue;
      }
      if (Td.matchesFilter(parsedMessage.getMessage(), filter)) {
        MediaItem item = MediaItem.valueOf(controller.context(), tdlib, parsedMessage.getChatId(), parsedMessage.getSponsoredMessage());
        if (item != null) {
          addItem.runWithData(item);
          if (parsedMessage.getId() == fromMessageId) {
            found.set(true);
          }
        }
      }
    }

    if (!found.get()) {
      return null;
    }

    MediaStack stack;
    stack = new MediaStack(controller.context(), tdlib);
    stack.set(addedAfter.get(), result);
    stack.setReverseModeHint(false);
    stack.setForceThumbsHint(false);

    return stack;
  }

  // Reading messages

  private boolean parentPaused, parentFocused, parentHidden;

  public void setParentHidden (boolean isHidden) {
    if (this.parentHidden != isHidden) {
      this.parentHidden = isHidden;
      checkFocus();
    }
  }

  public void setParentFocused (boolean isFocused) {
    if (this.parentFocused != isFocused) {
      this.parentFocused = isFocused;
      checkFocus();
    }
  }

  public void setParentPaused (boolean isPaused) {
    if (this.parentPaused != isPaused) {
      this.parentPaused = isPaused;
      checkFocus();
    }
  }

  private void checkFocus () {
    boolean passcodeShowing = controller.context().isPasscodeShowing();
    if (Log.isEnabled(Log.TAG_MESSAGES_LOADER)) {
      Log.i(Log.TAG_MESSAGES_LOADER, "MessagesManager checkFocus parentFocused:%b, parentPaused:%b, isFocused:%b, passcodeShowing:%b", parentFocused, parentPaused, isFocused, passcodeShowing);
    }
    setFocused(parentFocused && !parentPaused && !passcodeShowing);
  }

  public boolean needRemoveDuplicates () {
    switch (loader.getSpecialMode()) {
      case MessagesLoader.SPECIAL_MODE_EVENT_LOG:
      case MessagesLoader.SPECIAL_MODE_RESTRICTED:
        return false;
    }
    return true;
  }

  public boolean needSort () {
    return loader.getSpecialMode() == MessagesLoader.SPECIAL_MODE_SCHEDULED;
  }

  @Override
  public void onPasscodeShowing (BaseActivity context, boolean isShowing) {
    checkFocus();
  }

  private boolean isFocused;

  private void setFocused (boolean isFocused) {
    if (this.isFocused != isFocused) {
      if (Log.isEnabled(Log.TAG_MESSAGES_LOADER)) {
        Log.i(Log.TAG_MESSAGES_LOADER, "MessagesManager isFocused -> %b", isFocused);
      }
      this.isFocused = isFocused;
      if (loader.getMessageTopicId() instanceof TdApi.MessageTopicForum) { // reads are sent only while focused
        org.thunderdog.challegram.Tgx101Diag.mark("topic screen: " + (isFocused ? "focused — reads go out" : "not focused — no reads") + ", source " + loader.messageSource().getClass().getSimpleName());
      }
      if (isFocused) {
        this.isFocused = true;
        onFocus();
      } else {
        // The position is saved while the chat is still focused
        onBlur();
        this.isFocused = false;
      }
    }
  }

  private boolean hasVisibleProtectedContent;

  public boolean hasVisibleProtectedContent () {
    return hasVisibleProtectedContent;
  }

  private void setHasVisibleProtectedContent (boolean hasProtectedContent) {
    if (this.hasVisibleProtectedContent != hasProtectedContent) {
      this.hasVisibleProtectedContent = hasProtectedContent;
      controller.context().checkDisallowScreenshots();
    }
  }

  private boolean isHeaderVisible;

  public boolean isHeaderVisible () {
    return isHeaderVisible;
  }

  public void setHeaderVisible (boolean headerVisible) {
    if (this.isHeaderVisible != headerVisible) {
      this.isHeaderVisible = headerVisible;
      TGMessage message = adapter.getMessage(getActiveMessageCount() - 1);
      if (message != null) {
        message.updateDate();
        controller.getMessagesView().invalidate();
      }
    }
  }

  public boolean isFocused () {
    return isFocused;
  }

  private void onBlur () {
    saveScrollPosition();
  }

  public boolean readMessagesDisabled () {
    return controller.isInForceTouchMode() || Settings.instance().dontReadMessages();
  }

  private boolean canRead () {
    return !(inSpecialMode() || readMessagesDisabled());
  }

  // TGx101 (user's log 2026-10-12 19:11 «каналы всё равно прыгают»): the restore scrolls to an INDEX, and newer
  // posts loaded right after it (before the layout) were inserted below — the index then meant a newer post, the
  // channel opened further down and that was saved. For a moment after the restore, every insert re-aims at the post
  private long tgx101RestoreMessageId;
  private int tgx101RestoreOffset;
  private long tgx101RestoreUntil;
  private boolean tgx101RestoreObserver;

  private void tgx101HoldRestore (long messageId, int offset) {
    tgx101RestoreMessageId = messageId;
    tgx101RestoreOffset = offset;
    tgx101RestoreUntil = android.os.SystemClock.uptimeMillis() + 1500;
    if (!tgx101RestoreObserver) {
      tgx101RestoreObserver = true;
      adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
        @Override
        public void onItemRangeInserted (int positionStart, int itemCount) {
          tgx101ReaimRestore();
        }

        @Override
        public void onItemRangeRemoved (int positionStart, int itemCount) {
          tgx101ReaimRestore();
        }
      });
    }
    RecyclerView list = controller.getMessagesView();
    if (!tgx101RestoreTouchWatch && list != null) {
      // (user's video 2026-12-16 17:06: a chat opened on its place, the list flung up 0.7 s later — 0.2 s after the fling
      // the older page came, and the hold pulled the list back 1 200 px in one frame): the user's finger on the list ends
      // the hold — it was checked only while the finger was still down, and a fling outlives it
      tgx101RestoreTouchWatch = true;
      list.addOnScrollListener(new RecyclerView.OnScrollListener() {
        @Override
        public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
          if (newState == RecyclerView.SCROLL_STATE_DRAGGING && tgx101RestoreMessageId != 0) {
            tgx101RestoreMessageId = 0;
            org.thunderdog.challegram.Tgx101Diag.mark("scroll restore hold: dropped by the finger");
          }
        }
      });
    }
  }

  private boolean tgx101RestoreTouchWatch;

  /**
   * TGx101 (group 2026-12-15 14:20, journal: the arrow tapped 1.2 s after opening a chat on its remembered place reloaded
   * the chat from the end, and the hold — still on for 1.5 s — pulled the list back to that place as the newest came in;
   * the arrow then hid, the end 18 000 px away): any jump of ours (the arrow, a reply, a reload) ends the hold
   */
  private void tgx101DropRestoreHold () {
    if (tgx101RestoreMessageId != 0) {
      tgx101RestoreMessageId = 0;
      org.thunderdog.challegram.Tgx101Diag.mark("scroll restore hold: dropped by a jump");
    }
  }

  /** A saved position was just restored and is still being held while pages load in around it */
  public boolean tgx101IsRestoringPosition () {
    return tgx101RestoreMessageId != 0 && android.os.SystemClock.uptimeMillis() <= tgx101RestoreUntil;
  }

  private void tgx101ReaimRestore () {
    if (tgx101RestoreMessageId == 0) return;
    RecyclerView list = controller.getMessagesView();
    if (android.os.SystemClock.uptimeMillis() > tgx101RestoreUntil || (list != null && list.getScrollState() == RecyclerView.SCROLL_STATE_DRAGGING)) {
      tgx101RestoreMessageId = 0;
      return;
    }
    int index = adapter.indexOfMessageContainer(tgx101RestoreMessageId);
    if (index == -1) return;
    // (user's video 2026-12-16 17:06, «это уже фиксил»): the hold is for pages that come BEFORE the list is laid out on the
    // restored post — then the restore's index would mean another post. Once that post stands on screen the list keeps it
    // itself through any insert; re-aiming then only pulled the list back to the place it opened on, wherever it was moved
    // since. So the hold ends at the first page that comes after the post is on screen
    boolean onScreen = false;
    if (list != null) {
      for (int i = 0; i < list.getChildCount() && !onScreen; i++) {
        View child = list.getChildAt(i);
        MessageView view = child instanceof MessageView ? (MessageView) child : child instanceof MessageViewGroup ? ((MessageViewGroup) child).getMessageView() : null;
        TGMessage shown = view != null ? view.getMessage() : null;
        onScreen = shown != null && shown.isDescendantOrSelf(tgx101RestoreMessageId);
      }
    }
    if (onScreen) {
      tgx101RestoreMessageId = 0;
      org.thunderdog.challegram.Tgx101Diag.mark("scroll restore hold: done, the post is on screen");
      return;
    }
    manager.scrollToPositionWithOffset(index, tgx101RestoreOffset);
  }

  /**
   * (2026-12-22) the place was saved as the glide began, with the new message still under the field, and never again: the
   * app closed after a sent voice opened the chat with that voice hidden behind the field
   */
  private void tgx101GlideToNewDone () {
    tgx101GlidingNew = false;
    tgx101SaveScrollPositionLater();
  }

  private boolean tgx101SavePosted;

  private void tgx101SaveScrollPositionLater () {
    RecyclerView view = controller.getMessagesView();
    if (view != null && (view.isLayoutRequested() || view.hasPendingAdapterUpdates())) {
      if (!tgx101SavePosted) { tgx101SavePosted = true; view.postDelayed(() -> { tgx101SavePosted = false; tgx101SaveScrollPositionLater(); }, 50); }
      return;
    }
    saveScrollPosition();
  }

  private void saveScrollPosition () {
    if (!canRead()) {
      return;
    }

    if (!isFocused) {
      return;
    }

    // TGx101 (user's video + log 2026-10-12 19:07 «при каждом заходе в канал посты меняются»): right after the restore,
    // history pages arriving above/below saved the position 10–15 times from a list not laid out yet (stale first
    // item) — every visit then opened 20–30 posts further. Only a laid-out list is saved
    RecyclerView tgx101View = controller.getMessagesView();
    if (tgx101View != null && (tgx101View.isLayoutRequested() || tgx101View.hasPendingAdapterUpdates() || tgx101View.isComputingLayout())) {
      tgx101View.post(this::tgx101SaveScrollPositionLater);
      return;
    }

    int firstVisibleItemPosition = manager.findFirstVisibleItemPosition();
    int lastVisibleItemPosition = manager.findLastVisibleItemPosition();

    int overlayHeight = getExtraScrollSpacing();
    if (firstVisibleItemPosition != RecyclerView.NO_POSITION) {
      while (firstVisibleItemPosition != lastVisibleItemPosition) {
        View view = manager.findViewByPosition(firstVisibleItemPosition);
        if (view == null) {
          break;
        }
        int top = calculateOffsetInPixels(view, 0) + view.getMeasuredHeight();
        if (overlayHeight == 0 || top > overlayHeight) {
          TGMessage message = adapter.getMessage(firstVisibleItemPosition);
          if (message == null || !message.isSponsoredMessage() || (firstVisibleItemPosition == 0 && !loader.canLoadBottom())) {
            break;
          }
        }
        firstVisibleItemPosition++;
      }
    }

    long scrollChatId = 0;
    long scrollMessageId = 0, scrollMessageChatId = 0;
    long[] returnToMessageIds = this.returnToMessageIds;
    long[] scrollMessageOtherIds = null;
    int scrollOffsetInPixels = 0;
    boolean readFully = false;
    long topEndMessageId = 0;
    long tgx101FollowId = 0, tgx101FollowChatId = 0;

    TGMessage message = adapter.getMessage(firstVisibleItemPosition);

    if (firstVisibleItemPosition != RecyclerView.NO_POSITION && MessagesHolder.isMessageType(adapter.getItemViewType(firstVisibleItemPosition))) {
      boolean isBottomSponsored = adapter.getBottomMessage() != null && adapter.getBottomMessage().isSponsoredMessage() && adapter.getMessageCount() > 1;

      ThreadInfo threadInfo = loader.getMessageThread();
      if (message != null && message.getChatId() != 0) {
        scrollMessageChatId = message.getChatId();
        scrollMessageId = message.getBiggestId();
        scrollMessageOtherIds = message.getOtherMessageIds(scrollMessageId);
        scrollChatId = message.getChatId();
        // (group 2026-11-29 15:24 «в супергруппах закреп не возвращается назад, когда вниз чата переходишь»): at the very
        // bottom the place below is cleared (nothing to keep), and in supergroups a sponsored message stands there —
        // the pinned row then never heard where the chat stood. It follows the message seen, the newest past an ad
        tgx101FollowId = message.isSponsoredMessage() ? Long.MAX_VALUE : scrollMessageId;
        tgx101FollowChatId = scrollMessageChatId;
        if (threadInfo != null) {
          readFully = scrollChatId == loader.getChatId() && threadInfo.getLastMessageId() == scrollMessageId;
        } else {
          TdApi.Chat chat = tdlib.chat(scrollChatId);
          long tgx101Last = controller.tgx101TopicLastMessageId(scrollChatId);
          readFully = tgx101Last != 0 ? tgx101Last == scrollMessageId : chat != null && chat.lastMessage != null && chat.lastMessage.id == scrollMessageId;
        }
        View view = manager.findViewByPosition(firstVisibleItemPosition);
        if (view != null && view.getParent() != null) {
          scrollOffsetInPixels = calculateOffsetInPixels(view, message.getExtraPadding());
        }
        TdApi.Chat tgx101Chat = threadInfo == null ? tdlib.chat(scrollChatId) : null;
        final View bottomView = manager.findViewByPosition(isBottomSponsored ? 1 : 0);
        final boolean isAtEnd = bottomView != null && bottomView.getParent() != null &&
          calculateOffsetInPixels(bottomView, 0) >= 0 && !loader.canLoadBottom();
        if (isAtEnd && !hasReturnMessage()) {
          scrollMessageId = scrollMessageChatId = scrollOffsetInPixels = 0;
          scrollMessageOtherIds = null;
        } else if (tgx101Chat != null && controller.tgx101HasUnread(tgx101Chat) && !message.isOutgoing() && scrollMessageId > controller.tgx101LastReadInbox(tgx101Chat)) {
          // TGx101 (user 2026-11-17, as the official app): left standing on messages not read yet — no place is kept,
          // the chat opens on the first unread one next time
          org.thunderdog.challegram.Tgx101Diag.mark("scroll: left on unread messages — no place kept, next time on the first unread");
          scrollMessageId = scrollMessageChatId = 0;
          scrollMessageOtherIds = null;
          readFully = true;
        } else if (isBottomSponsored) {
          if (message.isSponsoredMessage()) {
            // the bottom VISIBLE message is sponsored - no need to save that data
            scrollMessageId = scrollMessageChatId = scrollOffsetInPixels = 0;
            scrollMessageOtherIds = null;
            readFully = true;
          }
        }
      }

      //if (adapter.getBottomMessage())
    } else if (isTotallyEmpty()) {
      scrollChatId = loader != null ? loader.getChatId() : 0;
    } else {
      return;
    }

    if (!loader.canLoadTop()) {
      TGMessage topMessage = adapter.getMessage(getActiveMessageCount() - 1);
      if (topMessage != null && topMessage.getChatId() == loader.getChatId()) {
        topEndMessageId = topMessage.getSmallestId();
      }
    }

    if (scrollChatId != 0) {
      final int accountId = tdlib.id();
      final long chatId = loader.getChatId();
      final TdApi.MessageTopic topicId = loader.getMessageTopicId();
      Settings.SavedMessageId savedMessageId = new Settings.SavedMessageId(
        new MessageId(scrollMessageChatId, scrollMessageId, scrollMessageOtherIds),
        scrollOffsetInPixels,
        returnToMessageIds,
        readFully, topEndMessageId,
        findVisibleStates(),
        returnToStates
      );
      Settings.instance().setScrollMessageId(accountId,
        chatId, topicId,
        savedMessageId
      );
      // TGx101 diag (user's video 2026-10-12 19:01 «при каждом заходе в канал посты меняются»)
      RecyclerView tgx101List = controller.getMessagesView();
      org.thunderdog.challegram.Tgx101Diag.mark("scroll saved: msg " + (scrollMessageId >> 20) + " offset " + scrollOffsetInPixels + " readFully " + readFully + ", list padding " + (tgx101List != null ? tgx101List.getPaddingBottom() : -1) + ", height " + (tgx101List != null ? tgx101List.getHeight() : -1) + ", first " + firstVisibleItemPosition + ", overlay " + overlayHeight);
      if (Config.ENABLE_TEST_HOOKS) {
        // Builds of tests: checks count the saves while a message changes its height
        android.util.Log.i("ScrollPosition", "saved " + chatId);
      }

      if (pinnedMessages != null && chatId == scrollMessageChatId) {
        pinnedMessages.ensureMessageAvailability(scrollMessageId);
      }
      if (pinnedMessages != null && tgx101FollowId != 0 && chatId == tgx101FollowChatId) {
        controller.tgx101PinnedFollow(tgx101FollowId);
      }
    }
  }

  private @Nullable Settings.MessageState[] findVisibleStates () {
    // Of messages on the screen, so that the chat opens with them as they are, e.g. at the same
    // height when a code block wraps its lines
    final int first = manager.findFirstVisibleItemPosition();
    final int last = manager.findLastVisibleItemPosition();
    ArrayList<Settings.MessageState> states = null;
    for (int i = first; first != RecyclerView.NO_POSITION && i <= last; i++) {
      final TGMessage message = adapter.getMessage(i);
      final Settings.MessageState state =
        message != null ? findState(message, message.getId(), 0, false) : null;
      if (state != null) {
        if (states == null) {
          states = new ArrayList<>();
        }
        states.add(state);
      }
    }
    return states != null ? states.toArray(new Settings.MessageState[0]) : null;
  }

  private @Nullable Settings.MessageState findState (
    TGMessage message,
    long messageId,
    int offsetPixels,
    boolean hasPosition
  ) {
    // States that a user left, or null without them unless the position is kept
    final int[] blocks = message.getSwitchedBlocks();
    final int[] resize = messageResize.getKeptChange(message);
    if (blocks == null && resize == null && !hasPosition) {
      return null;
    }
    return new Settings.MessageState(
      messageId,
      message.isDescendantOrSelf(messageId) ? message.getEditDate() : 0,
      offsetPixels,
      blocks,
      resize
    );
  }

  @AnyThread
  @Nullable Settings.MessageState[] findKeptStates () {
    // Kept with the position of the chat, for the messages that it loads first
    final Settings.SavedMessageId saved = isEventLog() ? null : Settings.instance()
      .getScrollMessageId(tdlib.id(), loader.getChatId(), loader.getMessageTopicId());
    return saved != null ? saved.states : null;
  }

  @AnyThread
  @Nullable Settings.MessageState findKeptState (
    TGMessage message,
    @Nullable Settings.MessageState[] states
  ) {
    // A message of a basic group of the history of a supergroup may have the same id
    if (message.getChatId() != loader.getChatId()) {
      return null;
    }
    final Settings.MessageState returnState = this.returnState;
    Settings.MessageState state = Settings.MessageState.find(states, message.getId());
    if (returnState != null && message.isDescendantOrSelf(returnState.messageId)) {
      state = returnState;
    }
    // The newest edit of an album, whose caption may be on another message than this id
    return state != null && message.isDescendantOrSelf(state.messageId) &&
      message.getEditDate() == state.editDate ? state : null;
  }

  private void restoreChanges (List<TGMessage> items) {
    // Blocks are restored by the loader before the layout of the messages
    final Settings.MessageState[] states = findKeptStates();
    for (TGMessage message : items) {
      final Settings.MessageState state = findKeptState(message, states);
      if (state != null && state.resize != null) {
        messageResize.restoreChange(message, state.resize);
      }
    }
  }

  public void onMissedMessagesHintReceived () {
    loader.setCanLoadBottom();
    onCanLoadMoreBottomChanged();
  }

  private void onFocus () {
    viewMessages(false);
    saveScrollPosition();
    checkSponsoredMessages();
  }

  // Highlight message id

  public static final int HIGHLIGHT_MODE_WITHOUT_HIGHLIGHT = -2;
  public static final int HIGHLIGHT_MODE_START  = -1;
  public static final int HIGHLIGHT_MODE_NONE   = 0;
  // TGx101 (user 2026-10-05): a message opened from a system notification is not flashed (only reply jumps are)
  private static long tgx101NoFlashMessageId, tgx101NoFlashUntil;

  public static void tgx101SkipFlashOnce (long messageId) {
    tgx101NoFlashMessageId = messageId;
    tgx101NoFlashUntil = android.os.SystemClock.uptimeMillis() + 5000;
  }

  // user 2026-10-07 11:0x «выделение волной происходит только когда переходишь к ответу, больше ни в каких случаях»:
  // the flash + wave is allowed only for the message a reply quote was tapped for (search, links, pinned — no flash)
  private static long tgx101ReplyJumpMessageId, tgx101ReplyJumpUntil;

  public static void tgx101AllowFlashOnce (long messageId) {
    tgx101ReplyJumpMessageId = messageId;
    tgx101ReplyJumpUntil = android.os.SystemClock.uptimeMillis() + 5000;
  }

  private static long tgx101QuoteMessageId;
  private static String tgx101QuoteText;
  private static int tgx101QuotePosition;

  public static void tgx101SetQuoteJump (long messageId, @Nullable String text, int position) {
    tgx101QuoteMessageId = text != null ? messageId : 0;
    tgx101QuoteText = text;
    tgx101QuotePosition = position;
  }

  /** the quoted words light up inside the bubble the reply leads to (once — the next jump has its own) */
  static void tgx101ApplyQuote (TGMessage msg, long messageId) {
    boolean quote = tgx101QuoteMessageId != 0 && tgx101QuoteMessageId == messageId;
    msg.tgx101SetHighlightedQuote(quote ? tgx101QuoteText : null, tgx101QuotePosition);
    if (quote) org.thunderdog.challegram.Tgx101Diag.mark("jump: the quote lights up in the message (" + tgx101QuoteText.length() + " letters)");
    tgx101QuoteMessageId = 0;
  }

  public static boolean tgx101FlashAllowed (long messageId) {
    return messageId != 0 && messageId == tgx101ReplyJumpMessageId && android.os.SystemClock.uptimeMillis() < tgx101ReplyJumpUntil && !tgx101SkipFlash(messageId);
  }

  public static boolean tgx101SkipFlash (long messageId) {
    return messageId != 0 && messageId == tgx101NoFlashMessageId && android.os.SystemClock.uptimeMillis() < tgx101NoFlashUntil;
  }

  public static final int HIGHLIGHT_MODE_NORMAL = 1;
  public static final int HIGHLIGHT_MODE_UNREAD = 2;
  public static final int HIGHLIGHT_MODE_POSITION_RESTORE = 3;
  public static final int HIGHLIGHT_MODE_UNREAD_NEXT = 4;
  public static final int HIGHLIGHT_MODE_NORMAL_NEXT = 5;

  private MessageId highlightMessageId;
  private int highlightMode;
  public void setHighlightMessageId (MessageId messageId, int highlightMode) {
    this.highlightMessageId = messageId;
    this.highlightMode = highlightMode;
  }

  // Empty text

  public void setEmptyText (TextView view, boolean isLoaded) {
    if (loader.getSpecialMode() == MessagesLoader.SPECIAL_MODE_RESTRICTED) {
      String restrictionText = Lang.getRestrictionText(tdlib.chatRestriction(loader.getChatId()));
      if (!StringUtils.isEmpty(restrictionText)) {
        view.setText(restrictionText);
        return;
      }
    }
    if (!isEventLog()) {
      // TGx101 (user 2026-12-25 «пишет „здесь пока ничего нет“, не знаю, что это значит»): a channel's direct messages say what they are for
      view.setText(Lang.getString(!isLoaded ? R.string.LoadingMessages : tdlib.isDirectMessagesChat(loader.getChatId()) ? R.string.Tgx101DirectEmpty : R.string.NoMessages));
      return;
    }

    if (!isLoaded) {
      view.setText(Lang.getString(R.string.LoadingActions));
      return;
    }

    if (StringUtils.isEmpty(eventLogQuery) && eventLogUserIds == null && eventLogFilters == null) {
      view.setText(Strings.replaceBoldTokens(Lang.getString(isChannel() ? R.string.EventLogEmptyChannel : R.string.EventLogEmpty)));
    } else if (StringUtils.isEmpty(eventLogQuery)) {
      view.setText(Strings.replaceBoldTokens(Lang.getString(R.string.EventLogEmptySearch)));
    } else {
      view.setText(Lang.getStringBold(R.string.EventLogEmptyTextSearch, eventLogQuery));
    }
  }

  // Mentions

  private ArrayList<TdApi.Message> closestMentions;
  private CancellableResultHandler mentionsHandler;

  public int getMinimumDate () {
    if (!loader.canLoadTop()) {
      TGMessage msg = adapter.getTopMessage();
      if (msg != null) {
        return msg.getDate();
      }
    }
    return -1;
  }

  public int getMaximumDate () {
    if (!loader.canLoadBottom()) {
      TGMessage msg = adapter.getBottomMessage();
      if (msg != null) {
        return msg.getDate();
      }
    }
    return -1;
  }

  private long tgx101MentionsSentAt;

  public void scrollToNextMention () {
    org.thunderdog.challegram.Tgx101Diag.mark("mention button: closest " + (closestMentions != null ? closestMentions.size() : -1) + ", request pending " + (mentionsHandler != null) + ", last viewed " + lastViewedMentionMessageId);
    if (closestMentions != null && !closestMentions.isEmpty()) {
      TdApi.Message message = closestMentions.remove(0);
      highlightMessage(new MessageId(message.chatId, message.id), HIGHLIGHT_MODE_NORMAL, null, true);
      return;
    }
    // TGx101 (user 2026-10-08 19:18 «кнопка @ не сработала», five taps, nothing): a request that never came back blocked
    // every next tap — after 3 s a new tap asks again
    if (mentionsHandler != null && android.os.SystemClock.uptimeMillis() - tgx101MentionsSentAt < 3000) {
      return;
    }
    if (mentionsHandler != null) {
      mentionsHandler.cancel();
      mentionsHandler = null;
    }
    final long fromMessageId;
    if (lastViewedMentionMessageId != 0) {
      fromMessageId = lastViewedMentionMessageId;
    } else {
      TGMessage message = adapter.getTopMessage();
      if (message == null) {
        return;
      }
      fromMessageId = message.getBiggestId();
    }
    final long chatId = loader.getChatId();
    final TdApi.MessageTopic topicId = loader.getTopicId();
    final AtomicBoolean isRetry = new AtomicBoolean();
    mentionsHandler = new CancellableResultHandler() {
      @Override
      public void processResult (final TdApi.Object object) {
        if (object.getConstructor() == TdApi.FoundChatMessages.CONSTRUCTOR) {
          TdApi.FoundChatMessages messages = (TdApi.FoundChatMessages) object;
          org.thunderdog.challegram.Tgx101Diag.mark("mention button: found " + messages.messages.length + " of " + messages.totalCount + (isRetry.get() ? " (retry)" : ""));
          // TGx101: nothing after the top loaded message (the mention is older, or the list was scrolled) — look again
          // from the newest one instead of doing nothing
          if (messages.messages.length == 0 && !isRetry.getAndSet(true)) {
            tdlib.client().send(new TdApi.SearchChatMessages(chatId, topicId, null, null, 0, 0, 10, new TdApi.SearchMessagesFilterUnreadMention()), this);
          } else {
            setMentions(this, messages, isRetry.get() ? 0 : fromMessageId);
          }
        } else {
          setMentions(this, null, fromMessageId);
        }
      }
    };
    tgx101MentionsSentAt = android.os.SystemClock.uptimeMillis();
    tdlib.client().send(new TdApi.SearchChatMessages(chatId, topicId, null, null, fromMessageId, -9, 10, new TdApi.SearchMessagesFilterUnreadMention()), mentionsHandler);
  }

  private void setMentions (final CancellableResultHandler handler, final TdApi.FoundChatMessages messages, final long fromMessageId) {
    tdlib.ui().post(() -> {
      if (handler == mentionsHandler) {
        mentionsHandler = null;
        if (messages != null && messages.messages.length > 0) {
          setMentionsImpl(messages.messages, fromMessageId);
        }
      }
    });
  }

  private void setMentionsImpl (final TdApi.Message[] messages, final long fromMessageId) {
    ArrayList<TdApi.Message> mentions = new ArrayList<>(messages.length);
    Collections.addAll(mentions, messages);
    this.closestMentions = mentions;
    if (!mentions.isEmpty()) {
      scrollToNextMention();
    }
  }



  // Reactions

  private ArrayList<TdApi.Message> closestUnreadReactions;
  private CancellableResultHandler reactionsHandler;
  private long lastViewedReactionMessageId = 0;
  private Runnable messageViewer;

  private void setUnreadReactions (final CancellableResultHandler handler, final TdApi.FoundChatMessages messages, final long fromMessageId) {
    tdlib.ui().post(() -> {
      if (handler == reactionsHandler) {
        reactionsHandler = null;
        if (messages != null && messages.messages.length > 0) {
          setUnreadReactionsImpl(messages.messages, fromMessageId);
        }
      }
    });
  }

  private void setUnreadReactionsImpl (final TdApi.Message[] messages, final long fromMessageId) {
    ArrayList<TdApi.Message> reactions = new ArrayList<>(messages.length);
    Collections.addAll(reactions, messages);
    this.closestUnreadReactions = reactions;
    if (!reactions.isEmpty()) {
      scrollToNextUnreadReaction();
    }
  }

  public void scrollToNextUnreadReaction () {
    if (closestUnreadReactions != null && !closestUnreadReactions.isEmpty()) {
      TdApi.Message message = closestUnreadReactions.remove(0);
      highlightMessage(new MessageId(message.chatId, message.id), HIGHLIGHT_MODE_NORMAL, null, true);
      return;
    }
    if (reactionsHandler != null) {
      return;
    }
    final long fromMessageId;
    if (lastViewedReactionMessageId != 0) {
      fromMessageId = lastViewedReactionMessageId;
    } else {
      TGMessage message = adapter.getTopMessage();
      if (message == null) {
        return;
      }
      fromMessageId = message.getBiggestId();
    }
    final long chatId = loader.getChatId();
    final TdApi.MessageTopic topicId = loader.getTopicId();
    final AtomicBoolean isRetry = new AtomicBoolean();
    reactionsHandler = new CancellableResultHandler() {
      @Override
      public void processResult (final TdApi.Object object) {
        if (object.getConstructor() == TdApi.FoundChatMessages.CONSTRUCTOR) {
          TdApi.FoundChatMessages messages = (TdApi.FoundChatMessages) object;
          if (messages.totalCount > 0 && messages.messages.length == 0 && !isRetry.getAndSet(true)) {
            tdlib.client().send(new TdApi.SearchChatMessages(chatId, topicId, null, null, 0, 0, 10, new TdApi.SearchMessagesFilterUnreadReaction()), this);
          } else {
            setUnreadReactions(this, messages, isRetry.get() ? 0 : fromMessageId);
          }
        } else {
          setUnreadReactions(this, null, fromMessageId);
        }
      }
    };
    tdlib.client().send(new TdApi.SearchChatMessages(chatId, topicId, null, null, fromMessageId, -9, 10, new TdApi.SearchMessagesFilterUnreadReaction()), reactionsHandler);
  }



  // Search

  public boolean isReadyToSearch () {
    return !adapter.isEmpty();
  }

  private MessagesSearchManager searchManager;

  public void searchMoveToMessage (MessageId message) {
    if (searchManager == null || message == null) {
      return;
    }
    searchManager.moveToMessage(message);
  }

  public void onPrepareToSearch () {
    if (searchManager == null) {
      searchManager = new MessagesSearchManager(tdlib, this, searchMiddleware);
    }
    searchManager.onPrepare();
  }

  public void search (long chatId, @Nullable ThreadInfo messageThread, @Nullable TdApi.MessageTopic topicId, TdApi.MessageSender sender, TdApi.SearchMessagesFilter filter, boolean isSecret, String input, MessageId foundMessageId) {
    if (isEventLog()) {
      applyEventLogFilters(eventLogFilters, input, eventLogUserIds);
    } else {
      searchManager.search(messageThread != null ? messageThread.getChatId() : chatId, topicId, sender, filter, isSecret, input, foundMessageId);
    }
  }

  public boolean isMessageFound (TdApi.Message message) {
    return (message != null && searchManager != null && controller.inSearchMode() && (searchManager.isMessageFound(message) || controller.inSearchFilteredShowMode()));
  }

  public void onDestroySearch () {
    searchManager.onDismiss();
    if (isEventLog()) {
      applyEventLogFilters(eventLogFilters, "", eventLogUserIds);
    }
  }

  public void moveToNextResult (boolean next) {
    searchManager.moveToNext(next);
    org.thunderdog.challegram.v.MessagesRecyclerView list = controller.getMessagesView();
    // (user 2026-12-06 08:42 «перехожу по найденным словам по стрелочке — вверху после каждого нажатия ненадолго пузырь
    // даты»): as for the pinned messages — once the chat has got there
    if (list != null) list.postDelayed(() -> { if (controller.getMessagesView() == list) list.tgx101FlashDate(); }, 350);
  }

  // Delegate

  public int getRecyclerHeight () {
    int height = manager.getHeight();
    if (height != 0 && controller.isFocused()) {
      return height;
    }
    return controller.makeGuessAboutHeight();
  }

  public int getTopOverlayOffset () {
    return controller.getTopOffset() + controller.getBottomOffset();
  }

  public int getTargetHeight () {
    return getRecyclerHeight() - controller.getTopOffset();
  }

  public int getRecyclerWidth () {
    final int width = manager.getWidth();
    if (width != 0 && controller.isFocused()) {
      return width;
    }
    return controller.makeGuessAboutWidth();
  }

  private void stopScroll () {
    if (tgx101EndGlide != null) tgx101EndGlide.cancel(); // another jump: the glide to the end gives way
    RecyclerView recyclerView = controller.getMessagesView();
    if (recyclerView != null) {
      recyclerView.stopScroll();
    }
  }

  /** TGx101: the first page of messages is in and laid out (not just the chat's last message shown while it loads) */
  public boolean tgx101FirstPageShown () {
    RecyclerView list = controller.getMessagesView();
    return adapter.getMessageCount() > 0 && !loader.isLoading() && list != null && list.getChildCount() > 0 && !list.isLayoutRequested();
  }

  private int calculateScrollBy (int index, int offset) {
    return calculateScrollBy(index, offset, false);
  }

  private int calculateScrollBy (int index, int offset, boolean useRoundVideoScrollFix) {
    int firstVisibleItemPosition = manager.findFirstVisibleItemPosition();

    // TGx101: the list's bottom padding (the floating field, the keyboard) isn't part of what's seen — the offsets count
    // from above it; without this every glide ended a field height off and needed a second, correcting scroll
    int visibleHeight = manager.getHeight() - manager.getPaddingBottom();
    long totalScrollBottom = 0;
    View view = manager.findViewByPosition(firstVisibleItemPosition);
    if (view != null) {
      totalScrollBottom = view.getBottom() - visibleHeight;
    }

    long desiredScrollBottom = -offset;
    long maxScrollBottom = -visibleHeight;

    int i = 0;
    int messageCount = adapter.getMessageCount();
    final long roundVideoMessageId = useRoundVideoScrollFix ? TdlibManager.instance().player().getMessageId() : -1;
    while (i < messageCount) {
      TGMessage message = adapter.getMessage(i);
      int messageHeight = message.getHeight();
      if (useRoundVideoScrollFix && message instanceof TGMessageVideo) {
        messageHeight = ((TGMessageVideo) message).getVideoMessageTargetHeight(message.getId() == roundVideoMessageId);
      }

      if (i < firstVisibleItemPosition) {
        totalScrollBottom += messageHeight;
      }
      if (i < index) {
        desiredScrollBottom += messageHeight;
      }
      maxScrollBottom += messageHeight;
      i++;
    }

    if (maxScrollBottom > 0) {
      desiredScrollBottom = Math.max(0, Math.min(maxScrollBottom, desiredScrollBottom));
      if (desiredScrollBottom != totalScrollBottom) {
        return (int) (totalScrollBottom - desiredScrollBottom);
      }
    }

    return 0;
  }

  private void scrollToPositionWithOffset (final int index, final int offset, boolean smooth) {
    scrollToPositionWithOffset(index, offset, smooth, false);
  }

  private void scrollToPositionWithOffset (final int index, final int offset, boolean smooth, boolean useRoundVideoScrollFix) {
    if (tgx101LandingListener != null) {
      // before stopScroll(): its IDLE would let the old jump's listener pull the list back to the old message
      RecyclerView list = controller.getMessagesView();
      if (list != null) list.removeOnScrollListener(tgx101LandingListener);
      tgx101LandingListener = null;
    }
    stopScroll();

    if (smooth) {
      int scrollBy = calculateScrollBy(index, offset, useRoundVideoScrollFix);
      RecyclerView list = controller.getMessagesView();
      int screen = list.getMeasuredHeight();
      android.view.animation.Interpolator interpolator = new android.view.animation.DecelerateInterpolator(1.6f);
      if (useRoundVideoScrollFix) {
        if (Math.abs(scrollBy) < screen * 1.5f) {
          list.smoothScrollBy(0, scrollBy, interpolator, (int) Math.min(420, Math.max(220, 220 + Math.abs(scrollBy) / (float) Math.max(1, screen) * 160)));
        } else {
          scrollToPositionWithOffsetImpl(index, offset);
        }
      } else if (screen > 0) {
        // TGx101 (user's video + log 2026-10-13 14:45 «при переходе по цитате весь чат прыгает, при возврате по стрелке
        // лагает»): the far jump put the list at an offset 1.5 screens outside of it — the layout didn't keep that, the
        // glide missed and a correction (or a snap) followed. Now: a far message — the list stands at once on a real
        // message about 1.5 screens before it, then one smooth scroll finds the message and stops it exactly at its place
        tgx101AutoScrolling = true;
        // TGx101 (user video 2026-10-19 15:21, the official app): from the pinned list the chat glides the whole way to an
        // already loaded message — up or down — instead of standing in 1.5 screens before it (that read as a jump)
        boolean longGlide = tgx101LongGlideOnce && Math.abs(scrollBy) <= screen * 4f; // 7.5 screens in 1.1 s flickered (2026-10-19 15:35)
        tgx101LongGlideOnce = false;
        if (!longGlide && Math.abs(scrollBy) > screen * 1.5f) {
          // (user 2026-10-24 «сделай как в официальном»): the old picture leaves, the target comes in — one move, no stand-in
          final int swapIndex = index, swapOffset = offset;
          if (controller.tgx101SwapList(() -> scrollToPositionWithOffsetImpl(swapIndex, swapOffset), scrollBy > 0)) {
            org.thunderdog.challegram.Tgx101Diag.mark("jump: far (" + scrollBy + " px), swapped in one move");
            tgx101AutoScrolling = false;
            return;
          }
          int pre = tgx101PreJumpIndex(index, scrollBy < 0, (int) (screen * 1.5f));
          if (pre != index) {
            org.thunderdog.challegram.Tgx101Diag.mark("jump: far (" + scrollBy + " px), stand on item " + pre + " for " + index + ", then glide");
            // the stand-in goes to the far side of the screen, so the glide runs the full 1.5 screens like before (user
            // 2026-10-13 «анимация по стрелке не вернулась» — on the near side only ~half a screen was left to glide)
            TGMessage preMessage = adapter.getMessage(pre);
            int preHeight = preMessage != null ? preMessage.getHeight() : 0;
            if (scrollBy < 0) {
              // an older message above: the newer stand-in at the top, the message 1.5 screens above it
              scrollToPositionWithOffsetImpl(pre, Math.max(0, list.getHeight() - list.getPaddingBottom() - preHeight));
            } else {
              // a newer message below (the arrow): the older stand-in at the bottom, the message 1.5 screens below it
              scrollToPositionWithOffsetImpl(pre, 0);
            }
          }
        } else {
          org.thunderdog.challegram.Tgx101Diag.mark("jump: near (" + scrollBy + " px), glide");
        }
        final int target = index;
        // the list is laid out on the real message by now: the distance left is exact, and the scroll is the one with the
        // nice deceleration (user 2026-10-13 «почему ушла красивая анимация прокручивания по стрелке?»)
        list.post(() -> {
          int by = calculateScrollBy(target, offset, false);
          // TGx101 (user video 2026-10-14 13:54, exteraGram beside us: «у них плавно — у нас рывками»): 3600 px in 0.4 s
          // with a decelerating start shot ~500 px a frame. Now as in Telegram: (distance / screen + 1) × 200 ms, soft start
          int duration = (int) Math.min(longGlide ? 1100 : 900, Math.max(260, (Math.abs(by) / (float) Math.max(1, screen) + 1f) * 200f));
          if (TGX101_GLIDE_TO_END && target == 0 && offset == 0 && by > 0) {
            // to the newest message (the arrow, a message sent while scrolled up): to the real end, whatever moves it
            tgx101GlideToEnd(by, 0, TGX101_GLIDE, duration, 0, false, () -> {
              if (tgx101AutoScrolling) {
                tgx101AutoScrolling = false;
                tgx101ScrollDistance = 0;
                checkScrollToBottomButton();
              }
            });
            return;
          }
          if (by != 0) list.smoothScrollBy(0, by, TGX101_GLIDE, duration);
          tgx101CheckLanding(target, offset, by, duration);
        });
      } else {
        scrollToPositionWithOffsetImpl(index, offset);
      }
    } else {
      scrollToPositionWithOffsetImpl(index, offset);
    }
  }

  /**
   * (user 2026-12-03 12:30 video: a reaction on the bottom voice message, its row stayed under the field — «должна быть
   * видна полностью, как в эталоне»): a reaction put on the newest message brings the list down until the message, row
   * and all, is in view. The row comes with the server's answer, so it's looked at a few times over the next second
   */
  public void tgx101RevealNewest (long messageId) {
    // (user 2026-12-03 12:54 video «пузырь поднимается с рывками»): the row grew the bubble down under the field for
    // 120 ms, then a glide caught up — two moves with a stop between. Now, as the official app's list pinned to its end:
    // every frame while the row grows the newest message's bottom is held where it was (it grows upward), and whatever
    // of it was already under the field comes out on one 250 ms curve
    final RecyclerView list = controller.getMessagesView();
    if (list == null || adapter.indexOfMessageContainer(messageId) != 0) return;
    View view0 = manager.findViewByPosition(0);
    final int startHidden = view0 != null ? Math.max(0, tgx101HiddenBelowEnd(list)) : 0;
    // (user 2026-12-14 «латки убрать»): a message wholly in view at the end is held there by the list's own «at the end —
    // stays at the end» (tgx101AttachStickToEnd) — a second 900 ms watcher only for the part already under the field
    if (startHidden == 0 && tgx101WasAtEnd) {
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("reaction on the newest message: at the end — the list holds it there");
      return;
    }
    final long start = android.os.SystemClock.uptimeMillis();
    final android.view.ViewTreeObserver observer = list.getViewTreeObserver();
    final boolean[] logged = {false};
    observer.addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        long elapsed = android.os.SystemClock.uptimeMillis() - start;
        boolean done = elapsed > 900 || list.getScrollState() == RecyclerView.SCROLL_STATE_DRAGGING || adapter.indexOfMessageContainer(messageId) != 0;
        if (done) {
          if (list.getViewTreeObserver().isAlive()) list.getViewTreeObserver().removeOnPreDrawListener(this);
          return true;
        }
        if (tgx101IsGlidingToEnd() || list.getScrollState() == RecyclerView.SCROLL_STATE_SETTLING) return true;
        int hidden = tgx101HiddenBelowEnd(list);
        if (hidden == Integer.MIN_VALUE) return true;
        float t = Math.min(1f, elapsed / 250f);
        int allowed = Math.round(startHidden * (1f - TGX101_GLIDE.getInterpolation(t)));
        if (hidden > allowed) {
          if (!logged[0]) {
            logged[0] = true;
            org.thunderdog.challegram.Tgx101Diag.mark("reaction on the newest message: held at the end (" + startHidden + " px under the field before)");
          }
          list.scrollBy(0, hidden - allowed); // a scroll by dy raises the messages by dy
        }
        return true;
      }
    });
    list.invalidate();
  }

  public boolean tgx101HasMessage (MessageId messageId) {
    return adapter.indexOfMessageContainer(messageId) != -1;
  }

  /** the next jump glides the whole way to a loaded message (up to 8 screens), see the pinned list's «→» */
  public boolean tgx101LongGlideOnce;

  /** the next slide in behind the old screen is a short one (a message sent far up the history) */
  private boolean tgx101QuickGlideOnce;

  /** -1: the chat reloads around an older message, 1: around a newer one / the end; 0: no glide */
  private int tgx101ResetGlide;

  /**
   * The reloaded chat stands where it should; before it's drawn it's moved half a screen back the way it came, and then
   * glides the rest — one soft scroll instead of a snap
   */
  private void tgx101GlideIn (int direction) {
    final RecyclerView list = controller.getMessagesView();
    if (list == null || list.getHeight() == 0) {
      tgx101ClearJumpShot();
      return;
    }
    if (controller.getMessagesView().tgx101HasJumpShot()) {
      tgx101GlideInBehindShot(direction);
      return;
    }
    final int distance = Math.round((list.getHeight() - list.getPaddingBottom()) * .5f) * direction;
    list.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        list.getViewTreeObserver().removeOnPreDrawListener(this);
        // the older messages are above: going there the list ends lower down, so it starts the other side
        list.scrollBy(0, -distance);
        org.thunderdog.challegram.Tgx101Diag.mark("jump: reloaded, glide in " + distance + " px");
        tgx101AutoScrolling = true;
        list.smoothScrollBy(0, distance, TGX101_GLIDE, tgx101QuickGlideOnce ? 240 : 460);
        tgx101QuickGlideOnce = false;
        return true;
      }
    });
  }

  /** Starts at rest and ends at rest: the old screen begins to move from where it stood, no first-frame leap */
  private static final android.view.animation.Interpolator TGX101_JUMP = androidx.core.view.animation.PathInterpolatorCompat.create(.4f, 0f, .2f, 1f);

  private void tgx101TakeJumpShot () {
    org.thunderdog.challegram.v.MessagesRecyclerView list = controller.getMessagesView();
    if (list == null) return;
    list.tgx101TakeJumpShot();
    // never left over the chat: a reload that doesn't come (or comes without a glide) takes it away
    list.removeCallbacks(tgx101ClearShot);
    list.postDelayed(tgx101ClearShot, 2000);
  }

  private final Runnable tgx101ClearShot = this::tgx101ClearJumpShot;

  private void tgx101ClearJumpShot () {
    tgx101QuickGlideOnce = false;
    org.thunderdog.challegram.v.MessagesRecyclerView list = controller.getMessagesView();
    if (list != null) list.tgx101ClearJumpShot();
  }

  /**
   * (user video 2026-10-23 00:34 «как в офф. Telegram»: the chat swapped in one frame, then shot in at 200+ px a frame)
   * The reloaded chat is put a whole screen back the way it came; the picture of the old screen covers it, and both slide
   * together — the old screen out, the new part in right behind it, starting and stopping softly.
   */
  private void tgx101GlideInBehindShot (int direction) {
    final org.thunderdog.challegram.v.MessagesRecyclerView list = controller.getMessagesView();
    list.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        list.getViewTreeObserver().removeOnPreDrawListener(this);
        final int height = list.getHeight();
        final int[] consumed = new int[1];
        RecyclerView.OnScrollListener counter = new RecyclerView.OnScrollListener() {
          @Override
          public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
            consumed[0] += dy;
          }
        };
        list.addOnScrollListener(counter);
        list.scrollBy(0, -height * direction);
        list.removeOnScrollListener(counter);
        final int back = -consumed[0]; // what the glide scrolls to stand where the reload put it
        if (Math.abs(back) < height / 4) {
          // too little of the chat on that side to slide through: the old way
          if (back != 0) list.scrollBy(0, back);
          final boolean quick = tgx101QuickGlideOnce; // the shot's clearing resets it
          tgx101ClearJumpShot();
          org.thunderdog.challegram.Tgx101Diag.mark("jump: no room to slide (" + back + " px), half-screen glide");
          final int distance = Math.round((height - list.getPaddingBottom()) * .5f) * direction;
          list.scrollBy(0, -distance);
          tgx101AutoScrolling = true;
          list.smoothScrollBy(0, distance, TGX101_GLIDE, quick ? 240 : 460);
          return true;
        }
        // the old screen leaves the screen exactly as the glide ends, whatever room there was
        final float scale = height / (float) Math.abs(back);
        final int duration = tgx101QuickGlideOnce ? 240 : (int) Math.min(520, 340 + Math.abs(back) / (float) height * 80);
        tgx101QuickGlideOnce = false;
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
          private float moved;

          @Override
          public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
            moved -= dy; // a scroll by dy moves what's on screen by -dy
            list.tgx101SetJumpShotY(moved * scale);
          }

          @Override
          public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
            if (newState == RecyclerView.SCROLL_STATE_SETTLING) return;
            recyclerView.removeOnScrollListener(this);
            tgx101ClearJumpShot();
          }
        });
        org.thunderdog.challegram.Tgx101Diag.mark("jump: reloaded, slides in behind the old screen, " + back + " px in " + duration + " ms");
        tgx101AutoScrolling = true;
        list.smoothScrollBy(0, back, TGX101_JUMP, duration);
        return true;
      }
    });
  }

  /** When the scroll stops: a message that ended more than a little off its place is brought there softly */
  private static final android.view.animation.Interpolator TGX101_GLIDE = androidx.core.view.animation.PathInterpolatorCompat.create(.25f, .1f, .25f, 1f); // Compat: API 16 builds

  /** The rest of {@link #TGX101_GLIDE} from {@code from} on, stretched to 0…1: a glide re-aimed midway keeps its pace */
  private static android.view.animation.Interpolator tgx101GlideTail (float from) {
    final float base = TGX101_GLIDE.getInterpolation(from);
    final float span = Math.max(.0001f, 1f - base);
    return x -> (TGX101_GLIDE.getInterpolation(from + x * (1f - from)) - base) / span;
  }

  /** One at a time: a listener left from an earlier jump (or one with nothing to scroll) «corrected» the next scroll
   * back to its old message */
  private @Nullable RecyclerView.OnScrollListener tgx101LandingListener;

  private void tgx101CheckLanding (final int index, final int offset, final int plannedBy, final int duration) {
    final RecyclerView list = controller.getMessagesView();
    if (list == null) return;
    if (tgx101LandingListener != null) {
      list.removeOnScrollListener(tgx101LandingListener);
      tgx101LandingListener = null;
    }
    if (plannedBy == 0) return; // already in place: no scroll will come to end this listener
    final TGMessage targetMessage = adapter.getMessage(index);
    final long targetId = targetMessage != null ? targetMessage.getId() : 0;
    final long startTime = android.os.SystemClock.uptimeMillis();
    tgx101LandingListener = new RecyclerView.OnScrollListener() {
      private boolean reAimed = false;

      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        // the heights ahead were guesses: once the message itself is on screen, the rest of the way is known exactly —
        // the glide is re-aimed there and then, so it doesn't stop off its place and jerk a second time (log 13:54:41,
        // «landed 491 px off — correcting»)
        if (reAimed || recyclerView.getScrollState() != RecyclerView.SCROLL_STATE_SETTLING) return;
        int i = targetId != 0 ? adapter.indexOfMessageContainer(targetId) : index;
        View view = i != -1 ? manager.findViewByPosition(i) : null;
        if (view == null) return;
        reAimed = true;
        long elapsed = android.os.SystemClock.uptimeMillis() - startTime;
        int left = (int) (duration - elapsed);
        if (left < 60) return;
        float t = elapsed / (float) duration;
        int exact = offset - (recyclerView.getHeight() - recyclerView.getPaddingBottom() - view.getBottom());
        // the newest message can't be centred: the list ends under it. Aimed past the end, the glide ran into it at full
        // speed and broke off (on the phone 14:18: the arrow, +500 px asked beyond the end, 0.2 s and a hard stop)
        View newest = manager.findViewByPosition(0);
        if (exact > 0 && newest != null) {
          exact = Math.min(exact, Math.max(0, newest.getBottom() - (recyclerView.getHeight() - recyclerView.getPaddingBottom())));
        }
        int planned = Math.round(plannedBy * (1f - TGX101_GLIDE.getInterpolation(t)));
        if (Math.abs(exact - planned) <= Screen.dp(8f)) return;
        // a longer way than counted gets its time too (14:22: 801 px planned, 1154 left, squeezed into 0.25 s — it shot)
        float done = Math.abs(plannedBy) * TGX101_GLIDE.getInterpolation(t);
        int want = (int) Math.min(900, ((done + Math.abs(exact)) / (float) Math.max(1, recyclerView.getHeight()) + 1f) * 200f);
        left = Math.max(left, want - (int) elapsed);
        org.thunderdog.challegram.Tgx101Diag.mark("jump: re-aimed on sight, " + planned + " → " + exact + " px left");
        recyclerView.smoothScrollBy(0, exact, tgx101GlideTail(t), left);
      }

      @Override
      public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_SETTLING) return;
        recyclerView.removeOnScrollListener(this);
        if (tgx101LandingListener == this) tgx101LandingListener = null;
        if (newState != RecyclerView.SCROLL_STATE_IDLE) return; // the finger took over
        int i = targetId != 0 ? adapter.indexOfMessageContainer(targetId) : index;
        View view = i != -1 ? manager.findViewByPosition(i) : null;
        if (view == null) {
          if (i != -1) {
            org.thunderdog.challegram.Tgx101Diag.mark("jump: landed away from the message — put it in place");
            scrollToPositionWithOffsetImpl(i, offset);
          }
          return;
        }
        int current = recyclerView.getHeight() - recyclerView.getPaddingBottom() - view.getBottom();
        int miss = offset - current;
        // the newest message can't go above the end of the list: nothing to correct there
        // TGx101 (user 2026-12-03 11:58 «не спустилось вниз, а обрезалось»): the field shrank from 3 lines to 1 during the
        // glide, it stopped 54 px short and «within 24 dp» left the sent message under the field. The newest one is put
        // fully in view however little is missing
        boolean newest = i == 0 && miss > 0;
        if (Math.abs(miss) > Screen.dp(newest ? 2f : 24f) && recyclerView.canScrollVertically(miss > 0 ? 1 : -1)) {
          org.thunderdog.challegram.Tgx101Diag.mark("jump: landed " + miss + " px off — correcting");
          recyclerView.smoothScrollBy(0, miss, new android.view.animation.DecelerateInterpolator(1.6f), 200); // a scroll by dy raises the message by dy
        }
      }
    };
    list.addOnScrollListener(tgx101LandingListener);
  }

  /** The message about {@code distance} px from {@code index} on the side the list comes from */
  private int tgx101PreJumpIndex (int index, boolean targetIsOlder, int distance) {
    int width = getRecyclerWidth();
    int sum = 0, i = index;
    int count = adapter.getMessageCount();
    while (sum < distance) {
      int next = targetIsOlder ? i - 1 : i + 1; // reversed adapter: lower index = newer message
      if (next < 0 || next >= count) break;
      i = next;
      TGMessage message = adapter.getMessage(i);
      if (message == null) break;
      message.buildLayout(width);
      sum += message.getHeight();
    }
    return i;
  }


  private void scrollToHistoryStart () {
    int messageCount = adapter.getMessageCount();
    if (messageCount == 0)
      return;
    boolean isTopMessageHeader = isHeaderMessage(adapter.getTopMessage());
    int scrollIndex = isTopMessageHeader ? messageCount - 2 : messageCount - 1;
    if (scrollIndex < 0)
      return;
    TGMessage scrollMessage = adapter.getMessage(scrollIndex);
    if (scrollMessage == null)
      return;
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread != null) {
      int targetHeight = getTargetHeight();
      if (FeatureToggles.SCROLL_TO_HEADER_MESSAGE_ON_THREAD_FIRST_OPEN && isTopMessageHeader) {
        scrollToPositionWithOffsetImpl(messageCount - 1, targetHeight / 2);
        return;
      }
      if (shouldShowThreadHeaderPreview() && isTopMessageHeader) {
        int previewHeight = SettingHolder.measureHeightForType(ListItem.TYPE_MESSAGE_PREVIEW);
        int sumHeight = previewHeight;
        for (int index = scrollIndex; index >= 0; index--) {
          TGMessage message = adapter.getMessage(index);
          if (message == null)
            break;
          sumHeight += message.getHeight();
          if (targetHeight <= sumHeight)
            break;
        }
        if (targetHeight <= sumHeight) {
          controller.showHidePinnedMessage(true, messageThread.getOldestMessage());
          targetHeight -= previewHeight;
        }
      }
      scrollToPositionWithOffsetImpl(scrollIndex, targetHeight - scrollMessage.getHeight());
    } else {
      scrollToPositionWithOffsetImpl(scrollIndex, -scrollMessage.getHeight());
    }
  }

  private void scrollToMessage (int index, TGMessage scrollMessage, int highlightMode, boolean smooth, boolean blocking) {
    final Settings.MessageState returnState = this.returnState;
    this.returnState = null;
    if (returnState != null && highlightMode == HIGHLIGHT_MODE_NORMAL &&
      scrollMessage.isDescendantOrSelf(returnState.messageId)) {
      final int offset = returnState.offsetPixels - scrollMessage.getExtraPadding();
      scrollToPositionWithOffset(index, offset, smooth);
      return;
    }
    if (highlightMode == HIGHLIGHT_MODE_START) {
      scrollToPositionWithOffset(index, 0, false);
      return;
    }
    if (highlightMode == HIGHLIGHT_MODE_POSITION_RESTORE) {
      final int accountId = tdlib.id();
      Settings.SavedMessageId messageId = Settings.instance().getScrollMessageId(accountId, loader.getChatId(), loader.getMessageTopicId());
      int offset = messageId != null ? messageId.offsetPixels - scrollMessage.getExtraPadding() : 0;
      this.returnToMessageIds = messageId != null ? messageId.returnToMessageIds : null;
      tgx101HoldRestore(scrollMessage.getId(), offset);
      RecyclerView tgx101List = controller.getMessagesView();
      org.thunderdog.challegram.Tgx101Diag.mark("scroll restored: msg " + (scrollMessage.getBiggestId() >> 20) + " index " + index + " offset " + offset + ", list padding " + (tgx101List != null ? tgx101List.getPaddingBottom() : -1) + ", height " + (tgx101List != null ? tgx101List.getHeight() : -1));
      this.returnToStates =
        messageId != null && Config.RETURN_TO_MESSAGE_STATE ? messageId.returnToStates : null;
      scrollToPositionWithOffset(index, offset, false);
      checkScrollToBottomButton();
      return;
    }

    final int offset = 0; // controller.isPinnedMessageVisible() ? controller.getPinnedMessageHeight() : 0;
    final int width = getRecyclerWidth();
    int height = getTargetHeight();
    // TGx101 (user 11.10): the list spans the whole screen and the floating field + keyboard are its bottom padding,
    // while the offset below counts from that padding — so the middle is taken of the part actually seen (header →
    // field). With the full height a jump with the keyboard open put the message up under the header.
    int bottomPadding = controller.getMessagesView() != null ? controller.getMessagesView().getPaddingBottom() : 0;
    if (bottomPadding > 0 && height - bottomPadding > Screen.dp(120f)) {
      height -= bottomPadding;
    }

    scrollMessage.buildLayout(width);
    int fullHeight = scrollMessage.getHeight();

    final boolean isPlayingRoundMessage = scrollMessage.getId() == TdlibManager.instance().player().getMessageId();
    if (isPlayingRoundMessage && scrollMessage instanceof TGMessageVideo) {
      fullHeight = ((TGMessageVideo) scrollMessage).getVideoMessageTargetHeight(true);
    }

    if (fullHeight > height - offset) {
      height -= offset;
    }

    // TGx101 (user 2026-10-05 19:20): a jump centers the message itself (without its date / padding) — or the album
    // item the reply was to — so the wave runs across the middle of the screen; a tall message still starts at its top
    int[] focus = scrollMessage.tgx101FocusBounds();
    boolean tallFocus = focus[1] - focus[0] >= height;
    if (highlightMode == HIGHLIGHT_MODE_UNREAD || highlightMode == HIGHLIGHT_MODE_UNREAD_NEXT || (tallFocus && fullHeight + scrollMessage.findTopEdge() >= height)) {
      // TGx101 (user's video 2026-10-12 14:51 «подпрыгивания в каналах»): the chat opens already showing this post,
      // then the jump to it (once the history arrived, mid-animation) nudged it by a few pixels. Nearly there — stay
      RecyclerView list = controller.getMessagesView();
      View shown = list != null && !smooth ? manager.findViewByPosition(index) : null;
      if (shown != null) {
        int current = list.getHeight() - list.getPaddingBottom() - shown.getBottom();
        if (Math.abs(current - (height - fullHeight)) < Screen.dp(48f)) {
          org.thunderdog.challegram.Tgx101Diag.mark("jump: unread post already in place (" + (current - (height - fullHeight)) + " px off) — no nudge");
          wasScrollByUser = false;
          return;
        }
      }
      // TGx101: under the header's veil rows the top stops clear of their short fade (user 2026-10-19, pinned «→»)
      scrollToPositionWithOffset(index, height - fullHeight - controller.tgx101VeilFadeGap(), smooth, isPlayingRoundMessage);
      wasScrollByUser = false;
    } else {
      // the list is reversed: the offset is from the bottom of the list to the bottom of the item
      int focusCenterFromBottom = fullHeight - (focus[0] + focus[1]) / 2;
      scrollToPositionWithOffset(index, height / 2 - focusCenterFromBottom, smooth, isPlayingRoundMessage);
    }
    org.thunderdog.challegram.Tgx101Diag.mark("jump: center item " + focus[0] + ".." + focus[1] + " of " + fullHeight + ", list " + height + " (padding " + bottomPadding + ")");

    // scrollToPositionWithOffsetImpl(index, 0);

    /*int padding = scrollMessage.findTopEdge();
    if ((fullHeight - padding) > height) {
      scrollToPositionWithOffsetImpl(index, height - fullHeight + padding);
    } else {
      int itemHeight = (int) ((float) (fullHeight - padding) * .5f);
      scrollToPositionWithOffsetImpl(index, (int) ((float) height * .5f - itemHeight));
    }
    context.showScrollButton(animateScrollButton);*/
  }

  /** TGx101: the media viewer paged to this message — behind it the chat brings the message to the middle of what's
   *  seen (no animation, nothing visible moves), so closing the viewer goes back into that post */
  /**
   * TGx101 (user 2026-10-20 22:52 «пролистнул много фото в чате — первое нажатие на стрелку должно возвращать туда, откуда
   * начинал»): while the viewer pages away from the photo it was opened on, the chat behind follows; that photo's
   * message becomes the place the arrow returns to first, as after a jump to a reply
   */
  public void tgx101SetViewerReturn (long chatId, long startMessageId, long currentMessageId) {
    if (startMessageId == 0) return;
    if (startMessageId == currentMessageId || tgx101AreNear(startMessageId, currentMessageId)) {
      // paged a little way, or back to where it began: no arrow (a way back of an earlier jump isn't touched)
      if (returnToMessageIds != null && returnToMessageIds.length == 1 && returnToMessageIds[0] == startMessageId) {
        org.thunderdog.challegram.Tgx101Diag.mark("viewer: within 3 screens of where it began — no way back");
        revokeReturnMessages();
      }
      tgx101ScrollingDown = false;
      tgx101ScrollDistance = 0;
      checkScrollToBottomButton();
      return;
    }
    highlightMessageId = new MessageId(chatId, currentMessageId);
    highlightMode = HIGHLIGHT_MODE_NORMAL;
    long[] ids = {startMessageId};
    if (!Arrays.equals(returnToMessageIds, ids)) {
      returnToMessageIds = ids;
      org.thunderdog.challegram.Tgx101Diag.mark("viewer: the arrow returns to message " + (startMessageId >> 20) + " first");
      saveScrollPosition();
      checkScrollToBottomButton();
    }
  }

  public void tgx101KeepMessageInView (int index) {
    RecyclerView list = controller.getMessagesView();
    TGMessage msg = adapter.getMessage(index);
    if (list == null || msg == null) return;
    int visibleTop = controller.getTopOffset(), visibleBottom = list.getHeight() - list.getPaddingBottom();
    View view = manager.findViewByPosition(index);
    if (view != null && view.getTop() >= visibleTop && view.getBottom() <= visibleBottom) return; // already on screen
    msg.buildLayout(getRecyclerWidth());
    int height = Math.max(1, visibleBottom - visibleTop);
    int offset = Math.max(0, (height - msg.getHeight()) / 2); // reversed list: from the bottom of the visible part
    stopScroll();
    scrollToPositionWithOffsetImpl(index, offset);
  }

  public boolean isAtVeryBottom () {
    View view = findBottomView();
    return view != null && view.getBottom() == ((View) view.getParent()).getMeasuredHeight() - ((View) view.getParent()).getPaddingBottom();
  }

  /*public boolean canApplyRecyclerOffsets () {
    return (highlightMode != HIGHLIGHT_MODE_POSITION_RESTORE && !isAtVeryBottom()) || (highlightMode == HIGHLIGHT_MODE_UNREAD && unreadBadgeIsUnderTopMessage());
  }

  private boolean unreadBadgeIsUnderTopMessage () {
    if (highlightMessageId == null) {
      return false;
    }
    int i = adapter.indexOfMessageContainer(highlightMessageId);
    if (i != -1) {
      View view = manager.findViewByPosition(i);
      TGMessage msg = adapter.getMessage(i);
      return view != null && view.getTop() <= controller.getPinnedMessageHeight() && msg != null && msg.hasUnreadBadge();
    }
    return false;
  }*/

  private long[] returnToMessageIds;
  // Of messages to return to, with their positions, and of the one that a return goes to until
  // the list is scrolled to it
  private @Nullable Settings.MessageState[] returnToStates;
  private volatile @Nullable Settings.MessageState returnState;

  // TGx101 (user 2026-12-14 «перешёл по цитате с самого низа — зачем двойная стрелка? должна быть одинарной»): a jump
  // made from the very end remembers that its way back is the end itself — the arrow's one tap goes there, so it shows
  // one chevron. The message is kept for the arrow's direction; only the first jump of a chain can be from the end
  private long tgx101ReturnFromEndId;

  /** the only way back left is the end of the chat the first jump was made from */
  public boolean tgx101ReturnIsEnd () {
    return tgx101ReturnFromEndId != 0 && hasReturnMessage() && returnToMessageIds.length == 1 && returnToMessageIds[0] == tgx101ReturnFromEndId;
  }

  private boolean tgx101ListAtEnd () {
    if (loader.canLoadBottom() || adapter.getMessageCount() == 0) return false;
    TGMessage bottom = adapter.getBottomMessage();
    View bottomView = manager.findViewByPosition(bottom != null && bottom.isSponsoredMessage() ? 1 : 0);
    return bottomView != null && bottomView.getParent() != null && calculateOffsetInPixels(bottomView, 0) >= 0;
  }

  // The rule of the arrow, one for every way to move about the chat (user 2026-12-13 21:52, 2026-12-22 «цитата, отправка
  // голосового, отправка видео, переход на видео — всё должно включаться туда»): up to three screens it doesn't come up by
  // itself; farther, or when the place isn't loaded, it does (a quote or a link: see tgx101ReturnForJump). A new kind of jump or send goes through here as well
  private static final int TGX101_NEAR_SCREENS = 3;

  /** Whether the jump to this message is a short one; false when it isn't loaded and the distance isn't known */
  private boolean tgx101IsNearJump (MessageId target) {
    RecyclerView list = controller.getMessagesView();
    int index = adapter.indexOfMessageContainer(target);
    if (list == null || list.getHeight() == 0 || index == -1 || manager.findFirstVisibleItemPosition() < 0) return false;
    return Math.abs(calculateScrollBy(index, (list.getHeight() - list.getPaddingBottom()) / 2)) <= list.getHeight() * TGX101_NEAR_SCREENS;
  }

  /** The same between two messages, wherever the chat stands (the viewer pages the chat behind it) */
  private boolean tgx101AreNear (long messageId, long otherMessageId) {
    RecyclerView list = controller.getMessagesView();
    int a = adapter.indexOfMessageContainer(messageId), b = adapter.indexOfMessageContainer(otherMessageId);
    if (list == null || list.getHeight() == 0 || a == -1 || b == -1) return false;
    int limit = list.getHeight() * TGX101_NEAR_SCREENS;
    int distance = 0;
    for (int i = Math.min(a, b); i < Math.max(a, b) && distance <= limit; i++) {
      TGMessage between = adapter.getMessage(i);
      if (between != null) distance += between.getHeight();
    }
    return distance <= limit;
  }

  /** Whether the message is on the screen now: a half of it, or a good piece of a long one, clear of the header and the field */
  private boolean tgx101IsOnScreen (MessageId target) {
    RecyclerView list = controller.getMessagesView();
    int index = adapter.indexOfMessageContainer(target);
    View view = list != null && index != -1 ? manager.findViewByPosition(index) : null;
    if (view == null || view.getParent() == null) return false;
    int top = Math.max(view.getTop(), controller.getTopOffset());
    int bottom = Math.min(view.getBottom(), list.getHeight() - list.getPaddingBottom());
    return bottom - top >= Math.min(view.getHeight() / 2, list.getHeight() / 6);
  }

  /** The way back for a jump by a quote or a link inside the chat, or null for none.
   *  (user 2026-12-27, after a report on 4PDA: «если цитаты не видно на экране — стрелка должна появляться, если видна — нет»):
   *  not by the three screens any more — a quote a screen away left no way back, and the arrow that came later led to the end */
  public long[] tgx101ReturnForJump (MessageId target, MessageId from) {
    if (!tgx101IsOnScreen(target)) return extendReturnToMessageIdStack(from);
    tgx101ArrowHold = false;
    // a short step from the message a far jump led to: that jump's way back stays
    boolean chain = hasReturnMessage() && highlightMessageId.compareTo(from);
    org.thunderdog.challegram.Tgx101Diag.mark("arrow: jump to a message on the screen — " + (chain ? "the earlier way back stays" : "no way back"));
    if (chain) return returnToMessageIds;
    tgx101ReturnFromEndId = 0;
    return null;
  }

  public long[] extendReturnToMessageIdStack (MessageId addMessageId) {
    final long[] stack;
    if (!hasReturnMessage() || !highlightMessageId.compareTo(addMessageId)) {
      stack = new long[] {addMessageId.getMessageId()};
      tgx101ReturnFromEndId = tgx101ListAtEnd() ? addMessageId.getMessageId() : 0;
      org.thunderdog.challegram.Tgx101Diag.mark("arrow: jump from " + (tgx101ReturnFromEndId != 0 ? "the end — the way back is the end, one chevron" : "the middle — the way back is the message"));
    } else {
      stack = ArrayUtils.addElement(returnToMessageIds, addMessageId.getMessageId());
    }
    if (Config.RETURN_TO_MESSAGE_STATE) {
      returnToStates = withReturnState(stack, addMessageId.getMessageId());
    }
    return stack;
  }

  private @Nullable Settings.MessageState[] withReturnState (long[] stack, long messageId) {
    // The message that a link is followed from as it's on the screen now
    final ArrayList<Settings.MessageState> states = new ArrayList<>();
    final Settings.MessageState[] kept = retainStates(returnToStates, stack);
    if (kept != null) {
      for (Settings.MessageState state : kept) {
        if (state.messageId != messageId) {
          states.add(state);
        }
      }
    }
    final int index = adapter.indexOfMessageContainer(messageId);
    final TGMessage message = adapter.getMessage(index);
    final View view = index != -1 ? manager.findViewByPosition(index) : null;
    if (message != null && view != null && view.getParent() != null) {
      final int offset = calculateOffsetInPixels(view, message.getExtraPadding());
      states.add(findState(message, messageId, offset, true));
    }
    return states.isEmpty() ? null : states.toArray(new Settings.MessageState[0]);
  }

  private static @Nullable Settings.MessageState[] retainStates (
    @Nullable Settings.MessageState[] states,
    @Nullable long[] messageIds
  ) {
    if (states == null || messageIds == null) {
      return null;
    }
    final ArrayList<Settings.MessageState> kept = new ArrayList<>(states.length);
    for (Settings.MessageState state : states) {
      if (ArrayUtils.indexOf(messageIds, state.messageId) != -1) {
        kept.add(state);
      }
    }
    return kept.isEmpty() ? null : kept.toArray(new Settings.MessageState[0]);
  }

  public void highlightMessage (MessageId messageId, int highlightMode, long[] returnToMessageIds, boolean allowSmooth) {
    tgx101DropRestoreHold();
    if (isEventLog()) {
      return;
    }

    this.highlightMessageId = messageId;
    this.highlightMode = highlightMode;
    tgx101UserScrolledSinceJump = false;
    // a glide doesn't count as scrolling, so the «down» of the last swipe brought the arrow up after a short jump up the
    // chat (a pinned message, a search result, the player's message). The arrow's own steps hold it and are left alone
    if ((highlightMode == HIGHLIGHT_MODE_NORMAL || highlightMode == HIGHLIGHT_MODE_NORMAL_NEXT) && !tgx101ArrowHold && tgx101IsNearJump(messageId)) {
      tgx101ScrollingDown = false;
      tgx101ScrollDistance = 0;
    }
    if (!Arrays.equals(this.returnToMessageIds, returnToMessageIds)) {
      this.returnToMessageIds = returnToMessageIds;
      this.returnToStates = retainStates(returnToStates, returnToMessageIds);
      saveScrollPosition();
      checkScrollToBottomButton();
    }
    int index = adapter.indexOfMessageContainer(messageId);
    if (index == -1) {
      tgx101LongGlideOnce = false; // not loaded: the reload glides in its usual way
      // TGx101 (user video 2026-10-16 09:43 «опять резко перескакивает»): a message not loaded yet — the chat reloads
      // around it; it then glides the last half screen in the way it went instead of standing there at once
      if (allowSmooth && (highlightMode == HIGHLIGHT_MODE_NORMAL || highlightMode == HIGHLIGHT_MODE_NORMAL_NEXT)) {
        TGMessage bottom = findBottomMessage();
        tgx101ResetGlide = bottom == null ? 0 : messageId.getMessageId() < bottom.getId() ? -1 : 1;
        if (tgx101ResetGlide != 0) tgx101TakeJumpShot();
      }
      org.thunderdog.challegram.Tgx101Diag.mark("jump: not loaded, reload around it (smooth " + allowSmooth + ", mode " + highlightMode + ", glide " + tgx101ResetGlide + ")");
      resetByMessage(messageId, highlightMode);
    } else {
      if ((highlightMode == HIGHLIGHT_MODE_UNREAD_NEXT || highlightMode == HIGHLIGHT_MODE_NORMAL_NEXT) && index > 0) {
        index--;
      }
      TGMessage msg = adapter.getMessage(index);
      // TGx101 (user 2026-10-05): only jumps to a message flash it — not the arrow to the first unread, not a notification
      if ((highlightMode == HIGHLIGHT_MODE_NORMAL || highlightMode == HIGHLIGHT_MODE_NORMAL_NEXT) && tgx101FlashAllowed(messageId.getMessageId())) {
        msg.tgx101SetHighlightedChild(messageId.getMessageId()); // TGx101: the album item the reply was to
        tgx101ApplyQuote(msg, messageId.getMessageId());
        msg.highlight(true);
      }
      scrollToMessage(index, msg, highlightMode, allowSmooth, false);
    }
  }

  private String buildSearchResultsCounter (int index, int totalCount, boolean knownIndex, boolean knownTotal) {
    if (knownIndex && knownTotal) {
      return Lang.getXofY(index + 1, totalCount);
    } else if (knownIndex) {
      return Lang.getXofApproximateY(index + 1, totalCount);
    } else if (knownTotal) {
      return Lang.plural(R.string.SearchExactlyResults, totalCount);
    } else {
      return Lang.plural(R.string.SearchApproximateResults, totalCount);
    }
  }

  @Override
  public void showSearchResult (int index, int totalCount, boolean knownIndex, boolean knownTotalCount, MessageId messageId) {
    switch (index) {
      case MessagesSearchManager.STATE_LOADING: {
        controller.onChatSearchStarted();
        break;
      }
      case MessagesSearchManager.STATE_NO_INPUT: {
        controller.onChatSearchFinished("", -1, -1);
        break;
      }
      case MessagesSearchManager.STATE_NO_RESULTS: {
        controller.onChatSearchFinished(Lang.getXofY(0, 0), 0, 0);
        break;
      }
      default: {
        controller.onChatSearchFinished(buildSearchResultsCounter(index, totalCount, knownIndex, knownTotalCount), index, totalCount);
        if (messageId != null) {
          highlightMessage(messageId, HIGHLIGHT_MODE_NORMAL, null, true);
        }
        break;
      }
    }
  }

  @Override
  public void onSearchUpdateTotalCount (int index, int totalCount, boolean knownIndex, boolean knownTotalCount) {
    controller.onChatSearchFinished(buildSearchResultsCounter(index, totalCount, knownIndex, knownTotalCount), index, totalCount);
  }

  @Override
  public void onAwaitNext (boolean next) {
    controller.onChatSearchAwaitNext(next);
  }

  @Override
  public void onTryToLoadPrevious () {
    // UI.showToast("Animate try to load previous", Toast.LENGTH_SHORT);
  }

  @Override
  public void onTryToLoadNext () {
    // UI.showToast("Animate try to load next", Toast.LENGTH_SHORT);
  }

  public boolean canSearchNext () {
    return searchManager.canMoveToNext();
  }

  public boolean canSearchPrev () {
    return searchManager.canMoveToPrev();
  }

  public boolean centerMessage (final long chatId, final long messageId, boolean delayed, boolean centered) {
    // TODO if !centered, then make the view just visible, if it's hidden or partially visible
    if (loader.getChatId() != chatId) {
      return false;
    }
    final int i = adapter.indexOfMessageContainer(messageId);
    if (i == -1) {
      return false;
    }

    if (delayed) {
      tdlib.ui().postDelayed(() -> {
        if (loader.getChatId() == chatId) {
          int newIndex = adapter.indexOfMessageContainer(messageId);
          if (newIndex != -1) {
            scrollToMessage(newIndex, adapter.getMessage(newIndex), HIGHLIGHT_MODE_NONE, true, false);
          }
        }
      }, Config.SLOW_VIDEO_SWITCH ? 120 : 40);
    } else {
      scrollToMessage(i, adapter.getMessage(i), HIGHLIGHT_MODE_NONE, true, false);
    }

    // asdf

    return true;
  }


  public static class VideoScrollParameters {
    public boolean canAnimateScrollPosition;
    public TGMessageVideo message;
    public int index;
    public int offset;
    public int dy;
    public int duration;
  }

  public boolean calculateScrollDyForCenterVideoMessage (final long chatId, final long messageId, VideoScrollParameters out) {
    if (loader.getChatId() != chatId) {
      return false;
    }
    final int index = adapter.indexOfMessageContainer(messageId);
    if (index == -1) {
      return false;
    }

    final TGMessage msg = adapter.getMessage(index);
    if (!(msg instanceof TGMessageVideo)) {
      return false;
    }

    final TGMessageVideo message = (TGMessageVideo) msg;

    final int width = getRecyclerWidth();
    final int height = getTargetHeight() - manager.getPaddingBottom(); // the seen part: the field covers the rest

    message.buildLayout(width);
    final int fullHeight = message.getVideoMessageTargetHeight(true);
    final int offset = height / 2 - fullHeight / 2 + message.findTopEdge();
    final int scrollBy = calculateScrollBy(index, offset, true);

    out.message = message;
    out.index = index;
    out.offset = offset;
    out.dy = scrollBy;
    out.canAnimateScrollPosition = Math.abs(scrollBy) < controller.getMessagesView().getMeasuredHeight() * 1.25f;
    out.duration = (int) (TGMessageVideo.RESIZE_DEFAULT_DURATION + ((float) Math.abs(scrollBy) / height) * TGMessageVideo.RESIZE_DEFAULT_DURATION);

    return true;
  }

  // Unread

  public static final int CHATS_THRESHOLD = 1;

  public static boolean canGoUnread (TdApi.Chat chat, @Nullable ThreadInfo threadInfo) {
    if (threadInfo != null) {
      return threadInfo.hasUnreadMessages(chat) && threadInfo.getLastReadInboxMessageId() != 0;
    }
    return chat.unreadCount >= CHATS_THRESHOLD &&
            chat.lastReadInboxMessageId != 0 && chat.lastReadInboxMessageId != MessageId.MAX_VALID_ID &&
            chat.lastMessage != null && chat.lastMessage.id > chat.lastReadInboxMessageId &&
            !chat.lastMessage.isOutgoing;
  }

  public static int getAnchorHighlightMode (int accountId, TdApi.Chat chat, @Nullable ThreadInfo threadInfo) {
    if (chat == null) {
      return HIGHLIGHT_MODE_NONE;
    }
    boolean canGoUnread = canGoUnread(chat, threadInfo);
    if (!Settings.instance().tgx101RememberChatPlace()) {
      // TGx101 (user 2026-10-27 17:43, as the official app): unread — at the first of them; none — at the end. The place
      // left in the middle is kept only with MagiX «Remember the place in a chat» on
      if (canGoUnread || threadInfo != null) return HIGHLIGHT_MODE_UNREAD;
      return HIGHLIGHT_MODE_NONE;
    }
    Settings.SavedMessageId messageId = Settings.instance().getScrollMessageId(accountId, chat.id,
      threadInfo != null ? threadInfo.getMessageTopicId() : null
    );
    boolean preferUnreadFirst = messageId == null || messageId.readFully;
    if (preferUnreadFirst) {
      if (canGoUnread)
        return HIGHLIGHT_MODE_UNREAD;
      if (messageId != null && messageId.id.getMessageId() != 0)
        return HIGHLIGHT_MODE_POSITION_RESTORE;
    } else {
      if (messageId != null && messageId.id.getMessageId() != 0)
        return HIGHLIGHT_MODE_POSITION_RESTORE;
      if (canGoUnread)
        return HIGHLIGHT_MODE_UNREAD;
    }
    if (threadInfo != null) {
      return HIGHLIGHT_MODE_UNREAD;
    }
    return HIGHLIGHT_MODE_NONE;
  }

  public static MessageId getAnchorMessageId (int accountId, TdApi.Chat chat, @Nullable ThreadInfo threadInfo, int anchorMode) {
    switch (anchorMode) {
      case HIGHLIGHT_MODE_POSITION_RESTORE: {
        Settings.SavedMessageId messageId = Settings.instance().getScrollMessageId(
          accountId, chat.id, threadInfo != null ? threadInfo.getMessageTopicId() : null
        );
        return messageId != null && messageId.id.getMessageId() != 0 ? messageId.id : null;
      }
      case HIGHLIGHT_MODE_UNREAD:
      case HIGHLIGHT_MODE_UNREAD_NEXT: {
        if (threadInfo != null) {
          return new MessageId(threadInfo.getChatId(), threadInfo.getLastReadInboxMessageId() == 0 ? MessageId.MIN_VALID_ID : threadInfo.getLastReadInboxMessageId());
        } else if (chat.lastReadOutboxMessageId == MessageId.MAX_VALID_ID || ChatId.isMultiChat(chat.id)) {
          return new MessageId(chat.id, chat.lastReadInboxMessageId);
        } else {
          return new MessageId(chat.id, Math.max(chat.lastReadOutboxMessageId, chat.lastReadInboxMessageId));
        }
      }
      case HIGHLIGHT_MODE_NORMAL:
      case HIGHLIGHT_MODE_NORMAL_NEXT:
      default: {
        return null;
      }
    }
  }

  // Subscriber

  private long lastSubscribedChatId;
  private @Nullable ThreadInfo lastSubscribedMessageThread;

  private void subscribeForUpdates () {
    long chatId = loader.getChatId();
    if (lastSubscribedChatId != chatId) {
      if (lastSubscribedChatId != 0) {
        controller.unsubscribeFromUpdates(lastSubscribedChatId);
        tdlib.listeners().unsubscribeFromMessageUpdates(lastSubscribedChatId, this);
        tdlib.listeners().unsubscribeFromMessageEditUpdates(lastSubscribedChatId, this);
        tdlib.cache().removeChatMemberStatusListener(lastSubscribedChatId, this);
      }
      lastSubscribedChatId = chatId;
      if (chatId != 0) {
        controller.subscribeToUpdates(chatId);
        tdlib.listeners().subscribeToMessageUpdates(chatId, this);
        tdlib.listeners().subscribeToMessageEditUpdates(chatId, this);
        tdlib.cache().addChatMemberStatusListener(lastSubscribedChatId, this);
      }
    }
    ThreadInfo messageThread = loader.getMessageThread();
    if (lastSubscribedMessageThread != messageThread) {
      if (lastSubscribedMessageThread != null) {
        lastSubscribedMessageThread.removeListener(this);
      }
      lastSubscribedMessageThread = messageThread;
      if (messageThread != null) {
        messageThread.addListener(this);
      }
    }
  }

  private void unsubscribeFromUpdates () {
    if (lastSubscribedChatId != 0) {
      controller.unsubscribeFromUpdates(lastSubscribedChatId);
      tdlib.listeners().unsubscribeFromMessageUpdates(lastSubscribedChatId, this);
      tdlib.listeners().unsubscribeFromMessageEditUpdates(lastSubscribedChatId, this);
      tdlib.cache().removeChatMemberStatusListener(lastSubscribedChatId, this);
      lastSubscribedChatId = 0;
    }
    if (lastSubscribedMessageThread != null) {
      lastSubscribedMessageThread.removeListener(this);
      lastSubscribedMessageThread = null;
    }
  }

  // Updates

  private boolean areScheduled () {
    return loader.getSpecialMode() == MessagesLoader.SPECIAL_MODE_SCHEDULED;
  }

  @Override
  public void onNewMessage (final TdApi.Message message) {
    final ThreadInfo messageThread = loader.getMessageThread();
    if (TD.isScheduled(message) == areScheduled()) {
      if (indexOfSentMessage(message.chatId, message.id) != -1)
        return;
      final TdApi.Chat chat = tdlib.chatStrict(message.chatId);
      final TGMessage parsedMessage = TGMessage.valueOf(this, message, chat, messageThread, chatAdmins);
      showMessage(chat.id, parsedMessage);
      if (!message.isOutgoing) tdlib.ui().post(controller::tgx101OnIncomingMessage); // the translation offer counts it too
    }
    // TGx101 (user's crash 2026-12-26 08:49, 0.3.886): a message scheduled in the open chat threw into «Scheduled messages»
    // from here, on TDLib's thread. It stays in the chat, as after scheduling by the date sheet (2026-10-04)
  }

  private void showMessage (final long chatId, final TGMessage message) {
    message.prepareLayout();
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        updateNewMessage(message);
      }
    });
  }

  public List<TGMessage> parseMessages (List<TdApi.Message> messages) {
    final List<TGMessage> parsedMessages = new ArrayList<>(messages.size());
    final TdApi.Chat chat = tdlib.chatStrict(messages.get(0).chatId);
    final ThreadInfo messageThread = loader.getMessageThread();
    TGMessage cur = null;
    LongSparseArray<TdApi.ChatAdministrator> chatAdmins = this.chatAdmins;
    for (TdApi.Message message : messages) {
      if (cur != null) {
        if (cur.combineWith(message, true)) {
          continue;
        }
        cur.prepareLayout();
        parsedMessages.add(cur);
      }
      cur = TGMessage.valueOf(this, message, chat, messageThread, chatAdmins);
    }
    if (cur != null) {
      cur.prepareLayout();
      parsedMessages.add(cur);
    }
    return parsedMessages;
  }

  /*@Override
  public void __onNewMessages (TdApi.Message[] messages) {
    final TdApi.Chat chat = tdlib.chatStrict(messages[0].chatId);
    TGMessage cur = null;
    SparseArrayCompat<TdApi.ChatAdministrator> chatAdmins = this.chatAdmins;
    for (TdApi.Message message : messages) {
      if (cur != null) {
        if (cur.combineWith(message, true)) {
          continue;
        }
        showMessage(chat.id, cur);
      }
      cur = TGMessage.valueOf(this, message, chat, chatAdmins);
    }
    if (cur != null) {
      showMessage(chat.id, cur);
    }
  }*/

  @Override
  public void onMessageSendSucceeded (final TdApi.Message message, final long oldMessageId) {
    int sentMessageIndex = indexOfSentMessage(message.chatId, oldMessageId);
    if (sentMessageIndex != -1) {
      sentMessages.set(sentMessageIndex, message);
      return;
    }
    tdlib.ui().post(() -> {
      if (loader.getChatId() == message.chatId) {
        updateMessageSendSucceeded(message, oldMessageId);
      }
    });
  }

  @Override
  public void onMessageSendFailed (final TdApi.Message message, final long oldMessageId, TdApi.Error error) {
    int sentMessageIndex = indexOfSentMessage(message.chatId, oldMessageId);
    if (sentMessageIndex != -1) {
      sentMessages.set(sentMessageIndex, message);
      return;
    }
    tdlib.ui().post(() -> {
      if (loader.getChatId() == message.chatId) {
        updateMessageSendFailed(message, oldMessageId);
      }
    });
  }

  @Override
  public void onMessageContentChanged (final long chatId, final long messageId, final TdApi.MessageContent newContent) {
    int sentMessageIndex = indexOfSentMessage(chatId, messageId);
    if (sentMessageIndex != -1) {
      sentMessages.get(sentMessageIndex).content = newContent;
      return;
    }
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        updateMessageContent(chatId, messageId, newContent);
      }
    });
  }

  @Override
  public void onMessageEdited (final long chatId, final long messageId, final int editDate, @Nullable final TdApi.ReplyMarkup replyMarkup) {
    int sentMessageIndex = indexOfSentMessage(chatId, messageId);
    if (sentMessageIndex != -1) {
      TdApi.Message msg = sentMessages.get(sentMessageIndex);
      msg.editDate = editDate;
      msg.replyMarkup = replyMarkup;
      return;
    }
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        updateMessageEdited(messageId, editDate, replyMarkup);
      }
    });
  }

  @Override
  public void onMessageOpened (final long chatId, final long messageId) {
    int sentMessageIndex = indexOfSentMessage(chatId, messageId);
    if (sentMessageIndex != -1) {
      TD.setMessageOpened(sentMessages.get(sentMessageIndex));
      return;
    }
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        updateMessageOpened(messageId);
      }
    });
  }

  // TGx101 (user 2026-11-24): the other side tapped a big animated emoji — its effect plays here too
  @Override
  public void onAnimatedEmojiMessageClicked (long chatId, long messageId, TdApi.Sticker sticker) {
    tdlib.ui().post(() -> {
      if (loader.getChatId() != chatId) return;
      int index = adapter.indexOfMessageContainer(messageId);
      if (index == -1) return;
      TGMessage item = adapter.getItem(index);
      if (item instanceof org.thunderdog.challegram.data.TGMessageSticker) {
        ((org.thunderdog.challegram.data.TGMessageSticker) item).tgx101PlayEffect(sticker, true);
      }
    });
  }

  @Override
  public void onMessageUnreadReactionsChanged (long chatId, long messageId, @Nullable TdApi.UnreadReaction[] unreadReactions, int unreadReactionCount) {
    int sentMessageIndex = indexOfSentMessage(chatId, messageId);
    if (sentMessageIndex != -1) {
      sentMessages.get(sentMessageIndex).unreadReactions = unreadReactions;
      return;
    }
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        updateMessageUnreadReactions(messageId, unreadReactions);
      }
    });
  }

  @Override
  public void onMessageInteractionInfoChanged (long chatId, long messageId, @Nullable TdApi.MessageInteractionInfo interactionInfo) {
    int sentMessageIndex = indexOfSentMessage(chatId, messageId);
    if (sentMessageIndex != -1) {
      sentMessages.get(sentMessageIndex).interactionInfo = interactionInfo;
      return;
    }
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        updateMessageInteractionInfo(messageId, interactionInfo);
      }
    });
  }

  @Override
  public void onMessagePinned (long chatId, long messageId, boolean isPinned) {
    int sentMessageIndex = indexOfSentMessage(chatId, messageId);
    if (sentMessageIndex != -1) {
      sentMessages.get(sentMessageIndex).isPinned = isPinned;
      return;
    }
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        updateMessageIsPinned(messageId, isPinned);
      }
    });
  }

  @Override
  public void onMessageMentionRead (final long chatId, final long messageId) {
    int sentMessageIndex = indexOfSentMessage(chatId, messageId);
    if (sentMessageIndex != -1) {
      sentMessages.get(sentMessageIndex).containsUnreadMention = false;
      return;
    }
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        updateMessageMentionRead(messageId);
      }
    });
  }

  @Override
  public void onMessagesDeleted (final long chatId, final long[] messageIds) {
    tdlib.ui().post(() -> {
      if (loader.getChatId() == chatId) {
        updateMessagesDeleted(chatId, messageIds);
      }
    });
  }

  @Override
  public void onMessageThreadReadOutbox (long chatId, TdApi.MessageTopic topicId, long lastReadOutboxMessageId) {
    if (chatId == loader.getChatId() && Td.equalsTo(topicId, loader.getMessageTopicId())) {
      TdApi.Chat chat = tdlib.chat(chatId);
      long lastGlobalReadOutboxMessageId = chat != null ? chat.lastReadOutboxMessageId : 0;
      if (lastReadOutboxMessageId > lastGlobalReadOutboxMessageId) {
        updateChatReadOutbox(lastReadOutboxMessageId);
      }
    }
  }

  private void checkMessageThreadReplyCounter () {
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread == null || inSpecialMode() || loader.canLoadTop() || loader.canLoadBottom())
      return;
    int messageCount = getActiveMessageCount();
    if (messageCount > 10000)
      return;
    int replyCount = 0;
    for (int index = 0; index < messageCount; index++) {
      replyCount += adapter.getItem(index).getMessageCount();
    }
    messageThread.updateReplyCount(replyCount);
  }

  private void checkMessageThreadUnreadCounter () {
    if (manager != null) {
      checkMessageThreadUnreadCounter(manager.findFirstVisibleItemPosition());
    }
  }

  private void checkMessageThreadUnreadCounter (int firstVisibleItemPosition) {
    ThreadInfo messageThread = loader.getMessageThread();
    if (messageThread == null || inSpecialMode() || !isFocused || firstVisibleItemPosition == -1)
      return;
    if (loader.canLoadBottom()) {
      if (messageThread.getUnreadMessageCount() == ThreadInfo.UNKNOWN_UNREAD_MESSAGE_COUNT) {
        View view = manager.findViewByPosition(firstVisibleItemPosition);
        if (view instanceof MessageProvider) {
          TGMessage message = ((MessageProvider) view).getMessage();
          messageThread.updateReadInbox(message.getBiggestId());
        }
        return;
      }
      long lastReadInboxMessageId = messageThread.getLastReadInboxMessageId();
      long maxReadInboxMessageId = lastReadInboxMessageId;
      int readMessageCount = 0;
      for (int index = firstVisibleItemPosition; index < manager.getItemCount(); index++) {
        View view = manager.findViewByPosition(index);
        if (!(view instanceof MessageProvider))
          continue;
        TGMessage message = ((MessageProvider) view).getMessage();
        if (message.isOutgoing())
          continue;
        if (message.isThreadHeader())
          break;
        long inboxMessageId = message.getBiggestId();
        if (inboxMessageId <= lastReadInboxMessageId)
          break;
        maxReadInboxMessageId = Math.max(maxReadInboxMessageId, inboxMessageId);
        readMessageCount += 1 + message.getMessageCountBetween(lastReadInboxMessageId, inboxMessageId);
      }
      if (maxReadInboxMessageId > lastReadInboxMessageId) {
        int unreadMessageCount;
        if (messageThread.getUnreadMessageCount() > readMessageCount) {
          unreadMessageCount = messageThread.getUnreadMessageCount() - readMessageCount;
        } else {
          unreadMessageCount = ThreadInfo.UNKNOWN_UNREAD_MESSAGE_COUNT;
        }
        messageThread.updateReadInbox(maxReadInboxMessageId, unreadMessageCount);
      }
    } else {
      if (firstVisibleItemPosition == 0) {
        messageThread.markAsRead();
        return;
      }
      long lastReadInboxMessageId = messageThread.getLastReadInboxMessageId();
      View firstVisibleItemView = manager.findViewByPosition(firstVisibleItemPosition);
      if (firstVisibleItemView instanceof MessageProvider) {
        TGMessage firstVisibleMessage = ((MessageProvider) firstVisibleItemView).getMessage();
        lastReadInboxMessageId = Math.max(lastReadInboxMessageId, firstVisibleMessage.getBiggestId());
      }
      int unreadMessageCount = 0;
      int messageCount = getActiveMessageCount();
      for (int index = 0; index < messageCount; index++) {
        TGMessage message = adapter.getItem(index);
        if (message.isOutgoing())
          continue;
        if (message.isThreadHeader())
          break;
        long inboxMessageId = message.getBiggestId();
        if (inboxMessageId <= lastReadInboxMessageId)
          break;
        unreadMessageCount += 1 + message.getMessageCountBetween(lastReadInboxMessageId, inboxMessageId);
      }
      messageThread.updateReadInbox(lastReadInboxMessageId, unreadMessageCount);
    }
  }

  // Colors

  public final int getOverlayColor (@ColorId int plainModeColorId, @ColorId int bubbleColorId, @ColorId int bubbleNoWallpaperColorId, @PropertyId int overridePropertyId) {
    if (!useBubbles())
      return Theme.getColor(plainModeColorId);
    float transparency = controller().wallpaper().getBackgroundTransparency();
    if (transparency == 1f) {
      return Theme.getColor(bubbleNoWallpaperColorId);
    } else {
      int color = Theme.getColor(bubbleColorId);
      float override = Theme.getOverrideProperty(overridePropertyId);
      if (override > 0f)
        color = ColorUtils.fromToArgb(color, controller().wallpaper().getDefaultOverlayColor(color, false), override);
      if (transparency > 0f)
        color = ColorUtils.fromToArgb(color, Theme.getColor(bubbleNoWallpaperColorId), transparency);
      return color;
    }
  }

  public final int getColor (@ColorId int plainModeColorId, @ColorId int bubbleColorId, @ColorId int bubbleNoWallpaperColorId, @PropertyId int overridePropertyId) {
    if (!useBubbles())
      return Theme.getColor(plainModeColorId);
    float transparency = controller().wallpaper().getBackgroundTransparency();
    if (transparency == 1f) {
      return Theme.getColor(bubbleNoWallpaperColorId);
    } else {
      int color = Theme.getColor(bubbleColorId);
      float override = Theme.getOverrideProperty(overridePropertyId);
      if (override > 0f)
        color = ColorUtils.fromToArgb(color, controller().wallpaper().getDefaultOverlayColor(color, true), override);
      if (transparency > 0f)
        color = ColorUtils.fromToArgb(color, Theme.getColor(bubbleNoWallpaperColorId), transparency);
      return color;
    }
  }
}
