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

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioFormat;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;

import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import me.vkryl.core.reference.ReferenceList;

/**
 * TGx101: voice and video message transcription that runs in the background, like in the official apps.
 * The result is shown in the message bubble (TGMessageFile / TGMessageVideo), so the chat stays usable.
 *
 * First asks Telegram (RecognizeSpeech: Premium, weekly trial for everyone else, boosted groups) — or, if chosen in
 * MagiX, goes straight to the downloaded model (GigaAM recognizes Russian better than Telegram). If the
 * server refuses or fails, the message is recognized on the phone with Android's SpeechRecognizer
 * (Android 13+), one message at a time. Finished texts are kept on the device.
 */
public final class Tgx101Transcription {
  public static final int STATE_NONE = 0, STATE_PENDING = 1, STATE_DONE = 2, STATE_ERROR = 3;

  public static final class Result {
    public final int state;
    public final String text; // partial text while pending, the transcription, or the error message
    public final boolean collapsed;

    Result (int state, String text, boolean collapsed) {
      this.state = state;
      this.text = text != null ? text : "";
      this.collapsed = collapsed;
    }
  }

  public interface Listener {
    void onTranscriptionChanged (long chatId, long messageId);
  }

  private static final int RECOGNIZER_SAMPLE_RATE = 16000;
  private static final long SERVER_POLL_INTERVAL_MS = 1000;
  private static final int SERVER_POLL_MAX_ATTEMPTS = 90;
  private static final int MAX_STORED = 400;
  private static final String PREFS = "tgx101_transcriptions";

  private static final Map<String, Result> results = new ConcurrentHashMap<>();
  private static final ReferenceList<Listener> listeners = new ReferenceList<>(true);
  private static final ArrayDeque<Runnable> deviceQueue = new ArrayDeque<>();
  private static boolean deviceBusy;

  private Tgx101Transcription () { }

  public static boolean canTranscribe (@Nullable TdApi.MessageContent content) {
    return content instanceof TdApi.MessageVoiceNote || content instanceof TdApi.MessageVideoNote || isAudioFile(content);
  }

  /** (user 2026-12-30 «запись разговора… расшифровывать такие записи»): a recording or a song sent as a file. Recognized on the phone only */
  public static boolean isAudioFile (@Nullable TdApi.MessageContent content) {
    if (content instanceof TdApi.MessageAudio) return true;
    String mime = content instanceof TdApi.MessageDocument ? ((TdApi.MessageDocument) content).document.mimeType : null;
    return mime != null && mime.startsWith("audio/");
  }

  public static void addListener (Listener listener) {
    listeners.add(listener);
  }

  private static String key (Tdlib tdlib, long chatId, long messageId) {
    return tdlib.id() + "_" + chatId + "_" + messageId;
  }

  private static SharedPreferences prefs () {
    return org.thunderdog.challegram.unsorted.AppContext.get().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
  }

  /** Current state for a message, or null if it was never transcribed. */
  @Nullable
  public static Result get (Tdlib tdlib, TdApi.Message message) {
    String key = key(tdlib, message.chatId, message.id);
    Result result = results.get(key);
    if (result != null) {
      return result;
    }
    result = takeExpected(tdlib, message, key);
    if (result != null) return result;
    TdApi.SpeechRecognitionResult server = serverResult(message.content);
    if (server instanceof TdApi.SpeechRecognitionResultText) {
      result = new Result(STATE_DONE, ((TdApi.SpeechRecognitionResultText) server).text, isFolded(key));
      results.put(key, result);
      return result;
    }
    String stored = prefs().getString(key, null);
    if (stored != null) {
      result = new Result(STATE_DONE, stored, isFolded(key));
      results.put(key, result);
      return result;
    }
    return null;
  }

  /** The transcription as an italic caption to show in the bubble, or null. */
  @Nullable
  /** stands in the text while it is on its way, the hopping dots drawn over it — braille blanks, never trimmed */
  public static final String PENDING_BLANK = "\u2800\u2800\u2800";

  /** the transcription is on its way and has no words yet: the dots stand where its text will be */
  public static boolean pendingBlank (Tdlib tdlib, @Nullable TdApi.Message message) {
    Result result = message != null ? get(tdlib, message) : null;
    return result != null && !result.collapsed && result.state == STATE_PENDING && result.text.isEmpty();
  }

  public static TdApi.FormattedText captionFor (Tdlib tdlib, TdApi.Message message) {
    Result result = get(tdlib, message);
    if (result == null || result.collapsed) {
      return null;
    }
    String text;
    switch (result.state) {
      case STATE_PENDING:
        // (user 2026-11-10 «да, вместо надписи»): no «Recognizing speech…» — a blank of the hopping dots' width, the dots
        // are drawn over it (Tgx101HopDots); the line keeps its height, so the text coming in moves nothing
        text = result.text.isEmpty() ? PENDING_BLANK : result.text; // no «…» after it: it threw the last word to the next line and back
        break;
      case STATE_DONE:
        text = result.text.isEmpty() ? Lang.getString(R.string.TranscriptionEmpty) : result.text;
        break;
      case STATE_ERROR:
        text = result.text;
        break;
      default:
        return null;
    }
    return new TdApi.FormattedText(text, new TdApi.TextEntity[0]); // plain, as the message's own text (user 2026-11-04 14:42)
  }

