/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 20/08/2015 at 06:03
 */
package org.thunderdog.challegram.helper;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.media.audiofx.AcousticEchoCanceler;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.AutomaticGainControl;
import android.media.audiofx.NoiseSuppressor;
import android.os.SystemClock;
import android.text.TextUtils;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.N;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.BaseThread;
import org.thunderdog.challegram.filegen.GenerationInfo;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.voip.VoIPServerConfig;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.regex.Pattern;

import me.vkryl.core.lambda.CancellableRunnable;

public class Recorder implements Runnable {
  private static Recorder instance;

  public static Recorder instance () {
    if (instance == null) {
      instance = new Recorder();
    }
    return instance;
  }

  public static final int PROGRESS_FRAME_DELAY = 57;
  public static final int START_DELAY = 150; // TGx101: no longer used (see record())

  private static BaseThread recordThread, encodeThread;
  private Tdlib.Generation currentGeneration;
  private boolean isRecording, isFinished;
  private long samplesCount;
  private short[] recordSamples = new short[1024];

  private AutomaticGainControl agc;
  private NoiseSuppressor ns;
  private AcousticEchoCanceler aec;

  private Recorder () {
    recordThread = new BaseThread("RecorderThread");
    encodeThread = new BaseThread("EncoderThread");
  }

  // Public callers

  private CancellableRunnable startRunnable;

  private void setRecording (final boolean isRecording) {
    synchronized (this) {
      this.isRecording = isRecording;
      if (isRecording) {
        this.isFinished = false;
      }
    }
  }

  public void record (final Tdlib tdlib, final boolean isSecret, final Listener listener) {
    record(tdlib, isSecret, listener, false);
  }

  private void record (final Tdlib tdlib, final boolean isSecret, final Listener listener, boolean isResume) {
    setRecording(true);
    encodeThread.post(() -> recordThread.post(startRunnable = new CancellableRunnable() {
      @Override
      public void act () {
        startRunnable = null;
        synchronized (Recorder.this) {
          if (!isRecording) {
            return;
          }
        }
        startRecording(tdlib, isSecret, listener, isResume);
      }
    }, 0), 0); // TGx101 (user 2026-11-11 «запись голосового начинается поздно»): no START_DELAY — the mic opens at once
  }

  public void resume (final Tdlib tdlib, final boolean isSecret, final Listener listener) {
    record(tdlib, isSecret, listener, true);
  }

  public void save (boolean allowResuming) {
    setRecording(false);
    if ((allowResuming ? recordTimeCount : 0) + (SystemClock.elapsedRealtime() - recordStart) < 700l) {
      cancel();
      return;
    }
    stopRecording(false, allowResuming);
  }

  public void cancel () {
    setRecording(false);
    stopRecording(true, false);
  }

  public void finish (boolean isCanceled) {
    synchronized (this) {
      isFinished = true;
    }

    encodeThread.post(() -> {
      if (recorder == null) {
        if (currentGeneration != null) {
          tdlib.finishGeneration(currentGeneration, isCanceled ? new TdApi.Error(-1, "Canceled") : null);
          currentGeneration = null;
        }
      }
    }, 0);
  }

  // Internal

  private void dispatchError () {
    if (currentGeneration != null) {
      tdlib.finishGeneration(currentGeneration, new TdApi.Error());
      currentGeneration = null;
    }
    encodeThread.post(() -> cleanupRecording(true, false), 0);
    UI.post(() -> listener.onFail());
  }

  private long recordStart;
  private int recordTimeCount;
  private long lastDispatchTime;

  public boolean isRecording () {
    return isRecording;
  }

  private void dispatchProgress () {
    if (!isRecording) {
      return;
    }
    long ms = System.currentTimeMillis();

    if (ms - lastDispatchTime >= PROGRESS_FRAME_DELAY) {
      lastDispatchTime = ms;
      recordThread.post(() -> processProgress(), PROGRESS_FRAME_DELAY);
    }
  }

  private AudioRecord recorder;
  private Tdlib tdlib;
  private Recorder.Listener listener;
  private ArrayList<ByteBuffer> buffers;
  private ByteBuffer fileBuffer;
  private int bufferSize;

  // TGx101 (user 2026-11-11 «как только я нажал на кнопку, секунды и запись должны сразу идти»): the mic opens first and
  // reads at once; the file (TDLib's PreliminaryUploadFile round trip, which may take hundreds of ms) and the encoder are
  // made meanwhile on encodeThread — the buffers read before it is ready wait in encodeThread's queue and go into the file
  // first, so nothing from the press on is lost and the timer starts with the mic, not with TDLib's answer.
  private boolean encoderReady;
  private long tgx101MicStart;

