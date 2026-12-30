/*
 * This file is a part of PlumaGram (a mod of Telegram X).
 */
package org.thunderdog.challegram;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Choreographer;
import android.view.View;
import android.view.ViewGroup;

import org.thunderdog.challegram.navigation.ViewController;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * «Т» builds only (user 2026-12-22 «собери такую сборку, которая будет достаточно всегда информации»). On Android 4 a slow
 * frame is seen in the journal as one native call, GLES20Canvas.nDrawDisplayList, with nothing about what was drawn. This
 * finds it by leaving things out: while the phone rests on a screen, the whole of it is redrawn some frames as it is, then
 * without each part in turn (texts, pictures, badges; then each view, going down into the ones that cost much), and the
 * journal gets the time of a frame in each case. Asked for once; a touch stops it and puts everything back.
 *
 * Only class names, ids, sizes and times are written: no texts and no pictures of the screen.
 */
public final class Tgx101DrawTest {
  private Tgx101DrawTest () { }

  public static final int TEXT = 1, PICTURES = 1 << 1, ANIMATIONS = 1 << 2, BADGES = 1 << 3, ICONS = 1 << 4;

  private static int skipped;

  /** Is this kind of drawing left out now? Constant false outside «Т» builds, so nothing is left of the call there */
  public static boolean skips (int kind) {
    return BuildConfig.TGX101_TEST && BuildConfig.TGX101_DIAG && (skipped & kind) != 0;
  }

  private static final long REST_MS = 2500; // no touches for this long
  private static final int WARM_UP = 3, FRAMES = 10;
  private static final long STEP_LIMIT_MS = 900, RUN_LIMIT_MS = 40_000;
  private static final int MAX_TRIES = 3;

  private static final Handler handler = new Handler(Looper.getMainLooper());
  private static final Map<String, Integer> tries = new HashMap<>(); // screen → times begun, MAX_TRIES when finished
  private static java.lang.ref.WeakReference<ViewController<?>> screen = new java.lang.ref.WeakReference<>(null);
  private static Run current;
  private static boolean asking;

  private static final Runnable begin = Tgx101DrawTest::beginIfPossible;

  // (2026-12-30, Lenovo S820): the numbers are gathered, and the test itself held the screen — 19 runs, 162 s of an hour.
  // Turn on only for a build whose journal must have them again
  private static final boolean ENABLED = false;

  private static boolean on () {
    return ENABLED && BuildConfig.TGX101_TEST && BuildConfig.TGX101_DIAG;
  }

  static void onTouchDown () {
    if (!on()) return;
    handler.removeCallbacks(begin);
    if (current != null) current.stop("a touch");
  }

  static void onTouchUp (Object topController) {
    if (!on() || !(topController instanceof ViewController)) return;
    screen = new java.lang.ref.WeakReference<>((ViewController<?>) topController);
    handler.removeCallbacks(begin);
    handler.postDelayed(begin, REST_MS);
  }

  /** A screen has opened: it is measured without waiting for a touch on it */
  static void onScreen (Object controller) {
    if (!on() || !(controller instanceof ViewController)) return;
    ViewController<?> c = (ViewController<?>) controller;
    if (c.context().navigation().getCurrentStackItem() != c) return; // a tab or a page inside a screen
    if (current != null) current.stop("another screen");
    onTouchUp(c);
  }

  static void onPaused () {
    if (!on()) return;
    handler.removeCallbacks(begin);
    if (current != null) current.stop("the app was left");
  }

  private static SharedPreferences prefs (Context context) {
    return context.getSharedPreferences("tgx101_draw_test", Context.MODE_PRIVATE);
  }

