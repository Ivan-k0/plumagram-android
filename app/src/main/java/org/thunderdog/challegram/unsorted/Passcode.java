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
 * File created on 04/08/2015 at 11:34
 */
package org.thunderdog.challegram.unsorted;

import android.content.SharedPreferences;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.BiometricAuthentication;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.tool.UI;

import java.util.concurrent.TimeUnit;

import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.reference.ReferenceList;

public class Passcode implements UI.StateListener {
  public interface LockListener {
    void onPasscodeLocked (boolean isLocked);
  }

  private static Passcode instance;

  public static Passcode instance () {
    if (instance == null) {
      instance = new Passcode();
    }
    return instance;
  }

  public static final int MODE_NONE = 0x00;
  public static final int MODE_PINCODE  = 0x01;
  public static final int MODE_PASSWORD = 0x02;
  public static final int MODE_PATTERN  = 0x03;
  public static final int MODE_GESTURE  = 0x04;
  public static final int MODE_BIOMETRICS = 0x05;

  public static boolean isValidMode (int mode) {
    switch (mode) {
      case MODE_PINCODE:
      case MODE_PASSWORD:
      case MODE_PATTERN:
      case MODE_GESTURE:
      case MODE_BIOMETRICS:
        return true;
    }
    return false;
  }

  public static final int AUTOLOCK_MODE_NONE = 0x00;
  public static final int AUTOLOCK_MODE_1MIN = 0x01;
  public static final int AUTOLOCK_MODE_5MINS = 0x02;
  public static final int AUTOLOCK_MODE_1HOUR = 0x03;
  public static final int AUTOLOCK_MODE_5HOURS = 0x04;
  public static final int AUTOLOCK_MODE_INSTANT = 0x05;

  public static final int STATE_UNLOCK  = 0x01;
  public static final int STATE_CHOOSE  = 0x02;
  public static final int STATE_CONFIRM = 0x03;

  public static final int MIN_PASSWORD_SIZE = 1;
  public static final int MIN_PATTERN_SIZE = 4;
  public static final int PINCODE_SIZE = 4;
  public static final int PINCODE_MAX_SIZE = 6; // TGx101 (user 2026-11-15): a PIN of 4 or 6 digits

  // TGx101 (user 2026-11-15, mockup «Код-пароль: жест, который не подсмотреть»): the PIN's length, the digits shuffled on
  // each entry, and «signs on the dots» — the pattern's dots carry signs, shuffled each time, the key is the order of
  // the signs, so the line drawn looks different to an onlooker every time
  private static final String KEY_TGX101_PIN_LENGTH = "pc_tgx101_pin_len", KEY_TGX101_SHUFFLE = "pc_tgx101_shuffle", KEY_TGX101_SYMBOLS = "pc_tgx101_symbols";
  /** set by the setup before a new passcode is entered; saved with it */
  public static int tgx101PendingPinLength = PINCODE_SIZE;
  public static boolean tgx101PendingSymbols;

  public int tgx101PinLength () {
    int len = Settings.instance().getInt(KEY_TGX101_PIN_LENGTH, PINCODE_SIZE);
    return len == PINCODE_MAX_SIZE ? PINCODE_MAX_SIZE : PINCODE_SIZE;
  }

  public boolean tgx101Shuffle () {
    return Settings.instance().getBoolean(KEY_TGX101_SHUFFLE, false);
  }

  public void tgx101SetShuffle (boolean shuffle) {
    Settings.instance().putBoolean(KEY_TGX101_SHUFFLE, shuffle);
  }

  private static final String KEY_TGX101_SIGNS_LENGTH = "pc_tgx101_signs_len";

  /** how many signs the key has: the lock opens as soon as that many are tapped */
  public int tgx101SignsLength () {
    return Settings.instance().getInt(KEY_TGX101_SIGNS_LENGTH, 0);
  }

  public boolean tgx101Symbols () {
    return mode == MODE_PATTERN && Settings.instance().getBoolean(KEY_TGX101_SYMBOLS, false);
  }

