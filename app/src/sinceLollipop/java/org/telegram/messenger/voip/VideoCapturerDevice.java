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
package org.telegram.messenger.voip;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;

import androidx.annotation.Keep;

import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.voip.Tgx101Video;
import org.webrtc.Camera1Enumerator;
import org.webrtc.Camera2Enumerator;
import org.webrtc.CameraEnumerator;
import org.webrtc.CameraVideoCapturer;
import org.webrtc.CapturerObserver;
import org.webrtc.SurfaceTextureHelper;

/**
 * TGx101: camera for video calls. tgcalls' Android platform code (platform/android/AndroidContext.cpp,
 * VideoCapturerDevice.cpp) looks this class up by this exact name and calls init, onStateChanged,
 * onAspectRatioRequested and onDestroy. Frames go to tgcalls through the native capturer observer.
 */
@Keep
public class VideoCapturerDevice {
  private static final int FPS = 30;
  private static final int STATE_ACTIVE = 2; // tgcalls::VideoState::Active

  private static HandlerThread thread;
  private final Handler handler;

  private static VideoCapturerDevice current;

  // TGx101 (group call video, step 3 — screen sharing): the next capturer tgcalls makes is the screen, fed by this
  // MediaProjection permission (the Intent from the system's «Start recording?» dialog). Set just before the native
  // capture is created; the constructor takes it
  private static volatile android.content.Intent nextScreenData;
  private final @androidx.annotation.Nullable android.content.Intent screenData;

  public static void prepareScreen (@androidx.annotation.Nullable android.content.Intent data) {
    nextScreenData = data;
  }

  private static int[] screenSize () {
    android.util.DisplayMetrics m = org.thunderdog.challegram.unsorted.AppContext.get().getResources().getDisplayMetrics();
    float scale = Math.min(1f, 1280f / Math.max(m.widthPixels, m.heightPixels));
    return new int[] {Math.round(m.widthPixels * scale) & ~1, Math.round(m.heightPixels * scale) & ~1};
  }

  /** Applies the SD/HD choice to the running camera without restarting it. */
  public static void applyQuality () {
    VideoCapturerDevice capturer = current;
    if (capturer != null) {
      capturer.handler.post(() -> {
        if (capturer.capturer != null && capturer.capturing) {
          int[] size = captureSize();
          android.util.Log.i("TGx101Video", "camera format " + size[0] + "x" + size[1]);
          if (capturer.screenData == null) capturer.capturer.changeCaptureFormat(size[0], size[1], FPS);
        }
      });
    }
  }

  private static int[] captureSize () {
    boolean hd = org.thunderdog.challegram.unsorted.Settings.instance().getCallVideoQuality() == org.thunderdog.challegram.unsorted.Settings.CALL_VIDEO_HD;
    return hd ? new int[] {1280, 720} : new int[] {960, 540};
  }

  private org.webrtc.VideoCapturer capturer;
  private SurfaceTextureHelper textureHelper;
  private long nativePtr;
  private boolean capturing;
  private boolean destroyed;
  private int generation;

  /** TGX 1838's tgcalls makes it with a screencast flag; ours takes the screen from {@link #prepareScreen} as before */
  @Keep
  public VideoCapturerDevice (boolean screencast) {
    this();
  }

  public VideoCapturerDevice () {
    screenData = nextScreenData;
    nextScreenData = null;
    synchronized (VideoCapturerDevice.class) {
      if (thread == null) {
        thread = new HandlerThread("TGx101Camera");
        thread.start();
      }
    }
    handler = new Handler(thread.getLooper());
  }

  /** TGX 1838's tgcalls passes the device id ("front", "back", "screen", "" — the default, front) */
  @Keep
  public void init (long ptr, String deviceId) {
    init(ptr, deviceId == null || deviceId.isEmpty() || "default".equals(deviceId) || "front".equals(deviceId));
  }

