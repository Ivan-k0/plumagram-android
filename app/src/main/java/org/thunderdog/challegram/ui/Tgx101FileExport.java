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

import android.content.Intent;
import android.net.Uri;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.tool.UI;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * TGx101 (user 2026-12-06 «текст и лёгкий PDF»): what the text and PDF editors make — an edited text, pages as pictures,
 * a PDF with pages turned or taken out — is written to the app's own folder first, then saved to Downloads or sent,
 * as the person picks. The folder is emptied before each new export.
 */
final class Tgx101FileExport {
  private Tgx101FileExport () { }

  /** an empty folder for the next export, shareable through the app's file provider (files/media/) */
  static File freshFolder () {
    File dir = new File(UI.getContext().getFilesDir(), "media/tgx101-export");
    File[] old = dir.listFiles();
    if (old != null) for (File f : old) //noinspection ResultOfMethodCallIgnored
      f.delete();
    //noinspection ResultOfMethodCallIgnored
    dir.mkdirs();
    return dir;
  }

  /** «name.ext» → «name», safe for a file name */
  static String baseName (@Nullable String name) {
    String base = name == null || name.isEmpty() ? "file" : name;
    int dot = base.lastIndexOf('.');
    if (dot > 0) base = base.substring(0, dot);
    return base.replaceAll("[\\\\/:*?\"<>|]", "_");
  }

  /** «name.ext» → «name (suffix).ext» */
  static String withSuffix (@Nullable String name, String suffix, String extension) {
    return baseName(name) + " (" + suffix + ")." + extension;
  }

  /** asks: to Downloads or send */
  static void offer (ViewController<?> c, List<File> files, String mimeType) {
    if (c == null || c.isDestroyed() || files.isEmpty()) return;
    // asked from another choice (Back → «Сохранить копию»): that popup is still closing and would take this one with it,
    // so this one opens a moment later
    UI.post(() -> {
      if (!c.isDestroyed()) showOffer(c, files, mimeType);
    }, 250);
  }

  private static void showOffer (ViewController<?> c, List<File> files, String mimeType) {
    c.showOptions(null, new int[] {R.id.btn_saveFile, R.id.btn_share}, new String[] {Lang.getString(R.string.SaveToDownloads), Lang.getString(R.string.Share)}, (v, id) -> {
      if (id == R.id.btn_saveFile) {
        for (File f : files) TD.saveToDownloads(f, mimeType);
        UI.showToast(Lang.getString(R.string.Tgx101FileSaved, files.size() == 1 ? files.get(0).getName() : String.valueOf(files.size())), android.widget.Toast.LENGTH_SHORT);
      } else if (id == R.id.btn_share) {
        share(c, files, mimeType);
      }
      return true;
    });
  }

  private static void share (ViewController<?> c, List<File> files, String mimeType) {
    ArrayList<Uri> uris = new ArrayList<>();
    for (File f : files) {
      Uri uri = U.contentUriFromFile(f);
      if (uri != null) uris.add(uri);
    }
    if (uris.isEmpty()) return;
    Intent intent;
    if (uris.size() == 1) {
      intent = new Intent(Intent.ACTION_SEND);
      intent.putExtra(Intent.EXTRA_STREAM, uris.get(0));
    } else {
      intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
      intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
    }
    intent.setType(mimeType);
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    try {
      c.context().startActivity(Intent.createChooser(intent, Lang.getString(R.string.Share)));
    } catch (Throwable ignored) { }
  }
}
