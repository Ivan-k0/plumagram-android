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

import androidx.annotation.Nullable;

import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * TGx101 (user 2026-12-09, mockup «Птичка», variant «А»): mini apps folded away — their windows are kept alive (the game
 * goes on), the bird shows them in a row at the finger's height while held, the bot's menu button gets a dot.
 * Newest first; at most {@link #MAX}, the oldest closes when one more is folded.
 */
public final class Tgx101MiniApps {
  private Tgx101MiniApps () { }

  public static final int MAX = 8;

  private static final ArrayList<Tgx101Foldable> apps = new ArrayList<>();
  private static final ArrayList<WeakReference<Runnable>> listeners = new ArrayList<>();

  public static List<Tgx101Foldable> all () {
    return new ArrayList<>(apps);
  }

  public static int count () {
    return apps.size();
  }

  @Nullable
  public static Tgx101Foldable newest () {
    return apps.isEmpty() ? null : apps.get(0);
  }

  @Nullable
  public static Tgx101Foldable find (Tdlib tdlib, long botUserId) {
    for (Tgx101Foldable c : apps) {
      if (botUserId != 0 && c.tdlib() == tdlib && c.tgx101BotUserId() == botUserId) return c;
    }
    return null;
  }

  static void add (Tgx101Foldable c) {
    apps.remove(c);
    apps.add(0, c);
    while (apps.size() > MAX) {
      int at = apps.size() - 1;
      while (at > 0 && apps.get(at).tgx101IsPinned()) at--; // a pinned one stays
      Tgx101Foldable old = apps.remove(at);
      Tgx101Diag.mark("mini apps: the oldest closed (more than " + MAX + ")");
      old.tgx101CloseFolded();
    }
    Tgx101Diag.mark("mini apps: folded, " + apps.size() + " now");
    notifyChanged();
  }

  public static void close (Tgx101Foldable c) {
    if (apps.remove(c)) {
      c.tgx101CloseFolded();
      Tgx101Diag.mark("mini apps: one closed, " + apps.size() + " left");
      notifyChanged();
    }
  }

  static void remove (Tgx101Foldable c) {
    if (apps.remove(c)) notifyChanged();
  }

  /** every folded one but the pinned */
  public static void closeAll () {
    ArrayList<Tgx101Foldable> copy = new ArrayList<>();
    for (int i = apps.size() - 1; i >= 0; i--) {
      if (!apps.get(i).tgx101IsPinned()) copy.add(apps.remove(i));
    }
    for (Tgx101Foldable c : copy) c.tgx101CloseFolded();
    Tgx101Diag.mark("mini apps: all closed");
    notifyChanged();
  }

  /** the listener is held weakly: keep it in a field of its owner */
  public static void addListener (Runnable r) {
    listeners.add(new WeakReference<>(r));
  }

  private static void notifyChanged () {
    UI.post(() -> {
      for (int i = listeners.size() - 1; i >= 0; i--) {
        Runnable r = listeners.get(i).get();
        if (r == null) listeners.remove(i);
        else r.run();
      }
    });
  }
}
