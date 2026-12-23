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
 * File created on 28/03/2023
 */
package org.thunderdog.challegram.voip;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.voip.annotation.AudioState;
import org.thunderdog.challegram.voip.annotation.CallNetworkType;
import org.thunderdog.challegram.voip.annotation.VideoState;

@SuppressWarnings("JavaJniMissingFunction")
public class TgCallsController extends VoIPInstance {
  private final String version;
  private long nativePtr;
  public TgCallsController (
    @NonNull Tdlib tdlib,
    @NonNull TdApi.Call call,
    @NonNull CallConfiguration configuration,
    @NonNull CallOptions options,
    @NonNull ConnectionStateListener stateListener,
    String version,
    @Nullable byte[] opusDnnWeights
  ) {
    super(tdlib, call, configuration, options, stateListener);
    if (configuration.state.encryptionKey.length != 256)
      throw new IllegalArgumentException(Integer.toString(configuration.state.encryptionKey.length));
    this.version = version;
    tgx101SkipForeignInterfaces();
    this.nativePtr = newInstance(version, configuration, options, opusDnnWeights);
    if (nativePtr != 0) {
      Tgx101Video.onInstanceCreated(nativePtr, call); // TGx101: video calls
    }
  }

  /**
   * (user 2026-12-03 14:05: a call with nothing heard — the hotspot was on and the call went over its wlan2, taken for Wi-Fi
   * by its name; the earlier calls, heard, went over rmnet or wlan0): only the phone's own networks (mobile, Wi-Fi, VPN —
   * what Android lists) carry a call; any other interface that is up is left out
   */
  static void tgx101SkipForeignInterfaces () {
    java.util.ArrayList<String> skipped = new java.util.ArrayList<>();
    java.util.HashSet<String> own = new java.util.HashSet<>();
    try {
      android.net.ConnectivityManager cm = (android.net.ConnectivityManager) org.thunderdog.challegram.tool.UI.getContext().getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
      if (cm != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
        for (android.net.Network network : cm.getAllNetworks()) {
          android.net.LinkProperties props = cm.getLinkProperties(network);
          String name = props != null ? props.getInterfaceName() : null;
          if (name != null) own.add(name);
        }
      }
      if (!own.isEmpty()) {
        java.util.Enumeration<java.net.NetworkInterface> all = java.net.NetworkInterface.getNetworkInterfaces();
        while (all != null && all.hasMoreElements()) {
          java.net.NetworkInterface iface = all.nextElement();
          String name = iface.getName();
          if (name == null || own.contains(name) || iface.isLoopback() || !iface.isUp()) continue;
          // the IPv4 side of an IPv6-only mobile network (clat) belongs to it
          if (name.startsWith("v4-") || name.startsWith("clat")) continue;
          skipped.add(name);
        }
      }
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("call networks: could not list (" + t.getClass().getSimpleName() + ") — none left out");
      skipped.clear();
    }
    try {
      org.thunderdog.challegram.N.tgx101SetCallSkippedInterfaces(skipped.toArray(new String[0]));
      org.thunderdog.challegram.Tgx101Diag.mark("call networks: the phone's " + own + ", left out " + skipped);
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("call networks: native side missing (" + t.getClass().getSimpleName() + ")");
    }
  }

  private long nativePtr () {
    long ptr = nativePtr;
    if (ptr == 0)
      throw new IllegalStateException();
    return ptr;
  }

  private native long newInstance (
    @NonNull String version,
    @NonNull CallConfiguration configuration,
    @NonNull CallOptions options,
    @Nullable byte[] opusDnnWeights
  );

  private native long preferredConnectionId (long ptr);
  private native @Nullable String lastError (long ptr);
  private native @Nullable String debugLog (long ptr);
  private native void fetchNetworkStats (long ptr, NetworkStats out);

  private native void processIncomingSignalingData (long ptr, byte[] buffer);

  private native void updateNetworkType (long ptr, @CallNetworkType int newType);
  private native void updateMicrophoneDisabled (long ptr, boolean isDisabled);
  private native void updateEchoCancellationStrength (long ptr, int strength);
  private native void updateAudioOutputGainControlEnabled (long ptr, boolean isEnabled);
  private native void destroyInstance (long ptr);

  @Override
  public String getLibraryName () {
    return "tgcalls";
  }

  @Override
  public String getLibraryVersion () {
    return version;
  }

  @Override
  public void initializeAndConnect () {
    // Nothing to do?
  }

  @Override
  protected synchronized void handleAudioOutputGainControlEnabled (boolean isEnabled) {
    updateAudioOutputGainControlEnabled(nativePtr(), isEnabled);
  }

  @Override
  protected synchronized void handleEchoCancellationStrengthChange (int strength) {
    updateEchoCancellationStrength(nativePtr(), strength);
  }

  @Override
  protected synchronized void handleMicDisabled (boolean isDisabled) {
    updateMicrophoneDisabled(nativePtr(), isDisabled);
  }

  @Override
  protected synchronized void handleNetworkTypeChange (@CallNetworkType int type) {
    updateNetworkType(nativePtr(), type);
  }

  @Override
  public synchronized long getConnectionId () {
    return nativePtr != 0 ? preferredConnectionId(nativePtr) : 0;
  }

  @Nullable
  public synchronized String getLastError () {
    return lastError(nativePtr());
  }

