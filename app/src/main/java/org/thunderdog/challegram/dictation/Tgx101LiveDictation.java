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

import org.json.JSONArray;
import org.json.JSONObject;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.tool.UI;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * TGx101 (user 2026-12-11, the reference's voice input): the text of a voice message while it is recorded. The
 * microphone's 48 kHz goes in as 16 kHz; a streaming tinyasr session turns it into words (final ones and the tail
 * that may still change). In «auto» the first 5 s pick the language among the packs on the phone (tinylid), then the
 * session starts from the beginning in that one language (all of them at once drifted between Russian and Ukrainian).
 * The audio is kept, so another language re-reads it all; each word keeps its time, so a trimmed voice message trims
 * the text too — unless the user changed the text.
 */
public final class Tgx101LiveDictation {
  public static final String AUTO = "auto";

  public interface Listener {
    /** On the main thread. */
    void onDictationChanged (Tgx101LiveDictation d);
  }

  private static final int BYTES_PER_MS = 32;
  private static final int MAX_PUSH = 320 * BYTES_PER_MS;
  private static final int AUTO_MS = 5000;
  // (user 2026-12-16 13:01 «русскую речь иногда определяет как украинскую… может, 10–15 с вместо 5»): at 5 s the language is
  // changed only when it is heard very surely; the real look is at 12 s, at up to 15 s of speech
  private static final int AUTO_SURE_MS = 12000, AUTO_WINDOW_MS = 15000;
  private static final float EARLY_SURE = .8f, LATE_SURE = .5f;

  private final Listener listener;
  private final String[] languages; // of all the packs on the phone
  private byte[] audio = new byte[16000 * 2 * 30];
  private int size;
  private int carry, carryN; // 48 → 16 kHz: the sum of the samples not yet made into one

  private volatile String language;
  private volatile String heard; // in auto: the language picked
  private volatile boolean stopping, cancelled;
  private Thread thread;
  private int generation;

  // the text: the base (typed before a resume), then the words of the sessions
  private final StringBuilder committed = new StringBuilder();
  private final ArrayList<int[]> times = new ArrayList<>(); // char start, char end, start ms, end ms
  private String partial = "";

  // main thread copies
  private String uiCommitted = "", uiPartial = "";
  private boolean edited;

  private Tgx101LiveDictation (Listener listener, String[] languages, String language) {
    this.listener = listener;
    this.languages = languages;
    this.language = language;
  }

  /** null when no pack is on the phone or live text is off */
  @Nullable
  public static Tgx101LiveDictation start (Listener listener) {
    if (!org.thunderdog.challegram.data.Tgx101SpeechModels.liveDictation() || !DictationAsr.isAvailable()) return null;
    List<String> packs = Tgx101Asr.downloadedPacks();
    if (packs.isEmpty()) return null;
    java.util.LinkedHashSet<String> all = new java.util.LinkedHashSet<>();
    for (String p : packs) {
      String[] c = Tgx101Asr.packCodes(p);
      if (c != null) java.util.Collections.addAll(all, c);
    }
    if (all.isEmpty()) return null;
    String saved = org.thunderdog.challegram.unsorted.Settings.instance().pmc().getString("tgx101_live_language", AUTO);
    if (!AUTO.equals(saved) && !all.contains(saved)) saved = AUTO;
    Tgx101LiveDictation d = new Tgx101LiveDictation(listener, all.toArray(new String[0]), all.size() == 1 ? all.iterator().next() : saved);
    d.run(0);
    return d;
  }

  public String[] languages () {
    return languages;
  }

  /** AUTO or a code */
  public String language () {
    return language;
  }

  /** in auto: the language picked, else null */
  @Nullable
  public String heardLanguage () {
    return AUTO.equals(language) ? heard : null;
  }

