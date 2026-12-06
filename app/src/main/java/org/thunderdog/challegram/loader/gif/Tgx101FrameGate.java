package org.thunderdog.challegram.loader.gif;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;

import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.loader.ReceiverUpdateListener;

import java.util.ArrayList;

/**
 * TGx101 (user 2026-12-05 «разберись» — the log: the sticker panel open over a chat took 200–240 % of a core, the whole
 * window drawn 120 times a second): every animated sticker in the panel asked for its own redraw whenever its next frame
 * was ready, each on its own beat, so between them some view was dirty in every one of the screen's 120 frames. Here
 * they wait for one shared beat on the clock and are redrawn together, in the same frame — at most {@link #FPS} frames a
 * second for the whole panel, however many stickers play.
 */
public final class Tgx101FrameGate {
  public static final int FPS = 30;
  private static final long STEP = 1000 / FPS;

  private static final Handler handler = new Handler(Looper.getMainLooper());
  private static final ArrayList<View> dirty = new ArrayList<>();
  private static boolean scheduled;

  private static final android.graphics.Rect visible = new android.graphics.Rect();

  // (measure 2026-12-05 21:22: the panel's GIF list played on the pager's page next to the emoji — not seen, yet 700–880
  // redraws in 3 s; both rows of set icons animated though only one was shown): a view out of sight is not redrawn —
  // it is drawn anyway when it scrolls or slides back in
  // (measure 2026-12-05 21:36: dropped for good, a hidden view kept an empty picture once shown — the set icons were
  // blank — and its animation stood still, as a gif's next frame waits for the last one to be drawn): a hidden view is
  // parked and looked at four times a second; it is redrawn as soon as it can be seen, let go once off the window
  private static final ArrayList<View> parked = new ArrayList<>();
  private static boolean parkCheckScheduled;
  private static final long PARK_CHECK = 250;

  private static boolean seen (View view) {
    return view.isShown() && view.getGlobalVisibleRect(visible);
  }

  private static final Runnable flush = () -> {
    scheduled = false;
    for (int i = 0; i < dirty.size(); i++) {
      View view = dirty.get(i);
      if (seen(view)) {
        view.invalidate();
      } else if (androidx.core.view.ViewCompat.isAttachedToWindow(view) && !parked.contains(view)) {
        parked.add(view);
      }
    }
    dirty.clear();
    scheduleParkCheck();
  };

  private static final Runnable parkCheck = () -> {
    parkCheckScheduled = false;
    for (int i = parked.size() - 1; i >= 0; i--) {
      View view = parked.get(i);
      if (!androidx.core.view.ViewCompat.isAttachedToWindow(view)) {
        parked.remove(i);
      } else if (seen(view)) {
        parked.remove(i);
        view.invalidate();
      }
    }
    scheduleParkCheck();
  };

  private static void scheduleParkCheck () {
    if (!parked.isEmpty() && !parkCheckScheduled) {
      parkCheckScheduled = true;
      handler.postDelayed(parkCheck, PARK_CHECK);
    }
  }

  /** the next shared beat on the clock, for limiters of their own to land in the same frames */
  public static long nextBeat (long now, long step) {
    return (now / step + 1) * step;
  }

  /** a gif receiver of {@code view} gets its frames on the shared beat */
  public static void attach (GifReceiver receiver, View view) {
    receiver.tgx101LimitedByListener = true;
    receiver.setUpdateListener(listener(view));
  }

  public static ReceiverUpdateListener listener (View view) {
    return (Receiver r) -> request(view);
  }

  public static void request (View view) {
    if (Looper.myLooper() != Looper.getMainLooper()) {
      handler.post(() -> request(view));
      return;
    }
    if (!dirty.contains(view)) dirty.add(view);
    if (!scheduled) {
      scheduled = true;
      long now = SystemClock.uptimeMillis();
      long next = (now / STEP + 1) * STEP; // the next beat on the clock: every view asking now lands in the same frame
      handler.postAtTime(flush, next);
    }
  }
}
