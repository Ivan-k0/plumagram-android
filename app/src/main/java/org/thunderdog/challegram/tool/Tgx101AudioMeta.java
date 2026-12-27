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
package org.thunderdog.challegram.tool;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.Locale;

/**
 * TGx101 (the group's request 2026-12-26: «mp3 == mpeg пишется», «X-FLAC», an m4a shown as «MP4», no bit depth): what a
 * song's file really is, for the player's «File details». Read from the file's own header in a few small reads — the same
 * on every Android, where the system's extractor gives no bit depth before 7 and doesn't know ALAC on many phones. A file
 * not downloaded yet is named by its MIME type
 */
public final class Tgx101AudioMeta {
  /** «FLAC», «M4A (ALAC)»… */
  public final String format;
  /** 16, 24, 32…; 0 — a format without one (MP3, AAC, Opus) */
  public final int bits;

  private Tgx101AudioMeta (String format, int bits) {
    this.format = format;
    this.bits = bits > 0 && bits <= 64 ? bits : 0;
  }

  /** null: not a file of a known kind. Reads the disk — not on the main thread */
  @Nullable
  public static Tgx101AudioMeta read (String path) {
    try (RandomAccessFile f = new RandomAccessFile(path, "r")) {
      return read(f);
    } catch (IOException | RuntimeException ignored) {
      return null;
    }
  }

  /** the name by the MIME type alone; null when it says nothing */
  @Nullable
  public static String formatOf (@Nullable String mimeType) {
    if (mimeType == null) return null;
    String type = mimeType.substring(mimeType.indexOf('/') + 1).toLowerCase(Locale.ROOT).trim();
    int params = type.indexOf(';');
    if (params != -1) type = type.substring(0, params).trim();
    if (type.startsWith("x-")) type = type.substring(2);
    if (type.startsWith("vnd.")) type = type.substring(4);
    switch (type) {
      case "": case "octet-stream": return null;
      case "mpeg": case "mpeg3": case "mpg": case "mp3": return "MP3";
      case "mp4": case "m4a": case "mp4a-latm": return "M4A";
      case "wave": case "wav": case "pn-wav": return "WAV";
      case "aacp": case "aac": case "aac-adts": return "AAC";
      case "ms-wma": return "WMA";
      case "monkeys-audio": return "APE";
      default: return type.toUpperCase(Locale.ROOT);
    }
  }

  @Nullable
  private static Tgx101AudioMeta read (RandomAccessFile f) throws IOException {
    final long length = f.length();
    long at = 0;
    byte[] b = head(f, 0, 64);
    // a tag may stand before anything: its size is 4 × 7 bits
    for (int i = 0; i < 4 && b.length >= 10 && is(b, 0, "ID3"); i++) {
      at += 10 + ((b[6] & 0x7f) << 21 | (b[7] & 0x7f) << 14 | (b[8] & 0x7f) << 7 | (b[9] & 0x7f)) + ((b[5] & 0x10) != 0 ? 10 : 0);
      b = head(f, at, 64);
    }
    if (is(b, 0, "fLaC")) {
      // the first block is STREAMINFO: 4 bytes of its header, then 18 bytes in, the bits per sample − 1 in 5 bits
      return b.length >= 22 && (b[4] & 0x7f) == 0 ? new Tgx101AudioMeta("FLAC", ((b[20] & 1) << 4 | (b[21] & 0xf0) >> 4) + 1) : new Tgx101AudioMeta("FLAC", 0);
    }
    if ((is(b, 0, "RIFF") || is(b, 0, "RF64")) && is(b, 8, "WAVE")) return new Tgx101AudioMeta("WAV", wavBits(f, at + 12, length));
    if (is(b, 0, "FORM") && (is(b, 8, "AIFF") || is(b, 8, "AIFC"))) return new Tgx101AudioMeta("AIFF", aiffBits(f, at + 12, length));
    if (is(b, 0, "OggS")) {
      if (b.length < 28) return new Tgx101AudioMeta("OGG", 0);
      int packet = 27 + (b[26] & 0xff); // after the page's table of segments
      byte[] p = head(f, at + packet, 32);
      if (is(p, 0, "OpusHead")) return new Tgx101AudioMeta("OGG (Opus)", 0);
      if (is(p, 1, "vorbis")) return new Tgx101AudioMeta("OGG (Vorbis)", 0);
      if (is(p, 1, "FLAC")) return new Tgx101AudioMeta("OGG (FLAC)", 0);
      return new Tgx101AudioMeta("OGG", 0);
    }
    if (is(b, 4, "ftyp")) return mp4(f, length);
    if (is(b, 0, "MAC ")) return new Tgx101AudioMeta("APE", 0);
    if (is(b, 0, "wvpk")) return new Tgx101AudioMeta("WavPack", 0);
    if (is(b, 0, "DSD ")) return new Tgx101AudioMeta("DSF", 1);
    if (b.length >= 2 && (b[0] & 0xff) == 0xff && (b[1] & 0xe0) == 0xe0) {
      switch ((b[1] >> 1) & 3) { // the layer
        case 0: return (b[1] & 0xf0) == 0xf0 ? new Tgx101AudioMeta("AAC", 0) : null;
        case 1: return new Tgx101AudioMeta("MP3", 0);
        case 2: return new Tgx101AudioMeta("MP2", 0);
      }
    }
    return null;
  }