  @SuppressWarnings("SpellCheckingInspection")
  private static final String SALT_OLD = "VGhpcyBpcyBhIHZlcnkgc2VjdXJlIHNhbHQgb2YgQ2hhbGxlZ3JhbS4=";
  private static final String SALT_NEW = "VGhpcyBpcyB0aGUgbW9yZSBzZWN1cmUgc2FsdCBvZiBUZWxlZ3JhbSBY";

  private int mode;
  private Boolean _visible, _allowScreenshots, _displayNotifications, _requireForCalls;

  private int autolockMode;
  private long autolockTime;

  private String passcodeHash, biometricsHash;
  private int biometricsOptions;

  private boolean isLocked;
  private final ReferenceList<LockListener> listeners = new ReferenceList<>(true);

  public static final String KEY_PASSCODE_MODE = "pc_mode";
  public static final String KEY_PASSCODE_HASH = "pc_hash";
  private static final String KEY_PASSCODE_LOCKED = "pc_locked";
  private static final String KEY_PASSCODE_VISIBLE = "pc_visible";
  private static final String KEY_PASSCODE_ALLOW_SCREENSHOTS = "pc_allow_ss";
  private static final String KEY_PASSCODE_AUTOLOCK_MODE = "pc_al_mode";
  private static final String KEY_PASSCODE_AUTOLOCK_TIME = "pc_time";
  private static final String KEY_PASSCODE_DISPLAY_NOTIFICATIONS = "pc_notifications";
  private static final String KEY_PASSCODE_REQUIRE_FOR_CALLS = "pc_calls";
  public static final String KEY_PASSCODE_BIOMETRICS_HASH = "pc_finger_hash";

  public static final String KEY_PASSCODE_BIOMETRICS_OPTIONS = "pc_biometrics";
  public static final int BIOMETRICS_OPTION_ONLY_STRONG = 1;

  private Passcode () {
    Settings prefs = Settings.instance();
    mode = prefs.getInt(KEY_PASSCODE_MODE, MODE_NONE);
    autolockMode = prefs.getInt(KEY_PASSCODE_AUTOLOCK_MODE, AUTOLOCK_MODE_NONE);

    biometricsHash = prefs.getString(KEY_PASSCODE_BIOMETRICS_HASH, null);
    biometricsOptions = prefs.getInt(KEY_PASSCODE_BIOMETRICS_OPTIONS, 0);

    if (mode != MODE_NONE) {
      isLocked = prefs.getBoolean(KEY_PASSCODE_LOCKED, false);
      if (autolockMode != AUTOLOCK_MODE_NONE) {
        autolockTime = prefs.getLong(KEY_PASSCODE_AUTOLOCK_TIME, 0);
        checkAutoLock();
      }
      passcodeHash = prefs.getString(KEY_PASSCODE_HASH, null);
    }

    UI.addStateListener(this);
  }

  public boolean displayNotifications () {
    if (_displayNotifications == null)
      _displayNotifications = Settings.instance().getBoolean(KEY_PASSCODE_DISPLAY_NOTIFICATIONS, false);
    return _displayNotifications;
  }

  public void setDisplayNotifications (boolean display) {
    this._displayNotifications = display;
    if (display)
      Settings.instance().putBoolean(KEY_PASSCODE_DISPLAY_NOTIFICATIONS, display);
    else
      Settings.instance().remove(KEY_PASSCODE_DISPLAY_NOTIFICATIONS);
  }

  @Override
  public void onUiStateChanged (int newState) {
    if (newState == UI.State.PAUSED) {
      trackUserActivity(true);
    }
  }

  public void addLockListener (LockListener listener) {
    listeners.add(listener);
  }

  public void removeLockListener (LockListener listener) {
    listeners.remove(listener);
  }

  private void notifyLockListeners (boolean isLocked) {
    for (LockListener listener : listeners) {
      listener.onPasscodeLocked(isLocked);
    }
  }

