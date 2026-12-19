/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.thunderdog.challegram.ui;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * TGx101 (user 2026-12-17 «поиск сделать более умным… если пишу клд, то клод должен показать»): how well a chat's name
 * fits what was typed. The name and the query are both tried as typed, in the other keyboard layout (rkjl → клод) and
 * spelled in the other alphabet (klod → клод); ё is е. A word that starts with the query is best, then a name that has it
 * inside, then the query's letters in order inside one word with letters left out (клд → клод), the fewer left out the
 * better. 0: no fit.
 */
public final class Tgx101SmartMatch {
  private Tgx101SmartMatch () { }

  private static final String EN = "qwertyuiop[]asdfghjkl;'zxcvbnm,.`";
  private static final String RU = "йцукенгшщзхъфывапролджэячсмитьбюё";

  private static String layout (String s, String from, String to) {
    StringBuilder b = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      int k = from.indexOf(c);
      b.append(k >= 0 ? to.charAt(k) : c);
    }
    return b.toString();
  }

  private static final String[][] TRANSLIT = {
    {"shch", "щ"}, {"sch", "щ"}, {"yo", "ё"}, {"zh", "ж"}, {"kh", "х"}, {"ts", "ц"}, {"ch", "ч"}, {"sh", "ш"},
    {"yu", "ю"}, {"ya", "я"}, {"ju", "ю"}, {"ja", "я"}, {"ye", "е"},
    {"a", "а"}, {"b", "б"}, {"v", "в"}, {"w", "в"}, {"g", "г"}, {"d", "д"}, {"e", "е"}, {"z", "з"}, {"i", "и"}, {"j", "й"},
    {"y", "ы"}, {"k", "к"}, {"l", "л"}, {"m", "м"}, {"n", "н"}, {"o", "о"}, {"p", "п"}, {"r", "р"}, {"s", "с"}, {"t", "т"},
    {"u", "у"}, {"f", "ф"}, {"h", "х"}, {"c", "к"}, {"x", "кс"}, {"q", "к"}
  };

  /** latin letters → cyrillic sounds */
  static String toCyrillic (String s) {
    StringBuilder b = new StringBuilder(s.length());
    int i = 0;
    outer:
    while (i < s.length()) {
      for (String[] t : TRANSLIT) {
        if (s.startsWith(t[0], i)) {
          b.append(t[1]);
          i += t[0].length();
          continue outer;
        }
      }
      b.append(s.charAt(i++));
    }
    return b.toString();
  }

  private static final String RU_ABC = "абвгдеёжзийклмнопрстуфхцчшщъыьэюя";
  private static final String[] RU_LAT = {"a", "b", "v", "g", "d", "e", "e", "zh", "z", "i", "y", "k", "l", "m", "n", "o", "p", "r", "s", "t", "u", "f", "kh", "ts", "ch", "sh", "shch", "", "y", "", "e", "yu", "ya"};

  /** cyrillic → latin letters */
  static String toLatin (String s) {
    StringBuilder b = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      int k = RU_ABC.indexOf(c);
      b.append(k >= 0 ? RU_LAT[k] : String.valueOf(c));
    }
    return b.toString();
  }

  private static String norm (CharSequence s) {
    return s.toString().toLowerCase(Locale.ROOT).replace('ё', 'е');
  }

  /** the ways the typed text could have been meant */
  static List<String> queryVariants (String query) {
    String q = norm(query.trim());
    LinkedHashSet<String> set = new LinkedHashSet<>();
    if (q.isEmpty()) return new ArrayList<>(set);
    set.add(q);
    String ru = norm(layout(q, EN, RU));
    set.add(ru);
    String en = layout(q, RU, EN);
    set.add(en);
    if (q.matches(".*[a-z].*")) set.add(norm(toCyrillic(q)));
    if (q.matches(".*[а-я].*")) set.add(toLatin(q));
    return new ArrayList<>(set);
  }

  /** what to ask the server's own search with besides the query itself: the other layout and the other alphabet */
  public static List<String> serverVariants (String query) {
    List<String> list = queryVariants(query);
    if (list.isEmpty()) list.add(query.trim());
    return list.size() > 3 ? list.subList(0, 3) : list;
  }

  public static int score (CharSequence name, String query) {
    if (name == null) return 0;
    String n = norm(name);
    String nLat = toLatin(n);
    int best = 0;
    for (String q : queryVariants(query)) {
      best = Math.max(best, scoreOne(n, q));
      if (q.matches("[a-z0-9 ]+")) best = Math.max(best, scoreOne(nLat, q) - 1);
    }
    return best;
  }

  private static int scoreOne (String n, String q) {
    if (q.isEmpty()) return 0;
    if (n.startsWith(q)) return 1000;
    String[] words = n.split("[\\s\\-_.,()\\[\\]«»\"']+");
    for (String w : words) if (!w.isEmpty() && w.startsWith(q)) return 900;
    if (n.contains(q)) return 700;
    if (q.length() < 2) return 0;
    // the letters in order inside one word, the first letter starting it
    int best = 0;
    for (String w : words) {
      if (w.isEmpty() || w.charAt(0) != q.charAt(0)) continue;
      int i = 0, skipped = 0;
      for (int k = 0; k < w.length() && i < q.length(); k++) {
        if (w.charAt(k) == q.charAt(i)) i++;
        else skipped++;
      }
      if (i == q.length() && skipped <= Math.max(2, q.length())) {
        best = Math.max(best, 500 - skipped * 20);
      }
    }
    return best;
  }
}
