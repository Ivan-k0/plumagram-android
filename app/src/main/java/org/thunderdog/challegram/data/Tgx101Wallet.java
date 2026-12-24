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
package org.thunderdog.challegram.data;

import java.security.MessageDigest;
import java.util.Arrays;

/**
 * TGx101 (user 2026-12-24 «давай сделаем кошелёк»): where USDT for the app's development goes. An address comes only from
 * the user and is compared by them on the screen before a release; while it is empty, or its own checksum doesn't match
 * (a mistyped letter would send somebody's money nowhere), the wallet isn't shown at all.
 */
public final class Tgx101Wallet {
  private Tgx101Wallet () { }

  private static final String TON_ADDRESS = "UQAguCCPyax1c6tD7_bXgI8_-mjb8yeqkugJF1MiQ3yILlha" /* sent by the user 2026-12-24 13:57 */, TRC20_ADDRESS = "";
  /** who gets «I have supported», a username without @; empty — no such button */
  public static final String CONTACT = "";

  public static String ton () {
    return isTon(TON_ADDRESS) ? TON_ADDRESS : null;
  }

  public static String trc20 () {
    return isTron(TRC20_ADDRESS) ? TRC20_ADDRESS : null;
  }

  /** 48 letters of base64: a flag, the workchain, the account and CRC16 of them all; an address of the test network is refused */
  static boolean isTon (String address) {
    if (address.length() != 48) return false;
    String letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    byte[] data = new byte[36];
    for (int i = 0, at = 0; i < 48; i += 4) {
      int value = 0;
      for (int j = 0; j < 4; j++) {
        int digit = letters.indexOf(address.charAt(i + j) == '-' ? '+' : address.charAt(i + j) == '_' ? '/' : address.charAt(i + j));
        if (digit < 0) return false;
        value = value << 6 | digit;
      }
      data[at++] = (byte) (value >> 16);
      data[at++] = (byte) (value >> 8);
      data[at++] = (byte) value;
    }
    if (data[0] != 0x11 && data[0] != 0x51) return false;
    int crc = 0;
    for (int i = 0; i < 34; i++) {
      crc ^= (data[i] & 0xff) << 8;
      for (int bit = 0; bit < 8; bit++) crc = (crc & 0x8000) != 0 ? (crc << 1 ^ 0x1021) & 0xffff : crc << 1 & 0xffff;
    }
    return crc == ((data[34] & 0xff) << 8 | (data[35] & 0xff));
  }

  /** base58: 0x41, the account and the first four bytes of a double SHA-256 of them */
  static boolean isTron (String address) {
    if (address.length() != 34 || address.charAt(0) != 'T') return false;
    String letters = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    byte[] data = new byte[25];
    for (int i = 0; i < address.length(); i++) {
      int carry = letters.indexOf(address.charAt(i));
      if (carry < 0) return false;
      for (int j = data.length - 1; j >= 0; j--) {
        carry += (data[j] & 0xff) * 58;
        data[j] = (byte) carry;
        carry >>= 8;
      }
      if (carry != 0) return false;
    }
    if (data[0] != 0x41) return false;
    try {
      MessageDigest sha = MessageDigest.getInstance("SHA-256");
      byte[] hash = sha.digest(sha.digest(Arrays.copyOf(data, 21)));
      return Arrays.equals(Arrays.copyOf(hash, 4), Arrays.copyOfRange(data, 21, 25));
    } catch (Exception e) {
      return false;
    }
  }
}