  /** Finished transcription text, or null. */
  @Nullable
  public static String doneText (Tdlib tdlib, TdApi.Message message) {
    Result result = get(tdlib, message);
    return result != null && result.state == STATE_DONE && !result.text.isEmpty() ? result.text : null;
  }

  private static org.thunderdog.challegram.telegram.GlobalMessageListener sentListener;

  private static final Map<String, Object[]> expected = new ConcurrentHashMap<>(); // tdlib_chat → {text, seconds, uptime}

  /** the voice about to be sent has this text: its bubble shows it from its first frame (see get) */
  public static void expectDictated (Tdlib tdlib, long chatId, int seconds, String text) {
    ensureSentListener();
    expected.put(tdlib.id() + "_" + chatId, new Object[] {text, seconds, android.os.SystemClock.uptimeMillis()});
  }

  @Nullable
  private static Result takeExpected (Tdlib tdlib, TdApi.Message message, String key) {
    // (user 2026-12-11 «пузырь появился нормально, но через долю секунды подпрыгнул»): the message sent comes back with the
    // server's id and is built again — it finds the text here too, before the key is moved
    if (expected.isEmpty() || !message.isOutgoing || !(message.content instanceof TdApi.MessageVoiceNote)) return null;
    if (message.sendingState == null && System.currentTimeMillis() / 1000 - message.date > 60) return null;
    String k = tdlib.id() + "_" + message.chatId;
    Object[] e = expected.get(k);
    if (e == null) return null;
    int seconds = ((TdApi.MessageVoiceNote) message.content).voiceNote.duration;
    if (Math.abs(seconds - (Integer) e[1]) > 1 || android.os.SystemClock.uptimeMillis() - (Long) e[2] > 30000) return null;
    // (user 2026-12-11 «пусть будет расшифрованное, но скрытое»): ready under the «A», folded
    Result r = new Result(STATE_DONE, (String) e[0], true);
    results.put(key, r);
    prefs().edit().putString(key, r.text).apply();
    setFolded(key, true);
    return r;
  }

  /**
   * TGx101 (user 2026-12-11, the reference's voice input): the text dictated while the voice was recorded, under the
   * voice at once. The message is still being sent: its key moves to the server's id when it arrives.
   */
  public static void putDictated (Tdlib tdlib, long chatId, long messageId, String text) {
    ensureSentListener();
    Result had = results.get(key(tdlib, chatId, messageId));
    if (had != null && had.state == STATE_DONE && had.text.equals(text)) return; // already there (expectDictated)
    set(key(tdlib, chatId, messageId), chatId, messageId, new Result(STATE_DONE, text, had == null || had.collapsed));
  }

  private static synchronized void ensureSentListener () {
    if (sentListener == null) {
      sentListener = new org.thunderdog.challegram.telegram.GlobalMessageListener() {
        @Override
        public void onMessageSendSucceeded (Tdlib t, TdApi.Message message, long oldMessageId) {
          String old = key(t, message.chatId, oldMessageId);
          Result r = results.remove(old);
          if (r == null) return;
          prefs().edit().remove(old).apply();
          set(key(t, message.chatId, message.id), message.chatId, message.id, r);
        }
      };
      org.thunderdog.challegram.telegram.TdlibManager.instance().global().addMessageListener(sentListener);
    }
  }

  /** The "A" button: starts transcription, or hides / shows the finished text. */
  public static void toggle (Tdlib tdlib, TdApi.Message message, boolean isSecretChat) {
    String key = key(tdlib, message.chatId, message.id);
    Result result = get(tdlib, message);
    if (result == null || result.state == STATE_ERROR) {
      start(tdlib, message, isSecretChat);
    } else if (result.state == STATE_DONE) {
      set(key, message.chatId, message.id, new Result(STATE_DONE, result.text, !result.collapsed));
    }
  }

  public static void start (Tdlib tdlib, TdApi.Message message, boolean isSecretChat) {
    String key = key(tdlib, message.chatId, message.id);
    Result existing = get(tdlib, message);
    if (existing != null && existing.state != STATE_ERROR) {
      if (existing.collapsed) {
        set(key, message.chatId, message.id, new Result(existing.state, existing.text, false));
      }
      return;
    }
    TdApi.File file = fileOf(message.content);
    if (file == null) {
      return;
    }
    Job job = new Job(tdlib, key, message.chatId, message.id, file);
    job.progress(null);
    if (isAudioFile(message.content)) {
      job.recognizeFile(); // Telegram's server takes voice and round messages only; a call's recording never leaves the phone
      return;
    }
    int engine = org.thunderdog.challegram.unsorted.Settings.instance().tgx101SpeechEngine();
    boolean phoneFirst = engine == org.thunderdog.challegram.unsorted.Settings.TGX101_SPEECH_DEVICE && Tgx101SpeechModels.active() != null;
    if (!isSecretChat && engine == org.thunderdog.challegram.unsorted.Settings.TGX101_SPEECH_CLOUDFLARE && Tgx101Cloudflare.isConfigured()) {
      job.recognizeOnCloudflare(); // never from secret chats: their voice doesn't leave the phone
    } else if (isSecretChat || phoneFirst) {
      job.recognizeOnDevice(); // secret chats can't use server recognition; or the phone's model was chosen
    } else {
      job.recognizeOnServer();
    }
  }

