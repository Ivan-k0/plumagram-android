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
package org.thunderdog.challegram.util.text;

import org.drinkless.tdlib.TdApi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * TGx101 (user 2026-12-29 «все должно распознаваться при разных раскладах»): bank cards and phones however they are written.
 * TDLib knows no phones at all and only the plain space and hyphen inside a card; the rest is the server's, which misses
 * no-break spaces (numbers copied from banks and sites), dashes, brackets and local phones.
 */
public final class Tgx101Numbers {
  private Tgx101Numbers () { }

  public static final int CARD = 1, PHONE = 2;

  public static final class Found {
    public final int start, end, type;

    Found (int start, int end, int type) {
      this.start = start;
      this.end = end;
      this.type = type;
    }
  }

  // Looking for the numbers

  private static boolean isDigit (char c) {
    return c >= '0' && c <= '9';
  }

  /** what people and programs put between the digits of one number */
  private static boolean isGap (char c) {
    return c == ' ' || c == '\u00A0' || (c >= '\u2007' && c <= '\u2015') || c == '\u202F' || c == '\u2212' || c == '\u2060' || c == '\uFEFF'
      || (c >= '\u202A' && c <= '\u202E') || c == '-' || c == '(' || c == ')' || c == '.';
  }

  private static final int MAX_GAP = 4; // «) - »

  public static List<Found> find (String s) {
    List<Found> out = null;
    final int length = s.length();
    int i = 0;
    while (i < length) {
      if (!isDigit(s.charAt(i))) {
        i++;
        continue;
      }
      // a run: groups of digits with short gaps
      final int runStart = i;
      List<int[]> groups = new ArrayList<>();
      int end = i, digits = 0;
      boolean open = i > 0 && s.charAt(i - 1) == '(';
      while (true) {
        int from = end;
        while (end < length && isDigit(s.charAt(end))) end++;
        groups.add(new int[] {from, end});
        digits += end - from;
        int next = end;
        while (next < length && next - end < MAX_GAP && isGap(s.charAt(next))) next++;
        if (next == end || next >= length || !isDigit(s.charAt(next)) || endsItem(s, end, next, open)) break;
        open = s.charAt(next - 1) == '(';
        end = next;
      }
      i = end;
      if (digits >= 9 && startsClean(s, runStart)) {
        out = findInRun(s, groups, out);
      }
    }
    return out != null ? out : Collections.emptyList();
  }

  /** «6) 067…», «6. 067…», «…67. 050…»: a list's number or a sentence's end, not a gap inside a number */
  private static boolean endsItem (String s, int from, int to, boolean open) {
    for (int i = from; i < to; i++) {
      char c = s.charAt(i);
      if (c == ')' && !open) return true;
      if (c == '.' && i + 1 < to && s.charAt(i + 1) != '.') return true;
    }
    return false;
  }

  private static List<Found> findInRun (String s, List<int[]> groups, List<Found> out) {
    final int count = groups.size();
    int from = 0;
    while (from < count) {
      int found = -1;
      final int first = groups.get(from)[0];
      final boolean plus = from == 0 && first > 0 && s.charAt(first - 1) == '+';
      int type = 0;
      for (int to = Math.min(count, from + 10) - 1; to >= from; to--) { // the longest that fits
        if (to == count - 1 && !endsClean(s, groups.get(to)[1])) continue;
        type = typeOf(s, groups, from, to, plus);
        if (type != 0) {
          found = to;
          break;
        }
      }
      if (found == -1) {
        from++;
        continue;
      }
      int start = first;
      if (plus) start--;
      else if (start > 0 && s.charAt(start - 1) == '(' && s.indexOf(')', start) != -1 && s.indexOf(')', start) < groups.get(found)[1]) start--;
      if (out == null) out = new ArrayList<>();
      out.add(new Found(start, groups.get(found)[1], type));
      from = found + 1;
    }
    return out;
  }

  /** not a piece of a word, a link, a sum or an order's number */
  private static boolean startsClean (String s, int at) {
    int before = at - 1;
    if (before >= 0 && (s.charAt(before) == '+' || s.charAt(before) == '(')) before--;
    if (before >= 0 && s.charAt(before) == '+') before--; // «+(380)…»
    if (before < 0) return true;
    char c = s.charAt(before);
    if (Character.isLetterOrDigit(c)) return false;
    if ((c == '.' || c == ',' || c == '/') && before > 0 && isDigit(s.charAt(before - 1))) {
      int from = before; // «067…,050…» and «067…/050…» are two numbers, «0,67…» is one that isn't a phone
      while (from > 0 && isDigit(s.charAt(from - 1))) from--;
      return before - from >= 2 && c != '.';
    }
    return "_@#№$€£₴₽/=&-\u2212+*".indexOf(c) == -1;
  }