  private static boolean weakPhone (Context context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return true;
    android.app.ActivityManager am = (android.app.ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
    if (am == null) return false;
    android.app.ActivityManager.MemoryInfo info = new android.app.ActivityManager.MemoryInfo();
    am.getMemoryInfo(info);
    return info.totalMem < 2300L * 1024 * 1024;
  }

  private static boolean canRun (ViewController<?> c) {
    BaseActivity activity = c.context();
    return !c.isDestroyed() && c.isFocused() && activity.getActivityState() == org.thunderdog.challegram.tool.UI.State.RESUMED &&
      activity.navigation().getCurrentStackItem() == c && !activity.navigation().isAnimating() &&
      !activity.isPasscodeShowing() && !activity.isWindowPopupShowing() && !activity.isKeyboardVisible();
  }

  private static void beginIfPossible () {
    ViewController<?> c = screen.get();
    if (c == null || current != null || asking || !canRun(c)) return;
    BaseActivity activity = c.context();
    if (!weakPhone(activity)) return;
    int answer = prefs(activity).getInt("answer", 0);
    if (answer == 0) {
      ask(activity);
      return;
    }
    if (answer < 0) return;
    String name = c.getClass().getSimpleName();
    Integer begun = tries.get(name);
    if (begun != null && begun >= MAX_TRIES) return;
    tries.put(name, begun != null ? begun + 1 : 1);
    current = new Run(name, activity.getWindow().getDecorView());
    current.start();
  }

  private static void ask (BaseActivity activity) {
    asking = true;
    boolean ru = !"en".equals(Locale.getDefault().getLanguage());
    android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(activity);
    b.setTitle(ru ? "Проверка скорости" : "Speed check");
    b.setMessage(ru ?
      "Это тестовая сборка: она ищет, что тормозит на вашем телефоне.\n\nКогда вы не трогаете экран 3 секунды, части экрана начнут мигать — до 40 секунд на каждом экране. Так и должно быть. Любое касание останавливает проверку.\n\nОставьте телефон в покое на списке чатов, в чате, в «Газете» и в настройках. Потом пришлите журнал.\n\nВ журнал пишутся только названия элементов и время, без текста сообщений и снимков экрана." :
      "This is a test build: it looks for what is slow on your phone.\n\nWhen you leave the screen alone for 3 seconds, parts of it start blinking, up to 40 seconds on each screen. This is expected. Any touch stops it.\n\nLeave the phone alone on the chat list, in a chat, in Gazeta and in Settings. Then send the journal.\n\nOnly names of elements and times are written, no message texts and no screenshots.");
    b.setPositiveButton(ru ? "Начать" : "Start", (dialog, which) -> {
      prefs(activity).edit().putInt("answer", 1).apply();
      Tgx101Diag.mark("draw test: allowed");
      handler.postDelayed(begin, REST_MS);
    });
    b.setNegativeButton(ru ? "Не надо" : "No", (dialog, which) -> {
      prefs(activity).edit().putInt("answer", -1).apply();
      Tgx101Diag.mark("draw test: refused");
    });
    b.setOnCancelListener(dialog -> { }); // asked again at the next rest
    try {
      android.app.AlertDialog dialog = b.create();
      dialog.setOnDismissListener(d -> asking = false);
      dialog.show();
    } catch (Throwable t) {
      asking = false;
    }
  }

  private static final class Step {
    final String name;
    final int kinds;
    final View view;

    Step (String name, int kinds, View view) {
      this.name = name;
      this.kinds = kinds;
      this.view = view;
    }
  }

  private static final class Run implements Choreographer.FrameCallback {
    private final String screenName;
    private final View root;
    private final ArrayDeque<Step> steps = new ArrayDeque<>();
    private final long[] mainNs = new long[FRAMES], gapNs = new long[FRAMES];
    private Step step;
    private int frame;
    private long stepStart, runStart, lastFrameNs;
    // the whole screen's frame. The first run is only a warm-up: on Android 4.2 it took 24 ms against 18 ms later, and
    // every part looked dear; measured again every few steps, as the phone warms up and slows down
    private float wholeMain, wholeGap;
    private boolean warm;
    private int sinceWhole;
    private static final int WHOLE_EVERY = 6;
    private boolean stopped;
    private int done;

    // the view left out now, and how it was
    private View hidden;
    private int hiddenWas;

    Run (String screenName, View root) {
      this.screenName = screenName;
      this.root = root;
    }

    void start () {
      runStart = android.os.SystemClock.uptimeMillis();
      Tgx101Diag.mark("draw test " + screenName + ": begins, " + root.getWidth() + "x" + root.getHeight() + (root.isHardwareAccelerated() ? ", drawn by the GPU" : ", drawn by the PROCESSOR") + gl());
      Tgx101Diag.markLayersOver(root, 0, root.getHeight(), "draw test " + screenName);
      steps.add(new Step("everything", 0, null)); // the warm-up
      steps.add(new Step("everything", 0, null));
      steps.add(new Step("without texts", TEXT, null));
      steps.add(new Step("without pictures", PICTURES, null));
      steps.add(new Step("without animated pictures", ANIMATIONS, null));
      steps.add(new Step("without badges", BADGES, null));
      steps.add(new Step("without icons", ICONS, null));
      steps.add(new Step("without all of these", TEXT | PICTURES | ANIMATIONS | BADGES | ICONS, null));
      addChildren(root);
      next();
    }

    /** the graphics chip; on Android 4 its context is the main thread's */
    private String gl () {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) return "";
      try {
        return ", GPU " + android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_RENDERER) + ", " + android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_VERSION);
      } catch (Throwable t) {
        return "";
      }
    }

    private void addChildren (View view) {
      if (!(view instanceof ViewGroup)) return;
      ViewGroup group = (ViewGroup) view;
      View only = null;
      int count = 0;
      for (int i = 0; i < group.getChildCount(); i++) {
        View child = group.getChildAt(i);
        if (shows(child)) { only = child; count++; }
      }
      if (count == 0) return;
      if (count == 1 && only instanceof ViewGroup && ((ViewGroup) only).getChildCount() > 0) {
        addChildren(only); // the only one: the same as its parent
        return;
      }
      boolean list = group instanceof androidx.recyclerview.widget.RecyclerView;
      int added = 0;
      for (int i = 0; i < group.getChildCount(); i++) {
        View child = group.getChildAt(i);
        if (!shows(child)) continue;
        if (list && added == 2) break; // rows are alike
        if (added++ == 12) break;
        if (child.hasFocus()) { // hidden, it would lose the focus
          addChildren(child);
        } else {
          steps.add(new Step("without " + name(child), 0, child));
        }
      }
    }

    private static boolean shows (View v) {
      return v.getVisibility() == View.VISIBLE && v.getWidth() > 0 && v.getHeight() > 0 && v.getAlpha() > 0f;
    }

    private static String name (View v) {
      StringBuilder b = new StringBuilder(v.getClass().getName());
      if (v.getParent() instanceof View) b.append(" in ").append(v.getParent().getClass().getName());
      if (v.getId() != View.NO_ID) {
        try {
          b.append(" #").append(v.getResources().getResourceEntryName(v.getId()));
        } catch (Throwable ignored) { }
      }
      b.append(" ").append(v.getWidth()).append("x").append(v.getHeight());
      if (v.getAlpha() != 1f) b.append(" alpha ").append(v.getAlpha());
      if (v.getLayerType() != View.LAYER_TYPE_NONE) b.append(v.getLayerType() == View.LAYER_TYPE_HARDWARE ? " HARDWARE LAYER" : " SOFTWARE LAYER");
      return b.toString();
    }

    private void next () {
      restore();
      long passed = android.os.SystemClock.uptimeMillis() - runStart;
      if (sinceWhole >= WHOLE_EVERY && !steps.isEmpty()) steps.addFirst(new Step("everything", 0, null));
      step = passed < RUN_LIMIT_MS ? steps.poll() : null;
      if (step == null) {
        finish("done, " + done + " steps in " + passed + " ms" + (steps.isEmpty() ? "" : ", " + steps.size() + " left out for time"));
        tries.put(screenName, MAX_TRIES);
        return;
      }
      if (step.view != null) {
        if (!shows(step.view) || !step.view.isShown()) {
          next();
          return;
        }
        hidden = step.view;
        hiddenWas = hidden.getVisibility();
        hidden.setVisibility(View.INVISIBLE);
      } else if (step.kinds != 0) {
        skipped = step.kinds;
        redrawAll(root);
      }
      frame = -WARM_UP;
      lastFrameNs = 0;
      stepStart = android.os.SystemClock.uptimeMillis();
      Choreographer.getInstance().postFrameCallback(this);
    }

    private void restore () {
      if (skipped != 0) {
        skipped = 0;
        redrawAll(root);
      }
      if (hidden != null) {
        if (hidden.getVisibility() == View.INVISIBLE) hidden.setVisibility(hiddenWas); // unless the app has changed it itself
        hidden = null;
      }
    }

    private static void redrawAll (View view) {
      view.invalidate();
      if (view instanceof ViewGroup) {
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) redrawAll(group.getChildAt(i));
      }
    }

    @Override
    public void doFrame (long frameTimeNanos) {
      if (stopped) return;
      ViewController<?> c = screen.get();
      if (c == null || !canRun(c)) {
        stop("the screen changed");
        return;
      }
      final long at = System.nanoTime();
      final int index = frame;
      if (index >= 0 && lastFrameNs != 0) gapNs[index] = frameTimeNanos - lastFrameNs;
      lastFrameNs = frameTimeNanos;
      root.invalidate(); // the whole window, in this very frame
      handler.postAtFrontOfQueue(() -> { // right after the frame is drawn
        if (stopped) return;
        if (index >= 0) mainNs[index] = System.nanoTime() - at;
        frame++;
        if (frame >= FRAMES || (frame >= 4 && android.os.SystemClock.uptimeMillis() - stepStart > STEP_LIMIT_MS)) {
          report(frame);
          next();
        } else {
          Choreographer.getInstance().postFrameCallback(this);
        }
      });
    }

    private static float median (long[] values, int count) {
      long[] sorted = Arrays.copyOf(values, count);
      Arrays.sort(sorted);
      return sorted[count / 2] / 1_000_000f;
    }

    private void report (int count) {
      float main = median(mainNs, count), gap = median(gapNs, count);
      done++;
      StringBuilder b = new StringBuilder("draw test ").append(screenName).append(": ").append(step.name)
        .append(String.format(Locale.US, " — frame %.1f ms, between frames %.1f ms", main, gap));
      if (step.view == null && step.kinds == 0) {
        if (warm) {
          wholeMain = main;
          wholeGap = gap;
        } else {
          b.append(" (warm-up, not counted)");
          warm = true;
        }
        sinceWhole = 0;
      } else {
        sinceWhole++;
        float saved = wholeMain - main;
        b.append(String.format(Locale.US, ", costs %.1f ms (%d%%)", saved, Math.round(saved / Math.max(.1f, wholeMain) * 100f)));
        boolean much = saved > wholeMain * .12f && saved > 1.5f || wholeGap - gap > wholeGap * .25f;
        if (step.view != null && much) {
          restore(); // its children are looked at as they are
          addChildren(step.view);
        }
      }
      Tgx101Diag.mark(b.toString());
    }

    void stop (String why) {
      if (stopped) return;
      restore();
      finish("stopped by " + why + " after " + done + " steps");
    }

    private void finish (String how) {
      stopped = true;
      if (current == this) current = null;
      Choreographer.getInstance().removeFrameCallback(this);
      Tgx101Diag.mark("draw test " + screenName + ": " + how);
    }
  }
}
