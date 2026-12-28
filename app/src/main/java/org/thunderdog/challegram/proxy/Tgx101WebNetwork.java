package org.thunderdog.challegram.proxy;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/** TGx101: whether the phone has a network, and the WEB proxies that wait for it instead of trying without end */
public final class Tgx101WebNetwork {
  private Tgx101WebNetwork () { }

  private static volatile boolean offline;
  private static final Set<Runnable> waiting = new CopyOnWriteArraySet<>();

  public static void onNetwork (boolean available) {
    offline = !available;
    if (available) wake();
  }

  /** true — there is no network: {@code whenBack} is run once it is */
  static boolean waitIfOffline (Runnable whenBack) {
    if (!offline) return false;
    waiting.add(whenBack);
    if (!offline) wake(); // came back meanwhile
    return true;
  }

  static void cancel (Runnable whenBack) {
    waiting.remove(whenBack);
  }

  private static void wake () {
    for (Runnable r : waiting) if (waiting.remove(r)) r.run();
  }
}
