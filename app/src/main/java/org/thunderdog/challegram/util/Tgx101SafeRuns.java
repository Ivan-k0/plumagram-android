package org.thunderdog.challegram.util;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.Tgx101Diag;

import java.util.IdentityHashMap;

/**
 * TGx101 (crash logs: 2026-10-29, Moto Z2 Play, Android 9; 2026-12-25, Galaxy S9+, Android 15: «setSpan (5 … 11) ends
 * beyond length 6» in Editor$SuggestionsPopupWindow.updateSuggestions ← Editor.replace). The system's popup with spelling
 * suggestions keeps the misspelled word's bounds after it was closed; the text got shorter, a tap on an underlined word
 * opens the popup again and it reads the old bounds. All its frames are the system's, the same in every Android checked
 * (8.1, 10, 13, 15, 16), so the system's delayed runs on a field are wrapped: one failing is logged, the app lives on.
 *
 * Every text field posts through here: {@link #wrap} in post / postDelayed, {@link #unwrap} in removeCallbacks.
 */
public final class Tgx101SafeRuns {
  private final class Safe implements Runnable {
    final Runnable action;
    int pending;

    Safe (Runnable action) {
      this.action = action;
    }

    @Override
    public void run () {
      synchronized (runs) {
        pending--;
      }
      try {
        action.run();
      } catch (IndexOutOfBoundsException e) {
        Log.e("System text editor failed, ignored", e);
        Tgx101Diag.mark("input: the system's suggestions failed (" + e.getMessage() + "), ignored");
      } finally {
        // The Editor makes a new run for every tap: kept only while posted (the blinking cursor posts itself again)
        synchronized (runs) {
          if (pending <= 0 && runs.get(action) == this) {
            runs.remove(action);
          }
        }
      }
    }
  }

  private final IdentityHashMap<Runnable, Safe> runs = new IdentityHashMap<>();

  /** @return What to post instead of the action: one wrapper per action, so {@link #unwrap} finds it */
  public Runnable wrap (Runnable action) {
    if (action == null || action instanceof Safe || !action.getClass().getName().startsWith("android.widget.")) {
      return action;
    }
    synchronized (runs) {
      Safe safe = runs.get(action);
      if (safe == null) {
        runs.put(action, safe = new Safe(action));
      }
      safe.pending++;
      return safe;
    }
  }

  /** @return The posted wrapper of the action, to be removed from the queue too */
  public @Nullable Runnable unwrap (@Nullable Runnable action) {
    if (action == null) {
      return null;
    }
    synchronized (runs) {
      return runs.remove(action);
    }
  }
}