  // (user 2026-11-27 «раскрыл расшифровку, прочитал, закрыл — после сворачивания приложения и возврата она опять
  // раскрыта»): the folded state lived only in memory; the phone unloads the app in the background and it came back from
  // the server's text, open. The folded ones are kept on disk too
  private static final String FOLDED_PREFS = "tgx101_transcriptions_folded";

  private static boolean isFolded (String key) {
    return org.thunderdog.challegram.unsorted.AppContext.get().getSharedPreferences(FOLDED_PREFS, Context.MODE_PRIVATE).contains(key);
  }

  private static void setFolded (String key, boolean folded) {
    SharedPreferences prefs = org.thunderdog.challegram.unsorted.AppContext.get().getSharedPreferences(FOLDED_PREFS, Context.MODE_PRIVATE);
    if (folded == prefs.contains(key)) return;
    SharedPreferences.Editor editor = prefs.edit();
    if (folded) {
      if (prefs.getAll().size() >= MAX_STORED) editor.clear(); // small: the oldest folds are simply forgotten
      editor.putBoolean(key, true);
    } else {
      editor.remove(key);
    }
    editor.apply();
  }

  private static void set (String key, long chatId, long messageId, Result result) {
    results.put(key, result);
    if (result.state == STATE_DONE) setFolded(key, result.collapsed);
    if (result.state == STATE_DONE && !result.text.isEmpty()) {
      SharedPreferences prefs = prefs();
      if (!result.text.equals(prefs.getString(key, null))) {
        SharedPreferences.Editor editor = prefs.edit();
        Map<String, ?> all = prefs.getAll();
        if (all.size() >= MAX_STORED) { // keep the storage small: drop some old entries
          int drop = all.size() - MAX_STORED + 50;
          for (String old : all.keySet()) {
            if (drop-- <= 0) break;
            editor.remove(old);
          }
        }
        editor.putString(key, result.text).apply();
      }
    }
    UI.post(() -> {
      for (Listener listener : listeners) {
        listener.onTranscriptionChanged(chatId, messageId);
      }
    });
  }

  @Nullable
  private static TdApi.SpeechRecognitionResult serverResult (TdApi.MessageContent content) {
    if (content instanceof TdApi.MessageVoiceNote) {
      return ((TdApi.MessageVoiceNote) content).voiceNote.speechRecognitionResult;
    } else if (content instanceof TdApi.MessageVideoNote) {
      return ((TdApi.MessageVideoNote) content).videoNote.speechRecognitionResult;
    }
    return null;
  }

  @Nullable
  private static TdApi.File fileOf (TdApi.MessageContent content) {
    if (content instanceof TdApi.MessageVoiceNote) {
      return ((TdApi.MessageVoiceNote) content).voiceNote.voice;
    } else if (content instanceof TdApi.MessageVideoNote) {
      return ((TdApi.MessageVideoNote) content).videoNote.video;
    } else if (content instanceof TdApi.MessageAudio) {
      return ((TdApi.MessageAudio) content).audio.audio;
    } else if (isAudioFile(content)) {
      return ((TdApi.MessageDocument) content).document.document;
    }
    return null;
  }

  // On-device recognition runs one message at a time

  private static void enqueueDevice (Runnable task) {
    UI.post(() -> {
      if (deviceBusy) {
        deviceQueue.add(task);
      } else {
        deviceBusy = true;
        task.run();
      }
    });
  }

  private static void deviceDone () {
    UI.post(() -> {
      Runnable next = deviceQueue.poll();
      if (next != null) {
        next.run();
      } else {
        deviceBusy = false;
      }
    });
  }

  private static final class Job {
    private final Tdlib tdlib;
    private final String key;
    private final long chatId, messageId;
    private final TdApi.File file;

    Job (Tdlib tdlib, String key, long chatId, long messageId, TdApi.File file) {
      this.tdlib = tdlib;
      this.key = key;
      this.chatId = chatId;
      this.messageId = messageId;
      this.file = file;
    }

    void progress (@Nullable String partialText) {
      // (user 2026-12-25 «буквы начали перестраиваться, последние строчки прыгали»): the text on its way came each second with
      // its last word cut, wrapped anew and faded in whole. Only whole words are shown, and only when they go on the shown ones
      Result shown = results.get(key);
      boolean pending = shown != null && shown.state == STATE_PENDING;
      String words = partialText != null ? partialText.trim() : "";
      int lastSpace = words.lastIndexOf(' ');
      words = lastSpace > 0 ? words.substring(0, lastSpace) : "";
      if (pending && (words.length() <= shown.text.length() || !words.startsWith(shown.text))) return;
      set(key, chatId, messageId, new Result(STATE_PENDING, words, false));
    }

    void finish (String text) {
      set(key, chatId, messageId, new Result(STATE_DONE, text, false));
    }

    void fail (String error) {
      set(key, chatId, messageId, new Result(STATE_ERROR, error, false));
    }

