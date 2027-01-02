package org.thunderdog.challegram;

import android.os.Build;
import android.os.SystemClock;

import androidx.annotation.Nullable;

/**
 * TGx101 (journal of a Lenovo S820, Android 4.2, 2027-01-01): the runtime before Android 5 reads and checks a class whole on its
 * first use, and the big screens took 0.2–2.3 s of it on the main thread — the chats at the start, the first chat, a profile,
 * the settings. Here it is done ahead by a quiet thread; whoever needs a class in the meantime waits for that class only.
 * Only classes whose static fields are plain constants belong here: a class that is made ready makes those fields too.
 */
public final class Tgx101ClassWarmUp {
  private Tgx101ClassWarmUp () { }

  private static boolean started, screensStarted;

  private static boolean needed () {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP;
  }

  /** what the chats' list needs, while the account is being opened */
  public static void start () {
    if (!needed() || started) return;
    started = true;
    run("start", null,
      org.thunderdog.challegram.ui.MainController.class,
      org.thunderdog.challegram.ui.ChatsController.class,
      org.thunderdog.challegram.component.dialogs.ChatView.class,
      org.thunderdog.challegram.data.TGChat.class
    );
  }

  /** the screens opened from the chats, once the phone is at rest. {@code chatReady}: the chat's own classes are done */
  public static void screens (Runnable chatReady) {
    if (!needed() || screensStarted) {
      chatReady.run();
      return;
    }
    screensStarted = true;
    run("screens", chatReady,
      org.thunderdog.challegram.ui.MessagesController.class,
      org.thunderdog.challegram.component.chat.MessagesManager.class,
      org.thunderdog.challegram.component.chat.InputView.class,
      null,
      org.thunderdog.challegram.navigation.MenuMoreWrap.class,
      org.thunderdog.challegram.ui.SettingsAdapter.class,
      org.thunderdog.challegram.ui.ProfileController.class,
      org.thunderdog.challegram.ui.SettingsController.class,
      org.thunderdog.challegram.ui.SettingsDataController.class,
      org.thunderdog.challegram.ui.SettingsThemeController.class
    );
  }

  /** {@code null} among the classes: {@code ready} is called there */
  private static void run (String what, @Nullable Runnable ready, Class<?>... classes) {
    Thread thread = new Thread(() -> {
      long began = SystemClock.uptimeMillis();
      for (Class<?> c : classes) {
        if (c == null) {
          if (ready != null) ready.run();
          continue;
        }
        try {
          Class.forName(c.getName(), true, c.getClassLoader());
        } catch (Throwable t) {
          Tgx101Diag.mark("classes ahead: " + c.getSimpleName() + " " + t);
        }
      }
      Tgx101Diag.mark("classes ahead: " + what + " in " + (SystemClock.uptimeMillis() - began) + " ms");
    }, "TGx101Classes");
    thread.setPriority(Thread.NORM_PRIORITY - 2);
    thread.start();
  }
}
