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
package org.thunderdog.challegram.dictation;

/**
 * TGx101 (user 2026-12-11 «перенести их языки по 35 мегабайт… делать так, как у них»): the JNI side of tinyasr — the
 * reference's on-device speech recognition (app/jni/third_party/tinyasr, GPL-3.0), linked into tgxjni from
 * app/jni/tgx101-rust. The names and signatures are the reference's bridge (app/jni/tinyasr_jni.c). Not in the Android 4
 * build: {@link #isAvailable} is false there.
 */
public final class DictationAsr {
  private DictationAsr () { }

  private static int available = -1;

  /** The library is in this build (it isn't in the Android 4 one). */
  public static synchronized boolean isAvailable () {
    if (available == -1) {
      try {
        available = nativeVersion() > 0 ? 1 : 0;
      } catch (Throwable t) { // UnsatisfiedLinkError
        available = 0;
      }
    }
    return available == 1;
  }

  /** The library's version: what the server's model list is asked for. */
  public static int version () {
    return isAvailable() ? nativeVersion() : 0;
  }

  static native void nativePinFast ();
  static native long nativeLoad (String asrPath, String vadPath, String paraPath);
  static native void nativeFree (long models);
  static native int nativeVersion ();
  static native String[] nativeLangs (long models);
  static native long nativeSessionNew (long models, String langs, String startLang, int beam, boolean lowCpu);
  static native String nativeSessionPush (long session, byte[] pcm, int offset, int length);
  static native String nativeSessionFinish (long session);
  static native void nativeSessionFree (long session);
  static native float[] nativeDecode (String oggPath, int[] err);
  static native long nativeFileNew (long models, float[] pcm, String langs, int beam);
  static native String nativeFileNext (long file);
  static native String nativeFileLang (long file);
  static native void nativeFileFree (long file);
}