  private static boolean endsClean (String s, int at) {
    if (at >= s.length()) return true;
    char c = s.charAt(at);
    if (Character.isLetter(c) || "_@%$€£₴₽=*".indexOf(c) != -1) return false;
    if (c != ',' && c != ':' && c != '/') return true;
    int to = at + 1;
    while (to < s.length() && isDigit(s.charAt(to))) to++;
    return to == at + 1 || (c != ':' && to - at - 1 >= 3); // not «12/28», «12:30»; the next number may follow at once
  }

  private static int typeOf (String s, List<int[]> groups, int from, int to, boolean plus) {
    StringBuilder b = new StringBuilder(20);
    for (int i = from; i <= to; i++) {
      int[] g = groups.get(i);
      if (b.length() + g[1] - g[0] > 19) return 0;
      b.append(s, g[0], g[1]);
    }
    final boolean whole = from == 0 && to == groups.size() - 1;
    final String d = b.toString();
    if (!plus && isCard(d) && (whole || from == to || cardLayout(groups, from, to))) return CARD;
    // after other numbers («2 067 123 45 67») only the common local writing
    final boolean local = d.length() == 10 && d.charAt(0) == '0' && size(groups, from) == 3 && to - from >= 2 && to - from <= 3;
    if ((from == 0 || from == to || local) && isPhone(s, d, groups, from, to, plus)) return PHONE;
    return 0;
  }

  private static int size (List<int[]> groups, int i) {
    return groups.get(i)[1] - groups.get(i)[0];
  }

  /** 4-4-4-4, with a tail up to 3 more, or 4-6-4 and 4-6-5 */
  private static boolean cardLayout (List<int[]> groups, int from, int to) {
    final int count = to - from + 1;
    if (count == 3) return size(groups, from) == 4 && size(groups, from + 1) == 6 && size(groups, to) >= 4 && size(groups, to) <= 5;
    if (count < 4 || count > 5) return false;
    for (int i = 0; i < 4; i++) if (size(groups, from + i) != 4) return false;
    return count == 4 || size(groups, to) <= 3;
  }

  private static boolean sameDigit (String d) {
    for (int i = 1; i < d.length(); i++) if (d.charAt(i) != d.charAt(0)) return false;
    return true;
  }

  static boolean isCard (String d) {
    final int n = d.length();
    if (n < 13 || n > 19 || sameDigit(d)) return false;
    int sum = 0;
    for (int i = n - 1, k = 0; i >= 0; i--, k++) {
      int v = d.charAt(i) - '0';
      if (k % 2 == 1) v = v < 5 ? v * 2 : v * 2 - 9;
      sum += v;
    }
    if (sum % 10 != 0) return false;
    final int p2 = Integer.parseInt(d.substring(0, 2)), p4 = Integer.parseInt(d.substring(0, 4));
    if (p2 / 10 == 4) return n == 13 || n == 16 || n >= 18; // Visa
    if (p2 >= 51 && p2 <= 55 || p4 >= 2221 && p4 <= 2720 || p4 >= 2200 && p4 <= 2204) return n == 16; // Mastercard, Mir
    if (p2 == 34 || p2 == 37) return n == 15; // American Express
    if (p2 == 30 || p2 == 36 || p2 == 38) return n >= 14; // Diners
    if (p2 == 35 || p2 == 81 || p4 == 8600 || p4 == 9860 || p4 == 9792) return n >= 16; // JCB, UnionPay, Uzcard, Humo, Troy
    return p2 == 50 || p2 >= 56 && p2 <= 69; // Maestro, Discover, UnionPay
  }

  private static boolean isPhone (String s, String d, List<int[]> groups, int from, int to, boolean plus) {
    final int n = d.length(), count = to - from + 1;
    if (n < 9 || n > 15 || sameDigit(d)) return false;
    final char c0 = d.charAt(0), c1 = d.charAt(1);
    if (count >= 3 && size(groups, from) <= 2 && size(groups, from + 1) <= 2 && size(groups, from + 2) == 4) {
      String year = s.substring(groups.get(from + 2)[0], groups.get(from + 2)[0] + 2);
      if (!plus && (year.equals("19") || year.equals("20"))) return false; // 05.12.2026 14
    }
    if (count >= 3 && d.endsWith("000000") && size(groups, to) == 3) return false; // +10 000 000 000
    if (plus) {
      if (c0 == '0') return false;
      if (c0 == '1') return n == 11 && c1 >= '2'; // North America
      if (c0 == '7') return n == 11;
      return true;
    }
    if (d.startsWith("00")) return n >= 12 && d.charAt(2) != '0' && (d.charAt(2) != '1' || n == 13);
    if (d.startsWith("380") || d.startsWith("375")) return n == 12 && d.charAt(3) != '0';
    if (c0 == '8' && c1 == '0') return n == 11 && d.charAt(2) >= '3'; // 8 (067) …
    if (c0 == '7' || c0 == '8') return n == 11 && (c1 == '3' || c1 == '4' || c1 == '7' || c1 == '8' || c1 == '9');
    if (c0 == '0') return n == 10 && c1 >= '3' || n == 11 && c1 != '0' && c1 >= '1';
    if (n == 10 && count >= 3 && size(groups, from) == 3 && size(groups, from + 1) == 3) {
      if (count == 3) return c0 >= '2' && d.charAt(3) >= '2'; // (555) 234-5678
      return count == 4 && c0 == '9'; // 926 123-45-67
    }
    return false;
  }

