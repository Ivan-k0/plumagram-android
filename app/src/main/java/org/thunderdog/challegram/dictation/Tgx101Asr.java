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
package org.thunderdog.challegram.dictation;

import android.os.SystemClock;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.json.JSONArray;
import org.json.JSONObject;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.unsorted.AppContext;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.GZIPInputStream;

/**
 * TGx101 (user 2026-12-11 «перенести их языки по 35 мегабайт… тогда нам не нужен простой на 29 мегабайт»): the
 * reference's on-device speech models. The list comes from Telegram's server through TDLib (getSpeechRecognitionModels,
 * asked for the version of the tinyasr compiled in): one gzipped recognizer per set of languages (~30–35 MB:
 * «en-ru-uk», «fr-de»…), Silero VAD beside them, tinylid for the spoken language. Each downloads through TDLib, is
 * unzipped into files/speech/tinyasr and TDLib's copy dropped. Voice messages are recognized with them on the phone,
 * no network and no limits ({@link #transcribe}).
 */
public final class Tgx101Asr {
  private Tgx101Asr () { }

  public interface Progress {
    /** On a background thread: 0…100. */
    void on (int percent);
  }

  private static final String VAD_FILE = "silero_vad.onnx", LID_FILE = "tinylid.bin";

  public static File dir () {
    return new File(new File(AppContext.get().getFilesDir(), "speech"), "tinyasr");
  }

  private static String name (String[] langs) {
    return android.text.TextUtils.join("-", langs);
  }

  public static File modelFile (String name) {
    return new File(dir(), name + ".tzf");
  }

  /** The recognizer for {@code name} («en-ru-uk») and the VAD are on the phone. */
  public static boolean isDownloaded (String name) {
    return modelFile(name).exists() && new File(dir(), VAD_FILE).exists();
  }

  // ---------------------------------------------------------------- packs on the phone

  private static final String PREF_CODES = "tgx101_asr_codes_";

