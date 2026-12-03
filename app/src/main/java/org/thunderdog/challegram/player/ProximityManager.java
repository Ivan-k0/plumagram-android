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
 * File created on 09/07/2018
 */
package org.thunderdog.challegram.player;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothHeadset;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.PowerManager;

import androidx.annotation.Nullable;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.exoplayer.ExoPlayer;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.AppContext;
import org.thunderdog.challegram.unsorted.Settings;

import tgx.flavor.Flavor;
import tgx.td.Td;

@SuppressWarnings("deprecation")
public class ProximityManager implements Settings.RaiseToSpeakListener, SensorEventListener, UI.StateListener {
  public interface Delegate {
    void onUpdateAttributes ();
  }

  private final TGPlayerController player;
  private final Delegate delegate;
  private @Nullable TdApi.Message playbackObject;

  public ProximityManager (TGPlayerController player, Delegate delegate) {
    this.player = player;
    this.delegate = delegate;
  }

  private boolean isPlayingVideo () {
    return playbackObject != null && Td.isVideoNote(playbackObject.content);
  }

  public void setPlaybackObject (@Nullable TdApi.Message playbackObject) {
    boolean hadObject = this.playbackObject != null;
    boolean hasObject = playbackObject != null;
    this.playbackObject = playbackObject;
    if (hasObject) tgx101CheckRoute(playbackObject);
    if (hadObject != hasObject) {
      if (hasObject) {
        Settings.instance().addRaiseToSpeakListener(this);
        uiPaused = UI.getUiState() != UI.State.RESUMED;
        UI.addStateListener(this);
        this.isVideo = isPlayingVideo();
        setEarpieceMode(Settings.instance().getEarpieceMode(isVideo));
      } else {
        Settings.instance().removeRaiseToSpeakListener(this);
        UI.removeStateListener(this);
        setEarpieceMode(Settings.EARPIECE_MODE_NEVER);
      }
      checkRaiseMode();
    } else if (hasObject) {
      this.isVideo = isPlayingVideo();
      int newEarpieceMode = Settings.instance().getEarpieceMode(isVideo);
      if (!inRaiseMode || newEarpieceMode != Settings.EARPIECE_MODE_NEVER) {
        setEarpieceMode(newEarpieceMode);
      }
    }
  }

  private boolean isVideo;

  @Override
  public void onEarpieceModeChanged (boolean isVideo, int newMode) {
    if (this.isVideo == isVideo) {
      setEarpieceMode(newMode);
    }
  }

  private @Settings.EarpieceMode int earpieceMode = Settings.EARPIECE_MODE_NEVER;

  private boolean setEarpieceMode (int mode) {
    if (this.earpieceMode != mode) {
      this.earpieceMode = mode;
      boolean needProximitySensor = false;
      boolean forceEarpiece = false;
      switch (mode) {
        case Settings.EARPIECE_MODE_ALWAYS:
          needProximitySensor = true;
          forceEarpiece = true;
          break;
        case Settings.EARPIECE_MODE_PROXIMITY:
          needProximitySensor = true;
          break;
        case Settings.EARPIECE_MODE_NEVER:
          break;
      }
      this.forceEarpiece = forceEarpiece;
      checkPlayingThroughEarpiece();
      this.needProximitySensor = needProximitySensor;
      checkProximitySensorEnabled();
      return true;
    }
    return false;
  }

  @Override
  public void onUiStateChanged (int newState) {
    boolean isPaused = newState != UI.State.RESUMED;
    if (this.uiPaused != isPaused) {
      this.uiPaused = isPaused;
      checkProximitySensorEnabled();
    }
  }

  private boolean needProximitySensor;
  private boolean proximitySensorEnabled;

  private boolean uiPaused;

  private void checkProximitySensorEnabled () {
    if (needProximitySensor && !this.proximitySensorEnabled) {
      // TGx101 (Vivo log 2026-12-03 11:13): a voice played with Bluetooth headphones left «wired» true; with the sensor off
      // nobody listens for the headphones going away, so every later voice stayed off the earpiece until a restart.
      // Ask the phone afresh before deciding
      AudioManager am = (AudioManager) AppContext.get().getSystemService(Context.AUDIO_SERVICE);
      isWiredHeadsetOn = am != null && U.isWiredHeadsetOn(am);
    }
    boolean proximitySensorEnabled = needProximitySensor && (!uiPaused || inRaiseMode) && !isWiredHeadsetOn;
    if (this.proximitySensorEnabled != proximitySensorEnabled) {
      // TGx101 diagnostics (user 2026-10-05: «не сработал динамик приближения» on Vivo)
      org.thunderdog.challegram.Tgx101Diag.mark("proximity: sensor " + (proximitySensorEnabled ? "on" : "off") + " (mode " + earpieceMode + ", need " + needProximitySensor + ", uiPaused " + uiPaused + ", wired " + isWiredHeadsetOn + ")");
    }
    if (this.proximitySensorEnabled != proximitySensorEnabled) {
      if (proximitySensorEnabled) {
        if (!registerProximitySensor()) {
          return;
        }
      } else {
        if (!unregisterProximitySensor()) {
          return;
        }
      }
      this.proximitySensorEnabled = proximitySensorEnabled;
    }
  }

