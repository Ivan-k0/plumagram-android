package org.thunderdog.challegram.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.LinearInterpolator;

import org.thunderdog.challegram.unsorted.Settings;

/**
 * TGx101 (user 2026-12-20, «имена должны появляться… как печатается… удаляется с каждой буквы, задом наперёд»): a line
 * that changes is taken away letter by letter from its end down to what the old and the new line share, then the rest of
 * the new one is typed in. Used for the names of the chosen chats in the share sheet (the grid's header and the list's).
 */
final class Tgx101Typewriter {
  interface Target {
    CharSequence current ();
    void show (CharSequence text);
  }

  private static final long STEP_MS = 22L, MAX_MS = 520L;

  private final View view;
  private final Target target;
  private String goal;
  private ValueAnimator typing;

  Tgx101Typewriter (View view, Target target) {
    this.view = view;
    this.target = target;
  }

  void type (CharSequence text) {
    final String to = text != null ? text.toString() : "";
    if (typing != null ? to.equals(goal) : to.contentEquals(target.current() != null ? target.current() : "")) return; // the line may be set past us
    goal = to;
    if (typing != null) {
      ValueAnimator old = typing;
      typing = null; // first, so its end doesn't put its whole line back: the new one starts from what is shown
      old.cancel();
    }
    CharSequence cur = target.current();
    final String from = cur != null ? cur.toString() : "";
    if (from.isEmpty() || !view.isShown() || Settings.instance().needReduceMotion()) {
      target.show(to);
      return;
    }
    int common = 0, max = Math.min(from.length(), to.length());
    while (common < max && from.charAt(common) == to.charAt(common)) common++;
    if (common > 0 && Character.isHighSurrogate(from.charAt(common - 1))) common--; // never half an emoji
    final int keep = common;
    final int erase = from.codePointCount(keep, from.length());
    final int add = to.codePointCount(keep, to.length());
    final int steps = erase + add;
    if (steps == 0) {
      target.show(to);
      return;
    }
    ValueAnimator a = ValueAnimator.ofInt(0, steps);
    a.setDuration(Math.min(steps * STEP_MS, MAX_MS));
    a.setInterpolator(new LinearInterpolator());
    a.addUpdateListener(v -> {
      int step = (int) v.getAnimatedValue();
      String shown = step <= erase
        ? from.substring(0, from.offsetByCodePoints(keep, erase - step))
        : to.substring(0, to.offsetByCodePoints(keep, step - erase));
      CharSequence now = target.current();
      if (now == null || !shown.contentEquals(now)) target.show(shown);
    });
    a.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        if (typing == animation) {
          typing = null;
          target.show(to);
        }
      }
    });
    typing = a;
    a.start();
  }
}