  private static int wavBits (RandomAccessFile f, long at, long length) throws IOException {
    for (int i = 0; i < 64 && at + 8 <= length; i++) {
      byte[] b = head(f, at, 24);
      if (b.length < 8) return 0;
      if (is(b, 0, "fmt ")) return b.length >= 24 ? (b[22] & 0xff) | (b[23] & 0xff) << 8 : 0;
      long size = (b[4] & 0xffL) | (b[5] & 0xffL) << 8 | (b[6] & 0xffL) << 16 | (b[7] & 0xffL) << 24;
      at += 8 + size + (size & 1);
    }
    return 0;
  }

  private static int aiffBits (RandomAccessFile f, long at, long length) throws IOException {
    for (int i = 0; i < 64 && at + 8 <= length; i++) {
      byte[] b = head(f, at, 16);
      if (b.length < 8) return 0;
      if (is(b, 0, "COMM")) return b.length >= 16 ? u16(b, 14) : 0;
      long size = u32(b, 4);
      at += 8 + size + (size & 1);
    }
    return 0;
  }

  // moov → trak → mdia → minf → stbl → stsd: the first track whose entry is a sound's
  private static final String[] STSD = {"moov", "trak", "mdia", "minf", "stbl", "stsd"};

  private static Tgx101AudioMeta mp4 (RandomAccessFile f, long length) throws IOException {
    Tgx101AudioMeta m = mp4(f, 0, length, 0);
    return m != null ? m : new Tgx101AudioMeta("M4A", 0);
  }

  @Nullable
  private static Tgx101AudioMeta mp4 (RandomAccessFile f, long at, long to, int depth) throws IOException {
    for (int i = 0; i < 1024 && at + 8 <= to; i++) {
      byte[] b = head(f, at, 16);
      if (b.length < 8) return null;
      long size = u32(b, 0), header = 8;
      if (size == 1 && b.length == 16) {
        size = u32(b, 8) << 32 | u32(b, 12);
        header = 16;
      } else if (size == 0) {
        size = to - at;
      }
      if (size < header || size > to - at) return null;
      if (is(b, 4, STSD[depth])) {
        Tgx101AudioMeta m = depth == STSD.length - 1 ? entry(head(f, at + header + 8, 160)) : mp4(f, at + header, at + size, depth + 1);
        if (m != null) return m;
      }
      at += size;
    }
    return null;
  }

  @Nullable
  private static Tgx101AudioMeta entry (byte[] b) {
    if (b.length < 36) return null;
    if (is(b, 4, "mp4a")) return new Tgx101AudioMeta("M4A (AAC)", 0);
    if (is(b, 4, "alac")) {
      // its own box follows the common part (longer in a QuickTime file): size, name, flags, frame length, version, bits
      for (int at = 36; at + 18 <= b.length && at <= 72; at += 4) {
        long size = u32(b, at); // a QuickTime file also names the codec in a box before it
        if (is(b, at + 4, "alac") && size >= 36 && size < 256) return new Tgx101AudioMeta("M4A (ALAC)", b[at + 17] & 0xff);
      }
      return new Tgx101AudioMeta("M4A (ALAC)", 0);
    }
    if (is(b, 4, "fLaC")) return new Tgx101AudioMeta("M4A (FLAC)", u16(b, 26));
    if (is(b, 4, "Opus")) return new Tgx101AudioMeta("M4A (Opus)", 0);
    if (is(b, 4, "ac-3")) return new Tgx101AudioMeta("M4A (AC-3)", 0);
    if (is(b, 4, "ec-3")) return new Tgx101AudioMeta("M4A (E-AC-3)", 0);
    if (is(b, 4, ".mp3")) return new Tgx101AudioMeta("M4A (MP3)", 0);
    return null; // a cover's or a video's track: the next one
  }

  private static byte[] head (RandomAccessFile f, long at, int count) throws IOException {
    long left = f.length() - at;
    if (at < 0 || left <= 0) return new byte[0];
    byte[] b = new byte[(int) Math.min(count, left)];
    f.seek(at);
    f.readFully(b);
    return b;
  }

  private static boolean is (byte[] b, int at, String name) {
    if (at + name.length() > b.length) return false;
    for (int i = 0; i < name.length(); i++) {
      if (b[at + i] != (byte) name.charAt(i)) return false;
    }
    return true;
  }

  private static int u16 (byte[] b, int at) {
    return (b[at] & 0xff) << 8 | (b[at + 1] & 0xff);
  }

  private static long u32 (byte[] b, int at) {
    return (long) u16(b, at) << 16 | u16(b, at + 2);
  }
}
