package org.thunderdog.challegram.ui;

import android.app.PendingIntent;
import android.app.PictureInPictureParams;
import android.app.RemoteAction;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.SystemClock;
import android.util.Rational;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.lifecycle.Lifecycle;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.MainActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.unsorted.Settings;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * TGx101 (user 2026-12-06, a review: «если видео продолжит играть в маленьком окне поверх других приложений после
 * сворачивания…»): a playing video goes on in Android's own small window over other apps when the app is left
 * (Home, the home swipe). Android 8+ only; older phones keep the in-app window and the usual pause.
 * The viewer is the host: it says whether a video plays, its size, and hides its controls while in the window.
 */
public final class Tgx101SystemPip {
  public interface Host {
    /** a video plays in the viewer that is on screen (full or the in-app mini window) */
    boolean tgx101SysPipWanted ();
    /** width, height of the video, or null */
    @Nullable int[] tgx101SysPipSize ();
    boolean tgx101SysPipPlaying ();
    void tgx101SysPipPlayPause ();
    boolean tgx101SysPipMuted ();
    void tgx101SysPipToggleMute ();
    /** the system window opened (true) or the app came back from it (false) */
    void tgx101SysPipChanged (boolean inPip);
    /** the window was closed with its ✕ or swiped away: the video pauses */
    void tgx101SysPipClosed ();
    /** the window never opened (turned off for the app in the system settings): the usual pause for the background */
    void tgx101SysPipFailed ();
    /** (user 2026-12-10 «нет кнопки наушничков, чтобы скрыть и слушать в фоне»): the window goes, the sound plays on */
    void tgx101SysPipSoundOnly ();
    /** the window was put away by the headphones: its closing doesn't pause */
    boolean tgx101SysPipKeepsSound ();
  }

  private static final String ACTION_PLAY_PAUSE = "com.tgx101.app.PIP_PLAY_PAUSE";
  private static final String ACTION_MUTE = "com.tgx101.app.PIP_MUTE";
  private static final String ACTION_SOUND_ONLY = "com.tgx101.app.PIP_SOUND_ONLY";

  private static WeakReference<Host> host;
  private static boolean entering, active, leftNotResumed;
  private static long ownLaunchAt;
  private static @Nullable BroadcastReceiver receiver;
  private static WeakReference<BaseActivity> uiActivity = new WeakReference<>(null);

  private Tgx101SystemPip () { }

  private static boolean autoArmed;

  public static void setHost (BaseActivity activity, Host h) {
    Host cur = host != null ? host.get() : null;
    if (cur != h) host = new WeakReference<>(h);
    update(activity);
  }

  public static void clearHost (BaseActivity activity, Host h) {
    if (host != null && host.get() == h) {
      host = null;
      update(activity);
    }
  }

  private static @Nullable Host host () {
    return host != null ? host.get() : null;
  }

  /** the viewer keeps the video playing through this pause: the app goes (or went) into the small window */
  public static boolean isOn (@Nullable BaseActivity activity) {
    // (Xiaomi check 2026-12-06 22:24: on Android 12 the window opened by itself with no leave hint before the pause, and the
    // viewer paused the video on the way — it opened over a stopped frame): an armed auto-enter counts as entering; if the
    // window doesn't come after all, onStop pauses the video as usual
    if (entering || active || autoArmed) return true;
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity != null && activity.isInPictureInPictureMode();
  }

  public static boolean isActive () {
    return active;
  }