    // Server

    void recognizeOnServer () {
      if (org.thunderdog.challegram.unsorted.Settings.instance().tgx101FakeNoPremium()) {
        // «As without Premium» test switch: the phone's own recognizer, as for an account whose weekly trial is used up
        org.thunderdog.challegram.Tgx101Diag.mark("transcription: server skipped (as without Premium)");
        recognizeOnDevice();
        return;
      }
      tdlib.client().send(new TdApi.RecognizeSpeech(chatId, messageId), result -> {
        if (result instanceof TdApi.Error) {
          Log.i("Server speech recognition refused: %s", TD.toErrorString(result));
          org.thunderdog.challegram.Tgx101Diag.mark("transcription: server refused: " + TD.toErrorString(result));
          recognizeOnDevice();
        } else {
          pollServerResult(0);
        }
      });
    }

    void pollServerResult (int attempt) {
      if (attempt >= SERVER_POLL_MAX_ATTEMPTS) {
        recognizeOnDevice();
        return;
      }
      tdlib.client().send(new TdApi.GetMessage(chatId, messageId), result -> {
        TdApi.SpeechRecognitionResult recognition = result instanceof TdApi.Message ? serverResult(((TdApi.Message) result).content) : null;
        if (recognition instanceof TdApi.SpeechRecognitionResultText) {
          finish(((TdApi.SpeechRecognitionResultText) recognition).text);
        } else if (recognition instanceof TdApi.SpeechRecognitionResultError) {
          Log.i("Server speech recognition failed: %s", TD.toErrorString(((TdApi.SpeechRecognitionResultError) recognition).error));
          org.thunderdog.challegram.Tgx101Diag.mark("transcription: server failed: " + TD.toErrorString(((TdApi.SpeechRecognitionResultError) recognition).error));
          recognizeOnDevice();
        } else {
          if (recognition instanceof TdApi.SpeechRecognitionResultPending) {
            progress(((TdApi.SpeechRecognitionResultPending) recognition).partialText);
          }
          UI.post(() -> pollServerResult(attempt + 1), SERVER_POLL_INTERVAL_MS);
        }
      });
    }

    // Own model (the reference's tinyasr, from Telegram's server), downloaded in MagiX

    void recognizeWithModel (Tgx101SpeechModels.Model model) {
      enqueueDevice(() -> tdlib.client().send(new TdApi.DownloadFile(file.id, 32, 0, 0, true), result -> {
        if (!(result instanceof TdApi.File) || !TD.isFileLoaded((TdApi.File) result)) {
          fail(Lang.getString(R.string.TranscriptionFailed));
          deviceDone();
          return;
        }
        String path = ((TdApi.File) result).local.path;
        new Thread(() -> {
          String text = null;
          long start = android.os.SystemClock.elapsedRealtime();
          try {
            org.thunderdog.challegram.dictation.Tgx101Asr.ensureLid(tdlib);
            byte[] pcm = decodeToPcm16kMono(path);
            String[] elsewhere = new String[1];
            text = org.thunderdog.challegram.dictation.Tgx101Asr.transcribeAuto(pcm, elsewhere);
            if (elsewhere[0] != null) {
              // (user 2026-12-11 «если язык неизвестный, оно должно предлагать скачать даже из чата») the voice is clearly
              // in a language no pack on the phone has: its pack is offered (when the server has one), the text waits
              TdApi.SpeechRecognitionModels list = org.thunderdog.challegram.dictation.Tgx101Asr.list(tdlib);
              TdApi.SpeechRecognitionModel pack = org.thunderdog.challegram.dictation.Tgx101Asr.find(list, elsewhere[0]);
              if (pack != null) {
                final String lang = elsewhere[0];
                UI.post(() -> {
                  fail(Lang.getString(R.string.Tgx101SpeechPackMissing, org.thunderdog.challegram.dictation.Tgx101Asr.languageName(lang).toLowerCase()));
                  deviceDone();
                  offerPack(tdlib, chatId, messageId, lang, list, pack);
                });
                return;
              }
              text = org.thunderdog.challegram.dictation.Tgx101Asr.transcribeAuto(pcm, null);
            }
            if (text == null) text = "";
            org.thunderdog.challegram.Tgx101Diag.mark("transcription: model " + model.id + ", " + (pcm.length / 32000) + " s of audio in " + (android.os.SystemClock.elapsedRealtime() - start) + " ms, " + text.length() + " chars");
          } catch (Throwable t) {
            Log.e("Speech model recognition failed", t);
            org.thunderdog.challegram.Tgx101Diag.mark("transcription: model " + model.id + " failed " + t.getClass().getSimpleName());
          }
          final String recognized = text;
          UI.post(() -> {
            if (recognized != null && !recognized.isEmpty()) {
              finish(recognized);
            } else {
              fail(Lang.getString(R.string.TranscriptionFailed));
            }
            deviceDone();
          });
        }, "VoiceTranscriptionModel").start();
      }));
    }

    // An audio file: may be an hour long, so it is decoded and recognized in parts, the words coming in as they are ready

