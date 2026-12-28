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
package org.thunderdog.challegram.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import org.thunderdog.challegram.MainActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.voip.Tgx101GroupCall;

/**
 * TGx101: keeps the microphone working while a voice chat is open and the app is in the background.
 * Runs only while the voice chat is open.
 */
public class Tgx101GroupCallService extends Service {
  public static final String ACTION_OPEN = org.thunderdog.challegram.BuildConfig.APPLICATION_ID + ".TGX101_OPEN_VOICE_CHAT";
  private static final String ACTION_LEAVE = org.thunderdog.challegram.BuildConfig.APPLICATION_ID + ".TGX101_LEAVE_VOICE_CHAT";
  private static final String CHANNEL_ID = "tgx101_voice_chat";
  private static final int NOTIFICATION_ID = 0x7101;

  public static void start (Context context) {
    Intent intent = new Intent(context, Tgx101GroupCallService.class);
    try {
      // While the app may start services at all, a plain start is used: if Android then refuses the microphone, the service
      // can just stop; after startForegroundService() that is a crash («did not then call startForeground»)
      context.startService(intent);
      startedAway = false;
      return;
    } catch (Throwable t) {
      // in the background: Android 14 gives no microphone to a service started there, and startForegroundService() would end in
      // that crash. ensure() brings the service up when the app is back
      org.thunderdog.challegram.Tgx101Diag.mark("voice chat service: not started — " + t.getClass().getSimpleName());
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Build.VERSION.SDK_INT < 34) { // before Android 14 the microphone's service isn't refused from there
        try {
          awaited = true; // set first: the service may answer at once
          startedAway = context.startForegroundService(intent) != null;
          if (!startedAway) awaited = false; // the phone forbids the app any work in the background
        } catch (Throwable ignored) {
          awaited = false;
        }
      }
    }
  }

  private static volatile boolean inForeground;
  private static volatile boolean startedAway; // Android 11+ gives no microphone to a service started from the background, until it is started again
  private static volatile boolean awaited; // startForegroundService() was called and the service hasn't come up yet: stopping it now would be a crash

  /** the app is on screen: a voice chat that went on without the service gets it now */
  public static void ensure (Context context) {
    if ((!inForeground || startedAway) && Tgx101GroupCall.current() != null) start(context);
  }

  @Override
  public void onDestroy () {
    inForeground = false;
    super.onDestroy();
  }

  // TGx101 (screen sharing): Android 14 lets an app take the screen only from a running service of the media projection
  // type — the service is brought up again with it before the capture starts, and back to the microphone after
  private static volatile boolean screenSharing;

  public static void setScreenSharing (Context context, boolean on) {
    if (screenSharing == on) return;
    screenSharing = on;
    if (Tgx101GroupCall.current() != null) start(context);
  }

  public static void stop (Context context) {
    if (awaited) return; // it finds no voice chat when it comes up and stops itself
    context.stopService(new Intent(context, Tgx101GroupCallService.class));
  }

  @Override
  public int onStartCommand (Intent intent, int flags, int startId) {
    awaited = false;
    if (intent != null && ACTION_LEAVE.equals(intent.getAction())) {
      UI.post(() -> {
        Tgx101GroupCall call = Tgx101GroupCall.current();
        if (call != null) {
          call.leave();
        }
      });
      stopSelf();
      return START_NOT_STICKY;
    }
    Tgx101GroupCall call = Tgx101GroupCall.current();
    if (call == null) {
      // (review) started with startForegroundService: it must go foreground before stopping, or Android 8+ throws
      postNotification(Lang.getString(R.string.Tgx101VoiceChat));
      stopSelf();
      return START_NOT_STICKY;
    }
    postNotification(call.getTitle());
    return START_NOT_STICKY;
  }

  private void postNotification (String title) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      NotificationChannel channel = new NotificationChannel(CHANNEL_ID, Lang.getString(R.string.Tgx101VoiceChat), NotificationManager.IMPORTANCE_LOW);
      channel.setShowBadge(false);
      NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
      if (manager != null) {
        manager.createNotificationChannel(channel);
      }
    }
    Intent open = new Intent(this, MainActivity.class).setAction(ACTION_OPEN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    Intent leave = new Intent(this, Tgx101GroupCallService.class).setAction(ACTION_LEAVE);
    Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.baseline_mic_24)
      .setContentTitle(Lang.getString(R.string.Tgx101VoiceChat))
      .setContentText(title)
      .setCategory(NotificationCompat.CATEGORY_CALL)
      .setShowWhen(false)
      .setOngoing(true)
      .setContentIntent(PendingIntent.getActivity(this, 0, open, Intents.mutabilityFlags(false)))
      .addAction(R.drawable.baseline_call_end_24, Lang.getString(R.string.Tgx101VoiceChatLeave), PendingIntent.getService(this, 1, leave, Intents.mutabilityFlags(false)))
      .build();
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      int type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE | (screenSharing ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION : 0);
      try {
        startForeground(NOTIFICATION_ID, notification, type);
        inForeground = true;
      } catch (Throwable t) {
        // (screen sharing) the projection type is refused without a granted projection: keep the microphone at least
        org.thunderdog.challegram.Tgx101Diag.mark("voice chat service: type " + type + " refused — " + t.getClass().getSimpleName());
        try {
          startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
          inForeground = true;
        } catch (Throwable t2) {
          // no microphone permission, or the app is away: the voice chat goes on without the service
          org.thunderdog.challegram.Tgx101Diag.mark("voice chat service: the microphone refused — " + t2.getClass().getSimpleName());
          if (!inForeground) stopSelf(); // already running: it goes on as it was
        }
      }
    } else {
      startForeground(NOTIFICATION_ID, notification);
      inForeground = true;
    }
  }

  @Nullable
  @Override
  public IBinder onBind (Intent intent) {
    return null;
  }
}
