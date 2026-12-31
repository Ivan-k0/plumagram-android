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

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.DoubleTextWrapper;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.widget.EmptySmartView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import tgx.td.ChatId;
import tgx.td.Td;

/**
 * TGx101 (a user's report 2026-12-29, «в оффе как?»): whom to ban is picked among the group's or the channel's members — it
 * offered one's own contacts, who mostly aren't there. The search looks through the members, and below them, in a section of
 * its own, everyone else: a person can be shut out before they come.
 */
public class Tgx101BanMemberController extends RecyclerViewController<Tgx101BanMemberController.Args> implements View.OnClickListener {
  public interface Delegate {
    void onPicked (Tgx101BanMemberController c, View view, TdApi.MessageSender senderId);
  }

  public static class Args {
    final TdApi.Chat chat;
    final Delegate delegate;

    public Args (TdApi.Chat chat, Delegate delegate) {
      this.chat = chat;
      this.delegate = delegate;
    }
  }

  private static final int FIRST_PAGE = 50, PAGE = 200, FOUND = 50, FOUND_OUTSIDE = 20;
  private static final long TYPING_DELAY = 250;

  private DoubleHeaderView headerCell;
  private SettingsAdapter adapter;

  private final List<DoubleTextWrapper> members = new ArrayList<>();
  private final Set<Long> memberIds = new HashSet<>();
  private int offset;
  private boolean loading, endReached, loadedOnce;

  // null: not searching
  private List<DoubleTextWrapper> found, foundOutside;
  private String query = "";
  private int searchId;

