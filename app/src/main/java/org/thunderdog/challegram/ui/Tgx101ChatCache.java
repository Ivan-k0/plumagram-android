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

import android.os.Build;
import android.util.SparseIntArray;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.RequiresApi;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.Tgx101AutoClean;
import org.thunderdog.challegram.loader.ImageLoader;
import org.thunderdog.challegram.navigation.SettingsWrap;
import org.thunderdog.challegram.navigation.SettingsWrapBuilder;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;

import java.util.ArrayList;

import me.vkryl.android.AnimatorUtils;

/**
 * TGx101 (approved mockup «Кэш» 3, user 2026-10-30): a chat's own cache, from its profile's ⋮ → «Cache» — what of this
 * chat lies in the cache by type, clearing only this chat, and leaving it out of the auto clean.
 */
public final class Tgx101ChatCache {
  private Tgx101ChatCache () { }

  private static final class Group {
    final int id, pluralRes;
    final boolean byDefault;
    final ArrayList<TdApi.FileType> types = new ArrayList<>();
    long size;
    int count;

    Group (int id, int pluralRes, boolean byDefault) {
      this.id = id;
      this.pluralRes = pluralRes;
      this.byDefault = byDefault;
    }
  }

  private static Group groupOf (ArrayList<Group> groups, TdApi.FileType type) {
    int id, plural;
    boolean byDefault = true;
    switch (type.getConstructor()) {
      case TdApi.FileTypePhoto.CONSTRUCTOR: id = R.id.btn_photos; plural = R.string.xPhotos; break;
      case TdApi.FileTypeVideo.CONSTRUCTOR: id = R.id.btn_video; plural = R.string.xVideos; break;
      case TdApi.FileTypeAnimation.CONSTRUCTOR: id = R.id.btn_gifs; plural = R.string.xGIFs; break;
      case TdApi.FileTypeDocument.CONSTRUCTOR: id = R.id.btn_files; plural = R.string.xFiles; break;
      case TdApi.FileTypeAudio.CONSTRUCTOR: id = R.id.btn_music; plural = R.string.xMusicFiles; break;
      case TdApi.FileTypeVoiceNote.CONSTRUCTOR: id = R.id.btn_voice; plural = R.string.xVoiceMessages; break;
      case TdApi.FileTypeVideoNote.CONSTRUCTOR: id = R.id.btn_videoNote; plural = R.string.xVideoMessages; break;
      case TdApi.FileTypeSticker.CONSTRUCTOR: id = R.id.btn_stickers; plural = R.string.xStickers; byDefault = false; break;
      case TdApi.FileTypeProfilePhoto.CONSTRUCTOR: id = R.id.btn_profilePhotos; plural = R.string.xProfilePhotos; byDefault = false; break;
      case TdApi.FileTypeSecretThumbnail.CONSTRUCTOR: return null; // can't be deleted
      default: id = R.id.btn_otherFiles; plural = 0; byDefault = false; break;
    }
    for (Group g : groups) if (g.id == id) return g;
    Group g = new Group(id, plural, byDefault);
    groups.add(g);
    return g;
  }

  /** how long the count may take before the window opens without it: a repeated count comes at once, the first one after a start takes seconds */
  private static final long WAIT = 150;

  public static void show (ViewController<?> c, long chatId) {
    final Sheet sheet = new Sheet(c, chatId);
    UI.post(sheet::open, WAIT);
    c.tdlib().send(new TdApi.GetStorageStatistics(100000), (stats, error) -> {
      ArrayList<Group> groups = new ArrayList<>();
      long total = 0;
      if (stats != null) {
        for (TdApi.StorageStatisticsByChat chat : stats.byChat) {
          if (chat.chatId != chatId) continue;
          for (TdApi.StorageStatisticsByFileType byType : chat.byFileType) {
            if (byType.size == 0) continue;
            Group g = groupOf(groups, byType.fileType);
            if (g == null) continue;
            g.types.add(byType.fileType);
            g.size += byType.size;
            g.count += byType.count;
            total += byType.size;
          }
        }
      }
      java.util.Collections.sort(groups, (x, y) -> x.byDefault != y.byDefault ? (x.byDefault ? -1 : 1) : Long.compare(y.size, x.size));
      final CharSequence header = error != null ? TD.toErrorString(error) : total > 0 ? Lang.getString(R.string.Tgx101ChatCacheTitle, Strings.buildSize(total)) : Lang.getString(R.string.Tgx101ChatCacheEmpty);
      UI.post(() -> sheet.counted(groups, header));
    });
  }

  /**
   * (user 2026-12-25 «исправь кэш»: after a start nothing happened for seconds — the window waited for the count of the whole
   * cache). The window opens at once and says it is counting; the types and sizes come into it
   */
  private static final class Sheet {
    private final ViewController<?> c;
    private final long chatId;
    private final ArrayList<Group> groups = new ArrayList<>();
    private CharSequence header = Lang.getString(R.string.Tgx101ChatCacheCounting);
    private boolean opened, counted;
    private boolean touched; // the «never clean» tick was changed during the count
    private SettingsWrap wrap;

