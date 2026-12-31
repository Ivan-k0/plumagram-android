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

import android.content.res.Resources;
import android.net.Uri;
import android.widget.Toast;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;

/**
 * TGx101 «Ссылка на настройку» (user 2026-12-31, from the add-ons of Plus): hold a row of MagiX → «Copy link»; whoever opens the
 * link in PlumaGram comes to that row, with their own value — a link never changes a setting. In any other Telegram it
 * is a link to the app's channel.
 */
public final class Tgx101SettingLink {
  private Tgx101SettingLink () { }

  private static final String HOME = "https://t.me/plumagram", KEY = "setting";

  /** the row's name in the resources: ids themselves change from one build to another */
  private static @Nullable String nameOf (int id, long flag) {
    try {
      String name = UI.getResources().getResourceEntryName(id);
      if (name.startsWith("btn_")) name = name.substring("btn_".length());
      return id == R.id.btn_toggleNewSetting ? name + "." + flag : name;
    } catch (Resources.NotFoundException e) {
      return null;
    }
  }

  static @Nullable String of (int id, long flag) {
    String name = id != 0 ? nameOf(id, flag) : null;
    return name != null ? HOME + "?" + KEY + "=" + name : null;
  }

  /** Opens the row a link leads to; false — it is no such link */
  public static boolean open (@Nullable ViewController<?> from, String url) {
    if (from == null || !url.contains(KEY + "=")) return false;
    Uri uri = Strings.wrapHttps(url);
    if (uri == null || uri.isOpaque() || !"t.me".equalsIgnoreCase(uri.getHost()) || !"/plumagram".equalsIgnoreCase(uri.getPath())) return false;
    String name = uri.getQueryParameter(KEY);
    if (name == null || name.isEmpty()) return false;
    for (int section : Tgx101MagixMap.SECTIONS) {
      for (int row : Tgx101MagixMap.rows(section)) {
        if (row == 0) continue;
        int id = row > 0 ? row : R.id.btn_toggleNewSetting;
        long flag = row > 0 ? 0 : Tgx101MagixMap.flagOf(row);
        if (name.equals(nameOf(id, flag))) {
          show(from, section, id, flag);
          return true;
        }
      }
    }
    UI.showToast(R.string.Tgx101SettingLinkUnknown, Toast.LENGTH_LONG);
    return true;
  }

  private static void show (ViewController<?> from, int section, int id, long flag) {
    SettingsDataController c = new SettingsDataController(from.context(), from.tdlib());
    c.setArguments(new SettingsDataController.Args(SettingsDataController.MODE_TGX101).setTgx101Section(section)
      .setTgx101Reveal(section == Tgx101MagixMap.EARLIER ? id : 0));
    from.context().navigation().navigateTo(c);
    UI.post(() -> Tgx101SettingsSearch.highlight(c, id, flag, 0), 420);
  }

  /** the line under the explanation of a held row */
  static @Nullable Runnable copy (int id, long flag) {
    String link = of(id, flag);
    return link != null ? () -> UI.copyText(link, R.string.CopiedLink) : null;
  }
}
