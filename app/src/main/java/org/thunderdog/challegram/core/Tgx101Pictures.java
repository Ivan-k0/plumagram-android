package org.thunderdog.challegram.core;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * TGx101: small pictures (the feed's, bots' buttons) are read here one after another — not on TDLib's thread, which brings the
 * updates of every account, nor on {@link Media}'s, which prepares what is being sent.
 */
public final class Tgx101Pictures {
  private Tgx101Pictures () { }

  private static final ExecutorService THREAD = Executors.newSingleThreadExecutor(r -> {
    Thread thread = new Thread(() -> {
      android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
      r.run();
    }, "tgx101-pictures");
    thread.setDaemon(true);
    return thread;
  });

  public static void post (Runnable r) {
    THREAD.execute(r);
  }
}
