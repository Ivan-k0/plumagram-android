package org.thunderdog.challegram.v;

import android.content.Context;
import android.os.Build;
import android.widget.EdgeEffect;

/**
 * TGx101 (user 2026-12-09 «пока анимация пружины не закончилась, когда её прерывают, всё происходит резко… внизу то же
 * самое»): a list's edge stretch (Android 12+) that a new touch lets spring back on its own instead of snapping flat.
 *
 * A fling into the top or bottom leaves the list stretched for a moment. RecyclerView «catches» such a stretch on the
 * next touch — the finger then first un-stretches it (the list doesn't follow the finger) and the back swipe and the
 * folders' pager don't get the gesture. Our lists used to {@link #finish()} it on the touch: the stretch vanished in one
 * frame — the jerk. Now the touch {@link #letGo() lets it go}: it springs back by itself as after a release, and while it
 * does RecyclerView is told there is no stretch, so it doesn't catch it and scrolls with the finger at once.
 */
public class Tgx101Edge extends EdgeEffect {
  private boolean lettingGo;

  public Tgx101Edge (Context context) {
    super(context);
  }

  /** Whether there was a stretch to let go */
  public boolean letGo () {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false;
    if (super.getDistance() == 0f || isFinished()) return false;
    lettingGo = true;
    super.onRelease();
    return true;
  }

  @Override
  public float getDistance () {
    if (lettingGo) {
      if (isFinished() || super.getDistance() == 0f) {
        lettingGo = false;
      } else {
        return 0f;
      }
    }
    return super.getDistance();
  }

  @Override
  public void onPull (float deltaDistance) {
    lettingGo = false;
    super.onPull(deltaDistance);
  }

  @Override
  public void onPull (float deltaDistance, float displacement) {
    lettingGo = false;
    super.onPull(deltaDistance, displacement);
  }

  @Override
  public float onPullDistance (float deltaDistance, float displacement) {
    lettingGo = false;
    return super.onPullDistance(deltaDistance, displacement);
  }

  @Override
  public void onAbsorb (int velocity) {
    lettingGo = false;
    super.onAbsorb(velocity);
  }

  @Override
  public void finish () {
    lettingGo = false;
    super.finish();
  }
}
