package org.thunderdog.challegram.service;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.MainActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.UI;

import java.lang.ref.WeakReference;

/**
 * TGx101 (user 2026-12-10 «когда я скрываю в наушнички, чтобы в системной шторке появлялось, как можно было нажать на
 * паузу, на плей… как обычный плеер»): while a video plays as sound only (the picture-in-picture window put away by its
 * headphones) — a player in the notification shade: the video's name, ⏸ / ▶, ✕; a tap brings the app back. It also keeps
 * the sound going while the app is in the background (a media playback foreground service).
 */
public class Tgx101VideoSoundService extends Service {
  public interface Player {
    boolean tgx101SoundPlaying ();
    void tgx101SoundPlayPause ();
    /** ✕: the sound stops, the shade player goes */
    void tgx101SoundStop ();
    @Nullable String tgx101SoundTitle ();
  }

  private static final int ID = Integer.MAX_VALUE - 7;
  private static final String ACTION_PLAY_PAUSE = "tgx101.video_sound.play_pause";
  private static final String ACTION_STOP = "tgx101.video_sound.stop";
  private static final String ACTION_UPDATE = "tgx101.video_sound.update";

  private static WeakReference<Player> player;
  private static boolean running;

  public static void start (Context context, Player p) {
    player = new WeakReference<>(p);
    Intent intent = new Intent(context, Tgx101VideoSoundService.class).setAction(ACTION_UPDATE);
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent);
      else context.startService(intent);
      running = true;
      Tgx101Diag.mark("video sound: the shade player starts");
    } catch (Throwable t) {
      Tgx101Diag.mark("video sound: the shade player refused " + t.getClass().getSimpleName());
    }
  }

  public static void update (Context context) {
    if (!running) return;
    try {
      context.startService(new Intent(context, Tgx101VideoSoundService.class).setAction(ACTION_UPDATE));
    } catch (Throwable ignored) { }
  }

  public static void stop (Context context) {
    if (!running) return;
    running = false;
    player = null;
    try {
      context.stopService(new Intent(context, Tgx101VideoSoundService.class));
      Tgx101Diag.mark("video sound: the shade player goes");
    } catch (Throwable ignored) { }
  }

  public static boolean isRunning () {
    return running;
  }

  private @Nullable Object session;

  @Override
  public int onStartCommand (Intent intent, int flags, int startId) {
    Player p = player != null ? player.get() : null;
    String action = intent != null ? intent.getAction() : null;
    if (p != null && ACTION_PLAY_PAUSE.equals(action)) {
      Tgx101Diag.mark("video sound: shade → " + (p.tgx101SoundPlaying() ? "pause" : "play"));
      p.tgx101SoundPlayPause();
    } else if (ACTION_STOP.equals(action) || p == null) {
      Tgx101Diag.mark("video sound: shade ✕");
      if (p != null) p.tgx101SoundStop();
      showNotification(p); // a foreground start must post once before it may stop
      running = false;
      player = null;
      stopSelf();
      return START_NOT_STICKY;
    }
    showNotification(p);
    return START_NOT_STICKY;
  }

  private void showNotification (@Nullable Player p) {
    boolean playing = p != null && p.tgx101SoundPlaying();
    String title = p != null ? p.tgx101SoundTitle() : null;
    Notification.Builder b;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      b = new Notification.Builder(this, Intents.newSimpleChannel(Intents.CHANNEL_ID_PLAYBACK, R.string.NotificationChannelPlayback));
    } else {
      b = new Notification.Builder(this);
    }
    Intent open = new Intent(this, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
    b.setContentIntent(PendingIntent.getActivity(this, 0x7111, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    PendingIntent playPause = PendingIntent.getService(this, 0x7112, new Intent(this, Tgx101VideoSoundService.class).setAction(ACTION_PLAY_PAUSE), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    PendingIntent stop = PendingIntent.getService(this, 0x7113, new Intent(this, Tgx101VideoSoundService.class).setAction(ACTION_STOP), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    b.addAction(playing ? R.drawable.baseline_pause_36_white : R.drawable.baseline_play_arrow_36_white, Lang.getString(playing ? R.string.Tgx101PipPause : R.string.Tgx101PipPlay), playPause);
    b.addAction(R.drawable.baseline_stop_24_white, Lang.getString(R.string.PlayStop), stop);
    b.setDeleteIntent(stop);
    b.setSmallIcon(R.drawable.baseline_play_circle_filled_24_white);
    b.setContentTitle(title != null && !title.isEmpty() ? title : Lang.getString(R.string.Video));
    b.setContentText(Lang.getString(R.string.Tgx101PipSoundOnly));
    b.setOngoing(playing);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) b.setShowWhen(false);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) b.setVisibility(Notification.VISIBILITY_PUBLIC);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      android.media.session.MediaSession s = mediaSession(p);
      if (s != null) {
        b.setStyle(new Notification.MediaStyle().setShowActionsInCompactView(0, 1).setMediaSession(s.getSessionToken()));
      }
    }
    Notification n = b.build();
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        startForeground(ID, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
      } else {
        startForeground(ID, n);
      }
    } catch (Throwable t) {
      Tgx101Diag.mark("video sound: foreground refused " + t.getClass().getSimpleName());
    }
  }

  private @Nullable android.media.session.MediaSession mediaSession (@Nullable Player p) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return null;
    android.media.session.MediaSession s = (android.media.session.MediaSession) session;
    if (s == null) {
      s = new android.media.session.MediaSession(this, "Tgx101VideoSound");
      s.setCallback(new android.media.session.MediaSession.Callback() {
        @Override
        public void onPlay () {
          Player q = player != null ? player.get() : null;
          if (q != null && !q.tgx101SoundPlaying()) UI.post(q::tgx101SoundPlayPause);
        }

        @Override
        public void onPause () {
          Player q = player != null ? player.get() : null;
          if (q != null && q.tgx101SoundPlaying()) UI.post(q::tgx101SoundPlayPause);
        }

        @Override
        public void onStop () {
          Player q = player != null ? player.get() : null;
          if (q != null) UI.post(q::tgx101SoundStop);
        }
      });
      s.setActive(true);
      session = s;
    }
    boolean playing = p != null && p.tgx101SoundPlaying();
    s.setPlaybackState(new android.media.session.PlaybackState.Builder()
      .setActions(android.media.session.PlaybackState.ACTION_PLAY | android.media.session.PlaybackState.ACTION_PAUSE | android.media.session.PlaybackState.ACTION_PLAY_PAUSE | android.media.session.PlaybackState.ACTION_STOP)
      .setState(playing ? android.media.session.PlaybackState.STATE_PLAYING : android.media.session.PlaybackState.STATE_PAUSED, android.media.session.PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
      .build());
    String title = p != null ? p.tgx101SoundTitle() : null;
    s.setMetadata(new android.media.MediaMetadata.Builder()
      .putString(android.media.MediaMetadata.METADATA_KEY_TITLE, title != null && !title.isEmpty() ? title : Lang.getString(R.string.Video))
      .build());
    return s;
  }

  @Override
  public void onDestroy () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && session != null) {
      ((android.media.session.MediaSession) session).release();
      session = null;
    }
    super.onDestroy();
  }

  @Nullable
  @Override
  public IBinder onBind (Intent intent) {
    return null;
  }
}