  private Sensor proximitySensor;
  private PowerManager.WakeLock proximityWakeLock;

  private boolean isWiredHeadsetOn;
  private final BroadcastReceiver receiver = new BroadcastReceiver() {
    @Override
    public void onReceive (Context context, Intent intent) {
      checkWiredHeadset();
    }
  };

  private boolean registerProximitySensor () {
    SensorManager manager = (SensorManager) UI.getContext().getSystemService(Context.SENSOR_SERVICE);
    if (manager == null)
      return false;
    if (proximitySensor == null)
      proximitySensor = manager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
    if (proximitySensor == null) {
      org.thunderdog.challegram.Tgx101Diag.mark("proximity: no sensor on this phone");
      return false;
    }
    if (proximityWakeLock == null) {
      PowerManager powerManager = (PowerManager) UI.getContext().getSystemService(Context.POWER_SERVICE);
      if (powerManager != null) {
        try {
          proximityWakeLock = powerManager.newWakeLock(0x00000020, "tgx:proximity");
        } catch (Throwable t) {
          Log.e("Unable to create proximity wake lock", t);
        }
      }
    }
    try {
      manager.registerListener(this, proximitySensor, SensorManager.SENSOR_DELAY_NORMAL);
    } catch (Throwable t) {
      Log.e("Unable to register proximity sensor listener", t);
      return false;
    }

    AudioManager am = (AudioManager) UI.getContext().getSystemService(Context.AUDIO_SERVICE);
    if (am != null) {
      isWiredHeadsetOn = U.isWiredHeadsetOn(am);
      BluetoothAdapter btAdapter = am.isBluetoothScoAvailableOffCall() ? BluetoothAdapter.getDefaultAdapter() : null;
      IntentFilter intentFilter = newIntentFilter(btAdapter);
      try {
        Flavor.registerReceiver(AppContext.get(), receiver, intentFilter, false);
      } catch (Throwable t) {
        Log.e("Unable to register headset broadcast receiver", t);
      }
    } else {
      isWiredHeadsetOn = false;
    }
    return true;
  }

