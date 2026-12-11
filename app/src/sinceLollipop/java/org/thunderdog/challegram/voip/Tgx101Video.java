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
package org.thunderdog.challegram.voip;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.tool.UI;
import org.webrtc.EglBase;
import org.webrtc.VideoFrame;
import org.webrtc.VideoSink;

import me.vkryl.core.reference.ReferenceList;
import org.thunderdog.challegram.voip.annotation.VideoState;

/**
 * TGx101: video in one-to-one calls. The camera runs only while it is on during a call.
 * Native part: jni/tgvoip/tgx101_video.cpp.
 */
public final class Tgx101Video {
  private Tgx101Video () { }

  public interface Listener {
    default void onLocalVideoChanged (boolean enabled) { }
    default void onRemoteVideoChanged (boolean active) { }
  }

  /** Forwards frames to whatever renderer the call screen currently shows. */
  public static boolean ownsRemote (@Nullable VideoSink view) {
    return remoteSink.target == view || remoteSink.target == null;
  }

  public static final class ProxySink implements VideoSink {
    private volatile @Nullable VideoSink target;
    private @Nullable VideoSink under; // TGx101: the view a floating window took the frames from, given back when it goes
    volatile long lastFrameTime; // elapsedRealtime of the last frame, 0 — none yet
    volatile int frameWidth, frameHeight;

    public synchronized void setTarget (@Nullable VideoSink target) {
      this.target = target;
      this.under = null;
    }

    /** TGx101 (review): an old call screen going away clears the target only if it is still its own view */
    public synchronized void clearTarget (@Nullable VideoSink owner) {
      if (this.target == owner) this.target = null;
      if (this.under == owner) this.under = null;
    }

    /** TGx101 (user 2026-12-08): the floating window takes the frames for a while; the screen under it gets them back on {@link #popTarget} */
    public synchronized void pushTarget (VideoSink sink) {
      if (this.target == sink) return;
      this.under = this.target;
      this.target = sink;
    }

    public synchronized void popTarget (VideoSink sink) {
      if (this.target == sink) {
        this.target = this.under;
      }
      this.under = null;
    }

    public int frameWidth () { return frameWidth; }
    public int frameHeight () { return frameHeight; }

    @Override
    public void onFrame (VideoFrame frame) {
      boolean first = lastFrameTime == 0;
      lastFrameTime = android.os.SystemClock.elapsedRealtime();
      frameWidth = frame.getRotatedWidth();
      frameHeight = frame.getRotatedHeight();
      if (first && this == remoteSink) {
        UI.post(Tgx101Video::checkRemoteFrames);
      }
      VideoSink sink = target;
      if (sink != null) {
        sink.onFrame(frame);
      }
    }
  }

  private static EglBase eglBase;
  public static final ProxySink localSink = new ProxySink();
  public static final ProxySink remoteSink = new ProxySink();
  private static final ReferenceList<Listener> listeners = new ReferenceList<>(true);

  private static long instancePtr;
  private static long capturePtr;
  // user 2026-12-08 11:37 (Xiaomi answered a video call from vivo): the camera handed to the call right at its creation, before
  // the two sides had agreed on anything, was never sent — the button lit, the preview ran, the other side got no video until
  // the camera was turned off and on. Now the camera runs (and is seen locally) at once, and is handed to the call once it connects,
  // the way the working «off → on» does it
  private static boolean callConnected, captureAttached;
  // user 2026-12-08 12:33 (both logs): handed over by both sides at the same moment after connecting, the two «add video» offers
  // crossed and the answering side's was lost again. The caller hands its camera over at once (as it always did, and it always
  // reached the other side); the answering side waits ANSWER_ATTACH_DELAY after connecting, when the caller's video is settled
  private static boolean callOutgoing;
  private static final long ANSWER_ATTACH_DELAY = 1500;
  private static boolean frontCamera = true;
  private static boolean remoteActive;
  private static long requestedVideoUserId, requestedVideoTime;

  public static synchronized EglBase.Context eglContext () {
    if (eglBase == null) {
      eglBase = EglBase.create();
    }
    return eglBase.getEglBaseContext();
  }

