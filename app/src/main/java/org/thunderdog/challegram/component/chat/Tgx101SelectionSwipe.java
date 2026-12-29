package org.thunderdog.challegram.component.chat;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.TextView;

/**
 * TGx101 (user 2026-12-29 «свайпаешь текст внутри по выделению — тоже не должно оно спадать»): since Android 11 a finger moving
 * sideways over a text field drags the cursor, which throws the selection away. With words selected a swipe only scrolls the
 * text: the field is told of its way up and down, not sideways. A long press, the handles and a tap are as they were.
 */
public final class Tgx101SelectionSwipe {
  private final TextView field;
  private float downX, downY;
  private int downStart, downEnd;
  private boolean watching, swiping;

  public Tgx101SelectionSwipe (TextView field) {
    this.field = field;
  }

  /** The event to give to the field: the same one, or a copy, which the caller recycles */
  public MotionEvent filter (MotionEvent e) {
    int action = e.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      downX = e.getX();
      downY = e.getY();
      downStart = field.getSelectionStart();
      downEnd = field.getSelectionEnd();
      watching = downStart != downEnd && field.getMaxLines() != 1; // a line scrolls sideways itself
      swiping = false;
      return e;
    }
    if (watching && !swiping && action == MotionEvent.ACTION_MOVE && Math.hypot(e.getX() - downX, e.getY() - downY) > ViewConfiguration.get(field.getContext()).getScaledTouchSlop()) {
      watching = false;
      swiping = e.getEventTime() - e.getDownTime() < ViewConfiguration.getLongPressTimeout() && field.getSelectionStart() == downStart && field.getSelectionEnd() == downEnd;
      if (swiping) field.cancelLongPress(); // the finger seems to stand still to the field
    }
    if (!swiping) return e;
    MotionEvent copy = MotionEvent.obtain(e);
    copy.offsetLocation(downX - e.getX(), 0);
    if (action == MotionEvent.ACTION_UP) copy.setAction(MotionEvent.ACTION_CANCEL); // no cursor where the finger was lifted
    return copy;
  }
}
