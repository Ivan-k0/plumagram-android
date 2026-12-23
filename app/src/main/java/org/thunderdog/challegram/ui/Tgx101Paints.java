package org.thunderdog.challegram.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * TGx101 (user 2026-12-23): what a screen paints once, when it is made — its background, plaques, icons. Each paint is done
 * at once and kept, so a theme changed while the screen is open (or lies under another one) puts them all on again.
 */
final class Tgx101Paints {
  private final List<Runnable> all = new ArrayList<>();

  void add (Runnable paint) {
    all.add(paint);
    paint.run();
  }

  void repaint () {
    for (Runnable paint : all) paint.run();
  }
}