  /** On the recorder's thread: 48 kHz mono PCM16 as read from the microphone. */
  public void push48k (ByteBuffer buffer, int length) {
    if (cancelled) return;
    int samples = length / 2;
    byte[] out = new byte[(samples + carryN) / 3 * 2 + 2];
    int n = 0;
    for (int i = 0; i < samples; i++) {
      carry += buffer.getShort(i * 2);
      if (++carryN == 3) {
        int v = carry / 3;
        out[n++] = (byte) v;
        out[n++] = (byte) (v >> 8);
        carry = carryN = 0;
      }
    }
    synchronized (this) {
      if (size + n > audio.length) audio = java.util.Arrays.copyOf(audio, Math.max(audio.length * 2, size + n));
      System.arraycopy(out, 0, audio, size, n);
      size += n;
    }
  }

  private synchronized int size () {
    return size;
  }

  private synchronized byte[] copy (int from, int to) {
    return java.util.Arrays.copyOfRange(audio, from, to);
  }

  // ---------------------------------------------------------------- sessions

  private void run (int from) {
    final int gen = ++generation;
    stopping = false;
    thread = new Thread(() -> session(gen, from), "LiveDictation");
    thread.start();
  }

  private boolean alive (int gen) {
    return !cancelled && gen == generation;
  }

  /** the language to start in before it is heard: the one last heard surely, else Russian, else the first */
  private String guess () {
    String last = org.thunderdog.challegram.unsorted.Settings.instance().pmc().getString("tgx101_live_last_heard", null);
    for (String l : languages) if (l.equals(last)) return l;
    for (String l : languages) if ("ru".equals(l)) return l;
    return languages[0];
  }

  /**
   * In auto, once 5 s are there (or the recording stopped sooner): the language heard, when it is heard surely and isn't
   * {@code lang}; else null
   */
  @Nullable
  private String recheck (String lang, float needSure) {
    String spoken;
    float sure;
    synchronized (Tgx101Asr.class) {
      spoken = Tgx101Asr.detect(copy(0, Math.min(size(), AUTO_WINDOW_MS * BYTES_PER_MS)), languages, null);
      sure = Tgx101Asr.lastConfidence;
    }
    // (2026-12-11: a 2 s «Корзинка с крышкой» came out uk 14% / ru 5% and was written in Ukrainian): an unsure pick
    // keeps the guess
    if (spoken == null || sure < needSure) return null;
    org.thunderdog.challegram.unsorted.Settings.instance().pmc().putString("tgx101_live_last_heard", spoken);
    return spoken.equals(lang) ? null : spoken;
  }

  private void session (int gen, int from) {
    String lang = language;
    int check = 0; // looks at the language still to come: 2 — at 5 s and at 12 s
    if (AUTO.equals(lang)) {
      // (user 2026-12-11 «у них текст сразу появляется, а у нас через 5 секунд — зачем столько ждать?»): the text goes at
      // once in the likely language; at 5 s the language is heard, and if it is another one, all is read again in it
      if (heard == null) {
        heard = guess();
        check = languages.length > 1 && from == 0 ? 2 : 0;
        post();
      }
      lang = heard;
    }
    String pack = packFor(lang);
    if (pack == null || !alive(gen)) return;
    long m;
    synchronized (Tgx101Asr.class) {
      m = Tgx101Asr.models(pack);
    }
    if (m == 0) return;
    DictationAsr.nativePinFast();
    final long s = DictationAsr.nativeSessionNew(m, lang, lang, Tgx101Asr.beam(), Runtime.getRuntime().availableProcessors() < 8);
    if (s == 0) return;
    Tgx101Diag.mark("dictation: session " + pack + " in " + lang + " from " + (from / BYTES_PER_MS) + " ms");
    final int offsetMs = from / BYTES_PER_MS;
    boolean restart = false;
    int pos = from;
    long busy = 0, t0 = SystemClock.elapsedRealtime();
    try {
      while (alive(gen)) {
        boolean stop = stopping;
        int sz = size();
        if (check > 0 && (sz >= (check == 2 ? AUTO_MS : AUTO_SURE_MS) * BYTES_PER_MS || stop)) {
          // stopped sooner: one look at what there is, as at 12 s
          boolean early = check == 2 && !stop;
          check = early ? 1 : 0;
          String other = recheck(lang, early ? EARLY_SURE : LATE_SURE);
          if (other != null && alive(gen)) {
            Tgx101Diag.mark("dictation: heard " + other + ", not " + lang + " — reading again");
            synchronized (this) {
              if (!edited) {
                committed.setLength(0);
                times.clear();
              }
              partial = "";
            }
            heard = other;
            post();
            restart = true;
            break;
          }
        }
        if (sz - pos >= 2) {
          int n = Math.min(MAX_PUSH, (sz - pos) & ~1);
          byte[] pcm = copy(pos, pos + n);
          long p0 = SystemClock.elapsedRealtime();
          String events = DictationAsr.nativeSessionPush(s, pcm, 0, pcm.length);
          busy += SystemClock.elapsedRealtime() - p0;
          pos += n;
          handle(gen, events, offsetMs);
          continue;
        }
        if (stop) {
          String fin = DictationAsr.nativeSessionFinish(s);
          Tgx101Diag.mark("dictation: before finish committed " + committed.length() + " chars, partial " + partial.length() + " chars"); // lengths only: the journal never holds what was said
          handle(gen, fin, offsetMs);
          synchronized (this) {
            if (gen == generation && !partial.isEmpty()) { // whatever the tail still held is final now
              append(partial, null);
              partial = "";
            }
          }
          post();
          break;
        }
        SystemClock.sleep(40);
      }
    } finally {
      DictationAsr.nativeSessionFree(s);
      if (gen == generation && !restart) finished(gen);
      Tgx101Diag.mark("dictation: " + ((pos - from) / BYTES_PER_MS) + " ms of audio, " + busy + " ms busy, " + (SystemClock.elapsedRealtime() - t0) + " ms in all");
    }
    if (restart && alive(gen)) session(gen, 0);
  }

