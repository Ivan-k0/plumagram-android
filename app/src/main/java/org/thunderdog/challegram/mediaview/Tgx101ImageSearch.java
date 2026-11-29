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
package org.thunderdog.challegram.mediaview;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.UI;

import java.io.File;

/**
 * TGx101 (user 2026-11-29, the reference's «⋮» in the photo viewer: «Поиск ›», «Копировать фото»): the photo is searched
 * on the web only when asked — handed to the search app installed on the phone (Google Lens, Bing) or any other app that
 * takes a picture; it never leaves the phone by itself. «Copy photo» puts the picture itself on the clipboard.
 */
public final class Tgx101ImageSearch {
  private Tgx101ImageSearch () { }

  public static final String GOOGLE = "com.google.android.googlequicksearchbox", LENS = "com.google.ar.lens", BING = "com.microsoft.bing";

  public static boolean has (Context context, String packageName) {
    try {
      context.getPackageManager().getPackageInfo(packageName, 0);
      return true;
    } catch (PackageManager.NameNotFoundException e) {
      return false;
    } catch (Throwable t) {
      return false;
    }
  }

  @Nullable public static String googlePackage (Context context) {
    return has(context, GOOGLE) ? GOOGLE : has(context, LENS) ? LENS : null;
  }

  private static Intent sendIntent (File file) {
    Uri uri = U.contentUriFromFile(file);
    Intent intent = new Intent(Intent.ACTION_SEND);
    intent.setType("image/*");
    intent.putExtra(Intent.EXTRA_STREAM, uri);
    intent.setClipData(ClipData.newRawUri(null, uri));
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    return intent;
  }

  /** {@code packageName} null — the system's chooser (without PlumaGram itself) */
  public static void search (Context context, File file, @Nullable String packageName) {
    org.thunderdog.challegram.Tgx101Diag.mark("viewer: image search in " + (packageName != null ? packageName : "chooser"));
    try {
      Intent intent = sendIntent(file);
      if (packageName != null) {
        intent.setPackage(packageName);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
      } else {
        context.startActivity(Intents.tgx101ChooserWithoutSelf(context, intent, Lang.getString(R.string.Tgx101ImageSearch)));
      }
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("viewer: image search failed — " + t.getClass().getSimpleName());
      UI.showToast(R.string.NoAppToOpen, android.widget.Toast.LENGTH_SHORT);
    }
  }

  public static void copy (Context context, File file) {
    try {
      Uri uri = U.contentUriFromFile(file);
      ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
      if (clipboard == null || uri == null) return;
      clipboard.setPrimaryClip(ClipData.newUri(context.getContentResolver(), Lang.getString(R.string.Tgx101CopyPhoto), uri));
      org.thunderdog.challegram.Tgx101Diag.mark("viewer: photo copied");
      // Android 13+ shows its own «copied» note
      if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) UI.showToast(R.string.Tgx101PhotoCopied, android.widget.Toast.LENGTH_SHORT);
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("viewer: photo copy failed — " + t.getClass().getSimpleName());
    }
  }
}
