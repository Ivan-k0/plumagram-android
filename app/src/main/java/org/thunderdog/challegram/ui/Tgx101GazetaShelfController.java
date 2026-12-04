/*
 * This file is a part of TGx101, a modification of Telegram X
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

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * TGx101 (user 2026-12-04 «пузыри, которые я буду выбирать сам и наполнять их сам каналами, которые я читаю»): the
 * channels of one shelf of «Газета», ticked by hand; each tick is kept at once, the feed gathers the shelf again on return
 */
public class Tgx101GazetaShelfController extends RecyclerViewController<Integer> implements View.OnClickListener {
  public Tgx101GazetaShelfController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101GazetaShelf;
  }

  @Override
  public CharSequence getName () {
    Tgx101Gazeta.Shelf shelf = shelf();
    return shelf != null ? shelf.name : Lang.getString(R.string.Tgx101GazetaShelf);
  }

  private SettingsAdapter adapter;

  private @androidx.annotation.Nullable Tgx101Gazeta.Shelf shelf () {
    List<Tgx101Gazeta.Shelf> all = Tgx101Gazeta.shelves(tdlib);
    int at = getArgumentsStrict();
    return at >= 0 && at < all.size() ? all.get(at) : null;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this);
    recyclerView.setAdapter(adapter);
    Tgx101Gazeta.allChannels(tdlib, true, all -> {
      if (isDestroyed()) return;
      Tgx101Gazeta.Shelf shelf = shelf();
      Set<Long> on = new LinkedHashSet<>();
      if (shelf != null) for (long id : shelf.chatIds) on.add(id);
      List<ListItem> items = new ArrayList<>();
      items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
      items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, Lang.getString(R.string.Tgx101GazetaChannelsN, all.length)));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      boolean first = true;
      for (long chatId : all) {
        if (!first) items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        first = false;
        items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR, R.id.btn_tgx101GazetaChannel, 0, tdlib.chatTitle(chatId), on.contains(chatId)).setLongId(chatId).setLongValue(chatId));
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101GazetaShelfHint));
      adapter.setItems(items, false);
    });
  }

  @Override
  public void onClick (View v) {
    if (v.getId() != R.id.btn_tgx101GazetaChannel) return;
    ListItem item = (ListItem) v.getTag();
    boolean on = adapter.toggleView(v);
    List<Tgx101Gazeta.Shelf> all = Tgx101Gazeta.shelves(tdlib);
    int at = getArgumentsStrict();
    if (at < 0 || at >= all.size()) return;
    Tgx101Gazeta.Shelf shelf = all.get(at);
    Set<Long> ids = new LinkedHashSet<>();
    for (long id : shelf.chatIds) ids.add(id);
    if (on) ids.add(item.getLongId());
    else ids.remove(item.getLongId());
    long[] arr = new long[ids.size()];
    int i = 0;
    for (long id : ids) arr[i++] = id;
    shelf.chatIds = arr;
    Tgx101Gazeta.setShelves(tdlib, all);
  }
}