  public static void addListener (Listener listener) {
    listeners.add(listener);
  }

  public static void removeListener (Listener listener) {
    listeners.remove(listener);
  }

  // Outgoing video calls

  /** The next call to this user is a video call. */
  public static void requestVideoCall (long userId) {
    requestedVideoUserId = userId;
    requestedVideoTime = android.os.SystemClock.elapsedRealtime();
  }

  public static boolean takeVideoRequest (long userId) {
    // A request older than 30 s is stale (the call didn't happen), so a later audio call stays audio
    boolean isVideo = requestedVideoUserId == userId && android.os.SystemClock.elapsedRealtime() - requestedVideoTime < 30_000;
    requestedVideoUserId = 0;
    return isVideo;
  }

  // Call lifecycle (TgCallsController)

  static void onInstanceCreated (long ptr, TdApi.Call call) {
    instancePtr = ptr;
    callConnected = false;
    captureAttached = false;
    callOutgoing = call.isOutgoing;
    remoteActive = false;
    remoteStateActive = false;
    remoteSink.lastFrameTime = 0;
    UI.post(Tgx101Video::checkRemoteFrames);
    nativeSetRemoteSink(ptr, remoteSink);
    if (call.isVideo && hasCameraPermission()) {
      UI.post(() -> setCameraEnabled(true));
    } else if (call.isVideo) {
      org.thunderdog.challegram.Tgx101Diag.mark("video: a video call without the camera permission");
    }
  }

  /** The call's connection is up (CallState.ESTABLISHED): a camera already running is handed to it now. */
  public static void onConnectionEstablished () {
    UI.post(() -> {
      if (instancePtr == 0 || callConnected) return;
      callConnected = true;
      if (capturePtr != 0 && !captureAttached) {
        long instance = instancePtr;
        UI.post(() -> {
          if (instancePtr == instance && capturePtr != 0 && !captureAttached) {
            attachCapture("the call connected");
          }
        }, ANSWER_ATTACH_DELAY);
      }
    });
  }

  private static void attachCapture (String reason) {
    captureAttached = true;
    nativeAttachCapture(instancePtr, capturePtr);
    org.thunderdog.challegram.Tgx101Diag.mark("video: my camera given to the call (" + reason + ")");
  }

  static void onInstanceDestroyed (long ptr) {
    if (instancePtr != ptr) return;
    stopCamera();
    nativeSetRemoteSink(ptr, null);
    instancePtr = 0;
    UI.post(() -> {
      setRemoteActive(false);
      for (Listener listener : listeners) listener.onLocalVideoChanged(false);
    });
  }

  static void onRemoteVideoState (int videoState) {
    org.thunderdog.challegram.Tgx101Diag.mark("video: remote media state " + videoState);
    UI.post(() -> {
      remoteStateActive = videoState == VideoState.ACTIVE;
      updateRemoteActive();
    });
  }

  // user 2026-10-07 11:47 (Xiaomi, TGX 1816 tgcalls): «видео собеседника не было, он меня видел» — the remote media state
  // can stay silent, so frames coming in also count as «the other side's camera is on»; none for 2 s — it is off
  private static boolean remoteStateActive;
  private static final long REMOTE_FRAME_TIMEOUT = 2000;

  private static void checkRemoteFrames () {
    if (instancePtr == 0) return;
    updateRemoteActive();
    UI.post(Tgx101Video::checkRemoteFrames, 500);
  }

  private static boolean remoteFramesRecent () {
    long last = remoteSink.lastFrameTime;
    return last != 0 && android.os.SystemClock.elapsedRealtime() - last < REMOTE_FRAME_TIMEOUT;
  }

  private static void updateRemoteActive () {
    boolean frames = remoteFramesRecent();
    boolean active = instancePtr != 0 && (remoteStateActive || frames);
    if (active != remoteActive) {
      org.thunderdog.challegram.Tgx101Diag.mark("video: remote " + (active ? "shown" : "hidden") + " (state " + remoteStateActive + ", frames " + frames + (frames ? " " + remoteSink.frameWidth + "x" + remoteSink.frameHeight : "") + ")");
    }
    setRemoteActive(active);
  }