  private void setLocked (boolean isLocked) {
    if (this.isLocked != isLocked) {
      this.isLocked = isLocked;
      SharedPreferences.Editor editor = Settings.instance().edit();
      editor.putBoolean(KEY_PASSCODE_LOCKED, isLocked);
      if (!isLocked) {
        autolockTime = System.currentTimeMillis() + getAutolockTime();
        editor.putLong(KEY_PASSCODE_AUTOLOCK_TIME, autolockTime);
      }
      editor.apply();
      UI.checkDisallowScreenshots();
      notifyLockListeners(isLocked);
    }
  }

  public boolean toggleLock () {
    setLocked(!isLocked);
    return isLocked;
  }

  public void setAutolockMode (int mode) {
    if (this.autolockMode != mode) {
      this.autolockMode = mode;
      this.autolockTime = mode == AUTOLOCK_MODE_NONE ? 0l : System.currentTimeMillis() + getAutolockTime();
      SharedPreferences.Editor prefs = Settings.instance().edit();
      prefs.putInt(KEY_PASSCODE_AUTOLOCK_MODE, mode);
      prefs.putLong(KEY_PASSCODE_AUTOLOCK_TIME, autolockTime);
      prefs.apply();
      UI.checkDisallowScreenshots();
    }
  }

  public long getAutolockTime () {
    switch (autolockMode) {
      case AUTOLOCK_MODE_1MIN: return TimeUnit.MINUTES.toMillis(1);
      case AUTOLOCK_MODE_5MINS: return TimeUnit.MINUTES.toMillis(5);
      case AUTOLOCK_MODE_1HOUR: return TimeUnit.HOURS.toMillis(1);
      case AUTOLOCK_MODE_5HOURS: return TimeUnit.HOURS.toMillis(5);
      case AUTOLOCK_MODE_INSTANT: return TimeUnit.MILLISECONDS.toMillis(170);
    }
    return 0;
  }

  public boolean needUnlockWithBiometrics () {
    return biometricsHash != null;
  }

  public void disableUnlockByBiometrics () {
    if (biometricsHash != null) {
      biometricsHash = null;
      biometricsOptions = 0;
      Settings.instance().edit()
        .remove(KEY_PASSCODE_BIOMETRICS_HASH)
        .remove(KEY_PASSCODE_BIOMETRICS_OPTIONS)
        .apply();
    }
  }

  public void enableUnlockByBiometrics (long biometricsId, boolean strong) {
    this.biometricsHash = getPasscodeHashOld(String.valueOf(biometricsId));
    this.biometricsOptions = BitwiseUtils.optional(BIOMETRICS_OPTION_ONLY_STRONG, strong);
    Settings.instance().edit()
      .putString(KEY_PASSCODE_BIOMETRICS_HASH, biometricsHash)
      .putInt(KEY_PASSCODE_BIOMETRICS_OPTIONS, biometricsOptions)
      .apply();
  }

  public boolean useStrongBiometrics () {
    return BitwiseUtils.hasFlag(biometricsOptions, BIOMETRICS_OPTION_ONLY_STRONG);
  }

  public int getAutolockMode () {
    return autolockMode;
  }

  private long lastAutolockTraceTime;

  public void trackUserActivity (boolean force) {
    if (autolockMode != AUTOLOCK_MODE_NONE) {
      long time = System.currentTimeMillis();
      if (force || lastAutolockTraceTime == 0 || time - lastAutolockTraceTime >= 10000l) {
        lastAutolockTraceTime = time;
        autolockTime = time + getAutolockTime();
        Settings.instance().putLong(KEY_PASSCODE_AUTOLOCK_TIME, autolockTime);
        if (force) {
          checkAutoLock();
        }
      }
    }
  }

  public boolean checkAutoLock () {
    if (autolockMode != AUTOLOCK_MODE_NONE && autolockTime > 0l && System.currentTimeMillis() >= autolockTime) {
      setLocked(true);
      return true;
    }
    return false;
  }

  public boolean allowScreenshots () {
    if (_allowScreenshots == null)
      _allowScreenshots = Settings.instance().getBoolean(KEY_PASSCODE_ALLOW_SCREENSHOTS, false);
    return _allowScreenshots;
  }

