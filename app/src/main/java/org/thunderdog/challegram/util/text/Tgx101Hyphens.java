package org.thunderdog.challegram.util.text;

/**
 * TGx101: where a word may be cut when it is wider than the line. A cut stands before a consonant with a vowel after it
 * («фран-ков-ской»), at least two letters stay on each side with a vowel in each — so «й», «ь», «ъ» never start a line.
 * Only words of Cyrillic or Latin letters: a number, an address or a key is not a word.
 */
final class Tgx101Hyphens {
  private Tgx101Hyphens () { }

  private static final String VOWELS = "аеёиоуыэюяіїєўaeiouyàáâãäåæèéêëìíîïòóôõöøùúûüýœąęőűů";

  private static boolean isLetter (char c) {
    return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= 0xc0 && c <= 0x24f && c != 0xd7 && c != 0xf7) || (c >= 0x400 && c <= 0x4ff && Character.isLetter(c));
  }

  private static boolean isVowel (char c) {
    return VOWELS.indexOf(Character.toLowerCase(c)) != -1;
  }

  /** @return the last cut in (start, limit], or -1 */
  static int cutBefore (String in, int start, int limit) {
    final int length = in.length();
    if (limit <= start || limit >= length) return cutBeforeEnd(in, start, Math.min(limit, length - 1));
    return cutBeforeEnd(in, start, limit);
  }

  private static int cutBeforeEnd (String in, int start, int limit) {
    while (limit > start && !isLetter(in.charAt(limit))) limit--; // the comma after the word didn't fit
    if (limit <= start) return -1;
    int wordStart = limit, wordEnd = limit + 1;
    while (wordStart > 0 && isLetter(in.charAt(wordStart - 1))) wordStart--;
    while (wordEnd < in.length() && isLetter(in.charAt(wordEnd))) wordEnd++;
    if (glued(in, wordStart - 1) || glued(in, wordEnd)) return -1;
    for (int cut = Math.min(limit, wordEnd - 2); cut > start && cut >= wordStart + 2; cut--) {
      if (isCut(in, wordStart, cut)) return cut;
    }
    return -1;
  }

  /** a digit or a sign of an address right by the letters: not a plain word */
  private static boolean glued (String in, int index) {
    if (index < 0 || index >= in.length()) return false;
    char c = in.charAt(index);
    return Character.isDigit(c) || c == '_' || c == '@' || c == '/' || c == '#' || c == '=' || c == '&' || c == '\\';
  }

  private static boolean isPair (char first, char second) {
    return "бвгдзкпстфхbcdfgkpt".indexOf(Character.toLowerCase(first)) != -1 && "рлвrl".indexOf(Character.toLowerCase(second)) != -1
      && Character.toLowerCase(first) != Character.toLowerCase(second);
  }

  private static boolean isCut (String in, int wordStart, int cut) {
    char next = in.charAt(cut);
    if (isVowel(next) || "ьъй".indexOf(Character.toLowerCase(next)) != -1) return false;
    char previous = Character.toLowerCase(in.charAt(cut - 1));
    if (isPair(next, in.charAt(cut + 1))) { // «тво», «пра» start a syllable together
      if (cut + 2 >= in.length() || !isVowel(in.charAt(cut + 2))) return false;
    } else if (!isVowel(in.charAt(cut + 1)) || isPair(previous, next)) {
      return false;
    }
    if (Character.toLowerCase(next) == 'h' && "tscpwg".indexOf(previous) != -1) return false; // th, sh, ch…
    for (int i = wordStart; i < cut; i++) {
      if (isVowel(in.charAt(i))) return true;
    }
    return false;
  }
}
