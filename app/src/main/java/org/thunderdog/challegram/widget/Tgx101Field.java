package org.thunderdog.challegram.widget;

import android.content.Context;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

/** TGx101: the system's text field, typed in where it stands on a phone on its side too, see {@link org.thunderdog.challegram.v.EditText#tgx101InPlace} */
public class Tgx101Field extends android.widget.EditText {
  public Tgx101Field (Context context) {
    super(context);
  }

  private org.thunderdog.challegram.util.Tgx101SafeRuns tgx101SafeRuns; // made on demand: the system's constructor posts before fields are set

  private org.thunderdog.challegram.util.Tgx101SafeRuns tgx101SafeRuns () {
    if (tgx101SafeRuns == null) {
      tgx101SafeRuns = new org.thunderdog.challegram.util.Tgx101SafeRuns();
    }
    return tgx101SafeRuns;
  }

  @Override
  public boolean post (Runnable action) {
    return super.post(tgx101SafeRuns().wrap(action));
  }

  @Override
  public boolean postDelayed (Runnable action, long delayMillis) {
    return super.postDelayed(tgx101SafeRuns().wrap(action), delayMillis);
  }

  @Override
  public boolean removeCallbacks (Runnable action) {
    Runnable safe = tgx101SafeRuns().unwrap(action);
    boolean removed = super.removeCallbacks(action);
    if (safe != null) {
      removed |= super.removeCallbacks(safe);
    }
    return removed;
  }

  @Override
  public InputConnection onCreateInputConnection (EditorInfo outAttrs) {
    return org.thunderdog.challegram.v.EditText.tgx101InPlace(super.onCreateInputConnection(outAttrs), outAttrs);
  }

  private org.thunderdog.challegram.component.chat.Tgx101SelectionSwipe tgx101SelectionSwipe;

  @Override
  public boolean onTouchEvent (android.view.MotionEvent event) {
    if (tgx101SelectionSwipe == null) tgx101SelectionSwipe = new org.thunderdog.challegram.component.chat.Tgx101SelectionSwipe(this);
    android.view.MotionEvent toField = tgx101SelectionSwipe.filter(event);
    try {
      return super.onTouchEvent(toField);
    } finally {
      if (toField != event) toField.recycle();
    }
  }
}