  public void setAllowScreenshots (boolean allowScreenshots) {
    this._allowScreenshots = allowScreenshots;
    if (allowScreenshots) {
      Settings.instance().putBoolean(KEY_PASSCODE_ALLOW_SCREENSHOTS, true);
    } else {
      Settings.instance().remove(KEY_PASSCODE_ALLOW_SCREENSHOTS);
    }
  }

  public boolean requireForIncomingCalls () {
    if (_requireForCalls == null)
      _requireForCalls = Settings.instance().getBoolean(KEY_PASSCODE_REQUIRE_FOR_CALLS, true);
    return _requireForCalls;
  }

  public void setRequireForIncomingCalls (boolean require) {
    this._requireForCalls = require;
    if (require) {
      Settings.instance().remove(KEY_PASSCODE_REQUIRE_FOR_CALLS);
    } else {
      Settings.instance().putBoolean(KEY_PASSCODE_REQUIRE_FOR_CALLS, false);
    }
  }

  public boolean isLockedForIncomingCalls () {
    return requireForIncomingCalls() && isLocked();
  }

  public boolean shouldDisallowScreenshots () {
    return !allowScreenshots() && (isLocked() || (autolockMode != AUTOLOCK_MODE_NONE && mode != MODE_NONE));
  }

  public boolean isLocked () {
    return isEnabled() && (checkAutoLock() || isLocked);
  }

  public boolean isLockedAndVisible () {
    if (isLocked()) {
      BaseActivity activity = UI.getUiContext();
      return UI.getUiState() != UI.State.RESUMED || activity == null || activity.isPasscodeShowing();
    }
    return false;
  }

  public void setVisible (boolean visible) {
    this._visible = visible;
    Settings.instance().putBoolean(KEY_PASSCODE_VISIBLE, visible);
  }

  public boolean isVisible () {
    if (_visible == null)
      _visible = Settings.instance().getBoolean(KEY_PASSCODE_VISIBLE, true);
    return _visible;
  }

  public boolean canBeInvisible () {
    return canBeInvisible(mode);
  }

  public static boolean canBeInvisible (int mode) {
    return mode == MODE_PINCODE || (!Config.DISABLE_PASSWORD_INVISIBILITY && mode == MODE_PASSWORD) || mode == MODE_PATTERN || mode == MODE_GESTURE;
  }

  public boolean isEnabled () {
    return mode != MODE_NONE;
  }

  public void disable () {
    tgx101RemoveEmergency(); // TGx101: no passcode — no emergency code
    if (mode != MODE_NONE) {
      mode = MODE_NONE;
      Settings.instance().putInt(KEY_PASSCODE_MODE, MODE_NONE);
      setLocked(false);
    }
  }

  public int getMode () {
    return mode;
  }

  public static String getPasscodeHash (String passcode) {
    return passcode != null ? U.sha256(U.sha256(passcode + SALT_NEW)) : null;
  }

  private static String getPasscodeHashOld (String passcode) {
    return passcode != null ? U.md5(U.md5(passcode + SALT_OLD)) : null;
  }

  public void setPasscodeHash (int mode, String passcode, int extraOptions) {
    boolean turnedOn = this.mode == MODE_NONE && mode != MODE_NONE;
    this.mode = mode;
    this.passcodeHash = getPasscodeHashOld(passcode);
    SharedPreferences.Editor edit = Settings.instance().edit();
    edit.putInt(KEY_PASSCODE_MODE, mode);
    if (passcodeHash != null) {
      edit.putString(KEY_PASSCODE_HASH, passcodeHash);
    } else {
      edit.remove(KEY_PASSCODE_HASH);
    }
    if (mode == MODE_BIOMETRICS && passcodeHash != null) {
      this.biometricsOptions = extraOptions;
      edit.putInt(KEY_PASSCODE_BIOMETRICS_OPTIONS, extraOptions);
    }
    edit.apply();
    if (passcode != null && getPasscodeHash(passcode).equals(Settings.instance().getString(KEY_TGX101_EMERGENCY_HASH, null))) {
      tgx101RemoveEmergency(); // TGx101: the new passcode is the emergency one — it can't be both
    }
    if (turnedOn) {
      TdlibManager.instance().onUpdateAllNotifications();
    }
  }