  /** Called again with a new pointer when the camera is switched. */
  public void init (long ptr, boolean useFrontCamera) {
    // TGx101 (Huawei KOB2 crash 2026-10-03, SIGSEGV in libtgcallsjni on this thread): the native capturer behind ptr
    // may be gone by the time the posted block runs — take its observer now, while the caller keeps it alive,
    // and drop the start if onDestroy came in between
    final CapturerObserver observer = nativeGetJavaVideoCapturerObserver(ptr);
    final int generation;
    synchronized (this) {
      generation = ++this.generation;
    }
    handler.post(() -> {
      synchronized (this) {
        if (destroyed || generation != this.generation) {
          android.util.Log.i("TGx101Video", "camera init skipped ptr=" + ptr + " (destroyed " + destroyed + ")");
          return;
        }
      }
      android.util.Log.i("TGx101Video", "camera init ptr=" + ptr + " front=" + useFrontCamera + " (previous " + nativePtr + ")");
      release();
      nativePtr = ptr;
      Context context = org.thunderdog.challegram.unsorted.AppContext.get();
      if (screenData != null) {
        capturer = new org.webrtc.ScreenCapturerAndroid(screenData, new android.media.projection.MediaProjection.Callback() {
          @Override
          public void onStop () {
            android.util.Log.i("TGx101Video", "screen capture stopped by the system");
            UI.post(() -> {
              org.thunderdog.challegram.voip.Tgx101GroupCall call = org.thunderdog.challegram.voip.Tgx101GroupCall.current();
              if (call != null) call.setScreenSharing(false, null);
            });
          }
        });
        textureHelper = SurfaceTextureHelper.create("TGx101ScreenTexture", Tgx101Video.eglContext());
        capturer.initialize(textureHelper, context, observer);
        return;
      }
      current = this;
      CameraEnumerator enumerator = Camera2Enumerator.isSupported(context) ? new Camera2Enumerator(context) : new Camera1Enumerator(true);
      String device = null;
      for (String name : enumerator.getDeviceNames()) {
        if (enumerator.isFrontFacing(name) == useFrontCamera) {
          device = name;
          break;
        }
      }
      if (device == null && enumerator.getDeviceNames().length > 0) {
        device = enumerator.getDeviceNames()[0];
      }
      if (device == null) {
        return;
      }
      capturer = enumerator.createCapturer(device, new CameraVideoCapturer.CameraEventsHandler() {
        @Override public void onCameraError (String error) { android.util.Log.w("TGx101Video", "camera error: " + error); }
        @Override public void onCameraDisconnected () { android.util.Log.w("TGx101Video", "camera disconnected"); }
        @Override public void onCameraFreezed (String error) { android.util.Log.w("TGx101Video", "camera frozen: " + error); }
        @Override public void onCameraOpening (String name) { android.util.Log.i("TGx101Video", "camera opening " + name); }
        @Override public void onFirstFrameAvailable () {
          android.util.Log.i("TGx101Video", "camera first frame");
          if (tgx101TorchWanted) tgx101ApplyTorch(VideoCapturerDevice.this, true); // a new session (camera turned, SD/HD) starts dark
        }
        @Override public void onCameraClosed () { android.util.Log.i("TGx101Video", "camera closed"); }
      });
      textureHelper = SurfaceTextureHelper.create("TGx101CameraTexture", Tgx101Video.eglContext());
      capturer.initialize(textureHelper, context, observer);
    });
  }

  @Keep
  public void onStateChanged (long ptr, int state) {
    handler.post(() -> {
      android.util.Log.i("TGx101Video", "camera state " + state + " ptr=" + ptr + " current=" + nativePtr + " capturing=" + capturing);
      if (ptr != nativePtr || capturer == null) return;
      if (state == STATE_ACTIVE && !capturing) {
        int[] size = screenData != null ? screenSize() : captureSize(); // SD / HD button on the call screen
        capturer.startCapture(size[0], size[1], FPS);
        capturing = true;
      } else if (state != STATE_ACTIVE && capturing) {
        stopCapture();
      }
    });
  }

  @Keep
  public void onAspectRatioRequested (float aspectRatio) { }

  @Keep
  public void onDestroy () {
    synchronized (this) {
      destroyed = true;
      generation++;
    }
    handler.post(() -> {
      release();
      if (current == this) current = null;
    });
  }

  private void stopCapture () {
    try {
      capturer.stopCapture();
    } catch (InterruptedException ignored) { }
    capturing = false;
  }

  private void release () {
    if (capturer != null) android.util.Log.i("TGx101Video", "camera release ptr=" + nativePtr);
    if (capturer != null) {
      if (capturing) {
        stopCapture();
      }
      capturer.dispose();
      capturer = null;
    }
    if (textureHelper != null) {
      textureHelper.dispose();
      textureHelper = null;
    }
    nativePtr = 0;
  }

  private static native CapturerObserver nativeGetJavaVideoCapturerObserver (long ptr);

