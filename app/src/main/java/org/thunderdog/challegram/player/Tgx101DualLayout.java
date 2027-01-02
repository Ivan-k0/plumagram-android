package org.thunderdog.challegram.player;

import android.os.SystemClock;

/**
 * TGx101 (user 2027-01-02, mockup «Двойной кружок», variant А): how a round shot with both cameras is laid out — one camera
 * fills the circle, the other one is in a small window inside it. The screen moves the window and changes the cameras over,
 * the drawing threads only read. Places are shares of the circle's radius from its middle, y goes up.
 */
public final class Tgx101DualLayout {
  static final float RADIUS = .29f;
  static final long SWAP_MS = 380, SHOW_MS = 220;
  private static final float EDGE = .05f; // kept free between the window and the circle's edge

  private static float lastX = .46f, lastY = .46f; // the next round starts with the window where it was left

  volatile float x = lastX, y = lastY;
  volatile boolean swapped; // the camera the round was started with is in the window
  volatile long swapAt, shownAt;

  /** the second camera has given its picture */
  public boolean isReady () {
    return shownAt != 0;
  }

  public boolean isSwapped () {
    return swapped;
  }

  /** {@code slop}: how far from the window's edge a finger still counts */
  public boolean isAt (float px, float py, float slop) {
    return isReady() && Math.hypot(px - x, py - y) <= RADIUS + slop;
  }

  public float x () {
    return x;
  }

  public float y () {
    return y;
  }

  public void move (float px, float py) {
    final float most = 1f - RADIUS - EDGE;
    final float far = (float) Math.hypot(px, py);
    if (far > most) {
      px *= most / far;
      py *= most / far;
    }
    lastX = x = px;
    lastY = y = py;
  }

  /** false: too early, the second camera has no picture yet or the last change is still on its way */
  public boolean swap () {
    final long now = SystemClock.uptimeMillis();
    if (!isReady() || now - swapAt < SWAP_MS) return false;
    swapAt = now;
    swapped = !swapped;
    return true;
  }
}
