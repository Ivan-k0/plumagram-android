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

import android.view.View;
import android.view.ViewGroup;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * TGx101 (user 2026-12-27, mockup «Отметка новых настроек», variant А): after an update a dot leads to what is new — MagiX, the
 * section, the row. A tap on the row puts it out, the section's goes with the last one inside; untouched it goes by itself in two
 * weeks. A new install has none: everything is new there.
 */
public final class Tgx101NewMarks {
  private Tgx101NewMarks () { }

  private static final long LIVES = 14L * 24 * 60 * 60 * 1000;
  private static final long BORN = 1798329600000L; // 2026-12-27: no mark is older

  // what came with the latest version: the name the mark is kept under, the row and MagiX's section it is in. A new row is added
  // here; the ones two versions old are taken away
  private static final String[] NAMES = {"topicTabs", "formatMenu", "hideHeaderTyping"};
  private static final int[] ROWS = {R.id.btn_tgx101TopicTabs, R.id.btn_tgx101FormatMenu, R.id.btn_tgx101HideHeaderTyping};
  private static final int[] SECTIONS = {Tgx101MagixMap.LOOK, Tgx101MagixMap.LOOK, Tgx101MagixMap.GESTURES};

  private static final long[] since = new long[NAMES.length]; // when the update brought it; 0 — seen

  /** at the start: a name met for the first time is new from now on */
  public static void init (Settings settings, boolean freshInstall) {
    Map<String, Long> known = new LinkedHashMap<>();
    for (String entry : settings.tgx101NewMarks().split(",")) {
      int i = entry.indexOf(':');
      if (i > 0) try { known.put(entry.substring(0, i), Long.parseLong(entry.substring(i + 1))); } catch (NumberFormatException ignored) { }
    }
    boolean added = false;
    for (int i = 0; i < NAMES.length; i++) {
      Long time = known.get(NAMES[i]);
      if (time == null) {
        time = freshInstall ? 0 : System.currentTimeMillis();
        added = true;
      }
      if (time != 0 && time < BORN && System.currentTimeMillis() >= BORN) { // the clock wasn't set yet at the first start
        time = System.currentTimeMillis();
        added = true;
      }
      since[i] = time;
    }
    if (added) save(settings);
  }

  private static void save (Settings settings) {
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < NAMES.length; i++) b.append(i > 0 ? "," : "").append(NAMES[i]).append(':').append(since[i]);
    settings.setTgx101NewMarks(b.toString());
  }

  private static boolean isNew (int i) {
    return since[i] != 0 && Math.abs(System.currentTimeMillis() - since[i]) < LIVES;
  }

  /** a dot beside this row: it is new itself, or something new is inside */
  public static boolean shows (int id) {
    if (id == 0) return false;
    int section = Tgx101MagixMap.sectionOfRow(id);
    for (int i = 0; i < NAMES.length; i++) {
      if ((id == ROWS[i] || id == R.id.btn_tgx101Settings || section == SECTIONS[i]) && isNew(i)) return true;
    }
    return false;
  }

  /** the row was tapped */
  public static void seen (View row) {
    for (int i = 0; i < NAMES.length; i++) {
      if (row.getId() == ROWS[i] && since[i] != 0) {
        since[i] = 0;
        save(Settings.instance());
        if (row instanceof SettingView) ((SettingView) row).setTgx101Dot(false);
        if (row instanceof Tgx101Look.PictureRow) ((Tgx101Look.PictureRow) row).updateDot();
      }
    }
  }

  /** back on a screen: the dots of the sections looked through are gone */
  public static void refresh (ViewGroup rows) {
    if (rows == null) return;
    for (int i = 0; i < rows.getChildCount(); i++) {
      View row = rows.getChildAt(i);
      if (row instanceof SettingView) ((SettingView) row).setTgx101Dot(shows(row.getId()));
      if (row instanceof Tgx101Look.PictureRow) ((Tgx101Look.PictureRow) row).updateDot();
    }
  }
}
