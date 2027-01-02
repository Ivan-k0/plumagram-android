package org.thunderdog.challegram.ui.camera.legacy;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureFailure;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Range;
import android.util.Size;
import android.view.Surface;

import androidx.annotation.ChecksSdkIntAtLeast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.ui.camera.CameraFeatures;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * TGx101 (user 2027-01-02): the front and the rear camera at once, for a round video. Android 11+, and only phones that say
 * they can do it or are strong enough to try ({@link #isSupported}). Everything but the cameras' answers runs on the camera thread.
 */
@RequiresApi(Build.VERSION_CODES.R)
public final class Tgx101DualCamera {
  private static final String KEY_FAILS = "tgx101_dual_round_fails", KEY_BUILD = "tgx101_dual_round_build", KEY_TRYING = "tgx101_dual_round_trying";
  private static final int MAX_FAILS = 3; // then the phone only says it can: no longer offered until its system changes
  private static final long FRAMES_WAIT_MS = 4000; // a camera that has opened but shows nothing by then doesn't work
  private static final int MAX_SIDE = 720; // all that Android promises for two cameras at once

  // what the phone can

  private static volatile Boolean supported;

  /** the first call asks the system (a few ms) */
  @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.R)
  public static boolean isSupported (Context context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false;
    Boolean known = supported;
    if (known == null) {
      if (Settings.instance().pmc().getBoolean(KEY_TRYING, false)) {
        // the app or the whole phone went down while the two were being opened
        Tgx101Diag.mark("dual round: the last try ended with the app gone");
        setTrying(false);
        noteResult(false);
      }
      supported = known = ask(context.getApplicationContext());
      Tgx101Diag.mark("dual round: offered " + known + ", failures in a row " + Settings.instance().pmc().getInt(KEY_FAILS, 0) + (gaveUp() ? ", given up" : ""));
    }
    return known && !gaveUp();
  }

  private static boolean gaveUp () {
    return Settings.instance().pmc().getInt(KEY_FAILS, 0) >= MAX_FAILS && Build.FINGERPRINT.equals(Settings.instance().pmc().getString(KEY_BUILD, ""));
  }

  private static void setTrying (boolean trying) {
    if (trying) Settings.instance().pmc().putBoolean(KEY_TRYING, true); else Settings.instance().pmc().remove(KEY_TRYING);
  }

  static void noteResult (boolean works) {
    int fails = Settings.instance().pmc().getInt(KEY_FAILS, 0);
    if (!Build.FINGERPRINT.equals(Settings.instance().pmc().getString(KEY_BUILD, ""))) {
      fails = 0;
      if (!works) Settings.instance().pmc().putString(KEY_BUILD, Build.FINGERPRINT);
    }
    if (!works || fails != 0) Settings.instance().pmc().putInt(KEY_FAILS, works ? 0 : fails + 1);
  }

  private static boolean ask (Context context) {
    try {
      if (isSamsungExynos()) return false;
      CameraManager manager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
      String front = find(manager, true), rear = find(manager, false);
      if (front == null || rear == null) return false;
      for (Set<String> together : manager.getConcurrentCameraIds()) {
        if (together.contains(front) && together.contains(rear)) return true;
      }
      // some phones can but don't list the pair; if it doesn't open, the round goes on with one camera
      if (context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_CONCURRENT)) return true;
      // (user 2027-01-02, vivo X100 Ultra): and some say nothing at all, though nothing of the two gets in each other's way.
      // Tried where the cameras are of the full level; where it doesn't work, the button goes after a few failures
      final int rearLevel = level(manager, rear), frontLevel = level(manager, front);
      final boolean strong = isFull(rearLevel) && frontLevel != CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY;
      Tgx101Diag.mark("dual round: the phone doesn't say it can, levels " + rearLevel + ", " + frontLevel + (strong ? ": to be tried" : ": not offered"));
      return strong;
    } catch (Throwable t) {
      Log.w(Log.TAG_CAMERA, "dual: cannot ask about the cameras", t);
      return false;
    }
  }

  private static int level (CameraManager manager, String id) throws Throwable {
    final Integer level = manager.getCameraCharacteristics(id).get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL);
    return level != null ? level : CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY;
  }

  private static boolean isFull (int level) {
    return level == CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL || level == CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3;
  }

  // two cameras at once may bring the whole phone down there
  private static boolean isSamsungExynos () {
    if (!"samsung".equalsIgnoreCase(Build.MANUFACTURER)) return false;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return "Samsung".equalsIgnoreCase(Build.SOC_MANUFACTURER);
    String hardware = Build.HARDWARE == null ? "" : Build.HARDWARE.toLowerCase(Locale.US);
    return hardware.contains("exynos") || hardware.startsWith("s5e") || hardware.startsWith("universal");
  }

  private static @Nullable String find (CameraManager manager, boolean front) throws Throwable {
    final int facing = front ? CameraCharacteristics.LENS_FACING_FRONT : CameraCharacteristics.LENS_FACING_BACK;
    for (String id : manager.getCameraIdList()) {
      Integer its = manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING);
      if (its != null && its == facing) return id;
    }
    return null;
  }

  // the cameras

  public interface Listener {
    /** the first camera's picture is there */
    void onFirstFrame ();
    /** a camera went away after it had been opened */
    void onLost (Tgx101DualCamera camera);
  }

  private static Handler answers;

  private static synchronized Handler answers () {
    if (answers == null) {
      HandlerThread thread = new HandlerThread("Tgx101DualCamera");
      thread.start();
      answers = new Handler(thread.getLooper());
    }
    return answers;
  }

  private final class One {
    final boolean front;
    String id;
    CameraCharacteristics about;
    Size size;
    int sensorOrientation;
    final CountDownLatch opened = new CountDownLatch(1), configured = new CountDownLatch(1);
    volatile CameraDevice device;
    volatile CameraCaptureSession session;
    Surface surface;
    float zoom = 1f;
    boolean torch;
    volatile boolean seen;
    volatile int frames, lostFrames; // counted for the journal only
    volatile long firstFrameAt;

    One (boolean front) {
      this.front = front;
    }

    boolean find () throws Throwable {
      id = Tgx101DualCamera.find(manager, front);
      if (id == null) return false;
      about = manager.getCameraCharacteristics(id);
      Integer orientation = about.get(CameraCharacteristics.SENSOR_ORIENTATION);
      sensorOrientation = orientation != null ? orientation : 90;
      StreamConfigurationMap map = about.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
      Size[] sizes = map != null ? map.getOutputSizes(SurfaceTexture.class) : null;
      if (sizes == null) return false;
      // the sensor's own 4:3 shape shows the most of the scene in a circle, as with one camera
      for (Size s : sizes) {
        if (size == null || better(s, size)) size = s;
      }
      return size != null;
    }

    String name () {
      return (front ? "front" : "rear") + " camera " + id;
    }

    private int shortSide (Size s) {
      return Math.min(s.getWidth(), s.getHeight());
    }

    private boolean better (Size a, Size b) {
      final boolean fitsA = shortSide(a) <= MAX_SIDE, fitsB = shortSide(b) <= MAX_SIDE;
      if (fitsA != fitsB) return fitsA;
      if (!fitsA) return shortSide(a) < shortSide(b);
      final boolean sharpA = shortSide(a) >= 480, sharpB = shortSide(b) >= 480;
      if (sharpA != sharpB) return sharpA;
      final float offA = off(a), offB = off(b);
      if (Math.abs(offA - offB) > .02f) return offA < offB;
      return shortSide(a) > shortSide(b);
    }

    private float off (Size s) {
      return Math.abs(Math.max(s.getWidth(), s.getHeight()) / (float) shortSide(s) - 4f / 3f);
    }

    @SuppressLint("MissingPermission") // asked before a round is started
    void open () throws Throwable {
      step = "opening " + name();
      manager.openCamera(id, new CameraDevice.StateCallback() {
        @Override
        public void onOpened (@NonNull CameraDevice camera) {
          device = camera;
          opened.countDown();
          if (closed) camera.close();
        }

        @Override
        public void onDisconnected (@NonNull CameraDevice camera) {
          lost("disconnected, another app may have taken it");
        }

        @Override
        public void onError (@NonNull CameraDevice camera, int error) {
          lost("error " + error + (error == ERROR_MAX_CAMERAS_IN_USE ? " (too many cameras in use)" : error == ERROR_CAMERA_IN_USE ? " (in use)" : error == ERROR_CAMERA_DEVICE ? " (the camera itself)" : error == ERROR_CAMERA_SERVICE ? " (the camera service)" : error == ERROR_CAMERA_DISABLED ? " (disabled)" : ""));
        }

        private void lost (String why) {
          Tgx101Diag.mark("dual round: " + name() + " " + why + ", while " + step);
          broken = true;
          opened.countDown();
          configured.countDown();
          if (running && !closed) listener.onLost(Tgx101DualCamera.this);
        }
      }, answers());
    }

    void start (SurfaceTexture texture) throws Throwable {
      texture.setDefaultBufferSize(size.getWidth(), size.getHeight());
      surface = new Surface(texture);
      //noinspection deprecation
      device.createCaptureSession(Collections.singletonList(surface), new CameraCaptureSession.StateCallback() {
        @Override
        public void onConfigured (@NonNull CameraCaptureSession made) {
          session = made;
          configured.countDown();
        }

        @Override
        public void onConfigureFailed (@NonNull CameraCaptureSession made) {
          Tgx101Diag.mark("dual round: " + name() + " refused the session " + size);
          configured.countDown();
        }
      }, answers());
    }

    void repeat () throws Throwable {
      final CameraCaptureSession session = this.session;
      if (session == null || closed) return;
      CaptureRequest.Builder request = device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD);
      request.addTarget(surface);
      request.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO);
      Range<Integer> fps = fps();
      if (fps != null) request.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, fps);
      if (zoom > 1f) request.set(CaptureRequest.CONTROL_ZOOM_RATIO, zoom);
      if (torch) request.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH);
      session.setRepeatingRequest(request.build(), seen && !BuildConfig.TGX101_DIAG ? null : new CameraCaptureSession.CaptureCallback() {
        @Override
        public void onCaptureCompleted (@NonNull CameraCaptureSession session, @NonNull CaptureRequest request, @NonNull TotalCaptureResult result) {
          frames++;
          if (!seen) {
            firstFrameAt = SystemClock.uptimeMillis();
            seen = true;
            if (One.this == first) listener.onFirstFrame();
            if (first.seen && second.seen && !closed) {
              setTrying(false);
              noteResult(true);
            }
          }
        }

        @Override
        public void onCaptureFailed (@NonNull CameraCaptureSession session, @NonNull CaptureRequest request, @NonNull CaptureFailure failure) {
          lostFrames++;
        }

        @Override
        public void onCaptureBufferLost (@NonNull CameraCaptureSession session, @NonNull CaptureRequest request, @NonNull Surface target, long frameNumber) {
          lostFrames++;
        }
      }, answers());
    }

    // 30 frames, held as steady as the camera can, as with one camera
    private @Nullable Range<Integer> fps () {
      Range<Integer>[] ranges = about.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
      Range<Integer> best = null;
      if (ranges != null) {
        for (Range<Integer> range : ranges) {
          if (range.getUpper() == 30 && (best == null || range.getLower() > best.getLower())) best = range;
        }
      }
      return best;
    }

    float maxZoom () {
      Range<Float> range = about.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);
      return range != null ? Math.max(1f, range.getUpper()) : 1f;
    }

    boolean hasTorch () {
      return Boolean.TRUE.equals(about.get(CameraCharacteristics.FLASH_INFO_AVAILABLE));
    }

    void close () {
      try { if (session != null) session.close(); } catch (Throwable t) { Log.w(Log.TAG_CAMERA, "dual: cannot close session", t); }
      try { if (device != null) device.close(); } catch (Throwable t) { Log.w(Log.TAG_CAMERA, "dual: cannot close camera", t); }
      if (surface != null) surface.release();
      session = null;
      device = null;
      surface = null;
    }
  }

  private final CameraManager manager;
  private final Listener listener;
  private final One first, second; // first: the camera the round was with when the second one came
  private One main; // fills the circle now
  private volatile boolean broken, running, closed;
  private volatile String step = "nothing"; // for the journal: what was being done when it went wrong
  private final Context context;
  private long openedAt, startedAt;

  Tgx101DualCamera (Context context, boolean mainFront, Listener listener) {
    this.context = context;
    this.manager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
    this.listener = listener;
    this.first = this.main = new One(mainFront);
    this.second = new One(!mainFront);
  }

  /** both have to be open before either is set up, or the phone gives its all to the first one */
  boolean prepare () throws Throwable {
    try {
      step = "looking for the cameras";
      if (!first.find() || !second.find()) {
        Tgx101Diag.mark("dual round: no two cameras with a fitting picture, " + first.name() + " " + first.size + ", " + second.name() + " " + second.size);
        return false;
      }
      openedAt = SystemClock.uptimeMillis();
      setTrying(true);
      first.open();
      second.open();
      step = "waiting for both to open";
      final boolean opened = first.opened.await(3, TimeUnit.SECONDS) && second.opened.await(3, TimeUnit.SECONDS) && !broken && first.device != null && second.device != null;
      Tgx101Diag.mark("dual round: " + first.name() + (first.device != null ? " open" : " NOT open") + ", " + second.name() + (second.device != null ? " open" : " NOT open") + " in " + (SystemClock.uptimeMillis() - openedAt) + " ms, " + heat());
      return opened;
    } catch (Throwable t) {
      Tgx101Diag.mark("dual round: " + step + " failed: " + t);
      throw t;
    }
  }

  /** 0: cool, 3: the phone slows down, 4 and more: it turns things off */
  private String heat () {
    if (!BuildConfig.TGX101_DIAG) return "";
    final PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
    return "heat " + (power != null ? power.getCurrentThermalStatus() : -1);
  }

  // opened and set up, but no picture comes: the round must not stay black
  private final Runnable framesCheck = this::checkFrames;

  private void checkFrames () {
    if (closed || !running || (first.seen && second.seen)) return;
    Tgx101Diag.mark("dual round: no picture in " + FRAMES_WAIT_MS + " ms from " + (first.seen ? "" : first.name()) + (first.seen || second.seen ? "" : " and ") + (second.seen ? "" : second.name()));
    listener.onLost(this);
  }

  boolean start (SurfaceTexture firstTexture, SurfaceTexture secondTexture) throws Throwable {
    if (broken) return false;
    try {
      step = "setting up " + first.name();
      first.start(firstTexture);
      step = "setting up " + second.name();
      second.start(secondTexture);
      step = "waiting for both to be set up";
      if (!first.configured.await(3, TimeUnit.SECONDS) || !second.configured.await(3, TimeUnit.SECONDS) || broken || first.session == null || second.session == null) {
        Tgx101Diag.mark("dual round: not set up, " + first.name() + " " + (first.session != null) + ", " + second.name() + " " + (second.session != null));
        return false;
      }
      step = "asking " + first.name() + " for frames";
      first.repeat();
      step = "asking " + second.name() + " for frames";
      second.repeat();
    } catch (Throwable t) {
      Tgx101Diag.mark("dual round: " + step + " failed: " + t);
      throw t;
    }
    step = "shooting";
    startedAt = SystemClock.uptimeMillis();
    running = true;
    answers().postDelayed(framesCheck, FRAMES_WAIT_MS);
    Tgx101Diag.mark("dual round: started, " + (first.front ? "front " : "rear ") + first.size + ", " + (second.front ? "front " : "rear ") + second.size + ", frames asked " + first.fps() + ", " + second.fps() + ", " + (startedAt - openedAt) + " ms from the start");
    return !broken;
  }

  void close () {
    if (BuildConfig.TGX101_DIAG && startedAt != 0 && !closed) {
      Tgx101Diag.mark("dual round: closed after " + (SystemClock.uptimeMillis() - startedAt) + " ms, " + pace(first) + "; " + pace(second) + ", " + heat());
    }
    closed = true;
    running = false;
    answers().removeCallbacks(framesCheck);
    first.close();
    second.close();
    setTrying(false);
  }

  private String pace (One one) {
    if (!one.seen) return one.name() + " gave no picture";
    final long time = Math.max(1, SystemClock.uptimeMillis() - one.firstFrameAt);
    return one.name() + " " + Math.round(one.frames * 10000f / time) / 10f + " frames a second, first after " + (one.firstFrameAt - startedAt) + " ms, lost " + one.lostFrames;
  }

  void setMainFront (boolean front) throws Throwable {
    final One next = first.front == front ? first : second;
    if (main == next) return;
    final One old = main;
    main = next;
    if (old.zoom != 1f || old.torch) {
      old.zoom = 1f;
      old.torch = false;
      old.repeat();
    }
  }

  void setZoom (float ratio) throws Throwable {
    ratio = Math.max(1f, Math.min(main.maxZoom(), ratio));
    if (main.zoom == ratio) return;
    main.zoom = ratio;
    main.repeat();
  }

  void setTorch (boolean on) throws Throwable {
    if (main.torch == on || (on && !main.hasTorch())) return;
    main.torch = on;
    main.repeat();
  }

  /** ×100, as Camera1 tells them */
  int[] zoomRatios () {
    final int steps = Math.round((Math.min(10f, main.maxZoom()) - 1f) * 10f);
    int[] out = new int[steps + 1];
    for (int i = 0; i <= steps; i++) out[i] = 100 + i * 10;
    return out;
  }

  CameraFeatures features () {
    CameraFeatures out = new CameraFeatures(true);
    if (main.front) out.add(CameraFeatures.FEATURE_FACING_FRONT);
    out.add(CameraFeatures.FEATURE_FLASH_OFF);
    if (main.hasTorch()) out.add(CameraFeatures.FEATURE_FLASH_TORCH);
    final int steps = zoomRatios().length - 1;
    if (steps > 0) {
      out.add(CameraFeatures.FEATURE_ZOOM);
      out.setMaxZoom(steps);
    }
    return out;
  }

  int width () {
    return first.size.getWidth();
  }

  int height () {
    return first.size.getHeight();
  }

  /** the sensor against the screen, as {@link CameraApi#calculateDisplayOrientation} */
  int orientation (int display) {
    return first.front ? (360 - (first.sensorOrientation + display) % 360) % 360 : (first.sensorOrientation - display + 360) % 360;
  }

  /** of the picture as it comes, upright for the phone held upright */
  public Size uprightSize (boolean ofFirst) {
    final One one = ofFirst ? first : second;
    return one.sensorOrientation % 180 == 90 ? new Size(one.size.getHeight(), one.size.getWidth()) : one.size;
  }
}