    void recognizeFile () {
      if (Tgx101SpeechModels.active() == null) {
        fail(Lang.getString(Tgx101SpeechModels.isSupported() ? R.string.Tgx101SpeechModelMissing : R.string.TranscriptionUnavailable));
        return;
      }
      enqueueDevice(() -> tdlib.client().send(new TdApi.DownloadFile(file.id, 32, 0, 0, true), result -> {
        if (!(result instanceof TdApi.File) || !TD.isFileLoaded((TdApi.File) result)) {
          fail(Lang.getString(R.string.TranscriptionFailed));
          deviceDone();
          return;
        }
        String path = ((TdApi.File) result).local.path;
        new Thread(() -> {
          final StringBuilder text = new StringBuilder();
          final String[] elsewhere = new String[1];
          final long[] bytes = new long[1];
          final long start = android.os.SystemClock.elapsedRealtime();
          Throwable error = null;
          try {
            org.thunderdog.challegram.dictation.Tgx101Asr.ensureLid(tdlib);
            decodeToPcm16kMono(path, pcm -> {
              final String before = text.length() > 0 ? text + " " : "";
              me.vkryl.core.lambda.RunnableData<String> onText = part -> {
                String all = before + part;
                UI.post(() -> progress(all));
              };
              boolean first = bytes[0] == 0;
              bytes[0] += pcm.length;
              String part = org.thunderdog.challegram.dictation.Tgx101Asr.transcribeAuto(pcm, first ? elsewhere : null, onText);
              if (first && elsewhere[0] != null) {
                TdApi.SpeechRecognitionModels list = org.thunderdog.challegram.dictation.Tgx101Asr.list(tdlib);
                TdApi.SpeechRecognitionModel pack = org.thunderdog.challegram.dictation.Tgx101Asr.find(list, elsewhere[0]);
                if (pack != null) {
                  UI.post(() -> offerPack(tdlib, chatId, messageId, elsewhere[0], list, pack));
                  throw new IOException("no pack");
                }
                elsewhere[0] = null;
                part = org.thunderdog.challegram.dictation.Tgx101Asr.transcribeAuto(pcm, null, onText);
              }
              if (part == null) throw new IOException("not recognized");
              text.setLength(0);
              text.append(before).append(part.trim());
            });
          } catch (Throwable t) { // what was recognized before it stays
            error = t;
            Log.e("Audio file recognition failed", t);
          }
          org.thunderdog.challegram.Tgx101Diag.mark("transcription: file, " + (bytes[0] / 32000) + " s of audio in " + (android.os.SystemClock.elapsedRealtime() - start) + " ms, " + text.length() + " chars" + (error != null ? ", failed " + error.getClass().getSimpleName() : ""));
          final boolean failed = error != null && text.toString().trim().isEmpty();
          UI.post(() -> {
            if (failed) {
              fail(elsewhere[0] != null ? Lang.getString(R.string.Tgx101SpeechPackMissing, org.thunderdog.challegram.dictation.Tgx101Asr.languageName(elsewhere[0]).toLowerCase()) : Lang.getString(R.string.TranscriptionFailed));
            } else {
              finish(text.toString().trim());
            }
            deviceDone();
          });
        }, "AudioFileTranscription").start();
      }));
    }

    private static void offerPack (Tdlib tdlib, long chatId, long messageId, String lang, TdApi.SpeechRecognitionModels list, TdApi.SpeechRecognitionModel pack) {
      org.thunderdog.challegram.navigation.ViewController<?> c = UI.getCurrentStackItem();
      if (c == null || c.isDestroyed()) return;
      TdApi.File f = pack.document.document;
      String size = Math.max(1, Math.round((f.size != 0 ? f.size : f.expectedSize) / 1048576f)) + " " + Lang.getString(R.string.Tgx101Megabytes);
      String title = org.thunderdog.challegram.dictation.Tgx101Asr.packTitle(pack.languageCodes);
      c.showOptions(Lang.getString(R.string.Tgx101SpeechPackOffer, org.thunderdog.challegram.dictation.Tgx101Asr.languageName(lang).toLowerCase(), title, size),
        new int[] {R.id.btn_done, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.Tgx101SpeechPackOfferDownload), Lang.getString(R.string.Cancel)},
        null, new int[] {R.drawable.baseline_file_download_24, R.drawable.baseline_cancel_24}, (v, id) -> {
          if (id == R.id.btn_done) {
            UI.showToast(Lang.getString(R.string.Tgx101SpeechModelDownloading, 0), android.widget.Toast.LENGTH_SHORT);
            Tgx101SpeechModels.downloadPack(tdlib, list, pack, () -> tdlib.client().send(new TdApi.GetMessage(chatId, messageId), m -> {
              if (m instanceof TdApi.Message) UI.post(() -> start(tdlib, (TdApi.Message) m, tgx.td.ChatId.isSecret(chatId)));
            }));
          }
          return true;
        });
    }

    // Cloudflare Workers AI (Whisper), with the user's own account; if it fails — Telegram, then the phone