  private static IntentFilter newIntentFilter (BluetoothAdapter btAdapter) {
    IntentFilter filter = new IntentFilter();
    filter.addAction(ConnectivityManager.CONNECTIVITY_ACTION);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      filter.addAction(AudioManager.ACTION_HEADSET_PLUG);
    } else {
      filter.addAction(Intent.ACTION_HEADSET_PLUG);
    }
    if (btAdapter != null) {
      filter.addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED);
      filter.addAction(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED);
    }
    return filter;
  }

  private boolean unregisterProximitySensor () {
    isNearToProximitySensor = false; // TGx101: a fresh value comes with the next registration
    SensorManager manager = (SensorManager) UI.getContext().getSystemService(Context.SENSOR_SERVICE);
    if (manager == null)
      return false;
    if (proximitySensor == null)
      return false;
    setWakeLockHeld(false);
    try {
      manager.unregisterListener(this, proximitySensor);
    } catch (Throwable t) {
      Log.e("Unable to unregister proximity sensor listener", t);
      return false;
    }
    try {
      AppContext.get().unregisterReceiver(receiver);
    } catch (Throwable t) {
      Log.e("Unable to unregister receiver");
    }
    return true;
  }

  /**
   * (group 2026-11-04 11:31 «кружки через внутренний динамик, пока не включил голосовое»): the log couldn't tell where the
   * sound went. Every voice or round message logs the phone's audio state; a call mode nobody holds any more (no call here,
   * not at the ear) is put back — in it media goes to the earpiece.
   */
  private void tgx101CheckRoute (TdApi.Message message) {
    AudioManager am = (AudioManager) AppContext.get().getSystemService(Context.AUDIO_SERVICE);
    if (am == null) return;
    int audioMode = am.getMode();
    StringBuilder b = new StringBuilder("audio route: ").append(Td.isVideoNote(message.content) ? "round" : "voice")
      .append(", mode ").append(audioMode).append(", speaker ").append(am.isSpeakerphoneOn())
      .append(", earpiece asked ").append(playingThroughEarpiece);
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      try {
        android.media.AudioAttributes media = new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).build();
        b.append(", media to");
        for (android.media.AudioDeviceInfo device : am.getAudioDevicesForAttributes(media)) b.append(' ').append(device.getType());
        android.media.AudioDeviceInfo communication = am.getCommunicationDevice();
        b.append(", call device ").append(communication != null ? communication.getType() : -1);
      } catch (Throwable ignored) { }
    }
    org.thunderdog.challegram.Tgx101Diag.mark(b.toString());
    if (audioMode == AudioManager.MODE_IN_COMMUNICATION && !playingThroughEarpiece
      && org.thunderdog.challegram.service.TGCallService.currentInstance() == null
      && org.thunderdog.challegram.voip.Tgx101GroupCall.current() == null) {
      org.thunderdog.challegram.Tgx101Diag.mark("audio route: the call mode was left over — back to normal");
      am.setMode(AudioManager.MODE_NORMAL);
    }
  }

  private boolean forceEarpiece, isNearToProximitySensor, inRaiseMode;
  private boolean playingThroughEarpiece;

  private void checkPlayingThroughEarpiece () {
    boolean playingThroughEarpiece = playbackObject != null && (forceEarpiece || isNearToProximitySensor);
    if (this.playingThroughEarpiece != playingThroughEarpiece) {
      this.playingThroughEarpiece = playingThroughEarpiece;
      AudioManager am = (AudioManager) AppContext.get().getSystemService(Context.AUDIO_SERVICE);
      if (am != null) {
        if (playingThroughEarpiece) {
          // TODO: rework to setCommunicationDevice(AudioDeviceInfo) or clearCommunicationDevice()
          am.setSpeakerphoneOn(false);
          am.setMode(AudioManager.MODE_IN_COMMUNICATION);
        } else {
          am.setMode(AudioManager.MODE_NORMAL);
        }
      }
      delegate.onUpdateAttributes();
    }
  }

  public boolean needPlayThroughEarpiece () {
    return playingThroughEarpiece;
  }

  @Override
  public void onSensorChanged (SensorEvent e) {
    if (e.sensor == null)
      return;
    if (e.sensor == proximitySensor) {
      float value = e.values[0];
      // TGx101 (Vivo log 2026-10-06 10:26): raising the phone flips the orientation, the sensor is re-registered and
      // its first value («0» = near) came while the player was briefly not set — it was stored as «far», and the sensor
      // sends nothing new while the distance stays the same, so the voice message stayed on the loud speaker.
      // Keep the distance itself; whether something plays is checked when choosing the earpiece
      boolean isNearToSensor = value < 5.0f && value < proximitySensor.getMaximumRange();
      if (this.isNearToProximitySensor != isNearToSensor) {
        org.thunderdog.challegram.Tgx101Diag.mark("proximity: " + (isNearToSensor ? "near" : "far") + " value " + value + " max " + proximitySensor.getMaximumRange());
        this.isNearToProximitySensor = isNearToSensor;
        checkRaiseMode();
      }
    }
  }

  private void checkWiredHeadset () {
    AudioManager am = (AudioManager) UI.getContext().getSystemService(Context.AUDIO_SERVICE);
    boolean hasHeadset = am != null && U.isWiredHeadsetOn(am);
    if (this.isWiredHeadsetOn != hasHeadset) {
      this.isWiredHeadsetOn = hasHeadset;
      checkRaiseMode();
      checkProximitySensorEnabled();
    }
  }

  private void checkRaiseMode () {
    boolean inRaiseMode = playbackObject != null && isNearToProximitySensor && !isWiredHeadsetOn;
    if (this.inRaiseMode != inRaiseMode) {
      this.inRaiseMode = inRaiseMode;

      BaseActivity context = UI.getUiContext(); // FIXME replace with listeners list
      if (context != null)
        context.setOrientationLockFlagEnabled(BaseActivity.ORIENTATION_FLAG_PROXIMITY, inRaiseMode);
      if (inRaiseMode) {
        checkPlayingThroughEarpiece();
        player.playIfPaused(playbackObject);
      } else {
        player.pauseWithReason(TGPlayerController.PAUSE_REASON_PROXIMITY);
        if (!setEarpieceMode(Settings.instance().getEarpieceMode(isVideo))) {
          checkPlayingThroughEarpiece();
        }
      }

      setWakeLockHeld(inRaiseMode);
    }
  }

  @Override
  public void onAccuracyChanged (Sensor sensor, int accuracy) { }

  private boolean wakeLockHeld;

  @SuppressWarnings("WakelockTimeout")
  private void setWakeLockHeld (boolean wakeLockHeld) {
    if (proximityWakeLock == null) {
      return;
    }
    if (this.wakeLockHeld != wakeLockHeld) {
      boolean ok = false;
      try {
        if (wakeLockHeld) {
          proximityWakeLock.acquire();
        } else {
          proximityWakeLock.release();
        }
        ok = true;
      } catch (Throwable t) {
        Log.e("Unable to acquire/release wake lock, wakeLockHeld:%b", t, wakeLockHeld);
      }
      if (ok) {
        this.wakeLockHeld = wakeLockHeld;
      }
    }
  }

  public void modifyExoPlayer (ExoPlayer exoPlayer, @C.AudioContentType int contentType) {
    if (needPlayThroughEarpiece()) {
      exoPlayer.setAudioAttributes(new AudioAttributes.Builder().setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).setUsage(C.USAGE_VOICE_COMMUNICATION).build(), false);
    } else {
      exoPlayer.setAudioAttributes(new AudioAttributes.Builder().setContentType(contentType).setUsage(C.USAGE_MEDIA).build(), false);
    }
  }
}