  @Override
  public synchronized CharSequence collectDebugLog () {
    return debugLog(nativePtr());
  }

  @Override
  public synchronized void getNetworkStats (NetworkStats out) {
    fetchNetworkStats(nativePtr(), out);
  }

  @Override
  public synchronized void performDestroy () {
    if (nativePtr != 0) {
      Tgx101Video.onInstanceDestroyed(nativePtr); // TGx101: video calls
      destroyInstance(nativePtr);
      nativePtr = 0;
      tgx101CopyEngineLog();
    }
  }

  /**
   * TGx101 (user 2026-10-20 «звонил — соединение было, но друг друга не слышали»): tgcalls' own log lies in the app's
   * private folder. When the call is over, its telling lines (ICE, candidates, the relays, the transport, errors) go
   * into the diagnostics log in Downloads.
   */
  private void tgx101CopyEngineLog () {
    final String path = configuration.logFilePath;
    if (path == null) return;
    new Thread(() -> {
      try {
        Thread.sleep(1500); // the engine finishes writing on its own threads
        java.io.File file = new java.io.File(path);
        if (!file.exists()) {
          org.thunderdog.challegram.Tgx101Diag.mark("[tgcalls] no log file");
          return;
        }
        // TGx101 (user 2026-11-11 14:47 «меня слышно и видно, я — нет», every outgoing video call that day): the channels'
        // own lines too — video, the incoming and outgoing channels, the camera, codecs, streams — they were cut out
        java.util.regex.Pattern telling = java.util.regex.Pattern.compile("(?i)ice|candidate|reflector|relay|turn|stun|transport|connect|dtls|srtp|error|fail|audio|signal|network|state|ssrc|packet|rtp|rtcp|playout|recording|sending|receiving|handshake|ssl|negotiat|video|channel|content|incoming|outgoing|capture|camera|codec|stream|decod|encod|sink|mid:|exchange|coordinat|warning");
        int lines = 0, kept = 0;
        try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file))) {
          String line;
          java.util.regex.Pattern noise = java.util.regex.Pattern.compile("Add ACK|Got ACK|RESEND|Enqueue SEND|sending ping|Repeated RECV|Send:type|Got:type");
          while ((line = reader.readLine()) != null && kept < 5000) {
            lines++;
            if (telling.matcher(line).find() && !noise.matcher(line).find()) {
              // the channel negotiation whole (what each side offers: its audio and video, their ssrc), other lines cut
              int max = line.contains("NegotiateChannels") || line.contains("MediaState") ? 4000 : 300;
              org.thunderdog.challegram.Tgx101Diag.mark("[tgcalls] " + (line.length() > max ? line.substring(0, max) : line));
              kept++;
            }
          }
        }
        org.thunderdog.challegram.Tgx101Diag.mark("[tgcalls] log: " + lines + " lines, " + kept + " kept, " + file.length() + " bytes");
      } catch (Throwable t) {
        org.thunderdog.challegram.Tgx101Diag.mark("[tgcalls] log copy failed " + t);
      }
    }, "Tgx101CallLog").start();
  }

  // Called from tgvoip.cpp

  @Keep
  protected final void handleRemoteMediaStateChange (@AudioState int audioState, @VideoState int videoState) {
    org.thunderdog.challegram.Tgx101Diag.mark("[call] remote audio state " + audioState + " (0 muted, 1 active), video " + videoState);
    connectionStateListener.onRemoteMediaStateChanged(this, audioState, videoState);
    Tgx101Video.onRemoteVideoState(videoState); // TGx101: video calls
  }

  @Keep
  protected final void handleAudioLevelChange (float audioLevel) {
    // TGx101 (user 2026-10-20 «соединение было, но друг друга не слышали»): is anything heard — the loudest level every
    // 3 s. tgcalls measures the sound that comes in, so this is the other person's voice; the call screen's waves follow it
    Tgx101CallLevel.set(audioLevel);
    tgx101MaxLevel = Math.max(tgx101MaxLevel, audioLevel);
    long now = android.os.SystemClock.elapsedRealtime();
    if (now - tgx101LevelLoggedAt >= 3000) {
      org.thunderdog.challegram.Tgx101Diag.mark("[call] incoming voice level max " + String.format(java.util.Locale.US, "%.3f", tgx101MaxLevel));
      tgx101MaxLevel = 0f;
      tgx101LevelLoggedAt = now;
    }
  }

  // TGx101: the microphone's loudest moment since the last question, 0 … 1; a number only, no sound is kept
  private static native float nativeMicPeak ();
  private static boolean tgx101NoMicPeak;

  static float tgx101MicPeak () {
    if (tgx101NoMicPeak) return 0f;
    try {
      return nativeMicPeak();
    } catch (UnsatisfiedLinkError e) { // a call library without it
      tgx101NoMicPeak = true;
      return 0f;
    }
  }

  private float tgx101MaxLevel;
  private long tgx101LevelLoggedAt;
  @Keep
  protected final void handleStop (@NonNull NetworkStats totalStats, @Nullable String debugLog) {
    connectionStateListener.onStopped(this, totalStats, debugLog);
  }

  // Called from TDLib

  @Override
  public synchronized void handleIncomingSignalingData (byte[] buffer) {
    if (nativePtr != 0) {
      processIncomingSignalingData(nativePtr, buffer);
    }
  }
}
