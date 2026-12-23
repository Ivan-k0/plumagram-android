/*
 * TGx101: part of the PlumaGram mod of Telegram X. GPL v3, like the rest of the app.
 */
package org.thunderdog.challegram.widget;

import android.annotation.SuppressLint;
import android.text.Editable;
import android.text.TextUtils;
import android.text.style.ReplacementSpan;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;

import java.text.BreakIterator;

/**
 * ⌫ of the emoji panel, held (user 2026-12-22 «зажатие тоже срабатывало и убирало текст много за раз»): the letters run
 * by themselves, then whole words, until the finger is up or the field is empty. A tap stays the button's own.
 */
final class Tgx101HoldErase implements Runnable {
  interface Target {
    /** the field to erase in; null — the button is not ⌫ now */
    EditText field ();
  }

  private static final int LETTERS = 12;
  private static final long LETTER_MS = 55, WORD_MS = 120;
  private static final int LOOK_BACK = 200;

  private final View button;
  private final Target target;
  private int steps;
  private boolean running;

  private Tgx101HoldErase (View button, Target target) {
    this.button = button;
    this.target = target;
  }

  @SuppressLint("ClickableViewAccessibility")
  static void attach (View button, Target target) {
    Tgx101HoldErase erase = new Tgx101HoldErase(button, target);
    button.setOnLongClickListener(v -> erase.start());
    button.setOnTouchListener((v, e) -> {
      int action = e.getActionMasked();
      if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) erase.stop();
      return false;
    });
  }

  private boolean start () {
    if (target.field() == null) return false;
    stop();
    steps = 0;
    running = true;
    run();
    return true;
  }

  private void stop () {
    running = false;
    button.removeCallbacks(this);
  }

  @Override
  public void run () {
    if (!running) return;
    EditText field = button.isShown() && button.isPressed() ? target.field() : null;
    boolean words = steps++ >= LETTERS;
    if (field == null || !erase(field, words)) {
      stop();
      return;
    }
    button.postDelayed(this, words ? WORD_MS : LETTER_MS);
  }

  private static boolean erase (EditText field, boolean word) {
    Editable text = field.getText();
    if (text == null || text.length() == 0) return false;
    int start = Math.min(field.getSelectionStart(), field.getSelectionEnd());
    int end = Math.max(field.getSelectionStart(), field.getSelectionEnd());
    if (start < 0) start = end = text.length();
    if (start == end) {
      if (start == 0) return false;
      start = before(text, end, word);
    }
    text.delete(start, end);
    return true;
  }

  /** where the last letter (an emoji is one, whatever it is made of) or the last word with the spaces after it begins */
  private static int before (Editable text, int end, boolean word) {
    int from = Math.max(0, end - LOOK_BACK);
    String part = TextUtils.substring(text, from, end);
    BreakIterator parts = word ? BreakIterator.getWordInstance() : BreakIterator.getCharacterInstance();
    parts.setText(part);
    int to = parts.last();
    int at = parts.previous();
    while (word && at > 0 && part.substring(at, to).trim().isEmpty()) {
      to = at;
      at = parts.previous();
    }
    int start = from + Math.max(0, at);
    if (start > 0 && Character.isLowSurrogate(text.charAt(start)) && Character.isHighSurrogate(text.charAt(start - 1))) start--;
    // a custom emoji goes as a whole
    for (ReplacementSpan span : text.getSpans(start, end, ReplacementSpan.class)) {
      int spanStart = text.getSpanStart(span);
      if (spanStart >= 0 && text.getSpanEnd(span) > start) start = Math.min(start, spanStart);
    }
    return start;
  }
}
