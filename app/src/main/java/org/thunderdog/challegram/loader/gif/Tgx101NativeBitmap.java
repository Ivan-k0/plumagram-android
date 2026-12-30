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
 * File created on 29/12/2026
 */
package org.thunderdog.challegram.loader.gif;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;

import org.thunderdog.challegram.N;

import java.io.ByteArrayOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * TGx101 (a Lenovo S820, Android 4.2, «Quick reaction» stood 5 s): pictures for animation frames outside the Java heap.
 * Before Android 5 a bitmap's pixels lie in that heap, and it grows by just the size asked for: nearly every new frame made
 * a full collection, which stops all threads for ~0.1 s — 55 of them while one screen opened. A picture decoded as
 * «purgeable» has its pixels in shared memory instead; locked once and never unlocked, they are not taken away.
 */
final class Tgx101NativeBitmap {
  private static final boolean NEEDED = Build.VERSION.SDK_INT < 21;
  /** each larger one holds a file descriptor, a process has 1024 of them */
  private static final int MAX_COUNT = 320;
  private static final int MAX_EMPTY = 12;

  private static final AtomicInteger count = new AtomicInteger();
  private static final Map<Long, byte[]> empty = new LinkedHashMap<Long, byte[]>(MAX_EMPTY, .75f, true) {
    @Override
    protected boolean removeEldestEntry (Map.Entry<Long, byte[]> eldest) {
      return size() > MAX_EMPTY;
    }
  };

  private Tgx101NativeBitmap () { }

  /** an empty ARGB_8888 picture, or null when an ordinary one has to do; {@link #released()} once it is recycled */
  static Bitmap create (int width, int height) {
    if (!NEEDED || width <= 0 || height <= 0) return null;
    if (count.incrementAndGet() > MAX_COUNT) {
      count.decrementAndGet();
      return null;
    }
    Bitmap bitmap = null;
    try {
      byte[] png = emptyPng(width, height);
      BitmapFactory.Options opts = new BitmapFactory.Options();
      opts.inPurgeable = true;
      opts.inMutable = true;
      opts.inScaled = false;
      opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
      bitmap = BitmapFactory.decodeByteArray(png, 0, png.length, opts);
      if (bitmap != null && bitmap.getWidth() == width && bitmap.getHeight() == height && bitmap.hasAlpha()
        && bitmap.getConfig() == Bitmap.Config.ARGB_8888 && N.pinBitmap(bitmap) == 1) {
        return bitmap;
      }
    } catch (Throwable ignored) { }
    if (bitmap != null) bitmap.recycle();
    count.decrementAndGet();
    return null;
  }

  static void released () {
    count.decrementAndGet();
  }

  private static byte[] emptyPng (int width, int height) {
    long key = ((long) width << 32) | height;
    synchronized (empty) {
      byte[] png = empty.get(key);
      if (png == null) {
        png = makeEmptyPng(width, height);
        empty.put(key, png);
      }
      return png;
    }
  }

  private static byte[] makeEmptyPng (int width, int height) {
    ByteArrayOutputStream out = new ByteArrayOutputStream(512);
    byte[] signature = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'};
    out.write(signature, 0, signature.length);
    byte[] header = new byte[13];
    putInt(header, 0, width);
    putInt(header, 4, height);
    header[8] = 8; // bits per channel
    header[9] = 6; // RGBA
    chunk(out, "IHDR", header);
    Deflater deflater = new Deflater();
    try {
      ByteArrayOutputStream packed = new ByteArrayOutputStream(256);
      byte[] row = new byte[1 + width * 4]; // «no filter» and transparent pixels: zeros
      byte[] buffer = new byte[256];
      for (int y = 0; y < height; y++) {
        deflater.setInput(row);
        while (!deflater.needsInput()) {
          packed.write(buffer, 0, deflater.deflate(buffer));
        }
      }
      deflater.finish();
      while (!deflater.finished()) {
        packed.write(buffer, 0, deflater.deflate(buffer));
      }
      chunk(out, "IDAT", packed.toByteArray());
    } finally {
      deflater.end();
    }
    chunk(out, "IEND", new byte[0]);
    return out.toByteArray();
  }

  private static void chunk (ByteArrayOutputStream out, String type, byte[] data) {
    byte[] number = new byte[4];
    putInt(number, 0, data.length);
    out.write(number, 0, 4);
    byte[] name = {(byte) type.charAt(0), (byte) type.charAt(1), (byte) type.charAt(2), (byte) type.charAt(3)};
    out.write(name, 0, 4);
    out.write(data, 0, data.length);
    CRC32 crc = new CRC32();
    crc.update(name, 0, name.length);
    crc.update(data, 0, data.length);
    putInt(number, 0, (int) crc.getValue());
    out.write(number, 0, 4);
  }

  private static void putInt (byte[] to, int at, int value) {
    to[at] = (byte) (value >>> 24);
    to[at + 1] = (byte) (value >>> 16);
    to[at + 2] = (byte) (value >>> 8);
    to[at + 3] = (byte) value;
  }
}