  private static void setRemoteActive (boolean active) {
    if (remoteActive != active) {
      remoteActive = active;
      for (Listener listener : listeners) listener.onRemoteVideoChanged(active);
    }
  }

  // Camera

  public static boolean isCallActive () {
    return instancePtr != 0;
  }

  public static boolean isCameraEnabled () {
    return capturePtr != 0;
  }

  public static boolean isRemoteVideoActive () {
    return remoteActive;
  }

  public static boolean hasCameraPermission () {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || ContextCompat.checkSelfPermission(org.thunderdog.challegram.unsorted.AppContext.get(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
  }

  public static void setCameraEnabled (boolean enabled) {
    if (instancePtr == 0 || enabled == isCameraEnabled()) return;
    if (enabled) {
      long ptr = nativeCreateCapture(frontCamera);
      if (ptr == 0) return;
      capturePtr = ptr;
      nativeSetCaptureOutput(ptr, localSink);
      nativeSetCaptureActive(ptr, true);
      if (callConnected || callOutgoing) {
        attachCapture(callConnected ? "turned on" : "the caller's camera, at once");
      } else {
        org.thunderdog.challegram.Tgx101Diag.mark("video: my camera on, waiting for the call to connect");
      }
      // the call service takes the camera type now, so the camera keeps running when the app is minimized
      org.thunderdog.challegram.service.TGCallService service = org.thunderdog.challegram.service.TGCallService.currentInstance();
      if (service != null) service.tgx101ReclaimMicrophone();
    } else {
      org.thunderdog.challegram.Tgx101Diag.mark("video: my camera off");
      stopCamera();
    }
    for (Listener listener : listeners) listener.onLocalVideoChanged(enabled);
  }

  public static void switchCamera () {
    if (capturePtr != 0) {
      frontCamera = !frontCamera;
      nativeSwitchCamera(capturePtr, frontCamera);
    }
  }

  public static boolean isFrontCamera () {
    return frontCamera;
  }

  private static void stopCamera () {
    long ptr = capturePtr;
    if (ptr == 0) return;
    capturePtr = 0;
    if (instancePtr != 0 && captureAttached) {
      nativeAttachCapture(instancePtr, 0);
    }
    captureAttached = false;
    nativeDestroyCapture(ptr);
  }

  // TGx101: the camera of a group call (Tgx101GroupVideo) — the same capture, its own preview

  static long groupCaptureCreate (boolean front, @Nullable VideoSink preview) {
    long ptr = nativeCreateCapture(front);
    if (ptr == 0) return 0;
    nativeSetCaptureOutput(ptr, preview);
    nativeSetCaptureActive(ptr, true);
    return ptr;
  }

  /** the screen for a group call's screen sharing (the MediaProjection permission data), 0 — failed */
  static long groupScreenCaptureCreate (android.content.Intent projectionData) {
    org.telegram.messenger.voip.VideoCapturerDevice.prepareScreen(projectionData);
    long ptr;
    try {
      ptr = nativeCreateScreenCapture();
    } finally {
      org.telegram.messenger.voip.VideoCapturerDevice.prepareScreen(null);
    }
    if (ptr == 0) return 0;
    nativeSetCaptureActive(ptr, true);
    return ptr;
  }

  static void groupCaptureSwitch (long ptr, boolean front) {
    if (ptr != 0) nativeSwitchCamera(ptr, front);
  }

  static void groupCaptureDestroy (long ptr) {
    if (ptr != 0) nativeDestroyCapture(ptr);
  }

  // Native

  private static native long nativeCreateCapture (boolean front);
  private static native long nativeCreateScreenCapture ();
  private static native void nativeSetCaptureOutput (long ptr, @Nullable VideoSink sink);
  private static native void nativeSetCaptureActive (long ptr, boolean active);
  private static native void nativeSwitchCamera (long ptr, boolean front);
  private static native void nativeDestroyCapture (long ptr);
  private static native void nativeAttachCapture (long instancePtr, long capturePtr);
  private static native void nativeSetRemoteSink (long instancePtr, @Nullable VideoSink sink);
}