    void recognizeOnCloudflare () {
      tdlib.client().send(new TdApi.DownloadFile(file.id, 32, 0, 0, true), result -> {
        if (!(result instanceof TdApi.File) || !TD.isFileLoaded((TdApi.File) result)) {
          recognizeOnServerOnly();
          return;
        }
        String path = ((TdApi.File) result).local.path;
        new Thread(() -> {
          String text = null;
          long start = android.os.SystemClock.elapsedRealtime();
          try {
            byte[] pcm = decodeToPcm16kMono(path);
            text = Tgx101Cloudflare.recognize(pcm);
            org.thunderdog.challegram.Tgx101Diag.mark("transcription: cloudflare, " + (pcm.length / 32000) + " s of audio in " + (android.os.SystemClock.elapsedRealtime() - start) + " ms, " + text.length() + " chars");
          } catch (Throwable t) {
            Log.e("Cloudflare speech recognition failed", t);
            org.thunderdog.challegram.Tgx101Diag.mark("transcription: cloudflare failed " + t.getClass().getSimpleName() + ": " + t.getMessage());
          }
          final String recognized = text;
          UI.post(() -> {
            if (recognized != null && !recognized.trim().isEmpty()) {
              finish(recognized.trim());
            } else {
              recognizeOnServerOnly();
            }
          });
        }, "VoiceTranscriptionCloudflare").start();
      });
    }

    private void recognizeOnServerOnly () {
      recognizeOnServer(); // Telegram, and the phone after it
    }

    // On device