  /** (user 2026-12-11 «должно быть списком») the packs on the phone, by name («en-ru-uk»), in the order downloaded. */
  public static java.util.List<String> downloadedPacks () {
    java.util.ArrayList<String> out = new java.util.ArrayList<>();
    if (!new File(dir(), VAD_FILE).exists()) return out;
    File[] files = dir().listFiles();
    if (files == null) return out;
    java.util.Arrays.sort(files, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
    for (File f : files) {
      String n = f.getName();
      if (n.endsWith(".tzf")) out.add(n.substring(0, n.length() - 4));
    }
    return out;
  }

  /** The pack's language codes, as the server gave them; read from the model once when not kept (a pack of 11.12 morning). */
  @Nullable
  public static String[] packCodes (String name) {
    String kept = org.thunderdog.challegram.unsorted.Settings.instance().pmc().getString(PREF_CODES + name, null);
    if (kept != null) return kept.split(",");
    synchronized (Tgx101Asr.class) {
      long m = models(name);
      String[] codes = m != 0 ? DictationAsr.nativeLangs(m) : null;
      if (codes != null) org.thunderdog.challegram.unsorted.Settings.instance().pmc().putString(PREF_CODES + name, android.text.TextUtils.join(",", codes));
      return codes;
    }
  }

  /** «Русский, английский, украинский»: the languages in the app's language, the variants of one language once. */
  public static String packTitle (String[] codes) {
    java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>();
    java.util.Locale ui = org.thunderdog.challegram.core.Lang.locale();
    for (String code : codes) {
      String base = code.split("-")[0];
      String n = new java.util.Locale(base).getDisplayLanguage(ui);
      if (!n.isEmpty()) names.add(n.toLowerCase(ui));
    }
    String t = android.text.TextUtils.join(", ", names);
    return t.isEmpty() ? android.text.TextUtils.join(", ", codes) : t.substring(0, 1).toUpperCase(ui) + t.substring(1);
  }

  public static String languageName (String code) {
    java.util.Locale ui = org.thunderdog.challegram.core.Lang.locale();
    String n = new java.util.Locale(code.split("-")[0]).getDisplayLanguage(ui);
    return n.isEmpty() ? code : n.substring(0, 1).toUpperCase(ui) + n.substring(1);
  }

  public static void deletePack (String name) {
    synchronized (Tgx101Asr.class) {
      if (name.equals(modelsName)) release();
      //noinspection ResultOfMethodCallIgnored
      modelFile(name).delete();
      org.thunderdog.challegram.unsorted.Settings.instance().pmc().remove(PREF_CODES + name);
      if (downloadedPacks().isEmpty()) delete();
    }
    Tgx101Diag.mark("asr: pack " + name + " deleted");
  }

  private static volatile TdApi.SpeechRecognitionModels cachedList;

  /** The server's list asked once a run (it changes with app versions, not by the hour). */
  @Nullable
  public static TdApi.SpeechRecognitionModels list (Tdlib tdlib) {
    TdApi.SpeechRecognitionModels l = cachedList;
    if (l == null && tdlib != null) cachedList = l = fetchList(tdlib);
    return l;
  }

  // ---------------------------------------------------------------- the server's list

  /** On a background thread: the server's list for this library, or null. */
  @Nullable
  public static TdApi.SpeechRecognitionModels fetchList (Tdlib tdlib) {
    if (!DictationAsr.isAvailable()) return null;
    TdApi.Object result = call(tdlib, new TdApi.GetSpeechRecognitionModels(DictationAsr.version()), 20);
    if (result instanceof TdApi.SpeechRecognitionModels) {
      TdApi.SpeechRecognitionModels list = (TdApi.SpeechRecognitionModels) result;
      StringBuilder b = new StringBuilder();
      for (TdApi.SpeechRecognitionModel m : list.models) {
        b.append(' ').append(name(m.languageCodes)).append(" v").append(m.version).append(' ').append(m.document.document.expectedSize / 1024).append(" KB");
      }
      Tgx101Diag.mark("asr: list for tinyasr v" + DictationAsr.version() + ":" + b + (list.voiceActivityDetectionModel != null ? ", vad" : "") + (list.languageDetectionModel != null ? ", lid" : ""));
      return list;
    }
    Tgx101Diag.mark("asr: list failed: " + result);
    return null;
  }

  @Nullable
  public static TdApi.SpeechRecognitionModel find (TdApi.SpeechRecognitionModels list, String lang) {
    if (list == null) return null;
    TdApi.SpeechRecognitionModel best = null;
    for (TdApi.SpeechRecognitionModel m : list.models) {
      for (String code : m.languageCodes) {
        if (code.equals(lang) || code.startsWith(lang + "-")) {
          if (best == null || m.languageCodes.length < best.languageCodes.length) best = m;
        }
      }
    }
    return best;
  }

  // ---------------------------------------------------------------- downloads

  /**
   * On a background thread: the recognizer with {@code lang} («ru») and the VAD on the phone, downloading what's missing.
   * @return the model's name, or null when it failed.
   */
  @Nullable
  public static String download (Tdlib tdlib, String lang, @Nullable Progress progress) {
    TdApi.SpeechRecognitionModels list = list(tdlib);
    TdApi.SpeechRecognitionModel model = find(list, lang);
    if (model == null || list.voiceActivityDetectionModel == null) {
      Tgx101Diag.mark("asr: no model for " + lang);
      return null;
    }
    return downloadPack(tdlib, list, model, progress);
  }

  /** On a background thread: one pack of the server's list (with the VAD and the language model); its name, or null. */
  @Nullable
  public static String downloadPack (Tdlib tdlib, TdApi.SpeechRecognitionModels list, TdApi.SpeechRecognitionModel model, @Nullable Progress progress) {
    if (list.voiceActivityDetectionModel == null) return null;
    org.thunderdog.challegram.unsorted.Settings.instance().pmc().putString(PREF_CODES + name(model.languageCodes), android.text.TextUtils.join(",", model.languageCodes));
    String name = name(model.languageCodes);
    File target = modelFile(name), vad = new File(dir(), VAD_FILE);
    long total = (target.exists() ? 0 : size(model.document)) + (vad.exists() ? 0 : size(list.voiceActivityDetectionModel));
    long[] done = {0};
    File lid = new File(dir(), LID_FILE);
    if (!lid.exists() && list.languageDetectionModel != null) {
      total += size(list.languageDetectionModel);
      if (!load(tdlib, list.languageDetectionModel, lid, done, total, progress)) return null;
    }
    if (!vad.exists() && !load(tdlib, list.voiceActivityDetectionModel, vad, done, total, progress)) return null;
    if (!target.exists() && !load(tdlib, model.document, target, done, total, progress)) return null;
    return name;
  }

  private static long size (TdApi.Document doc) {
    TdApi.File f = doc.document;
    return Math.max(1, f.size != 0 ? f.size : f.expectedSize);
  }

  private static boolean load (Tdlib tdlib, TdApi.Document doc, File target, long[] done, long total, @Nullable Progress progress) {
    long t0 = SystemClock.elapsedRealtime();
    int fileId = doc.document.id;
    long before = done[0];
    tdlib.client().send(new TdApi.DownloadFile(fileId, 1, 0, 0, false), ignored -> { });
    TdApi.File file;
    while (true) {
      TdApi.Object result = call(tdlib, new TdApi.GetFile(fileId), 10);
      if (!(result instanceof TdApi.File)) {
        Tgx101Diag.mark("asr: " + target.getName() + " download failed: " + result);
        return false;
      }
      file = (TdApi.File) result;
      if (file.local.isDownloadingCompleted) break;
      if (!file.local.isDownloadingActive && file.local.downloadedSize == 0 && SystemClock.elapsedRealtime() - t0 > 60000) {
        Tgx101Diag.mark("asr: " + target.getName() + " download stalled");
        return false;
      }
      done[0] = before + file.local.downloadedSize;
      if (progress != null) progress.on((int) Math.min(99, done[0] * 100 / total));
      SystemClock.sleep(300);
    }
    done[0] = before + size(doc);
    File tmp = new File(target.getParentFile(), target.getName() + ".part");
    try {
      //noinspection ResultOfMethodCallIgnored
      target.getParentFile().mkdirs();
      try (InputStream raw = new BufferedInputStream(new FileInputStream(file.local.path)); OutputStream out = new FileOutputStream(tmp)) {
        raw.mark(2);
        boolean gzipped = raw.read() == 0x1f && raw.read() == 0x8b;
        raw.reset();
        InputStream in = gzipped ? new GZIPInputStream(raw, 1 << 16) : raw;
        byte[] buf = new byte[1 << 16];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
      }
      if (!tmp.renameTo(target)) throw new IOException("rename");
      Tgx101Diag.mark("asr: " + target.getName() + " " + (file.size / 1024) + " KB → " + (target.length() / 1024) + " KB in " + (SystemClock.elapsedRealtime() - t0) + " ms");
      return true;
    } catch (Throwable t) {
      Tgx101Diag.mark("asr: " + target.getName() + " unzip failed " + t.getClass().getSimpleName());
      return false;
    } finally {
      //noinspection ResultOfMethodCallIgnored
      tmp.delete();
      tdlib.client().send(new TdApi.DeleteFile(fileId), ignored -> { });
    }
  }

  /** On a background thread: the language model, when a recognizer came before it (builds of 11.12 morning). */
  public static void ensureLid (Tdlib tdlib) {
    File lid = new File(dir(), LID_FILE);
    if (lid.exists() || tdlib == null) return;
    TdApi.SpeechRecognitionModels list = fetchList(tdlib);
    if (list != null && list.languageDetectionModel != null) {
      load(tdlib, list.languageDetectionModel, lid, new long[] {0}, size(list.languageDetectionModel), null);
    }
  }

  private static long lid;
  private static String[] lidLanguages;

  /**
   * (11.12: a Russian voice message went Ukrainian halfway with all three languages allowed) the spoken language among
   * {@code allowed}, from the first 9 s, as the reference does before recognizing; null without the model.
   */
  /** tinylid's chances for all its languages from the first 9 s, or null without the model. */
  @Nullable
  private static float[] lidProbs (byte[] pcm16) {
    File f = new File(dir(), LID_FILE);
    if (!f.exists()) return null;
    if (lid == 0) {
      try {
        byte[] bytes = new byte[(int) f.length()];
        try (InputStream in = new FileInputStream(f)) {
          int off = 0, n;
          while (off < bytes.length && (n = in.read(bytes, off, bytes.length - off)) > 0) off += n;
        }
        lid = DictationLid.nativeLoad(bytes);
        lidLanguages = lid != 0 ? DictationLid.nativeLanguages(lid) : null;
      } catch (Throwable t) {
        Tgx101Diag.mark("asr: language model failed " + t.getClass().getSimpleName());
        return null;
      }
      if (lid == 0) return null;
    }
    int len = Math.min(pcm16.length, 9 * 32000) & ~1; // (user 2026-12-11 «секунд 5… девять должно хватить»)
    float[] probs = new float[lidLanguages.length];
    if (pcm16.length > LONG_SOUND) return lidProbsOfLong(pcm16, len);
    return DictationLid.nativePredict(lid, pcm16, 0, len, false, probs) ? probs : null;
  }

  private static final int LONG_SOUND = 60 * 32000;

  /** (30.12, a call's recording) a long sound may begin with rings or silence: heard in six places over it, the loud ones count more */
  @Nullable
  private static float[] lidProbsOfLong (byte[] pcm16, int len) {
    final int places = 6;
    float[] sum = new float[lidLanguages.length], one = new float[lidLanguages.length];
    double weights = 0;
    for (int p = 0; p < places; p++) {
      int from = (int) ((long) (pcm16.length - len) * p / (places - 1)) & ~1;
      long loud = 0;
      for (int i = from; i < from + len; i += 32) loud += Math.abs((short) ((pcm16[i] & 0xff) | (pcm16[i + 1] << 8)));
      double weight = loud / (len / 32d);
      if (weight < 1 || !DictationLid.nativePredict(lid, pcm16, from, len, false, one)) continue;
      for (int i = 0; i < sum.length; i++) sum[i] += (float) (one[i] * weight);
      weights += weight;
    }
    if (weights == 0) return null;
    for (int i = 0; i < sum.length; i++) sum[i] /= (float) weights;
    return sum;
  }

  private static int lidIndex (String code) {
    for (int i = 0; i < lidLanguages.length; i++) {
      if (lidLanguages[i].equals(code) || code.startsWith(lidLanguages[i] + "-")) return i;
    }
    return -1;
  }

  /**
   * (11.12: a Russian voice message went Ukrainian halfway with all three languages allowed) the spoken language among
   * {@code allowed}, as the reference does before recognizing; null without the model. With {@code elsewhere}: [0] is
   * set to a language not in {@code allowed} that is clearly the one spoken (over 60%, or 93% when a close language of the user's could be it), for its pack to be offered.
   */
  @Nullable
  /** how sure the last {@link #detect} was of its pick, 0…1 */
  static volatile float lastConfidence;

  static String detect (byte[] pcm16, String[] allowed, @Nullable String[] elsewhere) {
    lastConfidence = 0f;
    if (allowed == null || allowed.length == 0) return null;
    long t0 = SystemClock.elapsedRealtime();
    float[] probs = lidProbs(pcm16);
    if (probs == null) return null;
    int top = 0;
    for (int i = 1; i < probs.length; i++) if (probs[i] > probs[top]) top = i;
    boolean topAllowed = false;
    for (String a : allowed) if (lidIndex(a) == top) topAllowed = true;
    java.util.Set<String> mine = userLanguages();
    // (user 2026-12-28, a Russian voice offered the Belarusian pack): the same rule as below — close languages are told apart
    // badly, so one the user doesn't use must be heard clearly when a close language of the user's could be it. The model
    // gives the chances of a language left out to the close one that is listed
    if (!topAllowed && elsewhere != null) {
      boolean close = false;
      if (!mine.contains(lidLanguages[top].split("-")[0])) {
        java.util.List<String> own = new java.util.ArrayList<>(); // without Ukrainian, or it would take the Belarusian's share
        for (String a : allowed) if (lidIndex(a) >= 0 && mine.contains(a.split("-")[0])) own.add(a);
        if (!own.isEmpty()) {
          float[] left = probs.clone();
          DictationLid.nativeRestrict(lid, left, android.text.TextUtils.join(",", own));
          for (String a : own) if (left[lidIndex(a)] >= probs[top]) close = true;
        }
      }
      final boolean offered = probs[top] > (close ? OTHER_LANGUAGE_SURE : .6f);
      if (offered) elsewhere[0] = lidLanguages[top];
      Tgx101Diag.mark("asr: sounds like " + lidLanguages[top] + " " + Math.round(probs[top] * 100) + "%, no pack for it" + (offered ? "" : ", not sure enough"));
    }
    if (allowed.length < 2) return null;
    DictationLid.nativeRestrict(lid, probs, android.text.TextUtils.join(",", allowed));
    String best = null;
    float bestP = -1;
    StringBuilder b = new StringBuilder();
    for (String a : allowed) {
      int i = lidIndex(a);
      if (i < 0) continue;
      b.append(' ').append(a).append(' ').append(Math.round(probs[i] * 100)).append('%');
      if (probs[i] > bestP) {
        bestP = probs[i];
        best = a;
      }
    }
    // (user 2026-12-21 «русская речь иногда распознаётся как украинская, у эталона на том же голосовом нет»: 09:06 a 3 s voice
    // ru 9 % uk 77 %, 09:13 a 9 s one ru 37 % uk 51 %) — close languages of one pack are told apart badly by a short voice.
    // The languages the user writes and speaks (the app's, the phone's, the keyboard's, the dictation's chosen one) are
    // taken unless another one is clearly heard
    if (best != null && !mine.contains(best.split("-")[0]) && bestP < OTHER_LANGUAGE_SURE) {
      String own = null;
      float ownP = -1;
      for (String a : allowed) {
        int i = lidIndex(a);
        if (i >= 0 && mine.contains(a.split("-")[0]) && probs[i] > ownP) {
          ownP = probs[i];
          own = a;
        }
      }
      if (own != null && ownP >= .02f) { // (30.12: Russian heard at 83 %, English at 0 — the phone's English was taken) not one that isn't heard at all
        b.append(" (").append(best).append(" not sure enough, the user's ").append(own).append(')');
        best = own;
        bestP = ownP;
      }
    }
    lastConfidence = Math.max(0f, bestP);
    Tgx101Diag.mark("asr: spoken language" + b + " → " + best + ", the user's " + mine + (elsewhere != null && elsewhere[0] != null ? " (but clearly " + elsewhere[0] + ")" : "") + " in " + (SystemClock.elapsedRealtime() - t0) + " ms");
    return best;
  }

  /** a language the user doesn't use wins only when heard this clearly */
  private static final float OTHER_LANGUAGE_SURE = .93f; // (vivo 21.12 10:00: a Russian voice heard as uk 79 %)

  /** the base codes («ru», «en») of the languages the user writes and speaks */
  static java.util.Set<String> userLanguages () {
    java.util.HashSet<String> out = new java.util.HashSet<>();
    out.add(org.thunderdog.challegram.core.Lang.locale().getLanguage());
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
      android.os.LocaleList list = android.content.res.Resources.getSystem().getConfiguration().getLocales();
      for (int i = 0; i < list.size(); i++) out.add(list.get(i).getLanguage());
    } else {
      out.add(java.util.Locale.getDefault().getLanguage());
    }
    try {
      android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) AppContext.get().getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
      if (imm != null) {
        for (android.view.inputmethod.InputMethodInfo info : imm.getEnabledInputMethodList()) {
          for (android.view.inputmethod.InputMethodSubtype st : imm.getEnabledInputMethodSubtypeList(info, true)) {
            String tag = android.os.Build.VERSION.SDK_INT >= 24 ? st.getLanguageTag() : "";
            if (tag == null || tag.isEmpty()) tag = st.getLocale();
            if (tag != null && !tag.isEmpty()) out.add(tag.split("[-_]")[0].toLowerCase(java.util.Locale.ROOT));
          }
        }
      }
    } catch (Throwable ignored) { }
    String chosen = org.thunderdog.challegram.unsorted.Settings.instance().pmc().getString("tgx101_live_language", Tgx101LiveDictation.AUTO);
    if (!Tgx101LiveDictation.AUTO.equals(chosen)) out.add(chosen.split("-")[0]);
    out.remove("");
    return out;
  }

  public static void delete () {
    release();
    File[] files = dir().listFiles();
    if (files != null) for (File f : files) //noinspection ResultOfMethodCallIgnored
      f.delete();
  }

  private static TdApi.Object call (Tdlib tdlib, TdApi.Function<?> function, int seconds) {
    AtomicReference<TdApi.Object> out = new AtomicReference<>();
    CountDownLatch latch = new CountDownLatch(1);
    tdlib.client().send(function, result -> {
      out.set(result);
      latch.countDown();
    });
    try {
      latch.await(seconds, TimeUnit.SECONDS);
    } catch (InterruptedException ignored) { }
    return out.get();
  }

  // ---------------------------------------------------------------- recognition

  private static long models;
  private static String modelsName;

  static synchronized long models (String name) {
    if (models != 0 && name.equals(modelsName)) return models;
    release();
    long t0 = SystemClock.elapsedRealtime();
    models = DictationAsr.nativeLoad(modelFile(name).getPath(), new File(dir(), VAD_FILE).getPath(), null);
    modelsName = models != 0 ? name : null;
    Tgx101Diag.mark("asr: " + name + (models != 0 ? " loaded in " + (SystemClock.elapsedRealtime() - t0) + " ms" : " failed to load"));
    return models;
  }

  public static synchronized void release () {
    if (models != 0) DictationAsr.nativeFree(models);
    models = 0;
    modelsName = null;
  }

  static int beam () {
    return Runtime.getRuntime().availableProcessors() >= 8 ? 4 : 2;
  }

  /**
   * On a background thread: 16 kHz mono PCM16 → text, with {@code name}'s model in {@code lang} (null: the model's
   * languages, it picks). Null when the model can't load.
   */
  @Nullable
  public static String transcribe (String name, @Nullable String lang, byte[] pcm16) {
    return transcribe(name, lang, pcm16, null);
  }

  /** {@code onText}: the words so far, each time some are added (on the same thread) */
  @Nullable
  public static String transcribe (String name, @Nullable String lang, byte[] pcm16, @Nullable me.vkryl.core.lambda.RunnableData<String> onText) {
    float[] pcm = new float[pcm16.length / 2];
    for (int i = 0; i < pcm.length; i++) {
      pcm[i] = (short) ((pcm16[i * 2] & 0xff) | (pcm16[i * 2 + 1] << 8)) / 32768f;
    }
    synchronized (Tgx101Asr.class) {
      long m = models(name);
      if (m == 0) return null;
      String langs = lang;
      if (langs == null) {
        String[] codes = DictationAsr.nativeLangs(m);
        String spoken = detect(pcm16, codes, null);
        langs = spoken != null ? spoken : codes != null ? android.text.TextUtils.join(",", codes) : null;
      }
      DictationAsr.nativePinFast();
      long t0 = SystemClock.elapsedRealtime();
      long f = DictationAsr.nativeFileNew(m, pcm, langs, beam());
      if (f == 0) return null;
      StringBuilder text = new StringBuilder();
      try {
        String piece;
        while ((piece = DictationAsr.nativeFileNext(f)) != null) {
          appendWords(text, new JSONArray(piece));
          if (onText != null) onText.runWithData(text.toString());
        }
        Tgx101Diag.mark("asr: " + (pcm.length / 16000) + " s in " + DictationAsr.nativeFileLang(f) + " → " + text.length() + " chars in " + (SystemClock.elapsedRealtime() - t0) + " ms");
      } catch (Throwable t) {
        Tgx101Diag.mark("asr: transcription failed " + t.getClass().getSimpleName());
        return null;
      } finally {
        DictationAsr.nativeFileFree(f);
      }
      return text.toString();
    }
  }

  /**
   * On a background thread: the spoken language picked among all the packs on the phone (tinylid, the first 9 s), then
   * recognized with the pack that has it. Null when no pack is here or it can't load.
   */
  @Nullable
  public static String transcribeAuto (byte[] pcm16, @Nullable String[] elsewhere) {
    return transcribeAuto(pcm16, elsewhere, null);
  }

  @Nullable
  public static String transcribeAuto (byte[] pcm16, @Nullable String[] elsewhere, @Nullable me.vkryl.core.lambda.RunnableData<String> onText) {
    synchronized (Tgx101Asr.class) {
      java.util.List<String> packs = downloadedPacks();
      if (packs.isEmpty()) return null;
      java.util.LinkedHashSet<String> all = new java.util.LinkedHashSet<>();
      java.util.Map<String, String[]> codes = new java.util.HashMap<>();
      for (String p : packs) {
        String[] c = packCodes(p);
        if (c == null) continue;
        codes.put(p, c);
        java.util.Collections.addAll(all, c);
      }
      String spoken = detect(pcm16, all.toArray(new String[0]), elsewhere);
      if (elsewhere != null && elsewhere[0] != null) return null; // the caller offers its pack (or calls again without)
      String pack = packs.get(0);
      if (spoken != null) {
        for (String p : packs) {
          String[] c = codes.get(p);
          if (c != null && java.util.Arrays.asList(c).contains(spoken)) {
            pack = p;
            break;
          }
        }
      }
      return transcribe(pack, spoken, pcm16, onText);
    }
  }

  /** The words, space-separated (none before a word with "join"); tinypar's breaks ("\n") go in as they are. */
  static void appendWords (StringBuilder out, JSONArray words) {
    if (words == null) return;
    for (int i = 0; i < words.length(); i++) {
      JSONObject w = words.optJSONObject(i);
      String text = w != null ? w.optString("text") : "";
      if (text.isEmpty()) continue;
      if (text.trim().isEmpty()) {
        if (out.length() > 0) out.append(text);
        continue;
      }
      if (out.length() > 0 && !w.optBoolean("join") && out.charAt(out.length() - 1) != '\n') out.append(' ');
      out.append(text);
    }
  }
}