  private static boolean supported (BaseActivity activity) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !(activity instanceof MainActivity)) return false;
    try {
      return activity.getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE);
    } catch (Throwable t) {
      return false;
    }
  }

  private static boolean wanted (BaseActivity activity) {
    Host h = host();
    if (h == null || !supported(activity) || !Settings.instance().tgx101VideoPip()) return false;
    if (Tgx101CallBubble.hasCall()) return false; // a call has its own floating button
    return h.tgx101SysPipWanted();
  }

  /** Android 12+: the window opens by itself on the way home (smoother) — kept in step with the playing video */
  public static void update (@Nullable BaseActivity activity) {
    if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !supported(activity)) return;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S || active) {
      boolean auto = !active && wanted(activity) && SystemClock.uptimeMillis() - ownLaunchAt > 1500;
      autoArmed = auto && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
      PictureInPictureParams params = buildParams(activity, auto);
      if (params != null) {
        try {
          activity.setPictureInPictureParams(params);
        } catch (Throwable t) {
          Tgx101Diag.mark("pip: params failed " + t);
        }
      }
    }
  }

  /** a share sheet, a link, the camera from our own screens is not «leaving»: no window for it */
  public static void onOwnLaunch (BaseActivity activity) {
    ownLaunchAt = SystemClock.uptimeMillis();
    autoArmed = false;
    // the window is allowed again once the own launch is over (it was only re-checked when the video started or stopped)
    activity.getWindow().getDecorView().postDelayed(() -> update(activity), 1600);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supported(activity) && !active) {
      PictureInPictureParams params = buildParams(activity, false);
      if (params != null) {
        try {
          activity.setPictureInPictureParams(params);
        } catch (Throwable ignored) { }
      }
    }
  }

  public static void onUserLeaveHint (BaseActivity activity) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || active || SystemClock.uptimeMillis() - ownLaunchAt < 1500) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Tgx101Diag.mark("pip: leaving — no window (active " + active + ", own launch " + (SystemClock.uptimeMillis() - ownLaunchAt) + " ms ago)");
      return;
    }
    if (!wanted(activity)) {
      Host h = host();
      Tgx101Diag.mark("pip: leaving — no window (video " + (h != null) + ", supported " + supported(activity) + ", setting " + Settings.instance().tgx101VideoPip() + ", call " + Tgx101CallBubble.hasCall() + ", playing " + (h != null && h.tgx101SysPipWanted()) + ")");
      return;
    }
    entering = true;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      Tgx101Diag.mark("pip: leaving the app — the system window opens by itself");
      return;
    }
    PictureInPictureParams params = buildParams(activity, false);
    boolean ok = false;
    try {
      ok = params != null && activity.enterPictureInPictureMode(params);
    } catch (Throwable t) {
      Tgx101Diag.mark("pip: enter failed " + t);
    }
    Tgx101Diag.mark("pip: leaving the app — enter " + (ok ? "ok" : "refused"));
    if (!ok) entering = false;
  }

  public static void onModeChanged (BaseActivity activity, boolean inPip) {
    Host h = host();
    Tgx101Diag.mark("pip: system window " + (inPip ? "opened" : "left") + (h == null ? " (no video)" : ""));
    entering = false;
    active = inPip;
    if (inPip) {
      leftNotResumed = false;
      registerReceiver(activity);
      if (h != null) h.tgx101SysPipChanged(true);
      update(activity); // the ⏸ / ▶ button
    } else {
      unregisterReceiver(activity);
      if (h != null) h.tgx101SysPipChanged(false);
      boolean stopped = !activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED);
      if (stopped) {
        closed(activity);
      } else {
        leftNotResumed = true; // a tap brings the app back (resume follows), the ✕ stops it (stop follows)
      }
      update(activity);
    }
  }

  public static void onResume (BaseActivity activity) {
    leftNotResumed = false;
    if (entering && !(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity.isInPictureInPictureMode())) {
      entering = false;
    }
    update(activity);
  }

  public static void onStop (BaseActivity activity) {
    boolean inPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity.isInPictureInPictureMode();
    if (inPip || leftNotResumed) {
      closed(activity);
    } else if (entering || autoArmed) { // (the screen locked or Recents: no window came — the video stops as before)
      entering = false;
      Tgx101Diag.mark("pip: the system window didn't open — the video pauses as usual");
      Host h = host();
      if (h != null) h.tgx101SysPipFailed();
    }
  }

  private static void closed (BaseActivity activity) {
    leftNotResumed = false;
    Host sh = host();
    if (sh != null && sh.tgx101SysPipKeepsSound()) {
      Tgx101Diag.mark("pip: system window put away by the headphones — the sound goes on");
      return;
    }
    Tgx101Diag.mark("pip: system window closed — the video pauses");
    Host h = host();
    if (h != null) h.tgx101SysPipClosed();
  }

  public static void onPlayingChanged (BaseActivity activity) {
    update(activity);
  }

  // Building the window

  @RequiresApi(Build.VERSION_CODES.O)
  private static @Nullable PictureInPictureParams buildParams (BaseActivity activity, boolean autoEnter) {
    try {
      PictureInPictureParams.Builder b = new PictureInPictureParams.Builder();
      Host h = host();
      int[] size = h != null ? h.tgx101SysPipSize() : null;
      if (size != null && size[0] > 0 && size[1] > 0) {
        // Android takes 1:2.39 … 2.39:1 only
        float ratio = (float) size[0] / size[1];
        if (ratio > 2.39f) b.setAspectRatio(new Rational(239, 100));
        else if (ratio < 1f / 2.39f) b.setAspectRatio(new Rational(100, 239));
        else b.setAspectRatio(new Rational(size[0], size[1]));
      }
      ArrayList<RemoteAction> actions = new ArrayList<>();
      if (h != null) {
        boolean playing = h.tgx101SysPipPlaying();
        Intent intent = new Intent(ACTION_PLAY_PAUSE).setPackage(activity.getPackageName());
        PendingIntent pi = PendingIntent.getBroadcast(activity, 0x7101, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Icon icon = Icon.createWithResource(activity, playing ? R.drawable.baseline_pause_24 : R.drawable.baseline_play_arrow_36_white);
        icon.setTint(Color.WHITE);
        String title = Lang.getString(playing ? R.string.Tgx101PipPause : R.string.Tgx101PipPlay);
        actions.add(new RemoteAction(icon, title, title, pi));
        // (user 2026-12-06 «кнопка звука?»): the sound on / off, like the in-app window's button
        boolean muted = h.tgx101SysPipMuted();
        Intent muteIntent = new Intent(ACTION_MUTE).setPackage(activity.getPackageName());
        PendingIntent mutePi = PendingIntent.getBroadcast(activity, 0x7102, muteIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Icon muteIcon = Icon.createWithResource(activity, muted ? R.drawable.baseline_volume_off_24_white : R.drawable.baseline_volume_up_24_white);
        muteIcon.setTint(Color.WHITE);
        String muteTitle = Lang.getString(muted ? R.string.Tgx101PipSoundOn : R.string.Tgx101PipSoundOff);
        actions.add(new RemoteAction(muteIcon, muteTitle, muteTitle, mutePi));
        // (user 2026-12-10 «здесь нет кнопки наушничков, чтобы можно было скрыть и слушать в фоне»): as in the in-app window
        Intent soundIntent = new Intent(ACTION_SOUND_ONLY).setPackage(activity.getPackageName());
        PendingIntent soundPi = PendingIntent.getBroadcast(activity, 0x7103, soundIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Icon soundIcon = Icon.createWithResource(activity, R.drawable.baseline_headset_24);
        soundIcon.setTint(Color.WHITE);
        String soundTitle = Lang.getString(R.string.Tgx101PipSoundOnly);
        actions.add(0, new RemoteAction(soundIcon, soundTitle, soundTitle, soundPi));
      }
      b.setActions(actions);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        b.setAutoEnterEnabled(autoEnter);
        b.setSeamlessResizeEnabled(false); // a video: no stretched frames while the window resizes
      }
      return b.build();
    } catch (Throwable t) {
      Tgx101Diag.mark("pip: params build failed " + t);
      return null;
    }
  }

  private static void registerReceiver (BaseActivity activity) {
    if (receiver != null) return;
    receiver = new BroadcastReceiver() {
      @Override
      public void onReceive (Context context, Intent intent) {
        Host h = host();
        if (h == null) return;
        if (ACTION_PLAY_PAUSE.equals(intent.getAction())) {
          Tgx101Diag.mark("pip: window button → " + (h.tgx101SysPipPlaying() ? "pause" : "play"));
          h.tgx101SysPipPlayPause();
        } else if (ACTION_SOUND_ONLY.equals(intent.getAction())) {
          Tgx101Diag.mark("pip: window button → sound only, the window goes");
          h.tgx101SysPipSoundOnly();
          BaseActivity a = uiActivity != null ? uiActivity.get() : null;
          if (a != null) a.moveTaskToBack(true);
        } else if (ACTION_MUTE.equals(intent.getAction())) {
          Tgx101Diag.mark("pip: window button → sound " + (h.tgx101SysPipMuted() ? "on" : "off"));
          h.tgx101SysPipToggleMute();
          update(uiActivity.get());
        }
      }
    };
    try {
      IntentFilter filter = new IntentFilter(ACTION_PLAY_PAUSE);
      filter.addAction(ACTION_MUTE);
      filter.addAction(ACTION_SOUND_ONLY);
      uiActivity = new WeakReference<>(activity);
      if (Build.VERSION.SDK_INT >= 33) {
        activity.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
      } else {
        activity.registerReceiver(receiver, filter);
      }
    } catch (Throwable t) {
      receiver = null;
      Tgx101Diag.mark("pip: receiver failed " + t);
    }
  }

  private static void unregisterReceiver (BaseActivity activity) {
    if (receiver == null) return;
    try {
      activity.unregisterReceiver(receiver);
    } catch (Throwable ignored) { }
    receiver = null;
  }
}
