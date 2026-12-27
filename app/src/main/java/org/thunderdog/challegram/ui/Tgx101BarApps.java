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
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Build;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * TGx101 (user 2026-12-27 «есть нужные кнопки (типа перевод), а есть непонятные… список, где будет выбор»): the buttons other
 * apps add to the menu over a selected text. Translators are on from the start, the rest is off; where they stand and which
 * are shown — Tgx101BarOrder.
 */
public final class Tgx101BarApps {
  private Tgx101BarApps () { }

  /** Android's own ones: Paste as plain text, Autofill, Share… */
  private static final String SYSTEM = "system";

  public static String keyOf (String packageName, String className) {
    return packageName + "/" + className;
  }

  public static String keyOf (@Nullable Intent intent) {
    if (intent == null || !Intent.ACTION_PROCESS_TEXT.equals(intent.getAction()) || intent.getComponent() == null) return SYSTEM;
    return keyOf(intent.getComponent().getPackageName(), intent.getComponent().getClassName());
  }

  public static boolean isApp (String key) {
    return SYSTEM.equals(key) || key.indexOf('/') != -1;
  }

  /** before the user has touched its switch in this menu */
  static boolean isOnAtFirst (String key) {
    String chosen = "," + Settings.instance().tgx101BarApps() + ","; // 0.3.937 had one switch for both menus
    if (chosen.contains(",+" + key + ",")) return true;
    if (chosen.contains(",-" + key + ",")) return false;
    return isTranslator(key);
  }

  private static boolean inHieroglyphs (@Nullable CharSequence text) {
    for (int i = 0; text != null && i < text.length(); i++) if (Character.UnicodeBlock.of(text.charAt(i)) == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS) return true;
    return false;
  }

  /** (user's video 2026-12-27: vivo's translator calls its button «系统翻译» in every language) — such a name is put in the app's language */
  public static CharSequence label (String key, @Nullable CharSequence label, @Nullable CharSequence app) {
    if (!inHieroglyphs(label) || inHieroglyphs(Lang.getString(R.string.Copy))) return label != null ? label : "";
    if (isTranslator(key)) return Lang.getString(R.string.Translate);
    return app != null && !inHieroglyphs(app) ? app : label;
  }

  static boolean isTranslator (String key) {
    return key.toLowerCase(Locale.US).contains("translat");
  }

  static final class App {
    CharSequence button, app;
    @Nullable Bitmap icon;
  }

  /** the apps that take a selected text, as Android itself lists them (Android 6+), by their keys */
  static Map<String, App> find (Context context) {
    Map<String, App> apps = new LinkedHashMap<>();
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return apps;
    try {
      PackageManager pm = context.getPackageManager();
      for (ResolveInfo info : pm.queryIntentActivities(new Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain"), 0)) {
        if (info.activityInfo == null || context.getPackageName().equals(info.activityInfo.packageName)) continue;
        App app = new App();
        app.app = info.activityInfo.applicationInfo.loadLabel(pm);
        app.button = label(keyOf(info.activityInfo.packageName, info.activityInfo.name), info.loadLabel(pm), app.app);
        Drawable icon = info.activityInfo.applicationInfo.loadIcon(pm);
        if (icon != null) {
          int size = Screen.dp(24f);
          app.icon = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
          icon.setBounds(0, 0, size, size);
          icon.draw(new Canvas(app.icon));
        }
        apps.put(keyOf(info.activityInfo.packageName, info.activityInfo.name), app);
      }
    } catch (Throwable t) {
      Tgx101Diag.mark("bar apps: no list — " + t.getClass().getSimpleName());
    }
    return apps;
  }

  static void addSystem (Map<String, App> apps) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return;
    App system = new App();
    system.button = Lang.getString(R.string.Tgx101BarAppsSystem);
    system.app = Lang.getString(R.string.Tgx101BarAppsSystemHint);
    apps.put(SYSTEM, system);
  }
}