    void recognizeOnDevice () {
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
        Context c = org.thunderdog.challegram.unsorted.AppContext.get();
        boolean available = SpeechRecognizer.isRecognitionAvailable(c);
        boolean onDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && SpeechRecognizer.isOnDeviceRecognitionAvailable(c);
        android.content.ComponentName service = null;
        try {
          String s = android.provider.Settings.Secure.getString(c.getContentResolver(), "voice_recognition_service");
          service = s != null ? android.content.ComponentName.unflattenFromString(s) : null;
        } catch (Throwable ignored) { }
        org.thunderdog.challegram.Tgx101Diag.mark("transcription: on device, sdk " + Build.VERSION.SDK_INT + ", recognizer " + available + ", on-device " + onDevice + ", service " + (service != null ? service.getPackageName() : "none") + ", language " + (Build.VERSION.SDK_INT >= 21 ? Locale.getDefault().toLanguageTag() : Locale.getDefault().toString()));
      }
      Tgx101SpeechModels.Model model = Tgx101SpeechModels.active();
      if (model != null) {
        recognizeWithModel(model);
        return;
      }
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !SpeechRecognizer.isRecognitionAvailable(org.thunderdog.challegram.unsorted.AppContext.get())) {
        fail(Lang.getString(Tgx101SpeechModels.isSupported() ? R.string.Tgx101SpeechModelMissing : R.string.TranscriptionUnavailable));
        return;
      }
      enqueueDevice(() -> tdlib.client().send(new TdApi.DownloadFile(file.id, 32, 0, 0, true), result -> {
        if (!(result instanceof TdApi.File) || !TD.isFileLoaded((TdApi.File) result)) {
          fail(Lang.getString(R.string.TranscriptionFailed));
          deviceDone();
          return;
        }
        String path = ((TdApi.File) result).local.path;
        new Thread(() -> {
          byte[] pcm;
          try {
            pcm = decodeToPcm16kMono(path);
          } catch (Throwable t) {
            Log.e("Unable to decode audio for transcription", t);
            fail(Lang.getString(R.string.TranscriptionFailed));
            deviceDone();
            return;
          }
          UI.post(() -> startRecognizer(pcm));
        }, "VoiceTranscription").start();
      }));
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    void startRecognizer (byte[] pcm) {
      Context context = org.thunderdog.challegram.unsorted.AppContext.get();
      final SpeechRecognizer recognizer = SpeechRecognizer.isOnDeviceRecognitionAvailable(context) ?
        SpeechRecognizer.createOnDeviceSpeechRecognizer(context) :
        SpeechRecognizer.createSpeechRecognizer(context);

      final ParcelFileDescriptor[] pipe;
      try {
        pipe = ParcelFileDescriptor.createPipe();
      } catch (IOException e) {
        recognizer.destroy();
        fail(Lang.getString(R.string.TranscriptionFailed));
        deviceDone();
        return;
      }

      final StringBuilder text = new StringBuilder();
      recognizer.setRecognitionListener(new RecognitionListener() {
        private boolean ended;

        private void appendResults (Bundle results) {
          java.util.ArrayList<String> matches = results != null ? results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
          if (matches != null && !matches.isEmpty() && !matches.get(0).isEmpty()) {
            if (text.length() > 0) {
              text.append(' ');
            }
            text.append(matches.get(0));
            progress(text.toString());
          }
        }

        private void end (@Nullable String error) {
          if (ended) return;
          ended = true;
          recognizer.destroy();
          closeQuietly(pipe[0]);
          if (error == null) {
            finish(text.toString());
          } else {
            fail(error);
          }
          deviceDone();
        }

        @Override public void onSegmentResults (Bundle segmentResults) { appendResults(segmentResults); }
        @Override public void onEndOfSegmentedSession () { end(null); }
        @Override public void onResults (Bundle results) { appendResults(results); org.thunderdog.challegram.Tgx101Diag.mark("transcription: on-device done, " + text.length() + " chars"); end(null); }
        @Override public void onError (int error) {
          Log.w("On-device speech recognition error: %d", error);
          org.thunderdog.challegram.Tgx101Diag.mark("transcription: on-device error " + error + (text.length() > 0 ? " after some text" : ""));
          if (text.length() > 0) {
            end(null);
          } else {
            end(Lang.getString(error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED || error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ?
              R.string.TranscriptionLanguageUnavailable : Tgx101SpeechModels.isSupported() ? R.string.Tgx101SpeechModelMissing : R.string.TranscriptionFailed));
          }
        }
        @Override public void onReadyForSpeech (Bundle params) { }
        @Override public void onBeginningOfSpeech () { }
        @Override public void onRmsChanged (float rmsdB) { }
        @Override public void onBufferReceived (byte[] buffer) { }
        @Override public void onEndOfSpeech () { }
        @Override public void onPartialResults (Bundle partialResults) { }
        @Override public void onEvent (int eventType, Bundle params) { }
      });

      Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
      intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
      intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag());
      intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, pipe[0]);
      intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT);
      intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, RECOGNIZER_SAMPLE_RATE);
      intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1);
      // The session ends when the audio source is closed, with results per segment.
      if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
        // Google's speech service (com.google.android.tts) ends a segmented session with ERROR_CLIENT (log 15:50:04):
        // a plain session there, the result comes in onResults
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000);
      } else {
        intent.putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE);
      }
      // Google's speech service answers ERROR_NETWORK for audio fed from another app in its online mode
      // (log 2026-10-03), so the language's downloaded model is used when there is one, or its download is started
      final String language = Locale.getDefault().toLanguageTag();
      final Runnable go = () -> {
        recognizer.startListening(intent);
        new Thread(() -> {
          try (FileOutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])) {
            out.write(pcm);
          } catch (IOException e) {
            Log.w("Unable to feed audio to the recognizer", e);
          }
        }, "VoiceTranscriptionFeed").start();
      };
      // Google's service may answer both onError and onSupportResult (log 15:47:51: error 14, then the result twice):
      // only the first decision starts the recognizer, a second startListening fails the session with ERROR_CLIENT
      final boolean[] decided = new boolean[1];
      try {
        recognizer.checkRecognitionSupport(intent, UI::post, new android.speech.RecognitionSupportCallback() {
          @Override
          public void onSupportResult (@NonNull android.speech.RecognitionSupport support) {
            if (decided[0]) return;
            decided[0] = true;
            boolean installed = hasLanguage(support.getInstalledOnDeviceLanguages(), language);
            boolean downloadable = hasLanguage(support.getSupportedOnDeviceLanguages(), language) || hasLanguage(support.getPendingOnDeviceLanguages(), language);
            org.thunderdog.challegram.Tgx101Diag.mark("transcription: support " + language + " installed " + installed + ", downloadable " + downloadable +
              ", online " + hasLanguage(support.getOnlineLanguages(), language) + " (installed " + support.getInstalledOnDeviceLanguages() + ", pending " + support.getPendingOnDeviceLanguages() + ")");
            if (installed) {
              intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
              go.run();
            } else if (downloadable) {
              try {
                recognizer.triggerModelDownload(intent);
                org.thunderdog.challegram.Tgx101Diag.mark("transcription: model download requested for " + language);
              } catch (Throwable t) {
                Log.w("Unable to request the speech model download", t);
              }
              // (emulator crash 2026-12-20, NPE in SpeechRecognizer.handleTriggerModelDownload): the download request is only
              // queued on the main looper, and destroy() at once nulled the service it runs on — destroyed after it instead
              UI.post(recognizer::destroy);
              closeQuietly(pipe[0]);
              closeQuietly(pipe[1]);
              fail(Lang.getString(R.string.Tgx101TranscriptionModelDownloading));
              deviceDone();
            } else {
              go.run();
            }
          }

          @Override
          public void onError (int error) {
            org.thunderdog.challegram.Tgx101Diag.mark("transcription: support check error " + error);
            UI.post(() -> { // a result may still follow the error
              if (decided[0]) return;
              decided[0] = true;
              intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
              go.run();
            }, 500);
          }
        });
      } catch (Throwable t) {
        Log.w("Speech recognition support check failed", t);
        intent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        go.run();
      }
    }

    private boolean hasLanguage (@Nullable java.util.List<String> languages, String tag) {
      if (languages == null) return false;
      String lang = tag.contains("-") ? tag.substring(0, tag.indexOf('-')) : tag;
      for (String l : languages) {
        if (l.equalsIgnoreCase(tag) || l.equalsIgnoreCase(lang) || l.toLowerCase(Locale.ROOT).startsWith(lang.toLowerCase(Locale.ROOT) + "-")) {
          return true;
        }
      }
      return false;
    }
  }

  private static void closeQuietly (ParcelFileDescriptor fd) {
    try {
      fd.close();
    } catch (IOException ignored) { }
  }

  /** Decodes any audio track the platform can read (Ogg/Opus voice, MP4/AAC video notes) to 16 kHz mono PCM16. */
  private static byte[] decodeToPcm16kMono (String path) throws IOException {
    return decodeToPcm16kMono(path, null);
  }

  private interface PcmParts {
    void on (byte[] pcm) throws IOException;
  }

  private static final int PART_BYTES = 5 * 60 * RECOGNIZER_SAMPLE_RATE * 2;

  /** Where to end a part: the quietest fifth of a second of its last 10 s, so that no word is cut in two */
  private static int quietCut (byte[] pcm) {
    final int window = RECOGNIZER_SAMPLE_RATE / 5 * 2;
    int best = pcm.length - pcm.length % 2;
    long quietest = Long.MAX_VALUE;
    for (int at = Math.max(0, best - 10 * RECOGNIZER_SAMPLE_RATE * 2); at + window <= pcm.length; at += window) {
      long sum = 0;
      for (int i = at; i < at + window; i += 2) sum += Math.abs((short) ((pcm[i] & 0xff) | (pcm[i + 1] << 8)));
      if (sum < quietest) {
        quietest = sum;
        best = at + window / 4 * 2;
      }
    }
    return best;
  }

  /** With {@code parts} the sound is given out in parts of about five minutes and the answer is empty. */
  private static byte[] decodeToPcm16kMono (String path, @Nullable PcmParts parts) throws IOException {
    MediaExtractor extractor = new MediaExtractor();
    MediaCodec codec = null;
    try {
      extractor.setDataSource(path);
      int trackIndex = -1;
      MediaFormat format = null;
      for (int i = 0; i < extractor.getTrackCount(); i++) {
        MediaFormat trackFormat = extractor.getTrackFormat(i);
        String mime = trackFormat.getString(MediaFormat.KEY_MIME);
        if (mime != null && mime.startsWith("audio/")) {
          trackIndex = i;
          format = trackFormat;
          break;
        }
      }
      if (format == null) {
        throw new IOException("No audio track");
      }
      extractor.selectTrack(trackIndex);
      codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
      codec.configure(format, null, null, 0);
      codec.start();

      int sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE);
      int channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
      Resampler resampler = new Resampler(sampleRate, channels);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
      boolean inputDone = false, outputDone = false;
      while (!outputDone) {
        if (!inputDone) {
          int inIndex = codec.dequeueInputBuffer(10_000);
          if (inIndex >= 0) {
            // Android 4.4 and older have no getInputBuffer(int): the buffer array instead
            @SuppressWarnings("deprecation")
            ByteBuffer input = Build.VERSION.SDK_INT >= 21 ? codec.getInputBuffer(inIndex) : codec.getInputBuffers()[inIndex];
            input.clear();
            int size = extractor.readSampleData(input, 0);
            if (size < 0) {
              codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
              inputDone = true;
            } else {
              codec.queueInputBuffer(inIndex, 0, size, extractor.getSampleTime(), 0);
              extractor.advance();
            }
          }
        }
        int outIndex = codec.dequeueOutputBuffer(info, 10_000);
        if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
          MediaFormat outFormat = codec.getOutputFormat();
          resampler = new Resampler(outFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE), outFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT));
        } else if (outIndex >= 0) {
          if (info.size > 0) {
            @SuppressWarnings("deprecation")
            ByteBuffer output = Build.VERSION.SDK_INT >= 21 ? codec.getOutputBuffer(outIndex) : codec.getOutputBuffers()[outIndex];
            output.position(info.offset);
            output.limit(info.offset + info.size);
            resampler.process(output.slice().order(ByteOrder.nativeOrder()), out);
          }
          codec.releaseOutputBuffer(outIndex, false);
          if (parts != null && out.size() >= PART_BYTES) {
            byte[] pcm = out.toByteArray();
            int cut = quietCut(pcm);
            out.reset();
            out.write(pcm, cut, pcm.length - cut);
            parts.on(java.util.Arrays.copyOf(pcm, cut));
          }
          if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
            outputDone = true;
          }
        }
      }
      if (parts != null) {
        if (out.size() > 0) parts.on(out.toByteArray());
        return new byte[0];
      }
      return out.toByteArray();
    } finally {
      if (codec != null) {
        try { codec.stop(); } catch (Throwable ignored) { }
        codec.release();
      }
      extractor.release();
    }
  }

  /** Downmixes interleaved PCM16 to mono and resamples it to 16 kHz (linear interpolation). */
  private static class Resampler {
    private final int channels;
    private final double step;
    private double position;
    private short previous;

    Resampler (int sampleRate, int channels) {
      this.channels = Math.max(1, channels);
      this.step = (double) sampleRate / RECOGNIZER_SAMPLE_RATE;
    }

    void process (ByteBuffer pcm, ByteArrayOutputStream out) {
      int frames = pcm.remaining() / 2 / channels;
      for (int frame = 0; frame < frames; frame++) {
        int sum = 0;
        for (int c = 0; c < channels; c++) {
          sum += pcm.getShort();
        }
        short current = (short) (sum / channels);
        // Emit every output sample that falls between the previous and the current input frame.
        while (position <= 1.0) {
          int value = (int) Math.round(previous + (current - previous) * position);
          out.write(value & 0xff);
          out.write((value >> 8) & 0xff);
          position += step;
        }
        position -= 1.0;
        previous = current;
      }
    }
  }
}
