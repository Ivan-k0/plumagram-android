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
 * File created on 28/11/2026
 */

package org.thunderdog.challegram.util.text.quotes;

import android.text.DynamicLayout;
import android.text.Editable;
import android.text.NoCopySpan;
import android.text.SpanWatcher;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.SuggestionSpan;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.lang.reflect.Array;
import java.util.ArrayList;

/** Layouts and views don't hear of moves of code block spans, each would redo the whole block */
public final class CodeBlockEditable extends SpannableStringBuilder {
  /** @param onStaleMark Runs when a spelling mark past the text's end is dropped: the field must let go of its layout */
  public static Editable.Factory newFactory (Runnable onStaleMark) {
    return new Editable.Factory() {
      @Override
      public Editable newEditable (CharSequence source) {
        return new CodeBlockEditable(source, onStaleMark);
      }
    };
  }

  private final Runnable onStaleMark;

  private @Nullable ArrayList<Watcher> watchers;
  private boolean isMovingSpans;

  private CodeBlockEditable (CharSequence text, Runnable onStaleMark) {
    super(text);
    this.onStaleMark = onStaleMark;
    setSpan(new EditEnd(), 0, length(), Spanned.SPAN_INCLUSIVE_INCLUSIVE);
  }

  private static boolean isWrappedClass (Class<?> kind) {
    // Runs for each span set or looked up: the cheap checks first
    if (kind.isInterface() || !SpanWatcher.class.isAssignableFrom(kind)) {
      return false;
    }
    final Class<?> enclosingClass = kind.getEnclosingClass();
    return enclosingClass == DynamicLayout.class || enclosingClass == TextView.class;
  }

  @Nullable
  private Watcher findWatcher (@Nullable Object span) {
    // TGx101 (4PDA crash 2026-12-16, TCL 5015D, Android 5.1, twice): closing the spelling suggestions Android 5 calls
    // removeSpan(null) — span.getClass() threw and the app went down
    if (span != null && watchers != null && isWrappedClass(span.getClass())) {
      for (Watcher watcher : watchers) {
        if (watcher.watcher == span) {
          return watcher;
        }
      }
    }
    return null;
  }

  private Object toSpan (Object what) {
    final Watcher watcher = findWatcher(what);
    return watcher != null ? watcher : what;
  }

  static boolean isSpellCheckMark (Object span) {
    return span instanceof SuggestionSpan && (((SuggestionSpan) span).getFlags() &
      (SuggestionSpan.FLAG_MISSPELLED | SuggestionSpan.FLAG_GRAMMAR_ERROR)) != 0;
  }

  private boolean isInCodeBlock (int start, int end) {
    for (CodeBlockSpan block : super.getSpans(start, end, CodeBlockSpan.class)) {
      if (super.getSpanStart(block) < end && super.getSpanEnd(block) > start) {
        return true;
      }
    }
    return false;
  }

  @Override
  public void setSpan (Object what, int start, int end, int flags) {
    // TGx101 (crash 2026-12-20, Moto Z2 Play, Android 9: «setSpan (209 ... 215) ends beyond length 161» from
    // SpellChecker.createMisspelledSuggestionSpan): a sentence's spelling result came back after the text was cut short —
    // Android adds its offsets to the old start without checking; a stale mark is dropped, as the checker redoes the text
    if (what instanceof SuggestionSpan && (start < 0 || end > length() || start > end)) {
      // The same phone again, 2026-12-24 («measureLimit (26) is out of start (0) and limit (18) bounds»): right after this
      // call Android redraws the range by the same stale offsets. Without a layout it redraws the whole field instead
      if (onStaleMark != null) { // null inside super(text), which copies the spans
        onStaleMark.run();
      }
      return;
    }
    if (isSpellCheckMark(what) && isInCodeBlock(start, end)) {
      // Code isn't spell checked: its names would be underlined
      return;
    }
    if (what != null && isWrappedClass(what.getClass())) {
      Watcher watcher = findWatcher(what);
      if (watcher == null) {
        if (watchers == null) {
          watchers = new ArrayList<>();
        }
        watcher = new Watcher(what);
        watchers.add(watcher);
      }
      what = watcher;
    }
    super.setSpan(what, start, end, flags);
  }