  public boolean comparePincode (String pincode) {
    return passcodeHash != null && pincode != null && pincode.length() == tgx101PinLength() && passcodeHash.equals(getPasscodeHashOld(pincode));
  }

  public boolean comparePassword (String password) {
    return passcodeHash != null && password != null && password.length() >= MIN_PASSWORD_SIZE && passcodeHash.equals(getPasscodeHashOld(password));
  }

  public boolean comparePattern (String pattern) {
    return passcodeHash != null && pattern != null && pattern.length() >= MIN_PATTERN_SIZE && passcodeHash.equals(getPasscodeHashOld(pattern));
  }

  public boolean compareBiometrics (long biometricsId, boolean strong) {
    final boolean ok;
    if (mode == MODE_BIOMETRICS) {
      ok = passcodeHash != null && passcodeHash.equals(getPasscodeHashOld(String.valueOf(biometricsId)));
    } else {
      ok = biometricsHash != null && biometricsHash.equals(getPasscodeHashOld(String.valueOf(biometricsId)));
    }
    if (ok) {
      return strong || !BitwiseUtils.hasFlag(biometricsOptions, BIOMETRICS_OPTION_ONLY_STRONG);
    }
    return false;
  }

  public static boolean isValidPincode (String pincode) {
    return pincode != null && (pincode.length() == PINCODE_SIZE || pincode.length() == PINCODE_MAX_SIZE);
  }

  public void setPincode (String pincode) {
    int tgx101Length = pincode != null && pincode.length() == PINCODE_MAX_SIZE ? PINCODE_MAX_SIZE : PINCODE_SIZE;
    // an emergency PIN of the old length can't be typed any more (the screen takes the PIN at the new length): it goes,
    // so the settings don't show an emergency code that would never work
    if (tgx101Length != tgx101PinLength() && Settings.instance().getInt(KEY_TGX101_EMERGENCY_MODE, MODE_NONE) == MODE_PINCODE) tgx101RemoveEmergency();
    Settings.instance().putInt(KEY_TGX101_PIN_LENGTH, tgx101Length);
    setPasscodeHash(MODE_PINCODE, pincode, 0);
  }

  public static boolean isValidPassword (String password) {
    return password != null && password.length() >= MIN_PASSWORD_SIZE;
  }

  public void setPassword (String password) {
    setPasscodeHash(MODE_PASSWORD, password,0 );
  }

  public void setGesture () {
    setPasscodeHash(MODE_GESTURE, "", 0);
  }

  public static boolean isValidPattern (String pattern) {
    return pattern != null && pattern.length() >= MIN_PATTERN_SIZE;
  }

  public void setPattern (String pattern) {
    int tgx101Length = pattern != null ? pattern.length() : 0;
    boolean tgx101WereSymbols = Settings.instance().getBoolean(KEY_TGX101_SYMBOLS, false);
    // signs are taken at the key's length: an emergency code of another length (or one drawn as a line) can't be entered
    if ((tgx101WereSymbols != tgx101PendingSymbols || (tgx101PendingSymbols && tgx101Length != tgx101SignsLength()))
      && Settings.instance().getInt(KEY_TGX101_EMERGENCY_MODE, MODE_NONE) == MODE_PATTERN) tgx101RemoveEmergency();
    Settings.instance().putBoolean(KEY_TGX101_SYMBOLS, tgx101PendingSymbols);
    Settings.instance().putInt(KEY_TGX101_SIGNS_LENGTH, tgx101Length);
    setPasscodeHash(MODE_PATTERN, pattern, 0);
  }

  public void setBiometrics (long biometricsId, boolean strong) {
    int newOptions = BitwiseUtils.optional(BIOMETRICS_OPTION_ONLY_STRONG, strong);
    setPasscodeHash(MODE_BIOMETRICS, String.valueOf(biometricsId), newOptions);
  }