    Sheet (ViewController<?> c, long chatId) {
      this.c = c;
      this.chatId = chatId;
    }

    private ArrayList<ListItem> rows (boolean keep) {
      ArrayList<ListItem> items = new ArrayList<>();
      for (Group g : groups) {
        String name = g.pluralRes != 0 ? Lang.plural(g.pluralRes, g.count) : Lang.getString(R.string.Other);
        // the button under the finger must not turn from «Save» into «Clear»: with the tick changed nothing is chosen beforehand
        ListItem item = new ListItem(ListItem.TYPE_CHECKBOX_OPTION_DOUBLE_LINE, g.id, 0, name, g.byDefault && !touched);
        item.setStringValue(Strings.buildSize(g.size));
        items.add(item);
      }
      items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_tgx101CleanKeep, 0, R.string.Tgx101CleanKeep, keep));
      return items;
    }

    void open () {
      if (opened || c.isDestroyed()) return;
      opened = true;
      ArrayList<ListItem> items = rows(Tgx101AutoClean.isKept(chatId));
      wrap = c.showSettings(new SettingsWrapBuilder(R.id.more_btn_tgx101Cache)
        .addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, header, false))
        .setRawItems(items)
        .setOnSettingItemClick((view, settingsId, item, doneButton, settingsAdapter, window) -> {
          if (!counted) touched = true;
          updateButton();
        })
        .setIntDelegate((id, result) -> apply(c, chatId, groups, result))
        .setSaveStr(Lang.getString(R.string.Clear))
        .setSaveColorId(ColorId.textNegative)
        .setAllowResize(items.size() >= 6));
      updateButton();
    }

    void counted (ArrayList<Group> found, CharSequence header) {
      counted = true;
      groups.addAll(found);
      this.header = header;
      if (!opened) {
        open();
        return;
      }
      if (wrap == null || wrap.window.isWindowHidden()) return;
      ArrayList<ListItem> items = new ArrayList<>();
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_INFO, 0, 0, header, false));
      for (ListItem item : rows(checked(wrap.adapter.getCheckIntResults(), R.id.btn_tgx101CleanKeep))) {
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(item);
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) grow();
      wrap.adapter.setItems(items, true);
      updateButton();
    }

    /** the card grows to its new rows instead of jumping */
    @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
    private void grow () {
      ViewGroup card = (ViewGroup) wrap.recyclerView.getParent();
      if (card == null || !(card.getParent() instanceof ViewGroup) || !card.isLaidOut()) return;
      android.transition.ChangeBounds bounds = new android.transition.ChangeBounds();
      bounds.addTarget(card);
      for (int i = 0; i < card.getChildCount(); i++) bounds.addTarget(card.getChildAt(i));
      bounds.setDuration(220);
      bounds.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
      android.transition.TransitionManager.beginDelayedTransition((ViewGroup) card.getParent(), bounds);
    }

    private void updateButton () {
      if (wrap == null || wrap.doneButton == null) return;
      SparseIntArray result = wrap.adapter.getCheckIntResults();
      boolean clears = false;
      for (Group g : groups) if (checked(result, g.id)) clears = true;
      boolean waits = !counted && !touched; // nothing to clear or to save yet
      wrap.doneButton.setText(Lang.getString(clears || waits ? R.string.Clear : R.string.Tgx101ChatCacheSave));
      wrap.doneButton.setTextColor(Theme.getColor(clears || waits ? ColorId.textNegative : ColorId.textNeutral));
      wrap.doneButton.setEnabled(!waits);
      wrap.doneButton.setAlpha(waits ? .4f : 1f);
    }
  }

  private static boolean checked (SparseIntArray result, int id) {
    return result.get(id) != 0;
  }

  private static void apply (ViewController<?> c, long chatId, ArrayList<Group> groups, SparseIntArray result) {
    Tgx101AutoClean.setKept(chatId, checked(result, R.id.btn_tgx101CleanKeep));
    ArrayList<TdApi.FileType> types = new ArrayList<>();
    long size = 0;
    for (Group g : groups) {
      if (checked(result, g.id)) {
        types.addAll(g.types);
        size += g.size;
      }
    }
    if (types.isEmpty()) return;
    final long freed = size;
    ImageLoader.instance().clear(c.tdlib().id(), false);
    c.tdlib().send(new TdApi.OptimizeStorage(0, 0, 0, 0, types.toArray(new TdApi.FileType[0]), new long[] {chatId}, null, true, 0), (deleted, error) -> {
      Tgx101Diag.mark("chat cache: chat " + chatId + " cleared " + (error != null ? "error " + error.message : Strings.buildSize(deleted != null ? deleted.size : 0)));
      if (error == null) UI.showToast(Lang.getString(R.string.Tgx101ChatCacheCleared, Strings.buildSize(deleted != null && deleted.size > 0 ? deleted.size : freed)), Toast.LENGTH_SHORT);
    });
  }
}