  @Nullable
  private static String packFor (String lang) {
    for (String p : Tgx101Asr.downloadedPacks()) {
      String[] c = Tgx101Asr.packCodes(p);
      if (c != null && java.util.Arrays.asList(c).contains(lang)) return p;
    }
    return null;
  }

  private void handle (int gen, String json, int offsetMs) {
    if (json == null || json.length() <= 2) return;
    boolean changed = false;
    try {
      JSONArray events = new JSONArray(json);
      synchronized (this) {
        if (gen != generation) return;
        for (int i = 0; i < events.length(); i++) {
          JSONObject e = events.getJSONObject(i);
          String type = e.optString("type");
          if (BuildConfig.TGX101_DIAG && !"partial".equals(type)) {
            JSONArray said = e.optJSONArray("words"); // how many words, never the words themselves
            Tgx101Diag.mark("dictation: event " + type + (said != null ? ", " + said.length() + " words" : "") + (e.has("at") ? ", at " + e.optDouble("at") + ", p " + e.optDouble("p") : ""));
          }
          if ("commit".equals(type)) {
            JSONArray words = e.optJSONArray("words");
            if (words != null) for (int k = 0; k < words.length(); k++) {
              JSONObject w = words.optJSONObject(k);
              if (w == null) continue;
              append(w.optString("text"), w.optBoolean("join") ? null : new int[] {
                offsetMs + Math.round((float) w.optDouble("start") * 1000), offsetMs + Math.round((float) w.optDouble("end") * 1000)});
            }
            // (2026-12-11, a pause right after the last commit: the card kept those words blue with «...» — the old tail stayed
            // as the open part, as no partial came after). Committed words leave the open part; the next partial brings it back
            if (words != null && words.length() > 0) partial = "";
            changed = true;
          } else if ("partial".equals(type)) {
            StringBuilder b = new StringBuilder();
            Tgx101Asr.appendWords(b, e.optJSONArray("open"));
            if (b.length() > 0 && e.optJSONArray("tail") != null && e.optJSONArray("tail").length() > 0) b.append(' ');
            Tgx101Asr.appendWords(b, e.optJSONArray("tail"));
            partial = b.toString().trim();
            changed = true;
          }
        }
      }
    } catch (Throwable t) {
      Tgx101Diag.mark("dictation: unreadable events " + t.getClass().getSimpleName());
    }
    if (changed) post();
  }

