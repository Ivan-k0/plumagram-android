/*
 * This file is a part of PlumaGram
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
package org.thunderdog.challegram.unsorted;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.channels.FileLock;

/**
 * TGx101 (2026-12-31): a phone that went off at once leaves a hole of zeros in the journal of the settings. LevelDB skips the
 * rest of such a block (32 KB) when it reads, yet goes on writing into it: whatever was set after that was gone at the next
 * start, again and again, until the block was full. The journal is led to the end of the block, new records start a new one.
 * Nothing that LevelDB can read is changed.
 */
final class Tgx101SettingsJournal {
  private Tgx101SettingsJournal () { }

  private static final int BLOCK = 32768, HEADER = 7;

  /** Before the database is opened. @return true — there was a hole */
  static boolean heal (File db) {
    File[] files = db.listFiles();
    if (files == null) return false;
    File journal = null;
    long last = -1;
    for (File file : files) {
      String name = file.getName();
      if (!name.endsWith(".log")) continue;
      try {
        long number = Long.parseLong(name.substring(0, name.length() - 4));
        if (number > last) { last = number; journal = file; }
      } catch (NumberFormatException ignored) { }
    }
    if (journal == null || journal.length() % BLOCK == 0) return false;
    RandomAccessFile lockFile = null, file = null;
    try {
      // the previous process may still be there, writing: LevelDB holds the same lock
      lockFile = new RandomAccessFile(new File(db, "LOCK"), "rw");
      FileLock lock = lockFile.getChannel().tryLock();
      if (lock == null) return false;
      file = new RandomAccessFile(journal, "rw");
      final long length = file.length();
      final long start = length - length % BLOCK;
      final byte[] block = new byte[(int) (length - start)];
      file.seek(start);
      file.readFully(block);
      if (isWhole(block)) return false;
      file.setLength(start + BLOCK);
      return true;
    } catch (Throwable ignored) {
      return false;
    } finally {
      close(file);
      close(lockFile); // releases the lock
    }
  }

  private static void close (RandomAccessFile file) {
    if (file != null) try { file.close(); } catch (Throwable ignored) { }
  }

  /** Records stand one after another up to the end: checksum (4), length (2), type (1), data */
  static boolean isWhole (byte[] block) {
    final int[] table = table();
    int at = 0;
    while (at < block.length) {
      if (BLOCK - at < HEADER) return true; // the block's tail, a record never starts here
      if (block.length - at < HEADER) return false;
      int length = (block[at + 4] & 0xff) | (block[at + 5] & 0xff) << 8;
      int type = block[at + 6];
      if (type < 1 || type > 4 || at + HEADER + length > block.length) return false;
      int masked = (block[at] & 0xff) | (block[at + 1] & 0xff) << 8 | (block[at + 2] & 0xff) << 16 | (block[at + 3] & 0xff) << 24;
      int rotated = masked - 0xa282ead8;
      if ((rotated >>> 17 | rotated << 15) != crc32c(table, block, at + 6, length + 1)) return false;
      at += HEADER + length;
    }
    return true;
  }

  private static int[] table () {
    int[] table = new int[256];
    for (int i = 0; i < 256; i++) {
      int c = i;
      for (int k = 0; k < 8; k++) c = (c & 1) != 0 ? c >>> 1 ^ 0x82f63b78 : c >>> 1;
      table[i] = c;
    }
    return table;
  }

  private static int crc32c (int[] table, byte[] data, int from, int count) {
    int crc = -1;
    for (int i = from; i < from + count; i++) crc = crc >>> 8 ^ table[(crc ^ data[i]) & 0xff];
    return ~crc;
  }
}