  @Override
  public void removeSpan (Object what) {
    final Watcher watcher = findWatcher(what);
    if (watcher != null) {
      watchers.remove(watcher);
      what = watcher;
    }
    super.removeSpan(what);
  }

  @Override
  public int getSpanStart (Object what) {
    return super.getSpanStart(toSpan(what));
  }

  @Override
  public int getSpanEnd (Object what) {
    return super.getSpanEnd(toSpan(what));
  }

  @Override
  public int getSpanFlags (Object what) {
    return super.getSpanFlags(toSpan(what));
  }

  @Override
  @SuppressWarnings("unchecked")
  public <T> T[] getSpans (int queryStart, int queryEnd, Class<T> kind) {
    if (kind != null && isWrappedClass(kind)) {
      final ArrayList<T> result = new ArrayList<>();
      for (Watcher watcher : super.getSpans(queryStart, queryEnd, Watcher.class)) {
        if (kind.isInstance(watcher.watcher)) {
          result.add((T) watcher.watcher);
        }
      }
      return result.toArray((T[]) Array.newInstance(kind, result.size()));
    }
    return super.getSpans(queryStart, queryEnd, kind);
  }

  @Override
  public SpannableStringBuilder replace (
    int start,
    int end,
    CharSequence tb,
    int tbstart,
    int tbend
  ) {
    final boolean wasMovingSpans = isMovingSpans;
    isMovingSpans = false;
    try {
      return super.replace(start, end, tb, tbstart, tbend);
    } finally {
      isMovingSpans = wasMovingSpans;
    }
  }

  private final class EditEnd implements TextWatcher, NoCopySpan {
    @Override
    public void beforeTextChanged (CharSequence s, int start, int count, int after) { }

    @Override
    public void onTextChanged (CharSequence s, int start, int before, int count) { }

    @Override
    public void afterTextChanged (Editable s) {
      // The last text watcher, as its priority is the lowest: span watchers come after it
      isMovingSpans = true;
    }
  }

  private final class Watcher implements TextWatcher, SpanWatcher, NoCopySpan {
    final Object watcher;

    Watcher (Object watcher) {
      this.watcher = watcher;
    }

    @Override
    public void beforeTextChanged (CharSequence s, int start, int count, int after) {
      if (watcher instanceof TextWatcher) {
        ((TextWatcher) watcher).beforeTextChanged(s, start, count, after);
      }
    }

    @Override
    public void onTextChanged (CharSequence s, int start, int before, int count) {
      if (watcher instanceof TextWatcher) {
        ((TextWatcher) watcher).onTextChanged(s, start, before, count);
      }
    }

    @Override
    public void afterTextChanged (Editable s) {
      if (watcher instanceof TextWatcher) {
        ((TextWatcher) watcher).afterTextChanged(s);
      }
    }

    @Override
    public void onSpanAdded (Spannable text, Object what, int start, int end) {
      ((SpanWatcher) watcher).onSpanAdded(text, what, start, end);
    }

    @Override
    public void onSpanRemoved (Spannable text, Object what, int start, int end) {
      ((SpanWatcher) watcher).onSpanRemoved(text, what, start, end);
    }

    @Override
    public void onSpanChanged (
      Spannable text,
      Object what,
      int ostart,
      int oend,
      int nstart,
      int nend
    ) {
      if (isMovingSpans && CodeBlockSpan.isMovedWithText(what)) {
        return;
      }
      ((SpanWatcher) watcher).onSpanChanged(text, what, ostart, oend, nstart, nend);
    }
  }
}