  private void startRecording (Tdlib tdlib, boolean isSecret, Recorder.Listener listener, boolean isResume) {
    this.tdlib = tdlib;
    this.listener = listener;
    final long t0 = SystemClock.elapsedRealtime();

    try {
      if (bufferSize == 0) {
        bufferSize = AudioRecord.getMinBufferSize(48000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);

        if (bufferSize <= 0) {
          bufferSize = 1280;
        }
      }

      if (buffers == null) {
        buffers = new ArrayList<>(5);
        for (int i = 0; i < 5; i++) {
          ByteBuffer buffer = ByteBuffer.allocateDirect(4096);
          buffer.order(ByteOrder.nativeOrder());
          buffers.add(buffer);
        }
      }

      recorder = new AudioRecord(MediaRecorder.AudioSource.MIC, 48000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferSize * 10);
      tgx101PickMicrophone(recorder);
    } catch (Throwable t) {
      Log.e("Couldn't set up recorder", t);
      dispatchError();
      return;
    }

    // Queued before the first buffer, so encodeThread prepares the file before it writes anything
    encodeThread.post(() -> startEncoder(tdlib, isSecret, isResume, t0), 0);

    try {
      tryInitEnhancers();
      if (!isResume) {
        recordStart = SystemClock.elapsedRealtime();
      }
      removeFile = true;
      allowResuming = false;
      recorder.startRecording();
      tgx101MicStart = SystemClock.elapsedRealtime();
      tgx101LogRoute(recorder);
      org.thunderdog.challegram.Tgx101Diag.mark("voice: mic on in " + (tgx101MicStart - t0) + " ms" + (isResume ? " (resume)" : ""));
      if (!isResume) {
        initMaxAmplitude();
      }
      recordThread.post(this::processProgress, 0); // the timer starts now
      dispatchRecord();
    } catch (Throwable t) {
      if (recorder != null) {
        try {
          recorder.stop();
        } catch (Throwable ignored) { }
      }
      Log.e("Couldn't start recording", t);
      dispatchError();
    }
  }

  private void startEncoder (Tdlib tdlib, boolean isSecret, boolean isResume, long t0) {
    encoderReady = false; // set and read only on encodeThread, so the last recording's queued buffers are still written
    final String id = "voice" + GenerationInfo.randomStamp();
    Tdlib.Generation generation = isResume ? currentGeneration :
      tdlib.generateFile(id, new TdApi.FileTypeVoiceNote(), isSecret, 1, 5000);

    if (generation == null) {
      failEncoder();
      return;
    }

    currentGeneration = generation;

    try {
      if (isResume) {
        if (resumeFile == null || !U.moveFile(resumeFile, new File(generation.destinationPath + ".resume"))) {
          failEncoder();
          return;
        }

        if (N.resumeRecord(generation.destinationPath, 48000) == 0) {
          failEncoder();
          return;
        }
      } else {
        if (N.startRecord(generation.destinationPath, 48000) == 0) {
          failEncoder();
          return;
        }
        recordTimeCount = 0;
      }

      if (fileBuffer == null) {
        fileBuffer = ByteBuffer.allocateDirect(1920);
        fileBuffer.order(ByteOrder.nativeOrder());
      } else {
        fileBuffer.rewind();
      }
    } catch (Throwable t) {
      Log.e("Couldn't set up voice encoder", t);
      failEncoder();
      return;
    }
    encoderReady = true;
    org.thunderdog.challegram.Tgx101Diag.mark("voice: file ready in " + (SystemClock.elapsedRealtime() - t0) + " ms");
  }

  /** encodeThread: the file or the encoder could not be made — the mic stops, its read loop then cleans up */
  private void failEncoder () {
    encoderReady = false;
    org.thunderdog.challegram.Tgx101Diag.mark("voice: file failed");
    if (currentGeneration != null) {
      tdlib.finishGeneration(currentGeneration, new TdApi.Error());
      currentGeneration = null;
    }
    recordThread.post(() -> {
      removeFile = true;
      allowResuming = false;
      if (recorder != null) {
        try {
          recorder.stop();
        } catch (Throwable ignored) { }
      } else {
        encodeThread.post(() -> cleanupRecording(true, false), 0);
      }
    }, 0);
    final Listener listener = this.listener;
    if (listener != null) {
      UI.post(listener::onFail);
    }
  }

