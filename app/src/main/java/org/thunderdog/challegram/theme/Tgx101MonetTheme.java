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
package org.thunderdog.challegram.theme;

import android.graphics.Color;
import android.os.Build;
import android.util.SparseIntArray;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;

import org.thunderdog.challegram.tool.UI;

/**
 * TGx101 (asked for in the group, 2026-12-26 «add a monet theme»): the colours of the phone's wallpaper. The theme's file
 * says which of its colours are greys, muted and accents and how light each one is; the hue comes from the system's own
 * palettes (Android 12+), at the same lightness — so the contrast stays as drawn. What the theme leaves to its parent
 * (red of a deletion, avatars, names) isn't touched. Before Android 12 the themes aren't offered.
 */
public final class Tgx101MonetTheme implements ThemeDelegate {
  public static boolean isSupported () {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
  }

  private static final int NEUTRAL = 0, MUTED = 1, ACCENT = 2;
  /** lightness (L* of Lab) of the shades of a system palette, 0 … 1000 */
  private static final float[] TONES = {100f, 99f, 95f, 90f, 80f, 70f, 60f, 49.6f, 40f, 30f, 20f, 10f, 0f};
  private static int[][] palettes;
  private static int version;

  @RequiresApi(Build.VERSION_CODES.S)
  private static int[][] readPalettes () {
    int[][] ids = {
      {android.R.color.system_neutral1_0, android.R.color.system_neutral1_10, android.R.color.system_neutral1_50, android.R.color.system_neutral1_100, android.R.color.system_neutral1_200, android.R.color.system_neutral1_300, android.R.color.system_neutral1_400, android.R.color.system_neutral1_500, android.R.color.system_neutral1_600, android.R.color.system_neutral1_700, android.R.color.system_neutral1_800, android.R.color.system_neutral1_900, android.R.color.system_neutral1_1000},
      {android.R.color.system_accent2_0, android.R.color.system_accent2_10, android.R.color.system_accent2_50, android.R.color.system_accent2_100, android.R.color.system_accent2_200, android.R.color.system_accent2_300, android.R.color.system_accent2_400, android.R.color.system_accent2_500, android.R.color.system_accent2_600, android.R.color.system_accent2_700, android.R.color.system_accent2_800, android.R.color.system_accent2_900, android.R.color.system_accent2_1000},
      {android.R.color.system_accent1_0, android.R.color.system_accent1_10, android.R.color.system_accent1_50, android.R.color.system_accent1_100, android.R.color.system_accent1_200, android.R.color.system_accent1_300, android.R.color.system_accent1_400, android.R.color.system_accent1_500, android.R.color.system_accent1_600, android.R.color.system_accent1_700, android.R.color.system_accent1_800, android.R.color.system_accent1_900, android.R.color.system_accent1_1000}
    };
    android.content.res.Resources res = UI.getResources();
    int[][] result = new int[ids.length][TONES.length];
    for (int p = 0; p < ids.length; p++) {
      for (int i = 0; i < TONES.length; i++) result[p][i] = res.getColor(ids[p][i], null);
    }
    return result;
  }

  /** @return true when the wallpaper's colours have changed since the last look */
  public static boolean checkPalette () {
    if (!isSupported() || palettes == null) return false; // none of the themes has been asked for a colour
    int[][] now = readPalettes();
    if (java.util.Arrays.deepEquals(now, palettes)) return false;
    palettes = now;
    version++;
    return true;
  }

  private final ThemeDelegate source;
  private final ThemeDelegate parent;
  private final SparseIntArray cache = new SparseIntArray();
  private int cacheVersion;

  Tgx101MonetTheme (@NonNull ThemeDelegate source) {
    this.source = source;
    this.parent = ThemeSet.getBuiltinTheme((int) source.getProperty(PropertyId.PARENT_THEME));
  }

  @Override
  public int getId () {
    return source.getId();
  }

  @Override
  public String getDefaultWallpaper () {
    return source.getDefaultWallpaper();
  }

  @Override
  public float getProperty (@PropertyId int propertyId) {
    return source.getProperty(propertyId);
  }

  @Override
  @ColorInt
  public int getColor (@ColorId int colorId) {
    if (!isSupported()) return source.getColor(colorId);
    synchronized (cache) { // text is laid out on other threads too
      if (cacheVersion != version) {
        cache.clear();
        cacheVersion = version;
      }
      int index = cache.indexOfKey(colorId);
      if (index >= 0) return cache.valueAt(index);
      int color = resolve(colorId);
      cache.put(colorId, color);
      return color;
    }
  }

  /** the circles of the two themes in the list show the wallpaper's colour under any theme */
  @ColorInt
  public static int circleColor (@ColorId int colorId) {
    if ((colorId == ColorId.themeMonet || colorId == ColorId.themeMonetLight) && isSupported()) {
      if (palettes == null) palettes = readPalettes();
      return shade(ACCENT, colorId == ColorId.themeMonet ? 70f : 40f);
    }
    return Theme.getColor(colorId);
  }

  @RequiresApi(Build.VERSION_CODES.S)
  private int resolve (@ColorId int colorId) {
    if (palettes == null) palettes = readPalettes();
    int color = source.getColor(colorId);
    if (color == parent.getColor(colorId)) return color;
    int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
    int chroma = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
    if (chroma == 0) return color; // white, black and pure greys: text and shadows
    double[] lab = new double[3];
    ColorUtils.colorToLAB(color | 0xff000000, lab);
    int kind = chroma <= 12 ? NEUTRAL : chroma <= 25 ? MUTED : ACCENT;
    return ColorUtils.setAlphaComponent(shade(kind, (float) lab[0]), Color.alpha(color));
  }

  @ColorInt
  private static int shade (int palette, float tone) {
    int[] colors = palettes[palette];
    for (int i = 1; i < TONES.length; i++) {
      if (tone >= TONES[i]) return ColorUtils.blendARGB(colors[i], colors[i - 1], Math.min(1f, (tone - TONES[i]) / (TONES[i - 1] - TONES[i])));
    }
    return colors[colors.length - 1];
  }
}
