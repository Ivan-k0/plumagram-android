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

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * TGx101 «Газета» settings (user 2026-10-27). The look belongs to the profile switched on by ☀/☾ in the feed's header
 * (light or dark): font size, colour of the posts, photos as is or a thumbnail, pictures' brightness and saturation,
 * how long posts fold. For both: reactions, stars, the bird, the archived channels, and every subscribed channel
 * with a tick — «Select all» / «Deselect all» on top of the list.
 */
public class Tgx101GazetaSettingsController extends RecyclerViewController<Void> implements View.OnClickListener {
  public Tgx101GazetaSettingsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private @androidx.annotation.Nullable Tgx101GazetaController feed;

  public Tgx101GazetaSettingsController setFeed (Tgx101GazetaController feed) {
    this.feed = feed;
    return this;
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101GazetaSettings;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.Tgx101GazetaSettings);
  }

  private SettingsAdapter adapter;
  private long[] channels = new long[0];

  private static int[] paletteNames () {
    return Tgx101Gazeta.profile() == Tgx101Gazeta.PROFILE_DARK ? Tgx101Gazeta.DARK_PALETTE_NAMES : Tgx101Gazeta.LIGHT_PALETTE_NAMES;
  }

  private static String foldName (int fold) {
    return fold == Tgx101Gazeta.FOLD_NONE ? Lang.getString(R.string.Tgx101GazetaFoldFull) : Lang.getString(R.string.Tgx101GazetaFoldLines, 9);
  }

  private static String pictureName () {
    int b = Tgx101Gazeta.brightness(), s = Tgx101Gazeta.saturation();
    for (int i = 0; i < Tgx101Gazeta.PICTURE_PRESETS.length; i++) {
      if (Tgx101Gazeta.PICTURE_PRESETS[i][0] == b && Tgx101Gazeta.PICTURE_PRESETS[i][1] == s) return Lang.getString(Tgx101Gazeta.PICTURE_PRESET_NAMES[i]);
    }
    return Lang.getString(R.string.Tgx101GazetaPicCustom, b, s);
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected SettingHolder initCustom (android.view.ViewGroup parent) {
        return new SettingHolder(buildShelfRow(parent.getContext()));
      }

      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        int id = item.getId();
        if (id == R.id.btn_tgx101GazetaColor) {
          view.setData(Lang.getString(paletteNames()[Tgx101Gazeta.paletteIndex()]));
        } else if (id == R.id.btn_tgx101GazetaPhotos) {
          view.setData(Lang.getString(Tgx101Gazeta.photos() == Tgx101Gazeta.PHOTOS_THUMB ? R.string.Tgx101GazetaPhotosThumb : Tgx101Gazeta.photos() == Tgx101Gazeta.PHOTOS_PAPER ? R.string.Tgx101GazetaPhotosPaper : R.string.Tgx101GazetaPhotosAsIs));
        } else if (id == R.id.btn_tgx101GazetaPicture) {
          view.setData(pictureName());
        } else if (id == R.id.btn_tgx101GazetaFold) {
          view.setData(foldName(Tgx101Gazeta.fold()));
        } else if (id == R.id.btn_tgx101GazetaChannelOrder) {
          view.setData(sortName(sortMode()));
        } else if (id == R.id.btn_tgx101GazetaReactions) {
          view.getToggler().setRadioEnabled(Tgx101Gazeta.reactions(), isUpdate);
        } else if (id == R.id.btn_tgx101GazetaStars) {
          view.getToggler().setRadioEnabled(Tgx101Gazeta.stars(), isUpdate);
        } else if (id == R.id.btn_tgx101GazetaComments) {
          view.getToggler().setRadioEnabled(Tgx101Gazeta.comments(), isUpdate);
        } else if (id == R.id.btn_tgx101GazetaBird) {
          view.getToggler().setRadioEnabled(Tgx101Gazeta.bird(), isUpdate);
        } else if (id == R.id.btn_tgx101GazetaArchive) {
          view.getToggler().setRadioEnabled(Tgx101Gazeta.withArchive(tdlib), isUpdate);
        } else if (id == R.id.btn_tgx101GazetaKeepScreen) {
          view.getToggler().setRadioEnabled(Tgx101Gazeta.keepScreenOn(), isUpdate);
        }
      }
    };
    recyclerView.setAdapter(adapter);
    build();
  }

  private void build () {
    Tgx101Gazeta.allChannels(tdlib, Tgx101Gazeta.withArchive(tdlib), all -> {
      if (isDestroyed()) return;
      channels = all;
      render();
    });
  }

  // (user 2026-12-11 «в газете нет поиска по каналам… добавь удобный поиск; выбранные каналы должны идти первыми, с
  // галочками, чтобы было видно сразу»): a search in the header and in the list; the ticked channels go first — ordered
  // when the screen is made or searched, not on each tick, so a row doesn't jump away from the finger
  private @Nullable String searchQuery;

  @Override
  protected int getMenuId () {
    return R.id.menu_search;
  }

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  @Override
  protected int getSearchHint () {
    return R.string.Tgx101GazetaSearchHint;
  }

  @Override
  public void fillMenuItems (int id, org.thunderdog.challegram.navigation.HeaderView header, android.widget.LinearLayout menu) {
    if (id == R.id.menu_search) {
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, this);
    }
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_search) {
      if (headerView != null) headerView.openSearchMode();
    } else if (id == R.id.menu_btn_clear) {
      clearSearchInput();
    }
  }

  @Override
  protected void onSearchInputChanged (String query) {
    super.onSearchInputChanged(query);
    String q = query != null ? query.trim() : "";
    searchQuery = q.isEmpty() ? null : q;
    render();
  }

  @Override
  protected void onLeaveSearchMode () {
    searchQuery = null;
    render();
  }

  private boolean matches (long chatId, String q) {
    String title = tdlib.chatTitle(chatId);
    if (title != null && title.toLowerCase().contains(q)) return true;
    String username = tdlib.chatUsername(chatId);
    return username != null && username.toLowerCase().contains(q.startsWith("@") ? q.substring(1) : q);
  }

  // (user 2026-12-11 «сортировку по алфавиту, сначала отмеченные, и можно по количеству подписчиков»): the order
  // inside the ticked and the unticked; the subscriber counts TDLib doesn't know yet are asked once, then the list again
  private static final int SORT_CHATS = 0, SORT_NAME = 1, SORT_SUBSCRIBERS = 2;
  private final java.util.Set<Long> askedCounts = new java.util.HashSet<>();
  private int countsPending;

  private static int sortMode () {
    return org.thunderdog.challegram.unsorted.Settings.instance().pmc().getInt("tgx101_gazeta_channel_sort", SORT_NAME);
  }

  private static String sortName (int mode) {
    return Lang.getString(mode == SORT_SUBSCRIBERS ? R.string.Tgx101GazetaOrderSubscribers : mode == SORT_CHATS ? R.string.Tgx101GazetaOrderChats : R.string.Tgx101GazetaOrderName);
  }

  private int subscribers (long chatId) {
    TdApi.Supergroup sg = tdlib.chatToSupergroup(chatId);
    if (sg == null) return 0;
    if (sg.memberCount > 0) return sg.memberCount;
    TdApi.SupergroupFullInfo full = tdlib.cache().supergroupFull(sg.id, false);
    if (full != null) return full.memberCount;
    if (askedCounts.add(chatId)) {
      countsPending++;
      tdlib.client().send(new TdApi.GetSupergroupFullInfo(sg.id), result -> runOnUiThreadOptional(() -> {
        if (--countsPending == 0 && sortMode() == SORT_SUBSCRIBERS) render();
      }));
    }
    return 0;
  }

  private void sortChannels (List<Long> ids) {
    int mode = sortMode();
    if (mode == SORT_NAME) {
      java.text.Collator collator = java.text.Collator.getInstance();
      collator.setStrength(java.text.Collator.PRIMARY);
      java.util.Map<Long, String> names = new java.util.HashMap<>();
      for (long id : ids) names.put(id, sortableTitle(tdlib.chatTitle(id)));
      java.util.Collections.sort(ids, (a, b) -> collator.compare(names.get(a), names.get(b)));
    } else if (mode == SORT_SUBSCRIBERS) {
      java.util.Map<Long, Integer> counts = new java.util.HashMap<>();
      for (long id : ids) counts.put(id, subscribers(id));
      java.util.Collections.sort(ids, (a, b) -> Integer.compare(counts.get(b), counts.get(a)));
    }
  }

  // «🇺🇦 ОБМІН ВАЛЮТ» sorts by «О»: flags, emoji and quotes in front of a name don't count
  private static String sortableTitle (String title) {
    if (title == null) return "";
    int i = 0;
    while (i < title.length()) {
      int cp = title.codePointAt(i);
      if (Character.isLetterOrDigit(cp)) break;
      i += Character.charCount(cp);
    }
    return i < title.length() ? title.substring(i) : title;
  }

  private void render () {
    {
      long[] all = channels;
      Set<Long> off = Tgx101Gazeta.excluded(tdlib);
      Tgx101Gazeta.Shelf editing = editingShelf();
      java.util.Set<Long> inShelf = new java.util.HashSet<>();
      if (editing != null) for (long id : editing.chatIds) inShelf.add(id);
      List<ListItem> items = new ArrayList<>();
      items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101GazetaLook, R.drawable.baseline_palette_24, R.string.Tgx101GazetaLook));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101GazetaLookHint));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101GazetaReactions, 0, R.string.Tgx101GazetaReactions));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101GazetaStars, 0, R.string.Tgx101GazetaStars));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101GazetaComments, 0, R.string.Tgx101GazetaComments));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101GazetaBird, 0, R.string.Tgx101GazetaBird));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101GazetaArchive, 0, R.string.Tgx101GazetaArchive));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_tgx101GazetaKeepScreen, 0, R.string.Tgx101GazetaKeepScreen));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      java.util.List<Tgx101Gazeta.Topic> topics = Tgx101Gazeta.topics(tdlib);
      if (!topics.isEmpty()) {
        items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.Tgx101GazetaTopics));
        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
        for (int i = 0; i < topics.size(); i++) {
          if (i > 0) items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101GazetaTopic, R.drawable.baseline_close_24, topics.get(i).title).setIntValue(i));
        }
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101GazetaTopicsHint));
      }
      List<Long> on = new ArrayList<>(), rest = new ArrayList<>();
      for (long chatId : all) ((editing != null ? inShelf.contains(chatId) : !off.contains(chatId)) ? on : rest).add(chatId);
      sortChannels(on);
      sortChannels(rest);
      List<Long> order = new ArrayList<>(on);
      order.addAll(rest);
      if (searchQuery != null) {
        // searching: only the channels found, ticked first
        String q = searchQuery.toLowerCase();
        List<ListItem> found = new ArrayList<>();
        found.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
        List<Long> hits = new ArrayList<>();
        for (long chatId : order) if (matches(chatId, q)) hits.add(chatId);
        if (hits.isEmpty()) {
          found.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, Lang.getString(R.string.Tgx101GazetaSearchNone), false));
        } else {
          found.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, Lang.getString(R.string.Tgx101GazetaSearchFound, hits.size()), false));
          found.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
          for (int i = 0; i < hits.size(); i++) {
            long chatId = hits.get(i);
            if (i > 0) found.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
            found.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR, R.id.btn_tgx101GazetaChannel, 0, tdlib.chatTitle(chatId), editing != null ? inShelf.contains(chatId) : !off.contains(chatId)).setLongId(chatId).setLongValue(chatId));
          }
          found.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        }
        adapter.setItems(found, false);
        return;
      }
      items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, Lang.getString(R.string.Tgx101GazetaChannelsN, all.length)));
      // (user 2026-12-04 «там, где каналы, нашу сортировку с пузырями и плюсиком»): «Все» — the feed's channels; a
      // collection — the channels ticked are its own; «+» — a new one
      items.add(new ListItem(ListItem.TYPE_CUSTOM_SINGLE));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101GazetaSearch, R.drawable.baseline_search_24, R.string.Tgx101GazetaSearch));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_tgx101GazetaChannelOrder, R.drawable.tgx101_sort_24, R.string.Tgx101GazetaOrder));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101GazetaSelectAll, R.drawable.baseline_done_all_24, R.string.Tgx101GazetaSelectAll));
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_tgx101GazetaSelectNone, R.drawable.baseline_remove_circle_24, R.string.Tgx101GazetaSelectNone));
      for (long chatId : order) {
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR, R.id.btn_tgx101GazetaChannel, 0, tdlib.chatTitle(chatId), editing != null ? inShelf.contains(chatId) : !off.contains(chatId)).setLongId(chatId).setLongValue(chatId));
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      adapter.setItems(items, false);
    }
  }

  private void setAll (boolean on) {
    Tgx101Gazeta.Shelf editing = editingShelf();
    if (editing != null) {
      editShelf(ids -> {
        if (on) for (long id : channels) ids.add(id);
        else ids.clear();
      });
      for (ListItem item : adapter.getItems()) {
        if (item.getId() == R.id.btn_tgx101GazetaChannel) item.setSelected(on);
      }
      adapter.notifyDataSetChanged();
      return;
    }
    Set<Long> off = Tgx101Gazeta.excluded(tdlib);
    for (long id : channels) {
      if (on) off.remove(id);
      else off.add(id);
    }
    Tgx101Gazeta.setExcluded(tdlib, off);
    for (ListItem item : adapter.getItems()) {
      if (item.getId() == R.id.btn_tgx101GazetaChannel) item.setSelected(on);
    }
    adapter.notifyDataSetChanged();
  }

  private interface Choice {
    void onChoice (int which);
  }

  private void choose (int titleRes, String[] names, int current, Choice choice) {
    int[] ids = new int[names.length], icons = new int[names.length];
    for (int i = 0; i < names.length; i++) {
      ids[i] = i + 1;
      icons[i] = i == current ? R.drawable.baseline_check_24 : 0;
    }
    showOptions(Lang.getString(titleRes), ids, names, null, icons, (v, id) -> {
      choice.onChoice(id - 1);
      return true;
    });
  }

  @Override
  public void onClick (View v) {
    int id = v.getId();
    if (id == R.id.btn_tgx101GazetaSearch) {
      if (headerView != null) headerView.openSearchMode();
    } else if (id == R.id.btn_tgx101GazetaChannelOrder) {
      int[] modes = {SORT_NAME, SORT_SUBSCRIBERS, SORT_CHATS};
      String[] names = new String[modes.length];
      int current = 0;
      for (int i = 0; i < modes.length; i++) {
        names[i] = sortName(modes[i]);
        if (modes[i] == sortMode()) current = i;
      }
      choose(R.string.Tgx101GazetaOrder, names, current, which -> {
        org.thunderdog.challegram.unsorted.Settings.instance().pmc().putInt("tgx101_gazeta_channel_sort", modes[which]);
        render();
      });
    } else if (id == R.id.btn_tgx101GazetaShelfNew) {
      if (feed != null) feed.addShelf(this);
    } else if (id == R.id.btn_tgx101GazetaLook) {
      navigateTo(new Tgx101GazetaLookController(context, tdlib, feed));
    } else if (id == R.id.btn_tgx101GazetaColor) {
      int[] res = paletteNames();
      String[] names = new String[res.length];
      for (int i = 0; i < res.length; i++) names[i] = Lang.getString(res[i]);
      choose(R.string.Tgx101GazetaColor, names, Tgx101Gazeta.paletteIndex(), which -> {
        Tgx101Gazeta.setPaletteIndex(which);
        adapter.updateValuedSettingById(id);
      });
    } else if (id == R.id.btn_tgx101GazetaPhotos) {
      choose(R.string.Tgx101GazetaPhotos, new String[] {Lang.getString(R.string.Tgx101GazetaPhotosAsIs), Lang.getString(R.string.Tgx101GazetaPhotosThumb), Lang.getString(R.string.Tgx101GazetaPhotosPaper)}, Tgx101Gazeta.photos(), which -> {
        Tgx101Gazeta.setPhotos(which == 2 ? Tgx101Gazeta.PHOTOS_PAPER : which == 1 ? Tgx101Gazeta.PHOTOS_THUMB : Tgx101Gazeta.PHOTOS_AS_IS);
        adapter.updateValuedSettingById(id);
      });
    } else if (id == R.id.btn_tgx101GazetaPicture) {
      // quick sets first, then brightness and saturation one by one
      int n = Tgx101Gazeta.PICTURE_PRESETS.length;
      String[] names = new String[n + 2];
      int current = -1;
      for (int i = 0; i < n; i++) {
        names[i] = Lang.getString(Tgx101Gazeta.PICTURE_PRESET_NAMES[i]);
        if (Tgx101Gazeta.PICTURE_PRESETS[i][0] == Tgx101Gazeta.brightness() && Tgx101Gazeta.PICTURE_PRESETS[i][1] == Tgx101Gazeta.saturation()) current = i;
      }
      names[n] = Lang.getString(R.string.Tgx101GazetaBrightness) + ": " + Tgx101Gazeta.brightness() + "%";
      names[n + 1] = Lang.getString(R.string.Tgx101GazetaSaturation) + ": " + Tgx101Gazeta.saturation() + "%";
      choose(R.string.Tgx101GazetaPicture, names, current, which -> {
        if (which < n) {
          Tgx101Gazeta.setPicture(Tgx101Gazeta.PICTURE_PRESETS[which][0], Tgx101Gazeta.PICTURE_PRESETS[which][1]);
          adapter.updateValuedSettingById(id);
        } else {
          boolean bright = which == n;
          int[] values = bright ? new int[] {20, 30, 40, 50, 60, 70, 80, 90, 100, 110, 120} : new int[] {0, 25, 50, 75, 100, 125, 150};
          String[] labels = new String[values.length];
          int now = bright ? Tgx101Gazeta.brightness() : Tgx101Gazeta.saturation(), at = -1;
          for (int i = 0; i < values.length; i++) {
            labels[i] = values[i] + "%";
            if (values[i] == now) at = i;
          }
          choose(bright ? R.string.Tgx101GazetaBrightness : R.string.Tgx101GazetaSaturation, labels, at, w -> {
            if (bright) Tgx101Gazeta.setPicture(values[w], Tgx101Gazeta.saturation());
            else Tgx101Gazeta.setPicture(Tgx101Gazeta.brightness(), values[w]);
            adapter.updateValuedSettingById(id);
          });
        }
      });
    } else if (id == R.id.btn_tgx101GazetaFold) {
      int[] folds = {Tgx101Gazeta.FOLD_LINES, Tgx101Gazeta.FOLD_NONE};
      String[] names = new String[folds.length];
      int current = -1;
      for (int i = 0; i < folds.length; i++) {
        names[i] = foldName(folds[i]);
        if (folds[i] == Tgx101Gazeta.fold()) current = i;
      }
      choose(R.string.Tgx101GazetaFold, names, current, which -> {
        Tgx101Gazeta.setFold(folds[which]);
        adapter.updateValuedSettingById(id);
      });
    } else if (id == R.id.btn_tgx101GazetaReactions) {
      Tgx101Gazeta.setReactions(adapter.toggleView(v));
    } else if (id == R.id.btn_tgx101GazetaStars) {
      Tgx101Gazeta.setStars(adapter.toggleView(v));
    } else if (id == R.id.btn_tgx101GazetaComments) {
      Tgx101Gazeta.setComments(adapter.toggleView(v));
    } else if (id == R.id.btn_tgx101GazetaKeepScreen) {
      Tgx101Gazeta.setKeepScreenOn(adapter.toggleView(v));
    } else if (id == R.id.btn_tgx101GazetaBird) {
      Tgx101Gazeta.setBird(adapter.toggleView(v));
    } else if (id == R.id.btn_tgx101GazetaArchive) {
      Tgx101Gazeta.setWithArchive(tdlib, adapter.toggleView(v));
      build();
    } else if (id == R.id.btn_tgx101GazetaTopic) {
      ListItem item = (ListItem) v.getTag();
      Tgx101Gazeta.removeTopic(tdlib, item.getIntValue());
      build();
    } else if (id == R.id.btn_tgx101GazetaSelectAll) {
      setAll(true);
    } else if (id == R.id.btn_tgx101GazetaSelectNone) {
      setAll(false);
    } else if (id == R.id.btn_tgx101GazetaChannel && editingShelf() != null) {
      ListItem item = (ListItem) v.getTag();
      boolean on = adapter.toggleView(v);
      editShelf(ids -> {
        if (on) ids.add(item.getLongId());
        else ids.remove(item.getLongId());
      });
    } else if (id == R.id.btn_tgx101GazetaChannel) {
      ListItem item = (ListItem) v.getTag();
      boolean on = adapter.toggleView(v);
      Set<Long> off = Tgx101Gazeta.excluded(tdlib);
      if (on) off.remove(item.getLongId());
      else off.add(item.getLongId());
      Tgx101Gazeta.setExcluded(tdlib, off);
    }
  }

  // ---- the collections' row over the channels

  /** the collection whose channels are ticked below; -1 — the feed's own channels («Все») */
  private int editing = -1;
  private @androidx.annotation.Nullable android.widget.LinearLayout shelfRow;

  private @androidx.annotation.Nullable Tgx101Gazeta.Shelf editingShelf () {
    List<Tgx101Gazeta.Shelf> all = Tgx101Gazeta.shelves(tdlib);
    if (editing < 0 || editing >= all.size() || all.get(editing).folderId != 0) return null;
    return all.get(editing);
  }

  private interface IdsEdit {
    void edit (java.util.Set<Long> ids);
  }

  private void editShelf (IdsEdit edit) {
    List<Tgx101Gazeta.Shelf> all = Tgx101Gazeta.shelves(tdlib);
    if (editing < 0 || editing >= all.size()) return;
    Tgx101Gazeta.Shelf shelf = all.get(editing);
    java.util.Set<Long> ids = new java.util.LinkedHashSet<>();
    for (long id : shelf.chatIds) ids.add(id);
    edit.edit(ids);
    long[] arr = new long[ids.size()];
    int k = 0;
    for (long id : ids) arr[k++] = id;
    shelf.chatIds = arr;
    Tgx101Gazeta.setShelves(tdlib, all);
    if (feed != null) feed.shelfChanged(Tgx101Gazeta.activeShelf(tdlib) == editing);
  }

  private View buildShelfRow (Context context) {
    android.widget.HorizontalScrollView wrap = new android.widget.HorizontalScrollView(context);
    wrap.setHorizontalScrollBarEnabled(false);
    wrap.setOverScrollMode(View.OVER_SCROLL_NEVER);
    shelfRow = new android.widget.LinearLayout(context);
    shelfRow.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    shelfRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
    shelfRow.setPadding(org.thunderdog.challegram.tool.Screen.dp(12f), org.thunderdog.challegram.tool.Screen.dp(4f), org.thunderdog.challegram.tool.Screen.dp(12f), org.thunderdog.challegram.tool.Screen.dp(10f));
    wrap.addView(shelfRow, new android.widget.FrameLayout.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
    wrap.setLayoutParams(new androidx.recyclerview.widget.RecyclerView.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
    fillShelfRow();
    return wrap;
  }

  private void fillShelfRow () {
    if (shelfRow == null) return;
    for (int i = 0; i < shelfRow.getChildCount(); i++) {
      View old = shelfRow.getChildAt(i);
      if (old instanceof org.thunderdog.challegram.widget.CustomEmojiTextView) ((org.thunderdog.challegram.widget.CustomEmojiTextView) old).performDestroy();
    }
    shelfRow.removeAllViews();
    List<Tgx101Gazeta.Shelf> shelves = Tgx101Gazeta.shelves(tdlib);
    if (editing >= shelves.size()) editing = -1;
    int accent = org.thunderdog.challegram.theme.Theme.getColor(org.thunderdog.challegram.theme.ColorId.fillingPositive);
    shelfRow.addView(bubble(Lang.getString(R.string.Tgx101GazetaShelfAll), editing == -1, accent, v -> pickShelf(-1), null));
    for (int i = 0; i < shelves.size(); i++) {
      final int at = i;
      Tgx101Gazeta.Shelf shelf = shelves.get(i);
      shelfRow.addView(bubble(shelf.title(), editing == i, shelf.color, v -> {
        if (shelf.folderId != 0) {
          openShelf(at); // a folder's collection: its channels are the folder's, only its emoji and name change
        } else {
          pickShelf(at);
        }
      }, v -> {
        shelfMenu(at); // (group 2026-12-12 «нет возможности удалить подборку — по долгому удержанию в меню добавь»)
        return true;
      }));
    }
    int plain = org.thunderdog.challegram.theme.Theme.getColor(org.thunderdog.challegram.theme.ColorId.textLight);
    shelfRow.addView(bubble("+", false, plain, v -> {
      if (feed != null) {
        feed.addShelf(this);
      } else {
        openShelf(-1);
      }
    }, null));
  }

  private void shelfMenu (int at) {
    List<Tgx101Gazeta.Shelf> shelves = Tgx101Gazeta.shelves(tdlib);
    if (at < 0 || at >= shelves.size()) return;
    showOptions(shelves.get(at).title(), new int[] {R.id.btn_edit, R.id.btn_delete},
      new String[] {Lang.getString(R.string.Tgx101GazetaShelfEdit), Lang.getString(R.string.Delete)},
      new int[] {OptionColor.NORMAL, OptionColor.RED},
      new int[] {R.drawable.baseline_edit_24, R.drawable.baseline_delete_24}, (v, id) -> {
        if (id == R.id.btn_edit) {
          openShelf(at);
        } else if (id == R.id.btn_delete) {
          List<Tgx101Gazeta.Shelf> now = Tgx101Gazeta.shelves(tdlib);
          if (at >= now.size()) return true;
          int active = Tgx101Gazeta.activeShelf(tdlib);
          now.remove(at);
          Tgx101Gazeta.setShelves(tdlib, now);
          Tgx101Gazeta.setActiveShelf(tdlib, active == at ? -1 : active > at ? active - 1 : active);
          org.thunderdog.challegram.Tgx101Diag.mark("gazeta settings: collection deleted, " + now.size() + " left");
          if (editing == at) editing = -1;
          else if (editing > at) editing--;
          fillShelfRow();
          build();
          if (feed != null) feed.shelfChanged(active == at);
        }
        return true;
      });
  }

  private void openShelf (int at) {
    Tgx101GazetaShelfController c = new Tgx101GazetaShelfController(context, tdlib).setFeed(feed);
    c.setArguments(at);
    navigateTo(c);
  }

  private void pickShelf (int at) {
    if (editing == at) return;
    editing = at;
    fillShelfRow();
    build();
  }

  private android.widget.TextView bubble (CharSequence title, boolean on, int color, View.OnClickListener click, @androidx.annotation.Nullable View.OnLongClickListener hold) {
    org.thunderdog.challegram.widget.CustomEmojiTextView t = new org.thunderdog.challegram.widget.CustomEmojiTextView(context, tdlib);
    t.setText(title);
    t.setSingleLine(true);
    t.setIncludeFontPadding(false);
    t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
    t.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
    t.setPadding(org.thunderdog.challegram.tool.Screen.dp(14f), org.thunderdog.challegram.tool.Screen.dp(7f), org.thunderdog.challegram.tool.Screen.dp(14f), org.thunderdog.challegram.tool.Screen.dp(7f));
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setCornerRadius(org.thunderdog.challegram.tool.Screen.dp(16f));
    if (on) {
      bg.setColor(color);
      t.setTextColor(0xffffffff);
    } else {
      bg.setColor(0);
      bg.setStroke(org.thunderdog.challegram.tool.Screen.dp(1.5f), me.vkryl.core.ColorUtils.alphaColor(.7f, color));
      t.setTextColor(org.thunderdog.challegram.theme.Theme.getColor(org.thunderdog.challegram.theme.ColorId.text));
    }
    t.setBackground(bg);
    t.setOnClickListener(click);
    if (hold != null) t.setOnLongClickListener(hold);
    android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.rightMargin = org.thunderdog.challegram.tool.Screen.dp(6f);
    t.setLayoutParams(lp);
    return t;
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, org.thunderdog.challegram.theme.ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (!areTemp) fillShelfRow(); // the bubbles take their colours when they are made
  }

  @Override
  public void onFocus () {
    super.onFocus();
    fillShelfRow(); // a collection made or changed on its own screen
    if (editingShelf() != null) build();
  }
}