  // TGx101 (4PDA 23.10 ausypher, user 2026-10-24 «экстренный пароль: ввод особого пароля в то же поле — полный выход из
  // аккаунта», as in NagramX / Nagram X Turbo): a second code of the same kind as the passcode; typed on the lock screen it
  // signs every account out and the lock opens on the sign-in screen. Kept as a hash beside the passcode («pc_» keys —
  // not in the settings copy)
  private static final String KEY_TGX101_EMERGENCY_MODE = "pc_tgx101_emergency_mode", KEY_TGX101_EMERGENCY_HASH = "pc_tgx101_emergency_hash";

  public boolean tgx101HasEmergency () {
    return isEnabled() && Settings.instance().getInt(KEY_TGX101_EMERGENCY_MODE, MODE_NONE) == mode && Settings.instance().getString(KEY_TGX101_EMERGENCY_HASH, null) != null;
  }

  /** false — the same as the passcode itself */
  public boolean tgx101SetEmergency (int mode, String code) {
    if (getPasscodeHashOld(code).equals(passcodeHash)) return false;
    Settings.instance().edit().putInt(KEY_TGX101_EMERGENCY_MODE, mode).putString(KEY_TGX101_EMERGENCY_HASH, getPasscodeHash(code)).apply();
    return true;
  }

  public void tgx101RemoveEmergency () {
    Settings.instance().edit().remove(KEY_TGX101_EMERGENCY_MODE).remove(KEY_TGX101_EMERGENCY_HASH).apply();
  }

  private boolean tgx101IsEmergency (int mode, String code) {
    if (code == null || !tgx101HasEmergency() || mode != this.mode) return false;
    return getPasscodeHash(code).equals(Settings.instance().getString(KEY_TGX101_EMERGENCY_HASH, null));
  }

  /** the emergency code: every account signs out, the lock opens */
  private boolean tgx101TryEmergency (int mode, String code) {
    if (!tgx101IsEmergency(mode, code)) return false;
    org.thunderdog.challegram.Tgx101Diag.mark("passcode: emergency code — signing every account out");
    for (org.thunderdog.challegram.telegram.TdlibAccount account : TdlibManager.instance()) {
      if (account.hasTdlib(false) && !account.isUnauthorized()) {
        account.tdlib().send(new org.drinkless.tdlib.TdApi.LogOut(), account.tdlib().typedOkHandler());
      }
    }
    setLocked(false);
    return true;
  }

  public boolean unlockByPassword (String password) {
    if (tgx101TryEmergency(MODE_PASSWORD, password)) return true;
    if (comparePassword(password)) {
      setLocked(false);
      return true;
    }
    return false;
  }

  public boolean unlockByPincode (String pincode) {
    if (tgx101TryEmergency(MODE_PINCODE, pincode)) return true;
    if (comparePincode(pincode)) {
      setLocked(false);
      return true;
    }
    return false;
  }

  public void unlock () {
    setLocked(false);
  }

  public boolean unlockByPattern (String pattern) {
    if (tgx101TryEmergency(MODE_PATTERN, pattern)) return true;
    if (comparePattern(pattern)) {
      setLocked(false);
      return true;
    }
    return false;
  }

  public boolean unlockByBiometrics (long biometricsId, boolean strong) {
    if (compareBiometrics(biometricsId, strong)) {
      setLocked(false);
      return true;
    }
    return false;
  }

  // Strings

  public CharSequence getModeName () { // Used in Settings screen
    if (mode == MODE_BIOMETRICS) {
      boolean isStrong = useStrongBiometrics();
      if (BiometricAuthentication.ONLY_FINGERPRINT) {
        return Lang.getString(R.string.PasscodeFingerprint);
      } else {
        return Lang.getString(isStrong ? R.string.PasscodeBiometricsStrong : R.string.PasscodeBiometricsWeak);
      }
    } else {
      return getModeName(mode);
    }
  }