  /** the number as programs take it: only the digits and the leading plus */
  public static String clean (String number) {
    StringBuilder b = new StringBuilder(number.length());
    for (int i = 0; i < number.length(); i++) {
      char c = number.charAt(i);
      if (isDigit(c) || c == '+' && b.length() == 0) b.append(c);
    }
    return b.toString();
  }

  // Adding them to what the server has marked

  private static boolean isStyle (TdApi.TextEntityType type) {
    switch (type.getConstructor()) {
      case TdApi.TextEntityTypeBold.CONSTRUCTOR:
      case TdApi.TextEntityTypeItalic.CONSTRUCTOR:
      case TdApi.TextEntityTypeUnderline.CONSTRUCTOR:
      case TdApi.TextEntityTypeStrikethrough.CONSTRUCTOR:
      case TdApi.TextEntityTypeSpoiler.CONSTRUCTOR:
        return true;
    }
    return false;
  }

  private static boolean isNumber (TdApi.TextEntityType type) {
    return type.getConstructor() == TdApi.TextEntityTypePhoneNumber.CONSTRUCTOR || type.getConstructor() == TdApi.TextEntityTypeBankCardNumber.CONSTRUCTOR;
  }

  private static boolean isQuote (TdApi.TextEntityType type) {
    return type.getConstructor() == TdApi.TextEntityTypeBlockQuote.CONSTRUCTOR || type.getConstructor() == TdApi.TextEntityTypeExpandableBlockQuote.CONSTRUCTOR;
  }

  /** the same array when there is nothing to add; the message's own text is never changed */
  public static TdApi.TextEntity[] with (String text, TdApi.TextEntity[] entities) {
    if (text == null || text.length() < 9) return entities;
    final List<Found> found = find(text);
    if (found.isEmpty()) return entities;
    List<TdApi.TextEntity> list = new ArrayList<>();
    if (entities != null) Collections.addAll(list, entities);
    boolean changed = false;
    for (Found f : found) {
      if (add(list, f)) changed = true;
    }
    if (!changed) return entities;
    Collections.sort(list, (a, b) -> {
      if (a.offset != b.offset) return a.offset < b.offset ? -1 : 1;
      if (a.length != b.length) return a.length > b.length ? -1 : 1;
      return (isNumber(a.type) ? 1 : 0) - (isNumber(b.type) ? 1 : 0); // the style is around the number
    });
    return list.toArray(new TdApi.TextEntity[0]);
  }

  private static boolean add (List<TdApi.TextEntity> list, Found f) {
    for (TdApi.TextEntity e : list) {
      final int start = e.offset, end = e.offset + e.length;
      if (end <= f.start || start >= f.end || isStyle(e.type)) continue;
      if (isQuote(e.type) && start <= f.start && end >= f.end) continue;
      if (isNumber(e.type) && start >= f.start && end <= f.end && e.length < f.end - f.start) continue; // only a piece was marked
      return false; // a link, a code, the same number already
    }
    for (int i = list.size() - 1; i >= 0; i--) {
      TdApi.TextEntity e = list.get(i);
      final int start = e.offset, end = e.offset + e.length;
      if (end <= f.start || start >= f.end) continue;
      if (isNumber(e.type)) {
        list.remove(i);
        continue;
      }
      if (start <= f.start && end >= f.end || start >= f.start && end <= f.end) continue;
      // a style that ends or begins inside the number is cut at its edge: marks may only nest
      final int cut = start < f.start ? f.start : f.end;
      list.set(i, new TdApi.TextEntity(start, cut - start, e.type));
      list.add(new TdApi.TextEntity(cut, end - cut, e.type));
    }
    list.add(new TdApi.TextEntity(f.start, f.end - f.start, f.type == CARD ? new TdApi.TextEntityTypeBankCardNumber() : new TdApi.TextEntityTypePhoneNumber()));
    return true;
  }
}