  // TGx101 (user 2026-11-15 «нельзя включить фонарик когда разговариваешь по видеосвязи»): while the call films with the
  // back camera the system lends its flash to no one else — the call's own camera lights it, in its capture request

  private static volatile boolean tgx101TorchWanted;

  /** @return 1 — the call's camera lit (or put out) its flash, 0 — no call camera with a flash right now, -1 — it failed */
  @Keep
  public static int tgx101Torch (boolean on) {
    if (!on) tgx101TorchWanted = false;
    VideoCapturerDevice c = current;
    if (c == null || c.screenData != null || !c.capturing || !(c.capturer instanceof org.webrtc.Camera2Capturer)) return 0;
    try {
      Object session = tgx101Field(c.capturer, "currentSession");
      if (session == null) return 0;
      android.hardware.camera2.CameraCharacteristics ch = (android.hardware.camera2.CameraCharacteristics) tgx101Field(session, "cameraCharacteristics");
      if (ch == null || !Boolean.TRUE.equals(ch.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE))) return 0;
      tgx101TorchWanted = on;
      return tgx101ApplyTorch(c, on) ? 1 : -1;
    } catch (Throwable t) {
      android.util.Log.w("TGx101Video", "torch: " + t);
      return -1;
    }
  }

  private static boolean tgx101ApplyTorch (VideoCapturerDevice c, boolean on) {
    try {
      Object session = tgx101Field(c.capturer, "currentSession");
      if (session == null) return false;
      android.hardware.camera2.CameraCharacteristics ch = (android.hardware.camera2.CameraCharacteristics) tgx101Field(session, "cameraCharacteristics");
      if (ch == null || !Boolean.TRUE.equals(ch.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE))) return false;
      Handler cameraHandler = (Handler) tgx101Field(session, "cameraThreadHandler");
      Runnable apply = () -> {
        try {
          android.hardware.camera2.CameraDevice device = (android.hardware.camera2.CameraDevice) tgx101Field(session, "cameraDevice");
          android.hardware.camera2.CameraCaptureSession capture = (android.hardware.camera2.CameraCaptureSession) tgx101Field(session, "captureSession");
          android.view.Surface surface = (android.view.Surface) tgx101Field(session, "surface");
          org.webrtc.CameraEnumerationAndroid.CaptureFormat format = (org.webrtc.CameraEnumerationAndroid.CaptureFormat) tgx101Field(session, "captureFormat");
          int factor = (Integer) tgx101Field(session, "fpsUnitFactor");
          if (device == null || capture == null || surface == null || format == null || factor == 0) return;
          android.hardware.camera2.CaptureRequest.Builder b = device.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_RECORD);
          b.set(android.hardware.camera2.CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, new android.util.Range<>(format.framerate.min / factor, format.framerate.max / factor));
          b.set(android.hardware.camera2.CaptureRequest.CONTROL_AE_MODE, android.hardware.camera2.CaptureRequest.CONTROL_AE_MODE_ON);
          b.set(android.hardware.camera2.CaptureRequest.CONTROL_AE_LOCK, false);
          int[] af = ch.get(android.hardware.camera2.CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
          if (af != null) for (int mode : af) {
            if (mode == android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO) {
              b.set(android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE, mode);
              break;
            }
          }
          b.set(android.hardware.camera2.CaptureRequest.FLASH_MODE, on ? android.hardware.camera2.CaptureRequest.FLASH_MODE_TORCH : android.hardware.camera2.CaptureRequest.FLASH_MODE_OFF);
          b.addTarget(surface);
          capture.setRepeatingRequest(b.build(), null, cameraHandler);
          android.util.Log.i("TGx101Video", "torch " + (on ? "on" : "off") + " through the call's camera");
        } catch (Throwable t) {
          android.util.Log.w("TGx101Video", "torch request failed: " + t);
          org.thunderdog.challegram.Tgx101Diag.mark("torch: the call's camera refused — " + t.getClass().getSimpleName());
        }
      };
      if (cameraHandler != null) cameraHandler.post(apply); else apply.run();
      return true;
    } catch (Throwable t) {
      android.util.Log.w("TGx101Video", "torch: " + t);
      return false;
    }
  }

  private static Object tgx101Field (Object target, String name) throws Exception {
    for (Class<?> k = target.getClass(); k != null; k = k.getSuperclass()) {
      try {
        java.lang.reflect.Field f = k.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
      } catch (NoSuchFieldException ignored) { }
    }
    return null;
  }
}
