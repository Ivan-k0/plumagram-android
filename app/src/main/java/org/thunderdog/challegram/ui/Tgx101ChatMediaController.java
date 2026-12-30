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
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.Tgx101ChatMedia;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * TGx101 (4PDA 2026-12-30 «настоящие лабиринты… одно подменю, в нём второе, в нём третье»): what downloads and plays by itself,
 * all on one screen — channels, groups and private chats, or one channel (⋮). The choices open at the row. These were menus
 * over menus: each choice put two more windows on top, and Back went through all of them with the old values.
 */
public class Tgx101ChatMediaController extends RecyclerViewController<Long> implements View.OnClickListener {
  public Tgx101ChatMediaController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private static final int[] PARTS = {R.id.btn_tgx101ChatMediaPhoto, R.id.btn_tgx101ChatMediaVideo, R.id.btn_tgx101ChatMediaLimit, R.id.btn_tgx101ChatMediaAutoplay};
  private static final int[] PART_NAMES = {R.string.Tgx101ChatMediaPhoto, R.string.Tgx101ChatMediaVideo, R.string.Tgx101ChatMediaLimit, R.string.Tgx101ChatMediaAutoplay};

  private SettingsAdapter adapter;
  private String[] keys;

  /** the chat, 0 — all the chats by kind */
  private long chatId () {
    Long chatId = getArguments();
    return chatId != null ? chatId : 0;
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101ChatMedia;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(chatId() != 0 ? R.string.Tgx101ChatMedia : R.string.Tgx101TypeMediaTitle);
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    final long chatId = chatId();
    keys = chatId != 0 ? new String[] {Tgx101ChatMedia.chatKey(tdlib, chatId)} :
      new String[] {Tgx101ChatMedia.typeKey(Tgx101ChatMedia.TYPE_CHANNELS), Tgx101ChatMedia.typeKey(Tgx101ChatMedia.TYPE_GROUPS), Tgx101ChatMedia.typeKey(Tgx101ChatMedia.TYPE_PRIVATE)};
    final int[] headers = {R.string.Tgx101TypeMediaChannels, R.string.Tgx101TypeMediaGroups, R.string.Tgx101TypeMediaPrivate};
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        int part = partOf(item.getId());
        if (part == -1) return;
        view.setDataColorId(ColorId.textNeutral); // a value in the accent, as in MagiX
        view.setData(Tgx101ChatMedia.valueName(keys[item.getIntValue()], part));
      }
    };
    List<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    for (int k = 0; k < keys.length; k++) {
      if (chatId == 0) items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, headers[k]));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      for (int part = 0; part < PARTS.length; part++) {
        if (part > 0) items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, PARTS[part], 0, PART_NAMES[part]).setIntValue(k));
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, chatId != 0 ?
      Lang.getString(R.string.Tgx101ChatMediaHint, Tgx101ChatMedia.autoplayModeName(Tgx101ChatMedia.autoplayMode())) :
      Lang.getString(R.string.Tgx101TypeMediaHint) + "\n\n" + Lang.getString(R.string.Tgx101TypeMediaSheetHint), false));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101ChatMediaReset, 0, R.string.Tgx101ChatMediaReset));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    adapter.setItems(items, false);
    recyclerView.setAdapter(adapter);
  }

  private static int partOf (int id) {
    for (int part = 0; part < PARTS.length; part++) if (PARTS[part] == id) return part;
    return -1;
  }

  private void updateValues () {
    for (int part : PARTS) adapter.updateAllValuedSettingsById(part);
  }

  @Override
  public void onClick (View v) {
    if (v.getId() == R.id.btn_tgx101ChatMediaReset) {
      for (String key : keys) Tgx101ChatMedia.reset(key);
      updateValues();
      return;
    }
    final int part = partOf(v.getId());
    if (part == -1 || !(v.getTag() instanceof ListItem)) return;
    final String key = keys[((ListItem) v.getTag()).getIntValue()];
    Tgx101ChoiceDrop.choose(this, v, null, Tgx101ChatMedia.valueNames(part), null, Tgx101ChatMedia.value(key, part), which -> {
      Tgx101ChatMedia.setValue(key, part, which);
      updateValues();
    });
  }
}