  public static CharSequence getModeName (int mode) {
    switch (mode) {
      case MODE_NONE: return Lang.getString(R.string.PasscodeSettingDisabled);
      case MODE_PINCODE: return Lang.getString(R.string.PasscodePIN);
      case MODE_PASSWORD: return Lang.getString(R.string.login_Password);
      case MODE_PATTERN: return Lang.getString(R.string.PasscodePattern);
      case MODE_GESTURE: return Lang.getString(R.string.PasscodeGesture);
      case MODE_BIOMETRICS: {
        if (BiometricAuthentication.ONLY_FINGERPRINT) {
          return Lang.getString(R.string.PasscodeFingerprint);
        } else {
          return Lang.getString(R.string.PasscodeBiometrics);
        }
      }
    }
    return "ERROR";
  }

  public String[] getAutolockModeNames () { // Auto-Lock
    return new String[] {
      Lang.getString(R.string.AutoLockDisabled),
      Lang.plural(R.string.inXMinutes, 1),
      Lang.plural(R.string.inXMinutes, 5),
      Lang.plural(R.string.inXHours, 1),
      Lang.plural(R.string.inXHours, 5),
      Lang.getString(R.string.AutoLockInstant)
    };
  }

  public static String getActionName (int mode, int state, boolean useExtraData, int extraData) {
    switch (mode) {
      case MODE_PINCODE: {
        switch (state) {
          case STATE_UNLOCK: return Lang.getString(R.string.UnlockByPIN);
          case STATE_CHOOSE: return Lang.getString(R.string.ChooseYourPIN);
          case STATE_CONFIRM: return Lang.getString(R.string.ConfirmYourPIN);
        }
        return null;
      }
      case MODE_PASSWORD: {
        switch (state) {
          case STATE_UNLOCK: return Lang.getString(R.string.UnlockByPassword);
          case STATE_CHOOSE: return Lang.getString(R.string.ChooseYourPassword);
          case STATE_CONFIRM: return Lang.getString(R.string.ConfirmYourPassword);
        }
        return null;
      }
      case MODE_PATTERN: {
        switch (state) {
          case STATE_UNLOCK: return Lang.getString(R.string.UnlockByPattern);
          case STATE_CHOOSE: return Lang.getString(R.string.ChooseYourPattern);
          case STATE_CONFIRM: return Lang.getString(R.string.ConfirmYourPattern);
        }
        return null;
      }
      case MODE_GESTURE:  {
        switch (state) {
          case STATE_UNLOCK: return Lang.getString(R.string.UnlockByGesture);
          case STATE_CHOOSE: return Lang.getString(R.string.ChooseYourGesture);
          case STATE_CONFIRM: return Lang.getString(R.string.ConfirmYourGesture);
        }
        return null;
      }
      case MODE_BIOMETRICS: {
        boolean isStrong = BitwiseUtils.hasFlag(extraData, Passcode.BIOMETRICS_OPTION_ONLY_STRONG);
        if (BiometricAuthentication.ONLY_FINGERPRINT) {
          switch (state) {
            case STATE_UNLOCK:
              return Lang.getString(R.string.UnlockByFingerprint);
            case STATE_CHOOSE:
              return Lang.getString(isStrong || !useExtraData ? R.string.TouchYourSensor : R.string.TouchYourSensorWeak);
            case STATE_CONFIRM:
              return Lang.getString(isStrong || !useExtraData ? R.string.ConfirmYourFingerprint : R.string.ConfirmYourFingerprintWeak);
          }
        } else {
          switch (state) {
            case STATE_UNLOCK:
              return Lang.getString(R.string.UnlockByBiometrics);
            case STATE_CHOOSE:
              return Lang.getString(isStrong || !useExtraData ? R.string.UseBiometrics : R.string.UseBiometricsWeak);
            case STATE_CONFIRM:
              return Lang.getString(!useExtraData ? R.string.ConfirmYourBiometrics : isStrong ? R.string.ConfirmYourBiometricsStrong : R.string.ConfirmYourBiometricsWeak);
          }
        }
        return null;
      }
    }
    return null;
  }
}