  private File resumeFile;

  private void cleanupRecording (boolean removeFile, boolean allowResuming) {
    encoderReady = false;
    N.stopRecord(!removeFile && allowResuming);
    setRecording(false);
    if (currentGeneration != null) {
      if (!removeFile && allowResuming) {
        final File resumeSrc = new File(currentGeneration.destinationPath + ".resume");
        if (resumeFile == null) {
          resumeFile = new File(resumeSrc.getParent(), "voice.resume");
        }
        U.moveFile(resumeSrc, resumeFile);
      }
      if (!removeFile && listener != null) {
        listener.onSave(currentGeneration, Math.round((float) recordTimeCount / 1000f), getWaveform());
      }
      if (removeFile || isFinished || !allowResuming) {
        tdlib.finishGeneration(currentGeneration, removeFile ? new TdApi.Error(-1, "Canceled") : null);
        currentGeneration = null;
      }
      /* else {
        long size = new File(currentGeneration.destinationPath).length();
        tdlib.client().send(new TdApi.SetFileGenerationProgress(currentGeneration.generationId, 0, size), tdlib.silentHandler());
      }*/
    }
    if (recorder != null) {
      recorder.release();
      recorder = null;
    }
    tgx101CloseCallChannel();
  }

  // TGx101 (user 2026-11-25 «в машине при записи голосового машина думает, что это звонок, и видео потом идёт как
  // разговор», variant В): the microphone is named to the system instead of left for it to pick — it opened the car's call
  // channel (Bluetooth hands-free) for its microphone and kept it after. Auto: a wired / USB headset's microphone, else
  // the phone's (Bluetooth can't be told a car from earbuds without a permission); «external» the connected device's,
  // Bluetooth through its hands-free channel opened here and closed after; «phone» the built-in one. Journal: what it was.

  private boolean tgx101ScoOpened;

