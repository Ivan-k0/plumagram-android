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
package org.thunderdog.challegram.data;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.dictation.DictationAsr;
import org.thunderdog.challegram.dictation.Tgx101Asr;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.Settings;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * TGx101: the model voice messages are recognized with on the phone, chosen in MagiX.
 *
 * (user 2026-12-11 «перенести их языки по 35 мегабайт… тогда нам не нужен простой на 29 мегабайт», then, the two read
 * side by side, «можно отказываться от GigaAM — эти 200 плюс мегабайтов того не стоит»): only the reference's model from
 * Telegram's server is left ({@link Tgx101Asr}); the light model, GigaAM and sherpa-onnx under them are gone, and their
 * files are deleted from the phone ({@link #cleanUpOld}).
 */
public final class Tgx101SpeechModels {
  public static final int KIND_TINYASR = 2;

  public static final class Model {
    public final String id;
    public final int nameRes;
    public final int kind;

    Model (String id, int nameRes, int kind) {
      this.id = id;
      this.nameRes = nameRes;
      this.kind = kind;
    }
  }

  public static final Model TELEGRAM = new Model("tg-ru", R.string.Tgx101SpeechModelTelegram, KIND_TINYASR);

  public static final Model[] ALL = {TELEGRAM};

  public interface Listener {
    void onSpeechModelChanged (Model model);
  }

  private static final List<Listener> listeners = new ArrayList<>();
  private static final java.util.Map<String, Integer> progress = new java.util.HashMap<>(); // id → percent while downloading

  public static boolean isSupported () {
    return DictationAsr.isAvailable();
  }

  /** A pack is on the phone (Tgx101Asr.downloadedPacks). */
  public static boolean hasPack () {
    return isSupported() && !Tgx101Asr.downloadedPacks().isEmpty();
  }

  public static void addListener (Listener listener) {
    synchronized (listeners) {
      listeners.add(listener);
    }
  }

  public static void removeListener (Listener listener) {
    synchronized (listeners) {
      listeners.remove(listener);
    }
  }

  private static void notifyChanged (Model model) {
    UI.post(() -> {
      List<Listener> copy;
      synchronized (listeners) {
        copy = new ArrayList<>(listeners);
      }
      for (Listener listener : copy) listener.onSpeechModelChanged(model);
    });
  }

  public static @Nullable Model find (@Nullable String id) {
    for (Model model : ALL) {
      if (model.id.equals(id)) return model;
    }
    return null;
  }

  public static boolean isDownloaded (Model model) {
    return hasPack();
  }

  /** -1 when not downloading */
  public static int downloadProgress (Model model) {
    synchronized (progress) {
      Integer value = progress.get(model.id);
      return value != null ? value : -1;
    }
  }

  /** The model voice messages are recognized with: the chosen one if it's on the phone */
  public static @Nullable Model active () {
    return hasPack() ? TELEGRAM : null; // (2026-12-11) one engine, its packs chosen by the spoken language
  }

  public static void select (Model model) {
    Settings.instance().setTgx101SpeechModel(model.id);
    notifyChanged(model);
  }

  public static void delete (Model model) {
    Tgx101Asr.delete();
    if (model.id.equals(Settings.instance().tgx101SpeechModel())) {
      Settings.instance().setTgx101SpeechModel(null);
    }
    notifyChanged(model);
  }

  /** Downloads the model through TDLib; selects it when done */
  public static void download (Model model) {
    synchronized (progress) {
      if (progress.containsKey(model.id)) return;
      progress.put(model.id, 0);
    }
    notifyChanged(model);
    org.thunderdog.challegram.telegram.Tdlib tdlib = org.thunderdog.challegram.telegram.TdlibManager.instance().current();
    new Thread(() -> {
      String name = Tgx101Asr.download(tdlib, "ru", percent -> {
        synchronized (progress) {
          progress.put(model.id, percent);
        }
        notifyChanged(model);
      });
      synchronized (progress) {
        progress.remove(model.id);
      }
      if (name != null) {
        Tgx101Diag.mark("speech model " + model.id + ": downloaded");
        UI.post(() -> select(model));
      } else {
        notifyChanged(model);
        UI.showToast(R.string.Tgx101SpeechModelDownloadFailed, android.widget.Toast.LENGTH_SHORT);
      }
    }, "SpeechModelDownload").start();
  }

  /** (user 2026-12-11, the reference's voice input) the text shown while a voice message is recorded */
  public static boolean liveDictation () {
    return Settings.instance().pmc().getBoolean("tgx101_live_dictation", true);
  }

  public static void setLiveDictation (boolean on) {
    Settings.instance().pmc().putBoolean("tgx101_live_dictation", on);
  }

  // ---------------------------------------------------------------- packs (user 2026-12-11 «должно быть списком»)

  private static final java.util.Map<String, Integer> packProgress = new java.util.HashMap<>();

  /** -1 when the pack isn't downloading */
  public static int packProgress (String name) {
    synchronized (packProgress) {
      Integer v = packProgress.get(name);
      return v != null ? v : -1;
    }
  }

  public static void downloadPack (org.thunderdog.challegram.telegram.Tdlib tdlib, org.drinkless.tdlib.TdApi.SpeechRecognitionModels list, org.drinkless.tdlib.TdApi.SpeechRecognitionModel pack) {
    downloadPack(tdlib, list, pack, null);
  }

  /** {@code after}: on the main thread once the pack is on the phone */
  public static void downloadPack (org.thunderdog.challegram.telegram.Tdlib tdlib, org.drinkless.tdlib.TdApi.SpeechRecognitionModels list, org.drinkless.tdlib.TdApi.SpeechRecognitionModel pack, @Nullable Runnable after) {
    final String name = android.text.TextUtils.join("-", pack.languageCodes);
    synchronized (packProgress) {
      if (packProgress.containsKey(name)) return;
      packProgress.put(name, 0);
    }
    notifyChanged(TELEGRAM);
    new Thread(() -> {
      String done = Tgx101Asr.downloadPack(tdlib, list, pack, percent -> {
        synchronized (packProgress) {
          packProgress.put(name, percent);
        }
        notifyChanged(TELEGRAM);
      });
      synchronized (packProgress) {
        packProgress.remove(name);
      }
      if (done != null) {
        Tgx101Diag.mark("speech pack " + name + ": downloaded");
        Settings.instance().setTgx101SpeechModel(TELEGRAM.id);
        if (after != null) UI.post(after);
      } else {
        UI.showToast(R.string.Tgx101SpeechModelDownloadFailed, android.widget.Toast.LENGTH_SHORT);
      }
      notifyChanged(TELEGRAM);
    }, "SpeechPackDownload").start();
  }

  public static void deletePack (String name) {
    Tgx101Asr.deletePack(name);
    notifyChanged(TELEGRAM);
  }

  /** Once, on a background thread: the light model's and GigaAM's files (up to ~250 MB) off the phone. */
  public static void cleanUpOld () {
    // (11.12: the list's first opening loaded the model on the main thread for a pack of the morning, 199 ms) its codes ahead
    for (String pack : Tgx101Asr.downloadedPacks()) Tgx101Asr.packCodes(pack);
    if (Settings.instance().pmc().getBoolean("tgx101_speech_old_cleaned", false)) return;
    File speech = new File(org.thunderdog.challegram.unsorted.AppContext.get().getFilesDir(), "speech");
    long freed = 0;
    for (String old : new String[] {"ru-light", "ru-gigaam"}) {
      File dir = new File(speech, old);
      File[] files = dir.listFiles();
      if (files != null) for (File f : files) {
        freed += f.length();
        //noinspection ResultOfMethodCallIgnored
        f.delete();
      }
      //noinspection ResultOfMethodCallIgnored
      dir.delete();
    }
    String chosen = Settings.instance().tgx101SpeechModel();
    if ("ru-light".equals(chosen) || "ru-gigaam".equals(chosen)) Settings.instance().setTgx101SpeechModel(null);
    Settings.instance().pmc().putBoolean("tgx101_speech_old_cleaned", true);
    if (freed > 0) Tgx101Diag.mark("speech models: the light model and GigaAM deleted, " + (freed / 1024 / 1024) + " MB freed");
  }
}
