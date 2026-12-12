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
 * TGx101: the JNI side of tinylid — spoken language identification (app/jni/third_party/tinylid, GPL-3.0), after the
 * reference's bridge (app/jni/tinylid_jni.c).
 */
public final class DictationLid {
  private DictationLid () { }

  static native long nativeLoad (byte[] model);
  static native void nativeFree (long model);
  static native String[] nativeLanguages (long model);
  static native boolean nativePredict (long model, byte[] pcm, int offset, int length, boolean exact, float[] probs);
  static native boolean nativeRestrict (long model, float[] probs, String langs);
}