  private void tgx101PickMicrophone (AudioRecord recorder) {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) return;
    try {
      android.media.AudioManager am = (android.media.AudioManager) org.thunderdog.challegram.unsorted.AppContext.get().getSystemService(android.content.Context.AUDIO_SERVICE);
      if (am == null) return;
      android.media.AudioDeviceInfo builtin = null, wired = null, bluetooth = null;
      for (android.media.AudioDeviceInfo d : am.getDevices(android.media.AudioManager.GET_DEVICES_INPUTS)) {
        switch (d.getType()) {
          case android.media.AudioDeviceInfo.TYPE_BUILTIN_MIC: if (builtin == null) builtin = d; break;
          case android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET:
          case android.media.AudioDeviceInfo.TYPE_USB_HEADSET:
          case android.media.AudioDeviceInfo.TYPE_USB_DEVICE: if (wired == null) wired = d; break;
          case android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO: if (bluetooth == null) bluetooth = d; break;
          default:
            if (d.getType() == 26 /* TYPE_BLE_HEADSET, Android 12 */ && bluetooth == null) bluetooth = d;
        }
      }
      int mode = org.thunderdog.challegram.unsorted.Settings.instance().tgx101VoiceMic();
      if (mode != org.thunderdog.challegram.unsorted.Settings.TGX101_VOICE_MIC_EXTERNAL) tgx101CloseStaleCallChannel();
      if (mode == org.thunderdog.challegram.unsorted.Settings.TGX101_VOICE_MIC_AUTO) {
        // (user 2026-11-25 «если стоит авто — как сейчас, телефон берёт из того источника, к которому подключён»): no ask
        org.thunderdog.challegram.Tgx101Diag.mark("voice mic: auto — the phone picks, bluetooth " + (bluetooth != null) + ", wired " + (wired != null));
        return;
      }
      android.media.AudioDeviceInfo pick;
      if (mode == org.thunderdog.challegram.unsorted.Settings.TGX101_VOICE_MIC_PHONE) {
        pick = builtin;
      } else if (mode == org.thunderdog.challegram.unsorted.Settings.TGX101_VOICE_MIC_EXTERNAL) {
        pick = wired != null ? wired : bluetooth != null ? bluetooth : builtin;
      } else {
        pick = builtin;
      }
      if (pick != null && pick.getType() == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO && !am.isBluetoothScoOn()) {
        am.startBluetoothSco();
        am.setBluetoothScoOn(true);
        tgx101ScoOpened = true;
      }
      boolean set = pick != null && recorder.setPreferredDevice(pick);
      org.thunderdog.challegram.Tgx101Diag.mark("voice mic: mode " + mode + ", asked " + (pick != null ? pick.getType() + " " + pick.getProductName() : "none") + (set ? "" : " (not taken)") + ", bluetooth " + (bluetooth != null) + ", wired " + (wired != null));
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("voice mic: pick failed " + t);
    }
  }

  private static void tgx101LogRoute (AudioRecord recorder) {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.N) return;
    try {
      android.media.AudioDeviceInfo d = recorder.getRoutedDevice();
      android.media.AudioManager am = (android.media.AudioManager) org.thunderdog.challegram.unsorted.AppContext.get().getSystemService(android.content.Context.AUDIO_SERVICE);
      org.thunderdog.challegram.Tgx101Diag.mark("voice mic: recording from " + (d != null ? d.getType() + " " + d.getProductName() : "?") + ", audio mode " + (am != null ? am.getMode() : -1) + ", call channel " + (am != null && am.isBluetoothScoOn()));
    } catch (Throwable ignored) { }
  }

  /**
   * (user 2026-11-27 «записываю голосовое, а микрофон по-прежнему берёт из машины»; journal 14:39–14:40: recorded from the
   * phone's own microphone, but the car's call channel left open by the call that had ended at 14:39:31 — the car took it
   * for a call) with no call on the phone, a call channel still open is nobody's — it is closed before the recording
   */
  private static void tgx101CloseStaleCallChannel () {
    try {
      android.media.AudioManager am = (android.media.AudioManager) org.thunderdog.challegram.unsorted.AppContext.get().getSystemService(android.content.Context.AUDIO_SERVICE);
      if (am == null) return;
      int audioMode = am.getMode();
      boolean inCall = audioMode == android.media.AudioManager.MODE_IN_CALL || audioMode == android.media.AudioManager.MODE_IN_COMMUNICATION || audioMode == android.media.AudioManager.MODE_RINGTONE
        || org.thunderdog.challegram.service.TGCallService.currentInstance() != null || org.thunderdog.challegram.voip.Tgx101GroupCall.current() != null;
      if (inCall) return;
      boolean closed = false;
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && am.getCommunicationDevice() != null
        && am.getCommunicationDevice().getType() != android.media.AudioDeviceInfo.TYPE_BUILTIN_EARPIECE) {
        am.clearCommunicationDevice();
        closed = true;
      }
      if (am.isBluetoothScoOn()) {
        am.setBluetoothScoOn(false);
        am.stopBluetoothSco();
        closed = true;
      }
      if (closed) org.thunderdog.challegram.Tgx101Diag.mark("voice mic: a call channel left open with no call — closed before the recording");
    } catch (Throwable ignored) { }
  }

  private void tgx101CloseCallChannel () {
    try {
      android.media.AudioManager am = (android.media.AudioManager) org.thunderdog.challegram.unsorted.AppContext.get().getSystemService(android.content.Context.AUDIO_SERVICE);
      if (am == null) return;
      // (user 2026-11-25 «а если идёт звонок? звонок должен идти через машину»): only the channel opened here for «external»,
      // and never while the phone is in any call — Telegram's, a phone call or another app's
      int audioMode = am.getMode();
      boolean inCall = audioMode == android.media.AudioManager.MODE_IN_CALL || audioMode == android.media.AudioManager.MODE_IN_COMMUNICATION || audioMode == android.media.AudioManager.MODE_RINGTONE
        || org.thunderdog.challegram.service.TGCallService.currentInstance() != null || org.thunderdog.challegram.voip.Tgx101GroupCall.current() != null;
      if (tgx101ScoOpened && !inCall) {
        am.setBluetoothScoOn(false);
        am.stopBluetoothSco();
        org.thunderdog.challegram.Tgx101Diag.mark("voice mic: our call channel closed after the recording");
      } else if (am.isBluetoothScoOn()) {
        org.thunderdog.challegram.Tgx101Diag.mark("voice mic: a call channel is open after the recording, not ours or in a call (mode " + audioMode + ") — left as it is");
      }
      tgx101ScoOpened = false;
    } catch (Throwable ignored) { }
  }

  /** TGx101: the live text of the voice message being recorded gets the microphone's samples */
  public static volatile org.thunderdog.challegram.dictation.Tgx101LiveDictation tgx101Tap;

  // Recording internal

  private void dispatchRecord () {
    recordThread.post(this, 0);
  }

  @Override
  public void run () {
    if (recorder == null) {
      return;
    }

    ByteBuffer buffer;
    if (buffers.isEmpty()) {
      buffer = ByteBuffer.allocateDirect(bufferSize);
      buffer.order(ByteOrder.nativeOrder());
    } else {
      buffer = buffers.get(0);
      buffers.remove(0);
    }
    buffer.rewind();

    int length = recorder.read(buffer, buffer.capacity());

    if (length <= 0) {
      buffers.add(buffer);
      encodeThread.post(() -> cleanupRecording(removeFile, allowResuming), 0);
      return;
    }

    buffer.limit(length);
    final ByteBuffer finalBuffer = buffer;
    final boolean flush = length != buffer.capacity();

    calculateMaxAmplitude(buffer, length);
    org.thunderdog.challegram.dictation.Tgx101LiveDictation tap = tgx101Tap;
    if (tap != null) tap.push48k(buffer, length); // TGx101: the voice's text while it is recorded (absolute reads only)

    encodeThread.post(() -> processBuffer(finalBuffer, flush), 0);

    dispatchRecord();
    dispatchProgress();
  }

  private void processBuffer (final ByteBuffer buffer, boolean flush) {
    if (!encoderReady) { // TGx101: the file failed — the buffer is dropped
      recordThread.post(() -> buffers.add(buffer), 0);
      return;
    }
    while (buffer.hasRemaining()) {
      int oldLimit = -1;
      if (buffer.remaining() > fileBuffer.remaining()) {
        oldLimit = buffer.limit();
        buffer.limit(fileBuffer.remaining() + buffer.position());
      }
      fileBuffer.put(buffer);
      if (fileBuffer.position() == fileBuffer.limit() || flush) {
        if (N.writeFrame(fileBuffer, !flush ? fileBuffer.limit() : buffer.position()) != 0) {
          // tdlib.client().send(new TdApi.SetFileGenerationProgress(currentGeneration.generationId, 0, new File(currentGeneration.destinationPath).length()), tdlib.silentHandler());
          fileBuffer.rewind();
          recordTimeCount += fileBuffer.limit() / 3 / 2 / 16;
        }
      }
      if (oldLimit != -1) {
        buffer.limit(oldLimit);
      }
    }
    recordThread.post(() -> buffers.add(buffer), 0);
  }

  private boolean removeFile;
  private boolean allowResuming;

  private void stopRecording (final boolean removeFile, final boolean allowResuming) {
    encodeThread.post(() -> {
      final boolean started;
      if (startRunnable != null) {
        startRunnable.cancel();
        startRunnable = null;
        started = false;
      } else {
        started = true;
      }
      recordThread.post(() -> {
        if (started) {
          Recorder.this.removeFile = removeFile;
          Recorder.this.allowResuming = allowResuming;
          if (recorder == null) {
            return;
          }
          try {
            recorder.stop();
            tryReleaseEnhancers();
          } catch (Throwable t) {
            Log.e("Cannot stop recorder", t);
          }
        } else {
          cleanupRecording(removeFile, allowResuming);
        }
      }, 0);
    }, 0);
  }

  public byte[] getWaveform () {
    return N.getWaveform2(recordSamples, recordSamples.length);
  }

  // Progress

  private void processProgress () {
    if (recorder != null) {
      final float amplitude = getMaxAmplitude();
      if (listener != null && isRecording) {
        UI.post(() -> {
          listener.onAmplitude(amplitude);
          // listener.onProgress(System.currentTimeMillis() - recordStart);
        });
      }
    }
  }

  // Amplitude

  private float lastAmplitude;

  private void initMaxAmplitude () {
    lastAmplitude = 0;
    if (samplesCount > 0) {
      Arrays.fill(recordSamples, (short) 0);
      samplesCount = 0;
    }
  }

  /*private static final int MAX_PCM = 8000;
  private static final int MIN_PCM = 5500;*/

  private void calculateMaxAmplitude (ByteBuffer buffer, int length) {
    double sum = 0;
    try {
      long newSamplesCount = samplesCount + length / 2;
      int currentPart = (int) (((double) samplesCount / (double) newSamplesCount) * recordSamples.length);
      int newPart = recordSamples.length - currentPart;
      float sampleStep;
      if (currentPart != 0) {
        sampleStep = (float) recordSamples.length / (float) currentPart;
        float currentNum = 0;
        for (int a = 0; a < currentPart; a++) {
          recordSamples[a] = recordSamples[(int) currentNum];
          currentNum += sampleStep;
        }
      }
      int currentNum = currentPart;
      float nextNum = 0;
      sampleStep = (float) length / 2 / (float) newPart;
      for (int i = 0; i < length / 2; i++) {
        short peak = buffer.getShort();
        if (peak > 2500) {
          sum += peak * peak;
        }
        if (i == (int) nextNum && currentNum < recordSamples.length) {
          recordSamples[currentNum] = peak;
          nextNum += sampleStep;
          currentNum++;
        }
      }
      samplesCount = newSamplesCount;
    } catch (Throwable t) {
      Log.e(Log.TAG_VOICE, "Cannot calculate max amplitude", t);
    }
    buffer.position(0);

    lastAmplitude = (float) Math.sqrt(sum / length / 2);
  }

  private float getMaxAmplitude () {
    return lastAmplitude;
  }

  private static Pattern makeNonEmptyRegex(String configKey){
    String r= VoIPServerConfig.getString(configKey, "");
    if(TextUtils.isEmpty(r))
      return null;
    try{
      return Pattern.compile(r);
    }catch(Exception x){
      Log.e(x);
      return null;
    }
  }

  public static boolean isGoodAudioEffect(AudioEffect effect){
    Pattern globalImpl=makeNonEmptyRegex("adsp_good_impls"), globalName=makeNonEmptyRegex("adsp_good_names");
    AudioEffect.Descriptor desc=effect.getDescriptor();
    Log.d(effect.getClass().getSimpleName()+": implementor="+desc.implementor+", name="+desc.name);
    if(globalImpl!=null && globalImpl.matcher(desc.implementor).find()){
      return true;
    }
    if(globalName!=null && globalName.matcher(desc.name).find()){
      return true;
    }
    if(effect instanceof AcousticEchoCanceler){
      Pattern impl=makeNonEmptyRegex("aaec_good_impls"), name=makeNonEmptyRegex("aaec_good_names");
      if(impl!=null && impl.matcher(desc.implementor).find())
        return true;
      if(name!=null && name.matcher(desc.name).find())
        return true;
    }
    if(effect instanceof NoiseSuppressor){
      Pattern impl=makeNonEmptyRegex("ans_good_impls"), name=makeNonEmptyRegex("ans_good_names");
      if (impl!=null && impl.matcher(desc.implementor).find()) {
        return true;
      }

      return name != null && name.matcher(desc.name).find();
    }
    return false;
  }

  private void tryInitEnhancers () {
    try {
      if (AutomaticGainControl.isAvailable()) {
        agc = AutomaticGainControl.create(recorder.getAudioSessionId());
        if (agc != null)
          agc.setEnabled(true);
      } else {
        Log.w(Log.TAG_VOICE, "AutomaticGainControl is not available on this device");
      }
    } catch (Throwable x) {
      Log.e(Log.TAG_VOICE,"Error creating AutomaticGainControl", x);
    }

    try {
      if (NoiseSuppressor.isAvailable()) {
        ns = NoiseSuppressor.create(recorder.getAudioSessionId());
        if (ns != null)
          ns.setEnabled(isGoodAudioEffect(ns));
      } else {
        Log.w(Log.TAG_VOICE, "NoiseSuppressor is not available on this device");
      }
    } catch (Throwable x) {
      Log.e(Log.TAG_VOICE, "Error creating NoiseSuppressor", x);
    }

    try {
      if (AcousticEchoCanceler.isAvailable()) {
        aec = AcousticEchoCanceler.create(recorder.getAudioSessionId());
        if (aec != null)
          aec.setEnabled(isGoodAudioEffect(aec));
      } else {
        Log.w(Log.TAG_VOICE, "AcousticEchoCanceler is not available on this device");
      }
    } catch (Throwable x) {
      Log.e(Log.TAG_VOICE, "Error creating AcousticEchoCanceler", x);
    }
  }

  private void tryReleaseEnhancers () {
    if (agc != null) {
      agc.release();
      agc = null;
    }

    if (ns != null) {
      ns.release();
      ns = null;
    }

    if (aec != null) {
      aec.release();
      aec = null;
    }
  }

  public interface Listener {
    void onAmplitude (float amplitude);
    void onFail ();
    void onSave (Tdlib.Generation generation, int duration, byte[] waveform);
  }
}