  /** a word (or a joined piece / the last tail) after the text; {@code ms}: its start and end */
  private void append (String text, @Nullable int[] ms) {
    if (text == null || text.trim().isEmpty()) return;
    if (committed.length() > 0 && ms != null && committed.charAt(committed.length() - 1) != '\n') committed.append(' ');
    int start = committed.length();
    committed.append(text.trim());
    if (ms != null) times.add(new int[] {start, committed.length(), ms[0], ms[1]});
  }

  private void post () {
    final String c, p;
    synchronized (this) {
      c = committed.toString();
      p = partial;
    }
    UI.post(() -> {
      if (cancelled) return;
      uiCommitted = c;
      uiPartial = p;
      listener.onDictationChanged(this);
    });
  }

  // ---------------------------------------------------------------- main thread

  public String committedText () {
    return uiCommitted;
  }

  public String partialText () {
    return uiPartial;
  }

  public String text () {
    return uiCommitted.isEmpty() ? uiPartial : uiPartial.isEmpty() ? uiCommitted : uiCommitted + " " + uiPartial;
  }

  /** the recording paused or stopped: the session ends, what it held becomes final */
  public void pause () {
    stopping = true;
  }

  /** the recording goes on (after a pause); {@code typed}: the text as the user left it, or null when untouched */
  public void resume (@Nullable String typed) {
    synchronized (this) {
      if (typed != null) {
        edited = true;
        committed.setLength(0);
        committed.append(typed.trim());
        times.clear();
        partial = "";
      }
    }
    run(size());
  }

  /** another language: the whole recording is read again in it (the text typed in is lost, as in the reference) */
  public void setLanguage (String lang) {
    language = lang;
    heard = null;
    org.thunderdog.challegram.unsorted.Settings.instance().pmc().putString("tgx101_live_language", lang);
    synchronized (this) {
      committed.setLength(0);
      times.clear();
      partial = "";
      edited = false;
    }
    boolean wasStopping = stopping;
    run(0);
    stopping = wasStopping;
    post();
  }

  public void setEdited () {
    edited = true;
  }

  public boolean isEdited () {
    return edited;
  }

  /**
   * The text for the voice message as sent: with {@code keptMs} (the kept pieces of a trimmed / cut one, in ms) only
   * the words said in them — unless the user changed the text, then it is theirs as it is.
   */
  public String textFor (@Nullable List<int[]> keptMs) {
    if (keptMs == null || edited) return text();
    StringBuilder out = new StringBuilder();
    String c;
    ArrayList<int[]> t;
    synchronized (this) {
      c = committed.toString();
      t = new ArrayList<>(times);
    }
    for (int i = 0; i < t.size(); i++) {
      int[] w = t.get(i);
      int mid = (w[2] + w[3]) / 2;
      boolean kept = false;
      for (int[] r : keptMs) if (mid >= r[0] && mid < r[1]) kept = true;
      if (!kept) continue;
      int end = i + 1 < t.size() ? t.get(i + 1)[0] : c.length(); // joined pieces after the word go with it
      if (out.length() > 0) out.append(' ');
      out.append(c.substring(w[0], Math.min(end, c.length())).trim());
    }
    return out.toString().trim();
  }

  private Runnable whenDone;
  private int doneGeneration;

  private void finished (int gen) {
    UI.post(() -> {
      doneGeneration = gen;
      Runnable r = whenDone;
      whenDone = null;
      if (r != null) r.run();
    });
  }

  /** On the main thread: {@code after} runs once the session has given its last words (at once when it has). */
  public void whenFinished (Runnable after) {
    if (doneGeneration == generation || edited && thread != null && !thread.isAlive()) {
      after.run();
    } else {
      whenDone = after;
      UI.post(() -> { // never more than 3 s: what's there goes
        Runnable r = whenDone;
        if (r == after) {
          whenDone = null;
          after.run();
        }
      }, 3000);
    }
  }

  public void cancel () {
    cancelled = true;
    stopping = true;
  }
}