  public Tgx101BanMemberController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101BanMember;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.BanMember);
  }

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  @Override
  public boolean needAsynchronousAnimation () {
    return !loadedOnce;
  }

  @Override
  public long getAsynchronousAnimationTimeout (boolean fastAnimation) {
    return 400;
  }

  @Override
  protected int getRecyclerBackground () {
    return ColorId.filling;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    headerCell = new DoubleHeaderView(context);
    headerCell.setThemedTextColor(this);
    headerCell.initWithMargin(Screen.dp(49f), true);
    headerCell.setTitle(getName());
    headerCell.setSubtitle(tdlib.chatTitle(getArgumentsStrict().chat));
    adapter = new SettingsAdapter(this);
    recyclerView.setItemAnimator(null);
    recyclerView.setAdapter(adapter);
    recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrollStateChanged (@NonNull RecyclerView list, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_DRAGGING) hideSoftwareKeyboard();
      }

      @Override
      public void onScrolled (@NonNull RecyclerView list, int dx, int dy) {
        LinearLayoutManager manager = (LinearLayoutManager) list.getLayoutManager();
        if (found == null && manager != null && manager.findLastVisibleItemPosition() + 15 >= members.size()) loadMore();
      }
    });
    buildCells();
    loadMore();
  }

  private boolean isChannel () {
    return tdlib.isChannel(getArgumentsStrict().chat.id);
  }

  // Members

  private void loadMore () {
    if (loading || endReached) return;
    loading = true;
    long supergroupId = ChatId.toSupergroupId(getArgumentsStrict().chat.id);
    tdlib.send(new TdApi.GetSupergroupMembers(supergroupId, new TdApi.SupergroupMembersFilterRecent(), offset, offset == 0 ? FIRST_PAGE : PAGE), (result, error) -> runOnUiThreadOptional(() -> {
      loading = false;
      if (error != null) {
        endReached = true;
        UI.showError(error);
      } else {
        offset += result.members.length;
        endReached = result.members.length == 0 || offset >= result.totalCount;
        addMembers(result.members, members, memberIds);
      }
      if (found == null) buildCells();
      if (!loadedOnce) {
        loadedOnce = true;
        executeScheduledAnimation();
      }
      if (members.size() < FIRST_PAGE / 2) loadMore(); // a page of admins only leaves nothing to scroll
    }));
  }

  /** @param ids gets everyone, those who can't be banned too: they aren't offered as strangers either */
  private void addMembers (TdApi.ChatMember[] from, List<DoubleTextWrapper> out, Set<Long> ids) {
    TdApi.ChatMemberStatus myStatus = tdlib.chatStatus(getArgumentsStrict().chat.id);
    for (TdApi.ChatMember member : from) {
      if (!ids.add(Td.getSenderId(member.memberId))) continue;
      if (tdlib.isSelfSender(member.memberId) || myStatus != null && TD.canRestrictMember(myStatus, member.status) == TD.RESTRICT_MODE_NONE) continue;
      out.add(DoubleTextWrapper.valueOf(tdlib, member, false, true));
    }
  }

  // Search

  private void search (String text) {
    String q = text.trim();
    if (q.equals(query)) return;
    query = q;
    int id = ++searchId;
    if (q.isEmpty()) {
      found = foundOutside = null;
      buildCells();
      return;
    }
    UI.post(() -> {
      if (id == searchId && !isDestroyed()) request(id, q);
    }, TYPING_DELAY);
  }

  private void request (int id, String q) {
    tdlib.send(new TdApi.SearchChatMembers(getArgumentsStrict().chat.id, q, FOUND, null), (result, error) -> runOnUiThreadOptional(() -> {
      if (id != searchId) return;
      List<DoubleTextWrapper> list = new ArrayList<>();
      Set<Long> ids = new HashSet<>();
      if (result != null) addMembers(result.members, list, ids);
      found = list;
      foundOutside = new ArrayList<>();
      buildCells();
      scrollToTop();
      ids.addAll(memberIds);
      tdlib.send(new TdApi.SearchContacts(q, FOUND_OUTSIDE), (users, usersError) -> runOnUiThreadOptional(() -> {
        if (id == searchId && users != null) addOutside(users.userIds, ids);
      }));
      tdlib.send(new TdApi.SearchChats(q, null, FOUND_OUTSIDE), (chats, chatsError) -> runOnUiThreadOptional(() -> {
        if (id == searchId && chats != null) addOutside(chats.chatIds, ids);
      }));
      tdlib.send(new TdApi.SearchPublicChats(q, null), (chats, chatsError) -> runOnUiThreadOptional(() -> {
        if (id == searchId && chats != null) addOutside(chats.chatIds, ids);
      }));
    }));
  }

  /** a private chat's id is its user's id */
  private void addOutside (long[] chatIds, Set<Long> ids) {
    boolean added = false;
    for (long chatId : chatIds) {
      if (chatId == getArgumentsStrict().chat.id || ChatId.isSecret(chatId) || ChatId.isBasicGroup(chatId) || ids.contains(chatId)) continue;
      DoubleTextWrapper item;
      if (ChatId.isUserChat(chatId)) {
        TdApi.User user = tdlib.cache().user(ChatId.toUserId(chatId));
        if (user == null || tdlib.isSelfUserId(user.id) || isChannel() && TD.isBot(user)) continue;
        item = new DoubleTextWrapper(tdlib, user.id, true);
      } else {
        TdApi.Chat chat = tdlib.chat(chatId);
        if (chat == null || isChannel()) continue; // a channel is read by people only
        item = new DoubleTextWrapper(tdlib, chat);
      }
      ids.add(chatId);
      foundOutside.add(item);
      added = true;
    }
    if (added) buildCells();
  }

  // Cells

  private void buildCells () {
    if (adapter == null) return;
    List<ListItem> items = new ArrayList<>();
    for (DoubleTextWrapper member : found != null ? found : members) items.add(cell(member));
    if (foundOutside != null && !foundOutside.isEmpty()) {
      if (!items.isEmpty()) items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.GlobalSearch));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      for (DoubleTextWrapper item : foundOutside) items.add(cell(item));
    }
    if (items.isEmpty()) {
      items.add(found == null && !endReached ? new ListItem(ListItem.TYPE_SMART_PROGRESS) :
        new ListItem(ListItem.TYPE_SMART_EMPTY).setIntValue(EmptySmartView.MODE_EMPTY_MEMBERS).setBoolValue(isChannel()));
    }
    adapter.setItems(items, false);
  }

  private static ListItem cell (DoubleTextWrapper data) {
    return new ListItem(ListItem.TYPE_CHAT_SMALL, R.id.user, 0, 0).setData(data);
  }

  private void scrollToTop () {
    LinearLayoutManager manager = (LinearLayoutManager) getRecyclerView().getLayoutManager();
    if (manager != null) manager.scrollToPositionWithOffset(0, 0);
  }

  @Override
  public void onClick (View v) {
    ListItem item = (ListItem) v.getTag();
    if (item == null || !(item.getData() instanceof DoubleTextWrapper)) return;
    TdApi.MessageSender senderId = ((DoubleTextWrapper) item.getData()).getSenderId();
    if (senderId == null) return;
    hideSoftwareKeyboard();
    getArgumentsStrict().delegate.onPicked(this, v, senderId);
  }

  // Header

  @Override
  protected int getMenuId () {
    return R.id.menu_search;
  }

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_search) {
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, this);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_search) {
      openSearchMode();
    } else if (id == R.id.menu_btn_clear) {
      clearSearchInput();
    }
  }

  @Override
  protected void onSearchInputChanged (String text) {
    super.onSearchInputChanged(text);
    search(text);
  }

  @Override
  protected void onLeaveSearchMode () {
    super.onLeaveSearchMode();
    search("");
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    if (inSearchMode()) {
      if (commit) closeSearchMode(null);
      return true;
    }
    return super.performOnBackPressed(fromTop, commit);
  }
}
